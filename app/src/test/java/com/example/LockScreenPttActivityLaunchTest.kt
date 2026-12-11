package com.example

import android.Manifest
import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.example.media.LockScreenPttActivity
import com.example.notifications.DirectMessageNotificationHelper
import com.example.notifications.DirectMessageNotificationPrefs
import com.example.notifications.LockScreenBackgroundPreset
import com.example.notifications.LockScreenLayoutOption
import com.example.notifications.LockScreenRecentDm
import com.example.ui.theme.AppThemeOption
import com.example.ui.theme.AppThemePreferences
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-xhdpi")
class LockScreenPttActivityLaunchTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private fun setupState(context: Context, grantMic: Boolean = true) {
        if (grantMic) {
            val app = ApplicationProvider.getApplicationContext<Application>()
            Shadows.shadowOf(app).grantPermissions(Manifest.permission.RECORD_AUDIO)
        }
        DirectMessageNotificationPrefs.setLockScreenLayoutsUnlocked(context, true)
        DirectMessageNotificationPrefs.setLockScreenCustomBgUnlocked(context, true)
        DirectMessageNotificationPrefs.setLockScreenRecentDmEnabled(context, true)
        DirectMessageNotificationPrefs.setLockScreenPttEnabled(context, true)
        DirectMessageNotificationPrefs.setVolumeDownPttEnabled(context, true)

