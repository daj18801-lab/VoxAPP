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
}
