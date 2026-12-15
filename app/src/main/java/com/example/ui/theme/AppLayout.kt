package com.example.ui.theme

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Layout-matched visual styling for popup banners, dialogs, dropdown menus, and bottom sheets
 * so every overlay matches both the active theme ([VoxTheme.colors]) and the user's selected
 * [AppLayoutOption].
 */
@Immutable
data class VoxLayoutPopupStyle(
    val layout: AppLayoutOption,
    val bannerCorner: Dp,
    val dialogCorner: Dp,
    val menuCorner: Dp,
    val sheetTopCorner: Dp,
    val bannerHorizontalPadding: Dp,
    val surfaceAlpha: Float = 1f,
    val shadowElevation: Dp = 10.dp,
    val useTopAccentBar: Boolean = false,
    val useLeftAccentRail: Boolean = false,
    val useRightAccentRail: Boolean = false,
    val useGlassSurface: Boolean = false,
    val isCompact: Boolean = false
) {
    val bannerShape: RoundedCornerShape get() = RoundedCornerShape(bannerCorner)
    val dialogShape: RoundedCornerShape get() = RoundedCornerShape(dialogCorner)
    val menuShape: RoundedCornerShape get() = RoundedCornerShape(menuCorner)
    val sheetShape: RoundedCornerShape get() = RoundedCornerShape(topStart = sheetTopCorner, topEnd = sheetTopCorner)

    fun surfaceColor(vox: VoxExtendedColors): Color =
        if (useGlassSurface) vox.cardSurface.copy(alpha = surfaceAlpha) else vox.cardSurface

    fun borderStroke(vox: VoxExtendedColors, accent: Color? = null): BorderStroke {
        val baseColor = accent?.copy(alpha = if (useGlassSurface) 0.48f else 0.38f) ?: vox.cardBorder
        return if (useGlassSurface) {
            BorderStroke(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        (accent ?: vox.signatureGradientStart).copy(alpha = 0.45f),
                        vox.cardBorder
                    )
                )
            )
        } else {
            BorderStroke(width = 1.dp, color = baseColor)
        }
    }
}

