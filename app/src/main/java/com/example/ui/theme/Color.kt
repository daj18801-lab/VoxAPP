package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// VOX Airy Lilac & Violet-Magenta Signature Palette (Default Light Theme)
val PureWhite = Color(0xFFFFFFFF)
val IceWhite = Color(0xFFF7F5FC)          // Airy off-white / soft lilac-tinted canvas
val BlueMist = Color(0xFFEDE8FF)          // Soft pastel lavender container
val BlueSurfaceTint = Color(0xFFF2EFF9)   // Soft lilac bubble / segmented bar track
val BlueOutline = Color(0xFFD5CFE6)       // Crisp cool-lilac border
val BlueOutlineSubtle = Color(0xFFE6E2F0) // Hairline divider / card border
val UnifiedCardBorderLight = Color(0xFFE5E7EB)  // Crisp light-mode unified card hairline border
val UnifiedCardDividerLight = Color(0xFFEEF2F6) // Soft light-mode internal horizontal/vertical section divider
val VoxViolet = Color(0xFF6D4AFF)         // Solid violet-indigo primary accent (+ New Chat, mic buttons)
val VoxVioletDeep = Color(0xFF5535E8)     // Deeper indigo-violet for pressed / secondary accent
val VoxMagenta = Color(0xFFE84393)        // Signature vibrant magenta gradient end
val VoxOrchid = Color(0xFF9B4DFF)         // Mid-tone violet-orchid gradient bridge
val VoxCharcoalInk = Color(0xFF1B1C2E)    // High-contrast dark slate/charcoal primary text
val VoxInkPrimary = VoxCharcoalInk
val VoxSlateMuted = Color(0xFF5D6078)     // Cool slate secondary text
val VoxIconCircleLight = Color(0xFFEEF0F7)// Soft lavender-slate circular icon button surface
val VoxActivePillDarkStart = Color(0xFF1F2437) // Deep charcoal-slate active pill start
val VoxActivePillDarkEnd = Color(0xFF4B2A85)   // Deep violet active pill end

// Legacy semantic aliases updated to the unified VOX signature palette
val SnapBlue = VoxViolet
val RoyalBlue = VoxVioletDeep
val DeepBlueAccent = Color(0xFF3E22B0)
val SkyBlueGlow = Color(0xFFA78BFA)
val InkNavy = VoxCharcoalInk
val SlateBlueText = VoxSlateMuted

// Midnight Studio Dark Palette (Default Dark Mode Toggle)
val StudioObsidian = Color(0xFF0C0A16)
val StudioMidnight = Color(0xFF151225)
val StudioSlate = Color(0xFF1E1A33)
val StudioElevated = Color(0xFF282342)
val StudioOutline = Color(0xFF3E3761)
val StudioOutlineSubtle = Color(0xFF282342)

// Brand & Broadcast Semantic Accents
val ElectricIndigo = VoxViolet
val ElectricIndigoBright = Color(0xFF9F84FF)
val ElectricIndigoContainer = Color(0xFF2B1F5C)
val LiveCoral = Color(0xFFE5396B)
val LiveCoralContainer = Color(0xFF4A1226)
val VoiceCyan = Color(0xFF7C4DFF)
val VoiceCyanContainer = Color(0xFF281D52)
val ModAmber = Color(0xFFD9820B)
val ModAmberContainer = Color(0xFF422C08)
val SafetyEmerald = Color(0xFF10A364)
val PresenceOnlineGreen = Color(0xFF22C55E)
val PresenceOfflineRed = Color(0xFFEF4444)

// Soft Pastel Pill Badge Tokens (Light Theme)
val PastelAdminBg = Color(0xFFFCE8EE)
val PastelAdminBorder = Color(0xFFF3B5C8)
val PastelAdminText = Color(0xFFC92E63)

val PastelSupportBg = Color(0xFFE6F9F0)
val PastelSupportBorder = Color(0xFF9FE0C1)
val PastelSupportText = Color(0xFF0E8A55)

val PastelStreakBg = Color(0xFFFEF6E4)
val PastelStreakBorder = Color(0xFFF4CF7B)
val PastelStreakText = Color(0xFFB86D04)

val PastelProBg = Color(0xFFEDE8FF)
val PastelProBorder = Color(0xFFC5B4FF)
val PastelProText = Color(0xFF5535E8)

val PastelDangerBg = Color(0xFFFFF0F3)
val PastelDangerBorder = Color(0xFFF4A7B9)
val PastelDangerText = Color(0xFFDC2658)

// Role-Coded Username Colors:
// Free = White (Dark) / Charcoal (Light), Pro = Blue, Support = Green, Admins = Rose-Red,
// Room Creators / Room Admins / Room Co-Admins = Purple
val UserNameBlueDark = Color(0xFF60A5FA)
val UserNameBlueLight = Color(0xFF1D4ED8)
val SupportNameGreenDark = Color(0xFF2EE68A)
val SupportNameGreenLight = Color(0xFF0E8A55)
val AdminNameRedDark = Color(0xFFFF5C7C)
val AdminNameRedLight = Color(0xFFC92E63)
val RoomLeaderPurpleDark = Color(0xFFC084FC)
val RoomLeaderPurpleLight = Color(0xFF7C3AED)
val VipProNamePurpleDark = Color(0xFFC084FC)
val VipProNamePurpleLight = Color(0xFF7C3AED)
val BusinessNameGoldDark = Color(0xFFFFD54F)
val BusinessNameGoldLight = Color(0xFFB8860B)

// Text Colors (Dark)
val TextPrimaryDark = Color(0xFFF6F4FF)
val TextSecondaryDark = Color(0xFFB8B2D4)
val TextMutedDark = Color(0xFF938CB5)

// Light Palette Aliases
val StudioPaper = IceWhite
val StudioSurfaceLight = PureWhite
val StudioSurfaceVariantLight = BlueMist
val StudioOutlineLight = BlueOutline
val ElectricIndigoLight = VoxViolet
val ElectricIndigoContainerLight = BlueMist
val VoiceTealLight = VoxMagenta
val VoiceTealContainerLight = Color(0xFFFCE7F3)
val LiveCoralLight = Color(0xFFDC2658)
val LiveCoralContainerLight = Color(0xFFFFE4EC)
val TextPrimaryLight = InkNavy
val TextSecondaryLight = SlateBlueText

val AvatarAccentHexPalette = listOf(
    // Violets, Indigos & Blues
    "#7C3AED",
    "#6366F1",
    "#A855F7",
    "#0088FF",
    "#2563EB",
    "#3B82F6",
    "#0284C7",
    "#0EA5E9",
    // Teals & Greens
    "#06B6D4",
    "#14B8A6",
    "#10B981",
    "#22C55E",
    "#84CC16",
    // Yellows, Golds & Oranges
    "#EAB308",
    "#F59E0B",
    "#F97316",
    "#EA580C",
    // Reds, Corals & Magentas
    "#EF4444",
    "#E84393",
    "#EC4899",
    "#F472B6",
    "#FF3B5C",
    // Neutrals
    "#64748B",
    "#475569"
)
