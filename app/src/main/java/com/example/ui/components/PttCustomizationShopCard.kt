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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PttChirpStyle
import com.example.data.PttThemeStyle
import com.example.data.StaffTier
import com.example.data.UserProfile
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald

/**
 * Custom PTT Button Themes shop card rendered in Profile -> Settings & Points.
 * Users can spend earned or bought points to unlock custom floating PTT button colors
 * and animated glowing rings.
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
    val activeTheme = userProfile?.selectedPttThemeEnum() ?: PttThemeStyle.CLASSIC
    val pointsBalance = userProfile?.pointsBalance ?: 0L

    val previewStandby = remember(activeTheme) { parseHexColor(activeTheme.standbyColorHex) }
    val previewGlow = remember(activeTheme) { parseHexColor(activeTheme.ringGlowHex) }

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

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ptt_customization_shop_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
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
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "PTT Button Themes",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Customize your floating PTT button colors & glow rings",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                ) {
                    Text(
                        text = "$pointsBalance pts",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            // Live Equipped Preview Banner
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(
                    1.dp,
                    if (activeTheme.hasPulseRing) previewGlow.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(62.dp)
                    ) {
                        if (activeTheme.hasPulseRing) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .scale(previewPulseScale)
                                    .clip(CircleShape)
                                    .background(previewGlow.copy(alpha = 0.28f))
                                    .border(BorderStroke(2.dp, previewGlow.copy(alpha = 0.75f)), CircleShape)
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(previewStandby)
                                .border(
                                    BorderStroke(
                                        width = if (activeTheme.hasPulseRing) 2.5.dp else 2.dp,
                                        color = if (activeTheme.hasPulseRing) previewGlow else Color.White
                                    ),
                                    CircleShape
                                )
                        ) {
                            Text(
                                text = "PTT",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Equipped: ${activeTheme.label}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = activeTheme.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Floating PTT Button Colors & Glowing Rings
            Text(
                text = "Floating PTT Colors & Glow Rings",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            PttThemeStyle.entries.chunked(2).forEach { rowThemes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowThemes.forEach { theme ->
                        val owned = userProfile?.ownsPttTheme(theme, staffTier) == true || staffTier.isStaff()
                        val equipped = activeTheme == theme
                        val swatchColor = remember(theme) { parseHexColor(theme.standbyColorHex) }
                        val ringColor = remember(theme) { parseHexColor(theme.ringGlowHex) }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (equipped) {
                                swatchColor.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            },
                            border = BorderStroke(
                                width = if (equipped) 1.5.dp else 1.dp,
                                color = if (equipped) swatchColor else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clickable(enabled = !isProcessingWallet) {
                                    onSelectOrBuyTheme(theme)
                                }
                                .testTag("ptt_theme_item_${theme.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (theme.hasPulseRing) ringColor.copy(alpha = 0.25f)
                                                else Color.Transparent
                                            )
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor)
                                                .border(
                                                    BorderStroke(
                                                        width = 2.dp,
                                                        color = if (theme.hasPulseRing) ringColor else Color.White
                                                    ),
                                                    CircleShape
                                                )
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = theme.label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = when {
                                                equipped -> "Equipped"
                                                staffTier.isStaff() && theme.pricePoints > 0L -> "Free · Tap to equip"
                                                owned -> "Owned · Tap to equip"
                                                else -> "${theme.pricePoints} pts"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = when {
                                                equipped -> SafetyEmerald
                                                owned -> MaterialTheme.colorScheme.primary
                                                else -> ModAmber
                                            }
                                        )
                                    }
                                }
                                Text(
                                    text = theme.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (rowThemes.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
