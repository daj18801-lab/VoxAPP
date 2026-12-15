package com.example.notifications

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.AppBroadcast
import com.example.data.DirectThread
import com.example.data.DirectoryEntry
import com.example.data.Friendship
import com.example.data.LiveDisplayNameRegistry
import com.example.data.PostComment
import com.example.data.ProfilePost
import com.example.data.Reel
import com.example.data.ReelComment
import com.example.data.RoomTransfer
import com.example.data.UserAlert
import com.example.data.UserFollow
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap

const val BELL_NOTIFICATIONS_PAGE_SIZE = 10

data class BellNotificationPage(
    val displayedItems: List<PostActivityNotificationEvent>,
    val totalCount: Int,
    val hasMore: Boolean,
    val nextVisibleLimit: Int
)

/**
 * Pure pagination helper for the Notification Bell sheet:
 * loads 10 notifications initially and reveals 10 more each time the user scrolls down.
 */
fun paginateBellNotifications(
    allItems: List<PostActivityNotificationEvent>,
    visibleLimit: Int,
    pageSize: Int = BELL_NOTIFICATIONS_PAGE_SIZE
): BellNotificationPage {
    val safePageSize = pageSize.coerceAtLeast(1)
    val total = allItems.size
    val clampedLimit = visibleLimit.coerceAtLeast(safePageSize).coerceAtMost(total.coerceAtLeast(safePageSize))
    val displayed = if (total <= clampedLimit) allItems else allItems.take(clampedLimit)
    val hasMore = displayed.size < total
    val nextLimit = if (hasMore) {
        (displayed.size + safePageSize).coerceAtMost(total)
    } else {
        total
    }
    return BellNotificationPage(
        displayedItems = displayed,
        totalCount = total,
        hasMore = hasMore,
        nextVisibleLimit = nextLimit
    )
}

/**
 * Merges newly fetched/backfilled notifications with existing saved bell history without duplicates.
 * Preserves existing timestamps for already-known items while upgrading placeholder "Someone" names
 * when a real display name is resolved.
 */
fun mergeBellNotifications(
    existing: List<PostActivityNotificationEvent>,
    incoming: List<PostActivityNotificationEvent>,
    maxHistory: Int = 500
): List<PostActivityNotificationEvent> {
    if (existing.isEmpty() && incoming.isEmpty()) return emptyList()
    val byId = LinkedHashMap<String, PostActivityNotificationEvent>()
    existing.forEach { item ->
        val cleanId = item.id.trim()
        if (cleanId.isNotBlank()) {
            byId[cleanId] = item.copy(id = cleanId)
        }
    }
    incoming.forEach { item ->
        val cleanId = item.id.trim()
        if (cleanId.isBlank()) return@forEach
        val normalized = item.copy(id = cleanId)
        val prev = byId[cleanId]
        if (prev == null) {
            byId[cleanId] = normalized
        } else {
            val prevHasGenericName = prev.actorName.isBlank() ||
                prev.actorName.equals("Someone", ignoreCase = true)
            val incomingHasRealName = normalized.actorName.isNotBlank() &&
                !normalized.actorName.equals("Someone", ignoreCase = true)
            val resolvedTs = when {
                prev.timestampMillis > 0L -> prev.timestampMillis
                normalized.timestampMillis > 0L -> normalized.timestampMillis
                else -> 0L
            }
            byId[cleanId] = if (prevHasGenericName && incomingHasRealName) {
                prev.copy(
                    actorName = normalized.actorName,
                    title = if (prev.title.contains("Someone")) normalized.title else prev.title,
                    timestampMillis = resolvedTs
                )
            } else {
                prev.copy(timestampMillis = resolvedTs)
            }
        }
    }
    return byId.values
        .sortedWith(
            compareByDescending<PostActivityNotificationEvent> { it.timestampMillis }
                .thenBy { it.id }
        )
        .take(maxHistory.coerceAtLeast(1))
}

/**
 * Computes which backfilled notifications must be silently marked seen so that:
 * - ALL historical notifications remain visible in the bell history,
 * - ONLY genuinely new notifications alert the user or increment the unread badge.
 */
