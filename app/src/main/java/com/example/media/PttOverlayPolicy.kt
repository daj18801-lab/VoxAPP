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
        isLockScreenOpen: Boolean
    ): Boolean {
        if (isVolumeDownPttEnabled || isListenOnlyMode || !isFloatingPttEnabled || isLockScreenOpen) {
            return false
        }
        return threadId.isNullOrBlank() || floatingButtonDockedThreadId != threadId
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
