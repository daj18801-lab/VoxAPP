package com.example.util

import android.app.Activity
import android.content.Context
import android.content.Intent

/**
 * Single top-level invite URL constant for VOX friend invites.
 * Update this value if the Play Store or test distribution link changes.
 */
const val VOX_INVITE_URL = "https://play.google.com/store/apps/details?id=com.aistudio.voxstage.rkmvqp"

/**
 * Normalizes a raw VOX username/handle for display in invite copy, returning null when missing,
 * blank, or literal "null".
 */
fun normalizeInviteUsername(username: String?): String? {
    val cleaned = username?.trim()?.removePrefix("@").orEmpty()
    return cleaned.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
}

/**
 * Builds the pre-filled VOX invite share text using [username] when available, or a clean fallback
 * when missing/blank.
 */
fun buildVoxInviteMessage(username: String?): String {
    val cleanUsername = normalizeInviteUsername(username)
    return if (cleanUsername != null) {
        "Grab VOX so we can use live walkie-talkie & voice notes: $VOX_INVITE_URL. Add me: @$cleanUsername"
    } else {
        "Grab VOX so we can use live walkie-talkie & voice notes: $VOX_INVITE_URL"
    }
}

/**
 * Launches Android's native share sheet (`Intent.ACTION_SEND` wrapped in `Intent.createChooser`)
 * with a pre-filled VOX walkie-talkie & voice notes invite message.
 */
fun shareVoxInvite(context: Context, username: String?) {
    val shareBody = buildVoxInviteMessage(username)
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, shareBody)
    }
    val chooserIntent = Intent.createChooser(sendIntent, "Invite a friend to VOX").apply {
        if (context !is Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    runCatching {
        context.startActivity(chooserIntent)
    }
}
