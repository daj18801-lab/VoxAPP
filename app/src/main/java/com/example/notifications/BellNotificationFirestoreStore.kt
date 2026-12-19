package com.example.notifications

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.OperationType
import com.example.data.handleFirestoreError
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.util.Date

const val BELL_FIRESTORE_PAGE_SIZE = 10

/**
 * Represents a single Notification Bell entry paired with its persisted Firestore [seen] state.
 */
data class BellNotificationFeedItem(
    val event: PostActivityNotificationEvent,
    val seen: Boolean
)

/**
 * Result of a 10-item cursor-paginated query against `users/{uid}/notifications`.
 */
data class BellNotificationPageResult(
    val items: List<BellNotificationFeedItem>,
    val lastVisibleDoc: DocumentSnapshot?,
    val hasMore: Boolean
)

/**
 * Sanitizes any notification ID into a valid Firestore document ID (<= 128 chars, no `/`).
 */
fun normalizeBellNotificationDocId(rawId: String): String {
    val trimmed = rawId.trim()
    if (trimmed.isEmpty()) return ""
    val safe = buildString(trimmed.length) {
        for (ch in trimmed) {
            when {
                ch == '/' || ch == '\\' || ch.isWhitespace() || ch.code < 32 -> append('_')
                else -> append(ch)
            }
        }
    }.trim('_')
    if (safe.isEmpty()) return ""
    if (safe.length <= 128) return safe
    val digest = MessageDigest.getInstance("SHA-256")
        .digest(trimmed.toByteArray(Charsets.UTF_8))
        .take(12)
        .joinToString("") { b -> "%02x".format(b.toInt() and 0xFF) }
    return safe.take(100) + "_" + digest
}

/**
 * Appends a newly fetched Firestore page onto existing loaded bell items while deduplicating
 * by document ID and keeping reverse chronological order.
 */
fun mergePaginatedBellFeedItems(
    existing: List<BellNotificationFeedItem>,
    incoming: List<BellNotificationFeedItem>
): List<BellNotificationFeedItem> {
    if (existing.isEmpty() && incoming.isEmpty()) return emptyList()
    val byId = LinkedHashMap<String, BellNotificationFeedItem>()
    existing.forEach { item ->
        val id = item.event.id.trim()
        if (id.isNotBlank()) byId[id] = item
    }
    incoming.forEach { item ->
        val id = item.event.id.trim()
        if (id.isBlank()) return@forEach
        val prev = byId[id]
        if (prev == null) {
            byId[id] = item
        } else {
            // Preserve seen = true if either record already marked it seen
            byId[id] = item.copy(seen = prev.seen || item.seen)
        }
    }
    return byId.values.sortedWith(
        compareByDescending<BellNotificationFeedItem> { it.event.timestampMillis }
            .thenBy { it.event.id }
    )
}

/**
 * Pure helper computing whether a LazyColumn scroll position is within 2 items of the bottom
 * and ready to fetch the next 10-item Firestore cursor page.
 */
fun shouldTriggerBellLoadMore(
    lastVisibleIndex: Int,
    totalItemsCount: Int,
    isLoadingMore: Boolean,
    hasMore: Boolean
): Boolean {
    return !isLoadingMore &&
        hasMore &&
        totalItemsCount > 0 &&
        lastVisibleIndex >= totalItemsCount - 2
}

/**
 * Canonical Firestore data layer for the VOX Notification Bell:
 * `users/{uid}/notifications/{notifId}`
 *
 * - Writes all live and backfilled bell notifications to `users/{uid}/notifications`.
 * - Drives the unseen bell badge strictly via `.whereEqualTo("seen", false)`.
 * - Paginates ALL notifications (both seen and unseen) newest-first in batches of 10 via
 *   `.orderBy("timestamp", Query.Direction.DESCENDING).limit(10)` and `.startAfter(lastVisibleDoc)`.
 * - Marks viewed items `seen = true` in Firestore without deleting them from history.
 */
object BellNotificationFirestoreStore {
    private const val TAG = "BellNotifFirestore"
    private const val MAX_BATCH_OPS = 400
    private const val TIMESTAMP_SAFETY_SKEW_MS = 60_000L

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var unseenListenerRegistration: ListenerRegistration? = null
    @Volatile
    private var listeningUid: String = ""

    private val _firestoreUnseenIds = MutableStateFlow<Set<String>>(emptySet())
    val firestoreUnseenIds: StateFlow<Set<String>> = _firestoreUnseenIds.asStateFlow()

