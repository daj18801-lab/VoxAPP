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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PttThemeStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Pastel or translucent badge color triplet driven by the active theme so status tags,
 * role badges, and alert pills stay crisp and legible across both light and dark themes.
 */
@Immutable
data class VoxBadgeTokens(
    val container: Color,
    val border: Color,
    val content: Color
)

/**
 * Centralized semantic visual tokens for VOX surfaces, signature gradients, active pills,
 * soft icon buttons, badges, and lockscreen chrome. Every [AppThemeOption] supplies a
 * harmonized [VoxExtendedColors] instance provided via [LocalVoxColors].
 */
@Immutable
data class VoxExtendedColors(
    val isDark: Boolean,
    val signatureGradientStart: Color,
    val signatureGradientMid: Color,
    val signatureGradientEnd: Color,
    val primaryButtonStart: Color,
    val primaryButtonEnd: Color,
    val primaryButtonContent: Color,
    val activePillStart: Color,
    val activePillEnd: Color,
    val activePillContent: Color,
    val iconCircleContainer: Color,
    val iconCircleContent: Color,
    val cardSurface: Color,
    val cardBorder: Color,
    val subtleCardSurface: Color,
    val searchFieldSurface: Color,
    val searchFieldBorder: Color,
    val navBarSurface: Color,
    val navBarBorder: Color,
    val navSelectedContent: Color,
    val navUnselectedContent: Color,
    val navIndicatorDot: Color,
    val adminBadge: VoxBadgeTokens,
    val supportBadge: VoxBadgeTokens,
    val onlineBadge: VoxBadgeTokens,
    val streakBadge: VoxBadgeTokens,
    val proBadge: VoxBadgeTokens,
    val dangerBadge: VoxBadgeTokens,
    val neutralBadge: VoxBadgeTokens,
    val accent: Color = primaryButtonStart
) {
    val onAccent: Color
        get() = accent.contrastingForeground()

    val signatureBrush: Brush
        get() = Brush.linearGradient(
            colors = listOf(signatureGradientStart, signatureGradientMid, signatureGradientEnd)
        )

    val primaryButtonBrush: Brush
        get() = Brush.horizontalGradient(
            colors = listOf(primaryButtonStart, primaryButtonEnd)
        )

    val activePillBrush: Brush
        get() = Brush.horizontalGradient(
            colors = listOf(activePillStart, activePillEnd)
        )
}

private fun buildLightVoxExtendedColors(
    scheme: ColorScheme,
    sigStart: Color,
    sigMid: Color,
    sigEnd: Color,
    btnStart: Color,
    btnEnd: Color,
    activePillStart: Color = VoxActivePillDarkStart,
    activePillEnd: Color = VoxActivePillDarkEnd,
    iconCircleBg: Color = VoxIconCircleLight,
    iconCircleContent: Color = scheme.onSurface.copy(alpha = 0.85f),
    searchBg: Color = Color(0xFFF6F5FB),
    navSelectedContent: Color = scheme.onSurface
): VoxExtendedColors = VoxExtendedColors(
    isDark = false,
    signatureGradientStart = sigStart,
    signatureGradientMid = sigMid,
    signatureGradientEnd = sigEnd,
    primaryButtonStart = btnStart,
    primaryButtonEnd = btnEnd,
    primaryButtonContent = Color.White,
    activePillStart = activePillStart,
    activePillEnd = activePillEnd,
    activePillContent = Color.White,
    iconCircleContainer = iconCircleBg,
    iconCircleContent = iconCircleContent,
    cardSurface = scheme.surface,
    cardBorder = scheme.outlineVariant,
    subtleCardSurface = scheme.surfaceContainer,
    searchFieldSurface = searchBg,
    searchFieldBorder = scheme.outline.copy(alpha = 0.72f),
    navBarSurface = scheme.surface,
    navBarBorder = scheme.outlineVariant,
    navSelectedContent = navSelectedContent,
    navUnselectedContent = scheme.onSurfaceVariant,
    navIndicatorDot = scheme.primary,
    adminBadge = VoxBadgeTokens(
        container = Color(0xFFFCE3EB),
        border = Color(0xFFE07094),
        content = Color(0xFFB81D4F)
    ),
    supportBadge = VoxBadgeTokens(
        container = Color(0xFFDEF7EB),
        border = Color(0xFF56C293),
        content = Color(0xFF0A7346)
    ),
    onlineBadge = VoxBadgeTokens(
        container = Color(0xFFDEF7EB),
        border = Color(0xFF56C293),
        content = Color(0xFF0A7346)
    ),
    streakBadge = VoxBadgeTokens(
        container = Color(0xFFFEF0CE),
        border = Color(0xFFE3A72B),
        content = Color(0xFF965500)
    ),
    proBadge = VoxBadgeTokens(
        container = lerp(scheme.primary, PureWhite, 0.84f),
        border = scheme.primary.copy(alpha = 0.62f),
        content = lerp(scheme.primary, Color(0xFF0B0D18), 0.30f)
    ),
    dangerBadge = VoxBadgeTokens(
        container = PastelDangerBg,
        border = PastelDangerBorder,
        content = PastelDangerText
    ),
    neutralBadge = VoxBadgeTokens(
        container = scheme.surfaceContainerHigh,
        border = scheme.outlineVariant,
        content = scheme.onSurfaceVariant
    )
)

