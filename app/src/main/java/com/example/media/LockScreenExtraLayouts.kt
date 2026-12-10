package com.example.media

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.StaffTier
import com.example.ui.components.StaffTierBadge
import com.example.ui.components.usernameColor

/**
 * 1. Command Console — Live studio header, 4-button horizontal command strip,
 *    and wide ergonomic thumb transmit bar at the bottom.
 */
@Composable
internal fun CommandConsoleLockScreenStage(
    context: Context,
    state: LockScreenStageUiState,
    actions: LockScreenStageActions,
    recentDmSection: @Composable () -> Unit
) {
    val isActiveAction = if (state.voiceReplyModeActive) state.isDictating else state.isTransmitting
    val panelBg = Color(0xFF0B111E).copy(alpha = 0.86f)
    val panelBorder = Color.White.copy(alpha = 0.16f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("lock_screen_layout_command_console"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ExtraLayoutTopHeaderBar(
            badgeLabel = "VOX CONSOLE",
            pillLabel = if (isActiveAction) "ON AIR" else if (state.isConnected) "LIVE" else "READY",
            pillTint = if (isActiveAction) state.liveColor else state.ringColor,
            cardBg = panelBg,
            cardBorder = panelBorder,
            state = state,
            actions = actions
        )

        Spacer(Modifier.height(6.dp))
        recentDmSection()
        Spacer(Modifier.height(8.dp))

        // 4-Tile Studio Command Strip (Speaker · Silent · Beep · Vol Key)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ConsoleQuickTile(
                icon = if (state.isLoudspeakerEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.Filled.PhoneInTalk,
                label = if (state.isLoudspeakerEnabled) "Speaker" else "Earpiece",
                active = state.isLoudspeakerEnabled,
                accent = Color(0xFF38BDF8),
                cardBg = panelBg,
                cardBorder = panelBorder,
                enabled = !state.isControlsLocked,
                onClick = { LivePttSessionManager.setLoudspeakerEnabled(context, !state.isLoudspeakerEnabled) },
                modifier = Modifier.weight(1f)
            )
            ConsoleQuickTile(
                icon = if (state.isPttSilentMode) Icons.AutoMirrored.Filled.VolumeOff else Icons.Filled.Hearing,
                label = if (state.isPttSilentMode) "Muted" else "Audio On",
                active = state.isPttSilentMode,
                accent = Color(0xFFF59E0B),
                cardBg = panelBg,
                cardBorder = panelBorder,
                enabled = !state.isControlsLocked,
                onClick = { LivePttSessionManager.setPttSilentMode(context, !state.isPttSilentMode) },
                modifier = Modifier.weight(1f)
            )
            ConsoleQuickTile(
                icon = Icons.Filled.NotificationsActive,
                label = if (state.beepCooldownSec > 0) "${state.beepCooldownSec}s" else "Beep",
                active = state.beepCooldownSec > 0,
                accent = if (state.beepCooldownSec > 0) Color(0xFFEF4444) else Color(0xFF10B981),
                cardBg = panelBg,
                cardBorder = panelBorder,
                enabled = !state.isControlsLocked,
                onClick = actions.onSendBeep,
                modifier = Modifier.weight(1f)
            )
            ConsoleQuickTile(
                icon = Icons.Filled.GraphicEq,
                label = if (state.isVolumeAdjustMode) "Vol Adj" else "Vol Key",
                active = state.isVolumeDownPttEnabled,
                accent = Color(0xFFA78BFA),
                cardBg = panelBg,
                cardBorder = panelBorder,
                enabled = !state.isControlsLocked,
                onClick = {
                    if (state.isVolumeDownPttEnabled) {
                        actions.onToggleVolumeAdjustMode()
                    } else {
                        LivePttSessionManager.setVolumeDownPttEnabled(context, true)
                    }
                },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(8.dp))

        // Channel Telemetry Strip + Wide Bottom Thumb Transmit Console
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = panelBg,
            border = BorderStroke(1.dp, if (isActiveAction) state.liveColor.copy(alpha = 0.65f) else panelBorder),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                ExtraLayoutTargetReadoutRow(state = state)

                if (state.livePttTranscript.isNotBlank() || !state.lastPttTranscriptFeedback.isNullOrBlank()) {
                    Text(
                        text = state.livePttTranscript.ifBlank { state.lastPttTranscriptFeedback.orEmpty() },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFBAE6FD),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Wide Studio Thumb Transmit Bar
                LockScreenPttTouchTarget(
                    context = context,
                    state = state,
                    actions = actions,
                    shape = RoundedCornerShape(18.dp),
                    backgroundBrush = Brush.horizontalGradient(
                        colors = listOf(
                            state.activeCoreColor.copy(alpha = if (isActiveAction) 0.96f else 0.78f),
                            state.ringColor.copy(alpha = if (isActiveAction) 0.92f else 0.64f)
                        )
                    ),
                    borderBrush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isActiveAction) 0.85f else 0.42f),
                            state.ringColor.copy(alpha = 0.85f)
                        )
                    ),
                    borderWidth = if (isActiveAction) 2.5.dp else 1.5.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(min = 96.dp, max = 148.dp)
                        .scale(if (isActiveAction) state.pulseScale.coerceIn(0.98f, 1.03f) else 1f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.24f))
                                .border(1.5.dp, Color.White.copy(alpha = 0.6f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isActiveAction) Icons.Filled.GraphicEq else Icons.Filled.Mic,
                                contentDescription = "Hold to transmit",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    state.voiceReplyModeActive && state.isDictating -> "LISTENING TO REPLY"
                                    state.isTransmitting -> "TRANSMITTING (${state.elapsedSec}s)"
                                    state.voiceReplyModeActive -> "HOLD TO VOICE REPLY"
                                    state.hasLivePttConnection -> "HOLD TO TALK"
                                    else -> "TAP PLUG TO CONNECT"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = state.statusText,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.86f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        LockScreenControlsDrawer(
            context = context,
            state = state,
            actions = actions,
            glassStyle = false
        )
    }
}

