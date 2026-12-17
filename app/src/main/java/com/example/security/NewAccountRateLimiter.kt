package com.example.security

import android.content.Context

/**
 * High-abuse actions guarded by VOX's new-account (first 24–48h) and burst rate limits.
 */
enum class ProtectedActionType(
    val firestoreField: String,
    val label: String,
    val maxStoredTimestamps: Int,
    val retentionWindowMs: Long
) {
    DM_REQUEST(
        firestoreField = "dmRequestTimestamps",
        label = "DM & friend requests",
        maxStoredTimestamps = 30,
        retentionWindowMs = 24L * 60L * 60L * 1000L
    ),
    DISCOVERY_REPLY(
        firestoreField = "discoveryReplyTimestamps",
        label = "Discovery replies",
        maxStoredTimestamps = 50,
        retentionWindowMs = 24L * 60L * 60L * 1000L
    ),
    ROOM_CREATE(
        firestoreField = "roomCreateTimestamps",
        label = "room creation",
        maxStoredTimestamps = 15,
        retentionWindowMs = 24L * 60L * 60L * 1000L
    )
}

/**
 * Account age tier determining how strictly burst and rolling-window quotas apply.
 */
enum class AccountAgeTier(val displayLabel: String) {
    BRAND_NEW_24H("New-account protection (first 24h)"),
    EARLY_48H("New-account protection (first 48h)"),
    ESTABLISHED("Burst protection")
}

data class ActionRatePolicy(
    val burstMax: Int,
    val burstWindowMs: Long,
    val hourlyMax: Int,
    val dailyMax: Int?
)

sealed class RateLimitDecision {
    data class Allowed(
        val updatedServerTimestamps: List<Long>,
        val ageTier: AccountAgeTier
    ) : RateLimitDecision()

    data class Blocked(
        val retryAfterMs: Long,
        val userMessage: String,
        val ageTier: AccountAgeTier,
        val shouldFlagAutoMod: Boolean,
        val autoModDetails: String
    ) : RateLimitDecision()
}

/**
 * Automated new-account (first 24–48h) and anti-burst rate limiter protecting VOX against
 * bots and ban-evaders mass-sending DM requests, spamming Discovery replies, or creating
 * rapid-fire rooms.
 *
 * Combines persistent Firestore per-user rolling timestamps with a local device-scoped
 * rolling counter (`DeviceBanManager.getDeviceHash`) so clearing app data cannot reset
 * server history AND logging into a second brand-new account on the same phone still hits
 * device-level burst protection.
 */
object NewAccountRateLimiter {
    const val NEW_ACCOUNT_24H_MS = 24L * 60L * 60L * 1000L
    const val NEW_ACCOUNT_48H_MS = 48L * 60L * 60L * 1000L

    private const val HOUR_MS = 60L * 60L * 1000L
    private const val DAY_MS = 24L * 60L * 60L * 1000L
    private const val FUTURE_SKEW_MS = 60_000L

    private const val BLOCKED_ESCALATION_WINDOW_MS = 10L * 60L * 1000L
    private const val BLOCKED_ESCALATION_THRESHOLD = 5
    private const val AUTOMOD_REPORT_COOLDOWN_MS = 30L * 60L * 1000L

    private const val PREFS_NAME = "vox_new_account_burst_limiter"
    private const val KEY_UID_PREFIX = "uid_ts_"
    private const val KEY_DEV_PREFIX = "dev_ts_"
    private const val KEY_BLOCKED_PREFIX = "blk_ts_"
    private const val KEY_LAST_FLAG_PREFIX = "flag_at_"

    private val lock = Any()

    fun resolveAccountAgeTier(
        accountCreatedAtMs: Long,
        nowMs: Long = System.currentTimeMillis()
    ): AccountAgeTier {
        if (accountCreatedAtMs <= 0L) return AccountAgeTier.ESTABLISHED
        val ageMs = (nowMs - accountCreatedAtMs).coerceAtLeast(0L)
        return when {
            ageMs < NEW_ACCOUNT_24H_MS -> AccountAgeTier.BRAND_NEW_24H
            ageMs < NEW_ACCOUNT_48H_MS -> AccountAgeTier.EARLY_48H
            else -> AccountAgeTier.ESTABLISHED
        }
    }

