package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.material.icons.rounded.SpaceDashboard
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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

/**
 * Top-level operational domains for the Admin Console.
 * Groups all Admin workspaces into 5 clean, predictable pillars:
 * Overview (executive home) + People, Safety, Comms, and System.
 */
enum class AdminConsoleDomain(
    val label: String,
    val icon: ImageVector,
    val tabIds: List<Int>,
    val testTag: String
) {
    OVERVIEW(
        label = "Home",
        icon = Icons.Rounded.SpaceDashboard,
        tabIds = listOf(11),
        testTag = "admin_domain_overview"
    ),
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
        const val OVERVIEW_TAB_ID = 11

        fun forTab(tabId: Int): AdminConsoleDomain =
            entries.firstOrNull { tabId in it.tabIds } ?: OVERVIEW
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
    val subtitle: String = "",
    val icon: ImageVector,
    val badgeCount: Int = 0,
    val testTag: String
)

/**
 * Clean, executive-grade Admin Console navigation header:
 * - Streamlined top bar (Back/emblem, title + role badge + live status, Pending Queue toggle, Workspace Switcher)
 * - Collapsible Action Queue accessible from any workspace
 * - 5-Pillar primary navigation bar (Home | People | Safety | Comms | System)
 * - Clean contextual sub-tabs when inside a multi-workspace domain
 * - Zero bulky telemetry cards stacked above workspace content (those live cleanly on Home/Overview)
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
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
    isAppOwner: Boolean = false
) {
    val vox = VoxTheme.colors
    val activeDomain = AdminConsoleDomain.forTab(activeTab)
    var attentionExpanded by remember { mutableStateOf(false) }
    var showWorkspaceDrawer by remember { mutableStateOf(false) }

    val domainBadgeCount: (AdminConsoleDomain) -> Int = { domain ->
        when (domain) {
            AdminConsoleDomain.OVERVIEW -> 0
            AdminConsoleDomain.PEOPLE -> 0
            AdminConsoleDomain.SAFETY -> reportsTabBadge
            AdminConsoleDomain.COMMS -> alertsTabBadge + supportTicketsBadge
            AdminConsoleDomain.SYSTEM -> 0
        }
    }

    val allSubTabsByDomain: Map<AdminConsoleDomain, List<AdminSubTabMeta>> = remember(
        totalUsersCount,
        staffCount,
        reportsTabBadge,
        todayUniqueLimitUsers,
        alertsTabBadge,
        supportTicketsBadge
    ) {
        mapOf(
            AdminConsoleDomain.OVERVIEW to listOf(
                AdminSubTabMeta(
                    tabIndex = AdminConsoleDomain.OVERVIEW_TAB_ID,
                    label = "Overview",
                    subtitle = "Executive KPIs, system health & quick actions",
                    icon = Icons.Rounded.SpaceDashboard,
                    testTag = "admin_tab_overview"
                )
            ),
            AdminConsoleDomain.PEOPLE to listOf(
                AdminSubTabMeta(
                    tabIndex = 0,
                    label = "Users ($totalUsersCount)",
                    subtitle = "Search accounts, memberships & restrictions",
                    icon = Icons.Rounded.ManageAccounts,
                    testTag = "admin_tab_users"
                ),
                AdminSubTabMeta(
                    tabIndex = 2,
                    label = "Staff ($staffCount)",
                    subtitle = "Manage Admins, Support & staff invites",
                    icon = Icons.Rounded.SupportAgent,
                    testTag = "admin_tab_support"
                )
            ),
            AdminConsoleDomain.SAFETY to listOf(
                AdminSubTabMeta(
                    tabIndex = 1,
                    label = "Reports",
                    subtitle = "Reports, suspensions, mod files & devices",
                    icon = Icons.Rounded.Flag,
                    badgeCount = reportsTabBadge,
                    testTag = "admin_tab_reports"
                ),
                AdminSubTabMeta(
                    tabIndex = 8,
                    label = "Limits",
                    subtitle = "Daily usage limits & unlimited passes",
                    icon = Icons.Rounded.Speed,
                    badgeCount = todayUniqueLimitUsers,
                    testTag = "admin_tab_limits"
                ),
                AdminSubTabMeta(
                    tabIndex = 9,
                    label = "Audit",
                    subtitle = "Chronological staff & moderation activity log",
                    icon = Icons.Rounded.History,
                    testTag = "admin_tab_audit_log"
                )
            ),
            AdminConsoleDomain.COMMS to listOf(
                AdminSubTabMeta(
                    tabIndex = 3,
                    label = "Alerts",
                    subtitle = "Admin inbox, broadcasts & global notices",
                    icon = Icons.Rounded.NotificationsActive,
                    badgeCount = alertsTabBadge,
                    testTag = "admin_tab_alerts"
                ),
                AdminSubTabMeta(
                    tabIndex = 10,
                    label = "Support",
                    subtitle = "User support tickets & staff replies",
                    icon = Icons.Rounded.SupportAgent,
                    badgeCount = supportTicketsBadge,
                    testTag = "admin_tab_support_desk"
                )
            ),
            AdminConsoleDomain.SYSTEM to listOf(
                AdminSubTabMeta(
                    tabIndex = 4,
                    label = "Billing",
                    subtitle = "Revenue, refunds, giveaways & perks",
                    icon = Icons.Rounded.Verified,
                    testTag = "admin_tab_billing"
                ),
                AdminSubTabMeta(
                    tabIndex = 6,
                    label = "Settings",
                    subtitle = "VOX Chat, banners, tabs & storage cleanup",
                    icon = Icons.Rounded.Tune,
                    testTag = "admin_tab_app_config"
                ),
                AdminSubTabMeta(
                    tabIndex = 7,
                    label = "Identity",
                    subtitle = "Admin preview mode & custom staff persona",
                    icon = Icons.Rounded.SwapHoriz,
                    testTag = "admin_tab_identity"
                )
            )
        )
    }

    val subTabsForDomain = allSubTabsByDomain[activeDomain].orEmpty()

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_console_command_chrome")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Row 1: Clean Executive Identity Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onBack != null) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("safety_back_button")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = vox.subtleCardSurface,
                                border = BorderStroke(1.dp, vox.cardBorder),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Back",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(11.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = "Admin console",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (isAppOwner) "Owner Console" else "Admin Console",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.3).sp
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
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(PresenceOnlineGreen)
                            )
                            Text(
                                text = "$onlineUsersCount online · $totalUsersCount users",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Pending Action Queue Pill
                    if (totalAdminNeedsAttention > 0) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { attentionExpanded = !attentionExpanded }
                                .testTag("admin_needs_attention_toggle_pill")
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = vox.dangerBadge.container,
                                border = BorderStroke(1.dp, vox.dangerBadge.border)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(LiveCoral)
                                    )
                                    Text(
                                        text = "$totalAdminNeedsAttention",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = vox.dangerBadge.content
                                    )
                                    Icon(
                                        imageVector = if (attentionExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = if (attentionExpanded) "Hide pending actions" else "Show pending actions",
                                        tint = vox.dangerBadge.content,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = vox.onlineBadge.container,
                            border = BorderStroke(1.dp, vox.onlineBadge.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "All clear",
                                    tint = SafetyEmerald,
                                    modifier = Modifier.size(13.dp)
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

                    // All Workspaces Quick Switcher Button (48.dp touch target)
                    IconButton(
                        onClick = { showWorkspaceDrawer = true },
                        modifier = Modifier.testTag("admin_workspace_switcher_button")
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = vox.subtleCardSurface,
                            border = BorderStroke(1.dp, vox.cardBorder),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Apps,
                                    contentDescription = "All admin workspaces",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Collapsible Action Queue (accessible from any tab)
                AnimatedVisibility(
                    visible = totalAdminNeedsAttention > 0 && attentionExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = vox.dangerBadge.container.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, vox.dangerBadge.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_needs_attention_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "ACTION QUEUE · TAP TO JUMP",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = vox.dangerBadge.content
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                attentionShortcuts.forEach { shortcut ->
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable {
                                                attentionExpanded = false
                                                shortcut.onClick()
                                            }
                                            .testTag(shortcut.testTag)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, shortcut.severityTint.copy(alpha = 0.45f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = shortcut.severityTint
                                                ) {
                                                    Text(
                                                        text = "${shortcut.count}",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.ExtraBold
                                                        ),
                                                        color = Color.White,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                                Text(
                                                    text = shortcut.label,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 11.5.sp,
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
                }

                // Row 2: 5-Pillar Primary Navigation Bar (Home | People | Safety | Comms | System)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = vox.subtleCardSurface,
                    border = BorderStroke(1.dp, vox.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        AdminConsoleDomain.entries.forEach { domain ->
                            val selected = domain == activeDomain
                            val badge = domainBadgeCount(domain)
                            val fgColor by animateColorAsState(
                                targetValue = when {
                                    selected -> MaterialTheme.colorScheme.onPrimary
                                    badge > 0 -> LiveCoral
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                label = "domain_fg_${domain.name}"
                            )
                            val bgColor by animateColorAsState(
                                targetValue = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.Transparent
                                },
                                label = "domain_bg_${domain.name}"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(bgColor)
                                    .clickable {
                                        if (!selected) {
                                            onSelectTab(domain.tabIds.first())
                                        }
                                    }
                                    .testTag(domain.testTag),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 5.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Box(contentAlignment = Alignment.TopEnd) {
                                        Icon(
                                            imageVector = domain.icon,
                                            contentDescription = domain.label,
                                            tint = fgColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        if (badge > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(if (selected) Color.White else LiveCoral)
                                            )
                                        }
                                    }
                                    Text(
                                        text = domain.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = fgColor,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Row 3: Contextual Sub-Navigation Tabs (clean pill chips when domain has multiple views)
                if (subTabsForDomain.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        subTabsForDomain.forEach { tab ->
                            val selected = activeTab == tab.tabIndex
                            val isAlertTab = tab.badgeCount > 0 && !selected
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectTab(tab.tabIndex) }
                                    .testTag(tab.testTag)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = when {
                                        selected -> MaterialTheme.colorScheme.primaryContainer
                                        isAlertTab -> vox.dangerBadge.container
                                        else -> vox.cardSurface
                                    },
                                    border = BorderStroke(
                                        width = if (selected) 1.25.dp else 1.dp,
                                        color = when {
                                            selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                            isAlertTab -> vox.dangerBadge.border
                                            else -> vox.cardBorder
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(36.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tab.label,
                                            tint = when {
                                                selected -> MaterialTheme.colorScheme.primary
                                                isAlertTab -> vox.dangerBadge.content
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = if (tab.badgeCount > 0) "${tab.label} (${tab.badgeCount})" else tab.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.5.sp,
                                                fontWeight = if (selected || isAlertTab) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = when {
                                                selected -> MaterialTheme.colorScheme.onPrimaryContainer
                                                isAlertTab -> vox.dangerBadge.content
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
            HorizontalDivider(color = vox.cardBorder)
        }
    }

    // All Workspaces Quick Switcher Bottom Sheet
    if (showWorkspaceDrawer) {
        ModalBottomSheet(
            onDismissRequest = { showWorkspaceDrawer = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .padding(bottom = 20.dp)
                    .testTag("admin_workspace_switcher_sheet"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Admin Workspaces",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Jump directly to any management tool",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { showWorkspaceDrawer = false },
                        modifier = Modifier.testTag("admin_workspace_switcher_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close workspace menu",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(color = vox.cardBorder)

                AdminConsoleDomain.entries.forEach { domain ->
                    val items = allSubTabsByDomain[domain].orEmpty()
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = domain.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.9.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = vox.subtleCardSurface,
                            border = BorderStroke(1.dp, vox.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                items.forEachIndexed { idx, item ->
                                    val isCurrent = activeTab == item.tabIndex
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 54.dp)
                                            .background(
                                                if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                                else Color.Transparent
                                            )
                                            .clickable {
                                                showWorkspaceDrawer = false
                                                onSelectTab(item.tabIndex)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                            .testTag("workspace_jump_${item.tabIndex}"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, if (isCurrent) MaterialTheme.colorScheme.primary else vox.cardBorder),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = item.icon,
                                                    contentDescription = item.label,
                                                    tint = if (isCurrent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.label,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (item.subtitle.isNotBlank()) {
                                                Text(
                                                    text = item.subtitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        if (item.badgeCount > 0) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = LiveCoral
                                            ) {
                                                Text(
                                                    text = if (item.badgeCount > 99) "99+" else "${item.badgeCount}",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.ExtraBold
                                                    ),
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    if (idx < items.lastIndex) {
                                        HorizontalDivider(
                                            color = vox.cardBorder,
                                            modifier = Modifier.padding(start = 58.dp)
                                        )
                                    }
                                }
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
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Sort,
                contentDescription = "Sort users",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "Sort",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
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
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onSelectSort(option) }
                        .testTag(option.testTag)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (selected) 1.dp else 0.85.dp,
                            color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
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
            shape = RoundedCornerShape(12.dp),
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
                            .heightIn(min = 42.dp)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(9.dp))
                            .then(
                                when {
                                    selected -> Modifier.background(MaterialTheme.colorScheme.primary)
                                    isAlertHighlighted -> Modifier.background(vox.dangerBadge.container)
                                    else -> Modifier
                                }
                            )
                            .clickable { onSelectSubTab(tab) }
                            .testTag(tab.testTag),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = when {
                                    selected -> MaterialTheme.colorScheme.onPrimary
                                    isAlertHighlighted -> vox.dangerBadge.content
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "${tab.label}$countSuffix",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected || isAlertHighlighted) FontWeight.Bold else FontWeight.SemiBold
                                ),
                                color = when {
                                    selected -> MaterialTheme.colorScheme.onPrimary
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
 * Executive Billing Workspace control strip with clean section toggles & action buttons.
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
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Billing & Perks",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onToggleAll(!allExpanded) }
                        .testTag("admin_billing_toggle_all")
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = vox.subtleCardSurface,
                        border = BorderStroke(1.dp, vox.cardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (allExpanded) Icons.Rounded.UnfoldLess else Icons.Rounded.UnfoldMore,
                                contentDescription = if (allExpanded) "Collapse all billing sections" else "Expand all billing sections",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (allExpanded) "Collapse all" else "Expand all",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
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

            // Quick Actions Row (48.dp touch height)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onQuickIssueRefund,
                    shape = RoundedCornerShape(12.dp),
                    color = vox.streakBadge.container,
                    border = BorderStroke(1.dp, vox.streakBadge.border),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("admin_billing_quick_refund")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CurrencyExchange,
                            contentDescription = "Issue Refund",
                            tint = vox.streakBadge.content,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Issue Refund",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = vox.streakBadge.content,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    onClick = onQuickGrantPerk,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("admin_billing_quick_perk")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = "Grant Perk or Points",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Grant Perk",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onPrimary,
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
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (expanded) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(
                width = if (expanded) 1.dp else 0.85.dp,
                color = if (expanded) accent else MaterialTheme.colorScheme.outlineVariant
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (expanded) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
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
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }
    }
}
