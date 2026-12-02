package com.example.media

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

/**
 * Persists which incoming PTT / voice clips the local user has already tapped to replay,
 * so every incoming clip in DMs and Chat Rooms keeps a clear "UNHEARD" indicator until played.
 */
object PttReplayPrefs {
    private const val PREFS_NAME = "vox_ptt_clip_replay_prefs"
    private const val KEY_PREFIX = "heard_clips_"
    private const val MAX_STORED_IDS = 600

    private val flowsByUser = ConcurrentHashMap<String, MutableStateFlow<Set<String>>>()

    fun heardClipIdsFlow(context: Context, userId: String): StateFlow<Set<String>> {
        val safeUid = userId.ifBlank { "default" }
        return flowsByUser.getOrPut(safeUid) {
            MutableStateFlow(loadHeardIds(context.applicationContext, safeUid))
        }.asStateFlow()
    }

    fun markClipHeard(context: Context, userId: String, messageId: String) {
        if (messageId.isBlank()) return
        val safeUid = userId.ifBlank { "default" }
        val appContext = context.applicationContext
        val flow = flowsByUser.getOrPut(safeUid) {
            MutableStateFlow(loadHeardIds(appContext, safeUid))
        }
        val current = flow.value
        if (current.contains(messageId)) return

        val ordered = LinkedHashSet<String>(current.size + 1)
        ordered.addAll(current)
        ordered.add(messageId)
        val trimmed = if (ordered.size > MAX_STORED_IDS) {
            ordered.drop(ordered.size - MAX_STORED_IDS).toCollection(LinkedHashSet())
        } else {
            ordered
        }
        flow.value = trimmed
        saveHeardIds(appContext, safeUid, trimmed)
    }

    private fun loadHeardIds(appContext: Context, safeUid: String): Set<String> {
        val raw = appContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString("$KEY_PREFIX$safeUid", "")
            .orEmpty()
        if (raw.isBlank()) return emptySet()
        return raw.split('\n')
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toCollection(LinkedHashSet())
    }

    private fun saveHeardIds(appContext: Context, safeUid: String, ids: Set<String>) {
        appContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("$KEY_PREFIX$safeUid", ids.joinToString("\n"))
            .apply()
    }
}
