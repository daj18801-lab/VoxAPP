package com.example.security

import android.content.Context
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest
import java.util.UUID

/**
 * Play-policy-compliant device fingerprint and local device-ban cache.
 * Uses app-scoped ANDROID_ID (zero permissions) hashed with SHA-256 so the same
 * physical device maps to a consistent hash across different Google email accounts.
 */
object DeviceBanManager {
    private const val PREFS_NAME = "vox_device_ban_prefs"
    private const val KEY_FALLBACK_UUID = "fallback_device_uuid"
    private const val KEY_IS_BANNED = "is_device_banned"
    private const val KEY_BAN_REASON = "device_ban_reason"

    @Volatile
    private var cachedHash: String? = null

    fun getDeviceHash(context: Context): String {
        cachedHash?.let { return it }
        val appContext = context.applicationContext
        val androidId = runCatching {
            Settings.Secure.getString(appContext.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull()?.trim().orEmpty()

        val rawSeed = if (androidId.isNotBlank() && androidId != "9774d56d682e549c") {
            androidId
        } else {
            val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.getString(KEY_FALLBACK_UUID, null)?.takeIf { it.isNotBlank() }
                ?: UUID.randomUUID().toString().also { generated ->
                    prefs.edit().putString(KEY_FALLBACK_UUID, generated).apply()
                }
        }

        val digest = MessageDigest.getInstance("SHA-256")
            .digest("vox_device_v1:$rawSeed".toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        val result = "dev_${hex.take(48)}"
        cachedHash = result
        return result
    }

    fun isLocallyDeviceBanned(context: Context): Boolean {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_IS_BANNED, false)
    }

    fun getLocalDeviceBanReason(context: Context): String {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_BAN_REASON, "")
            .orEmpty()
    }

    fun markLocalDeviceBanned(context: Context, reason: String) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_IS_BANNED, true)
            .putString(KEY_BAN_REASON, reason.trim().take(240))
            .apply()
    }

    fun clearLocalDeviceBan(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_IS_BANNED, false)
            .remove(KEY_BAN_REASON)
            .apply()
    }
}

/**
 * Rolling 30-second message spam detector (> 20 messages in 30 seconds).
 * Triggers the 4-tier escalation:
 *  - 1st offense: Warning dialog
 *  - 2nd offense (in 24h): 1-hour suspension
 *  - 3rd offense (in 24h): 4-hour suspension + staff report
 *  - 4th+ offense (in 24h): 24-hour suspension + staff report for action
 */
object MessageSpamTracker {
    const val MAX_MESSAGES_IN_WINDOW = 20
    const val MESSAGE_WINDOW_MS = 30_000L
    const val ESCALATION_WINDOW_24H_MS = 24L * 60L * 60L * 1000L

    private val lock = Any()
    private val timestampsByUid = mutableMapOf<String, ArrayDeque<Long>>()

    private val _spamWarningDialogMessage = MutableStateFlow<String?>(null)
    val spamWarningDialogMessage: StateFlow<String?> = _spamWarningDialogMessage.asStateFlow()

    /**
     * Records a message send attempt. Returns true if the user just exceeded
     * 20 messages within 30 seconds (i.e. this is the 21st message in 30s).
     */
    fun checkAndRecordMessageAttempt(uid: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        synchronized(lock) {
            val deque = timestampsByUid.getOrPut(uid) { ArrayDeque() }
            val cutoff = nowMs - MESSAGE_WINDOW_MS
            while (deque.isNotEmpty() && deque.first() < cutoff) {
                deque.removeFirst()
            }
            if (deque.size >= MAX_MESSAGES_IN_WINDOW) {
                // Reset the 30s burst counter so a single violation is recorded cleanly;
                // a subsequent 20+ msg burst triggers the next strike.
                deque.clear()
                return true
            }
            deque.addLast(nowMs)
            return false
        }
    }

    fun postSpamWarning(message: String) {
        _spamWarningDialogMessage.value = message
    }

    fun dismissSpamWarning() {
        _spamWarningDialogMessage.value = null
    }
}

data class PriorityChirpWarningNotice(
    val title: String,
    val message: String,
    val cooldownUntilMillis: Long
)