private fun buildDarkVoxExtendedColors(
    scheme: ColorScheme,
    sigStart: Color,
    sigMid: Color,
    sigEnd: Color,
    btnStart: Color,
    btnEnd: Color,
    iconCircleBg: Color = scheme.surfaceContainerHigh,
    iconCircleContent: Color = scheme.onSurface.copy(alpha = 0.90f),
    navBarSurface: Color = scheme.surface,
    navSelectedContent: Color = scheme.onSurface
): VoxExtendedColors {
    val btnContent = btnStart.contrastingForeground()
    return VoxExtendedColors(
        isDark = true,
        signatureGradientStart = sigStart,
        signatureGradientMid = sigMid,
        signatureGradientEnd = sigEnd,
        primaryButtonStart = btnStart,
        primaryButtonEnd = btnEnd,
        primaryButtonContent = btnContent,
        activePillStart = btnStart,
        activePillEnd = sigEnd,
        activePillContent = btnContent,
        iconCircleContainer = iconCircleBg,
        iconCircleContent = iconCircleContent,
        cardSurface = scheme.surface,
        cardBorder = scheme.outlineVariant,
        subtleCardSurface = scheme.surfaceContainer,
        searchFieldSurface = scheme.surfaceContainer,
        searchFieldBorder = scheme.outline.copy(alpha = 0.65f),
        navBarSurface = navBarSurface,
        navBarBorder = scheme.outlineVariant,
        navSelectedContent = navSelectedContent,
        navUnselectedContent = scheme.onSurfaceVariant,
        navIndicatorDot = scheme.primary,
        adminBadge = VoxBadgeTokens(
            container = AdminNameRedDark.copy(alpha = 0.26f),
            border = AdminNameRedDark.copy(alpha = 0.72f),
            content = Color(0xFFFF8AA2)
        ),
        supportBadge = VoxBadgeTokens(
            container = SupportNameGreenDark.copy(alpha = 0.24f),
            border = SupportNameGreenDark.copy(alpha = 0.68f),
            content = Color(0xFF5CF2A8)
        ),
        onlineBadge = VoxBadgeTokens(
            container = PresenceOnlineGreen.copy(alpha = 0.24f),
            border = PresenceOnlineGreen.copy(alpha = 0.64f),
            content = Color(0xFF5CF2A8)
        ),
        streakBadge = VoxBadgeTokens(
            container = ModAmber.copy(alpha = 0.28f),
            border = Color(0xFFFBBF24).copy(alpha = 0.76f),
            content = Color(0xFFFDE68A)
        ),
        proBadge = VoxBadgeTokens(
            container = scheme.primary.copy(alpha = 0.24f),
            border = scheme.primary.copy(alpha = 0.74f),
            content = lerp(scheme.primary, Color.White, 0.56f)
        ),
        dangerBadge = VoxBadgeTokens(
            container = LiveCoral.copy(alpha = 0.18f),
            border = LiveCoral.copy(alpha = 0.52f),
            content = Color(0xFFFF7A96)
        ),
        neutralBadge = VoxBadgeTokens(
            container = scheme.surfaceContainerHigh,
            border = scheme.outline.copy(alpha = 0.55f),
            content = scheme.onSurfaceVariant
        )
    )
}

private val VoxDarkColorScheme = darkColorScheme(
    primary = ElectricIndigoBright,
    onPrimary = Color(0xFF190A42),
    primaryContainer = ElectricIndigoContainer,
    onPrimaryContainer = Color(0xFFEDE8FF),
    secondary = Color(0xFFF472B6),
    onSecondary = Color(0xFF3E0825),
    secondaryContainer = Color(0xFF5D1640),
    onSecondaryContainer = Color(0xFFFCE7F3),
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
    surfaceContainerHighest = Color(0xFF342E54),
    outline = StudioOutline,
    outlineVariant = StudioOutlineSubtle
)

private val VoxLightColorScheme = lightColorScheme(
    primary = VoxViolet,
    onPrimary = PureWhite,
    primaryContainer = BlueMist,
    onPrimaryContainer = DeepBlueAccent,
    secondary = VoxMagenta,
    onSecondary = PureWhite,
    secondaryContainer = VoiceTealContainerLight,
    onSecondaryContainer = Color(0xFF8A164B),
    tertiary = ModAmber,
    onTertiary = PureWhite,
    tertiaryContainer = PastelStreakBg,
    onTertiaryContainer = Color(0xFF5C3700),
    error = LiveCoralLight,
    onError = PureWhite,
    errorContainer = LiveCoralContainerLight,
    onErrorContainer = Color(0xFF6B0A28),
    background = IceWhite,
    onBackground = VoxCharcoalInk,
    surface = PureWhite,
    onSurface = VoxCharcoalInk,
    surfaceVariant = BlueSurfaceTint,
    onSurfaceVariant = VoxSlateMuted,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = Color(0xFFFAF9FD),
    surfaceContainer = BlueSurfaceTint,
    surfaceContainerHigh = Color(0xFFECE8F6),
    surfaceContainerHighest = BlueMist,
    outline = BlueOutline,
    outlineVariant = BlueOutlineSubtle
)

private val PureWhiteBlueColorScheme = lightColorScheme(
    primary = Color(0xFF007AFF),
    onPrimary = PureWhite,
    primaryContainer = Color(0xFFE7F3FF),
    onPrimaryContainer = Color(0xFF0052A3),
    secondary = Color(0xFF0095F6),
    onSecondary = PureWhite,
    secondaryContainer = Color(0xFFDCEEFF),
    onSecondaryContainer = Color(0xFF004C8C),
    tertiary = Color(0xFF1D4ED8),
    onTertiary = PureWhite,
    tertiaryContainer = Color(0xFFDBEAFE),
    onTertiaryContainer = Color(0xFF1E3A8A),
    error = Color(0xFFE53935),
    onError = PureWhite,
    errorContainer = Color(0xFFFFEBEE),
    onErrorContainer = Color(0xFF8E0000),
    background = Color(0xFFF5F9FF),
    onBackground = Color(0xFF050505),
    surface = PureWhite,
    onSurface = Color(0xFF050505),
    surfaceVariant = Color(0xFFEFF5FD),
    onSurfaceVariant = Color(0xFF5A6577),
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = Color(0xFFF5F9FF),
    surfaceContainer = PureWhite,
    surfaceContainerHigh = PureWhite,
    surfaceContainerHighest = Color(0xFFEAF3FF),
    outline = Color(0xFFBCC9DB),
    outlineVariant = Color(0xFFDCE7F5)
)

