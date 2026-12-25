package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DirectThread
import com.example.data.DirectoryEntry
import com.example.data.ParticipantRole
import com.example.data.PresenceStatus
import com.example.data.RoomCoverKey
import com.example.data.SafetyReport
import com.example.data.StaffTier
import com.example.ui.theme.AdminNameRedDark
import com.example.ui.theme.AdminNameRedLight
import com.example.ui.theme.BusinessNameGoldDark
import com.example.ui.theme.BusinessNameGoldLight
import com.example.ui.theme.ElectricIndigoBright
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.PresenceOfflineRed
import com.example.ui.theme.PresenceOnlineGreen
import com.example.ui.theme.RoomLeaderPurpleDark
import com.example.ui.theme.RoomLeaderPurpleLight
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SupportNameGreenDark
import com.example.ui.theme.SupportNameGreenLight
import com.example.ui.theme.UserNameBlueDark
import com.example.ui.theme.UserNameBlueLight
import com.example.ui.theme.VipProNamePurpleDark
import com.example.ui.theme.VipProNamePurpleLight
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxBadgeTokens
import com.example.ui.theme.VoxTheme
import com.example.ui.theme.readableOnCurrentTheme
import com.google.firebase.Timestamp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Locale

@DrawableRes
fun coverDrawableRes(coverKey: RoomCoverKey): Int = when (coverKey) {
    RoomCoverKey.HERO -> R.drawable.img_lounge_hero_1795298732457
    RoomCoverKey.MUSIC -> R.drawable.img_room_music_1795298732623
    RoomCoverKey.TECH -> R.drawable.img_room_tech_1795298732795
    RoomCoverKey.DEBATE -> R.drawable.img_room_debate_1795298731646
}

/**
 * App-wide CompositionLocal providing the set of user IDs who currently have an active
 * VoxStage Pro ($9.99/mo) membership so usernames render in Blue everywhere automatically.
 */
val LocalProUserIds = compositionLocalOf<Set<String>> { emptySet() }

/**
 * App-wide CompositionLocal mapping userId -> neon spotlight hex color for users who
 * currently have an active 24-Hour Spotlight Frame (5 pts).
 */
val LocalSpotlightFrameByUserId = compositionLocalOf<Map<String, String>> { emptyMap() }

/**
 * App-wide CompositionLocal mapping userId -> custom username hex color (#RRGGBB)
 * configured by an App Admin using Custom Identity Disguise.
 */
val LocalCustomNameColors = compositionLocalOf<Map<String, String>> { emptyMap() }

/**
 * App-wide CompositionLocal containing user IDs that currently have an active VIP badge
 * (either via VIP Pro membership or via a 7-day Minute Pack VIP Badge perk).
 */
val LocalVipBadgeUserIds = compositionLocalOf<Set<String>> { emptySet() }

/**
 * Legacy CompositionLocal retained for source compatibility; always empty since Business accounts were removed.
 */
val LocalBusinessUserIds = compositionLocalOf<Set<String>> { emptySet() }

/**
 * App-wide CompositionLocal indicating whether the currently signed-in viewer is
 * an App Admin or Support Staff member.
 */
val LocalViewerIsStaff = compositionLocalOf<Boolean> { false }

/**
 * Staff/Admin-only CompositionLocal containing user IDs that currently have at least one OPEN safety report.
 * Always empty for regular non-staff users.
 */
val LocalOpenReportedUserIds = compositionLocalOf<Set<String>> { emptySet() }

/**
 * Staff/Admin-only CompositionLocal mapping targetUserId -> list of OPEN SafetyReports for quick inspection.
 * Always empty for regular non-staff users.
 */
val LocalOpenSafetyReportsByUserId = compositionLocalOf<Map<String, List<SafetyReport>>> { emptyMap() }

/**
 * App-wide CompositionLocal mapping userId -> latest live display name from userDirectory
 * (+ current UserProfile / allUsers) so Compose UI surfaces recompose immediately when any
 * user changes their display name.
 */
