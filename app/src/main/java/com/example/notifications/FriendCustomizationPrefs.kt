package com.example.notifications

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Distinct synthesized ringtone & alert chime presets assignable per friend so users can identify
 * who is calling, messaging, or keying up on Push-to-Talk without looking at their phone.
 * Zero extra permissions required.
 */
enum class FriendAlertSound(
    val id: String,
    val label: String,
    val subtitle: String
) {
    DEFAULT("default", "Default", "Standard device tone"),
    WARM_HEARTBEAT("warm_heartbeat", "Warm Chime", "Soft rising chord — great for partner"),
    PLAYFUL_MARIMBA("playful_marimba", "Playful Pop", "Upbeat 3-note chime — great for kids"),
    CRYSTAL_BELL("crystal_bell", "Crystal Bell", "Clear sparkling bell"),
    VIP_FANFARE("vip_fanfare", "VIP Fanfare", "Bright upbeat brassy motif"),
    RADIO_DOUBLE("radio_double", "Radio Double", "Crisp walkie-talkie double chirp"),
    NEON_PULSE("neon_pulse", "Neon Pulse", "Smooth synth shimmer sweep"),
    PRIORITY_TRIPLE("priority_triple", "Priority Triple", "Three quick attention chimes");

    companion object {
        fun fromId(raw: String?): FriendAlertSound =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: DEFAULT
    }
}

/**
 * Stores device-local custom nicknames, custom incoming call ringtones, and custom DM / PTT key-up
 * alert chimes per friend UID, with reactive StateFlows so every screen updates immediately.
 */
object FriendCustomizationPrefs {
    private const val PREFS_NAME = "vox_friend_customizations"
    private const val KEY_NICK_PREFIX = "nick_"
    private const val KEY_RING_PREFIX = "ring_"
    private const val KEY_ALERT_PREFIX = "alert_"

    private val _nicknames = MutableStateFlow<Map<String, String>>(emptyMap())
    val nicknames: StateFlow<Map<String, String>> = _nicknames.asStateFlow()

    private val _callRingtones = MutableStateFlow<Map<String, FriendAlertSound>>(emptyMap())
    val callRingtones: StateFlow<Map<String, FriendAlertSound>> = _callRingtones.asStateFlow()

    private val _alertChimes = MutableStateFlow<Map<String, FriendAlertSound>>(emptyMap())
    val alertChimes: StateFlow<Map<String, FriendAlertSound>> = _alertChimes.asStateFlow()

    @Volatile
    private var loaded = false

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val all = prefs(context).all
            val nicks = mutableMapOf<String, String>()
            val rings = mutableMapOf<String, FriendAlertSound>()
            val alerts = mutableMapOf<String, FriendAlertSound>()
            for ((k, v) in all) {
                val str = (v as? String)?.trim().orEmpty()
                if (str.isBlank()) continue
                when {
                    k.startsWith(KEY_NICK_PREFIX) -> {
                        val uid = k.removePrefix(KEY_NICK_PREFIX)
                        if (uid.isNotBlank()) nicks[uid] = str
                    }
                    k.startsWith(KEY_RING_PREFIX) -> {
                        val uid = k.removePrefix(KEY_RING_PREFIX)
                        val sound = FriendAlertSound.fromId(str)
                        if (uid.isNotBlank() && sound != FriendAlertSound.DEFAULT) rings[uid] = sound
                    }
                    k.startsWith(KEY_ALERT_PREFIX) -> {
                        val uid = k.removePrefix(KEY_ALERT_PREFIX)
                        val sound = FriendAlertSound.fromId(str)
                        if (uid.isNotBlank() && sound != FriendAlertSound.DEFAULT) alerts[uid] = sound
                    }
                }
            }
            _nicknames.value = nicks
            _callRingtones.value = rings
            _alertChimes.value = alerts
            loaded = true
        }
    }

    fun getNickname(context: Context, friendUserId: String): String {
        if (friendUserId.isBlank()) return ""
        ensureLoaded(context)
        return _nicknames.value[friendUserId].orEmpty()
    }

    fun resolveDisplayName(context: Context, friendUserId: String, fallbackName: String): String {
        if (friendUserId.isBlank()) return fallbackName
        val custom = getNickname(context, friendUserId)
        return custom.ifBlank { fallbackName }
    }

    fun resolveDisplayName(
        nicknamesMap: Map<String, String>,
        friendUserId: String,
        fallbackName: String
    ): String {
        if (friendUserId.isBlank()) return fallbackName
        return nicknamesMap[friendUserId]?.takeIf { it.isNotBlank() } ?: fallbackName
    }

    fun getCallRingtone(context: Context, friendUserId: String): FriendAlertSound {
        if (friendUserId.isBlank()) return FriendAlertSound.DEFAULT
        ensureLoaded(context)
        return _callRingtones.value[friendUserId] ?: FriendAlertSound.DEFAULT
    }

    fun getAlertChime(context: Context, friendUserId: String): FriendAlertSound {
        if (friendUserId.isBlank()) return FriendAlertSound.DEFAULT
        ensureLoaded(context)
        return _alertChimes.value[friendUserId] ?: FriendAlertSound.DEFAULT
    }

    fun hasAnyCustomization(context: Context, friendUserId: String): Boolean {
        if (friendUserId.isBlank()) return false
        ensureLoaded(context)
        return _nicknames.value.containsKey(friendUserId) ||
            _callRingtones.value.containsKey(friendUserId) ||
            _alertChimes.value.containsKey(friendUserId)
    }

    fun saveCustomization(
        context: Context,
        friendUserId: String,
        nickname: String,
        callRingtone: FriendAlertSound,
        alertChime: FriendAlertSound
    ) {
        if (friendUserId.isBlank()) return
        ensureLoaded(context)
        val cleanNick = nickname.trim().take(32)
        val editor = prefs(context).edit()

        val nextNicks = _nicknames.value.toMutableMap()
        if (cleanNick.isBlank()) {
            editor.remove("$KEY_NICK_PREFIX$friendUserId")
            nextNicks.remove(friendUserId)
        } else {
            editor.putString("$KEY_NICK_PREFIX$friendUserId", cleanNick)
            nextNicks[friendUserId] = cleanNick
        }

        val nextRings = _callRingtones.value.toMutableMap()
        if (callRingtone == FriendAlertSound.DEFAULT) {
            editor.remove("$KEY_RING_PREFIX$friendUserId")
            nextRings.remove(friendUserId)
        } else {
            editor.putString("$KEY_RING_PREFIX$friendUserId", callRingtone.id)
            nextRings[friendUserId] = callRingtone
        }

        val nextAlerts = _alertChimes.value.toMutableMap()
        if (alertChime == FriendAlertSound.DEFAULT) {
            editor.remove("$KEY_ALERT_PREFIX$friendUserId")
            nextAlerts.remove(friendUserId)
        } else {
            editor.putString("$KEY_ALERT_PREFIX$friendUserId", alertChime.id)
            nextAlerts[friendUserId] = alertChime
        }

        editor.apply()
        _nicknames.value = nextNicks
        _callRingtones.value = nextRings
        _alertChimes.value = nextAlerts
    }
}
