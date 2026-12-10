package com.example.ui.theme

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private val VoxDarkColorScheme = darkColorScheme(
    primary = ElectricIndigoBright,
    onPrimary = Color(0xFF041C3A),
    primaryContainer = ElectricIndigoContainer,
    onPrimaryContainer = Color(0xFFD6EBFF),
    secondary = SkyBlueGlow,
    onSecondary = Color(0xFF031F3D),
    secondaryContainer = VoiceCyanContainer,
    onSecondaryContainer = Color(0xFFCDE9FF),
    tertiary = ModAmber,
    onTertiary = Color(0xFF2B1B00),
    tertiaryContainer = ModAmberContainer,
    onTertiaryContainer = Color(0xFFFFE2A8),
    error = LiveCoral,
    onError = Color.White,
    errorContainer = LiveCoralContainer,
    onErrorContainer = Color(0xFFFFD9DF),
    background = StudioObsidian,
    onBackground = TextPrimaryDark,
    surface = StudioMidnight,
    onSurface = TextPrimaryDark,
    surfaceVariant = StudioSlate,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = StudioObsidian,
    surfaceContainerLow = StudioMidnight,
    surfaceContainer = StudioSlate,
    surfaceContainerHigh = StudioElevated,
    surfaceContainerHighest = Color(0xFF253F6E),
    outline = StudioOutline,
    outlineVariant = StudioOutlineSubtle
)

private val VoxLightColorScheme = lightColorScheme(
    primary = SnapBlue,
    onPrimary = PureWhite,
    primaryContainer = BlueMist,
    onPrimaryContainer = DeepBlueAccent,
    secondary = RoyalBlue,
    onSecondary = PureWhite,
    secondaryContainer = VoiceTealContainerLight,
    onSecondaryContainer = DeepBlueAccent,
    tertiary = Color(0xFFC47A00),
    onTertiary = PureWhite,
    tertiaryContainer = Color(0xFFFFEBC2),
    onTertiaryContainer = Color(0xFF3E2500),
    error = LiveCoralLight,
    onError = PureWhite,
    errorContainer = LiveCoralContainerLight,
    onErrorContainer = Color(0xFF5A0016),
    background = IceWhite,
    onBackground = InkNavy,
    surface = PureWhite,
    onSurface = InkNavy,
    surfaceVariant = BlueSurfaceTint,
    onSurfaceVariant = SlateBlueText,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = Color(0xFFF8FBFF),
    surfaceContainer = IceWhite,
    surfaceContainerHigh = BlueSurfaceTint,
    surfaceContainerHighest = BlueMist,
    outline = BlueOutline,
    outlineVariant = BlueOutlineSubtle
)

private val OceanBreezeColorScheme = lightColorScheme(
    primary = Color(0xFF0D9488),
    onPrimary = PureWhite,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF115E59),
    secondary = Color(0xFF0284C7),
    onSecondary = PureWhite,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF075985),
    tertiary = Color(0xFFD97706),
    onTertiary = PureWhite,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    error = LiveCoralLight,
    onError = PureWhite,
    errorContainer = LiveCoralContainerLight,
    onErrorContainer = Color(0xFF5A0016),
    background = Color(0xFFF2FBF9),
    onBackground = Color(0xFF0F2928),
    surface = PureWhite,
    onSurface = Color(0xFF0F2928),
    surfaceVariant = Color(0xFFE2F5F2),
    onSurfaceVariant = Color(0xFF3E6360),
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = Color(0xFFF6FCFB),
    surfaceContainer = Color(0xFFECF8F6),
    surfaceContainerHigh = Color(0xFFE0F3F0),
    surfaceContainerHighest = Color(0xFFCCFBF1),
    outline = Color(0xFF99CFC9),
    outlineVariant = Color(0xFFCDE9E5)
)

