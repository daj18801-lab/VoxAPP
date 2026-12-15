package com.example.media

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.util.Base64
import android.util.Log
import com.example.R
import com.example.data.DirectMessage
import com.example.data.DirectThread
import com.example.notifications.DirectMessageNotificationPrefs
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Result returned when toggling per-DM Voice Note Auto-Play so the UI can inform the user
 * if the Master Auto-Play switch was automatically turned on.
 */
data class ThreadAutoPlayToggleResult(
    val threadEnabled: Boolean,
    val masterWasAutoEnabled: Boolean
)

/**
 * Dedicated two-level Voice Note Auto-Play manager for VOX.
 *
 * - Level 1 (Master Switch): Synced persisted StateFlow shared between the Chats tab and
 *   the VOX Lockscreen. Defaults to OFF; when OFF, no voice notes auto-play anywhere.
 * - Level 2 (Per-DM Selection): Persisted per-user set of DM thread IDs. Defaults to OFF
 *   for every DM. Auto-play ONLY triggers when BOTH Master and the specific DM are ON.
 * - New-Only Rule: Only voice notes created after both toggles were enabled (and after the
 *   current session baseline) are eligible. Older unread history is never auto-played.
 * - FIFO Queue: Back-to-back incoming voice notes from enabled DMs play sequentially without
 *   overlapping and are marked as heard/listened via [PttReplayPrefs] upon completion.
 * - Conflict Guards & Audio Focus: Never interrupts active PTT transmit/hold (screen, Vol-,
 *   or BLE/HID), active LiveKit calls, active Live Rooms, DND, or PTT Silent Mode. Requests
 *   transient audio focus (`AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK`), honors the active output
 *   route ([AudioOutputRouteManager]), and releases focus immediately on completion or interrupt.
 */
object VoiceNoteAutoPlayManager {

    private const val TAG = "VoiceNoteAutoPlay"
    private const val PREFS_NAME = "vox_voice_note_autoplay_prefs"
    private const val KEY_LAST_UID = "last_active_uid"
    private const val KEY_MASTER_PREFIX = "master_enabled_"
    private const val KEY_THREADS_PREFIX = "enabled_threads_"
    private const val MAX_PROCESSED_IDS = 500
    private const val CLOCK_SKEW_GRACE_MS = 2_500L
    private const val DEFERRED_STALE_MS = 45_000L

    private data class QueuedVoiceNote(
        val threadId: String,
        val messageId: String,
        val senderId: String,
        val senderName: String,
        val audioBase64: String,
        val durationSec: Long,
        val enqueuedAtMillis: Long
    )

    private enum class ConflictState {
        CLEAR,
        DEFER_PTT_ACTIVE,
        BLOCK_HARD
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val queueLock = Any()
    private val playbackQueue = ArrayDeque<QueuedVoiceNote>()
    private val processedMessageIds = LinkedHashSet<String>()
    private val fetchingThreadIds = ConcurrentHashMap.newKeySet<String>()
    private val threadEnabledAtMillis = ConcurrentHashMap<String, Long>()
    private val observerStarted = AtomicBoolean(false)

    @Volatile
    private var appContextRef: Context? = null

    @Volatile
    private var loadedUserId: String = ""

    @Volatile
    private var processBaselineMillis: Long = System.currentTimeMillis()

    @Volatile
    private var masterEnabledAtMillis: Long = System.currentTimeMillis()

    @Volatile
    private var activePlayer: MediaPlayer? = null

    @Volatile
    private var activeTempFile: File? = null

    @Volatile
    private var activePlayingNote: QueuedVoiceNote? = null

    @Volatile
    private var activeFocusRequest: AudioFocusRequest? = null

    @Volatile
    private var resumeDeferredJob: Job? = null

    private val _isMasterEnabled = MutableStateFlow(false)
    val isMasterEnabled: StateFlow<Boolean> = _isMasterEnabled.asStateFlow()

