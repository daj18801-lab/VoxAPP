package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.VoxStageApplication
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

/**
 * Restores background message notification monitoring and periodic WorkManager sync
 * after a device reboot or app update so the user continues receiving messages without
 * needing to manually relaunch VOX first.
 */
class BackgroundNotificationBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }

        val appContext = context.applicationContext
        runCatching {
            val uid = Firebase.auth.currentUser?.uid
            if (uid.isNullOrBlank()) return
            DirectMessageNotificationHelper.ensureChannel(appContext)
            KeepAliveNotificationService.ensureKeepAliveChannel(appContext)
            DirectMessageSyncWorker.schedule(appContext)
            VoxStageApplication.ensureNotificationMonitorAlive(appContext, forceRebind = false)
            KeepAliveNotificationService.syncWithPrefs(appContext)
        }.onFailure { err ->
            Log.w(TAG, "Unable to restore background notification sync after $action", err)
        }
    }

    companion object {
        private const val TAG = "BgNotifBootReceiver"
    }
}
