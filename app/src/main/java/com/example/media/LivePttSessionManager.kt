package com.example.media

import android.Manifest
import android.app.ActivityOptions
import android.app.KeyguardManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.DirectMessage
import com.example.data.DirectThread
import com.example.data.PttChirpStyle
import com.example.data.PttThemeStyle
import com.example.data.RestrictableFeature
import com.example.data.StaffTier
import com.example.data.UserProfile
import com.example.data.VoxStageRepository
import com.example.notifications.DirectMessageNotificationPrefs
import com.example.widget.VoxPttWidgetProvider
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.lang.ref.WeakReference
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * App-wide persistent Live Walkie-Talkie Push-to-Talk session manager.
 *
 * When BOTH users in a private chat have Push-to-Talk enabled (`pttEnabledUserIds`),
 * this manager keeps a real-time LiveKit audio channel (`dm_<threadId>`) open in
 * listening standby — even across screens or when the app is minimized to the background.
 *
 * Pressing and holding the Push-to-Talk button (in-app or via the floating background button)
 * immediately unmutes the live microphone stream directly to the other user without
 * creating recorded audio messages in the chat log.
 */
object LivePttSessionManager {

    private const val TAG = "LivePttSession"
    private const val WIDGET_PREFS = "vox_ptt_widget_session"
    private const val KEY_LAST_THREAD_ID = "last_thread_id"
    private const val KEY_LAST_PEER_NAME = "last_peer_name"
    private const val KEY_LAST_USER_ID = "last_user_id"
    private const val KEY_LAST_DISPLAY_NAME = "last_display_name"

    private val exceptionHandler = kotlinx.coroutines.CoroutineExceptionHandler { _, throwable ->
        Log.w(TAG, "Suppressed unhandled LivePttSessionManager coroutine error", throwable)
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + exceptionHandler)
    private val pttConnectMutex = Mutex()
    @Volatile
    private var connectingThreadId: String? = null

    @Volatile
    private var liveKitManager: LiveKitRoomManager? = null
    private var speakerCollectorJob: Job? = null
    private var connectedCollectorJob: Job? = null
    private var reconnectingCollectorJob: Job? = null
    private var pttReconnectTimeoutJob: Job? = null
    private var remoteParticipantCollectorJob: Job? = null
    private var soloDisconnectGraceJob: Job? = null
    private var transmitLimitJob: Job? = null

    private const val PTT_RECONNECT_TIMEOUT_MS = 45_000L

    /** True once at least one other participant has been active in the current live PTT session. */
    @Volatile
    private var activeSessionHadOtherParticipant: Boolean = false

    /** Per-thread tracking of whether another participant has been active in the current PTT session. */
    private val hadOtherPttParticipantByThreadId = ConcurrentHashMap<String, Boolean>()

    /** Guards against triggering solo-session auto-end multiple times for the same thread. */
    private val soloAutoEndTriggeredThreadIds = ConcurrentHashMap.newKeySet<String>()

    /** Thread ID currently in an active Private Voice/Video Call so PTT doesn't hijack the LiveKit identity. */
    private val _suppressedForCallThreadId = MutableStateFlow<String?>(null)
    val suppressedForCallThreadId: StateFlow<String?> = _suppressedForCallThreadId.asStateFlow()

    /** True while a DM voice/video call is active and ALL live PTT sessions are paused until the call ends. */
    private val _isAllPttPausedForVoiceCall = MutableStateFlow(false)
    val isAllPttPausedForVoiceCall: StateFlow<Boolean> = _isAllPttPausedForVoiceCall.asStateFlow()

    private data class SavedPttSessionSnapshot(
        val threadId: String,
        val peerName: String,
        val myUserId: String,
        val myDisplayName: String,
        val listenOnly: Boolean
    )

    data class ActivePttSessionInfo(
        val threadId: String,
        val peerName: String,
        val isConnected: Boolean,
        val isConnecting: Boolean,
        val isListenOnly: Boolean,
        val isPrimary: Boolean,
        val remoteSpeakerName: String? = null
    )

    data class DesiredPttSession(
        val threadId: String,
        val peerName: String,
        val listenOnly: Boolean
    )

    private class SecondaryPttConnection(
        val threadId: String,
        @Volatile var peerName: String,
        @Volatile var listenOnly: Boolean,
        val manager: LiveKitRoomManager,
        @Volatile var isConnected: Boolean = false,
        @Volatile var isConnecting: Boolean = true,
        @Volatile var isReconnecting: Boolean = false,
        @Volatile var remoteSpeakerName: String? = null,
        var speakerJob: Job? = null,
        var connectedJob: Job? = null,
        var reconnectingJob: Job? = null,
        var reconnectTimeoutJob: Job? = null
    )

    private val secondaryConnections = ConcurrentHashMap<String, SecondaryPttConnection>()

    private val _activePttSessions = MutableStateFlow<List<ActivePttSessionInfo>>(emptyList())
    val activePttSessions: StateFlow<List<ActivePttSessionInfo>> = _activePttSessions.asStateFlow()

    @Volatile
    private var pausedPttSnapshots: List<SavedPttSessionSnapshot> = emptyList()

    /**
     * Thread IDs currently having their PTT disabled in Firestore (e.g. after ending PTT from a Chat Room).
     * Prevents auto-reconnect races and immediately unchecks the DM PTT Live button while Firestore commits.
     */
    private val _pendingDisablePttThreadIds = MutableStateFlow<Set<String>>(emptySet())
    val pendingDisablePttThreadIds: StateFlow<Set<String>> = _pendingDisablePttThreadIds.asStateFlow()

    fun markPendingDisableForThread(threadId: String) {
        if (threadId.isBlank()) return
        _pendingDisablePttThreadIds.value = _pendingDisablePttThreadIds.value + threadId
    }

    fun clearPendingDisableForThread(threadId: String) {
        if (threadId.isBlank()) return
        if (threadId in _pendingDisablePttThreadIds.value) {
            _pendingDisablePttThreadIds.value = _pendingDisablePttThreadIds.value - threadId
        }
    }

    /**
     * Thread IDs where the user explicitly ended/disconnected from the currently ongoing PTT session.
     * Prevents Always PTT from auto-reconnecting the user back into that same session.
     * Cleared automatically once the ongoing session completely ends (0 other PTT users remain)
     * or when the user manually reconnects to the current session.
     */
    private val _endedPttSessionThreadIds = MutableStateFlow<Set<String>>(emptySet())
    val endedPttSessionThreadIds: StateFlow<Set<String>> = _endedPttSessionThreadIds.asStateFlow()

    fun markUserEndedCurrentPttSession(threadId: String) {
        val cleanId = threadId.trim()
        if (cleanId.isBlank()) return
        _endedPttSessionThreadIds.value = _endedPttSessionThreadIds.value + cleanId
    }

    fun clearUserEndedPttSession(threadId: String) {
        val cleanId = threadId.trim()
        if (cleanId.isBlank()) return
        if (cleanId in _endedPttSessionThreadIds.value) {
            _endedPttSessionThreadIds.value = _endedPttSessionThreadIds.value - cleanId
        }
    }

    fun isCurrentPttSessionEndedByUser(threadId: String): Boolean {
        val cleanId = threadId.trim()
        return cleanId.isNotBlank() && cleanId in _endedPttSessionThreadIds.value
    }

    /**
     * Thread IDs where the user explicitly enabled PTT Live or Live Audio Listen-Only during this
     * app session. Prevents opening a DM or stale Firestore flags from auto-connecting PTT Live.
     */
    private val _userOptedInPttThreadIds = MutableStateFlow<Set<String>>(emptySet())
    val userOptedInPttThreadIds: StateFlow<Set<String>> = _userOptedInPttThreadIds.asStateFlow()

    fun markUserOptedInPttForThread(threadId: String) {
        if (threadId.isBlank()) return
        clearVolumeDownVttTarget()
        clearVolumeDownVoiceNoteTarget()
        clearUserEndedPttSession(threadId)
        clearPendingDisableForThread(threadId)
        soloAutoEndTriggeredThreadIds.remove(threadId)
        _userOptedInPttThreadIds.value = _userOptedInPttThreadIds.value + threadId
    }

    fun clearUserOptedInPttForThread(threadId: String) {
        if (threadId.isBlank()) return
        if (threadId in _userOptedInPttThreadIds.value) {
            _userOptedInPttThreadIds.value = _userOptedInPttThreadIds.value - threadId
        }
    }

    fun clearAllUserOptedInPttThreads() {
        _userOptedInPttThreadIds.value = emptySet()
    }

    fun isUserOptedInPttForThread(threadId: String): Boolean =
        threadId.isNotBlank() && threadId in _userOptedInPttThreadIds.value

    /** Optional hook notified when PTT transmission toggles (used by Group DM Admin priority talk-over). */
    @Volatile
    var onTransmittingStateChanged: ((threadId: String, transmitting: Boolean) -> Unit)? = null

    /**
     * Optional hook registered by the currently open DirectChatScreen so Voice-to-Text
     * messages send through the exact same ViewModel/Repository path as typed DM messages.
     * Return true if the screen handled sending the message for [threadId].
     */
    @Volatile
    var onDeliverVttMessage: ((threadId: String, spokenText: String) -> Boolean)? = null

    private val _activeThreadId = MutableStateFlow<String?>(null)
    val activeThreadId: StateFlow<String?> = _activeThreadId.asStateFlow()

    private val _activePeerName = MutableStateFlow("")
    val activePeerName: StateFlow<String> = _activePeerName.asStateFlow()

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _isConnecting = MutableStateFlow(false)
    val isConnecting: StateFlow<Boolean> = _isConnecting.asStateFlow()

    private val _isReconnectingAudio = MutableStateFlow(false)
    val isReconnectingAudio: StateFlow<Boolean> = _isReconnectingAudio.asStateFlow()

    private val _isTransmitting = MutableStateFlow(false)
    val isTransmitting: StateFlow<Boolean> = _isTransmitting.asStateFlow()

    /** Max PTT clip duration: 5s for Free members, 60s for Pro members & Staff. */
    private val _maxPttSeconds = MutableStateFlow(5)
    val maxPttSeconds: StateFlow<Int> = _maxPttSeconds.asStateFlow()

    /** Max Voice Note duration: 15s Free, 60s VOX Pro, 120s VIP Pro, null = Unlimited (Staff/Admin). */
    private val _maxVoiceNoteSeconds = MutableStateFlow<Int?>(UserProfile.FREE_VOICE_NOTE_MAX_SECONDS)
    val maxVoiceNoteSeconds: StateFlow<Int?> = _maxVoiceNoteSeconds.asStateFlow()

    private val _transmittingElapsedSec = MutableStateFlow(0)
    val transmittingElapsedSec: StateFlow<Int> = _transmittingElapsedSec.asStateFlow()

    private val _limitReachedEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val limitReachedEvents: SharedFlow<String> = _limitReachedEvents.asSharedFlow()

    private val _alwaysPttAutoConnectedEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val alwaysPttAutoConnectedEvents: SharedFlow<String> = _alwaysPttAutoConnectedEvents.asSharedFlow()

    private val connectGraceUntilElapsedMsByThreadId = ConcurrentHashMap<String, Long>()
    private const val LOCK_SCREEN_CONNECT_GRACE_MS = 12_000L

    @Volatile
    private var isAccountPttRestricted: Boolean = false

    fun setAccountPttRestricted(restricted: Boolean) {
        isAccountPttRestricted = restricted
    }

    fun markThreadConnectGraceWindow(threadId: String, durationMs: Long = LOCK_SCREEN_CONNECT_GRACE_MS) {
        val cleanId = threadId.trim()
        if (cleanId.isBlank()) return
        connectGraceUntilElapsedMsByThreadId[cleanId] = SystemClock.elapsedRealtime() + durationMs
    }

    fun isThreadInConnectGraceWindow(threadId: String?): Boolean {
        val cleanId = threadId?.trim().orEmpty()
        if (cleanId.isBlank()) return false
        val until = connectGraceUntilElapsedMsByThreadId[cleanId] ?: return false
        if (SystemClock.elapsedRealtime() <= until) {
            return true
        }
        connectGraceUntilElapsedMsByThreadId.remove(cleanId, until)
        return false
    }

    data class PttSpamAlertEvent(
        val isSuspended: Boolean,
        val suspendedUntilMillis: Long,
        val title: String,
        val message: String,
        val timestampMillis: Long = System.currentTimeMillis()
    )

    private val _pttSpamAlertEvents = MutableSharedFlow<PttSpamAlertEvent>(extraBufferCapacity = 4)
    val pttSpamAlertEvents: SharedFlow<PttSpamAlertEvent> = _pttSpamAlertEvents.asSharedFlow()

    private val _pttSuspendedUntilMillis = MutableStateFlow(0L)
    val pttSuspendedUntilMillis: StateFlow<Long> = _pttSuspendedUntilMillis.asStateFlow()

    data class OwnerInvisiblePttMonitorState(
        val threadId: String,
        val title: String,
        val isConnecting: Boolean = false,
        val isConnected: Boolean = false,
        val isMuted: Boolean = false,
        val activeSpeakerName: String? = null,
        val errorMessage: String? = null
    )

    private val _ownerInvisibleMonitorState = MutableStateFlow<OwnerInvisiblePttMonitorState?>(null)
    val ownerInvisibleMonitorState: StateFlow<OwnerInvisiblePttMonitorState?> = _ownerInvisibleMonitorState.asStateFlow()

    @Volatile
    private var ownerMonitorManager: LiveKitRoomManager? = null
    private var ownerMonitorSpeakerJob: Job? = null
    private var ownerMonitorConnectedJob: Job? = null

    private const val PTT_RAPID_PRESS_THRESHOLD = 4
    private const val PTT_RAPID_PRESS_WINDOW_MS = 5_000L
    private const val PTT_SPAM_WARNING_TTL_MS = 30L * 60L * 1000L
    private const val PTT_SPAM_POST_WARNING_GRACE_MS = 3_000L
    private const val PTT_SPAM_SUSPENSION_DURATION_MS = 24L * 60L * 60L * 1000L

    @Volatile
    private var isPttSpamExemptAdmin: Boolean = false
    @Volatile
    private var isStaffOrAdminUnlimitedPtt: Boolean = false
    @Volatile
    private var lastObservedServerPttSuspensionUntil: Long = 0L
    @Volatile
    private var lastSelfAppliedPttSuspensionAtMs: Long = 0L
    @Volatile
    private var pttSpamGraceCooldownUntilElapsedMs: Long = 0L
    private val recentLivePttPressElapsedMs = ArrayDeque<Long>()

    private var pttClipRecorder: VoiceNoteRecorder? = null
    @Volatile
    private var pttClipCaptureThreadId: String? = null
    @Volatile
    private var pttClipCaptureStartedAtMs: Long = 0L

    private fun startPttClipCapture(appContext: Context, threadId: String, maxDurationSec: Int) {
        runCatching {
            pttClipRecorder?.cancel()
            val recorder = VoiceNoteRecorder(appContext)
            if (recorder.startRecording(maxDurationSeconds = maxDurationSec.coerceIn(5, 60))) {
                pttClipRecorder = recorder
                pttClipCaptureThreadId = threadId
                pttClipCaptureStartedAtMs = System.currentTimeMillis()
            } else {
                pttClipRecorder = null
                pttClipCaptureThreadId = null
            }
        }.onFailure { err ->
            Log.w(TAG, "Parallel PTT clip capture unavailable on this device: ${err.message}")
            pttClipRecorder = null
            pttClipCaptureThreadId = null
        }
    }

    private fun cancelPttClipCapture() {
        runCatching { pttClipRecorder?.cancel() }
        pttClipRecorder = null
        pttClipCaptureThreadId = null
        pttClipCaptureStartedAtMs = 0L
    }

    private fun stopAndPersistPttClip(appContext: Context, fallbackThreadId: String) {
        val recorder = pttClipRecorder ?: return
        val threadId = pttClipCaptureThreadId?.takeIf { it.isNotBlank() } ?: fallbackThreadId
        val elapsedMs = System.currentTimeMillis() - pttClipCaptureStartedAtMs
        pttClipRecorder = null
        pttClipCaptureThreadId = null
        pttClipCaptureStartedAtMs = 0L
        if (threadId.isBlank() || elapsedMs < 450L) {
            runCatching { recorder.cancel() }
            return
        }
        scope.launch {
            val recorded = runCatching { recorder.stopAndEncode() }.getOrNull() ?: return@launch
            if (recorded.audioBase64.isBlank()) return@launch
            postPersistedPttClipToDm(
                appContext = appContext,
                threadId = threadId,
                audioBase64 = recorded.audioBase64,
                durationSec = recorded.durationSec
            )
        }
    }

    private suspend fun postPersistedPttClipToDm(
        appContext: Context,
        threadId: String,
        audioBase64: String,
        durationSec: Long
    ) {
        runCatching {
            val uid = Firebase.auth.currentUser?.uid
                ?: cachedMyUserId.takeIf { it.isNotBlank() }
                ?: return
            val databaseId = appContext.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            val threadRef = db.collection("directThreads").document(threadId)
            val thread = threadRef.get().await().toObject(DirectThread::class.java) ?: return
            if (thread.voxOfficial || !thread.participantIds.contains(uid)) return
            if (thread.isUserKicked(uid) || thread.hasAnyBlock()) return
            if (thread.isGroup && (thread.isMutedInGroup(uid) || thread.isBannedInGroup(uid) || thread.isBouncedInGroup(uid))) return

            val profileSnap = runCatching { db.collection("users").document(uid).get().await() }.getOrNull()
            val staffSnap = runCatching { db.collection("staffRoles").document(uid).get().await() }.getOrNull()
            val realTier = StaffTier.fromRaw(staffSnap?.getString("staffTier"))
            if (realTier != StaffTier.ADMIN &&
                (profileSnap?.getBoolean("disableMessaging") == true ||
                    profileSnap?.getBoolean("messagingDisabled") == true)
            ) {
                return
            }
            val senderName = profileSnap?.getString("customDisplayName")?.trim()?.takeIf { it.isNotBlank() }
                ?: profileSnap?.getString("displayName")?.trim()?.takeIf { it.isNotBlank() }
                ?: cachedMyDisplayName.takeIf { it.isNotBlank() && it != "Member" }
                ?: Firebase.auth.currentUser?.displayName?.trim()?.takeIf { it.isNotBlank() }
                ?: "Member"
            val senderTier = when (profileSnap?.getString("customMembershipTier")?.trim()?.uppercase()) {
                "ADMIN" -> if (realTier == StaffTier.ADMIN) StaffTier.ADMIN else realTier
                "SUPPORT" -> if (realTier.isStaff()) StaffTier.SUPPORT else StaffTier.USER
                "FREE", "PRO", "VIP_PRO", "BUSINESS" -> StaffTier.USER
                else -> realTier
            }

            val (canSaveClip, _) = UsageQuotaManager.canSendVoiceNote(triggerPrompt = false)
            if (!canSaveClip) return
            val profileObj = runCatching { profileSnap?.toObject(UserProfile::class.java) }.getOrNull() ?: UserProfile()
            val maxAllowedSec = (profileObj.voiceNoteMaxDurationSeconds(realTier)
                ?: VoiceNoteRecorder.STAFF_SAFETY_MAX_DURATION_SECONDS).toLong()
            val safeDur = durationSec.coerceIn(1L, maxAllowedSec)
            val clipLabel = "🎙️ PTT clip (${formatVoiceDuration(safeDur)})"
            val msgRef = threadRef.collection("messages").document()
            val msgPayload = mutableMapOf<String, Any>(
                "threadId" to threadId,
                "participantIds" to thread.participantIds,
                "senderId" to uid,
                "senderName" to senderName.take(40),
                "senderTier" to senderTier.name,
                "text" to clipLabel,
                "audioBase64" to audioBase64,
                "audioDurationSec" to safeDur,
                "messageType" to DirectMessage.TYPE_TEXT,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (thread.companyOwnerId.isNotBlank()) {
                msgPayload["companyOwnerId"] = thread.companyOwnerId
            }
            if (thread.disappearingDurationSec > 0L) {
                msgPayload["expiresAtMillis"] = System.currentTimeMillis() + (thread.disappearingDurationSec * 1000L)
            }
            val unreadRecipients = thread.participantIds.filter { it != uid }
            val threadUpdate = mutableMapOf<String, Any>(
                "lastMessageText" to clipLabel,
                "lastMessageSenderId" to uid,
                "lastSenderId" to uid,
                "lastSenderName" to senderName.take(40),
                "unreadByUserIds" to unreadRecipients,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            commitDmMessageBatch(db, msgRef, msgPayload, threadRef, threadUpdate)
            UsageQuotaManager.recordVoiceNoteSent(appContext)
        }.onFailure { err ->
            Log.w(TAG, "Failed persisting PTT replay clip to DM", err)
        }
    }

    private suspend fun commitDmMessageBatch(
        db: FirebaseFirestore,
        msgRef: com.google.firebase.firestore.DocumentReference,
        msgPayload: Map<String, Any>,
        threadRef: com.google.firebase.firestore.DocumentReference,
        threadUpdate: Map<String, Any>
    ) {
        val runCommit: suspend (Map<String, Any>) -> Unit = { updateMap ->
            val batch = db.batch()
            batch.set(msgRef, msgPayload)
            batch.update(threadRef, updateMap)
            batch.commit().await()
        }
        try {
            runCommit(threadUpdate)
        } catch (err: com.google.firebase.firestore.FirebaseFirestoreException) {
            if (err.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED &&
                (threadUpdate.containsKey("lastSenderId") || threadUpdate.containsKey("lastSenderName"))
            ) {
                val legacyUpdate = threadUpdate.toMutableMap().apply {
                    remove("lastSenderId")
                    remove("lastSenderName")
                }
                runCommit(legacyUpdate)
            } else {
                throw err
            }
        }
    }

    /**
     * Synchronizes authoritative Firestore PTT Live suspension state into [LivePttSessionManager].
     * When Staff or Admin lifts a PTT suspension, this immediately unlocks PTT Live and resets
     * any prior rapid-tap warning state.
     */
    fun hasStaffUnlimitedPtt(): Boolean = isStaffOrAdminUnlimitedPtt || isPttSpamExemptAdmin

    fun isThreadActiveOrConnected(threadId: String): Boolean {
        if (threadId.isBlank()) return false
        if (_activeThreadId.value == threadId &&
            (_isConnected.value || _isConnecting.value || _isReconnectingAudio.value)
        ) {
            return true
        }
        return secondaryConnections.containsKey(threadId)
    }

    fun isThreadConnected(threadId: String): Boolean {
        if (threadId.isBlank()) return false
        if (_activeThreadId.value == threadId && _isConnected.value) return true
        return secondaryConnections[threadId]?.isConnected == true
    }

    fun isThreadConnecting(threadId: String): Boolean {
        if (threadId.isBlank()) return false
        if (_activeThreadId.value == threadId && _isConnecting.value) return true
        return secondaryConnections[threadId]?.isConnecting == true
    }

    fun remoteSpeakerForThread(threadId: String): String? {
        if (threadId.isBlank()) return null
        if (_activeThreadId.value == threadId) return _remoteSpeakingName.value
        return secondaryConnections[threadId]?.remoteSpeakerName
    }

    private fun refreshActivePttSessionsState() {
        val list = mutableListOf<ActivePttSessionInfo>()
        val primaryTid = _activeThreadId.value
        if (!primaryTid.isNullOrBlank() &&
            (_isConnected.value || _isConnecting.value || _isReconnectingAudio.value)
        ) {
            list += ActivePttSessionInfo(
                threadId = primaryTid,
                peerName = _activePeerName.value.ifBlank {
                    threadPeerNameById[primaryTid].orEmpty().ifBlank { "Private Chat" }
                },
                isConnected = _isConnected.value,
                isConnecting = _isConnecting.value || _isReconnectingAudio.value,
                isListenOnly = _isListenOnlyMode.value,
                isPrimary = true,
                remoteSpeakerName = _remoteSpeakingName.value
            )
        }
        secondaryConnections.values
            .filter { it.threadId != primaryTid && (it.isConnected || it.isConnecting || it.isReconnecting) }
            .sortedBy { it.peerName.lowercase(Locale.US) }
            .forEach { sec ->
                list += ActivePttSessionInfo(
                    threadId = sec.threadId,
                    peerName = sec.peerName.ifBlank {
                        threadPeerNameById[sec.threadId].orEmpty().ifBlank { "Private Chat" }
                    },
                    isConnected = sec.isConnected,
                    isConnecting = sec.isConnecting,
                    isListenOnly = sec.listenOnly,
                    isPrimary = false,
                    remoteSpeakerName = sec.remoteSpeakerName
                )
            }
        _activePttSessions.value = list
    }

    fun hasAnotherActivePttSession(targetThreadId: String): Boolean {
        val activeTid = _activeThreadId.value
        val active = _isConnected.value || _isConnecting.value
        if (active && !activeTid.isNullOrBlank() && activeTid != targetThreadId) {
            return true
        }
        if (secondaryConnections.keys.any { it.isNotBlank() && it != targetThreadId }) {
            return true
        }
        val otherOptedIn = _userOptedInPttThreadIds.value.any { tid ->
            tid.isNotBlank() &&
                tid != targetThreadId &&
                tid !in _pendingDisablePttThreadIds.value
        }
        if (otherOptedIn) return true
        return hasActiveLivePttSession(excludeThreadId = targetThreadId)
    }

    fun activePttConflictPeerName(excludeThreadId: String): String {
        val activeTid = _activeThreadId.value
        if ((_isConnected.value || _isConnecting.value) && !activeTid.isNullOrBlank() && activeTid != excludeThreadId) {
            return _activePeerName.value.ifBlank {
                threadPeerNameById[activeTid].orEmpty().ifBlank { "another chat" }
            }
        }
        val otherSecondary = secondaryConnections.values.firstOrNull { it.threadId != excludeThreadId }
        if (otherSecondary != null) {
            return otherSecondary.peerName.ifBlank {
                threadPeerNameById[otherSecondary.threadId].orEmpty().ifBlank { "another chat" }
            }
        }
        val otherOptedInId = _userOptedInPttThreadIds.value.firstOrNull { tid ->
            tid.isNotBlank() &&
                tid != excludeThreadId &&
                tid !in _pendingDisablePttThreadIds.value
        }
        if (!otherOptedInId.isNullOrBlank()) {
            return threadPeerNameById[otherOptedInId].orEmpty().ifBlank { "another chat" }
        }
        return resolveActiveLivePttSession(excludeThreadId)?.second?.ifBlank { "another chat" } ?: "another chat"
    }

    fun syncPttRestrictionState(
        context: Context,
        userId: String,
        serverSuspendedUntilMillis: Long,
        isAdmin: Boolean,
        isStaffOrAdmin: Boolean = isAdmin
    ) {
        val appContext = context.applicationContext
        isPttSpamExemptAdmin = isAdmin
        isStaffOrAdminUnlimitedPtt = isStaffOrAdmin || isAdmin
        if (!hasStaffUnlimitedPtt() && secondaryConnections.isNotEmpty()) {
            disconnectAllSecondaryConnectionsInternal()
            refreshActivePttSessionsState()
        }
        if (isAdmin) {
            _pttSuspendedUntilMillis.value = 0L
            lastObservedServerPttSuspensionUntil = 0L
            return
        }
        val nowMs = System.currentTimeMillis()
        val wasServerSuspended = lastObservedServerPttSuspensionUntil > nowMs
        if (serverSuspendedUntilMillis > nowMs) {
            lastObservedServerPttSuspensionUntil = serverSuspendedUntilMillis
            _pttSuspendedUntilMillis.value = serverSuspendedUntilMillis
            if (userId.isNotBlank()) {
                DirectMessageNotificationPrefs.setLocalPttSuspendedUntilMillis(
                    appContext,
                    userId,
                    serverSuspendedUntilMillis
                )
            }
            if ((_isConnected.value || _isConnecting.value) && !_isListenOnlyMode.value) {
                disconnect(appContext)
            }
        } else {
            val justSelfApplied = (nowMs - lastSelfAppliedPttSuspensionAtMs) < 12_000L
            if (wasServerSuspended || !justSelfApplied) {
                if (userId.isNotBlank()) {
                    val localUntil = DirectMessageNotificationPrefs.getLocalPttSuspendedUntilMillis(appContext, userId)
                    if (wasServerSuspended || localUntil > 0L) {
                        DirectMessageNotificationPrefs.clearPttSpamState(appContext, userId)
                        synchronized(recentLivePttPressElapsedMs) {
                            recentLivePttPressElapsedMs.clear()
                        }
                    }
                }
                _pttSuspendedUntilMillis.value = 0L
                lastObservedServerPttSuspensionUntil = 0L
            }
        }
    }

    fun getActivePttSuspensionUntilMillis(context: Context, userId: String = cachedMyUserId): Long {
        if (isPttSpamExemptAdmin) return 0L
        val nowMs = System.currentTimeMillis()
        val memUntil = _pttSuspendedUntilMillis.value
        val prefUntil = if (userId.isNotBlank()) {
            DirectMessageNotificationPrefs.getLocalPttSuspendedUntilMillis(context.applicationContext, userId)
        } else 0L
        val effective = maxOf(memUntil, prefUntil)
        return if (effective > nowMs) effective else 0L
    }

    private fun formatRemainingSuspensionTime(untilMs: Long): String {
        val remainingMs = (untilMs - System.currentTimeMillis()).coerceAtLeast(60_000L)
        val totalMinutes = remainingMs / 60_000L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0L && minutes > 0L -> "${hours}h ${minutes}m"
            hours > 0L -> "${hours}h"
            else -> "${minutes.coerceAtLeast(1L)}m"
        }
    }

    /**
     * Public entry point for PTT Live connect/toggle buttons so rapidly tapping the PTT Live
     * toggle button is also guarded by the Warning -> 24-hour suspension anti-spam policy.
     */
    fun checkLivePttAntiSpam(
        context: Context,
        userId: String,
        threadId: String
    ): Boolean = checkAndHandleRapidLivePttPress(
        appContext = context.applicationContext,
        uid = userId.ifBlank { cachedMyUserId },
        threadId = threadId
    )

    /**
     * Enforces anti-spam rapid-tap protection for PTT Live button presses.
     * - If already suspended from PTT Live: blocks immediately & notifies user.
     * - 1st rapid-tap burst (>=4 presses in 5s): blocks press & shows a clear warning.
     * - 2nd rapid-tap burst after warning: suspends PTT Live for 24 hours, disconnects live PTT,
     *   and saves the 24h PTT feature suspension to Firestore so Staff or Admin can lift it.
     */
    private fun checkAndHandleRapidLivePttPress(
        appContext: Context,
        uid: String,
        threadId: String
    ): Boolean {
        val activeSuspendedUntil = getActivePttSuspensionUntilMillis(appContext, uid)
        if (activeSuspendedUntil > 0L) {
            val leftLabel = formatRemainingSuspensionTime(activeSuspendedUntil)
            _pttSpamAlertEvents.tryEmit(
                PttSpamAlertEvent(
                    isSuspended = true,
                    suspendedUntilMillis = activeSuspendedUntil,
                    title = "PTT Live Suspended",
                    message = "Your PTT Live access is suspended ($leftLabel remaining) due to rapidly pressing the PTT Live button. A Staff member or Admin can lift this suspension."
                )
            )
            _limitReachedEvents.tryEmit("PTT Live is suspended ($leftLabel remaining). Staff or Admin can lift it.")
            if ((_isConnected.value || _isConnecting.value) && !_isListenOnlyMode.value) {
                disconnect(appContext)
            }
            return false
        }
        if (isPttSpamExemptAdmin) return true

        val resolvedUid = uid.ifBlank { Firebase.auth.currentUser?.uid.orEmpty() }
        val triggerOutcome: Int = synchronized(recentLivePttPressElapsedMs) {
            val elapsed = SystemClock.elapsedRealtime()
            if (elapsed < pttSpamGraceCooldownUntilElapsedMs) {
                return@synchronized -1 // Block quietly during brief 3s post-warning cooldown
            }
            val cutoff = elapsed - PTT_RAPID_PRESS_WINDOW_MS
            while (recentLivePttPressElapsedMs.isNotEmpty() && recentLivePttPressElapsedMs.first() < cutoff) {
                recentLivePttPressElapsedMs.removeFirst()
            }
            recentLivePttPressElapsedMs.addLast(elapsed)
            if (recentLivePttPressElapsedMs.size < PTT_RAPID_PRESS_THRESHOLD) {
                return@synchronized 0 // Allowed
            }
            recentLivePttPressElapsedMs.clear()
            val nowMs = System.currentTimeMillis()
            val priorWarningAt = DirectMessageNotificationPrefs.getPttSpamWarningAtMillis(appContext, resolvedUid)
            val hasActiveWarning = priorWarningAt > 0L && (nowMs - priorWarningAt) < PTT_SPAM_WARNING_TTL_MS
            if (!hasActiveWarning) {
                DirectMessageNotificationPrefs.setPttSpamWarningAtMillis(appContext, resolvedUid, nowMs)
                pttSpamGraceCooldownUntilElapsedMs = elapsed + PTT_SPAM_POST_WARNING_GRACE_MS
                1 // First offense -> Warning
            } else {
                DirectMessageNotificationPrefs.setPttSpamWarningAtMillis(appContext, resolvedUid, 0L)
                2 // Second offense -> 24h PTT Live suspension
            }
        }

        return when (triggerOutcome) {
            0 -> true
            -1 -> false
            1 -> {
                _pttSpamAlertEvents.tryEmit(
                    PttSpamAlertEvent(
                        isSuspended = false,
                        suspendedUntilMillis = 0L,
                        title = "PTT Live Rapid-Tap Warning",
                        message = "Please do not rapidly hit the PTT Live button. If you do this again, you will be suspended from using PTT Live for 24 hours."
                    )
                )
                _limitReachedEvents.tryEmit("Warning: Do not rapidly hit PTT Live or you will be suspended for 24 hours.")
                false
            }
            else -> {
                val nowMs = System.currentTimeMillis()
                val untilMs = nowMs + PTT_SPAM_SUSPENSION_DURATION_MS
                lastSelfAppliedPttSuspensionAtMs = nowMs
                _pttSuspendedUntilMillis.value = untilMs
                if (resolvedUid.isNotBlank()) {
                    DirectMessageNotificationPrefs.setLocalPttSuspendedUntilMillis(appContext, resolvedUid, untilMs)
                }
                _pttSpamAlertEvents.tryEmit(
                    PttSpamAlertEvent(
                        isSuspended = true,
                        suspendedUntilMillis = untilMs,
                        title = "PTT Live Suspended (24 Hours)",
                        message = "You rapidly pressed the PTT Live button again after a warning. Your PTT Live access is now suspended for 24 hours. A Staff member or Admin can lift this suspension."
                    )
                )
                _limitReachedEvents.tryEmit("PTT Live suspended for 24 hours due to rapid tapping. Staff or Admin can lift it.")
                disconnect(appContext)
                persistSelfPttSpamSuspensionInFirestore(appContext, resolvedUid, threadId, untilMs)
                false
            }
        }
    }

    private fun persistSelfPttSpamSuspensionInFirestore(
        appContext: Context,
        uid: String,
        threadId: String,
        untilMs: Long
    ) {
        if (uid.isBlank()) return
        scope.launch(Dispatchers.IO) {
            runCatching {
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val userRef = db.collection("users").document(uid)
                val snap = userRef.get().await()
                val existing = snap.toObject(UserProfile::class.java)?.featureSuspensions.orEmpty()
                val currentPttUntil = existing[RestrictableFeature.PTT.key] ?: 0L
                val safeUntil = maxOf(currentPttUntil + 1_000L, untilMs)
                val updatedSuspensions = existing.toMutableMap().apply {
                    this[RestrictableFeature.PTT.key] = safeUntil
                }
                userRef.update(
                    mapOf(
                        "featureSuspensions" to updatedSuspensions,
                        "suspensionReason" to "Suspended from PTT Live for 24 hours due to rapidly pressing the PTT Live button.",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                if (threadId.isNotBlank()) {
                    runCatching {
                        db.collection("directThreads").document(threadId).update(
                            mapOf(
                                "pttEnabledUserIds" to FieldValue.arrayRemove(uid),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "Could not persist 24h PTT spam suspension to Firestore", err)
            }
        }
    }

    /** Emits threadId whenever the user completes a live PTT transmission clip. */
    private val _completedPttThreadEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val completedPttThreadEvents: SharedFlow<String> = _completedPttThreadEvents.asSharedFlow()

    /** Emits (threadId, cleanText) when a PTT Voice-to-Text reply is delivered. */
    private val _vttMessageSentEvents = MutableSharedFlow<Pair<String, String>>(extraBufferCapacity = 8)
    val vttMessageSentEvents: SharedFlow<Pair<String, String>> = _vttMessageSentEvents.asSharedFlow()

    private val _remoteSpeakingName = MutableStateFlow<String?>(null)
    val remoteSpeakingName: StateFlow<String?> = _remoteSpeakingName.asStateFlow()

    private val _remoteSpeakingUserId = MutableStateFlow<String?>(null)
    val remoteSpeakingUserId: StateFlow<String?> = _remoteSpeakingUserId.asStateFlow()

    private val _remoteSpeakingTier = MutableStateFlow(StaffTier.USER)
    val remoteSpeakingTier: StateFlow<StaffTier> = _remoteSpeakingTier.asStateFlow()

    private val _activeThreadIsGroup = MutableStateFlow(false)
    val activeThreadIsGroup: StateFlow<Boolean> = _activeThreadIsGroup.asStateFlow()

    private val threadParticipantNamesByThreadId = ConcurrentHashMap<String, Map<String, String>>()
    private val threadIsGroupById = ConcurrentHashMap<String, Boolean>()

    private val _isAppInBackground = MutableStateFlow(false)
    val isAppInBackground: StateFlow<Boolean> = _isAppInBackground.asStateFlow()

    private val _activePttTheme = MutableStateFlow(PttThemeStyle.CLASSIC)
    val activePttTheme: StateFlow<PttThemeStyle> = _activePttTheme.asStateFlow()

    private val _activePttChirp = MutableStateFlow(PttChirpStyle.STANDARD)
    val activePttChirp: StateFlow<PttChirpStyle> = _activePttChirp.asStateFlow()

    /** True = Loudspeaker (built-in speakerphone), False = Regular phone speaker (earpiece). */
    private val _isLoudspeakerEnabled = MutableStateFlow(true)
    val isLoudspeakerEnabled: StateFlow<Boolean> = _isLoudspeakerEnabled.asStateFlow()

    /** True = Incoming PTT voice audio is silenced; alerts and PTT beeps still come through. */
    private val _isPttSilentMode = MutableStateFlow(false)
    val isPttSilentMode: StateFlow<Boolean> = _isPttSilentMode.asStateFlow()

    /**
     * True = Chat-tab global PTT Mute mode is active: all incoming live PTT audio is muted on
     * this device AND every DM/group DM marks this user in `pttDndUserIds` so remote senders'
     * PTT transmissions are automatically converted and delivered as Voice-to-Text messages.
     */
    private val _isIncomingPttMutedToVtt = MutableStateFlow(false)
    val isIncomingPttMutedToVtt: StateFlow<Boolean> = _isIncomingPttMutedToVtt.asStateFlow()
    private val autoSyncedIncomingMuteThreadIds = ConcurrentHashMap.newKeySet<String>()

    /** True = Incoming PTT Beep noises are also silenced. */
    private val _isBeepSilenced = MutableStateFlow(false)
    val isBeepSilenced: StateFlow<Boolean> = _isBeepSilenced.asStateFlow()

    /** True = Floating PTT overlay / bubble is enabled (hides bottom Hold-to-Talk bar in DM). */
    private val _isFloatingPttEnabled = MutableStateFlow(true)
    val isFloatingPttEnabled: StateFlow<Boolean> = _isFloatingPttEnabled.asStateFlow()

    /**
     * Opt-in toggle (default OFF) for displaying the compact SYSTEM_ALERT_WINDOW floating PTT
     * bubble when VOX is in the background during an active PTT session.
     */
    private val _isBackgroundFloatingPttBubbleEnabled = MutableStateFlow(false)
    val isBackgroundFloatingPttBubbleEnabled: StateFlow<Boolean> =
        _isBackgroundFloatingPttBubbleEnabled.asStateFlow()

    data class FloatingClosePrompt(
        val threadId: String,
        val peerName: String
    )

    /** Non-null when the user tapped X on the floating PTT button and we should ask whether to end PTT or keep it docked in DM. */
    private val _pendingFloatingClosePrompt = MutableStateFlow<FloatingClosePrompt?>(null)
    val pendingFloatingClosePrompt: StateFlow<FloatingClosePrompt?> = _pendingFloatingClosePrompt.asStateFlow()

    /**
     * When the user closes the floating PTT button and chooses NOT to end the PTT stream,
     * this holds the thread ID so the floating overlay stays hidden and a matching 68dp circle
     * PTT button docks at the bottom-right of that Private DM (double-tap to float again).
     */
    private val _floatingButtonDockedThreadId = MutableStateFlow<String?>(null)
    val floatingButtonDockedThreadId: StateFlow<String?> = _floatingButtonDockedThreadId.asStateFlow()

    /** True = User enabled PTT Voice-to-Text so outgoing PTT also posts a voice-to-text message. */
    private val _isPttVoiceToTextEnabled = MutableStateFlow(false)
    val isPttVoiceToTextEnabled: StateFlow<Boolean> = _isPttVoiceToTextEnabled.asStateFlow()

    /** True = Lock-Screen Do Not Disturb is active: incoming PTT audio is muted & converted to voice-to-text. */
    private val _isLockScreenDndEnabled = MutableStateFlow(false)
    val isLockScreenDndEnabled: StateFlow<Boolean> = _isLockScreenDndEnabled.asStateFlow()

    /** True = Lock-Screen PTT overlay can launch when the screen locks during active PTT. */
    private val _isLockScreenPttEnabled = MutableStateFlow(true)
    val isLockScreenPttEnabled: StateFlow<Boolean> = _isLockScreenPttEnabled.asStateFlow()

    /** True = Hardware Volume Down button acts as Push-to-Talk while PTT is active. */
    private val _isVolumeDownPttEnabled = MutableStateFlow(true)
    val isVolumeDownPttEnabled: StateFlow<Boolean> = _isVolumeDownPttEnabled.asStateFlow()

    /** DM thread IDs where the user enabled "Always PTT" (keeps session open even when alone; releases Vol- when alone). */
    private val _alwaysPttThreadIds = MutableStateFlow<Set<String>>(emptySet())
    val alwaysPttThreadIds: StateFlow<Set<String>> = _alwaysPttThreadIds.asStateFlow()

    /** True while an active live PTT session has no other participants connected (local user is solo). */
    private val _isSoloInActivePttSession = MutableStateFlow(false)
    val isSoloInActivePttSession: StateFlow<Boolean> = _isSoloInActivePttSession.asStateFlow()

    /** True = User temporarily opened a volume panel (Lock screen, banner V, or DM volume bar) so Volume keys adjust phone volume instead of PTT. */
    private val volumeAdjustActiveSources = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private val _isLockScreenVolumeAdjustActive = MutableStateFlow(false)
    val isLockScreenVolumeAdjustActive: StateFlow<Boolean> = _isLockScreenVolumeAdjustActive.asStateFlow()

    /** True while MainActivity.dispatchKeyEvent is actively handling a foreground hardware Volume Down press. */
    @Volatile
    var isForegroundKeyVolumeDownHeld: Boolean = false

    /** Elapsed-realtime timestamp of the latest foreground MainActivity.dispatchKeyEvent Volume Down event. */
    @Volatile
    var lastForegroundKeyVolumeDownMs: Long = 0L

    /** Max gap between two quick presses of Volume Down or Volume Up to unlock quick volume adjustment. */
    const val QUICK_VOLUME_DOUBLE_PRESS_WINDOW_MS: Long = 400L

    /** Grace window after double-pressing a volume key during which Volume Down/Up freely adjust phone volume. */
    const val QUICK_VOLUME_ADJUST_GRACE_MS: Long = 2_500L

    @Volatile
    private var lastQuickVolumeDownPressMs: Long = 0L

    @Volatile
    private var lastQuickVolumeUpPressMs: Long = 0L

    @Volatile
    private var quickVolumeAdjustUntilMs: Long = 0L

    fun isQuickVolumeAdjustWindowActive(nowMs: Long = SystemClock.elapsedRealtime()): Boolean =
        nowMs < quickVolumeAdjustUntilMs

    fun extendQuickVolumeAdjustWindow(nowMs: Long = SystemClock.elapsedRealtime()) {
        quickVolumeAdjustUntilMs = nowMs + QUICK_VOLUME_ADJUST_GRACE_MS
    }

    /**
     * Checks a fresh hardware Volume Down press (`repeatCount == 0` or non-held background press).
     * Returns true when a quick double-press is detected OR the temporary volume-adjust grace window
     * is currently active, cancelling any in-progress PTT / VTT / Voice Note started by press #1 so
     * the caller can lower phone volume immediately.
     */
    fun onVolumeDownHardwarePressCheckQuickVolume(
        context: Context,
        nowMs: Long = SystemClock.elapsedRealtime()
    ): Boolean {
        if (nowMs < quickVolumeAdjustUntilMs) {
            extendQuickVolumeAdjustWindow(nowMs)
            lastQuickVolumeDownPressMs = 0L
            return true
        }
        val prevMs = lastQuickVolumeDownPressMs
        if (prevMs > 0L && (nowMs - prevMs) in 1L..QUICK_VOLUME_DOUBLE_PRESS_WINDOW_MS) {
            lastQuickVolumeDownPressMs = 0L
            lastQuickVolumeUpPressMs = 0L
            extendQuickVolumeAdjustWindow(nowMs)
            cancelActiveHardwarePttForVolumeAdjust(context)
            return true
        }
        lastQuickVolumeDownPressMs = nowMs
        return false
    }

    /**
     * Checks a fresh hardware Volume Up press (`repeatCount == 0` or background adjust).
     * Returns true when a quick double-press is detected OR the temporary volume-adjust grace window
     * is currently active, cancelling any active PTT / VTT / Voice Note and unlocking the shared
     * volume-adjust grace window so both Volume Up and Volume Down adjust volume smoothly.
     */
    fun onVolumeUpHardwarePressCheckQuickVolume(
        context: Context,
        nowMs: Long = SystemClock.elapsedRealtime()
    ): Boolean {
        if (nowMs < quickVolumeAdjustUntilMs) {
            extendQuickVolumeAdjustWindow(nowMs)
            lastQuickVolumeUpPressMs = 0L
            return true
        }
        val prevMs = lastQuickVolumeUpPressMs
        if (prevMs > 0L && (nowMs - prevMs) in 1L..QUICK_VOLUME_DOUBLE_PRESS_WINDOW_MS) {
            lastQuickVolumeUpPressMs = 0L
            lastQuickVolumeDownPressMs = 0L
            extendQuickVolumeAdjustWindow(nowMs)
            cancelActiveHardwarePttForVolumeAdjust(context)
            return true
        }
        lastQuickVolumeUpPressMs = nowMs
        return false
    }

    /**
     * Immediately aborts any PTT transmission, Voice-to-Text capture, or Voice Note recording
     * without sending a message or audio clip so a quick double-press volume gesture stays clean.
     */
    fun cancelActiveHardwarePttForVolumeAdjust(context: Context) {
        hardwarePttStoppedOnDown = false
        activeHardwareTargetId = null
        if (_isRecordingVolVoiceNote.value) {
            cancelVolumeDownVoiceNote()
        }
        if (pttSpeechCapturing || _isVoiceToTextOnlyTransmitting.value) {
            cancelPttSpeechCapture()
        }
        cancelPttClipCapture()
        if (_isTransmitting.value) {
            setTransmitting(
                context = context,
                transmitting = false,
                keepListeningIfNotReady = false
            )
        }
    }

    /**
     * Steps the active phone audio stream up or down with the native system volume slider UI.
     */
    fun adjustActiveStreamVolume(context: Context, direction: Int) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        runCatching {
            val inVoiceCall = PrivateVoiceCallSessionManager.isVoiceCallActive.value
            val inLivePtt = _isConnected.value || _isConnecting.value
            val useVoiceStream = inVoiceCall ||
                (inLivePtt && !isActiveSessionUsingMediaAudioType()) ||
                am.mode == AudioManager.MODE_IN_COMMUNICATION ||
                am.mode == AudioManager.MODE_IN_CALL
            when {
                useVoiceStream -> am.adjustStreamVolume(
                    AudioManager.STREAM_VOICE_CALL,
                    direction,
                    AudioManager.FLAG_SHOW_UI
                )
                inLivePtt -> am.adjustStreamVolume(
                    AudioManager.STREAM_MUSIC,
                    direction,
                    AudioManager.FLAG_SHOW_UI
                )
                else -> am.adjustSuggestedStreamVolume(
                    direction,
                    AudioManager.USE_DEFAULT_STREAM_TYPE,
                    AudioManager.FLAG_SHOW_UI
                )
            }
        }
    }

    /** True while LockScreenPttActivity is actively displayed so background/floating overlays never draw on the lock screen. */
    private val _isLockScreenOpen = MutableStateFlow(com.example.notifications.VoxStageNotificationState.isLockScreenOpen)
    val isLockScreenOpen: StateFlow<Boolean> = _isLockScreenOpen.asStateFlow()

    /**
     * Set by PrivateCallForegroundService when background Volume Down PTT needs AudioManager.MODE_NORMAL
     * so an active MediaSession VolumeProvider intercepts hardware Volume Down without lowering phone volume.
     */
    @Volatile
    var suppressInCommModeForBgVolumePtt: Boolean = false

    fun isActiveSessionUsingMediaAudioType(): Boolean {
        if (!_isConnected.value && !_isConnecting.value) return true
        return liveKitManager?.isUsingMediaAudioType != false
    }

    fun shouldUseNormalModeForBackgroundVolumePtt(): Boolean =
        suppressInCommModeForBgVolumePtt &&
            !_isLockScreenOpen.value &&
            _isVolumeDownPttEnabled.value &&
            (_isConnected.value || _isConnecting.value) &&
            !_isAllPttPausedForVoiceCall.value &&
            !_isListenOnlyMode.value &&
            !(_isSoloInActivePttSession.value && isThreadAlwaysPtt(_activeThreadId.value)) &&
            !_isLockScreenVolumeAdjustActive.value &&
            !PrivateVoiceCallSessionManager.isVoiceCallActive.value &&
            AudioOutputRouteManager.currentRoute.value == AudioOutputRoute.SPEAKER

    fun loadAlwaysPttThreadsForUser(context: Context, userId: String) {
        if (userId.isBlank()) {
            _alwaysPttThreadIds.value = emptySet()
            return
        }
        val appContext = context.applicationContext
        val loaded = DirectMessageNotificationPrefs.getAlwaysPttThreadIds(
            appContext,
            userId
        )
        _alwaysPttThreadIds.value = loaded
        recomputeSoloPttState(appContext)
        syncAlwaysPttSummaryAndThreadsToFirestore(appContext, userId, loaded)
    }

    fun isThreadAlwaysPtt(threadId: String?): Boolean {
        val tid = threadId?.trim().orEmpty()
        return tid.isNotBlank() && tid in _alwaysPttThreadIds.value
    }

    data class AlwaysPttToggleResult(
        val success: Boolean,
        val enabled: Boolean,
        val activeCount: Int,
        val maxAllowed: Int,
        val errorMessage: String? = null
    )

    fun alwaysPttLimitMessage(maxAllowed: Int, tierLabel: String = ""): String {
        val cleanTier = tierLabel.trim()
        return when {
            maxAllowed <= 1 ->
                "Free users can only have 1 DM selected for Always PTT (1/1). Upgrade to VOX Pro (3) or VIP Pro (5), or turn off Always PTT on another DM."
            maxAllowed <= 3 ->
                "${cleanTier.ifBlank { "VOX Pro" }} allows up to $maxAllowed DMs for Always PTT ($maxAllowed/$maxAllowed). Upgrade to VIP Pro for 5, or turn off Always PTT on another DM."
            else ->
                "${cleanTier.ifBlank { "VIP Pro" }} allows up to $maxAllowed DMs for Always PTT ($maxAllowed/$maxAllowed). Turn off Always PTT on another DM first."
        }
    }

    fun pruneAlwaysPttThreadsForUser(
        context: Context,
        userId: String,
        validThreadIds: Set<String>
    ) {
        if (userId.isBlank() || validThreadIds.isEmpty()) return
        val current = _alwaysPttThreadIds.value
        val pruned = current.filter { it in validThreadIds }.toSet()
        if (pruned.size != current.size) {
            _alwaysPttThreadIds.value = pruned
            DirectMessageNotificationPrefs.setAlwaysPttThreadIds(
                context.applicationContext,
                userId,
                pruned
            )
            recomputeSoloPttState(context.applicationContext)
        }
    }

    fun setThreadAlwaysPtt(
        context: Context,
        threadId: String,
        enabled: Boolean,
        userId: String = cachedMyUserId.ifBlank { Firebase.auth.currentUser?.uid.orEmpty() },
        maxAllowed: Int = Int.MAX_VALUE,
        tierLabel: String = "",
        validThreadIds: Set<String>? = null
    ): AlwaysPttToggleResult {
        val tid = threadId.trim()
        val effectiveMax = maxAllowed.coerceAtLeast(1)
        if (tid.isBlank()) {
            return AlwaysPttToggleResult(
                success = false,
                enabled = false,
                activeCount = _alwaysPttThreadIds.value.size,
                maxAllowed = effectiveMax,
                errorMessage = "Invalid DM thread."
            )
        }
        val appContext = context.applicationContext
        val currentBase = if (!validThreadIds.isNullOrEmpty()) {
            val pruned = _alwaysPttThreadIds.value.filter { it in validThreadIds }.toSet()
            if (pruned.size != _alwaysPttThreadIds.value.size) {
                _alwaysPttThreadIds.value = pruned
                if (userId.isNotBlank()) {
                    DirectMessageNotificationPrefs.setAlwaysPttThreadIds(appContext, userId, pruned)
                }
            }
            pruned
        } else {
            _alwaysPttThreadIds.value
        }

        if (enabled && tid !in currentBase && currentBase.size >= effectiveMax) {
            return AlwaysPttToggleResult(
                success = false,
                enabled = false,
                activeCount = currentBase.size,
                maxAllowed = effectiveMax,
                errorMessage = alwaysPttLimitMessage(effectiveMax, tierLabel)
            )
        }

        val updated = if (enabled) currentBase + tid else currentBase - tid
        _alwaysPttThreadIds.value = updated
        if (userId.isNotBlank()) {
            DirectMessageNotificationPrefs.setAlwaysPttThreadIds(appContext, userId, updated)
            syncAlwaysPttToFirestore(
                appContext = appContext,
                uid = userId,
                threadId = tid,
                enabled = enabled,
                hasAnyAlwaysPtt = updated.isNotEmpty()
            )
        }
        recomputeSoloPttState(appContext)
        VoxPttWidgetProvider.requestUpdate(appContext)
        if (!enabled &&
            _activeThreadId.value == tid &&
            (_isConnected.value || _isConnecting.value) &&
            _isSoloInActivePttSession.value &&
            activeSessionHadOtherParticipant
        ) {
            triggerSoloSessionAutoEnd(appContext, tid, "always_ptt_disabled_while_solo")
        }
        return AlwaysPttToggleResult(
            success = true,
            enabled = enabled,
            activeCount = updated.size,
            maxAllowed = effectiveMax
        )
    }

    private fun syncAlwaysPttToFirestore(
        appContext: Context,
        uid: String,
        threadId: String?,
        enabled: Boolean?,
        hasAnyAlwaysPtt: Boolean
    ) {
        if (uid.isBlank()) return
        scope.launch(Dispatchers.IO) {
            runCatching {
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                if (!threadId.isNullOrBlank() && enabled != null) {
                    val ref = db.collection("directThreads").document(threadId)
                    val snap = ref.get().await()
                    val thread = snap.toObject(DirectThread::class.java)
                    if (thread != null &&
                        thread.participantIds.contains(uid) &&
                        !thread.hasAnyBlock() &&
                        !thread.isUserKicked(uid)
                    ) {
                        val currentList = thread.alwaysPttUserIds
                        val nextList = if (enabled) {
                            (currentList + uid).distinct()
                        } else {
                            currentList.filter { it != uid }
                        }
                        if (nextList != currentList) {
                            ref.update(
                                mapOf(
                                    "alwaysPttUserIds" to nextList,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                }
                runCatching {
                    db.collection("userDirectory").document(uid).update(
                        mapOf(
                            "alwaysPttEnabled" to hasAnyAlwaysPtt,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        }
    }

    private fun syncAlwaysPttSummaryAndThreadsToFirestore(
        appContext: Context,
        uid: String,
        enabledThreadIds: Set<String>
    ) {
        if (uid.isBlank()) return
        scope.launch(Dispatchers.IO) {
            runCatching {
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                runCatching {
                    db.collection("userDirectory").document(uid).update(
                        mapOf(
                            "alwaysPttEnabled" to enabledThreadIds.isNotEmpty(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                enabledThreadIds.take(6).forEach { tid ->
                    runCatching {
                        val ref = db.collection("directThreads").document(tid)
                        val thread = ref.get().await().toObject(DirectThread::class.java) ?: return@runCatching
                        if (thread.participantIds.contains(uid) &&
                            !thread.hasAnyBlock() &&
                            !thread.isUserKicked(uid) &&
                            !thread.alwaysPttUserIds.contains(uid)
                        ) {
                            ref.update(
                                mapOf(
                                    "alwaysPttUserIds" to (thread.alwaysPttUserIds + uid).distinct(),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                }
            }
        }
    }

    /**
     * Checks whether the user is currently in another PTT session, voice call, or video session
     * that conflicts with auto-connecting an Always PTT session on [targetThreadId].
     * Returns a human-readable session description if a conflict exists, or null if clear to auto-connect.
     */
    fun detectActiveSessionConflictForAlwaysPtt(
        targetThreadId: String,
        currentUserId: String,
        allThreads: List<DirectThread> = emptyList()
    ): String? {
        if (PrivateVoiceCallSessionManager.isVoiceCallActive.value ||
            PrivateVoiceCallSessionManager.isConnecting.value
        ) {
            val peer = PrivateVoiceCallSessionManager.activePeerName.value.ifBlank { "another user" }
            return "a voice call with $peer"
        }
        if (PrivateVoiceCallSessionManager.isCamActive.value ||
            GlobalFloatingVideoManager.activeSession.value != null
        ) {
            return "a live video session"
        }
        val activeRoom = ActiveRoomSessionManager.activeSession.value
        if (ActiveRoomSessionManager.isForegroundRoomCamActive.value ||
            ActiveRoomSessionManager.isForegroundRoomViewingLiveVideo.value ||
            activeRoom?.isCamActive == true
        ) {
            val roomLabel = activeRoom?.roomTitle?.takeIf { it.isNotBlank() }
            return if (roomLabel != null) "a live video session in $roomLabel" else "a live video session"
        }
        if (activeRoom != null) {
            val roomLabel = activeRoom.roomTitle.ifBlank { "Chat Room" }
            return "a live room session ($roomLabel)"
        }
        if (hasAnotherActivePttSession(targetThreadId)) {
            val peer = activePttConflictPeerName(targetThreadId).ifBlank { "another chat" }
            return "a PTT session with $peer"
        }
        val optedInOther = allThreads.firstOrNull { other ->
            other.id != targetThreadId &&
                other.id !in _pendingDisablePttThreadIds.value &&
                other.id in _userOptedInPttThreadIds.value &&
                (other.isPttEnabledFor(currentUserId) || other.isPttListenOnlyEnabledFor(currentUserId))
        }
        if (optedInOther != null) {
            val title = optedInOther.displayTitle(currentUserId).ifBlank { "another chat" }
            return "a PTT session with $title"
        }
        return null
    }

    private fun recomputeSoloPttState(appContext: Context? = null) {
        val activeTid = _activeThreadId.value
        val hasLive = (_isConnected.value || _isConnecting.value) && !activeTid.isNullOrBlank()
        if (!hasLive) {
            _isSoloInActivePttSession.value = false
            return
        }
        val liveKitOthers = liveKitManager?.remoteParticipantCount?.value ?: 0
        val firestoreOthers = threadPttPolicyById[activeTid]?.otherActivePttCount ?: 0
        val soloNow = (liveKitOthers <= 0 && firestoreOthers <= 0)
        _isSoloInActivePttSession.value = soloNow
        if (soloNow &&
            isThreadAlwaysPtt(activeTid) &&
            activeHardwareTargetId == "live_dm_ptt" &&
            _isTransmitting.value &&
            appContext != null
        ) {
            handleHardwarePttKey(appContext, pressed = false)
        }
    }

    fun setVolumeAdjustPanelOpen(sourceKey: String, open: Boolean) {
        synchronized(volumeAdjustActiveSources) {
            if (open) {
                volumeAdjustActiveSources.add(sourceKey)
            } else {
                volumeAdjustActiveSources.remove(sourceKey)
            }
            _isLockScreenVolumeAdjustActive.value = volumeAdjustActiveSources.isNotEmpty()
        }
    }

    fun setLockScreenVolumeAdjustActive(active: Boolean) {
        setVolumeAdjustPanelOpen("lock_screen", active)
    }

    fun setLockScreenOpen(context: Context, open: Boolean) {
        val appContext = context.applicationContext
        com.example.notifications.VoxStageNotificationState.isLockScreenOpen = open
        val changed = _isLockScreenOpen.value != open
        _isLockScreenOpen.value = open
        // If LockScreenPttActivity closed and MainActivity is NOT in the foreground (e.g., user
        // unlocked straight to their phone's main home screen or another app), MainActivity.onStop()
        // previously skipped setting _isAppInBackground because _isLockScreenOpen was true.
        // Immediately restore _isAppInBackground = true so the Live Transmitting banner appears.
        val backgroundFlipped = !open &&
            !com.example.notifications.VoxStageNotificationState.isMainActivityForeground &&
            !_isAppInBackground.value
        if (backgroundFlipped) {
            _isAppInBackground.value = true
        }
        if (!changed && !backgroundFlipped) return
        val tid = _activeThreadId.value
        val hasLive = _isConnected.value || _isConnecting.value || _isReconnectingAudio.value
        if (open && _isTransmitting.value) {
            // Do not leave banner hold transmission stuck if lock screen takes focus
            setTransmitting(appContext, false, threadId = tid)
        }
        if (PrivateCallForegroundService.isPttMode) {
            PrivateCallForegroundService.refreshOverlayVisibility(appContext)
        } else if (!open && !tid.isNullOrBlank() && hasLive) {
            PrivateCallForegroundService.startPtt(
                context = appContext,
                threadId = tid,
                peerName = _activePeerName.value,
                isTransmitting = _isTransmitting.value,
                showFloatingOverlay = shouldShowFloatingOverlayFor(tid)
            )
        }
    }

    internal fun syncBackgroundStateIfUnlockedAndNotForeground(): Boolean {
        if (!_isLockScreenOpen.value &&
            !com.example.notifications.VoxStageNotificationState.isMainActivityForeground &&
            !_isAppInBackground.value
        ) {
            _isAppInBackground.value = true
            return true
        }
        return false
    }

    /** True = Active DM thread requires auto voice-to-text (someone enabled VTT or DND in the thread). */
    private val _threadRequiresVoiceToText = MutableStateFlow(false)
    val threadRequiresVoiceToText: StateFlow<Boolean> = _threadRequiresVoiceToText.asStateFlow()

    /** True = Current user enabled Do Not Disturb inside the active Group DM thread. */
    private val _threadDndActiveForMe = MutableStateFlow(false)
    val threadDndActiveForMe: StateFlow<Boolean> = _threadDndActiveForMe.asStateFlow()

    /** True when every other participant in the active thread has Do Not Disturb turned on. */
    @Volatile
    private var allOtherRecipientsInDnd: Boolean = false

    private data class ThreadPttPolicy(
        val senderSelfVttOn: Boolean,
        val hasAnyLiveListener: Boolean,
        val anyNeedsVtt: Boolean,
        val allOthersInDnd: Boolean,
        val myDndActive: Boolean,
        val myListenOnlyOn: Boolean,
        val myPttEnabled: Boolean = false,
        val otherActivePttCount: Int = 0
    )

    private val threadPttPolicyById = ConcurrentHashMap<String, ThreadPttPolicy>()
    private val threadPeerNameById = ConcurrentHashMap<String, String>()

    /**
     * Resolves the user's currently active live PTT broadcast session (if any),
     * optionally excluding [excludeThreadId]. Ensures hardware Volume Down PTT
     * always transmits live audio to an active PTT session rather than falling back
     * to Voice-to-Text in an unrelated DM the user happens to be viewing.
     */
    fun resolveActiveLivePttSession(excludeThreadId: String? = null): Pair<String, String>? {
        val activeTid = _activeThreadId.value?.takeIf { it.isNotBlank() && it != excludeThreadId }
        if (activeTid != null && isUserOptedInPttForThread(activeTid)) {
            val activePolicy = threadPttPolicyById[activeTid]
            val activeConnectedBroadcast = (_isConnected.value || _isConnecting.value) && !_isListenOnlyMode.value
            val activePolicyLive = activePolicy != null &&
                activeTid !in _pendingDisablePttThreadIds.value &&
                activePolicy.myPttEnabled &&
                activePolicy.hasAnyLiveListener &&
                !activePolicy.senderSelfVttOn &&
                !activePolicy.myListenOnlyOn
            if (activeConnectedBroadcast || activePolicyLive) {
                val peer = _activePeerName.value.ifBlank {
                    threadPeerNameById[activeTid].orEmpty().ifBlank { "Private Chat" }
                }
                return activeTid to peer
            }
        }
        val fallbackEntry = threadPttPolicyById.entries.firstOrNull { (tid, policy) ->
            tid.isNotBlank() &&
                tid != excludeThreadId &&
                isUserOptedInPttForThread(tid) &&
                tid !in _pendingDisablePttThreadIds.value &&
                policy.myPttEnabled &&
                policy.hasAnyLiveListener &&
                !policy.senderSelfVttOn &&
                !policy.myListenOnlyOn
        } ?: return null
        val fallbackPeer = threadPeerNameById[fallbackEntry.key].orEmpty().ifBlank { "Private Chat" }
        return fallbackEntry.key to fallbackPeer
    }

    fun hasActiveLivePttSession(excludeThreadId: String? = null): Boolean =
        resolveActiveLivePttSession(excludeThreadId) != null

    /** True when the current LiveKit connection is listen-only (user can hear PTT audio without broadcasting back). */
    private val _isListenOnlyMode = MutableStateFlow(false)
    val isListenOnlyMode: StateFlow<Boolean> = _isListenOnlyMode.asStateFlow()

    /** True while an active press is capturing Voice-to-Text only (no live audio transmitted). */
    private val _isVoiceToTextOnlyTransmitting = MutableStateFlow(false)
    val isVoiceToTextOnlyTransmitting: StateFlow<Boolean> = _isVoiceToTextOnlyTransmitting.asStateFlow()

    /** Target thread ID currently capturing Voice-to-Text (even when another thread was previously active). */
    private val _vttTargetThreadId = MutableStateFlow<String?>(null)
    val vttTargetThreadId: StateFlow<String?> = _vttTargetThreadId.asStateFlow()

    /**
     * DM thread explicitly pinned by the user (via long-press in Chats) to receive all hardware
     * Volume Key Down Voice-to-Text messages while navigating anywhere in the app.
     * Automatically suppressed and cleared whenever a live PTT or Voice Call session is active.
     */
    private val _volumeDownVttTargetThreadId = MutableStateFlow<String?>(null)
    val volumeDownVttTargetThreadId: StateFlow<String?> = _volumeDownVttTargetThreadId.asStateFlow()

    private val _volumeDownVttTargetPeerName = MutableStateFlow("")
    val volumeDownVttTargetPeerName: StateFlow<String> = _volumeDownVttTargetPeerName.asStateFlow()

    /** True when the user chose to hide the idle bottom Vol- VTT banner while keeping Vol- VTT active. */
    private val _isVolVttBannerHidden = MutableStateFlow(false)
    val isVolVttBannerHidden: StateFlow<Boolean> = _isVolVttBannerHidden.asStateFlow()

    /**
     * Global Settings / PTT Controls option: when ON, Volume Key Down presses anywhere in the app
     * or on the lockscreen record & send a Voice Note to the active DM/Room/lockscreen chat
     * (unless the user is currently in a live PTT session, voice call session, or video session).
     */
    private val _isVolumeDownVoiceNoteEnabled = MutableStateFlow(false)
    val isVolumeDownVoiceNoteEnabled: StateFlow<Boolean> = _isVolumeDownVoiceNoteEnabled.asStateFlow()

    /**
     * DM thread explicitly pinned by the user (via long-press in Chats -> "Voice Notes")
     * so all hardware Volume Key Down presses record & send Voice Notes directly to that DM
     * while navigating anywhere in the app or lockscreen.
     */
    private val _volumeDownVoiceNoteTargetThreadId = MutableStateFlow<String?>(null)
    val volumeDownVoiceNoteTargetThreadId: StateFlow<String?> = _volumeDownVoiceNoteTargetThreadId.asStateFlow()

    private val _volumeDownVoiceNoteTargetPeerName = MutableStateFlow("")
    val volumeDownVoiceNoteTargetPeerName: StateFlow<String> = _volumeDownVoiceNoteTargetPeerName.asStateFlow()

    /** True when the user chose to hide the idle bottom Vol- Voice Note banner while keeping it active. */
    private val _isVolVoiceNoteBannerHidden = MutableStateFlow(false)
    val isVolVoiceNoteBannerHidden: StateFlow<Boolean> = _isVolVoiceNoteBannerHidden.asStateFlow()

    /** Live state for hardware Volume Down / lockscreen Voice Note recording & upload. */
    private val _isRecordingVolVoiceNote = MutableStateFlow(false)
    val isRecordingVolVoiceNote: StateFlow<Boolean> = _isRecordingVolVoiceNote.asStateFlow()

    private val _isSendingVolVoiceNote = MutableStateFlow(false)
    val isSendingVolVoiceNote: StateFlow<Boolean> = _isSendingVolVoiceNote.asStateFlow()

    private val _volVoiceNoteTargetId = MutableStateFlow<String?>(null)
    val volVoiceNoteTargetId: StateFlow<String?> = _volVoiceNoteTargetId.asStateFlow()

    private val _volVoiceNoteTargetLabel = MutableStateFlow("")
    val volVoiceNoteTargetLabel: StateFlow<String> = _volVoiceNoteTargetLabel.asStateFlow()

    private val _volVoiceNoteElapsedSec = MutableStateFlow(0)
    val volVoiceNoteElapsedSec: StateFlow<Int> = _volVoiceNoteElapsedSec.asStateFlow()

    data class SentDirectVoiceNoteEvent(
        val threadId: String,
        val messageId: String,
        val targetLabel: String,
        val previewText: String,
        val audioBase64: String,
        val durationSec: Long,
        val senderId: String,
        val senderName: String,
        val senderTier: String,
        val isGroup: Boolean,
        val participantCount: Int,
        val timestampMillis: Long
    )

    private val _voiceNoteSentEvents = MutableSharedFlow<Pair<String, Long>>(extraBufferCapacity = 8)
    val voiceNoteSentEvents: SharedFlow<Pair<String, Long>> = _voiceNoteSentEvents.asSharedFlow()

    private val _directVoiceNoteSentEvents = MutableSharedFlow<SentDirectVoiceNoteEvent>(extraBufferCapacity = 8)
    val directVoiceNoteSentEvents: SharedFlow<SentDirectVoiceNoteEvent> = _directVoiceNoteSentEvents.asSharedFlow()

    private val _voiceNoteErrorEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val voiceNoteErrorEvents: SharedFlow<String> = _voiceNoteErrorEvents.asSharedFlow()

    private var volVoiceNoteRecorder: VoiceNoteRecorder? = null
    private var volVoiceNoteTickerJob: Job? = null
    @Volatile
    private var volVoiceNoteStartedAtMs: Long = 0L
    @Volatile
    private var volVoiceNoteCustomCallback: ((RecordedVoiceNote) -> Unit)? = null
    @Volatile
    private var volVoiceNoteDmThreadId: String? = null

    fun setVolVttBannerHidden(context: Context, hidden: Boolean) {
        val appContext = context.applicationContext
        _isVolVttBannerHidden.value = hidden
        DirectMessageNotificationPrefs.setVolVttBannerHidden(appContext, hidden)
    }

    fun setVolVoiceNoteBannerHidden(context: Context, hidden: Boolean) {
        val appContext = context.applicationContext
        _isVolVoiceNoteBannerHidden.value = hidden
        DirectMessageNotificationPrefs.setVolVoiceNoteBannerHidden(appContext, hidden)
    }

    @Volatile
    private var cachedVolVoiceNoteAppContext: Context? = null

    private fun disableAllVoiceToTextModes(
        appContext: Context,
        extraThreadId: String? = null
    ) {
        clearVolumeDownVttTarget(syncThreadVtt = true)
        if (_isVoiceToTextOnlyTransmitting.value) {
            cancelPttSpeechCapture()
        }
        _isPttVoiceToTextEnabled.value = false
        _activeThreadSenderSelfVttOn.value = false
        DirectMessageNotificationPrefs.setPttVoiceToTextEnabled(appContext, false)
        val threadIdsToClear = listOfNotNull(
            extraThreadId?.takeIf { it.isNotBlank() },
            _activeThreadId.value?.takeIf { it.isNotBlank() }
        ).distinct()
        threadIdsToClear.forEach { tid ->
            setPttVoiceToTextForThread(appContext, tid, enabled = false)
            syncSelfThreadListFieldInFirestore(appContext, tid, "pttVoiceToTextUserIds", false)
        }
    }

    private fun disableAllVoiceNoteModes(appContext: Context) {
        cachedVolVoiceNoteAppContext = appContext
        val wasEnabled = _isVolumeDownVoiceNoteEnabled.value ||
            DirectMessageNotificationPrefs.isVolumeDownVoiceNoteEnabled(appContext)
        if (wasEnabled) {
            _isVolumeDownVoiceNoteEnabled.value = false
            DirectMessageNotificationPrefs.setVolumeDownVoiceNoteEnabled(appContext, false)
        }
        clearVolumeDownVoiceNoteTarget(syncGlobalEnabledOff = false)
        cancelVolumeDownVoiceNote()
    }

    fun setVolumeDownVoiceNoteEnabled(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        cachedVolVoiceNoteAppContext = appContext
        _isVolumeDownVoiceNoteEnabled.value = enabled
        DirectMessageNotificationPrefs.setVolumeDownVoiceNoteEnabled(appContext, enabled)
        if (enabled) {
            disableAllVoiceToTextModes(appContext)
            if (!DirectMessageNotificationPrefs.isVolumeDownPttEnabled(appContext)) {
                _isVolumeDownPttEnabled.value = true
                DirectMessageNotificationPrefs.setVolumeDownPttEnabled(appContext, true)
            }
            ensureVolumeDownPttStandbyIfEnabled(appContext)
        } else {
            clearVolumeDownVoiceNoteTarget(syncGlobalEnabledOff = false)
            cancelVolumeDownVoiceNote()
        }
        triggerPttHaptic(appContext)
    }

    /**
     * Resets "Vol- for Voice Note" back to OFF (and clears any pinned DM target / active capture)
     * on fresh install, login, or sign-out so the toggle is never auto-selected without user action.
     */
    fun resetVolumeDownVoiceNoteState(
        context: Context,
        clearInitializedUid: Boolean = false
    ) {
        val appContext = context.applicationContext
        _isVolumeDownVoiceNoteEnabled.value = false
        DirectMessageNotificationPrefs.setVolumeDownVoiceNoteEnabled(appContext, false)
        if (clearInitializedUid) {
            DirectMessageNotificationPrefs.setVolVoiceNoteInitializedUid(appContext, null)
        }
        clearVolumeDownVoiceNoteTarget()
        cancelVolumeDownVoiceNote()
    }

    fun rememberLastActiveDmForVoiceNote(
        context: Context,
        threadId: String,
        peerName: String,
        myUserId: String = cachedMyUserId,
        myDisplayName: String = cachedMyDisplayName
    ) {
        if (threadId.isBlank()) return
        val appContext = context.applicationContext
        val cleanPeer = peerName.ifBlank { "Private Chat" }
        if (myUserId.isNotBlank()) cachedMyUserId = myUserId
        if (myDisplayName.isNotBlank()) cachedMyDisplayName = myDisplayName
        threadPeerNameById[threadId] = cleanPeer
        saveLastSession(
            context = appContext,
            threadId = threadId,
            peerName = cleanPeer,
            myUserId = cachedMyUserId,
            myDisplayName = cachedMyDisplayName
        )
    }

    fun toggleVolumeDownVoiceNote(context: Context) {
        setVolumeDownVoiceNoteEnabled(context, !_isVolumeDownVoiceNoteEnabled.value)
    }

    fun isAnyPttOrVoiceCallLive(): Boolean {
        return PrivateVoiceCallSessionManager.isVoiceCallActive.value ||
            _isAllPttPausedForVoiceCall.value ||
            _isConnected.value ||
            _isConnecting.value ||
            _userOptedInPttThreadIds.value.isNotEmpty() ||
            hasActiveLivePttSession()
    }

    /**
     * Returns true when ANY live PTT session, private voice call, or live video session
     * (DM camera/video watching, Room camera/video watching, or floating video window) is active.
     * Volume Down PTT Voice Note mode automatically yields whenever this returns true.
     */
    fun isAnyPttVoiceOrVideoSessionLive(): Boolean {
        val activeRoom = ActiveRoomSessionManager.activeSession.value
        val hasRoomVideo = ActiveRoomSessionManager.isForegroundRoomCamActive.value ||
            ActiveRoomSessionManager.isForegroundRoomViewingLiveVideo.value ||
            activeRoom?.isCamActive == true
        val hasPrivateVideo = PrivateVoiceCallSessionManager.isCamActive.value ||
            PrivateVoiceCallSessionManager.isConnected.value ||
            GlobalFloatingVideoManager.activeSession.value != null
        return isAnyPttOrVoiceCallLive() || hasRoomVideo || hasPrivateVideo
    }

    @Volatile
    private var cachedVolVttAppContext: Context? = null

    /**
     * Pins [threadId] so hardware Volume Key Down triggers Voice-to-Text replies directly into
     * this DM from anywhere in the app. Refused if a live PTT or Voice Call session is active.
     */
    fun selectVolumeDownVttTarget(
        context: Context,
        threadId: String,
        peerName: String,
        myUserId: String = cachedMyUserId,
        myDisplayName: String = cachedMyDisplayName,
        syncThreadVtt: Boolean = true
    ): Boolean {
        if (threadId.isBlank() || isAnyPttOrVoiceCallLive()) return false
        val previousTarget = _volumeDownVttTargetThreadId.value
        val appContext = context.applicationContext
        cachedVolVttAppContext = appContext
        disableAllVoiceNoteModes(appContext)
        val cleanPeer = peerName.ifBlank { "Private Chat" }
        if (myUserId.isNotBlank()) cachedMyUserId = myUserId
        if (myDisplayName.isNotBlank()) cachedMyDisplayName = myDisplayName
        threadPeerNameById[threadId] = cleanPeer
        _volumeDownVttTargetThreadId.value = threadId
        _volumeDownVttTargetPeerName.value = cleanPeer
        _isVolVttBannerHidden.value = DirectMessageNotificationPrefs.isVolVttBannerHidden(appContext)
        if (!DirectMessageNotificationPrefs.isVolumeDownPttEnabled(appContext)) {
            _isVolumeDownPttEnabled.value = true
            DirectMessageNotificationPrefs.setVolumeDownPttEnabled(appContext, true)
        }
        if (!previousTarget.isNullOrBlank() && previousTarget != threadId) {
            setPttVoiceToTextForThread(appContext, previousTarget, enabled = false)
            syncSelfThreadListFieldInFirestore(appContext, previousTarget, "pttVoiceToTextUserIds", false)
        }
        if (syncThreadVtt) {
            setPttVoiceToTextForThread(appContext, threadId, enabled = true)
            syncSelfThreadListFieldInFirestore(appContext, threadId, "pttVoiceToTextUserIds", true)
        }
        ensureVolumeDownPttStandbyIfEnabled(appContext)
        val hasMic = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasMic) {
            warmUpPttSpeechRecognizer(appContext)
        }
        triggerPttHaptic(appContext)
        return true
    }

    /**
     * Clears the pinned Volume Key Down Voice-to-Text DM target.
     */
    fun clearVolumeDownVttTarget(
        ifMatchesThreadId: String? = null,
        syncThreadVtt: Boolean = true
    ) {
        val current = _volumeDownVttTargetThreadId.value
        if (ifMatchesThreadId != null && current != ifMatchesThreadId) return
        if (current != null &&
            _isVoiceToTextOnlyTransmitting.value &&
            _vttTargetThreadId.value == current
        ) {
            cancelPttSpeechCapture()
        }
        _volumeDownVttTargetThreadId.value = null
        _volumeDownVttTargetPeerName.value = ""
        com.example.notifications.VolVttIncomingBannerOverlayManager.dismiss()
        if (syncThreadVtt && !current.isNullOrBlank()) {
            val appCtx = cachedVolVttAppContext
            if (appCtx != null) {
                setPttVoiceToTextForThread(appCtx, current, enabled = false)
                syncSelfThreadListFieldInFirestore(appCtx, current, "pttVoiceToTextUserIds", false)
            }
        }
    }

    /**
     * Pins [threadId] (via long-press on a DM -> "Voice Notes") so all hardware Volume Key Down
     * presses record & send Voice Notes directly to this DM from anywhere in the app or lockscreen.
     * Refused if a live PTT, voice call, or video session is active.
     */
    fun selectVolumeDownVoiceNoteTarget(
        context: Context,
        threadId: String,
        peerName: String,
        myUserId: String = cachedMyUserId,
        myDisplayName: String = cachedMyDisplayName
    ): Boolean {
        if (threadId.isBlank() || isAnyPttVoiceOrVideoSessionLive()) return false
        val appContext = context.applicationContext
        cachedVolVoiceNoteAppContext = appContext
        disableAllVoiceToTextModes(appContext, extraThreadId = threadId)
        val cleanPeer = peerName.ifBlank { "Private Chat" }
        if (myUserId.isNotBlank()) cachedMyUserId = myUserId
        if (myDisplayName.isNotBlank()) cachedMyDisplayName = myDisplayName
        threadPeerNameById[threadId] = cleanPeer
        _volumeDownVoiceNoteTargetThreadId.value = threadId
        _volumeDownVoiceNoteTargetPeerName.value = cleanPeer
        _isVolumeDownVoiceNoteEnabled.value = true
        DirectMessageNotificationPrefs.setVolumeDownVoiceNoteEnabled(appContext, true)
        rememberLastActiveDmForVoiceNote(
            context = appContext,
            threadId = threadId,
            peerName = cleanPeer,
            myUserId = cachedMyUserId,
            myDisplayName = cachedMyDisplayName
        )
        _isVolVoiceNoteBannerHidden.value = DirectMessageNotificationPrefs.isVolVoiceNoteBannerHidden(appContext)
        if (!DirectMessageNotificationPrefs.isVolumeDownPttEnabled(appContext)) {
            _isVolumeDownPttEnabled.value = true
            DirectMessageNotificationPrefs.setVolumeDownPttEnabled(appContext, true)
        }
        ensureVolumeDownPttStandbyIfEnabled(appContext)
        triggerPttHaptic(appContext)
        return true
    }

    /**
     * Clears the pinned Volume Key Down Voice Notes DM target and keeps the global
     * Voice Notes switch synced OFF when [syncGlobalEnabledOff] is true.
     */
    fun clearVolumeDownVoiceNoteTarget(
        ifMatchesThreadId: String? = null,
        syncGlobalEnabledOff: Boolean = true
    ) {
        val current = _volumeDownVoiceNoteTargetThreadId.value
        if (ifMatchesThreadId != null && current != ifMatchesThreadId) return
        if (current != null && _isRecordingVolVoiceNote.value && volVoiceNoteDmThreadId == current) {
            cancelVolumeDownVoiceNote()
        }
        _volumeDownVoiceNoteTargetThreadId.value = null
        _volumeDownVoiceNoteTargetPeerName.value = ""
        if (syncGlobalEnabledOff) {
            _isVolumeDownVoiceNoteEnabled.value = false
            cachedVolVoiceNoteAppContext?.let { appCtx ->
                DirectMessageNotificationPrefs.setVolumeDownVoiceNoteEnabled(appCtx, false)
            }
        }
    }

    /**
     * Starts recording a Voice Note (for hardware Volume Down or Lockscreen Voice Notes button)
     * targeting either a DM thread ([dmThreadId]) or a custom window sink ([customTargetId] + [onCustomRecorded],
     * such as a Chat Room).
     */
    fun startVolumeDownVoiceNoteRecording(
        context: Context,
        dmThreadId: String? = null,
        targetLabel: String,
        customTargetId: String? = null,
        onCustomRecorded: ((RecordedVoiceNote) -> Unit)? = null
    ): Boolean {
        val appContext = context.applicationContext
        val hasMic = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic) {
            _voiceNoteErrorEvents.tryEmit("Microphone permission is required to record voice notes.")
            return false
        }
        if (dmThreadId.isNullOrBlank() && onCustomRecorded == null) {
            _voiceNoteErrorEvents.tryEmit("Open or select a chat first to send a voice note.")
            return false
        }
        val (canSendVn, vnReason) = UsageQuotaManager.canSendVoiceNote(triggerPrompt = true)
        if (!canSendVn) {
            _voiceNoteErrorEvents.tryEmit(vnReason ?: "You've reached your monthly voice note limit.")
            return false
        }
        cancelVolumeDownVoiceNote()
        val maxSec = _maxVoiceNoteSeconds.value
        val recorder = VoiceNoteRecorder(appContext)
        val started = runCatching {
            recorder.startRecording(
                maxDurationSeconds = maxSec,
                onMaxLimitReached = { stopAndSendVolumeDownVoiceNote(appContext) }
            )
        }.getOrDefault(false)
        if (!started) {
            runCatching { recorder.cancel() }
            _voiceNoteErrorEvents.tryEmit("Could not start voice note recording.")
            return false
        }
        volVoiceNoteRecorder = recorder
        volVoiceNoteDmThreadId = dmThreadId?.takeIf { it.isNotBlank() }
        volVoiceNoteCustomCallback = onCustomRecorded
        volVoiceNoteStartedAtMs = SystemClock.elapsedRealtime()
        _volVoiceNoteTargetId.value = customTargetId ?: dmThreadId
        _volVoiceNoteTargetLabel.value = targetLabel.ifBlank { "Private Chat" }
        _volVoiceNoteElapsedSec.value = 0
        _isSendingVolVoiceNote.value = false
        _isRecordingVolVoiceNote.value = true
        triggerPttHaptic(appContext)

        volVoiceNoteTickerJob?.cancel()
        volVoiceNoteTickerJob = scope.launch {
            var sec = 0
            while (isActive && _isRecordingVolVoiceNote.value && (maxSec == null || sec < maxSec)) {
                delay(1_000L)
                if (!_isRecordingVolVoiceNote.value) break
                sec += 1
                _volVoiceNoteElapsedSec.value = sec
            }
            if (isActive && _isRecordingVolVoiceNote.value && maxSec != null) {
                stopAndSendVolumeDownVoiceNote(appContext)
            }
        }
        return true
    }

    /**
     * Stops the active Volume Down / Lockscreen Voice Note recording and sends it to the target DM or Room.
     */
    fun stopAndSendVolumeDownVoiceNote(context: Context) {
        val appContext = context.applicationContext
        val recorder = volVoiceNoteRecorder ?: run {
            _isRecordingVolVoiceNote.value = false
            return
        }
        val targetDmId = volVoiceNoteDmThreadId
        val customCallback = volVoiceNoteCustomCallback
        val label = _volVoiceNoteTargetLabel.value.ifBlank { "Private Chat" }
        val elapsedMs = SystemClock.elapsedRealtime() - volVoiceNoteStartedAtMs

        volVoiceNoteTickerJob?.cancel()
        volVoiceNoteTickerJob = null
        volVoiceNoteRecorder = null
        volVoiceNoteDmThreadId = null
        volVoiceNoteCustomCallback = null
        volVoiceNoteStartedAtMs = 0L
        _isRecordingVolVoiceNote.value = false
        _volVoiceNoteElapsedSec.value = 0

        if (elapsedMs < 350L) {
            runCatching { recorder.cancel() }
            _volVoiceNoteTargetId.value = null
            _voiceNoteErrorEvents.tryEmit("Hold a little longer to record a voice note.")
            return
        }

        _isSendingVolVoiceNote.value = true
        scope.launch {
            try {
                val recorded = runCatching { recorder.stopAndEncode() }.getOrNull()
                if (recorded == null || recorded.audioBase64.isBlank()) {
                    _voiceNoteErrorEvents.tryEmit("Recording was too short or could not be saved.")
                    return@launch
                }
                if (customCallback != null) {
                    withContext(Dispatchers.Main) {
                        runCatching { customCallback(recorded) }
                    }
                    _voiceNoteSentEvents.tryEmit(label to recorded.durationSec)
                } else if (!targetDmId.isNullOrBlank()) {
                    val sentEvent = postVolumeDownVoiceNoteToDm(
                        appContext = appContext,
                        threadId = targetDmId,
                        fallbackTargetLabel = label,
                        audioBase64 = recorded.audioBase64,
                        durationSec = recorded.durationSec
                    )
                    if (sentEvent != null) {
                        _directVoiceNoteSentEvents.tryEmit(sentEvent)
                        _voiceNoteSentEvents.tryEmit(sentEvent.targetLabel to sentEvent.durationSec)
                    }
                }
            } finally {
                _isSendingVolVoiceNote.value = false
                _volVoiceNoteTargetId.value = null
            }
        }
    }

    /**
     * Cancels any active Volume Down / Lockscreen Voice Note recording without sending.
     */
    fun cancelVolumeDownVoiceNote() {
        volVoiceNoteTickerJob?.cancel()
        volVoiceNoteTickerJob = null
        runCatching { volVoiceNoteRecorder?.cancel() }
        volVoiceNoteRecorder = null
        volVoiceNoteDmThreadId = null
        volVoiceNoteCustomCallback = null
        volVoiceNoteStartedAtMs = 0L
        _isRecordingVolVoiceNote.value = false
        _isSendingVolVoiceNote.value = false
        _volVoiceNoteElapsedSec.value = 0
        _volVoiceNoteTargetId.value = null
    }

    private suspend fun postVolumeDownVoiceNoteToDm(
        appContext: Context,
        threadId: String,
        fallbackTargetLabel: String,
        audioBase64: String,
        durationSec: Long
    ): SentDirectVoiceNoteEvent? {
        return try {
            val uid = Firebase.auth.currentUser?.uid
                ?: cachedMyUserId.takeIf { it.isNotBlank() }
                ?: run {
                    _voiceNoteErrorEvents.tryEmit("Please sign in to VOX to send a voice note.")
                    return null
                }
            val databaseId = appContext.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            val threadRef = db.collection("directThreads").document(threadId)
            val thread = runCatching {
                threadRef.get().await().toObject(
                    DirectThread::class.java,
                    com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }.getOrNull() ?: com.example.data.DirectChatFastCache.getThread(uid, threadId)
            if (thread == null) {
                _voiceNoteErrorEvents.tryEmit("Could not load chat to send voice note.")
                return null
            }
            if (thread.voxOfficial || !thread.participantIds.contains(uid)) {
                _voiceNoteErrorEvents.tryEmit("Cannot send voice notes in this chat.")
                return null
            }

            val profileSnap = runCatching { db.collection("users").document(uid).get().await() }.getOrNull()
            val staffSnap = runCatching { db.collection("staffRoles").document(uid).get().await() }.getOrNull()
            val realTier = StaffTier.fromRaw(staffSnap?.getString("staffTier"))
            val senderName = profileSnap?.getString("customDisplayName")?.trim()?.takeIf { it.isNotBlank() }
                ?: profileSnap?.getString("displayName")?.trim()?.takeIf { it.isNotBlank() }
                ?: cachedMyDisplayName.takeIf { it.isNotBlank() && it != "Member" }
                ?: Firebase.auth.currentUser?.displayName?.trim()?.takeIf { it.isNotBlank() }
                ?: "Member"
            val senderTier = when (profileSnap?.getString("customMembershipTier")?.trim()?.uppercase()) {
                "ADMIN" -> if (realTier == StaffTier.ADMIN) StaffTier.ADMIN else realTier
                "SUPPORT" -> if (realTier.isStaff()) StaffTier.SUPPORT else StaffTier.USER
                "FREE", "PRO", "VIP_PRO", "BUSINESS" -> StaffTier.USER
                else -> realTier
            }

            val profileObj = runCatching { profileSnap?.toObject(UserProfile::class.java) }.getOrNull() ?: UserProfile()
            val maxAllowedSec = (profileObj.voiceNoteMaxDurationSeconds(realTier)
                ?: VoiceNoteRecorder.STAFF_SAFETY_MAX_DURATION_SECONDS).toLong()
            val safeDur = durationSec.coerceIn(1L, maxAllowedSec)
            val previewLabel = "🎤 Voice note (${formatVoiceDuration(safeDur)})"

            var createdMsgId = ""
            val repo = com.example.data.VoxStageRepository(db, Firebase.auth)
            val sendResult = repo.sendDirectMessage(
                thread = thread,
                senderName = senderName,
                senderTier = realTier,
                text = "",
                audioBase64 = audioBase64,
                audioDurationSec = safeDur,
                displayedSenderTier = senderTier,
                onMessageIdCreated = { createdMsgId = it }
            )
            if (sendResult.isFailure) {
                val err = sendResult.exceptionOrNull()
                Log.w(TAG, "Failed posting lockscreen/volume-down voice note to DM $threadId", err)
                val friendlyErr = err?.message?.takeIf { it.isNotBlank() }
                    ?: "Could not send voice note to ${fallbackTargetLabel.ifBlank { "this chat" }}."
                _voiceNoteErrorEvents.tryEmit(friendlyErr)
                return null
            }

            val isGroupThread = thread.isGroupConversation()
            val peerUid = if (isGroupThread) "" else thread.otherUserId(uid)
            val resolvedTitle = when {
                isGroupThread -> thread.lockScreenGroupTitle(uid) { pid, name ->
                    com.example.notifications.FriendCustomizationPrefs.resolveDisplayName(appContext, pid, name)
                }.ifBlank { fallbackTargetLabel.ifBlank { "Group DM" } }
                else -> {
                    val basePeer = thread.otherName(uid).ifBlank { fallbackTargetLabel.ifBlank { "Private Chat" } }
                    if (peerUid.isNotBlank()) {
                        com.example.notifications.FriendCustomizationPrefs.resolveDisplayName(appContext, peerUid, basePeer)
                    } else {
                        basePeer
                    }
                }
            }
            val resolvedPeerTier = if (isGroupThread || peerUid.isBlank()) {
                com.example.data.StaffTier.USER
            } else {
                com.example.data.LiveDisplayNameRegistry.resolveTier(peerUid, thread.otherTier(uid))
            }
            val nowMs = System.currentTimeMillis()
            val participantCount = thread.participantIds.size.coerceAtLeast(if (isGroupThread) 3 else 2)
            val updatedRecentDm = com.example.notifications.LockScreenRecentDm(
                threadId = threadId,
                senderId = uid,
                senderName = "You",
                threadTitle = resolvedTitle,
                messageText = "You: $previewLabel",
                timestampMillis = nowMs,
                isGroup = isGroupThread,
                voxOfficial = false,
                senderTier = senderTier.name,
                peerTier = resolvedPeerTier.name,
                peerUserId = peerUid,
                participantCount = participantCount
            )
            runCatching {
                com.example.notifications.DirectMessageNotificationHelper.updateRecentDmWithSentMessage(appContext, updatedRecentDm)
            }

            SentDirectVoiceNoteEvent(
                threadId = threadId,
                messageId = createdMsgId,
                targetLabel = resolvedTitle,
                previewText = previewLabel,
                audioBase64 = audioBase64,
                durationSec = safeDur,
                senderId = uid,
                senderName = senderName.take(40),
                senderTier = senderTier.name,
                isGroup = isGroupThread,
                participantCount = participantCount,
                timestampMillis = nowMs
            )
        } catch (err: Exception) {
            Log.w(TAG, "Failed posting lockscreen/volume-down voice note to DM $threadId", err)
            if (UsageQuotaManager.canSendVoiceNote(triggerPrompt = false).first) {
                _voiceNoteErrorEvents.tryEmit(
                    err.message?.takeIf { it.isNotBlank() }
                        ?: "Could not send voice note to ${fallbackTargetLabel.ifBlank { "this chat" }}."
                )
            }
            null
        }
    }

    /** True while SpeechRecognizer is finalizing/sending the captured Voice-to-Text message after release. */
    private val _isVttFinalizing = MutableStateFlow(false)
    val isVttFinalizing: StateFlow<Boolean> = _isVttFinalizing.asStateFlow()

    /** True when at least one other participant in the active DM thread has Live PTT or Listen-Only enabled. */
    private val _activeThreadHasLiveListener = MutableStateFlow(false)
    val activeThreadHasLiveListener: StateFlow<Boolean> = _activeThreadHasLiveListener.asStateFlow()

    /** True when the current user enabled per-DM PTT Voice-to-Text in the active thread. */
    private val _activeThreadSenderSelfVttOn = MutableStateFlow(false)
    val activeThreadSenderSelfVttOn: StateFlow<Boolean> = _activeThreadSenderSelfVttOn.asStateFlow()

    /** Live partial transcript while speaking with PTT Voice-to-Text enabled. */
    private val _livePttTranscript = MutableStateFlow("")
    val livePttTranscript: StateFlow<String> = _livePttTranscript.asStateFlow()

    /** Latest confirmation or error feedback after a PTT Voice-to-Text message is posted. */
    private val _lastPttTranscriptFeedback = MutableStateFlow<String?>(null)
    val lastPttTranscriptFeedback: StateFlow<String?> = _lastPttTranscriptFeedback.asStateFlow()

    /** True once SpeechRecognizer signals onReadyForSpeech/onBeginningOfSpeech for the current capture. */
    private val _isSpeechRecognizerReady = MutableStateFlow(false)
    val isSpeechRecognizerReady: StateFlow<Boolean> = _isSpeechRecognizerReady.asStateFlow()

    /** Normalized 0f..1f microphone loudness level reported by SpeechRecognizer.onRmsChanged. */
    private val _speechRmsLevel = MutableStateFlow(0f)
    val speechRmsLevel: StateFlow<Float> = _speechRmsLevel.asStateFlow()

    /** Emits threadId when inline SpeechRecognizer cannot start/capture and UI should open system speech prompt. */
    private val _speechFallbackRequests = MutableSharedFlow<String>(extraBufferCapacity = 2)
    val speechFallbackRequests: SharedFlow<String> = _speechFallbackRequests.asSharedFlow()

    private val mainHandler = Handler(Looper.getMainLooper())
    private var pttSpeechRecognizer: SpeechRecognizer? = null
    private var pttSpeechAudioPipe: FastSpeechCaptureHelper.InstantAudioPipe? = null
    @Volatile
    private var pttSpeechCapturing = false
    @Volatile
    private var pttSpeechReady = false
    @Volatile
    private var pttSpeechServiceConfirmed = false
    @Volatile
    private var pttSpeechIsVttOnlySession = false
    @Volatile
    private var pttSpeechRetriedOnDevice = false
    @Volatile
    private var pttSpeechRetriedBusy = false
    @Volatile
    private var pttSpeechRetriedWithoutPipe = false
    @Volatile
    private var pttSpeechUseOnDevice = false
    @Volatile
    private var pttSpeechLastEndedCleanly = true
    @Volatile
    private var pttSpeechReadyAtMs: Long = 0L
    @Volatile
    private var pttSpeechSessionToken: Long = 0L
    @Volatile
    private var pausedLiveKitForSpeech = false
    @Volatile
    private var hardwarePttPressedAtMs: Long = 0L
    @Volatile
    private var hardwarePttStoppedOnDown = false
    @Volatile
    private var lastPttHapticAtMs: Long = 0L
    private var pttSpeechTargetThreadId: String = ""
    private var pttSpeechAppContext: Context? = null
    private var pttSpeechFallbackRunnable: Runnable? = null
    private var pttSpeechStopGraceRunnable: Runnable? = null
    private var pttSpeechStartRunnable: Runnable? = null
    private var pttSpeechReadyTimeoutRunnable: Runnable? = null

    /** Tracks whether the current user is the Group DM Admin for the active PTT thread. */
    @Volatile
    private var groupAdminThreadId: String? = null

    /** Thread ID where the Group DM Admin is currently talking over non-admin members. */
    private val _blockedByGroupAdminThreadId = MutableStateFlow<String?>(null)

    private val _isBlockedByGroupAdminTalking = MutableStateFlow(false)
    val isBlockedByGroupAdminTalking: StateFlow<Boolean> = _isBlockedByGroupAdminTalking.asStateFlow()

    data class IncomingPttBeep(
        val threadId: String,
        val senderName: String,
        val channelName: String,
        val timestampMillis: Long
    )

    private val _lastIncomingBeep = MutableStateFlow<IncomingPttBeep?>(null)
    val lastIncomingBeep: StateFlow<IncomingPttBeep?> = _lastIncomingBeep.asStateFlow()

    /** Incremented whenever a PTT Beep is sent so UI countdowns/remaining badges refresh immediately. */
    private val _beepLimitVersion = MutableStateFlow(0L)
    val beepLimitVersion: StateFlow<Long> = _beepLimitVersion.asStateFlow()

    fun setMaxDurationSeconds(seconds: Int) {
        _maxPttSeconds.value = seconds.coerceIn(5, 60)
    }

    fun setMaxVoiceNoteSeconds(seconds: Int?) {
        _maxVoiceNoteSeconds.value = seconds?.coerceIn(
            UserProfile.FREE_VOICE_NOTE_MAX_SECONDS,
            VoiceNoteRecorder.VIP_PRO_MAX_DURATION_SECONDS
        )
    }

    fun setPttCustomization(theme: PttThemeStyle, chirp: PttChirpStyle) {
        _activePttTheme.value = theme
        _activePttChirp.value = chirp
    }

    private fun recomputeRemoteAudioMute() {
        val shouldMute = _isPttSilentMode.value ||
            _isLockScreenDndEnabled.value ||
            _isIncomingPttMutedToVtt.value ||
            _threadDndActiveForMe.value
        liveKitManager?.setRemoteAudioMuted(shouldMute)
        secondaryConnections.values.forEach { sec ->
            val secDnd = threadPttPolicyById[sec.threadId]?.myDndActive == true
            sec.manager.setRemoteAudioMuted(
                _isPttSilentMode.value ||
                    _isLockScreenDndEnabled.value ||
                    _isIncomingPttMutedToVtt.value ||
                    secDnd
            )
        }
    }

    fun syncAudioPrefs(context: Context) {
        val appContext = context.applicationContext
        val speaker = DirectMessageNotificationPrefs.isPttLoudspeakerEnabled(appContext)
        val silent = DirectMessageNotificationPrefs.isPttSilentModeEnabled(appContext)
        val incomingMutedToVtt = DirectMessageNotificationPrefs.isIncomingPttMutedToVttEnabled(appContext)
        val beepSilent = DirectMessageNotificationPrefs.isPttBeepSilenced(appContext)
        val floatingEnabled = DirectMessageNotificationPrefs.isFloatingPttEnabled(appContext)
        val bgFloatingBubbleEnabled =
            DirectMessageNotificationPrefs.isBackgroundFloatingPttBubbleEnabled(appContext)
        val vttEnabled = DirectMessageNotificationPrefs.isPttVoiceToTextEnabled(appContext)
        val lockDndEnabled = DirectMessageNotificationPrefs.isLockScreenDndEnabled(appContext)
        val lockScreenPttEnabled = DirectMessageNotificationPrefs.isLockScreenPttEnabled(appContext)
        val volumeDownPttEnabled = DirectMessageNotificationPrefs.isVolumeDownPttEnabled(appContext)
        val volVttBannerHidden = DirectMessageNotificationPrefs.isVolVttBannerHidden(appContext)
        val volumeDownVoiceNoteEnabled = DirectMessageNotificationPrefs.isVolumeDownVoiceNoteEnabled(appContext)
        val volVoiceNoteBannerHidden = DirectMessageNotificationPrefs.isVolVoiceNoteBannerHidden(appContext)
        val activeRoute = AudioOutputRouteManager.autoSelectBluetoothIfAvailable(appContext)
        _isLoudspeakerEnabled.value = (activeRoute == AudioOutputRoute.SPEAKER)
        _isPttSilentMode.value = silent
        _isIncomingPttMutedToVtt.value = incomingMutedToVtt
        _isBeepSilenced.value = beepSilent
        _isFloatingPttEnabled.value = floatingEnabled
        _isBackgroundFloatingPttBubbleEnabled.value = bgFloatingBubbleEnabled
        _isPttVoiceToTextEnabled.value = vttEnabled
        _isLockScreenDndEnabled.value = lockDndEnabled
        _isLockScreenPttEnabled.value = lockScreenPttEnabled
        _isVolumeDownPttEnabled.value = volumeDownPttEnabled
        _isVolVttBannerHidden.value = volVttBannerHidden
        _isVolumeDownVoiceNoteEnabled.value = volumeDownVoiceNoteEnabled
        _isVolVoiceNoteBannerHidden.value = volVoiceNoteBannerHidden
        liveKitManager?.setAudioOutputRoute(activeRoute)
        secondaryConnections.values.forEach { it.manager.setAudioOutputRoute(activeRoute) }
        recomputeRemoteAudioMute()
        if (volumeDownPttEnabled && !_isAppInBackground.value) {
            ensureVolumeDownPttStandbyIfEnabled(appContext)
        }
    }

    private val lastHandledMicOverrideByThreadId = ConcurrentHashMap<String, Long>()

    fun syncActiveThreadPttFlags(context: Context, thread: DirectThread, currentUserId: String) {
        if (thread.id.isBlank()) return
        // Handle Staff / Admin / Group Admin remote mic force-release across all surfaces
        // (in-app, Floating PTT overlay, Volume Down hardware PTT, and Lock-Screen PTT)
        val overrideAt = thread.pttMicOverrideAtMillis
        val prevOverrideAt = lastHandledMicOverrideByThreadId[thread.id]
        if (prevOverrideAt == null) {
            lastHandledMicOverrideByThreadId[thread.id] = overrideAt
        } else if (overrideAt > prevOverrideAt) {
            lastHandledMicOverrideByThreadId[thread.id] = overrideAt
            if (_activeThreadId.value == thread.id) {
                forceReleaseMicFocus(
                    context = context,
                    threadId = thread.id,
                    actorName = thread.pttMicOverrideByName.ifBlank { "Staff" }
                )
            }
        }
        if (thread.id in _pendingDisablePttThreadIds.value &&
            !thread.isPttEnabledFor(currentUserId) &&
            !thread.isPttListenOnlyEnabledFor(currentUserId)
        ) {
            _pendingDisablePttThreadIds.value = _pendingDisablePttThreadIds.value - thread.id
        }
        val otherActivePttCount = thread.participantIds
            .asSequence()
            .filter { it.isNotBlank() && it != currentUserId }
            .count { otherId ->
                thread.pttEnabledUserIds.contains(otherId) ||
                    thread.pttListenOnlyUserIds.contains(otherId)
            }
        val policy = ThreadPttPolicy(
            senderSelfVttOn = thread.isPttVoiceToTextEnabledFor(currentUserId),
            hasAnyLiveListener = thread.hasAnyLiveAudioListenerOtherThan(currentUserId),
            anyNeedsVtt = thread.shouldAutoTranscribePttFrom(currentUserId),
            allOthersInDnd = thread.areAllOtherParticipantsInDnd(currentUserId),
            myDndActive = thread.isPttDndEnabledFor(currentUserId) || _isIncomingPttMutedToVtt.value,
            myListenOnlyOn = thread.isPttListenOnlyEnabledFor(currentUserId),
            myPttEnabled = thread.isPttEnabledFor(currentUserId),
            otherActivePttCount = otherActivePttCount
        )
        threadPttPolicyById[thread.id] = policy
        if (_isIncomingPttMutedToVtt.value &&
            currentUserId.isNotBlank() &&
            !thread.isPttDndEnabledFor(currentUserId) &&
            !thread.hasAnyBlock() &&
            !thread.isUserKicked(currentUserId) &&
            thread.participantIds.contains(currentUserId) &&
            autoSyncedIncomingMuteThreadIds.add(thread.id)
        ) {
            syncSelfThreadListFieldInFirestore(context.applicationContext, thread.id, "pttDndUserIds", true)
        }
        val isGroupThread = thread.isGroupConversation()
        threadIsGroupById[thread.id] = isGroupThread
        val participantMap = LinkedHashMap<String, String>().apply {
            thread.participantNamesById.forEach { (pid, name) ->
                if (pid.isNotBlank() && name.isNotBlank()) put(pid, name.trim())
            }
            if (thread.userAId.isNotBlank() && thread.userAName.isNotBlank()) {
                putIfAbsent(thread.userAId, thread.userAName.trim())
            }
            if (thread.userBId.isNotBlank() && thread.userBName.isNotBlank()) {
                putIfAbsent(thread.userBId, thread.userBName.trim())
            }
        }
        if (participantMap.isNotEmpty()) {
            threadParticipantNamesByThreadId[thread.id] = participantMap
        }
        val appCtx = context.applicationContext
        val syncedPeerName = if (isGroupThread) {
            thread.lockScreenGroupTitle(currentUserId) { pid, name ->
                com.example.notifications.FriendCustomizationPrefs.resolveDisplayName(appCtx, pid, name)
            }.ifBlank { "Group DM" }
        } else {
            val peerUid = thread.otherUserId(currentUserId)
            val base = thread.displayTitle(currentUserId).ifBlank { "Private Chat" }
            if (peerUid.isNotBlank()) {
                com.example.notifications.FriendCustomizationPrefs.resolveDisplayName(appCtx, peerUid, base)
            } else {
                base
            }
        }
        threadPeerNameById[thread.id] = syncedPeerName
        val activeTid = _activeThreadId.value
        if (!activeTid.isNullOrBlank() && thread.id == activeTid) {
            _activeThreadIsGroup.value = isGroupThread
            if (syncedPeerName.isNotBlank() && _activePeerName.value != syncedPeerName) {
                _activePeerName.value = syncedPeerName
            }
        }
        val myActiveInThread = policy.myPttEnabled ||
            policy.myListenOnlyOn ||
            isThreadActiveOrConnected(thread.id)

        if (otherActivePttCount == 0) {
            // Ongoing PTT session has no other participants left — clear user-ended suppression
            // so the next brand-new PTT session can auto-connect via Always PTT.
            clearUserEndedPttSession(thread.id)
        } else if (myActiveInThread) {
            hadOtherPttParticipantByThreadId[thread.id] = true
        }
        if (!myActiveInThread) {
            hadOtherPttParticipantByThreadId.remove(thread.id)
            soloAutoEndTriggeredThreadIds.remove(thread.id)
        }

        if (!activeTid.isNullOrBlank() && thread.id == activeTid) {
            _threadRequiresVoiceToText.value = policy.anyNeedsVtt
            _threadDndActiveForMe.value = policy.myDndActive
            _activeThreadHasLiveListener.value = policy.hasAnyLiveListener
            _activeThreadSenderSelfVttOn.value = policy.senderSelfVttOn
            if (_isPttVoiceToTextEnabled.value != policy.senderSelfVttOn) {
                _isPttVoiceToTextEnabled.value = policy.senderSelfVttOn
                DirectMessageNotificationPrefs.setPttVoiceToTextEnabled(context.applicationContext, policy.senderSelfVttOn)
            }
            allOtherRecipientsInDnd = policy.allOthersInDnd
            recomputeRemoteAudioMute()
            if (_isConnected.value || _isConnecting.value) {
                if (otherActivePttCount > 0) {
                    activeSessionHadOtherParticipant = true
                    hadOtherPttParticipantByThreadId[thread.id] = true
                    soloDisconnectGraceJob?.cancel()
                    soloDisconnectGraceJob = null
                } else if (activeSessionHadOtherParticipant || hadOtherPttParticipantByThreadId[thread.id] == true) {
                    triggerSoloSessionAutoEnd(context, thread.id, "firestore_peer_disconnected")
                }
                recomputeSoloPttState(context.applicationContext)
            }
        } else {
            if (otherActivePttCount == 0 &&
                myActiveInThread &&
                thread.id !in _pendingDisablePttThreadIds.value &&
                hadOtherPttParticipantByThreadId[thread.id] == true
            ) {
                triggerSoloSessionAutoEnd(context, thread.id, "firestore_peer_disconnected_secondary")
            }
            if (activeTid.isNullOrBlank()) {
                // Do NOT leak unrelated thread VTT/listener flags into global state when idle;
                // only reflect whether any thread currently has DND set for this user so the
                // lock screen accurately displays DND and can clear it with one tap.
                _threadDndActiveForMe.value = threadPttPolicyById.values.any { it.myDndActive }
                recomputeRemoteAudioMute()
            }
        }
        val isFocusedPttOrVttThread =
            (!activeTid.isNullOrBlank() && thread.id == activeTid) ||
                thread.id == _volumeDownVttTargetThreadId.value
        if (isFocusedPttOrVttThread &&
            (policy.senderSelfVttOn || policy.anyNeedsVtt || !policy.hasAnyLiveListener)
        ) {
            warmUpPttSpeechRecognizer(context)
        }
    }

    /**
     * Automatically ends the PTT session and closes any open floating PTT windows
     * when the other participant(s) disconnect and only 1 user is left on the session,
     * including when Always PTT is enabled for this DM.
     */
    private fun triggerSoloSessionAutoEnd(
        context: Context,
        threadId: String,
        reason: String
    ) {
        if (threadId.isBlank()) return
        val policy = threadPttPolicyById[threadId]
        val isActiveHere = isThreadActiveOrConnected(threadId) ||
            policy?.myPttEnabled == true ||
            policy?.myListenOnlyOn == true
        if (!isActiveHere) return
        if (!soloAutoEndTriggeredThreadIds.add(threadId)) return
        val peerLabel = threadPeerNameById[threadId]?.takeIf { it.isNotBlank() }
            ?: _activePeerName.value.takeIf { it.isNotBlank() && _activeThreadId.value == threadId }
            ?: "Your partner"
        hadOtherPttParticipantByThreadId.remove(threadId)
        if (_activeThreadId.value == threadId) {
            soloDisconnectGraceJob?.cancel()
            soloDisconnectGraceJob = null
        }
        Log.d(TAG, "Auto-ending solo PTT session for $threadId ($reason)")
        when (reason) {
            "livekit_peer_dropped_timeout" -> {
                val msg = "Push-to-Talk ended — $peerLabel lost audio connection."
                _limitReachedEvents.tryEmit(msg)
                com.example.notifications.DirectMessageNotificationHelper.showPttSessionEndedNotification(
                    context = context.applicationContext,
                    threadId = threadId,
                    title = "Push-to-Talk Ended",
                    body = "$peerLabel lost audio connection for 45s — session ended."
                )
            }
            "firestore_peer_disconnected", "firestore_peer_disconnected_secondary" -> {
                val msg = "Push-to-Talk ended — $peerLabel disconnected."
                _limitReachedEvents.tryEmit(msg)
                if (_isAppInBackground.value) {
                    com.example.notifications.DirectMessageNotificationHelper.showPttSessionEndedNotification(
                        context = context.applicationContext,
                        threadId = threadId,
                        title = "Push-to-Talk Ended",
                        body = "$peerLabel disconnected — Push-to-Talk session ended."
                    )
                }
            }
        }
        endPttSessionAndDisableInThread(
            context = context.applicationContext,
            threadId = threadId,
            disconnectAllDmThreads = false,
            notifyDmUsers = false,
            markAsUserEnded = false
        )
    }

    /**
     * Explicitly updates PTT Voice-to-Text for a specific DM thread (e.g. when connecting PTT Live
     * from a DM screen, automatically unchecking Voice-to-Text both on the DM screen and on the
     * lockscreen for that DM user).
     */
    fun setPttVoiceToTextForThread(
        context: Context,
        threadId: String,
        enabled: Boolean
    ) {
        val appContext = context.applicationContext
        if (enabled) {
            disableAllVoiceNoteModes(appContext)
        }
        if (threadId.isNotBlank()) {
            val prev = threadPttPolicyById[threadId]
            if (prev != null) {
                threadPttPolicyById[threadId] = prev.copy(
                    senderSelfVttOn = enabled,
                    anyNeedsVtt = enabled || !prev.hasAnyLiveListener || prev.allOthersInDnd
                )
            } else {
                threadPttPolicyById[threadId] = ThreadPttPolicy(
                    senderSelfVttOn = enabled,
                    hasAnyLiveListener = true,
                    anyNeedsVtt = enabled,
                    allOthersInDnd = false,
                    myDndActive = false,
                    myListenOnlyOn = false
                )
            }
        }
        val activeTid = _activeThreadId.value
        if (!enabled || activeTid.isNullOrBlank() || activeTid == threadId) {
            _isPttVoiceToTextEnabled.value = enabled
            _activeThreadSenderSelfVttOn.value = enabled
            DirectMessageNotificationPrefs.setPttVoiceToTextEnabled(appContext, enabled)
            if (enabled) {
                warmUpPttSpeechRecognizer(appContext)
            }
        }
    }

    fun setPttVoiceToTextEnabled(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        if (enabled) {
            disableAllVoiceNoteModes(appContext)
        }
        _isPttVoiceToTextEnabled.value = enabled
        _activeThreadSenderSelfVttOn.value = enabled
        DirectMessageNotificationPrefs.setPttVoiceToTextEnabled(appContext, enabled)
        if (enabled && _isTransmitting.value && !_isVoiceToTextOnlyTransmitting.value) {
            scope.launch { liveKitManager?.setMicEnabled(false) }
            setTransmitting(appContext, false)
        }
        if (enabled) {
            warmUpPttSpeechRecognizer(appContext)
        }
        triggerPttHaptic(appContext)
        val tid = _activeThreadId.value
        if (!tid.isNullOrBlank()) {
            val prev = threadPttPolicyById[tid]
            if (prev != null) {
                threadPttPolicyById[tid] = prev.copy(
                    senderSelfVttOn = enabled,
                    anyNeedsVtt = enabled || !prev.hasAnyLiveListener || prev.allOthersInDnd
                )
            }
            syncSelfThreadListFieldInFirestore(appContext, tid, "pttVoiceToTextUserIds", enabled)
        }
    }

    fun togglePttVoiceToText(context: Context) {
        setPttVoiceToTextEnabled(context, !_isPttVoiceToTextEnabled.value)
    }

    fun setLockScreenDndEnabled(
        context: Context,
        enabled: Boolean,
        targetThreadId: String? = null
    ) {
        val appContext = context.applicationContext
        val wasEnabled = _isLockScreenDndEnabled.value || _threadDndActiveForMe.value
        _isLockScreenDndEnabled.value = enabled
        DirectMessageNotificationPrefs.setLockScreenDndEnabled(appContext, enabled)
        _threadDndActiveForMe.value = enabled
        val effectiveTid = targetThreadId?.takeIf { it.isNotBlank() }
            ?: _activeThreadId.value?.takeIf { it.isNotBlank() }
            ?: getSavedLastThreadId(appContext).takeIf { it.isNotBlank() }
        if (!enabled) {
            if (!_isIncomingPttMutedToVtt.value) {
                threadPttPolicyById.entries.forEach { (tid, policy) ->
                    if (policy.myDndActive) {
                        threadPttPolicyById[tid] = policy.copy(myDndActive = false)
                    }
                }
            }
        } else if (!effectiveTid.isNullOrBlank()) {
            threadPttPolicyById[effectiveTid]?.let { prev ->
                threadPttPolicyById[effectiveTid] = prev.copy(myDndActive = true)
            }
        }
        recomputeRemoteAudioMute()
        triggerPttHaptic(appContext)
        syncSelfDoNotDisturbInFirestore(appContext, enabled)
        if (!enabled) {
            if (!_isIncomingPttMutedToVtt.value) {
                clearMyDndAcrossAllThreadsInFirestore(appContext, preferredThreadId = effectiveTid)
            }
            if (wasEnabled) {
                com.example.notifications.DirectMessageNotificationHelper.onDndDisabledNotifyMissed(appContext)
            }
        } else if (!effectiveTid.isNullOrBlank()) {
            syncSelfThreadListFieldInFirestore(appContext, effectiveTid, "pttDndUserIds", true)
        }
    }

    private fun syncSelfDoNotDisturbInFirestore(
        appContext: Context,
        enabled: Boolean
    ) {
        scope.launch(Dispatchers.IO) {
            runCatching {
                val uid = Firebase.auth.currentUser?.uid
                    ?: cachedMyUserId.takeIf { it.isNotBlank() }
                    ?: return@runCatching
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                runCatching {
                    db.collection("users").document(uid).update(
                        mapOf(
                            "doNotDisturb" to enabled,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                runCatching {
                    val dirRef = db.collection("userDirectory").document(uid)
                    if (dirRef.get().await().exists()) {
                        dirRef.update(
                            mapOf(
                                "doNotDisturb" to enabled,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
        }
    }

    fun toggleLockScreenDnd(context: Context, targetThreadId: String? = null) {
        val isCurrentlyOn = _isLockScreenDndEnabled.value || _threadDndActiveForMe.value
        setLockScreenDndEnabled(context, !isCurrentlyOn, targetThreadId)
    }

    private fun clearMyDndAcrossAllThreadsInFirestore(
        appContext: Context,
        preferredThreadId: String? = null
    ) {
        val cachedThreadIds = buildSet {
            preferredThreadId?.takeIf { it.isNotBlank() }?.let { add(it) }
            _activeThreadId.value?.takeIf { it.isNotBlank() }?.let { add(it) }
            getSavedLastThreadId(appContext).takeIf { it.isNotBlank() }?.let { add(it) }
            threadPttPolicyById.keys.forEach { if (it.isNotBlank()) add(it) }
        }
        scope.launch(Dispatchers.IO) {
            runCatching {
                val uid = Firebase.auth.currentUser?.uid
                    ?: cachedMyUserId.takeIf { it.isNotBlank() }
                    ?: return@runCatching
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val clearedIds = HashSet<String>()
                // Query all threads where this user is a participant and strip their UID from pttDndUserIds
                val querySnap = runCatching {
                    db.collection("directThreads")
                        .whereArrayContains("participantIds", uid)
                        .get()
                        .await()
                }.getOrNull()
                querySnap?.documents?.forEach { doc ->
                    val thread = doc.toObject(DirectThread::class.java) ?: return@forEach
                    if (thread.pttDndUserIds.contains(uid) &&
                        !thread.hasAnyBlock() &&
                        !thread.isUserKicked(uid)
                    ) {
                        clearedIds.add(doc.id)
                        runCatching {
                            doc.reference.update(
                                mapOf(
                                    "pttDndUserIds" to thread.pttDndUserIds.filter { it != uid }
                                )
                            ).await()
                        }.onFailure { err ->
                            Log.w(TAG, "Failed clearing pttDndUserIds on ${doc.id}", err)
                        }
                    }
                }
                // Also double-check any cached thread IDs in case query wasn't returned
                cachedThreadIds.filter { it !in clearedIds }.forEach { tid ->
                    runCatching {
                        val ref = db.collection("directThreads").document(tid)
                        val snap = ref.get().await()
                        val thread = snap.toObject(DirectThread::class.java) ?: return@runCatching
                        if (thread.pttDndUserIds.contains(uid) &&
                            !thread.hasAnyBlock() &&
                            !thread.isUserKicked(uid) &&
                            thread.participantIds.contains(uid)
                        ) {
                            ref.update(
                                mapOf(
                                    "pttDndUserIds" to thread.pttDndUserIds.filter { it != uid }
                                )
                            ).await()
                        }
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "Failed clearing DND across direct threads", err)
            }
        }
    }

    /**
     * Marks this user in `pttDndUserIds` across all of their DM and group DM threads in Firestore
     * so every remote participant automatically transcribes and sends PTT transmissions as
     * Voice-to-Text messages while Incoming PTT Mute mode is active.
     */
    private fun syncMyPttDndAcrossAllThreadsInFirestore(appContext: Context) {
        val cachedThreadIds = buildSet {
            _activeThreadId.value?.takeIf { it.isNotBlank() }?.let { add(it) }
            secondaryConnections.keys.forEach { if (it.isNotBlank()) add(it) }
            getSavedLastThreadId(appContext).takeIf { it.isNotBlank() }?.let { add(it) }
            threadPttPolicyById.keys.forEach { if (it.isNotBlank()) add(it) }
        }
        scope.launch(Dispatchers.IO) {
            runCatching {
                val uid = Firebase.auth.currentUser?.uid
                    ?: cachedMyUserId.takeIf { it.isNotBlank() }
                    ?: return@runCatching
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val updatedIds = HashSet<String>()
                val querySnap = runCatching {
                    db.collection("directThreads")
                        .whereArrayContains("participantIds", uid)
                        .get()
                        .await()
                }.getOrNull()
                querySnap?.documents?.forEach { doc ->
                    val thread = doc.toObject(DirectThread::class.java) ?: return@forEach
                    if (!thread.pttDndUserIds.contains(uid) &&
                        !thread.hasAnyBlock() &&
                        !thread.isUserKicked(uid)
                    ) {
                        updatedIds.add(doc.id)
                        autoSyncedIncomingMuteThreadIds.add(doc.id)
                        runCatching {
                            doc.reference.update(
                                mapOf(
                                    "pttDndUserIds" to (thread.pttDndUserIds + uid).distinct()
                                )
                            ).await()
                        }.onFailure { err ->
                            Log.w(TAG, "Failed enabling pttDndUserIds on ${doc.id}", err)
                        }
                    } else if (thread.pttDndUserIds.contains(uid)) {
                        updatedIds.add(doc.id)
                        autoSyncedIncomingMuteThreadIds.add(doc.id)
                    }
                }
                cachedThreadIds.filter { it !in updatedIds }.forEach { tid ->
                    runCatching {
                        val ref = db.collection("directThreads").document(tid)
                        val snap = ref.get().await()
                        val thread = snap.toObject(DirectThread::class.java) ?: return@runCatching
                        if (!thread.pttDndUserIds.contains(uid) &&
                            !thread.hasAnyBlock() &&
                            !thread.isUserKicked(uid) &&
                            thread.participantIds.contains(uid)
                        ) {
                            autoSyncedIncomingMuteThreadIds.add(tid)
                            ref.update(
                                mapOf(
                                    "pttDndUserIds" to (thread.pttDndUserIds + uid).distinct()
                                )
                            ).await()
                        }
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "Failed enabling incoming PTT mute-to-VTT across direct threads", err)
            }
        }
    }

    @Volatile
    var isLockScreenRestrictedByAdmin: Boolean = false
        private set

    @Volatile
    var lockScreenRestrictionNotice: String? = null
        private set

    @Volatile
    var isViewingDmsRestrictedByAdmin: Boolean = false
        private set

    fun syncLockScreenRestrictionState(
        context: Context,
        restricted: Boolean,
        notice: String? = null
    ) {
        val appContext = context.applicationContext
        isLockScreenRestrictedByAdmin = restricted
        lockScreenRestrictionNotice = notice
        if (restricted) {
            if (_isLockScreenPttEnabled.value || DirectMessageNotificationPrefs.isLockScreenPttEnabled(appContext)) {
                setLockScreenPttEnabled(appContext, false)
            }
            LockScreenPttActivity.finishIfRunning()
        }
    }

    fun syncViewingDmsRestrictionState(restricted: Boolean) {
        isViewingDmsRestrictedByAdmin = restricted
    }

    fun setLockScreenPttEnabled(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        if (enabled && isLockScreenRestrictedByAdmin) {
            _isLockScreenPttEnabled.value = false
            DirectMessageNotificationPrefs.setLockScreenPttEnabled(appContext, false)
            val msg = lockScreenRestrictionNotice
                ?: "Lockscreen PTT has been restricted by an administrator."
            mainHandler.post {
                runCatching {
                    android.widget.Toast.makeText(appContext, msg, android.widget.Toast.LENGTH_LONG).show()
                }
            }
            return
        }
        _isLockScreenPttEnabled.value = enabled
        DirectMessageNotificationPrefs.setLockScreenPttEnabled(appContext, enabled)
        if (!enabled) {
            if (!_isConnected.value &&
                !_isConnecting.value &&
                (_activeThreadId.value.isNullOrBlank() || !_isVolumeDownPttEnabled.value) &&
                PrivateCallForegroundService.isPttMode
            ) {
                PrivateCallForegroundService.stop(appContext)
            }
        } else {
            ensureLockScreenStandbyIfEnabled(appContext)
        }
        triggerPttHaptic(appContext)
    }

    @Volatile
    private var processLockScreenReceiverRegistered: Boolean = false

    @Volatile
    private var lastLockScreenAutoLaunchMs: Long = 0L

    private val processLockScreenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val appContext = context?.applicationContext ?: return
            val action = intent?.action ?: return
            tryLaunchLockScreenOnScreenEvent(appContext, action)
        }
    }

    /**
     * Registers a lightweight process-wide screen-off/screen-on receiver so the VOX Lock Screen
     * opens automatically when the device locks without requiring a persistent "VOX Lock Screen Active"
     * foreground service notification.
     */
    fun registerProcessLockScreenReceiver(context: Context) {
        if (processLockScreenReceiverRegistered) return
        val appContext = context.applicationContext
        synchronized(this) {
            if (processLockScreenReceiverRegistered) return
            runCatching {
                val filter = IntentFilter().apply {
                    addAction(Intent.ACTION_SCREEN_OFF)
                    addAction(Intent.ACTION_SCREEN_ON)
                }
                ContextCompat.registerReceiver(
                    appContext,
                    processLockScreenReceiver,
                    filter,
                    ContextCompat.RECEIVER_NOT_EXPORTED
                )
                processLockScreenReceiverRegistered = true
            }.onFailure { err ->
                Log.w(TAG, "Failed registering process lock-screen receiver", err)
            }
        }
    }

    internal fun tryLaunchLockScreenOnScreenEvent(context: Context, action: String) {
        runCatching {
            val appContext = context.applicationContext
            if (action != Intent.ACTION_SCREEN_OFF && action != Intent.ACTION_SCREEN_ON) return
            if (action == Intent.ACTION_SCREEN_OFF) {
                com.example.notifications.VolVttIncomingBannerOverlayManager.dismiss()
                LockScreenPttActivity.dismissedUntilNextScreenOff = false
            }
            if (runCatching { Firebase.auth.currentUser }.getOrNull() == null) return
            if (isLockScreenRestrictedByAdmin) return
            if (!DirectMessageNotificationPrefs.isLockScreenPttEnabled(appContext)) return
            if (action == Intent.ACTION_SCREEN_ON) {
                if (LockScreenPttActivity.dismissedUntilNextScreenOff) return
                val km = appContext.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                if (km != null && !km.isKeyguardLocked) return
            }
            if (LockScreenPttActivity.dismissedUntilNextScreenOff) return
            val now = SystemClock.elapsedRealtime()
            if (now - lastLockScreenAutoLaunchMs < 1_500L) return
            lastLockScreenAutoLaunchMs = now

            val intent = Intent(appContext, LockScreenPttActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val options = ActivityOptions.makeBasic()
                    .setPendingIntentBackgroundActivityStartMode(
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                    )
                    .toBundle()
                val pi = PendingIntent.getActivity(
                    appContext,
                    9204,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                runCatching { pi.send(appContext, 0, null, null, null, null, options) }
                    .onFailure { appContext.startActivity(intent) }
            } else {
                appContext.startActivity(intent)
            }
        }.onFailure { err ->
            Log.w(TAG, "Unable to launch LockScreenPttActivity on screen event", err)
        }
    }

    private fun ensureLockScreenStandbyIfEnabled(context: Context) {
        val appContext = context.applicationContext
        registerProcessLockScreenReceiver(appContext)
        if (isLockScreenRestrictedByAdmin) return
        if (!DirectMessageNotificationPrefs.isLockScreenPttEnabled(appContext)) return
        if (runCatching { Firebase.auth.currentUser }.getOrNull() == null) return
        if (_isAllPttPausedForVoiceCall.value) return
        val hasLive = _isConnected.value || _isConnecting.value
        val tid = if (hasLive) _activeThreadId.value.orEmpty() else ""
        if (tid.isBlank()) {
            // Do not start a foreground service notification ("VOX Lock Screen Active") for standby only.
            if (PrivateCallForegroundService.isRunning &&
                PrivateCallForegroundService.isPttMode &&
                PrivateCallForegroundService.activeThreadId.isNullOrBlank()
            ) {
                PrivateCallForegroundService.stop(appContext)
            }
            return
        }
        val hasMic = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
        val peer = _activePeerName.value
        PrivateCallForegroundService.startPtt(
            context = appContext,
            threadId = tid,
            peerName = peer,
            isTransmitting = _isTransmitting.value,
            showFloatingOverlay = shouldShowFloatingOverlayFor(tid)
        )
    }

    fun toggleLockScreenPtt(context: Context) {
        setLockScreenPttEnabled(context, !_isLockScreenPttEnabled.value)
    }

    /**
     * Returns true whenever VOX currently has an active audio or video session
     * (Live PTT audio, Private/Group Voice or Video Call, Floating Video, or LiveKit Room).
     */
    fun hasAnyActiveAudioOrVideoSession(): Boolean {
        val hasLivePtt = _isConnected.value || _isConnecting.value || hasActiveLivePttSession()
        val hasPrivateCall = PrivateVoiceCallSessionManager.isVoiceCallActive.value ||
            PrivateVoiceCallSessionManager.isConnected.value ||
            PrivateVoiceCallSessionManager.isConnecting.value ||
            PrivateVoiceCallSessionManager.isCamActive.value
        val hasFloatingVideo = GlobalFloatingVideoManager.activeSession.value != null
        val hasLiveKitRoom = LiveKitRoomManager.hasAnyActiveSession()
        return hasLivePtt || hasPrivateCall || hasFloatingVideo || hasLiveKitRoom
    }

    private fun ensureVolumeDownPttStandbyIfEnabled(context: Context) {
        val appContext = context.applicationContext
        if (!DirectMessageNotificationPrefs.isVolumeDownPttEnabled(appContext)) return
        if (runCatching { Firebase.auth.currentUser }.getOrNull() == null) return
        if (_isAllPttPausedForVoiceCall.value) return
        val hasLive = _isConnected.value || _isConnecting.value
        val activeTid = _activeThreadId.value?.takeIf { it.isNotBlank() && hasLive } ?: return
        val hasMic = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
        val resolvedPeer = _activePeerName.value.ifBlank { "Private Chat" }
        PrivateCallForegroundService.startPtt(
            context = appContext,
            threadId = activeTid,
            peerName = resolvedPeer,
            isTransmitting = _isTransmitting.value,
            showFloatingOverlay = shouldShowFloatingOverlayFor(activeTid)
        )
    }

    fun setVolumeDownPttEnabled(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        _isVolumeDownPttEnabled.value = enabled
        DirectMessageNotificationPrefs.setVolumeDownPttEnabled(appContext, enabled)
        val hasLive = _isConnected.value || _isConnecting.value
        val tid = _activeThreadId.value?.takeIf { it.isNotBlank() && hasLive }
            ?: _volumeDownVttTargetThreadId.value?.takeIf { it.isNotBlank() }
        val peer = when {
            !_activeThreadId.value.isNullOrBlank() && hasLive -> _activePeerName.value
            !_volumeDownVttTargetThreadId.value.isNullOrBlank() -> _volumeDownVttTargetPeerName.value
            else -> ""
        }.ifBlank { "Private Chat" }
        if (!enabled) {
            _isVolumeDownVoiceNoteEnabled.value = false
            DirectMessageNotificationPrefs.setVolumeDownVoiceNoteEnabled(appContext, false)
            clearVolumeDownVttTarget(syncThreadVtt = false)
            clearVolumeDownVoiceNoteTarget()
            cancelVolumeDownVoiceNote()
            handleHardwarePttKey(appContext, pressed = false)
            if (!hasLive &&
                !_isLockScreenPttEnabled.value &&
                PrivateCallForegroundService.isPttMode
            ) {
                PrivateCallForegroundService.stop(appContext)
            } else if (!tid.isNullOrBlank() && hasLive) {
                PrivateCallForegroundService.startPtt(
                    context = appContext,
                    threadId = tid,
                    peerName = peer,
                    isTransmitting = _isTransmitting.value,
                    showFloatingOverlay = shouldShowFloatingOverlayFor(tid)
                )
                PrivateCallForegroundService.refreshOverlayVisibility(appContext)
            }
        } else {
            ensureVolumeDownPttStandbyIfEnabled(appContext)
            PrivateCallForegroundService.refreshOverlayVisibility(appContext)
            warmUpPttSpeechRecognizer(appContext)
        }
        triggerPttHaptic(appContext)
    }

    fun toggleVolumeDownPtt(context: Context) {
        setVolumeDownPttEnabled(context, !_isVolumeDownPttEnabled.value)
    }

    /**
     * Triggered from the PTT button on the Live Transmitting banner:
     * Opens the floating PTT button and disables hardware Volume Down PTT.
     */
    fun openFloatingPttAndDisableVolumeDown(context: Context) {
        val appContext = context.applicationContext
        _pendingFloatingClosePrompt.value = null
        _floatingButtonDockedThreadId.value = null
        _isFloatingPttEnabled.value = true
        DirectMessageNotificationPrefs.setFloatingPttEnabled(appContext, true)
        _isVolumeDownPttEnabled.value = false
        DirectMessageNotificationPrefs.setVolumeDownPttEnabled(appContext, false)
        _isVolumeDownVoiceNoteEnabled.value = false
        DirectMessageNotificationPrefs.setVolumeDownVoiceNoteEnabled(appContext, false)
        clearVolumeDownVttTarget(syncThreadVtt = false)
        clearVolumeDownVoiceNoteTarget()
        cancelVolumeDownVoiceNote()
        handleHardwarePttKey(appContext, pressed = false)
        val hasLive = _isConnected.value || _isConnecting.value
        val activeTid = _activeThreadId.value?.takeIf { it.isNotBlank() && hasLive }
        if (activeTid != null) {
            val peer = _activePeerName.value.ifBlank {
                threadPeerNameById[activeTid].orEmpty().ifBlank { "Private Chat" }
            }
            PrivateCallForegroundService.forceShowFloatingPttOverlay(
                context = appContext,
                threadId = activeTid,
                peerName = peer,
                isTransmitting = _isTransmitting.value
            )
        } else {
            PrivateCallForegroundService.refreshOverlayVisibility(appContext)
        }
        triggerPttHaptic(appContext)
    }

    /**
     * Triggered when tapping the X button on the floating PTT button:
     * Closes the floating PTT button and re-enables hardware Volume Down PTT.
     */
    fun closeFloatingPttAndReenableVolumeDown(context: Context) {
        val appContext = context.applicationContext
        if (_isTransmitting.value) {
            setTransmitting(appContext, false)
        }
        _pendingFloatingClosePrompt.value = null
        _floatingButtonDockedThreadId.value = null
        setVolumeDownPttEnabled(appContext, true)
        PrivateCallForegroundService.hideFloatingPttOverlay(appContext)
        PrivateCallForegroundService.refreshOverlayVisibility(appContext)
    }

    fun clearPttTranscriptFeedback() {
        _lastPttTranscriptFeedback.value = null
    }

    private fun syncSelfThreadListFieldInFirestore(
        appContext: Context,
        threadId: String,
        fieldName: String,
        enabled: Boolean
    ) {
        if (threadId.isBlank()) return
        scope.launch(Dispatchers.IO) {
            runCatching {
                val uid = Firebase.auth.currentUser?.uid
                    ?: cachedMyUserId.takeIf { it.isNotBlank() }
                    ?: return@runCatching
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val ref = db.collection("directThreads").document(threadId)
                val snap = ref.get().await()
                val thread = snap.toObject(DirectThread::class.java) ?: return@runCatching
                if (thread.hasAnyBlock() || thread.isUserKicked(uid) || !thread.participantIds.contains(uid)) {
                    return@runCatching
                }
                val currentList = when (fieldName) {
                    "pttDndUserIds" -> thread.pttDndUserIds
                    "pttVoiceToTextUserIds" -> thread.pttVoiceToTextUserIds
                    "pttEnabledUserIds" -> thread.pttEnabledUserIds
                    "pttListenOnlyUserIds" -> thread.pttListenOnlyUserIds
                    else -> return@runCatching
                }
                val updatedList = if (enabled) {
                    if (currentList.contains(uid)) return@runCatching
                    currentList + uid
                } else {
                    if (!currentList.contains(uid)) return@runCatching
                    currentList.filter { it != uid }
                }
                val payload = if (fieldName == "pttEnabledUserIds") {
                    mapOf(
                        fieldName to updatedList,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                } else {
                    mapOf(fieldName to updatedList)
                }
                ref.update(payload).await()
            }.onFailure { err ->
                Log.w(TAG, "Failed syncing $fieldName=$enabled on $threadId", err)
            }
        }
    }

    private fun stopPttSpeechAudioPipeLocked() {
        val pipe = pttSpeechAudioPipe
        pttSpeechAudioPipe = null
        pipe?.stopAndCloseWriteEnd()
    }

    private fun destroyPttSpeechRecognizerLocked() {
        stopPttSpeechAudioPipeLocked()
        runCatching { pttSpeechRecognizer?.cancel() }
        runCatching { pttSpeechRecognizer?.destroy() }
        pttSpeechRecognizer = null
        pttSpeechLastEndedCleanly = true
    }

    private fun cancelStopGraceLocked() {
        pttSpeechStopGraceRunnable?.let { mainHandler.removeCallbacks(it) }
        pttSpeechStopGraceRunnable = null
    }

    private fun shouldKeepSpeechRecognizerWarm(): Boolean {
        return _isVolumeDownPttEnabled.value ||
            !_volumeDownVttTargetThreadId.value.isNullOrBlank() ||
            _isPttVoiceToTextEnabled.value ||
            _isPttSilentMode.value ||
            _activeThreadSenderSelfVttOn.value
    }

    private fun resumeLiveKitAudioIfPaused() {
        if (pausedLiveKitForSpeech) {
            pausedLiveKitForSpeech = false
            scope.launch {
                runCatching { liveKitManager?.resumeAudioAfterSpeechRecognition() }
            }
        }
    }

    fun isSpeechCaptureActive(): Boolean = pttSpeechCapturing || _isVttFinalizing.value

    /**
     * Pre-binds Android's SpeechRecognizer service ahead of time (and runs `checkRecognitionSupport`
     * on API 33+ to warm the IPC connection and verify on-device language availability) so pressing
     * Volume Down or the PTT button starts picking up voice immediately.
     */
    fun warmUpPttSpeechRecognizer(context: Context) {
        val appCtx = context.applicationContext
        val hasMic = ContextCompat.checkSelfPermission(
            appCtx,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic) return
        val warmAction = Runnable {
            if (pttSpeechCapturing || _isVttFinalizing.value) return@Runnable
            if (!FastSpeechCaptureHelper.isAnyInlineRecognitionAvailable(appCtx)) return@Runnable
            val preferOnDevice = FastSpeechCaptureHelper.shouldPreferOnDevice(appCtx)
            val existingRecognizer = pttSpeechRecognizer
            if (existingRecognizer != null &&
                pttSpeechLastEndedCleanly &&
                pttSpeechUseOnDevice == preferOnDevice
            ) {
                FastSpeechCaptureHelper.prebindAndVerifySupport(
                    context = appCtx,
                    recognizer = existingRecognizer,
                    isOnDeviceRecognizer = preferOnDevice,
                    onOnDeviceLocaleUnavailable = {
                        if (!pttSpeechCapturing && !_isVttFinalizing.value &&
                            FastSpeechCaptureHelper.isDefaultRecognitionAvailable(appCtx)
                        ) {
                            runCatching {
                                val fallback = ensurePttSpeechRecognizerLocked(
                                    appContext = appCtx,
                                    useOnDevice = false,
                                    forceRecreate = true
                                )
                                FastSpeechCaptureHelper.prebindAndVerifySupport(
                                    context = appCtx,
                                    recognizer = fallback,
                                    isOnDeviceRecognizer = false
                                )
                            }
                        }
                    }
                )
                return@Runnable
            }
            runCatching {
                pttSpeechAppContext = appCtx
                val recognizer = ensurePttSpeechRecognizerLocked(
                    appContext = appCtx,
                    useOnDevice = preferOnDevice,
                    forceRecreate = !pttSpeechLastEndedCleanly
                )
                FastSpeechCaptureHelper.prebindAndVerifySupport(
                    context = appCtx,
                    recognizer = recognizer,
                    isOnDeviceRecognizer = preferOnDevice,
                    onOnDeviceLocaleUnavailable = {
                        if (!pttSpeechCapturing && !_isVttFinalizing.value &&
                            FastSpeechCaptureHelper.isDefaultRecognitionAvailable(appCtx)
                        ) {
                            runCatching {
                                val fallback = ensurePttSpeechRecognizerLocked(
                                    appContext = appCtx,
                                    useOnDevice = false,
                                    forceRecreate = true
                                )
                                FastSpeechCaptureHelper.prebindAndVerifySupport(
                                    context = appCtx,
                                    recognizer = fallback,
                                    isOnDeviceRecognizer = false
                                )
                            }
                        }
                    }
                )
            }.onFailure { err ->
                Log.w(TAG, "Warm-up SpeechRecognizer failed", err)
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            warmAction.run()
        } else {
            mainHandler.post(warmAction)
        }
    }

    fun isInlineSpeechRecognitionAvailable(context: Context): Boolean {
        return FastSpeechCaptureHelper.isAnyInlineRecognitionAvailable(context.applicationContext)
    }

    fun isSystemSpeechPromptAvailable(context: Context): Boolean {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        return runCatching {
            intent.resolveActivity(context.packageManager) != null
        }.getOrDefault(false)
    }

    private fun buildPttSpeechIntent(
        ctx: Context,
        useOnDevice: Boolean = pttSpeechUseOnDevice,
        audioSourceReadFd: android.os.ParcelFileDescriptor? = null
    ): Intent {
        return FastSpeechCaptureHelper.buildFastSpeechIntent(
            context = ctx,
            useOnDevice = useOnDevice,
            audioSourceReadFd = audioSourceReadFd
        )
    }

    private fun cancelReadyTimeoutLocked() {
        pttSpeechReadyTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        pttSpeechReadyTimeoutRunnable = null
    }

    private fun emitSpeechFallbackOrFeedback(threadId: String, fallbackMessage: String) {
        // Keep Voice-to-Text strictly inline; never launch the external Google Speech Services popup.
        _lastPttTranscriptFeedback.value = fallbackMessage
    }

    private fun restartCaptureWithoutAudioPipeLocked(
        ctx: Context,
        sessionToken: Long
    ): Boolean {
        if (pttSpeechSessionToken != sessionToken || !pttSpeechCapturing) return false
        if (pttSpeechRetriedWithoutPipe || _isVttFinalizing.value || _livePttTranscript.value.isNotBlank()) {
            return false
        }
        pttSpeechRetriedWithoutPipe = true
        FastSpeechCaptureHelper.markAudioSourcePipeUnsupported()
        stopPttSpeechAudioPipeLocked()
        cancelReadyTimeoutLocked()
        pttSpeechReady = false
        pttSpeechServiceConfirmed = false
        pttSpeechReadyAtMs = 0L
        _isSpeechRecognizerReady.value = false
        _speechRmsLevel.value = 0f
        return runCatching {
            val useOnDevice = FastSpeechCaptureHelper.shouldPreferOnDevice(ctx)
            val fresh = ensurePttSpeechRecognizerLocked(
                appContext = ctx,
                useOnDevice = useOnDevice,
                forceRecreate = true
            )
            pttSpeechLastEndedCleanly = false
            fresh.startListening(buildPttSpeechIntent(ctx, useOnDevice = useOnDevice, audioSourceReadFd = null))
            if (pttSpeechIsVttOnlySession) {
                scheduleReadyTimeoutLocked(sessionToken, usingAudioPipe = false)
            }
            true
        }.getOrDefault(false)
    }

    private fun scheduleReadyTimeoutLocked(sessionToken: Long, usingAudioPipe: Boolean = false) {
        cancelReadyTimeoutLocked()
        val timeout = Runnable {
            if (pttSpeechSessionToken != sessionToken || !pttSpeechCapturing || pttSpeechServiceConfirmed) return@Runnable
            val ctx = pttSpeechAppContext
            if (usingAudioPipe && ctx != null && restartCaptureWithoutAudioPipeLocked(ctx, sessionToken)) {
                Log.i(TAG, "EXTRA_AUDIO_SOURCE did not confirm in time; switched cleanly to standard SpeechRecognizer")
                return@Runnable
            }
            val targetTid = pttSpeechTargetThreadId
            val wasVttOnly = pttSpeechIsVttOnlySession || _isVoiceToTextOnlyTransmitting.value
            Log.w(TAG, "Inline SpeechRecognizer did not become ready in time")
            cancelStopGraceLocked()
            pttSpeechCapturing = false
            pttSpeechReady = false
            pttSpeechServiceConfirmed = false
            pttSpeechReadyAtMs = 0L
            pttSpeechIsVttOnlySession = false
            pttSpeechTargetThreadId = ""
            _isSpeechRecognizerReady.value = false
            _speechRmsLevel.value = 0f
            _vttTargetThreadId.value = null
            _isVttFinalizing.value = false
            _livePttTranscript.value = ""
            destroyPttSpeechRecognizerLocked()
            resumeLiveKitAudioIfPaused()
            finishVttOnlyCaptureStateIfActive()
            if (ctx != null && shouldKeepSpeechRecognizerWarm()) {
                mainHandler.postDelayed({ warmUpPttSpeechRecognizer(ctx) }, 40L)
            }
            if (wasVttOnly) {
                emitSpeechFallbackOrFeedback(
                    targetTid,
                    "Voice-to-text microphone did not start — please try again."
                )
            }
        }
        pttSpeechReadyTimeoutRunnable = timeout
        mainHandler.postDelayed(timeout, if (usingAudioPipe) 750L else 2_000L)
    }

    fun cancelPttSpeechCapture() {
        val cancelToken = ++pttSpeechSessionToken
        val ctxForWarmup = pttSpeechAppContext
        pttSpeechCapturing = false
        pttSpeechReady = false
        pttSpeechServiceConfirmed = false
        pttSpeechReadyAtMs = 0L
        pttSpeechIsVttOnlySession = false
        pttSpeechRetriedOnDevice = false
        pttSpeechRetriedBusy = false
        pttSpeechRetriedWithoutPipe = false
        _isSpeechRecognizerReady.value = false
        _speechRmsLevel.value = 0f
        _isVttFinalizing.value = false
        _vttTargetThreadId.value = null
        customVttTargetKey = null
        customVttDeliveryCallback = null
        finishVttOnlyCaptureStateIfActive()
        val cancelAction = Runnable {
            if (pttSpeechSessionToken != cancelToken) return@Runnable
            pttSpeechStartRunnable?.let { mainHandler.removeCallbacks(it) }
            pttSpeechStartRunnable = null
            pttSpeechFallbackRunnable?.let { mainHandler.removeCallbacks(it) }
            pttSpeechFallbackRunnable = null
            cancelStopGraceLocked()
            cancelReadyTimeoutLocked()
            pttSpeechTargetThreadId = ""
            _livePttTranscript.value = ""
            destroyPttSpeechRecognizerLocked()
            resumeLiveKitAudioIfPaused()
            if (ctxForWarmup != null && shouldKeepSpeechRecognizerWarm()) {
                mainHandler.postDelayed({ warmUpPttSpeechRecognizer(ctxForWarmup) }, 40L)
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            cancelAction.run()
        } else {
            mainHandler.post(cancelAction)
        }
    }

    private fun startPttSpeechCapture(context: Context, threadId: String, isVttOnly: Boolean) {
        val appCtx = context.applicationContext
        val sessionToken = ++pttSpeechSessionToken
        val wasAlreadyCapturing = pttSpeechCapturing || _isVttFinalizing.value
        pttSpeechCapturing = true
        pttSpeechReady = false
        pttSpeechServiceConfirmed = false
        pttSpeechReadyAtMs = 0L
        pttSpeechIsVttOnlySession = isVttOnly
        pttSpeechRetriedOnDevice = false
        pttSpeechRetriedBusy = false
        pttSpeechRetriedWithoutPipe = false
        _isSpeechRecognizerReady.value = false
        _speechRmsLevel.value = 0f
        _isVttFinalizing.value = false
        _vttTargetThreadId.value = threadId

        val audioManager = runCatching {
            appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        }.getOrNull()
        val wasInNonNormalMode = audioManager != null && audioManager.mode != AudioManager.MODE_NORMAL
        val needAudioModePause = liveKitManager?.isConnected?.value == true
        val useBluetoothMic = AudioOutputRouteManager.currentRoute.value == AudioOutputRoute.BLUETOOTH &&
            AudioOutputRouteManager.isBluetoothAvailable.value &&
            AudioOutputRouteManager.hasBluetoothCommunicationDevice(appCtx)
        if (needAudioModePause) {
            pausedLiveKitForSpeech = true
            runCatching { liveKitManager?.pauseAudioForSpeechRecognition() }
        }
        if (useBluetoothMic) {
            // Keep Bluetooth SCO / BLE headset active so SpeechRecognizer captures the Bluetooth mic
            AudioOutputRouteManager.activateBluetoothMicIfSelected(appCtx)
        } else if (!needAudioModePause && wasInNonNormalMode) {
            // Ensure stale VoIP audio routing never blocks SpeechRecognizer in VTT-only mode
            runCatching { audioManager?.mode = AudioManager.MODE_NORMAL }
        }

        val beginCapture = Runnable {
            if (pttSpeechSessionToken != sessionToken) return@Runnable
            pttSpeechStartRunnable?.let { mainHandler.removeCallbacks(it) }
            pttSpeechStartRunnable = null
            pttSpeechFallbackRunnable?.let { mainHandler.removeCallbacks(it) }
            pttSpeechFallbackRunnable = null
            cancelStopGraceLocked()
            cancelReadyTimeoutLocked()
            stopPttSpeechAudioPipeLocked()
            pttSpeechAppContext = appCtx
            pttSpeechTargetThreadId = threadId
            _livePttTranscript.value = ""
            _lastPttTranscriptFeedback.value = null

            if (!FastSpeechCaptureHelper.isAnyInlineRecognitionAvailable(appCtx)) {
                pttSpeechCapturing = false
                pttSpeechReady = false
                pttSpeechServiceConfirmed = false
                pttSpeechReadyAtMs = 0L
                pttSpeechIsVttOnlySession = false
                pttSpeechTargetThreadId = ""
                _isSpeechRecognizerReady.value = false
                _speechRmsLevel.value = 0f
                _vttTargetThreadId.value = null
                _isVttFinalizing.value = false
                resumeLiveKitAudioIfPaused()
                finishVttOnlyCaptureStateIfActive()
                if (isVttOnly) {
                    emitSpeechFallbackOrFeedback(
                        threadId,
                        "Speech recognition service is not available on this device."
                    )
                } else {
                    _lastPttTranscriptFeedback.value = "Speech recognition service is not available on this device."
                }
                return@Runnable
            }

            val startAction = Runnable {
                if (pttSpeechSessionToken != sessionToken || !pttSpeechCapturing) return@Runnable
                pttSpeechStartRunnable = null
                runCatching {
                    val useOnDevice = FastSpeechCaptureHelper.shouldPreferOnDevice(appCtx)
                    // On Android 13+, open an in-process AudioRecord pipe FIRST (~10-25ms) so
                    // the user's opening words are already buffered while SpeechRecognizer wakes up.
                    val instantPipe = if (FastSpeechCaptureHelper.canUseInstantAudioPipe(
                            isVttOnly = isVttOnly,
                            useBluetoothMic = useBluetoothMic
                        )
                    ) {
                        FastSpeechCaptureHelper.startInstantAudioPipe(
                            onRmsLevel = { level ->
                                if (pttSpeechSessionToken == sessionToken && pttSpeechCapturing) {
                                    _speechRmsLevel.value = level
                                }
                            },
                            onPipeRejectedByRecognizer = {
                                if (pttSpeechSessionToken == sessionToken && pttSpeechCapturing) {
                                    restartCaptureWithoutAudioPipeLocked(appCtx, sessionToken)
                                }
                            }
                        )
                    } else {
                        null
                    }
                    pttSpeechAudioPipe = instantPipe
                    if (instantPipe != null) {
                        pttSpeechReady = true
                        pttSpeechReadyAtMs = SystemClock.elapsedRealtime()
                        _isSpeechRecognizerReady.value = true
                    }

                    val recognizer = ensurePttSpeechRecognizerLocked(
                        appContext = appCtx,
                        useOnDevice = useOnDevice,
                        forceRecreate = wasAlreadyCapturing || !pttSpeechLastEndedCleanly
                    )
                    pttSpeechLastEndedCleanly = false
                    recognizer.startListening(
                        buildPttSpeechIntent(
                            ctx = appCtx,
                            useOnDevice = useOnDevice,
                            audioSourceReadFd = instantPipe?.readFd
                        )
                    )
                    // Close our local copy of readFd immediately after Binder duplicates it to the
                    // RecognitionService so broken-pipe detection fires promptly if unsupported.
                    instantPipe?.closeLocalReadEnd()
                    if (isVttOnly) {
                        scheduleReadyTimeoutLocked(sessionToken, usingAudioPipe = instantPipe != null)
                    }
                }.onFailure { err ->
                    Log.w(TAG, "PTT SpeechRecognizer failed to start", err)
                    stopPttSpeechAudioPipeLocked()
                    pttSpeechCapturing = false
                    pttSpeechReady = false
                    pttSpeechServiceConfirmed = false
                    pttSpeechReadyAtMs = 0L
                    pttSpeechIsVttOnlySession = false
                    pttSpeechTargetThreadId = ""
                    _isSpeechRecognizerReady.value = false
                    _speechRmsLevel.value = 0f
                    _vttTargetThreadId.value = null
                    _isVttFinalizing.value = false
                    cancelStopGraceLocked()
                    cancelReadyTimeoutLocked()
                    destroyPttSpeechRecognizerLocked()
                    resumeLiveKitAudioIfPaused()
                    finishVttOnlyCaptureStateIfActive()
                    if (isVttOnly) {
                        emitSpeechFallbackOrFeedback(
                            threadId,
                            "Could not start voice-to-text — please try again."
                        )
                    } else {
                        _lastPttTranscriptFeedback.value = "Could not start voice-to-text — please try again."
                    }
                }
            }
            if (needAudioModePause) {
                pttSpeechStartRunnable = startAction
                mainHandler.postDelayed(startAction, 15L)
            } else {
                startAction.run()
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            beginCapture.run()
        } else {
            mainHandler.post(beginCapture)
        }
    }

    private fun finishVttOnlyCaptureStateIfActive() {
        if (_isVoiceToTextOnlyTransmitting.value) {
            transmitLimitJob?.cancel()
            transmitLimitJob = null
            _isTransmitting.value = false
            _isVoiceToTextOnlyTransmitting.value = false
            _transmittingElapsedSec.value = 0
            scope.launch { liveKitManager?.setMicEnabled(false) }
        }
    }

    private fun stopPttSpeechCaptureAndSend(
        appContext: Context,
        keepListeningIfNotReady: Boolean = false
    ) {
        val ctx = appContext.applicationContext
        val releaseToken = pttSpeechSessionToken
        val stopAction = Runnable {
            if (pttSpeechSessionToken != releaseToken) return@Runnable
            // If the user held and released while the mic was still starting up or had just opened
            // (< 300ms) in VTT-only mode, keep listening hands-free instead of aborting before their voice is captured.
            val readyElapsedMs = if (pttSpeechReady && pttSpeechReadyAtMs > 0L) {
                SystemClock.elapsedRealtime() - pttSpeechReadyAtMs
            } else {
                0L
            }
            val pipeDetectedSpeech = pttSpeechAudioPipe?.hadVoiceEnergy == true
            val minReadyWindowMs = if (pttSpeechAudioPipe != null) 180L else 280L
            if (keepListeningIfNotReady &&
                pttSpeechIsVttOnlySession &&
                pttSpeechCapturing &&
                (!pttSpeechReady || (!pipeDetectedSpeech && readyElapsedMs < minReadyWindowMs)) &&
                _livePttTranscript.value.isBlank()
            ) {
                _isVoiceToTextOnlyTransmitting.value = true
                _isTransmitting.value = true
                return@Runnable
            }
            cancelReadyTimeoutLocked()
            cancelStopGraceLocked()
            // If user released before the delayed start fired, cancel cleanly
            val pendingStart = pttSpeechStartRunnable
            if (pendingStart != null) {
                mainHandler.removeCallbacks(pendingStart)
                pttSpeechStartRunnable = null
                stopPttSpeechAudioPipeLocked()
                pttSpeechCapturing = false
                pttSpeechReady = false
                pttSpeechServiceConfirmed = false
                pttSpeechReadyAtMs = 0L
                pttSpeechIsVttOnlySession = false
                pttSpeechTargetThreadId = ""
                _isSpeechRecognizerReady.value = false
                _speechRmsLevel.value = 0f
                _vttTargetThreadId.value = null
                _isVttFinalizing.value = false
                _livePttTranscript.value = ""
                resumeLiveKitAudioIfPaused()
                finishVttOnlyCaptureStateIfActive()
                _lastPttTranscriptFeedback.value = "Tap or hold the PTT button while speaking to send Voice-to-Text."
                return@Runnable
            }
            if (!pttSpeechCapturing) {
                stopPttSpeechAudioPipeLocked()
                pttSpeechReady = false
                pttSpeechServiceConfirmed = false
                pttSpeechReadyAtMs = 0L
                _isSpeechRecognizerReady.value = false
                _speechRmsLevel.value = 0f
                _isVttFinalizing.value = false
                _vttTargetThreadId.value = null
                resumeLiveKitAudioIfPaused()
                return@Runnable
            }
            pttSpeechAppContext = ctx
            _isVttFinalizing.value = true
            _speechRmsLevel.value = 0f

            // Hold capture briefly after release so trailing syllables aren't clipped;
            // explicit manual stop (second Vol- tap / Send tap) flushes nearly instantly (20ms).
            val graceDelayMs = if (keepListeningIfNotReady) 95L else 20L
            val graceRunnable = Runnable {
                if (pttSpeechSessionToken != releaseToken || !pttSpeechCapturing) return@Runnable
                pttSpeechStopGraceRunnable = null
                // Closing the pipe's write end sends immediate EOF to SpeechRecognizer.
                stopPttSpeechAudioPipeLocked()
                runCatching { pttSpeechRecognizer?.stopListening() }
                pttSpeechFallbackRunnable?.let { mainHandler.removeCallbacks(it) }
                val fallback = Runnable {
                    if (pttSpeechSessionToken == releaseToken && pttSpeechCapturing) {
                        val targetTid = pttSpeechTargetThreadId
                        val captured = _livePttTranscript.value.trim()
                        val wasReady = pttSpeechReady
                        val wasVttOnly = pttSpeechIsVttOnlySession ||
                            _isVoiceToTextOnlyTransmitting.value ||
                            _isPttVoiceToTextEnabled.value ||
                            _isPttSilentMode.value
                        pttSpeechCapturing = false
                        pttSpeechReady = false
                        pttSpeechServiceConfirmed = false
                        pttSpeechReadyAtMs = 0L
                        pttSpeechIsVttOnlySession = false
                        pttSpeechTargetThreadId = ""
                        _isSpeechRecognizerReady.value = false
                        _speechRmsLevel.value = 0f
                        _vttTargetThreadId.value = null
                        _isVttFinalizing.value = false
                        _livePttTranscript.value = ""
                        destroyPttSpeechRecognizerLocked()
                        resumeLiveKitAudioIfPaused()
                        finishVttOnlyCaptureStateIfActive()
                        if (targetTid.isNotBlank() && captured.isNotBlank()) {
                            sendTranscribedPttMessage(ctx, targetTid, captured)
                        } else if (wasVttOnly) {
                            _lastPttTranscriptFeedback.value = if (!wasReady) {
                                "Voice-to-text microphone did not start — try again."
                            } else {
                                "Didn't catch any speech — press Volume Down or tap PTT, speak clearly, then pause or tap to send."
                            }
                        }
                        if (shouldKeepSpeechRecognizerWarm()) {
                            mainHandler.postDelayed({ warmUpPttSpeechRecognizer(ctx) }, 40L)
                        }
                    }
                }
                pttSpeechFallbackRunnable = fallback
                val fallbackMs = if (_livePttTranscript.value.isNotBlank()) 550L else 850L
                mainHandler.postDelayed(fallback, fallbackMs)
            }
            pttSpeechStopGraceRunnable = graceRunnable
            mainHandler.postDelayed(graceRunnable, graceDelayMs)
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            stopAction.run()
        } else {
            mainHandler.post(stopAction)
        }
    }

    private fun ensurePttSpeechRecognizerLocked(
        appContext: Context,
        useOnDevice: Boolean,
        forceRecreate: Boolean = false
    ): SpeechRecognizer {
        val existing = pttSpeechRecognizer
        if (!forceRecreate && existing != null && pttSpeechUseOnDevice == useOnDevice) {
            return existing
        }
        // Destroy only the previous recognizer instance without tearing down a freshly started audio pipe
        runCatching { pttSpeechRecognizer?.cancel() }
        runCatching { pttSpeechRecognizer?.destroy() }
        pttSpeechRecognizer = null
        val recognizer = if (useOnDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
        } else {
            SpeechRecognizer.createSpeechRecognizer(appContext)
        }
        pttSpeechUseOnDevice = useOnDevice
        pttSpeechLastEndedCleanly = true
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (!pttSpeechCapturing) return
                cancelReadyTimeoutLocked()
                pttSpeechServiceConfirmed = true
                if (!pttSpeechReady) {
                    pttSpeechReady = true
                    pttSpeechReadyAtMs = SystemClock.elapsedRealtime()
                    _isSpeechRecognizerReady.value = true
                }
            }

            override fun onBeginningOfSpeech() {
                if (!pttSpeechCapturing) return
                cancelReadyTimeoutLocked()
                pttSpeechServiceConfirmed = true
                pttSpeechReady = true
                if (pttSpeechReadyAtMs == 0L) {
                    pttSpeechReadyAtMs = SystemClock.elapsedRealtime()
                }
                _isSpeechRecognizerReady.value = true
            }

            override fun onRmsChanged(rmsdB: Float) {
                if (!pttSpeechCapturing) return
                if (pttSpeechAudioPipe == null) {
                    _speechRmsLevel.value = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                }
            }

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                if (!pttSpeechCapturing) return
                stopPttSpeechAudioPipeLocked()
                _speechRmsLevel.value = 0f
            }

            override fun onPartialResults(partialResults: Bundle?) {
                if (!pttSpeechCapturing) return
                cancelReadyTimeoutLocked()
                pttSpeechServiceConfirmed = true
                pttSpeechReady = true
                if (pttSpeechReadyAtMs == 0L) {
                    pttSpeechReadyAtMs = SystemClock.elapsedRealtime()
                }
                _isSpeechRecognizerReady.value = true
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotBlank()) {
                    _livePttTranscript.value = partial
                }
            }

            override fun onResults(results: Bundle?) {
                if (!pttSpeechCapturing) return
                cancelReadyTimeoutLocked()
                cancelStopGraceLocked()
                stopPttSpeechAudioPipeLocked()
                pttSpeechFallbackRunnable?.let { mainHandler.removeCallbacks(it) }
                pttSpeechFallbackRunnable = null
                val targetTid = pttSpeechTargetThreadId
                val ctx = pttSpeechAppContext ?: appContext
                val wasVttOnly = pttSpeechIsVttOnlySession ||
                    _isVoiceToTextOnlyTransmitting.value ||
                    _isPttVoiceToTextEnabled.value ||
                    _isPttSilentMode.value
                val finalText = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                    .ifBlank { _livePttTranscript.value.trim() }
                pttSpeechCapturing = false
                pttSpeechReady = false
                pttSpeechServiceConfirmed = false
                pttSpeechReadyAtMs = 0L
                pttSpeechIsVttOnlySession = false
                pttSpeechLastEndedCleanly = true
                pttSpeechTargetThreadId = ""
                _isSpeechRecognizerReady.value = false
                _speechRmsLevel.value = 0f
                _vttTargetThreadId.value = null
                _isVttFinalizing.value = false
                _livePttTranscript.value = ""
                // Keep SpeechRecognizer bound & warm for instant startup on the next press
                resumeLiveKitAudioIfPaused()
                finishVttOnlyCaptureStateIfActive()
                if (targetTid.isNotBlank() && finalText.isNotBlank()) {
                    sendTranscribedPttMessage(ctx, targetTid, finalText)
                } else if (wasVttOnly) {
                    _lastPttTranscriptFeedback.value = "Didn't catch any speech — tap PTT and speak clearly."
                }
            }

            override fun onError(error: Int) {
                if (!pttSpeechCapturing) return
                cancelReadyTimeoutLocked()
                cancelStopGraceLocked()
                val ctx = pttSpeechAppContext ?: appContext
                val currentToken = pttSpeechSessionToken
                val activePipe = pttSpeechAudioPipe
                val pipeHadVoice = activePipe?.hadVoiceEnergy == true
                stopPttSpeechAudioPipeLocked()

                // If EXTRA_AUDIO_SOURCE caused an audio/client/server failure (or missed voice despite
                // strong AudioRecord energy), remember it as unsupported and retry cleanly on standard mic.
                if (activePipe != null &&
                    FastSpeechCaptureHelper.isPipeFailureError(error, pipeHadVoice) &&
                    restartCaptureWithoutAudioPipeLocked(ctx, currentToken)
                ) {
                    return
                }

                if (pttSpeechUseOnDevice && FastSpeechCaptureHelper.isOnDevicePermanentError(error)) {
                    FastSpeechCaptureHelper.markOnDeviceUnsupported()
                }
                if (!pttSpeechUseOnDevice &&
                    (error == SpeechRecognizer.ERROR_NETWORK ||
                        error == SpeechRecognizer.ERROR_CLIENT ||
                        FastSpeechCaptureHelper.isOnDevicePermanentError(error))
                ) {
                    FastSpeechCaptureHelper.markOfflineExtraUnsupported()
                }

                // If a reused recognizer reported busy right at start, cleanly recreate and retry immediately
                if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY &&
                    !pttSpeechRetriedBusy &&
                    !_isVttFinalizing.value &&
                    _livePttTranscript.value.isBlank()
                ) {
                    pttSpeechRetriedBusy = true
                    runCatching {
                        val fresh = ensurePttSpeechRecognizerLocked(
                            appContext = ctx,
                            useOnDevice = pttSpeechUseOnDevice,
                            forceRecreate = true
                        )
                        pttSpeechLastEndedCleanly = false
                        fresh.startListening(buildPttSpeechIntent(ctx, useOnDevice = pttSpeechUseOnDevice))
                        if (pttSpeechIsVttOnlySession) {
                            scheduleReadyTimeoutLocked(currentToken, usingAudioPipe = false)
                        }
                        return
                    }.onFailure { err ->
                        Log.w(TAG, "Busy PTT speech retry failed", err)
                    }
                }

                val onDeviceAvailableForRetry = FastSpeechCaptureHelper.shouldPreferOnDevice(ctx)
                val defaultAvailableForRetry = FastSpeechCaptureHelper.isDefaultRecognitionAvailable(ctx)
                val targetRetryOnDevice: Boolean? = when {
                    !pttSpeechUseOnDevice && onDeviceAvailableForRetry -> true
                    pttSpeechUseOnDevice && defaultAvailableForRetry -> false
                    else -> null
                }
                val canRetryAlternateInline = targetRetryOnDevice != null &&
                    !pttSpeechRetriedOnDevice &&
                    !_isVttFinalizing.value &&
                    _livePttTranscript.value.isBlank() &&
                    error != SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS &&
                    error != SpeechRecognizer.ERROR_NO_MATCH &&
                    error != SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                if (canRetryAlternateInline && targetRetryOnDevice != null) {
                    pttSpeechRetriedOnDevice = true
                    runCatching {
                        val alternateRecognizer = ensurePttSpeechRecognizerLocked(
                            appContext = ctx,
                            useOnDevice = targetRetryOnDevice,
                            forceRecreate = true
                        )
                        pttSpeechLastEndedCleanly = false
                        alternateRecognizer.startListening(
                            buildPttSpeechIntent(ctx, useOnDevice = targetRetryOnDevice)
                        )
                        if (pttSpeechIsVttOnlySession) {
                            scheduleReadyTimeoutLocked(currentToken, usingAudioPipe = false)
                        }
                        return
                    }.onFailure { err ->
                        Log.w(TAG, "Alternate inline PTT speech retry failed", err)
                    }
                }

                pttSpeechFallbackRunnable?.let { mainHandler.removeCallbacks(it) }
                pttSpeechFallbackRunnable = null
                val targetTid = pttSpeechTargetThreadId
                val wasVttOnly = pttSpeechIsVttOnlySession ||
                    _isVoiceToTextOnlyTransmitting.value ||
                    _isPttVoiceToTextEnabled.value ||
                    _isPttSilentMode.value
                val partial = _livePttTranscript.value.trim()
                val isSpeechSilenceError =
                    error == SpeechRecognizer.ERROR_NO_MATCH ||
                        error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                pttSpeechCapturing = false
                pttSpeechReady = false
                pttSpeechServiceConfirmed = false
                pttSpeechReadyAtMs = 0L
                pttSpeechIsVttOnlySession = false
                pttSpeechTargetThreadId = ""
                _isSpeechRecognizerReady.value = false
                _speechRmsLevel.value = 0f
                _vttTargetThreadId.value = null
                _isVttFinalizing.value = false
                _livePttTranscript.value = ""
                if (isSpeechSilenceError) {
                    // Normal silence timeout — keep SpeechRecognizer bound and warm
                    pttSpeechLastEndedCleanly = true
                } else {
                    destroyPttSpeechRecognizerLocked()
                    if (shouldKeepSpeechRecognizerWarm()) {
                        mainHandler.postDelayed({ warmUpPttSpeechRecognizer(ctx) }, 40L)
                    }
                }
                resumeLiveKitAudioIfPaused()
                finishVttOnlyCaptureStateIfActive()
                if (targetTid.isNotBlank() && partial.isNotBlank()) {
                    sendTranscribedPttMessage(ctx, targetTid, partial)
                } else if (wasVttOnly) {
                    val errorFeedback = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error — check microphone."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Voice-to-text could not connect — try again."
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Didn't catch any speech — press Volume Down or tap PTT and speak clearly."
                        else -> "Voice-to-text interrupted (code $error) — try again."
                    }
                    _lastPttTranscriptFeedback.value = errorFeedback
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        pttSpeechRecognizer = recognizer
        return recognizer
    }

    private fun sendTranscribedPttMessage(appContext: Context, threadId: String, spokenText: String) {
        val cleanText = spokenText.trim().take(480)
        if (cleanText.isBlank() || threadId.isBlank()) return

        // Custom foreground window Voice-to-Text (e.g., Chat Room message or Post/Reel comment)
        val activeCustomKey = customVttTargetKey
        val activeCustomCallback = customVttDeliveryCallback
        if (activeCustomKey != null && threadId == activeCustomKey && activeCustomCallback != null) {
            customVttTargetKey = null
            customVttDeliveryCallback = null
            val deliver = Runnable {
                runCatching { activeCustomCallback.invoke(cleanText) }
                _lastPttTranscriptFeedback.value = "Voice-to-Text: \"$cleanText\""
            }
            if (Looper.myLooper() == Looper.getMainLooper()) {
                deliver.run()
            } else {
                mainHandler.post(deliver)
            }
            return
        }
        // Never attempt a Firestore directThreads write for a custom window key whose callback was disposed
        if (threadId.startsWith(CUSTOM_VTT_KEY_PREFIX)) {
            return
        }

        val formattedText = "🎙️ $cleanText"

        val screenHandler = onDeliverVttMessage
        if (screenHandler != null) {
            if (Looper.myLooper() == Looper.getMainLooper()) {
                val handled = runCatching { screenHandler.invoke(threadId, cleanText) }.getOrDefault(false)
                if (handled) {
                    _lastPttTranscriptFeedback.value = "Voice-to-Text sent: \"$cleanText\""
                    _vttMessageSentEvents.tryEmit(threadId to cleanText)
                    return
                }
            } else {
                mainHandler.post {
                    val activeHandler = onDeliverVttMessage
                    val handled = activeHandler != null &&
                        runCatching { activeHandler.invoke(threadId, cleanText) }.getOrDefault(false)
                    if (handled) {
                        _lastPttTranscriptFeedback.value = "Voice-to-Text sent: \"$cleanText\""
                        _vttMessageSentEvents.tryEmit(threadId to cleanText)
                    } else {
                        sendTranscribedPttMessageDirectToFirestore(appContext, threadId, cleanText, formattedText)
                    }
                }
                return
            }
        }
        sendTranscribedPttMessageDirectToFirestore(appContext, threadId, cleanText, formattedText)
    }

    private fun sendTranscribedPttMessageDirectToFirestore(
        appContext: Context,
        threadId: String,
        cleanText: String,
        formattedText: String
    ) {

        scope.launch(Dispatchers.IO) {
            val outcome = runCatching {
                val uid = Firebase.auth.currentUser?.uid
                    ?: cachedMyUserId.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("Not signed in")
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val threadRef = db.collection("directThreads").document(threadId)
                val thread = threadRef.get().await().toObject(DirectThread::class.java)
                    ?: throw IllegalStateException("Chat thread unavailable")
                if (thread.voxOfficial) throw IllegalStateException("Cannot reply in Official VOX thread")
                if (!thread.participantIds.contains(uid)) throw IllegalStateException("You are not a participant in this chat")
                if (thread.isUserKicked(uid)) throw IllegalStateException("You are removed from this chat")
                if (thread.hasAnyBlock()) throw IllegalStateException("Messaging is blocked in this chat")
                if (thread.isGroup && (thread.isMutedInGroup(uid) || thread.isBannedInGroup(uid) || thread.isBouncedInGroup(uid))) {
                    throw IllegalStateException("You cannot send messages in this group right now")
                }

                val profileSnap = runCatching { db.collection("users").document(uid).get().await() }.getOrNull()
                val staffSnap = runCatching { db.collection("staffRoles").document(uid).get().await() }.getOrNull()
                val realTier = StaffTier.fromRaw(staffSnap?.getString("staffTier"))
                if (realTier != StaffTier.ADMIN &&
                    (profileSnap?.getBoolean("disableMessaging") == true ||
                        profileSnap?.getBoolean("messagingDisabled") == true)
                ) {
                    throw IllegalStateException("Messaging is disabled on your account")
                }
                val senderName = profileSnap?.getString("customDisplayName")?.trim()?.takeIf { it.isNotBlank() }
                    ?: profileSnap?.getString("displayName")?.trim()?.takeIf { it.isNotBlank() }
                    ?: cachedMyDisplayName.takeIf { it.isNotBlank() && it != "Member" }
                    ?: Firebase.auth.currentUser?.displayName?.trim()?.takeIf { it.isNotBlank() }
                    ?: "Member"
                val senderTier = when (profileSnap?.getString("customMembershipTier")?.trim()?.uppercase()) {
                    "ADMIN" -> if (realTier == StaffTier.ADMIN) StaffTier.ADMIN else realTier
                    "SUPPORT" -> if (realTier.isStaff()) StaffTier.SUPPORT else StaffTier.USER
                    "FREE", "PRO", "VIP_PRO", "BUSINESS" -> StaffTier.USER
                    else -> realTier
                }

                val boundedText = formattedText.take(DirectMessage.maxMessageLengthFor(realTier))
                val msgRef = threadRef.collection("messages").document()
                val msgPayload = mutableMapOf<String, Any>(
                    "threadId" to threadId,
                    "participantIds" to thread.participantIds,
                    "senderId" to uid,
                    "senderName" to senderName.take(40),
                    "senderTier" to senderTier.name,
                    "text" to boundedText,
                    "messageType" to DirectMessage.TYPE_TEXT,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                if (thread.companyOwnerId.isNotBlank()) {
                    msgPayload["companyOwnerId"] = thread.companyOwnerId
                }
                if (thread.disappearingDurationSec > 0L) {
                    msgPayload["expiresAtMillis"] = System.currentTimeMillis() + (thread.disappearingDurationSec * 1000L)
                }
                val unreadRecipients = thread.participantIds.filter { it != uid }
                val threadUpdate = mutableMapOf<String, Any>(
                    "lastMessageText" to boundedText.take(300),
                    "lastMessageSenderId" to uid,
                    "lastSenderId" to uid,
                    "lastSenderName" to senderName.take(40),
                    "unreadByUserIds" to unreadRecipients,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (thread.typingByUserId.containsKey(uid)) {
                    threadUpdate["typingByUserId.$uid"] = FieldValue.delete()
                }
                commitDmMessageBatch(db, msgRef, msgPayload, threadRef, threadUpdate)
            }
            outcome.onSuccess {
                _lastPttTranscriptFeedback.value = "Voice-to-Text sent: \"$cleanText\""
                _vttMessageSentEvents.tryEmit(threadId to cleanText)
            }.onFailure { err ->
                Log.w(TAG, "Failed posting PTT Voice-to-Text message", err)
                _lastPttTranscriptFeedback.value = "Could not send Voice-to-Text: ${err.message ?: "Please try again."}"
            }
        }
    }

    private fun shouldShowFloatingOverlayFor(threadId: String?): Boolean {
        return PttOverlayPolicy.shouldShowFloatingCircleButton(
            threadId = threadId,
            isVolumeDownPttEnabled = _isVolumeDownPttEnabled.value,
            isListenOnlyMode = _isListenOnlyMode.value,
            isFloatingPttEnabled = _isFloatingPttEnabled.value,
            floatingButtonDockedThreadId = _floatingButtonDockedThreadId.value,
            isLockScreenOpen = _isLockScreenOpen.value,
            isAppInBackground = _isAppInBackground.value,
            isKeyguardOrScreenLocked = false,
            isBackgroundFloatingBubbleEnabled = _isBackgroundFloatingPttBubbleEnabled.value
        )
    }

    internal fun shouldShowFloatingCircleButton(
        threadId: String?,
        isVolumeDownPttEnabled: Boolean,
        isListenOnlyMode: Boolean,
        isFloatingPttEnabled: Boolean,
        floatingButtonDockedThreadId: String?,
        isLockScreenOpen: Boolean,
        isAppInBackground: Boolean = false,
        isKeyguardOrScreenLocked: Boolean = false,
        isBackgroundFloatingBubbleEnabled: Boolean = _isBackgroundFloatingPttBubbleEnabled.value
    ): Boolean = PttOverlayPolicy.shouldShowFloatingCircleButton(
        threadId = threadId,
        isVolumeDownPttEnabled = isVolumeDownPttEnabled,
        isListenOnlyMode = isListenOnlyMode,
        isFloatingPttEnabled = isFloatingPttEnabled,
        floatingButtonDockedThreadId = floatingButtonDockedThreadId,
        isLockScreenOpen = isLockScreenOpen,
        isAppInBackground = isAppInBackground,
        isKeyguardOrScreenLocked = isKeyguardOrScreenLocked,
        isBackgroundFloatingBubbleEnabled = isBackgroundFloatingBubbleEnabled
    )

    internal fun shouldShowSystemBackgroundFloatingPttBubble(
        isBackgroundFloatingBubbleEnabled: Boolean,
        canDrawOverlays: Boolean,
        isPttMode: Boolean,
        threadId: String?,
        isConnectedOrConnecting: Boolean,
        isListenOnlyMode: Boolean,
        isAppInBackground: Boolean,
        isLockScreenOpen: Boolean,
        isKeyguardOrScreenLocked: Boolean,
        isDismissedForCurrentBackgroundCycle: Boolean
    ): Boolean = PttOverlayPolicy.shouldShowSystemBackgroundFloatingPttBubble(
        isBackgroundFloatingBubbleEnabled = isBackgroundFloatingBubbleEnabled,
        canDrawOverlays = canDrawOverlays,
        isPttMode = isPttMode,
        threadId = threadId,
        isConnectedOrConnecting = isConnectedOrConnecting,
        isListenOnlyMode = isListenOnlyMode,
        isAppInBackground = isAppInBackground,
        isLockScreenOpen = isLockScreenOpen,
        isKeyguardOrScreenLocked = isKeyguardOrScreenLocked,
        isDismissedForCurrentBackgroundCycle = isDismissedForCurrentBackgroundCycle
    )

    internal fun shouldShowBackgroundLivePttBanner(
        isPttMode: Boolean,
        threadId: String?,
        isConnectedOrConnecting: Boolean,
        isAppInBackground: Boolean,
        isLockScreenOpen: Boolean,
        isKeyguardOrScreenLocked: Boolean,
        canDrawOverlays: Boolean
    ): Boolean = PttOverlayPolicy.shouldShowBackgroundLivePttBanner(
        isPttMode = isPttMode,
        threadId = threadId,
        isConnectedOrConnecting = isConnectedOrConnecting,
        isAppInBackground = isAppInBackground,
        isLockScreenOpen = isLockScreenOpen,
        isKeyguardOrScreenLocked = isKeyguardOrScreenLocked,
        canDrawOverlays = canDrawOverlays
    )

    fun setBackgroundFloatingPttBubbleEnabled(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        _isBackgroundFloatingPttBubbleEnabled.value = enabled
        DirectMessageNotificationPrefs.setBackgroundFloatingPttBubbleEnabled(appContext, enabled)
        if (!enabled) {
            PrivateCallForegroundService.hideFloatingPttOverlay(appContext)
        } else if (PrivateCallForegroundService.isRunning) {
            PrivateCallForegroundService.refreshOverlayVisibility(appContext)
        }
    }

    fun setFloatingPttEnabled(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        _isFloatingPttEnabled.value = enabled
        _floatingButtonDockedThreadId.value = null
        _pendingFloatingClosePrompt.value = null
        DirectMessageNotificationPrefs.setFloatingPttEnabled(appContext, enabled)
        val tid = _activeThreadId.value
        val peer = _activePeerName.value
        if (!enabled) {
            PrivateCallForegroundService.hideFloatingPttOverlay(appContext)
        } else if (!tid.isNullOrBlank() && (_isConnected.value || _isConnecting.value)) {
            PrivateCallForegroundService.startPtt(
                context = appContext,
                threadId = tid,
                peerName = peer,
                isTransmitting = _isTransmitting.value,
                showFloatingOverlay = shouldShowFloatingOverlayFor(tid)
            )
        }
    }

    fun toggleFloatingPttEnabled(context: Context) {
        setFloatingPttEnabled(context, !_isFloatingPttEnabled.value)
    }

    /** Called when user taps close (X) on the floating PTT button while the app is open. */
    fun requestFloatingPttClosePrompt(threadId: String? = _activeThreadId.value, peerName: String? = _activePeerName.value) {
        val tid = threadId?.takeIf { it.isNotBlank() } ?: _activeThreadId.value ?: return
        val peer = peerName?.takeIf { it.isNotBlank() } ?: _activePeerName.value.ifBlank { "Private Chat" }
        _pendingFloatingClosePrompt.value = FloatingClosePrompt(threadId = tid, peerName = peer)
    }

    fun dismissFloatingPttClosePrompt() {
        _pendingFloatingClosePrompt.value = null
    }

    /**
     * User closed the floating PTT button and chose to KEEP the PTT stream open.
     * Hides the floating overlay and docks a matching circle PTT button inside the Private DM.
     */
    fun dockFloatingPttToDm(context: Context, threadId: String? = _activeThreadId.value) {
        val appContext = context.applicationContext
        val tid = threadId?.takeIf { it.isNotBlank() } ?: _activeThreadId.value
        _pendingFloatingClosePrompt.value = null
        if (!tid.isNullOrBlank()) {
            _floatingButtonDockedThreadId.value = tid
        }
        setTransmitting(appContext, false, threadId = tid)
        PrivateCallForegroundService.hideFloatingPttOverlay(appContext)
    }

    /**
     * User double-tapped the docked circle PTT button inside the Private DM to reopen the floating PTT button.
     */
    fun reopenFloatingPttFromDock(context: Context) {
        val appContext = context.applicationContext
        _floatingButtonDockedThreadId.value = null
        _pendingFloatingClosePrompt.value = null
        _isFloatingPttEnabled.value = true
        DirectMessageNotificationPrefs.setFloatingPttEnabled(appContext, true)
        triggerPttHaptic(appContext)
        val tid = _activeThreadId.value
        val peer = _activePeerName.value
        if (!tid.isNullOrBlank() && (_isConnected.value || _isConnecting.value)) {
            PrivateCallForegroundService.startPtt(
                context = appContext,
                threadId = tid,
                peerName = peer,
                isTransmitting = _isTransmitting.value,
                showFloatingOverlay = !_isListenOnlyMode.value
            )
        }
    }

    private fun DocumentSnapshot.stringListField(field: String): List<String> {
        val raw = get(field) as? List<*> ?: return emptyList()
        return raw.mapNotNull { (it as? String)?.takeIf { s -> s.isNotBlank() } }
    }

    /**
     * User chose to END the PTT stream completely: disconnects live audio, stops foreground service,
     * disables PTT for the current user in Firestore (so the PTT Live button is deselected in DM),
     * and notifies the DM user(s) that they disconnected from Push-to-Talk.
     */
    fun endPttSessionAndDisableInThread(
        context: Context,
        threadId: String? = _activeThreadId.value,
        disconnectAllDmThreads: Boolean = false,
        notifyDmUsers: Boolean = true,
        senderDisplayNameOverride: String? = null,
        senderTierOverride: StaffTier? = null,
        markAsUserEnded: Boolean = true,
        isSignalDropTimeout: Boolean = false
    ) {
        val appContext = context.applicationContext
        val primaryTid = threadId?.takeIf { it.isNotBlank() }
            ?: _activeThreadId.value?.takeIf { it.isNotBlank() }
            ?: getSavedLastThreadId(appContext).takeIf { it.isNotBlank() }
        if (disconnectAllDmThreads) {
            if (markAsUserEnded) {
                val allActiveIds = buildSet {
                    if (!primaryTid.isNullOrBlank()) add(primaryTid)
                    addAll(_userOptedInPttThreadIds.value)
                    addAll(secondaryConnections.keys)
                }
                allActiveIds.forEach { markUserEndedCurrentPttSession(it) }
            }
            clearAllUserOptedInPttThreads()
        } else if (!primaryTid.isNullOrBlank()) {
            if (markAsUserEnded) {
                markUserEndedCurrentPttSession(primaryTid)
            }
            clearUserOptedInPttForThread(primaryTid)
        }
        if (!primaryTid.isNullOrBlank()) {
            _pendingDisablePttThreadIds.value = _pendingDisablePttThreadIds.value + primaryTid
            if (_isPttSilentMode.value) {
                _isPttSilentMode.value = false
                DirectMessageNotificationPrefs.setPttSilentModeEnabled(appContext, false)
            }
        }
        _pendingFloatingClosePrompt.value = null
        _floatingButtonDockedThreadId.value = null
        if (disconnectAllDmThreads || primaryTid.isNullOrBlank()) {
            disconnect(appContext)
        } else {
            disconnectThread(appContext, primaryTid)
        }

        scope.launch(Dispatchers.IO) {
            val trackedDisableIds = linkedSetOf<String>()
            if (!primaryTid.isNullOrBlank()) {
                trackedDisableIds += primaryTid
            }
            try {
                val authUser = Firebase.auth.currentUser
                val uid = authUser?.uid
                    ?: cachedMyUserId.takeIf { it.isNotBlank() }
                    ?: return@launch
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)

                data class PttDisableTarget(
                    val id: String,
                    val participantIds: List<String>,
                    val blockedByUserIds: List<String>,
                    val kickedUserIds: List<String>,
                    val pttEnabledUserIds: List<String>,
                    val pttListenOnlyUserIds: List<String>,
                    val isGroup: Boolean,
                    val groupAdminId: String,
                    val groupAdminTalking: Boolean,
                    val userAId: String,
                    val voxOfficial: Boolean,
                    val companyOwnerId: String,
                    val mutedUserIds: List<String>,
                    val bannedUserIds: List<String>,
                    val bouncedUntilMillis: Long
                )

                fun DocumentSnapshot.toPttDisableTarget(): PttDisableTarget? {
                    if (!exists()) return null
                    val parsed = runCatching { toObject(DirectThread::class.java) }.getOrNull()
                    val participants = parsed?.participantIds?.takeIf { it.isNotEmpty() }
                        ?: stringListField("participantIds")
                    val pttEnabled = parsed?.pttEnabledUserIds?.takeIf { it.isNotEmpty() }
                        ?: stringListField("pttEnabledUserIds")
                    val listenOnly = parsed?.pttListenOnlyUserIds?.takeIf { it.isNotEmpty() }
                        ?: stringListField("pttListenOnlyUserIds")
                    val blocked = parsed?.blockedByUserIds?.takeIf { it.isNotEmpty() }
                        ?: stringListField("blockedByUserIds")
                    val kicked = parsed?.kickedUserIds?.takeIf { it.isNotEmpty() }
                        ?: stringListField("kickedUserIds")
                    val isGroup = (getBoolean("isGroup") == true) ||
                        (getBoolean("group") == true) ||
                        (parsed?.isGroup == true)
                    val bouncedMap = get("bouncedUntilByUserId") as? Map<*, *>
                    val bouncedUntil = (bouncedMap?.get(uid) as? Number)?.toLong()
                        ?: parsed?.groupBounceUntilMillis(uid)
                        ?: 0L
                    return PttDisableTarget(
                        id = id,
                        participantIds = participants,
                        blockedByUserIds = blocked,
                        kickedUserIds = kicked,
                        pttEnabledUserIds = pttEnabled,
                        pttListenOnlyUserIds = listenOnly,
                        isGroup = isGroup,
                        groupAdminId = parsed?.groupAdminId?.ifBlank { getString("groupAdminId").orEmpty() }
                            ?: getString("groupAdminId").orEmpty(),
                        groupAdminTalking = (getBoolean("groupAdminTalking") == true) ||
                            (parsed?.groupAdminTalking == true),
                        userAId = parsed?.userAId?.ifBlank { getString("userAId").orEmpty() }
                            ?: getString("userAId").orEmpty(),
                        voxOfficial = (getBoolean("voxOfficial") == true) || (parsed?.voxOfficial == true),
                        companyOwnerId = parsed?.companyOwnerId?.ifBlank { getString("companyOwnerId").orEmpty() }
                            ?: getString("companyOwnerId").orEmpty(),
                        mutedUserIds = parsed?.mutedUserIds?.takeIf { it.isNotEmpty() }
                            ?: stringListField("mutedUserIds"),
                        bannedUserIds = parsed?.bannedUserIds?.takeIf { it.isNotEmpty() }
                            ?: stringListField("bannedUserIds"),
                        bouncedUntilMillis = bouncedUntil
                    )
                }

                // Collect all DM threads where this user is a participant and has PTT Live or Listen-Only enabled
                val targetsById = linkedMapOf<String, PttDisableTarget>()
                if (!primaryTid.isNullOrBlank()) {
                    runCatching {
                        val snap = db.collection("directThreads").document(primaryTid).get().await()
                        snap.toPttDisableTarget()?.let { target ->
                            targetsById[target.id] = target
                        }
                    }.onFailure { err ->
                        Log.w(TAG, "Failed loading primary PTT thread $primaryTid", err)
                    }
                }
                if (disconnectAllDmThreads || targetsById.isEmpty()) {
                    runCatching {
                        val myThreadsSnap = db.collection("directThreads")
                            .whereArrayContains("participantIds", uid)
                            .get()
                            .await()
                        myThreadsSnap.documents.forEach { doc ->
                            doc.toPttDisableTarget()?.let { target ->
                                if (target.pttEnabledUserIds.contains(uid) ||
                                    target.pttListenOnlyUserIds.contains(uid)
                                ) {
                                    targetsById[target.id] = target
                                }
                            }
                        }
                    }.onFailure { err ->
                        Log.w(TAG, "Failed querying DM threads to disable PTT", err)
                    }
                }
                if (targetsById.isEmpty()) return@launch

                trackedDisableIds.addAll(targetsById.keys)
                _pendingDisablePttThreadIds.value = _pendingDisablePttThreadIds.value + trackedDisableIds
                if (markAsUserEnded) {
                    trackedDisableIds.forEach { markUserEndedCurrentPttSession(it) }
                }

                val isBootstrappedAdmin = authUser != null &&
                    authUser.isEmailVerified &&
                    authUser.email.equals(VoxStageRepository.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
                val staffSnap = if (!isBootstrappedAdmin) {
                    runCatching { db.collection("staffRoles").document(uid).get().await() }.getOrNull()
                } else {
                    null
                }
                val realTier = if (isBootstrappedAdmin) {
                    StaffTier.ADMIN
                } else {
                    StaffTier.fromRaw(staffSnap?.getString("staffTier"))
                }
                val isRealAppAdmin = isBootstrappedAdmin || realTier == StaffTier.ADMIN

                // Step 1: Immediately clear PTT Live & Listen-Only flags in Firestore BEFORE any optional notice work
                val disabledTargets = mutableListOf<PttDisableTarget>()
                targetsById.values.forEach { target ->
                    if (target.id.isBlank() ||
                        target.blockedByUserIds.isNotEmpty() ||
                        target.kickedUserIds.contains(uid) ||
                        !target.participantIds.contains(uid)
                    ) {
                        return@forEach
                    }
                    val hadPttEnabled = target.pttEnabledUserIds.contains(uid)
                    val selfRemovedList = target.pttEnabledUserIds.filter { it != uid }
                    val shouldAdminClearSoloRemaining =
                        isRealAppAdmin && target.pttEnabledUserIds.isNotEmpty() && selfRemovedList.size <= 1
                    val hadListenOnly = target.pttListenOnlyUserIds.contains(uid)
                    if (!hadPttEnabled && !shouldAdminClearSoloRemaining && !hadListenOnly && target.id != primaryTid) {
                        return@forEach
                    }

                    val threadRef = db.collection("directThreads").document(target.id)

                    // Perform each list toggle in its own rules-compliant update (diffKeys.hasOnly)
                    if (hadPttEnabled || shouldAdminClearSoloRemaining) {
                        val preferredList = if (shouldAdminClearSoloRemaining) emptyList() else selfRemovedList
                        val primaryResult = runCatching {
                            threadRef.update(
                                mapOf(
                                    "pttEnabledUserIds" to preferredList,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                        if (primaryResult.isFailure && shouldAdminClearSoloRemaining && hadPttEnabled && selfRemovedList.isNotEmpty()) {
                            // Fallback to self-only removal if admin clear was rejected
                            runCatching {
                                threadRef.update(
                                    mapOf(
                                        "pttEnabledUserIds" to selfRemovedList,
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                ).await()
                            }.onFailure { err ->
                                Log.w(TAG, "Failed clearing pttEnabledUserIds (fallback) on ${target.id}", err)
                            }
                        } else if (primaryResult.isFailure) {
                            Log.w(TAG, "Failed clearing pttEnabledUserIds on ${target.id}", primaryResult.exceptionOrNull())
                        }
                    }

                    if (hadListenOnly) {
                        val nextListenOnly = target.pttListenOnlyUserIds.filter { it != uid }
                        runCatching {
                            threadRef.update(
                                mapOf(
                                    "pttListenOnlyUserIds" to nextListenOnly,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }.onFailure { err ->
                            Log.w(TAG, "Failed clearing pttListenOnlyUserIds on ${target.id}", err)
                        }
                    }

                    val hadThreadDnd = (_isPttSilentMode.value || _threadDndActiveForMe.value) &&
                        !_isIncomingPttMutedToVtt.value
                    if (hadThreadDnd) {
                        runCatching {
                            val freshSnap = threadRef.get().await()
                            val currentDnd = (freshSnap.get("pttDndUserIds") as? List<*>)
                                ?.mapNotNull { it as? String }
                                .orEmpty()
                            if (currentDnd.contains(uid)) {
                                threadRef.update(
                                    mapOf(
                                        "pttDndUserIds" to currentDnd.filter { it != uid }
                                    )
                                ).await()
                            }
                        }.onFailure { err ->
                            Log.w(TAG, "Failed clearing pttDndUserIds on ${target.id}", err)
                        }
                    }

                    val effectiveGroupAdmin = target.groupAdminId.ifBlank {
                        target.userAId.ifBlank { target.participantIds.firstOrNull().orEmpty() }
                    }
                    if (target.isGroup && target.groupAdminTalking && (effectiveGroupAdmin == uid || isRealAppAdmin)) {
                        runCatching {
                            threadRef.update(
                                mapOf(
                                    "groupAdminTalking" to false,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }.onFailure { err ->
                            Log.w(TAG, "Failed clearing groupAdminTalking on ${target.id}", err)
                        }
                    }

                    disabledTargets += target
                }

                // Step 2: Optionally notify DM users that the user disconnected from Push-to-Talk
                if (notifyDmUsers && disabledTargets.isNotEmpty()) {
                    val profileSnap = runCatching { db.collection("users").document(uid).get().await() }.getOrNull()
                    val messagingDisabled = profileSnap?.getBoolean("disableMessaging") == true ||
                        profileSnap?.getBoolean("messagingDisabled") == true
                    val senderName = senderDisplayNameOverride?.trim()?.takeIf { it.isNotBlank() }
                        ?: profileSnap?.getString("customDisplayName")?.trim()?.takeIf { it.isNotBlank() }
                        ?: profileSnap?.getString("displayName")?.trim()?.takeIf { it.isNotBlank() }
                        ?: cachedMyDisplayName.takeIf { it.isNotBlank() && it != "Member" }
                        ?: authUser?.displayName?.trim()?.takeIf { it.isNotBlank() }
                        ?: "Member"
                    val senderTier = senderTierOverride ?: when (profileSnap?.getString("customMembershipTier")?.trim()?.uppercase()) {
                        "ADMIN" -> StaffTier.ADMIN
                        "SUPPORT" -> StaffTier.SUPPORT
                        "FREE", "PRO", "VIP_PRO", "BUSINESS" -> StaffTier.USER
                        else -> realTier
                    }
                    val nowMs = System.currentTimeMillis()

                    disabledTargets.forEach { target ->
                        val activeParticipantsInSession = (target.pttEnabledUserIds + target.pttListenOnlyUserIds).distinct()
                        val isTwoUserPttSession = !target.isGroup || activeParticipantsInSession.size <= 2
                        val noticeText = when {
                            isSignalDropTimeout && isTwoUserPttSession ->
                                "📡 ${senderName.take(40)}'s audio dropped for 45s — Push-to-Talk session ended."
                            isSignalDropTimeout ->
                                "📡 ${senderName.take(40)}'s audio dropped for 45s and left Push-to-Talk."
                            else ->
                                "📡 ${senderName.take(40)} disconnected from Push-to-Talk"
                        }
                        val effectiveGroupAdmin = target.groupAdminId.ifBlank {
                            target.userAId.ifBlank { target.participantIds.firstOrNull().orEmpty() }
                        }
                        val isMuted = target.isGroup && effectiveGroupAdmin != uid && target.mutedUserIds.contains(uid)
                        val isBounced = target.isGroup && target.bouncedUntilMillis > nowMs
                        val isBanned = target.isGroup && target.bannedUserIds.contains(uid)
                        val canNotify = !target.voxOfficial &&
                            !messagingDisabled &&
                            !isMuted &&
                            !isBounced &&
                            !isBanned

                        if (canNotify) {
                            runCatching {
                                val threadRef = db.collection("directThreads").document(target.id)
                                val msgRef = threadRef.collection("messages").document()
                                val msgPayload = mutableMapOf<String, Any>(
                                    "threadId" to target.id,
                                    "participantIds" to target.participantIds,
                                    "senderId" to uid,
                                    "senderName" to senderName.take(40),
                                    "senderTier" to senderTier.name,
                                    "text" to noticeText.take(500),
                                    "messageType" to com.example.data.DirectMessage.TYPE_SUPPORT_HANDOFF,
                                    "createdAt" to FieldValue.serverTimestamp()
                                )
                                if (target.companyOwnerId.isNotBlank()) {
                                    msgPayload["companyOwnerId"] = target.companyOwnerId
                                }
                                val unreadRecipients = target.participantIds.filter { it != uid }
                                val batch = db.batch()
                                batch.set(msgRef, msgPayload)
                                batch.update(
                                    threadRef,
                                    mapOf(
                                        "lastMessageText" to noticeText.take(300),
                                        "lastMessageSenderId" to uid,
                                        "unreadByUserIds" to unreadRecipients,
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                )
                                batch.commit().await()
                            }.onFailure { err ->
                                Log.w(TAG, "Failed notifying DM thread ${target.id} of PTT disconnect", err)
                            }
                        }
                    }
                }
            } catch (err: Exception) {
                Log.w(TAG, "Failed disconnecting DM PTT connections", err)
            } finally {
                if (trackedDisableIds.isNotEmpty()) {
                    delay(1_500L)
                    _pendingDisablePttThreadIds.value = _pendingDisablePttThreadIds.value - trackedDisableIds
                }
            }
        }
    }

    fun setThreadGroupAdminState(
        threadId: String,
        isGroupAdmin: Boolean,
        blockedByAdmin: Boolean,
        context: Context
    ) {
        if (threadId.isBlank()) return
        if (isGroupAdmin) {
            groupAdminThreadId = threadId
        } else if (groupAdminThreadId == threadId) {
            groupAdminThreadId = null
        }

        if (blockedByAdmin && !isGroupAdmin) {
            _blockedByGroupAdminThreadId.value = threadId
            if (_activeThreadId.value == threadId) {
                _isBlockedByGroupAdminTalking.value = true
                if (_isTransmitting.value) {
                    setTransmitting(context.applicationContext, false, threadId = threadId)
                }
            }
        } else if (_blockedByGroupAdminThreadId.value == threadId) {
            _blockedByGroupAdminThreadId.value = null
            _isBlockedByGroupAdminTalking.value = false
        }
    }

    private fun updateGroupAdminTalkingInFirestore(appContext: Context, threadId: String, talking: Boolean) {
        if (threadId.isBlank() || groupAdminThreadId != threadId) return
        scope.launch(Dispatchers.IO) {
            runCatching {
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                db.collection("directThreads").document(threadId)
                    .update(
                        mapOf(
                            "groupAdminTalking" to talking,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .await()
            }.onFailure { err ->
                Log.w(TAG, "Failed to update groupAdminTalking=$talking for $threadId", err)
            }
        }
    }

    @Volatile
    private var remoteAudioVolumeGain: Double = 1.0

    fun setLoudspeakerEnabled(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        val route = if (enabled) AudioOutputRoute.SPEAKER else AudioOutputRoute.EARPIECE
        AudioOutputRouteManager.setRoute(appContext, route)
        triggerPttHaptic(appContext)
    }

    fun setAudioOutputRoute(context: Context, route: AudioOutputRoute): Boolean {
        val appContext = context.applicationContext
        if (route != AudioOutputRoute.BLUETOOTH) {
            _isLoudspeakerEnabled.value = (route == AudioOutputRoute.SPEAKER)
            DirectMessageNotificationPrefs.setPttLoudspeakerEnabled(
                appContext,
                route == AudioOutputRoute.SPEAKER
            )
        } else {
            _isLoudspeakerEnabled.value = false
        }
        var handled = false
        val ownerMonitor = ownerMonitorManager
        if (ownerMonitor != null) {
            ownerMonitor.setAudioOutputRoute(route)
            handled = true
        }
        val manager = liveKitManager
        if (manager != null) {
            manager.setAudioOutputRoute(route)
            if (_isConnected.value || _isConnecting.value) {
                handled = true
            }
        }
        secondaryConnections.values.forEach { sec ->
            sec.manager.setAudioOutputRoute(route)
            if (sec.isConnected || sec.isConnecting) {
                handled = true
            }
        }
        return handled
    }

    fun toggleLoudspeaker(context: Context) {
        setLoudspeakerEnabled(context, !_isLoudspeakerEnabled.value)
    }

    fun setRemoteAudioVolumeGain(gain: Double) {
        remoteAudioVolumeGain = gain.coerceIn(0.0, 1.0)
        liveKitManager?.setRemoteAudioVolumeGain(remoteAudioVolumeGain)
        secondaryConnections.values.forEach { it.manager.setRemoteAudioVolumeGain(remoteAudioVolumeGain) }
    }

    fun ensureActiveAudioOutputRoute() {
        liveKitManager?.reapplyCurrentAudioOutputRoute()
        secondaryConnections.values.forEach { it.manager.reapplyCurrentAudioOutputRoute() }
    }

    fun reapplyAudioRouteIfConnected() {
        liveKitManager?.reapplyCurrentAudioOutputRoute()
        secondaryConnections.values.forEach { it.manager.reapplyCurrentAudioOutputRoute() }
    }

    fun setPttSilentMode(context: Context, silent: Boolean) {
        val appContext = context.applicationContext
        _isPttSilentMode.value = silent
        DirectMessageNotificationPrefs.setPttSilentModeEnabled(appContext, silent)
        val activeTid = _activeThreadId.value?.takeIf { it.isNotBlank() }
        if (silent) {
            if (!activeTid.isNullOrBlank()) {
                _threadDndActiveForMe.value = true
                threadPttPolicyById[activeTid]?.let { prev ->
                    threadPttPolicyById[activeTid] = prev.copy(myDndActive = true)
                }
                syncSelfThreadListFieldInFirestore(appContext, activeTid, "pttDndUserIds", true)
            }
        } else {
            _isLockScreenDndEnabled.value = false
            DirectMessageNotificationPrefs.setLockScreenDndEnabled(appContext, false)
            if (!_isIncomingPttMutedToVtt.value) {
                _threadDndActiveForMe.value = false
                threadPttPolicyById.entries.forEach { (tid, policy) ->
                    if (policy.myDndActive) {
                        threadPttPolicyById[tid] = policy.copy(myDndActive = false)
                    }
                }
                if (!activeTid.isNullOrBlank()) {
                    clearMyDndAcrossAllThreadsInFirestore(appContext, preferredThreadId = activeTid)
                }
            }
        }
        recomputeRemoteAudioMute()
        if (silent && _isTransmitting.value && !_isVoiceToTextOnlyTransmitting.value) {
            scope.launch { liveKitManager?.setMicEnabled(false) }
            setTransmitting(appContext, false)
        }
        if (silent) {
            warmUpPttSpeechRecognizer(appContext)
        }
        triggerPttHaptic(appContext)
    }

    fun togglePttSilentMode(context: Context) {
        setPttSilentMode(context, !_isPttSilentMode.value)
    }

    /**
     * Toggles global Incoming PTT Mute -> Voice-to-Text mode (from the Chat tab top mute icon).
     * When enabled:
     *  - All incoming live PTT audio is immediately muted on this device (primary & secondary sessions).
     *  - This user's UID is added to `pttDndUserIds` across all of their DM/group DM threads so
     *    remote senders automatically convert & deliver their PTT transmissions as Voice-to-Text.
     * When disabled:
     *  - Live incoming PTT audio is restored and `pttDndUserIds` is cleared across threads
     *    (unless explicit Lock Screen DND or Silent Mode is still active).
     */
    fun setIncomingPttMutedToVtt(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        _isIncomingPttMutedToVtt.value = enabled
        DirectMessageNotificationPrefs.setIncomingPttMutedToVttEnabled(appContext, enabled)
        autoSyncedIncomingMuteThreadIds.clear()
        if (enabled) {
            _threadDndActiveForMe.value = true
            threadPttPolicyById.entries.forEach { (tid, policy) ->
                if (!policy.myDndActive) {
                    threadPttPolicyById[tid] = policy.copy(myDndActive = true)
                }
            }
            syncMyPttDndAcrossAllThreadsInFirestore(appContext)
        } else if (!_isLockScreenDndEnabled.value && !_isPttSilentMode.value) {
            _threadDndActiveForMe.value = false
            threadPttPolicyById.entries.forEach { (tid, policy) ->
                if (policy.myDndActive) {
                    threadPttPolicyById[tid] = policy.copy(myDndActive = false)
                }
            }
            clearMyDndAcrossAllThreadsInFirestore(appContext)
        }
        recomputeRemoteAudioMute()
        triggerPttHaptic(appContext)
    }

    fun toggleIncomingPttMutedToVtt(context: Context) {
        setIncomingPttMutedToVtt(context, !_isIncomingPttMutedToVtt.value)
    }

    fun setBeepSilenced(context: Context, silenced: Boolean) {
        val appContext = context.applicationContext
        _isBeepSilenced.value = silenced
        DirectMessageNotificationPrefs.setPttBeepSilenced(appContext, silenced)
        triggerPttHaptic(appContext)
    }

    fun toggleBeepSilenced(context: Context) {
        setBeepSilenced(context, !_isBeepSilenced.value)
    }

    fun recordIncomingBeep(
        threadId: String,
        senderName: String,
        channelName: String,
        timestampMillis: Long
    ) {
        _lastIncomingBeep.value = IncomingPttBeep(
            threadId = threadId,
            senderName = senderName,
            channelName = channelName,
            timestampMillis = timestampMillis
        )
    }

    private fun resolveTargetBeepThreadId(appContext: Context, threadId: String?): String {
        val prefs = appContext.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
        return threadId?.takeIf { it.isNotBlank() }
            ?: _activeThreadId.value?.takeIf { it.isNotBlank() }
            ?: prefs.getString(KEY_LAST_THREAD_ID, "").orEmpty()
    }

    private fun resolveRateLimitUserId(appContext: Context): String {
        val prefs = appContext.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
        return runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
            ?: cachedMyUserId.takeIf { it.isNotBlank() }
            ?: prefs.getString(KEY_LAST_USER_ID, "").orEmpty().ifBlank { "local" }
    }

    fun getRemainingPttBeeps(context: Context, threadId: String? = _activeThreadId.value): Int {
        val appContext = context.applicationContext
        val targetThreadId = resolveTargetBeepThreadId(appContext, threadId)
        if (targetThreadId.isBlank()) return DirectMessageNotificationPrefs.PTT_BEEP_MAX_PER_WINDOW
        val uid = resolveRateLimitUserId(appContext)
        return DirectMessageNotificationPrefs.remainingPttBeepsInWindow(appContext, uid, targetThreadId)
    }

    fun getPttBeepCooldownSeconds(context: Context, threadId: String? = _activeThreadId.value): Int {
        val appContext = context.applicationContext
        val targetThreadId = resolveTargetBeepThreadId(appContext, threadId)
        if (targetThreadId.isBlank()) return 0
        val uid = resolveRateLimitUserId(appContext)
        return DirectMessageNotificationPrefs.pttBeepCooldownRemainingSeconds(appContext, uid, targetThreadId)
    }

    /**
     * Sends a real-time PTT "Beep" & vibration alert to the active PTT group or user via Firestore so
     * recipients hear the walkie-talkie beep and feel their phone vibrate immediately.
     * Rate-limited to 5 beeps per 3-minute rolling window per user/channel.
     */
    fun sendPttBeep(
        context: Context,
        threadId: String? = _activeThreadId.value,
        onResult: ((Result<String>) -> Unit)? = null
    ) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
        val targetThreadId = resolveTargetBeepThreadId(appContext, threadId)
        val targetPeerName = _activePeerName.value.ifBlank {
            prefs.getString(KEY_LAST_PEER_NAME, "").orEmpty().ifBlank { "PTT channel" }
        }
        if (targetThreadId.isBlank()) {
            onResult?.invoke(Result.failure(IllegalStateException("No active PTT channel to beep.")))
            return
        }

        val rateLimitUid = resolveRateLimitUserId(appContext)
        val cooldownSec = DirectMessageNotificationPrefs.pttBeepCooldownRemainingSeconds(
            context = appContext,
            uid = rateLimitUid,
            threadId = targetThreadId
        )
        if (cooldownSec > 0) {
            val mins = cooldownSec / 60
            val secs = cooldownSec % 60
            val waitText = if (mins > 0) "${mins}m ${secs}s" else "${secs}s"
            triggerPttHaptic(appContext)
            _beepLimitVersion.value = System.currentTimeMillis()
            onResult?.invoke(
                Result.failure(
                    IllegalStateException("Beep limit reached (5 every 3 min). Try again in $waitText.")
                )
            )
            return
        }

        val remainingAfter = DirectMessageNotificationPrefs.recordSentPttBeep(
            context = appContext,
            uid = rateLimitUid,
            threadId = targetThreadId
        )
        _beepLimitVersion.value = System.currentTimeMillis()

        triggerPttHaptic(appContext)
        if (!DirectMessageNotificationPrefs.isPttBeepSilenced(appContext)) {
            PttChirpSoundEngine.playPttAttentionBeep()
        }

        scope.launch(Dispatchers.IO) {
            val outcome = runCatching {
                val uid = Firebase.auth.currentUser?.uid
                    ?: cachedMyUserId.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("Please sign in to VOX first.")
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val senderName = cachedMyDisplayName.takeIf { it.isNotBlank() && it != "Member" }
                    ?: runCatching {
                        val snap = db.collection("users").document(uid).get().await()
                        snap.getString("customDisplayName")?.trim()?.takeIf { it.isNotBlank() }
                            ?: snap.getString("displayName")?.trim()
                    }.getOrNull()?.takeIf { it.isNotBlank() }
                    ?: Firebase.auth.currentUser?.displayName?.trim()?.takeIf { it.isNotBlank() }
                    ?: "Member"
                val nowMs = System.currentTimeMillis()
                db.collection("directThreads").document(targetThreadId)
                    .update(
                        mapOf(
                            "lastBeepAtMillis" to nowMs,
                            "lastBeepSenderId" to uid,
                            "lastBeepSenderName" to senderName.take(40),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .await()
                "Beep & vibrate sent to $targetPeerName! ($remainingAfter/5 left)"
            }
            launch(Dispatchers.Main.immediate) {
                onResult?.invoke(outcome)
            }
        }
    }

    /**
     * Ends ALL live Push-to-Talk connections while a Private Voice/Video Call is active,
     * saving whichever PTT channel was connected so it automatically reconnects when the call ends.
     */
    fun pauseAllPttForVoiceCall(context: Context) {
        val appContext = context.applicationContext
        val currentTid = _activeThreadId.value
        val wasLive = !currentTid.isNullOrBlank() && (_isConnected.value || _isConnecting.value)
        if ((wasLive || secondaryConnections.isNotEmpty()) && pausedPttSnapshots.isEmpty()) {
            val uid = cachedMyUserId.ifBlank { Firebase.auth.currentUser?.uid.orEmpty() }
            if (uid.isNotBlank()) {
                val snaps = mutableListOf<SavedPttSessionSnapshot>()
                if (wasLive && !currentTid.isNullOrBlank()) {
                    snaps += SavedPttSessionSnapshot(
                        threadId = currentTid,
                        peerName = _activePeerName.value.ifBlank { getSavedLastPeerName(appContext) }.ifBlank { "Private Chat" },
                        myUserId = uid,
                        myDisplayName = cachedMyDisplayName.ifBlank { "Member" },
                        listenOnly = _isListenOnlyMode.value
                    )
                }
                secondaryConnections.values.forEach { sec ->
                    if (sec.threadId != currentTid && (sec.isConnected || sec.isConnecting)) {
                        snaps += SavedPttSessionSnapshot(
                            threadId = sec.threadId,
                            peerName = sec.peerName.ifBlank { "Private Chat" },
                            myUserId = uid,
                            myDisplayName = cachedMyDisplayName.ifBlank { "Member" },
                            listenOnly = sec.listenOnly
                        )
                    }
                }
                pausedPttSnapshots = snaps
            }
        }
        _isAllPttPausedForVoiceCall.value = true
        clearVolumeDownVttTarget()
        clearVolumeDownVoiceNoteTarget()
        cancelVolumeDownVoiceNote()
        disconnectAllSecondaryConnectionsInternal()
        if (!currentTid.isNullOrBlank() || _isConnected.value || _isConnecting.value) {
            disconnectInternal(appContext, stopService = false)
        } else {
            refreshActivePttSessionsState()
        }
    }

    /**
     * Re-enables PTT after a Private Voice/Video Call finishes and automatically restores
     * all live PTT connections that were connected before the call.
     */
    fun resumePausedPttAfterVoiceCall(context: Context): Boolean {
        val appContext = context.applicationContext
        _isAllPttPausedForVoiceCall.value = false
        _suppressedForCallThreadId.value = null
        val snapshots = pausedPttSnapshots
        pausedPttSnapshots = emptyList()
        val eligible = snapshots.filter { snap ->
            isUserOptedInPttForThread(snap.threadId) &&
                snap.threadId !in _pendingDisablePttThreadIds.value
        }
        if (eligible.isEmpty()) return false
        val primarySnap = eligible.first()
        if (primarySnap.listenOnly) {
            ensureConnectedListenOnly(
                context = appContext,
                threadId = primarySnap.threadId,
                peerName = primarySnap.peerName,
                myUserId = primarySnap.myUserId,
                myDisplayName = primarySnap.myDisplayName
            )
        } else {
            ensureConnected(
                context = appContext,
                threadId = primarySnap.threadId,
                peerName = primarySnap.peerName,
                myUserId = primarySnap.myUserId,
                myDisplayName = primarySnap.myDisplayName
            )
        }
        if (hasStaffUnlimitedPtt() && eligible.size > 1) {
            val desired = eligible.map {
                DesiredPttSession(
                    threadId = it.threadId,
                    peerName = it.peerName,
                    listenOnly = it.listenOnly
                )
            }
            syncStaffMultiPttSessions(
                context = appContext,
                desiredSessions = desired,
                myUserId = primarySnap.myUserId,
                myDisplayName = primarySnap.myDisplayName
            )
        }
        return true
    }

    /**
     * Suppresses ALL live PTT sessions while a Private Voice/Video Call is active
     * so LiveKit never conflicts and all PTT connections stay off until the call finishes.
     */
    fun suppressForPrivateCall(context: Context, threadId: String) {
        if (threadId.isBlank()) return
        _suppressedForCallThreadId.value = threadId
        pauseAllPttForVoiceCall(context)
    }

    fun clearPrivateCallSuppression(threadId: String, context: Context? = null) {
        if (_suppressedForCallThreadId.value == threadId || _isAllPttPausedForVoiceCall.value) {
            _suppressedForCallThreadId.value = null
            if (context != null) {
                resumePausedPttAfterVoiceCall(context)
            } else {
                _isAllPttPausedForVoiceCall.value = false
            }
        }
    }

    private fun saveLastSession(
        context: Context,
        threadId: String,
        peerName: String,
        myUserId: String,
        myDisplayName: String
    ) {
        if (threadId.isBlank() || myUserId.isBlank()) return
        runCatching {
            context.applicationContext
                .getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LAST_THREAD_ID, threadId)
                .putString(KEY_LAST_PEER_NAME, peerName)
                .putString(KEY_LAST_USER_ID, myUserId)
                .putString(KEY_LAST_DISPLAY_NAME, myDisplayName)
                .apply()
        }
    }

    fun getSavedLastPeerName(context: Context): String = runCatching {
        context.applicationContext
            .getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LAST_PEER_NAME, "")
            .orEmpty()
    }.getOrDefault("")

    fun getSavedLastThreadId(context: Context): String = runCatching {
        context.applicationContext
            .getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LAST_THREAD_ID, "")
            .orEmpty()
    }.getOrDefault("")

    /**
     * Called by the Home Screen PTT Widget on tap:
     * - If currently transmitting -> stops transmitting and dims widget.
     * - If idle -> starts transmitting (reconnecting the saved PTT channel in background if needed) and lights up widget.
     * Returns true if handled in background, or false if the user needs to open VOX first.
     */
    fun toggleFromWidget(context: Context): Boolean {
        val appContext = context.applicationContext
        val hasMic = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic) return false

        if (_isTransmitting.value) {
            triggerPttHaptic(appContext)
            setTransmitting(appContext, false)
            return true
        }

        val activeTid = _activeThreadId.value
        val activePeer = _activePeerName.value
        if (!activeTid.isNullOrBlank()) {
            triggerPttHaptic(appContext)
            setTransmitting(appContext, true, threadId = activeTid, peerName = activePeer)
            return true
        }

        val prefs = appContext.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
        val savedTid = prefs.getString(KEY_LAST_THREAD_ID, "").orEmpty()
        val savedPeer = prefs.getString(KEY_LAST_PEER_NAME, "").orEmpty().ifBlank { "Private Chat" }
        val savedUid = prefs.getString(KEY_LAST_USER_ID, "").orEmpty()
        val savedName = prefs.getString(KEY_LAST_DISPLAY_NAME, "").orEmpty().ifBlank { "Member" }
        if (savedTid.isBlank() || savedUid.isBlank()) return false

        cachedMyUserId = savedUid
        cachedMyDisplayName = savedName
        triggerPttHaptic(appContext)
        setTransmitting(
            context = appContext,
            transmitting = true,
            threadId = savedTid,
            peerName = savedPeer,
            myUserId = savedUid,
            myDisplayName = savedName
        )
        return true
    }

    /**
     * Optional foreground hardware-key PTT target (e.g., an active Voice Room in Hold-to-Talk
     * mode, or a Private Call with mutual PTT enabled).
     */
    data class ForegroundPttTarget(
        val id: String,
        val canTransmit: () -> Boolean,
        val onSetTransmitting: (Boolean) -> Unit,
        val dmThreadId: String? = null,
        val voiceNoteLabel: String = "",
        val onSendVoiceNote: ((RecordedVoiceNote) -> Unit)? = null
    )

    const val CUSTOM_VTT_KEY_PREFIX = "custom_vtt_"

    @Volatile
    private var customVttTargetKey: String? = null
    @Volatile
    private var customVttDeliveryCallback: ((String) -> Unit)? = null

    private val foregroundPttTargetsLock = Any()
    private val foregroundPttTargetStack = ArrayList<ForegroundPttTarget>()

    @Volatile
    private var activeHardwareTargetId: String? = null

    private var cachedMyUserId: String = ""
    private var cachedMyDisplayName: String = "Member"

    fun registerForegroundPttTarget(target: ForegroundPttTarget) {
        synchronized(foregroundPttTargetsLock) {
            foregroundPttTargetStack.removeAll { it.id == target.id }
            foregroundPttTargetStack.add(target)
        }
    }

    fun clearForegroundPttTarget(targetId: String) {
        synchronized(foregroundPttTargetsLock) {
            foregroundPttTargetStack.removeAll { it.id == targetId }
        }
        if (activeHardwareTargetId == targetId) {
            activeHardwareTargetId = null
        }
        if (customVttTargetKey == targetId) {
            customVttTargetKey = null
            customVttDeliveryCallback = null
        }
    }

    private fun findActiveForegroundPttTarget(): ForegroundPttTarget? {
        val snapshot = synchronized(foregroundPttTargetsLock) { foregroundPttTargetStack.toList() }
        for (i in snapshot.indices.reversed()) {
            val candidate = snapshot[i]
            if (runCatching { candidate.canTransmit() }.getOrDefault(false)) {
                return candidate
            }
        }
        return null
    }

    private fun findActiveForegroundVoiceNoteTarget(): ForegroundPttTarget? {
        val snapshot = synchronized(foregroundPttTargetsLock) { foregroundPttTargetStack.toList() }
        for (i in snapshot.indices.reversed()) {
            val candidate = snapshot[i]
            if (!candidate.dmThreadId.isNullOrBlank() || candidate.onSendVoiceNote != null) {
                return candidate
            }
        }
        return null
    }

    private fun findForegroundPttTargetById(targetId: String): ForegroundPttTarget? {
        synchronized(foregroundPttTargetsLock) {
            return foregroundPttTargetStack.lastOrNull { it.id == targetId }
        }
    }

    /**
     * Starts inline SpeechRecognizer Voice-to-Text capture for a non-DM foreground window
     * (such as a Chat Room composer or a Post/Reel Comments sheet) and delivers the
     * transcribed text via [onTextCaptured] on the main thread.
     */
    fun startCustomForegroundVtt(
        context: Context,
        targetKey: String,
        onTextCaptured: (String) -> Unit
    ): Boolean {
        if (targetKey.isBlank()) return false
        val appContext = context.applicationContext
        val hasMic = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic) return false
        customVttTargetKey = targetKey
        customVttDeliveryCallback = onTextCaptured
        val shouldHaptic = !_isTransmitting.value
        _vttTargetThreadId.value = targetKey
        _isVttFinalizing.value = false
        _isVoiceToTextOnlyTransmitting.value = true
        _isTransmitting.value = true
        _transmittingElapsedSec.value = 0
        startPttSpeechCapture(context, targetKey, isVttOnly = true)
        if (shouldHaptic) {
            triggerPttHaptic(appContext)
        }
        transmitLimitJob?.cancel()
        transmitLimitJob = scope.launch {
            for (elapsed in 1..30) {
                delay(1_000L)
                if (!isActive || !_isTransmitting.value) return@launch
                _transmittingElapsedSec.value = elapsed
            }
            if (isActive && _isTransmitting.value && _vttTargetThreadId.value == targetKey) {
                _isTransmitting.value = false
                _isVoiceToTextOnlyTransmitting.value = false
                _transmittingElapsedSec.value = 0
                stopPttSpeechCaptureAndSend(appContext, keepListeningIfNotReady = false)
            }
        }
        return true
    }

    /**
     * Stops an active custom foreground Voice-to-Text capture and delivers the transcript.
     */
    fun stopCustomForegroundVtt(
        context: Context,
        targetKey: String,
        keepListeningIfNotReady: Boolean = false
    ) {
        if (_vttTargetThreadId.value != targetKey && customVttTargetKey != targetKey) return
        val appContext = context.applicationContext
        val wasVttOnly = _isVoiceToTextOnlyTransmitting.value
        transmitLimitJob?.cancel()
        transmitLimitJob = null
        _isTransmitting.value = false
        _isVoiceToTextOnlyTransmitting.value = false
        _transmittingElapsedSec.value = 0
        if (wasVttOnly || pttSpeechCapturing) {
            stopPttSpeechCaptureAndSend(
                appContext = appContext,
                keepListeningIfNotReady = keepListeningIfNotReady
            )
        }
    }

    /**
     * Handles the hardware Volume Down key as a Push-to-Talk / Voice-to-Text trigger.
     *
     * Priority:
     * 1. Live Voice Call active -> do not intercept (let system adjust call volume).
     * 2. Live PTT session active -> transmit live PTT audio.
     * 3. Pinned Volume-Down VTT DM selected -> send Voice-to-Text to that pinned DM from anywhere.
     * 4. Active foreground window target (open DM, Chat Room, or Post/Reel Comments) -> VTT to that window.
     * 5. Background / Lock-screen standby fallback -> last active thread.
     */
    fun handleHardwarePttKey(context: Context, pressed: Boolean): Boolean {
        val appContext = context.applicationContext
        if (pressed && !DirectMessageNotificationPrefs.isVolumeDownPttEnabled(appContext)) {
            return false
        }
        if (pressed && (PrivateVoiceCallSessionManager.hasAnyActiveSession() || _isAllPttPausedForVoiceCall.value)) {
            return false
        }

        if (pressed) {
            // If currently recording a Volume Down voice note (hands-free tap mode), pressing Vol- again stops & sends immediately.
            if (_isRecordingVolVoiceNote.value) {
                hardwarePttStoppedOnDown = true
                activeHardwareTargetId = null
                stopAndSendVolumeDownVoiceNote(context)
                return true
            }

            // When Voice Notes mode is explicitly selected, route ALL Volume Down presses to voice notes
            // (targeting pinned voice-note DM, currently open DM/Room, or last active DM).
            val globalVolVoiceNoteOn = DirectMessageNotificationPrefs.isVolumeDownVoiceNoteEnabled(appContext)
            if (globalVolVoiceNoteOn) {
                val pinnedVnTid = _volumeDownVoiceNoteTargetThreadId.value?.takeIf { it.isNotBlank() }
                if (pinnedVnTid != null) {
                    val pinnedPeer = _volumeDownVoiceNoteTargetPeerName.value.ifBlank {
                        threadPeerNameById[pinnedVnTid].orEmpty().ifBlank { "Private Chat" }
                    }
                    hardwarePttStoppedOnDown = false
                    hardwarePttPressedAtMs = SystemClock.elapsedRealtime()
                    activeHardwareTargetId = "vol_voice_note"
                    return startVolumeDownVoiceNoteRecording(
                        context = context,
                        dmThreadId = pinnedVnTid,
                        targetLabel = pinnedPeer
                    )
                }
                val fgTarget = if (_isAppInBackground.value) null else findActiveForegroundVoiceNoteTarget()
                when {
                    fgTarget != null && !fgTarget.dmThreadId.isNullOrBlank() -> {
                        hardwarePttStoppedOnDown = false
                        hardwarePttPressedAtMs = SystemClock.elapsedRealtime()
                        activeHardwareTargetId = "vol_voice_note"
                        return startVolumeDownVoiceNoteRecording(
                            context = context,
                            dmThreadId = fgTarget.dmThreadId,
                            targetLabel = fgTarget.voiceNoteLabel.ifBlank {
                                threadPeerNameById[fgTarget.dmThreadId].orEmpty().ifBlank { "Private Chat" }
                            }
                        )
                    }
                    fgTarget != null && fgTarget.onSendVoiceNote != null -> {
                        hardwarePttStoppedOnDown = false
                        hardwarePttPressedAtMs = SystemClock.elapsedRealtime()
                        activeHardwareTargetId = "vol_voice_note"
                        return startVolumeDownVoiceNoteRecording(
                            context = context,
                            dmThreadId = null,
                            targetLabel = fgTarget.voiceNoteLabel.ifBlank { "Room Chat" },
                            customTargetId = fgTarget.id,
                            onCustomRecorded = fgTarget.onSendVoiceNote
                        )
                    }
                    else -> {
                        val fallbackTid = _activeThreadId.value?.takeIf { it.isNotBlank() }
                            ?: getSavedLastThreadId(appContext).takeIf { it.isNotBlank() }
                        if (!fallbackTid.isNullOrBlank()) {
                            val fallbackPeer = _activePeerName.value.ifBlank {
                                threadPeerNameById[fallbackTid].orEmpty().ifBlank {
                                    getSavedLastPeerName(appContext).ifBlank { "Private Chat" }
                                }
                            }
                            hardwarePttStoppedOnDown = false
                            hardwarePttPressedAtMs = SystemClock.elapsedRealtime()
                            activeHardwareTargetId = "vol_voice_note"
                            return startVolumeDownVoiceNoteRecording(
                                context = context,
                                dmThreadId = fallbackTid,
                                targetLabel = fallbackPeer
                            )
                        }
                    }
                }
            }

            val activeLivePtt = resolveActiveLivePttSession()
            if (activeLivePtt != null) {
                // Always-PTT solo guard: when the local user is the only one on an Always-PTT
                // session, release Volume Down so it controls normal volume and does NOT transmit audio.
                if (_isSoloInActivePttSession.value && isThreadAlwaysPtt(activeLivePtt.first)) {
                    return false
                }
                val hasMic = ContextCompat.checkSelfPermission(
                    appContext,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (!hasMic) return false
                // If already listening in hands-free VTT-only mode, pressing Volume Down again finishes & sends immediately
                if (_isTransmitting.value && _isVoiceToTextOnlyTransmitting.value) {
                    hardwarePttStoppedOnDown = true
                    activeHardwareTargetId = null
                    setTransmitting(
                        context = context,
                        transmitting = false,
                        threadId = _vttTargetThreadId.value ?: activeLivePtt.first,
                        peerName = activeLivePtt.second,
                        forceVoiceToTextOnly = true,
                        keepListeningIfNotReady = false
                    )
                    return true
                }
                val (liveThreadId, livePeerName) = activeLivePtt
                if (_activeThreadId.value != liveThreadId) {
                    _activeThreadId.value = liveThreadId
                    _activePeerName.value = livePeerName
                }
                val livePolicy = threadPttPolicyById[liveThreadId]
                _activeThreadHasLiveListener.value = livePolicy?.hasAnyLiveListener ?: true
                val liveSelfVtt = livePolicy?.senderSelfVttOn ?: false
                _activeThreadSenderSelfVttOn.value = liveSelfVtt
                if (!liveSelfVtt && _isPttVoiceToTextEnabled.value) {
                    _isPttVoiceToTextEnabled.value = false
                }
                hardwarePttStoppedOnDown = false
                hardwarePttPressedAtMs = SystemClock.elapsedRealtime()
                activeHardwareTargetId = "live_dm_ptt"
                setTransmitting(
                    context = context,
                    transmitting = true,
                    threadId = liveThreadId,
                    peerName = livePeerName,
                    forceVoiceToTextOnly = false
                )
                return true
            }

            // Priority 2: Pinned DM for Volume Down Voice Notes (disabled during any live PTT, voice call, or video session)
            val pinnedVoiceNoteTid = if (!isAnyPttVoiceOrVideoSessionLive()) {
                _volumeDownVoiceNoteTargetThreadId.value?.takeIf { it.isNotBlank() }
            } else {
                null
            }
            if (pinnedVoiceNoteTid != null) {
                val pinnedPeer = _volumeDownVoiceNoteTargetPeerName.value.ifBlank {
                    threadPeerNameById[pinnedVoiceNoteTid].orEmpty().ifBlank { "Private Chat" }
                }
                hardwarePttStoppedOnDown = false
                hardwarePttPressedAtMs = SystemClock.elapsedRealtime()
                activeHardwareTargetId = "vol_voice_note"
                return startVolumeDownVoiceNoteRecording(
                    context = context,
                    dmThreadId = pinnedVoiceNoteTid,
                    targetLabel = pinnedPeer
                )
            }

            // Priority 3: Pinned DM for Volume Down Voice-to-Text
            val pinnedVttTid = if (!_isConnected.value && !_isConnecting.value) {
                _volumeDownVttTargetThreadId.value?.takeIf { it.isNotBlank() }
            } else {
                null
            }
            if (pinnedVttTid != null) {
                val hasMic = ContextCompat.checkSelfPermission(
                    appContext,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (!hasMic) return false
                val pinnedPeer = _volumeDownVttTargetPeerName.value.ifBlank {
                    threadPeerNameById[pinnedVttTid].orEmpty().ifBlank { "Private Chat" }
                }
                // If already listening in hands-free VTT-only mode, pressing Volume Down again finishes & sends immediately
                if (_isTransmitting.value && _isVoiceToTextOnlyTransmitting.value) {
                    hardwarePttStoppedOnDown = true
                    activeHardwareTargetId = null
                    setTransmitting(
                        context = context,
                        transmitting = false,
                        threadId = _vttTargetThreadId.value ?: pinnedVttTid,
                        peerName = pinnedPeer,
                        forceVoiceToTextOnly = true,
                        keepListeningIfNotReady = false
                    )
                    return true
                }
                hardwarePttStoppedOnDown = false
                hardwarePttPressedAtMs = SystemClock.elapsedRealtime()
                activeHardwareTargetId = "pinned_dm_vtt"
                setTransmitting(
                    context = context,
                    transmitting = true,
                    threadId = pinnedVttTid,
                    peerName = pinnedPeer,
                    forceVoiceToTextOnly = true
                )
                return true
            }

            val target = if (_isAppInBackground.value) null else findActiveForegroundPttTarget()
            if (target != null) {
                hardwarePttStoppedOnDown = false
                activeHardwareTargetId = target.id
                target.onSetTransmitting(true)
                return true
            }
            val allowSavedThreadFallback = _isAppInBackground.value ||
                _isLockScreenOpen.value ||
                _isConnected.value ||
                _isConnecting.value
            val resolvedThreadId = if (allowSavedThreadFallback) {
                _activeThreadId.value?.takeIf { it.isNotBlank() }
                    ?: getSavedLastThreadId(appContext).takeIf { it.isNotBlank() }
            } else {
                null
            }
            if (!resolvedThreadId.isNullOrBlank()) {
                val hasMic = ContextCompat.checkSelfPermission(
                    appContext,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (!hasMic) return false
                val resolvedPeer = _activePeerName.value.ifBlank {
                    getSavedLastPeerName(appContext).ifBlank { "Private Chat" }
                }
                // If already listening in hands-free VTT-only mode, pressing Volume Down again finishes & sends immediately
                if (_isTransmitting.value && _isVoiceToTextOnlyTransmitting.value) {
                    hardwarePttStoppedOnDown = true
                    activeHardwareTargetId = null
                    setTransmitting(
                        context = context,
                        transmitting = false,
                        threadId = _vttTargetThreadId.value ?: resolvedThreadId,
                        peerName = resolvedPeer,
                        forceVoiceToTextOnly = true,
                        keepListeningIfNotReady = false
                    )
                    return true
                }
                hardwarePttStoppedOnDown = false
                hardwarePttPressedAtMs = SystemClock.elapsedRealtime()
                activeHardwareTargetId = "live_dm_ptt"
                setTransmitting(
                    context = context,
                    transmitting = true,
                    threadId = resolvedThreadId,
                    peerName = resolvedPeer
                )
                return true
            }
            return false
        } else {
            if (hardwarePttStoppedOnDown) {
                hardwarePttStoppedOnDown = false
                return true
            }
            val activeId = activeHardwareTargetId ?: return false
            activeHardwareTargetId = null
            val matchedTarget = if (_isAppInBackground.value) null else findForegroundPttTargetById(activeId)
            if (activeId == "vol_voice_note") {
                if (_isRecordingVolVoiceNote.value) {
                    val heldMs = SystemClock.elapsedRealtime() - hardwarePttPressedAtMs
                    // Hold >= 400ms & release sends immediately; quick tap (< 400ms) keeps recording hands-free until next Vol- press or Send tap.
                    if (heldMs >= 400L) {
                        stopAndSendVolumeDownVoiceNote(context)
                    }
                }
            } else if (activeId == "pinned_dm_vtt") {
                if (_isVoiceToTextOnlyTransmitting.value) {
                    val heldMs = SystemClock.elapsedRealtime() - hardwarePttPressedAtMs
                    if (heldMs >= 300L) {
                        setTransmitting(
                            context = context,
                            transmitting = false,
                            threadId = _vttTargetThreadId.value ?: _volumeDownVttTargetThreadId.value,
                            peerName = _volumeDownVttTargetPeerName.value,
                            forceVoiceToTextOnly = true,
                            keepListeningIfNotReady = true
                        )
                    }
                }
            } else if (activeId == "live_dm_ptt") {
                if (_isVoiceToTextOnlyTransmitting.value) {
                    val heldMs = SystemClock.elapsedRealtime() - hardwarePttPressedAtMs
                    // Quick tap (< 300ms) keeps listening hands-free; hold-and-release sends with ready-grace protection
                    if (heldMs >= 300L) {
                        setTransmitting(
                            context = context,
                            transmitting = false,
                            keepListeningIfNotReady = true
                        )
                    }
                } else {
                    setTransmitting(context, false)
                }
            } else if (matchedTarget != null) {
                matchedTarget.onSetTransmitting(false)
            } else if (activeId.startsWith(CUSTOM_VTT_KEY_PREFIX)) {
                stopCustomForegroundVtt(context, activeId, keepListeningIfNotReady = true)
            } else {
                // Safety fallback in case the screen changed while the key was held
                setTransmitting(context, false, keepListeningIfNotReady = _isVoiceToTextOnlyTransmitting.value)
            }
            return true
        }
    }

    fun triggerPttHaptic(context: Context) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastPttHapticAtMs < 80L) return
        lastPttHapticAtMs = now
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(16L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(16L)
                }
            }
        }
    }

    fun onAppForegrounded(context: Context) {
        val appContext = context.applicationContext
        _isAppInBackground.value = false
        val hasLive = _isConnected.value || _isConnecting.value
        val activeTid = _activeThreadId.value?.takeIf { it.isNotBlank() && hasLive }
        val peer = _activePeerName.value.ifBlank { "Private Chat" }
        if (!activeTid.isNullOrBlank()) {
            PrivateCallForegroundService.startPtt(
                context = appContext,
                threadId = activeTid,
                peerName = peer,
                isTransmitting = _isTransmitting.value,
                showFloatingOverlay = shouldShowFloatingOverlayFor(activeTid)
            )
        } else if (PrivateVoiceCallSessionManager.isVoiceCallActive.value) {
            PrivateCallForegroundService.refreshOverlayVisibility(appContext)
        } else if (_isLockScreenPttEnabled.value) {
            ensureLockScreenStandbyIfEnabled(appContext)
        }
        if (!PrivateVoiceCallSessionManager.hasAnyActiveSession() &&
            (DirectMessageNotificationPrefs.isVolumeDownPttEnabled(appContext) ||
                shouldKeepSpeechRecognizerWarm())
        ) {
            warmUpPttSpeechRecognizer(appContext)
        }
    }

    fun onAppBackgrounded(context: Context) = runCatching {
        val appContext = context.applicationContext
        if (_isLockScreenOpen.value) {
            // LockScreenPttActivity is currently covering MainActivity; do not treat the app as
            // backgrounded or attempt a new microphone FGS start from MainActivity.onStop().
            if (PrivateCallForegroundService.isPttMode || PrivateVoiceCallSessionManager.isVoiceCallActive.value) {
                PrivateCallForegroundService.refreshOverlayVisibility(appContext)
            }
            return@runCatching
        }
        _isAppInBackground.value = true
        val hasActiveMediaSession = hasAnyActiveAudioOrVideoSession()
        if (!hasActiveMediaSession) {
            // No active audio or video sessions while backgrounded on the main phone screen:
            // disable background Volume Down capture and release AudioManager back to MODE_NORMAL
            // so hardware Volume Down controls speaker volume and videos/music play on loudspeaker.
            handleHardwarePttKey(appContext, pressed = false)
            if (PrivateCallForegroundService.isRunning) {
                PrivateCallForegroundService.stop(appContext)
            }
            AudioOutputRouteManager.releaseToSystemMediaMode(appContext)
            return@runCatching
        }

        val hasLive = _isConnected.value || _isConnecting.value
        val activeTid = _activeThreadId.value?.takeIf { it.isNotBlank() && hasLive }
        val peer = _activePeerName.value.ifBlank { "Private Chat" }
        if (!activeTid.isNullOrBlank()) {
            if (PrivateCallForegroundService.isRunning) {
                PrivateCallForegroundService.startPtt(
                    context = appContext,
                    threadId = activeTid,
                    peerName = peer,
                    isTransmitting = _isTransmitting.value,
                    showFloatingOverlay = shouldShowFloatingOverlayFor(activeTid)
                )
            }
        } else if (PrivateVoiceCallSessionManager.isVoiceCallActive.value && PrivateCallForegroundService.isRunning) {
            PrivateCallForegroundService.refreshOverlayVisibility(appContext)
        } else if (PrivateCallForegroundService.isRunning) {
            PrivateCallForegroundService.stop(appContext)
        }
    }.onFailure { err ->
        Log.w(TAG, "onAppBackgrounded handled safely", err)
    }.let { Unit }

    /**
     * Arms Lock-Screen PTT standby for [threadId] even when Live Audio PTT is not mutually active
     * (e.g., when only Lock-Screen PTT is ON or the other user does not have PTT enabled).
     * Registers the foreground service screen-lock receiver so LockScreenPttActivity appears when
     * the device locks; if the peer has PTT OFF, pressing PTT on the lock screen automatically
     * sends Voice-to-Text without transmitting audio.
     */
    fun armLockScreenPttStandby(
        context: Context,
        threadId: String,
        peerName: String,
        myUserId: String,
        myDisplayName: String,
        hasOtherLiveListener: Boolean,
        senderSelfVttOn: Boolean
    ) {
        if (threadId.isBlank() || myUserId.isBlank()) return
        if (_isAllPttPausedForVoiceCall.value ||
            _suppressedForCallThreadId.value == threadId ||
            PrivateVoiceCallSessionManager.hasAnyActiveSession()
        ) return
        val appContext = context.applicationContext
        cachedMyUserId = myUserId
        cachedMyDisplayName = myDisplayName.ifBlank { "Member" }
        val cleanPeer = peerName.ifBlank { "Private Chat" }
        threadPeerNameById[threadId] = cleanPeer

        val existingPolicy = threadPttPolicyById[threadId]
        threadPttPolicyById[threadId] = existingPolicy?.copy(
            senderSelfVttOn = senderSelfVttOn,
            hasAnyLiveListener = hasOtherLiveListener
        ) ?: ThreadPttPolicy(
            senderSelfVttOn = senderSelfVttOn,
            hasAnyLiveListener = hasOtherLiveListener,
            anyNeedsVtt = senderSelfVttOn || !hasOtherLiveListener,
            allOthersInDnd = false,
            myDndActive = false,
            myListenOnlyOn = false
        )

        val hasOtherLiveConnection = hasActiveLivePttSession(excludeThreadId = threadId) || (
            (_isConnected.value || _isConnecting.value) &&
                !_activeThreadId.value.isNullOrBlank() &&
                _activeThreadId.value != threadId
            )
        if (!hasOtherLiveConnection) {
            registerProcessLockScreenReceiver(appContext)
            saveLastSession(appContext, threadId, cleanPeer, myUserId, cachedMyDisplayName)
            _activeThreadId.value = threadId
            _activePeerName.value = cleanPeer
            _activeThreadHasLiveListener.value = hasOtherLiveListener
            _activeThreadSenderSelfVttOn.value = senderSelfVttOn
            val hasMic = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            val hasLive = _isConnected.value || _isConnecting.value
            if (hasLive && (hasMic || Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE)) {
                PrivateCallForegroundService.startPtt(
                    context = appContext,
                    threadId = threadId,
                    peerName = cleanPeer,
                    isTransmitting = _isTransmitting.value,
                    showFloatingOverlay = shouldShowFloatingOverlayFor(threadId)
                )
            }
            if (hasMic && (senderSelfVttOn || !hasOtherLiveListener || _isPttVoiceToTextEnabled.value || _isPttSilentMode.value)) {
                warmUpPttSpeechRecognizer(appContext)
            }
        }
    }

    /**
     * Ensures the live walkie-talkie audio channel is connected for [threadId].
     * Starts in silent listening standby (mic muted) until the user holds Push-to-Talk.
     */
    fun ensureConnected(
        context: Context,
        threadId: String,
        peerName: String,
        myUserId: String,
        myDisplayName: String
    ) {
        if (threadId.isBlank() || myUserId.isBlank()) return
        if (!isUserOptedInPttForThread(threadId)) {
            Log.d(TAG, "Blocked unrequested PTT Live connect for $threadId (user has not opted in)")
            return
        }
        if (getActivePttSuspensionUntilMillis(context.applicationContext, myUserId) > 0L) {
            Log.d(TAG, "PTT Live connect blocked: account has an active PTT Live suspension")
            return
        }
        if (!hasStaffUnlimitedPtt() && hasAnotherActivePttSession(threadId)) {
            val activeLabel = activePttConflictPeerName(threadId)
            Log.d(TAG, "Blocked second PTT Live connect ($threadId) for regular user already in $activeLabel")
            _limitReachedEvents.tryEmit(
                "You are already in a PTT session ($activeLabel). Disconnect it first — regular users can only be in 1 PTT session at a time."
            )
            return
        }
        val (pttAllowed, pttLimitReason) = UsageQuotaManager.canUsePttLive()
        if (!pttAllowed) {
            Log.d(TAG, "PTT Live blocked by monthly quota: $pttLimitReason")
            return
        }
        if (_isAllPttPausedForVoiceCall.value ||
            _suppressedForCallThreadId.value == threadId ||
            PrivateVoiceCallSessionManager.hasAnyActiveSession()
        ) {
            Log.d(TAG, "PTT connect blocked while private voice/video session is active")
            return
        }
        val appContext = context.applicationContext
        cachedMyUserId = myUserId
        cachedMyDisplayName = myDisplayName.ifBlank { "Member" }

        val cleanPeer = peerName.ifBlank { "Private Chat" }
        threadPeerNameById[threadId] = cleanPeer

        if ((_activeThreadId.value == threadId || connectingThreadId == threadId) &&
            (_isConnected.value || _isConnecting.value)
        ) {
            _activePeerName.value = cleanPeer
            _isListenOnlyMode.value = false
            saveLastSession(appContext, threadId, cleanPeer, myUserId, cachedMyDisplayName)
            refreshActivePttSessionsState()
            PrivateCallForegroundService.startPtt(
                context = appContext,
                threadId = threadId,
                peerName = cleanPeer,
                isTransmitting = _isTransmitting.value,
                showFloatingOverlay = shouldShowFloatingOverlayFor(threadId)
            )
            VoxPttWidgetProvider.requestUpdate(appContext)
            return
        }

        val hasMicPermission = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMicPermission) {
            Log.d(TAG, "Skipping auto-connect for PTT thread $threadId until RECORD_AUDIO is granted")
            return
        }

        clearVolumeDownVttTarget()
        clearVolumeDownVoiceNoteTarget()
        cancelVolumeDownVoiceNote()
        connectingThreadId = threadId
        if (!hasStaffUnlimitedPtt() || _activeThreadId.value.isNullOrBlank()) {
            _activeThreadId.value = threadId
            _activePeerName.value = cleanPeer
            _isConnecting.value = true
            refreshActivePttSessionsState()
        }
        saveLastSession(appContext, threadId, cleanPeer, myUserId, cachedMyDisplayName)

        scope.launch {
            connectInternal(appContext, threadId, cleanPeer, myUserId, cachedMyDisplayName, listenOnly = false)
        }
    }

    /**
     * Connects to the DM's live PTT channel in Listen-Only mode (no microphone permission or
     * broadcast capability needed), so users who do not have Live PTT enabled — including
     * sub-accounts or users whose PTT broadcast is restricted by an admin — can choose to hear
     * live incoming PTT audio.
     */
    fun ensureConnectedListenOnly(
        context: Context,
        threadId: String,
        peerName: String,
        myUserId: String,
        myDisplayName: String
    ) {
        if (threadId.isBlank() || myUserId.isBlank()) return
        if (!isUserOptedInPttForThread(threadId)) {
            Log.d(TAG, "Blocked unrequested Listen-Only PTT connect for $threadId (user has not opted in)")
            return
        }
        if (!hasStaffUnlimitedPtt() && hasAnotherActivePttSession(threadId)) {
            val activeLabel = activePttConflictPeerName(threadId)
            Log.d(TAG, "Blocked second Listen-Only PTT connect ($threadId) for regular user already in $activeLabel")
            _limitReachedEvents.tryEmit(
                "You are already in a PTT session ($activeLabel). Disconnect it first — regular users can only be in 1 PTT session at a time."
            )
            return
        }
        val (pttAllowed, _) = UsageQuotaManager.canUsePttLive()
        if (!pttAllowed) {
            return
        }
        if (_isAllPttPausedForVoiceCall.value ||
            _suppressedForCallThreadId.value == threadId ||
            PrivateVoiceCallSessionManager.hasAnyActiveSession()
        ) {
            Log.d(TAG, "Listen-only PTT connect blocked while private voice/video session is active")
            return
        }
        val appContext = context.applicationContext
        cachedMyUserId = myUserId
        cachedMyDisplayName = myDisplayName.ifBlank { "Member" }
        val cleanPeer = peerName.ifBlank { "Private Chat" }
        threadPeerNameById[threadId] = cleanPeer

        if ((_activeThreadId.value == threadId || connectingThreadId == threadId) &&
            (_isConnected.value || _isConnecting.value)
        ) {
            _activePeerName.value = cleanPeer
            refreshActivePttSessionsState()
            return
        }

        clearVolumeDownVttTarget()
        clearVolumeDownVoiceNoteTarget()
        cancelVolumeDownVoiceNote()
        connectingThreadId = threadId
        if (!hasStaffUnlimitedPtt() || _activeThreadId.value.isNullOrBlank()) {
            _activeThreadId.value = threadId
            _activePeerName.value = cleanPeer
            _isConnecting.value = true
            refreshActivePttSessionsState()
        }

        scope.launch {
            connectInternal(appContext, threadId, cleanPeer, myUserId, cachedMyDisplayName, listenOnly = true)
        }
    }

    /**
     * Synchronizes multiple concurrent PTT sessions for Admins & Staff (`hasStaffUnlimitedPtt()`).
     * Keeps the primary transmit target connected and connects any additional enabled PTT threads
     * in concurrent LiveKit standby rooms so Admins/Staff can listen to and switch between multiple
     * active PTT sessions simultaneously.
     */
    fun syncStaffMultiPttSessions(
        context: Context,
        desiredSessions: List<DesiredPttSession>,
        myUserId: String,
        myDisplayName: String
    ) {
        val appContext = context.applicationContext
        if (myUserId.isBlank()) return
        if (!hasStaffUnlimitedPtt()) {
            if (secondaryConnections.isNotEmpty()) {
                disconnectAllSecondaryConnectionsInternal()
                refreshActivePttSessionsState()
            }
            return
        }
        if (_isAllPttPausedForVoiceCall.value || PrivateVoiceCallSessionManager.hasAnyActiveSession()) return
        val desiredById = desiredSessions
            .filter { it.threadId.isNotBlank() && isUserOptedInPttForThread(it.threadId) && it.threadId !in _pendingDisablePttThreadIds.value }
            .associateBy { it.threadId }

        // Tear down secondary sessions that are no longer opted in / active
        val staleSecondaryIds = secondaryConnections.keys.filter { it !in desiredById }
        staleSecondaryIds.forEach { tid ->
            disconnectSecondaryConnectionInternal(tid)
        }

        val activeTid = _activeThreadId.value
        val cleanName = myDisplayName.ifBlank { "Member" }
        cachedMyUserId = myUserId
        cachedMyDisplayName = cleanName

        if (desiredById.isEmpty()) {
            refreshActivePttSessionsState()
            return
        }

        // Ensure primary session is connected to a desired thread
        val primaryTarget = (activeTid?.let { desiredById[it] }) ?: desiredSessions.firstOrNull { it.threadId in desiredById }
        if (primaryTarget != null) {
            if (primaryTarget.listenOnly) {
                ensureConnectedListenOnly(appContext, primaryTarget.threadId, primaryTarget.peerName, myUserId, cleanName)
            } else {
                ensureConnected(appContext, primaryTarget.threadId, primaryTarget.peerName, myUserId, cleanName)
            }
        }

        // Connect every other desired thread concurrently as a live secondary PTT session
        desiredById.values.forEach { session ->
            if (session.threadId == primaryTarget?.threadId) return@forEach
            val existing = secondaryConnections[session.threadId]
            if (existing != null) {
                existing.peerName = session.peerName.ifBlank { "Private Chat" }
                existing.listenOnly = session.listenOnly
                threadPeerNameById[session.threadId] = existing.peerName
            } else {
                scope.launch {
                    connectSecondaryInternal(
                        appContext = appContext,
                        threadId = session.threadId,
                        peerName = session.peerName.ifBlank { "Private Chat" },
                        myUserId = myUserId,
                        myDisplayName = cleanName,
                        listenOnly = session.listenOnly
                    )
                }
            }
        }
        refreshActivePttSessionsState()
    }

    /**
     * Switches the primary active PTT session (transmit target) to [threadId] for Admins & Staff
     * who have multiple concurrent PTT sessions active, keeping the previous primary session live
     * in the background listener pool.
     */
    fun focusPttSession(context: Context, threadId: String): String? {
        if (threadId.isBlank()) return null
        val appContext = context.applicationContext
        if (_activeThreadId.value == threadId && (_isConnected.value || _isConnecting.value)) {
            return _activePeerName.value.ifBlank { threadPeerNameById[threadId] ?: "Private Chat" }
        }
        val targetSec = secondaryConnections[threadId] ?: return null
        val targetPeer = targetSec.peerName.ifBlank { threadPeerNameById[threadId] ?: "Private Chat" }
        scope.launch {
            pttConnectMutex.withLock {
                promoteSecondaryToPrimaryLocked(appContext, threadId)
            }
        }
        return targetPeer
    }

    /**
     * Cycles primary PTT transmit focus to the next concurrent active PTT session (for Admins & Staff).
     */
    fun cycleActivePttSession(context: Context): String? {
        val sessions = _activePttSessions.value
        if (sessions.size <= 1) return null
        val next = sessions.firstOrNull { !it.isPrimary } ?: return null
        return focusPttSession(context, next.threadId)
    }

    private fun attachSecondaryCollectors(
        appContext: Context,
        sec: SecondaryPttConnection,
        myUserId: String
    ) {
        sec.speakerJob?.cancel()
        sec.speakerJob = scope.launch {
            var prevSpeakerKey: String? = null
            var lastChimeAtMs = 0L
            sec.manager.remoteActiveSpeakerName.collect { speaker ->
                val speakerUidRaw = sec.manager.remoteActiveSpeakerId.value
                    ?.removeSuffix("_vid")
                    ?.takeIf { it.isNotBlank() && it != myUserId }
                val inferredPeerUid = speakerUidRaw ?: sec.threadId.split("_")
                    .takeIf { it.size == 2 }
                    ?.firstOrNull { it.isNotBlank() && it != myUserId }
                    .orEmpty()
                val resolvedSpeaker = if (!speaker.isNullOrBlank() && inferredPeerUid.isNotBlank()) {
                    com.example.notifications.FriendCustomizationPrefs.resolveDisplayName(
                        context = appContext,
                        friendUserId = inferredPeerUid,
                        fallbackName = speaker
                    )
                } else {
                    speaker
                }
                sec.remoteSpeakerName = resolvedSpeaker
                refreshActivePttSessionsState()
                val nowMs = System.currentTimeMillis()
                val secDnd = threadPttPolicyById[sec.threadId]?.myDndActive == true
                if (prevSpeakerKey.isNullOrBlank() && !speaker.isNullOrBlank() &&
                    inferredPeerUid.isNotBlank() &&
                    (nowMs - lastChimeAtMs) > 1_800L &&
                    !_isPttSilentMode.value &&
                    !_isLockScreenDndEnabled.value &&
                    !_isIncomingPttMutedToVtt.value &&
                    !secDnd
                ) {
                    val customChime = com.example.notifications.FriendCustomizationPrefs.getAlertChime(
                        appContext,
                        inferredPeerUid
                    )
                    if (customChime != com.example.notifications.FriendAlertSound.DEFAULT) {
                        lastChimeAtMs = nowMs
                        PttChirpSoundEngine.playFriendAlertChime(customChime)
                    }
                }
                prevSpeakerKey = speaker
            }
        }
        sec.connectedJob?.cancel()
        sec.connectedJob = scope.launch {
            sec.manager.isConnected.collect { connected ->
                sec.isConnected = connected
                if (connected) {
                    sec.isConnecting = false
                    sec.isReconnecting = false
                    sec.reconnectTimeoutJob?.cancel()
                    sec.reconnectTimeoutJob = null
                }
                refreshActivePttSessionsState()
            }
        }
        sec.reconnectingJob?.cancel()
        sec.reconnectingJob = scope.launch {
            sec.manager.isReconnecting.collect { reconnecting ->
                sec.isReconnecting = reconnecting
                refreshActivePttSessionsState()
                if (reconnecting) {
                    if (sec.reconnectTimeoutJob?.isActive != true) {
                        sec.reconnectTimeoutJob = scope.launch {
                            delay(PTT_RECONNECT_TIMEOUT_MS)
                            if (secondaryConnections[sec.threadId] === sec &&
                                !sec.manager.isEffectivelyConnected() &&
                                (sec.manager.isReconnecting.value || !sec.manager.isConnected.value)
                            ) {
                                Log.w(TAG, "Secondary PTT audio did not recover within 45s for ${sec.threadId} — ending session")
                                _limitReachedEvents.tryEmit(
                                    "Push-to-Talk with ${sec.peerName.ifBlank { "chat" }} ended — audio didn't reconnect within 45s."
                                )
                                endPttSessionAndDisableInThread(
                                    context = appContext,
                                    threadId = sec.threadId,
                                    disconnectAllDmThreads = false,
                                    notifyDmUsers = true,
                                    markAsUserEnded = true,
                                    isSignalDropTimeout = true
                                )
                            }
                        }
                    }
                } else if (sec.manager.isConnected.value) {
                    sec.reconnectTimeoutJob?.cancel()
                    sec.reconnectTimeoutJob = null
                }
            }
        }
    }

    private suspend fun connectSecondaryInternal(
        appContext: Context,
        threadId: String,
        peerName: String,
        myUserId: String,
        myDisplayName: String,
        listenOnly: Boolean
    ) {
        if (!hasStaffUnlimitedPtt() || _isAllPttPausedForVoiceCall.value || PrivateVoiceCallSessionManager.hasAnyActiveSession()) return
        if (_activeThreadId.value == threadId || secondaryConnections.containsKey(threadId)) return
        if (!isUserOptedInPttForThread(threadId) || threadId in _pendingDisablePttThreadIds.value) return

        val activeRoute = AudioOutputRouteManager.autoSelectBluetoothIfAvailable(appContext)
        val btConnected = AudioOutputRouteManager.isBluetoothAvailable.value
        val manager = LiveKitRoomManager(
            appContext = appContext,
            forceLoudspeaker = (activeRoute == AudioOutputRoute.SPEAKER),
            useMediaAudioType = (activeRoute == AudioOutputRoute.SPEAKER && !btConnected)
        )
        manager.setAudioOutputRoute(activeRoute)
        manager.setRemoteAudioVolumeGain(remoteAudioVolumeGain)
        if (_isIncomingPttMutedToVtt.value) {
            threadPttPolicyById[threadId]?.let { prev ->
                threadPttPolicyById[threadId] = prev.copy(myDndActive = true)
            }
            syncSelfThreadListFieldInFirestore(appContext, threadId, "pttDndUserIds", true)
        }
        val secDnd = threadPttPolicyById[threadId]?.myDndActive == true
        manager.setRemoteAudioMuted(
            _isPttSilentMode.value ||
                _isLockScreenDndEnabled.value ||
                _isIncomingPttMutedToVtt.value ||
                secDnd
        )

        val sec = SecondaryPttConnection(
            threadId = threadId,
            peerName = peerName,
            listenOnly = listenOnly,
            manager = manager,
            isConnected = false,
            isConnecting = true
        )
        if (secondaryConnections.putIfAbsent(threadId, sec) != null) {
            runCatching { manager.disconnect() }
            return
        }
        threadPeerNameById[threadId] = peerName
        attachSecondaryCollectors(appContext, sec, myUserId)
        refreshActivePttSessionsState()

        val result = manager.connectToRoom(
            roomName = "dm_$threadId",
            participantIdentity = myUserId,
            participantName = myDisplayName
        )
        if (secondaryConnections[threadId] !== sec) {
            // Was promoted to primary or disconnected while connecting
            return
        }
        result.fold(
            onSuccess = {
                sec.isConnecting = false
                sec.isConnected = true
                runCatching { manager.setMicEnabled(false) }
                manager.setAudioOutputRoute(AudioOutputRouteManager.currentRoute.value)
                recomputeRemoteAudioMute()
                refreshActivePttSessionsState()
            },
            onFailure = { err ->
                Log.w(TAG, "Secondary Staff/Admin PTT LiveKit connection failed for $threadId", err)
                disconnectSecondaryConnectionInternal(threadId)
                refreshActivePttSessionsState()
            }
        )
    }

    private fun demotePrimaryToSecondaryLocked(appContext: Context, myUserId: String) {
        val oldTid = _activeThreadId.value ?: return
        val oldManager = liveKitManager ?: return
        if (!hasStaffUnlimitedPtt() ||
            !isUserOptedInPttForThread(oldTid) ||
            oldTid in _pendingDisablePttThreadIds.value
        ) {
            return
        }
        val oldPeer = _activePeerName.value.ifBlank {
            threadPeerNameById[oldTid].orEmpty().ifBlank { "Private Chat" }
        }
        val oldListenOnly = _isListenOnlyMode.value
        val oldConnected = _isConnected.value || oldManager.isConnected.value
        val oldSpeaker = _remoteSpeakingName.value

        transmitLimitJob?.cancel()
        transmitLimitJob = null
        speakerCollectorJob?.cancel()
        speakerCollectorJob = null
        connectedCollectorJob?.cancel()
        connectedCollectorJob = null
        reconnectingCollectorJob?.cancel()
        reconnectingCollectorJob = null
        pttReconnectTimeoutJob?.cancel()
        pttReconnectTimeoutJob = null
        _isReconnectingAudio.value = false
        remoteParticipantCollectorJob?.cancel()
        remoteParticipantCollectorJob = null
        soloDisconnectGraceJob?.cancel()
        soloDisconnectGraceJob = null
        if (_isTransmitting.value) {
            _isTransmitting.value = false
            _transmittingElapsedSec.value = 0
            onTransmittingStateChanged?.invoke(oldTid, false)
            scope.launch { runCatching { oldManager.setMicEnabled(false) } }
        }
        liveKitManager = null

        val sec = SecondaryPttConnection(
            threadId = oldTid,
            peerName = oldPeer,
            listenOnly = oldListenOnly,
            manager = oldManager,
            isConnected = oldConnected,
            isConnecting = !oldConnected,
            remoteSpeakerName = oldSpeaker
        )
        secondaryConnections[oldTid] = sec
        attachSecondaryCollectors(appContext, sec, myUserId)
    }

    private fun attachPrimaryCollectors(
        appContext: Context,
        manager: LiveKitRoomManager,
        threadId: String,
        myUserId: String
    ) {
        speakerCollectorJob?.cancel()
        speakerCollectorJob = scope.launch {
            var prevSpeakerKey: String? = null
            var lastChimeAtMs = 0L
            kotlinx.coroutines.flow.combine(
                manager.remoteActiveSpeakerId,
                manager.remoteActiveSpeakerName
            ) { rawId, rawName -> rawId to rawName }.collect { (rawId, speaker) ->
                val isGroupThread = threadIsGroupById[threadId] == true
                _activeThreadIsGroup.value = isGroupThread
                val speakerUidRaw = rawId
                    ?.removeSuffix("_vid")
                    ?.removeSuffix("_ptt")
                    ?.trim()
                    ?.takeIf { it.isNotBlank() && it != myUserId }
                val inferredPeerUid = speakerUidRaw ?: if (!isGroupThread) {
                    threadId.split("_")
                        .takeIf { it.size == 2 }
                        ?.firstOrNull { it.isNotBlank() && it != myUserId }
                        .orEmpty()
                } else {
                    ""
                }
                val hasActiveSpeaker = !speaker.isNullOrBlank() || !speakerUidRaw.isNullOrBlank()
                if (!hasActiveSpeaker) {
                    _remoteSpeakingUserId.value = null
                    _remoteSpeakingTier.value = StaffTier.USER
                    _remoteSpeakingName.value = null
                    refreshActivePttSessionsState()
                    prevSpeakerKey = null
                    return@collect
                }
                val cleanLiveKitName = speaker?.trim()?.takeIf {
                    it.isNotBlank() && it != inferredPeerUid && !it.equals("Partner", ignoreCase = true)
                }
                val cachedParticipantName = inferredPeerUid.takeIf { it.isNotBlank() }?.let { uidKey ->
                    com.example.data.LiveDisplayNameRegistry.resolveOrNull(uidKey)
                        ?: threadParticipantNamesByThreadId[threadId]?.get(uidKey)?.trim()?.takeIf { it.isNotBlank() }
                }
                val baseSpeakerName = cachedParticipantName
                    ?: cleanLiveKitName
                    ?: speaker?.trim()?.takeIf { it.isNotBlank() }
                    ?: if (isGroupThread) "Member" else _activePeerName.value.ifBlank { "Partner" }
                val resolvedSpeakerName = if (inferredPeerUid.isNotBlank()) {
                    com.example.notifications.FriendCustomizationPrefs.resolveDisplayName(
                        context = appContext,
                        friendUserId = inferredPeerUid,
                        fallbackName = baseSpeakerName
                    )
                } else {
                    baseSpeakerName
                }
                val resolvedSpeakerTier = if (inferredPeerUid.isNotBlank()) {
                    com.example.data.LiveDisplayNameRegistry.resolveTier(inferredPeerUid, StaffTier.USER)
                } else {
                    StaffTier.USER
                }
                _remoteSpeakingUserId.value = inferredPeerUid.ifBlank { null }
                _remoteSpeakingTier.value = resolvedSpeakerTier
                _remoteSpeakingName.value = resolvedSpeakerName
                refreshActivePttSessionsState()

                // If speaker isn't in LiveDisplayNameRegistry yet, resolve display name + role badge
                // quickly from userDirectory so group PTT immediately reflects accurate identity/badges.
                if (inferredPeerUid.isNotBlank() &&
                    com.example.data.LiveDisplayNameRegistry.resolveOrNull(inferredPeerUid) == null
                ) {
                    scope.launch(Dispatchers.IO) {
                        runCatching {
                            val databaseId = appContext.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId)
                            val entry = db.collection("userDirectory").document(inferredPeerUid)
                                .get().await()
                                .toObject(com.example.data.DirectoryEntry::class.java)
                            if (entry != null) {
                                com.example.data.LiveDisplayNameRegistry.mergeDirectoryEntries(listOf(entry))
                                val dirName = entry.effectiveDisplayName().trim()
                                val dirTier = entry.tierEnum()
                                if (_remoteSpeakingUserId.value == inferredPeerUid && dirName.isNotBlank()) {
                                    _remoteSpeakingTier.value = dirTier
                                    _remoteSpeakingName.value = com.example.notifications.FriendCustomizationPrefs.resolveDisplayName(
                                        context = appContext,
                                        friendUserId = inferredPeerUid,
                                        fallbackName = dirName
                                    )
                                }
                            }
                        }
                    }
                }

                val nowMs = System.currentTimeMillis()
                val speakerChangeKey = inferredPeerUid.ifBlank { resolvedSpeakerName }
                if (prevSpeakerKey != speakerChangeKey &&
                    inferredPeerUid.isNotBlank() &&
                    (nowMs - lastChimeAtMs) > 1_800L &&
                    !_isPttSilentMode.value &&
                    !_isLockScreenDndEnabled.value &&
                    !_isIncomingPttMutedToVtt.value &&
                    !_threadDndActiveForMe.value
                ) {
                    val customChime = com.example.notifications.FriendCustomizationPrefs.getAlertChime(
                        appContext,
                        inferredPeerUid
                    )
                    if (customChime != com.example.notifications.FriendAlertSound.DEFAULT) {
                        lastChimeAtMs = nowMs
                        PttChirpSoundEngine.playFriendAlertChime(customChime)
                    }
                }
                prevSpeakerKey = speakerChangeKey
            }
        }
        connectedCollectorJob?.cancel()
        connectedCollectorJob = scope.launch {
            manager.isConnected.collect { connected ->
                _isConnected.value = connected
                if (connected) {
                    _isReconnectingAudio.value = false
                    pttReconnectTimeoutJob?.cancel()
                    pttReconnectTimeoutJob = null
                } else {
                    _isTransmitting.value = false
                }
                refreshActivePttSessionsState()
            }
        }
        reconnectingCollectorJob?.cancel()
        pttReconnectTimeoutJob?.cancel()
        pttReconnectTimeoutJob = null
        _isReconnectingAudio.value = manager.isReconnecting.value && _activeThreadId.value == threadId
        reconnectingCollectorJob = scope.launch {
            manager.isReconnecting.collect { reconnecting ->
                if (_activeThreadId.value != threadId) return@collect
                _isReconnectingAudio.value = reconnecting
                refreshActivePttSessionsState()
                if (reconnecting) {
                    if (_isTransmitting.value) {
                        _isTransmitting.value = false
                        _transmittingElapsedSec.value = 0
                        onTransmittingStateChanged?.invoke(threadId, false)
                    }
                    if (pttReconnectTimeoutJob?.isActive != true) {
                        pttReconnectTimeoutJob = scope.launch {
                            delay(PTT_RECONNECT_TIMEOUT_MS)
                            if (_activeThreadId.value == threadId &&
                                liveKitManager === manager
                            ) {
                                if (manager.isEffectivelyConnected()) {
                                    _isReconnectingAudio.value = false
                                    refreshActivePttSessionsState()
                                    return@launch
                                }
                                if (manager.isReconnecting.value || !manager.isConnected.value) {
                                    Log.w(TAG, "PTT audio did not reconnect within 45s for $threadId — ending PTT session")
                                    _limitReachedEvents.tryEmit(
                                        "Push-to-Talk ended — audio didn't reconnect within 45s."
                                    )
                                    if (_isAppInBackground.value) {
                                        com.example.notifications.DirectMessageNotificationHelper.showPttSessionEndedNotification(
                                            context = appContext,
                                            threadId = threadId,
                                            title = "Push-to-Talk Ended",
                                            body = "Audio didn't reconnect within 45 seconds — session ended."
                                        )
                                    }
                                    endPttSessionAndDisableInThread(
                                        context = appContext,
                                        threadId = threadId,
                                        disconnectAllDmThreads = false,
                                        notifyDmUsers = true,
                                        markAsUserEnded = true,
                                        isSignalDropTimeout = true
                                    )
                                }
                            }
                        }
                    }
                } else if (manager.isConnected.value) {
                    pttReconnectTimeoutJob?.cancel()
                    pttReconnectTimeoutJob = null
                }
            }
        }
        remoteParticipantCollectorJob?.cancel()
        remoteParticipantCollectorJob = scope.launch {
            manager.remoteParticipantCount.collect { remoteCount ->
                if (_activeThreadId.value != threadId) return@collect
                if (remoteCount > 0) {
                    activeSessionHadOtherParticipant = true
                    soloDisconnectGraceJob?.cancel()
                    soloDisconnectGraceJob = null
                } else if (activeSessionHadOtherParticipant && _isConnected.value) {
                    val firestoreOthers = threadPttPolicyById[threadId]?.otherActivePttCount ?: 0
                    if (firestoreOthers <= 0) {
                        triggerSoloSessionAutoEnd(appContext, threadId, "livekit_last_peer_left")
                    } else {
                        // Give the other user the full 45s signal-drop reconnect window before ending
                        // this side's PTT session; if they don't return within 45s, end & notify peer.
                        soloDisconnectGraceJob?.cancel()
                        soloDisconnectGraceJob = scope.launch {
                            delay(PTT_RECONNECT_TIMEOUT_MS)
                            if (_activeThreadId.value == threadId &&
                                liveKitManager === manager &&
                                _isConnected.value &&
                                activeSessionHadOtherParticipant &&
                                manager.isEffectivelyConnected()
                            ) {
                                val freshRemoteCount = manager.refreshRemoteParticipantCount()
                                if (freshRemoteCount == 0) {
                                    triggerSoloSessionAutoEnd(appContext, threadId, "livekit_peer_dropped_timeout")
                                }
                            }
                        }
                    }
                }
                recomputeSoloPttState(appContext)
            }
        }
    }

    private fun promoteSecondaryToPrimaryLocked(
        appContext: Context,
        threadId: String,
        overrideListenOnly: Boolean? = null
    ): Boolean {
        val sec = secondaryConnections.remove(threadId) ?: return false
        sec.speakerJob?.cancel()
        sec.speakerJob = null
        sec.connectedJob?.cancel()
        sec.connectedJob = null
        sec.reconnectingJob?.cancel()
        sec.reconnectingJob = null
        sec.reconnectTimeoutJob?.cancel()
        sec.reconnectTimeoutJob = null

        val uid = cachedMyUserId.ifBlank { Firebase.auth.currentUser?.uid.orEmpty() }
        val prevTid = _activeThreadId.value
        if (!prevTid.isNullOrBlank() && prevTid != threadId && liveKitManager != null) {
            if (hasStaffUnlimitedPtt() &&
                isUserOptedInPttForThread(prevTid) &&
                prevTid !in _pendingDisablePttThreadIds.value
            ) {
                demotePrimaryToSecondaryLocked(appContext, uid)
            } else {
                disconnectInternal(appContext, stopService = false, keepSecondarySessions = true)
            }
        }

        val cleanPeer = sec.peerName.ifBlank {
            threadPeerNameById[threadId].orEmpty().ifBlank { "Private Chat" }
        }
        val effectiveListenOnly = overrideListenOnly ?: sec.listenOnly
        liveKitManager = sec.manager
        _activeThreadId.value = threadId
        _activePeerName.value = cleanPeer
        _isConnected.value = sec.manager.isConnected.value || sec.isConnected
        _isConnecting.value = !_isConnected.value && sec.isConnecting
        _isListenOnlyMode.value = effectiveListenOnly
        _isTransmitting.value = false
        _remoteSpeakingName.value = sec.remoteSpeakerName
        _remoteSpeakingUserId.value = null
        _remoteSpeakingTier.value = StaffTier.USER
        _activeThreadIsGroup.value = threadIsGroupById[threadId] == true

        val threadPolicy = threadPttPolicyById[threadId]
        val hadOther = (threadPolicy?.otherActivePttCount ?: 0) > 0 || hadOtherPttParticipantByThreadId[threadId] == true
        activeSessionHadOtherParticipant = hadOther
        if (hadOther) {
            hadOtherPttParticipantByThreadId[threadId] = true
        }
        soloAutoEndTriggeredThreadIds.remove(threadId)
        recomputeSoloPttState(appContext)
        if (threadPolicy != null) {
            _threadRequiresVoiceToText.value = threadPolicy.anyNeedsVtt
            _threadDndActiveForMe.value = threadPolicy.myDndActive
            _activeThreadHasLiveListener.value = threadPolicy.hasAnyLiveListener
            _activeThreadSenderSelfVttOn.value = threadPolicy.senderSelfVttOn
            allOtherRecipientsInDnd = threadPolicy.allOthersInDnd
        } else {
            _activeThreadHasLiveListener.value = !effectiveListenOnly
            _activeThreadSenderSelfVttOn.value = false
        }

        attachPrimaryCollectors(appContext, sec.manager, threadId, uid)
        recomputeRemoteAudioMute()
        saveLastSession(appContext, threadId, cleanPeer, uid, cachedMyDisplayName.ifBlank { "Member" })
        refreshActivePttSessionsState()
        PrivateCallForegroundService.startPtt(
            context = appContext,
            threadId = threadId,
            peerName = cleanPeer,
            isTransmitting = false,
            showFloatingOverlay = !effectiveListenOnly && shouldShowFloatingOverlayFor(threadId)
        )
        VoxPttWidgetProvider.requestUpdate(appContext)
        return true
    }

    private fun disconnectSecondaryConnectionInternal(threadId: String) {
        val sec = secondaryConnections.remove(threadId) ?: return
        sec.speakerJob?.cancel()
        sec.speakerJob = null
        sec.connectedJob?.cancel()
        sec.connectedJob = null
        sec.reconnectingJob?.cancel()
        sec.reconnectingJob = null
        sec.reconnectTimeoutJob?.cancel()
        sec.reconnectTimeoutJob = null
        runCatching { sec.manager.disconnect() }
    }

    private fun disconnectAllSecondaryConnectionsInternal() {
        val keys = secondaryConnections.keys.toList()
        keys.forEach { tid ->
            disconnectSecondaryConnectionInternal(tid)
        }
    }

    private suspend fun connectInternal(
        appContext: Context,
        threadId: String,
        peerName: String,
        myUserId: String,
        myDisplayName: String,
        listenOnly: Boolean = false
    ): Boolean = pttConnectMutex.withLock {
        try {
            if (!hasStaffUnlimitedPtt() && hasAnotherActivePttSession(threadId)) {
                return@withLock false
            }

            // If this thread is already connected as a concurrent Staff/Admin secondary session, promote it instantly!
            if (secondaryConnections.containsKey(threadId)) {
                val promoted = promoteSecondaryToPrimaryLocked(
                    appContext = appContext,
                    threadId = threadId,
                    overrideListenOnly = listenOnly
                )
                if (promoted && _isConnected.value) {
                    return@withLock true
                }
            }

            // Handle any previous primary thread cleanly:
            // - For Admins & Staff with another opted-in session: demote to concurrent secondary listener!
            // - For regular users (or non-opted-in threads): disconnect previous primary.
            val prevTid = _activeThreadId.value
            if (prevTid != null && prevTid != threadId) {
                if (hasStaffUnlimitedPtt() &&
                    liveKitManager != null &&
                    isUserOptedInPttForThread(prevTid) &&
                    prevTid !in _pendingDisablePttThreadIds.value
                ) {
                    demotePrimaryToSecondaryLocked(appContext, myUserId)
                } else {
                    disconnectInternal(appContext, stopService = false, keepSecondarySessions = hasStaffUnlimitedPtt())
                }
            }

            val existing = liveKitManager
            if (existing != null && _activeThreadId.value == threadId && existing.isConnected.value) {
                _isConnected.value = true
                _isConnecting.value = false
                _isListenOnlyMode.value = listenOnly
                refreshActivePttSessionsState()
                return@withLock true
            }
            if (existing != null) {
                // Always tear down any stale LiveKitRoomManager before creating a new one
                // to prevent DUPLICATE_IDENTITY kicks on the LiveKit server.
                speakerCollectorJob?.cancel()
                speakerCollectorJob = null
                connectedCollectorJob?.cancel()
                connectedCollectorJob = null
                remoteParticipantCollectorJob?.cancel()
                remoteParticipantCollectorJob = null
                soloDisconnectGraceJob?.cancel()
                soloDisconnectGraceJob = null
                liveKitManager = null
                runCatching { existing.disconnect() }
            }

            _activeThreadId.value = threadId
            _activePeerName.value = peerName
            _isConnecting.value = true
            connectingThreadId = threadId
            soloAutoEndTriggeredThreadIds.remove(threadId)
            soloDisconnectGraceJob?.cancel()
            soloDisconnectGraceJob = null
            refreshActivePttSessionsState()

            // Sync thread-scoped policy flags immediately for this active thread
            val threadPolicy = threadPttPolicyById[threadId]
            val hadOther = (threadPolicy?.otherActivePttCount ?: 0) > 0 || hadOtherPttParticipantByThreadId[threadId] == true
            activeSessionHadOtherParticipant = hadOther
            if (hadOther) {
                hadOtherPttParticipantByThreadId[threadId] = true
            }
            recomputeSoloPttState(appContext)
            if (threadPolicy != null) {
                _threadRequiresVoiceToText.value = threadPolicy.anyNeedsVtt
                _threadDndActiveForMe.value = threadPolicy.myDndActive
                _activeThreadHasLiveListener.value = threadPolicy.hasAnyLiveListener
                _activeThreadSenderSelfVttOn.value = threadPolicy.senderSelfVttOn
                allOtherRecipientsInDnd = threadPolicy.allOthersInDnd
            } else {
                _activeThreadHasLiveListener.value = !listenOnly
                _activeThreadSenderSelfVttOn.value = false
            }

            syncAudioPrefs(appContext)
            if (_isPttSilentMode.value || _isLockScreenDndEnabled.value || _isIncomingPttMutedToVtt.value) {
                _threadDndActiveForMe.value = true
                threadPttPolicyById[threadId]?.let { prev ->
                    threadPttPolicyById[threadId] = prev.copy(myDndActive = true)
                }
                syncSelfThreadListFieldInFirestore(appContext, threadId, "pttDndUserIds", true)
            }
            val activeRoute = AudioOutputRouteManager.autoSelectBluetoothIfAvailable(appContext)
            val btConnected = AudioOutputRouteManager.isBluetoothAvailable.value
            val manager = LiveKitRoomManager(
                appContext = appContext,
                forceLoudspeaker = (activeRoute == AudioOutputRoute.SPEAKER),
                useMediaAudioType = (activeRoute == AudioOutputRoute.SPEAKER && !btConnected)
            )
            manager.setAudioOutputRoute(activeRoute)
            manager.setRemoteAudioVolumeGain(remoteAudioVolumeGain)
            manager.setRemoteAudioMuted(
                _isPttSilentMode.value ||
                    _isLockScreenDndEnabled.value ||
                    _isIncomingPttMutedToVtt.value ||
                    _threadDndActiveForMe.value
            )
            liveKitManager = manager

            attachPrimaryCollectors(appContext, manager, threadId, myUserId)

            val result = manager.connectToRoom(
                roomName = "dm_$threadId",
                participantIdentity = myUserId,
                participantName = myDisplayName
            )
            _isConnecting.value = false

            result.fold(
                onSuccess = {
                    _isConnected.value = true
                    _isTransmitting.value = false
                    _isListenOnlyMode.value = listenOnly
                    manager.setAudioOutputRoute(AudioOutputRouteManager.currentRoute.value)
                    recomputeRemoteAudioMute()
                    manager.setMicEnabled(false) // Standby listen mode until PTT pressed
                    // Align Lock-Screen Voice-to-Text state with this thread's own DM VTT policy
                    // instead of re-enabling VTT from a stale global flag when connecting PTT Live.
                    val threadSelfVttOn = threadPttPolicyById[threadId]?.senderSelfVttOn ?: false
                    _activeThreadSenderSelfVttOn.value = threadSelfVttOn
                    if (_isPttVoiceToTextEnabled.value != threadSelfVttOn) {
                        _isPttVoiceToTextEnabled.value = threadSelfVttOn
                        DirectMessageNotificationPrefs.setPttVoiceToTextEnabled(appContext, threadSelfVttOn)
                    }
                    refreshActivePttSessionsState()
                    PrivateCallForegroundService.startPtt(
                        context = appContext,
                        threadId = threadId,
                        peerName = peerName,
                        isTransmitting = false,
                        showFloatingOverlay = !listenOnly && shouldShowFloatingOverlayFor(threadId)
                    )
                    VoxPttWidgetProvider.requestUpdate(appContext)
                    true
                },
                onFailure = { err ->
                    Log.w(TAG, "Live PTT LiveKit connection failed for $threadId", err)
                    if (liveKitManager === manager) {
                        liveKitManager = null
                        runCatching { manager.disconnect() }
                    }
                    clearUserOptedInPttForThread(threadId)
                    if (_activeThreadId.value == threadId) {
                        _activeThreadId.value = null
                        _activePeerName.value = ""
                    }
                    _isConnected.value = false
                    _isTransmitting.value = false
                    // If Staff/Admin still has a secondary PTT session live, promote it back to primary
                    val fallbackSecId = secondaryConnections.keys.firstOrNull()
                    if (fallbackSecId != null) {
                        promoteSecondaryToPrimaryLocked(appContext, fallbackSecId)
                    } else {
                        refreshActivePttSessionsState()
                    }
                    VoxPttWidgetProvider.requestUpdate(appContext)
                    false
                }
            )
        } finally {
            if (connectingThreadId == threadId) {
                connectingThreadId = null
            }
            _isConnecting.value = false
            refreshActivePttSessionsState()
        }
    }

    /**
     * Streams live audio when [transmitting] is true, and immediately mutes when false.
     * When [forceVoiceToTextOnly] is true — or when the sender enabled PTT Voice-to-Text in the DM,
     * or no other participant has Live PTT / Live Audio Listen-Only enabled — this captures
     * Voice-to-Text ONLY and sends the transcribed text into the Private DM without transmitting
     * live audio to anyone.
     */
    fun setTransmitting(
        context: Context,
        transmitting: Boolean,
        threadId: String? = _activeThreadId.value,
        peerName: String? = _activePeerName.value,
        myUserId: String = cachedMyUserId,
        myDisplayName: String = cachedMyDisplayName,
        forceVoiceToTextOnly: Boolean = false,
        keepListeningIfNotReady: Boolean = false
    ) {
        val appContext = context.applicationContext
        val hasMicPermission = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (transmitting && !hasMicPermission) {
            Log.w(TAG, "Cannot transmit live PTT audio without RECORD_AUDIO permission")
            return
        }

        val targetThreadId = threadId?.takeIf { it.isNotBlank() }
            ?: _activeThreadId.value?.takeIf { it.isNotBlank() }
            ?: return
        val targetPeer = (peerName ?: _activePeerName.value).ifBlank { "Private Chat" }
        val uid = myUserId.ifBlank { cachedMyUserId }
        val name = myDisplayName.ifBlank { cachedMyDisplayName }

        // Fast synchronous path for Voice-to-Text ONLY start/stop so SpeechRecognizer opens
        // immediately on press-down without waiting for coroutine dispatch or suspend mic mute calls.
        if (transmitting) {
            val targetIsListenOnly = if (targetThreadId == _activeThreadId.value) {
                _isListenOnlyMode.value
            } else {
                secondaryConnections[targetThreadId]?.listenOnly == true ||
                    (threadPttPolicyById[targetThreadId]?.let { it.myListenOnlyOn && !it.myPttEnabled } == true)
            }
            if (targetIsListenOnly && !forceVoiceToTextOnly) {
                _limitReachedEvents.tryEmit("Live Audio is in listen-only mode for this chat.")
                return
            }
            val isGroupAdminForTarget = groupAdminThreadId == targetThreadId
            if (!isGroupAdminForTarget && _blockedByGroupAdminThreadId.value == targetThreadId) {
                _limitReachedEvents.tryEmit("Group DM Admin has priority mic — please wait until they finish speaking.")
                return
            }
            val policy = threadPttPolicyById[targetThreadId]
            val selfVttForTarget = policy?.senderSelfVttOn ?: _isPttVoiceToTextEnabled.value
            val voiceToTextOnly = forceVoiceToTextOnly ||
                selfVttForTarget ||
                _isPttSilentMode.value ||
                (policy != null && !policy.hasAnyLiveListener) ||
                (policy == null && targetThreadId == _activeThreadId.value &&
                    (!_activeThreadHasLiveListener.value || _activeThreadSenderSelfVttOn.value)) ||
                (policy?.allOthersInDnd ?: allOtherRecipientsInDnd)

            if (voiceToTextOnly) {
                if (uid.isNotBlank()) cachedMyUserId = uid
                if (name.isNotBlank()) cachedMyDisplayName = name
                if ((!_isConnected.value || _activeThreadId.value.isNullOrBlank()) &&
                    !hasActiveLivePttSession(excludeThreadId = targetThreadId)
                ) {
                    _activeThreadId.value = targetThreadId
                    _activePeerName.value = targetPeer
                }
                val shouldHaptic = !_isTransmitting.value
                _vttTargetThreadId.value = targetThreadId
                _isVttFinalizing.value = false
                _isVoiceToTextOnlyTransmitting.value = true
                _isTransmitting.value = true
                _transmittingElapsedSec.value = 0
                startPttSpeechCapture(context, targetThreadId, isVttOnly = true)
                if (shouldHaptic) {
                    triggerPttHaptic(appContext)
                }
                if (liveKitManager != null) {
                    scope.launch { liveKitManager?.setMicEnabled(false) }
                }
                transmitLimitJob?.cancel()
                val limitSec = if (isGroupAdminForTarget) 60 else maxOf(20, _maxPttSeconds.value.coerceIn(5, 60))
                transmitLimitJob = scope.launch {
                    for (elapsed in 1..limitSec) {
                        delay(1_000L)
                        if (!isActive || !_isTransmitting.value) return@launch
                        _transmittingElapsedSec.value = elapsed
                    }
                    if (isActive && _isTransmitting.value) {
                        _isTransmitting.value = false
                        _isVoiceToTextOnlyTransmitting.value = false
                        _transmittingElapsedSec.value = 0
                        liveKitManager?.setMicEnabled(false)
                        stopPttSpeechCaptureAndSend(appContext)
                        _completedPttThreadEvents.tryEmit(targetThreadId)
                    }
                }
                return
            }

            // Anti-spam rapid-tap guard for PTT Live presses (Warning on 1st offense -> 24h PTT Live suspension on 2nd offense)
            if (!checkAndHandleRapidLivePttPress(appContext, uid, targetThreadId)) {
                return
            }
        } else if (_isVoiceToTextOnlyTransmitting.value || forceVoiceToTextOnly) {
            val wasTx = _isTransmitting.value
            val wasVttOnly = _isVoiceToTextOnlyTransmitting.value
            transmitLimitJob?.cancel()
            transmitLimitJob = null
            _isTransmitting.value = false
            _isVoiceToTextOnlyTransmitting.value = false
            _transmittingElapsedSec.value = 0
            if (wasVttOnly || pttSpeechCapturing) {
                stopPttSpeechCaptureAndSend(
                    appContext = appContext,
                    keepListeningIfNotReady = keepListeningIfNotReady && (wasVttOnly || forceVoiceToTextOnly)
                )
            }
            scope.launch { liveKitManager?.setMicEnabled(false) }
            if (wasTx) {
                _completedPttThreadEvents.tryEmit(targetThreadId)
            }
            VoxPttWidgetProvider.requestUpdate(appContext)
            return
        }

        scope.launch {
            if (transmitting) {
                val (pttAllowed, pttLimitReason) = UsageQuotaManager.canUsePttLive(triggerPrompt = true)
                if (!pttAllowed) {
                    _limitReachedEvents.tryEmit(
                        pttLimitReason ?: "Free PTT Live monthly limit reached (500 min/month). Upgrade to VOX Pro for unlimited PTT Live!"
                    )
                    disconnect(appContext)
                    return@launch
                }
                val isGroupAdminForTarget = groupAdminThreadId == targetThreadId
                val policy = threadPttPolicyById[targetThreadId]

                if (_isReconnectingAudio.value ||
                    (_activeThreadId.value == targetThreadId && liveKitManager?.isReconnecting?.value == true)
                ) {
                    // Calmly wait while "Reconnecting audio..." pill is visible instead of showing an error alert.
                    return@launch
                }

                val ready = if (liveKitManager?.isConnected?.value == true && _activeThreadId.value == targetThreadId) {
                    true
                } else if (uid.isNotBlank() && isUserOptedInPttForThread(targetThreadId)) {
                    connectInternal(appContext, targetThreadId, targetPeer, uid, name, listenOnly = false)
                } else {
                    false
                }
                if (!ready) {
                    if (isUserOptedInPttForThread(targetThreadId) && !_isReconnectingAudio.value) {
                        _limitReachedEvents.tryEmit("Reconnecting audio… hold to talk once signal returns.")
                    }
                    return@launch
                }
                if (AudioOutputRouteManager.currentRoute.value == AudioOutputRoute.BLUETOOTH) {
                    AudioOutputRouteManager.activateBluetoothMicIfSelected(appContext)
                }
                val micEnabled = liveKitManager?.setMicEnabled(true) == true
                if (!micEnabled) {
                    if (!_isReconnectingAudio.value && liveKitManager?.isReconnecting?.value != true) {
                        _limitReachedEvents.tryEmit("Reconnecting audio… please hold to talk again.")
                        if (uid.isNotBlank()) {
                            connectInternal(appContext, targetThreadId, targetPeer, uid, name, listenOnly = false)
                        }
                    }
                    return@launch
                }
                if (!_isTransmitting.value) {
                    PttChirpSoundEngine.playKeyDown(_activePttChirp.value)
                }
                UsageQuotaManager.startMetering(appContext)
                _isVoiceToTextOnlyTransmitting.value = false
                _isTransmitting.value = true
                _transmittingElapsedSec.value = 0
                onTransmittingStateChanged?.invoke(targetThreadId, true)
                if (isGroupAdminForTarget) {
                    updateGroupAdminTalkingInFirestore(appContext, targetThreadId, true)
                }
                val shouldTranscribe = (policy?.senderSelfVttOn ?: _isPttVoiceToTextEnabled.value) ||
                    (policy?.anyNeedsVtt ?: _threadRequiresVoiceToText.value)
                val clipLimitSec = if (isGroupAdminForTarget) 60 else _maxPttSeconds.value.coerceIn(5, 60)
                // Do NOT run a competing MediaRecorder(AudioSource.MIC) concurrently while LiveKit
                // WebRTC is actively capturing live microphone audio — Android silences one of the
                // two mic streams on most devices, breaking live PTT audio between both users.
                if (shouldTranscribe) {
                    startPttSpeechCapture(context, targetThreadId, isVttOnly = false)
                }
                PrivateCallForegroundService.startPtt(
                    context = appContext,
                    threadId = targetThreadId,
                    peerName = targetPeer,
                    isTransmitting = true,
                    showFloatingOverlay = shouldShowFloatingOverlayFor(targetThreadId)
                )
                VoxPttWidgetProvider.requestUpdate(appContext)
                transmitLimitJob?.cancel()
                val limitSec = clipLimitSec
                transmitLimitJob = scope.launch {
                    for (elapsed in 1..limitSec) {
                        delay(1_000L)
                        if (!isActive || !_isTransmitting.value) return@launch
                        _transmittingElapsedSec.value = elapsed
                    }
                    if (isActive && _isTransmitting.value) {
                        _isTransmitting.value = false
                        _isVoiceToTextOnlyTransmitting.value = false
                        _transmittingElapsedSec.value = 0
                        onTransmittingStateChanged?.invoke(targetThreadId, false)
                        if (isGroupAdminForTarget) {
                            updateGroupAdminTalkingInFirestore(appContext, targetThreadId, false)
                        }
                        liveKitManager?.setMicEnabled(false)
                        stopAndPersistPttClip(appContext, targetThreadId)
                        if (pttSpeechCapturing) {
                            stopPttSpeechCaptureAndSend(appContext)
                        }
                        PttChirpSoundEngine.playKeyUp(_activePttChirp.value)
                        if (_isConnected.value) {
                            PrivateCallForegroundService.startPtt(
                                context = appContext,
                                threadId = targetThreadId,
                                peerName = targetPeer,
                                isTransmitting = false,
                                showFloatingOverlay = shouldShowFloatingOverlayFor(targetThreadId)
                            )
                        }
                        VoxPttWidgetProvider.requestUpdate(appContext)
                        val msg = if (limitSec <= 5) {
                            "Free PTT 5-second limit reached. Upgrade to Pro (\$7.99/mo) for 1-minute PTT clips!"
                        } else {
                            "PTT 1-minute clip limit reached. Release and press again to continue."
                        }
                        _completedPttThreadEvents.tryEmit(targetThreadId)
                        _limitReachedEvents.tryEmit(msg)
                    }
                }
            } else {
                val wasTx = _isTransmitting.value
                val wasVttOnly = _isVoiceToTextOnlyTransmitting.value
                transmitLimitJob?.cancel()
                transmitLimitJob = null
                _isTransmitting.value = false
                _isVoiceToTextOnlyTransmitting.value = false
                _transmittingElapsedSec.value = 0
                if (wasTx && !wasVttOnly) {
                    onTransmittingStateChanged?.invoke(targetThreadId, false)
                    if (groupAdminThreadId == targetThreadId) {
                        updateGroupAdminTalkingInFirestore(appContext, targetThreadId, false)
                    }
                }
                liveKitManager?.setMicEnabled(false)
                if (wasTx && !wasVttOnly) {
                    stopAndPersistPttClip(appContext, targetThreadId)
                } else {
                    cancelPttClipCapture()
                }
                if (wasVttOnly || pttSpeechCapturing) {
                    stopPttSpeechCaptureAndSend(
                        appContext = appContext,
                        keepListeningIfNotReady = keepListeningIfNotReady && (wasVttOnly || forceVoiceToTextOnly)
                    )
                }
                if (wasTx) {
                    if (!wasVttOnly && !_isPttSilentMode.value) {
                        PttChirpSoundEngine.playKeyUp(_activePttChirp.value)
                    }
                    UsageQuotaManager.flushNow()
                    _completedPttThreadEvents.tryEmit(targetThreadId)
                }
                if (_isConnected.value) {
                    PrivateCallForegroundService.startPtt(
                        context = appContext,
                        threadId = targetThreadId,
                        peerName = targetPeer,
                        isTransmitting = false,
                        showFloatingOverlay = shouldShowFloatingOverlayFor(targetThreadId)
                    )
                }
                VoxPttWidgetProvider.requestUpdate(appContext)
            }
        }
    }

    fun toggleTransmitting(context: Context) {
        setTransmitting(context, !_isTransmitting.value)
    }

    /**
     * Handles pressing the "Talk Live" / "Stop PTT" button on the phone notification bar.
     * - If currently transmitting: stops transmitting ("Stop PTT").
     * - If pressing "Talk Live": ensures PTT Live is selected/enabled for the current user on that
     *   DM thread in Firestore (adding to `pttEnabledUserIds` and unchecking listen-only & VTT),
     *   and connects the Live PTT channel so returning to the DM shows the PTT Live button selected.
     *   If PTT Live was already selected and connected on that thread, toggles live transmitting.
     */
    fun handleNotificationTalkLive(
        context: Context,
        threadId: String? = null,
        peerName: String? = null
    ) {
        val appContext = context.applicationContext
        val targetThreadId = threadId?.takeIf { it.isNotBlank() }
            ?: _activeThreadId.value?.takeIf { it.isNotBlank() }
            ?: getSavedLastThreadId(appContext).takeIf { it.isNotBlank() }
            ?: return
        val targetPeer = peerName?.takeIf { it.isNotBlank() }
            ?: _activePeerName.value.takeIf { it.isNotBlank() }
            ?: getSavedLastPeerName(appContext).ifBlank { "Private Chat" }

        if (_isTransmitting.value) {
            setTransmitting(
                context = appContext,
                transmitting = false,
                threadId = targetThreadId,
                peerName = targetPeer
            )
            return
        }

        val uid = Firebase.auth.currentUser?.uid
            ?: cachedMyUserId.takeIf { it.isNotBlank() }
            ?: return
        val displayName = cachedMyDisplayName.ifBlank {
            Firebase.auth.currentUser?.displayName.orEmpty().ifBlank { "Member" }
        }

        if (getActivePttSuspensionUntilMillis(appContext, uid) > 0L) {
            checkLivePttAntiSpam(appContext, uid, targetThreadId)
            return
        }
        if (!hasStaffUnlimitedPtt() && hasAnotherActivePttSession(targetThreadId)) {
            val activeLabel = _activePeerName.value.ifBlank { "another chat" }
            _limitReachedEvents.tryEmit(
                "You are already in a PTT session ($activeLabel). Regular users can only be in 1 PTT session at a time."
            )
            return
        }
        val (pttAllowed, pttLimitReason) = UsageQuotaManager.canUsePttLive(triggerPrompt = true)
        if (!pttAllowed) {
            _limitReachedEvents.tryEmit(
                pttLimitReason ?: "Free PTT Live monthly limit reached (500 min/month). Upgrade to VOX Pro for unlimited PTT Live!"
            )
            return
        }

        val currentPolicy = threadPttPolicyById[targetThreadId]
        val wasAlreadyConnectedLivePtt = _isConnected.value &&
            !_isListenOnlyMode.value &&
            _activeThreadId.value == targetThreadId &&
            (currentPolicy?.myPttEnabled == true) &&
            (currentPolicy.senderSelfVttOn != true)

        // Immediately clear any pending disable and switch local session into active Live PTT mode
        _pendingDisablePttThreadIds.value = _pendingDisablePttThreadIds.value - targetThreadId
        _isListenOnlyMode.value = false
        _activeThreadSenderSelfVttOn.value = false
        if (_isPttVoiceToTextEnabled.value) {
            _isPttVoiceToTextEnabled.value = false
            DirectMessageNotificationPrefs.setPttVoiceToTextEnabled(appContext, false)
        }
        if (_isLockScreenDndEnabled.value || _threadDndActiveForMe.value) {
            _isLockScreenDndEnabled.value = false
            _threadDndActiveForMe.value = false
            DirectMessageNotificationPrefs.setLockScreenDndEnabled(appContext, false)
            recomputeRemoteAudioMute()
        }
        threadPttPolicyById[targetThreadId] = if (currentPolicy != null) {
            currentPolicy.copy(
                senderSelfVttOn = false,
                myDndActive = false,
                myListenOnlyOn = false,
                myPttEnabled = true,
                anyNeedsVtt = !currentPolicy.hasAnyLiveListener || currentPolicy.allOthersInDnd
            )
        } else {
            ThreadPttPolicy(
                senderSelfVttOn = false,
                hasAnyLiveListener = true,
                anyNeedsVtt = false,
                allOthersInDnd = false,
                myDndActive = false,
                myListenOnlyOn = false,
                myPttEnabled = true
            )
        }

        // Persist PTT Live selection in Firestore so the DM screen shows PTT Live selected
        markUserOptedInPttForThread(targetThreadId)
        enablePttLiveInThreadFirestore(appContext, targetThreadId, uid)

        // Connect Live PTT channel with that user
        ensureConnected(
            context = appContext,
            threadId = targetThreadId,
            peerName = targetPeer,
            myUserId = uid,
            myDisplayName = displayName
        )

        if (wasAlreadyConnectedLivePtt) {
            setTransmitting(
                context = appContext,
                transmitting = true,
                threadId = targetThreadId,
                peerName = targetPeer,
                myUserId = uid,
                myDisplayName = displayName
            )
        }
    }

    @Volatile
    private var widgetLivePttOnStopped: (() -> Unit)? = null
    private var widgetLivePttJob: Job? = null

    /**
     * Starts an instant live LiveKit PTT transmission triggered from a home-screen VOX PTT widget
     * (Case A: recipient has Always PTT enabled). Connects to the target DM's LiveKit channel if not
     * already connected, opens the microphone immediately, and enforces a [maxDurationSec] safety
     * cap (default 30s) so transmission always stops cleanly.
     */
    fun startWidgetLivePttTransmission(
        context: Context,
        threadId: String,
        peerName: String,
        maxDurationSec: Int = 30,
        onStarted: () -> Unit = {},
        onTick: (Int) -> Unit = {},
        onStopped: () -> Unit = {},
        onFailed: (String) -> Unit = {}
    ) {
        val appContext = context.applicationContext
        val cleanThreadId = threadId.trim()
        if (cleanThreadId.isBlank()) {
            onFailed("Select a chat")
            return
        }
        val hasMic = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic) {
            onFailed("Allow microphone")
            return
        }
        val uid = Firebase.auth.currentUser?.uid
            ?: cachedMyUserId.takeIf { it.isNotBlank() }
        if (uid.isNullOrBlank()) {
            onFailed("Sign in to VOX")
            return
        }
        val displayName = cachedMyDisplayName.ifBlank {
            Firebase.auth.currentUser?.displayName.orEmpty().ifBlank { "Member" }
        }
        val cleanPeer = peerName.trim().ifBlank { "Private Chat" }

        if (getActivePttSuspensionUntilMillis(appContext, uid) > 0L) {
            onFailed("PTT paused")
            return
        }
        val (pttAllowed, pttLimitReason) = UsageQuotaManager.canUsePttLive(triggerPrompt = false)
        if (!pttAllowed) {
            onFailed(pttLimitReason?.take(22) ?: "PTT limit reached")
            return
        }

        // Clear pending disable and switch target thread into active Live PTT mode
        val currentPolicy = threadPttPolicyById[cleanThreadId]
        _pendingDisablePttThreadIds.value = _pendingDisablePttThreadIds.value - cleanThreadId
        _isListenOnlyMode.value = false
        _activeThreadSenderSelfVttOn.value = false
        if (_isLockScreenDndEnabled.value || _threadDndActiveForMe.value) {
            _isLockScreenDndEnabled.value = false
            _threadDndActiveForMe.value = false
            DirectMessageNotificationPrefs.setLockScreenDndEnabled(appContext, false)
            recomputeRemoteAudioMute()
        }
        threadPttPolicyById[cleanThreadId] = if (currentPolicy != null) {
            currentPolicy.copy(
                senderSelfVttOn = false,
                myDndActive = false,
                myListenOnlyOn = false,
                myPttEnabled = true,
                anyNeedsVtt = !currentPolicy.hasAnyLiveListener || currentPolicy.allOthersInDnd
            )
        } else {
            ThreadPttPolicy(
                senderSelfVttOn = false,
                hasAnyLiveListener = true,
                anyNeedsVtt = false,
                allOthersInDnd = false,
                myDndActive = false,
                myListenOnlyOn = false,
                myPttEnabled = true
            )
        }

        markThreadConnectGraceWindow(cleanThreadId)
        markUserOptedInPttForThread(cleanThreadId)
        saveLastSession(appContext, cleanThreadId, cleanPeer, uid, displayName)
        enablePttLiveInThreadFirestore(
            appContext = appContext,
            threadId = cleanThreadId,
            uid = uid,
            reSignalIfAlreadyEnabled = true
        )

        widgetLivePttJob?.cancel()
        transmitLimitJob?.cancel()
        transmitLimitJob = null
        widgetLivePttOnStopped = onStopped

        val safeMaxSec = maxDurationSec.coerceIn(5, 60)
        widgetLivePttJob = scope.launch {
            try {
                if (!hasStaffUnlimitedPtt() && hasAnotherActivePttSession(cleanThreadId)) {
                    disconnectInternal(appContext, stopService = false, keepSecondarySessions = false)
                }

                val ready = if (liveKitManager?.isConnected?.value == true && _activeThreadId.value == cleanThreadId) {
                    true
                } else {
                    connectInternal(
                        appContext = appContext,
                        threadId = cleanThreadId,
                        peerName = cleanPeer,
                        myUserId = uid,
                        myDisplayName = displayName,
                        listenOnly = false
                    )
                }

                if (!ready || !isActive) {
                    widgetLivePttOnStopped = null
                    onFailed("Unable to connect")
                    return@launch
                }

                if (AudioOutputRouteManager.currentRoute.value == AudioOutputRoute.BLUETOOTH) {
                    AudioOutputRouteManager.activateBluetoothMicIfSelected(appContext)
                }

                val micEnabled = liveKitManager?.setMicEnabled(true) == true
                if (!micEnabled || !isActive) {
                    widgetLivePttOnStopped = null
                    onFailed("Mic unavailable")
                    return@launch
                }

                if (!_isTransmitting.value) {
                    PttChirpSoundEngine.playKeyDown(_activePttChirp.value)
                }
                UsageQuotaManager.startMetering(appContext)
                _isVoiceToTextOnlyTransmitting.value = false
                _isTransmitting.value = true
                _transmittingElapsedSec.value = 0
                onTransmittingStateChanged?.invoke(cleanThreadId, true)

                PrivateCallForegroundService.startPtt(
                    context = appContext,
                    threadId = cleanThreadId,
                    peerName = cleanPeer,
                    isTransmitting = true,
                    showFloatingOverlay = shouldShowFloatingOverlayFor(cleanThreadId)
                )
                onStarted()

                for (elapsed in 1..safeMaxSec) {
                    delay(1_000L)
                    if (!isActive || !_isTransmitting.value || _activeThreadId.value != cleanThreadId) {
                        return@launch
                    }
                    _transmittingElapsedSec.value = elapsed
                    onTick(elapsed)
                }

                if (isActive && _isTransmitting.value && _activeThreadId.value == cleanThreadId) {
                    stopWidgetLivePttTransmission(appContext, cleanThreadId)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Widget live PTT transmission error", e)
                widgetLivePttOnStopped = null
                onFailed("Connection lost")
            }
        }
    }

    /**
     * Cleanly stops an active home-screen widget LiveKit PTT transmission, mutes the microphone,
     * plays the key-up chirp, flushes usage metering, and updates the foreground notification & widget.
     */
    fun stopWidgetLivePttTransmission(
        context: Context,
        threadId: String? = null
    ) {
        val appContext = context.applicationContext
        val targetTid = threadId?.trim()?.takeIf { it.isNotBlank() } ?: _activeThreadId.value
        val wasTx = _isTransmitting.value
        widgetLivePttJob?.cancel()
        widgetLivePttJob = null
        transmitLimitJob?.cancel()
        transmitLimitJob = null

        _isTransmitting.value = false
        _isVoiceToTextOnlyTransmitting.value = false
        _transmittingElapsedSec.value = 0
        scope.launch {
            runCatching { liveKitManager?.setMicEnabled(false) }
        }

        if (wasTx) {
            if (!targetTid.isNullOrBlank()) {
                onTransmittingStateChanged?.invoke(targetTid, false)
            }
            if (!_isPttSilentMode.value) {
                PttChirpSoundEngine.playKeyUp(_activePttChirp.value)
            }
            UsageQuotaManager.flushNow()
            if (!targetTid.isNullOrBlank()) {
                _completedPttThreadEvents.tryEmit(targetTid)
            }
        }

        if (_isConnected.value && !targetTid.isNullOrBlank()) {
            PrivateCallForegroundService.startPtt(
                context = appContext,
                threadId = targetTid,
                peerName = _activePeerName.value.ifBlank { "Private Chat" },
                isTransmitting = false,
                showFloatingOverlay = shouldShowFloatingOverlayFor(targetTid)
            )
        }

        val stoppedCb = widgetLivePttOnStopped
        widgetLivePttOnStopped = null
        stoppedCb?.invoke()
        VoxPttWidgetProvider.requestUpdate(appContext)
    }

    /**
     * Connects PTT Live directly from the lock screen quick-connect button for [threadId].
     * Enables PTT Live in Firestore (`pttEnabledUserIds`), unchecks Voice-to-Text for this DM
     * and the lock screen, and connects the live walkie-talkie channel in standby mode.
     */
    fun connectLivePttFromLockScreen(
        context: Context,
        threadId: String,
        peerName: String
    ): Result<String> {
        val appContext = context.applicationContext
        val cleanThreadId = threadId.trim()
        if (cleanThreadId.isBlank()) {
            return Result.failure(IllegalArgumentException("Select a recent DM first to connect PTT Live."))
        }
        val uid = Firebase.auth.currentUser?.uid
            ?: cachedMyUserId.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Sign in to VOX to connect PTT Live."))
        val displayName = cachedMyDisplayName.ifBlank {
            Firebase.auth.currentUser?.displayName.orEmpty().ifBlank { "Member" }
        }
        val cleanPeer = peerName.trim().ifBlank { "Private Chat" }

        if (getActivePttSuspensionUntilMillis(appContext, uid) > 0L) {
            checkLivePttAntiSpam(appContext, uid, cleanThreadId)
            return Result.failure(IllegalStateException("PTT Live is temporarily suspended on your account."))
        }
        if (!hasStaffUnlimitedPtt() && hasAnotherActivePttSession(cleanThreadId)) {
            val activeLabel = _activePeerName.value.ifBlank { "another chat" }
            val msg = "You are already in a PTT session ($activeLabel). Regular users can only be in 1 PTT session at a time."
            _limitReachedEvents.tryEmit(msg)
            return Result.failure(IllegalStateException(msg))
        }
        val (pttAllowed, pttLimitReason) = UsageQuotaManager.canUsePttLive(triggerPrompt = true)
        if (!pttAllowed) {
            val msg = pttLimitReason
                ?: "Free PTT Live monthly limit reached (500 min/month). Upgrade to VOX Pro for unlimited PTT Live!"
            _limitReachedEvents.tryEmit(msg)
            return Result.failure(IllegalStateException(msg))
        }
        val hasMicPermission = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMicPermission) {
            return Result.failure(SecurityException("Microphone permission required for PTT Live."))
        }

        val currentPolicy = threadPttPolicyById[cleanThreadId]
        _pendingDisablePttThreadIds.value = _pendingDisablePttThreadIds.value - cleanThreadId
        _isListenOnlyMode.value = false
        _activeThreadSenderSelfVttOn.value = false
        if (_isPttVoiceToTextEnabled.value) {
            _isPttVoiceToTextEnabled.value = false
            DirectMessageNotificationPrefs.setPttVoiceToTextEnabled(appContext, false)
        }
        if (_isLockScreenDndEnabled.value || _threadDndActiveForMe.value) {
            _isLockScreenDndEnabled.value = false
            _threadDndActiveForMe.value = false
            DirectMessageNotificationPrefs.setLockScreenDndEnabled(appContext, false)
            recomputeRemoteAudioMute()
        }
        threadPttPolicyById[cleanThreadId] = if (currentPolicy != null) {
            currentPolicy.copy(
                senderSelfVttOn = false,
                myDndActive = false,
                myListenOnlyOn = false,
                myPttEnabled = true,
                anyNeedsVtt = !currentPolicy.hasAnyLiveListener || currentPolicy.allOthersInDnd
            )
        } else {
            ThreadPttPolicy(
                senderSelfVttOn = false,
                hasAnyLiveListener = true,
                anyNeedsVtt = false,
                allOthersInDnd = false,
                myDndActive = false,
                myListenOnlyOn = false,
                myPttEnabled = true
            )
        }

        if (_alwaysPttThreadIds.value.isEmpty()) {
            loadAlwaysPttThreadsForUser(appContext, uid)
        }
        markThreadConnectGraceWindow(cleanThreadId)
        markUserOptedInPttForThread(cleanThreadId)
        enablePttLiveInThreadFirestore(
            appContext = appContext,
            threadId = cleanThreadId,
            uid = uid,
            reSignalIfAlreadyEnabled = true
        )
        ensureConnected(
            context = appContext,
            threadId = cleanThreadId,
            peerName = cleanPeer,
            myUserId = uid,
            myDisplayName = displayName
        )
        val statusMsg = if (isThreadAlwaysPtt(cleanThreadId)) {
            "Always PTT connecting with $cleanPeer…"
        } else {
            "Connecting PTT Live with $cleanPeer…"
        }
        return Result.success(statusMsg)
    }

    /**
     * Auto-connects Live PTT when a peer activates Live PTT in a DM marked as Always PTT,
     * working reliably even when MainActivity is paused/stopped (phone locked, LockScreenPttActivity
     * open, or app in background).
     *
     * Returns true if Always PTT auto-connect was initiated (or already active) for [thread].
     */
    fun autoConnectAlwaysPttFromBackground(
        context: Context,
        thread: DirectThread,
        currentUserId: String,
        triggerPeerUid: String
    ): Boolean {
        val appContext = context.applicationContext
        val tid = thread.id.trim()
        if (tid.isBlank() || currentUserId.isBlank()) return false
        if (triggerPeerUid.isBlank() || triggerPeerUid == currentUserId) return false

        if (_alwaysPttThreadIds.value.isEmpty()) {
            loadAlwaysPttThreadsForUser(appContext, currentUserId)
        }
        val persistedAlwaysIds = _alwaysPttThreadIds.value.ifEmpty {
            DirectMessageNotificationPrefs.getAlwaysPttThreadIds(appContext, currentUserId)
        }
        if (tid !in persistedAlwaysIds) return false

        if (thread.voxOfficial || thread.hasAnyBlock() || thread.isUserKicked(currentUserId)) return false
        if (thread.isGroup && (
                thread.isMutedInGroup(currentUserId) ||
                    thread.isBannedInGroup(currentUserId) ||
                    thread.isBouncedInGroup(currentUserId) ||
                    thread.groupDisabled
                )
        ) {
            return false
        }
        if (thread.requiresAdminPttSelection() &&
            !thread.isPttAllowedInGroup(currentUserId, isAppAdmin = isPttSpamExemptAdmin)
        ) {
            return false
        }
        if (tid in _pendingDisablePttThreadIds.value) return false
        if (isCurrentPttSessionEndedByUser(tid)) return false
        if (isAccountPttRestricted) return false
        if (getActivePttSuspensionUntilMillis(appContext, currentUserId) > 0L) return false
        if (thread.isPttDndEnabledFor(currentUserId) ||
            DirectMessageNotificationPrefs.isLockScreenDndEnabled(appContext) ||
            _isLockScreenDndEnabled.value
        ) {
            return false
        }
        if (_isAllPttPausedForVoiceCall.value || PrivateVoiceCallSessionManager.hasAnyActiveSession()) {
            return false
        }
        if (!UsageQuotaManager.canUsePttLive().first) return false

        val hasMicPermission = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMicPermission) return false

        if (isThreadActiveOrConnected(tid)) {
            markUserOptedInPttForThread(tid)
            if (!thread.isPttEnabledFor(currentUserId)) {
                enablePttLiveInThreadFirestore(
                    appContext = appContext,
                    threadId = tid,
                    uid = currentUserId,
                    reSignalIfAlreadyEnabled = false
                )
            }
            return true
        }

        // Do not hijack another active call/video/room/PTT session in the background.
        if (detectActiveSessionConflictForAlwaysPtt(tid, currentUserId) != null) {
            return false
        }

        val peerTitle = thread.displayTitle(currentUserId).ifBlank { "Private Chat" }
        val displayName = cachedMyDisplayName.ifBlank {
            thread.participantNamesById[currentUserId]?.takeIf { it.isNotBlank() }
                ?: Firebase.auth.currentUser?.displayName.orEmpty().ifBlank { "Member" }
        }
        val otherActiveCount = thread.participantIds
            .asSequence()
            .filter { it.isNotBlank() && it != currentUserId }
            .count { otherId ->
                thread.pttEnabledUserIds.contains(otherId) ||
                    thread.pttListenOnlyUserIds.contains(otherId)
            }
            .coerceAtLeast(1)

        clearVolumeDownVttTarget()
        clearVolumeDownVoiceNoteTarget()
        _pendingDisablePttThreadIds.value = _pendingDisablePttThreadIds.value - tid
        _isListenOnlyMode.value = false
        _activeThreadSenderSelfVttOn.value = false
        if (_isPttVoiceToTextEnabled.value) {
            _isPttVoiceToTextEnabled.value = false
            DirectMessageNotificationPrefs.setPttVoiceToTextEnabled(appContext, false)
        }
        threadPttPolicyById[tid] = ThreadPttPolicy(
            senderSelfVttOn = false,
            hasAnyLiveListener = true,
            anyNeedsVtt = thread.areAllOtherParticipantsInDnd(currentUserId),
            allOthersInDnd = thread.areAllOtherParticipantsInDnd(currentUserId),
            myDndActive = false,
            myListenOnlyOn = false,
            myPttEnabled = true,
            otherActivePttCount = otherActiveCount
        )
        markThreadConnectGraceWindow(tid)
        markUserOptedInPttForThread(tid)
        enablePttLiveInThreadFirestore(
            appContext = appContext,
            threadId = tid,
            uid = currentUserId,
            reSignalIfAlreadyEnabled = false
        )
        ensureConnected(
            context = appContext,
            threadId = tid,
            peerName = peerTitle,
            myUserId = currentUserId,
            myDisplayName = displayName
        )
        _alwaysPttAutoConnectedEvents.tryEmit("Always PTT auto-connected with $peerTitle")
        Log.d(TAG, "Auto-connected Always PTT from background/lockscreen for thread $tid ($peerTitle)")
        return true
    }

    private fun enablePttLiveInThreadFirestore(
        appContext: Context,
        threadId: String,
        uid: String,
        reSignalIfAlreadyEnabled: Boolean = false
    ) {
        if (threadId.isBlank() || uid.isBlank()) return
        scope.launch(Dispatchers.IO) {
            runCatching {
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val ref = db.collection("directThreads").document(threadId)
                val snap = ref.get().await()
                val thread = snap.toObject(DirectThread::class.java) ?: return@runCatching
                if (thread.hasAnyBlock() || thread.isUserKicked(uid) || !thread.participantIds.contains(uid)) {
                    return@runCatching
                }
                if (thread.requiresAdminPttSelection() && !thread.isPttAllowedInGroup(uid, isAppAdmin = isPttSpamExemptAdmin)) {
                    return@runCatching
                }
                if (!hasStaffUnlimitedPtt()) {
                    val myThreads = db.collection("directThreads")
                        .whereArrayContains("participantIds", uid)
                        .get()
                        .await()
                        .toObjects(DirectThread::class.java)
                    val conflict = myThreads.firstOrNull { other ->
                        other.id != threadId &&
                            !other.hasAnyBlock() &&
                            !other.isUserKicked(uid) &&
                            !other.groupDisabled &&
                            (other.pttEnabledUserIds.contains(uid) || other.pttListenOnlyUserIds.contains(uid))
                    }
                    if (conflict != null) {
                        val otherTitle = conflict.displayTitle(uid).ifBlank { "another chat" }
                        _limitReachedEvents.tryEmit(
                            "You are already in a PTT session ($otherTitle). Disconnect it first — regular users can only be in 1 PTT session at a time."
                        )
                        if (isThreadActiveOrConnected(threadId)) {
                            disconnectThread(appContext, threadId)
                        }
                        return@runCatching
                    }
                }
                // Update each self-list field in a separate update to obey Firestore's strict per-field rules
                if (!thread.pttEnabledUserIds.contains(uid)) {
                    ref.update(
                        mapOf(
                            "pttEnabledUserIds" to (thread.pttEnabledUserIds + uid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else if (reSignalIfAlreadyEnabled && !thread.isOtherPttEnabled(uid)) {
                    // Re-signal peers whose DM is set to Always PTT when our UID was left stale
                    // in pttEnabledUserIds from an earlier session while no peer is connected yet.
                    val withoutMe = thread.pttEnabledUserIds.filter { it != uid }
                    runCatching {
                        ref.update(
                            mapOf(
                                "pttEnabledUserIds" to withoutMe,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                    ref.update(
                        mapOf(
                            "pttEnabledUserIds" to (withoutMe + uid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                if (thread.pttListenOnlyUserIds.contains(uid)) {
                    runCatching {
                        ref.update(
                            mapOf(
                                "pttListenOnlyUserIds" to thread.pttListenOnlyUserIds.filter { it != uid },
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
                if (thread.pttVoiceToTextUserIds.contains(uid)) {
                    runCatching {
                        ref.update(
                            mapOf(
                                "pttVoiceToTextUserIds" to thread.pttVoiceToTextUserIds.filter { it != uid },
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
                if (thread.pttDndUserIds.contains(uid) && !_isIncomingPttMutedToVtt.value) {
                    runCatching {
                        ref.update(
                            mapOf(
                                "pttDndUserIds" to thread.pttDndUserIds.filter { it != uid }
                            )
                        ).await()
                    }
                }
                val updatedThread = thread.copy(
                    pttEnabledUserIds = (thread.pttEnabledUserIds + uid).distinct(),
                    pttListenOnlyUserIds = thread.pttListenOnlyUserIds.filter { it != uid },
                    pttVoiceToTextUserIds = thread.pttVoiceToTextUserIds.filter { it != uid },
                    pttDndUserIds = if (_isIncomingPttMutedToVtt.value) {
                        (thread.pttDndUserIds + uid).distinct()
                    } else {
                        thread.pttDndUserIds.filter { it != uid }
                    }
                )
                syncActiveThreadPttFlags(appContext, updatedThread, uid)
                _pendingDisablePttThreadIds.value = _pendingDisablePttThreadIds.value - threadId
            }.onFailure { err ->
                Log.w(TAG, "Failed enabling PTT Live in Firestore for thread $threadId", err)
            }
        }
    }

    fun disconnect(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            disconnectAllSecondaryConnectionsInternal()
            disconnectInternal(appContext, stopService = true, allowLockScreenStandby = true)
        }
    }

    /**
     * Disconnects ONLY [threadId]. For Admins & Staff with multiple concurrent PTT sessions,
     * remaining sessions stay live (promoting the next secondary session to primary if the
     * primary was disconnected).
     */
    fun disconnectThread(context: Context, threadId: String) {
        if (threadId.isBlank()) return
        val appContext = context.applicationContext
        clearUserOptedInPttForThread(threadId)
        hadOtherPttParticipantByThreadId.remove(threadId)
        soloAutoEndTriggeredThreadIds.remove(threadId)
        scope.launch {
            pttConnectMutex.withLock {
                if (secondaryConnections.containsKey(threadId)) {
                    disconnectSecondaryConnectionInternal(threadId)
                    refreshActivePttSessionsState()
                    return@withLock
                }
                if (_activeThreadId.value == threadId) {
                    val nextSecondaryId = secondaryConnections.keys.firstOrNull { it != threadId }
                    if (nextSecondaryId != null) {
                        disconnectInternal(
                            appContext = appContext,
                            stopService = false,
                            allowLockScreenStandby = false,
                            keepSecondarySessions = true
                        )
                        promoteSecondaryToPrimaryLocked(appContext, nextSecondaryId)
                    } else {
                        disconnectInternal(appContext, stopService = true, allowLockScreenStandby = true)
                    }
                } else {
                    refreshActivePttSessionsState()
                }
            }
        }
    }

    /**
     * Immediately cuts off an active or stuck PTT transmission on this device and resets
     * Android AudioManager focus cleanly without tearing down the user's standby session.
     */
    fun forceReleaseMicFocus(
        context: Context,
        threadId: String? = null,
        actorName: String = "Staff"
    ) {
        val appContext = context.applicationContext
        scope.launch {
            val activeTid = _activeThreadId.value
            if (!threadId.isNullOrBlank() && !activeTid.isNullOrBlank() && activeTid != threadId) {
                return@launch
            }
            val wasTx = _isTransmitting.value || _isVoiceToTextOnlyTransmitting.value
            transmitLimitJob?.cancel()
            transmitLimitJob = null
            cancelPttClipCapture()
            cancelPttSpeechCapture()
            _isTransmitting.value = false
            _transmittingElapsedSec.value = 0
            _isVoiceToTextOnlyTransmitting.value = false
            _vttTargetThreadId.value = null
            _isVttFinalizing.value = false
            runCatching { liveKitManager?.setMicEnabled(false) }
            if (!activeTid.isNullOrBlank()) {
                onTransmittingStateChanged?.invoke(activeTid, false)
                if (groupAdminThreadId == activeTid) {
                    updateGroupAdminTalkingInFirestore(appContext, activeTid, false)
                }
            }
            resetAndroidAudioFocus(appContext)
            if (PrivateCallForegroundService.isPttMode && !activeTid.isNullOrBlank()) {
                PrivateCallForegroundService.startPtt(
                    context = appContext,
                    threadId = activeTid,
                    peerName = _activePeerName.value,
                    isTransmitting = false,
                    showFloatingOverlay = DirectMessageNotificationPrefs.isFloatingPttEnabled(appContext)
                )
            }
            VoxPttWidgetProvider.requestUpdate(appContext)
            if (wasTx) {
                val by = actorName.trim().ifBlank { "Staff" }
                _limitReachedEvents.tryEmit("🎙️ Mic force-released by $by — audio focus reset.")
            }
        }
    }

    /**
     * Releases any lingering Android AudioManager communication/SCO focus so stuck audio
     * routes reset cleanly and can reconnect without distortion or lockups.
     */
    fun resetAndroidAudioFocus(appContext: Context) {
        runCatching {
            val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                ?: return@runCatching
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(null)
            if (audioManager.mode != AudioManager.MODE_NORMAL) {
                audioManager.mode = AudioManager.MODE_NORMAL
            }
        }.onFailure { err ->
            Log.w(TAG, "Unable to reset AudioManager focus cleanly", err)
        }
    }

    /**
     * Immediately tears down all local PTT connections (LiveKit audio, speech capture,
     * paused-call snapshots, and foreground service) during full app shutdown without
     * restarting the lock-screen standby foreground service.
     */
    /**
     * Starts an invisible, strictly read-only LiveKit audio listen-in session for the App Owner
     * on `"dm_<threadId>"` using an audit identity, never enabling the microphone and making zero Firestore writes.
     */
    fun startOwnerInvisiblePttListenIn(
        context: Context,
        threadId: String,
        title: String,
        ownerUserId: String
    ) {
        val appContext = context.applicationContext
        val cleanThreadId = threadId.trim()
        val cleanOwnerUid = ownerUserId.trim()
        if (cleanThreadId.isBlank() || cleanOwnerUid.isBlank()) return
        val cleanTitle = title.trim().ifBlank { "PTT Live Session" }
        scope.launch {
            stopOwnerInvisiblePttListenInInternal()
            // Avoid dual LiveKit AudioSwitchHandler contention if the owner has their own personal PTT open
            if (_activeThreadId.value != null && _activeThreadId.value != cleanThreadId) {
                disconnectInternal(appContext, stopService = true, allowLockScreenStandby = false)
            }
            _ownerInvisibleMonitorState.value = OwnerInvisiblePttMonitorState(
                threadId = cleanThreadId,
                title = cleanTitle,
                isConnecting = true,
                isConnected = false,
                isMuted = false
            )
            AudioOutputRouteManager.ensureInitialized(appContext)
            val route = AudioOutputRouteManager.currentRoute.value
            val monitorManager = LiveKitRoomManager(
                appContext = appContext,
                forceLoudspeaker = (route == AudioOutputRoute.SPEAKER)
            )
            monitorManager.setAudioOutputRoute(route)
            monitorManager.setRemoteAudioVolumeGain(1.0)
            monitorManager.setRemoteAudioMuted(false)
            ownerMonitorManager = monitorManager

            ownerMonitorSpeakerJob?.cancel()
            ownerMonitorSpeakerJob = scope.launch {
                monitorManager.remoteActiveSpeakerName.collect { speaker ->
                    val cur = _ownerInvisibleMonitorState.value ?: return@collect
                    if (cur.threadId == cleanThreadId) {
                        _ownerInvisibleMonitorState.value = cur.copy(
                            activeSpeakerName = speaker?.takeIf { it.isNotBlank() }
                        )
                    }
                }
            }

            ownerMonitorConnectedJob?.cancel()
            ownerMonitorConnectedJob = scope.launch {
                monitorManager.isConnected.collect { connected ->
                    val cur = _ownerInvisibleMonitorState.value ?: return@collect
                    if (cur.threadId == cleanThreadId) {
                        _ownerInvisibleMonitorState.value = cur.copy(
                            isConnected = connected,
                            isConnecting = if (connected) false else cur.isConnecting
                        )
                    }
                }
            }

            val auditIdentity = "vox_owner_audit_${cleanOwnerUid.take(12)}_${System.currentTimeMillis() % 10000L}"
            val result = monitorManager.connectToRoom(
                roomName = "dm_$cleanThreadId",
                participantIdentity = auditIdentity,
                participantName = ""
            )
            if (ownerMonitorManager !== monitorManager) return@launch
            result.onSuccess {
                runCatching { monitorManager.setMicEnabled(false) }
                monitorManager.setAudioOutputRoute(AudioOutputRouteManager.currentRoute.value)
                monitorManager.setRemoteAudioMuted(_ownerInvisibleMonitorState.value?.isMuted == true)
                val cur = _ownerInvisibleMonitorState.value
                if (cur != null && cur.threadId == cleanThreadId) {
                    _ownerInvisibleMonitorState.value = cur.copy(
                        isConnecting = false,
                        isConnected = true,
                        errorMessage = null
                    )
                }
            }.onFailure { err ->
                Log.w(TAG, "Owner invisible PTT listen-in failed for $cleanThreadId", err)
                val errorText = err.message ?: "Could not connect invisible audio monitor."
                stopOwnerInvisiblePttListenInInternal()
                _limitReachedEvents.tryEmit(errorText)
            }
        }
    }

    fun setOwnerInvisiblePttMonitorMuted(muted: Boolean) {
        val cur = _ownerInvisibleMonitorState.value ?: return
        _ownerInvisibleMonitorState.value = cur.copy(isMuted = muted)
        ownerMonitorManager?.setRemoteAudioMuted(muted)
    }

    fun toggleOwnerInvisiblePttMonitorMute() {
        val cur = _ownerInvisibleMonitorState.value ?: return
        setOwnerInvisiblePttMonitorMuted(!cur.isMuted)
    }

    fun stopOwnerInvisiblePttListenIn() {
        scope.launch {
            stopOwnerInvisiblePttListenInInternal()
        }
    }

    private fun stopOwnerInvisiblePttListenInInternal() {
        ownerMonitorSpeakerJob?.cancel()
        ownerMonitorSpeakerJob = null
        ownerMonitorConnectedJob?.cancel()
        ownerMonitorConnectedJob = null
        val manager = ownerMonitorManager
        ownerMonitorManager = null
        runCatching { manager?.disconnect() }
        _ownerInvisibleMonitorState.value = null
    }

    fun disconnectAllForAppClose(context: Context) {
        val appContext = context.applicationContext
        pausedPttSnapshots = emptyList()
        clearAllUserOptedInPttThreads()
        _isAllPttPausedForVoiceCall.value = false
        _suppressedForCallThreadId.value = null
        stopOwnerInvisiblePttListenInInternal()
        disconnectAllSecondaryConnectionsInternal()
        disconnectInternal(appContext, stopService = true, allowLockScreenStandby = false)
    }

    private fun disconnectInternal(
        appContext: Context,
        stopService: Boolean,
        allowLockScreenStandby: Boolean = true,
        keepSecondarySessions: Boolean = false
    ) {
        if (!keepSecondarySessions) {
            disconnectAllSecondaryConnectionsInternal()
        }
        transmitLimitJob?.cancel()
        transmitLimitJob = null
        speakerCollectorJob?.cancel()
        speakerCollectorJob = null
        connectedCollectorJob?.cancel()
        connectedCollectorJob = null
        reconnectingCollectorJob?.cancel()
        reconnectingCollectorJob = null
        pttReconnectTimeoutJob?.cancel()
        pttReconnectTimeoutJob = null
        remoteParticipantCollectorJob?.cancel()
        remoteParticipantCollectorJob = null
        soloDisconnectGraceJob?.cancel()
        soloDisconnectGraceJob = null
        activeSessionHadOtherParticipant = false
        val prevThread = _activeThreadId.value
        if (!keepSecondarySessions) {
            hadOtherPttParticipantByThreadId.clear()
            soloAutoEndTriggeredThreadIds.clear()
        } else if (!prevThread.isNullOrBlank()) {
            hadOtherPttParticipantByThreadId.remove(prevThread)
            soloAutoEndTriggeredThreadIds.remove(prevThread)
        }
        val manager = liveKitManager
        liveKitManager = null
        runCatching { manager?.disconnect() }
        val wasTx = _isTransmitting.value
        _isTransmitting.value = false
        _transmittingElapsedSec.value = 0
        if (wasTx && !prevThread.isNullOrBlank()) {
            onTransmittingStateChanged?.invoke(prevThread, false)
            if (groupAdminThreadId == prevThread) {
                updateGroupAdminTalkingInFirestore(appContext, prevThread, false)
            }
        }
        cancelPttClipCapture()
        cancelPttSpeechCapture()
        resetAndroidAudioFocus(appContext)
        UsageQuotaManager.flushNow()
        _isConnected.value = false
        _isConnecting.value = false
        _isReconnectingAudio.value = false
        connectingThreadId = null
        _isListenOnlyMode.value = false
        _isVoiceToTextOnlyTransmitting.value = false
        _vttTargetThreadId.value = null
        _isVttFinalizing.value = false
        _activeThreadHasLiveListener.value = false
        _activeThreadSenderSelfVttOn.value = false
        _isBlockedByGroupAdminTalking.value = false
        _threadRequiresVoiceToText.value = false
        _threadDndActiveForMe.value = false
        allOtherRecipientsInDnd = false
        _remoteSpeakingName.value = null
        _remoteSpeakingUserId.value = null
        _remoteSpeakingTier.value = StaffTier.USER
        _activeThreadIsGroup.value = false
        if (!_isAllPttPausedForVoiceCall.value && !prevThread.isNullOrBlank()) {
            clearUserOptedInPttForThread(prevThread)
        }
        _activeThreadId.value = null
        _activePeerName.value = ""
        _isSoloInActivePttSession.value = false
        _floatingButtonDockedThreadId.value = null
        _pendingFloatingClosePrompt.value = null
        val keepLockScreenStandby = allowLockScreenStandby &&
            DirectMessageNotificationPrefs.isLockScreenPttEnabled(appContext) &&
            Firebase.auth.currentUser != null &&
            !_isAllPttPausedForVoiceCall.value &&
            (ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED || Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
        if (stopService && PrivateCallForegroundService.isPttMode) {
            if (keepLockScreenStandby) {
                PrivateCallForegroundService.hideFloatingPttOverlay(appContext)
                PrivateCallForegroundService.startPtt(
                    context = appContext,
                    threadId = "",
                    peerName = "",
                    isTransmitting = false,
                    showFloatingOverlay = false
                )
            } else {
                PrivateCallForegroundService.stop(appContext)
            }
        } else if (stopService && PrivateCallForegroundService.activeThreadId == prevThread) {
            PrivateCallForegroundService.stop(appContext)
        }
        refreshActivePttSessionsState()
        VoxPttWidgetProvider.requestUpdate(appContext)
    }
}
