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
    private const val AVATAR_CACHE_DIR = "vox_widget_avatars"

    private val transientStates = ConcurrentHashMap<Int, VoxWidgetTransientState>()

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveConfig(context: Context, config: VoxPttWidgetConfig) {
        val json = JSONObject().apply {
            put("appWidgetId", config.appWidgetId)
            put("targetUserId", config.targetUserId)
            put("targetDisplayName", config.targetDisplayName)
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
                targetDisplayName = obj.optString("targetDisplayName", "").trim().ifBlank { "VOX Chat" },
                targetAvatarUrl = obj.optString("targetAvatarUrl", "").trim(),
                avatarColorHex = obj.optString("avatarColorHex", "#6D4AFF").trim().ifBlank { "#6D4AFF" },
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
     * Syncs all placed home-screen widgets against live Firestore [threads] and [directoryEntries].
     * Returns true if any widget's visible metadata changed and needs a RemoteViews redraw.
     */
    fun syncFromLiveData(
        context: Context,
        myUserId: String,
        threads: List<DirectThread>,
        directoryEntries: List<DirectoryEntry>
    ): Boolean {
        if (myUserId.isBlank()) return false
        val activeConfigs = getAllConfiguredWidgets(context)
        if (activeConfigs.isEmpty()) return false

        val threadsById = threads.associateBy { it.id }
        val directoryByUid = directoryEntries.associateBy { it.userId.ifBlank { it.id } }
        val nowMs = System.currentTimeMillis()
        var anyChanged = false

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
