package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.util.Base64
import com.example.data.DirectThread
import com.example.data.DirectoryEntry
import com.example.data.PresenceStatus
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
    val lastUpdatedMs: Long = System.currentTimeMillis()
)

enum class VoxWidgetModeState {
    IDLE,
    CONNECTING_LIVE,
    LIVE_TRANSMITTING,
    RECORDING_VOICE_NOTE,
    SENDING_VOICE_NOTE,
    SENT_CONFIRMATION,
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
 * for independent VOX 2x1 PTT Home-Screen widgets.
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
                // Prune older cached versions for this user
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
     * Computes whether the recipient (or group channel) has Always PTT enabled for instant live PTT.
     */
    fun resolveRecipientAlwaysPtt(
        thread: DirectThread?,
        directoryEntry: DirectoryEntry?,
        myUserId: String,
        targetUserId: String
    ): Boolean {
        val cleanTarget = targetUserId.trim()
        if (thread != null) {
            if (thread.isGroupConversation()) {
                val otherAlways = thread.alwaysPttUserIds.any { it.isNotBlank() && it != myUserId }
                val otherLive = thread.pttEnabledUserIds.any {
                    it.isNotBlank() && it != myUserId && it !in thread.pttDndUserIds
                }
                return otherAlways || otherLive
            } else {
                val peerUid = cleanTarget.ifBlank { thread.otherUserId(myUserId) }
                if (peerUid.isNotBlank()) {
                    if (peerUid in thread.pttDndUserIds) return false
                    if (peerUid in thread.alwaysPttUserIds) return true
                    if (peerUid in thread.pttEnabledUserIds) return true
                    // Fallback to userDirectory alwaysPttEnabled flag when thread-level list is not populated yet
                    if (thread.alwaysPttUserIds.isEmpty() && directoryEntry?.alwaysPttEnabled == true) {
                        return true
                    }
                    return false
                }
            }
        }
        return directoryEntry?.alwaysPttEnabled == true && directoryEntry.doNotDisturb != true
    }

    /**
     * Syncs all placed home-screen widgets against live Firestore [threads] and [directoryEntries].
     * Returns true if any widget's visible metadata (Always PTT, online status, display name, avatar)
     * changed and needs a RemoteViews redraw.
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
                targetUserId = peerUid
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
            val resolvedAlwaysPtt = if (cfg.isGroup) {
                thread.alwaysPttUserIds.any { it.isNotBlank() && it != myUserId } ||
                    thread.pttEnabledUserIds.any { it.isNotBlank() && it != myUserId && it !in thread.pttDndUserIds }
            } else if (peerUid.isNotBlank()) {
                when {
                    peerUid in thread.pttDndUserIds -> false
                    peerUid in thread.alwaysPttUserIds -> true
                    peerUid in thread.pttEnabledUserIds -> true
                    else -> false
                }
            } else {
                cfg.alwaysPttEnabled
            }
            if (resolvedAlwaysPtt != cfg.alwaysPttEnabled) {
                saveConfig(
                    context,
                    cfg.copy(
                        alwaysPttEnabled = resolvedAlwaysPtt,
                        lastUpdatedMs = nowMs
                    )
                )
                anyChanged = true
            }
        }
        return anyChanged
    }
}