private val SunsetCoralColorScheme = lightColorScheme(
    primary = Color(0xFFE11D48),
    onPrimary = PureWhite,
    primaryContainer = Color(0xFFFFE4E6),
    onPrimaryContainer = Color(0xFF881337),
    secondary = Color(0xFFEA580C),
    onSecondary = PureWhite,
    secondaryContainer = Color(0xFFFFEDD5),
    onSecondaryContainer = Color(0xFF7C2D12),
    tertiary = Color(0xFF9333EA),
    onTertiary = PureWhite,
    tertiaryContainer = Color(0xFFF3E8FF),
    onTertiaryContainer = Color(0xFF581C87),
    error = Color(0xFFB91C1C),
    onError = PureWhite,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    background = Color(0xFFFFF8F6),
    onBackground = Color(0xFF2B1217),
    surface = PureWhite,
    onSurface = Color(0xFF2B1217),
    surfaceVariant = Color(0xFFFCECEF),
    onSurfaceVariant = Color(0xFF744751),
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = Color(0xFFFFFAFA),
    surfaceContainer = Color(0xFFFFF1F2),
    surfaceContainerHigh = Color(0xFFFCE7EA),
    surfaceContainerHighest = Color(0xFFFFE4E6),
    outline = Color(0xFFE5B4BE),
    outlineVariant = Color(0xFFF6D5DC)
)

private val EmeraldDarkColorScheme = darkColorScheme(
    primary = Color(0xFF34D399),
    onPrimary = Color(0xFF022C22),
    primaryContainer = Color(0xFF065F46),
    onPrimaryContainer = Color(0xFFD1FAE5),
    secondary = Color(0xFF2DD4BF),
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = Color(0xFF115E59),
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = ModAmber,
    onTertiary = Color(0xFF2B1B00),
    tertiaryContainer = ModAmberContainer,
    onTertiaryContainer = Color(0xFFFFE2A8),
    error = LiveCoral,
    onError = Color.White,
    errorContainer = LiveCoralContainer,
    onErrorContainer = Color(0xFFFFD9DF),
    background = Color(0xFF061410),
    onBackground = Color(0xFFECFDF5),
    surface = Color(0xFF0B1F19),
    onSurface = Color(0xFFECFDF5),
    surfaceVariant = Color(0xFF133027),
    onSurfaceVariant = Color(0xFFAAD4C5),
    surfaceContainerLowest = Color(0xFF061410),
    surfaceContainerLow = Color(0xFF0B1F19),
    surfaceContainer = Color(0xFF133027),
    surfaceContainerHigh = Color(0xFF1B4034),
    surfaceContainerHighest = Color(0xFF245243),
    outline = Color(0xFF2E6352),
    outlineVariant = Color(0xFF1A3D32)
)

private val RoyalVioletColorScheme = darkColorScheme(
    primary = Color(0xFFA78BFA),
    onPrimary = Color(0xFF1E103C),
    primaryContainer = Color(0xFF4C1D95),
    onPrimaryContainer = Color(0xFFEDE9FE),
    secondary = Color(0xFFF472B6),
    onSecondary = Color(0xFF3B0726),
    secondaryContainer = Color(0xFF701A52),
    onSecondaryContainer = Color(0xFFFCE7F3),
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF082F49),
    tertiaryContainer = Color(0xFF0C4A6E),
    onTertiaryContainer = Color(0xFFE0F2FE),
    error = LiveCoral,
    onError = Color.White,
    errorContainer = LiveCoralContainer,
    onErrorContainer = Color(0xFFFFD9DF),
    background = Color(0xFF0E091B),
    onBackground = Color(0xFFF5F3FF),
    surface = Color(0xFF17102B),
    onSurface = Color(0xFFF5F3FF),
    surfaceVariant = Color(0xFF241942),
    onSurfaceVariant = Color(0xFFCBBBE8),
    surfaceContainerLowest = Color(0xFF0E091B),
    surfaceContainerLow = Color(0xFF17102B),
    surfaceContainer = Color(0xFF241942),
    surfaceContainerHigh = Color(0xFF312257),
    surfaceContainerHighest = Color(0xFF402D6E),
    outline = Color(0xFF563F8A),
    outlineVariant = Color(0xFF2E204F)
)

