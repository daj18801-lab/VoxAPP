package com.example.media

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.util.Log
import com.example.R
import com.example.data.DirectMessage
import com.example.data.DirectThread
import com.example.data.StaffTier
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicLong

/**
 * Coordinates complete teardown of EVERY active user connection when the user closes the app
 * (swiping the app away from Recents or finishing the main activity):
 *  - Live PTT / Listen-Only / Voice-to-Text sessions (local LiveKit + Firestore thread flags)
 *  - Active or ringing 1-on-1 / Group DM phone voice & video calls (local LiveKit + Firestore hangup)
 *  - Active Chat Room audio/video & participant membership (local LiveKit + Firestore leaveRoom)
 *  - Ringtone, foreground service, floating PTT overlay, wake locks, LockScreenPttActivity, and online presence
 */
object AppConnectionShutdownManager {

    private const val TAG = "AppConnectionShutdown"
    private const val SHUTDOWN_DEDUP_WINDOW_MS = 2_500L
    private const val TASK_REMOVED_CLOUD_TIMEOUT_MS = 1_800L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lastShutdownElapsedMs = AtomicLong(0L)

    data class ActiveRoomHandle(
        val roomId: String,
        val liveKitManager: LiveKitRoomManager,
        val onImmediateLocalDisconnect: () -> Unit,
        val onLeaveRoomFirestore: suspend () -> Unit
    )

    @Volatile
    private var activeRoomHandle: ActiveRoomHandle? = null

    fun registerActiveRoom(handle: ActiveRoomHandle) {
        activeRoomHandle = handle
    }

    fun unregisterActiveRoom(roomId: String) {
        val current = activeRoomHandle
        if (current != null && current.roomId == roomId) {
            activeRoomHandle = null
        }
    }

    /**
     * Called when [com.example.MainActivity] enters the foreground. Resets the shutdown dedup latch
     * and arms [AppTaskRemovalService] so Android delivers [android.app.Service.onTaskRemoved]
     * whenever the user swipes VOX away from Recents (even if no foreground call/PTT service is running).
     */
    fun onAppOpened(context: Context) {
        lastShutdownElapsedMs.set(0L)
        val appContext = context.applicationContext
        runCatching {
            appContext.startService(Intent(appContext, AppTaskRemovalService::class.java))
        }.onFailure { err ->
            Log.w(TAG, "Unable to arm AppTaskRemovalService", err)
        }
    }

