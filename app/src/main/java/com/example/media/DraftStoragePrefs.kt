package com.example.media

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * Persists auto-saved Discovery Post and Story drafts on-device so users never lose work if
 * interrupted by an incoming call, PTT break-in, or switching apps.
 * Large base64 photo payloads are stored in dedicated app-private files so SharedPreferences
 * stays lightweight and instant.
 */
data class SavedPostDraft(
    val text: String = "",
    val bgColorHex: String = "",
    val textColorHex: String = "",
    val boostToTop: Boolean = false,
    val photoBase64: String = "",
    val savedAtMillis: Long = 0L
) {
    fun hasContent(): Boolean = text.isNotBlank() || photoBase64.isNotBlank()
}

data class SavedStoryDraft(
    val caption: String = "",
    val backgroundStyleId: String = "sunset",
    val overlayXFraction: Float = 0.5f,
    val overlayYFraction: Float = 0.5f,
    val overlayTextSizeSp: Float = 22f,
    val overlayTextColorIndex: Int = 0,
    val overlayBackdropMode: Int = 1,
    val photoBase64: String = "",
    val savedAtMillis: Long = 0L
) {
    fun hasContent(): Boolean = caption.isNotBlank() || photoBase64.isNotBlank()
}

object DraftStoragePrefs {
    private const val PREFS_NAME = "vox_composer_drafts"
    private const val POST_PHOTO_FILE = "vox_draft_post_photo.b64"
    private const val STORY_PHOTO_FILE = "vox_draft_story_photo.b64"

    private const val KEY_POST_TEXT = "post_text"
    private const val KEY_POST_BG_HEX = "post_bg_hex"
    private const val KEY_POST_TEXT_HEX = "post_text_hex"
    private const val KEY_POST_BOOST = "post_boost"
    private const val KEY_POST_SAVED_AT = "post_saved_at"

    private const val KEY_STORY_CAPTION = "story_caption"
    private const val KEY_STORY_BG_ID = "story_bg_id"
    private const val KEY_STORY_OV_X = "story_ov_x"
    private const val KEY_STORY_OV_Y = "story_ov_y"
    private const val KEY_STORY_OV_SIZE = "story_ov_size"
    private const val KEY_STORY_OV_COLOR = "story_ov_color"
    private const val KEY_STORY_OV_BACKDROP = "story_ov_backdrop"
    private const val KEY_STORY_SAVED_AT = "story_saved_at"

    private val _hasPostDraft = MutableStateFlow(false)
    val hasPostDraft: StateFlow<Boolean> = _hasPostDraft.asStateFlow()

    private val _hasStoryDraft = MutableStateFlow(false)
    val hasStoryDraft: StateFlow<Boolean> = _hasStoryDraft.asStateFlow()

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun readPhotoFile(context: Context, fileName: String): String {
        return runCatching {
            val f = File(context.applicationContext.filesDir, fileName)
            if (f.exists() && f.length() <= 1_200_000L) f.readText() else ""
        }.getOrDefault("")
    }

    private fun writePhotoFile(context: Context, fileName: String, base64: String) {
        runCatching {
            val f = File(context.applicationContext.filesDir, fileName)
            if (base64.isBlank()) {
                if (f.exists()) f.delete()
            } else {
                f.writeText(base64)
            }
        }
    }

    fun syncDraftFlags(context: Context) {
        val p = prefs(context)
        val postHasText = p.getString(KEY_POST_TEXT, "").orEmpty().isNotBlank()
        val postHasPhoto = File(context.applicationContext.filesDir, POST_PHOTO_FILE).let { it.exists() && it.length() > 0L }
        _hasPostDraft.value = postHasText || postHasPhoto

        val storyHasText = p.getString(KEY_STORY_CAPTION, "").orEmpty().isNotBlank()
        val storyHasPhoto = File(context.applicationContext.filesDir, STORY_PHOTO_FILE).let { it.exists() && it.length() > 0L }
        _hasStoryDraft.value = storyHasText || storyHasPhoto
    }

    fun loadPostDraft(context: Context): SavedPostDraft {
        val p = prefs(context)
        val draft = SavedPostDraft(
            text = p.getString(KEY_POST_TEXT, "").orEmpty(),
            bgColorHex = p.getString(KEY_POST_BG_HEX, "").orEmpty(),
            textColorHex = p.getString(KEY_POST_TEXT_HEX, "").orEmpty(),
            boostToTop = p.getBoolean(KEY_POST_BOOST, false),
            photoBase64 = readPhotoFile(context, POST_PHOTO_FILE),
            savedAtMillis = p.getLong(KEY_POST_SAVED_AT, 0L)
        )
        _hasPostDraft.value = draft.hasContent()
        return draft
    }