    fun remainingNewAccountWindowLabel(
        accountCreatedAtMs: Long,
        nowMs: Long = System.currentTimeMillis()
    ): String? {
        if (accountCreatedAtMs <= 0L) return null
        val ageMs = (nowMs - accountCreatedAtMs).coerceAtLeast(0L)
        if (ageMs >= NEW_ACCOUNT_48H_MS) return null
        val remainingHours = (((NEW_ACCOUNT_48H_MS - ageMs) + 3_599_999L) / 3_600_000L).coerceAtLeast(1L)
        val stage = if (ageMs < NEW_ACCOUNT_24H_MS) "0–24h strict" else "24–48h ramp"
        return "New-Account Shield ($stage · ${remainingHours}h left)"
    }

    fun policyFor(action: ProtectedActionType, tier: AccountAgeTier): ActionRatePolicy = when (action) {
        ProtectedActionType.DM_REQUEST -> when (tier) {
            AccountAgeTier.BRAND_NEW_24H -> ActionRatePolicy(
                burstMax = 2,
                burstWindowMs = 5L * 60L * 1000L,
                hourlyMax = 4,
                dailyMax = 8
            )
            AccountAgeTier.EARLY_48H -> ActionRatePolicy(
                burstMax = 3,
                burstWindowMs = 5L * 60L * 1000L,
                hourlyMax = 8,
                dailyMax = 16
            )
            AccountAgeTier.ESTABLISHED -> ActionRatePolicy(
                burstMax = 8,
                burstWindowMs = 5L * 60L * 1000L,
                hourlyMax = 25,
                dailyMax = null
            )
        }

        ProtectedActionType.DISCOVERY_REPLY -> when (tier) {
            AccountAgeTier.BRAND_NEW_24H -> ActionRatePolicy(
                burstMax = 2,
                burstWindowMs = 2L * 60L * 1000L,
                hourlyMax = 6,
                dailyMax = 15
            )
            AccountAgeTier.EARLY_48H -> ActionRatePolicy(
                burstMax = 4,
                burstWindowMs = 2L * 60L * 1000L,
                hourlyMax = 15,
                dailyMax = 30
            )
            AccountAgeTier.ESTABLISHED -> ActionRatePolicy(
                burstMax = 10,
                burstWindowMs = 2L * 60L * 1000L,
                hourlyMax = 45,
                dailyMax = null
            )
        }

        ProtectedActionType.ROOM_CREATE -> when (tier) {
            AccountAgeTier.BRAND_NEW_24H -> ActionRatePolicy(
                burstMax = 1,
                burstWindowMs = 30L * 60L * 1000L,
                hourlyMax = 1,
                dailyMax = 2
            )
            AccountAgeTier.EARLY_48H -> ActionRatePolicy(
                burstMax = 1,
                burstWindowMs = 15L * 60L * 1000L,
                hourlyMax = 2,
                dailyMax = 4
            )
            AccountAgeTier.ESTABLISHED -> ActionRatePolicy(
                burstMax = 2,
                burstWindowMs = 10L * 60L * 1000L,
                hourlyMax = 5,
                dailyMax = null
            )
        }
    }

