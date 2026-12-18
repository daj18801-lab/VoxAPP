package com.example.media

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.content.ContextCompat
import io.livekit.android.room.Room
import io.livekit.android.room.track.LocalVideoTrack
import io.livekit.android.room.track.RemoteVideoTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * App-wide singleton managing the single active private DM / Group DM phone voice & video call.
 *
 * Enforces two core guarantees:
 * 1. A user can only be in ONE phone voice call on the app at a time across all DMs and Group DMs.
 * 2. Active voice calls stay alive when navigating back to ChatsHomeScreen so the active DM/Group
 *    can be highlighted with a green border and resumed seamlessly.
 */
object PrivateVoiceCallSessionManager {

    private const val TAG = "PrivateVoiceCallSession"
    private val exceptionHandler = kotlinx.coroutines.CoroutineExceptionHandler { _, throwable ->
        Log.w(TAG, "Suppressed unhandled PrivateVoiceCallSessionManager coroutine error", throwable)
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + exceptionHandler)

    @Volatile
    private var manager: LiveKitRoomManager? = null
    private var collectorsStarted: Boolean = false
    private var endCallCollectorJob: Job? = null
    private var pendingDisconnectJob: Job? = null
    private val sessionMutex = Mutex()

    @Volatile
    private var isTogglingCamera: Boolean = false

    private val _activeThreadId = MutableStateFlow<String?>(null)
    val activeThreadId: StateFlow<String?> = _activeThreadId.asStateFlow()

    @Volatile
    private var activeParticipantIdentity: String? = null

    private val _activePeerName = MutableStateFlow("")
    val activePeerName: StateFlow<String> = _activePeerName.asStateFlow()

    /** Firestore signaled voiceCallId currently linked to this active voice call (for remote hangup detection). */
    private val _activeVoiceCallId = MutableStateFlow<String?>(null)
    val activeVoiceCallId: StateFlow<String?> = _activeVoiceCallId.asStateFlow()

    /** Epoch millis when the current DM voice/video session connected (used for 1-on-1 remote hangup sync). */
    private val _sessionStartedAtMillis = MutableStateFlow(0L)
    val sessionStartedAtMillis: StateFlow<Long> = _sessionStartedAtMillis.asStateFlow()

    fun setActiveVoiceCallId(callId: String?) {
        _activeVoiceCallId.value = callId?.takeIf { it.isNotBlank() }
    }

    /** True whenever a phone voice call (two-way OR listen-only video audio) is active on [activeThreadId]. */
    private val _isVoiceCallActive = MutableStateFlow(false)
    val isVoiceCallActive: StateFlow<Boolean> = _isVoiceCallActive.asStateFlow()

    /**
     * True when the user explicitly joined a phone voice call (tapped Voice Call, started a video
     * call with auto-voice, or accepted transmitting their audio while watching video).
     * Explicit voice calls remain connected when the user navigates away from the DM screen.
     */
    private val _isExplicitVoiceCall = MutableStateFlow(false)
    val isExplicitVoiceCall: StateFlow<Boolean> = _isExplicitVoiceCall.asStateFlow()

    /** True when connected to a video broadcaster's voice audio in listen-only mode (mic off). */
    private val _isListenOnlyVoiceCall = MutableStateFlow(false)
    val isListenOnlyVoiceCall: StateFlow<Boolean> = _isListenOnlyVoiceCall.asStateFlow()

    private val _isMicActive = MutableStateFlow(false)
    val isMicActive: StateFlow<Boolean> = _isMicActive.asStateFlow()

    private val _isCamActive = MutableStateFlow(false)
    val isCamActive: StateFlow<Boolean> = _isCamActive.asStateFlow()

    private val _isConnecting = MutableStateFlow(false)
    val isConnecting: StateFlow<Boolean> = _isConnecting.asStateFlow()

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _isReconnectingAudio = MutableStateFlow(false)
    val isReconnectingAudio: StateFlow<Boolean> = _isReconnectingAudio.asStateFlow()

    private val _localVideoTrack = MutableStateFlow<LocalVideoTrack?>(null)
    val localVideoTrack: StateFlow<LocalVideoTrack?> = _localVideoTrack.asStateFlow()

    private val _remoteVideoTracks = MutableStateFlow<Map<String, RemoteVideoTrack>>(emptyMap())
    val remoteVideoTracks: StateFlow<Map<String, RemoteVideoTrack>> = _remoteVideoTracks.asStateFlow()

