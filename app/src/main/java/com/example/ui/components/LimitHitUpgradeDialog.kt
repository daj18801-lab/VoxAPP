package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.MinutePackType
import com.example.data.ProTier
import com.example.data.UsageLimitType
import com.example.media.UsageLimitHitPrompt
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoxTheme
import com.example.ui.theme.contrastingForeground

/**
 * Instant-conversion popup shown the exact moment a Free or VOX Pro user hits a usage or feature
 * limit. Offers one-tap PTT / Voice Call Minute Packs (when applicable), membership upgrade CTAs,
 * and a "Don't show again for 24 hours" suppression checkbox.
 */
@Composable
fun LimitHitUpgradeDialog(
    prompt: UsageLimitHitPrompt,
    onDismiss: (suppress24h: Boolean) -> Unit,
    onUpgradeTier: (ProTier) -> Unit,
    onComparePlans: () -> Unit,
    onBuyMinutePack: ((MinutePackType) -> Unit)? = null,
    onOpenStore: (() -> Unit)? = null
) {
    var dontShowFor24Hours by remember(prompt.limitType) { mutableStateOf(false) }

    val vox = VoxTheme.colors
    val popup = VoxTheme.popupStyle
    val recommended = prompt.recommendedTier
    val accentColor = when (recommended) {
        ProTier.VIP_PRO -> MaterialTheme.colorScheme.secondary
        ProTier.PRO -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.primary
    }
    val accentForeground = accentColor.contrastingForeground()
    val featureIcon: ImageVector = when (prompt.limitType) {
        UsageLimitType.PTT_MONTHLY -> Icons.Rounded.Radio
        UsageLimitType.VOICE_NOTE_MONTHLY -> Icons.Rounded.Mic
        UsageLimitType.VOICE_DAILY, UsageLimitType.VOICE_MONTHLY -> Icons.Rounded.PhoneInTalk
        UsageLimitType.VIDEO_DAILY, UsageLimitType.VIDEO_MONTHLY -> Icons.Rounded.Videocam
        UsageLimitType.STORIES_WEEKLY -> Icons.Rounded.AutoStories
        UsageLimitType.CUSTOM_THEME -> Icons.Rounded.Palette
        UsageLimitType.SAVED_MEDIA_TOTAL -> Icons.Rounded.Bookmark
    }
    val quickMinutePacks: List<MinutePackType> = when (prompt.limitType) {
        UsageLimitType.PTT_MONTHLY -> MinutePackType.pttPacks()
        UsageLimitType.VOICE_DAILY, UsageLimitType.VOICE_MONTHLY -> MinutePackType.voicePacks()
        else -> emptyList()
    }
    val minutePackSectionTitle = when (prompt.limitType) {
        UsageLimitType.PTT_MONTHLY -> "Buy More PTT Minutes"
        UsageLimitType.VOICE_DAILY, UsageLimitType.VOICE_MONTHLY -> "Buy More Voice Call Minutes"
        else -> ""
    }

    Dialog(
        onDismissRequest = { onDismiss(dontShowFor24Hours) },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = popup.dialogShape,
            color = popup.surfaceColor(vox),
            tonalElevation = 8.dp,
            shadowElevation = popup.shadowElevation,
            border = popup.borderStroke(vox, accentColor),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("limit_hit_upgrade_dialog")
        ) {
            VoxLayoutAccentFrame(accentColor = accentColor) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Header banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = 0.22f),
                                    LiveCoral.copy(alpha = 0.14f)
                                )
                            )
                        )
                        .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = featureIcon,
                                contentDescription = prompt.limitType.label,
                                tint = accentColor,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = LiveCoral
                                ) {
                                    Text(
                                        text = "LIMIT REACHED",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Text(
                                        text = prompt.usageBadgeText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = prompt.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = { onDismiss(dontShowFor24Hours) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("limit_hit_close_icon")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close limit popup",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Body
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = prompt.explanation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Quick PTT / Voice Minute Packs section
                    if (quickMinutePacks.isNotEmpty() && onBuyMinutePack != null) {
                        val packAccent = if (prompt.limitType == UsageLimitType.PTT_MONTHLY) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.secondary
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = vox.subtleCardSurface,
                            border = BorderStroke(1.dp, packAccent.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("limit_hit_minute_packs_section")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = minutePackSectionTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                quickMinutePacks.forEach { pack ->
                                    val isBundle = pack == MinutePackType.PTT_500_VIP || pack == MinutePackType.VOICE_500_COLOR
                                    val rowAccent = if (isBundle) MaterialTheme.colorScheme.tertiary else packAccent
                                    Surface(
                                        onClick = { onBuyMinutePack(pack) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = vox.cardSurface,
                                        border = BorderStroke(
                                            if (isBundle) 1.5.dp else 1.dp,
                                            rowAccent.copy(alpha = if (isBundle) 0.55f else 0.32f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .testTag("limit_hit_buy_pack_${pack.name.lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = pack.title,
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = pack.perkSummary,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = rowAccent
                                            ) {
                                                Text(
                                                    text = pack.priceLabel,
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = rowAccent.contrastingForeground(),
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (onOpenStore != null) {
                                    OutlinedButton(
                                        onClick = onOpenStore,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("limit_hit_open_store_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ShoppingBag,
                                            contentDescription = null,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Open In-App Store",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Recommended upgrade card
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = accentColor.copy(alpha = 0.09f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.32f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when (recommended) {
                                        ProTier.PRO -> "Or Upgrade to VOX Pro"
                                        ProTier.VIP_PRO -> "Or Upgrade to VIP Pro"
                                        else -> "VIP Pro Allowance"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (recommended != null) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = accentColor
                                    ) {
                                        Text(
                                            text = recommended.priceLabel,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = accentForeground,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            prompt.upgradeBenefits.forEach { benefit ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = SafetyEmerald,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(16.dp)
                                    )
                                    Text(
                                        text = benefit,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    // Action buttons
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (recommended != null) {
                            Button(
                                onClick = { onUpgradeTier(recommended) },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accentColor,
                                    contentColor = accentForeground
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("limit_hit_upgrade_cta_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RocketLaunch,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Upgrade to ${recommended.label} · ${recommended.priceLabel}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                                )
                            }

                            OutlinedButton(
                                onClick = onComparePlans,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("limit_hit_compare_plans_button")
                            ) {
                                Text(
                                    text = "Compare VOX Pro & VIP Pro Plans",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }

                        // Don't show again for 24 hours checkbox row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { dontShowFor24Hours = !dontShowFor24Hours }
                                .padding(horizontal = 4.dp)
                                .testTag("limit_hit_suppress_24h_checkbox")
                        ) {
                            Checkbox(
                                checked = dontShowFor24Hours,
                                onCheckedChange = { dontShowFor24Hours = it }
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Don't show this popup again for 24 hours",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        TextButton(
                            onClick = { onDismiss(dontShowFor24Hours) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("limit_hit_dismiss_button")
                        ) {
                            Text(
                                text = if (recommended != null) "Not Now" else "Got It",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
            }
        }
    }
}
