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
}
