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

data class FloatingCameraEntry(
    val userId: String,
    val displayName: String,
    val avatarColorHex: String = "#0088FF",
    val staffTier: StaffTier = StaffTier.USER,
    val isSelf: Boolean = false,
    val matchedStreamIdentity: String = ""
)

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
    val matchedStreamIdentity: String = "",
    val cameraEntries: List<FloatingCameraEntry> = emptyList()
) {
    fun effectiveEntries(): List<FloatingCameraEntry> {
        if (cameraEntries.isNotEmpty()) return cameraEntries
        if (targetUserId.isBlank()) return emptyList()
        return listOf(
            FloatingCameraEntry(
                userId = targetUserId,
                displayName = displayName,
                avatarColorHex = avatarColorHex,
                staffTier = staffTier,
                isSelf = isSelf,
                matchedStreamIdentity = matchedStreamIdentity
            )
        )
    }

    fun floatingUserIds(): Set<String> = effectiveEntries().mapTo(mutableSetOf()) { it.userId }

    val isMultiCamera: Boolean
        get() = effectiveEntries().size > 1

    val includesSelf: Boolean
        get() = effectiveEntries().any { it.isSelf }
}

/**
 * App-wide controller for floating live video windows (single camera or 2–4 camera block)
 * popped out via double-tap from either a Private/Group DM or a Chat Room Live Stage.
 * Keeps the LiveKit video session alive while the user navigates anywhere in the app until
 * they dock it back or tap Close (X).
 */
object GlobalFloatingVideoManager {
    private const val TAG = "GlobalFloatingVideo"
    private val exceptionHandler = kotlinx.coroutines.CoroutineExceptionHandler { _, throwable ->
        Log.w(TAG, "Suppressed unhandled GlobalFloatingVideoManager coroutine error", throwable)
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)

    private val _activeSession = MutableStateFlow<FloatingVideoSession?>(null)
    val activeSession: StateFlow<FloatingVideoSession?> = _activeSession.asStateFlow()

    /** Emits (sourceId to listOfFloatingUserIds) when the user docks the floating window back to its chat box. */
    private val _pendingDockTarget = MutableStateFlow<Pair<String, List<String>>?>(null)
    val pendingDockTarget: StateFlow<Pair<String, List<String>>?> = _pendingDockTarget.asStateFlow()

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

    private fun normalizeSession(
        session: FloatingVideoSession,
        sourceType: FloatingVideoSourceType
    ): FloatingVideoSession {
        val entries = session.effectiveEntries().distinctBy { it.userId }
        val primary = entries.firstOrNull()
        return if (primary != null) {
            session.copy(
                sourceType = sourceType,
                targetUserId = primary.userId,
                displayName = primary.displayName,
                avatarColorHex = primary.avatarColorHex,
                staffTier = primary.staffTier,
                isSelf = primary.isSelf,
                matchedStreamIdentity = primary.matchedStreamIdentity,
                cameraEntries = entries
            )
        } else {
            session.copy(sourceType = sourceType, cameraEntries = emptyList())
        }
    }

    fun startFloatingFromDm(session: FloatingVideoSession) {
        releaseUnrelatedHeldRoom(exceptRoomId = null)
        _pendingDockTarget.value = null
        val normalized = normalizeSession(session, FloatingVideoSourceType.DM)
        if (normalized.effectiveEntries().isEmpty()) return
        _activeSession.value = normalized
    }