val LocalAppLayout = staticCompositionLocalOf { AppLayoutOption.FLOATING_PILL }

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

    fun popupStyle(): VoxLayoutPopupStyle = when (this) {
        FLOATING_PILL -> VoxLayoutPopupStyle(
            layout = this,
            bannerCorner = 24.dp,
            dialogCorner = 24.dp,
            menuCorner = 20.dp,
            sheetTopCorner = 26.dp,
            bannerHorizontalPadding = 12.dp,
            shadowElevation = 10.dp
        )
        CLASSIC_DOCK -> VoxLayoutPopupStyle(
            layout = this,
            bannerCorner = 12.dp,
            dialogCorner = 16.dp,
            menuCorner = 12.dp,
            sheetTopCorner = 18.dp,
            bannerHorizontalPadding = 8.dp,
            shadowElevation = 6.dp
        )
        SIDE_RAIL -> VoxLayoutPopupStyle(
            layout = this,
            bannerCorner = 14.dp,
            dialogCorner = 18.dp,
            menuCorner = 14.dp,
            sheetTopCorner = 20.dp,
            bannerHorizontalPadding = 10.dp,
            shadowElevation = 8.dp,
            useLeftAccentRail = true
        )
        TOP_SWITCHER -> VoxLayoutPopupStyle(
            layout = this,
            bannerCorner = 14.dp,
            dialogCorner = 18.dp,
            menuCorner = 14.dp,
            sheetTopCorner = 18.dp,
            bannerHorizontalPadding = 10.dp,
            shadowElevation = 8.dp,
            useTopAccentBar = true
        )
        COMPACT_ZEN -> VoxLayoutPopupStyle(
            layout = this,
            bannerCorner = 16.dp,
            dialogCorner = 18.dp,
            menuCorner = 14.dp,
            sheetTopCorner = 20.dp,
            bannerHorizontalPadding = 10.dp,
            shadowElevation = 4.dp,
            isCompact = true
        )
        GLASS_CAPSULE -> VoxLayoutPopupStyle(
            layout = this,
            bannerCorner = 28.dp,
            dialogCorner = 28.dp,
            menuCorner = 22.dp,
            sheetTopCorner = 28.dp,
            bannerHorizontalPadding = 14.dp,
            surfaceAlpha = 0.94f,
            shadowElevation = 14.dp,
            useGlassSurface = true
        )
        EXECUTIVE_BAR -> VoxLayoutPopupStyle(
            layout = this,
            bannerCorner = 10.dp,
            dialogCorner = 14.dp,
            menuCorner = 10.dp,
            sheetTopCorner = 16.dp,
            bannerHorizontalPadding = 8.dp,
            shadowElevation = 8.dp,
            useTopAccentBar = true
        )
        RIGHT_RAIL -> VoxLayoutPopupStyle(
            layout = this,
            bannerCorner = 14.dp,
            dialogCorner = 18.dp,
            menuCorner = 14.dp,
            sheetTopCorner = 20.dp,
            bannerHorizontalPadding = 10.dp,
            shadowElevation = 8.dp,
            useRightAccentRail = true
        )
    }

    fun materialShapes(): Shapes = when (this) {
        EXECUTIVE_BAR -> Shapes(
            extraSmall = RoundedCornerShape(6.dp),
            small = RoundedCornerShape(8.dp),
            medium = RoundedCornerShape(10.dp),
            large = RoundedCornerShape(14.dp),
            extraLarge = RoundedCornerShape(16.dp)
        )
        CLASSIC_DOCK, TOP_SWITCHER -> Shapes(
            extraSmall = RoundedCornerShape(8.dp),
            small = RoundedCornerShape(10.dp),
            medium = RoundedCornerShape(14.dp),
            large = RoundedCornerShape(16.dp),
            extraLarge = RoundedCornerShape(18.dp)
        )
        SIDE_RAIL, RIGHT_RAIL, COMPACT_ZEN -> Shapes(
            extraSmall = RoundedCornerShape(8.dp),
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(14.dp),
            large = RoundedCornerShape(18.dp),
            extraLarge = RoundedCornerShape(20.dp)
        )
        GLASS_CAPSULE -> Shapes(
            extraSmall = RoundedCornerShape(12.dp),
            small = RoundedCornerShape(16.dp),
            medium = RoundedCornerShape(22.dp),
            large = RoundedCornerShape(26.dp),
            extraLarge = RoundedCornerShape(28.dp)
        )
        FLOATING_PILL -> VoxStageShapes
    }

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

    private val _resolvedLayout = MutableStateFlow<AppLayoutOption?>(null)
    val resolvedLayout: StateFlow<AppLayoutOption?> = _resolvedLayout.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        runCatching {
            val prefs = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val savedId = prefs.getString(KEY_LAYOUT_ID, null)
            val cachedResolvedId = prefs.getString(KEY_LAST_RESOLVED_LAYOUT_ID, null)
            _selectedLayout.value = AppLayoutOption.fromId(savedId) ?: AppLayoutOption.FLOATING_PILL
            _resolvedLayout.value = AppLayoutOption.fromId(cachedResolvedId) ?: _selectedLayout.value
        }
    }

    fun setLayout(context: Context, option: AppLayoutOption) {
        loaded = true
        _selectedLayout.value = option
        _resolvedLayout.value = option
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
        _resolvedLayout.value = option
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
        val resolved = AppLayoutOption.fromId(cachedId)
            ?: _resolvedLayout.value
            ?: _selectedLayout.value
        if (_resolvedLayout.value != resolved) {
            _resolvedLayout.value = resolved
        }
        return resolved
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

    private const val KEY_HIDDEN_NAV_TABS_PREFIX = "vip_hidden_nav_tabs_"
    private const val KEY_HIDDEN_NAV_TABS_TOUCHED_PREFIX = "vip_hidden_nav_tabs_touched_"

    val HIDEABLE_VIP_TABS: Set<String> = setOf(
        com.example.data.AppConfig.TAB_REELS,
        com.example.data.AppConfig.TAB_DISCOVER,
        com.example.data.AppConfig.TAB_ROOMS
    )

    private val _hiddenNavTabs = MutableStateFlow<Set<String>>(emptySet())
    val hiddenNavTabs: StateFlow<Set<String>> = _hiddenNavTabs.asStateFlow()

    @Volatile
    private var loadedHiddenTabsUid: String? = null

    fun ensureHiddenTabsLoaded(context: Context, userId: String) {
        if (userId.isBlank()) {
            loadedHiddenTabsUid = null
            _hiddenNavTabs.value = emptySet()
            return
        }
        if (loadedHiddenTabsUid == userId) return
        loadedHiddenTabsUid = userId
        runCatching {
            val saved = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getStringSet(KEY_HIDDEN_NAV_TABS_PREFIX + userId, emptySet())
                .orEmpty()
                .filter { it in HIDEABLE_VIP_TABS }
                .toSet()
            _hiddenNavTabs.value = saved
        }
    }

    fun setTabHidden(
        context: Context,
        userId: String,
        tabKey: String,
        hidden: Boolean
    ): Set<String> {
        if (tabKey !in HIDEABLE_VIP_TABS) return _hiddenNavTabs.value
        ensureHiddenTabsLoaded(context, userId)
        val next = if (hidden) {
            _hiddenNavTabs.value + tabKey
        } else {
            _hiddenNavTabs.value - tabKey
        }
        _hiddenNavTabs.value = next
        if (userId.isNotBlank()) {
            loadedHiddenTabsUid = userId
            runCatching {
                context.applicationContext
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putStringSet(KEY_HIDDEN_NAV_TABS_PREFIX + userId, next)
                    .putBoolean(KEY_HIDDEN_NAV_TABS_TOUCHED_PREFIX + userId, true)
                    .apply()
            }
        }
        return next
    }

    fun syncHiddenTabsFromProfile(
        context: Context,
        userId: String,
        profileTabs: List<String>
    ) {
        if (userId.isBlank()) return
        ensureHiddenTabsLoaded(context, userId)
        val sanitized = profileTabs.filter { it in HIDEABLE_VIP_TABS }.toSet()
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val locallyTouched = prefs.getBoolean(KEY_HIDDEN_NAV_TABS_TOUCHED_PREFIX + userId, false)
        if (!locallyTouched && sanitized.isNotEmpty() && _hiddenNavTabs.value != sanitized) {
            _hiddenNavTabs.value = sanitized
            runCatching {
                prefs.edit()
                    .putStringSet(KEY_HIDDEN_NAV_TABS_PREFIX + userId, sanitized)
                    .apply()
            }
        }
    }
}
