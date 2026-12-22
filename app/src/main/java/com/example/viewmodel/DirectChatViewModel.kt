package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DirectChatFastCache
import com.example.data.DirectMessage
import com.example.data.DirectThread
import com.example.data.DmLiveActivityType
import com.example.data.EmployeeRequestCategory
import com.example.data.ProTier
import com.example.data.ReportCategory
import com.example.data.StaffTier
import com.example.data.UiState
import com.example.data.UsageLimitType
import com.example.data.UserProfile
import com.example.data.VoxStageRepository
import com.example.data.WorkOrderPriority
import com.example.data.WorkOrderType
import com.example.data.unwrapFirestoreError
import com.example.media.CallRingtoneEngine
import com.example.media.LivePttSessionManager
import com.example.media.PrivateCallForegroundService
import com.example.media.PrivateVoiceCallSessionManager
import com.example.media.UsageQuotaManager
import io.livekit.android.room.Room
import io.livekit.android.room.track.LocalVideoTrack
import io.livekit.android.room.track.RemoteVideoTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class VideoAudioConsentPrompt(
    val broadcasterUid: String,
    val broadcasterName: String
)

data class PeerAudioJoinPrompt(
    val peerName: String,
    val isBroadcasterSide: Boolean
)

enum class DmVideoJoinMode {
    VIDEO_ONLY,
    LISTEN_ONLY,
    VIDEO_AND_AUDIO
}

data class PendingDmVideoJoinRequest(
    val threadId: String,
    val broadcasterUid: String,
    val broadcasterName: String,
    val joinMode: DmVideoJoinMode,
    val popOutFloating: Boolean = false
)

object PendingDmVideoJoinStore {
    private val _pending = MutableStateFlow<PendingDmVideoJoinRequest?>(null)
    val pending: StateFlow<PendingDmVideoJoinRequest?> = _pending.asStateFlow()

    fun request(req: PendingDmVideoJoinRequest) {
        _pending.value = req
    }

    fun consumeForThread(threadId: String): PendingDmVideoJoinRequest? {
        val cur = _pending.value ?: return null
        if (cur.threadId != threadId) return null
        _pending.value = null
        return cur
    }
}

object PendingDmVoiceCallStore {
    private val _pendingThreadId = MutableStateFlow<String?>(null)
    val pendingThreadId: StateFlow<String?> = _pendingThreadId.asStateFlow()

    fun request(threadId: String) {
        if (threadId.isNotBlank()) {
            _pendingThreadId.value = threadId
        }
    }

    fun consumeForThread(threadId: String): Boolean {
        if (_pendingThreadId.value != threadId) return false
        _pendingThreadId.value = null
        return true
    }
}

