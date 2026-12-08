package com.example.media

import android.content.Context
import android.util.Log
import com.example.data.DirectMessage
import com.example.data.StaffTier
import com.example.data.VoxStageRepository
import io.livekit.android.room.Room
import io.livekit.android.room.track.LocalVideoTrack
import io.livekit.android.room.track.RemoteVideoTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class FloatingVideoSourceType {
    DM,
    ROOM
}

data class FloatingVideoSession(
    val sourceType: FloatingVideoSourceType,
    val sourceId: String,
    val sourceTitle: String,
    val targetUserId: String,
    val displayName: String,
    val avatarColorHex: String = "#0088FF",
    val staffTier: StaffTier = StaffTier.USER,
    val isSelf: Boolean = false,
    val viewerUserId: String = "",
    val viewerDisplayName: String = "Member",
    val viewerStaffTier: StaffTier = StaffTier.USER,
    val viewerDisplayedTier: StaffTier = StaffTier.USER,
    val roomWasInvisible: Boolean = false,
    val roomParticipantCount: Long = 0L,
    val useFrontCamera: Boolean = true,
    val matchedStreamIdentity: String = ""
)

/**
 * App-wide controller for floating live video windows popped out via double-tap from either
 * a Private/Group DM or a Chat Room Live Stage. Keeps the LiveKit video session alive while
 * the user navigates anywhere in the app until they dock it back or tap Close (X).
 */
object GlobalFloatingVideoManager {
    private const val TAG = "GlobalFloatingVideo"
    private val exceptionHandler = kotlinx.coroutines.CoroutineExceptionHandler { _, throwable ->
        Log.w(TAG, "Suppressed unhandled GlobalFloatingVideoManager coroutine error", throwable)
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)

    private val _activeSession = MutableStateFlow<FloatingVideoSession?>(null)
    val activeSession: StateFlow<FloatingVideoSession?> = _activeSession.asStateFlow()

    /** Emits (sourceId to targetUserId) when the user docks the floating window back to its chat box. */
    private val _pendingDockTarget = MutableStateFlow<Pair<String, String>?>(null)
    val pendingDockTarget: StateFlow<Pair<String, String>?> = _pendingDockTarget.asStateFlow()

    @Volatile
    private var heldRoomId: String? = null

    @Volatile
    private var heldRoomManager: LiveKitRoomManager? = null

    fun isFloatingForDm(threadId: String): Boolean {
        val s = _activeSession.value ?: return false
        return s.sourceType == FloatingVideoSourceType.DM && s.sourceId == threadId
    }

    fun isFloatingForRoom(roomId: String): Boolean {
        val s = _activeSession.value ?: return false
        return s.sourceType == FloatingVideoSourceType.ROOM && s.sourceId == roomId
    }

    fun isHoldingRoomManager(roomId: String): Boolean {
        return heldRoomId == roomId && heldRoomManager != null && isFloatingForRoom(roomId)
    }

    fun currentRoomManagerFor(roomId: String): LiveKitRoomManager? {
        return if (heldRoomId == roomId) heldRoomManager else null
    }

    /**
     * Reuses the already-connected LiveKitRoomManager if the user is returning to a room whose
     * floating video was kept alive while navigating around the app.
     */
    fun takeOrCreateRoomManager(roomId: String, context: Context): LiveKitRoomManager {
        val existing = if (heldRoomId == roomId) heldRoomManager else null
        return existing ?: LiveKitRoomManager(context.applicationContext)
    }

    fun startFloatingFromDm(session: FloatingVideoSession) {
        releaseUnrelatedHeldRoom(exceptRoomId = null)
        _pendingDockTarget.value = null
        _activeSession.value = session.copy(sourceType = FloatingVideoSourceType.DM)
    }

    fun startFloatingFromRoom(
        session: FloatingVideoSession,
        liveKitManager: LiveKitRoomManager
    ) {
        releaseUnrelatedHeldRoom(exceptRoomId = session.sourceId)
        heldRoomId = session.sourceId
        heldRoomManager = liveKitManager
        _pendingDockTarget.value = null
        _activeSession.value = session.copy(sourceType = FloatingVideoSourceType.ROOM)
    }

    fun updateFrontCamera(useFront: Boolean) {
        val cur = _activeSession.value ?: return
        _activeSession.value = cur.copy(useFrontCamera = useFront)
    }

    fun flipCamera(context: Context) {
        val cur = _activeSession.value ?: return
        val nextFront = !cur.useFrontCamera
        _activeSession.value = cur.copy(useFrontCamera = nextFront)
        when (cur.sourceType) {
            FloatingVideoSourceType.DM -> PrivateVoiceCallSessionManager.flipCamera(context, nextFront)
            FloatingVideoSourceType.ROOM -> heldRoomManager?.flipCamera(nextFront)
        }
    }

