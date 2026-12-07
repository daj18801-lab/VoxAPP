package com.example.media

import android.content.Context
import android.util.Log
import com.example.data.VoxStageRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ActiveRoomSession(
    val roomId: String,
    val roomTitle: String,
    val isMicActive: Boolean = false,
    val isCamActive: Boolean = false,
    val isRoomAudioMuted: Boolean = false,
    val wasInvisible: Boolean = false,
    val participantCount: Long = 1L,
    val startedAtMillis: Long = System.currentTimeMillis()
)

/**
 * App-wide controller that keeps a live Chat Room audio session connected when the user
 * minimizes the room or browses elsewhere in VOX, powering the persistent "Now Talking" pill
 * with one-tap return, quick mute/unmute, and clean leave without reloading the room.
 */
object ActiveRoomSessionManager {
    private const val TAG = "ActiveRoomSession"
    private val exceptionHandler = kotlinx.coroutines.CoroutineExceptionHandler { _, throwable ->
        Log.w(TAG, "Suppressed unhandled ActiveRoomSessionManager coroutine error", throwable)
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + exceptionHandler)

    private val _activeSession = MutableStateFlow<ActiveRoomSession?>(null)
    val activeSession: StateFlow<ActiveRoomSession?> = _activeSession.asStateFlow()

    private val _remoteActiveSpeakerName = MutableStateFlow<String?>(null)
    val remoteActiveSpeakerName: StateFlow<String?> = _remoteActiveSpeakerName.asStateFlow()

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _isForegroundRoomCamActive = MutableStateFlow(false)
    val isForegroundRoomCamActive: StateFlow<Boolean> = _isForegroundRoomCamActive.asStateFlow()

    private val _isForegroundRoomViewingLiveVideo = MutableStateFlow(false)
    val isForegroundRoomViewingLiveVideo: StateFlow<Boolean> = _isForegroundRoomViewingLiveVideo.asStateFlow()

    fun setForegroundRoomCamActive(active: Boolean) {
        _isForegroundRoomCamActive.value = active
    }

    fun setForegroundRoomViewingLiveVideo(viewing: Boolean) {
        _isForegroundRoomViewingLiveVideo.value = viewing
    }

    @Volatile
    private var heldRoomId: String? = null

    @Volatile
    private var heldRoomManager: LiveKitRoomManager? = null

    private var speakerCollectorJob: Job? = null
    private var connectedCollectorJob: Job? = null

    fun isHoldingRoom(roomId: String): Boolean {
        return heldRoomId == roomId && heldRoomManager != null && _activeSession.value?.roomId == roomId
    }

    fun currentManagerFor(roomId: String): LiveKitRoomManager? {
        return if (heldRoomId == roomId) heldRoomManager else null
    }

    /**
     * Reuses the already-connected [LiveKitRoomManager] when the user taps back into their
     * minimized live room so audio never drops or reloads.
     */
    fun takeOrCreateRoomManager(roomId: String, context: Context): LiveKitRoomManager {
        val existing = if (heldRoomId == roomId) heldRoomManager else null
        if (existing != null) return existing
        return GlobalFloatingVideoManager.takeOrCreateRoomManager(roomId, context)
    }

    /**
     * Marks a room as active/minimized in the background so leaving [RoomScreen] preserves
     * the LiveKit connection and surfaces the persistent "Now Talking" pill.
     */
    fun minimizeRoom(
        session: ActiveRoomSession,
        liveKitManager: LiveKitRoomManager
    ) {
        val prevId = heldRoomId
        val prevMgr = heldRoomManager
        if (prevId != null && prevId != session.roomId && prevMgr != null &&
            !GlobalFloatingVideoManager.isHoldingRoomManager(prevId)
        ) {
            runCatching { prevMgr.disconnect() }
        }
        heldRoomId = session.roomId
        heldRoomManager = liveKitManager
        _activeSession.value = session
        _isConnected.value = liveKitManager.isConnected.value
        _remoteActiveSpeakerName.value = liveKitManager.remoteActiveSpeakerName.value
        startCollectors(liveKitManager)
    }

    /**
     * Updates live metadata while the user is inside the room or right as they return to it.
     */
    fun syncRoomMetadata(
        roomId: String,
        roomTitle: String,
        isMicActive: Boolean,
        isCamActive: Boolean,
        isRoomAudioMuted: Boolean,
        wasInvisible: Boolean,
        participantCount: Long
    ) {
        val cur = _activeSession.value ?: return
        if (cur.roomId != roomId) return
        _activeSession.value = cur.copy(
            roomTitle = roomTitle.ifBlank { cur.roomTitle },
            isMicActive = isMicActive,
            isCamActive = isCamActive,
            isRoomAudioMuted = isRoomAudioMuted,
            wasInvisible = wasInvisible,
            participantCount = participantCount
        )
    }

