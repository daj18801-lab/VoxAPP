package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppConfig
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxTheme
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val GIVEAWAY_PRESET_HOURS = listOf(1, 2, 6, 12, 24, 48, 72)

private fun formatGiveawayCountdown(untilMillis: Long, nowMs: Long): String {
    val diffMs = (untilMillis - nowMs).coerceAtLeast(0L)
    if (diffMs <= 0L) return "Expired"
    val totalMinutes = ((diffMs + 59_999L) / 60_000L).coerceAtLeast(1L)
    val days = totalMinutes / (24L * 60L)
    val hours = (totalMinutes % (24L * 60L)) / 60L
    val mins = totalMinutes % 60L
    return when {
        days > 0L && hours > 0L -> "${days}d ${hours}h left"
        days > 0L -> "${days}d left"
        hours > 0L && mins > 0L -> "${hours}h ${mins}m left"
        hours > 0L -> "${hours}h left"
        else -> "${mins}m left"
    }
}

private fun formatGiveawayEndTime(untilMillis: Long): String {
    if (untilMillis <= 0L) return ""
    val fmt = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
    return fmt.format(Date(untilMillis))
}

/**
 * Admin control card allowing the Administrator to unlock ALL VIP Pro perks for every user
 * in VOX for a custom number of hours (X hours), with automatic reversion when time expires
 * or immediate manual stop.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GlobalVipProGiveawayAdminCard(
    appConfig: AppConfig,
    onGrantGlobalVipPro: (hours: Int, note: String) -> Unit,
    onEndGlobalVipPro: () -> Unit,
    collapsible: Boolean = false,
    expanded: Boolean = true,
    onToggleExpanded: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var nowMs by remember(appConfig.globalVipProUntilMillis) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(appConfig.globalVipProUntilMillis) {
        if (appConfig.globalVipProUntilMillis > System.currentTimeMillis()) {
            while (true) {
                delay(15_000L)
                val cur = System.currentTimeMillis()
                nowMs = cur
                if (cur >= appConfig.globalVipProUntilMillis) break
            }
        }
    }

    val isActive = appConfig.isGlobalVipProActive(nowMs)
    val remainingText = remember(appConfig.globalVipProUntilMillis, nowMs) {
        formatGiveawayCountdown(appConfig.globalVipProUntilMillis, nowMs)
    }
    val endTimeLabel = remember(appConfig.globalVipProUntilMillis) {
        formatGiveawayEndTime(appConfig.globalVipProUntilMillis)
    }

    var hoursInput by remember(appConfig.globalVipProGrantedHours) {
        mutableStateOf(
            if (appConfig.globalVipProGrantedHours in 1L..8760L) {
                appConfig.globalVipProGrantedHours.toString()
            } else {
                "6"
            }
        )
    }
    var noteDraft by remember(appConfig.globalVipProNote) {
        mutableStateOf(appConfig.globalVipProNote)
    }
    var hoursError by remember { mutableStateOf<String?>(null) }
    var showConfirmEndDialog by remember { mutableStateOf(false) }

    val parsedHours = hoursInput.trim().toIntOrNull()
    val isHoursValid = parsedHours != null && parsedHours in 1..8760

    val contentVisible = if (collapsible) expanded else true

    val vox = VoxTheme.colors
    VoxChatBlockRow(
        backgroundColor = if (isActive) {
            ModAmber.copy(alpha = 0.06f).compositeOver(vox.cardSurface)
        } else {
            vox.cardSurface
        },
        dividerColor = if (isActive) ModAmber.copy(alpha = 0.50f) else vox.cardBorder,
        modifier = modifier.testTag("admin_global_vip_pro_giveaway_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (collapsible) {
                            Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onToggleExpanded)
                                .testTag("admin_global_vip_pro_header")
                        } else {
                            Modifier
                        }
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(ModAmber.copy(alpha = 0.28f), VoiceCyan.copy(alpha = 0.24f))
                            )
                        )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CardGiftcard,
                        contentDescription = "Grant All Perks VIP Pro to Everyone",
                        tint = ModAmber,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Grant All Perks (VIP Pro) to Everyone",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isActive) ModAmber.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isActive) Icons.Rounded.AutoAwesome else Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = if (isActive) ModAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (isActive) "LIVE · $remainingText" else "Inactive",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isActive) ModAmber else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (isActive && endTimeLabel.isNotBlank()) {
                            Text(
                                text = "Ends $endTimeLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (collapsible) {
                    Icon(
                        imageVector = if (contentVisible) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (contentVisible) "Collapse VIP Pro Giveaway" else "Expand VIP Pro Giveaway",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = contentVisible,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Text(
                        text = "Unlock every VIP Pro feature for all VOX users for a set number of hours (unlimited PTT & voice, 500m video, 60s clips, custom app themes, purple VIP username & VIP badge, unlimited stories, 20-member Group DMs, profile viewers). When the timer ends, every user automatically returns to their previous tier.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (isActive) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ModAmber.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "All-Perks VIP Pro Event Active ($remainingText)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ModAmber
                                )
                                val startedBy = appConfig.globalVipProGrantedByName.ifBlank { "Administrator" }
                                Text(
                                    text = "Granted for ${appConfig.globalVipProGrantedHours}h by $startedBy · Ends $endTimeLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (appConfig.globalVipProNote.isNotBlank()) {
                                    Text(
                                        text = "\"${appConfig.globalVipProNote}\"",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Quick Hour Preset Chips
                    Text(
                        text = "Quick Duration (Hours)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        GIVEAWAY_PRESET_HOURS.forEach { preset ->
                            val selected = parsedHours == preset
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) ModAmber else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) ModAmber else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .heightIn(min = 34.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        hoursInput = preset.toString()
                                        hoursError = null
                                    }
                                    .testTag("admin_global_vip_preset_${preset}h")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (preset == 24) "24h (1d)" else if (preset == 48) "48h (2d)" else if (preset == 72) "72h (3d)" else "${preset}h",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (selected) Color(0xFF1A1200) else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = hoursInput,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(4)
                            hoursInput = digits
                            hoursError = null
                        },
                        label = { Text("Custom Hours (1 – 8760)") },
                        placeholder = { Text("e.g., 6 or 24") },
                        suffix = { Text("hours") },
                        singleLine = true,
                        isError = hoursError != null,
                        supportingText = hoursError?.let { err -> { Text(err) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_global_vip_hours_input")
                    )

                    OutlinedTextField(
                        value = noteDraft,
                        onValueChange = { noteDraft = it.take(160) },
                        label = { Text("Optional Giveaway Message") },
                        placeholder = { Text("e.g., Enjoy VIP Pro all weekend on us!") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_global_vip_note_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val hrs = hoursInput.trim().toIntOrNull()
                                if (hrs == null || hrs !in 1..8760) {
                                    hoursError = "Enter a valid number of hours (1 to 8,760)."
                                } else {
                                    hoursError = null
                                    onGrantGlobalVipPro(hrs, noteDraft.trim())
                                }
                            },
                            enabled = isHoursValid,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isActive) SafetyEmerald else ModAmber,
                                contentColor = if (isActive) Color.White else Color(0xFF1A1200)
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("admin_grant_global_vip_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isActive) {
                                    "Reset Timer (${parsedHours ?: 0}h)"
                                } else {
                                    "Grant VIP Pro (${parsedHours ?: 0}h)"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (isActive) {
                            OutlinedButton(
                                onClick = { showConfirmEndDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.2.dp, LiveCoral.copy(alpha = 0.75f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = LiveCoral),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_end_global_vip_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.StopCircle,
                                    contentDescription = "End VIP Pro giveaway early",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "End Now",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showConfirmEndDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmEndDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.StopCircle,
                    contentDescription = null,
                    tint = LiveCoral
                )
            },
            title = { Text("End VIP Pro Giveaway Early?") },
            text = {
                Text(
                    "All users currently using the temporary All-Perks VIP Pro event will immediately return to their previous membership tier (Free, VOX Pro, or VIP Pro)."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmEndDialog = false
                        onEndGlobalVipPro()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LiveCoral,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("admin_confirm_end_global_vip_button")
                ) {
                    Text("End Event Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmEndDialog = false }) {
                    Text("Keep Running")
                }
            }
        )
    }
}

/**
 * Celebratory user-facing banner shown while an Admin "All Perks (VIP Pro)" giveaway event is live,
 * displaying the live countdown and clearly noting that everyone returns to their original tier once time ends.
 */
