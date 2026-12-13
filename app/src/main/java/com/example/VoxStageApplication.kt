package com.example

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import android.util.Log
import com.google.firebase.FirebaseApp

/**
 * Diagnostic VoxStageApplication that bypasses non-essential startup singletons
 * (PresenceCoordinator, LivePttSessionManager, DirectMessageNotificationHelper,
 * KeepAliveNotificationService, and CrashDiagnosticsStore) during onCreate()
 * so we can confirm whether one of them is causing the launch crash.
 */
class VoxStageApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        instance = this

        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        } catch (t: Throwable) {
            Log.e("VoxStageApp", "FirebaseApp init failed during bypass test", t)
            val trace = Log.getStackTraceString(t)
            runCatching {
                getSharedPreferences("vox_boot_diag", Context.MODE_PRIVATE)
                    .edit()
                    .putString("last_trace", "VoxStageApplication.FirebaseApp failed:\n$trace")
                    .commit()
            }
        }

        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityStarted(activity: Activity) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
    }

    companion object {
        @Volatile
        private var instance: VoxStageApplication? = null

        fun ensureNotificationMonitorAlive(context: Context, forceRebind: Boolean = false) {
            Log.d("VoxStageApp", "Bypass mode: ensureNotificationMonitorAlive no-op")
        }

        fun checkMissedNotificationsNow(context: Context) {
            Log.d("VoxStageApp", "Bypass mode: checkMissedNotificationsNow no-op")
        }
    }
}
