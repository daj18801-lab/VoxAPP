package com.example.media

/**
 * Pure visibility rules shared across MainActivity, LivePttSessionManager, and
 * PrivateCallForegroundService for the floating circular PTT button and the
 * background floating Live PTT banner.
 */
object PttOverlayPolicy {

    fun shouldShowFloatingCircleButton(
        threadId: String?,
        isVolumeDownPttEnabled: Boolean,
        isListenOnlyMode: Boolean,
        isFloatingPttEnabled: Boolean,
        floatingButtonDockedThreadId: String?,
        isLockScreenOpen: Boolean,
        isAppInBackground: Boolean = false,
        isKeyguardOrScreenLocked: Boolean = false,
        isBackgroundFloatingBubbleEnabled: Boolean = false
    ): Boolean {
        if (isListenOnlyMode || isLockScreenOpen || isKeyguardOrScreenLocked) {
            return false
        }
        // Rule 3: While the app is in the background during an active PTT session,
        // show the floating PTT button as a system overlay (gated by canDrawOverlays at render time).
        if (isAppInBackground) {
            return !threadId.isNullOrBlank()
        }
        if (isVolumeDownPttEnabled || !isFloatingPttEnabled) {
            return false
        }
        return threadId.isNullOrBlank() || floatingButtonDockedThreadId != threadId
    }

    /**
     * Rule 1, 2, & 4 visibility gate for the in-app Compose floating PTT button overlay:
     * - Foreground + Viewing Active DM: ALWAYS hidden.
     * - Foreground + NOT Viewing Active DM + Volume Down PTT NOT selected: SHOWN.
     * - Foreground + Volume Down PTT IS selected: HIDDEN (Volume Down handles PTT).
     * - Background / Lock screen / Listen-only / No active PTT session: HIDDEN.
     */
    fun shouldShowInAppFloatingPttButton(
        threadId: String?,
        currentViewedDmThreadId: String?,
        isVolumeDownPttEnabled: Boolean,
        isConnectedOrConnecting: Boolean,
        isListenOnlyMode: Boolean,
        isLockScreenOpen: Boolean,
        isAppInBackground: Boolean
    ): Boolean {
        if (threadId.isNullOrBlank() || !isConnectedOrConnecting) return false
        if (isListenOnlyMode || isLockScreenOpen || isAppInBackground) return false
        if (isVolumeDownPttEnabled) return false
        return currentViewedDmThreadId != threadId
    }

    /**
     * Rule 1 & 4 visibility gate for the bottom inline PTT button inside the active DM screen:
     * - Shown when viewing the active DM and Volume Key Down PTT is NOT selected.
     * - Hidden when Volume Key Down PTT IS selected (keep existing Volume Down behavior active).
     */
    fun shouldShowBottomInlineDmPttButton(
        isMyPttEnabled: Boolean,
        canMyAccountUsePtt: Boolean,
        isVolumeDownPttEnabled: Boolean
    ): Boolean {
        return isMyPttEnabled && canMyAccountUsePtt && !isVolumeDownPttEnabled
    }

    /**
     * Rule 3 & 4 visibility gate for the SYSTEM_ALERT_WINDOW floating PTT button overlay:
     * Shows whenever an active PTT session is running while the app is in the background
     * (Home screen / another app) and Settings.canDrawOverlays(context) is true, regardless
     * of whether Volume Key Down PTT is selected. Immediately hides on returning to foreground
     * or when the PTT session ends.
     */
    fun shouldShowSystemBackgroundFloatingPttBubble(
        isBackgroundFloatingBubbleEnabled: Boolean,
        canDrawOverlays: Boolean,
        isPttMode: Boolean,
        threadId: String?,
        isConnectedOrConnecting: Boolean,
        isListenOnlyMode: Boolean,
        isAppInBackground: Boolean,
        isLockScreenOpen: Boolean,
        isKeyguardOrScreenLocked: Boolean,
        isDismissedForCurrentBackgroundCycle: Boolean = false
    ): Boolean {
        return canDrawOverlays &&
            isPttMode &&
            !threadId.isNullOrBlank() &&
            isConnectedOrConnecting &&
            !isListenOnlyMode &&
            isAppInBackground &&
            !isLockScreenOpen &&
            !isKeyguardOrScreenLocked &&
            !isDismissedForCurrentBackgroundCycle
    }

    /**
     * Controls whether the foreground service's background Volume Down hardware interceptor
     * (MediaSessionCompat VolumeProviderCompat + stream guard) may arm.
     *
     * Rule 3: Disable KEYCODE_VOLUME_DOWN PTT interception while the app is in the background
     * (Home screen / another app) so the volume key behaves normally. Only allow capture when
     * the device is locked / screen-off (and LockScreenPttActivity is not handling it directly).
     */
    fun shouldAllowBackgroundVolumeDownCapture(
        isVolumeDownPttEnabled: Boolean,
        isPttSessionLive: Boolean,
        isBlockedByMode: Boolean,
        isVolumeAdjustActive: Boolean,
        isPttMode: Boolean,
        isAppInBackground: Boolean,
        isLockScreenOpen: Boolean,
        isKeyguardOrScreenLocked: Boolean,
        isSystemKeyboardOpen: Boolean = false,
        isScreenOff: Boolean = false
    ): Boolean {
        if (!isVolumeDownPttEnabled || !isPttSessionLive || isBlockedByMode || isVolumeAdjustActive || !isPttMode) {
            return false
        }
        if (isSystemKeyboardOpen) return false
        // While the screen is OFF, Android does not deliver dispatchKeyEvent to any Activity
        // (even if LockScreenPttActivity was pre-launched on ACTION_SCREEN_OFF). The foreground
        // service's MediaSessionCompat + stream monitor MUST remain armed so hardware Volume Down
        // works reliably with the screen off.
        if (isScreenOff) return true
        if (isLockScreenOpen) return false
        if (isAppInBackground && !isKeyguardOrScreenLocked) return false
        return isKeyguardOrScreenLocked
    }

    fun shouldShowBackgroundLivePttBanner(
        isPttMode: Boolean,
        threadId: String?,
        isConnectedOrConnecting: Boolean,
        isAppInBackground: Boolean,
        isLockScreenOpen: Boolean,
        isKeyguardOrScreenLocked: Boolean,
        canDrawOverlays: Boolean
    ): Boolean {
        return isPttMode &&
            !threadId.isNullOrBlank() &&
            isConnectedOrConnecting &&
            isAppInBackground &&
            !isLockScreenOpen &&
            !isKeyguardOrScreenLocked &&
            canDrawOverlays
    }
}
