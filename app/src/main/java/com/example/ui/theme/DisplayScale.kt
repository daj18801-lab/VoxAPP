package com.example.ui.theme

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Accessibility Display Size presets for users with low vision.
 *
 * Each preset defines an explicit text scale multiplier applied on top of Android's
 * system [androidx.compose.ui.unit.Density.fontScale], strictly clamped via
 * [computeClampedFontScale] to prevent unpredictable double-scaling when Android
 * system font scaling is already enlarged.
 */
enum class DisplayScaleMode(
    val id: String,
    val label: String,
    val badgeLabel: String,
    val subtitle: String,
    val scaleFactor: Float
) {
    STANDARD(
        id = "standard",
        label = "Standard",
        badgeLabel = "1.0x",
        subtitle = "Default VOX text & control sizing",
        scaleFactor = 1.0f
    ),
    LARGE(
        id = "large",
        label = "Large",
        badgeLabel = "1.15x",
        subtitle = "Larger text & roomier chat rows",
        scaleFactor = 1.15f
    ),
    EXTRA_LARGE(
        id = "extra_large",
        label = "Extra Large",
        badgeLabel = "1.3x",
        subtitle = "Maximum legibility for low vision",
        scaleFactor = 1.30f
    );

    companion object {
        fun fromId(raw: String?): DisplayScaleMode? {
            if (raw.isNullOrBlank()) return null
            return entries.firstOrNull { it.id.equals(raw.trim(), ignoreCase = true) }
        }
    }
}

/**
 * Persisted user accessibility display settings stored in device-local SharedPreferences
 * so they survive app restarts and account logout/login switches.
 */
@Immutable
data class DisplayScalePreferencesState(
    val mode: DisplayScaleMode = DisplayScaleMode.STANDARD,
    val biggerButtonsEnabled: Boolean = false
)

/**
 * Runtime accessibility display scaling metrics exposed app-wide through [LocalDisplayScale].
 *
 * Scaling & Clamping Contract:
 * - [VoxStageTheme] captures the raw Android system `LocalDensity.current.fontScale` once via
 *   [LocalUnscaledSystemFontScale] (preventing nested-theme double-scaling) and multiplies it by
 *   [mode].scaleFactor, clamped to [MIN_EFFECTIVE_FONT_SCALE]..[maxCombinedScale].
 * - General app screens clamp combined scaling at [MAX_APP_EFFECTIVE_FONT_SCALE] (`1.60f`),
 *   giving full `1.0x`, `1.15x`, and `1.30x` steps at default OS scale while keeping headers,
 *   DM toolbars, and floating capsule navigation usable when Android system font scaling is high.
 * - Tight non-scrolling lockscreen stages (`LockScreenPttActivity`) clamp at
 *   [MAX_LOCKSCREEN_EFFECTIVE_FONT_SCALE] (`1.45f`) so the hero PTT dial, recent DM card,
 *   and 3-action dock never get pushed off-screen.
 * - Because [androidx.compose.ui.platform.LocalDensity] already scales every `sp` unit inside
 *   [VoxStageTheme], standard `Text` composables automatically scale without multiplying `Typography`
 *   a second time.
 */
@Immutable
data class DisplayScaleConfig(
    val mode: DisplayScaleMode = DisplayScaleMode.STANDARD,
    val biggerButtonsEnabled: Boolean = false,
    val systemFontScale: Float = 1.0f,
    val effectiveFontScale: Float = 1.0f,
    val wasClamped: Boolean = false
) {
    val textScale: Float
        get() = mode.scaleFactor

    val isEnlarged: Boolean
        get() = mode != DisplayScaleMode.STANDARD || biggerButtonsEnabled

    val controlScale: Float
        get() = if (biggerButtonsEnabled) {
            when (mode) {
                DisplayScaleMode.STANDARD -> 1.15f
                DisplayScaleMode.LARGE -> 1.22f
                DisplayScaleMode.EXTRA_LARGE -> 1.30f
            }
        } else {
            when (mode) {
                DisplayScaleMode.STANDARD -> 1.0f
                DisplayScaleMode.LARGE -> 1.08f
                DisplayScaleMode.EXTRA_LARGE -> 1.16f
            }
        }

    /**
     * Minimum height for primary action controls (PTT, send, reply, settings save buttons).
     * Scales cleanly into the 56.dp–64.dp ergonomic range when enlarged or Bigger Buttons is on.
     */
    val minButtonHeight: Dp
        get() = when {
            biggerButtonsEnabled && mode == DisplayScaleMode.EXTRA_LARGE -> 64.dp
            biggerButtonsEnabled && mode == DisplayScaleMode.LARGE -> 60.dp
            biggerButtonsEnabled -> 56.dp
            mode == DisplayScaleMode.EXTRA_LARGE -> 56.dp
            mode == DisplayScaleMode.LARGE -> 52.dp
            else -> 48.dp
        }

    /**
     * Minimum height for compact inline action chips (such as lockscreen quick-reply pills)
     * so enlarged labels and touch targets stay comfortable without crowding the PTT stage.
     */
    val compactChipHeight: Dp
        get() = when {
            biggerButtonsEnabled && mode == DisplayScaleMode.EXTRA_LARGE -> 44.dp
            biggerButtonsEnabled || mode == DisplayScaleMode.EXTRA_LARGE -> 40.dp
            mode == DisplayScaleMode.LARGE -> 36.dp
            else -> 32.dp
        }

    /**
     * Minimum interactive touch target dimension (always >= 48.dp for Material accessibility).
     */
    val minTouchTarget: Dp
        get() = when {
            biggerButtonsEnabled && mode == DisplayScaleMode.EXTRA_LARGE -> 56.dp
            biggerButtonsEnabled || mode == DisplayScaleMode.EXTRA_LARGE -> 52.dp
            else -> 48.dp
        }

    /**
     * Vertical padding for chat list rows so enlarged @ handles and preview lines breathe cleanly.
     */
    val chatRowVerticalPadding: Dp
        get() = when {
            mode == DisplayScaleMode.EXTRA_LARGE -> 11.dp
            mode == DisplayScaleMode.LARGE || biggerButtonsEnabled -> 9.dp
            else -> 5.dp
        }

    /**
     * Extra vertical breathing room for @ username text lines when display scaling is enlarged.
     */
    val usernameVerticalPadding: Dp
        get() = when {
            mode == DisplayScaleMode.EXTRA_LARGE -> 2.dp
            mode == DisplayScaleMode.LARGE || biggerButtonsEnabled -> 1.dp
            else -> 0.dp
        }

    /**
     * Resolves an enlarged button height while honoring [baseHeight] at Standard 1.0x and
     * capping at [maxHeight] so controls stay well-proportioned.
     */
    fun actionButtonHeight(baseHeight: Dp, maxHeight: Dp = 64.dp): Dp =
        if (isEnlarged) maxOf(baseHeight, minButtonHeight).coerceAtMost(maxHeight) else baseHeight

    /**
     * Scales a non-text control dimension (e.g. icon button visual circle) smoothly within bounds.
     */
    fun scaledControlDp(base: Dp, minDp: Dp = base, maxDp: Dp = base * 1.32f): Dp =
        (base * controlScale).coerceIn(minDp, maxDp)

    /**
     * Helper for rare surfaces rendered outside [LocalDensity] scaling that need an explicit
     * [TextUnit] multiplier. Standard Composables inside [VoxStageTheme] already receive scaled
     * `sp` via [LocalDensity] and should NOT call this to avoid double-scaling.
     */
    fun scaledSpOutsideDensity(base: TextUnit, maxSp: Float = 36f): TextUnit =
        (base.value * effectiveFontScale).coerceAtMost(maxSp).sp
}

