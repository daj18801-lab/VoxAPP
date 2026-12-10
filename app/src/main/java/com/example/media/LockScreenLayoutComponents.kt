package com.example.media

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.StaffTier
import com.example.notifications.LockScreenBackgroundPreset
import com.example.notifications.LockScreenLayoutOption
import com.example.notifications.LockScreenRecentDm
import com.example.ui.components.StaffTierBadge
import com.example.ui.components.usernameColor

internal data class LockScreenStageUiState(
    val effectiveLayout: LockScreenLayoutOption,
    val selectedLayoutOption: LockScreenLayoutOption = effectiveLayout,
    val matchedAppLayoutLabel: String = "Floating Capsule",
    val selectedBgPreset: LockScreenBackgroundPreset = LockScreenBackgroundPreset.MATCH_APP_THEME,
    val matchedAppThemeLabel: String = "Classic Blue",
    val isCustomBgUnlocked: Boolean = false,
    val isLayoutsUnlocked: Boolean,
    val showRecentDm: Boolean,
    val isControlsLocked: Boolean = false,
    val isControlsExpanded: Boolean = false,
    val voiceReplyModeActive: Boolean,
    val hasLivePttConnection: Boolean,
    val isLocalPttVttOnlyMode: Boolean,
    val isConnected: Boolean,
    val isConnecting: Boolean,
    val isTransmitting: Boolean,
    val isDictating: Boolean,
    val isSendingReply: Boolean,
    val isVttFinalizing: Boolean,
    val isSpeechRecognizerReady: Boolean,
    val isLoudspeakerEnabled: Boolean,
    val isPttSilentMode: Boolean,
    val isBeepSilenced: Boolean,
    val isPttVoiceToTextEnabled: Boolean,
    val isDndEffectivelyOn: Boolean,
    val isVolumeDownPttEnabled: Boolean,
    val isVolumeAdjustMode: Boolean,
    val phoneVolumePercent: Int,
    val elapsedSec: Int,
    val maxSec: Int,
    val remainingBeeps: Int,
    val beepCooldownSec: Int,
    val remoteSpeakingName: String?,
    val effectivePttThreadId: String?,
    val effectivePeerName: String,
    val recentDm: LockScreenRecentDm?,
    val activeHeaderDm: LockScreenRecentDm?,
    val connectPttCandidate: Pair<String, String>?,
    val statusText: String,
    val activeCoreColor: Color,
    val liveColor: Color,
    val ringColor: Color,
    val pulseScale: Float,
    val replyFeedbackMessage: String?,
    val replyFeedbackIsError: Boolean,
    val livePttTranscript: String,
    val lastPttTranscriptFeedback: String?,
    val beepFeedbackText: String?,
    val beepFeedbackIsError: Boolean,
    val isVoiceCallActive: Boolean = false,
    val isVoiceCallRinging: Boolean = false,
    val isVoiceCallConnecting: Boolean = false,
    val activeVoiceCallThreadId: String? = null,
    val activeVoiceCallPeerName: String = "",
    val isRecordingVoiceNote: Boolean = false,
    val isSendingVoiceNote: Boolean = false,
    val voiceNoteElapsedSec: Int = 0,
    val isVolumeDownVoiceNoteEnabled: Boolean = false,
    val voiceNoteTargetName: String = ""
)

internal data class LockScreenStageActions(
    val onSelectLayout: (LockScreenLayoutOption) -> Unit,
    val onSelectBgPreset: (LockScreenBackgroundPreset) -> Unit = {},
    val onToggleShowRecentDm: () -> Unit,
    val onClose: () -> Unit,
    val onConnectPttLive: (String, String) -> Unit,
    val onDisconnectPttLive: () -> Unit,
    val onToggleVoiceCall: (String, String) -> Unit = { _, _ -> },
    val onSendBeep: () -> Unit,
    val onToggleVolumeAdjustMode: () -> Unit,
    val onStepPhoneVolume: (Int) -> Unit,
    val onSetPhoneVolumePercent: (Int) -> Unit,
    val onStartVoiceToTextReply: (LockScreenRecentDm) -> Unit,
    val onStopVoiceToTextReply: (Boolean) -> Unit,
    val onStartVoiceNote: () -> Unit = {},
    val onStopVoiceNote: () -> Unit = {},
    val onCancelVoiceNote: () -> Unit = {},
    val onShowReadOnlyNotice: () -> Unit,
    val onSetControlsExpanded: (Boolean) -> Unit = {}
)

@Composable
internal fun LockScreenPttTouchTarget(
    context: Context,
    state: LockScreenStageUiState,
    actions: LockScreenStageActions,
    shape: Shape,
    modifier: Modifier = Modifier,
    backgroundBrush: Brush,
    borderBrush: Brush,
    borderWidth: Dp = 2.dp,
    content: @Composable () -> Unit
) {
    val latestVoiceReplyMode by rememberUpdatedState(state.voiceReplyModeActive)
    val latestHasLivePtt by rememberUpdatedState(state.hasLivePttConnection)
    val latestRecentDm by rememberUpdatedState(state.recentDm)
    val latestIsDictating by rememberUpdatedState(state.isDictating)
    val latestIsLocalVttOnly by rememberUpdatedState(state.isLocalPttVttOnlyMode)
    val latestIsTransmitting by rememberUpdatedState(state.isTransmitting)
    val latestPttThreadId by rememberUpdatedState(state.effectivePttThreadId)
    val latestPeerName by rememberUpdatedState(state.effectivePeerName)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(shape)
            .background(backgroundBrush)
            .border(width = borderWidth, brush = borderBrush, shape = shape)
            .testTag("lock_screen_ptt_hold_button")
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    LivePttSessionManager.triggerPttHaptic(context)
                    val downAtMs = SystemClock.elapsedRealtime()
                    val targetDm = latestRecentDm
                    val targetPttTid = latestPttThreadId

                    if (latestVoiceReplyMode && targetDm != null) {
                        if (latestIsDictating) {
                            actions.onStopVoiceToTextReply(false)
                            awaitPttPointerRelease(down.id)
                        } else {
                            actions.onStartVoiceToTextReply(targetDm)
                            awaitPttPointerRelease(down.id)
                            val heldMs = SystemClock.elapsedRealtime() - downAtMs
                            if (heldMs >= 400L) {
                                actions.onStopVoiceToTextReply(true)
                            }
                        }
                    } else if (!latestHasLivePtt) {
                        if (targetDm?.voxOfficial == true) {
                            actions.onShowReadOnlyNotice()
                        }
                        awaitPttPointerRelease(down.id)
                    } else if (latestIsLocalVttOnly && !targetPttTid.isNullOrBlank()) {
                        val hasMic = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!hasMic) {
                            (context as? android.app.Activity)?.let { act ->
                                androidx.core.app.ActivityCompat.requestPermissions(
                                    act,
                                    arrayOf(Manifest.permission.RECORD_AUDIO),
                                    201
                                )
                            }
                            awaitPttPointerRelease(down.id)
                            return@awaitEachGesture
                        }
                        if (latestIsTransmitting) {
                            LivePttSessionManager.setTransmitting(
                                context = context,
                                transmitting = false,
                                threadId = targetPttTid,
                                peerName = latestPeerName,
                                forceVoiceToTextOnly = true,
                                keepListeningIfNotReady = false
                            )
                            awaitPttPointerRelease(down.id)
                        } else {
                            LivePttSessionManager.setTransmitting(
                                context = context,
                                transmitting = true,
                                threadId = targetPttTid,
                                peerName = latestPeerName,
                                forceVoiceToTextOnly = true
                            )
                            awaitPttPointerRelease(down.id)
                            val heldMs = SystemClock.elapsedRealtime() - downAtMs
                            if (heldMs >= 450L) {
                                LivePttSessionManager.setTransmitting(
                                    context = context,
                                    transmitting = false,
                                    threadId = targetPttTid,
                                    peerName = latestPeerName,
                                    forceVoiceToTextOnly = true,
                                    keepListeningIfNotReady = true
                                )
                            }
                        }
                    } else if (!targetPttTid.isNullOrBlank()) {
                        LivePttSessionManager.setTransmitting(
                            context = context,
                            transmitting = true,
                            threadId = targetPttTid,
                            peerName = latestPeerName
                        )
                        awaitPttPointerRelease(down.id)
                        LivePttSessionManager.setTransmitting(
                            context = context,
                            transmitting = false,
                            threadId = targetPttTid,
                            peerName = latestPeerName
                        )
                    } else {
                        awaitPttPointerRelease(down.id)
                    }
                }
            }
    ) {
        content()
    }
}

