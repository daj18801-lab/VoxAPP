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
    CLASSIC_DOCK(
        id = "classic_dock",
        label = "Classic Dock",
        subtitle = "Standard bottom bar",
        isVipOrStaffOnly = false
    ),
    FLOATING_PILL(
        id = "floating_pill",
        label = "Floating Capsule",
        subtitle = "Rounded floating dock",
        isVipOrStaffOnly = true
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

    private val _selectedLayout = MutableStateFlow(AppLayoutOption.CLASSIC_DOCK)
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
            _selectedLayout.value = AppLayoutOption.fromId(savedId) ?: AppLayoutOption.CLASSIC_DOCK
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
                .apply()
        }
    }

    fun resolveLayout(
        selected: AppLayoutOption?,
        allowCustomLayouts: Boolean
    ): AppLayoutOption {
        val candidate = selected ?: AppLayoutOption.CLASSIC_DOCK
        return if (!allowCustomLayouts && candidate.isVipOrStaffOnly) {
            AppLayoutOption.CLASSIC_DOCK
        } else {
            candidate
        }
    }
}
