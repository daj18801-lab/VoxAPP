package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import com.example.R
import com.example.data.DirectThread
import com.example.data.StaffTier
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Handles inline Quick Reply actions submitted directly from a background Private Message
 * pop-up notification without needing to open the app.
 */
class DirectMessageQuickReplyReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val threadId = intent.getStringExtra(DirectMessageNotificationHelper.EXTRA_QUICK_REPLY_THREAD_ID).orEmpty()
        if (threadId.isBlank()) return

        if (intent.action == DirectMessageNotificationHelper.ACTION_DISMISS_DM) {
            handleDismissAndMarkRead(context, threadId)
            return
        }

        val remoteInput = RemoteInput.getResultsFromIntent(intent) ?: return
        val replyText = remoteInput.getCharSequence(DirectMessageNotificationHelper.KEY_QUICK_REPLY_TEXT)
            ?.toString()
            ?.trim()
            ?.take(500)
            .orEmpty()
        val peerName = intent.getStringExtra(DirectMessageNotificationHelper.EXTRA_QUICK_REPLY_SENDER_NAME)
            .orEmpty()
            .ifBlank { "Private Chat" }

        if (replyText.isBlank()) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val uid = Firebase.auth.currentUser?.uid
                if (uid.isNullOrBlank()) {
                    pendingResult.finish()
                    return@launch
                }
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val threadRef = db.collection("directThreads").document(threadId)
                val threadSnap = threadRef.get().await()
                val thread = threadSnap.toObject(DirectThread::class.java)
                if (thread == null || thread.voxOfficial || !thread.participantIds.contains(uid) || thread.isUserKicked(uid) || thread.hasAnyBlock()) {
                    DirectMessageNotificationHelper.cancelThreadNotification(appContext, threadId)
                    pendingResult.finish()
                    return@launch
                }

                val msgKey = DirectMessageNotificationPrefs.buildMessageKey(thread)
                DirectMessageNotificationPrefs.markPopupMessageDismissed(appContext, uid, threadId, msgKey)
                if (DirectMessageNotificationHelper.recentDmForLockScreen.value?.threadId == threadId) {
                    DirectMessageNotificationHelper.clearRecentDm(appContext)
                }

                val profileSnap = runCatching { db.collection("users").document(uid).get().await() }.getOrNull()
                val staffSnap = runCatching { db.collection("staffRoles").document(uid).get().await() }.getOrNull()
                val senderName = profileSnap?.getString("customDisplayName")?.trim()?.ifBlank { null }
                    ?: profileSnap?.getString("displayName")?.trim()?.ifBlank { null }
                    ?: Firebase.auth.currentUser?.displayName?.trim()?.ifBlank { null }
                    ?: "Member"
                val realTier = StaffTier.fromRaw(staffSnap?.getString("staffTier"))
                val senderTier = when (profileSnap?.getString("customMembershipTier")?.trim()?.uppercase()) {
                    "ADMIN" -> StaffTier.ADMIN
                    "SUPPORT" -> StaffTier.SUPPORT
                    "FREE", "PRO", "VIP_PRO", "BUSINESS" -> StaffTier.USER
                    else -> realTier
                }

                val boundedReplyText = replyText.take(if (realTier.isStaff()) 500 else 300)
                val msgRef = threadRef.collection("messages").document()
                val msgPayload = mapOf(
                    "threadId" to threadId,
                    "participantIds" to thread.participantIds,
                    "senderId" to uid,
                    "senderName" to senderName.take(40),
                    "senderTier" to senderTier.name,
                    "text" to boundedReplyText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                val unreadRecipients = thread.participantIds.filter { it != uid }
                val threadUpdatedMs = thread.updatedAt?.toDate()?.time ?: 0L
                val allowReceipt = DirectMessageNotificationPrefs.isReadReceiptsEnabled(appContext) &&
                    thread.isReadReceiptsEnabledFor(uid) &&
                    !thread.hasAnyBlock()
                val threadUpdates = mutableMapOf<String, Any>(
                    "lastMessageText" to boundedReplyText.take(300),
                    "lastMessageSenderId" to uid,
                    "unreadByUserIds" to unreadRecipients,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (allowReceipt) {
                    val updatedReadMap = thread.readTimestampsByUserId.toMutableMap()
                    updatedReadMap[uid] = maxOf(System.currentTimeMillis(), threadUpdatedMs + 1L)
                    threadUpdates["readTimestampsByUserId"] = updatedReadMap
                }
                if (thread.hasActivePriorityChirpFor(uid)) {
                    threadUpdates["lastPriorityChirpAcknowledgedBy"] =
                        (thread.lastPriorityChirpAcknowledgedBy + uid).distinct().take(20)
                }

                val batch = db.batch()
                batch.set(msgRef, msgPayload)
                batch.update(threadRef, threadUpdates)
                batch.commit().await()

                // Clear the top-bar notification cleanly once the reply is sent and message is marked read
                DirectMessageNotificationHelper.cancelThreadNotification(appContext, threadId)
            } catch (err: Exception) {
                Log.w(TAG, "Failed to send inline quick reply for thread $threadId", err)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun handleDismissAndMarkRead(context: Context, threadId: String) {
        val appContext = context.applicationContext
        DirectMessageNotificationHelper.cancelThreadNotification(appContext, threadId)
        if (DirectMessageNotificationHelper.recentDmForLockScreen.value?.threadId == threadId) {
            DirectMessageNotificationHelper.clearRecentDm(appContext)
        }
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val uid = Firebase.auth.currentUser?.uid
                if (uid.isNullOrBlank()) return@launch
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val threadRef = db.collection("directThreads").document(threadId)
                val thread = threadRef.get().await().toObject(DirectThread::class.java) ?: return@launch
                val msgKey = DirectMessageNotificationPrefs.buildMessageKey(thread)
                DirectMessageNotificationPrefs.markPopupMessageDismissed(appContext, uid, threadId, msgKey)

                if (!thread.participantIds.contains(uid)) return@launch
                val needsClearUnread = thread.unreadByUserIds.contains(uid)
                val allowReceipt = DirectMessageNotificationPrefs.isReadReceiptsEnabled(appContext) &&
                    thread.isReadReceiptsEnabledFor(uid)
                val threadUpdatedMs = thread.updatedAt?.toDate()?.time ?: 0L
                val myLastReadMs = thread.lastReadMillisFor(uid)
                val needsReceiptBump = allowReceipt &&
                    thread.lastMessageSenderId.isNotBlank() &&
                    thread.lastMessageSenderId != uid &&
                    (needsClearUnread || myLastReadMs < threadUpdatedMs)
                val needsAckChirp = thread.hasActivePriorityChirpFor(uid)
                if (!needsClearUnread && !needsReceiptBump && !needsAckChirp) return@launch

                val updates = mutableMapOf<String, Any>(
                    "unreadByUserIds" to thread.unreadByUserIds.filter { it != uid },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (allowReceipt && !thread.hasAnyBlock()) {
                    val updatedMap = thread.readTimestampsByUserId.toMutableMap()
                    updatedMap[uid] = maxOf(System.currentTimeMillis(), threadUpdatedMs + 1L)
                    updates["readTimestampsByUserId"] = updatedMap
                }
                if (needsAckChirp) {
                    updates["lastPriorityChirpAcknowledgedBy"] =
                        (thread.lastPriorityChirpAcknowledgedBy + uid).distinct().take(20)
                }
                threadRef.update(updates).await()
            } catch (err: Exception) {
                Log.w(TAG, "Failed to dismiss & mark read for thread $threadId", err)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        const val TAG = "DMQuickReplyReceiver"
    }
}
