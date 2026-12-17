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
    private val proUserIdsMap = ConcurrentHashMap<String, Boolean>()
    private val vipBadgeUserIdsMap = ConcurrentHashMap<String, Boolean>()
    private val customNameColorsMap = ConcurrentHashMap<String, String>()

    private val _namesFlow = MutableStateFlow<Map<String, String>>(emptyMap())
    val namesFlow: StateFlow<Map<String, String>> = _namesFlow.asStateFlow()

    private val _disguisedAdminIdsFlow = MutableStateFlow<Set<String>>(emptySet())
    val disguisedAdminIdsFlow: StateFlow<Set<String>> = _disguisedAdminIdsFlow.asStateFlow()

    private val _effectiveTiersFlow = MutableStateFlow<Map<String, StaffTier>>(emptyMap())
    val effectiveTiersFlow: StateFlow<Map<String, StaffTier>> = _effectiveTiersFlow.asStateFlow()

    private val _proUserIdsFlow = MutableStateFlow<Set<String>>(emptySet())
    val proUserIdsFlow: StateFlow<Set<String>> = _proUserIdsFlow.asStateFlow()

    private val _vipBadgeUserIdsFlow = MutableStateFlow<Set<String>>(emptySet())
    val vipBadgeUserIdsFlow: StateFlow<Set<String>> = _vipBadgeUserIdsFlow.asStateFlow()

    private val _customNameColorsFlow = MutableStateFlow<Map<String, String>>(emptyMap())
    val customNameColorsFlow: StateFlow<Map<String, String>> = _customNameColorsFlow.asStateFlow()

    fun updateFromDirectory(
        directoryEntries: List<DirectoryEntry>,
        currentUserProfile: UserProfile? = null,
        allUsers: List<UserProfile> = emptyList(),
        currentUserRealTier: StaffTier = StaffTier.USER,
        staffRoles: List<StaffRole> = emptyList()
    ) {
        val nowMs = System.currentTimeMillis()
        val next = LinkedHashMap<String, String>(directoryEntries.size + allUsers.size + 1)
        val nextDisguised = LinkedHashSet<String>()
        val nextTiers = LinkedHashMap<String, StaffTier>(directoryEntries.size + staffRoles.size + 1)
        val nextProIds = LinkedHashSet<String>()
        val nextVipIds = LinkedHashSet<String>()
        val nextCustomColors = LinkedHashMap<String, String>()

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
                if (entry.isProActive(nowMs)) {
                    nextProIds.add(entry.userId)
                }
                if (entry.hasVipProfileBadge(nowMs)) {
                    nextVipIds.add(entry.userId)
                }
                val adminAssignedHex = entry.adminUsernameColor.trim().uppercase()
                val disguiseHex = if (entry.isAdminIdentityDisguised()) {
                    entry.customNameColorHex.trim().uppercase()
                } else {
                    ""
                }
                val resolvedHex = adminAssignedHex.ifBlank { disguiseHex }
                if (resolvedHex.isNotBlank()) {
                    nextCustomColors[entry.userId] = resolvedHex
                }
            }
        }
        staffRoles.forEach { role ->
            val uid = role.userId.trim()
            val roleTier = role.tierEnum()
            if (uid.isNotBlank() && roleTier != StaffTier.USER && uid !in nextDisguised) {
                nextTiers[uid] = roleTier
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

        proUserIdsMap.clear()
        nextProIds.forEach { proUserIdsMap[it] = true }
        if (_proUserIdsFlow.value != nextProIds) {
            _proUserIdsFlow.value = nextProIds.toSet()
        }

        vipBadgeUserIdsMap.clear()
        nextVipIds.forEach { vipBadgeUserIdsMap[it] = true }
        if (_vipBadgeUserIdsFlow.value != nextVipIds) {
            _vipBadgeUserIdsFlow.value = nextVipIds.toSet()
        }

        customNameColorsMap.clear()
        customNameColorsMap.putAll(nextCustomColors)
        if (_customNameColorsFlow.value != nextCustomColors) {
            _customNameColorsFlow.value = nextCustomColors.toMap()
        }
    }

    fun updateVisualIdentity(
        proUserIds: Set<String>,
        vipBadgeUserIds: Set<String>,
        customNameColors: Map<String, String>
    ) {
        proUserIdsMap.clear()
        proUserIds.forEach { uid -> if (uid.isNotBlank()) proUserIdsMap[uid] = true }
        val nextPro = proUserIdsMap.keys.toSet()
        if (_proUserIdsFlow.value != nextPro) {
            _proUserIdsFlow.value = nextPro
        }

        vipBadgeUserIdsMap.clear()
        vipBadgeUserIds.forEach { uid -> if (uid.isNotBlank()) vipBadgeUserIdsMap[uid] = true }
        val nextVip = vipBadgeUserIdsMap.keys.toSet()
        if (_vipBadgeUserIdsFlow.value != nextVip) {
            _vipBadgeUserIdsFlow.value = nextVip
        }

        customNameColorsMap.clear()
        customNameColors.forEach { (uid, hex) ->
            if (uid.isNotBlank() && hex.isNotBlank()) {
                customNameColorsMap[uid] = hex
            }
        }
        val nextColors = customNameColorsMap.toMap()
        if (_customNameColorsFlow.value != nextColors) {
            _customNameColorsFlow.value = nextColors
        }
    }

    fun mergeDirectoryEntries(entries: Collection<DirectoryEntry>) {
        if (entries.isEmpty()) return
        val nowMs = System.currentTimeMillis()
        var namesChanged = false
        var disguisedChanged = false
        var tiersChanged = false
        var proChanged = false
        var vipChanged = false
        var colorsChanged = false

        entries.forEach { entry ->
            val uid = entry.userId.trim()
            if (uid.isBlank()) return@forEach

            val name = entry.effectiveDisplayName().trim()
            if (name.isNotBlank() && map.put(uid, name) != name) {
                namesChanged = true
            }

            if (entry.isAdminIdentityDisguised()) {
                if (disguisedAdminIdsMap.put(uid, true) != true) disguisedChanged = true
            } else {
                if (disguisedAdminIdsMap.remove(uid) != null) disguisedChanged = true
            }

            val tier = entry.tierEnum()
            if (effectiveTierMap.put(uid, tier) != tier) {
                tiersChanged = true
            }

            if (entry.isProActive(nowMs)) {
                if (proUserIdsMap.put(uid, true) != true) proChanged = true
            } else {
                if (proUserIdsMap.remove(uid) != null) proChanged = true
            }

            if (entry.hasVipProfileBadge(nowMs)) {
                if (vipBadgeUserIdsMap.put(uid, true) != true) vipChanged = true
            } else {
                if (vipBadgeUserIdsMap.remove(uid) != null) vipChanged = true
            }

            val adminAssignedHex = entry.adminUsernameColor.trim().uppercase()
            val disguiseHex = if (entry.isAdminIdentityDisguised()) {
                entry.customNameColorHex.trim().uppercase()
            } else {
                ""
            }
            val resolvedHex = adminAssignedHex.ifBlank { disguiseHex }
            if (resolvedHex.isNotBlank()) {
                if (customNameColorsMap.put(uid, resolvedHex) != resolvedHex) colorsChanged = true
            } else {
                if (customNameColorsMap.remove(uid) != null) colorsChanged = true
            }
        }

        if (namesChanged) _namesFlow.value = map.toMap()
        if (disguisedChanged) _disguisedAdminIdsFlow.value = disguisedAdminIdsMap.keys.toSet()
        if (tiersChanged) _effectiveTiersFlow.value = effectiveTierMap.toMap()
        if (proChanged) _proUserIdsFlow.value = proUserIdsMap.keys.toSet()
        if (vipChanged) _vipBadgeUserIdsFlow.value = vipBadgeUserIdsMap.keys.toSet()
        if (colorsChanged) _customNameColorsFlow.value = customNameColorsMap.toMap()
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

    fun setAdminUsernameColor(userId: String, colorHex: String) {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return
        val normalizedHex = colorHex.trim().uppercase()
        val changed = if (normalizedHex.isBlank()) {
            customNameColorsMap.remove(cleanUid) != null
        } else {
            customNameColorsMap.put(cleanUid, normalizedHex) != normalizedHex
        }
        if (changed) {
            _customNameColorsFlow.value = customNameColorsMap.toMap()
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
        val live = effectiveTierMap[userId]
        return when {
            live != null && live != StaffTier.USER -> live
            fallback != StaffTier.USER -> fallback
            else -> live ?: StaffTier.USER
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
        disguisedAdminIdsMap.clear()
        effectiveTierMap.clear()
        proUserIdsMap.clear()
        vipBadgeUserIdsMap.clear()
        customNameColorsMap.clear()
        _namesFlow.value = emptyMap()
        _disguisedAdminIdsFlow.value = emptySet()
        _effectiveTiersFlow.value = emptyMap()
        _proUserIdsFlow.value = emptySet()
        _vipBadgeUserIdsFlow.value = emptySet()
        _customNameColorsFlow.value = emptyMap()
    }
}