val LocalLiveDisplayNamesByUserId = compositionLocalOf<Map<String, String>> { emptyMap() }

/**
 * App-wide CompositionLocal containing user IDs of App Admins who currently have an active
 * Custom Identity Disguise. Whenever a userId is in this set, real Admin identity cues
 * (ADMIN badge, red admin color, profile photo, spotlight frame, real profile data) are hidden.
 */
val LocalDisguisedAdminUserIds = compositionLocalOf<Set<String>> { emptySet() }

/**
 * App-wide CompositionLocal mapping userId -> effective displayed StaffTier (resolving disguised
 * admins to regular USER or chosen non-Admin disguise tier).
 */
val LocalEffectiveStaffTiersByUserId = compositionLocalOf<Map<String, StaffTier>> { emptyMap() }

/**
 * Optional surface-brightness override for user badges and colored usernames when rendered
 * over a dark canvas/scrim (e.g., Lockscreen dark presets, Story photo scrims, Reels, or
 * vivid gradient PTT paddles) while the active app theme is Light, or vice versa.
 */
val LocalBadgeOnDarkSurface = compositionLocalOf<Boolean?> { null }

@Composable
fun resolveLiveDisplayName(userId: String?, fallback: String): String {
    if (userId.isNullOrBlank()) return fallback
    val live = LocalLiveDisplayNamesByUserId.current[userId]?.trim()
        ?: com.example.data.LiveDisplayNameRegistry.resolveOrNull(userId)
    return if (!live.isNullOrBlank()) live else fallback
}

/**
 * Draws a crisp red borderline around a username ONLY when:
 * 1) The signed-in viewer is Support Staff or App Admin (`LocalViewerIsStaff.current == true`), AND
 * 2) That user currently has at least one OPEN safety report (`userId in LocalOpenReportedUserIds.current`).
 * Regular users never see this border.
 */
@Composable
fun Modifier.openReportUsernameBorder(userId: String?): Modifier {
    val showRedBorder = LocalViewerIsStaff.current &&
        !userId.isNullOrBlank() &&
        userId in LocalOpenReportedUserIds.current
    return if (showRedBorder) {
        this
            .border(1.5.dp, LiveCoral, RoundedCornerShape(6.dp))
            .background(LiveCoral.copy(alpha = 0.10f), RoundedCornerShape(6.dp))
            .padding(horizontal = 5.dp, vertical = 1.dp)
    } else {
        this
    }
}

@Composable
fun isBusinessGoldForStaff(
    userId: String? = null,
    isBusiness: Boolean = false
): Boolean = false

@Composable
fun usernameFontWeight(
    userId: String? = null,
    isBusiness: Boolean = false,
    defaultWeight: FontWeight = FontWeight.SemiBold
): FontWeight = defaultWeight

@Composable
fun resolveEffectiveStaffTier(
    tier: StaffTier,
    userId: String? = null
): StaffTier {
    val liveTier = if (!userId.isNullOrBlank()) LocalEffectiveStaffTiersByUserId.current[userId] else null
    return when {
        !userId.isNullOrBlank() && userId in LocalDisguisedAdminUserIds.current ->
            liveTier ?: StaffTier.USER
        tier != StaffTier.USER -> tier
        liveTier != null -> liveTier
        else -> StaffTier.USER
    }
}

@Composable
fun formatStaffPrefixedUsername(
    name: String,
    tier: StaffTier,
    userId: String? = null
): String {
    val effectiveTier = resolveEffectiveStaffTier(tier = tier, userId = userId)
    return if (
        (effectiveTier == StaffTier.ADMIN || effectiveTier == StaffTier.SUPPORT) &&
        name.isNotBlank() &&
        !name.startsWith("@")
    ) {
        "@$name"
    } else {
        name
    }
}

