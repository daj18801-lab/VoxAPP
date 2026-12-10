package com.example

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.test.core.app.ApplicationProvider
import com.example.data.DirectThread
import com.example.notifications.BackgroundNotificationBootReceiver
import com.example.notifications.DirectMessageNotificationHelper
import com.example.notifications.DirectMessageNotificationPrefs
import com.example.notifications.KeepAliveNotificationService
import com.example.notifications.VoxStageNotificationState
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackgroundNotificationsKeepAliveTest {

    private lateinit var app: Application
    private lateinit var context: Context

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        context = app
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        VoxStageNotificationState.isAppInForeground = false
        VoxStageNotificationState.isLockScreenOpen = false
        VoxStageNotificationState.activeDmThreadId = null
        DirectMessageNotificationPrefs.setDmNotificationsEnabled(context, true)
        DirectMessageNotificationPrefs.setLockScreenDndEnabled(context, false)
    }

    @Test
    fun `keep alive channel is created silently with min importance`() {
        KeepAliveNotificationService.ensureKeepAliveChannel(context)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = nm.getNotificationChannel("vox_keep_alive_connection_v1")
        assertNotNull("Expected silent keep-alive notification channel to be created", channel)
        assertEquals(NotificationManager.IMPORTANCE_MIN, channel!!.importance)
        assertFalse(channel.canShowBadge())
        assertFalse(channel.shouldVibrate())
        assertEquals(NotificationCompat.VISIBILITY_SECRET, channel.lockscreenVisibility)
    }

    @Test
    fun `boot receiver handles boot completed and package replaced safely`() {
        val receiver = BackgroundNotificationBootReceiver()

        receiver.onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))
        receiver.onReceive(context, Intent(Intent.ACTION_MY_PACKAGE_REPLACED))
        receiver.onReceive(context, Intent("com.example.UNRELATED_ACTION"))
        receiver.onReceive(context, null)
    }

    @Test
    fun `background incoming DM posts notification once and deduplicates repeats`() {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNm = Shadows.shadowOf(nm)
        nm.cancelAll()

        val currentUid = "user_receiver_1"
        val thread = DirectThread(
            id = "thread_bg_test_1",
            participantIds = listOf("user_sender_2", currentUid),
            userAId = "user_sender_2",
            userAName = "Alex",
            userBId = currentUid,
            userBName = "Me",
            lastMessageText = "Hey, are you still there?",
            lastMessageSenderId = "user_sender_2",
            unreadByUserIds = listOf(currentUid),
            updatedAt = Timestamp.now()
        )

        DirectMessageNotificationHelper.notifyPrivateMessageIfNew(
            context = context,
            thread = thread,
            currentUserId = currentUid
        )

        val firstCount = shadowNm.allNotifications.size
        assertTrue("Expected background DM notification to be posted", firstCount >= 1)

        // Calling again for the exact same message (e.g. from 60s server heartbeat or WorkManager)
        // must deduplicate and not spam a second alert.
        DirectMessageNotificationHelper.notifyPrivateMessageIfNew(
            context = context,
            thread = thread,
            currentUserId = currentUid
        )

        assertEquals(firstCount, shadowNm.allNotifications.size)
    }
}
