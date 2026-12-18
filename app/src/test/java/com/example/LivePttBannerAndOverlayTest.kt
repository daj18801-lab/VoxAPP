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
    fun backgroundLivePtt_showsFloatingBubbleWheneverActiveInBackground() {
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
                isBackgroundFloatingBubbleEnabled = false
            )
        )
        assertTrue(
            PttOverlayPolicy.shouldShowFloatingCircleButton(
                threadId = "dm_123",
                isVolumeDownPttEnabled = false,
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
    fun systemBackgroundFloatingBubble_showsInBackgroundWhenOverlayPermittedAndHidesInForegroundOrWhenEnded() {
        // Rule 3: Active PTT in background + overlay granted -> show (even if legacy opt-in flag is false)
        assertTrue(
            PttOverlayPolicy.shouldShowSystemBackgroundFloatingPttBubble(
                isBackgroundFloatingBubbleEnabled = false,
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
        // Overlay permission denied -> safely hide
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
        // Rule 4: VOX returned to foreground -> hide immediately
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
        // Guardrail: PTT session ended -> hide immediately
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
    fun rule1_foregroundViewingActiveDm_controlsInlineAndFloatingButtons() {
        // Volume Key Down PTT NOT selected: show bottom inline DM PTT button, hide floating button.
        assertTrue(
            PttOverlayPolicy.shouldShowBottomInlineDmPttButton(
                isMyPttEnabled = true,
                canMyAccountUsePtt = true,
                isVolumeDownPttEnabled = false
            )
        )
        assertFalse(
            PttOverlayPolicy.shouldShowInAppFloatingPttButton(
                threadId = "dm_123",
                currentViewedDmThreadId = "dm_123",
                isVolumeDownPttEnabled = false,
                isConnectedOrConnecting = true,
                isListenOnlyMode = false,
                isLockScreenOpen = false,
                isAppInBackground = false
            )
        )
        // Volume Key Down PTT IS selected: hide bottom inline & floating button (Volume Down stays active).
        assertFalse(
            PttOverlayPolicy.shouldShowBottomInlineDmPttButton(
                isMyPttEnabled = true,
                canMyAccountUsePtt = true,
                isVolumeDownPttEnabled = true
            )
        )
        assertFalse(
            PttOverlayPolicy.shouldShowInAppFloatingPttButton(
                threadId = "dm_123",
                currentViewedDmThreadId = "dm_123",
                isVolumeDownPttEnabled = true,
                isConnectedOrConnecting = true,
                isListenOnlyMode = false,
                isLockScreenOpen = false,
                isAppInBackground = false
            )
        )
    }

    @Test
    fun rule2And4_foregroundNotViewingActiveDm_showsInAppFloatingOnlyWhenVolumeDownNotSelected() {
        // On Chats / Discovery / Profile (currentViewedDmThreadId = null) with Volume Down OFF -> show
        assertTrue(
            PttOverlayPolicy.shouldShowInAppFloatingPttButton(
                threadId = "dm_123",
                currentViewedDmThreadId = null,
                isVolumeDownPttEnabled = false,
                isConnectedOrConnecting = true,
                isListenOnlyMode = false,
                isLockScreenOpen = false,
                isAppInBackground = false
            )
        )
        // Viewing a different DM with Volume Down OFF -> show
        assertTrue(
            PttOverlayPolicy.shouldShowInAppFloatingPttButton(
                threadId = "dm_123",
                currentViewedDmThreadId = "dm_999",
                isVolumeDownPttEnabled = false,
                isConnectedOrConnecting = true,
                isListenOnlyMode = false,
                isLockScreenOpen = false,
                isAppInBackground = false
            )
        )
        // Rule 4: Returning to app with Volume Down ON -> hide floating button even on another tab
        assertFalse(
            PttOverlayPolicy.shouldShowInAppFloatingPttButton(
                threadId = "dm_123",
                currentViewedDmThreadId = null,
                isVolumeDownPttEnabled = true,
                isConnectedOrConnecting = true,
                isListenOnlyMode = false,
                isLockScreenOpen = false,
                isAppInBackground = false
            )
        )
        // Session ended -> hide floating button
        assertFalse(
            PttOverlayPolicy.shouldShowInAppFloatingPttButton(
                threadId = "dm_123",
                currentViewedDmThreadId = null,
                isVolumeDownPttEnabled = false,
                isConnectedOrConnecting = false,
                isListenOnlyMode = false,
                isLockScreenOpen = false,
                isAppInBackground = false
            )
        )
    }

    @Test
    fun rule3_backgroundUnlocked_disablesBackgroundVolumeDownInterception() {
        // Home screen / another app: Volume Down must behave normally (never intercepted).
        assertFalse(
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
        // When LockScreenPttActivity is actively open and the screen is ON, its dispatchKeyEvent handles Volume Down directly.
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
                isSystemKeyboardOpen = false,
                isScreenOff = false
            )
        )
        // When the screen is OFF, no Activity receives dispatchKeyEvent—even if LockScreenPttActivity
        // was pre-launched—so the service's Volume Down monitor MUST remain armed.
        assertTrue(
            PttOverlayPolicy.shouldAllowBackgroundVolumeDownCapture(
                isVolumeDownPttEnabled = true,
                isPttSessionLive = true,
                isBlockedByMode = false,
                isVolumeAdjustActive = false,
                isPttMode = true,
                isAppInBackground = false,
                isLockScreenOpen = true,
                isKeyguardOrScreenLocked = true,
                isSystemKeyboardOpen = false,
                isScreenOff = true
            )
        )
    }
}