    private val _remoteVideoStreams = MutableStateFlow<List<RemoteVideoStream>>(emptyList())
    val remoteVideoStreams: StateFlow<List<RemoteVideoStream>> = _remoteVideoStreams.asStateFlow()

    private val _remoteActiveSpeakerName = MutableStateFlow<String?>(null)
    val remoteActiveSpeakerName: StateFlow<String?> = _remoteActiveSpeakerName.asStateFlow()

    private val _hasRemoteAudioTrack = MutableStateFlow(false)
    val hasRemoteAudioTrack: StateFlow<Boolean> = _hasRemoteAudioTrack.asStateFlow()

    /** True when the user toggled Mute on the speaker icon during an active voice call. */
    private val _isSpeakerMuted = MutableStateFlow(false)
    val isSpeakerMuted: StateFlow<Boolean> = _isSpeakerMuted.asStateFlow()

    /** Display names of remote participants currently muted on this voice call. */
    private val _remoteMutedParticipantNames = MutableStateFlow<List<String>>(emptyList())
    val remoteMutedParticipantNames: StateFlow<List<String>> = _remoteMutedParticipantNames.asStateFlow()

    /** Live user-facing notice emitted when a remote participant mutes or unmutes on the call. */
    private val _remoteMuteNoticeEvents = MutableSharedFlow<String>(extraBufferCapacity = 12)
    val remoteMuteNoticeEvents: SharedFlow<String> = _remoteMuteNoticeEvents.asSharedFlow()

    @Volatile
    private var activeDisplayName: String = "Member"

    @Volatile
    private var micWasActiveBeforeSpeakerMute: Boolean = false

    /** Optional hook notified when a call ends externally (e.g., notification End Call button). */
    @Volatile
    var onCallEndedExternally: ((threadId: String) -> Unit)? = null

    private fun ensureManagerOrNull(context: Context): LiveKitRoomManager? {
        val appContext = context.applicationContext
        val existing = manager
        if (existing != null) return existing
        return synchronized(this) {
            manager ?: runCatching {
                LiveKitRoomManager(appContext).also { created ->
                    manager = created
                    startCollectorsIfNeeded(appContext, created)
                }
            }.onFailure { err ->
                Log.w(TAG, "LiveKitRoomManager init failed safely", err)
            }.getOrNull()
        }
    }

    private fun ensureManager(context: Context): LiveKitRoomManager =
        ensureManagerOrNull(context) ?: LiveKitRoomManager(context.applicationContext)

    private fun startCollectorsIfNeeded(appContext: Context, roomManager: LiveKitRoomManager) {
        if (collectorsStarted) return
        collectorsStarted = true

        scope.launch {
            roomManager.isReconnecting.collect { reconnecting ->
                _isReconnectingAudio.value = reconnecting && _activeThreadId.value != null
            }
        }
        scope.launch {
            roomManager.isConnected.collect { connected ->
                _isConnected.value = connected
                if (connected) {
                    _isReconnectingAudio.value = false
                    // Restore desired mic / mute state smoothly once audio comes back
                    if (_isVoiceCallActive.value && !_activeThreadId.value.isNullOrBlank()) {
                        runCatching {
                            roomManager.setRemoteAudioMuted(_isSpeakerMuted.value)
                            roomManager.setMicEnabled(_isMicActive.value && !_isSpeakerMuted.value && !_isListenOnlyVoiceCall.value)
                        }
                    }
                } else if (
                    !_isConnecting.value &&
                    !roomManager.isReconnecting.value &&
                    !isTogglingCamera &&
                    _activeThreadId.value != null
                ) {
                    val prevThread = _activeThreadId.value
                    clearLocalCallFlags()
                    if (!prevThread.isNullOrBlank()) {
                        UsageQuotaManager.flushNow()
                        if (!PrivateCallForegroundService.isPttMode &&
                            PrivateCallForegroundService.activeThreadId == prevThread
                        ) {
                            PrivateCallForegroundService.stop(appContext)
                        }
                        LivePttSessionManager.resumePausedPttAfterVoiceCall(appContext)
                    }
                }
            }
        }
        scope.launch {
            roomManager.localVideoTrack.collect { track ->
                _localVideoTrack.value = track
            }
        }
        scope.launch {
            roomManager.remoteVideoTracks.collect { tracks ->
                _remoteVideoTracks.value = tracks
            }
        }
        scope.launch {
            roomManager.remoteVideoStreams.collect { streams ->
                _remoteVideoStreams.value = streams
            }
        }
        scope.launch {
            roomManager.remoteActiveSpeakerName.collect { speaker ->
                _remoteActiveSpeakerName.value = speaker
            }
        }
        scope.launch {
            roomManager.hasRemoteAudioTrack.collect { hasAudio ->
                _hasRemoteAudioTrack.value = hasAudio
            }
        }
        scope.launch {
            roomManager.remoteMutedParticipants.collect { mutedMap ->
                _remoteMutedParticipantNames.value = mutedMap.values.distinct()
            }
        }
        scope.launch {
            roomManager.remoteMuteChangeEvents.collect { (name, isMuted) ->
                if (_isVoiceCallActive.value) {
                    val notice = if (isMuted) {
                        "🔇 $name muted the call"
                    } else {
                        "🔊 $name unmuted"
                    }
                    _remoteMuteNoticeEvents.tryEmit(notice)
                }
            }
        }
        endCallCollectorJob?.cancel()
        endCallCollectorJob = scope.launch {
            PrivateCallForegroundService.endCallEvents.collect { endedThreadId ->
                if (_activeThreadId.value == endedThreadId) {
                    val hook = onCallEndedExternally
                    endAnyActiveCall(appContext)
                    hook?.invoke(endedThreadId)
                }
            }
        }
    }

