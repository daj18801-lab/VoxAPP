package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DirectMessage
import com.example.data.DirectThread
import com.example.data.DmBannerColor
import com.example.data.StaffTier
import com.example.media.DmPhotoActionsHelper
import com.example.media.PttChirpSoundEngine
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.VoxTheme

private fun parseAccentHex(hex: String, fallback: Color = SnapBlue): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)

/**
 * Static 24-Hour Urgent Broadcast Banner displayed near the top of a DM when active.
 * Formatted as:
 * Date: <date>  <time>
 * <Username>: <message>
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DmScrollingBannerBar(
    thread: DirectThread,
    isBannerAuthor: Boolean = false,
    onTapEdit: () -> Unit,
    onLongPressAuthor: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val fallbackAccent = MaterialTheme.colorScheme.primary
    val accent = remember(thread.bannerColorHex, fallbackAccent) {
        parseAccentHex(thread.bannerColorHex, fallbackAccent)
    }
    val remaining = thread.bannerRemainingLabel()
    val author = thread.bannerAuthorName.ifBlank { "Member" }
    val dateTimeLine = remember(thread.bannerCreatedAtMillis, thread.bannerExpiresAtMillis) {
        thread.bannerDateTimeLine()
    }

    val context = LocalContext.current
    val vox = VoxTheme.colors
    val popup = VoxTheme.popupStyle
    Surface(
        shape = popup.bannerShape,
        color = accent.copy(alpha = 0.16f).compositeOver(popup.surfaceColor(vox)),
        border = popup.borderStroke(vox, accent = accent),
        shadowElevation = (popup.shadowElevation / 2).coerceAtLeast(1.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = popup.bannerHorizontalPadding,
                vertical = if (popup.isCompact) 3.dp else 4.dp
            )
            .combinedClickable(
                onClick = onTapEdit,
                onLongClick = if (isBannerAuthor) onLongPressAuthor else null
            )
            .testTag("dm_scrolling_banner_bar")
    ) {
        VoxLayoutAccentFrame(accentColor = accent) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accent,
                        modifier = Modifier.size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = "Urgent DM broadcast banner",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    Text(
                        text = dateTimeLine,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.2.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dm_banner_datetime_text")
                    )

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accent.copy(alpha = 0.25f)
                    ) {
                        Text(
                            text = remaining,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                val bannerTextColor = MaterialTheme.colorScheme.onSurface
                val bannerLinkColor = MaterialTheme.colorScheme.primary
                val bannerAnnotated = remember(author, thread.bannerText, accent, bannerTextColor, bannerLinkColor, context) {
                    val prefix = "$author: "
                    val detectedUrls = UrlLinkHelper.detectUrls(thread.bannerText)
                    val linkStyles = TextLinkStyles(
                        style = SpanStyle(
                            color = bannerLinkColor,
                            fontWeight = FontWeight.Bold,
                            textDecoration = TextDecoration.Underline
                        ),
                        pressedStyle = SpanStyle(
                            color = bannerLinkColor,
                            fontWeight = FontWeight.ExtraBold,
                            textDecoration = TextDecoration.Underline,
                            background = bannerLinkColor.copy(alpha = 0.16f)
                        )
                    )
                    buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                fontWeight = FontWeight.ExtraBold,
                                color = accent
                            )
                        ) {
                            append(prefix)
                        }
                        withStyle(
                            SpanStyle(
                                fontWeight = FontWeight.SemiBold,
                                color = bannerTextColor
                            )
                        ) {
                            append(thread.bannerText)
                        }
                        detectedUrls.forEachIndexed { idx, detected ->
                            addLink(
                                clickable = LinkAnnotation.Clickable(
                                    tag = "banner_url_$idx",
                                    styles = linkStyles,
                                    linkInteractionListener = {
                                        UrlLinkHelper.openUrlInBrowser(context, detected.launchUrl)
                                    }
                                ),
                                start = prefix.length + detected.start,
                                end = prefix.length + detected.end
                            )
                        }
                    }
                }
                Text(
                    text = bannerAnnotated,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 19.sp),
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dm_scrolling_banner_text")
                )
            }
        }
    }
}

/**
 * Creator long-press action menu for an active DM Scrolling Banner: Edit, Delete, or Close.
 */
