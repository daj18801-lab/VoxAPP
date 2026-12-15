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
        isKeyguardOrScreenLocked: Boolean = false
    ): Boolean {
        if (isListenOnlyMode || isLockScreenOpen || isKeyguardOrScreenLocked) {
            return false
        }
        // When in an active PTT session and the app is placed in the background while unlocked,
        // automatically open the floating PTT button (even if Volume Down PTT is enabled or
        // Floating PTT was not manually toggled on) so hardware volume keys stay free to control volume.
        if (isAppInBackground && !threadId.isNullOrBlank()) {
            return true
        }
        if (isVolumeDownPttEnabled || !isFloatingPttEnabled) {
            return false
        }
        return threadId.isNullOrBlank() || floatingButtonDockedThreadId != threadId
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
