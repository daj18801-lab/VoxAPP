package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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

/**
 * Represents a user who currently has an active camera stream in a chat room.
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
 * Compact inline camera preview displayed under the LIVE STAGE tab when a user taps
 * a camera-active participant's name. Double-tapping pops the video out into a
 * resizable, movable floating window over the chat room.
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
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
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

            // Transparent touch capture above the video renderer so single-tap closes
            // and double-tap floats reliably without TextureView intercepting gestures.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(entry.userId) {
                        detectTapGestures(
                            onTap = { onClose() },
                            onDoubleTap = { onDoubleTapPopOut() }
                        )
                    }
            )

            // Top overlay bar: live badge + name + flip (self) + close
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

            // Bottom overlay bar: mic indicator or double-tap pop-out hint
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0xCC070A12))
                        )
                    )
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (entry.isMicActive) {
                    VoiceWaveformBars(
                        amplitude = if (entry.isSelf) liveAmplitude else 0.55f,
                        active = true
                    )
                } else {
                    Spacer(modifier = Modifier.width(2.dp))
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xBB111827),
                    modifier = Modifier.clickable(onClick = onDoubleTapPopOut)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PictureInPictureAlt,
                            contentDescription = "Pop out floating video window",
                            tint = VoiceCyan,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "Tap close · 2× float",
                            fontSize = 9.sp,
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
 * Floating camera window overlay inside the chat room that users can drag anywhere
 * on screen and freely resize using the bottom-right corner grip.
 */
@Composable
fun FloatingResizableCameraWindow(
    entry: RoomVideoStreamEntry,
    liveKitRoom: Room,
    liveAmplitude: Float,
    onFlipCamera: () -> Unit,
    onDockBackToStage: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        val containerWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(320f)
        val containerHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(420f)
        val marginPx = with(density) { 10.dp.toPx() }
        val minWidthPx = with(density) { 144.dp.toPx() }
        val minHeightPx = with(density) { 116.dp.toPx() }
        val maxWidthPx = (containerWidthPx - marginPx * 2f).coerceAtLeast(minWidthPx)
        val maxHeightPx = (containerHeightPx - with(density) { 120.dp.toPx() }).coerceAtLeast(minHeightPx)

        val defaultWidthPx = with(density) { 216.dp.toPx() }.coerceIn(minWidthPx, maxWidthPx)
        val defaultHeightPx = with(density) { 256.dp.toPx() }.coerceIn(minHeightPx, maxHeightPx)

        var windowWidthPx by remember(entry.userId) { mutableFloatStateOf(defaultWidthPx) }
        var windowHeightPx by remember(entry.userId) { mutableFloatStateOf(defaultHeightPx) }
        var offsetX by remember(entry.userId) {
            mutableFloatStateOf((containerWidthPx - defaultWidthPx - marginPx).coerceAtLeast(marginPx))
        }
        var offsetY by remember(entry.userId) {
            mutableFloatStateOf(with(density) { 64.dp.toPx() }.coerceIn(marginPx, (containerHeightPx - defaultHeightPx - marginPx).coerceAtLeast(marginPx)))
        }

        // Re-clamp on screen rotation / resize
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
            Box(
                modifier = Modifier.fillMaxSize()
            ) {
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

                // Touch layer above video renderer: drag to move, single-tap to close, double-tap to dock back
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput("tap_${entry.userId}") {
                            detectTapGestures(
                                onTap = { onClose() },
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
                        if (entry.isSelf) {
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
                                    contentDescription = "Dock camera back to live stage",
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
                                    contentDescription = "Close floating camera window",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Bottom-left live mic badge if speaker is talking
                if (entry.isMicActive) {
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

                // Bottom-right corner resize grip (48dp touch target for easy dragging to resize)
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
