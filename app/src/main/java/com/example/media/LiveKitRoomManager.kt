package com.example.media

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.twilio.audioswitch.AudioDevice
import io.livekit.android.AudioOptions
import io.livekit.android.AudioType
import io.livekit.android.ConnectOptions
import io.livekit.android.LiveKit
import io.livekit.android.LiveKitOverrides
import io.livekit.android.audio.AudioSwitchHandler
import io.livekit.android.events.DisconnectReason
import io.livekit.android.events.RoomEvent
import io.livekit.android.events.collect
import io.livekit.android.room.Room
import io.livekit.android.room.participant.AudioTrackPublishDefaults
import io.livekit.android.room.participant.VideoTrackPublishDefaults
import io.livekit.android.room.participant.VideoTrackPublishOptions
import io.livekit.android.room.track.CameraPosition
import io.livekit.android.room.track.DataPublishReliability
import io.livekit.android.room.track.LocalVideoTrack
import io.livekit.android.room.track.LocalVideoTrackOptions
import io.livekit.android.room.track.RemoteAudioTrack
import io.livekit.android.room.track.RemoteTrackPublication
import io.livekit.android.room.track.RemoteVideoTrack
import io.livekit.android.room.track.Track
import io.livekit.android.room.track.VideoCaptureParameter
import io.livekit.android.room.track.VideoEncoding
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicLong

data class RemoteVideoStream(
    val identity: String,
    val participantName: String,
    val track: RemoteVideoTrack
)

