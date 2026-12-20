package com.example.security

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.PttRateLimitDecision
import com.example.data.PttRateLimitState
import com.example.data.PttRateLimitUiState
import com.example.data.RestrictableFeature
import com.example.media.LivePttSessionManager
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

/**
 * Server-persisted per-user Live PTT anti-spam protection stored under
 * `users/{uid}/pttRateLimit/state` in Firestore so clearing app data or switching devices
 * cannot bypass escalating cooldowns or suspensions.
 *
 * Escalating ladder:
 * - Violation 1: Warning + 30-second cooldown
 * - Violation 2: 2-minute cooldown
 * - Violation 3: 10-minute cooldown
 * - Violation 4: 1-hour cooldown
 * - Violation 5+: 24-hour Live PTT suspension (also synced to `users/{uid}.featureSuspensions["ptt"]`
 *   so Staff/Admin moderation tools display it and one-tap Lift restores access cleanly).
 */
object PttRateLimitManager {
    private const val TAG = "PttRateLimitManager"

    // Rolling press window: 3+ presses within 30 seconds triggers an anti-spam violation.
    const val ROLLING_WINDOW_MS = 30_000L
    const val MAX_PRESSES_BEFORE_VIOLATION = 3
    private const val MAX_STORED_TIMESTAMPS = 20
    private const val VIOLATION_DECAY_WINDOW_MS = 24L * 60L * 60L * 1000L

    private val COOLDOWN_TIER_MS = longArrayOf(
        30_000L,           // Violation 1: 30s cooldown
        2L * 60_000L,      // Violation 2: 2m cooldown
        10L * 60_000L,     // Violation 3: 10m cooldown
        60L * 60_000L      // Violation 4: 1h cooldown
    )
    const val SUSPENSION_DURATION_MS = 24L * 60L * 60L * 1000L // Violation 5+: 24h suspension
    private const val SUSPENSION_VIOLATION_THRESHOLD = 5

    private val evalMutex = Mutex()

    @Volatile
    private var listeningUid: String? = null
    private var listenerRegistration: ListenerRegistration? = null

    private val _uiState = MutableStateFlow(PttRateLimitUiState())
    val uiState: StateFlow<PttRateLimitUiState> = _uiState.asStateFlow()

