package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Base64
import com.example.data.Reel
import com.example.data.ReelChunk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

data class PreparedReelVideo(
    val durationSec: Long,
    val thumbnailBase64: String,
    val chunksBase64: List<String>,
    val mimeType: String = "video/mp4",
    val mediaType: String = Reel.MEDIA_TYPE_VIDEO,
    val localPreviewFile: File? = null
)

/**
 * Prepares short vertical Reels videos (<= 30 seconds) for Firestore-backed chunk storage
 * and reconstructs cached local .mp4 files for smooth TextureView + MediaPlayer playback.
 */
object ReelVideoHelper {

    private const val MAX_DURATION_MS = 30_900L // allow small rounding up to 30.9s -> coerced to 30s
    private const val CHUNK_RAW_BYTES = 460_000 // ~613k Base64 chars (< 680k Firestore rule bound)
    private const val MAX_CHUNKS = 16
    private const val MAX_TOTAL_RAW_BYTES = CHUNK_RAW_BYTES * MAX_CHUNKS // ~7.36 MB

    suspend fun prepareVideoForUpload(
        context: Context,
        uri: Uri
    ): Result<PreparedReelVideo> = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?: 0L

            if (durationMs <= 0L) {
                return@withContext Result.failure(
                    IllegalArgumentException("Could not read video duration. Please pick an MP4 clip.")
                )
            }
            if (durationMs > MAX_DURATION_MS) {
                val actualSec = ((durationMs + 500L) / 1000L)
                return@withContext Result.failure(
                    IllegalArgumentException("Reels must be 30 seconds or shorter (selected video is ${actualSec}s).")
                )
            }
            val durationSec = ((durationMs + 500L) / 1000L)
                .coerceIn(1L, Reel.MAX_DURATION_SECONDS.toLong())

            // Extract compressed JPEG cover thumbnail
            val frame = retriever.getFrameAtTime(
                minOf(500_000L, durationMs * 500L),
                MediaMetadataRetriever.OPTION_CLOSEST_SYNC
            )
            val thumbnailBase64 = if (frame != null) {
                encodeThumbnail(frame)
            } else {
                ""
            }