    private val _firestoreUnseenCount = MutableStateFlow(0)
    val firestoreUnseenCount: StateFlow<Int> = _firestoreUnseenCount.asStateFlow()

    private val _hasLiveUnseenSnapshot = MutableStateFlow(false)
    val hasLiveUnseenSnapshot: StateFlow<Boolean> = _hasLiveUnseenSnapshot.asStateFlow()

    private fun resolveDb(context: Context): FirebaseFirestore {
        val dbId = context.applicationContext.getString(R.string.firestore_database_id)
        return FirebaseFirestore.getInstance(dbId)
    }

    private fun notificationsCollectionPath(uid: String): String = "users/$uid/notifications"

    private fun notificationsCollection(db: FirebaseFirestore, uid: String) =
        db.collection("users").document(uid).collection("notifications")

    private fun isSignedInAs(uid: String): Boolean {
        val cleanUid = uid.trim()
        if (cleanUid.isBlank()) return false
        return runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull() == cleanUid
    }

    /**
     * Attaches a real-time listener strictly filtered to `seen == false` under
     * `users/{uid}/notifications` to drive the bell badge count and unseen alerts
     * without affecting the full notification history list.
     */
    fun startUnseenListener(context: Context, userId: String) {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank() || !isSignedInAs(cleanUid)) {
            stopUnseenListener()
            return
        }
        if (listeningUid == cleanUid && unseenListenerRegistration != null) {
            return
        }
        stopUnseenListener()
        val appContext = context.applicationContext
        val path = notificationsCollectionPath(cleanUid)
        try {
            val db = resolveDb(appContext)
            listeningUid = cleanUid
            unseenListenerRegistration = notificationsCollection(db, cleanUid)
                .whereEqualTo("seen", false)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        handleFirestoreError(error, OperationType.LIST, path)
                        Log.e(TAG, "Unseen notifications listener failed for $path", error)
                        return@addSnapshotListener
                    }
                    if (snapshot == null) return@addSnapshotListener
                    if (listeningUid != cleanUid) return@addSnapshotListener