    fun startListening(context: Context, uid: String) {
        val cleanUid = uid.trim()
        if (cleanUid.isBlank()) {
            stopListening()
            return
        }
        if (listeningUid == cleanUid && listenerRegistration != null) return
        stopListening()
        listeningUid = cleanUid
        runCatching {
            val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
            listenerRegistration = db.collection("users")
                .document(cleanUid)
                .collection(PttRateLimitState.SUBCOLLECTION)
                .document(PttRateLimitState.DOC_ID)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        Log.w(TAG, "pttRateLimit listener error", err)
                        return@addSnapshotListener
                    }
                    val state = snap?.toObject(PttRateLimitState::class.java)
                    if (state != null) {
                        _uiState.value = PttRateLimitUiState(
                            violationCount = state.violationCount,
                            cooldownUntilMillis = state.cooldownUntilMillis,
                            suspendedUntilMillis = state.suspendedUntilMillis,
                            lastViolationReason = state.lastViolationReason
                        )
                    } else {
                        _uiState.value = PttRateLimitUiState()
                    }
                }
        }.onFailure { err ->
            Log.w(TAG, "Failed attaching pttRateLimit listener", err)
        }
    }

    fun stopListening() {
        runCatching { listenerRegistration?.remove() }
        listenerRegistration = null
        listeningUid = null
        _uiState.value = PttRateLimitUiState()
    }

    /**
     * Evaluates server-side anti-spam rate limits for [uid] and records this Live PTT trigger
     * attempt in `users/{uid}/pttRateLimit/state`.
     */
    suspend fun evaluateAndRecordLivePttPress(
        context: Context,
        uid: String,
        dmId: String,
        hasPendingInviteForDm: Boolean,
        isAdmin: Boolean
    ): PttRateLimitDecision {
        val cleanUid = uid.trim()
        if (cleanUid.isBlank() || isAdmin) {
            return PttRateLimitDecision.Allowed
        }
        val appContext = context.applicationContext
        val db = FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
        val docRef = db.collection("users")
            .document(cleanUid)
            .collection(PttRateLimitState.SUBCOLLECTION)
            .document(PttRateLimitState.DOC_ID)

        return evalMutex.withLock {
            val nowMs = System.currentTimeMillis()
            val existing = runCatching {
                val snap = try {
                    docRef.get(Source.SERVER).await()
                } catch (_: Exception) {
                    docRef.get().await()
                }
                if (snap.exists()) snap.toObject(PttRateLimitState::class.java) else null
            }.getOrNull()

            // Also respect any existing account-level PTT suspension cached in LivePttSessionManager.
            val existingAccountSuspendMs = LivePttSessionManager.getActivePttSuspensionUntilMillis(appContext, cleanUid)
            val effectiveSuspendedUntil = maxOf(existing?.suspendedUntilMillis ?: 0L, existingAccountSuspendMs)
            val effectiveCooldownUntil = existing?.cooldownUntilMillis ?: 0L
            val currentViolations = existing?.violationCount ?: 0

            // 1. Active suspension blocks immediately.
            if (effectiveSuspendedUntil > nowMs) {
                val remSec = ((effectiveSuspendedUntil - nowMs) + 999L) / 1000L
                val reason = existing?.lastViolationReason?.ifBlank { null }
                    ?: "Live PTT is temporarily suspended for repeated rapid pressing."
                _uiState.value = PttRateLimitUiState(
                    violationCount = currentViolations.coerceAtLeast(SUSPENSION_VIOLATION_THRESHOLD),
                    cooldownUntilMillis = effectiveCooldownUntil,
                    suspendedUntilMillis = effectiveSuspendedUntil,
                    lastViolationReason = reason
                )
                return@withLock PttRateLimitDecision.Suspended(
                    remainingSeconds = remSec,
                    suspendedUntilMillis = effectiveSuspendedUntil,
                    violationCount = currentViolations.coerceAtLeast(SUSPENSION_VIOLATION_THRESHOLD),
                    isNewViolation = false,
                    reason = reason
                )
            }

            // 2. Active cooldown blocks immediately.
            if (effectiveCooldownUntil > nowMs) {
                val remSec = ((effectiveCooldownUntil - nowMs) + 999L) / 1000L
                val reason = existing?.lastViolationReason?.ifBlank { null }
                    ?: "Please wait before sending another Live PTT request."
                _uiState.value = PttRateLimitUiState(
                    violationCount = currentViolations,
                    cooldownUntilMillis = effectiveCooldownUntil,
                    suspendedUntilMillis = effectiveSuspendedUntil,
                    lastViolationReason = reason
                )
                return@withLock PttRateLimitDecision.Cooldown(
                    remainingSeconds = remSec,
                    cooldownUntilMillis = effectiveCooldownUntil,
                    violationCount = currentViolations,
                    isNewViolation = false,
                    reason = reason
                )
            }

            // 3. Apply 24-hour clean-slate decay if previous violations are older than 24h.
            val prevLastViolation = existing?.lastViolationAtMillis ?: 0L
            val decayedViolations = if (
                prevLastViolation > 0L &&
                (nowMs - prevLastViolation) >= VIOLATION_DECAY_WINDOW_MS
            ) {
                0
            } else {
                currentViolations
            }
            val effectiveLastViolationAt = if (decayedViolations == 0) 0L else prevLastViolation

            // 4. Prune rolling 30s window and append current press timestamp.
            val prunedRecent = (existing?.recentPressTimestamps ?: emptyList())
                .filter { ts -> ts > 0L && (nowMs - ts) <= ROLLING_WINDOW_MS }
            val updatedRecent = (prunedRecent + nowMs).takeLast(MAX_STORED_TIMESTAMPS)

            val isRapidPressViolation = updatedRecent.size >= MAX_PRESSES_BEFORE_VIOLATION
            val isDuplicatePendingViolation = hasPendingInviteForDm

            if (isRapidPressViolation || isDuplicatePendingViolation) {
                val nextViolations = (decayedViolations + 1).coerceAtMost(1000)
                val reason = if (isDuplicatePendingViolation) {
                    "A Live PTT invite is already pending for this chat. Avoid tapping repeatedly."
                } else {
                    "Too many Live PTT requests in 30 seconds (strike #$nextViolations)."
                }

                if (nextViolations >= SUSPENSION_VIOLATION_THRESHOLD) {
                    val suspendUntil = nowMs + SUSPENSION_DURATION_MS
                    persistRateLimitState(
                        docRef = docRef,
                        uid = cleanUid,
                        recentTimestamps = updatedRecent,
                        violationCount = nextViolations,
                        cooldownUntilMillis = 0L,
                        suspendedUntilMillis = suspendUntil,
                        lastViolationAtMillis = nowMs,
                        lastViolationReason = reason
                    )
                    // Sync with users/{uid}.featureSuspensions["ptt"] so Admin/Support tools see & can lift it.
                    persistAccountPttSuspension(db, cleanUid, suspendUntil, reason)
                    com.example.notifications.DirectMessageNotificationPrefs.setLocalPttSuspendedUntilMillis(
                        appContext,
                        cleanUid,
                        suspendUntil
                    )
                    _uiState.value = PttRateLimitUiState(
                        violationCount = nextViolations,
                        cooldownUntilMillis = 0L,
                        suspendedUntilMillis = suspendUntil,
                        lastViolationReason = reason
                    )
                    val remSec = ((suspendUntil - nowMs) + 999L) / 1000L
                    return@withLock PttRateLimitDecision.Suspended(
                        remainingSeconds = remSec,
                        suspendedUntilMillis = suspendUntil,
                        violationCount = nextViolations,
                        isNewViolation = true,
                        reason = reason
                    )
                } else {
                    val tierIndex = (nextViolations - 1).coerceIn(0, COOLDOWN_TIER_MS.lastIndex)
                    val cooldownDurationMs = COOLDOWN_TIER_MS[tierIndex]
                    val cooldownUntil = nowMs + cooldownDurationMs
                    persistRateLimitState(
                        docRef = docRef,
                        uid = cleanUid,
                        recentTimestamps = updatedRecent,
                        violationCount = nextViolations,
                        cooldownUntilMillis = cooldownUntil,
                        suspendedUntilMillis = 0L,
                        lastViolationAtMillis = nowMs,
                        lastViolationReason = reason
                    )
                    _uiState.value = PttRateLimitUiState(
                        violationCount = nextViolations,
                        cooldownUntilMillis = cooldownUntil,
                        suspendedUntilMillis = 0L,
                        lastViolationReason = reason
                    )
                    val remSec = ((cooldownUntil - nowMs) + 999L) / 1000L
                    return@withLock PttRateLimitDecision.Cooldown(
                        remainingSeconds = remSec,
                        cooldownUntilMillis = cooldownUntil,
                        violationCount = nextViolations,
                        isNewViolation = true,
                        reason = reason
                    )
                }
            }

            // 5. Allowed — persist updated rolling press timestamps server-side.
            persistRateLimitState(
                docRef = docRef,
                uid = cleanUid,
                recentTimestamps = updatedRecent,
                violationCount = decayedViolations,
                cooldownUntilMillis = 0L,
                suspendedUntilMillis = 0L,
                lastViolationAtMillis = effectiveLastViolationAt,
                lastViolationReason = if (decayedViolations == 0) "" else (existing?.lastViolationReason ?: "")
            )
            _uiState.value = PttRateLimitUiState(
                violationCount = decayedViolations,
                cooldownUntilMillis = 0L,
                suspendedUntilMillis = 0L,
                lastViolationReason = if (decayedViolations == 0) "" else (existing?.lastViolationReason ?: "")
            )
            PttRateLimitDecision.Allowed
        }
    }

    private suspend fun persistRateLimitState(
        docRef: com.google.firebase.firestore.DocumentReference,
        uid: String,
        recentTimestamps: List<Long>,
        violationCount: Int,
        cooldownUntilMillis: Long,
        suspendedUntilMillis: Long,
        lastViolationAtMillis: Long,
        lastViolationReason: String
    ) {
        val payload = mapOf(
            "userId" to uid,
            "recentPressTimestamps" to recentTimestamps,
            "violationCount" to violationCount,
            "cooldownUntilMillis" to cooldownUntilMillis,
            "suspendedUntilMillis" to suspendedUntilMillis,
            "lastViolationAtMillis" to lastViolationAtMillis,
            "lastViolationReason" to lastViolationReason.take(240),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        runCatching {
            docRef.set(payload).await()
        }.onFailure { err ->
            Log.w(TAG, "Failed persisting pttRateLimit state for $uid", err)
        }
    }

    private suspend fun persistAccountPttSuspension(
        db: FirebaseFirestore,
        uid: String,
        suspendUntilMillis: Long,
        reason: String
    ) {
        runCatching {
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            val existingRaw = snap.get("featureSuspensions") as? Map<*, *>
            val updated = mutableMapOf<String, Long>()
            existingRaw?.forEach { (k, v) ->
                val key = k as? String ?: return@forEach
                val value = (v as? Number)?.toLong() ?: return@forEach
                if (value > System.currentTimeMillis()) {
                    updated[key] = value
                }
            }
            updated[RestrictableFeature.PTT.key] = suspendUntilMillis
            userRef.update(
                mapOf(
                    "featureSuspensions" to updated,
                    "suspensionReason" to reason.take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }.onFailure { err ->
            Log.w(TAG, "Unable to mirror 24h PTT suspension onto users/$uid", err)
        }
    }

    /**
     * Called by Staff/Admin in [com.example.data.VoxStageRepository.liftPttSuspension] so lifting
     * a user's Live PTT suspension also resets their server-side anti-spam rate limit doc.
     */
    suspend fun clearRateLimitByStaff(db: FirebaseFirestore, targetUserId: String) {
        val cleanUid = targetUserId.trim()
        if (cleanUid.isBlank()) return
        runCatching {
            db.collection("users")
                .document(cleanUid)
                .collection(PttRateLimitState.SUBCOLLECTION)
                .document(PttRateLimitState.DOC_ID)
                .set(
                    mapOf(
                        "userId" to cleanUid,
                        "recentPressTimestamps" to emptyList<Long>(),
                        "violationCount" to 0,
                        "cooldownUntilMillis" to 0L,
                        "suspendedUntilMillis" to 0L,
                        "lastViolationAtMillis" to 0L,
                        "lastViolationReason" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                )
                .await()
        }.onFailure { err ->
            Log.w(TAG, "Failed resetting pttRateLimit state for $cleanUid", err)
        }
    }

    fun formatDurationShort(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(1L)
        val hours = TimeUnit.SECONDS.toHours(safe)
        val minutes = TimeUnit.SECONDS.toMinutes(safe) % 60L
        val seconds = safe % 60L
        return when {
            hours > 0L && minutes > 0L -> "${hours}h ${minutes}m"
            hours > 0L -> "${hours}h"
            minutes > 0L && seconds > 0L -> "${minutes}m ${seconds}s"
            minutes > 0L -> "${minutes}m"
            else -> "${seconds}s"
        }
    }

    fun formatDecisionMessage(decision: PttRateLimitDecision): String = when (decision) {
        is PttRateLimitDecision.Allowed -> ""
        is PttRateLimitDecision.Cooldown -> {
            val dur = formatDurationShort(decision.remainingSeconds)
            if (decision.isNewViolation) {
                "Slow down! Live PTT cooldown active for $dur (strike #${decision.violationCount})."
            } else {
                "Live PTT cooldown active — try again in $dur."
            }
        }
        is PttRateLimitDecision.Suspended -> {
            val dur = formatDurationShort(decision.remainingSeconds)
            "Live PTT suspended for $dur due to repeated rapid pressing. A Staff member or Admin can lift this."
        }
    }
}