        val sampleDm = LockScreenRecentDm(
            threadId = "dm_test_1",
            senderId = "peer_1",
            senderName = "AdminUser",
            threadTitle = "AdminUser",
            messageText = "Hey, testing the lock screen with a longer message to make sure scrolling and pager work properly!",
            timestampMillis = System.currentTimeMillis(),
            isGroup = false,
            voxOfficial = false,
            senderTier = "ADMIN",
            peerUserId = "peer_1"
        )
        DirectMessageNotificationHelper.updateRecentDmWithSentMessage(context, sampleDm)
    }

    @Test
    fun launchesPreviewAcrossAllLayoutsControlsAndActions() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        setupState(context, grantMic = true)

        // Create a valid small JPEG base64 for CUSTOM_PHOTO testing
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val baos = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 80, baos)
        val validBase64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        DirectMessageNotificationPrefs.setLockScreenBgPhotoBase64(context, validBase64)

        val presets = LockScreenBackgroundPreset.entries
        for (layout in LockScreenLayoutOption.entries) {
            DirectMessageNotificationPrefs.setLockScreenLayoutId(context, layout.id)
            DirectMessageNotificationPrefs.setLockScreenBgPresetId(
                context,
                presets[layout.ordinal % presets.size].id
            )
            AppThemePreferences.setTheme(context, AppThemeOption.entries[layout.ordinal % AppThemeOption.entries.size])

            val intent = LockScreenPttActivity.createPreviewIntent(context)
            ActivityScenario.launch<LockScreenPttActivity>(intent).use { scenario ->
                composeRule.waitForIdle()
                // Expand controls drawer
                composeRule.onNodeWithTag("lock_screen_controls_dropdown_toggle").performClick()
                composeRule.waitForIdle()
                // Tap phone / voice call button
                composeRule.onNodeWithTag("lock_screen_voice_call_icon_button").performClick()
                composeRule.waitForIdle()
                // Toggle recent DM visibility off and back on
                composeRule.onNodeWithTag("lock_screen_toggle_recent_dm").performClick()
                composeRule.waitForIdle()
                composeRule.onNodeWithTag("lock_screen_toggle_recent_dm").performClick()
                composeRule.waitForIdle()
                // Recreate activity to test config change safety
                scenario.recreate()
                composeRule.waitForIdle()
            }
        }
    }

    @Test
    fun launchesWithEmptyDmAndAllAppThemesAndCorruptPhoto() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        setupState(context, grantMic = false)
        DirectMessageNotificationPrefs.setLockScreenBgPresetId(context, LockScreenBackgroundPreset.CUSTOM_PHOTO.id)
        DirectMessageNotificationPrefs.setLockScreenBgPhotoBase64(context, "!!!not_valid_base64!!!")

        for (layout in LockScreenLayoutOption.entries) {
            DirectMessageNotificationPrefs.setLockScreenLayoutId(context, layout.id)
            val intent = LockScreenPttActivity.createPreviewIntent(context)
            ActivityScenario.launch<LockScreenPttActivity>(intent).use {
                composeRule.waitForIdle()
            }
        }

        DirectMessageNotificationPrefs.setLockScreenBgPresetId(context, LockScreenBackgroundPreset.MATCH_APP_THEME.id)
        for (theme in AppThemeOption.entries) {
            AppThemePreferences.setTheme(context, theme)
            val intent = LockScreenPttActivity.createPreviewIntent(context)
            ActivityScenario.launch<LockScreenPttActivity>(intent).use {
                composeRule.waitForIdle()
            }
        }
    }

    @Test
    fun backgroundingDuringLockScreenOrWithoutMicDoesNotStartForegroundService() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        setupState(app, grantMic = false)
        val shadowApp = Shadows.shadowOf(app)
        shadowApp.clearStartedServices()

        val previewIntent = LockScreenPttActivity.createPreviewIntent(app)
        org.junit.Assert.assertTrue(
            (previewIntent.flags and android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP) != 0
        )
        org.junit.Assert.assertTrue(
            (previewIntent.flags and android.content.Intent.FLAG_ACTIVITY_NEW_TASK) != 0
        )

        // Simulate MainActivity backgrounding while LockScreenPttActivity is open (even with mic granted)
        shadowApp.grantPermissions(Manifest.permission.RECORD_AUDIO)
        com.example.media.LivePttSessionManager.setLockScreenOpen(app, true)
        com.example.media.LivePttSessionManager.onAppBackgrounded(app)
        org.junit.Assert.assertNull(
            "Should not start PrivateCallForegroundService while lock screen is already open",
            shadowApp.nextStartedService
        )

        // Simulate backgrounding without mic permission
        com.example.media.LivePttSessionManager.setLockScreenOpen(app, false)
        shadowApp.denyPermissions(Manifest.permission.RECORD_AUDIO)
        com.example.media.PrivateCallForegroundService.startPtt(
            context = app,
            threadId = "dm_test_1",
            peerName = "AdminUser",
            isTransmitting = false,
            showFloatingOverlay = false
        )
        org.junit.Assert.assertNull(
            "Should not start microphone foreground service on API 36 without RECORD_AUDIO",
            shadowApp.nextStartedService
        )
    }

    @Test
    fun lockingButtonsStillShowsRecentDmBlock() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        setupState(context, grantMic = true)
        DirectMessageNotificationPrefs.setLockScreenLayoutId(context, LockScreenLayoutOption.CLASSIC_WALKIE.id)

        val intent = LockScreenPttActivity.createPreviewIntent(context)
        ActivityScenario.launch<LockScreenPttActivity>(intent).use {
            composeRule.waitForIdle()
            // Initial state: Recent DM block is displayed
            composeRule.onNodeWithTag("lock_screen_recent_dm_card").assertIsDisplayed()

            // Tap 1 (Hide): Recent DM block hides
            composeRule.onNodeWithTag("lock_screen_toggle_recent_dm").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("lock_screen_recent_dm_hidden_banner").assertIsDisplayed()
            composeRule.onNodeWithTag("lock_screen_recent_dm_card").assertDoesNotExist()

            // Tap 2 (Lock): Buttons lock, AND Recent DM block is still shown with locked notice
            composeRule.onNodeWithTag("lock_screen_toggle_recent_dm").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("lock_screen_recent_dm_card").assertIsDisplayed()
            composeRule.onNodeWithTag("lock_screen_recent_dm_locked_badge").assertIsDisplayed()
            composeRule.onNodeWithTag("lock_screen_recent_dm_locked_notice").assertIsDisplayed()
            composeRule.onNodeWithTag("lock_screen_recent_dm_hidden_banner").assertDoesNotExist()
            composeRule.onNodeWithTag("lock_screen_ptt_close_button").assertIsNotEnabled()

            // Tap 3 (Unlock): Recent DM block remains displayed and interactive controls return
            composeRule.onNodeWithTag("lock_screen_toggle_recent_dm").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("lock_screen_recent_dm_card").assertIsDisplayed()
            composeRule.onNodeWithTag("lock_screen_recent_dm_locked_badge").assertDoesNotExist()
            composeRule.onNodeWithTag("lock_screen_dm_action_quick_reply").assertIsDisplayed()
        }
    }
}