    private val _enabledThreadIds = MutableStateFlow<Set<String>>(emptySet())
    val enabledThreadIds: StateFlow<Set<String>> = _enabledThreadIds.asStateFlow()

    private val _playingMessageId = MutableStateFlow<String?>(null)
    val playingMessageId: StateFlow<String?> = _playingMessageId.asStateFlow()

    private val _playingThreadId = MutableStateFlow<String?>(null)
    val playingThreadId: StateFlow<String?> = _playingThreadId.asStateFlow()

    private val _playingSenderName = MutableStateFlow<String?>(null)
    val playingSenderName: StateFlow<String?> = _playingSenderName.asStateFlow()

    private val _queuedCount = MutableStateFlow(0)
    val queuedCount: StateFlow<Int> = _queuedCount.asStateFlow()

    private val _isUserDndEnabled = MutableStateFlow(false)
    private val _isUiRecordingVoiceNote = MutableStateFlow(false)

    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                Log.d(TAG, "Audio focus lost ($focusChange) — stopping auto-play immediately")
                stopPlaybackAndClearQueue(clearQueue = false)
            }
        }
    }

    /**
     * Loads persisted Master and per-DM preferences for the signed-in user.
     * Both default to OFF on first run. Also seeds current session timestamps so
     * pre-existing unread voice notes are never auto-played on login or app launch.
     */
    fun loadForUser(context: Context, userId: String) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        ensureConflictObserverStarted(appCtx)
        AudioOutputRouteManager.ensureInitialized(appCtx)

        val safeUid = resolveEffectiveUserId(appCtx, userId)
        if (safeUid.isBlank()) {
            resetInMemoryState()
            return
        }
        val isSwitchingUser = loadedUserId.isNotBlank() && loadedUserId != safeUid
        if (loadedUserId == safeUid) return

        if (isSwitchingUser) {
            stopPlaybackAndClearQueue(clearQueue = true)
            synchronized(queueLock) {
                processedMessageIds.clear()
            }
            threadEnabledAtMillis.clear()
        }

        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_LAST_UID, safeUid).apply()

        val savedMaster = prefs.getBoolean("$KEY_MASTER_PREFIX$safeUid", false)
        val savedThreads = prefs.getStringSet("$KEY_THREADS_PREFIX$safeUid", emptySet())
            .orEmpty()
            .filter { it.isNotBlank() }
            .toSet()

        val now = System.currentTimeMillis()
        loadedUserId = safeUid
        processBaselineMillis = now
        masterEnabledAtMillis = now
        threadEnabledAtMillis.clear()
        savedThreads.forEach { tid -> threadEnabledAtMillis[tid] = now }

        _isMasterEnabled.value = savedMaster
        _enabledThreadIds.value = savedThreads
    }

    /**
     * Ensures state is loaded even when invoked from lockscreen or background monitors.
     */
    fun ensureLoaded(context: Context, explicitUserId: String = "") {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        val uid = resolveEffectiveUserId(appCtx, explicitUserId)
        if (uid.isNotBlank() && loadedUserId != uid) {
            loadForUser(appCtx, uid)
        } else {
            ensureConflictObserverStarted(appCtx)
            AudioOutputRouteManager.ensureInitialized(appCtx)
        }
    }

    fun clearSession() {
        stopPlaybackAndClearQueue(clearQueue = true)
        resetInMemoryState()
    }

    private fun resetInMemoryState() {
        loadedUserId = ""
        _isMasterEnabled.value = false
        _enabledThreadIds.value = emptySet()
        threadEnabledAtMillis.clear()
        synchronized(queueLock) {
            playbackQueue.clear()
            processedMessageIds.clear()
            _queuedCount.value = 0
        }
    }

    fun setUserDndEnabled(enabled: Boolean) {
        if (_isUserDndEnabled.value != enabled) {
            _isUserDndEnabled.value = enabled
            if (enabled) {
                stopPlaybackAndClearQueue(clearQueue = true)
            }
        }
    }

    fun setUiRecordingVoiceNote(recording: Boolean) {
        if (_isUiRecordingVoiceNote.value != recording) {
            _isUiRecordingVoiceNote.value = recording
            if (recording) {
                stopPlaybackAndClearQueue(clearQueue = false)
            }
        }
    }

    /**
     * Toggles the synced app-level Master Auto-Play switch (shared by Chats tab & Lockscreen).
     */
    fun setMasterEnabled(context: Context, enabled: Boolean, userId: String = "") {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        val safeUid = resolveEffectiveUserId(appCtx, userId)
        ensureLoaded(appCtx, safeUid)

        val now = System.currentTimeMillis()
        if (enabled) {
            masterEnabledAtMillis = now
        }
        _isMasterEnabled.value = enabled
        if (safeUid.isNotBlank()) {
            appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LAST_UID, safeUid)
                .putBoolean("$KEY_MASTER_PREFIX$safeUid", enabled)
                .apply()
        }
        if (!enabled) {
            stopPlaybackAndClearQueue(clearQueue = true)
        }
    }

    fun toggleMasterEnabled(context: Context, userId: String = ""): Boolean {
        ensureLoaded(context, userId)
        val next = !_isMasterEnabled.value
        setMasterEnabled(context, next, userId)
        return next
    }

    /**
     * Toggles Auto-Play Voice Notes for a specific DM thread.
     * If enabling a DM while Master Auto-Play is OFF, Master Auto-Play is turned ON automatically
     * and [ThreadAutoPlayToggleResult.masterWasAutoEnabled] is returned as `true`.
     */
    fun setThreadAutoPlayEnabled(
        context: Context,
        userId: String,
        threadId: String,
        enabled: Boolean
    ): ThreadAutoPlayToggleResult {
        if (threadId.isBlank()) {
            return ThreadAutoPlayToggleResult(threadEnabled = false, masterWasAutoEnabled = false)
        }
        val appCtx = context.applicationContext
        appContextRef = appCtx
        val safeUid = resolveEffectiveUserId(appCtx, userId)
        ensureLoaded(appCtx, safeUid)

        val now = System.currentTimeMillis()
        val updated = _enabledThreadIds.value.toMutableSet()
        var masterAutoEnabled = false

        if (enabled) {
            updated.add(threadId)
            threadEnabledAtMillis[threadId] = now
            if (!_isMasterEnabled.value) {
                masterAutoEnabled = true
                masterEnabledAtMillis = now
                _isMasterEnabled.value = true
                if (safeUid.isNotBlank()) {
                    appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        .edit()
                        .putBoolean("$KEY_MASTER_PREFIX$safeUid", true)
                        .apply()
                }
            }
        } else {
            updated.remove(threadId)
            threadEnabledAtMillis.remove(threadId)
            purgeThreadFromQueue(threadId)
        }

        _enabledThreadIds.value = updated
        if (safeUid.isNotBlank()) {
            appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LAST_UID, safeUid)
                .putStringSet("$KEY_THREADS_PREFIX$safeUid", updated)
                .apply()
        }
        return ThreadAutoPlayToggleResult(
            threadEnabled = enabled,
            masterWasAutoEnabled = masterAutoEnabled
        )
    }

    fun isThreadAutoPlayEnabled(threadId: String): Boolean =
        threadId.isNotBlank() && threadId in _enabledThreadIds.value

    /**
     * Stops any currently auto-playing voice note (e.g., when the user taps manual playback
     * on a voice note bubble or dismisses playback).
     */
    fun stopCurrentPlayback(clearQueue: Boolean = false) {
        stopPlaybackAndClearQueue(clearQueue = clearQueue)
    }

    /**
     * Called by [com.example.notifications.DirectMessageNotificationMonitor] when a live
     * `directThreads` document update arrives AFTER the initial baseline snapshot.
     * Fetches the newest voice note message(s) for eligible DMs and enqueues them FIFO.
     */
    fun onIncomingThreadUpdate(
        context: Context,
        currentUserId: String,
        thread: DirectThread
    ) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        ensureLoaded(appCtx, currentUserId)

        if (!_isMasterEnabled.value) return
        if (thread.id.isBlank() || thread.id !in _enabledThreadIds.value) return
        if (thread.voxOfficial || thread.hasAnyBlock() || thread.isUserKicked(currentUserId)) return
        if (thread.lastMessageSenderId.isBlank() || thread.lastMessageSenderId == currentUserId) return

        val preview = thread.lastMessageText.trim()
        if (!looksLikeVoiceNotePreview(preview)) return

        val conflict = evaluateConflictState(appCtx)
        if (conflict == ConflictState.BLOCK_HARD) return

        // Avoid overlapping fetches for the same thread; re-check happens if a newer update lands.
        if (!fetchingThreadIds.add(thread.id)) return

        val eligibleSince = effectiveEligibleSinceMillis(thread.id)
        val threadUpdatedMs = thread.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
        if (threadUpdatedMs > 0L && threadUpdatedMs < (eligibleSince - CLOCK_SKEW_GRACE_MS)) {
            fetchingThreadIds.remove(thread.id)
            return
        }

        scope.launch {
            try {
                val dbId = appCtx.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                val snap = db.collection("directThreads")
                    .document(thread.id)
                    .collection("messages")
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(5)
                    .get()
                    .await()

                val candidates = snap.documents
                    .mapNotNull { doc ->
                        runCatching { doc.toObject(DirectMessage::class.java) }.getOrNull()
                    }
                    .asReversed() // Chronological FIFO order

                for (msg in candidates) {
                    enqueueDirectMessageIfEligible(
                        context = appCtx,
                        currentUserId = currentUserId,
                        threadId = thread.id,
                        message = msg
                    )
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed fetching latest voice note for auto-play in thread ${thread.id}", e)
            } finally {
                fetchingThreadIds.remove(thread.id)
            }
        }
    }

    /**
     * Called directly when a live incoming [DirectMessage] is observed (e.g. while the DM is open
     * or from our Firestore fetch). Deduplicated by `message.id` so back-to-back or dual-observed
     * messages never double-play.
     */
    fun enqueueDirectMessageIfEligible(
        context: Context,
        currentUserId: String,
        threadId: String,
        message: DirectMessage
    ) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        ensureLoaded(appCtx, currentUserId)

        if (!_isMasterEnabled.value) return
        if (threadId.isBlank() || threadId !in _enabledThreadIds.value) return
        if (message.id.isBlank()) return
        if (!message.hasVoiceNote()) return
        if (message.senderId.isBlank() || message.senderId == currentUserId) return
        if (message.isHiddenFor(currentUserId)) return

        val eligibleSince = effectiveEligibleSinceMillis(threadId)
        val createdMs = message.createdAt?.toDate()?.time ?: System.currentTimeMillis()
        if (createdMs < (eligibleSince - CLOCK_SKEW_GRACE_MS)) {
            return
        }

        val alreadyHeard = PttReplayPrefs.heardClipIdsFlow(appCtx, currentUserId).value.contains(message.id)
        if (alreadyHeard) return

        val conflict = evaluateConflictState(appCtx)
        if (conflict == ConflictState.BLOCK_HARD) return

        val item = QueuedVoiceNote(
            threadId = threadId,
            messageId = message.id,
            senderId = message.senderId,
            senderName = message.senderName.ifBlank { "Contact" },
            audioBase64 = message.audioBase64,
            durationSec = message.audioDurationSec.coerceAtLeast(1L),
            enqueuedAtMillis = System.currentTimeMillis()
        )

        var shouldKickPlayback = false
        synchronized(queueLock) {
            if (message.id in processedMessageIds) return
            rememberProcessedIdLocked(message.id)
            playbackQueue.addLast(item)
            _queuedCount.value = playbackQueue.size
            shouldKickPlayback = (activePlayingNote == null)
        }

        if (shouldKickPlayback && conflict == ConflictState.CLEAR) {
            scope.launch { playNextInQueueIfReady(appCtx) }
        }
    }

    private fun looksLikeVoiceNotePreview(preview: String): Boolean {
        if (preview.isBlank()) return false
        return preview.startsWith("🎤") ||
            preview.startsWith("🎙️ PTT clip") ||
            preview.startsWith("🎙 PTT clip") ||
            preview.startsWith("Voice note", ignoreCase = true)
    }

    private fun effectiveEligibleSinceMillis(threadId: String): Long {
        val threadSince = threadEnabledAtMillis[threadId] ?: processBaselineMillis
        return maxOf(processBaselineMillis, masterEnabledAtMillis, threadSince)
    }

    private fun rememberProcessedIdLocked(messageId: String) {
        processedMessageIds.add(messageId)
        while (processedMessageIds.size > MAX_PROCESSED_IDS) {
            val first = processedMessageIds.firstOrNull() ?: break
            processedMessageIds.remove(first)
        }
    }

    private fun purgeThreadFromQueue(threadId: String) {
        var stopCurrent = false
        synchronized(queueLock) {
            val iter = playbackQueue.iterator()
            while (iter.hasNext()) {
                if (iter.next().threadId == threadId) {
                    iter.remove()
                }
            }
            _queuedCount.value = playbackQueue.size
            if (activePlayingNote?.threadId == threadId) {
                stopCurrent = true
            }
        }
        if (stopCurrent) {
            stopCurrentOnlyAndAdvance()
        }
    }

    private fun evaluateConflictState(context: Context): ConflictState {
        // Hard blocks: DND, PTT Silent Mode, active LiveKit Voice/Video Call, active Live Room, Phone Call
        val dndActive = _isUserDndEnabled.value ||
            LivePttSessionManager.isLockScreenDndEnabled.value ||
            LivePttSessionManager.threadDndActiveForMe.value ||
            DirectMessageNotificationPrefs.isLockScreenDndEnabled(context)
        if (dndActive) return ConflictState.BLOCK_HARD

        val silentModeActive = LivePttSessionManager.isPttSilentMode.value ||
            DirectMessageNotificationPrefs.isPttSilentModeEnabled(context)
        if (silentModeActive) return ConflictState.BLOCK_HARD

        val voiceCallActive = PrivateVoiceCallSessionManager.isVoiceCallActive.value ||
            PrivateVoiceCallSessionManager.isConnected.value ||
            PrivateVoiceCallSessionManager.isConnecting.value ||
            PrivateVoiceCallSessionManager.isMicActive.value ||
            PrivateVoiceCallSessionManager.isCamActive.value ||
            PrivateVoiceCallSessionManager.hasAnyActiveSession()
        if (voiceCallActive) return ConflictState.BLOCK_HARD

        val roomSession = ActiveRoomSessionManager.activeSession.value
        val liveRoomAudioActive = ActiveRoomSessionManager.isConnected.value ||
            (roomSession != null && (!roomSession.isRoomAudioMuted || roomSession.isMicActive))
        if (liveRoomAudioActive) return ConflictState.BLOCK_HARD

        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (am != null) {
            val mode = am.mode
            if (mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_RINGTONE) {
                return ConflictState.BLOCK_HARD
            }
        }

        // Transient defer: user is actively holding/transmitting PTT (screen, Vol-, BLE/HID)
        // or recording a voice note.
        val pttOrMicBusy = LivePttSessionManager.isTransmitting.value ||
            LivePttSessionManager.isRecordingVolVoiceNote.value ||
            LivePttSessionManager.isSpeechCaptureActive() ||
            LivePttSessionManager.isForegroundKeyVolumeDownHeld ||
            _isUiRecordingVoiceNote.value
        if (pttOrMicBusy) return ConflictState.DEFER_PTT_ACTIVE

        return ConflictState.CLEAR
    }

    private fun ensureConflictObserverStarted(appContext: Context) {
        if (!observerStarted.compareAndSet(false, true)) return
        scope.launch {
            val pttBusyFlow = combine(
                LivePttSessionManager.isTransmitting,
                LivePttSessionManager.isRecordingVolVoiceNote,
                _isUiRecordingVoiceNote
            ) { transmitting, recVolVn, uiRecVn ->
                transmitting || recVolVn || uiRecVn
            }

            val hardBlockFlow = combine(
                LivePttSessionManager.isPttSilentMode,
                LivePttSessionManager.isLockScreenDndEnabled,
                LivePttSessionManager.threadDndActiveForMe,
                _isUserDndEnabled,
                PrivateVoiceCallSessionManager.isVoiceCallActive
            ) { silent, lockDnd, threadDnd, profileDnd, voiceCall ->
                silent || lockDnd || threadDnd || profileDnd || voiceCall
            }

            val roomOrCallFlow = combine(
                PrivateVoiceCallSessionManager.isConnected,
                ActiveRoomSessionManager.isConnected,
                ActiveRoomSessionManager.activeSession
            ) { callConn, roomConn, roomSession ->
                callConn || roomConn || (roomSession != null && (!roomSession.isRoomAudioMuted || roomSession.isMicActive))
            }

            combine(pttBusyFlow, hardBlockFlow, roomOrCallFlow) { pttBusy, hardA, hardB ->
                when {
                    hardA || hardB -> ConflictState.BLOCK_HARD
                    pttBusy -> ConflictState.DEFER_PTT_ACTIVE
                    else -> ConflictState.CLEAR
                }
            }.collect { state ->
                when (state) {
                    ConflictState.BLOCK_HARD -> {
                        resumeDeferredJob?.cancel()
                        stopPlaybackAndClearQueue(clearQueue = true)
                    }
                    ConflictState.DEFER_PTT_ACTIVE -> {
                        resumeDeferredJob?.cancel()
                        // Immediately stop active playback and release audio focus without interrupting PTT
                        stopPlaybackAndClearQueue(clearQueue = false)
                    }
                    ConflictState.CLEAR -> {
                        val hasQueued = synchronized(queueLock) {
                            playbackQueue.isNotEmpty() && activePlayingNote == null
                        }
                        if (hasQueued && _isMasterEnabled.value) {
                            resumeDeferredJob?.cancel()
                            resumeDeferredJob = scope.launch {
                                // Brief settle window after PTT release before resuming deferred voice notes
                                delay(750L)
                                val ctx = appContextRef ?: appContext
                                if (evaluateConflictState(ctx) == ConflictState.CLEAR) {
                                    playNextInQueueIfReady(ctx)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun playNextInQueueIfReady(context: Context) {
        val appCtx = context.applicationContext
        if (!_isMasterEnabled.value) {
            stopPlaybackAndClearQueue(clearQueue = true)
            return
        }

        val conflict = evaluateConflictState(appCtx)
        when (conflict) {
            ConflictState.BLOCK_HARD -> {
                stopPlaybackAndClearQueue(clearQueue = true)
                return
            }
            ConflictState.DEFER_PTT_ACTIVE -> {
                return
            }
            ConflictState.CLEAR -> Unit
        }

        val nextNote: QueuedVoiceNote? = synchronized(queueLock) {
            if (activePlayingNote != null) return
            val now = System.currentTimeMillis()
            // Drop stale deferred notes or notes from threads that were toggled off
            while (playbackQueue.isNotEmpty()) {
                val candidate = playbackQueue.removeFirst()
                val stale = (now - candidate.enqueuedAtMillis) > DEFERRED_STALE_MS
                val stillEnabled = candidate.threadId in _enabledThreadIds.value
                if (!stale && stillEnabled) {
                    activePlayingNote = candidate
                    _queuedCount.value = playbackQueue.size
                    return@synchronized candidate
                }
            }
            _queuedCount.value = 0
            null
        }

        if (nextNote == null) {
            abandonAudioFocus(appCtx)
            return
        }

        startMediaPlayback(appCtx, nextNote)
    }

    private fun startMediaPlayback(appCtx: Context, note: QueuedVoiceNote) {
        try {
            val bytes = Base64.decode(note.audioBase64, Base64.DEFAULT)
            if (bytes.isEmpty()) {
                onPlaybackTerminated(appCtx, note, completedNaturally = false)
                return
            }

            val route = AudioOutputRouteManager.currentRoute.value
            val audioAttributes = buildAudioAttributesForRoute(route)

            if (!requestTransientAudioFocus(appCtx, audioAttributes)) {
                Log.w(TAG, "Transient audio focus denied — skipping auto-play for ${note.messageId}")
                onPlaybackTerminated(appCtx, note, completedNaturally = false)
                return
            }

            val tempFile = File(appCtx.cacheDir, "vox_autoplay_${System.currentTimeMillis()}_${note.messageId.hashCode()}.m4a")
            FileOutputStream(tempFile).use { fos -> fos.write(bytes) }

            val mp = MediaPlayer()
            mp.setAudioAttributes(audioAttributes)
            applyPreferredOutputDevice(appCtx, mp, route)
            mp.setDataSource(tempFile.absolutePath)
            mp.setOnCompletionListener {
                onPlaybackTerminated(appCtx, note, completedNaturally = true)
            }
            mp.setOnErrorListener { _, what, extra ->
                Log.w(TAG, "MediaPlayer error (what=$what, extra=$extra) for ${note.messageId}")
                onPlaybackTerminated(appCtx, note, completedNaturally = false)
                true
            }
            mp.prepare()

            // Final conflict check right before starting audio
            if (evaluateConflictState(appCtx) != ConflictState.CLEAR || !_isMasterEnabled.value) {
                runCatching { mp.release() }
                runCatching { tempFile.delete() }
                onPlaybackTerminated(appCtx, note, completedNaturally = false)
                return
            }

            activePlayer = mp
            activeTempFile = tempFile
            _playingMessageId.value = note.messageId
            _playingThreadId.value = note.threadId
            _playingSenderName.value = note.senderName
            mp.start()
        } catch (e: Exception) {
            Log.w(TAG, "Auto-play start failed for ${note.messageId}", e)
            onPlaybackTerminated(appCtx, note, completedNaturally = false)
        }
    }

    private fun onPlaybackTerminated(
        appCtx: Context,
        note: QueuedVoiceNote,
        completedNaturally: Boolean
    ) {
        releaseMediaPlayerResources()

        val wasCurrent: Boolean = synchronized(queueLock) {
            val matches = activePlayingNote?.messageId == note.messageId
            if (matches) {
                activePlayingNote = null
            }
            matches
        }
        if (wasCurrent) {
            _playingMessageId.value = null
            _playingThreadId.value = null
            _playingSenderName.value = null
        }

        if (completedNaturally) {
            val uid = resolveEffectiveUserId(appCtx, loadedUserId)
            if (uid.isNotBlank()) {
                PttReplayPrefs.markClipHeard(appCtx, uid, note.messageId)
            }
        }

        val hasMore = synchronized(queueLock) { playbackQueue.isNotEmpty() }
        if (hasMore && _isMasterEnabled.value && evaluateConflictState(appCtx) == ConflictState.CLEAR) {
            scope.launch {
                delay(220L)
                playNextInQueueIfReady(appCtx)
            }
        } else {
            abandonAudioFocus(appCtx)
        }
    }

    private fun stopCurrentOnlyAndAdvance() {
        val ctx = appContextRef
        releaseMediaPlayerResources()
        synchronized(queueLock) {
            activePlayingNote = null
        }
        _playingMessageId.value = null
        _playingThreadId.value = null
        _playingSenderName.value = null
        if (ctx != null) {
            val hasMore = synchronized(queueLock) { playbackQueue.isNotEmpty() }
            if (hasMore && _isMasterEnabled.value && evaluateConflictState(ctx) == ConflictState.CLEAR) {
                scope.launch { playNextInQueueIfReady(ctx) }
            } else {
                abandonAudioFocus(ctx)
            }
        }
    }

    private fun stopPlaybackAndClearQueue(clearQueue: Boolean) {
        releaseMediaPlayerResources()
        synchronized(queueLock) {
            activePlayingNote = null
            if (clearQueue) {
                playbackQueue.clear()
            }
            _queuedCount.value = playbackQueue.size
        }
        _playingMessageId.value = null
        _playingThreadId.value = null
        _playingSenderName.value = null
        appContextRef?.let { abandonAudioFocus(it) }
    }

    private fun releaseMediaPlayerResources() {
        val mp = activePlayer
        activePlayer = null
        if (mp != null) {
            runCatching {
                if (mp.isPlaying) mp.stop()
            }
            runCatching { mp.release() }
        }
        val f = activeTempFile
        activeTempFile = null
        if (f != null) {
            runCatching { f.delete() }
        }
    }

    private fun buildAudioAttributesForRoute(route: AudioOutputRoute): AudioAttributes {
        val usage = when (route) {
            AudioOutputRoute.EARPIECE -> AudioAttributes.USAGE_VOICE_COMMUNICATION
            AudioOutputRoute.SPEAKER,
            AudioOutputRoute.BLUETOOTH -> AudioAttributes.USAGE_MEDIA
        }
        return AudioAttributes.Builder()
            .setUsage(usage)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
    }

    private fun applyPreferredOutputDevice(
        context: Context,
        mediaPlayer: MediaPlayer,
        route: AudioOutputRoute
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val outputs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            val preferred: AudioDeviceInfo? = when (route) {
                AudioOutputRoute.BLUETOOTH -> {
                    outputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP }
                        ?: outputs.firstOrNull {
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                                (it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                                    it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER)
                        }
                        ?: outputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_HEARING_AID }
                        ?: outputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO }
                }
                AudioOutputRoute.EARPIECE -> {
                    outputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE }
                }
                AudioOutputRoute.SPEAKER -> {
                    outputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                }
            }
            if (preferred != null) {
                mediaPlayer.setPreferredDevice(preferred)
            }
        }
    }

    private fun requestTransientAudioFocus(
        context: Context,
        attributes: AudioAttributes
    ): Boolean {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val existing = activeFocusRequest
            if (existing != null) {
                runCatching { am.abandonAudioFocusRequest(existing) }
            }
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attributes)
                .setAcceptsDelayedFocusGain(false)
                .setWillPauseWhenDucked(false)
                .setOnAudioFocusChangeListener(audioFocusChangeListener)
                .build()
            activeFocusRequest = request
            am.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            val stream = if (attributes.usage == AudioAttributes.USAGE_VOICE_COMMUNICATION) {
                AudioManager.STREAM_VOICE_CALL
            } else {
                AudioManager.STREAM_MUSIC
            }
            @Suppress("DEPRECATION")
            am.requestAudioFocus(
                audioFocusChangeListener,
                stream,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
            ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    private fun abandonAudioFocus(context: Context) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = activeFocusRequest
            activeFocusRequest = null
            if (req != null) {
                runCatching { am.abandonAudioFocusRequest(req) }
            }
        } else {
            @Suppress("DEPRECATION")
            runCatching { am.abandonAudioFocus(audioFocusChangeListener) }
        }
    }

    private fun resolveEffectiveUserId(context: Context, candidate: String): String {
        if (candidate.isNotBlank()) return candidate.trim()
        if (loadedUserId.isNotBlank()) return loadedUserId
        val authUid = runCatching { Firebase.auth.currentUser?.uid.orEmpty() }.getOrDefault("")
        if (authUid.isNotBlank()) return authUid
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LAST_UID, "")
            .orEmpty()
    }
}
