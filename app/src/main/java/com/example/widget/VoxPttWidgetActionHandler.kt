package com.example.widget

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.DirectChatFastCache
import com.example.data.DirectThread
import com.example.data.DirectoryEntry
import com.example.data.LiveDisplayNameRegistry
import com.example.data.PresenceStatus
import com.example.data.StaffTier
import com.example.data.UserProfile
import com.example.data.VoxStageRepository
import com.example.media.LivePttSessionManager
import com.example.media.PttChirpSoundEngine
import com.example.media.UsageQuotaManager
import com.example.media.VoiceNoteRecorder
import com.example.media.formatVoiceDuration
import com.example.notifications.DirectMessageNotificationHelper
import com.example.notifications.FriendCustomizationPrefs
import com.example.notifications.LockScreenRecentDm
import com.example.resolveFirestoreInstance
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Collections

/**
 * Coordinates smart routing & Live PTT invite handling for home-screen VOX PTT widgets:
 * - Smart PTT Button:
 *   - Always PTT enabled/selected for recipient/chat -> instant LiveKit PTT session immediately.
 *   - Always PTT NOT enabled -> background audio Voice Note recording & sending into that DM.
 * - Dedicated Live PTT Button:
 *   - Triggers a Live PTT invite/request to the target user (sending an Accept / Reject request).
 *   - When accepted -> opens/connects the Live PTT session for both users immediately.
 *   - When rejected/declined -> notifies & updates the sender cleanly without starting a live session.
 */
