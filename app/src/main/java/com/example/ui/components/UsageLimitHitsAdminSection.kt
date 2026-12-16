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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.data.AppPerkType
import com.example.data.PerkGrant
import com.example.data.ProTier
import com.example.data.StaffTier
import com.example.data.UsageLimitHit
import com.example.data.UsageLimitType
import com.example.media.UsageQuotaManager
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxTheme
import java.text.SimpleDateFormat
import java.util.Locale

enum class LimitHitRangeFilter(val label: String) {
    TODAY("Today"),
    LAST_7_DAYS("7 Days"),
    ALL("All Time")
}

/**
 * Simple top quick filter chips for spotting patterns at a glance:
 * All | Voice Call | Video Call | PTT | Stories (+ Themes when present).
 */
enum class LimitCategoryFilter(val label: String) {
    ALL("All"),
    VOICE_NOTES("Voice Notes"),
    VOICE_CALL("Voice Call"),
    VIDEO_CALL("Video Call"),
    PTT("PTT"),
    STORIES("Stories"),
    THEMES("Themes");

    fun matches(type: UsageLimitType): Boolean = when (this) {
        ALL -> true
        VOICE_NOTES -> type == UsageLimitType.VOICE_NOTE_MONTHLY
        VOICE_CALL -> type == UsageLimitType.VOICE_DAILY || type == UsageLimitType.VOICE_MONTHLY
        VIDEO_CALL -> type == UsageLimitType.VIDEO_DAILY || type == UsageLimitType.VIDEO_MONTHLY
        PTT -> type == UsageLimitType.PTT_MONTHLY
        STORIES -> type == UsageLimitType.STORIES_WEEKLY
        THEMES -> type == UsageLimitType.CUSTOM_THEME
    }
}

/**
 * Admin Console analytics section for `usageLimitHits/{uid}_{limitType}_{YYYY-MM-DD}`
 * plus the Admin/Staff Unlimited Media & VOX Pro Trial Grants log.
 */