                    val localSeen = DirectMessageNotificationPrefs.getSeenBellNotificationIds(appContext, cleanUid)
                    val unseenIds = buildSet {
                        snapshot.documents.forEach { doc ->
                            val isSeen = doc.getBoolean("seen") ?: false
                            if (!isSeen && doc.id.isNotBlank() && doc.id !in localSeen) {
                                add(doc.id)
                            }
                        }
                    }
                    _firestoreUnseenIds.value = unseenIds
                    _firestoreUnseenCount.value = unseenIds.size.coerceAtMost(99)
                    _hasLiveUnseenSnapshot.value = true
                    DirectMessageNotificationHelper.syncFirestoreUnseenBadge(
                        userId = cleanUid,
                        unseenIds = unseenIds
                    )
                }
        } catch (err: Exception) {
            handleFirestoreError(err, OperationType.LIST, path)
            Log.e(TAG, "Failed starting unseen notifications listener for $path", err)
        }
    }

    fun stopUnseenListener() {
        runCatching { unseenListenerRegistration?.remove() }
        unseenListenerRegistration = null
        listeningUid = ""
        _firestoreUnseenIds.value = emptySet()
        _firestoreUnseenCount.value = 0
        _hasLiveUnseenSnapshot.value = false
    }

    /**
     * Fetches the initial batch of 10 notifications (ALL notifications, both seen and unseen)
     * ordered newest-first from `users/{uid}/notifications`.
     */
    suspend fun fetchInitialPage(
        context: Context,
        userId: String,
        pageSize: Int = BELL_FIRESTORE_PAGE_SIZE
    ): Result<BellNotificationPageResult> {
        val cleanUid = userId.trim()
        val path = notificationsCollectionPath(cleanUid)
        if (cleanUid.isBlank() || !isSignedInAs(cleanUid)) {
            return Result.failure(IllegalStateException("Sign in to view notifications."))
        }
        val safeLimit = pageSize.coerceAtLeast(1)
        return try {
            val db = resolveDb(context)
            val snapshot = notificationsCollection(db, cleanUid)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit((safeLimit + 1).toLong())
                .get()
                .await()
            val hasMore = snapshot.documents.size > safeLimit
            val pageDocs = if (hasMore) snapshot.documents.take(safeLimit) else snapshot.documents
            val items = pageDocs.mapNotNull { doc -> parseFeedItem(doc) }
            val lastDoc = pageDocs.lastOrNull()
            Result.success(
                BellNotificationPageResult(
                    items = items,
                    lastVisibleDoc = lastDoc,
                    hasMore = hasMore && lastDoc != null
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Exception) {
            handleFirestoreError(err, OperationType.LIST, path)
            Log.e(TAG, "Failed fetching initial notifications page from $path", err)
            Result.failure(err)
        }
    }

    /**
     * Fetches the next batch of 10 notifications using Firestore cursor pagination
     * (`.orderBy("timestamp", Query.Direction.DESCENDING).startAfter(lastVisibleDoc).limit(10)`).
     */
    suspend fun fetchNextPage(
        context: Context,
        userId: String,
        lastVisibleDoc: DocumentSnapshot,
        pageSize: Int = BELL_FIRESTORE_PAGE_SIZE
    ): Result<BellNotificationPageResult> {
        val cleanUid = userId.trim()
        val path = notificationsCollectionPath(cleanUid)
        if (cleanUid.isBlank() || !isSignedInAs(cleanUid)) {
            return Result.failure(IllegalStateException("Sign in to load more notifications."))
        }
        val safeLimit = pageSize.coerceAtLeast(1)
        return try {
            val db = resolveDb(context)
            val snapshot = notificationsCollection(db, cleanUid)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .startAfter(lastVisibleDoc)
                .limit((safeLimit + 1).toLong())
                .get()
                .await()
            val hasMoreRaw = snapshot.documents.size > safeLimit
            val pageDocs = if (hasMoreRaw) snapshot.documents.take(safeLimit) else snapshot.documents
            val items = pageDocs.mapNotNull { doc -> parseFeedItem(doc) }
            val nextLastDoc = pageDocs.lastOrNull() ?: lastVisibleDoc
            val cursorAdvanced = pageDocs.isNotEmpty() && nextLastDoc.id != lastVisibleDoc.id
            Result.success(
                BellNotificationPageResult(
                    items = items,
                    lastVisibleDoc = nextLastDoc,
                    hasMore = hasMoreRaw && cursorAdvanced
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Exception) {
            handleFirestoreError(err, OperationType.LIST, path)
            Log.e(TAG, "Failed fetching next notifications page from $path", err)
            Result.failure(err)
        }
    }

    /**
     * Marks the specified notification documents as `seen = true` in Firestore
     * (`users/{uid}/notifications/{docId}`) without deleting or hiding them from history.
     */
    suspend fun markNotificationsSeen(
        context: Context,
        userId: String,
        notificationIds: Collection<String>
    ): Result<Unit> {
        val cleanUid = userId.trim()
        val docIds = notificationIds
            .map { normalizeBellNotificationDocId(it) }
            .filter { it.isNotBlank() }
            .distinct()
        if (cleanUid.isBlank() || docIds.isEmpty() || !isSignedInAs(cleanUid)) {
            return Result.success(Unit)
        }
        val path = notificationsCollectionPath(cleanUid)
        return try {
            val db = resolveDb(context)
            val colRef = notificationsCollection(db, cleanUid)
            docIds.chunked(MAX_BATCH_OPS).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { docId ->
                    batch.update(
                        colRef.document(docId),
                        mapOf(
                            "seen" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            // Optimistically remove marked IDs from live unseen set
            val remaining = _firestoreUnseenIds.value - docIds.toSet()
            _firestoreUnseenIds.value = remaining
            _firestoreUnseenCount.value = remaining.size.coerceAtMost(99)
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Exception) {
            // If one doc in a batch didn't exist yet in Firestore, fall back to individual updates
            Log.w(TAG, "Batch mark-seen failed on $path; retrying individual updates", err)
            var lastError: Exception? = null
            val db = resolveDb(context)
            val colRef = notificationsCollection(db, cleanUid)
            docIds.forEach { docId ->
                try {
                    colRef.document(docId).update(
                        mapOf(
                            "seen" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (ce: CancellationException) {
                    throw ce
                } catch (singleErr: Exception) {
                    handleFirestoreError(singleErr, OperationType.UPDATE, "$path/$docId")
                    lastError = singleErr
                }
            }
            val remaining = _firestoreUnseenIds.value - docIds.toSet()
            _firestoreUnseenIds.value = remaining
            _firestoreUnseenCount.value = remaining.size.coerceAtMost(99)
            if (lastError != null) Result.failure(lastError!!) else Result.success(Unit)
        }
    }

    /**
     * Persists a single newly received notification to `users/{uid}/notifications/{docId}`
     * asynchronously so it is immediately durable across sessions and devices.
     */
    fun persistNotificationAsync(
        context: Context,
        userId: String,
        event: PostActivityNotificationEvent,
        seen: Boolean
    ) {
        val cleanUid = userId.trim()
        val docId = normalizeBellNotificationDocId(event.id)
        if (cleanUid.isBlank() || docId.isBlank() || !isSignedInAs(cleanUid)) return
        val appContext = context.applicationContext
        ioScope.launch {
            persistSingleNotification(appContext, cleanUid, docId, event, seen)
        }
    }

    private suspend fun persistSingleNotification(
        appContext: Context,
        cleanUid: String,
        docId: String,
        event: PostActivityNotificationEvent,
        seen: Boolean
    ) {
        val path = "${notificationsCollectionPath(cleanUid)}/$docId"
        try {
            val db = resolveDb(appContext)
            val docRef = notificationsCollection(db, cleanUid).document(docId)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = buildCreatePayload(cleanUid, event, seen)
                docRef.set(payload).await()
            } else {
                val existingSeen = existing.getBoolean("seen") ?: false
                val existingActor = existing.getString("actorName").orEmpty()
                val shouldUpgradeActor = (existingActor.isBlank() || existingActor.equals("Someone", ignoreCase = true)) &&
                    event.actorName.isNotBlank() &&
                    !event.actorName.equals("Someone", ignoreCase = true)
                if (shouldUpgradeActor) {
                    docRef.update(
                        mapOf(
                            "actorName" to event.actorName.trim().take(120),
                            "title" to event.title.trim().ifBlank { "Notification" }.take(200),
                            "body" to event.body.trim().take(600),
                            "seen" to (existingSeen || seen),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else if (!existingSeen && seen) {
                    docRef.update(
                        mapOf(
                            "seen" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Exception) {
            handleFirestoreError(err, OperationType.WRITE, path)
            Log.w(TAG, "Failed persisting bell notification $path", err)
        }
    }

    /**
     * Synchronizes backfilled notifications into `users/{uid}/notifications`, never reverting
     * already-seen documents back to unseen, and returns any existing Firestore seen IDs plus
     * documents already stored in `users/{uid}/notifications`.
     */
    suspend fun syncBackfilledEventsToFirestore(
        context: Context,
        userId: String,
        backfilledEvents: List<PostActivityNotificationEvent>,
        silentSeenIds: Set<String>
    ): Pair<List<PostActivityNotificationEvent>, Set<String>> {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank() || !isSignedInAs(cleanUid)) {
            return emptyList<PostActivityNotificationEvent>() to emptySet()
        }
        val path = notificationsCollectionPath(cleanUid)
        return try {
            val db = resolveDb(context)
            val colRef = notificationsCollection(db, cleanUid)
            val existingSnap = colRef.get().await()
            val existingDocsById = HashMap<String, DocumentSnapshot>(existingSnap.size())
            val existingSeenIds = HashSet<String>()
            val existingEvents = mutableListOf<PostActivityNotificationEvent>()
            existingSnap.documents.forEach { doc ->
                existingDocsById[doc.id] = doc
                if (doc.getBoolean("seen") == true) {
                    existingSeenIds.add(doc.id)
                }
                parseFeedItem(doc)?.let { existingEvents.add(it.event) }
            }

            val normalizedSilentIds = silentSeenIds
                .map { normalizeBellNotificationDocId(it) }
                .filter { it.isNotBlank() }
                .toSet()

            val toCreate = mutableListOf<Pair<String, Map<String, Any>>>()
            val toUpgrade = mutableListOf<Pair<String, Map<String, Any>>>()

            val seenBatchIds = HashSet<String>()
            backfilledEvents.forEach { raw ->
                val docId = normalizeBellNotificationDocId(raw.id)
                if (docId.isBlank() || !seenBatchIds.add(docId)) return@forEach
                val existingDoc = existingDocsById[docId]
                if (existingDoc == null) {
                    val markSeen = docId in normalizedSilentIds || raw.id in silentSeenIds
                    toCreate.add(docId to buildCreatePayload(cleanUid, raw, seen = markSeen))
                    if (markSeen) existingSeenIds.add(docId)
                } else {
                    val existingSeen = existingDoc.getBoolean("seen") ?: false
                    val existingActor = existingDoc.getString("actorName").orEmpty()
                    val incomingHasRealName = raw.actorName.isNotBlank() &&
                        !raw.actorName.equals("Someone", ignoreCase = true)
                    val prevIsGeneric = existingActor.isBlank() ||
                        existingActor.equals("Someone", ignoreCase = true)
                    if (prevIsGeneric && incomingHasRealName) {
                        toUpgrade.add(
                            docId to mapOf(
                                "actorName" to raw.actorName.trim().take(120),
                                "title" to raw.title.trim().ifBlank { "Notification" }.take(200),
                                "body" to raw.body.trim().take(600),
                                "seen" to (existingSeen || docId in normalizedSilentIds),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }

            toCreate.chunked(MAX_BATCH_OPS).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (docId, data) ->
                    batch.set(colRef.document(docId), data)
                }
                batch.commit().await()
            }

            toUpgrade.chunked(MAX_BATCH_OPS).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (docId, updates) ->
                    batch.update(colRef.document(docId), updates)
                }
                batch.commit().await()
            }

            existingEvents to existingSeenIds
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Exception) {
            handleFirestoreError(err, OperationType.WRITE, path)
            Log.e(TAG, "Failed syncing backfilled bell notifications to $path", err)
            emptyList<PostActivityNotificationEvent>() to emptySet()
        }
    }

    private fun buildCreatePayload(
        uid: String,
        event: PostActivityNotificationEvent,
        seen: Boolean
    ): Map<String, Any> {
        val nowMs = System.currentTimeMillis()
        val safeTsMs = if (event.timestampMillis > 0L) {
            minOf(event.timestampMillis, nowMs)
        } else {
            nowMs
        }
        // Use FieldValue.serverTimestamp() for recent/live events so client clock skew
        // can never violate `timestamp <= request.time`; use clamped Date for historical events.
        val timestampValue: Any = if (event.timestampMillis <= 0L || event.timestampMillis >= nowMs - TIMESTAMP_SAFETY_SKEW_MS) {
            FieldValue.serverTimestamp()
        } else {
            Timestamp(Date(event.timestampMillis))
        }
        return mapOf(
            "userId" to uid,
            "postId" to event.postId.trim().take(200),
            "actorId" to event.actorId.trim().take(128),
            "actorName" to event.actorName.trim().take(120),
            "title" to event.title.trim().ifBlank { "Notification" }.take(200),
            "body" to event.body.trim().take(600),
            "badgeEmoji" to event.badgeEmoji.trim().ifBlank { "🔔" }.take(16),
            "picture" to event.isPicture,
            "story" to event.isStory,
            "comment" to event.isComment,
            "follower" to event.isFollower,
            "targetThreadId" to event.targetThreadId.trim().take(200),
            "targetRoomId" to event.targetRoomId.trim().take(200),
            "timestampMillis" to safeTsMs,
            "timestamp" to timestampValue,
            "seen" to seen,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    internal fun parseFeedItem(doc: DocumentSnapshot): BellNotificationFeedItem? {
        if (!doc.exists()) return null
        val id = doc.id.trim()
        if (id.isBlank()) return null
        val tsEstimate = doc.getTimestamp("timestamp", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val rawMillis = (doc.get("timestampMillis") as? Number)?.toLong() ?: 0L
        val resolvedMillis = when {
            tsEstimate != null -> tsEstimate.toDate().time
            rawMillis > 0L -> rawMillis
            else -> 0L
        }
        val title = doc.getString("title")?.trim().orEmpty().ifBlank { "Notification" }
        val body = (doc.getString("body") ?: doc.getString("message")).orEmpty()
        val seen = doc.getBoolean("seen") ?: doc.getBoolean("read") ?: false
        val event = PostActivityNotificationEvent(
            id = id,
            postId = doc.getString("postId").orEmpty(),
            actorId = doc.getString("actorId").orEmpty(),
            actorName = doc.getString("actorName").orEmpty(),
            title = title,
            body = body,
            badgeEmoji = doc.getString("badgeEmoji").orEmpty().ifBlank { "🔔" },
            isPicture = doc.getBoolean("picture") ?: doc.getBoolean("isPicture") ?: false,
            isStory = doc.getBoolean("story") ?: doc.getBoolean("isStory") ?: false,
            isComment = doc.getBoolean("comment") ?: doc.getBoolean("isComment") ?: false,
            timestampMillis = resolvedMillis,
            targetThreadId = doc.getString("targetThreadId").orEmpty(),
            targetRoomId = doc.getString("targetRoomId").orEmpty(),
            isFollower = doc.getBoolean("follower") ?: doc.getBoolean("isFollower") ?: false
        )
        return BellNotificationFeedItem(event = event, seen = seen)
    }
}