@Composable
fun GlobalVipProEventBannerCard(
    untilMillis: Long,
    note: String = "",
    isOwnTierAlreadyVipOrStaff: Boolean = false,
    onExplorePerks: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var nowMs by remember(untilMillis) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(untilMillis) {
        if (untilMillis > System.currentTimeMillis()) {
            while (true) {
                delay(15_000L)
                val cur = System.currentTimeMillis()
                nowMs = cur
                if (cur >= untilMillis) break
            }
        }
    }
    if (untilMillis <= nowMs) return

    val remaining = remember(untilMillis, nowMs) { formatGiveawayCountdown(untilMillis, nowMs) }

    val vox = VoxTheme.colors
    val bannerAccentStart = Color(0xFF7B3FF2)
    val bannerAccentEnd = Color(0xFFE84393)
    val cardBg = if (vox.isDark) {
        bannerAccentStart.copy(alpha = 0.18f).compositeOver(vox.cardSurface)
    } else {
        bannerAccentStart.copy(alpha = 0.07f).compositeOver(vox.cardSurface)
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                listOf(
                    bannerAccentStart.copy(alpha = 0.42f),
                    bannerAccentEnd.copy(alpha = 0.42f)
                )
            )
        ),
        shadowElevation = if (vox.isDark) 0.dp else 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (onExplorePerks != null) {
                    Modifier.clickable(onClick = onExplorePerks)
                } else {
                    Modifier
                }
            )
            .testTag("global_vip_pro_event_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            bannerAccentStart.copy(alpha = if (vox.isDark) 0.18f else 0.08f),
                            bannerAccentEnd.copy(alpha = if (vox.isDark) 0.14f else 0.06f)
                        )
                    )
                )
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(bannerAccentStart, bannerAccentEnd)
                        )
                    )
            ) {
                Icon(
                    imageVector = Icons.Rounded.CardGiftcard,
                    contentDescription = "VIP Pro All-Perks Giveaway",
                    tint = Color.White,
                    modifier = Modifier.size(17.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "VIP Pro All-Perks Event",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = bannerAccentStart.copy(alpha = if (vox.isDark) 0.32f else 0.14f),
                        border = BorderStroke(0.8.dp, bannerAccentEnd.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = remaining,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp
                            ),
                            color = if (vox.isDark) Color(0xFFF5D0FE) else bannerAccentStart,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                val subtitle = when {
                    note.isNotBlank() -> note
                    isOwnTierAlreadyVipOrStaff -> "All VOX users have VIP Pro perks unlocked for this event."
                    else -> "All VIP Pro perks unlocked! Tap to explore perks."
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
