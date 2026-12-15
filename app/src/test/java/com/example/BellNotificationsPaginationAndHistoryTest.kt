package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.notifications.BELL_NOTIFICATIONS_PAGE_SIZE
import com.example.notifications.DirectMessageNotificationHelper
import com.example.notifications.DirectMessageNotificationPrefs
import com.example.notifications.PostActivityNotificationEvent
import com.example.notifications.computeHistoricalSilentSeenIds
import com.example.notifications.mergeBellNotifications
import com.example.notifications.paginateBellNotifications
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BellNotificationsPaginationAndHistoryTest {

    private val testUid = "bell_test_user_42"

    @Before
    fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        DirectMessageNotificationHelper.clearPostActivities(ctx, testUid)
        DirectMessageNotificationHelper.clearInMemoryBellState()
    }

    @After
    fun tearDown() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        DirectMessageNotificationHelper.clearPostActivities(ctx, testUid)
        DirectMessageNotificationHelper.clearInMemoryBellState()
    }

    private fun makeEvent(
        id: String,
        ts: Long,
        actorName: String = "Alex",
        title: String = "$actorName liked your post"
    ) = PostActivityNotificationEvent(
        id = id,
        postId = "post_1",
        actorId = "actor_1",
        actorName = actorName,
        title = title,
        body = "Tap to view",
        badgeEmoji = "❤️",
        isPicture = false,
        timestampMillis = ts
    )

    @Test
    fun pagination_loadsTenAtATime_andAdvancesUntilAllLoaded() {
        val all = (1..25).map { idx ->
            makeEvent(id = "notif_$idx", ts = 1_000_000L - idx * 1_000L)
        }

        val page1 = paginateBellNotifications(all, visibleLimit = BELL_NOTIFICATIONS_PAGE_SIZE)
        assertEquals(10, page1.displayedItems.size)
        assertEquals(25, page1.totalCount)
        assertTrue(page1.hasMore)
        assertEquals(20, page1.nextVisibleLimit)
        assertEquals("notif_1", page1.displayedItems.first().id)
        assertEquals("notif_10", page1.displayedItems.last().id)

        val page2 = paginateBellNotifications(all, visibleLimit = page1.nextVisibleLimit)
        assertEquals(20, page2.displayedItems.size)
        assertTrue(page2.hasMore)
        assertEquals(25, page2.nextVisibleLimit)

        val page3 = paginateBellNotifications(all, visibleLimit = page2.nextVisibleLimit)
        assertEquals(25, page3.displayedItems.size)
        assertFalse(page3.hasMore)
        assertEquals(25, page3.nextVisibleLimit)
    }

    @Test
    fun mergeBellNotifications_deduplicatesAndUpgradesPlaceholderName() {
        val existing = listOf(
            makeEvent(
                id = "post_like_p1_u2",
                ts = 50_000L,
                actorName = "Someone",
                title = "Someone liked your post"
            )
        )
        val incoming = listOf(
            makeEvent(
                id = "post_like_p1_u2",
                ts = 40_000L,
                actorName = "Jordan",
                title = "Jordan liked your post"
            ),
            makeEvent(
                id = "new_follower_u3_60000",
                ts = 60_000L,
                actorName = "Maya",
                title = "Maya started following you"
            )
        )

        val merged = mergeBellNotifications(existing = existing, incoming = incoming)
        assertEquals(2, merged.size)
        assertEquals("new_follower_u3_60000", merged[0].id)
        assertEquals("post_like_p1_u2", merged[1].id)
        assertEquals("Jordan", merged[1].actorName)
        assertEquals("Jordan liked your post", merged[1].title)
        assertEquals(50_000L, merged[1].timestampMillis)
    }

    @Test
    fun historicalSilentSeen_marksInitialBackfillQuiet_andOnlyAlertsNewPostInstallEvents() {
        val baseline = 500_000L
        val oldItem = makeEvent(id = "old_1", ts = 200_000L)
        val freshItem = makeEvent(id = "fresh_1", ts = 700_000L)

        // Initial backfill marks all pre-existing history seen silently so no fake alerts fire
        val initialSilent = computeHistoricalSilentSeenIds(
            backfilledItems = listOf(oldItem, freshItem),
            existingSeenIds = emptySet(),
            isInitialBackfill = true,
            installBaselineMs = baseline
        )
        assertEquals(setOf("old_1", "fresh_1"), initialSilent)

        // Subsequent sync only silences pre-install / already-seen items, leaving new items unseen
        val subsequentSilent = computeHistoricalSilentSeenIds(
            backfilledItems = listOf(oldItem, freshItem),
            existingSeenIds = emptySet(),
            isInitialBackfill = false,
            installBaselineMs = baseline
        )
        assertEquals(setOf("old_1"), subsequentSilent)
    }

    @Test
    fun bellHistory_alwaysShowsAllNotifications_whileOnlyAlertingForNewOnes() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val historical = (1..12).map { idx ->
            makeEvent(id = "hist_$idx", ts = 100_000L + idx * 1_000L)
        }
        val silentIds = historical.map { it.id }.toSet()

        // Backfill 12 historical items silently -> all 12 visible, 0 unread badge
        DirectMessageNotificationHelper.recordBellNotificationsBatch(
            context = ctx,
            currentUserId = testUid,
            events = historical,
            silentSeenIds = silentIds
        )
        assertEquals(12, DirectMessageNotificationHelper.recentPostActivities.value.size)
        assertEquals(0, DirectMessageNotificationHelper.unreadPostActivityCount.value)

        // Brand-new notification arrives -> now 13 total, 1 unread alert
        val brandNew = makeEvent(id = "live_new_1", ts = 999_000L, actorName = "Sam", title = "Sam commented on your post")
        DirectMessageNotificationHelper.recordBellNotification(
            context = ctx,
            currentUserId = testUid,
            event = brandNew,
            emitForegroundEvent = false
        )
        assertEquals(13, DirectMessageNotificationHelper.recentPostActivities.value.size)
        assertEquals(1, DirectMessageNotificationHelper.unreadPostActivityCount.value)
        assertEquals("live_new_1", DirectMessageNotificationHelper.recentPostActivities.value.first().id)

        // Opening the bell marks the new item seen -> unread drops to 0, all 13 still visible!
        DirectMessageNotificationHelper.markBellNotificationsSeen(ctx, testUid, listOf("live_new_1"))
        assertEquals(0, DirectMessageNotificationHelper.unreadPostActivityCount.value)
        assertEquals(13, DirectMessageNotificationHelper.recentPostActivities.value.size)

        // Reloading from disk preserves all 13 notifications with 0 unread alerts
        DirectMessageNotificationHelper.clearInMemoryBellState()
        DirectMessageNotificationHelper.loadBellNotificationsForUser(ctx, testUid)
        assertEquals(13, DirectMessageNotificationHelper.recentPostActivities.value.size)
        assertEquals(0, DirectMessageNotificationHelper.unreadPostActivityCount.value)
        assertTrue(DirectMessageNotificationPrefs.hasSeenBellNotification(ctx, testUid, "live_new_1"))
    }

    @Test
    fun firestorePaginationHelpers_deduplicateAndTriggerWithinTwoItemsOfBottom() {
        val page1 = (1..10).map { idx ->
            com.example.notifications.BellNotificationFeedItem(
                event = makeEvent(id = "doc_$idx", ts = 2_000_000L - idx * 1_000L),
                seen = idx > 2
            )
        }
        val page2WithOverlap = listOf(
            // Duplicate of doc_10 with seen=false should preserve seen=true from page1
            com.example.notifications.BellNotificationFeedItem(
                event = makeEvent(id = "doc_10", ts = 1_990_000L),
                seen = false
            )
        ) + (11..15).map { idx ->
            com.example.notifications.BellNotificationFeedItem(
                event = makeEvent(id = "doc_$idx", ts = 2_000_000L - idx * 1_000L),
                seen = true
            )
        }

        val merged = com.example.notifications.mergePaginatedBellFeedItems(page1, page2WithOverlap)
        assertEquals(15, merged.size)
        assertEquals("doc_1", merged.first().event.id)
        assertEquals("doc_15", merged.last().event.id)
        assertTrue(merged.first { it.event.id == "doc_10" }.seen)

        // Scroll trigger activates only when within 2 items of bottom, !isLoadingMore, and hasMore
        assertFalse(
            com.example.notifications.shouldTriggerBellLoadMore(
                lastVisibleIndex = 6,
                totalItemsCount = 10,
                isLoadingMore = false,
                hasMore = true
            )
        )
        assertTrue(
            com.example.notifications.shouldTriggerBellLoadMore(
                lastVisibleIndex = 8,
                totalItemsCount = 10,
                isLoadingMore = false,
                hasMore = true
            )
        )
        assertFalse(
            com.example.notifications.shouldTriggerBellLoadMore(
                lastVisibleIndex = 9,
                totalItemsCount = 10,
                isLoadingMore = true,
                hasMore = true
            )
        )
        assertFalse(
            com.example.notifications.shouldTriggerBellLoadMore(
                lastVisibleIndex = 9,
                totalItemsCount = 10,
                isLoadingMore = false,
                hasMore = false
            )
        )
    }

    @Test
    fun docIdNormalization_andSafeTagStripping_neverCrash() {
        val sanitized = com.example.notifications.normalizeBellNotificationDocId("post_react/abc/🔥 123")
        assertFalse(sanitized.contains("/"))
        assertTrue(sanitized.length <= 128)

        val longId = "notif_" + "a".repeat(200)
        val normalizedLong = com.example.notifications.normalizeBellNotificationDocId(longId)
        assertTrue(normalizedLong.length <= 128)
        assertEquals(normalizedLong, com.example.notifications.normalizeBellNotificationDocId(longId))

        assertEquals(
            "Hello world",
            com.example.ui.screens.stripVoxPostStyleTag("[[VOX_POST_STYLE:neon]] [[VOX_STORY:bg=blue]] Hello world")
        )
    }
}

