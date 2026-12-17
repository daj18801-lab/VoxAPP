package com.example

import com.example.data.DirectoryEntry
import com.example.data.PresenceStatus
import com.example.data.formatLastSeenMinutesAgo
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class PresenceTrackingUnitTest {

    @Test
    fun formatLastSeenMinutesAgo_formatsSingularAndPluralMinutes() {
        val base = 1_700_000_000_000L
        assertEquals("last seen 0 minutes ago", formatLastSeenMinutesAgo(base, base))
        assertEquals("last seen 1 minute ago", formatLastSeenMinutesAgo(base, base + 60_000L))
        assertEquals("last seen 15 minutes ago", formatLastSeenMinutesAgo(base, base + 15L * 60_000L))
    }

    @Test
    fun backgroundOnlineAndScreenOff15MinIdle_transitionAndRecovery() {
        val now = 1_700_000_000_000L
        val screenOffAt = now - 15L * 60_000L
        val recentHeartbeat = Timestamp(Date(now - 90_000L))

        val backgroundOnlineEntry = DirectoryEntry(
            userId = "u1",
            online = true,
            appearanceStatus = PresenceStatus.ONLINE.name,
            autoIdle = false,
            idleSinceMillis = 0L,
            lastActiveAt = recentHeartbeat
        )
        assertTrue(backgroundOnlineEntry.isCurrentlyOnline(now))
        assertEquals(PresenceStatus.ONLINE, backgroundOnlineEntry.displayedStatusFor(false, now))
        assertEquals(PresenceStatus.ONLINE, backgroundOnlineEntry.displayedStatusFor(true, now))
        assertNull(backgroundOnlineEntry.idleLastSeenText(false, now))

        val autoIdleEntry = backgroundOnlineEntry.copy(
            autoIdle = true,
            idleSinceMillis = screenOffAt
        )
        assertEquals(PresenceStatus.IDLE, autoIdleEntry.displayedStatusFor(false, now))
        assertEquals(PresenceStatus.IDLE, autoIdleEntry.displayedStatusFor(true, now))
        assertEquals("last seen 15 minutes ago", autoIdleEntry.idleLastSeenText(false, now))
        assertEquals("last seen 15 minutes ago", autoIdleEntry.idleLastSeenText(true, now))

        val reopenedScreenEntry = autoIdleEntry.copy(
            autoIdle = false,
            idleSinceMillis = 0L
        )
        assertEquals(PresenceStatus.ONLINE, reopenedScreenEntry.displayedStatusFor(false, now))
        assertNull(reopenedScreenEntry.idleLastSeenText(false, now))
    }

    @Test
    fun closedApp_marksOfflineImmediatelyEvenIfAutoIdleWasSet() {
        val now = 1_700_000_000_000L
        val closedEntry = DirectoryEntry(
            userId = "u1",
            online = false,
            appearanceStatus = PresenceStatus.ONLINE.name,
            autoIdle = true,
            idleSinceMillis = now - 20L * 60_000L,
            lastActiveAt = Timestamp(Date(now - 5_000L))
        )
        assertFalse(closedEntry.isCurrentlyOnline(now))
        assertEquals(PresenceStatus.OFFLINE, closedEntry.displayedStatusFor(false, now))
        assertEquals(PresenceStatus.OFFLINE, closedEntry.displayedStatusFor(true, now))
        assertNull(closedEntry.idleLastSeenText(false, now))
    }

    @Test
    fun manualSettingsIdleOrOffline_voidsAutomaticTransitionsForRegularUsers() {
        val now = 1_700_000_000_000L
        val recentHeartbeat = Timestamp(Date(now - 30_000L))

        val manualIdle = DirectoryEntry(
            userId = "u1",
            online = true,
            appearanceStatus = PresenceStatus.IDLE.name,
            autoIdle = false,
            idleSinceMillis = now - 120_000L,
            lastActiveAt = recentHeartbeat
        )
        assertEquals(PresenceStatus.IDLE, manualIdle.displayedStatusFor(viewerIsStaff = false, nowMillis = now))
        assertEquals(PresenceStatus.ONLINE, manualIdle.displayedStatusFor(viewerIsStaff = true, nowMillis = now))
        assertEquals("last seen 2 minutes ago", manualIdle.idleLastSeenText(viewerIsStaff = false, nowMillis = now))
        assertEquals("last seen 2 minutes ago", manualIdle.idleLastSeenText(viewerIsStaff = true, nowMillis = now))

        val manualOffline = manualIdle.copy(
            appearanceStatus = PresenceStatus.OFFLINE.name,
            idleSinceMillis = 0L
        )
        assertEquals(PresenceStatus.OFFLINE, manualOffline.displayedStatusFor(viewerIsStaff = false, nowMillis = now))
        assertEquals(PresenceStatus.ONLINE, manualOffline.displayedStatusFor(viewerIsStaff = true, nowMillis = now))
        assertNull(manualOffline.idleLastSeenText(viewerIsStaff = false, nowMillis = now))
    }

    @Test
    fun formatLastSeenAgo_andOfflineLastSeenText_formatsRelativeTimesAndStaleOnlineFallback() {
        val now = 1_700_000_000_000L
        assertEquals("Last seen just now", com.example.data.formatLastSeenAgo(now - 20_000L, now))
        assertEquals("Last seen 5m ago", com.example.data.formatLastSeenAgo(now - 5L * 60_000L, now))
        assertEquals("Last seen 2h ago", com.example.data.formatLastSeenAgo(now - 2L * 3_600_000L, now))
        assertEquals("Last seen Yesterday", com.example.data.formatLastSeenAgo(now - 26L * 3_600_000L, now))
        assertEquals("Last seen 3d ago", com.example.data.formatLastSeenAgo(now - 3L * 24L * 3_600_000L, now))

        val staleOnlineWithoutLastActive = DirectoryEntry(
            userId = "u2",
            online = true,
            lastActiveAt = null,
            updatedAt = Timestamp(Date(now - 2L * 3_600_000L))
        )
        assertFalse(staleOnlineWithoutLastActive.isCurrentlyOnline(now))
        assertEquals(PresenceStatus.OFFLINE, staleOnlineWithoutLastActive.displayedStatusFor(false, now))
        assertEquals("Last seen 2h ago", staleOnlineWithoutLastActive.lastSeenText(false, now))
    }
}
