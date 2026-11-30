package com.example.media

import android.app.Service
import android.content.Intent
import android.os.IBinder

/**
 * Lightweight non-foreground service started while VOX is open so Android reliably invokes
 * [onTaskRemoved] whenever the user swipes the app away from Recents — even if no foreground
 * call or PTT service is active (for example, while connected to a Chat Room).
 */
class AppTaskRemovalService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_NOT_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        AppConnectionShutdownManager.disconnectAllOnAppClose(
            context = applicationContext,
            reason = "app_task_removed",
            waitForCloudCleanup = true
        )
        stopSelf()
        super.onTaskRemoved(rootIntent)
    }
}
