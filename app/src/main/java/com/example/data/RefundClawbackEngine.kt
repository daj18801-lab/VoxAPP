package com.example.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Automated Gift & Points Clawback / Freeze Engine for refunded or chargeback Google Play purchases.
 *
 * Prevents refund/chargeback farming by:
 * 1. Revoking VOX Pro / VIP Pro / Elite Pro membership on the buyer account.
 * 2. Freezing remaining purchased Points on the buyer into `frozenPointsBalance` and locking `walletFrozen = true`.
 * 3. Clawing back downstream gifted perks (`GIFT_PRO_PASS`, `GIFT_PTT_MINUTES`, `GIFT_VOICE_MINUTES`) from recipients.
 * 4. Disabling downstream paid DM passes (`UNLOCK_DM`) and freezing recipient-earned Points (`UNLOCK_DM`,
 *    `UNLOCK_PHOTO`, `SUBSCRIBE_CREATOR`) into `frozenPointsBalance`.
 * 5. Flagging the buyer account (`refundAbuseFlagged = true`) and posting an Admin Billing report + notification.
 */
class RefundClawbackEngine(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {

    /**
     * Staff-side clawback engine invoked on Admin/Support refunds or Play Console chargebacks.
     */
    suspend fun runStaffDownstreamClawbackAndFreeze(
        targetUserId: String,
        targetName: String,
        pointsToClawBack: Long,
        sinceTimestampMs: Long,
        shouldForceFlagBuyer: Boolean,
        reason: String,
        actorUid: String,
        actorName: String,
        nowMs: Long
    ): RefundClawbackSummary {
        var clawedBackBuyerPts = 0L
        var frozenGiftsCount = 0
        var frozenPaidDmsCount = 0
        var frozenRecipientPoints = 0L

        val buyerTxs = runCatching {
            db.collection("pointTransactions")
                .whereEqualTo("buyerId", targetUserId)
                .get()
                .await()
                .toObjects(PointTransaction::class.java)
                .filter { tx ->
                    !tx.refunded && !tx.frozen &&
                        (tx.createdAt?.toDate()?.time ?: nowMs) >= sinceTimestampMs
                }
        }.getOrDefault(emptyList())

        val safeReason = reason.trim().ifBlank { "Refund / chargeback clawback" }.take(280)
        val freezeNote = "Frozen due to refund/chargeback by $targetName: $safeReason".take(280)

        for (tx in buyerTxs) {
            val recipientUid = tx.creatorId.trim()
            when (tx.typeEnum()) {
                PointTransactionType.GIFT_PRO_PASS -> {
                    if (recipientUid.isNotBlank() && recipientUid != targetUserId) {
                        runCatching {
                            val recipRef = db.collection("users").document(recipientUid)
                            val recipSnap = recipRef.get().await()
                            if (recipSnap.exists() && recipSnap.getBoolean("proLifetime") != true) {
                                val oldExp = (recipSnap.get("proExpiresAtMillis") as? Number)?.toLong() ?: 0L
                                val newExp = (oldExp - UserProfile.PRO_DURATION_MILLIS).coerceAtLeast(0L)
                                val stillActive = newExp > nowMs
                                val curTier = recipSnap.getString("proTier").orEmpty().ifBlank { ProTier.PRO.name }
                                val recipUpdates = mapOf<String, Any>(
                                    "proMember" to stillActive,
                                    "proTier" to if (stillActive) curTier else ProTier.FREE.name,
                                    "proExpiresAtMillis" to if (stillActive) newExp else 0L,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                                recipRef.update(recipUpdates).await()
                                runCatching {
                                    val dirRef = db.collection("userDirectory").document(recipientUid)
                                    if (dirRef.get().await().exists()) {
                                        dirRef.update(recipUpdates).await()
                                    }
                                }
                            }
                            markTransactionFrozenAndRefunded(tx.id, actorUid, actorName, freezeNote, nowMs)
                            frozenGiftsCount += 1
                        }
                    }
                }
                PointTransactionType.GIFT_PTT_MINUTES,
                PointTransactionType.GIFT_VOICE_MINUTES -> {
                    val pack = MinutePackType.fromRaw(tx.postId)
                    if (pack != null && recipientUid.isNotBlank() && recipientUid != targetUserId) {
                        runCatching {
                            val recipRef = db.collection("users").document(recipientUid)
                            val recipSnap = recipRef.get().await()
                            if (recipSnap.exists()) {
                                val curPtt = (recipSnap.get("bonusPttSeconds") as? Number)?.toLong() ?: 0L
                                val curVoice = (recipSnap.get("bonusVoiceSeconds") as? Number)?.toLong() ?: 0L
                                val curColorUntil = (recipSnap.get("tempNameColorUntilMillis") as? Number)?.toLong() ?: 0L
                                val curVipUntil = (recipSnap.get("tempVipBadgeUntilMillis") as? Number)?.toLong() ?: 0L
                                val nextPtt = (curPtt - pack.bonusPttMinutes * 60L).coerceAtLeast(0L)
                                val nextVoice = (curVoice - pack.bonusVoiceMinutes * 60L).coerceAtLeast(0L)
                                val nextColorUntil = if (pack.includesCustomNameColorWeek) {
                                    val reduced = curColorUntil - MinutePackType.BONUS_PERK_DURATION_MS
                                    if (reduced > nowMs) reduced else 0L
                                } else curColorUntil
                                val nextVipUntil = if (pack.includesVipBadgeWeek) {
                                    val reduced = curVipUntil - MinutePackType.BONUS_PERK_DURATION_MS
                                    if (reduced > nowMs) reduced else 0L
                                } else curVipUntil
                                val recipUpdates = mutableMapOf<String, Any>(
                                    "bonusPttSeconds" to nextPtt,
                                    "bonusVoiceSeconds" to nextVoice,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                                if (pack.includesCustomNameColorWeek) {
                                    recipUpdates["tempNameColorUntilMillis"] = nextColorUntil
                                }
                                if (pack.includesVipBadgeWeek) {
                                    recipUpdates["tempVipBadgeUntilMillis"] = nextVipUntil
                                }
                                recipRef.update(recipUpdates).await()
                                runCatching {
                                    val dirRef = db.collection("userDirectory").document(recipientUid)
                                    if (dirRef.get().await().exists() && (pack.includesCustomNameColorWeek || pack.includesVipBadgeWeek)) {
                                        val dirUpdates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
                                        if (pack.includesCustomNameColorWeek) dirUpdates["tempNameColorUntilMillis"] = nextColorUntil
                                        if (pack.includesVipBadgeWeek) dirUpdates["tempVipBadgeUntilMillis"] = nextVipUntil
                                        dirRef.update(dirUpdates).await()
                                    }
                                }
                            }
                            markTransactionFrozenAndRefunded(tx.id, actorUid, actorName, freezeNote, nowMs)
                            frozenGiftsCount += 1
                        }
                    }
                }
                PointTransactionType.UNLOCK_DM,
                PointTransactionType.UNLOCK_PHOTO,
                PointTransactionType.SUBSCRIBE_CREATOR -> {
                    if (recipientUid.isNotBlank() && recipientUid != targetUserId) {
                        runCatching {
                            val earnedPtsToFreeze = when (tx.typeEnum()) {
                                PointTransactionType.SUBSCRIBE_CREATOR -> 3L
                                else -> 1L
                            }
                            if (tx.typeEnum() == PointTransactionType.UNLOCK_DM) {
                                val passRef = db.collection("dmAccessPasses").document("${targetUserId}_${recipientUid}")
                                if (passRef.get().await().exists()) {
                                    passRef.update(
                                        mapOf(
                                            "active" to false,
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        )
                                    ).await()
                                }
                                frozenPaidDmsCount += 1
                            } else if (tx.typeEnum() == PointTransactionType.SUBSCRIBE_CREATOR) {
                                val subRef = db.collection("creatorSubscriptions").document("${targetUserId}_${recipientUid}")
                                if (subRef.get().await().exists()) {
                                    subRef.update(
                                        mapOf(
                                            "active" to false,
                                            "expiresAtMillis" to 0L,
                                            "refunded" to true,
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        )
                                    ).await()
                                }
                                frozenGiftsCount += 1
                            } else {
                                frozenGiftsCount += 1
                            }
                            val recipRef = db.collection("users").document(recipientUid)
                            val recipSnap = recipRef.get().await()
                            if (recipSnap.exists()) {
                                val curPts = (recipSnap.get("pointsBalance") as? Number)?.toLong() ?: 0L
                                val curFrozen = (recipSnap.get("frozenPointsBalance") as? Number)?.toLong() ?: 0L
                                val movePts = minOf(curPts, earnedPtsToFreeze).coerceAtLeast(0L)
                                if (movePts > 0L) {
                                    recipRef.update(
                                        mapOf(
                                            "pointsBalance" to (curPts - movePts).coerceAtLeast(0L),
                                            "frozenPointsBalance" to (curFrozen + movePts),
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        )
                                    ).await()
                                    frozenRecipientPoints += movePts
                                }
                            }
                            markTransactionFrozenAndRefunded(tx.id, actorUid, actorName, freezeNote, nowMs)
                        }
                    }
                }
                else -> Unit
            }
        }

        val shouldFlagBuyer = shouldForceFlagBuyer || frozenGiftsCount > 0 || frozenPaidDmsCount > 0
        runCatching {
            val buyerRef = db.collection("users").document(targetUserId)
            val buyerSnap = buyerRef.get().await()
            if (buyerSnap.exists()) {
                val curPts = (buyerSnap.get("pointsBalance") as? Number)?.toLong() ?: 0L
                val curFrozen = (buyerSnap.get("frozenPointsBalance") as? Number)?.toLong() ?: 0L
                val prevAbuseCount = (buyerSnap.get("refundAbuseCount") as? Number)?.toInt() ?: 0
                val ptsToFreeze = when {
                    pointsToClawBack > 0L -> minOf(curPts, pointsToClawBack)
                    shouldFlagBuyer -> curPts
                    else -> 0L
                }.coerceAtLeast(0L)
                clawedBackBuyerPts = ptsToFreeze

                val buyerUpdates = mutableMapOf<String, Any>(
                    "lastPlaySubOrderId" to "",
                    "lastPlaySubProductId" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (ptsToFreeze > 0L) {
                    buyerUpdates["pointsBalance"] = (curPts - ptsToFreeze).coerceAtLeast(0L)
                    buyerUpdates["frozenPointsBalance"] = curFrozen + ptsToFreeze
                }
                if (shouldFlagBuyer) {
                    val flagDetail = buildString {
                        append(safeReason)
                        if (ptsToFreeze > 0L) append(" • $ptsToFreeze pts frozen")
                        if (frozenGiftsCount > 0) append(" • $frozenGiftsCount gift(s) frozen")
                        if (frozenPaidDmsCount > 0) append(" • $frozenPaidDmsCount paid DM(s) frozen")
                    }.take(300)
                    buyerUpdates["walletFrozen"] = true
                    buyerUpdates["refundAbuseFlagged"] = true
                    buyerUpdates["refundAbuseReason"] = flagDetail
                    buyerUpdates["refundAbuseFlaggedAtMillis"] = nowMs
                    buyerUpdates["refundAbuseCount"] = prevAbuseCount + 1
                }
                buyerRef.update(buyerUpdates).await()
            }
        }

        return RefundClawbackSummary(
            targetUserId = targetUserId,
            targetName = targetName,
            clawedBackBuyerPoints = clawedBackBuyerPts,
            membershipRevoked = true,
            frozenGiftsCount = frozenGiftsCount,
            frozenPaidDmsCount = frozenPaidDmsCount,
            frozenRecipientPoints = frozenRecipientPoints,
            flaggedForAbuse = shouldFlagBuyer
        )
    }

    /**
     * Admin Billing action: Log a Google Play Console refund or chargeback for a user,
     * immediately revoking VOX/VIP Pro, freezing remaining Points and downstream gifted perks/paid DMs,
     * and flagging the account in Admin Billing.
     */
    suspend fun processGooglePlayRefundOrChargeback(
        targetUserId: String,
        targetName: String,
        playOrderId: String,
        refundedAmountCents: Long,
        pointsToClawBack: Long,
        reason: String,
        adminName: String,
        adminTier: StaffTier
    ): Result<RefundClawbackSummary> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val reportRef = db.collection("refundReports").document()
        return try {
            require(adminTier == StaffTier.ADMIN || adminTier == StaffTier.SUPPORT) {
                "Only App Admins and Support Staff can log Google Play chargeback clawbacks."
            }
            val cleanUid = targetUserId.trim()
            require(cleanUid.isNotBlank()) { "Select a user account to claw back." }
            val safeTargetName = targetName.trim().ifBlank { "Member" }.take(40)
            val safeAdminName = adminName.trim().ifBlank { "Admin" }.take(40)
            val cleanOrderId = playOrderId.trim().take(128)
            val cleanReason = reason.trim()
                .ifBlank {
                    if (cleanOrderId.isNotBlank()) "Google Play refund/chargeback ($cleanOrderId)"
                    else "Google Play refund / chargeback"
                }
                .take(300)
            val safeAmountCents = refundedAmountCents.coerceIn(0L, 100_000_000L)
            val safePoints = pointsToClawBack.coerceIn(0L, 100_000L)
            val nowMs = System.currentTimeMillis()

            var membershipRevoked = false
            val userRef = db.collection("users").document(cleanUid)
            val userSnap = userRef.get().await()
            if (userSnap.exists()) {
                val hadPro = userSnap.getBoolean("proMember") == true ||
                    userSnap.getBoolean("proLifetime") == true ||
                    ((userSnap.get("proExpiresAtMillis") as? Number)?.toLong() ?: 0L) > nowMs
                userRef.update(
                    mapOf(
                        "proMember" to false,
                        "proTier" to ProTier.FREE.name,
                        "proExpiresAtMillis" to 0L,
                        "proLifetime" to false,
                        "customNameColorHex" to "",
                        "lastPlaySubOrderId" to "",
                        "lastPlaySubProductId" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                membershipRevoked = hadPro
                runCatching {
                    val dirRef = db.collection("userDirectory").document(cleanUid)
                    if (dirRef.get().await().exists()) {
                        dirRef.update(
                            mapOf(
                                "proMember" to false,
                                "proTier" to ProTier.FREE.name,
                                "proExpiresAtMillis" to 0L,
                                "proLifetime" to false,
                                "customNameColorHex" to "",
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }

            var matchedTxId = ""
            var lookbackStartMs = nowMs - 30L * 24L * 60L * 60L * 1000L
            if (cleanOrderId.isNotBlank()) {
                runCatching {
                    val primary = db.collection("pointTransactions")
                        .whereEqualTo("buyerId", cleanUid)
                        .get()
                        .await()
                        .toObjects(PointTransaction::class.java)
                        .firstOrNull { it.playOrderId.equals(cleanOrderId, ignoreCase = true) }
                    if (primary != null && primary.id.isNotBlank()) {
                        matchedTxId = primary.id
                        primary.createdAt?.toDate()?.time?.let { createdMs ->
                            lookbackStartMs = (createdMs - 5L * 60_000L).coerceAtLeast(0L)
                        }
                        if (!primary.refunded) {
                            markTransactionFrozenAndRefunded(primary.id, uid, safeAdminName, cleanReason, nowMs)
                        }
                    }
                }
            }

            val summary = runStaffDownstreamClawbackAndFreeze(
                targetUserId = cleanUid,
                targetName = safeTargetName,
                pointsToClawBack = safePoints,
                sinceTimestampMs = lookbackStartMs,
                shouldForceFlagBuyer = true,
                reason = cleanReason,
                actorUid = uid,
                actorName = safeAdminName,
                nowMs = nowMs
            ).copy(membershipRevoked = membershipRevoked, reportId = reportRef.id)

            val itemLabel = if (cleanOrderId.isNotBlank()) {
                "Play Refund/Chargeback ($cleanOrderId)".take(100)
            } else {
                "Google Play Refund / Chargeback"
            }
            val batch = db.batch()
            batch.set(
                reportRef,
                mapOf(
                    "targetUserId" to cleanUid,
                    "targetName" to safeTargetName,
                    "refundType" to RefundType.GOOGLE_PLAY_CHARGEBACK.name,
                    "itemLabel" to itemLabel,
                    "amountCents" to safeAmountCents,
                    "transactionId" to matchedTxId,
                    "subscriptionId" to "",
                    "membershipRevoked" to membershipRevoked,
                    "reason" to cleanReason,
                    "issuedById" to uid,
                    "issuedByName" to safeAdminName,
                    "issuedByTier" to adminTier.name,
                    "reportedToAdmins" to true,
                    "acknowledgedByAdmin" to false,
                    "acknowledgedByAdminName" to "",
                    "clawbackExecuted" to true,
                    "clawedBackPoints" to (summary.clawedBackBuyerPoints + summary.frozenRecipientPoints),
                    "frozenGiftsCount" to summary.frozenGiftsCount,
                    "frozenPaidDmsCount" to summary.frozenPaidDmsCount,
                    "flaggedForAbuse" to true,
                    "playOrderId" to cleanOrderId,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val notifRef = db.collection("adminNotifications").document()
            val details = buildString {
                append("$safeTargetName flagged for Google Play refund/chargeback")
                if (cleanOrderId.isNotBlank()) append(" ($cleanOrderId)")
                append(": ${summary.clawedBackBuyerPoints} buyer pts frozen, ")
                append("${summary.frozenGiftsCount} gift(s) clawed back, ")
                append("${summary.frozenPaidDmsCount} paid DM(s) frozen.")
            }.take(500)
            batch.set(
                notifRef,
                mapOf(
                    "type" to AdminNotificationType.PLAY_REFUND_CHARGEBACK_CLAWBACK.name,
                    "title" to "Play Chargeback Clawback: $safeTargetName".take(120),
                    "message" to details,
                    "createdById" to uid,
                    "createdByName" to safeAdminName,
                    "targetUserId" to cleanUid,
                    "targetName" to safeTargetName,
                    "referenceId" to reportRef.id,
                    "countValue" to (1 + summary.frozenGiftsCount + summary.frozenPaidDmsCount).coerceAtMost(100_000),
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(summary)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Automatically invoked when Google Play Billing returns OK on queryPurchasesAsync(SUBS)
     * and a previously Play-purchased active VOX Pro / VIP Pro subscription is no longer entitled
     * before its local expiry (Google Play refund, revocation, or chargeback).
     */
    suspend fun handleGooglePlaySubscriptionRevoked(
        revokedProductId: String,
        revokedOrderId: String,
        userName: String
    ): Result<RefundClawbackSummary> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            val profile = snap.toObject(UserProfile::class.java)
                ?: return Result.failure(IllegalStateException("Profile not found"))
            val nowMs = System.currentTimeMillis()
            if (profile.proLifetime || !profile.proMember || profile.proExpiresAtMillis <= nowMs) {
                return Result.success(RefundClawbackSummary(targetUserId = uid, targetName = userName))
            }
            val cleanOrder = revokedOrderId.trim().take(128)
            val safeName = userName.trim().ifBlank { profile.displayName.ifBlank { "Member" } }.take(40)
            val reason = buildString {
                append("Auto-detected Google Play subscription refund/revocation ($revokedProductId")
                if (cleanOrder.isNotBlank()) append(", order $cleanOrder")
                append(")")
            }.take(300)

            val recentWindowMs = nowMs - 14L * 24L * 60L * 60L * 1000L
            val recentTxs = runCatching {
                db.collection("pointTransactions")
                    .whereEqualTo("buyerId", uid)
                    .get()
                    .await()
                    .toObjects(PointTransaction::class.java)
                    .filter { !it.refunded && !it.frozen && (it.createdAt?.toDate()?.time ?: nowMs) >= recentWindowMs }
            }.getOrDefault(emptyList())

            val recentGifts = recentTxs.filter {
                it.typeEnum() in setOf(
                    PointTransactionType.GIFT_PRO_PASS,
                    PointTransactionType.GIFT_PTT_MINUTES,
                    PointTransactionType.GIFT_VOICE_MINUTES
                )
            }
            val recentPaidDms = recentTxs.filter { it.typeEnum() == PointTransactionType.UNLOCK_DM }

            var frozenDmCount = 0
            recentPaidDms.forEach { tx ->
                if (tx.creatorId.isNotBlank()) {
                    runCatching {
                        val passRef = db.collection("dmAccessPasses").document("${uid}_${tx.creatorId}")
                        if (passRef.get().await().exists()) {
                            passRef.update(
                                mapOf(
                                    "active" to false,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                            frozenDmCount += 1
                        }
                    }
                }
            }

            val freezePts = profile.pointsBalance.coerceAtLeast(0L)
            val nextFrozenPts = profile.frozenPointsBalance.coerceAtLeast(0L) + freezePts
            val nextAbuseCount = profile.refundAbuseCount + 1
            val reportRef = db.collection("refundReports").document()
            val notifRef = db.collection("adminNotifications").document()
            val dirRef = db.collection("userDirectory").document(uid)
            val dirExists = runCatching { dirRef.get().await().exists() }.getOrDefault(false)
            val tier = ProTier.fromProductId(revokedProductId)

            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "proMember" to false,
                    "proTier" to ProTier.FREE.name,
                    "proExpiresAtMillis" to 0L,
                    "proLifetime" to false,
                    "customNameColorHex" to "",
                    "lastPlaySubOrderId" to "",
                    "lastPlaySubProductId" to "",
                    "pointsBalance" to 0L,
                    "frozenPointsBalance" to nextFrozenPts,
                    "walletFrozen" to true,
                    "refundAbuseFlagged" to true,
                    "refundAbuseReason" to reason,
                    "refundAbuseFlaggedAtMillis" to nowMs,
                    "refundAbuseCount" to nextAbuseCount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (dirExists) {
                batch.update(
                    dirRef,
                    mapOf(
                        "proMember" to false,
                        "proTier" to ProTier.FREE.name,
                        "proExpiresAtMillis" to 0L,
                        "proLifetime" to false,
                        "customNameColorHex" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                reportRef,
                mapOf(
                    "targetUserId" to uid,
                    "targetName" to safeName,
                    "refundType" to RefundType.GOOGLE_PLAY_CHARGEBACK.name,
                    "itemLabel" to "${tier.label} (Play Revoked/Refunded)".take(100),
                    "amountCents" to tier.priceCents,
                    "transactionId" to "",
                    "subscriptionId" to "",
                    "membershipRevoked" to true,
                    "reason" to reason,
                    "issuedById" to uid,
                    "issuedByName" to safeName,
                    "issuedByTier" to StaffTier.USER.name,
                    "reportedToAdmins" to true,
                    "acknowledgedByAdmin" to false,
                    "acknowledgedByAdminName" to "",
                    "clawbackExecuted" to true,
                    "clawedBackPoints" to freezePts,
                    "frozenGiftsCount" to recentGifts.size,
                    "frozenPaidDmsCount" to frozenDmCount,
                    "flaggedForAbuse" to true,
                    "playOrderId" to cleanOrder,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                notifRef,
                mapOf(
                    "type" to AdminNotificationType.PLAY_REFUND_CHARGEBACK_CLAWBACK.name,
                    "title" to "Auto-Flagged Play Refund: $safeName".take(120),
                    "message" to "$safeName's ${tier.label} Google Play subscription was refunded/revoked before expiry. Wallet frozen ($freezePts pts held), $frozenDmCount paid DM pass(es) disabled, ${recentGifts.size} recent gift(s) flagged for Admin Billing clawback.".take(500),
                    "createdById" to uid,
                    "createdByName" to safeName,
                    "targetUserId" to uid,
                    "targetName" to safeName,
                    "referenceId" to reportRef.id,
                    "countValue" to (1 + recentGifts.size + frozenDmCount).coerceAtMost(100_000),
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            Result.success(
                RefundClawbackSummary(
                    targetUserId = uid,
                    targetName = safeName,
                    clawedBackBuyerPoints = freezePts,
                    membershipRevoked = true,
                    frozenGiftsCount = recentGifts.size,
                    frozenPaidDmsCount = frozenDmCount,
                    flaggedForAbuse = true,
                    reportId = reportRef.id
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Admin-only resolution: clears refundAbuseFlagged & walletFrozen on an account,
     * either forfeiting frozenPointsBalance or restoring them to pointsBalance.
     */
    suspend fun resolveRefundAbuseFlag(
        targetUserId: String,
        restoreFrozenPoints: Boolean,
        adminTier: StaffTier
    ): Result<String> {
        auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanUid = targetUserId.trim()
        return try {
            require(adminTier == StaffTier.ADMIN) {
                "Only App Admins can clear refund abuse flags or unfreeze wallets."
            }
            val userRef = db.collection("users").document(cleanUid)
            val snap = userRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("User account not found."))
            }
            val curPts = (snap.get("pointsBalance") as? Number)?.toLong() ?: 0L
            val curFrozen = (snap.get("frozenPointsBalance") as? Number)?.toLong() ?: 0L
            val displayName = snap.getString("displayName").orEmpty().ifBlank { "Member" }
            val nextPts = if (restoreFrozenPoints) curPts + curFrozen else curPts
            userRef.update(
                mapOf(
                    "pointsBalance" to nextPts,
                    "frozenPointsBalance" to 0L,
                    "walletFrozen" to false,
                    "refundAbuseFlagged" to false,
                    "refundAbuseReason" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val summary = if (restoreFrozenPoints && curFrozen > 0L) {
                "Cleared flag for $displayName, unfroze wallet, and restored $curFrozen pts."
            } else if (curFrozen > 0L) {
                "Cleared flag for $displayName, unfroze wallet, and forfeited $curFrozen frozen pts."
            } else {
                "Cleared refund flag and unfroze wallet for $displayName."
            }
            Result.success(summary)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun markTransactionFrozenAndRefunded(
        txId: String,
        actorUid: String,
        actorName: String,
        reason: String,
        nowMs: Long
    ) {
        if (txId.isBlank()) return
        db.collection("pointTransactions").document(txId).update(
            mapOf(
                "refunded" to true,
                "refundedAtMillis" to nowMs,
                "refundedById" to actorUid,
                "refundedByName" to actorName,
                "refundReason" to reason,
                "frozen" to true,
                "frozenReason" to reason
            )
        ).await()
    }
}
