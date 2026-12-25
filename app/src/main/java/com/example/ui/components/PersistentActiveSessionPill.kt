package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.media.AudioOutputRoute
import com.example.media.AudioOutputRouteManager
import com.example.media.LivePttSessionManager
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class ActiveSessionPillKind {
    DM_CALL,
    LIVE_ROOM,
    PTT_LIVE
}

data class PersistentSessionPillState(
    val kind: ActiveSessionPillKind,
    val title: String,
    val subtitle: String,
    val isSpeakingOrLive: Boolean,
    val isMuted: Boolean,
    val isMicControl: Boolean,
    val isTransmitting: Boolean = false,
    val isVideoActive: Boolean = false,
    val startedAtMillis: Long = 0L,
    val targetRoute: String,
    val badgeLabel: String? = null
)

/**
 * Floating draggable "Now Talking / Live PTT / Active Call" banner shown across the app.
 * - Supports dragging anywhere within screen bounds.
 * - For Live PTT when Volume Down PTT is NOT selected, pressing and holding the banner body transmits audio.
 * - Includes Speaker output toggle, Mute/Unmute, and Hang Up buttons.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PersistentActiveSessionPill(
    state: PersistentSessionPillState?,
    onReturnToSession: () -> Unit,
    onToggleMute: () -> Unit,
    onEndSession: () -> Unit,
    onToggleVideo: (() -> Unit)? = null,
    allowHoldToTransmit: Boolean = false,
    onHoldToTransmitChanged: ((Boolean) -> Unit)? = null,
    showSpeakerToggle: Boolean = false,
    isSpeakerMuted: Boolean = false,
    onToggleSpeakerMute: (() -> Unit)? = null,
    onCycleAudioRoute: ((String) -> Unit)? = null,
    onAddUser: (() -> Unit)? = null,
    onBadgeClick: (() -> Unit)? = null,
    showOpenFloatingPttButton: Boolean = false,
    isFloatingPttOpen: Boolean = false,
    onOpenFloatingPtt: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var showVolumeControls by remember { mutableStateOf(false) }
    var volumeAdjustClaimedByPill by remember { mutableStateOf(false) }

    LaunchedEffect(state == null, state?.kind) {
        if (state == null) {
            dragOffsetX = 0f
            dragOffsetY = 0f
        }
        if (state == null || state.kind != ActiveSessionPillKind.PTT_LIVE) {
            if (showVolumeControls) {
                showVolumeControls = false
            }
        }
    }

    LaunchedEffect(showVolumeControls) {
        if (showVolumeControls) {
            volumeAdjustClaimedByPill = true
            LivePttSessionManager.setVolumeAdjustPanelOpen("banner_volume_panel", true)
        } else if (volumeAdjustClaimedByPill) {
            volumeAdjustClaimedByPill = false
            LivePttSessionManager.setVolumeAdjustPanelOpen("banner_volume_panel", false)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (volumeAdjustClaimedByPill) {
                volumeAdjustClaimedByPill = false
                LivePttSessionManager.setVolumeAdjustPanelOpen("banner_volume_panel", false)
            }
        }
    }

    val hostView = LocalView.current
    val density = LocalDensity.current
    var pillWidthPx by remember { mutableIntStateOf(0) }
    var pillHeightPx by remember { mutableIntStateOf(0) }
    val hostWidthPx = hostView.width.toFloat()
        .takeIf { it > 0f }
        ?: with(density) { 360.dp.toPx() }
    val hostHeightPx = hostView.height.toFloat()
        .takeIf { it > 0f }
        ?: with(density) { 640.dp.toPx() }

    val clampOffsets: (Float, Float) -> Pair<Float, Float> = { rawX, rawY ->
        val maxHorizontalOffset = ((hostWidthPx - pillWidthPx.toFloat()) / 2f).coerceAtLeast(0f)
        val maxDownwardOffset = (hostHeightPx - pillHeightPx.toFloat() - with(density) { 64.dp.toPx() })
            .coerceAtLeast(0f)
        rawX.coerceIn(-maxHorizontalOffset, maxHorizontalOffset) to rawY.coerceIn(0f, maxDownwardOffset)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .offset {
                val (clampedX, clampedY) = clampOffsets(dragOffsetX, dragOffsetY)
                IntOffset(clampedX.roundToInt(), clampedY.roundToInt())
            },
        contentAlignment = Alignment.TopCenter
    ) {
        val pillPopup = VoxTheme.popupStyle
        AnimatedVisibility(
            visible = state != null,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(tween(180)),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(
                    horizontal = pillPopup.bannerHorizontalPadding,
                    vertical = if (pillPopup.isCompact) 4.dp else 6.dp
                )
        ) {
            val current = state ?: return@AnimatedVisibility
            var nowMs by remember(current.startedAtMillis) { mutableLongStateOf(System.currentTimeMillis()) }
            LaunchedEffect(current.startedAtMillis) {
                if (current.startedAtMillis > 0L) {
                    while (true) {
                        delay(1000L)
                        nowMs = System.currentTimeMillis()
                    }
                }
            }
            val elapsedLabel = remember(current.startedAtMillis, nowMs) {
                if (current.startedAtMillis <= 0L) ""
                else {
                    val sec = ((nowMs - current.startedAtMillis) / 1000L).coerceAtLeast(0L)
                    val mins = sec / 60L
                    val remSec = sec % 60L
                    "%d:%02d".format(mins, remSec)
                }
            }

            val vox = VoxTheme.colors
            val accentColor = when {
                current.isTransmitting -> vox.signatureGradientEnd
                current.isSpeakingOrLive && current.kind == ActiveSessionPillKind.PTT_LIVE -> vox.signatureGradientEnd
                current.kind == ActiveSessionPillKind.DM_CALL && (isSpeakerMuted || current.isMuted) -> ModAmber
                current.kind == ActiveSessionPillKind.DM_CALL -> SafetyEmerald
                current.kind == ActiveSessionPillKind.LIVE_ROOM -> vox.signatureGradientMid
                else -> SafetyEmerald
            }
            val containerBg = if (current.isTransmitting) {
                Color(0xFF281236).copy(alpha = 0.96f)
            } else {
                vox.activePillStart.copy(alpha = 0.96f)
            }
            val leadIcon: ImageVector = when {
                current.isVideoActive -> Icons.Rounded.Videocam
                current.kind == ActiveSessionPillKind.DM_CALL -> Icons.Rounded.Call
                current.kind == ActiveSessionPillKind.LIVE_ROOM -> Icons.Rounded.GraphicEq
                else -> Icons.Rounded.RecordVoiceOver
            }

            val pulseTransition = rememberInfiniteTransition(label = "active_session_pill_pulse")
            val pulseAlpha by pulseTransition.animateFloat(
                initialValue = 0.45f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = if (current.isSpeakingOrLive || current.isTransmitting) 480 else 1100,
                        easing = FastOutSlowInEasing
                    ),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "active_session_pill_alpha"
            )

            val haptic = LocalHapticFeedback.current
            val gestureScope = rememberCoroutineScope()
            val latestAllowHold by rememberUpdatedState(allowHoldToTransmit && onHoldToTransmitChanged != null)
            val latestOnHoldChanged by rememberUpdatedState(onHoldToTransmitChanged)
            val latestOnReturn by rememberUpdatedState(onReturnToSession)
            var isLocallyHoldingToTalk by remember { mutableStateOf(false) }

            DisposableEffect(allowHoldToTransmit, current.kind, current.targetRoute) {
                onDispose {
                    if (isLocallyHoldingToTalk) {
                        isLocallyHoldingToTalk = false
                        latestOnHoldChanged?.invoke(false)
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .onSizeChanged { size ->
                        pillWidthPx = size.width
                        pillHeightPx = size.height
                    }
            ) {
            Surface(
                shape = pillPopup.bannerShape,
                color = containerBg.copy(alpha = if (pillPopup.useGlassSurface) 0.90f else 0.96f),
                shadowElevation = pillPopup.shadowElevation,
                border = BorderStroke(
                    width = if (current.isTransmitting) 2.dp else 1.5.dp,
                    color = accentColor.copy(alpha = if (current.isSpeakingOrLive || current.isTransmitting) pulseAlpha else 0.72f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .heightIn(max = 84.dp)
                    .testTag("persistent_active_session_pill")
            ) {
                VoxLayoutAccentFrame(accentColor = accentColor) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // Main pill body:
                    // - Quick tap -> open session / DM
                    // - Drag -> float anywhere on screen
                    // - Press & hold (when Volume Down PTT is NOT selected) -> transmit PTT audio
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(999.dp))
                            .pointerInput(current.kind, current.targetRoute) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    down.consume()
                                    var movedPastSlop = false
                                    var holdActive = false
                                    var completedNormally = false
                                    val startPos = down.position
                                    val touchSlop = viewConfiguration.touchSlop
                                    val holdDelayMs = 170L
                                    var holdJob: Job? = if (latestAllowHold) {
                                        gestureScope.launch {
                                            delay(holdDelayMs)
                                            if (!movedPastSlop) {
                                                holdActive = true
                                                isLocallyHoldingToTalk = true
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                latestOnHoldChanged?.invoke(true)
                                            }
                                        }
                                    } else {
                                        null
                                    }

                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id }
                                                ?: event.changes.firstOrNull()
                                                ?: break
                                            if (!change.pressed) {
                                                change.consume()
                                                completedNormally = true
                                                break
                                            }
                                            val delta = change.position - startPos
                                            if (!movedPastSlop && !holdActive && delta.getDistance() > touchSlop) {
                                                movedPastSlop = true
                                                holdJob?.cancel()
                                                holdJob = null
                                            }
                                            if (movedPastSlop) {
                                                val dragChange = change.positionChange()
                                                if (dragChange != Offset.Zero) {
                                                    change.consume()
                                                    val (nextX, nextY) = clampOffsets(
                                                        dragOffsetX + dragChange.x,
                                                        dragOffsetY + dragChange.y
                                                    )
                                                    dragOffsetX = nextX
                                                    dragOffsetY = nextY
                                                }
                                            }
                                        }
                                    } finally {
                                        holdJob?.cancel()
                                        if (holdActive) {
                                            holdActive = false
                                            isLocallyHoldingToTalk = false
                                            latestOnHoldChanged?.invoke(false)
                                        } else if (completedNormally && !movedPastSlop) {
                                            latestOnReturn()
                                        }
                                    }
                                }
                            }
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                            .testTag("persistent_pill_return_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = if (current.isTransmitting) 0.34f else 0.22f))
                        ) {
                            Icon(
                                imageVector = if (current.isTransmitting) Icons.Rounded.Mic else leadIcon,
                                contentDescription = if (current.isTransmitting) "Transmitting live PTT audio" else null,
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(2.dp)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(accentColor.copy(alpha = pulseAlpha))
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = current.title,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (current.isTransmitting) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = LiveCoral
                                    ) {
                                        Text(
                                            text = "LIVE",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 9.sp
                                            ),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                } else if (elapsedLabel.isNotBlank()) {
                                    Text(
                                        text = elapsedLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        ),
                                        color = accentColor
                                    )
                                }
                                if (!current.badgeLabel.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .then(
                                                if (onBadgeClick != null) {
                                                    Modifier.clickable(onClick = onBadgeClick)
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .testTag("persistent_pill_multi_ptt_badge")
                                    ) {
                                        Text(
                                            text = current.badgeLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 9.sp
                                            ),
                                            color = Color.White,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = current.subtitle,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = if (current.isTransmitting) Color(0xFFFFB3C1) else Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (current.kind == ActiveSessionPillKind.DM_CALL) {
                        // Unified DM video/audio controls: Video toggle, Mic + Mute, and End (ends both video & audio)
                        if (onToggleVideo != null) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .width(40.dp)
                                    .height(48.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onToggleVideo)
                                    .testTag("persistent_pill_video_button")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (current.isVideoActive) MaterialTheme.colorScheme.primary
                                            else Color.White.copy(alpha = 0.14f)
                                        )
                                ) {
                                    Icon(
                                        imageVector = if (current.isVideoActive) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                                        contentDescription = if (current.isVideoActive) "End my video" else "Turn on video",
                                        tint = if (current.isVideoActive) MaterialTheme.colorScheme.onPrimary else Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Mic icon + Mute button (mutes/unmutes mic)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onToggleMute)
                                .padding(horizontal = 2.dp)
                                .testTag("persistent_pill_mute_button")
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (current.isMuted) ModAmber.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.16f),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (current.isMuted) ModAmber.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.28f)
                                )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (current.isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                        contentDescription = if (current.isMuted) "Unmute microphone" else "Mute microphone",
                                        tint = if (current.isMuted) ModAmber else Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (current.isMuted) "Muted" else "Mute",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        ),
                                        color = if (current.isMuted) ModAmber else Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // End button (ends both video and audio)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onEndSession)
                                .padding(horizontal = 2.dp)
                                .testTag("persistent_pill_end_button")
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = LiveCoral
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CallEnd,
                                        contentDescription = if (current.isVideoActive) "End video and audio" else "End call",
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "End",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.sp
                                        ),
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    } else {
                        // Quick PTT button on live PTT banner: opens Floating PTT button and disables Volume Down
                        if (current.kind == ActiveSessionPillKind.PTT_LIVE &&
                            showOpenFloatingPttButton &&
                            onOpenFloatingPtt != null
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(onClick = onOpenFloatingPtt)
                                    .padding(horizontal = 1.dp)
                                    .testTag("persistent_pill_open_floating_ptt_button")
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isFloatingPttOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isFloatingPttOpen) Color.White.copy(alpha = 0.55f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                                    )
                                ) {
                                    Text(
                                        text = "PTT",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.sp
                                        ),
                                        color = if (isFloatingPttOpen) MaterialTheme.colorScheme.onPrimary else Color.White,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        // Quick Add User to PTT Session (+ icon)
                        if (current.kind == ActiveSessionPillKind.PTT_LIVE && onAddUser != null) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .width(30.dp)
                                    .height(48.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onAddUser)
                                    .testTag("persistent_pill_add_user_button")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(SafetyEmerald.copy(alpha = 0.24f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Add user to PTT session",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        // Phone Volume control ("V" icon) on live PTT banner
                        if (current.kind == ActiveSessionPillKind.PTT_LIVE) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .width(30.dp)
                                    .height(48.dp)
                                    .clip(CircleShape)
                                    .semantics {
                                        contentDescription = if (showVolumeControls) {
                                            "Hide phone volume controls"
                                        } else {
                                            "Change phone volume"
                                        }
                                    }
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showVolumeControls = !showVolumeControls
                                    }
                                    .testTag("persistent_pill_volume_button")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (showVolumeControls) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (showVolumeControls) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.68f)
                                    ),
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "V",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.sp
                                            ),
                                            color = if (showVolumeControls) MaterialTheme.colorScheme.onPrimary else Color.White,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        // Speaker button on PTT_LIVE
                        if (showSpeakerToggle) {
                            AudioOutputSwitcherButton(
                                testTag = "persistent_pill_speaker_button",
                                isAudioSessionActive = true,
                                onDarkSurface = true,
                                circleSize = 28.dp,
                                touchWidth = 32.dp,
                                iconSize = 15.dp
                            )
                        }

                        // Quick Mute / Unmute button (48dp touch height)
                        val muteIcon = if (current.isMicControl) {
                            if (current.isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic
                        } else {
                            if (current.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeMute
                        }
                        val muteContentDesc = if (current.isMicControl) {
                            if (current.isMuted) "Unmute microphone" else "Mute microphone"
                        } else {
                            if (current.isMuted) "Unmute audio" else "Mute audio (receive voice-to-text only)"
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .width(32.dp)
                                .height(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onToggleMute)
                                .testTag("persistent_pill_mute_button")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (current.isMuted) ModAmber.copy(alpha = 0.28f)
                                        else Color.White.copy(alpha = 0.14f)
                                    )
                            ) {
                                Icon(
                                    imageVector = muteIcon,
                                    contentDescription = muteContentDesc,
                                    tint = if (current.isMuted) ModAmber else Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }

                        // Quick End / Leave Session button (48dp touch height)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .width(32.dp)
                                .height(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onEndSession)
                                .testTag("persistent_pill_end_button")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(LiveCoral)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CallEnd,
                                    contentDescription = "End active session",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
                }
            }

            AnimatedVisibility(
                visible = current.kind == ActiveSessionPillKind.PTT_LIVE && showVolumeControls,
                enter = fadeIn(tween(150)) + slideInVertically(initialOffsetY = { -it / 4 }),
                exit = fadeOut(tween(120)) + slideOutVertically(targetOffsetY = { -it / 4 })
            ) {
                DmQuickVolumeControlCard(
                    preferCallStream = true,
                    onDismiss = { showVolumeControls = false },
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            }
        }
    }
}
