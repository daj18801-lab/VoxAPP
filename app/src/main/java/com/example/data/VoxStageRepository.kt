package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.security.MessageSpamTracker
import com.example.security.PriorityChirpAttemptResult
import com.example.security.PriorityChirpRateLimiter
import com.example.security.PriorityChirpWarningNotice
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Lightweight user-scoped in-memory cache of DM threads and their latest message lists.
 * Eliminates loading spinners when opening a DM while the real-time Firestore listener
 * seamlessly syncs any new updates in the background.
 */
object DirectChatFastCache {
    private const val MAX_CACHED_THREADS = 35
    private val threadsByKey = ConcurrentHashMap<String, DirectThread>()
    private val messagesByKey = ConcurrentHashMap<String, List<DirectMessage>>()
    private val messageAccessOrder = ConcurrentHashMap<String, Long>()

    private fun key(uid: String, threadId: String): String = "$uid:$threadId"

    fun putThreads(uid: String, threads: List<DirectThread>) {
        if (uid.isBlank()) return
        threads.forEach { thread ->
            if (thread.id.isNotBlank()) {
                threadsByKey[key(uid, thread.id)] = thread
            }
        }
    }

    fun putThread(uid: String, thread: DirectThread) {
        if (uid.isBlank() || thread.id.isBlank()) return
        threadsByKey[key(uid, thread.id)] = thread
    }

    fun getThread(uid: String, threadId: String): DirectThread? {
        if (uid.isBlank() || threadId.isBlank()) return null
        return threadsByKey[key(uid, threadId)]
    }

    fun removeThread(uid: String, threadId: String) {
        if (uid.isBlank() || threadId.isBlank()) return
        threadsByKey.remove(key(uid, threadId))
    }

    fun putMessages(uid: String, threadId: String, messages: List<DirectMessage>) {
        if (uid.isBlank() || threadId.isBlank()) return
        val k = key(uid, threadId)
        messagesByKey[k] = messages
        messageAccessOrder[k] = System.currentTimeMillis()
        if (messagesByKey.size > MAX_CACHED_THREADS) {
            val oldest = messageAccessOrder.entries
                .sortedBy { it.value }
                .take(messagesByKey.size - MAX_CACHED_THREADS)
            oldest.forEach { (oldKey, _) ->
                messagesByKey.remove(oldKey)
                messageAccessOrder.remove(oldKey)
            }
        }
    }

    fun getMessages(uid: String, threadId: String): List<DirectMessage>? {
        if (uid.isBlank() || threadId.isBlank()) return null
        val k = key(uid, threadId)
        val cached = messagesByKey[k] ?: return null
        messageAccessOrder[k] = System.currentTimeMillis()
        return cached
    }

    fun hasMessages(uid: String, threadId: String): Boolean =
        uid.isNotBlank() && threadId.isNotBlank() && messagesByKey.containsKey(key(uid, threadId))
}

class VoxStageRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    )

    private val recordedProfileViewCounts = ConcurrentHashMap<String, Long>()
    private val recordedPostViewIds = ConcurrentHashMap.newKeySet<String>()
    private val recordedReelViewIds = ConcurrentHashMap.newKeySet<String>()

    companion object {
        private const val TAG = "VoxStageRepository"
        const val BOOTSTRAPPED_ADMIN_EMAIL = "daj18801@gmail.com"
        const val DIRECT_TYPING_TTL_MS = 8_000L

        /**
         * Stable cross-user key for shared VOX Official mass-message reactions.
         * Modern VOX mass messages share a deterministic `vox_*` document ID across every user's
         * `directThreads/vox_official_<uid>` copy; legacy messages fall back to a deterministic
         * hash of sender + text so everyone's reactions still unify.
         */
        fun voxOfficialReactionKey(message: DirectMessage): String {
            val rawId = message.id.trim()
            if (rawId.startsWith("vox_") && rawId.length <= 128) {
                return rawId
            }
            val seed = "${message.senderId.trim()}|${message.text.trim()}"
            val digest = java.security.MessageDigest.getInstance("SHA-256")
                .digest(seed.toByteArray(Charsets.UTF_8))
            val hex = digest.joinToString("") { "%02x".format(it) }.take(32)
            return "legacy_$hex"
        }
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T : Any> com.google.firebase.firestore.QuerySnapshot.safeToObjects(
        clazz: Class<T>,
        behavior: DocumentSnapshot.ServerTimestampBehavior = DocumentSnapshot.ServerTimestampBehavior.NONE
    ): List<T> = documents.mapNotNull { doc ->
        runCatching { doc.toObject(clazz, behavior) }
            .onFailure { err ->
                android.util.Log.w("VoxStageRepository", "Skipping malformed ${clazz.simpleName} doc=${doc.id}", err)
            }
            .getOrNull()
    }

    private fun <T : Any> DocumentSnapshot.safeToObject(
        clazz: Class<T>,
        behavior: DocumentSnapshot.ServerTimestampBehavior = DocumentSnapshot.ServerTimestampBehavior.NONE
    ): T? = runCatching { toObject(clazz, behavior) }
        .onFailure { err ->
            android.util.Log.w("VoxStageRepository", "Skipping malformed ${clazz.simpleName} doc=$id", err)
        }
        .getOrNull()

    fun isBootstrappedAdmin(email: String?, emailVerified: Boolean): Boolean =
        emailVerified && email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)

    fun isCurrentUserAppOwner(): Boolean {
        val user = auth.currentUser ?: return false
        return isBootstrappedAdmin(user.email, user.isEmailVerified)
    }

    suspend fun isCurrentUserAdmin(): Boolean {
        if (isCurrentUserAppOwner()) return true
        val uid = auth.currentUser?.uid ?: return false
        return resolveRealStaffTier(uid) == StaffTier.ADMIN
    }

    suspend fun isTargetAppOwner(targetUserId: String): Boolean {
        if (targetUserId.isBlank()) return false
        val snap = runCatching {
            db.collection("staffRoles").document(targetUserId).get().await()
        }.getOrNull()
        return snap?.exists() == true &&
            snap.getString("email").equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
    }

    private suspend fun resolveAppOwnerUid(): String? {
        val snap = runCatching {
            db.collection("staffRoles")
                .whereEqualTo("email", BOOTSTRAPPED_ADMIN_EMAIL)
                .limit(1)
                .get()
                .await()
        }.getOrNull()
        return snap?.documents?.firstOrNull()?.id
    }

    /**
     * Notifies the App Owner via both an urgent direct UserAlert (pops up immediately + OS push)
     * and a permanent OWNER_PROTECTION_ALERT in adminNotifications whenever another Admin or
     * Support Staff member attempts to remove the App Owner as admin or edit/restrict their account.
     */
    suspend fun notifyAppOwnerOfTamperAttempt(
        ownerUserId: String,
        attemptedAction: String,
        actorName: String = "",
        actorTier: StaffTier? = null,
        details: String = ""
    ) {
        val actorUid = auth.currentUser?.uid ?: return
        if (isCurrentUserAppOwner() || ownerUserId.isBlank() || ownerUserId == actorUid) return

        val resolvedTier = when {
            actorTier == StaffTier.ADMIN || actorTier == StaffTier.SUPPORT -> actorTier
            else -> resolveRealStaffTier(actorUid).let {
                if (it == StaffTier.ADMIN || it == StaffTier.SUPPORT) it else StaffTier.SUPPORT
            }
        }
        val safeActor = actorName.trim()
            .ifBlank { auth.currentUser?.displayName?.trim().orEmpty() }
            .ifBlank { "Staff Member" }
            .take(40)
        val roleLabel = if (resolvedTier == StaffTier.ADMIN) "App Admin" else "Support Staff"
        val cleanAction = attemptedAction.trim().ifBlank { "modify the App Owner account" }.take(120)
        val cleanDetails = details.trim().take(180)
        val alertTitle = "App Owner Protection Alert"
        val alertMessage = buildString {
            append("$safeActor ($roleLabel) tried to $cleanAction. The action was blocked.")
            if (cleanDetails.isNotBlank()) {
                append(" ($cleanDetails)")
            }
        }.take(500)

        // 1. Permanent Owner Protection Alert in adminNotifications (only App Owner can mark read or delete)
        runCatching {
            db.collection("adminNotifications").document().set(
                mapOf(
                    "type" to AdminNotificationType.OWNER_PROTECTION_ALERT.name,
                    "title" to alertTitle,
                    "message" to alertMessage,
                    "createdById" to actorUid,
                    "createdByName" to safeActor,
                    "targetUserId" to ownerUserId,
                    "targetName" to "App Owner",
                    "referenceId" to cleanAction,
                    "countValue" to 1,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        // 2. Urgent real-time UserAlert directly to the App Owner (triggers instant popup + system notification)
        runCatching {
            sendUserAlert(
                targetUserId = ownerUserId,
                targetName = "App Owner",
                senderName = safeActor,
                senderTier = resolvedTier,
                roomId = "",
                title = alertTitle,
                message = alertMessage,
                severity = AlertSeverity.URGENT
            )
        }
    }

    /**
     * Checks whether [targetUserId] is the protected App Owner when the caller is not the App Owner.
     * If so, blocks the action and notifies the App Owner immediately.
     */
    suspend fun guardAppOwnerProtection(
        targetUserId: String,
        attemptedAction: String,
        actorName: String = "",
        actorTier: StaffTier? = null,
        details: String = ""
    ): Result<Unit>? {
        if (targetUserId.isBlank() || isCurrentUserAppOwner()) return null
        if (!isTargetAppOwner(targetUserId)) return null
        notifyAppOwnerOfTamperAttempt(
            ownerUserId = targetUserId,
            attemptedAction = attemptedAction,
            actorName = actorName,
            actorTier = actorTier,
            details = details
        )
        return Result.failure(
            SecurityException("Protected: The App Owner cannot be removed as admin or edited. The App Owner has been notified.")
        )
    }

    suspend fun reportAttemptToModifyAppOwner(
        ownerUserId: String,
        attemptedAction: String,
        actorName: String,
        actorTier: StaffTier,
        details: String = ""
    ) {
        if (isCurrentUserAppOwner()) return
        val resolvedOwnerId = ownerUserId.ifBlank { resolveAppOwnerUid().orEmpty() }
        if (resolvedOwnerId.isBlank()) return
        notifyAppOwnerOfTamperAttempt(
            ownerUserId = resolvedOwnerId,
            attemptedAction = attemptedAction,
            actorName = actorName,
            actorTier = actorTier,
            details = details
        )
    }

    // --- STAFF ROLES, INVITES & CAPABILITIES ---

    suspend fun ensureStaffRoleOnSignIn(
        displayName: String,
        email: String,
        emailVerified: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val cleanEmail = email.trim().lowercase()
        val safeName = displayName.trim().ifBlank { "Staff Member" }.take(40)
        return try {
            val roleRef = db.collection("staffRoles").document(uid)
            val existingRole = roleRef.get().await()

            if (isBootstrappedAdmin(cleanEmail, emailVerified)) {
                if (!existingRole.exists()) {
                    roleRef.set(
                        mapOf(
                            "userId" to uid,
                            "email" to cleanEmail,
                            "displayName" to safeName,
                            "staffTier" to StaffTier.ADMIN.name,
                            "canEnterInvisible" to true,
                            "addedByUid" to uid,
                            "addedByName" to safeName,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    val existingEmail = existingRole.getString("email").orEmpty()
                    val existingTier = existingRole.getString("staffTier").orEmpty()
                    if (!existingEmail.equals(cleanEmail, ignoreCase = true) || existingTier != StaffTier.ADMIN.name) {
                        roleRef.update(
                            mapOf(
                                "email" to cleanEmail,
                                "displayName" to existingRole.getString("displayName").orEmpty().ifBlank { safeName },
                                "staffTier" to StaffTier.ADMIN.name,
                                "canEnterInvisible" to true,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
                return Result.success(Unit)
            }

            if (!existingRole.exists() && emailVerified && cleanEmail.isNotBlank()) {
                val inviteQuery = db.collection("staffInvites")
                    .whereEqualTo("email", cleanEmail)
                    .get()
                    .await()
                val inviteDoc = inviteQuery.documents.firstOrNull()
                if (inviteDoc != null && inviteDoc.exists()) {
                    val invitedTier = StaffTier.fromRaw(inviteDoc.getString("staffTier"))
                    val resolvedTier = if (invitedTier == StaffTier.ADMIN) StaffTier.ADMIN else StaffTier.SUPPORT
                    val allowInvisible = resolvedTier == StaffTier.ADMIN || inviteDoc.getBoolean("canEnterInvisible") == true
                    val addedByUid = inviteDoc.getString("addedByUid").orEmpty().ifBlank { uid }
                    val addedByName = inviteDoc.getString("addedByName").orEmpty().ifBlank { "Administrator" }
                    roleRef.set(
                        mapOf(
                            "userId" to uid,
                            "email" to cleanEmail,
                            "displayName" to safeName,
                            "staffTier" to resolvedTier.name,
                            "canEnterInvisible" to allowInvisible,
                            "addedByUid" to addedByUid,
                            "addedByName" to addedByName,
                            "inviteId" to inviteDoc.id,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "staffRoles/$uid")
            Result.failure(e)
        }
    }

    fun observeMyStaffCapabilities(
        userId: String,
        email: String,
        emailVerified: Boolean
    ): Flow<StaffCapabilities> = flow {
        val defaultCapabilities = if (isBootstrappedAdmin(email, emailVerified)) {
            StaffCapabilities(tier = StaffTier.ADMIN, canEnterInvisible = true)
        } else {
            StaffCapabilities(tier = StaffTier.USER, canEnterInvisible = false)
        }
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            emit(defaultCapabilities)
            return@flow
        }
        if (isBootstrappedAdmin(email, emailVerified)) {
            emit(StaffCapabilities(tier = StaffTier.ADMIN, canEnterInvisible = true))
        }
        val path = "staffRoles/$userId"
        emitAll(
            db.collection("staffRoles").document(userId)
                .snapshots()
                .map { snap ->
                    if (isBootstrappedAdmin(email, emailVerified)) {
                        StaffCapabilities(tier = StaffTier.ADMIN, canEnterInvisible = true)
                    } else if (snap.exists()) {
                        val role = snap.safeToObject(
                            StaffRole::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                        val tier = role?.tierEnum() ?: StaffTier.USER
                        StaffCapabilities(
                            tier = tier,
                            canEnterInvisible = tier == StaffTier.ADMIN || (role?.canEnterInvisible == true)
                        )
                    } else {
                        StaffCapabilities(tier = StaffTier.USER, canEnterInvisible = false)
                    }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.GET, path)
                    }
                    emit(
                        if (isBootstrappedAdmin(email, emailVerified)) {
                            StaffCapabilities(StaffTier.ADMIN, true)
                        } else {
                            StaffCapabilities(StaffTier.USER, false)
                        }
                    )
                }
        )
    }

    fun observeAllStaffRoles(): Flow<List<StaffRole>> = flow {
        val uid = requireUserId()
        val path = "staffRoles"
        emitAll(
            db.collection("staffRoles")
                .snapshots()
                .map { snap ->
                    snap.safeToObjects(
                        StaffRole::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<StaffRole> { if (it.tierEnum() == StaffTier.ADMIN) 0 else 1 }
                            .thenBy { it.displayName.lowercase() }
                    )
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllStaffInvites(): Flow<List<StaffInvite>> = flow {
        val uid = requireUserId()
        val path = "staffInvites"
        emitAll(
            db.collection("staffInvites")
                .snapshots()
                .map { snap ->
                    snap.safeToObjects(
                        StaffInvite::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addStaffInviteByEmail(
        email: String,
        displayName: String,
        staffTier: StaffTier,
        canEnterInvisible: Boolean,
        adminName: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanEmail = email.trim().lowercase()
        val cleanName = displayName.trim().ifBlank { cleanEmail.substringBefore("@") }.take(40)
        val docId = cleanEmail.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        val resolvedTier = if (staffTier == StaffTier.ADMIN) StaffTier.ADMIN else StaffTier.SUPPORT
        val path = "staffInvites/$docId"
        return try {
            require(cleanEmail.contains("@") && cleanEmail.length in 3..120) {
                "Enter a valid Google email address."
            }
            require(docId.isNotEmpty()) { "Invalid email format." }
            if (!isCurrentUserAppOwner() && cleanEmail.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)) {
                resolveAppOwnerUid()?.let { ownerUid ->
                    notifyAppOwnerOfTamperAttempt(
                        ownerUserId = ownerUid,
                        attemptedAction = "change App Owner role via staff invite (${resolvedTier.name})",
                        actorName = adminName,
                        actorTier = StaffTier.ADMIN
                    )
                }
                return Result.failure(
                    SecurityException("Protected: The App Owner's Admin role cannot be modified. The App Owner has been notified.")
                )
            }

            db.collection("staffInvites").document(docId).set(
                mapOf(
                    "email" to cleanEmail,
                    "displayName" to cleanName,
                    "staffTier" to resolvedTier.name,
                    "canEnterInvisible" to (resolvedTier == StaffTier.ADMIN || canEnterInvisible),
                    "addedByUid" to uid,
                    "addedByName" to adminName.trim().ifBlank { "Administrator" }.take(40),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSupportInviteInvisible(inviteId: String, canEnterInvisible: Boolean): Result<Unit> {
        val path = "staffInvites/$inviteId"
        return try {
            requireUserId()
            db.collection("staffInvites").document(inviteId).update(
                mapOf("canEnterInvisible" to canEnterInvisible)
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeSupportInvite(inviteId: String): Result<Unit> {
        val path = "staffInvites/$inviteId"
        return try {
            requireUserId()
            db.collection("staffInvites").document(inviteId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun setUserStaffRole(
        targetUserId: String,
        targetName: String,
        targetEmail: String,
        tier: StaffTier,
        canEnterInvisible: Boolean,
        adminName: String,
        roomId: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "staffRoles/$targetUserId"
        return try {
            require(targetUserId.isNotBlank()) { "Target user ID required." }
            guardAppOwnerProtection(
                targetUserId = targetUserId,
                attemptedAction = when (tier) {
                    StaffTier.USER -> "remove the App Owner as Admin"
                    StaffTier.SUPPORT -> "demote the App Owner to Support Staff"
                    StaffTier.ADMIN -> "modify the App Owner's Admin role"
                },
                actorName = adminName,
                actorTier = StaffTier.ADMIN
            )?.let { return it }
            val roleRef = db.collection("staffRoles").document(targetUserId)

            if (tier == StaffTier.USER) {
                roleRef.delete().await()
            } else {
                val existing = roleRef.get().await()
                if (existing.exists()) {
                    roleRef.update(
                        mapOf(
                            "displayName" to targetName.trim().ifBlank { "Support" }.take(40),
                            "email" to targetEmail.trim().lowercase().take(120),
                            "staffTier" to tier.name,
                            "canEnterInvisible" to (tier == StaffTier.ADMIN || canEnterInvisible),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    roleRef.set(
                        mapOf(
                            "userId" to targetUserId,
                            "email" to targetEmail.trim().lowercase().take(120),
                            "displayName" to targetName.trim().ifBlank { "Support" }.take(40),
                            "staffTier" to tier.name,
                            "canEnterInvisible" to (tier == StaffTier.ADMIN || canEnterInvisible),
                            "addedByUid" to uid,
                            "addedByName" to adminName.trim().ifBlank { "Administrator" }.take(40),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            val dirRef = db.collection("userDirectory").document(targetUserId)
            if (dirRef.get().await().exists()) {
                dirRef.update(
                    mapOf(
                        "staffTier" to tier.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (!roomId.isNullOrBlank()) {
                val participantRef = db.collection("rooms").document(roomId)
                    .collection("participants").document(targetUserId)
                if (participantRef.get().await().exists()) {
                    participantRef.update(
                        mapOf(
                            "staffTier" to tier.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                writeModLog(
                    roomId = roomId,
                    actorId = uid,
                    actorName = adminName,
                    targetUserId = targetUserId,
                    targetName = targetName,
                    actionType = ModActionType.STAFF_ROLE,
                    reason = when (tier) {
                        StaffTier.ADMIN -> "Promoted to App Administrator"
                        StaffTier.SUPPORT -> "Added as Support Staff (Invisible: ${if (canEnterInvisible) "Allowed" else "Off"})"
                        StaffTier.USER -> "Removed staff role"
                    }
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSupportInvisiblePermission(
        targetUserId: String,
        canEnterInvisible: Boolean
    ): Result<Unit> {
        val path = "staffRoles/$targetUserId"
        return try {
            requireUserId()
            guardAppOwnerProtection(
                targetUserId = targetUserId,
                attemptedAction = "change the App Owner's invisible room permission",
                actorTier = StaffTier.ADMIN
            )?.let { return it }
            db.collection("staffRoles").document(targetUserId).update(
                mapOf(
                    "canEnterInvisible" to canEnterInvisible,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- USER ALERTS (SEND, EDIT, DELETE, ACKNOWLEDGE) ---

    fun observeMyUnreadAlerts(userId: String): Flow<List<UserAlert>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Cross-user alert observation denied." }
        val path = "userAlerts"
        emitAll(
            db.collection("userAlerts")
                .whereEqualTo("targetUserId", userId)
                .snapshots()
                .map { snap ->
                    snap.safeToObjects(
                        UserAlert::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                        .filter { !it.acknowledged }
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllAlertsForAdmin(): Flow<List<UserAlert>> = flow {
        val uid = requireUserId()
        val path = "userAlerts"
        emitAll(
            db.collection("userAlerts")
                .snapshots()
                .map { snap ->
                    snap.safeToObjects(
                        UserAlert::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendUserAlert(
        targetUserId: String,
        targetName: String,
        senderName: String,
        senderTier: StaffTier,
        roomId: String,
        title: String,
        message: String,
        severity: AlertSeverity
    ): Result<Unit> {
        var path = "userAlerts"
        return try {
            val uid = requireUserId()
            require(senderTier.isStaff()) { "Only Admin or Support staff can send alerts." }
            val cleanTitle = title.trim().take(60)
            val cleanMsg = message.trim().take(300)
            require(cleanTitle.isNotEmpty() && cleanMsg.isNotEmpty()) { "Alert title and message are required." }

            val docRef = db.collection("userAlerts").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "targetUserId" to targetUserId.take(128),
                    "targetName" to targetName.trim().ifBlank { "Member" }.take(40),
                    "senderId" to uid,
                    "senderName" to senderName.trim().ifBlank { senderTier.label }.take(40),
                    "senderTier" to senderTier.name,
                    "roomId" to roomId.take(128),
                    "title" to cleanTitle,
                    "message" to cleanMsg,
                    "severity" to severity.name,
                    "acknowledged" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (roomId.isNotBlank()) {
                writeModLog(
                    roomId = roomId,
                    actorId = uid,
                    actorName = senderName,
                    targetUserId = targetUserId,
                    targetName = targetName,
                    actionType = ModActionType.SEND_ALERT,
                    reason = "${severity.label}:$cleanTitle"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminEditAlert(
        alertId: String,
        title: String,
        message: String,
        severity: AlertSeverity,
        reopenForUser: Boolean
    ): Result<Unit> {
        val path = "userAlerts/$alertId"
        return try {
            requireUserId()
            val cleanTitle = title.trim().take(60)
            val cleanMessage = message.trim().take(300)
            require(cleanTitle.isNotEmpty() && cleanMessage.isNotEmpty()) {
                "Alert title and message cannot be empty."
            }
            val updates = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "message" to cleanMessage,
                "severity" to severity.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (reopenForUser) {
                updates["acknowledged"] = false
            }
            db.collection("userAlerts").document(alertId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteAlert(alertId: String): Result<Unit> {
        val path = "userAlerts/$alertId"
        return try {
            requireUserId()
            db.collection("userAlerts").document(alertId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun acknowledgeAlert(alertId: String): Result<Unit> {
        val path = "userAlerts/$alertId"
        return try {
            requireUserId()
            db.collection("userAlerts").document(alertId).update(
                mapOf(
                    "acknowledged" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- USER PROFILE & ADMIN USER DIRECTORY / RESTRICTIONS / SUSPENSIONS ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Cross-user profile observation denied." }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.safeToObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllUsersForAdmin(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.safeToObjects(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.displayName.lowercase() }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun fetchUserProfileForStaff(targetUserId: String): Result<UserProfile?> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            val snap = db.collection("users").document(targetUserId).get().await()
            Result.success(
                if (snap.exists()) {
                    snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun fetchProfilePostById(postId: String): Result<ProfilePost?> {
        if (postId.isBlank()) return Result.success(null)
        val path = "profilePosts/$postId"
        return try {
            val snap = db.collection("profilePosts").document(postId).get().await()
            val post = if (snap.exists()) {
                snap.toObject(ProfilePost::class.java)?.let { parsed ->
                    if (parsed.id.isBlank()) parsed.copy(id = snap.id) else parsed
                }
            } else {
                null
            }
            Result.success(post)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun ensureUserProfile(
        displayName: String,
        emailPrefix: String,
        staffTier: StaffTier = StaffTier.USER,
        acceptedPolicyVersion: String = ""
    ): Result<Boolean> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            val isNewlyCreatedUser = !snapshot.exists()
            val resolvedName: String
            val resolvedHandle: String
            val resolvedBio: String
            val resolvedColor: String
            val resolvedPhoto: String
            val resolvedDmPolicy: DmPolicy
            val cleanPolicyVersion = acceptedPolicyVersion.trim().take(24)
            if (!snapshot.exists()) {
                val safeName = UsernamePolicy.sanitizeForNewUser(displayName, fallback = "VoxUser")
                val rawHandle = emailPrefix.lowercase()
                    .replace(Regex("[^a-z0-9_\\-]"), "")
                    .ifBlank { "vox_${uid.take(6).lowercase()}" }
                    .take(24)
                val safeHandle = if (rawHandle.length < 2) "vox_user" else rawHandle
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "handle" to safeHandle,
                    "bio" to "Live on VOX",
                    "avatarColorHex" to "#0088FF",
                    "photoBase64" to "",
                    "pushToTalkPreferred" to true,
                    "darkThemePreferred" to false,
                    "nightModeEnabled" to false,
                    "invisibleModePreferred" to false,
                    "globallyBanned" to false,
                    "disableCreateRoom" to false,
                    "disableEnterRoom" to false,
                    "disableMic" to false,
                    "disableVideo" to false,
                    "suspendedUntilMillis" to 0L,
                    "suspensionReason" to "",
                    "pointsBalance" to 0L,
                    "creatorEarningsCents" to 0L,
                    "totalSpentCents" to 0L,
                    "dmPolicy" to DmPolicy.OPEN.name,
                    "adultVerified" to false,
                    "birthYear" to 0L,
                    "sex" to UserSex.UNSPECIFIED.name,
                    "age" to 0L,
                    "totalTimeSpentSec" to 0L,
                    "appearanceStatus" to PresenceStatus.ONLINE.name,
                    "blockedUserIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanPolicyVersion.isNotBlank()) {
                    payload["acceptedPolicyVersion"] = cleanPolicyVersion
                    payload["acceptedPolicyAt"] = FieldValue.serverTimestamp()
                }
                docRef.set(payload).await()
                resolvedName = safeName
                resolvedHandle = safeHandle
                resolvedBio = "Live on VOX"
                resolvedColor = "#0088FF"
                resolvedPhoto = ""
                resolvedDmPolicy = DmPolicy.OPEN
            } else {
                resolvedName = snapshot.getString("displayName").orEmpty().ifBlank { displayName.trim().ifBlank { "Studio Host" } }.take(40)
                resolvedHandle = snapshot.getString("handle").orEmpty().ifBlank { "vox_user" }.take(30)
                resolvedBio = snapshot.getString("bio").orEmpty().take(200)
                resolvedColor = snapshot.getString("avatarColorHex").orEmpty().ifBlank { "#0088FF" }
                resolvedPhoto = snapshot.getString("photoBase64").orEmpty()
                resolvedDmPolicy = DmPolicy.fromRaw(snapshot.getString("dmPolicy"))
                val existingPolicyVersion = snapshot.getString("acceptedPolicyVersion").orEmpty()
                if (cleanPolicyVersion.isNotBlank() && existingPolicyVersion != cleanPolicyVersion) {
                    runCatching {
                        docRef.update(
                            mapOf(
                                "acceptedPolicyVersion" to cleanPolicyVersion,
                                "acceptedPolicyAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }.onFailure { err ->
                        Log.w(TAG, "ensureUserProfile policy acceptance update failed safely", err)
                    }
                }
            }
            val resolvedSex = if (snapshot.exists()) {
                UserSex.fromRaw(snapshot.getString("sex"))
            } else {
                UserSex.UNSPECIFIED
            }
            val resolvedAge = if (snapshot.exists()) {
                val explicitAge = (snapshot.get("age") as? Number)?.toLong() ?: 0L
                if (explicitAge in 13L..120L) {
                    explicitAge
                } else {
                    val bYear = (snapshot.get("birthYear") as? Number)?.toLong() ?: 0L
                    if (bYear >= 1900L) {
                        val currYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
                        (currYear - bYear).takeIf { it in 13L..120L } ?: 0L
                    } else 0L
                }
            } else 0L
            val resolvedAppearance = if (snapshot.exists()) {
                PresenceStatus.fromRaw(snapshot.getString("appearanceStatus"))
            } else {
                PresenceStatus.ONLINE
            }
            val resolvedTimeSpent = if (snapshot.exists()) {
                (snapshot.get("totalTimeSpentSec") as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
            } else 0L
            val resolvedProLifetime = if (snapshot.exists()) {
                snapshot.getBoolean("proLifetime") == true
            } else false
            val resolvedPriorityChirpOptIn = if (snapshot.exists()) {
                snapshot.getBoolean("priorityChirpOptIn") == true
            } else false
            runCatching {
                syncUserDirectoryEntry(
                    userId = uid,
                    displayName = resolvedName,
                    handle = resolvedHandle,
                    bio = resolvedBio,
                    avatarColorHex = resolvedColor,
                    photoBase64 = resolvedPhoto,
                    staffTier = staffTier,
                    dmPolicy = resolvedDmPolicy,
                    sex = resolvedSex,
                    age = resolvedAge,
                    appearanceStatus = resolvedAppearance,
                    totalTimeSpentSec = resolvedTimeSpent,
                    proLifetime = resolvedProLifetime,
                    priorityChirpOptIn = resolvedPriorityChirpOptIn
                )
            }.onFailure { err ->
                Log.w(TAG, "ensureUserProfile directory sync failed safely", err)
            }
            Result.success(isNewlyCreatedUser)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptLegalPolicies(
        policyVersion: String = com.example.ui.components.LegalPolicyConfig.CURRENT_POLICY_VERSION
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanVersion = policyVersion.trim().take(24)
        if (cleanVersion.isBlank()) {
            return Result.failure(IllegalArgumentException("Policy version cannot be blank"))
        }
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "acceptedPolicyVersion" to cleanVersion,
                        "acceptedPolicyAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncUserDirectoryEntry(
        userId: String,
        displayName: String,
        handle: String,
        bio: String = "",
        avatarColorHex: String,
        photoBase64: String = "",
        staffTier: StaffTier,
        dmPolicy: DmPolicy? = null,
        sex: UserSex? = null,
        age: Long? = null,
        appearanceStatus: PresenceStatus? = null,
        totalTimeSpentSec: Long? = null,
        proMember: Boolean? = null,
        proExpiresAtMillis: Long? = null,
        proLifetime: Boolean? = null,
        proTier: ProTier? = null,
        priorityChirpOptIn: Boolean? = null,
        profileBoostedUntilMillis: Long? = null,
        spotlightFrameUntilMillis: Long? = null,
        spotlightFrameColorHex: String? = null,
        referralCode: String? = null,
        storyFriendsOnly: Boolean? = null
    ) {
        val safeName = displayName.trim().ifBlank { "Member" }.take(40)
        val safeHandle = handle.trim().replace(" ", "_").ifBlank { "vox_user" }.take(30)
        val safeBio = bio.trim().take(200)
        val safeColor = if (Regex("^#[0-9A-Fa-f]{6}$").matches(avatarColorHex)) avatarColorHex else "#0088FF"
        val safePhoto = if (photoBase64.length <= 140_000) photoBase64 else ""
        runCatching {
            val ref = db.collection("userDirectory").document(userId)
            val existing = ref.get().await()
            val existingPostCount = (existing.get("postCount") as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
            val existingProfileViewCount = (existing.get("profileViewCount") as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
            val effectivePolicy = dmPolicy ?: DmPolicy.fromRaw(existing.getString("dmPolicy"))
            val effectiveSex = sex ?: UserSex.fromRaw(existing.getString("sex"))
            val rawExistingAge = (existing.get("age") as? Number)?.toLong() ?: 0L
            val candidateAge = age ?: rawExistingAge
            val effectiveAge = if (candidateAge in 13L..120L) candidateAge else 0L
            val effectiveAppearance = appearanceStatus ?: PresenceStatus.fromRaw(existing.getString("appearanceStatus"))
            val existingTime = (existing.get("totalTimeSpentSec") as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
            val effectiveTimeSpent = maxOf(existingTime, (totalTimeSpentSec ?: existingTime).coerceAtLeast(0L))
            val existingProMember = existing.getBoolean("proMember") == true
            val existingProExpiry = (existing.get("proExpiresAtMillis") as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
            val existingProLifetime = existing.getBoolean("proLifetime") == true
            val existingProTier = ProTier.fromRaw(existing.getString("proTier"))
            val existingPriorityChirpOptIn = existing.getBoolean("priorityChirpOptIn") == true
            val effectiveProLifetime = proLifetime ?: existingProLifetime
            val effectiveProMember = (proMember ?: existingProMember) || effectiveProLifetime
            val effectiveProExpiry = (proExpiresAtMillis ?: existingProExpiry).coerceAtLeast(0L)
            val nowMs = System.currentTimeMillis()
            val hasActivePro = effectiveProLifetime || (effectiveProMember && effectiveProExpiry > nowMs)
            val effectiveProTier = when {
                !hasActivePro -> ProTier.FREE
                proTier != null && proTier != ProTier.FREE -> proTier
                existingProTier != ProTier.FREE -> existingProTier
                else -> ProTier.PRO
            }
            val effectivePriorityChirpOptIn = priorityChirpOptIn ?: existingPriorityChirpOptIn
            val existingProfileBoost = (existing.get("profileBoostedUntilMillis") as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
            val effectiveProfileBoost = (profileBoostedUntilMillis ?: existingProfileBoost).coerceAtLeast(0L)
            val existingSpotlightUntil = (existing.get("spotlightFrameUntilMillis") as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
            val effectiveSpotlightUntil = (spotlightFrameUntilMillis ?: existingSpotlightUntil).coerceAtLeast(0L)
            val rawSpotlightHex = spotlightFrameColorHex ?: existing.getString("spotlightFrameColorHex") ?: SpotlightFrameColor.ELECTRIC_CYAN.primaryHex
            val effectiveSpotlightHex = if (Regex("^#[0-9A-Fa-f]{6}$").matches(rawSpotlightHex)) rawSpotlightHex else SpotlightFrameColor.ELECTRIC_CYAN.primaryHex
            val effectiveReferralCode = (referralCode ?: existing.getString("referralCode").orEmpty())
                .trim()
                .ifBlank { generateReferralCode(userId) }
            val existingFriends = (existing.get("acceptedFriendIds") as? List<*>)
                ?.mapNotNull { it as? String }
                ?.take(200)
                .orEmpty()
            val isSelfSync = auth.currentUser?.uid == userId
            val effectiveOnline = if (isSelfSync) true else (existing.getBoolean("online") == true)
            val existingAutoIdle = existing.getBoolean("autoIdle") == true
            val existingIdleSince = (existing.get("idleSinceMillis") as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
            val effectiveAutoIdle = if (effectiveAppearance == PresenceStatus.ONLINE) existingAutoIdle else false
            val effectiveIdleSince = when {
                effectiveAppearance == PresenceStatus.OFFLINE -> 0L
                effectiveAppearance == PresenceStatus.IDLE -> existingIdleSince
                effectiveAutoIdle -> existingIdleSince
                else -> 0L
            }
            val existingCustomDisplayName = existing.getString("customDisplayName").orEmpty()
            val existingCustomNameColor = existing.getString("customNameColorHex").orEmpty()
            val existingCustomMembershipTier = existing.getString("customMembershipTier").orEmpty()
            val hasActiveAdminDisguise = staffTier == StaffTier.ADMIN && (
                existingCustomDisplayName.isNotBlank() ||
                    existingCustomNameColor.isNotBlank() ||
                    (existingCustomMembershipTier.isNotBlank() && !existingCustomMembershipTier.equals("ADMIN", ignoreCase = true))
                )
            val resolvedDirName = if (hasActiveAdminDisguise) {
                existingCustomDisplayName.trim().ifBlank {
                    existing.getString("displayName").orEmpty().trim().ifBlank { "VOX Member" }
                }.take(40)
            } else {
                safeName
            }
            val resolvedDirHandle = if (hasActiveAdminDisguise) {
                val existingMaskedHandle = existing.getString("handle").orEmpty().trim()
                if (existingMaskedHandle.length >= 2 && existingMaskedHandle != safeHandle) {
                    existingMaskedHandle.take(30)
                } else {
                    resolvedDirName.lowercase()
                        .replace(Regex("[^a-z0-9_]"), "_")
                        .replace(Regex("_+"), "_")
                        .trim('_')
                        .take(24)
                        .let { if (it.length >= 2) it else "vox_member" }
                }
            } else {
                safeHandle
            }
            val resolvedDirBio = if (hasActiveAdminDisguise) "" else safeBio
            val resolvedDirPhoto = if (hasActiveAdminDisguise) "" else safePhoto
            val existingTempNameColor = (existing.get("tempNameColorUntilMillis") as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
            val existingTempVipBadge = (existing.get("tempVipBadgeUntilMillis") as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
            val existingDirName = existing.getString("displayName").orEmpty().trim()
            val existingDirBio = existing.getString("bio").orEmpty().trim()
            val existingPrevName = existing.getString("previousDisplayName").orEmpty().trim().take(40)
            val existingNameChangedAt = (existing.get("displayNameChangedAtMillis") as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
            val existingPrevBio = existing.getString("previousBio").orEmpty().trim().take(200)
            val existingBioChangedAt = (existing.get("bioChangedAtMillis") as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
            val effectivePrevName = if (!hasActiveAdminDisguise && existing.exists() && existingDirName.isNotBlank() && resolvedDirName != existingDirName) {
                existingDirName.take(40)
            } else {
                existingPrevName
            }
            val effectiveNameChangedAt = if (!hasActiveAdminDisguise && existing.exists() && existingDirName.isNotBlank() && resolvedDirName != existingDirName) {
                nowMs
            } else {
                existingNameChangedAt
            }
            val effectivePrevBio = if (!hasActiveAdminDisguise && existing.exists() && resolvedDirBio != existingDirBio) {
                existingDirBio.take(200)
            } else {
                existingPrevBio
            }
            val effectiveBioChangedAt = if (!hasActiveAdminDisguise && existing.exists() && resolvedDirBio != existingDirBio) {
                nowMs
            } else {
                existingBioChangedAt
            }
            val payload = mutableMapOf<String, Any>(
                "userId" to userId,
                "displayName" to resolvedDirName,
                "handle" to resolvedDirHandle,
                "bio" to resolvedDirBio,
                "avatarColorHex" to safeColor,
                "photoBase64" to resolvedDirPhoto,
                "staffTier" to staffTier.name,
                "proMember" to effectiveProMember,
                "proExpiresAtMillis" to effectiveProExpiry,
                "proLifetime" to effectiveProLifetime,
                "proTier" to effectiveProTier.name,
                "customDisplayName" to existingCustomDisplayName,
                "customNameColorHex" to existingCustomNameColor,
                "customMembershipTier" to existingCustomMembershipTier,
                "tempNameColorUntilMillis" to existingTempNameColor,
                "tempVipBadgeUntilMillis" to existingTempVipBadge,
                "priorityChirpOptIn" to effectivePriorityChirpOptIn,
                "profileBoostedUntilMillis" to effectiveProfileBoost,
                "spotlightFrameUntilMillis" to effectiveSpotlightUntil,
                "spotlightFrameColorHex" to effectiveSpotlightHex,
                "referralCode" to effectiveReferralCode,
                "postCount" to existingPostCount,
                "profileViewCount" to existingProfileViewCount,
                "dmPolicy" to effectivePolicy.name,
                "storyFriendsOnly" to (storyFriendsOnly ?: (existing.getBoolean("storyFriendsOnly") == true)),
                "sex" to effectiveSex.name,
                "age" to effectiveAge,
                "online" to effectiveOnline,
                "appearanceStatus" to effectiveAppearance.name,
                "autoIdle" to effectiveAutoIdle,
                "idleSinceMillis" to effectiveIdleSince,
                "totalTimeSpentSec" to effectiveTimeSpent,
                "acceptedFriendIds" to existingFriends,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (effectivePrevName.isNotBlank() || effectiveNameChangedAt > 0L) {
                payload["previousDisplayName"] = effectivePrevName
                payload["displayNameChangedAtMillis"] = effectiveNameChangedAt
            }
            if (effectivePrevBio.isNotBlank() || effectiveBioChangedAt > 0L) {
                payload["previousBio"] = effectivePrevBio
                payload["bioChangedAtMillis"] = effectiveBioChangedAt
            }
            if (isSelfSync) {
                payload["lastActiveAt"] = FieldValue.serverTimestamp()
            } else {
                existing.getTimestamp("lastActiveAt")?.let { payload["lastActiveAt"] = it }
            }
            ref.set(payload).await()
        }
    }

    suspend fun updateAppearanceStatus(
        status: PresenceStatus,
        currentProfile: UserProfile? = null,
        currentStaffTier: StaffTier = StaffTier.USER,
        idleSinceMillis: Long = if (status == PresenceStatus.IDLE) System.currentTimeMillis() else 0L
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val userRef = db.collection("users").document(uid)
            userRef.update(
                mapOf(
                    "appearanceStatus" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val effectiveIdleSince = if (status == PresenceStatus.IDLE) {
                idleSinceMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
            } else {
                0L
            }
            val dirRef = db.collection("userDirectory").document(uid)
            val dirUpdateResult = runCatching {
                val dirSnap = dirRef.get().await()
                if (dirSnap.exists()) {
                    val dirUpdates = mutableMapOf<String, Any>(
                        "appearanceStatus" to status.name,
                        "autoIdle" to false,
                        "idleSinceMillis" to effectiveIdleSince,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (status == PresenceStatus.ONLINE) {
                        dirUpdates["online"] = true
                        dirUpdates["lastActiveAt"] = FieldValue.serverTimestamp()
                    }
                    dirRef.update(dirUpdates).await()
                }
            }
            if (dirUpdateResult.isFailure && currentProfile != null) {
                syncUserDirectoryEntry(
                    userId = uid,
                    displayName = currentProfile.displayName.ifBlank { "Member" },
                    handle = currentProfile.handle.ifBlank { "member" },
                    bio = currentProfile.bio,
                    avatarColorHex = currentProfile.avatarColorHex.ifBlank { "#0088FF" },
                    photoBase64 = currentProfile.photoBase64,
                    staffTier = currentStaffTier,
                    dmPolicy = currentProfile.dmPolicyEnum(),
                    appearanceStatus = status
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementTimeSpentOnApp(deltaSeconds: Long) {
        val uid = auth.currentUser?.uid ?: return
        val safeDelta = deltaSeconds.coerceIn(1L, 3600L)
        runCatching {
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) return@runCatching
            val currentSec = (userSnap.get("totalTimeSpentSec") as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
            val nextSec = (currentSec + safeDelta).coerceAtMost(100_000_000L)
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "totalTimeSpentSec" to nextSec,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val dirRef = db.collection("userDirectory").document(uid)
            val dirSnap = dirRef.get().await()
            if (dirSnap.exists()) {
                batch.update(
                    dirRef,
                    mapOf(
                        "totalTimeSpentSec" to nextSec,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
        }
    }

    suspend fun updateOnlinePresence(online: Boolean) {
        val uid = auth.currentUser?.uid ?: return
        runCatching {
            val ref = db.collection("userDirectory").document(uid)
            val snap = ref.get().await()
            if (snap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "online" to online,
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!online) {
                    updates["autoIdle"] = false
                    updates["idleSinceMillis"] = 0L
                }
                ref.update(updates).await()
            }
        }
    }

    suspend fun updateDmPolicy(
        policy: DmPolicy,
        currentProfile: UserProfile,
        currentStaffTier: StaffTier
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "dmPolicy" to policy.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            syncUserDirectoryEntry(
                userId = uid,
                displayName = currentProfile.displayName,
                handle = currentProfile.handle,
                bio = currentProfile.bio,
                avatarColorHex = currentProfile.avatarColorHex,
                photoBase64 = currentProfile.photoBase64,
                staffTier = currentStaffTier,
                dmPolicy = policy
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun verifyUserAge13Plus(birthYear: Int): Result<Int> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
            require(birthYear >= 1900 && birthYear <= currentYear) {
                "Please enter a valid birth year."
            }
            val derivedAge = currentYear - birthYear
            require(derivedAge >= 13) {
                "You must be 13 or older to use VOX or buy Pro membership and points."
            }
            val clampedAge = derivedAge.toLong().coerceIn(13L, 120L)
            val updates = mutableMapOf<String, Any>(
                "age13Verified" to true,
                "birthYear" to birthYear.toLong(),
                "age" to clampedAge,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (derivedAge >= 18) {
                updates["adultVerified"] = true
            }
            db.collection("users").document(uid).update(updates).await()
            runCatching {
                val dirRef = db.collection("userDirectory").document(uid)
                if (dirRef.get().await().exists()) {
                    dirRef.update(
                        mapOf(
                            "age" to clampedAge,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(derivedAge)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun verifyUserAge18Plus(birthYear: Int): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
            require(birthYear >= 1900 && birthYear <= currentYear) {
                "Please enter a valid birth year."
            }
            require(currentYear - birthYear >= 18) {
                "You must be 18 or older to lock photos or view locked photos."
            }
            val derivedAge = (currentYear - birthYear).toLong().coerceIn(18L, 120L)
            db.collection("users").document(uid).update(
                mapOf(
                    "age13Verified" to true,
                    "adultVerified" to true,
                    "birthYear" to birthYear.toLong(),
                    "age" to derivedAge,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            runCatching {
                val dirRef = db.collection("userDirectory").document(uid)
                if (dirRef.get().await().exists()) {
                    dirRef.update(
                        mapOf(
                            "age" to derivedAge,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private object RoomJoinFloodTracker {
        private const val WINDOW_MS = 60_000L
        private const val MAX_JOINS_PER_WINDOW = 3
        private val joinsByUserRoom = HashMap<String, MutableList<Long>>()

        @Synchronized
        fun recordAndCheckExceeded(userId: String, roomId: String, nowMs: Long): Boolean {
            val key = "${userId}_$roomId"
            val list = joinsByUserRoom.getOrPut(key) { mutableListOf() }
            list.removeAll { nowMs - it > WINDOW_MS || it > nowMs + 10_000L }
            list.add(nowMs)
            return list.size > MAX_JOINS_PER_WINDOW
        }

        @Synchronized
        fun clearForUserRoom(userId: String, roomId: String) {
            joinsByUserRoom.remove("${userId}_$roomId")
        }
    }

    private fun normalizeIdentityForMatch(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw.lowercase()) {
            val mapped = when (ch) {
                '0' -> 'o'
                '1', '!' -> 'i'
                '3' -> 'e'
                '4', '@' -> 'a'
                '5', '$' -> 's'
                '7' -> 't'
                else -> ch
            }
            if (mapped.isLetterOrDigit()) sb.append(mapped)
        }
        return sb.toString()
    }

    private fun extractNormalizedWords(raw: String): Set<String> {
        return raw.lowercase()
            .split(Regex("[^a-z0-9@$!]+"))
            .map { normalizeIdentityForMatch(it) }
            .filter { it.isNotBlank() }
            .toSet()
    }

    private suspend fun detectStaffOrAdminNameImpersonation(
        uid: String,
        candidateName: String,
        candidateHandle: String
    ): String? {
        val normName = normalizeIdentityForMatch(candidateName)
        val normHandle = normalizeIdentityForMatch(candidateHandle)
        val allWords = extractNormalizedWords(candidateName) + extractNormalizedWords(candidateHandle)

        val reservedSubstrings = listOf(
            "admin", "administrator", "superadmin", "sysadmin",
            "voxstaff", "voxsupport", "voxadmin", "voxowner", "voxmod", "voxofficial",
            "officialvox", "appadmin", "appowner", "supportteam", "supportstaff",
            "moderator", "coowner"
        )
        val reservedExactWords = setOf(
            "staff", "admin", "admins", "mod", "mods", "support",
            "owner", "administrator", "moderator", "official"
        )

        val matchedKeyword = reservedSubstrings.firstOrNull { kw ->
            normName.contains(kw) || normHandle.contains(kw)
        } ?: reservedExactWords.firstOrNull { w -> w in allWords }
        if (matchedKeyword != null) {
            return "reserved Staff/Admin term \"$matchedKeyword\""
        }

        val staffDocs = runCatching {
            db.collection("userDirectory")
                .whereIn("staffTier", listOf(StaffTier.ADMIN.name, StaffTier.SUPPORT.name))
                .get()
                .await()
                .documents
        }.getOrDefault(emptyList())

        for (doc in staffDocs) {
            val entry = doc.toObject(DirectoryEntry::class.java) ?: continue
            if (entry.userId == uid) continue
            val staffNames = listOf(entry.displayName, entry.customDisplayName, entry.handle)
                .map { normalizeIdentityForMatch(it) }
                .filter { it.length >= 2 }
                .toSet()
            if ((normName.length >= 2 && normName in staffNames) ||
                (normHandle.length >= 2 && normHandle in staffNames)
            ) {
                return "Staff/Admin member \"${entry.effectiveDisplayName()}\""
            }
        }
        return null
    }

    /**
     * Atomically writes a SYSTEM_AUTOMOD safety report, creates or increments userModerationFiles/{uid},
     * and appends a matching note to userModerationFiles/{uid}/notes/{reportId}.
     * Returns the created reportId.
     */
    private suspend fun recordAutoModReportAndUserFile(
        uid: String,
        targetName: String,
        roomId: String,
        roomTitle: String,
        category: ReportCategory,
        reportDetails: String,
        noteReason: String,
        suspendUntilMillis: Long = 0L,
        suspendReason: String = ""
    ): String {
        val safeTarget = targetName.trim().ifBlank { "Member" }.take(40)
        val reportRef = db.collection("safetyReports").document()
        val reportId = reportRef.id
        val modRef = db.collection("userModerationFiles").document(uid)
        val existingSnap = runCatching { modRef.get().await() }.getOrNull()
        val existingFile = existingSnap?.takeIf { it.exists() }?.toObject(UserModerationFile::class.java)
        val newReportCount = (existingFile?.reportCount ?: 0) + 1

        val batch = db.batch()
        batch.set(
            reportRef,
            mapOf(
                "reporterId" to uid,
                "reporterName" to "AutoMod",
                "roomId" to roomId.take(260),
                "roomTitle" to roomTitle.trim().take(60),
                "roomHostId" to "SYSTEM_AUTOMOD",
                "targetUserId" to uid,
                "targetName" to safeTarget,
                "category" to category.name,
                "details" to reportDetails.trim().take(400),
                "status" to ReportStatus.OPEN.name,
                "resolutionNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        if (existingFile == null) {
            batch.set(
                modRef,
                mapOf(
                    "userId" to uid,
                    "targetName" to safeTarget,
                    "reportCount" to 1,
                    "warningCount" to 0,
                    "investigationActive" to true,
                    "investigationStatus" to InvestigationStatus.INVESTIGATING.name,
                    "suspendedUntilMillis" to 0L,
                    "suspendedUntilInvestigationResolved" to false,
                    "pendingAdminReview" to false,
                    "suspensionReason" to "",
                    "lastWarningMessage" to "",
                    "lastWarningAtMillis" to 0L,
                    "lastWarningAcknowledgedAtMillis" to 0L,
                    "lastReportId" to reportId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        } else {
            val effectiveSuspendUntil = maxOf(existingFile.suspendedUntilMillis, suspendUntilMillis)
            val effectiveSuspendReason = suspendReason.trim().take(240)
                .ifBlank { existingFile.suspensionReason.take(240) }
            val nextStatus = if (suspendUntilMillis > System.currentTimeMillis()) {
                InvestigationStatus.SUSPENDED_PENDING_ADMIN_REVIEW.name
            } else {
                InvestigationStatus.INVESTIGATING.name
            }
            batch.update(
                modRef,
                mapOf(
                    "targetName" to safeTarget,
                    "reportCount" to newReportCount,
                    "investigationActive" to true,
                    "investigationStatus" to nextStatus,
                    "suspendedUntilMillis" to effectiveSuspendUntil,
                    "suspensionReason" to effectiveSuspendReason,
                    "lastReportId" to reportId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        val noteRef = modRef.collection("notes").document(reportId)
        batch.set(
            noteRef,
            mapOf(
                "targetUserId" to uid,
                "reportId" to reportId,
                "strikeNumber" to newReportCount,
                "actionTaken" to FileNoteAction.INVESTIGATION_STARTED.name,
                "category" to category.name,
                "reason" to noteReason.trim().take(450),
                "reporterId" to uid,
                "reporterName" to "AutoMod",
                "actorRole" to "REPORTER",
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        return reportId
    }

    suspend fun updateUserProfile(
        displayName: String,
        handle: String,
        bio: String,
        avatarColorHex: String,
        pushToTalkPreferred: Boolean,
        nightModeEnabled: Boolean,
        invisibleModePreferred: Boolean? = null,
        sex: UserSex = UserSex.UNSPECIFIED,
        age: Long = 0L,
        currentStaffTier: StaffTier = StaffTier.USER,
        currentPhotoBase64: String = "",
        currentDmPolicy: DmPolicy = DmPolicy.OPEN
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val trimmedName = displayName.trim()
            val safeHandle = handle.trim().replace(" ", "_").take(30)
            val safeBio = bio.trim().take(200)
            require(trimmedName.isNotEmpty()) { "Display name cannot be empty." }
            require(safeHandle.length >= 2) { "Handle must be at least 2 characters." }
            require(Regex("^#[0-9A-Fa-f]{6}$").matches(avatarColorHex)) { "Invalid color hex." }
            require(age == 0L || age in 13L..120L) { "Age must be between 13 and 120 (or left blank)." }

            val roleTierFromServer = runCatching {
                val roleDoc = db.collection("staffRoles").document(uid).get().await()
                if (roleDoc.exists()) StaffTier.fromRaw(roleDoc.getString("tier")) else StaffTier.USER
            }.getOrDefault(StaffTier.USER)
            val isRealAdmin = currentStaffTier == StaffTier.ADMIN || roleTierFromServer == StaffTier.ADMIN
            val isRealStaff = currentStaffTier.isStaff() || roleTierFromServer.isStaff()

            val currentUserDoc = runCatching {
                db.collection("users").document(uid).get().await()
            }.getOrNull()
            val existingName = currentUserDoc?.getString("displayName")
                ?.trim().orEmpty()

            // Enforce 10-character max and no symbols for non-admins whenever the name is changed.
            // If an Admin previously added symbols to this user's name and the user is only saving
            // other profile settings without editing their name, preserve their existing name.
            val nameChanged = trimmedName != existingName
            if (isRealAdmin) {
                UsernamePolicy.validate(trimmedName, allowSymbols = true)?.let { err ->
                    return Result.failure(IllegalArgumentException(err))
                }
            } else if (nameChanged || existingName.isBlank()) {
                UsernamePolicy.validate(trimmedName, allowSymbols = false)?.let { err ->
                    return Result.failure(IllegalArgumentException(err))
                }
            }
            val safeName = if (!isRealAdmin && !nameChanged && existingName.isNotBlank()) {
                existingName.take(40)
            } else {
                trimmedName.take(UsernamePolicy.MAX_LENGTH)
            }

            // Block non-staff users from changing their username or handle to a Staff/Admin name
            // and automatically file an impersonation report to Staff + log in their moderation file.
            if (!isRealStaff) {
                val impersonationMatch = detectStaffOrAdminNameImpersonation(
                    uid = uid,
                    candidateName = safeName,
                    candidateHandle = safeHandle
                )
                if (impersonationMatch != null) {
                    val existingNameForReport = existingName.ifBlank { "Member" }
                    runCatching {
                        recordAutoModReportAndUserFile(
                            uid = uid,
                            targetName = existingNameForReport,
                            roomId = "AUTOMOD_NAME_IMPERSONATION",
                            roomTitle = "Staff/Admin Name Impersonation",
                            category = ReportCategory.IMPERSONATION,
                            reportDetails = "Blocked attempt by $existingNameForReport to change username to \"$safeName\" (@$safeHandle), matching $impersonationMatch.",
                            noteReason = "Blocked Staff/Admin username impersonation attempt: tried to set name \"$safeName\" (@$safeHandle), matching $impersonationMatch."
                        )
                    }
                    return Result.failure(
                        IllegalStateException(
                            "You cannot change your username or handle to a Staff or Admin name. This attempt has been reported to VOX Staff."
                        )
                    )
                }
            }

            val existingBio = currentUserDoc?.getString("bio")?.trim().orEmpty()
            val editNowMs = System.currentTimeMillis()
            val updates = mutableMapOf<String, Any>(
                "displayName" to safeName,
                "handle" to safeHandle,
                "bio" to safeBio,
                "avatarColorHex" to avatarColorHex,
                "pushToTalkPreferred" to pushToTalkPreferred,
                "darkThemePreferred" to nightModeEnabled,
                "nightModeEnabled" to nightModeEnabled,
                "sex" to sex.name,
                "age" to age,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existingName.isNotBlank() && safeName != existingName) {
                updates["previousDisplayName"] = existingName.take(40)
                updates["displayNameChangedAtMillis"] = editNowMs
            }
            if (currentUserDoc != null && safeBio != existingBio) {
                updates["previousBio"] = existingBio.take(200)
                updates["bioChangedAtMillis"] = editNowMs
            }
            if (invisibleModePreferred != null) {
                updates["invisibleModePreferred"] = invisibleModePreferred
            }
            db.collection("users").document(uid).update(updates).await()
            syncUserDirectoryEntry(
                userId = uid,
                displayName = safeName,
                handle = safeHandle,
                bio = safeBio,
                avatarColorHex = avatarColorHex,
                photoBase64 = currentPhotoBase64,
                staffTier = currentStaffTier,
                dmPolicy = currentDmPolicy,
                sex = sex,
                age = age
            )
            LiveDisplayNameRegistry.updateSingle(uid, safeName)
            if (nameChanged && isRealStaff) {
                runCatching {
                    val roleRef = db.collection("staffRoles").document(uid)
                    if (roleRef.get().await().exists()) {
                        roleRef.update(
                            mapOf(
                                "displayName" to safeName,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Enforces the global picture upload limit: maximum 10 pictures per 10-minute sliding window.
     * Returns the updated sorted timestamp list to persist onto users/{uid}.pictureUploadTimestamps.
     */
    private suspend fun reservePictureUploadSlot(uid: String): List<Long> {
        val userSnap = db.collection("users").document(uid).get().await()
        val rawList = (userSnap.get("pictureUploadTimestamps") as? List<*>)
            ?.mapNotNull { (it as? Number)?.toLong() }
            .orEmpty()
        val nowMs = System.currentTimeMillis()
        val windowMs = UserProfile.PICTURE_UPLOAD_WINDOW_MS
        val activeTimestamps = rawList
            .filter { nowMs - it < windowMs && it <= nowMs + 60_000L }
            .sorted()
        if (activeTimestamps.size >= UserProfile.MAX_PICTURES_PER_WINDOW) {
            val oldestMs = activeTimestamps.first()
            val remainingMs = (windowMs - (nowMs - oldestMs)).coerceAtLeast(1_000L)
            val mins = remainingMs / 60_000L
            val secs = (remainingMs % 60_000L) / 1_000L
            val waitLabel = if (mins > 0L) "${mins}m ${secs}s" else "${secs}s"
            throw IllegalStateException(
                "Upload limit reached: Max 10 pictures in 10 minutes. Try again in $waitLabel."
            )
        }
        return (activeTimestamps + nowMs).takeLast(UserProfile.MAX_PICTURES_PER_WINDOW)
    }

    /**
     * Enforces the weekly Story/Discovery photo limit for free members: max 3 Stories per 7-day rolling window.
     * VOX Pro ($7.99/mo), VIP Pro ($15.99/mo), paid members, and Staff/Admins have unlimited Stories.
     */
    private suspend fun reserveWeeklyDiscoveryPhotoSlot(uid: String, myTier: StaffTier): List<Long>? {
        if (myTier.isStaff()) return null
        val userSnap = db.collection("users").document(uid).get().await()
        val nowMs = System.currentTimeMillis()
        val proLifetime = userSnap.getBoolean("proLifetime") == true
        val proMember = userSnap.getBoolean("proMember") == true
        val proExpiresAtMillis = (userSnap.get("proExpiresAtMillis") as? Number)?.toLong() ?: 0L
        val pointsBalance = (userSnap.get("pointsBalance") as? Number)?.toLong() ?: 0L
        val totalSpentCents = (userSnap.get("totalSpentCents") as? Number)?.toLong() ?: 0L
        if (proLifetime || (proMember && proExpiresAtMillis > nowMs) || pointsBalance > 0L || totalSpentCents > 0L) {
            return null
        }

        val rawList = (userSnap.get("discoveryPhotoTimestamps") as? List<*>)
            ?.mapNotNull { (it as? Number)?.toLong() }
            .orEmpty()
        val weekMs = UserProfile.DISCOVERY_PHOTO_WEEK_MS
        val activeTimestamps = rawList
            .filter { nowMs - it < weekMs && it <= nowMs + 60_000L }
            .sorted()
        if (activeTimestamps.size >= UserProfile.FREE_MAX_DISCOVERY_PHOTOS_PER_WEEK) {
            val oldestMs = activeTimestamps.first()
            val remainingMs = (weekMs - (nowMs - oldestMs)).coerceAtLeast(60_000L)
            val days = remainingMs / 86_400_000L
            val hours = (remainingMs % 86_400_000L) / 3_600_000L
            val waitLabel = when {
                days > 0L && hours > 0L -> "${days}d ${hours}h"
                days > 0L -> "${days}d"
                hours > 0L -> "${hours}h"
                else -> "under 1 hour"
            }
            throw IllegalStateException(
                "Weekly Story limit reached: Free members can post ${UserProfile.FREE_MAX_DISCOVERY_PHOTOS_PER_WEEK} Stories per week. Try again in $waitLabel or upgrade to VOX Pro (\$7.99/mo) for unlimited Stories."
            )
        }
        return (activeTimestamps + nowMs).takeLast(UserProfile.FREE_MAX_DISCOVERY_PHOTOS_PER_WEEK)
    }

    suspend fun updateUserProfilePhoto(
        photoBase64: String,
        currentProfile: UserProfile,
        currentStaffTier: StaffTier
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            require(photoBase64.length <= 140_000) { "Selected photo is too large. Please pick another photo." }
            val updateMap = mutableMapOf<String, Any>(
                "photoBase64" to photoBase64,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (photoBase64.isNotBlank()) {
                updateMap["pictureUploadTimestamps"] = reservePictureUploadSlot(uid)
            }
            db.collection("users").document(uid).update(updateMap).await()
            syncUserDirectoryEntry(
                userId = uid,
                displayName = currentProfile.displayName,
                handle = currentProfile.handle,
                bio = currentProfile.bio,
                avatarColorHex = currentProfile.avatarColorHex,
                photoBase64 = photoBase64,
                staffTier = currentStaffTier,
                dmPolicy = currentProfile.dmPolicyEnum()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setInvisibleModePreferred(enabled: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "invisibleModePreferred" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminEditUserProfileAndRestrictions(
        targetUserId: String,
        displayName: String,
        handle: String,
        bio: String,
        globallyBanned: Boolean,
        disableCreateRoom: Boolean,
        disableEnterRoom: Boolean,
        disableMic: Boolean,
        disableVideo: Boolean,
        suspendedUntilMillis: Long,
        suspensionReason: String,
        actorName: String,
        roomId: String? = null,
        pointsBalance: Long? = null,
        proLifetime: Boolean? = null,
        disableMessaging: Boolean = false,
        perkEdits: AdminUserPerkEdits = AdminUserPerkEdits()
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$targetUserId"
        return try {
            guardAppOwnerProtection(
                targetUserId = targetUserId,
                attemptedAction = "edit the App Owner's profile or restrictions",
                actorName = actorName,
                actorTier = StaffTier.ADMIN
            )?.let { return it }
            val trimmedName = displayName.trim()
            UsernamePolicy.validate(trimmedName, allowSymbols = true)?.let { err ->
                return Result.failure(IllegalArgumentException(err))
            }
            val safeName = trimmedName.take(UsernamePolicy.MAX_LENGTH)
            val safeHandle = handle.trim().replace(" ", "_").take(30)
            val safeBio = bio.trim().take(200)
            val safeReason = suspensionReason.trim().take(200)
            require(safeHandle.length >= 2) { "Handle must be at least 2 characters." }

            val nowMs = System.currentTimeMillis()
            val safeBonusPttMin = perkEdits.bonusPttMinutes?.coerceIn(0L, 1_000_000L)
            val safeBonusVoiceMin = perkEdits.bonusVoiceMinutes?.coerceIn(0L, 1_000_000L)
            val safeMembershipDays = perkEdits.membershipDays.coerceIn(1, 3650)
            val safeMembershipHours = perkEdits.membershipHours?.coerceIn(1, 87_600)

            val needsExistingProfileRead = perkEdits.unlimitedPassAction == AdminTimedPerkAction.GRANT ||
                !perkEdits.grantPttThemeId.isNullOrBlank() ||
                !perkEdits.grantPttChirpId.isNullOrBlank() ||
                perkEdits.disabledFeatureOverrides.isNotEmpty() ||
                (targetUserId != uid && (pointsBalance != null || safeBonusPttMin != null || safeBonusVoiceMin != null || proLifetime == true))
            val existingProfile = if (needsExistingProfileRead) {
                runCatching {
                    db.collection("users").document(targetUserId).get().await()
                        .toObject(UserProfile::class.java)
                }.getOrNull()
            } else {
                null
            }

            val userUpdates = mutableMapOf<String, Any>(
                "displayName" to safeName,
                "handle" to safeHandle,
                "bio" to safeBio,
                "globallyBanned" to globallyBanned,
                "disableCreateRoom" to disableCreateRoom,
                "disableEnterRoom" to disableEnterRoom,
                "disableMic" to disableMic,
                "disableVideo" to disableVideo,
                "disableMessaging" to disableMessaging,
                "suspendedUntilMillis" to suspendedUntilMillis.coerceAtLeast(0L),
                "suspensionReason" to safeReason,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val validRestrictionKeys = RestrictableFeature.entries.map { it.key }.toSet()
            val appliedRestrictionShortLabels = mutableListOf<String>()
            if (perkEdits.disabledFeatureOverrides.isNotEmpty()) {
                val mergedDisabled = existingProfile?.disabledFeatures
                    .orEmpty()
                    .filter { it in validRestrictionKeys }
                    .toMutableSet()
                perkEdits.disabledFeatureOverrides.forEach { (rawKey, isDisabled) ->
                    val feature = RestrictableFeature.fromKey(rawKey) ?: return@forEach
                    if (isDisabled) {
                        mergedDisabled.add(feature.key)
                        appliedRestrictionShortLabels.add(feature.shortLabel)
                    } else {
                        mergedDisabled.remove(feature.key)
                    }
                }
                userUpdates["disabledFeatures"] = mergedDisabled.toList()
            }
            val giftedItems = mutableListOf<String>()
            if (pointsBalance != null) {
                val clampedPts = pointsBalance.coerceIn(0L, 1_000_000L)
                userUpdates["pointsBalance"] = clampedPts
                val prevPts = existingProfile?.pointsBalance
                if (prevPts != null && clampedPts > prevPts) {
                    giftedItems.add("+${clampedPts - prevPts} VOX Points")
                }
            }
            if (safeBonusPttMin != null) {
                userUpdates["bonusPttSeconds"] = safeBonusPttMin * 60L
                val prevPttMin = (existingProfile?.bonusPttSeconds ?: 0L) / 60L
                if (existingProfile != null && safeBonusPttMin > prevPttMin) {
                    giftedItems.add("+${safeBonusPttMin - prevPttMin} PTT Minutes")
                }
            }
            if (safeBonusVoiceMin != null) {
                userUpdates["bonusVoiceSeconds"] = safeBonusVoiceMin * 60L
                val prevVoiceMin = (existingProfile?.bonusVoiceSeconds ?: 0L) / 60L
                if (existingProfile != null && safeBonusVoiceMin > prevVoiceMin) {
                    giftedItems.add("+${safeBonusVoiceMin - prevVoiceMin} Voice Minutes")
                }
            }

            val dirProUpdates = mutableMapOf<String, Any>()
            val extraPerkAuditLabels = mutableListOf<String>()
            var membershipAuditLabel = ""
            var membershipAuditDuration = ""
            when (perkEdits.membershipAction) {
                AdminMembershipEditAction.VOX_PRO, AdminMembershipEditAction.VIP_PRO -> {
                    val targetTier = if (perkEdits.membershipAction == AdminMembershipEditAction.VIP_PRO) {
                        ProTier.VIP_PRO
                    } else {
                        ProTier.PRO
                    }
                    val tierName = if (targetTier == ProTier.VIP_PRO) "VIP Pro" else "VOX Pro"
                    userUpdates["proMember"] = true
                    userUpdates["proTier"] = targetTier.name
                    dirProUpdates["proMember"] = true
                    dirProUpdates["proTier"] = targetTier.name
                    if (perkEdits.membershipLifetime) {
                        userUpdates["proLifetime"] = true
                        dirProUpdates["proLifetime"] = true
                        membershipAuditLabel = "$tierName Lifetime"
                        membershipAuditDuration = "Lifetime"
                    } else if (safeMembershipHours != null) {
                        val expiresAt = nowMs + safeMembershipHours.toLong() * 3_600_000L
                        userUpdates["proLifetime"] = false
                        userUpdates["proExpiresAtMillis"] = expiresAt
                        dirProUpdates["proLifetime"] = false
                        dirProUpdates["proExpiresAtMillis"] = expiresAt
                        val durLabel = if (safeMembershipHours % 24 == 0 && safeMembershipHours >= 24) {
                            "${safeMembershipHours / 24}d"
                        } else {
                            "${safeMembershipHours}h"
                        }
                        membershipAuditLabel = "$tierName ($durLabel)"
                        membershipAuditDuration = durLabel
                    } else {
                        val expiresAt = nowMs + safeMembershipDays.toLong() * 86_400_000L
                        userUpdates["proLifetime"] = false
                        userUpdates["proExpiresAtMillis"] = expiresAt
                        dirProUpdates["proLifetime"] = false
                        dirProUpdates["proExpiresAtMillis"] = expiresAt
                        membershipAuditLabel = "$tierName (${safeMembershipDays}d)"
                        membershipAuditDuration = "${safeMembershipDays}d"
                    }
                    if (membershipAuditLabel.isNotBlank()) {
                        giftedItems.add(membershipAuditLabel)
                    }
                }
                AdminMembershipEditAction.REMOVE -> {
                    userUpdates["proMember"] = false
                    userUpdates["proLifetime"] = false
                    userUpdates["proTier"] = ProTier.FREE.name
                    userUpdates["proExpiresAtMillis"] = 0L
                    dirProUpdates["proMember"] = false
                    dirProUpdates["proLifetime"] = false
                    dirProUpdates["proTier"] = ProTier.FREE.name
                    dirProUpdates["proExpiresAtMillis"] = 0L
                    membershipAuditLabel = "Removed Pro Membership"
                }
                AdminMembershipEditAction.KEEP -> {
                    if (proLifetime != null) {
                        userUpdates["proLifetime"] = proLifetime
                        dirProUpdates["proLifetime"] = proLifetime
                        if (proLifetime) {
                            userUpdates["proMember"] = true
                            dirProUpdates["proMember"] = true
                            if (existingProfile?.proLifetime != true) {
                                giftedItems.add("VOX Pro Lifetime")
                            }
                        }
                    }
                }
            }

            // Unlimited Media Passes (PTT Live / Voice Calls / Video Calls)
            when (perkEdits.unlimitedPassAction) {
                AdminTimedPerkAction.GRANT -> {
                    val nextPasses = existingProfile?.unlimitedMediaPasses?.toMutableMap() ?: mutableMapOf()
                    val passUntil = if (perkEdits.unlimitedPassForever) {
                        UserProfile.UNLIMITED_MEDIA_FOREVER_MILLIS
                    } else {
                        nowMs + perkEdits.unlimitedPassDays.coerceIn(1, 3650).toLong() * 86_400_000L
                    }
                    val grantedScopes = mutableListOf<String>()
                    if (perkEdits.unlimitedPtt) {
                        nextPasses[UserProfile.MEDIA_KEY_PTT] = passUntil
                        grantedScopes.add("PTT")
                    }
                    if (perkEdits.unlimitedVoice) {
                        nextPasses[UserProfile.MEDIA_KEY_VOICE] = passUntil
                        grantedScopes.add("Voice")
                    }
                    if (perkEdits.unlimitedVideo) {
                        nextPasses[UserProfile.MEDIA_KEY_VIDEO] = passUntil
                        grantedScopes.add("Video")
                    }
                    if (grantedScopes.isNotEmpty()) {
                        userUpdates["unlimitedMediaPasses"] = nextPasses
                        val durLabel = if (perkEdits.unlimitedPassForever) "Forever" else "${perkEdits.unlimitedPassDays.coerceIn(1, 3650)}d"
                        extraPerkAuditLabels.add("Unlimited ${grantedScopes.joinToString("+")} ($durLabel)")
                    }
                }
                AdminTimedPerkAction.REMOVE -> {
                    userUpdates["unlimitedMediaPasses"] = emptyMap<String, Long>()
                    extraPerkAuditLabels.add("Cleared Unlimited Passes")
                }
                AdminTimedPerkAction.KEEP -> Unit
            }

            // Timed VIP Badge
            perkEdits.tempVipBadgeHours?.let { hours ->
                if (hours <= 0) {
                    userUpdates["tempVipBadgeUntilMillis"] = 0L
                    dirProUpdates["tempVipBadgeUntilMillis"] = 0L
                    extraPerkAuditLabels.add("Removed VIP Badge")
                } else {
                    val untilMs = nowMs + hours.coerceIn(1, 87_600).toLong() * 3_600_000L
                    userUpdates["tempVipBadgeUntilMillis"] = untilMs
                    dirProUpdates["tempVipBadgeUntilMillis"] = untilMs
                    extraPerkAuditLabels.add("VIP Badge (${if (hours >= 24 && hours % 24 == 0) "${hours / 24}d" else "${hours}h"})")
                }
            }

            // Timed Custom Name Color Unlock
            perkEdits.tempNameColorHours?.let { hours ->
                if (hours <= 0) {
                    userUpdates["tempNameColorUntilMillis"] = 0L
                    dirProUpdates["tempNameColorUntilMillis"] = 0L
                    extraPerkAuditLabels.add("Removed Name Color")
                } else {
                    val untilMs = nowMs + hours.coerceIn(1, 87_600).toLong() * 3_600_000L
                    userUpdates["tempNameColorUntilMillis"] = untilMs
                    dirProUpdates["tempNameColorUntilMillis"] = untilMs
                    extraPerkAuditLabels.add("Name Color (${if (hours >= 24 && hours % 24 == 0) "${hours / 24}d" else "${hours}h"})")
                }
            }

            // Spotlight Avatar Frame
            perkEdits.spotlightFrameHours?.let { hours ->
                if (hours <= 0) {
                    userUpdates["spotlightFrameUntilMillis"] = 0L
                    dirProUpdates["spotlightFrameUntilMillis"] = 0L
                    extraPerkAuditLabels.add("Removed Spotlight Frame")
                } else {
                    val untilMs = nowMs + hours.coerceIn(1, 87_600).toLong() * 3_600_000L
                    val frameColor = SpotlightFrameColor.fromHex(perkEdits.spotlightFrameColorHex)
                    userUpdates["spotlightFrameUntilMillis"] = untilMs
                    userUpdates["spotlightFrameColorHex"] = frameColor.primaryHex
                    dirProUpdates["spotlightFrameUntilMillis"] = untilMs
                    dirProUpdates["spotlightFrameColorHex"] = frameColor.primaryHex
                    extraPerkAuditLabels.add("Spotlight ${frameColor.label} (${if (hours >= 24 && hours % 24 == 0) "${hours / 24}d" else "${hours}h"})")
                }
            }

            // Profile Boost (Top of Discovery)
            perkEdits.profileBoostHours?.let { hours ->
                if (hours <= 0) {
                    userUpdates["profileBoostedUntilMillis"] = 0L
                    dirProUpdates["profileBoostedUntilMillis"] = 0L
                    extraPerkAuditLabels.add("Removed Profile Boost")
                } else {
                    val untilMs = nowMs + hours.coerceIn(1, 87_600).toLong() * 3_600_000L
                    userUpdates["profileBoostedUntilMillis"] = untilMs
                    dirProUpdates["profileBoostedUntilMillis"] = untilMs
                    extraPerkAuditLabels.add("Profile Boost (${if (hours >= 24 && hours % 24 == 0) "${hours / 24}d" else "${hours}h"})")
                }
            }

            // Who Viewed My Profile Unlock
            perkEdits.profileViewersHours?.let { hours ->
                if (hours <= 0) {
                    userUpdates["profileViewersUnlockedUntilMillis"] = 0L
                    extraPerkAuditLabels.add("Removed Profile Viewers")
                } else {
                    val untilMs = nowMs + hours.coerceIn(1, 87_600).toLong() * 3_600_000L
                    userUpdates["profileViewersUnlockedUntilMillis"] = untilMs
                    extraPerkAuditLabels.add("Profile Viewers (${if (hours >= 24 && hours % 24 == 0) "${hours / 24}d" else "${hours}h"})")
                }
            }

            // Custom PTT Themes
            perkEdits.grantPttThemeId?.takeIf { it.isNotBlank() }?.let { themeToken ->
                val existingThemes = existingProfile?.ownedPttThemes.orEmpty()
                if (themeToken.equals("ALL", ignoreCase = true)) {
                    val allIds = (existingThemes + PttThemeStyle.entries.map { it.id }).distinct()
                    userUpdates["ownedPttThemes"] = allIds
                    extraPerkAuditLabels.add("Unlocked All PTT Themes")
                } else {
                    val style = PttThemeStyle.fromRaw(themeToken)
                    userUpdates["ownedPttThemes"] = (existingThemes + style.id).distinct()
                    userUpdates["selectedPttTheme"] = style.id
                    extraPerkAuditLabels.add("PTT Theme: ${style.label}")
                }
            }

            // Custom Walkie Chirps
            perkEdits.grantPttChirpId?.takeIf { it.isNotBlank() }?.let { chirpToken ->
                val existingChirps = existingProfile?.ownedPttChirps.orEmpty()
                if (chirpToken.equals("ALL", ignoreCase = true)) {
                    val allIds = (existingChirps + PttChirpStyle.entries.map { it.id }).distinct()
                    userUpdates["ownedPttChirps"] = allIds
                    extraPerkAuditLabels.add("Unlocked All Walkie Chirps")
                } else {
                    val chirp = PttChirpStyle.fromRaw(chirpToken)
                    userUpdates["ownedPttChirps"] = (existingChirps + chirp.id).distinct()
                    userUpdates["selectedPttChirp"] = chirp.id
                    extraPerkAuditLabels.add("Walkie Chirp: ${chirp.label}")
                }
            }

            db.collection("users").document(targetUserId).update(userUpdates).await()

            val positiveExtraPerks = extraPerkAuditLabels.filterNot {
                it.startsWith("Removed ") || it.startsWith("Cleared ")
            }
            val allGiftedLabels = (giftedItems + positiveExtraPerks).distinct()
            if (targetUserId != uid && allGiftedLabels.isNotEmpty()) {
                sendGiftReceivedDmRelay(
                    recipientUserId = targetUserId,
                    recipientName = safeName,
                    giftName = allGiftedLabels.joinToString(", "),
                    senderName = actorName,
                    recipientColorHex = existingProfile?.avatarColorHex.orEmpty().ifBlank { "#14B8A6" }
                )
            }

            runCatching {
                syncDeviceBanForTargetUser(
                    targetUserId = targetUserId,
                    targetName = safeName,
                    active = globallyBanned,
                    reason = safeReason.ifBlank {
                        if (globallyBanned) "Globally banned by Administrator" else "Ban lifted by Administrator"
                    },
                    actorUid = uid,
                    actorName = actorName
                )
            }

            runCatching {
                val dirRef = db.collection("userDirectory").document(targetUserId)
                if (dirRef.get().await().exists()) {
                    val dirUpdates = mutableMapOf<String, Any>(
                        "displayName" to safeName,
                        "handle" to safeHandle,
                        "bio" to safeBio,
                        "disableMessaging" to disableMessaging,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    dirUpdates.putAll(dirProUpdates)
                    dirRef.update(dirUpdates).await()
                }
            }
            runCatching {
                val roleRef = db.collection("staffRoles").document(targetUserId)
                if (roleRef.get().await().exists()) {
                    roleRef.update(
                        mapOf(
                            "displayName" to safeName,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            LiveDisplayNameRegistry.updateSingle(targetUserId, safeName)
            val nowMsAudit = System.currentTimeMillis()
            val auditDuration = when {
                globallyBanned -> "Permanent"
                suspendedUntilMillis > nowMsAudit -> formatDurationMinutesLabel(((suspendedUntilMillis - nowMsAudit) / 60_000L).coerceAtLeast(1L))
                membershipAuditDuration.isNotBlank() -> membershipAuditDuration
                proLifetime == true -> "Lifetime"
                else -> ""
            }
            val auditCategory = when {
                globallyBanned || suspendedUntilMillis > nowMsAudit -> StaffAuditCategory.BAN
                disableMic || disableVideo || disableMessaging || appliedRestrictionShortLabels.isNotEmpty() -> StaffAuditCategory.MUTE
                proLifetime != null || pointsBalance != null || perkEdits.hasAnyChange -> StaffAuditCategory.PERK_TIER
                else -> StaffAuditCategory.OTHER
            }
            val auditSummary = buildList {
                if (globallyBanned) add("Global Ban")
                if (suspendedUntilMillis > nowMsAudit) add("Account Suspended")
                if (disableMic) add("Mic Off")
                if (disableVideo) add("Video Off")
                if (disableMessaging) add("DMs Off")
                addAll(appliedRestrictionShortLabels)
                if (membershipAuditLabel.isNotBlank()) {
                    add(membershipAuditLabel)
                } else if (proLifetime == true) {
                    add("VOX Pro Lifetime")
                }
                if (pointsBalance != null) add("Points=$pointsBalance")
                if (safeBonusPttMin != null) add("PTT=${safeBonusPttMin}m")
                if (safeBonusVoiceMin != null) add("Voice=${safeBonusVoiceMin}m")
                addAll(extraPerkAuditLabels)
            }.joinToString(", ").ifBlank { "Updated user profile & permissions" }
            recordStaffActionLog(
                category = auditCategory,
                actionType = if (globallyBanned) "GLOBAL_BAN" else "EDIT_USER",
                actionLabel = if (globallyBanned) "Globally Banned User" else "Edited User ($auditSummary)".take(80),
                actorId = uid,
                actorName = actorName,
                actorTier = StaffTier.ADMIN,
                targetUserId = targetUserId,
                targetName = safeName,
                durationLabel = auditDuration,
                reason = safeReason.ifBlank { auditSummary }
            )
            if (!roomId.isNullOrBlank()) {
                val pRef = db.collection("rooms").document(roomId)
                    .collection("participants").document(targetUserId)
                if (pRef.get().await().exists()) {
                    if (globallyBanned || disableEnterRoom || suspendedUntilMillis > System.currentTimeMillis()) {
                        pRef.delete().await()
                    } else {
                        val mediaPatch = mutableMapOf<String, Any>(
                            "displayName" to safeName,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        if (disableMic) mediaPatch["micActive"] = false
                        if (disableVideo) mediaPatch["camActive"] = false
                        pRef.update(mediaPatch).await()
                    }
                }
                writeModLog(
                    roomId = roomId,
                    actorId = uid,
                    actorName = actorName,
                    targetUserId = targetUserId,
                    targetName = safeName,
                    actionType = ModActionType.EDIT_USER,
                    reason = "Admin updated user profile/name to \"$safeName\""
                )
            }
            if (suspendedUntilMillis <= 0L) {
                runCatching {
                    val modRef = db.collection("userModerationFiles").document(targetUserId)
                    val modSnap = modRef.get().await()
                    if (modSnap.exists()) {
                        modRef.update(
                            mapOf(
                                "suspendedUntilMillis" to 0L,
                                "suspendedUntilInvestigationResolved" to false,
                                "pendingAdminReview" to false,
                                "pendingSuspensionRequestId" to "",
                                "investigationActive" to false,
                                "investigationStatus" to InvestigationStatus.RESOLVED.name,
                                "suspensionReason" to "",
                                "lastResolvedById" to uid,
                                "lastResolvedByName" to actorName.trim().ifBlank { "Administrator" }.take(40),
                                "lastResolutionNote" to "Suspension cleared by Administrator",
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Admin-only one-tap removal of any active account suspension across both users/{uid}
     * and userModerationFiles/{uid} (plus LOGIN feature suspension & device ban if present).
     */
    suspend fun adminRemoveUserSuspension(
        targetUserId: String,
        targetName: String,
        actorName: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeActor = actorName.trim().ifBlank { "Administrator" }.take(40)
        val safeTarget = targetName.trim().ifBlank { "Member" }.take(40)
        val path = "users/$targetUserId"
        return try {
            guardAppOwnerProtection(
                targetUserId = targetUserId,
                attemptedAction = "edit the App Owner's suspension status",
                actorName = safeActor,
                actorTier = StaffTier.ADMIN
            )?.let { return it }
            val userRef = db.collection("users").document(targetUserId)
            val userSnap = userRef.get().await()
            if (userSnap.exists()) {
                val existingFeatureSuspensions = (userSnap.get("featureSuspensions") as? Map<*, *>)
                    ?.entries
                    ?.mapNotNull { (k, v) ->
                        val key = k as? String ?: return@mapNotNull null
                        val num = (v as? Number)?.toLong() ?: return@mapNotNull null
                        if (key == RestrictableFeature.LOGIN.name) null else key to num
                    }
                    ?.toMap()
                    .orEmpty()
                val updates = mutableMapOf<String, Any>(
                    "globallyBanned" to false,
                    "suspendedUntilMillis" to 0L,
                    "suspensionReason" to "",
                    "featureSuspensions" to existingFeatureSuspensions,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.update(updates).await()
            }

            runCatching {
                syncDeviceBanForTargetUser(
                    targetUserId = targetUserId,
                    targetName = safeTarget,
                    active = false,
                    reason = "Suspension removed by Administrator",
                    actorUid = uid,
                    actorName = safeActor
                )
            }

            runCatching {
                val modRef = db.collection("userModerationFiles").document(targetUserId)
                val modSnap = modRef.get().await()
                if (modSnap.exists()) {
                    val existingCount = (modSnap.getLong("reportCount") ?: 0L).toInt()
                    val noteRef = modRef.collection("notes").document()
                    val batch = db.batch()
                    batch.update(
                        modRef,
                        mapOf(
                            "investigationActive" to false,
                            "investigationStatus" to InvestigationStatus.RESOLVED.name,
                            "suspendedUntilMillis" to 0L,
                            "suspendedUntilInvestigationResolved" to false,
                            "pendingAdminReview" to false,
                            "pendingSuspensionRequestId" to "",
                            "suspensionReason" to "",
                            "lastResolvedById" to uid,
                            "lastResolvedByName" to safeActor,
                            "lastResolutionNote" to "Suspension removed by Administrator",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.set(
                        noteRef,
                        mapOf(
                            "targetUserId" to targetUserId,
                            "reportId" to "",
                            "strikeNumber" to existingCount,
                            "actionTaken" to FileNoteAction.ADMIN_REVIEW_COMPLETED.name,
                            "category" to "ADMIN_REVIEW",
                            "reason" to "Administrator $safeActor removed active suspension.",
                            "reporterId" to uid,
                            "reporterName" to safeActor,
                            "actorRole" to "ADMIN",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.commit().await()
                }
            }

            // Clear any suspension review appeal messages submitted by this user so they disappear from the queue
            runCatching {
                val appealSnap = db.collection("supportTickets")
                    .whereEqualTo("requesterId", targetUserId)
                    .get()
                    .await()
                val appealDocs = appealSnap.documents.filter { doc ->
                    doc.id.startsWith("susp_appeal_") ||
                        doc.getString("subject").orEmpty().startsWith("Suspension Review", ignoreCase = true)
                }
                if (appealDocs.isNotEmpty()) {
                    val deleteBatch = db.batch()
                    appealDocs.forEach { doc -> deleteBatch.delete(doc.reference) }
                    deleteBatch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- DEVICE BAN, DISABLE MESSAGING, ADD-PEOPLE RATE LIMIT & SPAM ESCALATION ---

    suspend fun recordUserDeviceId(deviceHash: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val safeHash = deviceHash.trim().take(128)
        if (safeHash.length < 8) return Result.success(Unit)
        val path = "users/$uid"
        return try {
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            if (snap.exists() && snap.getString("lastDeviceId") != safeHash) {
                userRef.update(
                    mapOf(
                        "lastDeviceId" to safeHash,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeBannedDevice(deviceHash: String): Flow<BannedDevice?> {
        val safeHash = deviceHash.trim().take(128)
        if (safeHash.length < 8) return flowOf(null)
        return db.collection("bannedDevices").document(safeHash)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.safeToObject(BannedDevice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { emit(null) }
    }

    suspend fun registerSelfDeviceBanIfGloballyBanned(
        deviceHash: String,
        displayName: String,
        reason: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val safeHash = deviceHash.trim().take(128)
        if (safeHash.length < 8) return Result.success(Unit)
        val path = "bannedDevices/$safeHash"
        return try {
            val ref = db.collection("bannedDevices").document(safeHash)
            val existing = runCatching { ref.get().await() }.getOrNull()
            if (existing?.exists() == true && existing.getBoolean("active") == true) {
                return Result.success(Unit)
            }
            val safeName = displayName.trim().ifBlank { "Banned User" }.take(40)
            val safeReason = reason.trim().ifBlank { "Account globally banned — device blocked from alternate logins." }.take(240)
            ref.set(
                mapOf(
                    "deviceHash" to safeHash,
                    "bannedUserId" to uid,
                    "bannedUserName" to safeName,
                    "reason" to safeReason,
                    "bannedByUid" to uid,
                    "bannedByName" to "System Device Ban",
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun syncDeviceBanForTargetUser(
        targetUserId: String,
        targetName: String,
        active: Boolean,
        reason: String,
        actorUid: String,
        actorName: String
    ) {
        val userSnap = runCatching {
            db.collection("users").document(targetUserId).get().await()
        }.getOrNull() ?: return
        val deviceHash = userSnap.getString("lastDeviceId")?.trim().orEmpty()
        if (deviceHash.length < 8) return
        val banRef = db.collection("bannedDevices").document(deviceHash)
        val existingBan = runCatching { banRef.get().await() }.getOrNull()
        val safeName = targetName.trim().ifBlank { "Member" }.take(40)
        val safeActor = actorName.trim().ifBlank { "Admin" }.take(40)
        val safeReason = reason.trim().take(240)

        if (active) {
            if (existingBan?.exists() == true) {
                banRef.update(
                    mapOf(
                        "bannedUserId" to targetUserId,
                        "bannedUserName" to safeName,
                        "reason" to safeReason.ifBlank { "Device banned with user account" },
                        "bannedByUid" to actorUid,
                        "bannedByName" to safeActor,
                        "active" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                banRef.set(
                    mapOf(
                        "deviceHash" to deviceHash,
                        "bannedUserId" to targetUserId,
                        "bannedUserName" to safeName,
                        "reason" to safeReason.ifBlank { "Device banned with user account" },
                        "bannedByUid" to actorUid,
                        "bannedByName" to safeActor,
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } else if (existingBan?.exists() == true) {
            val isActiveBan = existingBan.getBoolean("active") == true
            val hasTimedSusp = (existingBan.getLong("suspendedUntilMillis") ?: 0L) > 0L
            val hasBounceFlag = existingBan.getBoolean("bounceEvasionFlag") == true
            val hasReturningFlag = existingBan.getBoolean("returningFlagActive") == true
            if (isActiveBan || hasTimedSusp || hasBounceFlag || hasReturningFlag) {
                banRef.update(
                    mapOf(
                        "active" to false,
                        "suspendedUntilMillis" to 0L,
                        "bounceEvasionFlag" to false,
                        "returningFlagActive" to false,
                        "staffReviewStatus" to "CLEARED_BY_ADMIN",
                        "reason" to safeReason.ifBlank { "Device ban lifted by Admin" },
                        "bannedByUid" to actorUid,
                        "bannedByName" to safeActor,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    fun observeAllDeviceRecords(): Flow<List<BannedDevice>> {
        if (auth.currentUser?.uid.isNullOrBlank()) return flowOf(emptyList())
        return db.collection("bannedDevices")
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.safeToObject(BannedDevice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
            }
            .catch { emit(emptyList()) }
    }

    suspend fun syncReportedDeviceFlagForCurrentUser(
        deviceHash: String,
        displayName: String,
        reportCount: Int
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val safeHash = deviceHash.trim().take(128)
        if (safeHash.length < 16 || reportCount <= 0) return Result.success(Unit)
        val path = "bannedDevices/$safeHash"
        return try {
            val ref = db.collection("bannedDevices").document(safeHash)
            val existing = runCatching { ref.get().await() }.getOrNull()
            val safeName = displayName.trim().ifBlank { "Member" }.take(40)
            val safeReason = "Device linked to account ($safeName) with $reportCount safety report(s)."
            if (existing == null || !existing.exists()) {
                ref.set(
                    mapOf(
                        "deviceHash" to safeHash,
                        "bannedUserId" to uid,
                        "bannedUserName" to safeName,
                        "reason" to safeReason.take(240),
                        "bannedByUid" to uid,
                        "bannedByName" to "Safety Report Tracker",
                        "active" to false,
                        "reportedDeviceFlag" to true,
                        "deletedAccountFlagged" to false,
                        "priorReportCount" to reportCount,
                        "returningFlagActive" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val existingUid = existing.getString("bannedUserId").orEmpty()
                val alreadyFlagged = existing.getBoolean("reportedDeviceFlag") == true
                val existingCount = (existing.get("priorReportCount") as? Number)?.toInt() ?: 0
                if (existingUid == uid && (!alreadyFlagged || reportCount > existingCount)) {
                    ref.update(
                        mapOf(
                            "bannedUserName" to safeName,
                            "reason" to safeReason.take(240),
                            "reportedDeviceFlag" to true,
                            "priorReportCount" to maxOf(reportCount, existingCount),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Permanently deletes the current user's account and stops all active memberships.
     * If the user has any safety reports on file, preserves their moderation file and safety reports
     * under Deleted Accounts/Reports along with their username and device ID, flags their device,
     * and notifies Admins for Keep/Delete file resolution.
     */
    suspend fun deleteOwnAccount(
        deviceHash: String,
        displayName: String,
        handle: String
    ): Result<Boolean> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = currentUser.uid
        val safeHash = deviceHash.trim().take(128)
        val safeName = displayName.trim().ifBlank { "Former Member" }.take(40)
        val safeHandle = handle.trim().removePrefix("@").take(40)
        return try {
            val modRef = db.collection("userModerationFiles").document(uid)
            val modSnap = runCatching { modRef.get().await() }.getOrNull()
            val reportCount = (modSnap?.get("reportCount") as? Number)?.toInt() ?: 0
            val hasReports = modSnap != null && modSnap.exists() && reportCount > 0

            if (hasReports) {
                val nowMs = System.currentTimeMillis()
                val retainedHash = if (safeHash.length >= 16) safeHash else "dev_${uid.take(24)}".padEnd(16, '0')
                modRef.update(
                    mapOf(
                        "targetName" to safeName,
                        "deletedAccount" to true,
                        "deletedAtMillis" to nowMs,
                        "deletedDeviceHash" to retainedHash,
                        "deletedHandle" to safeHandle,
                        "deletedFileDecision" to "PENDING",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                val devRef = db.collection("bannedDevices").document(retainedHash)
                val existingDev = runCatching { devRef.get().await() }.getOrNull()
                val existingActive = existingDev?.getBoolean("active") == true
                val flagReason = "Deleted account ($safeName) had $reportCount safety report(s) on file."
                if (existingDev != null && existingDev.exists()) {
                    devRef.update(
                        mapOf(
                            "bannedUserId" to uid,
                            "bannedUserName" to safeName,
                            "reason" to flagReason.take(240),
                            "active" to existingActive,
                            "reportedDeviceFlag" to true,
                            "deletedAccountFlagged" to true,
                            "priorReportCount" to reportCount,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    devRef.set(
                        mapOf(
                            "deviceHash" to retainedHash,
                            "bannedUserId" to uid,
                            "bannedUserName" to safeName,
                            "reason" to flagReason.take(240),
                            "bannedByUid" to uid,
                            "bannedByName" to "Account Deletion Audit",
                            "active" to false,
                            "reportedDeviceFlag" to true,
                            "deletedAccountFlagged" to true,
                            "priorReportCount" to reportCount,
                            "returningFlagActive" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }

                runCatching {
                    val notifId = "del_rep_${uid.take(24)}_${nowMs}"
                    db.collection("adminNotifications").document(notifId).set(
                        mapOf(
                            "type" to AdminNotificationType.DELETED_ACCOUNT_WITH_REPORTS.name,
                            "title" to "Deleted Account Retained ($reportCount Report${if (reportCount == 1) "" else "s"})".take(120),
                            "message" to "$safeName (@${safeHandle.ifBlank { "deleted" }}) deleted their account while having $reportCount report(s). Saved under Deleted Accounts/Reports with Device ID ${retainedHash.take(12)}… — Admin can Keep or Delete the file.".take(500),
                            "createdById" to uid,
                            "createdByName" to safeName,
                            "targetUserId" to uid,
                            "targetName" to safeName,
                            "referenceId" to retainedHash,
                            "countValue" to reportCount,
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // Stop all active creator subscriptions owned by this user
            runCatching {
                val subsSnap = db.collection("creatorSubscriptions")
                    .whereEqualTo("subscriberId", uid)
                    .get()
                    .await()
                for (doc in subsSnap.documents) {
                    runCatching { doc.reference.delete().await() }
                }
            }

            // Delete public directory entry and private user profile (also terminates VOX Pro/VIP/Business membership)
            runCatching { db.collection("userDirectory").document(uid).delete().await() }
            db.collection("users").document(uid).delete().await()

            // Delete Firebase Auth user (fallback to signOut if recent re-login is required)
            val deletedAuth = runCatching { currentUser.delete().await() }.isSuccess
            if (!deletedAuth) {
                runCatching { auth.signOut() }
            }
            Result.success(hasReports)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }

    /**
     * Flags a returning user who signed in under a different account/name on a device
     * that has safety reports on record, locking their account and notifying Staff/Admin.
     */
    suspend fun flagReturningUserOnReportedDevice(
        deviceHash: String,
        returningUserName: String,
        existingRecord: BannedDevice
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val safeHash = deviceHash.trim().take(128)
        if (safeHash.length < 16) return Result.success(Unit)
        val path = "bannedDevices/$safeHash"
        return try {
            val safeName = returningUserName.trim().ifBlank { "Returning User" }.take(40)
            val devRef = db.collection("bannedDevices").document(safeHash)
            devRef.update(
                mapOf(
                    "returningUserId" to uid,
                    "returningUserName" to safeName,
                    "returningFlagActive" to true,
                    "staffReviewStatus" to "PENDING_STAFF_REVIEW",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            runCatching {
                val notifId = "ret_dev_${uid.take(20)}_${safeHash.take(16)}"
                val priorName = existingRecord.bannedUserName.ifBlank { "prior account" }
                val reports = existingRecord.priorReportCount.coerceAtLeast(1)
                db.collection("adminNotifications").document(notifId).set(
                    mapOf(
                        "type" to AdminNotificationType.RETURNING_REPORTED_DEVICE.name,
                        "title" to "Flagged Returning Device: $safeName".take(120),
                        "message" to "$safeName signed in on device ${safeHash.take(12)}… previously tied to $priorName ($reports report${if (reports == 1) "" else "s"}). Account is locked pending Staff/Admin action (Grant Access, Disable Features, or Ban).".take(500),
                        "createdById" to uid,
                        "createdByName" to safeName,
                        "targetUserId" to uid,
                        "targetName" to safeName,
                        "referenceId" to safeHash,
                        "countValue" to reports,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Admin resolves a Deleted Account / Reports moderation file by either Keeping it on record
     * or Permanently Deleting the file, its notes, associated reports, and non-banned device flag.
     */
    suspend fun adminResolveDeletedAccountFile(
        targetUserId: String,
        deviceHash: String,
        keepFile: Boolean,
        actorName: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (targetUserId.isBlank()) return Result.failure(IllegalArgumentException("Missing user ID"))
        val safeActor = actorName.trim().ifBlank { "Admin" }.take(40)
        val path = "userModerationFiles/$targetUserId"
        return try {
            val modRef = db.collection("userModerationFiles").document(targetUserId)
            val reportsSnap = runCatching {
                db.collection("safetyReports")
                    .whereEqualTo("targetUserId", targetUserId)
                    .get()
                    .await()
            }.getOrNull()

            if (keepFile) {
                modRef.update(
                    mapOf(
                        "deletedFileDecision" to "KEPT",
                        "investigationActive" to false,
                        "investigationStatus" to InvestigationStatus.RESOLVED.name,
                        "suspendedUntilMillis" to 0L,
                        "suspendedUntilInvestigationResolved" to false,
                        "lastResolvedById" to uid,
                        "lastResolvedByName" to safeActor,
                        "lastResolutionNote" to "Admin kept deleted account & device report file on record.",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                reportsSnap?.documents?.forEach { doc ->
                    if (doc.getString("status") == ReportStatus.OPEN.name) {
                        runCatching {
                            doc.reference.update(
                                mapOf(
                                    "status" to ReportStatus.RESOLVED.name,
                                    "resolutionNote" to "Deleted account — report file retained by $safeActor",
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                }
            } else {
                // Delete subcollection notes first
                runCatching {
                    val notesSnap = modRef.collection("notes").get().await()
                    notesSnap.documents.forEach { n -> runCatching { n.reference.delete().await() } }
                }
                // Delete associated safety reports
                reportsSnap?.documents?.forEach { doc ->
                    runCatching { doc.reference.delete().await() }
                }
                // Delete moderation file
                modRef.delete().await()
                // Clear device flag if device isn't under an active hard ban
                val safeHash = deviceHash.trim().take(128)
                if (safeHash.length >= 16) {
                    val devRef = db.collection("bannedDevices").document(safeHash)
                    val devSnap = runCatching { devRef.get().await() }.getOrNull()
                    if (devSnap != null && devSnap.exists() && devSnap.getBoolean("active") != true) {
                        runCatching { devRef.delete().await() }
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (keepFile) OperationType.UPDATE else OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Staff/Admin grants access to a returning user who was flagged on a reported device.
     */
    suspend fun staffGrantFlaggedDeviceAccess(
        deviceHash: String,
        actorName: String,
        note: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeHash = deviceHash.trim().take(128)
        if (safeHash.length < 16) return Result.failure(IllegalArgumentException("Invalid device ID"))
        val safeActor = actorName.trim().ifBlank { "Staff" }.take(40)
        val safeNote = note.trim().ifBlank { "Access granted after staff review." }.take(240)
        val path = "bannedDevices/$safeHash"
        return try {
            db.collection("bannedDevices").document(safeHash).update(
                mapOf(
                    "active" to false,
                    "reportedDeviceFlag" to false,
                    "returningFlagActive" to false,
                    "staffReviewStatus" to "ACCESS_GRANTED",
                    "reviewedByUid" to uid,
                    "reviewedByName" to safeActor,
                    "reviewNote" to safeNote,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Staff/Admin clears the full returning-device lockout after applying feature restrictions
     * so the user can enter with only their allowed app features enabled.
     */
    suspend fun staffMarkFlaggedDeviceRestricted(
        deviceHash: String,
        actorName: String,
        note: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeHash = deviceHash.trim().take(128)
        if (safeHash.length < 16) return Result.failure(IllegalArgumentException("Invalid device ID"))
        val safeActor = actorName.trim().ifBlank { "Staff" }.take(40)
        val safeNote = note.trim().ifBlank { "Granted restricted access with app features disabled." }.take(240)
        val path = "bannedDevices/$safeHash"
        return try {
            db.collection("bannedDevices").document(safeHash).update(
                mapOf(
                    "returningFlagActive" to false,
                    "staffReviewStatus" to "RESTRICTED",
                    "reviewedByUid" to uid,
                    "reviewedByName" to safeActor,
                    "reviewNote" to safeNote,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Staff/Admin bans a returning user and permanently bans their device.
     */
    suspend fun staffBanFlaggedReturningUser(
        deviceHash: String,
        targetUserId: String,
        targetName: String,
        actorTier: StaffTier,
        actorName: String,
        reason: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeHash = deviceHash.trim().take(128)
        if (safeHash.length < 16) return Result.failure(IllegalArgumentException("Invalid device ID"))
        val safeActor = actorName.trim().ifBlank { "Staff" }.take(40)
        val safeTarget = targetName.trim().ifBlank { "Returning User" }.take(40)
        val safeReason = reason.trim().ifBlank { "Banned by $safeActor after returning on a reported device." }.take(240)
        val path = "bannedDevices/$safeHash"
        return try {
            guardAppOwnerProtection(
                targetUserId = targetUserId,
                attemptedAction = "ban the App Owner's account or device",
                actorName = safeActor,
                actorTier = actorTier
            )?.let { return it }
            db.collection("bannedDevices").document(safeHash).update(
                mapOf(
                    "active" to true,
                    "reportedDeviceFlag" to true,
                    "returningFlagActive" to false,
                    "staffReviewStatus" to "BANNED",
                    "bannedUserId" to targetUserId.ifBlank { uid },
                    "bannedUserName" to safeTarget,
                    "reason" to safeReason,
                    "bannedByUid" to uid,
                    "bannedByName" to safeActor,
                    "reviewedByUid" to uid,
                    "reviewedByName" to safeActor,
                    "reviewNote" to safeReason,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (targetUserId.isNotBlank() && actorTier == StaffTier.ADMIN) {
                runCatching {
                    db.collection("users").document(targetUserId).update(
                        mapOf(
                            "globallyBanned" to true,
                            "suspensionReason" to safeReason,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchUserProfileOnce(targetUserId: String): Result<UserProfile?> {
        if (targetUserId.isBlank()) return Result.success(null)
        val path = "users/$targetUserId"
        return try {
            val snap = db.collection("users").document(targetUserId).get().await()
            val prof = if (snap.exists()) snap.toObject(UserProfile::class.java) else null
            Result.success(prof)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserFeatureRestrictions(
        targetUserId: String,
        actorTier: StaffTier,
        disabledFeatures: List<String>?,
        featureSuspensions: Map<String, Long>,
        reason: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (targetUserId.isBlank() || targetUserId == uid) {
            return Result.failure(IllegalArgumentException("Select another user."))
        }
        val path = "users/$targetUserId"
        return try {
            guardAppOwnerProtection(
                targetUserId = targetUserId,
                attemptedAction = "edit the App Owner's feature restrictions",
                actorTier = actorTier
            )?.let { return it }
            if (actorTier != StaffTier.ADMIN && isTargetUserBusinessAccount(targetUserId)) {
                return Result.failure(
                    IllegalStateException(
                        "Support Staff cannot edit or restrict a Business Account. Submit an App Admin approval request from the Business tab."
                    )
                )
            }
            val nowMs = System.currentTimeMillis()
            val validKeys = RestrictableFeature.entries.map { it.key }.toSet()
            val cleanSuspensions = featureSuspensions
                .filterKeys { it in validKeys }
                .filterValues { it > nowMs }
            val cleanReason = reason.trim().take(240)
            val updates = mutableMapOf<String, Any>(
                "featureSuspensions" to cleanSuspensions,
                "suspensionReason" to cleanReason,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (actorTier == StaffTier.ADMIN && disabledFeatures != null) {
                val cleanDisabled = disabledFeatures.filter { it in validKeys }.distinct()
                val dmPermDisabled = RestrictableFeature.DM.key in cleanDisabled
                val roomPermDisabled = RestrictableFeature.ENTER_ROOM.key in cleanDisabled
                val loginPermDisabled = RestrictableFeature.LOGIN.key in cleanDisabled
                updates["disabledFeatures"] = cleanDisabled
                updates["disableMessaging"] = dmPermDisabled
                updates["disableEnterRoom"] = roomPermDisabled
                updates["globallyBanned"] = loginPermDisabled
                db.collection("users").document(targetUserId).update(updates).await()
                runCatching {
                    val dirRef = db.collection("userDirectory").document(targetUserId)
                    if (dirRef.get().await().exists()) {
                        dirRef.update(
                            mapOf(
                                "disableMessaging" to dmPermDisabled,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            } else {
                // Support Staff: strictly timed feature suspensions only — never permanent disables
                db.collection("users").document(targetUserId).update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Self-applies a 24-hour PTT Live feature suspension when a user repeatedly spams
     * the PTT Live button after receiving a warning. Preserves any other active feature suspensions.
     */
    suspend fun applySelfPttSpamSuspension(
        durationMillis: Long = 24L * 60L * 60L * 1000L
    ): Result<Long> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val nowMs = System.currentTimeMillis()
            val boundedDuration = durationMillis.coerceIn(60_000L, 24L * 60L * 60L * 1000L)
            val snap = db.collection("users").document(uid).get().await()
            val existing = snap.toObject(UserProfile::class.java)?.featureSuspensions.orEmpty()
            val currentPttUntil = existing[RestrictableFeature.PTT.key] ?: 0L
            val targetUntil = maxOf(currentPttUntil + 1_000L, nowMs + boundedDuration)
            val updatedSuspensions = existing.toMutableMap().apply {
                this[RestrictableFeature.PTT.key] = targetUntil
            }
            val reason = "Suspended from PTT Live for 24 hours due to rapidly pressing the PTT Live button."
            db.collection("users").document(uid).update(
                mapOf(
                    "featureSuspensions" to updatedSuspensions,
                    "suspensionReason" to reason,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(targetUntil)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Staff (Support) or App Admin one-tap action to lift an active PTT Live suspension
     * while keeping any other active feature restrictions intact.
     */
    suspend fun liftPttSuspension(
        targetUserId: String,
        actorTier: StaffTier
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (targetUserId.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid target user."))
        }
        if (actorTier != StaffTier.ADMIN && actorTier != StaffTier.SUPPORT) {
            return Result.failure(IllegalStateException("Only Support Staff or App Admins can lift PTT suspensions."))
        }
        if (targetUserId == uid && actorTier != StaffTier.ADMIN) {
            return Result.failure(IllegalStateException("Only another staff member or App Admin can lift your PTT suspension."))
        }
        val path = "users/$targetUserId"
        return try {
            guardAppOwnerProtection(
                targetUserId = targetUserId,
                attemptedAction = "modify the App Owner's PTT restrictions",
                actorTier = actorTier
            )?.let { return it }
            val snap = db.collection("users").document(targetUserId).get().await()
            val profile = snap.toObject(UserProfile::class.java)
                ?: return Result.failure(IllegalStateException("User profile not found."))
            val nowMs = System.currentTimeMillis()
            val remainingSuspensions = profile.featureSuspensions
                .filterKeys { it != RestrictableFeature.PTT.key }
                .filterValues { it > nowMs }
            val nextReason = if (remainingSuspensions.isEmpty() && profile.suspendedUntilMillis <= nowMs) {
                ""
            } else {
                profile.suspensionReason
            }
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "featureSuspensions" to remainingSuspensions,
                    "suspensionReason" to nextReason,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recordStaffActionLog(
                category = StaffAuditCategory.MUTE,
                actionType = "PTT_UNSUSPEND",
                actionLabel = "Lifted PTT Live Suspension",
                actorId = uid,
                actorName = auth.currentUser?.displayName?.ifBlank { null } ?: actorTier.label,
                actorTier = actorTier,
                targetUserId = targetUserId,
                targetName = profile.displayName.ifBlank { "User" },
                durationLabel = "Restored",
                reason = "PTT Live access restored by staff"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Staff (Support) or App Admin quick action to suspend a user's PTT Live access for a given duration.
     */
    suspend fun suspendUserPttFeature(
        targetUserId: String,
        actorTier: StaffTier,
        durationMillis: Long = 24L * 60L * 60L * 1000L,
        reason: String = "Suspended from PTT Live by staff."
    ): Result<Long> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (targetUserId.isBlank() || targetUserId == uid) {
            return Result.failure(IllegalArgumentException("Select another user."))
        }
        if (actorTier != StaffTier.ADMIN && actorTier != StaffTier.SUPPORT) {
            return Result.failure(IllegalStateException("Only Support Staff or App Admins can suspend PTT Live."))
        }
        val path = "users/$targetUserId"
        return try {
            guardAppOwnerProtection(
                targetUserId = targetUserId,
                attemptedAction = "suspend the App Owner's PTT Live access",
                actorTier = actorTier
            )?.let { return Result.failure(it.exceptionOrNull() ?: IllegalStateException("Protected account.")) }
            val snap = db.collection("users").document(targetUserId).get().await()
            val profile = snap.toObject(UserProfile::class.java)
                ?: return Result.failure(IllegalStateException("User profile not found."))
            val nowMs = System.currentTimeMillis()
            val untilMs = nowMs + durationMillis.coerceAtLeast(60_000L)
            val nextSuspensions = profile.featureSuspensions
                .filterValues { it > nowMs }
                .toMutableMap()
                .apply {
                    this[RestrictableFeature.PTT.key] = untilMs
                }
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "featureSuspensions" to nextSuspensions,
                    "suspensionReason" to reason.trim().take(240),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recordStaffActionLog(
                category = StaffAuditCategory.MUTE,
                actionType = "PTT_SUSPEND",
                actionLabel = "Suspended PTT Live",
                actorId = uid,
                actorName = auth.currentUser?.displayName?.ifBlank { null } ?: actorTier.label,
                actorTier = actorTier,
                targetUserId = targetUserId,
                targetName = profile.displayName.ifBlank { "User" },
                durationLabel = formatDurationMinutesLabel((durationMillis / 60_000L).coerceAtLeast(1L)),
                reason = reason.trim().ifBlank { "Suspended from PTT Live by staff." }
            )
            Result.success(untilMs)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setUserMessagingDisabled(
        targetUserId: String,
        disabled: Boolean,
        actorTier: StaffTier = StaffTier.SUPPORT
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (targetUserId.isBlank() || targetUserId == uid) {
            return Result.failure(IllegalArgumentException("Select another user."))
        }
        if (actorTier != StaffTier.ADMIN) {
            return Result.failure(
                IllegalStateException(
                    "Support Staff can only apply timed feature suspensions. Permanent disables require an App Admin."
                )
            )
        }
        val path = "users/$targetUserId"
        return try {
            guardAppOwnerProtection(
                targetUserId = targetUserId,
                attemptedAction = if (disabled) "disable the App Owner's messaging" else "edit the App Owner's messaging permissions",
                actorTier = actorTier
            )?.let { return it }
            val snap = db.collection("users").document(targetUserId).get().await()
            val existing = snap.toObject(UserProfile::class.java)?.disabledFeatures.orEmpty()
            val nextDisabled = if (disabled) {
                (existing + RestrictableFeature.DM.key).distinct()
            } else {
                existing.filter { it != RestrictableFeature.DM.key }
            }
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "disableMessaging" to disabled,
                    "disabledFeatures" to nextDisabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            runCatching {
                val dirRef = db.collection("userDirectory").document(targetUserId)
                if (dirRef.get().await().exists()) {
                    dirRef.update(
                        mapOf(
                            "disableMessaging" to disabled,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun isTargetUserBusinessAccount(targetUserId: String): Boolean {
        val userSnap = runCatching { db.collection("users").document(targetUserId).get().await() }.getOrNull()
        if (userSnap != null && userSnap.exists()) {
            if (userSnap.getString("proTier").equals(ProTier.BUSINESS.name, ignoreCase = true) &&
                userSnap.getBoolean("companySubAccount") != true
            ) {
                return true
            }
        }
        val dirSnap = runCatching { db.collection("userDirectory").document(targetUserId).get().await() }.getOrNull()
        if (dirSnap != null && dirSnap.exists()) {
            if (dirSnap.getString("proTier").equals(ProTier.BUSINESS.name, ignoreCase = true) &&
                dirSnap.getBoolean("companySubAccount") != true
            ) {
                return true
            }
        }
        return false
    }

    private suspend fun reserveAddPeopleSlots(
        uid: String,
        count: Int = 1,
        bypassForAdmin: Boolean = false
    ) {
        if (bypassForAdmin || count <= 0) return
        val nowMs = System.currentTimeMillis()
        val windowMs = 10L * 60L * 1000L // 10 minutes
        val userRef = db.collection("users").document(uid)
        val snap = runCatching { userRef.get().await() }.getOrNull() ?: return
        if (!snap.exists()) return
        val raw = (snap.get("addPeopleTimestamps") as? List<*>)
            ?.mapNotNull { (it as? Number)?.toLong() }
            .orEmpty()
        val recent = raw.filter { it > nowMs - windowMs && it <= nowMs + 60_000L }.sorted()
        if (recent.size + count > 25) {
            val oldest = recent.firstOrNull() ?: nowMs
            val waitMs = (oldest + windowMs - nowMs).coerceAtLeast(1_000L)
            val waitMins = ((waitMs + 59_999L) / 60_000L).coerceAtLeast(1L)
            throw IllegalStateException(
                "Rate limit reached: You cannot add more than 25 people in 10 minutes. Please wait ${waitMins}m."
            )
        }
        val updated = (recent + List(count) { nowMs }).takeLast(30)
        runCatching {
            userRef.update(
                mapOf(
                    "addPeopleTimestamps" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    private suspend fun enforceMessagingAllowedAndAntiSpam(
        uid: String,
        senderName: String,
        senderTier: StaffTier
    ) {
        val userRef = db.collection("users").document(uid)
        val snap = runCatching { userRef.get().await() }.getOrNull()
        val nowMs = System.currentTimeMillis()
        if (snap != null && snap.exists()) {
            val prof = runCatching { snap.toObject(UserProfile::class.java) }.getOrNull()
            if (snap.getBoolean("disableMessaging") == true ||
                prof?.isFeatureRestricted(RestrictableFeature.DM, nowMs) == true
            ) {
                throw IllegalStateException(
                    prof?.featureRestrictionNotice(RestrictableFeature.DM, nowMs)
                        ?: "Your messaging has been disabled by Staff."
                )
            }
        }
        if (senderTier == StaffTier.ADMIN) return
        if (!MessageSpamTracker.checkAndRecordMessageAttempt(uid, nowMs)) return

        val existingViolations = (snap?.get("spamViolationTimestamps") as? List<*>)
            ?.mapNotNull { (it as? Number)?.toLong() }
            .orEmpty()
            .filter { it > nowMs - MessageSpamTracker.ESCALATION_WINDOW_24H_MS && it <= nowMs + 60_000L }
            .sorted()
        val updatedViolations = (existingViolations + nowMs).takeLast(20)
        val strikeNumber = updatedViolations.size
        val existingSuspendedUntil = (snap?.get("suspendedUntilMillis") as? Number)?.toLong() ?: 0L
        val safeName = senderName.trim().ifBlank { "Member" }.take(40)

        when (strikeNumber) {
            1 -> {
                runCatching {
                    userRef.update(
                        mapOf(
                            "spamViolationTimestamps" to updatedViolations,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                val warnMsg = "Spam Warning (Strike 1 of 4): You sent more than 20 messages in 30 seconds. Slow down — a 2nd offense will suspend your account for 1 hour."
                MessageSpamTracker.postSpamWarning(warnMsg)
                throw IllegalStateException(warnMsg)
            }
            2 -> {
                val untilMs = maxOf(nowMs + 1L * 60L * 60L * 1000L, existingSuspendedUntil + 1_000L)
                val reason = "Automated 1-hour suspension: 2nd message spam violation (>20 messages in 30 seconds)."
                runCatching {
                    userRef.update(
                        mapOf(
                            "spamViolationTimestamps" to updatedViolations,
                            "suspendedUntilMillis" to untilMs,
                            "suspensionReason" to reason.take(200),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                throw IllegalStateException(reason)
            }
            3 -> {
                val untilMs = maxOf(nowMs + 4L * 60L * 60L * 1000L, existingSuspendedUntil + 1_000L)
                val reason = "Automated 4-hour suspension: 3rd message spam violation (>20 messages in 30 seconds). A report has been sent to Staff."
                runCatching {
                    userRef.update(
                        mapOf(
                            "spamViolationTimestamps" to updatedViolations,
                            "suspendedUntilMillis" to untilMs,
                            "suspensionReason" to reason.take(200),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                runCatching {
                    submitAutoModSpamReport(
                        uid = uid,
                        userName = safeName,
                        details = "Automated Staff Report (3rd Strike): $safeName sent more than 20 messages in 30 seconds for a 3rd time within 24 hours. Applied 4-hour suspension."
                    )
                }
                throw IllegalStateException(reason)
            }
            else -> {
                val untilMs = maxOf(nowMs + 24L * 60L * 60L * 1000L, existingSuspendedUntil + 1_000L)
                val reason = "Automated 24-hour suspension: 4th message spam violation within 24 hours. Reported to Staff for action."
                runCatching {
                    userRef.update(
                        mapOf(
                            "spamViolationTimestamps" to updatedViolations,
                            "suspendedUntilMillis" to untilMs,
                            "suspensionReason" to reason.take(200),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                runCatching {
                    submitAutoModSpamReport(
                        uid = uid,
                        userName = safeName,
                        details = "Automated Staff Report (4th Strike — Action Required): $safeName exceeded 20 messages in 30 seconds 4+ times within 24 hours. Applied 24-hour suspension. Staff/Admin can disable messaging."
                    )
                }
                throw IllegalStateException(reason)
            }
        }
    }

    private suspend fun submitAutoModSpamReport(
        uid: String,
        userName: String,
        details: String
    ) {
        db.collection("safetyReports").document().set(
            mapOf(
                "roomId" to "AUTOMOD_SPAM",
                "roomTitle" to "Message Spam Auto-Mod",
                "roomHostId" to "SYSTEM_AUTOMOD",
                "reporterId" to uid,
                "reporterName" to "AutoMod",
                "targetUserId" to uid,
                "targetName" to userName.take(40),
                "category" to ReportCategory.SPAM_SCAM.name,
                "details" to details.take(500),
                "status" to ReportStatus.OPEN.name,
                "resolutionNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun suspendUserForMinutes(
        targetUserId: String,
        targetName: String,
        actorName: String,
        actorTier: StaffTier,
        durationMinutes: Long,
        reason: String,
        room: ChatRoom? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$targetUserId"
        return try {
            require(actorTier.isStaff()) { "Only Admin or Support staff can suspend users." }
            guardAppOwnerProtection(
                targetUserId = targetUserId,
                attemptedAction = "suspend the App Owner for ${durationMinutes}m",
                actorName = actorName,
                actorTier = actorTier
            )?.let { return it }
            if (actorTier != StaffTier.ADMIN && isTargetUserBusinessAccount(targetUserId)) {
                return Result.failure(
                    IllegalStateException(
                        "Support Staff cannot suspend a Business Account. Submit an App Admin approval request from the Business tab."
                    )
                )
            }
            require(durationMinutes in 1L..43_200L) { "Suspension duration must be between 1 minute and 30 days." }
            val untilMillis = System.currentTimeMillis() + durationMinutes * 60_000L
            val cleanReason = reason.trim().ifBlank { "Suspended for ${durationMinutes}m by $actorName" }.take(200)

            db.collection("users").document(targetUserId).update(
                mapOf(
                    "suspendedUntilMillis" to untilMillis,
                    "suspensionReason" to cleanReason,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (room != null) {
                val pRef = db.collection("rooms").document(room.id)
                    .collection("participants").document(targetUserId)
                val pSnap = pRef.get().await()
                if (pSnap.exists()) {
                    val wasInvisible = pSnap.getBoolean("invisible") == true
                    pRef.delete().await()
                    if (!wasInvisible && room.participantCount > 0L) {
                        db.collection("rooms").document(room.id).update(
                            mapOf(
                                "participantCount" to FieldValue.increment(-1L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
                writeModLog(
                    roomId = room.id,
                    actorId = uid,
                    actorName = actorName,
                    targetUserId = targetUserId,
                    targetName = targetName,
                    actionType = ModActionType.SUSPEND,
                    reason = "Suspended ${durationMinutes}m: $cleanReason"
                )
            } else {
                recordStaffActionLog(
                    category = StaffAuditCategory.BAN,
                    actionType = "SUSPEND",
                    actionLabel = "Suspended Account",
                    actorId = uid,
                    actorName = actorName,
                    actorTier = actorTier,
                    targetUserId = targetUserId,
                    targetName = targetName,
                    durationLabel = formatDurationMinutesLabel(durationMinutes),
                    reason = cleanReason
                )
            }
            if (room != null) {
                sendModNotice(
                    roomId = room.id,
                    actorName = actorName,
                    actorTier = actorTier,
                    text = "$targetName was suspended for ${durationMinutes}m by $actorName"
                )
            }

            sendUserAlert(
                targetUserId = targetUserId,
                targetName = targetName,
                senderName = actorName,
                senderTier = actorTier,
                roomId = room?.id ?: "",
                title = "Temporary Suspension (${durationMinutes}m)",
                message = cleanReason,
                severity = AlertSeverity.URGENT
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setUserBlocked(
        targetUserId: String,
        block: Boolean,
        currentBlocked: List<String>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            require(targetUserId.isNotBlank() && targetUserId != uid) { "Invalid user to block." }
            val updated = if (block) {
                (currentBlocked + targetUserId).distinct().take(100)
            } else {
                currentBlocked.filterNot { it == targetUserId }
            }
            db.collection("users").document(uid).update(
                mapOf(
                    "blockedUserIds" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val pairId = canonicalPairId(uid, targetUserId)
            // When blocking: remove from friends list so they no longer appear as a friend
            if (block) {
                runCatching {
                    val friendRef = db.collection("friendships").document(pairId)
                    if (friendRef.get().await().exists()) {
                        friendRef.delete().await()
                    }
                }
            }

            // Update 1-on-1 DM thread blockedByUserIds so incoming messages stop immediately (or resume on unblock)
            runCatching {
                val threadRef = db.collection("directThreads").document(pairId)
                val threadSnap = threadRef.get().await()
                if (threadSnap.exists()) {
                    val thread = threadSnap.toObject(DirectThread::class.java)
                    if (thread != null && !thread.isGroup) {
                        val nextBlocked = if (block) {
                            (thread.blockedByUserIds + uid).distinct()
                        } else {
                            thread.blockedByUserIds.filterNot { it == uid }
                        }
                        if (nextBlocked != thread.blockedByUserIds) {
                            val nextUnread = thread.unreadByUserIds.filterNot { it == uid }
                            threadRef.update(
                                mapOf(
                                    "blockedByUserIds" to nextBlocked,
                                    "unreadByUserIds" to nextUnread,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- ROOMS DISCOVERY & MANAGEMENT ---

    suspend fun ensureOfficialVoxChatRoomExists(): Result<Unit> {
        val path = "rooms/${ChatRoom.VOX_CHAT_ROOM_ID}"
        return try {
            requireUserId()
            val docRef = db.collection("rooms").document(ChatRoom.VOX_CHAT_ROOM_ID)
            val snap = docRef.get().await()
            if (snap.exists()) {
                return Result.success(Unit)
            }
            val payload = mapOf(
                "hostId" to ChatRoom.VOX_APP_HOST_ID,
                "hostName" to "VOX",
                "hostTier" to StaffTier.ADMIN.name,
                "title" to "VOX CHAT",
                "topic" to "Official always-open VOX community lounge",
                "category" to RoomCategory.LOUNGE.name,
                "coverKey" to RoomCoverKey.HERO.name,
                "visibility" to RoomVisibility.PUBLIC.name,
                "status" to RoomStatus.LIVE.name,
                "videoEnabled" to true,
                "autoModEnabled" to true,
                "autoModBlockMode" to false,
                "linksBlocked" to true,
                "roomLocked" to false,
                "pinLocked" to false,
                "roomPinCode" to "",
                "stageMicLocked" to false,
                "adminMicPriorityActive" to false,
                "officialVoxChat" to true,
                "hiddenFromLobby" to false,
                "maxPrivateUsers" to 0L,
                "slowModeSeconds" to 0L,
                "maxSpeakers" to 8L,
                "participantCount" to 0L,
                "moderatorIds" to listOf(ChatRoom.VOX_APP_HOST_ID),
                "bannedUserIds" to emptyList<String>(),
                "bannedNamesByUserId" to emptyMap<String, String>(),
                "bouncedUntilByUserId" to emptyMap<String, Long>(),
                "bouncedNamesByUserId" to emptyMap<String, String>(),
                "mutedUserIds" to emptyList<String>(),
                "blockedWords" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeOfficialVoxChatRoom(): Flow<ChatRoom?> = observeRoom(ChatRoom.VOX_CHAT_ROOM_ID)

    suspend fun updateOfficialVoxChatControls(
        enabled: Boolean,
        hiddenFromLobby: Boolean,
        pinLocked: Boolean,
        roomPinCode: String,
        actorName: String
    ): Result<Unit> {
        val path = "rooms/${ChatRoom.VOX_CHAT_ROOM_ID}"
        return try {
            val uid = requireUserId()
            val cleanPin = roomPinCode.filter { it.isDigit() }.take(4)
            if (pinLocked) {
                require(cleanPin.length == 4) { "VOX CHAT PIN must be exactly 4 digits." }
            }
            ensureOfficialVoxChatRoomExists()
            db.collection("rooms").document(ChatRoom.VOX_CHAT_ROOM_ID).update(
                mapOf(
                    "status" to if (enabled) RoomStatus.LIVE.name else RoomStatus.CLOSED.name,
                    "hiddenFromLobby" to hiddenFromLobby,
                    "pinLocked" to pinLocked,
                    "roomPinCode" to if (pinLocked) cleanPin else "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            runCatching {
                writeModLog(
                    roomId = ChatRoom.VOX_CHAT_ROOM_ID,
                    actorId = uid,
                    actorName = actorName,
                    targetUserId = "",
                    targetName = "VOX CHAT",
                    actionType = ModActionType.SETTINGS,
                    reason = buildString {
                        append(if (enabled) "Enabled VOX CHAT" else "Disabled VOX CHAT")
                        append(if (hiddenFromLobby) " · Hidden from Lobby" else " · Visible in Lobby")
                        append(if (pinLocked) " · PIN locked" else " · PIN unlocked")
                    }
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun isRoomAliveForLobby(room: ChatRoom, nowMs: Long): Boolean {
        if (room.statusEnum() != RoomStatus.LIVE) return false
        if (room.isOfficialVoxChatRoom()) return true
        if (room.participantCount > 0L) return true
        val createdMs = room.createdAt?.toDate()?.time ?: nowMs
        // Give newly created rooms a 15-second grace window for the host to finish joining
        return (nowMs - createdMs) < 15_000L
    }

    fun observePublicRooms(): Flow<List<ChatRoom>> = flow {
        val uid = requireUserId()
        val path = "rooms"
        emitAll(
            db.collection("rooms")
                .whereEqualTo("visibility", RoomVisibility.PUBLIC.name)
                .snapshots()
                .map { snapshot ->
                    val nowMs = System.currentTimeMillis()
                    snapshot.toObjects(
                        ChatRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                        .filter { isRoomAliveForLobby(it, nowMs) }
                        .sortedWith(
                            compareByDescending<ChatRoom> { it.isOfficialVoxChatRoom() }
                                .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyRooms(userId: String): Flow<List<ChatRoom>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Cross-user hosted rooms query denied." }
        val path = "rooms"
        emitAll(
            db.collection("rooms")
                .whereEqualTo("hostId", userId)
                .snapshots()
                .map { snapshot ->
                    val nowMs = System.currentTimeMillis()
                    snapshot.toObjects(
                        ChatRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                        .filter { isRoomAliveForLobby(it, nowMs) }
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRoom(roomId: String): Flow<ChatRoom?> = flow {
        val uid = requireUserId()
        val path = "rooms/$roomId"
        emitAll(
            db.collection("rooms").document(roomId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            ChatRoom::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createRoom(
        hostName: String,
        hostTier: StaffTier,
        title: String,
        topic: String,
        category: RoomCategory,
        coverKey: RoomCoverKey,
        visibility: RoomVisibility,
        videoEnabled: Boolean,
        autoModEnabled: Boolean,
        autoModBlockMode: Boolean,
        linksBlocked: Boolean,
        slowModeSeconds: Long,
        maxSpeakers: Long,
        pinLocked: Boolean = false,
        roomPinCode: String = "",
        maxPrivateUsers: Long = 0L
    ): Result<String> {
        var path = "rooms"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(60)
            val cleanTopic = topic.trim().take(160)
            val cleanHost = hostName.trim().ifBlank { "Host" }.take(40)
            val cleanPin = roomPinCode.filter { it.isDigit() }.take(4)
            require(cleanTitle.length >= 3) { "Room title must be at least 3 characters." }
            require(slowModeSeconds in listOf(0L, 3L, 10L, 30L)) { "Invalid slow mode interval." }
            require(maxSpeakers in 2L..12L) { "Max speakers must be between 2 and 12." }
            if (pinLocked) {
                require(cleanPin.length == 4) { "Room PIN must be exactly 4 digits." }
            }

            // Restrict non-Admin users to only 1 active public or private room at a time
            if (hostTier != StaffTier.ADMIN) {
                val existingRooms = db.collection("rooms")
                    .whereEqualTo("hostId", uid)
                    .get()
                    .await()
                val existingLive = existingRooms.documents.firstOrNull {
                    it.getString("status") == RoomStatus.LIVE.name &&
                        (it.getLong("participantCount") ?: 0L) > 0L
                }
                if (existingLive != null) {
                    val existingTitle = existingLive.getString("title").orEmpty().ifBlank { "your active room" }
                    return Result.failure(
                        IllegalStateException(
                            "You can only have 1 active public or private room at a time. Close \"$existingTitle\" before creating a new room."
                        )
                    )
                }
            }

            val docRef = db.collection("rooms").document()
            path = docRef.path

            val resolvedMaxPrivateUsers = maxPrivateUsers.takeIf { it > 0L }?.coerceIn(
                ChatRoom.FREE_MAX_PRIVATE_USERS.toLong(),
                ChatRoom.ELITE_MAX_PRIVATE_USERS.toLong()
            ) ?: ChatRoom.FREE_MAX_PRIVATE_USERS.toLong()

            val payload = mapOf(
                "hostId" to uid,
                "hostName" to cleanHost,
                "hostTier" to hostTier.name,
                "title" to cleanTitle,
                "topic" to cleanTopic,
                "category" to category.name,
                "coverKey" to coverKey.name,
                "visibility" to visibility.name,
                "status" to RoomStatus.LIVE.name,
                "videoEnabled" to videoEnabled,
                "autoModEnabled" to autoModEnabled,
                "autoModBlockMode" to autoModBlockMode,
                "linksBlocked" to linksBlocked,
                "roomLocked" to false,
                "pinLocked" to pinLocked,
                "roomPinCode" to if (pinLocked) cleanPin else "",
                "stageMicLocked" to false,
                "adminMicPriorityActive" to false,
                "officialVoxChat" to false,
                "hiddenFromLobby" to false,
                "maxPrivateUsers" to resolvedMaxPrivateUsers,
                "slowModeSeconds" to slowModeSeconds,
                "maxSpeakers" to maxSpeakers,
                "participantCount" to 0L,
                "moderatorIds" to listOf(uid),
                "bannedUserIds" to emptyList<String>(),
                "bannedNamesByUserId" to emptyMap<String, String>(),
                "bouncedUntilByUserId" to emptyMap<String, Long>(),
                "bouncedNamesByUserId" to emptyMap<String, String>(),
                "mutedUserIds" to emptyList<String>(),
                "blockedWords" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun editRoomDetails(
        room: ChatRoom,
        actorName: String,
        actorTier: StaffTier,
        newTitle: String,
        newTopic: String
    ): Result<Unit> {
        val path = "rooms/${room.id}"
        return try {
            val uid = requireUserId()
            require(room.canEditOrCloseRoom(uid, actorTier)) {
                "Only the Room Administrator or App Administrator can change or delete the room name."
            }
            val cleanTitle = newTitle.trim().take(60)
            val cleanTopic = newTopic.trim().take(160)
            val roomEditNowMs = System.currentTimeMillis()
            val roomUpdate = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "topic" to cleanTopic,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanTitle != room.title) {
                roomUpdate["previousTitle"] = room.title.take(60)
                roomUpdate["titleChangedAtMillis"] = roomEditNowMs
            }
            if (cleanTopic != room.topic) {
                roomUpdate["previousTopic"] = room.topic.take(160)
                roomUpdate["topicChangedAtMillis"] = roomEditNowMs
            }

            db.collection("rooms").document(room.id).update(roomUpdate).await()
            writeModLog(
                roomId = room.id,
                actorId = uid,
                actorName = actorName,
                targetUserId = "",
                targetName = cleanTitle.ifBlank { "Untitled Room" }.take(40),
                actionType = ModActionType.EDIT_ROOM,
                reason = if (cleanTitle.isEmpty()) "Deleted/cleared room name" else "Renamed room to \"$cleanTitle\""
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setAdminMicPriority(roomId: String, active: Boolean): Result<Unit> {
        val path = "rooms/$roomId"
        return try {
            requireUserId()
            db.collection("rooms").document(roomId).update(
                mapOf(
                    "adminMicPriorityActive" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRoomModerationSettings(
        room: ChatRoom,
        actorName: String,
        actorTier: StaffTier,
        autoModEnabled: Boolean = room.autoModEnabled,
        autoModBlockMode: Boolean = room.autoModBlockMode,
        linksBlocked: Boolean = room.linksBlocked,
        roomLocked: Boolean = room.roomLocked,
        stageMicLocked: Boolean = room.stageMicLocked,
        slowModeSeconds: Long = room.slowModeSeconds,
        videoEnabled: Boolean = room.videoEnabled,
        blockedWords: List<String> = room.blockedWords,
        actionType: ModActionType = ModActionType.SETTINGS,
        reason: String = "Updated room safety controls"
    ): Result<Unit> {
        val path = "rooms/${room.id}"
        return try {
            val uid = requireUserId()
            require(room.hasModPrivileges(uid, actorTier)) { "Moderator or staff privileges required." }
            require(slowModeSeconds in listOf(0L, 3L, 10L, 30L)) { "Invalid slow mode interval." }
            val cleanWords = blockedWords
                .map { it.trim().lowercase() }
                .filter { it.length in 2..30 }
                .distinct()
                .take(50)

            db.collection("rooms").document(room.id).update(
                mapOf(
                    "autoModEnabled" to autoModEnabled,
                    "autoModBlockMode" to autoModBlockMode,
                    "linksBlocked" to linksBlocked,
                    "roomLocked" to roomLocked,
                    "stageMicLocked" to stageMicLocked,
                    "slowModeSeconds" to slowModeSeconds,
                    "videoEnabled" to videoEnabled,
                    "blockedWords" to cleanWords,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            writeModLog(
                roomId = room.id,
                actorId = uid,
                actorName = actorName,
                targetUserId = "",
                targetName = room.displayTitle().take(40),
                actionType = actionType,
                reason = reason
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun closeRoom(roomId: String, actorName: String = "Administrator"): Result<Unit> {
        val path = "rooms/$roomId"
        return try {
            val uid = requireUserId()
            db.collection("rooms").document(roomId).update(
                mapOf(
                    "status" to RoomStatus.CLOSED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            try {
                writeModLog(
                    roomId = roomId,
                    actorId = uid,
                    actorName = actorName,
                    targetUserId = "",
                    targetName = roomId.take(40),
                    actionType = ModActionType.CLOSE_ROOM,
                    reason = "Closed live room"
                )
            } catch (_: Exception) {
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- PARTICIPANTS & STEALTH PRESENCE ---

    fun observeParticipants(roomId: String): Flow<List<RoomParticipant>> = flow {
        val uid = requireUserId()
        val path = "rooms/$roomId/participants"
        emitAll(
            db.collection("rooms").document(roomId)
                .collection("participants")
                .whereEqualTo("roomId", roomId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RoomParticipant::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<RoomParticipant> {
                            when (it.staffTierEnum()) {
                                StaffTier.ADMIN -> 0
                                StaffTier.SUPPORT -> 1
                                StaffTier.USER -> 2
                            }
                        }.thenBy {
                            when (it.roleEnum()) {
                                ParticipantRole.HOST -> 0
                                ParticipantRole.MODERATOR -> 1
                                ParticipantRole.SPEAKER -> 2
                                ParticipantRole.LISTENER -> 3
                            }
                        }.thenBy { it.joinedAt ?: Timestamp(0, 0) }
                    )
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun joinRoom(
        room: ChatRoom,
        profile: UserProfile,
        staffCapabilities: StaffCapabilities,
        enterInvisible: Boolean,
        enteredPin: String = "",
        deviceHash: String = ""
    ): Result<Boolean> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "rooms/${room.id}/participants/$uid"
        val cleanDeviceHash = deviceHash.trim().ifBlank { profile.lastDeviceId.trim() }.take(128)
        return try {
            if (!staffCapabilities.isAdmin) {
                if (profile.globallyBanned) {
                    return Result.failure(IllegalStateException("Your account is banned from entering rooms."))
                }
                if (profile.currentlySuspended()) {
                    val left = profile.remainingSuspensionLabel()
                    return Result.failure(
                        IllegalStateException("You are suspended for $left. ${profile.suspensionReason}".trim())
                    )
                }
                if (profile.disableEnterRoom) {
                    return Result.failure(IllegalStateException("Entering rooms has been disabled on your account by an Administrator."))
                }
                if (room.bannedUserIds.contains(uid)) {
                    return Result.failure(IllegalStateException("You are banned from this room."))
                }
                if (room.isBouncedOut(uid)) {
                    val left = room.remainingBounceLabel(uid)
                    return Result.failure(
                        IllegalStateException("You were bounced from this room and cannot enter for $left.")
                    )
                }
                // Bounce-Evasion Protection:
                // Only trigger if this device has an active bounce entry whose timestamp still matches
                // an active user bounce in bouncedUntilByUserId (so removing a user's bounce never
                // falsely triggers a suspension when they re-enter the room).
                val nowCheckMs = System.currentTimeMillis()
                val deviceBounceUntilMs = if (cleanDeviceHash.length >= 16) {
                    room.bouncedDevicesByHash[cleanDeviceHash] ?: 0L
                } else {
                    0L
                }
                val hasMatchingActiveBounce = deviceBounceUntilMs > nowCheckMs &&
                    room.bouncedUntilByUserId.values.any { it == deviceBounceUntilMs && it > nowCheckMs }
                if (cleanDeviceHash.length >= 16 && hasMatchingActiveBounce) {
                    val nowMs = nowCheckMs
                    val suspendUntilMs = nowMs + 5L * 24L * 60L * 60L * 1000L
                    val currentName = profile.effectiveDisplayName().trim().ifBlank { "Member" }.take(40)
                    val evasionReason = "VOX Safety Protocol Violation: Attempted to re-enter \"${room.displayTitle().take(32)}\" under another username while this device was bounced. Your device is suspended for 5 days."
                        .take(240)
                    runCatching {
                        val devRef = db.collection("bannedDevices").document(cleanDeviceHash)
                        val devSnap = devRef.get().await()
                        val existingAct = devSnap.getBoolean("active") == true
                        val existingReported = devSnap.getBoolean("reportedDeviceFlag") == true
                        val existingDeletedFlag = devSnap.getBoolean("deletedAccountFlagged") == true
                        val existingPriorCount = (devSnap.getLong("priorReportCount") ?: 0L).toInt().coerceAtLeast(1)
                        val existingSusp = devSnap.getLong("suspendedUntilMillis") ?: 0L
                        val nextSusp = maxOf(existingSusp, suspendUntilMs)
                        val payload = mutableMapOf<String, Any>(
                            "deviceHash" to cleanDeviceHash,
                            "bannedUserId" to (devSnap.getString("bannedUserId").orEmpty().ifBlank { uid }),
                            "bannedUserName" to (devSnap.getString("bannedUserName").orEmpty().ifBlank { currentName }.take(40)),
                            "reason" to evasionReason,
                            "bannedByUid" to (devSnap.getString("bannedByUid").orEmpty().ifBlank { uid }),
                            "bannedByName" to (devSnap.getString("bannedByName").orEmpty().ifBlank { "VOX Safety Protocol" }.take(40)),
                            "active" to existingAct,
                            "reportedDeviceFlag" to existingReported,
                            "deletedAccountFlagged" to existingDeletedFlag,
                            "priorReportCount" to existingPriorCount,
                            "returningUserId" to uid,
                            "returningUserName" to currentName,
                            "returningFlagActive" to true,
                            "suspendedUntilMillis" to nextSusp,
                            "bounceEvasionFlag" to true,
                            "staffReviewStatus" to "BOUNCE_EVASION_SUSPENDED",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        if (devSnap.exists()) {
                            payload["createdAt"] = devSnap.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()
                        } else {
                            payload["createdAt"] = FieldValue.serverTimestamp()
                        }
                        devRef.set(payload).await()
                    }
                    val reportId = runCatching {
                        recordAutoModReportAndUserFile(
                            uid = uid,
                            targetName = currentName,
                            roomId = "BOUNCE_EVASION_${room.id.take(36)}",
                            roomTitle = "Bounce Evasion (5-Day Device Suspension)",
                            category = ReportCategory.OTHER,
                            reportDetails = "VOX Safety Protocol Violation: $currentName attempted to re-enter \"${room.displayTitle().take(36)}\" from a bounced device (${cleanDeviceHash.take(12)}…) under another account/username. Device suspended for 5 days.",
                            noteReason = evasionReason,
                            suspendUntilMillis = suspendUntilMs,
                            suspendReason = evasionReason
                        )
                    }.getOrDefault("")
                    runCatching {
                        db.collection("adminNotifications").document().set(
                            mapOf(
                                "type" to AdminNotificationType.BOUNCE_EVASION_DEVICE_SUSPENSION.name,
                                "title" to "Bounce Evasion (5-Day Ban): $currentName".take(120),
                                "message" to "$currentName tried to re-enter \"${room.displayTitle().take(36)}\" using a different account on a bounced device (${cleanDeviceHash.take(12)}…). Device was suspended for 5 days per VOX safety protocol. Staff can lift this ban in Safety Center.".take(500),
                                "createdById" to uid,
                                "createdByName" to currentName,
                                "targetUserId" to uid,
                                "targetName" to currentName,
                                "referenceId" to cleanDeviceHash.take(260),
                                "countValue" to 1,
                                "read" to false,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                    return Result.failure(IllegalStateException(evasionReason))
                }
            }
            if (room.isOfficialVoxChatRoom() && room.statusEnum() != RoomStatus.LIVE && !staffCapabilities.isAdmin) {
                return Result.failure(IllegalStateException("VOX CHAT is currently disabled by an Administrator."))
            }
            if (room.roomLocked && !room.hasModPrivileges(uid, staffCapabilities.tier)) {
                return Result.failure(IllegalStateException("This room is currently locked by moderators."))
            }
            val cleanPin = enteredPin.filter { it.isDigit() }.take(4)
            if (room.requiresPinForUser(uid, staffCapabilities.tier) && cleanPin != room.roomPinCode) {
                return Result.failure(IllegalStateException("A valid 4-digit room PIN is required to enter."))
            }

            val actuallyInvisible = enterInvisible && room.canEnterInvisibleInRoom(uid, staffCapabilities)
            val participantRef = db.collection("rooms").document(room.id)
                .collection("participants").document(uid)
            val existingSnap = participantRef.get().await()

            // Room Join Flood Protection:
            // A non-admin user cannot join the same room more than 3 times in 1 minute.
            // 1st offense -> 24-hour bounce from that room + report filed in user's moderation file.
            // 2nd+ offense -> 5-day app suspension + report in user's file + Admin notification.
            if (!staffCapabilities.isAdmin && !existingSnap.exists()) {
                val nowMs = System.currentTimeMillis()
                if (RoomJoinFloodTracker.recordAndCheckExceeded(uid, room.id, nowMs)) {
                    RoomJoinFloodTracker.clearForUserRoom(uid, room.id)
                    val floodUserName = profile.effectiveDisplayName().trim().ifBlank { "Member" }.take(40)
                    val priorFloodOffenses = runCatching {
                        db.collection("safetyReports")
                            .whereEqualTo("reporterId", uid)
                            .get()
                            .await()
                            .documents
                            .count { it.getString("roomId") == "AUTOMOD_ROOM_FLOOD" }
                    }.getOrDefault(0)

                    if (priorFloodOffenses == 0) {
                        val bounceUntilMs = nowMs + 24L * 60L * 60L * 1000L
                        runCatching {
                            val roomRef = db.collection("rooms").document(room.id)
                            val roomSnap = roomRef.get().await()
                            val updatedBounced = ((roomSnap.get("bouncedUntilByUserId") as? Map<*, *>)
                                ?.mapNotNull { (k, v) ->
                                    val key = k as? String ?: return@mapNotNull null
                                    val num = (v as? Number)?.toLong() ?: return@mapNotNull null
                                    key to num
                                }?.toMap().orEmpty() + (uid to bounceUntilMs))
                            val updatedNames = ((roomSnap.get("bouncedNamesByUserId") as? Map<*, *>)
                                ?.mapNotNull { (k, v) ->
                                    val key = k as? String ?: return@mapNotNull null
                                    val value = v as? String ?: return@mapNotNull null
                                    key to value
                                }?.toMap().orEmpty() + (uid to floodUserName))
                            val floodUpdate = mutableMapOf<String, Any>(
                                "bouncedUntilByUserId" to updatedBounced,
                                "bouncedNamesByUserId" to updatedNames,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                            if (cleanDeviceHash.length >= 16) {
                                val updatedDevices = ((roomSnap.get("bouncedDevicesByHash") as? Map<*, *>)
                                    ?.mapNotNull { (k, v) ->
                                        val key = k as? String ?: return@mapNotNull null
                                        val num = (v as? Number)?.toLong() ?: return@mapNotNull null
                                        if (num > nowMs) key to num else null
                                    }?.toMap().orEmpty() + (cleanDeviceHash to bounceUntilMs))
                                    .entries
                                    .sortedByDescending { it.value }
                                    .take(100)
                                    .associate { it.key to it.value }
                                floodUpdate["bouncedDevicesByHash"] = updatedDevices
                            }
                            roomRef.update(floodUpdate).await()
                        }
                        runCatching {
                            sendMessage(
                                roomId = room.id,
                                senderName = "VOX AutoMod",
                                senderRole = ParticipantRole.MODERATOR,
                                senderTier = staffCapabilities.tier,
                                text = "$floodUserName was bounced for 24 hours (joined this room more than 3 times in 1 minute).",
                                messageType = MessageType.MOD_NOTICE,
                                flaggedByAutoMod = false,
                                displayedSenderTier = StaffTier.USER
                            )
                        }
                        runCatching {
                            recordAutoModReportAndUserFile(
                                uid = uid,
                                targetName = floodUserName,
                                roomId = "AUTOMOD_ROOM_FLOOD",
                                roomTitle = "Room Flood Bounce (24h)",
                                category = ReportCategory.SPAM_SCAM,
                                reportDetails = "AutoMod 1st Offense: $floodUserName tried to join \"${room.title.take(36)}\" more than 3 times in 1 minute. Bounced from the room for 24 hours.",
                                noteReason = "Room join flood (1st offense): Attempted >3 joins in 1 minute to \"${room.title.take(36)}\". Bounced for 24 hours."
                            )
                        }
                        return Result.failure(
                            IllegalStateException(
                                "You cannot join the same room more than 3 times in 1 minute. You have been bounced from this room for 24 hours and a report has been added to your account file. A 2nd offense will suspend your account for 5 days."
                            )
                        )
                    } else {
                        val suspendUntilMs = nowMs + 5L * 24L * 60L * 60L * 1000L
                        val suspendReason = "Suspended for 5 days: Repeated room join flooding (2nd offense — joined \"${room.title.take(36)}\" more than 3 times in 1 minute)."
                            .take(195)
                        runCatching {
                            val userRef = db.collection("users").document(uid)
                            val userSnap = userRef.get().await()
                            val existingSpamTs = (userSnap.get("spamViolationTimestamps") as? List<*>)
                                ?.mapNotNull { (it as? Number)?.toLong() }
                                .orEmpty()
                            val nextSpamTs = (existingSpamTs + nowMs).takeLast(20)
                            userRef.update(
                                mapOf(
                                    "spamViolationTimestamps" to nextSpamTs,
                                    "suspendedUntilMillis" to suspendUntilMs,
                                    "suspensionReason" to suspendReason,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                        val reportId = runCatching {
                            recordAutoModReportAndUserFile(
                                uid = uid,
                                targetName = floodUserName,
                                roomId = "AUTOMOD_ROOM_FLOOD",
                                roomTitle = "5-Day Auto-Suspension (Room Flood #2)",
                                category = ReportCategory.SPAM_SCAM,
                                reportDetails = "AutoMod 2nd Offense: $floodUserName joined \"${room.title.take(36)}\" more than 3 times in 1 minute. Automatically suspended from the app for 5 days.",
                                noteReason = "Room join flood (2nd offense): Automatically suspended from app for 5 days. Administrator notified for corrective action.",
                                suspendUntilMillis = suspendUntilMs,
                                suspendReason = suspendReason
                            )
                        }.getOrDefault("")
                        runCatching {
                            db.collection("adminNotifications").document().set(
                                mapOf(
                                    "type" to AdminNotificationType.AUTOMOD_ROOM_FLOOD_SUSPENSION.name,
                                    "title" to "5-Day Auto-Suspension: $floodUserName".take(120),
                                    "message" to "$floodUserName triggered a 2nd room join flood offense (>3 joins in 1 minute in \"${room.title.take(36)}\") and was automatically suspended for 5 days. Review or remove suspension in the Admin Console.".take(500),
                                    "createdById" to uid,
                                    "createdByName" to floodUserName,
                                    "targetUserId" to uid,
                                    "targetName" to floodUserName,
                                    "referenceId" to reportId.take(260),
                                    "countValue" to (priorFloodOffenses + 1),
                                    "read" to false,
                                    "createdAt" to FieldValue.serverTimestamp(),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                        return Result.failure(
                            IllegalStateException(
                                "2nd Room Join Flood Offense: Your account has been suspended for 5 days and an Administrator has been notified for corrective action."
                            )
                        )
                    }
                }
            }

            // Enforce Public/Private Chat Room user limits by host membership tier:
            // Free = 25, VOX Pro = 50, VIP Pro = 75, Staff/Admin = 100
            if (!existingSnap.exists() &&
                !room.officialVoxChat &&
                !actuallyInvisible &&
                !staffCapabilities.isAdmin &&
                room.hostId != uid
            ) {
                val hostDir = runCatching {
                    db.collection("userDirectory").document(room.hostId).get().await()
                        .toObject(DirectoryEntry::class.java)
                }.getOrNull()
                val hostCap = hostDir?.maxPrivateRoomUsers() ?: ChatRoom.FREE_MAX_PRIVATE_USERS
                val maxRoomUsers = room.maxPrivateUsers.toInt()
                    .takeIf { it > 0 }
                    ?.coerceAtMost(hostCap)
                    ?: hostCap
                if (room.participantCount >= maxRoomUsers) {
                    val roomKind = if (room.visibilityEnum() == RoomVisibility.PRIVATE) "private" else "public"
                    return Result.failure(
                        IllegalStateException(
                            "This $roomKind chat room is full ($maxRoomUsers/$maxRoomUsers users). Public/Private chat room limits: Free (25), VOX Pro (50), VIP Pro (75)."
                        )
                    )
                }
            }

            val assignedRole = when {
                room.hostId == uid -> ParticipantRole.HOST
                actuallyInvisible -> ParticipantRole.LISTENER
                room.moderatorIds.contains(uid) && !staffCapabilities.isStaff -> ParticipantRole.MODERATOR
                else -> ParticipantRole.SPEAKER
            }
            val isMuted = room.mutedUserIds.contains(uid)

            val effectiveName = profile.effectiveDisplayName().trim().ifBlank { "Guest" }.take(40)
            val displayedTier = profile.displayedStaffTier(staffCapabilities.tier)
            if (!existingSnap.exists()) {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "roomId" to room.id,
                    "displayName" to effectiveName,
                    "avatarColorHex" to profile.avatarColorHex,
                    "role" to assignedRole.name,
                    "staffTier" to displayedTier.name,
                    "invisible" to actuallyInvisible,
                    "micActive" to false,
                    "camActive" to false,
                    "handRaised" to false,
                    "mutedByMod" to isMuted,
                    "speakingLevel" to 0.0,
                    "joinedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanPin.length == 4) {
                    payload["enteredPin"] = cleanPin
                }
                if (cleanDeviceHash.isNotEmpty()) {
                    payload["deviceHash"] = cleanDeviceHash
                }
                participantRef.set(payload).await()

                if (!actuallyInvisible) {
                    db.collection("rooms").document(room.id).update(
                        mapOf(
                            "participantCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    if (!isMuted) {
                        runCatching {
                            sendMessage(
                                roomId = room.id,
                                senderName = effectiveName,
                                senderRole = assignedRole,
                                senderTier = staffCapabilities.tier,
                                text = "$effectiveName joined the room",
                                messageType = MessageType.JOIN_LEAVE,
                                flaggedByAutoMod = false,
                                displayedSenderTier = displayedTier
                            )
                        }
                    }
                }
            } else {
                val prevInvisible = existingSnap.getBoolean("invisible") == true
                participantRef.update(
                    mapOf(
                        "displayName" to effectiveName,
                        "avatarColorHex" to profile.avatarColorHex,
                        "staffTier" to displayedTier.name,
                        "invisible" to actuallyInvisible,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                if (prevInvisible && !actuallyInvisible) {
                    db.collection("rooms").document(room.id).update(
                        mapOf(
                            "participantCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    if (!isMuted) {
                        runCatching {
                            sendMessage(
                                roomId = room.id,
                                senderName = effectiveName,
                                senderRole = assignedRole,
                                senderTier = staffCapabilities.tier,
                                text = "$effectiveName joined the room",
                                messageType = MessageType.JOIN_LEAVE,
                                flaggedByAutoMod = false,
                                displayedSenderTier = displayedTier
                            )
                        }
                    }
                } else if (!prevInvisible && actuallyInvisible && room.participantCount > 0L) {
                    db.collection("rooms").document(room.id).update(
                        mapOf(
                            "participantCount" to FieldValue.increment(-1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(actuallyInvisible)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleInvisibleInRoom(
        room: ChatRoom,
        makeInvisible: Boolean,
        staffCapabilities: StaffCapabilities
    ): Result<Boolean> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "rooms/${room.id}/participants/$uid"
        return try {
            if (makeInvisible) {
                require(room.canEnterInvisibleInRoom(uid, staffCapabilities)) {
                    "Invisible mode is only available for this room's Admin or authorized staff."
                }
            }
            val pRef = db.collection("rooms").document(room.id)
                .collection("participants").document(uid)
            val snap = pRef.get().await()
            if (!snap.exists()) return Result.success(makeInvisible)
            val wasInvisible = snap.getBoolean("invisible") == true
            if (wasInvisible == makeInvisible) return Result.success(makeInvisible)

            val updates = mutableMapOf<String, Any>(
                "invisible" to makeInvisible,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (makeInvisible) {
                if (!staffCapabilities.isAdmin) {
                    updates["micActive"] = false
                    updates["speakingLevel"] = 0.0
                }
                updates["camActive"] = false
                updates["handRaised"] = false
            }
            pRef.update(updates).await()

            if (makeInvisible && room.participantCount > 0L) {
                db.collection("rooms").document(room.id).update(
                    mapOf(
                        "participantCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else if (!makeInvisible) {
                db.collection("rooms").document(room.id).update(
                    mapOf(
                        "participantCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(makeInvisible)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveRoom(roomId: String, currentParticipantCount: Long, wasInvisible: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val path = "rooms/$roomId/participants/$uid"
        return try {
            val roomRef = db.collection("rooms").document(roomId)
            val participantRef = roomRef.collection("participants").document(uid)
            val snap = participantRef.get().await()
            val participantName = snap.getString("displayName")?.trim()?.takeIf { it.isNotBlank() } ?: "Member"
            val participantRole = ParticipantRole.fromRaw(snap.getString("role").orEmpty())
            val participantTier = StaffTier.fromRaw(snap.getString("staffTier"))
            val wasMutedByMod = snap.getBoolean("mutedByMod") == true
            val docInvisible = if (snap.exists()) {
                val inv = snap.getBoolean("invisible") == true || wasInvisible
                participantRef.delete().await()
                inv
            } else {
                wasInvisible
            }

            val roomSnap = runCatching { roomRef.get().await() }.getOrNull()
            if (roomSnap == null || !roomSnap.exists()) {
                return Result.success(Unit)
            }
            val isOfficial = roomId == ChatRoom.VOX_CHAT_ROOM_ID ||
                roomSnap.getBoolean("officialVoxChat") == true
            val roomIsLive = roomSnap.getString("status") == RoomStatus.LIVE.name
            val liveCount = roomSnap.getLong("participantCount") ?: currentParticipantCount

            suspend fun broadcastLeaveNoticeIfEligible() {
                if (snap.exists() && !docInvisible && !wasMutedByMod && roomIsLive) {
                    runCatching {
                        val msgRef = roomRef.collection("messages").document()
                        msgRef.set(
                            mapOf(
                                "roomId" to roomId,
                                "senderId" to uid,
                                "senderName" to participantName.take(40),
                                "senderRole" to participantRole.name,
                                "senderTier" to participantTier.name,
                                "text" to "$participantName left the room".take(500),
                                "messageType" to MessageType.JOIN_LEAVE.name,
                                "flaggedByAutoMod" to false,
                                "deletedByMod" to false,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }

            if (isOfficial) {
                // Official VOX CHAT stays open even with 0 users
                broadcastLeaveNoticeIfEligible()
                if (snap.exists() && !docInvisible && liveCount > 0L) {
                    roomRef.update(
                        mapOf(
                            "participantCount" to FieldValue.increment(-1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else {
                val remainingSnap = runCatching {
                    roomRef.collection("participants")
                        .whereEqualTo("roomId", roomId)
                        .get()
                        .await()
                }.getOrNull()
                val remainingVisible = remainingSnap?.documents?.count {
                    it.getBoolean("invisible") != true
                } ?: (liveCount - if (snap.exists() && !docInvisible) 1L else 0L).toInt().coerceAtLeast(0)
                val remainingTotal = remainingSnap?.size() ?: remainingVisible

                if (remainingTotal == 0 || remainingVisible == 0) {
                    // Auto-remove any regular room once it reaches 0 users
                    val deleted = runCatching { roomRef.delete().await() }.isSuccess
                    if (!deleted) {
                        runCatching {
                            roomRef.update(
                                mapOf(
                                    "status" to RoomStatus.CLOSED.name,
                                    "participantCount" to 0L,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                } else {
                    broadcastLeaveNoticeIfEligible()
                    if (snap.exists() && !docInvisible && liveCount > 0L) {
                        roomRef.update(
                            mapOf(
                                "participantCount" to FieldValue.increment(-1L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSelfMediaState(
        roomId: String,
        micActive: Boolean,
        camActive: Boolean,
        handRaised: Boolean,
        speakingLevel: Double
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "rooms/$roomId/participants/$uid"
        return try {
            val clampedLevel = speakingLevel.coerceIn(0.0, 1.0)
            db.collection("rooms").document(roomId)
                .collection("participants").document(uid)
                .update(
                    mapOf(
                        "micActive" to micActive,
                        "camActive" to camActive,
                        "handRaised" to handRaised,
                        "speakingLevel" to clampedLevel,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- MODERATION ACTIONS (BOUNCE, MUTE, KICK, BAN, ROLE) ---

    private suspend fun resolveRealStaffTier(targetUserId: String): StaffTier {
        if (targetUserId.isBlank()) return StaffTier.USER
        val snap = runCatching {
            db.collection("staffRoles").document(targetUserId).get().await()
        }.getOrNull()
        return StaffTier.fromRaw(snap?.getString("staffTier"))
    }

    suspend fun setParticipantMuted(
        room: ChatRoom,
        targetUserId: String,
        targetName: String,
        actorName: String,
        actorTier: StaffTier,
        mute: Boolean,
        reason: String
    ): Result<Unit> {
        val path = "rooms/${room.id}"
        return try {
            val uid = requireUserId()
            require(room.hasModPrivileges(uid, actorTier)) { "Moderator or staff privileges required." }
            if (actorTier.isStaff()) {
                guardAppOwnerProtection(
                    targetUserId = targetUserId,
                    attemptedAction = if (mute) "mute the App Owner in room ${room.title}" else "change the App Owner's room mute status",
                    actorName = actorName,
                    actorTier = actorTier
                )?.let { return it }
            }
            require(targetUserId != room.hostId || actorTier.isStaff()) { "Cannot mute the room host." }
            val targetRealTier = resolveRealStaffTier(targetUserId)
            require(!targetRealTier.isAdmin()) { "Cannot mute an App Administrator." }
            require(!targetRealTier.isStaff() || actorTier.isAdmin()) {
                "Room Admins cannot mute VOX Support Staff or Admins."
            }

            val updatedMuted = if (mute) {
                (room.mutedUserIds + targetUserId).distinct().take(100)
            } else {
                room.mutedUserIds.filterNot { it == targetUserId }
            }
            db.collection("rooms").document(room.id).update(
                mapOf(
                    "mutedUserIds" to updatedMuted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val participantRef = db.collection("rooms").document(room.id)
                .collection("participants").document(targetUserId)
            if (participantRef.get().await().exists()) {
                participantRef.update(
                    mapOf(
                        "mutedByMod" to mute,
                        "micActive" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            writeModLog(
                roomId = room.id,
                actorId = uid,
                actorName = actorName,
                targetUserId = targetUserId,
                targetName = targetName,
                actionType = if (mute) ModActionType.MUTE else ModActionType.UNMUTE,
                reason = reason
            )
            sendModNotice(
                roomId = room.id,
                actorName = actorName,
                actorTier = actorTier,
                text = if (mute) "$targetName was muted by $actorName" else "$targetName was unmuted by $actorName"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setParticipantRole(
        room: ChatRoom,
        targetUserId: String,
        targetName: String,
        actorName: String,
        actorTier: StaffTier,
        newRole: ParticipantRole
    ): Result<Unit> {
        val path = "rooms/${room.id}/participants/$targetUserId"
        return try {
            val uid = requireUserId()
            require(room.hasModPrivileges(uid, actorTier)) { "Moderator or staff privileges required." }
            require(targetUserId != room.hostId) { "Cannot change host role." }
            val targetRealTier = resolveRealStaffTier(targetUserId)
            require(!targetRealTier.isAdmin()) { "Cannot change an App Administrator's room role." }
            if (newRole == ParticipantRole.MODERATOR) {
                require(!targetRealTier.isStaff()) {
                    "VOX Support Staff and App Admins cannot be assigned as Room Co-Admins."
                }
            }
            require(!targetRealTier.isStaff() || actorTier.isAdmin()) {
                "Room Admins cannot modify VOX Support Staff or Admins."
            }

            if (newRole == ParticipantRole.MODERATOR || room.moderatorIds.contains(targetUserId)) {
                require(room.canManageCoAdmins(uid, actorTier)) {
                    "Only the Room Administrator or App Administrator can add or remove Room Co-Admins."
                }
                val updatedMods = if (newRole == ParticipantRole.MODERATOR) {
                    (room.moderatorIds + targetUserId).distinct().take(20)
                } else {
                    room.moderatorIds.filterNot { it == targetUserId }
                }
                db.collection("rooms").document(room.id).update(
                    mapOf(
                        "moderatorIds" to updatedMods,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val participantRef = db.collection("rooms").document(room.id)
                .collection("participants").document(targetUserId)
            if (participantRef.get().await().exists()) {
                participantRef.update(
                    mapOf(
                        "role" to newRole.name,
                        "handRaised" to false,
                        "micActive" to false,
                        "camActive" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val action = when (newRole) {
                ParticipantRole.MODERATOR -> ModActionType.PROMOTE_MOD
                ParticipantRole.SPEAKER -> ModActionType.SETTINGS
                ParticipantRole.LISTENER -> ModActionType.DEMOTE_MOD
                ParticipantRole.HOST -> ModActionType.SETTINGS
            }
            writeModLog(
                roomId = room.id,
                actorId = uid,
                actorName = actorName,
                targetUserId = targetUserId,
                targetName = targetName,
                actionType = action,
                reason = "Role changed to ${newRole.label}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun bounceParticipant(
        room: ChatRoom,
        targetUserId: String,
        targetName: String,
        actorName: String,
        actorTier: StaffTier,
        reason: String
    ): Result<Unit> {
        val path = "rooms/${room.id}/participants/$targetUserId"
        return try {
            val uid = requireUserId()
            require(room.hasModPrivileges(uid, actorTier)) { "Moderator or staff privileges required." }
            if (actorTier.isStaff()) {
                guardAppOwnerProtection(
                    targetUserId = targetUserId,
                    attemptedAction = "bounce the App Owner from room ${room.title}",
                    actorName = actorName,
                    actorTier = actorTier
                )?.let { return it }
            }
            require(targetUserId != room.hostId || actorTier.isStaff()) { "Cannot bounce the room host." }
            val targetRealTier = resolveRealStaffTier(targetUserId)
            require(!targetRealTier.isAdmin()) { "Cannot remove an App Administrator from the room." }
            require(!targetRealTier.isStaff() || actorTier.isAdmin()) {
                "Room Admins cannot remove VOX Support Staff or Admins from the room."
            }

            val participantRef = db.collection("rooms").document(room.id)
                .collection("participants").document(targetUserId)
            val snap = participantRef.get().await()
            val bouncedDeviceHash = snap.getString("deviceHash").orEmpty().trim().take(128)
            if (snap.exists()) {
                val wasInvisible = snap.getBoolean("invisible") == true
                participantRef.delete().await()
                if (!wasInvisible && room.participantCount > 0L) {
                    db.collection("rooms").document(room.id).update(
                        mapOf(
                            "participantCount" to FieldValue.increment(-1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // Any bounce from a chat room imposes a 24-hour lockout & records the user's device ID
            // so they cannot evade the bounce by returning under another username.
            val nowMs = System.currentTimeMillis()
            val bounceUntilMs = nowMs + 24L * 60L * 60L * 1000L
            val updatedBounces = room.bouncedUntilByUserId
                .filterValues { it > nowMs }
                .toMutableMap()
                .apply { put(targetUserId, bounceUntilMs) }
                .entries
                .sortedByDescending { it.value }
                .take(100)
                .associate { it.key to it.value }
            val updatedBounceNames = room.bouncedNamesByUserId
                .filterKeys { updatedBounces.containsKey(it) }
                .toMutableMap()
                .apply { put(targetUserId, targetName.trim().ifBlank { "Member" }.take(40)) }
            val roomBounceUpdate = mutableMapOf<String, Any>(
                "bouncedUntilByUserId" to updatedBounces,
                "bouncedNamesByUserId" to updatedBounceNames,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val resolvedBounceDeviceHash = if (bouncedDeviceHash.length >= 16) {
                bouncedDeviceHash
            } else if (actorTier.isStaff()) {
                runCatching {
                    db.collection("users").document(targetUserId).get().await()
                        .getString("lastDeviceId").orEmpty().trim().take(128)
                }.getOrDefault("")
            } else {
                ""
            }
            if (resolvedBounceDeviceHash.length >= 16) {
                val updatedBounceDevices = room.bouncedDevicesByHash
                    .filterValues { it > nowMs }
                    .toMutableMap()
                    .apply { put(resolvedBounceDeviceHash, bounceUntilMs) }
                    .entries
                    .sortedByDescending { it.value }
                    .take(100)
                    .associate { it.key to it.value }
                roomBounceUpdate["bouncedDevicesByHash"] = updatedBounceDevices
            }
            db.collection("rooms").document(room.id).update(roomBounceUpdate).await()

            writeModLog(
                roomId = room.id,
                actorId = uid,
                actorName = actorName,
                targetUserId = targetUserId,
                targetName = targetName,
                actionType = ModActionType.BOUNCE,
                reason = reason.ifBlank { "Bounced for 24 hours by $actorName" }
            )
            sendModNotice(
                roomId = room.id,
                actorName = actorName,
                actorTier = actorTier,
                text = "$targetName was bounced from the room for 24 hours"
            )
            if (actorTier.isStaff()) {
                sendUserAlert(
                    targetUserId = targetUserId,
                    targetName = targetName,
                    senderName = actorName,
                    senderTier = actorTier,
                    roomId = room.id,
                    title = "Bounced for 24 Hours",
                    message = reason.ifBlank {
                        "You were bounced from ${room.displayTitle().take(36)} by $actorName. You cannot enter this room for 24 hours."
                    },
                    severity = AlertSeverity.WARNING
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun removeBounce(
        room: ChatRoom,
        targetUserId: String,
        targetName: String,
        actorName: String,
        actorTier: StaffTier
    ): Result<Unit> {
        val path = "rooms/${room.id}"
        return try {
            val uid = requireUserId()
            require(room.canManageBansAndBounces(uid, actorTier)) {
                "Only the Room Administrator or App Administrator can remove a room bounce."
            }
            val nowMs = System.currentTimeMillis()
            val roomRef = db.collection("rooms").document(room.id)
            val freshSnap = runCatching { roomRef.get().await() }.getOrNull()
            val currentBounces = (freshSnap?.get("bouncedUntilByUserId") as? Map<*, *>)
                ?.mapNotNull { (k, v) ->
                    val key = k as? String ?: return@mapNotNull null
                    val num = (v as? Number)?.toLong() ?: return@mapNotNull null
                    key to num
                }?.toMap() ?: room.bouncedUntilByUserId
            val currentBounceNames = (freshSnap?.get("bouncedNamesByUserId") as? Map<*, *>)
                ?.mapNotNull { (k, v) ->
                    val key = k as? String ?: return@mapNotNull null
                    val value = v as? String ?: return@mapNotNull null
                    key to value
                }?.toMap() ?: room.bouncedNamesByUserId
            val currentBounceDevices = (freshSnap?.get("bouncedDevicesByHash") as? Map<*, *>)
                ?.mapNotNull { (k, v) ->
                    val key = k as? String ?: return@mapNotNull null
                    val num = (v as? Number)?.toLong() ?: return@mapNotNull null
                    key to num
                }?.toMap() ?: room.bouncedDevicesByHash

            val targetBounceUntil = currentBounces[targetUserId]
            val updatedBounces = currentBounces
                .filter { (k, v) -> k != targetUserId && v > nowMs }
            val updatedBounceNames = currentBounceNames
                .filterKeys { updatedBounces.containsKey(it) }
            val targetDeviceHash = if (actorTier.isStaff()) {
                runCatching {
                    db.collection("users").document(targetUserId).get().await()
                        .getString("lastDeviceId").orEmpty().trim().take(128)
                }.getOrDefault("")
            } else {
                ""
            }
            val remainingBounceTimestamps = updatedBounces.values.toSet()
            val updatedBounceDevices = if (updatedBounces.isEmpty()) {
                emptyMap()
            } else {
                currentBounceDevices.filter { (hash, untilMs) ->
                    untilMs > nowMs &&
                        (targetDeviceHash.isBlank() || hash != targetDeviceHash) &&
                        (targetBounceUntil == null || untilMs != targetBounceUntil) &&
                        untilMs in remainingBounceTimestamps
                }
            }
            roomRef.update(
                mapOf(
                    "bouncedUntilByUserId" to updatedBounces,
                    "bouncedNamesByUserId" to updatedBounceNames,
                    "bouncedDevicesByHash" to updatedBounceDevices,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            RoomJoinFloodTracker.clearForUserRoom(targetUserId, room.id)
            val safeName = targetName.ifBlank { currentBounceNames[targetUserId].orEmpty().ifBlank { targetUserId.take(16) } }
            writeModLog(
                roomId = room.id,
                actorId = uid,
                actorName = actorName,
                targetUserId = targetUserId,
                targetName = safeName,
                actionType = ModActionType.UNBOUNCE,
                reason = "24-hour bounce removed by $actorName"
            )
            sendModNotice(
                roomId = room.id,
                actorName = actorName,
                actorTier = actorTier,
                text = "$safeName's bounce was removed by $actorName"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRoomPinLock(
        room: ChatRoom,
        pinLocked: Boolean,
        pinCode: String,
        actorName: String,
        actorTier: StaffTier
    ): Result<Unit> {
        val path = "rooms/${room.id}"
        return try {
            val uid = requireUserId()
            require(room.canManagePinLock(uid, actorTier)) {
                "Only the Room Administrator or App Administrator can set a room PIN."
            }
            val cleanPin = pinCode.filter { it.isDigit() }.take(4)
            if (pinLocked) {
                require(cleanPin.length == 4) { "Room PIN must be exactly 4 digits." }
            }
            db.collection("rooms").document(room.id).update(
                mapOf(
                    "pinLocked" to pinLocked,
                    "roomPinCode" to if (pinLocked) cleanPin else "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeModLog(
                roomId = room.id,
                actorId = uid,
                actorName = actorName,
                targetUserId = "",
                targetName = "",
                actionType = ModActionType.PIN_LOCK,
                reason = if (pinLocked) "4-digit PIN lock enabled by $actorName" else "Room PIN lock removed by $actorName"
            )
            sendModNotice(
                roomId = room.id,
                actorName = actorName,
                actorTier = actorTier,
                text = if (pinLocked) "Room is now protected by a 4-digit PIN" else "Room PIN lock was removed"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun kickOrBanParticipant(
        room: ChatRoom,
        targetUserId: String,
        targetName: String,
        actorName: String,
        actorTier: StaffTier,
        ban: Boolean,
        reason: String
    ): Result<Unit> {
        val path = "rooms/${room.id}"
        return try {
            val uid = requireUserId()
            require(room.hasModPrivileges(uid, actorTier)) { "Moderator or staff privileges required." }
            if (actorTier.isStaff()) {
                guardAppOwnerProtection(
                    targetUserId = targetUserId,
                    attemptedAction = if (ban) "ban the App Owner from room ${room.title}" else "kick the App Owner from room ${room.title}",
                    actorName = actorName,
                    actorTier = actorTier
                )?.let { return it }
            }
            if (ban) {
                require(room.canBanInRoom(uid, actorTier)) {
                    "Only the Room Administrator or App Administrator can ban users."
                }
            }
            require(targetUserId != room.hostId || actorTier == StaffTier.ADMIN) { "Cannot remove the Room Administrator." }
            val targetRealTier = resolveRealStaffTier(targetUserId)
            require(!targetRealTier.isAdmin()) { "Cannot remove an App Administrator from the room." }
            require(!targetRealTier.isStaff() || actorTier.isAdmin()) {
                "Room Admins cannot remove VOX Support Staff or Admins from the room."
            }

            if (ban) {
                val updatedBanned = (room.bannedUserIds + targetUserId).distinct().take(100)
                val updatedBannedNames = room.bannedNamesByUserId
                    .filterKeys { updatedBanned.contains(it) }
                    .toMutableMap()
                    .apply { put(targetUserId, targetName.trim().ifBlank { "Member" }.take(40)) }
                val updatedMuted = room.mutedUserIds.filterNot { it == targetUserId }
                val nowBanMs = System.currentTimeMillis()
                val updatedBounces = room.bouncedUntilByUserId.filter { (k, v) -> k != targetUserId && v > nowBanMs }
                val updatedBounceNames = room.bouncedNamesByUserId.filterKeys { updatedBounces.containsKey(it) }
                val remainingTs = updatedBounces.values.toSet()
                val updatedBounceDevices = if (updatedBounces.isEmpty()) {
                    emptyMap()
                } else {
                    room.bouncedDevicesByHash.filterValues { it > nowBanMs && it in remainingTs }
                }
                db.collection("rooms").document(room.id).update(
                    mapOf(
                        "bannedUserIds" to updatedBanned,
                        "bannedNamesByUserId" to updatedBannedNames,
                        "bouncedUntilByUserId" to updatedBounces,
                        "bouncedNamesByUserId" to updatedBounceNames,
                        "bouncedDevicesByHash" to updatedBounceDevices,
                        "mutedUserIds" to updatedMuted,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val participantRef = db.collection("rooms").document(room.id)
                .collection("participants").document(targetUserId)
            val snap = participantRef.get().await()
            if (snap.exists()) {
                val wasInvisible = snap.getBoolean("invisible") == true
                participantRef.delete().await()
                if (!wasInvisible && room.participantCount > 0L) {
                    db.collection("rooms").document(room.id).update(
                        mapOf(
                            "participantCount" to FieldValue.increment(-1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            writeModLog(
                roomId = room.id,
                actorId = uid,
                actorName = actorName,
                targetUserId = targetUserId,
                targetName = targetName,
                actionType = if (ban) ModActionType.BAN else ModActionType.KICK,
                reason = reason.ifBlank { if (ban) "Banned by $actorName" else "Kicked from room" }
            )
            sendModNotice(
                roomId = room.id,
                actorName = actorName,
                actorTier = actorTier,
                text = if (ban) "$targetName was banned from the room" else "$targetName was kicked from the room"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun unbanUser(
        room: ChatRoom,
        targetUserId: String,
        actorName: String,
        actorTier: StaffTier
    ): Result<Unit> {
        val path = "rooms/${room.id}"
        return try {
            val uid = requireUserId()
            require(room.canBanInRoom(uid, actorTier)) {
                "Only the Room Administrator or App Administrator can manage room bans."
            }
            val safeName = room.bannedDisplayName(targetUserId)
            val nowUnbanMs = System.currentTimeMillis()
            val updatedBanned = room.bannedUserIds.filterNot { it == targetUserId }
            val updatedBannedNames = room.bannedNamesByUserId.filterKeys { updatedBanned.contains(it) }
            val activeBounces = room.bouncedUntilByUserId.filter { (k, v) -> k != targetUserId && v > nowUnbanMs }
            val activeBounceNames = room.bouncedNamesByUserId.filterKeys { activeBounces.containsKey(it) }
            val activeBounceTs = activeBounces.values.toSet()
            val activeBounceDevices = if (activeBounces.isEmpty()) {
                emptyMap()
            } else {
                room.bouncedDevicesByHash.filterValues { it > nowUnbanMs && it in activeBounceTs }
            }
            db.collection("rooms").document(room.id).update(
                mapOf(
                    "bannedUserIds" to updatedBanned,
                    "bannedNamesByUserId" to updatedBannedNames,
                    "bouncedUntilByUserId" to activeBounces,
                    "bouncedNamesByUserId" to activeBounceNames,
                    "bouncedDevicesByHash" to activeBounceDevices,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeModLog(
                roomId = room.id,
                actorId = uid,
                actorName = actorName,
                targetUserId = targetUserId,
                targetName = safeName.take(40),
                actionType = ModActionType.UNBAN,
                reason = "Ban lifted by $actorName"
            )
            sendModNotice(
                roomId = room.id,
                actorName = actorName,
                actorTier = actorTier,
                text = "$safeName was unbanned by $actorName"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- REAL-TIME MESSAGES ---

    fun observeMessages(roomId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        val path = "rooms/$roomId/messages"
        emitAll(
            db.collection("rooms").document(roomId)
                .collection("messages")
                .whereEqualTo("roomId", roomId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendMessage(
        roomId: String,
        senderName: String,
        senderRole: ParticipantRole,
        senderTier: StaffTier,
        text: String,
        messageType: MessageType = MessageType.TEXT,
        flaggedByAutoMod: Boolean = false,
        displayedSenderTier: StaffTier = senderTier,
        audioBase64: String = "",
        audioDurationSec: Long = 0L,
        onMessageCreated: (ChatMessage) -> Unit = {}
    ): Result<Unit> {
        var path = "rooms/$roomId/messages"
        return try {
            val uid = requireUserId()
            val cleanAudio = audioBase64.trim()
            val hasAudio = cleanAudio.isNotEmpty()
            val maxVoiceNoteDurSec = if (senderTier.isStaff()) {
                com.example.media.VoiceNoteRecorder.STAFF_SAFETY_MAX_DURATION_SECONDS.toLong()
            } else {
                (com.example.media.UsageQuotaManager.snapshot.value.voiceNoteMaxDurationSec
                    ?: com.example.media.VoiceNoteRecorder.STAFF_SAFETY_MAX_DURATION_SECONDS).toLong()
            }
            val safeDuration = audioDurationSec.coerceIn(0L, maxVoiceNoteDurSec)
            if (hasAudio) {
                val (canSendVn, vnReason) = com.example.media.UsageQuotaManager.canSendVoiceNote(triggerPrompt = true)
                require(canSendVn) { vnReason ?: "You've reached your monthly voice note limit." }
                require(cleanAudio.length <= com.example.media.VoiceNoteRecorder.MAX_BASE64_CHARS) {
                    "Voice note is too large to send. Please keep it within your plan limit."
                }
            }
            val fallbackText = if (hasAudio) {
                val mins = safeDuration / 60L
                val secs = (safeDuration % 60L).toString().padStart(2, '0')
                "🎙️ PTT clip ($mins:$secs)"
            } else {
                ""
            }
            val cleanText = text.trim().ifBlank { fallbackText }.take(ChatMessage.maxMessageLengthFor(senderTier))
            require(cleanText.isNotEmpty()) { "Message cannot be empty." }
            if (messageType != MessageType.JOIN_LEAVE) {
                enforceMessagingAllowedAndAntiSpam(
                    uid = uid,
                    senderName = senderName,
                    senderTier = senderTier
                )
            }
            val docRef = db.collection("rooms").document(roomId)
                .collection("messages").document()
            path = docRef.path
            val payload = mutableMapOf<String, Any>(
                "roomId" to roomId,
                "senderId" to uid,
                "senderName" to senderName.trim().ifBlank { "Member" }.take(40),
                "senderRole" to senderRole.name,
                "senderTier" to displayedSenderTier.name,
                "text" to cleanText,
                "messageType" to messageType.name,
                "flaggedByAutoMod" to flaggedByAutoMod,
                "deletedByMod" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (hasAudio) {
                payload["audioBase64"] = cleanAudio
                payload["audioDurationSec"] = safeDuration
            }
            docRef.set(payload).await()
            if (hasAudio) {
                com.example.media.UsageQuotaManager.recordVoiceNoteSent()
            }
            onMessageCreated(
                ChatMessage(
                    id = docRef.id,
                    roomId = roomId,
                    senderId = uid,
                    senderName = senderName.trim().ifBlank { "Member" }.take(40),
                    senderRole = senderRole.name,
                    senderTier = displayedSenderTier.name,
                    text = cleanText,
                    messageType = messageType.name,
                    flaggedByAutoMod = flaggedByAutoMod,
                    audioBase64 = if (hasAudio) cleanAudio else "",
                    audioDurationSec = if (hasAudio) safeDuration else 0L
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleRoomMessageReaction(
        roomId: String,
        message: ChatMessage,
        emoji: String
    ): Result<Unit> {
        val path = "rooms/$roomId/messages/${message.id}"
        return try {
            val uid = requireUserId()
            require(!message.deletedByMod) { "Cannot react to a removed message." }
            require(emoji in ROOM_REACTION_EMOJIS) { "Unsupported reaction emoji." }
            val msgRef = db.collection("rooms").document(roomId)
                .collection("messages").document(message.id)

            db.runTransaction { txn ->
                val snap = txn.get(msgRef)
                if (!snap.exists()) return@runTransaction null
                val rawMap = snap.get("reactionsByEmoji") as? Map<*, *>
                val nextMap = mutableMapOf<String, List<String>>()
                rawMap?.forEach { (k, v) ->
                    val key = k as? String
                    val uids = (v as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                    if (key != null && uids.isNotEmpty()) {
                        nextMap[key] = uids
                    }
                }
                val currentUids = nextMap[emoji].orEmpty()
                val updatedUids = if (currentUids.contains(uid)) {
                    currentUids.filter { it != uid }
                } else {
                    (currentUids + uid).distinct().take(200)
                }
                if (updatedUids.isEmpty()) {
                    nextMap.remove(emoji)
                } else {
                    nextMap[emoji] = updatedUids
                }
                txn.update(
                    msgRef,
                    mapOf(
                        "reactionsByEmoji" to nextMap,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun sendModNotice(
        roomId: String,
        actorName: String,
        actorTier: StaffTier,
        text: String
    ) {
        val uid = auth.currentUser?.uid ?: return
        try {
            val docRef = db.collection("rooms").document(roomId)
                .collection("messages").document()
            docRef.set(
                mapOf(
                    "roomId" to roomId,
                    "senderId" to uid,
                    "senderName" to actorName.trim().ifBlank { "Moderator" }.take(40),
                    "senderRole" to "SYSTEM",
                    "senderTier" to actorTier.name,
                    "text" to text.take(500),
                    "messageType" to MessageType.MOD_NOTICE.name,
                    "flaggedByAutoMod" to false,
                    "deletedByMod" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "rooms/$roomId/messages")
        }
    }

    suspend fun redactMessage(
        room: ChatRoom,
        message: ChatMessage,
        actorName: String,
        actorTier: StaffTier
    ): Result<Unit> {
        val path = "rooms/${room.id}/messages/${message.id}"
        return try {
            val uid = requireUserId()
            require(room.hasModPrivileges(uid, actorTier)) { "Moderator or staff privileges required." }
            db.collection("rooms").document(room.id)
                .collection("messages").document(message.id)
                .update(
                    mapOf(
                        "text" to "[Message removed by moderator]",
                        "deletedByMod" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            writeModLog(
                roomId = room.id,
                actorId = uid,
                actorName = actorName,
                targetUserId = message.senderId,
                targetName = message.senderName,
                actionType = ModActionType.DELETE_MSG,
                reason = "Redacted chat message"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun pinRoomMessage(
        roomId: String,
        message: ChatMessage,
        pinnedByName: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (roomId.isBlank() || message.id.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid message to pin."))
        }
        val preview = when {
            message.text.isNotBlank() -> message.text.trim()
            message.hasVoiceNote() -> "Voice clip (${message.audioDurationSec}s)"
            else -> "Pinned message"
        }.take(300)
        val safeSenderName = message.senderName.trim().ifBlank { "Member" }.take(40)
        val safePinnerName = pinnedByName.trim().ifBlank { "Member" }.take(40)
        val path = "rooms/$roomId"
        return try {
            db.collection("rooms").document(roomId).update(
                mapOf(
                    "pinnedMessageId" to message.id.take(128),
                    "pinnedMessageText" to preview,
                    "pinnedMessageSenderName" to safeSenderName,
                    "pinnedByUserId" to uid,
                    "pinnedByName" to safePinnerName,
                    "pinnedAtMillis" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun unpinRoomMessage(roomId: String): Result<Unit> {
        auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (roomId.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid room."))
        }
        val path = "rooms/$roomId"
        return try {
            db.collection("rooms").document(roomId).update(
                mapOf(
                    "pinnedMessageId" to "",
                    "pinnedMessageText" to "",
                    "pinnedMessageSenderName" to "",
                    "pinnedByUserId" to "",
                    "pinnedByName" to "",
                    "pinnedAtMillis" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteOwnRoomMessage(
        roomId: String,
        message: ChatMessage
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (roomId.isBlank() || message.id.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid message."))
        }
        if (message.senderId != uid) {
            return Result.failure(IllegalStateException("You can only delete your own messages."))
        }
        val path = "rooms/$roomId/messages/${message.id}"
        return try {
            val roomRef = db.collection("rooms").document(roomId)
            val roomSnap = runCatching { roomRef.get().await() }.getOrNull()
            val currentPinnedId = roomSnap?.getString("pinnedMessageId").orEmpty()
            roomRef.collection("messages").document(message.id).delete().await()
            if (currentPinnedId.isNotBlank() && currentPinnedId == message.id) {
                runCatching { unpinRoomMessage(roomId) }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun editRoomMessage(
        roomId: String,
        message: ChatMessage,
        newText: String,
        actorTier: StaffTier
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (roomId.isBlank() || message.id.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid message."))
        }
        if (message.senderId != uid) {
            return Result.failure(IllegalStateException("You can only edit your own messages."))
        }
        if (message.deletedByMod || message.messageTypeEnum() != MessageType.TEXT) {
            return Result.failure(IllegalStateException("This message cannot be edited."))
        }
        val cleanText = newText.trim().take(ChatMessage.maxMessageLengthFor(actorTier))
        if (cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("Message cannot be empty."))
        }
        val path = "rooms/$roomId/messages/${message.id}"
        return try {
            val roomRef = db.collection("rooms").document(roomId)
            roomRef.collection("messages").document(message.id).update(
                mapOf(
                    "text" to cleanText,
                    "edited" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val roomSnap = runCatching { roomRef.get().await() }.getOrNull()
            if (roomSnap != null && roomSnap.getString("pinnedMessageId").orEmpty() == message.id) {
                runCatching {
                    roomRef.update(
                        mapOf(
                            "pinnedMessageText" to cleanText.take(300),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- MODERATION AUDIT LOGS ---

    fun observeModLogs(roomId: String): Flow<List<ModerationLog>> = flow {
        val uid = requireUserId()
        val path = "rooms/$roomId/modLogs"
        emitAll(
            db.collection("rooms").document(roomId)
                .collection("modLogs")
                .whereEqualTo("roomId", roomId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ModerationLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun logAutoModTrigger(
        roomId: String,
        actorName: String,
        reason: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            writeModLog(
                roomId = roomId,
                actorId = uid,
                actorName = actorName,
                targetUserId = uid,
                targetName = actorName,
                actionType = ModActionType.AUTO_MOD,
                reason = reason
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "rooms/$roomId/modLogs")
            Result.failure(e)
        }
    }

    private suspend fun writeModLog(
        roomId: String,
        actorId: String,
        actorName: String,
        targetUserId: String,
        targetName: String,
        actionType: ModActionType,
        reason: String
    ) {
        val docRef = db.collection("rooms").document(roomId)
            .collection("modLogs").document()
        docRef.set(
            mapOf(
                "roomId" to roomId,
                "actorId" to actorId,
                "actorName" to actorName.trim().ifBlank { "Moderator" }.take(40),
                "targetUserId" to targetUserId.take(128),
                "targetName" to targetName.trim().take(40),
                "actionType" to actionType.name,
                "reason" to reason.trim().take(200),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()

        val auditCategory = when (actionType) {
            ModActionType.MUTE, ModActionType.UNMUTE, ModActionType.STAGE_MUTE -> StaffAuditCategory.MUTE
            ModActionType.BAN, ModActionType.UNBAN, ModActionType.SUSPEND,
            ModActionType.BOUNCE, ModActionType.UNBOUNCE, ModActionType.KICK -> StaffAuditCategory.BAN
            ModActionType.EDIT_ROOM, ModActionType.CLOSE_ROOM, ModActionType.LOCK_ROOM,
            ModActionType.PIN_LOCK, ModActionType.SETTINGS -> StaffAuditCategory.ROOM_EDIT
            ModActionType.STAFF_ROLE -> StaffAuditCategory.PERK_TIER
            else -> StaffAuditCategory.OTHER
        }
        val auditLabel = when (actionType) {
            ModActionType.MUTE -> "Muted User in Room"
            ModActionType.UNMUTE -> "Unmuted User in Room"
            ModActionType.STAGE_MUTE -> "Force-Released / Muted Stage Mic"
            ModActionType.BAN -> "Banned User from Room"
            ModActionType.UNBAN -> "Unbanned User from Room"
            ModActionType.SUSPEND -> "Suspended User"
            ModActionType.BOUNCE -> "Bounced User from Room"
            ModActionType.UNBOUNCE -> "Unbounced User from Room"
            ModActionType.KICK -> "Kicked User from Room"
            ModActionType.EDIT_ROOM -> "Edited Room Details"
            ModActionType.CLOSE_ROOM -> "Closed Room"
            ModActionType.LOCK_ROOM -> "Updated Room Lock"
            ModActionType.PIN_LOCK -> "Updated Room PIN Lock"
            ModActionType.SETTINGS -> "Updated Room Settings"
            ModActionType.PROMOTE_MOD -> "Promoted Room Moderator"
            ModActionType.DEMOTE_MOD -> "Demoted Room Moderator"
            ModActionType.STAFF_ROLE -> "Updated Staff Role"
            else -> actionType.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
        }
        val inferredDuration = Regex("(\\d+\\s*[mhd]|\\d+\\s*(?:min|mins|minute|minutes|hr|hrs|hour|hours|day|days)|permanent|lifetime)", RegexOption.IGNORE_CASE)
            .find(reason)?.value.orEmpty()
            .ifBlank { if (actionType == ModActionType.BAN) "Room Ban" else "" }
        runCatching {
            val resolvedActorTier = resolveActorTierForAudit(actorId)
            val resolvedRoomTitle = runCatching {
                db.collection("rooms").document(roomId).get().await().getString("title").orEmpty()
            }.getOrDefault("")
            recordStaffActionLog(
                category = auditCategory,
                actionType = actionType.name,
                actionLabel = auditLabel,
                actorId = actorId,
                actorName = actorName,
                actorTier = resolvedActorTier,
                targetUserId = targetUserId,
                targetName = targetName,
                roomId = roomId,
                roomTitle = resolvedRoomTitle,
                durationLabel = inferredDuration,
                reason = reason
            )
        }
    }

    // --- SAFETY REPORTS ---

    fun observeSafetyReports(userId: String, isBootstrappedAdmin: Boolean): Flow<List<SafetyReport>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Cross-user safety reports query denied." }

        if (isBootstrappedAdmin) {
            emitAll(
                db.collection("safetyReports")
                    .snapshots()
                    .map { snap ->
                        snap.safeToObjects(
                            SafetyReport::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                    }
                    .catch { error ->
                        val unwrapped = unwrapFirestoreError(error)
                        if (auth.currentUser?.uid == uid) {
                            handleFirestoreError(unwrapped, OperationType.LIST, "safetyReports")
                        }
                        throw error
                    }
            )
            return@flow
        }

        val filedFlow = db.collection("safetyReports")
            .whereEqualTo("reporterId", userId)
            .snapshots()
            .map { snap ->
                snap.safeToObjects(
                    SafetyReport::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreError(error)
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(unwrapped, OperationType.LIST, "safetyReports(reporterId)")
                }
                throw error
            }

        emitAll(
            filedFlow.map { filed ->
                filed
                    .distinctBy { it.id }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
        )
    }

    suspend fun submitSafetyReport(
        room: ChatRoom,
        reporterName: String,
        targetUserId: String,
        targetName: String,
        category: ReportCategory,
        details: String
    ): Result<Unit> {
        var path = "safetyReports"
        return try {
            val uid = requireUserId()
            val cleanDetails = details.trim().take(400)
            require(cleanDetails.isNotEmpty()) { "Please describe the safety issue." }
            require(targetUserId.isNotBlank()) { "Target user ID required." }

            val docRef = db.collection("safetyReports").document()
            path = docRef.path
            val safeReporterName = reporterName.trim().ifBlank { "Member" }.take(40)
            val safeTargetName = targetName.trim().ifBlank { "User" }.take(40)
            val safeTargetId = targetUserId.take(128)
            val payload = mapOf(
                "reporterId" to uid,
                "reporterName" to safeReporterName,
                "roomId" to room.id,
                "roomTitle" to room.displayTitle().take(60),
                "roomHostId" to room.hostId,
                "targetUserId" to safeTargetId,
                "targetName" to safeTargetName,
                "category" to category.name,
                "details" to cleanDetails,
                "status" to ReportStatus.OPEN.name,
                "resolutionNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            commitReportWithAutomatedStrikes(
                reportRef = docRef,
                reportPayload = payload,
                reporterId = uid,
                reporterName = safeReporterName,
                targetUserId = safeTargetId,
                targetName = safeTargetName,
                category = category.name,
                details = cleanDetails
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveSafetyReport(
        reportId: String,
        newStatus: ReportStatus,
        resolutionNote: String
    ): Result<Unit> {
        val cleanId = reportId.trim()
        val path = "safetyReports/$cleanId"
        return try {
            requireUserId()
            require(cleanId.isNotEmpty()) { "Missing report ID — refresh and try again." }
            require(newStatus == ReportStatus.RESOLVED || newStatus == ReportStatus.DISMISSED) {
                "Report can only transition to RESOLVED or DISMISSED."
            }
            db.collection("safetyReports").document(cleanId).update(
                mapOf(
                    "status" to newStatus.name,
                    "resolutionNote" to resolutionNote.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- PUBLIC USER DIRECTORY, FRIENDS LIST & PRIVATE DIRECT MESSAGES ---

    fun observeUserDirectory(): Flow<List<DirectoryEntry>> = flow {
        val uid = requireUserId()
        val path = "userDirectory"
        emitAll(
            db.collection("userDirectory")
                .snapshots()
                .map { snap ->
                    runCatching {
                        snap.safeToObjects(
                            DirectoryEntry::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                            .map { entry ->
                                val resolvedUid = entry.userId.ifBlank { entry.id }
                                val resolvedId = entry.id.ifBlank { resolvedUid }
                                if (resolvedUid != entry.userId || resolvedId != entry.id) {
                                    entry.copy(id = resolvedId, userId = resolvedUid)
                                } else {
                                    entry
                                }
                            }
                            .filter { it.userId.isNotBlank() }
                            .distinctBy { it.userId }
                            .sortedBy { it.displayName.lowercase() }
                    }.getOrElse { emptyList() }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyFriendships(userId: String): Flow<List<Friendship>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Cross-user friendship observation denied." }
        val path = "friendships"
        emitAll(
            db.collection("friendships")
                .whereArrayContains("userIds", userId)
                .snapshots()
                .map { snap ->
                    snap.safeToObjects(
                        Friendship::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                        .distinctBy { it.id.ifBlank { "${it.requesterId}_${it.recipientId}" } }
                        .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun findDirectoryEntryByExactHandle(rawHandle: String): Result<DirectoryEntry?> {
        val cleaned = rawHandle.trim().removePrefix("@").trim().lowercase()
        if (cleaned.length < 2) {
            return Result.failure(IllegalArgumentException("Enter a valid @handle (at least 2 characters)."))
        }
        val path = "userDirectory"
        return try {
            requireUserId()
            val exactSnap = db.collection("userDirectory")
                .whereEqualTo("handle", cleaned)
                .limit(5)
                .get()
                .await()
            val exactMatch = exactSnap.documents
                .mapNotNull { it.toObject(DirectoryEntry::class.java) }
                .firstOrNull { it.handle.trim().removePrefix("@").equals(cleaned, ignoreCase = true) }
            if (exactMatch != null) {
                return Result.success(exactMatch)
            }
            // Fallback for any legacy mixed-case handles
            val rawNoAt = rawHandle.trim().removePrefix("@").trim()
            if (rawNoAt != cleaned) {
                val rawSnap = db.collection("userDirectory")
                    .whereEqualTo("handle", rawNoAt)
                    .limit(5)
                    .get()
                    .await()
                val rawMatch = rawSnap.documents
                    .mapNotNull { it.toObject(DirectoryEntry::class.java) }
                    .firstOrNull { it.handle.trim().removePrefix("@").equals(cleaned, ignoreCase = true) }
                if (rawMatch != null) {
                    return Result.success(rawMatch)
                }
            }
            Result.success(null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun sendFriendRequest(
        myProfile: UserProfile,
        myTier: StaffTier,
        target: DirectoryEntry,
        viaExactHandle: Boolean = false
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val pairId = canonicalPairId(uid, target.userId)
        val path = "friendships/$pairId"
        return try {
            require(target.userId != uid) { "You cannot add yourself as a friend." }
            val isAdultToMinor = myProfile.isAdultViewer18Plus() &&
                !myTier.isStaff() &&
                target.isMinor13To17()
            if (isAdultToMinor && !viaExactHandle) {
                return Result.failure(
                    IllegalStateException("To add an under-18 relative or family friend, enter their exact @handle.")
                )
            }
            val ref = db.collection("friendships").document(pairId)
            val existing = ref.get().await()
            if (existing.exists()) {
                val status = existing.getString("status")
                if (status == FriendshipStatus.ACCEPTED.name) {
                    return Result.failure(IllegalStateException("You are already friends with ${target.effectiveDisplayName()}."))
                }
                return Result.failure(IllegalStateException("A friend request is already pending."))
            }

            reserveAddPeopleSlots(
                uid = uid,
                count = 1,
                bypassForAdmin = myTier == StaffTier.ADMIN
            )

            val myName = myProfile.effectiveDisplayName().trim().ifBlank { "Member" }.take(40)
            val myHandle = myProfile.effectiveHandle(myTier).trim().ifBlank { "member" }.take(30)
            val myDisplayedTier = myProfile.displayedStaffTier(myTier)
            val targetName = target.effectiveDisplayName().trim().ifBlank { "Member" }.take(40)
            val targetHandle = target.effectiveHandle().trim().ifBlank { "member" }.take(30)
            val payload = mutableMapOf<String, Any>(
                "userIds" to listOf(uid, target.userId),
                "requesterId" to uid,
                "requesterName" to myName,
                "requesterHandle" to myHandle,
                "requesterColorHex" to myProfile.avatarColorHex,
                "requesterTier" to myDisplayedTier.name,
                "recipientId" to target.userId,
                "recipientName" to targetName,
                "recipientHandle" to targetHandle,
                "recipientColorHex" to target.avatarColorHex,
                "recipientTier" to target.tierEnum().name,
                "status" to FriendshipStatus.PENDING.name,
                "familyFriendRequest" to isAdultToMinor,
                "familyFriendConfirmed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptFriendRequest(
        friendshipId: String,
        myProfile: UserProfile,
        myTier: StaffTier,
        familyFriendConfirmed: Boolean = false
    ): Result<Unit> {
        val path = "friendships/$friendshipId"
        return try {
            requireUserId()
            val myDisplayedTier = myProfile.displayedStaffTier(myTier)
            val updates = mutableMapOf<String, Any>(
                "status" to FriendshipStatus.ACCEPTED.name,
                "recipientName" to myProfile.effectiveDisplayName().trim().ifBlank { "Member" }.take(40),
                "recipientHandle" to myProfile.effectiveHandle(myTier).trim().ifBlank { "member" }.take(30),
                "recipientColorHex" to myProfile.avatarColorHex,
                "recipientTier" to myDisplayedTier.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (familyFriendConfirmed) {
                updates["familyFriendConfirmed"] = true
            }
            db.collection("friendships").document(friendshipId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeOrDeclineFriendship(friendshipId: String): Result<Unit> {
        val path = "friendships/$friendshipId"
        return try {
            requireUserId()
            db.collection("friendships").document(friendshipId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeMyDirectThreads(userId: String): Flow<List<DirectThread>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Cross-user direct thread observation denied." }
        val path = "directThreads"
        emitAll(
            db.collection("directThreads")
                .whereArrayContains("participantIds", userId)
                .snapshots()
                .map { snap ->
                    val threads = runCatching {
                        snap.safeToObjects(
                            DirectThread::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
                    }.getOrElse { emptyList() }
                    runCatching { DirectChatFastCache.putThreads(userId, threads) }
                    threads
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun openOrCreateDirectThread(
        myProfile: UserProfile,
        myTier: StaffTier,
        otherUserId: String,
        otherName: String,
        otherColorHex: String,
        otherTier: StaffTier
    ): Result<String> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val canonicalThreadId = canonicalPairId(uid, otherUserId)
        var threadId = canonicalThreadId
        var path = "directThreads/$threadId"
        return try {
            require(otherUserId != uid) { "Cannot start a private chat with yourself." }
            var ref = db.collection("directThreads").document(threadId)
            var snap = runCatching { ref.get().await() }.getOrNull()
            // If the canonical 1-on-1 DM was previously expanded in-place with additional members
            // (isGroup == true) or the caller is no longer in that thread, look for another existing
            // 1-on-1 DM between these two users or allocate a fresh 1-on-1 thread ID.
            val canonicalIsGroupOrUnavailable = snap == null ||
                (snap.exists() && snap.getBoolean("isGroup") == true)
            if (canonicalIsGroupOrUnavailable) {
                val existingOneOnOne = runCatching {
                    db.collection("directThreads")
                        .whereArrayContains("participantIds", uid)
                        .get()
                        .await()
                        .documents
                        .firstOrNull { doc ->
                            val isGrp = doc.getBoolean("isGroup") == true
                            val isOfficial = doc.getBoolean("voxOfficial") == true
                            val companyOwner = doc.getString("companyOwnerId").orEmpty()
                            val pids = (doc.get("participantIds") as? List<*>).orEmpty().filterIsInstance<String>()
                            !isGrp && !isOfficial && companyOwner.isBlank() &&
                                pids.size == 2 && otherUserId in pids
                        }
                }.getOrNull()
                if (existingOneOnOne != null) {
                    threadId = existingOneOnOne.id
                    path = "directThreads/$threadId"
                    ref = db.collection("directThreads").document(threadId)
                    snap = existingOneOnOne
                } else {
                    ref = db.collection("directThreads").document()
                    threadId = ref.id
                    path = "directThreads/$threadId"
                    snap = null
                }
            }
            val myName = myProfile.effectiveDisplayName().trim().ifBlank { "Member" }.take(40)
            val myDisplayedTier = myProfile.displayedStaffTier(myTier)
            val myColor = if (Regex("^#[0-9A-Fa-f]{6}$").matches(myProfile.avatarColorHex)) myProfile.avatarColorHex else "#0088FF"
            val cleanOtherName = otherName.trim().ifBlank { "Member" }.take(40)
            val cleanOtherColor = if (Regex("^#[0-9A-Fa-f]{6}$").matches(otherColorHex)) otherColorHex else "#0088FF"
            val resolvedOtherTier = LiveDisplayNameRegistry.resolveTier(otherUserId, otherTier)

            val meFirst = uid <= otherUserId
            if (snap == null || !snap.exists()) {
                val payload = mapOf(
                    "participantIds" to if (meFirst) listOf(uid, otherUserId) else listOf(otherUserId, uid),
                    "isGroup" to false,
                    "groupName" to "",
                    "participantNamesById" to mapOf(uid to myName, otherUserId to cleanOtherName),
                    "kickedUserIds" to emptyList<String>(),
                    "blockedByUserIds" to emptyList<String>(),
                    "pttEnabledUserIds" to emptyList<String>(),
                    "pttListenOnlyUserIds" to emptyList<String>(),
                    "pttVoiceToTextUserIds" to emptyList<String>(),
                    "userAId" to if (meFirst) uid else otherUserId,
                    "userAName" to if (meFirst) myName else cleanOtherName,
                    "userAColorHex" to if (meFirst) myColor else cleanOtherColor,
                    "userATier" to (if (meFirst) myDisplayedTier else resolvedOtherTier).name,
                    "userBId" to if (meFirst) otherUserId else uid,
                    "userBName" to if (meFirst) cleanOtherName else myName,
                    "userBColorHex" to if (meFirst) cleanOtherColor else myColor,
                    "userBTier" to (if (meFirst) resolvedOtherTier else myDisplayedTier).name,
                    "lastMessageText" to "",
                    "lastMessageSenderId" to "",
                    "unreadByUserIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            } else {
                val patch = if (meFirst) {
                    mapOf(
                        "userAName" to myName,
                        "userAColorHex" to myColor,
                        "userATier" to myDisplayedTier.name,
                        "userBName" to cleanOtherName,
                        "userBColorHex" to cleanOtherColor,
                        "userBTier" to resolvedOtherTier.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                } else {
                    mapOf(
                        "userAName" to cleanOtherName,
                        "userAColorHex" to cleanOtherColor,
                        "userATier" to resolvedOtherTier.name,
                        "userBName" to myName,
                        "userBColorHex" to myColor,
                        "userBTier" to myDisplayedTier.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                }
                runCatching { ref.update(patch).await() }
            }
            // Youth Safety Monitoring: if an 18+ user opens a private 1:1 DM with an under-18 (13-17) user,
            // notify VOX Staff and open staff monitoring access (Visible or Invisible).
            val wasAlreadyFlagged = snap != null && snap.exists() && snap.getBoolean("reportStaffAccessOpen") == true
            if (!wasAlreadyFlagged && !myTier.isStaff() && !otherTier.isStaff()) {
                runCatching {
                    flagAdultMinorPrivateDmIfNeeded(
                        threadId = threadId,
                        callerUid = uid,
                        callerName = myName,
                        callerIsAdult = myProfile.isAdultViewer18Plus(),
                        callerIsMinor = myProfile.isMinor13To17(),
                        otherUserId = otherUserId,
                        otherName = cleanOtherName
                    )
                }
            }
            Result.success(threadId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Adds another user directly into the current DM thread in-place (never creates a separate
     * new group DM). If the current thread was a 1-on-1 DM, promotes it in-place to multi-user
     * group mode while keeping the same thread ID, existing chat history, and any active PTT or
     * voice call session intact.
     */
    suspend fun addUserToDirectChatOrCreateGroup(
        currentThread: DirectThread,
        myProfile: UserProfile,
        myTier: StaffTier,
        addedUser: DirectoryEntry,
        preservePttSession: Boolean = false
    ): Result<String> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            require(!currentThread.voxOfficial) {
                "Cannot add users to an official VOX chat."
            }
            require(!currentThread.hasAnyBlock()) {
                "Cannot add users to a blocked DM."
            }
            require(!currentThread.isUserKicked(uid)) {
                "You cannot add users to this DM."
            }
            require(addedUser.userId.isNotBlank() && addedUser.userId != uid) {
                "Choose another member to add."
            }
            require(!currentThread.participantIds.contains(addedUser.userId)) {
                "${addedUser.displayName} is already in this chat."
            }
            reserveAddPeopleSlots(
                uid = uid,
                count = 1,
                bypassForAdmin = myTier == StaffTier.ADMIN
            )
            val myName = myProfile.displayName.trim().ifBlank { "Member" }.take(40)
            val addedName = addedUser.displayName.trim().ifBlank { "Member" }.take(40)

            val currentCount = currentThread.participantIds.size
            require(currentCount < DirectThread.MAX_GROUP_MEMBERS) {
                "Group DMs cannot exceed ${DirectThread.MAX_GROUP_MEMBERS} users."
            }
            val adminUid = if (currentThread.isGroup) currentThread.effectiveGroupAdminId() else uid
            var adminIsStaff = false
            val adminTier = if (adminUid == uid) {
                adminIsStaff = myTier.isStaff()
                myProfile.effectiveProTier(myTier)
            } else {
                val dirSnap = runCatching {
                    db.collection("userDirectory").document(adminUid).get().await()
                }.getOrNull()
                val dirEntry = dirSnap?.toObject(DirectoryEntry::class.java)
                adminIsStaff = dirEntry?.tierEnum()?.isStaff() == true
                dirEntry?.effectiveProTier() ?: ProTier.FREE
            }
            val primaryCap = if (adminIsStaff) {
                DirectThread.MAX_GROUP_MEMBERS
            } else {
                adminTier.maxGroupDmMembers.coerceAtMost(DirectThread.MAX_GROUP_MEMBERS)
            }
            val secondaryCap = if (adminIsStaff) {
                DirectThread.MAX_GROUP_MEMBERS
            } else {
                adminTier.secondaryGroupDmMembers.coerceAtMost(primaryCap)
            }
            var effectiveMaxAllowed = primaryCap
            var hitSecondaryGroupLimit = false
            if (!adminIsStaff && currentThread.companyOwnerId.isBlank() && primaryCap > secondaryCap && currentCount >= secondaryCap) {
                if (adminUid == uid) {
                    val myThreadsSnap = runCatching {
                        db.collection("directThreads")
                            .whereArrayContains("participantIds", uid)
                            .get()
                            .await()
                    }.getOrNull()
                    val hasAnotherLargeGroup = myThreadsSnap?.documents?.any { doc ->
                        if (doc.id == currentThread.id) return@any false
                        val other = doc.toObject(DirectThread::class.java) ?: return@any false
                        other.isGroup &&
                            other.companyOwnerId.isBlank() &&
                            !other.groupDisabled &&
                            other.effectiveGroupAdminId() == uid &&
                            other.participantIds.size > secondaryCap
                    } == true
                    if (hasAnotherLargeGroup) {
                        effectiveMaxAllowed = secondaryCap
                        hitSecondaryGroupLimit = true
                    }
                } else if (currentCount == secondaryCap) {
                    return Result.failure(
                        IllegalStateException(
                            "Only the Group Admin can expand this Group DM above $secondaryCap users (${adminTier.label} allows 1 Group DM up to $primaryCap users; other Group DMs max $secondaryCap users)."
                        )
                    )
                }
            }
            if (currentCount >= effectiveMaxAllowed) {
                val upgradeMsg = when {
                    hitSecondaryGroupLimit && adminTier == ProTier.PRO ->
                        "VOX Pro allows only 1 Group DM with up to ${DirectThread.PRO_MAX_GROUP_MEMBERS} users. Any other Group DM is limited to ${DirectThread.PRO_SECONDARY_GROUP_MEMBERS} users. Upgrade to VIP Pro (\$15.99/mo) for 1 Group DM up to ${DirectThread.VIP_PRO_MAX_GROUP_MEMBERS} users and ${DirectThread.VIP_PRO_SECONDARY_GROUP_MEMBERS} users in other Group DMs."
                    hitSecondaryGroupLimit && adminTier == ProTier.VIP_PRO ->
                        "VIP Pro allows only 1 Group DM with up to ${DirectThread.VIP_PRO_MAX_GROUP_MEMBERS} users. Any other Group DM is limited to ${DirectThread.VIP_PRO_SECONDARY_GROUP_MEMBERS} users."
                    adminTier == ProTier.FREE ->
                        "Free Group DMs max out at ${DirectThread.FREE_MAX_GROUP_MEMBERS} users. Upgrade to VOX Pro (\$7.99/mo) for 1 Group DM up to ${DirectThread.PRO_MAX_GROUP_MEMBERS} users (other Group DMs max ${DirectThread.PRO_SECONDARY_GROUP_MEMBERS})."
                    adminTier == ProTier.PRO ->
                        "VOX Pro Group DMs support up to ${DirectThread.PRO_MAX_GROUP_MEMBERS} users in 1 Group DM (max ${DirectThread.PRO_SECONDARY_GROUP_MEMBERS} in others). Upgrade to VIP Pro (\$15.99/mo) for 1 Group DM up to ${DirectThread.VIP_PRO_MAX_GROUP_MEMBERS} users (max ${DirectThread.VIP_PRO_SECONDARY_GROUP_MEMBERS} in others)."
                    adminTier == ProTier.VIP_PRO ->
                        "VIP Pro Group DMs support up to ${DirectThread.VIP_PRO_MAX_GROUP_MEMBERS} users in 1 Group DM (max ${DirectThread.VIP_PRO_SECONDARY_GROUP_MEMBERS} in other Group DMs)."
                    else -> "Group DMs cannot exceed ${DirectThread.MAX_GROUP_MEMBERS} users."
                }
                return Result.failure(IllegalStateException(upgradeMsg))
            }

            val updatedIds = (currentThread.participantIds + addedUser.userId).distinct()
            val updatedNames = currentThread.participantNamesById.toMutableMap().apply {
                put(uid, myName)
                if (!currentThread.isGroup) {
                    val otherUid = currentThread.otherUserId(uid)
                    if (otherUid.isNotBlank()) {
                        val otherName = currentThread.otherName(uid).trim().ifBlank { "Member" }.take(40)
                        put(otherUid, otherName)
                    }
                }
                put(addedUser.userId, addedName)
            }
            val noticeText = when {
                preservePttSession -> "$myName added $addedName to the PTT session"
                currentThread.isGroup -> "$myName added $addedName to the group"
                else -> "$myName added $addedName to the DM"
            }
            val updatedInvitedBy = currentThread.invitedByUserId.toMutableMap().apply {
                put(addedUser.userId, uid)
            }
            val threadRef = db.collection("directThreads").document(currentThread.id)
            val updatePayload = mutableMapOf<String, Any>(
                "participantIds" to updatedIds,
                "participantNamesById" to updatedNames,
                "invitedByUserId" to updatedInvitedBy,
                "lastInvitedUserId" to addedUser.userId,
                "lastMessageText" to noticeText.take(300),
                "lastMessageSenderId" to uid,
                "unreadByUserIds" to updatedIds.filter { it != uid },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!currentThread.isGroup) {
                val otherName = currentThread.otherName(uid).trim().ifBlank { "Member" }.take(40)
                val title = currentThread.groupName.ifBlank {
                    "$myName, $otherName & $addedName".take(60)
                }
                updatePayload["isGroup"] = true
                updatePayload["groupName"] = title
                updatePayload["groupAdminId"] = uid
            }
            threadRef.update(updatePayload).await()

            runCatching {
                threadRef.collection("messages").document().set(
                    mapOf(
                        "threadId" to currentThread.id,
                        "participantIds" to updatedIds,
                        "senderId" to uid,
                        "senderName" to myName,
                        "senderTier" to myTier.name,
                        "text" to noticeText.take(500),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(currentThread.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "directThreads/${currentThread.id}")
            Result.failure(e)
        }
    }

    fun observeMyDmAccessPasses(userId: String): Flow<List<DmAccessPass>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Cross-user DM pass observation denied." }
        val path = "dmAccessPasses"
        emitAll(
            db.collection("dmAccessPasses")
                .whereEqualTo("senderId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        DmAccessPass::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePaidDmMembersForMe(userId: String): Flow<List<DmAccessPass>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Cross-user paid DM members observation denied." }
        val path = "dmAccessPasses"
        emitAll(
            db.collection("dmAccessPasses")
                .whereEqualTo("recipientId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        DmAccessPass::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Pays $5 to unlock private messaging with a user whose DMs are locked to paid members.
     * Full $5 (500c) goes to the app owner; the recipient earns +1 usable in-app point.
     */
    suspend fun unlockPaidDirectMessage(
        recipientId: String,
        recipientName: String,
        buyerName: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val passId = "${uid}_${recipientId}"
        val path = "dmAccessPasses/$passId"
        return try {
            require(recipientId.isNotBlank() && recipientId != uid) {
                "Cannot pay to message yourself."
            }
            val passRef = db.collection("dmAccessPasses").document(passId)
            val existing = passRef.get().await()
            if (existing.exists()) {
                val kicked = existing.getBoolean("kicked") == true
                val active = existing.getBoolean("active") == true
                if (kicked) {
                    return Result.failure(IllegalStateException("$recipientName removed you from private messaging them."))
                }
                if (active) {
                    return Result.success(Unit)
                }
            }

            val buyerRef = db.collection("users").document(uid)
            val recipientRef = db.collection("users").document(recipientId)
            val txRef = db.collection("pointTransactions").document()
            val safeBuyerName = buyerName.trim().ifBlank { "Member" }.take(40)
            val safeRecipientName = recipientName.trim().ifBlank { "Member" }.take(40)

            val batch = db.batch()
            batch.set(
                passRef,
                mapOf(
                    "senderId" to uid,
                    "senderName" to safeBuyerName,
                    "recipientId" to recipientId,
                    "recipientName" to safeRecipientName,
                    "priceCents" to 500L,
                    "creatorShareCents" to 0L,
                    "platformShareCents" to 500L,
                    "active" to true,
                    "kicked" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                buyerRef,
                mapOf(
                    "totalSpentCents" to FieldValue.increment(500L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                recipientRef,
                mapOf(
                    "pointsBalance" to FieldValue.increment(1L),
                    "creatorEarnedPoints" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                txRef,
                mapOf(
                    "type" to PointTransactionType.UNLOCK_DM.name,
                    "buyerId" to uid,
                    "buyerName" to safeBuyerName,
                    "creatorId" to recipientId,
                    "creatorName" to safeRecipientName,
                    "postId" to "",
                    "pointsDelta" to 0L,
                    "grossCents" to 500L,
                    "creatorShareCents" to 0L,
                    "platformShareCents" to 500L,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Kicks a paid member from private messaging the current user.
     * Revokes their dmAccessPass (active = false, kicked = true) and adds them to kickedUserIds on their 1-on-1 DM thread.
     */
    suspend fun kickPaidDmMember(
        senderId: String,
        senderName: String,
        myName: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val passId = "${senderId}_${uid}"
        val path = "dmAccessPasses/$passId"
        return try {
            val passRef = db.collection("dmAccessPasses").document(passId)
            val passSnap = passRef.get().await()
            if (passSnap.exists()) {
                passRef.update(
                    mapOf(
                        "active" to false,
                        "kicked" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val pairId = canonicalPairId(uid, senderId)
            val threadRef = db.collection("directThreads").document(pairId)
            val threadSnap = runCatching { threadRef.get().await() }.getOrNull()
            if (threadSnap != null && threadSnap.exists() && threadSnap.getBoolean("isGroup") != true) {
                val existingKicked = (threadSnap.get("kickedUserIds") as? List<*>)
                    ?.filterIsInstance<String>()
                    .orEmpty()
                val updatedKicked = (existingKicked + senderId).distinct().take(20)
                threadRef.update(
                    mapOf(
                        "kickedUserIds" to updatedKicked,
                        "lastMessageText" to "${senderName.take(30)} was removed from messaging ${myName.take(30)}",
                        "lastMessageSenderId" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    data class ObservedDirectThread(
        val thread: DirectThread?,
        val isFromCache: Boolean
    )

    fun observeDirectThreadWithMeta(threadId: String): Flow<ObservedDirectThread> = flow {
        val uid = requireUserId()
        val path = "directThreads/$threadId"
        emitAll(
            db.collection("directThreads").document(threadId)
                .snapshots()
                .map { snap ->
                    val thread = if (snap.exists()) {
                        snap.toObject(
                            DirectThread::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )?.also { DirectChatFastCache.putThread(uid, it) }
                    } else null
                    ObservedDirectThread(
                        thread = thread,
                        isFromCache = snap.metadata.isFromCache
                    )
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeDirectThread(threadId: String): Flow<DirectThread?> =
        observeDirectThreadWithMeta(threadId).map { it.thread }

    fun observeDirectMessages(
        threadId: String,
        asCompanyOwnerId: String = "",
        asBusinessStaffHelper: Boolean = false
    ): Flow<List<DirectMessage>> = flow {
        val uid = requireUserId()
        val path = "directThreads/$threadId/messages"
        val query = when {
            asCompanyOwnerId.isNotBlank() && asCompanyOwnerId == uid ->
                db.collection("directThreads").document(threadId)
                    .collection("messages")
                    .whereEqualTo("companyOwnerId", asCompanyOwnerId)
            asBusinessStaffHelper ->
                db.collection("directThreads").document(threadId)
                    .collection("messages")
            else ->
                db.collection("directThreads").document(threadId)
                    .collection("messages")
                    .whereArrayContains("participantIds", uid)
        }
        // Emit immediately from Firestore's local persistent cache when RAM cache is cold
        // so opening a DM shows the chat log right away instead of waiting on a network roundtrip.
        if (!DirectChatFastCache.hasMessages(uid, threadId)) {
            val cachedSnap = runCatching { query.get(Source.CACHE).await() }.getOrNull()
            if (cachedSnap != null && !cachedSnap.isEmpty) {
                val cachedList = cachedSnap.toObjects(
                    DirectMessage::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                DirectChatFastCache.putMessages(uid, threadId, cachedList)
                emit(cachedList)
            }
        }
        emitAll(
            query
                .snapshots()
                .map { snap ->
                    val messages = snap.toObjects(
                        DirectMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                    DirectChatFastCache.putMessages(uid, threadId, messages)
                    messages
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Background pre-warms message lists for the user's top recent DM threads into
     * DirectChatFastCache so tapping any recent conversation opens instantly.
     */
    suspend fun prewarmRecentDirectThreads(threads: List<DirectThread>) {
        val uid = auth.currentUser?.uid ?: return
        val targets = threads
            .filter { thread ->
                thread.id.isNotBlank() &&
                    uid in thread.participantIds &&
                    !DirectChatFastCache.hasMessages(uid, thread.id)
            }
            .take(8)
        if (targets.isEmpty()) return
        coroutineScope {
            targets.map { thread ->
                async(Dispatchers.IO) {
                    runCatching {
                        val snap = db.collection("directThreads")
                            .document(thread.id)
                            .collection("messages")
                            .whereArrayContains("participantIds", uid)
                            .get()
                            .await()
                        val messages = snap.toObjects(
                            DirectMessage::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                        DirectChatFastCache.putMessages(uid, thread.id, messages)
                    }
                }
            }.awaitAll()
        }
    }

    suspend fun sendDirectMessage(
        thread: DirectThread,
        senderName: String,
        senderTier: StaffTier,
        text: String,
        imageBase64: String = "",
        audioBase64: String = "",
        audioDurationSec: Long = 0L,
        messageType: String = DirectMessage.TYPE_TEXT,
        hideSenderName: Boolean = false,
        displayedSenderTier: StaffTier = senderTier,
        onMessageIdCreated: (String) -> Unit = {}
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanText = text.trim().take(DirectMessage.maxMessageLengthFor(senderTier))
        val cleanImage = imageBase64.trim()
        val cleanAudio = audioBase64.trim()
        val isQuickVideoMsg = cleanImage.isNotEmpty() && cleanText.startsWith(DirectMessage.QUICK_VIDEO_MARKER)
        val isVoiceNoteMsg = cleanAudio.isNotEmpty() && !isQuickVideoMsg
        val maxVoiceNoteDurSec = if (senderTier.isStaff()) {
            com.example.media.VoiceNoteRecorder.STAFF_SAFETY_MAX_DURATION_SECONDS.toLong()
        } else {
            (com.example.media.UsageQuotaManager.snapshot.value.voiceNoteMaxDurationSec
                ?: com.example.media.VoiceNoteRecorder.STAFF_SAFETY_MAX_DURATION_SECONDS).toLong()
        }
        val safeAudioDuration = if (isQuickVideoMsg) {
            audioDurationSec.coerceIn(0L, 15L)
        } else {
            audioDurationSec.coerceIn(0L, maxVoiceNoteDurSec)
        }
        if (cleanText.isEmpty() && cleanImage.isEmpty() && cleanAudio.isEmpty()) return Result.success(Unit)
        val msgRef = db.collection("directThreads").document(thread.id)
            .collection("messages").document()
        val path = msgRef.path
        return try {
            require(!thread.isGroup || !thread.groupDisabled || senderTier.isStaff()) {
                "This Group DM has been disabled by VOX Staff${thread.groupDisabledReason.takeIf { it.isNotBlank() }?.let { ": $it" }.orEmpty()}."
            }
            require(!thread.isUserKicked(uid)) { "You have been removed from messaging in this chat." }
            require(!thread.isBannedInGroup(uid)) { "You are banned from this group DM by the Group Admin." }
            require(!thread.isBouncedInGroup(uid)) { "You are bounced from this group DM (${thread.remainingGroupBounceLabel(uid)})." }
            require(!thread.isMutedInGroup(uid)) { "You are muted in this group DM." }
            if (messageType == DirectMessage.TYPE_TEXT) {
                enforceMessagingAllowedAndAntiSpam(
                    uid = uid,
                    senderName = senderName,
                    senderTier = senderTier
                )
            }
            if (isVoiceNoteMsg && thread.requiresAdminPttSelection()) {
                require(thread.isPttAllowedInGroup(uid, isAppAdmin = senderTier == StaffTier.ADMIN)) {
                    "Only members selected by the Group DM Administrator can use Push-to-Talk in groups with more than 15 users."
                }
            }
            if (isVoiceNoteMsg) {
                val (canSendVn, vnReason) = com.example.media.UsageQuotaManager.canSendVoiceNote(triggerPrompt = true)
                require(canSendVn) { vnReason ?: "You've reached your monthly voice note limit." }
            }
            require(thread.isGroup || !thread.hasAnyBlock() || (senderTier.isStaff() && thread.hasStaffAccessOpen())) { "Messaging is blocked in this conversation." }
            require(cleanImage.length <= 460_000) { "Picture is too large to send. Please try again." }
            require(cleanAudio.length <= com.example.media.VoiceNoteRecorder.MAX_BASE64_CHARS) {
                "Voice note is too large to send. Please keep it within your plan limit."
            }
            val updatedPicTimestamps = if (cleanImage.isNotEmpty()) {
                reservePictureUploadSlot(uid)
            } else null

            val isVisibleCompanyOwner = !thread.isGroup &&
                thread.companyOwnerId == uid &&
                !thread.participantIds.contains(uid)
            val baseSafeName = senderName.trim().ifBlank { "Member" }
            val safeName = if (isVisibleCompanyOwner && !baseSafeName.contains("(Owner)", ignoreCase = true)) {
                "$baseSafeName (Owner)".take(40)
            } else {
                baseSafeName.take(40)
            }
            val safeType = if (messageType in setOf(
                    DirectMessage.TYPE_TEXT,
                    DirectMessage.TYPE_SCREENSHOT,
                    DirectMessage.TYPE_SUPPORT_HANDOFF
                )
            ) messageType else DirectMessage.TYPE_TEXT
            if (hideSenderName && thread.isGroup && thread.anonymousModeDisabled) {
                throw IllegalArgumentException("Anonymous Mode (Hide Name) has been disabled by the Group DM Administrator.")
            }
            val effectiveHideName = hideSenderName && thread.isGroup && !thread.anonymousModeDisabled && safeType == DirectMessage.TYPE_TEXT
            val payload = mutableMapOf<String, Any>(
                "threadId" to thread.id,
                "participantIds" to thread.participantIds,
                "senderId" to uid,
                "senderName" to safeName,
                "senderTier" to displayedSenderTier.name,
                "text" to cleanText,
                "messageType" to safeType,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (thread.companyOwnerId.isNotBlank()) {
                payload["companyOwnerId"] = thread.companyOwnerId
            }
            if (effectiveHideName) {
                payload["hideSenderName"] = true
            }
            if (cleanImage.isNotEmpty()) {
                payload["imageBase64"] = cleanImage
            }
            if (cleanAudio.isNotEmpty()) {
                payload["audioBase64"] = cleanAudio
                payload["audioDurationSec"] = safeAudioDuration.coerceAtLeast(1L)
            } else if (isQuickVideoMsg) {
                payload["audioDurationSec"] = safeAudioDuration.coerceIn(1L, 15L)
            }
            if (thread.disappearingDurationSec > 0L && safeType == DirectMessage.TYPE_TEXT) {
                payload["expiresAtMillis"] = System.currentTimeMillis() + (thread.disappearingDurationSec * 1000L)
            }

            val rawPreview = when {
                safeType == DirectMessage.TYPE_SCREENSHOT -> "📸 $cleanText"
                isQuickVideoMsg -> "🎬 Video (${safeAudioDuration.coerceIn(1L, 15L)}s)"
                cleanAudio.isNotEmpty() && cleanText.isNotEmpty() -> "🎤 $cleanText"
                cleanAudio.isNotEmpty() -> "🎤 Voice note (${com.example.media.formatVoiceDuration(safeAudioDuration.coerceAtLeast(1L))})"
                cleanImage.isNotEmpty() && cleanText.startsWith(DirectMessage.VIEW_ONCE_SNAP_MARKER) -> "🔥 View-once snap"
                cleanImage.isNotEmpty() && cleanText.isNotEmpty() -> "📷 $cleanText"
                cleanImage.isNotEmpty() -> "📷 Sent a snap"
                else -> cleanText
            }
            val previewText = (if (effectiveHideName) "Hidden Member: $rawPreview" else rawPreview).take(300)

            val unreadRecipients = thread.participantIds.filter { it != uid }
            val threadUpdate = mutableMapOf<String, Any>(
                "lastMessageText" to previewText,
                "lastMessageSenderId" to uid,
                "unreadByUserIds" to unreadRecipients,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val isParticipant = thread.participantIds.contains(uid)
            var nextTalkStreakCount = 0
            var nextTalkStreakDay = ""
            if (!thread.isGroup && isParticipant && !isVisibleCompanyOwner && safeType == DirectMessage.TYPE_TEXT) {
                val streakFields = computeNextTalkStreakUpdate(thread, uid)
                threadUpdate.putAll(streakFields)
                nextTalkStreakCount = (streakFields["talkStreakCount"] as? Number)?.toInt() ?: 0
                nextTalkStreakDay = streakFields["talkStreakLastMutualDay"] as? String ?: ""
            }
            if (!isVisibleCompanyOwner && isParticipant && thread.typingByUserId.containsKey(uid)) {
                threadUpdate["typingByUserId.$uid"] = FieldValue.delete()
            }
            val batch = db.batch()
            batch.set(msgRef, payload)
            batch.update(
                db.collection("directThreads").document(thread.id),
                threadUpdate
            )
            if (updatedPicTimestamps != null) {
                batch.update(
                    db.collection("users").document(uid),
                    mapOf(
                        "pictureUploadTimestamps" to updatedPicTimestamps,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            onMessageIdCreated(msgRef.id)
            // Award 7-day DM Talk Streak bonus ONLY for the user's single designated reward DM
            if (!thread.isGroup &&
                !thread.voxOfficial &&
                thread.companyOwnerId.isBlank() &&
                isParticipant &&
                !isVisibleCompanyOwner &&
                nextTalkStreakCount >= 7 &&
                (nextTalkStreakCount % 7 == 0) &&
                nextTalkStreakDay == utcDayKey() &&
                thread.talkStreakLastMutualDay != nextTalkStreakDay
            ) {
                runCatching {
                    claimDmStreakRewardIfEligible(
                        threadId = thread.id,
                        streakDays = nextTalkStreakCount,
                        buyerName = safeName
                    )
                }
            }
            if (isVoiceNoteMsg) {
                com.example.media.UsageQuotaManager.recordVoiceNoteSent()
            }
            // Youth Safety Monitoring: if an 18+ user sends a private DM to an under-18 user
            // on an unflagged 1:1 thread, immediately flag for Staff monitoring & alert Staff.
            if (!thread.isGroup &&
                !thread.reportStaffAccessOpen &&
                !thread.voxOfficial &&
                thread.companyOwnerId.isBlank() &&
                !senderTier.isStaff() &&
                !isVisibleCompanyOwner
            ) {
                val otherUid = thread.otherUserId(uid)
                if (otherUid.isNotBlank()) {
                    runCatching {
                        val myDir = db.collection("userDirectory").document(uid).get().await()
                            .toObject(DirectoryEntry::class.java)
                        flagAdultMinorPrivateDmIfNeeded(
                            threadId = thread.id,
                            callerUid = uid,
                            callerName = safeName,
                            callerIsAdult = myDir?.isAdult18Plus() == true,
                            callerIsMinor = myDir?.isMinor13To17() == true,
                            otherUserId = otherUid,
                            otherName = thread.otherName(uid)
                        )
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun setDirectThreadActivity(
        threadId: String,
        activityType: DmLiveActivityType?,
        customTtlMs: Long? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (threadId.isBlank()) return Result.success(Unit)
        return try {
            val value: Any = if (activityType != null) {
                val defaultTtlMs = when (activityType) {
                    DmLiveActivityType.TYPING -> DIRECT_TYPING_TTL_MS
                    DmLiveActivityType.LISTENING_CLIP -> 6_000L
                    DmLiveActivityType.RECORDING_PTT,
                    DmLiveActivityType.VOICE_TO_TEXT -> 12_000L
                }
                val ttlMs = customTtlMs?.coerceIn(1_500L, 12_000L) ?: defaultTtlMs
                DirectThread.encodeLiveActivityValue(
                    type = activityType,
                    expiresAtMillis = System.currentTimeMillis() + ttlMs
                )
            } else {
                FieldValue.delete()
            }
            db.collection("directThreads")
                .document(threadId)
                .update(mapOf("typingByUserId.$uid" to value))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.d("VoxStageRepository", "Live activity indicator update skipped for $threadId: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun setDirectThreadTyping(
        threadId: String,
        isTyping: Boolean
    ): Result<Unit> = setDirectThreadActivity(
        threadId = threadId,
        activityType = if (isTyping) DmLiveActivityType.TYPING else null
    )

    suspend fun toggleDirectMessageReaction(
        threadId: String,
        messageId: String,
        currentReactions: Map<String, String>,
        emoji: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (emoji !in DirectMessage.ALLOWED_REACTIONS) {
            return Result.failure(IllegalArgumentException("Unsupported reaction"))
        }
        val msgRef = db.collection("directThreads").document(threadId)
            .collection("messages").document(messageId)
        val path = msgRef.path
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(msgRef)
                if (!snap.exists()) {
                    throw IllegalStateException("Message no longer exists.")
                }
                val rawMap = (snap.get("reactionsByUserId") as? Map<*, *>)
                    ?: currentReactions
                val next = LinkedHashMap<String, String>()
                rawMap.forEach { (k, v) ->
                    val keyStr = k as? String
                    val valStr = v as? String
                    if (!keyStr.isNullOrBlank() && !valStr.isNullOrBlank()) {
                        next[keyStr] = valStr
                    }
                }
                if (next[uid] == emoji) {
                    next.remove(uid)
                } else {
                    next[uid] = emoji
                }
                tx.update(msgRef, "reactionsByUserId", next)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Observes shared reactions across all users for Official VOX mass messages.
     * Returns a map of `voxOfficialReactionKey(message) -> (userId -> emoji)`.
     */
    fun observeVoxOfficialReactions(): Flow<Map<String, Map<String, String>>> =
        db.collection("voxOfficialReactions")
            .snapshots()
            .map { snap ->
                val grouped = LinkedHashMap<String, MutableMap<String, String>>()
                snap.documents.forEach { doc ->
                    val msgKey = doc.getString("messageId")?.trim().orEmpty()
                    val reactorUid = doc.getString("userId")?.trim().orEmpty()
                    val emoji = doc.getString("emoji")?.trim().orEmpty()
                    if (msgKey.isNotBlank() && reactorUid.isNotBlank() && emoji.isNotBlank()) {
                        grouped.getOrPut(msgKey) { LinkedHashMap() }[reactorUid] = emoji
                    }
                }
                grouped.mapValues { it.value.toMap() }
            }
            .catch { err ->
                Log.w(TAG, "Error observing voxOfficialReactions", unwrapFirestoreError(err))
                emit(emptyMap())
            }

    /**
     * Toggles the signed-in user's reaction on an Official VOX mass message in the shared
     * `voxOfficialReactions` collection so every user viewing their own `vox_official_<uid>`
     * copy sees the reaction in real time, and keeps the user's local message copy in sync.
     */
    suspend fun toggleVoxOfficialMessageReaction(
        threadId: String,
        message: DirectMessage,
        emoji: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (emoji !in DirectMessage.ALLOWED_REACTIONS) {
            return Result.failure(IllegalArgumentException("Unsupported reaction"))
        }
        val msgKey = voxOfficialReactionKey(message)
        val docId = "${msgKey}__${uid}"
        val sharedRef = db.collection("voxOfficialReactions").document(docId)
        val path = sharedRef.path
        return try {
            val snap = sharedRef.get().await()
            val existingSharedEmoji = snap.getString("emoji").orEmpty()
            val existingLocalEmoji = message.reactionsByUserId[uid].orEmpty()
            val isRemoving = existingSharedEmoji == emoji || (!snap.exists() && existingLocalEmoji == emoji)
            if (isRemoving) {
                if (snap.exists()) {
                    sharedRef.delete().await()
                }
            } else {
                sharedRef.set(
                    mapOf(
                        "messageId" to msgKey,
                        "userId" to uid,
                        "emoji" to emoji,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            // Best-effort sync of the viewer's own thread copy (keeps lock-screen preview & fast-cache aligned)
            if (threadId.isNotBlank() && message.id.isNotBlank()) {
                runCatching {
                    val localMsgRef = db.collection("directThreads").document(threadId)
                        .collection("messages").document(message.id)
                    db.runTransaction { tx ->
                        val localSnap = tx.get(localMsgRef)
                        if (!localSnap.exists()) return@runTransaction
                        val rawMap = (localSnap.get("reactionsByUserId") as? Map<*, *>).orEmpty()
                        val next = LinkedHashMap<String, String>()
                        rawMap.forEach { (k, v) ->
                            val ks = k as? String
                            val vs = v as? String
                            if (!ks.isNullOrBlank() && !vs.isNullOrBlank()) next[ks] = vs
                        }
                        if (isRemoving) {
                            next.remove(uid)
                        } else {
                            next[uid] = emoji
                        }
                        tx.update(localMsgRef, "reactionsByUserId", next)
                    }.await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun hideDirectMessageForSelf(
        threadId: String,
        messageId: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (threadId.isBlank() || messageId.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid message reference"))
        }
        val threadRef = db.collection("directThreads").document(threadId)
        val msgRef = threadRef.collection("messages").document(messageId)
        val path = msgRef.path
        return try {
            val threadSnap = threadRef.get().await()
            val pinnedIds = extractPinnedMessageIdsFromSnap(threadSnap)
            if (pinnedIds.contains(messageId)) {
                return Result.failure(IllegalStateException("Pinned messages cannot be deleted until unpinned."))
            }
            msgRef.update("hiddenByUserIds", FieldValue.arrayUnion(uid)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun reportDirectMessage(
        threadId: String,
        peerTitle: String,
        reporterName: String,
        message: DirectMessage,
        category: ReportCategory,
        extraDetails: String,
        isGroupThread: Boolean = false
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("safetyReports").document()
        val path = ref.path
        return try {
            val excerpt = when {
                message.text.isNotBlank() -> "\"${message.text.trim().take(160)}\""
                message.imageBase64.isNotBlank() -> "[Private photo snap]"
                message.audioBase64.isNotBlank() -> "[Private voice note]"
                else -> "[Private message]"
            }
            val note = extraDetails.trim()
            val combinedDetails = buildString {
                if (message.hideSenderName) {
                    append("[Hidden-Name Group DM Message] ")
                }
                append("Reported DM: ")
                append(excerpt)
                if (note.isNotEmpty()) {
                    append(" — ")
                    append(note)
                }
            }.take(400)
            val safeReporterName = reporterName.trim().ifBlank { "Member" }.take(40)
            val safeTargetId = message.senderId.ifBlank { uid }.take(128)
            val safeTargetName = message.senderName.trim().ifBlank { "Member" }.take(40)
            val titlePrefix = if (isGroupThread) "Group DM: " else "Private Chat: "
            val payload = mapOf(
                "reporterId" to uid,
                "reporterName" to safeReporterName,
                "roomId" to threadId.take(260),
                "roomTitle" to "$titlePrefix${peerTitle.ifBlank { "DM" }}".take(60),
                "roomHostId" to uid,
                "targetUserId" to safeTargetId,
                "targetName" to safeTargetName,
                "category" to category.name,
                "details" to combinedDetails,
                "status" to ReportStatus.OPEN.name,
                "resolutionNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            commitReportWithAutomatedStrikes(
                reportRef = ref,
                reportPayload = payload,
                reporterId = uid,
                reporterName = safeReporterName,
                targetUserId = safeTargetId,
                targetName = safeTargetName,
                category = category.name,
                details = combinedDetails
            )
            if (isGroupThread && threadId.isNotBlank()) {
                runCatching {
                    db.collection("directThreads").document(threadId).update(
                        mapOf(
                            "reportStaffAccessOpen" to true,
                            "lastReportedAtMillis" to System.currentTimeMillis(),
                            "lastReportSummary" to "Message from $safeTargetName reported by $safeReporterName (${category.label})".take(240),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun reportGroupDmUser(
        thread: DirectThread,
        reporterName: String,
        targetUserId: String,
        targetName: String,
        category: ReportCategory,
        extraDetails: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("safetyReports").document()
        val path = ref.path
        return try {
            require(thread.isGroup) { "User reporting here is for Group DMs." }
            require(targetUserId.isNotBlank() && targetUserId != uid) { "Select another member to report." }
            val safeReporterName = reporterName.trim().ifBlank { "Member" }.take(40)
            val safeTargetName = targetName.trim().ifBlank { "Member" }.take(40)
            val note = extraDetails.trim()
            val combinedDetails = buildString {
                append("Reported Group DM member $safeTargetName (${category.label})")
                if (note.isNotEmpty()) {
                    append(" — ")
                    append(note)
                }
            }.take(400)
            val groupLabel = thread.groupName.ifBlank { "Group DM" }
            val payload = mapOf(
                "reporterId" to uid,
                "reporterName" to safeReporterName,
                "roomId" to thread.id.take(260),
                "roomTitle" to "Group DM: $groupLabel".take(60),
                "roomHostId" to uid,
                "targetUserId" to targetUserId.take(128),
                "targetName" to safeTargetName,
                "category" to category.name,
                "details" to combinedDetails,
                "status" to ReportStatus.OPEN.name,
                "resolutionNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            commitReportWithAutomatedStrikes(
                reportRef = ref,
                reportPayload = payload,
                reporterId = uid,
                reporterName = safeReporterName,
                targetUserId = targetUserId,
                targetName = safeTargetName,
                category = category.name,
                details = combinedDetails
            )
            runCatching {
                db.collection("directThreads").document(thread.id).update(
                    mapOf(
                        "reportStaffAccessOpen" to true,
                        "lastReportedAtMillis" to System.currentTimeMillis(),
                        "lastReportSummary" to "User $safeTargetName reported by $safeReporterName (${category.label})".take(240),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markDirectThreadRead(
        thread: DirectThread,
        sendReadReceipt: Boolean = true
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        if (!thread.participantIds.contains(uid)) return Result.success(Unit)
        val needsClearUnread = thread.unreadByUserIds.contains(uid)
        val allowReceipt = sendReadReceipt && thread.isReadReceiptsEnabledFor(uid)
        val threadUpdatedMs = thread.updatedAt?.toDate()?.time ?: 0L
        val myLastReadMs = thread.lastReadMillisFor(uid)
        val needsReceiptBump = allowReceipt &&
            thread.lastMessageSenderId.isNotBlank() &&
            thread.lastMessageSenderId != uid &&
            (needsClearUnread || myLastReadMs < threadUpdatedMs)
        val needsAckPriorityChirp = thread.hasActivePriorityChirpFor(uid)
        if (!needsClearUnread && !needsReceiptBump && !needsAckPriorityChirp) return Result.success(Unit)
        val path = "directThreads/${thread.id}"
        return try {
            val updates = mutableMapOf<String, Any>(
                "unreadByUserIds" to thread.unreadByUserIds.filter { it != uid }
            )
            if (allowReceipt && !thread.hasAnyBlock()) {
                val updatedMap = thread.readTimestampsByUserId.toMutableMap()
                updatedMap[uid] = maxOf(System.currentTimeMillis(), threadUpdatedMs + 1L)
                updates["readTimestampsByUserId"] = updatedMap
            }
            if (needsAckPriorityChirp) {
                updates["lastPriorityChirpAcknowledgedBy"] =
                    (thread.lastPriorityChirpAcknowledgedBy + uid).distinct().take(20)
            }
            db.collection("directThreads").document(thread.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- PUBLIC USER PROFILES & PROFILE POSTS (UPDATES, PICTURES, TEXT) ---

    fun observeDirectoryEntry(userId: String): Flow<DirectoryEntry?> = flow {
        val uid = requireUserId()
        val path = "userDirectory/$userId"
        emitAll(
            db.collection("userDirectory").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            DirectoryEntry::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observePostsByUser(targetUserId: String): Flow<List<ProfilePost>> = flow {
        val uid = requireUserId()
        val path = "profilePosts"
        emitAll(
            db.collection("profilePosts")
                .whereEqualTo("authorId", targetUserId)
                .snapshots()
                .map { snap ->
                    snap.safeToObjects(
                        ProfilePost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                        .filterNot { it.isStory() }
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun fetchRecentPostsByUser(
        targetUserId: String,
        limit: Int = 3
    ): List<ProfilePost> {
        val cleanTarget = targetUserId.trim()
        if (cleanTarget.isBlank() || auth.currentUser == null) return emptyList()
        return runCatching {
            db.collection("profilePosts")
                .whereEqualTo("authorId", cleanTarget)
                .get()
                .await()
                .safeToObjects(
                    ProfilePost::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                .filterNot { it.isStory() }
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                .take(limit.coerceIn(1, 10))
        }.getOrDefault(emptyList())
    }

    suspend fun fetchPhotoPostsByUser(
        targetUserId: String,
        limit: Int = 100
    ): List<ProfilePost> {
        val cleanTarget = targetUserId.trim()
        if (cleanTarget.isBlank() || auth.currentUser == null) return emptyList()
        return runCatching {
            db.collection("profilePosts")
                .whereEqualTo("authorId", cleanTarget)
                .get()
                .await()
                .safeToObjects(
                    ProfilePost::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                .filter { !it.isStory() && it.imageBase64.isNotBlank() }
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                .take(limit.coerceIn(1, 200))
        }.getOrDefault(emptyList())
    }

    fun observeRecentProfilePosts(): Flow<List<ProfilePost>> = flow {
        val uid = requireUserId()
        val path = "profilePosts"
        emitAll(
            db.collection("profilePosts")
                .snapshots()
                .map { snap ->
                    val nowMs = System.currentTimeMillis()
                    snap.safeToObjects(
                        ProfilePost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                        .filterNot { it.isStory() }
                        .distinctBy { it.id.ifBlank { "${it.authorId}_${it.createdAt?.seconds ?: 0L}_${it.hashCode()}" } }
                        .sortedWith(
                            compareByDescending<ProfilePost> { it.isCurrentlyBoosted(nowMs) }
                                .thenByDescending { if (it.isCurrentlyBoosted(nowMs)) it.boostedAtMillis else 0L }
                                .thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
                        ).take(80)
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Observes active 24-hour Stories (Snapchat/Facebook-style) stored in profilePosts
     * with the [[VOX_STORY:...]] prefix. Automatically excludes stories older than 24 hours
     * and cleans up any expired stories authored by the current user so they auto-delete after 24h.
     */
    fun observeActiveStories(): Flow<List<ProfilePost>> = flow {
        val uid = requireUserId()
        val path = "profilePosts"
        val cleanedIds = HashSet<String>()
        emitAll(
            db.collection("profilePosts")
                .snapshots()
                .map { snap ->
                    val nowMs = System.currentTimeMillis()
                    val allDocs = snap.safeToObjects(
                        ProfilePost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    // Auto-delete expired 24h stories authored by the current user
                    val myExpired = allDocs.filter { post ->
                        post.isExpiredStory(nowMs) &&
                            post.authorId == uid &&
                            post.id.isNotBlank() &&
                            cleanedIds.add(post.id)
                    }
                    if (myExpired.isNotEmpty()) {
                        myExpired.forEach { expired ->
                            db.collection("profilePosts").document(expired.id)
                                .collection("storyChunks")
                                .get()
                                .addOnSuccessListener { chunkSnap ->
                                    chunkSnap.documents.forEach { it.reference.delete() }
                                    db.collection("profilePosts").document(expired.id).delete()
                                }
                                .addOnFailureListener {
                                    db.collection("profilePosts").document(expired.id).delete()
                                }
                        }
                    }
                    allDocs
                        .filter { it.isActiveStory(nowMs) }
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: nowMs }
                        .take(120)
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Updates the user's "Only allow friends to see my story" privacy setting
     * in both users/{uid} and userDirectory/{uid}.
     */
    suspend fun updateStoryFriendsOnly(
        enabled: Boolean,
        currentProfile: UserProfile,
        currentStaffTier: StaffTier
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "storyFriendsOnly" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            syncUserDirectoryEntry(
                userId = uid,
                displayName = currentProfile.displayName,
                handle = currentProfile.handle,
                bio = currentProfile.bio,
                avatarColorHex = currentProfile.avatarColorHex,
                photoBase64 = currentProfile.photoBase64,
                staffTier = currentStaffTier,
                storyFriendsOnly = enabled
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Loads chunked video bytes for a short video clip Story.
     */
    suspend fun loadStoryVideoChunks(storyId: String): Result<List<ReelChunk>> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "profilePosts/$storyId/storyChunks"
        return try {
            val snap = db.collection("profilePosts")
                .document(storyId)
                .collection("storyChunks")
                .orderBy("chunkIndex")
                .get()
                .await()
            val chunks = snap.toObjects(ReelChunk::class.java).sortedBy { it.chunkIndex }
            Result.success(chunks)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (auth.currentUser?.uid == uid) {
                handleFirestoreError(e, OperationType.LIST, path)
            }
            Result.failure(e)
        }
    }

    /**
     * Publishes a 24-hour Snapchat/Facebook-style Story (photo + optional text, text with gradient background, or short video clip).
     * Free members can post up to 3 Stories per rolling 7-day window; VOX Pro/VIP/paid members and Staff are unlimited.
     */
    suspend fun createStory(
        myProfile: UserProfile,
        myTier: StaffTier,
        caption: String,
        imageBase64: String,
        backgroundStyleId: String,
        friendsOnly: Boolean = myProfile.storyFriendsOnly,
        preparedVideo: com.example.media.PreparedReelVideo? = null,
        onStoryCreated: (ProfilePost) -> Unit = {}
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("profilePosts").document()
        val path = docRef.path
        return try {
            val cleanCaption = caption.trim().take(880)
            val effectiveImage = (preparedVideo?.thumbnailBase64 ?: imageBase64).trim()
            val isVideo = preparedVideo != null
            require(cleanCaption.isNotEmpty() || effectiveImage.isNotEmpty() || isVideo) {
                "Write a Story message, add a photo, or pick a short video clip first."
            }
            require(effectiveImage.length <= 460_000) {
                "Story photo is too large. Try selecting another photo."
            }
            val encodedText = ProfilePost.encodeStoryText(
                backgroundStyleId = backgroundStyleId,
                caption = cleanCaption,
                friendsOnly = friendsOnly,
                isVideo = isVideo,
                videoDurationSec = preparedVideo?.durationSec?.toInt() ?: 0
            )
            val safeName = myProfile.displayName.trim().ifBlank { "Member" }.take(40)
            val safeHandle = myProfile.handle.trim().replace(" ", "_").ifBlank { "vox_user" }.take(30)
            val safeColor = if (Regex("^#[0-9A-Fa-f]{6}$").matches(myProfile.avatarColorHex)) myProfile.avatarColorHex else "#0088FF"
            val safeAvatarPhoto = if (myProfile.photoBase64.length <= 140_000) myProfile.photoBase64 else ""

            val storyPayload = mapOf(
                "authorId" to uid,
                "authorName" to safeName,
                "authorHandle" to safeHandle,
                "authorColorHex" to safeColor,
                "authorPhotoBase64" to safeAvatarPhoto,
                "authorTier" to myTier.name,
                "text" to encodedText,
                "imageBase64" to effectiveImage,
                "locked" to false,
                "unlockPricePoints" to 2L,
                "unlockedByUserIds" to emptyList<String>(),
                "boostedAtMillis" to 0L,
                "boostedUntilMillis" to 0L,
                "likedByUserIds" to emptyList<String>(),
                "commentCount" to 0L,
                "shareCount" to 0L,
                "viewCount" to 0L,
                "sharedFromPostId" to "",
                "sharedFromAuthorId" to "",
                "sharedFromAuthorName" to "",
                "sharedFromAuthorHandle" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            // Always enforce weekly Story quota (3/week for free members; unlimited for Pro/VIP/paid/Staff)
            val updatedWeeklyStoryTimestamps = reserveWeeklyDiscoveryPhotoSlot(uid, myTier)
            val updatedPicTimestamps = if (effectiveImage.isNotEmpty()) {
                reservePictureUploadSlot(uid)
            } else null

            val userRef = db.collection("users").document(uid)
            if (updatedWeeklyStoryTimestamps != null || updatedPicTimestamps != null) {
                val batch = db.batch()
                batch.set(docRef, storyPayload)
                val userPatch = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (updatedWeeklyStoryTimestamps != null) {
                    userPatch["discoveryPhotoTimestamps"] = updatedWeeklyStoryTimestamps
                }
                if (updatedPicTimestamps != null) {
                    userPatch["pictureUploadTimestamps"] = updatedPicTimestamps
                }
                batch.update(userRef, userPatch)
                batch.commit().await()
            } else {
                docRef.set(storyPayload).await()
            }

            // Upload video clip chunks if this Story is a short video clip
            if (preparedVideo != null && preparedVideo.chunksBase64.isNotEmpty()) {
                val chunksCol = docRef.collection("storyChunks")
                preparedVideo.chunksBase64.forEachIndexed { idx, chunkData ->
                    chunksCol.document("chunk_$idx").set(
                        mapOf(
                            "reelId" to docRef.id,
                            "authorId" to uid,
                            "chunkIndex" to idx,
                            "dataBase64" to chunkData
                        )
                    ).await()
                }
            }
            onStoryCreated(
                ProfilePost(
                    id = docRef.id,
                    authorId = uid,
                    authorName = safeName,
                    authorHandle = safeHandle,
                    authorColorHex = safeColor,
                    authorPhotoBase64 = safeAvatarPhoto,
                    authorTier = myTier.name,
                    text = encodedText,
                    imageBase64 = effectiveImage
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createProfilePost(
        myProfile: UserProfile,
        myTier: StaffTier,
        text: String,
        imageBase64: String,
        locked: Boolean = false,
        boostToTop: Boolean = false,
        onPostCreated: (ProfilePost) -> Unit = {}
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("profilePosts").document()
        val path = docRef.path
        return try {
            val cleanText = text.trim().take(1000)
            val cleanImage = imageBase64.trim()
            require(cleanText.isNotEmpty() || cleanImage.isNotEmpty()) {
                "Write an update or attach a picture before posting."
            }
            require(cleanImage.length <= 460_000) {
                "Image is too large to post. Try selecting another photo."
            }
            val safeName = myProfile.effectiveDisplayName().trim().ifBlank { "Member" }.take(40)
            val safeHandle = myProfile.effectiveHandle(myTier).trim().replace(" ", "_").ifBlank { "vox_user" }.take(30)
            val safeColor = if (Regex("^#[0-9A-Fa-f]{6}$").matches(myProfile.avatarColorHex)) myProfile.avatarColorHex else "#0088FF"
            val effectivePhoto = myProfile.effectivePhotoBase64(myTier)
            val safeAvatarPhoto = if (effectivePhoto.length <= 140_000) effectivePhoto else ""
            val displayedTier = myProfile.displayedStaffTier(myTier)

            val nowMs = System.currentTimeMillis()
            val boostedAt = if (boostToTop) nowMs else 0L
            val boostedUntil = if (boostToTop) nowMs + 24L * 60L * 60L * 1000L else 0L

            val postPayload = mapOf(
                "authorId" to uid,
                "authorName" to safeName,
                "authorHandle" to safeHandle,
                "authorColorHex" to safeColor,
                "authorPhotoBase64" to safeAvatarPhoto,
                "authorTier" to displayedTier.name,
                "text" to cleanText,
                "imageBase64" to cleanImage,
                "locked" to false,
                "unlockPricePoints" to 2L,
                "unlockedByUserIds" to emptyList<String>(),
                "boostedAtMillis" to boostedAt,
                "boostedUntilMillis" to boostedUntil,
                "likedByUserIds" to emptyList<String>(),
                "commentCount" to 0L,
                "shareCount" to 0L,
                "viewCount" to 0L,
                "sharedFromPostId" to "",
                "sharedFromAuthorId" to "",
                "sharedFromAuthorName" to "",
                "sharedFromAuthorHandle" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val updatedPicTimestamps = if (cleanImage.isNotEmpty()) {
                reservePictureUploadSlot(uid)
            } else null
            val updatedWeeklyDiscoveryTimestamps = if (cleanImage.isNotEmpty()) {
                reserveWeeklyDiscoveryPhotoSlot(uid, myTier)
            } else null

            val userRef = db.collection("users").document(uid)
            val freeStaffBoost = boostToTop && myTier.isStaff()
            if (boostToTop && !freeStaffBoost) {
                val userSnap = userRef.get().await()
                val currentPoints = (userSnap.get("pointsBalance") as? Number)?.toLong() ?: 0L
                require(currentPoints >= 5L) {
                    "Not enough points. Boosting to the top of Discovery costs 5 points (\$5) — buy points in Profile Settings."
                }
                val txRef = db.collection("pointTransactions").document()
                val batch = db.batch()
                val userPatch = mutableMapOf<String, Any>(
                    "pointsBalance" to FieldValue.increment(-5L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (updatedPicTimestamps != null) {
                    userPatch["pictureUploadTimestamps"] = updatedPicTimestamps
                }
                if (updatedWeeklyDiscoveryTimestamps != null) {
                    userPatch["discoveryPhotoTimestamps"] = updatedWeeklyDiscoveryTimestamps
                }
                batch.update(userRef, userPatch)
                batch.set(docRef, postPayload)
                batch.set(
                    txRef,
                    mapOf(
                        "type" to PointTransactionType.BOOST_POST.name,
                        "buyerId" to uid,
                        "buyerName" to safeName,
                        "creatorId" to "",
                        "creatorName" to "",
                        "postId" to docRef.id,
                        "pointsDelta" to -5L,
                        "grossCents" to 500L,
                        "creatorShareCents" to 0L,
                        "platformShareCents" to 500L,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            } else if (updatedPicTimestamps != null || updatedWeeklyDiscoveryTimestamps != null) {
                val batch = db.batch()
                batch.set(docRef, postPayload)
                val userPatch = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (updatedPicTimestamps != null) {
                    userPatch["pictureUploadTimestamps"] = updatedPicTimestamps
                }
                if (updatedWeeklyDiscoveryTimestamps != null) {
                    userPatch["discoveryPhotoTimestamps"] = updatedWeeklyDiscoveryTimestamps
                }
                batch.update(userRef, userPatch)
                batch.commit().await()
            } else {
                docRef.set(postPayload).await()
            }

            if (freeStaffBoost && myTier == StaffTier.SUPPORT) {
                logSupportSelfPerkUsage(
                    staffName = safeName,
                    perkType = AppPerkType.POST_BOOST_24H,
                    detail = "Boosted new post to top of Discovery (24h · Free Staff Perk)"
                )
            }

            runCatching {
                val dirRef = db.collection("userDirectory").document(uid)
                if (dirRef.get().await().exists()) {
                    dirRef.update(
                        mapOf(
                            "postCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            onPostCreated(
                ProfilePost(
                    id = docRef.id,
                    authorId = uid,
                    authorName = safeName,
                    authorHandle = safeHandle,
                    authorColorHex = safeColor,
                    authorPhotoBase64 = safeAvatarPhoto,
                    authorTier = myTier.name,
                    text = cleanText,
                    imageBase64 = cleanImage
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Pays 5 points ($5) atomically (or FREE for Support Staff & Admins) to boost an existing post to the top of Discovery for 24 hours.
     */
    suspend fun boostProfilePost(
        post: ProfilePost,
        buyerName: String,
        staffTier: StaffTier = StaffTier.USER
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "profilePosts/${post.id}"
        return try {
            require(post.authorId == uid) { "You can only boost your own posts." }
            val nowMs = System.currentTimeMillis()
            val boostUntilMs = nowMs + 24L * 60L * 60L * 1000L
            val postRef = db.collection("profilePosts").document(post.id)
            val safeName = buyerName.trim().ifBlank { "Member" }.take(40)

            if (staffTier.isStaff()) {
                postRef.update(
                    mapOf(
                        "boostedAtMillis" to nowMs,
                        "boostedUntilMillis" to boostUntilMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                if (staffTier == StaffTier.SUPPORT) {
                    logSupportSelfPerkUsage(
                        staffName = safeName,
                        perkType = AppPerkType.POST_BOOST_24H,
                        detail = "Boosted post to top of Discovery (24h · Free Staff Perk)"
                    )
                }
                return Result.success(Unit)
            }

            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val currentPoints = (userSnap.get("pointsBalance") as? Number)?.toLong() ?: 0L
            require(currentPoints >= 5L) {
                "Not enough points. Boosting a post to the top of Discovery costs 5 points (\$5) — buy points in Profile Settings."
            }

            val txRef = db.collection("pointTransactions").document()

            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "pointsBalance" to FieldValue.increment(-5L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                postRef,
                mapOf(
                    "boostedAtMillis" to nowMs,
                    "boostedUntilMillis" to boostUntilMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                txRef,
                mapOf(
                    "type" to PointTransactionType.BOOST_POST.name,
                    "buyerId" to uid,
                    "buyerName" to safeName,
                    "creatorId" to "",
                    "creatorName" to "",
                    "postId" to post.id,
                    "pointsDelta" to -5L,
                    "grossCents" to 500L,
                    "creatorShareCents" to 0L,
                    "platformShareCents" to 500L,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observePostComments(postId: String): Flow<List<PostComment>> = flow {
        val uid = requireUserId()
        val path = "profilePosts/$postId/comments"
        emitAll(
            db.collection("profilePosts")
                .document(postId)
                .collection("comments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        PostComment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addPostComment(
        post: ProfilePost,
        myProfile: UserProfile,
        myTier: StaffTier,
        text: String,
        replyTo: PostComment? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanText = text.trim().take(500)
        if (cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("Write a comment before sending."))
        }
        val postRef = db.collection("profilePosts").document(post.id)
        val commentRef = postRef.collection("comments").document()
        val path = commentRef.path
        return try {
            val safeName = myProfile.effectiveDisplayName().trim().ifBlank { "Member" }.take(40)
            val rawHandle = myProfile.effectiveHandle(myTier).trim().replace(" ", "_").take(30)
            val safeHandle = if (rawHandle.length >= 2) rawHandle else "vox_user"
            val safeColor = if (Regex("^#[0-9A-Fa-f]{6}$").matches(myProfile.avatarColorHex)) myProfile.avatarColorHex else "#0088FF"
            val effectivePhoto = myProfile.effectivePhotoBase64(myTier)
            val safeAvatarPhoto = if (effectivePhoto.length <= 140_000) effectivePhoto else ""
            val displayedTier = myProfile.displayedStaffTier(myTier)

            val commentPayload = mutableMapOf<String, Any>(
                "postId" to post.id,
                "authorId" to uid,
                "authorName" to safeName,
                "authorHandle" to safeHandle,
                "authorColorHex" to safeColor,
                "authorPhotoBase64" to safeAvatarPhoto,
                "authorTier" to displayedTier.name,
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (replyTo != null && replyTo.id.isNotBlank()) {
                commentPayload["replyToCommentId"] = replyTo.id.take(128)
                commentPayload["replyToAuthorId"] = replyTo.authorId.take(128)
                commentPayload["replyToAuthorName"] = replyTo.authorName.trim().ifBlank { "Member" }.take(40)
                commentPayload["replyToText"] = replyTo.text.trim().take(200)
            }

            val batch = db.batch()
            batch.set(commentRef, commentPayload)
            batch.update(
                postRef,
                mapOf(
                    "commentCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePostCommentReaction(
        postId: String,
        commentId: String,
        emoji: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (postId.isBlank() || commentId.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid comment reference"))
        }
        if (emoji !in ProfilePost.ALLOWED_REACTIONS) {
            return Result.failure(IllegalArgumentException("Unsupported reaction"))
        }
        val commentRef = db.collection("profilePosts").document(postId)
            .collection("comments").document(commentId)
        val path = commentRef.path
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(commentRef)
                if (!snap.exists()) {
                    throw IllegalStateException("This comment is no longer available.")
                }
                @Suppress("UNCHECKED_CAST")
                val rawMap = (snap.get("reactionsByUserId") as? Map<String, Any?>) ?: emptyMap()
                val next = mutableMapOf<String, String>()
                rawMap.forEach { (k, v) ->
                    val str = v as? String
                    if (k.isNotBlank() && !str.isNullOrBlank()) {
                        next[k] = str
                    }
                }
                if (next[uid] == emoji) {
                    next.remove(uid)
                } else {
                    next[uid] = emoji
                }
                tx.update(commentRef, "reactionsByUserId", next)
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun reportProfileContent(
        post: ProfilePost,
        contentTypeLabel: String,
        reporterName: String,
        category: ReportCategory,
        extraDetails: String,
        comment: PostComment? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("safetyReports").document()
        val path = ref.path
        return try {
            require(post.id.isNotBlank()) { "Content reference is missing." }
            val targetUid = (comment?.authorId ?: post.authorId).trim()
            val safeTargetName = (comment?.authorName ?: post.authorName).trim().ifBlank { "Member" }.take(40)
            require(targetUid.isNotBlank()) { "Content author is missing." }
            val safeReporterName = reporterName.trim().ifBlank { "Member" }.take(40)
            val safeType = contentTypeLabel.trim().ifBlank {
                when {
                    comment != null -> "Comment"
                    post.isStory() -> "Story"
                    post.imageBase64.isNotBlank() -> "Picture"
                    else -> "Post"
                }
            }.take(20)
            val excerpt = when {
                comment != null -> "\"${comment.text.trim().take(140)}\""
                post.isStory() -> {
                    val snippet = post.storyDisplayText().trim().take(120)
                    when {
                        snippet.isNotBlank() -> "\"$snippet\""
                        post.isVideoStory() -> "[Video Story]"
                        else -> "[Photo Story]"
                    }
                }
                post.text.isNotBlank() -> "\"${post.text.trim().take(140)}\""
                post.imageBase64.isNotBlank() -> "[Photo post]"
                else -> "[Post]"
            }
            val note = extraDetails.trim()
            val combinedDetails = buildString {
                append("Reported ")
                append(safeType)
                append(" (")
                append(category.label)
                append("): ")
                append(excerpt)
                if (note.isNotEmpty()) {
                    append(" — ")
                    append(note)
                }
            }.take(400)
            val roomTitle = "$safeType by $safeTargetName".take(60)
            val payload = mapOf(
                "reporterId" to uid,
                "reporterName" to safeReporterName,
                "roomId" to post.id.take(260),
                "roomTitle" to roomTitle,
                "roomHostId" to uid,
                "targetUserId" to targetUid.take(128),
                "targetName" to safeTargetName,
                "category" to category.name,
                "details" to combinedDetails,
                "status" to ReportStatus.OPEN.name,
                "resolutionNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            commitReportWithAutomatedStrikes(
                reportRef = ref,
                reportPayload = payload,
                reporterId = uid,
                reporterName = safeReporterName,
                targetUserId = targetUid.take(128),
                targetName = safeTargetName,
                category = category.name,
                details = combinedDetails
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun reportReel(
        reel: Reel,
        reporterName: String,
        category: ReportCategory,
        extraDetails: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("safetyReports").document()
        val path = ref.path
        return try {
            require(reel.id.isNotBlank()) { "Reel reference is missing." }
            val targetUid = reel.authorId.trim()
            val safeTargetName = reel.authorName.trim().ifBlank { "Member" }.take(40)
            require(targetUid.isNotBlank()) { "Reel author is missing." }
            val safeReporterName = reporterName.trim().ifBlank { "Member" }.take(40)
            val excerpt = when {
                reel.caption.isNotBlank() -> "\"${reel.caption.trim().take(140)}\""
                reel.overlayText.isNotBlank() -> "\"${reel.overlayText.trim().take(140)}\""
                reel.isPhotoReel() -> "[Picture Reel]"
                else -> "[Video Reel (${reel.formattedDuration()})]"
            }
            val note = extraDetails.trim()
            val combinedDetails = buildString {
                append("Reported Reel (")
                append(category.label)
                append("): ")
                append(excerpt)
                if (note.isNotEmpty()) {
                    append(" — ")
                    append(note)
                }
            }.take(400)
            val roomTitle = "Reel by $safeTargetName".take(60)
            val payload = mapOf(
                "reporterId" to uid,
                "reporterName" to safeReporterName,
                "roomId" to reel.id.take(260),
                "roomTitle" to roomTitle,
                "roomHostId" to uid,
                "targetUserId" to targetUid.take(128),
                "targetName" to safeTargetName,
                "category" to category.name,
                "details" to combinedDetails,
                "status" to ReportStatus.OPEN.name,
                "resolutionNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            commitReportWithAutomatedStrikes(
                reportRef = ref,
                reportPayload = payload,
                reporterId = uid,
                reporterName = safeReporterName,
                targetUserId = targetUid.take(128),
                targetName = safeTargetName,
                category = category.name,
                details = combinedDetails
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePostComment(
        postId: String,
        commentId: String
    ): Result<Unit> {
        val postRef = db.collection("profilePosts").document(postId)
        val commentRef = postRef.collection("comments").document(commentId)
        val path = commentRef.path
        return try {
            commentRef.delete().await()
            runCatching {
                val snap = postRef.get().await()
                val current = (snap.get("commentCount") as? Number)?.toLong() ?: 0L
                if (snap.exists() && current > 0L) {
                    postRef.update(
                        mapOf(
                            "commentCount" to (current - 1L).coerceAtLeast(0L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun editPostComment(
        postId: String,
        comment: PostComment,
        newText: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (postId.isBlank() || comment.id.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid comment."))
        }
        if (comment.authorId != uid) {
            return Result.failure(IllegalStateException("You can only edit your own comments."))
        }
        val cleanText = newText.trim().take(500)
        if (cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("Comment cannot be empty."))
        }
        val commentRef = db.collection("profilePosts").document(postId)
            .collection("comments").document(comment.id)
        val path = commentRef.path
        return try {
            commentRef.update(
                mapOf(
                    "text" to cleanText,
                    "edited" to true
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Reposts an unlocked post/picture onto the signed-in user's profile & Discovery feed.
     * Locked pictures are strictly blocked both here and in Firestore Security Rules.
     */
    suspend fun shareProfilePostToFeed(
        originalPost: ProfilePost,
        myProfile: UserProfile,
        myTier: StaffTier,
        note: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val newPostRef = db.collection("profilePosts").document()
        val path = newPostRef.path
        return try {
            require(!originalPost.locked) { "Locked pictures cannot be shared." }
            val safeName = myProfile.displayName.trim().ifBlank { "Member" }.take(40)
            val safeHandle = myProfile.handle.trim().replace(" ", "_").ifBlank { "vox_user" }.take(30)
            val safeColor = if (Regex("^#[0-9A-Fa-f]{6}$").matches(myProfile.avatarColorHex)) myProfile.avatarColorHex else "#0088FF"
            val safeAvatarPhoto = if (myProfile.photoBase64.length <= 140_000) myProfile.photoBase64 else ""

            val cleanNote = note.trim().take(280)
            val combinedText = when {
                cleanNote.isNotEmpty() && originalPost.text.isNotBlank() ->
                    "$cleanNote\n\n${originalPost.text}".take(1000)
                cleanNote.isNotEmpty() -> cleanNote.take(1000)
                else -> originalPost.text.take(1000)
            }
            val origRef = db.collection("profilePosts").document(originalPost.id)

            val batch = db.batch()
            batch.set(
                newPostRef,
                mapOf(
                    "authorId" to uid,
                    "authorName" to safeName,
                    "authorHandle" to safeHandle,
                    "authorColorHex" to safeColor,
                    "authorPhotoBase64" to safeAvatarPhoto,
                    "authorTier" to myTier.name,
                    "text" to combinedText,
                    "imageBase64" to originalPost.imageBase64,
                    "locked" to false,
                    "unlockPricePoints" to 2L,
                    "unlockedByUserIds" to emptyList<String>(),
                    "boostedAtMillis" to 0L,
                    "boostedUntilMillis" to 0L,
                    "likedByUserIds" to emptyList<String>(),
                    "commentCount" to 0L,
                    "shareCount" to 0L,
                    "viewCount" to 0L,
                    "sharedFromPostId" to originalPost.id,
                    "sharedFromAuthorId" to originalPost.authorId,
                    "sharedFromAuthorName" to originalPost.authorName.take(40),
                    "sharedFromAuthorHandle" to originalPost.authorHandle.take(30),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                origRef,
                mapOf(
                    "shareCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            runCatching {
                val dirRef = db.collection("userDirectory").document(uid)
                if (dirRef.get().await().exists()) {
                    dirRef.update(
                        mapOf(
                            "postCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordExternalPostShare(post: ProfilePost): Result<Unit> {
        val path = "profilePosts/${post.id}"
        return try {
            require(!post.locked) { "Locked pictures cannot be shared." }
            db.collection("profilePosts").document(post.id).update(
                mapOf(
                    "shareCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLikeProfilePost(post: ProfilePost): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "profilePosts/${post.id}"
        return try {
            val currentlyLiked = post.likedByUserIds.contains(uid)
            val updatedLikes = if (currentlyLiked) {
                post.likedByUserIds.filter { it != uid }
            } else {
                (post.likedByUserIds + uid).distinct().take(500)
            }
            db.collection("profilePosts").document(post.id).update(
                mapOf(
                    "likedByUserIds" to updatedLikes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleProfilePostReaction(post: ProfilePost, emoji: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (emoji !in ProfilePost.ALLOWED_REACTIONS) {
            return Result.failure(IllegalArgumentException("Unsupported reaction emoji"))
        }
        val postRef = db.collection("profilePosts").document(post.id)
        val path = postRef.path
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(postRef)
                if (!snap.exists()) throw IllegalStateException("Post not found")
                val rawMap = snap.get("reactionsByEmoji") as? Map<*, *>
                val nextMap = mutableMapOf<String, List<String>>()
                rawMap?.forEach { (k, v) ->
                    val keyStr = k as? String ?: return@forEach
                    if (keyStr !in ProfilePost.ALLOWED_REACTIONS) return@forEach
                    val list = (v as? List<*>)?.filterIsInstance<String>()?.distinct() ?: emptyList()
                    if (list.isNotEmpty()) {
                        nextMap[keyStr] = list
                    }
                }
                val current = nextMap[emoji]?.toMutableList() ?: mutableListOf()
                if (current.contains(uid)) {
                    current.remove(uid)
                } else {
                    if (!nextMap.containsKey(emoji) && nextMap.size >= 8) {
                        throw IllegalStateException("This post already has 8 different reaction emojis. Tap an existing reaction instead.")
                    }
                    if (current.size < 500) current.add(uid)
                }
                if (current.isEmpty()) {
                    nextMap.remove(emoji)
                } else {
                    nextMap[emoji] = current.distinct()
                }
                tx.update(
                    postRef,
                    mapOf(
                        "reactionsByEmoji" to nextMap,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProfilePost(post: ProfilePost): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "profilePosts/${post.id}"
        return try {
            db.collection("profilePosts").document(post.id).delete().await()
            if (post.authorId == uid) {
                runCatching {
                    val dirRef = db.collection("userDirectory").document(uid)
                    val snap = dirRef.get().await()
                    val currentCount = (snap.get("postCount") as? Number)?.toLong() ?: 0L
                    if (snap.exists() && currentCount > 0L) {
                        dirRef.update(
                            mapOf(
                                "postCount" to (currentCount - 1L).coerceAtLeast(0L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePost(
        post: ProfilePost,
        newText: String,
        newImageBase64: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (post.authorId != uid) {
            return Result.failure(IllegalAccessException("Only the author can edit this post."))
        }
        val trimmedText = newText.trim().take(1000)
        val effectiveImage = newImageBase64 ?: post.imageBase64
        if (!post.isStory() && trimmedText.isBlank() && effectiveImage.isBlank()) {
            return Result.failure(IllegalArgumentException("Post must have text or a photo."))
        }
        val path = "profilePosts/${post.id}"
        return try {
            val updates = mutableMapOf<String, Any>(
                "text" to trimmedText,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (newImageBase64 != null) {
                updates["imageBase64"] = newImageBase64
            }
            db.collection("profilePosts").document(post.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- POINTS WALLET, LOCKED PHOTO UNLOCKS ($1 CREATOR / $1 APP OWNER) & $15/MO SUBSCRIPTIONS ---

    fun observeMySubscriptions(userId: String): Flow<List<CreatorSubscription>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Cross-user subscription observation denied." }
        val path = "creatorSubscriptions"
        emitAll(
            db.collection("creatorSubscriptions")
                .whereEqualTo("subscriberId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CreatorSubscription::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.expiresAtMillis }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyTransactions(userId: String): Flow<List<PointTransaction>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Cross-user transaction observation denied." }
        val buyerFlow = db.collection("pointTransactions")
            .whereEqualTo("buyerId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    PointTransaction::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreError(error)
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(unwrapped, OperationType.LIST, "pointTransactions(buyer)")
                }
                throw error
            }
        val creatorFlow = db.collection("pointTransactions")
            .whereEqualTo("creatorId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    PointTransaction::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreError(error)
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(unwrapped, OperationType.LIST, "pointTransactions(creator)")
                }
                throw error
            }
        emitAll(
            combine(buyerFlow, creatorFlow) { bought, earned ->
                (bought + earned)
                    .distinctBy { it.id }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                    .take(60)
            }
        )
    }

    fun observeAllTransactionsForAdmin(): Flow<List<PointTransaction>> = flow {
        val uid = requireUserId()
        val path = "pointTransactions"
        emitAll(
            db.collection("pointTransactions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        PointTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                        .take(150)
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Buys points at $1 per point (2 points = $2). Atomically increments user's pointsBalance
     * and totalSpentCents, and logs an immutable BUY_POINTS ledger entry.
     */
    suspend fun buyPoints(
        pointsToBuy: Long,
        buyerName: String,
        playOrderId: String = "",
        playProductId: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            require(pointsToBuy in 2L..500L) { "Select between 2 and 500 points." }
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val profile = userSnap.toObject(UserProfile::class.java)
            if (profile != null && !profile.isAge13Plus()) {
                return Result.failure(
                    IllegalStateException("You must be 13 or older to buy points or VOX Pro membership.")
                )
            }
            val costCents = pointsToBuy * 100L
            val txRef = db.collection("pointTransactions").document()
            val safeName = buyerName.trim().ifBlank { "Member" }.take(40)

            val txPayload = mutableMapOf<String, Any>(
                "type" to PointTransactionType.BUY_POINTS.name,
                "buyerId" to uid,
                "buyerName" to safeName,
                "creatorId" to "",
                "creatorName" to "",
                "postId" to "",
                "pointsDelta" to pointsToBuy,
                "grossCents" to costCents,
                "creatorShareCents" to 0L,
                "platformShareCents" to 0L,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (playOrderId.isNotBlank()) {
                txPayload["playOrderId"] = playOrderId.trim().take(128)
            }
            if (playProductId.isNotBlank()) {
                txPayload["playProductId"] = playProductId.trim().take(64)
            }

            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "pointsBalance" to FieldValue.increment(pointsToBuy),
                    "totalSpentCents" to FieldValue.increment(costCents),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(txRef, txPayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Unlocks a locked profile photo for 2 points ($2):
     * - Deducts 2 points from buyer
     * - Adds buyer to post's unlockedByUserIds
     * - Credits $1.00 (100c) to the photo owner (creator)
     * - Logs $1.00 (100c) platform share to app owner in pointTransactions
     */
    suspend fun unlockProfilePost(
        post: ProfilePost,
        buyerName: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "profilePosts/${post.id}"
        return try {
            require(post.locked) { "This photo is already public." }
            require(post.authorId != uid) { "You own this photo." }
            if (post.unlockedByUserIds.contains(uid)) return Result.success(Unit)

            val buyerRef = db.collection("users").document(uid)
            val buyerSnap = buyerRef.get().await()
            val isAdult = buyerSnap.getBoolean("adultVerified") == true
            require(isAdult) {
                "You must verify you are 18+ to unlock or view locked photos."
            }
            val currentPoints = (buyerSnap.get("pointsBalance") as? Number)?.toLong() ?: 0L
            require(currentPoints >= 2L) {
                "Not enough points. You need 2 points ($2) to unlock this photo — buy points in Profile Settings."
            }

            val postRef = db.collection("profilePosts").document(post.id)
            val creatorRef = db.collection("users").document(post.authorId)
            val txRef = db.collection("pointTransactions").document()
            val safeBuyerName = buyerName.trim().ifBlank { "Member" }.take(40)
            val safeCreatorName = post.authorName.trim().ifBlank { "Creator" }.take(40)
            val updatedUnlocked = (post.unlockedByUserIds + uid).distinct().take(500)

            val batch = db.batch()
            batch.update(
                buyerRef,
                mapOf(
                    "pointsBalance" to FieldValue.increment(-2L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                postRef,
                mapOf(
                    "unlockedByUserIds" to updatedUnlocked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                creatorRef,
                mapOf(
                    "pointsBalance" to FieldValue.increment(1L),
                    "creatorEarnedPoints" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                txRef,
                mapOf(
                    "type" to PointTransactionType.UNLOCK_PHOTO.name,
                    "buyerId" to uid,
                    "buyerName" to safeBuyerName,
                    "creatorId" to post.authorId,
                    "creatorName" to safeCreatorName,
                    "postId" to post.id,
                    "pointsDelta" to -2L,
                    "grossCents" to 200L,
                    "creatorShareCents" to 0L,
                    "platformShareCents" to 200L,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Subscribes the signed-in user to a creator for $15/month (30 days),
     * unlocking ALL of that creator's locked photos. Credits $7.50 to creator and logs $7.50 to app owner.
     */
    suspend fun subscribeToCreator(
        creatorId: String,
        creatorName: String,
        buyerName: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val subId = "${uid}_$creatorId"
        val path = "creatorSubscriptions/$subId"
        return try {
            require(creatorId.isNotBlank() && creatorId != uid) { "Cannot subscribe to yourself." }
            val safeBuyerName = buyerName.trim().ifBlank { "Member" }.take(40)
            val safeCreatorName = creatorName.trim().ifBlank { "Creator" }.take(40)
            val subRef = db.collection("creatorSubscriptions").document(subId)
            val existingSub = subRef.get().await()
            val nowMs = System.currentTimeMillis()
            val baseExpiry = if (existingSub.exists()) {
                val prev = (existingSub.get("expiresAtMillis") as? Number)?.toLong() ?: 0L
                maxOf(prev, nowMs)
            } else {
                nowMs
            }
            val newExpiryMs = baseExpiry + 30L * 24L * 60L * 60L * 1000L

            val buyerRef = db.collection("users").document(uid)
            val buyerSnap = buyerRef.get().await()
            require(buyerSnap.getBoolean("adultVerified") == true) {
                "You must verify you are 18+ to subscribe and view locked photos."
            }
            val creatorRef = db.collection("users").document(creatorId)
            val txRef = db.collection("pointTransactions").document()

            val batch = db.batch()
            if (existingSub.exists()) {
                batch.update(
                    subRef,
                    mapOf(
                        "creatorName" to safeCreatorName,
                        "active" to true,
                        "expiresAtMillis" to newExpiryMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    subRef,
                    mapOf(
                        "subscriberId" to uid,
                        "creatorId" to creatorId,
                        "creatorName" to safeCreatorName,
                        "priceCents" to 1500L,
                        "creatorShareCents" to 0L,
                        "platformShareCents" to 1500L,
                        "active" to true,
                        "expiresAtMillis" to newExpiryMs,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(
                buyerRef,
                mapOf(
                    "totalSpentCents" to FieldValue.increment(1500L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                creatorRef,
                mapOf(
                    "pointsBalance" to FieldValue.increment(8L),
                    "creatorEarnedPoints" to FieldValue.increment(8L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                txRef,
                mapOf(
                    "type" to PointTransactionType.SUBSCRIBE_CREATOR.name,
                    "buyerId" to uid,
                    "buyerName" to safeBuyerName,
                    "creatorId" to creatorId,
                    "creatorName" to safeCreatorName,
                    "postId" to "",
                    "pointsDelta" to 0L,
                    "grossCents" to 1500L,
                    "creatorShareCents" to 0L,
                    "platformShareCents" to 1500L,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- GLOBAL APP CONFIG (LOGIN NEWS/UPDATES BANNER & TRIAL LOGIN TOGGLE) ---

    fun observeAppConfig(): Flow<AppConfig> = flow {
        emitAll(
            db.collection("appConfig").document("global")
                .snapshots()
                .map { snap ->
                    val cfg = runCatching {
                        if (snap.exists()) {
                            snap.safeToObject(
                                AppConfig::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            ) ?: AppConfig()
                        } else {
                            AppConfig()
                        }
                    }.getOrDefault(AppConfig())
                    runCatching { GlobalVipProEventState.updateFromConfig(cfg) }
                    cfg
                }
                .catch { emit(AppConfig()) }
        )
    }

    suspend fun updateAppConfig(
        bannerTitle: String,
        bannerMessage: String,
        bannerEnabled: Boolean,
        trialLoginsEnabled: Boolean,
        hiddenTabs: List<String> = listOf(AppConfig.TAB_ROOMS),
        adminName: String,
        globalVipProUntilMillis: Long = 0L,
        globalVipProGrantedHours: Long = 0L,
        globalVipProGrantedByName: String = "",
        globalVipProNote: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "appConfig/global"
        return try {
            val validTabs = hiddenTabs
                .map { it.trim().lowercase() }
                .filter { it in AppConfig.ALL_CONFIGURABLE_TABS }
                .distinct()
            // Safeguard: never hide every single tab at once
            val safeHiddenTabs = if (validTabs.size >= AppConfig.ALL_CONFIGURABLE_TABS.size) {
                validTabs.filterNot { it == AppConfig.TAB_CHATS }
            } else {
                validTabs
            }
            val payload = mapOf(
                "bannerTitle" to bannerTitle.trim().take(80),
                "bannerMessage" to bannerMessage.trim().take(400),
                "bannerEnabled" to bannerEnabled,
                "trialLoginsEnabled" to trialLoginsEnabled,
                "hiddenTabs" to safeHiddenTabs,
                "globalVipProUntilMillis" to globalVipProUntilMillis.coerceAtLeast(0L),
                "globalVipProGrantedHours" to globalVipProGrantedHours.coerceIn(0L, 8760L),
                "globalVipProGrantedByName" to globalVipProGrantedByName.trim().take(40),
                "globalVipProNote" to globalVipProNote.trim().take(160),
                "updatedByName" to adminName.trim().ifBlank { "Administrator" }.take(40),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("appConfig").document("global").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun grantGlobalVipProEvent(
        currentConfig: AppConfig,
        hours: Int,
        note: String,
        adminName: String
    ): Result<Long> {
        val safeHours = hours.coerceIn(1, 8760)
        val expiresAtMillis = System.currentTimeMillis() + safeHours.toLong() * 3_600_000L
        val cleanAdmin = adminName.trim().ifBlank { "Administrator" }.take(40)
        val res = updateAppConfig(
            bannerTitle = currentConfig.bannerTitle,
            bannerMessage = currentConfig.bannerMessage,
            bannerEnabled = currentConfig.bannerEnabled,
            trialLoginsEnabled = currentConfig.trialLoginsEnabled,
            hiddenTabs = currentConfig.hiddenTabs,
            adminName = cleanAdmin,
            globalVipProUntilMillis = expiresAtMillis,
            globalVipProGrantedHours = safeHours.toLong(),
            globalVipProGrantedByName = cleanAdmin,
            globalVipProNote = note.trim().take(160)
        )
        return res.map { expiresAtMillis }
    }

    suspend fun endGlobalVipProEvent(
        currentConfig: AppConfig,
        adminName: String
    ): Result<Unit> {
        val cleanAdmin = adminName.trim().ifBlank { "Administrator" }.take(40)
        return updateAppConfig(
            bannerTitle = currentConfig.bannerTitle,
            bannerMessage = currentConfig.bannerMessage,
            bannerEnabled = currentConfig.bannerEnabled,
            trialLoginsEnabled = currentConfig.trialLoginsEnabled,
            hiddenTabs = currentConfig.hiddenTabs,
            adminName = cleanAdmin,
            globalVipProUntilMillis = 0L,
            globalVipProGrantedHours = 0L,
            globalVipProGrantedByName = "",
            globalVipProNote = ""
        )
    }

    // --- ADMIN ROOM TRANSFERS (SEND USER TO A DIFFERENT ROOM) ---

    fun observePendingRoomTransfer(userId: String): Flow<RoomTransfer?> = flow {
        val uid = requireUserId()
        val path = "roomTransfers/$userId"
        emitAll(
            db.collection("roomTransfers").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        val transfer = snap.safeToObject(
                            RoomTransfer::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                        if (transfer != null && !transfer.consumed && transfer.targetRoomId.isNotBlank()) {
                            transfer
                        } else null
                    } else null
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.GET, path)
                    }
                    emit(null)
                }
        )
    }

    suspend fun sendUserToRoom(
        targetUserId: String,
        targetRoomId: String,
        targetRoomTitle: String,
        fromRoomId: String,
        adminName: String,
        reason: String
    ): Result<Unit> {
        val adminUid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "roomTransfers/$targetUserId"
        return try {
            require(targetUserId.isNotBlank() && targetRoomId.isNotBlank()) {
                "Select a valid user and destination room."
            }
            val payload = mapOf(
                "userId" to targetUserId,
                "targetRoomId" to targetRoomId.trim().take(260),
                "targetRoomTitle" to targetRoomTitle.trim().ifBlank { "Live Room" }.take(60),
                "fromRoomId" to fromRoomId.trim().take(128),
                "movedByAdminId" to adminUid,
                "movedByAdminName" to adminName.trim().ifBlank { "Administrator" }.take(40),
                "reason" to reason.trim().take(200),
                "transferType" to RoomTransfer.TYPE_ROOM,
                "targetThreadId" to "",
                "targetSupportUserId" to "",
                "targetSupportName" to "",
                "consumed" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("roomTransfers").document(targetUserId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun sendUserToSupportPrivateChat(
        targetUser: DirectoryEntry,
        supportMember: DirectoryEntry,
        adminName: String,
        reason: String
    ): Result<String> {
        val adminUid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (targetUser.userId.isBlank() || supportMember.userId.isBlank()) {
            return Result.failure(IllegalArgumentException("Select a valid user and support member."))
        }
        if (targetUser.userId == supportMember.userId) {
            return Result.failure(IllegalArgumentException("Choose a different support member for this user."))
        }
        val threadId = canonicalPairId(targetUser.userId, supportMember.userId)
        val threadRef = db.collection("directThreads").document(threadId)
        val path = threadRef.path
        return try {
            val (first, second) = if (targetUser.userId <= supportMember.userId) {
                targetUser to supportMember
            } else {
                supportMember to targetUser
            }
            val safeAdminName = adminName.trim().ifBlank { "Administrator" }.take(40)
            val safeReason = reason.trim().take(200)
            val supportLabel = supportMember.displayName.trim().ifBlank { "Support" }.take(40)
            val userLabel = targetUser.displayName.trim().ifBlank { "Member" }.take(40)
            val handoffText = buildString {
                append("Admin $safeAdminName connected $userLabel with Support ($supportLabel).")
                if (safeReason.isNotEmpty()) {
                    append(" Topic: $safeReason")
                }
            }.take(500)
            val participants = listOf(first.userId, second.userId)
            val unreadBoth = listOf(targetUser.userId, supportMember.userId)

            val existingThread = threadRef.get().await()
            if (!existingThread.exists()) {
                val threadPayload = mapOf(
                    "participantIds" to participants,
                    "userAId" to first.userId,
                    "userAName" to first.displayName.trim().ifBlank { "Member" }.take(40),
                    "userAColorHex" to (first.avatarColorHex.takeIf { Regex("^#[0-9A-Fa-f]{6}$").matches(it) } ?: "#0088FF"),
                    "userATier" to first.tierEnum().name,
                    "userBId" to second.userId,
                    "userBName" to second.displayName.trim().ifBlank { "Support" }.take(40),
                    "userBColorHex" to (second.avatarColorHex.takeIf { Regex("^#[0-9A-Fa-f]{6}$").matches(it) } ?: "#1565C0"),
                    "userBTier" to second.tierEnum().name,
                    "lastMessageText" to handoffText.take(300),
                    "lastMessageSenderId" to adminUid,
                    "unreadByUserIds" to unreadBoth,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                threadRef.set(threadPayload).await()
            } else {
                threadRef.update(
                    mapOf(
                        "lastMessageText" to handoffText.take(300),
                        "lastMessageSenderId" to adminUid,
                        "unreadByUserIds" to unreadBoth,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Write SUPPORT_HANDOFF system intro message into the private thread
            val msgRef = threadRef.collection("messages").document()
            msgRef.set(
                mapOf(
                    "threadId" to threadId,
                    "participantIds" to participants,
                    "senderId" to adminUid,
                    "senderName" to safeAdminName,
                    "senderTier" to StaffTier.ADMIN.name,
                    "text" to handoffText,
                    "messageType" to DirectMessage.TYPE_SUPPORT_HANDOFF,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Send live SUPPORT_DM transfer directive so target user opens the support private chat automatically
            val transferPayload = mapOf(
                "userId" to targetUser.userId,
                "targetRoomId" to threadId.take(260),
                "targetRoomTitle" to "Support: $supportLabel".take(60),
                "fromRoomId" to "",
                "movedByAdminId" to adminUid,
                "movedByAdminName" to safeAdminName,
                "reason" to safeReason,
                "transferType" to RoomTransfer.TYPE_SUPPORT_DM,
                "targetThreadId" to threadId.take(260),
                "targetSupportUserId" to supportMember.userId.take(128),
                "targetSupportName" to supportLabel,
                "consumed" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("roomTransfers").document(targetUser.userId).set(transferPayload).await()
            Result.success(threadId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun consumeRoomTransfer(userId: String): Result<Unit> {
        val path = "roomTransfers/$userId"
        return try {
            db.collection("roomTransfers").document(userId)
                .update("consumed", true)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- READ-ONLY PUBLIC PREVIEW OBSERVERS FOR 1-DAY TRIAL MODE ---

    fun observePublicRoomsForTrial(): Flow<List<ChatRoom>> = flow {
        emitAll(
            db.collection("rooms")
                .whereEqualTo("visibility", RoomVisibility.PUBLIC.name)
                .snapshots()
                .map { snap ->
                    val nowMs = System.currentTimeMillis()
                    snap.toObjects(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { isRoomAliveForLobby(it, nowMs) && !it.hiddenFromLobby }
                        .sortedWith(
                            compareByDescending<ChatRoom> { it.isOfficialVoxChatRoom() }
                                .thenByDescending { it.participantCount }
                        )
                }
                .catch { emit(emptyList()) }
        )
    }

    fun observeUnlockedPostsForTrial(): Flow<List<ProfilePost>> = flow {
        emitAll(
            db.collection("profilePosts")
                .whereEqualTo("locked", false)
                .snapshots()
                .map { snap ->
                    val nowMs = System.currentTimeMillis()
                    snap.toObjects(ProfilePost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { !it.locked }
                        .sortedWith(
                            compareByDescending<ProfilePost> { it.isCurrentlyBoosted(nowMs) }
                                .thenByDescending { if (it.isCurrentlyBoosted(nowMs)) it.boostedAtMillis else 0L }
                                .thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
                        )
                        .take(60)
                }
                .catch { emit(emptyList()) }
        )
    }

    fun observeUserDirectoryForTrial(): Flow<List<DirectoryEntry>> = flow {
        emitAll(
            db.collection("userDirectory")
                .snapshots()
                .map { snap ->
                    snap.toObjects(DirectoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { entry ->
                            val resolvedUid = entry.userId.ifBlank { entry.id }
                            val resolvedId = entry.id.ifBlank { resolvedUid }
                            if (resolvedUid != entry.userId || resolvedId != entry.id) {
                                entry.copy(id = resolvedId, userId = resolvedUid)
                            } else {
                                entry
                            }
                        }
                        .filter { it.userId.isNotBlank() }
                        .distinctBy { it.userId }
                        .sortedBy { it.displayName.lowercase() }
                }
                .catch { emit(emptyList()) }
        )
    }

    /**
     * Sends a ring + vibrate Attention Alert to an accepted friend in a 1-on-1 private chat.
     * Strictly enforces accepted friendship and max 1 alert every 5 minutes.
     */
    suspend fun sendFriendAttentionAlert(
        thread: DirectThread,
        senderName: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/${thread.id}"
        return try {
            require(!thread.isGroup) { "Attention alerts can only be sent in 1-on-1 friend chats." }
            require(!thread.hasAnyBlock()) { "You cannot alert a blocked contact." }
            require(!thread.isUserKicked(uid)) { "You can no longer message or alert this user." }

            val friendSnap = db.collection("friendships").document(thread.id).get().await()
            val status = friendSnap.getString("status").orEmpty()
            require(friendSnap.exists() && status == FriendshipStatus.ACCEPTED.name) {
                "You can only send attention alerts to users on your friends list."
            }

            val nowMs = System.currentTimeMillis()
            val fiveMinutesMs = 5 * 60 * 1000L
            if (thread.lastAlertSenderId == uid && thread.lastAlertAtMillis > 0L) {
                val elapsed = nowMs - thread.lastAlertAtMillis
                if (elapsed < fiveMinutesMs) {
                    val remainSec = ((fiveMinutesMs - elapsed + 999L) / 1000L).coerceAtLeast(1L)
                    val mins = remainSec / 60L
                    val secs = remainSec % 60L
                    val waitLabel = if (mins > 0L) "${mins}m ${secs}s" else "${secs}s"
                    return Result.failure(
                        IllegalStateException("You can only send 1 alert every 5 minutes. Try again in $waitLabel.")
                    )
                }
            }

            db.collection("directThreads").document(thread.id).update(
                mapOf(
                    "lastAlertSenderId" to uid,
                    "lastAlertSenderName" to senderName.trim().ifBlank { "Friend" }.take(40),
                    "lastAlertAtMillis" to nowMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Toggles Push-to-Talk in `directThreads/{threadId}.pttEnabledUserIds`.
     * Every user (including admins) only toggles their own UID so other participants
     * always control whether their own PTT is enabled.
     */
    suspend fun setDirectThreadPttEnabled(
        thread: DirectThread,
        enabled: Boolean,
        isAppAdmin: Boolean = false,
        isStaffOrAdmin: Boolean = isAppAdmin
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/${thread.id}"
        return try {
            require(!thread.hasAnyBlock()) { "Push-to-Talk is unavailable in a blocked chat." }
            require(!thread.isUserKicked(uid)) { "You can no longer use Push-to-Talk in this chat." }
            if (enabled && !isAppAdmin && thread.requiresAdminPttSelection()) {
                require(thread.isPttAllowedInGroup(uid, isAppAdmin = false)) {
                    "Only members selected by the Group DM Administrator can enable Push-to-Talk when a group has more than 15 users."
                }
            }
            if (enabled && !isStaffOrAdmin) {
                val myThreads = db.collection("directThreads")
                    .whereArrayContains("participantIds", uid)
                    .get()
                    .await()
                    .toObjects(DirectThread::class.java)
                val otherActive = myThreads.firstOrNull { other ->
                    other.id != thread.id &&
                        !other.hasAnyBlock() &&
                        !other.isUserKicked(uid) &&
                        !other.groupDisabled &&
                        (other.pttEnabledUserIds.contains(uid) || other.pttListenOnlyUserIds.contains(uid))
                }
                if (otherActive != null) {
                    val otherTitle = otherActive.displayTitle(uid).ifBlank { "another chat" }
                    return Result.failure(
                        IllegalStateException(
                            "You are already in a PTT session ($otherTitle). Disconnect it first — regular users can only be in 1 PTT session at a time."
                        )
                    )
                }
            }
            val currentList = thread.pttEnabledUserIds
            val needsPttUpdate = when {
                enabled -> !currentList.contains(uid)
                else -> currentList.contains(uid)
            }
            if (needsPttUpdate) {
                val updatedList = if (enabled) {
                    currentList + uid
                } else {
                    currentList.filter { it != uid }
                }
                val shouldAdminClearSoloRemaining = !enabled && isAppAdmin && updatedList.size <= 1
                val preferredList = if (shouldAdminClearSoloRemaining) emptyList() else updatedList
                val primaryResult = runCatching {
                    db.collection("directThreads").document(thread.id).update(
                        mapOf(
                            "pttEnabledUserIds" to preferredList,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                if (primaryResult.isFailure && shouldAdminClearSoloRemaining && updatedList.isNotEmpty()) {
                    db.collection("directThreads").document(thread.id).update(
                        mapOf(
                            "pttEnabledUserIds" to updatedList,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else if (primaryResult.isFailure) {
                    throw primaryResult.exceptionOrNull()!!
                }
            }
            // When connecting PTT Live, also uncheck PTT Voice-to-Text, Listen-Only, and Do Not Disturb
            // for this user on this DM (separate updates to satisfy Firestore's strict per-field rules).
            if (enabled && thread.pttVoiceToTextUserIds.contains(uid)) {
                val updatedVtt = thread.pttVoiceToTextUserIds.filter { it != uid }
                runCatching {
                    db.collection("directThreads").document(thread.id).update(
                        mapOf(
                            "pttVoiceToTextUserIds" to updatedVtt,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            if (enabled && thread.pttListenOnlyUserIds.contains(uid)) {
                val updatedListenOnly = thread.pttListenOnlyUserIds.filter { it != uid }
                runCatching {
                    db.collection("directThreads").document(thread.id).update(
                        mapOf(
                            "pttListenOnlyUserIds" to updatedListenOnly,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            if (enabled &&
                thread.pttDndUserIds.contains(uid) &&
                !com.example.media.LivePttSessionManager.isIncomingPttMutedToVtt.value
            ) {
                val updatedDnd = thread.pttDndUserIds.filter { it != uid }
                runCatching {
                    db.collection("directThreads").document(thread.id).update(
                        mapOf(
                            "pttDndUserIds" to updatedDnd
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Toggles PTT Voice-to-Text for the current user in `directThreads/{threadId}.pttVoiceToTextUserIds`.
     * When enabled by any member, PTT transmissions in this DM also send a voice-to-text message
     * so nobody misses important Push-to-Talk audios.
     */
    suspend fun setDirectThreadPttVoiceToText(
        thread: DirectThread,
        enabled: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/${thread.id}"
        return try {
            require(!thread.hasAnyBlock()) { "Unavailable in a blocked chat." }
            require(!thread.isUserKicked(uid)) { "You can no longer change settings in this chat." }
            val currentList = thread.pttVoiceToTextUserIds
            val updatedList = if (enabled) {
                if (currentList.contains(uid)) return Result.success(Unit)
                currentList + uid
            } else {
                if (!currentList.contains(uid)) return Result.success(Unit)
                currentList.filter { it != uid }
            }
            db.collection("directThreads").document(thread.id).update(
                mapOf(
                    "pttVoiceToTextUserIds" to updatedList,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Toggles Listen-Only Live Audio for the current user in `directThreads/{threadId}.pttListenOnlyUserIds`.
     * Allows users (including sub-accounts or users whose PTT broadcast is restricted by an admin)
     * to opt in to hearing live Push-to-Talk audio even if they cannot broadcast back.
     */
    suspend fun setDirectThreadPttListenOnly(
        thread: DirectThread,
        enabled: Boolean,
        isStaffOrAdmin: Boolean = false
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/${thread.id}"
        return try {
            require(!thread.hasAnyBlock()) { "Unavailable in a blocked chat." }
            require(!thread.isUserKicked(uid)) { "You can no longer change settings in this chat." }
            if (enabled && !isStaffOrAdmin) {
                val myThreads = db.collection("directThreads")
                    .whereArrayContains("participantIds", uid)
                    .get()
                    .await()
                    .toObjects(DirectThread::class.java)
                val otherActive = myThreads.firstOrNull { other ->
                    other.id != thread.id &&
                        !other.hasAnyBlock() &&
                        !other.isUserKicked(uid) &&
                        !other.groupDisabled &&
                        (other.pttEnabledUserIds.contains(uid) || other.pttListenOnlyUserIds.contains(uid))
                }
                if (otherActive != null) {
                    val otherTitle = otherActive.displayTitle(uid).ifBlank { "another chat" }
                    return Result.failure(
                        IllegalStateException(
                            "You are already in a PTT session ($otherTitle). Disconnect it first — regular users can only be in 1 PTT session at a time."
                        )
                    )
                }
            }
            val currentList = thread.pttListenOnlyUserIds
            val updatedList = if (enabled) {
                if (currentList.contains(uid)) return Result.success(Unit)
                currentList + uid
            } else {
                if (!currentList.contains(uid)) return Result.success(Unit)
                currentList.filter { it != uid }
            }
            db.collection("directThreads").document(thread.id).update(
                mapOf(
                    "pttListenOnlyUserIds" to updatedList,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Toggles the current user's live video broadcasting presence in
     * `directThreads/{threadId}.videoBroadcasterIds` so peers immediately see the
     * Live Stage indicator and User List camera badge before opening the stream.
     */
    suspend fun setDirectThreadVideoBroadcasting(
        threadId: String,
        broadcasting: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (threadId.isBlank()) return Result.success(Unit)
        val path = "directThreads/$threadId"
        return try {
            val fieldUpdate = if (broadcasting) {
                FieldValue.arrayUnion(uid)
            } else {
                FieldValue.arrayRemove(uid)
            }
            db.collection("directThreads").document(threadId).update(
                mapOf(
                    "videoBroadcasterIds" to fieldUpdate,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchDirectThreadOnce(threadId: String): DirectThread? {
        if (threadId.isBlank()) return null
        return runCatching {
            db.collection("directThreads").document(threadId).get().await()
                .toObject(DirectThread::class.java)
        }.getOrNull()
    }

    /**
     * Initiates a ringing voice call on `directThreads/{threadId}` so the other participant(s)
     * receive a live ring and can accept or reject before audio connects.
     */
    suspend fun startDirectThreadVoiceCallRing(
        thread: DirectThread,
        callerName: String
    ): Result<String> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/${thread.id}"
        return try {
            require(!thread.voxOfficial) { "Voice calls are unavailable in official VOX threads." }
            require(!thread.hasAnyBlock()) { "Voice calls are unavailable in a blocked chat." }
            require(!thread.isUserKicked(uid)) { "You can no longer call this chat." }
            val nowMs = System.currentTimeMillis()
            val callId = "${uid}_${nowMs}".take(80)
            val safeCallerName = callerName.trim().ifBlank { "Member" }.take(40)
            db.collection("directThreads").document(thread.id).update(
                mapOf(
                    "voiceCallState" to DirectThread.VOICE_CALL_RINGING,
                    "voiceCallId" to callId,
                    "voiceCallCallerId" to uid,
                    "voiceCallCallerName" to safeCallerName,
                    "voiceCallStartedAtMillis" to nowMs,
                    "voiceCallAcceptedByIds" to listOf(uid),
                    "voiceCallDeclinedByIds" to emptyList<String>(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(callId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Accepts a ringing or active DM voice call on `directThreads/{threadId}`.
     */
    suspend fun acceptDirectThreadVoiceCall(thread: DirectThread): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/${thread.id}"
        return try {
            val accepted = (thread.voiceCallAcceptedByIds + thread.voiceCallCallerId + uid)
                .filter { it.isNotBlank() }
                .distinct()
                .take(51)
            val declined = thread.voiceCallDeclinedByIds.filter { it != uid }
            db.collection("directThreads").document(thread.id).update(
                mapOf(
                    "voiceCallState" to DirectThread.VOICE_CALL_ACTIVE,
                    "voiceCallAcceptedByIds" to accepted,
                    "voiceCallDeclinedByIds" to declined,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Rejects/declines a ringing DM voice call on `directThreads/{threadId}`.
     * In a 1-on-1 DM (or when all callees in a group have declined), transitions state to REJECTED.
     */
    suspend fun rejectDirectThreadVoiceCall(thread: DirectThread): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/${thread.id}"
        return try {
            val updatedDeclined = (thread.voiceCallDeclinedByIds + uid).distinct().take(51)
            val otherCallees = thread.participantIds.filter {
                it.isNotBlank() && it != thread.voiceCallCallerId && !thread.isUserKicked(it)
            }
            val everyoneDeclined = !thread.isGroup || otherCallees.all { it in updatedDeclined }
            val updates = mutableMapOf<String, Any>(
                "voiceCallDeclinedByIds" to updatedDeclined,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (everyoneDeclined && thread.voiceCallState == DirectThread.VOICE_CALL_RINGING) {
                updates["voiceCallState"] = DirectThread.VOICE_CALL_REJECTED
            }
            db.collection("directThreads").document(thread.id).update(updates).await()

            // Post a Missed voice call system notice in 1-on-1 DMs so both users see 1-tap Call Back / Voice-to-Text pills
            if (!thread.isGroup &&
                !thread.voxOfficial &&
                thread.voiceCallState == DirectThread.VOICE_CALL_RINGING &&
                !thread.hasAnyBlock() &&
                !thread.isUserKicked(uid)
            ) {
                runCatching {
                    val callToken = thread.voiceCallId
                        .ifBlank { "${uid}_${System.currentTimeMillis()}" }
                        .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                        .take(90)
                    val msgId = "call_missed_$callToken".take(120)
                    val safeSenderName = when (uid) {
                        thread.userAId -> thread.userAName
                        thread.userBId -> thread.userBName
                        else -> thread.participantNamesById[uid].orEmpty()
                    }.ifBlank { "Member" }.take(40)
                    val missedText = "📵 Missed voice call"
                    val msgPayload = mutableMapOf<String, Any>(
                        "threadId" to thread.id,
                        "participantIds" to thread.participantIds,
                        "senderId" to uid,
                        "senderName" to safeSenderName,
                        "senderTier" to StaffTier.USER.name,
                        "text" to missedText,
                        "messageType" to DirectMessage.TYPE_SUPPORT_HANDOFF,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    if (thread.companyOwnerId.isNotBlank()) {
                        msgPayload["companyOwnerId"] = thread.companyOwnerId
                    }
                    val unreadRecipients = thread.participantIds.filter { it != uid }
                    val msgRef = db.collection("directThreads").document(thread.id)
                        .collection("messages").document(msgId)
                    val batch = db.batch()
                    batch.set(msgRef, msgPayload)
                    batch.update(
                        db.collection("directThreads").document(thread.id),
                        mapOf(
                            "lastMessageText" to missedText,
                            "lastMessageSenderId" to uid,
                            "unreadByUserIds" to unreadRecipients,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Ends or cancels a ringing/active DM voice call on `directThreads/{threadId}`.
     * In a 1-on-1 DM (or when the caller cancels a ring, or fewer than 2 group call members remain),
     * sets voiceCallState = ENDED so peers automatically hang up and restore their PTT connections.
     */
    suspend fun endDirectThreadVoiceCall(
        thread: DirectThread,
        expectedCallId: String? = null,
        endedByName: String = "",
        forceEndSession: Boolean = false,
        wasMissed: Boolean = false
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (thread.id.isBlank()) return Result.success(Unit)
        if (!forceEndSession &&
            !expectedCallId.isNullOrBlank() &&
            thread.voiceCallId.isNotBlank() &&
            thread.voiceCallId != expectedCallId
        ) {
            return Result.success(Unit)
        }
        val path = "directThreads/${thread.id}"
        return try {
            val nowMs = System.currentTimeMillis()
            val wasActiveOneOnOne = !thread.isGroup &&
                !thread.voxOfficial &&
                thread.voiceCallState == DirectThread.VOICE_CALL_ACTIVE
            val wasMissedOneOnOne = !thread.isGroup &&
                !thread.voxOfficial &&
                !wasActiveOneOnOne &&
                (wasMissed || thread.voiceCallState == DirectThread.VOICE_CALL_RINGING)
            val remainingAccepted = thread.voiceCallAcceptedByIds.filter { it != uid }
            val shouldEndWholeCall = !thread.isGroup ||
                (thread.voiceCallState == DirectThread.VOICE_CALL_RINGING && thread.voiceCallCallerId == uid) ||
                remainingAccepted.size <= 1
            val effectiveCallId = when {
                !forceEndSession -> thread.voiceCallId.ifBlank { expectedCallId.orEmpty() }
                (thread.voiceCallState == DirectThread.VOICE_CALL_ACTIVE ||
                    thread.voiceCallState == DirectThread.VOICE_CALL_RINGING) &&
                    thread.voiceCallId.isNotBlank() -> thread.voiceCallId
                else -> "end_${nowMs}_${uid.take(8)}"
            }
            val updates = mutableMapOf<String, Any>(
                "voiceCallAcceptedByIds" to if (shouldEndWholeCall) emptyList<String>() else remainingAccepted,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (shouldEndWholeCall) {
                updates["voiceCallState"] = DirectThread.VOICE_CALL_ENDED
                if (effectiveCallId.isNotBlank()) {
                    updates["voiceCallId"] = effectiveCallId
                }
                if (forceEndSession && !thread.isGroup) {
                    updates["voiceCallCallerId"] = uid
                    updates["voiceCallStartedAtMillis"] = nowMs
                }
            }
            db.collection("directThreads").document(thread.id).update(updates).await()

            // For a 1-on-1 DM voice/video call, post either a "Missed voice call" system notice
            // (when unanswered) or a "Voice call ended" notice (when an active call hangs up).
            if ((wasMissedOneOnOne || wasActiveOneOnOne || (forceEndSession && !thread.isGroup && !thread.voxOfficial)) &&
                !thread.hasAnyBlock() &&
                !thread.isUserKicked(uid)
            ) {
                runCatching {
                    val callToken = effectiveCallId
                        .ifBlank { expectedCallId ?: thread.voiceCallId }
                        .ifBlank { "${uid}_$nowMs" }
                        .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                        .take(90)
                    val msgId = if (wasMissedOneOnOne) {
                        "call_missed_$callToken".take(120)
                    } else {
                        "call_ended_$callToken".take(120)
                    }
                    val safeSenderName = endedByName.trim()
                        .ifBlank {
                            when (uid) {
                                thread.userAId -> thread.userAName
                                thread.userBId -> thread.userBName
                                else -> thread.participantNamesById[uid].orEmpty()
                            }
                        }
                        .ifBlank { "Member" }
                        .take(40)
                    val noticeText = if (wasMissedOneOnOne) "📵 Missed voice call" else "📞 Voice call ended"
                    val noticeType = if (wasMissedOneOnOne) DirectMessage.TYPE_SUPPORT_HANDOFF else DirectMessage.TYPE_TEXT
                    val msgPayload = mutableMapOf<String, Any>(
                        "threadId" to thread.id,
                        "participantIds" to thread.participantIds,
                        "senderId" to uid,
                        "senderName" to safeSenderName,
                        "senderTier" to StaffTier.USER.name,
                        "text" to noticeText,
                        "messageType" to noticeType,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    if (thread.companyOwnerId.isNotBlank()) {
                        msgPayload["companyOwnerId"] = thread.companyOwnerId
                    }
                    val unreadRecipients = thread.participantIds.filter { it != uid }
                    val msgRef = db.collection("directThreads").document(thread.id)
                        .collection("messages").document(msgId)
                    val batch = db.batch()
                    batch.set(msgRef, msgPayload)
                    batch.update(
                        db.collection("directThreads").document(thread.id),
                        mapOf(
                            "lastMessageText" to noticeText,
                            "lastMessageSenderId" to uid,
                            "unreadByUserIds" to unreadRecipients,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Toggles Do Not Disturb (PTT → Voice-to-Text) for the current user in `directThreads/{threadId}.pttDndUserIds`.
     * While enabled, incoming PTT voice audio is silenced on this device and senders automatically
     * deliver incoming PTT as voice-to-text messages so nothing is missed.
     */
    suspend fun setDirectThreadPttDnd(
        thread: DirectThread,
        enabled: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/${thread.id}"
        return try {
            require(!thread.hasAnyBlock()) { "Unavailable in a blocked chat." }
            require(!thread.isUserKicked(uid)) { "You can no longer change settings in this chat." }
            val currentList = thread.pttDndUserIds
            val updatedList = if (enabled) {
                if (currentList.contains(uid)) return Result.success(Unit)
                currentList + uid
            } else {
                if (!currentList.contains(uid)) return Result.success(Unit)
                currentList.filter { it != uid }
            }
            db.collection("directThreads").document(thread.id).update(
                mapOf(
                    "pttDndUserIds" to updatedList
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setDirectThreadDisappearingDuration(
        thread: DirectThread,
        durationSec: Long
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/${thread.id}"
        return try {
            require(durationSec in DirectThread.DISAPPEARING_OPTIONS_SEC) {
                "Unsupported disappearing message timer."
            }
            require(!thread.hasAnyBlock()) { "Unavailable in a blocked chat." }
            require(!thread.isUserKicked(uid)) { "You can no longer change settings in this chat." }
            db.collection("directThreads").document(thread.id).update(
                mapOf(
                    "disappearingDurationSec" to durationSec,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setDirectThreadReadReceiptsEnabled(
        thread: DirectThread,
        enabled: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/${thread.id}"
        return try {
            val currentDisabled = thread.readReceiptsDisabledByUserIds
            val updatedDisabled = if (enabled) {
                if (!currentDisabled.contains(uid)) return Result.success(Unit)
                currentDisabled.filter { it != uid }
            } else {
                if (currentDisabled.contains(uid)) return Result.success(Unit)
                currentDisabled + uid
            }
            db.collection("directThreads").document(thread.id).update(
                mapOf(
                    "readReceiptsDisabledByUserIds" to updatedDisabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDirectMessage(
        threadId: String,
        messageId: String
    ): Result<Unit> {
        if (auth.currentUser?.uid == null) return Result.success(Unit)
        return try {
            val threadRef = db.collection("directThreads").document(threadId)
            val threadSnap = threadRef.get().await()
            val pinnedIds = extractPinnedMessageIdsFromSnap(threadSnap)
            if (pinnedIds.contains(messageId)) {
                return Result.failure(IllegalStateException("Unpin this message before deleting it."))
            }
            threadRef
                .collection("messages").document(messageId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Silent cleanup for expired messages if already deleted
            Result.failure(e)
        }
    }

    /**
     * Marks a view-once snap as viewed/hidden for the current viewer (always permitted by Firestore rules)
     * and attempts immediate document deletion when permitted (e.g., admin/owner/expired).
     */
    suspend fun consumeViewOnceSnap(
        threadId: String,
        messageId: String
    ): Result<Unit> {
        if (auth.currentUser?.uid == null || threadId.isBlank() || messageId.isBlank()) {
            return Result.success(Unit)
        }
        val hideRes = hideDirectMessageForSelf(threadId = threadId, messageId = messageId)
        runCatching { deleteDirectMessage(threadId = threadId, messageId = messageId) }
        return hideRes
    }

    suspend fun editDirectMessage(
        thread: DirectThread,
        message: DirectMessage,
        newText: String,
        actorTier: StaffTier
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (thread.id.isBlank() || message.id.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid message."))
        }
        if (message.senderId != uid) {
            return Result.failure(IllegalStateException("You can only edit your own messages."))
        }
        if (message.messageType != DirectMessage.TYPE_TEXT) {
            return Result.failure(IllegalStateException("This message cannot be edited."))
        }
        val cleanText = newText.trim().take(DirectMessage.maxMessageLengthFor(actorTier))
        if (cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("Message cannot be empty."))
        }
        val threadRef = db.collection("directThreads").document(thread.id)
        val msgRef = threadRef.collection("messages").document(message.id)
        val path = msgRef.path
        return try {
            msgRef.update(
                mapOf(
                    "text" to cleanText,
                    "edited" to true
                )
            ).await()
            val oldSnippet = message.text.trim().take(40)
            if (!thread.voxOfficial &&
                !thread.hasAnyBlock() &&
                thread.lastMessageSenderId == uid &&
                oldSnippet.isNotBlank() &&
                thread.lastMessageText.contains(oldSnippet)
            ) {
                runCatching {
                    threadRef.update(
                        mapOf(
                            "lastMessageText" to cleanText.replace('\n', ' ').take(300),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Sweeps the user's non-official DM threads and deletes messages older than 12 hours
     * (or past their custom disappearing timer) from Firestore to save server storage.
     * Pinned messages and the last 5 unread messages are always protected until unpinned / read.
     */
    suspend fun purgeExpiredDirectMessagesForThreads(
        threads: List<DirectThread>,
        isAdmin: Boolean = false
    ) {
        val uid = auth.currentUser?.uid ?: return
        val nowMs = System.currentTimeMillis()
        val eligibleThreads = threads
            .filter { thread ->
                thread.id.isNotBlank() &&
                    uid in thread.participantIds &&
                    (!thread.voxOfficial || isAdmin)
            }
            .take(25)

        for (thread in eligibleThreads) {
            runCatching {
                val threadRef = db.collection("directThreads").document(thread.id)
                val freshThreadSnap = threadRef.get().await()
                if (!freshThreadSnap.exists()) return@runCatching
                val freshThread = freshThreadSnap.toObject(DirectThread::class.java) ?: thread
                val freshPinnedIds = extractPinnedMessageIdsFromSnap(freshThreadSnap)
                val cachedPinnedIds = thread.allPinnedMessageIds()
                val snap = threadRef
                    .collection("messages")
                    .whereArrayContains("participantIds", uid)
                    .get()
                    .await()
                val docsWithMsg = snap.documents.mapNotNull { doc ->
                    val msg = doc.toObject(DirectMessage::class.java) ?: return@mapNotNull null
                    doc.reference to msg
                }
                val unreadProtectedIds = DirectMessage.computeUnreadProtectedTailIds(
                    messages = docsWithMsg.map { it.second },
                    thread = freshThread,
                    currentUserId = uid,
                    nowMs = nowMs,
                    includeRemoteReadGrace = true
                )
                val expiredRefs = docsWithMsg.mapNotNull { (ref, msg) ->
                    val isPinned = freshPinnedIds.contains(msg.id) || cachedPinnedIds.contains(msg.id)
                    val isUnreadProtected = unreadProtectedIds.contains(msg.id)
                    if (!isUnreadProtected && msg.isExpired(nowMs, isPinned = isPinned)) ref else null
                }
                if (expiredRefs.isNotEmpty()) {
                    expiredRefs.chunked(400).forEach { chunk ->
                        val batch = db.batch()
                        chunk.forEach { ref -> batch.delete(ref) }
                        runCatching { batch.commit().await() }
                    }
                }
            }
        }
    }

    suspend fun deleteRoomMessage(
        roomId: String,
        messageId: String
    ): Result<Unit> {
        if (auth.currentUser?.uid == null) return Result.success(Unit)
        return try {
            db.collection("rooms").document(roomId)
                .collection("messages").document(messageId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Silent cleanup for expired room messages if already deleted
            Result.failure(e)
        }
    }

    suspend fun syncAcceptedFriendIdsToDirectory(friendIds: List<String>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val path = "userDirectory/$uid"
        return try {
            val cleanIds = friendIds.filter { it.isNotBlank() && it != uid }.distinct().take(200)
            db.collection("userDirectory").document(uid).update(
                mapOf(
                    "acceptedFriendIds" to cleanIds,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Non-fatal if directory doc is still being created on first launch
            Result.failure(e)
        }
    }

    // --- SUPPORT TICKETS (DISCOVERY SUPPORT TAB) ---

    fun observeSupportTickets(userId: String, isStaff: Boolean): Flow<List<SupportTicket>> = flow {
        val uid = requireUserId()
        val path = "supportTickets"
        val query = if (isStaff) {
            db.collection("supportTickets").limit(100)
        } else {
            db.collection("supportTickets")
                .whereEqualTo("requesterId", userId)
                .limit(50)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.safeToObject(
                            SupportTicket::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createSupportTicket(
        requesterName: String,
        category: SupportTicketCategory,
        subject: String,
        details: String,
        assignedStaffId: String = "",
        assignedStaffName: String = "",
        requesterTier: StaffTier = StaffTier.USER
    ): Result<String> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanSubject = subject.trim().take(100)
        val cleanMessage = details.trim().take(600)
        if (cleanSubject.length < 2) {
            return Result.failure(IllegalArgumentException("Subject must be at least 2 characters."))
        }
        if (cleanMessage.length < 4) {
            return Result.failure(IllegalArgumentException("Please describe your issue (at least 4 characters)."))
        }
        val docRef = db.collection("supportTickets").document()
        val path = docRef.path
        return try {
            val payload = mapOf(
                "requesterId" to uid,
                "requesterName" to requesterName.trim().ifBlank { "Member" }.take(40),
                "requesterTier" to requesterTier.name,
                "category" to category.toFirestoreCategory(),
                "subject" to cleanSubject,
                "message" to cleanMessage,
                "status" to SupportTicketStatus.OPEN.name,
                "assignedStaffId" to assignedStaffId.trim().take(128),
                "assignedStaffName" to assignedStaffName.trim().take(40),
                "staffResponse" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Allows a suspended user to submit ONE review message per suspension.
     * Uses a deterministic document ID so a second submission is strictly rejected.
     */
    suspend fun submitSuspensionReviewAppeal(
        requesterName: String,
        requesterTier: StaffTier,
        suspensionKey: String,
        suspensionReason: String,
        reviewMessage: String
    ): Result<String> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanMsg = reviewMessage.trim().take(600)
        if (cleanMsg.length < 4) {
            return Result.failure(IllegalArgumentException("Please enter at least 4 characters for your review message."))
        }
        val safeKey = suspensionKey.filter { it.isLetterOrDigit() || it == '_' }.take(32).ifBlank { "active" }
        val docId = "susp_appeal_${uid}_$safeKey".take(120)
        val docRef = db.collection("supportTickets").document(docId)
        val path = docRef.path
        return try {
            if (docRef.get().await().exists()) {
                return Result.failure(
                    IllegalStateException("You have already submitted a review message for this suspension. Only one message can be sent.")
                )
            }
            val safeReasonSnippet = suspensionReason.trim().take(60)
            val subject = if (safeReasonSnippet.isNotBlank()) {
                "Suspension Review: $safeReasonSnippet".take(100)
            } else {
                "Suspension Review Request"
            }
            val payload = mapOf(
                "requesterId" to uid,
                "requesterName" to requesterName.trim().ifBlank { "Member" }.take(40),
                "requesterTier" to requesterTier.name,
                "category" to "ACCOUNT",
                "subject" to subject,
                "message" to cleanMsg,
                "status" to SupportTicketStatus.OPEN.name,
                "assignedStaffId" to "",
                "assignedStaffName" to "",
                "staffResponse" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun respondToSupportTicket(
        ticketId: String,
        status: SupportTicketStatus,
        staffResponse: String,
        staffName: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "supportTickets/$ticketId"
        return try {
            db.collection("supportTickets").document(ticketId).update(
                mapOf(
                    "status" to status.name,
                    "staffResponse" to staffResponse.trim().take(500),
                    "assignedStaffId" to uid,
                    "assignedStaffName" to staffName.trim().ifBlank { "Support" }.take(40),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun closeMySupportTicket(ticketId: String): Result<Unit> {
        val path = "supportTickets/$ticketId"
        return try {
            db.collection("supportTickets").document(ticketId).update(
                mapOf(
                    "status" to SupportTicketStatus.RESOLVED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun editSupportTicket(
        ticketId: String,
        category: SupportTicketCategory,
        subject: String,
        details: String
    ): Result<Unit> {
        val cleanSubject = subject.trim().take(100)
        val cleanMessage = details.trim().take(600)
        if (cleanSubject.length < 2) {
            return Result.failure(IllegalArgumentException("Subject must be at least 2 characters."))
        }
        if (cleanMessage.length < 4) {
            return Result.failure(IllegalArgumentException("Please describe your issue (at least 4 characters)."))
        }
        val path = "supportTickets/$ticketId"
        return try {
            db.collection("supportTickets").document(ticketId).update(
                mapOf(
                    "category" to category.toFirestoreCategory(),
                    "subject" to cleanSubject,
                    "message" to cleanMessage,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Deletes a support ticket. Whenever a Support Staff member or Admin deletes a ticket,
     * an audit log entry is atomically written to `adminNotifications` so Admins always have
     * a permanent record of staff ticket deletions.
     */
    suspend fun deleteSupportTicket(
        ticket: SupportTicket,
        actorName: String,
        actorTier: StaffTier
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (ticket.id.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid ticket ID"))
        }
        val ticketRef = db.collection("supportTickets").document(ticket.id)
        val path = ticketRef.path
        return try {
            val batch = db.batch()
            batch.delete(ticketRef)
            if (actorTier.isStaff()) {
                val safeActor = actorName.trim().ifBlank { actorTier.label }.take(40)
                val safeRequester = ticket.requesterName.trim().ifBlank { "Member" }.take(40)
                val safeSubject = ticket.subject.trim().ifBlank { "Support Request" }.take(80)
                val snippet = ticket.effectiveMessage().trim().replace("\n", " ").take(180)
                val replySnippet = ticket.staffResponse.trim().replace("\n", " ").take(100)
                val logMessage = buildString {
                    append("$safeActor (${actorTier.label}) deleted ticket \"$safeSubject\" ")
                    append("from $safeRequester [${ticket.categoryEnum().label} · ${ticket.statusEnum().label}].")
                    if (snippet.isNotBlank()) {
                        append(" Details: $snippet")
                    }
                    if (replySnippet.isNotBlank()) {
                        append(" | Last reply: $replySnippet")
                    }
                }.take(500)
                val notifRef = db.collection("adminNotifications").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "type" to AdminNotificationType.STAFF_DELETED_SUPPORT_TICKET.name,
                        "title" to "Support Ticket Deleted by ${actorTier.label}".take(120),
                        "message" to logMessage,
                        "createdById" to uid,
                        "createdByName" to safeActor,
                        "targetUserId" to ticket.requesterId.trim().take(128),
                        "targetName" to safeRequester,
                        "referenceId" to ticket.id.trim().take(260),
                        "countValue" to 1,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- PROFILE BIO QUICK UPDATE & FOLLOWERS / FOLLOWING ---

    suspend fun updateUserBio(
        bio: String,
        currentProfile: UserProfile,
        currentStaffTier: StaffTier
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val safeBio = bio.trim().take(200)
            db.collection("users").document(uid).update(
                mapOf(
                    "bio" to safeBio,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            syncUserDirectoryEntry(
                userId = uid,
                displayName = currentProfile.displayName.ifBlank { "Member" },
                handle = currentProfile.handle.ifBlank { "member" },
                bio = safeBio,
                avatarColorHex = currentProfile.avatarColorHex.ifBlank { "#0088FF" },
                photoBase64 = currentProfile.photoBase64,
                staffTier = currentStaffTier,
                dmPolicy = currentProfile.dmPolicyEnum()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeFollowers(userId: String): Flow<List<UserFollow>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val query = db.collection("userFollows").whereEqualTo("followingId", userId)
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.safeToObject(UserFollow::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    handleFirestoreError(root, OperationType.LIST, "userFollows")
                    throw error
                }
        )
    }

    fun observeFollowing(userId: String): Flow<List<UserFollow>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val query = db.collection("userFollows").whereEqualTo("followerId", userId)
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.safeToObject(UserFollow::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    handleFirestoreError(root, OperationType.LIST, "userFollows")
                    throw error
                }
        )
    }

    suspend fun followUser(targetUserId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (targetUserId.isBlank() || targetUserId == uid) {
            return Result.failure(IllegalArgumentException("Cannot follow this account."))
        }
        val followId = "${uid}__${targetUserId}"
        val path = "userFollows/$followId"
        return try {
            reserveAddPeopleSlots(uid = uid, count = 1, bypassForAdmin = false)
            db.collection("userFollows").document(followId).set(
                mapOf(
                    "followerId" to uid,
                    "followingId" to targetUserId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun unfollowUser(targetUserId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (targetUserId.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid user."))
        }
        val followId = "${uid}__${targetUserId}"
        val path = "userFollows/$followId"
        return try {
            db.collection("userFollows").document(followId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeAllUserFollows(): Flow<List<UserFollow>> {
        val query = db.collection("userFollows")
        return query.snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.safeToObject(UserFollow::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                handleFirestoreError(root, OperationType.LIST, "userFollows")
                throw error
            }
    }

    // --- ADMIN APP-WIDE BROADCAST MESSAGES TO ALL USERS ---

    fun observeAppBroadcasts(): Flow<List<AppBroadcast>> {
        val query = db.collection("appBroadcasts")
            .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(50)
        return query.snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.safeToObject(AppBroadcast::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                handleFirestoreError(root, OperationType.LIST, "appBroadcasts")
                throw error
            }
    }

    suspend fun sendAppBroadcastToAllUsers(
        senderName: String,
        title: String,
        message: String,
        severity: AlertSeverity
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanTitle = title.trim().take(80)
        val cleanMessage = message.trim().take(500)
        if (cleanTitle.isEmpty() || cleanMessage.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter both a title and a message."))
        }
        val safeSenderName = senderName.trim().ifBlank { "App Admin" }.take(40)
        val docRef = db.collection("appBroadcasts").document()
        val path = "appBroadcasts/${docRef.id}"
        return try {
            docRef.set(
                mapOf(
                    "title" to cleanTitle,
                    "message" to cleanMessage,
                    "severity" to severity.name,
                    "senderId" to uid,
                    "senderName" to safeSenderName,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * App Admin mass private message to EVERY user in VOX.
     * Delivered into each user's Chats inbox as an official "VOX" private message
     * (`directThreads/vox_official_<uid>`, `voxOfficial = true`).
     * Uses a shared deterministic message ID across every recipient thread so Admins can
     * edit or delete sent messages globally, and Support/Admins can chime in cleanly.
     */
    suspend fun sendMassVoxPrivateMessageToAllUsers(
        title: String,
        message: String,
        isUrgentAlert: Boolean,
        attachSenderName: Boolean = false,
        senderDisplayName: String = ""
    ): Result<Int> {
        val adminUid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanTitle = title.trim().take(80)
        val cleanBody = message.trim().take(400)
        if (cleanBody.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter a message to send."))
        }
        val cleanSender = senderDisplayName.trim().take(32)
        val senderLabel = if (attachSenderName && cleanSender.isNotEmpty()) {
            "VOX · $cleanSender".take(40)
        } else {
            "VOX"
        }
        val prefix = if (isUrgentAlert) "🚨 VOX ALERT" else "📢 VOX UPDATE"
        val formattedFull = if (cleanTitle.isNotEmpty()) {
            "$prefix • $cleanTitle\n$cleanBody"
        } else {
            "$prefix\n$cleanBody"
        }.take(500)
        val previewPrefix = if (senderLabel != "VOX") "$senderLabel • $prefix" else prefix
        val previewText = if (cleanTitle.isNotEmpty()) {
            "$previewPrefix: $cleanTitle — $cleanBody"
        } else {
            "$previewPrefix: $cleanBody"
        }.take(300)

        return try {
            data class RecipientInfo(
                val uid: String,
                val name: String,
                val colorHex: String,
                val tier: String
            )

            val recipientsByUid = LinkedHashMap<String, RecipientInfo>()

            val usersSnap = runCatching { db.collection("users").get().await() }.getOrNull()
            usersSnap?.documents?.forEach { doc ->
                val uid = doc.id.trim()
                if (uid.isNotBlank() && uid != DirectThread.VOX_OFFICIAL_SENDER_ID) {
                    val name = doc.getString("displayName")?.trim()?.takeIf { it.isNotBlank() } ?: "Member"
                    val color = doc.getString("avatarColorHex")?.trim()?.takeIf {
                        it.matches(Regex("^#[0-9A-Fa-f]{6}$"))
                    } ?: "#0088FF"
                    recipientsByUid[uid] = RecipientInfo(
                        uid = uid,
                        name = name.take(40),
                        colorHex = color,
                        tier = StaffTier.USER.name
                    )
                }
            }

            val dirSnap = runCatching { db.collection("userDirectory").get().await() }.getOrNull()
            dirSnap?.documents?.forEach { doc ->
                val uid = doc.id.trim()
                if (uid.isNotBlank() && uid != DirectThread.VOX_OFFICIAL_SENDER_ID && !recipientsByUid.containsKey(uid)) {
                    val name = doc.getString("displayName")?.trim()?.takeIf { it.isNotBlank() } ?: "Member"
                    val color = doc.getString("avatarColorHex")?.trim()?.takeIf {
                        it.matches(Regex("^#[0-9A-Fa-f]{6}$"))
                    } ?: "#0088FF"
                    val rawTier = doc.getString("staffTier")?.trim().orEmpty()
                    val safeTier = if (rawTier in setOf("USER", "SUPPORT", "ADMIN")) rawTier else StaffTier.USER.name
                    recipientsByUid[uid] = RecipientInfo(
                        uid = uid,
                        name = name.take(40),
                        colorHex = color,
                        tier = safeTier
                    )
                }
            }

            val staffSnap = runCatching { db.collection("staffRoles").get().await() }.getOrNull()
            staffSnap?.documents?.forEach { doc ->
                val uid = doc.id.trim()
                if (uid.isNotBlank() && uid != DirectThread.VOX_OFFICIAL_SENDER_ID && !recipientsByUid.containsKey(uid)) {
                    val name = doc.getString("displayName")?.trim()?.takeIf { it.isNotBlank() } ?: "Staff"
                    val rawTier = doc.getString("tier")?.trim().orEmpty()
                    val safeTier = if (rawTier in setOf("SUPPORT", "ADMIN")) rawTier else StaffTier.SUPPORT.name
                    recipientsByUid[uid] = RecipientInfo(
                        uid = uid,
                        name = name.take(40),
                        colorHex = "#0088FF",
                        tier = safeTier
                    )
                }
            }

            if (!recipientsByUid.containsKey(adminUid)) {
                recipientsByUid[adminUid] = RecipientInfo(
                    uid = adminUid,
                    name = cleanSender.ifBlank { "Admin" },
                    colorHex = "#0088FF",
                    tier = StaffTier.ADMIN.name
                )
            }

            if (recipientsByUid.isEmpty()) {
                return Result.failure(IllegalStateException("No users found to receive the VOX private message."))
            }

            // Identify which vox_official_<uid> threads already exist so we use update vs create cleanly
            val existingOfficialThreadIds = runCatching {
                db.collection("directThreads")
                    .whereEqualTo("voxOfficial", true)
                    .get()
                    .await()
                    .documents
                    .map { it.id }
                    .filterNot { DirectThread.isGiftReceivedThreadId(it) }
                    .toSet()
            }.getOrDefault(emptySet())

            val recipients = recipientsByUid.values.toList()
            val batchSize = 180
            val sharedMsgId = "vox_${System.currentTimeMillis()}_${UUID.randomUUID().toString().replace("-", "").take(8)}"

            // Wave 1: Create or update every user's official VOX private thread
            recipients.chunked(batchSize).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { r ->
                    val threadId = DirectThread.voxOfficialThreadId(r.uid)
                    val threadRef = db.collection("directThreads").document(threadId)
                    val unreadList = if (r.uid == adminUid) emptyList() else listOf(r.uid)
                    if (existingOfficialThreadIds.contains(threadId)) {
                        batch.update(
                            threadRef,
                            mapOf(
                                "lastMessageText" to previewText,
                                "lastMessageSenderId" to DirectThread.VOX_OFFICIAL_SENDER_ID,
                                "unreadByUserIds" to unreadList,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        val participants = listOf(DirectThread.VOX_OFFICIAL_SENDER_ID, r.uid)
                        batch.set(
                            threadRef,
                            mapOf(
                                "participantIds" to participants,
                                "isGroup" to false,
                                "voxOfficial" to true,
                                "userAId" to DirectThread.VOX_OFFICIAL_SENDER_ID,
                                "userAName" to "VOX",
                                "userAColorHex" to "#0088FF",
                                "userATier" to StaffTier.ADMIN.name,
                                "userBId" to r.uid,
                                "userBName" to r.name,
                                "userBColorHex" to r.colorHex,
                                "userBTier" to r.tier,
                                "lastMessageText" to previewText,
                                "lastMessageSenderId" to DirectThread.VOX_OFFICIAL_SENDER_ID,
                                "unreadByUserIds" to unreadList,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                batch.commit().await()
            }

            // Wave 2: Append the official VOX message with a shared deterministic ID into every user's thread
            recipients.chunked(batchSize).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { r ->
                    val threadId = DirectThread.voxOfficialThreadId(r.uid)
                    val participants = listOf(DirectThread.VOX_OFFICIAL_SENDER_ID, r.uid)
                    val msgRef = db.collection("directThreads")
                        .document(threadId)
                        .collection("messages")
                        .document(sharedMsgId)
                    batch.set(
                        msgRef,
                        mapOf(
                            "threadId" to threadId,
                            "participantIds" to participants,
                            "senderId" to adminUid,
                            "senderName" to senderLabel,
                            "senderTier" to StaffTier.ADMIN.name,
                            "text" to formattedFull,
                            "reactionsByUserId" to emptyMap<String, String>(),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }

            Result.success(recipients.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "directThreads/vox_official_mass")
            Result.failure(e)
        }
    }

    /**
     * Observes the live history of Official VOX Private Messages (newest first) from the
     * current Admin's own official VOX thread.
     */
    fun observeMassVoxMessages(userId: String): Flow<List<DirectMessage>> = flow {
        val uid = userId.trim().ifBlank { auth.currentUser?.uid.orEmpty() }
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val threadId = DirectThread.voxOfficialThreadId(uid)
        val path = "directThreads/$threadId/messages"
        val messagesFlow = db.collection("directThreads")
            .document(threadId)
            .collection("messages")
            .whereArrayContains("participantIds", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    DirectMessage::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val unwrapped = unwrapFirestoreError(error)
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(unwrapped, OperationType.LIST, path)
                }
                emit(emptyList())
            }
        emitAll(
            combine(messagesFlow, observeVoxOfficialReactions()) { msgs, sharedByKey ->
                if (sharedByKey.isEmpty()) {
                    msgs
                } else {
                    msgs.map { msg ->
                        val shared = sharedByKey[voxOfficialReactionKey(msg)].orEmpty()
                        if (shared.isEmpty()) msg else msg.copy(reactionsByUserId = msg.reactionsByUserId + shared)
                    }
                }
            }
        )
    }

    /**
     * Lets Support Staff and Admins chime in directly from their own VOX Official DM thread.
     * Their username and real staff tier are attached and delivered into every user's official VOX thread.
     */
    suspend fun replyToVoxOfficialChannel(
        text: String,
        senderName: String,
        senderTier: StaffTier
    ): Result<Int> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!senderTier.isStaff()) {
            return Result.failure(SecurityException("Only VOX Support Staff and Admins can reply here."))
        }
        val cleanText = text.trim().take(500)
        if (cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter a message to send."))
        }
        val safeName = senderName.trim()
            .ifBlank { if (senderTier == StaffTier.ADMIN) "Admin" else "Support" }
            .take(40)
        val enforcedTier = if (senderTier == StaffTier.ADMIN) StaffTier.ADMIN.name else StaffTier.SUPPORT.name
        val previewText = "$safeName: $cleanText".take(300)

        return try {
            val officialDocs = db.collection("directThreads")
                .whereEqualTo("voxOfficial", true)
                .get()
                .await()
                .documents
                .filterNot { DirectThread.isGiftReceivedThreadId(it.id) }

            if (officialDocs.isEmpty()) {
                return Result.failure(IllegalStateException("No official VOX message threads found."))
            }

            val sharedMsgId = "vox_${System.currentTimeMillis()}_${UUID.randomUUID().toString().replace("-", "").take(8)}"
            val batchSize = 180

            officialDocs.chunked(batchSize).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc ->
                    val threadId = doc.id
                    val participants = (doc.get("participantIds") as? List<*>)
                        ?.mapNotNull { it as? String }
                        ?.filter { it.isNotBlank() }
                        ?.takeIf { it.isNotEmpty() }
                        ?: return@forEach
                    val recipientUid = participants.firstOrNull { it != DirectThread.VOX_OFFICIAL_SENDER_ID }.orEmpty()
                    val unreadList = if (recipientUid.isBlank() || recipientUid == uid) emptyList() else listOf(recipientUid)

                    batch.update(
                        doc.reference,
                        mapOf(
                            "lastMessageText" to previewText,
                            "lastMessageSenderId" to DirectThread.VOX_OFFICIAL_SENDER_ID,
                            "unreadByUserIds" to unreadList,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    val msgRef = doc.reference.collection("messages").document(sharedMsgId)
                    batch.set(
                        msgRef,
                        mapOf(
                            "threadId" to threadId,
                            "participantIds" to participants,
                            "senderId" to uid,
                            "senderName" to safeName,
                            "senderTier" to enforcedTier,
                            "text" to cleanText,
                            "reactionsByUserId" to emptyMap<String, String>(),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }

            Result.success(officialDocs.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "directThreads/vox_official_reply")
            Result.failure(e)
        }
    }

    /**
     * Edits a message across all users' Official VOX DM threads.
     * Support Staff can ONLY edit their own messages and can NEVER edit an Admin's message.
     * Admins can edit any message in the Official VOX channel (and optionally update senderName).
     */
    suspend fun editVoxOfficialMessage(
        message: DirectMessage,
        newText: String,
        actorTier: StaffTier,
        newSenderName: String? = null
    ): Result<Int> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!actorTier.isStaff()) {
            return Result.failure(SecurityException("Only VOX Staff and Admins can edit official messages."))
        }
        if (actorTier != StaffTier.ADMIN &&
            (message.senderId != uid || message.senderTierEnum() == StaffTier.ADMIN)
        ) {
            return Result.failure(
                SecurityException("Support Staff can only edit their own messages and cannot edit an Admin's message.")
            )
        }
        val cleanText = newText.trim().take(500)
        if (cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("Message text cannot be empty."))
        }
        if (message.id.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid message ID."))
        }

        val updates = LinkedHashMap<String, Any>()
        updates["text"] = cleanText
        updates["edited"] = true
        val effectiveSenderName = if (actorTier == StaffTier.ADMIN && !newSenderName.isNullOrBlank()) {
            newSenderName.trim().take(40).also { updates["senderName"] = it }
        } else {
            message.senderName.ifBlank { "VOX" }
        }
        val oldText = message.text
        val oldSnippet = oldText.lineSequence().firstOrNull()?.take(48).orEmpty()
        val updatedPreview = if (effectiveSenderName == "VOX") {
            cleanText.replace('\n', ' ').take(300)
        } else {
            "$effectiveSenderName: ${cleanText.replace('\n', ' ')}".take(300)
        }

        return try {
            // 1. Update actor's own thread copy first so any permission error fails fast
            val myThreadId = DirectThread.voxOfficialThreadId(uid)
            db.collection("directThreads")
                .document(myThreadId)
                .collection("messages")
                .document(message.id)
                .update(updates)
                .await()

            val officialDocs = db.collection("directThreads")
                .whereEqualTo("voxOfficial", true)
                .get()
                .await()
                .documents
                .filterNot { DirectThread.isGiftReceivedThreadId(it.id) }

            var updatedCount = 1
            val isLegacyId = !message.id.startsWith("vox_")

            coroutineScope {
                officialDocs.chunked(25).forEach { chunk ->
                    val results = chunk.map { doc ->
                        async {
                            val tid = doc.id
                            var touched = (tid == myThreadId)
                            if (tid != myThreadId) {
                                val directOk = runCatching {
                                    doc.reference.collection("messages")
                                        .document(message.id)
                                        .update(updates)
                                        .await()
                                }.isSuccess
                                if (directOk) {
                                    touched = true
                                } else if (isLegacyId && actorTier == StaffTier.ADMIN) {
                                    val matchSnap = runCatching {
                                        doc.reference.collection("messages")
                                            .whereEqualTo("senderId", message.senderId)
                                            .get()
                                            .await()
                                    }.getOrNull()
                                    val matchingDoc = matchSnap?.documents?.firstOrNull {
                                        it.getString("text") == oldText
                                    }
                                    if (matchingDoc != null) {
                                        touched = runCatching {
                                            matchingDoc.reference.update(updates).await()
                                        }.isSuccess
                                    }
                                }
                            }
                            if (touched) {
                                val currentLast = doc.getString("lastMessageText").orEmpty()
                                val shouldRefreshPreview = currentLast.isNotBlank() &&
                                    (oldSnippet.isNotBlank() && currentLast.contains(oldSnippet))
                                if (shouldRefreshPreview) {
                                    runCatching {
                                        doc.reference.update(
                                            mapOf(
                                                "lastMessageText" to updatedPreview,
                                                "updatedAt" to FieldValue.serverTimestamp()
                                            )
                                        ).await()
                                    }
                                }
                            }
                            if (touched && tid != myThreadId) 1 else 0
                        }
                    }.awaitAll()
                    updatedCount += results.sum()
                }
            }

            Result.success(updatedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "directThreads/vox_official_edit")
            Result.failure(e)
        }
    }

    /**
     * Deletes a message across all users' Official VOX DM threads.
     * Support Staff can ONLY delete their own messages and can NEVER delete an Admin's message.
     * Admins can delete any message in the Official VOX channel.
     */
    suspend fun deleteVoxOfficialMessage(
        message: DirectMessage,
        actorTier: StaffTier
    ): Result<Int> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!actorTier.isStaff()) {
            return Result.failure(SecurityException("Only VOX Staff and Admins can delete official messages."))
        }
        if (actorTier != StaffTier.ADMIN &&
            (message.senderId != uid || message.senderTierEnum() == StaffTier.ADMIN)
        ) {
            return Result.failure(
                SecurityException("Support Staff can only delete their own messages and cannot delete an Admin's message.")
            )
        }
        if (message.id.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid message ID."))
        }

        val oldText = message.text
        val oldSnippet = oldText.lineSequence().firstOrNull()?.take(48).orEmpty()

        return try {
            val myThreadId = DirectThread.voxOfficialThreadId(uid)
            db.collection("directThreads")
                .document(myThreadId)
                .collection("messages")
                .document(message.id)
                .delete()
                .await()

            val remainingLatest = runCatching {
                db.collection("directThreads")
                    .document(myThreadId)
                    .collection("messages")
                    .whereArrayContains("participantIds", uid)
                    .get()
                    .await()
                    .toObjects(DirectMessage::class.java)
                    .maxByOrNull { it.createdAt ?: Timestamp(0, 0) }
            }.getOrNull()
            val fallbackPreview = if (remainingLatest != null) {
                val snippet = remainingLatest.text.replace('\n', ' ')
                if (remainingLatest.senderName == "VOX") {
                    snippet.take(300)
                } else {
                    "${remainingLatest.senderName}: $snippet".take(300)
                }
            } else {
                "Official VOX Announcements"
            }

            val officialDocs = db.collection("directThreads")
                .whereEqualTo("voxOfficial", true)
                .get()
                .await()
                .documents
                .filterNot { DirectThread.isGiftReceivedThreadId(it.id) }

            var deletedCount = 1
            val isLegacyId = !message.id.startsWith("vox_")

            coroutineScope {
                officialDocs.chunked(25).forEach { chunk ->
                    val results = chunk.map { doc ->
                        async {
                            val tid = doc.id
                            var removed = (tid == myThreadId)
                            if (tid != myThreadId) {
                                val directOk = runCatching {
                                    doc.reference.collection("messages")
                                        .document(message.id)
                                        .delete()
                                        .await()
                                }.isSuccess
                                if (directOk) {
                                    removed = true
                                }
                                if (isLegacyId && actorTier == StaffTier.ADMIN) {
                                    val matchSnap = runCatching {
                                        doc.reference.collection("messages")
                                            .whereEqualTo("senderId", message.senderId)
                                            .get()
                                            .await()
                                    }.getOrNull()
                                    val matchingDoc = matchSnap?.documents?.firstOrNull {
                                        it.getString("text") == oldText
                                    }
                                    if (matchingDoc != null) {
                                        if (runCatching { matchingDoc.reference.delete().await() }.isSuccess) {
                                            removed = true
                                        }
                                    }
                                }
                            }
                            val currentLast = doc.getString("lastMessageText").orEmpty()
                            if (oldSnippet.isNotBlank() && currentLast.contains(oldSnippet)) {
                                runCatching {
                                    doc.reference.update(
                                        mapOf(
                                            "lastMessageText" to fallbackPreview,
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        )
                                    ).await()
                                }
                            }
                            if (removed && tid != myThreadId) 1 else 0
                        }
                    }.awaitAll()
                    deletedCount += results.sum()
                }
            }

            Result.success(deletedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "directThreads/vox_official_delete")
            Result.failure(e)
        }
    }

    /**
     * Admin-only: permanently clears all Official VOX mass message history across every user's
     * official VOX private message thread, unpinning any pinned messages first and resetting thread previews.
     */
    suspend fun clearAllVoxOfficialMessageHistory(): Result<Pair<Int, Int>> {
        val adminUid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))

        suspend fun clearSingleOfficialThread(
            doc: DocumentSnapshot,
            failFast: Boolean
        ): Pair<Int, Boolean> {
            val hasPinned = !doc.getString("pinnedMessageId").isNullOrBlank() ||
                !(doc.get("pinnedMessageIds") as? List<*>).isNullOrEmpty()
            if (hasPinned) {
                val clearPins = mapOf(
                    "pinnedMessageId" to "",
                    "pinnedMessageText" to "",
                    "pinnedMessageSenderName" to "",
                    "pinnedByUserId" to "",
                    "pinnedByName" to "",
                    "pinnedAtMillis" to 0L,
                    "pinnedMessageIds" to emptyList<String>(),
                    "pinnedMessagePreviewsById" to emptyMap<String, String>(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (failFast) {
                    doc.reference.update(clearPins).await()
                } else {
                    runCatching { doc.reference.update(clearPins).await() }
                }
            }

            val msgDocs = if (failFast) {
                doc.reference.collection("messages").get().await().documents
            } else {
                runCatching { doc.reference.collection("messages").get().await().documents }
                    .getOrDefault(emptyList())
            }

            var deletedInThread = 0
            msgDocs.chunked(400).forEach { msgChunk ->
                val batch = db.batch()
                msgChunk.forEach { msgDoc ->
                    batch.delete(msgDoc.reference)
                }
                if (failFast) {
                    batch.commit().await()
                    deletedInThread += msgChunk.size
                } else if (runCatching { batch.commit().await() }.isSuccess) {
                    deletedInThread += msgChunk.size
                }
            }

            val resetPreview = mapOf(
                "lastMessageText" to "Official VOX Announcements",
                "lastMessageSenderId" to DirectThread.VOX_OFFICIAL_SENDER_ID,
                "unreadByUserIds" to emptyList<String>(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val previewUpdated = if (failFast) {
                doc.reference.update(resetPreview).await()
                true
            } else {
                runCatching { doc.reference.update(resetPreview).await() }.isSuccess
            }

            return deletedInThread to (deletedInThread > 0 || previewUpdated)
        }

        return try {
            val officialDocs = db.collection("directThreads")
                .whereEqualTo("voxOfficial", true)
                .get()
                .await()
                .documents
                .filterNot { DirectThread.isGiftReceivedThreadId(it.id) }

            if (officialDocs.isEmpty()) {
                return Result.success(0 to 0)
            }

            val myThreadId = DirectThread.voxOfficialThreadId(adminUid)
            val myThreadDoc = officialDocs.firstOrNull { it.id == myThreadId }
            val otherDocs = officialDocs.filterNot { it.id == myThreadId }

            var totalMessagesDeleted = 0
            var totalThreadsCleared = 0

            // Clear the admin's own official VOX thread first so any rule/auth error fails fast.
            if (myThreadDoc != null) {
                val (deletedHere, clearedHere) = clearSingleOfficialThread(myThreadDoc, failFast = true)
                totalMessagesDeleted += deletedHere
                if (clearedHere) totalThreadsCleared += 1
            }

            coroutineScope {
                otherDocs.chunked(20).forEach { chunk ->
                    val results = chunk.map { doc ->
                        async {
                            clearSingleOfficialThread(doc, failFast = false)
                        }
                    }.awaitAll()
                    results.forEach { (deletedInThread, cleared) ->
                        totalMessagesDeleted += deletedInThread
                        if (cleared) totalThreadsCleared += 1
                    }
                }
            }

            Result.success(totalMessagesDeleted to totalThreadsCleared)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "directThreads/vox_official_clear_history")
            Result.failure(e)
        }
    }

    suspend fun deleteAppBroadcast(broadcastId: String): Result<Unit> {
        auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (broadcastId.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid broadcast ID."))
        }
        val path = "appBroadcasts/$broadcastId"
        return try {
            db.collection("appBroadcasts").document(broadcastId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- PINNING & UNPINNING MESSAGES IN PRIVATE CHATS (UP TO 20 PER DM / GROUP DM) ---

    private fun extractPinnedMessageIdsFromSnap(threadSnap: com.google.firebase.firestore.DocumentSnapshot): List<String> {
        val combined = linkedSetOf<String>()
        val rawList = threadSnap.get("pinnedMessageIds") as? List<*>
        rawList?.forEach { entry ->
            val clean = (entry as? String)?.trim().orEmpty()
            if (clean.isNotEmpty()) combined.add(clean)
        }
        val legacyRaw = threadSnap.getString("pinnedMessageId").orEmpty()
        if (legacyRaw.isNotBlank()) {
            legacyRaw.split(',')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .forEach { combined.add(it) }
        }
        return combined.take(DirectThread.MAX_PINNED_MESSAGES)
    }

    private fun extractPinnedPreviewsFromSnap(
        threadSnap: com.google.firebase.firestore.DocumentSnapshot
    ): MutableMap<String, String> {
        val result = linkedMapOf<String, String>()
        val rawMap = threadSnap.get("pinnedMessagePreviewsById") as? Map<*, *>
        rawMap?.forEach { (k, v) ->
            val key = (k as? String)?.trim().orEmpty()
            val value = (v as? String)?.trim().orEmpty()
            if (key.isNotEmpty() && value.isNotEmpty()) {
                result[key] = value
            }
        }
        return result
    }

    suspend fun pinDirectMessage(
        threadId: String,
        message: DirectMessage,
        pinnedByName: String
    ): Result<Int> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (threadId.isBlank() || message.id.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid message to pin."))
        }
        val cleanMsgId = message.id.trim().take(128)
        val preview = when {
            message.text.isNotBlank() -> message.text.trim()
            message.hasVoiceNote() -> "Voice note (${message.audioDurationSec}s)"
            message.imageBase64.isNotBlank() -> "Photo message"
            else -> "Pinned message"
        }.take(300)
        val safeSenderName = if (message.hideSenderName) {
            "Hidden Member"
        } else {
            LiveDisplayNameRegistry.resolve(message.senderId, message.senderName)
                .trim()
                .ifBlank { "Member" }
                .take(40)
        }
        val safePinnerName = pinnedByName.trim().ifBlank { "Member" }.take(40)
        val path = "directThreads/$threadId"
        val threadRef = db.collection("directThreads").document(threadId)
        return try {
            val threadSnap = threadRef.get().await()
            val existingIds = extractPinnedMessageIdsFromSnap(threadSnap)
            if (!existingIds.contains(cleanMsgId) && existingIds.size >= DirectThread.MAX_PINNED_MESSAGES) {
                return Result.failure(
                    IllegalStateException(
                        "Pin limit reached (${DirectThread.MAX_PINNED_MESSAGES}/${DirectThread.MAX_PINNED_MESSAGES}). Unpin a message first."
                    )
                )
            }
            val updatedIds = (listOf(cleanMsgId) + existingIds.filterNot { it == cleanMsgId })
                .take(DirectThread.MAX_PINNED_MESSAGES)
            val updatedPreviews = extractPinnedPreviewsFromSnap(threadSnap)
                .filterKeys { it in updatedIds }
                .toMutableMap()
            // Preserve legacy single preview if migrating an older 1-pin thread
            val legacySingleId = threadSnap.getString("pinnedMessageId").orEmpty().split(',').firstOrNull()?.trim().orEmpty()
            if (legacySingleId.isNotBlank() && legacySingleId in updatedIds && !updatedPreviews.containsKey(legacySingleId)) {
                val legacySender = threadSnap.getString("pinnedMessageSenderName").orEmpty()
                val legacyText = threadSnap.getString("pinnedMessageText").orEmpty()
                if (legacyText.isNotBlank() || legacySender.isNotBlank()) {
                    updatedPreviews[legacySingleId] = DirectThread.encodePinnedPreview(legacySender, legacyText)
                }
            }
            updatedPreviews[cleanMsgId] = DirectThread.encodePinnedPreview(safeSenderName, preview)

            val nowMs = System.currentTimeMillis()
            val fullPayload = mapOf(
                "pinnedMessageId" to cleanMsgId,
                "pinnedMessageText" to preview,
                "pinnedMessageSenderName" to safeSenderName,
                "pinnedByUserId" to uid,
                "pinnedByName" to safePinnerName,
                "pinnedAtMillis" to nowMs,
                "pinnedMessageIds" to updatedIds,
                "pinnedMessagePreviewsById" to updatedPreviews,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            try {
                threadRef.update(fullPayload).await()
            } catch (permErr: FirebaseFirestoreException) {
                if (permErr.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) throw permErr
                // Graceful compatibility fallback if remote firestore.rules has not been redeployed yet.
                threadRef.update(
                    mapOf(
                        "pinnedMessageId" to updatedIds.joinToString(","),
                        "pinnedMessageText" to preview,
                        "pinnedMessageSenderName" to safeSenderName,
                        "pinnedByUserId" to uid,
                        "pinnedByName" to safePinnerName,
                        "pinnedAtMillis" to nowMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(updatedIds.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun unpinDirectMessage(
        threadId: String,
        messageId: String = "",
        actorName: String = ""
    ): Result<Int> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (threadId.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid thread."))
        }
        val path = "directThreads/$threadId"
        val threadRef = db.collection("directThreads").document(threadId)
        return try {
            val threadSnap = threadRef.get().await()
            val existingIds = extractPinnedMessageIdsFromSnap(threadSnap)
            val cleanTargetId = messageId.trim()
            val remainingIds = if (cleanTargetId.isEmpty()) {
                emptyList()
            } else {
                existingIds.filterNot { it == cleanTargetId }
            }
            if (remainingIds.isEmpty()) {
                val clearFull = mapOf(
                    "pinnedMessageId" to "",
                    "pinnedMessageText" to "",
                    "pinnedMessageSenderName" to "",
                    "pinnedByUserId" to "",
                    "pinnedByName" to "",
                    "pinnedAtMillis" to 0L,
                    "pinnedMessageIds" to emptyList<String>(),
                    "pinnedMessagePreviewsById" to emptyMap<String, String>(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                try {
                    threadRef.update(clearFull).await()
                } catch (permErr: FirebaseFirestoreException) {
                    if (permErr.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) throw permErr
                    threadRef.update(
                        mapOf(
                            "pinnedMessageId" to "",
                            "pinnedMessageText" to "",
                            "pinnedMessageSenderName" to "",
                            "pinnedByUserId" to "",
                            "pinnedByName" to "",
                            "pinnedAtMillis" to 0L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                return Result.success(0)
            }

            val updatedPreviews = extractPinnedPreviewsFromSnap(threadSnap)
                .filterKeys { it in remainingIds }
                .toMutableMap()
            val nextTopId = remainingIds.first()
            var nextSender = ""
            var nextText = ""
            val packedNext = updatedPreviews[nextTopId].orEmpty()
            if (packedNext.isNotBlank()) {
                val sepIdx = packedNext.indexOf(DirectThread.PINNED_PREVIEW_SEPARATOR)
                if (sepIdx >= 0) {
                    nextSender = packedNext.substring(0, sepIdx)
                    nextText = packedNext.substring(sepIdx + 1)
                } else {
                    nextText = packedNext
                }
            }
            if (nextText.isBlank()) {
                val msgSnap = runCatching {
                    threadRef.collection("messages").document(nextTopId).get().await()
                }.getOrNull()
                val nextMsg = runCatching { msgSnap?.toObject(DirectMessage::class.java) }.getOrNull()
                if (nextMsg != null) {
                    nextSender = if (nextMsg.hideSenderName) {
                        "Hidden Member"
                    } else {
                        LiveDisplayNameRegistry.resolve(nextMsg.senderId, nextMsg.senderName).trim().take(40)
                    }
                    nextText = when {
                        nextMsg.text.isNotBlank() -> nextMsg.text.trim()
                        nextMsg.hasVoiceNote() -> "Voice note (${nextMsg.audioDurationSec}s)"
                        nextMsg.imageBase64.isNotBlank() -> "Photo message"
                        else -> "Pinned message"
                    }.take(300)
                    updatedPreviews[nextTopId] = DirectThread.encodePinnedPreview(nextSender, nextText)
                }
            }
            val safeSender = nextSender.ifBlank { "Message" }.take(40)
            val safeText = nextText.ifBlank { "Pinned message" }.take(300)
            val safeActorName = actorName.trim()
                .ifBlank { threadSnap.getString("pinnedByName").orEmpty().trim() }
                .ifBlank { "Member" }
                .take(40)
            val nowMs = System.currentTimeMillis()
            val fullPayload = mapOf(
                "pinnedMessageId" to nextTopId,
                "pinnedMessageText" to safeText,
                "pinnedMessageSenderName" to safeSender,
                "pinnedByUserId" to uid,
                "pinnedByName" to safeActorName,
                "pinnedAtMillis" to nowMs,
                "pinnedMessageIds" to remainingIds,
                "pinnedMessagePreviewsById" to updatedPreviews,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            try {
                threadRef.update(fullPayload).await()
            } catch (permErr: FirebaseFirestoreException) {
                if (permErr.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) throw permErr
                threadRef.update(
                    mapOf(
                        "pinnedMessageId" to remainingIds.joinToString(","),
                        "pinnedMessageText" to safeText,
                        "pinnedMessageSenderName" to safeSender,
                        "pinnedByUserId" to uid,
                        "pinnedByName" to safeActorName,
                        "pinnedAtMillis" to nowMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(remainingIds.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- MEMBERSHIP TIERS (VOX PRO $7.99/mo or 10 pts, VIP PRO $15.99/mo or 20 pts for 30 days) ---

    suspend fun activateProMembership(
        buyerName: String,
        staffTier: StaffTier,
        paidWithPoints: Boolean = false,
        playOrderId: String = "",
        playProductId: String = "",
        targetTier: ProTier = ProTier.PRO
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val effectiveTier = if (targetTier == ProTier.FREE) ProTier.PRO else targetTier
            require(!paidWithPoints || effectiveTier == ProTier.PRO || effectiveTier == ProTier.VIP_PRO) {
                "${effectiveTier.label} (${effectiveTier.priceLabel}) requires a monthly subscription."
            }
            val requiredPoints = UserProfile.redeemPointsFor(effectiveTier)
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val existingProfile = userSnap.toObject(UserProfile::class.java)
            if (!staffTier.isStaff() && existingProfile != null && !existingProfile.isAge13Plus()) {
                return Result.failure(
                    IllegalStateException("You must be 13 or older to buy VOX membership or points.")
                )
            }
            val currentPoints = (userSnap.get("pointsBalance") as? Number)?.toLong() ?: 0L
            if (paidWithPoints && currentPoints < requiredPoints) {
                return Result.failure(
                    IllegalStateException(
                        "You need $requiredPoints points to activate ${effectiveTier.label} for 30 days (or subscribe via Google Play for ${effectiveTier.priceLabel})."
                    )
                )
            }
            val nowMs = System.currentTimeMillis()
            val existingExpiry = (userSnap.get("proExpiresAtMillis") as? Number)?.toLong() ?: 0L
            val existingTier = ProTier.fromRaw(userSnap.getString("proTier"))
            val baseMs = if (paidWithPoints && effectiveTier == ProTier.VIP_PRO) {
                // Using points for VIP Pro strictly grants 30 days of VIP Pro from now.
                nowMs
            } else if (existingTier == effectiveTier) {
                maxOf(nowMs, existingExpiry)
            } else {
                nowMs
            }
            val maxAllowedExpiry = if (paidWithPoints && effectiveTier == ProTier.VIP_PRO) {
                nowMs + UserProfile.PRO_DURATION_MILLIS
            } else {
                nowMs + 31L * 24L * 60L * 60L * 1000L
            }
            val newExpiryMs = minOf(baseMs + UserProfile.PRO_DURATION_MILLIS, maxAllowedExpiry)

            val safeBuyerName = buyerName.trim().ifBlank { "Member" }.take(40)
            val dirRef = db.collection("userDirectory").document(uid)
            val existingDir = dirRef.get().await()
            val txRef = db.collection("pointTransactions").document()

            val userUpdates = mutableMapOf<String, Any>(
                "proMember" to true,
                "proTier" to effectiveTier.name,
                "proExpiresAtMillis" to newExpiryMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (paidWithPoints) {
                userUpdates["pointsBalance"] = FieldValue.increment(-requiredPoints)
            } else {
                userUpdates["totalSpentCents"] = FieldValue.increment(effectiveTier.priceCents)
            }

            val txData = mutableMapOf<String, Any>(
                "type" to effectiveTier.transactionType().name,
                "buyerId" to uid,
                "buyerName" to safeBuyerName,
                "creatorId" to "",
                "creatorName" to "",
                "postId" to "",
                "pointsDelta" to if (paidWithPoints) -requiredPoints else 0L,
                "grossCents" to effectiveTier.priceCents,
                "creatorShareCents" to 0L,
                "platformShareCents" to effectiveTier.priceCents,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (playOrderId.isNotBlank()) txData["playOrderId"] = playOrderId.take(128)
            if (playProductId.isNotBlank()) txData["playProductId"] = playProductId.take(64)

            val batch = db.batch()
            batch.update(userRef, userUpdates)
            if (existingDir.exists()) {
                batch.update(
                    dirRef,
                    mapOf(
                        "proMember" to true,
                        "proTier" to effectiveTier.name,
                        "proExpiresAtMillis" to newExpiryMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                val safeHandle = (userSnap.getString("handle") ?: "vox_user").take(30)
                val safeColor = userSnap.getString("avatarColorHex") ?: "#1E6BFF"
                batch.set(
                    dirRef,
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeBuyerName,
                        "handle" to safeHandle,
                        "avatarColorHex" to safeColor,
                        "staffTier" to staffTier.name,
                        "proMember" to true,
                        "proTier" to effectiveTier.name,
                        "proExpiresAtMillis" to newExpiryMs,
                        "online" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(txRef, txData)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelOwnMembershipAndRefund(
        userName: String,
        reason: String = ""
    ): Result<String> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val profile = userSnap.toObject(UserProfile::class.java)
                ?: return Result.failure(IllegalStateException("User profile not found."))
            val nowMs = System.currentTimeMillis()
            val hasActivePaidMembership = profile.proLifetime ||
                (profile.proMember && profile.proExpiresAtMillis > nowMs)
            if (!hasActivePaidMembership) {
                return Result.failure(IllegalStateException("You do not have an active membership to cancel."))
            }

            val safeUserName = userName.trim().ifBlank { profile.displayName.ifBlank { "Member" } }.take(40)
            val cleanReason = reason.trim().ifBlank { "User self-canceled membership and requested refund" }.take(300)
            val existingTimestamps = profile.membershipCancelTimestamps
                .filter { it > 0L }
                .sorted()
            val lastCancelMs = maxOf(profile.lastMembershipCancelAtMillis, existingTimestamps.maxOrNull() ?: 0L)

            // Enforce 1 self-cancel + refund per 30 days (1 month); alert Admins on repeat attempt
            if (lastCancelMs > 0L && (nowMs - lastCancelMs) < UserProfile.MEMBERSHIP_CANCEL_COOLDOWN_MS) {
                val daysRemaining = profile.daysUntilNextMembershipCancelAllowed(nowMs)
                val recentCount = existingTimestamps.count {
                    nowMs - it <= UserProfile.MEMBERSHIP_FREQUENT_CANCEL_WINDOW_MS
                } + 1
                runCatching {
                    db.collection("adminNotifications").document().set(
                        mapOf(
                            "type" to AdminNotificationType.MEMBERSHIP_FREQUENT_CANCEL.name,
                            "title" to "Repeat Membership Cancel Attempt: $safeUserName".take(120),
                            "message" to "$safeUserName tried to cancel & refund their membership again within the same month (${existingTimestamps.size} prior cancel(s), $daysRemaining day(s) left in cooldown). Review for possible refund abuse.".take(500),
                            "createdById" to uid,
                            "createdByName" to safeUserName,
                            "targetUserId" to uid,
                            "targetName" to safeUserName,
                            "referenceId" to uid,
                            "countValue" to recentCount.coerceAtMost(100_000),
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                return Result.failure(
                    IllegalStateException(
                        "You can only cancel and refund a membership once per month ($daysRemaining day(s) remaining). Admins have been notified for review."
                    )
                )
            }

            val activeTier = ProTier.fromRaw(profile.proTier).let {
                if (it == ProTier.FREE) ProTier.PRO else it
            }

            // Look up latest unrefunded membership transaction for this user
            val latestMembershipTx = runCatching {
                db.collection("pointTransactions")
                    .whereEqualTo("buyerId", uid)
                    .get()
                    .await()
                    .toObjects(PointTransaction::class.java)
                    .filter {
                        !it.refunded && it.type in setOf(
                            PointTransactionType.PRO_MEMBERSHIP.name,
                            PointTransactionType.VIP_PRO_MEMBERSHIP.name,
                            PointTransactionType.BUSINESS_MEMBERSHIP.name,
                            "ELITE_PRO_MEMBERSHIP"
                        )
                    }
                    .maxByOrNull { it.createdAt?.toDate()?.time ?: 0L }
            }.getOrNull()

            val paidWithPoints = latestMembershipTx != null && latestMembershipTx.pointsDelta < 0L
            val maxRefundPoints = UserProfile.redeemPointsFor(activeTier)
            val refundPoints = if (paidWithPoints) {
                (-latestMembershipTx!!.pointsDelta).coerceIn(1L, maxRefundPoints)
            } else {
                0L
            }
            val refundCents = when {
                paidWithPoints -> 0L
                latestMembershipTx != null && latestMembershipTx.grossCents > 0L -> latestMembershipTx.grossCents
                else -> activeTier.priceCents
            }

            val updatedTimestamps = (existingTimestamps + nowMs).takeLast(24)
            val recent90dCount = updatedTimestamps.count {
                nowMs - it <= UserProfile.MEMBERSHIP_FREQUENT_CANCEL_WINDOW_MS
            }
            val isFrequentCanceler = recent90dCount >= UserProfile.MEMBERSHIP_FREQUENT_CANCEL_ALERT_THRESHOLD ||
                updatedTimestamps.size >= UserProfile.MEMBERSHIP_FREQUENT_CANCEL_ALERT_THRESHOLD

            val dirRef = db.collection("userDirectory").document(uid)
            val dirExists = runCatching { dirRef.get().await().exists() }.getOrDefault(false)
            val reportRef = db.collection("refundReports").document()

            val userUpdates = mutableMapOf<String, Any>(
                "proMember" to false,
                "proTier" to ProTier.FREE.name,
                "proExpiresAtMillis" to 0L,
                "proLifetime" to false,
                "customNameColorHex" to "",
                "lastMembershipCancelAtMillis" to nowMs,
                "membershipCancelTimestamps" to updatedTimestamps,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (refundPoints > 0L) {
                userUpdates["pointsBalance"] = FieldValue.increment(refundPoints)
            }

            val batch = db.batch()
            batch.update(userRef, userUpdates)
            if (dirExists) {
                batch.update(
                    dirRef,
                    mapOf(
                        "proMember" to false,
                        "proTier" to ProTier.FREE.name,
                        "proExpiresAtMillis" to 0L,
                        "proLifetime" to false,
                        "customNameColorHex" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (latestMembershipTx != null && latestMembershipTx.id.isNotBlank()) {
                val txRef = db.collection("pointTransactions").document(latestMembershipTx.id)
                batch.update(
                    txRef,
                    mapOf(
                        "refunded" to true,
                        "refundedAtMillis" to nowMs,
                        "refundedById" to uid,
                        "refundedByName" to safeUserName,
                        "refundReason" to cleanReason
                    )
                )
            }
            batch.set(
                reportRef,
                mapOf(
                    "targetUserId" to uid,
                    "targetName" to safeUserName,
                    "refundType" to RefundType.VOX_PRO.name,
                    "itemLabel" to "${activeTier.label} (Self-Cancel)".take(100),
                    "amountCents" to refundCents,
                    "transactionId" to (latestMembershipTx?.id.orEmpty().take(128)),
                    "subscriptionId" to "",
                    "membershipRevoked" to true,
                    "reason" to cleanReason,
                    "issuedById" to uid,
                    "issuedByName" to safeUserName,
                    "issuedByTier" to StaffTier.USER.name,
                    "reportedToAdmins" to true,
                    "acknowledgedByAdmin" to false,
                    "acknowledgedByAdminName" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (isFrequentCanceler) {
                val notifRef = db.collection("adminNotifications").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "type" to AdminNotificationType.MEMBERSHIP_FREQUENT_CANCEL.name,
                        "title" to "Frequent Membership Cancellations: $safeUserName".take(120),
                        "message" to "$safeUserName has self-canceled and refunded their membership ${updatedTimestamps.size} time(s) ($recent90dCount in the last 90 days). Latest: ${activeTier.label}. Review for action.".take(500),
                        "createdById" to uid,
                        "createdByName" to safeUserName,
                        "targetUserId" to uid,
                        "targetName" to safeUserName,
                        "referenceId" to reportRef.id,
                        "countValue" to updatedTimestamps.size.coerceAtMost(100_000),
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()

            val refundSummary = if (refundPoints > 0L) {
                "+$refundPoints pts refunded"
            } else {
                "${formatUsdCents(refundCents)} refunded"
            }
            Result.success("${activeTier.label} canceled ($refundSummary). Your membership benefits have ended.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- REELS (PRO-ONLY SHORT VIDEOS <= 30s, $5 BOOST TO TOP, LIKE/COMMENT/SHARE) ---

    fun observeReels(): Flow<UiState<List<Reel>>> = callbackFlow {
        trySend(UiState.Loading)
        val listener = db.collection("reels")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(80)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "reels")
                    trySend(UiState.Error(error.message ?: "Unable to load Reels"))
                    return@addSnapshotListener
                }
                runCatching {
                    val nowMs = System.currentTimeMillis()
                    val items = snapshot?.documents.orEmpty().mapNotNull { doc ->
                        doc.safeToObject(Reel::class.java)
                    }
                        .distinctBy { it.id.ifBlank { "${it.authorId}_${it.createdAt?.seconds ?: 0L}_${it.hashCode()}" } }
                        .sortedWith(
                            compareByDescending<Reel> { it.isCurrentlyBoosted(nowMs) }
                                .thenByDescending { if (it.isCurrentlyBoosted(nowMs)) it.boostedAtMillis else 0L }
                                .thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
                        )
                    trySend(UiState.Success(items))
                }.onFailure { err ->
                    android.util.Log.w("VoxStageRepository", "observeReels snapshot failed safely", err)
                    trySend(UiState.Success(emptyList()))
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun createReelWithChunks(
        authorName: String,
        authorHandle: String,
        authorColorHex: String,
        authorPhotoBase64: String,
        authorTier: StaffTier,
        caption: String,
        durationSec: Long,
        thumbnailBase64: String,
        chunksBase64: List<String>,
        boostToTop: Boolean,
        mediaType: String = Reel.MEDIA_TYPE_VIDEO,
        mimeType: String = "video/mp4",
        editOptions: ReelEditOptions = ReelEditOptions(caption = caption),
        dailyLimitOverride: Int? = null,
        tierLabelOverride: String? = null
    ): Result<String> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (durationSec !in 1L..Reel.MAX_DURATION_SECONDS.toLong()) {
            return Result.failure(IllegalArgumentException("Reels must be between 1 and 30 seconds long."))
        }
        if (chunksBase64.isEmpty() || chunksBase64.size > 16) {
            return Result.failure(IllegalArgumentException("Invalid Reel media payload size."))
        }
        val reelRef = db.collection("reels").document()
        val path = "reels/${reelRef.id}"
        return try {
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val serverProfile = runCatching { userSnap.toObject(UserProfile::class.java) }.getOrNull()
                ?: UserProfile(userId = uid)
            val dailyLimit = dailyLimitOverride ?: serverProfile.dailyReelPostLimit(authorTier)
            val tierLabel = tierLabelOverride ?: serverProfile.reelTierLabel(authorTier)

            if (!authorTier.isStaff()) {
                val startOfTodayMs = java.util.Calendar.getInstance().apply {
                    set(java.util.Calendar.HOUR_OF_DAY, 0)
                    set(java.util.Calendar.MINUTE, 0)
                    set(java.util.Calendar.SECOND, 0)
                    set(java.util.Calendar.MILLISECOND, 0)
                }.timeInMillis
                val myReelsSnap = db.collection("reels")
                    .whereEqualTo("authorId", uid)
                    .get()
                    .await()
                val postedToday = myReelsSnap.documents.count { doc ->
                    val createdMs = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L
                    createdMs >= startOfTodayMs
                }
                if (postedToday >= dailyLimit) {
                    val upgradeHint = when (dailyLimit) {
                        Reel.FREE_DAILY_LIMIT -> " Upgrade to VOX Pro (3/day) or VIP Pro (6/day) for more."
                        Reel.PRO_DAILY_LIMIT -> " Upgrade to VIP Pro for 6 Reels/day."
                        else -> " Try again tomorrow."
                    }
                    return Result.failure(
                        IllegalStateException(
                            "Daily Reel limit reached ($postedToday/$dailyLimit for $tierLabel).$upgradeHint"
                        )
                    )
                }
            }

            val freeStaffBoost = boostToTop && authorTier.isStaff()
            if (boostToTop && !freeStaffBoost) {
                val pts = (userSnap.get("pointsBalance") as? Number)?.toLong() ?: 0L
                if (pts < Reel.BOOST_PRICE_POINTS) {
                    return Result.failure(
                        IllegalStateException("You need 5 points (\$5) to promote this Reel to Top 10.")
                    )
                }
            }

            val safeName = authorName.trim().ifBlank { "Member" }.take(40)
            val safeHandle = authorHandle.trim().replace(" ", "_").ifBlank { "vox_user" }.take(30)
            val safeColor = if (Regex("^#[0-9A-Fa-f]{6}$").matches(authorColorHex)) authorColorHex else "#1E6BFF"
            val safePhoto = if (authorPhotoBase64.length <= 140_000) authorPhotoBase64 else ""
            val safeThumb = if (thumbnailBase64.length <= 145_000) thumbnailBase64 else ""
            val safeMediaType = if (mediaType.equals(Reel.MEDIA_TYPE_PHOTO, ignoreCase = true)) {
                Reel.MEDIA_TYPE_PHOTO
            } else {
                Reel.MEDIA_TYPE_VIDEO
            }
            val safeMime = if (safeMediaType == Reel.MEDIA_TYPE_PHOTO) "image/jpeg" else "video/mp4"
            val safeCaption = editOptions.caption.ifBlank { caption }.trim().take(300)
            val safeOverlayText = editOptions.overlayText.trim().take(140)
            val safeOverlayColor = if (Regex("^#[0-9A-Fa-f]{6}$").matches(editOptions.overlayTextColorHex)) {
                editOptions.overlayTextColorHex
            } else "#FFFFFF"
            val safeBgStyle = editOptions.overlayTextBgStyle.uppercase().takeIf {
                it in setOf("NONE", "PILL", "SOLID", "NEON")
            } ?: "PILL"
            val safeTextPos = editOptions.overlayTextPosition.uppercase().takeIf {
                it in setOf("TOP", "CENTER", "BOTTOM")
            } ?: "CENTER"
            val safeFilter = editOptions.filterPreset.uppercase().takeIf {
                it in setOf("NORMAL", "VIVID", "WARM", "COOL", "VINTAGE", "BW", "NOIR", "SUNSET")
            } ?: "NORMAL"
            val safeOverlayImg = if (editOptions.overlayImageBase64.length <= 145_000) {
                editOptions.overlayImageBase64
            } else ""
            val safeOverlayImgPos = editOptions.overlayImagePosition.uppercase().takeIf {
                it in setOf("TOP_LEFT", "TOP_RIGHT", "CENTER", "BOTTOM_LEFT")
            } ?: "TOP_RIGHT"
            val safeSlideSec = editOptions.slideDurationSec.coerceIn(2, 6)
            val safeDurationSec = if (safeMediaType == Reel.MEDIA_TYPE_PHOTO) {
                (chunksBase64.size * safeSlideSec).toLong().coerceIn(1L, Reel.MAX_DURATION_SECONDS.toLong())
            } else {
                durationSec.coerceIn(1L, Reel.MAX_DURATION_SECONDS.toLong())
            }
            val nowMs = System.currentTimeMillis()

            val reelDoc = mutableMapOf<String, Any>(
                "authorId" to uid,
                "authorName" to safeName,
                "authorHandle" to safeHandle,
                "authorColorHex" to safeColor,
                "authorPhotoBase64" to safePhoto,
                "authorTier" to authorTier.name,
                "mediaType" to safeMediaType,
                "caption" to safeCaption,
                "thumbnailBase64" to safeThumb,
                "durationSec" to safeDurationSec,
                "chunkCount" to chunksBase64.size.toLong(),
                "mimeType" to safeMime,
                "overlayText" to safeOverlayText,
                "overlayTextColorHex" to safeOverlayColor,
                "overlayTextBgStyle" to safeBgStyle,
                "overlayTextPosition" to safeTextPos,
                "overlayTextSizeSp" to editOptions.overlayTextSizeSp.coerceIn(16, 34),
                "filterPreset" to safeFilter,
                "brightnessAdjust" to editOptions.brightnessAdjust.coerceIn(-0.25f, 0.25f).toDouble(),
                "playbackSpeed" to editOptions.playbackSpeed.coerceIn(0.5f, 2f).toDouble(),
                "slideDurationSec" to safeSlideSec,
                "overlayImageBase64" to safeOverlayImg,
                "overlayImagePosition" to safeOverlayImgPos,
                "boostedAtMillis" to if (boostToTop) nowMs else 0L,
                "boostedUntilMillis" to if (boostToTop) nowMs + 86_400_000L else 0L,
                "likedByUserIds" to emptyList<String>(),
                "savedByUserIds" to emptyList<String>(),
                "commentCount" to 0L,
                "shareCount" to 0L,
                "viewCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(reelRef, reelDoc)
            if (boostToTop && !freeStaffBoost) {
                batch.update(
                    userRef,
                    mapOf(
                        "pointsBalance" to FieldValue.increment(-Reel.BOOST_PRICE_POINTS),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val txRef = db.collection("pointTransactions").document()
                batch.set(
                    txRef,
                    mapOf(
                        "type" to PointTransactionType.BOOST_REEL.name,
                        "buyerId" to uid,
                        "buyerName" to safeName,
                        "creatorId" to "",
                        "creatorName" to "",
                        "postId" to reelRef.id,
                        "pointsDelta" to -Reel.BOOST_PRICE_POINTS,
                        "grossCents" to 500L,
                        "creatorShareCents" to 0L,
                        "platformShareCents" to 500L,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()

            if (freeStaffBoost && authorTier == StaffTier.SUPPORT) {
                logSupportSelfPerkUsage(
                    staffName = safeName,
                    perkType = AppPerkType.REEL_BOOST_24H,
                    detail = "Promoted new Reel to Top 10 Reels (24h · Free Staff Perk)"
                )
            }

            chunksBase64.forEachIndexed { index, dataBase64 ->
                reelRef.collection("chunks").document("chunk_$index").set(
                    mapOf(
                        "reelId" to reelRef.id,
                        "authorId" to uid,
                        "chunkIndex" to index.toLong(),
                        "dataBase64" to dataBase64,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(reelRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun loadReelChunks(reelId: String): Result<List<ReelChunk>> {
        val path = "reels/$reelId/chunks"
        return try {
            val snap = db.collection("reels")
                .document(reelId)
                .collection("chunks")
                .orderBy("chunkIndex", Query.Direction.ASCENDING)
                .get()
                .await()
            val chunks = snap.documents.mapNotNull { doc ->
                runCatching { doc.toObject(ReelChunk::class.java) }.getOrNull()
            }
            Result.success(chunks)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun boostReelToTop(
        reel: Reel,
        buyerName: String,
        staffTier: StaffTier = StaffTier.USER
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "reels/${reel.id}"
        return try {
            if (reel.authorId != uid) {
                return Result.failure(IllegalStateException("Only the Reel creator can boost this Reel."))
            }
            val nowMs = System.currentTimeMillis()
            val reelRef = db.collection("reels").document(reel.id)
            val safeBuyerName = buyerName.trim().ifBlank { "Member" }.take(40)

            if (staffTier.isStaff()) {
                reelRef.update(
                    mapOf(
                        "boostedAtMillis" to nowMs,
                        "boostedUntilMillis" to nowMs + 86_400_000L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                if (staffTier == StaffTier.SUPPORT) {
                    logSupportSelfPerkUsage(
                        staffName = safeBuyerName,
                        perkType = AppPerkType.REEL_BOOST_24H,
                        detail = "Boosted Reel to top of Reels (24h · Free Staff Perk)"
                    )
                }
                return Result.success(Unit)
            }

            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val currentPoints = (userSnap.get("pointsBalance") as? Number)?.toLong() ?: 0L
            if (currentPoints < Reel.BOOST_PRICE_POINTS) {
                return Result.failure(
                    IllegalStateException("You need 5 points (\$5) to push your Reel to the top.")
                )
            }
            val txRef = db.collection("pointTransactions").document()

            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "pointsBalance" to FieldValue.increment(-Reel.BOOST_PRICE_POINTS),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                reelRef,
                mapOf(
                    "boostedAtMillis" to nowMs,
                    "boostedUntilMillis" to nowMs + 86_400_000L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                txRef,
                mapOf(
                    "type" to PointTransactionType.BOOST_REEL.name,
                    "buyerId" to uid,
                    "buyerName" to safeBuyerName,
                    "creatorId" to "",
                    "creatorName" to "",
                    "postId" to reel.id,
                    "pointsDelta" to -Reel.BOOST_PRICE_POINTS,
                    "grossCents" to 500L,
                    "creatorShareCents" to 0L,
                    "platformShareCents" to 500L,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLikeReel(reel: Reel): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "reels/${reel.id}"
        return try {
            val updated = if (reel.likedByUserIds.contains(uid)) {
                reel.likedByUserIds.filterNot { it == uid }
            } else {
                (reel.likedByUserIds + uid).distinct().take(500)
            }
            db.collection("reels").document(reel.id).update(
                mapOf(
                    "likedByUserIds" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSaveReel(reel: Reel): Result<Boolean> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "reels/${reel.id}"
        return try {
            val nowSaved = !reel.savedByUserIds.contains(uid)
            val updated = if (nowSaved) {
                (reel.savedByUserIds + uid).distinct().take(500)
            } else {
                reel.savedByUserIds.filterNot { it == uid }
            }
            db.collection("reels").document(reel.id).update(
                mapOf(
                    "savedByUserIds" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(nowSaved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateReel(
        reel: Reel,
        editOptions: ReelEditOptions
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (reel.authorId != uid) {
            return Result.failure(IllegalStateException("You can only edit your own Reels."))
        }
        val path = "reels/${reel.id}"
        return try {
            val safeOverlayColor = if (Regex("^#[0-9A-Fa-f]{6}$").matches(editOptions.overlayTextColorHex)) {
                editOptions.overlayTextColorHex
            } else "#FFFFFF"
            val safeBgStyle = editOptions.overlayTextBgStyle.uppercase().takeIf {
                it in setOf("NONE", "PILL", "SOLID", "NEON")
            } ?: "PILL"
            val safeTextPos = editOptions.overlayTextPosition.uppercase().takeIf {
                it in setOf("TOP", "CENTER", "BOTTOM")
            } ?: "CENTER"
            val safeFilter = editOptions.filterPreset.uppercase().takeIf {
                it in setOf("NORMAL", "VIVID", "WARM", "COOL", "VINTAGE", "BW", "NOIR", "SUNSET")
            } ?: "NORMAL"
            val safeOverlayImg = if (editOptions.overlayImageBase64.length <= 145_000) {
                editOptions.overlayImageBase64
            } else ""
            val safeOverlayImgPos = editOptions.overlayImagePosition.uppercase().takeIf {
                it in setOf("TOP_LEFT", "TOP_RIGHT", "CENTER", "BOTTOM_LEFT")
            } ?: "TOP_RIGHT"
            val safeSlideSec = editOptions.slideDurationSec.coerceIn(2, 6)
            val updates = mutableMapOf<String, Any>(
                "caption" to editOptions.caption.trim().take(300),
                "overlayText" to editOptions.overlayText.trim().take(140),
                "overlayTextColorHex" to safeOverlayColor,
                "overlayTextBgStyle" to safeBgStyle,
                "overlayTextPosition" to safeTextPos,
                "overlayTextSizeSp" to editOptions.overlayTextSizeSp.coerceIn(16, 34),
                "filterPreset" to safeFilter,
                "brightnessAdjust" to editOptions.brightnessAdjust.coerceIn(-0.25f, 0.25f).toDouble(),
                "playbackSpeed" to editOptions.playbackSpeed.coerceIn(0.5f, 2f).toDouble(),
                "slideDurationSec" to safeSlideSec,
                "overlayImageBase64" to safeOverlayImg,
                "overlayImagePosition" to safeOverlayImgPos,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (reel.isPhotoReel()) {
                val recomputedDuration = (reel.chunkCount.coerceAtLeast(1L) * safeSlideSec)
                    .coerceIn(1L, Reel.MAX_DURATION_SECONDS.toLong())
                updates["durationSec"] = recomputedDuration
            }
            db.collection("reels").document(reel.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteReel(reelId: String): Result<Unit> {
        auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "reels/$reelId"
        return try {
            db.collection("reels").document(reelId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeReelComments(reelId: String): Flow<List<ReelComment>> = callbackFlow {
        val listener = db.collection("reels")
            .document(reelId)
            .collection("comments")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limit(100)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "reels/$reelId/comments")
                    return@addSnapshotListener
                }
                runCatching {
                    val comments = snapshot?.documents.orEmpty().mapNotNull { doc ->
                        doc.safeToObject(ReelComment::class.java)
                    }
                    trySend(comments)
                }.onFailure { err ->
                    android.util.Log.w("VoxStageRepository", "observeReelComments snapshot failed safely", err)
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun addReelComment(
        reelId: String,
        authorName: String,
        authorHandle: String,
        authorColorHex: String,
        authorTier: StaffTier,
        text: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val trimmed = text.trim()
        if (trimmed.isBlank()) {
            return Result.failure(IllegalArgumentException("Comment cannot be empty."))
        }
        val path = "reels/$reelId/comments"
        return try {
            val reelRef = db.collection("reels").document(reelId)
            val commentRef = reelRef.collection("comments").document()
            val safeName = authorName.trim().ifBlank { "Member" }.take(40)
            val safeHandle = authorHandle.trim().replace(" ", "_").ifBlank { "vox_user" }.take(30)
            val safeColor = if (Regex("^#[0-9A-Fa-f]{6}$").matches(authorColorHex)) authorColorHex else "#1E6BFF"

            val batch = db.batch()
            batch.set(
                commentRef,
                mapOf(
                    "reelId" to reelId,
                    "authorId" to uid,
                    "authorName" to safeName,
                    "authorHandle" to safeHandle,
                    "authorColorHex" to safeColor,
                    "authorTier" to authorTier.name,
                    "text" to trimmed.take(400),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                reelRef,
                mapOf(
                    "commentCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteReelComment(reelId: String, commentId: String): Result<Unit> {
        auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "reels/$reelId/comments/$commentId"
        return try {
            val reelRef = db.collection("reels").document(reelId)
            val commentRef = reelRef.collection("comments").document(commentId)
            val batch = db.batch()
            batch.delete(commentRef)
            batch.update(
                reelRef,
                mapOf(
                    "commentCount" to FieldValue.increment(-1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementReelShareCount(reelId: String): Result<Unit> {
        auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "reels/$reelId"
        return try {
            db.collection("reels").document(reelId).update(
                mapOf(
                    "shareCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordPostView(postId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val cleanId = postId.trim()
        if (cleanId.isBlank()) return Result.success(Unit)
        val sessionKey = "$uid:$cleanId"
        if (!recordedPostViewIds.add(sessionKey)) return Result.success(Unit)
        return try {
            db.collection("profilePosts").document(cleanId).update(
                mapOf(
                    "viewCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            recordedPostViewIds.remove(sessionKey)
            throw e
        } catch (e: Exception) {
            recordedPostViewIds.remove(sessionKey)
            Result.failure(e)
        }
    }

    suspend fun recordReelView(reelId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val cleanId = reelId.trim()
        if (cleanId.isBlank()) return Result.success(Unit)
        val sessionKey = "$uid:$cleanId"
        if (!recordedReelViewIds.add(sessionKey)) return Result.success(Unit)
        return try {
            db.collection("reels").document(cleanId).update(
                mapOf(
                    "viewCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            recordedReelViewIds.remove(sessionKey)
            throw e
        } catch (e: Exception) {
            recordedReelViewIds.remove(sessionKey)
            Result.failure(e)
        }
    }

    // --- PROMOTE PROFILE TO TOP OF DISCOVERY (5 PTS / 24H) ---

    suspend fun boostMyProfileToTop(
        buyerName: String,
        staffTier: StaffTier
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val freeStaff = staffTier.isStaff()
            if (!freeStaff) {
                val currentPoints = (userSnap.get("pointsBalance") as? Number)?.toLong() ?: 0L
                require(currentPoints >= 5L) {
                    "You need 5 points to promote your profile to the top of Discovery."
                }
            }
            val nowMs = System.currentTimeMillis()
            val boostUntilMs = nowMs + 24L * 60L * 60L * 1000L
            val safeBuyerName = buyerName.trim().ifBlank { "Member" }.take(40)
            val dirRef = db.collection("userDirectory").document(uid)
            val existingDir = dirRef.get().await()

            val batch = db.batch()
            val userPatch = mutableMapOf<String, Any>(
                "profileBoostedUntilMillis" to boostUntilMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!freeStaff) {
                userPatch["pointsBalance"] = FieldValue.increment(-5L)
            }
            batch.update(userRef, userPatch)
            if (existingDir.exists()) {
                batch.update(
                    dirRef,
                    mapOf(
                        "profileBoostedUntilMillis" to boostUntilMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                val safeHandle = (userSnap.getString("handle") ?: "vox_user").take(30)
                val safeColor = userSnap.getString("avatarColorHex") ?: "#1E6BFF"
                batch.set(
                    dirRef,
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeBuyerName,
                        "handle" to safeHandle,
                        "avatarColorHex" to safeColor,
                        "staffTier" to staffTier.name,
                        "profileBoostedUntilMillis" to boostUntilMs,
                        "online" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (!freeStaff) {
                val txRef = db.collection("pointTransactions").document()
                batch.set(
                    txRef,
                    mapOf(
                        "type" to PointTransactionType.BOOST_PROFILE.name,
                        "buyerId" to uid,
                        "buyerName" to safeBuyerName,
                        "creatorId" to "",
                        "creatorName" to "",
                        "postId" to "",
                        "pointsDelta" to -5L,
                        "grossCents" to 500L,
                        "creatorShareCents" to 0L,
                        "platformShareCents" to 500L,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            if (staffTier == StaffTier.SUPPORT) {
                logSupportSelfPerkUsage(
                    staffName = safeBuyerName,
                    perkType = AppPerkType.PROFILE_BOOST_24H,
                    detail = "Promoted own profile to top of Discovery (24h · Free Staff Perk)"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- CUSTOM PTT THEMES & WALKIE CHIRPS SHOP ---

    suspend fun selectPttTheme(
        theme: PttThemeStyle,
        staffName: String = "",
        staffTier: StaffTier = StaffTier.USER
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "selectedPttTheme" to theme.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (staffTier == StaffTier.SUPPORT && theme.pricePoints > 0L) {
                logSupportSelfPerkUsage(
                    staffName = staffName.ifBlank { "Support" },
                    perkType = AppPerkType.PTT_THEME,
                    detail = "Equipped ${theme.label} PTT theme (Free Staff Perk)"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun purchasePttTheme(
        theme: PttThemeStyle,
        buyerName: String,
        staffTier: StaffTier = StaffTier.USER
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (theme.pricePoints <= 0L || staffTier.isStaff()) {
            return selectPttTheme(theme, staffName = buyerName, staffTier = staffTier)
        }
        val path = "users/$uid"
        return try {
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val currentPoints = (userSnap.get("pointsBalance") as? Number)?.toLong() ?: 0L
            val existingOwned = (userSnap.get("ownedPttThemes") as? List<*>)
                ?.mapNotNull { it as? String }
                .orEmpty()
            if (existingOwned.contains(theme.id)) {
                return selectPttTheme(theme)
            }
            require(currentPoints >= theme.pricePoints) {
                "You need ${theme.pricePoints} points to unlock ${theme.label}."
            }
            val updatedOwned = (existingOwned + theme.id).distinct().take(20)
            val safeBuyerName = buyerName.trim().ifBlank { "Member" }.take(40)
            val grossCents = theme.pricePoints * 100L
            val txRef = db.collection("pointTransactions").document()

            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "pointsBalance" to FieldValue.increment(-theme.pricePoints),
                    "ownedPttThemes" to updatedOwned,
                    "selectedPttTheme" to theme.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                txRef,
                mapOf(
                    "type" to PointTransactionType.BUY_PTT_ITEM.name,
                    "buyerId" to uid,
                    "buyerName" to safeBuyerName,
                    "creatorId" to "",
                    "creatorName" to "",
                    "postId" to "THEME_${theme.id}",
                    "pointsDelta" to -theme.pricePoints,
                    "grossCents" to grossCents,
                    "creatorShareCents" to 0L,
                    "platformShareCents" to grossCents,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun selectPttChirp(
        chirp: PttChirpStyle,
        staffName: String = "",
        staffTier: StaffTier = StaffTier.USER
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "selectedPttChirp" to chirp.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (staffTier == StaffTier.SUPPORT && chirp.pricePoints > 0L) {
                logSupportSelfPerkUsage(
                    staffName = staffName.ifBlank { "Support" },
                    perkType = AppPerkType.PTT_CHIRP,
                    detail = "Equipped ${chirp.label} walkie chirp (Free Staff Perk)"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun purchasePttChirp(
        chirp: PttChirpStyle,
        buyerName: String,
        staffTier: StaffTier = StaffTier.USER
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (chirp.pricePoints <= 0L || staffTier.isStaff()) {
            return selectPttChirp(chirp, staffName = buyerName, staffTier = staffTier)
        }
        val path = "users/$uid"
        return try {
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val currentPoints = (userSnap.get("pointsBalance") as? Number)?.toLong() ?: 0L
            val existingOwned = (userSnap.get("ownedPttChirps") as? List<*>)
                ?.mapNotNull { it as? String }
                .orEmpty()
            if (existingOwned.contains(chirp.id)) {
                return selectPttChirp(chirp)
            }
            require(currentPoints >= chirp.pricePoints) {
                "You need ${chirp.pricePoints} points to unlock ${chirp.label}."
            }
            val updatedOwned = (existingOwned + chirp.id).distinct().take(20)
            val safeBuyerName = buyerName.trim().ifBlank { "Member" }.take(40)
            val grossCents = chirp.pricePoints * 100L
            val txRef = db.collection("pointTransactions").document()

            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "pointsBalance" to FieldValue.increment(-chirp.pricePoints),
                    "ownedPttChirps" to updatedOwned,
                    "selectedPttChirp" to chirp.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                txRef,
                mapOf(
                    "type" to PointTransactionType.BUY_PTT_ITEM.name,
                    "buyerId" to uid,
                    "buyerName" to safeBuyerName,
                    "creatorId" to "",
                    "creatorName" to "",
                    "postId" to "CHIRP_${chirp.id}",
                    "pointsDelta" to -chirp.pricePoints,
                    "grossCents" to grossCents,
                    "creatorShareCents" to 0L,
                    "platformShareCents" to grossCents,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- MUTUAL DM TALK STREAKS (3+ CONSECUTIVE DAYS OF MUTUAL MESSAGES OR PTT CLIPS) ---

    private fun computeNextTalkStreakUpdate(thread: DirectThread, senderUid: String): Map<String, Any> {
        val today = utcDayKey()
        val yesterday = utcYesterdayKey()
        val otherUid = thread.otherUserId(senderUid)
        val updatedDays = thread.lastMessageDayByUserId.toMutableMap()
        updatedDays[senderUid] = today
        val otherSentToday = updatedDays[otherUid] == today
        val (nextCount, nextLastMutualDay) = if (otherSentToday) {
            when (thread.talkStreakLastMutualDay) {
                today -> thread.talkStreakCount.coerceAtLeast(1) to today
                yesterday -> (thread.talkStreakCount + 1).coerceAtMost(10_000) to today
                else -> 1 to today
            }
        } else {
            val activeCount = thread.activeTalkStreakCount(today, yesterday)
            val keptDay = if (activeCount > 0) thread.talkStreakLastMutualDay else ""
            activeCount to keptDay
        }
        return mapOf(
            "talkStreakCount" to nextCount,
            "talkStreakLastMutualDay" to nextLastMutualDay,
            "lastMessageDayByUserId" to updatedDays
        )
    }

    data class DmStreakRewardOutcome(
        val threadId: String,
        val streakDays: Int,
        val awardedHalfPoint: Boolean,
        val convertedToFullPoint: Boolean,
        val blockedByOtherRewardDm: Boolean = false
    )

    suspend fun recordLivePttTalkStreak(
        threadId: String,
        senderName: String = "Member"
    ): Result<DmStreakRewardOutcome?> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (threadId.isBlank()) return Result.success(null)
        val ref = db.collection("directThreads").document(threadId)
        val path = ref.path
        return try {
            val snap = ref.get().await()
            val thread = snap.toObject(DirectThread::class.java) ?: return Result.success(null)
            if (thread.isGroup || uid !in thread.participantIds || thread.hasAnyBlock() || thread.isUserKicked(uid)) {
                return Result.success(null)
            }
            val update = computeNextTalkStreakUpdate(thread, uid).toMutableMap()
            val nextCount = (update["talkStreakCount"] as? Number)?.toInt() ?: 0
            val nextDay = update["talkStreakLastMutualDay"] as? String ?: ""
            update["updatedAt"] = FieldValue.serverTimestamp()
            ref.update(update).await()
            val outcome = if (!thread.voxOfficial &&
                thread.companyOwnerId.isBlank() &&
                nextCount >= 7 &&
                (nextCount % 7 == 0) &&
                nextDay == utcDayKey() &&
                thread.talkStreakLastMutualDay != nextDay
            ) {
                claimDmStreakRewardIfEligible(
                    threadId = threadId,
                    streakDays = nextCount,
                    buyerName = senderName
                ).getOrNull()
            } else {
                null
            }
            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Awards +0.5 VOX Point for a 7-day mutual 1:1 DM Talk Streak milestone.
     * STRICT 1-DM-ONLY RULE: A user can only ever earn DM streak reward points from
     * a single DM thread (`dmStreakRewardThreadId`). Milestones in any other DM thread
     * do NOT grant reward points.
     */
    suspend fun claimDmStreakRewardIfEligible(
        threadId: String,
        streakDays: Int,
        buyerName: String
    ): Result<DmStreakRewardOutcome> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanThreadId = threadId.trim()
        if (cleanThreadId.isBlank() || streakDays < 7 || (streakDays % 7) != 0) {
            return Result.success(
                DmStreakRewardOutcome(
                    threadId = cleanThreadId,
                    streakDays = streakDays,
                    awardedHalfPoint = false,
                    convertedToFullPoint = false
                )
            )
        }
        val userRef = db.collection("users").document(uid)
        val path = userRef.path
        return try {
            val today = utcDayKey()
            val nowMs = System.currentTimeMillis()
            val threadSnap = db.collection("directThreads").document(cleanThreadId).get().await()
            val thread = threadSnap.toObject(DirectThread::class.java)
                ?: return Result.success(
                    DmStreakRewardOutcome(cleanThreadId, streakDays, false, false)
                )
            if (thread.isGroup ||
                thread.voxOfficial ||
                thread.companyOwnerId.isNotBlank() ||
                uid !in thread.participantIds ||
                thread.hasAnyBlock() ||
                thread.talkStreakLastMutualDay != today ||
                thread.talkStreakCount < 7 ||
                (thread.talkStreakCount % 7) != 0
            ) {
                return Result.success(
                    DmStreakRewardOutcome(cleanThreadId, thread.talkStreakCount, false, false)
                )
            }

            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                return Result.success(
                    DmStreakRewardOutcome(cleanThreadId, thread.talkStreakCount, false, false)
                )
            }
            val designatedThreadId = userSnap.getString("dmStreakRewardThreadId").orEmpty().trim()
            if (designatedThreadId.isNotBlank() && designatedThreadId != cleanThreadId) {
                // Strictly block earning reward points from multiple DMs
                return Result.success(
                    DmStreakRewardOutcome(
                        threadId = cleanThreadId,
                        streakDays = thread.talkStreakCount,
                        awardedHalfPoint = false,
                        convertedToFullPoint = false,
                        blockedByOtherRewardDm = true
                    )
                )
            }
            val lastRewardDay = userSnap.getString("lastDmStreakRewardDayKey").orEmpty()
            val lastRewardMs = (userSnap.get("lastDmStreakRewardMillis") as? Number)?.toLong() ?: 0L
            val cooldownMs = 6L * 24L * 60L * 60L * 1000L
            if (lastRewardDay == today || (lastRewardMs > 0L && (nowMs - lastRewardMs) < cooldownMs)) {
                return Result.success(
                    DmStreakRewardOutcome(cleanThreadId, thread.talkStreakCount, false, false)
                )
            }

            val oldHalf = (userSnap.get("halfPointsBalance") as? Number)?.toInt()?.coerceIn(0, 1) ?: 0
            var convertedToFull = false
            val userUpdates = mutableMapOf<String, Any>(
                "dmStreakRewardThreadId" to cleanThreadId,
                "lastDmStreakRewardDayKey" to today,
                "lastDmStreakRewardMillis" to nowMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (oldHalf == 0) {
                userUpdates["halfPointsBalance"] = 1
            } else {
                userUpdates["halfPointsBalance"] = 0
                userUpdates["pointsBalance"] = FieldValue.increment(1L)
                convertedToFull = true
            }
            val safeBuyerName = buyerName.trim().ifBlank { "Member" }.take(40)
            val txRef = db.collection("pointTransactions").document()
            val batch = db.batch()
            batch.update(userRef, userUpdates)
            batch.set(
                txRef,
                mapOf(
                    "type" to PointTransactionType.DM_STREAK_BONUS.name,
                    "buyerId" to uid,
                    "buyerName" to safeBuyerName,
                    "creatorId" to "",
                    "creatorName" to "",
                    "postId" to cleanThreadId,
                    "pointsDelta" to if (convertedToFull) 1L else 0L,
                    "grossCents" to 0L,
                    "creatorShareCents" to 0L,
                    "platformShareCents" to 0L,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(
                DmStreakRewardOutcome(
                    threadId = cleanThreadId,
                    streakDays = thread.talkStreakCount,
                    awardedHalfPoint = true,
                    convertedToFullPoint = convertedToFull
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Designates which single 1:1 DM thread earns DM Talk Streak reward points for the user.
     * Cannot be switched during the 6-day cooldown after earning a DM streak reward.
     */
    suspend fun setDmStreakRewardThread(threadId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanThreadId = threadId.trim()
        require(cleanThreadId.isNotBlank()) { "Choose a valid 1:1 DM thread." }
        val userRef = db.collection("users").document(uid)
        val path = userRef.path
        return try {
            val threadSnap = db.collection("directThreads").document(cleanThreadId).get().await()
            val thread = threadSnap.toObject(DirectThread::class.java)
                ?: return Result.failure(IllegalStateException("DM thread not found."))
            require(!thread.isGroup && !thread.voxOfficial && thread.companyOwnerId.isBlank() && uid in thread.participantIds) {
                "Only 1:1 private DM threads can earn DM streak reward points."
            }
            val userSnap = userRef.get().await()
            val currentThreadId = userSnap.getString("dmStreakRewardThreadId").orEmpty().trim()
            if (currentThreadId == cleanThreadId) return Result.success(Unit)
            val lastRewardMs = (userSnap.get("lastDmStreakRewardMillis") as? Number)?.toLong() ?: 0L
            val cooldownMs = 6L * 24L * 60L * 60L * 1000L
            val nowMs = System.currentTimeMillis()
            if (currentThreadId.isNotBlank() && lastRewardMs > 0L && (nowMs - lastRewardMs) < cooldownMs) {
                val daysLeft = (((cooldownMs - (nowMs - lastRewardMs)) + 86_399_999L) / 86_400_000L).coerceAtLeast(1L)
                return Result.failure(
                    IllegalStateException("You can only earn DM streak points from 1 DM at a time. Wait $daysLeft more day(s) before changing your reward DM.")
                )
            }
            userRef.update(
                mapOf(
                    "dmStreakRewardThreadId" to cleanThreadId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- 24-HOUR SPOTLIGHT FRAME (5 POINTS -> GLOWING NEON AVATAR BORDER IN DISCOVER & CHATS) ---

    suspend fun purchaseSpotlightFrame(
        color: SpotlightFrameColor,
        buyerName: String,
        staffTier: StaffTier
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val freeStaff = staffTier.isStaff()
            if (!freeStaff) {
                val currentPoints = (userSnap.get("pointsBalance") as? Number)?.toLong() ?: 0L
                require(currentPoints >= SpotlightFrameColor.PRICE_POINTS) {
                    "You need 5 points to activate a 24-Hour Glowing Neon Spotlight Frame."
                }
            }
            val untilMs = System.currentTimeMillis() + SpotlightFrameColor.DURATION_MS
            val safeBuyerName = buyerName.trim().ifBlank { "Member" }.take(40)
            val dirRef = db.collection("userDirectory").document(uid)
            val existingDir = dirRef.get().await()

            val batch = db.batch()
            val userPatch = mutableMapOf<String, Any>(
                "spotlightFrameUntilMillis" to untilMs,
                "spotlightFrameColorHex" to color.primaryHex,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!freeStaff) {
                userPatch["pointsBalance"] = FieldValue.increment(-SpotlightFrameColor.PRICE_POINTS)
            }
            batch.update(userRef, userPatch)
            if (existingDir.exists()) {
                batch.update(
                    dirRef,
                    mapOf(
                        "spotlightFrameUntilMillis" to untilMs,
                        "spotlightFrameColorHex" to color.primaryHex,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                val safeHandle = (userSnap.getString("handle") ?: "vox_user").take(30)
                val safeColor = userSnap.getString("avatarColorHex") ?: "#1E6BFF"
                batch.set(
                    dirRef,
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeBuyerName,
                        "handle" to safeHandle,
                        "avatarColorHex" to safeColor,
                        "staffTier" to staffTier.name,
                        "spotlightFrameUntilMillis" to untilMs,
                        "spotlightFrameColorHex" to color.primaryHex,
                        "referralCode" to generateReferralCode(uid),
                        "online" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (!freeStaff) {
                val txRef = db.collection("pointTransactions").document()
                batch.set(
                    txRef,
                    mapOf(
                        "type" to PointTransactionType.BUY_SPOTLIGHT_FRAME.name,
                        "buyerId" to uid,
                        "buyerName" to safeBuyerName,
                        "creatorId" to "",
                        "creatorName" to "",
                        "postId" to "",
                        "pointsDelta" to -SpotlightFrameColor.PRICE_POINTS,
                        "grossCents" to 500L,
                        "creatorShareCents" to 0L,
                        "platformShareCents" to 500L,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            if (staffTier == StaffTier.SUPPORT) {
                logSupportSelfPerkUsage(
                    staffName = safeBuyerName,
                    perkType = AppPerkType.SPOTLIGHT_FRAME_24H,
                    detail = "${color.label} Spotlight Frame (24h · Free Staff Perk)"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- READ-ONLY "GIFT RECEIVED" DM RELAY FROM VOX ---

    private suspend fun sendGiftReceivedDmRelay(
        recipientUserId: String,
        recipientName: String,
        giftName: String,
        senderName: String,
        recipientColorHex: String = "#14B8A6"
    ) {
        val uid = auth.currentUser?.uid ?: return
        val cleanRecipientUid = recipientUserId.trim()
        if (cleanRecipientUid.isBlank() || cleanRecipientUid == uid) return

        val safeRecipientName = recipientName.trim().ifBlank { "Member" }.take(40)
        val safeRecipientColor = if (recipientColorHex.matches(Regex("^#[0-9A-Fa-f]{6}$"))) {
            recipientColorHex
        } else {
            "#14B8A6"
        }
        val cleanGiftName = giftName.trim().ifBlank { "a gift" }.take(120)
        val cleanSenderName = senderName.trim().ifBlank { "a VOX member" }.take(40)
        val dateTimeStamp = java.text.SimpleDateFormat("MMM d, yyyy 'at' h:mm a", java.util.Locale.getDefault())
            .format(java.util.Date())
        val messageText = "VOX: You have received $cleanGiftName from $cleanSenderName.\n$dateTimeStamp".take(300)
        val previewText = "VOX: You have received $cleanGiftName from $cleanSenderName. · $dateTimeStamp".take(300)

        val threadId = DirectThread.giftReceivedThreadId(cleanRecipientUid)
        val participants = listOf(DirectThread.VOX_OFFICIAL_SENDER_ID, cleanRecipientUid)
        val threadRef = db.collection("directThreads").document(threadId)

        try {
            var updatedExisting = false
            try {
                threadRef.update(
                    mapOf(
                        "lastMessageText" to previewText,
                        "lastMessageSenderId" to DirectThread.VOX_OFFICIAL_SENDER_ID,
                        "unreadByUserIds" to listOf(cleanRecipientUid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                updatedExisting = true
            } catch (e: FirebaseFirestoreException) {
                if (e.code != FirebaseFirestoreException.Code.NOT_FOUND) {
                    throw e
                }
            }

            if (!updatedExisting) {
                threadRef.set(
                    mapOf(
                        "participantIds" to participants,
                        "isGroup" to false,
                        "voxOfficial" to true,
                        "userAId" to DirectThread.VOX_OFFICIAL_SENDER_ID,
                        "userAName" to DirectThread.GIFT_RECEIVED_TITLE,
                        "userAColorHex" to "#F59E0B",
                        "userATier" to StaffTier.USER.name,
                        "userBId" to cleanRecipientUid,
                        "userBName" to safeRecipientName,
                        "userBColorHex" to safeRecipientColor,
                        "userBTier" to StaffTier.USER.name,
                        "lastMessageText" to previewText,
                        "lastMessageSenderId" to DirectThread.VOX_OFFICIAL_SENDER_ID,
                        "unreadByUserIds" to listOf(cleanRecipientUid),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            threadRef.collection("messages").document().set(
                mapOf(
                    "threadId" to threadId,
                    "participantIds" to participants,
                    "senderId" to uid,
                    "senderName" to "VOX",
                    "senderTier" to StaffTier.USER.name,
                    "text" to messageText,
                    "messageType" to DirectMessage.TYPE_TEXT,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "directThreads/$threadId")
        }
    }

    // --- GIFTED 1-MONTH VOX PRO PASS (POINTS STORE: 15 POINTS -> FRIEND OR ROOM HOST) ---

    suspend fun giftProPassToUser(
        targetUserId: String,
        targetName: String,
        senderName: String,
        giftNote: String = ""
    ): Result<String> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanTargetUid = targetUserId.trim()
        if (cleanTargetUid.isBlank() || cleanTargetUid == uid) {
            return Result.failure(IllegalArgumentException("Choose a friend or room host to gift a 1-Month VOX Pro Pass."))
        }
        val path = "users/$cleanTargetUid"
        return try {
            val senderRef = db.collection("users").document(uid)
            val senderSnap = senderRef.get().await()
            val senderPoints = (senderSnap.get("pointsBalance") as? Number)?.toLong() ?: 0L
            require(senderPoints >= UserProfile.PRO_GIFT_POINTS) {
                "You need ${UserProfile.PRO_GIFT_POINTS} points to gift a 1-Month VOX Pro Pass."
            }

            val recipientDirRef = db.collection("userDirectory").document(cleanTargetUid)
            val recipientDirSnap = recipientDirRef.get().await()
            if (!recipientDirSnap.exists()) {
                return Result.failure(IllegalStateException("Recipient account could not be found."))
            }
            val recipientEntry = recipientDirSnap.toObject(DirectoryEntry::class.java)
            val safeTargetName = targetName.trim()
                .ifBlank { recipientEntry?.effectiveDisplayName().orEmpty() }
                .ifBlank { "Member" }
                .take(40)
            val safeSenderName = senderName.trim().ifBlank { "Member" }.take(40)
            val nowMs = System.currentTimeMillis()

            if (recipientEntry != null) {
                if (recipientEntry.proLifetime) {
                    return Result.failure(IllegalStateException("$safeTargetName already has Lifetime VOX Pro!"))
                }
                val currentTier = recipientEntry.effectiveProTier(nowMs)
                if (currentTier == ProTier.VIP_PRO || currentTier == ProTier.BUSINESS) {
                    return Result.failure(
                        IllegalStateException("$safeTargetName already has ${currentTier.label} membership!")
                    )
                }
            }

            val existingExp = recipientEntry?.proExpiresAtMillis ?: 0L
            val baseExp = if (existingExp > nowMs) existingExp else nowMs
            val newExpiresAtMillis = baseExp + UserProfile.PRO_DURATION_MILLIS
            val safeNote = giftNote.trim().take(110).ifBlank { "GIFT_PRO_30D" }

            val recipientUserRef = db.collection("users").document(cleanTargetUid)
            val txRef = db.collection("pointTransactions").document()

            val batch = db.batch()
            batch.update(
                senderRef,
                mapOf(
                    "pointsBalance" to FieldValue.increment(-UserProfile.PRO_GIFT_POINTS),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                recipientUserRef,
                mapOf(
                    "proMember" to true,
                    "proTier" to ProTier.PRO.name,
                    "proExpiresAtMillis" to newExpiresAtMillis,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                recipientDirRef,
                mapOf(
                    "proMember" to true,
                    "proTier" to ProTier.PRO.name,
                    "proExpiresAtMillis" to newExpiresAtMillis,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                txRef,
                mapOf(
                    "type" to PointTransactionType.GIFT_PRO_PASS.name,
                    "buyerId" to uid,
                    "buyerName" to safeSenderName,
                    "creatorId" to cleanTargetUid,
                    "creatorName" to safeTargetName,
                    "postId" to safeNote,
                    "pointsDelta" to -UserProfile.PRO_GIFT_POINTS,
                    "grossCents" to 1500L,
                    "creatorShareCents" to 0L,
                    "platformShareCents" to 1500L,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            sendGiftReceivedDmRelay(
                recipientUserId = cleanTargetUid,
                recipientName = safeTargetName,
                giftName = "1-Month VOX Pro Pass",
                senderName = safeSenderName,
                recipientColorHex = recipientEntry?.avatarColorHex.orEmpty().ifBlank { "#14B8A6" }
            )
            Result.success(safeTargetName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun purchaseOrGiftMinutePack(
        pack: MinutePackType,
        buyerName: String,
        staffTier: StaffTier = StaffTier.USER,
        recipientUserId: String? = null,
        recipientName: String? = null,
        playOrderId: String = "",
        playProductId: String = ""
    ): Result<String> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanRecipientUid = recipientUserId?.trim().orEmpty()
        val isGift = cleanRecipientUid.isNotBlank() && cleanRecipientUid != uid
        val targetUid = if (isGift) cleanRecipientUid else uid
        val path = "users/$targetUid"
        return try {
            val isPlayPurchase = playOrderId.isNotBlank()
            val isStaffFree = !isPlayPurchase && staffTier.isStaff()
            val senderRef = db.collection("users").document(uid)
            val senderSnap = senderRef.get().await()
            val senderPoints = (senderSnap.get("pointsBalance") as? Number)?.toLong() ?: 0L
            if (!isPlayPurchase && !isStaffFree) {
                require(senderPoints >= pack.pointsCost) {
                    "You need ${pack.pointsCost} VOX Points (${pack.priceLabel}) for ${pack.title}."
                }
            }

            val safeBuyerName = buyerName.trim().ifBlank { "Member" }.take(40)
            val targetDirRef = db.collection("userDirectory").document(targetUid)
            val targetDirSnap = targetDirRef.get().await()
            val targetDirEntry = targetDirSnap.toObject(DirectoryEntry::class.java)
            val safeTargetName = if (isGift) {
                recipientName.orEmpty().trim()
                    .ifBlank { targetDirEntry?.effectiveDisplayName().orEmpty() }
                    .ifBlank { "Member" }
                    .take(40)
            } else {
                safeBuyerName
            }

            val nowMs = System.currentTimeMillis()
            val baseColorUntil = if (isGift) {
                maxOf(nowMs, targetDirEntry?.tempNameColorUntilMillis ?: 0L)
            } else {
                val curColor = (senderSnap.get("tempNameColorUntilMillis") as? Number)?.toLong() ?: 0L
                maxOf(nowMs, curColor)
            }
            val baseVipUntil = if (isGift) {
                maxOf(nowMs, targetDirEntry?.tempVipBadgeUntilMillis ?: 0L)
            } else {
                val curVip = (senderSnap.get("tempVipBadgeUntilMillis") as? Number)?.toLong() ?: 0L
                maxOf(nowMs, curVip)
            }
            val nextColorUntil = if (pack.includesCustomNameColorWeek) {
                baseColorUntil + MinutePackType.BONUS_PERK_DURATION_MS
            } else null
            val nextVipUntil = if (pack.includesVipBadgeWeek) {
                baseVipUntil + MinutePackType.BONUS_PERK_DURATION_MS
            } else null

            val batch = db.batch()
            val targetUserRef = db.collection("users").document(targetUid)

            if (!isGift) {
                val selfUpdates = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (isPlayPurchase) {
                    selfUpdates["totalSpentCents"] = FieldValue.increment(pack.priceCents)
                } else if (!isStaffFree) {
                    selfUpdates["pointsBalance"] = FieldValue.increment(-pack.pointsCost)
                }
                if (pack.bonusPttSeconds > 0L) {
                    selfUpdates["bonusPttSeconds"] = FieldValue.increment(pack.bonusPttSeconds)
                }
                if (pack.bonusVoiceSeconds > 0L) {
                    selfUpdates["bonusVoiceSeconds"] = FieldValue.increment(pack.bonusVoiceSeconds)
                }
                if (nextColorUntil != null) {
                    selfUpdates["tempNameColorUntilMillis"] = nextColorUntil
                }
                if (nextVipUntil != null) {
                    selfUpdates["tempVipBadgeUntilMillis"] = nextVipUntil
                }
                batch.update(senderRef, selfUpdates)
            } else {
                // Gift: charge buyer (unless staff free) and credit recipient atomically
                if (isPlayPurchase) {
                    batch.update(
                        senderRef,
                        mapOf(
                            "totalSpentCents" to FieldValue.increment(pack.priceCents),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else if (!isStaffFree) {
                    batch.update(
                        senderRef,
                        mapOf(
                            "pointsBalance" to FieldValue.increment(-pack.pointsCost),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                val recipientUpdates = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (pack.bonusPttSeconds > 0L) {
                    recipientUpdates["bonusPttSeconds"] = FieldValue.increment(pack.bonusPttSeconds)
                }
                if (pack.bonusVoiceSeconds > 0L) {
                    recipientUpdates["bonusVoiceSeconds"] = FieldValue.increment(pack.bonusVoiceSeconds)
                }
                if (nextColorUntil != null) {
                    recipientUpdates["tempNameColorUntilMillis"] = nextColorUntil
                }
                if (nextVipUntil != null) {
                    recipientUpdates["tempVipBadgeUntilMillis"] = nextVipUntil
                }
                batch.update(targetUserRef, recipientUpdates)
            }

            if (targetDirSnap.exists() && (nextColorUntil != null || nextVipUntil != null)) {
                val dirUpdates = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (nextColorUntil != null) dirUpdates["tempNameColorUntilMillis"] = nextColorUntil
                if (nextVipUntil != null) dirUpdates["tempVipBadgeUntilMillis"] = nextVipUntil
                batch.update(targetDirRef, dirUpdates)
            }

            val txPointsDelta = when {
                isPlayPurchase -> 0L
                isStaffFree -> 0L
                else -> -pack.pointsCost
            }
            val txGrossCents = if (isStaffFree) 0L else pack.priceCents
            val txRef = db.collection("pointTransactions").document()
            val txData = mutableMapOf<String, Any>(
                "type" to pack.transactionType(isGift).name,
                "buyerId" to uid,
                "buyerName" to safeBuyerName,
                "creatorId" to if (isGift) targetUid else "",
                "creatorName" to if (isGift) safeTargetName else "",
                "postId" to pack.name,
                "pointsDelta" to txPointsDelta,
                "grossCents" to txGrossCents,
                "creatorShareCents" to 0L,
                "platformShareCents" to txGrossCents,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (playOrderId.isNotBlank()) {
                txData["playOrderId"] = playOrderId.take(128)
            }
            if (playProductId.isNotBlank()) {
                txData["playProductId"] = playProductId.take(128)
            }
            batch.set(txRef, txData)
            batch.commit().await()
            if (isGift) {
                sendGiftReceivedDmRelay(
                    recipientUserId = targetUid,
                    recipientName = safeTargetName,
                    giftName = pack.title,
                    senderName = safeBuyerName,
                    recipientColorHex = targetDirEntry?.avatarColorHex.orEmpty().ifBlank { "#14B8A6" }
                )
            }
            Result.success(safeTargetName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Admin / Support action: take an accidental user-to-user gift away from the recipient
     * and return it back to the original gifter (either refunding spent VOX Points or
     * transferring the Pro Pass / Minute Pack directly to the original gifter).
     */
    suspend fun reverseUserGiftToSender(
        tx: PointTransaction,
        returnMode: GiftReturnMode,
        reason: String,
        adminName: String,
        adminTier: StaffTier
    ): Result<String> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!adminTier.isStaff()) {
            return Result.failure(IllegalStateException("Only App Admins and Support Staff can reverse user gifts."))
        }
        if (tx.id.isBlank() || !tx.isUserGift()) {
            return Result.failure(IllegalArgumentException("This transaction is not a user-to-user gift."))
        }
        val recipientUid = tx.creatorId.trim()
        val senderUid = tx.buyerId.trim()
        val txRef = db.collection("pointTransactions").document(tx.id)
        val path = txRef.path
        return try {
            val freshTxSnap = txRef.get().await()
            require(freshTxSnap.exists()) { "Gift transaction was not found." }
            require(freshTxSnap.getBoolean("refunded") != true) {
                "This gift has already been returned to the sender."
            }

            if (adminTier == StaffTier.SUPPORT && (senderUid == uid || recipientUid == uid)) {
                return Result.failure(
                    IllegalStateException("Only App Admins can return gifts involving your own staff account.")
                )
            }

            val recipientUserRef = db.collection("users").document(recipientUid)
            val recipientDirRef = db.collection("userDirectory").document(recipientUid)
            val senderUserRef = db.collection("users").document(senderUid)
            val senderDirRef = db.collection("userDirectory").document(senderUid)

            val recipientUserSnap = recipientUserRef.get().await()
            val recipientDirSnap = recipientDirRef.get().await()
            val senderUserSnap = senderUserRef.get().await()
            val senderDirSnap = senderDirRef.get().await()

            require(senderUserSnap.exists()) { "Original gifter's account was not found." }

            val nowMs = System.currentTimeMillis()
            val safeAdminName = adminName.trim().ifBlank { adminTier.label }.take(40)
            val safeSenderName = senderUserSnap.getString("displayName")?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: tx.buyerName.ifBlank { "Member" }.take(40)
            val safeRecipientName = recipientUserSnap.getString("displayName")?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: tx.creatorName.ifBlank { "Member" }.take(40)

            val recipientUserUpdates = mutableMapOf<String, Any>()
            val recipientDirUpdates = mutableMapOf<String, Any>()
            val senderUserUpdates = mutableMapOf<String, Any>()
            val senderDirUpdates = mutableMapOf<String, Any>()

            val giftType = tx.typeEnum()
            val effectiveMode = if (returnMode == GiftReturnMode.REFUND_POINTS && tx.canRefundPointsToSender()) {
                GiftReturnMode.REFUND_POINTS
            } else {
                GiftReturnMode.TRANSFER_GIFT_TO_SENDER
            }

            // 1. Take gift away from the unintended recipient
            when (giftType) {
                PointTransactionType.GIFT_PRO_PASS -> {
                    if (recipientUserSnap.exists()) {
                        val recLifetime = recipientUserSnap.getBoolean("proLifetime") == true
                        val recTier = recipientUserSnap.getString("proTier").orEmpty().ifBlank { ProTier.FREE.name }
                        val recExpiry = (recipientUserSnap.get("proExpiresAtMillis") as? Number)?.toLong() ?: 0L
                        if (!recLifetime && (recTier == ProTier.FREE.name || recTier == ProTier.PRO.name)) {
                            val reducedExp = (recExpiry - UserProfile.PRO_DURATION_MILLIS).coerceAtLeast(0L)
                            val stillActive = reducedExp > nowMs
                            val nextTier = if (stillActive) ProTier.PRO.name else ProTier.FREE.name
                            val nextExp = if (stillActive) reducedExp else 0L
                            recipientUserUpdates["proMember"] = stillActive
                            recipientUserUpdates["proTier"] = nextTier
                            recipientUserUpdates["proExpiresAtMillis"] = nextExp
                            if (recipientDirSnap.exists()) {
                                recipientDirUpdates["proMember"] = stillActive
                                recipientDirUpdates["proTier"] = nextTier
                                recipientDirUpdates["proExpiresAtMillis"] = nextExp
                            }
                        }
                    }
                }
                PointTransactionType.GIFT_PTT_MINUTES,
                PointTransactionType.GIFT_VOICE_MINUTES -> {
                    val pack = MinutePackType.fromRaw(tx.postId)
                        ?: if (giftType == PointTransactionType.GIFT_PTT_MINUTES) {
                            MinutePackType.PTT_100
                        } else {
                            MinutePackType.VOICE_100
                        }
                    if (recipientUserSnap.exists()) {
                        if (pack.bonusPttSeconds > 0L) {
                            val curPtt = (recipientUserSnap.get("bonusPttSeconds") as? Number)?.toLong() ?: 0L
                            recipientUserUpdates["bonusPttSeconds"] = (curPtt - pack.bonusPttSeconds).coerceAtLeast(0L)
                        }
                        if (pack.bonusVoiceSeconds > 0L) {
                            val curVoice = (recipientUserSnap.get("bonusVoiceSeconds") as? Number)?.toLong() ?: 0L
                            recipientUserUpdates["bonusVoiceSeconds"] = (curVoice - pack.bonusVoiceSeconds).coerceAtLeast(0L)
                        }
                        if (pack.includesCustomNameColorWeek) {
                            val curColor = (recipientUserSnap.get("tempNameColorUntilMillis") as? Number)?.toLong() ?: 0L
                            val nextColor = (curColor - MinutePackType.BONUS_PERK_DURATION_MS).let { if (it <= nowMs) 0L else it }
                            recipientUserUpdates["tempNameColorUntilMillis"] = nextColor
                            if (recipientDirSnap.exists()) {
                                recipientDirUpdates["tempNameColorUntilMillis"] = nextColor
                            }
                        }
                        if (pack.includesVipBadgeWeek) {
                            val curVip = (recipientUserSnap.get("tempVipBadgeUntilMillis") as? Number)?.toLong() ?: 0L
                            val nextVip = (curVip - MinutePackType.BONUS_PERK_DURATION_MS).let { if (it <= nowMs) 0L else it }
                            recipientUserUpdates["tempVipBadgeUntilMillis"] = nextVip
                            if (recipientDirSnap.exists()) {
                                recipientDirUpdates["tempVipBadgeUntilMillis"] = nextVip
                            }
                        }
                    }
                }
                else -> Unit
            }

            // 2. Give gift (or spent VOX Points) back to the original gifter
            val returnSummary: String = if (effectiveMode == GiftReturnMode.REFUND_POINTS) {
                val refundPts = tx.spentPointsAmount()
                senderUserUpdates["pointsBalance"] = FieldValue.increment(refundPts)
                "+$refundPts VOX Points returned to $safeSenderName"
            } else {
                when (giftType) {
                    PointTransactionType.GIFT_PRO_PASS -> {
                        val senderLifetime = senderUserSnap.getBoolean("proLifetime") == true
                        if (!senderLifetime) {
                            val senderTier = senderUserSnap.getString("proTier").orEmpty().ifBlank { ProTier.FREE.name }
                            val senderExp = (senderUserSnap.get("proExpiresAtMillis") as? Number)?.toLong() ?: 0L
                            val nextExp = maxOf(nowMs, senderExp) + UserProfile.PRO_DURATION_MILLIS
                            val nextTier = if (senderExp > nowMs && (senderTier == ProTier.VIP_PRO.name || senderTier == ProTier.BUSINESS.name)) {
                                senderTier
                            } else {
                                ProTier.PRO.name
                            }
                            senderUserUpdates["proMember"] = true
                            senderUserUpdates["proTier"] = nextTier
                            senderUserUpdates["proExpiresAtMillis"] = nextExp
                            if (senderDirSnap.exists()) {
                                senderDirUpdates["proMember"] = true
                                senderDirUpdates["proTier"] = nextTier
                                senderDirUpdates["proExpiresAtMillis"] = nextExp
                            }
                        }
                        "1-Month VOX Pro Pass transferred to $safeSenderName"
                    }
                    PointTransactionType.GIFT_PTT_MINUTES,
                    PointTransactionType.GIFT_VOICE_MINUTES -> {
                        val pack = MinutePackType.fromRaw(tx.postId)
                            ?: if (giftType == PointTransactionType.GIFT_PTT_MINUTES) {
                                MinutePackType.PTT_100
                            } else {
                                MinutePackType.VOICE_100
                            }
                        if (pack.bonusPttSeconds > 0L) {
                            senderUserUpdates["bonusPttSeconds"] = FieldValue.increment(pack.bonusPttSeconds)
                        }
                        if (pack.bonusVoiceSeconds > 0L) {
                            senderUserUpdates["bonusVoiceSeconds"] = FieldValue.increment(pack.bonusVoiceSeconds)
                        }
                        if (pack.includesCustomNameColorWeek) {
                            val curColor = (senderUserSnap.get("tempNameColorUntilMillis") as? Number)?.toLong() ?: 0L
                            val nextColor = maxOf(nowMs, curColor) + MinutePackType.BONUS_PERK_DURATION_MS
                            senderUserUpdates["tempNameColorUntilMillis"] = nextColor
                            if (senderDirSnap.exists()) {
                                senderDirUpdates["tempNameColorUntilMillis"] = nextColor
                            }
                        }
                        if (pack.includesVipBadgeWeek) {
                            val curVip = (senderUserSnap.get("tempVipBadgeUntilMillis") as? Number)?.toLong() ?: 0L
                            val nextVip = maxOf(nowMs, curVip) + MinutePackType.BONUS_PERK_DURATION_MS
                            senderUserUpdates["tempVipBadgeUntilMillis"] = nextVip
                            if (senderDirSnap.exists()) {
                                senderDirUpdates["tempVipBadgeUntilMillis"] = nextVip
                            }
                        }
                        "${pack.title} transferred to $safeSenderName"
                    }
                    else -> "Gift returned to $safeSenderName"
                }
            }

            val cleanReason = reason.trim().ifBlank { "Accidental gift sent to wrong user" }
            val fullRefundReason = "Gift returned to $safeSenderName ($returnSummary): $cleanReason".take(240)

            val batch = db.batch()
            if (recipientUserUpdates.isNotEmpty()) {
                recipientUserUpdates["updatedAt"] = FieldValue.serverTimestamp()
                batch.update(recipientUserRef, recipientUserUpdates)
            }
            if (recipientDirUpdates.isNotEmpty()) {
                recipientDirUpdates["updatedAt"] = FieldValue.serverTimestamp()
                batch.update(recipientDirRef, recipientDirUpdates)
            }
            if (senderUserUpdates.isNotEmpty()) {
                senderUserUpdates["updatedAt"] = FieldValue.serverTimestamp()
                batch.update(senderUserRef, senderUserUpdates)
            }
            if (senderDirUpdates.isNotEmpty()) {
                senderDirUpdates["updatedAt"] = FieldValue.serverTimestamp()
                batch.update(senderDirRef, senderDirUpdates)
            }
            batch.update(
                txRef,
                mapOf(
                    "refunded" to true,
                    "refundedAtMillis" to nowMs,
                    "refundedById" to uid,
                    "refundedByName" to safeAdminName,
                    "refundReason" to fullRefundReason
                )
            )
            batch.commit().await()

            recordStaffActionLog(
                category = StaffAuditCategory.PERK_TIER,
                actionType = "GIFT_REVERSED",
                actionLabel = "Returned ${tx.giftItemTitle()} to $safeSenderName".take(80),
                actorId = uid,
                actorName = safeAdminName,
                actorTier = adminTier,
                targetUserId = recipientUid,
                targetName = safeRecipientName,
                durationLabel = if (effectiveMode == GiftReturnMode.REFUND_POINTS) {
                    "+${tx.spentPointsAmount()} pts"
                } else {
                    "Transferred"
                },
                reason = "Removed from $safeRecipientName → $returnSummary ($cleanReason)".take(300)
            )

            Result.success("Removed ${tx.giftItemTitle()} from $safeRecipientName — $returnSummary.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- DAILY LOGIN STREAK (+0.5 PT FOR FREE USERS AFTER 7-DAY STREAK) ---

    data class DailyLoginStreakOutcome(
        val streakDays: Int,
        val awardedHalfPoint: Boolean,
        val convertedToFullPoint: Boolean
    )

    suspend fun recordDailyLoginStreak(
        buyerName: String,
        staffTier: StaffTier
    ): Result<DailyLoginStreakOutcome?> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val userRef = db.collection("users").document(uid)
        val path = userRef.path
        return try {
            val snap = userRef.get().await()
            if (!snap.exists()) return Result.success(null)
            val today = utcDayKey()
            val yesterday = utcYesterdayKey()
            val lastLoginDay = snap.getString("lastLoginDayKey").orEmpty()
            if (lastLoginDay == today) {
                return Result.success(null)
            }
            val oldStreak = (snap.get("loginStreakDays") as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
            val nextStreak = if (lastLoginDay == yesterday) oldStreak + 1 else 1
            val proMember = snap.getBoolean("proMember") == true
            val proExpiry = (snap.get("proExpiresAtMillis") as? Number)?.toLong() ?: 0L
            val isProUser = proMember && proExpiry > System.currentTimeMillis()
            val isFreeMember = !isProUser && staffTier == StaffTier.USER
            val lastRewardDay = snap.getString("lastStreakRewardDayKey").orEmpty()
            val shouldAwardHalfPoint = isFreeMember &&
                nextStreak >= 7 &&
                (nextStreak % 7 == 0) &&
                lastRewardDay != today

            val oldHalf = (snap.get("halfPointsBalance") as? Number)?.toInt()?.coerceIn(0, 1) ?: 0
            val update = mutableMapOf<String, Any>(
                "loginStreakDays" to nextStreak,
                "lastLoginDayKey" to today,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            var convertedToFull = false
            val batch = db.batch()
            if (shouldAwardHalfPoint) {
                update["lastStreakRewardDayKey"] = today
                if (oldHalf == 0) {
                    update["halfPointsBalance"] = 1
                } else {
                    update["halfPointsBalance"] = 0
                    update["pointsBalance"] = FieldValue.increment(1L)
                    convertedToFull = true
                }
                val safeBuyerName = buyerName.trim().ifBlank { "Member" }.take(40)
                val txRef = db.collection("pointTransactions").document()
                batch.set(
                    txRef,
                    mapOf(
                        "type" to PointTransactionType.DAILY_STREAK_BONUS.name,
                        "buyerId" to uid,
                        "buyerName" to safeBuyerName,
                        "creatorId" to "",
                        "creatorName" to "",
                        "postId" to "",
                        "pointsDelta" to if (convertedToFull) 1L else 0L,
                        "grossCents" to 0L,
                        "creatorShareCents" to 0L,
                        "platformShareCents" to 0L,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(userRef, update)
            batch.commit().await()
            Result.success(
                DailyLoginStreakOutcome(
                    streakDays = nextStreak,
                    awardedHalfPoint = shouldAwardHalfPoint,
                    convertedToFullPoint = convertedToFull
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- INVITE-A-FRIEND REWARDS (+1 PT EACH, 3 PTS MAX FOR INVITER; 10 INVITES = 2D VOX PRO; 25 INVITES = 7D VOX PRO) ---

    data class ReferralBonusAwarded(
        val inviterName: String,
        val bonusPointsEach: Int = 1,
        val inviterReceivedPoint: Boolean = true
    )

    data class ReferralRedeemResult(
        val inviterName: String,
        val awardedNow: Boolean,
        val inviterReceivedPoint: Boolean
    )

    data class ReferralProMilestoneResult(
        val milestoneCount: Int,
        val proDaysGranted: Int,
        val alreadyLifetime: Boolean = false
    )

    private suspend fun tryCreditInviterReferralPoint(
        inviteeUid: String,
        inviterId: String
    ): Boolean {
        return try {
            val creditBatch = db.batch()
            creditBatch.update(
                db.collection("referrals").document(inviteeUid),
                mapOf(
                    "inviterPointCredited" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            creditBatch.update(
                db.collection("users").document(inviterId),
                mapOf(
                    "pointsBalance" to FieldValue.increment(ReferralRecord.POINTS_PER_INVITE),
                    "referralEarnedPoints" to FieldValue.increment(ReferralRecord.POINTS_PER_INVITE),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            creditBatch.commit().await()
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Expected when the inviter has already reached the 3-point max from invites.
            false
        }
    }

    suspend fun ensureMyReferralCode(): Result<String> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val code = generateReferralCode(uid)
        val userRef = db.collection("users").document(uid)
        return try {
            val snap = userRef.get().await()
            if (snap.exists() && snap.getString("referralCode").isNullOrBlank()) {
                userRef.update(
                    mapOf(
                        "referralCode" to code,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val dirRef = db.collection("userDirectory").document(uid)
            val dirSnap = dirRef.get().await()
            if (dirSnap.exists() && dirSnap.getString("referralCode").isNullOrBlank()) {
                dirRef.update(
                    mapOf(
                        "referralCode" to code,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(snap.getString("referralCode").orEmpty().ifBlank { code })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    fun observeMyIncomingReferral(userId: String): Flow<ReferralRecord?> {
        if (userId.isBlank()) return flowOf(null)
        return db.collection("referrals").document(userId)
            .snapshots()
            .map { snap -> snap.safeToObject(ReferralRecord::class.java) }
            .catch { e ->
                if (e is CancellationException) throw e
                emit(null)
            }
    }

    fun observeMyInvitedReferrals(userId: String): Flow<List<ReferralRecord>> {
        if (userId.isBlank()) return flowOf(emptyList())
        return db.collection("referrals")
            .whereEqualTo("inviterId", userId)
            .snapshots()
            .map { snap ->
                snap.documents
                    .mapNotNull { it.safeToObject(ReferralRecord::class.java) }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                emit(emptyList())
            }
    }

    suspend fun redeemReferralCode(
        codeInput: String,
        myName: String
    ): Result<ReferralRedeemResult> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = currentUser.uid
        val normalized = codeInput.trim().uppercase(java.util.Locale.US)
        val path = "referrals/$uid"
        return try {
            require(Regex("^[A-Z0-9\\-]{4,24}$").matches(normalized)) {
                "Enter a valid invite code (e.g. VOX-A7K9P2)."
            }
            val existingRef = db.collection("referrals").document(uid).get().await()
            require(!existingRef.exists()) {
                "You have already linked an invite code to this account."
            }
            val matches = db.collection("userDirectory")
                .whereEqualTo("referralCode", normalized)
                .limit(2)
                .get()
                .await()
            val inviterDoc = matches.documents.firstOrNull()
                ?: throw IllegalArgumentException("Invite code not found. Double-check the code and try again.")
            val inviterId = inviterDoc.getString("userId").orEmpty().ifBlank { inviterDoc.id }
            require(inviterId != uid) {
                "You cannot use your own invite code."
            }
            val inviterName = inviterDoc.getString("displayName").orEmpty().ifBlank { "Friend" }.take(40)
            val safeMyName = myName.trim().ifBlank { "Member" }.take(40)
            val isVerified = currentUser.isEmailVerified

            val batch = db.batch()
            if (isVerified) {
                val txRef = db.collection("pointTransactions").document()
                batch.set(
                    db.collection("referrals").document(uid),
                    mapOf(
                        "inviteeId" to uid,
                        "inviteeName" to safeMyName,
                        "inviterId" to inviterId,
                        "inviterName" to inviterName,
                        "referralCode" to normalized,
                        "accountVerified" to true,
                        "firstPttSent" to false,
                        "bonusClaimed" to true,
                        "inviterPointCredited" to false,
                        "bonusPointsEach" to ReferralRecord.POINTS_PER_INVITE.toInt(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    db.collection("users").document(uid),
                    mapOf(
                        "referredByUserId" to inviterId,
                        "referralBonusClaimed" to true,
                        "pointsBalance" to FieldValue.increment(ReferralRecord.POINTS_PER_INVITE),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    txRef,
                    mapOf(
                        "type" to PointTransactionType.REFERRAL_BONUS.name,
                        "buyerId" to uid,
                        "buyerName" to safeMyName,
                        "creatorId" to inviterId,
                        "creatorName" to inviterName,
                        "postId" to "",
                        "pointsDelta" to ReferralRecord.POINTS_PER_INVITE,
                        "grossCents" to 0L,
                        "creatorShareCents" to 0L,
                        "platformShareCents" to 0L,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
                val inviterReceived = tryCreditInviterReferralPoint(
                    inviteeUid = uid,
                    inviterId = inviterId
                )
                Result.success(
                    ReferralRedeemResult(
                        inviterName = inviterName,
                        awardedNow = true,
                        inviterReceivedPoint = inviterReceived
                    )
                )
            } else {
                batch.set(
                    db.collection("referrals").document(uid),
                    mapOf(
                        "inviteeId" to uid,
                        "inviteeName" to safeMyName,
                        "inviterId" to inviterId,
                        "inviterName" to inviterName,
                        "referralCode" to normalized,
                        "accountVerified" to false,
                        "firstPttSent" to false,
                        "bonusClaimed" to false,
                        "inviterPointCredited" to false,
                        "bonusPointsEach" to ReferralRecord.POINTS_PER_INVITE.toInt(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    db.collection("users").document(uid),
                    mapOf(
                        "referredByUserId" to inviterId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
                Result.success(
                    ReferralRedeemResult(
                        inviterName = inviterName,
                        awardedNow = false,
                        inviterReceivedPoint = false
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun completeReferralBonusOnFirstPttClip(myName: String): Result<ReferralBonusAwarded?> {
        val currentUser = auth.currentUser
            ?: return Result.success(null)
        val uid = currentUser.uid
        val refDocRef = db.collection("referrals").document(uid)
        val path = refDocRef.path
        return try {
            val snap = refDocRef.get().await()
            if (!snap.exists()) return Result.success(null)
            val record = snap.toObject(ReferralRecord::class.java) ?: return Result.success(null)
            if (record.bonusClaimed) return Result.success(null)

            val isVerified = currentUser.isEmailVerified
            if (!isVerified) {
                if (!record.firstPttSent) {
                    refDocRef.update(
                        mapOf(
                            "firstPttSent" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                return Result.success(null)
            }

            val safeMyName = myName.trim().ifBlank { record.inviteeName.ifBlank { "Member" } }.take(40)
            val txRef = db.collection("pointTransactions").document()
            val batch = db.batch()
            batch.update(
                refDocRef,
                mapOf(
                    "accountVerified" to true,
                    "firstPttSent" to true,
                    "bonusClaimed" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "pointsBalance" to FieldValue.increment(ReferralRecord.POINTS_PER_INVITE),
                    "referralBonusClaimed" to true,
                    "referredByUserId" to record.inviterId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                txRef,
                mapOf(
                    "type" to PointTransactionType.REFERRAL_BONUS.name,
                    "buyerId" to uid,
                    "buyerName" to safeMyName,
                    "creatorId" to record.inviterId,
                    "creatorName" to record.inviterName.ifBlank { "Friend" }.take(40),
                    "postId" to "",
                    "pointsDelta" to ReferralRecord.POINTS_PER_INVITE,
                    "grossCents" to 0L,
                    "creatorShareCents" to 0L,
                    "platformShareCents" to 0L,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            val inviterReceived = tryCreditInviterReferralPoint(
                inviteeUid = uid,
                inviterId = record.inviterId
            )
            Result.success(
                ReferralBonusAwarded(
                    inviterName = record.inviterName.ifBlank { "your friend" },
                    bonusPointsEach = ReferralRecord.POINTS_PER_INVITE.toInt(),
                    inviterReceivedPoint = inviterReceived
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun claimReferralProMilestone(milestoneCount: Int): Result<ReferralProMilestoneResult?> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (milestoneCount != ReferralRecord.MILESTONE_10_COUNT &&
            milestoneCount != ReferralRecord.MILESTONE_25_COUNT
        ) {
            return Result.failure(IllegalArgumentException("No further invite rewards are available after 25 invites."))
        }
        val userRef = db.collection("users").document(uid)
        val dirRef = db.collection("userDirectory").document(uid)
        return try {
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) return Result.success(null)
            val milestoneField = if (milestoneCount == ReferralRecord.MILESTONE_25_COUNT) {
                "referralMilestone25Claimed"
            } else {
                "referralMilestone10Claimed"
            }
            if (userSnap.getBoolean(milestoneField) == true) {
                return Result.success(null)
            }
            val invitesSnap = db.collection("referrals")
                .whereEqualTo("inviterId", uid)
                .get()
                .await()
            val joinedCount = invitesSnap.documents
                .mapNotNull { it.toObject(ReferralRecord::class.java) }
                .count { it.isJoined() }
            if (joinedCount < milestoneCount) {
                return Result.failure(
                    IllegalStateException("Invite $milestoneCount friends who join to unlock this reward ($joinedCount/$milestoneCount).")
                )
            }
            val proDays = if (milestoneCount == ReferralRecord.MILESTONE_25_COUNT) {
                ReferralRecord.MILESTONE_25_PRO_DAYS
            } else {
                ReferralRecord.MILESTONE_10_PRO_DAYS
            }
            val millisToAdd = if (milestoneCount == ReferralRecord.MILESTONE_25_COUNT) {
                ReferralRecord.MILESTONE_25_PRO_MILLIS
            } else {
                ReferralRecord.MILESTONE_10_PRO_MILLIS
            }
            val isLifetime = userSnap.getBoolean("proLifetime") == true
            if (isLifetime) {
                userRef.update(
                    mapOf(
                        milestoneField to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                return Result.success(
                    ReferralProMilestoneResult(
                        milestoneCount = milestoneCount,
                        proDaysGranted = proDays,
                        alreadyLifetime = true
                    )
                )
            }

            val nowMs = System.currentTimeMillis()
            val oldExp = userSnap.getLong("proExpiresAtMillis") ?: 0L
            val oldProMember = userSnap.getBoolean("proMember") == true
            val oldTier = userSnap.getString("proTier").orEmpty()
            val isActivePro = oldProMember && oldExp > nowMs
            val targetTier = if (
                isActivePro && oldTier in listOf(
                    ProTier.PRO.name,
                    ProTier.VIP_PRO.name,
                    "ELITE_PRO",
                    ProTier.BUSINESS.name
                )
            ) {
                oldTier
            } else {
                ProTier.PRO.name
            }
            val newExpiry = maxOf(nowMs, oldExp) + millisToAdd
            val dirExists = runCatching { dirRef.get().await().exists() }.getOrDefault(false)

            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    milestoneField to true,
                    "proMember" to true,
                    "proTier" to targetTier,
                    "proExpiresAtMillis" to newExpiry,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (dirExists) {
                batch.update(
                    dirRef,
                    mapOf(
                        "proMember" to true,
                        "proTier" to targetTier,
                        "proExpiresAtMillis" to newExpiry,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(
                ReferralProMilestoneResult(
                    milestoneCount = milestoneCount,
                    proDaysGranted = proDays,
                    alreadyLifetime = false
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    // --- WHO VIEWED MY PROFILE (BLURRED FREE TEASER + PRO / 2-PT UNLOCK) ---

    suspend fun recordProfileView(
        targetUserId: String,
        viewerProfile: UserProfile,
        viewerTier: StaffTier
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        if (targetUserId.isBlank() || targetUserId == uid) return Result.success(Unit)
        val viewId = "${targetUserId}_${uid}"
        val path = "profileViews/$viewId"
        return try {
            val now = System.currentTimeMillis()
            val dayKey = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }.format(java.util.Date(now))
            val safeName = viewerProfile.effectiveDisplayName().trim()
                .ifBlank { viewerProfile.displayName.trim() }
                .ifBlank { "Member" }
                .take(40)
            val rawHandle = viewerProfile.effectiveHandle(viewerTier).trim().replace(" ", "_").take(30)
            val safeHandle = if (rawHandle.length >= 2) rawHandle else "vox_user"
            val safeColor = if (Regex("^#[0-9A-Fa-f]{6}$").matches(viewerProfile.avatarColorHex)) {
                viewerProfile.avatarColorHex
            } else "#0088FF"
            val effectivePhoto = viewerProfile.effectivePhotoBase64(viewerTier)
            val safePhoto = if (effectivePhoto.length <= 140_000) effectivePhoto else ""
            val displayedTier = viewerProfile.displayedStaffTier(viewerTier)
            val disguisedAdmin = viewerProfile.isAdminIdentityDisguised(viewerTier)
            val displayedPro = if (disguisedAdmin) {
                viewerProfile.customMembershipTier.uppercase() in listOf("PRO", "VIP_PRO", "BUSINESS", "SUPPORT")
            } else {
                viewerProfile.isProActive(viewerTier, now)
            }
            val payload = mapOf(
                "targetUserId" to targetUserId,
                "viewerId" to uid,
                "viewerName" to safeName,
                "viewerHandle" to safeHandle,
                "viewerColorHex" to safeColor,
                "viewerPhotoBase64" to safePhoto,
                "viewerTier" to displayedTier.name,
                "viewerProMember" to displayedPro,
                "viewedAtMillis" to now,
                "viewedDayKey" to dayKey,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("profileViews").document(viewId).set(payload).await()
            val viewThrottleKey = "$uid:$targetUserId"
            val lastInc = recordedProfileViewCounts[viewThrottleKey] ?: 0L
            if (now - lastInc >= 60_000L) {
                recordedProfileViewCounts[viewThrottleKey] = now
                runCatching {
                    db.collection("userDirectory").document(targetUserId).update(
                        mapOf(
                            "profileViewCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }.onFailure {
                    recordedProfileViewCounts.remove(viewThrottleKey)
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Non-blocking telemetry — ignore transient write issues cleanly
            Result.failure(e)
        }
    }

    fun observeMyProfileViews(userId: String): Flow<List<ProfileViewRecord>> = flow {
        val uid = requireUserId()
        val path = "profileViews"
        emitAll(
            db.collection("profileViews")
                .whereEqualTo("targetUserId", userId)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.safeToObject(
                            ProfileViewRecord::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )?.copy(id = doc.id)
                    }.sortedByDescending { it.viewedAtMillis }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun unlockProfileViewers(
        buyerName: String,
        staffTier: StaffTier = StaffTier.USER
    ): Result<Long> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val userRef = db.collection("users").document(uid)
            val now = System.currentTimeMillis()
            val unlockedUntil = now + 86_400_000L
            val safeBuyer = buyerName.trim().ifBlank { "Member" }.take(40)

            if (staffTier.isStaff()) {
                userRef.update(
                    mapOf(
                        "profileViewersUnlockedUntilMillis" to unlockedUntil,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                if (staffTier == StaffTier.SUPPORT) {
                    logSupportSelfPerkUsage(
                        staffName = safeBuyer,
                        perkType = AppPerkType.PROFILE_VIEWERS_24H,
                        detail = "Unlocked Who Viewed My Profile (24h · Free Staff Perk)"
                    )
                }
                return Result.success(unlockedUntil)
            }

            val snap = userRef.get().await()
            val balance = (snap.get("pointsBalance") as? Number)?.toLong() ?: 0L
            require(balance >= 2L) { "You need 2 points to unlock Who Viewed Your Profile." }

            val txRef = db.collection("pointTransactions").document()
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "pointsBalance" to (balance - 2L),
                    "profileViewersUnlockedUntilMillis" to unlockedUntil,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                txRef,
                mapOf(
                    "type" to PointTransactionType.UNLOCK_PROFILE_VIEWERS.name,
                    "buyerId" to uid,
                    "buyerName" to safeBuyer,
                    "creatorId" to "",
                    "creatorName" to "",
                    "postId" to "",
                    "pointsDelta" to -2L,
                    "grossCents" to 200L,
                    "creatorShareCents" to 0L,
                    "platformShareCents" to 200L,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(unlockedUntil)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- PRIORITY BREAK-IN CHIRPS (1-2 POINTS, OPT-IN CLOSE FRIENDS) ---

    suspend fun updatePriorityChirpOptIn(optIn: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val batch = db.batch()
            val userRef = db.collection("users").document(uid)
            val dirRef = db.collection("userDirectory").document(uid)
            batch.update(
                userRef,
                mapOf(
                    "priorityChirpOptIn" to optIn,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val dirSnap = dirRef.get().await()
            if (dirSnap.exists()) {
                batch.update(
                    dirRef,
                    mapOf(
                        "priorityChirpOptIn" to optIn,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setDirectThreadPriorityChirpOptIn(
        thread: DirectThread,
        optIn: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (thread.isGroup) return Result.failure(IllegalArgumentException("Priority Chirps are for 1-on-1 DMs."))
        val path = "directThreads/${thread.id}"
        return try {
            val current = thread.priorityChirpOptInUserIds
            val updated = if (optIn) {
                (current + uid).distinct()
            } else {
                current.filter { it != uid }
            }
            if (updated == current) return Result.success(Unit)
            db.collection("directThreads").document(thread.id).update(
                mapOf(
                    "priorityChirpOptInUserIds" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncPriorityChirpHistoryFromServer(appContext: Context) {
        val uid = auth.currentUser?.uid ?: return
        val now = System.currentTimeMillis()
        val serverTimestamps = fetchRecentPriorityChirpTimestamps(uid, now)
        if (serverTimestamps.isNotEmpty()) {
            PriorityChirpRateLimiter.mergeServerSentTimestamps(
                context = appContext,
                uid = uid,
                serverTimestamps = serverTimestamps,
                nowMs = now
            )
        }
    }

    private suspend fun fetchRecentPriorityChirpTimestamps(
        uid: String,
        nowMs: Long
    ): List<Long> {
        val cutoff = nowMs - PriorityChirpRateLimiter.HOUR_WINDOW_MS
        return runCatching {
            val snap = db.collection("pointTransactions")
                .whereEqualTo("buyerId", uid)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                val type = doc.getString("type").orEmpty()
                if (type != PointTransactionType.PRIORITY_CHIRP.name) return@mapNotNull null
                val tsMs = doc.getTimestamp(
                    "createdAt",
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )?.toDate()?.time ?: return@mapNotNull null
                if (tsMs > cutoff && tsMs <= nowMs + 60_000L) tsMs else null
            }
        }.getOrDefault(emptyList())
    }

    suspend fun sendPriorityBreakInChirp(
        thread: DirectThread,
        senderName: String,
        senderTier: StaffTier,
        messageText: String,
        pointsCost: Int,
        displayedSenderTier: StaffTier = senderTier,
        appContext: Context? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (thread.isGroup) return Result.failure(IllegalArgumentException("Priority Chirps are only available in 1-on-1 DMs."))
        val safeCost = pointsCost.coerceIn(1, 2)
        val cleanMsg = messageText.trim().ifBlank {
            if (safeCost >= 2) "Urgent break-in — jump on PTT!" else "Priority chirp — check in when free!"
        }.take(160)
        val path = "directThreads/${thread.id}"
        return try {
            require(!thread.hasAnyBlock() && !thread.isUserKicked(uid)) {
                "Messaging is unavailable in this conversation."
            }
            val freeStaff = senderTier.isStaff()
            val userRef = db.collection("users").document(uid)
            val now = System.currentTimeMillis()
            val userSnap = if (!freeStaff || senderTier != StaffTier.ADMIN) {
                userRef.get().await()
            } else {
                null
            }

            // Enforce 3 Priority Chirps/hour, rapid-attempt cooldown + warning, and 15-min suspension
            if (senderTier != StaffTier.ADMIN && appContext != null) {
                if (!freeStaff) {
                    val serverTs = fetchRecentPriorityChirpTimestamps(uid, now)
                    if (serverTs.isNotEmpty()) {
                        PriorityChirpRateLimiter.mergeServerSentTimestamps(
                            context = appContext,
                            uid = uid,
                            serverTimestamps = serverTs,
                            nowMs = now
                        )
                    }
                }
                when (val gate = PriorityChirpRateLimiter.evaluateAttempt(appContext, uid, now)) {
                    is PriorityChirpAttemptResult.Allowed -> Unit
                    is PriorityChirpAttemptResult.HourlyLimitReached -> {
                        return Result.failure(IllegalStateException(gate.message))
                    }
                    is PriorityChirpAttemptResult.CooldownWarning -> {
                        PriorityChirpRateLimiter.postWarning(
                            PriorityChirpWarningNotice(
                                title = gate.title,
                                message = gate.message,
                                cooldownUntilMillis = gate.cooldownUntilMillis
                            )
                        )
                        return Result.failure(IllegalStateException(gate.message))
                    }
                    is PriorityChirpAttemptResult.Suspend15Minutes -> {
                        val existingViolations = (userSnap?.get("spamViolationTimestamps") as? List<*>)
                            ?.mapNotNull { (it as? Number)?.toLong() }
                            .orEmpty()
                            .filter { it > now - MessageSpamTracker.ESCALATION_WINDOW_24H_MS && it <= now + 60_000L }
                            .sorted()
                        val updatedViolations = (existingViolations + now).takeLast(20)
                        val existingSuspendedUntil = (userSnap?.get("suspendedUntilMillis") as? Number)?.toLong() ?: 0L
                        val untilMs = maxOf(now + gate.durationMs, existingSuspendedUntil + 1_000L)
                        runCatching {
                            userRef.update(
                                mapOf(
                                    "spamViolationTimestamps" to updatedViolations,
                                    "suspendedUntilMillis" to untilMs,
                                    "suspensionReason" to gate.reason.take(200),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                        return Result.failure(IllegalStateException(gate.reason))
                    }
                }
            }

            var balance = 0L
            if (!freeStaff) {
                balance = (userSnap?.get("pointsBalance") as? Number)?.toLong() ?: 0L
                require(balance >= safeCost.toLong()) {
                    "You need $safeCost point${if (safeCost == 1) "" else "s"} to send a Priority Chirp."
                }
            }

            val otherUid = thread.otherUserId(uid)
            val otherName = thread.displayTitle(uid).take(40)
            val safeSender = senderName.trim().ifBlank { "Member" }.take(40)
            val msgRef = db.collection("directThreads").document(thread.id)
                .collection("messages").document()
            val preview = (if (safeCost >= 2) "🚨 URGENT CHIRP: $cleanMsg" else "📡 PRIORITY CHIRP: $cleanMsg").take(300)
            val grossCents = safeCost * 100L

            val batch = db.batch()
            if (!freeStaff) {
                batch.update(
                    userRef,
                    mapOf(
                        "pointsBalance" to (balance - safeCost.toLong()),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(
                db.collection("directThreads").document(thread.id),
                mapOf(
                    "lastPriorityChirpAtMillis" to now,
                    "lastPriorityChirpSenderId" to uid,
                    "lastPriorityChirpSenderName" to safeSender,
                    "lastPriorityChirpMessage" to cleanMsg,
                    "lastPriorityChirpPoints" to safeCost,
                    "lastPriorityChirpAcknowledgedBy" to listOf(uid),
                    "lastMessageText" to preview,
                    "lastMessageSenderId" to uid,
                    "unreadByUserIds" to thread.participantIds.filter { it != uid },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                msgRef,
                mapOf(
                    "threadId" to thread.id,
                    "participantIds" to thread.participantIds,
                    "senderId" to uid,
                    "senderName" to safeSender,
                    "senderTier" to displayedSenderTier.name,
                    "text" to cleanMsg,
                    "messageType" to DirectMessage.TYPE_PRIORITY_CHIRP,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            if (!freeStaff) {
                val txRef = db.collection("pointTransactions").document()
                batch.set(
                    txRef,
                    mapOf(
                        "type" to PointTransactionType.PRIORITY_CHIRP.name,
                        "buyerId" to uid,
                        "buyerName" to safeSender,
                        "creatorId" to otherUid,
                        "creatorName" to otherName,
                        "postId" to thread.id,
                        "pointsDelta" to -safeCost.toLong(),
                        "grossCents" to grossCents,
                        "creatorShareCents" to 0L,
                        "platformShareCents" to grossCents,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            if (senderTier != StaffTier.ADMIN && appContext != null) {
                PriorityChirpRateLimiter.recordSuccessfulSend(appContext, uid, now)
            }
            if (senderTier == StaffTier.SUPPORT) {
                logSupportSelfPerkUsage(
                    staffName = safeSender,
                    perkType = AppPerkType.PRIORITY_CHIRP,
                    detail = "Sent Priority Chirp to $otherName (Free Staff Perk)"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- 24-HOUR DM SCROLLING BANNER (1 POINT OR FREE FOR STAFF) ---

    suspend fun purchaseDirectThreadBanner(
        thread: DirectThread,
        bannerText: String,
        colorHex: String,
        buyerName: String,
        staffTier: StaffTier = StaffTier.USER
    ): Result<Long> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanBanner = bannerText.trim().take(140)
        if (cleanBanner.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter a message for the scrolling banner."))
        }
        val safeColor = if (Regex("^#[0-9A-Fa-f]{6}$").matches(colorHex)) colorHex else DmBannerColor.ELECTRIC_CYAN.hex
        val path = "directThreads/${thread.id}"
        return try {
            require(!thread.hasAnyBlock() && !thread.isUserKicked(uid)) {
                "Banner unavailable in this conversation."
            }
            require(!thread.isGroup || (!thread.groupDisabled && !thread.isBannedInGroup(uid) && !thread.isBouncedInGroup(uid))) {
                "Banner unavailable in this Group DM."
            }
            val freeStaff = staffTier.isStaff()
            val userRef = db.collection("users").document(uid)
            var balance = 0L
            if (!freeStaff) {
                val userSnap = userRef.get().await()
                balance = (userSnap.get("pointsBalance") as? Number)?.toLong() ?: 0L
                require(balance >= 1L) { "You need 1 point to set a 24-hour scrolling banner." }
            }

            val now = System.currentTimeMillis()
            val expiresAt = now + 86_400_000L
            val safeBuyer = buyerName.trim().ifBlank { "Member" }.take(40)
            val threadDisplayLabel = thread.displayTitle(uid).ifBlank { if (thread.isGroup) "Group DM" else "Private DM" }.take(40)

            val batch = db.batch()
            if (!freeStaff) {
                batch.update(
                    userRef,
                    mapOf(
                        "pointsBalance" to (balance - 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(
                db.collection("directThreads").document(thread.id),
                mapOf(
                    "bannerText" to cleanBanner,
                    "bannerAuthorId" to uid,
                    "bannerAuthorName" to safeBuyer,
                    "bannerColorHex" to safeColor,
                    "bannerExpiresAtMillis" to expiresAt,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (!freeStaff) {
                val txRef = db.collection("pointTransactions").document()
                batch.set(
                    txRef,
                    mapOf(
                        "type" to PointTransactionType.DM_SCROLLING_BANNER.name,
                        "buyerId" to uid,
                        "buyerName" to safeBuyer,
                        "creatorId" to "",
                        "creatorName" to threadDisplayLabel,
                        "postId" to thread.id,
                        "pointsDelta" to -1L,
                        "grossCents" to 100L,
                        "creatorShareCents" to 0L,
                        "platformShareCents" to 100L,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            if (staffTier == StaffTier.SUPPORT) {
                logSupportSelfPerkUsage(
                    staffName = safeBuyer,
                    perkType = AppPerkType.DM_BANNER_24H,
                    detail = "Set 24h DM Banner in $threadDisplayLabel (Free Staff Perk)"
                )
            }
            Result.success(expiresAt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDirectThreadBanner(
        thread: DirectThread,
        bannerText: String,
        colorHex: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanBanner = bannerText.trim().take(140)
        if (cleanBanner.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter a message for the scrolling banner."))
        }
        val safeColor = if (Regex("^#[0-9A-Fa-f]{6}$").matches(colorHex)) colorHex else DmBannerColor.ELECTRIC_CYAN.hex
        val path = "directThreads/${thread.id}"
        return try {
            require(thread.bannerAuthorId == uid) {
                "Only the user who created this banner can edit it."
            }
            require(thread.hasActiveBanner()) {
                "This banner has already expired."
            }
            require(!thread.hasAnyBlock() && !thread.isUserKicked(uid)) {
                "Banner unavailable in this conversation."
            }
            db.collection("directThreads").document(thread.id)
                .update(
                    mapOf(
                        "bannerText" to cleanBanner,
                        "bannerColorHex" to safeColor,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDirectThreadBanner(thread: DirectThread): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/${thread.id}"
        return try {
            require(thread.bannerAuthorId == uid) {
                "Only the user who created this banner can delete it."
            }
            require(!thread.hasAnyBlock() && !thread.isUserKicked(uid)) {
                "Banner unavailable in this conversation."
            }
            db.collection("directThreads").document(thread.id)
                .update(
                    mapOf(
                        "bannerText" to "",
                        "bannerAuthorId" to "",
                        "bannerAuthorName" to "",
                        "bannerColorHex" to "",
                        "bannerExpiresAtMillis" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- AUTOMATED 5-STRIKE REPORT ESCALATION, USER MODERATION FILES & PRIVATE FILE NOTES ---

    private suspend fun commitReportWithAutomatedStrikes(
        reportRef: com.google.firebase.firestore.DocumentReference,
        reportPayload: Map<String, Any>,
        reporterId: String,
        reporterName: String,
        targetUserId: String,
        targetName: String,
        category: String,
        details: String
    ) {
        val nowMs = System.currentTimeMillis()
        val rateLimitRef = db.collection("reportRateLimits").document(reporterId)
        val rateSnap = runCatching { rateLimitRef.get().await() }.getOrNull()
        val existingRate = rateSnap?.takeIf { it.exists() }?.toObject(ReportRateLimit::class.java)
        val activeTargetTimestamps = existingRate?.recentTargetTimestamps
            .orEmpty()
            .filterValues { nowMs - it < ReportRateLimit.REPORT_WINDOW_MS }

        val prevReportForTarget = activeTargetTimestamps[targetUserId]
        if (prevReportForTarget != null) {
            val minsLeft = (((prevReportForTarget + ReportRateLimit.REPORT_WINDOW_MS - nowMs) + 59_999L) / 60_000L)
                .coerceAtLeast(1L)
            throw IllegalStateException(
                "You already reported ${targetName.ifBlank { "this user" }} within the last hour. Try again in ${minsLeft}m."
            )
        }
        if (activeTargetTimestamps.size >= ReportRateLimit.MAX_DISTINCT_TARGETS_PER_HOUR) {
            val oldestTs = activeTargetTimestamps.values.minOrNull() ?: nowMs
            val minsLeft = (((oldestTs + ReportRateLimit.REPORT_WINDOW_MS - nowMs) + 59_999L) / 60_000L)
                .coerceAtLeast(1L)
            throw IllegalStateException(
                "Report limit reached: you can only report 3 different users (1 time each) per hour. Try again in ${minsLeft}m."
            )
        }

        val updatedRateMap = activeTargetTimestamps.toMutableMap().apply {
            put(targetUserId, nowMs)
        }
        val rateLimitPayload = mapOf(
            "userId" to reporterId,
            "recentTargetTimestamps" to updatedRateMap,
            "lastTargetUserId" to targetUserId,
            "lastReportId" to reportRef.id,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        val canAutoEscalateTarget = targetUserId.isNotBlank() &&
            targetUserId != reporterId &&
            runCatching {
                val dirSnap = db.collection("userDirectory").document(targetUserId).get().await()
                StaffTier.fromRaw(dirSnap.getString("staffTier")) != StaffTier.ADMIN
            }.getOrDefault(true)

        if (!canAutoEscalateTarget) {
            val simpleBatch = db.batch()
            simpleBatch.set(reportRef, reportPayload)
            if (existingRate == null) {
                simpleBatch.set(rateLimitRef, rateLimitPayload)
            } else {
                simpleBatch.update(rateLimitRef, rateLimitPayload)
            }
            simpleBatch.commit().await()
            return
        }

        val modRef = db.collection("userModerationFiles").document(targetUserId)
        val modSnap = runCatching { modRef.get().await() }.getOrNull()
        val existingFile = modSnap?.takeIf { it.exists() }?.toObject(UserModerationFile::class.java)
        val oldCount = existingFile?.reportCount ?: 0
        val newCount = oldCount + 1

        val actionTaken: FileNoteAction
        val newStatus: InvestigationStatus
        var newWarningCount = existingFile?.warningCount ?: 0
        var newWarningMessage = existingFile?.lastWarningMessage.orEmpty()
        var newWarningAtMillis = existingFile?.lastWarningAtMillis ?: 0L
        var newSuspendedUntilMillis = existingFile?.suspendedUntilMillis ?: 0L
        var newSuspendedPendingReview = existingFile?.suspendedUntilInvestigationResolved ?: false
        var newSuspensionReason = existingFile?.suspensionReason.orEmpty()

        when {
            newCount == 1 -> {
                actionTaken = FileNoteAction.INVESTIGATION_STARTED
                newStatus = InvestigationStatus.INVESTIGATING
            }
            newCount == 2 -> {
                actionTaken = FileNoteAction.WARNING_ISSUED
                newStatus = InvestigationStatus.WARNING_ISSUED
                newWarningCount += 1
                newWarningMessage = "Formal Warning: Your account has received 2 safety reports ($category). Further reports will trigger automatic account suspensions."
                newWarningAtMillis = nowMs
            }
            newCount == 3 -> {
                actionTaken = FileNoteAction.SUSPENDED_1H
                newStatus = InvestigationStatus.SUSPENDED_1H
                newSuspendedUntilMillis = nowMs + 60L * 60L * 1000L
                newSuspensionReason = "3rd safety report ($category): Automatic 1-hour suspension."
            }
            newCount == 4 -> {
                actionTaken = FileNoteAction.SUSPENDED_2H
                newStatus = InvestigationStatus.SUSPENDED_2H
                newSuspendedUntilMillis = nowMs + 2L * 60L * 60L * 1000L
                newSuspensionReason = "4th safety report ($category): Automatic 2-hour suspension."
            }
            else -> {
                actionTaken = FileNoteAction.SUSPENDED_PENDING_REVIEW
                newStatus = InvestigationStatus.SUSPENDED_PENDING_REVIEW
                newSuspendedPendingReview = true
                newSuspensionReason = "Report #$newCount ($category): Account suspended until a Support member or Admin resolves the investigation."
            }
        }

        val noteRef = modRef.collection("notes").document(reportRef.id)
        val notePayload = mapOf(
            "targetUserId" to targetUserId,
            "reportId" to reportRef.id,
            "strikeNumber" to newCount,
            "actionTaken" to actionTaken.name,
            "category" to category.take(40),
            "reason" to details.take(450),
            "reporterId" to reporterId,
            "reporterName" to reporterName.take(40),
            "actorRole" to "REPORTER",
            "createdAt" to FieldValue.serverTimestamp()
        )

        val batch = db.batch()
        batch.set(reportRef, reportPayload)
        if (existingRate == null) {
            batch.set(rateLimitRef, rateLimitPayload)
        } else {
            batch.update(rateLimitRef, rateLimitPayload)
        }
        if (existingFile == null) {
            batch.set(
                modRef,
                mapOf(
                    "userId" to targetUserId,
                    "targetName" to targetName.ifBlank { "Member" }.take(40),
                    "reportCount" to newCount,
                    "warningCount" to newWarningCount,
                    "investigationActive" to true,
                    "investigationStatus" to newStatus.name,
                    "suspendedUntilMillis" to newSuspendedUntilMillis,
                    "suspendedUntilInvestigationResolved" to newSuspendedPendingReview,
                    "pendingAdminReview" to false,
                    "pendingSuspensionRequestId" to "",
                    "suspensionReason" to newSuspensionReason.take(240),
                    "lastWarningMessage" to newWarningMessage.take(300),
                    "lastWarningAtMillis" to newWarningAtMillis,
                    "lastWarningAcknowledgedAtMillis" to 0L,
                    "lastReportId" to reportRef.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        } else {
            batch.update(
                modRef,
                mapOf(
                    "targetName" to targetName.ifBlank { existingFile.targetName.ifBlank { "Member" } }.take(40),
                    "reportCount" to newCount,
                    "warningCount" to newWarningCount,
                    "investigationActive" to true,
                    "investigationStatus" to newStatus.name,
                    "suspendedUntilMillis" to newSuspendedUntilMillis,
                    "suspendedUntilInvestigationResolved" to newSuspendedPendingReview,
                    "suspensionReason" to newSuspensionReason.take(240),
                    "lastWarningMessage" to newWarningMessage.take(300),
                    "lastWarningAtMillis" to newWarningAtMillis,
                    "lastReportId" to reportRef.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.set(noteRef, notePayload)
        batch.commit().await()
    }

    fun observeMyModerationFile(userId: String): Flow<UserModerationFile?> = callbackFlow {
        if (userId.isBlank()) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val listener = db.collection("userModerationFiles").document(userId)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(null)
                    return@addSnapshotListener
                }
                runCatching {
                    if (snap != null && snap.exists()) {
                        trySend(snap.safeToObject(UserModerationFile::class.java))
                    } else {
                        trySend(null)
                    }
                }.onFailure { err ->
                    android.util.Log.w("VoxStageRepository", "observeMyModerationFile failed safely", err)
                    trySend(null)
                }
            }
        awaitClose { listener.remove() }
    }

    fun observeAllModerationFiles(): Flow<List<UserModerationFile>> = callbackFlow {
        val listener = db.collection("userModerationFiles")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(150)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "userModerationFiles")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                runCatching {
                    val list = snap?.documents.orEmpty()
                        .mapNotNull { it.safeToObject(UserModerationFile::class.java) }
                        .sortedWith(
                            compareByDescending<UserModerationFile> { it.suspendedUntilInvestigationResolved }
                                .thenByDescending { it.investigationActive }
                                .thenByDescending { it.reportCount }
                        )
                    trySend(list)
                }.onFailure { err ->
                    android.util.Log.w("VoxStageRepository", "observeAllModerationFiles failed safely", err)
                    trySend(emptyList())
                }
            }
        awaitClose { listener.remove() }
    }

    fun observeUserFileNotes(targetUserId: String): Flow<List<UserFileNote>> = callbackFlow {
        if (targetUserId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val listener = db.collection("userModerationFiles")
            .document(targetUserId)
            .collection("notes")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(100)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "userModerationFiles/$targetUserId/notes")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                runCatching {
                    val notes = snap?.documents.orEmpty()
                        .mapNotNull { it.safeToObject(UserFileNote::class.java) }
                    trySend(notes)
                }.onFailure { err ->
                    android.util.Log.w("VoxStageRepository", "observeUserFileNotes failed safely", err)
                    trySend(emptyList())
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun acknowledgeStrikeWarning(): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "userModerationFiles/$uid"
        return try {
            db.collection("userModerationFiles").document(uid).update(
                mapOf(
                    "lastWarningAcknowledgedAtMillis" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveUserInvestigation(
        targetUserId: String,
        targetName: String,
        resolverName: String,
        resolverTier: StaffTier,
        resolutionNote: String,
        resetReportCount: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "userModerationFiles/$targetUserId"
        return try {
            require(resolverTier.isStaff()) { "Only Support or Admin can resolve investigations." }
            val cleanNote = resolutionNote.trim().take(280)
            require(cleanNote.isNotEmpty()) { "Please enter a resolution note." }

            val modRef = db.collection("userModerationFiles").document(targetUserId)
            val existing = modRef.get().await().toObject(UserModerationFile::class.java)
                ?: return Result.failure(IllegalStateException("User moderation file not found."))

            if (existing.pendingAdminReview && resolverTier != StaffTier.ADMIN) {
                return Result.failure(IllegalStateException("Only an App Administrator can review and lift a Support-requested suspension."))
            }

            val safeResolver = resolverName.trim().ifBlank { resolverTier.name }.take(40)
            val actorRole = if (resolverTier == StaffTier.ADMIN) "ADMIN" else "SUPPORT"
            val noteRef = modRef.collection("notes").document()

            val updates = mutableMapOf<String, Any>(
                "investigationActive" to false,
                "investigationStatus" to InvestigationStatus.RESOLVED.name,
                "suspendedUntilMillis" to 0L,
                "suspendedUntilInvestigationResolved" to false,
                "pendingAdminReview" to false,
                "pendingSuspensionRequestId" to "",
                "suspensionReason" to "",
                "lastResolvedById" to uid,
                "lastResolvedByName" to safeResolver,
                "lastResolutionNote" to cleanNote,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (resetReportCount) {
                updates["reportCount"] = 0
                updates["warningCount"] = 0
            }

            val batch = db.batch()
            batch.update(modRef, updates)
            batch.set(
                noteRef,
                mapOf(
                    "targetUserId" to targetUserId,
                    "reportId" to "",
                    "strikeNumber" to existing.reportCount,
                    "actionTaken" to FileNoteAction.INVESTIGATION_RESOLVED.name,
                    "category" to "RESOLUTION",
                    "reason" to cleanNote,
                    "reporterId" to uid,
                    "reporterName" to safeResolver,
                    "actorRole" to actorRole,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            if (resolverTier == StaffTier.ADMIN) {
                runCatching {
                    val userRef = db.collection("users").document(targetUserId)
                    if (userRef.get().await().exists()) {
                        userRef.update(
                            mapOf(
                                "suspendedUntilMillis" to 0L,
                                "suspensionReason" to "",
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- SUPPORT STAFF SUSPENSION REQUESTS (IMMEDIATE SUSPENSION PENDING ADMIN REVIEW) ---

    fun observeSuspensionRequests(): Flow<List<SuspensionRequest>> = callbackFlow {
        val listener = db.collection("suspensionRequests")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(100)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "suspensionRequests")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                runCatching {
                    val list = snap?.documents.orEmpty()
                        .mapNotNull { it.safeToObject(SuspensionRequest::class.java) }
                        .sortedWith(
                            compareByDescending<SuspensionRequest> { it.statusEnum() == SuspensionRequestStatus.PENDING }
                                .thenByDescending { it.createdAt?.seconds ?: 0L }
                        )
                    trySend(list)
                }.onFailure { err ->
                    android.util.Log.w("VoxStageRepository", "observeSuspensionRequests failed safely", err)
                    trySend(emptyList())
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun submitSupportSuspensionRequest(
        targetUserId: String,
        targetName: String,
        requestedByName: String,
        requesterTier: StaffTier,
        reason: String,
        roomId: String = "",
        requestType: String = "SUSPENSION",
        isBusinessAccount: Boolean = false
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "suspensionRequests"
        return try {
            require(requesterTier.isStaff()) { "Only Support Staff or Admins can submit a review request." }
            require(targetUserId.isNotBlank() && targetUserId != uid) { "Select a valid member." }
            guardAppOwnerProtection(
                targetUserId = targetUserId,
                attemptedAction = "submit a suspension request against the App Owner",
                actorName = requestedByName,
                actorTier = requesterTier
            )?.let { return it }
            val cleanReason = reason.trim().take(400)
            require(cleanReason.length >= 3) { "Please provide a clear reason (at least 3 characters)." }

            val targetIsBusiness = false
            val isBanRequest = requestType.equals("BAN_REQUEST", ignoreCase = true)
            val resolvedRequestType = if (isBanRequest) "BAN_REQUEST" else "SUSPENSION"

            val reqRef = db.collection("suspensionRequests").document()
            val modRef = db.collection("userModerationFiles").document(targetUserId)
            val existingFile = runCatching { modRef.get().await() }.getOrNull()
                ?.takeIf { it.exists() }
                ?.toObject(UserModerationFile::class.java)

            val safeTargetName = targetName.trim().ifBlank { existingFile?.targetName.orEmpty().ifBlank { "Member" } }.take(40)
            val safeRequester = requestedByName.trim().ifBlank { requesterTier.name }.take(40)
            val suspensionMsg = if (isBanRequest) {
                "Suspended — Staff requested Ban pending Admin approval: $cleanReason".take(240)
            } else {
                "Support requested suspension pending Admin review: $cleanReason".take(240)
            }
            val actorRole = if (requesterTier == StaffTier.ADMIN) "ADMIN" else "SUPPORT"

            val batch = db.batch()
            batch.set(
                reqRef,
                mapOf(
                    "targetUserId" to targetUserId,
                    "targetName" to safeTargetName,
                    "requestedById" to uid,
                    "requestedByName" to safeRequester,
                    "reason" to cleanReason,
                    "roomId" to roomId.take(260),
                    "requestType" to resolvedRequestType,
                    "isBusinessAccount" to false,
                    "status" to SuspensionRequestStatus.PENDING.name,
                    "reviewedByAdminId" to "",
                    "reviewedByAdminName" to "",
                    "adminDecisionNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (existingFile == null) {
                batch.set(
                    modRef,
                    mapOf(
                        "userId" to targetUserId,
                        "targetName" to safeTargetName,
                        "reportCount" to 0,
                        "warningCount" to 0,
                        "investigationActive" to true,
                        "investigationStatus" to InvestigationStatus.SUSPENDED_PENDING_ADMIN_REVIEW.name,
                        "suspendedUntilMillis" to 0L,
                        "suspendedUntilInvestigationResolved" to true,
                        "pendingAdminReview" to true,
                        "pendingSuspensionRequestId" to reqRef.id,
                        "suspensionReason" to suspensionMsg,
                        "lastWarningMessage" to "",
                        "lastWarningAtMillis" to 0L,
                        "lastWarningAcknowledgedAtMillis" to 0L,
                        "lastReportId" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    modRef,
                    mapOf(
                        "targetName" to safeTargetName,
                        "investigationActive" to true,
                        "investigationStatus" to InvestigationStatus.SUSPENDED_PENDING_ADMIN_REVIEW.name,
                        "suspendedUntilInvestigationResolved" to true,
                        "pendingAdminReview" to true,
                        "pendingSuspensionRequestId" to reqRef.id,
                        "suspensionReason" to suspensionMsg,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                modRef.collection("notes").document(reqRef.id),
                mapOf(
                    "targetUserId" to targetUserId,
                    "reportId" to reqRef.id,
                    "strikeNumber" to (existingFile?.reportCount ?: 0),
                    "actionTaken" to FileNoteAction.SUPPORT_SUSPENSION_REQUESTED.name,
                    "category" to if (isBanRequest) "BAN_REQUEST" else "SUSPENSION_REQUEST",
                    "reason" to if (isBanRequest) "Requested Ban (Admin approval required): $cleanReason".take(450) else cleanReason,
                    "reporterId" to uid,
                    "reporterName" to safeRequester,
                    "actorRole" to actorRole,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            // Notify App Admins immediately when Support submits a Ban Request
            if (isBanRequest) {
                runCatching {
                    db.collection("adminNotifications").document().set(
                        mapOf(
                            "type" to AdminNotificationType.STAFF_BAN_REQUEST.name,
                            "title" to "Ban Approval Needed: $safeTargetName".take(120),
                            "message" to "$safeRequester requested a permanent ban for $safeTargetName (account suspended pending your approval). Reason: $cleanReason".take(500),
                            "createdById" to uid,
                            "createdByName" to safeRequester,
                            "targetUserId" to targetUserId,
                            "targetName" to safeTargetName,
                            "referenceId" to reqRef.id,
                            "countValue" to 1,
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // Also remove from room immediately if submitted inside a live room
            if (roomId.isNotBlank() && !roomId.contains("_")) {
                runCatching {
                    val pRef = db.collection("rooms").document(roomId).collection("participants").document(targetUserId)
                    if (pRef.get().await().exists()) {
                        pRef.delete().await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addStaffNoteToUserFile(
        targetUserId: String,
        targetName: String,
        staffName: String,
        staffTier: StaffTier,
        noteText: String,
        reportId: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "userModerationFiles/$targetUserId/notes"
        return try {
            require(staffTier.isStaff()) { "Only Support Staff or Admins can add file notes." }
            require(targetUserId.isNotBlank()) { "Select a valid member." }
            val cleanNote = noteText.trim().take(450)
            require(cleanNote.length >= 2) { "Please enter a note (at least 2 characters)." }

            val safeTargetName = targetName.trim().ifBlank { "Member" }.take(40)
            val safeStaffName = staffName.trim().ifBlank { staffTier.name }.take(40)
            val actorRole = if (staffTier == StaffTier.ADMIN) "ADMIN" else "SUPPORT"

            val modRef = db.collection("userModerationFiles").document(targetUserId)
            val existingFile = runCatching { modRef.get().await() }.getOrNull()
                ?.takeIf { it.exists() }
                ?.toObject(UserModerationFile::class.java)

            if (existingFile == null) {
                runCatching {
                    modRef.set(
                        mapOf(
                            "userId" to targetUserId,
                            "targetName" to safeTargetName,
                            "reportCount" to 0,
                            "warningCount" to 0,
                            "investigationActive" to false,
                            "investigationStatus" to InvestigationStatus.NONE.name,
                            "suspendedUntilMillis" to 0L,
                            "suspendedUntilInvestigationResolved" to false,
                            "pendingAdminReview" to false,
                            "pendingSuspensionRequestId" to "",
                            "suspensionReason" to "",
                            "lastWarningMessage" to "",
                            "lastWarningAtMillis" to 0L,
                            "lastWarningAcknowledgedAtMillis" to 0L,
                            "lastReportId" to reportId.take(128),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            modRef.collection("notes").document().set(
                mapOf(
                    "targetUserId" to targetUserId,
                    "reportId" to reportId.take(128),
                    "strikeNumber" to (existingFile?.reportCount ?: 0),
                    "actionTaken" to FileNoteAction.STAFF_NOTE.name,
                    "category" to "STAFF_NOTE",
                    "reason" to cleanNote,
                    "reporterId" to uid,
                    "reporterName" to safeStaffName,
                    "actorRole" to actorRole,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserFileNote(
        targetUserId: String,
        noteId: String,
        updatedText: String,
        actorName: String,
        actorTier: StaffTier
    ): Result<Unit> {
        auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "userModerationFiles/$targetUserId/notes/$noteId"
        return try {
            require(actorTier.isStaff()) { "Only Support Staff or Admins can edit file notes." }
            require(targetUserId.isNotBlank() && noteId.isNotBlank()) { "Invalid note selection." }
            val cleanText = updatedText.trim().take(450)
            require(cleanText.length >= 2) { "Please enter a note (at least 2 characters)." }
            guardAppOwnerProtection(
                targetUserId = targetUserId,
                attemptedAction = "edit a note in the App Owner's moderation file",
                actorName = actorName,
                actorTier = actorTier
            )?.let { return it }

            db.collection("userModerationFiles")
                .document(targetUserId)
                .collection("notes")
                .document(noteId)
                .update("reason", cleanText)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUserFileNote(
        targetUserId: String,
        noteId: String,
        actorName: String,
        actorTier: StaffTier
    ): Result<Unit> {
        auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "userModerationFiles/$targetUserId/notes/$noteId"
        return try {
            require(actorTier == StaffTier.ADMIN) { "Only App Administrators can remove notes from a user's file." }
            require(targetUserId.isNotBlank() && noteId.isNotBlank()) { "Invalid note selection." }
            guardAppOwnerProtection(
                targetUserId = targetUserId,
                attemptedAction = "remove a note from the App Owner's moderation file",
                actorName = actorName,
                actorTier = actorTier
            )?.let { return it }

            db.collection("userModerationFiles")
                .document(targetUserId)
                .collection("notes")
                .document(noteId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun requestAdminForReport(
        targetUserId: String,
        targetName: String,
        staffName: String,
        staffTier: StaffTier,
        openReportCount: Int,
        firstReportId: String,
        reason: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "adminNotifications"
        return try {
            require(staffTier.isStaff()) { "Only Support Staff or Admins can request an Admin." }
            require(targetUserId.isNotBlank()) { "Select a valid member." }
            val safeTargetName = targetName.trim().ifBlank { "Member" }.take(40)
            val safeStaffName = staffName.trim().ifBlank { staffTier.name }.take(40)
            val cleanReason = reason.trim().ifBlank { "Needs Admin review to resolve open report." }.take(300)
            val count = openReportCount.coerceAtLeast(1)

            db.collection("adminNotifications").document().set(
                mapOf(
                    "type" to AdminNotificationType.STAFF_ADMIN_ESCALATION.name,
                    "title" to "Admin Requested: Report on $safeTargetName".take(120),
                    "message" to "$safeStaffName asked an Admin to resolve $count open report(s) on $safeTargetName. Note: $cleanReason".take(500),
                    "createdById" to uid,
                    "createdByName" to safeStaffName,
                    "targetUserId" to targetUserId,
                    "targetName" to safeTargetName,
                    "referenceId" to firstReportId.take(260),
                    "countValue" to count,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            runCatching {
                addStaffNoteToUserFile(
                    targetUserId = targetUserId,
                    targetName = safeTargetName,
                    staffName = safeStaffName,
                    staffTier = staffTier,
                    noteText = "Requested Admin to resolve report: $cleanReason",
                    reportId = firstReportId
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveReportsForUser(
        reportIds: List<String>,
        newStatus: ReportStatus,
        resolutionNote: String
    ): Result<Unit> {
        val cleanIds = reportIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleanIds.isEmpty()) return Result.success(Unit)
        val path = "safetyReports"
        return try {
            requireUserId()
            require(newStatus == ReportStatus.RESOLVED || newStatus == ReportStatus.DISMISSED) {
                "Report can only transition to RESOLVED or DISMISSED."
            }
            val cleanNote = resolutionNote.trim().take(200)
            cleanIds.chunked(200).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { rId ->
                    batch.update(
                        db.collection("safetyReports").document(rId),
                        mapOf(
                            "status" to newStatus.name,
                            "resolutionNote" to cleanNote,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun staffMuteUserAcrossApp(
        targetUserId: String,
        targetName: String,
        actorName: String,
        actorTier: StaffTier,
        durationMinutes: Long,
        reason: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$targetUserId"
        return try {
            require(actorTier.isStaff()) { "Only Support Staff or Admins can mute users." }
            require(targetUserId.isNotBlank() && targetUserId != uid) { "Select a valid member." }
            guardAppOwnerProtection(
                targetUserId = targetUserId,
                attemptedAction = "mute the App Owner",
                actorName = actorName,
                actorTier = actorTier
            )?.let { return it }
            val mins = durationMinutes.coerceIn(5L, 43_200L)
            val nowMs = System.currentTimeMillis()
            val untilMs = nowMs + mins * 60_000L
            val existingProfile = fetchUserProfileOnce(targetUserId).getOrNull()
            val mergedSuspensions = existingProfile?.featureSuspensions
                ?.filterValues { it > nowMs }
                ?.toMutableMap()
                ?: mutableMapOf()
            mergedSuspensions[RestrictableFeature.PTT.key] = untilMs
            mergedSuspensions[RestrictableFeature.DM.key] = untilMs
            val cleanReason = reason.trim().ifBlank { "Muted for ${mins}m by $actorName" }.take(240)
            updateUserFeatureRestrictions(
                targetUserId = targetUserId,
                actorTier = actorTier,
                disabledFeatures = null,
                featureSuspensions = mergedSuspensions,
                reason = cleanReason
            ).getOrThrow()

            runCatching {
                sendUserAlert(
                    targetUserId = targetUserId,
                    targetName = targetName.ifBlank { "Member" },
                    senderName = actorName,
                    senderTier = actorTier,
                    roomId = "",
                    title = "Muted by Staff (${mins}m)",
                    message = "Your voice (PTT) and messaging have been muted for ${mins} minutes. Reason: $cleanReason".take(300),
                    severity = AlertSeverity.WARNING
                )
            }
            runCatching {
                addStaffNoteToUserFile(
                    targetUserId = targetUserId,
                    targetName = targetName,
                    staffName = actorName,
                    staffTier = actorTier,
                    noteText = "Muted PTT & Messaging for ${mins}m: $cleanReason"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminRevokeBusinessAccount(
        targetUserId: String,
        targetName: String,
        adminName: String,
        reason: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (targetUserId.isBlank() || targetUserId == uid) {
            return Result.failure(IllegalArgumentException("Select a valid Business Account."))
        }
        val cleanReason = reason.trim().ifBlank { "Business Account removed by App Admin ($adminName)." }.take(240)
        val path = "users/$targetUserId"
        return try {
            guardAppOwnerProtection(
                targetUserId = targetUserId,
                attemptedAction = "revoke the App Owner's Business Account",
                actorName = adminName,
                actorTier = StaffTier.ADMIN
            )?.let { return it }
            val userRef = db.collection("users").document(targetUserId)
            if (userRef.get().await().exists()) {
                userRef.update(
                    mapOf(
                        "proTier" to ProTier.FREE.name,
                        "proMember" to false,
                        "proLifetime" to false,
                        "proExpiresAtMillis" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            runCatching {
                val dirRef = db.collection("userDirectory").document(targetUserId)
                if (dirRef.get().await().exists()) {
                    dirRef.update(
                        mapOf(
                            "proTier" to ProTier.FREE.name,
                            "proMember" to false,
                            "proLifetime" to false,
                            "proExpiresAtMillis" to 0L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            // Deactivate owned company codes so new employees cannot join under the removed Business Account
            runCatching {
                val codesSnap = db.collection("companyCodes")
                    .whereEqualTo("ownerId", targetUserId)
                    .get()
                    .await()
                codesSnap.documents.forEach { codeDoc ->
                    codeDoc.reference.update(
                        mapOf(
                            "active" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            // Notify the former Business Account owner
            runCatching {
                db.collection("staffAlerts").document().set(
                    mapOf(
                        "targetUserId" to targetUserId,
                        "targetName" to targetName.trim().ifBlank { "Member" }.take(40),
                        "senderId" to uid,
                        "senderName" to adminName.trim().ifBlank { "App Admin" }.take(40),
                        "senderTier" to StaffTier.ADMIN.name,
                        "title" to "Business Account Removed",
                        "message" to cleanReason,
                        "urgent" to true,
                        "acknowledged" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminReviewSuspensionRequest(
        request: SuspensionRequest,
        decision: SuspensionRequestStatus,
        timedHours: Int,
        adminName: String,
        adminNote: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "suspensionRequests/${request.id}"
        return try {
            require(decision != SuspensionRequestStatus.PENDING) { "Choose a final Admin decision." }
            guardAppOwnerProtection(
                targetUserId = request.targetUserId,
                attemptedAction = "apply a suspension review decision to the App Owner",
                actorName = adminName,
                actorTier = StaffTier.ADMIN
            )?.let { return it }
            val cleanNote = adminNote.trim().ifBlank { decision.label }.take(300)
            val safeAdmin = adminName.trim().ifBlank { "Admin" }.take(40)
            val reqRef = db.collection("suspensionRequests").document(request.id)
            val modRef = db.collection("userModerationFiles").document(request.targetUserId)
            val existingFile = runCatching { modRef.get().await() }.getOrNull()
                ?.takeIf { it.exists() }
                ?.toObject(UserModerationFile::class.java)

            val nowMs = System.currentTimeMillis()
            val timedUntilMs = if (decision == SuspensionRequestStatus.APPROVED_TIMED) {
                nowMs + timedHours.coerceIn(1, 720).toLong() * 60L * 60L * 1000L
            } else {
                0L
            }

            val batch = db.batch()
            batch.update(
                reqRef,
                mapOf(
                    "status" to decision.name,
                    "reviewedByAdminId" to uid,
                    "reviewedByAdminName" to safeAdmin,
                    "adminDecisionNote" to cleanNote,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (existingFile != null) {
                val modUpdates = mutableMapOf<String, Any>(
                    "pendingAdminReview" to false,
                    "pendingSuspensionRequestId" to "",
                    "lastResolvedById" to uid,
                    "lastResolvedByName" to safeAdmin,
                    "lastResolutionNote" to cleanNote,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                when (decision) {
                    SuspensionRequestStatus.DISMISSED_LIFTED -> {
                        modUpdates["investigationActive"] = false
                        modUpdates["investigationStatus"] = InvestigationStatus.RESOLVED.name
                        modUpdates["suspendedUntilMillis"] = 0L
                        modUpdates["suspendedUntilInvestigationResolved"] = false
                        modUpdates["suspensionReason"] = ""
                    }
                    SuspensionRequestStatus.APPROVED_TIMED -> {
                        modUpdates["investigationActive"] = false
                        modUpdates["investigationStatus"] = InvestigationStatus.RESOLVED.name
                        modUpdates["suspendedUntilMillis"] = timedUntilMs
                        modUpdates["suspendedUntilInvestigationResolved"] = false
                        modUpdates["suspensionReason"] = "Admin confirmed ${timedHours}h suspension: $cleanNote".take(240)
                    }
                    SuspensionRequestStatus.APPROVED_BAN -> {
                        modUpdates["investigationActive"] = false
                        modUpdates["investigationStatus"] = InvestigationStatus.RESOLVED.name
                        modUpdates["suspendedUntilMillis"] = 0L
                        modUpdates["suspendedUntilInvestigationResolved"] = false
                        modUpdates["suspensionReason"] = "Admin permanently banned account: $cleanNote".take(240)
                    }
                    SuspensionRequestStatus.APPROVED_ACTION -> {
                        modUpdates["investigationActive"] = false
                        modUpdates["investigationStatus"] = InvestigationStatus.RESOLVED.name
                    }
                    SuspensionRequestStatus.PENDING -> Unit
                }
                batch.update(modRef, modUpdates)
                batch.set(
                    modRef.collection("notes").document(),
                    mapOf(
                        "targetUserId" to request.targetUserId,
                        "reportId" to request.id,
                        "strikeNumber" to existingFile.reportCount,
                        "actionTaken" to FileNoteAction.ADMIN_REVIEW_COMPLETED.name,
                        "category" to decision.name,
                        "reason" to "${decision.label}: $cleanNote".take(450),
                        "reporterId" to uid,
                        "reporterName" to safeAdmin,
                        "actorRole" to "ADMIN",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()

            when (decision) {
                SuspensionRequestStatus.APPROVED_BAN -> {
                    val userRef = db.collection("users").document(request.targetUserId)
                    if (userRef.get().await().exists()) {
                        userRef.update(
                            mapOf(
                                "globallyBanned" to true,
                                "suspensionReason" to "Admin banned: $cleanNote".take(200),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                    runCatching {
                        syncDeviceBanForTargetUser(
                            targetUserId = request.targetUserId,
                            targetName = request.targetName,
                            active = true,
                            reason = "Admin banned: $cleanNote",
                            actorUid = uid,
                            actorName = safeAdmin
                        )
                    }
                }
                SuspensionRequestStatus.APPROVED_TIMED -> {
                    val userRef = db.collection("users").document(request.targetUserId)
                    if (userRef.get().await().exists()) {
                        userRef.update(
                            mapOf(
                                "suspendedUntilMillis" to timedUntilMs,
                                "suspensionReason" to "Admin approved ${timedHours}h suspension: $cleanNote".take(200),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
                SuspensionRequestStatus.APPROVED_ACTION -> {
                    if (request.requestType == BusinessApprovalAction.REMOVE.requestType) {
                        adminRevokeBusinessAccount(
                            targetUserId = request.targetUserId,
                            targetName = request.targetName,
                            adminName = safeAdmin,
                            reason = cleanNote
                        )
                    }
                }
                SuspensionRequestStatus.DISMISSED_LIFTED -> {
                    runCatching {
                        syncDeviceBanForTargetUser(
                            targetUserId = request.targetUserId,
                            targetName = request.targetName,
                            active = false,
                            reason = "Admin lifted restriction: $cleanNote",
                            actorUid = uid,
                            actorName = safeAdmin
                        )
                    }
                }
                SuspensionRequestStatus.PENDING -> Unit
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // =========================================================================
    // GROUP DM ADMINISTRATOR CONTROLS (MUTE / BOUNCE 24H / BAN)
    // =========================================================================

    suspend fun sendDirectPresenceNotice(
        thread: DirectThread,
        senderName: String,
        senderTier: StaffTier,
        text: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val cleanText = text.trim().take(500)
        if (thread.id.isBlank() || cleanText.isBlank()) return Result.success(Unit)
        if (thread.voxOfficial ||
            !thread.participantIds.contains(uid) ||
            thread.hasAnyBlock() ||
            thread.isUserKicked(uid) ||
            thread.isBannedInGroup(uid) ||
            thread.isBouncedInGroup(uid) ||
            thread.isMutedInGroup(uid)
        ) {
            return Result.success(Unit)
        }
        return runCatching {
            val threadRef = db.collection("directThreads").document(thread.id)
            val msgRef = threadRef.collection("messages").document()
            val payload = mutableMapOf<String, Any>(
                "threadId" to thread.id,
                "participantIds" to thread.participantIds,
                "senderId" to uid,
                "senderName" to senderName.trim().ifBlank { "Member" }.take(40),
                "senderTier" to senderTier.name,
                "text" to cleanText,
                "messageType" to DirectMessage.TYPE_SUPPORT_HANDOFF,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (thread.companyOwnerId.isNotBlank()) {
                payload["companyOwnerId"] = thread.companyOwnerId
            }
            msgRef.set(payload).await()
            Unit
        }
    }

    private suspend fun postGroupDmModNotice(thread: DirectThread, text: String) {
        val uid = auth.currentUser?.uid ?: return
        val cleanText = text.trim().take(500)
        if (thread.id.isBlank() || cleanText.isBlank() || !thread.isGroup) return
        runCatching {
            val actorName = thread.participantNamesById[uid]?.trim()?.takeIf { it.isNotBlank() }
                ?: auth.currentUser?.displayName?.trim()?.takeIf { it.isNotBlank() }
                ?: "Moderator"
            val threadRef = db.collection("directThreads").document(thread.id)
            val msgRef = threadRef.collection("messages").document()
            val payload = mutableMapOf<String, Any>(
                "threadId" to thread.id,
                "participantIds" to thread.participantIds,
                "senderId" to uid,
                "senderName" to actorName.take(40),
                "senderTier" to StaffTier.USER.name,
                "text" to cleanText,
                "messageType" to DirectMessage.TYPE_SUPPORT_HANDOFF,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (thread.companyOwnerId.isNotBlank()) {
                payload["companyOwnerId"] = thread.companyOwnerId
            }
            msgRef.set(payload).await()
        }
    }

    suspend fun setGroupDmUserMuted(
        thread: DirectThread,
        targetUserId: String,
        targetName: String,
        mute: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/${thread.id}"
        return try {
            require(thread.isGroup) { "Group DM moderation is only available in group chats." }
            require(targetUserId.isNotBlank() && targetUserId != uid) { "You cannot mute yourself." }
            require(targetUserId != thread.effectiveGroupAdminId()) { "You cannot mute the Group DM Administrator." }
            val actorRealTier = resolveRealStaffTier(uid)
            val targetRealTier = resolveRealStaffTier(targetUserId)
            require(!targetRealTier.isAdmin()) { "Cannot mute an App Administrator." }
            require(!targetRealTier.isStaff() || actorRealTier.isAdmin()) {
                "Room Admins cannot mute VOX Support Staff or Admins."
            }
            if (!thread.isGroupAdmin(uid) && thread.isGroupSupport(targetUserId)) {
                return Result.failure(IllegalStateException("Group Support Staff cannot mute other Group Support Staff."))
            }
            val nextMuted = thread.mutedUserIds.toMutableSet().apply {
                if (mute) add(targetUserId) else remove(targetUserId)
            }.toList()
            db.collection("directThreads").document(thread.id).update(
                mapOf(
                    "mutedUserIds" to nextMuted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val safeName = targetName.trim().ifBlank { "Member" }.take(40)
            postGroupDmModNotice(
                thread = thread,
                text = if (mute) "$safeName was muted in this chat" else "$safeName was unmuted in this chat"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun bounceGroupDmUser(
        thread: DirectThread,
        targetUserId: String,
        targetName: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/${thread.id}"
        return try {
            require(thread.isGroup) { "Group DM bounce is only available in group chats." }
            require(targetUserId.isNotBlank() && targetUserId != uid) { "You cannot bounce yourself." }
            require(targetUserId != thread.effectiveGroupAdminId()) { "You cannot bounce the Group DM Administrator." }
            val actorRealTier = resolveRealStaffTier(uid)
            val targetRealTier = resolveRealStaffTier(targetUserId)
            require(!targetRealTier.isAdmin()) { "Cannot bounce an App Administrator." }
            require(!targetRealTier.isStaff() || actorRealTier.isAdmin()) {
                "Room Admins cannot remove VOX Support Staff or Admins."
            }
            if (!thread.isGroupAdmin(uid) && thread.isGroupSupport(targetUserId)) {
                return Result.failure(IllegalStateException("Group Support Staff cannot bounce other Group Support Staff."))
            }
            val untilMs = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
            val nextBouncedUntil = thread.bouncedUntilByUserId.toMutableMap().apply {
                put(targetUserId, untilMs)
            }
            val safeName = targetName.trim().ifBlank { "Member" }.take(40)
            val nextBouncedNames = thread.bouncedNamesByUserId.toMutableMap().apply {
                put(targetUserId, safeName)
            }
            db.collection("directThreads").document(thread.id).update(
                mapOf(
                    "bouncedUntilByUserId" to nextBouncedUntil,
                    "bouncedNamesByUserId" to nextBouncedNames,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            postGroupDmModNotice(
                thread = thread,
                text = "$safeName was bounced from this chat for 24 hours"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeGroupDmBounce(
        thread: DirectThread,
        targetUserId: String
    ): Result<Unit> {
        auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/${thread.id}"
        return try {
            require(thread.isGroup) { "Not a group DM." }
            val safeName = thread.bouncedNamesByUserId[targetUserId]?.trim()?.takeIf { it.isNotBlank() } ?: "Member"
            val nextBouncedUntil = thread.bouncedUntilByUserId.toMutableMap().apply {
                remove(targetUserId)
            }
            val nextBouncedNames = thread.bouncedNamesByUserId.toMutableMap().apply {
                remove(targetUserId)
            }
            db.collection("directThreads").document(thread.id).update(
                mapOf(
                    "bouncedUntilByUserId" to nextBouncedUntil,
                    "bouncedNamesByUserId" to nextBouncedNames,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            postGroupDmModNotice(
                thread = thread,
                text = "$safeName's bounce was removed"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun banGroupDmUser(
        thread: DirectThread,
        targetUserId: String,
        targetName: String,
        alsoRemoveFromParticipants: Boolean = false
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/${thread.id}"
        return try {
            require(thread.isGroup) { "Group DM ban is only available in group chats." }
            require(targetUserId.isNotBlank() && targetUserId != uid) { "You cannot ban yourself." }
            val actorRealTier = resolveRealStaffTier(uid)
            if (actorRealTier.isStaff()) {
                guardAppOwnerProtection(
                    targetUserId = targetUserId,
                    attemptedAction = "ban the App Owner from a Group DM",
                    actorTier = actorRealTier
                )?.let { return it }
            }
            val targetRealTier = resolveRealStaffTier(targetUserId)
            require(!targetRealTier.isAdmin()) { "Cannot remove or ban an App Administrator." }
            require(!targetRealTier.isStaff() || actorRealTier.isAdmin()) {
                "Room Admins cannot remove VOX Support Staff or Admins."
            }
            val nextBanned = (thread.bannedUserIds + targetUserId).distinct()
            val safeName = targetName.trim().ifBlank { "Member" }.take(40)
            val nextBannedNames = thread.bannedNamesByUserId.toMutableMap().apply {
                put(targetUserId, safeName)
            }
            val updates = mutableMapOf<String, Any>(
                "bannedUserIds" to nextBanned,
                "bannedNamesByUserId" to nextBannedNames,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val nextParticipants = if (alsoRemoveFromParticipants &&
                targetUserId != thread.companyOwnerId &&
                thread.participantIds.size > 1 &&
                thread.participantIds.contains(targetUserId)
            ) {
                val filtered = thread.participantIds.filter { it != targetUserId }
                updates["participantIds"] = filtered
                updates["participantNamesById"] = thread.participantNamesById.toMutableMap().apply {
                    remove(targetUserId)
                }
                updates["lastRemovedUserId"] = targetUserId
                if (thread.invitedByUserId.containsKey(targetUserId)) {
                    updates["invitedByUserId"] = thread.invitedByUserId.toMutableMap().apply {
                        remove(targetUserId)
                    }
                }
                filtered
            } else {
                thread.participantIds
            }
            db.collection("directThreads").document(thread.id).update(updates).await()
            postGroupDmModNotice(
                thread = thread.copy(participantIds = nextParticipants),
                text = "$safeName was banned from this chat"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun staffEditGroupDmName(
        thread: DirectThread,
        newGroupName: String,
        actorName: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/${thread.id}"
        val cleanTitle = newGroupName.trim().take(60)
        if (cleanTitle.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter a group name."))
        }
        val cleanActor = actorName.trim().ifBlank { "VOX Staff" }.take(40)
        return try {
            require(thread.isGroup) { "Only Group DMs can be renamed." }
            db.collection("directThreads").document(thread.id).update(
                mapOf(
                    "groupName" to cleanTitle,
                    "lastMessageText" to "Group renamed to \"$cleanTitle\" by $cleanActor",
                    "lastMessageSenderId" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun staffRemoveGroupDmMember(
        thread: DirectThread,
        targetUserId: String,
        targetName: String,
        actorName: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/${thread.id}"
        return try {
            require(thread.isGroup) { "Only Group DM members can be removed." }
            require(targetUserId.isNotBlank() && targetUserId != uid) { "Select another member to remove." }
            val actorRealTier = resolveRealStaffTier(uid)
            val targetRealTier = resolveRealStaffTier(targetUserId)
            guardAppOwnerProtection(
                targetUserId = targetUserId,
                attemptedAction = "remove the App Owner from a Group DM",
                actorName = actorName,
                actorTier = actorRealTier
            )?.let { return it }
            if (actorRealTier == StaffTier.SUPPORT && targetRealTier.isAdmin()) {
                return Result.failure(IllegalStateException("Staff cannot remove Administrators."))
            }
            if (thread.companyOwnerId.isNotBlank() && targetUserId == thread.companyOwnerId) {
                return Result.failure(IllegalStateException("Cannot remove the Business Account owner directly."))
            }
            val nextParticipants = thread.participantIds.filter { it != targetUserId }
            require(nextParticipants.isNotEmpty()) { "Cannot remove the last remaining member." }
            val nextNames = thread.participantNamesById.toMutableMap().apply { remove(targetUserId) }
            val safeTarget = targetName.trim().ifBlank { "Member" }.take(40)
            val safeActor = actorName.trim().ifBlank { "VOX Staff" }.take(40)
            val updates = mutableMapOf<String, Any>(
                "participantIds" to nextParticipants,
                "participantNamesById" to nextNames,
                "lastRemovedUserId" to targetUserId,
                "lastMessageText" to "$safeTarget was removed from the group by $safeActor",
                "lastMessageSenderId" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (thread.invitedByUserId.containsKey(targetUserId)) {
                updates["invitedByUserId"] = thread.invitedByUserId.toMutableMap().apply {
                    remove(targetUserId)
                }
            }
            db.collection("directThreads").document(thread.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Removes a user from a Group DM (for App Admins, Support Staff on non-Admins, Group DM Admins,
     * or the user who invited that member into the DM) or kicks/removes the other participant from
     * a 1-on-1 DM thread.
     */
    suspend fun removeUserFromDirectThread(
        thread: DirectThread,
        targetUserId: String,
        targetName: String,
        actorName: String,
        isAppAdmin: Boolean = false,
        actorTier: StaffTier? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/${thread.id}"
        return try {
            require(targetUserId.isNotBlank() && targetUserId != uid) { "Select another user to remove." }
            val resolvedActorTier = when {
                isAppAdmin -> StaffTier.ADMIN
                else -> resolveRealStaffTier(uid)
            }
            val targetRealTier = resolveRealStaffTier(targetUserId)
            if (resolvedActorTier.isStaff() || actorTier?.isStaff() == true) {
                guardAppOwnerProtection(
                    targetUserId = targetUserId,
                    attemptedAction = "remove the App Owner from a DM thread",
                    actorName = actorName,
                    actorTier = resolvedActorTier
                )?.let { return it }
            }
            if (resolvedActorTier == StaffTier.SUPPORT && targetRealTier.isAdmin()) {
                return Result.failure(IllegalStateException("Staff cannot remove Administrators."))
            }
            val safeTarget = targetName.trim().ifBlank { "Member" }.take(40)
            val safeActor = actorName.trim().ifBlank { "Member" }.take(40)
            if (thread.isGroup) {
                val canRemove = resolvedActorTier.isAdmin() ||
                    (resolvedActorTier == StaffTier.SUPPORT && !targetRealTier.isAdmin()) ||
                    thread.isGroupAdmin(uid) ||
                    thread.wasInvitedBy(targetUserId, uid)
                require(canRemove) {
                    "You do not have permission to remove this user from the group."
                }
                if (thread.companyOwnerId.isNotBlank() && targetUserId == thread.companyOwnerId) {
                    return Result.failure(IllegalStateException("Cannot remove the Business Account owner."))
                }
                val nextParticipants = thread.participantIds.filter { it != targetUserId }
                require(nextParticipants.isNotEmpty()) { "Cannot remove the last remaining member." }
                val nextNames = thread.participantNamesById.toMutableMap().apply { remove(targetUserId) }
                val updates = mutableMapOf<String, Any>(
                    "participantIds" to nextParticipants,
                    "participantNamesById" to nextNames,
                    "lastRemovedUserId" to targetUserId,
                    "lastMessageText" to "$safeTarget was removed from the group by $safeActor",
                    "lastMessageSenderId" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (thread.invitedByUserId.containsKey(targetUserId)) {
                    updates["invitedByUserId"] = thread.invitedByUserId.toMutableMap().apply {
                        remove(targetUserId)
                    }
                }
                db.collection("directThreads").document(thread.id).update(updates).await()
            } else {
                val updatedKicked = (thread.kickedUserIds + targetUserId).distinct()
                db.collection("directThreads").document(thread.id).update(
                    mapOf(
                        "kickedUserIds" to updatedKicked,
                        "lastMessageText" to "$safeTarget was removed from this DM by $safeActor",
                        "lastMessageSenderId" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Removes a DM thread from the user's inbox:
     * - For non-admin members of a multi-person Group DM, removes only the caller so the group stays intact.
     * - For 1-on-1 DMs or Group DM Admins, deletes the thread document.
     */
    suspend fun removeDirectThread(
        thread: DirectThread,
        actorName: String,
        isAppAdmin: Boolean = false
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/${thread.id}"
        return try {
            val safeActor = actorName.trim().ifBlank { "Member" }.take(40)
            if (thread.isGroup && !thread.isGroupAdmin(uid) && thread.participantIds.size > 1 && !isAppAdmin) {
                val nextParticipants = thread.participantIds.filter { it != uid }
                val nextNames = thread.participantNamesById.toMutableMap().apply { remove(uid) }
                db.collection("directThreads").document(thread.id).update(
                    mapOf(
                        "participantIds" to nextParticipants,
                        "participantNamesById" to nextNames,
                        "lastMessageText" to "$safeActor left the group",
                        "lastMessageSenderId" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                db.collection("directThreads").document(thread.id).delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun staffSetGroupDmDisabled(
        thread: DirectThread,
        disabled: Boolean,
        reason: String,
        actorName: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/${thread.id}"
        val cleanReason = reason.trim().ifBlank {
            if (disabled) "Policy violations detected by VOX Staff." else ""
        }.take(240)
        val cleanActor = actorName.trim().ifBlank { "VOX Staff" }.take(40)
        return try {
            require(thread.isGroup) { "Only Group DMs can be disabled." }
            db.collection("directThreads").document(thread.id).update(
                mapOf(
                    "groupDisabled" to disabled,
                    "groupDisabledReason" to if (disabled) cleanReason else "",
                    "groupDisabledByName" to if (disabled) cleanActor else "",
                    "lastMessageText" to if (disabled) {
                        "Group DM disabled by $cleanActor: ${cleanReason.take(120)}"
                    } else {
                        "Group DM re-enabled by $cleanActor"
                    },
                    "lastMessageSenderId" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun unbanGroupDmUser(
        thread: DirectThread,
        targetUserId: String
    ): Result<Unit> {
        auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/${thread.id}"
        return try {
            require(thread.isGroup) { "Not a group DM." }
            val safeName = thread.bannedNamesByUserId[targetUserId]?.trim()?.takeIf { it.isNotBlank() } ?: "Member"
            val nextBanned = thread.bannedUserIds.filter { it != targetUserId }
            val nextBannedNames = thread.bannedNamesByUserId.toMutableMap().apply {
                remove(targetUserId)
            }
            db.collection("directThreads").document(thread.id).update(
                mapOf(
                    "bannedUserIds" to nextBanned,
                    "bannedNamesByUserId" to nextBannedNames,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            postGroupDmModNotice(
                thread = thread,
                text = "$safeName was unbanned from this chat"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setGroupDmSupportStaff(
        thread: DirectThread,
        targetUserId: String,
        promote: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/${thread.id}"
        return try {
            require(thread.isGroup) { "Group Support Staff is only available in group DMs." }
            require(targetUserId.isNotBlank() && targetUserId != uid) { "Select another group member." }
            require(targetUserId != thread.effectiveGroupAdminId()) { "The Group DM Administrator already has full control." }
            if (promote) {
                val targetRealTier = resolveRealStaffTier(targetUserId)
                require(!targetRealTier.isStaff()) {
                    "VOX Support Staff and App Admins cannot be assigned as Group Support or Co-Admins."
                }
            }
            val nextSupport = thread.groupSupportIds.toMutableSet().apply {
                if (promote) add(targetUserId) else remove(targetUserId)
            }.toList()
            db.collection("directThreads").document(thread.id).update(
                mapOf(
                    "groupSupportIds" to nextSupport,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setGroupDmPttAllowed(
        thread: DirectThread,
        targetUserId: String,
        allowed: Boolean
    ): Result<Unit> {
        auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/${thread.id}"
        return try {
            require(thread.isGroup) { "PTT speaker selection is only available in group DMs." }
            require(targetUserId.isNotBlank()) { "Select a group member." }
            val nextAllowed = thread.pttAllowedUserIds.toMutableSet().apply {
                if (allowed) add(targetUserId) else remove(targetUserId)
            }.toList()
            val updates = mutableMapOf<String, Any>(
                "pttAllowedUserIds" to nextAllowed,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!allowed && thread.pttEnabledUserIds.contains(targetUserId)) {
                updates["pttEnabledUserIds"] = thread.pttEnabledUserIds.filter { it != targetUserId }
            }
            db.collection("directThreads").document(thread.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setGroupDmAdminTalking(
        threadId: String,
        talking: Boolean
    ): Result<Unit> {
        auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/$threadId"
        return try {
            db.collection("directThreads").document(threadId).update(
                mapOf(
                    "groupAdminTalking" to talking,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Group DM Admin (or VOX Staff) toggle to disable or re-enable Anonymous Mode ("Hide Name")
     * inside a Group DM. When disabled, members cannot hide their name on sent messages.
     */
    suspend fun setGroupDmAnonymousModeDisabled(
        thread: DirectThread,
        disabled: Boolean,
        actorName: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/${thread.id}"
        return try {
            require(thread.isGroup) { "Anonymous Mode settings are only available in Group DMs." }
            val safeActor = actorName.trim().ifBlank { "Group Admin" }.take(40)
            val statusSummary = if (disabled) {
                "🔒 $safeActor disabled Anonymous Mode in this Group DM."
            } else {
                "🔓 $safeActor enabled Anonymous Mode in this Group DM."
            }.take(300)
            db.collection("directThreads").document(thread.id).update(
                mapOf(
                    "anonymousModeDisabled" to disabled,
                    "lastMessageText" to statusSummary,
                    "lastMessageSenderId" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Group DM Admin (or VOX Staff) Urgent Alert: posts a high-visibility urgent alert card
     * inside the Group DM and updates the thread's alert fields so every member's phone receives
     * a high-priority ring/vibrate notification + foreground urgent alert dialog.
     */
    suspend fun sendGroupDmUrgentAlert(
        thread: DirectThread,
        senderName: String,
        senderTier: StaffTier,
        title: String,
        message: String,
        displayedSenderTier: StaffTier = senderTier
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/${thread.id}"
        return try {
            require(thread.isGroup) { "Urgent Group Alerts are only available in Group DMs." }
            require(!thread.groupDisabled || senderTier.isStaff()) {
                "This Group DM is currently disabled."
            }
            val cleanTitle = title.trim().ifBlank { "Urgent Group Alert" }.take(80)
            val cleanMessage = message.trim().take(300)
            require(cleanMessage.isNotEmpty()) { "Enter an urgent alert message to send to the group." }

            val safeSender = senderName.trim().ifBlank { "Group Admin" }.take(40)
            val now = System.currentTimeMillis()
            val unreadRecipients = thread.participantIds.filter { memberId ->
                memberId != uid && !thread.isBannedInGroup(memberId)
            }
            val previewText = "🚨 $cleanTitle: $cleanMessage".take(300)

            val msgRef = db.collection("directThreads").document(thread.id)
                .collection("messages").document()
            val msgPayload = mutableMapOf<String, Any>(
                "threadId" to thread.id,
                "participantIds" to thread.participantIds,
                "senderId" to uid,
                "senderName" to safeSender,
                "senderTier" to displayedSenderTier.name,
                "text" to "$cleanTitle\n$cleanMessage".take(500),
                "messageType" to DirectMessage.TYPE_GROUP_URGENT_ALERT,
                "hideSenderName" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (thread.companyOwnerId.isNotBlank()) {
                msgPayload["companyOwnerId"] = thread.companyOwnerId
            }

            val batch = db.batch()
            batch.set(msgRef, msgPayload)
            batch.update(
                db.collection("directThreads").document(thread.id),
                mapOf(
                    "lastGroupAlertTitle" to cleanTitle,
                    "lastGroupAlertMessage" to cleanMessage,
                    "lastGroupAlertSenderId" to uid,
                    "lastGroupAlertSenderName" to safeSender,
                    "lastGroupAlertAtMillis" to now,
                    "lastMessageText" to previewText,
                    "lastMessageSenderId" to uid,
                    "unreadByUserIds" to unreadRecipients,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Admin-only Custom Identity Disguise: lets the App Admin appear under any display name,
     * any hex username color, and any membership tier/role across profiles, rooms, and chats.
     * Passing empty strings clears the disguise and restores normal Admin identity.
     */
    suspend fun setAdminCustomIdentity(
        customDisplayName: String,
        customNameColorHex: String,
        customMembershipTier: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val cleanName = customDisplayName.trim().take(UsernamePolicy.MAX_LENGTH)
            val cleanColor = customNameColorHex.trim().uppercase().let { raw ->
                if (raw.isBlank()) ""
                else {
                    val withHash = if (raw.startsWith("#")) raw else "#$raw"
                    if (Regex("^#[0-9A-F]{6}$").matches(withHash)) withHash else ""
                }
            }
            val cleanTier = customMembershipTier.trim().uppercase().let { t ->
                if (t in listOf("", "FREE", "PRO", "VIP_PRO", "BUSINESS", "SUPPORT", "ADMIN")) t else ""
            }
            val isDisguiseActive = cleanName.isNotBlank() || cleanColor.isNotBlank() || cleanTier.isNotBlank()
            val effectiveCustomTier = when {
                !isDisguiseActive -> ""
                cleanTier.isBlank() || cleanTier == "ADMIN" -> "FREE"
                else -> cleanTier
            }

            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val realDisplayName = userSnap.getString("displayName").orEmpty().ifBlank { "Admin" }
            val realHandle = userSnap.getString("handle").orEmpty().ifBlank { "admin" }
            val realBio = userSnap.getString("bio").orEmpty().take(200)
            val realPhotoBase64 = userSnap.getString("photoBase64").orEmpty().let { if (it.length <= 140_000) it else "" }
            val realAvatarHex = userSnap.getString("avatarColorHex").orEmpty().ifBlank { "#0088FF" }

            userRef.update(
                mapOf(
                    "customDisplayName" to cleanName,
                    "customNameColorHex" to cleanColor,
                    "customMembershipTier" to effectiveCustomTier,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val dirRef = db.collection("userDirectory").document(uid)
            val dirSnap = dirRef.get().await()
            val shownName = if (isDisguiseActive) {
                cleanName.ifBlank { "VOX Member" }
            } else {
                realDisplayName
            }
            val shownHandle = if (isDisguiseActive) {
                shownName.lowercase()
                    .replace(Regex("[^a-z0-9_]"), "_")
                    .replace(Regex("_+"), "_")
                    .trim('_')
                    .take(24)
                    .let { if (it.length >= 2) it else "vox_member" }
            } else {
                realHandle
            }
            val shownBio = if (isDisguiseActive) "" else realBio
            val shownPhoto = if (isDisguiseActive) "" else realPhotoBase64

            if (dirSnap.exists()) {
                dirRef.update(
                    mapOf(
                        "displayName" to shownName,
                        "handle" to shownHandle,
                        "bio" to shownBio,
                        "photoBase64" to shownPhoto,
                        "customDisplayName" to cleanName,
                        "customNameColorHex" to cleanColor,
                        "customMembershipTier" to effectiveCustomTier,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                dirRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to shownName,
                        "handle" to shownHandle,
                        "bio" to shownBio,
                        "avatarColorHex" to realAvatarHex,
                        "photoBase64" to shownPhoto,
                        "staffTier" to StaffTier.ADMIN.name,
                        "customDisplayName" to cleanName,
                        "customNameColorHex" to cleanColor,
                        "customMembershipTier" to effectiveCustomTier,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            LiveDisplayNameRegistry.updateSingle(uid, shownName)
            val resolvedTier = when {
                !isDisguiseActive -> StaffTier.ADMIN
                effectiveCustomTier == "SUPPORT" -> StaffTier.SUPPORT
                else -> StaffTier.USER
            }
            LiveDisplayNameRegistry.setAdminDisguiseState(
                userId = uid,
                disguised = isDisguiseActive,
                effectiveTier = resolvedTier
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * VIP Pro Custom Username Color: allows active VIP Pro (and Business / Staff) members
     * to choose a custom username color from the approved palette (strictly excluding Red,
     * Green, and Purple which are reserved for Admin, Support, and Room Leaders).
     * Passing an empty string resets to the user's default role/membership color.
     */
    suspend fun setVipProNameColor(
        colorHex: String,
        currentStaffTier: StaffTier = StaffTier.USER
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val cleanColor = colorHex.trim().uppercase()
            require(isAllowedVipProNameColorHex(cleanColor)) {
                "VIP Pro username colors cannot be Red, Green, or Purple."
            }
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val profile = userSnap.toObject(UserProfile::class.java)
            val eligible = currentStaffTier.isStaff() ||
                (profile?.canChooseVipProNameColor(currentStaffTier) == true)
            require(eligible) {
                "Upgrade to VIP Pro to choose a custom username color."
            }

            userRef.update(
                mapOf(
                    "customNameColorHex" to cleanColor,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val dirRef = db.collection("userDirectory").document(uid)
            val dirSnap = dirRef.get().await()
            if (dirSnap.exists()) {
                dirRef.update(
                    mapOf(
                        "customNameColorHex" to cleanColor,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val realDisplayName = userSnap.getString("displayName").orEmpty().ifBlank { "Member" }
                val realHandle = userSnap.getString("handle").orEmpty().ifBlank { "member" }
                val realAvatarHex = userSnap.getString("avatarColorHex").orEmpty().ifBlank { "#0088FF" }
                val effectiveTier = profile?.effectiveProTier(currentStaffTier) ?: ProTier.FREE
                dirRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to realDisplayName,
                        "handle" to realHandle,
                        "avatarColorHex" to realAvatarHex,
                        "staffTier" to currentStaffTier.name,
                        "proMember" to (profile?.proMember == true),
                        "proExpiresAtMillis" to (profile?.proExpiresAtMillis ?: 0L),
                        "proLifetime" to (profile?.proLifetime == true),
                        "proTier" to effectiveTier.name,
                        "customNameColorHex" to cleanColor,
                        "tempNameColorUntilMillis" to (profile?.tempNameColorUntilMillis ?: 0L),
                        "tempVipBadgeUntilMillis" to (profile?.tempVipBadgeUntilMillis ?: 0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // =========================================================================
    // ADMIN & SUPPORT REFUNDS (AUTO-UNSUBSCRIBE + SUPPORT REPORT TO APP ADMINS)
    // =========================================================================

    fun observeRefundReports(): Flow<List<RefundReport>> = flow {
        val path = "refundReports"
        emitAll(
            db.collection("refundReports")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap -> snap.safeToObjects(RefundReport::class.java) }
                .catch { error ->
                    handleFirestoreError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAllCreatorSubscriptionsForStaff(): Flow<List<CreatorSubscription>> = flow {
        val path = "creatorSubscriptions"
        emitAll(
            db.collection("creatorSubscriptions")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap -> snap.safeToObjects(CreatorSubscription::class.java) }
                .catch { error ->
                    handleFirestoreError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAdminNotifications(): Flow<List<AdminNotification>> = flow {
        val path = "adminNotifications"
        emitAll(
            db.collection("adminNotifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap -> snap.safeToObjects(AdminNotification::class.java) }
                .catch { error ->
                    handleFirestoreError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun issueRefund(
        targetUserId: String,
        targetName: String,
        refundType: RefundType,
        itemLabel: String,
        amountCents: Long,
        transactionId: String = "",
        subscriptionId: String = "",
        dmPassId: String = "",
        reason: String,
        issuerName: String,
        issuerTier: StaffTier
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val reportRef = db.collection("refundReports").document()
        val path = reportRef.path
        return try {
            require(issuerTier == StaffTier.ADMIN || issuerTier == StaffTier.SUPPORT) {
                "Only App Admins and Support Staff can issue refunds."
            }
            val cleanReason = reason.trim().take(300)
            require(cleanReason.isNotEmpty()) { "Please enter a reason for the refund." }
            require(targetUserId.isNotBlank()) { "Select a user to refund." }
            val safeTargetName = targetName.trim().ifBlank { "Member" }.take(40)
            val safeIssuerName = issuerName.trim().ifBlank { "Staff" }.take(40)
            val safeItemLabel = itemLabel.trim().ifBlank { refundType.label }.take(100)
            val safeAmountCents = amountCents.coerceIn(0L, 100_000_000L)
            val nowMs = System.currentTimeMillis()
            var membershipRevoked = false
            var resolvedSubId = subscriptionId.trim().take(260)

            // 1. Auto-unsubscribe / revoke refunded membership (Admin/Support refunds always revoke active VOX/VIP membership)
            val revokeUserMembership: suspend () -> Boolean = {
                var revoked = false
                val userRef = db.collection("users").document(targetUserId)
                val targetSnap = userRef.get().await()
                if (targetSnap.exists()) {
                    val hasActiveMembership = targetSnap.getBoolean("proMember") == true ||
                        targetSnap.getBoolean("proLifetime") == true ||
                        ((targetSnap.get("proExpiresAtMillis") as? Number)?.toLong() ?: 0L) > nowMs
                    if (refundType == RefundType.VOX_PRO || hasActiveMembership) {
                        userRef.update(
                            mapOf(
                                "proMember" to false,
                                "proTier" to ProTier.FREE.name,
                                "proExpiresAtMillis" to 0L,
                                "proLifetime" to false,
                                "customNameColorHex" to "",
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                        revoked = true
                        runCatching {
                            val dirRef = db.collection("userDirectory").document(targetUserId)
                            if (dirRef.get().await().exists()) {
                                dirRef.update(
                                    mapOf(
                                        "proMember" to false,
                                        "proTier" to ProTier.FREE.name,
                                        "proExpiresAtMillis" to 0L,
                                        "proLifetime" to false,
                                        "customNameColorHex" to "",
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                ).await()
                            }
                        }
                    }
                }
                revoked
            }

            when (refundType) {
                RefundType.VOX_PRO -> {
                    membershipRevoked = revokeUserMembership()
                }
                RefundType.CREATOR_SUBSCRIPTION -> {
                    if (resolvedSubId.isNotBlank()) {
                        val subRef = db.collection("creatorSubscriptions").document(resolvedSubId)
                        if (subRef.get().await().exists()) {
                            subRef.update(
                                mapOf(
                                    "active" to false,
                                    "expiresAtMillis" to 0L,
                                    "refunded" to true,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                            membershipRevoked = true
                        }
                    } else {
                        // Find and revoke all active creator subscriptions for this user
                        val activeSubs = db.collection("creatorSubscriptions")
                            .whereEqualTo("subscriberId", targetUserId)
                            .get().await().documents
                        activeSubs.forEach { doc ->
                            val isActive = doc.getBoolean("active") == true
                            if (isActive) {
                                doc.reference.update(
                                    mapOf(
                                        "active" to false,
                                        "expiresAtMillis" to 0L,
                                        "refunded" to true,
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                ).await()
                                if (resolvedSubId.isBlank()) resolvedSubId = doc.id
                                membershipRevoked = true
                            }
                        }
                    }
                    if (revokeUserMembership()) membershipRevoked = true
                }
                RefundType.PAID_DM -> {
                    val targetPassId = dmPassId.trim().take(260)
                    if (targetPassId.isNotBlank()) {
                        val passRef = db.collection("dmAccessPasses").document(targetPassId)
                        if (passRef.get().await().exists()) {
                            passRef.update(
                                mapOf(
                                    "active" to false,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                            resolvedSubId = targetPassId
                            membershipRevoked = true
                        }
                    } else {
                        val passes = db.collection("dmAccessPasses")
                            .whereEqualTo("senderId", targetUserId)
                            .get().await().documents
                        passes.forEach { doc ->
                            if (doc.getBoolean("active") == true) {
                                doc.reference.update(
                                    mapOf(
                                        "active" to false,
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                ).await()
                                if (resolvedSubId.isBlank()) resolvedSubId = doc.id
                                membershipRevoked = true
                            }
                        }
                    }
                    if (revokeUserMembership()) membershipRevoked = true
                }
                RefundType.POINTS_TRANSACTION -> {
                    membershipRevoked = revokeUserMembership()
                }
            }

            // 2. Mark linked transaction as refunded if provided
            val cleanTxId = transactionId.trim().take(128)
            if (cleanTxId.isNotBlank()) {
                runCatching {
                    val txRef = db.collection("pointTransactions").document(cleanTxId)
                    if (txRef.get().await().exists()) {
                        txRef.update(
                            mapOf(
                                "refunded" to true,
                                "refundedAtMillis" to nowMs,
                                "refundedById" to uid,
                                "refundedByName" to safeIssuerName,
                                "refundReason" to cleanReason
                            )
                        ).await()
                    }
                }
            }

            // 3. Write Refund Report record (and alert App Admins if issued by Support Staff)
            val isSupportIssuer = issuerTier == StaffTier.SUPPORT
            val batch = db.batch()
            batch.set(
                reportRef,
                mapOf(
                    "targetUserId" to targetUserId,
                    "targetName" to safeTargetName,
                    "refundType" to refundType.name,
                    "itemLabel" to safeItemLabel,
                    "amountCents" to safeAmountCents,
                    "transactionId" to cleanTxId,
                    "subscriptionId" to resolvedSubId,
                    "membershipRevoked" to membershipRevoked,
                    "reason" to cleanReason,
                    "issuedById" to uid,
                    "issuedByName" to safeIssuerName,
                    "issuedByTier" to issuerTier.name,
                    "reportedToAdmins" to isSupportIssuer,
                    "acknowledgedByAdmin" to !isSupportIssuer,
                    "acknowledgedByAdminName" to if (!isSupportIssuer) safeIssuerName else "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (isSupportIssuer) {
                val notifRef = db.collection("adminNotifications").document()
                val amountLabel = formatUsdCents(safeAmountCents)
                val revokeText = if (membershipRevoked) " Membership was automatically unsubscribed." else ""
                batch.set(
                    notifRef,
                    mapOf(
                        "type" to AdminNotificationType.SUPPORT_REFUND_REPORT.name,
                        "title" to "Support Refund Report: $safeTargetName".take(120),
                        "message" to "$safeIssuerName (Support) refunded $safeItemLabel ($amountLabel) for $safeTargetName. Reason: $cleanReason.$revokeText".take(500),
                        "createdById" to uid,
                        "createdByName" to safeIssuerName,
                        "targetUserId" to targetUserId,
                        "targetName" to safeTargetName,
                        "referenceId" to reportRef.id,
                        "countValue" to 1,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun acknowledgeRefundReport(
        reportId: String,
        adminName: String
    ): Result<Unit> {
        auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "refundReports/$reportId"
        return try {
            val safeAdmin = adminName.trim().ifBlank { "Admin" }.take(40)
            db.collection("refundReports").document(reportId).update(
                mapOf(
                    "acknowledgedByAdmin" to true,
                    "acknowledgedByAdminName" to safeAdmin,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAdminNotificationRead(notifId: String): Result<Unit> {
        auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "adminNotifications/$notifId"
        return try {
            db.collection("adminNotifications").document(notifId).update(
                mapOf(
                    "read" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // =========================================================================
    // APP PERK GRANTS (ADMINS & SUPPORT + 30-PERKS-IN-5-DAYS ALERT TO ADMINS)
    // =========================================================================

    fun observePerkGrants(): Flow<List<PerkGrant>> = flow {
        val path = "perkGrants"
        emitAll(
            db.collection("perkGrants")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(150)
                .snapshots()
                .map { snap -> snap.safeToObjects(PerkGrant::class.java) }
                .catch { error ->
                    handleFirestoreError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    // =========================================================================
    // DAILY USAGE LIMIT HITS (DETERMINISTIC {uid}_{limitType}_{YYYY-MM-DD} ADMIN LOG)
    // =========================================================================

    fun observeUsageLimitHits(): Flow<List<UsageLimitHit>> = flow {
        val path = "usageLimitHits"
        emitAll(
            db.collection("usageLimitHits")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(500)
                .snapshots()
                .map { snap -> snap.safeToObjects(UsageLimitHit::class.java) }
                .catch { error ->
                    handleFirestoreError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun deleteUsageLimitHit(hitId: String): Result<Unit> {
        val safeId = hitId.trim()
        if (safeId.isBlank()) return Result.failure(IllegalArgumentException("Missing hit ID"))
        val path = "usageLimitHits/$safeId"
        return try {
            db.collection("usageLimitHits").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    data class PerkGrantOutcome(
        val supportTotal5d: Int = 0,
        val staffProPackages5d: Int = 0,
        val staffPoints5d: Long = 0L,
        val proAlertTriggered: Boolean = false,
        val pointsAlertTriggered: Boolean = false
    )

    private suspend fun logSupportSelfPerkUsage(
        staffName: String,
        perkType: AppPerkType,
        detail: String
    ) {
        val uid = auth.currentUser?.uid ?: return
        val safeName = staffName.trim().ifBlank { "Support" }.take(40)
        val nowMs = System.currentTimeMillis()
        runCatching {
            db.collection("perkGrants").document().set(
                mapOf(
                    "targetUserId" to uid,
                    "targetName" to safeName,
                    "perkType" to perkType.name,
                    "perkLabel" to perkType.label.take(80),
                    "perkDetail" to detail.take(120),
                    "reason" to "Support Staff free app perk usage",
                    "grantedById" to uid,
                    "grantedByName" to safeName,
                    "grantedByTier" to StaffTier.SUPPORT.name,
                    "pointsAmount" to 0L,
                    "selfUsage" to true,
                    "createdAtMillis" to nowMs,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun grantAppPerk(
        targetUserId: String,
        targetName: String,
        perkType: AppPerkType,
        detailValue: String = "",
        pointsAmount: Long = 5L,
        reason: String = "",
        granterName: String,
        granterTier: StaffTier
    ): Result<PerkGrantOutcome> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val grantRef = db.collection("perkGrants").document()
        val path = grantRef.path
        return try {
            require(granterTier == StaffTier.ADMIN || granterTier == StaffTier.SUPPORT) {
                "Only App Admins and Support Staff can grant app perks."
            }
            require(targetUserId.isNotBlank()) { "Select a user to receive this perk." }
            guardAppOwnerProtection(
                targetUserId = targetUserId,
                attemptedAction = "modify the App Owner's account perks (${perkType.name})",
                actorName = granterName,
                actorTier = granterTier
            )?.exceptionOrNull()?.let { return Result.failure(it) }
            val safeTargetName = targetName.trim().ifBlank { "Member" }.take(40)
            val safeGranterName = granterName.trim().ifBlank { "Staff" }.take(40)
            val safeReason = reason.trim().take(300)
            val nowMs = System.currentTimeMillis()

            val userRef = db.collection("users").document(targetUserId)
            val userSnap = userRef.get().await()
            require(userSnap.exists()) { "Selected user profile was not found." }
            val userProfile = userSnap.toObject(UserProfile::class.java) ?: UserProfile(userId = targetUserId)

            val userUpdates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            val dirUpdates = mutableMapOf<String, Any>()
            val resolvedDetail: String
            var resolvedPerkLabel = perkType.label
            var grantedPoints = 0L

            when (perkType) {
                AppPerkType.UNLIMITED_MEDIA_PASS -> {
                    // Format: "PTT,VOICE,VIDEO|DAYS:7" or "VOICE,VIDEO|FOREVER"
                    val parts = detailValue.split("|")
                    val scopeTokens = parts.getOrNull(0)
                        ?.split(",")
                        ?.map { it.trim().uppercase() }
                        ?.filter { it.isNotBlank() }
                        ?.toSet()
                        .orEmpty()
                        .ifEmpty { setOf("PTT", "VOICE", "VIDEO") }
                    val durToken = parts.getOrNull(1)?.trim()?.uppercase().orEmpty().ifBlank { "DAYS:7" }
                    val isForever = durToken == "FOREVER"
                    val customDays = durToken.removePrefix("DAYS:").toIntOrNull()?.coerceIn(1, 3650) ?: 7
                    val durationMs = customDays.toLong() * 24L * 60L * 60L * 1000L

                    val nextPasses = userProfile.unlimitedMediaPasses.toMutableMap()
                    val grantedLabels = mutableListOf<String>()

                    fun applyPass(key: String, label: String) {
                        val existingUntil = nextPasses[key] ?: 0L
                        val nextUntil = if (isForever) {
                            UserProfile.UNLIMITED_MEDIA_FOREVER_MILLIS
                        } else if (UserProfile.isUnlimitedPassForever(existingUntil)) {
                            existingUntil
                        } else {
                            maxOf(nowMs, existingUntil) + durationMs
                        }
                        nextPasses[key] = nextUntil
                        grantedLabels.add(label)
                    }

                    if ("PTT" in scopeTokens) applyPass(UserProfile.MEDIA_KEY_PTT, "PTT")
                    if ("VOICE" in scopeTokens) applyPass(UserProfile.MEDIA_KEY_VOICE, "Voice")
                    if ("VIDEO" in scopeTokens) applyPass(UserProfile.MEDIA_KEY_VIDEO, "Video")
                    if (grantedLabels.isEmpty()) {
                        applyPass(UserProfile.MEDIA_KEY_PTT, "PTT")
                        applyPass(UserProfile.MEDIA_KEY_VOICE, "Voice")
                        applyPass(UserProfile.MEDIA_KEY_VIDEO, "Video")
                    }

                    userUpdates["unlimitedMediaPasses"] = nextPasses
                    val durLabel = when {
                        isForever -> "Forever"
                        customDays == 1 -> "1 Day"
                        customDays == 7 -> "1 Week (7 Days)"
                        customDays == 30 -> "1 Month (30 Days)"
                        else -> "$customDays Days"
                    }
                    resolvedPerkLabel = "Unlimited ${grantedLabels.joinToString(" + ")}"
                    resolvedDetail = "${grantedLabels.joinToString(", ")} · $durLabel"
                }
                AppPerkType.VOX_PRO_TRIAL -> {
                    val durToken = detailValue.trim().uppercase().ifBlank { "DAYS:3" }
                    val isForever = durToken == "FOREVER"
                    val customDays = durToken.removePrefix("DAYS:").toIntOrNull()?.coerceIn(1, 3650) ?: 3
                    val currentTier = userProfile.effectiveProTier()
                    val nextTier = if (currentTier.ordinal > ProTier.PRO.ordinal) currentTier else ProTier.PRO
                    userUpdates["proMember"] = true
                    userUpdates["proTier"] = nextTier.name
                    dirUpdates["proMember"] = true
                    dirUpdates["proTier"] = nextTier.name
                    if (isForever) {
                        userUpdates["proLifetime"] = true
                        dirUpdates["proLifetime"] = true
                        resolvedPerkLabel = "VOX Pro (Forever Pass)"
                        resolvedDetail = "${nextTier.label} · Forever"
                    } else {
                        val baseMs = maxOf(nowMs, userProfile.proExpiresAtMillis)
                        val nextExpiry = baseMs + customDays.toLong() * 24L * 60L * 60L * 1000L
                        userUpdates["proExpiresAtMillis"] = nextExpiry
                        dirUpdates["proExpiresAtMillis"] = nextExpiry
                        val durLabel = when (customDays) {
                            1 -> "1 Day"
                            7 -> "1 Week (7 Days)"
                            30 -> "1 Month (30 Days)"
                            else -> "$customDays Days"
                        }
                        resolvedPerkLabel = "VOX Pro Trial ($durLabel)"
                        resolvedDetail = "${nextTier.label} · $durLabel"
                    }
                }
                AppPerkType.VOX_PRO_30D -> {
                    val baseMs = maxOf(nowMs, userProfile.proExpiresAtMillis)
                    val nextExpiry = baseMs + 30L * 24L * 60L * 60L * 1000L
                    val currentTier = userProfile.effectiveProTier()
                    val nextTier = if (currentTier.ordinal > ProTier.PRO.ordinal) currentTier else ProTier.PRO
                    userUpdates["proMember"] = true
                    userUpdates["proTier"] = nextTier.name
                    userUpdates["proExpiresAtMillis"] = nextExpiry
                    dirUpdates["proMember"] = true
                    dirUpdates["proTier"] = nextTier.name
                    dirUpdates["proExpiresAtMillis"] = nextExpiry
                    resolvedDetail = "30 days added (${nextTier.label})"
                }
                AppPerkType.VOX_PRO_LIFETIME -> {
                    val currentTier = userProfile.effectiveProTier()
                    val nextTier = if (currentTier.ordinal > ProTier.PRO.ordinal) currentTier else ProTier.PRO
                    userUpdates["proMember"] = true
                    userUpdates["proTier"] = nextTier.name
                    userUpdates["proLifetime"] = true
                    dirUpdates["proMember"] = true
                    dirUpdates["proTier"] = nextTier.name
                    dirUpdates["proLifetime"] = true
                    resolvedDetail = "Lifetime ${nextTier.label}"
                }
                AppPerkType.VIP_PRO_30D -> {
                    val baseMs = maxOf(nowMs, userProfile.proExpiresAtMillis)
                    val nextExpiry = baseMs + 30L * 24L * 60L * 60L * 1000L
                    userUpdates["proMember"] = true
                    userUpdates["proTier"] = ProTier.VIP_PRO.name
                    userUpdates["proExpiresAtMillis"] = nextExpiry
                    dirUpdates["proMember"] = true
                    dirUpdates["proTier"] = ProTier.VIP_PRO.name
                    dirUpdates["proExpiresAtMillis"] = nextExpiry
                    resolvedDetail = "30 days VIP Pro (up to 25-user Group DMs & 10 sub-accounts)"
                }
                AppPerkType.SPOTLIGHT_FRAME_24H -> {
                    val color = SpotlightFrameColor.fromHex(detailValue)
                    val untilMs = nowMs + SpotlightFrameColor.DURATION_MS
                    userUpdates["spotlightFrameUntilMillis"] = untilMs
                    userUpdates["spotlightFrameColorHex"] = color.primaryHex
                    dirUpdates["spotlightFrameUntilMillis"] = untilMs
                    dirUpdates["spotlightFrameColorHex"] = color.primaryHex
                    resolvedDetail = "${color.label} (24h)"
                }
                AppPerkType.PTT_THEME -> {
                    val theme = PttThemeStyle.fromRaw(detailValue)
                    val updatedOwned = (userProfile.ownedPttThemes + theme.id).distinct()
                    userUpdates["ownedPttThemes"] = updatedOwned
                    userUpdates["selectedPttTheme"] = theme.id
                    resolvedDetail = theme.label
                }
                AppPerkType.PTT_CHIRP -> {
                    val chirp = PttChirpStyle.fromRaw(detailValue)
                    val updatedOwned = (userProfile.ownedPttChirps + chirp.id).distinct()
                    userUpdates["ownedPttChirps"] = updatedOwned
                    userUpdates["selectedPttChirp"] = chirp.id
                    resolvedDetail = chirp.label
                }
                AppPerkType.BONUS_POINTS -> {
                    val safePts = pointsAmount.coerceIn(1L, 10_000L)
                    grantedPoints = safePts
                    val nextBalance = (userProfile.pointsBalance + safePts).coerceAtMost(1_000_000L)
                    userUpdates["pointsBalance"] = nextBalance
                    resolvedDetail = "+$safePts pts (new balance: $nextBalance pts)"
                }
                AppPerkType.PROFILE_VIEWERS_24H -> {
                    val untilMs = nowMs + ProfileViewRecord.UNLOCK_DURATION_MS
                    userUpdates["profileViewersUnlockedUntilMillis"] = untilMs
                    resolvedDetail = "Unlocked 24h"
                }
                AppPerkType.PROFILE_BOOST_24H -> {
                    val untilMs = nowMs + 24L * 60L * 60L * 1000L
                    userUpdates["profileBoostedUntilMillis"] = untilMs
                    dirUpdates["profileBoostedUntilMillis"] = untilMs
                    resolvedDetail = "Top of Discovery (24h)"
                }
                AppPerkType.PTT_MINUTES_PACK -> {
                    val pack = MinutePackType.fromRaw(detailValue) ?: MinutePackType.PTT_100
                    userUpdates["bonusPttSeconds"] = FieldValue.increment(pack.bonusPttSeconds)
                    if (pack.bonusVoiceSeconds > 0L) {
                        userUpdates["bonusVoiceSeconds"] = FieldValue.increment(pack.bonusVoiceSeconds)
                    }
                    if (pack.includesCustomNameColorWeek) {
                        val nextColor = maxOf(nowMs, userProfile.tempNameColorUntilMillis) + MinutePackType.BONUS_PERK_DURATION_MS
                        userUpdates["tempNameColorUntilMillis"] = nextColor
                        dirUpdates["tempNameColorUntilMillis"] = nextColor
                    }
                    if (pack.includesVipBadgeWeek) {
                        val nextVip = maxOf(nowMs, userProfile.tempVipBadgeUntilMillis) + MinutePackType.BONUS_PERK_DURATION_MS
                        userUpdates["tempVipBadgeUntilMillis"] = nextVip
                        dirUpdates["tempVipBadgeUntilMillis"] = nextVip
                    }
                    resolvedPerkLabel = pack.title
                    resolvedDetail = pack.perkSummary.take(120)
                }
                AppPerkType.VOICE_MINUTES_PACK -> {
                    val pack = MinutePackType.fromRaw(detailValue) ?: MinutePackType.VOICE_100
                    userUpdates["bonusVoiceSeconds"] = FieldValue.increment(pack.bonusVoiceSeconds)
                    if (pack.bonusPttSeconds > 0L) {
                        userUpdates["bonusPttSeconds"] = FieldValue.increment(pack.bonusPttSeconds)
                    }
                    if (pack.includesCustomNameColorWeek) {
                        val nextColor = maxOf(nowMs, userProfile.tempNameColorUntilMillis) + MinutePackType.BONUS_PERK_DURATION_MS
                        userUpdates["tempNameColorUntilMillis"] = nextColor
                        dirUpdates["tempNameColorUntilMillis"] = nextColor
                    }
                    resolvedPerkLabel = pack.title
                    resolvedDetail = pack.perkSummary.take(120)
                }
                AppPerkType.TEMP_NAME_COLOR_7D -> {
                    val nextColor = maxOf(nowMs, userProfile.tempNameColorUntilMillis) + MinutePackType.BONUS_PERK_DURATION_MS
                    userUpdates["tempNameColorUntilMillis"] = nextColor
                    dirUpdates["tempNameColorUntilMillis"] = nextColor
                    resolvedDetail = "Custom Name Color unlocked for 7 days"
                }
                AppPerkType.TEMP_VIP_BADGE_7D -> {
                    val nextVip = maxOf(nowMs, userProfile.tempVipBadgeUntilMillis) + MinutePackType.BONUS_PERK_DURATION_MS
                    userUpdates["tempVipBadgeUntilMillis"] = nextVip
                    dirUpdates["tempVipBadgeUntilMillis"] = nextVip
                    resolvedDetail = "VIP Badge displayed next to name for 7 days"
                }
                AppPerkType.POST_BOOST_24H,
                AppPerkType.REEL_BOOST_24H,
                AppPerkType.DM_BANNER_24H,
                AppPerkType.PRIORITY_CHIRP -> {
                    resolvedDetail = detailValue.ifBlank { perkType.label }
                }
            }

            userRef.update(userUpdates).await()
            if (dirUpdates.isNotEmpty()) {
                dirUpdates["updatedAt"] = FieldValue.serverTimestamp()
                runCatching {
                    val dirRef = db.collection("userDirectory").document(targetUserId)
                    if (dirRef.get().await().exists()) {
                        dirRef.update(dirUpdates).await()
                    }
                }
            }

            val isSelf = targetUserId == uid
            grantRef.set(
                mapOf(
                    "targetUserId" to targetUserId,
                    "targetName" to safeTargetName,
                    "perkType" to perkType.name,
                    "perkLabel" to resolvedPerkLabel.take(80),
                    "perkDetail" to resolvedDetail.take(120),
                    "reason" to safeReason,
                    "grantedById" to uid,
                    "grantedByName" to safeGranterName,
                    "grantedByTier" to granterTier.name,
                    "pointsAmount" to grantedPoints,
                    "selfUsage" to isSelf,
                    "createdAtMillis" to nowMs,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val perkDuration = when (perkType) {
                AppPerkType.VOX_PRO_30D, AppPerkType.VIP_PRO_30D -> "30 Days"
                AppPerkType.VOX_PRO_LIFETIME -> "Lifetime"
                AppPerkType.SPOTLIGHT_FRAME_24H, AppPerkType.PROFILE_VIEWERS_24H,
                AppPerkType.PROFILE_BOOST_24H, AppPerkType.POST_BOOST_24H,
                AppPerkType.REEL_BOOST_24H, AppPerkType.DM_BANNER_24H -> "24h"
                AppPerkType.BONUS_POINTS -> "+$grantedPoints pts"
                AppPerkType.UNLIMITED_MEDIA_PASS, AppPerkType.VOX_PRO_TRIAL -> resolvedDetail.take(40)
                else -> resolvedDetail.take(40)
            }
            recordStaffActionLog(
                category = StaffAuditCategory.PERK_TIER,
                actionType = "PERK_GRANT",
                actionLabel = "Granted ${resolvedPerkLabel}".take(80),
                actorId = uid,
                actorName = safeGranterName,
                actorTier = granterTier,
                targetUserId = targetUserId,
                targetName = safeTargetName,
                durationLabel = perkDuration,
                reason = safeReason.ifBlank { resolvedDetail.ifBlank { perkType.label } }
            )

            var support5dCount = 0
            var staffProPackages5d = 0
            var staffPoints5d = 0L
            var proAlertTriggered = false
            var pointsAlertTriggered = false

            if (granterTier == StaffTier.SUPPORT && !isSelf) {
                val cutoffMs = nowMs - PerkGrant.SUPPORT_ALERT_WINDOW_MS
                val supportGrants = db.collection("perkGrants")
                    .whereEqualTo("grantedByTier", StaffTier.SUPPORT.name)
                    .get().await().documents
                    .mapNotNull { runCatching { it.toObject(PerkGrant::class.java) }.getOrNull() }
                    .filter { !it.isSelfPerkUsage() && it.effectiveTimestampMillis() >= cutoffMs }

                support5dCount = supportGrants.size
                val myRecentGrants = supportGrants.filter { it.grantedById == uid }
                staffProPackages5d = myRecentGrants.count { it.perkTypeEnum().isProPackage() }
                staffPoints5d = myRecentGrants
                    .filter { it.perkTypeEnum() == AppPerkType.BONUS_POINTS }
                    .sumOf { it.effectivePointsAmount() }

                // Alert 1: 5+ Pro packages given in a 5-day period
                if (perkType.isProPackage() && staffProPackages5d >= PerkGrant.SUPPORT_PRO_PACKAGE_THRESHOLD) {
                    proAlertTriggered = true
                    db.collection("adminNotifications").document().set(
                        mapOf(
                            "type" to AdminNotificationType.SUPPORT_PRO_PACKAGES_5_IN_5D.name,
                            "title" to "Support Pro Package Alert: $safeGranterName ($staffProPackages5d in 5d)".take(120),
                            "message" to "$safeGranterName has given out $staffProPackages5d Pro packages in the last 5 days (alert threshold: ${PerkGrant.SUPPORT_PRO_PACKAGE_THRESHOLD}). Latest: ${perkType.label} to $safeTargetName.".take(500),
                            "createdById" to uid,
                            "createdByName" to safeGranterName,
                            "targetUserId" to targetUserId,
                            "targetName" to safeTargetName,
                            "referenceId" to grantRef.id,
                            "countValue" to staffProPackages5d.coerceAtMost(100_000),
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }

                // Alert 2: More than 50 points given in a 5-day period
                if (perkType == AppPerkType.BONUS_POINTS && staffPoints5d > PerkGrant.SUPPORT_POINTS_THRESHOLD) {
                    pointsAlertTriggered = true
                    db.collection("adminNotifications").document().set(
                        mapOf(
                            "type" to AdminNotificationType.SUPPORT_POINTS_50_IN_5D.name,
                            "title" to "Support Points Alert: $safeGranterName ($staffPoints5d pts in 5d)".take(120),
                            "message" to "$safeGranterName has given out $staffPoints5d points in the last 5 days (alert threshold: over ${PerkGrant.SUPPORT_POINTS_THRESHOLD} pts). Latest: +$grantedPoints pts to $safeTargetName.".take(500),
                            "createdById" to uid,
                            "createdByName" to safeGranterName,
                            "targetUserId" to targetUserId,
                            "targetName" to safeTargetName,
                            "referenceId" to grantRef.id,
                            "countValue" to staffPoints5d.coerceAtMost(100_000L).toInt(),
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }

                // Alert 3: Total 30+ perks in 5 days across Support
                if (support5dCount >= PerkGrant.SUPPORT_ALERT_THRESHOLD &&
                    (support5dCount == PerkGrant.SUPPORT_ALERT_THRESHOLD || support5dCount % 5 == 0)
                ) {
                    db.collection("adminNotifications").document().set(
                        mapOf(
                            "type" to AdminNotificationType.SUPPORT_PERK_THRESHOLD_30_IN_5D.name,
                            "title" to "Support Perk Alert: $support5dCount Perks in 5 Days".take(120),
                            "message" to "Support Staff have granted $support5dCount app perks in total over the last 5 days (threshold: ${PerkGrant.SUPPORT_ALERT_THRESHOLD}). Latest: $safeGranterName granted ${perkType.label} to $safeTargetName.".take(500),
                            "createdById" to uid,
                            "createdByName" to safeGranterName,
                            "targetUserId" to targetUserId,
                            "targetName" to safeTargetName,
                            "referenceId" to grantRef.id,
                            "countValue" to support5dCount,
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            if (!isSelf) {
                val giftDisplayName = when (perkType) {
                    AppPerkType.BONUS_POINTS -> "+$grantedPoints VOX Points"
                    AppPerkType.PTT_THEME -> "PTT Theme: $resolvedDetail"
                    AppPerkType.PTT_CHIRP -> "Walkie Chirp: $resolvedDetail"
                    AppPerkType.SPOTLIGHT_FRAME_24H -> "Spotlight Frame ($resolvedDetail)"
                    AppPerkType.UNLIMITED_MEDIA_PASS -> "$resolvedPerkLabel ($resolvedDetail)"
                    else -> resolvedPerkLabel
                }
                sendGiftReceivedDmRelay(
                    recipientUserId = targetUserId,
                    recipientName = safeTargetName,
                    giftName = giftDisplayName,
                    senderName = safeGranterName,
                    recipientColorHex = userProfile.avatarColorHex.ifBlank { "#14B8A6" }
                )
            }
            Result.success(
                PerkGrantOutcome(
                    supportTotal5d = support5dCount,
                    staffProPackages5d = staffProPackages5d,
                    staffPoints5d = staffPoints5d,
                    proAlertTriggered = proAlertTriggered,
                    pointsAlertTriggered = pointsAlertTriggered
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- 26-28. VIP PRO COMPANY SUB-ACCOUNTS, SUPERVISORS, WORK ORDERS, EMPLOYEE REQUESTS & DND ---

    private fun generateSubAccountCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val sb = StringBuilder("EMP_")
        repeat(6) {
            sb.append(alphabet[(Math.random() * alphabet.length).toInt().coerceIn(0, alphabet.lastIndex)])
        }
        return sb.toString()
    }

    suspend fun ensureOrCreateCompanyGroupThread(
        ownerProfile: UserProfile,
        ownerTier: StaffTier,
        companyName: String
    ): Result<String> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val threadId = "company_$uid"
        val path = "directThreads/$threadId"
        return try {
            val ref = db.collection("directThreads").document(threadId)
            val snap = ref.get().await()
            val cleanCompany = companyName.trim().ifBlank { "${ownerProfile.effectiveDisplayName()} HQ" }.take(60)
            if (snap.exists()) {
                val existingName = snap.getString("groupName").orEmpty()
                if (existingName.isBlank() && cleanCompany.isNotBlank()) {
                    ref.update(
                        mapOf(
                            "groupName" to cleanCompany,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                return Result.success(threadId)
            }
            val ownerName = ownerProfile.effectiveDisplayName().ifBlank { "Owner" }.take(40)
            val ownerColor = ownerProfile.avatarColorHex.ifBlank { "#0088FF" }
            ref.set(
                mapOf(
                    "participantIds" to listOf(uid),
                    "isGroup" to true,
                    "groupName" to cleanCompany,
                    "groupAdminId" to uid,
                    "companyOwnerId" to uid,
                    "groupSupervisorIds" to emptyList<String>(),
                    "groupSupportIds" to emptyList<String>(),
                    "participantNamesById" to mapOf(uid to ownerName),
                    "userAId" to uid,
                    "userAName" to ownerName,
                    "userAColorHex" to ownerColor,
                    "userATier" to ownerTier.name,
                    "userBId" to uid,
                    "userBName" to ownerName,
                    "userBColorHex" to ownerColor,
                    "userBTier" to ownerTier.name,
                    "lastMessageText" to "Company team workspace created",
                    "lastMessageSenderId" to uid,
                    "unreadByUserIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(threadId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createCompanySubAccount(
        ownerProfile: UserProfile,
        ownerTier: StaffTier,
        companyName: String,
        subName: String,
        roleTitle: String
    ): Result<CompanySubAccount> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!ownerProfile.canManageCompanySubAccounts(ownerTier)) {
            return Result.failure(IllegalStateException("VIP Pro or Business Account is required to create employee sub-names."))
        }
        val trimmedSub = subName.trim()
        val allowSymbols = ownerTier == StaffTier.ADMIN
        UsernamePolicy.validate(trimmedSub, allowSymbols = allowSymbols)?.let { err ->
            return Result.failure(IllegalArgumentException(err))
        }
        val cleanSub = trimmedSub.take(UsernamePolicy.MAX_LENGTH)
        if (cleanSub.length < 2) {
            return Result.failure(IllegalArgumentException("Employee sub-name must be at least 2 characters."))
        }
        val cleanCompany = companyName.trim().ifBlank { "${ownerProfile.effectiveDisplayName()} Team" }.take(60)
        val cleanRole = roleTitle.trim().take(60)
        val maxAllowedSubs = ownerProfile.maxCompanySubAccounts(ownerTier)
        val existingActiveCount = runCatching {
            db.collection("companySubAccounts")
                .whereEqualTo("ownerId", uid)
                .get()
                .await()
                .toObjects(CompanySubAccount::class.java)
                .count { it.active && !it.banned }
        }.getOrDefault(0)
        if (existingActiveCount >= maxAllowedSubs) {
            val msg = if (maxAllowedSubs < 50) {
                "BUSINESS_UPGRADE_REQUIRED: VIP Pro includes up to 10 sub-accounts. Upgrade to a Business Account (\$99.99/mo) for up to 50 sub-accounts."
            } else {
                "Maximum of 50 active sub-accounts reached for Business Account."
            }
            return Result.failure(IllegalStateException(msg))
        }
        val threadRes = ensureOrCreateCompanyGroupThread(ownerProfile, ownerTier, cleanCompany)
        val threadId = threadRes.getOrElse { return Result.failure(it) }
        val ownerName = ownerProfile.effectiveDisplayName().ifBlank { "Owner" }.take(40)

        // Ensure owner has a CompanyCode so every sub-account is bound to CompanyCode + Unique 6-digit PIN
        val resolvedCompanyCode = runCatching {
            val existingCodes = db.collection("companyCodes")
                .whereEqualTo("ownerId", uid)
                .get()
                .await()
                .toObjects(CompanyCode::class.java)
            existingCodes.firstOrNull { it.active }?.companyCode?.ifBlank { null }
                ?: existingCodes.firstOrNull()?.companyCode?.ifBlank { null }
        }.getOrNull() ?: run {
            val prefix = cleanCompany.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(6).ifBlank { "TEAM" }
            val autoCode = "${prefix}${(100..999).random()}".take(12)
            val autoPin = (100000..999999).random().toString()
            saveCompanyCodeAndPin(
                ownerProfile = ownerProfile,
                ownerTier = ownerTier,
                ownerEmail = "",
                companyName = cleanCompany,
                companyCodeInput = autoCode,
                pinInput = autoPin
            )
            autoCode
        }

        // Generate a unique 6-digit employee PIN and deterministic doc ID ("PIN_<CODE>_<PIN>")
        var uniquePin = (100000..999999).random().toString()
        var subDocId = "PIN_${resolvedCompanyCode}_${uniquePin}"
        for (attempt in 0 until 5) {
            val exists = runCatching {
                db.collection("companySubAccounts").document(subDocId).get().await().exists()
            }.getOrDefault(false)
            if (!exists) break
            uniquePin = (100000..999999).random().toString()
            subDocId = "PIN_${resolvedCompanyCode}_${uniquePin}"
        }
        val path = "companySubAccounts/$subDocId"
        return try {
            val threadSnap = db.collection("directThreads").document(threadId).get().await()
            @Suppress("UNCHECKED_CAST")
            val supervisorUids = (threadSnap.get("groupSupervisorIds") as? List<String>) ?: emptyList()
            db.collection("companySubAccounts").document(subDocId).set(
                mapOf(
                    "ownerId" to uid,
                    "ownerName" to ownerName,
                    "companyName" to cleanCompany,
                    "companyThreadId" to threadId,
                    "subName" to cleanSub,
                    "roleTitle" to cleanRole,
                    "accessCode" to subDocId,
                    "companyCode" to resolvedCompanyCode,
                    "joinPin" to uniquePin,
                    "claimedUserId" to "",
                    "claimedEmail" to "",
                    "supervisor" to false,
                    "supervisorUids" to supervisorUids,
                    "doNotDisturb" to false,
                    "active" to true,
                    "banned" to false,
                    "suspendedUntilMillis" to 0L,
                    "moderationReason" to "",
                    "lastBuzzAtMillis" to 0L,
                    "lastBuzzMessage" to "",
                    "lastBuzzByName" to "",
                    "pttEnabled" to true,
                    "messagingEnabled" to true,
                    "micEnabled" to true,
                    "videoEnabled" to true,
                    "claimedAtMillis" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(
                CompanySubAccount(
                    id = subDocId,
                    ownerId = uid,
                    ownerName = ownerName,
                    companyName = cleanCompany,
                    companyThreadId = threadId,
                    subName = cleanSub,
                    roleTitle = cleanRole,
                    accessCode = subDocId,
                    companyCode = resolvedCompanyCode,
                    joinPin = uniquePin,
                    supervisorUids = supervisorUids,
                    active = true,
                    pttEnabled = true,
                    messagingEnabled = true,
                    micEnabled = true,
                    videoEnabled = true
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimCompanySubAccount(
        subNameInput: String,
        accessCodeInput: String,
        myEmail: String
    ): Result<CompanySubAccount> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val code = com.example.auth.SubAccountLoginPrefs.normalizeCode(accessCodeInput)
        if (code.length < 4) {
            return Result.failure(IllegalArgumentException("Enter a valid company access code."))
        }
        val path = "companySubAccounts/$code"
        return try {
            val subRef = db.collection("companySubAccounts").document(code)
            val snap = subRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("Company access code $code was not found."))
            }
            val sub = snap.toObject(CompanySubAccount::class.java)
                ?: return Result.failure(IllegalStateException("Invalid company sub-account record."))
            if (sub.banned) {
                return Result.failure(IllegalStateException("This employee sub-account has been banned by the company owner."))
            }
            if (!sub.active) {
                return Result.failure(IllegalStateException("This employee sub-account has been deactivated by the company owner."))
            }
            if (sub.ownerId == uid) {
                return Result.failure(IllegalStateException("You are the company owner — sign in on another Google account to test an employee sub-name."))
            }
            if (sub.claimedUserId.isNotBlank() && sub.claimedUserId != uid) {
                return Result.failure(IllegalStateException("This access code is already linked to another employee."))
            }
            val cleanInputName = subNameInput.trim()
            if (cleanInputName.isNotBlank() &&
                !sub.subName.equals(cleanInputName, ignoreCase = true) &&
                !sub.subName.contains(cleanInputName, ignoreCase = true)
            ) {
                return Result.failure(IllegalStateException("Sub-name does not match code $code."))
            }
            val nowMs = System.currentTimeMillis()
            if (sub.claimedUserId.isBlank()) {
                subRef.update(
                    mapOf(
                        "claimedUserId" to uid,
                        "claimedEmail" to myEmail.trim().take(120),
                        "claimedAtMillis" to nowMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val resolvedName = sub.subName.trim().ifBlank { "Employee" }.take(40)
            val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR).toLong()
            val existingBirthYear = runCatching {
                db.collection("users").document(uid).get().await().getLong("birthYear") ?: 0L
            }.getOrDefault(0L)
            val resolvedAdultBirthYear =
                if (existingBirthYear in 1900L..(currentYear - 18L)) existingBirthYear else 1995L
            db.collection("users").document(uid).update(
                mapOf(
                    "companySubAccount" to true,
                    "parentCompanyOwnerId" to sub.ownerId,
                    "companyName" to sub.companyName.take(60),
                    "companyThreadId" to sub.companyThreadId,
                    "subAccountId" to code,
                    "displayName" to resolvedName,
                    "doNotDisturb" to sub.doNotDisturb,
                    "age13Verified" to true,
                    "adultVerified" to true,
                    "birthYear" to resolvedAdultBirthYear,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            runCatching {
                val dirRef = db.collection("userDirectory").document(uid)
                if (dirRef.get().await().exists()) {
                    dirRef.update(
                        mapOf(
                            "displayName" to resolvedName,
                            "companySubAccount" to true,
                            "parentCompanyOwnerId" to sub.ownerId,
                            "doNotDisturb" to sub.doNotDisturb,
                            "proMember" to false,
                            "proLifetime" to false,
                            "proTier" to ProTier.FREE.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            val threadRef = db.collection("directThreads").document(sub.companyThreadId)
            val threadSnap = threadRef.get().await()
            if (threadSnap.exists()) {
                val thread = threadSnap.toObject(DirectThread::class.java)
                if (thread != null) {
                    val updatedParticipants = (thread.participantIds + uid).distinct()
                    val updatedNames = thread.participantNamesById.toMutableMap().apply {
                        put(uid, resolvedName)
                    }
                    threadRef.update(
                        mapOf(
                            "participantIds" to updatedParticipants,
                            "participantNamesById" to updatedNames,
                            "lastMessageText" to "$resolvedName joined ${sub.companyName}",
                            "lastMessageSenderId" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(sub.copy(id = code, claimedUserId = uid, claimedEmail = myEmail))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setGroupDmSupervisor(
        thread: DirectThread,
        targetUserId: String,
        targetName: String,
        makeSupervisor: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/${thread.id}"
        return try {
            if (makeSupervisor) {
                val targetRealTier = resolveRealStaffTier(targetUserId)
                require(!targetRealTier.isStaff()) {
                    "VOX Support Staff and App Admins cannot be assigned as Room Admins or Co-Admins."
                }
            }
            val nextSupervisors = if (makeSupervisor) {
                (thread.groupSupervisorIds + targetUserId).distinct().take(50)
            } else {
                thread.groupSupervisorIds.filter { it != targetUserId }
            }
            db.collection("directThreads").document(thread.id).update(
                mapOf(
                    "groupSupervisorIds" to nextSupervisors,
                    "lastMessageText" to if (makeSupervisor) "$targetName was appointed Group Supervisor" else "$targetName was removed as Group Supervisor",
                    "lastMessageSenderId" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (thread.companyOwnerId == uid) {
                runCatching {
                    val ownedSubs = db.collection("companySubAccounts")
                        .whereEqualTo("ownerId", uid)
                        .get().await().documents
                    for (doc in ownedSubs) {
                        val claimedUid = doc.getString("claimedUserId").orEmpty()
                        val updates = mutableMapOf<String, Any>(
                            "supervisorUids" to nextSupervisors,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        if (claimedUid == targetUserId) {
                            updates["supervisor"] = makeSupervisor
                        }
                        doc.reference.update(updates).await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun revokeCompanySubAccount(subAccount: CompanySubAccount): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "companySubAccounts/${subAccount.id}"
        return try {
            db.collection("companySubAccounts").document(subAccount.id).update(
                mapOf(
                    "active" to false,
                    "supervisor" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (subAccount.claimedUserId.isNotBlank() && subAccount.companyThreadId.isNotBlank()) {
                runCatching {
                    val threadRef = db.collection("directThreads").document(subAccount.companyThreadId)
                    val thread = threadRef.get().await().toObject(DirectThread::class.java)
                    if (thread != null && thread.companyOwnerId == uid) {
                        val nextMembers = thread.participantIds.filter { it != subAccount.claimedUserId }
                        val nextNames = thread.participantNamesById.filterKeys { it != subAccount.claimedUserId }
                        if (nextMembers.contains(uid)) {
                            threadRef.update(
                                mapOf(
                                    "participantIds" to nextMembers,
                                    "participantNamesById" to nextNames,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                        if (thread.groupSupervisorIds.contains(subAccount.claimedUserId)) {
                            threadRef.update(
                                mapOf(
                                    "groupSupervisorIds" to thread.groupSupervisorIds.filter { it != subAccount.claimedUserId },
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setDoNotDisturb(enabled: Boolean, subAccountId: String = ""): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "doNotDisturb" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            runCatching {
                val dirRef = db.collection("userDirectory").document(uid)
                if (dirRef.get().await().exists()) {
                    dirRef.update(
                        mapOf(
                            "doNotDisturb" to enabled,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            if (subAccountId.isNotBlank()) {
                runCatching {
                    db.collection("companySubAccounts").document(subAccountId).update(
                        mapOf(
                            "doNotDisturb" to enabled,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Checks whether the specified user currently has Do Not Disturb enabled in `userDirectory`.
     */
    suspend fun isUserOnDoNotDisturb(targetUserId: String): Boolean {
        val cleanUid = targetUserId.trim()
        if (cleanUid.isBlank()) return false
        return runCatching {
            val snap = db.collection("userDirectory").document(cleanUid).get().await()
            snap.getBoolean("doNotDisturb") == true
        }.getOrDefault(false)
    }

    suspend fun updateSubAccountDisplayName(
        newDisplayName: String,
        subAccountId: String,
        companyThreadId: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val trimmedName = newDisplayName.trim()
        UsernamePolicy.validate(trimmedName, allowSymbols = false)?.let { err ->
            return Result.failure(IllegalArgumentException(err))
        }
        val cleanName = trimmedName.take(UsernamePolicy.MAX_LENGTH)
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Display name must be at least 2 characters."))
        }
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            runCatching {
                val dirRef = db.collection("userDirectory").document(uid)
                if (dirRef.get().await().exists()) {
                    dirRef.update(
                        mapOf(
                            "displayName" to cleanName,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            if (subAccountId.isNotBlank()) {
                runCatching {
                    db.collection("companySubAccounts").document(subAccountId).update(
                        mapOf(
                            "subName" to cleanName,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            if (companyThreadId.isNotBlank()) {
                runCatching {
                    val threadRef = db.collection("directThreads").document(companyThreadId)
                    val thread = threadRef.get().await().toObject(DirectThread::class.java)
                    if (thread != null && thread.participantIds.contains(uid)) {
                        val updatedNames = thread.participantNamesById.toMutableMap().apply {
                            put(uid, cleanName)
                        }
                        threadRef.update(
                            mapOf(
                                "participantNamesById" to updatedNames,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeOwnedCompanySubAccounts(ownerUid: String): Flow<List<CompanySubAccount>> = flow {
        val uid = requireUserId()
        require(uid == ownerUid)
        emitAll(
            db.collection("companySubAccounts")
                .whereEqualTo("ownerId", ownerUid)
                .snapshots()
                .map { snap ->
                    snap.safeToObjects(CompanySubAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapFirestoreError(error), OperationType.LIST, "companySubAccounts")
                    }
                    emit(emptyList())
                }
        )
    }

    fun observeSupervisedCompanySubAccounts(supervisorUid: String): Flow<List<CompanySubAccount>> = flow {
        val uid = requireUserId()
        require(uid == supervisorUid)
        emitAll(
            db.collection("companySubAccounts")
                .whereArrayContains("supervisorUids", supervisorUid)
                .snapshots()
                .map { snap ->
                    snap.safeToObjects(CompanySubAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { emit(emptyList()) }
        )
    }

    fun observeMyCompanySubAccount(subAccountId: String): Flow<CompanySubAccount?> = flow {
        requireUserId()
        if (subAccountId.isBlank()) {
            emit(null)
            return@flow
        }
        emitAll(
            db.collection("companySubAccounts").document(subAccountId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.safeToObject(CompanySubAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { emit(null) }
        )
    }

    suspend fun startOrGetCompanySubOneOnOneDm(
        myProfile: UserProfile,
        myTier: StaffTier,
        companyOwnerId: String,
        otherUserId: String,
        otherName: String,
        otherColorHex: String = "#0088FF",
        otherTier: StaffTier = StaffTier.USER
    ): Result<String> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (companyOwnerId.isBlank() || otherUserId.isBlank() || otherUserId == uid) {
            return Result.failure(IllegalArgumentException("Choose another teammate in your company group."))
        }
        val (firstId, secondId) = if (uid < otherUserId) uid to otherUserId else otherUserId to uid
        val threadId = "c1v1_${companyOwnerId}_${firstId}_${secondId}"
        val path = "directThreads/$threadId"
        return try {
            val threadRef = db.collection("directThreads").document(threadId)
            val snap = threadRef.get().await()
            if (snap.exists()) {
                return Result.success(threadId)
            }
            val myName = myProfile.effectiveDisplayName().ifBlank { "Member" }.take(40)
            val myColor = if (Regex("^#[0-9A-Fa-f]{6}$").matches(myProfile.avatarColorHex)) myProfile.avatarColorHex else "#0088FF"
            val safeOtherName = otherName.trim().ifBlank { "Teammate" }.take(40)
            val safeOtherColor = if (Regex("^#[0-9A-Fa-f]{6}$").matches(otherColorHex)) otherColorHex else "#0088FF"
            val aIsMe = firstId == uid
            threadRef.set(
                mapOf(
                    "participantIds" to listOf(firstId, secondId),
                    "isGroup" to false,
                    "companyOwnerId" to companyOwnerId,
                    "pttEnabledUserIds" to emptyList<String>(),
                    "pttListenOnlyUserIds" to emptyList<String>(),
                    "pttVoiceToTextUserIds" to emptyList<String>(),
                    "participantNamesById" to mapOf(uid to myName, otherUserId to safeOtherName),
                    "userAId" to firstId,
                    "userAName" to if (aIsMe) myName else safeOtherName,
                    "userAColorHex" to if (aIsMe) myColor else safeOtherColor,
                    "userATier" to if (aIsMe) myTier.name else otherTier.name,
                    "userBId" to secondId,
                    "userBName" to if (aIsMe) safeOtherName else myName,
                    "userBColorHex" to if (aIsMe) safeOtherColor else myColor,
                    "userBTier" to if (aIsMe) otherTier.name else myTier.name,
                    "lastMessageText" to "",
                    "lastMessageSenderId" to "",
                    "unreadByUserIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(threadId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeCompanySubAccountDms(ownerUid: String): Flow<List<DirectThread>> = flow {
        val uid = requireUserId()
        require(uid == ownerUid)
        emitAll(
            db.collection("directThreads")
                .whereEqualTo("companyOwnerId", ownerUid)
                .snapshots()
                .map { snap ->
                    snap.safeToObjects(DirectThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { !it.isGroup }
                        .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
                }
                .catch { emit(emptyList()) }
        )
    }

    suspend fun banCompanySubAccount(
        subAccount: CompanySubAccount,
        reason: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "companySubAccounts/${subAccount.id}"
        val cleanReason = reason.trim().ifBlank { "Banned by company owner" }.take(240)
        return try {
            db.collection("companySubAccounts").document(subAccount.id).update(
                mapOf(
                    "banned" to true,
                    "active" to false,
                    "supervisor" to false,
                    "moderationReason" to cleanReason,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (subAccount.claimedUserId.isNotBlank() && subAccount.companyThreadId.isNotBlank()) {
                runCatching {
                    val threadRef = db.collection("directThreads").document(subAccount.companyThreadId)
                    val thread = threadRef.get().await().toObject(DirectThread::class.java)
                    if (thread != null && thread.companyOwnerId == uid) {
                        val nextBanned = (thread.bannedUserIds + subAccount.claimedUserId).distinct().take(50)
                        val nextBannedNames = thread.bannedNamesByUserId.toMutableMap().apply {
                            put(subAccount.claimedUserId, subAccount.subName.ifBlank { "Employee" })
                        }
                        val nextSupervisors = thread.groupSupervisorIds.filter { it != subAccount.claimedUserId }
                        threadRef.update(
                            mapOf(
                                "bannedUserIds" to nextBanned,
                                "bannedNamesByUserId" to nextBannedNames,
                                "groupSupervisorIds" to nextSupervisors,
                                "lastMessageText" to "${subAccount.subName} was banned by owner",
                                "lastMessageSenderId" to uid,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun suspendCompanySubAccount(
        subAccount: CompanySubAccount,
        durationMillis: Long,
        reason: String
    ): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "companySubAccounts/${subAccount.id}"
        val nowMs = System.currentTimeMillis()
        val untilMs = when {
            durationMillis <= 0L -> 0L
            durationMillis > 365L * 10L * 86_400_000L -> nowMs + 365L * 10L * 86_400_000L
            else -> nowMs + durationMillis
        }
        val cleanReason = if (untilMs == 0L) "" else reason.trim().ifBlank { "Suspended by company owner" }.take(240)
        return try {
            db.collection("companySubAccounts").document(subAccount.id).update(
                mapOf(
                    "suspendedUntilMillis" to untilMs,
                    "moderationReason" to cleanReason,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun buzzCompanySubAccountPhone(
        subAccount: CompanySubAccount,
        ownerName: String,
        message: String
    ): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "companySubAccounts/${subAccount.id}"
        val cleanMsg = message.trim().ifBlank { "Check in with management right away!" }.take(200)
        val cleanOwner = ownerName.trim().ifBlank { "Company Owner" }.take(40)
        return try {
            db.collection("companySubAccounts").document(subAccount.id).update(
                mapOf(
                    "lastBuzzAtMillis" to System.currentTimeMillis(),
                    "lastBuzzMessage" to cleanMsg,
                    "lastBuzzByName" to cleanOwner,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeSubAccountFileNotes(subAccountId: String): Flow<List<CompanySubAccountFileNote>> = flow {
        requireUserId()
        if (subAccountId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("companySubAccounts").document(subAccountId)
                .collection("fileNotes")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CompanySubAccountFileNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { emit(emptyList()) }
        )
    }

    suspend fun addSubAccountFileNote(
        subAccount: CompanySubAccount,
        authorName: String,
        category: String,
        note: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanNote = note.trim().take(500)
        if (cleanNote.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter a note before saving."))
        }
        val cleanCategory = category.trim().ifBlank { "NOTE" }.take(30)
        val cleanAuthor = authorName.trim().ifBlank { "Owner" }.take(40)
        val ref = db.collection("companySubAccounts").document(subAccount.id)
            .collection("fileNotes").document()
        return try {
            ref.set(
                mapOf(
                    "ownerId" to subAccount.ownerId.ifBlank { uid },
                    "subAccountId" to subAccount.id,
                    "authorId" to uid,
                    "authorName" to cleanAuthor,
                    "category" to cleanCategory,
                    "note" to cleanNote,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteSubAccountFileNote(
        subAccountId: String,
        noteId: String
    ): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "companySubAccounts/$subAccountId/fileNotes/$noteId"
        return try {
            db.collection("companySubAccounts").document(subAccountId)
                .collection("fileNotes").document(noteId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun sendWorkOrder(
        companyOwnerId: String,
        threadId: String,
        supervisorUids: List<String>,
        senderName: String,
        senderRole: String,
        targetUserId: String,
        targetName: String,
        orderType: WorkOrderType,
        priority: WorkOrderPriority,
        title: String,
        body: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanTitle = title.trim().take(80)
        val cleanBody = body.trim().take(500)
        if (cleanTitle.isBlank() || cleanBody.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter both a title and details for the ${orderType.label.lowercase()}."))
        }
        val ref = db.collection("workOrders").document()
        val path = "workOrders/${ref.id}"
        return try {
            ref.set(
                mapOf(
                    "companyOwnerId" to companyOwnerId,
                    "threadId" to threadId,
                    "supervisorUids" to supervisorUids.distinct().take(50),
                    "senderId" to uid,
                    "senderName" to senderName.trim().ifBlank { "Supervisor" }.take(40),
                    "senderRole" to senderRole.trim().ifBlank { "Supervisor" }.take(30),
                    "targetUserId" to targetUserId,
                    "targetName" to targetName.trim().ifBlank { "Employee" }.take(40),
                    "orderType" to orderType.name,
                    "priority" to priority.name,
                    "title" to cleanTitle,
                    "body" to cleanBody,
                    "status" to WorkOrderStatus.OPEN.name,
                    "acknowledged" to false,
                    "acknowledgedAtMillis" to 0L,
                    "completedAtMillis" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeIncomingWorkOrders(userId: String): Flow<List<WorkOrder>> = flow {
        val uid = requireUserId()
        require(uid == userId)
        emitAll(
            db.collection("workOrders")
                .whereEqualTo("targetUserId", userId)
                .snapshots()
                .map { snap ->
                    snap.safeToObjects(WorkOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { emit(emptyList()) }
        )
    }

    fun observeCompanyWorkOrders(ownerUid: String): Flow<List<WorkOrder>> = flow {
        val uid = requireUserId()
        require(uid == ownerUid)
        emitAll(
            db.collection("workOrders")
                .whereEqualTo("companyOwnerId", ownerUid)
                .snapshots()
                .map { snap ->
                    snap.safeToObjects(WorkOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { emit(emptyList()) }
        )
    }

    fun observeSupervisedWorkOrders(supervisorUid: String): Flow<List<WorkOrder>> = flow {
        val uid = requireUserId()
        require(uid == supervisorUid)
        emitAll(
            db.collection("workOrders")
                .whereArrayContains("supervisorUids", supervisorUid)
                .snapshots()
                .map { snap ->
                    snap.safeToObjects(WorkOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { emit(emptyList()) }
        )
    }

    suspend fun updateWorkOrderStatus(orderId: String, status: WorkOrderStatus): Result<Unit> {
        val path = "workOrders/$orderId"
        return try {
            val nowMs = System.currentTimeMillis()
            val updates = mutableMapOf<String, Any>(
                "status" to status.name,
                "acknowledged" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (status == WorkOrderStatus.ACKNOWLEDGED) {
                updates["acknowledgedAtMillis"] = nowMs
            } else if (status == WorkOrderStatus.COMPLETED) {
                updates["acknowledgedAtMillis"] = nowMs
                updates["completedAtMillis"] = nowMs
            }
            db.collection("workOrders").document(orderId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitEmployeeRequest(
        companyOwnerId: String,
        threadId: String,
        supervisorUids: List<String>,
        requesterName: String,
        category: EmployeeRequestCategory,
        subject: String,
        details: String,
        urgent: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanSubject = subject.trim().take(80)
        val cleanDetails = details.trim().take(500)
        if (cleanSubject.isBlank() || cleanDetails.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter both a subject and request details."))
        }
        val ref = db.collection("employeeRequests").document()
        val path = "employeeRequests/${ref.id}"
        return try {
            ref.set(
                mapOf(
                    "companyOwnerId" to companyOwnerId,
                    "threadId" to threadId,
                    "supervisorUids" to supervisorUids.distinct().take(50),
                    "requesterId" to uid,
                    "requesterName" to requesterName.trim().ifBlank { "Employee" }.take(40),
                    "category" to category.name,
                    "subject" to cleanSubject,
                    "details" to cleanDetails,
                    "urgent" to urgent,
                    "status" to EmployeeRequestStatus.PENDING.name,
                    "reviewedById" to "",
                    "reviewedByName" to "",
                    "reviewerNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeMyEmployeeRequests(userId: String): Flow<List<EmployeeRequest>> = flow {
        val uid = requireUserId()
        require(uid == userId)
        emitAll(
            db.collection("employeeRequests")
                .whereEqualTo("requesterId", userId)
                .snapshots()
                .map { snap ->
                    snap.safeToObjects(EmployeeRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { emit(emptyList()) }
        )
    }

    fun observeCompanyEmployeeRequests(ownerUid: String): Flow<List<EmployeeRequest>> = flow {
        val uid = requireUserId()
        require(uid == ownerUid)
        emitAll(
            db.collection("employeeRequests")
                .whereEqualTo("companyOwnerId", ownerUid)
                .snapshots()
                .map { snap ->
                    snap.safeToObjects(EmployeeRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { emit(emptyList()) }
        )
    }

    fun observeSupervisedEmployeeRequests(supervisorUid: String): Flow<List<EmployeeRequest>> = flow {
        val uid = requireUserId()
        require(uid == supervisorUid)
        emitAll(
            db.collection("employeeRequests")
                .whereArrayContains("supervisorUids", supervisorUid)
                .snapshots()
                .map { snap ->
                    snap.safeToObjects(EmployeeRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { emit(emptyList()) }
        )
    }

    suspend fun reviewEmployeeRequest(
        requestId: String,
        status: EmployeeRequestStatus,
        reviewerName: String,
        note: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "employeeRequests/$requestId"
        return try {
            val updates = if (status == EmployeeRequestStatus.CANCELLED) {
                mapOf(
                    "status" to EmployeeRequestStatus.CANCELLED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "status" to status.name,
                    "reviewedById" to uid,
                    "reviewedByName" to reviewerName.trim().ifBlank { "Supervisor" }.take(40),
                    "reviewerNote" to note.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            db.collection("employeeRequests").document(requestId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- COMPANY CODE + PIN (Business Account & Employee Sub-Account Login) ---

    fun observeMyCompanyCodes(ownerUid: String): Flow<List<CompanyCode>> = flow {
        val uid = requireUserId()
        require(uid == ownerUid)
        emitAll(
            db.collection("companyCodes")
                .whereEqualTo("ownerId", ownerUid)
                .snapshots()
                .map { snap ->
                    snap.safeToObjects(CompanyCode::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.active }
                        .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
                }
                .catch { emit(emptyList()) }
        )
    }

    suspend fun saveCompanyCodeAndPin(
        ownerProfile: UserProfile,
        ownerTier: StaffTier,
        ownerEmail: String,
        companyName: String,
        companyCodeInput: String,
        pinInput: String
    ): Result<CompanyCode> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!ownerProfile.canManageCompanySubAccounts(ownerTier)) {
            return Result.failure(IllegalStateException("Business Account or VIP Pro membership is required to create a Company Code & PIN."))
        }
        val cleanCode = com.example.auth.SubAccountLoginPrefs.normalizeCompanyCode(companyCodeInput)
        val cleanPin = com.example.auth.SubAccountLoginPrefs.normalizePin(pinInput)
        if (cleanCode.length < 4) {
            return Result.failure(IllegalArgumentException("Company Code must be at least 4 letters/numbers (e.g. ACME2026)."))
        }
        if (cleanPin.length < 4) {
            return Result.failure(IllegalArgumentException("Company PIN must be at least 4 characters/digits (e.g. 4829)."))
        }
        val safeCompany = companyName.trim().ifBlank { "${ownerProfile.effectiveDisplayName()} Company" }.take(60)
        val maxSubs = ownerProfile.maxCompanySubAccounts(ownerTier).coerceIn(1, 50)
        val threadId = ensureOrCreateCompanyGroupThread(
            ownerProfile = ownerProfile,
            ownerTier = ownerTier,
            companyName = safeCompany
        ).getOrElse { return Result.failure(it) }

        val path = "companyCodes/$cleanCode"
        return try {
            val docRef = db.collection("companyCodes").document(cleanCode)
            val existing = docRef.get().await()
            if (existing.exists() && existing.getString("ownerId") != uid) {
                return Result.failure(IllegalStateException("Company Code \"$cleanCode\" is already in use by another company. Choose a different code."))
            }

            // Deactivate any previous active codes owned by this user if switching to a new code
            runCatching {
                val prevCodes = db.collection("companyCodes")
                    .whereEqualTo("ownerId", uid)
                    .get()
                    .await()
                prevCodes.documents.forEach { d ->
                    if (d.id != cleanCode && d.getBoolean("active") == true) {
                        d.reference.delete().await()
                    }
                }
            }

            val payload = mapOf(
                "ownerId" to uid,
                "ownerName" to ownerProfile.effectiveDisplayName().take(40),
                "ownerEmail" to ownerEmail.trim().take(120),
                "companyName" to safeCompany,
                "companyThreadId" to threadId,
                "companyCode" to cleanCode,
                "pin" to cleanPin,
                "maxSubAccounts" to maxSubs,
                "active" to true,
                "createdAt" to (existing.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(
                CompanyCode(
                    id = cleanCode,
                    ownerId = uid,
                    ownerName = ownerProfile.effectiveDisplayName().take(40),
                    ownerEmail = ownerEmail.trim().take(120),
                    companyName = safeCompany,
                    companyThreadId = threadId,
                    companyCode = cleanCode,
                    pin = cleanPin,
                    maxSubAccounts = maxSubs,
                    active = true
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCompanySubAccountCapabilities(
        subAccount: CompanySubAccount,
        pttEnabled: Boolean,
        messagingEnabled: Boolean,
        micEnabled: Boolean,
        videoEnabled: Boolean
    ): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "companySubAccounts/${subAccount.id}"
        return try {
            db.collection("companySubAccounts").document(subAccount.id).update(
                mapOf(
                    "pttEnabled" to pttEnabled,
                    "messagingEnabled" to messagingEnabled,
                    "micEnabled" to micEnabled,
                    "videoEnabled" to videoEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if ((!pttEnabled || !micEnabled) &&
                subAccount.claimedUserId.isNotBlank() &&
                subAccount.companyThreadId.isNotBlank()
            ) {
                runCatching {
                    val threadRef = db.collection("directThreads").document(subAccount.companyThreadId)
                    val thread = threadRef.get().await().toObject(DirectThread::class.java)
                    if (thread != null && thread.pttEnabledUserIds.contains(subAccount.claimedUserId)) {
                        threadRef.update(
                            mapOf(
                                "pttEnabledUserIds" to thread.pttEnabledUserIds.filter { it != subAccount.claimedUserId },
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun requestBusinessStaffHelp(
        threadId: String,
        reason: String,
        requesterName: String = "Member",
        threadLabel: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/$threadId"
        val safeRequester = requesterName.trim().ifBlank { "Member" }.take(40)
        val safeThreadLabel = threadLabel.trim().ifBlank { "DM" }.take(40)
        val cleanReason = reason.trim().ifBlank { "$safeRequester requested live VOX Staff or Admin assistance." }.take(240)
        return try {
            db.collection("directThreads").document(threadId).update(
                mapOf(
                    "staffHelpRequested" to true,
                    "staffHelpRequestedAtMillis" to System.currentTimeMillis(),
                    "staffHelpReason" to cleanReason,
                    "staffHelpJoinedIds" to emptyList<String>(),
                    "lastMessageText" to "Requested VOX Staff Help: ${cleanReason.take(120)}",
                    "lastMessageSenderId" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            runCatching {
                db.collection("adminNotifications").document().set(
                    mapOf(
                        "type" to AdminNotificationType.DM_HELP_REQUEST.name,
                        "title" to "DM Help Requested: $safeRequester".take(120),
                        "message" to "$safeRequester requested Staff/Admin help in $safeThreadLabel. Reason: $cleanReason".take(500),
                        "createdById" to uid,
                        "createdByName" to safeRequester,
                        "targetUserId" to uid,
                        "targetName" to safeRequester,
                        "referenceId" to threadId.take(260),
                        "countValue" to 1,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun requestAdminInDm(
        threadId: String,
        staffName: String,
        reason: String,
        threadLabel: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/$threadId"
        val cleanStaff = staffName.trim().ifBlank { "Support" }.take(40)
        val safeThreadLabel = threadLabel.trim().ifBlank { "DM" }.take(40)
        val rawReason = reason.trim().ifBlank { "Admin assistance requested in this DM." }
        val prefixedReason = "[ADMIN REQUESTED by $cleanStaff] $rawReason".take(240)
        return try {
            db.collection("directThreads").document(threadId).update(
                mapOf(
                    "staffHelpRequested" to true,
                    "staffHelpRequestedAtMillis" to System.currentTimeMillis(),
                    "staffHelpReason" to prefixedReason,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("adminNotifications").document().set(
                mapOf(
                    "type" to AdminNotificationType.STAFF_ADMIN_ESCALATION.name,
                    "title" to "Support Requested Admin in DM ($safeThreadLabel)".take(120),
                    "message" to "$cleanStaff (Support) requested an Admin to join DM ($safeThreadLabel). Note: $rawReason".take(500),
                    "createdById" to uid,
                    "createdByName" to cleanStaff,
                    "targetUserId" to "",
                    "targetName" to safeThreadLabel,
                    "referenceId" to threadId.take(260),
                    "countValue" to 1,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun formatStaffDmPresenceNotice(
        staffName: String,
        staffTier: StaffTier,
        entered: Boolean
    ): String {
        val roleLabel = if (staffTier == StaffTier.ADMIN) "Admin" else "Support"
        val cleanName = staffName.trim().ifBlank { roleLabel }.take(40)
        val verb = if (entered) "entered" else "left"
        return "🛡️ $cleanName ($roleLabel) $verb the chat"
    }

    suspend fun joinBusinessStaffHelp(
        thread: DirectThread,
        staffName: String,
        staffTier: StaffTier = StaffTier.SUPPORT,
        invisible: Boolean = false
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (invisible) {
            return Result.success(Unit)
        }
        val path = "directThreads/${thread.id}"
        val resolvedTier = if (staffTier == StaffTier.ADMIN) StaffTier.ADMIN else StaffTier.SUPPORT
        val cleanName = staffName.trim().ifBlank {
            if (resolvedTier == StaffTier.ADMIN) "Admin" else "Support"
        }.take(40)
        return try {
            val threadRef = db.collection("directThreads").document(thread.id)
            val snap = runCatching { threadRef.get().await() }.getOrNull()
            val participantIds = (snap?.get("participantIds") as? List<*>)
                ?.mapNotNull { it as? String }
                ?.takeIf { it.isNotEmpty() }
                ?: thread.participantIds
            if (participantIds.contains(uid)) {
                return Result.success(Unit)
            }
            val helpOpen = if (snap != null && snap.exists()) {
                (snap.getBoolean("staffHelpRequested") == true) ||
                    (snap.getBoolean("reportStaffAccessOpen") == true)
            } else {
                thread.hasStaffAccessOpen()
            }
            if (!helpOpen) {
                return Result.success(Unit)
            }
            val currentHelpers = if (snap != null && snap.exists()) {
                (snap.get("staffHelpJoinedIds") as? List<*>)
                    ?.mapNotNull { it as? String }
                    .orEmpty()
            } else {
                thread.staffHelpJoinedIds
            }
            if (currentHelpers.contains(uid)) {
                return Result.success(Unit)
            }
            val nextHelpers = (currentHelpers + uid).distinct().take(20)
            val enterMsg = formatStaffDmPresenceNotice(
                staffName = cleanName,
                staffTier = resolvedTier,
                entered = true
            )
            threadRef.update(
                mapOf(
                    "staffHelpJoinedIds" to nextHelpers,
                    "lastMessageText" to enterMsg,
                    "lastMessageSenderId" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val companyOwnerId = snap?.getString("companyOwnerId")
                ?.takeIf { it.isNotBlank() }
                ?: thread.companyOwnerId
            val msgPayload = mutableMapOf<String, Any>(
                "threadId" to thread.id,
                "participantIds" to participantIds,
                "senderId" to uid,
                "senderName" to cleanName,
                "senderTier" to resolvedTier.name,
                "text" to enterMsg,
                "messageType" to DirectMessage.TYPE_SUPPORT_HANDOFF,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (companyOwnerId.isNotBlank()) {
                msgPayload["companyOwnerId"] = companyOwnerId
            }
            runCatching {
                threadRef.collection("messages").document().set(msgPayload).await()
            }.onFailure { err ->
                Log.w(TAG, "Could not post staff enter chat notice for thread ${thread.id}", err)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveBusinessStaffHelp(
        threadId: String,
        staffName: String,
        staffTier: StaffTier = StaffTier.SUPPORT
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/$threadId"
        val resolvedTier = if (staffTier == StaffTier.ADMIN) StaffTier.ADMIN else StaffTier.SUPPORT
        val cleanName = staffName.trim().ifBlank {
            if (resolvedTier == StaffTier.ADMIN) "Admin" else "Support"
        }.take(40)
        return try {
            val threadRef = db.collection("directThreads").document(threadId)
            val snap = threadRef.get().await()
            if (!snap.exists()) return Result.success(Unit)
            val participantIds = (snap.get("participantIds") as? List<*>)
                ?.mapNotNull { it as? String }
                .orEmpty()
            if (participantIds.contains(uid)) return Result.success(Unit)
            val helpOpen = (snap.getBoolean("staffHelpRequested") == true) ||
                (snap.getBoolean("reportStaffAccessOpen") == true)
            if (!helpOpen) return Result.success(Unit)
            val currentHelpers = (snap.get("staffHelpJoinedIds") as? List<*>)
                ?.mapNotNull { it as? String }
                .orEmpty()
            if (!currentHelpers.contains(uid)) return Result.success(Unit)

            val nextHelpers = currentHelpers.filterNot { it == uid }
            val leaveMsg = formatStaffDmPresenceNotice(
                staffName = cleanName,
                staffTier = resolvedTier,
                entered = false
            )
            val companyOwnerId = snap.getString("companyOwnerId").orEmpty()
            if (participantIds.isNotEmpty()) {
                val msgPayload = mutableMapOf<String, Any>(
                    "threadId" to threadId,
                    "participantIds" to participantIds,
                    "senderId" to uid,
                    "senderName" to cleanName,
                    "senderTier" to resolvedTier.name,
                    "text" to leaveMsg,
                    "messageType" to DirectMessage.TYPE_SUPPORT_HANDOFF,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                if (companyOwnerId.isNotBlank()) {
                    msgPayload["companyOwnerId"] = companyOwnerId
                }
                runCatching {
                    threadRef.collection("messages").document().set(msgPayload).await()
                }.onFailure { err ->
                    Log.w(TAG, "Could not post staff leave chat notice for thread $threadId", err)
                }
            }
            threadRef.update(
                mapOf(
                    "staffHelpJoinedIds" to nextHelpers,
                    "lastMessageText" to leaveMsg,
                    "lastMessageSenderId" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun endBusinessStaffHelp(
        threadId: String,
        actorName: String,
        notifId: String = "",
        staffTier: StaffTier = StaffTier.USER
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "directThreads/$threadId"
        val cleanName = actorName.trim().ifBlank { "Admin" }.take(40)
        val nowMs = System.currentTimeMillis()
        return try {
            val threadRef = db.collection("directThreads").document(threadId)
            if (staffTier.isStaff()) {
                runCatching {
                    val snap = threadRef.get().await()
                    val participantIds = (snap.get("participantIds") as? List<*>)
                        ?.mapNotNull { it as? String }
                        .orEmpty()
                    val currentHelpers = (snap.get("staffHelpJoinedIds") as? List<*>)
                        ?.mapNotNull { it as? String }
                        .orEmpty()
                    val helpOpen = (snap.getBoolean("staffHelpRequested") == true) ||
                        (snap.getBoolean("reportStaffAccessOpen") == true)
                    if (snap.exists() && helpOpen && currentHelpers.contains(uid) && !participantIds.contains(uid) && participantIds.isNotEmpty()) {
                        val resolvedTier = if (staffTier == StaffTier.ADMIN) StaffTier.ADMIN else StaffTier.SUPPORT
                        val leaveMsg = formatStaffDmPresenceNotice(
                            staffName = cleanName,
                            staffTier = resolvedTier,
                            entered = false
                        )
                        val companyOwnerId = snap.getString("companyOwnerId").orEmpty()
                        val msgPayload = mutableMapOf<String, Any>(
                            "threadId" to threadId,
                            "participantIds" to participantIds,
                            "senderId" to uid,
                            "senderName" to cleanName,
                            "senderTier" to resolvedTier.name,
                            "text" to leaveMsg,
                            "messageType" to DirectMessage.TYPE_SUPPORT_HANDOFF,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                        if (companyOwnerId.isNotBlank()) {
                            msgPayload["companyOwnerId"] = companyOwnerId
                        }
                        threadRef.collection("messages").document().set(msgPayload).await()
                    }
                }
            }
            threadRef.update(
                mapOf(
                    "staffHelpRequested" to false,
                    "staffHelpReason" to "",
                    "staffHelpJoinedIds" to emptyList<String>(),
                    "reportStaffAccessOpen" to false,
                    "lastReportSummary" to "",
                    "lastMessageText" to "VOX Staff help session marked Resolved by $cleanName",
                    "lastMessageSenderId" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            markMatchingDmAdminNotificationsResolved(
                threadId = threadId,
                explicitNotifId = notifId,
                resolverUid = uid,
                resolverName = cleanName,
                resolvedAtMillis = nowMs
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun markMatchingDmAdminNotificationsResolved(
        threadId: String,
        explicitNotifId: String,
        resolverUid: String,
        resolverName: String,
        resolvedAtMillis: Long
    ) {
        val resolvePayload = mapOf(
            "read" to true,
            "resolved" to true,
            "resolvedById" to resolverUid,
            "resolvedByName" to resolverName,
            "resolvedAtMillis" to resolvedAtMillis,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val updatedIds = mutableSetOf<String>()
        if (explicitNotifId.isNotBlank()) {
            runCatching {
                db.collection("adminNotifications").document(explicitNotifId)
                    .update(resolvePayload)
                    .await()
                updatedIds.add(explicitNotifId)
            }
        }
        if (threadId.isNotBlank()) {
            runCatching {
                val matching = db.collection("adminNotifications")
                    .whereEqualTo("referenceId", threadId)
                    .get()
                    .await()
                matching.documents.forEach { doc ->
                    val type = doc.getString("type").orEmpty()
                    val title = doc.getString("title").orEmpty()
                    val isDmAlert = type == AdminNotificationType.DM_HELP_REQUEST.name ||
                        (type == AdminNotificationType.STAFF_ADMIN_ESCALATION.name &&
                            title.contains("DM", ignoreCase = true))
                    if (isDmAlert && doc.id !in updatedIds) {
                        runCatching {
                            doc.reference.update(resolvePayload).await()
                            updatedIds.add(doc.id)
                        }
                    }
                }
            }
        }
    }

    suspend fun markAdminDmNotificationResolved(
        threadId: String,
        notifId: String,
        actorName: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanName = actorName.trim().ifBlank { "Admin" }.take(40)
        val nowMs = System.currentTimeMillis()
        val path = if (notifId.isNotBlank()) "adminNotifications/$notifId" else "directThreads/$threadId"
        return try {
            if (threadId.isNotBlank()) {
                runCatching {
                    db.collection("directThreads").document(threadId).update(
                        mapOf(
                            "staffHelpRequested" to false,
                            "staffHelpReason" to "",
                            "staffHelpJoinedIds" to emptyList<String>(),
                            "reportStaffAccessOpen" to false,
                            "lastReportSummary" to "",
                            "lastMessageText" to "VOX Staff help session marked Resolved by $cleanName",
                            "lastMessageSenderId" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            if (notifId.isNotBlank()) {
                db.collection("adminNotifications").document(notifId).update(
                    mapOf(
                        "read" to true,
                        "resolved" to true,
                        "resolvedById" to uid,
                        "resolvedByName" to cleanName,
                        "resolvedAtMillis" to nowMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            markMatchingDmAdminNotificationsResolved(
                threadId = threadId,
                explicitNotifId = notifId,
                resolverUid = uid,
                resolverName = cleanName,
                resolvedAtMillis = nowMs
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeBusinessHelpThreads(): Flow<List<DirectThread>> = flow {
        val uid = requireUserId()
        val helpFlow = db.collection("directThreads")
            .whereEqualTo("staffHelpRequested", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(DirectThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.staffHelpRequested }
            }
            .catch { error ->
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(unwrapFirestoreError(error), OperationType.LIST, "directThreads")
                }
                emit(emptyList())
            }
        val reportFlow = db.collection("directThreads")
            .whereEqualTo("reportStaffAccessOpen", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(DirectThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.reportStaffAccessOpen }
            }
            .catch { error ->
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(unwrapFirestoreError(error), OperationType.LIST, "directThreads")
                }
                emit(emptyList())
            }
        emitAll(
            combine(helpFlow, reportFlow) { helpList, reportList ->
                (helpList + reportList)
                    .associateBy { it.id }
                    .values
                    .sortedByDescending { maxOf(it.staffHelpRequestedAtMillis, it.lastReportedAtMillis) }
            }
        )
    }

    /**
     * Checks if a 1:1 private DM is between an 18+ adult and an under-18 (13-17) minor.
     * When detected, opens Staff monitoring access on the thread (allowing Visible or Invisible entry)
     * and dispatches an urgent real-time Youth Safety alert to VOX Staff & Admins.
     */
    private suspend fun flagAdultMinorPrivateDmIfNeeded(
        threadId: String,
        callerUid: String,
        callerName: String,
        callerIsAdult: Boolean,
        callerIsMinor: Boolean,
        otherUserId: String,
        otherName: String
    ) {
        if (threadId.isBlank() || otherUserId.isBlank() || callerUid == otherUserId) return
        val otherDir = db.collection("userDirectory").document(otherUserId).get().await()
            .toObject(DirectoryEntry::class.java) ?: return
        if (otherDir.tierEnum().isStaff()) return
        val otherIsAdult = otherDir.isAdult18Plus()
        val otherIsMinor = otherDir.isMinor13To17()

        val adultToMinor = callerIsAdult && otherIsMinor
        val minorToAdult = callerIsMinor && otherIsAdult
        if (!adultToMinor && !minorToAdult) return

        // If the under-18 user explicitly confirmed this 18+ member as a relative or family friend,
        // allow normal private communication without raising a stranger Youth Safety alert.
        val pairId = canonicalPairId(callerUid, otherUserId)
        val friendshipSnap = runCatching {
            db.collection("friendships").document(pairId).get().await()
        }.getOrNull()
        if (friendshipSnap != null &&
            friendshipSnap.exists() &&
            friendshipSnap.getString("status") == FriendshipStatus.ACCEPTED.name &&
            friendshipSnap.getBoolean("familyFriendConfirmed") == true
        ) {
            return
        }

        val adultUid = if (adultToMinor) callerUid else otherUserId
        val adultName = (if (adultToMinor) callerName else otherDir.effectiveDisplayName().ifBlank { otherName }).take(40)
        val minorName = (if (adultToMinor) otherDir.effectiveDisplayName().ifBlank { otherName } else callerName).take(40)
        val nowMs = System.currentTimeMillis()
        val summary = "Youth Safety Alert: 18+ user ($adultName) private DM with under-18 user ($minorName)".take(240)

        db.collection("directThreads").document(threadId).update(
            mapOf(
                "reportStaffAccessOpen" to true,
                "lastReportedAtMillis" to nowMs,
                "lastReportSummary" to summary,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        db.collection("adminNotifications").document().set(
            mapOf(
                "type" to AdminNotificationType.ADULT_TO_MINOR_DM.name,
                "title" to "Youth Safety Alert: 18+ DM to Under-18".take(120),
                "message" to "18+ user $adultName is in a private DM with under-18 user $minorName. Staff can enter this private DM Visible or Invisible from Safety Center to monitor.".take(500),
                "createdById" to callerUid,
                "createdByName" to callerName.take(40),
                "targetUserId" to adultUid,
                "targetName" to adultName,
                "referenceId" to threadId.take(260),
                "countValue" to 1,
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    /**
     * Allows VOX Support Staff or App Admin to lift an active 5-day bounce-evasion device suspension.
     */
    suspend fun staffLiftDeviceSuspension(
        deviceHash: String,
        targetUserId: String,
        actorName: String,
        actorTier: StaffTier,
        note: String = "5-day bounce-evasion device suspension lifted by VOX Staff."
    ): Result<Unit> {
        val actorUid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!actorTier.isStaff()) {
            return Result.failure(IllegalStateException("VOX Staff privileges required."))
        }
        val cleanHash = deviceHash.trim()
        if (cleanHash.length < 16) {
            return Result.failure(IllegalArgumentException("Invalid device hash."))
        }
        val safeActor = actorName.trim().ifBlank { "VOX Staff" }.take(40)
        val safeNote = note.trim().ifBlank { "5-day bounce-evasion device suspension lifted by $safeActor." }.take(240)
        return try {
            db.collection("bannedDevices").document(cleanHash).update(
                mapOf(
                    "active" to false,
                    "suspendedUntilMillis" to 0L,
                    "bounceEvasionFlag" to false,
                    "returningFlagActive" to false,
                    "staffReviewStatus" to "LIFTED",
                    "reviewedByUid" to actorUid,
                    "reviewedByName" to safeActor,
                    "reviewNote" to safeNote,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (targetUserId.isNotBlank()) {
                runCatching {
                    val modRef = db.collection("userModerationFiles").document(targetUserId)
                    if (modRef.get().await().exists()) {
                        modRef.update(
                            mapOf(
                                "suspendedUntilMillis" to 0L,
                                "suspensionReason" to "",
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
                if (actorTier == StaffTier.ADMIN) {
                    runCatching {
                        db.collection("users").document(targetUserId).update(
                            mapOf(
                                "suspendedUntilMillis" to 0L,
                                "suspensionReason" to "",
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "bannedDevices/$cleanHash")
            Result.failure(e)
        }
    }

    suspend fun staffRemoveUserFromBusinessAccount(
        businessOwnerId: String,
        targetUserId: String,
        targetName: String,
        reason: String,
        actorTier: StaffTier = StaffTier.SUPPORT
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (businessOwnerId.isBlank() || targetUserId.isBlank()) {
            return Result.failure(IllegalArgumentException("Missing business account or target user information."))
        }
        if (targetUserId == businessOwnerId && actorTier != StaffTier.ADMIN) {
            return Result.failure(
                IllegalStateException(
                    "Support Staff cannot remove a Business Account owner. Submit an App Admin approval request."
                )
            )
        }
        val cleanReason = reason.trim().ifBlank { "Removed by VOX Staff following a reported message." }.take(240)
        val groupThreadId = "company_$businessOwnerId"
        return try {
            guardAppOwnerProtection(
                targetUserId = targetUserId,
                attemptedAction = "remove the App Owner from a Business Account",
                actorTier = actorTier
            )?.let { return it }
            // 1. Deactivate & ban any matching companySubAccount records so their unique PIN can never be reused
            val subsSnap = db.collection("companySubAccounts")
                .whereEqualTo("ownerId", businessOwnerId)
                .get()
                .await()
            val matchingSubs = subsSnap.toObjects(CompanySubAccount::class.java)
                .filter { it.claimedUserId == targetUserId }
            matchingSubs.forEach { sub ->
                db.collection("companySubAccounts").document(sub.id).update(
                    mapOf(
                        "active" to false,
                        "banned" to true,
                        "supervisor" to false,
                        "moderationReason" to cleanReason,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // 2. Remove target from the Business Group DM and add to bannedUserIds
            val threadRef = db.collection("directThreads").document(groupThreadId)
            val threadSnap = runCatching { threadRef.get().await() }.getOrNull()
            val thread = threadSnap?.toObject(DirectThread::class.java)
            if (thread != null && thread.companyOwnerId == businessOwnerId) {
                val nextParticipants = thread.participantIds.filter { it != targetUserId }
                val nextNames = thread.participantNamesById.filterKeys { it != targetUserId }
                val nextSupervisors = thread.groupSupervisorIds.filter { it != targetUserId }
                val nextBanned = (thread.bannedUserIds + targetUserId).distinct().take(50)
                val nextBannedNames = thread.bannedNamesByUserId.toMutableMap().apply {
                    put(targetUserId, targetName.trim().ifBlank { "Employee" }.take(40))
                }
                if (nextParticipants.contains(businessOwnerId)) {
                    threadRef.update(
                        mapOf(
                            "participantIds" to nextParticipants,
                            "participantNamesById" to nextNames,
                            "groupSupervisorIds" to nextSupervisors,
                            "bannedUserIds" to nextBanned,
                            "bannedNamesByUserId" to nextBannedNames,
                            "lastMessageText" to "${targetName.ifBlank { "User" }} was removed by VOX Staff",
                            "lastMessageSenderId" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "directThreads/$groupThreadId")
            Result.failure(e)
        }
    }

    suspend fun adminBanReportedUserDevice(
        targetUserId: String,
        targetName: String,
        reason: String,
        adminName: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (targetUserId.isBlank() || targetUserId == uid) {
            return Result.failure(IllegalArgumentException("Cannot ban your own admin device."))
        }
        val cleanReason = reason.trim().ifBlank { "Device banned by App Admin following reported message." }.take(240)
        val path = "users/$targetUserId"
        return try {
            guardAppOwnerProtection(
                targetUserId = targetUserId,
                attemptedAction = "ban the App Owner's device",
                actorName = adminName,
                actorTier = StaffTier.ADMIN
            )?.let { return it }
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "globallyBanned" to true,
                    "suspensionReason" to cleanReason,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            syncDeviceBanForTargetUser(
                targetUserId = targetUserId,
                targetName = targetName,
                active = true,
                reason = cleanReason,
                actorUid = uid,
                actorName = adminName
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinCompanyWithCodeAndPin(
        companyCodeInput: String,
        pinInput: String,
        firstNameInput: String,
        lastNameInput: String,
        myEmail: String
    ): Result<CompanySubAccount> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanCode = com.example.auth.SubAccountLoginPrefs.normalizeCompanyCode(companyCodeInput)
        val cleanPin = com.example.auth.SubAccountLoginPrefs.normalizePin(pinInput)
        val first = firstNameInput.trim().take(20)
        val last = lastNameInput.trim().take(20)
        if (first.isEmpty() || last.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter both your first and last name."))
        }
        if (cleanCode.length < 4 || cleanPin.length < 4) {
            return Result.failure(IllegalArgumentException("Enter your Company Code and Unique Employee PIN."))
        }
        val fullName = "$first $last".trim().take(40)
        val subId = "PIN_${cleanCode}_${cleanPin}"
        val subPath = "companySubAccounts/$subId"
        return try {
            val subRef = db.collection("companySubAccounts").document(subId)
            val subSnap = subRef.get().await()
            if (!subSnap.exists()) {
                return Result.failure(
                    IllegalStateException(
                        "Invalid Company Code or Unique Employee PIN. Ask your company owner to create your sub-account and give you your unique PIN."
                    )
                )
            }
            val sub = subSnap.toObject(CompanySubAccount::class.java)
                ?: return Result.failure(IllegalStateException("Invalid employee sub-account record."))
            if (sub.banned) {
                return Result.failure(
                    IllegalStateException("This employee PIN has been permanently banned by ${sub.companyName}.")
                )
            }
            if (!sub.active) {
                return Result.failure(
                    IllegalStateException("This employee PIN was removed by ${sub.companyName} and can no longer be used.")
                )
            }
            if (sub.isCurrentlySuspended()) {
                return Result.failure(
                    IllegalStateException("This employee sub-account is currently suspended by ${sub.companyName}.")
                )
            }
            if (sub.ownerId == uid) {
                return Result.failure(
                    IllegalStateException("You are the owner of ${sub.companyName}. Sign in with another Google account to use an employee PIN.")
                )
            }
            if (sub.claimedUserId.isNotBlank() && sub.claimedUserId != uid) {
                return Result.failure(
                    IllegalStateException("This unique PIN is already bound to another employee account.")
                )
            }

            val nowMs = System.currentTimeMillis()
            if (sub.claimedUserId.isBlank()) {
                subRef.update(
                    mapOf(
                        "subName" to fullName,
                        "claimedUserId" to uid,
                        "claimedEmail" to myEmail.trim().take(120),
                        "claimedAtMillis" to nowMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else if (sub.subName != fullName) {
                runCatching {
                    subRef.update(
                        mapOf(
                            "subName" to fullName,
                            "doNotDisturb" to sub.doNotDisturb,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            val resolvedSub = sub.copy(
                id = subId,
                subName = fullName,
                claimedUserId = uid,
                claimedEmail = myEmail.trim().take(120)
            )

            // Update caller profile & directory to Employee Sub-Account scoped to this company
            // Automatically flag B2B sub-accounts as 18+ verified under the parent account
            val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR).toLong()
            val existingBirthYear = runCatching {
                db.collection("users").document(uid).get().await().getLong("birthYear") ?: 0L
            }.getOrDefault(0L)
            val resolvedAdultBirthYear =
                if (existingBirthYear in 1900L..(currentYear - 18L)) existingBirthYear else 1995L
            db.collection("users").document(uid).update(
                mapOf(
                    "companySubAccount" to true,
                    "parentCompanyOwnerId" to sub.ownerId,
                    "companyName" to sub.companyName.take(60),
                    "companyThreadId" to sub.companyThreadId,
                    "subAccountId" to subId,
                    "displayName" to fullName,
                    "doNotDisturb" to resolvedSub.doNotDisturb,
                    "age13Verified" to true,
                    "adultVerified" to true,
                    "birthYear" to resolvedAdultBirthYear,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            runCatching {
                val dirRef = db.collection("userDirectory").document(uid)
                if (dirRef.get().await().exists()) {
                    dirRef.update(
                        mapOf(
                            "displayName" to fullName,
                            "companySubAccount" to true,
                            "parentCompanyOwnerId" to sub.ownerId,
                            "doNotDisturb" to resolvedSub.doNotDisturb,
                            "proMember" to false,
                            "proLifetime" to false,
                            "proTier" to ProTier.FREE.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // Join the company private group DM
            val threadRef = db.collection("directThreads").document(sub.companyThreadId)
            val threadSnap = threadRef.get().await()
            if (threadSnap.exists()) {
                val thread = threadSnap.toObject(DirectThread::class.java)
                if (thread != null) {
                    val updatedParticipants = (thread.participantIds + uid).distinct()
                    val updatedNames = thread.participantNamesById.toMutableMap().apply {
                        put(uid, fullName)
                    }
                    threadRef.update(
                        mapOf(
                            "participantIds" to updatedParticipants,
                            "participantNamesById" to updatedNames,
                            "lastMessageText" to "$fullName joined ${sub.companyName}",
                            "lastMessageSenderId" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            Result.success(resolvedSub)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, subPath)
            Result.failure(e)
        }
    }

    // --- LIVE AUDIO / PTT TRAFFIC CONTROLS & ADMIN HISTORY LOOKUP ---

    /**
     * Force-releases a stuck or noisy microphone/PTT transmission in a Chat Room and signals
     * all connected clients to drop active mic capture and reset Android AudioManager focus cleanly.
     */
    suspend fun forceReleaseRoomMic(
        room: ChatRoom,
        actorName: String,
        actorTier: StaffTier,
        targetUserId: String? = null,
        targetName: String? = null
    ): Result<Int> {
        val path = "rooms/${room.id}"
        return try {
            val uid = requireUserId()
            require(room.hasModPrivileges(uid, actorTier)) {
                "Only Staff, Admins, or Room Moderators can force-release the microphone."
            }
            val safeActor = actorName.trim().ifBlank { "Staff" }.take(40)
            val now = System.currentTimeMillis()
            val roomRef = db.collection("rooms").document(room.id)

            // 1. Stamp room micOverrideAtMillis (+ clear adminMicPriorityActive if Admin)
            val roomUpdates = mutableMapOf<String, Any>(
                "micOverrideAtMillis" to now,
                "micOverrideByName" to safeActor,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (actorTier.isAdmin() && room.adminMicPriorityActive) {
                roomUpdates["adminMicPriorityActive"] = false
            }
            roomRef.update(roomUpdates).await()

            // 2. Clear stuck participant micActive & speakingLevel flags in Firestore
            var clearedCount = 0
            val participantsSnap = runCatching {
                roomRef.collection("participants").get().await()
            }.getOrNull()
            participantsSnap?.documents?.forEach { doc ->
                val p = runCatching { doc.toObject(RoomParticipant::class.java) }.getOrNull()
                    ?: return@forEach
                val matchesTarget = targetUserId.isNullOrBlank() || p.userId == targetUserId
                val shouldReset = matchesTarget && (p.micActive || p.speakingLevel > 0.0)
                if (!shouldReset) return@forEach
                // Non-admins cannot override an Admin participant doc
                if (!actorTier.isAdmin() && p.staffTierEnum() == StaffTier.ADMIN && p.userId != uid) {
                    return@forEach
                }
                runCatching {
                    doc.reference.update(
                        mapOf(
                            "micActive" to false,
                            "speakingLevel" to 0.0,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    clearedCount++
                }
            }

            // 3. Post concise system notice & audit log
            val targetDesc = targetName?.trim()?.takeIf { it.isNotBlank() }?.let { "$it's mic" } ?: "the stage mic"
            runCatching {
                sendMessage(
                    roomId = room.id,
                    senderName = safeActor,
                    senderRole = if (room.hostId == uid) ParticipantRole.HOST else ParticipantRole.MODERATOR,
                    senderTier = actorTier,
                    text = "🎙️ $safeActor force-released $targetDesc & reset audio focus.",
                    messageType = MessageType.MOD_NOTICE
                )
            }
            runCatching {
                writeModLog(
                    roomId = room.id,
                    actorId = uid,
                    actorName = safeActor,
                    targetUserId = targetUserId.orEmpty(),
                    targetName = targetName.orEmpty(),
                    actionType = ModActionType.STAGE_MUTE,
                    reason = "Force-released $targetDesc & reset mic focus"
                )
            }
            Result.success(clearedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Force-releases a stuck or noisy PTT transmission in a DM or Group DM and broadcasts
     * a mic override timestamp so connected devices drop transmission and reset audio focus cleanly.
     */
    suspend fun forceReleaseDirectThreadMic(
        thread: DirectThread,
        actorName: String,
        actorTier: StaffTier
    ): Result<Unit> {
        val path = "directThreads/${thread.id}"
        return try {
            val uid = requireUserId()
            val allowed = actorTier.isStaff() || (thread.isGroup && thread.isGroupAdmin(uid))
            require(allowed) {
                "Only Staff, Admins, or the Group DM Admin can force-release the PTT microphone."
            }
            val safeActor = actorName.trim().ifBlank { "Staff" }.take(40)
            val updates = mutableMapOf<String, Any>(
                "pttMicOverrideAtMillis" to System.currentTimeMillis(),
                "pttMicOverrideByName" to safeActor,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (thread.isGroup && thread.groupAdminTalking) {
                updates["groupAdminTalking"] = false
            }
            db.collection("directThreads").document(thread.id).update(updates).await()
            if (actorTier.isStaff()) {
                recordStaffActionLog(
                    category = StaffAuditCategory.MUTE,
                    actionType = "DM_MIC_OVERRIDE",
                    actionLabel = "Force-Released Group DM PTT Mic",
                    actorId = uid,
                    actorName = safeActor,
                    actorTier = actorTier,
                    roomId = thread.id,
                    roomTitle = thread.groupName.ifBlank { "Direct Thread" },
                    durationLabel = "Instant",
                    reason = "Reset stuck/noisy PTT mic focus in DM/Group"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Triggers a real-time Force-Disconnect / Session Reset for a target user so any stuck
     * audio, voice call, video call, room media, or PTT connection drops cleanly and lets
     * them reconnect fresh. Available to Staff & Admins (Support cannot target Admins/Owner).
     */
    suspend fun forceDisconnectUserSessions(
        targetUserId: String,
        targetName: String,
        actorName: String,
        actorTier: StaffTier,
        reason: String = "Session reset by staff"
    ): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            val uid = requireUserId()
            require(actorTier.isStaff()) { "Only Support Staff or Admins can force-disconnect sessions." }
            require(targetUserId.isNotBlank()) { "Invalid target user." }

            val safeActor = actorName.trim().ifBlank { "Staff" }.take(40)
            val safeReason = reason.trim().ifBlank { "Session reset so you can reconnect cleanly" }.take(200)
            val now = System.currentTimeMillis()

            // 1. Signal the target user's device to drop all active PTT, voice call, video, and room media
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "forceSessionResetAtMillis" to now,
                    "forceSessionResetByName" to safeActor,
                    "forceSessionResetReason" to safeReason,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // 2. Best-effort immediate server-side cleanup of any ghost/stuck room participant media state
            runCatching {
                val liveRooms = db.collection("rooms")
                    .whereEqualTo("status", RoomStatus.LIVE.name)
                    .get()
                    .await()
                liveRooms.documents.forEach { roomDoc ->
                    runCatching {
                        val pRef = roomDoc.reference.collection("participants").document(targetUserId)
                        val pSnap = pRef.get().await()
                        if (pSnap.exists()) {
                            val micOn = pSnap.getBoolean("micActive") == true
                            val camOn = pSnap.getBoolean("camActive") == true
                            val lvl = pSnap.getDouble("speakingLevel") ?: 0.0
                            if (micOn || camOn || lvl > 0.0) {
                                pRef.update(
                                    mapOf(
                                        "micActive" to false,
                                        "camActive" to false,
                                        "speakingLevel" to 0.0,
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                ).await()
                            }
                        }
                    }
                }
            }

            // 3. Log a concise internal staff note if the user already has a moderation file (best-effort)
            runCatching {
                val safeTarget = targetName.trim().ifBlank { "User" }.take(40)
                addStaffNoteToUserFile(
                    targetUserId = targetUserId,
                    targetName = safeTarget,
                    staffName = safeActor,
                    staffTier = actorTier,
                    noteText = "⚡ Force-disconnected / reset live audio, video & PTT sessions ($safeReason)."
                )
            }
            recordStaffActionLog(
                category = StaffAuditCategory.SESSION,
                actionType = "FORCE_DISCONNECT",
                actionLabel = "Force-Disconnected / Reset Sessions",
                actorId = uid,
                actorName = safeActor,
                actorTier = actorTier,
                targetUserId = targetUserId,
                targetName = targetName.trim().ifBlank { "User" },
                durationLabel = "Instant",
                reason = safeReason
            )

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Admin-only consolidated lookup loading a user's profile, moderation file, recent bans/mutes
     * across live rooms, safety reports, and perk grants in parallel for a single-screen review.
     */
    suspend fun loadAdminUserHistoryBundle(targetUserId: String): Result<AdminUserHistoryBundle> {
        return try {
            requireUserId()
            require(targetUserId.isNotBlank()) { "Invalid user ID." }

            val bundle = coroutineScope {
                val profileDeferred = async {
                    runCatching {
                        db.collection("users").document(targetUserId).get().await()
                            .toObject(UserProfile::class.java)
                    }.getOrNull()
                }
                val modFileDeferred = async {
                    runCatching {
                        db.collection("userModerationFiles").document(targetUserId).get().await()
                            .toObject(UserModerationFile::class.java)
                    }.getOrNull()
                }
                val reportsDeferred = async {
                    runCatching {
                        db.collection("safetyReports")
                            .whereEqualTo("targetUserId", targetUserId)
                            .get()
                            .await()
                            .toObjects(SafetyReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                            .take(40)
                    }.getOrDefault(emptyList())
                }
                val perkGrantsDeferred = async {
                    runCatching {
                        db.collection("perkGrants")
                            .whereEqualTo("targetUserId", targetUserId)
                            .get()
                            .await()
                            .toObjects(PerkGrant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.effectiveTimestampMillis() }
                            .take(40)
                    }.getOrDefault(emptyList())
                }
                val modLogsDeferred = async {
                    runCatching {
                        val collected = mutableListOf<ModerationLog>()
                        val roomIds = LinkedHashSet<String>()
                        roomIds += ChatRoom.VOX_CHAT_ROOM_ID
                        runCatching {
                            db.collection("rooms")
                                .limit(40)
                                .get()
                                .await()
                                .documents
                                .forEach { roomIds += it.id }
                        }
                        roomIds.forEach { rId ->
                            runCatching {
                                val logs = db.collection("rooms").document(rId)
                                    .collection("modLogs")
                                    .whereEqualTo("roomId", rId)
                                    .get()
                                    .await()
                                    .toObjects(ModerationLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                                    .filter { it.targetUserId == targetUserId }
                                collected += logs
                            }
                        }
                        collected.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }.take(50)
                    }.getOrDefault(emptyList())
                }

                AdminUserHistoryBundle(
                    userId = targetUserId,
                    profile = profileDeferred.await(),
                    moderationFile = modFileDeferred.await(),
                    modLogs = modLogsDeferred.await(),
                    safetyReports = reportsDeferred.await(),
                    perkGrants = perkGrantsDeferred.await()
                )
            }
            Result.success(bundle)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- STAFF ACTION & PERK AUDIT LOGS ---

    private fun formatDurationMinutesLabel(minutes: Long): String {
        val m = minutes.coerceAtLeast(1L)
        return when {
            m >= 1440L -> {
                val days = m / 1440L
                val remHours = (m % 1440L) / 60L
                if (remHours > 0L) "${days}d ${remHours}h" else if (days == 1L) "1 Day" else "$days Days"
            }
            m >= 60L -> {
                val hours = m / 60L
                val remMin = m % 60L
                if (remMin > 0L) "${hours}h ${remMin}m" else "${hours}h"
            }
            else -> "${m}m"
        }
    }

    private suspend fun resolveActorTierForAudit(actorId: String): StaffTier {
        val email = auth.currentUser?.email.orEmpty()
        if (email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) && auth.currentUser?.uid == actorId) {
            return StaffTier.ADMIN
        }
        return runCatching {
            val raw = db.collection("staffRoles").document(actorId).get().await().getString("staffTier")
            StaffTier.fromRaw(raw)
        }.getOrDefault(StaffTier.USER)
    }

    private suspend fun recordStaffActionLog(
        category: StaffAuditCategory,
        actionType: String,
        actionLabel: String,
        actorId: String,
        actorName: String,
        actorTier: StaffTier,
        targetUserId: String = "",
        targetName: String = "",
        roomId: String = "",
        roomTitle: String = "",
        durationLabel: String = "",
        reason: String = ""
    ) {
        runCatching {
            val nowMs = System.currentTimeMillis()
            db.collection("staffActionLogs").document().set(
                mapOf(
                    "category" to category.name,
                    "actionType" to actionType.trim().ifBlank { "ACTION" }.take(48),
                    "actionLabel" to actionLabel.trim().ifBlank { "Staff Action" }.take(80),
                    "actorId" to actorId.take(128),
                    "actorName" to actorName.trim().ifBlank { actorTier.label }.take(40),
                    "actorTier" to actorTier.name,
                    "targetUserId" to targetUserId.take(128),
                    "targetName" to targetName.trim().take(40),
                    "roomId" to roomId.take(260),
                    "roomTitle" to roomTitle.trim().take(60),
                    "durationLabel" to durationLabel.trim().take(40),
                    "reason" to reason.trim().take(300),
                    "createdAtMillis" to nowMs,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    fun observeStaffActionLogs(limitCount: Long = 180L): Flow<List<StaffActionLog>> = flow {
        val uid = requireUserId()
        val path = "staffActionLogs"
        emitAll(
            db.collection("staffActionLogs")
                .orderBy("createdAtMillis", Query.Direction.DESCENDING)
                .limit(limitCount)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StaffActionLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.effectiveTimestampMillis() }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    // --- QUIET ACTIVITY & LIMIT PEEK (STAFF & ADMIN READ-ONLY) ---

    suspend fun loadUserActivityLimitPeek(
        targetUserId: String,
        callerIsAdmin: Boolean
    ): Result<UserActivityLimitPeek> {
        return try {
            val callerUid = requireUserId()
            require(targetUserId.isNotBlank()) { "Invalid user ID." }
            val nowMs = System.currentTimeMillis()
            val last24hMs = nowMs - 24L * 60L * 60L * 1000L
            val nowMonthKey = com.example.media.UsageQuotaManager.currentUtcMonthKey(nowMs)
            val nowDayKey = com.example.media.UsageQuotaManager.currentUtcDayKey(nowMs)
            if (targetUserId == callerUid) {
                com.example.media.UsageQuotaManager.flushNow()
            }

            val peek = coroutineScope {
                val profileDef = async {
                    runCatching {
                        db.collection("users").document(targetUserId).get().await()
                            .toObject(UserProfile::class.java)
                    }.getOrNull()
                }
                val dirDef = async {
                    runCatching {
                        db.collection("userDirectory").document(targetUserId).get().await()
                            .toObject(DirectoryEntry::class.java)
                    }.getOrNull()
                }
                val staffRoleDef = async {
                    runCatching {
                        db.collection("staffRoles").document(targetUserId).get().await()
                            .toObject(StaffRole::class.java)
                    }.getOrNull()
                }
                val modFileDef = async {
                    runCatching {
                        db.collection("userModerationFiles").document(targetUserId).get().await()
                            .toObject(UserModerationFile::class.java)
                    }.getOrNull()
                }
                val reportsAgainstDef = async {
                    runCatching {
                        db.collection("safetyReports")
                            .whereEqualTo("targetUserId", targetUserId)
                            .get()
                            .await()
                            .toObjects(SafetyReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    }.getOrDefault(emptyList())
                }
                val reportsFiledDef = async {
                    runCatching {
                        db.collection("safetyReports")
                            .whereEqualTo("reporterId", targetUserId)
                            .get()
                            .await()
                            .size()
                    }.getOrDefault(0)
                }
                val limitHitsDef = async {
                    runCatching {
                        db.collection("usageLimitHits")
                            .whereEqualTo("userId", targetUserId)
                            .get()
                            .await()
                            .toObjects(UsageLimitHit::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                            .take(12)
                    }.getOrDefault(emptyList())
                }
                val roomActivityDef = async {
                    runCatching {
                        var roomMsgs = 0
                        var roomPtt = 0
                        val roomCooldowns = mutableListOf<String>()
                        val rooms = db.collection("rooms")
                            .limit(25)
                            .get()
                            .await()
                            .toObjects(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        rooms.forEach { r ->
                            val rTitle = r.title.ifBlank { "Room" }
                            val bounceUntil = r.bouncedUntilByUserId[targetUserId] ?: 0L
                            if (bounceUntil > nowMs) {
                                val rem = r.remainingBounceLabel(targetUserId, nowMs)
                                roomCooldowns += "Bounced from $rTitle ($rem)"
                            }
                            if (targetUserId in r.bannedUserIds) {
                                roomCooldowns += "Banned from $rTitle"
                            }
                            if (targetUserId in r.mutedUserIds) {
                                roomCooldowns += "Muted in $rTitle"
                            }
                            runCatching {
                                val msgs = db.collection("rooms").document(r.id)
                                    .collection("messages")
                                    .whereEqualTo("roomId", r.id)
                                    .get()
                                    .await()
                                    .toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                                msgs.forEach { m ->
                                    val ts = m.createdAt?.toDate()?.time ?: 0L
                                    if (m.senderId == targetUserId && ts >= last24hMs && m.messageType == MessageType.TEXT.name) {
                                        if (m.audioBase64.isNotBlank()) roomPtt++ else roomMsgs++
                                    }
                                }
                            }
                        }
                        Triple(roomMsgs, roomPtt, roomCooldowns.toList())
                    }.getOrDefault(Triple(0, 0, emptyList<String>()))
                }
                val dmActivityDef = async {
                    runCatching {
                        var dmMsgs = 0
                        var dmPtt = 0
                        val candidateThreads = LinkedHashSet<String>()
                        // Check staff-accessible threads (support help / reported / official) + shared threads with caller
                        runCatching {
                            db.collection("directThreads")
                                .whereArrayContains("participantIds", callerUid)
                                .get()
                                .await()
                                .toObjects(DirectThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                                .filter { targetUserId in it.participantIds }
                                .forEach { candidateThreads += it.id }
                        }
                        runCatching {
                            db.collection("directThreads")
                                .whereEqualTo("staffHelpRequested", true)
                                .get()
                                .await()
                                .toObjects(DirectThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                                .filter { targetUserId in it.participantIds }
                                .forEach { candidateThreads += it.id }
                        }
                        runCatching {
                            db.collection("directThreads")
                                .whereEqualTo("reportStaffAccessOpen", true)
                                .get()
                                .await()
                                .toObjects(DirectThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                                .filter { targetUserId in it.participantIds }
                                .forEach { candidateThreads += it.id }
                        }
                        candidateThreads.take(15).forEach { tid ->
                            runCatching {
                                val msgs = db.collection("directThreads").document(tid)
                                    .collection("messages")
                                    .whereEqualTo("threadId", tid)
                                    .get()
                                    .await()
                                    .toObjects(DirectMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                                msgs.forEach { m ->
                                    val ts = m.createdAt?.toDate()?.time ?: 0L
                                    if (m.senderId == targetUserId && ts >= last24hMs) {
                                        if (m.audioBase64.isNotBlank()) dmPtt++ else dmMsgs++
                                    }
                                }
                            }
                        }
                        dmMsgs to dmPtt
                    }.getOrDefault(0 to 0)
                }

                val profile = profileDef.await()
                val dir = dirDef.await()
                val staffRole = staffRoleDef.await()
                val modFile = modFileDef.await()
                val reportsAgainst = reportsAgainstDef.await()
                val reportsFiled = reportsFiledDef.await()
                val limitHits = limitHitsDef.await()
                val (roomMsgs, roomPtt, roomCooldowns) = roomActivityDef.await()
                val (dmMsgs, dmPtt) = dmActivityDef.await()

                val targetStaffTier = staffRole?.tierEnum() ?: dir?.tierEnum() ?: StaffTier.USER
                val effTier = profile?.effectiveProTier(targetStaffTier)
                    ?: if (targetStaffTier.isStaff()) ProTier.VIP_PRO else ProTier.FREE
                val isUnlimitedStaff = targetStaffTier.isStaff()

                val q = profile?.usageQuota.orEmpty()
                val qMonth = q["monthKey"] ?: 0L
                val qDay = q["dayKey"] ?: 0L
                val localQuota = if (targetUserId == callerUid) {
                    com.example.media.UsageQuotaManager.snapshot.value.takeIf { it.userId == callerUid }
                } else {
                    null
                }
                val pttMonthSec = maxOf(
                    if (qMonth == nowMonthKey) (q["pttMonthSec"] ?: 0L).coerceAtLeast(0L) else 0L,
                    if (localQuota?.monthKey == nowMonthKey) localQuota.pttMonthSec.coerceAtLeast(0L) else 0L
                )
                val voiceDaySec = maxOf(
                    if (qDay == nowDayKey) (q["voiceDaySec"] ?: 0L).coerceAtLeast(0L) else 0L,
                    if (localQuota?.dayKey == nowDayKey) localQuota.voiceDaySec.coerceAtLeast(0L) else 0L
                )
                val voiceMonthSec = maxOf(
                    if (qMonth == nowMonthKey) (q["voiceMonthSec"] ?: 0L).coerceAtLeast(0L) else 0L,
                    if (localQuota?.monthKey == nowMonthKey) localQuota.voiceMonthSec.coerceAtLeast(0L) else 0L
                )
                val videoDaySec = maxOf(
                    if (qDay == nowDayKey) (q["videoDaySec"] ?: 0L).coerceAtLeast(0L) else 0L,
                    if (localQuota?.dayKey == nowDayKey) localQuota.videoDaySec.coerceAtLeast(0L) else 0L
                )
                val videoMonthSec = maxOf(
                    if (qMonth == nowMonthKey) (q["videoMonthSec"] ?: 0L).coerceAtLeast(0L) else 0L,
                    if (localQuota?.monthKey == nowMonthKey) localQuota.videoMonthSec.coerceAtLeast(0L) else 0L
                )
                val voiceNotesMonthUsed = maxOf(
                    if (qMonth == nowMonthKey) (q["voiceNotesMonthCount"] ?: 0L).coerceAtLeast(0L).toInt() else 0,
                    if (localQuota?.monthKey == nowMonthKey) localQuota.voiceNotesMonthCount.coerceAtLeast(0) else 0
                )

                val pttUntil = profile?.unlimitedPttUntilMillis() ?: 0L
                val voiceUntil = profile?.unlimitedVoiceUntilMillis() ?: 0L
                val videoUntil = profile?.unlimitedVideoUntilMillis() ?: 0L
                val activePasses = buildMap<String, String> {
                    UserProfile.formatUnlimitedPassRemaining(pttUntil, nowMs)?.let { put("PTT Live", it) }
                    UserProfile.formatUnlimitedPassRemaining(voiceUntil, nowMs)?.let { put("Voice Calls", it) }
                    UserProfile.formatUnlimitedPassRemaining(videoUntil, nowMs)?.let { put("Video Calls", it) }
                }

                val isPaidOrPro = isUnlimitedStaff ||
                    effTier != ProTier.FREE ||
                    (profile?.totalSpentCents ?: 0L) > 0L ||
                    (profile?.pointsBalance ?: 0L) > 0L
                val storiesUsed = profile?.recentDiscoveryPhotosCount(nowMs) ?: 0
                val storiesLimit: Int? = if (isPaidOrPro) null else 3

                val picUploads10m = profile?.recentPictureUploadsCount(nowMs) ?: 0
                val remPicUploads10m = profile?.remainingPictureUploads(nowMs) ?: 10
                val recentAddPeople = profile?.addPeopleTimestamps?.count { nowMs - it < 24L * 60L * 60L * 1000L } ?: 0
                val recentSpam = profile?.spamViolationTimestamps?.count { nowMs - it < 24L * 60L * 60L * 1000L } ?: 0

                val cooldowns = mutableListOf<String>()
                if (profile?.globallyBanned == true) {
                    cooldowns += "Account Globally Banned"
                }
                if (profile != null && profile.suspendedUntilMillis > nowMs) {
                    cooldowns += "Account Suspended (${profile.remainingSuspensionLabel(nowMs)})"
                } else if (modFile?.isCurrentlySuspended(nowMs) == true) {
                    cooldowns += "Investigation Suspension (${modFile.remainingSuspensionLabel(nowMs)})"
                }
                profile?.activeFeatureRestrictionBadges(nowMs).orEmpty().forEach { (label, _) ->
                    cooldowns += label
                }
                cooldowns += roomCooldowns
                if (remPicUploads10m <= 2) {
                    cooldowns += "Photo upload rate window: $picUploads10m/10 used in last 10m"
                }
                if (recentSpam > 0) {
                    cooldowns += "$recentSpam spam/flood violation${if (recentSpam == 1) "" else "s"} in last 24h"
                }

                val proStatus = when {
                    targetStaffTier == StaffTier.ADMIN -> "Admin (Unlimited)"
                    targetStaffTier == StaffTier.SUPPORT -> "Support Staff (Unlimited)"
                    profile?.proLifetime == true -> "VOX Pro Lifetime"
                    effTier != ProTier.FREE -> {
                        val exp = profile?.proExpiresAtMillis ?: 0L
                        val remLabel = if (exp > nowMs) {
                            val days = ((exp - nowMs + 86_399_999L) / 86_400_000L).coerceAtLeast(1L)
                            " · ${days}d left"
                        } else ""
                        "${effTier.label}$remLabel"
                    }
                    else -> "Free Tier"
                }

                UserActivityLimitPeek(
                    userId = targetUserId,
                    displayName = profile?.displayName?.ifBlank { null } ?: dir?.displayName?.ifBlank { null } ?: "User",
                    handle = profile?.handle?.ifBlank { null } ?: dir?.handle.orEmpty(),
                    staffTier = targetStaffTier,
                    effectiveProTier = effTier,
                    proStatusLabel = proStatus,
                    profile = profile,
                    moderationFile = modFile,
                    recentRoomMessages24h = roomMsgs,
                    recentRoomPttClips24h = roomPtt,
                    recentDmMessages24h = dmMsgs,
                    recentDmPttClips24h = dmPtt,
                    pttMonthUsedMin = (pttMonthSec / 60L).toInt(),
                    pttMonthUsedSec = pttMonthSec,
                    pttMonthLimitMin = if (isUnlimitedStaff || pttUntil > nowMs) null else effTier.pttMonthlyLimitMinutes,
                    voiceDayUsedMin = (voiceDaySec / 60L).toInt(),
                    voiceDayUsedSec = voiceDaySec,
                    voiceDayLimitMin = if (isUnlimitedStaff || voiceUntil > nowMs) null else effTier.voiceDailyLimitMinutes,
                    voiceMonthUsedMin = (voiceMonthSec / 60L).toInt(),
                    voiceMonthUsedSec = voiceMonthSec,
                    voiceMonthLimitMin = if (isUnlimitedStaff || voiceUntil > nowMs) null else effTier.voiceMonthlyLimitMinutes,
                    videoDayUsedMin = (videoDaySec / 60L).toInt(),
                    videoDayUsedSec = videoDaySec,
                    videoDayLimitMin = if (isUnlimitedStaff || videoUntil > nowMs) null else effTier.videoDailyLimitMinutes,
                    videoMonthUsedMin = (videoMonthSec / 60L).toInt(),
                    videoMonthUsedSec = videoMonthSec,
                    videoMonthLimitMin = if (isUnlimitedStaff || videoUntil > nowMs) null else effTier.videoMonthlyLimitMinutes,
                    voiceNotesMonthUsed = voiceNotesMonthUsed,
                    voiceNotesMonthLimit = if (isUnlimitedStaff) null else (profile?.voiceNoteMonthlyLimit(targetStaffTier, nowMs) ?: effTier.voiceNoteMonthlyLimit),
                    voiceNoteMaxDurationSec = if (isUnlimitedStaff) null else (profile?.voiceNoteMaxDurationSeconds(targetStaffTier, nowMs) ?: effTier.voiceNoteMaxDurationSeconds),
                    storiesUsedThisWeek = storiesUsed,
                    storiesWeeklyLimit = storiesLimit,
                    recentPicUploads10m = picUploads10m,
                    remainingPicUploads10m = remPicUploads10m,
                    recentAddPeopleCount = recentAddPeople,
                    recentSpamViolationsCount = recentSpam,
                    activeUnlimitedPasses = activePasses,
                    activeCooldowns = cooldowns.distinct(),
                    recentLimitHits = if (callerIsAdmin || limitHits.isNotEmpty()) limitHits else emptyList(),
                    reportsAgainstCount = maxOf(reportsAgainst.size, modFile?.reportCount ?: 0),
                    openReportsCount = reportsAgainst.count { it.statusEnum() == ReportStatus.OPEN },
                    reportsFiledByUserCount = reportsFiled,
                    warningCount = modFile?.warningCount ?: 0,
                    recentReportsAgainst = reportsAgainst.take(15)
                )
            }
            Result.success(peek)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- GLOBAL ACTIVE ROOMS & DMS STATUS NOTICE BANNER ---

    fun observeGlobalChatNotice(): Flow<GlobalChatNotice?> = flow {
        val uid = requireUserId()
        val path = "globalChatNotices/active"
        emitAll(
            db.collection("globalChatNotices").document("active")
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.safeToObject(
                        GlobalChatNotice::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.GET, path)
                    }
                    emit(null)
                }
        )
    }

    suspend fun publishGlobalChatNotice(
        category: GlobalNoticeCategory,
        targetScope: GlobalNoticeTarget,
        title: String,
        message: String,
        durationMinutes: Long,
        senderName: String,
        senderTier: StaffTier
    ): Result<Unit> {
        val path = "globalChatNotices/active"
        return try {
            val uid = requireUserId()
            require(senderTier.isAdmin()) { "Only Admins can publish status notices." }
            val cleanMessage = message.trim().take(220)
            require(cleanMessage.isNotBlank()) { "Enter a notice message to broadcast." }
            val cleanTitle = title.trim().take(50)
            val safeSender = senderName.trim().ifBlank { senderTier.label }.take(40)
            val nowMs = System.currentTimeMillis()
            val expiresAt = if (durationMinutes > 0L) nowMs + durationMinutes * 60_000L else 0L

            db.collection("globalChatNotices").document("active").set(
                mapOf(
                    "active" to true,
                    "category" to category.name,
                    "targetScope" to targetScope.name,
                    "title" to cleanTitle,
                    "message" to cleanMessage,
                    "senderId" to uid,
                    "senderName" to safeSender,
                    "senderTier" to senderTier.name,
                    "expiresAtMillis" to expiresAt,
                    "publishedAtMillis" to nowMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            recordStaffActionLog(
                category = StaffAuditCategory.BROADCAST,
                actionType = "ALL_ROOMS_NOTICE",
                actionLabel = "Broadcast ${category.label} Notice (${targetScope.shortLabel})".take(80),
                actorId = uid,
                actorName = safeSender,
                actorTier = senderTier,
                durationLabel = if (durationMinutes > 0L) formatDurationMinutesLabel(durationMinutes) else "Until cleared",
                reason = if (cleanTitle.isNotBlank()) "$cleanTitle: $cleanMessage" else cleanMessage
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun clearGlobalChatNotice(
        actorName: String,
        actorTier: StaffTier
    ): Result<Unit> {
        val path = "globalChatNotices/active"
        return try {
            val uid = requireUserId()
            require(actorTier.isAdmin()) { "Only Admins can clear status notices." }
            val safeSender = actorName.trim().ifBlank { actorTier.label }.take(40)
            db.collection("globalChatNotices").document("active").set(
                mapOf(
                    "active" to false,
                    "category" to GlobalNoticeCategory.NOTICE.name,
                    "targetScope" to GlobalNoticeTarget.ALL.name,
                    "title" to "",
                    "message" to "",
                    "senderId" to uid,
                    "senderName" to safeSender,
                    "senderTier" to actorTier.name,
                    "expiresAtMillis" to 0L,
                    "publishedAtMillis" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recordStaffActionLog(
                category = StaffAuditCategory.BROADCAST,
                actionType = "CLEAR_ROOMS_NOTICE",
                actionLabel = "Cleared Active Rooms/DMs Banner",
                actorId = uid,
                actorName = safeSender,
                actorTier = actorTier,
                durationLabel = "Cleared",
                reason = "Status banner ended by $safeSender"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Read-only Admin snapshot of a target user's currently active PTT sessions,
     * Voice Call sessions, and Video Call sessions across DMs and Live Rooms.
     */
    suspend fun loadUserCurrentSessions(targetUserId: String): Result<UserCurrentSessionsSnapshot> {
        if (!isCurrentUserAdmin()) {
            return Result.failure(SecurityException("Only Admins can view user live sessions."))
        }
        val cleanUid = targetUserId.trim()
        if (cleanUid.isBlank()) {
            return Result.failure(IllegalArgumentException("Missing user ID."))
        }
        val path = "directThreads"
        return try {
            requireUserId()
            val nowMs = System.currentTimeMillis()
            coroutineScope {
                val dmThreadsDef = async {
                    db.collection("directThreads")
                        .whereArrayContains("participantIds", cleanUid)
                        .get()
                        .await()
                        .toObjects(DirectThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                val liveRoomsDef = async {
                    runCatching {
                        db.collection("rooms")
                            .whereEqualTo("status", RoomStatus.LIVE.name)
                            .limit(30)
                            .get()
                            .await()
                            .toObjects(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }.getOrDefault(emptyList())
                }

                val dmThreads = dmThreadsDef.await()
                val liveRooms = liveRoomsDef.await()

                val pttSessions = mutableListOf<UserActivePttSession>()
                val voiceCallSessions = mutableListOf<UserActiveVoiceCallSession>()
                val videoCallSessions = mutableListOf<UserActiveVideoSession>()

                dmThreads.forEach { t ->
                    if (t.id.isBlank() || t.hasAnyBlock() || t.isUserKicked(cleanUid)) return@forEach
                    val title = t.displayTitle(cleanUid).ifBlank {
                        if (t.isGroup) "Group DM" else "Direct Message"
                    }

                    // 1. Active PTT live session
                    val userInPtt = t.isPttEnabledFor(cleanUid) || t.isPttListenOnlyEnabledFor(cleanUid)
                    if (!t.groupDisabled && userInPtt) {
                        val activeMemberIds = (t.pttEnabledUserIds + t.pttListenOnlyUserIds).distinct()
                        val memberNames = activeMemberIds.map { memberId ->
                            t.participantNamesById[memberId]?.takeIf { it.isNotBlank() }
                                ?: when (memberId) {
                                    t.userAId -> t.userAName.takeIf { it.isNotBlank() }
                                    t.userBId -> t.userBName.takeIf { it.isNotBlank() }
                                    else -> null
                                }
                                ?: "Member"
                        }.distinct()
                        pttSessions += UserActivePttSession(
                            threadId = t.id,
                            title = title,
                            isGroup = t.isGroup,
                            participantCount = t.participantIds.size.coerceAtLeast(activeMemberIds.size),
                            activePttMemberNames = memberNames,
                            isLiveRoomAudio = t.pttEnabledUserIds.isNotEmpty()
                        )
                    }

                    // 2. Active / Ringing DM Voice Call session
                    val voiceActive = t.isVoiceCallActiveSignal() &&
                        (t.voiceCallAcceptedByIds.contains(cleanUid) ||
                            t.voiceCallCallerId == cleanUid ||
                            (!t.isGroup && t.participantIds.contains(cleanUid) &&
                                !t.voiceCallDeclinedByIds.contains(cleanUid)))
                    val voiceRinging = t.voiceCallState == DirectThread.VOICE_CALL_RINGING &&
                        t.voiceCallId.isNotBlank() &&
                        (t.voiceCallStartedAtMillis <= 0L ||
                            (nowMs - t.voiceCallStartedAtMillis) <= DirectThread.VOICE_CALL_RING_TIMEOUT_MS) &&
                        (t.voiceCallCallerId == cleanUid ||
                            (t.participantIds.contains(cleanUid) && !t.voiceCallDeclinedByIds.contains(cleanUid)))
                    if (voiceActive || voiceRinging) {
                        val stateLabel = when {
                            voiceActive -> "In Live DM Call"
                            t.voiceCallCallerId == cleanUid -> "Calling (Ringing)"
                            else -> "Incoming Call Ringing"
                        }
                        voiceCallSessions += UserActiveVoiceCallSession(
                            sourceType = "DM_CALL",
                            targetId = t.id,
                            title = title,
                            stateLabel = stateLabel,
                            isGroup = t.isGroup
                        )
                    }

                    // 3. Active DM Video broadcast session
                    if (t.isBroadcastingVideo(cleanUid)) {
                        videoCallSessions += UserActiveVideoSession(
                            sourceType = "DM_VIDEO",
                            targetId = t.id,
                            title = title,
                            stateLabel = "Camera Live in ${if (t.isGroup) "Group DM" else "DM"}",
                            isGroup = t.isGroup
                        )
                    }
                }

                // 4. Live Room stage mic / camera participation
                val roomParticipants = liveRooms.map { room ->
                    async {
                        val p = runCatching {
                            db.collection("rooms")
                                .document(room.id)
                                .collection("participants")
                                .document(cleanUid)
                                .get()
                                .await()
                                .toObject(RoomParticipant::class.java)
                        }.getOrNull()
                        room to p
                    }
                }.awaitAll()

                roomParticipants.forEach { (room, participant) ->
                    if (participant != null) {
                        val roomTitle = room.title.ifBlank { "Live Room" }
                        if (participant.micActive) {
                            voiceCallSessions += UserActiveVoiceCallSession(
                                sourceType = "ROOM",
                                targetId = room.id,
                                title = roomTitle,
                                stateLabel = "Live Room Mic (${participant.role})",
                                isGroup = true
                            )
                        }
                        if (participant.camActive) {
                            videoCallSessions += UserActiveVideoSession(
                                sourceType = "ROOM",
                                targetId = room.id,
                                title = roomTitle,
                                stateLabel = "Live Room Video (${participant.role})",
                                isGroup = true
                            )
                        }
                    }
                }

                Result.success(
                    UserCurrentSessionsSnapshot(
                        targetUserId = cleanUid,
                        pttSessions = pttSessions,
                        voiceCallSessions = voiceCallSessions,
                        videoCallSessions = videoCallSessions,
                        loadedAtMillis = nowMs
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    /**
     * Strictly read-only, Admin-only (not Support Staff) invisible fetch of all DM threads involving [targetUserId].
     * Performs zero writes, read-receipt updates, or presence side effects.
     */
    suspend fun loadUserDirectThreadsInvisible(targetUserId: String): Result<List<DirectThread>> {
        if (!isCurrentUserAdmin()) {
            return Result.failure(SecurityException("Only Admins can view user DMs invisibly."))
        }
        val cleanUid = targetUserId.trim()
        if (cleanUid.isBlank()) {
            return Result.failure(IllegalArgumentException("Missing user ID."))
        }
        val path = "directThreads"
        return try {
            requireUserId()
            val threads = db.collection("directThreads")
                .whereArrayContains("participantIds", cleanUid)
                .get()
                .await()
                .toObjects(DirectThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
            Result.success(threads)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    /**
     * Strictly read-only, Admin-only (not Support Staff) invisible fetch of DM chat history for [threadId].
     * Performs zero writes or read-receipt updates.
     */
    suspend fun loadDirectThreadMessagesInvisible(
        threadId: String,
        limitCount: Long = 150L
    ): Result<List<DirectMessage>> {
        if (!isCurrentUserAdmin()) {
            return Result.failure(SecurityException("Only Admins can view DM chat history invisibly."))
        }
        val cleanThreadId = threadId.trim()
        if (cleanThreadId.isBlank()) {
            return Result.failure(IllegalArgumentException("Missing thread ID."))
        }
        val path = "directThreads/$cleanThreadId/messages"
        return try {
            requireUserId()
            val messages = db.collection("directThreads")
                .document(cleanThreadId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limitCount.coerceIn(20L, 250L))
                .get()
                .await()
                .toObjects(DirectMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            Result.success(messages)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }
}







