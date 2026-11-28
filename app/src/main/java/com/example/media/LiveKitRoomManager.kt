package com.example.media

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.util.Log
import com.twilio.audioswitch.AudioDevice
import io.livekit.android.AudioOptions
import io.livekit.android.ConnectOptions
import io.livekit.android.LiveKit
import io.livekit.android.LiveKitOverrides
import io.livekit.android.audio.AudioSwitchHandler
import io.livekit.android.events.RoomEvent
import io.livekit.android.events.collect
import io.livekit.android.room.Room
import io.livekit.android.room.track.LocalVideoTrack
import io.livekit.android.room.track.RemoteAudioTrack
import io.livekit.android.room.track.RemoteTrackPublication
import io.livekit.android.room.track.RemoteVideoTrack
import io.livekit.android.room.track.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class RemoteVideoStream(
    val identity: String,
    val participantName: String,
    val track: RemoteVideoTrack
)

class LiveKitRoomManager(
    private val appContext: Context,
    private val forceLoudspeaker: Boolean = false
) {

    private val audioHandler = AudioSwitchHandler(appContext).apply {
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
            audioOptions = AudioOptions(
                audioHandler = audioHandler
            )
        )
    )
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val connectMutex = Mutex()
    private var eventJob: Job? = null

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _localVideoTrack = MutableStateFlow<LocalVideoTrack?>(null)
    val localVideoTrack: StateFlow<LocalVideoTrack?> = _localVideoTrack.asStateFlow()

    private val _remoteVideoTracks = MutableStateFlow(emptyMap<String, RemoteVideoTrack>())
    val remoteVideoTracks = _remoteVideoTracks.asStateFlow()

    private val _remoteVideoStreams = MutableStateFlow<List<RemoteVideoStream>>(emptyList())
    val remoteVideoStreams: StateFlow<List<RemoteVideoStream>> = _remoteVideoStreams.asStateFlow()

    private val _remoteActiveSpeakerName = MutableStateFlow<String?>(null)
    val remoteActiveSpeakerName: StateFlow<String?> = _remoteActiveSpeakerName.asStateFlow()

    @Volatile
    private var useLoudspeakerRoute: Boolean = forceLoudspeaker

    @Volatile
    private var remoteAudioMuted: Boolean = false

    @Volatile
    private var audioPausedForSpeech: Boolean = false

    suspend fun connectToRoom(
        roomName: String,
        participantIdentity: String,
        participantName: String
    ): Result<Unit> = connectMutex.withLock {
        runCatching {
            if (_isConnected.value && room.state == Room.State.CONNECTED) {
                if (forceLoudspeaker) applyCurrentAudioOutputRoute()
                applyRemoteAudioMuteState()
                syncRemoteVideoTracksFromRoom()
                return@runCatching
            }
            val (serverUrl, token) = fetchConnectionDetails(roomName, participantIdentity, participantName)
            startObservingRoomEvents()
            room.connect(serverUrl, token, ConnectOptions(autoSubscribe = true))
            _isConnected.value = true
            applyRemoteAudioMuteState()
            syncRemoteVideoTracksFromRoom()
            if (forceLoudspeaker) {
                applyCurrentAudioOutputRoute()
            }
            // Re-sync shortly after connect so any already-published remote video tracks
            // and WebRTC audio routes are guaranteed to be attached.
            scope.launch {
                delay(400L)
                if (_isConnected.value) {
                    if (forceLoudspeaker) applyCurrentAudioOutputRoute()
                    applyRemoteAudioMuteState()
                    syncRemoteVideoTracksFromRoom()
                }
                delay(1_100L)
                if (_isConnected.value) {
                    syncRemoteVideoTracksFromRoom()
                }
            }
        }
    }

    /**
     * Switches audio output between built-in loudspeaker (true) and regular phone speaker / earpiece (false).
     */
    fun setAudioOutputLoudspeaker(useLoudspeaker: Boolean) {
        useLoudspeakerRoute = useLoudspeaker
        audioHandler.preferredDeviceList = if (useLoudspeaker) {
            listOf(
                AudioDevice.Speakerphone::class.java,
                AudioDevice.WiredHeadset::class.java,
                AudioDevice.BluetoothHeadset::class.java,
                AudioDevice.Earpiece::class.java
            )
        } else {
            listOf(
                AudioDevice.Earpiece::class.java,
                AudioDevice.WiredHeadset::class.java,
                AudioDevice.BluetoothHeadset::class.java,
                AudioDevice.Speakerphone::class.java
            )
        }
        applyCurrentAudioOutputRoute()
    }

    /**
     * Mutes or unmutes incoming remote LiveKit audio tracks (used for Lock-Screen PTT Silent Mode
     * so voice audio stays silent while system alerts and PTT beeps still come through).
     */
    fun setRemoteAudioMuted(muted: Boolean) {
        remoteAudioMuted = muted
        applyRemoteAudioMuteState()
    }

    private fun applyRemoteAudioMuteState() {
        val muted = remoteAudioMuted
        runCatching {
            room.remoteParticipants.values.forEach { participant ->
                participant.audioTrackPublications.forEach { (_, track) ->
                    val remoteAudio = track as? RemoteAudioTrack
                    remoteAudio?.let { audio ->
                        runCatching { audio.rtcTrack.setEnabled(!muted) }
                        runCatching { audio.rtcTrack.setVolume(if (muted) 0.0 else 1.0) }
                    }
                }
            }
        }.onFailure {
            Log.w(TAG, "Failed to update remote audio mute state: ${it.message}")
        }
    }

    private fun applyCurrentAudioOutputRoute() {
        if (audioPausedForSpeech) return
        if (useLoudspeakerRoute) {
            enforceLoudspeakerRoute()
        } else {
            enforceEarpieceRoute()
        }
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

        runCatching {
            val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                ?: return@runCatching
            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val builtinEarpiece = audioManager.availableCommunicationDevices.firstOrNull {
                    it.type == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
                }
                if (builtinEarpiece != null) {
                    audioManager.setCommunicationDevice(builtinEarpiece)
                } else {
                    audioManager.clearCommunicationDevice()
                }
            } else {
                @Suppress("DEPRECATION")
                audioManager.isSpeakerphoneOn = false
            }
        }.onFailure {
            Log.w(TAG, "AudioManager earpiece route failed: ${it.message}")
        }
    }

    /**
     * Routes LiveKit/WebRTC audio output to the phone's built-in loudspeaker instead of the earpiece.
     * Essential for walkie-talkie Push-to-Talk sessions.
     */
    fun enforceLoudspeakerRoute() {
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

        runCatching {
            val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                ?: return@runCatching
            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val builtinSpeaker = audioManager.availableCommunicationDevices.firstOrNull {
                    it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
                }
                if (builtinSpeaker != null) {
                    audioManager.setCommunicationDevice(builtinSpeaker)
                }
            } else {
                @Suppress("DEPRECATION")
                audioManager.isSpeakerphoneOn = true
            }
        }.onFailure {
            Log.w(TAG, "AudioManager loudspeaker route failed: ${it.message}")
        }
    }

    private fun releaseLoudspeakerRoute() {
        runCatching {
            val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                ?: return@runCatching
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                audioManager.clearCommunicationDevice()
            } else {
                @Suppress("DEPRECATION")
                audioManager.isSpeakerphoneOn = false
            }
            audioManager.mode = AudioManager.MODE_NORMAL
        }.onFailure {
            Log.w(TAG, "AudioManager loudspeaker release failed: ${it.message}")
        }
    }

    /**
     * Temporarily releases WebRTC communication audio mode so Android's SpeechRecognizer
     * has clean, uncontested access to the microphone for PTT Voice-to-Text.
     */
    fun pauseAudioForSpeechRecognition() {
        audioPausedForSpeech = true
        scope.launch { runCatching { room.localParticipant.setMicrophoneEnabled(false) } }
        runCatching { audioHandler.stop() }
        releaseLoudspeakerRoute()
    }

    /**
     * Restores LiveKit audio routing after PTT Voice-to-Text finishes when still connected.
     */
    fun resumeAudioAfterSpeechRecognition() {
        audioPausedForSpeech = false
        if (!_isConnected.value) return
        runCatching { audioHandler.start() }
        applyCurrentAudioOutputRoute()
        applyRemoteAudioMuteState()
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

    private fun startObservingRoomEvents() {
        eventJob?.cancel()
        eventJob = scope.launch {
            room.events.collect { event ->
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
                        }
                    }
                    is RoomEvent.TrackUnpublished -> {
                        if (event.participant == room.localParticipant &&
                            event.publication.source == Track.Source.CAMERA
                        ) {
                            _localVideoTrack.value = null
                        } else if (event.participant != room.localParticipant) {
                            syncRemoteVideoTracksFromRoom()
                        }
                    }
                    is RoomEvent.TrackSubscribed -> {
                        if (forceLoudspeaker) {
                            applyCurrentAudioOutputRoute()
                        }
                        if (event.track is RemoteAudioTrack) {
                            val remoteAudio = event.track as RemoteAudioTrack
                            if (remoteAudioMuted) {
                                runCatching { remoteAudio.rtcTrack.setEnabled(false) }
                                runCatching { remoteAudio.rtcTrack.setVolume(0.0) }
                            }
                        }
                        if (event.track is RemoteVideoTrack) {
                            syncRemoteVideoTracksFromRoom()
                        }
                    }
                    is RoomEvent.TrackUnsubscribed -> {
                        if (event.track is RemoteVideoTrack) {
                            syncRemoteVideoTracksFromRoom()
                        }
                    }
                    is RoomEvent.TrackMuted,
                    is RoomEvent.TrackUnmuted -> {
                        syncRemoteVideoTracksFromRoom()
                    }
                    is RoomEvent.ParticipantConnected -> {
                        syncRemoteVideoTracksFromRoom()
                    }
                    is RoomEvent.ParticipantDisconnected -> {
                        syncRemoteVideoTracksFromRoom()
                    }
                    is RoomEvent.Reconnected -> {
                        _isConnected.value = true
                        applyRemoteAudioMuteState()
                        syncRemoteVideoTracksFromRoom()
                    }
                    is RoomEvent.ActiveSpeakersChanged -> {
                        val localId = room.localParticipant.identity?.value
                        val remoteSpeaker = event.speakers.firstOrNull { speaker ->
                            speaker.identity?.value != localId
                        }
                        _remoteActiveSpeakerName.value = remoteSpeaker?.let { sp ->
                            sp.name?.takeIf { it.isNotBlank() } ?: sp.identity?.value ?: "Partner"
                        }
                    }
                    is RoomEvent.Disconnected -> {
                        if (forceLoudspeaker) releaseLoudspeakerRoute()
                        _isConnected.value = false
                        _localVideoTrack.value = null
                        _remoteVideoTracks.value = emptyMap()
                        _remoteVideoStreams.value = emptyList()
                        _remoteActiveSpeakerName.value = null
                    }
                    else -> Unit
                }
            }
        }
    }

    suspend fun setMicEnabled(enabled: Boolean) {
        runCatching {
            room.localParticipant.setMicrophoneEnabled(enabled)
            if (forceLoudspeaker) {
                applyCurrentAudioOutputRoute()
            }
        }.onFailure {
            Log.w(TAG, "Failed to toggle mic: ${it.message}")
        }
    }

    suspend fun setCameraEnabled(enabled: Boolean): Boolean {
        return runCatching {
            if (enabled && room.state != Room.State.CONNECTED) {
                Log.w(TAG, "Cannot enable camera while LiveKit room is not connected (state=${room.state})")
                return@runCatching false
            }
            val result = room.localParticipant.setCameraEnabled(enabled)
            if (!enabled) {
                _localVideoTrack.value = null
                return@runCatching true
            }
            var track = resolveLocalCameraTrack()
            var attempts = 0
            while (track == null && attempts < 10) {
                delay(120L)
                track = resolveLocalCameraTrack()
                attempts++
            }
            if (track != null) {
                runCatching { track.enabled = true }
            }
            _localVideoTrack.value = track
            track != null && result
        }.onFailure {
            Log.w(TAG, "Failed to toggle camera: ${it.message}", it)
            if (!enabled) _localVideoTrack.value = null
        }.getOrDefault(false)
    }

    private fun resolveLocalCameraTrack(): LocalVideoTrack? {
        val fromSource = room.localParticipant.getTrackPublication(Track.Source.CAMERA)?.track as? LocalVideoTrack
        if (fromSource != null) return fromSource
        return room.localParticipant.videoTrackPublications
            .firstOrNull { it.second is LocalVideoTrack }
            ?.second as? LocalVideoTrack
    }

    fun flipCamera(useFront: Boolean) {
        runCatching {
            val videoTrack = resolveLocalCameraTrack() ?: _localVideoTrack.value ?: return
            videoTrack.switchCamera(
                position = if (useFront) io.livekit.android.room.track.CameraPosition.FRONT
                else io.livekit.android.room.track.CameraPosition.BACK
            )
        }.onFailure {
            Log.w(TAG, "Failed to flip camera: ${it.message}")
        }
    }

    fun disconnect() {
        eventJob?.cancel()
        eventJob = null
        runCatching { room.disconnect() }
        if (forceLoudspeaker) releaseLoudspeakerRoute()
        _isConnected.value = false
        _localVideoTrack.value = null
        _remoteVideoTracks.value = emptyMap()
        _remoteVideoStreams.value = emptyList()
        _remoteActiveSpeakerName.value = null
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
    }

    companion object {
        private const val TAG = "LiveKitRoomManager"
        private const val LIVEKIT_URL = "wss://vox-r29t0v8w.livekit.cloud"
        private const val SANDBOX_ID = "vox-2qnude"
        private const val TOKEN_ENDPOINT_URL = "https://cloud-api.livekit.io/api/sandbox/connection-details"
    }
}
