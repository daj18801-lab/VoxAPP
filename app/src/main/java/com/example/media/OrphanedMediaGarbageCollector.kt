package com.example.media

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.DirectMessage
import com.example.data.DirectThread
import com.example.data.ProfilePost
import com.example.data.StaffAuditCategory
import com.example.data.StaffTier
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageReference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Locale

enum class OrphanedMediaCategory(val label: String) {
    STORY_PHOTO("Story Photos"),
    VOICE_CLIP("Voice Clips"),
    PROFILE_AVATAR("Profile Avatars"),
    OTHER_MEDIA("Other Media")
}

data class OrphanedMediaScope(
    val includeStoryPhotos: Boolean = true,
    val includeVoiceClips: Boolean = true,
    val includeProfileAvatars: Boolean = true
) {
    fun hasAnySelected(): Boolean =
        includeStoryPhotos || includeVoiceClips || includeProfileAvatars
}

data class OrphanedMediaCandidate(
    val category: OrphanedMediaCategory,
    val sourceLabel: String,
    val pathOrId: String,
    val reason: String,
    val estimatedBytes: Long,
    val storageRef: StorageReference? = null,
    val firestoreDocRef: DocumentReference? = null,
    val isStoryWithChunks: Boolean = false
)

data class OrphanedMediaGcResult(
    val executedAtMillis: Long = System.currentTimeMillis(),
    val source: String = "Manual",
    val dryRun: Boolean = true,
    val totalScannedCount: Int = 0,
    val orphanedFoundCount: Int = 0,
    val totalRemovedCount: Int = 0,
    val storyPhotosCount: Int = 0,
    val voiceClipsCount: Int = 0,
    val profileAvatarsCount: Int = 0,
    val otherMediaCount: Int = 0,
    val storageFilesDeletedCount: Int = 0,
    val firestoreRecordsCleanedCount: Int = 0,
    val bytesReclaimed: Long = 0L,
    val storageBucketScanned: Boolean = false,
    val storageBucketNote: String = "",
    val failedDeletionsCount: Int = 0,
    val statusSummary: String = "",
    val sampleOrphans: List<String> = emptyList()
)

/**
 * Real Orphaned Media & Storage Garbage Collector for the Admin Console.
 *
 * Scans both Firebase Storage buckets (stories, voice clips, avatars, support/DM media)
 * and Firestore media records (expired 24h stories + storyChunks, posts/stories belonging to
 * deleted accounts, and expired/unlinked DM voice clips) against the live set of active
 * accounts and posts, honoring a 15-minute upload safety grace window and never touching
 * saved or pinned messages.
 */
object OrphanedMediaGarbageCollector {
    private const val TAG = "OrphanedMediaGC"
    private const val UPLOAD_GRACE_WINDOW_MS = 15L * 60L * 1000L
    private const val MAX_STORAGE_ITEMS_PER_SCAN = 320
    private const val MAX_DM_THREADS_TO_SCAN = 70
    private const val MAX_DM_MESSAGES_PER_THREAD = 60
    private const val OWNER_EMAIL = "daj18801@gmail.com"

    private val KNOWN_STORAGE_PREFIXES = listOf(
        "stories",
        "story_photos",
        "profile_posts",
        "voice_clips",
        "voice_notes",
        "ptt_clips",
        "audio",
        "avatars",
        "profile_photos",
        "users",
        "direct_media",
        "support_tickets"
    )

