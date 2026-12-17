package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.graphics.luminance
import com.example.data.AdminMembershipEditAction
import com.example.data.AdminTimedPerkAction
import com.example.data.AdminUserPerkEdits
import com.example.data.AdminUsernameColorPalette
import com.example.data.ProTier
import com.example.data.PttChirpStyle
import com.example.data.PttThemeStyle
import com.example.data.SpotlightFrameColor
import com.example.data.UserProfile
import com.example.ui.components.parseHexColor
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoiceCyan

@Stable
class AdminEditUserPerksState(private val profile: UserProfile) {
    val initialBonusPttMin: Long = profile.bonusPttMinutesRemaining()
    val initialBonusVoiceMin: Long = profile.bonusVoiceMinutesRemaining()

    var pointsInput by mutableStateOf(profile.pointsBalance.toString())
    var bonusPttMinInput by mutableStateOf(initialBonusPttMin.toString())
    var bonusVoiceMinInput by mutableStateOf(initialBonusVoiceMin.toString())
    var proLifetime by mutableStateOf(profile.proLifetime)

    // VOX Pro / VIP Pro for X time (supports hours, days, or lifetime)
    var membershipAction by mutableStateOf(AdminMembershipEditAction.KEEP)
    var membershipUseHours by mutableStateOf(false)
    var membershipAmountInput by mutableStateOf("30")
    var membershipLifetime by mutableStateOf(false)

    // Unlimited PTT / Voice / Video media passes
    var unlimitedPassAction by mutableStateOf(AdminTimedPerkAction.KEEP)
    var unlimitedPtt by mutableStateOf(true)
    var unlimitedVoice by mutableStateOf(true)
    var unlimitedVideo by mutableStateOf(false)
    var unlimitedPassDaysInput by mutableStateOf("7")
    var unlimitedPassForever by mutableStateOf(false)

    // Timed perks (null = Keep, 0 = Remove, >0 = Grant for N hours)
    var tempVipBadgeHours by mutableStateOf<Int?>(null)
    var tempNameColorHours by mutableStateOf<Int?>(null)
    var adminUsernameColorDraft by mutableStateOf(profile.adminUsernameColor.trim().uppercase())
    var spotlightFrameHours by mutableStateOf<Int?>(null)
    var spotlightFrameColorHex by mutableStateOf(
        SpotlightFrameColor.fromHex(profile.spotlightFrameColorHex).primaryHex
    )
    var profileBoostHours by mutableStateOf<Int?>(null)
    var profileViewersHours by mutableStateOf<Int?>(null)

    // Cosmetic PTT themes & walkie chirps (null = Keep, "ALL" = unlock all, or specific id)
    var grantPttThemeId by mutableStateOf<String?>(null)
    var grantPttChirpId by mutableStateOf<String?>(null)

    val parsedPoints: Long
        get() = pointsInput.trim().toLongOrNull()?.coerceIn(0L, 1_000_000L) ?: profile.pointsBalance

    val parsedBonusPttMin: Long
        get() = bonusPttMinInput.trim().toLongOrNull()?.coerceIn(0L, 1_000_000L) ?: initialBonusPttMin

    val parsedBonusVoiceMin: Long
        get() = bonusVoiceMinInput.trim().toLongOrNull()?.coerceIn(0L, 1_000_000L) ?: initialBonusVoiceMin

    val parsedMembershipAmount: Int
        get() = if (membershipUseHours) {
            membershipAmountInput.trim().toIntOrNull()?.coerceIn(1, 87_600) ?: 24
        } else {
            membershipAmountInput.trim().toIntOrNull()?.coerceIn(1, 3650) ?: 30
        }

    val parsedUnlimitedPassDays: Int
        get() = unlimitedPassDaysInput.trim().toIntOrNull()?.coerceIn(1, 3650) ?: 7

    private val initialAdminUsernameColor: String = profile.adminUsernameColor.trim().uppercase()

    val hasAdminUsernameColorChange: Boolean
        get() = adminUsernameColorDraft.trim().uppercase() != initialAdminUsernameColor

