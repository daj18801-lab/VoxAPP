package com.example

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.util.Log
import com.example.notifications.DirectMessageNotificationHelper
import com.example.notifications.DirectMessageNotificationMonitor
import com.example.notifications.PresenceCoordinator
import com.example.notifications.VoxStageNotificationState
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth

import android.content.Context
import com.example.notifications.KeepAliveNotificationService

class VoxStageApplication : Application() {

    private var startedActivityCount = 0
    private var dmNotificationMonitor: DirectMessageNotificationMonitor? = null
    private var isMonitorStarted = false

    override fun onCreate() {
        super.onCreate()
        instance = this

        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        } catch (e: Exception) {
            Log.e("VoxStageApp", "Firebase init failed", e)
        }

        try {
            DirectMessageNotificationHelper.ensureChannel(this)
            KeepAliveNotificationService.ensureKeepAliveChannel(this)
            PresenceCoordinator.registerProcessReceiver(this)
            com.example.media.LivePttSessionManager.registerProcessLockScreenReceiver(this)
        } catch (e: Exception) {
            Log.e("VoxStageApp", "Notification channel setup failed", e)
        }

        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

            override fun onActivityStarted(activity: Activity) {
                runCatching {
                    if (activity !is com.example.media.LockScreenPttActivity) {
                        startedActivityCount += 1
                        VoxStageNotificationState.isAppInForeground = startedActivityCount > 0
                        PresenceCoordinator.onAppOpenedOrForegrounded(this@VoxStageApplication)
                    } else {
                        PresenceCoordinator.onScreenOrLockscreenOpened(
                            context = this@VoxStageApplication,
                            openedExplicitly = false
                        )
                    }
                    startDmMonitorIfSignedIn()
                }.onFailure { err ->
                    Log.w("VoxStageApp", "onActivityStarted startup hook handled safely", err)
                }
            }

            override fun onActivityResumed(activity: Activity) {
                runCatching {
                    if (activity !is com.example.media.LockScreenPttActivity) {
                        VoxStageNotificationState.isAppInForeground = true
                        PresenceCoordinator.onAppOpenedOrForegrounded(this@VoxStageApplication)
                    } else {
                        PresenceCoordinator.onScreenOrLockscreenOpened(
                            context = this@VoxStageApplication,
                            openedExplicitly = false
                        )
                    }
                    startDmMonitorIfSignedIn()
                }.onFailure { err ->
                    Log.w("VoxStageApp", "onActivityResumed hook handled safely", err)
                }
            }

            override fun onActivityPaused(activity: Activity) {
                runCatching {
                    if (activity !is com.example.media.LockScreenPttActivity) {
                        // Ensure the remoteMessaging foreground service is started while still in a
                        // foreground-eligible window so Android does not freeze message listeners
                        // ~10 minutes after backgrounding.
                        startDmMonitorIfSignedIn()
                    }
                }.onFailure { err ->
                    Log.w("VoxStageApp", "onActivityPaused keep-alive sync handled safely", err)
                }
            }

            override fun onActivityStopped(activity: Activity) {
                runCatching {
                    if (activity !is com.example.media.LockScreenPttActivity) {
                        startedActivityCount = (startedActivityCount - 1).coerceAtLeast(0)
                        VoxStageNotificationState.isAppInForeground = startedActivityCount > 0
                        PresenceCoordinator.evaluateAndSyncAsync(this@VoxStageApplication)
                    }
                }.onFailure { err ->
                    Log.w("VoxStageApp", "onActivityStopped sync handled safely", err)
                }
            }

            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
    }

    private fun startDmMonitorIfSignedIn(forceRebind: Boolean = false) {
        try {
            val uid = FirebaseAuth.getInstance().currentUser?.uid
            if (!uid.isNullOrBlank()) {
                val monitor = dmNotificationMonitor ?: DirectMessageNotificationMonitor(this).also {
                    dmNotificationMonitor = it
                }
                if (!isMonitorStarted) {
                    monitor.start()
                    isMonitorStarted = true
                } else {
                    monitor.ensureBoundAndHealthy(forceRebind = forceRebind)
                }
                KeepAliveNotificationService.syncWithPrefs(this)
            } else {
                KeepAliveNotificationService.stop(this)
            }
        } catch (e: Exception) {
            Log.e("VoxStageApp", "Deferred DM monitor start failed", e)
        }
    }

    companion object {
        @Volatile
        private var instance: VoxStageApplication? = null

        fun ensureNotificationMonitorAlive(context: Context, forceRebind: Boolean = false) {
            val app = instance ?: (context.applicationContext as? VoxStageApplication) ?: return
            app.startDmMonitorIfSignedIn(forceRebind = forceRebind)
        }

        fun checkMissedNotificationsNow(context: Context) {
            val app = instance ?: (context.applicationContext as? VoxStageApplication) ?: return
            app.dmNotificationMonitor?.checkMissedNotificationsNow()
        }
    }
}
