package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notifications.VolVttIncomingDmBannerEvent
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.VoxTheme

/**
 * In-app top floating message banner shown while the user browses elsewhere in the app
 * and receives a new message from their Volume-Down Voice-to-Text or Volume-Down PTT Voice Notes DM target.
 * If the incoming message is a voice note, renders an inline Play/Stop bar with live playback progress
 * right inside the banner so the user can listen without leaving their current screen.
 */
@Composable
fun VolVttIncomingMessageBanner(
    event: VolVttIncomingDmBannerEvent?,
    senderPhotoBase64: String = "",
    isVoiceNotePlaying: Boolean = false,
    isVoiceNoteLoading: Boolean = false,
    voiceNoteProgress: Float = 0f,
    onTogglePlayVoiceNote: (VolVttIncomingDmBannerEvent) -> Unit = {},
    onOpenDm: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    val popup = VoxTheme.popupStyle
    AnimatedVisibility(
        visible = event != null,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier
            .statusBarsPadding()
            .padding(
                horizontal = popup.bannerHorizontalPadding,
                vertical = if (popup.isCompact) 4.dp else 8.dp
            )
            .widthIn(max = 520.dp)
            .fillMaxWidth()
    ) {
        val current = event ?: return@AnimatedVisibility
        val accentColor = if (current.isVoiceNoteTarget) LiveCoral else SnapBlue
        val activeBorderAccent = if (isVoiceNotePlaying) SafetyEmerald else accentColor
        val badgeText = if (current.isVoiceNoteTarget) "VOL- VOICE NOTE" else "VOL- VTT"
        val hintText = if (current.isVoiceNoteTarget) {
            "Tap to open DM · Hold Vol- to send voice note"
        } else {
            "Tap to open DM · Hold Vol- to reply"
        }
        val showVoiceNotePlayer = current.isVoiceNoteMessage || current.hasPlayableVoiceNote()

        Surface(
            shape = popup.bannerShape,
            color = popup.surfaceColor(vox),
            tonalElevation = if (popup.useGlassSurface) 2.dp else 6.dp,
            shadowElevation = popup.shadowElevation,
            border = popup.borderStroke(vox, accent = activeBorderAccent),
            modifier = Modifier
                .fillMaxWidth()
                .clip(popup.bannerShape)
                .pointerInput(current.messageKey) {
                    var cumulativeDragY = 0f
                    detectVerticalDragGestures(
                        onDragStart = { cumulativeDragY = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            cumulativeDragY += dragAmount
                            if (cumulativeDragY < -36f) {
                                onDismiss()
                            }
                        }
                    )
                }
                .clickable { onOpenDm(current.threadId) }
                .testTag("vol_vtt_incoming_banner")
        ) {
            VoxLayoutAccentFrame(accentColor = activeBorderAccent) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SpeakingAvatarCircle(
                        displayName = current.senderName,
                        colorHex = current.avatarColorHex,
                        speakingLevel = if (isVoiceNotePlaying) 0.7f else 0f,
                        micActive = isVoiceNotePlaying,
                        size = 38.dp,
                        photoBase64 = senderPhotoBase64,
                        userId = current.senderUserId.takeIf { it.isNotBlank() }
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = current.senderName.ifBlank { "Private Message" },
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = accentColor.copy(alpha = 0.16f),
                                border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 9.5.sp
                                    ),
                                    color = accentColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }

                        if (!showVoiceNotePlayer) {
                            Text(
                                text = current.messageText.ifBlank { "Sent you a message" },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.sp,
                                    lineHeight = 17.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Text(
                            text = hintText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = accentColor.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("vol_vtt_incoming_banner_dismiss")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss incoming message banner",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (showVoiceNotePlayer) {
                    val durSec = current.voiceNoteDurationSec.takeIf { it > 0L }
                        ?: VolVttIncomingDmBannerEvent.extractDurationSecFromPreview(current.messageText)
                    val durLabel = if (durSec > 0L) {
                        VolVttIncomingDmBannerEvent.formatDuration(durSec)
                    } else ""
                    val playTint = if (isVoiceNotePlaying) SafetyEmerald else accentColor

                    Surface(
                        onClick = { onTogglePlayVoiceNote(current) },
                        shape = RoundedCornerShape(14.dp),
                        color = playTint.copy(alpha = if (isVoiceNotePlaying) 0.16f else 0.12f),
                        border = BorderStroke(1.dp, playTint.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 8.dp)
                            .heightIn(min = 48.dp)
                            .testTag("vol_vtt_incoming_banner_play_voice_note")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(playTint)
                            ) {
                                if (isVoiceNoteLoading) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (isVoiceNotePlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isVoiceNotePlaying) {
                                            "Stop voice note"
                                        } else {
                                            "Play voice note in banner"
                                        },
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = when {
                                            isVoiceNoteLoading -> "Loading voice note…"
                                            isVoiceNotePlaying -> "Playing voice note"
                                            else -> "Play voice note"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (durLabel.isNotBlank()) {
                                        Text(
                                            text = durLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 11.sp
                                            ),
                                            color = playTint
                                        )
                                    }
                                }

                                LinearProgressIndicator(
                                    progress = {
                                        if (isVoiceNotePlaying) voiceNoteProgress.coerceIn(0f, 1f) else 0f
                                    },
                                    color = playTint,
                                    trackColor = playTint.copy(alpha = 0.22f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )
                            }
                        }
                    }
                }
            }
            }
        }
    }
}
