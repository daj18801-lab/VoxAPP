package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ProTier
import com.example.data.StaffTier
import com.example.data.UserProfile
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoiceCyan
import java.util.Locale

enum class AdminMembershipFilter(val label: String) {
    ALL("All"),
    FREE("Free"),
    VOX_PRO("VOX Pro"),
    VIP_PRO("VIP Pro")
}

/**
 * Resolves a member's active subscription tier for Admin membership lists and revenue tallies.
 * Staff/Admin accounts receive perks by role and do not contribute to subscriber revenue unless
 * they hold an active non-staff paid subscription.
 */
fun resolveAdminMemberTier(
    user: UserProfile,
    staffTier: StaffTier,
    nowMillis: Long = System.currentTimeMillis()
): ProTier {
    if (staffTier.isStaff()) return ProTier.FREE
    if (!user.isProSubscriberOnly(nowMillis)) return ProTier.FREE
    val parsed = ProTier.fromRaw(user.proTier)
    return if (parsed == ProTier.FREE) ProTier.PRO else parsed
}

fun formatMonthlyRevenueUsd(cents: Long): String {
    val safeCents = cents.coerceAtLeast(0L)
    return String.format(Locale.US, "$%.2f", safeCents / 100.0)
}

@Composable
fun AdminMonthlyRevenueSectionCard(
    freeCount: Int,
    voxProCount: Int,
    vipProCount: Int,
    selectedFilter: AdminMembershipFilter? = null,
    onSelectFilter: (AdminMembershipFilter) -> Unit,
    modifier: Modifier = Modifier,
    cardTestTag: String = "admin_total_monthly_revenue_card",
    collapsible: Boolean = false,
    expanded: Boolean = true,
    onToggleExpanded: () -> Unit = {}
) {
    val voxProCents = voxProCount.toLong() * ProTier.PRO.priceCents
    val vipProCents = vipProCount.toLong() * ProTier.VIP_PRO.priceCents
    val totalMonthlyCents = voxProCents + vipProCents
    val totalPaidCount = voxProCount + vipProCount
    val contentVisible = !collapsible || expanded

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SafetyEmerald.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, SafetyEmerald.copy(alpha = 0.40f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag(cardTestTag)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(if (contentVisible) 10.dp else 0.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (collapsible) {
                            Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onToggleExpanded)
                                .testTag("admin_revenue_section_header")
                        } else {
                            Modifier
                        }
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SafetyEmerald.copy(alpha = 0.16f),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AttachMoney,
                                contentDescription = "Total monthly revenue",
                                tint = SafetyEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Total Monthly Revenue",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (contentVisible) {
                                "$totalPaidCount active paid ${if (totalPaidCount == 1) "member" else "members"} · Tap a tier to view list"
                            } else {
                                "$totalPaidCount paid · $freeCount free · Tap to view breakdown"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = SafetyEmerald,
                        modifier = Modifier.testTag("admin_total_monthly_revenue_value")
                    ) {
                        Text(
                            text = "${formatMonthlyRevenueUsd(totalMonthlyCents)}/mo",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color(0xFF00261A),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    if (collapsible) {
                        Icon(
                            imageVector = if (contentVisible) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (contentVisible) "Collapse monthly revenue" else "Expand monthly revenue",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = contentVisible,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MembershipRevenueTile(
                        title = "Free",
                        count = freeCount,
                        revenueText = "$0.00/mo",
                        priceNote = "Free tier",
                        accentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selected = selectedFilter == AdminMembershipFilter.FREE,
                        onClick = { onSelectFilter(AdminMembershipFilter.FREE) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_revenue_tile_free")
                    )
                    MembershipRevenueTile(
                        title = "VOX Pro",
                        count = voxProCount,
                        revenueText = "${formatMonthlyRevenueUsd(voxProCents)}/mo",
                        priceNote = ProTier.PRO.priceLabel,
                        accentColor = VoiceCyan,
                        selected = selectedFilter == AdminMembershipFilter.VOX_PRO,
                        onClick = { onSelectFilter(AdminMembershipFilter.VOX_PRO) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_revenue_tile_vox_pro")
                    )
                    MembershipRevenueTile(
                        title = "VIP Pro",
                        count = vipProCount,
                        revenueText = "${formatMonthlyRevenueUsd(vipProCents)}/mo",
                        priceNote = ProTier.VIP_PRO.priceLabel,
                        accentColor = ModAmber,
                        selected = selectedFilter == AdminMembershipFilter.VIP_PRO,
                        onClick = { onSelectFilter(AdminMembershipFilter.VIP_PRO) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_revenue_tile_vip_pro")
                    )
                }
            }
        }
    }
}

@Composable
private fun MembershipRevenueTile(
    title: String,
    count: Int,
    revenueText: String,
    priceNote: String,
    accentColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$count ${if (count == 1) "user" else "users"}",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = revenueText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                ),
                color = if (accentColor == MaterialTheme.colorScheme.onSurfaceVariant) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    SafetyEmerald
                },
                maxLines = 1
            )
            Text(
                text = priceNote,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
fun AdminMembershipFilterBar(
    selectedFilter: AdminMembershipFilter,
    allCount: Int,
    freeCount: Int,
    voxProCount: Int,
    vipProCount: Int,
    onSelectFilter: (AdminMembershipFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val options = listOf(
        Triple(AdminMembershipFilter.ALL, "All ($allCount)", Icons.Rounded.Groups),
        Triple(AdminMembershipFilter.FREE, "Free ($freeCount)", Icons.Rounded.Groups),
        Triple(AdminMembershipFilter.VOX_PRO, "VOX Pro ($voxProCount)", Icons.Rounded.Stars),
        Triple(AdminMembershipFilter.VIP_PRO, "VIP Pro ($vipProCount)", Icons.Rounded.Diamond)
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        options.forEach { (filter, label, icon) ->
            val selected = selectedFilter == filter
            val accent = when (filter) {
                AdminMembershipFilter.VOX_PRO -> VoiceCyan
                AdminMembershipFilter.VIP_PRO -> ModAmber
                AdminMembershipFilter.FREE -> MaterialTheme.colorScheme.secondary
                AdminMembershipFilter.ALL -> MaterialTheme.colorScheme.primary
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (selected) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onSelectFilter(filter) }
                    .testTag("admin_users_filter_${filter.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = filter.label,
                        tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                        ),
                        color = if (selected) accent else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun AdminMembershipTallyBanner(
    filter: AdminMembershipFilter,
    matchingCount: Int,
    modifier: Modifier = Modifier
) {
    if (filter == AdminMembershipFilter.ALL) return
    val (accent, title, subtitle, tag) = when (filter) {
        AdminMembershipFilter.VOX_PRO -> {
            val total = matchingCount.toLong() * ProTier.PRO.priceCents
            listOf(
                VoiceCyan,
                "VOX Pro Revenue Tally: ${formatMonthlyRevenueUsd(total)}/mo",
                "$matchingCount ${if (matchingCount == 1) "member" else "members"} × ${ProTier.PRO.priceLabel}",
                "admin_vox_pro_revenue_tally"
            )
        }
        AdminMembershipFilter.VIP_PRO -> {
            val total = matchingCount.toLong() * ProTier.VIP_PRO.priceCents
            listOf(
                ModAmber,
                "VIP Pro Revenue Tally: ${formatMonthlyRevenueUsd(total)}/mo",
                "$matchingCount ${if (matchingCount == 1) "member" else "members"} × ${ProTier.VIP_PRO.priceLabel}",
                "admin_vip_pro_revenue_tally"
            )
        }
        AdminMembershipFilter.FREE -> {
            listOf(
                MaterialTheme.colorScheme.onSurfaceVariant,
                "Free Members: $matchingCount · $0.00/mo",
                "Active free-tier members (non-staff)",
                "admin_free_members_tally"
            )
        }
        AdminMembershipFilter.ALL -> return
    }
    val tintColor = accent as Color
    val heading = title as String
    val detail = subtitle as String
    val testTagStr = tag as String

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = tintColor.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, tintColor.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTagStr)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = heading,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = if (filter == AdminMembershipFilter.FREE) MaterialTheme.colorScheme.onSurface else tintColor
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