fun computeHistoricalSilentSeenIds(
    backfilledItems: List<PostActivityNotificationEvent>,
    existingSeenIds: Set<String>,
    isInitialBackfill: Boolean,
    installBaselineMs: Long,
    historicalGraceMs: Long = 60_000L
): Set<String> {
    if (backfilledItems.isEmpty()) return emptySet()
    val cutoffMs = (installBaselineMs - historicalGraceMs).coerceAtLeast(0L)
    return buildSet {
        backfilledItems.forEach { item ->
            val id = item.id.trim()
            if (id.isBlank()) return@forEach
            val isPreInstall = item.timestampMillis <= 0L ||
                (installBaselineMs > 0L && item.timestampMillis < cutoffMs)
            if (isInitialBackfill || id in existingSeenIds || isPreInstall) {
                add(id)
            }
        }
    }
}

/**
 * Hydrates the signed-in user's full Notification Bell history from Firestore across all
 * social, alert, invite, follower, friend, post, story, and reel activity collections.
 *
 * Historical items are backfilled silently (visible immediately in the bell without re-alerting
 * or falsely inflating the unread badge), while newly arriving notifications alert once.
 */
object BellNotificationSync {
    private const val TAG = "BellNotificationSync"
    private const val SYNC_COOLDOWN_MS = 12_000L
    private const val MAX_POSTS_WITH_COMMENTS_TO_FETCH = 20
    private const val MAX_REELS_WITH_COMMENTS_TO_FETCH = 15
    private const val MAX_MISSING_DIRECTORY_LOOKUPS = 30

    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lastSyncCompletedAtByUid = ConcurrentHashMap<String, Long>()
    private val activeSyncUids = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    fun clearSessionState() {
        lastSyncCompletedAtByUid.clear()
        _isSyncing.value = false
    }

    suspend fun syncForUserNow(
        context: Context,
        userId: String,
        directoryNamesByUid: Map<String, String> = emptyMap(),
        forceRefresh: Boolean = false
    ) {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return
        val appContext = context.applicationContext
        val nowMs = System.currentTimeMillis()
        val lastSync = lastSyncCompletedAtByUid[cleanUid] ?: 0L
        if (!forceRefresh && (nowMs - lastSync) < SYNC_COOLDOWN_MS) return
        if (!activeSyncUids.add(cleanUid)) return

        _isSyncing.value = true
        try {
            syncForUserInternal(
                appContext = appContext,
                uid = cleanUid,
                directoryNamesByUid = directoryNamesByUid
            )
            lastSyncCompletedAtByUid[cleanUid] = System.currentTimeMillis()
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Exception) {
            Log.e(TAG, "Failed syncing bell notifications from Firestore", err)
        } finally {
            activeSyncUids.remove(cleanUid)
            if (activeSyncUids.isEmpty()) {
                _isSyncing.value = false
            }
        }
    }

    fun syncForUserAsync(
        context: Context,
        userId: String,
        directoryNamesByUid: Map<String, String> = emptyMap(),
        forceRefresh: Boolean = false
    ) {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return
        val appContext = context.applicationContext
        val nowMs = System.currentTimeMillis()
        val lastSync = lastSyncCompletedAtByUid[cleanUid] ?: 0L
        if (!forceRefresh && (nowMs - lastSync) < SYNC_COOLDOWN_MS) return

        syncScope.launch {
            syncForUserNow(
                context = appContext,
                userId = cleanUid,
                directoryNamesByUid = directoryNamesByUid,
                forceRefresh = forceRefresh
            )
        }
    }

