package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.StaffTier
import com.example.media.LiveKitVideoView
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.VoiceCyan
import io.livekit.android.room.Room
import io.livekit.android.room.track.LocalVideoTrack
import io.livekit.android.room.track.RemoteVideoTrack
import io.livekit.android.room.track.VideoTrack
import kotlin.math.roundToInt

/** Maximum number of live user cameras a viewer can display simultaneously. */
const val MAX_VIEWED_CAMERAS = 4

/**
 * Represents a user who currently has an active camera stream in a chat room or DM.
 */
data class RoomVideoStreamEntry(
    val userId: String,
    val displayName: String,
    val avatarColorHex: String = "#0088FF",
    val staffTier: StaffTier = StaffTier.USER,
    val isSelf: Boolean = false,
    val mirror: Boolean = false,
    val localTrack: LocalVideoTrack? = null,
    val remoteTrack: RemoteVideoTrack? = null,
    val isMicActive: Boolean = false
) {
    val activeVideoTrack: VideoTrack?
        get() = if (isSelf) localTrack else remoteTrack
}

/**
 * Full chat-box video broadcast overlay that covers the entire chat log area when a user
 * taps their own name or another broadcaster's name in LIVE STAGE.
 * - Double-tapping anywhere pops the video into an app-wide draggable floating window.
 * - When viewing another user's video while your own camera is active, displays a compact
 *   self-video picture-in-picture preview in the lower-right corner.
 */