    fun getRoomOrNull(context: Context): Room? =
        runCatching { ensureManagerOrNull(context)?.room }.getOrNull()

    fun getRoom(context: Context): Room = ensureManager(context).room

    fun isActiveOnThread(threadId: String): Boolean {
        return threadId.isNotBlank() && _activeThreadId.value == threadId &&
            (_isConnected.value || _isConnecting.value || _isVoiceCallActive.value || _isCamActive.value)
    }

    fun isVoiceCallActiveFor(threadId: String): Boolean {
        return threadId.isNotBlank() && _activeThreadId.value == threadId && _isVoiceCallActive.value
    }

    fun hasAnyActiveSession(): Boolean {
        return !_activeThreadId.value.isNullOrBlank() &&
            (_isVoiceCallActive.value || _isCamActive.value || _isConnected.value || _isConnecting.value)
    }

    /**
     * Returns true if the user is already in a phone voice or video session on a DIFFERENT thread.
     */
    fun hasAnotherActiveSession(threadId: String): Boolean {
        val current = _activeThreadId.value
        return !current.isNullOrBlank() &&
            current != threadId &&
            (_isVoiceCallActive.value || _isCamActive.value || _isConnected.value || _isConnecting.value)
    }

    /**
     * Returns true if the user is already in a phone voice call on a DIFFERENT thread.
     */
    fun hasAnotherActiveVoiceCall(threadId: String): Boolean {
        val current = _activeThreadId.value
        return _isVoiceCallActive.value && !current.isNullOrBlank() && current != threadId
    }

    @Volatile
    var isVoiceCallsRestrictedByAdmin: Boolean = false
        private set

    @Volatile
    var voiceCallsRestrictionNotice: String? = null
        private set

    fun syncVoiceCallsRestrictionState(
        context: Context,
        restricted: Boolean,
        notice: String? = null
    ) {
        isVoiceCallsRestrictedByAdmin = restricted
        voiceCallsRestrictionNotice = notice
        if (restricted && _isVoiceCallActive.value) {
            endAnyActiveCall(context)
        }
    }

    /**
     * Enforces the single active DM video/audio session rule across the entire app.
     * Returns `true to null` if [threadId] is allowed to start/join a session,
     * or `false to userFacingMessage` if another video or voice session is currently active.
     */
    fun canStartOrJoinVoiceCall(threadId: String): Pair<Boolean, String?> {
        if (isVoiceCallsRestrictedByAdmin) {
            return false to (voiceCallsRestrictionNotice
                ?: "Voice calls have been restricted by an administrator.")
        }
        if (hasAnotherActiveSession(threadId)) {
            val activePeer = _activePeerName.value.ifBlank { "another chat" }
            val sessionLabel = if (_isCamActive.value) "video/audio session" else "voice call"
            return false to "You're already in a $sessionLabel with $activePeer. End that session first."
        }
        return true to null
    }

