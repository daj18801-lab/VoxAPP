package com.example

import android.app.Application
import android.content.Context
import android.util.Log

class VoxStageApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        instance = this
        Log.i("VoxStageApp", "Minimal diagnostic VoxStageApplication.onCreate()")
    }

    companion object {
        @Volatile
        private var instance: VoxStageApplication? = null

        fun ensureNotificationMonitorAlive(context: Context, forceRebind: Boolean = false) {
            Log.d("VoxStageApp", "Diagnostic no-op ensureNotificationMonitorAlive")
        }

        fun checkMissedNotificationsNow(context: Context) {
            Log.d("VoxStageApp", "Diagnostic no-op checkMissedNotificationsNow")
        }
    }
}
