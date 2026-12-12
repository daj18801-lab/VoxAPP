package com.example.notifications

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.VoxStageApplication
import com.example.media.AppConnectionShutdownManager
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Lightweight, Google Play-compliant `remoteMessaging` foreground service that prevents Android's
 * Cached App Freezer, App Standby, and Doze from suspending VOX's real-time Firestore message
 * listeners after ~10 minutes in the background.
 *
 * - Runs in foreground with a silent `IMPORTANCE_MIN` channel so Android never freezes the process
 *   or drops network sockets while the user is signed in and "Keep App Awake" is enabled.
 * - Holds a bounded, periodically renewed [PowerManager.PARTIAL_WAKE_LOCK] + [WifiManager.WifiLock].
 * - Runs a 60-second server-first heartbeat (`Source.SERVER`) and periodic background listener
 *   rebind every 8 minutes so carrier / Wi-Fi NAT idle timeouts (5-10 min) never silently drop DMs.
 * - Watches network transitions via [ConnectivityManager.NetworkCallback] and immediately reconnects
 *   Firestore + checks for missed unread messages whenever connectivity recovers.
 * - Stops cleanly if the user signs out, disables Keep App Awake, or swipes VOX away from Recents.
 */
class KeepAliveNotificationService : Service() {

    private val serviceExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Log.w(TAG, "Suppressed unhandled KeepAliveNotificationService coroutine error", throwable)
    }
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + serviceExceptionHandler)
    private var partialWakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private var wakeLockRenewJob: Job? = null
    private var healthHeartbeatJob: Job? = null
    private var networkRecoveryJob: Job? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var lastBackgroundForceRebindElapsedMs: Long = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildKeepAliveNotification(): android.app.Notification {
        ensureKeepAliveChannel(this)

        val openIntent = Intent(this, MainActivity::class.java).apply {
            this.flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseIntent = Intent(this, KeepAliveNotificationService::class.java).apply {
            action = ACTION_PAUSE_KEEP_AWAKE
        }
        val pausePendingIntent = PendingIntent.getService(
            this,
            NOTIFICATION_ID + 1,
            pauseIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_message)
            .setColor(0xFF0088FF.toInt())
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentTitle("VOX · Connected")
            .setContentText("Listening for instant messages & alerts")
            .setContentIntent(openPendingIntent)
            .addAction(0, "Allow Sleep", pausePendingIntent)
            .build()
    }

    private fun enterForegroundCompat(notification: android.app.Notification): Boolean {
        return runCatching {
            val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_REMOTE_MESSAGING
            } else {
                0
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, serviceType)
            true
        }.onFailure { err ->
            Log.w(TAG, "Unable to enter foreground for KeepAliveNotificationService", err)
        }.getOrDefault(false)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        serviceStartPendingUntilElapsedMs = 0L
        return try {
            // Always satisfy Android's foreground service contract immediately before checking actions
            // so startForegroundService() can never throw ForegroundServiceDidNotStartInTimeException.
            val notification = runCatching { buildKeepAliveNotification() }
                .onFailure { err ->
                    Log.w(TAG, "Unable to build KeepAliveNotificationService notification", err)
                }
                .getOrNull()
            val enteredForeground = notification != null && enterForegroundCompat(notification)
            if (!enteredForeground) {
                shutdownAndStop()
                // Keep in-process fallback loops active if the OS refused foreground promotion.
                startFallbackProcessLoops(applicationContext)
                return START_NOT_STICKY
            }

            val action = intent?.action
            if (action == ACTION_PAUSE_KEEP_AWAKE) {
                DirectMessageNotificationPrefs.setKeepCpuAwakeEnabled(this, false)
                shutdownAndStop()
                return START_NOT_STICKY
            }
            if (action == ACTION_STOP) {
                shutdownAndStop()
                return START_NOT_STICKY
            }

            val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
            val keepAwakeOn = DirectMessageNotificationPrefs.isKeepCpuAwakeEnabled(this)
            if (uid.isNullOrBlank() || !keepAwakeOn) {
                shutdownAndStop()
                return START_NOT_STICKY
            }

            // Foreground service now owns all keep-awake locks and loops; tear down any fallback in-process loop.
            stopFallbackProcessLoopsOnly(applicationContext)
            isServiceForegroundActive = true
            isRunning = true

            runCatching {
                VoxStageApplication.ensureNotificationMonitorAlive(applicationContext, forceRebind = false)
                DirectMessageSyncWorker.schedule(applicationContext)
                PresenceCoordinator.registerProcessReceiver(applicationContext)
                PresenceCoordinator.ensureHeartbeatLoop(applicationContext)
                PresenceCoordinator.evaluateAndSyncAsync(applicationContext)
            }.onFailure { err ->
                Log.w(TAG, "Non-fatal startup hook error in KeepAliveNotificationService", err)
            }

            runCatching {
                acquireOrRenewServiceLocks()
                startServiceWakeLockRenewalLoop()
                registerServiceNetworkRecoveryCallback()
                startServiceHeartbeatLoop()
            }.onFailure { err ->
                Log.w(TAG, "Non-fatal lock/loop setup error in KeepAliveNotificationService", err)
            }

            START_STICKY
        } catch (t: Throwable) {
            Log.e(TAG, "KeepAliveNotificationService onStartCommand failed safely; falling back", t)
            runCatching { shutdownAndStop() }
            runCatching { startFallbackProcessLoops(applicationContext) }
            START_NOT_STICKY
        }
    }

    @SuppressLint("WakelockTimeout")
    private fun acquireOrRenewServiceLocks() {
        runCatching {
            val pm = getSystemService(POWER_SERVICE) as? PowerManager
            if (pm != null) {
                val lock = partialWakeLock ?: pm.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "VOX:KeepAliveFgsCpuLock"
                ).apply {
                    setReferenceCounted(false)
                    partialWakeLock = this
                }
                lock.acquire(WAKE_LOCK_TIMEOUT_MS)
            }
        }.onFailure { err ->
            Log.w(TAG, "Unable to acquire foreground CPU wake lock", err)
        }

        runCatching {
            val wm = applicationContext.getSystemService(WIFI_SERVICE) as? WifiManager
            if (wm != null) {
                val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                } else {
                    @Suppress("DEPRECATION")
                    WifiManager.WIFI_MODE_FULL_HIGH_PERF
                }
                val lock = wifiLock ?: wm.createWifiLock(mode, "VOX:KeepAliveFgsWifiLock").apply {
                    setReferenceCounted(false)
                    wifiLock = this
                }
                if (!lock.isHeld) {
                    lock.acquire()
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "Unable to acquire foreground Wi-Fi lock", err)
        }
    }

    private fun startServiceWakeLockRenewalLoop() {
        if (wakeLockRenewJob?.isActive == true) return
        wakeLockRenewJob = serviceScope.launch {
            while (isActive) {
                delay(WAKE_LOCK_RENEW_INTERVAL_MS)
                try {
                    val signedIn = !runCatching { Firebase.auth.currentUser?.uid }.getOrNull().isNullOrBlank()
                    if (!signedIn || !DirectMessageNotificationPrefs.isKeepCpuAwakeEnabled(applicationContext)) {
                        shutdownAndStop()
                        break
                    }
                    acquireOrRenewServiceLocks()
                } catch (ce: CancellationException) {
                    throw ce
                } catch (err: Throwable) {
                    Log.w(TAG, "Foreground wake lock renewal tick failed", err)
                }
            }
        }
    }

    private fun startServiceHeartbeatLoop() {
        if (healthHeartbeatJob?.isActive == true) return
        lastBackgroundForceRebindElapsedMs = SystemClock.elapsedRealtime()
        healthHeartbeatJob = serviceScope.launch {
            while (isActive) {
                delay(HEARTBEAT_INTERVAL_MS)
                try {
                    val signedIn = !runCatching { Firebase.auth.currentUser?.uid }.getOrNull().isNullOrBlank()
                    if (!signedIn || !DirectMessageNotificationPrefs.isKeepCpuAwakeEnabled(applicationContext)) {
                        shutdownAndStop()
                        break
                    }
                    nudgeFirestoreNetwork(applicationContext)

                    val nowElapsed = SystemClock.elapsedRealtime()
                    val isBackgrounded = !VoxStageNotificationState.isAppInForeground
                    val shouldPeriodicRebind = isBackgrounded &&
                        (nowElapsed - lastBackgroundForceRebindElapsedMs >= BACKGROUND_REBIND_INTERVAL_MS)
                    if (shouldPeriodicRebind) {
                        lastBackgroundForceRebindElapsedMs = nowElapsed
                    }
                    VoxStageApplication.ensureNotificationMonitorAlive(
                        context = applicationContext,
                        forceRebind = shouldPeriodicRebind
                    )
                    VoxStageApplication.checkMissedNotificationsNow(applicationContext)
                    PresenceCoordinator.evaluateAndSyncAsync(applicationContext)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (err: Throwable) {
                    Log.w(TAG, "Foreground notification heartbeat tick failed", err)
                }
            }
        }
    }

    private fun registerServiceNetworkRecoveryCallback() {
        if (networkCallback != null) return
        runCatching {
            val cm = getSystemService(CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    scheduleServiceNetworkRecovery()
                }

                override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                    if (networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) {
                        scheduleServiceNetworkRecovery()
                    }
                }
            }
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, callback)
            networkCallback = callback
        }.onFailure { err ->
            Log.w(TAG, "Unable to register foreground network recovery callback", err)
        }
    }

    private fun scheduleServiceNetworkRecovery() {
        networkRecoveryJob?.cancel()
        networkRecoveryJob = serviceScope.launch {
            try {
                delay(1_500L)
                nudgeFirestoreNetwork(applicationContext)
                lastBackgroundForceRebindElapsedMs = SystemClock.elapsedRealtime()
                VoxStageApplication.ensureNotificationMonitorAlive(
                    context = applicationContext,
                    forceRebind = true
                )
                VoxStageApplication.checkMissedNotificationsNow(applicationContext)
                PresenceCoordinator.evaluateAndSyncAsync(applicationContext, forceWrite = true)
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Throwable) {
                Log.w(TAG, "Foreground network recovery check failed", err)
            }
        }
    }

    override fun onTimeout(startId: Int) {
        shutdownAndStop()
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        shutdownAndStop()
    }

    private fun shutdownAndStop() {
        serviceStartPendingUntilElapsedMs = 0L
        isServiceForegroundActive = false
        isRunning = false
        unregisterNetworkRecoveryCallback()
        releaseLocks()
        runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
        runCatching {
            val nm = getSystemService(NOTIFICATION_SERVICE) as? NotificationManager
            nm?.cancel(NOTIFICATION_ID)
        }
        runCatching { stopSelf() }
    }

    private fun unregisterNetworkRecoveryCallback() {
        networkRecoveryJob?.cancel()
        networkRecoveryJob = null
        val callback = networkCallback ?: return
        networkCallback = null
        runCatching {
            val cm = getSystemService(CONNECTIVITY_SERVICE) as? ConnectivityManager
            cm?.unregisterNetworkCallback(callback)
        }
    }

    private fun releaseLocks() {
        wakeLockRenewJob?.cancel()
        wakeLockRenewJob = null
        healthHeartbeatJob?.cancel()
        healthHeartbeatJob = null
        runCatching {
            partialWakeLock?.let { if (it.isHeld) it.release() }
        }
        partialWakeLock = null
        runCatching {
            wifiLock?.let { if (it.isHeld) it.release() }
        }
        wifiLock = null
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        runCatching {
            AppConnectionShutdownManager.disconnectAllOnAppClose(
                context = applicationContext,
                reason = "keep_alive_service_task_removed",
                waitForCloudCleanup = true
            )
        }
        shutdownAndStop()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        serviceStartPendingUntilElapsedMs = 0L
        isServiceForegroundActive = false
        isRunning = false
        unregisterNetworkRecoveryCallback()
        releaseLocks()
        runCatching { serviceScope.cancel() }
        super.onDestroy()
    }

    companion object {
        private const val TAG = "KeepAliveNotifService"
        private const val CHANNEL_ID = "vox_keep_alive_connection_v1"
        private const val NOTIFICATION_ID = 9301
        private const val WAKE_LOCK_TIMEOUT_MS = 20L * 60L * 1000L // 20 min bounded timeout
        private const val WAKE_LOCK_RENEW_INTERVAL_MS = 10L * 60L * 1000L // Renew every 10 min
        private const val HEARTBEAT_INTERVAL_MS = 60L * 1000L // Server-first check every 60s
        private const val BACKGROUND_REBIND_INTERVAL_MS = 8L * 60L * 1000L // Refresh stream before 10m NAT timeout

        const val ACTION_START = "com.example.notifications.ACTION_KEEP_ALIVE_START"
        const val ACTION_STOP = "com.example.notifications.ACTION_KEEP_ALIVE_STOP"
        const val ACTION_PAUSE_KEEP_AWAKE = "com.example.notifications.ACTION_KEEP_ALIVE_PAUSE"

        @Volatile
        var isRunning: Boolean = false
            private set

        @Volatile
        var isServiceForegroundActive: Boolean = false
            private set

        @Volatile
        private var serviceStartPendingUntilElapsedMs: Long = 0L

        private val processExceptionHandler = CoroutineExceptionHandler { _, throwable ->
            Log.w(TAG, "Suppressed unhandled in-process keep-awake coroutine error", throwable)
        }
        private val processScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + processExceptionHandler)
        private var processPartialWakeLock: PowerManager.WakeLock? = null
        private var processWifiLock: WifiManager.WifiLock? = null
        private var processWakeLockRenewJob: Job? = null
        private var processHeartbeatJob: Job? = null
        private var processNetworkRecoveryJob: Job? = null
        private var processNetworkCallback: ConnectivityManager.NetworkCallback? = null

        private fun nudgeFirestoreNetwork(appContext: Context) {
            runCatching {
                val databaseId = appContext.getString(R.string.firestore_database_id)
                FirebaseFirestore.getInstance(databaseId).enableNetwork()
            }
        }

        fun ensureKeepAliveChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            runCatching {
                val nm = context.getSystemService(NOTIFICATION_SERVICE) as? NotificationManager ?: return
                val existing = nm.getNotificationChannel(CHANNEL_ID)
                if (existing == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        "Background Message Connection",
                        NotificationManager.IMPORTANCE_MIN
                    ).apply {
                        description = "Keeps VOX connected in the background so message and call notifications always arrive."
                        setShowBadge(false)
                        enableVibration(false)
                        enableLights(false)
                        setSound(null, null)
                        lockscreenVisibility = NotificationCompat.VISIBILITY_SECRET
                    }
                    nm.createNotificationChannel(channel)
                }
            }
        }

        private val syncInProgress = java.util.concurrent.atomic.AtomicBoolean(false)

        /**
         * Starts or keeps running the `remoteMessaging` foreground service whenever the user is
         * signed in and "Keep App Awake" is enabled, so Android never freezes VOX after ~10 minutes
         * in the background. Falls back safely to in-process keep-awake + WorkManager if invoked
         * from a restricted background context on Android 12+.
         */
        fun syncWithPrefs(context: Context) {
            if (!syncInProgress.compareAndSet(false, true)) return
            try {
                val appContext = context.applicationContext
                val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
                val keepAwakeOn = DirectMessageNotificationPrefs.isKeepCpuAwakeEnabled(appContext)
                if (uid.isNullOrBlank() || !keepAwakeOn) {
                    stop(appContext)
                    return
                }

                ensureKeepAliveChannel(appContext)
                runCatching {
                    VoxStageApplication.ensureNotificationMonitorAlive(appContext, forceRebind = false)
                    DirectMessageSyncWorker.schedule(appContext)
                    PresenceCoordinator.registerProcessReceiver(appContext)
                    PresenceCoordinator.ensureHeartbeatLoop(appContext)
                }

                if (isServiceForegroundActive) {
                    return
                }

                val nowElapsed = SystemClock.elapsedRealtime()
                if (nowElapsed < serviceStartPendingUntilElapsedMs) {
                    return
                }

                val isInForeground = VoxStageNotificationState.isAppInForeground
                val canStartService = isInForeground

                if (canStartService) {
                    serviceStartPendingUntilElapsedMs = nowElapsed + 3_000L
                    val started = runCatching {
                        val intent = Intent(appContext, KeepAliveNotificationService::class.java).apply {
                            action = ACTION_START
                        }
                        // Always use regular startService() while foregrounded so onStartCommand()
                        // can promote to foreground without risking ForegroundServiceDidNotStartInTimeException
                        // if Android 12-16 or an OEM refuses FGS promotion.
                        appContext.startService(intent)
                        true
                    }.onFailure { err ->
                        serviceStartPendingUntilElapsedMs = 0L
                        Log.w(TAG, "Foreground keep-alive start deferred; using fallback loop until foregrounded", err)
                    }.getOrDefault(false)
                    if (started) {
                        isRunning = true
                        return
                    }
                }

                // Fallback while backgrounded or restricted: keep in-process loops + WorkManager active
                // until the app next enters foreground and promotes KeepAliveNotificationService.
                startFallbackProcessLoops(appContext)
            } catch (t: Throwable) {
                Log.w(TAG, "KeepAliveNotificationService syncWithPrefs handled safely", t)
            } finally {
                syncInProgress.set(false)
            }
        }

        private fun startFallbackProcessLoops(appContext: Context) {
            val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
            if (uid.isNullOrBlank() || !DirectMessageNotificationPrefs.isKeepCpuAwakeEnabled(appContext)) return
            if (!isRunning) {
                isRunning = true
            }
            acquireOrRenewProcessLocks(appContext)
            startProcessWakeLockRenewalLoop(appContext)
            registerProcessNetworkRecoveryCallback(appContext)
            startProcessHeartbeatLoop(appContext)
        }

        private fun stopFallbackProcessLoopsOnly(appContext: Context) {
            processWakeLockRenewJob?.cancel()
            processWakeLockRenewJob = null
            processHeartbeatJob?.cancel()
            processHeartbeatJob = null
            processNetworkRecoveryJob?.cancel()
            processNetworkRecoveryJob = null
            val callback = processNetworkCallback
            processNetworkCallback = null
            if (callback != null) {
                runCatching {
                    val cm = appContext.getSystemService(CONNECTIVITY_SERVICE) as? ConnectivityManager
                    cm?.unregisterNetworkCallback(callback)
                }
            }
            runCatching {
                processPartialWakeLock?.let { if (it.isHeld) it.release() }
            }
            processPartialWakeLock = null
            runCatching {
                processWifiLock?.let { if (it.isHeld) it.release() }
            }
            processWifiLock = null
        }

        fun stop(context: Context) {
            serviceStartPendingUntilElapsedMs = 0L
            val appContext = context.applicationContext
            stopFallbackProcessLoopsOnly(appContext)
            runCatching {
                val nm = appContext.getSystemService(NOTIFICATION_SERVICE) as? NotificationManager
                nm?.cancel(NOTIFICATION_ID)
                appContext.stopService(Intent(appContext, KeepAliveNotificationService::class.java))
            }.onFailure { err ->
                Log.w(TAG, "Unable to stop KeepAliveNotificationService", err)
            }
            isServiceForegroundActive = false
            isRunning = false
        }

        @SuppressLint("WakelockTimeout")
        private fun acquireOrRenewProcessLocks(appContext: Context) {
            runCatching {
                val pm = appContext.getSystemService(POWER_SERVICE) as? PowerManager
                if (pm != null) {
                    val lock = processPartialWakeLock ?: pm.newWakeLock(
                        PowerManager.PARTIAL_WAKE_LOCK,
                        "VOX:KeepAliveCpuLock"
                    ).apply {
                        setReferenceCounted(false)
                        processPartialWakeLock = this
                    }
                    lock.acquire(WAKE_LOCK_TIMEOUT_MS)
                }
            }.onFailure { err ->
                Log.w(TAG, "Unable to acquire fallback keep-awake CPU wake lock", err)
            }

            runCatching {
                val wm = appContext.getSystemService(WIFI_SERVICE) as? WifiManager
                if (wm != null) {
                    val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                    } else {
                        @Suppress("DEPRECATION")
                        WifiManager.WIFI_MODE_FULL_HIGH_PERF
                    }
                    val lock = processWifiLock ?: wm.createWifiLock(mode, "VOX:KeepAliveWifiLock").apply {
                        setReferenceCounted(false)
                        processWifiLock = this
                    }
                    if (!lock.isHeld) {
                        lock.acquire()
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "Unable to acquire fallback keep-awake Wi-Fi lock", err)
            }
        }

        private fun startProcessWakeLockRenewalLoop(appContext: Context) {
            if (processWakeLockRenewJob?.isActive == true) return
            processWakeLockRenewJob = processScope.launch {
                while (isActive && !isServiceForegroundActive) {
                    delay(WAKE_LOCK_RENEW_INTERVAL_MS)
                    try {
                        val signedIn = !runCatching { Firebase.auth.currentUser?.uid }.getOrNull().isNullOrBlank()
                        if (!signedIn || !DirectMessageNotificationPrefs.isKeepCpuAwakeEnabled(appContext)) {
                            stop(appContext)
                            break
                        }
                        if (isServiceForegroundActive) break
                        acquireOrRenewProcessLocks(appContext)
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (err: Throwable) {
                        Log.w(TAG, "Fallback wake lock renewal tick failed", err)
                    }
                }
            }
        }

        private fun startProcessHeartbeatLoop(appContext: Context) {
            if (processHeartbeatJob?.isActive == true) return
            processHeartbeatJob = processScope.launch {
                while (isActive && !isServiceForegroundActive) {
                    delay(HEARTBEAT_INTERVAL_MS)
                    try {
                        val signedIn = !runCatching { Firebase.auth.currentUser?.uid }.getOrNull().isNullOrBlank()
                        if (!signedIn || !DirectMessageNotificationPrefs.isKeepCpuAwakeEnabled(appContext)) {
                            stop(appContext)
                            break
                        }
                        if (isServiceForegroundActive) break
                        nudgeFirestoreNetwork(appContext)
                        VoxStageApplication.ensureNotificationMonitorAlive(appContext, forceRebind = false)
                        VoxStageApplication.checkMissedNotificationsNow(appContext)
                        PresenceCoordinator.evaluateAndSyncAsync(appContext)
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (err: Throwable) {
                        Log.w(TAG, "Fallback notification heartbeat tick failed", err)
                    }
                }
            }
        }

        private fun registerProcessNetworkRecoveryCallback(appContext: Context) {
            if (processNetworkCallback != null) return
            runCatching {
                val cm = appContext.getSystemService(CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
                val callback = object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        if (isServiceForegroundActive) return
                        processNetworkRecoveryJob?.cancel()
                        processNetworkRecoveryJob = processScope.launch {
                            try {
                                delay(1_500L)
                                nudgeFirestoreNetwork(appContext)
                                VoxStageApplication.ensureNotificationMonitorAlive(
                                    context = appContext,
                                    forceRebind = true
                                )
                                VoxStageApplication.checkMissedNotificationsNow(appContext)
                                PresenceCoordinator.evaluateAndSyncAsync(appContext, forceWrite = true)
                            } catch (ce: CancellationException) {
                                throw ce
                            } catch (err: Throwable) {
                                Log.w(TAG, "Fallback network recovery check failed", err)
                            }
                        }
                    }
                }
                val request = NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build()
                cm.registerNetworkCallback(request, callback)
                processNetworkCallback = callback
            }.onFailure { err ->
                Log.w(TAG, "Unable to register fallback network recovery callback", err)
            }
        }
    }
}