/**
 * 2. Minimal Drive — Distraction-free high-contrast deck with an oversized transmit pad
 *    for effortless eyes-free one-thumb operation.
 */
@Composable
internal fun MinimalDriveLockScreenStage(
    context: Context,
    state: LockScreenStageUiState,
    actions: LockScreenStageActions,
    recentDmSection: @Composable () -> Unit
) {
    val isActiveAction = if (state.voiceReplyModeActive) state.isDictating else state.isTransmitting
    val driveBg = Color(0xFF070B12).copy(alpha = 0.86f)
    val driveBorder = Color.White.copy(alpha = 0.20f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("lock_screen_layout_minimal_drive"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ExtraLayoutTopHeaderBar(
            badgeLabel = "VOX DRIVE",
            pillLabel = if (state.isLoudspeakerEnabled) "SPEAKER" else "EARPIECE",
            pillTint = Color(0xFF38BDF8),
            cardBg = driveBg,
            cardBorder = driveBorder,
            state = state,
            actions = actions
        )

        Spacer(Modifier.height(6.dp))
        recentDmSection()
        Spacer(Modifier.height(10.dp))

        // Oversized High-Contrast Transmit Pad
        LockScreenPttTouchTarget(
            context = context,
            state = state,
            actions = actions,
            shape = RoundedCornerShape(32.dp),
            backgroundBrush = Brush.verticalGradient(
                colors = if (isActiveAction) {
                    listOf(state.liveColor.copy(alpha = 0.92f), state.activeCoreColor.copy(alpha = 0.96f))
                } else {
                    listOf(
                        state.activeCoreColor.copy(alpha = 0.34f),
                        Color(0xFF0B1324).copy(alpha = 0.92f)
                    )
                }
            ),
            borderBrush = Brush.verticalGradient(
                colors = listOf(
                    if (isActiveAction) Color.White else state.ringColor.copy(alpha = 0.85f),
                    state.ringColor.copy(alpha = 0.38f)
                )
            ),
            borderWidth = if (isActiveAction) 3.dp else 2.dp,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .scale(if (isActiveAction) state.pulseScale.coerceIn(0.985f, 1.025f) else 1f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .clip(CircleShape)
                        .background(
                            if (isActiveAction) Color.White.copy(alpha = 0.22f)
                            else state.activeCoreColor.copy(alpha = 0.28f)
                        )
                        .border(2.dp, Color.White.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isActiveAction) Icons.Filled.GraphicEq else Icons.Filled.TouchApp,
                        contentDescription = "Oversized hold-to-talk pad",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = state.effectivePeerName.ifBlank { "Private Chat" },
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = when {
                        state.isTransmitting -> "LIVE TRANSMIT · ${state.elapsedSec}s / ${state.maxSec}s"
                        !state.remoteSpeakingName.isNullOrBlank() -> "${state.remoteSpeakingName} SPEAKING"
                        state.voiceReplyModeActive && state.isDictating -> "LISTENING…"
                        state.hasLivePttConnection -> "PRESS & HOLD ANYWHERE"
                        else -> state.statusText
                    },
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp
                    ),
                    color = if (isActiveAction) Color.White else Color(0xFFBAE6FD),
                    maxLines = 2,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        LockScreenControlsDrawer(
            context = context,
            state = state,
            actions = actions,
            glassStyle = true
        )
    }
}

/**
 * 3. Broadcast Pro (TACTICAL_SPLIT) — Asymmetric dual-pane studio deck with live channel
 *    monitor + stacked utility switches on the left and a tall ergonomic thumb paddle on the right.
 */
@Composable
internal fun BroadcastProLockScreenStage(
    context: Context,
    state: LockScreenStageUiState,
    actions: LockScreenStageActions,
    recentDmSection: @Composable () -> Unit
) {
    val isActiveAction = if (state.voiceReplyModeActive) state.isDictating else state.isTransmitting
    val studioBg = Color(0xFF0A101D).copy(alpha = 0.88f)
    val studioBorder = Color.White.copy(alpha = 0.16f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("lock_screen_layout_tactical_split"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ExtraLayoutTopHeaderBar(
            badgeLabel = "BROADCAST PRO",
            pillLabel = if (isActiveAction) "TX ${state.elapsedSec}s" else "CH 1",
            pillTint = if (isActiveAction) state.liveColor else Color(0xFF10B981),
            cardBg = studioBg,
            cardBorder = studioBorder,
            state = state,
            actions = actions
        )

        Spacer(Modifier.height(6.dp))
        recentDmSection()
        Spacer(Modifier.height(8.dp))

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val isShortDeck = maxHeight < 290.dp
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Left Pane: Channel Monitor + Stacked Instant Toggles
                Column(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(if (isShortDeck) 4.dp else 6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = studioBg,
                        border = BorderStroke(1.dp, studioBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(if (isShortDeck) 8.dp else 10.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Radio,
                                    contentDescription = "Broadcast channel",
                                    tint = state.ringColor,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "CHANNEL",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.7.sp
                                    ),
                                    color = Color.White.copy(alpha = 0.7f),
                                    maxLines = 1
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = state.effectivePeerName.ifBlank { "Standby" },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = if (isShortDeck) 1 else 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = state.statusText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = if (isShortDeck) 10.sp else 11.sp),
                                    color = if (isActiveAction) state.liveColor else Color(0xFF93C5FD),
                                    maxLines = if (isShortDeck) 1 else 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    ConsoleQuickTile(
                        icon = if (state.isLoudspeakerEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.Filled.PhoneInTalk,
                        label = if (state.isLoudspeakerEnabled) "Speaker On" else "Earpiece",
                        active = state.isLoudspeakerEnabled,
                        accent = Color(0xFF38BDF8),
                        cardBg = studioBg,
                        cardBorder = studioBorder,
                        compactHeight = isShortDeck,
                        enabled = !state.isControlsLocked,
                        onClick = { LivePttSessionManager.setLoudspeakerEnabled(context, !state.isLoudspeakerEnabled) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    ConsoleQuickTile(
                        icon = if (state.isPttSilentMode) Icons.AutoMirrored.Filled.VolumeOff else Icons.Filled.Hearing,
                        label = if (state.isPttSilentMode) "Rx Muted" else "Rx Live",
                        active = state.isPttSilentMode,
                        accent = Color(0xFFF59E0B),
                        cardBg = studioBg,
                        cardBorder = studioBorder,
                        compactHeight = isShortDeck,
                        enabled = !state.isControlsLocked,
                        onClick = { LivePttSessionManager.setPttSilentMode(context, !state.isPttSilentMode) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    ConsoleQuickTile(
                        icon = Icons.Filled.NotificationsActive,
                        label = if (state.beepCooldownSec > 0) "Wait ${state.beepCooldownSec}s" else "Alert Beep",
                        active = state.beepCooldownSec > 0,
                        accent = Color(0xFF10B981),
                        cardBg = studioBg,
                        cardBorder = studioBorder,
                        compactHeight = isShortDeck,
                        enabled = !state.isControlsLocked,
                        onClick = actions.onSendBeep,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Right Pane: Tall Ergonomic Vertical Thumb Transmit Paddle
                LockScreenPttTouchTarget(
                    context = context,
                    state = state,
                    actions = actions,
                    shape = RoundedCornerShape(22.dp),
                    backgroundBrush = Brush.verticalGradient(
                        colors = listOf(
                            state.activeCoreColor.copy(alpha = if (isActiveAction) 0.96f else 0.72f),
                            state.ringColor.copy(alpha = if (isActiveAction) 0.90f else 0.45f),
                            Color(0xFF0A1628).copy(alpha = 0.92f)
                        )
                    ),
                    borderBrush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isActiveAction) 0.9f else 0.45f),
                            state.ringColor.copy(alpha = 0.75f)
                        )
                    ),
                    borderWidth = if (isActiveAction) 2.5.dp else 1.5.dp,
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight()
                        .scale(if (isActiveAction) state.pulseScale.coerceIn(0.985f, 1.02f) else 1f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.25f))
                                .border(2.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isActiveAction) Icons.Filled.GraphicEq else Icons.Filled.Mic,
                                contentDescription = "Vertical thumb transmit paddle",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = if (isActiveAction) "ON AIR" else "HOLD\nTO TALK",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            ),
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        if (state.isTransmitting) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "${state.elapsedSec}s",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        LockScreenControlsDrawer(
            context = context,
            state = state,
            actions = actions,
            glassStyle = false
        )
    }
}

@Composable
private fun ExtraLayoutTopHeaderBar(
    badgeLabel: String,
    pillLabel: String,
    pillTint: Color,
    cardBg: Color,
    cardBorder: Color,
    state: LockScreenStageUiState,
    actions: LockScreenStageActions
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = cardBg,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier
                .weight(1f, fill = false)
                .padding(end = 8.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(pillTint)
                )
                Text(
                    text = badgeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    letterSpacing = 0.9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = pillTint.copy(alpha = 0.22f)
                ) {
                    Text(
                        text = pillLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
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
                context = androidx.compose.ui.platform.LocalContext.current,
                state = state,
                actions = actions,
                shape = RoundedCornerShape(12.dp),
                idleContainerColor = cardBg,
                idleBorderColor = Color(0xFFFB923C).copy(alpha = 0.65f)
            )
            LockScreenVoiceCallIconButton(
                state = state,
                actions = actions,
                shape = RoundedCornerShape(12.dp),
                idleContainerColor = cardBg,
                idleBorderColor = Color(0xFF34D399).copy(alpha = 0.55f)
            )
            LockScreenConnectPttIconButton(
                state = state,
                actions = actions,
                shape = RoundedCornerShape(12.dp),
                idleContainerColor = cardBg,
                idleBorderColor = cardBorder
            )
            Surface(
                onClick = actions.onToggleShowRecentDm,
                shape = RoundedCornerShape(12.dp),
                color = when {
                    state.isControlsLocked -> Color(0xFFF59E0B).copy(alpha = 0.28f)
                    state.showRecentDm -> Color(0xFF0EA5E9).copy(alpha = 0.24f)
                    else -> cardBg
                },
                border = BorderStroke(
                    1.dp,
                    when {
                        state.isControlsLocked -> Color(0xFFFBBF24).copy(alpha = 0.85f)
                        state.showRecentDm -> Color(0xFF38BDF8).copy(alpha = 0.65f)
                        else -> cardBorder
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
                            else -> Color.White.copy(alpha = 0.85f)
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Surface(
                onClick = actions.onClose,
                enabled = !state.isControlsLocked,
                shape = RoundedCornerShape(12.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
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
}

@Composable
private fun ExtraLayoutTargetReadoutRow(state: LockScreenStageUiState) {
    val activeHeaderTier = state.activeHeaderDm?.senderTierEnum() ?: StaffTier.USER
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = state.effectivePeerName.ifBlank { "Private Chat" },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (activeHeaderTier != StaffTier.USER) usernameColor(activeHeaderTier) else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (activeHeaderTier != StaffTier.USER) {
                    StaffTierBadge(tier = activeHeaderTier)
                }
            }
            Text(
                text = if (!state.remoteSpeakingName.isNullOrBlank()) {
                    "${state.remoteSpeakingName} is speaking"
                } else {
                    state.statusText
                },
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.76f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ConsoleQuickTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    cardBg: Color,
    cardBorder: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compactHeight: Boolean = false,
    enabled: Boolean = true
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = if (active) accent.copy(alpha = 0.22f) else cardBg,
        border = BorderStroke(1.dp, if (active) accent.copy(alpha = 0.72f) else cardBorder),
        modifier = modifier
            .heightIn(min = if (compactHeight) 44.dp else 48.dp)
            .alpha(if (enabled) 1f else 0.35f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = if (compactHeight) 5.dp else 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compactHeight) 2.dp else 3.dp, Alignment.CenterVertically)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) accent else Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(if (compactHeight) 14.dp else 16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compactHeight) 9.5.sp else 10.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