    suspend fun connectForThread(
        context: Context,
        threadId: String,
        peerName: String,
        userId: String,
        displayName: String,
        markAsVoiceCall: Boolean,
        isExplicitVoiceCall: Boolean,
        isListenOnly: Boolean,
        startForegroundService: Boolean,
        participantIdentityOverride: String? = null,
        initialRemoteAudioMuted: Boolean = false
    ): Result<Unit> = sessionMutex.withLock {
        val appContext = context.applicationContext
        val roomManager = ensureManager(appContext)
        val effectiveIdentity = participantIdentityOverride?.takeIf { it.isNotBlank() } ?: userId
        activeDisplayName = displayName.trim().ifBlank { "Member" }.take(40)

        // Wait for any previous async disconnect to finish so it never tears down this new connection.
        pendingDisconnectJob?.let { job ->
            runCatching { job.join() }
            pendingDisconnectJob = null
        }

        if (markAsVoiceCall) {
            val (allowed, reason) = canStartOrJoinVoiceCall(threadId)
            if (!allowed) {
                return@withLock Result.failure(IllegalStateException(reason ?: "Already in another voice call."))
            }
            val (quotaOk, quotaMsg) = UsageQuotaManager.canUseVoiceCall()
            if (!quotaOk) {
                return@withLock Result.failure(IllegalStateException(quotaMsg ?: "Voice call limit reached."))
            }
        } else if (hasAnotherActiveSession(threadId)) {
            val activePeer = _activePeerName.value.ifBlank { "another chat" }
            return@withLock Result.failure(
                IllegalStateException(
                    "You're already in a video/audio session with $activePeer. End that session first."
                )
            )
        }

        // Capture previous thread BEFORE mutating _activeThreadId so we never mistake an old
        // connection on another thread (or a dying room) for an active connection on this thread.
        val prevThread = _activeThreadId.value
        val alreadyConnectedToSameThread = prevThread == threadId &&
            activeParticipantIdentity == effectiveIdentity &&
            roomManager.isConnected.value &&
            roomManager.room.state == Room.State.CONNECTED

        val enableAudioRouting = markAsVoiceCall || !initialRemoteAudioMuted
        val safePeer = peerName.ifBlank { "Private Chat" }
        if (alreadyConnectedToSameThread) {
            _activePeerName.value = safePeer
            if (markAsVoiceCall) {
                _isVoiceCallActive.value = true
                if (isExplicitVoiceCall) {
                    _isExplicitVoiceCall.value = true
                }
                _isListenOnlyVoiceCall.value = isListenOnly && !_isMicActive.value
                roomManager.setRemoteAudioMuted(initialRemoteAudioMuted)
                roomManager.setAudioRoutingEnabled(enableAudioRouting)
            } else if (!_isVoiceCallActive.value && !_isMicActive.value) {
                roomManager.setRemoteAudioMuted(initialRemoteAudioMuted)
                roomManager.setAudioRoutingEnabled(enableAudioRouting)
            }
            if (startForegroundService) {
                startForegroundIfPermitted(appContext, threadId, safePeer)
            }
            return@withLock Result.success(Unit)
        }

        if (markAsVoiceCall) {
            val hadActivePtt = LivePttSessionManager.isConnected.value ||
                LivePttSessionManager.isConnecting.value ||
                !LivePttSessionManager.activeThreadId.value.isNullOrBlank()
            // End ALL live PTT connections across the entire app while this voice call is active;
            // they are saved and will automatically turn back on when the voice call ends.
            LivePttSessionManager.pauseAllPttForVoiceCall(appContext)
            if (hadActivePtt) {
                kotlinx.coroutines.delay(300L)
            }
        }

        // If switching away from an older connection (or switching identity on the same thread),
        // wait for full teardown before connecting to the LiveKit room.
        val needsReconnectTeardown = (!prevThread.isNullOrBlank() && prevThread != threadId) ||
            (prevThread == threadId && !activeParticipantIdentity.isNullOrBlank() && activeParticipantIdentity != effectiveIdentity)
        if (needsReconnectTeardown) {
            clearLocalCallFlags()
            runCatching { roomManager.disconnectSuspend() }
            if (!markAsVoiceCall && !prevThread.isNullOrBlank() && prevThread != threadId) {
                LivePttSessionManager.clearPrivateCallSuppression(prevThread, appContext)
            }
            if (!prevThread.isNullOrBlank() &&
                !PrivateCallForegroundService.isPttMode &&
                PrivateCallForegroundService.activeThreadId == prevThread
            ) {
                PrivateCallForegroundService.stop(appContext)
            }
        }

        _activeThreadId.value = threadId
        _activePeerName.value = safePeer
        _isConnecting.value = true
        roomManager.setRemoteAudioMuted(initialRemoteAudioMuted)
        val res = roomManager.connectToRoom(
            roomName = "dm_$threadId",
            participantIdentity = effectiveIdentity,
            participantName = displayName.ifBlank { "Member" },
            enableAudioRouting = enableAudioRouting
        )
        _isConnecting.value = false

        res.fold(
            onSuccess = {
                _activeThreadId.value = threadId
                activeParticipantIdentity = effectiveIdentity
                if (_sessionStartedAtMillis.value <= 0L) {
                    _sessionStartedAtMillis.value = System.currentTimeMillis()
                }
                _activePeerName.value = safePeer
                if (markAsVoiceCall) {
                    _isVoiceCallActive.value = true
                    if (isExplicitVoiceCall) {
                        _isExplicitVoiceCall.value = true
                    }
                    _isListenOnlyVoiceCall.value = isListenOnly && !_isMicActive.value
                }
                AudioOutputRouteManager.ensureInitialized(appContext)
                roomManager.setAudioOutputRoute(AudioOutputRouteManager.currentRoute.value)
                if (startForegroundService) {
                    startForegroundIfPermitted(appContext, threadId, safePeer)
                }
                Result.success(Unit)
            },
            onFailure = { err ->
                Log.w(TAG, "Private call LiveKit connection failed for $threadId", err)
                if (_activeThreadId.value == threadId && !roomManager.isConnected.value) {
                    clearLocalCallFlags()
                    if (markAsVoiceCall) {
                        LivePttSessionManager.resumePausedPttAfterVoiceCall(appContext)
                    }
                }
                Result.failure(err)
            }
        )
    }