class DirectChatViewModel(
    context: Context,
    private val repository: VoxStageRepository,
    val currentUserId: String,
    val threadId: String,
    initialInvisibleOwnerMode: Boolean = false
) : ViewModel() {

    private val appContext = context.applicationContext
    val liveKitRoom: Room
        get() = PrivateVoiceCallSessionManager.getRoom(appContext)

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    val isInCall: StateFlow<Boolean> = combine(
        PrivateVoiceCallSessionManager.activeThreadId,
        PrivateVoiceCallSessionManager.isConnected,
        PrivateVoiceCallSessionManager.isVoiceCallActive,
        PrivateVoiceCallSessionManager.isCamActive
    ) { activeTid, connected, voiceActive, camActive ->
        activeTid == threadId && (connected || voiceActive || camActive)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = PrivateVoiceCallSessionManager.isActiveOnThread(threadId)
    )

    val isConnectingCall: StateFlow<Boolean> = combine(
        PrivateVoiceCallSessionManager.activeThreadId,
        PrivateVoiceCallSessionManager.isConnecting
    ) { activeTid, connecting ->
        activeTid == threadId && connecting
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = false
    )

    val isMicActive: StateFlow<Boolean> = combine(
        PrivateVoiceCallSessionManager.activeThreadId,
        PrivateVoiceCallSessionManager.isMicActive
    ) { activeTid, mic ->
        activeTid == threadId && mic
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = PrivateVoiceCallSessionManager.activeThreadId.value == threadId &&
            PrivateVoiceCallSessionManager.isMicActive.value
    )

    val isListenOnlyVoiceCall: StateFlow<Boolean> = combine(
        PrivateVoiceCallSessionManager.activeThreadId,
        PrivateVoiceCallSessionManager.isListenOnlyVoiceCall,
        PrivateVoiceCallSessionManager.isMicActive
    ) { activeTid, listenOnly, mic ->
        activeTid == threadId && listenOnly && !mic
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = PrivateVoiceCallSessionManager.activeThreadId.value == threadId &&
            PrivateVoiceCallSessionManager.isListenOnlyVoiceCall.value &&
            !PrivateVoiceCallSessionManager.isMicActive.value
    )

    val isCamActive: StateFlow<Boolean> = combine(
        PrivateVoiceCallSessionManager.activeThreadId,
        PrivateVoiceCallSessionManager.isCamActive
    ) { activeTid, cam ->
        activeTid == threadId && cam
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = PrivateVoiceCallSessionManager.activeThreadId.value == threadId &&
            PrivateVoiceCallSessionManager.isCamActive.value
    )

    val localVideoTrack: StateFlow<LocalVideoTrack?> = combine(
        PrivateVoiceCallSessionManager.activeThreadId,
        PrivateVoiceCallSessionManager.localVideoTrack
    ) { activeTid, track ->
        if (activeTid == threadId) track else null
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = if (PrivateVoiceCallSessionManager.activeThreadId.value == threadId) {
            PrivateVoiceCallSessionManager.localVideoTrack.value
        } else null
    )

    val remoteVideoTracks: StateFlow<Map<String, RemoteVideoTrack>> = combine(
        PrivateVoiceCallSessionManager.activeThreadId,
        PrivateVoiceCallSessionManager.remoteVideoTracks
    ) { activeTid, tracks ->
        if (activeTid == threadId) tracks else emptyMap()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = if (PrivateVoiceCallSessionManager.activeThreadId.value == threadId) {
            PrivateVoiceCallSessionManager.remoteVideoTracks.value
        } else emptyMap()
    )

    val remoteVideoStreams: StateFlow<List<com.example.media.RemoteVideoStream>> = combine(
        PrivateVoiceCallSessionManager.activeThreadId,
        PrivateVoiceCallSessionManager.remoteVideoStreams
    ) { activeTid, streams ->
        if (activeTid == threadId) streams else emptyList()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = if (PrivateVoiceCallSessionManager.activeThreadId.value == threadId) {
            PrivateVoiceCallSessionManager.remoteVideoStreams.value
        } else emptyList()
    )

    private val _useFrontCamera = MutableStateFlow(true)
    val useFrontCamera: StateFlow<Boolean> = _useFrontCamera.asStateFlow()

    private val _watchingVideoUserId = MutableStateFlow<String?>(null)
    val watchingVideoUserId: StateFlow<String?> = _watchingVideoUserId.asStateFlow()

    private val _pendingVideoAudioConsent = MutableStateFlow<VideoAudioConsentPrompt?>(null)
    val pendingVideoAudioConsent: StateFlow<VideoAudioConsentPrompt?> = _pendingVideoAudioConsent.asStateFlow()

    private val _pendingPeerAudioJoinPrompt = MutableStateFlow<PeerAudioJoinPrompt?>(null)
    val pendingPeerAudioJoinPrompt: StateFlow<PeerAudioJoinPrompt?> = _pendingPeerAudioJoinPrompt.asStateFlow()
    private var suppressedPeerAudioPromptUntilSilent: Boolean = false

    val remoteCallSpeakerName: StateFlow<String?> = combine(
        PrivateVoiceCallSessionManager.activeThreadId,
        PrivateVoiceCallSessionManager.remoteActiveSpeakerName
    ) { activeTid, speaker ->
        if (activeTid == threadId) speaker else null
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = null
    )

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _isInvisibleOwnerMode = MutableStateFlow(initialInvisibleOwnerMode)
    val isInvisibleOwnerMode: StateFlow<Boolean> = _isInvisibleOwnerMode.asStateFlow()

    private val _hasServerVerifiedThreadSnapshot = MutableStateFlow(false)
    val hasServerVerifiedThreadSnapshot: StateFlow<Boolean> = _hasServerVerifiedThreadSnapshot.asStateFlow()

    private val _isOutgoingRinging = MutableStateFlow(false)
    val isOutgoingRinging: StateFlow<Boolean> = _isOutgoingRinging.asStateFlow()

    private val _outgoingCallId = MutableStateFlow<String?>(null)
    val outgoingCallId: StateFlow<String?> = _outgoingCallId.asStateFlow()

    private var outgoingCallerDisplayName: String = "Member"
    private var outgoingRingTimeoutJob: Job? = null

    private var typingAutoClearJob: Job? = null
    private var liveActivityHeartbeatJob: Job? = null
    private var activityPublishJob: Job? = null
    private var hasPendingActivitySync: Boolean = false
    private var lastActivityHeartbeatMs: Long = 0L
    private var lastPublishedActivity: DmLiveActivityType? = null
    private var isLocallyTyping: Boolean = false
    private var isLocallyRecordingPtt: Boolean = false
    private var isLocallyListeningClip: Boolean = false
    private var listeningClipDurationMs: Long = 0L
    private var listeningClipStartedAtMs: Long = 0L
    private var isLocallyMarkedBroadcastingVideo: Boolean = false
    private var lastCameraBroadcasterName: String = ""
    private var lastCameraBroadcasterTier: StaffTier = StaffTier.USER
    private var lastCameraBroadcasterDisplayedTier: StaffTier = StaffTier.USER
    private var lastPromptedVideoBroadcasterUid: String? = null

    fun initOwnerMonitorMode(initialInvisible: Boolean) {
        _isInvisibleOwnerMode.value = initialInvisible
        if (initialInvisible) {
            clearTypingNow()
        }
    }

    fun setInvisibleOwnerMode(invisible: Boolean) {
        _isInvisibleOwnerMode.value = invisible
        if (invisible) {
            clearTypingNow()
        }
        _snackbarEvents.tryEmit(
            if (invisible) "Switched to Invisible Mode — sub-accounts cannot see you."
            else "Switched to Visible Mode — your messages will appear visibly as Company Owner."
        )
    }

    private fun isActivityBroadcastBlocked(): Boolean {
        val thread = (threadState.value as? UiState.Success)?.data
        return thread == null ||
            thread.voxOfficial ||
            thread.hasAnyBlock() ||
            thread.isUserKicked(currentUserId) ||
            thread.isBannedInGroup(currentUserId) ||
            thread.isBouncedInGroup(currentUserId) ||
            thread.isMutedInGroup(currentUserId) ||
            _isInvisibleOwnerMode.value
    }

    private fun desiredLocalActivity(): DmLiveActivityType? = when {
        isLocallyRecordingPtt -> DmLiveActivityType.RECORDING_PTT
        isLocallyListeningClip -> DmLiveActivityType.LISTENING_CLIP
        isLocallyTyping -> DmLiveActivityType.TYPING
        else -> null
    }

    private fun computeCustomTtlMsFor(activity: DmLiveActivityType): Long? {
        if (activity != DmLiveActivityType.LISTENING_CLIP) return null
        val totalMs = listeningClipDurationMs
        if (totalMs <= 0L) return 5_000L
        val elapsedMs = (System.currentTimeMillis() - listeningClipStartedAtMs).coerceAtLeast(0L)
        val remainingMs = (totalMs - elapsedMs).coerceAtLeast(0L)
        return (remainingMs + 900L).coerceIn(1_500L, 6_000L)
    }

    private fun scheduleSerializedActivityPublish() {
        hasPendingActivitySync = true
        if (activityPublishJob?.isActive == true) return
        activityPublishJob = viewModelScope.launch {
            while (hasPendingActivitySync) {
                hasPendingActivitySync = false
                var target = if (isActivityBroadcastBlocked()) null else desiredLocalActivity()
                var customTtlMs: Long? = null
                if (target == DmLiveActivityType.LISTENING_CLIP && listeningClipDurationMs > 0L) {
                    val elapsedMs = (System.currentTimeMillis() - listeningClipStartedAtMs).coerceAtLeast(0L)
                    val remainingMs = listeningClipDurationMs - elapsedMs
                    if (remainingMs <= 150L) {
                        isLocallyListeningClip = false
                        listeningClipDurationMs = 0L
                        listeningClipStartedAtMs = 0L
                        target = if (isActivityBroadcastBlocked()) null else desiredLocalActivity()
                    } else {
                        customTtlMs = (remainingMs + 900L).coerceIn(1_500L, 6_000L)
                    }
                } else if (target != null) {
                    customTtlMs = computeCustomTtlMsFor(target)
                }
                if (target == null && lastPublishedActivity == null) {
                    continue
                }
                lastPublishedActivity = target
                lastActivityHeartbeatMs = if (target != null) System.currentTimeMillis() else 0L
                repository.setDirectThreadActivity(
                    threadId = threadId,
                    activityType = target,
                    customTtlMs = customTtlMs
                )
                // Re-check immediately after the network call in case local state changed while in flight
                val latestDesired = if (isActivityBroadcastBlocked()) null else desiredLocalActivity()
                if (latestDesired != target) {
                    hasPendingActivitySync = true
                }
            }
        }
    }

    private fun syncLocalLiveActivity(forcePublish: Boolean = false) {
        val desired = if (isActivityBroadcastBlocked()) null else desiredLocalActivity()
        if (desired == null) {
            liveActivityHeartbeatJob?.cancel()
            liveActivityHeartbeatJob = null
            if (lastPublishedActivity != null || activityPublishJob?.isActive == true) {
                scheduleSerializedActivityPublish()
            }
            return
        }
        val now = System.currentTimeMillis()
        val needsPublish = forcePublish ||
            lastPublishedActivity != desired ||
            (now - lastActivityHeartbeatMs) >= TYPING_HEARTBEAT_INTERVAL_MS
        if (needsPublish) {
            scheduleSerializedActivityPublish()
        }
        if (desired == DmLiveActivityType.RECORDING_PTT ||
            desired == DmLiveActivityType.LISTENING_CLIP
        ) {
            if (liveActivityHeartbeatJob?.isActive != true) {
                liveActivityHeartbeatJob = viewModelScope.launch {
                    while (true) {
                        val currentDesired = if (isActivityBroadcastBlocked()) null else desiredLocalActivity()
                        val intervalMs = if (currentDesired == DmLiveActivityType.LISTENING_CLIP) 2_500L else 4_500L
                        delay(intervalMs)
                        val activeNow = if (isActivityBroadcastBlocked()) null else desiredLocalActivity()
                        if (activeNow != DmLiveActivityType.RECORDING_PTT &&
                            activeNow != DmLiveActivityType.LISTENING_CLIP
                        ) {
                            break
                        }
                        if (activeNow == DmLiveActivityType.LISTENING_CLIP && listeningClipDurationMs > 0L) {
                            val elapsedMs = System.currentTimeMillis() - listeningClipStartedAtMs
                            if (elapsedMs >= listeningClipDurationMs) {
                                isLocallyListeningClip = false
                                listeningClipDurationMs = 0L
                                listeningClipStartedAtMs = 0L
                                scheduleSerializedActivityPublish()
                                break
                            }
                        }
                        scheduleSerializedActivityPublish()
                    }
                }
            }
        } else {
            liveActivityHeartbeatJob?.cancel()
            liveActivityHeartbeatJob = null
        }
    }

    fun onDraftTextChanged(text: String, suppressed: Boolean = false) {
        if (suppressed || isActivityBroadcastBlocked() || text.isBlank()) {
            typingAutoClearJob?.cancel()
            typingAutoClearJob = null
            if (isLocallyTyping) {
                isLocallyTyping = false
                syncLocalLiveActivity(forcePublish = true)
            }
            return
        }
        typingAutoClearJob?.cancel()
        typingAutoClearJob = viewModelScope.launch {
            delay(TYPING_IDLE_CLEAR_MS)
            if (isLocallyTyping) {
                isLocallyTyping = false
                syncLocalLiveActivity(forcePublish = true)
            }
        }
        isLocallyTyping = true
        syncLocalLiveActivity()
    }

    fun setRecordingPttActivity(active: Boolean, suppressed: Boolean = false) {
        val next = active && !suppressed && !isActivityBroadcastBlocked()
        if (isLocallyRecordingPtt == next) return
        isLocallyRecordingPtt = next
        syncLocalLiveActivity(forcePublish = true)
    }

    fun setListeningClipActivity(
        active: Boolean,
        suppressed: Boolean = false,
        clipDurationMs: Long = 0L
    ) {
        val next = active && !suppressed && !isActivityBroadcastBlocked()
        val safeDurMs = if (next) clipDurationMs.coerceAtLeast(0L) else 0L
        if (isLocallyListeningClip == next && (!next || listeningClipDurationMs == safeDurMs)) return
        isLocallyListeningClip = next
        listeningClipDurationMs = safeDurMs
        listeningClipStartedAtMs = if (next) System.currentTimeMillis() else 0L
        syncLocalLiveActivity(forcePublish = true)
    }

    fun clearTypingNow(useExternalScope: Boolean = false) {
        typingAutoClearJob?.cancel()
        typingAutoClearJob = null
        liveActivityHeartbeatJob?.cancel()
        liveActivityHeartbeatJob = null
        activityPublishJob?.cancel()
        activityPublishJob = null
        hasPendingActivitySync = false
        val hadAnyPublished = lastPublishedActivity != null ||
            isLocallyTyping ||
            isLocallyRecordingPtt ||
            isLocallyListeningClip
        isLocallyTyping = false
        isLocallyRecordingPtt = false
        isLocallyListeningClip = false
        listeningClipDurationMs = 0L
        listeningClipStartedAtMs = 0L
        lastPublishedActivity = null
        lastActivityHeartbeatMs = 0L
        if (!hadAnyPublished) return
        val targetScope = if (useExternalScope) {
            CoroutineScope(SupervisorJob() + Dispatchers.IO)
        } else {
            viewModelScope
        }
        targetScope.launch {
            runCatching { repository.setDirectThreadActivity(threadId, activityType = null) }
        }
    }

    private val initialCachedThread: DirectThread? = DirectChatFastCache.getThread(currentUserId, threadId)
    private val initialCachedMessages: List<DirectMessage>? = DirectChatFastCache.getMessages(currentUserId, threadId)

    private fun resolveAccessMode(thread: DirectThread?): Pair<String, Boolean> {
        if (thread == null) return "" to false
        val asCompanyOwner = if (!thread.isGroup &&
            thread.companyOwnerId == currentUserId &&
            !thread.participantIds.contains(currentUserId)
        ) {
            currentUserId
        } else {
            ""
        }
        val asGroupStaffMod = thread.hasStaffAccessOpen() &&
            !thread.participantIds.contains(currentUserId)
        return asCompanyOwner to asGroupStaffMod
    }

    private val autoRevertedTwoUserGroupIds = mutableSetOf<String>()

    val threadState: StateFlow<UiState<DirectThread?>> = repository.observeDirectThreadWithMeta(threadId)
        .map<VoxStageRepository.ObservedDirectThread, UiState<DirectThread?>> { observed ->
            if (!observed.isFromCache) {
                _hasServerVerifiedThreadSnapshot.value = true
                val liveThread = observed.thread
                if (liveThread != null &&
                    liveThread.shouldRevertGroupToDirectDm() &&
                    liveThread.participantIds.contains(currentUserId) &&
                    autoRevertedTwoUserGroupIds.add(liveThread.id)
                ) {
                    viewModelScope.launch {
                        repository.revertTwoUserGroupDmToDirect(liveThread)
                            .onFailure { autoRevertedTwoUserGroupIds.remove(liveThread.id) }
                    }
                }
            }
            UiState.Success(observed.thread)
        }
        .catch { err ->
            val root = unwrapFirestoreError(err)
            Log.w(TAG, "Error observing direct thread $threadId", root)
            val fallback = DirectChatFastCache.getThread(currentUserId, threadId) ?: initialCachedThread
            if (fallback != null) {
                emit(UiState.Success(fallback))
            } else {
                emit(UiState.Error(root.message ?: "Failed to open chat"))
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = if (initialCachedThread != null) {
                UiState.Success(initialCachedThread)
            } else {
                UiState.Loading
            }
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val messagesState: StateFlow<UiState<List<DirectMessage>>> = threadState
        .map { state ->
            val access = when (state) {
                // Start observing messages immediately in parallel instead of waiting for threadState
                // to roundtrip from Firestore first.
                is UiState.Loading -> resolveAccessMode(initialCachedThread)
                is UiState.Error -> "" to false
                is UiState.Success -> resolveAccessMode(state.data)
            }
            val isGiftReceived = DirectThread.isGiftReceivedThreadId(threadId)
            val isVoxOfficial = !isGiftReceived && (
                threadId.startsWith("vox_official_") ||
                (state as? UiState.Success)?.data?.voxOfficial == true ||
                initialCachedThread?.voxOfficial == true
            )
            Triple(access.first, access.second, isVoxOfficial)
        }
        .distinctUntilChanged()
        .flatMapLatest { (asCompanyOwnerId, asBusinessStaffHelper, isVoxOfficial) ->
            val baseMessagesFlow = repository.observeDirectMessages(
                threadId = threadId,
                asCompanyOwnerId = asCompanyOwnerId,
                asBusinessStaffHelper = asBusinessStaffHelper
            )
            val effectiveMessagesFlow = if (isVoxOfficial) {
                combine(baseMessagesFlow, repository.observeVoxOfficialReactions()) { msgs, sharedByKey ->
                    if (sharedByKey.isEmpty()) {
                        msgs
                    } else {
                        msgs.map { msg ->
                            val shared = sharedByKey[VoxStageRepository.voxOfficialReactionKey(msg)].orEmpty()
                            if (shared.isEmpty()) {
                                msg
                            } else {
                                msg.copy(reactionsByUserId = msg.reactionsByUserId + shared)
                            }
                        }
                    }
                }
            } else {
                baseMessagesFlow
            }
            effectiveMessagesFlow
                .map<List<DirectMessage>, UiState<List<DirectMessage>>> { UiState.Success(it) }
                .catch { err ->
                    val root = unwrapFirestoreError(err)
                    Log.w(TAG, "Error observing direct messages $threadId", root)
                    val fallback = DirectChatFastCache.getMessages(currentUserId, threadId)
                    if (fallback != null) {
                        emit(UiState.Success(fallback))
                    } else {
                        emit(UiState.Error(root.message ?: "Failed to load messages"))
                    }
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = if (initialCachedMessages != null) {
                UiState.Success(initialCachedMessages)
            } else {
                UiState.Loading
            }
        )

    init {
        viewModelScope.launch {
            runCatching {
                PrivateCallForegroundService.endCallEvents.collect { endedThreadId ->
                    if (endedThreadId == threadId && (isInCall.value || _isOutgoingRinging.value)) {
                        endCall()
                    }
                }
            }
        }
        viewModelScope.launch {
            runCatching {
                threadState.collect { state ->
                    val thread = (state as? UiState.Success)?.data ?: return@collect
                    handleVoiceCallSignalUpdate(thread)
                }
            }
        }
        viewModelScope.launch {
            combine(
                PrivateVoiceCallSessionManager.activeThreadId,
                isCamActive,
                watchingVideoUserId,
                isMicActive,
                isListenOnlyVoiceCall
            ) { activeTid, cam, watchingUid, mic, listenOnly ->
                listOf(activeTid == threadId, cam, watchingUid != null, mic, listenOnly)
            }.combine(PrivateVoiceCallSessionManager.hasRemoteAudioTrack) { flags, hasRemoteAudio ->
                flags to hasRemoteAudio
            }.collect { (flags, hasRemoteAudio) ->
                val activeHere = flags[0]
                val cam = flags[1]
                val watching = flags[2]
                val mic = flags[3]
                val listenOnly = flags[4]
                if (!hasRemoteAudio || !activeHere || mic || listenOnly || (!cam && watching.not())) {
                    if (!hasRemoteAudio) {
                        suppressedPeerAudioPromptUntilSilent = false
                    }
                    if (_pendingPeerAudioJoinPrompt.value != null) {
                        _pendingPeerAudioJoinPrompt.value = null
                    }
                } else if (!suppressedPeerAudioPromptUntilSilent &&
                    !PrivateVoiceCallSessionManager.isExplicitVoiceCall.value &&
                    LivePttSessionManager.activeThreadId.value != threadId &&
                    _pendingPeerAudioJoinPrompt.value == null
                ) {
                    _pendingPeerAudioJoinPrompt.value = PeerAudioJoinPrompt(
                        peerName = currentPeerTitle().ifBlank { "Partner" },
                        isBroadcasterSide = cam
                    )
                }
            }
        }
    }

    private fun handleVoiceCallSignalUpdate(thread: DirectThread) {
        if (thread.id.isBlank()) return
        if (runCatching { thread.isLivePttInviteSignal() }.getOrDefault(false)) return
        val pendingOutId = _outgoingCallId.value
        if (!pendingOutId.isNullOrBlank() && thread.voiceCallId == pendingOutId) {
            when (thread.voiceCallState) {
                DirectThread.VOICE_CALL_ACTIVE -> {
                    val peerAccepted = thread.voiceCallAcceptedByIds.any { it != currentUserId }
                    if (peerAccepted) {
                        clearLocalOutgoingRingState(stopTone = true)
                        connectAcceptedVoiceCall(
                            myName = outgoingCallerDisplayName,
                            callId = pendingOutId,
                            thread = thread
                        )
                    }
                }
                DirectThread.VOICE_CALL_REJECTED -> {
                    clearLocalOutgoingRingState(stopTone = true)
                    val peer = thread.displayTitle(currentUserId).ifBlank { "User" }
                    _snackbarEvents.tryEmit("$peer declined your voice call.")
                }
                DirectThread.VOICE_CALL_ENDED -> {
                    clearLocalOutgoingRingState(stopTone = true)
                }
            }
        } else if (
            !thread.isGroup && (
                PrivateVoiceCallSessionManager.isActiveOnThread(threadId) ||
                    isCamActive.value ||
                    _watchingVideoUserId.value != null
                )
        ) {
            val activeCid = PrivateVoiceCallSessionManager.activeVoiceCallId.value
            val sessionStartedAt = PrivateVoiceCallSessionManager.sessionStartedAtMillis.value
            val callMatches = !activeCid.isNullOrBlank() && thread.voiceCallId == activeCid
            val matchesRemoteHangup = thread.voiceCallState == DirectThread.VOICE_CALL_ENDED &&
                thread.voiceCallCallerId.isNotBlank() &&
                thread.voiceCallCallerId != currentUserId &&
                thread.voiceCallStartedAtMillis > 0L &&
                (sessionStartedAt <= 0L || thread.voiceCallStartedAtMillis >= sessionStartedAt - 3_000L)
            val isEndedOrRejected = thread.voiceCallState == DirectThread.VOICE_CALL_ENDED ||
                thread.voiceCallState == DirectThread.VOICE_CALL_REJECTED
            if ((callMatches && isEndedOrRejected) || matchesRemoteHangup) {
                CallRingtoneEngine.stopAll()
                com.example.media.GlobalFloatingVideoManager.clearFloatingStateOnly(threadId)
                clearVideoBroadcastingNow(useExternalScope = false)
                _watchingVideoUserId.value = null
                _pendingVideoAudioConsent.value = null
                lastPromptedVideoBroadcasterUid = null
                val restoredPtt = PrivateVoiceCallSessionManager.endCallForThread(appContext, threadId)
                _snackbarEvents.tryEmit(
                    if (restoredPtt) "Call ended — Push-to-Talk connections restored."
                    else "Call ended."
                )
            }
        }
    }

    private fun clearLocalOutgoingRingState(stopTone: Boolean) {
        outgoingRingTimeoutJob?.cancel()
        outgoingRingTimeoutJob = null
        _isOutgoingRinging.value = false
        _outgoingCallId.value = null
        if (stopTone) {
            CallRingtoneEngine.stopAll()
        }
    }

    private fun connectAcceptedVoiceCall(
        myName: String,
        callId: String,
        thread: DirectThread
    ) {
        val isGroupAdminHere = thread.isGroupAdmin(currentUserId)
        viewModelScope.launch {
            _pendingVideoAudioConsent.value = null
            // End ALL live PTT connections across the app while the voice call is active;
            // they are saved and automatically turned back on when the voice call ends.
            LivePttSessionManager.pauseAllPttForVoiceCall(appContext)
            PrivateVoiceCallSessionManager.setActiveVoiceCallId(callId)
            val connected = ensureCallConnected(
                myName = myName,
                markAsVoiceCall = true,
                isExplicitVoiceCall = true,
                isListenOnly = false,
                startForegroundService = true
            )
            if (!connected) {
                PrivateVoiceCallSessionManager.setActiveVoiceCallId(null)
                LivePttSessionManager.resumePausedPttAfterVoiceCall(appContext)
                return@launch
            }
            PrivateVoiceCallSessionManager.setActiveVoiceCallId(callId)
            PrivateVoiceCallSessionManager.setRemoteAudioMuted(appContext, false)
            PrivateVoiceCallSessionManager.setMicEnabled(
                context = appContext,
                threadId = threadId,
                peerName = currentPeerTitle(),
                enabled = true,
                markExplicitVoiceCall = true
            )
            if (isGroupAdminHere) {
                repository.setGroupDmAdminTalking(threadId, true)
            }
            val peer = thread.displayTitle(currentUserId).ifBlank { "Private Chat" }
            _snackbarEvents.tryEmit(
                if (isGroupAdminHere) "Voice call connected with $peer (Admin Priority Mic LIVE)"
                else "Voice call connected with $peer"
            )
        }
    }

    fun startOutgoingVoiceCall(myName: String) {
        if (isConnectingCall.value || _isOutgoingRinging.value) return
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        if (thread.voxOfficial || thread.hasAnyBlock() || thread.isUserKicked(currentUserId)) {
            _snackbarEvents.tryEmit("Voice calls are not available in this chat.")
            return
        }
        val (allowed, reason) = PrivateVoiceCallSessionManager.canStartOrJoinVoiceCall(threadId)
        if (!allowed) {
            _snackbarEvents.tryEmit(reason ?: "You can only be in 1 phone voice call at a time.")
            return
        }
        val (voiceQuotaOk, voiceQuotaMsg) = com.example.media.UsageQuotaManager.canUseVoiceCall(triggerPrompt = true)
        if (!voiceQuotaOk) {
            _snackbarEvents.tryEmit(voiceQuotaMsg ?: "Voice call limit reached.")
            return
        }
        if (thread.isBlockedByGroupAdminTalking(currentUserId)) {
            _snackbarEvents.tryEmit("Group DM Admin has priority mic — please wait until they finish speaking.")
            return
        }
        val safeName = myName.trim().ifBlank { "Member" }
        outgoingCallerDisplayName = safeName
        viewModelScope.launch {
            val peerUid = if (!thread.isGroup) thread.otherUserId(currentUserId) else ""
            if (peerUid.isNotBlank()) {
                val peerDnd = thread.isPttDndEnabledFor(peerUid) || repository.isUserOnDoNotDisturb(peerUid)
                if (peerDnd) {
                    val peerLabel = thread.otherName(currentUserId).ifBlank { "This user" }
                    _snackbarEvents.tryEmit("$peerLabel has Do Not Disturb mode ON — voice call couldn't go through.")
                    runCatching {
                        repository.sendDirectMessage(
                            thread = thread,
                            senderName = safeName,
                            senderTier = StaffTier.USER,
                            text = com.example.notifications.DND_MISSED_VOICE_CALL_PREFIX
                        )
                    }
                    return@launch
                }
            }
            repository.startDirectThreadVoiceCallRing(thread, safeName)
                .onSuccess { callId ->
                    _outgoingCallId.value = callId
                    _isOutgoingRinging.value = true
                    CallRingtoneEngine.startOutgoingRingback(appContext, callId)
                    outgoingRingTimeoutJob?.cancel()
                    outgoingRingTimeoutJob = viewModelScope.launch {
                        delay(OUTGOING_RING_TIMEOUT_MS)
                        if (_isOutgoingRinging.value && _outgoingCallId.value == callId) {
                            cancelOutgoingVoiceCall(timedOut = true)
                        }
                    }
                    val peer = thread.displayTitle(currentUserId).ifBlank { "Private Chat" }
                    _snackbarEvents.tryEmit("Ringing $peer…")
                }
                .onFailure { err ->
                    clearLocalOutgoingRingState(stopTone = true)
                    _snackbarEvents.tryEmit(err.message ?: "Could not start voice call")
                }
        }
    }

    fun cancelOutgoingVoiceCall(timedOut: Boolean = false) {
        val thread = (threadState.value as? UiState.Success)?.data
        val callId = _outgoingCallId.value ?: thread?.voiceCallId?.takeIf {
            thread.isOutgoingVoiceCallRingingFor(currentUserId)
        }
        clearLocalOutgoingRingState(stopTone = true)
        if (thread != null && !callId.isNullOrBlank()) {
            viewModelScope.launch {
                repository.endDirectThreadVoiceCall(
                    thread = thread,
                    expectedCallId = callId,
                    endedByName = outgoingCallerDisplayName,
                    wasMissed = !thread.isGroup
                )
            }
        }
        _snackbarEvents.tryEmit(
            if (timedOut) "No answer — call timed out."
            else "Call cancelled."
        )
    }

    fun acceptIncomingVoiceCall(myName: String) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        val (allowed, reason) = PrivateVoiceCallSessionManager.canStartOrJoinVoiceCall(threadId)
        if (!allowed) {
            _snackbarEvents.tryEmit(reason ?: "You can only be in 1 phone voice call at a time.")
            return
        }
        val (voiceQuotaOk, voiceQuotaMsg) = com.example.media.UsageQuotaManager.canUseVoiceCall(triggerPrompt = true)
        if (!voiceQuotaOk) {
            _snackbarEvents.tryEmit(voiceQuotaMsg ?: "Voice call limit reached.")
            return
        }
        CallRingtoneEngine.stopAll()
        val safeName = myName.trim().ifBlank { "Member" }
        val callId = thread.voiceCallId
        viewModelScope.launch {
            repository.acceptDirectThreadVoiceCall(thread)
                .onSuccess {
                    connectAcceptedVoiceCall(
                        myName = safeName,
                        callId = callId,
                        thread = thread
                    )
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not accept voice call")
                }
        }
    }

    fun rejectIncomingVoiceCall() {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        CallRingtoneEngine.stopAll()
        viewModelScope.launch {
            repository.rejectDirectThreadVoiceCall(thread)
                .onSuccess {
                    _snackbarEvents.tryEmit("Voice call declined.")
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not decline voice call")
                }
        }
    }

    private val purgedMessageIds = mutableSetOf<String>()

    private data class PresenceAnnouncementInfo(
        val thread: DirectThread,
        val displayName: String,
        val displayedTier: StaffTier
    )

    private var hasAnnouncedEnter = false
    private var latestPresenceInfo: PresenceAnnouncementInfo? = null

    fun announceEnterIfNeeded(
        thread: DirectThread?,
        displayName: String,
        displayedTier: StaffTier,
        isInvisible: Boolean
    ) {
        // Private DMs and Group DMs do not post user enter/exit presence notices.
        return
    }

    private var hasMarkedReadThisSession = false

    fun markReadIfNeeded(thread: DirectThread?, sendReadReceipt: Boolean = true) {
        if (thread == null) return
        if (_isInvisibleOwnerMode.value || !thread.participantIds.contains(currentUserId)) return
        val needsClearUnread = thread.isUnreadFor(currentUserId)
        val allowReceipt = sendReadReceipt && thread.isReadReceiptsEnabledFor(currentUserId)
        val threadUpdatedMs = thread.updatedAt?.toDate()?.time ?: 0L
        val myLastReadMs = thread.lastReadMillisFor(currentUserId)
        val needsReceipt = allowReceipt &&
            thread.lastMessageSenderId.isNotBlank() &&
            thread.lastMessageSenderId != currentUserId &&
            (needsClearUnread || myLastReadMs < threadUpdatedMs)
        val needsAckChirp = thread.hasActivePriorityChirpFor(currentUserId)
        if (!needsClearUnread && !needsReceipt && !needsAckChirp) return
        hasMarkedReadThisSession = true
        viewModelScope.launch {
            repository.markDirectThreadRead(thread, sendReadReceipt = sendReadReceipt)
        }
    }

    fun setDisappearingDuration(durationSec: Long) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.setDirectThreadDisappearingDuration(thread, durationSec)
                .onSuccess {
                    val label = DirectThread.formatDisappearingDuration(durationSec)
                    val msg = if (durationSec > 0L) {
                        "Disappearing messages set to $label for new messages."
                    } else {
                        "Disappearing messages turned off."
                    }
                    _snackbarEvents.tryEmit(msg)
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not update disappearing timer")
                }
        }
    }

    fun setReadReceiptsEnabled(enabled: Boolean) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.setDirectThreadReadReceiptsEnabled(thread, enabled)
                .onSuccess {
                    _snackbarEvents.tryEmit(
                        if (enabled) "Read receipts enabled for this chat."
                        else "Read receipts hidden for this chat."
                    )
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not update read receipts")
                }
        }
    }

    fun purgeExpiredSentMessages(
        messages: List<DirectMessage>,
        pinnedMessageIds: Set<String> = emptySet(),
        sessionProtectedIds: Set<String> = emptySet(),
        isAdmin: Boolean = false,
        nowMs: Long
    ) {
        // Never purge expired messages until the thread metadata (including pinnedMessageIds) has loaded.
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        val effectivePinnedIds = (thread.allPinnedMessageIds() + pinnedMessageIds).toSet()
        val unreadProtectedIds = DirectMessage.computeUnreadProtectedTailIds(
            messages = messages,
            thread = thread,
            currentUserId = currentUserId,
            nowMs = nowMs,
            includeRemoteReadGrace = true
        )
        val isOfficial = thread.voxOfficial
        val expiredDeletable = messages.filter { msg ->
            if (msg.isSaved) return@filter false
            if (effectivePinnedIds.contains(msg.id)) return@filter false
            if (unreadProtectedIds.contains(msg.id) || sessionProtectedIds.contains(msg.id)) return@filter false
            val canDelete = isAdmin ||
                (!isOfficial && currentUserId in msg.participantIds) ||
                (msg.senderId == currentUserId && msg.senderTierEnum() != StaffTier.ADMIN) ||
                (msg.companyOwnerId.isNotBlank() && msg.companyOwnerId == currentUserId)
            canDelete &&
                msg.isExpired(nowMs, isPinned = false) &&
                msg.id.isNotBlank() &&
                purgedMessageIds.add(msg.id)
        }
        if (expiredDeletable.isEmpty()) return
        viewModelScope.launch {
            expiredDeletable.forEach { msg ->
                repository.deleteDirectMessage(threadId, msg.id)
            }
        }
    }

    /**
     * Called when leaving the DM screen so any expired messages that were held visible while
     * the current user was reading them can now auto-delete once read by all recipients.
     */
    fun purgeReadExpiredMessagesOnExit(isAdmin: Boolean = false) {
        if (!hasMarkedReadThisSession || _isInvisibleOwnerMode.value) return
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        val messages = (messagesState.value as? UiState.Success)?.data.orEmpty()
        if (messages.isEmpty()) return
        val nowMs = System.currentTimeMillis()
        val effectiveThread = thread.copy(
            unreadByUserIds = thread.unreadByUserIds.filter { it != currentUserId }
        )
        val effectivePinnedIds = effectiveThread.allPinnedMessageIds().toSet()
        val stillUnreadProtectedIds = DirectMessage.computeUnreadProtectedTailIds(
            messages = messages,
            thread = effectiveThread,
            currentUserId = currentUserId,
            nowMs = nowMs,
            includeRemoteReadGrace = true
        )
        val isOfficial = effectiveThread.voxOfficial
        val expiredDeletable = messages.filter { msg ->
            if (msg.isSaved) return@filter false
            if (effectivePinnedIds.contains(msg.id)) return@filter false
            if (stillUnreadProtectedIds.contains(msg.id)) return@filter false
            val canDelete = isAdmin ||
                (!isOfficial && currentUserId in msg.participantIds) ||
                (msg.senderId == currentUserId && msg.senderTierEnum() != StaffTier.ADMIN) ||
                (msg.companyOwnerId.isNotBlank() && msg.companyOwnerId == currentUserId)
            canDelete &&
                msg.isExpired(nowMs, isPinned = false) &&
                msg.id.isNotBlank() &&
                purgedMessageIds.add(msg.id)
        }
        if (expiredDeletable.isEmpty()) return
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            expiredDeletable.forEach { msg ->
                runCatching { repository.deleteDirectMessage(threadId, msg.id) }
            }
        }
    }

    fun purgeConsumedViewOnceSnapsIfNeeded(
        messages: List<DirectMessage>,
        isGroup: Boolean
    ) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        val pinnedIds = thread.allPinnedMessageIds()
        val consumedMine = messages.filter { msg ->
            msg.id.isNotBlank() &&
                !msg.isSaved &&
                !pinnedIds.contains(msg.id) &&
                msg.senderId == currentUserId &&
                msg.isViewOnceConsumedForSender(isGroup) &&
                purgedMessageIds.add("vo_${msg.id}")
        }
        if (consumedMine.isEmpty()) return
        viewModelScope.launch {
            consumedMine.forEach { msg ->
                repository.deleteDirectMessage(threadId, msg.id)
            }
        }
    }

    fun sendMessage(
        senderName: String,
        senderTier: StaffTier,
        text: String,
        imageBase64: String = "",
        audioBase64: String = "",
        audioDurationSec: Long = 0L,
        hideSenderName: Boolean = false,
        displayedSenderTier: StaffTier = senderTier,
        isUrgent: Boolean = false
    ) {
        val clean = text.trim()
        val cleanImage = imageBase64.trim()
        val cleanAudio = audioBase64.trim()
        if ((clean.isEmpty() && cleanImage.isEmpty() && cleanAudio.isEmpty()) || _isSending.value) return

        val snapshotThread = (threadState.value as? UiState.Success)?.data
        if (snapshotThread != null) {
            val isOwnerMonitor = !snapshotThread.isGroup &&
                snapshotThread.companyOwnerId == currentUserId &&
                !snapshotThread.participantIds.contains(currentUserId)
            val isStaffMonitor = senderTier.isStaff() &&
                !snapshotThread.participantIds.contains(currentUserId)
            if ((isOwnerMonitor || isStaffMonitor) && _isInvisibleOwnerMode.value) {
                _snackbarEvents.tryEmit("You are in Invisible Mode. Switch to Visible Mode to send messages.")
                return
            }
        }

        typingAutoClearJob?.cancel()
        typingAutoClearJob = null
        val clearedInBatch = snapshotThread != null && !(
            !snapshotThread.isGroup &&
                snapshotThread.companyOwnerId == currentUserId &&
                !snapshotThread.participantIds.contains(currentUserId)
            ) && snapshotThread.participantIds.contains(currentUserId) && snapshotThread.typingByUserId.containsKey(currentUserId)
        if (clearedInBatch) {
            isLocallyTyping = false
            if (lastPublishedActivity == DmLiveActivityType.TYPING) {
                lastPublishedActivity = null
                lastActivityHeartbeatMs = 0L
            }
        } else {
            if (isLocallyTyping) {
                isLocallyTyping = false
                syncLocalLiveActivity(forcePublish = true)
            }
        }
        viewModelScope.launch {
            _isSending.value = true
            val thread = snapshotThread
                ?: DirectChatFastCache.getThread(currentUserId, threadId)
                ?: repository.fetchDirectThreadOnce(threadId)
                ?: DirectThread(
                    id = threadId,
                    participantIds = listOf(currentUserId).filter { it.isNotBlank() }
                )
            repository.sendDirectMessage(
                thread = thread,
                senderName = senderName,
                senderTier = senderTier,
                text = clean,
                imageBase64 = cleanImage,
                audioBase64 = cleanAudio,
                audioDurationSec = audioDurationSec,
                hideSenderName = false,
                displayedSenderTier = displayedSenderTier,
                isUrgent = isUrgent
            ).onSuccess {
                if (isUrgent && thread.isGroupConversation()) {
                    val recipientCount = (thread.participantIds.size - 1).coerceAtLeast(0)
                    _snackbarEvents.tryEmit(
                        "🚨 Urgent Group Alert sent to $recipientCount member${if (recipientCount == 1) "" else "s"}!"
                    )
                }
                if (!thread.isGroup && !thread.voxOfficial) {
                    val peerUid = thread.otherUserId(currentUserId)
                    if (peerUid.isNotBlank()) {
                        val peerDnd = thread.isPttDndEnabledFor(peerUid) || repository.isUserOnDoNotDisturb(peerUid)
                        if (peerDnd) {
                            val peerLabel = thread.otherName(currentUserId).ifBlank { "This user" }
                            _snackbarEvents.tryEmit(
                                "Message sent — $peerLabel has Do Not Disturb mode ON and will be notified when they turn it off."
                            )
                        }
                    }
                }
                if (cleanAudio.isNotEmpty() && !clean.startsWith(DirectMessage.QUICK_VIDEO_MARKER)) {
                    repository.completeReferralBonusOnFirstPttClip(senderName)
                        .onSuccess { award ->
                            if (award != null) {
                                val msg = if (award.inviterReceivedPoint) {
                                    "Invite bonus unlocked! You and ${award.inviterName} each earned +${award.bonusPointsEach} point!"
                                } else {
                                    "Invite bonus unlocked! You earned +${award.bonusPointsEach} point!"
                                }
                                _snackbarEvents.tryEmit(msg)
                            }
                        }
                }
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not send message")
            }
            _isSending.value = false
        }
    }

    /**
     * Sends a lightweight "Ping / Knock" radio nudge in a 1-on-1 DM with a 30-second per-DM cooldown,
     * playing a soft local confirmation chirp and writing the ping message + thread preview.
     */
    fun sendPingKnock(
        context: android.content.Context,
        senderName: String,
        senderTier: StaffTier,
        displayedSenderTier: StaffTier = senderTier
    ) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        if (thread.isGroup || thread.voxOfficial || thread.hasAnyBlock() || thread.isUserKicked(currentUserId)) {
            return
        }
        val remainingSec = com.example.media.PingKnockManager.tryAcquireSendCooldown(thread.id)
        if (remainingSec > 0) {
            _snackbarEvents.tryEmit(com.example.media.PingKnockManager.formatCooldownNotice(remainingSec))
            return
        }
        com.example.media.PingKnockManager.playSenderConfirmationChirp(context)
        val peerLabel = thread.otherName(currentUserId).ifBlank { "Friend" }
        viewModelScope.launch {
            _isSending.value = true
            repository.sendDirectMessage(
                thread = thread,
                senderName = senderName,
                senderTier = senderTier,
                text = com.example.media.PingKnockManager.PING_MESSAGE_TEXT,
                displayedSenderTier = displayedSenderTier
            ).onSuccess {
                _snackbarEvents.tryEmit("📡 Ping sent to $peerLabel")
            }.onFailure { err ->
                com.example.media.PingKnockManager.releaseCooldownOnFailure(thread.id)
                _snackbarEvents.tryEmit(err.message ?: "Could not send ping")
            }
            _isSending.value = false
        }
    }

    /**
     * Sends a one-tap response ("✅ 10-4, go ahead" or "Busy — talk later") to an incoming Ping/Knock.
     */
    fun sendPingQuickReply(
        context: android.content.Context,
        senderName: String,
        senderTier: StaffTier,
        isGoAhead: Boolean,
        displayedSenderTier: StaffTier = senderTier
    ) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        if (thread.voxOfficial || thread.hasAnyBlock() || thread.isUserKicked(currentUserId)) return
        val replyText = if (isGoAhead) {
            com.example.media.PingKnockManager.playReplyConfirmationChirp(context)
            com.example.media.PingKnockManager.PING_ACCEPTED_REPLY_TEXT
        } else {
            com.example.media.PingKnockManager.PING_BUSY_REPLY_TEXT
        }
        viewModelScope.launch {
            _isSending.value = true
            repository.sendDirectMessage(
                thread = thread,
                senderName = senderName,
                senderTier = senderTier,
                text = replyText,
                displayedSenderTier = displayedSenderTier
            ).onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not send reply")
            }
            _isSending.value = false
        }
    }

    fun sendViewOnceSnap(
        senderName: String,
        senderTier: StaffTier,
        imageBase64: String,
        hideSenderName: Boolean = false,
        displayedSenderTier: StaffTier = senderTier
    ) {
        val cleanImage = imageBase64.trim()
        if (cleanImage.isEmpty()) return
        sendMessage(
            senderName = senderName,
            senderTier = senderTier,
            text = DirectMessage.VIEW_ONCE_SNAP_MARKER,
            imageBase64 = cleanImage,
            hideSenderName = hideSenderName,
            displayedSenderTier = displayedSenderTier
        )
    }

    fun sendQuickVideo(
        senderName: String,
        senderTier: StaffTier,
        videoChunk1Base64: String,
        videoChunk2Base64: String,
        durationSec: Long,
        hideSenderName: Boolean = false,
        displayedSenderTier: StaffTier = senderTier
    ) {
        val clean1 = videoChunk1Base64.trim()
        if (clean1.isEmpty()) return
        sendMessage(
            senderName = senderName,
            senderTier = senderTier,
            text = DirectMessage.QUICK_VIDEO_MARKER,
            imageBase64 = clean1,
            audioBase64 = videoChunk2Base64.trim(),
            audioDurationSec = durationSec.coerceIn(1L, 15L),
            hideSenderName = hideSenderName,
            displayedSenderTier = displayedSenderTier
        )
    }

    fun consumeViewOnceSnap(
        message: DirectMessage,
        reactionEmoji: String?,
        myDisplayName: String,
        myStaffTier: StaffTier,
        myDisplayedTier: StaffTier,
        hideSenderName: Boolean = false
    ) {
        if (message.id.isBlank()) return
        val thread = (threadState.value as? UiState.Success)?.data
        viewModelScope.launch {
            val cleanEmoji = reactionEmoji?.trim().orEmpty()
            if (cleanEmoji.isNotEmpty()) {
                runCatching {
                    repository.toggleDirectMessageReaction(
                        threadId = threadId,
                        messageId = message.id,
                        currentReactions = message.reactionsByUserId,
                        emoji = cleanEmoji
                    )
                }
                if (thread != null && !thread.voxOfficial) {
                    val senderLabel = message.senderName.trim().ifBlank { "your" }
                    val mediaLabel = if (message.isQuickVideo()) "view-once video" else "view-once snap"
                    val reactText = "$cleanEmoji Reacted to $senderLabel's $mediaLabel"
                    runCatching {
                        repository.sendDirectMessage(
                            thread = thread,
                            senderName = myDisplayName,
                            senderTier = myStaffTier,
                            text = reactText,
                            hideSenderName = false,
                            displayedSenderTier = myDisplayedTier
                        )
                    }
                }
            }
            if (!message.isSaved) {
                repository.consumeViewOnceSnap(
                    threadId = threadId,
                    messageId = message.id
                )
            }
        }
    }

    /**
     * Toggles Save in Chat (`isSaved` / `savedBy`) for any participant in a DM or Group DM.
     * - Free users: unlimited saved text messages, up to 15 saved photos/videos total.
     *   Attempting to save a 16th photo/video triggers the theme-matched VOX Pro / VIP Pro upgrade prompt.
     * - VOX Pro / VIP Pro / Business / Staff: unlimited saved messages, photos, and videos.
     */
    fun toggleSaveMessage(
        message: DirectMessage,
        userProfile: UserProfile,
        staffTier: StaffTier,
        allDirectThreads: List<DirectThread>
    ) {
        if (message.id.isBlank()) return
        if (DirectThread.isGiftReceivedThreadId(threadId)) return
        if (!message.isSaveableInChat()) return
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        if (thread.voxOfficial) return
        if (currentUserId !in thread.participantIds) {
            _snackbarEvents.tryEmit("Only chat participants can save or unsave messages.")
            return
        }

        val targetSave = !message.isSaved
        viewModelScope.launch {
            if (targetSave && message.isSavedMediaItem()) {
                val effectiveTier = userProfile.effectiveProTier(staffTier)
                val isUnlimited = staffTier.isStaff() || effectiveTier != ProTier.FREE
                if (!isUnlimited) {
                    val currentMessages = (messagesState.value as? UiState.Success)?.data.orEmpty()
                    val savedMediaTotal = repository.countUserSavedMediaTotal(
                        threads = allDirectThreads,
                        currentThreadId = threadId,
                        currentThreadMessages = currentMessages
                    )
                    if (savedMediaTotal >= DirectMessage.FREE_SAVED_MEDIA_LIMIT) {
                        UsageQuotaManager.recordAndPromptLimitHit(
                            limitType = UsageLimitType.SAVED_MEDIA_TOTAL,
                            showPopup = true,
                            customUsed = savedMediaTotal.toLong(),
                            customLimit = DirectMessage.FREE_SAVED_MEDIA_LIMIT.toLong()
                        )
                        return@launch
                    }
                }
            }

            val currentMessages = (messagesState.value as? UiState.Success)?.data.orEmpty()
            val nowMs = System.currentTimeMillis()
            val isPinned = thread.isMessagePinned(message.id)
            val unreadProtectedIds = DirectMessage.computeUnreadProtectedTailIds(
                messages = currentMessages,
                thread = thread,
                currentUserId = currentUserId,
                nowMs = nowMs,
                includeRemoteReadGrace = true
            )
            val result = repository.setDirectMessageSaved(
                threadId = threadId,
                message = message,
                save = targetSave,
                isPinned = isPinned,
                isUnreadProtected = unreadProtectedIds.contains(message.id)
            )
            result.onSuccess { cleanedExpired ->
                val feedback = when {
                    targetSave -> "Saved in chat — won't auto-expire."
                    cleanedExpired -> "Unsaved — expired item removed."
                    else -> "Removed from Saved."
                }
                _snackbarEvents.tryEmit(feedback)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not update saved status")
            }
        }
    }

    fun toggleMessageReaction(message: DirectMessage, emoji: String) {
        if (message.id.isBlank()) return
        if (DirectThread.isGiftReceivedThreadId(threadId)) return
        val isVoxOfficial = threadId.startsWith("vox_official_") ||
            (threadState.value as? UiState.Success)?.data?.voxOfficial == true
        viewModelScope.launch {
            val result = if (isVoxOfficial) {
                repository.toggleVoxOfficialMessageReaction(
                    threadId = threadId,
                    message = message,
                    emoji = emoji
                )
            } else {
                repository.toggleDirectMessageReaction(
                    threadId = threadId,
                    messageId = message.id,
                    currentReactions = message.reactionsByUserId,
                    emoji = emoji
                )
            }
            result.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not update reaction")
            }
        }
    }

    fun deleteMessageForMe(message: DirectMessage) {
        if (message.id.isBlank()) return
        val thread = (threadState.value as? UiState.Success)?.data
        if (thread != null && thread.isMessagePinned(message.id)) {
            _snackbarEvents.tryEmit("Pinned messages cannot be deleted until unpinned.")
            return
        }
        viewModelScope.launch {
            repository.hideDirectMessageForSelf(
                threadId = threadId,
                messageId = message.id
            ).onSuccess {
                _snackbarEvents.tryEmit("Message deleted on your end.")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not delete message")
            }
        }
    }

    fun deleteOwnMessage(message: DirectMessage) {
        if (message.id.isBlank()) return
        if (message.senderId != currentUserId) {
            deleteMessageForMe(message)
            return
        }
        val thread = (threadState.value as? UiState.Success)?.data
        if (thread != null && thread.isMessagePinned(message.id)) {
            _snackbarEvents.tryEmit("Unpin this message before deleting it.")
            return
        }
        viewModelScope.launch {
            repository.deleteDirectMessage(
                threadId = threadId,
                messageId = message.id
            ).onSuccess {
                _snackbarEvents.tryEmit("Your message was deleted.")
            }.onFailure { err ->
                val msg = err.message.orEmpty()
                if (msg.contains("unpin", ignoreCase = true) || msg.contains("pinned", ignoreCase = true)) {
                    _snackbarEvents.tryEmit(msg)
                } else {
                    // Fallback to hiding locally if delete is restricted
                    repository.hideDirectMessageForSelf(threadId = threadId, messageId = message.id)
                        .onSuccess { _snackbarEvents.tryEmit("Message deleted on your end.") }
                        .onFailure { hideErr -> _snackbarEvents.tryEmit(hideErr.message ?: "Could not delete message") }
                }
            }
        }
    }

    fun editOwnMessage(
        message: DirectMessage,
        newText: String,
        actorTier: StaffTier,
        onSaved: () -> Unit = {}
    ) {
        if (message.id.isBlank()) return
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.editDirectMessage(
                thread = thread,
                message = message,
                newText = newText,
                actorTier = actorTier
            ).onSuccess {
                _snackbarEvents.tryEmit("Message updated")
                onSaved()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not edit message")
            }
        }
    }

    fun sendVoxOfficialReply(
        text: String,
        senderName: String,
        senderTier: StaffTier,
        onSent: () -> Unit = {}
    ) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        if (!thread.voxOfficial || thread.isGiftReceivedThread()) return
        if (!senderTier.isStaff()) {
            _snackbarEvents.tryEmit("Only VOX Support Staff and Admins can reply here.")
            return
        }
        val clean = text.trim()
        if (clean.isEmpty() || _isSending.value) return
        viewModelScope.launch {
            _isSending.value = true
            repository.replyToVoxOfficialChannel(
                text = clean,
                senderName = senderName,
                senderTier = senderTier
            ).onSuccess { count ->
                _snackbarEvents.tryEmit("Reply delivered to $count VOX users.")
                onSent()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not send reply")
            }
            _isSending.value = false
        }
    }

    fun editVoxOfficialMessage(
        message: DirectMessage,
        newText: String,
        actorTier: StaffTier,
        newSenderName: String? = null,
        onSaved: () -> Unit = {}
    ) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        if (!thread.voxOfficial || thread.isGiftReceivedThread()) return
        viewModelScope.launch {
            repository.editVoxOfficialMessage(
                message = message,
                newText = newText,
                actorTier = actorTier,
                newSenderName = newSenderName
            ).onSuccess {
                _snackbarEvents.tryEmit("Message updated across all VOX inboxes.")
                onSaved()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not edit message")
            }
        }
    }

    fun deleteVoxOfficialMessage(
        message: DirectMessage,
        actorTier: StaffTier,
        onDeleted: () -> Unit = {}
    ) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        if (!thread.voxOfficial || thread.isGiftReceivedThread()) return
        viewModelScope.launch {
            repository.deleteVoxOfficialMessage(
                message = message,
                actorTier = actorTier
            ).onSuccess {
                _snackbarEvents.tryEmit("Message removed from all VOX inboxes.")
                onDeleted()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not delete message")
            }
        }
    }

    fun sendScreenshotNotice(
        userName: String,
        senderTier: StaffTier,
        displayedSenderTier: StaffTier = senderTier
    ) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        if (thread.voxOfficial || !thread.participantIds.contains(currentUserId)) return
        val safeName = userName.trim().ifBlank { "Someone" }
        viewModelScope.launch {
            repository.sendDirectMessage(
                thread = thread,
                senderName = safeName,
                senderTier = senderTier,
                text = "$safeName took a screenshot of this chat",
                messageType = DirectMessage.TYPE_SCREENSHOT,
                displayedSenderTier = displayedSenderTier
            ).onSuccess {
                _snackbarEvents.tryEmit("Screenshot detected — the other user was notified.")
            }
        }
    }

    fun reportMessage(
        reporterName: String,
        message: DirectMessage,
        category: ReportCategory,
        details: String,
        onReported: () -> Unit = {}
    ) {
        val peerTitle = currentPeerTitle()
        val isGroup = (threadState.value as? UiState.Success)?.data?.isGroup == true
        viewModelScope.launch {
            repository.reportDirectMessage(
                threadId = threadId,
                peerTitle = peerTitle,
                reporterName = reporterName,
                message = message,
                category = category,
                extraDetails = details,
                isGroupThread = isGroup
            ).onSuccess {
                _snackbarEvents.tryEmit(
                    if (isGroup) "Message reported — Admin & Support can now enter this Group DM."
                    else "Message reported to Admin & Support Safety Center."
                )
                onReported()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not submit message report")
            }
        }
    }

    fun reportGroupMember(
        reporterName: String,
        targetUserId: String,
        targetName: String,
        category: ReportCategory,
        details: String,
        onReported: () -> Unit = {}
    ) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.reportGroupDmUser(
                thread = thread,
                reporterName = reporterName,
                targetUserId = targetUserId,
                targetName = targetName,
                category = category,
                extraDetails = details
            ).onSuccess {
                _snackbarEvents.tryEmit("Reported $targetName — Admin & Support can now enter this Group DM.")
                onReported()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not submit user report")
            }
        }
    }

    fun pinMessage(message: DirectMessage, pinnedByName: String) {
        if (message.id.isBlank() || message.isSystemNotice()) return
        val thread = (threadState.value as? UiState.Success)?.data
        if (thread != null &&
            !thread.isMessagePinned(message.id) &&
            thread.pinnedMessageCount() >= DirectThread.MAX_PINNED_MESSAGES
        ) {
            _snackbarEvents.tryEmit(
                "Pin limit reached (${DirectThread.MAX_PINNED_MESSAGES}/${DirectThread.MAX_PINNED_MESSAGES}). Unpin a message first."
            )
            return
        }
        viewModelScope.launch {
            repository.pinDirectMessage(
                threadId = threadId,
                message = message,
                pinnedByName = pinnedByName
            ).onSuccess { totalPinned ->
                if (totalPinned > 1) {
                    _snackbarEvents.tryEmit("Message pinned ($totalPinned/${DirectThread.MAX_PINNED_MESSAGES}). Tap 📌 to view all pinned messages.")
                } else {
                    _snackbarEvents.tryEmit("Message pinned to the top of this chat.")
                }
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not pin message")
            }
        }
    }

    fun unpinMessage(messageId: String = "", actorName: String = "") {
        viewModelScope.launch {
            repository.unpinDirectMessage(
                threadId = threadId,
                messageId = messageId,
                actorName = actorName
            ).onSuccess { remainingCount ->
                if (remainingCount > 0) {
                    _snackbarEvents.tryEmit("Message unpinned ($remainingCount/${DirectThread.MAX_PINNED_MESSAGES} still pinned).")
                } else {
                    _snackbarEvents.tryEmit("Pinned message removed.")
                }
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not unpin message")
            }
        }
    }

    private fun currentPeerTitle(): String {
        val thread = (threadState.value as? UiState.Success)?.data
        return thread?.displayTitle(currentUserId)?.ifBlank { "Private Chat" } ?: "Private Chat"
    }

    private suspend fun ensureCallConnected(
        myName: String,
        markAsVoiceCall: Boolean = true,
        isExplicitVoiceCall: Boolean = true,
        isListenOnly: Boolean = false,
        startForegroundService: Boolean = true,
        participantIdentityOverride: String? = null,
        initialRemoteAudioMuted: Boolean = false
    ): Boolean {
        val res = PrivateVoiceCallSessionManager.connectForThread(
            context = appContext,
            threadId = threadId,
            peerName = currentPeerTitle(),
            userId = currentUserId,
            displayName = myName.ifBlank { "Member" },
            markAsVoiceCall = markAsVoiceCall,
            isExplicitVoiceCall = isExplicitVoiceCall,
            isListenOnly = isListenOnly,
            startForegroundService = startForegroundService,
            participantIdentityOverride = participantIdentityOverride,
            initialRemoteAudioMuted = initialRemoteAudioMuted
        )
        return res.fold(
            onSuccess = { true },
            onFailure = { err ->
                Log.w(TAG, "Private call LiveKit connection failed", err)
                if (!PrivateVoiceCallSessionManager.isReconnectingAudio.value) {
                    _snackbarEvents.tryEmit("Unable to reach audio right now — check your signal and try again.")
                }
                false
            }
        )
    }

    private fun clearVideoBroadcastingNow(
        useExternalScope: Boolean = false,
        notifyStopped: Boolean = true,
        stoppedByName: String = "",
        stoppedByTier: StaffTier? = null,
        stoppedByDisplayedTier: StaffTier? = null
    ) {
        val thread = (threadState.value as? UiState.Success)?.data
        val markedInThread = thread?.isBroadcastingVideo(currentUserId) == true
        if (!isLocallyMarkedBroadcastingVideo && !markedInThread) return
        isLocallyMarkedBroadcastingVideo = false
        val safeStopName = stoppedByName.trim().ifBlank { lastCameraBroadcasterName }.ifBlank { "Member" }
        val resolvedTier = stoppedByTier ?: lastCameraBroadcasterTier
        val resolvedDisplayedTier = stoppedByDisplayedTier ?: lastCameraBroadcasterDisplayedTier
        val targetScope = if (useExternalScope) {
            CoroutineScope(SupervisorJob() + Dispatchers.IO)
        } else {
            viewModelScope
        }
        targetScope.launch {
            runCatching { repository.setDirectThreadVideoBroadcasting(threadId, broadcasting = false) }
            if (notifyStopped && thread != null && !thread.voxOfficial && !_isInvisibleOwnerMode.value) {
                runCatching {
                    repository.sendDirectMessage(
                        thread = thread,
                        senderName = safeStopName,
                        senderTier = resolvedTier,
                        text = "📹 $safeStopName stopped live video.",
                        messageType = DirectMessage.TYPE_SUPPORT_HANDOFF,
                        displayedSenderTier = resolvedDisplayedTier
                    )
                }
            }
        }
    }

    private fun disconnectLiveKitIfIdle() {
        PrivateVoiceCallSessionManager.disconnectIfIdle(
            context = appContext,
            threadId = threadId,
            isWatchingVideo = _watchingVideoUserId.value != null
        )
    }

    fun toggleCallMic(myName: String) {
        if (isConnectingCall.value) return
        val thread = (threadState.value as? UiState.Success)?.data
        if (_isOutgoingRinging.value || thread?.isOutgoingVoiceCallRingingFor(currentUserId) == true) {
            cancelOutgoingVoiceCall(timedOut = false)
            return
        }
        if (thread != null && thread.isIncomingVoiceCallRingingFor(currentUserId)) {
            acceptIncomingVoiceCall(myName)
            return
        }
        val alreadyInVoiceCallHere = PrivateVoiceCallSessionManager.isVoiceCallActiveFor(threadId)
        if (!alreadyInVoiceCallHere && thread != null && !thread.voxOfficial) {
            if (thread.isGroup && thread.isVoiceCallActiveSignal()) {
                acceptIncomingVoiceCall(myName)
            } else {
                startOutgoingVoiceCall(myName)
            }
            return
        }
        val wantActive = !isMicActive.value
        val isGroupAdminHere = thread?.isGroupAdmin(currentUserId) == true
        if (wantActive) {
            val (allowed, reason) = PrivateVoiceCallSessionManager.canStartOrJoinVoiceCall(threadId)
            if (!allowed) {
                _snackbarEvents.tryEmit(reason ?: "You can only be in 1 phone voice call at a time.")
                return
            }
            val (voiceQuotaOk, voiceQuotaMsg) = com.example.media.UsageQuotaManager.canUseVoiceCall(triggerPrompt = true)
            if (!voiceQuotaOk) {
                _snackbarEvents.tryEmit(voiceQuotaMsg ?: "Voice call limit reached.")
                return
            }
        }
        if (wantActive && thread != null && thread.isBlockedByGroupAdminTalking(currentUserId)) {
            _snackbarEvents.tryEmit("Group DM Admin has priority mic — please wait until they finish speaking.")
            return
        }
        viewModelScope.launch {
            if (wantActive) {
                _pendingVideoAudioConsent.value = null
                LivePttSessionManager.pauseAllPttForVoiceCall(appContext)
            }
            if (wantActive && !ensureCallConnected(
                    myName = myName,
                    markAsVoiceCall = true,
                    isExplicitVoiceCall = true,
                    isListenOnly = false,
                    startForegroundService = true
                )
            ) return@launch
            PrivateVoiceCallSessionManager.setRemoteAudioMuted(appContext, false)
            PrivateVoiceCallSessionManager.setMicEnabled(
                context = appContext,
                threadId = threadId,
                peerName = currentPeerTitle(),
                enabled = wantActive,
                markExplicitVoiceCall = wantActive
            )
            if (isGroupAdminHere) {
                repository.setGroupDmAdminTalking(threadId, wantActive)
            }
            if (wantActive) {
                _snackbarEvents.tryEmit(
                    if (isGroupAdminHere) "Group DM Admin Priority Mic LIVE — you can talk over anyone"
                    else "Private voice mic is LIVE (continues in background)"
                )
            }
        }
    }

    fun setPttEnabled(
        enabled: Boolean,
        isAdmin: Boolean = false,
        isStaffOrAdmin: Boolean = isAdmin
    ) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        val allowMultiPtt = isStaffOrAdmin || isAdmin || LivePttSessionManager.hasStaffUnlimitedPtt()
        if (enabled) {
            if (!allowMultiPtt && LivePttSessionManager.hasAnotherActivePttSession(threadId)) {
                val activeLabel = LivePttSessionManager.activePttConflictPeerName(threadId)
                _snackbarEvents.tryEmit(
                    "You are already in a PTT session ($activeLabel). Disconnect it first — regular users can only be in 1 PTT session at a time."
                )
                return
            }
            LivePttSessionManager.markUserOptedInPttForThread(threadId)
            LivePttSessionManager.clearPendingDisableForThread(threadId)
            // Uncheck Do Not Disturb on both the DM screen and lockscreen
            // immediately when connecting PTT Live.
            if (LivePttSessionManager.isLockScreenDndEnabled.value ||
                LivePttSessionManager.threadDndActiveForMe.value ||
                thread.isPttDndEnabledFor(currentUserId)
            ) {
                LivePttSessionManager.setLockScreenDndEnabled(
                    context = appContext,
                    enabled = false,
                    targetThreadId = threadId
                )
            }
        } else {
            LivePttSessionManager.markUserEndedCurrentPttSession(threadId)
            LivePttSessionManager.markPendingDisableForThread(threadId)
            LivePttSessionManager.clearUserOptedInPttForThread(threadId)
            if (LivePttSessionManager.isThreadActiveOrConnected(threadId)) {
                LivePttSessionManager.disconnectThread(appContext, threadId)
            }
        }
        val peerName = thread.displayTitle(currentUserId).ifBlank { "this chat" }
        val isGroupAdminHere = thread.isGroupAdmin(currentUserId)
        viewModelScope.launch {
            repository.setDirectThreadPttEnabled(
                thread = thread,
                enabled = enabled,
                isAppAdmin = isAdmin,
                isStaffOrAdmin = allowMultiPtt
            )
                .onSuccess {
                    if (enabled) {
                        val updatedPtt = (thread.pttEnabledUserIds + currentUserId).distinct()
                        val updatedListenOnly = thread.pttListenOnlyUserIds.filter { it != currentUserId }
                        val updatedDnd = thread.pttDndUserIds.filter { it != currentUserId }
                        LivePttSessionManager.syncActiveThreadPttFlags(
                            context = appContext,
                            thread = thread.copy(
                                pttEnabledUserIds = updatedPtt,
                                pttListenOnlyUserIds = updatedListenOnly,
                                pttDndUserIds = updatedDnd
                            ),
                            currentUserId = currentUserId
                        )
                    }
                    if (!enabled && isGroupAdminHere && thread.groupAdminTalking) {
                        repository.setGroupDmAdminTalking(threadId, false)
                    }
                    if (!enabled && LivePttSessionManager.isThreadActiveOrConnected(threadId)) {
                        LivePttSessionManager.disconnectThread(appContext, threadId)
                    }
                    val otherAlreadyEnabled = thread.isOtherPttEnabled(currentUserId)
                    val msg = when {
                        enabled && isGroupAdminHere ->
                            "Admin Priority Push-to-Talk CONNECTED! You have full mic access to talk over anyone in $peerName."
                        enabled && otherAlreadyEnabled ->
                            "Live Push-to-Talk CONNECTED with $peerName! Hold the button to stream live audio."
                        enabled ->
                            "Live Push-to-Talk enabled — waiting for $peerName to also turn on PTT."
                        else ->
                            "Live Push-to-Talk turned off for $peerName."
                    }
                    _snackbarEvents.tryEmit(msg)
                }
                .onFailure { err ->
                    if (enabled) {
                        LivePttSessionManager.clearUserOptedInPttForThread(threadId)
                    } else {
                        LivePttSessionManager.clearPendingDisableForThread(threadId)
                    }
                    _snackbarEvents.tryEmit(err.message ?: "Could not update Push-to-Talk")
                }
        }
    }

    fun setPttListenOnly(
        enabled: Boolean,
        isStaffOrAdmin: Boolean = LivePttSessionManager.hasStaffUnlimitedPtt()
    ) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        val allowMultiPtt = isStaffOrAdmin || LivePttSessionManager.hasStaffUnlimitedPtt()
        if (enabled) {
            if (!allowMultiPtt && LivePttSessionManager.hasAnotherActivePttSession(threadId)) {
                val activeLabel = LivePttSessionManager.activePttConflictPeerName(threadId)
                _snackbarEvents.tryEmit(
                    "You are already in a PTT session ($activeLabel). Disconnect it first — regular users can only be in 1 PTT session at a time."
                )
                return
            }
            LivePttSessionManager.markUserOptedInPttForThread(threadId)
            LivePttSessionManager.clearPendingDisableForThread(threadId)
        } else {
            LivePttSessionManager.clearUserOptedInPttForThread(threadId)
        }
        viewModelScope.launch {
            repository.setDirectThreadPttListenOnly(
                thread = thread,
                enabled = enabled,
                isStaffOrAdmin = allowMultiPtt
            )
                .onSuccess {
                    val updatedList = if (enabled) {
                        (thread.pttListenOnlyUserIds + currentUserId).distinct()
                    } else {
                        thread.pttListenOnlyUserIds.filter { it != currentUserId }
                    }
                    LivePttSessionManager.syncActiveThreadPttFlags(
                        context = appContext,
                        thread = thread.copy(pttListenOnlyUserIds = updatedList),
                        currentUserId = currentUserId
                    )
                    if (!enabled && LivePttSessionManager.isThreadActiveOrConnected(threadId)) {
                        LivePttSessionManager.disconnectThread(appContext, threadId)
                    }
                    _snackbarEvents.tryEmit(
                        if (enabled) {
                            "Live Audio ON — you can now hear live Push-to-Talk broadcasts in this chat."
                        } else {
                            "Live Audio turned off."
                        }
                    )
                }
                .onFailure { err ->
                    if (enabled) {
                        LivePttSessionManager.clearUserOptedInPttForThread(threadId)
                    }
                    _snackbarEvents.tryEmit(err.message ?: "Could not update Live Audio setting")
                }
        }
    }

    /**
     * Silently removes stale Firestore PTT / Listen-Only enrollment for the current user when
     * opening a DM they have not explicitly opted into PTT Live for during this session.
     */
    fun clearStalePttEnrollmentIfNeeded() {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        if (LivePttSessionManager.isUserOptedInPttForThread(threadId)) return
        if (LivePttSessionManager.isThreadInConnectGraceWindow(threadId)) return
        if (LivePttSessionManager.activeThreadId.value == threadId &&
            LivePttSessionManager.isReconnectingAudio.value
        ) return
        if (LivePttSessionManager.isThreadActiveOrConnected(threadId)) {
            LivePttSessionManager.disconnectThread(appContext, threadId)
        }
        val hasStalePtt = thread.isPttEnabledFor(currentUserId)
        val hasStaleListen = thread.isPttListenOnlyEnabledFor(currentUserId)
        if (!hasStalePtt && !hasStaleListen) return
        viewModelScope.launch {
            if (hasStalePtt) {
                runCatching {
                    repository.setDirectThreadPttEnabled(thread = thread, enabled = false)
                }
            }
            if (hasStaleListen) {
                runCatching {
                    repository.setDirectThreadPttListenOnly(thread = thread, enabled = false)
                }
            }
        }
    }

    fun setGroupPttDnd(enabled: Boolean) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.setDirectThreadPttDnd(thread = thread, enabled = enabled)
                .onSuccess {
                    val updatedList = if (enabled) {
                        (thread.pttDndUserIds + currentUserId).distinct()
                    } else {
                        thread.pttDndUserIds.filter { it != currentUserId }
                    }
                    if (enabled) {
                        com.example.media.UsageQuotaManager.recordFeatureAdopted(
                            featureBit = com.example.media.UsageQuotaManager.FEATURE_BIT_VOICE_TO_TEXT,
                            context = appContext
                        )
                    }
                    LivePttSessionManager.syncActiveThreadPttFlags(
                        context = appContext,
                        thread = thread.copy(pttDndUserIds = updatedList),
                        currentUserId = currentUserId
                    )
                    _snackbarEvents.tryEmit(
                        if (enabled) {
                            "Do Not Disturb ON — incoming PTT audio is muted."
                        } else {
                            "Do Not Disturb turned off — incoming PTT voice audio resumed."
                        }
                    )
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not update Do Not Disturb")
                }
        }
    }

    fun setPttLiveMic(myName: String, speaking: Boolean) {
        if (isConnectingCall.value) return
        val thread = (threadState.value as? UiState.Success)?.data
        val isGroupAdminHere = thread?.isGroupAdmin(currentUserId) == true
        if (speaking) {
            val (allowed, reason) = PrivateVoiceCallSessionManager.canStartOrJoinVoiceCall(threadId)
            if (!allowed) {
                _snackbarEvents.tryEmit(reason ?: "You can only be in 1 phone voice call at a time.")
                return
            }
        }
        if (speaking && thread != null && thread.isBlockedByGroupAdminTalking(currentUserId)) {
            _snackbarEvents.tryEmit("Group DM Admin has priority mic right now.")
            return
        }
        viewModelScope.launch {
            if (speaking) {
                LivePttSessionManager.suppressForPrivateCall(appContext, threadId)
            }
            if (speaking && !ensureCallConnected(
                    myName = myName,
                    markAsVoiceCall = true,
                    isExplicitVoiceCall = true,
                    isListenOnly = false,
                    startForegroundService = true
                )
            ) return@launch
            PrivateVoiceCallSessionManager.setMicEnabled(
                context = appContext,
                threadId = threadId,
                peerName = currentPeerTitle(),
                enabled = speaking,
                markExplicitVoiceCall = speaking
            )
            if (isGroupAdminHere) {
                repository.setGroupDmAdminTalking(threadId, speaking)
            }
        }
    }

    fun setGroupAdminTalking(talking: Boolean) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        if (!thread.isGroup || !thread.isGroupAdmin(currentUserId)) return
        viewModelScope.launch {
            repository.setGroupDmAdminTalking(threadId, talking)
        }
    }

    fun forceMuteForGroupAdminOverride() {
        if (!isMicActive.value) return
        viewModelScope.launch {
            PrivateVoiceCallSessionManager.setMicEnabled(
                context = appContext,
                threadId = threadId,
                peerName = currentPeerTitle(),
                enabled = false,
                markExplicitVoiceCall = false
            )
            _snackbarEvents.tryEmit("Muted — Group DM Admin took priority microphone.")
        }
    }

    /**
     * Force-releases a stuck or noisy PTT transmission in this DM / Group DM and resets
     * audio focus cleanly for all participants.
     */
    fun forceReleaseDirectThreadMic(actorName: String, actorTier: StaffTier) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.forceReleaseDirectThreadMic(
                thread = thread,
                actorName = actorName,
                actorTier = actorTier
            ).onSuccess {
                LivePttSessionManager.forceReleaseMicFocus(
                    context = appContext,
                    threadId = thread.id,
                    actorName = actorName
                )
                if (isMicActive.value) {
                    PrivateVoiceCallSessionManager.setMicEnabled(
                        context = appContext,
                        threadId = threadId,
                        peerName = currentPeerTitle(),
                        enabled = false,
                        markExplicitVoiceCall = false
                    )
                }
                _snackbarEvents.tryEmit("🎙️ Force-released PTT mic & reset audio focus.")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not force-release PTT mic.")
            }
        }
    }

    fun toggleCallVideo(
        myName: String,
        myTier: StaffTier = StaffTier.USER,
        displayedTier: StaffTier = myTier,
        autoConnectVoiceAudio: Boolean = false,
        keepPttActive: Boolean = false
    ) {
        if (isConnectingCall.value) return
        val wantActive = !isCamActive.value
        val activeThread = (threadState.value as? UiState.Success)?.data
        val safeMyName = myName.trim().ifBlank { "Member" }
        val isGroupAdminHere = activeThread?.isGroupAdmin(currentUserId) == true
        if (wantActive) {
            val (allowed, reason) = PrivateVoiceCallSessionManager.canStartOrJoinVoiceCall(threadId)
            if (!allowed) {
                _snackbarEvents.tryEmit(reason ?: "You can only be in 1 phone voice call at a time.")
                return
            }
            val (videoQuotaOk, videoQuotaMsg) = com.example.media.UsageQuotaManager.canUseVideoCall(triggerPrompt = true)
            if (!videoQuotaOk) {
                _snackbarEvents.tryEmit(videoQuotaMsg ?: "Video call limit reached.")
                return
            }
            if (autoConnectVoiceAudio && !keepPttActive) {
                val (voiceQuotaOk, voiceQuotaMsg) = com.example.media.UsageQuotaManager.canUseVoiceCall(triggerPrompt = true)
                if (!voiceQuotaOk) {
                    _snackbarEvents.tryEmit(voiceQuotaMsg ?: "Voice call limit reached.")
                    return
                }
            }
        }
        viewModelScope.launch {
            if (wantActive && activeThread != null && !activeThread.isGroup && !activeThread.voxOfficial) {
                val peerUid = activeThread.otherUserId(currentUserId)
                if (peerUid.isNotBlank()) {
                    val peerDnd = activeThread.isPttDndEnabledFor(peerUid) || repository.isUserOnDoNotDisturb(peerUid)
                    if (peerDnd) {
                        val peerLabel = activeThread.otherName(currentUserId).ifBlank { "This user" }
                        _snackbarEvents.tryEmit("$peerLabel has Do Not Disturb mode ON — video call couldn't go through.")
                        runCatching {
                            repository.sendDirectMessage(
                                thread = activeThread,
                                senderName = safeMyName,
                                senderTier = myTier,
                                text = com.example.notifications.DND_MISSED_VIDEO_CALL_PREFIX,
                                displayedSenderTier = displayedTier
                            )
                        }
                        return@launch
                    }
                }
            }
            val sameThreadPttLive = keepPttActive &&
                LivePttSessionManager.activeThreadId.value == threadId &&
                (LivePttSessionManager.isConnected.value || LivePttSessionManager.isConnecting.value)
            val companionIdentity = if (sameThreadPttLive) "${currentUserId}_vid" else null

            if (wantActive && !keepPttActive) {
                val activePttTid = LivePttSessionManager.activeThreadId.value
                val hadAnyPtt = activePttTid != null ||
                    LivePttSessionManager.isConnected.value ||
                    LivePttSessionManager.isConnecting.value ||
                    LivePttSessionManager.activePttSessions.value.isNotEmpty() ||
                    LivePttSessionManager.pendingDisablePttThreadIds.value.contains(threadId)
                if (hadAnyPtt) {
                    LivePttSessionManager.endPttSessionAndDisableInThread(
                        context = appContext,
                        threadId = activePttTid?.takeIf { it.isNotBlank() } ?: threadId,
                        disconnectAllDmThreads = true,
                        notifyDmUsers = true,
                        senderDisplayNameOverride = safeMyName,
                        senderTierOverride = displayedTier
                    )
                }
                // Suppress background PTT across all DMs while this video/audio session is active
                LivePttSessionManager.suppressForPrivateCall(appContext, threadId)
                if (hadAnyPtt) {
                    delay(350L)
                }
            }
            val alreadyVoiceActiveHere = PrivateVoiceCallSessionManager.isVoiceCallActiveFor(threadId) || isMicActive.value
            val shouldStartVoiceWithVideo = wantActive &&
                !keepPttActive &&
                autoConnectVoiceAudio &&
                !isMicActive.value &&
                !(activeThread?.isBlockedByGroupAdminTalking(currentUserId) == true)
            val wantVoiceAudioOnConnection = !keepPttActive && (shouldStartVoiceWithVideo || alreadyVoiceActiveHere)
            val initialMuteAudio = when {
                keepPttActive -> sameThreadPttLive
                wantVoiceAudioOnConnection -> false
                else -> true
            }
            if (wantActive && !ensureCallConnected(
                    myName = safeMyName,
                    markAsVoiceCall = wantVoiceAudioOnConnection,
                    isExplicitVoiceCall = !keepPttActive && (shouldStartVoiceWithVideo || PrivateVoiceCallSessionManager.isExplicitVoiceCall.value),
                    isListenOnly = false,
                    startForegroundService = wantVoiceAudioOnConnection,
                    participantIdentityOverride = companionIdentity,
                    initialRemoteAudioMuted = initialMuteAudio
                )
            ) return@launch
            var ok = PrivateVoiceCallSessionManager.setCameraEnabled(
                context = appContext,
                threadId = threadId,
                enabled = wantActive
            )
            if (wantActive && !ok && PrivateVoiceCallSessionManager.currentLocalVideoTrackFor(threadId) == null) {
                val hasCamPerm = androidx.core.content.ContextCompat.checkSelfPermission(
                    appContext,
                    android.Manifest.permission.CAMERA
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                if (hasCamPerm) {
                    delay(350L)
                    val reconnected = ensureCallConnected(
                        myName = safeMyName,
                        markAsVoiceCall = wantVoiceAudioOnConnection,
                        isExplicitVoiceCall = !keepPttActive && (shouldStartVoiceWithVideo || PrivateVoiceCallSessionManager.isExplicitVoiceCall.value),
                        isListenOnly = false,
                        startForegroundService = wantVoiceAudioOnConnection,
                        participantIdentityOverride = companionIdentity,
                        initialRemoteAudioMuted = initialMuteAudio
                    )
                    if (reconnected) {
                        ok = PrivateVoiceCallSessionManager.setCameraEnabled(
                            context = appContext,
                            threadId = threadId,
                            enabled = true
                        )
                    }
                }
            }
            if (wantActive) {
                val hasTrackNow = PrivateVoiceCallSessionManager.currentLocalVideoTrackFor(threadId) != null ||
                    PrivateVoiceCallSessionManager.refreshLocalVideoTrack(appContext, threadId) != null
                if (!ok && !hasTrackNow) {
                    val failureReason = PrivateVoiceCallSessionManager.lastCameraError()
                    disconnectLiveKitIfIdle()
                    val hasCamPerm = androidx.core.content.ContextCompat.checkSelfPermission(
                        appContext,
                        android.Manifest.permission.CAMERA
                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                    val errorMsg = if (!hasCamPerm) {
                        "Camera permission is required — please enable Camera access in App Settings."
                    } else {
                        failureReason
                            ?: "Camera could not start right now — please tap Camera again."
                    }
                    _snackbarEvents.tryEmit(errorMsg)
                } else {
                    isLocallyMarkedBroadcastingVideo = true
                    lastCameraBroadcasterName = safeMyName
                    lastCameraBroadcasterTier = myTier
                    lastCameraBroadcasterDisplayedTier = displayedTier
                    if (keepPttActive) {
                        // Video-only stream: ensure mic on the video connection stays off and avoid double audio on same-thread PTT
                        if (isMicActive.value) {
                            PrivateVoiceCallSessionManager.setMicEnabled(
                                context = appContext,
                                threadId = threadId,
                                peerName = currentPeerTitle(),
                                enabled = false,
                                markExplicitVoiceCall = false
                            )
                        }
                        PrivateVoiceCallSessionManager.setRemoteAudioMuted(appContext, sameThreadPttLive)
                    } else if (shouldStartVoiceWithVideo) {
                        PrivateVoiceCallSessionManager.setRemoteAudioMuted(appContext, false)
                        PrivateVoiceCallSessionManager.setMicEnabled(
                            context = appContext,
                            threadId = threadId,
                            peerName = currentPeerTitle(),
                            enabled = true,
                            markExplicitVoiceCall = true
                        )
                        if (isGroupAdminHere) {
                            repository.setGroupDmAdminTalking(threadId, true)
                        }
                    } else if (!alreadyVoiceActiveHere) {
                        // Video-only start: never auto-broadcast initiator audio or unmute remote audio until users choose Audio.
                        PrivateVoiceCallSessionManager.setMicEnabled(
                            context = appContext,
                            threadId = threadId,
                            peerName = currentPeerTitle(),
                            enabled = false,
                            markExplicitVoiceCall = false
                        )
                        PrivateVoiceCallSessionManager.setRemoteAudioMuted(appContext, true)
                    }
                    runCatching {
                        repository.setDirectThreadVideoBroadcasting(threadId, broadcasting = true)
                    }
                    if (activeThread != null && !activeThread.voxOfficial && !_isInvisibleOwnerMode.value) {
                        runCatching {
                            repository.sendDirectMessage(
                                thread = activeThread,
                                senderName = safeMyName,
                                senderTier = myTier,
                                text = "📹 $safeMyName started live video — tap to join Video or Audio.",
                                messageType = DirectMessage.TYPE_SUPPORT_HANDOFF,
                                displayedSenderTier = displayedTier
                            )
                        }
                    }
                    _snackbarEvents.tryEmit(
                        when {
                            keepPttActive -> "Your video is LIVE (no video stream audio) — PTT Live stays active."
                            shouldStartVoiceWithVideo -> "Video & live voice audio are ON."
                            alreadyVoiceActiveHere -> "Your video is LIVE alongside your active voice call."
                            else -> "Your video is LIVE (audio off) — asking partner if they want Video or Audio."
                        }
                    )
                }
            } else {
                suppressedPeerAudioPromptUntilSilent = false
                _pendingPeerAudioJoinPrompt.value = null
                clearVideoBroadcastingNow(
                    useExternalScope = false,
                    notifyStopped = true,
                    stoppedByName = safeMyName,
                    stoppedByTier = myTier,
                    stoppedByDisplayedTier = displayedTier
                )
                val audioStillLive = PrivateVoiceCallSessionManager.isVoiceCallActiveFor(threadId) ||
                    PrivateVoiceCallSessionManager.isExplicitVoiceCall.value ||
                    isMicActive.value
                disconnectLiveKitIfIdle()
                _snackbarEvents.tryEmit(
                    if (audioStillLive) "Your video ended — voice audio is still live."
                    else "Live video ended."
                )
            }
        }
    }

    /**
     * Connects to the DM LiveKit room to view a peer's live video stream using the user's
     * explicit [joinMode] choice (VIDEO_ONLY, LISTEN_ONLY, or VIDEO_AND_AUDIO) so audio is
     * never connected silently or forcibly without the user choosing first.
     */
    fun startWatchingVideo(
        broadcasterUid: String,
        broadcasterName: String,
        viewerName: String,
        viewerTier: StaffTier = StaffTier.USER,
        displayedTier: StaffTier = viewerTier,
        isAlreadyInPttLive: Boolean = false,
        keepPttActive: Boolean = false,
        joinMode: DmVideoJoinMode = DmVideoJoinMode.VIDEO_ONLY
    ) {
        if (broadcasterUid.isBlank() || broadcasterUid == currentUserId) return
        val (allowed, reason) = PrivateVoiceCallSessionManager.canStartOrJoinVoiceCall(threadId)
        if (!allowed) {
            _snackbarEvents.tryEmit(reason ?: "You can only be in 1 phone voice call at a time.")
            return
        }
        val (videoQuotaOk, videoQuotaMsg) = com.example.media.UsageQuotaManager.canUseVideoCall(triggerPrompt = true)
        if (!videoQuotaOk) {
            _snackbarEvents.tryEmit(videoQuotaMsg ?: "Video call limit reached.")
            return
        }
        val wantVoiceAudio = !keepPttActive && joinMode != DmVideoJoinMode.VIDEO_ONLY
        if (wantVoiceAudio) {
            val (voiceQuotaOk, voiceQuotaMsg) = com.example.media.UsageQuotaManager.canUseVoiceCall(triggerPrompt = true)
            if (!voiceQuotaOk) {
                _snackbarEvents.tryEmit(voiceQuotaMsg ?: "Voice call limit reached.")
                return
            }
        }
        _watchingVideoUserId.value = broadcasterUid
        val activeThread = (threadState.value as? UiState.Success)?.data
        val safeViewerName = viewerName.trim().ifBlank { "Member" }
        val safeBroadcasterName = broadcasterName.trim().ifBlank { "Member" }
        val alreadyInVoiceHere = PrivateVoiceCallSessionManager.isVoiceCallActiveFor(threadId) &&
            (isMicActive.value || isListenOnlyVoiceCall.value)
        val isGroupAdminHere = activeThread?.isGroupAdmin(currentUserId) == true

        viewModelScope.launch {
            val sameThreadPttLive = keepPttActive &&
                LivePttSessionManager.activeThreadId.value == threadId &&
                (LivePttSessionManager.isConnected.value || LivePttSessionManager.isConnecting.value)
            val companionIdentity = if (sameThreadPttLive) "${currentUserId}_vid" else null

            if (!keepPttActive && (wantVoiceAudio || alreadyInVoiceHere)) {
                LivePttSessionManager.suppressForPrivateCall(appContext, threadId)
            }
            val effectiveMarkAsVoiceCall = !keepPttActive && (alreadyInVoiceHere || joinMode != DmVideoJoinMode.VIDEO_ONLY)
            val effectiveExplicitVoice = !keepPttActive &&
                ((alreadyInVoiceHere && PrivateVoiceCallSessionManager.isExplicitVoiceCall.value) || joinMode == DmVideoJoinMode.VIDEO_AND_AUDIO)
            val effectiveListenOnly = !keepPttActive &&
                ((alreadyInVoiceHere && !isMicActive.value) || joinMode == DmVideoJoinMode.LISTEN_ONLY)
            val initialMuteAudio = when {
                keepPttActive -> sameThreadPttLive
                alreadyInVoiceHere -> false
                joinMode == DmVideoJoinMode.VIDEO_ONLY -> true
                else -> false
            }

            val connected = ensureCallConnected(
                myName = safeViewerName,
                markAsVoiceCall = effectiveMarkAsVoiceCall,
                isExplicitVoiceCall = effectiveExplicitVoice,
                isListenOnly = effectiveListenOnly,
                startForegroundService = effectiveMarkAsVoiceCall || isCamActive.value,
                participantIdentityOverride = companionIdentity,
                initialRemoteAudioMuted = initialMuteAudio
            )
            if (!connected) {
                if (_watchingVideoUserId.value == broadcasterUid) {
                    _watchingVideoUserId.value = null
                }
                disconnectLiveKitIfIdle()
                return@launch
            }
            if (keepPttActive) {
                PrivateVoiceCallSessionManager.setRemoteAudioMuted(appContext, sameThreadPttLive)
                _snackbarEvents.tryEmit("PTT Live stays active — watching $safeBroadcasterName's video.")
            } else if (alreadyInVoiceHere) {
                PrivateVoiceCallSessionManager.setRemoteAudioMuted(appContext, false)
            } else {
                when (joinMode) {
                    DmVideoJoinMode.VIDEO_ONLY -> {
                        PrivateVoiceCallSessionManager.setRemoteAudioMuted(appContext, true)
                        if (isMicActive.value) {
                            PrivateVoiceCallSessionManager.setMicEnabled(
                                context = appContext,
                                threadId = threadId,
                                peerName = currentPeerTitle(),
                                enabled = false,
                                markExplicitVoiceCall = false
                            )
                        }
                        _snackbarEvents.tryEmit("Watching $safeBroadcasterName's video (audio off). Tap Voice Call anytime to join audio.")
                    }
                    DmVideoJoinMode.LISTEN_ONLY -> {
                        PrivateVoiceCallSessionManager.setRemoteAudioMuted(appContext, false)
                        PrivateVoiceCallSessionManager.setMicEnabled(
                            context = appContext,
                            threadId = threadId,
                            peerName = currentPeerTitle(),
                            enabled = false,
                            markExplicitVoiceCall = false
                        )
                        PrivateVoiceCallSessionManager.markListenOnlyMode(
                            threadId = threadId,
                            peerName = currentPeerTitle()
                        )
                        _snackbarEvents.tryEmit("Watching $safeBroadcasterName's video (listen-only audio ON).")
                    }
                    DmVideoJoinMode.VIDEO_AND_AUDIO -> {
                        PrivateVoiceCallSessionManager.setRemoteAudioMuted(appContext, false)
                        val blockedByAdmin = activeThread?.isBlockedByGroupAdminTalking(currentUserId) == true
                        PrivateVoiceCallSessionManager.setMicEnabled(
                            context = appContext,
                            threadId = threadId,
                            peerName = currentPeerTitle(),
                            enabled = !blockedByAdmin,
                            markExplicitVoiceCall = !blockedByAdmin
                        )
                        if (blockedByAdmin) {
                            PrivateVoiceCallSessionManager.markListenOnlyMode(
                                threadId = threadId,
                                peerName = currentPeerTitle()
                            )
                            _snackbarEvents.tryEmit("Group DM Admin has priority mic — watching video in listen-only audio.")
                        } else {
                            if (isGroupAdminHere) {
                                repository.setGroupDmAdminTalking(threadId, true)
                            }
                            _snackbarEvents.tryEmit("Joined $safeBroadcasterName's Video & Audio — mic is LIVE.")
                        }
                    }
                }
            }
        }
    }

    /**
     * Viewer accepted transmitting their own audio while watching a DM / Group DM live video.
     * Upgrades the listen-only voice connection into a full two-way voice call.
     */
    fun acceptVideoCallAudioTransmit(myName: String) {
        val prompt = _pendingVideoAudioConsent.value
        _pendingVideoAudioConsent.value = null
        val thread = (threadState.value as? UiState.Success)?.data
        val isGroupAdminHere = thread?.isGroupAdmin(currentUserId) == true
        val (allowed, reason) = PrivateVoiceCallSessionManager.canStartOrJoinVoiceCall(threadId)
        if (!allowed) {
            _snackbarEvents.tryEmit(reason ?: "You can only be in 1 phone voice call at a time.")
            return
        }
        val (voiceQuotaOk, voiceQuotaMsg) = com.example.media.UsageQuotaManager.canUseVoiceCall(triggerPrompt = true)
        if (!voiceQuotaOk) {
            _snackbarEvents.tryEmit(voiceQuotaMsg ?: "Voice call limit reached.")
            return
        }
        if (thread != null && thread.isBlockedByGroupAdminTalking(currentUserId)) {
            _snackbarEvents.tryEmit("Group DM Admin has priority mic — staying in listen-only mode for now.")
            return
        }
        viewModelScope.launch {
            val connected = ensureCallConnected(
                myName = myName,
                markAsVoiceCall = true,
                isExplicitVoiceCall = true,
                isListenOnly = false,
                startForegroundService = true
            )
            if (!connected) return@launch
            PrivateVoiceCallSessionManager.setRemoteAudioMuted(appContext, false)
            PrivateVoiceCallSessionManager.setMicEnabled(
                context = appContext,
                threadId = threadId,
                peerName = currentPeerTitle(),
                enabled = true,
                markExplicitVoiceCall = true
            )
            if (isGroupAdminHere) {
                repository.setGroupDmAdminTalking(threadId, true)
            }
            val peer = prompt?.broadcasterName?.ifBlank { currentPeerTitle() } ?: currentPeerTitle()
            _snackbarEvents.tryEmit("Full voice call connected with $peer — microphone is LIVE.")
        }
    }

    /**
     * Connects two-way audio on this DM without opening a video feed (used when peer responds
     * "Join Audio Only" to a live video prompt).
     */
    fun joinAudioOnlyOnThread(myName: String) {
        val thread = (threadState.value as? UiState.Success)?.data
        val isGroupAdminHere = thread?.isGroupAdmin(currentUserId) == true
        val (allowed, reason) = PrivateVoiceCallSessionManager.canStartOrJoinVoiceCall(threadId)
        if (!allowed) {
            _snackbarEvents.tryEmit(reason ?: "You can only be in 1 phone voice call at a time.")
            return
        }
        val (voiceQuotaOk, voiceQuotaMsg) = com.example.media.UsageQuotaManager.canUseVoiceCall(triggerPrompt = true)
        if (!voiceQuotaOk) {
            _snackbarEvents.tryEmit(voiceQuotaMsg ?: "Voice call limit reached.")
            return
        }
        val safeName = myName.trim().ifBlank { "Member" }
        viewModelScope.launch {
            LivePttSessionManager.pauseAllPttForVoiceCall(appContext)
            val connected = ensureCallConnected(
                myName = safeName,
                markAsVoiceCall = true,
                isExplicitVoiceCall = true,
                isListenOnly = false,
                startForegroundService = true,
                initialRemoteAudioMuted = false
            )
            if (!connected) {
                LivePttSessionManager.resumePausedPttAfterVoiceCall(appContext)
                return@launch
            }
            PrivateVoiceCallSessionManager.setRemoteAudioMuted(appContext, false)
            val blockedByAdmin = thread?.isBlockedByGroupAdminTalking(currentUserId) == true
            PrivateVoiceCallSessionManager.setMicEnabled(
                context = appContext,
                threadId = threadId,
                peerName = currentPeerTitle(),
                enabled = !blockedByAdmin,
                markExplicitVoiceCall = !blockedByAdmin
            )
            if (blockedByAdmin) {
                PrivateVoiceCallSessionManager.markListenOnlyMode(
                    threadId = threadId,
                    peerName = currentPeerTitle()
                )
                _snackbarEvents.tryEmit("Group DM Admin has priority mic — audio connected in listen-only mode.")
            } else {
                if (isGroupAdminHere) {
                    repository.setGroupDmAdminTalking(threadId, true)
                }
                _snackbarEvents.tryEmit("Audio connected with ${currentPeerTitle()} — mic is LIVE.")
            }
        }
    }

    /**
     * Viewer declined transmitting their own audio while watching a DM / Group DM live video.
     * Keeps listen-only audio active so they hear the broadcaster without transmitting their own mic.
     */
    fun declineVideoCallAudioTransmit(customNotice: String? = null) {
        val prompt = _pendingVideoAudioConsent.value
        _pendingVideoAudioConsent.value = null
        viewModelScope.launch {
            PrivateVoiceCallSessionManager.setRemoteAudioMuted(appContext, false)
            PrivateVoiceCallSessionManager.setMicEnabled(
                context = appContext,
                threadId = threadId,
                peerName = currentPeerTitle(),
                enabled = false,
                markExplicitVoiceCall = false
            )
            PrivateVoiceCallSessionManager.markListenOnlyMode(
                threadId = threadId,
                peerName = currentPeerTitle()
            )
            val peer = prompt?.broadcasterName?.ifBlank { "the broadcaster" } ?: "the broadcaster"
            _snackbarEvents.tryEmit(
                customNotice ?: "Listen-only mode — you can hear $peer, they cannot hear you."
            )
        }
    }

    fun dismissPeerAudioJoinPromptKeepMuted() {
        _pendingPeerAudioJoinPrompt.value = null
        suppressedPeerAudioPromptUntilSilent = true
        PrivateVoiceCallSessionManager.setRemoteAudioMuted(appContext, true)
        _snackbarEvents.tryEmit("Keeping video audio off — tap Voice Call anytime to join audio.")
    }

    fun clearPendingPeerAudioJoinPromptAndAccept(myName: String) {
        _pendingPeerAudioJoinPrompt.value = null
        acceptVideoCallAudioTransmit(myName)
    }

    fun clearPendingPeerAudioJoinPromptListenOnly() {
        _pendingPeerAudioJoinPrompt.value = null
        declineVideoCallAudioTransmit("Listen-only audio ON — you can hear them while your mic stays muted.")
    }

    /**
     * Stops watching a peer's DM live video. If local mic/camera are off and the user did not
     * accept a full voice call, cleanly disconnects LiveKit and restores background PTT eligibility.
     */
    fun stopWatchingVideo(
        notifyStopped: Boolean = false,
        viewerName: String = "",
        viewerTier: StaffTier = StaffTier.USER,
        displayedTier: StaffTier = viewerTier,
        broadcasterName: String = ""
    ) {
        _watchingVideoUserId.value = null
        _pendingVideoAudioConsent.value = null
        lastPromptedVideoBroadcasterUid = null
        disconnectLiveKitIfIdle()
    }

    fun flipCamera() {
        val nextFront = !_useFrontCamera.value
        _useFrontCamera.value = nextFront
        PrivateVoiceCallSessionManager.flipCamera(appContext, nextFront)
    }

    fun clearStaleSelfVideoBroadcasterIfNeeded() {
        if (isCamActive.value || isConnectingCall.value || localVideoTrack.value != null || isLocallyMarkedBroadcastingVideo) {
            return
        }
        val activeThread = (threadState.value as? UiState.Success)?.data ?: return
        if (activeThread.isBroadcastingVideo(currentUserId)) {
            viewModelScope.launch {
                runCatching { repository.setDirectThreadVideoBroadcasting(threadId, broadcasting = false) }
            }
        }
    }

    fun ensureLocalVideoTrackReady() {
        if (!isCamActive.value || isConnectingCall.value) return
        val existing = PrivateVoiceCallSessionManager.refreshLocalVideoTrack(appContext, threadId)
        if (existing != null) return
        viewModelScope.launch {
            val ok = PrivateVoiceCallSessionManager.setCameraEnabled(
                context = appContext,
                threadId = threadId,
                enabled = true
            )
            if (!ok && PrivateVoiceCallSessionManager.currentLocalVideoTrackFor(threadId) == null) {
                clearVideoBroadcastingNow(useExternalScope = false)
                _snackbarEvents.tryEmit(
                    PrivateVoiceCallSessionManager.lastCameraError()
                        ?: "Camera stream disconnected — tap Video to restart."
                )
            }
        }
    }

    fun endCall(endedByName: String = "") {
        val thread = (threadState.value as? UiState.Success)?.data
        val isGroupAdminHere = thread?.isGroupAdmin(currentUserId) == true
        val activeSignalCallId = _outgoingCallId.value
            ?: PrivateVoiceCallSessionManager.activeVoiceCallId.value
        val actorName = endedByName.ifBlank { outgoingCallerDisplayName }
        clearLocalOutgoingRingState(stopTone = true)
        com.example.media.GlobalFloatingVideoManager.clearFloatingStateOnly(threadId)
        viewModelScope.launch {
            if (isGroupAdminHere && thread?.groupAdminTalking == true) {
                repository.setGroupDmAdminTalking(threadId, false)
            }
            if (thread != null && !thread.voxOfficial && (
                    !thread.isGroup ||
                        thread.voiceCallState == DirectThread.VOICE_CALL_RINGING ||
                        thread.voiceCallState == DirectThread.VOICE_CALL_ACTIVE
                    )
            ) {
                repository.endDirectThreadVoiceCall(
                    thread = thread,
                    expectedCallId = activeSignalCallId,
                    endedByName = actorName,
                    forceEndSession = !thread.isGroup
                )
            }
            clearVideoBroadcastingNow(
                useExternalScope = false,
                notifyStopped = true,
                stoppedByName = actorName
            )
            _watchingVideoUserId.value = null
            _pendingVideoAudioConsent.value = null
            lastPromptedVideoBroadcasterUid = null
            val restoredPtt = PrivateVoiceCallSessionManager.endCallForThread(appContext, threadId)
            _snackbarEvents.tryEmit(
                if (restoredPtt) "Call ended — Push-to-Talk connections restored."
                else "Call ended."
            )
        }
    }

    fun setPriorityChirpOptIn(optIn: Boolean) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.setDirectThreadPriorityChirpOptIn(thread, optIn)
                .onSuccess {
                    _snackbarEvents.tryEmit(
                        if (optIn) "Priority Break-In Chirps enabled for this chat."
                        else "Priority Break-In Chirps turned off for this chat."
                    )
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not update Priority Chirp setting")
                }
        }
    }

    fun syncPriorityChirpQuota() {
        viewModelScope.launch {
            repository.syncPriorityChirpHistoryFromServer(appContext)
        }
    }

    fun sendPriorityBreakInChirp(
        senderName: String,
        senderTier: StaffTier,
        messageText: String,
        pointsCost: Int,
        displayedSenderTier: StaffTier = senderTier,
        onInsufficientPoints: () -> Unit = {},
        onCloseDialog: () -> Unit = {}
    ) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        if (_isSending.value) return
        viewModelScope.launch {
            _isSending.value = true
            repository.sendPriorityBreakInChirp(
                thread = thread,
                senderName = senderName,
                senderTier = senderTier,
                messageText = messageText,
                pointsCost = pointsCost,
                displayedSenderTier = displayedSenderTier,
                appContext = appContext
            ).onSuccess {
                com.example.media.PttChirpSoundEngine.playPriorityBreakInChirp(urgent = pointsCost >= 2)
                onCloseDialog()
                _snackbarEvents.tryEmit(
                    when {
                        senderTier.isStaff() -> "Priority Chirp sent! (Free Staff Perk)"
                        pointsCost >= 2 -> "Urgent Break-In Chirp sent! (-2 pts)"
                        else -> "Priority Chirp sent! (-1 pt)"
                    }
                )
            }.onFailure { err ->
                val msg = err.message ?: "Could not send Priority Chirp"
                _snackbarEvents.tryEmit(msg)
                if (msg.contains("need", ignoreCase = true) && msg.contains("point", ignoreCase = true)) {
                    onCloseDialog()
                    onInsufficientPoints()
                } else if (
                    msg.contains("cooldown", ignoreCase = true) ||
                    msg.contains("suspended", ignoreCase = true) ||
                    msg.contains("suspension", ignoreCase = true)
                ) {
                    onCloseDialog()
                }
            }
            _isSending.value = false
        }
    }

    fun purchaseScrollingBanner(
        bannerText: String,
        colorHex: String,
        buyerName: String,
        staffTier: StaffTier = StaffTier.USER,
        onInsufficientPoints: () -> Unit = {},
        onSuccess: () -> Unit = {}
    ) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        if (_isSending.value) return
        viewModelScope.launch {
            _isSending.value = true
            repository.purchaseDirectThreadBanner(
                thread = thread,
                bannerText = bannerText,
                colorHex = colorHex,
                buyerName = buyerName,
                staffTier = staffTier
            ).onSuccess {
                _snackbarEvents.tryEmit(
                    if (staffTier.isStaff()) "Urgent Banner broadcast is LIVE — recipients alerted! (Free Staff Perk)"
                    else "Urgent Banner broadcast is LIVE — recipients alerted! (-1 pt)"
                )
                onSuccess()
            }.onFailure { err ->
                val msg = err.message ?: "Could not broadcast urgent banner"
                _snackbarEvents.tryEmit(msg)
                if (msg.contains("need", ignoreCase = true) && msg.contains("point", ignoreCase = true)) {
                    onInsufficientPoints()
                }
            }
            _isSending.value = false
        }
    }

    fun editScrollingBanner(
        bannerText: String,
        colorHex: String,
        onSuccess: () -> Unit = {}
    ) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        if (_isSending.value) return
        viewModelScope.launch {
            _isSending.value = true
            repository.updateDirectThreadBanner(
                thread = thread,
                bannerText = bannerText,
                colorHex = colorHex
            ).onSuccess {
                _snackbarEvents.tryEmit("Urgent banner updated & re-alerted.")
                onSuccess()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not update urgent banner")
            }
            _isSending.value = false
        }
    }

    fun deleteScrollingBanner(onSuccess: () -> Unit = {}) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        if (_isSending.value) return
        viewModelScope.launch {
            _isSending.value = true
            repository.deleteDirectThreadBanner(thread)
                .onSuccess {
                    _snackbarEvents.tryEmit("Urgent banner deleted.")
                    onSuccess()
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not delete urgent banner")
                }
            _isSending.value = false
        }
    }

    fun setGroupMemberMuted(
        targetUserId: String,
        targetName: String,
        mute: Boolean,
        activeThreadId: String = threadId,
        isGroupDm: Boolean = false
    ) {
        val currentThread = (threadState.value as? UiState.Success)?.data ?: return
        val effectiveThread = currentThread.copy(
            id = activeThreadId.ifBlank { currentThread.id },
            isGroup = currentThread.isGroup || isGroupDm || currentThread.isGroupConversation()
        )
        viewModelScope.launch {
            repository.setGroupDmUserMuted(effectiveThread, targetUserId, targetName, mute)
                .onSuccess {
                    _snackbarEvents.tryEmit(
                        if (mute) "$targetName has been muted in this group DM."
                        else "$targetName has been unmuted."
                    )
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not update mute state")
                }
        }
    }

    fun bounceGroupMember(targetUserId: String, targetName: String) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.bounceGroupDmUser(thread, targetUserId, targetName)
                .onSuccess {
                    _snackbarEvents.tryEmit("$targetName bounced from this group DM for 24 hours.")
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not bounce member")
                }
        }
    }

    fun removeGroupBounce(targetUserId: String, targetName: String) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.removeGroupDmBounce(thread, targetUserId)
                .onSuccess {
                    _snackbarEvents.tryEmit("Removed 24h bounce for $targetName.")
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not remove bounce")
                }
        }
    }

    fun banGroupMember(
        targetUserId: String,
        targetName: String,
        alsoRemoveFromParticipants: Boolean = false
    ) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.banGroupDmUser(thread, targetUserId, targetName, alsoRemoveFromParticipants)
                .onSuccess {
                    _snackbarEvents.tryEmit("$targetName banned from this group DM.")
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not ban member")
                }
        }
    }

    fun staffEditGroupName(newName: String, actorName: String) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.staffEditGroupDmName(thread, newName, actorName)
                .onSuccess {
                    _snackbarEvents.tryEmit("Group renamed to \"${newName.trim()}\".")
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not rename group")
                }
        }
    }

    fun staffRemoveGroupMember(targetUserId: String, targetName: String, actorName: String) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        val willRevertToDirect = thread.isGroup &&
            !thread.voxOfficial &&
            thread.companyOwnerId.isBlank() &&
            thread.participantIds.asSequence().filter { it.isNotBlank() && it != targetUserId }.distinct().count() == 2
        viewModelScope.launch {
            repository.staffRemoveGroupDmMember(thread, targetUserId, targetName, actorName)
                .onSuccess {
                    _snackbarEvents.tryEmit(
                        if (willRevertToDirect) {
                            "Removed $targetName. Chat reverted to a 1-on-1 DM."
                        } else {
                            "Removed $targetName from this group DM."
                        }
                    )
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not remove member")
                }
        }
    }

    fun removeGroupMember(
        targetUserId: String,
        targetName: String,
        actorName: String,
        actorTier: StaffTier
    ) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        val willRevertToDirect = thread.isGroup &&
            !thread.voxOfficial &&
            thread.companyOwnerId.isBlank() &&
            thread.participantIds.asSequence().filter { it.isNotBlank() && it != targetUserId }.distinct().count() == 2
        viewModelScope.launch {
            repository.removeUserFromDirectThread(
                thread = thread,
                targetUserId = targetUserId,
                targetName = targetName,
                actorName = actorName,
                isAppAdmin = actorTier == StaffTier.ADMIN,
                actorTier = actorTier
            ).onSuccess {
                _snackbarEvents.tryEmit(
                    if (willRevertToDirect) {
                        "Removed $targetName. Chat reverted to a 1-on-1 DM."
                    } else {
                        "Removed $targetName from this group DM."
                    }
                )
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not remove member")
            }
        }
    }

    fun staffSetGroupDisabled(disabled: Boolean, reason: String, actorName: String) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.staffSetGroupDmDisabled(thread, disabled, reason, actorName)
                .onSuccess {
                    _snackbarEvents.tryEmit(
                        if (disabled) "Group DM disabled due to violations."
                        else "Group DM re-enabled."
                    )
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not update group status")
                }
        }
    }

    private var recordedVisibleStaffJoinThreadId: String? = null
    private var activeVisibleStaffSession: Triple<String, String, StaffTier>? = null

    fun recordVisibleStaffJoinIfNeeded(
        thread: DirectThread?,
        staffName: String,
        staffTier: StaffTier,
        isStaff: Boolean
    ) {
        if (!isStaff || thread == null || _isInvisibleOwnerMode.value) return
        if (!thread.hasStaffAccessOpen() || thread.participantIds.contains(currentUserId)) return
        val resolvedTier = if (staffTier == StaffTier.ADMIN) StaffTier.ADMIN else StaffTier.SUPPORT
        activeVisibleStaffSession = Triple(thread.id, staffName, resolvedTier)
        if (thread.staffHelpJoinedIds.contains(currentUserId)) {
            recordedVisibleStaffJoinThreadId = thread.id
            return
        }
        if (recordedVisibleStaffJoinThreadId == thread.id) return
        recordedVisibleStaffJoinThreadId = thread.id
        viewModelScope.launch {
            repository.joinBusinessStaffHelp(
                thread = thread,
                staffName = staffName,
                staffTier = resolvedTier,
                invisible = false
            )
                .onFailure { err ->
                    Log.w(TAG, "Could not record visible staff join for thread ${thread.id}", err)
                    if (recordedVisibleStaffJoinThreadId == thread.id) {
                        recordedVisibleStaffJoinThreadId = null
                    }
                }
        }
    }

    fun switchStaffVisibility(invisible: Boolean, staffName: String, staffTier: StaffTier = StaffTier.SUPPORT) {
        val resolvedTier = if (staffTier == StaffTier.ADMIN) StaffTier.ADMIN else StaffTier.SUPPORT
        _isInvisibleOwnerMode.value = invisible
        if (invisible) {
            clearTypingNow()
        }
        _snackbarEvents.tryEmit(
            if (invisible) "Switched to Invisible Staff Mode — participants cannot see you."
            else "Switched to Visible Staff Mode — you can now send messages in this DM."
        )
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        if (!thread.hasStaffAccessOpen() || thread.participantIds.contains(currentUserId)) return
        if (!invisible) {
            activeVisibleStaffSession = Triple(thread.id, staffName, resolvedTier)
            if (!thread.staffHelpJoinedIds.contains(currentUserId)) {
                recordedVisibleStaffJoinThreadId = thread.id
                viewModelScope.launch {
                    repository.joinBusinessStaffHelp(
                        thread = thread,
                        staffName = staffName,
                        staffTier = resolvedTier,
                        invisible = false
                    )
                }
            }
        } else {
            val wasVisiblyJoined = activeVisibleStaffSession?.first == thread.id ||
                thread.staffHelpJoinedIds.contains(currentUserId)
            activeVisibleStaffSession = null
            if (recordedVisibleStaffJoinThreadId == thread.id) {
                recordedVisibleStaffJoinThreadId = null
            }
            if (wasVisiblyJoined) {
                viewModelScope.launch {
                    repository.leaveBusinessStaffHelp(
                        threadId = thread.id,
                        staffName = staffName,
                        staffTier = resolvedTier
                    )
                }
            }
        }
    }

    fun leaveVisibleStaffSessionIfNeeded(useExternalScope: Boolean = false) {
        val session = activeVisibleStaffSession ?: return
        activeVisibleStaffSession = null
        if (recordedVisibleStaffJoinThreadId == session.first) {
            recordedVisibleStaffJoinThreadId = null
        }
        val targetScope = if (useExternalScope) {
            CoroutineScope(SupervisorJob() + Dispatchers.IO)
        } else {
            viewModelScope
        }
        targetScope.launch {
            runCatching {
                repository.leaveBusinessStaffHelp(
                    threadId = session.first,
                    staffName = session.second,
                    staffTier = session.third
                )
            }
        }
    }

    fun unbanGroupMember(targetUserId: String, targetName: String) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.unbanGroupDmUser(thread, targetUserId)
                .onSuccess {
                    _snackbarEvents.tryEmit("Unbanned $targetName from this group DM.")
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not unban member")
                }
        }
    }

    fun setGroupSupportStaff(targetUserId: String, targetName: String, promote: Boolean) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.setGroupDmSupportStaff(thread, targetUserId, promote)
                .onSuccess {
                    _snackbarEvents.tryEmit(
                        if (promote) "$targetName is now Support Staff in this group DM (can mute & bounce)."
                        else "Removed $targetName from Group DM Support Staff."
                    )
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not update Group DM Support Staff")
                }
        }
    }

    fun setGroupPttAllowed(targetUserId: String, targetName: String, allowed: Boolean) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.setGroupDmPttAllowed(thread, targetUserId, allowed)
                .onSuccess {
                    _snackbarEvents.tryEmit(
                        if (allowed) "$targetName can now use Push-to-Talk in this group DM."
                        else "Revoked Push-to-Talk access for $targetName in this group DM."
                    )
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not update PTT speaker permissions")
                }
        }
    }

    fun setGroupBroadcastOnly(enabled: Boolean, actorName: String) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.setGroupDmBroadcastOnly(thread, enabled, actorName)
                .onSuccess {
                    _snackbarEvents.tryEmit(
                        if (enabled) "Broadcast-Only (Announcement Mode) turned ON."
                        else "Broadcast-Only mode turned OFF."
                    )
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not update Broadcast-Only setting")
                }
        }
    }

    fun setGroupAlwaysPttEnabled(context: Context, enabled: Boolean, actorName: String) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        if (!thread.isGroupConversation()) return
        val appContext = context.applicationContext
        val previous = thread.groupAlwaysPttEnabled
        LivePttSessionManager.setLocalGroupAlwaysPttEnabled(
            context = appContext,
            userId = currentUserId,
            threadId = thread.id,
            enabled = enabled
        )
        viewModelScope.launch {
            repository.setGroupDmAlwaysPttEnabled(thread, enabled, actorName)
                .onSuccess {
                    com.example.widget.VoxPttWidgetStore.syncFromDirectThreadsOnly(
                        context = appContext,
                        myUserId = currentUserId,
                        threads = listOf(thread.copy(groupAlwaysPttEnabled = enabled))
                    )
                    com.example.widget.VoxPttWidgetProvider.requestUpdate(appContext)
                    _snackbarEvents.tryEmit(
                        if (enabled) "Group Always PTT turned ON — members auto-connect unless they opt out."
                        else "Group Always PTT turned OFF."
                    )
                }
                .onFailure { err ->
                    LivePttSessionManager.setLocalGroupAlwaysPttEnabled(
                        context = appContext,
                        userId = currentUserId,
                        threadId = thread.id,
                        enabled = previous
                    )
                    _snackbarEvents.tryEmit(err.message ?: "Could not update Group Always PTT setting")
                }
        }
    }

    fun setGroupMemberAlwaysPttDisabled(context: Context, disabled: Boolean) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        if (!thread.isGroupConversation()) return
        val appContext = context.applicationContext
        val previous = thread.isMemberSelfDisabledGroupAlwaysPtt(currentUserId)
        LivePttSessionManager.setLocalGroupAlwaysPttSelfDisabled(
            context = appContext,
            userId = currentUserId,
            threadId = thread.id,
            disabled = disabled
        )
        viewModelScope.launch {
            repository.setGroupDmMemberAlwaysPttDisabled(thread, disabled)
                .onSuccess {
                    val updatedDisabledIds = if (disabled) {
                        (thread.groupAlwaysPttDisabledByUserIds + currentUserId).distinct()
                    } else {
                        thread.groupAlwaysPttDisabledByUserIds.filter { it != currentUserId }
                    }
                    com.example.widget.VoxPttWidgetStore.syncFromDirectThreadsOnly(
                        context = appContext,
                        myUserId = currentUserId,
                        threads = listOf(thread.copy(groupAlwaysPttDisabledByUserIds = updatedDisabledIds))
                    )
                    com.example.widget.VoxPttWidgetProvider.requestUpdate(appContext)
                    _snackbarEvents.tryEmit(
                        when {
                            disabled -> "Your Always PTT is OFF for this group — widget PTT will send voice notes."
                            thread.groupAlwaysPttEnabled -> "Your Always PTT is ON for this group — auto-connect active."
                            else -> "Personal opt-out cleared — will auto-connect if group owner turns Group Always PTT ON."
                        }
                    )
                }
                .onFailure { err ->
                    LivePttSessionManager.setLocalGroupAlwaysPttSelfDisabled(
                        context = appContext,
                        userId = currentUserId,
                        threadId = thread.id,
                        disabled = previous
                    )
                    _snackbarEvents.tryEmit(err.message ?: "Could not update your Always PTT override")
                }
        }
    }

    private val markedSeenMessageIds = mutableSetOf<String>()
    private val markedListenedMessageIds = mutableSetOf<String>()

    fun markMessagesSeenInGroup(messages: List<DirectMessage>) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        if (!thread.isGroupConversation() || thread.voxOfficial || currentUserId.isBlank()) return
        if (currentUserId !in thread.participantIds) return
        val pendingIds = messages.mapNotNull { msg ->
            if (msg.id.isBlank() ||
                msg.senderId == currentUserId ||
                !msg.isReceiptEligible() ||
                msg.seenBy.contains(currentUserId)
            ) {
                null
            } else if (markedSeenMessageIds.add(msg.id)) {
                msg.id
            } else {
                null
            }
        }
        if (pendingIds.isEmpty()) return
        viewModelScope.launch {
            repository.markDirectMessagesSeen(threadId, pendingIds)
                .onFailure {
                    markedSeenMessageIds.removeAll(pendingIds.toSet())
                }
        }
    }

    fun markMessageListenedInGroup(message: DirectMessage) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        if (!thread.isGroupConversation() || thread.voxOfficial || currentUserId.isBlank()) return
        if (currentUserId !in thread.participantIds) return
        if (message.id.isBlank() ||
            message.senderId == currentUserId ||
            !message.isAudioReceiptMessage() ||
            message.listenedBy.contains(currentUserId)
        ) {
            return
        }
        if (!markedListenedMessageIds.add(message.id)) return
        markedSeenMessageIds.add(message.id)
        viewModelScope.launch {
            repository.markDirectMessageListened(threadId, message.id)
                .onFailure {
                    markedListenedMessageIds.remove(message.id)
                }
        }
    }

    fun sendGroupUrgentAlert(
        senderName: String,
        senderTier: StaffTier,
        title: String,
        message: String,
        displayedSenderTier: StaffTier = senderTier,
        onSuccess: () -> Unit = {}
    ) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        if (_isSending.value) return
        viewModelScope.launch {
            _isSending.value = true
            repository.sendGroupDmUrgentAlert(
                thread = thread,
                senderName = senderName,
                senderTier = senderTier,
                title = title,
                message = message,
                displayedSenderTier = displayedSenderTier
            ).onSuccess {
                val recipientCount = (thread.participantIds.size - 1).coerceAtLeast(0)
                _snackbarEvents.tryEmit(
                    "Urgent Group Alert sent to $recipientCount member${if (recipientCount == 1) "" else "s"}'s phones!"
                )
                onSuccess()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not send urgent group alert")
            }
            _isSending.value = false
        }
    }

    fun acknowledgeUrgentMessage(message: DirectMessage) {
        if (message.id.isBlank()) return
        if (message.isAcknowledgedBy(currentUserId)) return
        viewModelScope.launch {
            repository.acknowledgeUrgentDirectMessage(
                threadId = threadId,
                messageId = message.id
            ).onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not acknowledge urgent alert")
            }
        }
    }

    fun setGroupSupervisor(targetUserId: String, targetName: String, makeSupervisor: Boolean) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.setGroupDmSupervisor(thread, targetUserId, targetName, makeSupervisor)
                .onSuccess {
                    _snackbarEvents.tryEmit(
                        if (makeSupervisor) "$targetName is now a Supervisor (Admin) in this company group DM."
                        else "Removed $targetName as Supervisor."
                    )
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not update Supervisor role")
                }
        }
    }

    fun sendWorkOrderFromChat(
        senderName: String,
        senderRole: String,
        targetUserId: String,
        targetName: String,
        orderType: WorkOrderType,
        priority: WorkOrderPriority,
        title: String,
        body: String,
        onSent: () -> Unit = {}
    ) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        val ownerId = thread.companyOwnerId.ifBlank { thread.effectiveGroupAdminId() }
        viewModelScope.launch {
            repository.sendWorkOrder(
                companyOwnerId = ownerId,
                threadId = thread.id,
                supervisorUids = thread.groupSupervisorIds,
                senderName = senderName,
                senderRole = senderRole,
                targetUserId = targetUserId,
                targetName = targetName,
                orderType = orderType,
                priority = priority,
                title = title,
                body = body
            ).onSuccess {
                val label = if (priority == WorkOrderPriority.URGENT) "URGENT ${orderType.label}" else orderType.label
                _snackbarEvents.tryEmit("$label sent to $targetName.")
                onSent()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not send work order")
            }
        }
    }

    fun submitEmployeeRequestFromChat(
        requesterName: String,
        category: EmployeeRequestCategory,
        subject: String,
        details: String,
        urgent: Boolean,
        onSubmitted: () -> Unit = {}
    ) {
        val thread = (threadState.value as? UiState.Success)?.data ?: return
        val ownerId = thread.companyOwnerId.ifBlank { thread.effectiveGroupAdminId() }
        viewModelScope.launch {
            repository.submitEmployeeRequest(
                companyOwnerId = ownerId,
                threadId = thread.id,
                supervisorUids = thread.groupSupervisorIds,
                requesterName = requesterName,
                category = category,
                subject = subject,
                details = details,
                urgent = urgent
            ).onSuccess {
                _snackbarEvents.tryEmit("Request submitted to your Company Owner & Supervisors.")
                onSubmitted()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not submit request")
            }
        }
    }

    fun requestBusinessStaffHelp(
        reason: String,
        requesterName: String = "Member",
        threadLabel: String = "",
        onRequested: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.requestBusinessStaffHelp(
                threadId = threadId,
                reason = reason,
                requesterName = requesterName,
                threadLabel = threadLabel.ifBlank { currentPeerTitle() }
            )
                .onSuccess {
                    _snackbarEvents.tryEmit("Help requested — VOX Staff & Admins have been notified and can now join this DM.")
                    onRequested()
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not request VOX Staff help")
                }
        }
    }

    fun requestAdminInDm(
        staffName: String,
        reason: String,
        threadLabel: String = "",
        onRequested: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.requestAdminInDm(
                threadId = threadId,
                staffName = staffName,
                reason = reason,
                threadLabel = threadLabel.ifBlank { currentPeerTitle() }
            )
                .onSuccess {
                    _snackbarEvents.tryEmit("Admin requested — App Admins have been notified and can join this DM now.")
                    onRequested()
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not request an Admin")
                }
        }
    }

    fun endBusinessStaffHelp(
        actorName: String,
        staffTier: StaffTier = StaffTier.USER,
        onEnded: () -> Unit = {}
    ) {
        activeVisibleStaffSession = null
        recordedVisibleStaffJoinThreadId = null
        viewModelScope.launch {
            repository.endBusinessStaffHelp(
                threadId = threadId,
                actorName = actorName,
                staffTier = staffTier
            )
                .onSuccess {
                    _snackbarEvents.tryEmit("Marked Resolved — Admin DM access is now closed.")
                    onEnded()
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not mark help session resolved")
                }
        }
    }

    fun forceStopDisabledSubAccountMedia(micDisabled: Boolean, videoDisabled: Boolean) {
        if (micDisabled && isMicActive.value) {
            viewModelScope.launch {
                PrivateVoiceCallSessionManager.setMicEnabled(
                    context = appContext,
                    threadId = threadId,
                    peerName = currentPeerTitle(),
                    enabled = false,
                    markExplicitVoiceCall = false
                )
                _snackbarEvents.tryEmit("Your microphone was disabled by your company owner.")
            }
        }
        if (videoDisabled && isCamActive.value) {
            clearVideoBroadcastingNow(useExternalScope = false)
            viewModelScope.launch {
                PrivateVoiceCallSessionManager.setCameraEnabled(
                    context = appContext,
                    threadId = threadId,
                    enabled = false
                )
                disconnectLiveKitIfIdle()
                _snackbarEvents.tryEmit("Your video camera was disabled by your company owner.")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        if (_isOutgoingRinging.value) {
            val thread = (threadState.value as? UiState.Success)?.data
            val pendingId = _outgoingCallId.value
            clearLocalOutgoingRingState(stopTone = true)
            if (thread != null && !pendingId.isNullOrBlank()) {
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    runCatching { repository.endDirectThreadVoiceCall(thread, expectedCallId = pendingId) }
                }
            }
        }
        clearTypingNow(useExternalScope = true)
        leaveVisibleStaffSessionIfNeeded(useExternalScope = true)
        if (!com.example.media.GlobalFloatingVideoManager.isFloatingForDm(threadId)) {
            clearVideoBroadcastingNow(useExternalScope = true)
        }
        PrivateVoiceCallSessionManager.onDirectChatScreenClosed(appContext, threadId)
    }

    private companion object {
        const val TAG = "DirectChatViewModel"
        const val STOP_TIMEOUT_MS = 5000L
        const val TYPING_HEARTBEAT_INTERVAL_MS = 3500L
        const val TYPING_IDLE_CLEAR_MS = 4500L
        const val VIDEO_VIEW_NOTIFY_COOLDOWN_MS = 5000L
        const val OUTGOING_RING_TIMEOUT_MS = 45_000L
    }
}
