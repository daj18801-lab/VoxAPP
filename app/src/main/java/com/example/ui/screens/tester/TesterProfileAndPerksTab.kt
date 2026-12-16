package com.example.ui.screens.tester

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.auth.TesterTier
import com.example.data.PttChirpStyle
import com.example.data.PttThemeStyle
import com.example.data.VipProNameColorPalette
import com.example.media.PttChirpSoundEngine
import com.example.notifications.LockScreenLayoutOption
import com.example.ui.components.parseHexColor
import com.example.ui.theme.AppLayoutOption
import com.example.ui.theme.AppThemeOption
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.readableOnCurrentTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TesterProfileAndPerksTab(
    sandbox: TesterSandboxState,
    onSelectTier: (TesterTier) -> Unit,
    onRequestLogOff: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    var bioDraft by remember(sandbox.sessionId, sandbox.bio) { mutableStateOf(sandbox.bio) }
    val activeNameColor = if (sandbox.effectiveNameColorHex.isNotBlank()) {
        parseHexColor(sandbox.effectiveNameColorHex).readableOnCurrentTheme()
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Tester Profile & Live Tier Switcher Card
        item(key = "tester_profile_switcher_card") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.2.dp,
                    when (sandbox.tier) {
                        TesterTier.VIP_PRO -> ModAmber.copy(alpha = 0.7f)
                        TesterTier.VOX_PRO -> VoiceCyan.copy(alpha = 0.65f)
                        TesterTier.FREE -> MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(
                                    when (sandbox.tier) {
                                        TesterTier.VIP_PRO -> ModAmber.copy(alpha = 0.2f)
                                        TesterTier.VOX_PRO -> VoiceCyan.copy(alpha = 0.2f)
                                        TesterTier.FREE -> MaterialTheme.colorScheme.primaryContainer
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = sandbox.username.take(1).uppercase().ifBlank { "T" },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = when (sandbox.tier) {
                                    TesterTier.VIP_PRO -> ModAmber
                                    TesterTier.VOX_PRO -> VoiceCyan
                                    TesterTier.FREE -> MaterialTheme.colorScheme.onPrimaryContainer
                                }
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = sandbox.username,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = activeNameColor
                                )
                                if (sandbox.tier == TesterTier.VIP_PRO) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = "VIP Pro badge",
                                        tint = ModAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${sandbox.tier.label} · ${sandbox.tier.proTier.priceLabel} (Tester Sandbox)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = "Switch Membership Tier Instantly:",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TesterTier.entries.forEach { tier ->
                            val selected = sandbox.tier == tier
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectTier(tier) },
                                label = {
                                    Text(
                                        text = tier.shortLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = when (tier) {
                                        TesterTier.VIP_PRO -> ModAmber.copy(alpha = 0.24f)
                                        TesterTier.VOX_PRO -> VoiceCyan.copy(alpha = 0.22f)
                                        TesterTier.FREE -> MaterialTheme.colorScheme.primaryContainer
                                    },
                                    selectedLabelColor = when (tier) {
                                        TesterTier.VIP_PRO -> ModAmber
                                        TesterTier.VOX_PRO -> VoiceCyan
                                        TesterTier.FREE -> MaterialTheme.colorScheme.onPrimaryContainer
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tester_profile_tier_${tier.id.lowercase()}")
                            )
                        }
                    }
                    Text(
                        text = sandbox.tier.tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Live tier limits summary
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TierSpecRow("PTT Clip Duration", "${sandbox.pttMaxSeconds} seconds")
                        TierSpecRow(
                            "Voice Notes",
                            "${sandbox.voiceNoteMaxSeconds}s max · ${sandbox.activeProTier.voiceNoteMonthlyLimit?.let { "$it/mo" } ?: "Unlimited"}"
                        )
                        TierSpecRow("Always-PTT DM Slots", "${sandbox.activeProTier.maxAlwaysPttDms} pinned chat(s)")
                        TierSpecRow("Group DM Max Members", "${sandbox.activeProTier.maxGroupDmMembers} members")
                        TierSpecRow("Private Room Capacity", "${sandbox.activeProTier.maxPrivateRoomUsers} users")
                        TierSpecRow("Daily Reels Limit", "${sandbox.dailyReelLimit} Reels/day")
                        TierSpecRow("Stories", if (sandbox.activeProTier.hasUnlimitedStories) "Unlimited" else "Up to 2 active")
                        TierSpecRow("Custom App Themes", if (sandbox.activeProTier.hasCustomAppThemes) "Unlocked (11 themes)" else "Locked (VOX Pro+)")
                        TierSpecRow("App & Lockscreen Layouts", if (sandbox.tier == TesterTier.VIP_PRO) "Unlocked (VIP Pro)" else "Locked (VIP Pro)")
                        TierSpecRow("VIP Name Color & HD Media", if (sandbox.tier == TesterTier.VIP_PRO) "Unlocked (VIP Pro)" else "Locked (VIP Pro)")
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    OutlinedTextField(
                        value = bioDraft,
                        onValueChange = { bioDraft = it.take(160) },
                        label = { Text("Sandbox Profile Bio") },
                        singleLine = false,
                        maxLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            TesterSandboxStore.updateBio(bioDraft)
                            onShowMessage("Updated sandbox bio")
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Save Sandbox Bio")
                    }
                }
            }
        }

        // 2. App Themes Tester (VOX Pro+)
        item(key = "tester_themes_card") {
            val themesUnlocked = sandbox.activeProTier.hasCustomAppThemes
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = if (themesUnlocked) Icons.Rounded.Palette else Icons.Rounded.Lock,
                            contentDescription = "App Themes",
                            tint = if (themesUnlocked) VoiceCyan else ModAmber
                        )
                        Column {
                            Text("Custom App Themes", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(
                                text = if (themesUnlocked) "All 11 VOX themes unlocked! Tap any theme to apply live."
                                else "Free includes Classic Light & Midnight Dark. Toggle to VOX Pro or VIP Pro to test all custom themes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppThemeOption.entries.forEach { theme ->
                            val locked = theme.isProOnly && !themesUnlocked
                            val selected = sandbox.effectiveTheme == theme
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    TesterSandboxStore.selectTheme(theme)
                                        .onSuccess { onShowMessage("Applied ${theme.label} theme") }
                                        .onFailure { err -> onShowMessage(err.message ?: "Requires VOX Pro+") }
                                },
                                label = {
                                    Text(if (locked) "${theme.label} (Pro)" else theme.label)
                                },
                                leadingIcon = if (locked) {
                                    { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                } else if (selected) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                } else null,
                                modifier = Modifier
                                    .alpha(if (locked) 0.65f else 1f)
                                    .testTag("tester_theme_${theme.id}")
                            )
                        }
                    }
                }
            }
        }

        // 3. App Navigation Layouts Tester (VIP Pro)
        item(key = "tester_layouts_card") {
            val layoutsUnlocked = sandbox.tier == TesterTier.VIP_PRO
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = if (layoutsUnlocked) Icons.Rounded.Dashboard else Icons.Rounded.Lock,
                            contentDescription = "App Layouts",
                            tint = if (layoutsUnlocked) ModAmber else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column {
                            Text("App Navigation Layouts", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(
                                text = if (layoutsUnlocked) "VIP Pro active — tap any layout to reshape the app chrome live!"
                                else "VIP layouts (Side Rail, Top Tabs, Right Rail, Glass Capsule…) unlock on VIP Pro.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppLayoutOption.entries.forEach { layout ->
                            val locked = layout.isVipOrStaffOnly && !layoutsUnlocked
                            val selected = sandbox.effectiveLayout == layout
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    TesterSandboxStore.selectLayout(layout)
                                        .onSuccess { onShowMessage("Switched app layout to ${layout.label}") }
                                        .onFailure { err -> onShowMessage(err.message ?: "Requires VIP Pro") }
                                },
                                label = { Text(if (locked) "${layout.label} (VIP)" else layout.label) },
                                leadingIcon = if (locked) {
                                    { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                } else if (selected) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                } else null,
                                modifier = Modifier
                                    .alpha(if (locked) 0.65f else 1f)
                                    .testTag("tester_layout_${layout.id}")
                            )
                        }
                    }
                }
            }
        }

        // 4. VIP Pro Username Color Picker (collapsible, collapsed by default)
        item(key = "tester_vip_name_color_card") {
            val colorUnlocked = sandbox.tier == TesterTier.VIP_PRO
            var isTesterColorExpanded by remember { mutableStateOf(false) }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isTesterColorExpanded) 10.dp else 0.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { isTesterColorExpanded = !isTesterColorExpanded }
                    ) {
                        Icon(
                            imageVector = if (colorUnlocked) Icons.Rounded.AutoAwesome else Icons.Rounded.Lock,
                            contentDescription = "VIP Pro Username Colors",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("VIP Pro Username Color", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(
                                text = if (isTesterColorExpanded) {
                                    if (colorUnlocked) "Pick any swatch to style your tester name live across sandbox chats & posts."
                                    else "Toggle to VIP Pro above to unlock custom username colors."
                                } else {
                                    "Tap to expand username color swatches"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (isTesterColorExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (isTesterColorExpanded) "Collapse" else "Expand",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AnimatedVisibility(visible = isTesterColorExpanded) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VipProNameColorPalette.forEach { swatch ->
                                val swatchColor = parseHexColor(swatch.hex)
                                val selected = sandbox.effectiveNameColorHex.equals(swatch.hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.5f),
                                            shape = CircleShape
                                        )
                                        .alpha(if (colorUnlocked) 1f else 0.45f)
                                        .clickable {
                                            TesterSandboxStore.selectNameColor(swatch.hex)
                                                .onSuccess { onShowMessage("Name color set to ${swatch.label}") }
                                                .onFailure { err -> onShowMessage(err.message ?: "Requires VIP Pro") }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, contentDescription = swatch.label, tint = Color.Black, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Lock Screen PTT Layout + PTT Button Theme & Radio Chirp Tester
        item(key = "tester_ptt_and_lockscreen_card") {
            val vipUnlocked = sandbox.tier == TesterTier.VIP_PRO
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.PhoneAndroid, contentDescription = "Lock Screen Layouts", tint = MaterialTheme.colorScheme.primary)
                        Text("Lock Screen PTT Layouts", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LockScreenLayoutOption.entries.forEach { opt ->
                            val locked = opt.requiresVipProOrStaff && !vipUnlocked
                            val selected = sandbox.effectiveLockScreenLayout == opt
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    TesterSandboxStore.selectLockScreenLayout(opt)
                                        .onSuccess { onShowMessage("Lock screen layout: ${opt.label}") }
                                        .onFailure { err -> onShowMessage(err.message ?: "Requires VIP Pro") }
                                },
                                label = { Text(if (locked) "${opt.label} (VIP)" else opt.label) },
                                modifier = Modifier.alpha(if (locked) 0.65f else 1f)
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = "PTT Button Themes", tint = SafetyEmerald)
                        Text("PTT Button Theme & Radio Chirps", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PttThemeStyle.entries.forEach { style ->
                            FilterChip(
                                selected = sandbox.selectedPttTheme == style,
                                onClick = {
                                    TesterSandboxStore.selectPttTheme(style)
                                    onShowMessage("PTT Button theme: ${style.label}")
                                },
                                label = { Text(style.label) }
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PttChirpStyle.entries.forEach { chirp ->
                            FilterChip(
                                selected = sandbox.selectedPttChirp == chirp,
                                onClick = {
                                    TesterSandboxStore.selectPttChirp(chirp)
                                    runCatching { PttChirpSoundEngine.playPreview(chirp) }
                                    onShowMessage("Previewing chirp: ${chirp.label}")
                                },
                                leadingIcon = {
                                    Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(14.dp))
                                },
                                label = { Text(chirp.label) }
                            )
                        }
                    }
                }
            }
        }

        // 6. Log Off & Wipe All Data Card
        item(key = "tester_logoff_card") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = LiveCoral.copy(alpha = 0.08f),
                border = BorderStroke(1.2.dp, LiveCoral.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "End Tester Session",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = LiveCoral
                    )
                    Text(
                        text = "Logging off permanently deletes all ${sandbox.totalActionsCreated} sandbox actions (chats, posts, stories, reels, rooms, bio, and custom theme/layout selections) from the app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Button(
                        onClick = onRequestLogOff,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LiveCoral,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("tester_profile_logoff_button")
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Log Off & Delete All Tester Data")
                    }
                }
            }
        }
    }
}

@Composable
private fun TierSpecRow(label: String, value: String) {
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
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
