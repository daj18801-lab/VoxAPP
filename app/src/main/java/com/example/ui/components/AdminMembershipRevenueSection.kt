package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MinutePackType
import com.example.data.PointTransaction
import com.example.data.PointTransactionType
import com.example.data.ProTier
import com.example.data.StaffTier
import com.example.data.UserProfile
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxTheme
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

    val vox = VoxTheme.colors
    VoxChatBlockRow(
        dividerColor = vox.onlineBadge.border,
        modifier = modifier
            .fillMaxWidth()
            .testTag(cardTestTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (contentVisible) 9.dp else 0.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (collapsible) {
                            Modifier
                                .heightIn(min = 34.dp)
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
                        shape = RoundedCornerShape(999.dp),
                        color = vox.onlineBadge.container,
                        border = BorderStroke(1.dp, vox.onlineBadge.border),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AttachMoney,
                                contentDescription = "Total monthly revenue",
                                tint = vox.onlineBadge.content,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Monthly Revenue",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (contentVisible) {
                                "$totalPaidCount paid · Tap tier to filter"
                            } else {
                                "$totalPaidCount paid · $freeCount free"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = vox.onlineBadge.container,
                        border = BorderStroke(1.dp, vox.onlineBadge.border),
                        modifier = Modifier.testTag("admin_total_monthly_revenue_value")
                    ) {
                        Text(
                            text = "${formatMonthlyRevenueUsd(totalMonthlyCents)}/mo",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = vox.onlineBadge.content,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    if (collapsible) {
                        Icon(
                            imageVector = if (contentVisible) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (contentVisible) "Collapse monthly revenue" else "Expand monthly revenue",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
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
                        accentColor = MaterialTheme.colorScheme.primary,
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
    val vox = VoxTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accentColor.copy(alpha = 0.14f) else vox.subtleCardSurface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accentColor else vox.cardBorder
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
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
    selectedSort: AdminUserSortOption? = null,
    onSelectSort: ((AdminUserSortOption) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val options = listOf(
        AdminMembershipFilter.ALL to "All",
        AdminMembershipFilter.FREE to "Free",
        AdminMembershipFilter.VOX_PRO to "Pro",
        AdminMembershipFilter.VIP_PRO to "VIP"
    )
    var sortMenuExpanded by remember { mutableStateOf(false) }
    val primaryBlue = MaterialTheme.colorScheme.primary
    val vox = VoxTheme.colors

    VoxChatBlockRow(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                options.forEach { (filter, shortLabel) ->
                    val selected = selectedFilter == filter
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onSelectFilter(filter) }
                            .testTag("admin_users_filter_${filter.name.lowercase()}")
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) primaryBlue else vox.subtleCardSurface,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) primaryBlue else vox.cardBorder
                            )
                        ) {
                            Text(
                                text = shortLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            if (selectedSort != null && onSelectSort != null) {
                Box(modifier = Modifier.testTag("admin_users_sort_bar")) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { sortMenuExpanded = true }
                            .testTag("admin_users_sort_dropdown_trigger")
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = primaryBlue.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, primaryBlue.copy(alpha = 0.30f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapVert,
                                    contentDescription = "Sort users",
                                    tint = primaryBlue,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Sort: ${selectedSort.label}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = primaryBlue,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false }
                    ) {
                        AdminUserSortOption.entries.forEach { option ->
                            val isSelected = option == selectedSort
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = option.label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) primaryBlue else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                trailingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = primaryBlue,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else {
                                    null
                                },
                                onClick = {
                                    sortMenuExpanded = false
                                    onSelectSort(option)
                                },
                                modifier = Modifier.testTag(option.testTag)
                            )
                        }
                    }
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
                MaterialTheme.colorScheme.primary,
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

    val vox = com.example.ui.theme.VoxTheme.colors
    VoxChatBlockRow(
        backgroundColor = tintColor.copy(alpha = 0.09f).compositeOver(vox.cardSurface),
        dividerColor = tintColor.copy(alpha = 0.35f),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTagStr)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminMinutePacksBillingCard(
    allTransactions: List<PointTransaction>,
    allUsers: List<UserProfile>,
    collapsible: Boolean = true,
    expanded: Boolean = true,
    onToggleExpanded: () -> Unit = {},
    onRequestReverseGift: ((PointTransaction) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val nowMs = System.currentTimeMillis()
    val minutePackTxs = allTransactions.filter { it.typeEnum().isMinutePackTransaction() }
    val pttTxs = minutePackTxs.filter {
        it.typeEnum() == PointTransactionType.BUY_PTT_MINUTES ||
            it.typeEnum() == PointTransactionType.GIFT_PTT_MINUTES
    }
    val voiceTxs = minutePackTxs.filter {
        it.typeEnum() == PointTransactionType.BUY_VOICE_MINUTES ||
            it.typeEnum() == PointTransactionType.GIFT_VOICE_MINUTES
    }
    val giftedTxs = minutePackTxs.filter {
        it.typeEnum() == PointTransactionType.GIFT_PTT_MINUTES ||
            it.typeEnum() == PointTransactionType.GIFT_VOICE_MINUTES
    }
    val totalGrossCents = minutePackTxs.sumOf { it.grossCents.coerceAtLeast(0L) }
    val pttGrossCents = pttTxs.sumOf { it.grossCents.coerceAtLeast(0L) }
    val voiceGrossCents = voiceTxs.sumOf { it.grossCents.coerceAtLeast(0L) }

    val usersWithBonusPtt = allUsers.count { it.bonusPttSeconds > 0L }
    val totalBonusPttMin = allUsers.sumOf { it.bonusPttMinutesRemaining() }
    val usersWithBonusVoice = allUsers.count { it.bonusVoiceSeconds > 0L }
    val totalBonusVoiceMin = allUsers.sumOf { it.bonusVoiceMinutesRemaining() }
    val active7dColorCount = allUsers.count { it.tempNameColorUntilMillis > nowMs }
    val active7dVipBadgeCount = allUsers.count { it.tempVipBadgeUntilMillis > nowMs }

    val isExpanded = !collapsible || expanded

    VoxChatBlockRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_billing_minute_packs_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .then(
                        if (collapsible) {
                            Modifier.clickable(onClick = onToggleExpanded)
                        } else {
                            Modifier
                        }
                    )
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Radio,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Minute Packs",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${minutePackTxs.size} orders (${giftedTxs.size} gifted) · ${formatMonthlyRevenueUsd(totalGrossCents)} total",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SafetyEmerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, SafetyEmerald.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = formatMonthlyRevenueUsd(totalGrossCents),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = SafetyEmerald,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                if (collapsible) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse minute packs billing" else "Expand minute packs billing",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                val listState = rememberLazyListState()
                val primaryBlue = MaterialTheme.colorScheme.primary
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LazyColumn(
                        state = listState,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .testTag("admin_minute_pack_orders_list")
                    ) {
                        item(key = "minute_pack_stats") {
                            // Revenue breakdown pills
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MinuteBillingStatBox(
                                    label = "PTT Packs",
                                    value = formatMonthlyRevenueUsd(pttGrossCents),
                                    sub = "${pttTxs.size} sold",
                                    accent = primaryBlue,
                                    modifier = Modifier.weight(1f)
                                )
                                MinuteBillingStatBox(
                                    label = "Voice Packs",
                                    value = formatMonthlyRevenueUsd(voiceGrossCents),
                                    sub = "${voiceTxs.size} sold",
                                    accent = SafetyEmerald,
                                    modifier = Modifier.weight(1f)
                                )
                                MinuteBillingStatBox(
                                    label = "Gifted",
                                    value = "${giftedTxs.size}",
                                    sub = "User-to-user",
                                    accent = ModAmber,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        item(key = "minute_pack_active_perks") {
                            // Active bonus balances & 7-day perks across users
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Active Minute Pack Perks Across Users",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        MinutePerkCountChip("Bonus PTT: ${totalBonusPttMin}m ($usersWithBonusPtt users)", primaryBlue)
                                        MinutePerkCountChip("Bonus Voice: ${totalBonusVoiceMin}m ($usersWithBonusVoice users)", SafetyEmerald)
                                        MinutePerkCountChip("7d Name Color: $active7dColorCount active", ModAmber)
                                        MinutePerkCountChip("7d VIP Badge: $active7dVipBadgeCount active", ModAmber)
                                    }
                                }
                            }
                        }

                        item(key = "minute_pack_store_catalog") {
                            // Store catalog pricing & bundled perks reference
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = "In-App Store Packs & Bundled Perks",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    MinutePackType.pttPacks().forEach { pack ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${pack.title} · ${pack.perkSummary}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = pack.priceLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = primaryBlue
                                            )
                                        }
                                    }
                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 2.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    )
                                    MinutePackType.voicePacks().forEach { pack ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${pack.title} · ${pack.perkSummary}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = pack.priceLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = SafetyEmerald
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (minutePackTxs.isNotEmpty()) {
                            item(key = "minute_pack_orders_header") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Recent Minute Pack Orders & Gifts",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${minutePackTxs.size} total",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            itemsIndexed(
                                items = minutePackTxs,
                                key = { idx, tx -> "minute_pack_tx_${idx}_${tx.id}" }
                            ) { _, tx ->
                                val isGift = tx.typeEnum() == PointTransactionType.GIFT_PTT_MINUTES ||
                                    tx.typeEnum() == PointTransactionType.GIFT_VOICE_MINUTES
                                val isPtt = tx.typeEnum() == PointTransactionType.BUY_PTT_MINUTES ||
                                    tx.typeEnum() == PointTransactionType.GIFT_PTT_MINUTES
                                val liveBuyerName = resolveLiveDisplayName(
                                    tx.buyerId,
                                    tx.buyerName.ifBlank { tx.buyerId.take(10) }
                                )
                                val liveRecipientName = resolveLiveDisplayName(
                                    tx.creatorId,
                                    tx.creatorName
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = when {
                                                    isGift -> Icons.Rounded.CardGiftcard
                                                    isPtt -> Icons.Rounded.Radio
                                                    else -> Icons.Rounded.PhoneInTalk
                                                },
                                                contentDescription = null,
                                                tint = if (isGift) ModAmber else if (isPtt) primaryBlue else SafetyEmerald,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            val packTitle = MinutePackType.fromRaw(tx.postId)?.title ?: tx.typeEnum().label
                                            Text(
                                                text = packTitle,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (tx.grossCents > 0L) formatMonthlyRevenueUsd(tx.grossCents) else "Staff",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = SafetyEmerald
                                            )
                                        }
                                        Text(
                                            text = "Buyer: $liveBuyerName",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        if (isGift && liveRecipientName.isNotBlank()) {
                                            Text(
                                                text = "Recipient: $liveRecipientName",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                                color = if (tx.refunded) MaterialTheme.colorScheme.onSurfaceVariant else ModAmber,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            if (tx.refunded) {
                                                Text(
                                                    text = "Returned to $liveBuyerName",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = SafetyEmerald
                                                )
                                            } else if (onRequestReverseGift != null) {
                                                OutlinedButton(
                                                    onClick = { onRequestReverseGift(tx) },
                                                    shape = RoundedCornerShape(8.dp),
                                                    border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.6f)),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                    modifier = Modifier
                                                        .heightIn(min = 36.dp)
                                                        .testTag("minute_pack_reverse_gift_${tx.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Undo,
                                                        contentDescription = "Return gift to sender",
                                                        tint = ModAmber,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(Modifier.width(5.dp))
                                                    Text(
                                                        text = "Return to $liveBuyerName",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = ModAmber
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (listState.canScrollForward) {
                        Text(
                            text = "Scroll for more ↓",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MinuteBillingStatBox(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MinutePerkCountChip(
    label: String,
    accent: Color
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = accent,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

