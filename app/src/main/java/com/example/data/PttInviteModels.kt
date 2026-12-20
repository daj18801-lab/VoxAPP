package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName

/**
 * Firestore document under `pttInvites/{inviteId}` representing a Live PTT approval request
 * sent to 1-on-1 DM or Group DM recipients who do not have Always PTT enabled.
 */
@Keep
@IgnoreExtraProperties
data class PttInvite(
    @DocumentId
    val id: String = "",
    val dmId: String = "",
    @get:PropertyName("isGroup")
    @PropertyName("isGroup")
    val isGroup: Boolean = false,
    val senderId: String = "",
    val senderName: String = "",
    val dmTitle: String = "",
    val targetUserIds: List<String> = emptyList(),
    val status: String = STATUS_PENDING,
    val responses: Map<String, String> = emptyMap(),
    val responderNames: Map<String, String> = emptyMap(),
    val createdAt: Timestamp? = null,
    val expiresAt: Timestamp? = null,
    val expiresAtMillis: Long = 0L,
    val updatedAt: Timestamp? = null
) {
    fun effectiveExpiresAtMillis(): Long {
        if (expiresAtMillis > 0L) return expiresAtMillis
        return expiresAt?.toDate()?.time ?: 0L
    }

    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (status == STATUS_EXPIRED) return true
        val exp = effectiveExpiresAtMillis()
        return exp > 0L && nowMs >= exp
    }

    fun remainingSeconds(nowMs: Long = System.currentTimeMillis()): Int {
        val exp = effectiveExpiresAtMillis()
        if (exp <= nowMs) return 0
        return (((exp - nowMs) + 999L) / 1000L).toInt().coerceAtLeast(0)
    }

    /**
     * True while this invite still needs a decision from [uid].
     */
    fun isPendingForRecipient(uid: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (uid.isBlank() || uid == senderId) return false
        if (!targetUserIds.contains(uid)) return false
        if (responses.containsKey(uid)) return false
        if (status == STATUS_REJECTED || status == STATUS_EXPIRED) return false
        return !isExpired(nowMs)
    }

    /**
     * True while the sender is still waiting on at least one recipient to respond.
     */
    fun isPendingOutgoing(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (status != STATUS_PENDING) return false
        if (isExpired(nowMs)) return false
        return targetUserIds.any { !responses.containsKey(it) }
    }

    fun allTargetsDeclinedOrVoiceNote(): Boolean {
        if (targetUserIds.isEmpty()) return false
        return targetUserIds.all { uid ->
            val r = responses[uid]
            r == RESPONSE_REJECTED || r == RESPONSE_VOICE_NOTE
        }
    }

    fun displayTitle(): String = dmTitle.ifBlank { senderName.ifBlank { "Private Chat" } }

    companion object {
        const val COLLECTION = "pttInvites"
        const val INVITE_TTL_MS = 60_000L

        const val STATUS_PENDING = "pending"
        const val STATUS_ACCEPTED = "accepted"
        const val STATUS_REJECTED = "rejected"
        const val STATUS_EXPIRED = "expired"

        const val RESPONSE_ACCEPTED = "accepted"
        const val RESPONSE_REJECTED = "rejected"
        const val RESPONSE_VOICE_NOTE = "voice_note"
    }
}

/**
 * Firestore document under `users/{userId}/pttRateLimit/state` that tracks Live PTT anti-spam
 * triggers, escalating cooldowns, and suspensions server-side so clearing app data or switching
 * devices cannot bypass protection.
 */
@Keep
@IgnoreExtraProperties
data class PttRateLimitState(
    val userId: String = "",
    val recentPressTimestamps: List<Long> = emptyList(),
    val violationCount: Int = 0,
    val cooldownUntilMillis: Long = 0L,
    val suspendedUntilMillis: Long = 0L,
    val lastViolationAtMillis: Long = 0L,
    val lastViolationReason: String = "",
    val updatedAt: Timestamp? = null
) {
    companion object {
        const val SUBCOLLECTION = "pttRateLimit"
        const val DOC_ID = "state"
    }
}

/**
 * Reactive UI state for displaying live cooldown or suspension countdowns on DM, Lockscreen, and Widget.
 */
data class PttRateLimitUiState(
    val violationCount: Int = 0,
    val cooldownUntilMillis: Long = 0L,
    val suspendedUntilMillis: Long = 0L,
    val lastViolationReason: String = ""
) {
    fun isSuspended(nowMs: Long = System.currentTimeMillis()): Boolean = suspendedUntilMillis > nowMs
    fun isInCooldown(nowMs: Long = System.currentTimeMillis()): Boolean =
        !isSuspended(nowMs) && cooldownUntilMillis > nowMs

    fun activeBlockUntilMillis(nowMs: Long = System.currentTimeMillis()): Long {
        if (suspendedUntilMillis > nowMs) return suspendedUntilMillis
        if (cooldownUntilMillis > nowMs) return cooldownUntilMillis
        return 0L
    }

    fun remainingSeconds(nowMs: Long = System.currentTimeMillis()): Long {
        val until = activeBlockUntilMillis(nowMs)
        if (until <= nowMs) return 0L
        return ((until - nowMs) + 999L) / 1000L
    }
}

/**
 * Result of server-backed anti-spam evaluation when a user triggers Live PTT.
 */
sealed class PttRateLimitDecision {
    data object Allowed : PttRateLimitDecision()
    data class Cooldown(
        val remainingSeconds: Long,
        val cooldownUntilMillis: Long,
        val violationCount: Int,
        val isNewViolation: Boolean,
        val reason: String
    ) : PttRateLimitDecision()

    data class Suspended(
        val remainingSeconds: Long,
        val suspendedUntilMillis: Long,
        val violationCount: Int,
        val isNewViolation: Boolean,
        val reason: String
    ) : PttRateLimitDecision()
}

/**
 * Outcome emitted to the sender whenever a targeted recipient responds to a Live PTT invite.
 */
enum class PttInviteOutcomeType {
    ACCEPTED,
    REJECTED_1ON1,
    REJECTED_GROUP,
    VOICE_NOTE_1ON1,
    VOICE_NOTE_GROUP,
    EXPIRED
}

data class PttInviteOutcomeEvent(
    val inviteId: String,
    val dmId: String,
    val isGroup: Boolean,
    val responderUid: String,
    val responderName: String,
    val type: PttInviteOutcomeType,
    val message: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

/**
 * Result returned when triggering Live PTT from any surface (DM, Group DM, Lockscreen, Widget).
 */
sealed class PttInviteTriggerResult {
    data class StartedImmediately(
        val dmId: String,
        val alwaysPttUserIds: List<String>
    ) : PttInviteTriggerResult()

    data class InviteSent(
        val invite: PttInvite,
        val startedForAlwaysPttMembers: Boolean,
        val alwaysPttUserIds: List<String>
    ) : PttInviteTriggerResult()

    data class BlockedByRateLimit(
        val decision: PttRateLimitDecision,
        val message: String
    ) : PttInviteTriggerResult()

    data class Failed(
        val message: String
    ) : PttInviteTriggerResult()
}