object VoxPttWidgetActionHandler {
    private const val TAG = "VoxWidgetAction"
    const val WIDGET_LIVE_PTT_SAFETY_LIMIT_SEC = 30
    private const val WIDGET_VOICE_NOTE_DEFAULT_MAX_SEC = 30
    private const val SENT_CONFIRMATION_HOLD_MS = 2_600L
    private const val DECLINED_HOLD_MS = 3_400L
    private const val LIVE_PTT_INVITE_TIMEOUT_MS = DirectThread.VOICE_CALL_RING_TIMEOUT_MS

    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Log.w(TAG, "Suppressed widget action error: ${throwable.message}", throwable)
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + exceptionHandler)

    @Volatile
    private var activeRecordingWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    @Volatile
    private var activeRecordingConfig: VoxPttWidgetConfig? = null

    @Volatile
    private var activeRecorder: VoiceNoteRecorder? = null

    @Volatile
    private var activeRecordingStartMs: Long = 0L

    private var recordingTickerJob: Job? = null
    private var activeRouteJob: Job? = null
    private var clearBannerJob: Job? = null

    @Volatile
    private var activeOutgoingInviteId: String? = null

    @Volatile
    private var activeOutgoingInviteThreadId: String? = null

    @Volatile
    private var activeOutgoingInviteWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    private var outgoingInviteListener: ListenerRegistration? = null
    private var outgoingInviteTimeoutJob: Job? = null
    private val handledOutgoingInviteIds = Collections.synchronizedSet(mutableSetOf<String>())

    val isWidgetVoiceNoteRecording: Boolean
        get() = activeRecorder?.isRecording == true

    @Volatile
    private var lastOnlineFriendsRefreshMs: Long = 0L

    private const val ONLINE_FRIENDS_REFRESH_COOLDOWN_MS = 20_000L

    /**
     * Switches the active target of [appWidgetId] to [targetUserId] from the Online Friends strip.
     * Switches instantaneously when a DM thread is already cached; otherwise opens/creates one in Firestore.
     */
    fun switchWidgetToFriend(
        context: Context,
        appWidgetId: Int,
        targetUserId: String
    ) {
        val appContext = context.applicationContext
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID || targetUserId.isBlank()) return
        val friend = VoxPttWidgetStore.getOnlineFriends(appContext)
            .firstOrNull { it.userId == targetUserId } ?: return

        LivePttSessionManager.triggerPttHaptic(appContext)

        if (friend.threadId.isNotBlank()) {
            VoxPttWidgetStore.switchWidgetToFriend(appContext, appWidgetId, friend, friend.threadId)
            VoxPttWidgetStore.setTransientState(appWidgetId, VoxWidgetTransientState(VoxWidgetModeState.IDLE))
            VoxPttWidgetProvider.updateSingleWidget(appContext, appWidgetId)
            return
        }

        val currentUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull().orEmpty()
        if (currentUid.isBlank()) {
            launchVoxMain(appContext, null)
            return
        }
        scope.launch {
            val resolvedThreadId = withContext(Dispatchers.IO) {
                runCatching {
                    val dbId = appContext.getString(R.string.firestore_database_id)
                    val db = resolveFirestoreInstance(appContext, dbId)
                    val profileSnap = runCatching { db.collection("users").document(currentUid).get().await() }.getOrNull()
                    val staffSnap = runCatching { db.collection("staffRoles").document(currentUid).get().await() }.getOrNull()
                    val myTier = StaffTier.fromRaw(staffSnap?.getString("staffTier"))
                    val myProfile = runCatching { profileSnap?.toObject(UserProfile::class.java) }.getOrNull()
                        ?: UserProfile(
                            userId = currentUid,
                            displayName = Firebase.auth.currentUser?.displayName?.trim().orEmpty().ifBlank { "Member" }
                        )
                    VoxStageRepository(db, Firebase.auth).openOrCreateDirectThread(
                        myProfile = myProfile,
                        myTier = myTier,
                        otherUserId = friend.userId,
                        otherName = friend.displayName,
                        otherColorHex = friend.avatarColorHex,
                        otherTier = friend.staffTierEnum()
                    ).getOrNull()
                }.getOrNull()
            }
            if (!resolvedThreadId.isNullOrBlank()) {
                val updatedFriend = friend.copy(threadId = resolvedThreadId)
                val cachedList = VoxPttWidgetStore.getOnlineFriends(appContext).map {
                    if (it.userId == friend.userId) updatedFriend else it
                }
                VoxPttWidgetStore.saveOnlineFriends(appContext, cachedList)
                VoxPttWidgetStore.switchWidgetToFriend(appContext, appWidgetId, updatedFriend, resolvedThreadId)
                VoxPttWidgetStore.setTransientState(appWidgetId, VoxWidgetTransientState(VoxWidgetModeState.IDLE))
                VoxPttWidgetProvider.updateSingleWidget(appContext, appWidgetId)
            } else {
                showBriefWidgetStatus(
                    appContext = appContext,
                    appWidgetId = appWidgetId,
                    mode = VoxWidgetModeState.ERROR,
                    message = "Could not switch",
                    onDone = {}
                )
            }
        }
    }

    /**
     * Lightweight, throttled Firestore refresh of online friends and widget thread previews
     * so the widget stays current even when the main app isn't open.
     */
    fun refreshOnlineFriendsFromFirestoreIfStale(context: Context, force: Boolean = false) {
        val appContext = context.applicationContext
        val myUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull().orEmpty()
        if (myUid.isBlank()) return
        val now = System.currentTimeMillis()
        if (!force && (now - lastOnlineFriendsRefreshMs) < ONLINE_FRIENDS_REFRESH_COOLDOWN_MS) return
        if (!force && (now - VoxPttWidgetStore.getOnlineFriendsSyncedAtMs(appContext)) < ONLINE_FRIENDS_REFRESH_COOLDOWN_MS) {
            return
        }
        lastOnlineFriendsRefreshMs = now
        scope.launch(Dispatchers.IO) {
            val changed = runCatching {
                val dbId = appContext.getString(R.string.firestore_database_id)
                val db = resolveFirestoreInstance(appContext, dbId)
                val threadsSnap = db.collection("directThreads")
                    .whereArrayContains("participantIds", myUid)
                    .get()
                    .await()
                val threads = threadsSnap.documents.mapNotNull { doc ->
                    runCatching { doc.toObject(DirectThread::class.java)?.copy(id = doc.id) }.getOrNull()
                }
                val friendSnap = runCatching {
                    db.collection("friendships")
                        .whereArrayContains("userIds", myUid)
                        .get()
                        .await()
                }.getOrNull()
                val acceptedIds = friendSnap?.documents.orEmpty().mapNotNull { doc ->
                    val status = doc.getString("status").orEmpty()
                    if (status != "ACCEPTED") return@mapNotNull null
                    val requester = doc.getString("requesterId").orEmpty()
                    val recipient = doc.getString("recipientId").orEmpty()
                    if (requester == myUid) recipient else requester
                }.filter { it.isNotBlank() && it != myUid }.toSet()

                val targetUids = buildSet {
                    addAll(acceptedIds)
                    threads.forEach { t ->
                        if (!t.isGroupConversation()) {
                            val peer = t.otherUserId(myUid)
                            if (peer.isNotBlank()) add(peer)
                        }
                    }
                    VoxPttWidgetStore.getAllConfiguredWidgets(appContext).forEach { cfg ->
                        if (!cfg.isGroup && cfg.targetUserId.isNotBlank()) add(cfg.targetUserId)
                    }
                }.take(30)

                val entries = ArrayList<DirectoryEntry>()
                targetUids.forEach { peerUid ->
                    val dirSnap = runCatching {
                        db.collection("userDirectory").document(peerUid).get().await()
                    }.getOrNull()
                    val entry = runCatching {
                        dirSnap?.toObject(DirectoryEntry::class.java)?.copy(id = dirSnap.id)
                    }.getOrNull()
                    if (entry != null) entries.add(entry)
                }

                VoxPttWidgetStore.syncFromLiveData(
                    context = appContext,
                    myUserId = myUid,
                    threads = threads,
                    directoryEntries = entries,
                    acceptedFriendIds = acceptedIds
                )
            }.getOrDefault(false)
            if (changed) {
                VoxPttWidgetProvider.requestUpdate(appContext)
            }
        }
    }

    fun handleWidgetTap(
        context: Context,
        appWidgetId: Int,
        onWidgetIdleCleanup: () -> Unit
    ) {
        val appContext = context.applicationContext

        val config = VoxPttWidgetStore.getConfig(appContext, appWidgetId)
        if (config == null || config.threadId.isBlank()) {
            launchWidgetConfig(appContext, appWidgetId)
            onWidgetIdleCleanup()
            return
        }

        val hasMic = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic) {
            launchVoxForMicPermission(appContext, config.threadId)
            onWidgetIdleCleanup()
            return
        }

        val currentUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull().orEmpty()
        if (currentUid.isBlank()) {
            launchVoxMain(appContext, config.threadId)
            onWidgetIdleCleanup()
            return
        }

        // 1) If THIS widget is currently recording a background Voice Note -> stop and send!
        if (activeRecordingWidgetId == appWidgetId && activeRecorder?.isRecording == true) {
            stopAndSendWidgetVoiceNote(appContext, onWidgetIdleCleanup)
            return
        }

        // 2) If THIS widget's thread is currently transmitting Live PTT -> stop cleanly!
        val isThisThreadTransmitting = LivePttSessionManager.isTransmitting.value &&
            LivePttSessionManager.activeThreadId.value == config.threadId
        val currentTransient = VoxPttWidgetStore.getTransientState(appWidgetId)
        if (isThisThreadTransmitting ||
            currentTransient.mode == VoxWidgetModeState.LIVE_TRANSMITTING ||
            currentTransient.mode == VoxWidgetModeState.CONNECTING_LIVE
        ) {
            activeRouteJob?.cancel()
            activeRouteJob = null
            LivePttSessionManager.stopWidgetLivePttTransmission(appContext, config.threadId)
            VoxPttWidgetStore.setTransientState(appWidgetId, VoxWidgetTransientState(VoxWidgetModeState.IDLE))
            VoxPttWidgetProvider.updateSingleWidget(appContext, appWidgetId)
            return
        }

        // 3) If another widget was recording a voice note, stop & deliver it first cleanly
        if (activeRecorder?.isRecording == true && activeRecordingWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            stopAndSendWidgetVoiceNote(appContext, onWidgetIdleCleanup = {})
        }
        // If another thread is actively transmitting live PTT, stop that transmission cleanly
        if (LivePttSessionManager.isTransmitting.value) {
            LivePttSessionManager.stopWidgetLivePttTransmission(appContext, LivePttSessionManager.activeThreadId.value)
        }

        // 4) If this thread is ALREADY connected in Live PTT (e.g., from an accepted Live PTT invite),
        //    start transmitting live PTT immediately. Otherwise check Always PTT strictly!
        val isAlreadyConnectedLive = LivePttSessionManager.isConnected.value &&
            LivePttSessionManager.activeThreadId.value == config.threadId
        if (isAlreadyConnectedLive) {
            startCaseALivePtt(appContext, config, onWidgetIdleCleanup)
            return
        }

        // 5) Smart-route based on synced recipient/chat Always PTT status (fast Firestore check + cached fallback)
        activeRouteJob?.cancel()
        activeRouteJob = scope.launch {
            val freshConfig = refreshConfigFromFirestoreFast(appContext, currentUid, config)
            if (freshConfig != config) {
                VoxPttWidgetStore.saveConfig(appContext, freshConfig)
                VoxPttWidgetProvider.updateSingleWidget(appContext, appWidgetId)
            }

            if (freshConfig.alwaysPttEnabled) {
                startCaseALivePtt(appContext, freshConfig, onWidgetIdleCleanup)
            } else {
                startCaseBVoiceNote(appContext, freshConfig, onWidgetIdleCleanup)
            }
        }
    }

    /**
     * Handles taps on the dedicated Live PTT button on the home-screen widget.
     * Sends a Live PTT invite/request to the target recipient (with Accept/Reject options),
     * or cancels an already-pending outgoing invite if tapped again while inviting.
     */
    fun handleLivePttInviteTap(
        context: Context,
        appWidgetId: Int
    ) {
        val appContext = context.applicationContext
        val config = VoxPttWidgetStore.getConfig(appContext, appWidgetId)
        if (config == null || config.threadId.isBlank()) {
            launchWidgetConfig(appContext, appWidgetId)
            return
        }

        val hasMic = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic) {
            launchVoxForMicPermission(appContext, config.threadId)
            return
        }

        val currentUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull().orEmpty()
        if (currentUid.isBlank()) {
            launchVoxMain(appContext, config.threadId)
            return
        }

        // Note: Re-tapping Live PTT while an invite is already pending flows into
        // LivePttInviteCoordinator.triggerLivePtt so server-side anti-spam cooldowns are enforced.

        // If already connected in Live PTT for this thread, open the chat / toggle cleanly
        val isAlreadyConnectedLive = LivePttSessionManager.isConnected.value &&
            LivePttSessionManager.activeThreadId.value == config.threadId
        if (isAlreadyConnectedLive) {
            launchVoxMain(appContext, config.threadId)
            return
        }

        if (LivePttSessionManager.getActivePttSuspensionUntilMillis(appContext, currentUid) > 0L) {
            showBriefWidgetStatus(
                appContext = appContext,
                appWidgetId = appWidgetId,
                mode = VoxWidgetModeState.ERROR,
                message = "PTT paused",
                onDone = {}
            )
            return
        }
        val (pttAllowed, pttLimitReason) = UsageQuotaManager.canUsePttLive(triggerPrompt = false)
        if (!pttAllowed) {
            showBriefWidgetStatus(
                appContext = appContext,
                appWidgetId = appWidgetId,
                mode = VoxWidgetModeState.ERROR,
                message = pttLimitReason?.take(22) ?: "PTT limit reached",
                onDone = {}
            )
            return
        }

        // Cancel any previous pending invite on another widget cleanly
        val prevInviteId = activeOutgoingInviteId
        val prevThreadId = activeOutgoingInviteThreadId
        val prevWidgetId = activeOutgoingInviteWidgetId
        if (!prevInviteId.isNullOrBlank() && !prevThreadId.isNullOrBlank()) {
            clearOutgoingInviteWatcher()
            if (prevWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID && prevWidgetId != appWidgetId) {
                VoxPttWidgetStore.setTransientState(prevWidgetId, VoxWidgetTransientState(VoxWidgetModeState.IDLE))
                VoxPttWidgetProvider.updateSingleWidget(appContext, prevWidgetId)
            }
            scope.launch(Dispatchers.IO) {
                runCatching {
                    val dbId = appContext.getString(R.string.firestore_database_id)
                    val db = resolveFirestoreInstance(appContext, dbId)
                    VoxStageRepository(db, Firebase.auth).cancelDirectThreadLivePttInvite(prevThreadId, prevInviteId)
                }
            }
        }

        clearBannerJob?.cancel()
        LivePttSessionManager.triggerPttHaptic(appContext)
        VoxPttWidgetStore.setTransientState(
            appWidgetId,
            VoxWidgetTransientState(
                mode = VoxWidgetModeState.INVITING_LIVE_PTT,
                message = appContext.getString(R.string.ptt_widget_status_inviting_live)
            )
        )
        VoxPttWidgetProvider.updateSingleWidget(appContext, appWidgetId)

        scope.launch {
            val triggerResult = withContext(Dispatchers.IO) {
                val dbId = appContext.getString(R.string.firestore_database_id)
                val db = resolveFirestoreInstance(appContext, dbId)
                val profileSnap = runCatching { db.collection("users").document(currentUid).get().await() }.getOrNull()
                val staffSnap = runCatching { db.collection("staffRoles").document(currentUid).get().await() }.getOrNull()
                val staffTier = com.example.data.StaffTier.fromRaw(staffSnap?.getString("staffTier"))
                val callerName = profileSnap?.getString("customDisplayName")?.trim()?.takeIf { it.isNotBlank() }
                    ?: profileSnap?.getString("displayName")?.trim()?.takeIf { it.isNotBlank() }
                    ?: Firebase.auth.currentUser?.displayName?.trim()?.takeIf { it.isNotBlank() }
                    ?: "Member"
                com.example.media.LivePttInviteCoordinator.triggerLivePtt(
                    context = appContext,
                    threadId = config.threadId,
                    senderUid = currentUid,
                    senderName = callerName,
                    isAdmin = staffTier == com.example.data.StaffTier.ADMIN,
                    isStaffOrAdmin = staffTier.isStaff(),
                    connectImmediately = true
                )
            }

            when (triggerResult) {
                is com.example.data.PttInviteTriggerResult.StartedImmediately -> {
                    VoxPttWidgetStore.setTransientState(
                        appWidgetId,
                        VoxWidgetTransientState(
                            mode = VoxWidgetModeState.LIVE_PTT_CONNECTED,
                            message = appContext.getString(R.string.ptt_widget_status_live_connected)
                        )
                    )
                    VoxPttWidgetProvider.updateSingleWidget(appContext, appWidgetId)
                }
                is com.example.data.PttInviteTriggerResult.InviteSent -> {
                    activeOutgoingInviteId = triggerResult.invite.id
                    activeOutgoingInviteThreadId = config.threadId
                    activeOutgoingInviteWidgetId = appWidgetId
                    if (triggerResult.startedForAlwaysPttMembers) {
                        VoxPttWidgetStore.setTransientState(
                            appWidgetId,
                            VoxWidgetTransientState(
                                mode = VoxWidgetModeState.LIVE_PTT_CONNECTED,
                                message = "Live • Inviting others…"
                            )
                        )
                    } else {
                        VoxPttWidgetStore.setTransientState(
                            appWidgetId,
                            VoxWidgetTransientState(
                                mode = VoxWidgetModeState.INVITING_LIVE_PTT,
                                message = appContext.getString(R.string.ptt_widget_status_inviting_live)
                            )
                        )
                    }
                    VoxPttWidgetProvider.updateSingleWidget(appContext, appWidgetId)
                }
                is com.example.data.PttInviteTriggerResult.BlockedByRateLimit -> {
                    val shortLabel = when (val dec = triggerResult.decision) {
                        is com.example.data.PttRateLimitDecision.Cooldown ->
                            "Cooldown ${com.example.security.PttRateLimitManager.formatDurationShort(dec.remainingSeconds)}"
                        is com.example.data.PttRateLimitDecision.Suspended ->
                            "PTT Suspended"
                        else -> "Slow down"
                    }
                    showBriefWidgetStatus(
                        appContext = appContext,
                        appWidgetId = appWidgetId,
                        mode = VoxWidgetModeState.ERROR,
                        message = shortLabel,
                        holdMs = DECLINED_HOLD_MS,
                        onDone = {}
                    )
                }
                is com.example.data.PttInviteTriggerResult.Failed -> {
                    showBriefWidgetStatus(
                        appContext = appContext,
                        appWidgetId = appWidgetId,
                        mode = VoxWidgetModeState.ERROR,
                        message = triggerResult.message.take(22).ifBlank { "Invite failed" },
                        onDone = {}
                    )
                }
            }
        }
    }

    /**
     * Called by [com.example.media.LivePttInviteCoordinator] whenever a recipient responds to an
     * outgoing `pttInvites/{inviteId}` request so any bound home-screen widget updates immediately
     * (and immediately tears down pending/active state on 1-on-1 rejection or voice-note diversion).
     */
    fun handleSenderInviteOutcomeOnWidget(
        context: Context,
        dmId: String,
        statusMessage: String,
        endSession: Boolean
    ) {
        val appContext = context.applicationContext
        val widgetIds = buildSet {
            if (activeOutgoingInviteThreadId == dmId &&
                activeOutgoingInviteWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID
            ) {
                add(activeOutgoingInviteWidgetId)
            }
            addAll(VoxPttWidgetStore.findWidgetIdsForThread(appContext, dmId))
        }
        if (endSession && activeOutgoingInviteThreadId == dmId) {
            clearOutgoingInviteWatcher()
        }
        if (widgetIds.isEmpty()) return
        scope.launch {
            widgetIds.forEach { wid ->
                if (endSession) {
                    showBriefWidgetStatus(
                        appContext = appContext,
                        appWidgetId = wid,
                        mode = VoxWidgetModeState.LIVE_PTT_DECLINED,
                        message = statusMessage.take(22),
                        holdMs = DECLINED_HOLD_MS,
                        onDone = {}
                    )
                } else {
                    VoxPttWidgetStore.setTransientState(
                        wid,
                        VoxWidgetTransientState(
                            mode = VoxWidgetModeState.LIVE_PTT_CONNECTED,
                            message = statusMessage.take(22)
                        )
                    )
                    VoxPttWidgetProvider.updateSingleWidget(appContext, wid)
                }
            }
        }
    }

    private fun startWatchingOutgoingInvite(
        appContext: Context,
        appWidgetId: Int,
        config: VoxPttWidgetConfig,
        currentUid: String,
        inviteId: String
    ) {
        clearOutgoingInviteWatcher()
        activeOutgoingInviteId = inviteId
        activeOutgoingInviteThreadId = config.threadId
        activeOutgoingInviteWidgetId = appWidgetId

        runCatching {
            val dbId = appContext.getString(R.string.firestore_database_id)
            val db = resolveFirestoreInstance(appContext, dbId)
            outgoingInviteListener = db.collection("directThreads")
                .document(config.threadId)
                .addSnapshotListener { snap, err ->
                    if (err != null || snap == null || !snap.exists()) return@addSnapshotListener
                    val updated = runCatching {
                        snap.toObject(DirectThread::class.java)?.copy(id = snap.id)
                    }.getOrNull() ?: return@addSnapshotListener
                    if (updated.voiceCallId != inviteId) return@addSnapshotListener
                    onThreadSnapshotUpdatedForOutgoingInvite(appContext, updated, currentUid)
                }
        }.onFailure { err ->
            Log.w(TAG, "Failed attaching outgoing Live PTT invite listener", err)
        }

        outgoingInviteTimeoutJob = scope.launch {
            delay(LIVE_PTT_INVITE_TIMEOUT_MS)
            if (activeOutgoingInviteId != inviteId) return@launch
            clearOutgoingInviteWatcher()
            runCatching {
                withContext(Dispatchers.IO) {
                    val dbId = appContext.getString(R.string.firestore_database_id)
                    val db = resolveFirestoreInstance(appContext, dbId)
                    VoxStageRepository(db, Firebase.auth).cancelDirectThreadLivePttInvite(
                        threadId = config.threadId,
                        expectedInviteId = inviteId
                    )
                }
            }
            showBriefWidgetStatus(
                appContext = appContext,
                appWidgetId = appWidgetId,
                mode = VoxWidgetModeState.LIVE_PTT_DECLINED,
                message = appContext.getString(R.string.ptt_widget_status_live_no_answer),
                holdMs = DECLINED_HOLD_MS,
                onDone = {}
            )
        }
    }

    /**
     * Called by both the widget's short-lived invite listener AND DirectMessageNotificationMonitor
     * whenever a thread containing an outgoing Live PTT invite changes state (ACCEPTED / REJECTED / ENDED).
     */
    fun onThreadSnapshotUpdatedForOutgoingInvite(
        context: Context,
        thread: DirectThread,
        currentUid: String
    ) {
        if (currentUid.isBlank() || !thread.isLivePttInviteSignal()) return
        if (thread.voiceCallCallerId != currentUid) return
        val inviteId = thread.voiceCallId
        if (inviteId.isBlank()) return
        // Ignore stale signals older than 2 minutes
        if (thread.voiceCallStartedAtMillis > 0L &&
            (System.currentTimeMillis() - thread.voiceCallStartedAtMillis) > 120_000L
        ) {
            return
        }

        val appContext = context.applicationContext
        val peerTitle = thread.displayTitle(currentUid).ifBlank { "Friend" }
        val widgetIds = buildSet {
            if (activeOutgoingInviteThreadId == thread.id &&
                activeOutgoingInviteWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID
            ) {
                add(activeOutgoingInviteWidgetId)
            }
            addAll(VoxPttWidgetStore.findWidgetIdsForThread(appContext, thread.id))
        }

        when {
            thread.isOutgoingLivePttInviteAcceptedFor(currentUid) -> {
                if (!handledOutgoingInviteIds.add("acc_$inviteId")) return
                if (activeOutgoingInviteId == inviteId) clearOutgoingInviteWatcher()

                scope.launch {
                    widgetIds.forEach { wid ->
                        VoxPttWidgetStore.setTransientState(
                            wid,
                            VoxWidgetTransientState(
                                mode = VoxWidgetModeState.LIVE_PTT_CONNECTED,
                                message = appContext.getString(R.string.ptt_widget_status_live_connected)
                            )
                        )
                        VoxPttWidgetProvider.updateSingleWidget(appContext, wid)
                    }
                    LivePttSessionManager.connectLivePttFromInvite(
                        context = appContext,
                        threadId = thread.id,
                        peerName = peerTitle,
                        myUserId = currentUid,
                        onConnected = {
                            val acceptedBody = if (thread.isGroupConversation()) {
                                "Live PTT connected in $peerTitle!"
                            } else {
                                "$peerTitle accepted Live PTT — connected!"
                            }
                            DirectMessageNotificationHelper.notifyLivePttInviteOutcome(
                                context = appContext,
                                threadId = thread.id,
                                title = "Live PTT Connected",
                                message = acceptedBody,
                                isAccepted = true
                            )
                            VoxPttWidgetProvider.requestUpdate(appContext)
                        },
                        onFailed = { reason ->
                            widgetIds.forEach { wid ->
                                showBriefWidgetStatus(
                                    appContext = appContext,
                                    appWidgetId = wid,
                                    mode = VoxWidgetModeState.ERROR,
                                    message = reason.take(22),
                                    onDone = {}
                                )
                            }
                        }
                    )
                }
            }

            thread.isOutgoingLivePttInviteRejectedFor(currentUid) -> {
                if (!handledOutgoingInviteIds.add("rej_$inviteId")) return
                if (activeOutgoingInviteId == inviteId) clearOutgoingInviteWatcher()

                scope.launch {
                    LivePttSessionManager.triggerPttHaptic(appContext)
                    val declinedBody = if (thread.isGroupConversation()) {
                        "Everyone in $peerTitle declined your Live PTT request."
                    } else {
                        "$peerTitle declined your Live PTT request."
                    }
                    val widgetDeclinedLabel = if (thread.isGroupConversation()) {
                        "Group declined"
                    } else {
                        "$peerTitle declined"
                    }
                    DirectMessageNotificationHelper.notifyLivePttInviteOutcome(
                        context = appContext,
                        threadId = thread.id,
                        title = "Live PTT Declined",
                        message = declinedBody,
                        isAccepted = false
                    )
                    widgetIds.forEach { wid ->
                        showBriefWidgetStatus(
                            appContext = appContext,
                            appWidgetId = wid,
                            mode = VoxWidgetModeState.LIVE_PTT_DECLINED,
                            message = widgetDeclinedLabel,
                            holdMs = DECLINED_HOLD_MS,
                            onDone = {}
                        )
                    }
                }
            }

            thread.voiceCallState == DirectThread.VOICE_CALL_ENDED -> {
                if (activeOutgoingInviteId == inviteId) {
                    clearOutgoingInviteWatcher()
                    scope.launch {
                        widgetIds.forEach { wid ->
                            val st = VoxPttWidgetStore.getTransientState(wid)
                            if (st.mode == VoxWidgetModeState.INVITING_LIVE_PTT) {
                                VoxPttWidgetStore.setTransientState(wid, VoxWidgetTransientState(VoxWidgetModeState.IDLE))
                                VoxPttWidgetProvider.updateSingleWidget(appContext, wid)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun clearOutgoingInviteWatcher() {
        outgoingInviteTimeoutJob?.cancel()
        outgoingInviteTimeoutJob = null
        runCatching { outgoingInviteListener?.remove() }
        outgoingInviteListener = null
        activeOutgoingInviteId = null
        activeOutgoingInviteThreadId = null
        activeOutgoingInviteWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    private suspend fun refreshConfigFromFirestoreFast(
        appContext: Context,
        myUid: String,
        cached: VoxPttWidgetConfig
    ): VoxPttWidgetConfig {
        return withTimeoutOrNull(1_600L) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val dbId = appContext.getString(R.string.firestore_database_id)
                    val db = resolveFirestoreInstance(appContext, dbId)
                    val threadSnap = db.collection("directThreads").document(cached.threadId).get().await()
                    val thread = threadSnap.toObject(DirectThread::class.java)?.copy(id = threadSnap.id)
                    val peerUid = if (cached.isGroup) "" else cached.targetUserId.ifBlank {
                        thread?.otherUserId(myUid).orEmpty()
                    }
                    val dirEntry = if (peerUid.isNotBlank()) {
                        runCatching {
                            db.collection("userDirectory").document(peerUid).get().await()
                                .toObject(DirectoryEntry::class.java)
                        }.getOrNull()
                    } else null

                    if (thread != null && thread.isGroupConversation()) {
                        LivePttSessionManager.setLocalGroupAlwaysPttEnabled(
                            context = appContext,
                            userId = myUid,
                            threadId = thread.id,
                            enabled = thread.groupAlwaysPttEnabled
                        )
                        LivePttSessionManager.setLocalGroupAlwaysPttSelfDisabled(
                            context = appContext,
                            userId = myUid,
                            threadId = thread.id,
                            disabled = thread.isMemberSelfDisabledGroupAlwaysPtt(myUid)
                        )
                    }
                    val alwaysPtt = VoxPttWidgetStore.resolveRecipientAlwaysPtt(
                        thread = thread,
                        directoryEntry = dirEntry,
                        myUserId = myUid,
                        targetUserId = peerUid,
                        context = appContext,
                        isGroupFallback = cached.isGroup,
                        threadIdFallback = cached.threadId
                    )
                    val isOnline = if (dirEntry != null) {
                        dirEntry.displayedStatusFor(false, System.currentTimeMillis()) == PresenceStatus.ONLINE
                    } else cached.isOnline
                    val photoUrl = if (!cached.isGroup && dirEntry != null) {
                        val b64 = dirEntry.effectivePhotoBase64()
                        if (b64.isNotBlank()) {
                            VoxPttWidgetStore.cacheAvatarBase64IfPresent(appContext, peerUid, b64)
                        } else ""
                    } else cached.targetAvatarUrl
                    val staffTier = if (cached.isGroup || peerUid.isBlank()) {
                        StaffTier.USER.name
                    } else {
                        val baseTier = dirEntry?.tierEnum() ?: thread?.otherTier(myUid) ?: cached.staffTierEnum()
                        LiveDisplayNameRegistry.resolveTier(peerUid, baseTier).name
                    }
                    val preview = if (thread != null) {
                        VoxPttWidgetStore.formatRecentMessagePreview(thread, myUid)
                    } else cached.recentMessagePreview

                    val resolvedHandle = if (cached.isGroup) {
                        ""
                    } else if (dirEntry != null) {
                        VoxPttWidgetStore.sanitizeHandle(dirEntry.effectiveHandle(), cached.targetDisplayName)
                    } else {
                        cached.targetHandle
                    }

                    cached.copy(
                        targetUserId = peerUid,
                        targetHandle = resolvedHandle,
                        targetAvatarUrl = photoUrl,
                        alwaysPttEnabled = alwaysPtt,
                        isOnline = isOnline,
                        targetStaffTier = staffTier,
                        recentMessagePreview = preview,
                        lastUpdatedMs = System.currentTimeMillis()
                    )
                }.getOrDefault(cached)
            }
        } ?: cached
    }

    private fun startCaseALivePtt(
        appContext: Context,
        config: VoxPttWidgetConfig,
        onWidgetIdleCleanup: () -> Unit
    ) {
        val widgetId = config.appWidgetId
        clearBannerJob?.cancel()
        VoxPttWidgetStore.setTransientState(
            widgetId,
            VoxWidgetTransientState(mode = VoxWidgetModeState.CONNECTING_LIVE)
        )
        VoxPttWidgetProvider.updateSingleWidget(appContext, widgetId)
        LivePttSessionManager.triggerPttHaptic(appContext)

        LivePttSessionManager.startWidgetLivePttTransmission(
            context = appContext,
            threadId = config.threadId,
            peerName = config.targetDisplayName,
            maxDurationSec = WIDGET_LIVE_PTT_SAFETY_LIMIT_SEC,
            onStarted = {
                VoxPttWidgetStore.setTransientState(
                    widgetId,
                    VoxWidgetTransientState(mode = VoxWidgetModeState.LIVE_TRANSMITTING, elapsedSec = 0)
                )
                VoxPttWidgetProvider.updateSingleWidget(appContext, widgetId)
            },
            onTick = { elapsedSec ->
                VoxPttWidgetStore.setTransientState(
                    widgetId,
                    VoxWidgetTransientState(mode = VoxWidgetModeState.LIVE_TRANSMITTING, elapsedSec = elapsedSec)
                )
                VoxPttWidgetProvider.updateSingleWidget(appContext, widgetId)
            },
            onStopped = {
                VoxPttWidgetStore.setTransientState(
                    widgetId,
                    VoxWidgetTransientState(mode = VoxWidgetModeState.IDLE)
                )
                VoxPttWidgetProvider.updateSingleWidget(appContext, widgetId)
            },
            onFailed = { reason ->
                showBriefWidgetStatus(
                    appContext = appContext,
                    appWidgetId = widgetId,
                    mode = VoxWidgetModeState.ERROR,
                    message = reason.ifBlank { "Tap to retry" },
                    onDone = onWidgetIdleCleanup
                )
            }
        )
    }

    private fun startCaseBVoiceNote(
        appContext: Context,
        config: VoxPttWidgetConfig,
        onWidgetIdleCleanup: () -> Unit
    ) {
        val widgetId = config.appWidgetId
        clearBannerJob?.cancel()

        val (canSendVn, vnReason) = UsageQuotaManager.canSendVoiceNote(triggerPrompt = false)
        if (!canSendVn) {
            showBriefWidgetStatus(
                appContext = appContext,
                appWidgetId = widgetId,
                mode = VoxWidgetModeState.ERROR,
                message = vnReason?.take(22) ?: "Limit reached",
                onDone = onWidgetIdleCleanup
            )
            return
        }

        val tierMaxSec = UsageQuotaManager.snapshot.value.voiceNoteMaxDurationSec
        val maxDurationSec = if (tierMaxSec != null && tierMaxSec > 0) {
            minOf(tierMaxSec, WIDGET_VOICE_NOTE_DEFAULT_MAX_SEC)
        } else {
            WIDGET_VOICE_NOTE_DEFAULT_MAX_SEC
        }

        val recorder = VoiceNoteRecorder(appContext)
        val started = runCatching {
            recorder.startRecording(
                maxDurationSeconds = maxDurationSec,
                onMaxLimitReached = {
                    scope.launch {
                        if (activeRecorder === recorder) {
                            stopAndSendWidgetVoiceNote(appContext, onWidgetIdleCleanup)
                        }
                    }
                }
            )
        }.getOrDefault(false)

        if (!started) {
            runCatching { recorder.cancel() }
            showBriefWidgetStatus(
                appContext = appContext,
                appWidgetId = widgetId,
                mode = VoxWidgetModeState.ERROR,
                message = "Mic busy",
                onDone = onWidgetIdleCleanup
            )
            return
        }

        activeRecorder = recorder
        activeRecordingWidgetId = widgetId
        activeRecordingConfig = config
        activeRecordingStartMs = SystemClock.elapsedRealtime()
        LivePttSessionManager.triggerPttHaptic(appContext)

        VoxPttWidgetStore.setTransientState(
            widgetId,
            VoxWidgetTransientState(mode = VoxWidgetModeState.RECORDING_VOICE_NOTE, elapsedSec = 0)
        )
        VoxPttWidgetProvider.updateSingleWidget(appContext, widgetId)

        recordingTickerJob?.cancel()
        recordingTickerJob = scope.launch {
            var sec = 0
            while (isActive && activeRecorder === recorder && sec < maxDurationSec) {
                delay(1_000L)
                if (activeRecorder !== recorder) break
                sec += 1
                VoxPttWidgetStore.setTransientState(
                    widgetId,
                    VoxWidgetTransientState(mode = VoxWidgetModeState.RECORDING_VOICE_NOTE, elapsedSec = sec)
                )
                VoxPttWidgetProvider.updateSingleWidget(appContext, widgetId)
            }
            if (isActive && activeRecorder === recorder) {
                stopAndSendWidgetVoiceNote(appContext, onWidgetIdleCleanup)
            }
        }
    }

    private fun stopAndSendWidgetVoiceNote(
        appContext: Context,
        onWidgetIdleCleanup: () -> Unit
    ) {
        val recorder = activeRecorder ?: return
        val widgetId = activeRecordingWidgetId
        val config = activeRecordingConfig
        val elapsedMs = SystemClock.elapsedRealtime() - activeRecordingStartMs

        recordingTickerJob?.cancel()
        recordingTickerJob = null
        activeRecorder = null
        activeRecordingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        activeRecordingConfig = null
        activeRecordingStartMs = 0L

        if (config == null || widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            runCatching { recorder.cancel() }
            onWidgetIdleCleanup()
            return
        }

        if (elapsedMs < 350L) {
            runCatching { recorder.cancel() }
            showBriefWidgetStatus(
                appContext = appContext,
                appWidgetId = widgetId,
                mode = VoxWidgetModeState.ERROR,
                message = "Too short",
                onDone = onWidgetIdleCleanup
            )
            return
        }

        VoxPttWidgetStore.setTransientState(
            widgetId,
            VoxWidgetTransientState(mode = VoxWidgetModeState.SENDING_VOICE_NOTE)
        )
        VoxPttWidgetProvider.updateSingleWidget(appContext, widgetId)

        scope.launch {
            val recorded = runCatching { recorder.stopAndEncode() }.getOrNull()
            if (recorded == null || recorded.audioBase64.isBlank()) {
                showBriefWidgetStatus(
                    appContext = appContext,
                    appWidgetId = widgetId,
                    mode = VoxWidgetModeState.ERROR,
                    message = "Could not save",
                    onDone = onWidgetIdleCleanup
                )
                return@launch
            }

            val sentOk = sendVoiceClipToDmThread(
                appContext = appContext,
                config = config,
                audioBase64 = recorded.audioBase64,
                durationSec = recorded.durationSec
            )

            if (sentOk) {
                PttChirpSoundEngine.playWidgetVoiceNoteSentChime()
                LivePttSessionManager.triggerPttHaptic(appContext)
                showBriefWidgetStatus(
                    appContext = appContext,
                    appWidgetId = widgetId,
                    mode = VoxWidgetModeState.SENT_CONFIRMATION,
                    message = appContext.getString(R.string.ptt_widget_status_sent),
                    onDone = onWidgetIdleCleanup
                )
            } else {
                showBriefWidgetStatus(
                    appContext = appContext,
                    appWidgetId = widgetId,
                    mode = VoxWidgetModeState.ERROR,
                    message = "Send failed",
                    onDone = onWidgetIdleCleanup
                )
            }
        }
    }

    private suspend fun sendVoiceClipToDmThread(
        appContext: Context,
        config: VoxPttWidgetConfig,
        audioBase64: String,
        durationSec: Long
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val uid = Firebase.auth.currentUser?.uid ?: return@withContext false
            val dbId = appContext.getString(R.string.firestore_database_id)
            val db = resolveFirestoreInstance(appContext, dbId)
            val threadRef = db.collection("directThreads").document(config.threadId)
            val thread = runCatching {
                threadRef.get().await().toObject(
                    DirectThread::class.java,
                    com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }.getOrNull() ?: DirectChatFastCache.getThread(uid, config.threadId)
                ?: return@withContext false

            if (thread.voxOfficial || !thread.participantIds.contains(uid)) {
                return@withContext false
            }

            val profileSnap = runCatching { db.collection("users").document(uid).get().await() }.getOrNull()
            val staffSnap = runCatching { db.collection("staffRoles").document(uid).get().await() }.getOrNull()
            val realTier = StaffTier.fromRaw(staffSnap?.getString("staffTier"))
            val senderName = profileSnap?.getString("customDisplayName")?.trim()?.takeIf { it.isNotBlank() }
                ?: profileSnap?.getString("displayName")?.trim()?.takeIf { it.isNotBlank() }
                ?: Firebase.auth.currentUser?.displayName?.trim()?.takeIf { it.isNotBlank() }
                ?: "Member"
            val senderTier = when (profileSnap?.getString("customMembershipTier")?.trim()?.uppercase()) {
                "ADMIN" -> if (realTier == StaffTier.ADMIN) StaffTier.ADMIN else realTier
                "SUPPORT" -> if (realTier.isStaff()) StaffTier.SUPPORT else StaffTier.USER
                "FREE", "PRO", "VIP_PRO", "BUSINESS" -> StaffTier.USER
                else -> realTier
            }

            val profileObj = runCatching { profileSnap?.toObject(UserProfile::class.java) }.getOrNull() ?: UserProfile()
            val maxAllowedSec = (profileObj.voiceNoteMaxDurationSeconds(realTier)
                ?: VoiceNoteRecorder.STAFF_SAFETY_MAX_DURATION_SECONDS).toLong()
            val safeDur = durationSec.coerceIn(1L, maxAllowedSec)

            val repo = VoxStageRepository(db, Firebase.auth)
            val sendResult = repo.sendDirectMessage(
                thread = thread,
                senderName = senderName,
                senderTier = realTier,
                text = "",
                audioBase64 = audioBase64,
                audioDurationSec = safeDur,
                displayedSenderTier = senderTier
            )
            if (sendResult.isFailure) {
                Log.w(TAG, "Widget voice note delivery failed", sendResult.exceptionOrNull())
                return@withContext false
            }

            val isGroupThread = thread.isGroupConversation()
            val peerUid = if (isGroupThread) "" else thread.otherUserId(uid)
            val resolvedTitle = when {
                isGroupThread -> thread.lockScreenGroupTitle(uid) { pid, name ->
                    FriendCustomizationPrefs.resolveDisplayName(appContext, pid, name)
                }.ifBlank { config.targetDisplayName }
                else -> {
                    val base = thread.otherName(uid).ifBlank { config.targetDisplayName }
                    if (peerUid.isNotBlank()) {
                        FriendCustomizationPrefs.resolveDisplayName(appContext, peerUid, base)
                    } else base
                }
            }
            val resolvedPeerTier = if (isGroupThread || peerUid.isBlank()) {
                StaffTier.USER
            } else {
                LiveDisplayNameRegistry.resolveTier(peerUid, thread.otherTier(uid))
            }
            val previewLabel = "🎤 Voice note (${formatVoiceDuration(safeDur)})"
            val formattedPreview = "You: $previewLabel"
            VoxPttWidgetStore.saveConfig(
                appContext,
                config.copy(
                    recentMessagePreview = formattedPreview,
                    lastUpdatedMs = System.currentTimeMillis()
                )
            )
            runCatching {
                DirectMessageNotificationHelper.updateRecentDmWithSentMessage(
                    appContext,
                    LockScreenRecentDm(
                        threadId = config.threadId,
                        senderId = uid,
                        senderName = "You",
                        threadTitle = resolvedTitle,
                        messageText = formattedPreview,
                        timestampMillis = System.currentTimeMillis(),
                        isGroup = isGroupThread,
                        voxOfficial = false,
                        senderTier = senderTier.name,
                        peerTier = resolvedPeerTier.name,
                        peerUserId = peerUid,
                        participantCount = thread.participantIds.size.coerceAtLeast(if (isGroupThread) 3 else 2)
                    )
                )
            }
            true
        } catch (err: Exception) {
            Log.w(TAG, "Error sending widget voice note", err)
            false
        }
    }

    private fun showBriefWidgetStatus(
        appContext: Context,
        appWidgetId: Int,
        mode: VoxWidgetModeState,
        message: String,
        holdMs: Long = SENT_CONFIRMATION_HOLD_MS,
        onDone: () -> Unit
    ) {
        VoxPttWidgetStore.setTransientState(
            appWidgetId,
            VoxWidgetTransientState(mode = mode, message = message)
        )
        VoxPttWidgetProvider.updateSingleWidget(appContext, appWidgetId)

        clearBannerJob?.cancel()
        clearBannerJob = scope.launch {
            delay(holdMs)
            val latest = VoxPttWidgetStore.getTransientState(appWidgetId)
            if (latest.mode == mode) {
                VoxPttWidgetStore.setTransientState(
                    appWidgetId,
                    VoxWidgetTransientState(mode = VoxWidgetModeState.IDLE)
                )
                VoxPttWidgetProvider.updateSingleWidget(appContext, appWidgetId)
            }
            onDone()
        }
    }

    fun cancelAnyWidgetRecording(context: Context) {
        recordingTickerJob?.cancel()
        recordingTickerJob = null
        val widgetId = activeRecordingWidgetId
        runCatching { activeRecorder?.cancel() }
        activeRecorder = null
        activeRecordingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        activeRecordingConfig = null
        activeRecordingStartMs = 0L
        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            VoxPttWidgetStore.setTransientState(widgetId, VoxWidgetTransientState(VoxWidgetModeState.IDLE))
            VoxPttWidgetProvider.updateSingleWidget(context.applicationContext, widgetId)
        }
    }

    fun launchVoxForMicPermission(context: Context, threadId: String?) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_REQUEST_MIC_PERMISSION, true)
            if (!threadId.isNullOrBlank()) {
                putExtra(DirectMessageNotificationHelper.EXTRA_DM_THREAD_ID, threadId)
            }
        }
        runCatching { context.startActivity(intent) }
    }

    private fun launchVoxMain(context: Context, threadId: String?) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (!threadId.isNullOrBlank()) {
                putExtra(DirectMessageNotificationHelper.EXTRA_DM_THREAD_ID, threadId)
            }
        }
        runCatching { context.startActivity(intent) }
    }

    private fun launchWidgetConfig(context: Context, appWidgetId: Int) {
        val intent = Intent(context, VoxPttWidgetConfigActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        runCatching { context.startActivity(intent) }
    }
}
