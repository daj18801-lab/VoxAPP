package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OutlinedFlag
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private object Base64BitmapCache {
    private val cache = LruCache<String, ImageBitmap>(48)

    fun decode(base64: String): ImageBitmap? {
        if (base64.isBlank()) return null
        val key = "${base64.length}_${base64.hashCode()}"
        cache.get(key)?.let { return it }
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            if (bytes.isEmpty()) return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val maxDim = 4096
            var sampleSize = 1
            if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                while ((bounds.outWidth / sampleSize) > maxDim || (bounds.outHeight / sampleSize) > maxDim) {
                    sampleSize *= 2
                }
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return null
            val imageBitmap = bmp.asImageBitmap()
            cache.put(key, imageBitmap)
            imageBitmap
        } catch (_: Throwable) {
            null
        }
    }
}

@Composable
fun rememberBase64ImageBitmap(base64: String): ImageBitmap? {
    return remember(base64) {
        if (base64.isBlank()) null else Base64BitmapCache.decode(base64)
    }
}

/**
 * Encodes a Photo Picker image URI to Base64 while preserving its exact original pixel resolution
 * whenever it fits within [maxBase64Chars]. Only if an ultra-large image still exceeds
 * [maxBase64Chars] at lower JPEG quality (or cannot be decoded at 1:1 without OOM) does it gently
 * step down dimensions as a last-resort fallback so Firestore document limits are never exceeded.
 */
suspend fun encodeImageUriToBase64Jpeg(
    context: Context,
    uri: Uri,
    maxDimensionPx: Int = Int.MAX_VALUE,
    squareCrop: Boolean = false,
    maxBase64Chars: Int = 440_000
): String? = withContext(Dispatchers.IO) {
    try {
        val resolver = context.contentResolver

        // Step 1: Read original bounds without allocating pixels
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val origW = boundsOpts.outWidth
        val origH = boundsOpts.outHeight
        if (origW <= 0 || origH <= 0) return@withContext null

        // Step 2: Check EXIF orientation so portrait/rotated photos stay upright
        val exifOrientation = runCatching {
            resolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL
        val needsExifTransform = exifOrientation != ExifInterface.ORIENTATION_NORMAL &&
            exifOrientation != ExifInterface.ORIENTATION_UNDEFINED

        // Fast path: if no square crop, no EXIF transform, no explicit downscale cap, and the
        // original image bytes already fit cleanly within maxBase64Chars & safe display bounds,
        // preserve the exact original bytes untouched at 100% original resolution and quality.
        val maxRawBytes = (maxBase64Chars * 3) / 4
        if (!squareCrop && !needsExifTransform && max(origW, origH) <= maxDimensionPx && max(origW, origH) <= 4096) {
            val rawBytes = runCatching {
                resolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()
            if (rawBytes != null && rawBytes.isNotEmpty() && rawBytes.size <= maxRawBytes) {
                val b64 = Base64.encodeToString(rawBytes, Base64.NO_WRAP)
                if (b64.length <= maxBase64Chars) {
                    return@withContext b64
                }
            }
        }

        // Step 3: Decode at full original resolution (inSampleSize = 1) unless explicitly capped or OOM occurs
        var sampleSize = 1
        if (maxDimensionPx < Int.MAX_VALUE) {
            while ((origW / sampleSize) > maxDimensionPx * 2 || (origH / sampleSize) > maxDimensionPx * 2) {
                sampleSize *= 2
            }
        }
        var decoded: Bitmap? = null
        while (decoded == null && sampleSize <= 16) {
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            decoded = try {
                resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                }
            } catch (_: OutOfMemoryError) {
                null
            }
            if (decoded == null) {
                sampleSize *= 2
            }
        }
        val baseDecoded = decoded ?: return@withContext null

        // Step 4: Apply EXIF orientation if needed while keeping full pixel dimensions
        val oriented = applyExifOrientation(baseDecoded, exifOrientation)

        // Step 5: Optional square center crop (for avatars) — keep full square resolution
        val cropped = if (squareCrop && oriented.width != oriented.height) {
            val side = min(oriented.width, oriented.height)
            val left = (oriented.width - side) / 2
            val top = (oriented.height - side) / 2
            Bitmap.createBitmap(oriented, left, top, side, side).also {
                if (it !== oriented) oriented.recycle()
            }
        } else {
            oriented
        }

        // Step 6: Only apply an explicit caller maxDimensionPx cap if provided
        val longest = max(cropped.width, cropped.height)
        val working = if (maxDimensionPx < Int.MAX_VALUE && longest > maxDimensionPx) {
            val ratio = maxDimensionPx.toFloat() / longest.toFloat()
            val targetW = (cropped.width * ratio).toInt().coerceAtLeast(1)
            val targetH = (cropped.height * ratio).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(cropped, targetW, targetH, true).also {
                if (it !== cropped) cropped.recycle()
            }
        } else {
            cropped
        }

        val encoded = compressBitmapPreservingResolution(working, maxBase64Chars)
        working.recycle()
        encoded
    } catch (_: Throwable) {
        null
    }
}

private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.postRotate(90f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.postRotate(270f)
            matrix.postScale(-1f, 1f)
        }
        else -> return bitmap
    }
    return try {
        val transformed = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (transformed !== bitmap) bitmap.recycle()
        transformed
    } catch (_: Throwable) {
        bitmap
    }
}

