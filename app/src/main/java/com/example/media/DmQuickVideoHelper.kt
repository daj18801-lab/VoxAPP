package com.example.media

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Helper for DM quick camera videos (up to 15s):
 * - Encodes recorded MP4 clips into Base64 chunks that fit existing DirectMessage fields
 * - Decodes & caches playable MP4 files in cacheDir
 * - Extracts & caches thumbnail frames off the main thread
 * - Saves videos to the device gallery via zero-permission MediaStore on Android 10+
 */
object DmQuickVideoHelper {
    const val MAX_VIDEO_DURATION_MS = 15_000L
    const val MAX_VIDEO_FILE_BYTES = 550_000L
    private const val CHUNK1_MAX_BASE64_CHARS = 455_000
    private const val CHUNK2_MAX_BASE64_CHARS = 295_000
    private const val TOTAL_MAX_BASE64_CHARS = CHUNK1_MAX_BASE64_CHARS + CHUNK2_MAX_BASE64_CHARS

    private val thumbnailCache = object : LruCache<String, Bitmap>(24) {}

    fun createTempRecordingFile(context: Context): File {
        val dir = File(context.cacheDir, "dm_quick_video_recordings").apply { mkdirs() }
        // Clean up old stale temp recordings (> 1 hour old)
        val cutoff = System.currentTimeMillis() - 3_600_000L
        dir.listFiles()?.forEach { f ->
            if (f.lastModified() < cutoff) {
                runCatching { f.delete() }
            }
        }
        return File(dir, "vox_clip_${System.currentTimeMillis()}.mp4")
    }

    /**
     * Encodes an MP4 file into (chunk1 -> imageBase64, chunk2 -> optional audioBase64).
     * Keeps chunk2 empty whenever the video fits inside chunk1 alone.
     */
    suspend fun encodeVideoFileToChunks(videoFile: File): Result<Pair<String, String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(videoFile.exists() && videoFile.length() > 0L) {
                    "Recorded video file was empty. Please try recording again."
                }
                val bytes = videoFile.readBytes()
                val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                require(base64.length <= TOTAL_MAX_BASE64_CHARS) {
                    "Video is slightly too large to send (${bytes.size / 1024} KB). Try a shorter clip."
                }
                if (base64.length <= CHUNK1_MAX_BASE64_CHARS) {
                    base64 to ""
                } else {
                    val part1 = base64.substring(0, CHUNK1_MAX_BASE64_CHARS)
                    val part2 = base64.substring(CHUNK1_MAX_BASE64_CHARS)
                    part1 to part2
                }
            }
        }

    suspend fun writeVideoBase64ToCacheFile(
        context: Context,
        cacheKey: String,
        base64Payload: String
    ): File? = withContext(Dispatchers.IO) {
        if (base64Payload.isBlank()) return@withContext null
        runCatching {
            val dir = File(context.cacheDir, "dm_quick_videos").apply { mkdirs() }
            val safeKey = cacheKey.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(64).ifBlank {
                "vid_${base64Payload.hashCode()}"
            }
            val outFile = File(dir, "$safeKey.mp4")
            if (outFile.exists() && outFile.length() > 256L) {
                return@runCatching outFile
            }
            val bytes = Base64.decode(base64Payload, Base64.DEFAULT)
            if (bytes.isEmpty()) return@runCatching null
            FileOutputStream(outFile).use { fos ->
                fos.write(bytes)
                fos.flush()
            }
            outFile
        }.getOrNull()
    }

    suspend fun loadVideoThumbnail(
        context: Context,
        cacheKey: String,
        base64Payload: String
    ): Bitmap? {
        if (cacheKey.isNotBlank()) {
            thumbnailCache.get(cacheKey)?.let { if (!it.isRecycled) return it }
        }
        val file = writeVideoBase64ToCacheFile(context, cacheKey, base64Payload) ?: return null
        return withContext(Dispatchers.IO) {
            runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(file.absolutePath)
                    val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        ?: retriever.frameAtTime
                    if (frame != null && cacheKey.isNotBlank()) {
                        thumbnailCache.put(cacheKey, frame)
                    }
                    frame
                } finally {
                    runCatching { retriever.release() }
                }
            }.getOrNull()
        }
    }

    suspend fun saveVideoToGallery(
        context: Context,
        videoFile: File,
        senderName: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(videoFile.exists() && videoFile.length() > 0L) { "Video not available to save." }
            val safeSender = senderName.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(18).ifBlank { "VOX" }
            val fileName = "VOX_${safeSender}_${System.currentTimeMillis()}.mp4"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/VOX")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create gallery entry.")
                resolver.openOutputStream(uri)?.use { out ->
                    videoFile.inputStream().use { input -> input.copyTo(out) }
                } ?: error("Could not write video to gallery.")
                val doneValues = ContentValues().apply {
                    put(MediaStore.Video.Media.IS_PENDING, 0)
                }
                resolver.update(uri, doneValues, null, null)
                "Saved video to Movies/VOX"
            } else {
                val moviesDir = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.cacheDir
                val target = File(moviesDir, fileName)
                videoFile.copyTo(target, overwrite = true)
                "Saved video (${target.name})"
            }
        }
    }
}
