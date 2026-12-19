package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.PresenceOnlineGreen
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxTheme
import java.util.Calendar
import java.util.Locale

data class OwnerMorningCoffeeKpiMetrics(
    val liveOnlineUsersCount: Int = 0,
    val activePttThreadsCount: Int = 0,
    val activeLiveRoomsCount: Int = 0,
    val newSignups24hCount: Int = 0,
    val dailySubsRevenueCents: Long = 0L,
    val dailyMinutePacksRevenueCents: Long = 0L,
    val openUrgentReportsCount: Int = 0,
    val totalOpenReportsCount: Int = 0
) {
    val totalActivePttChannelsCount: Int
        get() = activePttThreadsCount + activeLiveRoomsCount

    val totalDailyRevenueCents: Long
        get() = dailySubsRevenueCents + dailyMinutePacksRevenueCents
}

/**
 * Admin-only (never shown to Support Staff) "Morning Coffee" 5-second executive KPI briefing
 * pinned at the very top of the Admin Console.
 */
@Composable
fun OwnerMorningCoffeeKpiCard(
    metrics: OwnerMorningCoffeeKpiMetrics,
    onTapOnlineUsers: () -> Unit,
    onTapActivePttChannels: () -> Unit,
    onTapNewSignups24h: () -> Unit,
    onTapDailyRevenue: () -> Unit,
    onTapUrgentReports: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    val hourOfDay = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = when {
        hourOfDay < 12 -> stringResource(R.string.owner_coffee_greeting_morning)
        hourOfDay < 18 -> stringResource(R.string.owner_coffee_greeting_afternoon)
        else -> stringResource(R.string.owner_coffee_greeting_evening)
    }

    val hasUrgent = metrics.openUrgentReportsCount > 0
    val totalRevenueFormatted = formatUsdCompact(metrics.totalDailyRevenueCents)
    val subsRevenueFormatted = formatUsdCompact(metrics.dailySubsRevenueCents)
    val packsRevenueFormatted = formatUsdCompact(metrics.dailyMinutePacksRevenueCents)

    val cardBorderColor = if (hasUrgent) {
        LiveCoral.copy(alpha = 0.45f)
    } else {
        ModAmber.copy(alpha = 0.36f)
    }

    val cardBrush = Brush.linearGradient(
        colors = listOf(
            ModAmber.copy(alpha = 0.11f),
            vox.subtleCardSurface,
            VoiceCyan.copy(alpha = 0.08f)
        )
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, cardBorderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("owner_morning_coffee_kpi_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBrush)
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Executive Briefing Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(ModAmber.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalCafe,
                        contentDescription = stringResource(R.string.owner_coffee_title),
                        tint = ModAmber,
                        modifier = Modifier.size(15.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$greeting · ${stringResource(R.string.owner_coffee_title)}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.1).sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (hasUrgent) vox.dangerBadge.container else vox.onlineBadge.container,
                    border = BorderStroke(
                        1.dp,
                        if (hasUrgent) vox.dangerBadge.border else vox.onlineBadge.border
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (hasUrgent) LiveCoral else SafetyEmerald)
                        )
                        Text(
                            text = if (hasUrgent) {
                                stringResource(
                                    R.string.owner_coffee_badge_urgent,
                                    metrics.openUrgentReportsCount
                                )
                            } else {
                                stringResource(R.string.owner_coffee_badge_healthy)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = if (hasUrgent) vox.dangerBadge.content else vox.onlineBadge.content,
                            maxLines = 1
                        )
                    }
                }
            }

            // Row 1: Two Executive Hero Tiles (Daily Revenue + Open Urgent Reports)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                val revLabel = stringResource(R.string.owner_coffee_kpi_revenue)
                val revSub = stringResource(
                    R.string.owner_coffee_kpi_revenue_breakdown,
                    subsRevenueFormatted,
                    packsRevenueFormatted
                )
                CoffeeHeroKpiTile(
                    icon = Icons.Rounded.Payments,
                    label = revLabel,
                    value = totalRevenueFormatted,
                    sublabel = revSub,
                    accent = SafetyEmerald,
                    highlighted = metrics.totalDailyRevenueCents > 0L,
                    testTag = "owner_coffee_kpi_revenue",
                    onClick = onTapDailyRevenue,
                    modifier = Modifier.weight(1.1f)
                )

                val urgentLabel = stringResource(R.string.owner_coffee_kpi_urgent)
                val urgentSub = when {
                    hasUrgent -> stringResource(
                        R.string.owner_coffee_kpi_urgent_open,
                        metrics.totalOpenReportsCount
                    )
                    metrics.totalOpenReportsCount > 0 -> stringResource(
                        R.string.owner_coffee_kpi_urgent_clear,
                        metrics.totalOpenReportsCount
                    )
                    else -> stringResource(R.string.owner_coffee_kpi_urgent_none)
                }
                CoffeeHeroKpiTile(
                    icon = if (hasUrgent) Icons.Rounded.ReportProblem else Icons.Rounded.VerifiedUser,
                    label = urgentLabel,
                    value = metrics.openUrgentReportsCount.toString(),
                    sublabel = urgentSub,
                    accent = if (hasUrgent) LiveCoral else SafetyEmerald,
                    highlighted = hasUrgent,
                    testTag = "owner_coffee_kpi_urgent_reports",
                    onClick = onTapUrgentReports,
                    modifier = Modifier.weight(0.95f)
                )
            }

            // Row 2: Three Compact Live Activity Tiles (Online Now, Active PTT, New Signups 24h)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CoffeeCompactKpiTile(
                    label = stringResource(R.string.owner_coffee_kpi_online),
                    value = metrics.liveOnlineUsersCount.toString(),
                    accent = PresenceOnlineGreen,
                    showPresenceDot = true,
                    icon = null,
                    microSub = null,
                    testTag = "owner_coffee_kpi_online_users",
                    onClick = onTapOnlineUsers,
                    modifier = Modifier.weight(1f)
                )

                CoffeeCompactKpiTile(
                    label = stringResource(R.string.owner_coffee_kpi_ptt),
                    value = metrics.totalActivePttChannelsCount.toString(),
                    accent = VoiceCyan,
                    showPresenceDot = false,
                    icon = Icons.Rounded.GraphicEq,
                    microSub = if (metrics.totalActivePttChannelsCount > 0) {
                        stringResource(
                            R.string.owner_coffee_kpi_ptt_breakdown,
                            metrics.activePttThreadsCount,
                            metrics.activeLiveRoomsCount
                        )
                    } else null,
                    testTag = "owner_coffee_kpi_active_ptt",
                    onClick = onTapActivePttChannels,
                    modifier = Modifier.weight(1.1f)
                )

                CoffeeCompactKpiTile(
                    label = stringResource(R.string.owner_coffee_kpi_signups),
                    value = if (metrics.newSignups24hCount > 0) "+${metrics.newSignups24hCount}" else "0",
                    accent = SnapBlue,
                    showPresenceDot = false,
                    icon = Icons.Rounded.PersonAdd,
                    microSub = null,
                    testTag = "owner_coffee_kpi_new_signups",
                    onClick = onTapNewSignups24h,
                    modifier = Modifier.weight(0.95f)
                )
            }
        }
    }
}

