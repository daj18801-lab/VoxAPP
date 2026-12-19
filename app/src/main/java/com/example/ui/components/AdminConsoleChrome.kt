package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.StaffTier
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.PresenceOnlineGreen
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxTheme
import com.example.ui.theme.contrastingForeground

/**
 * Top-level operational domains for the Admin Console.
 * Groups all 11 Admin workspaces into 4 clean, predictable pillars.
 */
enum class AdminConsoleDomain(
    val label: String,
    val icon: ImageVector,
    val tabIds: List<Int>,
    val testTag: String
) {
    PEOPLE(
        label = "People",
        icon = Icons.Rounded.Groups,
        tabIds = listOf(0, 2), // Users, Staff
        testTag = "admin_domain_people"
    ),
    SAFETY(
        label = "Safety",
        icon = Icons.Rounded.Shield,
        tabIds = listOf(1, 8, 9), // Reports, Limits, Audit Log
        testTag = "admin_domain_safety"
    ),
    COMMS(
        label = "Comms",
        icon = Icons.Rounded.Campaign,
        tabIds = listOf(3, 10), // Alerts & Broadcasts, Support Desk
        testTag = "admin_domain_comms"
    ),
    SYSTEM(
        label = "System",
        icon = Icons.Rounded.Tune,
        tabIds = listOf(4, 6, 7), // Billing, App Settings, Identity
        testTag = "admin_domain_system"
    );

    companion object {
        fun forTab(tabId: Int): AdminConsoleDomain =
            entries.firstOrNull { tabId in it.tabIds } ?: PEOPLE
    }
}

/**
 * Sort orders available inside the Admin Console -> Users directory.
 */
enum class AdminUserSortOption(
    val label: String,
    val testTag: String
) {
    ONLINE_FIRST("Online", "admin_users_sort_online"),
    NEWEST("Newest", "admin_users_sort_newest"),
    NAME_ASC("A–Z", "admin_users_sort_az"),
    RESTRICTED("Flagged", "admin_users_sort_flagged"),
    MOST_ACTIVE("Active", "admin_users_sort_active")
}

/**
 * Clean 3-section switcher inside the Admin Console -> Alerts & Broadcasts workspace.
 */
enum class AdminAlertsSubTab(
    val index: Int,
    val label: String,
    val icon: ImageVector,
    val testTag: String
) {
    INBOX(0, "Inbox", Icons.Rounded.Inbox, "admin_alerts_subtab_inbox"),
    COMPOSE(1, "Compose", Icons.Rounded.Send, "admin_alerts_subtab_compose"),
    HISTORY(2, "History", Icons.Rounded.History, "admin_alerts_subtab_history")
}

data class AdminAttentionShortcutItem(
    val label: String,
    val count: Int,
    val severityTint: Color,
    val testTag: String,
    val onClick: () -> Unit
)

data class AdminSubTabMeta(
    val tabIndex: Int,
    val label: String,
    val icon: ImageVector,
    val badgeCount: Int = 0,
    val testTag: String
)

