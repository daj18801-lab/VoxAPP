package com.example.media

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.DirectThread
import com.example.data.DirectoryEntry
import com.example.data.PttInvite
import com.example.data.PttInviteOutcomeEvent
import com.example.data.PttInviteOutcomeType
import com.example.data.PttInviteTriggerResult
import com.example.data.PttRateLimitDecision
import com.example.notifications.DirectMessageNotificationHelper
import com.example.security.PttRateLimitManager
import com.example.widget.VoxPttWidgetActionHandler
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.concurrent.ConcurrentHashMap

/**
 * Central real-time coordinator for the Live PTT Invite Approval workflow across:
 * - 1-on-1 DMs
 * - Group DMs
 * - Lockscreen (`LockScreenPttActivity`)
 * - Home-Screen Widget (`VoxPttWidgetProvider` / `VoxPttWidgetActionHandler`)
 *
 * Manages:
 * 1. Checking each recipient's Always PTT preference (including Group DM personal opt-outs).
 * 2. Enforcing server-side anti-spam rate limits via [PttRateLimitManager].
 * 3. Creating `pttInvites/{inviteId}` documents for recipients without Always PTT enabled.
 * 4. Real-time incoming invite alerts (high-priority notifications + in-app / lockscreen banners).
 * 5. Handling Accept / Reject / Leave Voice Note responses, including immediate sender-side
 *    session teardown on 1-on-1 rejections or voice-note diversions while keeping Group DM
 *    sessions alive for everyone else.
 */
object LivePttInviteCoordinator {
    private const val TAG = "LivePttInviteCoord"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var activeUid: String? = null
    @Volatile
    private var appContextRef: Context? = null

    private var incomingListener: ListenerRegistration? = null
    private var outgoingListener: ListenerRegistration? = null

    private val _incomingInvites = MutableStateFlow<List<PttInvite>>(emptyList())
    val incomingInvites: StateFlow<List<PttInvite>> = _incomingInvites.asStateFlow()

    private val _outgoingPendingInvitesByDmId = MutableStateFlow<Map<String, PttInvite>>(emptyMap())
    val outgoingPendingInvitesByDmId: StateFlow<Map<String, PttInvite>> =
        _outgoingPendingInvitesByDmId.asStateFlow()

    private val _senderOutcomeEvents = MutableSharedFlow<PttInviteOutcomeEvent>(extraBufferCapacity = 16)
    val senderOutcomeEvents: SharedFlow<PttInviteOutcomeEvent> = _senderOutcomeEvents.asSharedFlow()

    private val _inAppVoiceNoteRequestDmId = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val inAppVoiceNoteRequestDmId: SharedFlow<String> = _inAppVoiceNoteRequestDmId.asSharedFlow()

    // Track already-processed response entries (`inviteId:responderUid:responseValue`) to avoid duplicate alerts/teardowns.
    private val processedSenderResponses = ConcurrentHashMap.newKeySet<String>()
    private val inFlightInviteResponses = ConcurrentHashMap.newKeySet<String>()
    private val acceptedInviteIdByDmId = ConcurrentHashMap<String, String>()
    private val expiryJobs = ConcurrentHashMap<String, Job>()

    data class AlwaysPttSplit(
        val alwaysPttUserIds: List<String>,
        val inviteTargetUserIds: List<String>
    )

    fun startListening(context: Context, uid: String) {
        val cleanUid = uid.trim()
        val appCtx = context.applicationContext
        appContextRef = appCtx
        if (cleanUid.isBlank()) {
            stopListening()
            return
        }
        PttRateLimitManager.startListening(appCtx, cleanUid)
        if (activeUid == cleanUid && incomingListener != null && outgoingListener != null) {
            return
        }
        stopListening()
        activeUid = cleanUid

        runCatching {
            val db = FirebaseFirestore.getInstance(appCtx.getString(R.string.firestore_database_id))

            // 1. Listen for incoming invites targeting this user.
            incomingListener = db.collection(PttInvite.COLLECTION)
                .whereArrayContains("targetUserIds", cleanUid)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        Log.w(TAG, "Incoming pttInvites listener error", err)
                        return@addSnapshotListener
                    }
                    val nowMs = System.currentTimeMillis()
                    val activeIncoming = snap?.documents
                        ?.mapNotNull { doc ->
                            runCatching { doc.toObject(PttInvite::class.java)?.copy(id = doc.id) }.getOrNull()
                        }
                        ?.filter { it.isPendingForRecipient(cleanUid, nowMs) }
                        ?.sortedByDescending { it.createdAt?.toDate()?.time ?: it.effectiveExpiresAtMillis() }
                        ?: emptyList()

                    _incomingInvites.value = activeIncoming

                    // Immediately notify the user for each active incoming invite.
                    activeIncoming.forEach { invite ->
                        DirectMessageNotificationHelper.notifyIncomingPttInviteIfNew(
                            context = appCtx,
                            invite = invite,
                            currentUserId = cleanUid
                        )
                    }
                }

