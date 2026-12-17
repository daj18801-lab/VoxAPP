package com.example.security

import android.content.Context
import android.provider.Settings
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lightweight, zero-permission helper that reads Android's app-scoped ANDROID_ID
 * for one-time referral trial anti-multi-account & anti-logout-abuse protection.
 */
object DeviceIdHelper {
    private const val PREFS_NAME = "vox_referral_device_prefs"
    private const val KEY_FALLBACK_DEVICE_ID = "fallback_referral_device_id"
    private const val KEY_PENDING_INVITE_CODE = "pending_invite_referral_code"
    private const val KNOWN_EMULATOR_BUG_ID = "9774d56d682e549c"

    @Volatile
    private var cachedDeviceId: String? = null

    private val _pendingInviteCodeFlow = MutableStateFlow<String?>(null)
    val pendingInviteCodeFlow: StateFlow<String?> = _pendingInviteCodeFlow.asStateFlow()

    /**
     * Returns a Firestore-document-ID-safe device identifier derived from
     * [Settings.Secure.ANDROID_ID] (falling back to a persisted per-install UUID
     * only if ANDROID_ID is unavailable or blank).
     */
    fun getDeviceId(context: Context): String {
        cachedDeviceId?.let { return it }
        val appContext = context.applicationContext
        val rawAndroidId = runCatching {
            Settings.Secure.getString(appContext.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull()?.trim().orEmpty()

        val sanitized = rawAndroidId
            .replace(Regex("[^A-Za-z0-9_\\-]"), "")
            .take(128)

        val resolved = if (sanitized.length >= 4 && !sanitized.equals(KNOWN_EMULATOR_BUG_ID, ignoreCase = true)) {
            sanitized
        } else {
            val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.getString(KEY_FALLBACK_DEVICE_ID, null)
                ?.trim()
                ?.takeIf { it.length >= 4 }
                ?: UUID.randomUUID().toString().replace("-", "").take(32).also { generated ->
                    prefs.edit().putString(KEY_FALLBACK_DEVICE_ID, generated).apply()
                }
        }
        cachedDeviceId = resolved
        return resolved
    }

    fun savePendingInviteCode(context: Context, code: String) {
        val clean = code.trim().uppercase(java.util.Locale.US)
        if (!Regex("^[A-Z0-9\\-]{4,24}$").matches(clean)) return
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PENDING_INVITE_CODE, clean)
            .apply()
        _pendingInviteCodeFlow.value = clean
    }

    fun getPendingInviteCode(context: Context): String? {
        val stored = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PENDING_INVITE_CODE, null)
            ?.trim()
            ?.takeIf { it.length >= 4 }
        if (_pendingInviteCodeFlow.value != stored) {
            _pendingInviteCodeFlow.value = stored
        }
        return stored
    }

    fun clearPendingInviteCode(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_PENDING_INVITE_CODE)
            .apply()
        _pendingInviteCodeFlow.value = null
    }
}