    /**
     * Quick-mute toggle triggered directly from the persistent "Now Talking" pill:
     * - If the user's mic is currently live, mutes/unmutes their room microphone.
     * - Otherwise toggles room speaker audio mute so they can silence/restore room audio in 1 tap.
     */
    fun toggleQuickMute(repository: VoxStageRepository? = null) {
        val session = _activeSession.value ?: return
        val mgr = heldRoomManager ?: return
        if (session.isMicActive) {
            scope.launch {
                runCatching { mgr.setMicEnabled(false) }
                UsageQuotaManager.setRoomMicActive(false)
                _activeSession.value = _activeSession.value?.copy(isMicActive = false)
                if (repository != null) {
                    runCatching {
                        repository.updateSelfMediaState(
                            roomId = session.roomId,
                            micActive = false,
                            camActive = session.isCamActive,
                            handRaised = false,
                            speakingLevel = 0.0
                        )
                    }
                }
            }
        } else {
            val nextMuted = !session.isRoomAudioMuted
            runCatching { mgr.setRemoteAudioMuted(nextMuted) }
            _activeSession.value = session.copy(isRoomAudioMuted = nextMuted)
        }
    }

    /**
     * Clears the held session state when the user explicitly leaves or closes the room from inside
     * [RoomScreen] (caller handles disconnecting the LiveKitRoomManager and Firestore leaveRoom).
     */
    fun clearForExplicitRoomExit(roomId: String) {
        if (heldRoomId == roomId || _activeSession.value?.roomId == roomId) {
            stopCollectors()
            heldRoomId = null
            heldRoomManager = null
            _activeSession.value = null
            _remoteActiveSpeakerName.value = null
            _isConnected.value = false
            _isForegroundRoomCamActive.value = false
        }
    }

    /**
     * Ends the minimized live room from the persistent pill's quick End/Leave button.
     */
    fun leaveMinimizedRoom(
        context: Context,
        repository: VoxStageRepository?
    ) {
        val session = _activeSession.value ?: return
        val mgr = heldRoomManager
        stopCollectors()
        heldRoomId = null
        heldRoomManager = null
        _activeSession.value = null
        _remoteActiveSpeakerName.value = null
        _isConnected.value = false
        UsageQuotaManager.setRoomMicActive(false)
        AppConnectionShutdownManager.unregisterActiveRoom(session.roomId)

        if (GlobalFloatingVideoManager.isFloatingForRoom(session.roomId)) {
            GlobalFloatingVideoManager.clearFloatingStateOnly(session.roomId)
        }

        scope.launch(Dispatchers.IO) {
            runCatching { mgr?.setMicEnabled(false) }
            runCatching { mgr?.setCameraEnabled(false) }
            runCatching { mgr?.disconnect() }
            if (repository != null) {
                runCatching {
                    repository.leaveRoom(
                        roomId = session.roomId,
                        currentParticipantCount = session.participantCount,
                        wasInvisible = session.wasInvisible
                    )
                }
            }
        }
    }

    fun clearAllForShutdown() {
        val mgr = heldRoomManager
        stopCollectors()
        heldRoomId = null
        heldRoomManager = null
        _activeSession.value = null
        _remoteActiveSpeakerName.value = null
        _isConnected.value = false
        _isForegroundRoomCamActive.value = false
        _isForegroundRoomViewingLiveVideo.value = false
        UsageQuotaManager.setRoomMicActive(false)
        if (mgr != null) {
            Log.d(TAG, "Disconnecting held minimized room manager for shutdown")
            runCatching { mgr.disconnect() }
        }
    }

    private fun startCollectors(mgr: LiveKitRoomManager) {
        stopCollectors()
        speakerCollectorJob = scope.launch {
            mgr.remoteActiveSpeakerName.collect { speaker ->
                _remoteActiveSpeakerName.value = speaker
            }
        }
        connectedCollectorJob = scope.launch {
            mgr.isConnected.collect { connected ->
                _isConnected.value = connected
            }
        }
    }

    private fun stopCollectors() {
        speakerCollectorJob?.cancel()
        speakerCollectorJob = null
        connectedCollectorJob?.cancel()
        connectedCollectorJob = null
    }
}