    val pendingChangeCount: Int
        get() = listOf(
            parsedPoints != profile.pointsBalance,
            parsedBonusPttMin != initialBonusPttMin,
            parsedBonusVoiceMin != initialBonusVoiceMin,
            membershipAction != AdminMembershipEditAction.KEEP || proLifetime != profile.proLifetime,
            unlimitedPassAction != AdminTimedPerkAction.KEEP,
            tempVipBadgeHours != null,
            tempNameColorHours != null,
            hasAdminUsernameColorChange,
            spotlightFrameHours != null,
            profileBoostHours != null,
            profileViewersHours != null,
            !grantPttThemeId.isNullOrBlank(),
            !grantPttChirpId.isNullOrBlank()
        ).count { it }

    fun toPerkEdits(): AdminUserPerkEdits = AdminUserPerkEdits(
        bonusPttMinutes = if (parsedBonusPttMin != initialBonusPttMin) parsedBonusPttMin else null,
        bonusVoiceMinutes = if (parsedBonusVoiceMin != initialBonusVoiceMin) parsedBonusVoiceMin else null,
        membershipAction = membershipAction,
        membershipDays = if (membershipUseHours) 30 else parsedMembershipAmount,
        membershipHours = if (!membershipLifetime && membershipUseHours) parsedMembershipAmount else null,
        membershipLifetime = membershipLifetime,
        unlimitedPassAction = unlimitedPassAction,
        unlimitedPtt = unlimitedPtt,
        unlimitedVoice = unlimitedVoice,
        unlimitedVideo = unlimitedVideo,
        unlimitedPassDays = parsedUnlimitedPassDays,
        unlimitedPassForever = unlimitedPassForever,
        tempVipBadgeHours = tempVipBadgeHours,
        tempNameColorHours = tempNameColorHours,
        spotlightFrameHours = spotlightFrameHours,
        spotlightFrameColorHex = if ((spotlightFrameHours ?: 0) > 0) spotlightFrameColorHex else null,
        profileBoostHours = profileBoostHours,
        profileViewersHours = profileViewersHours,
        grantPttThemeId = grantPttThemeId,
        grantPttChirpId = grantPttChirpId,
        adminUsernameColor = if (hasAdminUsernameColorChange) adminUsernameColorDraft.trim().uppercase() else null
    )
}

