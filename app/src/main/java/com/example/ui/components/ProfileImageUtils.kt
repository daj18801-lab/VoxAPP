package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min

private object Base64BitmapCache {
    private val cache = LruCache<String, ImageBitmap>(48)

    fun decode(base64: String): ImageBitmap? {
        if (base64.isBlank()) return null
        val key = "${base64.length}_${base64.hashCode()}"
        cache.get(key)?.let { return it }
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            val imageBitmap = bmp.asImageBitmap()
            cache.put(key, imageBitmap)
            imageBitmap
        } catch (_: Exception) {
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
 * Decodes a Photo Picker image URI safely with inSampleSize downsampling, optionally center-crops
 * to a square (for profile avatars), scales down to [maxDimensionPx], and compresses to JPEG
 * Base64 staying strictly within [maxBase64Chars] so Firestore documents remain fast & well under 1 MiB.
 */
suspend fun encodeImageUriToBase64Jpeg(
    context: Context,
    uri: Uri,
    maxDimensionPx: Int = 640,
    squareCrop: Boolean = false,
    maxBase64Chars: Int = 360_000
): String? = withContext(Dispatchers.IO) {
    try {
        val resolver = context.contentResolver

        // Step 1: Read bounds only
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val origW = boundsOpts.outWidth
        val origH = boundsOpts.outHeight
        if (origW <= 0 || origH <= 0) return@withContext null

        // Step 2: Calculate power-of-two sample size to avoid OOM on large camera photos
        var sampleSize = 1
        while ((origW / sampleSize) > maxDimensionPx * 2 || (origH / sampleSize) > maxDimensionPx * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@withContext null

        // Step 3: Optional square center crop (for avatars)
        val cropped = if (squareCrop && decoded.width != decoded.height) {
            val side = min(decoded.width, decoded.height)
            val left = (decoded.width - side) / 2
            val top = (decoded.height - side) / 2
            Bitmap.createBitmap(decoded, left, top, side, side).also {
                if (it != decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        // Step 4: Scale proportionally to fit maxDimensionPx
        val longest = max(cropped.width, cropped.height)
        val scaled = if (longest > maxDimensionPx) {
            val ratio = maxDimensionPx.toFloat() / longest.toFloat()
            val targetW = (cropped.width * ratio).toInt().coerceAtLeast(1)
            val targetH = (cropped.height * ratio).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(cropped, targetW, targetH, true).also {
                if (it != cropped) cropped.recycle()
            }
        } else {
            cropped
        }

        // Step 5: Iteratively compress JPEG until Base64 fits target budget
        val qualities = intArrayOf(78, 65, 52, 40, 30)
        var encoded: String? = null
        for (q in qualities) {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, q, out)
            val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            if (b64.length <= maxBase64Chars) {
                encoded = b64
                break
            }
        }
        scaled.recycle()
        encoded
    } catch (_: Exception) {
        null
    }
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
 * Compresses an in-memory Bitmap (e.g., from camera snap) into a Firestore-safe Base64 JPEG.
 */
suspend fun encodeBitmapToBase64Jpeg(
    bitmap: Bitmap,
    maxDimensionPx: Int = 640,
    maxBase64Chars: Int = 360_000
): String? = withContext(Dispatchers.IO) {
    try {
        val longest = max(bitmap.width, bitmap.height)
        val scaled = if (longest > maxDimensionPx) {
            val ratio = maxDimensionPx.toFloat() / longest.toFloat()
            val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
            val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        } else {
            bitmap
        }
        val qualities = intArrayOf(80, 68, 54, 42, 32)
        var encoded: String? = null
        for (q in qualities) {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, q, out)
            val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            if (b64.length <= maxBase64Chars) {
                encoded = b64
                break
            }
        }
        if (scaled !== bitmap) scaled.recycle()
        encoded
    } catch (_: Exception) {
        null
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FullScreenPhotoDialog(
    photoBase64: String,
    contentDescription: String,
    onDismiss: () -> Unit,
    onReportPhoto: (() -> Unit)? = null
) {
    val bitmap = rememberBase64ImageBitmap(photoBase64) ?: return
    val haptics = LocalHapticFeedback.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f))
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = bitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .then(
                        if (onReportPhoto != null) {
                            Modifier.combinedClickable(
                                onClick = {},
                                onLongClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onReportPhoto()
                                }
                            )
                        } else {
                            Modifier
                        }
                    )
                    .testTag("fullscreen_photo_image")
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 24.dp, end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onReportPhoto != null) {
                    Surface(
                        onClick = onReportPhoto,
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.65f),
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
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier.size(48.dp)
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
        }
    }
}