data class PriorityChirpQuotaStatus(
    val sentInLastHour: Int,
    val maxPerHour: Int,
    val cooldownRemainingMs: Long,
    val nextSlotInMs: Long,
    val warningActive: Boolean
) {
    val remainingInHour: Int
        get() = (maxPerHour - sentInLastHour).coerceAtLeast(0)
}

sealed class PriorityChirpAttemptResult {
    data class Allowed(val remainingInHourAfterSend: Int) : PriorityChirpAttemptResult()
    data class HourlyLimitReached(val retryAfterMs: Long, val message: String) : PriorityChirpAttemptResult()
    data class CooldownWarning(
        val cooldownUntilMillis: Long,
        val title: String,
        val message: String
    ) : PriorityChirpAttemptResult()
    data class Suspend15Minutes(
        val durationMs: Long,
        val reason: String
    ) : PriorityChirpAttemptResult()
}

/**
 * Enforces the Priority Chirp rate limit for users:
 *  - Maximum 3 Priority Chirps per rolling hour.
 *  - Rapid attempts after hitting the limit trigger a 2-minute cooldown and a warning dialog.
 *  - Continuing to attempt during the cooldown / after the warning triggers a 15-minute account suspension.
 */
object PriorityChirpRateLimiter {
    const val MAX_CHIRPS_PER_HOUR = 3
    const val HOUR_WINDOW_MS = 60L * 60L * 1000L
    const val RAPID_AFTER_SEND_WINDOW_MS = 60_000L
    const val RAPID_BLOCKED_WINDOW_MS = 120_000L
    const val COOLDOWN_DURATION_MS = 2L * 60L * 1000L
    const val WARNING_ESCALATION_WINDOW_MS = 15L * 60L * 1000L
    const val SUSPENSION_DURATION_MS = 15L * 60L * 1000L

    private const val PREFS_NAME = "vox_priority_chirp_limiter"
    private const val KEY_SENT_PREFIX = "sent_ts_"
    private const val KEY_BLOCKED_PREFIX = "blocked_ts_"
    private const val KEY_COOLDOWN_PREFIX = "cooldown_until_"
    private const val KEY_WARNING_PREFIX = "warning_at_"

    private val lock = Any()

    private val _warningNotice = MutableStateFlow<PriorityChirpWarningNotice?>(null)
    val warningNotice: StateFlow<PriorityChirpWarningNotice?> = _warningNotice.asStateFlow()

    private val _stateVersion = MutableStateFlow(0L)
    val stateVersion: StateFlow<Long> = _stateVersion.asStateFlow()

    fun postWarning(notice: PriorityChirpWarningNotice) {
        _warningNotice.value = notice
    }

    fun dismissWarning() {
        _warningNotice.value = null
    }

    fun formatDurationShort(ms: Long): String {
        val totalSec = ((ms + 999L) / 1000L).coerceAtLeast(1L)
        val mins = totalSec / 60L
        val secs = totalSec % 60L
        return when {
            mins > 0L && secs > 0L -> "${mins}m ${secs}s"
            mins > 0L -> "${mins}m"
            else -> "${secs}s"
        }
    }