@Composable
internal fun LockScreenConnectPttIconButton(
    state: LockScreenStageUiState,
    actions: LockScreenStageActions,
    shape: Shape = CircleShape,
    idleContainerColor: Color = Color(0xFF10B981).copy(alpha = 0.18f),
    idleBorderColor: Color = Color(0xFF34D399).copy(alpha = 0.55f),
    modifier: Modifier = Modifier
) {
    val candidate = state.connectPttCandidate
    val switchedTarget = state.hasLivePttConnection &&
        candidate != null &&
        !state.effectivePttThreadId.isNullOrBlank() &&
        candidate.first != state.effectivePttThreadId
    val isConnectedToTarget = state.hasLivePttConnection && !switchedTarget
    val containerColor = when {
        isConnectedToTarget -> Color(0xFF10B981).copy(alpha = 0.28f)
        switchedTarget -> Color(0xFF0EA5E9).copy(alpha = 0.24f)
        else -> idleContainerColor
    }
    val borderColor = when {
        isConnectedToTarget -> Color(0xFF34D399).copy(alpha = 0.85f)
        switchedTarget -> Color(0xFF38BDF8).copy(alpha = 0.72f)
        else -> idleBorderColor
    }
    val tintColor = when {
        isConnectedToTarget -> Color(0xFF6EE7B7)
        switchedTarget -> Color(0xFF7DD3FC)
        else -> Color(0xFF34D399)
    }
    val description = when {
        state.isConnecting -> "Connecting PTT Live"
        isConnectedToTarget -> "Disconnect PTT Live"
        switchedTarget && candidate != null -> "Switch PTT Live to ${candidate.second}"
        candidate != null -> "Connect PTT Live with ${candidate.second}"
        else -> "Connect PTT Live"
    }

    Surface(
        onClick = {
            if (isConnectedToTarget) {
                actions.onDisconnectPttLive()
            } else {
                actions.onConnectPttLive(candidate?.first.orEmpty(), candidate?.second.orEmpty())
            }
        },
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .size(48.dp)
            .testTag("lock_screen_connect_ptt_icon_button")
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (state.isConnecting) {
                CircularProgressIndicator(
                    color = tintColor,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.RecordVoiceOver,
                    contentDescription = description,
                    tint = tintColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
internal fun LockScreenVoiceCallIconButton(
    state: LockScreenStageUiState,
    actions: LockScreenStageActions,
    shape: Shape = CircleShape,
    idleContainerColor: Color = Color(0xFF10B981).copy(alpha = 0.22f),
    idleBorderColor: Color = Color(0xFF34D399).copy(alpha = 0.65f),
    modifier: Modifier = Modifier
) {
    val candidate = state.connectPttCandidate
    val isInOrRingingCall = state.isVoiceCallActive || state.isVoiceCallRinging
    val containerColor = when {
        isInOrRingingCall -> Color(0xFFEF4444).copy(alpha = 0.28f)
        state.isVoiceCallConnecting -> Color(0xFF10B981).copy(alpha = 0.26f)
        else -> idleContainerColor
    }
    val borderColor = when {
        isInOrRingingCall -> Color(0xFFF87171).copy(alpha = 0.88f)
        state.isVoiceCallConnecting -> Color(0xFF34D399).copy(alpha = 0.80f)
        else -> idleBorderColor
    }
    val tintColor = when {
        isInOrRingingCall -> Color(0xFFFCA5A5)
        candidate != null -> Color(0xFF34D399)
        else -> Color.White.copy(alpha = 0.72f)
    }
    val description = when {
        state.isVoiceCallConnecting -> "Connecting voice call"
        state.isVoiceCallActive -> "End voice call with ${state.activeVoiceCallPeerName.ifBlank { "chat" }}"
        state.isVoiceCallRinging -> "Cancel ringing voice call"
        candidate != null -> "Voice call ${candidate.second}"
        else -> "Start voice call"
    }

    Surface(
        onClick = {
            actions.onToggleVoiceCall(candidate?.first.orEmpty(), candidate?.second.orEmpty())
        },
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .size(48.dp)
            .testTag("lock_screen_voice_call_icon_button")
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (state.isVoiceCallConnecting) {
                CircularProgressIndicator(
                    color = Color(0xFF6EE7B7),
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Icon(
                    imageVector = if (isInOrRingingCall) Icons.Filled.CallEnd else Icons.Filled.Call,
                    contentDescription = description,
                    tint = tintColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Easily accessible Voice Notes pill button rendered directly on the lock screen stage.
 * Supports both hold-to-record (hold >= 400ms & release to send) and quick tap-to-record
 * (tap to start, tap again to stop & send) with a live duration timer and 1-tap Cancel button.
 */
@Composable
internal fun LockScreenVoiceNoteActionPill(
    context: Context,
    state: LockScreenStageUiState,
    actions: LockScreenStageActions,
    modifier: Modifier = Modifier
) {
    val latestIsRecording by rememberUpdatedState(state.isRecordingVoiceNote)
    val latestIsSending by rememberUpdatedState(state.isSendingVoiceNote)
    val latestOnStart by rememberUpdatedState(actions.onStartVoiceNote)
    val latestOnStop by rememberUpdatedState(actions.onStopVoiceNote)

    val formattedTimer = remember(state.voiceNoteElapsedSec) {
        val m = state.voiceNoteElapsedSec / 60
        val s = state.voiceNoteElapsedSec % 60
        "$m:${s.toString().padStart(2, '0')}"
    }
    val containerColor = when {
        state.isRecordingVoiceNote -> Color(0xFFEF4444).copy(alpha = 0.34f)
        state.isSendingVoiceNote -> Color(0xFF10B981).copy(alpha = 0.28f)
        else -> Color(0xFFF97316).copy(alpha = 0.22f)
    }
    val borderColor = when {
        state.isRecordingVoiceNote -> Color(0xFFF87171).copy(alpha = 0.92f)
        state.isSendingVoiceNote -> Color(0xFF34D399).copy(alpha = 0.85f)
        else -> Color(0xFFFB923C).copy(alpha = 0.78f)
    }
    val iconTint = when {
        state.isRecordingVoiceNote -> Color(0xFFFCA5A5)
        state.isSendingVoiceNote -> Color(0xFF6EE7B7)
        else -> Color(0xFFFDBA74)
    }
    val targetShort = state.voiceNoteTargetName.trim().take(16)
    val pillText = when {
        state.isSendingVoiceNote -> "Sending Voice Note..."
        state.isRecordingVoiceNote -> "Recording $formattedTimer · Tap to Send"
        targetShort.isNotBlank() -> "Voice Note · $targetShort"
        else -> "Voice Notes"
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .height(48.dp)
                .clip(RoundedCornerShape(50))
                .background(containerColor)
                .border(1.25.dp, borderColor, RoundedCornerShape(50))
                .testTag("lock_screen_voice_note_button")
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        if (latestIsSending) {
                            awaitPttPointerRelease(down.id)
                            return@awaitEachGesture
                        }
                        LivePttSessionManager.triggerPttHaptic(context)
                        val downAtMs = SystemClock.elapsedRealtime()
                        if (latestIsRecording) {
                            latestOnStop()
                            awaitPttPointerRelease(down.id)
                        } else {
                            latestOnStart()
                            awaitPttPointerRelease(down.id)
                            val heldMs = SystemClock.elapsedRealtime() - downAtMs
                            if (heldMs >= 400L && latestIsRecording) {
                                latestOnStop()
                            }
                        }
                    }
                }
                .padding(horizontal = 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (state.isSendingVoiceNote) {
                    CircularProgressIndicator(
                        color = iconTint,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Icon(
                        imageVector = if (state.isRecordingVoiceNote) Icons.AutoMirrored.Filled.Send else Icons.Filled.Mic,
                        contentDescription = if (state.isRecordingVoiceNote) {
                            "Stop and send voice note"
                        } else {
                            "Hold or tap to record a voice note"
                        },
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = pillText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (state.isRecordingVoiceNote) {
            Surface(
                onClick = actions.onCancelVoiceNote,
                shape = CircleShape,
                color = Color(0xFFEF4444).copy(alpha = 0.28f),
                border = BorderStroke(1.dp, Color(0xFFF87171).copy(alpha = 0.80f)),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("lock_screen_voice_note_cancel_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Cancel voice note recording",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Compact 48dp Voice Notes icon button for lockscreen layout header bars.
 */
@Composable
internal fun LockScreenVoiceNoteIconButton(
    context: Context,
    state: LockScreenStageUiState,
    actions: LockScreenStageActions,
    shape: Shape = CircleShape,
    idleContainerColor: Color = Color(0xFFF97316).copy(alpha = 0.20f),
    idleBorderColor: Color = Color(0xFFFB923C).copy(alpha = 0.65f),
    modifier: Modifier = Modifier
) {
    val latestIsRecording by rememberUpdatedState(state.isRecordingVoiceNote)
    val latestIsSending by rememberUpdatedState(state.isSendingVoiceNote)
    val latestOnStart by rememberUpdatedState(actions.onStartVoiceNote)
    val latestOnStop by rememberUpdatedState(actions.onStopVoiceNote)

    val containerColor = when {
        state.isRecordingVoiceNote -> Color(0xFFEF4444).copy(alpha = 0.34f)
        state.isSendingVoiceNote -> Color(0xFF10B981).copy(alpha = 0.26f)
        else -> idleContainerColor
    }
    val borderColor = when {
        state.isRecordingVoiceNote -> Color(0xFFF87171).copy(alpha = 0.90f)
        state.isSendingVoiceNote -> Color(0xFF34D399).copy(alpha = 0.82f)
        else -> idleBorderColor
    }
    val tintColor = when {
        state.isRecordingVoiceNote -> Color(0xFFFCA5A5)
        state.isSendingVoiceNote -> Color(0xFF6EE7B7)
        else -> Color(0xFFFDBA74)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .clip(shape)
            .background(containerColor)
            .border(1.dp, borderColor, shape)
            .testTag("lock_screen_voice_note_icon_button")
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    if (latestIsSending) {
                        awaitPttPointerRelease(down.id)
                        return@awaitEachGesture
                    }
                    LivePttSessionManager.triggerPttHaptic(context)
                    val downAtMs = SystemClock.elapsedRealtime()
                    if (latestIsRecording) {
                        latestOnStop()
                        awaitPttPointerRelease(down.id)
                    } else {
                        latestOnStart()
                        awaitPttPointerRelease(down.id)
                        val heldMs = SystemClock.elapsedRealtime() - downAtMs
                        if (heldMs >= 400L && latestIsRecording) {
                            latestOnStop()
                        }
                    }
                }
            }
    ) {
        if (state.isSendingVoiceNote) {
            CircularProgressIndicator(
                color = tintColor,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp)
            )
        } else {
            Icon(
                imageVector = if (state.isRecordingVoiceNote) Icons.AutoMirrored.Filled.Send else Icons.Filled.Mic,
                contentDescription = if (state.isRecordingVoiceNote) "Stop and send voice note" else "Record voice note",
                tint = tintColor,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
internal fun CleanStudioGlassLockScreenStage(
    context: Context,
    state: LockScreenStageUiState,
    actions: LockScreenStageActions,
    recentDmSection: @Composable () -> Unit
) {
    val isActiveAction = if (state.voiceReplyModeActive) state.isDictating else state.isTransmitting
    val activeHeaderTier = state.activeHeaderDm?.senderTierEnum() ?: StaffTier.USER
    val glassBorderBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.42f),
                Color.White.copy(alpha = 0.14f)
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("lock_screen_layout_clean_studio_glass")
    ) {
        // Subtle ambient studio glow that lifts translucent glass layers off dark/photo backgrounds
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            state.ringColor.copy(alpha = if (isActiveAction) 0.18f else 0.10f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Minimal Studio Glass Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.11f),
                    border = BorderStroke(1.dp, glassBorderBrush),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(end = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isActiveAction) state.liveColor else state.ringColor)
                        )
                        Text(
                            text = "VOX STUDIO",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = 1.1.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "GLASS",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White.copy(alpha = 0.90f),
                                letterSpacing = 0.7.sp,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LockScreenVoiceNoteIconButton(
                        context = context,
                        state = state,
                        actions = actions,
                        shape = CircleShape,
                        idleContainerColor = Color(0xFFF97316).copy(alpha = 0.20f),
                        idleBorderColor = Color(0xFFFB923C).copy(alpha = 0.65f)
                    )
                    LockScreenVoiceCallIconButton(
                        state = state,
                        actions = actions,
                        shape = CircleShape,
                        idleContainerColor = Color(0xFF10B981).copy(alpha = 0.18f),
                        idleBorderColor = Color(0xFF34D399).copy(alpha = 0.55f)
                    )
                    LockScreenConnectPttIconButton(
                        state = state,
                        actions = actions,
                        shape = CircleShape,
                        idleContainerColor = Color.White.copy(alpha = 0.11f),
                        idleBorderColor = Color.White.copy(alpha = 0.28f)
                    )
                    Surface(
                        onClick = actions.onToggleShowRecentDm,
                        shape = CircleShape,
                        color = when {
                            state.isControlsLocked -> Color(0xFFF59E0B).copy(alpha = 0.30f)
                            state.showRecentDm -> Color(0xFF38BDF8).copy(alpha = 0.22f)
                            else -> Color.White.copy(alpha = 0.11f)
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                state.isControlsLocked -> Color(0xFFFBBF24).copy(alpha = 0.85f)
                                state.showRecentDm -> Color(0xFF7DD3FC).copy(alpha = 0.65f)
                                else -> Color.White.copy(alpha = 0.28f)
                            }
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("lock_screen_toggle_recent_dm")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when {
                                    state.isControlsLocked -> Icons.Filled.Lock
                                    state.showRecentDm -> Icons.Filled.Visibility
                                    else -> Icons.Filled.VisibilityOff
                                },
                                contentDescription = when {
                                    state.isControlsLocked -> "Unlock lock-screen buttons"
                                    state.showRecentDm -> "Hide recent DM on lock screen"
                                    else -> "Lock lock-screen buttons"
                                },
                                tint = when {
                                    state.isControlsLocked -> Color(0xFFFBBF24)
                                    state.showRecentDm -> Color(0xFFE0F2FE)
                                    else -> Color.White.copy(alpha = 0.85f)
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = actions.onClose,
                        enabled = !state.isControlsLocked,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.11f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .size(48.dp)
                            .alpha(if (state.isControlsLocked) 0.35f else 1f)
                            .testTag("lock_screen_ptt_close_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close lock-screen PTT",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Frosted DM Section (Recent DM Card + Quick Replies + Keyboard Reply)
            recentDmSection()

            Spacer(Modifier.height(8.dp))

            // Studio Glass Main Deck Container
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color.White.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, glassBorderBrush),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    val hasStageFeedback = !state.replyFeedbackMessage.isNullOrBlank() ||
                        (!state.voiceReplyModeActive && (state.livePttTranscript.isNotBlank() || !state.lastPttTranscriptFeedback.isNullOrBlank())) ||
                        !state.beepFeedbackText.isNullOrBlank()
                    val showQuickConnect = !state.hasLivePttConnection
                    val showQuickStrip = maxHeight >= 225.dp
                    val headerReserve = 56.dp +
                        (if (showQuickConnect) 38.dp else 0.dp) +
                        (if (hasStageFeedback) 54.dp else 0.dp) +
                        (if (showQuickStrip) 56.dp else 0.dp)
                    val pttOuterSize = (maxHeight - headerReserve).coerceIn(76.dp, 146.dp)
                    val pttHaloSize = (pttOuterSize - 6.dp).coerceAtLeast(70.dp)
                    val pttCoreSize = (pttOuterSize - 18.dp).coerceAtLeast(58.dp)
                    val pttIconSize = (pttCoreSize * 0.28f).coerceIn(18.dp, 34.dp)

                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Studio Target & Status Header
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                            ) {
                                Text(
                                    text = if (state.voiceReplyModeActive && state.recentDm != null) {
                                        "Reply to ${state.recentDm.threadTitle.ifBlank { state.recentDm.senderName }}"
                                    } else if (!state.hasLivePttConnection) {
                                        "VOX Studio Glass"
                                    } else {
                                        state.activeHeaderDm?.threadTitle?.ifBlank { null }
                                            ?: state.effectivePeerName.ifBlank { "Private Studio Channel" }
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (activeHeaderTier.isStaff()) {
                                        usernameColor(activeHeaderTier, userId = state.activeHeaderDm?.peerUserId.orEmpty())
                                    } else {
                                        Color.White
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (activeHeaderTier.isStaff()) {
                                    StaffTierBadge(tier = activeHeaderTier)
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = when {
                                    isActiveAction -> state.liveColor.copy(alpha = 0.28f)
                                    state.isDndEffectivelyOn -> Color(0xFFE11D48).copy(alpha = 0.28f)
                                    else -> Color.White.copy(alpha = 0.11f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        isActiveAction -> state.liveColor.copy(alpha = 0.72f)
                                        state.isDndEffectivelyOn -> Color(0xFFFB7185).copy(alpha = 0.65f)
                                        else -> Color.White.copy(alpha = 0.22f)
                                    }
                                ),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (state.isSendingReply) {
                                        CircularProgressIndicator(
                                            color = Color(0xFF7DD3FC),
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = when {
                                                state.voiceReplyModeActive -> Icons.Rounded.RecordVoiceOver
                                                !state.remoteSpeakingName.isNullOrBlank() -> Icons.AutoMirrored.Filled.VolumeUp
                                                else -> Icons.Rounded.RecordVoiceOver
                                            },
                                            contentDescription = null,
                                            tint = if (isActiveAction) Color.White else state.ringColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = state.statusText,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (showQuickConnect) {
                                val targetName = state.connectPttCandidate?.second?.take(22)
                                Surface(
                                    onClick = {
                                        val candidate = state.connectPttCandidate
                                        actions.onConnectPttLive(
                                            candidate?.first.orEmpty(),
                                            candidate?.second.orEmpty()
                                        )
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(0xFF10B981).copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, Color(0xFF6EE7B7).copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .height(34.dp)
                                        .testTag("lock_screen_connect_ptt_live_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.RecordVoiceOver,
                                            contentDescription = "Connect PTT Live",
                                            tint = Color(0xFFA7F3D0),
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = if (!targetName.isNullOrBlank()) {
                                                "Connect PTT · $targetName"
                                            } else {
                                                "Connect PTT Live"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // Frosted Glass Specular PTT Ring
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(pttOuterSize)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(pttHaloSize)
                                        .scale(state.pulseScale)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(
                                                    (if (isActiveAction) state.liveColor else state.ringColor).copy(alpha = 0.42f),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                )
                                Box(
                                    modifier = Modifier
                                        .size((pttCoreSize + 10.dp))
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .border(1.dp, glassBorderBrush, CircleShape)
                                )
                                LockScreenPttTouchTarget(
                                    context = context,
                                    state = state,
                                    actions = actions,
                                    shape = CircleShape,
                                    backgroundBrush = Brush.verticalGradient(
                                        colors = listOf(
                                            state.activeCoreColor.copy(alpha = 0.94f),
                                            state.activeCoreColor.copy(alpha = 0.72f)
                                        )
                                    ),
                                    borderBrush = Brush.verticalGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = if (isActiveAction) 0.95f else 0.72f),
                                            (if (isActiveAction) state.liveColor else state.ringColor).copy(alpha = 0.85f)
                                        )
                                    ),
                                    borderWidth = 2.5.dp,
                                    modifier = Modifier.size(pttCoreSize)
                                ) {
                                    // Top specular glass highlight
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        Color.White.copy(alpha = 0.24f),
                                                        Color.Transparent,
                                                        Color.Black.copy(alpha = 0.14f)
                                                    )
                                                )
                                            )
                                    )
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = pttButtonIcon(state),
                                            contentDescription = pttButtonContentDescription(state),
                                            tint = Color.White,
                                            modifier = Modifier.size(pttIconSize)
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = pttButtonLabel(state),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                lineHeight = 12.sp
                                            ),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                            letterSpacing = 0.7.sp,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        )
                                    }
                                }
                            }

                            LockScreenStageFeedbackBanners(state = state)
                        }

                        // Integrated 1-Tap Frosted Studio Quick-Action Strip in thumb zone
                        if (showQuickStrip) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StudioGlassQuickTile(
                                    label = if (state.beepCooldownSec > 0) formatBeepCooldown(state.beepCooldownSec) else "Beep (${state.remainingBeeps})",
                                    icon = Icons.Filled.NotificationsActive,
                                    active = state.beepCooldownSec > 0,
                                    accentColor = if (state.beepCooldownSec > 0) Color(0xFFEF4444) else Color(0xFFF59E0B),
                                    enabled = !state.isControlsLocked,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("lock_screen_studio_quick_beep"),
                                    onClick = actions.onSendBeep
                                )
                                StudioGlassQuickTile(
                                    label = if (state.isLoudspeakerEnabled) "Loud" else "Earpiece",
                                    icon = if (state.isLoudspeakerEnabled) {
                                        Icons.AutoMirrored.Filled.VolumeUp
                                    } else {
                                        Icons.Filled.PhoneInTalk
                                    },
                                    active = state.isLoudspeakerEnabled,
                                    accentColor = Color(0xFF38BDF8),
                                    enabled = !state.isControlsLocked,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("lock_screen_studio_quick_speaker"),
                                    onClick = { LivePttSessionManager.toggleLoudspeaker(context) }
                                )
                                StudioGlassQuickTile(
                                    label = if (state.isPttVoiceToTextEnabled) "VTT ON" else "VTT",
                                    icon = Icons.Filled.Subtitles,
                                    active = state.isPttVoiceToTextEnabled,
                                    accentColor = Color(0xFF10B981),
                                    enabled = !state.isControlsLocked,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("lock_screen_studio_quick_vtt"),
                                    onClick = { LivePttSessionManager.togglePttVoiceToText(context) }
                                )
                                StudioGlassQuickTile(
                                    label = if (state.isDndEffectivelyOn) "DND ON" else "DND",
                                    icon = Icons.Filled.DoNotDisturbOn,
                                    active = state.isDndEffectivelyOn,
                                    accentColor = Color(0xFFE11D48),
                                    enabled = !state.isControlsLocked,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("lock_screen_studio_quick_dnd"),
                                    onClick = {
                                        LivePttSessionManager.toggleLockScreenDnd(
                                            context = context,
                                            targetThreadId = state.effectivePttThreadId ?: state.recentDm?.threadId
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            LockScreenVoiceNoteActionPill(
                context = context,
                state = state,
                actions = actions,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(6.dp))

            LockScreenControlsDrawer(
                context = context,
                state = state,
                actions = actions,
                glassStyle = true
            )
        }
    }
}

@Composable
internal fun ExecutiveCompactLockScreenStage(
    context: Context,
    state: LockScreenStageUiState,
    actions: LockScreenStageActions,
    recentDmSection: @Composable () -> Unit
) {
    val isActiveAction = if (state.voiceReplyModeActive) state.isDictating else state.isTransmitting
    val activeHeaderTier = state.activeHeaderDm?.senderTierEnum() ?: StaffTier.USER
    val slateCardBg = Color(0xFF0A1220).copy(alpha = 0.84f)
    val slateBorder = Color.White.copy(alpha = 0.16f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("lock_screen_layout_executive_deck"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Executive Telemetry Header Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = slateCardBg,
                border = BorderStroke(1.dp, slateBorder),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(end = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Executive lock screen PTT",
                        tint = state.ringColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "VOX EXEC",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        letterSpacing = 0.9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.White.copy(alpha = 0.10f)
                    ) {
                        Text(
                            text = if (state.isLoudspeakerEnabled) "LOUD" else "EAR",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF7DD3FC),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LockScreenVoiceNoteIconButton(
                    context = context,
                    state = state,
                    actions = actions,
                    shape = RoundedCornerShape(12.dp),
                    idleContainerColor = slateCardBg,
                    idleBorderColor = Color(0xFFFB923C).copy(alpha = 0.65f)
                )
                LockScreenVoiceCallIconButton(
                    state = state,
                    actions = actions,
                    shape = RoundedCornerShape(12.dp),
                    idleContainerColor = slateCardBg,
                    idleBorderColor = Color(0xFF34D399).copy(alpha = 0.55f)
                )
                LockScreenConnectPttIconButton(
                    state = state,
                    actions = actions,
                    shape = RoundedCornerShape(12.dp),
                    idleContainerColor = slateCardBg,
                    idleBorderColor = slateBorder
                )
                Surface(
                    onClick = actions.onToggleShowRecentDm,
                    shape = RoundedCornerShape(12.dp),
                    color = when {
                        state.isControlsLocked -> Color(0xFFF59E0B).copy(alpha = 0.28f)
                        state.showRecentDm -> Color(0xFF0EA5E9).copy(alpha = 0.24f)
                        else -> slateCardBg
                    },
                    border = BorderStroke(
                        1.dp,
                        when {
                            state.isControlsLocked -> Color(0xFFFBBF24).copy(alpha = 0.85f)
                            state.showRecentDm -> Color(0xFF38BDF8).copy(alpha = 0.65f)
                            else -> slateBorder
                        }
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("lock_screen_toggle_recent_dm")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when {
                                state.isControlsLocked -> Icons.Filled.Lock
                                state.showRecentDm -> Icons.Filled.Visibility
                                else -> Icons.Filled.VisibilityOff
                            },
                            contentDescription = when {
                                state.isControlsLocked -> "Unlock lock-screen buttons"
                                state.showRecentDm -> "Hide recent DM on lock screen"
                                else -> "Lock lock-screen buttons"
                            },
                            tint = when {
                                state.isControlsLocked -> Color(0xFFFBBF24)
                                state.showRecentDm -> Color(0xFF7DD3FC)
                                else -> Color.White.copy(alpha = 0.82f)
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Surface(
                    onClick = actions.onClose,
                    enabled = !state.isControlsLocked,
                    shape = RoundedCornerShape(12.dp),
                    color = slateCardBg,
                    border = BorderStroke(1.dp, slateBorder),
                    modifier = Modifier
                        .size(48.dp)
                        .alpha(if (state.isControlsLocked) 0.35f else 1f)
                        .testTag("lock_screen_ptt_close_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close lock-screen PTT",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        recentDmSection()

        Spacer(Modifier.height(8.dp))

        // Executive Compact Lower Console (Status Bar + Split Quick-Action / Wide Thumb PTT Deck)
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val isCompactHeight = maxHeight < 210.dp
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Target + Live Status + Optional Connect Strip
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = slateCardBg,
                    border = BorderStroke(1.dp, slateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (state.voiceReplyModeActive && state.recentDm != null) {
                                        "Reply · ${state.recentDm.threadTitle.ifBlank { state.recentDm.senderName }}"
                                    } else if (!state.hasLivePttConnection) {
                                        "Standby Console"
                                    } else {
                                        state.activeHeaderDm?.threadTitle?.ifBlank { null }
                                            ?: state.effectivePeerName.ifBlank { "Private Channel" }
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (activeHeaderTier.isStaff()) {
                                        usernameColor(activeHeaderTier, userId = state.activeHeaderDm?.peerUserId.orEmpty())
                                    } else {
                                        Color.White
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (activeHeaderTier.isStaff()) {
                                    StaffTierBadge(tier = activeHeaderTier)
                                }
                            }

                            if (!state.hasLivePttConnection) {
                                val targetName = state.connectPttCandidate?.second?.take(16)
                                Surface(
                                    onClick = {
                                        val candidate = state.connectPttCandidate
                                        actions.onConnectPttLive(
                                            candidate?.first.orEmpty(),
                                            candidate?.second.orEmpty()
                                        )
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(0xFF10B981).copy(alpha = 0.24f),
                                    border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.80f)),
                                    modifier = Modifier
                                        .height(30.dp)
                                        .testTag("lock_screen_connect_ptt_live_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.RecordVoiceOver,
                                            contentDescription = "Connect PTT Live",
                                            tint = Color(0xFF6EE7B7),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = if (!targetName.isNullOrBlank()) "Connect · $targetName" else "Connect PTT",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (isActiveAction) state.liveColor else state.ringColor)
                            )
                            Text(
                                text = state.statusText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.88f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Split 2-Column One-Handed Deck: Quick Action Column (left) + Ergonomic PTT Pad (right)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isCompactHeight) {
                        Column(
                            modifier = Modifier
                                .weight(0.95f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
                        ) {
                            ExecutiveCompactActionTile(
                                title = if (state.beepCooldownSec > 0) "Wait ${formatBeepCooldown(state.beepCooldownSec)}" else "Beep (${state.remainingBeeps}/5)",
                                icon = Icons.Filled.NotificationsActive,
                                isActive = state.beepCooldownSec > 0,
                                accentColor = if (state.beepCooldownSec > 0) Color(0xFFEF4444) else Color(0xFFF59E0B),
                                enabled = !state.isControlsLocked,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .testTag("lock_screen_exec_quick_beep"),
                                onClick = actions.onSendBeep
                            )
                            ExecutiveCompactActionTile(
                                title = if (state.isLoudspeakerEnabled) "Loudspeaker" else "Earpiece",
                                icon = if (state.isLoudspeakerEnabled) {
                                    Icons.AutoMirrored.Filled.VolumeUp
                                } else {
                                    Icons.Filled.PhoneInTalk
                                },
                                isActive = state.isLoudspeakerEnabled,
                                accentColor = Color(0xFF38BDF8),
                                enabled = !state.isControlsLocked,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .testTag("lock_screen_exec_quick_speaker"),
                                onClick = { LivePttSessionManager.toggleLoudspeaker(context) }
                            )
                            ExecutiveCompactActionTile(
                                title = if (state.isPttVoiceToTextEnabled) "VTT: ON" else "Voice-to-Text",
                                icon = Icons.Filled.Subtitles,
                                isActive = state.isPttVoiceToTextEnabled,
                                accentColor = Color(0xFF10B981),
                                enabled = !state.isControlsLocked,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .testTag("lock_screen_exec_quick_vtt"),
                                onClick = { LivePttSessionManager.togglePttVoiceToText(context) }
                            )
                            ExecutiveCompactActionTile(
                                title = if (state.isDndEffectivelyOn) "DND: ON" else "Do Not Disturb",
                                icon = Icons.Filled.DoNotDisturbOn,
                                isActive = state.isDndEffectivelyOn,
                                accentColor = Color(0xFFE11D48),
                                enabled = !state.isControlsLocked,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .testTag("lock_screen_exec_quick_dnd"),
                                onClick = {
                                    LivePttSessionManager.toggleLockScreenDnd(
                                        context = context,
                                        targetThreadId = state.effectivePttThreadId ?: state.recentDm?.threadId
                                    )
                                }
                            )
                        }
                    }

                    // Wide Right-Thumb PTT Pad
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(if (isCompactHeight) 1f else 1.2f)
                            .fillMaxHeight()
                    ) {
                        LockScreenPttTouchTarget(
                            context = context,
                            state = state,
                            actions = actions,
                            shape = RoundedCornerShape(26.dp),
                            backgroundBrush = Brush.verticalGradient(
                                colors = listOf(
                                    state.activeCoreColor.copy(alpha = 0.92f),
                                    state.activeCoreColor.copy(alpha = 0.68f)
                                )
                            ),
                            borderBrush = Brush.verticalGradient(
                                colors = listOf(
                                    if (isActiveAction) Color.White else state.ringColor,
                                    state.ringColor.copy(alpha = 0.45f)
                                )
                            ),
                            borderWidth = if (isActiveAction) 3.dp else 2.dp,
                            modifier = Modifier
                                .fillMaxSize()
                                .heightIn(min = 90.dp, max = 210.dp)
                                .scale(if (isActiveAction) state.pulseScale.coerceAtMost(1.04f) else 1f)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(if (isCompactHeight) 44.dp else 56.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.18f))
                                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = pttButtonIcon(state),
                                        contentDescription = pttButtonContentDescription(state),
                                        tint = Color.White,
                                        modifier = Modifier.size(if (isCompactHeight) 22.dp else 28.dp)
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = pttButtonLabel(state),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    letterSpacing = 0.8.sp,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                                if (!isCompactHeight) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = when {
                                            state.isTransmitting -> "${state.elapsedSec}s / ${state.maxSec}s"
                                            state.voiceReplyModeActive -> "Voice-to-text reply"
                                            state.hasLivePttConnection -> "Press & hold thumb pad"
                                            else -> "Tap Connect above for live"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                LockScreenStageFeedbackBanners(state = state)
            }
        }

        Spacer(Modifier.height(6.dp))

        LockScreenControlsDrawer(
            context = context,
            state = state,
            actions = actions,
            glassStyle = false
        )
    }
}

@Composable
private fun StudioGlassQuickTile(
    label: String,
    icon: ImageVector,
    active: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = if (active) accentColor.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.09f),
        border = BorderStroke(
            width = 1.dp,
            color = if (active) accentColor.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.20f)
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .alpha(if (enabled) 1f else 0.35f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) Color.White else accentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 11.sp),
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = if (active) 1f else 0.86f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExecutiveCompactActionTile(
    title: String,
    icon: ImageVector,
    isActive: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = if (isActive) accentColor.copy(alpha = 0.24f) else Color(0xFF0A1220).copy(alpha = 0.82f),
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) accentColor else Color.White.copy(alpha = 0.16f)
        ),
        modifier = modifier
            .heightIn(min = 44.dp)
            .alpha(if (enabled) 1f else 0.35f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isActive) Color.White else accentColor,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
internal fun LockScreenStageFeedbackBanners(state: LockScreenStageUiState) {
    AnimatedVisibility(visible = !state.replyFeedbackMessage.isNullOrBlank()) {
        val feedbackColor = if (state.replyFeedbackIsError) Color(0xFFFCA5A5) else Color(0xFF6EE7B7)
        val feedbackBg = if (state.replyFeedbackIsError) {
            Color(0xFFEF4444).copy(alpha = 0.20f)
        } else {
            Color(0xFF10B981).copy(alpha = 0.20f)
        }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = feedbackBg,
            border = BorderStroke(1.dp, feedbackColor.copy(alpha = 0.50f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .testTag("lock_screen_dm_reply_feedback")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = feedbackColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = state.replyFeedbackMessage.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = feedbackColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    AnimatedVisibility(
        visible = !state.voiceReplyModeActive &&
            (state.livePttTranscript.isNotBlank() || !state.lastPttTranscriptFeedback.isNullOrBlank())
    ) {
        val showingLive = state.livePttTranscript.isNotBlank()
        val vttColor = if (showingLive) Color(0xFF38BDF8) else Color(0xFF10B981)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = vttColor.copy(alpha = 0.20f),
            border = BorderStroke(1.dp, vttColor.copy(alpha = 0.60f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .testTag("lock_screen_ptt_vtt_live_transcript")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Subtitles,
                    contentDescription = null,
                    tint = vttColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (showingLive) {
                        "Transcribing: \"${state.livePttTranscript}\""
                    } else {
                        state.lastPttTranscriptFeedback.orEmpty()
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    AnimatedVisibility(visible = !state.beepFeedbackText.isNullOrBlank()) {
        val pillColor = if (state.beepFeedbackIsError) Color(0xFFEF4444) else Color(0xFFF59E0B)
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = pillColor.copy(alpha = 0.22f),
            border = BorderStroke(1.dp, pillColor.copy(alpha = 0.65f)),
            modifier = Modifier
                .padding(top = 6.dp)
                .testTag("lock_screen_beep_feedback")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.NotificationsActive,
                    contentDescription = null,
                    tint = pillColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = state.beepFeedbackText.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
internal fun LockScreenControlsDrawer(
    context: Context,
    state: LockScreenStageUiState,
    actions: LockScreenStageActions,
    glassStyle: Boolean = false
) {
    val controlsExpanded = state.isControlsExpanded && !state.isControlsLocked
    val activeStatusSummary = remember(
        state.isLoudspeakerEnabled,
        state.isPttSilentMode,
        state.isPttVoiceToTextEnabled,
        state.isVolumeDownVoiceNoteEnabled,
        state.isDndEffectivelyOn,
        state.isBeepSilenced,
        state.isVolumeAdjustMode
    ) {
        buildList {
            if (state.isLoudspeakerEnabled) add("Loud") else add("Earpiece")
            if (state.isPttSilentMode) add("Silent")
            if (state.isPttVoiceToTextEnabled) add("VTT")
            if (state.isVolumeDownVoiceNoteEnabled) add("Vol- VN")
            if (state.isDndEffectivelyOn) add("DND")
            if (state.isBeepSilenced) add("No Beep")
            if (state.isVolumeAdjustMode) add("Vol")
        }.joinToString(" · ")
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(if (glassStyle) 18.dp else 14.dp),
            color = when {
                state.isControlsLocked -> Color.White.copy(alpha = 0.06f)
                glassStyle && controlsExpanded -> Color.White.copy(alpha = 0.16f)
                glassStyle -> Color.White.copy(alpha = 0.10f)
                controlsExpanded -> Color.White.copy(alpha = 0.16f)
                else -> Color.White.copy(alpha = 0.10f)
            },
            border = BorderStroke(
                1.dp,
                when {
                    state.isControlsLocked -> Color(0xFFF59E0B).copy(alpha = 0.35f)
                    controlsExpanded -> Color(0xFF38BDF8).copy(alpha = 0.65f)
                    glassStyle -> Color.White.copy(alpha = 0.28f)
                    else -> Color.White.copy(alpha = 0.22f)
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (state.isControlsLocked) 0.42f else 1f)
                .clickable(enabled = !state.isControlsLocked) {
                    actions.onSetControlsExpanded(!state.isControlsExpanded)
                }
                .testTag("lock_screen_controls_dropdown_toggle")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (state.isControlsLocked) Icons.Filled.Lock else Icons.Filled.Tune,
                        contentDescription = null,
                        tint = if (state.isControlsLocked) Color(0xFFFBBF24) else Color(0xFF38BDF8),
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                state.isControlsLocked -> "Controls Locked"
                                controlsExpanded -> "Hide Controls"
                                else -> "Controls"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = if (state.isControlsLocked) {
                                "Tap the top lock icon to unlock"
                            } else {
                                activeStatusSummary
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = when {
                        state.isControlsLocked -> Icons.Filled.Lock
                        controlsExpanded -> Icons.Filled.KeyboardArrowDown
                        else -> Icons.Filled.KeyboardArrowUp
                    },
                    contentDescription = when {
                        state.isControlsLocked -> "Controls locked"
                        controlsExpanded -> "Collapse controls"
                        else -> "Expand controls"
                    },
                    tint = if (state.isControlsLocked) Color(0xFFFBBF24) else Color.White,
                    modifier = Modifier.size(if (state.isControlsLocked) 18.dp else 22.dp)
                )
            }
        }

        if (!state.isControlsLocked && state.isVolumeDownPttEnabled && state.isVolumeAdjustMode && !controlsExpanded) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFF59E0B).copy(alpha = 0.16f),
                border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lock_screen_volume_slider_compact_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = { actions.onStepPhoneVolume(AudioManager.ADJUST_LOWER) },
                        modifier = Modifier.size(36.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = Color.White.copy(alpha = 0.14f),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = "Lower phone volume",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Slider(
                        value = state.phoneVolumePercent / 100f,
                        onValueChange = { fraction ->
                            actions.onSetPhoneVolumePercent((fraction * 100f).toInt())
                        },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFFFBBF24),
                            activeTrackColor = Color(0xFFF59E0B),
                            inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalIconButton(
                        onClick = { actions.onStepPhoneVolume(AudioManager.ADJUST_RAISE) },
                        modifier = Modifier.size(36.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = Color.White.copy(alpha = 0.14f),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Raise phone volume",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun LockScreenControlsOverlaySheet(
    visible: Boolean,
    context: Context,
    state: LockScreenStageUiState,
    actions: LockScreenStageActions,
    onDismiss: () -> Unit
) {
    val activeStatusSummary = remember(
        state.isLoudspeakerEnabled,
        state.isPttSilentMode,
        state.isPttVoiceToTextEnabled,
        state.isVolumeDownVoiceNoteEnabled,
        state.isDndEffectivelyOn,
        state.isBeepSilenced,
        state.isVolumeAdjustMode
    ) {
        buildList {
            if (state.isLoudspeakerEnabled) add("Loud") else add("Earpiece")
            if (state.isPttSilentMode) add("Silent")
            if (state.isPttVoiceToTextEnabled) add("VTT")
            if (state.isVolumeDownVoiceNoteEnabled) add("Vol- VN")
            if (state.isDndEffectivelyOn) add("DND")
            if (state.isBeepSilenced) add("No Beep")
            if (state.isVolumeAdjustMode) add("Vol")
        }.joinToString(" · ")
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(start = 14.dp, end = 14.dp, top = 28.dp, bottom = 56.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(initialOffsetY = { it / 3 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 3 }) + fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF0A1224).copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.42f)),
                    shadowElevation = 18.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .testTag("lock_screen_controls_overlay_sheet")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Subtle drag indicator pill
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .width(40.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.24f))
                        )

                        // Header bar with quick close
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = null,
                                    tint = Color(0xFF38BDF8),
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Lock Screen Controls",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = activeStatusSummary,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.70f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            FilledTonalIconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("lock_screen_controls_sheet_close"),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = Color.White.copy(alpha = 0.12f),
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Hide Controls",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Scrollable controls body so bottom buttons always have full height & breathing room
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val availableLayouts = remember(state.isLayoutsUnlocked) {
                                LockScreenLayoutOption.entries.filter {
                                    !it.requiresVipProOrStaff || state.isLayoutsUnlocked
                                }
                            }
                            val availableThemes = remember(state.isCustomBgUnlocked) {
                                LockScreenBackgroundPreset.entries.filter {
                                    it != LockScreenBackgroundPreset.CUSTOM_PHOTO &&
                                        (!it.requiresPro || state.isCustomBgUnlocked)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("lock_screen_layout_switcher_bar")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 7.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Layout:",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White.copy(alpha = 0.72f),
                                            modifier = Modifier.padding(start = 4.dp, end = 2.dp)
                                        )
                                        availableLayouts.forEach { option ->
                                            val selected = state.selectedLayoutOption == option
                                            val chipLabel = if (option == LockScreenLayoutOption.MATCH_APP_LAYOUT) {
                                                "Same as App (${state.matchedAppLayoutLabel})"
                                            } else {
                                                option.label
                                            }
                                            Surface(
                                                onClick = { actions.onSelectLayout(option) },
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (selected) {
                                                    Color(0xFF0EA5E9).copy(alpha = 0.32f)
                                                } else {
                                                    Color.White.copy(alpha = 0.10f)
                                                },
                                                border = BorderStroke(
                                                    width = if (selected) 1.5.dp else 1.dp,
                                                    color = if (selected) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.18f)
                                                ),
                                                modifier = Modifier
                                                    .heightIn(min = 32.dp)
                                                    .testTag("lock_screen_layout_switcher_chip_${option.id.lowercase()}")
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                ) {
                                                    Text(
                                                        text = chipLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .testTag("lock_screen_theme_switcher_bar"),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Theme:",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White.copy(alpha = 0.72f),
                                            modifier = Modifier.padding(start = 4.dp, end = 2.dp)
                                        )
                                        availableThemes.forEach { preset ->
                                            val selected = state.selectedBgPreset == preset
                                            val chipLabel = if (preset == LockScreenBackgroundPreset.MATCH_APP_THEME) {
                                                "Same as App (${state.matchedAppThemeLabel})"
                                            } else {
                                                preset.label
                                            }
                                            Surface(
                                                onClick = { actions.onSelectBgPreset(preset) },
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (selected) {
                                                    Color(0xFF10B981).copy(alpha = 0.32f)
                                                } else {
                                                    Color.White.copy(alpha = 0.10f)
                                                },
                                                border = BorderStroke(
                                                    width = if (selected) 1.5.dp else 1.dp,
                                                    color = if (selected) Color(0xFF34D399) else Color.White.copy(alpha = 0.18f)
                                                ),
                                                modifier = Modifier
                                                    .heightIn(min = 32.dp)
                                                    .testTag("lock_screen_theme_switcher_chip_${preset.id.lowercase()}")
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                ) {
                                                    Text(
                                                        text = chipLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LockScreenQuickControlButton(
                                    title = if (state.beepCooldownSec > 0) "Beep Limit" else "Beep",
                                    subtitle = if (state.beepCooldownSec > 0) {
                                        "Wait ${formatBeepCooldown(state.beepCooldownSec)} (0/5)"
                                    } else {
                                        "Beep & vibrate (${state.remainingBeeps}/5)"
                                    },
                                    icon = Icons.Filled.NotificationsActive,
                                    isActive = state.beepCooldownSec > 0,
                                    accentColor = if (state.beepCooldownSec > 0) Color(0xFFEF4444) else Color(0xFFF59E0B),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("lock_screen_ptt_beep_button"),
                                    onClick = actions.onSendBeep
                                )
                                LockScreenQuickControlButton(
                                    title = if (state.isLoudspeakerEnabled) "Loudspeaker" else "Phone Speaker",
                                    subtitle = if (state.isLoudspeakerEnabled) "Tap for earpiece" else "Tap for loud",
                                    icon = if (state.isLoudspeakerEnabled) {
                                        Icons.AutoMirrored.Filled.VolumeUp
                                    } else {
                                        Icons.Filled.PhoneInTalk
                                    },
                                    isActive = state.isLoudspeakerEnabled,
                                    accentColor = Color(0xFF38BDF8),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("lock_screen_ptt_speaker_toggle"),
                                    onClick = { LivePttSessionManager.toggleLoudspeaker(context) }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LockScreenQuickControlButton(
                                    title = if (state.isPttSilentMode) "PTT Silent ON" else "PTT Silent",
                                    subtitle = if (state.isPttSilentMode) {
                                        "No audio • PTT → Text"
                                    } else {
                                        "Silent + PTT → Text"
                                    },
                                    icon = if (state.isPttSilentMode) {
                                        Icons.AutoMirrored.Filled.VolumeOff
                                    } else {
                                        Icons.Filled.Hearing
                                    },
                                    isActive = state.isPttSilentMode,
                                    accentColor = Color(0xFFF97316),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("lock_screen_ptt_silent_toggle"),
                                    onClick = { LivePttSessionManager.togglePttSilentMode(context) }
                                )
                                LockScreenQuickControlButton(
                                    title = if (state.isBeepSilenced) "Beeps Silenced" else "Beep Sound ON",
                                    subtitle = if (state.isBeepSilenced) "Tap to allow beeps" else "Tap to silence beep",
                                    icon = if (state.isBeepSilenced) {
                                        Icons.Filled.NotificationsOff
                                    } else {
                                        Icons.Filled.Notifications
                                    },
                                    isActive = state.isBeepSilenced,
                                    accentColor = Color(0xFFA855F7),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("lock_screen_ptt_silence_beep_toggle"),
                                    onClick = { LivePttSessionManager.toggleBeepSilenced(context) }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LockScreenQuickControlButton(
                                    title = if (state.isPttVoiceToTextEnabled) "Voice-to-Text ON" else "Voice-to-Text",
                                    subtitle = if (state.isPttVoiceToTextEnabled) {
                                        "No audio • Sends text"
                                    } else {
                                        "PTT sends text only"
                                    },
                                    icon = Icons.Filled.Subtitles,
                                    isActive = state.isPttVoiceToTextEnabled,
                                    accentColor = Color(0xFF10B981),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("lock_screen_vtt_toggle_button"),
                                    onClick = { LivePttSessionManager.togglePttVoiceToText(context) }
                                )
                                LockScreenQuickControlButton(
                                    title = if (state.isDndEffectivelyOn) "Do Not Disturb ON" else "Do Not Disturb",
                                    subtitle = if (state.isDndEffectivelyOn) {
                                        "Hiding DMs, calls & alerts"
                                    } else {
                                        "Hide DMs, calls & alerts"
                                    },
                                    icon = Icons.Filled.DoNotDisturbOn,
                                    isActive = state.isDndEffectivelyOn,
                                    accentColor = Color(0xFFE11D48),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("lock_screen_dnd_toggle_button"),
                                    onClick = {
                                        LivePttSessionManager.toggleLockScreenDnd(
                                            context = context,
                                            targetThreadId = state.effectivePttThreadId ?: state.recentDm?.threadId
                                        )
                                    }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LockScreenQuickControlButton(
                                    title = if (state.isVolumeDownVoiceNoteEnabled) "Vol- Voice Note ON" else "Vol- Voice Note",
                                    subtitle = if (state.isVolumeDownVoiceNoteEnabled) {
                                        "Vol Down sends voice notes"
                                    } else {
                                        "Send voice notes with Vol-"
                                    },
                                    icon = Icons.Filled.Mic,
                                    isActive = state.isVolumeDownVoiceNoteEnabled,
                                    accentColor = Color(0xFFF97316),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("lock_screen_vol_voice_note_toggle_button"),
                                    onClick = { LivePttSessionManager.toggleVolumeDownVoiceNote(context) }
                                )
                            }
                            if (state.isVolumeDownPttEnabled) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    LockScreenQuickControlButton(
                                        title = "Vol Down PTT: ON",
                                        subtitle = if (state.isVolumeAdjustMode) {
                                            "Paused for volume"
                                        } else {
                                            "Hold Vol Down to talk"
                                        },
                                        icon = Icons.AutoMirrored.Filled.VolumeDown,
                                        isActive = !state.isVolumeAdjustMode,
                                        accentColor = Color(0xFF38BDF8),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("lock_screen_volume_down_ptt_toggle"),
                                        onClick = {
                                            if (state.isVolumeAdjustMode) {
                                                actions.onToggleVolumeAdjustMode()
                                            }
                                            LivePttSessionManager.toggleVolumeDownPtt(context)
                                        }
                                    )
                                    LockScreenQuickControlButton(
                                        title = if (state.isVolumeAdjustMode) "Volume Mode ON" else "Adjust Volume",
                                        subtitle = if (state.isVolumeAdjustMode) {
                                            "Vol keys adjust (${state.phoneVolumePercent}%)"
                                        } else {
                                            "Unlock Vol keys (${state.phoneVolumePercent}%)"
                                        },
                                        icon = Icons.Filled.Tune,
                                        isActive = state.isVolumeAdjustMode,
                                        accentColor = Color(0xFFF59E0B),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("lock_screen_volume_adjust_toggle"),
                                        onClick = actions.onToggleVolumeAdjustMode
                                    )
                                }
                                AnimatedVisibility(visible = state.isVolumeAdjustMode) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color(0xFFF59E0B).copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.55f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp)
                                            .testTag("lock_screen_volume_slider_card")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = if (state.isLoudspeakerEnabled) "Loudspeaker Volume" else "Earpiece Volume",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                                Text(
                                                    text = "${state.phoneVolumePercent}%",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color(0xFFFBBF24)
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                FilledTonalIconButton(
                                                    onClick = { actions.onStepPhoneVolume(AudioManager.ADJUST_LOWER) },
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .testTag("lock_screen_volume_minus_button"),
                                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                        containerColor = Color.White.copy(alpha = 0.14f),
                                                        contentColor = Color.White
                                                    )
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Remove,
                                                        contentDescription = "Lower phone volume",
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Slider(
                                                    value = state.phoneVolumePercent / 100f,
                                                    onValueChange = { fraction ->
                                                        actions.onSetPhoneVolumePercent((fraction * 100f).toInt())
                                                    },
                                                    valueRange = 0f..1f,
                                                    colors = SliderDefaults.colors(
                                                        thumbColor = Color(0xFFFBBF24),
                                                        activeTrackColor = Color(0xFFF59E0B),
                                                        inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("lock_screen_volume_slider")
                                                )
                                                FilledTonalIconButton(
                                                    onClick = { actions.onStepPhoneVolume(AudioManager.ADJUST_RAISE) },
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .testTag("lock_screen_volume_plus_button"),
                                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                        containerColor = Color.White.copy(alpha = 0.14f),
                                                        contentColor = Color.White
                                                    )
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Add,
                                                        contentDescription = "Raise phone volume",
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                LockScreenQuickControlButton(
                                    title = "Volume Down Key PTT: OFF",
                                    subtitle = "Off — Volume Down adjusts sound normally",
                                    icon = Icons.AutoMirrored.Filled.VolumeOff,
                                    isActive = false,
                                    accentColor = Color(0xFF38BDF8),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("lock_screen_volume_down_ptt_toggle"),
                                    onClick = { LivePttSessionManager.toggleVolumeDownPtt(context) }
                                )
                            }
                            Text(
                                text = when {
                                    state.isVolumeDownPttEnabled && state.isVolumeAdjustMode ->
                                        "Volume Mode ON — Use Volume Up/Down keys or the slider to adjust phone volume. Tap Volume Mode again for PTT."
                                    state.voiceReplyModeActive -> "Press or hold PTT to reply to the selected DM as voice-to-text (no live audio)."
                                    state.isPttSilentMode -> "PTT Silent is ON — live audio is off; pressing PTT sends voice-to-text instead."
                                    state.isPttVoiceToTextEnabled -> "Voice-to-Text is ON — pressing PTT sends a text message without transmitting audio."
                                    !state.isVolumeDownPttEnabled -> "Hold PTT button to talk (Volume Down PTT is OFF). Beep pings peer (5 per 3 min)."
                                    else -> "Hold PTT or Volume Down to talk. Tap Adjust Volume anytime to change phone volume."
                                },
                                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp),
                                color = Color.White.copy(alpha = 0.68f),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun pttButtonIcon(state: LockScreenStageUiState): ImageVector = when {
    state.voiceReplyModeActive -> Icons.Filled.RecordVoiceOver
    state.isLocalPttVttOnlyMode -> Icons.Filled.Subtitles
    else -> Icons.Filled.Mic
}

private fun pttButtonContentDescription(state: LockScreenStageUiState): String = when {
    state.voiceReplyModeActive -> "Press or hold PTT to send voice-to-text DM reply"
    state.isLocalPttVttOnlyMode -> "Press or hold PTT to send voice-to-text without live audio"
    else -> "Hold to talk on lock screen"
}

private fun pttButtonLabel(state: LockScreenStageUiState): String = when {
    state.voiceReplyModeActive && state.isSendingReply -> "SENDING…"
    state.voiceReplyModeActive && state.isDictating -> "LISTENING"
    state.voiceReplyModeActive -> "PRESS TO REPLY"
    state.isLocalPttVttOnlyMode && state.isVttFinalizing -> "SENDING…"
    state.isLocalPttVttOnlyMode && state.isTransmitting ->
        if (state.isSpeechRecognizerReady) "LISTENING" else "STARTING…"
    state.isLocalPttVttOnlyMode -> "VOICE TO TEXT"
    state.isTransmitting -> "TALKING"
    else -> "HOLD TO TALK"
}
