package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ReferralRecord
import com.example.data.SpotlightFrameColor
import com.example.data.StaffTier
import com.example.data.UserProfile
import com.example.data.generateReferralCode
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxTheme

@Composable
fun SpotlightFrameShopCard(
    userProfile: UserProfile?,
    isProcessingWallet: Boolean,
    onBuySpotlightFrame: (SpotlightFrameColor) -> Unit,
    isStaffFreePerks: Boolean = false,
    modifier: Modifier = Modifier
) {
    val activeHex = userProfile?.activeSpotlightColorHex()
    val initialColor = remember(activeHex) {
        SpotlightFrameColor.entries.firstOrNull { it.primaryHex.equals(activeHex, ignoreCase = true) }
            ?: SpotlightFrameColor.ELECTRIC_CYAN
    }
    var selectedColor by remember(initialColor) { mutableStateOf(initialColor) }
    val isActive = userProfile?.hasActiveSpotlightFrame() == true
    val selectedAccent = parseHexColor(selectedColor.primaryHex, VoiceCyan)

    VoxChatBlockRow(
        dividerColor = selectedAccent.copy(alpha = if (isActive) 0.55f else 0.35f),
        modifier = modifier.testTag("spotlight_frame_shop_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "24-Hour Spotlight Frame",
                    tint = selectedAccent,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "24-Hour Spotlight Frame",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isActive) SafetyEmerald.copy(alpha = 0.16f) else selectedAccent.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = if (isActive) {
                            "ACTIVE · ${userProfile?.spotlightFrameRemainingLabel().orEmpty()}"
                        } else if (isStaffFreePerks) {
                            "FREE · STAFF PERK"
                        } else {
                            "${SpotlightFrameColor.PRICE_POINTS} pts"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isActive || isStaffFreePerks) SafetyEmerald else selectedAccent,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "Stand out with a glowing animated neon border around your avatar across Discover and Chats for 24 hours.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Live animated preview of the neon frame around the user's avatar
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, selectedAccent.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SpeakingAvatarCircle(
                        displayName = userProfile?.displayName?.ifBlank { "You" } ?: "You",
                        colorHex = userProfile?.avatarColorHex ?: "#0088FF",
                        speakingLevel = 0f,
                        micActive = false,
                        size = 62.dp,
                        photoBase64 = userProfile?.photoBase64.orEmpty(),
                        spotlightColorHex = selectedColor.primaryHex
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = selectedColor.label,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = selectedAccent
                        )
                        Text(
                            text = "Live preview in Discover & Chats",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isActive) {
                            Text(
                                text = "Glowing now · ${userProfile?.spotlightFrameRemainingLabel().orEmpty()}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = SafetyEmerald
                            )
                        }
                    }
                }
            }

            // Neon color palette selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SpotlightFrameColor.entries.forEach { option ->
                    val optionColor = parseHexColor(option.primaryHex, VoiceCyan)
                    val isSelected = selectedColor == option
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedColor = option }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                            .testTag("spotlight_color_${option.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(optionColor)
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) Color.White else optionColor.copy(alpha = 0.5f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "${option.label} selected",
                                    tint = Color.Black,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = option.label.substringAfter(" "),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) optionColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            Button(
                onClick = { onBuySpotlightFrame(selectedColor) },
                enabled = !isProcessingWallet,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = selectedAccent,
                    contentColor = Color.Black
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("buy_spotlight_frame_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isStaffFreePerks) {
                        "Activate ${selectedColor.label} (24h · FREE Staff Perk)"
                    } else if (isActive) {
                        "Activate ${selectedColor.label} (24h · 5 pts)"
                    } else {
                        "Buy 24h Spotlight Frame · 5 pts"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun DailyLoginStreakCard(
    userProfile: UserProfile?,
    staffTier: StaffTier,
    modifier: Modifier = Modifier
) {
    val streakDays = (userProfile?.loginStreakDays ?: 0).coerceAtLeast(0)
    val halfPoints = (userProfile?.halfPointsBalance ?: 0).coerceIn(0, 1)
    val isFreeMember = (userProfile?.isProActive(staffTier) != true) && staffTier == StaffTier.USER
    val cycleProgress = if (streakDays == 0) 0 else ((streakDays - 1) % 7) + 1
    val daysRemaining = (7 - cycleProgress).coerceAtLeast(0)

    VoxChatBlockRow(
        dividerColor = ModAmber.copy(alpha = 0.40f),
        modifier = modifier.testTag("daily_login_streak_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = "Daily Login Streak",
                    tint = if (streakDays >= 7) LiveCoral else ModAmber,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Daily Login Streak",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = LiveCoral.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = if (streakDays == 1) "1 Day" else "$streakDays Days",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = LiveCoral,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = if (isFreeMember) {
                    "Free members earn +0.5 pt every 7-day login streak! Two 7-day streaks automatically combine into +1 full spendable point."
                } else {
                    "You're on a $streakDays-day login streak! The 7-day +0.5 pt bonus applies to Free members (your Pro/Staff perks are already active)."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // 7-day check-in dots
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (day in 1..7) {
                    val completed = day <= cycleProgress
                    val isRewardDay = day == 7
                    val circleBg = when {
                        completed && isRewardDay -> SafetyEmerald
                        completed -> ModAmber
                        isRewardDay -> SafetyEmerald.copy(alpha = 0.15f)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                    val borderCol = when {
                        completed && isRewardDay -> SafetyEmerald
                        completed -> ModAmber
                        isRewardDay -> SafetyEmerald.copy(alpha = 0.65f)
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(circleBg)
                                .border(1.5.dp, borderCol, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (completed) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Day $day complete",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Text(
                                    text = if (isRewardDay) "+½" else "$day",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (isRewardDay) SafetyEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = if (isRewardDay) "0.5pt" else "D$day",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isRewardDay || completed) FontWeight.Bold else FontWeight.Normal,
                            color = if (isRewardDay) SafetyEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (isFreeMember) {
                val statusText = when {
                    halfPoints > 0 && daysRemaining == 0 ->
                        "Milestone unlocked! You have 0.5 pt banked — keep logging in 7 more days to convert it into +1 full point."
                    halfPoints > 0 ->
                        "0.5 pt banked! Log in $daysRemaining more consecutive day(s) to earn +0.5 pt and roll into +1 full spendable point."
                    daysRemaining == 0 && streakDays >= 7 ->
                        "7-day streak completed! Your +0.5 pt bonus was credited today."
                    else ->
                        "Log in $daysRemaining more consecutive day(s) to earn +0.5 pt."
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SafetyEmerald.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, SafetyEmerald.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = SafetyEmerald,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }

            // DM Talk Streak Rewards (strictly 1 DM thread per user)
            val rewardDmLinked = !userProfile?.dmStreakRewardThreadId.isNullOrBlank()
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    1.dp,
                    if (rewardDmLinked) SafetyEmerald.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dm_streak_reward_rule_card")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "DM Streak Reward Points (1 DM Max)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (rewardDmLinked) SafetyEmerald.copy(alpha = 0.16f) else ModAmber.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = if (rewardDmLinked) "1/1 DM Active" else "0/1 DM Set",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (rewardDmLinked) SafetyEmerald else ModAmber,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "Every 7-day mutual 1:1 DM streak awards +0.5 pt — limited to 1 DM only. Other DMs keep their streak flame but cannot earn extra reward points.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun InviteFriendReferralCard(
    currentUserId: String,
    userProfile: UserProfile?,
    isEmailVerified: Boolean,
    incomingReferral: ReferralRecord?,
    invitedReferrals: List<ReferralRecord>,
    onRedeemReferralCode: (String) -> Unit,
    onClaimReferralProMilestone: (Int) -> Unit = {},
    staffTier: StaffTier = StaffTier.USER,
    deviceTrialAlreadyClaimed: Boolean = false,
    nowMillis: Long = System.currentTimeMillis(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val myCode = remember(userProfile?.referralCode, currentUserId) {
        userProfile?.referralCode.orEmpty().ifBlank { generateReferralCode(currentUserId) }
    }
    var codeDraft by remember { mutableStateOf("") }
    var copiedNotice by remember { mutableStateOf(false) }

    val joinedCount = remember(invitedReferrals) {
        invitedReferrals.count { it.isJoined() }
    }
    val earnedInvitePts = (userProfile?.referralEarnedPoints ?: 0L)
        .coerceIn(0L, ReferralRecord.MAX_INVITE_REWARD_POINTS)
    val milestone10Claimed = userProfile?.referralMilestone10Claimed == true
    val milestone25Claimed = userProfile?.referralMilestone25Claimed == true
    val allRewardsCompleted = milestone10Claimed && milestone25Claimed &&
        earnedInvitePts >= ReferralRecord.MAX_INVITE_REWARD_POINTS

    val hasPermanentOrPaidPro = userProfile?.hasPermanentOrPaidPro(staffTier, nowMillis) == true
    val isInviteTrialActive = !hasPermanentOrPaidPro && userProfile?.hasActiveInviteTrial(nowMillis) == true
    val trialCountdownBadge = if (isInviteTrialActive) {
        userProfile?.inviteTrialCountdownBadge(nowMillis)
    } else {
        null
    }
    val isEligibleForOneTimeTrial = !hasPermanentOrPaidPro &&
        userProfile?.companySubAccount != true &&
        userProfile?.hasClaimedInviteTrial != true &&
        !deviceTrialAlreadyClaimed

    VoxChatBlockRow(
        dividerColor = SafetyEmerald.copy(alpha = 0.40f),
        modifier = modifier.testTag("invite_friend_referral_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.CardGiftcard,
                    contentDescription = "Invite a friend bonus",
                    tint = SafetyEmerald,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Invite-a-Friend Rewards",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (!trialCountdownBadge.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier.testTag("invite_trial_countdown_badge")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = trialCountdownBadge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = SafetyEmerald.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "+1 pt Each",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = SafetyEmerald,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (isEligibleForOneTimeTrial) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("invite_trial_eligible_pill")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.invite_trial_eligible_subtitle),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            } else if (isInviteTrialActive) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("invite_trial_active_notice")
                ) {
                    Text(
                        text = stringResource(R.string.invite_trial_active_subtitle),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Text(
                text = "When someone joins with your invite code, both of you earn +1 point (max 3 points from invites). Invite 10 friends who join for 2 days of VOX Pro, and 25 friends who join for 7 days of VOX Pro. No other rewards are given after 25 joined invites.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Invite Rewards Progress (3 pts max, 10 invites = 2d VOX Pro, 25 invites = 7d VOX Pro)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("referral_rewards_progress_card")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. Points Cap (Max 3 Points)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Invite Points (+1 pt each · max 3)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (earnedInvitePts >= ReferralRecord.MAX_INVITE_REWARD_POINTS) {
                                    "3 / 3 Maxed"
                                } else {
                                    "$earnedInvitePts / 3 pts"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = SafetyEmerald
                            )
                        }
                        LinearProgressIndicator(
                            progress = {
                                (earnedInvitePts.toFloat() / ReferralRecord.MAX_INVITE_REWARD_POINTS.toFloat())
                                    .coerceIn(0f, 1f)
                            },
                            color = SafetyEmerald,
                            trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                    }

                    // 2. 10 Joined Invites -> 2 Days VOX Pro
                    ReferralProMilestoneRow(
                        title = "10 Joined Invites → 2 Days VOX Pro",
                        joinedCount = joinedCount,
                        targetCount = ReferralRecord.MILESTONE_10_COUNT,
                        claimed = milestone10Claimed,
                        onClaim = { onClaimReferralProMilestone(ReferralRecord.MILESTONE_10_COUNT) },
                        claimTag = "claim_referral_milestone_10_button"
                    )

                    // 3. 25 Joined Invites -> 7 Days VOX Pro (Final Reward)
                    ReferralProMilestoneRow(
                        title = "25 Joined Invites → 7 Days VOX Pro",
                        joinedCount = joinedCount,
                        targetCount = ReferralRecord.MILESTONE_25_COUNT,
                        claimed = milestone25Claimed,
                        onClaim = { onClaimReferralProMilestone(ReferralRecord.MILESTONE_25_COUNT) },
                        claimTag = "claim_referral_milestone_25_button"
                    )

                    if (allRewardsCompleted || (joinedCount >= ReferralRecord.MAX_REWARDABLE_INVITES && milestone25Claimed)) {
                        Text(
                            text = "All invite rewards unlocked (25/25). No further rewards are available for inviting additional people.",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("referral_all_rewards_complete_text")
                        )
                    }
                }
            }

            // My Invite Code Box with Copy + Share
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Your Invite Code",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = myCode,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("my_referral_code_text")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("VOX Invite Code", myCode))
                                copiedNotice = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("copy_referral_code_button")
                        ) {
                            Icon(
                                imageVector = if (copiedNotice) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                contentDescription = "Copy invite code",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (copiedNotice) "Copied!" else "Copy Code")
                        }
                        Button(
                            onClick = {
                                val inviteLink = "vox://invite?code=$myCode"
                                val shareBody = "Join me on VOX! Tap $inviteLink or enter my invite code $myCode in Profile → VIP & Perks → Rewards so we both earn +1 point!"
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareBody)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(shareIntent, "Share VOX Invite"))
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SafetyEmerald,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_referral_code_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share invite code",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share Invite")
                        }
                    }
                }
            }

            // Redeem a Friend's Invite Code OR Show Active Incoming Referral Status
            if (incomingReferral == null) {
                Text(
                    text = "Have a friend's invite code?",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = codeDraft,
                        onValueChange = { codeDraft = it.uppercase().take(24) },
                        placeholder = { Text("VOX-XXXXXX") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("redeem_referral_code_input")
                    )
                    Button(
                        onClick = {
                            if (codeDraft.isNotBlank()) {
                                onRedeemReferralCode(codeDraft.trim())
                                codeDraft = ""
                            }
                        },
                        enabled = codeDraft.trim().length >= 4,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("redeem_referral_code_button")
                    ) {
                        Text("Apply")
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (incomingReferral.bonusClaimed) {
                        SafetyEmerald.copy(alpha = 0.13f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (incomingReferral.bonusClaimed) SafetyEmerald.copy(alpha = 0.5f)
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("incoming_referral_status_card")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (incomingReferral.bonusClaimed) {
                                "Invite Bonus Claimed! (+1 pt)"
                            } else {
                                "Invited by ${incomingReferral.inviterName.ifBlank { "Friend" }} · Unlock +1 pt"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (incomingReferral.bonusClaimed) SafetyEmerald else MaterialTheme.colorScheme.onSurface
                        )
                        ReferralChecklistStep(
                            done = true,
                            label = "Invite code ${incomingReferral.referralCode} linked"
                        )
                        ReferralChecklistStep(
                            done = incomingReferral.accountVerified || isEmailVerified || incomingReferral.bonusClaimed,
                            label = "Account verified & joined"
                        )
                    }
                }
            }

            if (invitedReferrals.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Your Invited Friends ($joinedCount joined)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "$earnedInvitePts / 3 pts earned",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = SafetyEmerald
                    )
                }
                invitedReferrals.take(5).forEach { rec ->
                    val statusLabel = when {
                        rec.inviterPointCredited -> "+1 pt Awarded"
                        rec.isJoined() -> "Joined"
                        else -> "Pending"
                    }
                    val isDone = rec.isJoined()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = rec.inviteeName.ifBlank { "New Friend" },
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isDone) SafetyEmerald.copy(alpha = 0.16f) else ModAmber.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isDone) SafetyEmerald else ModAmber,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReferralProMilestoneRow(
    title: String,
    joinedCount: Int,
    targetCount: Int,
    claimed: Boolean,
    onClaim: () -> Unit,
    claimTag: String
) {
    val clamped = joinedCount.coerceAtMost(targetCount)
    val canClaim = !claimed && joinedCount >= targetCount
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = null,
                    tint = if (claimed) SafetyEmerald else VoiceCyan,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            when {
                claimed -> {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = SafetyEmerald.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = "Claimed ✓",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = SafetyEmerald,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                canClaim -> {
                    Button(
                        onClick = onClaim,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SafetyEmerald,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag(claimTag)
                    ) {
                        Text(
                            text = "Claim",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold)
                        )
                    }
                }
                else -> {
                    Text(
                        text = "$clamped / $targetCount",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = VoiceCyan
                    )
                }
            }
        }
        LinearProgressIndicator(
            progress = { (clamped.toFloat() / targetCount.toFloat()).coerceIn(0f, 1f) },
            color = if (claimed) SafetyEmerald else VoiceCyan,
            trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
        )
    }
}

@Composable
private fun ReferralChecklistStep(
    done: Boolean,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = if (done) "Completed" else "Pending",
            tint = if (done) SafetyEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (done) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ChatsInviteReferralBanner(
    currentUserId: String,
    userProfile: UserProfile?,
    staffTier: StaffTier,
    deviceTrialAlreadyClaimed: Boolean,
    nowMillis: Long,
    incomingReferral: ReferralRecord?,
    onRedeemReferralCode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val vox = VoxTheme.colors
    val myCode = remember(userProfile?.referralCode, currentUserId) {
        userProfile?.referralCode.orEmpty().ifBlank { generateReferralCode(currentUserId) }
    }
    var showInviteDialog by remember { mutableStateOf(false) }
    var codeDraft by remember { mutableStateOf("") }
    var copiedNotice by remember { mutableStateOf(false) }

    val hasPermanentOrPaidPro = userProfile?.hasPermanentOrPaidPro(staffTier, nowMillis) == true
    val isInviteTrialActive = !hasPermanentOrPaidPro && userProfile?.hasActiveInviteTrial(nowMillis) == true
    val trialCountdownBadge = if (isInviteTrialActive) {
        userProfile?.inviteTrialCountdownBadge(nowMillis)
    } else {
        null
    }
    val isEligibleForOneTimeTrial = !hasPermanentOrPaidPro &&
        userProfile?.companySubAccount != true &&
        userProfile?.hasClaimedInviteTrial != true &&
        !deviceTrialAlreadyClaimed

    fun launchShareSheet() {
        val inviteLink = "vox://invite?code=$myCode"
        val shareBody = "Join me on VOX! Tap $inviteLink or enter my invite code $myCode in Profile → VIP & Perks → Rewards!"
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareBody)
        }
        runCatching {
            context.startActivity(Intent.createChooser(shareIntent, "Share VOX Invite"))
        }
    }

    val accentColor = MaterialTheme.colorScheme.primary
    val borderColor = if (isEligibleForOneTimeTrial || isInviteTrialActive) {
        accentColor.copy(alpha = 0.34f)
    } else {
        vox.cardBorder
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = vox.cardSurface,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClickLabel = "Open invite options") { showInviteDialog = true }
            .testTag("chats_invite_referral_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CardGiftcard,
                    contentDescription = stringResource(R.string.invite_banner_title),
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.invite_banner_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!trialCountdownBadge.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = accentColor.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.32f)),
                            modifier = Modifier.testTag("chats_invite_trial_countdown_badge")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = trialCountdownBadge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = accentColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                when {
                    isEligibleForOneTimeTrial -> {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                            modifier = Modifier.testTag("chats_invite_trial_eligible_pill")
                        ) {
                            Text(
                                text = stringResource(R.string.invite_trial_eligible_subtitle),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                    isInviteTrialActive -> {
                        Text(
                            text = stringResource(R.string.invite_trial_active_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("chats_invite_trial_active_text")
                        )
                    }
                    else -> {
                        Text(
                            text = stringResource(R.string.invite_standard_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("chats_invite_standard_text")
                        )
                    }
                }
            }

            Button(
                onClick = { launchShareSheet() },
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("chats_invite_share_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = "Share invite",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = stringResource(R.string.invite_action_share),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    maxLines = 1
                )
            }
        }
    }

    if (showInviteDialog) {
        AlertDialog(
            onDismissRequest = { showInviteDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.invite_dialog_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (isEligibleForOneTimeTrial) {
                        Text(
                            text = stringResource(R.string.invite_trial_eligible_subtitle),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = accentColor
                        )
                    } else if (!trialCountdownBadge.isNullOrBlank()) {
                        Text(
                            text = "$trialCountdownBadge — ${stringResource(R.string.invite_trial_active_subtitle)}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = accentColor
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.invite_standard_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Your Invite Code",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = myCode,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = FontFamily.Monospace
                                    ),
                                    color = accentColor
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    clipboard?.setPrimaryClip(ClipData.newPlainText("VOX Invite Code", myCode))
                                    copiedNotice = true
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("chats_invite_dialog_copy_button")
                            ) {
                                Text(if (copiedNotice) "Copied!" else "Copy")
                            }
                        }
                    }

                    if (incomingReferral == null) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            text = "Have a friend's invite code?",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = codeDraft,
                                onValueChange = { codeDraft = it.uppercase().take(24) },
                                placeholder = { Text("VOX-XXXXXX") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("chats_invite_dialog_redeem_input")
                            )
                            Button(
                                onClick = {
                                    if (codeDraft.trim().length >= 4) {
                                        onRedeemReferralCode(codeDraft.trim())
                                        codeDraft = ""
                                        showInviteDialog = false
                                    }
                                },
                                enabled = codeDraft.trim().length >= 4,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("chats_invite_dialog_redeem_button")
                            ) {
                                Text("Apply")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showInviteDialog = false
                        launchShareSheet()
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("chats_invite_dialog_share_button")
                ) {
                    Text("Share Link")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showInviteDialog = false },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Close")
                }
            }
        )
    }
}
