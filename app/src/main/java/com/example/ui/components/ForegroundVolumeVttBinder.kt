package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardVoice
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.media.LivePttSessionManager
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.SafetyEmerald

/**
 * Registers the currently viewed window (such as a Chat Room or Post/Reel Comments dialog)
 * as the hardware Volume Key Down Voice-to-Text target whenever no live PTT/voice call session
 * is active and no DM has been pinned to receive all Volume Down presses.
 */
@Composable
fun RegisterVolumeDownVttWindowTarget(
    targetKey: String,
    enabled: Boolean,
    onTranscriptReady: (String) -> Unit,
    voiceNoteLabel: String = "",
    onSendVoiceNote: ((com.example.media.RecordedVoiceNote) -> Unit)? = null
) {
    val context = LocalContext.current
    val latestEnabled by rememberUpdatedState(enabled)
    val latestOnTranscriptReady by rememberUpdatedState(onTranscriptReady)
    val latestVoiceNoteLabel by rememberUpdatedState(voiceNoteLabel)
    val latestOnSendVoiceNote by rememberUpdatedState(onSendVoiceNote)

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted &&
            latestEnabled &&
            !LivePttSessionManager.isAnyPttOrVoiceCallLive() &&
            LivePttSessionManager.volumeDownVttTargetThreadId.value.isNullOrBlank()
        ) {
            LivePttSessionManager.startCustomForegroundVtt(
                context = context,
                targetKey = targetKey,
                onTextCaptured = { text -> latestOnTranscriptReady(text) }
            )
        }
    }

    val isVolumeDownEnabled by LivePttSessionManager.isVolumeDownPttEnabled.collectAsStateWithLifecycle()
    LaunchedEffect(targetKey, enabled, isVolumeDownEnabled) {
        if (enabled &&
            isVolumeDownEnabled &&
            !LivePttSessionManager.isAnyPttVoiceOrVideoSessionLive()
        ) {
            LivePttSessionManager.warmUpPttSpeechRecognizer(context)
        }
    }

    DisposableEffect(targetKey, context) {
        var pressDownAtMs = 0L
        var stoppedOnDown = false
        LivePttSessionManager.registerForegroundPttTarget(
            LivePttSessionManager.ForegroundPttTarget(
                id = targetKey,
                canTransmit = {
                    latestEnabled &&
                        LivePttSessionManager.isVolumeDownPttEnabled.value &&
                        !LivePttSessionManager.isAnyPttVoiceOrVideoSessionLive() &&
                        LivePttSessionManager.volumeDownVttTargetThreadId.value.isNullOrBlank() &&
                        LivePttSessionManager.volumeDownVoiceNoteTargetThreadId.value.isNullOrBlank()
                },
                onSetTransmitting = { pressed ->
                    if (pressed) {
                        val isListeningHere = LivePttSessionManager.isTransmitting.value &&
                            LivePttSessionManager.isVoiceToTextOnlyTransmitting.value &&
                            LivePttSessionManager.vttTargetThreadId.value == targetKey
                        if (isListeningHere) {
                            stoppedOnDown = true
                            LivePttSessionManager.stopCustomForegroundVtt(
                                context = context,
                                targetKey = targetKey,
                                keepListeningIfNotReady = false
                            )
                        } else {
                            val hasMic = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasMic) {
                                stoppedOnDown = false
                                pressDownAtMs = SystemClock.elapsedRealtime()
                                LivePttSessionManager.startCustomForegroundVtt(
                                    context = context,
                                    targetKey = targetKey,
                                    onTextCaptured = { text -> latestOnTranscriptReady(text) }
                                )
                            } else {
                                stoppedOnDown = true
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    } else {
                        if (stoppedOnDown) {
                            stoppedOnDown = false
                        } else if (LivePttSessionManager.isVoiceToTextOnlyTransmitting.value &&
                            LivePttSessionManager.vttTargetThreadId.value == targetKey
                        ) {
                            val heldMs = SystemClock.elapsedRealtime() - pressDownAtMs
                            if (heldMs >= 400L) {
                                LivePttSessionManager.stopCustomForegroundVtt(
                                    context = context,
                                    targetKey = targetKey,
                                    keepListeningIfNotReady = true
                                )
                            }
                        }
                    }
                },
                voiceNoteLabel = latestVoiceNoteLabel,
                onSendVoiceNote = if (onSendVoiceNote != null) {
                    { recorded -> latestOnSendVoiceNote?.invoke(recorded) }
                } else null
            )
        )
        onDispose {
            if (LivePttSessionManager.vttTargetThreadId.value == targetKey) {
                LivePttSessionManager.cancelPttSpeechCapture()
            }
            LivePttSessionManager.clearForegroundPttTarget(targetKey)
        }
    }
}

/**
 * Compact inline listening bar displayed directly above a Room chat or Post/Reel comment composer
 * while hardware Volume Key Down Voice-to-Text is actively capturing speech for that window.
 */
@Composable
fun InlineVolumeDownVttListeningBar(
    targetKey: String,
    destinationLabel: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val vttTargetId by LivePttSessionManager.vttTargetThreadId.collectAsStateWithLifecycle()
    val isTransmitting by LivePttSessionManager.isTransmitting.collectAsStateWithLifecycle()
    val isVttOnly by LivePttSessionManager.isVoiceToTextOnlyTransmitting.collectAsStateWithLifecycle()
    val isFinalizing by LivePttSessionManager.isVttFinalizing.collectAsStateWithLifecycle()
    val isSpeechReady by LivePttSessionManager.isSpeechRecognizerReady.collectAsStateWithLifecycle()
    val liveTranscript by LivePttSessionManager.livePttTranscript.collectAsStateWithLifecycle()

    val isForThisWindow = vttTargetId == targetKey
    val isListening = isForThisWindow && isTransmitting && isVttOnly
    val isFinalizingHere = isForThisWindow && isFinalizing

    AnimatedVisibility(
        visible = isListening || isFinalizingHere,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SafetyEmerald.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, SafetyEmerald.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("inline_vol_vtt_bar_$targetKey")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(SafetyEmerald.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardVoice,
                        contentDescription = "Listening for $destinationLabel",
                        tint = SafetyEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = when {
                            isFinalizingHere -> "Sending to $destinationLabel..."
                            isSpeechReady -> "Listening for $destinationLabel"
                            else -> "Starting mic for $destinationLabel..."
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = SafetyEmerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            liveTranscript.isNotBlank() -> liveTranscript
                            isFinalizingHere -> "Finalizing speech..."
                            else -> "Speak now · Tap Send or Vol- to send"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isListening) {
                    IconButton(
                        onClick = {
                            LivePttSessionManager.stopCustomForegroundVtt(
                                context = context,
                                targetKey = targetKey,
                                keepListeningIfNotReady = false
                            )
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("inline_vol_vtt_send_$targetKey")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(SafetyEmerald),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Send,
                                contentDescription = "Send voice-to-text now",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = { LivePttSessionManager.cancelPttSpeechCapture() },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("inline_vol_vtt_cancel_$targetKey")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cancel voice-to-text",
                            tint = LiveCoral,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