@Composable
fun ChatBoxVideoBroadcastOverlay(
    entry: RoomVideoStreamEntry,
    liveKitRoom: Room,
    liveAmplitude: Float,
    selfPreviewEntry: RoomVideoStreamEntry? = null,
    onDoubleTapPopOut: () -> Unit,
    onFlipCamera: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = entry.activeVideoTrack
    val showSelfPip = !entry.isSelf && selfPreviewEntry != null && selfPreviewEntry.activeVideoTrack != null

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF070B14),
        border = BorderStroke(1.5.dp, LiveCoral.copy(alpha = 0.72f)),
        shadowElevation = 10.dp,
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .testTag("chat_box_video_broadcast_${entry.userId}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (track != null) {
                LiveKitVideoView(
                    room = liveKitRoom,
                    videoTrack = track,
                    mirror = entry.mirror,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF131C32), Color(0xFF070B14))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = "Connecting live video",
                            tint = LiveCoral,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = if (entry.isSelf) "Starting your live camera…" else "Connecting to ${entry.displayName}'s video…",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            // Transparent gesture layer above video renderer for reliable double-tap to float
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(entry.userId) {
                        detectTapGestures(
                            onDoubleTap = { onDoubleTapPopOut() }
                        )
                    }
            )

            // Top overlay header bar (LIVE dot + name + Flip + Float + Close)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xD9050810), Color.Transparent)
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = LiveCoral
                    ) {
                        Text(
                            text = "LIVE",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = if (entry.isSelf) "${entry.displayName} (You)" else entry.displayName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (entry.isSelf || showSelfPip) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xBB0A0E18),
                            modifier = Modifier
                                .size(38.dp)
                                .clickable(onClick = onFlipCamera)
                                .testTag("chat_box_video_flip_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Cameraswitch,
                                    contentDescription = "Flip camera",
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color(0xBB0A0E18),
                        modifier = Modifier
                            .size(38.dp)
                            .clickable(onClick = onDoubleTapPopOut)
                            .testTag("chat_box_video_float_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PictureInPictureAlt,
                                contentDescription = "Open in floating window",
                                tint = VoiceCyan,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color(0xDDDC2626),
                        modifier = Modifier
                            .size(38.dp)
                            .clickable(onClick = onClose)
                            .testTag("chat_box_video_close_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = if (entry.isSelf) "End my video" else "Close video",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            // Lower-right self-video PiP preview when viewing another user's video while my camera is on
            if (showSelfPip && selfPreviewEntry != null) {
                val selfTrack = selfPreviewEntry.activeVideoTrack
                if (selfTrack != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF0A0E17),
                        border = BorderStroke(1.8.dp, VoiceCyan.copy(alpha = 0.88f)),
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 12.dp, bottom = 46.dp)
                            .width(102.dp)
                            .height(142.dp)
                            .testTag("chat_box_self_pip_preview")
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            LiveKitVideoView(
                                room = liveKitRoom,
                                videoTrack = selfTrack,
                                mirror = selfPreviewEntry.mirror,
                                modifier = Modifier.fillMaxSize()
                            )
                            // Compact "You" badge at bottom-left of PiP
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0xBB070A12),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(6.dp)
                            ) {
                                Text(
                                    text = "You",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                            // Quick flip button on self PiP
                            Surface(
                                shape = CircleShape,
                                color = Color(0xAA070A12),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(5.dp)
                                    .size(26.dp)
                                    .clickable(onClick = onFlipCamera)
                                    .testTag("chat_box_self_pip_flip_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Cameraswitch,
                                        contentDescription = "Flip my camera",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom overlay bar: mic indicator + double-tap to float pill
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0xCC050810))
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (entry.isMicActive) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        VoiceWaveformBars(
                            amplitude = if (entry.isSelf) liveAmplitude else 0.55f,
                            active = true
                        )
                        Text(
                            text = "MIC LIVE",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = VoiceCyan
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(2.dp))
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xCC111827),
                    border = BorderStroke(1.dp, VoiceCyan.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .clickable(onClick = onDoubleTapPopOut)
                        .testTag("chat_box_video_double_tap_float_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PictureInPictureAlt,
                            contentDescription = "Float video",
                            tint = VoiceCyan,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Double-tap to float anywhere",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

/**
 * Adaptive camera viewer box covering the chat area.
 * - 1 camera: delegates to [ChatBoxVideoBroadcastOverlay] (full-size + optional self PiP).
 * - 2 to 4 cameras: places all viewed cameras together inside a single framed box with a
 *   fitted grid layout (2 stacked/side-by-side, 3 as 2+1, 4 as 2x2) so every camera fits cleanly.
 */
@Composable
fun ChatBoxMultiCameraOverlay(
    entries: List<RoomVideoStreamEntry>,
    liveKitRoom: Room,
    liveAmplitude: Float,
    selfPreviewEntry: RoomVideoStreamEntry? = null,
    onDoubleTapPopOut: (RoomVideoStreamEntry) -> Unit,
    onFlipCamera: () -> Unit,
    onCloseCamera: (RoomVideoStreamEntry) -> Unit,
    onCloseAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val capped = entries.take(MAX_VIEWED_CAMERAS)
    if (capped.isEmpty()) return

    if (capped.size == 1) {
        val single = capped.first()
        ChatBoxVideoBroadcastOverlay(
            entry = single,
            liveKitRoom = liveKitRoom,
            liveAmplitude = liveAmplitude,
            selfPreviewEntry = if (!single.isSelf) selfPreviewEntry else null,
            onDoubleTapPopOut = { onDoubleTapPopOut(single) },
            onFlipCamera = onFlipCamera,
            onClose = { onCloseCamera(single) },
            modifier = modifier
        )
        return
    }

    val hasSelfInGrid = capped.any { it.isSelf }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF070B14),
        border = BorderStroke(1.5.dp, LiveCoral.copy(alpha = 0.72f)),
        shadowElevation = 10.dp,
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .testTag("chat_box_multi_camera_grid_${capped.size}")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Compact multi-camera box header bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xE6090F1D))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = LiveCoral
                    ) {
                        Text(
                            text = "LIVE",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "${capped.size}/$MAX_VIEWED_CAMERAS Cameras",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (hasSelfInGrid) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xBB111827),
                            modifier = Modifier
                                .size(34.dp)
                                .clickable(onClick = onFlipCamera)
                                .testTag("chat_box_multi_video_flip_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Cameraswitch,
                                    contentDescription = "Flip camera",
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color(0xDDDC2626),
                        modifier = Modifier
                            .size(34.dp)
                            .clickable(onClick = onCloseAll)
                            .testTag("chat_box_multi_video_close_all_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close all cameras",
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }

            // Fitted camera box grid: fits all 2, 3, or 4 cameras without scrolling or clipping
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(6.dp)
            ) {
                val isLandscapeBox = maxWidth > maxHeight * 1.15f
                when (capped.size) {
                    2 -> {
                        if (isLandscapeBox) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                capped.forEach { entry ->
                                    MultiCameraGridTile(
                                        entry = entry,
                                        liveKitRoom = liveKitRoom,
                                        liveAmplitude = liveAmplitude,
                                        onDoubleTapPopOut = { onDoubleTapPopOut(entry) },
                                        onFlipCamera = onFlipCamera,
                                        onClose = { onCloseCamera(entry) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    )
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                capped.forEach { entry ->
                                    MultiCameraGridTile(
                                        entry = entry,
                                        liveKitRoom = liveKitRoom,
                                        liveAmplitude = liveAmplitude,
                                        onDoubleTapPopOut = { onDoubleTapPopOut(entry) },
                                        onFlipCamera = onFlipCamera,
                                        onClose = { onCloseCamera(entry) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    3 -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MultiCameraGridTile(
                                    entry = capped[0],
                                    liveKitRoom = liveKitRoom,
                                    liveAmplitude = liveAmplitude,
                                    onDoubleTapPopOut = { onDoubleTapPopOut(capped[0]) },
                                    onFlipCamera = onFlipCamera,
                                    onClose = { onCloseCamera(capped[0]) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                                MultiCameraGridTile(
                                    entry = capped[1],
                                    liveKitRoom = liveKitRoom,
                                    liveAmplitude = liveAmplitude,
                                    onDoubleTapPopOut = { onDoubleTapPopOut(capped[1]) },
                                    onFlipCamera = onFlipCamera,
                                    onClose = { onCloseCamera(capped[1]) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                            MultiCameraGridTile(
                                entry = capped[2],
                                liveKitRoom = liveKitRoom,
                                liveAmplitude = liveAmplitude,
                                onDoubleTapPopOut = { onDoubleTapPopOut(capped[2]) },
                                onFlipCamera = onFlipCamera,
                                onClose = { onCloseCamera(capped[2]) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )
                        }
                    }

                    else -> {
                        // 4 cameras: clean 2x2 grid fitting all 4 inside the box
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MultiCameraGridTile(
                                    entry = capped[0],
                                    liveKitRoom = liveKitRoom,
                                    liveAmplitude = liveAmplitude,
                                    onDoubleTapPopOut = { onDoubleTapPopOut(capped[0]) },
                                    onFlipCamera = onFlipCamera,
                                    onClose = { onCloseCamera(capped[0]) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                                MultiCameraGridTile(
                                    entry = capped[1],
                                    liveKitRoom = liveKitRoom,
                                    liveAmplitude = liveAmplitude,
                                    onDoubleTapPopOut = { onDoubleTapPopOut(capped[1]) },
                                    onFlipCamera = onFlipCamera,
                                    onClose = { onCloseCamera(capped[1]) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MultiCameraGridTile(
                                    entry = capped[2],
                                    liveKitRoom = liveKitRoom,
                                    liveAmplitude = liveAmplitude,
                                    onDoubleTapPopOut = { onDoubleTapPopOut(capped[2]) },
                                    onFlipCamera = onFlipCamera,
                                    onClose = { onCloseCamera(capped[2]) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                                MultiCameraGridTile(
                                    entry = capped[3],
                                    liveKitRoom = liveKitRoom,
                                    liveAmplitude = liveAmplitude,
                                    onDoubleTapPopOut = { onDoubleTapPopOut(capped[3]) },
                                    onFlipCamera = onFlipCamera,
                                    onClose = { onCloseCamera(capped[3]) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MultiCameraGridTile(
    entry: RoomVideoStreamEntry,
    liveKitRoom: Room,
    liveAmplitude: Float,
    onDoubleTapPopOut: () -> Unit,
    onFlipCamera: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = entry.activeVideoTrack
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0E1525),
        border = BorderStroke(
            width = if (entry.isMicActive) 1.6.dp else 1.dp,
            color = if (entry.isMicActive) VoiceCyan.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.16f)
        ),
        modifier = modifier.testTag("multi_camera_tile_${entry.userId}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (track != null) {
                LiveKitVideoView(
                    room = liveKitRoom,
                    videoTrack = track,
                    mirror = entry.mirror,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF152036), Color(0xFF0A101D))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = "Connecting camera",
                            tint = LiveCoral,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = if (entry.isSelf) "Starting…" else "Connecting…",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Double-tap tile to pop this specific camera into the floating window
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(entry.userId) {
                        detectTapGestures(
                            onDoubleTap = { onDoubleTapPopOut() }
                        )
                    }
            )

            // Top-right tile controls (Flip for self, Float, Close tile)
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (entry.isSelf) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xBB070A12),
                        modifier = Modifier
                            .size(28.dp)
                            .clickable(onClick = onFlipCamera)
                            .testTag("multi_camera_flip_${entry.userId}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Cameraswitch,
                                contentDescription = "Flip camera",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = Color(0xBB070A12),
                    modifier = Modifier
                        .size(28.dp)
                        .clickable(onClick = onDoubleTapPopOut)
                        .testTag("multi_camera_float_${entry.userId}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PictureInPictureAlt,
                            contentDescription = "Float ${entry.displayName}'s camera",
                            tint = VoiceCyan,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = Color(0xCCDC2626),
                    modifier = Modifier
                        .size(28.dp)
                        .clickable(onClick = onClose)
                        .testTag("multi_camera_close_${entry.userId}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove ${entry.displayName}'s camera",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            // Bottom-left name + live mic indicator bar
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0xD9050810))
                        )
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (entry.isMicActive) {
                    VoiceWaveformBars(
                        amplitude = if (entry.isSelf) liveAmplitude else 0.55f,
                        active = true
                    )
                }
                Text(
                    text = if (entry.isSelf) "${entry.displayName} (You)" else entry.displayName,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Compact inline camera preview retained for legacy / fallback layouts if needed.
 */
@Composable
fun MiniStageCameraPreview(
    entry: RoomVideoStreamEntry,
    liveKitRoom: Room,
    liveAmplitude: Float,
    onDoubleTapPopOut: () -> Unit,
    onFlipCamera: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    previewWidth: Dp = 196.dp,
    previewHeight: Dp = 142.dp
) {
    val track = entry.activeVideoTrack
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF0A0E17),
        border = BorderStroke(1.5.dp, LiveCoral.copy(alpha = 0.78f)),
        shadowElevation = 6.dp,
        modifier = modifier
            .width(previewWidth)
            .height(previewHeight)
            .testTag("mini_stage_camera_preview_${entry.userId}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (track != null) {
                LiveKitVideoView(
                    room = liveKitRoom,
                    videoTrack = track,
                    mirror = entry.mirror,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF131B2E), Color(0xFF090D16))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = "Camera connecting",
                            tint = LiveCoral,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Connecting camera…",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(entry.userId) {
                        detectTapGestures(
                            onDoubleTap = { onDoubleTapPopOut() }
                        )
                    }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xCC070A12), Color.Transparent)
                        )
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(LiveCoral)
                    )
                    Text(
                        text = if (entry.isSelf) "${entry.displayName} (You)" else entry.displayName,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (entry.isSelf) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xAA0A0D16),
                            modifier = Modifier
                                .size(30.dp)
                                .clickable(onClick = onFlipCamera)
                                .testTag("flip_camera_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Cameraswitch,
                                    contentDescription = "Flip camera",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color(0xAA0A0D16),
                        modifier = Modifier
                            .size(30.dp)
                            .clickable(onClick = onClose)
                            .testTag("close_mini_camera_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close mini camera preview",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Draggable, resizable floating camera window rendered app-wide so users can navigate
 * anywhere in the app while keeping their live video or a peer's video floating on screen.
 * - Drag anywhere to move; drag bottom-right grip to resize.
 * - Double-tap (or tap Dock icon) to return to the chat/room with the video covering the chat box.
 * - Tap Close (X) to end own video or stop watching a peer's video.
 */
@Composable
fun FloatingResizableCameraWindow(
    entry: RoomVideoStreamEntry,
    liveKitRoom: Room,
    liveAmplitude: Float,
    selfPreviewEntry: RoomVideoStreamEntry? = null,
    onFlipCamera: () -> Unit,
    onDockBackToStage: () -> Unit,
    onClose: () -> Unit,
    onFloatOverOtherApps: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val showSelfPip = !entry.isSelf && selfPreviewEntry != null && selfPreviewEntry.activeVideoTrack != null

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        val containerWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(320f)
        val containerHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(420f)
        val marginPx = with(density) { 10.dp.toPx() }
        val minWidthPx = with(density) { 148.dp.toPx() }
        val minHeightPx = with(density) { 132.dp.toPx() }
        val maxWidthPx = (containerWidthPx - marginPx * 2f).coerceAtLeast(minWidthPx)
        val maxHeightPx = (containerHeightPx - with(density) { 120.dp.toPx() }).coerceAtLeast(minHeightPx)

        val defaultWidthPx = with(density) { 216.dp.toPx() }.coerceIn(minWidthPx, maxWidthPx)
        val defaultHeightPx = with(density) { 268.dp.toPx() }.coerceIn(minHeightPx, maxHeightPx)

        var windowWidthPx by remember(entry.userId) { mutableFloatStateOf(defaultWidthPx) }
        var windowHeightPx by remember(entry.userId) { mutableFloatStateOf(defaultHeightPx) }
        var offsetX by remember(entry.userId) {
            mutableFloatStateOf((containerWidthPx - defaultWidthPx - marginPx).coerceAtLeast(marginPx))
        }
        var offsetY by remember(entry.userId) {
            mutableFloatStateOf(
                with(density) { 64.dp.toPx() }.coerceIn(
                    marginPx,
                    (containerHeightPx - defaultHeightPx - marginPx).coerceAtLeast(marginPx)
                )
            )
        }

        LaunchedEffect(containerWidthPx, containerHeightPx) {
            windowWidthPx = windowWidthPx.coerceIn(minWidthPx, maxWidthPx)
            windowHeightPx = windowHeightPx.coerceIn(minHeightPx, maxHeightPx)
            offsetX = offsetX.coerceIn(marginPx, (containerWidthPx - windowWidthPx - marginPx).coerceAtLeast(marginPx))
            offsetY = offsetY.coerceIn(marginPx, (containerHeightPx - windowHeightPx - marginPx).coerceAtLeast(marginPx))
        }

        val widthDp = with(density) { windowWidthPx.toDp() }
        val heightDp = with(density) { windowHeightPx.toDp() }
        val track = entry.activeVideoTrack

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF0A0E17),
            border = BorderStroke(1.8.dp, VoiceCyan.copy(alpha = 0.85f)),
            shadowElevation = 14.dp,
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .width(widthDp)
                .height(heightDp)
                .testTag("floating_camera_window_${entry.userId}")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (track != null) {
                    LiveKitVideoView(
                        room = liveKitRoom,
                        videoTrack = track,
                        mirror = entry.mirror,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF151E34), Color(0xFF090D16))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Connecting camera…",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }

                // Touch layer above video renderer: drag to move, double-tap to dock back to chat
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput("tap_${entry.userId}") {
                            detectTapGestures(
                                onDoubleTap = { onDockBackToStage() }
                            )
                        }
                        .pointerInput(entry.userId, containerWidthPx, containerHeightPx) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val maxX = (containerWidthPx - windowWidthPx - marginPx).coerceAtLeast(marginPx)
                                val maxY = (containerHeightPx - windowHeightPx - marginPx).coerceAtLeast(marginPx)
                                offsetX = (offsetX + dragAmount.x).coerceIn(marginPx, maxX)
                                offsetY = (offsetY + dragAmount.y).coerceIn(marginPx, maxY)
                            }
                        }
                )

                // Top header bar (drag indicator + live name + flip + dock + close)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xD9070A12), Color.Transparent)
                            )
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DragIndicator,
                            contentDescription = "Drag to move floating video window",
                            tint = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(15.dp)
                        )
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(LiveCoral)
                        )
                        Text(
                            text = if (entry.isSelf) "${entry.displayName} (You)" else entry.displayName,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (entry.isSelf || showSelfPip) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xB30A0D16),
                                modifier = Modifier
                                    .size(32.dp)
                                    .clickable(onClick = onFlipCamera)
                                    .testTag("floating_camera_flip_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Cameraswitch,
                                        contentDescription = "Flip camera",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        if (onFloatOverOtherApps != null) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xB30A0D16),
                                modifier = Modifier
                                    .size(32.dp)
                                    .clickable(onClick = onFloatOverOtherApps)
                                    .testTag("floating_camera_pip_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = "Float video over other apps",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color(0xB30A0D16),
                            modifier = Modifier
                                .size(32.dp)
                                .clickable(onClick = onDockBackToStage)
                                .testTag("floating_camera_dock_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.PictureInPictureAlt,
                                    contentDescription = "Return to chat box video",
                                    tint = VoiceCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color(0xCCDC2626),
                            modifier = Modifier
                                .size(32.dp)
                                .clickable(onClick = onClose)
                                .testTag("floating_camera_close_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = if (entry.isSelf) "End my video" else "Close floating video",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Compact self-preview inset in floating window when viewing peer while my cam is active
                if (showSelfPip && selfPreviewEntry != null) {
                    val selfTrack = selfPreviewEntry.activeVideoTrack
                    if (selfTrack != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF0A0E17),
                            border = BorderStroke(1.2.dp, VoiceCyan.copy(alpha = 0.85f)),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 7.dp, bottom = 7.dp)
                                .width(56.dp)
                                .height(74.dp)
                                .testTag("floating_camera_self_pip")
                        ) {
                            LiveKitVideoView(
                                room = liveKitRoom,
                                videoTrack = selfTrack,
                                mirror = selfPreviewEntry.mirror,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                } else if (entry.isMicActive) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xBB0A0D16),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            VoiceWaveformBars(
                                amplitude = if (entry.isSelf) liveAmplitude else 0.55f,
                                active = true
                            )
                            Text(
                                text = "MIC",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = VoiceCyan
                            )
                        }
                    }
                }

                // Bottom-right corner resize grip (48dp touch target)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(48.dp)
                        .pointerInput("resize_${entry.userId}", containerWidthPx, containerHeightPx) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val nextW = (windowWidthPx + dragAmount.x).coerceIn(minWidthPx, maxWidthPx)
                                val nextH = (windowHeightPx + dragAmount.y).coerceIn(minHeightPx, maxHeightPx)
                                windowWidthPx = nextW
                                windowHeightPx = nextH
                                val maxX = (containerWidthPx - nextW - marginPx).coerceAtLeast(marginPx)
                                val maxY = (containerHeightPx - nextH - marginPx).coerceAtLeast(marginPx)
                                offsetX = offsetX.coerceIn(marginPx, maxX)
                                offsetY = offsetY.coerceIn(marginPx, maxY)
                            }
                        }
                        .testTag("floating_camera_resize_handle"),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    Surface(
                        shape = RoundedCornerShape(topStart = 12.dp, bottomEnd = 16.dp),
                        color = Color(0xCC0F172A),
                        border = BorderStroke(1.dp, VoiceCyan.copy(alpha = 0.65f)),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInFull,
                                contentDescription = "Drag corner to resize floating camera window",
                                tint = VoiceCyan,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-bleed live video layout shown when VOX enters Android Picture-in-Picture mode while a
 * floating video is active, so the user can watch or stay on camera while using other apps.
 */
@Composable
fun PipFullBleedFloatingVideoOverlay(
    entry: RoomVideoStreamEntry,
    liveKitRoom: Room,
    selfPreviewEntry: RoomVideoStreamEntry? = null,
    modifier: Modifier = Modifier
) {
    val track = entry.activeVideoTrack
    val showSelfPip = !entry.isSelf && selfPreviewEntry != null && selfPreviewEntry.activeVideoTrack != null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0E17))
            .testTag("pip_floating_video_overlay_${entry.userId}")
    ) {
        if (track != null) {
            LiveKitVideoView(
                room = liveKitRoom,
                videoTrack = track,
                mirror = entry.mirror,
                scalingType = livekit.org.webrtc.RendererCommon.ScalingType.SCALE_ASPECT_FILL,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF151E34), Color(0xFF090D16))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Live video…",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        // Compact top-left LIVE + name indicator
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color(0xA6070A12),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(6.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(LiveCoral)
                )
                Text(
                    text = if (entry.isSelf) "${entry.displayName} (You)" else entry.displayName,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Tiny self-preview inset when viewing a peer while own camera is also live
        if (showSelfPip && selfPreviewEntry != null) {
            val selfTrack = selfPreviewEntry.activeVideoTrack
            if (selfTrack != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF0A0E17),
                    border = BorderStroke(1.dp, VoiceCyan.copy(alpha = 0.85f)),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .width(44.dp)
                        .height(58.dp)
                ) {
                    LiveKitVideoView(
                        room = liveKitRoom,
                        videoTrack = selfTrack,
                        mirror = selfPreviewEntry.mirror,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