/**
 * Role & Membership-coded username colors across the entire app:
 * a. Staff roles keep standard styling (Red for Admin, Green for Support).
 * b. If an Admin has set a custom username color override (or Admin disguise color), display that color.
 * c. Otherwise, if the user is VIP Pro, display their username in purple (alongside the VIP badge).
 * d. Otherwise, use the default theme text color.
 */
@Composable
fun usernameColor(
    tier: StaffTier,
    isPro: Boolean = false,
    isRoomLeader: Boolean = false,
    userId: String? = null,
    isBusiness: Boolean = false
): Color {
    val effectiveTier = resolveEffectiveStaffTier(tier = tier, userId = userId)
    val isDark = LocalBadgeOnDarkSurface.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    if (effectiveTier == StaffTier.ADMIN) {
        return if (isDark) AdminNameRedDark else AdminNameRedLight
    }
    if (effectiveTier == StaffTier.SUPPORT) {
        return if (isDark) SupportNameGreenDark else SupportNameGreenLight
    }
    val customHex = userId?.let { LocalCustomNameColors.current[it] }
    if (!customHex.isNullOrBlank()) {
        return parseHexColor(customHex).readableOnCurrentTheme()
    }
    val isVipPro = !userId.isNullOrBlank() && userId in LocalVipBadgeUserIds.current
    if (isVipPro) {
        return if (isDark) VipProNamePurpleDark else VipProNamePurpleLight
    }
    return if (LocalBadgeOnDarkSurface.current == true) Color.White else MaterialTheme.colorScheme.onSurface
}

data class StyledParticipantTitleItem(
    val userId: String = "",
    val displayName: String,
    val fallbackTier: StaffTier = StaffTier.USER
)

/**
 * Builds an [AnnotatedString] listing group DM participants where each member receives their
 * individual username color (Admin Red, Support Green, Admin-assigned custom color, VIP Pro Purple,
 * or [defaultColor]) and the `@` staff prefix for Admins and Support staff.
 */
@Composable
fun buildGroupParticipantsAnnotatedTitle(
    participants: List<StyledParticipantTitleItem>,
    defaultColor: Color = if (LocalBadgeOnDarkSurface.current == true) Color.White else MaterialTheme.colorScheme.onSurface,
    separatorColor: Color = defaultColor.copy(alpha = 0.72f),
    separator: String = ", ",
    pairSeparator: String = separator,
    maxDisplayed: Int = 3,
    totalOtherCount: Int = participants.size,
    fallbackText: String = "Group Chat"
): AnnotatedString {
    val customColors = LocalCustomNameColors.current
    val vipIds = LocalVipBadgeUserIds.current
    val seenKeys = LinkedHashSet<String>()
    val deduped = buildList {
        participants.forEach { item ->
            val cleanUid = item.userId.trim()
            val liveName = resolveLiveDisplayName(cleanUid.ifBlank { null }, item.displayName).trim()
            if (liveName.isBlank()) return@forEach
            val dedupeKey = if (cleanUid.isNotBlank()) "uid:$cleanUid" else "name:${liveName.lowercase()}"
            if (seenKeys.add(dedupeKey)) {
                add(item.copy(userId = cleanUid, displayName = liveName))
            }
        }
    }
    if (deduped.isEmpty()) {
        return buildAnnotatedString {
            withStyle(SpanStyle(color = defaultColor)) {
                append(fallbackText)
            }
        }
    }

    val visible = deduped.take(maxDisplayed.coerceAtLeast(1))
    val overflowCount = (totalOtherCount.coerceAtLeast(deduped.size) - visible.size).coerceAtLeast(0)
    val joiner = if (visible.size == 2 && overflowCount == 0) pairSeparator else separator

    val resolvedEntries = visible.map { item ->
        val uidOrNull = item.userId.ifBlank { null }
        val effectiveTier = resolveEffectiveStaffTier(tier = item.fallbackTier, userId = uidOrNull)
        val formattedName = formatStaffPrefixedUsername(
            name = item.displayName,
            tier = effectiveTier,
            userId = uidOrNull
        )
        val hasSpecialColor = effectiveTier.isStaff() ||
            (uidOrNull != null && (!customColors[uidOrNull].isNullOrBlank() || uidOrNull in vipIds))
        val color = if (hasSpecialColor) {
            usernameColor(tier = effectiveTier, userId = uidOrNull)
        } else {
            defaultColor
        }
        Triple(formattedName, color, effectiveTier.isStaff())
    }

    return buildAnnotatedString {
        resolvedEntries.forEachIndexed { index, (formattedName, color, isStaff) ->
            if (index > 0) {
                withStyle(SpanStyle(color = separatorColor, fontWeight = FontWeight.Medium)) {
                    append(joiner)
                }
            }
            withStyle(
                SpanStyle(
                    color = color,
                    fontWeight = if (isStaff) FontWeight.Bold else null
                )
            ) {
                append(formattedName)
            }
        }
        if (overflowCount > 0) {
            withStyle(SpanStyle(color = separatorColor, fontWeight = FontWeight.Medium)) {
                append(" +$overflowCount")
            }
        }
    }
}