/**
 * Compact, executive-grade Admin Console command header:
 * - Single unified top bar (optional back button, Admin title, live telemetry, compact Pending pill)
 * - Collapsed-by-default Action Queue so workspace content is visible immediately
 * - Sleek 4-Domain segmented bar (People | Safety | Comms | System)
 * - Crisp single-row workspace sub-tabs with compact pills
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminConsoleCommandChrome(
    activeTab: Int,
    totalUsersCount: Int,
    onlineUsersCount: Int,
    staffCount: Int,
    reportsTabBadge: Int,
    alertsTabBadge: Int,
    supportTicketsBadge: Int = 0,
    todayUniqueLimitUsers: Int,
    totalAdminNeedsAttention: Int,
    attentionShortcuts: List<AdminAttentionShortcutItem>,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    staffTier: StaffTier = StaffTier.ADMIN,
    pulseMetrics: AdminPulseHealthMetrics = AdminPulseHealthMetrics(),
    onTapLiveRooms: () -> Unit = {},
    onTapOpenReports: () -> Unit = {},
    onTapNewSignups24h: () -> Unit = {},
    onTapMinutePackReceipts: () -> Unit = {},
    isAppOwner: Boolean = false,
    greenLightPills: List<OwnerSystemHealthPill> = emptyList(),
    isGreenLightChecking: Boolean = false,
    greenLightLastCheckedAtMillis: Long = 0L,
    onRefreshGreenLightCheck: () -> Unit = {},
    onReconnectPlayBilling: () -> Unit = {},
    morningCoffeeMetrics: OwnerMorningCoffeeKpiMetrics? = null,
    onTapCoffeeOnlineUsers: () -> Unit = {},
    onTapCoffeeActivePttChannels: () -> Unit = {},
    onTapCoffeeNewSignups24h: () -> Unit = {},
    onTapCoffeeDailyRevenue: () -> Unit = {},
    onTapCoffeeUrgentReports: () -> Unit = {}
) {
    val vox = VoxTheme.colors
    val adminAccent = vox.adminBadge.content
    val activeDomain = AdminConsoleDomain.forTab(activeTab)
    var attentionExpanded by remember { mutableStateOf(false) }

    val domainBadgeCount: (AdminConsoleDomain) -> Int = { domain ->
        when (domain) {
            AdminConsoleDomain.PEOPLE -> 0
            AdminConsoleDomain.SAFETY -> reportsTabBadge
            AdminConsoleDomain.COMMS -> alertsTabBadge + supportTicketsBadge
            AdminConsoleDomain.SYSTEM -> 0
        }
    }

    val subTabsForDomain: List<AdminSubTabMeta> = remember(
        activeDomain,
        totalUsersCount,
        staffCount,
        reportsTabBadge,
        todayUniqueLimitUsers,
        alertsTabBadge,
        supportTicketsBadge
    ) {
        when (activeDomain) {
            AdminConsoleDomain.PEOPLE -> listOf(
                AdminSubTabMeta(0, "Users ($totalUsersCount)", Icons.Rounded.ManageAccounts, 0, "admin_tab_users"),
                AdminSubTabMeta(2, "Staff ($staffCount)", Icons.Rounded.SupportAgent, 0, "admin_tab_support")
            )
            AdminConsoleDomain.SAFETY -> listOf(
                AdminSubTabMeta(1, "Reports", Icons.Rounded.Flag, reportsTabBadge, "admin_tab_reports"),
                AdminSubTabMeta(8, "Limits", Icons.Rounded.Speed, todayUniqueLimitUsers, "admin_tab_limits"),
                AdminSubTabMeta(9, "Audit", Icons.Rounded.History, 0, "admin_tab_audit_log")
            )
            AdminConsoleDomain.COMMS -> listOf(
                AdminSubTabMeta(3, "Alerts", Icons.Rounded.NotificationsActive, alertsTabBadge, "admin_tab_alerts"),
                AdminSubTabMeta(10, "Support", Icons.Rounded.SupportAgent, supportTicketsBadge, "admin_tab_support_desk")
            )
            AdminConsoleDomain.SYSTEM -> listOf(
                AdminSubTabMeta(4, "Billing", Icons.Rounded.Verified, 0, "admin_tab_billing"),
                AdminSubTabMeta(6, "Settings", Icons.Rounded.Tune, 0, "admin_tab_app_config"),
                AdminSubTabMeta(7, "Identity", Icons.Rounded.SwapHoriz, 0, "admin_tab_identity")
            )
        }
    }

    VoxChatBlockRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_console_command_chrome")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Unified Executive Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onBack != null) {
                    Surface(
                        onClick = onBack,
                        shape = CircleShape,
                        color = vox.iconCircleContainer,
                        border = BorderStroke(1.dp, vox.cardBorder),
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("safety_back_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = vox.iconCircleContent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(vox.signatureBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = "Admin console",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Admin Console",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.2).sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        StaffTierBadge(tier = staffTier)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(PresenceOnlineGreen)
                        )
                        Text(
                            text = "$onlineUsersCount online · $totalUsersCount users · $staffCount staff",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (totalAdminNeedsAttention > 0) {
                    Surface(
                        onClick = { attentionExpanded = !attentionExpanded },
                        shape = RoundedCornerShape(999.dp),
                        color = vox.dangerBadge.container,
                        border = BorderStroke(1.dp, vox.dangerBadge.border),
                        modifier = Modifier
                            .height(30.dp)
                            .testTag("admin_needs_attention_toggle_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "$totalAdminNeedsAttention Pending",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = vox.dangerBadge.content
                            )
                            Icon(
                                imageVector = if (attentionExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (attentionExpanded) "Hide action queue" else "Show action queue",
                                tint = vox.dangerBadge.content,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = vox.onlineBadge.container,
                        border = BorderStroke(1.dp, vox.onlineBadge.border),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(SafetyEmerald)
                            )
                            Text(
                                text = "Clear",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = vox.onlineBadge.content
                            )
                        }
                    }
                }
            }

            // Owner "Morning Coffee" KPI Card (Admin Console only — never shown to Support Staff)
            if (staffTier == StaffTier.ADMIN && morningCoffeeMetrics != null) {
                OwnerMorningCoffeeKpiCard(
                    metrics = morningCoffeeMetrics,
                    onTapOnlineUsers = onTapCoffeeOnlineUsers,
                    onTapActivePttChannels = onTapCoffeeActivePttChannels,
                    onTapNewSignups24h = onTapCoffeeNewSignups24h,
                    onTapDailyRevenue = onTapCoffeeDailyRevenue,
                    onTapUrgentReports = onTapCoffeeUrgentReports
                )
            }

            // Daily 60-Second "Green-Light" Check (5 Critical Systems)
            if (greenLightPills.isNotEmpty()) {
                OwnerGreenLightCheckStrip(
                    pills = greenLightPills,
                    isChecking = isGreenLightChecking,
                    lastCheckedAtMillis = greenLightLastCheckedAtMillis,
                    isAppOwner = isAppOwner,
                    onRefreshCheck = onRefreshGreenLightCheck,
                    onReconnectBilling = onReconnectPlayBilling
                )
            }

            // Compact 4-Stat Live "Pulse" Health Strip
            AdminLivePulseHealthStrip(
                metrics = pulseMetrics,
                onTapLiveRooms = onTapLiveRooms,
                onTapOpenReports = onTapOpenReports,
                onTapNewSignups24h = onTapNewSignups24h,
                onTapMinutePackReceipts = onTapMinutePackReceipts
            )

            // Collapsible Action Queue (collapsed by default for fast navigation)
            AnimatedVisibility(visible = totalAdminNeedsAttention > 0 && attentionExpanded) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = vox.dangerBadge.container,
                    border = BorderStroke(1.dp, vox.dangerBadge.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_needs_attention_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text(
                            text = "Action Queue · Tap to jump",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = vox.dangerBadge.content
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            attentionShortcuts.forEach { shortcut ->
                                Surface(
                                    onClick = {
                                        attentionExpanded = false
                                        shortcut.onClick()
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = vox.cardSurface,
                                    border = BorderStroke(1.dp, shortcut.severityTint.copy(alpha = 0.48f)),
                                    modifier = Modifier
                                        .height(28.dp)
                                        .testTag(shortcut.testTag)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = shortcut.severityTint
                                        ) {
                                            Text(
                                                text = "${shortcut.count}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                ),
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                        Text(
                                            text = shortcut.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Primary 4-Domain Compact Pill Segmented Bar (People | Safety | Comms | System)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = vox.subtleCardSurface,
                border = BorderStroke(1.dp, vox.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    AdminConsoleDomain.entries.forEach { domain ->
                        val selected = domain == activeDomain
                        val badge = domainBadgeCount(domain)
                        val contentColor by animateColorAsState(
                            targetValue = when {
                                selected -> vox.activePillContent
                                badge > 0 -> vox.dangerBadge.content
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            label = "domain_fg_${domain.name}"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .then(
                                    if (selected) Modifier.background(vox.activePillBrush)
                                    else Modifier
                                )
                                .clickable {
                                    if (!selected) {
                                        onSelectTab(domain.tabIds.first())
                                    }
                                }
                                .testTag(domain.testTag),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = domain.icon,
                                    contentDescription = domain.label,
                                    tint = contentColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = domain.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                    ),
                                    color = contentColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (badge > 0) {
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (selected) vox.activePillContent.copy(alpha = 0.24f) else LiveCoral
                                    ) {
                                        Text(
                                            text = if (badge > 99) "99+" else "$badge",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            ),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Secondary Workspace Sub-Tabs (crisp pill buttons)
            if (subTabsForDomain.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    subTabsForDomain.forEach { tab ->
                        val selected = activeTab == tab.tabIndex
                        Surface(
                            onClick = { onSelectTab(tab.tabIndex) },
                            shape = RoundedCornerShape(999.dp),
                            color = when {
                                selected -> vox.proBadge.container
                                tab.badgeCount > 0 -> vox.dangerBadge.container
                                else -> vox.cardSurface
                            },
                            border = BorderStroke(
                                width = if (selected || tab.badgeCount > 0) 1.dp else 1.dp,
                                color = when {
                                    selected -> vox.proBadge.border
                                    tab.badgeCount > 0 -> vox.dangerBadge.border
                                    else -> vox.cardBorder
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .testTag(tab.testTag)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = when {
                                        selected -> vox.proBadge.content
                                        tab.badgeCount > 0 -> vox.dangerBadge.content
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (tab.badgeCount > 0) "${tab.label} (${tab.badgeCount})" else tab.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = if (selected || tab.badgeCount > 0) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = when {
                                        selected -> vox.proBadge.content
                                        tab.badgeCount > 0 -> vox.dangerBadge.content
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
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

/**
 * Compact horizontal sort bar for the Admin Console -> Users directory.
 */
