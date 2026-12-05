package com.example.ui.theme

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Distinct app-wide navigation & chrome layouts selectable by VIP Pro users, Staff, and Admins
 * in Profile -> Settings.
 */
enum class AppLayoutOption(
    val id: String,
    val label: String,
    val subtitle: String,
    val isVipOrStaffOnly: Boolean
) {
    FLOATING_PILL(
        id = "floating_pill",
        label = "Floating Capsule",
        subtitle = "Default floating dock",
        isVipOrStaffOnly = false
    ),
    CLASSIC_DOCK(
        id = "classic_dock",
        label = "Classic Dock",
        subtitle = "Standard bottom bar",
        isVipOrStaffOnly = false
    ),
    SIDE_RAIL(
        id = "side_rail",
        label = "Side Rail",
        subtitle = "Left compact rail",
        isVipOrStaffOnly = true
    ),
    TOP_SWITCHER(
        id = "top_switcher",
        label = "Top Tabs",
        subtitle = "Segmented top bar",
        isVipOrStaffOnly = true
    ),
    COMPACT_ZEN(
        id = "compact_zen",
        label = "Minimal Zen",
        subtitle = "Slim compact dock",
        isVipOrStaffOnly = true
    ),
    GLASS_CAPSULE(
        id = "glass_capsule",
        label = "Frosted Capsule",
        subtitle = "Glass expanding dock",
        isVipOrStaffOnly = true
    ),
    EXECUTIVE_BAR(
        id = "executive_bar",
        label = "Executive Bar",
        subtitle = "Top-accent studio bar",
        isVipOrStaffOnly = true
    ),
    RIGHT_RAIL(
        id = "right_rail",
        label = "Right Thumb Rail",
        subtitle = "Right-edge thumb rail",
        isVipOrStaffOnly = true
    );

    companion object {
        fun fromId(raw: String?): AppLayoutOption? {
            if (raw.isNullOrBlank()) return null
            return entries.firstOrNull { it.id.equals(raw.trim(), ignoreCase = true) }
        }
    }
}

/**
 * Local reactive storage for the user's chosen app layout so changes apply immediately
 * across the main navigation shell and persist across app restarts.
 */
object AppLayoutPreferences {
    private const val PREFS_NAME = "vox_app_layout_prefs"
    private const val KEY_LAYOUT_ID = "selected_app_layout_id"
    private const val KEY_LAST_RESOLVED_LAYOUT_ID = "last_resolved_app_layout_id"

    private val _selectedLayout = MutableStateFlow(AppLayoutOption.FLOATING_PILL)
    val selectedLayout: StateFlow<AppLayoutOption> = _selectedLayout.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        runCatching {
            val savedId = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_LAYOUT_ID, null)
            _selectedLayout.value = AppLayoutOption.fromId(savedId) ?: AppLayoutOption.FLOATING_PILL
        }
    }

    fun setLayout(context: Context, option: AppLayoutOption) {
        loaded = true
        _selectedLayout.value = option
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LAYOUT_ID, option.id)
                .putString(KEY_LAST_RESOLVED_LAYOUT_ID, option.id)
                .apply()
        }
    }

    fun setResolvedLayoutCache(context: Context, option: AppLayoutOption) {
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LAST_RESOLVED_LAYOUT_ID, option.id)
                .apply()
        }
    }

    fun getLastResolvedLayout(context: Context): AppLayoutOption {
        ensureLoaded(context)
        val cachedId = runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_LAST_RESOLVED_LAYOUT_ID, null)
        }.getOrNull()
        return AppLayoutOption.fromId(cachedId)
            ?: _selectedLayout.value
    }

    fun resolveLayout(
        selected: AppLayoutOption?,
        allowCustomLayouts: Boolean
    ): AppLayoutOption {
        val candidate = selected ?: AppLayoutOption.FLOATING_PILL
        return if (!allowCustomLayouts && candidate.isVipOrStaffOnly) {
            AppLayoutOption.FLOATING_PILL
        } else {
            candidate
        }
    }
}
