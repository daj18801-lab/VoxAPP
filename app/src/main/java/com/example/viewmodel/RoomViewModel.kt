package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AlertSeverity
import com.example.data.AutoModEvaluation
import com.example.data.ChatMessage
import com.example.data.ChatRoom
import com.example.data.MessageType
import com.example.data.ModActionType
import com.example.data.ModerationEngine
import com.example.data.ModerationLog
import com.example.data.ParticipantRole
import com.example.data.ReportCategory
import com.example.data.RoomParticipant
import com.example.data.StaffCapabilities
import com.example.data.StaffTier
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VoxStageRepository
import com.example.data.unwrapFirestoreError
import com.example.media.LiveKitRoomManager
import com.example.media.VoiceMeterEngine
import com.example.media.VoiceNoteRecorder
import com.example.media.formatVoiceDuration
import com.example.ui.components.UndoBannerTone
import com.example.ui.components.UndoableAction
import io.livekit.android.room.track.CameraPosition
import io.livekit.android.room.track.LocalVideoTrack
import io.livekit.android.room.track.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class RoomViewModel(
    context: Context,
    private val repository: VoxStageRepository,
    val currentUserId: String,
    val roomId: String,
    initialStaffCapabilities: StaffCapabilities,
    private val enteredPin: String = ""
) : ViewModel() {

    private val appContext: Context = context.applicationContext
    val liveKitManager = com.example.media.ActiveRoomSessionManager.takeOrCreateRoomManager(roomId, appContext)
    private val resumedMinimizedSession = com.example.media.ActiveRoomSessionManager.activeSession.value
        ?.takeIf { it.roomId == roomId }
    private val deviceHash: String = runCatching {
        com.example.security.DeviceBanManager.getDeviceHash(appContext)
    }.getOrDefault("")
    private val voiceMeterEngine = VoiceMeterEngine()
    private val roomPttClipRecorder = VoiceNoteRecorder(appContext)
    private var roomPttClipStartedAtMs: Long = 0L
    val liveVoiceAmplitude: StateFlow<Float> = voiceMeterEngine.amplitude

    private val _staffCapabilities = MutableStateFlow(initialStaffCapabilities)
    val staffCapabilities: StateFlow<StaffCapabilities> = _staffCapabilities.asStateFlow()

    private val _isCurrentlyInvisible = MutableStateFlow(resumedMinimizedSession?.wasInvisible ?: false)
    val isCurrentlyInvisible: StateFlow<Boolean> = _isCurrentlyInvisible.asStateFlow()

    private val _isMicActive = MutableStateFlow(resumedMinimizedSession?.isMicActive ?: false)
    val isMicActive: StateFlow<Boolean> = _isMicActive.asStateFlow()

    private val _isCamActive = MutableStateFlow(liveKitManager.localVideoTrack.value != null)
    val isCamActive: StateFlow<Boolean> = _isCamActive.asStateFlow()

    private val _useFrontCamera = MutableStateFlow(true)
    val useFrontCamera: StateFlow<Boolean> = _useFrontCamera.asStateFlow()

    private val _isHandRaised = MutableStateFlow(false)
    val isHandRaised: StateFlow<Boolean> = _isHandRaised.asStateFlow()

    private val _pushToTalkMode = MutableStateFlow(true)
    val pushToTalkMode: StateFlow<Boolean> = _pushToTalkMode.asStateFlow()

    private val _slowModeCountdown = MutableStateFlow(0)
    val slowModeCountdown: StateFlow<Int> = _slowModeCountdown.asStateFlow()

    private val _pendingUndoAction = MutableStateFlow<UndoableAction?>(null)
    val pendingUndoAction: StateFlow<UndoableAction?> = _pendingUndoAction.asStateFlow()

    private val _restoredDraftEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val restoredDraftEvents: SharedFlow<String> = _restoredDraftEvents.asSharedFlow()

    fun dismissUndoAction() {
        _pendingUndoAction.value = null
    }

    fun triggerUndoAction() {
        val current = _pendingUndoAction.value ?: return
        _pendingUndoAction.value = null
        current.onUndo()
    }

    fun triggerUndoSecondaryAction() {
        val current = _pendingUndoAction.value ?: return
        _pendingUndoAction.value = null
        current.onSecondary?.invoke()
    }

    private fun showUndoWindow(action: UndoableAction) {
        _pendingUndoAction.value = action
    }

    /** True when the user entered this chat room while keeping Live PTT active (room audio muted). */
    private val _isRoomAudioMutedForPtt = MutableStateFlow(resumedMinimizedSession?.isRoomAudioMuted ?: false)
    val isRoomAudioMutedForPtt: StateFlow<Boolean> = _isRoomAudioMutedForPtt.asStateFlow()

    fun setRoomAudioMutedForPtt(muted: Boolean) {
        _isRoomAudioMutedForPtt.value = muted
        liveKitManager.setRemoteAudioMuted(muted)
    }

    /**
     * Minimizes this live room into the app-wide persistent "Now Talking" pill so the user can
     * browse Chats, Friends, Discover, DMs, or Profiles without disconnecting from room audio.
     */
    fun minimizeRoomToBackground(onMinimized: () -> Unit) {
        val activeRoom = (roomState.value as? UiState.Success)?.data
        val title = activeRoom?.title?.ifBlank { "Live Room" } ?: "Live Room"
        val count = activeRoom?.participantCount ?: 1L
        com.example.media.ActiveRoomSessionManager.minimizeRoom(
            session = com.example.media.ActiveRoomSession(
                roomId = roomId,
                roomTitle = title,
                isMicActive = _isMicActive.value,
                isCamActive = _isCamActive.value,
                isRoomAudioMuted = _isRoomAudioMutedForPtt.value,
                wasInvisible = _isCurrentlyInvisible.value,
                participantCount = count
            ),
            liveKitManager = liveKitManager
        )
        isLeavingVoluntarily = true
        onMinimized()
    }

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 12)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _roomExitSignal = MutableSharedFlow<String>(extraBufferCapacity = 2)
    val roomExitSignal: SharedFlow<String> = _roomExitSignal.asSharedFlow()

    private var latestProfile: UserProfile? = null
    private var hasJoinedRoom = false
    private var observedSelfInParticipants = false
    private var isLeavingVoluntarily = false
    private var lastMessageSentMs = 0L
    private var adminPriorityClaimedByMe = false
    private var lastHandledMicOverrideAtMillis: Long = -1L
    private var slowModeJob: Job? = null
    private var levelSyncJob: Job? = null

    val roomState: StateFlow<UiState<ChatRoom?>> = repository.observeRoom(roomId)
        .map<ChatRoom?, UiState<ChatRoom?>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing room $roomId", root)
            emit(UiState.Error(root.message ?: "Failed to load room"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val participantsState: StateFlow<UiState<List<RoomParticipant>>> =
        repository.observeParticipants(roomId)
            .map<List<RoomParticipant>, UiState<List<RoomParticipant>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing participants", root)
                emit(UiState.Error(root.message ?: "Failed to load participants"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val messagesState: StateFlow<UiState<List<ChatMessage>>> =
        repository.observeMessages(roomId)
            .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing messages", root)
                emit(UiState.Error(root.message ?: "Failed to load chat"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    private val purgedMessageIds = mutableSetOf<String>()

    fun purgeExpiredMessages(
        messages: List<ChatMessage>,
        canModerate: Boolean,
        nowMs: Long
    ) {
        val expiredDeletable = messages.filter { msg ->
            msg.isExpired(nowMs) &&
                msg.id.isNotBlank() &&
                purgedMessageIds.add(msg.id)
        }
        if (expiredDeletable.isEmpty()) return
        viewModelScope.launch {
            expiredDeletable.forEach { msg ->
                repository.deleteRoomMessage(roomId, msg.id)
            }
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val modLogsState: StateFlow<UiState<List<ModerationLog>>> =
        combine(roomState, _staffCapabilities) { roomUiState, caps ->
            val activeRoom = (roomUiState as? UiState.Success)?.data
            activeRoom?.hasModPrivileges(currentUserId, caps.tier) == true
        }
            .distinctUntilChanged()
            .flatMapLatest { canMod ->
                if (!canMod) {
                    flowOf(UiState.Success(emptyList()))
                } else {
                    repository.observeModLogs(roomId)
                        .map<List<ModerationLog>, UiState<List<ModerationLog>>> { UiState.Success(it) }
                        .catch { error ->
                            val root = unwrapFirestoreError(error)
                            Log.w(TAG, "Error observing mod logs", root)
                            emit(UiState.Error(root.message ?: "Failed to load moderation logs"))
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    init {
        viewModelScope.launch {
            roomState.collectLatest { state ->
                val room = (state as? UiState.Success)?.data ?: return@collectLatest
                val caps = _staffCapabilities.value
                if (room.bannedUserIds.contains(currentUserId) && !caps.isAdmin) {
                    isLeavingVoluntarily = true
                    stopHardwareCapture()
                    liveKitManager.disconnect()
                    _roomExitSignal.tryEmit("You have been banned from this room.")
                } else if (room.isBouncedOut(currentUserId) && !caps.isAdmin) {
                    isLeavingVoluntarily = true
                    stopHardwareCapture()
                    liveKitManager.disconnect()
                    val left = room.remainingBounceLabel(currentUserId)
                    _roomExitSignal.tryEmit("You were bounced from this room and cannot enter for $left.")
                } else if (room.status == "CLOSED") {
                    isLeavingVoluntarily = true
                    stopHardwareCapture()
                    liveKitManager.disconnect()
                    _roomExitSignal.tryEmit("This room was closed.")
                } else if (!caps.isAdmin && room.adminMicPriorityActive) {
                    if (_isMicActive.value) {
                        setMicLive(active = false)
                        _events.tryEmit("Main Administrator took exclusive microphone control.")
                    }
                } else if (
                    !caps.isAdmin && (
                        room.mutedUserIds.contains(currentUserId) ||
                            (room.stageMicLocked && !room.hasModPrivileges(currentUserId, caps.tier))
                        )
                ) {
                    if (_isMicActive.value) {
                        setMicLive(active = false)
                        _events.tryEmit("Your microphone was muted by room controls.")
                    }
                }
                // Handle staff/mod force-release mic override broadcast
                val overrideAt = room.micOverrideAtMillis
                if (lastHandledMicOverrideAtMillis < 0L) {
                    lastHandledMicOverrideAtMillis = overrideAt
                } else if (overrideAt > lastHandledMicOverrideAtMillis) {
                    lastHandledMicOverrideAtMillis = overrideAt
                    if (_isMicActive.value) {
                        levelSyncJob?.cancel()
                        levelSyncJob = null
                        voiceMeterEngine.stop()
                        runCatching { roomPttClipRecorder.cancel() }
                        roomPttClipStartedAtMs = 0L
                        _isMicActive.value = false
                        adminPriorityClaimedByMe = false
                        liveKitManager.setMicEnabled(false)
                        com.example.media.LivePttSessionManager.resetAndroidAudioFocus(appContext)
                        syncMediaStateNow(0.0)
                        val by = room.micOverrideByName.ifBlank { "Staff" }
                        _events.tryEmit("🎙️ Your mic was force-released by $by — audio focus reset.")
                    }
                }
            }
        }

        viewModelScope.launch {
            participantsState.collectLatest { state ->
                val list = (state as? UiState.Success)?.data ?: return@collectLatest
                val selfDoc = list.firstOrNull { it.userId == currentUserId }
                if (selfDoc != null) {
                    observedSelfInParticipants = true
                    _isCurrentlyInvisible.value = selfDoc.invisible
                    if (!selfDoc.micActive && _isMicActive.value && selfDoc.mutedByMod) {
                        levelSyncJob?.cancel()
                        levelSyncJob = null
                        voiceMeterEngine.stop()
                        runCatching { roomPttClipRecorder.cancel() }
                        roomPttClipStartedAtMs = 0L
                        _isMicActive.value = false
                        liveKitManager.setMicEnabled(false)
                        com.example.media.LivePttSessionManager.resetAndroidAudioFocus(appContext)
                    }
                } else if (hasJoinedRoom && observedSelfInParticipants && !isLeavingVoluntarily) {
                    isLeavingVoluntarily = true
                    stopHardwareCapture()
                    liveKitManager.disconnect()
                    _roomExitSignal.tryEmit("You were bounced or removed from this room.")
                }
            }
        }
    }

    fun updateStaffCapabilities(caps: StaffCapabilities) {
        _staffCapabilities.value = caps
    }

    fun onUserProfileUpdated(profile: UserProfile) {
        latestProfile = profile
        if (_staffCapabilities.value.isAdmin) return

        if (profile.globallyBanned && !isLeavingVoluntarily) {
            isLeavingVoluntarily = true
            stopHardwareCapture()
            liveKitManager.disconnect()
            _roomExitSignal.tryEmit("Your account was banned by an Administrator.")
            return
        }
        if (profile.currentlySuspended() && !isLeavingVoluntarily) {
            isLeavingVoluntarily = true
            stopHardwareCapture()
            liveKitManager.disconnect()
            val left = profile.remainingSuspensionLabel()
            _roomExitSignal.tryEmit("You have been suspended for $left.")
            return
        }
        if (profile.disableEnterRoom && !isLeavingVoluntarily) {
            isLeavingVoluntarily = true
            stopHardwareCapture()
            liveKitManager.disconnect()
            _roomExitSignal.tryEmit("Room access was disabled on your account by an Administrator.")
            return
        }
        if (profile.disableMic && _isMicActive.value) {
            setMicLive(false)
            _events.tryEmit("Your microphone was disabled by an Administrator.")
        }
        if (profile.disableVideo && _isCamActive.value) {
            setCameraLive(false)
            _events.tryEmit("Your video streaming was disabled by an Administrator.")
        }
    }

    fun ensureJoined(room: ChatRoom, profile: UserProfile) {
        latestProfile = profile
        if (hasJoinedRoom) return
        hasJoinedRoom = true
        _pushToTalkMode.value = profile.pushToTalkPreferred
        val caps = _staffCapabilities.value
        val wantInvisible = profile.invisibleModePreferred && room.canEnterInvisibleInRoom(currentUserId, caps)

        viewModelScope.launch {
            repository.joinRoom(
                room = room,
                profile = profile,
                staffCapabilities = caps,
                enterInvisible = wantInvisible,
                enteredPin = enteredPin,
                deviceHash = deviceHash
            ).onSuccess { enteredInvisibly ->
                _isCurrentlyInvisible.value = enteredInvisibly
                com.example.media.AppConnectionShutdownManager.registerActiveRoom(
                    com.example.media.AppConnectionShutdownManager.ActiveRoomHandle(
                        roomId = roomId,
                        liveKitManager = liveKitManager,
                        onImmediateLocalDisconnect = {
                            isLeavingVoluntarily = true
                            levelSyncJob?.cancel()
                            levelSyncJob = null
                            voiceMeterEngine.stop()
                            _isMicActive.value = false
                            _isCamActive.value = false
                        },
                        onLeaveRoomFirestore = {
                            releaseAdminMicPriorityIfHeld()
                            val count = (roomState.value as? UiState.Success)?.data?.participantCount ?: 0L
                            repository.leaveRoom(roomId, count, _isCurrentlyInvisible.value)
                        }
                    )
                )
                val displayName = profile.effectiveDisplayName().ifBlank { "Member" }
                connectLiveKitWithRetry(displayName)
                if (enteredInvisibly) {
                    val msg = if (room.isRoomAdmin(currentUserId) && !caps.isStaff) {
                        "Entered room invisibly — hidden from users (App Admins & Support can see you)."
                    } else {
                        "Entered room invisibly — nobody can see you."
                    }
                    _events.tryEmit(msg)
                }
            }.onFailure { err ->
                hasJoinedRoom = false
                isLeavingVoluntarily = true
                _roomExitSignal.tryEmit(err.message ?: "Unable to join this room.")
            }
        }
    }

    private suspend fun connectLiveKitWithRetry(displayName: String) {
        var lastError: Throwable? = null
        val delaysMs = longArrayOf(0L, 1_500L, 3_000L)
        for (attempt in delaysMs.indices) {
            if (isLeavingVoluntarily) return
            if (delaysMs[attempt] > 0L) delay(delaysMs[attempt])
            val result = liveKitManager.connectToRoom(
                roomName = roomId,
                participantIdentity = currentUserId,
                participantName = displayName
            )
            if (result.isSuccess) {
                liveKitManager.setRemoteAudioMuted(_isRoomAudioMutedForPtt.value)
                liveKitManager.setAudioOutputRoute(com.example.media.AudioOutputRouteManager.currentRoute.value)
                return
            }
            lastError = result.exceptionOrNull()
            Log.w(TAG, "LiveKit connection attempt ${attempt + 1} failed: ${lastError?.message}")
        }
        if (lastError != null && !isLeavingVoluntarily) {
            _events.tryEmit("Audio/video server error: ${lastError.message}")
        }
    }

    fun ensureLiveKitConnected() {
        if (isLeavingVoluntarily || !hasJoinedRoom) return
        if (liveKitManager.isConnected.value &&
            liveKitManager.room.state == io.livekit.android.room.Room.State.CONNECTED
        ) {
            return
        }
        val displayName = latestProfile?.effectiveDisplayName()?.ifBlank { "Member" } ?: "Member"
        viewModelScope.launch {
            liveKitManager.connectToRoom(
                roomName = roomId,
                participantIdentity = currentUserId,
                participantName = displayName
            ).onSuccess {
                liveKitManager.setRemoteAudioMuted(_isRoomAudioMutedForPtt.value)
                liveKitManager.setAudioOutputRoute(com.example.media.AudioOutputRouteManager.currentRoute.value)
            }
        }
    }

    fun toggleInRoomInvisible() {
        val room = (roomState.value as? UiState.Success)?.data ?: return
        val caps = _staffCapabilities.value
        val next = !_isCurrentlyInvisible.value
        if (next && !room.canEnterInvisibleInRoom(currentUserId, caps)) {
            _events.tryEmit("Invisible mode is available to this room's Admin or authorized staff.")
            return
        }
        viewModelScope.launch {
            if (next) {
                if (caps.isAdmin) {
                    _isCamActive.value = false
                    _isHandRaised.value = false
                    liveKitManager.setCameraEnabled(false)
                } else {
                    stopHardwareCapture()
                }
            }
            repository.toggleInvisibleInRoom(room, next, caps)
                .onSuccess { nowInvisible ->
                    _isCurrentlyInvisible.value = nowInvisible
                    _events.tryEmit(
                        when {
                            nowInvisible && caps.isAdmin ->
                                "Invisible Mode ON — hidden from room (you can still use the mic anytime)"
                            nowInvisible && room.isRoomAdmin(currentUserId) && !caps.isStaff ->
                                "Invisible Mode ON — hidden from users (App Admins & Support can see you)"
                            nowInvisible ->
                                "Invisible Mode ON — hidden from room (switch to Visible to use mic)"
                            else ->
                                "Visible Mode ON — you are now visible in the room"
                        }
                    )
                }
                .onFailure { err ->
                    _events.tryEmit(err.message ?: "Could not switch visibility")
                }
        }
    }

    fun togglePushToTalkMode() {
        val next = !_pushToTalkMode.value
        _pushToTalkMode.value = next
        if (next && _isMicActive.value) {
            setMicLive(false)
        }
    }

    /**
     * Force-releases a stuck or noisy microphone in this room (either a specific user or all active mics)
     * and resets audio focus cleanly.
     */
    fun forceReleaseStageMic(
        actorName: String,
        targetUserId: String? = null,
        targetName: String? = null
    ) {
        val room = (roomState.value as? UiState.Success)?.data ?: return
        val caps = _staffCapabilities.value
        if (!room.hasModPrivileges(currentUserId, caps.tier)) {
            _events.tryEmit("Only Staff, Admins, or Room Moderators can force-release the mic.")
            return
        }
        viewModelScope.launch {
            repository.forceReleaseRoomMic(
                room = room,
                actorName = actorName,
                actorTier = caps.tier,
                targetUserId = targetUserId,
                targetName = targetName
            ).onSuccess { count ->
                com.example.media.LivePttSessionManager.resetAndroidAudioFocus(appContext)
                val targetLabel = targetName?.takeIf { it.isNotBlank() }?.let { "$it's mic" }
                    ?: if (count > 0) "$count active mic${if (count == 1) "" else "s"}" else "stage mic"
                _events.tryEmit("🎙️ Force-released $targetLabel & reset mic focus.")
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Could not force-release microphone.")
            }
        }
    }

    private fun hasAnyLiveListenerInRoom(): Boolean {
        val otherFirestoreParticipant = (participantsState.value as? UiState.Success)?.data
            ?.any { it.userId != currentUserId } == true
        val otherLiveKitParticipant = runCatching {
            liveKitManager.room.remoteParticipants.values.any { participant ->
                val identity = participant.identity?.value.orEmpty()
                identity.isNotBlank() &&
                    identity != currentUserId &&
                    identity != "${currentUserId}_vid"
            }
        }.getOrDefault(false)
        val roomCountIndicatesOther = ((roomState.value as? UiState.Success)?.data?.participantCount ?: 0L) > 1L
        return otherFirestoreParticipant || otherLiveKitParticipant || roomCountIndicatesOther
    }

    fun setMicLive(active: Boolean) {
        val room = (roomState.value as? UiState.Success)?.data
        val caps = _staffCapabilities.value
        val profile = latestProfile

        if (active) {
            if (_isCurrentlyInvisible.value && !caps.isAdmin) {
                _events.tryEmit("Support staff must be visible in the room before using the microphone.")
                return
            }
            if (!caps.isAdmin && profile?.disableMic == true) {
                _events.tryEmit("Microphone access has been disabled on your account by an Administrator.")
                return
            }
            if (room != null && !caps.isAdmin) {
                if (room.adminMicPriorityActive) {
                    _events.tryEmit("Main Administrator is on the microphone — nobody else can use the mic.")
                    return
                }
                if (room.mutedUserIds.contains(currentUserId)) {
                    _events.tryEmit("You are muted by a room moderator.")
                    return
                }
                if (room.stageMicLocked && !room.hasModPrivileges(currentUserId, caps.tier)) {
                    _events.tryEmit("Stage microphones are currently locked by moderators.")
                    return
                }
            }
        }

        _isMicActive.value = active
        com.example.media.UsageQuotaManager.setRoomMicActive(active)
        viewModelScope.launch {
            liveKitManager.setMicEnabled(active)
        }
        if (caps.isAdmin) {
            adminPriorityClaimedByMe = active
            viewModelScope.launch {
                repository.setAdminMicPriority(roomId, active)
            }
            if (active) {
                _events.tryEmit(
                    if (_isCurrentlyInvisible.value) {
                        "Admin Mic LIVE (Invisible) — exclusive mic priority active"
                    } else {
                        "Exclusive Admin Mic ON — all other microphones locked"
                    }
                )
            }
        }
        if (active) {
            voiceMeterEngine.start(viewModelScope)
            startLevelSyncLoop()
            if (_pushToTalkMode.value && !_isCurrentlyInvisible.value && !hasAnyLiveListenerInRoom()) {
                runCatching {
                    if (roomPttClipRecorder.startRecording(maxDurationSeconds = VoiceNoteRecorder.PRO_MAX_DURATION_SECONDS)) {
                        roomPttClipStartedAtMs = System.currentTimeMillis()
                    }
                }.onFailure { err ->
                    Log.w(TAG, "Room PTT clip capture unavailable: ${err.message}")
                }
            }
        } else {
            levelSyncJob?.cancel()
            levelSyncJob = null
            voiceMeterEngine.stop()
            syncMediaStateNow(0.0)
            if (roomPttClipRecorder.isRecording) {
                val elapsedMs = System.currentTimeMillis() - roomPttClipStartedAtMs
                roomPttClipStartedAtMs = 0L
                if (elapsedMs >= 450L && !hasAnyLiveListenerInRoom()) {
                    val activeRoom = room
                    val activeProfile = profile
                    val activeCaps = caps
                    viewModelScope.launch {
                        val recorded = runCatching { roomPttClipRecorder.stopAndEncode() }.getOrNull()
                            ?: return@launch
                        if (recorded.audioBase64.isBlank()) return@launch
                        if (hasAnyLiveListenerInRoom()) return@launch
                        val participants = (participantsState.value as? UiState.Success)?.data.orEmpty()
                        val rawRole = participants.firstOrNull { it.userId == currentUserId }?.roleEnum()
                        val myRole = when {
                            activeRoom?.hostId == currentUserId -> ParticipantRole.HOST
                            activeCaps.isStaff -> ParticipantRole.SPEAKER
                            rawRole != null -> rawRole
                            activeRoom?.moderatorIds?.contains(currentUserId) == true -> ParticipantRole.MODERATOR
                            else -> ParticipantRole.SPEAKER
                        }
                        val senderName = activeProfile?.effectiveDisplayName()?.ifBlank { "Member" } ?: "Member"
                        val displayedTier = activeProfile?.displayedStaffTier(activeCaps.tier) ?: activeCaps.tier
                        val clipText = "🎙️ PTT clip (${formatVoiceDuration(recorded.durationSec)})"
                        var createdClip: ChatMessage? = null
                        repository.sendMessage(
                            roomId = roomId,
                            senderName = senderName,
                            senderRole = myRole,
                            senderTier = activeCaps.tier,
                            text = clipText,
                            messageType = MessageType.TEXT,
                            flaggedByAutoMod = false,
                            displayedSenderTier = displayedTier,
                            audioBase64 = recorded.audioBase64,
                            audioDurationSec = recorded.durationSec,
                            onMessageCreated = { createdClip = it }
                        ).onSuccess {
                            createdClip?.let { clipMsg ->
                                showUndoWindow(
                                    UndoableAction(
                                        title = "PTT clip sent (${formatVoiceDuration(recorded.durationSec)})",
                                        subtitle = "Accidental clip?",
                                        actionLabel = "Unsend",
                                        tone = UndoBannerTone.FAST_RECOVERY,
                                        onUndo = { deleteOwnMessage(clipMsg) }
                                    )
                                )
                            }
                        }
                    }
                } else {
                    roomPttClipRecorder.cancel()
                }
            }
        }
    }

    fun setCameraLive(active: Boolean) {
        val room = (roomState.value as? UiState.Success)?.data
        val caps = _staffCapabilities.value
        val profile = latestProfile

        if (active) {
            if (_isCurrentlyInvisible.value) {
                _events.tryEmit("Switch to Visible Mode before starting video.")
                return
            }
            if (!caps.isAdmin && profile?.disableVideo == true) {
                _events.tryEmit("Video streaming has been disabled on your account by an Administrator.")
                return
            }
            if (room != null && !room.videoEnabled) {
                _events.tryEmit("Video streaming is disabled by room settings.")
                return
            }
        }
        _isCamActive.value = active
        viewModelScope.launch {
            if (active && (!liveKitManager.isConnected.value || liveKitManager.room.state != io.livekit.android.room.Room.State.CONNECTED)) {
                val connectRes = liveKitManager.connectToRoom(
                    roomName = roomId,
                    participantIdentity = currentUserId,
                    participantName = profile?.effectiveDisplayName()?.ifBlank { "Member" } ?: "Member"
                )
                if (connectRes.isFailure) {
                    _isCamActive.value = false
                    _events.tryEmit("Could not connect video stream: ${connectRes.exceptionOrNull()?.message ?: "network error"}")
                    syncMediaStateNow(if (_isMicActive.value) liveVoiceAmplitude.value.toDouble() else 0.0)
                    return@launch
                }
            }
            val ok = liveKitManager.setCameraEnabled(active)
            if (active && !ok && liveKitManager.localVideoTrack.value == null) {
                _isCamActive.value = false
                _events.tryEmit("Camera failed to start — please check camera permission and try again.")
            }
            syncMediaStateNow(if (_isMicActive.value) liveVoiceAmplitude.value.toDouble() else 0.0)
        }
    }

    fun flipCamera() {
        val nextFront = !_useFrontCamera.value
        _useFrontCamera.value = nextFront
        liveKitManager.flipCamera(nextFront)
    }

    fun toggleRaiseHand() {
        if (_isCurrentlyInvisible.value) {
            _events.tryEmit("You are currently invisible.")
            return
        }
        _isHandRaised.value = !_isHandRaised.value
        syncMediaStateNow(if (_isMicActive.value) liveVoiceAmplitude.value.toDouble() else 0.0)
    }

    private fun startLevelSyncLoop() {
        levelSyncJob?.cancel()
        levelSyncJob = viewModelScope.launch {
            syncMediaStateNow(0.15)
            while (_isMicActive.value) {
                delay(500L)
                syncMediaStateNow(liveVoiceAmplitude.value.toDouble())
            }
        }
    }

    private fun syncMediaStateNow(level: Double) {
        viewModelScope.launch {
            repository.updateSelfMediaState(
                roomId = roomId,
                micActive = _isMicActive.value,
                camActive = _isCamActive.value,
                handRaised = _isHandRaised.value,
                speakingLevel = level
            )
        }
    }    fun sendChatMessage(rawText: String, profile: UserProfile, isReaction: Boolean = false) {
        val room = (roomState.value as? UiState.Success)?.data ?: return
        val caps = _staffCapabilities.value
        if (!caps.isAdmin) {
            if (profile.globallyBanned) {
                _events.tryEmit("Your account is banned from sending messages.")
                return
            }
            if (profile.currentlySuspended()) {
                _events.tryEmit("You are suspended for ${profile.remainingSuspensionLabel()}.")
                return
            }
            if (room.mutedUserIds.contains(currentUserId)) {
                _events.tryEmit("You are currently muted in this room.")
                return
            }
            if (room.bannedUserIds.contains(currentUserId)) {
                _events.tryEmit("You are banned from this room.")
                return
            }
        }

        val isModOrStaff = room.hasModPrivileges(currentUserId, caps.tier)
        if (!isModOrStaff && room.slowModeSeconds > 0L) {
            val remaining = ModerationEngine.remainingSlowModeSeconds(
                lastSentEpochMs = lastMessageSentMs,
                slowModeSeconds = room.slowModeSeconds
            )
            if (remaining > 0) {
                _events.tryEmit("Slow mode active — wait ${remaining}s before sending.")
                startSlowModeCountdown(remaining)
                return
            }
        }

        val participants = (participantsState.value as? UiState.Success)?.data.orEmpty()
        val rawRole = participants.firstOrNull { it.userId == currentUserId }?.roleEnum()
        val myRole = when {
            room.hostId == currentUserId -> ParticipantRole.HOST
            caps.isStaff -> ParticipantRole.SPEAKER
            rawRole != null -> rawRole
            room.moderatorIds.contains(currentUserId) -> ParticipantRole.MODERATOR
            else -> ParticipantRole.SPEAKER
        }

        val effectiveSenderName = profile.effectiveDisplayName().ifBlank { "Member" }
        val displayedTier = profile.displayedStaffTier(caps.tier)

        if (isReaction) {
            viewModelScope.launch {
                repository.sendMessage(
                    roomId = roomId,
                    senderName = effectiveSenderName,
                    senderRole = myRole,
                    senderTier = caps.tier,
                    text = rawText,
                    messageType = MessageType.REACTION,
                    flaggedByAutoMod = false,
                    displayedSenderTier = displayedTier
                ).onFailure { err ->
                    _events.tryEmit(err.message ?: "Failed to send reaction")
                }
            }
            return
        }

        when (val eval = ModerationEngine.evaluateMessage(rawText, room)) {
            is AutoModEvaluation.Blocked -> {
                _events.tryEmit(eval.reason)
                if (eval.matchedTerms.isNotEmpty()) {
                    viewModelScope.launch {
                        repository.logAutoModTrigger(
                            roomId = roomId,
                            actorName = effectiveSenderName,
                            reason = eval.reason
                        )
                    }
                }
            }

            is AutoModEvaluation.Masked -> {
                lastMessageSentMs = System.currentTimeMillis()
                if (!isModOrStaff && room.slowModeSeconds > 0L) {
                    startSlowModeCountdown(room.slowModeSeconds.toInt())
                }
                viewModelScope.launch {
                    repository.sendMessage(
                        roomId = roomId,
                        senderName = effectiveSenderName,
                        senderRole = myRole,
                        senderTier = caps.tier,
                        text = eval.sanitizedText,
                        messageType = MessageType.TEXT,
                        flaggedByAutoMod = true,
                        displayedSenderTier = displayedTier
                    ).onSuccess {
                        _events.tryEmit("Auto-Mod masked restricted words in your message.")
                        repository.logAutoModTrigger(
                            roomId = roomId,
                            actorName = effectiveSenderName,
                            reason = "Auto-Mod masked terms: ${eval.matchedTerms.joinToString(", ")}"
                        )
                    }.onFailure { err ->
                        _events.tryEmit(err.message ?: "Could not send message")
                    }
                }
            }

            is AutoModEvaluation.Clean -> {
                lastMessageSentMs = System.currentTimeMillis()
                if (!isModOrStaff && room.slowModeSeconds > 0L) {
                    startSlowModeCountdown(room.slowModeSeconds.toInt())
                }
                viewModelScope.launch {
                    var createdMsg: ChatMessage? = null
                    repository.sendMessage(
                        roomId = roomId,
                        senderName = effectiveSenderName,
                        senderRole = myRole,
                        senderTier = caps.tier,
                        text = eval.text,
                        messageType = MessageType.TEXT,
                        flaggedByAutoMod = false,
                        displayedSenderTier = displayedTier,
                        onMessageCreated = { createdMsg = it }
                    ).onSuccess {
                        createdMsg?.let { sentMsg ->
                            showUndoWindow(
                                UndoableAction(
                                    title = "Message sent",
                                    subtitle = "Wrong room or typo?",
                                    actionLabel = "Unsend",
                                    tone = UndoBannerTone.FAST_RECOVERY,
                                    onUndo = {
                                        deleteOwnMessage(sentMsg)
                                        _restoredDraftEvents.tryEmit(sentMsg.text)
                                    }
                                )
                            )
                        }
                    }.onFailure { err ->
                        _events.tryEmit(err.message ?: "Could not send message")
                    }
                }
            }
        }
    }

    fun toggleMessageReaction(message: ChatMessage, emoji: String) {
        viewModelScope.launch {
            repository.toggleRoomMessageReaction(
                roomId = roomId,
                message = message,
                emoji = emoji
            ).onFailure { err ->
                _events.tryEmit(err.message ?: "Could not update reaction")
            }
        }
    }

    private fun startSlowModeCountdown(seconds: Int) {
        slowModeJob?.cancel()
        slowModeJob = viewModelScope.launch {
            var remaining = seconds
            while (remaining > 0) {
                _slowModeCountdown.value = remaining
                delay(1000L)
                remaining--
            }
            _slowModeCountdown.value = 0
        }
    }

    fun editRoomDetails(actorName: String, newTitle: String, newTopic: String) {
        val room = (roomState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.editRoomDetails(
                room = room,
                actorName = actorName,
                actorTier = _staffCapabilities.value.tier,
                newTitle = newTitle,
                newTopic = newTopic
            ).onSuccess {
                val trimmed = newTitle.trim()
                _events.tryEmit(if (trimmed.isEmpty()) "Room name deleted" else "Room renamed to \"$trimmed\"")
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Could not edit room")
            }
        }
    }

    fun updateSafetySettings(
        actorName: String,
        autoModEnabled: Boolean? = null,
        autoModBlockMode: Boolean? = null,
        linksBlocked: Boolean? = null,
        roomLocked: Boolean? = null,
        stageMicLocked: Boolean? = null,
        slowModeSeconds: Long? = null,
        videoEnabled: Boolean? = null,
        blockedWords: List<String>? = null,
        actionType: ModActionType = ModActionType.SETTINGS,
        reason: String = "Updated safety settings"
    ) {
        val room = (roomState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.updateRoomModerationSettings(
                room = room,
                actorName = actorName,
                actorTier = _staffCapabilities.value.tier,
                autoModEnabled = autoModEnabled ?: room.autoModEnabled,
                autoModBlockMode = autoModBlockMode ?: room.autoModBlockMode,
                linksBlocked = linksBlocked ?: room.linksBlocked,
                roomLocked = roomLocked ?: room.roomLocked,
                stageMicLocked = stageMicLocked ?: room.stageMicLocked,
                slowModeSeconds = slowModeSeconds ?: room.slowModeSeconds,
                videoEnabled = videoEnabled ?: room.videoEnabled,
                blockedWords = blockedWords ?: room.blockedWords,
                actionType = actionType,
                reason = reason
            ).onSuccess {
                _events.tryEmit(reason)
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Could not update room safety")
            }
        }
    }

    fun toggleMuteParticipant(
        targetUserId: String,
        targetName: String,
        actorName: String,
        mute: Boolean,
        recordUndo: Boolean = true
    ) {
        val room = (roomState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.setParticipantMuted(
                room = room,
                targetUserId = targetUserId,
                targetName = targetName,
                actorName = actorName,
                actorTier = _staffCapabilities.value.tier,
                mute = mute,
                reason = if (mute) "Muted by $actorName" else "Unmuted by $actorName"
            ).onSuccess {
                _events.tryEmit(if (mute) "Muted $targetName" else "Unmuted $targetName")
                if (recordUndo) {
                    showUndoWindow(
                        UndoableAction(
                            title = if (mute) "Muted $targetName" else "Unmuted $targetName",
                            subtitle = "Staff Mistake Undo",
                            actionLabel = "Undo",
                            tone = UndoBannerTone.STAFF_MODERATION,
                            onUndo = {
                                toggleMuteParticipant(
                                    targetUserId = targetUserId,
                                    targetName = targetName,
                                    actorName = actorName,
                                    mute = !mute,
                                    recordUndo = false
                                )
                            }
                        )
                    )
                }
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Action failed")
            }
        }
    }

    fun bounceUser(
        targetUserId: String,
        targetName: String,
        actorName: String,
        reason: String,
        recordUndo: Boolean = true
    ) {
        val room = (roomState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.bounceParticipant(
                room = room,
                targetUserId = targetUserId,
                targetName = targetName,
                actorName = actorName,
                actorTier = _staffCapabilities.value.tier,
                reason = reason
            ).onSuccess {
                _events.tryEmit("Bounced $targetName from the room (locked out for 24 hours)")
                if (recordUndo) {
                    showUndoWindow(
                        UndoableAction(
                            title = "Bounced $targetName (24h)",
                            subtitle = "Staff Mistake Undo",
                            actionLabel = "Undo",
                            tone = UndoBannerTone.STAFF_MODERATION,
                            onUndo = {
                                removeBounce(
                                    targetUserId = targetUserId,
                                    targetName = targetName,
                                    actorName = actorName
                                )
                            }
                        )
                    )
                }
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Could not bounce user")
            }
        }
    }

    fun removeBounce(
        targetUserId: String,
        targetName: String,
        actorName: String
    ) {
        val room = (roomState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.removeBounce(
                room = room,
                targetUserId = targetUserId,
                targetName = targetName,
                actorName = actorName,
                actorTier = _staffCapabilities.value.tier
            ).onSuccess {
                _events.tryEmit("Removed 24-hour bounce for $targetName")
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Could not remove bounce")
            }
        }
    }

    fun updateRoomPinLock(
        pinLocked: Boolean,
        pinCode: String,
        actorName: String
    ) {
        val room = (roomState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.updateRoomPinLock(
                room = room,
                pinLocked = pinLocked,
                pinCode = pinCode,
                actorName = actorName,
                actorTier = _staffCapabilities.value.tier
            ).onSuccess {
                _events.tryEmit(
                    if (pinLocked) "4-digit Room PIN lock enabled" else "Room PIN lock removed"
                )
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Could not update room PIN")
            }
        }
    }

    fun requestSupportSuspension(
        targetUserId: String,
        targetName: String,
        actorName: String,
        reason: String
    ) {
        val caps = _staffCapabilities.value
        if (!caps.isStaff) {
            _events.tryEmit("Only Support Staff or Admins can request a suspension.")
            return
        }
        viewModelScope.launch {
            repository.submitSupportSuspensionRequest(
                targetUserId = targetUserId,
                targetName = targetName,
                requestedByName = actorName,
                requesterTier = caps.tier,
                reason = reason,
                roomId = roomId
            ).onSuccess {
                _events.tryEmit("$targetName suspended immediately pending Admin review.")
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Could not submit suspension request")
            }
        }
    }

    fun suspendUser(
        targetUserId: String,
        targetName: String,
        actorName: String,
        durationMinutes: Long,
        reason: String
    ) {
        val room = (roomState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.suspendUserForMinutes(
                targetUserId = targetUserId,
                targetName = targetName,
                actorName = actorName,
                actorTier = _staffCapabilities.value.tier,
                durationMinutes = durationMinutes,
                reason = reason,
                room = room
            ).onSuccess {
                _events.tryEmit("Suspended $targetName for ${durationMinutes}m")
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Could not suspend user")
            }
        }
    }


        fun sendAlertToUser(
        targetUserId: String,
        targetName: String,
        senderName: String,
        title: String,
        message: String,
        severity: AlertSeverity
    ) {
        viewModelScope.launch {
            repository.sendUserAlert(
                targetUserId = targetUserId,
                targetName = targetName,
                senderName = senderName,
                senderTier = _staffCapabilities.value.tier,
                roomId = roomId,
                title = title,
                message = message,
                severity = severity
            ).onSuccess {
                _events.tryEmit("Alert sent to $targetName")
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Could not send alert")
            }
        }
    }

    fun setStaffTierInRoom(
        targetUserId: String,
        targetName: String,
        tier: StaffTier,
        canEnterInvisible: Boolean,
        adminName: String
    ) {
        viewModelScope.launch {
            repository.setUserStaffRole(
                targetUserId = targetUserId,
                targetName = targetName,
                targetEmail = "",
                tier = tier,
                canEnterInvisible = tier == StaffTier.ADMIN || canEnterInvisible,
                adminName = adminName,
                roomId = roomId
            ).onSuccess {
                val msg = when (tier) {
                    StaffTier.ADMIN -> "$targetName promoted to App Administrator"
                    StaffTier.SUPPORT -> "$targetName promoted to Support Staff"
                    StaffTier.USER -> "Removed staff privileges from $targetName"
                }
                _events.tryEmit(msg)
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Could not update staff role")
            }
        }
    }

    fun fetchTargetUserProfile(targetUserId: String, onLoaded: (UserProfile?) -> Unit) {
        viewModelScope.launch {
            repository.guardAppOwnerProtection(
                targetUserId = targetUserId,
                attemptedAction = "edit the App Owner's account from a chat room",
                actorTier = _staffCapabilities.value.tier
            )?.exceptionOrNull()?.let { err ->
                _events.tryEmit(
                    err.message ?: "Protected: The App Owner cannot be edited. The App Owner has been notified."
                )
                onLoaded(null)
                return@launch
            }
            repository.fetchUserProfileForStaff(targetUserId)
                .onSuccess { onLoaded(it) }
                .onFailure { err ->
                    _events.tryEmit(err.message ?: "Could not load user profile")
                    onLoaded(null)
                }
        }
    }

    fun adminEditUserInRoom(
        targetUserId: String,
        displayName: String,
        handle: String,
        bio: String,
        globallyBanned: Boolean,
        disableCreateRoom: Boolean,
        disableEnterRoom: Boolean,
        disableMic: Boolean,
        disableVideo: Boolean,
        suspendedUntilMillis: Long,
        suspensionReason: String,
        actorName: String,
        pointsBalance: Long? = null,
        proLifetime: Boolean? = null,
        disableMessaging: Boolean = false
    ) {
        viewModelScope.launch {
            repository.adminEditUserProfileAndRestrictions(
                targetUserId = targetUserId,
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
                actorName = actorName,
                roomId = roomId,
                pointsBalance = pointsBalance,
                proLifetime = proLifetime,
                disableMessaging = disableMessaging
            ).onSuccess {
                _events.tryEmit("Updated user $displayName")
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Could not edit user")
            }
        }
    }

    fun changeParticipantRole(
        targetUserId: String,
        targetName: String,
        actorName: String,
        newRole: ParticipantRole,
        recordUndo: Boolean = true
    ) {
        val room = (roomState.value as? UiState.Success)?.data ?: return
        val previousRole = (participantsState.value as? UiState.Success)?.data
            ?.firstOrNull { it.userId == targetUserId }
            ?.roleEnum()
        viewModelScope.launch {
            repository.setParticipantRole(
                room = room,
                targetUserId = targetUserId,
                targetName = targetName,
                actorName = actorName,
                actorTier = _staffCapabilities.value.tier,
                newRole = newRole
            ).onSuccess {
                _events.tryEmit("$targetName is now ${newRole.label}")
                if (recordUndo && previousRole != null && previousRole != newRole) {
                    showUndoWindow(
                        UndoableAction(
                            title = "$targetName → ${newRole.label}",
                            subtitle = "Restore ${previousRole.label}",
                            actionLabel = "Undo",
                            tone = UndoBannerTone.STAFF_MODERATION,
                            onUndo = {
                                changeParticipantRole(
                                    targetUserId = targetUserId,
                                    targetName = targetName,
                                    actorName = actorName,
                                    newRole = previousRole,
                                    recordUndo = false
                                )
                            }
                        )
                    )
                }
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Could not update role")
            }
        }
    }

    fun kickOrBanUser(
        targetUserId: String,
        targetName: String,
        actorName: String,
        ban: Boolean,
        reason: String
    ) {
        val room = (roomState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.kickOrBanParticipant(
                room = room,
                targetUserId = targetUserId,
                targetName = targetName,
                actorName = actorName,
                actorTier = _staffCapabilities.value.tier,
                ban = ban,
                reason = reason
            ).onSuccess {
                _events.tryEmit(if (ban) "Banned $targetName" else "Kicked $targetName from room")
                showUndoWindow(
                    UndoableAction(
                        title = if (ban) "Banned $targetName" else "Kicked $targetName",
                        subtitle = if (ban) "Staff Mistake Undo" else "Tap Undo to bring back",
                        actionLabel = "Undo",
                        tone = UndoBannerTone.STAFF_MODERATION,
                        onUndo = {
                            if (ban) {
                                unbanUser(targetUserId, actorName)
                            } else {
                                viewModelScope.launch {
                                    repository.sendUserToRoom(
                                        targetUserId = targetUserId,
                                        targetRoomId = room.id,
                                        targetRoomTitle = room.displayTitle(),
                                        fromRoomId = "",
                                        adminName = actorName,
                                        reason = "Accidental kick reversed by $actorName — welcome back!"
                                    ).onSuccess {
                                        _events.tryEmit("Kick reversed — invited $targetName back to room")
                                    }.onFailure {
                                        _events.tryEmit("Kick cleared — $targetName can rejoin immediately")
                                    }
                                }
                            }
                        }
                    )
                )
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Could not remove user")
            }
        }
    }

    fun unbanUser(targetUserId: String, actorName: String) {
        val room = (roomState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.unbanUser(room, targetUserId, actorName, _staffCapabilities.value.tier)
                .onSuccess { _events.tryEmit("User unbanned") }
                .onFailure { err -> _events.tryEmit(err.message ?: "Could not unban user") }
        }
    }

    fun redactMessage(message: ChatMessage, actorName: String) {
        val room = (roomState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.redactMessage(room, message, actorName, _staffCapabilities.value.tier)
                .onSuccess { _events.tryEmit("Message redacted") }
                .onFailure { err -> _events.tryEmit(err.message ?: "Could not redact message") }
        }
    }

    fun pinMessage(message: ChatMessage, pinnedByName: String) {
        if (message.id.isBlank() || message.deletedByMod) return
        viewModelScope.launch {
            repository.pinRoomMessage(roomId, message, pinnedByName)
                .onSuccess {
                    _events.tryEmit("Message pinned in room")
                    showUndoWindow(
                        UndoableAction(
                            title = "Message pinned",
                            subtitle = "Staff Mistake Undo",
                            actionLabel = "Unpin",
                            tone = UndoBannerTone.STAFF_MODERATION,
                            onUndo = { unpinMessage() }
                        )
                    )
                }
                .onFailure { err -> _events.tryEmit(err.message ?: "Could not pin message") }
        }
    }

    fun unpinMessage() {
        viewModelScope.launch {
            repository.unpinRoomMessage(roomId)
                .onSuccess { _events.tryEmit("Pinned message removed") }
                .onFailure { err -> _events.tryEmit(err.message ?: "Could not unpin message") }
        }
    }

    fun deleteOwnMessage(message: ChatMessage) {
        if (message.id.isBlank()) return
        viewModelScope.launch {
            repository.deleteOwnRoomMessage(roomId, message)
                .onSuccess { _events.tryEmit("Your message was deleted") }
                .onFailure { err -> _events.tryEmit(err.message ?: "Could not delete message") }
        }
    }

    fun editOwnMessage(
        message: ChatMessage,
        newText: String,
        recordUndo: Boolean = true,
        onSaved: () -> Unit = {}
    ) {
        if (message.id.isBlank()) return
        val previousText = message.text
        viewModelScope.launch {
            repository.editRoomMessage(
                roomId = roomId,
                message = message,
                newText = newText,
                actorTier = _staffCapabilities.value.tier
            ).onSuccess {
                _events.tryEmit("Message updated")
                onSaved()
                if (recordUndo && previousText.isNotBlank() && previousText != newText.trim()) {
                    showUndoWindow(
                        UndoableAction(
                            title = "Message edited",
                            subtitle = "Restore previous wording?",
                            actionLabel = "Undo",
                            tone = UndoBannerTone.FAST_RECOVERY,
                            onUndo = {
                                editOwnMessage(
                                    message = message.copy(text = newText.trim()),
                                    newText = previousText,
                                    recordUndo = false
                                )
                            }
                        )
                    )
                }
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Could not edit message")
            }
        }
    }

    fun submitReport(
        reporterName: String,
        targetUserId: String,
        targetName: String,
        category: ReportCategory,
        details: String
    ) {
        val room = (roomState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.submitSafetyReport(
                room = room,
                reporterName = reporterName,
                targetUserId = targetUserId,
                targetName = targetName,
                category = category,
                details = details
            ).onSuccess {
                _events.tryEmit("Safety report submitted for review")
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Could not submit report")
            }
        }
    }

    fun blockUser(
        targetUserId: String,
        targetName: String,
        currentBlocked: List<String>,
        recordUndo: Boolean = true
    ) {
        viewModelScope.launch {
            repository.setUserBlocked(targetUserId, block = true, currentBlocked = currentBlocked)
                .onSuccess {
                    _events.tryEmit("Blocked $targetName. Their messages are now hidden.")
                    if (recordUndo) {
                        val updatedBlocked = (currentBlocked + targetUserId).distinct()
                        showUndoWindow(
                            UndoableAction(
                                title = "Blocked $targetName",
                                subtitle = "Wrong target?",
                                actionLabel = "Undo",
                                tone = UndoBannerTone.BLOCK_ACTION,
                                onUndo = {
                                    unblockUser(targetUserId, targetName, updatedBlocked, recordUndo = false)
                                }
                            )
                        )
                    }
                }
                .onFailure { err -> _events.tryEmit(err.message ?: "Could not block user") }
        }
    }

    fun unblockUser(
        targetUserId: String,
        targetName: String,
        currentBlocked: List<String>,
        recordUndo: Boolean = true
    ) {
        viewModelScope.launch {
            repository.setUserBlocked(targetUserId, block = false, currentBlocked = currentBlocked)
                .onSuccess {
                    _events.tryEmit("Unblocked $targetName.")
                    if (recordUndo) {
                        val updatedBlocked = currentBlocked.filterNot { it == targetUserId }
                        showUndoWindow(
                            UndoableAction(
                                title = "Unblocked $targetName",
                                subtitle = "Tap Undo to block again",
                                actionLabel = "Undo",
                                tone = UndoBannerTone.BLOCK_ACTION,
                                onUndo = {
                                    blockUser(targetUserId, targetName, updatedBlocked, recordUndo = false)
                                }
                            )
                        )
                    }
                }
                .onFailure { err -> _events.tryEmit(err.message ?: "Could not unblock user") }
        }
    }

    fun closeRoomAsHostOrAdmin(actorName: String, onClosed: () -> Unit) {
        isLeavingVoluntarily = true
        com.example.media.ActiveRoomSessionManager.clearForExplicitRoomExit(roomId)
        com.example.media.AppConnectionShutdownManager.unregisterActiveRoom(roomId)
        viewModelScope.launch {
            withContext(NonCancellable) {
                stopHardwareCapture()
                liveKitManager.disconnect()
                releaseAdminMicPriorityIfHeld()
                val count = (roomState.value as? UiState.Success)?.data?.participantCount ?: 0L
                repository.leaveRoom(roomId, count, _isCurrentlyInvisible.value)
            }
            repository.closeRoom(roomId, actorName)
                .onSuccess { onClosed() }
                .onFailure { err -> _events.tryEmit(err.message ?: "Could not close room") }
        }
    }

    fun leaveRoomAndExit(onLeft: () -> Unit) {
        if (com.example.media.GlobalFloatingVideoManager.isHoldingRoomManager(roomId)) {
            // Keep room LiveKit video session alive while user navigates around the app with floating video
            isLeavingVoluntarily = true
            onLeft()
            return
        }
        isLeavingVoluntarily = true
        com.example.media.ActiveRoomSessionManager.clearForExplicitRoomExit(roomId)
        com.example.media.AppConnectionShutdownManager.unregisterActiveRoom(roomId)
        viewModelScope.launch {
            withContext(NonCancellable) {
                stopHardwareCapture()
                liveKitManager.disconnect()
                releaseAdminMicPriorityIfHeld()
                val count = (roomState.value as? UiState.Success)?.data?.participantCount ?: 0L
                repository.leaveRoom(roomId, count, _isCurrentlyInvisible.value)
            }
            onLeft()
        }
    }

    private suspend fun releaseAdminMicPriorityIfHeld() {
        val roomHasPriority = (roomState.value as? UiState.Success)?.data?.adminMicPriorityActive == true
        if (adminPriorityClaimedByMe || (_staffCapabilities.value.isAdmin && roomHasPriority)) {
            adminPriorityClaimedByMe = false
            repository.setAdminMicPriority(roomId, false)
        }
    }

    private fun stopHardwareCapture() {
        levelSyncJob?.cancel()
        levelSyncJob = null
        voiceMeterEngine.stop()
        roomPttClipRecorder.cancel()
        roomPttClipStartedAtMs = 0L
        viewModelScope.launch {
            liveKitManager.setMicEnabled(false)
            liveKitManager.setCameraEnabled(false)
        }
        _isMicActive.value = false
        com.example.media.UsageQuotaManager.setRoomMicActive(false)
        _isCamActive.value = false
    }

    override fun onCleared() {
        super.onCleared()
        if (com.example.media.GlobalFloatingVideoManager.isHoldingRoomManager(roomId) ||
            com.example.media.ActiveRoomSessionManager.isHoldingRoom(roomId)
        ) {
            levelSyncJob?.cancel()
            levelSyncJob = null
            voiceMeterEngine.stop()
            slowModeJob?.cancel()
            return
        }
        com.example.media.AppConnectionShutdownManager.unregisterActiveRoom(roomId)
        stopHardwareCapture()
        liveKitManager.disconnect()
        slowModeJob?.cancel()
        if (!isLeavingVoluntarily) {
            isLeavingVoluntarily = true
            val count = (roomState.value as? UiState.Success)?.data?.participantCount ?: 0L
            val wasInv = _isCurrentlyInvisible.value
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                runCatching { repository.leaveRoom(roomId, count, wasInv) }
            }
        }
    }

    private companion object {
        const val TAG = "RoomViewModel"
        const val STOP_TIMEOUT_MS = 5000L
    }
}