@Composable
fun buildDirectThreadGroupTitleAnnotated(
    thread: DirectThread,
    currentUserId: String,
    directoryByUid: Map<String, DirectoryEntry> = emptyMap(),
    friendNicknames: Map<String, String> = emptyMap(),
    defaultColor: Color = if (LocalBadgeOnDarkSurface.current == true) Color.White else MaterialTheme.colorScheme.onSurface,
    separator: String = ", ",
    pairSeparator: String = separator,
    maxDisplayed: Int = 3
): AnnotatedString {
    if (thread.hasCustomGroupTitle(currentUserId)) {
        return buildAnnotatedString {
            withStyle(SpanStyle(color = defaultColor)) {
                append(thread.groupName.trim())
            }
        }
    }
    val candidateIds = thread.otherGroupParticipantIds(currentUserId)
    val participants = candidateIds.mapNotNull { pid ->
        val dirEntry = directoryByUid[pid]
        val rawName = dirEntry?.effectiveDisplayName()?.trim()?.takeIf { it.isNotBlank() }
            ?: thread.resolveParticipantName(pid).trim()
        if (rawName.isBlank()) return@mapNotNull null
        val displayName = com.example.notifications.FriendCustomizationPrefs.resolveDisplayName(
            nicknamesMap = friendNicknames,
            friendUserId = pid,
            fallbackName = rawName
        )
        val fallbackTier = when {
            dirEntry != null && dirEntry.isAdminIdentityDisguised() -> dirEntry.tierEnum()
            dirEntry != null && dirEntry.tierEnum() != StaffTier.USER -> dirEntry.tierEnum()
            pid == thread.userAId -> StaffTier.fromRaw(thread.userATier)
            pid == thread.userBId -> StaffTier.fromRaw(thread.userBTier)
            else -> StaffTier.USER
        }
        StyledParticipantTitleItem(
            userId = pid,
            displayName = displayName,
            fallbackTier = fallbackTier
        )
    }
    return buildGroupParticipantsAnnotatedTitle(
        participants = participants,
        defaultColor = defaultColor,
        separator = separator,
        pairSeparator = pairSeparator,
        maxDisplayed = maxDisplayed,
        totalOtherCount = candidateIds.size,
        fallbackText = "Group Chat (${thread.participantIds.size})"
    )
}

@Composable
private fun resolveSurfaceBadgeTokens(
    themeTokens: VoxBadgeTokens,
    darkFallback: VoxBadgeTokens,
    lightFallback: VoxBadgeTokens
): VoxBadgeTokens {
    val overrideDark = LocalBadgeOnDarkSurface.current ?: return themeTokens
    val themeIsDark = VoxTheme.colors.isDark
    return when {
        overrideDark == themeIsDark -> themeTokens
        overrideDark -> darkFallback
        else -> lightFallback
    }
}

