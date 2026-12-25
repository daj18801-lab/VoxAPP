package com.example

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.QuickCreateMode
import com.example.ui.theme.AppLayoutOption
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.VoxTheme
import com.example.ui.theme.contrastingForeground

@Composable
private fun NavDestinationBadgeIcon(
    dest: TopDestination,
    selected: Boolean,
    badgeCount: Int,
    tint: Color,
    iconSize: Dp,
    compactBadgeFont: Boolean = false
) {
    val icon: @Composable () -> Unit = {
        Icon(
            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
            contentDescription = dest.label,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = LiveCoral,
                    contentColor = Color.White
                ) {
                    val label = if (badgeCount > 9) "9+" else "$badgeCount"
                    if (compactBadgeFont) {
                        Text(text = label, fontSize = 8.5.sp)
                    } else {
                        Text(text = label)
                    }
                }
            }
        ) {
            icon()
        }
    } else {
        icon()
    }
}

@Composable
internal fun VoxAppTopSwitcherBar(
    destinations: List<TopDestination>,
    showCreateReelButton: Boolean,
    createReelInsertIndex: Int,
    isSelected: (TopDestination) -> Boolean,
    badgeCountFor: (TopDestination) -> Int,
    onSelect: (TopDestination) -> Unit,
    onCreatePost: () -> Unit
) {
    val voxNav = VoxTheme.colors
    Surface(
        color = voxNav.navBarSurface.copy(alpha = 0.96f),
        tonalElevation = 2.dp,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag("top_switcher_nav_bar"),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(width = 1.dp, color = voxNav.navBarBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            destinations.forEachIndexed { index, dest ->
                if (showCreateReelButton && index == createReelInsertIndex) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CenterCreateReelNavButton(onClick = onCreatePost, compact = true)
                    }
                }
                val selected = isSelected(dest)
                val badgeCount = badgeCountFor(dest)
                val itemTint = if (selected) voxNav.navSelectedContent else voxNav.navUnselectedContent
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onSelect(dest) }
                        .testTag(dest.testTag)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                    ) {
                        NavDestinationBadgeIcon(dest, selected, badgeCount, itemTint, 18.dp)
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                letterSpacing = (-0.1).sp
                            ),
                            color = itemTint,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun VoxAppBottomNavBar(
    activeAppLayout: AppLayoutOption,
    destinations: List<TopDestination>,
    showCreateReelButton: Boolean,
    createReelInsertIndex: Int,
    isSelected: (TopDestination) -> Boolean,
    badgeCountFor: (TopDestination) -> Int,
    onSelect: (TopDestination) -> Unit,
    onCreatePost: () -> Unit
) {
    when (activeAppLayout) {
        AppLayoutOption.FLOATING_PILL -> FloatingPillBottomBar(
            destinations, showCreateReelButton, createReelInsertIndex, isSelected, badgeCountFor, onSelect, onCreatePost
        )
        AppLayoutOption.COMPACT_ZEN -> CompactZenBottomBar(
            destinations, showCreateReelButton, createReelInsertIndex, isSelected, badgeCountFor, onSelect, onCreatePost
        )
        AppLayoutOption.GLASS_CAPSULE -> GlassCapsuleBottomBar(
            destinations, showCreateReelButton, createReelInsertIndex, isSelected, badgeCountFor, onSelect, onCreatePost
        )
        AppLayoutOption.EXECUTIVE_BAR -> ExecutiveBottomBar(
            destinations, showCreateReelButton, createReelInsertIndex, isSelected, badgeCountFor, onSelect, onCreatePost
        )
        else -> StandardBottomBar(
            destinations, showCreateReelButton, createReelInsertIndex, isSelected, badgeCountFor, onSelect, onCreatePost
        )
    }
}

