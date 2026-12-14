package com.example.auth

import android.content.Context
import android.content.SharedPreferences
import com.example.data.ProTier
import com.example.data.UsernamePolicy
import java.util.UUID

/**
 * Membership tier selectable inside a Tester Account session so testers can try out
 * Free, VOX Pro, and VIP Pro features and limits instantaneously.
 */
enum class TesterTier(
    val id: String,
    val label: String,
    val shortLabel: String,
    val proTier: ProTier,
    val tagline: String
) {
    FREE(
        id = "FREE",
        label = "Free User",
        shortLabel = "Free",
        proTier = ProTier.FREE,
        tagline = "Standard limits · 5s PTT · 15s voice notes · 1 Reel/day"
    ),
    VOX_PRO(
        id = "VOX_PRO",
        label = "VOX Pro",
        shortLabel = "VOX Pro",
        proTier = ProTier.PRO,
        tagline = "60s PTT & voice notes · Custom themes · Unlimited stories · 3 Reels/day"
    ),
    VIP_PRO(
        id = "VIP_PRO",
        label = "VIP Pro",
        shortLabel = "VIP Pro",
        proTier = ProTier.VIP_PRO,
        tagline = "All perks unlocked · App & lockscreen layouts · Name colors · 6 Reels/day"
    );

    companion object {
        fun fromId(raw: String?): TesterTier =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: FREE
    }
}

/**
 * Represents an active ephemeral Tester Account session.
 * All activity performed during this session lives in isolated sandbox storage and is
 * permanently deleted when the tester logs off (or when an Admin turns Tester Account off).
 */
data class TesterSession(
    val sessionId: String,
    val username: String,
    val tier: TesterTier = TesterTier.FREE,
    val startedAtMillis: Long = System.currentTimeMillis(),
    val active: Boolean = true
) {
    val handle: String
        get() = username
            .lowercase()
            .filter { it.isLetterOrDigit() }
            .ifBlank { "tester" }
            .take(12)
}

/**
 * Manages the Tester Account login lifecycle and guarantees complete local data cleanup
 * whenever a tester logs off or an Admin disables Tester Account access.
 */
object TesterSessionManager {
    private const val PREFS_NAME = "voxstage_tester_session_prefs"
    private const val LEGACY_TRIAL_PREFS_NAME = "voxstage_trial_session_prefs"
    private const val KEY_SESSION_ID = "tester_session_id"
    private const val KEY_USERNAME = "tester_username"
    private const val KEY_TIER = "tester_tier"
    private const val KEY_STARTED_AT = "tester_started_at_millis"
    private const val KEY_ACTIVE = "tester_active"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getActiveSession(context: Context): TesterSession? {
        val p = prefs(context)
        if (!p.getBoolean(KEY_ACTIVE, false)) return null
        val username = p.getString(KEY_USERNAME, null)?.trim().orEmpty()
        val sessionId = p.getString(KEY_SESSION_ID, null)?.trim().orEmpty()
        if (username.isBlank() || sessionId.isBlank()) return null
        return TesterSession(
            sessionId = sessionId,
            username = username,
            tier = TesterTier.fromId(p.getString(KEY_TIER, TesterTier.FREE.id)),
            startedAtMillis = p.getLong(KEY_STARTED_AT, System.currentTimeMillis()),
            active = true
        )
    }

    /**
     * Validates the tester's chosen username and starts a fresh ephemeral tester session.
     * Clears any stale prior tester or legacy trial preferences before starting.
     */
    fun startTesterSession(
        context: Context,
        rawUsername: String,
        initialTier: TesterTier = TesterTier.FREE,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<TesterSession> {
        val trimmed = rawUsername.trim()
        if (trimmed.length < 2) {
            return Result.failure(
                IllegalArgumentException("Enter a tester username (at least 2 characters).")
            )
        }
        val cleanName = trimmed
            .filter { UsernamePolicy.isAllowedStandardChar(it) || it == '_' || it == '-' }
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(20)
        if (cleanName.length < 2) {
            return Result.failure(
                IllegalArgumentException("Use letters, numbers, spaces, '-' or '_' (min 2 characters).")
            )
        }

        // Wipe any residual state before launching a brand-new sandbox session
        clearAllPreferencesOnly(context)

        val session = TesterSession(
            sessionId = "tester_${UUID.randomUUID().toString().take(12)}",
            username = cleanName,
            tier = initialTier,
            startedAtMillis = nowMillis,
            active = true
        )
        prefs(context).edit()
            .putString(KEY_SESSION_ID, session.sessionId)
            .putString(KEY_USERNAME, session.username)
            .putString(KEY_TIER, session.tier.id)
            .putLong(KEY_STARTED_AT, session.startedAtMillis)
            .putBoolean(KEY_ACTIVE, true)
            .apply()

        return Result.success(session)
    }

    fun updateTier(context: Context, tier: TesterTier): TesterSession? {
        val current = getActiveSession(context) ?: return null
        val updated = current.copy(tier = tier)
        prefs(context).edit()
            .putString(KEY_TIER, tier.id)
            .apply()
        return updated
    }

    /**
     * Logs off the active tester account and permanently deletes all tester session state,
     * sandboxed chats/posts/reels/rooms/settings, and any legacy trial preferences.
     */
    fun logOffAndDeleteAll(context: Context) {
        com.example.ui.screens.tester.TesterSandboxStore.wipeAll()
        clearAllPreferencesOnly(context)
    }

    private fun clearAllPreferencesOnly(context: Context) {
        runCatching {
            prefs(context).edit().clear().commit()
        }
        runCatching {
            context.applicationContext
                .getSharedPreferences(LEGACY_TRIAL_PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .commit()
        }
    }
}
