package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardVoice
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.VoxTheme

/**
 * Compact app-wide indicator & live dictation pill shown when the user has pinned a DM
 * to receive all hardware Volume Key Down Voice-to-Text replies while navigating the app.
 */
@Composable
fun VolumeDownVttTargetPill(
    visible: Boolean,
    peerName: String,
    isListening: Boolean,
    isFinalizing: Boolean,
    isSpeechReady: Boolean,
    liveTranscript: String,
    bottomPadding: Dp,
    onOpenTargetDm: () -> Unit,
    onSendNow: () -> Unit,
    onCancelListening: () -> Unit,
    onHideBanner: (() -> Unit)? = null,
    onClearTarget: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    val popup = VoxTheme.popupStyle
    val activeDictation = isListening || isFinalizing
    val accent = when {
        activeDictation -> SafetyEmerald
        else -> vox.signatureGradientStart
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
            .navigationBarsPadding()
            .padding(
                start = popup.bannerHorizontalPadding,
                end = popup.bannerHorizontalPadding,
                bottom = bottomPadding
            )
    ) {
        Surface(
            shape = popup.bannerShape,
            color = popup.surfaceColor(vox),
            tonalElevation = if (popup.useGlassSurface) 2.dp else 4.dp,
            shadowElevation = popup.shadowElevation,
            border = popup.borderStroke(vox, accent = accent),
            modifier = Modifier
                .widthIn(max = 360.dp)
                .clip(popup.bannerShape)
                .clickable(enabled = !activeDictation, onClick = onOpenTargetDm)
                .testTag(if (activeDictation) "global_vol_vtt_listening_pill" else "global_vol_vtt_target_pill")
        ) {
            VoxLayoutAccentFrame(accentColor = accent) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = if (activeDictation) 0.22f else 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardVoice,
                        contentDescription = if (activeDictation) "Listening for Voice-to-Text" else "Volume Down VTT target",
                        tint = accent,
                        modifier = Modifier.size(17.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = when {
                            isFinalizing -> "Sending to $peerName..."
                            isListening -> if (isSpeechReady) "Listening → $peerName" else "Starting mic → $peerName"
                            else -> "Vol- VTT → $peerName"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = if (activeDictation) accent else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            activeDictation && liveTranscript.isNotBlank() -> liveTranscript
                            isFinalizing -> "Finalizing message..."
                            isListening -> "Speak now · Tap Send or Vol- to send"
                            else -> "Press Vol Down anywhere to reply"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isListening) {
                    IconButton(
                        onClick = onSendNow,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("global_vol_vtt_send_button")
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
                                contentDescription = "Send Voice-to-Text now",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onCancelListening,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("global_vol_vtt_cancel_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cancel Voice-to-Text",
                            tint = LiveCoral,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else if (!isFinalizing) {
                    if (onHideBanner != null) {
                        IconButton(
                            onClick = onHideBanner,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("global_vol_vtt_hide_banner_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VisibilityOff,
                                contentDescription = "Hide Volume Down VTT banner",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onClearTarget,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("global_vol_vtt_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear Volume Down VTT target",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            }
        }
    }
}

/**
 * Compact app-wide indicator & live recording pill shown when the user has pinned a DM
 * for Volume Key Down Voice Notes OR is actively recording/sending a Volume Down voice note
 * anywhere in the app.
 */
@Composable
fun VolumeDownVoiceNoteTargetPill(
    visible: Boolean,
    peerName: String,
    isRecording: Boolean,
    isSending: Boolean,
    elapsedSec: Int,
    bottomPadding: Dp,
    onOpenTargetDm: (() -> Unit)?,
    onSendNow: () -> Unit,
    onCancelRecording: () -> Unit,
    onHideBanner: (() -> Unit)? = null,
    onClearTarget: (() -> Unit)? = null,
    maxDurationSec: Int? = null,
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    val popup = VoxTheme.popupStyle
    val activeCapture = isRecording || isSending
    val accent = when {
        isRecording -> LiveCoral
        isSending -> SafetyEmerald
        else -> vox.signatureGradientEnd
    }
    val formattedTimer = remember(elapsedSec, maxDurationSec) {
        val m = elapsedSec / 60
        val s = elapsedSec % 60
        val cur = "$m:${s.toString().padStart(2, '0')}"
        if (maxDurationSec != null) {
            val mm = maxDurationSec / 60
            val ms = maxDurationSec % 60
            "$cur / $mm:${ms.toString().padStart(2, '0')}"
        } else {
            "$cur · Unlimited"
        }
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
            .navigationBarsPadding()
            .padding(
                start = popup.bannerHorizontalPadding,
                end = popup.bannerHorizontalPadding,
                bottom = bottomPadding
            )
    ) {
        Surface(
            shape = popup.bannerShape,
            color = popup.surfaceColor(vox),
            tonalElevation = if (popup.useGlassSurface) 2.dp else 4.dp,
            shadowElevation = popup.shadowElevation,
            border = popup.borderStroke(vox, accent = accent),
            modifier = Modifier
                .widthIn(max = 360.dp)
                .clip(popup.bannerShape)
                .clickable(enabled = !activeCapture && onOpenTargetDm != null) {
                    onOpenTargetDm?.invoke()
                }
                .testTag(if (activeCapture) "global_vol_voice_note_recording_pill" else "global_vol_voice_note_target_pill")
        ) {
            VoxLayoutAccentFrame(accentColor = accent) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = if (activeCapture) 0.24f else 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = if (activeCapture) "Recording voice note" else "Volume Down Voice Notes target",
                        tint = accent,
                        modifier = Modifier.size(17.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = when {
                            isSending -> "Sending Voice Note → $peerName..."
                            isRecording -> "Recording $formattedTimer → $peerName"
                            else -> "Vol- Voice Notes → $peerName"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = if (activeCapture) accent else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            isSending -> "Uploading audio clip..."
                            isRecording -> "Release Vol- or tap Send to deliver"
                            else -> "Hold Vol Down anywhere to send voice note"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isRecording) {
                    IconButton(
                        onClick = onSendNow,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("global_vol_voice_note_send_button")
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
                                contentDescription = "Send voice note now",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onCancelRecording,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("global_vol_voice_note_cancel_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cancel voice note",
                            tint = LiveCoral,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else if (!isSending) {
                    if (onHideBanner != null) {
                        IconButton(
                            onClick = onHideBanner,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("global_vol_voice_note_hide_banner_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VisibilityOff,
                                contentDescription = "Hide Volume Down Voice Notes banner",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (onClearTarget != null) {
                        IconButton(
                            onClick = onClearTarget,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("global_vol_voice_note_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear Volume Down Voice Notes target",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            }
        }
    }
}