@Composable
fun DmBannerAuthorOptionsDialog(
    bannerText: String,
    remainingLabel: String,
    isBusy: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCloseBanner: () -> Unit,
    onDismiss: () -> Unit
) {
    VoxCompactDialog(
        onDismissRequest = onDismiss,
        maxWidth = 336.dp,
        accentBorderColor = MaterialTheme.colorScheme.primary,
        modifier = Modifier.testTag("dm_banner_author_options_dialog")
    ) {
        VoxCompactDialogHeader(
            title = "Manage Banner",
            subtitle = remainingLabel,
            icon = Icons.Rounded.Campaign,
            accentColor = MaterialTheme.colorScheme.primary,
            onDismiss = onDismiss
        )
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "\"$bannerText\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }

            Button(
                onClick = onEdit,
                enabled = !isBusy,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 36.dp)
                    .testTag("dm_banner_option_edit")
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Edit Banner", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }

            OutlinedButton(
                onClick = onCloseBanner,
                enabled = !isBusy,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 36.dp)
                    .testTag("dm_banner_option_close")
            ) {
                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Close Banner", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
            }

            Button(
                onClick = onDelete,
                enabled = !isBusy,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LiveCoral,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 36.dp)
                    .testTag("dm_banner_option_delete")
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Delete Banner", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }
        }
        VoxCompactDialogFooter(
            dismissLabel = "Cancel",
            onDismiss = onDismiss
        )
    }
}

/**
 * Dialog for purchasing/replacing a 24-Hour Scrolling Banner in a DM (1 point),
 * or editing an active banner you created for free.
 */