    /**
     * Disconnects every active media, room, call, PTT, overlay, and presence connection owned
     * by the current user.
     *
     * @param waitForCloudCleanup When true (e.g., inside `Service.onTaskRemoved`), waits briefly
     *   up to [TASK_REMOVED_CLOUD_TIMEOUT_MS] so Firestore receives all disconnect/hangup/leave
     *   updates before Android terminates the app process.
     */
    fun disconnectAllOnAppClose(
        context: Context,
        reason: String,
        waitForCloudCleanup: Boolean
    ) {
        val now = SystemClock.elapsedRealtime()
        val prev = lastShutdownElapsedMs.get()
        if (prev > 0L && now - prev < SHUTDOWN_DEDUP_WINDOW_MS) {
            return
        }
        if (!lastShutdownElapsedMs.compareAndSet(prev, now)) {
            return
        }

        val appContext = context.applicationContext
        Log.i(TAG, "Disconnecting all user connections on app close (reason=$reason)")

        // 1. Capture active room handle before tearing down local state
        val roomHandle = activeRoomHandle
        activeRoomHandle = null

        // 2. Synchronous immediate local disconnects (<20ms): stops all audio, mic, camera, ringtone, services
        runCatching { CallRingtoneEngine.stopAll() }
        runCatching { PrivateVoiceCallSessionManager.endAnyActiveCallForAppClose(appContext) }
        runCatching { LivePttSessionManager.disconnectAllForAppClose(appContext) }
        if (roomHandle != null) {
            runCatching { roomHandle.onImmediateLocalDisconnect() }
            runCatching { roomHandle.liveKitManager.disconnect() }
        }
        runCatching { PrivateCallForegroundService.stop(appContext) }
        runCatching { com.example.notifications.KeepAliveNotificationService.stop(appContext) }
        runCatching { LockScreenPttActivity.finishIfRunning() }
        runCatching { UsageQuotaManager.flushNow() }

        // 3. Cloud Firestore cleanup (PTT flags, active/ringing voice calls, video broadcasters, room leave, offline presence)
        if (waitForCloudCleanup) {
            runCatching {
                runBlocking(Dispatchers.IO) {
                    withTimeoutOrNull(TASK_REMOVED_CLOUD_TIMEOUT_MS) {
                        performCloudDisconnectAll(appContext, roomHandle)
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "Bounded cloud cleanup failed on task removal", err)
            }
        } else {
            scope.launch {
                runCatching {
                    performCloudDisconnectAll(appContext, roomHandle)
                }.onFailure { err ->
                    Log.w(TAG, "Async cloud cleanup failed on app close", err)
                }
            }
        }
    }

    private suspend fun performCloudDisconnectAll(
        appContext: Context,
        roomHandle: ActiveRoomHandle?
    ) = coroutineScope {
        val uid = Firebase.auth.currentUser?.uid
        val databaseId = runCatching { appContext.getString(R.string.firestore_database_id) }.getOrNull()
        val db = if (!databaseId.isNullOrBlank()) {
            runCatching { FirebaseFirestore.getInstance(databaseId) }.getOrNull()
        } else {
            null
        }

        // A. Leave active chat room in Firestore (removes participant doc & decrements count)
        if (roomHandle != null) {
            launch {
                runCatching { roomHandle.onLeaveRoomFirestore() }
                    .onFailure { err -> Log.w(TAG, "Failed leaving active room ${roomHandle.roomId}", err) }
            }
        }

        if (uid.isNullOrBlank() || db == null) return@coroutineScope

        // B. Mark user offline in userDirectory
        launch {
            runCatching {
                val dirRef = db.collection("userDirectory").document(uid)
                val snap = dirRef.get().await()
                if (snap.exists()) {
                    dirRef.update(
                        mapOf(
                            "online" to false,
                            "lastActiveAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }.onFailure { err ->
                Log.w(TAG, "Failed setting offline presence on app close", err)
            }
        }

        // C. Disconnect all DM thread connections (PTT Live, Listen-Only, Video Broadcast, Group Admin Mic, Voice Calls)
        launch {
            runCatching {
                val threadsSnap = db.collection("directThreads")
                    .whereArrayContains("participantIds", uid)
                    .get()
                    .await()
                threadsSnap.documents.forEach { doc ->
                    val thread = runCatching { doc.toObject(DirectThread::class.java) }.getOrNull()
                        ?: return@forEach
                    if (thread.id.isBlank() || thread.hasAnyBlock() || thread.isUserKicked(uid)) {
                        return@forEach
                    }
                    val threadRef = db.collection("directThreads").document(thread.id)

                    // 1. Disable PTT Live (separate per-field update per Firestore security rules)
                    if (thread.pttEnabledUserIds.contains(uid)) {
                        launch {
                            runCatching {
                                threadRef.update(
                                    mapOf(
                                        "pttEnabledUserIds" to thread.pttEnabledUserIds.filter { it != uid },
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                ).await()
                            }.onFailure { err ->
                                Log.w(TAG, "Failed clearing pttEnabledUserIds for ${thread.id}", err)
                            }
                        }
                    }

                    // 2. Disable PTT Listen-Only
                    if (thread.pttListenOnlyUserIds.contains(uid)) {
                        launch {
                            runCatching {
                                threadRef.update(
                                    mapOf(
                                        "pttListenOnlyUserIds" to thread.pttListenOnlyUserIds.filter { it != uid },
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                ).await()
                            }.onFailure { err ->
                                Log.w(TAG, "Failed clearing pttListenOnlyUserIds for ${thread.id}", err)
                            }
                        }
                    }

                    // 3. Stop DM Video Broadcast flag
                    if (thread.videoBroadcasterIds.contains(uid)) {
                        launch {
                            runCatching {
                                threadRef.update(
                                    mapOf(
                                        "videoBroadcasterIds" to thread.videoBroadcasterIds.filter { it != uid },
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                ).await()
                            }.onFailure { err ->
                                Log.w(TAG, "Failed clearing videoBroadcasterIds for ${thread.id}", err)
                            }
                        }
                    }

                    // 4. Release Group Admin priority talking flag if held by this user
                    if (thread.isGroup && thread.groupAdminTalking && thread.isGroupAdmin(uid)) {
                        launch {
                            runCatching {
                                threadRef.update(
                                    mapOf(
                                        "groupAdminTalking" to false,
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                ).await()
                            }.onFailure { err ->
                                Log.w(TAG, "Failed clearing groupAdminTalking for ${thread.id}", err)
                            }
                        }
                    }

                    // 5. End any active or outgoing-ringing DM voice call so the other user hangs up cleanly
                    val isRingingByMe = thread.voiceCallState == DirectThread.VOICE_CALL_RINGING &&
                        thread.voiceCallCallerId == uid
                    val isInActiveCall = thread.voiceCallState == DirectThread.VOICE_CALL_ACTIVE &&
                        thread.voiceCallAcceptedByIds.contains(uid)
                    if (!thread.voxOfficial && (isRingingByMe || isInActiveCall)) {
                        launch {
                            runCatching {
                                val remainingAccepted = thread.voiceCallAcceptedByIds.filter { it != uid }
                                val shouldEndWholeCall = !thread.isGroup || isRingingByMe || remainingAccepted.size <= 1
                                val updates = mutableMapOf<String, Any>(
                                    "voiceCallAcceptedByIds" to if (shouldEndWholeCall) emptyList<String>() else remainingAccepted,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                                if (shouldEndWholeCall) {
                                    updates["voiceCallState"] = DirectThread.VOICE_CALL_ENDED
                                }
                                threadRef.update(updates).await()

                                // Post call-ended notice for active 1-on-1 voice calls (deterministic ID avoids duplicates)
                                if (!thread.isGroup && isInActiveCall) {
                                    val callToken = thread.voiceCallId
                                        .ifBlank { "${uid}_${System.currentTimeMillis()}" }
                                        .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                                        .take(90)
                                    val msgId = "call_ended_$callToken".take(120)
                                    val safeSenderName = when (uid) {
                                        thread.userAId -> thread.userAName
                                        thread.userBId -> thread.userBName
                                        else -> thread.participantNamesById[uid].orEmpty()
                                    }.ifBlank { "Member" }.take(40)
                                    val callEndedText = "📞 Voice call ended"
                                    val msgPayload = mutableMapOf<String, Any>(
                                        "threadId" to thread.id,
                                        "participantIds" to thread.participantIds,
                                        "senderId" to uid,
                                        "senderName" to safeSenderName,
                                        "senderTier" to StaffTier.USER.name,
                                        "text" to callEndedText,
                                        "messageType" to DirectMessage.TYPE_TEXT,
                                        "createdAt" to FieldValue.serverTimestamp()
                                    )
                                    if (thread.companyOwnerId.isNotBlank()) {
                                        msgPayload["companyOwnerId"] = thread.companyOwnerId
                                    }
                                    val unreadRecipients = thread.participantIds.filter { it != uid }
                                    val msgRef = threadRef.collection("messages").document(msgId)
                                    val batch = db.batch()
                                    batch.set(msgRef, msgPayload)
                                    batch.update(
                                        threadRef,
                                        mapOf(
                                            "lastMessageText" to callEndedText,
                                            "lastMessageSenderId" to uid,
                                            "unreadByUserIds" to unreadRecipients,
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        )
                                    )
                                    batch.commit().await()
                                }
                            }.onFailure { err ->
                                Log.w(TAG, "Failed ending DM voice call for ${thread.id}", err)
                            }
                        }
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "Failed querying directThreads during app-close disconnect", err)
            }
        }
    }
}
