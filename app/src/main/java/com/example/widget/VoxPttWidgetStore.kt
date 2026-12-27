package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.util.Base64
import com.example.data.DirectThread
import com.example.data.DirectoryEntry
import com.example.data.LiveDisplayNameRegistry
import com.example.data.PresenceStatus
import com.example.data.StaffTier
import com.example.notifications.DirectMessageNotificationPrefs
import com.example.notifications.FriendCustomizationPrefs
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Persisted configuration for one independent VOX Home-Screen PTT Widget instance.
 */
data class VoxPttWidgetConfig(
    val appWidgetId: Int,
    val targetUserId: String,
    val targetDisplayName: String,
    val targetHandle: String = "",
    val targetAvatarUrl: String,
    val avatarColorHex: String,
    val threadId: String,
    val isGroup: Boolean = false,
    val alwaysPttEnabled: Boolean = false,
    val isOnline: Boolean = false,
    val targetStaffTier: String = StaffTier.USER.name,
    val recentMessagePreview: String = "",
    val lastUpdatedMs: Long = System.currentTimeMillis()
) {
    fun staffTierEnum(): StaffTier = if (isGroup) StaffTier.USER else StaffTier.fromRaw(targetStaffTier)
}

/**
 * Cached snapshot of an online friend rendered in the widget's Online Friends strip.
 */
data class VoxWidgetOnlineFriend(
    val userId: String,
    val displayName: String,
    val handle: String,
    val avatarUrl: String,
    val avatarColorHex: String,
    val threadId: String,
    val isOnline: Boolean = true,
    val alwaysPttEnabled: Boolean = false,
    val staffTier: String = StaffTier.USER.name,
    val recentMessagePreview: String = ""
) {
    fun staffTierEnum(): StaffTier = StaffTier.fromRaw(staffTier)
}

enum class VoxWidgetModeState {
    IDLE,
    CONNECTING_LIVE,
    LIVE_TRANSMITTING,
    RECORDING_VOICE_NOTE,
    SENDING_VOICE_NOTE,
    SENT_CONFIRMATION,
    INVITING_LIVE_PTT,
    LIVE_PTT_CONNECTED,
    LIVE_PTT_DECLINED,
    ERROR
}

data class VoxWidgetTransientState(
    val mode: VoxWidgetModeState = VoxWidgetModeState.IDLE,
    val elapsedSec: Int = 0,
    val message: String = "",
    val updatedAtMs: Long = System.currentTimeMillis()
)

/**
 * SharedPreferences-backed per-widget configuration store and fast runtime state registry
 * for independent VOX Home-Screen PTT Widgets.
 */
object VoxPttWidgetStore {
    private const val PREFS_NAME = "vox_ptt_widget_configs_v2"
    private const val KEY_CONFIG_PREFIX = "widget_cfg_"
    private const val KEY_ONLINE_FRIENDS = "widget_online_friends_v1"
    private const val KEY_ONLINE_FRIENDS_SYNCED_MS = "widget_online_friends_synced_ms"
    private const val AVATAR_CACHE_DIR = "vox_widget_avatars"
    const val MAX_ONLINE_FRIENDS_CACHED = 8
    const val MAX_ONLINE_FRIENDS_VISIBLE = 5

    private val transientStates = ConcurrentHashMap<Int, VoxWidgetTransientState>()

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveConfig(context: Context, config: VoxPttWidgetConfig) {
        val json = JSONObject().apply {
            put("appWidgetId", config.appWidgetId)
            put("targetUserId", config.targetUserId)
            put("targetDisplayName", config.targetDisplayName)
            put("targetHandle", config.targetHandle)
            put("targetAvatarUrl", config.targetAvatarUrl)
            put("avatarColorHex", config.avatarColorHex)
            put("threadId", config.threadId)
            put("isGroup", config.isGroup)
            put("alwaysPttEnabled", config.alwaysPttEnabled)
            put("isOnline", config.isOnline)
            put("targetStaffTier", config.targetStaffTier)
            put("recentMessagePreview", config.recentMessagePreview)
            put("lastUpdatedMs", config.lastUpdatedMs)
        }
        prefs(context).edit()
            .putString("$KEY_CONFIG_PREFIX${config.appWidgetId}", json.toString())
            .apply()
    }