    suspend fun verifyCurrentUserIsAdmin(context: Context): Boolean = withContext(Dispatchers.IO) {
        val currentUser = Firebase.auth.currentUser ?: return@withContext false
        if (currentUser.email.equals(OWNER_EMAIL, ignoreCase = true)) {
            return@withContext true
        }
        return@withContext try {
            val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
            val staffDoc = runCatching {
                db.collection("staffRoles").document(currentUser.uid).get(Source.SERVER).await()
            }.getOrElse {
                db.collection("staffRoles").document(currentUser.uid).get().await()
            }
            staffDoc.exists() && staffDoc.getString("staffTier").equals("ADMIN", ignoreCase = true)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun runCleanup(
        context: Context,
        dryRun: Boolean,
        scope: OrphanedMediaScope = OrphanedMediaScope(),
        source: String = "Manual"
    ): OrphanedMediaGcResult = withContext(Dispatchers.IO) {
        val nowMs = System.currentTimeMillis()
        val currentUser = Firebase.auth.currentUser
            ?: return@withContext OrphanedMediaGcResult(
                executedAtMillis = nowMs,
                source = source,
                dryRun = dryRun,
                statusSummary = "Skipped: sign in as an Admin to run storage cleanup."
            )

        if (!verifyCurrentUserIsAdmin(context)) {
            return@withContext OrphanedMediaGcResult(
                executedAtMillis = nowMs,
                source = source,
                dryRun = dryRun,
                statusSummary = "Skipped: Admin access required for storage garbage collection."
            )
        }

        if (!scope.hasAnySelected()) {
            return@withContext OrphanedMediaGcResult(
                executedAtMillis = nowMs,
                source = source,
                dryRun = dryRun,
                statusSummary = "Select at least one media category (Stories, Voice Clips, or Avatars)."
            )
        }

        val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
        val candidates = mutableListOf<OrphanedMediaCandidate>()
        val referencedStorageUrls = HashSet<String>()
        val referencedStoragePaths = HashSet<String>()
        val activeUserIds = HashSet<String>()
        val activePostIds = HashSet<String>()
        var totalScanned = 0

        try {
            // 1. Load active user accounts and collect referenced avatar URLs/paths
            val usersSnap = fetchCollectionServerFirst(db, "users")
            for (doc in usersSnap) {
                activeUserIds.add(doc.id)
                totalScanned++
                collectStringReferences(
                    doc = doc,
                    urlKeys = listOf("avatarUrl", "photoUrl", "profilePhotoUrl", "bannerUrl"),
                    pathKeys = listOf("avatarStoragePath", "photoStoragePath", "storagePath"),
                    urlsOut = referencedStorageUrls,
                    pathsOut = referencedStoragePaths
                )
            }

            // 2. Scan profilePosts (Stories + regular posts) for active references AND orphaned/expired stories
            val postsSnap = fetchCollectionServerFirst(db, "profilePosts")
            for (doc in postsSnap) {
                totalScanned++
                val post = runCatching {
                    doc.toObject(ProfilePost::class.java)
                }.getOrNull() ?: continue

                val isStory = post.isStory()
                val isExpiredStory = post.isExpiredStory(nowMs)
                val authorMissing = post.authorId.isNotBlank() &&
                    activeUserIds.isNotEmpty() &&
                    !activeUserIds.contains(post.authorId)
                val createdMs = post.createdAt?.toDate()?.time
                    ?: post.updatedAt?.toDate()?.time
                    ?: 0L
                val pastGraceWindow = createdMs <= 0L || (nowMs - createdMs) >= UPLOAD_GRACE_WINDOW_MS

                if ((isExpiredStory || (authorMissing && pastGraceWindow)) && scope.includeStoryPhotos) {
                    val hasVisualOrStoryMedia = isStory ||
                        post.imageBase64.isNotBlank() ||
                        !doc.getString("photoUrl").isNullOrBlank() ||
                        !doc.getString("mediaUrl").isNullOrBlank()
                    if (hasVisualOrStoryMedia) {
                        val chunkBytes = if (isStory) {
                            estimateStoryChunksSizeBytes(doc.reference)
                        } else {
                            0L
                        }
                        val payloadBytes = estimateBase64Bytes(post.imageBase64) +
                            estimateBase64Bytes(post.authorPhotoBase64) +
                            chunkBytes +
                            1024L
                        val reason = if (isExpiredStory) {
                            "Expired 24h Story photo & chunks"
                        } else {
                            "Story/post linked to deleted account (${post.authorId.take(8)})"
                        }
                        candidates.add(
                            OrphanedMediaCandidate(
                                category = OrphanedMediaCategory.STORY_PHOTO,
                                sourceLabel = "Firestore Story",
                                pathOrId = "profilePosts/${doc.id}",
                                reason = reason,
                                estimatedBytes = payloadBytes,
                                firestoreDocRef = doc.reference,
                                isStoryWithChunks = isStory
                            )
                        )
                    }
                } else {
                    activePostIds.add(doc.id)
                    collectStringReferences(
                        doc = doc,
                        urlKeys = listOf("mediaUrl", "photoUrl", "imageUrl", "videoUrl"),
                        pathKeys = listOf("storagePath", "mediaStoragePath"),
                        urlsOut = referencedStorageUrls,
                        pathsOut = referencedStoragePaths
                    )
                }
            }

            // 3. Collect active support ticket attachment URLs so we never delete live support photos
            val supportSnap = runCatching { fetchCollectionServerFirst(db, "supportTickets") }
                .getOrDefault(emptyList())
            for (doc in supportSnap) {
                totalScanned++
                doc.getString("staffResponseImageUrl")?.takeIf { it.isNotBlank() }?.let {
                    referencedStorageUrls.add(normalizeUrl(it))
                }
                val replies = doc.get("replies") as? List<*>
                replies?.forEach { entry ->
                    val map = entry as? Map<*, *>
                    val replyUrl = map?.get("imageUrl") as? String
                    if (!replyUrl.isNullOrBlank()) {
                        referencedStorageUrls.add(normalizeUrl(replyUrl))
                    }
                }
            }

            // 4. Scan directThreads for expired/unlinked voice clips AND active storage references
            val threadDocs = runCatching { fetchCollectionServerFirst(db, "directThreads") }
                .getOrDefault(emptyList())
                .take(MAX_DM_THREADS_TO_SCAN)

            for (threadDoc in threadDocs) {
                val thread = runCatching { threadDoc.toObject(DirectThread::class.java) }.getOrNull()
                    ?: continue
                val pinnedIds = buildSet {
                    if (thread.pinnedMessageId.isNotBlank()) add(thread.pinnedMessageId)
                    addAll(thread.pinnedMessageIds)
                }
                val allParticipantsDeleted = activeUserIds.isNotEmpty() &&
                    thread.participantIds.isNotEmpty() &&
                    !thread.voxOfficial &&
                    thread.participantIds.none { activeUserIds.contains(it) }

                val msgDocs = runCatching {
                    threadDoc.reference.collection("messages")
                        .limit(MAX_DM_MESSAGES_PER_THREAD.toLong())
                        .get()
                        .await()
                        .documents
                }.getOrDefault(emptyList())

                for (msgDoc in msgDocs) {
                    totalScanned++
                    val msg = runCatching { msgDoc.toObject(DirectMessage::class.java) }.getOrNull()
                        ?: continue
                    val isPinned = pinnedIds.contains(msgDoc.id)
                    val isExpired = msg.expiresAtMillis > 0L && msg.expiresAtMillis <= nowMs
                    val senderMissing = msg.senderId.isNotBlank() &&
                        activeUserIds.isNotEmpty() &&
                        !activeUserIds.contains(msg.senderId) &&
                        !thread.voxOfficial
                    val createdMs = msg.createdAt?.toDate()?.time ?: 0L
                    val pastGraceWindow = createdMs <= 0L || (nowMs - createdMs) >= UPLOAD_GRACE_WINDOW_MS
                    val hasVoiceClip = msg.hasVoiceNote() ||
                        !msgDoc.getString("audioUrl").isNullOrBlank() ||
                        (msgDoc.getString("storagePath")?.contains("voice", ignoreCase = true) == true)

                    if (scope.includeVoiceClips &&
                        hasVoiceClip &&
                        !msg.isSaved &&
                        !isPinned &&
                        pastGraceWindow &&
                        (isExpired || allParticipantsDeleted || senderMissing)
                    ) {
                        val voiceBytes = estimateBase64Bytes(msg.audioBase64) + 768L
                        val reason = when {
                            isExpired -> "Expired voice clip (${msg.audioDurationSec}s)"
                            allParticipantsDeleted -> "Voice clip in deleted-account thread"
                            else -> "Voice clip from removed account"
                        }
                        candidates.add(
                            OrphanedMediaCandidate(
                                category = OrphanedMediaCategory.VOICE_CLIP,
                                sourceLabel = "Firestore Voice Clip",
                                pathOrId = "directThreads/${threadDoc.id}/messages/${msgDoc.id}",
                                reason = reason,
                                estimatedBytes = voiceBytes,
                                firestoreDocRef = msgDoc.reference
                            )
                        )
                    } else {
                        collectStringReferences(
                            doc = msgDoc,
                            urlKeys = listOf("mediaUrl", "photoUrl", "videoUrl", "audioUrl"),
                            pathKeys = listOf("storagePath", "mediaStoragePath"),
                            urlsOut = referencedStorageUrls,
                            pathsOut = referencedStoragePaths
                        )
                    }
                }
            }

            // 5. Scan Firebase Storage bucket for unreferenced Story photos, Voice clips, and Avatars
            val (storageScanned, storageNote, storageCheckedCount, storageOrphans) =
                scanFirebaseStorageBucket(
                    nowMs = nowMs,
                    scope = scope,
                    activeUserIds = activeUserIds,
                    activePostIds = activePostIds,
                    referencedUrls = referencedStorageUrls,
                    referencedPaths = referencedStoragePaths
                )
            totalScanned += storageCheckedCount
            candidates.addAll(storageOrphans)

            // 6. Execute deletions if live cleanup (dryRun == false)
            var storageDeleted = 0
            var firestoreDeleted = 0
            var failedDeletions = 0
            var reclaimedBytes = 0L

            if (dryRun) {
                reclaimedBytes = candidates.sumOf { it.estimatedBytes }
            } else {
                for (candidate in candidates) {
                    val deletedOk = deleteCandidate(candidate)
                    if (deletedOk) {
                        reclaimedBytes += candidate.estimatedBytes
                        if (candidate.storageRef != null) {
                            storageDeleted++
                        } else if (candidate.firestoreDocRef != null) {
                            firestoreDeleted++
                        }
                    } else {
                        failedDeletions++
                    }
                }
            }

            val storyCount = candidates.count { it.category == OrphanedMediaCategory.STORY_PHOTO }
            val voiceCount = candidates.count { it.category == OrphanedMediaCategory.VOICE_CLIP }
            val avatarCount = candidates.count { it.category == OrphanedMediaCategory.PROFILE_AVATAR }
            val otherCount = candidates.count { it.category == OrphanedMediaCategory.OTHER_MEDIA }
            val totalRemoved = if (dryRun) 0 else (storageDeleted + firestoreDeleted)

            val summary = when {
                candidates.isEmpty() ->
                    "Storage is spotless — 0 orphaned files found across $totalScanned checked records."
                dryRun ->
                    "Audit found ${candidates.size} orphaned item(s) (~${formatBytesCompact(reclaimedBytes)}) ready to clean."
                failedDeletions > 0 ->
                    "Cleaned $totalRemoved of ${candidates.size} orphan(s) (${formatBytesCompact(reclaimedBytes)} freed; $failedDeletions skipped)."
                else ->
                    "Cleaned $totalRemoved orphaned item(s) and freed ${formatBytesCompact(reclaimedBytes)}."
            }

            if (!dryRun && totalRemoved > 0) {
                logCleanupAudit(
                    db = db,
                    actorId = currentUser.uid,
                    actorName = currentUser.displayName?.takeIf { it.isNotBlank() } ?: "Admin",
                    source = source,
                    totalRemoved = totalRemoved,
                    storyCount = storyCount,
                    voiceCount = voiceCount,
                    avatarCount = avatarCount,
                    reclaimedBytes = reclaimedBytes
                )
            }

            OrphanedMediaGcResult(
                executedAtMillis = nowMs,
                source = source,
                dryRun = dryRun,
                totalScannedCount = totalScanned,
                orphanedFoundCount = candidates.size,
                totalRemovedCount = totalRemoved,
                storyPhotosCount = storyCount,
                voiceClipsCount = voiceCount,
                profileAvatarsCount = avatarCount,
                otherMediaCount = otherCount,
                storageFilesDeletedCount = storageDeleted,
                firestoreRecordsCleanedCount = firestoreDeleted,
                bytesReclaimed = reclaimedBytes,
                storageBucketScanned = storageScanned,
                storageBucketNote = storageNote,
                failedDeletionsCount = failedDeletions,
                statusSummary = summary,
                sampleOrphans = candidates.take(6).map { "${it.category.label}: ${it.reason}" }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Orphaned media GC failed", e)
            OrphanedMediaGcResult(
                executedAtMillis = nowMs,
                source = source,
                dryRun = dryRun,
                totalScannedCount = totalScanned,
                statusSummary = "Cleanup check paused: ${e.message?.take(90) ?: "network or permission error"}"
            )
        }
    }

    private suspend fun fetchCollectionServerFirst(
        db: FirebaseFirestore,
        collectionName: String
    ): List<DocumentSnapshot> {
        return try {
            db.collection(collectionName).get(Source.SERVER).await().documents
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            db.collection(collectionName).get().await().documents
        }
    }

    private fun collectStringReferences(
        doc: DocumentSnapshot,
        urlKeys: List<String>,
        pathKeys: List<String>,
        urlsOut: MutableSet<String>,
        pathsOut: MutableSet<String>
    ) {
        urlKeys.forEach { key ->
            val raw = doc.getString(key)?.trim().orEmpty()
            if (raw.startsWith("https://") || raw.startsWith("gs://")) {
                urlsOut.add(normalizeUrl(raw))
                extractStoragePathFromDownloadUrl(raw)?.let { pathsOut.add(it) }
            }
        }
        pathKeys.forEach { key ->
            val raw = doc.getString(key)?.trim()?.trimStart('/').orEmpty()
            if (raw.isNotBlank()) {
                pathsOut.add(raw)
            }
        }
    }

    private suspend fun estimateStoryChunksSizeBytes(postRef: DocumentReference): Long {
        return runCatching {
            val chunks = postRef.collection("storyChunks").get().await().documents
            chunks.sumOf { doc -> estimateBase64Bytes(doc.getString("dataBase64").orEmpty()) + 256L }
        }.getOrDefault(0L)
    }

    private suspend fun deleteCandidate(candidate: OrphanedMediaCandidate): Boolean {
        return try {
            val sRef = candidate.storageRef
            if (sRef != null) {
                sRef.delete().await()
                return true
            }
            val fRef = candidate.firestoreDocRef
            if (fRef != null) {
                if (candidate.isStoryWithChunks) {
                    val chunks = runCatching {
                        fRef.collection("storyChunks").get().await().documents
                    }.getOrDefault(emptyList())
                    chunks.forEach { chunk ->
                        runCatching { chunk.reference.delete().await() }
                    }
                }
                fRef.delete().await()
                return true
            }
            false
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed deleting orphan ${candidate.pathOrId}", e)
            false
        }
    }

    private data class StorageScanOutput(
        val bucketReachable: Boolean,
        val note: String,
        val scannedCount: Int,
        val orphans: List<OrphanedMediaCandidate>
    )

    private suspend fun scanFirebaseStorageBucket(
        nowMs: Long,
        scope: OrphanedMediaScope,
        activeUserIds: Set<String>,
        activePostIds: Set<String>,
        referencedUrls: Set<String>,
        referencedPaths: Set<String>
    ): StorageScanOutput {
        val storage = runCatching { FirebaseStorage.getInstance() }.getOrNull()
            ?: return StorageScanOutput(
                bucketReachable = false,
                note = "Firebase Storage bucket not configured yet (Firestore media still cleaned).",
                scannedCount = 0,
                orphans = emptyList()
            )

        val collectedItems = mutableListOf<StorageReference>()
        val seenPaths = HashSet<String>()
        var anyListingSucceeded = false
        var lastErrorMsg = ""

        suspend fun collectFromPrefix(ref: StorageReference, depth: Int) {
            if (depth > 3 || collectedItems.size >= MAX_STORAGE_ITEMS_PER_SCAN) return
            try {
                val listResult = ref.list(80).await()
                anyListingSucceeded = true
                for (item in listResult.items) {
                    if (collectedItems.size >= MAX_STORAGE_ITEMS_PER_SCAN) break
                    val normPath = item.path.trimStart('/')
                    if (seenPaths.add(normPath)) {
                        collectedItems.add(item)
                    }
                }
                for (prefix in listResult.prefixes) {
                    if (collectedItems.size >= MAX_STORAGE_ITEMS_PER_SCAN) break
                    collectFromPrefix(prefix, depth + 1)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastErrorMsg = e.message?.take(70).orEmpty()
            }
        }

        // Try root listing first; if restricted, probe known media folders directly
        collectFromPrefix(storage.reference, depth = 0)
        if (!anyListingSucceeded) {
            for (folder in KNOWN_STORAGE_PREFIXES) {
                if (collectedItems.size >= MAX_STORAGE_ITEMS_PER_SCAN) break
                collectFromPrefix(storage.reference.child(folder), depth = 1)
            }
        }

        if (!anyListingSucceeded) {
            val friendlyNote = if (lastErrorMsg.contains("does not exist", ignoreCase = true) ||
                lastErrorMsg.contains("404", ignoreCase = true)
            ) {
                "Firebase Storage bucket empty or not initialized yet · Firestore media cleaned."
            } else {
                "Firebase Storage bucket scan skipped (${lastErrorMsg.ifBlank { "check Storage rules" }}) · Firestore media cleaned."
            }
            return StorageScanOutput(
                bucketReachable = false,
                note = friendlyNote,
                scannedCount = 0,
                orphans = emptyList()
            )
        }

        val orphans = mutableListOf<OrphanedMediaCandidate>()
        for (item in collectedItems) {
            val normalizedPath = item.path.trimStart('/')
            val category = classifyStoragePath(normalizedPath)
            val includedByScope = when (category) {
                OrphanedMediaCategory.STORY_PHOTO -> scope.includeStoryPhotos
                OrphanedMediaCategory.VOICE_CLIP -> scope.includeVoiceClips
                OrphanedMediaCategory.PROFILE_AVATAR -> scope.includeProfileAvatars
                OrphanedMediaCategory.OTHER_MEDIA ->
                    scope.includeStoryPhotos || scope.includeVoiceClips || scope.includeProfileAvatars
            }
            if (!includedByScope) continue

            // Fast path: directly referenced by path
            if (referencedPaths.contains(normalizedPath)) continue

            // Check metadata for grace window + file size
            val meta = runCatching { item.metadata.await() }.getOrNull()
            val updatedMs = meta?.updatedTimeMillis ?: 0L
            if (updatedMs > 0L && (nowMs - updatedMs) < UPLOAD_GRACE_WINDOW_MS) {
                continue
            }

            // Check if download URL is referenced by any active document
            val downloadUrl = runCatching { item.downloadUrl.await().toString() }.getOrNull()
            if (!downloadUrl.isNullOrBlank() && referencedUrls.contains(normalizeUrl(downloadUrl))) {
                continue
            }

            // Additional safety checks by path convention (users/{uid}/..., profile_posts/{postId}/...)
            val segments = normalizedPath.split('/')
            if (category == OrphanedMediaCategory.PROFILE_AVATAR && segments.size >= 2) {
                val candidateUid = segments[1].substringBefore('.')
                if (activeUserIds.contains(candidateUid) && normalizedPath.contains("current", ignoreCase = true)) {
                    continue
                }
            }
            if (category == OrphanedMediaCategory.STORY_PHOTO && segments.size >= 2) {
                val candidatePostId = segments[1].substringBefore('.')
                if (activePostIds.contains(candidatePostId)) {
                    continue
                }
            }

            val sizeBytes = meta?.sizeBytes?.takeIf { it > 0L } ?: 24_576L
            orphans.add(
                OrphanedMediaCandidate(
                    category = category,
                    sourceLabel = "Firebase Storage",
                    pathOrId = normalizedPath,
                    reason = "Unlinked storage object ($normalizedPath)",
                    estimatedBytes = sizeBytes,
                    storageRef = item
                )
            )
        }

        val note = "Firebase Storage connected · ${collectedItems.size} file(s) inspected."
        return StorageScanOutput(
            bucketReachable = true,
            note = note,
            scannedCount = collectedItems.size,
            orphans = orphans
        )
    }

    private fun classifyStoragePath(path: String): OrphanedMediaCategory {
        val lower = path.lowercase(Locale.US)
        return when {
            lower.contains("story") || lower.contains("stories") || lower.contains("profile_post") ->
                OrphanedMediaCategory.STORY_PHOTO
            lower.contains("voice") || lower.contains("audio") || lower.contains("ptt") ||
                lower.endsWith(".m4a") || lower.endsWith(".aac") || lower.endsWith(".ogg") ||
                lower.endsWith(".mp3") || lower.endsWith(".wav") ->
                OrphanedMediaCategory.VOICE_CLIP
            lower.contains("avatar") || lower.contains("profile_photo") || lower.startsWith("users/") ->
                OrphanedMediaCategory.PROFILE_AVATAR
            else -> OrphanedMediaCategory.OTHER_MEDIA
        }
    }

    private suspend fun logCleanupAudit(
        db: FirebaseFirestore,
        actorId: String,
        actorName: String,
        source: String,
        totalRemoved: Int,
        storyCount: Int,
        voiceCount: Int,
        avatarCount: Int,
        reclaimedBytes: Long
    ) {
        runCatching {
            val nowMs = System.currentTimeMillis()
            val detail = "$source GC freed ${formatBytesCompact(reclaimedBytes)} " +
                "(Stories: $storyCount, Voice: $voiceCount, Avatars: $avatarCount)"
            db.collection("staffActionLogs").document().set(
                mapOf(
                    "category" to StaffAuditCategory.OTHER.name,
                    "actionType" to "STORAGE_GARBAGE_COLLECT",
                    "actionLabel" to "Orphaned Media Cleanup ($totalRemoved removed)".take(80),
                    "actorId" to actorId.take(128),
                    "actorName" to actorName.take(40),
                    "actorTier" to StaffTier.ADMIN.name,
                    "targetUserId" to "",
                    "targetName" to "Firebase Storage",
                    "roomId" to "",
                    "roomTitle" to "",
                    "durationLabel" to formatBytesCompact(reclaimedBytes).take(40),
                    "reason" to detail.take(300),
                    "createdAtMillis" to nowMs,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    private fun normalizeUrl(url: String): String =
        url.trim().substringBefore("&token=")

    private fun extractStoragePathFromDownloadUrl(url: String): String? {
        val marker = "/o/"
        val idx = url.indexOf(marker)
        if (idx < 0) return null
        val encoded = url.substring(idx + marker.length).substringBefore('?')
        if (encoded.isBlank()) return null
        return runCatching { java.net.URLDecoder.decode(encoded, "UTF-8").trimStart('/') }.getOrNull()
    }

    private fun estimateBase64Bytes(base64: String): Long {
        val len = base64.length
        if (len <= 0) return 0L
        return (len * 3L) / 4L
    }

    fun formatBytesCompact(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe >= 1024L * 1024L * 1024L ->
                String.format(Locale.US, "%.2f GB", safe / (1024.0 * 1024.0 * 1024.0))
            safe >= 1024L * 1024L ->
                String.format(Locale.US, "%.2f MB", safe / (1024.0 * 1024.0))
            safe >= 1024L ->
                String.format(Locale.US, "%.1f KB", safe / 1024.0)
            else -> "$safe B"
        }
    }
}
