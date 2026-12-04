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
import com.example.data.DirectThread
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

/**
 * Play-Policy-compliant background WorkManager worker that periodically checks for unread
 * private messages so notifications still arrive even if Android freezes or restarts
 * the app process while in the background.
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
            val snapshot = db.collection("directThreads")
                .whereArrayContains("participantIds", currentUid)
                .get()
                .await()

            val baselineSeeded = DirectMessageNotificationPrefs.isBaselineSeeded(applicationContext, currentUid)
            for (doc in snapshot.documents) {
                val thread = doc.toObject(DirectThread::class.java) ?: continue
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
            if (!baselineSeeded) {
                DirectMessageNotificationPrefs.markBaselineSeeded(applicationContext, currentUid)
            }

            // Also check pending Room Invites / Support DM Invites while app is backgrounded
            runCatching {
                val transferSnap = db.collection("roomTransfers")
                    .document(currentUid)
                    .get()
                    .await()
                val transfer = transferSnap.toObject(com.example.data.RoomTransfer::class.java)
                if (transfer != null && !transfer.consumed) {
                    val tsKey = transfer.createdAt?.toDate()?.time ?: 0L
                    val note = if (transfer.reason.isNotBlank()) " (${transfer.reason})" else ""
                    val inviterName = transfer.movedByAdminName.ifBlank { "Someone" }
                    if (transfer.isSupportDmTransfer() && transfer.targetThreadId.isNotBlank()) {
                        val supportLabel = transfer.targetSupportName.ifBlank { "Support" }
                        DirectMessageNotificationHelper.notifyInviteIfNew(
                            context = applicationContext,
                            currentUserId = currentUid,
                            event = IncomingInvitePopupEvent(
                                id = "transfer_dm_${transfer.targetThreadId}_$tsKey",
                                isRoomInvite = false,
                                title = supportLabel,
                                subtitle = "DM Invite",
                                body = "$inviterName invited you to chat with $supportLabel$note",
                                targetThreadId = transfer.targetThreadId,
                                inviterName = inviterName,
                                consumesRoomTransfer = true
                            )
                        )
                    } else if (transfer.targetRoomId.isNotBlank()) {
                        val roomTitle = transfer.targetRoomTitle.ifBlank { "Chat Room" }
                        DirectMessageNotificationHelper.notifyInviteIfNew(
                            context = applicationContext,
                            currentUserId = currentUid,
                            event = IncomingInvitePopupEvent(
                                id = "transfer_room_${transfer.targetRoomId}_$tsKey",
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
            Result.success()
        } catch (err: Exception) {
            Log.w(TAG, "Background DM sync failed; will retry", err)
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "DirectMessageSyncWorker"
        private const val UNIQUE_WORK_NAME = "voxstage_dm_background_sync"

        fun schedule(context: Context) {
            try {
                val constraints = Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
                val request = PeriodicWorkRequestBuilder<DirectMessageSyncWorker>(
                    15, TimeUnit.MINUTES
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
