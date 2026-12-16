package com.example.ui.components

import android.media.MediaPlayer
import android.net.Uri
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.DirectMessage
import com.example.media.DmQuickVideoHelper
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.PresenceOnlineGreen
import com.example.ui.theme.SnapBlue
import kotlinx.coroutines.launch
import java.io.File

/**
 * Fullscreen View-Once player dialog for DM camera videos with tap-to-pause/resume,
 * audio mute toggle, quick emoji reactions, zero-permission Save Video to Gallery,
 * and automatic deletion once viewed or closed.
 */
@Composable
fun DmQuickVideoPlayerDialog(
    message: DirectMessage,
    onFinishViewing: (selectedReactionEmoji: String?) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var videoFile by remember(message.id) { mutableStateOf<File?>(null) }
    var isLoading by remember(message.id) { mutableStateOf(true) }
    var loadError by remember(message.id) { mutableStateOf<String?>(null) }
    var isPaused by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var selectedReaction by remember { mutableStateOf<String?>(null) }
    var savedToGallery by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var hasFinished by remember { mutableStateOf(false) }

    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }

    fun finishAndDelete() {
        if (hasFinished) return
        hasFinished = true
        runCatching { videoViewRef?.stopPlayback() }
        runCatching { videoFile?.delete() }
        onFinishViewing(selectedReaction)
    }

    LaunchedEffect(message.id) {
        isLoading = true
        loadError = null
        val file = DmQuickVideoHelper.writeVideoBase64ToCacheFile(
            context = context,
            cacheKey = message.id.ifBlank { "vid_${message.imageBase64.hashCode()}" },
            base64Payload = message.quickVideoBase64()
        )
        videoFile = file
        isLoading = false
        if (file == null) {
            loadError = "Video could not be loaded."
        }
    }

    LaunchedEffect(isMuted, mediaPlayerRef) {
        val vol = if (isMuted) 0f else 1f
        runCatching { mediaPlayerRef?.setVolume(vol, vol) }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { videoViewRef?.stopPlayback() }
            videoViewRef = null
            mediaPlayerRef = null
        }
    }

    val durationSec = message.audioDurationSec.coerceIn(1L, 15L)

    Dialog(
        onDismissRequest = { finishAndDelete() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        BackHandler { finishAndDelete() }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0A0E))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val isCompactHeight = maxHeight < 680.dp
            val isNarrowWidth = maxWidth < 340.dp
            val bottomLift = if (isCompactHeight) 32.dp else 52.dp
            val emojiButtonSize = if (isNarrowWidth) 44.dp else 48.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .align(Alignment.Center)
            ) {
                // Top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = if (isCompactHeight) 6.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = message.senderName.ifBlank { "Member" },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (message.isSaved) Icons.Rounded.Bookmark else Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = if (message.isSaved) SnapBlue else LiveCoral,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (message.isSaved) {
                                    "Saved in Chat · 0:%02d".format(durationSec)
                                } else {
                                    "View-once · 0:%02d · Auto-deletes".format(durationSec)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.82f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.size(48.dp)
                        ) {
                            IconButton(
                                onClick = { isMuted = !isMuted },
                                modifier = Modifier.testTag("dm_video_player_mute_button")
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = if (isMuted) "Unmute video" else "Mute video",
                                    tint = Color.White
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.size(48.dp)
                        ) {
                            IconButton(
                                onClick = { finishAndDelete() },
                                modifier = Modifier.testTag("dm_video_player_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = if (message.isSaved) "Close video" else "Close and delete video",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }

                // Video player viewport sized to fit cleanly above the raised dock
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isLoading -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(color = SnapBlue)
                                Text(
                                    text = "Loading video…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }

                        videoFile != null -> {
                            val file = videoFile!!
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable {
                                        val vv = videoViewRef ?: return@clickable
                                        if (vv.isPlaying) {
                                            runCatching { vv.pause() }
                                            isPaused = true
                                        } else {
                                            runCatching { vv.start() }
                                            isPaused = false
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                AndroidView(
                                    factory = { ctx ->
                                        FrameLayout(ctx).apply {
                                            layoutParams = ViewGroup.LayoutParams(
                                                ViewGroup.LayoutParams.MATCH_PARENT,
                                                ViewGroup.LayoutParams.MATCH_PARENT
                                            )
                                            val vv = VideoView(ctx).apply {
                                                layoutParams = FrameLayout.LayoutParams(
                                                    FrameLayout.LayoutParams.MATCH_PARENT,
                                                    FrameLayout.LayoutParams.MATCH_PARENT,
                                                    Gravity.CENTER
                                                )
                                                setVideoURI(Uri.fromFile(file))
                                                setOnPreparedListener { mp ->
                                                    mediaPlayerRef = mp
                                                    mp.isLooping = message.isSaved
                                                    val vol = if (isMuted) 0f else 1f
                                                    runCatching { mp.setVolume(vol, vol) }
                                                    start()
                                                    isPaused = false
                                                }
                                                setOnCompletionListener {
                                                    if (!message.isSaved) {
                                                        finishAndDelete()
                                                    }
                                                }
                                                setOnErrorListener { _, _, _ ->
                                                    loadError = "Unable to play this video."
                                                    true
                                                }
                                            }
                                            videoViewRef = vv
                                            addView(vv)
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )

                                if (isPaused) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.62f),
                                        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.8f)),
                                        modifier = Modifier.size(68.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = "Resume video",
                                                tint = Color.White,
                                                modifier = Modifier.size(38.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            Text(
                                text = loadError ?: "Video unavailable.",
                                color = Color.White.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }

                    if (!statusBanner.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = PresenceOnlineGreen.copy(alpha = 0.92f),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 10.dp, start = 12.dp, end = 12.dp)
                        ) {
                            Text(
                                text = statusBanner.orEmpty(),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Raised bottom dock: Quick reactions + Save + Close & Delete well clear of system nav bar
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF141824),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = bottomLift)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DirectMessage.QUICK_REACTIONS.forEachIndexed { idx, emoji ->
                                val isSelected = selectedReaction == emoji
                                Surface(
                                    shape = CircleShape,
                                    color = if (isSelected) SnapBlue.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.14f),
                                    border = BorderStroke(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.22f)
                                    ),
                                    modifier = Modifier
                                        .size(emojiButtonSize)
                                        .clip(CircleShape)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (isSelected) {
                                                selectedReaction = null
                                                statusBanner = null
                                            } else {
                                                selectedReaction = emoji
                                                statusBanner = "Reacted $emoji · Sent on close"
                                            }
                                        }
                                        .testTag("dm_video_player_react_$idx")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(text = emoji, fontSize = 21.sp)
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    val f = videoFile ?: return@Button
                                    scope.launch {
                                        DmQuickVideoHelper.saveVideoToGallery(
                                            context = context,
                                            videoFile = f,
                                            senderName = message.senderName
                                        ).onSuccess { msg ->
                                            savedToGallery = true
                                            statusBanner = msg
                                        }.onFailure { err ->
                                            statusBanner = err.message ?: "Could not save video"
                                        }
                                    }
                                },
                                enabled = videoFile != null,
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (savedToGallery) PresenceOnlineGreen else Color.White.copy(alpha = 0.18f),
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("dm_video_player_save_button")
                            ) {
                                Icon(
                                    imageVector = if (savedToGallery) Icons.Rounded.Check else Icons.Rounded.Download,
                                    contentDescription = "Save video to gallery",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (savedToGallery) "Saved" else "Save Video",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Button(
                                onClick = { finishAndDelete() },
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (message.isSaved) SnapBlue else LiveCoral,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("dm_video_player_done_button")
                            ) {
                                Text(
                                    text = if (message.isSaved) "Close" else "Close & Delete",
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