private val ObsidianAmoledColorScheme = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF001E2E),
    primaryContainer = Color(0xFF0B3B54),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFF22D3EE),
    onSecondary = Color(0xFF002026),
    secondaryContainer = Color(0xFF0E3F4A),
    onSecondaryContainer = Color(0xFFCFFAFE),
    tertiary = ModAmber,
    onTertiary = Color(0xFF2B1B00),
    tertiaryContainer = ModAmberContainer,
    onTertiaryContainer = Color(0xFFFFE2A8),
    error = LiveCoral,
    onError = Color.White,
    errorContainer = LiveCoralContainer,
    onErrorContainer = Color(0xFFFFD9DF),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF0B0E14),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF151A24),
    onSurfaceVariant = Color(0xFFB2C2D6),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0B0E14),
    surfaceContainer = Color(0xFF151A24),
    surfaceContainerHigh = Color(0xFF1F2633),
    surfaceContainerHighest = Color(0xFF2A3344),
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF1E293B)
)

private val SlateExecutiveColorScheme = lightColorScheme(
    primary = Color(0xFF334155),
    onPrimary = PureWhite,
    primaryContainer = Color(0xFFE2E8F0),
    onPrimaryContainer = Color(0xFF0F172A),
    secondary = Color(0xFF2563EB),
    onSecondary = PureWhite,
    secondaryContainer = Color(0xFFDBEAFE),
    onSecondaryContainer = Color(0xFF1E3A8A),
    tertiary = Color(0xFFB45309),
    onTertiary = PureWhite,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    error = Color(0xFFDC2626),
    onError = PureWhite,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    background = Color(0xFFF4F6F8),
    onBackground = Color(0xFF0F172A),
    surface = PureWhite,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE9EEF3),
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE8EEF5),
    surfaceContainerHighest = Color(0xFFDDE5EE),
    outline = Color(0xFF94A3B8),
    outlineVariant = Color(0xFFCBD5E1)
)

private val WarmSandstoneColorScheme = lightColorScheme(
    primary = Color(0xFF9A5B2C),
    onPrimary = PureWhite,
    primaryContainer = Color(0xFFF6E3D3),
    onPrimaryContainer = Color(0xFF43230C),
    secondary = Color(0xFF3F6A58),
    onSecondary = PureWhite,
    secondaryContainer = Color(0xFFDCEEE5),
    onSecondaryContainer = Color(0xFF18382B),
    tertiary = Color(0xFFB47B1B),
    onTertiary = PureWhite,
    tertiaryContainer = Color(0xFFFAEDD0),
    onTertiaryContainer = Color(0xFF4A3005),
    error = Color(0xFFB91C1C),
    onError = PureWhite,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    background = Color(0xFFFAF7F2),
    onBackground = Color(0xFF1F1915),
    surface = PureWhite,
    onSurface = Color(0xFF1F1915),
    surfaceVariant = Color(0xFFF2ECE4),
    onSurfaceVariant = Color(0xFF5D5248),
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = Color(0xFFFDFBF8),
    surfaceContainer = Color(0xFFF6F1EA),
    surfaceContainerHigh = Color(0xFFEFE7DD),
    surfaceContainerHighest = Color(0xFFE6DACB),
    outline = Color(0xFFC2B2A2),
    outlineVariant = Color(0xFFE2D6C8)
)

private val CarbonGoldColorScheme = darkColorScheme(
    primary = Color(0xFFF0BE4F),
    onPrimary = Color(0xFF231802),
    primaryContainer = Color(0xFF4D380B),
    onPrimaryContainer = Color(0xFFFFEDC2),
    secondary = Color(0xFF94A3B8),
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = Color(0xFF252D3B),
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF042033),
    tertiaryContainer = Color(0xFF0C3B59),
    onTertiaryContainer = Color(0xFFE0F2FE),
    error = LiveCoral,
    onError = Color.White,
    errorContainer = LiveCoralContainer,
    onErrorContainer = Color(0xFFFFD9DF),
    background = Color(0xFF0B0C0F),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF13151B),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1E222C),
    onSurfaceVariant = Color(0xFFB6C0CF),
    surfaceContainerLowest = Color(0xFF08090C),
    surfaceContainerLow = Color(0xFF13151B),
    surfaceContainer = Color(0xFF1A1E26),
    surfaceContainerHigh = Color(0xFF242934),
    surfaceContainerHighest = Color(0xFF2F3644),
    outline = Color(0xFF475063),
    outlineVariant = Color(0xFF272D39)
)