const val MIN_EFFECTIVE_FONT_SCALE = 0.85f
const val MAX_APP_EFFECTIVE_FONT_SCALE = 1.60f
const val MAX_LOCKSCREEN_EFFECTIVE_FONT_SCALE = 1.45f

/**
 * Combines Android's system font scale with VOX's [DisplayScaleMode] multiplier and clamps
 * the resulting `Density.fontScale` so extreme OS font settings never blow up headers, toolbars,
 * or lockscreen PTT controls.
 *
 * Returns a pair of `(effectiveFontScale, wasClamped)`.
 */
fun computeClampedFontScale(
    systemFontScale: Float,
    mode: DisplayScaleMode,
    maxCombinedScale: Float = MAX_APP_EFFECTIVE_FONT_SCALE
): Pair<Float, Boolean> {
    val safeSystem = if (systemFontScale.isFinite() && systemFontScale > 0f) {
        systemFontScale.coerceIn(MIN_EFFECTIVE_FONT_SCALE, 2.5f)
    } else {
        1.0f
    }
    val rawCombined = safeSystem * mode.scaleFactor
    val clamped = rawCombined.coerceIn(MIN_EFFECTIVE_FONT_SCALE, maxCombinedScale)
    val wasClamped = rawCombined > maxCombinedScale + 0.005f
    return clamped to wasClamped
}

val LocalDisplayScale = staticCompositionLocalOf { DisplayScaleConfig() }

/**
 * Captures the raw Android OS `LocalDensity.current.fontScale` before [VoxStageTheme] applies
 * VOX's [DisplayScaleMode] multiplier so nested theme calls never double-scale text.
 */
internal val LocalUnscaledSystemFontScale = staticCompositionLocalOf<Float?> { null }

/**
 * Device-local reactive persistence for Accessibility / Display Size preferences.
 * Survives app restarts and account logout/login switches without being cleared on sign-out.
 */
object DisplayScalePreferences {
    private const val PREFS_NAME = "vox_accessibility_display_prefs"
    private const val KEY_DISPLAY_SCALE_MODE = "display_scale_mode_id"
    private const val KEY_BIGGER_BUTTONS = "display_bigger_buttons_enabled"

    private val _state = MutableStateFlow(DisplayScalePreferencesState())
    val state: StateFlow<DisplayScalePreferencesState> = _state.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        runCatching {
            val prefs = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val savedMode = DisplayScaleMode.fromId(prefs.getString(KEY_DISPLAY_SCALE_MODE, null))
                ?: DisplayScaleMode.STANDARD
            val biggerButtons = prefs.getBoolean(KEY_BIGGER_BUTTONS, false)
            _state.value = DisplayScalePreferencesState(
                mode = savedMode,
                biggerButtonsEnabled = biggerButtons
            )
        }
    }

    fun getCurrent(context: Context): DisplayScalePreferencesState {
        ensureLoaded(context)
        return _state.value
    }

    fun setDisplayScaleMode(context: Context, mode: DisplayScaleMode) {
        ensureLoaded(context)
        val next = _state.value.copy(mode = mode)
        _state.value = next
        persist(context, next)
    }

    fun setBiggerButtonsEnabled(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        val next = _state.value.copy(biggerButtonsEnabled = enabled)
        _state.value = next
        persist(context, next)
    }

    fun resetToDefaults(context: Context) {
        loaded = true
        val defaults = DisplayScalePreferencesState()
        _state.value = defaults
        persist(context, defaults)
    }

    private fun persist(context: Context, prefsState: DisplayScalePreferencesState) {
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_DISPLAY_SCALE_MODE, prefsState.mode.id)
                .putBoolean(KEY_BIGGER_BUTTONS, prefsState.biggerButtonsEnabled)
                .apply()
        }
    }
}