@Composable
private fun resolvedAdminBadgeTokens(): VoxBadgeTokens = resolveSurfaceBadgeTokens(
    themeTokens = VoxTheme.colors.adminBadge,
    darkFallback = VoxBadgeTokens(
        container = Color(0xFF3A1021).copy(alpha = 0.86f),
        border = AdminNameRedDark.copy(alpha = 0.80f),
        content = Color(0xFFFF8AA2)
    ),
    lightFallback = VoxBadgeTokens(
        container = Color(0xFFFCE3EB),
        border = Color(0xFFE07094),
        content = Color(0xFFB81D4F)
    )
)

@Composable
private fun resolvedSupportBadgeTokens(): VoxBadgeTokens = resolveSurfaceBadgeTokens(
    themeTokens = VoxTheme.colors.supportBadge,
    darkFallback = VoxBadgeTokens(
        container = Color(0xFF0A3323).copy(alpha = 0.86f),
        border = SupportNameGreenDark.copy(alpha = 0.78f),
        content = Color(0xFF5CF2A8)
    ),
    lightFallback = VoxBadgeTokens(
        container = Color(0xFFDEF7EB),
        border = Color(0xFF56C293),
        content = Color(0xFF0A7346)
    )
)

@Composable
private fun resolvedVipBadgeTokens(): VoxBadgeTokens = resolveSurfaceBadgeTokens(
    themeTokens = VoxTheme.colors.streakBadge,
    darkFallback = VoxBadgeTokens(
        container = Color(0xFF3B2806).copy(alpha = 0.88f),
        border = Color(0xFFFBBF24).copy(alpha = 0.82f),
        content = Color(0xFFFDE68A)
    ),
    lightFallback = VoxBadgeTokens(
        container = Color(0xFFFEF0CE),
        border = Color(0xFFE3A72B),
        content = Color(0xFF965500)
    )
)

@Composable
private fun resolvedProBadgeTokens(): VoxBadgeTokens {
    val primary = MaterialTheme.colorScheme.primary
    return resolveSurfaceBadgeTokens(
        themeTokens = VoxTheme.colors.proBadge,
        darkFallback = VoxBadgeTokens(
            container = Color(0xFF142447).copy(alpha = 0.88f),
            border = lerp(primary, Color(0xFF60A5FA), 0.45f).copy(alpha = 0.85f),
            content = Color(0xFFDBEAFE)
        ),
        lightFallback = VoxBadgeTokens(
            container = lerp(primary, Color.White, 0.84f),
            border = primary.copy(alpha = 0.62f),
            content = lerp(primary, Color(0xFF0B0D18), 0.30f)
        )
    )
}