    /**
     * Merges server-recorded PRIORITY_CHIRP timestamps (from Firestore pointTransactions)
     * into local persistent state without double-counting timestamps recorded locally
     * within 15 seconds of the server timestamp.
     */
    fun mergeServerSentTimestamps(
        context: Context,
        uid: String,
        serverTimestamps: List<Long>,
        nowMs: Long = System.currentTimeMillis()
    ) {
        if (uid.isBlank() || serverTimestamps.isEmpty()) return
        synchronized(lock) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val cutoff = nowMs - HOUR_WINDOW_MS
            val local = readTimestamps(prefs, "$KEY_SENT_PREFIX$uid")
                .filter { it > cutoff && it <= nowMs + 60_000L }
                .sorted()
                .toMutableList()
            val validServer = serverTimestamps
                .filter { it > cutoff && it <= nowMs + 60_000L }
                .sorted()

            val matchedLocalIndices = mutableSetOf<Int>()
            var changed = false
            for (st in validServer) {
                val matchIdx = local.indices.firstOrNull { idx ->
                    idx !in matchedLocalIndices && kotlin.math.abs(local[idx] - st) <= 15_000L
                }
                if (matchIdx != null) {
                    matchedLocalIndices.add(matchIdx)
                } else {
                    local.add(st)
                    changed = true
                }
            }
            if (changed) {
                val merged = local.sorted().takeLast(20)
                writeTimestamps(prefs, "$KEY_SENT_PREFIX$uid", merged)
                _stateVersion.value = _stateVersion.value + 1L
            }
        }
    }

    fun getQuotaStatus(
        context: Context,
        uid: String,
        nowMs: Long = System.currentTimeMillis()
    ): PriorityChirpQuotaStatus {
        if (uid.isBlank()) {
            return PriorityChirpQuotaStatus(
                sentInLastHour = 0,
                maxPerHour = MAX_CHIRPS_PER_HOUR,
                cooldownRemainingMs = 0L,
                nextSlotInMs = 0L,
                warningActive = false
            )
        }
        synchronized(lock) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val cutoff = nowMs - HOUR_WINDOW_MS
            val sent = readTimestamps(prefs, "$KEY_SENT_PREFIX$uid")
                .filter { it > cutoff && it <= nowMs + 60_000L }
                .sorted()
            val cooldownUntil = prefs.getLong("$KEY_COOLDOWN_PREFIX$uid", 0L)
            val warningAt = prefs.getLong("$KEY_WARNING_PREFIX$uid", 0L)
            val cooldownRemaining = (cooldownUntil - nowMs).coerceAtLeast(0L)
            val nextSlotInMs = if (sent.size >= MAX_CHIRPS_PER_HOUR) {
                (sent.first() + HOUR_WINDOW_MS - nowMs).coerceAtLeast(1_000L)
            } else {
                0L
            }
            val warningActive = cooldownRemaining > 0L ||
                (warningAt > 0L && (nowMs - warningAt) < WARNING_ESCALATION_WINDOW_MS)
            return PriorityChirpQuotaStatus(
                sentInLastHour = sent.size,
                maxPerHour = MAX_CHIRPS_PER_HOUR,
                cooldownRemainingMs = cooldownRemaining,
                nextSlotInMs = nextSlotInMs,
                warningActive = warningActive
            )
        }
    }

    fun evaluateAttempt(
        context: Context,
        uid: String,
        nowMs: Long = System.currentTimeMillis()
    ): PriorityChirpAttemptResult {
        synchronized(lock) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val hourCutoff = nowMs - HOUR_WINDOW_MS
            val blockedCutoff = nowMs - RAPID_BLOCKED_WINDOW_MS

            val sent = readTimestamps(prefs, "$KEY_SENT_PREFIX$uid")
                .filter { it > hourCutoff && it <= nowMs + 60_000L }
                .sorted()
            val blocked = readTimestamps(prefs, "$KEY_BLOCKED_PREFIX$uid")
                .filter { it > blockedCutoff && it <= nowMs + 60_000L }
                .sorted()
            val cooldownUntil = prefs.getLong("$KEY_COOLDOWN_PREFIX$uid", 0L)
            val warningAt = prefs.getLong("$KEY_WARNING_PREFIX$uid", 0L)

            val inCooldown = cooldownUntil > nowMs
            val warnedRecently = warningAt > 0L && (nowMs - warningAt) < WARNING_ESCALATION_WINDOW_MS

            // If user already received a cooldown & warning and continues attempting -> 15-minute suspension
            if (inCooldown || (warnedRecently && sent.size >= MAX_CHIRPS_PER_HOUR)) {
                prefs.edit()
                    .putString("$KEY_SENT_PREFIX$uid", sent.joinToString(","))
                    .remove("$KEY_BLOCKED_PREFIX$uid")
                    .remove("$KEY_COOLDOWN_PREFIX$uid")
                    .remove("$KEY_WARNING_PREFIX$uid")
                    .apply()
                _stateVersion.value = _stateVersion.value + 1L
                return PriorityChirpAttemptResult.Suspend15Minutes(
                    durationMs = SUSPENSION_DURATION_MS,
                    reason = "Automated 15-minute suspension: Continued rapid Priority Chirp attempts after cooldown warning (limit is $MAX_CHIRPS_PER_HOUR per hour)."
                )
            }

            // Enforce 3 Priority Chirps per rolling hour
            if (sent.size >= MAX_CHIRPS_PER_HOUR) {
                val oldestMs = sent.first()
                val retryAfterMs = (oldestMs + HOUR_WINDOW_MS - nowMs).coerceAtLeast(1_000L)
                val lastSentMs = sent.last()
                val rapidAfterSend = (nowMs - lastSentMs) <= RAPID_AFTER_SEND_WINDOW_MS
                val rapidRetry = blocked.isNotEmpty()
                val updatedBlocked = (blocked + nowMs).takeLast(10)

                if (rapidAfterSend || rapidRetry) {
                    val nextCooldownUntil = nowMs + COOLDOWN_DURATION_MS
                    prefs.edit()
                        .putString("$KEY_SENT_PREFIX$uid", sent.joinToString(","))
                        .putString("$KEY_BLOCKED_PREFIX$uid", updatedBlocked.joinToString(","))
                        .putLong("$KEY_COOLDOWN_PREFIX$uid", nextCooldownUntil)
                        .putLong("$KEY_WARNING_PREFIX$uid", nowMs)
                        .apply()
                    _stateVersion.value = _stateVersion.value + 1L
                    return PriorityChirpAttemptResult.CooldownWarning(
                        cooldownUntilMillis = nextCooldownUntil,
                        title = "Priority Chirp Cooldown & Warning",
                        message = "You can only send $MAX_CHIRPS_PER_HOUR Priority Chirps per hour. Rapid attempts are not allowed — you are on a 2-minute cooldown. If you continue trying, your account will be suspended for 15 minutes."
                    )
                } else {
                    prefs.edit()
                        .putString("$KEY_SENT_PREFIX$uid", sent.joinToString(","))
                        .putString("$KEY_BLOCKED_PREFIX$uid", updatedBlocked.joinToString(","))
                        .apply()
                    _stateVersion.value = _stateVersion.value + 1L
                    return PriorityChirpAttemptResult.HourlyLimitReached(
                        retryAfterMs = retryAfterMs,
                        message = "Priority Chirp limit reached ($MAX_CHIRPS_PER_HOUR per hour). Next chirp available in ${formatDurationShort(retryAfterMs)}. Rapid retries will trigger a cooldown & warning."
                    )
                }
            }

            // Allowed within the 3/hour quota
            prefs.edit()
                .putString("$KEY_SENT_PREFIX$uid", sent.joinToString(","))
                .putString("$KEY_BLOCKED_PREFIX$uid", blocked.joinToString(","))
                .apply()
            return PriorityChirpAttemptResult.Allowed(
                remainingInHourAfterSend = (MAX_CHIRPS_PER_HOUR - sent.size - 1).coerceAtLeast(0)
            )
        }
    }

    fun recordSuccessfulSend(
        context: Context,
        uid: String,
        nowMs: Long = System.currentTimeMillis()
    ) {
        if (uid.isBlank()) return
        synchronized(lock) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val cutoff = nowMs - HOUR_WINDOW_MS
            val sent = readTimestamps(prefs, "$KEY_SENT_PREFIX$uid")
                .filter { it > cutoff && it <= nowMs + 60_000L }
                .sorted()
            val updated = (sent + nowMs).takeLast(20)
            writeTimestamps(prefs, "$KEY_SENT_PREFIX$uid", updated)
            _stateVersion.value = _stateVersion.value + 1L
        }
    }

    private fun readTimestamps(prefs: android.content.SharedPreferences, key: String): List<Long> {
        val raw = prefs.getString(key, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split(",").mapNotNull { it.trim().toLongOrNull() }
    }

    private fun writeTimestamps(prefs: android.content.SharedPreferences, key: String, values: List<Long>) {
        prefs.edit().putString(key, values.joinToString(",")).apply()
    }
}

