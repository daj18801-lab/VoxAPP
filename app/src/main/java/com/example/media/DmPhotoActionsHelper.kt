package com.example.media

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/**
 * Zero-permission MediaStore gallery saver and FileProvider share-sheet helper for DM photos.
 */
object DmPhotoActionsHelper {

    fun decodeBase64PhotoBitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return runCatching {
            val payload = base64.substringAfter("base64,", base64).trim()
            val bytes = Base64.decode(payload, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    fun savePhotoToGallery(context: Context, base64: String, senderName: String): Result<String> {
        val bitmap = decodeBase64PhotoBitmap(base64)
            ?: return Result.failure(IllegalArgumentException("Could not decode photo"))
        return runCatching {
            val safeSender = senderName.filter { it.isLetterOrDigit() }.take(16).ifBlank { "VOX" }
            val fileName = "VOX_${safeSender}_${System.currentTimeMillis()}.jpg"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/VOX")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Unable to create gallery entry")
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 94, out)) {
                        throw IllegalStateException("Failed to write photo bytes")
                    }
                } ?: throw IllegalStateException("Unable to open gallery output stream")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val readyValues = ContentValues().apply {
                        put(MediaStore.Images.Media.IS_PENDING, 0)
                    }
                    resolver.update(uri, readyValues, null, null)
                }
            } catch (e: Exception) {
                runCatching { resolver.delete(uri, null, null) }
                throw e
            }
            "Photo saved to Gallery"
        }
    }

    fun sharePhoto(context: Context, base64: String, senderName: String): Result<Unit> {
        val bitmap = decodeBase64PhotoBitmap(base64)
            ?: return Result.failure(IllegalArgumentException("Could not decode photo"))
        return runCatching {
            val sharedDir = File(context.cacheDir, "shared_photos").apply { mkdirs() }
            val outFile = File(sharedDir, "vox_share_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            val authority = "${context.packageName}.fileprovider"
            val uri = FileProvider.getUriForFile(context, authority, outFile)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "Shared from VOX")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share photo from ${senderName.ifBlank { "VOX" }}")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        }
    }
}
