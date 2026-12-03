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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoiceCyan
import kotlinx.coroutines.delay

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
    val isVideoActive: Boolean = false,
    val startedAtMillis: Long = 0L,
    val targetRoute: String
)

/**
 * Compact persistent "Now Talking / Active Call" floating top pill shown whenever the user
 * has an active DM Call, minimized Live Room, or Live PTT thread while browsing elsewhere in VOX.
 * Provides 1-tap return to the live session plus 48dp quick Mute/Unmute and End/Leave controls.
 */
@Composable
fun PersistentActiveSessionPill(
    state: PersistentSessionPillState?,
    onReturnToSession: () -> Unit,
    onToggleMute: () -> Unit,
    onEndSession: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = state != null,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(tween(180)),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(tween(150)),
        modifier = modifier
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

        val accentColor = when {
            current.isSpeakingOrLive && current.kind == ActiveSessionPillKind.PTT_LIVE -> LiveCoral
            current.kind == ActiveSessionPillKind.DM_CALL -> SafetyEmerald
            current.kind == ActiveSessionPillKind.LIVE_ROOM -> VoiceCyan
            else -> SafetyEmerald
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
                animation = tween(durationMillis = if (current.isSpeakingOrLive) 550 else 1100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "active_session_pill_alpha"
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xFF0E1624).copy(alpha = 0.95f),
                shadowElevation = 10.dp,
                border = BorderStroke(
                    width = 1.5.dp,
                    color = accentColor.copy(alpha = if (current.isSpeakingOrLive) pulseAlpha else 0.72f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .testTag("persistent_active_session_pill")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Tap target: jump straight back to the live Room / DM Call / PTT thread
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onReturnToSession)
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                            .testTag("persistent_pill_return_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = 0.22f))
                        ) {
                            Icon(
                                imageVector = leadIcon,
                                contentDescription = null,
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
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                if (elapsedLabel.isNotBlank()) {
                                    Text(
                                        text = elapsedLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        ),
                                        color = accentColor
                                    )
                                }
                            }
                            Text(
                                text = current.subtitle,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Quick Mute / Unmute button (48dp touch target)
                    val muteIcon = if (current.isMicControl) {
                        if (current.isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic
                    } else {
                        if (current.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp
                    }
                    val muteContentDesc = if (current.isMicControl) {
                        if (current.isMuted) "Unmute microphone" else "Mute microphone"
                    } else {
                        if (current.isMuted) "Unmute audio" else "Mute audio"
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onToggleMute)
                            .testTag("persistent_pill_mute_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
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
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Quick End / Leave Session button (48dp touch target)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onEndSession)
                            .testTag("persistent_pill_end_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(LiveCoral)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CallEnd,
                                contentDescription = "End active session",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