private val NordicFrostColorScheme = darkColorScheme(
    primary = Color(0xFF7DD3FC),
    onPrimary = Color(0xFF052336),
    primaryContainer = Color(0xFF0E3F5C),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFF5EEAD4),
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = Color(0xFF114C49),
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF2B1B00),
    tertiaryContainer = Color(0xFF523805),
    onTertiaryContainer = Color(0xFFFEF3C7),
    error = LiveCoral,
    onError = Color.White,
    errorContainer = LiveCoralContainer,
    onErrorContainer = Color(0xFFFFD9DF),
    background = Color(0xFF0E141B),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF151E28),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF202E3D),
    onSurfaceVariant = Color(0xFFB6C7D8),
    surfaceContainerLowest = Color(0xFF0A1016),
    surfaceContainerLow = Color(0xFF151E28),
    surfaceContainer = Color(0xFF1C2835),
    surfaceContainerHigh = Color(0xFF253546),
    surfaceContainerHighest = Color(0xFF304459),
    outline = Color(0xFF4A637D),
    outlineVariant = Color(0xFF283A4D)
)

/**
 * Curated Material 3 app themes selectable by users in Profile -> Settings.
 */
enum class AppThemeOption(
    val id: String,
    val label: String,
    val subtitle: String,
    val isDark: Boolean,
    val isProOnly: Boolean,
    val previewBg: Color,
    val previewSurface: Color,
    val previewAccent: Color,
    val colorScheme: ColorScheme
) {
    CLASSIC_LIGHT(
        id = "classic_light",
        label = "VOX Classic",
        subtitle = "Crisp Blue & White",
        isDark = false,
        isProOnly = false,
        previewBg = Color(0xFFF4F8FF),
        previewSurface = Color(0xFFFFFFFF),
        previewAccent = Color(0xFF0088FF),
        colorScheme = VoxLightColorScheme
    ),
    MIDNIGHT_DARK(
        id = "midnight_dark",
        label = "Midnight Blue",
        subtitle = "Deep Navy Night",
        isDark = true,
        isProOnly = false,
        previewBg = Color(0xFF061124),
        previewSurface = Color(0xFF0D1D38),
        previewAccent = Color(0xFF38A6FF),
        colorScheme = VoxDarkColorScheme
    ),
    OCEAN_BREEZE(
        id = "ocean_breeze",
        label = "Ocean Breeze",
        subtitle = "Fresh Teal Light",
        isDark = false,
        isProOnly = true,
        previewBg = Color(0xFFF2FBF9),
        previewSurface = Color(0xFFFFFFFF),
        previewAccent = Color(0xFF0D9488),
        colorScheme = OceanBreezeColorScheme
    ),
    SUNSET_CORAL(
        id = "sunset_coral",
        label = "Sunset Coral",
        subtitle = "Warm Rose Light",
        isDark = false,
        isProOnly = true,
        previewBg = Color(0xFFFFF8F6),
        previewSurface = Color(0xFFFFFFFF),
        previewAccent = Color(0xFFE11D48),
        colorScheme = SunsetCoralColorScheme
    ),
    EMERALD_DARK(
        id = "emerald_dark",
        label = "Emerald Studio",
        subtitle = "Forest Dark",
        isDark = true,
        isProOnly = true,
        previewBg = Color(0xFF061410),
        previewSurface = Color(0xFF0B1F19),
        previewAccent = Color(0xFF34D399),
        colorScheme = EmeraldDarkColorScheme
    ),
    ROYAL_VIOLET(
        id = "royal_violet",
        label = "Royal Violet",
        subtitle = "Plum & Lavender",
        isDark = true,
        isProOnly = true,
        previewBg = Color(0xFF0E091B),
        previewSurface = Color(0xFF17102B),
        previewAccent = Color(0xFFA78BFA),
        colorScheme = RoyalVioletColorScheme
    ),
    OBSIDIAN_AMOLED(
        id = "obsidian_amoled",
        label = "Obsidian Black",
        subtitle = "Pure AMOLED Dark",
        isDark = true,
        isProOnly = true,
        previewBg = Color(0xFF000000),
        previewSurface = Color(0xFF0B0E14),
        previewAccent = Color(0xFF38BDF8),
        colorScheme = ObsidianAmoledColorScheme
    ),
    SLATE_EXECUTIVE(
        id = "slate_executive",
        label = "Slate Executive",
        subtitle = "Graphite Light",
        isDark = false,
        isProOnly = true,
        previewBg = Color(0xFFF4F6F8),
        previewSurface = Color(0xFFFFFFFF),
        previewAccent = Color(0xFF334155),
        colorScheme = SlateExecutiveColorScheme
    ),
    WARM_SANDSTONE(
        id = "warm_sandstone",
        label = "Warm Sandstone",
        subtitle = "Ivory & Bronze",
        isDark = false,
        isProOnly = true,
        previewBg = Color(0xFFFAF7F2),
        previewSurface = Color(0xFFFFFFFF),
        previewAccent = Color(0xFF9A5B2C),
        colorScheme = WarmSandstoneColorScheme
    ),
    CARBON_GOLD(
        id = "carbon_gold",
        label = "Carbon & Gold",
        subtitle = "Luxury Matte Dark",
        isDark = true,
        isProOnly = true,
        previewBg = Color(0xFF0B0C0F),
        previewSurface = Color(0xFF13151B),
        previewAccent = Color(0xFFF0BE4F),
        colorScheme = CarbonGoldColorScheme
    ),
    NORDIC_FROST(
        id = "nordic_frost",
        label = "Nordic Slate",
        subtitle = "Arctic Steel Dark",
        isDark = true,
        isProOnly = true,
        previewBg = Color(0xFF0E141B),
        previewSurface = Color(0xFF151E28),
        previewAccent = Color(0xFF7DD3FC),
        colorScheme = NordicFrostColorScheme
    );

    fun lockScreenGradientColors(): Triple<Color, Color, Color> = when (this) {
        CLASSIC_LIGHT -> Triple(Color(0xFF0044A8), Color(0xFF006EE6), Color(0xFF002F78))
        MIDNIGHT_DARK -> Triple(Color(0xFF061124), Color(0xFF0D1D38), Color(0xFF040B18))
        OCEAN_BREEZE -> Triple(Color(0xFF0B5D56), Color(0xFF0D7D74), Color(0xFF07486B))
        SUNSET_CORAL -> Triple(Color(0xFF9F1239), Color(0xFFC81E45), Color(0xFF7C2D12))
        EMERALD_DARK -> Triple(Color(0xFF061410), Color(0xFF0B2920), Color(0xFF04100C))
        ROYAL_VIOLET -> Triple(Color(0xFF17102B), Color(0xFF311A62), Color(0xFF0E091B))
        OBSIDIAN_AMOLED -> Triple(Color(0xFF000000), Color(0xFF0B0E14), Color(0xFF000000))
        SLATE_EXECUTIVE -> Triple(Color(0xFF1E293B), Color(0xFF334155), Color(0xFF0F172A))
        WARM_SANDSTONE -> Triple(Color(0xFF3E2616), Color(0xFF6B4123), Color(0xFF23140B))
        CARBON_GOLD -> Triple(Color(0xFF12100C), Color(0xFF2B2316), Color(0xFF090806))
        NORDIC_FROST -> Triple(Color(0xFF0D1B2A), Color(0xFF1B344D), Color(0xFF08111A))
    }

    companion object {
        fun fromId(raw: String?): AppThemeOption? {
            if (raw.isNullOrBlank()) return null
            return entries.firstOrNull { it.id.equals(raw.trim(), ignoreCase = true) }
        }
    }
}

