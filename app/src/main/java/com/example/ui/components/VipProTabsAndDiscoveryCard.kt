package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppConfig
import com.example.data.StaffTier
import com.example.data.UserProfile
import com.example.ui.theme.VoxTheme

@Composable
fun VipProTabsAndDiscoveryCard(
    userProfile: UserProfile?,
    staffTier: StaffTier,
    hiddenNavTabs: Set<String>,
    appConfigHiddenTabs: Set<String>,
    onToggleHideTab: (tabKey: String, hidden: Boolean) -> Unit,
    onSetHiddenFromDiscovery: (Boolean) -> Unit,
    onUpgradeToVipPro: () -> Unit,
    cardTestTag: String = "vip_pro_tabs_and_discovery_card",
    modifier: Modifier = Modifier
) {
    var isExpanded by rememberSaveable(cardTestTag) { mutableStateOf(false) }
    val vox = VoxTheme.colors
    val canCustomize = userProfile?.canHideTabsAndDiscovery(staffTier) == true
    val isHiddenFromDiscovery = userProfile?.hiddenFromDiscovery == true

    VipCardContainer(
        borderColor = if (canCustomize) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        } else {
            vox.cardBorder
        },
        modifier = modifier.testTag(cardTestTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (isExpanded) 12.dp else 0.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { isExpanded = !isExpanded }
                    .testTag("${cardTestTag}_header")
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (canCustomize) vox.proBadge.container
                            else MaterialTheme.colorScheme.secondaryContainer
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (canCustomize) Icons.Rounded.VisibilityOff else Icons.Rounded.Lock,
                        contentDescription = "VIP Pro Tabs and Discovery Privacy",
                        tint = if (canCustomize) vox.proBadge.content else MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Tabs & Discovery Privacy",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isExpanded) {
                            if (canCustomize) {
                                "Hide unused navigation tabs and control Discovery visibility."
                            } else {
                                "VIP Pro unlocks hiding Reels, Discovery, or Rooms tabs and hiding from Discovery."
                            }
                        } else {
                            if (canCustomize) {
                                "Manage hidden tabs & Discovery visibility"
                            } else {
                                "VIP Pro privacy controls · Tap to preview"
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!canCustomize) {
                    VipStatusPill(
                        text = "VIP PRO",
                        accent = MaterialTheme.colorScheme.secondary
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse VIP Pro Tabs and Discovery Privacy" else "Expand VIP Pro Tabs and Discovery Privacy",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (canCustomize) 1f else 0.72f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "HIDE NAVIGATION TABS",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = vox.proBadge.content
                            )

                            VipProPrivacyToggleRow(
                                icon = Icons.Rounded.VideoLibrary,
                                title = "Hide Reels Tab",
                                subtitle = if (AppConfig.TAB_REELS in appConfigHiddenTabs) {
                                    "Already hidden globally by VOX"
                                } else {
                                    "Remove the Reels tab from your navigation bar"
                                },
                                checked = AppConfig.TAB_REELS in hiddenNavTabs,
                                enabled = canCustomize,
                                onCheckedChange = { hidden: Boolean ->
                                    onToggleHideTab(AppConfig.TAB_REELS, hidden)
                                },
                                switchTestTag = "${cardTestTag}_hide_reels_switch"
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                            VipProPrivacyToggleRow(
                                icon = Icons.Rounded.Explore,
                                title = "Hide Discovery Tab",
                                subtitle = if (AppConfig.TAB_DISCOVER in appConfigHiddenTabs) {
                                    "Already hidden globally by VOX"
                                } else {
                                    "Remove the Discovery tab from your navigation bar"
                                },
                                checked = AppConfig.TAB_DISCOVER in hiddenNavTabs,
                                enabled = canCustomize,
                                onCheckedChange = { hidden: Boolean ->
                                    onToggleHideTab(AppConfig.TAB_DISCOVER, hidden)
                                },
                                switchTestTag = "${cardTestTag}_hide_discovery_switch"
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                            VipProPrivacyToggleRow(
                                icon = Icons.Rounded.GraphicEq,
                                title = "Hide Rooms Tab",
                                subtitle = if (AppConfig.TAB_ROOMS in appConfigHiddenTabs) {
                                    "Already hidden globally by VOX"
                                } else {
                                    "Remove the Rooms tab from your navigation bar"
                                },
                                checked = AppConfig.TAB_ROOMS in hiddenNavTabs,
                                enabled = canCustomize,
                                onCheckedChange = { hidden: Boolean ->
                                    onToggleHideTab(AppConfig.TAB_ROOMS, hidden)
                                },
                                switchTestTag = "${cardTestTag}_hide_rooms_switch"
                            )

                            Text(
                                text = "Chats and Profile always stay visible so you can restore hidden tabs anytime.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (canCustomize && isHiddenFromDiscovery) {
                                vox.proBadge.border.copy(alpha = 0.72f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (canCustomize || isHiddenFromDiscovery) 1f else 0.72f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "DISCOVERY VISIBILITY",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = vox.proBadge.content
                            )
                            VipProPrivacyToggleRow(
                                icon = Icons.Rounded.PersonOff,
                                title = "Hide Me from Discovery",
                                subtitle = if (isHiddenFromDiscovery) {
                                    "Hidden · Your profile, suggested card, top lists, and public Discovery feed posts won't appear in Discovery"
                                } else {
                                    "Opt out of appearing in Discovery browse, suggested friends, and top lists"
                                },
                                checked = isHiddenFromDiscovery,
                                enabled = canCustomize || isHiddenFromDiscovery,
                                onCheckedChange = { hide: Boolean ->
                                    onSetHiddenFromDiscovery(hide)
                                },
                                switchTestTag = "${cardTestTag}_hide_from_discovery_switch"
                            )
                        }
                    }

                    if (!canCustomize) {
                        Button(
                            onClick = onUpgradeToVipPro,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("${cardTestTag}_upgrade_button")
                        ) {
                            Text(
                                text = "Upgrade to VIP Pro",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VipProPrivacyToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTestTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (checked && enabled) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(20.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier.testTag(switchTestTag)
        )
    }
}