private val PitchBlackBlueColorScheme = darkColorScheme(
    primary = Color(0xFF008EFF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF003B73),
    onPrimaryContainer = Color(0xFFD6ECFF),
    secondary = Color(0xFF0095F6),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF00355C),
    onSecondaryContainer = Color(0xFFD4EEFF),
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF002033),
    tertiaryContainer = Color(0xFF0A3A52),
    onTertiaryContainer = Color(0xFFE0F2FE),
    error = Color(0xFFFF453A),
    onError = Color.White,
    errorContainer = Color(0xFF5C0B0A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF0C0C0E),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF262628),
    onSurfaceVariant = Color(0xFFA8A8AE),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0E1015),
    surfaceContainer = Color(0xFF141820),
    surfaceContainerHigh = Color(0xFF161B24),
    surfaceContainerHighest = Color(0xFF222A38),
    outline = Color(0xFF323C4E),
    outlineVariant = Color(0xFF1F2633)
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
    background = Color(0xFFF3FBFA),
    onBackground = Color(0xFF0F2928),
    surface = PureWhite,
    onSurface = Color(0xFF0F2928),
    surfaceVariant = Color(0xFFE6F5F3),
    onSurfaceVariant = Color(0xFF3E6360),
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = Color(0xFFF8FDFC),
    surfaceContainer = Color(0xFFECF8F6),
    surfaceContainerHigh = Color(0xFFE0F3F0),
    surfaceContainerHighest = Color(0xFFCCFBF1),
    outline = Color(0xFFB5DDD8),
    outlineVariant = Color(0xFFD6EEEB)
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
    background = Color(0xFFFFF7F8),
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
    outline = Color(0xFFE8C0C9),
    outlineVariant = Color(0xFFF6DADF)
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
    primary = Color(0xFF818CF8),
    onPrimary = Color(0xFF0D0F2E),
    primaryContainer = Color(0xFF252A63),
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF00202E),
    secondaryContainer = Color(0xFF0E3F54),
    onSecondaryContainer = Color(0xFFE0F2FE),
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
    secondary = Color(0xFF4F46E5),
    onSecondary = PureWhite,
    secondaryContainer = Color(0xFFE0E7FF),
    onSecondaryContainer = Color(0xFF312E81),
    tertiary = Color(0xFFB45309),
    onTertiary = PureWhite,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    error = Color(0xFFDC2626),
    onError = PureWhite,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    background = Color(0xFFF4F6FA),
    onBackground = Color(0xFF0F172A),
    surface = PureWhite,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFEAEFF5),
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE8EEF5),
    surfaceContainerHighest = Color(0xFFDDE5EE),
    outline = Color(0xFFB6C2D2),
    outlineVariant = Color(0xFFD6DFE9)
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
    outline = Color(0xFFD0C2B4),
    outlineVariant = Color(0xFFE7DDD2)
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

private val VoxLightExtendedColors = buildLightVoxExtendedColors(
    scheme = VoxLightColorScheme,
    sigStart = Color(0xFF7B3FF2),
    sigMid = Color(0xFFA844F2),
    sigEnd = Color(0xFFE84393),
    btnStart = Color(0xFF5B5CF6),
    btnEnd = Color(0xFF7C3AED),
    activePillStart = VoxActivePillDarkStart,
    activePillEnd = VoxActivePillDarkEnd,
    iconCircleBg = VoxIconCircleLight,
    searchBg = Color(0xFFF7F6FC)
)

private val VoxDarkExtendedColors = buildDarkVoxExtendedColors(
    scheme = VoxDarkColorScheme,
    sigStart = Color(0xFF7C4DFF),
    sigMid = Color(0xFFA855F7),
    sigEnd = Color(0xFFEC4899),
    btnStart = Color(0xFF6D4AFF),
    btnEnd = Color(0xFF8B5CF6)
)

private val PureWhiteBlueExtendedColors = buildLightVoxExtendedColors(
    scheme = PureWhiteBlueColorScheme,
    sigStart = Color(0xFF007AFF),
    sigMid = Color(0xFF0088FF),
    sigEnd = Color(0xFF0095F6),
    btnStart = Color(0xFF007AFF),
    btnEnd = Color(0xFF0066E6),
    activePillStart = Color(0xFF007AFF),
    activePillEnd = Color(0xFF0066E6),
    iconCircleBg = Color(0xFFEFF5FD),
    iconCircleContent = Color(0xFF007AFF),
    searchBg = Color(0xFFF1F6FD),
    navSelectedContent = Color(0xFF007AFF)
)

private val PitchBlackBlueExtendedColors = buildDarkVoxExtendedColors(
    scheme = PitchBlackBlueColorScheme,
    sigStart = Color(0xFF008EFF),
    sigMid = Color(0xFF0084FF),
    sigEnd = Color(0xFF0095F6),
    btnStart = Color(0xFF0088FF),
    btnEnd = Color(0xFF0074F0),
    iconCircleBg = Color(0xFF1A1A1D),
    iconCircleContent = Color(0xFF008EFF),
    navBarSurface = Color(0xFF000000),
    navSelectedContent = Color(0xFF008EFF)
)

private val OceanBreezeExtendedColors = buildLightVoxExtendedColors(
    scheme = OceanBreezeColorScheme,
    sigStart = Color(0xFF0D9488),
    sigMid = Color(0xFF0891B2),
    sigEnd = Color(0xFF0284C7),
    btnStart = Color(0xFF0D9488),
    btnEnd = Color(0xFF0284C7),
    activePillStart = Color(0xFF112A2E),
    activePillEnd = Color(0xFF0F4C5C),
    iconCircleBg = Color(0xFFE6F4F2),
    searchBg = Color(0xFFF4FBF9)
)