@Composable
private fun FloatingPillBottomBar(
    destinations: List<TopDestination>,
    showCreateReelButton: Boolean,
    createReelInsertIndex: Int,
    isSelected: (TopDestination) -> Boolean,
    badgeCountFor: (TopDestination) -> Int,
    onSelect: (TopDestination) -> Unit,
    onCreatePost: () -> Unit
) {
    val voxNav = VoxTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .testTag("floating_pill_nav_bar"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = voxNav.navBarSurface,
            tonalElevation = if (voxNav.isDark) 2.dp else 0.dp,
            shadowElevation = if (voxNav.isDark) 10.dp else 12.dp,
            border = BorderStroke(
                width = 1.dp,
                color = if (voxNav.isDark) voxNav.navBarBorder else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEachIndexed { index, dest ->
                    if (showCreateReelButton && index == createReelInsertIndex) {
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            CenterCreateReelNavButton(onClick = onCreatePost)
                        }
                    }
                    val selected = isSelected(dest)
                    val badgeCount = badgeCountFor(dest)
                    val itemTint = if (selected) voxNav.navSelectedContent else voxNav.navUnselectedContent
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) {
                            if (voxNav.isDark) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                            } else {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            }
                        } else {
                            Color.Transparent
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onSelect(dest) }
                            .testTag(dest.testTag)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 5.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            NavDestinationBadgeIcon(dest, selected, badgeCount, itemTint, 20.dp)
                            Text(
                                text = dest.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                    letterSpacing = (-0.1).sp
                                ),
                                color = itemTint,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactZenBottomBar(
    destinations: List<TopDestination>,
    showCreateReelButton: Boolean,
    createReelInsertIndex: Int,
    isSelected: (TopDestination) -> Boolean,
    badgeCountFor: (TopDestination) -> Int,
    onSelect: (TopDestination) -> Unit,
    onCreatePost: () -> Unit
) {
    val voxNav = VoxTheme.colors
    Surface(
        color = voxNav.navBarSurface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("compact_zen_nav_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            HorizontalDivider(color = voxNav.navBarBorder, thickness = 0.8.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEachIndexed { index, dest ->
                    if (showCreateReelButton && index == createReelInsertIndex) {
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            CenterCreateReelNavButton(onClick = onCreatePost)
                        }
                    }
                    val selected = isSelected(dest)
                    val badgeCount = badgeCountFor(dest)
                    val itemTint = if (selected) voxNav.navSelectedContent else voxNav.navUnselectedContent
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                                else Color.Transparent
                            )
                            .clickable { onSelect(dest) }
                            .testTag(dest.testTag),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            NavDestinationBadgeIcon(dest, selected, badgeCount, itemTint, 22.dp)
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) voxNav.navIndicatorDot else Color.Transparent)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassCapsuleBottomBar(
    destinations: List<TopDestination>,
    showCreateReelButton: Boolean,
    createReelInsertIndex: Int,
    isSelected: (TopDestination) -> Boolean,
    badgeCountFor: (TopDestination) -> Int,
    onSelect: (TopDestination) -> Unit,
    onCreatePost: () -> Unit
) {
    val voxNav = VoxTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("glass_capsule_nav_bar"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = voxNav.navBarSurface.copy(alpha = 0.92f),
            tonalElevation = 4.dp,
            shadowElevation = 14.dp,
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        voxNav.navBarBorder
                    )
                )
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEachIndexed { index, dest ->
                    if (showCreateReelButton && index == createReelInsertIndex) {
                        Box(modifier = Modifier.weight(0.9f), contentAlignment = Alignment.Center) {
                            CenterCreateReelNavButton(onClick = onCreatePost, compact = true)
                        }
                    }
                    val selected = isSelected(dest)
                    val badgeCount = badgeCountFor(dest)
                    val selectedWeight = if (destinations.size >= 5) 1.85f else 1.65f
                    Box(
                        modifier = Modifier
                            .weight(if (selected) selectedWeight else 0.78f)
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .then(if (selected) Modifier.background(voxNav.activePillBrush) else Modifier)
                            .clickable { onSelect(dest) }
                            .testTag(dest.testTag),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val iconTint = if (selected) voxNav.activePillContent else voxNav.navUnselectedContent
                            NavDestinationBadgeIcon(dest, selected, badgeCount, iconTint, 19.dp)
                            if (selected) {
                                Text(
                                    text = dest.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.1).sp
                                    ),
                                    color = voxNav.activePillContent,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExecutiveBottomBar(
    destinations: List<TopDestination>,
    showCreateReelButton: Boolean,
    createReelInsertIndex: Int,
    isSelected: (TopDestination) -> Boolean,
    badgeCountFor: (TopDestination) -> Int,
    onSelect: (TopDestination) -> Unit,
    onCreatePost: () -> Unit
) {
    val voxNav = VoxTheme.colors
    Surface(
        color = voxNav.navBarSurface,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("executive_bar_nav_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            HorizontalDivider(color = voxNav.navBarBorder, thickness = 0.8.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEachIndexed { index, dest ->
                    if (showCreateReelButton && index == createReelInsertIndex) {
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            CenterCreateReelNavButton(onClick = onCreatePost)
                        }
                    }
                    val selected = isSelected(dest)
                    val badgeCount = badgeCountFor(dest)
                    val tint = if (selected) voxNav.navSelectedContent else voxNav.navUnselectedContent
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minWidth = 48.dp, minHeight = 56.dp)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                else Color.Transparent
                            )
                            .clickable { onSelect(dest) }
                            .testTag(dest.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.55f)
                                .height(2.5.dp)
                                .background(if (selected) voxNav.navIndicatorDot else Color.Transparent)
                        )
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            NavDestinationBadgeIcon(dest, selected, badgeCount, tint, 20.dp)
                            Text(
                                text = dest.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                    letterSpacing = 0.2.sp
                                ),
                                color = tint,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StandardBottomBar(
    destinations: List<TopDestination>,
    showCreateReelButton: Boolean,
    createReelInsertIndex: Int,
    isSelected: (TopDestination) -> Boolean,
    badgeCountFor: (TopDestination) -> Int,
    onSelect: (TopDestination) -> Unit,
    onCreatePost: () -> Unit
) {
    val voxNav = VoxTheme.colors
    Surface(
        color = voxNav.navBarSurface,
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            HorizontalDivider(color = voxNav.navBarBorder, thickness = 0.9.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 66.dp)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEachIndexed { index, dest ->
                    if (showCreateReelButton && index == createReelInsertIndex) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CenterCreateReelNavButton(onClick = onCreatePost)
                        }
                    }
                    val selected = isSelected(dest)
                    val badgeCount = badgeCountFor(dest)
                    val itemTint = if (selected) voxNav.navSelectedContent else voxNav.navUnselectedContent
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minWidth = 48.dp, minHeight = 52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelect(dest) }
                            .padding(vertical = 4.dp, horizontal = 2.dp)
                            .testTag(dest.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                    ) {
                        NavDestinationBadgeIcon(dest, selected, badgeCount, itemTint, 22.dp)
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                letterSpacing = (-0.1).sp
                            ),
                            color = itemTint,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(if (selected) voxNav.navIndicatorDot else Color.Transparent)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun VoxAppWideSideRail(
    destinations: List<TopDestination>,
    showCreateReelButton: Boolean,
    createReelInsertIndex: Int,
    isSelected: (TopDestination) -> Boolean,
    badgeCountFor: (TopDestination) -> Int,
    onSelect: (TopDestination) -> Unit,
    onCreatePost: () -> Unit
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("side_rail_nav_bar")
    ) {
        destinations.forEachIndexed { index, dest ->
            if (showCreateReelButton && index == createReelInsertIndex) {
                Box(
                    modifier = Modifier.padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CenterCreateReelNavButton(onClick = onCreatePost)
                }
            }
            val selected = isSelected(dest)
            val badgeCount = badgeCountFor(dest)
            NavigationRailItem(
                selected = selected,
                onClick = { onSelect(dest) },
                icon = {
                    if (badgeCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(
                                    containerColor = LiveCoral,
                                    contentColor = Color.White
                                ) {
                                    Text(if (badgeCount > 9) "9+" else "$badgeCount")
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = dest.label
                            )
                        }
                    } else {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = dest.label
                        )
                    }
                },
                label = {
                    Text(
                        text = dest.label,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                modifier = Modifier.testTag(dest.testTag)
            )
        }
    }
}

