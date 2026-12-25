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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CardMembership
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.billing.PlayBillingManager
import com.example.data.GlobalVipProEventState
import com.example.data.ProTier
import com.example.data.StaffCapabilities
import com.example.media.UsageQuotaManager
import com.example.data.UserProfile
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.UserNameBlueDark
import com.example.ui.theme.UserNameBlueLight
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxTheme

/**
 * Shared executive card wrapper for the User Profile / Settings VIP tab.
 * Uses consistent 14.dp corners, neutral surface elevation, and clean 14.dp side gutters.
 */
@Composable
fun VipCardContainer(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    borderWidth: androidx.compose.ui.unit.Dp = 1.dp,
    containerColor: Color? = null,
    content: @Composable () -> Unit
) {
    val vox = VoxTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor ?: vox.cardSurface,
        border = BorderStroke(borderWidth, borderColor ?: vox.cardBorder),
        shadowElevation = if (vox.isDark) 0.dp else 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 5.dp)
    ) {
        content()
    }
}

/**
 * Compact uppercase section label with optional trailing pill/meta text.
 */
@Composable
fun VipSectionHeader(
    title: String,
    trailing: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (!trailing.isNullOrBlank()) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Executive VIP Account Summary Card showing active tier, status badge,
 * and three crisp interactive metrics (Plan, Points, Streak) that navigate sections.
 */
@Composable
fun VipAccountOverviewCard(
    userProfile: UserProfile?,
    staffCapabilities: StaffCapabilities,
    selectedSectionTab: Int,
    onSelectSection: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    val scheme = MaterialTheme.colorScheme
    val globalVipUntilMs by GlobalVipProEventState.untilMillis.collectAsStateWithLifecycle()
    val isGlobalVipEventActive = globalVipUntilMs > System.currentTimeMillis()
    val ownBaseTier = userProfile?.ownBaseProTier(staffCapabilities.tier) ?: ProTier.FREE
    val currentTier = userProfile?.effectiveProTier(staffCapabilities.tier) ?: ProTier.FREE
    val isProSubscriber = userProfile?.isProSubscriberOnly() == true
    val daysLeft = userProfile?.proDaysRemaining() ?: 0
    val formattedBalancePts = userProfile?.formattedPointsBalance() ?: "0 pts"
    val streakDays = userProfile?.loginStreakDays ?: 0
    val tierAccent = when (currentTier) {
        ProTier.VIP_PRO -> scheme.secondary
        ProTier.PRO -> if (vox.isDark) UserNameBlueDark else UserNameBlueLight
        ProTier.BUSINESS -> SafetyEmerald
        ProTier.FREE -> scheme.primary
    }
    val tierLabel = when (currentTier) {
        ProTier.BUSINESS -> "Business"
        ProTier.VIP_PRO -> "VIP Pro"
        ProTier.PRO -> "VOX Pro"
        ProTier.FREE -> "Free"
    }

    VipCardContainer(
        modifier = modifier.testTag("vip_points_summary_strip")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top status header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(tierAccent.copy(alpha = 0.13f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (currentTier == ProTier.FREE) Icons.Rounded.Stars else Icons.Rounded.WorkspacePremium,
                        contentDescription = "Membership status",
                        tint = tierAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (currentTier == ProTier.FREE) "VOX Membership" else "$tierLabel Member",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Group DM up to ${currentTier.maxGroupDmMembers} · ${
                            if (currentTier == ProTier.FREE) "Upgrade for unlimited PTT & calls"
                            else "Active benefits unlocked"
                        }",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("active_membership_tier_label")
                    )
                }

                // Right-aligned concise status badge
                when {
                    staffCapabilities.isStaff -> {
                        // Staff role pills are omitted app-wide.
                    }
                    userProfile?.proLifetime == true -> {
                        VipStatusPill(
                            text = "LIFETIME",
                            accent = tierAccent,
                            modifier = Modifier.testTag("lifetime_pro_badge")
                        )
                    }
                    isGlobalVipEventActive && ownBaseTier != ProTier.VIP_PRO -> {
                        VipStatusPill(
                            text = "EVENT · ${GlobalVipProEventState.remainingLabel()}",
                            accent = ModAmber,
                            modifier = Modifier.testTag("global_vip_pro_active_badge")
                        )
                    }
                    isProSubscriber -> {
                        VipStatusPill(
                            text = "${daysLeft}d left",
                            accent = tierAccent
                        )
                    }
                    else -> {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = vox.subtleCardSurface,
                            border = BorderStroke(1.dp, vox.cardBorder)
                        ) {
                            Text(
                                text = "FREE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.4.sp
                                ),
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = vox.cardBorder.copy(alpha = 0.7f))

            // 3-column interactive KPI strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VipOverviewKpiCell(
                    value = tierLabel,
                    label = "Plan",
                    valueColor = tierAccent,
                    selected = selectedSectionTab == 0,
                    onClick = { onSelectSection(0) },
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(30.dp)
                        .background(vox.cardBorder.copy(alpha = 0.7f))
                )
                VipOverviewKpiCell(
                    value = formattedBalancePts,
                    label = "Balance",
                    valueColor = SafetyEmerald,
                    selected = selectedSectionTab == 1,
                    onClick = { onSelectSection(1) },
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(30.dp)
                        .background(vox.cardBorder.copy(alpha = 0.7f))
                )
                VipOverviewKpiCell(
                    value = "${streakDays}d",
                    label = "Streak",
                    valueColor = ModAmber,
                    selected = selectedSectionTab == 2,
                    onClick = { onSelectSection(2) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun VipOverviewKpiCell(
    value: String,
    label: String,
    valueColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .background(
                if (selected) scheme.primary.copy(alpha = 0.05f) else Color.Transparent
            )
            .padding(horizontal = 8.dp, vertical = 10.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

/**
 * Clean understated 3-tab switcher for VIP sections: Membership | Wallet & Shop | Rewards.
 */
@Composable
fun VipSectionSegmentedBar(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    val scheme = MaterialTheme.colorScheme
    val tabs = remember {
        listOf(
            Triple(0, "Membership", Icons.Rounded.CardMembership),
            Triple(1, "Store", Icons.Rounded.AccountBalanceWallet),
            Triple(2, "Rewards", Icons.Rounded.CardGiftcard)
        )
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = vox.subtleCardSurface,
        border = BorderStroke(1.dp, vox.cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .testTag("vip_points_section_chips")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabs.forEach { (idx, label, icon) ->
                val selected = selectedIndex == idx
                val sharedAccent = VoxTheme.accent
                val onSharedAccent = VoxTheme.onAccent
                Surface(
                    onClick = { onSelect(idx) },
                    shape = RoundedCornerShape(9.dp),
                    color = if (selected) sharedAccent else Color.Transparent,
                    border = null,
                    shadowElevation = if (selected && !vox.isDark) 1.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("vip_points_section_$idx")
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = if (selected) onSharedAccent else scheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) onSharedAccent else scheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean 2x2 segmented grid for Wallet & Shop categories with accessible 48.dp targets
 * and understated executive styling (no loud solid-block buttons).
 */
@Composable
fun VipWalletSubTabBar(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    val scheme = MaterialTheme.colorScheme
    val walletSections = remember {
        listOf(
            Triple(0, "Minutes & Points", Icons.Rounded.AccountBalanceWallet),
            Triple(1, "Boost & Frames", Icons.Rounded.ShoppingBag),
            Triple(2, "Gift Perks", Icons.Rounded.CardGiftcard),
            Triple(3, "Activity", Icons.Rounded.History)
        )
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = vox.subtleCardSurface,
        border = BorderStroke(1.dp, vox.cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .testTag("wallet_shop_sub_tabs")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            walletSections.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    rowItems.forEach { (idx, label, icon) ->
                        val selected = selectedIndex == idx
                        val sharedAccent = VoxTheme.accent
                        val onSharedAccent = VoxTheme.onAccent
                        Surface(
                            onClick = { onSelect(idx) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) sharedAccent else Color.Transparent,
                            border = null,
                            shadowElevation = if (selected && !vox.isDark) 1.dp else 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("wallet_shop_sub_tab_$idx")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = if (selected) onSharedAccent else scheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) onSharedAccent else scheme.onSurfaceVariant,
                                    maxLines = 1,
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

/**
 * Polished, modular Membership Plans, Collapsible Quotas, and Self-Cancel section.
 * Preserves every existing billing flow, Points redemption action, and testTag.
 */
@Composable
fun VipMembershipSection(
    userProfile: UserProfile?,
    staffCapabilities: StaffCapabilities,
    isProcessingWallet: Boolean,
    playBillingManager: PlayBillingManager? = null,
    isRoomsTabHidden: Boolean = true,
    onUpgradeToProPlay: () -> Unit,
    onUpgradeToVipProPlay: () -> Unit = {},
    onActivateProWithPoints: () -> Unit,
    onActivateVipProWithPoints: () -> Unit = {},
    onCancelOwnMembership: (reason: String, onCompleted: () -> Unit) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    val scheme = MaterialTheme.colorScheme
    val globalVipUntilMs by GlobalVipProEventState.untilMillis.collectAsStateWithLifecycle()
    val isGlobalVipEventActive = globalVipUntilMs > System.currentTimeMillis()
    val ownBaseTier = userProfile?.ownBaseProTier(staffCapabilities.tier) ?: ProTier.FREE
    val isProSubscriber = userProfile?.isProSubscriberOnly() == true
    val hasProAccess = userProfile?.isProActive(staffCapabilities.tier) == true
    val activeTier = userProfile?.effectiveProTier(staffCapabilities.tier) ?: ProTier.FREE
    val daysLeft = userProfile?.proDaysRemaining() ?: 0
    val pointsBalance = userProfile?.pointsBalance ?: 0L
    val formattedPoints = userProfile?.formattedPointsBalance() ?: "0 pts"
    val isPlayInFlight = playBillingManager?.isPurchaseInFlight?.collectAsStateWithLifecycle()?.value ?: false
    val proPrice = playBillingManager?.formattedPriceForTier(ProTier.PRO) ?: ProTier.PRO.priceLabel
    val vipProPrice = playBillingManager?.formattedPriceForTier(ProTier.VIP_PRO) ?: ProTier.VIP_PRO.priceLabel
    val canClick = !isProcessingWallet && !isPlayInFlight
    val proBlue = if (vox.isDark) UserNameBlueDark else UserNameBlueLight
    val vipAccent = scheme.secondary

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pro_membership_card")
    ) {
        // Optional Global Event Banner
        if (isGlobalVipEventActive) {
            Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)) {
                GlobalVipProEventBannerCard(
                    untilMillis = globalVipUntilMs,
                    note = GlobalVipProEventState.currentNote(),
                    isOwnTierAlreadyVipOrStaff = staffCapabilities.isStaff || ownBaseTier == ProTier.VIP_PRO
                )
            }
        }

        // Optional Support Staff Free Perks Banner
        if (staffCapabilities.isSupport && !staffCapabilities.isAdmin) {
            VipCardContainer(
                borderColor = SafetyEmerald.copy(alpha = 0.40f),
                containerColor = SafetyEmerald.copy(alpha = 0.08f),
                modifier = Modifier.testTag("support_staff_free_perks_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = "Support Staff Perks",
                        tint = SafetyEmerald,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(18.dp)
                    )
                    Text(
                        text = "Support Staff Perks Active — All VOX Pro/VIP features, boosts, Spotlight Frames & PTT Themes are unlocked at 0 pts. Usage is logged for App Admins.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurface
                    )
                }
            }
        }

        // Section Header: Plans & Upgrades
        VipSectionHeader(
            title = "Membership Plans",
            trailing = "Google Play or Points"
        )

        // Tier 1: VOX Pro
        val proPerks = remember(isRoomsTabHidden) {
            buildList {
                add("Voice Notes up to 1 min · Unlimited sends")
                add("Unlimited PTT Live (Free gets 1,000 min/mo)")
                add("600 min/mo Phone Voice · 120 min/mo Video Calls")
                add("Unlimited Stories, Custom Themes & Lock Backgrounds")
                add(
                    if (isRoomsTabHidden) "Group DM up to 10 users · Blue PRO badge"
                    else "Group DM up to 10 · Chat Rooms up to 50 · Blue PRO badge"
                )
            }
        }
        val sharedAccent = VoxTheme.accent
        val onSharedAccent = VoxTheme.onAccent
        val hasEnoughProPoints = pointsBalance >= UserProfile.PRO_REDEEM_POINTS
        VipPlanTierCard(
            planTitle = "VOX Pro",
            badgeText = if (ownBaseTier == ProTier.PRO) "CURRENT PLAN" else null,
            priceLabel = proPrice,
            pointsSubtitle = "or ${UserProfile.PRO_REDEEM_POINTS} pts / 30 days",
            accentColor = sharedAccent,
            primaryButtonBg = sharedAccent,
            primaryButtonContent = onSharedAccent,
            highlighted = ownBaseTier == ProTier.PRO,
            perks = proPerks,
            primaryActionLabel = if (activeTier == ProTier.PRO) "Renew VOX Pro · $proPrice" else "Get VOX Pro · $proPrice",
            pointsActionLabel = if (hasEnoughProPoints) {
                "Activate 30d with ${UserProfile.PRO_REDEEM_POINTS} pts ($formattedPoints)"
            } else {
                "Use ${UserProfile.PRO_REDEEM_POINTS} pts ($formattedPoints / ${UserProfile.PRO_REDEEM_POINTS} pts)"
            },
            canClick = canClick,
            hasEnoughPoints = hasEnoughProPoints,
            onPrimaryClick = onUpgradeToProPlay,
            onPointsClick = onActivateProWithPoints,
            cardTestTag = "vox_pro_plan_box",
            priceTestTag = "vox_pro_cost_pill",
            playButtonTestTag = "pro_subscribe_play_button",
            pointsButtonTestTag = "pro_activate_with_points_button"
        )

        // Tier 2: VIP Pro
        val vipPerks = remember(isRoomsTabHidden) {
            buildList {
                add("Voice Notes up to 2 min · Unlimited sends")
                add("Unlimited PTT Live & Phone Voice Calls")
                add("500 min/mo Video Calls + HD Video & Audio Priority")
                add("3 Lock Screen Layouts, Purple VIP Name & VIP Badge")
                add("Hide Reels, Discovery & Rooms tabs + Discovery Privacy")
                add(
                    if (isRoomsTabHidden) "Group DM up to 20 users · Includes all VOX Pro perks"
                    else "Group DM up to 20 · Chat Rooms up to 75 · All VOX Pro perks"
                )
            }
        }
        val hasEnoughVipPoints = pointsBalance >= UserProfile.VIP_PRO_REDEEM_POINTS
        VipPlanTierCard(
            planTitle = "VIP Pro",
            badgeText = if (ownBaseTier == ProTier.VIP_PRO) "CURRENT PLAN" else "MOST POPULAR",
            priceLabel = vipProPrice,
            pointsSubtitle = "or ${UserProfile.VIP_PRO_REDEEM_POINTS} pts / 30 days",
            accentColor = sharedAccent,
            primaryButtonBg = sharedAccent,
            primaryButtonContent = onSharedAccent,
            highlighted = true,
            perks = vipPerks,
            primaryActionLabel = if (ownBaseTier == ProTier.VIP_PRO) "Renew VIP Pro · $vipProPrice" else "Upgrade to VIP Pro · $vipProPrice",
            pointsActionLabel = if (hasEnoughVipPoints) {
                "Activate 30d with ${UserProfile.VIP_PRO_REDEEM_POINTS} pts ($formattedPoints)"
            } else {
                "Use ${UserProfile.VIP_PRO_REDEEM_POINTS} pts for 30d ($formattedPoints / ${UserProfile.VIP_PRO_REDEEM_POINTS} pts)"
            },
            canClick = canClick,
            hasEnoughPoints = hasEnoughVipPoints,
            onPrimaryClick = onUpgradeToVipProPlay,
            onPointsClick = onActivateVipProWithPoints,
            cardTestTag = "vip_pro_plan_box",
            priceTestTag = "vip_pro_cost_pill",
            playButtonTestTag = "vip_pro_subscribe_play_button",
            pointsButtonTestTag = "vip_pro_activate_with_points_button"
        )

        // Section Header: Usage & Plan Management
        VipSectionHeader(title = "Usage & Controls")

        // Collapsible Live Plan Usage Meter Card
        VipPlanUsageCollapsibleCard(
            userProfile = userProfile,
            staffCapabilities = staffCapabilities,
            proBlue = proBlue,
            vipAccent = vipAccent
        )

        // Compact Free Tier Reference (only for Free users)
        if (!hasProAccess && !staffCapabilities.isStaff) {
            VipFreeTierReferenceCard()
        }

        // Active Membership Self-Cancel & Refund Card (Paid non-staff subscribers)
        if (isProSubscriber && !staffCapabilities.isStaff && userProfile != null) {
            VipManageCancelMembershipCard(
                userProfile = userProfile,
                ownBaseTier = ownBaseTier,
                daysLeft = daysLeft,
                canClick = canClick,
                proBlue = proBlue,
                onCancelOwnMembership = onCancelOwnMembership
            )
        }
    }
}

@Composable
private fun VipPlanTierCard(
    planTitle: String,
    badgeText: String?,
    priceLabel: String,
    pointsSubtitle: String,
    accentColor: Color,
    primaryButtonBg: Color,
    primaryButtonContent: Color,
    highlighted: Boolean,
    perks: List<String>,
    primaryActionLabel: String,
    pointsActionLabel: String,
    canClick: Boolean,
    hasEnoughPoints: Boolean,
    onPrimaryClick: () -> Unit,
    onPointsClick: () -> Unit,
    cardTestTag: String,
    priceTestTag: String,
    playButtonTestTag: String,
    pointsButtonTestTag: String
) {
    val vox = VoxTheme.colors
    val scheme = MaterialTheme.colorScheme

    VipCardContainer(
        borderColor = if (highlighted) accentColor.copy(alpha = 0.50f) else vox.cardBorder,
        borderWidth = if (highlighted) 1.5.dp else 1.dp,
        modifier = Modifier.testTag(cardTestTag)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Plan title + clean right-aligned pricing
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = planTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = scheme.onSurface
                        )
                        if (!badgeText.isNullOrBlank()) {
                            VipStatusPill(
                                text = badgeText,
                                accent = accentColor
                            )
                        }
                    }
                    Text(
                        text = pointsSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.testTag(priceTestTag)
                ) {
                    Text(
                        text = priceLabel,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = accentColor
                    )
                }
            }

            HorizontalDivider(color = vox.cardBorder.copy(alpha = 0.65f))

            // Crisp icon-checked perk rows
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                perks.forEach { perk ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                        Text(
                            text = perk,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurface.copy(alpha = 0.88f),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Action buttons (strictly 48.dp height on both)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onPrimaryClick,
                    enabled = canClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryButtonBg,
                        contentColor = primaryButtonContent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag(playButtonTestTag)
                ) {
                    Text(
                        text = primaryActionLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = onPointsClick,
                    enabled = canClick && hasEnoughPoints,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (hasEnoughPoints) accentColor.copy(alpha = 0.65f) else vox.cardBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag(pointsButtonTestTag)
                ) {
                    Text(
                        text = pointsActionLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = if (hasEnoughPoints) scheme.onSurface else scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun VipPlanUsageCollapsibleCard(
    userProfile: UserProfile?,
    staffCapabilities: StaffCapabilities,
    proBlue: Color,
    vipAccent: Color
) {
    val vox = VoxTheme.colors
    val scheme = MaterialTheme.colorScheme
    val usageSnapshot by UsageQuotaManager.snapshot.collectAsStateWithLifecycle()
    val storiesUsedWeek = userProfile?.recentDiscoveryPhotosCount() ?: 0
    val hasUnlimitedStories = userProfile?.hasUnlimitedStories(staffCapabilities.tier) ?: staffCapabilities.isStaff
    var expanded by rememberSaveable { mutableStateOf(false) }

    VipCardContainer(
        modifier = Modifier.testTag("plan_usage_summary_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (expanded) 12.dp else 0.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { expanded = !expanded }
                    .testTag("plan_usage_summary_header"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(scheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DataUsage,
                        contentDescription = "Plan usage and quotas",
                        tint = scheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Plan Usage & Quotas",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onSurface
                    )
                    Text(
                        text = when {
                            usageSnapshot.isUnlimitedStaff -> "Unlimited access across all voice, PTT & video features"
                            usageSnapshot.hasHdMediaPriority -> "HD Priority active · Tap to view current quotas"
                            else -> "Voice Notes, PTT, Calls, Video & Stories"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (usageSnapshot.isUnlimitedStaff) {
                    VipStatusPill(text = "UNLIMITED", accent = SafetyEmerald)
                } else if (usageSnapshot.hasHdMediaPriority) {
                    VipStatusPill(text = "HD PRIORITY", accent = ModAmber)
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse usage quotas" else "Expand usage quotas",
                    tint = scheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    HorizontalDivider(color = vox.cardBorder.copy(alpha = 0.65f))

                    if (usageSnapshot.isUnlimitedStaff) {
                        Text(
                            text = "Admins and Support Staff get unlimited Voice Notes (duration & count), PTT Live, Phone Voice Calls, Video Calls, Stories, Custom App Themes, and HD Video/Audio Priority.",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    } else {
                        val vnDurLabel = usageSnapshot.voiceNoteMaxDurationSec?.let { sec ->
                            if (sec >= 60) "${sec / 60}m max" else "${sec}s max"
                        } ?: "Unlimited"
                        VipUsageQuotaRow(
                            label = "Voice Notes ($vnDurLabel)",
                            valueLabel = usageSnapshot.voiceNotesMonthlyLimit?.let { limit ->
                                "${usageSnapshot.voiceNotesMonthCount} / $limit this month"
                            } ?: "Unlimited (${usageSnapshot.voiceNotesMonthCount} sent)",
                            progress = usageSnapshot.voiceNotesMonthlyLimit?.let { limit ->
                                (usageSnapshot.voiceNotesMonthCount.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
                            },
                            accentColor = VoiceCyan
                        )
                        VipUsageQuotaRow(
                            label = "PTT Live",
                            valueLabel = usageSnapshot.pttPassLabel()?.let { rem ->
                                "Unlimited · Pass ($rem)"
                            } ?: usageSnapshot.pttMonthlyLimitMin?.let { limit ->
                                "${usageSnapshot.pttMonthUsedMin} / $limit min this month"
                            } ?: "Unlimited",
                            progress = usageSnapshot.pttMonthlyLimitMin?.let { limit ->
                                (usageSnapshot.pttMonthUsedMin.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
                            },
                            accentColor = proBlue
                        )
                        VipUsageQuotaRow(
                            label = "Phone Voice Calls",
                            valueLabel = when {
                                usageSnapshot.voicePassLabel() != null ->
                                    "Unlimited · Pass (${usageSnapshot.voicePassLabel()})"
                                usageSnapshot.voiceDailyLimitMin == null && usageSnapshot.voiceMonthlyLimitMin == null -> "Unlimited"
                                else -> buildString {
                                    usageSnapshot.voiceDailyLimitMin?.let { d ->
                                        append("${usageSnapshot.voiceDayUsedMin}/${d}m today")
                                    }
                                    usageSnapshot.voiceMonthlyLimitMin?.let { m ->
                                        if (isNotEmpty()) append(" · ")
                                        append("${usageSnapshot.voiceMonthUsedMin}/${m}m month")
                                    }
                                }
                            },
                            progress = run {
                                val dayRatio = usageSnapshot.voiceDailyLimitMin?.let {
                                    (usageSnapshot.voiceDayUsedMin.toFloat() / it.toFloat()).coerceIn(0f, 1f)
                                }
                                val monthRatio = usageSnapshot.voiceMonthlyLimitMin?.let {
                                    (usageSnapshot.voiceMonthUsedMin.toFloat() / it.toFloat()).coerceIn(0f, 1f)
                                }
                                listOfNotNull(dayRatio, monthRatio).maxOrNull()
                            },
                            accentColor = SafetyEmerald
                        )
                        VipUsageQuotaRow(
                            label = "Video Calls",
                            valueLabel = when {
                                usageSnapshot.videoPassLabel() != null ->
                                    "Unlimited · Pass (${usageSnapshot.videoPassLabel()})"
                                usageSnapshot.videoDailyLimitMin != null ->
                                    "${usageSnapshot.videoDayUsedMin} / ${usageSnapshot.videoDailyLimitMin} min today"
                                usageSnapshot.videoMonthlyLimitMin != null ->
                                    "${usageSnapshot.videoMonthUsedMin} / ${usageSnapshot.videoMonthlyLimitMin} min this month"
                                else -> "Unlimited"
                            },
                            progress = when {
                                usageSnapshot.videoDailyLimitMin != null ->
                                    (usageSnapshot.videoDayUsedMin.toFloat() / usageSnapshot.videoDailyLimitMin!!.toFloat()).coerceIn(0f, 1f)
                                usageSnapshot.videoMonthlyLimitMin != null ->
                                    (usageSnapshot.videoMonthUsedMin.toFloat() / usageSnapshot.videoMonthlyLimitMin!!.toFloat()).coerceIn(0f, 1f)
                                else -> null
                            },
                            accentColor = vipAccent
                        )
                        VipUsageQuotaRow(
                            label = "Stories (Discovery)",
                            valueLabel = if (hasUnlimitedStories) {
                                "Unlimited"
                            } else {
                                "$storiesUsedWeek / ${UserProfile.FREE_MAX_DISCOVERY_PHOTOS_PER_WEEK} this week"
                            },
                            progress = if (hasUnlimitedStories) {
                                null
                            } else {
                                (storiesUsedWeek.toFloat() / UserProfile.FREE_MAX_DISCOVERY_PHOTOS_PER_WEEK.toFloat()).coerceIn(0f, 1f)
                            },
                            accentColor = ModAmber
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VipUsageQuotaRow(
    label: String,
    valueLabel: String,
    progress: Float?,
    accentColor: Color
) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = scheme.onSurface
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = when {
                    progress == null -> SafetyEmerald
                    progress >= 0.95f -> LiveCoral
                    else -> scheme.onSurfaceVariant
                }
            )
        }
        if (progress != null) {
            LinearProgressIndicator(
                progress = { progress },
                color = if (progress >= 0.95f) LiveCoral else accentColor,
                trackColor = scheme.outlineVariant.copy(alpha = 0.40f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
        }
    }
}

@Composable
private fun VipFreeTierReferenceCard() {
    val vox = VoxTheme.colors
    val scheme = MaterialTheme.colorScheme
    var expanded by rememberSaveable { mutableStateOf(false) }

    VipCardContainer(
        containerColor = vox.subtleCardSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (expanded) 8.dp else 0.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Free Tier Included Limits",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = scheme.onSurface
                    )
                    Text(
                        text = "15s Voice Notes · 1,000m PTT · 30m/day Voice · 15m/day Video",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse Free Tier limits" else "Expand Free Tier limits",
                    tint = scheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HorizontalDivider(color = vox.cardBorder.copy(alpha = 0.65f))
                    FreeLimitRow("Voice Notes", "15s max · 1,000/month")
                    FreeLimitRow("PTT Live", "1,000 min/month")
                    FreeLimitRow("Phone Voice Calls", "30 min/day (150 min/mo)")
                    FreeLimitRow("Video Calls", "15 min/day")
                    FreeLimitRow("Stories & Themes", "3/week · Light & Dark")
                }
            }
        }
    }
}

@Composable
private fun FreeLimitRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun VipManageCancelMembershipCard(
    userProfile: UserProfile,
    ownBaseTier: ProTier,
    daysLeft: Int,
    canClick: Boolean,
    proBlue: Color,
    onCancelOwnMembership: (reason: String, onCompleted: () -> Unit) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    var showCancelMembershipDialog by remember { mutableStateOf(false) }
    var cancelReasonDraft by remember { mutableStateOf("") }
    val canceledThisMonth = userProfile.hasCanceledMembershipThisMonth()
    val cooldownDaysLeft = userProfile.daysUntilNextMembershipCancelAllowed()

    VipCardContainer(
        borderColor = LiveCoral.copy(alpha = 0.40f),
        modifier = Modifier.testTag("manage_cancel_membership_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Manage ${ownBaseTier.label} Membership",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = scheme.onSurface
                )
                Text(
                    text = if (userProfile.proLifetime) "Lifetime" else "${daysLeft}d left",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = proBlue
                )
            }
            Text(
                text = if (canceledThisMonth) {
                    "Self-cancel & refund limit reached for this month ($cooldownDaysLeft day(s) remaining). Trying again notifies Admins for review."
                } else {
                    "Canceling issues a refund and immediately ends membership perks. Limited to 1 self-cancel per month."
                },
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = {
                    cancelReasonDraft = ""
                    showCancelMembershipDialog = true
                },
                enabled = canClick,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("cancel_own_membership_button")
            ) {
                Text(
                    text = if (canceledThisMonth) {
                        "Cancel Membership (1/mo Limit Active)"
                    } else {
                        "Cancel Membership & Request Refund"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = LiveCoral,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    if (showCancelMembershipDialog) {
        AlertDialog(
            onDismissRequest = { showCancelMembershipDialog = false },
            title = {
                Text(
                    text = "Cancel ${ownBaseTier.label} Membership?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (canceledThisMonth) {
                            "You have already self-canceled and refunded a membership this month ($cooldownDaysLeft day(s) remaining). Submitting another request will notify Admins for review."
                        } else {
                            "Canceling will issue a refund and immediately end your ${ownBaseTier.label} membership benefits. You can only self-cancel once per month; frequent cancellations notify Admins for action."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = cancelReasonDraft,
                        onValueChange = { cancelReasonDraft = it.take(240) },
                        label = { Text("Reason (Optional)") },
                        placeholder = { Text("e.g., Changed my mind or signed up by mistake") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cancel_membership_reason_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val reason = cancelReasonDraft
                        showCancelMembershipDialog = false
                        onCancelOwnMembership(reason) {}
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LiveCoral,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_cancel_own_membership_button")
                ) {
                    Text(
                        text = if (canceledThisMonth) "Submit Anyway" else "Cancel & Refund",
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelMembershipDialog = false }) {
                    Text("Keep Membership")
                }
            }
        )
    }
}

@Composable
fun VipStatusPill(
    text: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.13f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.3.sp
            ),
            color = accent,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
