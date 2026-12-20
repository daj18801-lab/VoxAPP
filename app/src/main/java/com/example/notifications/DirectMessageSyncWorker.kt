package com.example.notifications

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.R
import com.example.VoxStageApplication
import com.example.data.DirectThread
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

/**
 * Play-Policy-compliant background WorkManager worker that periodically checks live Firestore
 * (`Source.SERVER`) for unread private/group messages, calls, and urgent alerts so notifications
 * still arrive even if Android restarts or suspends the app process in deep Doze.
 */
class DirectMessageSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val currentUid = try {
            Firebase.auth.currentUser?.uid
        } catch (_: Exception) {
            null
        } ?: return Result.success()

        // Ensure the live in-process listener (and KeepAlive service when permitted) are bound
        // whenever WorkManager wakes the process.
        runCatching {
            VoxStageApplication.ensureNotificationMonitorAlive(applicationContext, forceRebind = false)
            KeepAliveNotificationService.syncWithPrefs(applicationContext)
        }

        if (!DirectMessageNotificationPrefs.isAppClosedByUser(applicationContext)) {
            runCatching {
                PresenceCoordinator.evaluateAndSyncNow(applicationContext, forceWrite = false)
            }
        }

        if (!DirectMessageNotificationHelper.hasNotificationPermission(applicationContext)) {
            return Result.success()
        }
        val dmNotifsEnabled = DirectMessageNotificationPrefs.isDmNotificationsEnabled(applicationContext)

        return try {
            val databaseId = applicationContext.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            runCatching { db.enableNetwork() }
            val snapshot = try {
                db.collection("directThreads")
                    .whereArrayContains("participantIds", currentUid)
                    .get(Source.SERVER)
                    .await()
            } catch (_: Exception) {
                db.collection("directThreads")
                    .whereArrayContains("participantIds", currentUid)
                    .get()
                    .await()
            }

            val nowMs = System.currentTimeMillis()
            // Also check active Live PTT approval invites (`pttInvites`) targeting this user.
            runCatching {
                val inviteSnap = try {
                    db.collection(com.example.data.PttInvite.COLLECTION)
                        .whereArrayContains("targetUserIds", currentUid)
                        .get(Source.SERVER)
                        .await()
                } catch (_: Exception) {
                    db.collection(com.example.data.PttInvite.COLLECTION)
                        .whereArrayContains("targetUserIds", currentUid)
                        .get()
                        .await()
                }
                inviteSnap.documents.forEach { inviteDoc ->
                    val invite = runCatching {
                        inviteDoc.toObject(com.example.data.PttInvite::class.java)?.copy(id = inviteDoc.id)
                    }.getOrNull() ?: return@forEach
                    if (invite.isPendingForRecipient(currentUid, nowMs)) {
                        DirectMessageNotificationHelper.notifyIncomingPttInviteIfNew(
                            context = applicationContext,
                            invite = invite,
                            currentUserId = currentUid
                        )
                    }
                }
            }
            val installBaselineMs = DirectMessageNotificationPrefs.getOrInitInstallBaselineMillis(
                context = applicationContext,
                uid = currentUid,
                nowMs = nowMs
            )
            val baselineSeeded = DirectMessageNotificationPrefs.isBaselineSeeded(applicationContext, currentUid)
            var newestIncomingThread: DirectThread? = null
            var newestIncomingMs = 0L

            for (doc in snapshot.documents) {
                val thread = runCatching { doc.toObject(DirectThread::class.java) }.getOrNull() ?: continue
                if (thread.hasAnyBlock() || thread.isUserKicked(currentUid)) continue

                if (thread.isIncomingVoiceCallRingingFor(currentUid)) {
                    DirectMessageNotificationHelper.notifyIncomingVoiceCallIfNew(
                        context = applicationContext,
                        thread = thread,
                        currentUserId = currentUid
                    )
                }
                if (thread.isIncomingLivePttInviteFor(currentUid)) {
                    DirectMessageNotificationHelper.notifyIncomingLivePttInviteIfNew(
                        context = applicationContext,
                        thread = thread,
                        currentUserId = currentUid
                    )
                }

                if (baselineSeeded) {
                    if (thread.lastAlertAtMillis > 0L &&
                        thread.lastAlertSenderId != currentUid &&
                        (nowMs - thread.lastAlertAtMillis) <= ALERT_FRESH_WINDOW_MS
                    ) {
                        DirectMessageNotificationHelper.notifyFriendAttentionAlertIfNew(
                            context = applicationContext,
                            thread = thread,
                            currentUserId = currentUid
                        )
                    }
                    if (thread.isGroup &&
                        thread.lastGroupAlertAtMillis > 0L &&
                        thread.lastGroupAlertSenderId != currentUid &&
                        (nowMs - thread.lastGroupAlertAtMillis) <= ALERT_FRESH_WINDOW_MS
                    ) {
                        DirectMessageNotificationHelper.notifyGroupUrgentAlertIfNew(
                            context = applicationContext,
                            thread = thread,
                            currentUserId = currentUid
                        )
                    }
                    if (thread.hasActiveBanner() &&
                        thread.bannerAuthorId != currentUid &&
                        (nowMs - thread.bannerEffectiveCreatedAtMillis()) <= ALERT_FRESH_WINDOW_MS
                    ) {
                        DirectMessageNotificationHelper.notifyUrgentBannerBroadcastIfNew(
                            context = applicationContext,
                            thread = thread,
                            currentUserId = currentUid
                        )
                    }
                    if (!thread.isGroup &&
                        thread.hasActivePriorityChirpFor(currentUid) &&
                        (nowMs - thread.lastPriorityChirpAtMillis) <= ALERT_FRESH_WINDOW_MS
                    ) {
                        DirectMessageNotificationHelper.notifyPriorityBreakInChirpIfNew(
                            context = applicationContext,
                            thread = thread,
                            currentUserId = currentUid
                        )
                    }
                } else {
                    if (thread.lastAlertAtMillis > 0L && thread.lastAlertSenderId != currentUid) {
                        DirectMessageNotificationPrefs.setLastFriendAlertMillis(
                            context = applicationContext,
                            uid = currentUid,
                            threadId = thread.id,
                            alertMillis = thread.lastAlertAtMillis
                        )
                    }
                    if (thread.isGroup && thread.lastGroupAlertAtMillis > 0L && thread.lastGroupAlertSenderId != currentUid) {
                        DirectMessageNotificationPrefs.setLastGroupAlertMillis(
                            context = applicationContext,
                            uid = currentUid,
                            threadId = thread.id,
                            alertMillis = thread.lastGroupAlertAtMillis
                        )
                    }
                    if (thread.hasActiveBanner() && thread.bannerAuthorId != currentUid) {
                        val bannerTs = thread.bannerEffectiveCreatedAtMillis()
                        if (bannerTs > 0L) {
                            DirectMessageNotificationPrefs.setLastBannerBroadcastMillis(
                                context = applicationContext,
                                uid = currentUid,
                                threadId = thread.id,
                                broadcastMillis = bannerTs
                            )
                        }
                    }
                    if (!thread.isGroup && thread.lastPriorityChirpAtMillis > 0L) {
                        DirectMessageNotificationPrefs.setLastPriorityChirpMillis(
                            context = applicationContext,
                            uid = currentUid,
                            threadId = thread.id,
                            chirpMillis = thread.lastPriorityChirpAtMillis
                        )
                    }
                    if (thread.lastBeepAtMillis > 0L && thread.lastBeepSenderId != currentUid) {
                        DirectMessageNotificationPrefs.setLastPttBeepMillis(
                            context = applicationContext,
                            uid = currentUid,
                            threadId = thread.id,
                            beepMillis = thread.lastBeepAtMillis
                        )
                    }
                }

                if (thread.lastMessageSenderId.isNotBlank() &&
                    thread.lastMessageSenderId != currentUid &&
                    thread.lastMessageText.isNotBlank()
                ) {
                    val updatedMs = thread.updatedAt?.toDate()?.time ?: 0L
                    if (newestIncomingThread == null || updatedMs >= newestIncomingMs) {
                        newestIncomingThread = thread
                        newestIncomingMs = updatedMs
                    }
                }

                if (!dmNotifsEnabled) continue
                if (!thread.isUnreadFor(currentUid) ||
                    thread.lastMessageSenderId.isBlank() ||
                    thread.lastMessageSenderId == currentUid
                ) {
                    continue
                }
                if (baselineSeeded) {
                    DirectMessageNotificationHelper.notifyPrivateMessageIfNew(
                        context = applicationContext,
                        thread = thread,
                        currentUserId = currentUid
                    )
                } else {
                    DirectMessageNotificationPrefs.setLastNotifiedKey(
                        context = applicationContext,
                        uid = currentUid,
                        threadId = thread.id,
                        key = DirectMessageNotificationPrefs.buildMessageKey(thread)
                    )
                }
            }
            newestIncomingThread?.let { latest ->
                DirectMessageNotificationHelper.updateRecentDmFromThread(
                    context = applicationContext,
                    thread = latest,
                    currentUserId = currentUid
                )
            }
            if (!baselineSeeded) {
                DirectMessageNotificationPrefs.markBaselineSeeded(applicationContext, currentUid)
            }

            // Also check pending Room Invites / Support DM Invites while app is backgrounded
            runCatching {
                val transferSnap = try {
                    db.collection("roomTransfers")
                        .document(currentUid)
                        .get(Source.SERVER)
                        .await()
                } catch (_: Exception) {
                    db.collection("roomTransfers")
                        .document(currentUid)
                        .get()
                        .await()
                }
                val transfer = transferSnap.toObject(com.example.data.RoomTransfer::class.java)
                if (transfer != null && !transfer.consumed) {
                    val tsKey = transfer.createdAt?.toDate()?.time ?: 0L
                    val isPreInstallTransfer = !baselineSeeded ||
                        (tsKey > 0L && tsKey < (installBaselineMs - 60_000L))
                    val note = if (transfer.reason.isNotBlank()) " (${transfer.reason})" else ""
                    val inviterName = transfer.movedByAdminName.ifBlank { "Someone" }
                    if (transfer.isSupportDmTransfer() && transfer.targetThreadId.isNotBlank()) {
                        val inviteId = "transfer_dm_${transfer.targetThreadId}_$tsKey"
                        if (isPreInstallTransfer) {
                            DirectMessageNotificationPrefs.markInviteNotified(applicationContext, currentUid, inviteId)
                        } else {
                            val supportLabel = transfer.targetSupportName.ifBlank { "Support" }
                            DirectMessageNotificationHelper.notifyInviteIfNew(
                                context = applicationContext,
                                currentUserId = currentUid,
                                event = IncomingInvitePopupEvent(
                                    id = inviteId,
                                    isRoomInvite = false,
                                    title = supportLabel,
                                    subtitle = "DM Invite",
                                    body = "$inviterName invited you to chat with $supportLabel$note",
                                    targetThreadId = transfer.targetThreadId,
                                    inviterName = inviterName,
                                    consumesRoomTransfer = true
                                )
                            )
                        }
                    } else if (transfer.targetRoomId.isNotBlank()) {
                        val inviteId = "transfer_room_${transfer.targetRoomId}_$tsKey"
                        if (isPreInstallTransfer) {
                            DirectMessageNotificationPrefs.markInviteNotified(applicationContext, currentUid, inviteId)
                        } else {
                            val roomTitle = transfer.targetRoomTitle.ifBlank { "Chat Room" }
                            DirectMessageNotificationHelper.notifyInviteIfNew(
                                context = applicationContext,
                                currentUserId = currentUid,
                                event = IncomingInvitePopupEvent(
                                    id = inviteId,
                                    isRoomInvite = true,
                                    title = roomTitle,
                                    subtitle = "Room Invite",
                                    body = "$inviterName invited you to join \"$roomTitle\"$note",
                                    targetRoomId = transfer.targetRoomId,
                                    inviterName = inviterName,
                                    consumesRoomTransfer = true
                                )
                            )
                        }
                    }
                }
            }
            Result.success()
        } catch (err: Exception) {
            Log.w(TAG, "Background DM sync failed; will retry", err)
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "DirectMessageSyncWorker"
        private const val UNIQUE_WORK_NAME = "voxstage_dm_background_sync"
        private const val ALERT_FRESH_WINDOW_MS = 20 * 60 * 1000L

        fun schedule(context: Context) {
            try {
                val constraints = Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
                val request = PeriodicWorkRequestBuilder<DirectMessageSyncWorker>(
                    15, TimeUnit.MINUTES,
                    5, TimeUnit.MINUTES
                )
                    .setConstraints(constraints)
                    .build()

                WorkManager.getInstance(context.applicationContext)
                    .enqueueUniquePeriodicWork(
                        UNIQUE_WORK_NAME,
                        ExistingPeriodicWorkPolicy.KEEP,
                        request
                    )
            } catch (err: Exception) {
                Log.w(TAG, "Failed to schedule DirectMessageSyncWorker", err)
            }
        }

        fun cancel(context: Context) {
            try {
                WorkManager.getInstance(context.applicationContext)
                    .cancelUniqueWork(UNIQUE_WORK_NAME)
            } catch (err: Exception) {
                Log.w(TAG, "Failed to cancel DirectMessageSyncWorker", err)
            }
        }
    }
}
