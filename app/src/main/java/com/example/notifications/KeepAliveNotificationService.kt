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
        // Never keep a persistent "VOX · Connected" foreground notification in the shade.
        // If Android launched this service via startForegroundService(), satisfy the contract
        // briefly only if needed and immediately tear down.
        if (intent?.action == ACTION_PAUSE_KEEP_AWAKE) {
            DirectMessageNotificationPrefs.setKeepCpuAwakeEnabled(this, false)
            stop(applicationContext)
        }
        shutdownAndStop()
        return START_NOT_STICKY
    }

    override fun onTimeout(startId: Int) {
        shutdownAndStop()
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        shutdownAndStop()
    }

    private fun shutdownAndStop() {
        unregisterNetworkRecoveryCallback()
        releaseLocks()
        runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
        runCatching {
            val nm = getSystemService(NOTIFICATION_SERVICE) as? NotificationManager
            nm?.cancel(NOTIFICATION_ID)
        }
        stopSelf()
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

        fun ensureKeepAliveChannel(context: Context) {
            // Cancel any leftover "VOX · Connected" notification from older sessions without
            // posting a new persistent notification.
            runCatching {
                val nm = context.getSystemService(NOTIFICATION_SERVICE) as? NotificationManager
                nm?.cancel(NOTIFICATION_ID)
            }
        }

        /**
         * Runs lightweight in-process keep-awake, network recovery, and notification health loops
         * without starting a persistent foreground notification ("VOX · Connected" stays hidden).
         */
        fun syncWithPrefs(context: Context) {
            val appContext = context.applicationContext
            // Ensure no legacy foreground service or "VOX · Connected" notification remains visible.
            runCatching {
                val nm = appContext.getSystemService(NOTIFICATION_SERVICE) as? NotificationManager
                nm?.cancel(NOTIFICATION_ID)
                appContext.stopService(Intent(appContext, KeepAliveNotificationService::class.java))
            }

            val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
            val keepAwakeOn = DirectMessageNotificationPrefs.isKeepCpuAwakeEnabled(appContext)
            if (uid.isNullOrBlank() || !keepAwakeOn) {
                stop(appContext)
                return
            }

            if (isRunning) {
                acquireOrRenewProcessLocks(appContext)
                return
            }

            isRunning = true
            runCatching {
                VoxStageApplication.ensureNotificationMonitorAlive(appContext, forceRebind = false)
                DirectMessageSyncWorker.schedule(appContext)
                PresenceCoordinator.registerProcessReceiver(appContext)
                PresenceCoordinator.ensureHeartbeatLoop(appContext)
                PresenceCoordinator.evaluateAndSyncAsync(appContext)
            }.onFailure { err ->
                Log.w(TAG, "Non-fatal startup hook error in silent keep-awake coordinator", err)
            }

            acquireOrRenewProcessLocks(appContext)
            startProcessWakeLockRenewalLoop(appContext)
            registerProcessNetworkRecoveryCallback(appContext)
            startProcessHeartbeatLoop(appContext)
        }

        fun stop(context: Context) {
            val appContext = context.applicationContext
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
            runCatching {
                val nm = appContext.getSystemService(NOTIFICATION_SERVICE) as? NotificationManager
                nm?.cancel(NOTIFICATION_ID)
                appContext.stopService(Intent(appContext, KeepAliveNotificationService::class.java))
            }.onFailure { err ->
                Log.w(TAG, "Unable to stop KeepAliveNotificationService", err)
            }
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
                Log.w(TAG, "Unable to acquire silent keep-awake CPU wake lock", err)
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
                Log.w(TAG, "Unable to acquire silent keep-awake Wi-Fi lock", err)
            }
        }

        private fun startProcessWakeLockRenewalLoop(appContext: Context) {
            if (processWakeLockRenewJob?.isActive == true) return
            processWakeLockRenewJob = processScope.launch {
                while (isActive) {
                    delay(WAKE_LOCK_RENEW_INTERVAL_MS)
                    try {
                        val signedIn = !runCatching { Firebase.auth.currentUser?.uid }.getOrNull().isNullOrBlank()
                        if (!signedIn || !DirectMessageNotificationPrefs.isKeepCpuAwakeEnabled(appContext)) {
                            stop(appContext)
                            break
                        }
                        acquireOrRenewProcessLocks(appContext)
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (err: Throwable) {
                        Log.w(TAG, "Silent wake lock renewal tick failed", err)
                    }
                }
            }
        }

        private fun startProcessHeartbeatLoop(appContext: Context) {
            if (processHeartbeatJob?.isActive == true) return
            processHeartbeatJob = processScope.launch {
                while (isActive) {
                    delay(HEARTBEAT_INTERVAL_MS)
                    try {
                        val signedIn = !runCatching { Firebase.auth.currentUser?.uid }.getOrNull().isNullOrBlank()
                        if (!signedIn || !DirectMessageNotificationPrefs.isKeepCpuAwakeEnabled(appContext)) {
                            stop(appContext)
                            break
                        }
                        VoxStageApplication.ensureNotificationMonitorAlive(appContext, forceRebind = false)
                        VoxStageApplication.checkMissedNotificationsNow(appContext)
                        PresenceCoordinator.evaluateAndSyncAsync(appContext)
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (err: Throwable) {
                        Log.w(TAG, "Silent notification heartbeat tick failed", err)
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
                        processNetworkRecoveryJob?.cancel()
                        processNetworkRecoveryJob = processScope.launch {
                            try {
                                delay(2_000L)
                                VoxStageApplication.ensureNotificationMonitorAlive(
                                    context = appContext,
                                    forceRebind = true
                                )
                                VoxStageApplication.checkMissedNotificationsNow(appContext)
                                PresenceCoordinator.evaluateAndSyncAsync(appContext, forceWrite = true)
                            } catch (ce: CancellationException) {
                                throw ce
                            } catch (err: Throwable) {
                                Log.w(TAG, "Silent network recovery check failed", err)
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
                Log.w(TAG, "Unable to register silent network recovery callback", err)
            }
        }
    }
}