@Composable
fun AdminUsersSortBar(
    selectedSort: AdminUserSortOption,
    onSelectSort: (AdminUserSortOption) -> Unit,
    modifier: Modifier = Modifier
) {
    VoxChatBlockRow(modifier = modifier.fillMaxWidth()) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.Sort,
            contentDescription = "Sort users",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = "Sort:",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        AdminUserSortOption.entries.forEach { option ->
            val selected = option == selectedSort
            val accent = when (option) {
                AdminUserSortOption.ONLINE_FIRST -> PresenceOnlineGreen
                AdminUserSortOption.NEWEST -> VoiceCyan
                AdminUserSortOption.NAME_ASC -> MaterialTheme.colorScheme.primary
                AdminUserSortOption.RESTRICTED -> ModAmber
                AdminUserSortOption.MOST_ACTIVE -> VoiceCyan
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (selected) 1.dp else 0.75.dp,
                    color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .height(26.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onSelectSort(option) }
                    .testTag(option.testTag)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
    }
}

/**
 * Clean 3-tab sub-navigation bar for the Admin Console -> Alerts & Broadcasts workspace
 * (Inbox | Compose | History).
 */
@Composable
fun AdminAlertsSubTabBar(
    selectedSubTab: AdminAlertsSubTab,
    inboxUnreadCount: Int,
    historyTotalCount: Int,
    onSelectSubTab: (AdminAlertsSubTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    VoxChatBlockRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_alerts_subtabs_bar")
    ) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = vox.subtleCardSurface,
        border = BorderStroke(1.dp, vox.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            AdminAlertsSubTab.entries.forEach { tab ->
                val selected = tab == selectedSubTab
                val countSuffix = when (tab) {
                    AdminAlertsSubTab.INBOX -> if (inboxUnreadCount > 0) " ($inboxUnreadCount)" else ""
                    AdminAlertsSubTab.COMPOSE -> ""
                    AdminAlertsSubTab.HISTORY -> if (historyTotalCount > 0) " ($historyTotalCount)" else ""
                }
                val isAlertHighlighted = tab == AdminAlertsSubTab.INBOX && inboxUnreadCount > 0 && !selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .then(
                            when {
                                selected -> Modifier.background(vox.activePillBrush)
                                isAlertHighlighted -> Modifier.background(vox.dangerBadge.container)
                                else -> Modifier
                            }
                        )
                        .clickable { onSelectSubTab(tab) }
                        .testTag(tab.testTag),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = when {
                                selected -> vox.activePillContent
                                isAlertHighlighted -> vox.dangerBadge.content
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${tab.label}$countSuffix",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = if (selected || isAlertHighlighted) FontWeight.Bold else FontWeight.SemiBold
                            ),
                            color = when {
                                selected -> vox.activePillContent
                                isAlertHighlighted -> vox.dangerBadge.content
                                else -> MaterialTheme.colorScheme.onSurface
                            },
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

/**
 * Executive Billing Workspace control strip with compact section pills & small action buttons.
 */
@Composable
fun AdminBillingControlStrip(
    revenueExpanded: Boolean,
    giveawayExpanded: Boolean,
    refundsExpanded: Boolean,
    perksExpanded: Boolean,
    giveawayLive: Boolean,
    pendingRefundsCount: Int,
    perkAlertActive: Boolean,
    clawbacksExpanded: Boolean = true,
    flaggedRefundAccountsCount: Int = 0,
    onToggleClawbacks: () -> Unit = {},
    onToggleRevenue: () -> Unit,
    onToggleGiveaway: () -> Unit,
    onToggleRefunds: () -> Unit,
    onTogglePerks: () -> Unit,
    onToggleAll: (expandAll: Boolean) -> Unit,
    onQuickIssueRefund: () -> Unit,
    onQuickGrantPerk: () -> Unit,
    modifier: Modifier = Modifier
) {
    val allExpanded = clawbacksExpanded && revenueExpanded && giveawayExpanded && refundsExpanded && perksExpanded
    val vox = VoxTheme.colors

    VoxChatBlockRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_billing_control_strip")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Billing & Perks",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    onClick = { onToggleAll(!allExpanded) },
                    shape = RoundedCornerShape(999.dp),
                    color = vox.subtleCardSurface,
                    border = BorderStroke(1.dp, vox.cardBorder),
                    modifier = Modifier
                        .height(28.dp)
                        .testTag("admin_billing_toggle_all")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = if (allExpanded) Icons.Rounded.UnfoldLess else Icons.Rounded.UnfoldMore,
                            contentDescription = if (allExpanded) "Collapse all billing sections" else "Expand all billing sections",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (allExpanded) "Collapse" else "Expand",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Section visibility pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AdminBillingSectionPill(
                    label = "Flags",
                    icon = Icons.Rounded.GppBad,
                    accent = if (flaggedRefundAccountsCount > 0) LiveCoral else MaterialTheme.colorScheme.primary,
                    expanded = clawbacksExpanded,
                    badgeText = if (flaggedRefundAccountsCount > 0) flaggedRefundAccountsCount.toString() else null,
                    badgeTint = LiveCoral,
                    testTag = "admin_billing_nav_clawbacks",
                    onClick = onToggleClawbacks
                )
                AdminBillingSectionPill(
                    label = "Revenue",
                    icon = Icons.Rounded.AttachMoney,
                    accent = SafetyEmerald,
                    expanded = revenueExpanded,
                    badgeText = null,
                    badgeTint = SafetyEmerald,
                    testTag = "admin_billing_nav_revenue",
                    onClick = onToggleRevenue
                )
                AdminBillingSectionPill(
                    label = "Giveaway",
                    icon = Icons.Rounded.AutoAwesome,
                    accent = ModAmber,
                    expanded = giveawayExpanded,
                    badgeText = if (giveawayLive) "LIVE" else null,
                    badgeTint = ModAmber,
                    testTag = "admin_billing_nav_giveaway",
                    onClick = onToggleGiveaway
                )
                AdminBillingSectionPill(
                    label = "Refunds",
                    icon = Icons.Rounded.CurrencyExchange,
                    accent = ModAmber,
                    expanded = refundsExpanded,
                    badgeText = if (pendingRefundsCount > 0) pendingRefundsCount.toString() else null,
                    badgeTint = ModAmber,
                    testTag = "admin_billing_nav_refunds",
                    onClick = onToggleRefunds
                )
                AdminBillingSectionPill(
                    label = "Perks",
                    icon = Icons.Rounded.CardGiftcard,
                    accent = if (perkAlertActive) LiveCoral else VoiceCyan,
                    expanded = perksExpanded,
                    badgeText = if (perkAlertActive) "!" else null,
                    badgeTint = LiveCoral,
                    testTag = "admin_billing_nav_perks",
                    onClick = onTogglePerks
                )
            }

            HorizontalDivider(color = vox.cardBorder)

            // Compact Pill Quick Actions Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onQuickIssueRefund,
                    shape = RoundedCornerShape(999.dp),
                    color = vox.streakBadge.container,
                    border = BorderStroke(1.dp, vox.streakBadge.border),
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .testTag("admin_billing_quick_refund")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CurrencyExchange,
                            contentDescription = "Issue Refund",
                            tint = vox.streakBadge.content,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Issue Refund",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = vox.streakBadge.content,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(vox.primaryButtonBrush)
                        .clickable(onClick = onQuickGrantPerk)
                        .testTag("admin_billing_quick_perk"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = "Grant Perk or Points",
                            tint = vox.primaryButtonContent,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Grant Perk",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = vox.primaryButtonContent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminBillingSectionPill(
    label: String,
    icon: ImageVector,
    accent: Color,
    expanded: Boolean,
    badgeText: String?,
    badgeTint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (expanded) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (expanded) 1.dp else 0.75.dp,
            color = if (expanded) accent else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .height(28.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (expanded) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontWeight = if (expanded) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (expanded) accent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            if (!badgeText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeTint
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp)
                    )
                }
            }
        }
    }
}