    fun evaluate(
        context: Context,
        uid: String,
        actorName: String,
        accountCreatedAtMs: Long,
        action: ProtectedActionType,
        serverTimestamps: List<Long>,
        nowMs: Long = System.currentTimeMillis()
    ): RateLimitDecision {
        val tier = resolveAccountAgeTier(accountCreatedAtMs, nowMs)
        val policy = policyFor(action, tier)
        val cutoff = nowMs - action.retentionWindowMs

        val cleanServer = serverTimestamps
            .filter { it > cutoff && it <= nowMs + FUTURE_SKEW_MS }
            .sorted()

        synchronized(lock) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val deviceHash = DeviceBanManager.getDeviceHash(context)
            val uidLocal = readTimestamps(prefs, "${KEY_UID_PREFIX}${action.name}_$uid")
                .filter { it > cutoff && it <= nowMs + FUTURE_SKEW_MS }
            val deviceLocal = readTimestamps(prefs, "${KEY_DEV_PREFIX}${action.name}_$deviceHash")
                .filter { it > cutoff && it <= nowMs + FUTURE_SKEW_MS }

            // Merge server + per-UID local timestamps (dedup within 5s)
            val mergedUser = mergeTimestamps(cleanServer, uidLocal)

            // For burst detection, also include same-device activity for brand-new/early accounts
            // so switching between freshly created accounts on the same phone cannot bypass burst caps.
            val effectiveBurstSeries = if (tier != AccountAgeTier.ESTABLISHED) {
                mergeTimestamps(mergedUser, deviceLocal)
            } else {
                mergedUser
            }

            // 1. Short-window burst check
            val burstCutoff = nowMs - policy.burstWindowMs
            val recentBurst = effectiveBurstSeries.filter { it > burstCutoff }
            if (recentBurst.size >= policy.burstMax) {
                val retryAfterMs = (recentBurst.first() + policy.burstWindowMs - nowMs).coerceAtLeast(1_000L)
                val waitText = formatRetryDuration(retryAfterMs)
                val windowText = formatWindowLabel(policy.burstWindowMs)
                val msg = buildBlockMessage(
                    tier = tier,
                    action = action,
                    limitSummary = "up to ${policy.burstMax} ${actionUnit(action, policy.burstMax)} every $windowText",
                    waitText = waitText
                )
                return recordBlockedAndBuildDecision(
                    prefs = prefs,
                    uid = uid,
                    actorName = actorName,
                    action = action,
                    tier = tier,
                    retryAfterMs = retryAfterMs,
                    userMessage = msg,
                    nowMs = nowMs
                )
            }

            // 2. Rolling 1-hour check
            val hourCutoff = nowMs - HOUR_MS
            val recentHour = mergedUser.filter { it > hourCutoff }
            if (recentHour.size >= policy.hourlyMax) {
                val retryAfterMs = (recentHour.first() + HOUR_MS - nowMs).coerceAtLeast(1_000L)
                val waitText = formatRetryDuration(retryAfterMs)
                val msg = buildBlockMessage(
                    tier = tier,
                    action = action,
                    limitSummary = "up to ${policy.hourlyMax} ${actionUnit(action, policy.hourlyMax)} per hour",
                    waitText = waitText
                )
                return recordBlockedAndBuildDecision(
                    prefs = prefs,
                    uid = uid,
                    actorName = actorName,
                    action = action,
                    tier = tier,
                    retryAfterMs = retryAfterMs,
                    userMessage = msg,
                    nowMs = nowMs
                )
            }

            // 3. Rolling 24-hour cap (new & early accounts)
            val dailyCap = policy.dailyMax
            if (dailyCap != null) {
                val dayCutoff = nowMs - DAY_MS
                val recentDay = mergedUser.filter { it > dayCutoff }
                if (recentDay.size >= dailyCap) {
                    val retryAfterMs = (recentDay.first() + DAY_MS - nowMs).coerceAtLeast(1_000L)
                    val waitText = formatRetryDuration(retryAfterMs)
                    val msg = buildBlockMessage(
                        tier = tier,
                        action = action,
                        limitSummary = "up to $dailyCap ${actionUnit(action, dailyCap)} per 24 hours",
                        waitText = waitText
                    )
                    return recordBlockedAndBuildDecision(
                        prefs = prefs,
                        uid = uid,
                        actorName = actorName,
                        action = action,
                        tier = tier,
                        retryAfterMs = retryAfterMs,
                        userMessage = msg,
                        nowMs = nowMs
                    )
                }
            }

            val updatedServer = (cleanServer + nowMs).takeLast(action.maxStoredTimestamps)
            return RateLimitDecision.Allowed(
                updatedServerTimestamps = updatedServer,
                ageTier = tier
            )
        }
    }

    /**
     * Records a completed action locally (both per-UID and per-device) so immediate burst
     * attempts and multi-account switches on the same device are tracked without waiting
     * for a Firestore round-trip.
     */
    fun recordLocalSuccess(
        context: Context,
        uid: String,
        action: ProtectedActionType,
        nowMs: Long = System.currentTimeMillis()
    ) {
        if (uid.isBlank()) return
        synchronized(lock) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val cutoff = nowMs - action.retentionWindowMs
            val deviceHash = DeviceBanManager.getDeviceHash(context)

            val uidKey = "${KEY_UID_PREFIX}${action.name}_$uid"
            val uidUpdated = (readTimestamps(prefs, uidKey)
                .filter { it > cutoff && it <= nowMs + FUTURE_SKEW_MS } + nowMs)
                .sorted()
                .takeLast(action.maxStoredTimestamps)

            val devKey = "${KEY_DEV_PREFIX}${action.name}_$deviceHash"
            val devUpdated = (readTimestamps(prefs, devKey)
                .filter { it > cutoff && it <= nowMs + FUTURE_SKEW_MS } + nowMs)
                .sorted()
                .takeLast(action.maxStoredTimestamps)

            prefs.edit()
                .putString(uidKey, uidUpdated.joinToString(","))
                .putString(devKey, devUpdated.joinToString(","))
                .apply()
        }
    }

    private fun recordBlockedAndBuildDecision(
        prefs: android.content.SharedPreferences,
        uid: String,
        actorName: String,
        action: ProtectedActionType,
        tier: AccountAgeTier,
        retryAfterMs: Long,
        userMessage: String,
        nowMs: Long
    ): RateLimitDecision.Blocked {
        val blockedKey = "${KEY_BLOCKED_PREFIX}$uid"
        val flagKey = "${KEY_LAST_FLAG_PREFIX}$uid"
        val recentBlocked = (readTimestamps(prefs, blockedKey)
            .filter { it > nowMs - BLOCKED_ESCALATION_WINDOW_MS && it <= nowMs + FUTURE_SKEW_MS } + nowMs)
            .takeLast(12)
        prefs.edit().putString(blockedKey, recentBlocked.joinToString(",")).apply()

        val lastFlaggedAt = prefs.getLong(flagKey, 0L)
        val shouldFlag = tier != AccountAgeTier.ESTABLISHED &&
            recentBlocked.size >= BLOCKED_ESCALATION_THRESHOLD &&
            (nowMs - lastFlaggedAt) >= AUTOMOD_REPORT_COOLDOWN_MS

        if (shouldFlag) {
            prefs.edit().putLong(flagKey, nowMs).apply()
        }

        val safeName = actorName.trim().ifBlank { "New User" }.take(40)
        val details = "Automated Anti-Bot Alert: $safeName (${tier.displayLabel}) repeatedly hit rate limits for ${action.label} (${recentBlocked.size} blocked attempts in 10m). Possible bot or ban-evader."

        return RateLimitDecision.Blocked(
            retryAfterMs = retryAfterMs,
            userMessage = userMessage,
            ageTier = tier,
            shouldFlagAutoMod = shouldFlag,
            autoModDetails = details
        )
    }

    private fun buildBlockMessage(
        tier: AccountAgeTier,
        action: ProtectedActionType,
        limitSummary: String,
        waitText: String
    ): String {
        val prefix = when (tier) {
            AccountAgeTier.BRAND_NEW_24H -> "New-account limit (first 24h)"
            AccountAgeTier.EARLY_48H -> "New-account limit (first 48h)"
            AccountAgeTier.ESTABLISHED -> "Slow down"
        }
        val verb = when (action) {
            ProtectedActionType.DM_REQUEST -> "You can send $limitSummary."
            ProtectedActionType.DISCOVERY_REPLY -> "You can post $limitSummary."
            ProtectedActionType.ROOM_CREATE -> "You can create $limitSummary."
        }
        return "$prefix: $verb Try again in $waitText."
    }

    private fun actionUnit(action: ProtectedActionType, count: Int): String = when (action) {
        ProtectedActionType.DM_REQUEST -> if (count == 1) "new DM/friend request" else "new DM/friend requests"
        ProtectedActionType.DISCOVERY_REPLY -> if (count == 1) "Discovery reply" else "Discovery replies"
        ProtectedActionType.ROOM_CREATE -> if (count == 1) "room" else "rooms"
    }

    private fun formatWindowLabel(windowMs: Long): String {
        val mins = (windowMs / 60_000L).coerceAtLeast(1L)
        return if (mins == 1L) "1 minute" else "$mins minutes"
    }

    fun formatRetryDuration(ms: Long): String {
        val totalSec = ((ms + 999L) / 1000L).coerceAtLeast(1L)
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return when {
            hours > 0L && mins > 0L -> "${hours}h ${mins}m"
            hours > 0L -> "${hours}h"
            mins > 0L && secs > 0L -> "${mins}m ${secs}s"
            mins > 0L -> "${mins}m"
            else -> "${secs}s"
        }
    }

    private fun mergeTimestamps(primary: List<Long>, secondary: List<Long>): List<Long> {
        if (secondary.isEmpty()) return primary.sorted()
        if (primary.isEmpty()) return secondary.sorted()
        val result = primary.sorted().toMutableList()
        val matched = mutableSetOf<Int>()
        for (ts in secondary.sorted()) {
            val matchIdx = result.indices.firstOrNull { idx ->
                idx !in matched && kotlin.math.abs(result[idx] - ts) <= 5_000L
            }
            if (matchIdx != null) {
                matched.add(matchIdx)
            } else {
                result.add(ts)
            }
        }
        return result.sorted()
    }

    private fun readTimestamps(prefs: android.content.SharedPreferences, key: String): List<Long> {
        val raw = prefs.getString(key, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split(",").mapNotNull { it.trim().toLongOrNull() }
    }
}
