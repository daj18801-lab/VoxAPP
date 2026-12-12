package com.example

import com.example.data.DirectoryEntry
import com.example.data.MinutePackCategory
import com.example.data.MinutePackType
import com.example.data.PointTransactionType
import com.example.data.ProTier
import com.example.data.StaffTier
import com.example.data.UsageLimitType
import com.example.data.UserProfile
import com.example.media.UsageQuotaManager
import com.example.media.UsageQuotaSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class MinutePacksAndQuotaTest {

    @Test
    fun minutePackCatalog_matchesExactPricingAndPerks() {
        val pttPacks = MinutePackType.pttPacks()
        assertEquals(3, pttPacks.size)

        assertEquals(100L, MinutePackType.PTT_100.bonusPttMinutes)
        assertEquals(0L, MinutePackType.PTT_100.bonusVoiceMinutes)
        assertEquals(3L, MinutePackType.PTT_100.pointsCost)
        assertEquals("$3", MinutePackType.PTT_100.priceLabel)
        assertFalse(MinutePackType.PTT_100.includesCustomNameColorWeek)
        assertFalse(MinutePackType.PTT_100.includesVipBadgeWeek)

        assertEquals(200L, MinutePackType.PTT_200.bonusPttMinutes)
        assertEquals(0L, MinutePackType.PTT_200.bonusVoiceMinutes)
        assertEquals(5L, MinutePackType.PTT_200.pointsCost)
        assertEquals("$5", MinutePackType.PTT_200.priceLabel)
        assertFalse(MinutePackType.PTT_200.includesCustomNameColorWeek)
        assertFalse(MinutePackType.PTT_200.includesVipBadgeWeek)

        assertEquals(500L, MinutePackType.PTT_500_VIP.bonusPttMinutes)
        assertEquals(100L, MinutePackType.PTT_500_VIP.bonusVoiceMinutes)
        assertEquals(10L, MinutePackType.PTT_500_VIP.pointsCost)
        assertEquals("$10", MinutePackType.PTT_500_VIP.priceLabel)
        assertTrue(MinutePackType.PTT_500_VIP.includesCustomNameColorWeek)
        assertTrue(MinutePackType.PTT_500_VIP.includesVipBadgeWeek)

        val voicePacks = MinutePackType.voicePacks()
        assertEquals(3, voicePacks.size)

        assertEquals(100L, MinutePackType.VOICE_100.bonusVoiceMinutes)
        assertEquals(0L, MinutePackType.VOICE_100.bonusPttMinutes)
        assertEquals(3L, MinutePackType.VOICE_100.pointsCost)
        assertEquals("$3", MinutePackType.VOICE_100.priceLabel)
        assertFalse(MinutePackType.VOICE_100.includesCustomNameColorWeek)
        assertFalse(MinutePackType.VOICE_100.includesVipBadgeWeek)

        assertEquals(200L, MinutePackType.VOICE_200.bonusVoiceMinutes)
        assertEquals(0L, MinutePackType.VOICE_200.bonusPttMinutes)
        assertEquals(5L, MinutePackType.VOICE_200.pointsCost)
        assertEquals("$5", MinutePackType.VOICE_200.priceLabel)

        assertEquals(500L, MinutePackType.VOICE_500_COLOR.bonusVoiceMinutes)
        assertEquals(100L, MinutePackType.VOICE_500_COLOR.bonusPttMinutes)
        assertEquals(10L, MinutePackType.VOICE_500_COLOR.pointsCost)
        assertEquals("$10", MinutePackType.VOICE_500_COLOR.priceLabel)
        assertTrue(MinutePackType.VOICE_500_COLOR.includesCustomNameColorWeek)
        assertFalse(MinutePackType.VOICE_500_COLOR.includesVipBadgeWeek)

        assertEquals(MinutePackCategory.PTT, MinutePackType.PTT_500_VIP.category)
        assertEquals(MinutePackCategory.VOICE, MinutePackType.VOICE_500_COLOR.category)
    }

    @Test
    fun temporaryWeekPerks_unlockCustomNameColorAndVipBadgeUntilExpiry() {
        val now = 1_700_000_000_000L
        val futureWeek = now + 7L * 24L * 60L * 60L * 1000L
        val pastTime = now - 60_000L

        val activeUser = UserProfile(
            userId = "u1",
            bonusPttSeconds = 6000L,
            bonusVoiceSeconds = 3000L,
            tempNameColorUntilMillis = futureWeek,
            tempVipBadgeUntilMillis = futureWeek
        )
        assertEquals(100L, activeUser.bonusPttMinutesRemaining())
        assertEquals(50L, activeUser.bonusVoiceMinutesRemaining())
        assertTrue(activeUser.hasTempNameColorPerk(now))
        assertTrue(activeUser.hasTempVipBadgePerk(now))
        assertTrue(activeUser.canChooseVipProNameColor(StaffTier.USER, now))
        assertTrue(activeUser.hasVipProfileBadge(StaffTier.USER, now))

        val expiredUser = activeUser.copy(
            tempNameColorUntilMillis = pastTime,
            tempVipBadgeUntilMillis = pastTime
        )
        assertFalse(expiredUser.hasTempNameColorPerk(now))
        assertFalse(expiredUser.hasTempVipBadgePerk(now))
        assertFalse(expiredUser.canChooseVipProNameColor(StaffTier.USER, now))
        assertFalse(expiredUser.hasVipProfileBadge(StaffTier.USER, now))

        val activeEntry = DirectoryEntry(
            userId = "u1",
            tempNameColorUntilMillis = futureWeek,
            tempVipBadgeUntilMillis = futureWeek
        )
        assertTrue(activeEntry.canUseVipProNameColor(now))
        assertTrue(activeEntry.hasVipProfileBadge(now))
        assertFalse(activeEntry.copy(tempVipBadgeUntilMillis = pastTime).hasVipProfileBadge(now))
    }

    @Test
    fun usageQuotaSnapshot_andPopup24HourSuppression_workAsExpected() {
        val freePttLimitMin = ProTier.FREE.pttMonthlyLimitMinutes ?: 0
        val freeVoiceMonthLimitMin = ProTier.FREE.voiceMonthlyLimitMinutes ?: 0
        val snapshot = UsageQuotaSnapshot(
            proTier = ProTier.FREE,
            staffTier = StaffTier.USER,
            pttMonthSec = freePttLimitMin * 60L,
            bonusPttSec = 6000L,
            voiceMonthSec = freeVoiceMonthLimitMin * 60L,
            bonusVoiceSec = 12000L
        )
        assertEquals(100, snapshot.pttRemainingMin())
        assertEquals(200, snapshot.voiceMonthRemainingMin())

        assertEquals("PTT", UsageQuotaManager.suppressBucketKey(UsageLimitType.PTT_MONTHLY))
        assertEquals("VOICE", UsageQuotaManager.suppressBucketKey(UsageLimitType.VOICE_DAILY))
        assertEquals("VOICE", UsageQuotaManager.suppressBucketKey(UsageLimitType.VOICE_MONTHLY))

        val now = 1_700_000_000_000L
        val suppressedUntil = now + UsageQuotaManager.SUPPRESS_DURATION_MS
        assertTrue(UsageQuotaManager.isSuppressedUntil(suppressedUntil, now + 1000L))
        assertFalse(UsageQuotaManager.isSuppressedUntil(suppressedUntil, suppressedUntil + 1L))
        assertFalse(UsageQuotaManager.isSuppressedUntil(0L, now))

        assertTrue(PointTransactionType.BUY_PTT_MINUTES.isMinutePackTransaction())
        assertTrue(PointTransactionType.BUY_VOICE_MINUTES.isMinutePackTransaction())
        assertTrue(PointTransactionType.GIFT_PTT_MINUTES.isMinutePackTransaction())
        assertTrue(PointTransactionType.GIFT_VOICE_MINUTES.isMinutePackTransaction())
        assertFalse(PointTransactionType.BUY_POINTS.isMinutePackTransaction())
    }

    @Test
    fun voiceNoteTierLimits_matchExactDurationAndMonthlyQuotas() {
        val now = 1_700_000_000_000L
        val futurePro = now + 30L * 24L * 60L * 60L * 1000L

        // ProTier enum defaults
        assertEquals(15, ProTier.FREE.voiceNoteMaxDurationSeconds)
        assertEquals(500, ProTier.FREE.voiceNoteMonthlyLimit)
        assertEquals(60, ProTier.PRO.voiceNoteMaxDurationSeconds)
        assertEquals(1500, ProTier.PRO.voiceNoteMonthlyLimit)
        assertEquals(120, ProTier.VIP_PRO.voiceNoteMaxDurationSeconds)
        assertEquals(null, ProTier.VIP_PRO.voiceNoteMonthlyLimit)

        // Free user: 15s max, 500/month
        val freeUser = UserProfile(userId = "u_free")
        assertEquals(15, freeUser.voiceNoteMaxDurationSeconds(StaffTier.USER, now))
        assertEquals(500, freeUser.voiceNoteMonthlyLimit(StaffTier.USER, now))

        // VOX Pro user: 60s max, 1500/month
        val proUser = UserProfile(
            userId = "u_pro",
            proMember = true,
            proTier = ProTier.PRO.name,
            proExpiresAtMillis = futurePro
        )
        assertEquals(60, proUser.voiceNoteMaxDurationSeconds(StaffTier.USER, now))
        assertEquals(1500, proUser.voiceNoteMonthlyLimit(StaffTier.USER, now))

        // VIP Pro user: 120s max, unlimited monthly
        val vipProUser = UserProfile(
            userId = "u_vip",
            proMember = true,
            proTier = ProTier.VIP_PRO.name,
            proExpiresAtMillis = futurePro
        )
        assertEquals(120, vipProUser.voiceNoteMaxDurationSeconds(StaffTier.USER, now))
        assertEquals(null, vipProUser.voiceNoteMonthlyLimit(StaffTier.USER, now))

        // Support Staff & Admins: unlimited duration & unlimited monthly count
        assertEquals(null, freeUser.voiceNoteMaxDurationSeconds(StaffTier.SUPPORT, now))
        assertEquals(null, freeUser.voiceNoteMonthlyLimit(StaffTier.SUPPORT, now))
        assertEquals(null, freeUser.voiceNoteMaxDurationSeconds(StaffTier.ADMIN, now))
        assertEquals(null, freeUser.voiceNoteMonthlyLimit(StaffTier.ADMIN, now))

        // UsageQuotaSnapshot math & suppression bucket
        val freeSnap = UsageQuotaSnapshot(
            proTier = ProTier.FREE,
            staffTier = StaffTier.USER,
            voiceNotesMonthCount = 499
        )
        assertEquals(15, freeSnap.voiceNoteMaxDurationSec)
        assertEquals(500, freeSnap.voiceNotesMonthlyLimit)
        assertEquals(1, freeSnap.voiceNotesRemaining())
        assertEquals(0, freeSnap.copy(voiceNotesMonthCount = 500).voiceNotesRemaining())

        val proSnap = UsageQuotaSnapshot(
            proTier = ProTier.PRO,
            staffTier = StaffTier.USER,
            voiceNotesMonthCount = 1499
        )
        assertEquals(60, proSnap.voiceNoteMaxDurationSec)
        assertEquals(1500, proSnap.voiceNotesMonthlyLimit)
        assertEquals(1, proSnap.voiceNotesRemaining())

        val vipSnap = UsageQuotaSnapshot(
            proTier = ProTier.VIP_PRO,
            staffTier = StaffTier.USER,
            voiceNotesMonthCount = 5000
        )
        assertEquals(120, vipSnap.voiceNoteMaxDurationSec)
        assertEquals(null, vipSnap.voiceNotesMonthlyLimit)
        assertEquals(null, vipSnap.voiceNotesRemaining())

        val staffSnap = UsageQuotaSnapshot(
            proTier = ProTier.FREE,
            staffTier = StaffTier.SUPPORT,
            voiceNotesMonthCount = 9999
        )
        assertEquals(null, staffSnap.voiceNoteMaxDurationSec)
        assertEquals(null, staffSnap.voiceNotesMonthlyLimit)
        assertEquals(null, staffSnap.voiceNotesRemaining())

        assertEquals("VOICE_NOTES", UsageQuotaManager.suppressBucketKey(UsageLimitType.VOICE_NOTE_MONTHLY))
    }
}