@Composable
fun BusinessAccountBadge(
    tier: StaffTier = StaffTier.USER,
    modifier: Modifier = Modifier
) {
    if (tier.isStaff()) return
    val badge = resolvedVipBadgeTokens()
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = badge.container,
        border = BorderStroke(1.dp, badge.border)
    ) {
        Text(
            text = "BUSINESS",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = badge.content,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun ProMemberBadge(
    tier: StaffTier = StaffTier.USER,
    modifier: Modifier = Modifier
) {
    if (tier.isStaff()) return
    val badge = resolvedProBadgeTokens()
    Surface(
        modifier = modifier.testTag("pro_member_badge"),
        shape = RoundedCornerShape(999.dp),
        color = badge.container,
        border = BorderStroke(1.dp, badge.border)
    ) {
        Text(
            text = "PRO",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = badge.content,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun VipProfileBadge(
    tier: StaffTier = StaffTier.USER,
    modifier: Modifier = Modifier
) {
    if (tier.isStaff()) return
    val badge = resolvedVipBadgeTokens()
    Surface(
        modifier = modifier.testTag("vip_profile_badge"),
        shape = RoundedCornerShape(999.dp),
        color = badge.container,
        border = BorderStroke(1.dp, badge.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.WorkspacePremium,
                contentDescription = "VIP Pro badge",
                tint = badge.content,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = "VIP PRO",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = badge.content,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun VipInlineBadge(modifier: Modifier = Modifier) {
    val badge = resolvedVipBadgeTokens()
    Surface(
        modifier = modifier.testTag("vip_inline_badge"),
        shape = RoundedCornerShape(999.dp),
        color = badge.container,
        border = BorderStroke(1.dp, badge.border)
    ) {
        Text(
            text = "VIP",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = badge.content,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun StaffTierBadge(
    tier: StaffTier,
    modifier: Modifier = Modifier,
    userId: String? = null,
    showMembershipBadge: Boolean = true,
    isVipFallback: Boolean = false,
    isProFallback: Boolean = false
) {
    val effectiveTier = when {
        !userId.isNullOrBlank() && userId in LocalDisguisedAdminUserIds.current ->
            LocalEffectiveStaffTiersByUserId.current[userId] ?: StaffTier.USER
        tier == StaffTier.USER && !userId.isNullOrBlank() ->
            LocalEffectiveStaffTiersByUserId.current[userId] ?: StaffTier.USER
        else -> tier
    }
    if (effectiveTier == StaffTier.USER) {
        if (showMembershipBadge) {
            val isVip = (!userId.isNullOrBlank() && userId in LocalVipBadgeUserIds.current) || isVipFallback
            val isPro = (!userId.isNullOrBlank() && userId in LocalProUserIds.current) || isProFallback
            when {
                isVip -> VipInlineBadge(modifier = modifier)
                isPro -> ProMemberBadge(tier = effectiveTier, modifier = modifier)
            }
        }
        return
    }
    // Admin and Support text badges/pills are intentionally omitted app-wide;
    // role identity is conveyed via red/green username and @ styling.
}

fun parseHexColor(hex: String, fallback: Color = ElectricIndigoBright): Color {
    return try {
        val clean = hex.removePrefix("#")
        if (clean.length == 6) {
            Color(android.graphics.Color.parseColor("#$clean"))
        } else fallback
    } catch (_: Exception) {
        fallback
    }
}

fun formatTimestampShort(ts: Timestamp?): String {
    val date = (ts ?: Timestamp.now()).toDate()
    val formatter = SimpleDateFormat("h:mm a", Locale.getDefault())
    return formatter.format(date)
}

@Composable
fun LivePulseBadge(
    label: String = "LIVE",
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = LiveCoral
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = alpha))
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun RolePillBadge(
    role: ParticipantRole,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val purpleTint = if (isDark) RoomLeaderPurpleDark else RoomLeaderPurpleLight
    val (bg, fg) = when (role) {
        ParticipantRole.HOST -> purpleTint.copy(alpha = 0.22f) to purpleTint
        ParticipantRole.MODERATOR -> purpleTint.copy(alpha = 0.18f) to purpleTint
        ParticipantRole.SPEAKER -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) to MaterialTheme.colorScheme.primary
        ParticipantRole.LISTENER -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(0.8.dp, fg.copy(alpha = 0.32f))
    ) {
        Text(
            text = role.label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun SafetyTagChip(
    icon: ImageVector,
    text: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val readableTint = tint.readableOnCurrentTheme()
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = readableTint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, readableTint.copy(alpha = 0.34f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = text,
                tint = readableTint,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = readableTint
            )
        }
    }
}

@Composable
fun SpeakingAvatarCircle(
    displayName: String,
    colorHex: String,
    speakingLevel: Float,
    micActive: Boolean,
    size: Dp = 56.dp,
    photoBase64: String = "",
    modifier: Modifier = Modifier,
    userId: String? = null,
    spotlightColorHex: String? = null
) {
    val isDisguisedAdmin = !userId.isNullOrBlank() && userId in LocalDisguisedAdminUserIds.current
    val effectivePhotoBase64 = if (isDisguisedAdmin) "" else photoBase64
    val accent = parseHexColor(colorHex)
    val spotlightMap = LocalSpotlightFrameByUserId.current
    val resolvedSpotlightHex = if (isDisguisedAdmin) {
        null
    } else {
        spotlightColorHex?.takeIf { it.isNotBlank() }
            ?: userId?.let { spotlightMap[it] }?.takeIf { it.isNotBlank() }
    }
    val hasSpotlight = !resolvedSpotlightHex.isNullOrBlank()
    val themePrimary = MaterialTheme.colorScheme.primary
    val spotlightColor = remember(resolvedSpotlightHex, themePrimary) {
        if (resolvedSpotlightHex != null) parseHexColor(resolvedSpotlightHex, themePrimary) else themePrimary
    }

    val ringColor = if (micActive && speakingLevel > 0.04f) {
        themePrimary
    } else if (micActive) {
        themePrimary.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val ringWidth = if (micActive && speakingLevel > 0.06f) {
        (2.5f + speakingLevel * 2.5f).dp
    } else {
        2.dp
    }
    val initials = displayName.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "?" }
    val photoBitmap = rememberBase64ImageBitmap(effectivePhotoBase64)

    val spotlightModifier = if (hasSpotlight) {
        val infiniteTransition = rememberInfiniteTransition(label = "spotlight_frame")
        val sweepAngle by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "spotlight_rotation"
        )
        val glowPulse by infiniteTransition.animateFloat(
            initialValue = 0.52f,
            targetValue = 0.96f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "spotlight_pulse"
        )
        val hotCore = lerp(spotlightColor, Color.White, 0.52f)
        val deepEdge = lerp(spotlightColor, Color.Black, 0.12f)
        Modifier.drawBehind {
            val haloRadius = (this.size.minDimension / 2f) + 5.dp.toPx()
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        spotlightColor.copy(alpha = 0.58f * glowPulse),
                        spotlightColor.copy(alpha = 0.22f * glowPulse),
                        Color.Transparent
                    ),
                    center = center,
                    radius = haloRadius
                ),
                radius = haloRadius,
                center = center
            )
            val strokePx = if (size >= 52.dp) 3.dp.toPx() else 2.4.dp.toPx()
            rotate(degrees = sweepAngle, pivot = center) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            spotlightColor,
                            hotCore,
                            spotlightColor,
                            deepEdge,
                            hotCore,
                            spotlightColor
                        ),
                        center = center
                    ),
                    radius = (this.size.minDimension / 2f) - (strokePx / 2f),
                    style = Stroke(width = strokePx)
                )
            }
        }
    } else {
        Modifier.border(ringWidth, ringColor, CircleShape)
    }

    Box(
        modifier = modifier
            .size(size)
            .then(spotlightModifier)
            .padding(
                if (hasSpotlight) {
                    if (size >= 52.dp) 4.dp else 3.dp
                } else {
                    if (photoBitmap != null) 3.dp else 4.dp
                }
            )
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.24f)),
        contentAlignment = Alignment.Center
    ) {
        if (photoBitmap != null) {
            Image(
                bitmap = photoBitmap,
                contentDescription = "$displayName profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initials,
                style = if (size >= 52.dp) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
                color = accent.readableOnCurrentTheme()
            )
        }
    }
}

