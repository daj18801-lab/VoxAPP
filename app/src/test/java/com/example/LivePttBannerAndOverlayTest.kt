package com.example

import com.example.media.PttOverlayPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LivePttBannerAndOverlayTest {

    @Test
    fun volumeDownPttEnabled_hidesFloatingCircleButton() {
        assertFalse(
            PttOverlayPolicy.shouldShowFloatingCircleButton(
                threadId = "dm_123",
                isVolumeDownPttEnabled = true,
                isListenOnlyMode = false,
                isFloatingPttEnabled = true,
                floatingButtonDockedThreadId = null,
                isLockScreenOpen = false
            )
        )
    }

    @Test
    fun volumeDownPttDisabled_allowsFloatingCircleButtonWhenEnabledAndUnlocked() {
        assertTrue(
            PttOverlayPolicy.shouldShowFloatingCircleButton(
                threadId = "dm_123",
                isVolumeDownPttEnabled = false,
                isListenOnlyMode = false,
                isFloatingPttEnabled = true,
                floatingButtonDockedThreadId = null,
                isLockScreenOpen = false
            )
        )
    }

    @Test
    fun lockScreenOpen_hidesFloatingCircleButton() {
        assertFalse(
            PttOverlayPolicy.shouldShowFloatingCircleButton(
                threadId = "dm_123",
                isVolumeDownPttEnabled = false,
                isListenOnlyMode = false,
                isFloatingPttEnabled = true,
                floatingButtonDockedThreadId = null,
                isLockScreenOpen = true
            )
        )
    }

    @Test
    fun backgroundLivePtt_showsBannerWhenNotOnLockscreen() {
        assertTrue(
            PttOverlayPolicy.shouldShowBackgroundLivePttBanner(
                isPttMode = true,
                threadId = "dm_123",
                isConnectedOrConnecting = true,
                isAppInBackground = true,
                isLockScreenOpen = false,
                isKeyguardOrScreenLocked = false,
                canDrawOverlays = true
            )
        )
    }

    @Test
    fun backgroundLivePtt_hidesBannerOnLockScreenOrKeyguard() {
        assertFalse(
            PttOverlayPolicy.shouldShowBackgroundLivePttBanner(
                isPttMode = true,
                threadId = "dm_123",
                isConnectedOrConnecting = true,
                isAppInBackground = true,
                isLockScreenOpen = true,
                isKeyguardOrScreenLocked = false,
                canDrawOverlays = true
            )
        )
        assertFalse(
            PttOverlayPolicy.shouldShowBackgroundLivePttBanner(
                isPttMode = true,
                threadId = "dm_123",
                isConnectedOrConnecting = true,
                isAppInBackground = true,
                isLockScreenOpen = false,
                isKeyguardOrScreenLocked = true,
                canDrawOverlays = true
            )
        )
    }

    @Test
    fun foregroundLivePtt_doesNotDuplicateSystemBackgroundBanner() {
        assertFalse(
            PttOverlayPolicy.shouldShowBackgroundLivePttBanner(
                isPttMode = true,
                threadId = "dm_123",
                isConnectedOrConnecting = true,
                isAppInBackground = false,
                isLockScreenOpen = false,
                isKeyguardOrScreenLocked = false,
                canDrawOverlays = true
            )
        )
    }

    @Test
    fun backgroundLivePtt_requiresOptInSettingToShowFloatingBubble() {
        assertFalse(
            PttOverlayPolicy.shouldShowFloatingCircleButton(
                threadId = "dm_123",
                isVolumeDownPttEnabled = true,
                isListenOnlyMode = false,
                isFloatingPttEnabled = false,
                floatingButtonDockedThreadId = "dm_123",
                isLockScreenOpen = false,
                isAppInBackground = true,
                isKeyguardOrScreenLocked = false,
                isBackgroundFloatingBubbleEnabled = false
            )
        )
        assertTrue(
            PttOverlayPolicy.shouldShowFloatingCircleButton(
                threadId = "dm_123",
                isVolumeDownPttEnabled = true,
                isListenOnlyMode = false,
                isFloatingPttEnabled = false,
                floatingButtonDockedThreadId = "dm_123",
                isLockScreenOpen = false,
                isAppInBackground = true,
                isKeyguardOrScreenLocked = false,
                isBackgroundFloatingBubbleEnabled = true
            )
        )
    }

    @Test
    fun systemBackgroundFloatingBubble_requiresAllThreeConditionsAndHidesInForegroundOrWhenEnded() {
        // All 3 conditions met: opt-in enabled, overlay granted, active PTT in background -> show
        assertTrue(
            PttOverlayPolicy.shouldShowSystemBackgroundFloatingPttBubble(
                isBackgroundFloatingBubbleEnabled = true,
                canDrawOverlays = true,
                isPttMode = true,
                threadId = "dm_123",
                isConnectedOrConnecting = true,
                isListenOnlyMode = false,
                isAppInBackground = true,
                isLockScreenOpen = false,
                isKeyguardOrScreenLocked = false,
                isDismissedForCurrentBackgroundCycle = false
            )
        )
        // Setting OFF -> hide
        assertFalse(
            PttOverlayPolicy.shouldShowSystemBackgroundFloatingPttBubble(
                isBackgroundFloatingBubbleEnabled = false,
                canDrawOverlays = true,
                isPttMode = true,
                threadId = "dm_123",
                isConnectedOrConnecting = true,
                isListenOnlyMode = false,
                isAppInBackground = true,
                isLockScreenOpen = false,
                isKeyguardOrScreenLocked = false
            )
        )
        // Overlay permission denied -> hide
        assertFalse(
            PttOverlayPolicy.shouldShowSystemBackgroundFloatingPttBubble(
                isBackgroundFloatingBubbleEnabled = true,
                canDrawOverlays = false,
                isPttMode = true,
                threadId = "dm_123",
                isConnectedOrConnecting = true,
                isListenOnlyMode = false,
                isAppInBackground = true,
                isLockScreenOpen = false,
                isKeyguardOrScreenLocked = false
            )
        )
        // VOX returned to foreground -> hide immediately
        assertFalse(
            PttOverlayPolicy.shouldShowSystemBackgroundFloatingPttBubble(
                isBackgroundFloatingBubbleEnabled = true,
                canDrawOverlays = true,
                isPttMode = true,
                threadId = "dm_123",
                isConnectedOrConnecting = true,
                isListenOnlyMode = false,
                isAppInBackground = false,
                isLockScreenOpen = false,
                isKeyguardOrScreenLocked = false
            )
        )
        // PTT session ended -> hide immediately
        assertFalse(
            PttOverlayPolicy.shouldShowSystemBackgroundFloatingPttBubble(
                isBackgroundFloatingBubbleEnabled = true,
                canDrawOverlays = true,
                isPttMode = true,
                threadId = "dm_123",
                isConnectedOrConnecting = false,
                isListenOnlyMode = false,
                isAppInBackground = true,
                isLockScreenOpen = false,
                isKeyguardOrScreenLocked = false
            )
        )
        // Dismissed via X for current session -> hide
        assertFalse(
            PttOverlayPolicy.shouldShowSystemBackgroundFloatingPttBubble(
                isBackgroundFloatingBubbleEnabled = true,
                canDrawOverlays = true,
                isPttMode = true,
                threadId = "dm_123",
                isConnectedOrConnecting = true,
                isListenOnlyMode = false,
                isAppInBackground = true,
                isLockScreenOpen = false,
                isKeyguardOrScreenLocked = false,
                isDismissedForCurrentBackgroundCycle = true
            )
        )
    }

    @Test
    fun backgroundLivePtt_hidesFloatingButtonOnLockscreenOrListenOnly() {
        assertFalse(
            PttOverlayPolicy.shouldShowFloatingCircleButton(
                threadId = "dm_123",
                isVolumeDownPttEnabled = true,
                isListenOnlyMode = false,
                isFloatingPttEnabled = true,
                floatingButtonDockedThreadId = null,
                isLockScreenOpen = false,
                isAppInBackground = true,
                isKeyguardOrScreenLocked = true,
                isBackgroundFloatingBubbleEnabled = true
            )
        )
        assertFalse(
            PttOverlayPolicy.shouldShowFloatingCircleButton(
                threadId = "dm_123",
                isVolumeDownPttEnabled = true,
                isListenOnlyMode = true,
                isFloatingPttEnabled = true,
                floatingButtonDockedThreadId = null,
                isLockScreenOpen = false,
                isAppInBackground = true,
                isKeyguardOrScreenLocked = false,
                isBackgroundFloatingBubbleEnabled = true
            )
        )
    }

    @Test
    fun backgroundUnlocked_allowsBackgroundVolumeDownCaptureWhenLivePttAndEnabled() {
        assertTrue(
            PttOverlayPolicy.shouldAllowBackgroundVolumeDownCapture(
                isVolumeDownPttEnabled = true,
                isPttSessionLive = true,
                isBlockedByMode = false,
                isVolumeAdjustActive = false,
                isPttMode = true,
                isAppInBackground = true,
                isLockScreenOpen = false,
                isKeyguardOrScreenLocked = false,
                isSystemKeyboardOpen = false
            )
        )
        // Must immediately release capture once PTT disconnects or Volume Down PTT is disabled.
        assertFalse(
            PttOverlayPolicy.shouldAllowBackgroundVolumeDownCapture(
                isVolumeDownPttEnabled = true,
                isPttSessionLive = false,
                isBlockedByMode = false,
                isVolumeAdjustActive = false,
                isPttMode = true,
                isAppInBackground = true,
                isLockScreenOpen = false,
                isKeyguardOrScreenLocked = false,
                isSystemKeyboardOpen = false
            )
        )
        assertFalse(
            PttOverlayPolicy.shouldAllowBackgroundVolumeDownCapture(
                isVolumeDownPttEnabled = false,
                isPttSessionLive = true,
                isBlockedByMode = false,
                isVolumeAdjustActive = false,
                isPttMode = true,
                isAppInBackground = true,
                isLockScreenOpen = false,
                isKeyguardOrScreenLocked = false,
                isSystemKeyboardOpen = false
            )
        )
    }

    @Test
    fun lockScreenOrScreenOff_allowsVolumeDownCaptureUnlessLockScreenActivityHandlesItDirectly() {
        assertTrue(
            PttOverlayPolicy.shouldAllowBackgroundVolumeDownCapture(
                isVolumeDownPttEnabled = true,
                isPttSessionLive = true,
                isBlockedByMode = false,
                isVolumeAdjustActive = false,
                isPttMode = true,
                isAppInBackground = true,
                isLockScreenOpen = false,
                isKeyguardOrScreenLocked = true,
                isSystemKeyboardOpen = false
            )
        )
        // When LockScreenPttActivity is actively open, its dispatchKeyEvent handles Volume Down directly.
        assertFalse(
            PttOverlayPolicy.shouldAllowBackgroundVolumeDownCapture(
                isVolumeDownPttEnabled = true,
                isPttSessionLive = true,
                isBlockedByMode = false,
                isVolumeAdjustActive = false,
                isPttMode = true,
                isAppInBackground = true,
                isLockScreenOpen = true,
                isKeyguardOrScreenLocked = true,
                isSystemKeyboardOpen = false
            )
        )
    }
}