    fun resolveLiveKitRoom(context: Context, session: FloatingVideoSession): Room? {
        return when (session.sourceType) {
            FloatingVideoSourceType.DM -> PrivateVoiceCallSessionManager.getRoom(context)
            FloatingVideoSourceType.ROOM -> if (heldRoomId == session.sourceId) heldRoomManager?.room else null
        }
    }

    fun resolveLocalVideoTrack(session: FloatingVideoSession): LocalVideoTrack? {
        return when (session.sourceType) {
            FloatingVideoSourceType.DM -> PrivateVoiceCallSessionManager.localVideoTrack.value
            FloatingVideoSourceType.ROOM -> if (heldRoomId == session.sourceId) heldRoomManager?.localVideoTrack?.value else null
        }
    }

    fun matchRemoteVideoTrack(
        session: FloatingVideoSession,
        remoteTracks: Map<String, RemoteVideoTrack>,
        remoteStreams: List<RemoteVideoStream>
    ): RemoteVideoTrack? {
        val viewerId = session.viewerUserId
        val viewerCompanionId = if (viewerId.isNotBlank()) "${viewerId}_vid" else ""
        val filteredStreams = remoteStreams.filter {
            it.identity != viewerId && (viewerCompanionId.isBlank() || it.identity != viewerCompanionId)
        }
        val filteredTracks = remoteTracks.filterKeys {
            it != viewerId && (viewerCompanionId.isBlank() || it != viewerCompanionId)
        }

        // 1. Exact stream identity captured from the live stage / chatbox view before floating
        if (session.matchedStreamIdentity.isNotBlank()) {
            filteredStreams.firstOrNull { it.identity == session.matchedStreamIdentity }?.track?.let { return it }
            filteredTracks[session.matchedStreamIdentity]?.let { return it }
        }

        // 2. Exact Firebase UID or companion _vid identity
        filteredTracks[session.targetUserId]?.let { return it }
        filteredTracks["${session.targetUserId}_vid"]?.let { return it }
        filteredStreams.firstOrNull {
            it.identity == session.targetUserId || it.identity.removeSuffix("_vid") == session.targetUserId
        }?.track?.let { return it }

        // 3. Match by LiveKit participantName / identity matching displayName
        val cleanName = session.displayName.trim()
        if (cleanName.isNotEmpty() &&
            !cleanName.equals("Member", ignoreCase = true) &&
            !cleanName.equals("Speaker", ignoreCase = true)
        ) {
            filteredStreams.firstOrNull {
                it.participantName.equals(cleanName, ignoreCase = true) ||
                    it.identity.equals(cleanName, ignoreCase = true)
            }?.track?.let { return it }
        }

        // 4. Fallback for LiveKit sandbox random participant identities:
        // If there is only 1 remote broadcaster streaming (or in a DM), bind directly to it.
        if (filteredStreams.size == 1) {
            return filteredStreams.first().track
        }
        if (filteredTracks.size == 1) {
            return filteredTracks.values.first()
        }
        if (session.sourceType == FloatingVideoSourceType.DM) {
            filteredStreams.firstOrNull()?.track?.let { return it }
            filteredTracks.values.firstOrNull()?.let { return it }
        }
        return null
    }

    fun resolveRemoteVideoTrack(session: FloatingVideoSession): RemoteVideoTrack? {
        return when (session.sourceType) {
            FloatingVideoSourceType.DM -> {
                matchRemoteVideoTrack(
                    session = session,
                    remoteTracks = PrivateVoiceCallSessionManager.remoteVideoTracks.value,
                    remoteStreams = PrivateVoiceCallSessionManager.remoteVideoStreams.value
                )
            }
            FloatingVideoSourceType.ROOM -> {
                val mgr = if (heldRoomId == session.sourceId) heldRoomManager else null
                if (mgr != null) {
                    matchRemoteVideoTrack(
                        session = session,
                        remoteTracks = mgr.remoteVideoTracks.value,
                        remoteStreams = mgr.remoteVideoStreams.value
                    )
                } else null
            }
        }
    }

    fun dockBackToChat(
        onNavigate: (route: String) -> Unit
    ) {
        val session = _activeSession.value ?: return
        _pendingDockTarget.value = session.sourceId to session.targetUserId
        _activeSession.value = null
        val route = when (session.sourceType) {
            FloatingVideoSourceType.DM -> "dm/${session.sourceId}"
            FloatingVideoSourceType.ROOM -> "room/${session.sourceId}"
        }
        onNavigate(route)
    }