private val SunsetCoralExtendedColors = buildLightVoxExtendedColors(
    scheme = SunsetCoralColorScheme,
    sigStart = Color(0xFFE11D48),
    sigMid = Color(0xFFF43F5E),
    sigEnd = Color(0xFFEA580C),
    btnStart = Color(0xFFE11D48),
    btnEnd = Color(0xFFDB2777),
    activePillStart = Color(0xFF2D1620),
    activePillEnd = Color(0xFF7A1A39),
    iconCircleBg = Color(0xFFFCEBF0),
    searchBg = Color(0xFFFFF8F9)
)

private val EmeraldDarkExtendedColors = buildDarkVoxExtendedColors(
    scheme = EmeraldDarkColorScheme,
    sigStart = Color(0xFF10B981),
    sigMid = Color(0xFF14B8A6),
    sigEnd = Color(0xFF06B6D4),
    btnStart = Color(0xFF10B981),
    btnEnd = Color(0xFF059669)
)

private val RoyalVioletExtendedColors = buildDarkVoxExtendedColors(
    scheme = RoyalVioletColorScheme,
    sigStart = Color(0xFF8B5CF6),
    sigMid = Color(0xFFC026D3),
    sigEnd = Color(0xFFEC4899),
    btnStart = Color(0xFF7C3AED),
    btnEnd = Color(0xFFA855F7)
)

private val ObsidianAmoledExtendedColors = buildDarkVoxExtendedColors(
    scheme = ObsidianAmoledColorScheme,
    sigStart = Color(0xFF6366F1),
    sigMid = Color(0xFF38BDF8),
    sigEnd = Color(0xFF22D3EE),
    btnStart = Color(0xFF4F46E5),
    btnEnd = Color(0xFF0284C7)
)

private val SlateExecutiveExtendedColors = buildLightVoxExtendedColors(
    scheme = SlateExecutiveColorScheme,
    sigStart = Color(0xFF334155),
    sigMid = Color(0xFF4338CA),
    sigEnd = Color(0xFF6366F1),
    btnStart = Color(0xFF334155),
    btnEnd = Color(0xFF475569),
    activePillStart = Color(0xFF1E293B),
    activePillEnd = Color(0xFF334155),
    iconCircleBg = Color(0xFFEDF1F7),
    searchBg = Color(0xFFF6F8FB)
)

private val WarmSandstoneExtendedColors = buildLightVoxExtendedColors(
    scheme = WarmSandstoneColorScheme,
    sigStart = Color(0xFF9A5B2C),
    sigMid = Color(0xFFC2722B),
    sigEnd = Color(0xFFD97706),
    btnStart = Color(0xFF9A5B2C),
    btnEnd = Color(0xFFB46B2E),
    activePillStart = Color(0xFF2C2017),
    activePillEnd = Color(0xFF6B3F1D),
    iconCircleBg = Color(0xFFF3ECE4),
    searchBg = Color(0xFFFAF7F2)
)

private val CarbonGoldExtendedColors = buildDarkVoxExtendedColors(
    scheme = CarbonGoldColorScheme,
    sigStart = Color(0xFFEAB308),
    sigMid = Color(0xFFF59E0B),
    sigEnd = Color(0xFFD97706),
    btnStart = Color(0xFFEAB308),
    btnEnd = Color(0xFFD97706)
)

private val NordicFrostExtendedColors = buildDarkVoxExtendedColors(
    scheme = NordicFrostColorScheme,
    sigStart = Color(0xFF38BDF8),
    sigMid = Color(0xFF22D3EE),
    sigEnd = Color(0xFF2DD4BF),
    btnStart = Color(0xFF0284C7),
    btnEnd = Color(0xFF0D9488)
)

val VoxBlueAccentLight = Color(0xFF007AFF)
val VoxBlueAccentDark = Color(0xFF008EFF)

private fun parseAccentHexOrNull(rawHex: String?): Color? {
    val trimmed = rawHex?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    return runCatching { Color(android.graphics.Color.parseColor(trimmed)) }.getOrNull()
}

/**
 * Resolves the single shared app-wide accent color from the user's equipped PTT theme,
 * falling back to [fallbackAccent] (or VOX blue) when no PTT theme is explicitly equipped.
 */
fun resolveVoxAccentColor(
    equippedPttTheme: PttThemeStyle?,
    isDark: Boolean,
    fallbackAccent: Color? = null
): Color {
    if (equippedPttTheme == null) {
        return fallbackAccent ?: if (isDark) VoxBlueAccentDark else VoxBlueAccentLight
    }
    val raw = parseAccentHexOrNull(equippedPttTheme.standbyColorHex)
        ?: return fallbackAccent ?: if (isDark) VoxBlueAccentDark else VoxBlueAccentLight
    return if (isDark && raw.luminance() < 0.16f) {
        lerp(raw, Color.White, 0.16f)
    } else {
        raw
    }
}

private fun resolveVoxAccentEndColor(
    equippedPttTheme: PttThemeStyle?,
    baseAccent: Color,
    isDark: Boolean,
    fallbackAccentEnd: Color? = null
): Color {
    if (equippedPttTheme == null) {
        return fallbackAccentEnd ?: if (isDark) Color(0xFF0074F0) else Color(0xFF0066E6)
    }
    val glow = parseAccentHexOrNull(equippedPttTheme.ringGlowHex)
    return if (glow != null) {
        lerp(baseAccent, glow, 0.34f)
    } else if (isDark) {
        lerp(baseAccent, Color.White, 0.16f)
    } else {
        lerp(baseAccent, Color.Black, 0.14f)
    }
}

private fun Color.readableAccentOnSurface(isDark: Boolean): Color = when {
    isDark && luminance() < 0.20f -> lerp(this, Color.White, 0.26f)
    !isDark && luminance() > 0.36f -> lerp(this, Color(0xFF0B0D18), 0.22f)
    else -> this
}

