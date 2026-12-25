package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.defaultMinSize
import com.example.data.PttChirpStyle
import com.example.data.PttThemeStyle
import com.example.data.StaffTier
import com.example.data.UserProfile
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoxTheme
import com.example.ui.theme.contrastingForeground

private fun PttThemeStyle.compactDisplayName(): String = when (this) {
    PttThemeStyle.CLASSIC -> "Classic Emerald"
    PttThemeStyle.NEON_MAGENTA -> "Neon Magenta"
    PttThemeStyle.TACTICAL_CYAN -> "Cyber Cyan"
    PttThemeStyle.SOLAR_GOLD -> "Solar Gold"
    PttThemeStyle.ROYAL_PURPLE -> "Royal Purple"
    PttThemeStyle.INFERNO_CRIMSON -> "Inferno Red"
}

private fun PttThemeStyle.shortTileName(): String = when (this) {
    PttThemeStyle.CLASSIC -> "Emerald"
    PttThemeStyle.NEON_MAGENTA -> "Magenta"
    PttThemeStyle.TACTICAL_CYAN -> "Cyan"
    PttThemeStyle.SOLAR_GOLD -> "Gold"
    PttThemeStyle.ROYAL_PURPLE -> "Purple"
    PttThemeStyle.INFERNO_CRIMSON -> "Crimson"
}

/**
 * Custom PTT Button Themes shop card rendered in Profile -> Settings & Points.
 * Users can spend earned or bought points to unlock custom floating PTT button colors
 * and animated glowing rings, which also drive the shared app accent token.
 */
@Composable
fun PttCustomizationShopCard(
    userProfile: UserProfile?,
    isProcessingWallet: Boolean,
    onSelectOrBuyTheme: (PttThemeStyle) -> Unit,
    onSelectOrBuyChirp: (PttChirpStyle) -> Unit = {},
    modifier: Modifier = Modifier,
    staffTier: StaffTier = StaffTier.USER
) {
    val equippedTheme = userProfile?.equippedPttThemeOrNull()
    val sharedAccent = VoxTheme.accent
    val formattedPoints = userProfile?.formattedPointsBalance() ?: "0 pts"

    val previewStandby = remember(equippedTheme, sharedAccent) {
        equippedTheme?.let { parseHexColor(it.standbyColorHex) } ?: sharedAccent
    }
    val previewGlow = remember(equippedTheme, sharedAccent) {
        equippedTheme?.let { parseHexColor(it.ringGlowHex) } ?: sharedAccent
    }
    val previewHasPulse = equippedTheme?.hasPulseRing == true

    val pulseTransition = rememberInfiniteTransition(label = "ptt_shop_preview_pulse")
    val previewPulseScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ptt_shop_pulse_scale"
    )

    VoxChatBlockRow(
        modifier = modifier.testTag("ptt_customization_shop_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Custom PTT Button Themes",
                        tint = sharedAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "PTT Button Themes",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Customize your PTT orb & app accent color",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                ) {
                    Text(
                        text = formattedPoints,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = sharedAccent,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Live Equipped Preview Banner
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(
                    1.dp,
                    if (previewHasPulse) previewGlow.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(56.dp)
                    ) {
                        if (previewHasPulse) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .scale(previewPulseScale)
                                    .clip(CircleShape)
                                    .background(previewGlow.copy(alpha = 0.28f))
                                    .border(BorderStroke(2.dp, previewGlow.copy(alpha = 0.75f)), CircleShape)
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(previewStandby)
                                .border(
                                    BorderStroke(
                                        width = if (previewHasPulse) 2.5.dp else 2.dp,
                                        color = if (previewHasPulse) previewGlow else Color.White
                                    ),
                                    CircleShape
                                )
                        ) {
                            Text(
                                text = "PTT",
                                color = previewStandby.contrastingForeground(),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (equippedTheme != null) {
                                "Equipped: ${equippedTheme.compactDisplayName()}"
                            } else {
                                "Default: VOX Blue"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = equippedTheme?.subtitle
                                ?: "Pick any color below to style your PTT & app accent",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Floating PTT Button Colors & Glowing Rings (Compact 3-column x 2-row grid)
            Text(
                text = "Floating PTT Colors & Glow Rings",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ptt_theme_compact_grid"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PttThemeStyle.entries.chunked(3).forEach { rowThemes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowThemes.forEach { theme ->
                            val isFreeTheme = theme.pricePoints == 0L || staffTier.isStaff()
                            val owned = userProfile?.ownsPttTheme(theme, staffTier) == true || staffTier.isStaff()
                            val equipped = equippedTheme == theme
                            val swatchColor = remember(theme) { parseHexColor(theme.standbyColorHex) }
                            val ringColor = remember(theme) { parseHexColor(theme.ringGlowHex) }

                            val statusLabel = when {
                                equipped -> "Equipped"
                                isFreeTheme -> "Free"
                                owned -> "Owned"
                                else -> "${theme.pricePoints} pts"
                            }
                            val statusColor = when {
                                equipped -> SafetyEmerald
                                owned || isFreeTheme -> sharedAccent
                                else -> ModAmber
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (equipped) {
                                    swatchColor.copy(alpha = 0.15f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                },
                                border = BorderStroke(
                                    width = if (equipped) 1.5.dp else 1.dp,
                                    color = if (equipped) swatchColor else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(enabled = !isProcessingWallet) {
                                        onSelectOrBuyTheme(theme)
                                    }
                                    .testTag("ptt_theme_item_${theme.id}")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (theme.hasPulseRing) ringColor.copy(alpha = 0.26f)
                                                else swatchColor.copy(alpha = 0.14f)
                                            )
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor)
                                                .border(
                                                    BorderStroke(
                                                        width = 1.5.dp,
                                                        color = if (theme.hasPulseRing) ringColor else Color.White
                                                    ),
                                                    CircleShape
                                                )
                                        )
                                    }
                                    Text(
                                        text = theme.shortTileName(),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = statusLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 10.5.sp
                                        ),
                                        color = statusColor,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        repeat(3 - rowThemes.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