@Composable
fun PurchaseDmBannerDialog(
    pointsBalance: Long,
    isSending: Boolean,
    existingBannerText: String,
    existingBannerColorHex: String = "",
    isEditMode: Boolean = false,
    isStaffFreePerks: Boolean = false,
    isGroup: Boolean = false,
    onBuyBanner: (text: String, colorHex: String) -> Unit,
    onGoBuyPoints: () -> Unit,
    onDismiss: () -> Unit
) {
    var bannerDraft by remember(existingBannerText, isEditMode) { mutableStateOf(existingBannerText) }
    var selectedColor by remember(existingBannerColorHex, isEditMode) {
        mutableStateOf(
            DmBannerColor.entries.firstOrNull { it.hex.equals(existingBannerColorHex, ignoreCase = true) }
                ?: DmBannerColor.ELECTRIC_CYAN
        )
    }
    val hasEnoughPoints = isEditMode || isStaffFreePerks || pointsBalance >= 1L
    val chatTargetLabel = if (isGroup) "this Group DM" else "this chat"

    val bannerAccent = parseAccentHex(selectedColor.hex, SnapBlue)
    VoxCompactDialog(
        onDismissRequest = onDismiss,
        maxWidth = 356.dp,
        accentBorderColor = bannerAccent
    ) {
        VoxCompactDialogHeader(
            title = when {
                isEditMode -> "Edit Urgent Banner"
                isGroup -> "24h Urgent Group Banner"
                else -> "24h Urgent Banner"
            },
            subtitle = when {
                isEditMode -> "Free edit · re-alerts chat members"
                isStaffFreePerks -> "FREE Staff Perk · 0 pts"
                else -> "1 point · Balance: $pointsBalance pts"
            },
            icon = Icons.Rounded.Campaign,
            accentColor = bannerAccent,
            onDismiss = onDismiss
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 380.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = when {
                    isEditMode -> "Update your urgent broadcast banner in $chatTargetLabel and re-alert recipients."
                    else -> "Pin a static urgent banner at the top of $chatTargetLabel for 24 hours and send a phone, lockscreen, and popup alert to everyone in $chatTargetLabel."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = bannerDraft,
                onValueChange = { bannerDraft = it.take(140) },
                label = { Text("Banner Message", style = MaterialTheme.typography.labelMedium) },
                placeholder = { Text("e.g., Party tonight at 9PM!", style = MaterialTheme.typography.bodySmall) },
                supportingText = { Text("${bannerDraft.length}/140", style = MaterialTheme.typography.labelSmall) },
                textStyle = MaterialTheme.typography.bodySmall,
                maxLines = 3,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dm_banner_message_input")
            )

            Text(
                text = "BANNER COLOR",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DmBannerColor.entries.forEach { option ->
                    val swatchColor = parseAccentHex(option.hex, SnapBlue)
                    val isSelected = selectedColor == option
                    Box(
                        modifier = Modifier
                            .size(if (isSelected) 32.dp else 27.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.6f),
                                shape = CircleShape
                            )
                            .clickable { selectedColor = option }
                            .testTag("dm_banner_color_${option.name.lowercase()}")
                    )
                }
            }

            if (!hasEnoughPoints) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ModAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Need 1 point to launch.",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                onDismiss()
                                onGoBuyPoints()
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .heightIn(min = 30.dp)
                                .testTag("dm_banner_buy_points_button")
                        ) {
                            Text("Buy Points", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }

        VoxCompactDialogFooter(
            dismissLabel = "Cancel",
            onDismiss = onDismiss,
            confirmLabel = when {
                isEditMode -> "Save & Alert"
                isStaffFreePerks -> "Broadcast (FREE)"
                else -> "Broadcast (1 pt)"
            },
            confirmEnabled = hasEnoughPoints && bannerDraft.trim().isNotEmpty() && !isSending,
            confirmContainerColor = bannerAccent,
            confirmContentColor = Color.White,
            confirmTestTag = "confirm_dm_banner_button",
            onConfirm = {
                if (hasEnoughPoints && bannerDraft.trim().isNotEmpty()) {
                    onBuyBanner(bannerDraft.trim(), selectedColor.hex)
                }
            }
        )
    }
}

/**
 * Dialog for sending an Emergency / Priority "Break-In" Chirp (1–2 pts) to an opted-in friend,
 * plus toggling your own opt-in for this DM.
 */