/**
 * Mutual DM "Talk Streak" badge shown beside friends whenever both users have exchanged
 * at least one PTT clip or message for 3+ consecutive days.
 */
@Composable
fun TalkStreakBadge(
    streakDays: Int,
    expiringToday: Boolean = false,
    compact: Boolean = false,
    isRewardDm: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (streakDays < 3) return
    val vox = VoxTheme.colors
    val badge = if (isRewardDm) vox.supportBadge else vox.streakBadge
    val flameTint = if (expiringToday) LiveCoral else ModAmber
    val towerTint = badge.content
    val a11yText = buildString {
        append("$streakDays-day mutual Talk Streak")
        if (isRewardDm) append(". Active reward-earning DM (1 DM limit)")
        if (expiringToday) append(". Send a message or PTT clip today to keep it alive")
    }

    Surface(
        modifier = modifier.semantics { contentDescription = a11yText },
        shape = RoundedCornerShape(999.dp),
        color = badge.container,
        border = BorderStroke(1.dp, if (expiringToday && !isRewardDm) LiveCoral.copy(alpha = 0.65f) else badge.border)
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 9.dp,
                vertical = if (compact) 2.dp else 3.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.LocalFireDepartment,
                contentDescription = null,
                tint = flameTint,
                modifier = Modifier.size(if (compact) 13.dp else 14.dp)
            )
            Icon(
                imageVector = Icons.Rounded.CellTower,
                contentDescription = null,
                tint = towerTint,
                modifier = Modifier.size(if (compact) 11.dp else 12.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = if (expiringToday && !compact) "${streakDays}d • Talk today" else "${streakDays}d",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = badge.content
            )
            if (isRewardDm) {
                Spacer(modifier = Modifier.width(3.dp))
                Icon(
                    imageVector = Icons.Rounded.Stars,
                    contentDescription = "Reward DM",
                    tint = badge.content,
                    modifier = Modifier.size(if (compact) 11.dp else 12.dp)
                )
            }
        }
    }
}