    fun startFloatingFromRoom(
        session: FloatingVideoSession,
        liveKitManager: LiveKitRoomManager
    ) {
        releaseUnrelatedHeldRoom(exceptRoomId = session.sourceId)
        heldRoomId = session.sourceId
        heldRoomManager = liveKitManager
        _pendingDockTarget.value = null
        val normalized = normalizeSession(session, FloatingVideoSourceType.ROOM)
        if (normalized.effectiveEntries().isEmpty()) return
        _activeSession.value = normalized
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

    fun matchRemoteVideoTrackForEntry(
        entry: FloatingCameraEntry,
        viewerUserId: String,
        sourceType: FloatingVideoSourceType,
        remoteTracks: Map<String, RemoteVideoTrack>,
        remoteStreams: List<RemoteVideoStream>,
        allowSingleFallback: Boolean = true
    ): RemoteVideoTrack? {
        val viewerCompanionId = if (viewerUserId.isNotBlank()) "${viewerUserId}_vid" else ""
        val filteredStreams = remoteStreams.filter {
            it.identity != viewerUserId && (viewerCompanionId.isBlank() || it.identity != viewerCompanionId)
        }
        val filteredTracks = remoteTracks.filterKeys {
            it != viewerUserId && (viewerCompanionId.isBlank() || it != viewerCompanionId)
        }

        // 1. Exact stream identity captured from the live stage / chatbox view before floating
        if (entry.matchedStreamIdentity.isNotBlank()) {
            filteredStreams.firstOrNull { it.identity == entry.matchedStreamIdentity }?.track?.let { return it }
            filteredTracks[entry.matchedStreamIdentity]?.let { return it }
        }

        // 2. Exact Firebase UID or companion _vid identity
        filteredTracks[entry.userId]?.let { return it }
        filteredTracks["${entry.userId}_vid"]?.let { return it }
        filteredStreams.firstOrNull {
            it.identity == entry.userId || it.identity.removeSuffix("_vid") == entry.userId
        }?.track?.let { return it }

        // 3. Match by LiveKit participantName / identity matching displayName
        val cleanName = entry.displayName.trim()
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
        // Only apply when a single remote camera is floating so multi-camera blocks never mirror the same feed.
        if (allowSingleFallback) {
            if (filteredStreams.size == 1) {
                return filteredStreams.first().track
            }
            if (filteredTracks.size == 1) {
                return filteredTracks.values.first()
            }
            if (sourceType == FloatingVideoSourceType.DM) {
                filteredStreams.firstOrNull()?.track?.let { return it }
                filteredTracks.values.firstOrNull()?.let { return it }
            }
        }
        return null
    }

    fun matchRemoteVideoTrack(
        session: FloatingVideoSession,
        remoteTracks: Map<String, RemoteVideoTrack>,
        remoteStreams: List<RemoteVideoStream>
    ): RemoteVideoTrack? {
        val primary = session.effectiveEntries().firstOrNull() ?: return null
        return matchRemoteVideoTrackForEntry(
            entry = primary,
            viewerUserId = session.viewerUserId,
            sourceType = session.sourceType,
            remoteTracks = remoteTracks,
            remoteStreams = remoteStreams,
            allowSingleFallback = true
        )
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
        val dockIds = session.effectiveEntries().map { it.userId }.distinct()
        _pendingDockTarget.value = session.sourceId to dockIds
        _activeSession.value = null
        val route = when (session.sourceType) {
            FloatingVideoSourceType.DM -> "dm/${session.sourceId}"
            FloatingVideoSourceType.ROOM -> "room/${session.sourceId}"
        }
        onNavigate(route)
    }

    fun consumePendingDockListFor(sourceId: String): List<String> {
        val pending = _pendingDockTarget.value ?: return emptyList()
        if (pending.first == sourceId) {
            _pendingDockTarget.value = null
            return pending.second
        }
        return emptyList()
    }

    fun consumePendingDockFor(sourceId: String): String? {
        return consumePendingDockListFor(sourceId).firstOrNull()
    }

    /**
     * Removes a single camera from a floating block without closing the remaining floating cameras.
     * If it was the last camera in the block, clears the floating session.
     */
    fun removeCameraFromFloating(sourceId: String, userId: String) {
        val cur = _activeSession.value ?: return
        if (cur.sourceId != sourceId) return
        val remaining = cur.effectiveEntries().filter { it.userId != userId }
        if (remaining.isEmpty()) {
            _activeSession.value = null
        } else if (remaining.size != cur.effectiveEntries().size) {
            _activeSession.value = normalizeSession(
                session = cur.copy(cameraEntries = remaining),
                sourceType = cur.sourceType
            )
        }
    }

    /**
     * Prunes cameras whose broadcasters stopped streaming while keeping the rest of a floating block open.
     */
    fun pruneInactiveCameras(sourceId: String, activeUserIds: Set<String>) {
        val cur = _activeSession.value ?: return
        if (cur.sourceId != sourceId) return
        val currentEntries = cur.effectiveEntries()
        val remaining = currentEntries.filter { it.userId in activeUserIds }
        if (remaining.isEmpty()) {
            _activeSession.value = null
        } else if (remaining.size != currentEntries.size) {
            _activeSession.value = normalizeSession(
                session = cur.copy(cameraEntries = remaining),
                sourceType = cur.sourceType
            )
        }
    }

    /**
     * Removes a single tile from a floating multi-camera block when the user taps that tile's Close (X) button.
     * If it is the last floating camera, ends the floating session via [closeFloatingAndEndFeed].
     * If the removed tile is the user's own camera while other cameras remain floating, stops own camera cleanly.
     */
    fun removeCameraAndCleanupIfNeeded(
        context: Context,
        repository: VoxStageRepository?,
        currentlyVisibleRoute: String?,
        sourceId: String,
        userId: String
    ) {
        val session = _activeSession.value ?: return
        if (session.sourceId != sourceId) return
        val entries = session.effectiveEntries()
        val removed = entries.firstOrNull { it.userId == userId } ?: return
        val remaining = entries.filter { it.userId != userId }
        if (remaining.isEmpty()) {
            closeFloatingAndEndFeed(
                context = context,
                repository = repository,
                currentlyVisibleRoute = currentlyVisibleRoute
            )
            return
        }
        _activeSession.value = normalizeSession(
            session = session.copy(cameraEntries = remaining),
            sourceType = session.sourceType
        )
        if (removed.isSelf) {
            val appContext = context.applicationContext
            when (session.sourceType) {
                FloatingVideoSourceType.DM -> {
                    val threadId = session.sourceId
                    scope.launch {
                        runCatching {
                            PrivateVoiceCallSessionManager.setCameraEnabled(appContext, threadId, false)
                        }
                        if (repository != null) {
                            runCatching {
                                repository.setDirectThreadVideoBroadcasting(threadId, broadcasting = false)
                            }
                        }
                    }
                }
                FloatingVideoSourceType.ROOM -> {
                    val roomId = session.sourceId
                    val mgr = if (heldRoomId == roomId) heldRoomManager else null
                    scope.launch {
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
                }
            }
        }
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
     * - If closing includes own video: turns off camera & clears broadcasting flag.
     * - If closing another user's video(s): stops viewing & cleans up idle DM/Room connections.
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
        val includesSelf = session.includesSelf
        val selfEntry = session.effectiveEntries().firstOrNull { it.isSelf }

        when (session.sourceType) {
            FloatingVideoSourceType.DM -> {
                val threadId = session.sourceId
                scope.launch {
                    if (includesSelf) {
                        runCatching {
                            PrivateVoiceCallSessionManager.setCameraEnabled(appContext, threadId, false)
                        }
                        if (repository != null) {
                            runCatching {
                                repository.setDirectThreadVideoBroadcasting(threadId, broadcasting = false)
                            }
                            val safeStopName = (selfEntry?.displayName ?: session.displayName).trim()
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
                    if (includesSelf) {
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
