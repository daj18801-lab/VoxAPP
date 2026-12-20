package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.DirectoryEntry
import com.example.data.PresenceStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Process-wide presence & idle coordinator enforcing VOX presence rules:
 * 1. App in foreground OR background -> marked Online (`online = true`, `autoIdle = false`).
 * 2. Phone screen off for 15 continuous minutes (and app still running) -> transitions to `autoIdle = true`
 *    with `idleSinceMillis` set to when the screen turned off (drives "last seen x minutes ago").
 * 3. Opening the lock screen (`LockScreenPttActivity`) or turning the phone screen back on -> immediately
 *    restores Online (`autoIdle = false`, `idleSinceMillis = 0L`).
 * 4. Closing the app (`onTaskRemoved` / finishing `MainActivity` / sign-out) -> immediately marks Offline (`online = false`).
 * 5. Selecting `IDLE` or `OFFLINE` in Settings voids all automatic Online/Idle/Screen transitions until
 *    the user explicitly switches back to `ONLINE` in Settings.
 */
object PresenceCoordinator {

    private const val TAG = "PresenceCoordinator"
    private const val AUTO_IDLE_AFTER_SCREEN_OFF_MS = DirectoryEntry.AUTO_IDLE_SCREEN_OFF_MS
    private const val HEARTBEAT_INTERVAL_MS = 90_000L
    private const val MIN_UNCHANGED_WRITE_INTERVAL_MS = 60_000L

    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Log.w(TAG, "Suppressed unhandled PresenceCoordinator coroutine error", throwable)
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)

    @Volatile
    private var receiverRegistered = false

    @Volatile
    private var heartbeatJob: Job? = null

    @Volatile
    private var idleDeadlineJob: Job? = null

    @Volatile
    private var lastSyncedSignature: String? = null

    @Volatile
    private var lastWriteElapsedMs: Long = 0L

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            runCatching {
                val appContext = context?.applicationContext ?: return
                when (intent?.action) {
                    Intent.ACTION_SCREEN_OFF -> onScreenTurnedOff(appContext)
                    Intent.ACTION_SCREEN_ON,
                    Intent.ACTION_USER_PRESENT -> onScreenOrLockscreenOpened(
                        context = appContext,
                        openedExplicitly = false
                    )
                }
            }.onFailure { err ->
                Log.w(TAG, "Ignored error in PresenceCoordinator screenReceiver", err)
            }
        }
    }

    fun registerProcessReceiver(context: Context) {
        if (receiverRegistered) return
        val appContext = context.applicationContext
        synchronized(this) {
            if (receiverRegistered) return
            runCatching {
                val filter = IntentFilter().apply {
                    addAction(Intent.ACTION_SCREEN_OFF)
                    addAction(Intent.ACTION_SCREEN_ON)
                    addAction(Intent.ACTION_USER_PRESENT)
                }
                ContextCompat.registerReceiver(
                    appContext,
                    screenReceiver,
                    filter,
                    ContextCompat.RECEIVER_NOT_EXPORTED
                )
                receiverRegistered = true
            }.onFailure { err ->
                Log.w(TAG, "Failed registering screen presence receiver", err)
            }
        }
    }

    private fun isScreenInteractive(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        return pm?.isInteractive != false
    }

    fun onAppOpenedOrForegrounded(context: Context) {
        val appContext = context.applicationContext
        registerProcessReceiver(appContext)
        DirectMessageNotificationPrefs.setAppClosedByUser(appContext, false)
        if (isScreenInteractive(appContext)) {
            DirectMessageNotificationPrefs.setScreenOffAtMillis(appContext, 0L)
            cancelIdleDeadlineJob()
        }
        ensureHeartbeatLoop(appContext)
        evaluateAndSyncAsync(appContext, forceWrite = true)
    }

    fun onScreenTurnedOff(context: Context) {
        val appContext = context.applicationContext
        if (DirectMessageNotificationPrefs.isAppClosedByUser(appContext)) return
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull().orEmpty()
        if (uid.isBlank()) return

        val manualStatus = DirectMessageNotificationPrefs.getManualAppearanceStatus(appContext, uid)
        if (manualStatus != PresenceStatus.ONLINE) {
            // Void auto screen-off idle logic when user manually picked Idle or Offline in settings
            DirectMessageNotificationPrefs.setScreenOffAtMillis(appContext, 0L)
            cancelIdleDeadlineJob()
            return
        }

        val existingOffAt = DirectMessageNotificationPrefs.getScreenOffAtMillis(appContext)
        val screenOffAt = if (existingOffAt > 0L) {
            existingOffAt
        } else {
            val nowMs = System.currentTimeMillis()
            DirectMessageNotificationPrefs.setScreenOffAtMillis(appContext, nowMs)
            nowMs
        }

        val remainingMs = (screenOffAt + AUTO_IDLE_AFTER_SCREEN_OFF_MS) - System.currentTimeMillis()
        if (remainingMs <= 0L) {
            evaluateAndSyncAsync(appContext, forceWrite = true)
        } else {
            scheduleIdleDeadlineCheck(appContext, remainingMs + 300L)
            ensureHeartbeatLoop(appContext)
        }
    }

    /**
     * Called on `ACTION_SCREEN_ON`, `ACTION_USER_PRESENT`, or when `LockScreenPttActivity` resumes
     * while interactive. Immediately clears screen-off idle state if automatic tracking is active.
     */
    fun onScreenOrLockscreenOpened(
        context: Context,
        openedExplicitly: Boolean = true
    ) {
        val appContext = context.applicationContext
        if (!openedExplicitly && DirectMessageNotificationPrefs.isAppClosedByUser(appContext)) {
            return
        }
        if (openedExplicitly) {
            DirectMessageNotificationPrefs.setAppClosedByUser(appContext, false)
        }
        if (!openedExplicitly && !isScreenInteractive(appContext)) {
            // Do not clear screen-off timer if Android pre-launched LockScreenPttActivity while screen is still dark
            return
        }

        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull().orEmpty()
        DirectMessageNotificationPrefs.setScreenOffAtMillis(appContext, 0L)
        cancelIdleDeadlineJob()

        if (uid.isBlank()) return
        val manualStatus = DirectMessageNotificationPrefs.getManualAppearanceStatus(appContext, uid)
        if (manualStatus != PresenceStatus.ONLINE) {
            // Void automatic back-online restoration when user manually picked Idle or Offline in settings
            return
        }

        ensureHeartbeatLoop(appContext)
        evaluateAndSyncAsync(appContext, forceWrite = true)
    }

    fun onManualAppearanceStatusChanged(
        context: Context,
        uid: String,
        status: PresenceStatus
    ) {
        if (uid.isBlank()) return
        val appContext = context.applicationContext
        DirectMessageNotificationPrefs.setManualAppearanceStatus(appContext, uid, status)
        when (status) {
            PresenceStatus.ONLINE -> {
                DirectMessageNotificationPrefs.setManualIdleSinceMillis(appContext, uid, 0L)
                if (isScreenInteractive(appContext)) {
                    DirectMessageNotificationPrefs.setScreenOffAtMillis(appContext, 0L)
                    cancelIdleDeadlineJob()
                }
                lastSyncedSignature = null
                ensureHeartbeatLoop(appContext)
                evaluateAndSyncAsync(appContext, forceWrite = true)
            }
            PresenceStatus.IDLE -> {
                val existing = DirectMessageNotificationPrefs.getManualIdleSinceMillis(appContext, uid)
                if (existing <= 0L) {
                    DirectMessageNotificationPrefs.setManualIdleSinceMillis(
                        appContext,
                        uid,
                        System.currentTimeMillis()
                    )
                }
                DirectMessageNotificationPrefs.setScreenOffAtMillis(appContext, 0L)
                cancelIdleDeadlineJob()
                lastSyncedSignature = null
            }
            PresenceStatus.OFFLINE -> {
                DirectMessageNotificationPrefs.setManualIdleSinceMillis(appContext, uid, 0L)
                DirectMessageNotificationPrefs.setScreenOffAtMillis(appContext, 0L)
                cancelIdleDeadlineJob()
                lastSyncedSignature = null
            }
        }
    }

    fun syncManualStatusFromLoadedProfile(
        context: Context,
        uid: String,
        status: PresenceStatus
    ) {
        if (uid.isBlank()) return
        val appContext = context.applicationContext
        val previous = DirectMessageNotificationPrefs.getManualAppearanceStatus(appContext, uid)
        DirectMessageNotificationPrefs.setManualAppearanceStatus(appContext, uid, status)
        when (status) {
            PresenceStatus.ONLINE -> {
                if (previous != PresenceStatus.ONLINE) {
                    DirectMessageNotificationPrefs.setManualIdleSinceMillis(appContext, uid, 0L)
                    if (isScreenInteractive(appContext)) {
                        DirectMessageNotificationPrefs.setScreenOffAtMillis(appContext, 0L)
                    }
                    lastSyncedSignature = null
                }
            }
            PresenceStatus.IDLE -> {
                DirectMessageNotificationPrefs.setScreenOffAtMillis(appContext, 0L)
                cancelIdleDeadlineJob()
                if (DirectMessageNotificationPrefs.getManualIdleSinceMillis(appContext, uid) <= 0L) {
                    DirectMessageNotificationPrefs.setManualIdleSinceMillis(
                        appContext,
                        uid,
                        System.currentTimeMillis()
                    )
                }
            }
            PresenceStatus.OFFLINE -> {
                DirectMessageNotificationPrefs.setScreenOffAtMillis(appContext, 0L)
                DirectMessageNotificationPrefs.setManualIdleSinceMillis(appContext, uid, 0L)
                cancelIdleDeadlineJob()
            }
        }
    }

    fun onAppClosedOrSignedOut(context: Context) {
        val appContext = context.applicationContext
        DirectMessageNotificationPrefs.setAppClosedByUser(appContext, true)
        DirectMessageNotificationPrefs.setScreenOffAtMillis(appContext, 0L)
        cancelIdleDeadlineJob()
        heartbeatJob?.cancel()
        heartbeatJob = null
        lastSyncedSignature = null
        lastWriteElapsedMs = 0L
    }

    fun ensureHeartbeatLoop(context: Context) {
        val appContext = context.applicationContext
        if (DirectMessageNotificationPrefs.isAppClosedByUser(appContext)) return
        if (heartbeatJob?.isActive == true) return
        heartbeatJob = scope.launch {
            while (isActive) {
                delay(HEARTBEAT_INTERVAL_MS)
                try {
                    val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull().orEmpty()
                    if (uid.isBlank() || DirectMessageNotificationPrefs.isAppClosedByUser(appContext)) {
                        break
                    }
                    evaluateAndSyncNow(appContext, forceWrite = false)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (err: Throwable) {
                    Log.w(TAG, "Presence heartbeat tick failed", err)
                }
            }
        }
    }

    private fun scheduleIdleDeadlineCheck(context: Context, delayMs: Long) {
        val appContext = context.applicationContext
        idleDeadlineJob?.cancel()
        idleDeadlineJob = scope.launch {
            delay(delayMs.coerceAtLeast(1_000L))
            evaluateAndSyncNow(appContext, forceWrite = true)
        }
    }

    private fun cancelIdleDeadlineJob() {
        idleDeadlineJob?.cancel()
        idleDeadlineJob = null
    }

    fun evaluateAndSyncAsync(context: Context, forceWrite: Boolean = false) {
        val appContext = context.applicationContext
        scope.launch {
            evaluateAndSyncNow(appContext, forceWrite = forceWrite)
        }
    }

    suspend fun evaluateAndSyncNow(
        context: Context,
        forceWrite: Boolean = false
    ) {
        val appContext = context.applicationContext
        if (DirectMessageNotificationPrefs.isAppClosedByUser(appContext)) return
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull().orEmpty()
        if (uid.isBlank()) return

        val nowMs = System.currentTimeMillis()
        val manualStatus = DirectMessageNotificationPrefs.getManualAppearanceStatus(appContext, uid)
        val isInteractive = isScreenInteractive(appContext)

        val autoIdle: Boolean
        val idleSinceMillis: Long

        when (manualStatus) {
            PresenceStatus.IDLE -> {
                autoIdle = false
                val stored = DirectMessageNotificationPrefs.getManualIdleSinceMillis(appContext, uid)
                idleSinceMillis = if (stored > 0L) {
                    stored
                } else {
                    DirectMessageNotificationPrefs.setManualIdleSinceMillis(appContext, uid, nowMs)
                    nowMs
                }
            }
            PresenceStatus.OFFLINE -> {
                autoIdle = false
                idleSinceMillis = 0L
            }
            PresenceStatus.ONLINE -> {
                if (isInteractive) {
                    DirectMessageNotificationPrefs.setScreenOffAtMillis(appContext, 0L)
                    cancelIdleDeadlineJob()
                    autoIdle = false
                    idleSinceMillis = 0L
                } else {
                    var screenOffAt = DirectMessageNotificationPrefs.getScreenOffAtMillis(appContext)
                    if (screenOffAt <= 0L) {
                        screenOffAt = nowMs
                        DirectMessageNotificationPrefs.setScreenOffAtMillis(appContext, screenOffAt)
                        scheduleIdleDeadlineCheck(appContext, AUTO_IDLE_AFTER_SCREEN_OFF_MS + 300L)
                    }
                    val elapsedOffMs = (nowMs - screenOffAt).coerceAtLeast(0L)
                    if (elapsedOffMs >= AUTO_IDLE_AFTER_SCREEN_OFF_MS) {
                        autoIdle = true
                        idleSinceMillis = screenOffAt
                    } else {
                        autoIdle = false
                        idleSinceMillis = 0L
                        val remaining = (screenOffAt + AUTO_IDLE_AFTER_SCREEN_OFF_MS) - nowMs
                        if (idleDeadlineJob?.isActive != true && remaining > 0L) {
                            scheduleIdleDeadlineCheck(appContext, remaining + 300L)
                        }
                    }
                }
            }
        }

        val signature = "$uid|${manualStatus.name}|$autoIdle|$idleSinceMillis"
        val elapsedSinceLastWrite = SystemClock.elapsedRealtime() - lastWriteElapsedMs
        val stateChanged = signature != lastSyncedSignature
        if (!forceWrite && !stateChanged && elapsedSinceLastWrite < MIN_UNCHANGED_WRITE_INTERVAL_MS) {
            return
        }

        writeDirectoryPresence(
            appContext = appContext,
            uid = uid,
            online = true,
            autoIdle = autoIdle,
            idleSinceMillis = idleSinceMillis,
            signature = signature
        )
    }

    private suspend fun writeDirectoryPresence(
        appContext: Context,
        uid: String,
        online: Boolean,
        autoIdle: Boolean,
        idleSinceMillis: Long,
        signature: String
    ) {
        val dbId = runCatching { appContext.getString(R.string.firestore_database_id) }.getOrNull()
        if (dbId.isNullOrBlank()) return
        if (DirectMessageNotificationPrefs.isAppClosedByUser(appContext)) return
        runCatching {
            val wrote = withTimeoutOrNull(10_000L) {
                val db = FirebaseFirestore.getInstance(dbId)
                val ref = db.collection("userDirectory").document(uid)
                if (DirectMessageNotificationPrefs.isAppClosedByUser(appContext)) {
                    return@withTimeoutOrNull false
                }
                ref.update(
                    mapOf(
                        "online" to online,
                        "autoIdle" to autoIdle,
                        "idleSinceMillis" to idleSinceMillis,
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                true
            } ?: false
            if (wrote) {
                lastSyncedSignature = signature
                lastWriteElapsedMs = SystemClock.elapsedRealtime()
            } else {
                Log.w(TAG, "Presence sync timed out or skipped for uid=$uid; will retry")
            }
        }.onFailure { err ->
            Log.w(TAG, "Presence sync failed for uid=$uid", err)
        }
    }
}
