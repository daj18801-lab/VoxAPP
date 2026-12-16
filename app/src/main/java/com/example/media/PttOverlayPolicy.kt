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
        // In the background, the system floating PTT bubble is strictly opt-in via the
        // "Floating PTT Bubble in Background" setting (default OFF).
        if (isAppInBackground) {
            return isBackgroundFloatingBubbleEnabled && !threadId.isNullOrBlank()
        }
        if (isVolumeDownPttEnabled || !isFloatingPttEnabled) {
            return false
        }
        return threadId.isNullOrBlank() || floatingButtonDockedThreadId != threadId
    }

    /**
     * Strict visibility gate for the SYSTEM_ALERT_WINDOW floating PTT bubble.
     * Shows ONLY when ALL three conditions hold:
     * A. "Floating PTT Bubble in Background" opt-in setting is enabled (default OFF),
     * B. Settings.canDrawOverlays(context) is true, AND
     * C. A live PTT session is currently active while VOX is in the background (not foreground,
     *    not lock screen, not listen-only, and not dismissed for this background cycle).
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
        return isBackgroundFloatingBubbleEnabled &&
            canDrawOverlays &&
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
     * Arms whenever a live PTT session is active with Volume Down PTT enabled and VOX is either
     * in the background or the screen is off / keyguard-locked (unless LockScreenPttActivity is
     * actively open and handling dispatchKeyEvent directly, or a volume-adjust panel is open).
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
        isSystemKeyboardOpen: Boolean = false
    ): Boolean {
        if (!isVolumeDownPttEnabled || !isPttSessionLive || isBlockedByMode || isVolumeAdjustActive || !isPttMode) {
            return false
        }
        if (isSystemKeyboardOpen) return false
        if (isLockScreenOpen) return false
        return isAppInBackground || isKeyguardOrScreenLocked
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