    fun savePostDraft(context: Context, draft: SavedPostDraft) {
        if (!draft.hasContent()) {
            clearPostDraft(context)
            return
        }
        val now = if (draft.savedAtMillis > 0L) draft.savedAtMillis else System.currentTimeMillis()
        prefs(context).edit()
            .putString(KEY_POST_TEXT, draft.text)
            .putString(KEY_POST_BG_HEX, draft.bgColorHex)
            .putString(KEY_POST_TEXT_HEX, draft.textColorHex)
            .putBoolean(KEY_POST_BOOST, draft.boostToTop)
            .putLong(KEY_POST_SAVED_AT, now)
            .apply()
        writePhotoFile(context, POST_PHOTO_FILE, draft.photoBase64)
        _hasPostDraft.value = true
    }

    fun clearPostDraft(context: Context) {
        prefs(context).edit()
            .remove(KEY_POST_TEXT)
            .remove(KEY_POST_BG_HEX)
            .remove(KEY_POST_TEXT_HEX)
            .remove(KEY_POST_BOOST)
            .remove(KEY_POST_SAVED_AT)
            .apply()
        writePhotoFile(context, POST_PHOTO_FILE, "")
        _hasPostDraft.value = false
    }

    fun loadStoryDraft(context: Context): SavedStoryDraft {
        val p = prefs(context)
        val draft = SavedStoryDraft(
            caption = p.getString(KEY_STORY_CAPTION, "").orEmpty(),
            backgroundStyleId = p.getString(KEY_STORY_BG_ID, "sunset").orEmpty().ifBlank { "sunset" },
            overlayXFraction = p.getFloat(KEY_STORY_OV_X, 0.5f).coerceIn(0.05f, 0.95f),
            overlayYFraction = p.getFloat(KEY_STORY_OV_Y, 0.5f).coerceIn(0.05f, 0.95f),
            overlayTextSizeSp = p.getFloat(KEY_STORY_OV_SIZE, 22f).coerceIn(14f, 44f),
            overlayTextColorIndex = p.getInt(KEY_STORY_OV_COLOR, 0),
            overlayBackdropMode = p.getInt(KEY_STORY_OV_BACKDROP, 1),
            photoBase64 = readPhotoFile(context, STORY_PHOTO_FILE),
            savedAtMillis = p.getLong(KEY_STORY_SAVED_AT, 0L)
        )
        _hasStoryDraft.value = draft.hasContent()
        return draft
    }

    fun saveStoryDraft(context: Context, draft: SavedStoryDraft) {
        if (!draft.hasContent()) {
            clearStoryDraft(context)
            return
        }
        val now = if (draft.savedAtMillis > 0L) draft.savedAtMillis else System.currentTimeMillis()
        prefs(context).edit()
            .putString(KEY_STORY_CAPTION, draft.caption)
            .putString(KEY_STORY_BG_ID, draft.backgroundStyleId)
            .putFloat(KEY_STORY_OV_X, draft.overlayXFraction)
            .putFloat(KEY_STORY_OV_Y, draft.overlayYFraction)
            .putFloat(KEY_STORY_OV_SIZE, draft.overlayTextSizeSp)
            .putInt(KEY_STORY_OV_COLOR, draft.overlayTextColorIndex)
            .putInt(KEY_STORY_OV_BACKDROP, draft.overlayBackdropMode)
            .putLong(KEY_STORY_SAVED_AT, now)
            .apply()
        writePhotoFile(context, STORY_PHOTO_FILE, draft.photoBase64)
        _hasStoryDraft.value = true
    }

    fun clearStoryDraft(context: Context) {
        prefs(context).edit()
            .remove(KEY_STORY_CAPTION)
            .remove(KEY_STORY_BG_ID)
            .remove(KEY_STORY_OV_X)
            .remove(KEY_STORY_OV_Y)
            .remove(KEY_STORY_OV_SIZE)
            .remove(KEY_STORY_OV_COLOR)
            .remove(KEY_STORY_OV_BACKDROP)
            .remove(KEY_STORY_SAVED_AT)
            .apply()
        writePhotoFile(context, STORY_PHOTO_FILE, "")
        _hasStoryDraft.value = false
    }
}