    fun getConfig(context: Context, appWidgetId: Int): VoxPttWidgetConfig? {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return null
        val raw = prefs(context).getString("$KEY_CONFIG_PREFIX$appWidgetId", null) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            val threadId = obj.optString("threadId", "").trim()
            if (threadId.isBlank()) return null
            VoxPttWidgetConfig(
                appWidgetId = appWidgetId,
                targetUserId = obj.optString("targetUserId", "").trim(),
                targetDisplayName = obj.optString("targetDisplayName", "").trim().ifBlank { "Derek" },
                targetHandle = obj.optString("targetHandle", "").trim(),
                targetAvatarUrl = obj.optString("targetAvatarUrl", "").trim(),
                avatarColorHex = obj.optString("avatarColorHex", "#1E3A5F").trim().ifBlank { "#1E3A5F" },
                threadId = threadId,
                isGroup = obj.optBoolean("isGroup", false),
                alwaysPttEnabled = obj.optBoolean("alwaysPttEnabled", false),
                isOnline = obj.optBoolean("isOnline", false),
                targetStaffTier = obj.optString("targetStaffTier", StaffTier.USER.name).trim().ifBlank { StaffTier.USER.name },
                recentMessagePreview = obj.optString("recentMessagePreview", "").trim(),
                lastUpdatedMs = obj.optLong("lastUpdatedMs", 0L)
            )
        }.getOrNull()
    }

    fun saveOnlineFriends(context: Context, friends: List<VoxWidgetOnlineFriend>, syncedAtMs: Long = System.currentTimeMillis()) {
        val arr = JSONArray()
        friends.take(MAX_ONLINE_FRIENDS_CACHED).forEach { f ->
            arr.put(
                JSONObject().apply {
                    put("userId", f.userId)
                    put("displayName", f.displayName)
                    put("handle", f.handle)
                    put("avatarUrl", f.avatarUrl)
                    put("avatarColorHex", f.avatarColorHex)
                    put("threadId", f.threadId)
                    put("isOnline", f.isOnline)
                    put("alwaysPttEnabled", f.alwaysPttEnabled)
                    put("staffTier", f.staffTier)
                    put("recentMessagePreview", f.recentMessagePreview)
                }
            )
        }
        prefs(context).edit()
            .putString(KEY_ONLINE_FRIENDS, arr.toString())
            .putLong(KEY_ONLINE_FRIENDS_SYNCED_MS, syncedAtMs)
            .apply()
    }

    fun getOnlineFriends(context: Context): List<VoxWidgetOnlineFriend> {
        val raw = prefs(context).getString(KEY_ONLINE_FRIENDS, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val uid = obj.optString("userId", "").trim()
                    if (uid.isBlank()) continue
                    add(
                        VoxWidgetOnlineFriend(
                            userId = uid,
                            displayName = obj.optString("displayName", "").trim().ifBlank { "Friend" },
                            handle = obj.optString("handle", "").trim(),
                            avatarUrl = obj.optString("avatarUrl", "").trim(),
                            avatarColorHex = obj.optString("avatarColorHex", "#1E3A5F").trim().ifBlank { "#1E3A5F" },
                            threadId = obj.optString("threadId", "").trim(),
                            isOnline = obj.optBoolean("isOnline", true),
                            alwaysPttEnabled = obj.optBoolean("alwaysPttEnabled", false),
                            staffTier = obj.optString("staffTier", StaffTier.USER.name).trim().ifBlank { StaffTier.USER.name },
                            recentMessagePreview = obj.optString("recentMessagePreview", "").trim()
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun getOnlineFriendsSyncedAtMs(context: Context): Long =
        prefs(context).getLong(KEY_ONLINE_FRIENDS_SYNCED_MS, 0L)

    fun switchWidgetToFriend(
        context: Context,
        appWidgetId: Int,
        friend: VoxWidgetOnlineFriend,
        resolvedThreadId: String = friend.threadId
    ): VoxPttWidgetConfig {
        val existing = getConfig(context, appWidgetId)
        val updated = VoxPttWidgetConfig(
            appWidgetId = appWidgetId,
            targetUserId = friend.userId,
            targetDisplayName = friend.displayName,
            targetHandle = friend.handle,
            targetAvatarUrl = friend.avatarUrl,
            avatarColorHex = friend.avatarColorHex,
            threadId = resolvedThreadId.ifBlank { existing?.threadId.orEmpty() },
            isGroup = false,
            alwaysPttEnabled = friend.alwaysPttEnabled,
            isOnline = friend.isOnline,
            targetStaffTier = friend.staffTier,
            recentMessagePreview = friend.recentMessagePreview,
            lastUpdatedMs = System.currentTimeMillis()
        )
        saveConfig(context, updated)
        return updated
    }

    fun deleteConfigs(context: Context, appWidgetIds: IntArray) {
        if (appWidgetIds.isEmpty()) return
        val editor = prefs(context).edit()
        appWidgetIds.forEach { id ->
            editor.remove("$KEY_CONFIG_PREFIX$id")
            transientStates.remove(id)
        }
        editor.apply()
    }

    fun getAllActiveWidgetIds(context: Context): IntArray {
        return runCatching {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            manager.getAppWidgetIds(ComponentName(appContext, VoxPttWidgetProvider::class.java))
        }.getOrDefault(IntArray(0))
    }

    fun getAllConfiguredWidgets(context: Context): List<VoxPttWidgetConfig> {
        val activeIds = getAllActiveWidgetIds(context)
        if (activeIds.isEmpty()) return emptyList()
        return activeIds.toList().mapNotNull { getConfig(context, it) }
    }

    fun findWidgetIdsForThread(context: Context, threadId: String): List<Int> {
        val cleanId = threadId.trim()
        if (cleanId.isBlank()) return emptyList()
        return getAllConfiguredWidgets(context)
            .filter { it.threadId == cleanId }
            .map { it.appWidgetId }
    }

    fun getTransientState(appWidgetId: Int): VoxWidgetTransientState =
        transientStates[appWidgetId] ?: VoxWidgetTransientState()

    fun setTransientState(appWidgetId: Int, state: VoxWidgetTransientState) {
        if (state.mode == VoxWidgetModeState.IDLE) {
            transientStates.remove(appWidgetId)
        } else {
            transientStates[appWidgetId] = state
        }
    }

    fun clearTransientStateForThread(threadId: String, modeFilter: VoxWidgetModeState? = null) {
        if (threadId.isBlank()) return
        transientStates.entries.removeIf { (_, st) ->
            modeFilter == null || st.mode == modeFilter
        }
    }

    fun findActiveRecordingWidgetId(): Int? =
        transientStates.entries.firstOrNull {
            it.value.mode == VoxWidgetModeState.RECORDING_VOICE_NOTE
        }?.key

    fun findActiveLiveWidgetId(): Int? =
        transientStates.entries.firstOrNull {
            it.value.mode == VoxWidgetModeState.LIVE_TRANSMITTING ||
                it.value.mode == VoxWidgetModeState.CONNECTING_LIVE
        }?.key

    /**
     * Caches a contact's Base64 profile photo to a compact local file in cacheDir so SharedPreferences
     * stays tiny and widget renders remain instantaneous. Returns a `file://` path or empty string.
     */
    fun cacheAvatarBase64IfPresent(context: Context, keyId: String, photoBase64: String): String {
        val cleanKey = keyId.trim().replace(Regex("[^A-Za-z0-9_-]"), "_")
        val cleanB64 = photoBase64.trim()
        if (cleanKey.isBlank() || cleanB64.isBlank()) return ""
        return runCatching {
            val dir = File(context.applicationContext.cacheDir, AVATAR_CACHE_DIR)
            if (!dir.exists()) dir.mkdirs()
            val hash = cleanB64.hashCode().toUInt().toString(16)
            val target = File(dir, "${cleanKey}_${hash}.img")
            if (!target.exists() || target.length() == 0L) {
                dir.listFiles()?.forEach { existing ->
                    if (existing.name.startsWith("${cleanKey}_") && existing.name != target.name) {
                        runCatching { existing.delete() }
                    }
                }
                val bytes = Base64.decode(cleanB64, Base64.DEFAULT)
                if (bytes.isNotEmpty()) {
                    target.writeBytes(bytes)
                }
            }
            if (target.exists() && target.length() > 0L) "file://${target.absolutePath}" else ""
        }.getOrDefault("")
    }

    /**
     * Formats the latest DM Vox preview line cleanly for the compact widget subtitle.
     */
    fun formatRecentMessagePreview(
        thread: DirectThread?,
        myUserId: String
    ): String {
        val raw = thread?.lastMessageText?.trim().orEmpty()
        if (raw.isBlank()) return ""
        val cleaned = raw.replace('\n', ' ').replace(Regex("\\s+"), " ").trim()
        val voiceMatch = Regex("Voice note\\s*\\([^)]+\\)", RegexOption.IGNORE_CASE).find(cleaned)
        if (voiceMatch != null) {
            return voiceMatch.value.replaceFirstChar { it.uppercase() }
        }
        val senderId = thread?.lastMessageSenderId?.trim().orEmpty()
        val withPrefix = when {
            senderId.isNotBlank() && senderId == myUserId -> "You: $cleaned"
            thread?.isGroupConversation() == true && !thread.lastSenderName.isNullOrBlank() ->
                "${thread.lastSenderName.trim()}: $cleaned"
            else -> cleaned
        }
        return withPrefix.take(72)
    }

    /**
     * Formats a handle cleanly without leading `@` characters.
     */
    fun sanitizeHandle(rawHandle: String, fallbackName: String): String {
        val cleaned = rawHandle.trim().trimStart('@').replace(Regex("\\s+"), "")
        if (cleaned.isNotBlank()) return cleaned.take(24)
        return fallbackName.trim().trimStart('@').take(24)
    }

    /**
     * Computes whether Always PTT is enabled/selected for the target recipient or chat.
     * - For Group DMs: strictly evaluates the current user's effective Always PTT state:
     *   `groupAlwaysPttEnabled && !memberSelfDisabledAlwaysPtt`.
     * - For 1-on-1 DMs: returns true ONLY when Always PTT is active for the recipient/chat and peer is not on DND.
     * - Returns false otherwise so tapping the Smart PTT button routes directly to Voice Note recording/sending.
     */
    fun resolveRecipientAlwaysPtt(
        thread: DirectThread?,
        directoryEntry: DirectoryEntry?,
        myUserId: String,
        targetUserId: String,
        context: Context? = null,
        isGroupFallback: Boolean = false,
        threadIdFallback: String = ""
    ): Boolean {
        val cleanTarget = targetUserId.trim()
        val localAlwaysIds = if (context != null && myUserId.isNotBlank()) {
            runCatching {
                DirectMessageNotificationPrefs.getAlwaysPttThreadIds(context.applicationContext, myUserId)
            }.getOrDefault(emptySet())
        } else {
            emptySet()
        }
        if (thread != null) {
            if (thread.isGroupConversation()) {
                // Effective Group DM Always PTT = groupAlwaysPttEnabled && !memberSelfDisabledAlwaysPtt
                return thread.isEffectiveGroupAlwaysPttFor(myUserId)
            } else {
                val isLocalAlwaysSelected = thread.id.isNotBlank() && thread.id in localAlwaysIds
                val peerUid = cleanTarget.ifBlank { thread.otherUserId(myUserId) }
                if (peerUid.isNotBlank()) {
                    if (peerUid in thread.pttDndUserIds) return false
                    if (peerUid in thread.alwaysPttUserIds) return true
                    if (myUserId.isNotBlank() && myUserId in thread.alwaysPttUserIds) return true
                    if (isLocalAlwaysSelected) return true
                    if (thread.alwaysPttUserIds.isEmpty() && directoryEntry?.alwaysPttEnabled == true) {
                        return true
                    }
                    return false
                }
            }
        }
        if (isGroupFallback) {
            return context != null &&
                myUserId.isNotBlank() &&
                threadIdFallback.isNotBlank() &&
                DirectMessageNotificationPrefs.isEffectiveGroupAlwaysPttLocal(
                    context.applicationContext,
                    myUserId,
                    threadIdFallback
                )
        }
        return directoryEntry?.alwaysPttEnabled == true && directoryEntry.doNotDisturb != true
    }

    /**
     * Syncs all placed home-screen widgets and the Online Friends strip against live Firestore
     * [threads], [directoryEntries], and optional [acceptedFriendIds].
     * Returns true if any widget's visible metadata or online friends strip changed.
     */
    fun syncFromLiveData(
        context: Context,
        myUserId: String,
        threads: List<DirectThread>,
        directoryEntries: List<DirectoryEntry>,
        acceptedFriendIds: Set<String> = emptySet()
    ): Boolean {
        if (myUserId.isBlank()) return false
        val activeConfigs = getAllConfiguredWidgets(context)
        if (activeConfigs.isEmpty()) return false

        val threadsById = threads.associateBy { it.id }
        val oneToOneThreadByPeer = HashMap<String, DirectThread>()
        threads.forEach { t ->
            if (!t.isGroupConversation() && !t.voxOfficial && !t.hasAnyBlock() && !t.isUserKicked(myUserId)) {
                val peer = t.otherUserId(myUserId)
                if (peer.isNotBlank()) {
                    val prev = oneToOneThreadByPeer[peer]
                    val prevMs = prev?.updatedAt?.toDate()?.time ?: 0L
                    val curMs = t.updatedAt?.toDate()?.time ?: 0L
                    if (prev == null || curMs >= prevMs) {
                        oneToOneThreadByPeer[peer] = t
                    }
                }
            }
        }
        val directoryByUid = directoryEntries.associateBy { it.userId.ifBlank { it.id } }
        val nowMs = System.currentTimeMillis()
        var anyChanged = false

        // Sync Online Friends strip (prefer accepted friends; fallback to 1:1 DM peers if friendships not yet loaded)
        val candidateFriendUids = when {
            acceptedFriendIds.isNotEmpty() -> acceptedFriendIds
            else -> oneToOneThreadByPeer.keys
        }.filter { it.isNotBlank() && it != myUserId }

        val updatedOnlineFriends = candidateFriendUids.mapNotNull { peerUid ->
            val dir = directoryByUid[peerUid] ?: return@mapNotNull null
            if (dir.isBannedOrDeleted()) return@mapNotNull null
            val isOnline = dir.displayedStatusFor(viewerIsStaff = false, nowMillis = nowMs) == PresenceStatus.ONLINE
            if (!isOnline) return@mapNotNull null
            val thread = oneToOneThreadByPeer[peerUid]
            val baseName = dir.effectiveDisplayName().takeIf { it.isNotBlank() }
                ?: thread?.otherName(myUserId)?.takeIf { it.isNotBlank() }
                ?: "Friend"
            val displayName = FriendCustomizationPrefs.resolveDisplayName(context, peerUid, baseName)
            val handle = sanitizeHandle(dir.effectiveHandle(), displayName)
            val photoB64 = dir.effectivePhotoBase64()
            val avatarUrl = if (photoB64.isNotBlank()) {
                cacheAvatarBase64IfPresent(context, peerUid, photoB64)
            } else ""
            val colorHex = dir.avatarColorHex.takeIf { it.startsWith("#") }
                ?: thread?.otherColorHex(myUserId)?.takeIf { it.startsWith("#") }
                ?: "#1E3A5F"
            val baseTier = dir.tierEnum()
            val resolvedTier = LiveDisplayNameRegistry.resolveTier(peerUid, baseTier).name
            val alwaysPtt = resolveRecipientAlwaysPtt(
                thread = thread,
                directoryEntry = dir,
                myUserId = myUserId,
                targetUserId = peerUid,
                context = context
            )
            VoxWidgetOnlineFriend(
                userId = peerUid,
                displayName = displayName,
                handle = handle,
                avatarUrl = avatarUrl,
                avatarColorHex = colorHex,
                threadId = thread?.id.orEmpty(),
                isOnline = true,
                alwaysPttEnabled = alwaysPtt,
                staffTier = resolvedTier,
                recentMessagePreview = formatRecentMessagePreview(thread, myUserId)
            )
        }.sortedWith(
            compareByDescending<VoxWidgetOnlineFriend> { f ->
                activeConfigs.any { it.targetUserId == f.userId }
            }
                .thenByDescending { it.alwaysPttEnabled }
                .thenByDescending { f -> oneToOneThreadByPeer[f.userId]?.updatedAt?.toDate()?.time ?: 0L }
                .thenBy { it.handle.lowercase() }
        ).take(MAX_ONLINE_FRIENDS_CACHED)

        val previousOnlineFriends = getOnlineFriends(context)
        if (updatedOnlineFriends != previousOnlineFriends) {
            saveOnlineFriends(context, updatedOnlineFriends, nowMs)
            anyChanged = true
        }

        activeConfigs.forEach { cfg ->
            val thread = threadsById[cfg.threadId]
            val peerUid = if (cfg.isGroup) "" else cfg.targetUserId.ifBlank {
                thread?.otherUserId(myUserId).orEmpty()
            }
            val dirEntry = if (peerUid.isNotBlank()) directoryByUid[peerUid] else null

            val resolvedAlwaysPtt = resolveRecipientAlwaysPtt(
                thread = thread,
                directoryEntry = dirEntry,
                myUserId = myUserId,
                targetUserId = peerUid,
                context = context,
                isGroupFallback = cfg.isGroup,
                threadIdFallback = cfg.threadId
            )

            val resolvedOnline = if (cfg.isGroup && thread != null) {
                thread.participantIds.any { pid ->
                    pid.isNotBlank() && pid != myUserId &&
                        directoryByUid[pid]?.displayedStatusFor(viewerIsStaff = false, nowMillis = nowMs) == PresenceStatus.ONLINE
                }
            } else if (dirEntry != null) {
                dirEntry.displayedStatusFor(viewerIsStaff = false, nowMillis = nowMs) == PresenceStatus.ONLINE
            } else {
                cfg.isOnline
            }

            val resolvedName = when {
                cfg.isGroup && thread != null -> thread.displayTitle(myUserId).ifBlank { cfg.targetDisplayName }
                peerUid.isNotBlank() -> {
                    val base = dirEntry?.effectiveDisplayName()?.takeIf { it.isNotBlank() }
                        ?: thread?.otherName(myUserId)?.takeIf { it.isNotBlank() }
                        ?: cfg.targetDisplayName
                    FriendCustomizationPrefs.resolveDisplayName(context, peerUid, base)
                }
                else -> cfg.targetDisplayName
            }

            val resolvedHandle = when {
                cfg.isGroup -> ""
                dirEntry != null -> sanitizeHandle(dirEntry.effectiveHandle(), resolvedName)
                cfg.targetHandle.isNotBlank() -> cfg.targetHandle
                else -> sanitizeHandle("", resolvedName)
            }

            val resolvedStaffTier = if (cfg.isGroup || peerUid.isBlank()) {
                StaffTier.USER.name
            } else {
                val baseTier = dirEntry?.tierEnum()
                    ?: thread?.otherTier(myUserId)
                    ?: cfg.staffTierEnum()
                LiveDisplayNameRegistry.resolveTier(peerUid, baseTier).name
            }

            val resolvedPreview = if (thread != null) {
                formatRecentMessagePreview(thread, myUserId)
            } else {
                cfg.recentMessagePreview
            }

            val resolvedColorHex = dirEntry?.avatarColorHex?.takeIf { it.startsWith("#") }
                ?: thread?.otherColorHex(myUserId)?.takeIf { !cfg.isGroup && it.startsWith("#") }
                ?: cfg.avatarColorHex

            val resolvedAvatarUrl = if (!cfg.isGroup && dirEntry != null) {
                val photoB64 = dirEntry.effectivePhotoBase64()
                if (photoB64.isNotBlank()) {
                    cacheAvatarBase64IfPresent(context, peerUid, photoB64)
                } else {
                    ""
                }
            } else {
                cfg.targetAvatarUrl
            }

            if (resolvedAlwaysPtt != cfg.alwaysPttEnabled ||
                resolvedOnline != cfg.isOnline ||
                resolvedName != cfg.targetDisplayName ||
                resolvedHandle != cfg.targetHandle ||
                resolvedStaffTier != cfg.targetStaffTier ||
                resolvedPreview != cfg.recentMessagePreview ||
                resolvedColorHex != cfg.avatarColorHex ||
                resolvedAvatarUrl != cfg.targetAvatarUrl
            ) {
                saveConfig(
                    context,
                    cfg.copy(
                        targetUserId = peerUid,
                        targetDisplayName = resolvedName,
                        targetHandle = resolvedHandle,
                        targetAvatarUrl = resolvedAvatarUrl,
                        avatarColorHex = resolvedColorHex,
                        alwaysPttEnabled = resolvedAlwaysPtt,
                        isOnline = resolvedOnline,
                        targetStaffTier = resolvedStaffTier,
                        recentMessagePreview = resolvedPreview,
                        lastUpdatedMs = nowMs
                    )
                )
                anyChanged = true
            }
        }
        return anyChanged
    }

    /**
     * Lightweight background sync called from DirectMessageNotificationMonitor when threads update.
     */
    fun syncFromDirectThreadsOnly(
        context: Context,
        myUserId: String,
        threads: List<DirectThread>
    ): Boolean {
        if (myUserId.isBlank() || threads.isEmpty()) return false
        val activeConfigs = getAllConfiguredWidgets(context)
        if (activeConfigs.isEmpty()) return false

        val threadsById = threads.associateBy { it.id }
        val nowMs = System.currentTimeMillis()
        var anyChanged = false

        activeConfigs.forEach { cfg ->
            val thread = threadsById[cfg.threadId] ?: return@forEach
            val peerUid = if (cfg.isGroup) "" else cfg.targetUserId.ifBlank { thread.otherUserId(myUserId) }
            val resolvedAlwaysPtt = resolveRecipientAlwaysPtt(
                thread = thread,
                directoryEntry = null,
                myUserId = myUserId,
                targetUserId = peerUid,
                context = context
            )
            val resolvedPreview = formatRecentMessagePreview(thread, myUserId)
            val resolvedStaffTier = if (cfg.isGroup || peerUid.isBlank()) {
                StaffTier.USER.name
            } else {
                LiveDisplayNameRegistry.resolveTier(peerUid, thread.otherTier(myUserId)).name
            }
            if (resolvedAlwaysPtt != cfg.alwaysPttEnabled ||
                resolvedPreview != cfg.recentMessagePreview ||
                resolvedStaffTier != cfg.targetStaffTier
            ) {
                saveConfig(
                    context,
                    cfg.copy(
                        alwaysPttEnabled = resolvedAlwaysPtt,
                        targetStaffTier = resolvedStaffTier,
                        recentMessagePreview = resolvedPreview,
                        lastUpdatedMs = nowMs
                    )
                )
                anyChanged = true
            }
        }
        return anyChanged
    }
}
