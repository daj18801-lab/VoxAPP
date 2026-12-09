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
    private val disguisedAdminIdsMap = ConcurrentHashMap<String, Boolean>()
    private val effectiveTierMap = ConcurrentHashMap<String, StaffTier>()

    private val _namesFlow = MutableStateFlow<Map<String, String>>(emptyMap())
    val namesFlow: StateFlow<Map<String, String>> = _namesFlow.asStateFlow()

    private val _disguisedAdminIdsFlow = MutableStateFlow<Set<String>>(emptySet())
    val disguisedAdminIdsFlow: StateFlow<Set<String>> = _disguisedAdminIdsFlow.asStateFlow()

    private val _effectiveTiersFlow = MutableStateFlow<Map<String, StaffTier>>(emptyMap())
    val effectiveTiersFlow: StateFlow<Map<String, StaffTier>> = _effectiveTiersFlow.asStateFlow()

    fun updateFromDirectory(
        directoryEntries: List<DirectoryEntry>,
        currentUserProfile: UserProfile? = null,
        allUsers: List<UserProfile> = emptyList(),
        currentUserRealTier: StaffTier = StaffTier.USER
    ) {
        val next = LinkedHashMap<String, String>(directoryEntries.size + allUsers.size + 1)
        val nextDisguised = LinkedHashSet<String>()
        val nextTiers = LinkedHashMap<String, StaffTier>(directoryEntries.size + 1)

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
            if (entry.userId.isNotBlank()) {
                if (entry.isAdminIdentityDisguised()) {
                    nextDisguised.add(entry.userId)
                }
                nextTiers[entry.userId] = entry.tierEnum()
            }
        }
        currentUserProfile?.let { me ->
            val name = me.effectiveDisplayName().trim()
            if (me.userId.isNotBlank() && name.isNotBlank()) {
                next[me.userId] = name
            }
            if (me.userId.isNotBlank() && currentUserRealTier == StaffTier.ADMIN) {
                if (me.isAdminIdentityDisguised(currentUserRealTier)) {
                    nextDisguised.add(me.userId)
                    nextTiers[me.userId] = me.displayedStaffTier(currentUserRealTier)
                } else {
                    nextDisguised.remove(me.userId)
                    nextTiers[me.userId] = StaffTier.ADMIN
                }
            }
        }
        map.clear()
        map.putAll(next)
        if (_namesFlow.value != next) {
            _namesFlow.value = next
        }

        disguisedAdminIdsMap.clear()
        nextDisguised.forEach { disguisedAdminIdsMap[it] = true }
        if (_disguisedAdminIdsFlow.value != nextDisguised) {
            _disguisedAdminIdsFlow.value = nextDisguised.toSet()
        }

        effectiveTierMap.clear()
        effectiveTierMap.putAll(nextTiers)
        if (_effectiveTiersFlow.value != nextTiers) {
            _effectiveTiersFlow.value = nextTiers.toMap()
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

    fun setAdminDisguiseState(
        userId: String,
        disguised: Boolean,
        effectiveTier: StaffTier
    ) {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return
        if (disguised) {
            disguisedAdminIdsMap[cleanUid] = true
        } else {
            disguisedAdminIdsMap.remove(cleanUid)
        }
        effectiveTierMap[cleanUid] = effectiveTier
        val nextDisguised = disguisedAdminIdsMap.keys.toSet()
        if (_disguisedAdminIdsFlow.value != nextDisguised) {
            _disguisedAdminIdsFlow.value = nextDisguised
        }
        val nextTiers = effectiveTierMap.toMap()
        if (_effectiveTiersFlow.value != nextTiers) {
            _effectiveTiersFlow.value = nextTiers
        }
    }

    fun isAdminDisguised(userId: String?): Boolean {
        if (userId.isNullOrBlank()) return false
        return disguisedAdminIdsMap[userId] == true
    }

    fun resolveTier(userId: String?, fallback: StaffTier): StaffTier {
        if (userId.isNullOrBlank()) return fallback
        if (disguisedAdminIdsMap[userId] == true) {
            return effectiveTierMap[userId] ?: StaffTier.USER
        }
        return fallback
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
        disguisedAdminIdsMap.clear()
        effectiveTierMap.clear()
        _namesFlow.value = emptyMap()
        _disguisedAdminIdsFlow.value = emptySet()
        _effectiveTiersFlow.value = emptyMap()
    }
}