    private suspend fun syncForUserInternal(
        appContext: Context,
        uid: String,
        directoryNamesByUid: Map<String, String>
    ) {
        DirectMessageNotificationHelper.loadBellNotificationsForUser(appContext, uid)
        val databaseId = appContext.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(databaseId)

        val resolvedNames = ConcurrentHashMap<String, String>()
        directoryNamesByUid.forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank()) resolvedNames[k] = v.trim()
        }

        val fetchedEvents = coroutineScope {
            val postsDeferred = async { fetchPostActivityEvents(db, uid) }
            val reelsDeferred = async { fetchReelActivityEvents(db, uid) }
            val followersDeferred = async { fetchFollowerEvents(db, uid) }
            val friendshipsDeferred = async { fetchFriendshipEvents(db, uid) }
            val alertsDeferred = async { fetchUserAlertEvents(db, uid) }
            val broadcastsDeferred = async { fetchAppBroadcastEvents(db) }
            val threadAlertsDeferred = async { fetchDirectThreadBellEvents(db, uid) }
            val roomTransferDeferred = async { fetchRoomTransferEvents(db, uid) }

            val allRaw = listOf(
                postsDeferred,
                reelsDeferred,
                followersDeferred,
                friendshipsDeferred,
                alertsDeferred,
                broadcastsDeferred,
                threadAlertsDeferred,
                roomTransferDeferred
            ).awaitAll().flatten()

            // Resolve display names for any actor UIDs still showing placeholder "Someone"
            val missingActorUids = allRaw
                .asSequence()
                .map { it.actorId.trim() }
                .filter { actorUid ->
                    actorUid.isNotBlank() &&
                        actorUid != uid &&
                        !actorUid.startsWith("system_") &&
                        resolvedNames[actorUid].isNullOrBlank() &&
                        LiveDisplayNameRegistry.resolve(actorUid, "").isBlank()
                }
                .distinct()
                .take(MAX_MISSING_DIRECTORY_LOOKUPS)
                .toList()

            if (missingActorUids.isNotEmpty()) {
                missingActorUids.map { actorUid ->
                    async {
                        runCatching {
                            val dirDoc = db.collection("userDirectory").document(actorUid).get().await()
                            val entry = dirDoc.toObject(DirectoryEntry::class.java)
                            val name = entry?.effectiveDisplayName()?.trim().orEmpty()
                            if (name.isNotBlank()) {
                                resolvedNames[actorUid] = name
                            }
                        }.onFailure { err ->
                            if (err is CancellationException) throw err
                        }
                    }
                }.awaitAll()
            }

            allRaw.mapNotNull { raw ->
                val resolved = resolveEventActorName(
                    context = appContext,
                    event = raw,
                    resolvedNames = resolvedNames
                )
                val normalizedId = normalizeBellNotificationDocId(resolved.id)
                if (normalizedId.isBlank()) null else resolved.copy(id = normalizedId)
            }
        }

        val isInitialBackfill = !DirectMessageNotificationPrefs.hasCompletedBellBackfill(appContext, uid)
        val installBaselineMs = DirectMessageNotificationPrefs.getOrInitInstallBaselineMillis(appContext, uid)
        val existingSeenIds = DirectMessageNotificationPrefs.getSeenBellNotificationIds(appContext, uid)
        val silentSeenIds = computeHistoricalSilentSeenIds(
            backfilledItems = fetchedEvents,
            existingSeenIds = existingSeenIds,
            isInitialBackfill = isInitialBackfill,
            installBaselineMs = installBaselineMs
        )

        // Persist backfilled notifications into canonical users/{uid}/notifications/{notifId}
        // while preserving any existing Firestore seen = true states and direct notifications.
        val (existingFirestoreEvents, existingFirestoreSeenIds) =
            BellNotificationFirestoreStore.syncBackfilledEventsToFirestore(
                context = appContext,
                userId = uid,
                backfilledEvents = fetchedEvents,
                silentSeenIds = silentSeenIds
            )

        val combinedEvents = mergeBellNotifications(
            existing = existingFirestoreEvents,
            incoming = fetchedEvents,
            maxHistory = 500
        )
        val combinedSilentSeenIds = silentSeenIds + existingFirestoreSeenIds

        DirectMessageNotificationHelper.recordBellNotificationsBatch(
            context = appContext,
            currentUserId = uid,
            events = combinedEvents,
            silentSeenIds = combinedSilentSeenIds
        )

        if (isInitialBackfill) {
            DirectMessageNotificationPrefs.markBellBackfillCompleted(appContext, uid)
        }
    }

    private fun resolveEventActorName(
        context: Context,
        event: PostActivityNotificationEvent,
        resolvedNames: Map<String, String>
    ): PostActivityNotificationEvent {
        val actorUid = event.actorId.trim()
        if (actorUid.isBlank() || actorUid.startsWith("system_")) return event
        val fallback = event.actorName.trim()
        val liveName = resolvedNames[actorUid]
            ?.takeIf { it.isNotBlank() }
            ?: LiveDisplayNameRegistry.resolve(actorUid, "").takeIf { it.isNotBlank() }
            ?: fallback.takeIf { it.isNotBlank() && !it.equals("Someone", ignoreCase = true) }
            ?: "Someone"
        val finalName = FriendCustomizationPrefs.resolveDisplayName(
            context = context,
            friendUserId = actorUid,
            fallbackName = liveName
        ).ifBlank { "Someone" }

        val updatedTitle = if (
            (fallback.isBlank() || fallback.equals("Someone", ignoreCase = true)) &&
            !finalName.equals("Someone", ignoreCase = true) &&
            event.title.contains("Someone")
        ) {
            event.title.replaceFirst("Someone", finalName)
        } else {
            event.title
        }
        val updatedBody = if (
            (fallback.isBlank() || fallback.equals("Someone", ignoreCase = true)) &&
            !finalName.equals("Someone", ignoreCase = true) &&
            event.body.contains("Someone")
        ) {
            event.body.replaceFirst("Someone", finalName)
        } else {
            event.body
        }
        return event.copy(
            actorName = finalName,
            title = updatedTitle,
            body = updatedBody
        )
    }

    private suspend fun fetchPostActivityEvents(
        db: FirebaseFirestore,
        uid: String
    ): List<PostActivityNotificationEvent> {
        return try {
            val snap = db.collection("profilePosts")
                .whereEqualTo("authorId", uid)
                .get()
                .await()
            val posts = snap.documents.mapNotNull { doc ->
                val post = runCatching { doc.toObject(ProfilePost::class.java) }.getOrNull()
                    ?: return@mapNotNull null
                val pid = post.id.ifBlank { doc.id }
                pid to post
            }
            val events = mutableListOf<PostActivityNotificationEvent>()
            val postsNeedingComments = mutableListOf<Triple<String, ProfilePost, String>>()

            posts.forEach { (pid, post) ->
                val isStoryPost = post.isStory()
                val isVideoStory = isStoryPost && post.isVideoStory()
                val hasPicture = !isStoryPost && post.imageBase64.isNotBlank()
                val itemNoun = when {
                    isStoryPost -> "story"
                    hasPicture -> "picture"
                    else -> "post"
                }
                val rawPreview = if (isStoryPost) post.storyDisplayText() else post.text
                val postPreview = rawPreview
                    .replace(Regex("\\[\\[VOX_STORY:[^\\]]*\\]\\]"), "")
                    .replace(Regex("\\s+"), " ")
                    .trim()
                    .take(70)
                val fallbackTs = (post.updatedAt ?: post.createdAt)?.toDate()?.time ?: 0L

                post.likedByUserIds
                    .filter { it.isNotBlank() && it != uid }
                    .forEach { likerUid ->
                        events += PostActivityNotificationEvent(
                            id = "post_like_${pid}_$likerUid",
                            postId = pid,
                            actorId = likerUid,
                            actorName = "Someone",
                            title = "Someone liked your $itemNoun",
                            body = when {
                                postPreview.isNotBlank() -> "❤️ \"$postPreview\""
                                isVideoStory -> "❤️ Liked your video story"
                                else -> "❤️ Tap to view your $itemNoun"
                            },
                            badgeEmoji = "❤️",
                            isPicture = hasPicture,
                            isStory = isStoryPost,
                            isComment = false,
                            timestampMillis = fallbackTs
                        )
                    }

                post.reactionsByEmoji.forEach { (emoji, users) ->
                    users.filter { it.isNotBlank() && it != uid }.forEach { reactorUid ->
                        events += PostActivityNotificationEvent(
                            id = "post_react_${pid}_${emoji}_$reactorUid",
                            postId = pid,
                            actorId = reactorUid,
                            actorName = "Someone",
                            title = "Someone reacted $emoji to your $itemNoun",
                            body = when {
                                postPreview.isNotBlank() -> "\"$postPreview\""
                                isVideoStory -> "Reacted to your video story"
                                else -> "Tap to view your $itemNoun"
                            },
                            badgeEmoji = emoji,
                            isPicture = hasPicture,
                            isStory = isStoryPost,
                            isComment = false,
                            timestampMillis = fallbackTs
                        )
                    }
                }

                if (post.commentCount > 0L) {
                    postsNeedingComments += Triple(pid, post, itemNoun)
                }
            }

            val topCommentPosts = postsNeedingComments
                .sortedByDescending { (_, p, _) -> (p.updatedAt ?: p.createdAt)?.toDate()?.time ?: 0L }
                .take(MAX_POSTS_WITH_COMMENTS_TO_FETCH)

            val commentEvents = coroutineScope {
                topCommentPosts.map { (pid, post, itemNoun) ->
                    async {
                        try {
                            val isStoryPost = post.isStory()
                            val hasPicture = !isStoryPost && post.imageBase64.isNotBlank()
                            val fallbackTs = (post.updatedAt ?: post.createdAt)?.toDate()?.time ?: 0L
                            val cSnap = db.collection("profilePosts").document(pid)
                                .collection("comments")
                                .get()
                                .await()
                            cSnap.documents.mapNotNull { cDoc ->
                                val comment = runCatching { cDoc.toObject(PostComment::class.java) }.getOrNull()
                                    ?: return@mapNotNull null
                                if (comment.authorId.isBlank() || comment.authorId == uid) return@mapNotNull null
                                val commenterName = comment.authorName.trim().ifBlank { "Someone" }
                                val preview = comment.text.trim().take(120)
                                val resolvedId = comment.id.ifBlank { cDoc.id }
                                PostActivityNotificationEvent(
                                    id = "post_comment_${pid}_$resolvedId",
                                    postId = pid,
                                    actorId = comment.authorId,
                                    actorName = commenterName,
                                    title = "$commenterName commented on your $itemNoun",
                                    body = if (preview.isNotBlank()) "\"$preview\"" else "Tap to view comment",
                                    badgeEmoji = "💬",
                                    isPicture = hasPicture,
                                    isStory = isStoryPost,
                                    isComment = true,
                                    timestampMillis = comment.createdAt?.toDate()?.time ?: fallbackTs
                                )
                            }
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (err: Exception) {
                            Log.w(TAG, "Skipped post comments backfill for $pid", err)
                            emptyList()
                        }
                    }
                }.awaitAll().flatten()
            }

            events + commentEvents
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Exception) {
            Log.w(TAG, "Skipped profilePosts backfill", err)
            emptyList()
        }
    }

    private suspend fun fetchReelActivityEvents(
        db: FirebaseFirestore,
        uid: String
    ): List<PostActivityNotificationEvent> {
        return try {
            val snap = db.collection("reels")
                .whereEqualTo("authorId", uid)
                .get()
                .await()
            val reels = snap.documents.mapNotNull { doc ->
                val reel = runCatching { doc.toObject(Reel::class.java) }.getOrNull()
                    ?: return@mapNotNull null
                val rid = reel.id.ifBlank { doc.id }
                rid to reel
            }
            val events = mutableListOf<PostActivityNotificationEvent>()
            val reelsNeedingComments = mutableListOf<Pair<String, Reel>>()

            reels.forEach { (rid, reel) ->
                val captionPreview = reel.caption.trim().take(70)
                val fallbackTs = (reel.updatedAt ?: reel.createdAt)?.toDate()?.time ?: 0L

                reel.likedByUserIds
                    .filter { it.isNotBlank() && it != uid }
                    .forEach { likerUid ->
                        events += PostActivityNotificationEvent(
                            id = "reel_like_${rid}_$likerUid",
                            postId = rid,
                            actorId = likerUid,
                            actorName = "Someone",
                            title = "Someone liked your video",
                            body = if (captionPreview.isNotBlank()) "❤️ \"$captionPreview\"" else "❤️ Tap to view your video",
                            badgeEmoji = "❤️",
                            isPicture = true,
                            timestampMillis = fallbackTs
                        )
                    }

                if (reel.commentCount > 0L) {
                    reelsNeedingComments += rid to reel
                }
            }

            val topCommentReels = reelsNeedingComments
                .sortedByDescending { (_, r) -> (r.updatedAt ?: r.createdAt)?.toDate()?.time ?: 0L }
                .take(MAX_REELS_WITH_COMMENTS_TO_FETCH)

            val commentEvents = coroutineScope {
                topCommentReels.map { (rid, reel) ->
                    async {
                        try {
                            val fallbackTs = (reel.updatedAt ?: reel.createdAt)?.toDate()?.time ?: 0L
                            val cSnap = db.collection("reels").document(rid)
                                .collection("comments")
                                .get()
                                .await()
                            cSnap.documents.mapNotNull { cDoc ->
                                val comment = runCatching { cDoc.toObject(ReelComment::class.java) }.getOrNull()
                                    ?: return@mapNotNull null
                                if (comment.authorId.isBlank() || comment.authorId == uid) return@mapNotNull null
                                val commenterName = comment.authorName.trim().ifBlank { "Someone" }
                                val preview = comment.text.trim().take(120)
                                val resolvedId = comment.id.ifBlank { cDoc.id }
                                PostActivityNotificationEvent(
                                    id = "reel_comment_${rid}_$resolvedId",
                                    postId = rid,
                                    actorId = comment.authorId,
                                    actorName = commenterName,
                                    title = "$commenterName commented on your video",
                                    body = if (preview.isNotBlank()) "\"$preview\"" else "Tap to view comment",
                                    badgeEmoji = "💬",
                                    isPicture = true,
                                    isComment = true,
                                    timestampMillis = comment.createdAt?.toDate()?.time ?: fallbackTs
                                )
                            }
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (err: Exception) {
                            Log.w(TAG, "Skipped reel comments backfill for $rid", err)
                            emptyList()
                        }
                    }
                }.awaitAll().flatten()
            }

            events + commentEvents
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Exception) {
            Log.w(TAG, "Skipped reels backfill", err)
            emptyList()
        }
    }

    private suspend fun fetchFollowerEvents(
        db: FirebaseFirestore,
        uid: String
    ): List<PostActivityNotificationEvent> {
        return try {
            val snap = db.collection("userFollows")
                .whereEqualTo("followingId", uid)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                val follow = runCatching { doc.toObject(UserFollow::class.java) }.getOrNull()
                    ?: return@mapNotNull null
                val followerUid = follow.followerId.trim()
                if (followerUid.isBlank() || followerUid == uid) return@mapNotNull null
                val followedAtMs = follow.createdAt?.toDate()?.time ?: 0L
                PostActivityNotificationEvent(
                    id = "new_follower_${followerUid}_$followedAtMs",
                    postId = "",
                    actorId = followerUid,
                    actorName = "Someone",
                    title = "Someone started following you",
                    body = "Tap Follow Back or view their profile",
                    badgeEmoji = "👤",
                    isPicture = false,
                    timestampMillis = followedAtMs,
                    isFollower = true
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Exception) {
            Log.w(TAG, "Skipped userFollows backfill", err)
            emptyList()
        }
    }

    private suspend fun fetchFriendshipEvents(
        db: FirebaseFirestore,
        uid: String
    ): List<PostActivityNotificationEvent> {
        return try {
            val snap = db.collection("friendships")
                .whereArrayContains("userIds", uid)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                val f = runCatching { doc.toObject(Friendship::class.java) }.getOrNull()
                    ?: return@mapNotNull null
                val fid = f.id.ifBlank { doc.id.ifBlank { "${f.requesterId}_${f.recipientId}" } }
                val otherUid = f.otherUserId(uid).trim()
                if (otherUid.isBlank() || otherUid == uid) return@mapNotNull null
                val otherName = f.otherName(uid).trim().ifBlank { "Someone" }
                val tsMs = (f.updatedAt ?: f.createdAt)?.toDate()?.time ?: 0L
                when {
                    f.isIncomingFor(uid) -> PostActivityNotificationEvent(
                        id = "friend_add_${fid}_req",
                        postId = "",
                        actorId = otherUid,
                        actorName = otherName,
                        title = "New Friend Request",
                        body = "$otherName wants to add you as a friend.",
                        badgeEmoji = "👋",
                        isPicture = false,
                        timestampMillis = tsMs
                    )
                    f.isAccepted() && f.requesterId == uid -> PostActivityNotificationEvent(
                        id = "friend_add_${fid}_acc",
                        postId = "",
                        actorId = otherUid,
                        actorName = otherName,
                        title = "Friend Request Accepted",
                        body = "$otherName accepted your friend request.",
                        badgeEmoji = "🤝",
                        isPicture = false,
                        timestampMillis = tsMs
                    )
                    f.isAccepted() && f.recipientId == uid -> PostActivityNotificationEvent(
                        id = "friend_add_${fid}_req",
                        postId = "",
                        actorId = otherUid,
                        actorName = otherName,
                        title = "New Friend Connected",
                        body = "You and $otherName are now friends.",
                        badgeEmoji = "🤝",
                        isPicture = false,
                        timestampMillis = tsMs
                    )
                    else -> null
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Exception) {
            Log.w(TAG, "Skipped friendships backfill", err)
            emptyList()
        }
    }

    private suspend fun fetchUserAlertEvents(
        db: FirebaseFirestore,
        uid: String
    ): List<PostActivityNotificationEvent> {
        return try {
            val snap = db.collection("userAlerts")
                .whereEqualTo("targetUserId", uid)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                val alert = runCatching { doc.toObject(UserAlert::class.java) }.getOrNull()
                    ?: return@mapNotNull null
                val alertId = alert.id.ifBlank { doc.id }
                if (alertId.isBlank()) return@mapNotNull null
                val tsMs = (alert.updatedAt ?: alert.createdAt)?.toDate()?.time ?: 0L
                PostActivityNotificationEvent(
                    id = "user_alert_${alertId}_${alert.updatedAt?.seconds ?: 0L}",
                    postId = "",
                    actorId = alert.senderId,
                    actorName = alert.senderName.ifBlank { "VOX" },
                    title = alert.title.ifBlank { "VOX Alert" },
                    body = alert.message,
                    badgeEmoji = "🔔",
                    isPicture = false,
                    timestampMillis = tsMs
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Exception) {
            Log.w(TAG, "Skipped userAlerts backfill", err)
            emptyList()
        }
    }

    private suspend fun fetchAppBroadcastEvents(
        db: FirebaseFirestore
    ): List<PostActivityNotificationEvent> {
        return try {
            val snap = db.collection("appBroadcasts")
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                val broadcast = runCatching { doc.toObject(AppBroadcast::class.java) }.getOrNull()
                    ?: return@mapNotNull null
                val bid = broadcast.id.ifBlank { doc.id }
                if (bid.isBlank()) return@mapNotNull null
                PostActivityNotificationEvent(
                    id = "app_broadcast_$bid",
                    postId = "",
                    actorId = broadcast.senderId,
                    actorName = broadcast.senderName.ifBlank { "VOX Announcement" },
                    title = broadcast.title.ifBlank { "VOX Broadcast" },
                    body = broadcast.message,
                    badgeEmoji = "📣",
                    isPicture = false,
                    timestampMillis = broadcast.createdAt?.toDate()?.time ?: 0L
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Exception) {
            Log.w(TAG, "Skipped appBroadcasts backfill", err)
            emptyList()
        }
    }

    private suspend fun fetchDirectThreadBellEvents(
        db: FirebaseFirestore,
        uid: String
    ): List<PostActivityNotificationEvent> {
        return try {
            val snap = db.collection("directThreads")
                .whereArrayContains("participantIds", uid)
                .get()
                .await()
            val events = mutableListOf<PostActivityNotificationEvent>()
            snap.documents.forEach { doc ->
                val thread = runCatching { doc.toObject(DirectThread::class.java) }.getOrNull()
                    ?: return@forEach
                if (thread.id.isBlank() || thread.hasAnyBlock() || thread.isUserKicked(uid)) return@forEach

                if (!thread.isGroup && thread.lastAlertAtMillis > 0L &&
                    thread.lastAlertSenderId.isNotBlank() && thread.lastAlertSenderId != uid
                ) {
                    val senderName = thread.otherName(uid).ifBlank { "Friend" }
                    events += PostActivityNotificationEvent(
                        id = "friend_alert_${thread.id}_${thread.lastAlertAtMillis}",
                        postId = "",
                        actorId = thread.lastAlertSenderId,
                        actorName = senderName,
                        title = "$senderName sent you an Attention Alert",
                        body = "Tap to open your direct chat with $senderName",
                        badgeEmoji = "🔔",
                        isPicture = false,
                        timestampMillis = thread.lastAlertAtMillis,
                        targetThreadId = thread.id
                    )
                }

                if (thread.isGroup && thread.lastGroupAlertAtMillis > 0L &&
                    thread.lastGroupAlertSenderId.isNotBlank() && thread.lastGroupAlertSenderId != uid
                ) {
                    val groupTitle = thread.displayTitle(uid).ifBlank { "Group Chat" }
                    val senderName = thread.participantNamesById[thread.lastGroupAlertSenderId]
                        .orEmpty().ifBlank { "Group Member" }
                    events += PostActivityNotificationEvent(
                        id = "group_alert_${thread.id}_${thread.lastGroupAlertAtMillis}",
                        postId = "",
                        actorId = thread.lastGroupAlertSenderId,
                        actorName = senderName,
                        title = "Urgent Alert in $groupTitle",
                        body = "$senderName sent an urgent group alert — tap to open",
                        badgeEmoji = "🚨",
                        isPicture = false,
                        timestampMillis = thread.lastGroupAlertAtMillis,
                        targetThreadId = thread.id
                    )
                }

                if (!thread.isGroup && thread.lastPriorityChirpAtMillis > 0L &&
                    thread.lastPriorityChirpSenderId.isNotBlank() && thread.lastPriorityChirpSenderId != uid
                ) {
                    val senderName = thread.lastPriorityChirpSenderName.ifBlank {
                        thread.otherName(uid).ifBlank { "Close Friend" }
                    }
                    val isUrgent = thread.lastPriorityChirpPoints >= 2
                    events += PostActivityNotificationEvent(
                        id = "priority_chirp_${thread.id}_${thread.lastPriorityChirpAtMillis}",
                        postId = "",
                        actorId = thread.lastPriorityChirpSenderId,
                        actorName = senderName,
                        title = if (isUrgent) "Urgent Break-In Chirp · $senderName" else "Priority Chirp · $senderName",
                        body = thread.lastPriorityChirpMessage.ifBlank { "Tap to open your direct chat" },
                        badgeEmoji = if (isUrgent) "🚨" else "📡",
                        isPicture = false,
                        timestampMillis = thread.lastPriorityChirpAtMillis,
                        targetThreadId = thread.id
                    )
                }

                if (!thread.voxOfficial && thread.lastBeepAtMillis > 0L &&
                    thread.lastBeepSenderId.isNotBlank() && thread.lastBeepSenderId != uid
                ) {
                    val senderName = thread.lastBeepSenderName.ifBlank {
                        if (thread.isGroup) {
                            thread.participantNamesById[thread.lastBeepSenderId].orEmpty().ifBlank { "Member" }
                        } else {
                            thread.otherName(uid).ifBlank { "Friend" }
                        }
                    }
                    val channelName = thread.displayTitle(uid).ifBlank { senderName }
                    events += PostActivityNotificationEvent(
                        id = "ptt_beep_${thread.id}_${thread.lastBeepAtMillis}",
                        postId = "",
                        actorId = thread.lastBeepSenderId,
                        actorName = senderName,
                        title = "PTT Beep · $senderName",
                        body = "$senderName beeped you on $channelName",
                        badgeEmoji = "📡",
                        isPicture = false,
                        timestampMillis = thread.lastBeepAtMillis,
                        targetThreadId = thread.id
                    )
                }
            }
            events
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Exception) {
            Log.w(TAG, "Skipped directThreads bell backfill", err)
            emptyList()
        }
    }

    private suspend fun fetchRoomTransferEvents(
        db: FirebaseFirestore,
        uid: String
    ): List<PostActivityNotificationEvent> {
        return try {
            val doc = db.collection("roomTransfers").document(uid).get().await()
            if (!doc.exists()) return emptyList()
            val transfer = runCatching { doc.toObject(RoomTransfer::class.java) }.getOrNull()
                ?: return emptyList()
            val tsKey = transfer.createdAt?.toDate()?.time ?: 0L
            val note = if (transfer.reason.isNotBlank()) " (${transfer.reason})" else ""
            val inviterName = transfer.movedByAdminName.ifBlank { "Someone" }
            if (transfer.isSupportDmTransfer() && transfer.targetThreadId.isNotBlank()) {
                val supportLabel = transfer.targetSupportName.ifBlank { "Support" }
                listOf(
                    PostActivityNotificationEvent(
                        id = "invite_transfer_dm_${transfer.targetThreadId}_$tsKey",
                        postId = "",
                        actorId = transfer.movedByAdminId,
                        actorName = inviterName,
                        title = "DM Invite · $supportLabel",
                        body = "$inviterName invited you to chat with $supportLabel$note",
                        badgeEmoji = "✉️",
                        isPicture = false,
                        timestampMillis = tsKey,
                        targetThreadId = transfer.targetThreadId
                    )
                )
            } else if (transfer.targetRoomId.isNotBlank()) {
                val roomTitle = transfer.targetRoomTitle.ifBlank { "Chat Room" }
                listOf(
                    PostActivityNotificationEvent(
                        id = "invite_transfer_room_${transfer.targetRoomId}_$tsKey",
                        postId = "",
                        actorId = transfer.movedByAdminId,
                        actorName = inviterName,
                        title = "Room Invite · $roomTitle",
                        body = "$inviterName invited you to join \"$roomTitle\"$note",
                        badgeEmoji = "🎙️",
                        isPicture = false,
                        timestampMillis = tsKey,
                        targetRoomId = transfer.targetRoomId
                    )
                )
            } else {
                emptyList()
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Exception) {
            Log.w(TAG, "Skipped roomTransfers backfill", err)
            emptyList()
        }
    }
}
