package com.example.media

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Persists viewed 24-hour Story IDs locally so both the DM top bar and Discovery Stories
 * can prioritize unviewed Stories and show glowing vs muted rings.
 */
object StoryViewTracker {
    private const val PREFS_NAME = "vox_viewed_stories"
    private const val KEY_VIEWED_IDS = "viewed_story_ids"
    private const val MAX_STORED_IDS = 500

    private val _viewedIds = MutableStateFlow<Set<String>>(emptySet())
    val viewedIds: StateFlow<Set<String>> = _viewedIds.asStateFlow()

    @Volatile
    private var loaded = false

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getStringSet(KEY_VIEWED_IDS, emptySet()).orEmpty().toSet()
        _viewedIds.value = saved
    }

    fun markViewed(context: Context, storyId: String) {
        if (storyId.isBlank()) return
        load(context)
        val current = _viewedIds.value
        if (storyId in current) return
        val updated = (current + storyId).toList().takeLast(MAX_STORED_IDS).toSet()
        _viewedIds.value = updated
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putStringSet(KEY_VIEWED_IDS, updated).apply()
        UsageQuotaManager.recordFeatureAdopted(
            featureBit = UsageQuotaManager.FEATURE_BIT_STORIES,
            context = context
        )
    }
}
