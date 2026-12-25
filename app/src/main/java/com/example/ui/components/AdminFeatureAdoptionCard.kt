package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.SwapVert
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
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxTheme
import kotlin.math.roundToInt

/**
 * Represents one major app feature tracked in the Admin Console Feature Adoption Meter.
 */
data class AdminFeatureAdoptionMetric(
    val id: String,
    val title: String,
    val adoptedCount: Int,
    val totalUsersCount: Int,
    val settingsLocationHint: String,
    val icon: ImageVector,
    val accentColor: Color,
    val testTag: String
) {
    val adoptionFraction: Float
        get() = if (totalUsersCount <= 0) {
            0f
        } else {
            (adoptedCount.toFloat() / totalUsersCount.toFloat()).coerceIn(0f, 1f)
        }

    val adoptionPercent: Int
        get() = (adoptionFraction * 100f).roundToInt().coerceIn(0, 100)
}

/**
 * Clean, executive percentage-bar meter inside the Admin Console showing real user adoption
 * across VOX's 5 core power features (Lockscreen PTT, Volume-Down Trigger, Voice-to-Text,
 * Stories, and Gifting) so admins immediately spot beloved vs buried features.
 */
@Composable
fun AdminFeatureAdoptionCard(
    metrics: List<AdminFeatureAdoptionMetric>,
    totalUsersCount: Int,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    var sortRanked by remember { mutableStateOf(true) }
    var inspectedFeatureId by remember { mutableStateOf<String?>(null) }

    val displayedMetrics = remember(metrics, sortRanked) {
        if (sortRanked) {
            metrics.sortedWith(
                compareByDescending<AdminFeatureAdoptionMetric> { it.adoptionPercent }
                    .thenByDescending { it.adoptedCount }
            )
        } else {
            metrics
        }
    }

    val topFeature = remember(metrics) {
        metrics.maxByOrNull { it.adoptedCount }?.takeIf { it.adoptedCount > 0 }
    }
    val lowestFeature = remember(metrics, topFeature) {
        if (topFeature == null) null
        else metrics.minByOrNull { it.adoptedCount }?.takeIf { it.id != topFeature.id }
    }
    val averagePercent = remember(metrics) {
        if (metrics.isEmpty()) 0 else (metrics.sumOf { it.adoptionPercent } / metrics.size)
    }

    VoxChatBlockRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_feature_adoption_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Collapsible Executive Header (48dp+ touch target)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onToggleExpanded)
                    .padding(vertical = 4.dp)
                    .testTag("admin_feature_adoption_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Insights,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.admin_adoption_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.admin_adoption_subtitle, totalUsersCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "Avg $averagePercent%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse feature adoption meter" else "Expand feature adoption meter",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = vox.cardBorder)

                    // Sort toggle row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (topFeature != null && lowestFeature != null) {
                                stringResource(
                                    R.string.admin_adoption_insight_pair,
                                    topFeature.title,
                                    topFeature.adoptionPercent,
                                    lowestFeature.title,
                                    lowestFeature.adoptionPercent
                                )
                            } else {
                                stringResource(R.string.admin_adoption_insight_empty)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )

                        Surface(
                            onClick = { sortRanked = !sortRanked },
                            shape = RoundedCornerShape(999.dp),
                            color = vox.subtleCardSurface,
                            border = BorderStroke(1.dp, vox.cardBorder),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("admin_adoption_sort_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapVert,
                                    contentDescription = "Toggle feature ranking order",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(
                                        if (sortRanked) R.string.admin_adoption_rank_ranked
                                        else R.string.admin_adoption_rank_default
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // 5 Feature Percentage Bars
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        displayedMetrics.forEach { metric ->
                            val isTop = topFeature != null &&
                                metric.id == topFeature.id &&
                                metric.adoptionPercent >= 25
                            val isLowDiscovery = totalUsersCount > 0 && metric.adoptionPercent < 20
                            val isRowExpanded = inspectedFeatureId == metric.id

                            AdminFeatureAdoptionBarRow(
                                metric = metric,
                                isTopLoved = isTop,
                                isLowDiscovery = isLowDiscovery,
                                expanded = isRowExpanded,
                                onClick = {
                                    inspectedFeatureId = if (isRowExpanded) null else metric.id
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminFeatureAdoptionBarRow(
    metric: AdminFeatureAdoptionMetric,
    isTopLoved: Boolean,
    isLowDiscovery: Boolean,
    expanded: Boolean,
    onClick: () -> Unit
) {
    val vox = VoxTheme.colors
    val animatedFill by animateFloatAsState(
        targetValue = metric.adoptionFraction,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "adoption_bar_${metric.id}"
    )

    val barColor = when {
        isTopLoved -> SafetyEmerald
        isLowDiscovery && metric.adoptedCount == 0 -> LiveCoral
        isLowDiscovery -> ModAmber
        else -> metric.accentColor
    }

    val badgeLabel = when {
        isTopLoved -> stringResource(R.string.admin_adoption_badge_top)
        isLowDiscovery -> stringResource(R.string.admin_adoption_badge_buried)
        metric.adoptedCount > 0 -> stringResource(R.string.admin_adoption_badge_growing)
        else -> null
    }

    val a11yText = stringResource(
        R.string.admin_adoption_row_a11y,
        metric.title,
        metric.adoptionPercent,
        metric.adoptedCount,
        metric.totalUsersCount
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = vox.subtleCardSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (expanded) barColor.copy(alpha = 0.45f) else vox.cardBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .semantics { contentDescription = a11yText }
            .testTag(metric.testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = metric.icon,
                    contentDescription = null,
                    tint = barColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = metric.title,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (badgeLabel != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = barColor.copy(alpha = 0.13f),
                        border = BorderStroke(0.75.dp, barColor.copy(alpha = 0.34f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (isTopLoved) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = barColor,
                                    modifier = Modifier.size(10.dp)
                                )
                            }
                            Text(
                                text = badgeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = barColor,
                                maxLines = 1
                            )
                        }
                    }
                }

                Text(
                    text = "${metric.adoptionPercent}%",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = if (metric.adoptedCount > 0) barColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = "(${metric.adoptedCount}/${metric.totalUsersCount})",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            // Clean Rounded Progress Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
            ) {
                if (animatedFill > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedFill.coerceAtLeast(0.025f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(barColor)
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Text(
                    text = metric.settingsLocationHint,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 1.dp)
                )
            }
        }
    }
}
