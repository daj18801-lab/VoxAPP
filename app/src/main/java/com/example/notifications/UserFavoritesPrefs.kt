package com.example.notifications

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Reactive local store for one-tap Favorite / Pin controls across Friends, DM threads, and Live Rooms.
 * Scoped per signed-in userId so multiple accounts on the same device keep separate everyday circles.
 */
object UserFavoritesPrefs {
    private const val PREFS_NAME = "vox_user_favorites_pins"
    private const val KEY_PINNED_THREADS = "pinned_threads_"
    private const val KEY_FAVORITE_FRIENDS = "favorite_friends_"
    private const val KEY_PINNED_ROOMS = "pinned_rooms_"

    private val _pinnedThreadIds = MutableStateFlow<Set<String>>(emptySet())
    val pinnedThreadIds: StateFlow<Set<String>> = _pinnedThreadIds.asStateFlow()

    private val _favoriteFriendIds = MutableStateFlow<Set<String>>(emptySet())
    val favoriteFriendIds: StateFlow<Set<String>> = _favoriteFriendIds.asStateFlow()

    private val _pinnedRoomIds = MutableStateFlow<Set<String>>(emptySet())
    val pinnedRoomIds: StateFlow<Set<String>> = _pinnedRoomIds.asStateFlow()

    @Volatile
    private var loadedUserId: String? = null

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun ensureLoaded(context: Context, userId: String) {
        val cleanUid = userId.trim().ifBlank { "default" }
        if (loadedUserId == cleanUid) return
        synchronized(this) {
            if (loadedUserId == cleanUid) return
            val sp = prefs(context)
            _pinnedThreadIds.value = sp.getStringSet("$KEY_PINNED_THREADS$cleanUid", emptySet())
                ?.filter { it.isNotBlank() }?.toSet().orEmpty()
            _favoriteFriendIds.value = sp.getStringSet("$KEY_FAVORITE_FRIENDS$cleanUid", emptySet())
                ?.filter { it.isNotBlank() }?.toSet().orEmpty()
            _pinnedRoomIds.value = sp.getStringSet("$KEY_PINNED_ROOMS$cleanUid", emptySet())
                ?.filter { it.isNotBlank() }?.toSet().orEmpty()
            loadedUserId = cleanUid
        }
    }

    fun togglePinnedThread(context: Context, userId: String, threadId: String): Boolean {
        val cleanId = threadId.trim()
        if (cleanId.isBlank()) return false
        val cleanUid = userId.trim().ifBlank { "default" }
        ensureLoaded(context, cleanUid)
        val next = _pinnedThreadIds.value.toMutableSet()
        val nowPinned = if (next.contains(cleanId)) {
            next.remove(cleanId)
            false
        } else {
            next.add(cleanId)
            true
        }
        _pinnedThreadIds.value = next.toSet()
        prefs(context).edit().putStringSet("$KEY_PINNED_THREADS$cleanUid", next).apply()
        return nowPinned
    }

    fun toggleFavoriteFriend(context: Context, userId: String, friendUid: String): Boolean {
        val cleanId = friendUid.trim()
        if (cleanId.isBlank()) return false
        val cleanUid = userId.trim().ifBlank { "default" }
        ensureLoaded(context, cleanUid)
        val next = _favoriteFriendIds.value.toMutableSet()
        val nowFav = if (next.contains(cleanId)) {
            next.remove(cleanId)
            false
        } else {
            next.add(cleanId)
            true
        }
        _favoriteFriendIds.value = next.toSet()
        prefs(context).edit().putStringSet("$KEY_FAVORITE_FRIENDS$cleanUid", next).apply()
        return nowFav
    }

    fun togglePinnedRoom(context: Context, userId: String, roomId: String): Boolean {
        val cleanId = roomId.trim()
        if (cleanId.isBlank()) return false
        val cleanUid = userId.trim().ifBlank { "default" }
        ensureLoaded(context, cleanUid)
        val next = _pinnedRoomIds.value.toMutableSet()
        val nowPinned = if (next.contains(cleanId)) {
            next.remove(cleanId)
            false
        } else {
            next.add(cleanId)
            true
        }
        _pinnedRoomIds.value = next.toSet()
        prefs(context).edit().putStringSet("$KEY_PINNED_ROOMS$cleanUid", next).apply()
        return nowPinned
    }
}