val LocalVoxColors = staticCompositionLocalOf { VoxLightExtendedColors }
val LocalVoxAccentColor = staticCompositionLocalOf { VoxBlueAccentLight }

/**
 * Convenience accessor for centralized VOX extended theme tokens.
 */
object VoxTheme {
    val colors: VoxExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalVoxColors.current

    val accent: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalVoxAccentColor.current

    val onAccent: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalVoxAccentColor.current.contrastingForeground()

    val layout: AppLayoutOption
        @Composable
        @ReadOnlyComposable
        get() = LocalAppLayout.current

    val popupStyle: VoxLayoutPopupStyle
        @Composable
        @ReadOnlyComposable
        get() = LocalAppLayout.current.popupStyle()

    val displayScale: DisplayScaleConfig
        @Composable
        @ReadOnlyComposable
        get() = LocalDisplayScale.current
}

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
    val colorScheme: ColorScheme,
    val extendedColors: VoxExtendedColors
) {
    CLASSIC_LIGHT(
        id = "classic_light",
        label = "VOX Classic",
        subtitle = "Airy Lilac & Violet",
        isDark = false,
        isProOnly = false,
        previewBg = Color(0xFFF7F5FC),
        previewSurface = Color(0xFFFFFFFF),
        previewAccent = Color(0xFF7B3FF2),
        colorScheme = VoxLightColorScheme,
        extendedColors = VoxLightExtendedColors
    ),
    MIDNIGHT_DARK(
        id = "midnight_dark",
        label = "Midnight Violet",
        subtitle = "Deep Studio Night",
        isDark = true,
        isProOnly = false,
        previewBg = Color(0xFF0C0A16),
        previewSurface = Color(0xFF151225),
        previewAccent = Color(0xFF9F84FF),
        colorScheme = VoxDarkColorScheme,
        extendedColors = VoxDarkExtendedColors
    ),
    PURE_WHITE_BLUE(
        id = "pure_white_blue",
        label = "White & Blue",
        subtitle = "Crisp White & Blue",
        isDark = false,
        isProOnly = false,
        previewBg = Color(0xFFFFFFFF),
        previewSurface = Color(0xFFF0F2F5),
        previewAccent = Color(0xFF007AFF),
        colorScheme = PureWhiteBlueColorScheme,
        extendedColors = PureWhiteBlueExtendedColors
    ),
    PITCH_BLACK_BLUE(
        id = "pitch_black_blue",
        label = "Black & Blue",
        subtitle = "True Black & Blue",
        isDark = true,
        isProOnly = false,
        previewBg = Color(0xFF000000),
        previewSurface = Color(0xFF262628),
        previewAccent = Color(0xFF008EFF),
        colorScheme = PitchBlackBlueColorScheme,
        extendedColors = PitchBlackBlueExtendedColors
    ),
    OCEAN_BREEZE(
        id = "ocean_breeze",
        label = "Ocean Breeze",
        subtitle = "Fresh Teal Light",
        isDark = false,
        isProOnly = true,
        previewBg = Color(0xFFF3FBFA),
        previewSurface = Color(0xFFFFFFFF),
        previewAccent = Color(0xFF0D9488),
        colorScheme = OceanBreezeColorScheme,
        extendedColors = OceanBreezeExtendedColors
    ),
    SUNSET_CORAL(
        id = "sunset_coral",
        label = "Sunset Coral",
        subtitle = "Warm Rose Light",
        isDark = false,
        isProOnly = true,
        previewBg = Color(0xFFFFF7F8),
        previewSurface = Color(0xFFFFFFFF),
        previewAccent = Color(0xFFE11D48),
        colorScheme = SunsetCoralColorScheme,
        extendedColors = SunsetCoralExtendedColors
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
        colorScheme = EmeraldDarkColorScheme,
        extendedColors = EmeraldDarkExtendedColors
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
        colorScheme = RoyalVioletColorScheme,
        extendedColors = RoyalVioletExtendedColors
    ),
    OBSIDIAN_AMOLED(
        id = "obsidian_amoled",
        label = "Obsidian Black",
        subtitle = "Pure AMOLED Dark",
        isDark = true,
        isProOnly = true,
        previewBg = Color(0xFF000000),
        previewSurface = Color(0xFF0B0E14),
        previewAccent = Color(0xFF818CF8),
        colorScheme = ObsidianAmoledColorScheme,
        extendedColors = ObsidianAmoledExtendedColors
    ),
    SLATE_EXECUTIVE(
        id = "slate_executive",
        label = "Slate Executive",
        subtitle = "Graphite Light",
        isDark = false,
        isProOnly = true,
        previewBg = Color(0xFFF4F6FA),
        previewSurface = Color(0xFFFFFFFF),
        previewAccent = Color(0xFF334155),
        colorScheme = SlateExecutiveColorScheme,
        extendedColors = SlateExecutiveExtendedColors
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
        colorScheme = WarmSandstoneColorScheme,
        extendedColors = WarmSandstoneExtendedColors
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
        colorScheme = CarbonGoldColorScheme,
        extendedColors = CarbonGoldExtendedColors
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
        colorScheme = NordicFrostColorScheme,
        extendedColors = NordicFrostExtendedColors
    );

    /**
     * Lockscreen vertical gradient colors harmonized with the active app theme:
     * Light themes render an airy off-white / soft-tinted canvas matching the VOX visual system;
     * dark themes render a deep studio canvas with high contrast.
     */
    fun lockScreenGradientColors(): Triple<Color, Color, Color> = when (this) {
        CLASSIC_LIGHT -> Triple(Color(0xFFF6F4FB), Color(0xFFF8F6FD), Color(0xFFFBF9FE))
        MIDNIGHT_DARK -> Triple(Color(0xFF0C0A16), Color(0xFF17122B), Color(0xFF090712))
        PURE_WHITE_BLUE -> Triple(Color(0xFFFFFFFF), Color(0xFFF6FAFF), Color(0xFFEBF4FF))
        PITCH_BLACK_BLUE -> Triple(Color(0xFF000000), Color(0xFF060B12), Color(0xFF000000))
        OCEAN_BREEZE -> Triple(Color(0xFFF2FBF9), Color(0xFFF6FCFB), Color(0xFFFAFDFD))
        SUNSET_CORAL -> Triple(Color(0xFFFFF6F8), Color(0xFFFFF9FA), Color(0xFFFFFCFD))
        EMERALD_DARK -> Triple(Color(0xFF061410), Color(0xFF0B2920), Color(0xFF04100C))
        ROYAL_VIOLET -> Triple(Color(0xFF120C24), Color(0xFF241448), Color(0xFF0D081A))
        OBSIDIAN_AMOLED -> Triple(Color(0xFF000000), Color(0xFF0B0E14), Color(0xFF000000))
        SLATE_EXECUTIVE -> Triple(Color(0xFFF3F6FA), Color(0xFFF7F9FC), Color(0xFFFBFCFE))
        WARM_SANDSTONE -> Triple(Color(0xFFFAF6F0), Color(0xFFFDFBF7), Color(0xFFFFFEFC))
        CARBON_GOLD -> Triple(Color(0xFF0F0E0B), Color(0xFF211C13), Color(0xFF090806))
        NORDIC_FROST -> Triple(Color(0xFF0D1520), Color(0xFF172738), Color(0xFF091018))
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
    private const val KEY_PTT_ACCENT_OVERRIDE = "ptt_accent_override_enabled"

    private val _selectedTheme = MutableStateFlow<AppThemeOption?>(null)
    val selectedTheme: StateFlow<AppThemeOption?> = _selectedTheme.asStateFlow()

    private val _resolvedTheme = MutableStateFlow<AppThemeOption?>(null)
    val resolvedTheme: StateFlow<AppThemeOption?> = _resolvedTheme.asStateFlow()

    private val _pttAccentOverrideEnabled = MutableStateFlow(false)
    val pttAccentOverrideEnabled: StateFlow<Boolean> = _pttAccentOverrideEnabled.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        runCatching {
            val prefs = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val savedId = prefs.getString(KEY_THEME_ID, null)
            val cachedResolvedId = prefs.getString(KEY_LAST_RESOLVED_THEME_ID, null)
            _selectedTheme.value = AppThemeOption.fromId(savedId)
            _resolvedTheme.value = AppThemeOption.fromId(cachedResolvedId) ?: _selectedTheme.value
            _pttAccentOverrideEnabled.value = prefs.getBoolean(KEY_PTT_ACCENT_OVERRIDE, false)
        }
    }

    fun setTheme(context: Context, option: AppThemeOption) {
        loaded = true
        val changed = _selectedTheme.value != option ||
            _resolvedTheme.value != option ||
            _pttAccentOverrideEnabled.value
        _selectedTheme.value = option
        _resolvedTheme.value = option
        _pttAccentOverrideEnabled.value = false
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_THEME_ID, option.id)
                .putString(KEY_LAST_RESOLVED_THEME_ID, option.id)
                .putBoolean(KEY_PTT_ACCENT_OVERRIDE, false)
                .apply()
        }
        if (changed) {
            runCatching { com.example.widget.VoxPttWidgetProvider.requestUpdate(context.applicationContext) }
        }
    }

    fun setPttAccentOverrideEnabled(context: Context, enabled: Boolean) {
        loaded = true
        _pttAccentOverrideEnabled.value = enabled
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_PTT_ACCENT_OVERRIDE, enabled)
                .apply()
        }
    }

    fun setResolvedThemeCache(context: Context, option: AppThemeOption) {
        val prefs = runCatching {
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }.getOrNull()
        val prevId = prefs?.getString(KEY_LAST_RESOLVED_THEME_ID, null)
        val changed = _resolvedTheme.value != option || prevId != option.id
        _resolvedTheme.value = option
        runCatching {
            prefs?.edit()
                ?.putString(KEY_LAST_RESOLVED_THEME_ID, option.id)
                ?.apply()
        }
        if (changed) {
            runCatching { com.example.widget.VoxPttWidgetProvider.requestUpdate(context.applicationContext) }
        }
    }

    fun getLastResolvedTheme(context: Context): AppThemeOption {
        ensureLoaded(context)
        val cachedId = runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_LAST_RESOLVED_THEME_ID, null)
        }.getOrNull()
        val resolved = AppThemeOption.fromId(cachedId)
            ?: _resolvedTheme.value
            ?: _selectedTheme.value
            ?: AppThemeOption.PURE_WHITE_BLUE
        if (_resolvedTheme.value != resolved) {
            _resolvedTheme.value = resolved
        }
        return resolved
    }

    fun resolveTheme(
        selected: AppThemeOption?,
        nightModeEnabled: Boolean,
        allowCustomThemes: Boolean = true
    ): AppThemeOption {
        val candidate = selected ?: if (nightModeEnabled) {
            AppThemeOption.PITCH_BLACK_BLUE
        } else {
            AppThemeOption.PURE_WHITE_BLUE
        }
        return if (!allowCustomThemes && candidate.isProOnly) {
            if (candidate.isDark) AppThemeOption.PITCH_BLACK_BLUE else AppThemeOption.PURE_WHITE_BLUE
        } else {
            candidate
        }
    }
}

val VoxStageShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VoxStageTheme(
    darkTheme: Boolean = false,
    themeOption: AppThemeOption? = null,
    equippedPttTheme: PttThemeStyle? = null,
    appLayoutOption: AppLayoutOption = AppLayoutOption.FLOATING_PILL,
    forceDarkStatusBarBackground: Boolean = false,
    displayScaleOverride: DisplayScalePreferencesState? = null,
    maxCombinedFontScale: Float = MAX_APP_EFFECTIVE_FONT_SCALE,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    remember(context) {
        DisplayScalePreferences.ensureLoaded(context)
        true
    }
    val persistedDisplayPrefs by DisplayScalePreferences.state.collectAsStateWithLifecycle()
    val resolvedDisplayPrefs = displayScaleOverride ?: persistedDisplayPrefs
    val currentDensity = LocalDensity.current
    val rawSystemFontScale = LocalUnscaledSystemFontScale.current ?: currentDensity.fontScale
    val (effectiveFontScale, wasClamped) = remember(
        rawSystemFontScale,
        resolvedDisplayPrefs.mode,
        maxCombinedFontScale
    ) {
        computeClampedFontScale(
            systemFontScale = rawSystemFontScale,
            mode = resolvedDisplayPrefs.mode,
            maxCombinedScale = maxCombinedFontScale
        )
    }
    val scaledDensity = remember(currentDensity.density, effectiveFontScale) {
        Density(
            density = currentDensity.density,
            fontScale = effectiveFontScale
        )
    }
    val displayScaleConfig = remember(
        resolvedDisplayPrefs,
        rawSystemFontScale,
        effectiveFontScale,
        wasClamped
    ) {
        DisplayScaleConfig(
            mode = resolvedDisplayPrefs.mode,
            biggerButtonsEnabled = resolvedDisplayPrefs.biggerButtonsEnabled,
            systemFontScale = rawSystemFontScale,
            effectiveFontScale = effectiveFontScale,
            wasClamped = wasClamped
        )
    }

    val resolvedOption = themeOption ?: if (darkTheme) AppThemeOption.PITCH_BLACK_BLUE else AppThemeOption.PURE_WHITE_BLUE
    val effectiveDark = resolvedOption.isDark
    val baseColorScheme = resolvedOption.colorScheme
    val baseExtendedColors = resolvedOption.extendedColors
    val hasPttOverride = equippedPttTheme != null
    val voxAccent = remember(equippedPttTheme, effectiveDark, baseColorScheme.primary) {
        resolveVoxAccentColor(
            equippedPttTheme = equippedPttTheme,
            isDark = effectiveDark,
            fallbackAccent = baseColorScheme.primary
        )
    }
    val voxAccentEnd = remember(equippedPttTheme, voxAccent, effectiveDark, baseExtendedColors.primaryButtonEnd) {
        resolveVoxAccentEndColor(
            equippedPttTheme = equippedPttTheme,
            baseAccent = voxAccent,
            isDark = effectiveDark,
            fallbackAccentEnd = baseExtendedColors.primaryButtonEnd
        )
    }
    val onVoxAccent = remember(voxAccent) { voxAccent.contrastingForeground() }
    val voxAccentReadable = remember(voxAccent, effectiveDark) {
        voxAccent.readableAccentOnSurface(effectiveDark)
    }
    val colorScheme = remember(
        resolvedOption,
        baseColorScheme,
        hasPttOverride,
        voxAccent,
        voxAccentEnd,
        onVoxAccent,
        effectiveDark
    ) {
        if (!hasPttOverride) {
            baseColorScheme
        } else {
            val accentContainer = if (effectiveDark) {
                lerp(voxAccent, baseColorScheme.surface, 0.72f)
            } else {
                lerp(voxAccent, PureWhite, 0.86f)
            }
            val onAccentContainer = if (effectiveDark) {
                lerp(voxAccent, Color.White, 0.72f)
            } else {
                lerp(voxAccent, Color(0xFF0B0D18), 0.38f)
            }
            val secondaryAccent = voxAccentEnd
            val onSecondaryAccent = secondaryAccent.contrastingForeground()
            val secondaryContainer = if (effectiveDark) {
                lerp(secondaryAccent, baseColorScheme.surface, 0.76f)
            } else {
                lerp(secondaryAccent, PureWhite, 0.88f)
            }
            val onSecondaryContainer = if (effectiveDark) {
                lerp(secondaryAccent, Color.White, 0.74f)
            } else {
                lerp(secondaryAccent, Color(0xFF0B0D18), 0.42f)
            }
            val tertiaryAccent = if (effectiveDark) {
                lerp(voxAccent, Color.White, 0.24f)
            } else {
                lerp(voxAccent, Color(0xFF0B0D18), 0.18f)
            }
            val tertiaryContainer = if (effectiveDark) {
                lerp(voxAccent, baseColorScheme.surface, 0.80f)
            } else {
                lerp(voxAccent, PureWhite, 0.90f)
            }
            val inversePrimary = if (effectiveDark) {
                lerp(voxAccent, Color(0xFF0B0D18), 0.25f)
            } else {
                lerp(voxAccent, Color.White, 0.42f)
            }
            val isDefaultBluePair = resolvedOption == AppThemeOption.PURE_WHITE_BLUE ||
                resolvedOption == AppThemeOption.PITCH_BLACK_BLUE
            if (isDefaultBluePair && !effectiveDark) {
                baseColorScheme.copy(
                    primary = voxAccent,
                    onPrimary = onVoxAccent,
                    primaryContainer = accentContainer,
                    onPrimaryContainer = onAccentContainer,
                    inversePrimary = inversePrimary,
                    secondary = secondaryAccent,
                    onSecondary = onSecondaryAccent,
                    secondaryContainer = secondaryContainer,
                    onSecondaryContainer = onSecondaryContainer,
                    tertiary = tertiaryAccent,
                    onTertiary = tertiaryAccent.contrastingForeground(),
                    tertiaryContainer = tertiaryContainer,
                    onTertiaryContainer = onAccentContainer,
                    surfaceTint = voxAccent,
                    background = lerp(PureWhite, voxAccent, 0.032f),
                    surfaceVariant = lerp(PureWhite, voxAccent, 0.065f),
                    surfaceContainerLow = lerp(PureWhite, voxAccent, 0.032f),
                    surfaceContainerHighest = lerp(PureWhite, voxAccent, 0.09f),
                    outline = lerp(Color(0xFFC2C6D0), voxAccent, 0.22f),
                    outlineVariant = lerp(Color(0xFFE2E5EC), voxAccent, 0.16f)
                )
            } else if (isDefaultBluePair && effectiveDark) {
                baseColorScheme.copy(
                    primary = voxAccent,
                    onPrimary = onVoxAccent,
                    primaryContainer = accentContainer,
                    onPrimaryContainer = onAccentContainer,
                    inversePrimary = inversePrimary,
                    secondary = secondaryAccent,
                    onSecondary = onSecondaryAccent,
                    secondaryContainer = secondaryContainer,
                    onSecondaryContainer = onSecondaryContainer,
                    tertiary = tertiaryAccent,
                    onTertiary = tertiaryAccent.contrastingForeground(),
                    tertiaryContainer = tertiaryContainer,
                    onTertiaryContainer = onAccentContainer,
                    surfaceTint = voxAccent,
                    surfaceContainerLow = lerp(Color(0xFF0E0E11), voxAccent, 0.045f),
                    surfaceContainer = lerp(Color(0xFF141418), voxAccent, 0.065f),
                    surfaceContainerHigh = lerp(Color(0xFF1A1A1F), voxAccent, 0.085f),
                    surfaceContainerHighest = lerp(Color(0xFF23232A), voxAccent, 0.11f),
                    outline = lerp(Color(0xFF3A3A44), voxAccent, 0.22f),
                    outlineVariant = lerp(Color(0xFF23232A), voxAccent, 0.15f)
                )
            } else {
                baseColorScheme.copy(
                    primary = voxAccent,
                    onPrimary = onVoxAccent,
                    primaryContainer = accentContainer,
                    onPrimaryContainer = onAccentContainer,
                    inversePrimary = inversePrimary,
                    secondary = secondaryAccent,
                    onSecondary = onSecondaryAccent,
                    secondaryContainer = secondaryContainer,
                    onSecondaryContainer = onSecondaryContainer,
                    tertiary = tertiaryAccent,
                    onTertiary = tertiaryAccent.contrastingForeground(),
                    tertiaryContainer = tertiaryContainer,
                    onTertiaryContainer = onAccentContainer,
                    surfaceTint = voxAccent
                )
            }
        }
    }
    val extendedColors = remember(
        baseExtendedColors,
        colorScheme,
        hasPttOverride,
        voxAccent,
        voxAccentEnd,
        voxAccentReadable,
        onVoxAccent,
        effectiveDark
    ) {
        if (!hasPttOverride) {
            baseExtendedColors.copy(
                accent = voxAccent,
                iconCircleContent = voxAccentReadable,
                navSelectedContent = voxAccentReadable,
                navIndicatorDot = voxAccent
            )
        } else {
            val accentMid = lerp(voxAccent, voxAccentEnd, 0.5f)
            val accentedProBadge = if (effectiveDark) {
                VoxBadgeTokens(
                    container = voxAccent.copy(alpha = 0.24f),
                    border = voxAccent.copy(alpha = 0.74f),
                    content = lerp(voxAccent, Color.White, 0.56f)
                )
            } else {
                VoxBadgeTokens(
                    container = lerp(voxAccent, PureWhite, 0.84f),
                    border = voxAccent.copy(alpha = 0.62f),
                    content = lerp(voxAccent, Color(0xFF0B0D18), 0.30f)
                )
            }
            val harmonizedIconCircleBg = if (effectiveDark) {
                lerp(colorScheme.surface, voxAccent, 0.14f)
            } else {
                lerp(PureWhite, voxAccent, 0.10f)
            }
            val harmonizedSearchBg = if (effectiveDark) {
                lerp(colorScheme.surfaceContainer, voxAccent, 0.06f)
            } else {
                lerp(PureWhite, voxAccent, 0.055f)
            }
            val harmonizedSearchBorder = if (effectiveDark) {
                lerp(colorScheme.outline, voxAccent, 0.26f).copy(alpha = 0.65f)
            } else {
                lerp(colorScheme.outline, voxAccent, 0.24f).copy(alpha = 0.68f)
            }
            baseExtendedColors.copy(
                accent = voxAccent,
                signatureGradientStart = voxAccent,
                signatureGradientMid = accentMid,
                signatureGradientEnd = voxAccentEnd,
                primaryButtonStart = voxAccent,
                primaryButtonEnd = voxAccentEnd,
                primaryButtonContent = onVoxAccent,
                activePillStart = voxAccent,
                activePillEnd = voxAccentEnd,
                activePillContent = onVoxAccent,
                iconCircleContainer = harmonizedIconCircleBg,
                iconCircleContent = voxAccentReadable,
                cardBorder = colorScheme.outlineVariant,
                subtleCardSurface = colorScheme.surfaceContainer,
                searchFieldSurface = harmonizedSearchBg,
                searchFieldBorder = harmonizedSearchBorder,
                navBarBorder = colorScheme.outlineVariant,
                navSelectedContent = voxAccentReadable,
                navIndicatorDot = voxAccent,
                proBadge = accentedProBadge
            )
        }
    }
    val layoutShapes = appLayoutOption.materialShapes()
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
    CompositionLocalProvider(
        LocalUnscaledSystemFontScale provides rawSystemFontScale,
        LocalDensity provides scaledDensity,
        LocalDisplayScale provides displayScaleConfig,
        LocalVoxColors provides extendedColors,
        LocalVoxAccentColor provides voxAccent,
        LocalAppLayout provides appLayoutOption
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = layoutShapes,
            content = content
        )
    }
}

/**
 * Returns a high-contrast foreground color (dark ink on bright fills, crisp white on deep fills)
 * so text and icons on buttons, chips, and segmented tabs remain clearly legible in every theme.
 */
fun Color.contrastingForeground(): Color =
    if (this == Color.Unspecified) Color.White else if (luminance() > 0.34f) Color(0xFF151626) else Color.White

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