class LiveKitRoomManager(
    private val appContext: Context,
    private val forceLoudspeaker: Boolean = false,
    private val useMediaAudioType: Boolean = false
) {

    val isUsingMediaAudioType: Boolean
        get() = useMediaAudioType

    private val audioHandler = AudioSwitchHandler(appContext).apply {
        if (useMediaAudioType) {
            audioMode = AudioManager.MODE_NORMAL
            audioStreamType = AudioManager.STREAM_MUSIC
            audioAttributeUsageType = android.media.AudioAttributes.USAGE_MEDIA
            audioAttributeContentType = android.media.AudioAttributes.CONTENT_TYPE_SPEECH
            manageAudioFocus = false
        }
        preferredDeviceList = if (forceLoudspeaker) {
            listOf(
                AudioDevice.Speakerphone::class.java,
                AudioDevice.WiredHeadset::class.java,
                AudioDevice.BluetoothHeadset::class.java,
                AudioDevice.Earpiece::class.java
            )
        } else {
            listOf(
                AudioDevice.BluetoothHeadset::class.java,
                AudioDevice.WiredHeadset::class.java,
                AudioDevice.Speakerphone::class.java,
                AudioDevice.Earpiece::class.java
            )
        }
    }

    val room: Room = LiveKit.create(
        appContext = appContext,
        overrides = LiveKitOverrides(
            audioOptions = if (useMediaAudioType) {
                AudioOptions(
                    audioOutputType = AudioType.MediaAudioType(),
                    audioHandler = audioHandler
                )
            } else {
                AudioOptions(
                    audioHandler = audioHandler
                )
            }
        )
    )
    private val exceptionHandler = kotlinx.coroutines.CoroutineExceptionHandler { _, throwable ->
        Log.w(TAG, "Suppressed unhandled LiveKitRoomManager coroutine error: ${throwable.message}", throwable)
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + exceptionHandler)
    private val connectMutex = Mutex()
    private var eventJob: Job? = null
    private var autoReconnectJob: Job? = null
    private var networkVerifyJob: Job? = null
    private var keepAliveJob: Job? = null
    private val networkAvailableSignal = MutableSharedFlow<Unit>(extraBufferCapacity = 4)

    private val connectionEpoch = AtomicLong(0L)

    @Volatile
    private var intentionalDisconnect: Boolean = false

    @Volatile
    private var hasEverConnectedToCurrentRoom: Boolean = false

    @Volatile
    private var registeredNetworkCallback: ConnectivityManager.NetworkCallback? = null

    @Volatile
    private var lastActiveNetworkHandle: Long? = null

    private val _lastDisconnectReason = MutableStateFlow<String?>(null)
    val lastDisconnectReason: StateFlow<String?> = _lastDisconnectReason.asStateFlow()

    private val _isConnected = MutableStateFlow(false)
    private val _isReconnecting = MutableStateFlow(false)

    private fun setConnectedState(connected: Boolean) {
        _isConnected.value = connected
        if (connected) {
            activeConnectedManagers.add(this)
        } else {
            activeConnectedManagers.remove(this)
        }
        _hasAnyActiveSessionFlow.value = activeConnectedManagers.isNotEmpty()
    }

    private fun setReconnectingState(reconnecting: Boolean) {
        if (_isReconnecting.value == reconnecting) return
        _isReconnecting.value = reconnecting
        if (reconnecting) {
            reconnectingManagers.add(this)
        } else {
            reconnectingManagers.remove(this)
        }
        _isAnyAudioReconnectingFlow.value = reconnectingManagers.isNotEmpty()
    }

    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()
    val isReconnecting: StateFlow<Boolean> = _isReconnecting.asStateFlow()

    private val _localVideoTrack = MutableStateFlow<LocalVideoTrack?>(null)
    val localVideoTrack: StateFlow<LocalVideoTrack?> = _localVideoTrack.asStateFlow()

    private val _remoteVideoTracks = MutableStateFlow(emptyMap<String, RemoteVideoTrack>())
    val remoteVideoTracks = _remoteVideoTracks.asStateFlow()

    private val _remoteVideoStreams = MutableStateFlow<List<RemoteVideoStream>>(emptyList())
    val remoteVideoStreams: StateFlow<List<RemoteVideoStream>> = _remoteVideoStreams.asStateFlow()

    private val _remoteActiveSpeakerName = MutableStateFlow<String?>(null)
    val remoteActiveSpeakerName: StateFlow<String?> = _remoteActiveSpeakerName.asStateFlow()

    private val _remoteActiveSpeakerId = MutableStateFlow<String?>(null)
    val remoteActiveSpeakerId: StateFlow<String?> = _remoteActiveSpeakerId.asStateFlow()

    private val _hasRemoteAudioTrack = MutableStateFlow(false)
    val hasRemoteAudioTrack: StateFlow<Boolean> = _hasRemoteAudioTrack.asStateFlow()

    private val _remoteParticipantCount = MutableStateFlow(0)
    val remoteParticipantCount: StateFlow<Int> = _remoteParticipantCount.asStateFlow()

    /** Remote participants who have explicitly muted their call audio or mic (identity -> displayName). */
    private val _remoteMutedParticipants = MutableStateFlow<Map<String, String>>(emptyMap())
    val remoteMutedParticipants: StateFlow<Map<String, String>> = _remoteMutedParticipants.asStateFlow()

    /** Emits (displayName, isMuted) whenever a remote participant toggles mute during a call. */
    private val _remoteMuteChangeEvents = MutableSharedFlow<Pair<String, Boolean>>(extraBufferCapacity = 16)
    val remoteMuteChangeEvents: SharedFlow<Pair<String, Boolean>> = _remoteMuteChangeEvents.asSharedFlow()

    @Volatile
    private var audioOutputRoute: AudioOutputRoute = if (forceLoudspeaker) {
        AudioOutputRoute.SPEAKER
    } else {
        AudioOutputRouteManager.currentRoute.value
    }

    @Volatile
    private var hasExplicitRouteOverride: Boolean = forceLoudspeaker

    @Volatile
    private var audioRoutingEnabled: Boolean = true

    @Volatile
    private var remoteAudioMuted: Boolean = false

    @Volatile
    private var remoteAudioVolumeGain: Double = 1.0

    @Volatile
    private var reconcilingAudioDevice: Boolean = false

    private fun shouldKeepNormalMediaModeForCurrentRoute(): Boolean {
        if (audioOutputRoute == AudioOutputRoute.EARPIECE ||
            audioOutputRoute == AudioOutputRoute.BLUETOOTH ||
            AudioOutputRouteManager.isBluetoothAvailable.value
        ) {
            return false
        }
        return useMediaAudioType || LivePttSessionManager.shouldUseNormalModeForBackgroundVolumePtt()
    }

    init {
        audioHandler.audioDeviceChangeListener = { devices, selected ->
            if (!reconcilingAudioDevice && _isConnected.value && audioRoutingEnabled) {
                reconcilingAudioDevice = true
                try {
                    val keepNormalMode = shouldKeepNormalMediaModeForCurrentRoute()
                    if (!keepNormalMode) {
                        val targetDevice = when (audioOutputRoute) {
                            AudioOutputRoute.SPEAKER -> devices.firstOrNull { it is AudioDevice.Speakerphone }
                            AudioOutputRoute.EARPIECE -> devices.firstOrNull { it is AudioDevice.Earpiece }
                            AudioOutputRoute.BLUETOOTH -> devices.firstOrNull { it is AudioDevice.BluetoothHeadset }
                        }
                        if (targetDevice != null && selected != targetDevice) {
                            runCatching { audioHandler.selectDevice(targetDevice) }
                        }
                    }
                    AudioOutputRouteManager.applyRouteToAudioManager(
                        context = appContext,
                        route = audioOutputRoute,
                        forceInCommunicationMode = !keepNormalMode
                    )
                } finally {
                    reconcilingAudioDevice = false
                }
            }
        }
    }

    @Volatile
    private var connectedRoomName: String? = null

    @Volatile
    private var lastRoomName: String? = null

    @Volatile
    private var lastParticipantIdentity: String? = null

    @Volatile
    private var lastParticipantName: String? = null

    @Volatile
    var lastCameraError: String? = null
        private set

    private suspend fun awaitRoomConnectedOrSettled(maxAttempts: Int = 25): Boolean {
        var attempts = 0
        while ((room.state == Room.State.CONNECTING || room.state == Room.State.RECONNECTING) &&
            attempts < maxAttempts
        ) {
            delay(100L)
            attempts++
        }
        return room.state == Room.State.CONNECTED
    }

    private fun hasActiveInternetNetwork(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun registerNetworkCallbackIfNeeded() {
        if (registeredNetworkCallback != null) return
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        lastActiveNetworkHandle = runCatching { cm.activeNetwork?.networkHandle }.getOrNull()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                if (intentionalDisconnect || !hasEverConnectedToCurrentRoom) return
                val handle = runCatching { network.networkHandle }.getOrNull()
                val switchedNetwork = lastActiveNetworkHandle != null && handle != null && handle != lastActiveNetworkHandle
                val wasReconnecting = _isReconnecting.value
                lastActiveNetworkHandle = handle
                networkAvailableSignal.tryEmit(Unit)
                if ((switchedNetwork || wasReconnecting) && room.state == Room.State.CONNECTED) {
                    // Network returned or switched cleanly while LiveKit stayed CONNECTED:
                    // clear any lingering reconnecting pill right away and re-verify shortly
                    // in case the underlying socket blips during Wi-Fi <-> cellular handoff.
                    if (wasReconnecting && hasActiveInternetNetwork()) {
                        setReconnectingState(false)
                        setConnectedState(true)
                    }
                    networkVerifyJob?.cancel()
                    networkVerifyJob = scope.launch {
                        delay(1_200L)
                        if (intentionalDisconnect) return@launch
                        when (room.state) {
                            Room.State.CONNECTED -> {
                                setReconnectingState(false)
                                setConnectedState(true)
                            }
                            Room.State.RECONNECTING -> {
                                setReconnectingState(true)
                            }
                            Room.State.DISCONNECTED -> {
                                setReconnectingState(true)
                                setConnectedState(false)
                                startAutoReconnectLoop()
                            }
                            else -> Unit
                        }
                    }
                } else if (room.state == Room.State.DISCONNECTED) {
                    setReconnectingState(true)
                    setConnectedState(false)
                    startAutoReconnectLoop()
                }
            }

            override fun onLost(network: Network) {
                if (intentionalDisconnect || !hasEverConnectedToCurrentRoom) return
                val lostHandle = runCatching { network.networkHandle }.getOrNull()
                if (lostHandle != null && lastActiveNetworkHandle == lostHandle) {
                    lastActiveNetworkHandle = null
                }
                if (!hasActiveInternetNetwork()) {
                    setReconnectingState(true)
                    networkVerifyJob?.cancel()
                    networkVerifyJob = scope.launch {
                        delay(2_200L)
                        if (intentionalDisconnect) return@launch
                        if (hasActiveInternetNetwork() && room.state == Room.State.CONNECTED) {
                            setReconnectingState(false)
                        } else if (room.state == Room.State.DISCONNECTED) {
                            setReconnectingState(true)
                            setConnectedState(false)
                            startAutoReconnectLoop()
                        }
                    }
                }
            }
        }
        runCatching {
            cm.registerDefaultNetworkCallback(callback)
            registeredNetworkCallback = callback
        }.onFailure { err ->
            Log.w(TAG, "Unable to register default network callback: ${err.message}")
        }
    }

    private fun unregisterNetworkCallback() {
        val cb = registeredNetworkCallback ?: return
        registeredNetworkCallback = null
        lastActiveNetworkHandle = null
        networkVerifyJob?.cancel()
        networkVerifyJob = null
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        runCatching { cm.unregisterNetworkCallback(cb) }
    }

    /**
     * Sends a lightweight periodic keepalive over the LiveKit data channel while connected so
     * carrier NAT bindings, Wi-Fi routers, and LiveKit rooms never drop an idle Push-to-Talk
     * session when neither user has spoken for a long period.
     */
    private fun startKeepAliveLoop() {
        if (keepAliveJob?.isActive == true) return
        keepAliveJob = scope.launch {
            while (!intentionalDisconnect && hasEverConnectedToCurrentRoom) {
                delay(KEEPALIVE_INTERVAL_MS)
                if (intentionalDisconnect || !hasEverConnectedToCurrentRoom) return@launch
                when (room.state) {
                    Room.State.CONNECTED -> {
                        val hasNet = hasActiveInternetNetwork()
                        if (hasNet) {
                            val pingOk = runCatching {
                                room.localParticipant.publishData(
                                    data = KEEPALIVE_PAYLOAD,
                                    reliability = DataPublishReliability.LOSSY
                                )
                                true
                            }.getOrDefault(false)
                            if (pingOk && _isReconnecting.value && room.state == Room.State.CONNECTED) {
                                setReconnectingState(false)
                                setConnectedState(true)
                            }
                            syncRemoteParticipantCount()
                        }
                    }
                    Room.State.DISCONNECTED -> {
                        if (!intentionalDisconnect && hasEverConnectedToCurrentRoom) {
                            Log.d(TAG, "Keepalive detected silent disconnect for $lastRoomName — reconnecting")
                            setReconnectingState(true)
                            setConnectedState(false)
                            startAutoReconnectLoop()
                        }
                    }
                    else -> Unit
                }
            }
        }
    }

    fun isEffectivelyConnected(): Boolean =
        room.state == Room.State.CONNECTED && hasActiveInternetNetwork()

    fun refreshRemoteParticipantCount(): Int {
        syncRemoteParticipantCount()
        return _remoteParticipantCount.value
    }

    private fun startAutoReconnectLoop() {
        if (intentionalDisconnect || !hasEverConnectedToCurrentRoom) return
        val roomName = lastRoomName?.takeIf { it.isNotBlank() } ?: return
        val identity = lastParticipantIdentity?.takeIf { it.isNotBlank() } ?: return
        val name = lastParticipantName?.ifBlank { "Member" } ?: "Member"
        if (autoReconnectJob?.isActive == true) return
        autoReconnectJob = scope.launch {
            var attempt = 0
            while (!intentionalDisconnect && hasEverConnectedToCurrentRoom) {
                if (_isConnected.value && room.state == Room.State.CONNECTED) {
                    setReconnectingState(false)
                    return@launch
                }
                // Wait briefly for network availability or calm exponential backoff.
                val waitMs = when {
                    attempt == 0 -> 800L
                    attempt == 1 -> 1_800L
                    attempt == 2 -> 2_800L
                    else -> 3_800L
                }
                if (!hasActiveInternetNetwork()) {
                    kotlinx.coroutines.withTimeoutOrNull(waitMs) {
                        networkAvailableSignal.collect {
                            if (hasActiveInternetNetwork()) throw kotlinx.coroutines.CancellationException("net_back")
                        }
                    }
                } else {
                    delay(waitMs)
                }
                if (intentionalDisconnect || !hasEverConnectedToCurrentRoom) return@launch
                if (_isConnected.value && room.state == Room.State.CONNECTED) {
                    setReconnectingState(false)
                    return@launch
                }
                if (room.state == Room.State.RECONNECTING) {
                    // Let LiveKit SDK's own ICE restart finish without interrupting it.
                    attempt++
                    continue
                }
                attempt++
                val res = connectInternal(
                    roomName = roomName,
                    participantIdentity = identity,
                    participantName = name,
                    enableAudioRouting = audioRoutingEnabled
                )
                if (res.isSuccess) {
                    Log.d(TAG, "Calm auto-reconnect succeeded for $roomName on attempt $attempt")
                    setReconnectingState(false)
                    return@launch
                } else {
                    Log.w(TAG, "Auto-reconnect attempt $attempt for $roomName waiting for signal: ${res.exceptionOrNull()?.message}")
                }
            }
        }
    }

    suspend fun connectToRoom(
        roomName: String,
        participantIdentity: String,
        participantName: String,
        enableAudioRouting: Boolean = true
    ): Result<Unit> {
        intentionalDisconnect = false
        autoReconnectJob?.cancel()
        autoReconnectJob = null
        return connectInternal(
            roomName = roomName,
            participantIdentity = participantIdentity,
            participantName = participantName,
            enableAudioRouting = enableAudioRouting
        )
    }

    private suspend fun connectInternal(
        roomName: String,
        participantIdentity: String,
        participantName: String,
        enableAudioRouting: Boolean = true
    ): Result<Unit> = connectMutex.withLock {
        runCatching {
            if (intentionalDisconnect) {
                throw kotlinx.coroutines.CancellationException("Disconnected intentionally")
            }
            lastRoomName = roomName
            lastParticipantIdentity = participantIdentity
            lastParticipantName = participantName
            audioRoutingEnabled = enableAudioRouting

            if (_isConnected.value && room.state == Room.State.CONNECTED && connectedRoomName == roomName) {
                setReconnectingState(false)
                if (audioRoutingEnabled) {
                    syncDefaultRouteIfNeeded()
                    applyCurrentAudioOutputRoute()
                }
                applyRemoteAudioMuteState()
                syncRemoteAudioTrackPresence()
                syncRemoteVideoTracksFromRoom()
                registerNetworkCallbackIfNeeded()
                return@runCatching
            }

            suspend fun performConnectAttempt() {
                val attemptEpoch = connectionEpoch.incrementAndGet()
                if (room.state != Room.State.DISCONNECTED) {
                    eventJob?.cancel()
                    eventJob = null
                    runCatching { room.disconnect() }
                    connectedRoomName = null
                    if (!_isReconnecting.value) {
                        setConnectedState(false)
                    }
                    _hasRemoteAudioTrack.value = false
                    delay(220L)
                }
                val (serverUrl, token) = fetchConnectionDetails(roomName, participantIdentity, participantName)
                val ttlSeconds = inspectJwtTtlSeconds(token)
                if (ttlSeconds != null) {
                    Log.d(TAG, "Fetched LiveKit token for room=$roomName identity=$participantIdentity ttl=${ttlSeconds}s epoch=$attemptEpoch")
                    if (ttlSeconds <= 5L) {
                        Log.w(TAG, "LiveKit token TTL is nearly expired (${ttlSeconds}s) for room=$roomName")
                    }
                }
                applyMediaQualityPriority()
                startObservingRoomEvents(attemptEpoch)
                room.connect(serverUrl, token, ConnectOptions(autoSubscribe = true))
            }

            performConnectAttempt()
            if (!awaitRoomConnectedOrSettled(maxAttempts = 20)) {
                Log.w(TAG, "Room did not settle to CONNECTED after initial connect (state=${room.state}); retrying once")
                eventJob?.cancel()
                eventJob = null
                runCatching { room.disconnect() }
                connectedRoomName = null
                if (!_isReconnecting.value) {
                    setConnectedState(false)
                }
                _hasRemoteAudioTrack.value = false
                delay(320L)
                performConnectAttempt()
                if (!awaitRoomConnectedOrSettled(maxAttempts = 25)) {
                    setConnectedState(false)
                    connectedRoomName = null
                    _hasRemoteAudioTrack.value = false
                    error("Live connection could not settle (state=${room.state})")
                }
            }

            connectedRoomName = roomName
            hasEverConnectedToCurrentRoom = true
            setReconnectingState(false)
            setConnectedState(true)
            registerNetworkCallbackIfNeeded()
            startKeepAliveLoop()
            applyRemoteAudioMuteState()
            syncRemoteAudioTrackPresence()
            syncRemoteVideoTracksFromRoom()
            syncRemoteParticipantCount()
            if (audioRoutingEnabled) {
                syncDefaultRouteIfNeeded()
                applyCurrentAudioOutputRoute()
            } else {
                releaseLoudspeakerRoute()
            }
            // Re-sync shortly after connect so any already-published remote video tracks
            // and WebRTC audio routes are guaranteed to be attached.
            scope.launch {
                runCatching {
                    delay(400L)
                    if (_isConnected.value && room.state == Room.State.CONNECTED) {
                        if (audioRoutingEnabled) {
                            applyCurrentAudioOutputRoute()
                        }
                        applyRemoteAudioMuteState()
                        syncRemoteAudioTrackPresence()
                        syncRemoteVideoTracksFromRoom()
                        syncRemoteParticipantCount()
                    }
                    delay(1_100L)
                    if (_isConnected.value && room.state == Room.State.CONNECTED) {
                        syncRemoteAudioTrackPresence()
                        syncRemoteVideoTracksFromRoom()
                        syncRemoteParticipantCount()
                    }
                }.onFailure { err ->
                    Log.w(TAG, "Post-connect sync handled safely: ${err.message}")
                }
            }
        }
    }

    private fun syncDefaultRouteIfNeeded() {
        if (!hasExplicitRouteOverride) {
            audioOutputRoute = AudioOutputRouteManager.currentRoute.value
            updatePreferredDeviceListFor(audioOutputRoute)
        }
    }

    private fun updatePreferredDeviceListFor(route: AudioOutputRoute) {
        audioHandler.preferredDeviceList = when (route) {
            AudioOutputRoute.SPEAKER -> listOf(
                AudioDevice.Speakerphone::class.java,
                AudioDevice.WiredHeadset::class.java,
                AudioDevice.BluetoothHeadset::class.java,
                AudioDevice.Earpiece::class.java
            )
            AudioOutputRoute.EARPIECE -> listOf(
                AudioDevice.Earpiece::class.java,
                AudioDevice.WiredHeadset::class.java,
                AudioDevice.BluetoothHeadset::class.java,
                AudioDevice.Speakerphone::class.java
            )
            AudioOutputRoute.BLUETOOTH -> listOf(
                AudioDevice.BluetoothHeadset::class.java,
                AudioDevice.WiredHeadset::class.java,
                AudioDevice.Speakerphone::class.java,
                AudioDevice.Earpiece::class.java
            )
        }
    }

    /**
     * Switches audio output between Loudspeaker, Earpiece, and Bluetooth headset.
     */
    fun setAudioOutputRoute(route: AudioOutputRoute) {
        audioOutputRoute = route
        hasExplicitRouteOverride = true
        updatePreferredDeviceListFor(route)
        applyCurrentAudioOutputRoute()
        if (_isConnected.value && audioRoutingEnabled) {
            scope.launch {
                delay(180L)
                if (_isConnected.value && audioRoutingEnabled && audioOutputRoute == route) {
                    applyCurrentAudioOutputRoute()
                }
            }
        }
    }

    /**
     * Switches audio output between built-in loudspeaker (true) and regular phone speaker / earpiece (false).
     */
    fun setAudioOutputLoudspeaker(useLoudspeaker: Boolean) {
        setAudioOutputRoute(
            if (useLoudspeaker) AudioOutputRoute.SPEAKER else AudioOutputRoute.EARPIECE
        )
    }

    /**
     * Enables or releases Android communication audio routing without disconnecting video.
     */
    fun setAudioRoutingEnabled(enabled: Boolean) {
        audioRoutingEnabled = enabled
        if (enabled) {
            if (_isConnected.value) {
                syncDefaultRouteIfNeeded()
                applyCurrentAudioOutputRoute()
            }
        } else {
            releaseLoudspeakerRoute()
        }
    }

    /**
     * Mutes or unmutes incoming remote LiveKit audio tracks (used for Lock-Screen PTT Silent Mode
     * and Video-Only mode so voice audio stays silent while video runs).
     */
    fun setRemoteAudioMuted(muted: Boolean) {
        remoteAudioMuted = muted
        if (!muted) {
            audioRoutingEnabled = true
            if (_isConnected.value) {
                syncDefaultRouteIfNeeded()
                applyCurrentAudioOutputRoute()
            }
        }
        applyRemoteAudioMuteState()
    }

    /**
     * Broadcasts the local user's voice call mute state to all other participants in the room
     * via LiveKit's real-time data channel so everyone immediately sees when someone mutes/unmutes.
     */
    suspend fun broadcastCallMuteState(muted: Boolean, displayName: String) {
        if (!_isConnected.value || room.state != Room.State.CONNECTED) return
        val safeName = displayName.trim().ifBlank { lastParticipantName ?: "Member" }.take(40)
        runCatching {
            val payload = JSONObject().apply {
                put("type", "VOX_CALL_MUTE")
                put("muted", muted)
                put("name", safeName)
            }.toString().toByteArray(Charsets.UTF_8)
            room.localParticipant.publishData(
                data = payload,
                reliability = DataPublishReliability.RELIABLE
            )
        }.onFailure { err ->
            Log.w(TAG, "Unable to broadcast call mute state: ${err.message}")
        }
    }

    /**
     * Scales incoming remote LiveKit audio track gain (0.0..1.0) so loudspeaker volume
     * controls lower live PTT audio smoothly even below Android's hardware VOICE_CALL floor.
     */
    fun setRemoteAudioVolumeGain(gain: Double) {
        remoteAudioVolumeGain = gain.coerceIn(0.0, 1.0)
        applyRemoteAudioMuteState()
    }

    /**
     * Re-enforces the currently selected speakerphone, earpiece, or Bluetooth route on AudioManager.
     */
    fun reapplyCurrentAudioOutputRoute() {
        applyCurrentAudioOutputRoute()
    }

    private fun applyRemoteAudioMuteState() {
        val muted = remoteAudioMuted
        val targetGain = if (muted) 0.0 else remoteAudioVolumeGain.coerceIn(0.0, 1.0)
        val shouldEnable = !muted && targetGain > 0.001
        runCatching {
            room.remoteParticipants.values.forEach { participant ->
                participant.audioTrackPublications.forEach { (_, track) ->
                    val remoteAudio = track as? RemoteAudioTrack
                    remoteAudio?.let { audio ->
                        runCatching { audio.rtcTrack.setEnabled(shouldEnable) }
                        runCatching { audio.rtcTrack.setVolume(targetGain) }
                    }
                }
            }
        }.onFailure {
            Log.w(TAG, "Failed to update remote audio mute state: ${it.message}")
        }
    }

    private fun applyCurrentAudioOutputRoute() = runCatching {
        if (!audioRoutingEnabled) return@runCatching
        when (audioOutputRoute) {
            AudioOutputRoute.SPEAKER -> enforceLoudspeakerRoute()
            AudioOutputRoute.EARPIECE -> enforceEarpieceRoute()
            AudioOutputRoute.BLUETOOTH -> enforceBluetoothRoute()
        }
    }.onFailure { err ->
        Log.w(TAG, "applyCurrentAudioOutputRoute handled safely: ${err.message}")
    }.let { Unit }

    private fun enforceBluetoothRoute() {
        val keepNormalMode = shouldKeepNormalMediaModeForCurrentRoute()
        if (!keepNormalMode) {
            runCatching {
                val btDevice = audioHandler.availableAudioDevices.firstOrNull {
                    it is AudioDevice.BluetoothHeadset
                }
                if (btDevice != null) {
                    audioHandler.selectDevice(btDevice)
                }
            }.onFailure {
                Log.w(TAG, "AudioSwitchHandler Bluetooth selection failed: ${it.message}")
            }
        }

        AudioOutputRouteManager.applyRouteToAudioManager(
            context = appContext,
            route = AudioOutputRoute.BLUETOOTH,
            forceInCommunicationMode = !keepNormalMode
        )
    }

    private fun enforceEarpieceRoute() {
        runCatching {
            val earpieceDevice = audioHandler.availableAudioDevices.firstOrNull {
                it is AudioDevice.Earpiece
            }
            if (earpieceDevice != null) {
                audioHandler.selectDevice(earpieceDevice)
            }
        }.onFailure {
            Log.w(TAG, "AudioSwitchHandler earpiece selection failed: ${it.message}")
        }

        AudioOutputRouteManager.applyRouteToAudioManager(
            context = appContext,
            route = AudioOutputRoute.EARPIECE,
            forceInCommunicationMode = true
        )
    }

    /**
     * Routes LiveKit/WebRTC audio output to the phone's built-in loudspeaker instead of the earpiece.
     * Essential for walkie-talkie Push-to-Talk sessions.
     */
    fun enforceLoudspeakerRoute() {
        val keepNormalMode = shouldKeepNormalMediaModeForCurrentRoute()
        if (!keepNormalMode) {
            runCatching {
                val speakerDevice = audioHandler.availableAudioDevices.firstOrNull {
                    it is AudioDevice.Speakerphone
                }
                if (speakerDevice != null) {
                    audioHandler.selectDevice(speakerDevice)
                }
            }.onFailure {
                Log.w(TAG, "AudioSwitchHandler speaker selection failed: ${it.message}")
            }
        }

        AudioOutputRouteManager.applyRouteToAudioManager(
            context = appContext,
            route = AudioOutputRoute.SPEAKER,
            forceInCommunicationMode = !keepNormalMode
        )
    }

    private fun releaseLoudspeakerRoute() {
        AudioOutputRouteManager.releaseToSystemMediaMode(appContext)
    }

    private fun syncRemoteVideoTracksFromRoom() {
        runCatching {
            val tracksByIdentity = LinkedHashMap<String, RemoteVideoTrack>()
            val streams = mutableListOf<RemoteVideoStream>()

            room.remoteParticipants.values.forEach { participant ->
                val identity = participant.identity?.value?.takeIf { it.isNotBlank() }
                    ?: participant.sid?.value?.takeIf { it.isNotBlank() }
                    ?: return@forEach
                val displayName = participant.name?.takeIf { it.isNotBlank() }.orEmpty()

                var resolvedTrack: RemoteVideoTrack? = null
                participant.videoTrackPublications.forEach { (pub, track) ->
                    val remotePub = pub as? RemoteTrackPublication
                    if (remotePub != null && !remotePub.subscribed) {
                        runCatching { remotePub.setSubscribed(true) }
                    }
                    val remoteVideo = (track as? RemoteVideoTrack)
                        ?: (pub.track as? RemoteVideoTrack)
                    if (remoteVideo != null && !pub.muted && resolvedTrack == null) {
                        resolvedTrack = remoteVideo
                    }
                }

                if (resolvedTrack != null) {
                    tracksByIdentity[identity] = resolvedTrack!!
                    streams += RemoteVideoStream(
                        identity = identity,
                        participantName = displayName,
                        track = resolvedTrack!!
                    )
                }
            }

            _remoteVideoTracks.value = tracksByIdentity
            _remoteVideoStreams.value = streams
        }.onFailure {
            Log.w(TAG, "Failed to sync remote video tracks: ${it.message}")
        }
    }

    private fun syncRemoteAudioTrackPresence() {
        val hasAudio = runCatching {
            room.remoteParticipants.values.any { participant ->
                participant.audioTrackPublications.any { (pub, track) ->
                    !pub.muted && (track is RemoteAudioTrack || pub.track is RemoteAudioTrack || pub.subscribed)
                }
            }
        }.getOrDefault(false)
        _hasRemoteAudioTrack.value = hasAudio
    }

    private fun syncRemoteParticipantCount() {
        val count = runCatching {
            room.remoteParticipants.values.count { participant ->
                val id = participant.identity?.value.orEmpty()
                !id.startsWith("vox_owner_audit_")
            }
        }.getOrDefault(0)
        _remoteParticipantCount.value = count
    }

    private fun startObservingRoomEvents(observedEpoch: Long) {
        eventJob?.cancel()
        eventJob = scope.launch {
            room.events.collect { event ->
                if (connectionEpoch.get() != observedEpoch) return@collect
                runCatching {
                when (event) {
                    is RoomEvent.TrackPublished -> {
                        val localTrack = event.publication.track as? LocalVideoTrack
                        if (localTrack != null && event.participant == room.localParticipant) {
                            _localVideoTrack.value = localTrack
                        } else if (event.participant != room.localParticipant) {
                            val remotePub = event.publication as? RemoteTrackPublication
                            if (remotePub != null && remotePub.kind == Track.Kind.VIDEO && !remotePub.subscribed) {
                                runCatching { remotePub.setSubscribed(true) }
                            }
                            syncRemoteVideoTracksFromRoom()
                            syncRemoteAudioTrackPresence()
                        }
                        if (LivePttSessionManager.shouldUseNormalModeForBackgroundVolumePtt()) {
                            applyCurrentAudioOutputRoute()
                        }
                    }
                    is RoomEvent.TrackUnpublished -> {
                        if (event.participant == room.localParticipant &&
                            event.publication.source == Track.Source.CAMERA
                        ) {
                            val activeNow = resolveLocalCameraTrack()
                            if (activeNow != null) {
                                _localVideoTrack.value = activeNow
                            } else if (event.publication.track == null || event.publication.track === _localVideoTrack.value) {
                                _localVideoTrack.value = null
                            }
                        } else if (event.participant != room.localParticipant) {
                            syncRemoteVideoTracksFromRoom()
                            syncRemoteAudioTrackPresence()
                        }
                    }
                    is RoomEvent.TrackSubscribed -> {
                        if (event.track is RemoteAudioTrack) {
                            val remoteAudio = event.track as RemoteAudioTrack
                            if (remoteAudioMuted) {
                                runCatching { remoteAudio.rtcTrack.setEnabled(false) }
                                runCatching { remoteAudio.rtcTrack.setVolume(0.0) }
                            }
                            syncRemoteAudioTrackPresence()
                            val remoteId = event.participant.identity?.value.orEmpty()
                            if (remoteId.isNotBlank() &&
                                !event.publication.muted &&
                                _remoteActiveSpeakerId.value.isNullOrBlank()
                            ) {
                                _remoteActiveSpeakerId.value = remoteId
                                _remoteActiveSpeakerName.value =
                                    event.participant.name?.takeIf { it.isNotBlank() } ?: remoteId
                            }
                            if (audioRoutingEnabled) {
                                applyCurrentAudioOutputRoute()
                            }
                        } else if (forceLoudspeaker && audioRoutingEnabled) {
                            applyCurrentAudioOutputRoute()
                        }
                        if (event.track is RemoteVideoTrack) {
                            syncRemoteVideoTracksFromRoom()
                        }
                    }
                    is RoomEvent.TrackUnsubscribed -> {
                        if (event.track is RemoteAudioTrack) {
                            val unsubId = event.participant.identity?.value.orEmpty()
                            if (unsubId.isNotBlank() && _remoteActiveSpeakerId.value == unsubId) {
                                val nextSpeaker = room.activeSpeakers.firstOrNull { sp ->
                                    val id = sp.identity?.value
                                    id != null && id != room.localParticipant.identity?.value && id != unsubId
                                }
                                _remoteActiveSpeakerId.value = nextSpeaker?.identity?.value
                                _remoteActiveSpeakerName.value = nextSpeaker?.let { sp ->
                                    sp.name?.takeIf { it.isNotBlank() } ?: sp.identity?.value
                                }
                            }
                            syncRemoteAudioTrackPresence()
                        }
                        if (event.track is RemoteVideoTrack) {
                            syncRemoteVideoTracksFromRoom()
                        }
                    }
                    is RoomEvent.TrackMuted,
                    is RoomEvent.TrackUnmuted -> {
                        syncRemoteVideoTracksFromRoom()
                        syncRemoteAudioTrackPresence()
                        val pub = when (event) {
                            is RoomEvent.TrackMuted -> event.publication
                            is RoomEvent.TrackUnmuted -> event.publication
                            else -> null
                        }
                        val participant = when (event) {
                            is RoomEvent.TrackMuted -> event.participant
                            is RoomEvent.TrackUnmuted -> event.participant
                            else -> null
                        }
                        if (pub?.kind == Track.Kind.AUDIO &&
                            participant != null &&
                            participant != room.localParticipant
                        ) {
                            val remoteId = participant.identity?.value.orEmpty()
                            val remoteName = participant.name?.takeIf { it.isNotBlank() } ?: remoteId.ifBlank { "Partner" }
                            val isMutedNow = event is RoomEvent.TrackMuted
                            if (remoteId.isNotBlank()) {
                                val wasMuted = _remoteMutedParticipants.value.containsKey(remoteId)
                                _remoteMutedParticipants.update { current ->
                                    if (isMutedNow) current + (remoteId to remoteName) else current - remoteId
                                }
                                if (wasMuted != isMutedNow) {
                                    _remoteMuteChangeEvents.tryEmit(remoteName to isMutedNow)
                                }
                                if (!isMutedNow && _remoteActiveSpeakerId.value.isNullOrBlank()) {
                                    _remoteActiveSpeakerId.value = remoteId
                                    _remoteActiveSpeakerName.value = remoteName
                                } else if (isMutedNow && _remoteActiveSpeakerId.value == remoteId) {
                                    val nextSpeaker = room.activeSpeakers.firstOrNull { sp ->
                                        val id = sp.identity?.value
                                        id != null && id != room.localParticipant.identity?.value && id != remoteId
                                    }
                                    _remoteActiveSpeakerId.value = nextSpeaker?.identity?.value
                                    _remoteActiveSpeakerName.value = nextSpeaker?.let { sp ->
                                        sp.name?.takeIf { it.isNotBlank() } ?: sp.identity?.value
                                    }
                                }
                            }
                        }
                        if (event is RoomEvent.TrackUnmuted &&
                            event.publication.kind == Track.Kind.AUDIO &&
                            audioRoutingEnabled
                        ) {
                            applyCurrentAudioOutputRoute()
                        }
                    }
                    is RoomEvent.DataReceived -> {
                        val raw = runCatching { event.data.toString(Charsets.UTF_8) }.getOrNull().orEmpty()
                        if (raw.startsWith("{") && raw.contains("VOX_CALL_MUTE")) {
                            runCatching {
                                val obj = JSONObject(raw)
                                if (obj.optString("type") == "VOX_CALL_MUTE") {
                                    val isMutedNow = obj.optBoolean("muted", false)
                                    val senderId = event.participant?.identity?.value.orEmpty()
                                        .ifBlank { obj.optString("name", "remote") }
                                    val senderName = obj.optString("name", "").trim()
                                        .ifBlank { event.participant?.name?.takeIf { it.isNotBlank() } ?: "Partner" }
                                    val wasMuted = _remoteMutedParticipants.value.containsKey(senderId)
                                    _remoteMutedParticipants.update { current ->
                                        if (isMutedNow) current + (senderId to senderName) else current - senderId
                                    }
                                    if (wasMuted != isMutedNow) {
                                        _remoteMuteChangeEvents.tryEmit(senderName to isMutedNow)
                                    }
                                }
                            }
                        }
                    }
                    is RoomEvent.ParticipantConnected -> {
                        syncRemoteParticipantCount()
                        syncRemoteVideoTracksFromRoom()
                        syncRemoteAudioTrackPresence()
                        if (audioRoutingEnabled) {
                            applyCurrentAudioOutputRoute()
                        }
                    }
                    is RoomEvent.ParticipantDisconnected -> {
                        val leftId = event.participant.identity?.value.orEmpty()
                        if (leftId.isNotBlank()) {
                            _remoteMutedParticipants.update { it - leftId }
                            if (_remoteActiveSpeakerId.value == leftId) {
                                val nextSpeaker = room.activeSpeakers.firstOrNull { sp ->
                                    val id = sp.identity?.value
                                    id != null && id != room.localParticipant.identity?.value && id != leftId
                                }
                                _remoteActiveSpeakerId.value = nextSpeaker?.identity?.value
                                _remoteActiveSpeakerName.value = nextSpeaker?.let { sp ->
                                    sp.name?.takeIf { it.isNotBlank() } ?: sp.identity?.value
                                }
                            }
                        }
                        syncRemoteParticipantCount()
                        syncRemoteVideoTracksFromRoom()
                        syncRemoteAudioTrackPresence()
                    }
                    is RoomEvent.Reconnecting -> {
                        if (!intentionalDisconnect) {
                            Log.d(TAG, "LiveKit reconnecting audio for ${lastRoomName.orEmpty()}")
                            setReconnectingState(true)
                            _remoteActiveSpeakerName.value = null
                            _remoteActiveSpeakerId.value = null
                        }
                    }
                    is RoomEvent.Reconnected -> {
                        Log.d(TAG, "LiveKit audio reconnected for ${lastRoomName.orEmpty()}")
                        connectedRoomName = lastRoomName
                        hasEverConnectedToCurrentRoom = true
                        setReconnectingState(false)
                        setConnectedState(true)
                        startKeepAliveLoop()
                        applyRemoteAudioMuteState()
                        syncRemoteParticipantCount()
                        syncRemoteAudioTrackPresence()
                        syncRemoteVideoTracksFromRoom()
                        resolveLocalCameraTrack()?.let { _localVideoTrack.value = it }
                        if (audioRoutingEnabled) {
                            applyCurrentAudioOutputRoute()
                        }
                    }
                    is RoomEvent.ActiveSpeakersChanged -> {
                        val localId = room.localParticipant.identity?.value
                        val remoteSpeaker = event.speakers.firstOrNull { speaker ->
                            speaker.identity?.value != localId
                        }
                        _remoteActiveSpeakerId.value = remoteSpeaker?.identity?.value
                        _remoteActiveSpeakerName.value = remoteSpeaker?.let { sp ->
                            sp.name?.takeIf { it.isNotBlank() } ?: sp.identity?.value ?: "Partner"
                        }
                        if (remoteSpeaker != null &&
                            audioRoutingEnabled &&
                            !AudioOutputRouteManager.isCurrentCommunicationDeviceMatching(appContext, audioOutputRoute)
                        ) {
                            applyCurrentAudioOutputRoute()
                        }
                    }
                    is RoomEvent.Disconnected -> {
                        val reasonName = event.reason?.name ?: "UNKNOWN"
                        val errMsg = event.error?.message
                        val reasonSummary = if (!errMsg.isNullOrBlank()) "$reasonName ($errMsg)" else reasonName
                        _lastDisconnectReason.value = reasonSummary
                        Log.w(
                            TAG,
                            "RoomEvent.Disconnected room=${lastRoomName.orEmpty()} identity=${lastParticipantIdentity.orEmpty()} " +
                                "reason=$reasonSummary intentional=$intentionalDisconnect " +
                                "hadConnected=$hasEverConnectedToCurrentRoom epoch=$observedEpoch"
                        )
                        val isTerminalServerKick = event.reason == DisconnectReason.PARTICIPANT_REMOVED ||
                            event.reason == DisconnectReason.ROOM_DELETED ||
                            event.reason == DisconnectReason.CLIENT_INITIATED
                        val shouldAutoReconnect = !intentionalDisconnect &&
                            !isTerminalServerKick &&
                            hasEverConnectedToCurrentRoom &&
                            !lastRoomName.isNullOrBlank() &&
                            !lastParticipantIdentity.isNullOrBlank()
                        // CRITICAL: Set reconnecting=true BEFORE clearing connected/remoteParticipantCount
                        // so downstream PTT/call collectors immediately recognize a transport drop and
                        // never mistake it for a clean disconnect or peer departure.
                        if (shouldAutoReconnect) {
                            Log.d(TAG, "Unexpected disconnect ($reasonSummary) for $lastRoomName — entering calm reconnect mode")
                            setReconnectingState(true)
                        } else {
                            setReconnectingState(false)
                        }
                        connectedRoomName = null
                        setConnectedState(false)
                        _hasRemoteAudioTrack.value = false
                        _remoteParticipantCount.value = 0
                        _remoteMutedParticipants.value = emptyMap()
                        _localVideoTrack.value = null
                        _remoteVideoTracks.value = emptyMap()
                        _remoteVideoStreams.value = emptyList()
                        _remoteActiveSpeakerName.value = null
                        _remoteActiveSpeakerId.value = null
                        if (shouldAutoReconnect) {
                            startAutoReconnectLoop()
                        } else {
                            if (!hasAnyActiveSession() &&
                                !LivePttSessionManager.isConnected.value &&
                                !PrivateVoiceCallSessionManager.isVoiceCallActive.value
                            ) {
                                runCatching { audioHandler.stop() }
                                releaseLoudspeakerRoute()
                            }
                        }
                    }
                    else -> Unit
                }
                }.onFailure { err ->
                    Log.w(TAG, "RoomEvent handling error caught: ${err.message}")
                }
            }
        }
    }

    fun isHdPriorityActive(): Boolean = UsageQuotaManager.hasHdMediaPriority()

    private fun currentVideoCaptureParams(): VideoCaptureParameter {
        // Use native 4:3 full-sensor aspect ratio (960x720 HD / 640x480 SD) so Android front
        // cameras capture their widest uncropped field of view instead of 16:9 sensor crop-zoom.
        return if (UsageQuotaManager.hasHdMediaPriority()) {
            VideoCaptureParameter(width = 960, height = 720, maxFps = 30)
        } else {
            VideoCaptureParameter(width = 640, height = 480, maxFps = 24)
        }
    }

    private fun currentVideoEncoding(): VideoEncoding {
        return if (UsageQuotaManager.hasHdMediaPriority()) {
            VideoEncoding(maxBitrate = 1_700_000, maxFps = 30)
        } else {
            VideoEncoding(maxBitrate = 650_000, maxFps = 24)
        }
    }

    private fun applyMediaQualityPriority() {
        val hd = UsageQuotaManager.hasHdMediaPriority()
        runCatching {
            room.audioTrackPublishDefaults = AudioTrackPublishDefaults(
                audioBitrate = if (hd) 64_000 else 24_000,
                dtx = !hd,
                red = true
            )
            room.videoTrackCaptureDefaults = LocalVideoTrackOptions(
                captureParams = currentVideoCaptureParams()
            )
            room.videoTrackPublishDefaults = VideoTrackPublishDefaults(
                videoEncoding = currentVideoEncoding(),
                simulcast = hd
            )
        }.onFailure { err ->
            Log.w(TAG, "Failed to apply media quality priority (hd=$hd): ${err.message}")
        }
    }

    suspend fun setMicEnabled(enabled: Boolean): Boolean {
        if (!enabled) {
            return runCatching {
                room.localParticipant.setMicrophoneEnabled(false)
                if (_isConnected.value && audioRoutingEnabled) {
                    applyCurrentAudioOutputRoute()
                    scope.launch {
                        delay(160L)
                        if (_isConnected.value && audioRoutingEnabled) {
                            applyCurrentAudioOutputRoute()
                        }
                    }
                }
                true
            }.onFailure {
                Log.w(TAG, "Failed to mute mic: ${it.message}")
            }.getOrDefault(false)
        }
        awaitRoomConnectedOrSettled(maxAttempts = 20)
        if (room.state != Room.State.CONNECTED) {
            val cachedRoom = lastRoomName
            val cachedIdentity = lastParticipantIdentity
            val cachedName = lastParticipantName ?: "Member"
            if (!cachedRoom.isNullOrBlank() && !cachedIdentity.isNullOrBlank()) {
                Log.w(TAG, "Room state was ${room.state} before enabling mic; auto-reconnecting to $cachedRoom")
                delay(200L)
                connectToRoom(cachedRoom, cachedIdentity, cachedName)
                awaitRoomConnectedOrSettled(maxAttempts = 20)
            }
        }
        if (room.state != Room.State.CONNECTED) {
            Log.w(TAG, "Cannot enable mic while LiveKit room is not connected (state=${room.state})")
            return false
        }
        return runCatching {
            audioRoutingEnabled = true
            syncDefaultRouteIfNeeded()
            applyCurrentAudioOutputRoute()
            if (_localVideoTrack.value == null) applyMediaQualityPriority()
            room.localParticipant.setMicrophoneEnabled(true)
            applyCurrentAudioOutputRoute()
            scope.launch {
                for (delayMs in longArrayOf(120L, 320L)) {
                    delay(delayMs)
                    if (!_isConnected.value || !audioRoutingEnabled) break
                    applyCurrentAudioOutputRoute()
                }
            }
            true
        }.onFailure {
            Log.w(TAG, "Failed to enable mic: ${it.message}")
        }.getOrDefault(false)
    }

    suspend fun setCameraEnabled(enabled: Boolean): Boolean {
        if (!enabled) {
            lastCameraError = null
            val prevTrack = _localVideoTrack.value
            runCatching { room.localParticipant.setCameraEnabled(false) }
                .onFailure { Log.w(TAG, "Failed to disable camera: ${it.message}") }
            if (prevTrack != null) {
                runCatching { room.localParticipant.unpublishTrack(prevTrack) }
                runCatching { prevTrack.stopCapture() }
            }
            _localVideoTrack.value = null
            return true
        }

        lastCameraError = null
        val hasCameraPermission = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasCameraPermission) {
            lastCameraError = "Camera permission is required — please enable Camera access in App Settings."
            Log.w(TAG, "Cannot enable camera: CAMERA permission not granted")
            return false
        }

        // Wait briefly if the LiveKit room is still settling into CONNECTED state.
        awaitRoomConnectedOrSettled(maxAttempts = 25)
        if (room.state != Room.State.CONNECTED) {
            val cachedRoom = lastRoomName
            val cachedIdentity = lastParticipantIdentity
            val cachedName = lastParticipantName ?: "Member"
            if (!cachedRoom.isNullOrBlank() && !cachedIdentity.isNullOrBlank()) {
                Log.w(TAG, "Room state was ${room.state} before enabling camera; auto-reconnecting to $cachedRoom")
                delay(250L)
                connectToRoom(cachedRoom, cachedIdentity, cachedName)
                awaitRoomConnectedOrSettled(maxAttempts = 20)
            }
        }
        if (room.state != Room.State.CONNECTED) {
            lastCameraError = "Live video connection was interrupted — please tap Camera again."
            Log.w(TAG, "Cannot enable camera while LiveKit room is not connected (state=${room.state})")
            return false
        }

        suspend fun pollForLocalCameraTrack(maxAttempts: Int = 12): LocalVideoTrack? {
            var found = resolveLocalCameraTrack()
            var tries = 0
            while (found == null && tries < maxAttempts) {
                delay(120L)
                found = resolveLocalCameraTrack()
                tries++
            }
            return found
        }

        var lastException: Throwable? = null
        applyMediaQualityPriority()
        val publishOptions = VideoTrackPublishOptions(
            source = Track.Source.CAMERA,
            videoEncoding = currentVideoEncoding(),
            simulcast = false
        )

        // Attempt 1: Standard LiveKit camera enable (uses room.videoTrackCaptureDefaults & publishDefaults)
        val firstResult = runCatching {
            room.localParticipant.setCameraEnabled(true)
        }.onFailure { err ->
            lastException = err
            Log.w(TAG, "Primary setCameraEnabled(true) failed: ${err.message}", err)
        }.getOrDefault(false)

        var track = pollForLocalCameraTrack(maxAttempts = if (firstResult) 12 else 4)

        // Attempt 2: Reset to safe LiveKit SDK default capture/publish options and retry setCameraEnabled(true)
        if (track == null && room.state == Room.State.CONNECTED) {
            runCatching { room.localParticipant.setCameraEnabled(false) }
            runCatching {
                room.videoTrackCaptureDefaults = LocalVideoTrackOptions()
                room.videoTrackPublishDefaults = VideoTrackPublishDefaults(
                    videoEncoding = currentVideoEncoding(),
                    simulcast = false
                )
            }
            delay(250L)
            if (room.state == Room.State.CONNECTED) {
                val retryResult = runCatching {
                    room.localParticipant.setCameraEnabled(true)
                }.onFailure { err ->
                    lastException = err
                    Log.w(TAG, "Retry setCameraEnabled(true) with default options failed: ${err.message}", err)
                }.getOrDefault(false)
                track = pollForLocalCameraTrack(maxAttempts = if (retryResult) 12 else 6)
            }
        }

        // Attempt 3: Manual createVideoTrack + startCapture + publishVideoTrack fallback (front then back)
        if (track == null && room.state == Room.State.CONNECTED) {
            runCatching { room.localParticipant.setCameraEnabled(false) }
            delay(200L)
            for (position in listOf(CameraPosition.FRONT, CameraPosition.BACK)) {
                var candidate: LocalVideoTrack? = null
                val published = runCatching {
                    val manualTrack = room.localParticipant.createVideoTrack(
                        options = LocalVideoTrackOptions(position = position)
                    )
                    candidate = manualTrack
                    manualTrack.startCapture()
                    val ok = room.localParticipant.publishVideoTrack(manualTrack, publishOptions)
                    if (ok) manualTrack else null
                }.onFailure { err ->
                    lastException = err
                    Log.w(TAG, "Manual createVideoTrack($position) failed: ${err.message}", err)
                }.getOrNull()
                if (published != null) {
                    track = published
                    break
                } else {
                    runCatching { candidate?.stopCapture() }
                    runCatching { candidate?.stop() }
                }
            }
        }

        if (track != null) {
            runCatching { track.enabled = true }
            _localVideoTrack.value = track
            lastCameraError = null
            return true
        }

        _localVideoTrack.value = null
        val errDetail = lastException?.message?.takeIf { it.isNotBlank() }
        lastCameraError = if (errDetail != null && errDetail.contains("permission", ignoreCase = true)) {
            "Camera access was blocked by Android — please check Camera permission in App Settings."
        } else {
            "Camera could not open (it may be busy or unavailable on this device) — please try again."
        }
        Log.w(TAG, "All camera start attempts failed: ${lastException?.message}")
        return false
    }

    fun refreshLocalVideoTrack(): LocalVideoTrack? {
        val resolved = resolveLocalCameraTrack()
        if (resolved != null) {
            runCatching { resolved.enabled = true }
            _localVideoTrack.value = resolved
            return resolved
        }
        val existing = _localVideoTrack.value
        if (existing != null && room.state == Room.State.CONNECTED) {
            runCatching { existing.enabled = true }
            return existing
        }
        if (room.state != Room.State.CONNECTED) {
            _localVideoTrack.value = null
        }
        return _localVideoTrack.value
    }

    private fun resolveLocalCameraTrack(): LocalVideoTrack? {
        val fromSource = room.localParticipant.getTrackPublication(Track.Source.CAMERA)?.track as? LocalVideoTrack
        if (fromSource != null) return fromSource
        return room.localParticipant.videoTrackPublications
            .firstNotNullOfOrNull { (pub, track) ->
                (track as? LocalVideoTrack) ?: (pub.track as? LocalVideoTrack)
            }
    }

    fun flipCamera(useFront: Boolean) {
        runCatching {
            val videoTrack = resolveLocalCameraTrack() ?: _localVideoTrack.value ?: return
            videoTrack.switchCamera(
                position = if (useFront) CameraPosition.FRONT else CameraPosition.BACK
            )
        }.onFailure {
            Log.w(TAG, "Failed to flip camera: ${it.message}")
        }
    }

    suspend fun disconnectSuspend() = connectMutex.withLock {
        runCatching { room.localParticipant.setMicrophoneEnabled(false) }
        runCatching { room.localParticipant.setCameraEnabled(false) }
        disconnectInternal()
    }

    fun disconnect() {
        disconnectInternal()
    }

    private fun disconnectInternal() {
        connectionEpoch.incrementAndGet()
        intentionalDisconnect = true
        hasEverConnectedToCurrentRoom = false
        autoReconnectJob?.cancel()
        autoReconnectJob = null
        keepAliveJob?.cancel()
        keepAliveJob = null
        unregisterNetworkCallback()
        eventJob?.cancel()
        eventJob = null
        connectedRoomName = null
        runCatching { room.disconnect() }
        setReconnectingState(false)
        setConnectedState(false)
        if (!hasAnyActiveSession() &&
            !LivePttSessionManager.isConnected.value &&
            !PrivateVoiceCallSessionManager.isVoiceCallActive.value
        ) {
            runCatching { audioHandler.stop() }
            releaseLoudspeakerRoute()
        }
        _hasRemoteAudioTrack.value = false
        _remoteParticipantCount.value = 0
        _localVideoTrack.value = null
        _remoteVideoTracks.value = emptyMap()
        _remoteVideoStreams.value = emptyList()
        _remoteActiveSpeakerName.value = null
        _remoteActiveSpeakerId.value = null
    }

    private suspend fun fetchConnectionDetails(
        roomName: String,
        identity: String,
        name: String
    ): Pair<String, String> = kotlinx.coroutines.withContext(Dispatchers.IO) {
        val url = URL(TOKEN_ENDPOINT_URL)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("X-Sandbox-ID", SANDBOX_ID)
            doOutput = true
            connectTimeout = 10_000
            readTimeout = 10_000
        }
        try {
            val payload = JSONObject().apply {
                // Send both snake_case (LiveKit Sandbox spec) and camelCase so every user
                // joins the exact same roomName with their identity and display name intact.
                put("room_name", roomName)
                put("roomName", roomName)
                put("participant_name", name)
                put("participantName", name)
                put("participant_identity", identity)
                put("participantIdentity", identity)
            }.toString()
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            if (code !in 200..299) {
                val errBody = conn.errorStream?.bufferedReader()?.readText().orEmpty()
                throw IllegalStateException("Token server returned HTTP $code: $errBody")
            }
            val body = conn.inputStream.bufferedReader().readText()
            val json = JSONObject(body)
            val serverUrl = json.optString("serverUrl").ifBlank { LIVEKIT_URL }
            val token = if (json.has("participantToken")) {
                json.getString("participantToken")
            } else {
                json.getString("token")
            }
            serverUrl to token
        } finally {
            runCatching { conn.disconnect() }
        }
    }

    private fun inspectJwtTtlSeconds(jwt: String): Long? = runCatching {
        val parts = jwt.split('.')
        if (parts.size < 2) return null
        val decoded = android.util.Base64.decode(
            parts[1],
            android.util.Base64.URL_SAFE or android.util.Base64.NO_PADDING or android.util.Base64.NO_WRAP
        )
        val exp = JSONObject(String(decoded, Charsets.UTF_8)).optLong("exp", 0L)
        if (exp <= 0L) return null
        exp - (System.currentTimeMillis() / 1000L)
    }.getOrNull()

    companion object {
        private const val TAG = "LiveKitRoomManager"
        private const val LIVEKIT_URL = "wss://vox-r29t0v8w.livekit.cloud"
        private const val SANDBOX_ID = "vox-2qnude"
        private const val TOKEN_ENDPOINT_URL = "https://cloud-api.livekit.io/api/sandbox/connection-details"
        private const val KEEPALIVE_INTERVAL_MS = 25_000L
        private val KEEPALIVE_PAYLOAD = """{"t":"vox_ka"}""".toByteArray(Charsets.UTF_8)

        private val activeConnectedManagers = java.util.Collections.newSetFromMap(
            java.util.concurrent.ConcurrentHashMap<LiveKitRoomManager, Boolean>()
        )
        private val _hasAnyActiveSessionFlow = MutableStateFlow(false)
        val hasAnyActiveSessionFlow: StateFlow<Boolean> = _hasAnyActiveSessionFlow.asStateFlow()

        private val reconnectingManagers = java.util.Collections.newSetFromMap(
            java.util.concurrent.ConcurrentHashMap<LiveKitRoomManager, Boolean>()
        )
        private val _isAnyAudioReconnectingFlow = MutableStateFlow(false)
        val isAnyAudioReconnectingFlow: StateFlow<Boolean> = _isAnyAudioReconnectingFlow.asStateFlow()

        /**
         * Performs a lightweight live probe against the LiveKit Audio Relay token server
         * to verify the audio relay is reachable and issuing valid room tokens.
         */
        suspend fun probeAudioRelayHealth(): Pair<Boolean, String> = withContext(Dispatchers.IO) {
            val startedMs = System.currentTimeMillis()
            try {
                val url = URL(TOKEN_ENDPOINT_URL)
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("X-Sandbox-ID", SANDBOX_ID)
                    doOutput = true
                    connectTimeout = 6_000
                    readTimeout = 6_000
                }
                val payload = JSONObject().apply {
                    put("room_name", "vox_owner_health_probe")
                    put("roomName", "vox_owner_health_probe")
                    put("participant_name", "HealthProbe")
                    put("participantName", "HealthProbe")
                    put("participant_identity", "owner_health_probe")
                    put("participantIdentity", "owner_health_probe")
                }.toString()
                conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }

                val code = conn.responseCode
                val elapsedMs = (System.currentTimeMillis() - startedMs).coerceAtLeast(1L)
                if (code !in 200..299) {
                    return@withContext false to "Relay HTTP $code (${elapsedMs}ms)"
                }
                val body = conn.inputStream.bufferedReader().readText()
                val json = JSONObject(body)
                val token = json.optString("participantToken").ifBlank { json.optString("token") }
                val serverUrl = json.optString("serverUrl").ifBlank { LIVEKIT_URL }
                if (token.isBlank() || serverUrl.isBlank()) {
                    false to "Relay returned empty token (${elapsedMs}ms)"
                } else {
                    true to "LiveKit relay online · ${elapsedMs}ms"
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                val elapsedMs = (System.currentTimeMillis() - startedMs).coerceAtLeast(1L)
                false to "Relay error (${elapsedMs}ms): ${e.message?.take(60) ?: "Unreachable"}"
            }
        }

        fun hasAnyActiveSession(): Boolean = activeConnectedManagers.isNotEmpty()
    }
}
