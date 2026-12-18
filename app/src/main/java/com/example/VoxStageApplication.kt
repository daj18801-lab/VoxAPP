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
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.example.notifications.KeepAliveNotificationService

class VoxStageApplication : Application() {

    private val startedActivityIds = mutableSetOf<Int>()
    private val resumedActivityIds = mutableSetOf<Int>()
    private var dmNotificationMonitor: DirectMessageNotificationMonitor? = null
    private var isMonitorStarted = false
    private val monitorStartInProgress = java.util.concurrent.atomic.AtomicBoolean(false)

    private fun isMainAppUiActivity(activity: Activity): Boolean =
        activity !is com.example.media.LockScreenPttActivity &&
            activity !is com.example.media.IncomingVoiceCallActivity

    private fun syncForegroundFlag() {
        val isFg = startedActivityIds.isNotEmpty() || resumedActivityIds.isNotEmpty()
        VoxStageNotificationState.isAppInForeground = isFg
        if (isFg && com.example.media.PrivateCallForegroundService.isRunning) {
            runCatching {
                com.example.media.PrivateCallForegroundService.refreshOverlayVisibility(this)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        com.example.security.CrashDiagnosticsStore.install(this)

        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        } catch (t: Throwable) {
            Log.e("VoxStageApp", "Firebase init failed", t)
        }

        try {
            DirectMessageNotificationHelper.ensureChannel(this)
            KeepAliveNotificationService.ensureKeepAliveChannel(this)
            PresenceCoordinator.registerProcessReceiver(this)
            com.example.media.LivePttSessionManager.registerProcessLockScreenReceiver(this)
        } catch (t: Throwable) {
            Log.e("VoxStageApp", "Notification channel setup failed", t)
        }

        // Tie foreground/background detection cleanly to ProcessLifecycleOwner (onStart/onStop)
        // to avoid flicker during individual activity pauses or in-app activity transitions.
        runCatching {
            ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
                override fun onStart(owner: LifecycleOwner) {
                    runCatching {
                        val isOnlyLockScreenSurface = startedActivityIds.isEmpty() &&
                            (com.example.media.LivePttSessionManager.isLockScreenOpen.value ||
                                VoxStageNotificationState.isLockScreenOpen)
                        if (isOnlyLockScreenSurface) return@runCatching
                        VoxStageNotificationState.isAppInForeground = true
                        com.example.media.LivePttSessionManager.onAppForegrounded(this@VoxStageApplication)
                        if (com.example.media.PrivateCallForegroundService.isRunning) {
                            com.example.media.PrivateCallForegroundService.hideFloatingPttOverlay(this@VoxStageApplication)
                            com.example.media.PrivateCallForegroundService.refreshOverlayVisibility(this@VoxStageApplication)
                        }
                    }.onFailure { err ->
                        Log.w("VoxStageApp", "ProcessLifecycleOwner onStart hook handled safely", err)
                    }
                }

                override fun onStop(owner: LifecycleOwner) {
                    runCatching {
                        if (com.example.media.LivePttSessionManager.isLockScreenOpen.value ||
                            VoxStageNotificationState.isLockScreenOpen
                        ) {
                            return@runCatching
                        }
                        VoxStageNotificationState.isAppInForeground = false
                        VoxStageNotificationState.isMainActivityForeground = false
                        com.example.media.LivePttSessionManager.onAppBackgrounded(this@VoxStageApplication)
                    }.onFailure { err ->
                        Log.w("VoxStageApp", "ProcessLifecycleOwner onStop hook handled safely", err)
                    }
                }
            })
        }.onFailure { err ->
            Log.w("VoxStageApp", "ProcessLifecycleOwner observer registration failed safely", err)
        }

        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

            override fun onActivityStarted(activity: Activity) {
                runCatching {
                    if (isMainAppUiActivity(activity)) {
                        startedActivityIds.add(System.identityHashCode(activity))
                        syncForegroundFlag()
                        PresenceCoordinator.onAppOpenedOrForegrounded(this@VoxStageApplication)
                    } else if (activity is com.example.media.LockScreenPttActivity) {
                        PresenceCoordinator.onScreenOrLockscreenOpened(
                            context = this@VoxStageApplication,
                            openedExplicitly = false
                        )
                    }
                    // Start the DM monitor right away, and defer KeepAliveNotificationService
                    // promotion to onActivityResumed once the activity is fully interactive.
                    startDmMonitorIfSignedIn(syncKeepAlive = false)
                }.onFailure { err ->
                    Log.w("VoxStageApp", "onActivityStarted startup hook handled safely", err)
                }
            }