            // Read raw video bytes (bounded so upload fits cleanly into <= 16 Firestore chunks)
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(32_768)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_TOTAL_RAW_BYTES) {
                        return@withContext Result.failure(
                            IllegalArgumentException(
                                "Video file is too large (max ~7 MB for 30s Reel). Record in 720p or trim the clip shorter."
                            )
                        )
                    }
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            } ?: return@withContext Result.failure(
                IllegalArgumentException("Unable to open selected video file.")
            )

            if (rawBytes.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Selected video file is empty."))
            }

            val chunks = ArrayList<String>()
            var offset = 0
            while (offset < rawBytes.size) {
                val len = minOf(CHUNK_RAW_BYTES, rawBytes.size - offset)
                val encoded = Base64.encodeToString(rawBytes, offset, len, Base64.NO_WRAP)
                chunks.add(encoded)
                offset += len
            }

            if (chunks.isEmpty() || chunks.size > MAX_CHUNKS) {
                return@withContext Result.failure(
                    IllegalArgumentException("Video exceeds maximum chunk count ($MAX_CHUNKS). Try a shorter clip.")
                )
            }

            Result.success(
                PreparedReelVideo(
                    durationSec = durationSec,
                    thumbnailBase64 = thumbnailBase64,
                    chunksBase64 = chunks,
                    mimeType = "video/mp4",
                    mediaType = Reel.MEDIA_TYPE_VIDEO
                )
            )
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException(e.message ?: "Failed to process video."))
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun prepareRecordedVideoFileForUpload(
        context: Context,
        file: File
    ): Result<PreparedReelVideo> {
        val base = prepareVideoForUpload(context, Uri.fromFile(file))
        return base.map { it.copy(localPreviewFile = file) }
    }

    suspend fun preparePhotoReelForUpload(
        context: Context,
        uris: List<Uri>,
        slideDurationSec: Int = 4
    ): Result<PreparedReelVideo> = withContext(Dispatchers.IO) {
        val picked = uris.take(Reel.MAX_PHOTO_SLIDES)
        if (picked.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Please select at least 1 picture."))
        }
        try {
            val framesBase64 = mutableListOf<String>()
            var coverThumb = ""
            picked.forEachIndexed { index, uri ->
                val bmp = decodeFullResolutionBitmap(context, uri)
                    ?: return@forEachIndexed
                if (index == 0) {
                    val thumbCopy = bmp.copy(bmp.config ?: Bitmap.Config.ARGB_8888, false)
                    coverThumb = encodeThumbnail(thumbCopy)
                }
                val encodedFrame = encodeJpegUnderBound(bmp, maxChars = 640_000, startQuality = 92)
                if (encodedFrame.isNotBlank()) {
                    framesBase64.add(encodedFrame)
                }
            }
            if (framesBase64.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Could not load selected pictures."))
            }
            val safeSlideSec = slideDurationSec.coerceIn(2, 6)
            val totalDuration = (framesBase64.size * safeSlideSec).toLong()
                .coerceIn(1L, Reel.MAX_DURATION_SECONDS.toLong())
            Result.success(
                PreparedReelVideo(
                    durationSec = totalDuration,
                    thumbnailBase64 = coverThumb.ifBlank { framesBase64.first().take(125_000) },
                    chunksBase64 = framesBase64,
                    mimeType = "image/jpeg",
                    mediaType = Reel.MEDIA_TYPE_PHOTO
                )
            )
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException(e.message ?: "Failed to prepare picture Reel."))
        }
    }

    suspend fun encodeOverlayStickerImage(
        context: Context,
        uri: Uri
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val bmp = decodeFullResolutionBitmap(context, uri)
                ?: return@withContext Result.failure(IllegalArgumentException("Could not read selected picture."))
            val encoded = encodeJpegUnderBound(bmp, maxChars = 140_000, startQuality = 88)
            if (encoded.isBlank()) {
                Result.failure(IllegalArgumentException("Picture could not be encoded."))
            } else {
                Result.success(encoded)
            }
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException(e.message ?: "Failed to load picture."))
        }
    }

    private fun decodeFullResolutionBitmap(context: Context, uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        val origW = bounds.outWidth
        val origH = bounds.outHeight
        if (origW <= 0 || origH <= 0) return null
        var sample = 1
        var decoded: Bitmap? = null
        while (decoded == null && sample <= 16) {
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            decoded = try {
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                }
            } catch (_: OutOfMemoryError) {
                null
            }
            if (decoded == null) sample *= 2
        }
        return decoded
    }

    private fun encodeJpegUnderBound(bitmap: Bitmap, maxChars: Int, startQuality: Int): String {
        val baos = ByteArrayOutputStream()
        var quality = startQuality
        var encoded = ""
        // Pass 1: Keep exact original pixel dimensions across JPEG quality levels
        while (quality >= 20) {
            baos.reset()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            if (encoded.length <= maxChars) {
                runCatching { bitmap.recycle() }
                return encoded
            }
            quality -= 10
        }
        // Pass 2: Last-resort fallback scaling only if full-res still exceeds Firestore chunk budget
        val fallbackScales = floatArrayOf(0.85f, 0.72f, 0.60f, 0.48f, 0.36f, 0.25f)
        for (scale in fallbackScales) {
            val targetW = (bitmap.width * scale).toInt().coerceAtLeast(1)
            val targetH = (bitmap.height * scale).toInt().coerceAtLeast(1)
            val scaled = try {
                Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
            } catch (_: Throwable) {
                continue
            }
            try {
                for (q in intArrayOf(54, 40, 28, 20)) {
                    baos.reset()
                    scaled.compress(Bitmap.CompressFormat.JPEG, q, baos)
                    encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                    if (encoded.length <= maxChars) {
                        return encoded
                    }
                }
            } finally {
                if (scaled !== bitmap) runCatching { scaled.recycle() }
            }
        }
        runCatching { bitmap.recycle() }
        return if (encoded.length <= maxChars) encoded else ""
    }

    private fun encodeThumbnail(bitmap: Bitmap): String {
        val maxDim = 480
        val width = bitmap.width.coerceAtLeast(1)
        val height = bitmap.height.coerceAtLeast(1)
        val scale = minOf(1f, maxDim.toFloat() / maxOf(width, height).toFloat())
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (width * scale).toInt().coerceAtLeast(1),
                (height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }
        val baos = ByteArrayOutputStream()
        var quality = 76
        var encoded = ""
        while (quality >= 36) {
            baos.reset()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            if (encoded.length <= 125_000) break
            quality -= 12
        }
        if (scaled !== bitmap) runCatching { scaled.recycle() }
        runCatching { bitmap.recycle() }
        return encoded
    }

    suspend fun getOrAssembleCachedVideoFile(
        context: Context,
        reelId: String,
        loadChunks: suspend () -> Result<List<ReelChunk>>
    ): Result<File> = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "reels_cache").apply { mkdirs() }
        val safeName = reelId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val target = File(dir, "$safeName.mp4")
        if (target.exists() && target.length() > 0L) {
            return@withContext Result.success(target)
        }

        val chunksResult = loadChunks()
        val chunks = chunksResult.getOrElse { return@withContext Result.failure(it) }
        if (chunks.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("Video data not found."))
        }

        val tmpFile = File(dir, "$safeName.tmp")
        return@withContext try {
            FileOutputStream(tmpFile).use { fos ->
                chunks.sortedBy { it.chunkIndex }.forEach { chunk ->
                    val decoded = Base64.decode(chunk.dataBase64, Base64.DEFAULT)
                    fos.write(decoded)
                }
            }
            if (target.exists()) target.delete()
            if (!tmpFile.renameTo(target)) {
                tmpFile.copyTo(target, overwrite = true)
                tmpFile.delete()
            }
            Result.success(target)
        } catch (e: Exception) {
            runCatching { tmpFile.delete() }
            Result.failure(e)
        }
    }

    private const val STORY_MAX_DURATION_MS = 15_900L // up to 15s short video clip for Stories
    private const val STORY_MAX_CHUNKS = 12
    private const val STORY_MAX_RAW_BYTES = CHUNK_RAW_BYTES * STORY_MAX_CHUNKS // ~5.5 MB

    suspend fun prepareStoryVideoForUpload(
        context: Context,
        uri: Uri
    ): Result<PreparedReelVideo> = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?: 0L

            if (durationMs <= 0L) {
                return@withContext Result.failure(
                    IllegalArgumentException("Could not read video clip. Please pick an MP4 clip.")
                )
            }
            if (durationMs > STORY_MAX_DURATION_MS) {
                val actualSec = ((durationMs + 500L) / 1000L)
                return@withContext Result.failure(
                    IllegalArgumentException("Story video clips must be 15 seconds or shorter (selected clip is ${actualSec}s).")
                )
            }
            val durationSec = ((durationMs + 500L) / 1000L).coerceIn(1L, 15L)

            val frame = retriever.getFrameAtTime(
                minOf(400_000L, durationMs * 500L),
                MediaMetadataRetriever.OPTION_CLOSEST_SYNC
            )
            val thumbnailBase64 = if (frame != null) encodeThumbnail(frame) else ""

            val rawBytes = context.contentResolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(32_768)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > STORY_MAX_RAW_BYTES) {
                        return@withContext Result.failure(
                            IllegalArgumentException("Story clip is too large (max ~5.5 MB). Trim it shorter or record in 720p.")
                        )
                    }
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            } ?: return@withContext Result.failure(
                IllegalArgumentException("Unable to open selected video clip.")
            )

            if (rawBytes.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Selected video clip is empty."))
            }

            val chunks = ArrayList<String>()
            var offset = 0
            while (offset < rawBytes.size) {
                val len = minOf(CHUNK_RAW_BYTES, rawBytes.size - offset)
                val encoded = Base64.encodeToString(rawBytes, offset, len, Base64.NO_WRAP)
                chunks.add(encoded)
                offset += len
            }

            if (chunks.isEmpty() || chunks.size > STORY_MAX_CHUNKS) {
                return@withContext Result.failure(
                    IllegalArgumentException("Video clip exceeds maximum chunk count. Try a shorter clip.")
                )
            }

            Result.success(
                PreparedReelVideo(
                    durationSec = durationSec,
                    thumbnailBase64 = thumbnailBase64,
                    chunksBase64 = chunks,
                    mimeType = "video/mp4"
                )
            )
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException(e.message ?: "Failed to prepare video clip."))
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun getOrAssembleCachedStoryVideoFile(
        context: Context,
        storyId: String,
        loadChunks: suspend () -> Result<List<ReelChunk>>
    ): Result<File> = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "story_videos_cache").apply { mkdirs() }
        val safeName = storyId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val target = File(dir, "$safeName.mp4")
        if (target.exists() && target.length() > 0L) {
            return@withContext Result.success(target)
        }

        val chunksResult = loadChunks()
        val chunks = chunksResult.getOrElse { return@withContext Result.failure(it) }
        if (chunks.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("Story video clip not found."))
        }

        val tmpFile = File(dir, "$safeName.tmp")
        return@withContext try {
            FileOutputStream(tmpFile).use { fos ->
                chunks.sortedBy { it.chunkIndex }.forEach { chunk ->
                    val decoded = Base64.decode(chunk.dataBase64, Base64.DEFAULT)
                    fos.write(decoded)
                }
            }
            if (target.exists()) target.delete()
            if (!tmpFile.renameTo(target)) {
                tmpFile.copyTo(target, overwrite = true)
                tmpFile.delete()
            }
            Result.success(target)
        } catch (e: Exception) {
            runCatching { tmpFile.delete() }
            Result.failure(e)
        }
    }
}