@Composable
private fun CoffeeHeroKpiTile(
    icon: ImageVector,
    label: String,
    value: String,
    sublabel: String,
    accent: Color,
    highlighted: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    val a11yText = stringResource(R.string.owner_coffee_kpi_a11y, label, value)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (highlighted) accent.copy(alpha = 0.11f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
        border = BorderStroke(1.dp, if (highlighted) accent.copy(alpha = 0.42f) else vox.cardBorder),
        modifier = modifier
            .heightIn(min = 60.dp)
            .semantics { contentDescription = a11yText }
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp
                ),
                color = if (highlighted) accent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sublabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CoffeeCompactKpiTile(
    label: String,
    value: String,
    accent: Color,
    showPresenceDot: Boolean,
    icon: ImageVector?,
    microSub: String?,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    val a11yText = stringResource(R.string.owner_coffee_kpi_a11y, label, value)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(11.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.84f),
        border = BorderStroke(1.dp, vox.cardBorder),
        modifier = modifier
            .heightIn(min = 52.dp)
            .semantics { contentDescription = a11yText }
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (showPresenceDot) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                } else if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(12.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!microSub.isNullOrBlank()) {
                Text(
                    text = microSub,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun formatUsdCompact(cents: Long): String {
    val safeCents = cents.coerceAtLeast(0L)
    if (safeCents == 0L) return "$0"
    val wholeDollars = safeCents / 100L
    val remCents = safeCents % 100L
    return if (remCents == 0L) {
        String.format(Locale.US, "$%,d", wholeDollars)
    } else {
        String.format(Locale.US, "$%,d.%02d", wholeDollars, remCents)
    }
}