/**
 * Compresses [source] to a Base64 JPEG under [maxBase64Chars], trying the exact original pixel
 * dimensions first across JPEG qualities before applying any gentle fallback downscale.
 */
private fun compressBitmapPreservingResolution(
    source: Bitmap,
    maxBase64Chars: Int
): String? {
    // Pass 1: Preserve exact original resolution across JPEG quality levels
    val originalQualities = intArrayOf(95, 88, 80, 72, 62, 52, 42, 34, 26, 20)
    val out = ByteArrayOutputStream()
    for (q in originalQualities) {
        out.reset()
        source.compress(Bitmap.CompressFormat.JPEG, q, out)
        val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        if (b64.length <= maxBase64Chars) {
            return b64
        }
    }

    // Pass 2: Last-resort safety fallback for ultra-high-megapixel images that cannot fit within
    // Firestore's document size limit even at low JPEG quality
    val fallbackScales = floatArrayOf(0.85f, 0.72f, 0.60f, 0.48f, 0.38f, 0.28f, 0.20f)
    val fallbackQualities = intArrayOf(50, 38, 28, 20)
    for (scale in fallbackScales) {
        val targetW = (source.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (source.height * scale).roundToInt().coerceAtLeast(1)
        val scaled = try {
            Bitmap.createScaledBitmap(source, targetW, targetH, true)
        } catch (_: Throwable) {
            continue
        }
        try {
            for (q in fallbackQualities) {
                out.reset()
                scaled.compress(Bitmap.CompressFormat.JPEG, q, out)
                val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                if (b64.length <= maxBase64Chars) {
                    return b64
                }
            }
        } finally {
            if (scaled !== source) scaled.recycle()
        }
    }
    return null
}

/**
 * Produces a heavily obscured low-res blurred preview bitmap so locked photos
 * remain genuinely hidden across all Android API levels (API 24+).
 */
@Composable
fun rememberBlurredBase64ImageBitmap(base64: String): ImageBitmap? {
    return remember(base64) {
        if (base64.isBlank()) {
            null
        } else {
            runCatching {
                val bytes = Base64.decode(base64, Base64.DEFAULT)
                val opts = BitmapFactory.Options().apply { inSampleSize = 8 }
                val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return@runCatching null
                val tiny = Bitmap.createScaledBitmap(raw, 12, 12, true)
                val blurred = Bitmap.createScaledBitmap(tiny, 160, 160, true)
                if (raw !== tiny) raw.recycle()
                if (tiny !== blurred) tiny.recycle()
                blurred.asImageBitmap()
            }.getOrNull()
        }
    }
}

/**
 * Compresses an in-memory Bitmap (e.g., from camera snap) into a Firestore-safe Base64 JPEG
 * while keeping its exact original pixel dimensions whenever it fits within [maxBase64Chars].
 */
suspend fun encodeBitmapToBase64Jpeg(
    bitmap: Bitmap,
    maxDimensionPx: Int = Int.MAX_VALUE,
    maxBase64Chars: Int = 440_000
): String? = withContext(Dispatchers.IO) {
    try {
        val longest = max(bitmap.width, bitmap.height)
        val working = if (maxDimensionPx < Int.MAX_VALUE && longest > maxDimensionPx) {
            val ratio = maxDimensionPx.toFloat() / longest.toFloat()
            val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
            val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        } else {
            bitmap
        }
        val encoded = compressBitmapPreservingResolution(working, maxBase64Chars)
        if (working !== bitmap) working.recycle()
        encoded
    } catch (_: Throwable) {
        null
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FullScreenPhotoDialog(
    photoBase64: String,
    contentDescription: String,
    onDismiss: () -> Unit,
    onReportPhoto: (() -> Unit)? = null,
    viewCount: Long? = null
) {
    val bitmap = rememberBase64ImageBitmap(photoBase64) ?: return
    val haptics = LocalHapticFeedback.current
    var scale by remember(photoBase64) { mutableFloatStateOf(1f) }
    var offset by remember(photoBase64) { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    fun clampOffset(raw: Offset, targetScale: Float): Offset {
        if (targetScale <= 1.01f || containerSize.width <= 0 || containerSize.height <= 0) {
            return Offset.Zero
        }
        val maxX = ((containerSize.width * (targetScale - 1f)) / 2f).coerceAtLeast(0f)
        val maxY = ((containerSize.height * (targetScale - 1f)) / 2f).coerceAtLeast(0f)
        return Offset(
            x = raw.x.coerceIn(-maxX, maxX),
            y = raw.y.coerceIn(-maxY, maxY)
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.95f))
                .clipToBounds()
                .onSizeChanged { containerSize = it }
                .pointerInput(photoBase64, onReportPhoto) {
                    detectTapGestures(
                        onDoubleTap = { tapOffset ->
                            if (scale > 1.05f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                val targetScale = 2.5f
                                val centerX = containerSize.width / 2f
                                val centerY = containerSize.height / 2f
                                val focusedOffset = Offset(
                                    x = (centerX - tapOffset.x) * (targetScale - 1f),
                                    y = (centerY - tapOffset.y) * (targetScale - 1f)
                                )
                                scale = targetScale
                                offset = clampOffset(focusedOffset, targetScale)
                            }
                        },
                        onLongPress = if (onReportPhoto != null) {
                            {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onReportPhoto()
                            }
                        } else {
                            null
                        }
                    )
                }
                .pointerInput(photoBase64) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 5f)
                        scale = if (nextScale <= 1.01f) 1f else nextScale
                        offset = if (scale <= 1.01f) {
                            Offset.Zero
                        } else {
                            clampOffset(offset + pan, scale)
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = bitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 72.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    }
                    .testTag("fullscreen_photo_image")
            )

            if (viewCount != null) {
                ViewCountOverlayPill(
                    viewCount = viewCount,
                    showLabel = true,
                    iconSize = 15.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 30.dp, start = 16.dp),
                    testTagValue = "fullscreen_photo_views_badge"
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 24.dp, end = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onReportPhoto != null) {
                    Surface(
                        onClick = onReportPhoto,
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.68f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                        modifier = Modifier.testTag("fullscreen_photo_report_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OutlinedFlag,
                                contentDescription = "Report photo",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Report",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.68f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("fullscreen_photo_close_button")
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close photo viewer",
                            tint = Color.White
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp, start = 16.dp, end = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (scale <= 1.01f) {
                    Text(
                        text = "Pinch or double-tap to zoom",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        IconButton(
                            onClick = {
                                val next = (scale - 0.5f).coerceAtLeast(1f)
                                scale = next
                                offset = clampOffset(offset, next)
                            },
                            enabled = scale > 1.01f,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("fullscreen_photo_zoom_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ZoomOut,
                                contentDescription = "Zoom out",
                                tint = if (scale > 1.01f) Color.White else Color.White.copy(alpha = 0.35f)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(enabled = scale > 1.01f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("fullscreen_photo_zoom_reset_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (scale > 1.01f) "${(scale * 100).roundToInt()}% • Reset" else "100%",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                        IconButton(
                            onClick = {
                                val next = (scale + 0.5f).coerceAtMost(5f)
                                scale = next
                                offset = clampOffset(offset, next)
                            },
                            enabled = scale < 4.99f,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("fullscreen_photo_zoom_in_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ZoomIn,
                                contentDescription = "Zoom in",
                                tint = if (scale < 4.99f) Color.White else Color.White.copy(alpha = 0.35f)
                            )
                        }
                    }
                }
            }
        }
    }
}