@Composable
fun VoiceWaveformBars(
    amplitude: Float,
    active: Boolean,
    barColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
        .width(44.dp)
        .height(18.dp)
) {
    Canvas(modifier = modifier) {
        val barCount = 5
        val gap = size.width * 0.08f
        val barWidth = (size.width - gap * (barCount - 1)) / barCount
        val weights = floatArrayOf(0.55f, 0.9f, 1.0f, 0.8f, 0.5f)
        for (i in 0 until barCount) {
            val factor = if (active) {
                (0.22f + amplitude.coerceIn(0f, 1f) * weights[i]).coerceIn(0.2f, 1f)
            } else {
                0.18f
            }
            val h = size.height * factor
            val left = i * (barWidth + gap)
            val top = (size.height - h) / 2f
            drawRoundRect(
                color = if (active) barColor else barColor.copy(alpha = 0.3f),
                topLeft = Offset(left, top),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

/**
 * High-contrast circular presence dot rendered beside usernames:
 * - Green when the user is online
 * - Red when the user is offline
 */
@Composable
fun OnlinePresenceDot(
    isOnline: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 10.dp
) {
    val dotColor = if (isOnline) PresenceOnlineGreen else PresenceOfflineRed
    val statusLabel = if (isOnline) "Online" else "Offline"
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(dotColor)
            .border(1.dp, MaterialTheme.colorScheme.surface, CircleShape)
            .semantics { contentDescription = statusLabel }
    )
}

/**
 * 3-state presence indicator dot:
 * - Online: Emerald Green
 * - Idle: Warm Amber
 * - Offline: Muted Red
 */
@Composable
fun PresenceStatusDot(
    status: PresenceStatus,
    modifier: Modifier = Modifier,
    size: Dp = 10.dp
) {
    val dotColor = when (status) {
        PresenceStatus.ONLINE -> PresenceOnlineGreen
        PresenceStatus.IDLE -> ModAmber
        PresenceStatus.OFFLINE -> PresenceOfflineRed
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(dotColor)
            .border(1.dp, MaterialTheme.colorScheme.surface, CircleShape)
            .semantics { contentDescription = status.label }
    )
}

/**
 * Periodic wall-clock tick so stale online indicators automatically transition to offline
 * if a peer loses network or force-closes the app without writing an offline event.
 */
@Composable
fun rememberPresenceClockMillis(intervalMs: Long = 30_000L): Long {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(intervalMs) {
        while (true) {
            delay(intervalMs)
            nowMillis = System.currentTimeMillis()
        }
    }
    return nowMillis
}
