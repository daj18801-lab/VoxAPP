package com.example.media

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.GraphicEq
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
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableLongStateOf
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
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    val audioOutputRoute: AudioOutputRoute = if (isLoudspeakerEnabled) AudioOutputRoute.SPEAKER else AudioOutputRoute.EARPIECE,
    val isBluetoothAvailable: Boolean = false,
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
    val onSelectAudioOutputRoute: (AudioOutputRoute) -> Unit = {},
    val onCycleAudioOutputRoute: () -> Unit = {},
    val onShowReadOnlyNotice: () -> Unit,
    val onSetControlsExpanded: (Boolean) -> Unit = {}
)

/**
 * Clean, executive lock-screen top bar used across every layout.
 * Displays the live clock & date alongside a subtle VOX status badge on the left,
 * and a spacious 2-control utility cluster (Privacy/Lock + Close) on the right so
 * the header is never cluttered with unlabeled icon circles.
 */
@Composable
internal fun LockScreenProHeaderBar(
    state: LockScreenStageUiState,
    actions: LockScreenStageActions,
    modeTag: String? = null,
    glassStyle: Boolean = false,
    modifier: Modifier = Modifier
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }
    val clockText = remember(nowMillis / 15_000L) {
        SimpleDateFormat("h:mm", Locale.getDefault()).format(Date(nowMillis))
    }
    val dateText = remember(nowMillis / 60_000L) {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(nowMillis))
    }
    val isActiveAction = if (state.voiceReplyModeActive) state.isDictating else state.isTransmitting
    val statusDotColor = when {
        state.isControlsLocked -> Color(0xFFFBBF24)
        state.isDndEffectivelyOn -> Color(0xFFFB7185)
        isActiveAction -> state.liveColor
        state.hasLivePttConnection -> Color(0xFF34D399)
        else -> state.ringColor
    }
    val statusWord = when {
        state.isControlsLocked -> "Locked"
        state.isDndEffectivelyOn -> "DND"
        state.isVoiceCallActive -> "On Call"
        isActiveAction -> "Live"
        state.hasLivePttConnection -> "Connected"
        !modeTag.isNullOrBlank() -> modeTag
        else -> "Ready"
    }

    val surfaceBg = if (glassStyle) Color.White.copy(alpha = 0.11f) else Color(0xFF0A1222).copy(alpha = 0.62f)
    val surfaceBorder = if (glassStyle) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.14f)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Live Lock Screen Clock + Subtle VOX Status Chip
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                Text(
                    text = clockText,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 23.sp,
                        lineHeight = 25.sp,
                        letterSpacing = (-0.5).sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.68f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = surfaceBg,
                border = BorderStroke(1.dp, surfaceBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(statusDotColor)
                    )
                    Text(
                        text = "VOX",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        letterSpacing = 0.9.sp,
                        maxLines = 1
                    )
                    Text(
                        text = "· $statusWord",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Right: Clear, spacious Privacy/Lock pill + Close button (both >= 48dp touch targets)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val privacyBg by animateColorAsState(
                targetValue = when {
                    state.isControlsLocked -> Color(0xFFF59E0B).copy(alpha = 0.28f)
                    !state.showRecentDm -> Color(0xFF0EA5E9).copy(alpha = 0.24f)
                    else -> surfaceBg
                },
                animationSpec = tween(220),
                label = "privacy_bg"
            )
            val privacyBorder = when {
                state.isControlsLocked -> Color(0xFFFBBF24).copy(alpha = 0.85f)
                !state.showRecentDm -> Color(0xFF38BDF8).copy(alpha = 0.72f)
                else -> surfaceBorder
            }
            val privacyTint = when {
                state.isControlsLocked -> Color(0xFFFDE68A)
                !state.showRecentDm -> Color(0xFFBAE6FD)
                else -> Color.White.copy(alpha = 0.90f)
            }
            val privacyLabel = when {
                state.isControlsLocked -> "Unlock"
                state.showRecentDm -> "Hide"
                else -> "Lock"
            }

            Surface(
                onClick = actions.onToggleShowRecentDm,
                shape = RoundedCornerShape(999.dp),
                color = privacyBg,
                border = BorderStroke(1.dp, privacyBorder),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("lock_screen_toggle_recent_dm")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = when {
                            state.isControlsLocked -> Icons.Filled.Lock
                            state.showRecentDm -> Icons.Filled.Visibility
                            else -> Icons.Filled.VisibilityOff
                        },
                        contentDescription = when {
                            state.isControlsLocked -> "Unlock lock-screen buttons"
                            state.showRecentDm -> "Hide messages on lock screen"
                            else -> "Lock screen buttons"
                        },
                        tint = privacyTint,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = privacyLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }

            Surface(
                onClick = actions.onClose,
                enabled = !state.isControlsLocked,
                shape = CircleShape,
                color = surfaceBg,
                border = BorderStroke(1.dp, surfaceBorder),
                modifier = Modifier
                    .size(48.dp)
                    .alpha(if (state.isControlsLocked) 0.35f else 1f)
                    .testTag("lock_screen_ptt_close_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close lock screen",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * Dedicated 3-way audio output & mic selector directly accessible on the lock screen:
 * [ Loudspeaker ]  ·  [ Phone Speaker ]  ·  [ Bluetooth ]
 * Selecting Bluetooth routes both audio playback and microphone input through the connected headset.
 */
@Composable
internal fun LockScreenAudioRouteBar(
    state: LockScreenStageUiState,
    actions: LockScreenStageActions,
    glassStyle: Boolean = false,
    showBluetoothMicHint: Boolean = false,
    modifier: Modifier = Modifier
) {
    val barBg = if (glassStyle) Color.White.copy(alpha = 0.10f) else Color(0xFF0A1222).copy(alpha = 0.74f)
    val barBorder = if (glassStyle) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.14f)
    val enabled = !state.isControlsLocked

    Column(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.42f),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = barBg,
            border = BorderStroke(1.dp, barBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("lock_screen_audio_route_bar")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LockScreenAudioRouteSegment(
                    label = "Loudspeaker",
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    selected = state.audioOutputRoute == AudioOutputRoute.SPEAKER,
                    available = true,
                    accentColor = Color(0xFF38BDF8),
                    showMicBadge = false,
                    enabled = enabled,
                    contentDescription = "Switch audio to Loudspeaker",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lock_screen_audio_route_speaker"),
                    onClick = { actions.onSelectAudioOutputRoute(AudioOutputRoute.SPEAKER) }
                )
                LockScreenAudioRouteSegment(
                    label = "Phone Speaker",
                    icon = Icons.Filled.PhoneInTalk,
                    selected = state.audioOutputRoute == AudioOutputRoute.EARPIECE,
                    available = true,
                    accentColor = Color(0xFF10B981),
                    showMicBadge = false,
                    enabled = enabled,
                    contentDescription = "Switch audio to Phone Speaker",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lock_screen_audio_route_earpiece"),
                    onClick = { actions.onSelectAudioOutputRoute(AudioOutputRoute.EARPIECE) }
                )
                LockScreenAudioRouteSegment(
                    label = "Bluetooth",
                    icon = Icons.Filled.BluetoothAudio,
                    selected = state.audioOutputRoute == AudioOutputRoute.BLUETOOTH,
                    available = state.isBluetoothAvailable,
                    accentColor = Color(0xFF3B82F6),
                    showMicBadge = state.audioOutputRoute == AudioOutputRoute.BLUETOOTH,
                    enabled = enabled,
                    contentDescription = if (state.isBluetoothAvailable) {
                        "Switch audio and microphone to Bluetooth"
                    } else {
                        "Bluetooth headset not connected"
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lock_screen_audio_route_bluetooth"),
                    onClick = { actions.onSelectAudioOutputRoute(AudioOutputRoute.BLUETOOTH) }
                )
            }
        }

        if (showBluetoothMicHint && state.audioOutputRoute == AudioOutputRoute.BLUETOOTH) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
            ) {
                Icon(
                    imageVector = Icons.Filled.Mic,
                    contentDescription = null,
                    tint = Color(0xFF93C5FD),
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = "Bluetooth active — speaker & microphone routed through headset",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = Color(0xFFBFDBFE),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LockScreenAudioRouteSegment(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    available: Boolean,
    accentColor: Color,
    showMicBadge: Boolean,
    enabled: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = when {
            selected -> accentColor.copy(alpha = 0.28f)
            else -> Color.Transparent
        },
        animationSpec = tween(180),
        label = "audio_route_bg"
    )
    val borderColor = if (selected) accentColor.copy(alpha = 0.80f) else Color.Transparent
    val contentAlpha = when {
        selected -> 1f
        !available -> 0.50f
        else -> 0.84f
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(13.dp),
        color = bgColor,
        border = if (selected) BorderStroke(1.dp, borderColor) else null,
        modifier = modifier.height(48.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = if (selected) Color.White else Color.White.copy(alpha = contentAlpha),
                    modifier = Modifier.size(16.dp)
                )
                if (showMicBadge) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = "Bluetooth microphone active",
                        tint = Color(0xFF93C5FD),
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    lineHeight = 12.sp
                ),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else Color.White.copy(alpha = contentAlpha),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Unified, clearly labeled 3-action dock placed in the natural thumb zone across all layouts:
 * [ Voice Note ]  ·  [ Call ]  ·  [ Live PTT ]
 * Morphs cleanly into a live recording bar with timer & Cancel button while recording a voice note.
 */
@Composable
internal fun LockScreenActionDock(
    context: Context,
    state: LockScreenStageUiState,
    actions: LockScreenStageActions,
    glassStyle: Boolean = false,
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
    val dockBg = if (glassStyle) Color.White.copy(alpha = 0.11f) else Color(0xFF0A1222).copy(alpha = 0.76f)
    val dockBorder = if (glassStyle) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.14f)

    if (state.isRecordingVoiceNote) {
        // Dedicated, unmistakable live voice note recording bar
        Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFEF4444).copy(alpha = 0.28f))
                    .border(1.25.dp, Color(0xFFF87171).copy(alpha = 0.85f), RoundedCornerShape(18.dp))
                    .testTag("lock_screen_voice_note_button")
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            LivePttSessionManager.triggerPttHaptic(context)
                            latestOnStop()
                            awaitPttPointerRelease(down.id)
                        }
                    }
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF87171))
                    )
                    Text(
                        text = "Recording $formattedTimer",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1
                    )
                    Spacer(Modifier.weight(1f))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFFEF4444)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send voice note",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Send",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Surface(
                onClick = actions.onCancelVoiceNote,
                shape = RoundedCornerShape(18.dp),
                color = Color.White.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                modifier = Modifier
                    .size(54.dp)
                    .testTag("lock_screen_voice_note_cancel_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Cancel voice note",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        return
    }

    val candidate = state.connectPttCandidate
    val isInOrRingingCall = state.isVoiceCallActive || state.isVoiceCallRinging
    val switchedTarget = state.hasLivePttConnection &&
        candidate != null &&
        !state.effectivePttThreadId.isNullOrBlank() &&
        candidate.first != state.effectivePttThreadId
    val isConnectedToTarget = state.hasLivePttConnection && !switchedTarget

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = dockBg,
        border = BorderStroke(1.dp, dockBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. Voice Note (hold or tap to record)
            val vnBg = when {
                state.isSendingVoiceNote -> Color(0xFF10B981).copy(alpha = 0.24f)
                else -> Color.White.copy(alpha = 0.05f)
            }
            val vnTint = if (state.isSendingVoiceNote) Color(0xFF6EE7B7) else Color(0xFFFDBA74)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(vnBg)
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
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    if (state.isSendingVoiceNote) {
                        CircularProgressIndicator(
                            color = vnTint,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = "Record voice note",
                            tint = vnTint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = if (state.isSendingVoiceNote) "Sending…" else "Voice Note",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 2. Voice Call
            val callBg = when {
                isInOrRingingCall -> Color(0xFFEF4444).copy(alpha = 0.28f)
                state.isVoiceCallConnecting -> Color(0xFF10B981).copy(alpha = 0.22f)
                else -> Color.White.copy(alpha = 0.05f)
            }
            val callTint = when {
                isInOrRingingCall -> Color(0xFFFCA5A5)
                candidate != null || state.isVoiceCallConnecting -> Color(0xFF6EE7B7)
                else -> Color.White.copy(alpha = 0.62f)
            }
            val callLabel = when {
                state.isVoiceCallConnecting -> "Calling…"
                state.isVoiceCallActive -> "End Call"
                state.isVoiceCallRinging -> "Cancel"
                else -> "Call"
            }
            Surface(
                onClick = {
                    actions.onToggleVoiceCall(candidate?.first.orEmpty(), candidate?.second.orEmpty())
                },
                shape = RoundedCornerShape(14.dp),
                color = callBg,
                border = if (isInOrRingingCall) {
                    BorderStroke(1.dp, Color(0xFFF87171).copy(alpha = 0.72f))
                } else {
                    null
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("lock_screen_voice_call_icon_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                ) {
                    if (state.isVoiceCallConnecting) {
                        CircularProgressIndicator(
                            color = callTint,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = if (isInOrRingingCall) Icons.Filled.CallEnd else Icons.Filled.Call,
                            contentDescription = if (isInOrRingingCall) "End voice call" else "Start voice call",
                            tint = callTint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = callLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 3. Live PTT Connect / Disconnect / Switch
            val pttBg = when {
                isConnectedToTarget -> Color(0xFF10B981).copy(alpha = 0.24f)
                switchedTarget -> Color(0xFF0EA5E9).copy(alpha = 0.24f)
                else -> Color.White.copy(alpha = 0.05f)
            }
            val pttTint = when {
                isConnectedToTarget -> Color(0xFF6EE7B7)
                switchedTarget -> Color(0xFF7DD3FC)
                else -> Color(0xFF38BDF8)
            }
            val pttLabel = when {
                state.isConnecting -> "Joining…"
                isConnectedToTarget -> "Live On"
                switchedTarget -> "Switch"
                else -> "Live PTT"
            }
            Surface(
                onClick = {
                    if (isConnectedToTarget) {
                        actions.onDisconnectPttLive()
                    } else {
                        actions.onConnectPttLive(candidate?.first.orEmpty(), candidate?.second.orEmpty())
                    }
                },
                shape = RoundedCornerShape(14.dp),
                color = pttBg,
                border = when {
                    isConnectedToTarget -> BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.72f))
                    switchedTarget -> BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.72f))
                    else -> null
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("lock_screen_connect_ptt_icon_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                ) {
                    if (state.isConnecting) {
                        CircularProgressIndicator(
                            color = pttTint,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = if (isConnectedToTarget) "Disconnect Live PTT" else "Connect Live PTT",
                            tint = pttTint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = pttLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Precision studio-grade concentric Hold-to-Talk dial used on Classic & Clean Studio Glass.
 */
@Composable
internal fun LockScreenHeroPttDial(
    context: Context,
    state: LockScreenStageUiState,
    actions: LockScreenStageActions,
    outerSize: Dp,
    glassBezel: Boolean = false
) {
    val isActiveAction = if (state.voiceReplyModeActive) state.isDictating else state.isTransmitting
    val haloSize = (outerSize - 4.dp).coerceAtLeast(78.dp)
    val bezelSize = (outerSize - 14.dp).coerceAtLeast(70.dp)
    val coreSize = (outerSize - 24.dp).coerceAtLeast(62.dp)
    val iconSize = (coreSize * 0.27f).coerceIn(20.dp, 36.dp)
    val primaryLabel = pttButtonLabel(state)
    val subHint = when {
        state.isTransmitting -> "${state.elapsedSec}s / ${state.maxSec}s"
        state.voiceReplyModeActive && state.isDictating -> "Release to send"
        state.voiceReplyModeActive -> "Tap or hold"
        state.isLocalPttVttOnlyMode -> "Sends as text"
        state.hasLivePttConnection && state.isVolumeDownPttEnabled -> "Or hold Vol −"
        state.hasLivePttConnection -> "Press & hold"
        else -> null
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(outerSize)
    ) {
        // Soft breathing radial glow
        Box(
            modifier = Modifier
                .size(haloSize)
                .scale(state.pulseScale)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            (if (isActiveAction) state.liveColor else state.ringColor).copy(
                                alpha = if (isActiveAction) 0.48f else 0.26f
                            ),
                            Color.Transparent
                        )
                    )
                )
        )

        // Precision outer bezel ring
        Box(
            modifier = Modifier
                .size(bezelSize)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = if (glassBezel) 0.08f else 0.05f))
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isActiveAction) 0.55f else 0.28f),
                            Color.White.copy(alpha = 0.06f)
                        )
                    ),
                    shape = CircleShape
                )
        )

        // Tactile core PTT button
        LockScreenPttTouchTarget(
            context = context,
            state = state,
            actions = actions,
            shape = CircleShape,
            backgroundBrush = Brush.verticalGradient(
                colors = listOf(
                    state.activeCoreColor.copy(alpha = 0.96f),
                    state.activeCoreColor.copy(alpha = 0.74f)
                )
            ),
            borderBrush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (isActiveAction) 0.95f else 0.58f),
                    (if (isActiveAction) state.liveColor else state.ringColor).copy(alpha = 0.85f)
                )
            ),
            borderWidth = if (isActiveAction) 2.5.dp else 1.75.dp,
            modifier = Modifier.size(coreSize)
        ) {
            // Subtle top glass sheen for physical depth
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.22f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.18f)
                            )
                        )
                    )
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 10.dp)
            ) {
                Icon(
                    imageVector = pttButtonIcon(state),
                    contentDescription = pttButtonContentDescription(state),
                    tint = Color.White,
                    modifier = Modifier.size(iconSize)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = primaryLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = if (coreSize >= 112.dp) 12.sp else 10.5.sp,
                        lineHeight = if (coreSize >= 112.dp) 14.sp else 12.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
                if (subHint != null && coreSize >= 104.dp) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subHint,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.80f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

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
                Color.White.copy(alpha = 0.34f),
                Color.White.copy(alpha = 0.10f)
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("lock_screen_layout_clean_studio_glass")
    ) {
        // Subtle ambient studio spotlight behind frosted deck
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            state.ringColor.copy(alpha = if (isActiveAction) 0.18f else 0.09f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LockScreenProHeaderBar(
                state = state,
                actions = actions,
                modeTag = "Studio",
                glassStyle = true
            )

            Spacer(Modifier.height(8.dp))

            recentDmSection()

            Spacer(Modifier.height(8.dp))

            // Frosted Glass Main Deck
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color(0xFF0A1222).copy(alpha = 0.56f),
                border = BorderStroke(1.dp, glassBorderBrush),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    val hasStageFeedback = !state.replyFeedbackMessage.isNullOrBlank() ||
                        (!state.voiceReplyModeActive && (state.livePttTranscript.isNotBlank() || !state.lastPttTranscriptFeedback.isNullOrBlank())) ||
                        !state.beepFeedbackText.isNullOrBlank()
                    val showQuickStrip = maxHeight >= 245.dp
                    val headerReserve = 58.dp +
                        (if (hasStageFeedback) 50.dp else 0.dp) +
                        (if (showQuickStrip) 58.dp else 0.dp)
                    val pttOuterSize = (maxHeight - headerReserve).coerceIn(88.dp, 158.dp)

                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Target & Status
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            val activeHeaderUid = resolveLockScreenDmTargetUserId(state.activeHeaderDm)
                            val activeHeaderSpecial = isSpecialLockScreenDm(state.activeHeaderDm, treatGroupAsSpecial = true)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                            ) {
                                Text(
                                    text = if (state.voiceReplyModeActive && state.recentDm != null) {
                                        "Reply to ${state.recentDm.threadTitle.ifBlank { state.recentDm.senderName }}"
                                    } else if (!state.hasLivePttConnection) {
                                        state.connectPttCandidate?.second?.takeIf { it.isNotBlank() }
                                            ?: "VOX Studio"
                                    } else {
                                        state.activeHeaderDm?.threadTitle?.ifBlank { null }
                                            ?: state.effectivePeerName.ifBlank { "Private Channel" }
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = resolveLockScreenUsernameColor(
                                        tier = activeHeaderTier,
                                        userId = activeHeaderUid,
                                        isSpecialThread = activeHeaderSpecial,
                                        defaultColor = Color.White
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                LockScreenUserBadges(
                                    tier = activeHeaderTier,
                                    userId = activeHeaderUid,
                                    isSpecialThread = activeHeaderSpecial
                                )
                            }

                            LockScreenStatusPill(state = state, glassStyle = true)
                        }

                        // Hero Dial + Feedback
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            LockScreenHeroPttDial(
                                context = context,
                                state = state,
                                actions = actions,
                                outerSize = pttOuterSize,
                                glassBezel = true
                            )
                            LockScreenStageFeedbackBanners(state = state)
                        }

                        // Integrated 1-Tap Quick-Toggle Row (shown when stage height allows)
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
                                    label = when (state.audioOutputRoute) {
                                        AudioOutputRoute.BLUETOOTH -> "BT · Mic"
                                        AudioOutputRoute.SPEAKER -> "Loudspeaker"
                                        AudioOutputRoute.EARPIECE -> "Phone"
                                    },
                                    icon = when (state.audioOutputRoute) {
                                        AudioOutputRoute.BLUETOOTH -> Icons.Filled.BluetoothAudio
                                        AudioOutputRoute.SPEAKER -> Icons.AutoMirrored.Filled.VolumeUp
                                        AudioOutputRoute.EARPIECE -> Icons.Filled.PhoneInTalk
                                    },
                                    active = state.audioOutputRoute != AudioOutputRoute.EARPIECE,
                                    accentColor = if (state.audioOutputRoute == AudioOutputRoute.BLUETOOTH) {
                                        Color(0xFF3B82F6)
                                    } else {
                                        Color(0xFF38BDF8)
                                    },
                                    enabled = !state.isControlsLocked,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("lock_screen_studio_quick_speaker"),
                                    onClick = actions.onCycleAudioOutputRoute
                                )
                                StudioGlassQuickTile(
                                    label = if (state.isPttVoiceToTextEnabled) "Text On" else "To Text",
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
                                    label = if (state.isDndEffectivelyOn) "DND On" else "DND",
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

            LockScreenAudioRouteBar(
                state = state,
                actions = actions,
                glassStyle = true
            )

            Spacer(Modifier.height(6.dp))

            LockScreenActionDock(
                context = context,
                state = state,
                actions = actions,
                glassStyle = true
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
    val slateCardBg = Color(0xFF0A1222).copy(alpha = 0.80f)
    val slateBorder = Color.White.copy(alpha = 0.14f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("lock_screen_layout_executive_deck"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LockScreenProHeaderBar(
            state = state,
            actions = actions,
            modeTag = when (state.audioOutputRoute) {
                AudioOutputRoute.BLUETOOTH -> "BT Mic"
                AudioOutputRoute.SPEAKER -> "Speaker"
                AudioOutputRoute.EARPIECE -> "Phone"
            },
            glassStyle = false
        )

        Spacer(Modifier.height(8.dp))

        recentDmSection()

        Spacer(Modifier.height(8.dp))

        // Executive Lower Console (Status Card + Split Quick-Action / Wide Thumb PTT Pad)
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
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = slateCardBg,
                    border = BorderStroke(1.dp, slateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            val activeHeaderUid = resolveLockScreenDmTargetUserId(state.activeHeaderDm)
                            val activeHeaderSpecial = isSpecialLockScreenDm(state.activeHeaderDm, treatGroupAsSpecial = true)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (state.voiceReplyModeActive && state.recentDm != null) {
                                        "Reply · ${state.recentDm.threadTitle.ifBlank { state.recentDm.senderName }}"
                                    } else if (!state.hasLivePttConnection) {
                                        state.connectPttCandidate?.second?.takeIf { it.isNotBlank() }
                                            ?: "Standby"
                                    } else {
                                        state.activeHeaderDm?.threadTitle?.ifBlank { null }
                                            ?: state.effectivePeerName.ifBlank { "Private Channel" }
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = resolveLockScreenUsernameColor(
                                        tier = activeHeaderTier,
                                        userId = activeHeaderUid,
                                        isSpecialThread = activeHeaderSpecial,
                                        defaultColor = Color.White
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                LockScreenUserBadges(
                                    tier = activeHeaderTier,
                                    userId = activeHeaderUid,
                                    isSpecialThread = activeHeaderSpecial
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (isActiveAction) state.liveColor else state.ringColor)
                                )
                                Text(
                                    text = state.statusText,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.80f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Split 2-Column One-Handed Deck: Quick Toggles (left) + Wide Ergonomic PTT Pad (right)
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
                                title = if (state.beepCooldownSec > 0) "Wait ${formatBeepCooldown(state.beepCooldownSec)}" else "Alert Beep",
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
                                title = when (state.audioOutputRoute) {
                                    AudioOutputRoute.BLUETOOTH -> "Bluetooth · Mic"
                                    AudioOutputRoute.SPEAKER -> "Loudspeaker"
                                    AudioOutputRoute.EARPIECE -> "Phone Speaker"
                                },
                                icon = when (state.audioOutputRoute) {
                                    AudioOutputRoute.BLUETOOTH -> Icons.Filled.BluetoothAudio
                                    AudioOutputRoute.SPEAKER -> Icons.AutoMirrored.Filled.VolumeUp
                                    AudioOutputRoute.EARPIECE -> Icons.Filled.PhoneInTalk
                                },
                                isActive = state.audioOutputRoute != AudioOutputRoute.EARPIECE,
                                accentColor = if (state.audioOutputRoute == AudioOutputRoute.BLUETOOTH) {
                                    Color(0xFF3B82F6)
                                } else {
                                    Color(0xFF38BDF8)
                                },
                                enabled = !state.isControlsLocked,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .testTag("lock_screen_exec_quick_speaker"),
                                onClick = actions.onCycleAudioOutputRoute
                            )
                            ExecutiveCompactActionTile(
                                title = if (state.isPttVoiceToTextEnabled) "Text Mode On" else "Voice to Text",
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
                                title = if (state.isDndEffectivelyOn) "DND On" else "Do Not Disturb",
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
                            .weight(if (isCompactHeight) 1f else 1.15f)
                            .fillMaxHeight()
                    ) {
                        LockScreenPttTouchTarget(
                            context = context,
                            state = state,
                            actions = actions,
                            shape = RoundedCornerShape(24.dp),
                            backgroundBrush = Brush.verticalGradient(
                                colors = listOf(
                                    state.activeCoreColor.copy(alpha = 0.94f),
                                    state.activeCoreColor.copy(alpha = 0.72f)
                                )
                            ),
                            borderBrush = Brush.verticalGradient(
                                colors = listOf(
                                    if (isActiveAction) Color.White else Color.White.copy(alpha = 0.50f),
                                    state.ringColor.copy(alpha = 0.55f)
                                )
                            ),
                            borderWidth = if (isActiveAction) 2.5.dp else 1.5.dp,
                            modifier = Modifier
                                .fillMaxSize()
                                .heightIn(min = 90.dp, max = 210.dp)
                                .scale(if (isActiveAction) state.pulseScale.coerceAtMost(1.03f) else 1f)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(if (isCompactHeight) 44.dp else 54.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.18f))
                                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = pttButtonIcon(state),
                                        contentDescription = pttButtonContentDescription(state),
                                        tint = Color.White,
                                        modifier = Modifier.size(if (isCompactHeight) 22.dp else 26.dp)
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = pttButtonLabel(state),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                                if (!isCompactHeight) {
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = when {
                                            state.isTransmitting -> "${state.elapsedSec}s / ${state.maxSec}s"
                                            state.voiceReplyModeActive -> "Speak your reply"
                                            state.hasLivePttConnection -> "Press & hold"
                                            else -> "Tap Live PTT below"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.82f),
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

        LockScreenAudioRouteBar(
            state = state,
            actions = actions,
            glassStyle = false
        )

        Spacer(Modifier.height(6.dp))

        LockScreenActionDock(
            context = context,
            state = state,
            actions = actions,
            glassStyle = false
        )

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
internal fun LockScreenStatusPill(
    state: LockScreenStageUiState,
    glassStyle: Boolean = false
) {
    val isActiveAction = if (state.voiceReplyModeActive) state.isDictating else state.isTransmitting
    val pillBg = when {
        state.isVoiceCallActive || state.isVoiceCallRinging -> Color(0xFF10B981).copy(alpha = 0.24f)
        isActiveAction -> state.liveColor.copy(alpha = 0.28f)
        state.isDndEffectivelyOn -> Color(0xFFE11D48).copy(alpha = 0.26f)
        !state.remoteSpeakingName.isNullOrBlank() -> Color(0xFF0EA5E9).copy(alpha = 0.26f)
        glassStyle -> Color.White.copy(alpha = 0.11f)
        else -> Color(0xFF0A1222).copy(alpha = 0.62f)
    }
    val pillBorder = when {
        state.isVoiceCallActive || state.isVoiceCallRinging -> Color(0xFF34D399).copy(alpha = 0.65f)
        isActiveAction -> state.liveColor.copy(alpha = 0.72f)
        state.isDndEffectivelyOn -> Color(0xFFFB7185).copy(alpha = 0.60f)
        !state.remoteSpeakingName.isNullOrBlank() -> Color(0xFF38BDF8).copy(alpha = 0.65f)
        glassStyle -> Color.White.copy(alpha = 0.22f)
        else -> Color.White.copy(alpha = 0.14f)
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = pillBg,
        border = BorderStroke(1.dp, pillBorder),
        modifier = Modifier.heightIn(min = 30.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (state.isSendingReply || state.isVoiceCallConnecting || state.isConnecting) {
                CircularProgressIndicator(
                    color = Color(0xFF7DD3FC),
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(13.dp)
                )
            } else {
                Icon(
                    imageVector = when {
                        state.isVoiceCallActive || state.isVoiceCallRinging -> Icons.Filled.Call
                        !state.remoteSpeakingName.isNullOrBlank() -> Icons.AutoMirrored.Filled.VolumeUp
                        isActiveAction -> Icons.Filled.GraphicEq
                        state.isDndEffectivelyOn -> Icons.Filled.DoNotDisturbOn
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
        color = if (active) accentColor.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f),
        border = BorderStroke(
            width = 1.dp,
            color = if (active) accentColor.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.16f)
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .alpha(if (enabled) 1f else 0.35f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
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
                fontWeight = FontWeight.SemiBold,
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
        color = if (isActive) accentColor.copy(alpha = 0.22f) else Color(0xFF0A1222).copy(alpha = 0.80f),
        border = BorderStroke(
            width = if (isActive) 1.25.dp else 1.dp,
            color = if (isActive) accentColor.copy(alpha = 0.80f) else Color.White.copy(alpha = 0.14f)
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
                fontWeight = FontWeight.SemiBold,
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
            border = BorderStroke(1.dp, feedbackColor.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .testTag("lock_screen_dm_reply_feedback")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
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
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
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
            border = BorderStroke(1.dp, vttColor.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .testTag("lock_screen_ptt_vtt_live_transcript")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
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
                        "\"${state.livePttTranscript}\""
                    } else {
                        state.lastPttTranscriptFeedback.orEmpty()
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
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
            border = BorderStroke(1.dp, pillColor.copy(alpha = 0.60f)),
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
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
        }
    }
}

private fun buildFriendlyControlsSummary(state: LockScreenStageUiState): String {
    return buildList {
        add(
            when (state.audioOutputRoute) {
                AudioOutputRoute.SPEAKER -> "Loudspeaker"
                AudioOutputRoute.EARPIECE -> "Phone Speaker"
                AudioOutputRoute.BLUETOOTH -> "Bluetooth · BT Mic"
            }
        )
        if (state.isPttSilentMode) add("Quiet Mode")
        if (state.isPttVoiceToTextEnabled) add("Voice to Text")
        if (state.isVolumeDownVoiceNoteEnabled) add("Vol− Voice Note")
        if (state.isDndEffectivelyOn) add("Do Not Disturb")
        if (state.isBeepSilenced) add("Beeps Muted")
        if (state.isVolumeAdjustMode) add("Volume ${state.phoneVolumePercent}%")
    }.joinToString(" · ")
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
        state.audioOutputRoute,
        state.isLoudspeakerEnabled,
        state.isPttSilentMode,
        state.isPttVoiceToTextEnabled,
        state.isVolumeDownVoiceNoteEnabled,
        state.isDndEffectivelyOn,
        state.isBeepSilenced,
        state.isVolumeAdjustMode,
        state.phoneVolumePercent
    ) {
        buildFriendlyControlsSummary(state)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = when {
                state.isControlsLocked -> Color.White.copy(alpha = 0.06f)
                controlsExpanded -> Color(0xFF0EA5E9).copy(alpha = 0.18f)
                glassStyle -> Color.White.copy(alpha = 0.10f)
                else -> Color(0xFF0A1222).copy(alpha = 0.72f)
            },
            border = BorderStroke(
                1.dp,
                when {
                    state.isControlsLocked -> Color(0xFFF59E0B).copy(alpha = 0.35f)
                    controlsExpanded -> Color(0xFF38BDF8).copy(alpha = 0.60f)
                    glassStyle -> Color.White.copy(alpha = 0.24f)
                    else -> Color.White.copy(alpha = 0.14f)
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .alpha(if (state.isControlsLocked) 0.48f else 1f)
                .clickable(enabled = !state.isControlsLocked) {
                    actions.onSetControlsExpanded(!state.isControlsExpanded)
                }
                .testTag("lock_screen_controls_dropdown_toggle")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(
                                if (state.isControlsLocked) {
                                    Color(0xFFF59E0B).copy(alpha = 0.20f)
                                } else {
                                    Color(0xFF38BDF8).copy(alpha = 0.18f)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (state.isControlsLocked) Icons.Filled.Lock else Icons.Filled.Tune,
                            contentDescription = null,
                            tint = if (state.isControlsLocked) Color(0xFFFBBF24) else Color(0xFF7DD3FC),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                state.isControlsLocked -> "Controls Locked"
                                controlsExpanded -> "Close Controls"
                                else -> "Audio & Screen Controls"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (state.isControlsLocked) {
                                "Tap Unlock in the top right to make changes"
                            } else {
                                activeStatusSummary
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.68f),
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
                    tint = if (state.isControlsLocked) Color(0xFFFBBF24) else Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(if (state.isControlsLocked) 17.dp else 22.dp)
                )
            }
        }

        if (!state.isControlsLocked && state.isVolumeDownPttEnabled && state.isVolumeAdjustMode && !controlsExpanded) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFF59E0B).copy(alpha = 0.16f),
                border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.50f)),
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
private fun ControlsSectionLabel(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 10.5.sp,
            letterSpacing = 1.sp
        ),
        fontWeight = FontWeight.Bold,
        color = Color.White.copy(alpha = 0.56f),
        modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 2.dp)
    )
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
        state.audioOutputRoute,
        state.isLoudspeakerEnabled,
        state.isPttSilentMode,
        state.isPttVoiceToTextEnabled,
        state.isVolumeDownVoiceNoteEnabled,
        state.isDndEffectivelyOn,
        state.isBeepSilenced,
        state.isVolumeAdjustMode,
        state.phoneVolumePercent
    ) {
        buildFriendlyControlsSummary(state)
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(start = 14.dp, end = 14.dp, top = 28.dp, bottom = 24.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(initialOffsetY = { it / 3 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 3 }) + fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = Color(0xFF0A1222).copy(alpha = 0.97f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    shadowElevation = 20.dp,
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
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Subtle sheet handle
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .width(38.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.24f))
                        )

                        // Header bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF38BDF8).copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Tune,
                                        contentDescription = null,
                                        tint = Color(0xFF7DD3FC),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Lock Screen Controls",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = activeStatusSummary,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.68f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            FilledTonalIconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("lock_screen_controls_sheet_close"),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = Color.White.copy(alpha = 0.10f),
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

                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                        // Scrollable organized sections
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // SECTION 1: AUDIO & ALERTS
                            ControlsSectionLabel("SPEAKER & BLUETOOTH MIC")

                            LockScreenAudioRouteBar(
                                state = state,
                                actions = actions,
                                glassStyle = false,
                                showBluetoothMicHint = true,
                                modifier = Modifier.testTag("lock_screen_ptt_speaker_toggle")
                            )

                            ControlsSectionLabel("ALERTS & STATUS")

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LockScreenQuickControlButton(
                                    title = if (state.beepCooldownSec > 0) "Wait ${formatBeepCooldown(state.beepCooldownSec)}" else "Send Beep",
                                    subtitle = if (state.beepCooldownSec > 0) {
                                        "Cooldown active"
                                    } else {
                                        "Ping contact (${state.remainingBeeps} left)"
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
                                    title = if (state.isBeepSilenced) "Beeps Muted" else "Beep Alerts",
                                    subtitle = if (state.isBeepSilenced) "Tap to allow sound" else "Tap to mute beeps",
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

                            LockScreenQuickControlButton(
                                title = if (state.isDndEffectivelyOn) "DND Active" else "Do Not Disturb",
                                subtitle = if (state.isDndEffectivelyOn) {
                                    "Messages & calls hidden"
                                } else {
                                    "Hide alerts & calls"
                                },
                                icon = Icons.Filled.DoNotDisturbOn,
                                isActive = state.isDndEffectivelyOn,
                                accentColor = Color(0xFFE11D48),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("lock_screen_dnd_toggle_button"),
                                onClick = {
                                    LivePttSessionManager.toggleLockScreenDnd(
                                        context = context,
                                        targetThreadId = state.effectivePttThreadId ?: state.recentDm?.threadId
                                    )
                                }
                            )

                            // SECTION 2: VOICE & HARDWARE KEYS
                            ControlsSectionLabel("VOICE & HARDWARE KEYS")

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LockScreenQuickControlButton(
                                    title = if (state.isPttVoiceToTextEnabled) "Voice to Text On" else "Voice to Text",
                                    subtitle = if (state.isPttVoiceToTextEnabled) {
                                        "Speak to send text"
                                    } else {
                                        "Send text instead of audio"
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
                                    title = if (state.isPttSilentMode) "Quiet Mode On" else "Quiet Mode",
                                    subtitle = if (state.isPttSilentMode) {
                                        "Audio off · Sends text"
                                    } else {
                                        "Mute live audio"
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
                            }

                            LockScreenQuickControlButton(
                                title = if (state.isVolumeDownVoiceNoteEnabled) "Vol− Voice Note On" else "Vol− for Voice Note",
                                subtitle = if (state.isVolumeDownVoiceNoteEnabled) {
                                    "Hold Volume Down to record a voice note"
                                } else {
                                    "Use Volume Down button to send voice notes"
                                },
                                icon = Icons.Filled.Mic,
                                isActive = state.isVolumeDownVoiceNoteEnabled,
                                accentColor = Color(0xFFF97316),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("lock_screen_vol_voice_note_toggle_button"),
                                onClick = { LivePttSessionManager.toggleVolumeDownVoiceNote(context) }
                            )

                            if (state.isVolumeDownPttEnabled) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    LockScreenQuickControlButton(
                                        title = "Vol− Talk On",
                                        subtitle = if (state.isVolumeAdjustMode) {
                                            "Paused for volume"
                                        } else {
                                            "Hold Vol− to talk"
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
                                        title = if (state.isVolumeAdjustMode) "Volume Active" else "Adjust Volume",
                                        subtitle = "${state.phoneVolumePercent}% volume",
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
                                        color = Color(0xFFF59E0B).copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 2.dp)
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
                                                    text = if (state.isLoudspeakerEnabled) "Speaker Volume" else "Earpiece Volume",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color.White
                                                )
                                                Text(
                                                    text = "${state.phoneVolumePercent}%",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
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
                                                        containerColor = Color.White.copy(alpha = 0.12f),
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
                                                        containerColor = Color.White.copy(alpha = 0.12f),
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
                                    title = "Vol− Talk Off",
                                    subtitle = "Volume Down changes phone volume normally",
                                    icon = Icons.AutoMirrored.Filled.VolumeOff,
                                    isActive = false,
                                    accentColor = Color(0xFF38BDF8),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("lock_screen_volume_down_ptt_toggle"),
                                    onClick = { LivePttSessionManager.toggleVolumeDownPtt(context) }
                                )
                            }

                            // SECTION 3: APPEARANCE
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

                            ControlsSectionLabel("APPEARANCE")

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White.copy(alpha = 0.06f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("lock_screen_layout_switcher_bar")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Layout",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White.copy(alpha = 0.65f),
                                            modifier = Modifier.padding(start = 2.dp, end = 4.dp)
                                        )
                                        availableLayouts.forEach { option ->
                                            val selected = state.selectedLayoutOption == option
                                            val chipLabel = if (option == LockScreenLayoutOption.MATCH_APP_LAYOUT) {
                                                "Match App (${state.matchedAppLayoutLabel})"
                                            } else {
                                                option.label
                                            }
                                            Surface(
                                                onClick = { actions.onSelectLayout(option) },
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (selected) {
                                                    Color(0xFF0EA5E9).copy(alpha = 0.28f)
                                                } else {
                                                    Color.White.copy(alpha = 0.08f)
                                                },
                                                border = BorderStroke(
                                                    width = if (selected) 1.25.dp else 1.dp,
                                                    color = if (selected) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.14f)
                                                ),
                                                modifier = Modifier
                                                    .heightIn(min = 34.dp)
                                                    .testTag("lock_screen_layout_switcher_chip_${option.id.lowercase()}")
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                                ) {
                                                    if (selected) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Check,
                                                            contentDescription = null,
                                                            tint = Color(0xFF7DD3FC),
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = chipLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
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
                                            text = "Theme",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White.copy(alpha = 0.65f),
                                            modifier = Modifier.padding(start = 2.dp, end = 4.dp)
                                        )
                                        availableThemes.forEach { preset ->
                                            val selected = state.selectedBgPreset == preset
                                            val chipLabel = if (preset == LockScreenBackgroundPreset.MATCH_APP_THEME) {
                                                "Match App (${state.matchedAppThemeLabel})"
                                            } else {
                                                preset.label
                                            }
                                            Surface(
                                                onClick = { actions.onSelectBgPreset(preset) },
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (selected) {
                                                    Color(0xFF10B981).copy(alpha = 0.28f)
                                                } else {
                                                    Color.White.copy(alpha = 0.08f)
                                                },
                                                border = BorderStroke(
                                                    width = if (selected) 1.25.dp else 1.dp,
                                                    color = if (selected) Color(0xFF34D399) else Color.White.copy(alpha = 0.14f)
                                                ),
                                                modifier = Modifier
                                                    .heightIn(min = 34.dp)
                                                    .testTag("lock_screen_theme_switcher_chip_${preset.id.lowercase()}")
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                                ) {
                                                    if (selected) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Check,
                                                            contentDescription = null,
                                                            tint = Color(0xFF6EE7B7),
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = chipLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Text(
                                text = when {
                                    state.isVolumeDownPttEnabled && state.isVolumeAdjustMode ->
                                        "Volume keys currently adjust phone volume. Tap Adjust Volume again to resume talking with Volume Down."
                                    state.voiceReplyModeActive -> "Press or hold the main button to reply by voice as a text message."
                                    state.isPttSilentMode -> "Quiet Mode is on — live audio is muted and speaking sends a text message instead."
                                    state.isPttVoiceToTextEnabled -> "Voice to Text is on — speaking sends a text message without live audio."
                                    !state.isVolumeDownPttEnabled -> "Hold the main button to talk live, or tap Voice Note / Call below."
                                    else -> "Hold the main button or Volume Down to talk. Tap Adjust Volume anytime to change volume."
                                },
                                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 15.sp),
                                color = Color.White.copy(alpha = 0.62f),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun pttButtonIcon(state: LockScreenStageUiState): ImageVector = when {
    state.voiceReplyModeActive -> Icons.Filled.RecordVoiceOver
    state.isLocalPttVttOnlyMode -> Icons.Filled.Subtitles
    else -> Icons.Filled.Mic
}

internal fun pttButtonContentDescription(state: LockScreenStageUiState): String = when {
    state.voiceReplyModeActive -> "Press or hold to send a voice-to-text reply"
    state.isLocalPttVttOnlyMode -> "Press or hold to send voice-to-text without live audio"
    else -> "Hold to talk on lock screen"
}

internal fun pttButtonLabel(state: LockScreenStageUiState): String = when {
    state.voiceReplyModeActive && state.isSendingReply -> "Sending…"
    state.voiceReplyModeActive && state.isDictating -> "Listening…"
    state.voiceReplyModeActive -> "Hold to Reply"
    state.isLocalPttVttOnlyMode && state.isVttFinalizing -> "Sending…"
    state.isLocalPttVttOnlyMode && state.isTransmitting ->
        if (state.isSpeechRecognizerReady) "Listening…" else "Starting…"
    state.isLocalPttVttOnlyMode -> "Voice to Text"
    state.isTransmitting -> "Talking"
    else -> "Hold to Talk"
}
