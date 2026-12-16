package com.example.ui.components

import android.content.Context
import android.media.AudioManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxTheme
import kotlin.math.roundToInt

/**
 * Easily accessible on-screen Volume Control bar/popover shown inside DMs whenever
 * Hardware Volume Down is mapped to Push-to-Talk, so users can adjust Call/PTT or Media
 * volume without losing their Volume Down PTT shortcut.
 */
@Composable
fun DmQuickVolumeControlCard(
    preferCallStream: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        com.example.media.LivePttSessionManager.setVolumeAdjustPanelOpen("dm_quick_volume_card", true)
        onDispose {
            com.example.media.LivePttSessionManager.setVolumeAdjustPanelOpen("dm_quick_volume_card", false)
        }
    }
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    var useCallStream by remember(preferCallStream) { mutableStateOf(preferCallStream) }
    val activeStream = if (useCallStream) AudioManager.STREAM_VOICE_CALL else AudioManager.STREAM_MUSIC
    val maxVol = remember(activeStream, audioManager) {
        (audioManager?.getStreamMaxVolume(activeStream) ?: 15).coerceAtLeast(1)
    }
    val minVol = remember(activeStream, audioManager) {
        runCatching {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                audioManager?.getStreamMinVolume(activeStream) ?: 0
            } else {
                0
            }
        }.getOrDefault(0)
    }
    var currentVol by remember(activeStream, audioManager) {
        mutableIntStateOf(audioManager?.getStreamVolume(activeStream) ?: (maxVol / 2))
    }

    fun applyVolume(target: Int) {
        val clamped = target.coerceIn(minVol, maxVol)
        currentVol = clamped
        runCatching {
            audioManager?.setStreamVolume(activeStream, clamped, 0)
        }
    }

    val percent = (((currentVol - minVol).toFloat() / (maxVol - minVol).coerceAtLeast(1).toFloat()) * 100f)
        .roundToInt()
        .coerceIn(0, 100)

    val vox = VoxTheme.colors
    val popup = VoxTheme.popupStyle
    Surface(
        shape = popup.menuShape,
        color = popup.surfaceColor(vox),
        border = popup.borderStroke(vox, accent = VoiceCyan),
        shadowElevation = popup.shadowElevation,
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = popup.bannerHorizontalPadding,
                vertical = if (popup.isCompact) 4.dp else 6.dp
            )
            .testTag("dm_quick_volume_control_card")
    ) {
        VoxLayoutAccentFrame(accentColor = VoiceCyan) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (currentVol <= minVol) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = VoiceCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (useCallStream) "Call & PTT Volume ($percent%)" else "Media Volume ($percent%)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("dm_quick_volume_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close volume controls",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = useCallStream,
                    onClick = {
                        useCallStream = true
                        currentVol = audioManager?.getStreamVolume(AudioManager.STREAM_VOICE_CALL) ?: currentVol
                    },
                    label = { Text("Call / PTT", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("dm_volume_stream_call")
                )
                FilterChip(
                    selected = !useCallStream,
                    onClick = {
                        useCallStream = false
                        currentVol = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: currentVol
                    },
                    label = { Text("Media", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("dm_volume_stream_media")
                )
                Spacer(modifier = Modifier.weight(1f))
                TextButton(
                    onClick = {
                        runCatching {
                            audioManager?.adjustStreamVolume(
                                activeStream,
                                AudioManager.ADJUST_SAME,
                                AudioManager.FLAG_SHOW_UI
                            )
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("dm_volume_system_panel_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Open phone volume sliders",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Phone Sliders",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = { applyVolume(currentVol - 1) },
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("dm_volume_minus_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Volume down",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Slider(
                    value = currentVol.toFloat(),
                    onValueChange = { applyVolume(it.roundToInt()) },
                    valueRange = minVol.toFloat()..maxVol.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = VoiceCyan,
                        activeTrackColor = VoiceCyan
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dm_volume_slider")
                )
                IconButton(
                    onClick = { applyVolume(currentVol + 1) },
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("dm_volume_plus_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Volume up",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { applyVolume(minVol) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp)
                        .testTag("dm_volume_mute_preset")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeMute,
                        contentDescription = "Lowest volume",
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Low", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }
                OutlinedButton(
                    onClick = { applyVolume((maxVol + minVol) / 2) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp)
                        .testTag("dm_volume_mid_preset")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeDown,
                        contentDescription = "50 percent volume",
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("50%", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }
                OutlinedButton(
                    onClick = { applyVolume(maxVol) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp)
                        .testTag("dm_volume_max_preset")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Max volume",
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Max", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
        }
    }
}

/**
 * Dedicated action menu opened when long-pressing a photo in a DM:
 * Save to Gallery, Share photo, Report photo (for other users' photos), and Delete (for own photo).
 */
@Composable
fun DmPhotoLongPressDialog(
    senderName: String,
    isOwnPhoto: Boolean,
    isSaved: Boolean = false,
    onToggleSaveInChat: (() -> Unit)? = null,
    onSavePhoto: () -> Unit,
    onSharePhoto: () -> Unit,
    onReportPhoto: (() -> Unit)?,
    onDeleteOwnPhoto: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("dm_photo_actions_dialog"),
        title = {
            Text(
                text = "Photo Options",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isOwnPhoto) "Photo you sent" else "Photo from $senderName",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                if (onToggleSaveInChat != null) {
                    Button(
                        onClick = {
                            onDismiss()
                            onToggleSaveInChat()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSaved) ModAmber else VoiceCyan,
                            contentColor = Color(0xFF04121C)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dm_photo_save_in_chat_button")
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Rounded.BookmarkRemove else Icons.Rounded.Bookmark,
                            contentDescription = if (isSaved) "Unsave from Chat" else "Save in Chat",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isSaved) "Unsave from Chat" else "Save in Chat",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Button(
                    onClick = {
                        onDismiss()
                        onSavePhoto()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SafetyEmerald,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("dm_photo_save_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "Save photo to Gallery",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save Photo", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        onDismiss()
                        onSharePhoto()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("dm_photo_share_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Share photo",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share Photo", fontWeight = FontWeight.Bold)
                }

                if (onReportPhoto != null) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onReportPhoto()
                        },
                        border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dm_photo_report_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Flag,
                            contentDescription = "Report photo",
                            tint = LiveCoral,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Report Photo", color = LiveCoral, fontWeight = FontWeight.Bold)
                    }
                }

                if (isOwnPhoto && onDeleteOwnPhoto != null) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onDeleteOwnPhoto()
                        },
                        border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dm_photo_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Delete photo",
                            tint = LiveCoral,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Delete Photo", color = LiveCoral, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dm_photo_actions_cancel")
            ) {
                Text("Cancel")
            }
        }
    )
}
