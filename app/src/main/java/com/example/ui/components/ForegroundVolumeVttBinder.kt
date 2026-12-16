package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.example.media.LivePttSessionManager

/**
 * Registers the currently viewed window (such as a Chat Room) as a hardware Volume Down
 * Voice Note target whenever no live PTT/voice call session is active and no DM has been
 * pinned for Volume Down Voice Notes.
 */
@Composable
fun RegisterVolumeDownVoiceNoteWindowTarget(
    targetKey: String,
    enabled: Boolean,
    voiceNoteLabel: String = "",
    onSendVoiceNote: ((com.example.media.RecordedVoiceNote) -> Unit)? = null
) {
    val context = LocalContext.current
    val latestEnabled by rememberUpdatedState(enabled)
    val latestVoiceNoteLabel by rememberUpdatedState(voiceNoteLabel)
    val latestOnSendVoiceNote by rememberUpdatedState(onSendVoiceNote)

    DisposableEffect(targetKey, context) {
        if (onSendVoiceNote != null) {
            LivePttSessionManager.registerForegroundPttTarget(
                LivePttSessionManager.ForegroundPttTarget(
                    id = targetKey,
                    canTransmit = {
                        latestEnabled &&
                            LivePttSessionManager.isVolumeDownPttEnabled.value &&
                            !LivePttSessionManager.isAnyPttVoiceOrVideoSessionLive() &&
                            LivePttSessionManager.volumeDownVoiceNoteTargetThreadId.value.isNullOrBlank()
                    },
                    onSetTransmitting = { /* Standard PTT / Voice Notes handled directly */ },
                    voiceNoteLabel = latestVoiceNoteLabel,
                    onSendVoiceNote = { recorded -> latestOnSendVoiceNote?.invoke(recorded) }
                )
            )
        }
        onDispose {
            LivePttSessionManager.clearForegroundPttTarget(targetKey)
        }
    }
}