fun LazyListScope.usageLimitHitsAdminSection(
    hits: List<UsageLimitHit>,
    unlimitedPassGrants: List<PerkGrant>,
    selectedRange: LimitHitRangeFilter,
    onSelectRange: (LimitHitRangeFilter) -> Unit,
    selectedCategory: LimitCategoryFilter,
    onSelectCategory: (LimitCategoryFilter) -> Unit,
    onTapUserHit: (UsageLimitHit) -> Unit,
    onOpenGrantUnlimitedPass: () -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onDeleteHit: (String) -> Unit
) {
    val nowMs = System.currentTimeMillis()
    val todayKey = UsageQuotaManager.currentUtcDateString(nowMs)
    val last7DayKeys = (0..6).map { offset ->
        UsageQuotaManager.currentUtcDateString(nowMs - offset * 86_400_000L)
    }.toSet()

    val todayHits = hits.filter { it.dateKey == todayKey }
    val todayUniqueUsers = todayHits.map { it.userId }.distinct().size
    val sevenDayHits = hits.filter { it.dateKey in last7DayKeys }
    val sevenDayUniqueUsers = sevenDayHits.map { it.userId }.distinct().size

    val rangeFiltered = when (selectedRange) {
        LimitHitRangeFilter.TODAY -> todayHits
        LimitHitRangeFilter.LAST_7_DAYS -> sevenDayHits
        LimitHitRangeFilter.ALL -> hits
    }
    val filteredHits = rangeFiltered.filter { selectedCategory.matches(it.limitTypeEnum()) }
    val filteredUniqueUsers = filteredHits.map { it.userId }.distinct().size

    // Show All | Voice Call | Video Call | PTT | Stories front-and-center (+ Themes if any exist)
    val hasThemeHits = rangeFiltered.any { it.limitTypeEnum() == UsageLimitType.CUSTOM_THEME }
    val visibleCategories = if (hasThemeHits) {
        LimitCategoryFilter.entries
    } else {
        listOf(
            LimitCategoryFilter.ALL,
            LimitCategoryFilter.VOICE_NOTES,
            LimitCategoryFilter.VOICE_CALL,
            LimitCategoryFilter.VIDEO_CALL,
            LimitCategoryFilter.PTT,
            LimitCategoryFilter.STORIES
        )
    }

    // Breakdown by limit type within selected range
    val breakdown = UsageLimitType.entries.map { type ->
        val matching = rangeFiltered.filter { it.limitTypeEnum() == type }
        val uniqueCount = matching.map { it.userId }.distinct().size
        Triple(type, uniqueCount, matching.size)
    }.filter { it.third > 0 }.sortedByDescending { it.second }
    val maxBreakdownCount = (breakdown.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

    // Daily unique-user rollup (descending by dateKey)
    val dailyTrend = hits
        .filter { it.dateKey.isNotBlank() && selectedCategory.matches(it.limitTypeEnum()) }
        .groupBy { it.dateKey }
        .entries
        .sortedByDescending { it.key }
        .take(14)

    item(key = "admin_limits_summary_header") {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_usage_limit_hits_section")
        ) {
            val vox = VoxTheme.colors
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = vox.cardSurface,
                border = BorderStroke(1.dp, vox.cardBorder),
                shadowElevation = if (vox.isDark) 0.dp else 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = "Usage limit analytics",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Daily Tier Limit Hit Log",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            Text(
                                text = "1 log per user, per limit type, per day · Tap any user below to view profile or grant an unlimited pass / Pro trial.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LimitMetricPill(
                            label = "Unique Today",
                            value = "$todayUniqueUsers",
                            accent = if (todayUniqueUsers > 0) LiveCoral else SafetyEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        LimitMetricPill(
                            label = "Hits Today",
                            value = "${todayHits.size}",
                            accent = ModAmber,
                            modifier = Modifier.weight(1f)
                        )
                        LimitMetricPill(
                            label = "7d Unique",
                            value = "$sevenDayUniqueUsers",
                            accent = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(vox.primaryButtonBrush)
                            .clickable(onClick = onOpenGrantUnlimitedPass)
                            .testTag("admin_grant_unlimited_pass_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AllInclusive,
                                contentDescription = null,
                                tint = vox.primaryButtonContent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Grant Unlimited Pass or Pro Trial",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = vox.primaryButtonContent
                            )
                        }
                    }
                }
            }

            // Compact non-scrolling category filter buttons: All | Voice | Video | PTT | Stories (+ Themes)
            val categoryRows = if (visibleCategories.size <= 5) {
                listOf(visibleCategories)
            } else {
                visibleCategories.chunked(3)
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_limits_category_chips_row")
            ) {
                categoryRows.forEach { rowCats ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        rowCats.forEach { cat ->
                            val count = rangeFiltered.count { cat.matches(it.limitTypeEnum()) }
                            val isSelected = selectedCategory == cat
                            val shortLabel = when (cat) {
                                LimitCategoryFilter.ALL -> "All"
                                LimitCategoryFilter.VOICE_NOTES -> "Notes"
                                LimitCategoryFilter.VOICE_CALL -> "Voice"
                                LimitCategoryFilter.VIDEO_CALL -> "Video"
                                LimitCategoryFilter.PTT -> "PTT"
                                LimitCategoryFilter.STORIES -> "Stories"
                                LimitCategoryFilter.THEMES -> "Themes"
                            }
                            Surface(
                                onClick = { onSelectCategory(cat) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) {
                                    vox.activePillStart
                                } else {
                                    vox.cardSurface
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.25.dp else 1.dp,
                                    color = if (isSelected) {
                                        vox.activePillEnd
                                    } else {
                                        vox.cardBorder
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .testTag("admin_limits_cat_${cat.name.lowercase()}")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 3.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = shortLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) {
                                            vox.activePillContent
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "$count",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.5.sp,
                                            fontWeight = if (isSelected || count > 0) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = when {
                                            isSelected -> vox.activePillContent.copy(alpha = 0.88f)
                                            count > 0 -> ModAmber
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        softWrap = false,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Compact equal-weight timeframe filter pills: Today | 7 Days | All Time
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                LimitHitRangeFilter.entries.forEach { range ->
                    val isSelected = selectedRange == range
                    Surface(
                        onClick = { onSelectRange(range) },
                        shape = RoundedCornerShape(999.dp),
                        color = if (isSelected) {
                            vox.proBadge.container
                        } else {
                            vox.cardSurface
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSelected) {
                                vox.proBadge.border
                            } else {
                                vox.cardBorder
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(32.dp)
                            .testTag("admin_limits_range_${range.name.lowercase()}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp)
                        ) {
                            Text(
                                text = range.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) {
                                    vox.proBadge.content
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }

    // Breakdown by Limit Type Card
    if (breakdown.isNotEmpty()) {
        item(key = "admin_limits_breakdown_card") {
            val vox = VoxTheme.colors
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = vox.cardSurface,
                border = BorderStroke(1.dp, vox.cardBorder),
                shadowElevation = if (vox.isDark) 0.dp else 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Insights,
                            contentDescription = "Limit breakdown",
                            tint = ModAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Limit Breakdown · ${selectedRange.label}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    breakdown.forEach { (type, uniqueUsers, totalHits) ->
                        val barColor = limitTypeAccent(type)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = limitTypeIcon(type),
                                        contentDescription = null,
                                        tint = barColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = type.label,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                }
                                Text(
                                    text = if (selectedRange == LimitHitRangeFilter.TODAY) {
                                        "$uniqueUsers user${if (uniqueUsers == 1) "" else "s"}"
                                    } else {
                                        "$uniqueUsers unique · $totalHits hits"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = barColor
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (uniqueUsers.toFloat() / maxBreakdownCount.toFloat()).coerceIn(0.08f, 1f) },
                                color = barColor,
                                trackColor = barColor.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                        }
                    }
                }
            }
        }
    }

    // Daily Unique-User Trend Card
    if (dailyTrend.isNotEmpty()) {
        item(key = "admin_limits_daily_trend_card") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Daily Unique Users Hitting Limits (Last ${dailyTrend.size} Active Days)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    dailyTrend.forEachIndexed { idx, (dateKey, dayHits) ->
                        val uniqueDayUsers = dayHits.map { it.userId }.distinct().size
                        val isToday = dateKey == todayKey
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = dateKey,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isToday) VoiceCyan else MaterialTheme.colorScheme.onSurface
                                )
                                if (isToday) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = VoiceCyan.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "TODAY",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = VoiceCyan,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "$uniqueDayUsers unique user${if (uniqueDayUsers == 1) "" else "s"} · ${dayHits.size} hit${if (dayHits.size == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (uniqueDayUsers >= 5) LiveCoral else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (idx < dailyTrend.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }
    }

    // Individual Hit Log Header
    item(key = "admin_limits_log_header") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Limit Hit Entries (${filteredHits.size})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = "$filteredUniqueUsers unique · Tap user to grant",
                style = MaterialTheme.typography.labelSmall,
                color = VoiceCyan
            )
        }
    }

    if (filteredHits.isEmpty()) {
        item(key = "admin_limits_empty") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = SafetyEmerald,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "No limit hits in this view",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "When Free or VOX Pro members hit a daily, monthly, or feature cap, their unique daily hit appears here automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    } else {
        items(filteredHits, key = { "limit_hit_${it.id}" }) { hit ->
            UsageLimitHitRowCard(
                hit = hit,
                onTapRow = { onTapUserHit(hit) },
                onDelete = { onDeleteHit(hit.id) }
            )
        }
    }

    // Dedicated Admin Audit Log of Unlimited PTT/Voice/Video & Pro Trial Passes Granted
    item(key = "admin_unlimited_passes_log_header") {
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CardGiftcard,
                    contentDescription = "Unlimited passes log",
                    tint = SafetyEmerald,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Unlimited Time & Pro Trial Grants (${unlimitedPassGrants.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
            }
        }
    }

    if (unlimitedPassGrants.isEmpty()) {
        item(key = "admin_unlimited_passes_empty") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No Unlimited PTT/Voice/Video passes or Pro Trials have been granted yet. Every pass granted by Admin or Staff is logged here automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    } else {
        items(unlimitedPassGrants, key = { "unlimited_grant_${it.id}" }) { grant ->
            UnlimitedPassGrantLogRow(
                grant = grant,
                onTapTargetProfile = {
                    if (grant.targetUserId.isNotBlank()) {
                        onOpenUserProfile(grant.targetUserId)
                    }
                }
            )
        }
    }
}

@Composable
private fun LimitMetricPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.32f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun UsageLimitHitRowCard(
    hit: UsageLimitHit,
    onTapRow: () -> Unit,
    onDelete: () -> Unit
) {
    val type = hit.limitTypeEnum()
    val tier = hit.proTierEnum()
    val accent = limitTypeAccent(type)
    val timeLabel = hit.createdAt?.toDate()?.let { date ->
        SimpleDateFormat("MMM d · h:mm a", Locale.getDefault()).format(date)
    } ?: hit.dateKey

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onTapRow)
            .testTag("admin_limit_hit_row_${hit.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = limitTypeIcon(type),
                    contentDescription = type.label,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = hit.displayName.ifBlank { hit.userId.take(12) },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    val tierColor = when (tier) {
                        ProTier.FREE -> MaterialTheme.colorScheme.onSurfaceVariant
                        ProTier.PRO -> VoiceCyan
                        ProTier.VIP_PRO -> ModAmber
                        ProTier.BUSINESS -> SafetyEmerald
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = tierColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = tier.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = tierColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = type.label,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = accent
                    )
                    if (hit.limitLabel.isNotBlank()) {
                        Text(
                            text = "· ${hit.limitLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val usageDetail = if (hit.limitMinutes > 0L) {
                        "${hit.usedMinutes}/${hit.limitMinutes} used · $timeLabel"
                    } else {
                        timeLabel
                    }
                    Text(
                        text = usageDetail,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = SafetyEmerald.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "Profile / Grant",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SafetyEmerald,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(34.dp)
                    .testTag("admin_limit_hit_delete_${hit.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete limit hit log",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun UnlimitedPassGrantLogRow(
    grant: PerkGrant,
    onTapTargetProfile: () -> Unit
) {
    val isProTrial = grant.perkTypeEnum() == AppPerkType.VOX_PRO_TRIAL
    val accent = if (isProTrial) ModAmber else SafetyEmerald
    val granterTier = grant.grantedByTierEnum()
    val granterColor = if (granterTier == StaffTier.ADMIN) LiveCoral else VoiceCyan
    val timeLabel = grant.createdAt?.toDate()?.let { date ->
        SimpleDateFormat("MMM d · h:mm a", Locale.getDefault()).format(date)
    } ?: ""

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onTapTargetProfile)
            .testTag("admin_unlimited_grant_row_${grant.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isProTrial) Icons.Rounded.Stars else Icons.Rounded.AllInclusive,
                    contentDescription = grant.perkLabel,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = grant.targetName.ifBlank { grant.targetUserId.take(12) },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accent.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = grant.perkDetail.ifBlank { grant.perkLabel },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = grant.perkLabel.ifBlank { grant.perkTypeEnum().label },
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = granterColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = granterTier.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = granterColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                    Text(
                        text = buildString {
                            append("By ${grant.grantedByName.ifBlank { "Staff" }}")
                            if (timeLabel.isNotBlank()) append(" · $timeLabel")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (grant.reason.isNotBlank()) {
                    Text(
                        text = "Note: ${grant.reason}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun limitTypeIcon(type: UsageLimitType): ImageVector = when (type) {
    UsageLimitType.PTT_MONTHLY -> Icons.Rounded.Radio
    UsageLimitType.VOICE_NOTE_MONTHLY -> Icons.Rounded.Mic
    UsageLimitType.VOICE_DAILY, UsageLimitType.VOICE_MONTHLY -> Icons.Rounded.PhoneInTalk
    UsageLimitType.VIDEO_DAILY, UsageLimitType.VIDEO_MONTHLY -> Icons.Rounded.Videocam
    UsageLimitType.STORIES_WEEKLY -> Icons.Rounded.AutoStories
    UsageLimitType.CUSTOM_THEME -> Icons.Rounded.Palette
    UsageLimitType.SAVED_MEDIA_TOTAL -> Icons.Rounded.Bookmark
}

private fun limitTypeAccent(type: UsageLimitType): Color = when (type) {
    UsageLimitType.PTT_MONTHLY -> VoiceCyan
    UsageLimitType.VOICE_NOTE_MONTHLY -> Color(0xFF06B6D4)
    UsageLimitType.VOICE_DAILY -> LiveCoral
    UsageLimitType.VOICE_MONTHLY -> LiveCoral
    UsageLimitType.VIDEO_DAILY -> ModAmber
    UsageLimitType.VIDEO_MONTHLY -> ModAmber
    UsageLimitType.STORIES_WEEKLY -> SafetyEmerald
    UsageLimitType.CUSTOM_THEME -> Color(0xFFA855F7)
    UsageLimitType.SAVED_MEDIA_TOTAL -> VoiceCyan
}