    suspend fun setMicEnabled(
        context: Context,
        threadId: String,
        peerName: String,
        enabled: Boolean,
        markExplicitVoiceCall: Boolean = enabled
    ) {
        val appContext = context.applicationContext
        val roomManager = ensureManager(appContext)
        if (_activeThreadId.value != threadId && !enabled) return
        roomManager.setMicEnabled(enabled)
        if (_activeThreadId.value == threadId) {
            _isMicActive.value = enabled
            if (enabled) {
                if (_isSpeakerMuted.value) {
                    _isSpeakerMuted.value = false
                    roomManager.setRemoteAudioMuted(false)
                }
                _isVoiceCallActive.value = true
                if (markExplicitVoiceCall) {
                    _isExplicitVoiceCall.value = true
                }
                _isListenOnlyVoiceCall.value = false
                if (peerName.isNotBlank()) {
                    _activePeerName.value = peerName
                }
                startForegroundIfPermitted(appContext, threadId, _activePeerName.value.ifBlank { "Private Chat" })
            }
            if (_isVoiceCallActive.value) {
                val effectiveMuted = !enabled || _isSpeakerMuted.value
                scope.launch {
                    roomManager.broadcastCallMuteState(effectiveMuted, activeDisplayName)
                }
            }
        }
    }

    /**
     * Toggles call mute from the speaker icon: silences incoming speaker audio + pauses local mic,
     * and notifies all participants on the call in real time so they know you muted or unmuted.
     */
    fun toggleCallSpeakerMute(context: Context): Boolean {
        val nextMuted = !_isSpeakerMuted.value
        setCallSpeakerMuted(context, nextMuted)
        return nextMuted
    }

    fun setCallSpeakerMuted(context: Context, muted: Boolean) {
        val appContext = context.applicationContext
        val tid = _activeThreadId.value ?: return
        val mgr = ensureManager(appContext)
        _isSpeakerMuted.value = muted
        if (muted) {
            micWasActiveBeforeSpeakerMute = _isMicActive.value
            mgr.setRemoteAudioMuted(true)
            scope.launch {
                if (_isMicActive.value) {
                    mgr.setMicEnabled(false)
                    _isMicActive.value = false
                }
                mgr.broadcastCallMuteState(muted = true, displayName = activeDisplayName)
            }
        } else {
            mgr.setRemoteAudioMuted(false)
            val restoreMic = micWasActiveBeforeSpeakerMute || _isExplicitVoiceCall.value
            micWasActiveBeforeSpeakerMute = false
            scope.launch {
                if (restoreMic && !_isMicActive.value && _activeThreadId.value == tid) {
                    mgr.setMicEnabled(true)
                    _isMicActive.value = true
                }
                mgr.broadcastCallMuteState(muted = false, displayName = activeDisplayName)
            }
        }
    }