    fun consumePendingDockFor(sourceId: String): String? {
        val pending = _pendingDockTarget.value ?: return null
        if (pending.first == sourceId) {
            _pendingDockTarget.value = null
            return pending.second
        }
        return null
    }

    /**
     * Dismisses the floating window cleanly without tearing down the chat if the user re-toggled
     * the same video back inside the screen.
     */
    fun clearFloatingStateOnly(sourceId: String? = null) {
        val cur = _activeSession.value ?: return
        if (sourceId == null || cur.sourceId == sourceId) {
            _activeSession.value = null
        }
    }

    /**
     * Called when the user taps Close (X) on the floating window:
     * - If closing own video: turns off camera & clears broadcasting flag.
     * - If closing another user's video: stops viewing & notifies peer in DM.
     */
    fun closeFloatingAndEndFeed(
        context: Context,
        repository: VoxStageRepository?,
        currentlyVisibleRoute: String?
    ) {
        val session = _activeSession.value ?: return
        _activeSession.value = null
        _pendingDockTarget.value = null
        val appContext = context.applicationContext

        when (session.sourceType) {
            FloatingVideoSourceType.DM -> {
                val threadId = session.sourceId
                scope.launch {
                    if (session.isSelf) {
                        runCatching {
                            PrivateVoiceCallSessionManager.setCameraEnabled(appContext, threadId, false)
                        }
                        if (repository != null) {
                            runCatching {
                                repository.setDirectThreadVideoBroadcasting(threadId, broadcasting = false)
                            }
                            val safeStopName = session.displayName.trim()
                                .ifBlank { session.viewerDisplayName.trim() }
                                .ifBlank { "Member" }
                            runCatching {
                                val thread = repository.fetchDirectThreadOnce(threadId)
                                if (thread != null && !thread.voxOfficial) {
                                    repository.sendDirectMessage(
                                        thread = thread,
                                        senderName = safeStopName,
                                        senderTier = session.viewerStaffTier,
                                        text = "📹 $safeStopName stopped live video.",
                                        messageType = DirectMessage.TYPE_SUPPORT_HANDOFF,
                                        displayedSenderTier = session.viewerDisplayedTier
                                    )
                                }
                            }
                        }
                        PrivateVoiceCallSessionManager.disconnectIfIdle(
                            context = appContext,
                            threadId = threadId,
                            isWatchingVideo = false
                        )
                    } else {
                        PrivateVoiceCallSessionManager.disconnectIfIdle(
                            context = appContext,
                            threadId = threadId,
                            isWatchingVideo = false
                        )
                    }
                }
            }

            FloatingVideoSourceType.ROOM -> {
                val roomId = session.sourceId
                val mgr = if (heldRoomId == roomId) heldRoomManager else null
                val stillInsideRoom = currentlyVisibleRoute?.startsWith("room/$roomId") == true
                scope.launch {
                    if (session.isSelf) {
                        runCatching { mgr?.setCameraEnabled(false) }
                        if (repository != null) {
                            runCatching {
                                repository.updateSelfMediaState(
                                    roomId = roomId,
                                    micActive = false,
                                    camActive = false,
                                    handRaised = false,
                                    speakingLevel = 0.0
                                )
                            }
                        }
                    }
                    if (!stillInsideRoom) {
                        if (heldRoomId == roomId) {
                            heldRoomId = null
                            heldRoomManager = null
                        }
                        runCatching { mgr?.disconnect() }
                        if (repository != null) {
                            runCatching {
                                repository.leaveRoom(
                                    roomId = roomId,
                                    currentParticipantCount = session.roomParticipantCount,
                                    wasInvisible = session.roomWasInvisible
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * Immediate synchronous teardown used on fresh login, logout, or app close.
     */
    fun clearAllForShutdown() {
        _activeSession.value = null
        _pendingDockTarget.value = null
        val mgr = heldRoomManager
        heldRoomId = null
        heldRoomManager = null
        if (mgr != null) {
            runCatching { mgr.disconnect() }
        }
    }

    private fun releaseUnrelatedHeldRoom(exceptRoomId: String?) {
        val oldId = heldRoomId
        val oldMgr = heldRoomManager
        if (oldId != null && oldId != exceptRoomId && oldMgr != null) {
            heldRoomId = null
            heldRoomManager = null
            Log.d(TAG, "Releasing previous floating room manager for $oldId")
            runCatching { oldMgr.disconnect() }
        }
    }
}
