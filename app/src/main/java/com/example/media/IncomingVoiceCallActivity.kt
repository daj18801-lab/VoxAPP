package com.example.media

import android.Manifest
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainActivity
import com.example.R
import com.example.data.DirectThread
import com.example.data.VoxStageRepository
import com.example.notifications.DirectMessageNotificationHelper
import com.example.notifications.FriendCustomizationPrefs
import com.example.ui.theme.AppThemePreferences
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoxStageTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.lang.ref.WeakReference

/**
 * Full-screen lock-screen incoming voice call popup activity.
 *
 * Wakes the display when the phone screen is off and renders a compact, executive
 * Accept / Reject card directly over the lock screen. Accepting connects the live
 * voice call immediately (even while locked) and offers compact Mute / Speaker /
 * Open Chat / End Call controls right on the lock screen.
 */
class IncomingVoiceCallActivity : ComponentActivity() {

    private enum class CallPhase {
        RINGING,
        CONNECTING,
        CONNECTED
    }

    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Log.w(TAG, "Suppressed coroutine error in IncomingVoiceCallActivity", throwable)
    }
    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + exceptionHandler)
    private val repository by lazy { VoxStageRepository(applicationContext) }

    private var threadId by mutableStateOf("")
    private var callId by mutableStateOf("")
    private var callerUid by mutableStateOf("")
    private var callerName by mutableStateOf("VOX User")
    private var threadTitle by mutableStateOf("")
    private var isGroup by mutableStateOf(false)
    private var latestThread by mutableStateOf<DirectThread?>(null)
    private var callPhase by mutableStateOf(CallPhase.RINGING)
    private var statusMessage by mutableStateOf<String?>(null)
    private var isSpeakerOn by mutableStateOf(false)
    private var isActionBusy by mutableStateOf(false)
    private var connectedAtMillis by mutableLongStateOf(0L)

    private var threadListener: ListenerRegistration? = null
    private var ringingTimeoutJob: Job? = null
    private var hasHandledOutcome = false

    override fun onCreate(savedInstanceState: Bundle?) {
        configureLockScreenAndWakeFlags()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        activeInstanceRef = WeakReference(this)
        bindFromIntent(intent)

        if (threadId.isBlank()) {
            finishSafely()
            return
        }

        val activeTheme = AppThemePreferences.getLastResolvedTheme(this)
        setContent {
            VoxStageTheme(
                themeOption = activeTheme,
                forceDarkStatusBarBackground = activeTheme.isDark
            ) {
                val isMicActive by PrivateVoiceCallSessionManager.isMicActive.collectAsStateWithLifecycle()
                val isVoiceCallActive by PrivateVoiceCallSessionManager.isVoiceCallActive.collectAsStateWithLifecycle()
                val activeCallThreadId by PrivateVoiceCallSessionManager.activeThreadId.collectAsStateWithLifecycle()

                // Auto-close if active call ended externally (e.g. notification End Call button)
                LaunchedEffect(callPhase, isVoiceCallActive, activeCallThreadId) {
                    if (callPhase == CallPhase.CONNECTED &&
                        (!isVoiceCallActive || activeCallThreadId != threadId)
                    ) {
                        finishSafely()
                    }
                }

                // Live elapsed call timer while connected on lock screen
                var elapsedSeconds by mutableLongStateOf(0L)
                LaunchedEffect(callPhase, connectedAtMillis) {
                    if (callPhase == CallPhase.CONNECTED && connectedAtMillis > 0L) {
                        while (true) {
                            elapsedSeconds = ((System.currentTimeMillis() - connectedAtMillis) / 1000L).coerceAtLeast(0L)
                            delay(1_000L)
                        }
                    } else {
                        elapsedSeconds = 0L
                    }
                }

                BackHandler {
                    // Prevent accidental dismissal while ringing; if connected, keep audio alive
                    if (callPhase == CallPhase.CONNECTED) {
                        finishSafely()
                    }
                }

                IncomingVoiceCallLockScreenContent(
                    callerName = callerName,
                    threadTitle = threadTitle,
                    isGroup = isGroup,
                    phase = callPhase,
                    statusMessage = statusMessage,
                    isActionBusy = isActionBusy,
                    isMicMuted = !isMicActive,
                    isSpeakerOn = isSpeakerOn,
                    elapsedSeconds = elapsedSeconds,
                    onAccept = { handleAcceptCall() },
                    onReject = { handleRejectCall() },
                    onToggleMute = { handleToggleMute() },
                    onToggleSpeaker = { handleToggleSpeaker() },
                    onOpenChat = { handleOpenChatInMainApp() },
                    onEndCall = { handleEndConnectedCall() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureLockScreenAndWakeFlags()
        bindFromIntent(intent)
    }

    override fun onDestroy() {
        ringingTimeoutJob?.cancel()
        ringingTimeoutJob = null
        threadListener?.remove()
        threadListener = null
        if (callPhase == CallPhase.RINGING && !hasHandledOutcome) {
            CallRingtoneEngine.stopIncomingRing()
        }
        if (activeInstanceRef?.get() === this) {
            activeInstanceRef = null
            activeThreadIdShowing = null
        }
        activityScope.cancel()
        super.onDestroy()
    }

    private fun configureLockScreenAndWakeFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            runCatching { setShowWhenLocked(true) }
            runCatching { setTurnScreenOn(true) }
        } else {
            @Suppress("DEPRECATION")
            runCatching {
                window.addFlags(
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                )
            }
        }
        runCatching {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    private fun bindFromIntent(intent: Intent?) {
        if (intent == null) return
        val incomingThreadId = intent.getStringExtra(EXTRA_THREAD_ID).orEmpty().trim()
        if (incomingThreadId.isBlank()) return

        val incomingCallId = intent.getStringExtra(EXTRA_CALL_ID).orEmpty().trim()
        val incomingCallerUid = intent.getStringExtra(EXTRA_CALLER_UID).orEmpty().trim()
        val incomingCallerName = intent.getStringExtra(EXTRA_CALLER_NAME).orEmpty().trim()
        val incomingThreadTitle = intent.getStringExtra(EXTRA_THREAD_TITLE).orEmpty().trim()
        val incomingIsGroup = intent.getBooleanExtra(EXTRA_IS_GROUP, false)
        val autoAccept = intent.getBooleanExtra(EXTRA_AUTO_ACCEPT, false)

        threadId = incomingThreadId
        callId = incomingCallId
        callerUid = incomingCallerUid
        callerName = if (incomingCallerUid.isNotBlank()) {
            FriendCustomizationPrefs.resolveDisplayName(
                context = applicationContext,
                friendUserId = incomingCallerUid,
                fallbackName = incomingCallerName.ifBlank { "VOX User" }
            )
        } else {
            incomingCallerName.ifBlank { "VOX User" }
        }
        threadTitle = incomingThreadTitle
        isGroup = incomingIsGroup
        activeThreadIdShowing = incomingThreadId

        attachThreadListener(incomingThreadId)
        startRingingTimeout()

        if (callPhase == CallPhase.RINGING) {
            if (autoAccept) {
                handleAcceptCall()
            } else if (incomingCallId.isNotBlank()) {
                CallRingtoneEngine.startIncomingRing(
                    context = applicationContext,
                    callId = incomingCallId,
                    callerUserId = incomingCallerUid
                )
            }
        }
    }

    private fun startRingingTimeout() {
        ringingTimeoutJob?.cancel()
        ringingTimeoutJob = activityScope.launch {
            delay(46_000L)
            if (callPhase == CallPhase.RINGING && !isFinishing) {
                CallRingtoneEngine.stopIncomingRing()
                DirectMessageNotificationHelper.cancelIncomingVoiceCall(applicationContext, threadId)
                finishSafely()
            }
        }
    }

    private fun attachThreadListener(targetThreadId: String) {
        threadListener?.remove()
        val uid = Firebase.auth.currentUser?.uid.orEmpty()
        if (uid.isBlank() || targetThreadId.isBlank()) return
        runCatching {
            val dbId = getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            threadListener = db.collection("directThreads")
                .document(targetThreadId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null || !snapshot.exists()) {
                        if (callPhase == CallPhase.RINGING) {
                            CallRingtoneEngine.stopIncomingRing()
                            DirectMessageNotificationHelper.cancelIncomingVoiceCall(applicationContext, targetThreadId)
                            finishSafely()
                        }
                        return@addSnapshotListener
                    }
                    val thread = runCatching {
                        snapshot.toObject(DirectThread::class.java)?.copy(id = snapshot.id)
                    }.getOrNull() ?: return@addSnapshotListener

                    latestThread = thread
                    if (callId.isBlank() && thread.voiceCallId.isNotBlank()) {
                        callId = thread.voiceCallId
                    }
                    val resolvedCallerUid = thread.voiceCallCallerId
                        .ifBlank { if (!thread.isGroup) thread.otherUserId(uid) else callerUid }
                    if (resolvedCallerUid.isNotBlank()) {
                        callerUid = resolvedCallerUid
                    }
                    val baseCaller = thread.voiceCallCallerName
                        .ifBlank { thread.displayTitle(uid) }
                        .ifBlank { callerName }
                    callerName = if (callerUid.isNotBlank()) {
                        FriendCustomizationPrefs.resolveDisplayName(applicationContext, callerUid, baseCaller)
                    } else {
                        baseCaller
                    }
                    isGroup = thread.isGroup
                    if (thread.isGroup) {
                        threadTitle = thread.displayTitle(uid)
                    }

                    when (callPhase) {
                        CallPhase.RINGING -> {
                            val stillRinging = thread.isIncomingVoiceCallRingingFor(uid)
                            if (!stillRinging && !isActionBusy) {
                                // Caller cancelled, timed out, or answered on another screen/device
                                CallRingtoneEngine.stopIncomingRing()
                                DirectMessageNotificationHelper.cancelIncomingVoiceCall(applicationContext, targetThreadId)
                                finishSafely()
                            }
                        }

                        CallPhase.CONNECTING -> Unit

                        CallPhase.CONNECTED -> {
                            val matchesCall = callId.isBlank() ||
                                thread.voiceCallId.isBlank() ||
                                thread.voiceCallId == callId
                            if (matchesCall &&
                                (thread.voiceCallState == DirectThread.VOICE_CALL_ENDED ||
                                    thread.voiceCallState == DirectThread.VOICE_CALL_REJECTED ||
                                    thread.voiceCallState.isBlank())
                            ) {
                                PrivateVoiceCallSessionManager.endCallForThread(applicationContext, targetThreadId)
                                finishSafely()
                            }
                        }
                    }
                }
        }.onFailure { err ->
            Log.w(TAG, "Unable to attach incoming call listener for $targetThreadId", err)
        }
    }

    private fun handleAcceptCall() {
        if (isActionBusy || callPhase != CallPhase.RINGING) return
        val targetThreadId = threadId.trim()
        if (targetThreadId.isBlank()) {
            finishSafely()
            return
        }

        hasHandledOutcome = true
        CallRingtoneEngine.stopIncomingRing()
        DirectMessageNotificationHelper.cancelIncomingVoiceCall(applicationContext, targetThreadId)

        val hasMic = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic) {
            // Hand off to MainActivity to request RECORD_AUDIO permission and accept cleanly
            openMainActivityForThread(targetThreadId, autoAccept = true)
            finishSafely()
            return
        }

        val (allowed, reason) = PrivateVoiceCallSessionManager.canStartOrJoinVoiceCall(targetThreadId)
        if (!allowed) {
            statusMessage = reason ?: "You are already on another voice call."
            return
        }
        val (quotaOk, quotaMsg) = UsageQuotaManager.canUseVoiceCall(triggerPrompt = false)
        if (!quotaOk) {
            statusMessage = quotaMsg ?: "Voice call limit reached."
            return
        }

        isActionBusy = true
        callPhase = CallPhase.CONNECTING
        statusMessage = "Connecting voice call…"
        ringingTimeoutJob?.cancel()

        activityScope.launch {
            try {
                val uid = Firebase.auth.currentUser?.uid.orEmpty()
                if (uid.isBlank()) {
                    statusMessage = "Sign in to VOX to answer calls."
                    delay(1_200L)
                    finishSafely()
                    return@launch
                }

                val thread = latestThread ?: run {
                    val dbId = getString(R.string.firestore_database_id)
                    val snap = FirebaseFirestore.getInstance(dbId)
                        .collection("directThreads")
                        .document(targetThreadId)
                        .get()
                        .await()
                    snap.toObject(DirectThread::class.java)?.copy(id = snap.id)
                }

                if (thread == null || thread.hasAnyBlock() || thread.isUserKicked(uid)) {
                    statusMessage = "Call is no longer available."
                    delay(900L)
                    finishSafely()
                    return@launch
                }

                val activeCallId = thread.voiceCallId.ifBlank { callId }
                val peerTitle = thread.displayTitle(uid).ifBlank { callerName }
                val myName = resolveMyDisplayName(thread, uid)

                LivePttSessionManager.pauseAllPttForVoiceCall(applicationContext)
                val signalRes = repository.acceptDirectThreadVoiceCall(thread)
                if (signalRes.isFailure) {
                    LivePttSessionManager.resumePausedPttAfterVoiceCall(applicationContext)
                    callPhase = CallPhase.RINGING
                    isActionBusy = false
                    statusMessage = signalRes.exceptionOrNull()?.message ?: "Could not accept call."
                    return@launch
                }

                PrivateVoiceCallSessionManager.setActiveVoiceCallId(activeCallId)
                val connectRes = PrivateVoiceCallSessionManager.connectForThread(
                    context = applicationContext,
                    threadId = thread.id,
                    peerName = peerTitle,
                    userId = uid,
                    displayName = myName,
                    markAsVoiceCall = true,
                    isExplicitVoiceCall = true,
                    isListenOnly = false,
                    startForegroundService = true
                )
                if (connectRes.isFailure) {
                    PrivateVoiceCallSessionManager.setActiveVoiceCallId(null)
                    LivePttSessionManager.resumePausedPttAfterVoiceCall(applicationContext)
                    callPhase = CallPhase.RINGING
                    isActionBusy = false
                    statusMessage = connectRes.exceptionOrNull()?.message ?: "Voice call connection failed."
                    return@launch
                }

                PrivateVoiceCallSessionManager.setActiveVoiceCallId(activeCallId)
                PrivateVoiceCallSessionManager.setRemoteAudioMuted(applicationContext, false)
                PrivateVoiceCallSessionManager.setMicEnabled(
                    context = applicationContext,
                    threadId = thread.id,
                    peerName = peerTitle,
                    enabled = true,
                    markExplicitVoiceCall = true
                )
                if (thread.isGroupAdmin(uid)) {
                    runCatching { repository.setGroupDmAdminTalking(thread.id, true) }
                }

                callId = activeCallId
                connectedAtMillis = System.currentTimeMillis()
                statusMessage = null
                callPhase = CallPhase.CONNECTED
                isActionBusy = false

                // Refresh speakerphone state
                val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                @Suppress("DEPRECATION")
                isSpeakerOn = audioManager?.isSpeakerphoneOn == true

                // If phone is already unlocked (e.g. user was in another app), jump straight into the DM
                val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                if (km?.isKeyguardLocked != true) {
                    openMainActivityForThread(thread.id, autoAccept = false)
                    finishSafely()
                }
            } catch (err: Exception) {
                Log.w(TAG, "Error accepting incoming lock-screen call", err)
                LivePttSessionManager.resumePausedPttAfterVoiceCall(applicationContext)
                callPhase = CallPhase.RINGING
                isActionBusy = false
                statusMessage = "Unable to connect call."
            }
        }
    }

    private fun handleRejectCall() {
        if (isActionBusy) return
        val targetThreadId = threadId.trim()
        hasHandledOutcome = true
        isActionBusy = true
        ringingTimeoutJob?.cancel()
        CallRingtoneEngine.stopIncomingRing()
        DirectMessageNotificationHelper.cancelIncomingVoiceCall(applicationContext, targetThreadId)

        val snapshotThread = latestThread
        val appContext = applicationContext
        backgroundActionScope.launch {
            runCatching {
                val threadToReject = snapshotThread ?: run {
                    val dbId = appContext.getString(R.string.firestore_database_id)
                    val snap = FirebaseFirestore.getInstance(dbId)
                        .collection("directThreads")
                        .document(targetThreadId)
                        .get()
                        .await()
                    snap.toObject(DirectThread::class.java)?.copy(id = snap.id)
                }
                if (threadToReject != null) {
                    VoxStageRepository(appContext).rejectDirectThreadVoiceCall(threadToReject)
                }
            }.onFailure { err ->
                Log.w(TAG, "Failed to reject incoming call on $targetThreadId", err)
            }
        }
        finishSafely()
    }

    private fun handleToggleMute() {
        if (callPhase != CallPhase.CONNECTED) return
        val targetThreadId = threadId.trim()
        if (targetThreadId.isBlank()) return
        val peer = latestThread?.displayTitle(Firebase.auth.currentUser?.uid.orEmpty())
            ?.ifBlank { callerName } ?: callerName
        val nextEnabled = !PrivateVoiceCallSessionManager.isMicActive.value
        activityScope.launch {
            PrivateVoiceCallSessionManager.setMicEnabled(
                context = applicationContext,
                threadId = targetThreadId,
                peerName = peer,
                enabled = nextEnabled,
                markExplicitVoiceCall = true
            )
        }
    }

    private fun handleToggleSpeaker() {
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val next = !isSpeakerOn
        runCatching {
            @Suppress("DEPRECATION")
            audioManager.isSpeakerphoneOn = next
            isSpeakerOn = next
        }
    }

    private fun handleOpenChatInMainApp() {
        val targetThreadId = threadId.trim()
        if (targetThreadId.isBlank()) {
            finishSafely()
            return
        }
        val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && km?.isKeyguardLocked == true) {
            km.requestDismissKeyguard(
                this,
                object : KeyguardManager.KeyguardDismissCallback() {
                    override fun onDismissSucceeded() {
                        openMainActivityForThread(targetThreadId, autoAccept = false)
                        finishSafely()
                    }

                    override fun onDismissCancelled() {
                        // Stay on the lock-screen call card so call continues uninterrupted
                    }
                }
            )
        } else {
            openMainActivityForThread(targetThreadId, autoAccept = false)
            finishSafely()
        }
    }

    private fun handleEndConnectedCall() {
        val targetThreadId = threadId.trim()
        val expectedCall = callId
        val thread = latestThread
        val uid = Firebase.auth.currentUser?.uid.orEmpty()
        PrivateVoiceCallSessionManager.endCallForThread(applicationContext, targetThreadId)
        val appContext = applicationContext
        backgroundActionScope.launch {
            runCatching {
                val target = thread ?: run {
                    val dbId = appContext.getString(R.string.firestore_database_id)
                    val snap = FirebaseFirestore.getInstance(dbId)
                        .collection("directThreads")
                        .document(targetThreadId)
                        .get()
                        .await()
                    snap.toObject(DirectThread::class.java)?.copy(id = snap.id)
                }
                if (target != null) {
                    val myName = resolveMyDisplayName(target, uid)
                    VoxStageRepository(appContext).endDirectThreadVoiceCall(
                        thread = target,
                        expectedCallId = expectedCall.ifBlank { null },
                        endedByName = myName
                    )
                }
            }
        }
        finishSafely()
    }

    private fun openMainActivityForThread(targetThreadId: String, autoAccept: Boolean) {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(DirectMessageNotificationHelper.EXTRA_DM_THREAD_ID, targetThreadId)
            if (autoAccept) {
                putExtra(DirectMessageNotificationHelper.EXTRA_ACCEPT_VOICE_CALL_THREAD_ID, targetThreadId)
            }
        }
        runCatching { startActivity(openIntent) }
    }

    private fun resolveMyDisplayName(thread: DirectThread, uid: String): String {
        val fromThread = when (uid) {
            thread.userAId -> thread.userAName
            thread.userBId -> thread.userBName
            else -> thread.participantNamesById[uid].orEmpty()
        }.trim()
        if (fromThread.isNotBlank()) return fromThread.take(40)
        return Firebase.auth.currentUser?.displayName?.trim()?.ifBlank { "Member" }?.take(40) ?: "Member"
    }

    private fun finishSafely() {
        if (!isFinishing && !isDestroyed) {
            finish()
        }
    }

    @Composable
    private fun IncomingVoiceCallLockScreenContent(
        callerName: String,
        threadTitle: String,
        isGroup: Boolean,
        phase: CallPhase,
        statusMessage: String?,
        isActionBusy: Boolean,
        isMicMuted: Boolean,
        isSpeakerOn: Boolean,
        elapsedSeconds: Long,
        onAccept: () -> Unit,
        onReject: () -> Unit,
        onToggleMute: () -> Unit,
        onToggleSpeaker: () -> Unit,
        onOpenChat: () -> Unit,
        onEndCall: () -> Unit
    ) {
        val pulseTransition = rememberInfiniteTransition(label = "lockscreen_call_pulse")
        val pulseAlpha by pulseTransition.animateFloat(
            initialValue = 0.25f,
            targetValue = 0.9f,
            animationSpec = infiniteRepeatable(
                animation = tween(750),
                repeatMode = RepeatMode.Reverse
            ),
            label = "lockscreen_call_pulse_alpha"
        )

        val backdropBrush = Brush.verticalGradient(
            colors = listOf(
                MaterialTheme.colorScheme.background,
                MaterialTheme.colorScheme.surface,
                MaterialTheme.colorScheme.background
            )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backdropBrush)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (phase == CallPhase.CONNECTED) {
                        SafetyEmerald.copy(alpha = 0.72f)
                    } else {
                        SafetyEmerald.copy(alpha = 0.28f + 0.5f * pulseAlpha)
                    }
                ),
                tonalElevation = 8.dp,
                shadowElevation = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 350.dp)
                    .testTag("lockscreen_incoming_call_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Compact pulsing status badge + avatar icon
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = SafetyEmerald.copy(
                                alpha = if (phase == CallPhase.CONNECTED) 0.16f else (0.10f + 0.18f * pulseAlpha)
                            ),
                            modifier = Modifier.size(64.dp)
                        ) {}
                        Surface(
                            shape = CircleShape,
                            color = SafetyEmerald,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (phase == CallPhase.CONNECTING) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.2.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Call,
                                        contentDescription = "Incoming voice call",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Compact header & caller identity
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        val badgeLabel = when (phase) {
                            CallPhase.RINGING -> if (isGroup) "INCOMING GROUP CALL" else "INCOMING VOICE CALL"
                            CallPhase.CONNECTING -> "CONNECTING…"
                            CallPhase.CONNECTED -> {
                                val mins = elapsedSeconds / 60L
                                val secs = elapsedSeconds % 60L
                                "VOICE CALL · %02d:%02d".format(mins, secs)
                            }
                        }
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            ),
                            color = SafetyEmerald,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = callerName,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isGroup && threadTitle.isNotBlank() && !threadTitle.equals(callerName, ignoreCase = true)) {
                            Text(
                                text = threadTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!statusMessage.isNullOrBlank()) {
                            Text(
                                text = statusMessage,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    when (phase) {
                        CallPhase.RINGING, CallPhase.CONNECTING -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onReject,
                                    enabled = !isActionBusy,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = LiveCoral,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("lockscreen_call_reject_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CallEnd,
                                        contentDescription = "Reject call",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Reject",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                }

                                Button(
                                    onClick = onAccept,
                                    enabled = !isActionBusy,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SafetyEmerald,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("lockscreen_call_accept_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Call,
                                        contentDescription = "Accept call",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (phase == CallPhase.CONNECTING) "Joining…" else "Accept",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                }
                            }
                        }

                        CallPhase.CONNECTED -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = onToggleMute,
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("lockscreen_call_mute_button")
                                ) {
                                    Icon(
                                        imageVector = if (isMicMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                        contentDescription = if (isMicMuted) "Unmute microphone" else "Mute microphone",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (isMicMuted) "Muted" else "Mic",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1
                                    )
                                }

                                FilledTonalButton(
                                    onClick = onToggleSpeaker,
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("lockscreen_call_speaker_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = "Toggle speaker",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (isSpeakerOn) "Speaker On" else "Speaker",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = onOpenChat,
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("lockscreen_call_open_chat_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Chat,
                                        contentDescription = "Open chat",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "Open Chat",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1
                                    )
                                }

                                Button(
                                    onClick = onEndCall,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = LiveCoral,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("lockscreen_call_end_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CallEnd,
                                        contentDescription = "End voice call",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "End Call",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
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

    companion object {
        private const val TAG = "IncomingVoiceCallAct"
        const val EXTRA_THREAD_ID = "extra_incoming_call_thread_id"
        const val EXTRA_CALL_ID = "extra_incoming_call_id"
        const val EXTRA_CALLER_UID = "extra_incoming_call_caller_uid"
        const val EXTRA_CALLER_NAME = "extra_incoming_call_caller_name"
        const val EXTRA_THREAD_TITLE = "extra_incoming_call_thread_title"
        const val EXTRA_IS_GROUP = "extra_incoming_call_is_group"
        const val EXTRA_AUTO_ACCEPT = "extra_incoming_call_auto_accept"

        private val backgroundActionScope = CoroutineScope(
            SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, t ->
                Log.w(TAG, "Suppressed background call action error", t)
            }
        )

        @Volatile
        private var activeInstanceRef: WeakReference<IncomingVoiceCallActivity>? = null

        @Volatile
        private var activeThreadIdShowing: String? = null

        fun buildIntent(
            context: Context,
            threadId: String,
            callId: String,
            callerUid: String,
            callerName: String,
            threadTitle: String,
            isGroup: Boolean,
            autoAccept: Boolean = false
        ): Intent = Intent(context, IncomingVoiceCallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_NO_USER_ACTION
            putExtra(EXTRA_THREAD_ID, threadId)
            putExtra(EXTRA_CALL_ID, callId)
            putExtra(EXTRA_CALLER_UID, callerUid)
            putExtra(EXTRA_CALLER_NAME, callerName)
            putExtra(EXTRA_THREAD_TITLE, threadTitle)
            putExtra(EXTRA_IS_GROUP, isGroup)
            putExtra(EXTRA_AUTO_ACCEPT, autoAccept)
        }

        /**
         * Briefly wakes the device display if the screen is currently turned off so the
         * lock screen and incoming call popup appear immediately.
         */
        fun wakeScreenForIncomingCall(context: Context) {
            runCatching {
                val pm = context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
                    ?: return
                if (!pm.isInteractive) {
                    @Suppress("DEPRECATION")
                    val wakeLock = pm.newWakeLock(
                        PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
                            PowerManager.ACQUIRE_CAUSES_WAKEUP or
                            PowerManager.ON_AFTER_RELEASE,
                        "voxstage:incoming_voice_call_wake"
                    )
                    wakeLock.setReferenceCounted(false)
                    wakeLock.acquire(10_000L)
                }
            }.onFailure { err ->
                Log.w(TAG, "Unable to wake screen for incoming voice call", err)
            }
        }

        fun dismissIfShowingForThread(threadId: String) {
            if (threadId.isBlank()) return
            val active = activeInstanceRef?.get() ?: return
            if (activeThreadIdShowing == threadId && active.callPhase == CallPhase.RINGING) {
                active.runOnUiThread {
                    active.finishSafely()
                }
            }
        }
    }
}