    fun setRemoteAudioMuted(context: Context, muted: Boolean) {
        val mgr = ensureManager(context)
        mgr.setRemoteAudioMuted(muted)
        if (!muted && _isSpeakerMuted.value) {
            _isSpeakerMuted.value = false
        }
        if (muted && !_isVoiceCallActive.value && !_isMicActive.value) {
            mgr.setAudioRoutingEnabled(false)
        }
    }

    /**
     * Switches audio output for an active private voice/video call.
     * Returns true if a live call manager is currently connected and applied the route.
     */
    fun setAudioOutputRoute(context: Context, route: AudioOutputRoute): Boolean {
        val activeManager = manager ?: return false
        activeManager.setAudioOutputRoute(route)
        return _isConnected.value || _isVoiceCallActive.value || _isConnecting.value
    }

    suspend fun setCameraEnabled(
        context: Context,
        threadId: String,
        enabled: Boolean
    ): Boolean {
        val roomManager = ensureManager(context)
        if (_activeThreadId.value != threadId && !enabled) return true
        isTogglingCamera = true
        return try {
            val ok = roomManager.setCameraEnabled(enabled)
            if (enabled) {
                val liveTrack = roomManager.localVideoTrack.value ?: roomManager.refreshLocalVideoTrack()
                if (ok && liveTrack != null) {
                    if (_activeThreadId.value != threadId) {
                        _activeThreadId.value = threadId
                    }
                    _isConnected.value = roomManager.isConnected.value
                    _localVideoTrack.value = liveTrack
                    _isCamActive.value = true
                    true
                } else {
                    if (_activeThreadId.value == threadId) {
                        _localVideoTrack.value = null
                        _isCamActive.value = false
                    }
                    false
                }
            } else {
                if (_activeThreadId.value == threadId) {
                    _localVideoTrack.value = null
                    _isCamActive.value = false
                }
                ok
            }
        } finally {
            isTogglingCamera = false
        }
    }

    fun refreshLocalVideoTrack(context: Context, threadId: String): LocalVideoTrack? {
        if (_activeThreadId.value != threadId) return null
        val roomManager = manager ?: return null
        val resolved = roomManager.refreshLocalVideoTrack()
        _localVideoTrack.value = resolved
        if (resolved != null) {
            _isCamActive.value = true
        }
        return resolved
    }

    fun currentLocalVideoTrackFor(threadId: String): LocalVideoTrack? {
        return if (_activeThreadId.value == threadId) _localVideoTrack.value else null
    }

    fun lastCameraError(): String? = manager?.lastCameraError

    fun flipCamera(context: Context, useFront: Boolean) {
        runCatching { ensureManagerOrNull(context)?.flipCamera(useFront) }
    }

    fun markListenOnlyMode(threadId: String, peerName: String) {
        if (_activeThreadId.value != threadId) return
        if (peerName.isNotBlank()) _activePeerName.value = peerName
        _isVoiceCallActive.value = true
        _isMicActive.value = false
        _isListenOnlyVoiceCall.value = true
    }

    fun disconnectIfIdle(
        context: Context,
        threadId: String,
        isWatchingVideo: Boolean
    ) {
        if (_activeThreadId.value != threadId) return
        val keepAlive = _isMicActive.value ||
            _isCamActive.value ||
            isWatchingVideo ||
            _isExplicitVoiceCall.value
        if (!keepAlive) {
            endCallForThread(context, threadId)
        }
    }

    /**
     * Called when a DirectChatScreen / DirectChatViewModel is cleared (user navigated back).
     * Stops local camera if broadcasting, and disconnects if the session was NOT an explicit
     * phone voice call (e.g., listen-only video watching). Active phone voice calls stay alive
     * in the background until the user ends them.
     */
    fun onDirectChatScreenClosed(context: Context, threadId: String) {
        if (_activeThreadId.value != threadId) return
        if (GlobalFloatingVideoManager.isFloatingForDm(threadId)) {
            return
        }
        val appContext = context.applicationContext
        if (_isCamActive.value) {
            _isCamActive.value = false
            scope.launch {
                runCatching { manager?.setCameraEnabled(false) }
            }
        }
        if (!_isExplicitVoiceCall.value && !_isMicActive.value) {
            endCallForThread(appContext, threadId)
        }
    }

