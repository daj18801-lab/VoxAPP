package com.example.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

/**
 * Thread-safe, app-wide registry mapping userId -> latest live display name from
 * userDirectory (plus allUsers and the signed-in UserProfile).
 *
 * Ensures every denormalized record across DMs, long-press menus, friendships, posts,
 * comments, rooms, and notifications immediately reflects a user's updated display name
 * throughout the entire app.
 */
object LiveDisplayNameRegistry {
    private val map = ConcurrentHashMap<String, String>()
    private val _namesFlow = MutableStateFlow<Map<String, String>>(emptyMap())
    val namesFlow: StateFlow<Map<String, String>> = _namesFlow.asStateFlow()

    fun updateFromDirectory(
        directoryEntries: List<DirectoryEntry>,
        currentUserProfile: UserProfile? = null,
        allUsers: List<UserProfile> = emptyList()
    ) {
        val next = LinkedHashMap<String, String>(directoryEntries.size + allUsers.size + 1)
        allUsers.forEach { user ->
            val name = user.effectiveDisplayName().trim()
            if (user.userId.isNotBlank() && name.isNotBlank()) {
                next[user.userId] = name
            }
        }
        directoryEntries.forEach { entry ->
            val name = entry.effectiveDisplayName().trim()
            if (entry.userId.isNotBlank() && name.isNotBlank()) {
                next[entry.userId] = name
            }
        }
        currentUserProfile?.let { me ->
            val name = me.effectiveDisplayName().trim()
            if (me.userId.isNotBlank() && name.isNotBlank()) {
                next[me.userId] = name
            }
        }
        map.clear()
        map.putAll(next)
        if (_namesFlow.value != next) {
            _namesFlow.value = next
        }
    }

    fun updateSingle(userId: String, displayName: String) {
        val cleanUid = userId.trim()
        val cleanName = displayName.trim()
        if (cleanUid.isBlank() || cleanName.isBlank()) return
        val prev = map.put(cleanUid, cleanName)
        if (prev != cleanName) {
            _namesFlow.value = map.toMap()
        }
    }

    fun resolve(userId: String?, fallback: String): String {
        if (userId.isNullOrBlank()) return fallback
        val live = map[userId]?.trim()
        return if (!live.isNullOrBlank()) live else fallback
    }

    fun resolveOrNull(userId: String?): String? {
        if (userId.isNullOrBlank()) return null
        return map[userId]?.trim()?.takeIf { it.isNotBlank() }
    }

    fun clear() {
        map.clear()
        _namesFlow.value = emptyMap()
    }
}