/**
 * Local reactive storage for the user's chosen app theme so changes apply immediately
 * across every screen and persist across app restarts.
 */
object AppThemePreferences {
    private const val PREFS_NAME = "vox_app_theme_prefs"
    private const val KEY_THEME_ID = "selected_app_theme_id"
    private const val KEY_LAST_RESOLVED_THEME_ID = "last_resolved_app_theme_id"

    private val _selectedTheme = MutableStateFlow<AppThemeOption?>(null)
    val selectedTheme: StateFlow<AppThemeOption?> = _selectedTheme.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        runCatching {
            val savedId = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_THEME_ID, null)
            _selectedTheme.value = AppThemeOption.fromId(savedId)
        }
    }

    fun setTheme(context: Context, option: AppThemeOption) {
        loaded = true
        _selectedTheme.value = option
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_THEME_ID, option.id)
                .putString(KEY_LAST_RESOLVED_THEME_ID, option.id)
                .apply()
        }
    }

    fun setResolvedThemeCache(context: Context, option: AppThemeOption) {
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LAST_RESOLVED_THEME_ID, option.id)
                .apply()
        }
    }

    fun getLastResolvedTheme(context: Context): AppThemeOption {
        ensureLoaded(context)
        val cachedId = runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_LAST_RESOLVED_THEME_ID, null)
        }.getOrNull()
        return AppThemeOption.fromId(cachedId)
            ?: _selectedTheme.value
            ?: AppThemeOption.CLASSIC_LIGHT
    }

    fun resolveTheme(
        selected: AppThemeOption?,
        nightModeEnabled: Boolean,
        allowCustomThemes: Boolean = true
    ): AppThemeOption {
        val candidate = selected ?: if (nightModeEnabled) {
            AppThemeOption.MIDNIGHT_DARK
        } else {
            AppThemeOption.CLASSIC_LIGHT
        }
        return if (!allowCustomThemes && candidate.isProOnly) {
            if (nightModeEnabled || candidate.isDark) AppThemeOption.MIDNIGHT_DARK else AppThemeOption.CLASSIC_LIGHT
        } else {
            candidate
        }
    }
}

val VoxStageShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VoxStageTheme(
    darkTheme: Boolean = false,
    themeOption: AppThemeOption? = null,
    forceDarkStatusBarBackground: Boolean = false,
    content: @Composable () -> Unit
) {
    val effectiveDark = themeOption?.isDark ?: darkTheme
    val colorScheme = themeOption?.colorScheme ?: if (darkTheme) VoxDarkColorScheme else VoxLightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            runCatching {
                val window = (view.context as? Activity)?.window
                if (window != null) {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !effectiveDark && !forceDarkStatusBarBackground
                    controller.isAppearanceLightNavigationBars = !effectiveDark
                }
            }
        }
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = VoxStageShapes,
        content = content
    )
}

/**
 * Returns a high-contrast foreground color (dark ink on bright fills, crisp white on deep fills)
 * so text and icons on buttons, chips, and segmented tabs remain clearly legible in every theme.
 */
fun Color.contrastingForeground(): Color =
    if (this == Color.Unspecified) Color.White else if (luminance() > 0.34f) Color(0xFF071320) else Color.White

/**
 * Ensures any accent or custom text color remains clearly visible against the active theme's
 * surface/background — lifting overly dark colors on dark themes and deepening pale colors on light themes.
 */
@Composable
fun Color.readableOnCurrentTheme(): Color {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val lum = luminance()
    return when {
        isDark && lum < 0.24f -> lerp(this, Color.White, 0.45f)
        !isDark && lum > 0.72f -> lerp(this, InkNavy, 0.48f)
        else -> this
    }
}