    fun endCallForThread(context: Context, threadId: String): Boolean {
        if (_activeThreadId.value != threadId) return false
        return endAnyActiveCall(context)
    }

    fun endAnyActiveCall(context: Context): Boolean {
        val appContext = context.applicationContext
        val prevThread = _activeThreadId.value
        clearLocalCallFlags()
        val roomManager = manager
        if (roomManager != null) {
            val prevJob = pendingDisconnectJob
            pendingDisconnectJob = scope.launch {
                runCatching { prevJob?.join() }
                runCatching { roomManager.disconnectSuspend() }
            }
        }
        var restoredPtt = false
        if (!prevThread.isNullOrBlank()) {
            UsageQuotaManager.flushNow()
            if (!PrivateCallForegroundService.isPttMode &&
                PrivateCallForegroundService.activeThreadId == prevThread
            ) {
                PrivateCallForegroundService.stop(appContext)
            }
            restoredPtt = LivePttSessionManager.resumePausedPttAfterVoiceCall(appContext)
        }
        return restoredPtt
    }

    /**
     * Suspends until any active DM video/audio session is cleanly disconnected from LiveKit.
     * Used when switching directly to an accepted incoming voice call so the previous session
     * terminates completely before the new session connects.
     */
    suspend fun endAnyActiveCallSuspend(
        context: Context,
        resumePausedPtt: Boolean = true
    ): Boolean {
        val appContext = context.applicationContext
        val prevThread = _activeThreadId.value
        clearLocalCallFlags()
        val prevJob = pendingDisconnectJob
        pendingDisconnectJob = null
        runCatching { prevJob?.join() }
        val roomManager = manager
        if (roomManager != null) {
            runCatching { roomManager.disconnectSuspend() }
        }
        var restoredPtt = false
        if (!prevThread.isNullOrBlank()) {
            UsageQuotaManager.flushNow()
            if (!PrivateCallForegroundService.isPttMode &&
                PrivateCallForegroundService.activeThreadId == prevThread
            ) {
                PrivateCallForegroundService.stop(appContext)
            }
            if (resumePausedPtt) {
                restoredPtt = LivePttSessionManager.resumePausedPttAfterVoiceCall(appContext)
            }
        }
        return restoredPtt
    }

    /**
     * Immediately disconnects any active private DM voice/video call during full app shutdown
     * WITHOUT resuming paused PTT sessions (since all connections are being closed).
     */
    fun endAnyActiveCallForAppClose(context: Context) {
        val appContext = context.applicationContext
        val prevThread = _activeThreadId.value
        clearLocalCallFlags()
        val roomManager = manager
        if (roomManager != null) {
            runCatching { roomManager.disconnect() }
        }
        if (!prevThread.isNullOrBlank()) {
            UsageQuotaManager.flushNow()
            if (!PrivateCallForegroundService.isPttMode &&
                PrivateCallForegroundService.activeThreadId == prevThread
            ) {
                PrivateCallForegroundService.stop(appContext)
            }
        }
    }

    private fun startForegroundIfPermitted(context: Context, threadId: String, peerName: String) {
        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasMic) {
            PrivateCallForegroundService.start(context, threadId, peerName)
        }
    }

    private fun clearLocalCallFlags() {
        _activeThreadId.value = null
        activeParticipantIdentity = null
        _activePeerName.value = ""
        _activeVoiceCallId.value = null
        _sessionStartedAtMillis.value = 0L
        _isVoiceCallActive.value = false
        _isExplicitVoiceCall.value = false
        _isListenOnlyVoiceCall.value = false
        _isMicActive.value = false
        _isCamActive.value = false
        _isConnecting.value = false
        _isReconnectingAudio.value = false
        _localVideoTrack.value = null
        _remoteVideoTracks.value = emptyMap()
        _remoteVideoStreams.value = emptyList()
        _remoteActiveSpeakerName.value = null
        _hasRemoteAudioTrack.value = false
        _isSpeakerMuted.value = false
        _remoteMutedParticipantNames.value = emptyList()
        micWasActiveBeforeSpeakerMute = false
    }
}