@Composable
internal fun CenterCreateReelNavButton(
    onClick: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    val accent = VoxTheme.accent
    val onAccent = VoxTheme.onAccent
    val buttonSize = if (compact) 40.dp else 46.dp
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Create Post, Story, or Reel" }
            .testTag("nav_create_reel_plus"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = accent,
            shadowElevation = if (compact) 4.dp else 8.dp,
            border = BorderStroke(1.5.dp, vox.navBarSurface.copy(alpha = 0.85f)),
            modifier = Modifier.size(buttonSize)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(vox.signatureBrush, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Create Post, Story, or Reel",
                    tint = onAccent,
                    modifier = Modifier.size(if (compact) 22.dp else 26.dp)
                )
            }
        }
    }
}

@Composable
internal fun CompactPhoneSideRail(
    destinations: List<TopDestination>,
    isSelected: (TopDestination) -> Boolean,
    badgeCountFor: (TopDestination) -> Int,
    onSelect: (TopDestination) -> Unit,
    dividerOnEnd: Boolean,
    onCreateReel: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    val createInsertIndex = destinations.size / 2
    Row(
        modifier = modifier
            .fillMaxHeight()
            .background(vox.navBarSurface)
    ) {
        if (!dividerOnEnd) {
            VerticalDivider(thickness = 0.8.dp, color = vox.navBarBorder)
        }
        Column(
            modifier = Modifier
                .width(58.dp)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Top)
        ) {
            destinations.forEachIndexed { index, dest ->
                if (onCreateReel != null && index == createInsertIndex) {
                    CenterCreateReelNavButton(onClick = onCreateReel, compact = true)
                }
                val selected = isSelected(dest)
                val badgeCount = badgeCountFor(dest)
                val tint = if (selected) vox.navSelectedContent else vox.navUnselectedContent
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minWidth = 48.dp, minHeight = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                            else Color.Transparent
                        )
                        .clickable { onSelect(dest) }
                        .padding(horizontal = 2.dp, vertical = 6.dp)
                        .testTag(dest.testTag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
                ) {
                    NavDestinationBadgeIcon(dest, selected, badgeCount, tint, 20.dp, compactBadgeFont = true)
                    Text(
                        text = dest.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                            letterSpacing = (-0.2).sp
                        ),
                        color = tint,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        if (dividerOnEnd) {
            VerticalDivider(thickness = 0.8.dp, color = vox.navBarBorder)
        }
    }
}
