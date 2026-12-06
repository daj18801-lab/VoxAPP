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
 * Lightweight, Google Play-compliant `remoteMessaging` foreground service that prevents Android
 * Doze / App Standby from putting VOX's real-time notification listeners to sleep while the user
 * is signed in and has "Keep App Awake" enabled (default ON).
 *
 * - Holds a bounded, periodically renewed [PowerManager.PARTIAL_WAKE_LOCK] + [WifiManager.WifiLock]
 *   so Firestore listeners keep receiving instant DMs, voice-call rings, group alerts, and friend alerts.
 * - Watches network transitions via [ConnectivityManager.NetworkCallback] and immediately refreshes
 *   listeners + checks for missed unread messages whenever connectivity recovers.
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
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setContentTitle("VOX · Connected")
            .setContentText("Keeping instant messages & alerts awake")
            .setContentIntent(openPendingIntent)
            .addAction(0, "Allow Sleep", pausePendingIntent)
            .build()
    }

    private fun enterForegroundCompat(notification: android.app.Notification) {
        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_REMOTE_MESSAGING
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, serviceType)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) {
            // Never attempt to restart a foreground service with a null intent from background
            shutdownAndStop()
            return START_NOT_STICKY
        }

        when (intent.action) {
            ACTION_STOP -> {
                shutdownAndStop()
                return START_NOT_STICKY
            }

            ACTION_PAUSE_KEEP_AWAKE -> {
                DirectMessageNotificationPrefs.setKeepCpuAwakeEnabled(this, false)
                shutdownAndStop()
                return START_NOT_STICKY
            }
        }

        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        val keepAwakeOn = DirectMessageNotificationPrefs.isKeepCpuAwakeEnabled(this)
        if (uid.isNullOrBlank() || !keepAwakeOn) {
            // If launched via startForegroundService(), satisfy Android's startForeground()
            // contract briefly before stopping to prevent ForegroundServiceDidNotStartInTimeException.
            if (!isRunning && intent.action == ACTION_START) {
                runCatching { enterForegroundCompat(buildKeepAliveNotification()) }
            }
            shutdownAndStop()
            return START_NOT_STICKY
        }

        try {
            enterForegroundCompat(buildKeepAliveNotification())
            isRunning = true
        } catch (err: Throwable) {
            Log.w(TAG, "Unable to enter remoteMessaging foreground service", err)
            isRunning = false
            runCatching { stopSelf() }
            return START_NOT_STICKY
        }

        // Ensure real-time notification monitor + WorkManager fallback + background presence are active
        runCatching {
            VoxStageApplication.ensureNotificationMonitorAlive(applicationContext, forceRebind = false)
            DirectMessageSyncWorker.schedule(applicationContext)
            PresenceCoordinator.registerProcessReceiver(applicationContext)
            PresenceCoordinator.ensureHeartbeatLoop(applicationContext)
            PresenceCoordinator.evaluateAndSyncAsync(applicationContext)
        }.onFailure { err ->
            Log.w(TAG, "Non-fatal startup hook error in KeepAliveNotificationService", err)
        }

        acquireOrRenewLocks()
        startWakeLockRenewalLoop()
        registerNetworkRecoveryCallback()
        startNotificationHeartbeatLoop()

        return START_NOT_STICKY
    }

    override fun onTimeout(startId: Int) {
        Log.w(TAG, "KeepAliveNotificationService hit system FGS timeout (startId=$startId); stopping cleanly")
        shutdownAndStop()
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        Log.w(TAG, "KeepAliveNotificationService hit system FGS timeout (startId=$startId, type=$fgsType); stopping cleanly")
        shutdownAndStop()
    }

    private fun startWakeLockRenewalLoop() {
        if (wakeLockRenewJob?.isActive == true) return
        wakeLockRenewJob = serviceScope.launch {
            while (isActive) {
                delay(WAKE_LOCK_RENEW_INTERVAL_MS)
                try {
                    val signedIn = !runCatching { Firebase.auth.currentUser?.uid }.getOrNull().isNullOrBlank()
                    if (!signedIn || !DirectMessageNotificationPrefs.isKeepCpuAwakeEnabled(this@KeepAliveNotificationService)) {
                        shutdownAndStop()
                        break
                    }
                    acquireOrRenewLocks()
                } catch (ce: CancellationException) {
                    throw ce
                } catch (err: Throwable) {
                    Log.w(TAG, "Wake lock renewal tick failed", err)
                }
            }
        }
    }

    private fun startNotificationHeartbeatLoop() {
        if (healthHeartbeatJob?.isActive == true) return
        healthHeartbeatJob = serviceScope.launch {
            while (isActive) {
                delay(HEARTBEAT_INTERVAL_MS)
                try {
                    val signedIn = !runCatching { Firebase.auth.currentUser?.uid }.getOrNull().isNullOrBlank()
                    if (!signedIn || !DirectMessageNotificationPrefs.isKeepCpuAwakeEnabled(this@KeepAliveNotificationService)) {
                        shutdownAndStop()
                        break
                    }
                    VoxStageApplication.ensureNotificationMonitorAlive(applicationContext, forceRebind = false)
                    VoxStageApplication.checkMissedNotificationsNow(applicationContext)
                    PresenceCoordinator.evaluateAndSyncAsync(applicationContext)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (err: Throwable) {
                    Log.w(TAG, "Notification heartbeat tick failed", err)
                }
            }
        }
    }

    private fun registerNetworkRecoveryCallback() {
        if (networkCallback != null) return
        runCatching {
            val cm = getSystemService(CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    networkRecoveryJob?.cancel()
                    networkRecoveryJob = serviceScope.launch {
                        try {
                            // Debounce interface switches before re-verifying listeners
                            delay(2_000L)
                            VoxStageApplication.ensureNotificationMonitorAlive(
                                context = applicationContext,
                                forceRebind = true
                            )
                            VoxStageApplication.checkMissedNotificationsNow(applicationContext)
                            PresenceCoordinator.evaluateAndSyncAsync(applicationContext, forceWrite = true)
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (err: Throwable) {
                            Log.w(TAG, "Network recovery check failed", err)
                        }
                    }
                }
            }
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, callback)
            networkCallback = callback
        }.onFailure { err ->
            Log.w(TAG, "Unable to register network recovery callback", err)
        }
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

    @SuppressLint("WakelockTimeout")
    private fun acquireOrRenewLocks() {
        runCatching {
            val pm = getSystemService(POWER_SERVICE) as? PowerManager
            if (pm != null) {
                val lock = partialWakeLock ?: pm.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "VOX:KeepAliveCpuLock"
                ).apply {
                    setReferenceCounted(false)
                    partialWakeLock = this
                }
                lock.acquire(WAKE_LOCK_TIMEOUT_MS)
            }
        }.onFailure { err ->
            Log.w(TAG, "Unable to acquire keep-alive CPU wake lock", err)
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
                val lock = wifiLock ?: wm.createWifiLock(mode, "VOX:KeepAliveWifiLock").apply {
                    setReferenceCounted(false)
                    wifiLock = this
                }
                if (!lock.isHeld) {
                    lock.acquire()
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "Unable to acquire keep-alive Wi-Fi lock", err)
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

    private fun shutdownAndStop() {
        unregisterNetworkRecoveryCallback()
        releaseLocks()
        isRunning = false
        runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
        stopSelf()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // When the user explicitly swipes VOX away from Recents, cleanly disconnect everything
        AppConnectionShutdownManager.disconnectAllOnAppClose(
            context = applicationContext,
            reason = "keep_alive_service_task_removed",
            waitForCloudCleanup = true
        )
        shutdownAndStop()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        unregisterNetworkRecoveryCallback()
        releaseLocks()
        serviceScope.cancel()
        isRunning = false
        super.onDestroy()
    }

    companion object {
        private const val TAG = "KeepAliveNotifService"
        private const val CHANNEL_ID = "vox_keep_alive_connection_v1"
        private const val NOTIFICATION_ID = 9301
        private const val WAKE_LOCK_TIMEOUT_MS = 25L * 60L * 1000L // 25 min bounded timeout
        private const val WAKE_LOCK_RENEW_INTERVAL_MS = 15L * 60L * 1000L // Renew every 15 min
        private const val HEARTBEAT_INTERVAL_MS = 90L * 1000L // Check notification & presence health every 90s

        const val ACTION_START = "com.example.notifications.ACTION_KEEP_ALIVE_START"
        const val ACTION_STOP = "com.example.notifications.ACTION_KEEP_ALIVE_STOP"
        const val ACTION_PAUSE_KEEP_AWAKE = "com.example.notifications.ACTION_KEEP_ALIVE_PAUSE"

        @Volatile
        var isRunning: Boolean = false
            private set

        fun ensureKeepAliveChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val nm = context.getSystemService(NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "VOX Connection Shield",
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                description = "Keeps VOX awake in the background so incoming messages and alerts arrive without delay"
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
                enableLights(false)
            }
            nm.createNotificationChannel(channel)
        }

        /**
         * Starts or stops the keep-alive foreground service based on sign-in status and the user's
         * "Keep App Awake" preference (enabled by default). Safe to call repeatedly.
         */
        fun syncWithPrefs(context: Context) {
            val appContext = context.applicationContext
            val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
            val keepAwakeOn = DirectMessageNotificationPrefs.isKeepCpuAwakeEnabled(appContext)
            if (uid.isNullOrBlank() || !keepAwakeOn) {
                stop(appContext)
                return
            }
            if (isRunning) return
            // On Android 12+, only start a foreground service while the app is in foreground
            // to guarantee zero ForegroundServiceStartNotAllowedException crashes.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !VoxStageNotificationState.isAppInForeground) {
                return
            }
            runCatching {
                val intent = Intent(appContext, KeepAliveNotificationService::class.java).apply {
                    action = ACTION_START
                }
                ContextCompat.startForegroundService(appContext, intent)
            }.onFailure { err ->
                Log.w(TAG, "Unable to start KeepAliveNotificationService", err)
            }
        }

        fun stop(context: Context) {
            if (!isRunning) return
            val appContext = context.applicationContext
            runCatching {
                appContext.stopService(Intent(appContext, KeepAliveNotificationService::class.java))
            }.onFailure { err ->
                Log.w(TAG, "Unable to stop KeepAliveNotificationService", err)
            }
            isRunning = false
        }
    }
}