            override fun onActivityResumed(activity: Activity) {
                runCatching {
                    if (isMainAppUiActivity(activity)) {
                        val id = System.identityHashCode(activity)
                        startedActivityIds.add(id)
                        resumedActivityIds.add(id)
                        syncForegroundFlag()
                        PresenceCoordinator.onAppOpenedOrForegrounded(this@VoxStageApplication)
                    } else if (activity is com.example.media.LockScreenPttActivity) {
                        PresenceCoordinator.onScreenOrLockscreenOpened(
                            context = this@VoxStageApplication,
                            openedExplicitly = false
                        )
                    }
                    startDmMonitorIfSignedIn(syncKeepAlive = true)
                }.onFailure { err ->
                    Log.w("VoxStageApp", "onActivityResumed hook handled safely", err)
                }
            }

            override fun onActivityPaused(activity: Activity) {
                runCatching {
                    if (isMainAppUiActivity(activity)) {
                        resumedActivityIds.remove(System.identityHashCode(activity))
                        syncForegroundFlag()
                        // Keep the DM snapshot monitor healthy on pause without attempting to
                        // start a new foreground service while the activity is losing focus.
                        startDmMonitorIfSignedIn(syncKeepAlive = false)
                    }
                }.onFailure { err ->
                    Log.w("VoxStageApp", "onActivityPaused monitor check handled safely", err)
                }
            }

            override fun onActivityStopped(activity: Activity) {
                runCatching {
                    if (isMainAppUiActivity(activity)) {
                        val id = System.identityHashCode(activity)
                        startedActivityIds.remove(id)
                        resumedActivityIds.remove(id)
                        syncForegroundFlag()
                        PresenceCoordinator.evaluateAndSyncAsync(this@VoxStageApplication)
                    }
                }.onFailure { err ->
                    Log.w("VoxStageApp", "onActivityStopped sync handled safely", err)
                }
            }

            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

            override fun onActivityDestroyed(activity: Activity) {
                runCatching {
                    if (isMainAppUiActivity(activity)) {
                        val id = System.identityHashCode(activity)
                        startedActivityIds.remove(id)
                        resumedActivityIds.remove(id)
                        syncForegroundFlag()
                    }
                }
            }
        })
    }

    private fun startDmMonitorIfSignedIn(
        forceRebind: Boolean = false,
        syncKeepAlive: Boolean = true
    ) {
        if (!monitorStartInProgress.compareAndSet(false, true)) return
        try {
            val uid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
            if (!uid.isNullOrBlank()) {
                val monitor = dmNotificationMonitor ?: runCatching {
                    DirectMessageNotificationMonitor(this)
                }.onFailure { err ->
                    Log.e("VoxStageApp", "DirectMessageNotificationMonitor init failed", err)
                }.getOrNull()?.also {
                    dmNotificationMonitor = it
                }
                if (monitor != null) {
                    if (!isMonitorStarted) {
                        runCatching {
                            monitor.start()
                            isMonitorStarted = true
                        }.onFailure { err ->
                            Log.e("VoxStageApp", "DirectMessageNotificationMonitor start failed", err)
                        }
                    } else {
                        runCatching {
                            monitor.ensureBoundAndHealthy(forceRebind = forceRebind)
                        }.onFailure { err ->
                            Log.e("VoxStageApp", "DirectMessageNotificationMonitor rebind failed", err)
                        }
                    }
                }
                if (syncKeepAlive) {
                    runCatching { KeepAliveNotificationService.syncWithPrefs(this) }
                        .onFailure { err -> Log.e("VoxStageApp", "KeepAlive sync failed", err) }
                }
            } else if (syncKeepAlive) {
                runCatching { KeepAliveNotificationService.stop(this) }
                    .onFailure { err -> Log.e("VoxStageApp", "KeepAlive stop failed", err) }
            }
        } catch (t: Throwable) {
            Log.e("VoxStageApp", "Deferred DM monitor start failed", t)
        } finally {
            monitorStartInProgress.set(false)
        }
    }

    companion object {
        @Volatile
        private var instance: VoxStageApplication? = null

        fun ensureNotificationMonitorAlive(context: Context, forceRebind: Boolean = false) {
            val app = instance ?: (context.applicationContext as? VoxStageApplication) ?: return
            // Only bind/rebind the DM monitor; never recurse back into KeepAliveNotificationService.syncWithPrefs().
            app.startDmMonitorIfSignedIn(forceRebind = forceRebind, syncKeepAlive = false)
        }

        fun checkMissedNotificationsNow(context: Context) {
            val app = instance ?: (context.applicationContext as? VoxStageApplication) ?: return
            app.dmNotificationMonitor?.checkMissedNotificationsNow()
        }
    }
}
