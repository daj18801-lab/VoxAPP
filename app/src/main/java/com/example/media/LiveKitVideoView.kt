package com.example.media

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import io.livekit.android.renderer.TextureViewRenderer
import io.livekit.android.room.Room
import io.livekit.android.room.track.VideoTrack
import livekit.org.webrtc.RendererCommon

/**
 * Renders a LiveKit [VideoTrack] (local or remote) inside Jetpack Compose using
 * LiveKit's [TextureViewRenderer].
 *
 * Unlike SurfaceViewRenderer (which punches a separate hardware window hole and can vanish
 * or clip black inside Compose Cards/LazyLists/animated containers), TextureViewRenderer
 * composites cleanly inside the Compose view hierarchy.
 */
@Composable
fun LiveKitVideoView(
    room: Room,
    videoTrack: VideoTrack?,
    modifier: Modifier = Modifier,
    mirror: Boolean = false,
    scalingType: RendererCommon.ScalingType = RendererCommon.ScalingType.SCALE_ASPECT_FIT
) {
    val boundTrackHolder = remember { arrayOfNulls<VideoTrack>(1) }
    val rendererHolder = remember { arrayOfNulls<TextureViewRenderer>(1) }

    DisposableEffect(Unit) {
        onDispose {
            val view = rendererHolder[0]
            val track = boundTrackHolder[0]
            if (track != null && view != null) {
                runCatching { track.removeRenderer(view) }
                boundTrackHolder[0] = null
            }
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            TextureViewRenderer(context).apply {
                keepScreenOn = (videoTrack != null)
                runCatching {
                    room.initVideoRenderer(this)
                    setScalingType(scalingType)
                    setEnableHardwareScaler(true)
                    setMirror(mirror)
                }.onFailure { err ->
                    Log.w("LiveKitVideoView", "initVideoRenderer failed: ${err.message}")
                }
                rendererHolder[0] = this
                if (videoTrack != null) {
                    runCatching { videoTrack.addRenderer(this) }
                        .onFailure { err -> Log.w("LiveKitVideoView", "addRenderer failed: ${err.message}") }
                    boundTrackHolder[0] = videoTrack
                }
            }
        },
        update = { view ->
            view.keepScreenOn = (videoTrack != null)
            runCatching {
                view.setScalingType(scalingType)
                view.setMirror(mirror)
            }
            val prev = boundTrackHolder[0]
            if (prev !== videoTrack) {
                if (prev != null) {
                    runCatching { prev.removeRenderer(view) }
                }
                if (videoTrack != null) {
                    runCatching { videoTrack.addRenderer(view) }
                        .onFailure { err -> Log.w("LiveKitVideoView", "addRenderer on update failed: ${err.message}") }
                }
                boundTrackHolder[0] = videoTrack
            }
        },
        onRelease = { view ->
            view.keepScreenOn = false
            val prev = boundTrackHolder[0]
            if (prev != null) {
                runCatching { prev.removeRenderer(view) }
                boundTrackHolder[0] = null
            }
            runCatching { view.release() }
            if (rendererHolder[0] === view) {
                rendererHolder[0] = null
            }
        }
    )
}