@Composable
fun rememberAdminEditUserPerksState(profile: UserProfile): AdminEditUserPerksState {
    return remember(profile.userId) { AdminEditUserPerksState(profile) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminEditUserPerksTabContent(
    profile: UserProfile,
    state: AdminEditUserPerksState,
    nowMs: Long
) {
    val currentProStatusLabel = remember(
        profile.userId,
        profile.proTier,
        profile.proLifetime,
        profile.proMember,
        profile.proExpiresAtMillis
    ) {
        val baseTier = profile.ownBaseProTier(nowMs = nowMs)
        when {
            baseTier == ProTier.FREE -> "Free"
            profile.proLifetime -> "${baseTier.label} · Lifetime"
            profile.proExpiresAtMillis > nowMs -> {
                val remMs = (profile.proExpiresAtMillis - nowMs).coerceAtLeast(0L)
                val label = if (remMs >= 86_400_000L) {
                    "${((remMs + 86_399_999L) / 86_400_000L)}d left"
                } else {
                    "${((remMs + 3_599_999L) / 3_600_000L).coerceAtLeast(1L)}h left"
                }
                "${baseTier.label} · $label"
            }
            else -> baseTier.label
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Points Balance
        PerkSectionCard(
            title = "Points Balance",
            statusBadge = "${profile.pointsBalance} pts",
            badgeAccent = VoiceCyan
        ) {
            OutlinedTextField(
                value = state.pointsInput,
                onValueChange = { raw -> state.pointsInput = raw.filter { it.isDigit() }.take(7) },
                label = {
                    Text(
                        "Points (${profile.pointsBalance} → ${state.parsedPoints})",
                        fontSize = 11.sp
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_edit_user_points_input")
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                listOf(10L, 50L, 100L, 500L).forEach { bonus ->
                    CompactPerkChip(
                        label = "+$bonus",
                        selected = false,
                        accent = VoiceCyan,
                        testTag = "admin_give_points_$bonus",
                        onClick = {
                            state.pointsInput = (state.parsedPoints + bonus)
                                .coerceAtMost(1_000_000L)
                                .toString()
                        }
                    )
                }
                CompactPerkChip(
                    label = "Reset",
                    selected = state.parsedPoints == 0L && profile.pointsBalance != 0L,
                    accent = LiveCoral,
                    testTag = "admin_reset_points",
                    onClick = { state.pointsInput = "0" }
                )
            }
        }

        // 2. PTT Live Minutes & Voice Call Minutes
        PerkSectionCard(
            title = "PTT & Voice Minutes",
            statusBadge = "PTT ${state.initialBonusPttMin}m · Voice ${state.initialBonusVoiceMin}m",
            badgeAccent = SafetyEmerald
        ) {
            OutlinedTextField(
                value = state.bonusPttMinInput,
                onValueChange = { raw -> state.bonusPttMinInput = raw.filter { it.isDigit() }.take(7) },
                label = {
                    Text(
                        "PTT Live Minutes (${state.initialBonusPttMin}m → ${state.parsedBonusPttMin}m)",
                        fontSize = 11.sp
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_edit_user_ptt_minutes_input")
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                listOf(30L, 60L, 100L, 200L, 500L, 1000L).forEach { bonusMin ->
                    CompactPerkChip(
                        label = "+${bonusMin}m",
                        selected = false,
                        accent = SafetyEmerald,
                        testTag = "admin_give_ptt_min_$bonusMin",
                        onClick = {
                            state.bonusPttMinInput = (state.parsedBonusPttMin + bonusMin)
                                .coerceAtMost(1_000_000L)
                                .toString()
                        }
                    )
                }
                CompactPerkChip(
                    label = "Reset",
                    selected = state.parsedBonusPttMin == 0L && state.initialBonusPttMin != 0L,
                    accent = LiveCoral,
                    testTag = "admin_reset_ptt_min",
                    onClick = { state.bonusPttMinInput = "0" }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            OutlinedTextField(
                value = state.bonusVoiceMinInput,
                onValueChange = { raw -> state.bonusVoiceMinInput = raw.filter { it.isDigit() }.take(7) },
                label = {
                    Text(
                        "Voice Call Minutes (${state.initialBonusVoiceMin}m → ${state.parsedBonusVoiceMin}m)",
                        fontSize = 11.sp
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_edit_user_voice_minutes_input")
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                listOf(30L, 60L, 100L, 200L, 500L, 1000L).forEach { bonusMin ->
                    CompactPerkChip(
                        label = "+${bonusMin}m",
                        selected = false,
                        accent = VoiceCyan,
                        testTag = "admin_give_voice_min_$bonusMin",
                        onClick = {
                            state.bonusVoiceMinInput = (state.parsedBonusVoiceMin + bonusMin)
                                .coerceAtMost(1_000_000L)
                                .toString()
                        }
                    )
                }
                CompactPerkChip(
                    label = "Reset",
                    selected = state.parsedBonusVoiceMin == 0L && state.initialBonusVoiceMin != 0L,
                    accent = LiveCoral,
                    testTag = "admin_reset_voice_min",
                    onClick = { state.bonusVoiceMinInput = "0" }
                )
            }
        }

        // 3. VOX Pro & VIP Pro Membership for X Time (Hours / Days / Lifetime)
        PerkSectionCard(
            title = "VOX Pro / VIP Pro",
            statusBadge = currentProStatusLabel,
            badgeAccent = ModAmber
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val actions = listOf(
                    Triple(AdminMembershipEditAction.KEEP, "Keep", MaterialTheme.colorScheme.primary),
                    Triple(AdminMembershipEditAction.VOX_PRO, "VOX Pro", VoiceCyan),
                    Triple(AdminMembershipEditAction.VIP_PRO, "VIP Pro", ModAmber),
                    Triple(AdminMembershipEditAction.REMOVE, "Remove", LiveCoral)
                )
                actions.forEach { (action, label, accent) ->
                    CompactPerkChip(
                        label = label,
                        selected = state.membershipAction == action,
                        accent = accent,
                        testTag = "admin_membership_action_${action.name.lowercase()}",
                        onClick = { state.membershipAction = action },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            when (state.membershipAction) {
                AdminMembershipEditAction.VOX_PRO,
                AdminMembershipEditAction.VIP_PRO -> {
                    val tierAccent = if (state.membershipAction == AdminMembershipEditAction.VIP_PRO) ModAmber else VoiceCyan
                    val tierTitle = if (state.membershipAction == AdminMembershipEditAction.VIP_PRO) "VIP Pro" else "VOX Pro"
                    Text(
                        text = "Duration for $tierTitle:",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    // Hour + Day + Lifetime Presets
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        val hourPresets = listOf(1 to "1h", 6 to "6h", 12 to "12h")
                        hourPresets.forEach { (hrs, label) ->
                            val selected = !state.membershipLifetime && state.membershipUseHours && state.parsedMembershipAmount == hrs
                            CompactPerkChip(
                                label = label,
                                selected = selected,
                                accent = tierAccent,
                                testTag = "admin_membership_dur_${hrs}h",
                                onClick = {
                                    state.membershipLifetime = false
                                    state.membershipUseHours = true
                                    state.membershipAmountInput = hrs.toString()
                                }
                            )
                        }
                        val dayPresets = listOf(
                            1 to "1d",
                            3 to "3d",
                            7 to "7d",
                            14 to "14d",
                            30 to "30d",
                            90 to "90d",
                            365 to "1 yr"
                        )
                        dayPresets.forEach { (days, label) ->
                            val selected = !state.membershipLifetime && !state.membershipUseHours && state.parsedMembershipAmount == days
                            CompactPerkChip(
                                label = label,
                                selected = selected,
                                accent = tierAccent,
                                testTag = "admin_membership_dur_${days}d",
                                onClick = {
                                    state.membershipLifetime = false
                                    state.membershipUseHours = false
                                    state.membershipAmountInput = days.toString()
                                }
                            )
                        }
                        CompactPerkChip(
                            label = "Lifetime",
                            selected = state.membershipLifetime,
                            accent = tierAccent,
                            testTag = "admin_membership_dur_lifetime",
                            onClick = { state.membershipLifetime = true }
                        )
                    }
                    if (!state.membershipLifetime) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = state.membershipAmountInput,
                                onValueChange = { raw ->
                                    state.membershipAmountInput = raw.filter { it.isDigit() }.take(4)
                                },
                                label = {
                                    Text(
                                        if (state.membershipUseHours) "Custom Hours" else "Custom Days",
                                        fontSize = 11.sp
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_membership_custom_days_input")
                            )
                            CompactPerkChip(
                                label = "Hours",
                                selected = state.membershipUseHours,
                                accent = tierAccent,
                                testTag = "admin_membership_unit_hours",
                                onClick = { state.membershipUseHours = true }
                            )
                            CompactPerkChip(
                                label = "Days",
                                selected = !state.membershipUseHours,
                                accent = tierAccent,
                                testTag = "admin_membership_unit_days",
                                onClick = { state.membershipUseHours = false }
                            )
                        }
                    }
                    val amount = state.parsedMembershipAmount
                    val unitWord = if (state.membershipUseHours) {
                        if (amount == 1) "hour" else "hours"
                    } else {
                        if (amount == 1) "day" else "days"
                    }
                    Text(
                        text = if (state.membershipLifetime) {
                            "Will grant $tierTitle Lifetime (no expiration)."
                        } else {
                            "Will grant $tierTitle for $amount $unitWord from now."
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = tierAccent
                    )
                }
                AdminMembershipEditAction.REMOVE -> {
                    Text(
                        text = "Will remove active VOX Pro / VIP Pro access and set account back to Free.",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = LiveCoral
                    )
                }
                AdminMembershipEditAction.KEEP -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Lifetime Pro Member",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Text(
                                text = "Permanent VOX Pro without renewal",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.proLifetime,
                            onCheckedChange = { state.proLifetime = it },
                            modifier = Modifier.testTag("admin_lifetime_pro_switch")
                        )
                    }
                }
            }
        }

        // 4. Unlimited Media Passes (PTT / Voice / Video for X Time or Forever)
        val activeUnlimitedSummary = remember(profile.userId, profile.unlimitedMediaPasses) {
            val parts = buildList {
                UserProfile.formatUnlimitedPassRemaining(profile.unlimitedPttUntilMillis(), nowMs)
                    ?.let { add("PTT $it") }
                UserProfile.formatUnlimitedPassRemaining(profile.unlimitedVoiceUntilMillis(), nowMs)
                    ?.let { add("Voice $it") }
                UserProfile.formatUnlimitedPassRemaining(profile.unlimitedVideoUntilMillis(), nowMs)
                    ?.let { add("Video $it") }
            }
            if (parts.isEmpty()) "None" else parts.joinToString(" · ")
        }
        PerkSectionCard(
            title = "Unlimited Media Passes",
            statusBadge = activeUnlimitedSummary,
            badgeAccent = SafetyEmerald
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                CompactPerkChip(
                    label = "Keep",
                    selected = state.unlimitedPassAction == AdminTimedPerkAction.KEEP,
                    accent = MaterialTheme.colorScheme.primary,
                    testTag = "admin_unlimited_action_keep",
                    onClick = { state.unlimitedPassAction = AdminTimedPerkAction.KEEP },
                    modifier = Modifier.weight(1f)
                )
                CompactPerkChip(
                    label = "Grant Pass",
                    selected = state.unlimitedPassAction == AdminTimedPerkAction.GRANT,
                    accent = SafetyEmerald,
                    testTag = "admin_unlimited_action_grant",
                    onClick = { state.unlimitedPassAction = AdminTimedPerkAction.GRANT },
                    modifier = Modifier.weight(1f)
                )
                CompactPerkChip(
                    label = "Clear All",
                    selected = state.unlimitedPassAction == AdminTimedPerkAction.REMOVE,
                    accent = LiveCoral,
                    testTag = "admin_unlimited_action_remove",
                    onClick = { state.unlimitedPassAction = AdminTimedPerkAction.REMOVE },
                    modifier = Modifier.weight(1f)
                )
            }
            if (state.unlimitedPassAction == AdminTimedPerkAction.GRANT) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    CompactPerkChip(
                        label = "PTT Live",
                        selected = state.unlimitedPtt,
                        accent = SafetyEmerald,
                        testTag = "admin_unlimited_scope_ptt",
                        onClick = { state.unlimitedPtt = !state.unlimitedPtt },
                        modifier = Modifier.weight(1f)
                    )
                    CompactPerkChip(
                        label = "Voice Calls",
                        selected = state.unlimitedVoice,
                        accent = VoiceCyan,
                        testTag = "admin_unlimited_scope_voice",
                        onClick = { state.unlimitedVoice = !state.unlimitedVoice },
                        modifier = Modifier.weight(1f)
                    )
                    CompactPerkChip(
                        label = "Video Calls",
                        selected = state.unlimitedVideo,
                        accent = ModAmber,
                        testTag = "admin_unlimited_scope_video",
                        onClick = { state.unlimitedVideo = !state.unlimitedVideo },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    listOf(1 to "1d", 3 to "3d", 7 to "7d", 14 to "14d", 30 to "30d", 90 to "90d").forEach { (days, label) ->
                        CompactPerkChip(
                            label = label,
                            selected = !state.unlimitedPassForever && state.parsedUnlimitedPassDays == days,
                            accent = SafetyEmerald,
                            testTag = "admin_unlimited_dur_${days}d",
                            onClick = {
                                state.unlimitedPassForever = false
                                state.unlimitedPassDaysInput = days.toString()
                            }
                        )
                    }
                    CompactPerkChip(
                        label = "Forever",
                        selected = state.unlimitedPassForever,
                        accent = SafetyEmerald,
                        testTag = "admin_unlimited_dur_forever",
                        onClick = { state.unlimitedPassForever = true }
                    )
                }
                if (!state.unlimitedPassForever) {
                    OutlinedTextField(
                        value = state.unlimitedPassDaysInput,
                        onValueChange = { raw ->
                            state.unlimitedPassDaysInput = raw.filter { it.isDigit() }.take(4)
                        },
                        label = { Text("Custom Pass Days (1–3650)", fontSize = 11.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_unlimited_custom_days_input")
                    )
                }
            }
        }

        // 5. VIP Badge & Admin Custom Username Color Override
        PerkSectionCard(
            title = "Badges & Name Styling",
            statusBadge = buildString {
                val vipActive = profile.hasTempVipBadgePerk(nowMs)
                val activeColor = state.adminUsernameColorDraft.trim().uppercase()
                if (vipActive) append("VIP ${profile.tempVipBadgeRemainingLabel(nowMs)}")
                if (vipActive && activeColor.isNotBlank()) append(" · ")
                if (activeColor.isNotBlank()) append(activeColor)
                if (!vipActive && activeColor.isBlank()) append("Default")
            },
            badgeAccent = ModAmber
        ) {
            TimedHoursSelectorRow(
                label = "Gold VIP Badge",
                selectedHours = state.tempVipBadgeHours,
                presets = listOf(24 to "1d", 168 to "7d", 720 to "30d", 2160 to "90d", 8760 to "1 yr"),
                accent = ModAmber,
                tagPrefix = "admin_vip_badge",
                onSelect = { state.tempVipBadgeHours = it }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Admin Username Color Override",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (state.adminUsernameColorDraft.isBlank()) {
                                "Using default color (VIP Pro = Purple)"
                            } else {
                                "Override: ${state.adminUsernameColorDraft}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        onClick = { state.adminUsernameColorDraft = "" },
                        shape = RoundedCornerShape(999.dp),
                        color = if (state.adminUsernameColorDraft.isBlank()) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            1.dp,
                            if (state.adminUsernameColorDraft.isBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("admin_edit_username_color_reset")
                    ) {
                        Text(
                            text = "Reset Default",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (state.adminUsernameColorDraft.isBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AdminUsernameColorPalette.forEach { option ->
                        val swatchColor = parseHexColor(option.hex)
                        val selected = state.adminUsernameColorDraft.equals(option.hex, ignoreCase = true)
                        val checkTint = if (swatchColor.luminance() > 0.55f) Color.Black else Color.White
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.45f),
                                    shape = CircleShape
                                )
                                .clickable { state.adminUsernameColorDraft = option.hex.uppercase() }
                                .testTag("admin_edit_username_color_${option.hex.removePrefix("#").lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = option.label,
                                    tint = checkTint,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Discovery & Profile Perks (Spotlight Frame, Profile Boost, Profile Viewers)
        PerkSectionCard(
            title = "Discovery & Profile Perks",
            statusBadge = buildString {
                val active = buildList {
                    if (profile.spotlightFrameUntilMillis > nowMs) add("Spotlight")
                    if (profile.profileBoostedUntilMillis > nowMs) add("Boosted")
                    if (profile.profileViewersUnlockedUntilMillis > nowMs) add("Viewers")
                }
                append(if (active.isEmpty()) "None" else active.joinToString(" · "))
            },
            badgeAccent = VoiceCyan
        ) {
            TimedHoursSelectorRow(
                label = "Spotlight Avatar Frame",
                selectedHours = state.spotlightFrameHours,
                presets = listOf(24 to "24h", 72 to "3d", 168 to "7d", 720 to "30d"),
                accent = VoiceCyan,
                tagPrefix = "admin_spotlight_frame",
                onSelect = { state.spotlightFrameHours = it }
            )
            if ((state.spotlightFrameHours ?: 0) > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SpotlightFrameColor.entries.forEach { colorOption ->
                        val selected = state.spotlightFrameColorHex.equals(colorOption.primaryHex, ignoreCase = true)
                        val swatchColor = runCatching {
                            Color(android.graphics.Color.parseColor(colorOption.primaryHex))
                        }.getOrDefault(VoiceCyan)
                        Surface(
                            onClick = { state.spotlightFrameColorHex = colorOption.primaryHex },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) swatchColor.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (selected) 1.4.dp else 1.dp,
                                color = if (selected) swatchColor else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .heightIn(min = 32.dp)
                                .testTag("admin_spotlight_color_${colorOption.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = colorOption.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) swatchColor else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            TimedHoursSelectorRow(
                label = "Profile Boost (Top Discovery)",
                selectedHours = state.profileBoostHours,
                presets = listOf(24 to "24h", 72 to "3d", 168 to "7d", 720 to "30d"),
                accent = SafetyEmerald,
                tagPrefix = "admin_profile_boost",
                onSelect = { state.profileBoostHours = it }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            TimedHoursSelectorRow(
                label = "Who Viewed My Profile",
                selectedHours = state.profileViewersHours,
                presets = listOf(24 to "24h", 72 to "3d", 168 to "7d", 720 to "30d"),
                accent = ModAmber,
                tagPrefix = "admin_profile_viewers",
                onSelect = { state.profileViewersHours = it }
            )
        }

        // 7. Walkie-Talkie Themes
        PerkSectionCard(
            title = "PTT Themes",
            statusBadge = "${profile.ownedPttThemes.size} themes",
            badgeAccent = SafetyEmerald
        ) {
            Text(
                text = "Grant PTT Theme:",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                CompactPerkChip(
                    label = "Keep",
                    selected = state.grantPttThemeId == null,
                    accent = MaterialTheme.colorScheme.primary,
                    testTag = "admin_ptt_theme_keep",
                    onClick = { state.grantPttThemeId = null }
                )
                CompactPerkChip(
                    label = "Unlock All",
                    selected = state.grantPttThemeId == "ALL",
                    accent = ModAmber,
                    testTag = "admin_ptt_theme_all",
                    onClick = { state.grantPttThemeId = "ALL" }
                )
                PttThemeStyle.entries.filter { it != PttThemeStyle.CLASSIC }.forEach { style ->
                    val owned = profile.ownedPttThemes.any { it.equals(style.id, ignoreCase = true) }
                    CompactPerkChip(
                        label = if (owned) "${style.label} ✓" else style.label,
                        selected = state.grantPttThemeId == style.id,
                        accent = SafetyEmerald,
                        testTag = "admin_ptt_theme_${style.id.lowercase()}",
                        onClick = { state.grantPttThemeId = style.id }
                    )
                }
            }
        }
    }
}

@Composable
private fun PerkSectionCard(
    title: String,
    statusBadge: String,
    badgeAccent: Color,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, badgeAccent.copy(alpha = 0.38f))
                ) {
                    Text(
                        text = statusBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = badgeAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun TimedHoursSelectorRow(
    label: String,
    selectedHours: Int?,
    presets: List<Pair<Int, String>>,
    accent: Color,
    tagPrefix: String,
    onSelect: (Int?) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            CompactPerkChip(
                label = "Keep",
                selected = selectedHours == null,
                accent = MaterialTheme.colorScheme.primary,
                testTag = "${tagPrefix}_keep",
                onClick = { onSelect(null) }
            )
            presets.forEach { (hours, durLabel) ->
                CompactPerkChip(
                    label = durLabel,
                    selected = selectedHours == hours,
                    accent = accent,
                    testTag = "${tagPrefix}_${hours}h",
                    onClick = { onSelect(hours) }
                )
            }
            CompactPerkChip(
                label = "Remove",
                selected = selectedHours == 0,
                accent = LiveCoral,
                testTag = "${tagPrefix}_remove",
                onClick = { onSelect(0) }
            )
        }
    }
}

@Composable
private fun CompactPerkChip(
    label: String,
    selected: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.3.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .heightIn(min = 32.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