@Composable
fun PriorityBreakInChirpDialog(
    recipientName: String,
    recipientOptedIn: Boolean,
    myThreadOptIn: Boolean,
    myGlobalOptIn: Boolean = false,
    pointsBalance: Long,
    isSending: Boolean,
    isStaffFreePerks: Boolean = false,
    quotaStatus: com.example.security.PriorityChirpQuotaStatus? = null,
    onToggleMyThreadOptIn: (Boolean) -> Unit,
    onSendPriorityChirp: (message: String, pointsCost: Int) -> Unit,
    onGoBuyPoints: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCost by remember { mutableIntStateOf(1) }
    var alertDraft by remember { mutableStateOf("") }
    val hasEnoughPoints = isStaffFreePerks || pointsBalance >= selectedCost.toLong()

    VoxCompactDialog(
        onDismissRequest = onDismiss,
        maxWidth = 358.dp,
        accentBorderColor = if (selectedCost >= 2) LiveCoral else ModAmber
    ) {
        VoxCompactDialogHeader(
            title = "Priority Break-In Chirp",
            subtitle = "To $recipientName · Two-tone inbox alert",
            icon = Icons.Rounded.NotificationsActive,
            accentColor = LiveCoral,
            onDismiss = onDismiss
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (recipientOptedIn) LiveCoral.copy(alpha = 0.10f) else ModAmber.copy(alpha = 0.13f),
                border = BorderStroke(
                    1.dp,
                    if (recipientOptedIn) LiveCoral.copy(alpha = 0.36f) else ModAmber.copy(alpha = 0.42f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (recipientOptedIn) {
                        "$recipientName has opted in to Priority Break-In Chirps."
                    } else {
                        "$recipientName hasn't opted in yet. Ask them to enable Priority Chirps in this chat or Profile Settings."
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }

            if (quotaStatus != null) {
                val isCooldown = quotaStatus.cooldownRemainingMs > 0L
                val isAtLimit = quotaStatus.remainingInHour == 0
                val bannerAccent = when {
                    isCooldown -> LiveCoral
                    isAtLimit -> ModAmber
                    else -> MaterialTheme.colorScheme.primary
                }
                val quotaText = when {
                    isCooldown ->
                        "Cooldown active (${com.example.security.PriorityChirpRateLimiter.formatDurationShort(quotaStatus.cooldownRemainingMs)}) · Continuing will trigger a 15-min suspension."
                    isAtLimit ->
                        "Limit reached (${quotaStatus.sentInLastHour}/${quotaStatus.maxPerHour} per hour) · Next in ${com.example.security.PriorityChirpRateLimiter.formatDurationShort(quotaStatus.nextSlotInMs)}. Rapid retries trigger cooldown & warning."
                    else ->
                        "Limit: ${quotaStatus.remainingInHour} of ${quotaStatus.maxPerHour} Priority Chirps left this hour"
                }
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = bannerAccent.copy(alpha = if (isCooldown || isAtLimit) 0.14f else 0.08f),
                    border = BorderStroke(1.dp, bannerAccent.copy(alpha = 0.36f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("priority_chirp_quota_banner")
                ) {
                    Text(
                        text = quotaText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = if (isCooldown || isAtLimit) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isCooldown) LiveCoral else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Compact tier selector: 1 pt vs 2 pts
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                val tier1Selected = selectedCost == 1
                Surface(
                    onClick = { selectedCost = 1 },
                    shape = RoundedCornerShape(9.dp),
                    color = if (tier1Selected) ModAmber else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (tier1Selected) ModAmber else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 32.dp)
                        .testTag("priority_chirp_tier_1pt")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                        Text(
                            text = "Priority · 1 pt",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (tier1Selected) Color(0xFF1F1600) else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                val tier2Selected = selectedCost == 2
                Surface(
                    onClick = { selectedCost = 2 },
                    shape = RoundedCornerShape(9.dp),
                    color = if (tier2Selected) LiveCoral else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (tier2Selected) LiveCoral else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 32.dp)
                        .testTag("priority_chirp_tier_2pt")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                        Text(
                            text = "Urgent · 2 pts",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (tier2Selected) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    PttChirpSoundEngine.playPriorityBreakInChirp(urgent = selectedCost >= 2)
                },
                shape = RoundedCornerShape(9.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 34.dp)
                    .testTag("preview_priority_chirp_tone_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (selectedCost >= 2) "Preview Urgent Tone" else "Preview Priority Chirp",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }

            OutlinedTextField(
                value = alertDraft,
                onValueChange = { alertDraft = it.take(160) },
                label = { Text("Break-In Message", style = MaterialTheme.typography.labelMedium) },
                placeholder = { Text("e.g., Need you on PTT ASAP!", style = MaterialTheme.typography.bodySmall) },
                textStyle = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("priority_chirp_message_input")
            )

            if (!hasEnoughPoints) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ModAmber.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Balance: $pointsBalance pts (need $selectedCost)",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                onDismiss()
                                onGoBuyPoints()
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.heightIn(min = 28.dp)
                        ) {
                            Text("Buy Points", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Allow $recipientName to break in",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = if (myGlobalOptIn) {
                            "Global opt-in is also ON in Profile Settings"
                        } else {
                            "Receive Priority Chirps in this chat"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = myThreadOptIn,
                    onCheckedChange = onToggleMyThreadOptIn,
                    modifier = Modifier.testTag("dm_priority_chirp_opt_in_switch")
                )
            }
        }

        VoxCompactDialogFooter(
            dismissLabel = "Close",
            onDismiss = onDismiss,
            confirmLabel = if (isStaffFreePerks) {
                "Send (FREE)"
            } else {
                "Send ($selectedCost pt${if (selectedCost == 1) "" else "s"})"
            },
            confirmEnabled = recipientOptedIn && hasEnoughPoints && !isSending,
            confirmContainerColor = if (selectedCost >= 2) LiveCoral else ModAmber,
            confirmContentColor = if (selectedCost >= 2) Color.White else Color(0xFF1F1600),
            confirmTestTag = "confirm_send_priority_chirp_button",
            onConfirm = {
                if (recipientOptedIn && hasEnoughPoints) {
                    onSendPriorityChirp(alertDraft.trim(), selectedCost)
                }
            }
        )
    }
}

/**
 * High-contrast Priority Break-In Chirp card pinned at the very top of ChatsHomeScreen.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PriorityChirpPinnedInboxCard(
    thread: DirectThread,
    onOpenThread: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    senderTier: StaffTier = StaffTier.USER,
    senderUserId: String? = null,
    isActiveVoiceOrPtt: Boolean = false,
    activeVoiceOrPttLabel: String? = null,
    typingLabel: String? = null,
    isPinned: Boolean = false,
    onTogglePin: (() -> Unit)? = null,
    onQuickReply: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isUrgent = thread.lastPriorityChirpPoints >= 2
    val accent = if (isUrgent) LiveCoral else ModAmber

    val baseSurface = MaterialTheme.colorScheme.surface
    val cardColor = (if (isActiveVoiceOrPtt) SafetyEmerald.copy(alpha = 0.12f) else accent.copy(alpha = 0.14f))
        .let { androidx.compose.ui.graphics.Color(
            red = it.red * it.alpha + baseSurface.red * (1f - it.alpha),
            green = it.green * it.alpha + baseSurface.green * (1f - it.alpha),
            blue = it.blue * it.alpha + baseSurface.blue * (1f - it.alpha),
            alpha = 1f
        ) }

    Surface(
        shape = RectangleShape,
        color = cardColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onOpenThread,
                onLongClick = onLongClick
            )
            .testTag("priority_chirp_inbox_card_${thread.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            if (isActiveVoiceOrPtt) SafetyEmerald.copy(alpha = 0.18f) else accent.copy(alpha = 0.22f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = "Priority Break-In Chirp",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isUrgent) "URGENT BREAK-IN CHIRP" else "PRIORITY CHIRP",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = accent
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = accent.copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = "${thread.lastPriorityChirpPoints.coerceIn(1, 2)} PT",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = accent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (isActiveVoiceOrPtt &&
                            !activeVoiceOrPttLabel.isNullOrBlank() &&
                            !activeVoiceOrPttLabel.equals("PTT", ignoreCase = true)
                        ) {
                            Text(
                                text = "· $activeVoiceOrPttLabel",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = SafetyEmerald,
                                maxLines = 1
                            )
                        }
                    }
                    val resolvedSenderTier = resolveEffectiveStaffTier(
                        tier = senderTier,
                        userId = senderUserId
                    )
                    val senderDisplayName = formatStaffPrefixedUsername(
                        name = thread.lastPriorityChirpSenderName.ifBlank { "Close Friend" },
                        tier = resolvedSenderTier,
                        userId = senderUserId
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = senderDisplayName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (!senderUserId.isNullOrBlank()) {
                                usernameColor(resolvedSenderTier, userId = senderUserId)
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        StaffTierBadge(tier = resolvedSenderTier, userId = senderUserId)
                    }
                    if (!typingLabel.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = SafetyEmerald,
                            modifier = Modifier.testTag("priority_thread_typing_preview_${thread.id}")
                        ) {
                            Text(
                                text = typingLabel,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    } else {
                        Text(
                            text = thread.lastPriorityChirpMessage.ifBlank { "Tap to jump in!" },
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (onTogglePin != null) {
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("priority_chirp_pin_${thread.id}")
                    ) {
                        Icon(
                            imageVector = if (isPinned) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = if (isPinned) "Unpin chat" else "Pin chat",
                            tint = if (isPinned) ModAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accent
                ) {
                    Text(
                        text = "OPEN",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
            if (onQuickReply != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("Got it 👍", "On my way!", "Give me 2 min").forEachIndexed { idx, quickText ->
                        Surface(
                            onClick = { onQuickReply(quickText) },
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                            modifier = Modifier.testTag("priority_chirp_quick_reply_${thread.id}_$idx")
                        ) {
                            Text(
                                text = quickText,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(
            thickness = 1.25.dp,
            color = if (isActiveVoiceOrPtt) SafetyEmerald.copy(alpha = 0.75f) else accent.copy(alpha = 0.6f)
        )
        }
    }
}

/**
 * Distinct two-tone radio alert bubble rendered inside DirectChatScreen for PRIORITY_CHIRP messages.
 */
@Composable
fun PriorityChirpMessageCard(
    message: DirectMessage,
    currentUserId: String = "",
    onToggleReaction: ((String) -> Unit)? = null,
    onQuickReply: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val myReaction = if (currentUserId.isNotBlank()) message.myReaction(currentUserId) else null
    val grouped = message.groupedReactions()
    val chirpQuickEmojis = listOf("❤️", "👍", "🔥", "🫡")

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = LiveCoral.copy(alpha = 0.14f),
        border = BorderStroke(1.5.dp, LiveCoral.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("priority_chirp_message_${message.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(LiveCoral),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Radio,
                        contentDescription = "Priority Chirp Alert",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PRIORITY BREAK-IN CHIRP · ${message.senderName}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = LiveCoral
                    )
                    LinkifiedText(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            ChatLinkActionChips(
                text = message.text,
                messageId = message.id,
                isOutgoing = false,
                contentColor = MaterialTheme.colorScheme.onSurface
            )

            if (onToggleReaction != null || onQuickReply != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onToggleReaction != null) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            chirpQuickEmojis.forEachIndexed { idx, emoji ->
                                val count = grouped.firstOrNull { it.first == emoji }?.second ?: 0
                                val selected = myReaction == emoji
                                Surface(
                                    onClick = { onToggleReaction(emoji) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) LiveCoral.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) LiveCoral else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.testTag("chirp_quick_react_${message.id}_$idx")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(text = emoji, style = MaterialTheme.typography.labelMedium)
                                        if (count > 0) {
                                            Text(
                                                text = count.toString(),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (selected) LiveCoral else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (onQuickReply != null) {
                        Surface(
                            onClick = onQuickReply,
                            shape = RoundedCornerShape(999.dp),
                            color = LiveCoral,
                            modifier = Modifier.testTag("chirp_quick_reply_${message.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Reply,
                                    contentDescription = "Reply to chirp",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Reply",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White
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
 * High-visibility urgent alert card rendered inside Group DM chat history when a VIP Pro
 * Group DM Admin sends an Urgent Alert, with one-tap Acknowledge confirmation and
 * expandable member acknowledgment list.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroupUrgentAlertMessageCard(
    message: DirectMessage,
    currentUserId: String = "",
    participantNamesById: Map<String, String> = emptyMap(),
    totalRecipientCount: Int = 0,
    onAcknowledge: (() -> Unit)? = null,
    onOpenPhoto: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    val urgentOrange = Color(0xFFFF6D00)
    val urgentGradient = remember { Brush.horizontalGradient(listOf(LiveCoral, urgentOrange)) }
    val cardBackground = remember(vox.cardSurface, vox.isDark) {
        LiveCoral.copy(alpha = if (vox.isDark) 0.20f else 0.10f).compositeOver(vox.cardSurface)
    }

    val lines = message.text.split("\n", limit = 2)
    val hasLegacyTitleBodySplit = message.messageType == DirectMessage.TYPE_GROUP_URGENT_ALERT &&
        lines.size > 1 && lines.first().isNotBlank()
    val alertTitle = if (hasLegacyTitleBodySplit) lines.first().trim() else ""
    val alertBody = if (hasLegacyTitleBodySplit) lines[1].trim() else message.text.trim()

    val acknowledgedIds = remember(message.acknowledgedBy) {
        message.acknowledgedBy.filter { it.isNotBlank() }.distinct()
    }
    val ackCount = acknowledgedIds.size
    val hasAcknowledged = currentUserId.isNotBlank() && message.isAcknowledgedBy(currentUserId)
    val canAcknowledge = currentUserId.isNotBlank() &&
        message.senderId != currentUserId &&
        onAcknowledge != null
    val effectiveTotal = totalRecipientCount.coerceAtLeast(ackCount)
    var showAckNames by remember(message.id) { mutableStateOf(false) }

    val acknowledgedNames = remember(acknowledgedIds, participantNamesById, currentUserId) {
        acknowledgedIds.map { uid ->
            when {
                uid == currentUserId -> "You"
                !participantNamesById[uid].isNullOrBlank() -> participantNamesById[uid]!!
                else -> "Member"
            }
        }
    }

    val attachedBitmap = remember(message.id, message.imageBase64) {
        if (message.imageBase64.isNotBlank() && !message.isQuickVideo()) {
            DmPhotoActionsHelper.decodeBase64PhotoBitmap(message.imageBase64)?.asImageBitmap()
        } else {
            null
        }
    }

    val timeLabel = remember(message.createdAt) { formatTimestampShort(message.createdAt) }
    val senderLabel = message.senderName.ifBlank { "Group Admin" }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardBackground,
        border = BorderStroke(1.5.dp, LiveCoral.copy(alpha = 0.85f)),
        shadowElevation = if (vox.isDark) 0.dp else 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag("group_urgent_alert_message_${message.id}")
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
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(urgentGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = stringResource(R.string.urgent_alert_badge_title),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = LiveCoral
                        ) {
                            Text(
                                text = stringResource(R.string.urgent_alert_badge_title),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        if (timeLabel.isNotBlank()) {
                            Text(
                                text = timeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                    Text(
                        text = senderLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = LiveCoral,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (alertTitle.isNotBlank()) {
                Text(
                    text = alertTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (alertBody.isNotBlank()) {
                LinkifiedText(
                    text = alertBody,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 20.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                ChatLinkActionChips(
                    text = alertBody,
                    messageId = message.id,
                    isOutgoing = false,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            }

            if (attachedBitmap != null) {
                Image(
                    bitmap = attachedBitmap,
                    contentDescription = "Urgent alert attachment",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = onOpenPhoto != null) {
                            onOpenPhoto?.invoke(message.imageBase64)
                        }
                        .testTag("urgent_alert_photo_${message.id}")
                )
            }

            HorizontalDivider(color = LiveCoral.copy(alpha = 0.22f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val ackSummaryText = if (effectiveTotal > 0) {
                    "Acknowledged $ackCount / $effectiveTotal"
                } else {
                    "$ackCount acknowledged"
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(enabled = ackCount > 0) { showAckNames = !showAckNames }
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                        .testTag("urgent_alert_ack_summary_${message.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = if (ackCount > 0) SafetyEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = ackSummaryText,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (ackCount > 0) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1
                    )
                    if (ackCount > 0) {
                        Icon(
                            imageVector = if (showAckNames) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (showAckNames) "Hide acknowledged members" else "Show acknowledged members",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (canAcknowledge) {
                    if (hasAcknowledged) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = SafetyEmerald.copy(alpha = if (vox.isDark) 0.22f else 0.14f),
                            border = BorderStroke(1.dp, SafetyEmerald.copy(alpha = 0.55f)),
                            modifier = Modifier.testTag("acknowledged_urgent_badge_${message.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = stringResource(R.string.urgent_alert_acknowledged_badge),
                                    tint = SafetyEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.urgent_alert_acknowledged_badge),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = SafetyEmerald
                                )
                            }
                        }
                    } else {
                        Button(
                            onClick = { onAcknowledge?.invoke() },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LiveCoral,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("acknowledge_urgent_message_${message.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.urgent_alert_acknowledge_button),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = showAckNames && acknowledgedNames.isNotEmpty(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    acknowledgedNames.forEach { memberName ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = vox.cardSurface,
                            border = BorderStroke(1.dp, SafetyEmerald.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "✓ $memberName",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Dialog for a Group DM Administrator (or VOX Staff) to broadcast an Urgent Group Alert
 * with high-priority phone notifications (sound + vibration) to every member in the Group DM.
 */
@Composable
fun SendGroupUrgentAlertDialog(
    groupTitle: String,
    recipientCount: Int,
    isSending: Boolean,
    onSendAlert: (title: String, message: String) -> Unit,
    onDismiss: () -> Unit
) {
    var titleDraft by remember { mutableStateOf("Urgent Group Alert") }
    var messageDraft by remember { mutableStateOf("") }

    VoxCompactDialog(
        onDismissRequest = { if (!isSending) onDismiss() },
        maxWidth = 354.dp,
        accentBorderColor = LiveCoral
    ) {
        VoxCompactDialogHeader(
            title = "Urgent Group Alert",
            subtitle = "$groupTitle · $recipientCount member${if (recipientCount == 1) "" else "s"}",
            icon = Icons.Rounded.NotificationsActive,
            accentColor = LiveCoral,
            onDismiss = if (!isSending) onDismiss else null
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text(
                text = "Sends a high-priority phone notification with sound & vibration and pins an alert banner in the chat.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = titleDraft,
                onValueChange = { titleDraft = it.take(80) },
                label = { Text("Alert Title", style = MaterialTheme.typography.labelMedium) },
                placeholder = { Text("Urgent Group Alert", style = MaterialTheme.typography.bodySmall) },
                textStyle = MaterialTheme.typography.bodySmall,
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("group_urgent_alert_title_input")
            )

            OutlinedTextField(
                value = messageDraft,
                onValueChange = { messageDraft = it.take(300) },
                label = { Text("Urgent Message", style = MaterialTheme.typography.labelMedium) },
                placeholder = { Text("e.g., Everyone jump on PTT right now!", style = MaterialTheme.typography.bodySmall) },
                supportingText = { Text("${messageDraft.length}/300", style = MaterialTheme.typography.labelSmall) },
                textStyle = MaterialTheme.typography.bodySmall,
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("group_urgent_alert_message_input")
            )
        }

        VoxCompactDialogFooter(
            dismissLabel = "Cancel",
            dismissTestTag = "cancel_send_group_urgent_alert_button",
            onDismiss = { if (!isSending) onDismiss() },
            confirmLabel = if (isSending) "Sending…" else "Send Alert",
            confirmEnabled = !isSending && messageDraft.trim().isNotEmpty(),
            confirmContainerColor = LiveCoral,
            confirmContentColor = Color.White,
            confirmTestTag = "confirm_send_group_urgent_alert_button",
            onConfirm = {
                val cleanMsg = messageDraft.trim()
                if (cleanMsg.isNotEmpty()) {
                    onSendAlert(titleDraft.trim().ifBlank { "Urgent Group Alert" }, cleanMsg)
                }
            }
        )
    }
}