            // 2. Listen for outgoing invites created by this user so sender reacts immediately.
            outgoingListener = db.collection(PttInvite.COLLECTION)
                .whereEqualTo("senderId", cleanUid)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        Log.w(TAG, "Outgoing pttInvites listener error", err)
                        return@addSnapshotListener
                    }
                    val nowMs = System.currentTimeMillis()
                    val allOutgoing = snap?.documents
                        ?.mapNotNull { doc ->
                            runCatching { doc.toObject(PttInvite::class.java)?.copy(id = doc.id) }.getOrNull()
                        }
                        ?: emptyList()

                    val pendingMap = linkedMapOf<String, PttInvite>()
                    allOutgoing
                        .filter { it.isPendingOutgoing(nowMs) }
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: it.effectiveExpiresAtMillis() }
                        .forEach { invite ->
                            if (!pendingMap.containsKey(invite.dmId)) {
                                pendingMap[invite.dmId] = invite
                            }
                        }
                    _outgoingPendingInvitesByDmId.value = pendingMap

                    // Process recipient responses on recent outgoing invites (last 10 minutes).
                    val recentCutoffMs = nowMs - 10L * 60_000L
                    allOutgoing.forEach { invite ->
                        val createdMs = invite.createdAt?.toDate()?.time
                            ?: (invite.effectiveExpiresAtMillis() - PttInvite.INVITE_TTL_MS)
                        if (createdMs < recentCutoffMs && invite.effectiveExpiresAtMillis() < recentCutoffMs) {
                            return@forEach
                        }
                        handleOutgoingInviteResponses(appCtx, cleanUid, invite)
                    }
                }
        }.onFailure { err ->
            Log.w(TAG, "Failed binding pttInvites listeners", err)
        }
    }

    fun stopListening() {
        runCatching { incomingListener?.remove() }
        runCatching { outgoingListener?.remove() }
        incomingListener = null
        outgoingListener = null
        activeUid = null
        expiryJobs.values.forEach { it.cancel() }
        expiryJobs.clear()
        processedSenderResponses.clear()
        inFlightInviteResponses.clear()
        acceptedInviteIdByDmId.clear()
        _incomingInvites.value = emptyList()
        _outgoingPendingInvitesByDmId.value = emptyMap()
        PttRateLimitManager.stopListening()
    }

    fun requestInAppQuickVoiceNote(dmId: String) {
        if (dmId.isNotBlank()) {
            _inAppVoiceNoteRequestDmId.tryEmit(dmId)
        }
    }

    /**
     * Resolves which recipients in [thread] already have Always PTT enabled (and are not in DND)
     * versus which recipients need a Live PTT approval invite.
     */
    suspend fun resolveAlwaysPttSplit(
        db: FirebaseFirestore,
        thread: DirectThread,
        myUserId: String
    ): AlwaysPttSplit {
        val activeRecipients = thread.participantIds
            .filter { it.isNotBlank() && it != myUserId && !thread.isUserKicked(it) }
            .distinct()

        if (activeRecipients.isEmpty()) {
            return AlwaysPttSplit(emptyList(), emptyList())
        }

        if (thread.isGroup) {
            val alwaysList = mutableListOf<String>()
            val inviteTargets = mutableListOf<String>()
            activeRecipients.forEach { uid ->
                val isDnd = thread.pttDndUserIds.contains(uid)
                val hasAlways = !isDnd && thread.isEffectiveGroupAlwaysPttFor(uid)
                if (hasAlways) alwaysList += uid else inviteTargets += uid
            }
            return AlwaysPttSplit(alwaysList, inviteTargets)
        }

        // 1-on-1 DM: check thread.alwaysPttUserIds and fallback to userDirectory/{uid}.alwaysPttEnabled
        val peerUid = activeRecipients.first()
        if (thread.pttDndUserIds.contains(peerUid)) {
            return AlwaysPttSplit(emptyList(), listOf(peerUid))
        }
        val explicitOnThread = thread.alwaysPttUserIds.contains(peerUid)
        if (explicitOnThread) {
            return AlwaysPttSplit(listOf(peerUid), emptyList())
        }
        val dirEntry = runCatching {
            db.collection("userDirectory").document(peerUid).get().await()
                .toObject(DirectoryEntry::class.java)
        }.getOrNull()
        val hasGlobalAlways = dirEntry != null &&
            !dirEntry.doNotDisturb &&
            dirEntry.alwaysPttEnabled &&
            thread.alwaysPttUserIds.isEmpty()

        return if (hasGlobalAlways) {
            AlwaysPttSplit(listOf(peerUid), emptyList())
        } else {
            AlwaysPttSplit(emptyList(), listOf(peerUid))
        }
    }

    /**
     * Unified Live PTT trigger entry point for 1-on-1 DM, Group DM, Lockscreen, and Widget.
     *
     * 1. Evaluates server-side anti-spam rate limits via [PttRateLimitManager].
     * 2. Checks each recipient's Always PTT setting.
     * 3. If all recipients have Always PTT enabled, starts Live PTT immediately.
     * 4. Otherwise creates `pttInvites/{inviteId}` targeting ONLY recipients without Always PTT.
     *    For Group DMs where some members DO have Always PTT, starts Live PTT immediately for
     *    the sender + Always-PTT members while inviting the rest.
     */
    suspend fun triggerLivePtt(
        context: Context,
        threadId: String,
        senderUid: String,
        senderName: String,
        isAdmin: Boolean,
        isStaffOrAdmin: Boolean,
        connectImmediately: Boolean = true
    ): PttInviteTriggerResult {
        val cleanThreadId = threadId.trim()
        val cleanUid = senderUid.trim()
        if (cleanThreadId.isBlank() || cleanUid.isBlank()) {
            return PttInviteTriggerResult.Failed("Open a chat first to start Live PTT.")
        }
        val appCtx = context.applicationContext
        val db = FirebaseFirestore.getInstance(appCtx.getString(R.string.firestore_database_id))

        // Check if this sender already has an active pending invite for this DM.
        val nowMs = System.currentTimeMillis()
        val existingPendingLocal = _outgoingPendingInvitesByDmId.value[cleanThreadId]
            ?.takeIf { it.isPendingOutgoing(nowMs) }
        val hasPendingInvite = existingPendingLocal != null || hasActiveServerPendingInvite(db, cleanUid, cleanThreadId, nowMs)

        // Enforce server-side anti-spam rate limiting (rolling 30s window + duplicate pending press).
        val rateDecision = PttRateLimitManager.evaluateAndRecordLivePttPress(
            context = appCtx,
            uid = cleanUid,
            dmId = cleanThreadId,
            hasPendingInviteForDm = hasPendingInvite,
            isAdmin = isAdmin
        )
        if (rateDecision !is PttRateLimitDecision.Allowed) {
            val msg = PttRateLimitManager.formatDecisionMessage(rateDecision)
            emitSpamAlertToManager(rateDecision, msg)
            return PttInviteTriggerResult.BlockedByRateLimit(rateDecision, msg)
        }

        val threadSnap = runCatching {
            try {
                db.collection("directThreads").document(cleanThreadId).get(Source.SERVER).await()
            } catch (_: Exception) {
                db.collection("directThreads").document(cleanThreadId).get().await()
            }
        }.getOrElse { err ->
            Log.w(TAG, "Unable to fetch directThread $cleanThreadId", err)
            return PttInviteTriggerResult.Failed("Unable to reach chat. Check your connection.")
        }
        val thread = threadSnap.toObject(DirectThread::class.java)?.copy(id = threadSnap.id)
            ?: return PttInviteTriggerResult.Failed("Chat not found.")

        if (thread.hasAnyBlock() || thread.isUserKicked(cleanUid)) {
            return PttInviteTriggerResult.Failed("Live PTT is unavailable in this chat.")
        }

        val threadSelfName = thread.participantNamesById[cleanUid].orEmpty()
            .ifBlank { if (thread.userAId == cleanUid) thread.userAName else if (thread.userBId == cleanUid) thread.userBName else "" }
        val resolvedSenderName = senderName.trim()
            .ifBlank { threadSelfName.trim() }
            .ifBlank { Firebase.auth.currentUser?.displayName.orEmpty().trim() }
            .ifBlank { "VOX User" }
            .take(60)
        val dmTitle = if (thread.isGroup) {
            thread.groupName.trim().ifBlank { "Group Chat" }.take(120)
        } else {
            thread.otherName(cleanUid).trim().ifBlank { "Private Chat" }.take(120)
        }

        val split = resolveAlwaysPttSplit(db, thread, cleanUid)

        // All recipients have Always PTT enabled (or solo thread): start Live PTT immediately as before.
        if (split.inviteTargetUserIds.isEmpty()) {
            if (connectImmediately) {
                LivePttSessionManager.connectLivePttFromInvite(
                    context = appCtx,
                    threadId = cleanThreadId,
                    peerName = dmTitle,
                    myUserId = cleanUid,
                    myDisplayName = resolvedSenderName
                )
            }
            return PttInviteTriggerResult.StartedImmediately(
                dmId = cleanThreadId,
                alwaysPttUserIds = split.alwaysPttUserIds
            )
        }

        // At least one recipient does NOT have Always PTT enabled -> create `pttInvites/{inviteId}`.
        val inviteRef = db.collection(PttInvite.COLLECTION).document()
        val expiresAtMs = System.currentTimeMillis() + PttInvite.INVITE_TTL_MS
        val payload = mapOf(
            "dmId" to cleanThreadId,
            "isGroup" to thread.isGroup,
            "senderId" to cleanUid,
            "senderName" to resolvedSenderName,
            "dmTitle" to dmTitle,
            "targetUserIds" to split.inviteTargetUserIds,
            "status" to PttInvite.STATUS_PENDING,
            "responses" to emptyMap<String, String>(),
            "responderNames" to emptyMap<String, String>(),
            "createdAt" to FieldValue.serverTimestamp(),
            "expiresAt" to Timestamp(Date(expiresAtMs)),
            "expiresAtMillis" to expiresAtMs,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            inviteRef.set(payload).await()
            val invite = PttInvite(
                id = inviteRef.id,
                dmId = cleanThreadId,
                isGroup = thread.isGroup,
                senderId = cleanUid,
                senderName = resolvedSenderName,
                dmTitle = dmTitle,
                targetUserIds = split.inviteTargetUserIds,
                status = PttInvite.STATUS_PENDING,
                responses = emptyMap(),
                responderNames = emptyMap(),
                expiresAt = Timestamp(Date(expiresAtMs)),
                expiresAtMillis = expiresAtMs
            )

            // Update outgoing pending map optimistically so rapid taps are caught right away.
            _outgoingPendingInvitesByDmId.value = _outgoingPendingInvitesByDmId.value + (cleanThreadId to invite)
            scheduleInviteExpiry(db, invite)

            // For Group DM where some members DO have Always PTT enabled, start Live PTT immediately
            // for sender + Always-PTT members while the remaining members get the approval invite.
            val startedForAlwaysPtt = thread.isGroup && split.alwaysPttUserIds.isNotEmpty()
            if (startedForAlwaysPtt && connectImmediately) {
                LivePttSessionManager.connectLivePttFromInvite(
                    context = appCtx,
                    threadId = cleanThreadId,
                    peerName = dmTitle,
                    myUserId = cleanUid,
                    myDisplayName = resolvedSenderName
                )
            }

            PttInviteTriggerResult.InviteSent(
                invite = invite,
                startedForAlwaysPttMembers = startedForAlwaysPtt,
                alwaysPttUserIds = split.alwaysPttUserIds
            )
        } catch (err: Exception) {
            Log.w(TAG, "Failed creating pttInvite for $cleanThreadId", err)
            PttInviteTriggerResult.Failed(err.message ?: "Failed sending Live PTT request.")
        }
    }

    /**
     * Records a recipient's response (`accepted` | `rejected` | `voice_note`) on `pttInvites/{inviteId}`.
     */
    suspend fun respondToInvite(
        context: Context,
        inviteId: String,
        response: String,
        myUid: String = "",
        myDisplayName: String = ""
    ): Result<PttInvite> {
        val cleanInviteId = inviteId.trim()
        val uid = myUid.trim().ifBlank { Firebase.auth.currentUser?.uid.orEmpty() }
        if (cleanInviteId.isBlank() || uid.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid invite or user"))
        }
        val appCtx = context.applicationContext
        val db = FirebaseFirestore.getInstance(appCtx.getString(R.string.firestore_database_id))
        val docRef = db.collection(PttInvite.COLLECTION).document(cleanInviteId)
        val inFlightKey = "$cleanInviteId:$uid"
        if (!inFlightInviteResponses.add(inFlightKey)) {
            Log.d(TAG, "Ignoring duplicate concurrent respondToInvite($cleanInviteId, $response)")
            val existingSnap = runCatching { docRef.get().await().toObject(PttInvite::class.java)?.copy(id = cleanInviteId) }.getOrNull()
            return if (existingSnap != null) {
                Result.success(existingSnap)
            } else {
                Result.failure(IllegalStateException("Already processing this Live PTT request."))
            }
        }

        return try {
            val snap = docRef.get().await()
            val invite = snap.toObject(PttInvite::class.java)?.copy(id = snap.id)
                ?: return Result.failure(IllegalStateException("Live PTT request no longer exists."))

            if (!invite.targetUserIds.contains(uid)) {
                return Result.failure(IllegalStateException("You are not a target of this Live PTT request."))
            }

            val resolvedName = myDisplayName.trim()
                .ifBlank { Firebase.auth.currentUser?.displayName.orEmpty() }
                .ifBlank { "Member" }
                .take(60)

            val updatedResponses = invite.responses + (uid to response)
            val nextStatus = when (response) {
                PttInvite.RESPONSE_ACCEPTED -> PttInvite.STATUS_ACCEPTED
                PttInvite.RESPONSE_REJECTED, PttInvite.RESPONSE_VOICE_NOTE -> {
                    if (!invite.isGroup) {
                        PttInvite.STATUS_REJECTED
                    } else {
                        val allDeclined = invite.targetUserIds.all { targetUid ->
                            val r = updatedResponses[targetUid]
                            r == PttInvite.RESPONSE_REJECTED || r == PttInvite.RESPONSE_VOICE_NOTE
                        }
                        if (allDeclined && invite.status == PttInvite.STATUS_PENDING) {
                            PttInvite.STATUS_REJECTED
                        } else {
                            invite.status
                        }
                    }
                }
                else -> invite.status
            }

            docRef.update(
                mapOf(
                    "responses.$uid" to response,
                    "responderNames.$uid" to resolvedName,
                    "status" to nextStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Dismiss incoming invite banner and system notification immediately for this user.
            _incomingInvites.value = _incomingInvites.value.filterNot { it.id == cleanInviteId }
            DirectMessageNotificationHelper.cancelPttInviteNotification(appCtx, cleanInviteId)

            val updatedInvite = invite.copy(
                status = nextStatus,
                responses = updatedResponses,
                responderNames = invite.responderNames + (uid to resolvedName)
            )

            // If Accept: activate & connect Live PTT immediately for this user!
            if (response == PttInvite.RESPONSE_ACCEPTED) {
                acceptedInviteIdByDmId[invite.dmId] = invite.id
                val peerLabel = if (invite.isGroup) {
                    invite.dmTitle.ifBlank { "Group Chat" }
                } else {
                    invite.senderName.ifBlank { invite.dmTitle.ifBlank { "Private Chat" } }
                }
                LivePttSessionManager.connectLivePttFromInvite(
                    context = appCtx,
                    threadId = invite.dmId,
                    peerName = peerLabel,
                    myUserId = uid,
                    myDisplayName = resolvedName
                )
            }
            Result.success(updatedInvite)
        } catch (err: Exception) {
            Log.w(TAG, "respondToInvite($cleanInviteId, $response) failed", err)
            Result.failure(err)
        } finally {
            inFlightInviteResponses.remove(inFlightKey)
        }
    }

    /**
     * Allows the sender to cancel an active pending Live PTT invite.
     */
    suspend fun cancelOutgoingInvite(context: Context, inviteId: String, dmId: String) {
        val cleanId = inviteId.trim()
        if (cleanId.isBlank()) return
        val appCtx = context.applicationContext
        expiryJobs.remove(cleanId)?.cancel()
        _outgoingPendingInvitesByDmId.value = _outgoingPendingInvitesByDmId.value - dmId
        runCatching {
            val db = FirebaseFirestore.getInstance(appCtx.getString(R.string.firestore_database_id))
            db.collection(PttInvite.COLLECTION).document(cleanId).update(
                mapOf(
                    "status" to PttInvite.STATUS_EXPIRED,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }.onFailure { err ->
            Log.w(TAG, "cancelOutgoingInvite failed", err)
        }
    }

    /**
     * Immediately tears down any pending or active Live PTT session on the sender's side for [dmId]
     * (used when a 1-on-1 recipient taps Reject or Leave Voice Note).
     */
    fun teardownSenderPendingSession(
        context: Context,
        dmId: String,
        senderUid: String,
        widgetStatusMessage: String,
        rejectedInviteId: String? = null
    ) {
        val appCtx = context.applicationContext
        val acceptedId = acceptedInviteIdByDmId[dmId]
        if (!rejectedInviteId.isNullOrBlank() &&
            !acceptedId.isNullOrBlank() &&
            acceptedId != rejectedInviteId &&
            LivePttSessionManager.isThreadActiveOrConnected(dmId)
        ) {
            Log.d(
                TAG,
                "Ignoring stale invite teardown for dm=$dmId (rejectedInvite=$rejectedInviteId, acceptedInvite=$acceptedId)"
            )
            return
        }
        _outgoingPendingInvitesByDmId.value = _outgoingPendingInvitesByDmId.value - dmId

        // 1. Disconnect LivePttSessionManager if connected or connecting on this DM.
        if (LivePttSessionManager.activeThreadId.value == dmId ||
            LivePttSessionManager.isThreadActiveOrConnected(dmId)
        ) {
            LivePttSessionManager.disconnectThread(appCtx, dmId)
        }

        // 2. Remove sender from directThreads/{dmId}.pttEnabledUserIds in Firestore.
        scope.launch {
            runCatching {
                val db = FirebaseFirestore.getInstance(appCtx.getString(R.string.firestore_database_id))
                val threadRef = db.collection("directThreads").document(dmId)
                val snap = threadRef.get().await()
                val thread = snap.toObject(DirectThread::class.java)
                if (thread != null && thread.pttEnabledUserIds.contains(senderUid)) {
                    threadRef.update(
                        mapOf(
                            "pttEnabledUserIds" to FieldValue.arrayRemove(senderUid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }.onFailure { err ->
                Log.w(TAG, "Failed clearing pttEnabledUserIds during sender teardown for $dmId", err)
            }
        }

        // 3. Reset any Home-Screen Widget bound to this DM immediately.
        VoxPttWidgetActionHandler.handleSenderInviteOutcomeOnWidget(
            context = appCtx,
            dmId = dmId,
            statusMessage = widgetStatusMessage,
            endSession = true
        )
    }

    private fun handleOutgoingInviteResponses(
        appCtx: Context,
        senderUid: String,
        invite: PttInvite
    ) {
        if (invite.responses.isEmpty()) return
        invite.responses.forEach { (responderUid, responseValue) ->
            val key = "${invite.id}:$responderUid:$responseValue"
            if (!processedSenderResponses.add(key)) return@forEach

            val responderName = invite.responderNames[responderUid]?.ifBlank { null }
                ?: if (!invite.isGroup) invite.dmTitle.ifBlank { "Your friend" } else "A member"

            when (responseValue) {
                PttInvite.RESPONSE_ACCEPTED -> {
                    expiryJobs.remove(invite.id)?.cancel()
                    acceptedInviteIdByDmId[invite.dmId] = invite.id
                    if (_outgoingPendingInvitesByDmId.value[invite.dmId]?.id == invite.id) {
                        _outgoingPendingInvitesByDmId.value = _outgoingPendingInvitesByDmId.value - invite.dmId
                    }
                    val msg = "$responderName accepted and joined Live PTT"
                    _senderOutcomeEvents.tryEmit(
                        PttInviteOutcomeEvent(
                            inviteId = invite.id,
                            dmId = invite.dmId,
                            isGroup = invite.isGroup,
                            responderUid = responderUid,
                            responderName = responderName,
                            type = PttInviteOutcomeType.ACCEPTED,
                            message = msg
                        )
                    )
                    DirectMessageNotificationHelper.notifyLivePttInviteSenderOutcome(
                        context = appCtx,
                        title = "Live PTT Connected",
                        message = msg,
                        threadId = invite.dmId,
                        quiet = false
                    )
                    // Connect sender into Live PTT immediately if not already active on this DM.
                    if (!LivePttSessionManager.isThreadActiveOrConnected(invite.dmId)) {
                        LivePttSessionManager.connectLivePttFromInvite(
                            context = appCtx,
                            threadId = invite.dmId,
                            peerName = invite.dmTitle.ifBlank { responderName },
                            myUserId = senderUid,
                            myDisplayName = invite.senderName
                        )
                    }
                    VoxPttWidgetActionHandler.handleSenderInviteOutcomeOnWidget(
                        context = appCtx,
                        dmId = invite.dmId,
                        statusMessage = "Live with $responderName",
                        endSession = false
                    )
                }

                PttInvite.RESPONSE_REJECTED -> {
                    if (!invite.isGroup) {
                        expiryJobs.remove(invite.id)?.cancel()
                        val msg = "$responderName rejected your Live PTT request"
                        _senderOutcomeEvents.tryEmit(
                            PttInviteOutcomeEvent(
                                inviteId = invite.id,
                                dmId = invite.dmId,
                                isGroup = false,
                                responderUid = responderUid,
                                responderName = responderName,
                                type = PttInviteOutcomeType.REJECTED_1ON1,
                                message = msg
                            )
                        )
                        DirectMessageNotificationHelper.notifyLivePttInviteSenderOutcome(
                            context = appCtx,
                            title = "Live PTT Declined",
                            message = msg,
                            threadId = invite.dmId,
                            quiet = false
                        )
                        // Immediately end/teardown pending Live PTT session on sender's side.
                        teardownSenderPendingSession(
                            context = appCtx,
                            dmId = invite.dmId,
                            senderUid = senderUid,
                            widgetStatusMessage = "$responderName declined",
                            rejectedInviteId = invite.id
                        )
                    } else {
                        // Group DM: keep session active for sender and anyone who accepted / had Always PTT.
                        val msg = "$responderName declined Live PTT"
                        _senderOutcomeEvents.tryEmit(
                            PttInviteOutcomeEvent(
                                inviteId = invite.id,
                                dmId = invite.dmId,
                                isGroup = true,
                                responderUid = responderUid,
                                responderName = responderName,
                                type = PttInviteOutcomeType.REJECTED_GROUP,
                                message = msg
                            )
                        )
                        DirectMessageNotificationHelper.notifyLivePttInviteSenderOutcome(
                            context = appCtx,
                            title = invite.dmTitle.ifBlank { "Group Live PTT" },
                            message = msg,
                            threadId = invite.dmId,
                            quiet = true
                        )
                    }
                }

                PttInvite.RESPONSE_VOICE_NOTE -> {
                    if (!invite.isGroup) {
                        expiryJobs.remove(invite.id)?.cancel()
                        val msg = "$responderName chose to leave a voice note instead"
                        _senderOutcomeEvents.tryEmit(
                            PttInviteOutcomeEvent(
                                inviteId = invite.id,
                                dmId = invite.dmId,
                                isGroup = false,
                                responderUid = responderUid,
                                responderName = responderName,
                                type = PttInviteOutcomeType.VOICE_NOTE_1ON1,
                                message = msg
                            )
                        )
                        DirectMessageNotificationHelper.notifyLivePttInviteSenderOutcome(
                            context = appCtx,
                            title = "Voice Note Incoming",
                            message = msg,
                            threadId = invite.dmId,
                            quiet = false
                        )
                        // End pending Live PTT request on sender's side.
                        teardownSenderPendingSession(
                            context = appCtx,
                            dmId = invite.dmId,
                            senderUid = senderUid,
                            widgetStatusMessage = "Leaving voice note",
                            rejectedInviteId = invite.id
                        )
                    } else {
                        val msg = "$responderName is leaving a voice note instead"
                        _senderOutcomeEvents.tryEmit(
                            PttInviteOutcomeEvent(
                                inviteId = invite.id,
                                dmId = invite.dmId,
                                isGroup = true,
                                responderUid = responderUid,
                                responderName = responderName,
                                type = PttInviteOutcomeType.VOICE_NOTE_GROUP,
                                message = msg
                            )
                        )
                        DirectMessageNotificationHelper.notifyLivePttInviteSenderOutcome(
                            context = appCtx,
                            title = invite.dmTitle.ifBlank { "Group Live PTT" },
                            message = msg,
                            threadId = invite.dmId,
                            quiet = true
                        )
                    }
                }
            }
        }
    }

    private fun scheduleInviteExpiry(db: FirebaseFirestore, invite: PttInvite) {
        expiryJobs.remove(invite.id)?.cancel()
        val delayMs = (invite.effectiveExpiresAtMillis() - System.currentTimeMillis()).coerceAtLeast(1_000L)
        expiryJobs[invite.id] = scope.launch {
            delay(delayMs)
            try {
                val docRef = db.collection(PttInvite.COLLECTION).document(invite.id)
                val snap = docRef.get().await()
                val current = snap.toObject(PttInvite::class.java)
                if (current != null && current.status == PttInvite.STATUS_PENDING) {
                    docRef.update(
                        mapOf(
                            "status" to PttInvite.STATUS_EXPIRED,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    _outgoingPendingInvitesByDmId.value = _outgoingPendingInvitesByDmId.value - invite.dmId
                    _senderOutcomeEvents.tryEmit(
                        PttInviteOutcomeEvent(
                            inviteId = invite.id,
                            dmId = invite.dmId,
                            isGroup = invite.isGroup,
                            responderUid = "",
                            responderName = invite.dmTitle.ifBlank { "Recipient" },
                            type = PttInviteOutcomeType.EXPIRED,
                            message = "Live PTT request to ${invite.dmTitle.ifBlank { "recipient" }} expired."
                        )
                    )
                }
            } catch (err: Exception) {
                Log.w(TAG, "Auto-expiry check failed for ${invite.id}", err)
            } finally {
                expiryJobs.remove(invite.id)
            }
        }
    }

    private suspend fun hasActiveServerPendingInvite(
        db: FirebaseFirestore,
        senderUid: String,
        dmId: String,
        nowMs: Long
    ): Boolean {
        return runCatching {
            val snap = db.collection(PttInvite.COLLECTION)
                .whereEqualTo("senderId", senderUid)
                .get()
                .await()
            snap.documents.any { doc ->
                val inv = doc.toObject(PttInvite::class.java) ?: return@any false
                inv.dmId == dmId && inv.isPendingOutgoing(nowMs)
            }
        }.getOrDefault(false)
    }

    private fun emitSpamAlertToManager(decision: PttRateLimitDecision, message: String) {
        when (decision) {
            is PttRateLimitDecision.Cooldown -> {
                LivePttSessionManager.emitPttSpamAlert(
                    isSuspended = false,
                    suspendedUntilMillis = decision.cooldownUntilMillis,
                    message = message
                )
            }
            is PttRateLimitDecision.Suspended -> {
                LivePttSessionManager.emitPttSpamAlert(
                    isSuspended = true,
                    suspendedUntilMillis = decision.suspendedUntilMillis,
                    message = message
                )
            }
            PttRateLimitDecision.Allowed -> Unit
        }
    }
}
