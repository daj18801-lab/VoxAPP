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
     * (MediaSession VolumeProvider, VOLUME_CHANGED_ACTION, standby stream monitor) may arm.
     *
     * When the app is in the background on an unlocked screen, background Volume Down PTT is
     * disabled so hardware Volume Up/Down adjust device volume normally while the floating PTT
     * button handles Push-to-Talk. On the lockscreen / screen-off (when LockScreenPttActivity
     * itself is not actively handling dispatchKeyEvent), Volume Down PTT remains enabled.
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
