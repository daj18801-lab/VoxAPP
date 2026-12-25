package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class GroupMemberPermission {
    PTT,
    VOICE_NOTE,
    TYPING,
    CALLING
}

/**
 * Global username rules:
 * - Maximum 10 characters long.
 * - Regular users (and non-admin edits) cannot include symbols (letters, numbers, and spaces only).
 * - App Admins may add symbols to a user's name (or their own) while staying within 10 characters.
 */
object UsernamePolicy {
    const val MAX_LENGTH: Int = 10
    val ADMIN_QUICK_SYMBOLS: List<String> = listOf("★", "✦", "⚡", "♛", "♦", "✓")

    fun isAllowedStandardChar(ch: Char): Boolean = ch.isLetterOrDigit() || ch == ' '

    fun containsSymbols(raw: String): Boolean = raw.any { !isAllowedStandardChar(it) }

    fun filterStandardInput(raw: String): String =
        raw.filter { isAllowedStandardChar(it) }.take(MAX_LENGTH)

    fun sanitizeForNewUser(raw: String, fallback: String = "VoxUser"): String {
        val cleaned = raw.trim()
            .filter { isAllowedStandardChar(it) }
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(MAX_LENGTH)
            .trim()
        return cleaned.ifBlank { fallback.take(MAX_LENGTH) }
    }

    fun validate(raw: String, allowSymbols: Boolean): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return "Username cannot be empty."
        if (trimmed.length > MAX_LENGTH) {
            return "Username cannot be more than $MAX_LENGTH characters long."
        }
        if (!allowSymbols && containsSymbols(trimmed)) {
            return "Username cannot contain symbols (letters and numbers only)."
        }
        return null
    }
}

enum class StaffTier(val label: String) {
    USER("User"),
    SUPPORT("Support"),
    ADMIN("Admin");

    fun isStaff(): Boolean = this == SUPPORT || this == ADMIN
    fun isAdmin(): Boolean = this == ADMIN

    companion object {
        fun fromRaw(raw: String?): StaffTier {
            val clean = raw?.trim().orEmpty()
            if (clean.isEmpty()) return USER
            return entries.firstOrNull { it.name.equals(clean, ignoreCase = true) } ?: USER
        }
    }
}

data class StaffCapabilities(
    val tier: StaffTier = StaffTier.USER,
    val canEnterInvisible: Boolean = false
) {
    val isAdmin: Boolean get() = tier == StaffTier.ADMIN
    val isSupport: Boolean get() = tier == StaffTier.SUPPORT
    val isStaff: Boolean get() = tier.isStaff()
    val effectiveCanEnterInvisible: Boolean get() = isAdmin || (isSupport && canEnterInvisible)
}

enum class AlertSeverity(val label: String) {
    INFO("Info"),
    WARNING("Warning"),
    URGENT("Urgent");

    companion object {
        fun fromRaw(raw: String?): AlertSeverity =
            entries.firstOrNull { it.name == raw } ?: WARNING
    }
}

enum class RoomCategory(val label: String) {
    VOICE_VIDEO("Voice & Video"),
    MUSIC("Music & Jam"),
    TECH("Tech & Dev"),
    LOUNGE("Lounge & Talk"),
    GAMING("Gaming"),
    LANGUAGE("Languages"),
    SAFE_SPACE("Safe Space");

    companion object {
        fun fromRaw(raw: String): RoomCategory =
            entries.firstOrNull { it.name == raw } ?: VOICE_VIDEO
    }
}

enum class RoomCoverKey(val label: String) {
    HERO("Neon Waves"),
    MUSIC("Acoustic Studio"),
    TECH("Broadcast Desk"),
    DEBATE("Roundtable");

    companion object {
        fun fromRaw(raw: String): RoomCoverKey =
            entries.firstOrNull { it.name == raw } ?: HERO
    }
}

enum class RoomVisibility(val label: String) {
    PUBLIC("Public"),
    PRIVATE("Private");

    companion object {
        fun fromRaw(raw: String): RoomVisibility =
            entries.firstOrNull { it.name == raw } ?: PUBLIC
    }
}

enum class RoomStatus {
    LIVE,
    CLOSED;

    companion object {
        fun fromRaw(raw: String): RoomStatus =
            entries.firstOrNull { it.name == raw } ?: LIVE
    }
}

enum class ParticipantRole(val label: String) {
    HOST("Room Admin"),
    MODERATOR("Co-Admin"),
    SPEAKER("Speaker"),
    LISTENER("Listener");

    companion object {
        fun fromRaw(raw: String): ParticipantRole =
            entries.firstOrNull { it.name == raw } ?: LISTENER
    }
}

enum class MessageType {
    TEXT,
    REACTION,
    MOD_NOTICE,
    JOIN_LEAVE;

    companion object {
        fun fromRaw(raw: String): MessageType =
            entries.firstOrNull { it.name == raw } ?: TEXT
    }
}

enum class ModActionType(val label: String) {
    MUTE("Muted user"),
    UNMUTE("Unmuted user"),
    BOUNCE("Bounced from room (24h)"),
    UNBOUNCE("Removed 24h room bounce"),
    KICK("Kicked from room"),
    SUSPEND("Suspended user"),
    BAN("Banned user"),
    UNBAN("Unbanned user"),
    DELETE_MSG("Redacted message"),
    AUTO_MOD("Auto-Mod triggered"),
    LOCK_ROOM("Toggled room lock"),
    PIN_LOCK("Updated 4-digit room PIN"),
    STAGE_MUTE("Toggled stage mic lock"),
    PROMOTE_MOD("Added Room Co-Admin"),
    DEMOTE_MOD("Removed Room Co-Admin"),
    SEND_ALERT("Sent alert"),
    STAFF_ROLE("Updated staff role"),
    EDIT_USER("Edited user"),
    EDIT_ROOM("Edited room details"),
    CLOSE_ROOM("Closed room"),
    SETTINGS("Updated safety settings");

    companion object {
        fun fromRaw(raw: String): ModActionType =
            entries.firstOrNull { it.name == raw } ?: SETTINGS
    }
}

enum class ReportCategory(val label: String) {
    HARASSMENT("Harassment"),
    HATE_SPEECH("Hate Speech"),
    SPAM_SCAM("Spam or Scam"),
    INAPPROPRIATE_MEDIA("Inappropriate Video/Audio"),
    IMPERSONATION("Impersonation"),
    OTHER("Other Safety Issue");

    companion object {
        fun fromRaw(raw: String): ReportCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class ReportStatus(val label: String) {
    OPEN("Open"),
    RESOLVED("Resolved"),
    DISMISSED("Dismissed");

    companion object {
        fun fromRaw(raw: String): ReportStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class DmPolicy(val label: String, val subtitle: String) {
    OPEN("Allow Private Messages", "Anyone can send you private messages"),
    FRIENDS_ONLY("Friends Only", "Only accepted friends can send you private messages"),
    PAID("Paid Only (\$5 Lock)", "Users pay \$5 (you earn +1 usable point per user; 10 pts = Pro) — kick anytime"),
    DISABLED("Turn Off Private Messages", "No one can start a private chat with you");

    companion object {
        fun fromRaw(raw: String?): DmPolicy =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class PttThemeStyle(
    val id: String,
    val label: String,
    val subtitle: String,
    val pricePoints: Long,
    val standbyColorHex: String,
    val liveColorHex: String,
    val ringGlowHex: String,
    val hasPulseRing: Boolean
) {
    CLASSIC(
        id = "CLASSIC",
        label = "Classic Emerald",
        subtitle = "Clean green standby & crimson live",
        pricePoints = 0L,
        standbyColorHex = "#10B981",
        liveColorHex = "#EF4444",
        ringGlowHex = "#34D399",
        hasPulseRing = false
    ),
    NEON_MAGENTA(
        id = "NEON_MAGENTA",
        label = "Neon Magenta Pulse",
        subtitle = "Electric magenta core with glowing pulse ring",
        pricePoints = 2L,
        standbyColorHex = "#EC4899",
        liveColorHex = "#F43F5E",
        ringGlowHex = "#F472B6",
        hasPulseRing = true
    ),
    TACTICAL_CYAN(
        id = "TACTICAL_CYAN",
        label = "Cyber Cyan Ring",
        subtitle = "Tactical cyan beacon with laser halo",
        pricePoints = 2L,
        standbyColorHex = "#06B6D4",
        liveColorHex = "#0EA5E9",
        ringGlowHex = "#22D3EE",
        hasPulseRing = true
    ),
    SOLAR_GOLD(
        id = "SOLAR_GOLD",
        label = "Solar Gold Halo",
        subtitle = "Luxury gold badge with radiant amber ring",
        pricePoints = 3L,
        standbyColorHex = "#F59E0B",
        liveColorHex = "#EA580C",
        ringGlowHex = "#FDE047",
        hasPulseRing = true
    ),
    ROYAL_PURPLE(
        id = "ROYAL_PURPLE",
        label = "Royal Purple Glow",
        subtitle = "Deep violet button with neon lavender aura",
        pricePoints = 3L,
        standbyColorHex = "#8B5CF6",
        liveColorHex = "#A855F7",
        ringGlowHex = "#C084FC",
        hasPulseRing = true
    ),
    INFERNO_CRIMSON(
        id = "INFERNO_CRIMSON",
        label = "Inferno Crimson Ring",
        subtitle = "Blazing ember core with high-energy pulse ring",
        pricePoints = 4L,
        standbyColorHex = "#DC2626",
        liveColorHex = "#F97316",
        ringGlowHex = "#FB7185",
        hasPulseRing = true
    );

    companion object {
        fun fromRaw(raw: String?): PttThemeStyle =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: CLASSIC
    }
}

enum class PttChirpStyle(
    val id: String,
    val label: String,
    val subtitle: String,
    val pricePoints: Long
) {
    STANDARD(
        id = "STANDARD",
        label = "Standard Click",
        subtitle = "Subtle built-in key-down / key-up tone",
        pricePoints = 0L
    ),
    ROGER_BEEP(
        id = "ROGER_BEEP",
        label = "Classic Roger Beep",
        subtitle = "Iconic walkie-talkie dual-beep confirmation",
        pricePoints = 2L
    ),
    TACTICAL_SQUAWK(
        id = "TACTICAL_SQUAWK",
        label = "Tactical Radio Squawk",
        subtitle = "Crisp static squelch burst & high chirp",
        pricePoints = 3L
    ),
    RETRO_POLICE(
        id = "RETRO_POLICE",
        label = "Dispatch 3-Tone Chirp",
        subtitle = "Classic three-step dispatch radio chime",
        pricePoints = 3L
    ),
    SCIFI_PULSE(
        id = "SCIFI_PULSE",
        label = "Sci-Fi Comms Pulse",
        subtitle = "Futuristic frequency-sweep communicator chirp",
        pricePoints = 4L
    );

    companion object {
        fun fromRaw(raw: String?): PttChirpStyle =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: STANDARD
    }
}

enum class UserSex(val label: String) {
    UNSPECIFIED("Not set"),
    MALE("Male"),
    FEMALE("Female");

    companion object {
        fun fromRaw(raw: String?): UserSex {
            val clean = raw?.trim().orEmpty()
            if (clean.isEmpty()) return UNSPECIFIED
            return when (clean.lowercase()) {
                "m", "male" -> MALE
                "f", "female" -> FEMALE
                else -> entries.firstOrNull { it.name.equals(clean, ignoreCase = true) } ?: UNSPECIFIED
            }
        }
    }
}

enum class AgeFilterRange(val label: String, val minAge: Int, val maxAge: Int) {
    ALL("Any Age", 0, 999),
    AGE_13_17("13–17", 13, 17),
    AGE_18_24("18–24", 18, 24),
    AGE_25_34("25–34", 25, 34),
    AGE_35_44("35–44", 35, 44),
    AGE_45_PLUS("45+", 45, 120);

    fun matches(age: Int): Boolean =
        if (this == ALL) true else age in minAge..maxAge
}

enum class PresenceStatus(val label: String) {
    ONLINE("Online"),
    IDLE("Idle"),
    OFFLINE("Offline");

    companion object {
        fun fromRaw(raw: String?): PresenceStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ONLINE
    }
}

fun formatAppTimeSpent(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    if (safe < 60L) return "${safe}s"
    val totalMinutes = safe / 60L
    val days = totalMinutes / (60L * 24L)
    val hours = (totalMinutes % (60L * 24L)) / 60L
    val minutes = totalMinutes % 60L
    return when {
        days > 0L && hours > 0L -> "${days}d ${hours}h"
        days > 0L -> "${days}d"
        hours > 0L && minutes > 0L -> "${hours}h ${minutes}m"
        hours > 0L -> "${hours}h"
        else -> "${minutes}m"
    }
}

fun formatLastSeenMinutesAgo(
    sinceMillis: Long,
    nowMillis: Long = System.currentTimeMillis()
): String {
    val diffMs = (nowMillis - sinceMillis).coerceAtLeast(0L)
    val minutes = diffMs / 60_000L
    val unit = if (minutes == 1L) "minute" else "minutes"
    return "last seen $minutes $unit ago"
}

fun formatLastSeenAgo(
    sinceMillis: Long,
    nowMillis: Long = System.currentTimeMillis()
): String {
    val diffMs = (nowMillis - sinceMillis).coerceAtLeast(0L)
    val minutes = diffMs / 60_000L
    return when {
        minutes < 1L -> "Last seen just now"
        minutes < 60L -> "Last seen ${minutes}m ago"
        minutes < 60L * 24L -> {
            val hours = minutes / 60L
            "Last seen ${hours}h ago"
        }
        minutes < 60L * 48L -> "Last seen Yesterday"
        else -> {
            val days = minutes / (60L * 24L)
            "Last seen ${days}d ago"
        }
    }
}

enum class ProTier(
    val label: String,
    val priceCents: Long,
    val priceLabel: String,
    val maxGroupDmMembers: Int,
    val secondaryGroupDmMembers: Int,
    val maxPrivateRoomUsers: Int,
    val playProductId: String,
    val pttMonthlyLimitMinutes: Int?,
    val voiceDailyLimitMinutes: Int?,
    val voiceMonthlyLimitMinutes: Int?,
    val videoDailyLimitMinutes: Int?,
    val videoMonthlyLimitMinutes: Int?,
    val hasUnlimitedStories: Boolean,
    val hasCustomAppThemes: Boolean,
    val hasHdMediaPriority: Boolean,
    val hasVipProfileBadge: Boolean,
    val maxAlwaysPttDms: Int,
    val voiceNoteMaxDurationSeconds: Int,
    val voiceNoteMonthlyLimit: Int?
) {
    FREE(
        label = "Free",
        priceCents = 0L,
        priceLabel = "$0",
        maxGroupDmMembers = 5,
        secondaryGroupDmMembers = 5,
        maxPrivateRoomUsers = 25,
        playProductId = "",
        pttMonthlyLimitMinutes = 1000,
        voiceDailyLimitMinutes = 30,
        voiceMonthlyLimitMinutes = 150,
        videoDailyLimitMinutes = 15,
        videoMonthlyLimitMinutes = null,
        hasUnlimitedStories = false,
        hasCustomAppThemes = false,
        hasHdMediaPriority = false,
        hasVipProfileBadge = false,
        maxAlwaysPttDms = 1,
        voiceNoteMaxDurationSeconds = 15,
        voiceNoteMonthlyLimit = 1000
    ),
    PRO(
        label = "VOX Pro",
        priceCents = 799L,
        priceLabel = "$7.99/mo",
        maxGroupDmMembers = 10,
        secondaryGroupDmMembers = 5,
        maxPrivateRoomUsers = 50,
        playProductId = "voxstage_pro_monthly",
        pttMonthlyLimitMinutes = null,
        voiceDailyLimitMinutes = 60,
        voiceMonthlyLimitMinutes = 600,
        videoDailyLimitMinutes = null,
        videoMonthlyLimitMinutes = 120,
        hasUnlimitedStories = true,
        hasCustomAppThemes = true,
        hasHdMediaPriority = false,
        hasVipProfileBadge = false,
        maxAlwaysPttDms = 3,
        voiceNoteMaxDurationSeconds = 60,
        voiceNoteMonthlyLimit = null
    ),
    VIP_PRO(
        label = "VIP Pro",
        priceCents = 1599L,
        priceLabel = "$15.99/mo",
        maxGroupDmMembers = 20,
        secondaryGroupDmMembers = 10,
        maxPrivateRoomUsers = 75,
        playProductId = "voxstage_vip_pro_monthly",
        pttMonthlyLimitMinutes = null,
        voiceDailyLimitMinutes = null,
        voiceMonthlyLimitMinutes = null,
        videoDailyLimitMinutes = null,
        videoMonthlyLimitMinutes = 500,
        hasUnlimitedStories = true,
        hasCustomAppThemes = true,
        hasHdMediaPriority = true,
        hasVipProfileBadge = true,
        maxAlwaysPttDms = 5,
        voiceNoteMaxDurationSeconds = 120,
        voiceNoteMonthlyLimit = null
    ),
    BUSINESS(
        label = "Business Account",
        priceCents = 9999L,
        priceLabel = "$99.99/mo",
        maxGroupDmMembers = 51,
        secondaryGroupDmMembers = 20,
        maxPrivateRoomUsers = 100,
        playProductId = "voxstage_business_monthly",
        pttMonthlyLimitMinutes = null,
        voiceDailyLimitMinutes = null,
        voiceMonthlyLimitMinutes = null,
        videoDailyLimitMinutes = null,
        videoMonthlyLimitMinutes = 500,
        hasUnlimitedStories = true,
        hasCustomAppThemes = true,
        hasHdMediaPriority = true,
        hasVipProfileBadge = true,
        maxAlwaysPttDms = 5,
        voiceNoteMaxDurationSeconds = 120,
        voiceNoteMonthlyLimit = null
    );

    fun isPaidPro(): Boolean = this != FREE

    fun maxCompanySubAccounts(): Int = 0

    fun transactionType(): PointTransactionType = when (this) {
        VIP_PRO -> PointTransactionType.VIP_PRO_MEMBERSHIP
        BUSINESS -> PointTransactionType.BUSINESS_MEMBERSHIP
        else -> PointTransactionType.PRO_MEMBERSHIP
    }

    companion object {
        fun fromRaw(raw: String?): ProTier {
            if (raw.equals("ELITE_PRO", ignoreCase = true) || raw.equals("BUSINESS", ignoreCase = true)) {
                return VIP_PRO
            }
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FREE
        }

        fun fromProductId(productId: String?): ProTier =
            entries.firstOrNull { it.playProductId.isNotEmpty() && it.playProductId == productId } ?: PRO

        fun requiredTierForGroupSize(memberCount: Int): ProTier = when {
            memberCount <= FREE.maxGroupDmMembers -> FREE
            memberCount <= PRO.maxGroupDmMembers -> PRO
            else -> VIP_PRO
        }

        fun requiredTierForPrivateRoomSize(userCount: Int): ProTier = when {
            userCount <= FREE.maxPrivateRoomUsers -> FREE
            userCount <= PRO.maxPrivateRoomUsers -> PRO
            else -> VIP_PRO
        }
    }
}

/**
 * Allows the App Owner Administrator to toggle between account perspectives
 * (Admin, Support Staff, Free, VOX Pro, VIP Pro) to inspect each
 * membership UI and test Support Staff moderation tools without losing real Admin access.
 */
enum class AdminPreviewMode(val label: String, val shortLabel: String) {
    ADMIN("Admin (Real)", "Admin"),
    SUPPORT("Support Staff", "Support"),
    FREE("Free Member", "Free"),
    VOX_PRO("VOX Pro", "VOX Pro"),
    VIP_PRO("VIP Pro", "VIP Pro");

    fun isPreviewActive(): Boolean = this != ADMIN
}

@Keep
enum class RestrictableFeature(
    val key: String,
    val label: String,
    val shortLabel: String
) {
    DM("DM", "Direct Messaging", "No DMs"),
    ENTER_ROOM("ENTER_ROOM", "Entering Chat Rooms", "No Rooms"),
    DISCOVERY_TAB("DISCOVERY_TAB", "Discovery Tab", "No Discovery"),
    ROOM_TAB("ROOM_TAB", "Rooms Tab", "No Rooms Tab"),
    BUY_POINTS("BUY_POINTS", "Buying Points", "No Point Buys"),
    EDIT_PROFILE("EDIT_PROFILE", "Editing Own Profile", "No Profile Edit"),
    POSTING("POSTING", "Posting Updates & Pictures", "No Posting"),
    LOGIN("LOGIN", "Logging Into App", "Login Blocked"),
    PTT("PTT", "Push-to-Talk (PTT)", "No PTT"),
    BUY_PTT_MINUTES("BUY_PTT_MINUTES", "Buying PTT Minutes", "No PTT Min Buys"),
    BUY_VOICE_MINUTES("BUY_VOICE_MINUTES", "Buying Voice Minutes", "No Voice Min Buys"),
    GIFTING("GIFTING", "Gifting to Users", "No Gifting"),
    VIEW_DMS("VIEW_DMS", "Viewing Direct Messages", "No Viewing DMs"),
    VOICE_CALLS("VOICE_CALLS", "Voice Calls", "No Voice Calls"),
    LOCKSCREEN("LOCKSCREEN", "Lockscreen PTT", "No Lockscreen");

    companion object {
        fun fromKey(raw: String?): RestrictableFeature? =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) }
    }
}

@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Guest",
    val handle: String = "guest",
    val bio: String = "",
    val avatarColorHex: String = "#0088FF",
    val photoBase64: String = "",
    val pushToTalkPreferred: Boolean = true,
    val darkThemePreferred: Boolean = false,
    val nightModeEnabled: Boolean = false,
    val invisibleModePreferred: Boolean = false,
    val globallyBanned: Boolean = false,
    val disableCreateRoom: Boolean = false,
    val disableEnterRoom: Boolean = false,
    val disableMic: Boolean = false,
    val disableVideo: Boolean = false,
    val disableMessaging: Boolean = false,
    val disabledFeatures: List<String> = emptyList(),
    val featureSuspensions: Map<String, Long> = emptyMap(),
    val lastDeviceId: String = "",
    val deviceId: String = "",
    val suspendedUntilMillis: Long = 0L,
    val suspensionReason: String = "",
    val pointsBalance: Long = 0L,
    val frozenPointsBalance: Long = 0L,
    val walletFrozen: Boolean = false,
    val refundAbuseFlagged: Boolean = false,
    val refundAbuseReason: String = "",
    val refundAbuseFlaggedAtMillis: Long = 0L,
    val refundAbuseCount: Int = 0,
    val halfPointsBalance: Int = 0,
    val creatorEarnedPoints: Long = 0L,
    val creatorEarningsCents: Long = 0L,
    val totalSpentCents: Long = 0L,
    val proMember: Boolean = false,
    val proExpiresAtMillis: Long = 0L,
    val proLifetime: Boolean = false,
    val proTier: String = ProTier.FREE.name,
    val lastPlaySubOrderId: String = "",
    val lastPlaySubProductId: String = "",
    val lastMembershipCancelAtMillis: Long = 0L,
    val membershipCancelTimestamps: List<Long> = emptyList(),
    val profileViewersUnlockedUntilMillis: Long = 0L,
    val priorityChirpOptIn: Boolean = false,
    val profileBoostedUntilMillis: Long = 0L,
    val spotlightFrameUntilMillis: Long = 0L,
    val spotlightFrameColorHex: String = SpotlightFrameColor.ELECTRIC_CYAN.primaryHex,
    val loginStreakDays: Int = 0,
    val lastLoginDayKey: String = "",
    val lastStreakRewardDayKey: String = "",
    val dmStreakRewardThreadId: String = "",
    val lastDmStreakRewardDayKey: String = "",
    val lastDmStreakRewardMillis: Long = 0L,
    val referralCode: String = "",
    val referredByUserId: String = "",
    val referredByUid: String? = null,
    val hasClaimedInviteTrial: Boolean = false,
    val inviteTrialExpiresAt: Long? = null,
    val referralBonusClaimed: Boolean = false,
    val referralEarnedPoints: Long = 0L,
    val referralMilestone10Claimed: Boolean = false,
    val referralMilestone25Claimed: Boolean = false,
    val ownedPttThemes: List<String> = emptyList(),
    val selectedPttTheme: String = "",
    val ownedPttChirps: List<String> = emptyList(),
    val selectedPttChirp: String = PttChirpStyle.STANDARD.id,
    val dmPolicy: String = DmPolicy.OPEN.name,
    val storyFriendsOnly: Boolean = false,
    val hiddenFromDiscovery: Boolean = false,
    val hiddenNavTabs: List<String> = emptyList(),
    val age13Verified: Boolean = false,
    val adultVerified: Boolean = false,
    val birthYear: Long = 0L,
    val sex: String = UserSex.UNSPECIFIED.name,
    val age: Long = 0L,
    val totalTimeSpentSec: Long = 0L,
    val appearanceStatus: String = PresenceStatus.ONLINE.name,
    val blockedUserIds: List<String> = emptyList(),
    val pictureUploadTimestamps: List<Long> = emptyList(),
    val discoveryPhotoTimestamps: List<Long> = emptyList(),
    val addPeopleTimestamps: List<Long> = emptyList(),
    val dmRequestTimestamps: List<Long> = emptyList(),
    val discoveryReplyTimestamps: List<Long> = emptyList(),
    val roomCreateTimestamps: List<Long> = emptyList(),
    val spamViolationTimestamps: List<Long> = emptyList(),
    val customDisplayName: String = "",
    val customNameColorHex: String = "",
    val adminUsernameColor: String = "",
    val customMembershipTier: String = "",
    val companySubAccount: Boolean = false,
    val parentCompanyOwnerId: String = "",
    val companyName: String = "",
    val companyThreadId: String = "",
    val subAccountId: String = "",
    val doNotDisturb: Boolean = false,
    val usageQuota: Map<String, Long> = emptyMap(),
    val unlimitedMediaPasses: Map<String, Long> = emptyMap(),
    val bonusPttSeconds: Long = 0L,
    val bonusVoiceSeconds: Long = 0L,
    val tempNameColorUntilMillis: Long = 0L,
    val tempVipBadgeUntilMillis: Long = 0L,
    val forceSessionResetAtMillis: Long = 0L,
    val forceSessionResetByName: String = "",
    val forceSessionResetReason: String = "",
    val previousDisplayName: String = "",
    val displayNameChangedAtMillis: Long = 0L,
    val previousBio: String = "",
    val bioChangedAtMillis: Long = 0L,
    val acceptedPolicyVersion: String = "",
    val acceptedPolicyAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun hasActiveRefundHold(): Boolean =
        walletFrozen || refundAbuseFlagged || frozenPointsBalance > 0L

    fun hasCustomIdentityDisguise(): Boolean =
        customDisplayName.isNotBlank() || customNameColorHex.isNotBlank() || customMembershipTier.isNotBlank()
    fun isAdminIdentityDisguised(realTier: StaffTier): Boolean =
        realTier == StaffTier.ADMIN && hasCustomIdentityDisguise()
    fun effectiveDisplayName(): String =
        customDisplayName.trim().ifBlank { displayName }
    fun effectiveHandle(realTier: StaffTier): String {
        if (!isAdminIdentityDisguised(realTier)) return handle
        val derived = effectiveDisplayName()
            .lowercase()
            .replace(Regex("[^a-z0-9_]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
            .take(24)
        return if (derived.length >= 2) derived else "vox_member"
    }
    fun effectivePhotoBase64(realTier: StaffTier): String =
        if (isAdminIdentityDisguised(realTier)) "" else photoBase64
    fun displayedStaffTier(realTier: StaffTier): StaffTier {
        if (isAdminIdentityDisguised(realTier)) {
            return if (customMembershipTier.equals("SUPPORT", ignoreCase = true)) {
                StaffTier.SUPPORT
            } else {
                StaffTier.USER
            }
        }
        return when (customMembershipTier.uppercase()) {
            "ADMIN" -> StaffTier.ADMIN
            "SUPPORT" -> StaffTier.SUPPORT
            "FREE", "PRO", "VIP_PRO", "BUSINESS" -> StaffTier.USER
            else -> realTier
        }
    }
    fun isFeaturePermanentlyDisabled(feature: RestrictableFeature): Boolean {
        if (disabledFeatures.contains(feature.key)) return true
        return when (feature) {
            RestrictableFeature.DM -> disableMessaging
            RestrictableFeature.ENTER_ROOM -> disableEnterRoom
            RestrictableFeature.LOGIN -> globallyBanned
            else -> false
        }
    }
    fun featureSuspendedUntilMillis(feature: RestrictableFeature): Long =
        featureSuspensions[feature.key] ?: 0L
    fun isFeatureTimedSuspended(
        feature: RestrictableFeature,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean = featureSuspendedUntilMillis(feature) > nowMs
    fun isFeatureRestricted(
        feature: RestrictableFeature,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean = isFeaturePermanentlyDisabled(feature) || isFeatureTimedSuspended(feature, nowMs)
    fun featureRemainingLabel(
        feature: RestrictableFeature,
        nowMs: Long = System.currentTimeMillis()
    ): String {
        val until = featureSuspendedUntilMillis(feature)
        val remainingMs = (until - nowMs).coerceAtLeast(0L)
        if (remainingMs <= 0L) return ""
        val totalMinutes = (remainingMs + 59_999L) / 60_000L
        val days = totalMinutes / (24L * 60L)
        val hours = (totalMinutes % (24L * 60L)) / 60L
        val mins = totalMinutes % 60L
        return when {
            days > 0L -> "${days}d ${hours}h"
            hours > 0L -> "${hours}h ${mins}m"
            else -> "${mins}m"
        }
    }
    fun featureRestrictionNotice(
        feature: RestrictableFeature,
        nowMs: Long = System.currentTimeMillis()
    ): String? {
        if (isFeaturePermanentlyDisabled(feature)) {
            val detail = suspensionReason.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
            return "${feature.label} has been permanently disabled by an App Admin$detail."
        }
        if (isFeatureTimedSuspended(feature, nowMs)) {
            val rem = featureRemainingLabel(feature, nowMs)
            val detail = suspensionReason.takeIf { it.isNotBlank() }?.let { " — $it" }.orEmpty()
            return "${feature.label} is temporarily suspended ($rem remaining)$detail."
        }
        return null
    }
    fun minutePackPurchaseRestrictionNotice(
        pack: MinutePackType,
        isAdmin: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): String? {
        if (isAdmin) return null
        val feature = when (pack.category) {
            MinutePackCategory.PTT -> RestrictableFeature.BUY_PTT_MINUTES
            MinutePackCategory.VOICE -> RestrictableFeature.BUY_VOICE_MINUTES
        }
        return featureRestrictionNotice(feature, nowMs)
    }
    fun activeFeatureRestrictionBadges(nowMs: Long = System.currentTimeMillis()): List<Pair<String, Boolean>> =
        RestrictableFeature.entries.mapNotNull { feature ->
            when {
                isFeaturePermanentlyDisabled(feature) -> feature.shortLabel.uppercase() to true
                isFeatureTimedSuspended(feature, nowMs) -> "${feature.shortLabel.uppercase()} (${featureRemainingLabel(feature, nowMs)})" to false
                else -> null
            }
        }
    fun dmPolicyEnum(): DmPolicy = DmPolicy.fromRaw(dmPolicy)
    fun sexEnum(): UserSex = UserSex.fromRaw(sex)
    fun appearanceStatusEnum(): PresenceStatus = PresenceStatus.fromRaw(appearanceStatus)
    fun formattedTimeSpent(): String = formatAppTimeSpent(totalTimeSpentSec)
    fun formattedPointsBalance(): String = formatPointsBalance(pointsBalance, halfPointsBalance)
    fun isProfileBoosted(nowMs: Long = System.currentTimeMillis()): Boolean =
        profileBoostedUntilMillis > nowMs
    fun profileBoostRemainingLabel(nowMs: Long = System.currentTimeMillis()): String =
        formatRemainingHoursLabel(profileBoostedUntilMillis, nowMs)
    fun hasActiveSpotlightFrame(nowMs: Long = System.currentTimeMillis()): Boolean =
        spotlightFrameUntilMillis > nowMs
    fun spotlightFrameRemainingLabel(nowMs: Long = System.currentTimeMillis()): String =
        formatRemainingHoursLabel(spotlightFrameUntilMillis, nowMs)
    fun activeSpotlightColorHex(nowMs: Long = System.currentTimeMillis()): String? =
        if (hasActiveSpotlightFrame(nowMs)) spotlightFrameColorHex else null
    fun effectiveReferralCode(): String =
        referralCode.ifBlank { generateReferralCode(userId.ifBlank { id }) }
    fun streakCycleDay(): Int {
        if (loginStreakDays <= 0) return 0
        val mod = loginStreakDays % 7
        return if (mod == 0) 7 else mod
    }
    fun selectedPttThemeEnum(): PttThemeStyle = PttThemeStyle.fromRaw(selectedPttTheme)
    fun equippedPttThemeOrNull(): PttThemeStyle? {
        val raw = selectedPttTheme.trim()
        if (raw.isEmpty()) return null
        return PttThemeStyle.entries.firstOrNull {
            it.id.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true)
        }
    }
    fun selectedPttChirpEnum(): PttChirpStyle = PttChirpStyle.fromRaw(selectedPttChirp)
    fun ownsPttTheme(theme: PttThemeStyle, tier: StaffTier = StaffTier.USER): Boolean =
        tier.isStaff() || theme == PttThemeStyle.CLASSIC || ownedPttThemes.contains(theme.id)
    fun ownsPttChirp(chirp: PttChirpStyle, tier: StaffTier = StaffTier.USER): Boolean =
        tier.isStaff() || chirp == PttChirpStyle.STANDARD || ownedPttChirps.contains(chirp.id)
    fun effectiveAge(): Int {
        if (age in 13L..120L) return age.toInt()
        if (birthYear >= 1900L) {
            val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
            val derived = currentYear - birthYear.toInt()
            if (derived in 13..120) return derived
        }
        return 0
    }
    fun hasActiveInviteTrial(nowMs: Long = System.currentTimeMillis()): Boolean {
        val exp = inviteTrialExpiresAt ?: return false
        return !companySubAccount && nowMs < exp
    }

    fun inviteTrialCountdownBadge(nowMs: Long = System.currentTimeMillis()): String {
        val exp = inviteTrialExpiresAt ?: return ""
        val remainingMs = (exp - nowMs).coerceAtLeast(0L)
        if (remainingMs <= 0L) return ""
        val hours = remainingMs / 3_600_000L
        return if (hours >= 1L) {
            "Vox Pro Trial • ${hours}h left"
        } else {
            val mins = ((remainingMs + 59_999L) / 60_000L).coerceAtLeast(1L)
            "Vox Pro Trial • ${mins}m left"
        }
    }

    fun hasPermanentOrPaidPro(
        tier: StaffTier = StaffTier.USER,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean = tier.isStaff() || isProSubscriberOnly(nowMs)

    fun isProActive(
        tier: StaffTier = StaffTier.USER,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean = !companySubAccount && (
        tier.isStaff() ||
            proLifetime ||
            (proMember && proExpiresAtMillis > nowMs) ||
            hasActiveInviteTrial(nowMs) ||
            GlobalVipProEventState.isActive(nowMs)
        )

    fun isProSubscriberOnly(nowMs: Long = System.currentTimeMillis()): Boolean =
        !companySubAccount && (proLifetime || (proMember && proExpiresAtMillis > nowMs))

    fun ownBaseProTier(
        tier: StaffTier = StaffTier.USER,
        nowMs: Long = System.currentTimeMillis()
    ): ProTier {
        if (companySubAccount) return ProTier.FREE
        if (tier.isStaff()) return ProTier.VIP_PRO
        if (isProSubscriberOnly(nowMs)) {
            val parsed = ProTier.fromRaw(proTier)
            return if (parsed == ProTier.FREE) ProTier.PRO else parsed
        }
        if (hasActiveInviteTrial(nowMs)) return ProTier.PRO
        return ProTier.FREE
    }

    fun effectiveProTier(
        tier: StaffTier = StaffTier.USER,
        nowMs: Long = System.currentTimeMillis()
    ): ProTier {
        val base = ownBaseProTier(tier, nowMs)
        if (!companySubAccount &&
            GlobalVipProEventState.isActive(nowMs) &&
            base.ordinal < ProTier.VIP_PRO.ordinal
        ) {
            return ProTier.VIP_PRO
        }
        return base
    }

    fun maxPrivateRoomUsers(
        tier: StaffTier = StaffTier.USER,
        nowMs: Long = System.currentTimeMillis()
    ): Int {
        if (companySubAccount) return ChatRoom.FREE_MAX_PRIVATE_USERS
        if (tier.isStaff()) return ChatRoom.ELITE_MAX_PRIVATE_USERS
        val ownCap = if (!isProSubscriberOnly(nowMs)) {
            if (hasActiveInviteTrial(nowMs)) ChatRoom.PRO_MAX_PRIVATE_USERS
            else ChatRoom.FREE_MAX_PRIVATE_USERS
        } else {
            when (proTier.trim().uppercase()) {
                "ELITE_PRO", "ELITE", "BUSINESS" -> ChatRoom.ELITE_MAX_PRIVATE_USERS
                "VIP_PRO" -> ChatRoom.VIP_PRO_MAX_PRIVATE_USERS
                "PRO" -> ChatRoom.PRO_MAX_PRIVATE_USERS
                else -> ownBaseProTier(tier, nowMs).maxPrivateRoomUsers
            }
        }
        return if (GlobalVipProEventState.isActive(nowMs)) {
            maxOf(ownCap, ChatRoom.VIP_PRO_MAX_PRIVATE_USERS)
        } else {
            ownCap
        }
    }

    fun dailyReelPostLimit(
        tier: StaffTier = StaffTier.USER,
        nowMs: Long = System.currentTimeMillis()
    ): Int {
        if (tier.isStaff()) return Reel.STAFF_DAILY_LIMIT
        if (companySubAccount) return Reel.FREE_DAILY_LIMIT
        return when (effectiveProTier(tier, nowMs)) {
            ProTier.VIP_PRO, ProTier.BUSINESS -> Reel.VIP_PRO_DAILY_LIMIT
            ProTier.PRO -> Reel.PRO_DAILY_LIMIT
            ProTier.FREE -> Reel.FREE_DAILY_LIMIT
        }
    }

    fun reelTierLabel(
        tier: StaffTier = StaffTier.USER,
        nowMs: Long = System.currentTimeMillis()
    ): String {
        if (tier.isStaff()) return "Staff"
        if (companySubAccount) return "Free"
        return when (effectiveProTier(tier, nowMs)) {
            ProTier.VIP_PRO, ProTier.BUSINESS -> "VIP Pro"
            ProTier.PRO -> "VOX Pro"
            ProTier.FREE -> "Free"
        }
    }

    fun isBusinessAccount(
        tier: StaffTier = StaffTier.USER,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean = false

    fun canManageCompanySubAccounts(
        tier: StaffTier = StaffTier.USER,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean = false

    fun canChooseVipProNameColor(
        tier: StaffTier = StaffTier.USER,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean = tier == StaffTier.ADMIN

    fun bonusPttMinutesRemaining(): Long =
        ((bonusPttSeconds.coerceAtLeast(0L) + 59L) / 60L)

    fun bonusVoiceMinutesRemaining(): Long =
        ((bonusVoiceSeconds.coerceAtLeast(0L) + 59L) / 60L)

    fun hasTempNameColorPerk(nowMs: Long = System.currentTimeMillis()): Boolean =
        tempNameColorUntilMillis > nowMs

    fun hasTempVipBadgePerk(nowMs: Long = System.currentTimeMillis()): Boolean =
        tempVipBadgeUntilMillis > nowMs

    fun tempNameColorRemainingLabel(nowMs: Long = System.currentTimeMillis()): String =
        formatRemainingHoursLabel(tempNameColorUntilMillis, nowMs)

    fun tempVipBadgeRemainingLabel(nowMs: Long = System.currentTimeMillis()): String =
        formatRemainingHoursLabel(tempVipBadgeUntilMillis, nowMs)

    fun canCustomizeLockScreenLayout(
        tier: StaffTier = StaffTier.USER,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        val eff = effectiveProTier(tier, nowMs)
        return tier.isStaff() || eff == ProTier.VIP_PRO || eff == ProTier.BUSINESS
    }

    fun canCustomizeAppLayout(
        tier: StaffTier = StaffTier.USER,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        val eff = effectiveProTier(tier, nowMs)
        return tier.isStaff() || eff == ProTier.VIP_PRO || eff == ProTier.BUSINESS
    }

    fun canHideTabsAndDiscovery(
        tier: StaffTier = StaffTier.USER,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        val eff = effectiveProTier(tier, nowMs)
        return tier.isStaff() || eff == ProTier.VIP_PRO || eff == ProTier.BUSINESS
    }

    /** VIP Pro Group DM Admin "Urgent Alert" privilege (VIP Pro tier or Admin/Staff override). */
    fun canSendGroupUrgentAlert(
        tier: StaffTier = StaffTier.USER,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        val eff = effectiveProTier(tier, nowMs)
        return tier.isStaff() || eff == ProTier.VIP_PRO || eff == ProTier.BUSINESS
    }

    fun hasCustomAppThemes(
        tier: StaffTier = StaffTier.USER,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean = tier.isStaff() || effectiveProTier(tier, nowMs).hasCustomAppThemes

    fun hasUnlimitedStories(
        tier: StaffTier = StaffTier.USER,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean = tier.isStaff() || effectiveProTier(tier, nowMs).hasUnlimitedStories

    fun hasHdMediaPriority(
        tier: StaffTier = StaffTier.USER,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean = tier.isStaff() || effectiveProTier(tier, nowMs).hasHdMediaPriority

    fun hasVipProfileBadge(
        tier: StaffTier = StaffTier.USER,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean = !tier.isStaff() && (effectiveProTier(tier, nowMs).hasVipProfileBadge || tempVipBadgeUntilMillis > nowMs)

    fun maxCompanySubAccounts(
        tier: StaffTier = StaffTier.USER,
        nowMs: Long = System.currentTimeMillis()
    ): Int = 0

    fun maxGroupDmMembers(
        tier: StaffTier = StaffTier.USER,
        nowMs: Long = System.currentTimeMillis()
    ): Int = if (tier.isStaff()) 50 else effectiveProTier(tier, nowMs).maxGroupDmMembers

    fun maxAlwaysPttDms(
        tier: StaffTier = StaffTier.USER,
        nowMs: Long = System.currentTimeMillis()
    ): Int = effectiveProTier(tier, nowMs).maxAlwaysPttDms

    fun proDaysRemaining(nowMs: Long = System.currentTimeMillis()): Int {
        if (companySubAccount) return 0
        if (proLifetime) return Int.MAX_VALUE
        val diff = (proExpiresAtMillis - nowMs).coerceAtLeast(0L)
        return ((diff + 86_399_999L) / 86_400_000L).toInt()
    }

    fun hasProfileViewersUnlocked(
        tier: StaffTier = StaffTier.USER,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean = !companySubAccount && (isProActive(tier, nowMs) || profileViewersUnlockedUntilMillis > nowMs)

    fun profileViewersUnlockRemainingLabel(nowMs: Long = System.currentTimeMillis()): String =
        formatRemainingHoursLabel(profileViewersUnlockedUntilMillis, nowMs)

    /** Free members: 5-second PTT clips; Pro members, Staff & Company Sub-Accounts: 1-minute (60s) PTT clips. */
    fun pttMaxDurationSeconds(
        tier: StaffTier = StaffTier.USER,
        nowMs: Long = System.currentTimeMillis()
    ): Int = if (companySubAccount || isProActive(tier, nowMs)) PRO_PTT_MAX_SECONDS else FREE_PTT_MAX_SECONDS

    /**
     * Voice Note max recording duration per tier:
     * - Staff & Admins: null (Unlimited)
     * - VIP Pro / Business: 120 seconds (2 minutes)
     * - VOX Pro / Company Sub-Accounts: 60 seconds (1 minute)
     * - Free: 15 seconds
     */
    fun voiceNoteMaxDurationSeconds(
        tier: StaffTier = StaffTier.USER,
        nowMs: Long = System.currentTimeMillis()
    ): Int? = when {
        tier.isStaff() -> null
        companySubAccount -> PRO_VOICE_NOTE_MAX_SECONDS
        else -> effectiveProTier(tier, nowMs).voiceNoteMaxDurationSeconds
    }

    /**
     * Monthly voice note send quota per tier:
     * - Staff & Admins: null (Unlimited)
     * - VIP Pro / VOX Pro / Business / Company Sub-Accounts: null (Unlimited)
     * - Free: 1,000 voice notes/month
     */
    fun voiceNoteMonthlyLimit(
        tier: StaffTier = StaffTier.USER,
        nowMs: Long = System.currentTimeMillis()
    ): Int? = when {
        tier.isStaff() -> null
        companySubAccount -> null
        else -> effectiveProTier(tier, nowMs).voiceNoteMonthlyLimit
    }

    fun voiceNoteDurationBadgeLabel(
        tier: StaffTier = StaffTier.USER,
        nowMs: Long = System.currentTimeMillis()
    ): String {
        val maxSec = voiceNoteMaxDurationSeconds(tier, nowMs) ?: return "Unlimited"
        return when {
            maxSec >= VIP_PRO_VOICE_NOTE_MAX_SECONDS -> "VIP Pro 2m max"
            maxSec >= PRO_VOICE_NOTE_MAX_SECONDS -> "VOX Pro 1m max"
            else -> "Free ${maxSec}s max"
        }
    }

    fun isPaidMember(tier: StaffTier = StaffTier.USER): Boolean =
        !companySubAccount && (isProActive(tier) || totalSpentCents > 0L || pointsBalance > 0L)
    fun isAdult18Plus(): Boolean {
        if (companySubAccount) return true
        if (!adultVerified || birthYear < 1900L) return false
        val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
        return (currentYear - birthYear.toInt()) >= 18
    }

    /** True if the user is 18+ via adult verification or recorded age/birthYear. */
    fun isAdultViewer18Plus(): Boolean = isAdult18Plus() || effectiveAge() >= 18

    /** True if the user is verified/recorded as age 13-17 (minor). */
    fun isMinor13To17(): Boolean {
        if (companySubAccount || isAdult18Plus()) return false
        val effAge = effectiveAge()
        if (effAge in 13..17) return true
        return effAge == 0 && age13Verified && !adultVerified
    }

    fun isAge13Plus(): Boolean {
        val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
        if (birthYear >= 1900L) {
            val derived = currentYear - birthYear.toInt()
            if (derived < 13) return false
            if (derived >= 13) return true
        }
        if (age13Verified || isAdult18Plus()) return true
        return age in 13L..120L
    }

    fun isConfirmedUnder13(): Boolean {
        if (birthYear < 1900L) return false
        val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
        return (currentYear - birthYear.toInt()) < 13
    }
    fun recentPictureUploadsCount(nowMs: Long = System.currentTimeMillis()): Int =
        pictureUploadTimestamps.count { nowMs - it < PICTURE_UPLOAD_WINDOW_MS }

    fun remainingPictureUploads(nowMs: Long = System.currentTimeMillis()): Int =
        (MAX_PICTURES_PER_WINDOW - recentPictureUploadsCount(nowMs)).coerceAtLeast(0)

    fun recentDiscoveryPhotosCount(nowMs: Long = System.currentTimeMillis()): Int =
        discoveryPhotoTimestamps.count { nowMs - it < DISCOVERY_PHOTO_WEEK_MS }

    fun remainingFreeDiscoveryPhotos(nowMs: Long = System.currentTimeMillis()): Int =
        (FREE_MAX_DISCOVERY_PHOTOS_PER_WEEK - recentDiscoveryPhotosCount(nowMs)).coerceAtLeast(0)

    fun currentlySuspended(nowMs: Long = System.currentTimeMillis()): Boolean =
        suspendedUntilMillis > nowMs

    fun remainingSuspensionLabel(nowMs: Long = System.currentTimeMillis()): String {
        val diffMs = (suspendedUntilMillis - nowMs).coerceAtLeast(0L)
        if (diffMs <= 0L) return ""
        val totalMinutes = ((diffMs + 59_999L) / 60_000L).coerceAtLeast(1L)
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L
        return when {
            hours > 0L && mins > 0L -> "${hours}h ${mins}m"
            hours > 0L -> "${hours}h"
            else -> "${mins}m"
        }
    }

    fun hasCanceledMembershipThisMonth(nowMs: Long = System.currentTimeMillis()): Boolean {
        val lastMs = maxOf(lastMembershipCancelAtMillis, membershipCancelTimestamps.maxOrNull() ?: 0L)
        return lastMs > 0L && (nowMs - lastMs) < MEMBERSHIP_CANCEL_COOLDOWN_MS
    }

    fun daysUntilNextMembershipCancelAllowed(nowMs: Long = System.currentTimeMillis()): Int {
        val lastMs = maxOf(lastMembershipCancelAtMillis, membershipCancelTimestamps.maxOrNull() ?: 0L)
        if (lastMs <= 0L) return 0
        val remainingMs = (lastMs + MEMBERSHIP_CANCEL_COOLDOWN_MS - nowMs).coerceAtLeast(0L)
        if (remainingMs <= 0L) return 0
        return ((remainingMs + 86_399_999L) / 86_400_000L).toInt().coerceAtLeast(1)
    }

    fun recentMembershipCancelCount(
        windowMs: Long = MEMBERSHIP_FREQUENT_CANCEL_WINDOW_MS,
        nowMs: Long = System.currentTimeMillis()
    ): Int = membershipCancelTimestamps.count { nowMs - it <= windowMs }

    companion object {
        const val MAX_PICTURES_PER_WINDOW = 10
        const val PICTURE_UPLOAD_WINDOW_MS = 10L * 60L * 1000L
        const val FREE_PTT_MAX_SECONDS = 5
        const val PRO_PTT_MAX_SECONDS = 60
        const val FREE_VOICE_NOTE_MAX_SECONDS = 15
        const val PRO_VOICE_NOTE_MAX_SECONDS = 60
        const val VIP_PRO_VOICE_NOTE_MAX_SECONDS = 120
        const val FREE_VOICE_NOTES_MONTHLY_LIMIT = 1000
        const val PRO_VOICE_NOTES_MONTHLY_LIMIT = 0
        const val PRO_PRICE_CENTS = 799L
        const val PRO_DURATION_MILLIS = 30L * 24L * 60L * 60L * 1000L
        const val MEMBERSHIP_CANCEL_COOLDOWN_MS = 30L * 24L * 60L * 60L * 1000L
        const val MEMBERSHIP_FREQUENT_CANCEL_WINDOW_MS = 90L * 24L * 60L * 60L * 1000L
        const val MEMBERSHIP_FREQUENT_CANCEL_ALERT_THRESHOLD = 2
        const val PRO_REDEEM_POINTS = 10L
        const val VIP_PRO_REDEEM_POINTS = 20L
        const val PRO_GIFT_POINTS = 15L

        fun redeemPointsFor(tier: ProTier): Long = when (tier) {
            ProTier.VIP_PRO -> VIP_PRO_REDEEM_POINTS
            else -> PRO_REDEEM_POINTS
        }
        const val FREE_MAX_DISCOVERY_PHOTOS_PER_WEEK = 3
        const val DISCOVERY_PHOTO_WEEK_MS = 7L * 24L * 60L * 60L * 1000L
        const val UNLIMITED_MEDIA_FOREVER_MILLIS = 9_000_000_000_000L
        const val MEDIA_KEY_PTT = "ptt"
        const val MEDIA_KEY_VOICE = "voice"
        const val MEDIA_KEY_VIDEO = "video"

        fun isUnlimitedPassForever(untilMs: Long): Boolean = untilMs >= UNLIMITED_MEDIA_FOREVER_MILLIS

        fun formatUnlimitedPassRemaining(untilMs: Long, nowMs: Long = System.currentTimeMillis()): String? {
            if (untilMs <= nowMs) return null
            if (isUnlimitedPassForever(untilMs)) return "Forever"
            val remainingMs = (untilMs - nowMs).coerceAtLeast(0L)
            val days = ((remainingMs + 86_399_999L) / 86_400_000L).toInt()
            if (days >= 2) return "${days}d left"
            val hours = ((remainingMs + 3_599_999L) / 3_600_000L).toInt().coerceAtLeast(1)
            return "${hours}h left"
        }
    }

    fun unlimitedPttUntilMillis(): Long = unlimitedMediaPasses[MEDIA_KEY_PTT] ?: 0L
    fun unlimitedVoiceUntilMillis(): Long = unlimitedMediaPasses[MEDIA_KEY_VOICE] ?: 0L
    fun unlimitedVideoUntilMillis(): Long = unlimitedMediaPasses[MEDIA_KEY_VIDEO] ?: 0L
    fun hasUnlimitedPttPass(nowMs: Long = System.currentTimeMillis()): Boolean = unlimitedPttUntilMillis() > nowMs
    fun hasUnlimitedVoicePass(nowMs: Long = System.currentTimeMillis()): Boolean = unlimitedVoiceUntilMillis() > nowMs
    fun hasUnlimitedVideoPass(nowMs: Long = System.currentTimeMillis()): Boolean = unlimitedVideoUntilMillis() > nowMs
}

@Keep
@IgnoreExtraProperties
data class StaffRole(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val staffTier: String = StaffTier.SUPPORT.name,
    val canEnterInvisible: Boolean = false,
    val addedByUid: String = "",
    val addedByName: String = "",
    val inviteId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun tierEnum(): StaffTier = StaffTier.fromRaw(staffTier)
}

@Keep
@IgnoreExtraProperties
data class StaffInvite(
    @DocumentId val id: String = "",
    val email: String = "",
    val displayName: String = "",
    val staffTier: String = StaffTier.SUPPORT.name,
    val canEnterInvisible: Boolean = false,
    val addedByUid: String = "",
    val addedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun tierEnum(): StaffTier = StaffTier.fromRaw(staffTier)
}

@Keep
@IgnoreExtraProperties
data class UserAlert(
    @DocumentId val id: String = "",
    val targetUserId: String = "",
    val targetName: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderTier: String = StaffTier.ADMIN.name,
    val roomId: String = "",
    val title: String = "",
    val message: String = "",
    val severity: String = AlertSeverity.WARNING.name,
    val acknowledged: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun senderTierEnum(): StaffTier = StaffTier.fromRaw(senderTier)
    fun severityEnum(): AlertSeverity = AlertSeverity.fromRaw(severity)
}

@Keep
@IgnoreExtraProperties
data class AppBroadcast(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val severity: String = AlertSeverity.INFO.name,
    val senderId: String = "",
    val senderName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun severityEnum(): AlertSeverity = AlertSeverity.fromRaw(severity)
}

@Keep
@IgnoreExtraProperties
data class ChatRoom(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val hostTier: String = StaffTier.USER.name,
    val title: String = "",
    val topic: String = "",
    val category: String = RoomCategory.VOICE_VIDEO.name,
    val coverKey: String = RoomCoverKey.HERO.name,
    val visibility: String = RoomVisibility.PUBLIC.name,
    val status: String = RoomStatus.LIVE.name,
    val videoEnabled: Boolean = true,
    val autoModEnabled: Boolean = true,
    val autoModBlockMode: Boolean = false,
    val linksBlocked: Boolean = false,
    val roomLocked: Boolean = false,
    val stageMicLocked: Boolean = false,
    val adminMicPriorityActive: Boolean = false,
    val slowModeSeconds: Long = 0L,
    val maxSpeakers: Long = 6L,
    val participantCount: Long = 0L,
    val moderatorIds: List<String> = emptyList(),
    val bannedUserIds: List<String> = emptyList(),
    val bannedNamesByUserId: Map<String, String> = emptyMap(),
    val bouncedUntilByUserId: Map<String, Long> = emptyMap(),
    val bouncedNamesByUserId: Map<String, String> = emptyMap(),
    val bouncedDevicesByHash: Map<String, Long> = emptyMap(),
    val pinLocked: Boolean = false,
    val roomPinCode: String = "",
    val officialVoxChat: Boolean = false,
    val hiddenFromLobby: Boolean = false,
    val maxPrivateUsers: Long = 0L,
    val mutedUserIds: List<String> = emptyList(),
    val blockedWords: List<String> = emptyList(),
    val micOverrideAtMillis: Long = 0L,
    val micOverrideByName: String = "",
    val pinnedMessageId: String = "",
    val pinnedMessageText: String = "",
    val pinnedMessageSenderName: String = "",
    val pinnedByUserId: String = "",
    val pinnedByName: String = "",
    val pinnedAtMillis: Long = 0L,
    val previousTitle: String = "",
    val titleChangedAtMillis: Long = 0L,
    val previousTopic: String = "",
    val topicChangedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun hasPinnedMessage(): Boolean = pinnedMessageId.isNotBlank()
    fun isOfficialVoxChatRoom(): Boolean = officialVoxChat || id == VOX_CHAT_ROOM_ID
    fun displayTitle(): String = if (isOfficialVoxChatRoom()) "VOX CHAT" else title.ifBlank { "Untitled Room" }
    fun hostTierEnum(): StaffTier = StaffTier.fromRaw(hostTier)
    fun categoryEnum(): RoomCategory = RoomCategory.fromRaw(category)
    fun coverEnum(): RoomCoverKey = RoomCoverKey.fromRaw(coverKey)
    fun visibilityEnum(): RoomVisibility = RoomVisibility.fromRaw(visibility)
    fun statusEnum(): RoomStatus = RoomStatus.fromRaw(status)
    fun isRoomAdmin(uid: String): Boolean = hostId == uid
    fun isCoAdmin(uid: String): Boolean = hostId != uid && moderatorIds.contains(uid)
    fun hasModPrivileges(uid: String, staffTier: StaffTier = StaffTier.USER): Boolean =
        hostId == uid || moderatorIds.contains(uid) || staffTier.isStaff()
    fun canBanInRoom(uid: String, staffTier: StaffTier = StaffTier.USER): Boolean =
        hostId == uid || staffTier == StaffTier.ADMIN || (isOfficialVoxChatRoom() && staffTier.isStaff())
    fun canManageBansAndBounces(uid: String, staffTier: StaffTier = StaffTier.USER): Boolean =
        hostId == uid || staffTier == StaffTier.ADMIN || (isOfficialVoxChatRoom() && staffTier.isStaff())
    fun canManagePinLock(uid: String, staffTier: StaffTier = StaffTier.USER): Boolean =
        hostId == uid || staffTier == StaffTier.ADMIN || (isOfficialVoxChatRoom() && staffTier.isStaff())
    fun canManageCoAdmins(uid: String, staffTier: StaffTier = StaffTier.USER): Boolean =
        hostId == uid || staffTier == StaffTier.ADMIN || (isOfficialVoxChatRoom() && staffTier.isStaff())
    fun canEditOrCloseRoom(uid: String, staffTier: StaffTier = StaffTier.USER): Boolean =
        if (isOfficialVoxChatRoom()) staffTier == StaffTier.ADMIN
        else hostId == uid || staffTier == StaffTier.ADMIN
    fun canEnterInvisibleInRoom(uid: String, staffCapabilities: StaffCapabilities): Boolean =
        hostId == uid || staffCapabilities.effectiveCanEnterInvisible
    fun requiresPinForUser(uid: String, staffTier: StaffTier = StaffTier.USER): Boolean =
        pinLocked && roomPinCode.length == 4 && !hasModPrivileges(uid, staffTier)

    fun isBouncedOut(uid: String, nowMs: Long = System.currentTimeMillis()): Boolean =
        (bouncedUntilByUserId[uid] ?: 0L) > nowMs

    fun isDeviceBouncedOut(deviceHash: String, nowMs: Long = System.currentTimeMillis()): Boolean =
        deviceHash.isNotBlank() && (bouncedDevicesByHash[deviceHash] ?: 0L) > nowMs

    fun activeBounces(nowMs: Long = System.currentTimeMillis()): List<Triple<String, String, Long>> =
        bouncedUntilByUserId.entries
            .filter { it.value > nowMs }
            .sortedByDescending { it.value }
            .map { (uid, untilMs) ->
                val name = bouncedNamesByUserId[uid].orEmpty().ifBlank { "User ${uid.take(8)}" }
                Triple(uid, name, untilMs)
            }

    fun bannedDisplayName(uid: String): String =
        bannedNamesByUserId[uid].orEmpty().ifBlank { "User ${uid.take(8)}" }

    fun remainingBounceLabel(uid: String, nowMs: Long = System.currentTimeMillis()): String {
        val untilMs = bouncedUntilByUserId[uid] ?: 0L
        val diffMs = (untilMs - nowMs).coerceAtLeast(0L)
        if (diffMs <= 0L) return ""
        val totalMinutes = ((diffMs + 59_999L) / 60_000L).coerceAtLeast(1L)
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L
        return when {
            hours > 0L && mins > 0L -> "${hours}h ${mins}m"
            hours > 0L -> "${hours}h"
            else -> "${mins}m"
        }
    }

    companion object {
        const val VOX_CHAT_ROOM_ID = "vox_chat_official"
        const val VOX_APP_HOST_ID = "vox_app_official"
        const val FREE_MAX_PRIVATE_USERS = 25
        const val PRO_MAX_PRIVATE_USERS = 50
        const val VIP_PRO_MAX_PRIVATE_USERS = 75
        const val ELITE_MAX_PRIVATE_USERS = 100
        const val BUSINESS_MAX_PRIVATE_USERS = 100
    }
}

@Keep
@IgnoreExtraProperties
data class RoomParticipant(
    @DocumentId val id: String = "",
    val userId: String = "",
    val roomId: String = "",
    val displayName: String = "",
    val avatarColorHex: String = "#6C63FF",
    val role: String = ParticipantRole.LISTENER.name,
    val staffTier: String = StaffTier.USER.name,
    val invisible: Boolean = false,
    val deviceHash: String = "",
    val micActive: Boolean = false,
    val camActive: Boolean = false,
    val handRaised: Boolean = false,
    val mutedByMod: Boolean = false,
    val speakingLevel: Double = 0.0,
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun roleEnum(): ParticipantRole = ParticipantRole.fromRaw(role)
    fun staffTierEnum(): StaffTier = LiveDisplayNameRegistry.resolveTier(userId, StaffTier.fromRaw(staffTier))
    fun onStage(): Boolean = !invisible && roleEnum() != ParticipantRole.LISTENER
}

data class StuckRoomUsersClearResult(
    val roomsScanned: Int = 0,
    val clearedUserCount: Int = 0,
    val clearedVideoFlagCount: Int = 0,
    val clearedNames: List<String> = emptyList(),
    val syncedRoomCount: Int = 0
)

val ROOM_REACTION_EMOJIS = listOf("❤️", "👍", "😂", "🔥", "👏", "😮", "🎉", "🙌")

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = ParticipantRole.LISTENER.name,
    val senderTier: String = StaffTier.USER.name,
    val text: String = "",
    val messageType: String = MessageType.TEXT.name,
    val flaggedByAutoMod: Boolean = false,
    val deletedByMod: Boolean = false,
    val edited: Boolean = false,
    val reactionsByEmoji: Map<String, List<String>> = emptyMap(),
    val audioBase64: String = "",
    val audioDurationSec: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun messageTypeEnum(): MessageType = MessageType.fromRaw(messageType)
    fun senderTierEnum(): StaffTier = LiveDisplayNameRegistry.resolveTier(senderId, StaffTier.fromRaw(senderTier))
    fun hasVoiceNote(): Boolean = audioBase64.isNotBlank()
    fun hasReacted(emoji: String, uid: String): Boolean =
        reactionsByEmoji[emoji]?.contains(uid) == true
    fun nonEmptyReactions(): List<Pair<String, List<String>>> =
        reactionsByEmoji.entries
            .filter { it.value.isNotEmpty() }
            .sortedByDescending { it.value.size }
            .map { it.key to it.value }

    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean {
        val createdMs = createdAt?.toDate()?.time ?: 0L
        return createdMs > 0L && (nowMs - createdMs) >= AUTO_DELETE_MILLIS
    }

    companion object {
        const val AUTO_DELETE_MILLIS = 4L * 60L * 60L * 1000L // 4 hours
        const val MAX_USER_MESSAGE_LENGTH = 300
        const val MAX_STAFF_MESSAGE_LENGTH = 500
        fun maxMessageLengthFor(tier: StaffTier): Int =
            if (tier.isStaff()) MAX_STAFF_MESSAGE_LENGTH else MAX_USER_MESSAGE_LENGTH
    }
}

@Keep
@IgnoreExtraProperties
data class ModerationLog(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val targetUserId: String = "",
    val targetName: String = "",
    val actionType: String = ModActionType.SETTINGS.name,
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun actionTypeEnum(): ModActionType = ModActionType.fromRaw(actionType)
}

@Keep
@IgnoreExtraProperties
data class SafetyReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val reporterName: String = "",
    val roomId: String = "",
    val roomTitle: String = "",
    val roomHostId: String = "",
    val targetUserId: String = "",
    val targetName: String = "",
    val category: String = ReportCategory.HARASSMENT.name,
    val details: String = "",
    val status: String = ReportStatus.OPEN.name,
    val resolutionNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): ReportCategory = ReportCategory.fromRaw(category)
    fun statusEnum(): ReportStatus = ReportStatus.fromRaw(status)
    fun isBusinessDmReport(): Boolean =
        roomId.startsWith("company_") || roomId.startsWith("c1v1_")
    fun isGroupDmReport(): Boolean =
        roomTitle.startsWith("Group DM:", ignoreCase = true) ||
            roomId.startsWith("grp_") ||
            roomId.startsWith("company_")
    fun businessOwnerIdFromReport(): String = when {
        roomId.startsWith("company_") -> roomId.removePrefix("company_")
        roomId.startsWith("c1v1_") -> roomId.removePrefix("c1v1_").substringBefore("_")
        else -> ""
    }
}

data class VipProNameColorOption(
    val label: String,
    val hex: String
)

/**
 * Curated VIP Pro custom username colors.
 * Strictly excludes Red (Admin), Green (Support), and Purple (Room Leader).
 */
val VipProNameColorPalette: List<VipProNameColorOption> = listOf(
    // Blues, Cyans & Teals
    VipProNameColorOption("Cyan", "#00D4FF"),
    VipProNameColorOption("Aqua Glow", "#22D3EE"),
    VipProNameColorOption("Turquoise", "#06B6D4"),
    VipProNameColorOption("Ice Blue", "#7DD3FC"),
    VipProNameColorOption("Sky Blue", "#38BDF8"),
    VipProNameColorOption("Ocean Blue", "#0284C7"),
    VipProNameColorOption("Electric Blue", "#2563EB"),
    VipProNameColorOption("Cobalt Blue", "#1D4ED8"),
    VipProNameColorOption("Teal", "#14B8A6"),
    VipProNameColorOption("Deep Teal", "#0D9488"),
    // Golds, Yellows, Oranges & Warm Tones
    VipProNameColorOption("Lemon Glow", "#FDE047"),
    VipProNameColorOption("Champagne Gold", "#FCD34D"),
    VipProNameColorOption("Sunshine Yellow", "#EAB308"),
    VipProNameColorOption("Gold", "#F59E0B"),
    VipProNameColorOption("Peach Glow", "#FDBA74"),
    VipProNameColorOption("Tangerine", "#FB923C"),
    VipProNameColorOption("Amber Orange", "#F97316"),
    VipProNameColorOption("Copper", "#EA580C"),
    VipProNameColorOption("Warm Bronze", "#D97706"),
    // Pinks & Silvers
    VipProNameColorOption("Bubblegum Pink", "#F9A8D4"),
    VipProNameColorOption("Rose Pink", "#F472B6"),
    VipProNameColorOption("Hot Pink", "#EC4899"),
    VipProNameColorOption("Magenta Pink", "#DB2777"),
    VipProNameColorOption("Silver White", "#E2E8F0")
)

val VipProAllowedNameColorHexSet: Set<String> =
    VipProNameColorPalette.map { it.hex.uppercase() }.toSet()

fun isAllowedVipProNameColorHex(rawHex: String): Boolean {
    val clean = rawHex.trim().uppercase()
    return clean.isEmpty() || clean in VipProAllowedNameColorHexSet
}

/**
 * Curated Admin-only custom username color override palette.
 * Admins may assign any valid 6-digit hex color or choose from these presets,
 * or reset back to default (empty string).
 */
val AdminUsernameColorPalette: List<VipProNameColorOption> = listOf(
    VipProNameColorOption("VIP Purple", "#A855F7"),
    VipProNameColorOption("Electric Violet", "#7C3AED"),
    VipProNameColorOption("Electric Blue", "#2563EB"),
    VipProNameColorOption("Sky Blue", "#38BDF8"),
    VipProNameColorOption("Neon Cyan", "#06B6D4"),
    VipProNameColorOption("Teal", "#14B8A6"),
    VipProNameColorOption("Emerald", "#10B981"),
    VipProNameColorOption("Lime", "#84CC16"),
    VipProNameColorOption("Gold", "#F59E0B"),
    VipProNameColorOption("Sunshine", "#EAB308"),
    VipProNameColorOption("Tangerine", "#F97316"),
    VipProNameColorOption("Coral", "#FB7185"),
    VipProNameColorOption("Hot Pink", "#EC4899"),
    VipProNameColorOption("Magenta", "#D946EF"),
    VipProNameColorOption("Crimson", "#EF4444"),
    VipProNameColorOption("Silver", "#94A3B8")
)

private val ADMIN_USERNAME_HEX_REGEX = Regex("^#[0-9A-F]{6}$")

fun isValidAdminUsernameColorHex(rawHex: String): Boolean {
    val clean = rawHex.trim().uppercase()
    return clean.isEmpty() || ADMIN_USERNAME_HEX_REGEX.matches(clean)
}

fun canonicalPairId(uid1: String, uid2: String): String =
    if (uid1 <= uid2) "${uid1}_${uid2}" else "${uid2}_${uid1}"

enum class FriendshipStatus {
    PENDING,
    ACCEPTED;

    companion object {
        fun fromRaw(raw: String?): FriendshipStatus {
            val clean = raw?.trim().orEmpty()
            return entries.firstOrNull { it.name.equals(clean, ignoreCase = true) } ?: PENDING
        }
    }
}

@Keep
@IgnoreExtraProperties
data class BannedDevice(
    @DocumentId val id: String = "",
    val deviceHash: String = "",
    val bannedUserId: String = "",
    val bannedUserName: String = "",
    val reason: String = "",
    val bannedByUid: String = "",
    val bannedByName: String = "",
    val active: Boolean = true,
    val reportedDeviceFlag: Boolean = false,
    val deletedAccountFlagged: Boolean = false,
    val priorReportCount: Int = 0,
    val returningUserId: String = "",
    val returningUserName: String = "",
    val returningFlagActive: Boolean = false,
    val suspendedUntilMillis: Long = 0L,
    val bounceEvasionFlag: Boolean = false,
    val staffReviewStatus: String = "",
    val reviewedByUid: String = "",
    val reviewedByName: String = "",
    val reviewNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isPendingStaffReview(): Boolean =
        !active && returningFlagActive && staffReviewStatus == "PENDING_STAFF_REVIEW"

    fun isTimedSuspended(nowMs: Long = System.currentTimeMillis()): Boolean =
        !active && suspendedUntilMillis > nowMs

    fun remainingSuspensionLabel(nowMs: Long = System.currentTimeMillis()): String {
        val diffMs = (suspendedUntilMillis - nowMs).coerceAtLeast(0L)
        if (diffMs <= 0L) return ""
        val totalMinutes = ((diffMs + 59_999L) / 60_000L).coerceAtLeast(1L)
        val days = totalMinutes / (24L * 60L)
        val hours = (totalMinutes % (24L * 60L)) / 60L
        val mins = totalMinutes % 60L
        return when {
            days > 0L && hours > 0L -> "${days}d ${hours}h"
            days > 0L -> "${days}d"
            hours > 0L && mins > 0L -> "${hours}h ${mins}m"
            hours > 0L -> "${hours}h"
            else -> "${mins}m"
        }
    }

    fun isFlaggedForUser(uid: String): Boolean {
        if (uid.isBlank() || active || !reportedDeviceFlag) return false
        if (returningFlagActive && returningUserId == uid && staffReviewStatus == "PENDING_STAFF_REVIEW") {
            return true
        }
        val alreadyClearedForThisUser = returningUserId == uid &&
            (staffReviewStatus == "ACCESS_GRANTED" || staffReviewStatus == "RESTRICTED")
        if (alreadyClearedForThisUser) return false
        return deletedAccountFlagged || (bannedUserId.isNotBlank() && bannedUserId != uid)
    }
}

@Keep
@IgnoreExtraProperties
data class DirectoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val bio: String = "",
    val avatarColorHex: String = "#0088FF",
    val photoBase64: String = "",
    val staffTier: String = StaffTier.USER.name,
    val role: String = "",
    val proMember: Boolean = false,
    val proExpiresAtMillis: Long = 0L,
    val proLifetime: Boolean = false,
    val proTier: String = ProTier.FREE.name,
    val priorityChirpOptIn: Boolean = false,
    val profileBoostedUntilMillis: Long = 0L,
    val spotlightFrameUntilMillis: Long = 0L,
    val spotlightFrameColorHex: String = SpotlightFrameColor.ELECTRIC_CYAN.primaryHex,
    val referralCode: String = "",
    val hasClaimedInviteTrial: Boolean = false,
    val inviteTrialExpiresAt: Long? = null,
    val postCount: Long = 0L,
    val profileViewCount: Long = 0L,
    val dmPolicy: String = DmPolicy.OPEN.name,
    val storyFriendsOnly: Boolean = false,
    val hiddenFromDiscovery: Boolean = false,
    val isHidden: Boolean = false,
    val discoverable: Boolean = true,
    val globallyBanned: Boolean = false,
    val isBanned: Boolean = false,
    val isSuspended: Boolean = false,
    val isDeleted: Boolean = false,
    val deletedAccount: Boolean = false,
    val sex: String = UserSex.UNSPECIFIED.name,
    val age: Long = 0L,
    val online: Boolean = false,
    val appearanceStatus: String = PresenceStatus.ONLINE.name,
    val autoIdle: Boolean = false,
    val idleSinceMillis: Long = 0L,
    val totalTimeSpentSec: Long = 0L,
    val acceptedFriendIds: List<String> = emptyList(),
    val disableMessaging: Boolean = false,
    val customDisplayName: String = "",
    val customNameColorHex: String = "",
    val adminUsernameColor: String = "",
    val customMembershipTier: String = "",
    val tempNameColorUntilMillis: Long = 0L,
    val tempVipBadgeUntilMillis: Long = 0L,
    val companySubAccount: Boolean = false,
    val parentCompanyOwnerId: String = "",
    val doNotDisturb: Boolean = false,
    val alwaysPttEnabled: Boolean = false,
    val previousDisplayName: String = "",
    val displayNameChangedAtMillis: Long = 0L,
    val previousBio: String = "",
    val bioChangedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val lastActiveAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    /**
     * Resolves the account's underlying staff role from either [staffTier] or legacy/alternate [role].
     * Missing, null, blank, or `"user"` values safely resolve to [StaffTier.USER].
     */
    fun effectiveStaffRole(): StaffTier {
        val fromTier = StaffTier.fromRaw(staffTier)
        if (fromTier.isStaff()) return fromTier
        return StaffTier.fromRaw(role)
    }

    fun isBannedOrDeleted(): Boolean =
        isBanned || globallyBanned || isDeleted || deletedAccount

    fun isHiddenFromPeopleDiscovery(): Boolean =
        hiddenFromDiscovery || isHidden || !discoverable

    fun isAdminIdentityDisguised(): Boolean =
        effectiveStaffRole() == StaffTier.ADMIN && (
            customDisplayName.isNotBlank() ||
                customNameColorHex.isNotBlank() ||
                (customMembershipTier.isNotBlank() && !customMembershipTier.equals("ADMIN", ignoreCase = true))
            )
    fun effectiveDisplayName(): String = customDisplayName.trim().ifBlank { displayName.trim().ifBlank { handle.trim().ifBlank { "Member" } } }
    fun effectiveHandle(): String {
        if (!isAdminIdentityDisguised()) return handle
        val derived = effectiveDisplayName()
            .lowercase()
            .replace(Regex("[^a-z0-9_]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
            .take(24)
        return if (derived.length >= 2) derived else "vox_member"
    }
    fun effectiveBio(): String = if (isAdminIdentityDisguised()) "" else bio
    fun effectivePhotoBase64(): String = if (isAdminIdentityDisguised()) "" else photoBase64
    fun tierEnum(): StaffTier {
        if (isAdminIdentityDisguised()) {
            return if (customMembershipTier.equals("SUPPORT", ignoreCase = true)) {
                StaffTier.SUPPORT
            } else {
                StaffTier.USER
            }
        }
        return when (customMembershipTier.uppercase()) {
            "ADMIN" -> StaffTier.ADMIN
            "SUPPORT" -> StaffTier.SUPPORT
            "FREE", "PRO", "VIP_PRO", "BUSINESS" -> StaffTier.USER
            else -> effectiveStaffRole()
        }
    }
    fun hasActiveInviteTrial(nowMs: Long = System.currentTimeMillis()): Boolean {
        val exp = inviteTrialExpiresAt ?: return false
        return !companySubAccount && nowMs < exp
    }
    fun isProActive(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (isAdminIdentityDisguised()) {
            return when (customMembershipTier.uppercase()) {
                "SUPPORT", "PRO", "VIP_PRO", "BUSINESS" -> true
                else -> false
            }
        }
        return when (customMembershipTier.uppercase()) {
            "FREE" -> false
            "SUPPORT", "ADMIN", "PRO", "VIP_PRO", "BUSINESS" -> true
            else -> tierEnum().isStaff() ||
                proLifetime ||
                (proMember && proExpiresAtMillis > nowMs) ||
                hasActiveInviteTrial(nowMs) ||
                (!companySubAccount && GlobalVipProEventState.isActive(nowMs))
        }
    }
    fun effectiveProTier(nowMs: Long = System.currentTimeMillis()): ProTier {
        if (isAdminIdentityDisguised()) {
            return when (customMembershipTier.uppercase()) {
                "PRO" -> ProTier.PRO
                "VIP_PRO", "ELITE_PRO", "BUSINESS", "SUPPORT" -> ProTier.VIP_PRO
                else -> ProTier.FREE
            }
        }
        when (customMembershipTier.uppercase()) {
            "FREE" -> return ProTier.FREE
            "PRO" -> return ProTier.PRO
            "VIP_PRO", "ELITE_PRO", "BUSINESS", "SUPPORT", "ADMIN" -> return ProTier.VIP_PRO
        }
        if (StaffTier.fromRaw(staffTier).isStaff()) return ProTier.VIP_PRO
        val base = when {
            proLifetime || (proMember && proExpiresAtMillis > nowMs) -> {
                val parsed = ProTier.fromRaw(proTier)
                if (parsed == ProTier.FREE) ProTier.PRO else parsed
            }
            hasActiveInviteTrial(nowMs) -> ProTier.PRO
            else -> ProTier.FREE
        }
        if (!companySubAccount &&
            GlobalVipProEventState.isActive(nowMs) &&
            base.ordinal < ProTier.VIP_PRO.ordinal
        ) {
            return ProTier.VIP_PRO
        }
        return base
    }
    fun isBusinessAccount(nowMs: Long = System.currentTimeMillis()): Boolean = false
    fun canUseVipProNameColor(nowMs: Long = System.currentTimeMillis()): Boolean =
        tierEnum() == StaffTier.ADMIN
    fun hasVipProfileBadge(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (isAdminIdentityDisguised()) {
            return customMembershipTier.equals("VIP_PRO", ignoreCase = true)
        }
        return !tierEnum().isStaff() && (effectiveProTier(nowMs).hasVipProfileBadge || tempVipBadgeUntilMillis > nowMs)
    }
    fun maxGroupDmMembers(nowMs: Long = System.currentTimeMillis()): Int =
        if (tierEnum().isStaff()) 50 else effectiveProTier(nowMs).maxGroupDmMembers
    fun maxAlwaysPttDms(nowMs: Long = System.currentTimeMillis()): Int =
        effectiveProTier(nowMs).maxAlwaysPttDms
    fun maxPrivateRoomUsers(nowMs: Long = System.currentTimeMillis()): Int {
        if (tierEnum().isStaff()) return ChatRoom.ELITE_MAX_PRIVATE_USERS
        if (companySubAccount) return ChatRoom.FREE_MAX_PRIVATE_USERS
        if (!isProActive(nowMs) && customMembershipTier.isBlank()) return ChatRoom.FREE_MAX_PRIVATE_USERS
        val customUpper = customMembershipTier.trim().uppercase()
        if (customUpper == "ELITE_PRO" || customUpper == "ELITE" || customUpper == "BUSINESS") {
            return ChatRoom.ELITE_MAX_PRIVATE_USERS
        }
        val rawUpper = proTier.trim().uppercase()
        if (rawUpper == "ELITE_PRO" || rawUpper == "ELITE" || rawUpper == "BUSINESS") {
            return ChatRoom.ELITE_MAX_PRIVATE_USERS
        }
        return effectiveProTier(nowMs).maxPrivateRoomUsers
    }
    fun isProfileBoosted(nowMs: Long = System.currentTimeMillis()): Boolean =
        !isAdminIdentityDisguised() && profileBoostedUntilMillis > nowMs
    fun hasActiveSpotlightFrame(nowMs: Long = System.currentTimeMillis()): Boolean =
        !isAdminIdentityDisguised() && spotlightFrameUntilMillis > nowMs
    fun activeSpotlightColorHex(nowMs: Long = System.currentTimeMillis()): String? =
        if (hasActiveSpotlightFrame(nowMs)) spotlightFrameColorHex else null
    fun dmPolicyEnum(): DmPolicy = DmPolicy.fromRaw(dmPolicy)
    fun sexEnum(): UserSex = UserSex.fromRaw(sex)
    fun appearanceStatusEnum(): PresenceStatus = PresenceStatus.fromRaw(appearanceStatus)
    fun formattedTimeSpent(): String = formatAppTimeSpent(totalTimeSpentSec)
    fun effectiveAge(): Int = if (age in 13L..120L) age.toInt() else 0
    fun isMinor13To17(): Boolean = !companySubAccount && !tierEnum().isStaff() && effectiveAge() in 13..17
    fun isAdult18Plus(): Boolean = companySubAccount || effectiveAge() >= 18

    /**
     * Youth Safety Visibility Rule:
     * Users aged 13-17 cannot be searched or seen in Discovery by 18+ users.
     * VOX Staff & Admins retain visibility for moderation and safety protection.
     */
    fun isVisibleToViewer(viewerIsAdult18Plus: Boolean, viewerIsStaff: Boolean): Boolean {
        if (viewerIsStaff) return true
        if (viewerIsAdult18Plus && isMinor13To17()) return false
        return true
    }

    /**
     * Returns true only if the user explicitly has online = true AND their last heartbeat
     * is within the stale safety window (protects against abrupt device power-loss/kills).
     */
    fun isCurrentlyOnline(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (!online) return false
        val lastMs = lastActiveAt?.toDate()?.time
            ?: updatedAt?.toDate()?.time
            ?: return true
        return (nowMillis - lastMs) <= ONLINE_STALE_WINDOW_MS
    }

    /** True connectivity status independent of user's chosen appearance preference. */
    fun trueStatus(nowMillis: Long = System.currentTimeMillis()): PresenceStatus =
        if (isCurrentlyOnline(nowMillis)) PresenceStatus.ONLINE else PresenceStatus.OFFLINE

    /**
     * Status shown to a viewer:
     * - Offline whenever app is closed or connectivity heartbeat expired.
     * - If the user manually selected Idle/Offline in Settings, regular users see that choice
     *   while Admins & Support still see Online.
     * - If the user is set to Online in Settings and has autoIdle == true (screen off >= 15m),
     *   viewers see Idle.
     */
    fun displayedStatusFor(
        viewerIsStaff: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): PresenceStatus {
        val trulyOnline = isCurrentlyOnline(nowMillis)
        if (!trulyOnline) return PresenceStatus.OFFLINE
        val manual = appearanceStatusEnum()
        if (manual != PresenceStatus.ONLINE) {
            return if (viewerIsStaff) PresenceStatus.ONLINE else manual
        }
        if (autoIdle) return PresenceStatus.IDLE
        return PresenceStatus.ONLINE
    }

    /** True when the user is truly online but hiding their status as Idle or Offline in settings. */
    fun isHidingTrueOnlineStatus(nowMillis: Long = System.currentTimeMillis()): Boolean =
        isCurrentlyOnline(nowMillis) && appearanceStatusEnum() != PresenceStatus.ONLINE

    /** Epoch millis representing when this user became Idle (for "last seen x minutes ago"). */
    fun effectiveIdleSinceMillis(
        viewerIsStaff: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): Long? {
        val displayed = displayedStatusFor(viewerIsStaff = viewerIsStaff, nowMillis = nowMillis)
        val showForManualStaff = viewerIsStaff &&
            isCurrentlyOnline(nowMillis) &&
            appearanceStatusEnum() == PresenceStatus.IDLE
        if (displayed != PresenceStatus.IDLE && !showForManualStaff) return null
        val candidate = when {
            idleSinceMillis > 0L -> idleSinceMillis
            else -> lastActiveAt?.toDate()?.time ?: 0L
        }
        return candidate.takeIf { it > 0L }
    }

    /** Formatted "last seen x minutes ago" string when Idle, or null otherwise. */
    fun idleLastSeenText(
        viewerIsStaff: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): String? {
        val sinceMs = effectiveIdleSinceMillis(viewerIsStaff = viewerIsStaff, nowMillis = nowMillis)
            ?: return null
        return formatLastSeenMinutesAgo(sinceMs, nowMillis)
    }

    /** Epoch millis representing when this user was last seen (for Idle or Offline status). */
    fun effectiveLastSeenMillis(
        viewerIsStaff: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): Long? {
        val displayed = displayedStatusFor(viewerIsStaff = viewerIsStaff, nowMillis = nowMillis)
        val hidingForStaff = viewerIsStaff && isHidingTrueOnlineStatus(nowMillis)
        if (displayed == PresenceStatus.ONLINE && !hidingForStaff) return null
        val candidate = when {
            displayed == PresenceStatus.IDLE || (hidingForStaff && appearanceStatusEnum() == PresenceStatus.IDLE) -> {
                idleSinceMillis.takeIf { it > 0L }
                    ?: lastActiveAt?.toDate()?.time
                    ?: updatedAt?.toDate()?.time
                    ?: 0L
            }
            isCurrentlyOnline(nowMillis) -> {
                idleSinceMillis.takeIf { it > 0L }
                    ?: lastActiveAt?.toDate()?.time
                    ?: updatedAt?.toDate()?.time
                    ?: 0L
            }
            else -> {
                lastActiveAt?.toDate()?.time
                    ?: updatedAt?.toDate()?.time
                    ?: idleSinceMillis.takeIf { it > 0L }
                    ?: 0L
            }
        }
        return candidate.takeIf { it > 0L }
    }

    /** Formatted "last seen x time" label when Offline, Idle, or hiding online status. */
    fun lastSeenText(
        viewerIsStaff: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): String? {
        val sinceMs = effectiveLastSeenMillis(viewerIsStaff = viewerIsStaff, nowMillis = nowMillis)
            ?: return null
        return formatLastSeenAgo(sinceMs, nowMillis)
    }

    companion object {
        const val ONLINE_STALE_WINDOW_MS = 20L * 60L * 1000L
        const val AUTO_IDLE_SCREEN_OFF_MS = 15L * 60L * 1000L
    }
}

@Keep
@IgnoreExtraProperties
data class Friendship(
    @DocumentId val id: String = "",
    val userIds: List<String> = emptyList(),
    val requesterId: String = "",
    val requesterName: String = "",
    val requesterHandle: String = "",
    val requesterColorHex: String = "#0088FF",
    val requesterTier: String = StaffTier.USER.name,
    val recipientId: String = "",
    val recipientName: String = "",
    val recipientHandle: String = "",
    val recipientColorHex: String = "#0088FF",
    val recipientTier: String = StaffTier.USER.name,
    val status: String = FriendshipStatus.PENDING.name,
    val familyFriendRequest: Boolean = false,
    val familyFriendConfirmed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): FriendshipStatus = FriendshipStatus.fromRaw(status)
    fun isAccepted(): Boolean = statusEnum() == FriendshipStatus.ACCEPTED
    fun isIncomingFor(myUid: String): Boolean {
        val cleanMyUid = myUid.trim()
        return cleanMyUid.isNotEmpty() && statusEnum() == FriendshipStatus.PENDING && recipientId.trim() == cleanMyUid
    }
    fun isOutgoingFor(myUid: String): Boolean {
        val cleanMyUid = myUid.trim()
        return cleanMyUid.isNotEmpty() && statusEnum() == FriendshipStatus.PENDING && requesterId.trim() == cleanMyUid
    }

    fun otherUserId(myUid: String): String {
        val cleanMyUid = myUid.trim()
        val req = requesterId.trim()
        val rec = recipientId.trim()
        if (cleanMyUid.isNotEmpty()) {
            if (req == cleanMyUid && rec.isNotEmpty() && rec != cleanMyUid) return rec
            if (rec == cleanMyUid && req.isNotEmpty() && req != cleanMyUid) return req
            userIds.firstOrNull { it.isNotBlank() && it.trim() != cleanMyUid }?.let { return it.trim() }
            val docId = id.trim()
            if (docId.isNotEmpty()) {
                when {
                    docId.startsWith("${cleanMyUid}_") -> {
                        val candidate = docId.removePrefix("${cleanMyUid}_").trim()
                        if (candidate.isNotEmpty() && candidate != cleanMyUid) return candidate
                    }
                    docId.endsWith("_${cleanMyUid}") -> {
                        val candidate = docId.removeSuffix("_${cleanMyUid}").trim()
                        if (candidate.isNotEmpty() && candidate != cleanMyUid) return candidate
                    }
                }
            }
        }
        return if (req == cleanMyUid) rec else req.ifEmpty { rec }
    }
    fun otherName(myUid: String): String {
        val otherUid = otherUserId(myUid)
        val stored = if (requesterId.trim() == myUid.trim()) recipientName else requesterName
        return LiveDisplayNameRegistry.resolve(otherUid, stored)
    }
    fun otherHandle(myUid: String): String = if (requesterId.trim() == myUid.trim()) recipientHandle else requesterHandle
    fun otherColorHex(myUid: String): String = if (requesterId.trim() == myUid.trim()) recipientColorHex else requesterColorHex
    fun otherTier(myUid: String): StaffTier = LiveDisplayNameRegistry.resolveTier(
        otherUserId(myUid),
        StaffTier.fromRaw(if (requesterId.trim() == myUid.trim()) recipientTier else requesterTier)
    )
}

@Keep
@IgnoreExtraProperties
data class DirectThread(
    @DocumentId val id: String = "",
    val participantIds: List<String> = emptyList(),
    @get:PropertyName("isGroup") @field:PropertyName("isGroup") val isGroup: Boolean = false,
    val groupName: String = "",
    val creatorId: String = "",
    val hostId: String = "",
    val groupAdminId: String = "",
    val adminId: String = "",
    val groupAdminTalking: Boolean = false,
    val groupSupportIds: List<String> = emptyList(),
    val modIds: List<String> = emptyList(),
    val companyOwnerId: String = "",
    val groupSupervisorIds: List<String> = emptyList(),
    val staffHelpRequested: Boolean = false,
    val staffHelpRequestedAtMillis: Long = 0L,
    val staffHelpReason: String = "",
    val staffHelpJoinedIds: List<String> = emptyList(),
    val reportStaffAccessOpen: Boolean = false,
    val lastReportedAtMillis: Long = 0L,
    val lastReportSummary: String = "",
    val groupDisabled: Boolean = false,
    val groupDisabledReason: String = "",
    val groupDisabledByName: String = "",
    val pttAllowedUserIds: List<String> = emptyList(),
    val participantNamesById: Map<String, String> = emptyMap(),
    val invitedByUserId: Map<String, String> = emptyMap(),
    val lastInvitedUserId: String = "",
    val lastRemovedUserId: String = "",
    val kickedUserIds: List<String> = emptyList(),
    val mutedUserIds: List<String> = emptyList(),
    val bouncedUntilByUserId: Map<String, Long> = emptyMap(),
    val bouncedNamesByUserId: Map<String, String> = emptyMap(),
    val bannedUserIds: List<String> = emptyList(),
    val bannedNamesByUserId: Map<String, String> = emptyMap(),
    val pttRestrictedUserIds: List<String> = emptyList(),
    val voiceNoteRestrictedUserIds: List<String> = emptyList(),
    val typingRestrictedUserIds: List<String> = emptyList(),
    val callingRestrictedUserIds: List<String> = emptyList(),
    val targetedPttActive: Boolean = false,
    val targetedPttHostId: String = "",
    val targetedPttUserIds: List<String> = emptyList(),
    val blockedByUserIds: List<String> = emptyList(),
    val userAId: String = "",
    val userAName: String = "",
    val userAColorHex: String = "#0088FF",
    val userATier: String = StaffTier.USER.name,
    val userBId: String = "",
    val userBName: String = "",
    val userBColorHex: String = "#0088FF",
    val userBTier: String = StaffTier.USER.name,
    val lastMessageText: String = "",
    val lastMessageSenderId: String = "",
    val lastSenderId: String = "",
    val lastSenderName: String = "",
    val unreadByUserIds: List<String> = emptyList(),
    val pttEnabledUserIds: List<String> = emptyList(),
    val alwaysPttUserIds: List<String> = emptyList(),
    val pttVoiceToTextUserIds: List<String> = emptyList(),
    val pttDndUserIds: List<String> = emptyList(),
    val pttListenOnlyUserIds: List<String> = emptyList(),
    val videoBroadcasterIds: List<String> = emptyList(),
    val disappearingDurationSec: Long = 0L,
    val readReceiptsDisabledByUserIds: List<String> = emptyList(),
    val readTimestampsByUserId: Map<String, Long> = emptyMap(),
    val lastAlertSenderId: String = "",
    val lastAlertSenderName: String = "",
    val lastAlertAtMillis: Long = 0L,
    val pinnedMessageId: String = "",
    val pinnedMessageText: String = "",
    val pinnedMessageSenderName: String = "",
    val pinnedByUserId: String = "",
    val pinnedByName: String = "",
    val pinnedAtMillis: Long = 0L,
    val pinnedMessageIds: List<String> = emptyList(),
    val pinnedMessagePreviewsById: Map<String, String> = emptyMap(),
    val talkStreakCount: Int = 0,
    val talkStreakLastMutualDay: String = "",
    val lastMessageDayByUserId: Map<String, String> = emptyMap(),
    val priorityChirpOptInUserIds: List<String> = emptyList(),
    val lastPriorityChirpAtMillis: Long = 0L,
    val lastPriorityChirpSenderId: String = "",
    val lastPriorityChirpSenderName: String = "",
    val lastPriorityChirpMessage: String = "",
    val lastPriorityChirpPoints: Int = 0,
    val lastPriorityChirpAcknowledgedBy: List<String> = emptyList(),
    val bannerText: String = "",
    val bannerAuthorId: String = "",
    val bannerAuthorName: String = "",
    val bannerColorHex: String = "",
    val bannerCreatedAtMillis: Long = 0L,
    val bannerExpiresAtMillis: Long = 0L,
    val voxOfficial: Boolean = false,
    val lastBeepAtMillis: Long = 0L,
    val lastBeepSenderId: String = "",
    val lastBeepSenderName: String = "",
    val anonymousModeDisabled: Boolean = false,
    @get:PropertyName("isBroadcastOnly") @field:PropertyName("isBroadcastOnly") val isBroadcastOnly: Boolean = false,
    val groupAlwaysPttEnabled: Boolean = false,
    val groupAlwaysPttDisabledByUserIds: List<String> = emptyList(),
    val lastGroupAlertId: String = "",
    val lastGroupAlertTitle: String = "",
    val lastGroupAlertMessage: String = "",
    val lastGroupAlertSenderId: String = "",
    val lastGroupAlertSenderName: String = "",
    val lastGroupAlertAtMillis: Long = 0L,
    val lastGroupAlertTargetUserIds: List<String> = emptyList(),
    val typingByUserId: Map<String, Long> = emptyMap(),
    val voiceCallState: String = "",
    val voiceCallId: String = "",
    val voiceCallCallerId: String = "",
    val voiceCallCallerName: String = "",
    val voiceCallStartedAtMillis: Long = 0L,
    val voiceCallAcceptedByIds: List<String> = emptyList(),
    val voiceCallDeclinedByIds: List<String> = emptyList(),
    val pttMicOverrideAtMillis: Long = 0L,
    val pttMicOverrideByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun otherUserId(myUid: String): String {
        val activeParticipants = participantIds.filter { it.isNotBlank() }
        val fromPair = when {
            userAId.isNotBlank() && userAId == myUid -> userBId
            userBId.isNotBlank() && userBId == myUid -> userAId
            userAId.isNotBlank() && userAId != myUid -> userAId
            userBId.isNotBlank() && userBId != myUid -> userBId
            else -> ""
        }
        if (fromPair.isNotBlank() && fromPair != myUid &&
            (activeParticipants.isEmpty() || activeParticipants.contains(fromPair))
        ) {
            return fromPair
        }
        return activeParticipants.firstOrNull { it != myUid }
            ?: fromPair.takeIf { it.isNotBlank() && it != myUid }.orEmpty()
    }
    fun otherName(myUid: String): String {
        val otherUid = otherUserId(myUid)
        val stored = when {
            otherUid.isNotBlank() && otherUid == userAId -> userAName.trim()
            otherUid.isNotBlank() && otherUid == userBId -> userBName.trim()
            userAId == myUid -> userBName.trim()
            else -> userAName.trim()
        }.ifBlank {
            if (otherUid.isNotBlank()) participantNamesById[otherUid]?.trim().orEmpty() else ""
        }
        return LiveDisplayNameRegistry.resolve(otherUid, stored)
    }
    fun otherColorHex(myUid: String): String {
        val otherUid = otherUserId(myUid)
        return when {
            otherUid.isNotBlank() && otherUid == userAId -> userAColorHex
            otherUid.isNotBlank() && otherUid == userBId -> userBColorHex
            userAId == myUid -> userBColorHex
            else -> userAColorHex
        }
    }
    fun otherTier(myUid: String): StaffTier {
        val otherUid = otherUserId(myUid)
        val raw = when {
            otherUid.isNotBlank() && otherUid == userAId -> userATier
            otherUid.isNotBlank() && otherUid == userBId -> userBTier
            userAId == myUid -> userBTier
            else -> userATier
        }
        return LiveDisplayNameRegistry.resolveTier(otherUid, StaffTier.fromRaw(raw))
    }
    fun activeLiveActivities(
        myUid: String,
        nowMs: Long = System.currentTimeMillis()
    ): List<Pair<String, DmLiveActivityType>> = typingByUserId.entries
        .mapNotNull { (uid, rawVal) ->
            if (uid.isBlank() || uid == myUid) return@mapNotNull null
            val (type, expiresAt) = decodeLiveActivityEntry(rawVal)
            if (expiresAt > nowMs) Triple(uid, type, expiresAt) else null
        }
        .sortedBy { it.third }
        .map { it.first to it.second }

    fun activeTypingUserIds(
        myUid: String,
        nowMs: Long = System.currentTimeMillis()
    ): List<String> = activeLiveActivities(myUid = myUid, nowMs = nowMs).map { it.first }

    fun formatLiveActivity(
        myUid: String,
        nowMs: Long = System.currentTimeMillis(),
        nameLookup: (String) -> String? = { null }
    ): DmLiveActivity? {
        val active = activeLiveActivities(myUid = myUid, nowMs = nowMs)
        if (active.isEmpty()) return null
        val dominantType = when {
            active.any { it.second == DmLiveActivityType.RECORDING_PTT } -> DmLiveActivityType.RECORDING_PTT
            active.any { it.second == DmLiveActivityType.VOICE_TO_TEXT } -> DmLiveActivityType.VOICE_TO_TEXT
            active.any { it.second == DmLiveActivityType.LISTENING_CLIP } -> DmLiveActivityType.LISTENING_CLIP
            else -> DmLiveActivityType.TYPING
        }
        val matchingUids = active
            .filter { it.second == dominantType }
            .map { it.first }
        val names = matchingUids.map { uid ->
            nameLookup(uid)?.takeIf { it.isNotBlank() }
                ?: LiveDisplayNameRegistry.resolveOrNull(uid)
                ?: participantNamesById[uid]?.takeIf { it.isNotBlank() }
                ?: when (uid) {
                    userAId -> userAName.takeIf { it.isNotBlank() }
                    userBId -> userBName.takeIf { it.isNotBlank() }
                    else -> null
                }
                ?: "Someone"
        }.distinct()
        val label = when (dominantType) {
            DmLiveActivityType.RECORDING_PTT -> when (names.size) {
                0 -> null
                1 -> "${names[0]} is recording PTT..."
                2 -> "${names[0]} and ${names[1]} are recording PTT..."
                else -> "${names[0]}, ${names[1]} and ${names.size - 2} others are recording PTT..."
            }
            DmLiveActivityType.VOICE_TO_TEXT -> null
            DmLiveActivityType.LISTENING_CLIP -> when (names.size) {
                0 -> null
                1 -> "${names[0]} is listening to your clip..."
                2 -> "${names[0]} and ${names[1]} are listening to your clip..."
                else -> "${names[0]}, ${names[1]} and ${names.size - 2} others are listening..."
            }
            DmLiveActivityType.TYPING -> when (names.size) {
                0 -> null
                1 -> "${names[0]} is typing..."
                2 -> "${names[0]} and ${names[1]} are typing..."
                else -> "${names[0]}, ${names[1]} and ${names.size - 2} others are typing..."
            }
        } ?: return null
        return DmLiveActivity(type = dominantType, label = label)
    }

    fun formatTypingLabel(
        myUid: String,
        nowMs: Long = System.currentTimeMillis(),
        nameLookup: (String) -> String? = { null }
    ): String? = formatLiveActivity(
        myUid = myUid,
        nowMs = nowMs,
        nameLookup = nameLookup
    )?.label
    fun isUnreadFor(myUid: String): Boolean = unreadByUserIds.contains(myUid)
    fun isBroadcastingVideo(uid: String): Boolean = videoBroadcasterIds.contains(uid)
    fun isUserKicked(uid: String): Boolean = kickedUserIds.contains(uid)
    @Exclude
    fun isLivePttInviteSignal(): Boolean =
        voiceCallId.startsWith(LIVE_PTT_INVITE_ID_PREFIX)

    fun isIncomingVoiceCallRingingFor(
        uid: String,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (isLivePttInviteSignal()) return false
        if (uid.isBlank() || voxOfficial || hasAnyBlock() || isUserKicked(uid)) return false
        if (voiceCallState != VOICE_CALL_RINGING || voiceCallId.isBlank()) return false
        if (voiceCallCallerId.isBlank() || voiceCallCallerId == uid) return false
        if (voiceCallAcceptedByIds.contains(uid) || voiceCallDeclinedByIds.contains(uid)) return false
        return voiceCallStartedAtMillis <= 0L || (nowMs - voiceCallStartedAtMillis) <= VOICE_CALL_RING_TIMEOUT_MS
    }
    fun isOutgoingVoiceCallRingingFor(
        uid: String,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (isLivePttInviteSignal()) return false
        if (uid.isBlank() || voiceCallState != VOICE_CALL_RINGING || voiceCallId.isBlank()) return false
        if (voiceCallCallerId != uid) return false
        return voiceCallStartedAtMillis <= 0L || (nowMs - voiceCallStartedAtMillis) <= VOICE_CALL_RING_TIMEOUT_MS
    }
    @Exclude
    fun isVoiceCallActiveSignal(): Boolean =
        !isLivePttInviteSignal() && voiceCallState == VOICE_CALL_ACTIVE && voiceCallId.isNotBlank()

    fun isIncomingLivePttInviteFor(
        uid: String,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (!isLivePttInviteSignal()) return false
        if (uid.isBlank() || voxOfficial || hasAnyBlock() || isUserKicked(uid)) return false
        val validState = voiceCallState == VOICE_CALL_RINGING ||
            (isGroupConversation() && voiceCallState == VOICE_CALL_ACTIVE)
        if (!validState || voiceCallId.isBlank()) return false
        if (voiceCallCallerId.isBlank() || voiceCallCallerId == uid) return false
        if (voiceCallAcceptedByIds.contains(uid) || voiceCallDeclinedByIds.contains(uid)) return false
        return voiceCallStartedAtMillis <= 0L || (nowMs - voiceCallStartedAtMillis) <= VOICE_CALL_RING_TIMEOUT_MS
    }

    fun isOutgoingLivePttInvitePendingFor(
        uid: String,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (!isLivePttInviteSignal()) return false
        if (uid.isBlank() || voiceCallState != VOICE_CALL_RINGING || voiceCallId.isBlank()) return false
        if (voiceCallCallerId != uid) return false
        return voiceCallStartedAtMillis <= 0L || (nowMs - voiceCallStartedAtMillis) <= VOICE_CALL_RING_TIMEOUT_MS
    }

    fun isOutgoingLivePttInviteAcceptedFor(uid: String): Boolean =
        isLivePttInviteSignal() &&
            uid.isNotBlank() &&
            voiceCallCallerId == uid &&
            voiceCallState == VOICE_CALL_ACTIVE &&
            voiceCallAcceptedByIds.any { it.isNotBlank() && it != uid }

    fun isOutgoingLivePttInviteRejectedFor(uid: String): Boolean =
        isLivePttInviteSignal() &&
            uid.isNotBlank() &&
            voiceCallCallerId == uid &&
            (voiceCallState == VOICE_CALL_REJECTED ||
                (!isGroupConversation() && voiceCallDeclinedByIds.any { it.isNotBlank() && it != uid }))
    fun effectiveCreatorId(): String =
        creatorId.ifBlank { hostId.ifBlank { groupAdminId.ifBlank { userAId.ifBlank { participantIds.firstOrNull().orEmpty() } } } }

    fun effectiveHostId(): String =
        hostId.ifBlank { creatorId.ifBlank { groupAdminId.ifBlank { userAId.ifBlank { participantIds.firstOrNull().orEmpty() } } } }

    fun effectiveGroupAdminId(): String =
        adminId.ifBlank {
            groupAdminId.ifBlank { hostId.ifBlank { creatorId.ifBlank { userAId.ifBlank { participantIds.firstOrNull().orEmpty() } } } }
        }

    fun isCreatorOrHost(uid: String): Boolean =
        uid.isNotBlank() && (
            (adminId.isNotBlank() && adminId == uid) ||
                (creatorId.isNotBlank() && creatorId == uid) ||
                (hostId.isNotBlank() && hostId == uid) ||
                effectiveGroupAdminId() == uid
            )

    fun isGroupAdmin(uid: String): Boolean =
        isGroupConversation() && uid.isNotBlank() && isCreatorOrHost(uid)
    fun isGroupMod(uid: String): Boolean =
        isGroupConversation() && uid.isNotBlank() && !isGroupAdmin(uid) &&
            (modIds.contains(uid) || groupSupportIds.contains(uid))
    fun isGroupSupport(uid: String): Boolean = isGroupMod(uid)
    fun isGroupSupervisor(uid: String): Boolean = isGroupConversation() && uid.isNotBlank() && groupSupervisorIds.contains(uid)
    @Exclude
    fun isCompanyThread(): Boolean = isGroup && companyOwnerId.isNotBlank()
    fun hasStaffAccessOpen(): Boolean = staffHelpRequested || reportStaffAccessOpen
    @Exclude
    fun isAdminEscalationRequested(): Boolean =
        staffHelpRequested && staffHelpReason.startsWith("[ADMIN REQUESTED", ignoreCase = true)
    fun inviterOf(targetUid: String): String =
        if (targetUid.isBlank()) "" else invitedByUserId[targetUid].orEmpty()

    fun wasInvitedBy(targetUid: String, actorUid: String): Boolean =
        targetUid.isNotBlank() && actorUid.isNotBlank() && invitedByUserId[targetUid] == actorUid

    fun canModerateMember(
        actorUid: String,
        targetUid: String,
        actorTier: StaffTier = StaffTier.USER,
        targetTier: StaffTier = StaffTier.USER
    ): Boolean {
        if (!isGroupConversation() || actorUid.isBlank() || targetUid.isBlank() || actorUid == targetUid) return false
        if (targetTier == StaffTier.ADMIN && actorTier != StaffTier.ADMIN) return false
        if (targetTier == StaffTier.SUPPORT && !actorTier.isStaff()) return false
        if (actorTier == StaffTier.ADMIN) return true
        if (actorTier == StaffTier.SUPPORT) return !targetTier.isAdmin()
        if (isGroupAdmin(actorUid)) return !targetTier.isStaff()
        // Group DM Mods (and Supervisors) can moderate regular members only — never the Group DM Admin or fellow Mods.
        if (isGroupMod(actorUid) || isGroupSupervisor(actorUid)) {
            return !isGroupAdmin(targetUid) &&
                !isGroupMod(targetUid) &&
                !isGroupSupervisor(targetUid) &&
                !targetTier.isStaff()
        }
        return false
    }

    fun canRemoveMember(
        actorUid: String,
        targetUid: String,
        actorTier: StaffTier,
        targetTier: StaffTier
    ): Boolean {
        val isMultiOrInvited = isGroupConversation() || invitedByUserId.containsKey(targetUid)
        if (!isMultiOrInvited || actorUid.isBlank() || targetUid.isBlank() || targetUid == actorUid) return false
        if (!participantIds.contains(targetUid)) return false
        if (companyOwnerId.isNotBlank() && targetUid == companyOwnerId) return false
        if (participantIds.size <= 1) return false
        // Protect VOX Admin & Support staff from being removed by regular DM hosts/members,
        // and protect VOX Admins from being removed by Support staff.
        if (targetTier == StaffTier.ADMIN && actorTier != StaffTier.ADMIN) return false
        if (targetTier == StaffTier.SUPPORT && !actorTier.isStaff()) return false
        // Regular members and Group Mods cannot remove the DM creator/host.
        if (!actorTier.isStaff() && isCreatorOrHost(targetUid)) return false
        return when {
            actorTier == StaffTier.ADMIN -> true
            actorTier == StaffTier.SUPPORT -> true
            isCreatorOrHost(actorUid) -> true
            isGroupMod(actorUid) && !isGroupMod(targetUid) && !isGroupSupervisor(targetUid) -> true
            wasInvitedBy(targetUid, actorUid) -> true
            else -> false
        }
    }

    fun canModerateGroup(uid: String): Boolean = isGroupAdmin(uid) || isGroupMod(uid) || isGroupSupervisor(uid)
    fun canManageWorkOrders(uid: String, isAppAdmin: Boolean = false): Boolean =
        isGroup && uid.isNotBlank() && (isGroupAdmin(uid) || isGroupSupervisor(uid) || (companyOwnerId == uid) || isAppAdmin)
    fun requiresAdminPttSelection(): Boolean = isGroup && participantIds.size > PTT_ADMIN_SELECTION_THRESHOLD
    fun isPttAllowedInGroup(uid: String, isAppAdmin: Boolean = false): Boolean =
        !requiresAdminPttSelection() || isGroupAdmin(uid) || isAppAdmin || pttAllowedUserIds.contains(uid)
    fun isPttRestrictedInGroup(uid: String, staffTier: StaffTier = StaffTier.USER): Boolean =
        isGroupConversation() && uid.isNotBlank() && !isGroupAdmin(uid) && !staffTier.isStaff() && pttRestrictedUserIds.contains(uid)
    fun isVoiceNoteRestrictedInGroup(uid: String, staffTier: StaffTier = StaffTier.USER): Boolean =
        isGroupConversation() && uid.isNotBlank() && !isGroupAdmin(uid) && !staffTier.isStaff() && voiceNoteRestrictedUserIds.contains(uid)
    fun isTypingRestrictedInGroup(uid: String, staffTier: StaffTier = StaffTier.USER): Boolean =
        isGroupConversation() && uid.isNotBlank() && !isGroupAdmin(uid) && !staffTier.isStaff() && typingRestrictedUserIds.contains(uid)
    fun isCallingRestrictedInGroup(uid: String, staffTier: StaffTier = StaffTier.USER): Boolean =
        isGroupConversation() && uid.isNotBlank() && !isGroupAdmin(uid) && !staffTier.isStaff() && callingRestrictedUserIds.contains(uid)
    fun canMemberPtt(uid: String, staffTier: StaffTier = StaffTier.USER): Boolean =
        !isPttRestrictedInGroup(uid, staffTier) && isPttAllowedInGroup(uid, staffTier == StaffTier.ADMIN)
    fun canMemberVoiceNote(uid: String, staffTier: StaffTier = StaffTier.USER): Boolean =
        !isVoiceNoteRestrictedInGroup(uid, staffTier)
    fun canMemberType(uid: String, staffTier: StaffTier = StaffTier.USER): Boolean =
        !isTypingRestrictedInGroup(uid, staffTier)
    fun canMemberCall(uid: String, staffTier: StaffTier = StaffTier.USER): Boolean =
        !isCallingRestrictedInGroup(uid, staffTier)
    @Exclude
    fun isTargetedPttActiveNow(): Boolean =
        isGroupConversation() && targetedPttActive && targetedPttHostId.isNotBlank() && targetedPttUserIds.isNotEmpty()
    fun isIncludedInTargetedPtt(uid: String): Boolean =
        !isTargetedPttActiveNow() || uid == targetedPttHostId || targetedPttUserIds.contains(uid)
    fun effectiveLiveKitPttRoomKey(): String =
        if (isTargetedPttActiveNow()) "${id}__targeted_${targetedPttHostId}" else id
    fun isTargetedByLastGroupAlert(uid: String): Boolean =
        isGroupConversation() &&
            uid.isNotBlank() &&
            lastGroupAlertSenderId != uid &&
            (lastGroupAlertTargetUserIds.isEmpty() || lastGroupAlertTargetUserIds.contains(uid))
    fun isBlockedByGroupAdminTalking(uid: String, isAppAdmin: Boolean = false): Boolean =
        isGroupConversation() && groupAdminTalking && !isGroupAdmin(uid) && !isAppAdmin
    fun hasAnonymousModeDisabled(): Boolean = isGroupConversation() && anonymousModeDisabled
    @Exclude
    fun isBroadcastOnlyEnabled(): Boolean = isGroupConversation() && isBroadcastOnly
    fun canPostInBroadcast(uid: String, staffTier: StaffTier = StaffTier.USER): Boolean {
        if (!isBroadcastOnlyEnabled()) return true
        if (uid.isBlank()) return false
        return isCreatorOrHost(uid) ||
            isGroupAdmin(uid) ||
            isGroupMod(uid) ||
            isGroupSupervisor(uid) ||
            staffTier.isStaff()
    }
    fun isBroadcastRestrictedFor(uid: String, staffTier: StaffTier = StaffTier.USER): Boolean =
        isBroadcastOnlyEnabled() && !canPostInBroadcast(uid, staffTier)
    @Exclude
    fun isGroupAlwaysPttEnabled(): Boolean = isGroupConversation() && groupAlwaysPttEnabled
    fun isMemberSelfDisabledGroupAlwaysPtt(uid: String): Boolean =
        isGroupConversation() && uid.isNotBlank() && groupAlwaysPttDisabledByUserIds.contains(uid)
    fun isEffectiveGroupAlwaysPttFor(uid: String): Boolean =
        isGroupConversation() && groupAlwaysPttEnabled && (uid.isBlank() || !groupAlwaysPttDisabledByUserIds.contains(uid))
    fun groupRoleBadgeFor(uid: String, memberStaffTier: StaffTier = StaffTier.USER): String? = when {
        memberStaffTier == StaffTier.ADMIN -> "VOX Admin"
        memberStaffTier == StaffTier.SUPPORT -> "VOX Support"
        isGroupAdmin(uid) -> "Group Admin"
        isGroupSupervisor(uid) -> "Supervisor"
        isGroupMod(uid) -> "Group Mod"
        else -> null
    }
    fun isMutedInGroup(uid: String): Boolean =
        isGroupConversation() && !isGroupAdmin(uid) && mutedUserIds.contains(uid)
    fun isBannedInGroup(uid: String): Boolean = isGroupConversation() && bannedUserIds.contains(uid)
    fun groupBounceUntilMillis(uid: String): Long = bouncedUntilByUserId[uid] ?: 0L
    fun isBouncedInGroup(uid: String, nowMs: Long = System.currentTimeMillis()): Boolean =
        isGroupConversation() && groupBounceUntilMillis(uid) > nowMs
    fun activeGroupBounces(nowMs: Long = System.currentTimeMillis()): List<Pair<String, Long>> =
        bouncedUntilByUserId.entries
            .filter { it.value > nowMs }
            .sortedBy { it.value }
            .map { it.key to it.value }
    fun bouncedGroupDisplayName(uid: String): String =
        bouncedNamesByUserId[uid]?.takeIf { it.isNotBlank() }
            ?: participantNamesById[uid]?.takeIf { it.isNotBlank() }
            ?: "Member"
    fun bannedGroupDisplayName(uid: String): String =
        bannedNamesByUserId[uid]?.takeIf { it.isNotBlank() }
            ?: participantNamesById[uid]?.takeIf { it.isNotBlank() }
            ?: "Member"
    fun remainingGroupBounceLabel(uid: String, nowMs: Long = System.currentTimeMillis()): String {
        val diffMs = (groupBounceUntilMillis(uid) - nowMs).coerceAtLeast(0L)
        if (diffMs <= 0L) return ""
        val totalMinutes = ((diffMs + 59_999L) / 60_000L).coerceAtLeast(1L)
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L
        return when {
            hours > 0L && mins > 0L -> "${hours}h ${mins}m remaining"
            hours > 0L -> "${hours}h remaining"
            else -> "${mins}m remaining"
        }
    }
    fun isBlockedBy(uid: String): Boolean = blockedByUserIds.contains(uid)
    fun hasAnyBlock(): Boolean = blockedByUserIds.isNotEmpty()
    fun isPttEnabledFor(uid: String): Boolean = pttEnabledUserIds.contains(uid)
    fun isOtherPttEnabled(myUid: String): Boolean = pttEnabledUserIds.any { it != myUid }
    fun isMutualPttActive(myUid: String): Boolean =
        isPttEnabledFor(myUid) && pttEnabledUserIds.any { it != myUid }
    fun isPttDndEnabledFor(uid: String): Boolean = pttDndUserIds.contains(uid)
    fun isPttListenOnlyEnabledFor(uid: String): Boolean = pttListenOnlyUserIds.contains(uid)
    fun hasAnyLiveAudioListenerOtherThan(senderUid: String): Boolean {
        val others = participantIds.filter { it.isNotBlank() && it != senderUid }
        return others.any { otherId ->
            !pttDndUserIds.contains(otherId) &&
                (pttEnabledUserIds.contains(otherId) || pttListenOnlyUserIds.contains(otherId))
        }
    }
    fun areAllOtherParticipantsInDnd(senderUid: String): Boolean {
        val others = participantIds.filter { it.isNotBlank() && it != senderUid }
        return others.isNotEmpty() && others.all { pttDndUserIds.contains(it) }
    }
    @Exclude
    fun isDisappearingEnabled(): Boolean = disappearingDurationSec > 0L
    fun disappearingLabel(): String = formatDisappearingDuration(disappearingDurationSec)
    fun isReadReceiptsEnabledFor(uid: String): Boolean = !readReceiptsDisabledByUserIds.contains(uid)
    fun areReadReceiptsMutual(myUid: String, otherUid: String): Boolean =
        isReadReceiptsEnabledFor(myUid) && isReadReceiptsEnabledFor(otherUid)
    fun lastReadMillisFor(uid: String): Long = readTimestampsByUserId[uid] ?: 0L
    fun allPinnedMessageIds(): List<String> {
        val combined = linkedSetOf<String>()
        pinnedMessageIds.forEach { raw ->
            val clean = raw.trim()
            if (clean.isNotEmpty()) combined.add(clean)
        }
        if (pinnedMessageId.isNotBlank()) {
            pinnedMessageId.split(',')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .forEach { combined.add(it) }
        }
        return combined.take(MAX_PINNED_MESSAGES)
    }

    fun primaryPinnedMessageId(): String = allPinnedMessageIds().firstOrNull().orEmpty()

    fun isMessagePinned(messageId: String): Boolean {
        if (messageId.isBlank()) return false
        return allPinnedMessageIds().contains(messageId)
    }

    fun pinnedMessageCount(): Int = allPinnedMessageIds().size

    fun hasPinnedMessage(): Boolean = allPinnedMessageIds().isNotEmpty()

    fun pinnedPreviewFor(messageId: String): Pair<String, String> {
        val packed = pinnedMessagePreviewsById[messageId].orEmpty()
        if (packed.isNotBlank()) {
            val sepIdx = packed.indexOf(PINNED_PREVIEW_SEPARATOR)
            if (sepIdx >= 0) {
                val sender = packed.substring(0, sepIdx).ifBlank { "Message" }
                val text = packed.substring(sepIdx + 1).ifBlank { "Pinned message" }
                return sender to text
            }
            return "Message" to packed
        }
        if (messageId == primaryPinnedMessageId()) {
            return pinnedMessageSenderName.ifBlank { "Message" } to pinnedMessageText.ifBlank { "Pinned message" }
        }
        return "Message" to "Pinned message"
    }
    fun activeTalkStreakCount(
        todayKey: String = utcDayKey(),
        yesterdayKey: String = utcYesterdayKey()
    ): Int {
        if (isGroupConversation() || talkStreakCount <= 0) return 0
        return if (talkStreakLastMutualDay == todayKey || talkStreakLastMutualDay == yesterdayKey) {
            talkStreakCount
        } else 0
    }
    fun isTalkStreakExpiringToday(
        todayKey: String = utcDayKey(),
        yesterdayKey: String = utcYesterdayKey()
    ): Boolean = activeTalkStreakCount(todayKey, yesterdayKey) >= 3 && talkStreakLastMutualDay == yesterdayKey
    fun isPriorityChirpOptedIn(uid: String): Boolean = priorityChirpOptInUserIds.contains(uid)
    fun hasActivePriorityChirpFor(uid: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (isGroupConversation() || lastPriorityChirpAtMillis <= 0L) return false
        if (lastPriorityChirpSenderId.isBlank() || lastPriorityChirpSenderId == uid) return false
        if (lastPriorityChirpAcknowledgedBy.contains(uid)) return false
        // Keep unacknowledged priority chirp pinned at top for up to 24 hours
        return (nowMs - lastPriorityChirpAtMillis) <= 24L * 60L * 60L * 1000L
    }
    fun hasActiveBanner(nowMs: Long = System.currentTimeMillis()): Boolean =
        bannerText.isNotBlank() && bannerExpiresAtMillis > nowMs
    fun bannerEffectiveCreatedAtMillis(): Long =
        when {
            bannerCreatedAtMillis > 0L -> bannerCreatedAtMillis
            bannerExpiresAtMillis > 0L -> (bannerExpiresAtMillis - 86_400_000L).coerceAtLeast(0L)
            else -> 0L
        }
    fun bannerDateTimeLine(): String =
        formatUrgentBannerDateTimeLine(bannerEffectiveCreatedAtMillis())
    fun bannerRemainingLabel(nowMs: Long = System.currentTimeMillis()): String =
        formatRemainingHoursLabel(bannerExpiresAtMillis, nowMs)
    @Exclude
    fun isGiftReceivedThread(): Boolean =
        voxOfficial && isGiftReceivedThreadId(id)

    @Exclude
    fun shouldRevertGroupToDirectDm(): Boolean {
        if (!isGroup || voxOfficial || companyOwnerId.isNotBlank()) return false
        val distinctCount = participantIds.asSequence().filter { it.isNotBlank() }.distinct().count()
        return distinctCount == 2
    }

    @Exclude
    fun isGroupConversation(): Boolean {
        val distinctCount = participantIds.asSequence().filter { it.isNotBlank() }.distinct().count()
        if (distinctCount > 2) return true
        if (!isGroup) return false
        if (companyOwnerId.isNotBlank()) return true
        return distinctCount != 2
    }

    fun effectiveLastSenderId(): String = lastMessageSenderId.ifBlank { lastSenderId }

    fun resolveParticipantName(uid: String): String {
        if (uid.isBlank()) return ""
        return LiveDisplayNameRegistry.resolveOrNull(uid)?.takeIf { it.isNotBlank() }
            ?: participantNamesById[uid]?.trim()?.takeIf { it.isNotBlank() }
            ?: when (uid) {
                userAId -> userAName.trim().takeIf { it.isNotBlank() }
                userBId -> userBName.trim().takeIf { it.isNotBlank() }
                else -> null
            }
            ?: ""
    }

    fun resolveLastSenderName(myUid: String): String {
        if (isGiftReceivedThread()) return GIFT_RECEIVED_TITLE
        if (voxOfficial) return "VOX"
        val senderUid = effectiveLastSenderId()
        if (senderUid.isNotBlank() && senderUid == myUid) return "You"
        val lastSenderNameMatches = lastSenderName.trim().isNotBlank() &&
            (lastSenderId.isBlank() || senderUid.isBlank() || lastSenderId == senderUid)
        if (senderUid.isNotBlank()) {
            LiveDisplayNameRegistry.resolveOrNull(senderUid)?.takeIf { it.isNotBlank() }?.let { return it }
            resolveParticipantName(senderUid).takeIf { it.isNotBlank() }?.let { return it }
            if (lastSenderNameMatches) return lastSenderName.trim()
        }
        if (lastSenderNameMatches) return lastSenderName.trim()
        return if (isGroupConversation()) "Member" else otherName(myUid).ifBlank { "Private Message" }
    }

    /**
     * Detects legacy auto-generated participant-list group names (e.g. "Alice, Bob & Carol")
     * that include the signed-in user's own name so we can dynamically render only the OTHER
     * group members instead of telling the user they are replying to themselves.
     * Genuine custom group names (e.g. "Weekend Squad") return false and are preserved as-is.
     */
    fun isAutoGeneratedParticipantGroupName(myUid: String): Boolean {
        val raw = groupName.trim()
        if (raw.isBlank()) return false
        val tokens = raw.split(Regex("\\s*(?:,|&|\\band\\b)\\s*", RegexOption.IGNORE_CASE))
            .map { it.trim() }
            .filter { it.isNotBlank() }
        if (tokens.size < 2) return false
        val myNames = buildSet {
            if (myUid.isNotBlank()) {
                resolveParticipantName(myUid).trim().takeIf { it.isNotBlank() }?.let { add(it.lowercase()) }
                participantNamesById[myUid]?.trim()?.takeIf { it.isNotBlank() }?.let { add(it.lowercase()) }
                if (userAId == myUid) userAName.trim().takeIf { it.isNotBlank() }?.let { add(it.lowercase()) }
                if (userBId == myUid) userBName.trim().takeIf { it.isNotBlank() }?.let { add(it.lowercase()) }
            }
        }
        val allKnownNames = buildSet {
            addAll(myNames)
            add("member")
            participantIds.forEach { pid ->
                resolveParticipantName(pid).trim().takeIf { it.isNotBlank() }?.let { add(it.lowercase()) }
                participantNamesById[pid]?.trim()?.takeIf { it.isNotBlank() }?.let { add(it.lowercase()) }
            }
            participantNamesById.values.forEach { n ->
                n.trim().takeIf { it.isNotBlank() }?.let { add(it.lowercase()) }
            }
            userAName.trim().takeIf { it.isNotBlank() }?.let { add(it.lowercase()) }
            userBName.trim().takeIf { it.isNotBlank() }?.let { add(it.lowercase()) }
        }
        val normalizedTokens = tokens.map { it.removePrefix("@").trim().lowercase() }
        if (normalizedTokens.all { it in allKnownNames }) return true
        val containsMe = myNames.isNotEmpty() && normalizedTokens.any { it in myNames }
        if (!containsMe) return false
        val matchedCount = normalizedTokens.count { it in allKnownNames }
        return matchedCount >= 2 || (raw.contains(",") && raw.contains("&"))
    }

    fun hasCustomGroupTitle(myUid: String): Boolean =
        isGroupConversation() && groupName.isNotBlank() && !isAutoGeneratedParticipantGroupName(myUid)

    fun otherGroupParticipantIds(myUid: String): List<String> {
        val excluded = buildSet {
            if (myUid.isNotBlank()) add(myUid)
            addAll(kickedUserIds)
            addAll(bannedUserIds)
        }
        val baseIds = if (participantIds.isNotEmpty()) {
            participantIds
        } else {
            participantNamesById.keys.toList()
        }
        return baseIds
            .asSequence()
            .filter { it.isNotBlank() && it !in excluded }
            .distinct()
            .toList()
    }

    fun lockScreenGroupTitle(
        myUid: String,
        nameTransform: ((String, String) -> String)? = null
    ): String {
        if (isGiftReceivedThread()) return GIFT_RECEIVED_TITLE
        if (voxOfficial) return "VOX"
        if (!isGroupConversation()) {
            val peerUid = otherUserId(myUid)
            val base = otherName(myUid).ifBlank { "Private Message" }
            return if (nameTransform != null && peerUid.isNotBlank()) nameTransform(peerUid, base) else base
        }
        if (hasCustomGroupTitle(myUid)) {
            return groupName.trim()
        }
        val candidateIds = otherGroupParticipantIds(myUid)
        val otherNames = candidateIds
            .mapNotNull { pid ->
                val raw = resolveParticipantName(pid).takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val resolved = nameTransform?.invoke(pid, raw)?.trim().orEmpty().ifBlank { raw }
                resolved.takeIf { it.isNotBlank() }
            }
            .distinct()
        return when {
            otherNames.size == 2 -> "${otherNames[0]} & ${otherNames[1]}"
            otherNames.size == 3 -> otherNames.joinToString(", ")
            otherNames.size > 3 -> "${otherNames.take(3).joinToString(", ")} +${otherNames.size - 3}"
            otherNames.size == 1 -> {
                val extraCount = (candidateIds.size - 1).coerceAtLeast(0)
                if (extraCount > 0) "${otherNames[0]} +$extraCount" else "${otherNames[0]} (Group)"
            }
            else -> "Group DM (${participantIds.size.coerceAtLeast(3)})"
        }
    }

    fun displayTitle(myUid: String): String {
        if (isGiftReceivedThread()) return GIFT_RECEIVED_TITLE
        if (voxOfficial) return "VOX"
        if (!isGroupConversation()) return otherName(myUid)
        if (hasCustomGroupTitle(myUid)) return groupName.trim()
        val candidateIds = otherGroupParticipantIds(myUid)
        val otherNames = candidateIds
            .mapNotNull { uid -> resolveParticipantName(uid).takeIf { it.isNotBlank() } }
            .distinct()
        return if (otherNames.isNotEmpty()) {
            otherNames.take(3).joinToString(", ")
        } else {
            "Group Chat (${participantIds.size})"
        }
    }
    fun memberNamesSummary(): String {
        val candidateIds = if (participantIds.isNotEmpty()) participantIds else participantNamesById.keys.toList()
        val names = candidateIds.mapNotNull { uid ->
            LiveDisplayNameRegistry.resolveOrNull(uid)
                ?: participantNamesById[uid]?.trim()?.takeIf { it.isNotBlank() }
        }
        return if (names.isNotEmpty()) names.joinToString(" · ") else "${participantIds.size} members"
    }
    @Exclude
    fun isCompanySubOneOnOne(): Boolean = !isGroup && companyOwnerId.isNotBlank()

    companion object {
        const val VOX_OFFICIAL_SENDER_ID = "vox_official_system"
        const val FREE_MAX_GROUP_MEMBERS = 5
        const val PRO_MAX_GROUP_MEMBERS = 10
        const val PRO_SECONDARY_GROUP_MEMBERS = 5
        const val VIP_PRO_MAX_GROUP_MEMBERS = 20
        const val VIP_PRO_SECONDARY_GROUP_MEMBERS = 10
        const val BUSINESS_MAX_GROUP_MEMBERS = 50
        const val MAX_GROUP_MEMBERS = 50
        const val MAX_PINNED_MESSAGES = 20
        const val PINNED_PREVIEW_SEPARATOR = '\u001F'

        fun encodePinnedPreview(senderName: String, previewText: String): String {
            val safeSender = senderName.replace(PINNED_PREVIEW_SEPARATOR, ' ').trim().ifBlank { "Member" }.take(40)
            val safeText = previewText.replace(PINNED_PREVIEW_SEPARATOR, ' ').trim().ifBlank { "Pinned message" }.take(220)
            return "$safeSender$PINNED_PREVIEW_SEPARATOR$safeText"
        }

        const val GIFT_RECEIVED_THREAD_PREFIX = "vox_gift_received_"
        const val GIFT_RECEIVED_TITLE = "Gift Received"

        fun voxOfficialThreadId(recipientUid: String): String = "vox_official_$recipientUid"
        fun giftReceivedThreadId(recipientUid: String): String = "$GIFT_RECEIVED_THREAD_PREFIX$recipientUid"
        fun isGiftReceivedThreadId(threadId: String): Boolean = threadId.startsWith(GIFT_RECEIVED_THREAD_PREFIX)
        const val PTT_ADMIN_SELECTION_THRESHOLD = 15

        val DISAPPEARING_OPTIONS_SEC = listOf(0L, 30L, 300L, 3600L, 43200L)

        fun formatDisappearingDuration(seconds: Long): String = when (seconds) {
            30L -> "30s"
            300L -> "5m"
            3600L -> "1h"
            43200L, 86400L -> "12h"
            else -> "Off"
        }

        const val VOICE_CALL_RINGING = "RINGING"
        const val VOICE_CALL_ACTIVE = "ACTIVE"
        const val VOICE_CALL_REJECTED = "REJECTED"
        const val VOICE_CALL_ENDED = "ENDED"
        const val VOICE_CALL_RING_TIMEOUT_MS = 50_000L
        const val LIVE_PTT_INVITE_ID_PREFIX = "ptt_invite_"

        const val ACTIVITY_OFFSET_RECORDING_PTT = 100_000_000_000_000L
        const val ACTIVITY_OFFSET_LISTENING_CLIP = 200_000_000_000_000L
        const val ACTIVITY_OFFSET_VOICE_TO_TEXT = 300_000_000_000_000L

        fun encodeLiveActivityValue(
            type: DmLiveActivityType,
            expiresAtMillis: Long
        ): Long = when (type) {
            DmLiveActivityType.TYPING -> expiresAtMillis
            DmLiveActivityType.RECORDING_PTT -> expiresAtMillis + ACTIVITY_OFFSET_RECORDING_PTT
            DmLiveActivityType.LISTENING_CLIP -> expiresAtMillis + ACTIVITY_OFFSET_LISTENING_CLIP
            DmLiveActivityType.VOICE_TO_TEXT -> expiresAtMillis + ACTIVITY_OFFSET_VOICE_TO_TEXT
        }

        fun decodeLiveActivityEntry(rawValue: Long): Pair<DmLiveActivityType, Long> = when {
            rawValue >= ACTIVITY_OFFSET_VOICE_TO_TEXT ->
                DmLiveActivityType.VOICE_TO_TEXT to (rawValue - ACTIVITY_OFFSET_VOICE_TO_TEXT)
            rawValue >= ACTIVITY_OFFSET_LISTENING_CLIP ->
                DmLiveActivityType.LISTENING_CLIP to (rawValue - ACTIVITY_OFFSET_LISTENING_CLIP)
            rawValue >= ACTIVITY_OFFSET_RECORDING_PTT ->
                DmLiveActivityType.RECORDING_PTT to (rawValue - ACTIVITY_OFFSET_RECORDING_PTT)
            else ->
                DmLiveActivityType.TYPING to rawValue
        }
    }
}

enum class DmLiveActivityType {
    TYPING,
    RECORDING_PTT,
    VOICE_TO_TEXT,
    LISTENING_CLIP
}

data class DmLiveActivity(
    val type: DmLiveActivityType,
    val label: String
)

enum class AdminMembershipEditAction {
    KEEP,
    VOX_PRO,
    VIP_PRO,
    REMOVE
}

enum class AdminTimedPerkAction {
    KEEP,
    GRANT,
    REMOVE
}

data class AdminUserPerkEdits(
    val bonusPttMinutes: Long? = null,
    val bonusVoiceMinutes: Long? = null,
    val membershipAction: AdminMembershipEditAction = AdminMembershipEditAction.KEEP,
    val membershipDays: Int = 30,
    val membershipHours: Int? = null,
    val membershipLifetime: Boolean = false,
    val unlimitedPassAction: AdminTimedPerkAction = AdminTimedPerkAction.KEEP,
    val unlimitedPtt: Boolean = true,
    val unlimitedVoice: Boolean = true,
    val unlimitedVideo: Boolean = false,
    val unlimitedPassDays: Int = 7,
    val unlimitedPassForever: Boolean = false,
    // Null = Keep unchanged, 0 = Remove/Clear, >0 = Grant for N hours from now
    val tempVipBadgeHours: Int? = null,
    val tempNameColorHours: Int? = null,
    val spotlightFrameHours: Int? = null,
    val spotlightFrameColorHex: String? = null,
    val profileBoostHours: Int? = null,
    val profileViewersHours: Int? = null,
    // Null = Keep unchanged, "ALL" = unlock all, or specific PttThemeStyle / PttChirpStyle id
    val grantPttThemeId: String? = null,
    val grantPttChirpId: String? = null,
    // Null = Keep unchanged, "" = Reset to default, "#RRGGBB" = Set Admin custom username color override
    val adminUsernameColor: String? = null,
    // Map of RestrictableFeature.key -> true (permanently disabled) / false (enabled)
    val disabledFeatureOverrides: Map<String, Boolean> = emptyMap()
) {
    val hasAnyChange: Boolean
        get() = bonusPttMinutes != null ||
            bonusVoiceMinutes != null ||
            membershipAction != AdminMembershipEditAction.KEEP ||
            unlimitedPassAction != AdminTimedPerkAction.KEEP ||
            tempVipBadgeHours != null ||
            tempNameColorHours != null ||
            spotlightFrameHours != null ||
            profileBoostHours != null ||
            profileViewersHours != null ||
            !grantPttThemeId.isNullOrBlank() ||
            !grantPttChirpId.isNullOrBlank() ||
            adminUsernameColor != null
}

@Keep
@IgnoreExtraProperties
data class DmAccessPass(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val recipientId: String = "",
    val recipientName: String = "",
    val priceCents: Long = 500L,
    val creatorShareCents: Long = 0L,
    val platformShareCents: Long = 500L,
    val active: Boolean = true,
    val kicked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isCurrentlyAllowed(): Boolean = active && !kicked
}

@Keep
@IgnoreExtraProperties
data class DirectMessage(
    @DocumentId val id: String = "",
    val threadId: String = "",
    val participantIds: List<String> = emptyList(),
    val companyOwnerId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderTier: String = StaffTier.USER.name,
    val text: String = "",
    val imageBase64: String = "",
    val audioBase64: String = "",
    val audioDurationSec: Long = 0L,
    val expiresAtMillis: Long = 0L,
    val messageType: String = TYPE_TEXT,
    val reactionsByUserId: Map<String, String> = emptyMap(),
    val hideSenderName: Boolean = false,
    val hiddenByUserIds: List<String> = emptyList(),
    val edited: Boolean = false,
    @get:PropertyName("isSaved") @field:PropertyName("isSaved") val isSaved: Boolean = false,
    val savedBy: String? = null,
    @get:PropertyName("isUrgent") @field:PropertyName("isUrgent") val isUrgent: Boolean = false,
    val targetUserIds: List<String> = emptyList(),
    val acknowledgedBy: List<String> = emptyList(),
    val acknowledgedAtByUserId: Map<String, Long> = emptyMap(),
    val alertRepliesByUserId: Map<String, String> = emptyMap(),
    val seenBy: List<String> = emptyList(),
    val listenedBy: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun senderTierEnum(): StaffTier = LiveDisplayNameRegistry.resolveTier(senderId, StaffTier.fromRaw(senderTier))
    fun resolvedSenderName(isOfficialVoxThread: Boolean = false): String {
        if (isOfficialVoxThread || senderId == DirectThread.VOX_OFFICIAL_SENDER_ID) return senderName
        return LiveDisplayNameRegistry.resolve(senderId, senderName)
    }
    fun isNameHiddenFor(viewerUid: String): Boolean = hideSenderName && senderId != viewerUid
    fun isHiddenFor(viewerUid: String): Boolean = viewerUid.isNotBlank() && hiddenByUserIds.contains(viewerUid)
    fun hasVoiceNote(): Boolean = audioBase64.isNotBlank() && !isQuickVideo()
    fun isViewOnceSnap(): Boolean = imageBase64.isNotBlank() && text.trim().startsWith(VIEW_ONCE_SNAP_MARKER)
    fun isQuickVideo(): Boolean = imageBase64.isNotBlank() && text.trim().startsWith(QUICK_VIDEO_MARKER)
    fun quickVideoBase64(): String = if (isQuickVideo()) imageBase64 + audioBase64 else ""
    fun viewOnceCaption(): String = if (isViewOnceSnap()) text.trim().removePrefix(VIEW_ONCE_SNAP_MARKER).trim() else text
    fun isPhotoMessage(): Boolean = imageBase64.isNotBlank() && !isQuickVideo()
    fun isVideoMessage(): Boolean = isQuickVideo()
    fun isSavedMediaItem(): Boolean = isPhotoMessage() || isVideoMessage()
    fun isSaveableInChat(): Boolean =
        !isSystemNotice() &&
            !isPriorityChirp() &&
            !isGroupUrgentAlert() &&
            !isPingKnock() &&
            (text.isNotBlank() || imageBase64.isNotBlank() || isQuickVideo() || audioBase64.isNotBlank())
    fun savedDisplayText(): String = when {
        isViewOnceSnap() -> viewOnceCaption()
        isQuickVideo() -> text.trim().removePrefix(QUICK_VIDEO_MARKER).trim()
        else -> text.trim()
    }
    fun isViewOnceConsumedForSender(isGroup: Boolean): Boolean {
        if (!isViewOnceSnap()) return false
        return if (!isGroup) {
            hiddenByUserIds.any { it.isNotBlank() && it != senderId }
        } else {
            val recipients = participantIds.filter { it.isNotBlank() && it != senderId }
            recipients.isNotEmpty() && recipients.all { it in hiddenByUserIds }
        }
    }
    fun isScreenshotNotice(): Boolean = messageType == TYPE_SCREENSHOT
    fun isSupportHandoffNotice(): Boolean = messageType == TYPE_SUPPORT_HANDOFF
    fun isPriorityChirp(): Boolean = messageType == TYPE_PRIORITY_CHIRP
    fun isGroupUrgentAlert(): Boolean = isUrgent || messageType == TYPE_GROUP_URGENT_ALERT
    fun isTargetedToUser(uid: String): Boolean =
        uid.isNotBlank() && (targetUserIds.isEmpty() || targetUserIds.contains(uid) || senderId == uid)
    fun isAcknowledgedBy(uid: String): Boolean =
        uid.isNotBlank() && (acknowledgedBy.contains(uid) || acknowledgedAtByUserId.containsKey(uid))
    fun acknowledgedTimestampFor(uid: String): Long = acknowledgedAtByUserId[uid] ?: 0L
    fun alertReplyFor(uid: String): String = alertRepliesByUserId[uid]?.trim().orEmpty()
    fun acknowledgedCount(): Int =
        (acknowledgedBy + acknowledgedAtByUserId.keys).filter { it.isNotBlank() }.distinct().size
    fun hasBeenSeenBy(uid: String): Boolean = uid.isNotBlank() && (senderId == uid || seenBy.contains(uid))
    fun hasBeenListenedBy(uid: String): Boolean = uid.isNotBlank() && (senderId == uid || listenedBy.contains(uid))
    fun isAudioReceiptMessage(): Boolean = hasVoiceNote()
    fun isReceiptEligible(): Boolean =
        !isSystemNotice() &&
            !isPingKnock() &&
            (text.isNotBlank() || imageBase64.isNotBlank() || audioBase64.isNotBlank())
    fun isPingKnock(): Boolean =
        messageType.equals(TYPE_PING, ignoreCase = true) ||
            com.example.media.PingKnockManager.isPingKnockMessage(text, messageType)
    fun isPingAcceptedReply(): Boolean =
        com.example.media.PingKnockManager.isPingAcceptedReply(text)
    fun isSystemNotice(): Boolean = isScreenshotNotice() || isSupportHandoffNotice()
    fun isStandaloneThumbsUp(): Boolean =
        !isSystemNotice() && !isPriorityChirp() && !isGroupUrgentAlert() && !isPingKnock() && imageBase64.isBlank() && audioBase64.isBlank() && text.trim() in ALLOWED_REACTIONS
    fun myReaction(myUid: String): String? = reactionsByUserId[myUid]?.takeIf { it.isNotBlank() }
    fun groupedReactions(): List<Pair<String, Int>> =
        reactionsByUserId.values
            .filter { it.isNotBlank() }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }
    fun reactorUserIdsFor(emoji: String): List<String> =
        reactionsByUserId.entries
            .filter { it.value == emoji }
            .map { it.key }
    fun isDisappearing(): Boolean = expiresAtMillis > 0L

    /**
     * Returns true if this message is still unread by at least one other participant in [thread].
     * Uses both [DirectThread.unreadByUserIds] (always cleared when a user opens/reads the chat,
     * even when read receipts are turned off) and [DirectThread.readTimestampsByUserId] (precise
     * per-message read watermark when available).
     *
     * When [includeRemoteReadGrace] is true, messages that another participant read within the
     * last [POST_READ_REMOTE_PURGE_GRACE_MILLIS] are also spared briefly so remote devices do not
     * delete them from Firestore while the recipient is still reading them.
     */
    fun isUnreadByAnyRecipient(
        thread: DirectThread,
        nowMs: Long = System.currentTimeMillis(),
        currentUserId: String = "",
        includeRemoteReadGrace: Boolean = false
    ): Boolean {
        val recipients = thread.participantIds.filter { it.isNotBlank() && it != senderId }
        if (recipients.isEmpty()) return false
        val msgCreatedMs = createdAt?.toDate()?.time ?: 0L
        return recipients.any { recipientId ->
            val recipientLastReadMs = thread.lastReadMillisFor(recipientId)
            val alreadyReadByTimestamp = recipientLastReadMs > 0L &&
                msgCreatedMs > 0L &&
                recipientLastReadMs >= msgCreatedMs
            if (recipientId in thread.unreadByUserIds) {
                !alreadyReadByTimestamp
            } else if (includeRemoteReadGrace &&
                recipientId != currentUserId &&
                alreadyReadByTimestamp &&
                nowMs >= recipientLastReadMs &&
                (nowMs - recipientLastReadMs) < POST_READ_REMOTE_PURGE_GRACE_MILLIS
            ) {
                true
            } else {
                false
            }
        }
    }

    fun isPastNaturalExpiration(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (expiresAtMillis > 0L && nowMs >= expiresAtMillis) return true
        val createdMs = createdAt?.toDate()?.time ?: 0L
        return createdMs > 0L && (nowMs - createdMs) >= DEFAULT_SELF_DELETE_MILLIS
    }

    fun isExpired(
        nowMs: Long = System.currentTimeMillis(),
        isPinned: Boolean = false
    ): Boolean {
        if (isPinned || isSaved) return false
        return isPastNaturalExpiration(nowMs)
    }
    fun remainingExpiryLabel(nowMs: Long = System.currentTimeMillis()): String {
        if (expiresAtMillis <= 0L) return ""
        val remSec = ((expiresAtMillis - nowMs).coerceAtLeast(0L) + 999L) / 1000L
        return when {
            remSec <= 0L -> "0s"
            remSec < 60L -> "${remSec}s"
            remSec < 3600L -> "${(remSec + 59L) / 60L}m"
            else -> "${(remSec + 3599L) / 3600L}h"
        }
    }

    companion object {
        const val DEFAULT_SELF_DELETE_MILLIS = 12L * 60L * 60L * 1000L // 12 hours
        const val FREE_SAVED_MEDIA_LIMIT = 15
        const val UNREAD_PROTECTED_TAIL_COUNT = 5
        const val POST_READ_REMOTE_PURGE_GRACE_MILLIS = 30_000L

        /**
         * Returns the IDs of up to the last [UNREAD_PROTECTED_TAIL_COUNT] (5) conversation
         * messages in [thread] that are still unread by at least one recipient and must NOT
         * be auto-deleted or hidden as expired until read.
         */
        fun computeUnreadProtectedTailIds(
            messages: List<DirectMessage>,
            thread: DirectThread?,
            currentUserId: String = "",
            nowMs: Long = System.currentTimeMillis(),
            includeRemoteReadGrace: Boolean = false
        ): Set<String> {
            if (thread == null || messages.isEmpty()) return emptySet()
            val lastFive = messages
                .asSequence()
                .filter { it.id.isNotBlank() && !it.isSystemNotice() }
                .sortedWith(
                    compareBy<DirectMessage>(
                        { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE },
                        { it.id }
                    )
                )
                .toList()
                .takeLast(UNREAD_PROTECTED_TAIL_COUNT)

            return lastFive
                .filter { msg ->
                    msg.isUnreadByAnyRecipient(
                        thread = thread,
                        nowMs = nowMs,
                        currentUserId = currentUserId,
                        includeRemoteReadGrace = includeRemoteReadGrace
                    )
                }
                .mapTo(mutableSetOf()) { it.id }
        }

        const val MAX_USER_MESSAGE_LENGTH = 300
        const val MAX_STAFF_MESSAGE_LENGTH = 500
        fun maxMessageLengthFor(tier: StaffTier): Int =
            if (tier.isStaff()) MAX_STAFF_MESSAGE_LENGTH else MAX_USER_MESSAGE_LENGTH
        const val TYPE_TEXT = "TEXT"
        const val TYPE_SCREENSHOT = "SCREENSHOT"
        const val TYPE_SUPPORT_HANDOFF = "SUPPORT_HANDOFF"
        const val TYPE_PRIORITY_CHIRP = "PRIORITY_CHIRP"
        const val TYPE_GROUP_URGENT_ALERT = "GROUP_URGENT_ALERT"
        const val TYPE_PING = "ping"
        const val VIEW_ONCE_SNAP_MARKER = "[[VOX_VIEW_ONCE_SNAP]]"
        const val QUICK_VIDEO_MARKER = "[[VOX_DM_VIDEO]]"
        val QUICK_REACTIONS = listOf("❤️", "👍", "😂", "😮", "😢", "🔥")
        val ALLOWED_REACTIONS = listOf(
            "❤️", "👍", "😂", "😮", "😢", "🔥",
            "🤣", "😍", "🥰", "😘", "😊", "😁",
            "😎", "🥳", "🤩", "😇", "🤗", "🤭",
            "😏", "😉", "🤪", "😜", "🤓", "🫠",
            "🥺", "😭", "😳", "😲", "🤯", "😱",
            "😤", "😡", "🤬", "🙄", "🤔", "🤨",
            "😐", "😬", "😅", "😴", "🤮", "🤕",
            "💀", "🤡", "👻", "😈", "👽", "🤖",
            "👎", "👏", "🙌", "🙏", "🤝", "🫶",
            "🫡", "✌️", "🤞", "👌", "🤙", "💪",
            "👀", "👋", "🤦", "🤷", "💯", "✨",
            "🎉", "🎊", "👑", "🏆", "🥇", "🎯",
            "⚡", "🌟", "💎", "🚀", "💖", "💙",
            "💚", "💜", "🖤", "🤍", "💔", "❤️‍🔥",
            "🎵", "☕", "🍕", "🍻", "🌹", "✅"
        )
    }
}

@Keep
@IgnoreExtraProperties
data class ProfilePost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorColorHex: String = "#0088FF",
    val authorPhotoBase64: String = "",
    val authorTier: String = StaffTier.USER.name,
    val text: String = "",
    val imageBase64: String = "",
    val locked: Boolean = false,
    val unlockPricePoints: Long = 2L,
    val unlockedByUserIds: List<String> = emptyList(),
    val boostedAtMillis: Long = 0L,
    val boostedUntilMillis: Long = 0L,
    val likedByUserIds: List<String> = emptyList(),
    val reactionsByEmoji: Map<String, List<String>> = emptyMap(),
    val commentCount: Long = 0L,
    val shareCount: Long = 0L,
    val viewCount: Long = 0L,
    val sharedFromPostId: String = "",
    val sharedFromAuthorId: String = "",
    val sharedFromAuthorName: String = "",
    val sharedFromAuthorHandle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun authorTierEnum(): StaffTier = LiveDisplayNameRegistry.resolveTier(authorId, StaffTier.fromRaw(authorTier))
    fun resolvedAuthorName(): String = LiveDisplayNameRegistry.resolve(authorId, authorName)
    fun resolvedSharedFromAuthorName(): String =
        LiveDisplayNameRegistry.resolve(sharedFromAuthorId, sharedFromAuthorName)
    fun isLikedBy(uid: String): Boolean = likedByUserIds.contains(uid)
    fun hasReacted(emoji: String, uid: String): Boolean =
        reactionsByEmoji[emoji]?.contains(uid) == true
    fun nonEmptyReactions(): List<Pair<String, List<String>>> =
        reactionsByEmoji.entries
            .filter { it.value.isNotEmpty() }
            .sortedByDescending { it.value.size }
            .map { it.key to it.value }
    fun isUnlockedFor(
        uid: String,
        subscribedCreatorIds: Set<String> = emptySet(),
        viewerIsAdultVerified: Boolean = true
    ): Boolean = true
    fun isShareable(): Boolean = true
    fun isCurrentlyBoosted(nowMs: Long = System.currentTimeMillis()): Boolean = boostedUntilMillis > nowMs
    fun boostRemainingLabel(nowMs: Long = System.currentTimeMillis()): String {
        val diff = (boostedUntilMillis - nowMs).coerceAtLeast(0L)
        val hours = diff / 3_600_000L
        val minutes = (diff % 3_600_000L) / 60_000L
        return when {
            hours >= 1L -> "${hours}h left"
            minutes >= 1L -> "${minutes}m left"
            else -> "<1m left"
        }
    }

    fun isStory(): Boolean = text.startsWith(STORY_PREFIX)

    fun isActiveStory(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!isStory()) return false
        val createdMs = createdAt?.toDate()?.time ?: return true
        return (nowMs - createdMs) in -120_000L..STORY_TTL_MS
    }

    fun isExpiredStory(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!isStory()) return false
        val createdMs = createdAt?.toDate()?.time ?: return false
        return (nowMs - createdMs) > STORY_TTL_MS
    }

    private fun storyHeaderParts(): List<String> {
        if (!isStory()) return emptyList()
        val closeIdx = text.indexOf(STORY_SUFFIX, startIndex = STORY_PREFIX.length)
        if (closeIdx <= STORY_PREFIX.length) return emptyList()
        return text.substring(STORY_PREFIX.length, closeIdx).split("|")
    }

    fun storyBackgroundStyle(): StoryBackgroundStyle {
        val bgId = storyHeaderParts().getOrNull(0)
        return StoryBackgroundStyle.fromId(bgId)
    }

    fun isFriendsOnlyStory(): Boolean =
        storyHeaderParts().getOrNull(1)?.equals("friends", ignoreCase = true) == true

    fun isVideoStory(): Boolean =
        storyHeaderParts().getOrNull(2)?.equals("video", ignoreCase = true) == true

    fun storyVideoDurationSec(): Int =
        storyHeaderParts().getOrNull(3)?.toIntOrNull()?.coerceIn(1, 30) ?: 10

    fun storyDisplayText(): String {
        if (!isStory()) return text
        val closeIdx = text.indexOf(STORY_SUFFIX, startIndex = STORY_PREFIX.length)
        return if (closeIdx >= STORY_PREFIX.length) {
            text.substring(closeIdx + STORY_SUFFIX.length).trim()
        } else {
            text.removePrefix(STORY_PREFIX).trim()
        }
    }

    fun storyTimeAgoLabel(nowMs: Long = System.currentTimeMillis()): String {
        val createdMs = createdAt?.toDate()?.time ?: return "Just now"
        val diffMs = (nowMs - createdMs).coerceAtLeast(0L)
        val mins = diffMs / 60_000L
        val hours = diffMs / 3_600_000L
        return when {
            mins < 1L -> "Just now"
            mins < 60L -> "${mins}m ago"
            else -> "${hours}h ago"
        }
    }

    fun hasPostStyle(): Boolean =
        !isStory() && text.startsWith(POST_STYLE_PREFIX)

    private fun postStyleHeaderParts(): List<String> {
        if (!hasPostStyle()) return emptyList()
        val closeIdx = text.indexOf(POST_STYLE_SUFFIX, startIndex = POST_STYLE_PREFIX.length)
        if (closeIdx <= POST_STYLE_PREFIX.length) return emptyList()
        return text.substring(POST_STYLE_PREFIX.length, closeIdx).split("|")
    }

    fun postBackgroundColorHex(): String {
        val raw = postStyleHeaderParts().getOrNull(0)?.trim().orEmpty()
        return if (raw.startsWith("#") && (raw.length == 7 || raw.length == 9)) raw else ""
    }

    fun postTextColorHex(): String {
        val raw = postStyleHeaderParts().getOrNull(1)?.trim().orEmpty()
        return if (raw.startsWith("#") && (raw.length == 7 || raw.length == 9)) raw else ""
    }

    fun postDisplayText(): String {
        if (isStory()) return storyDisplayText()
        if (!hasPostStyle()) return text
        val closeIdx = text.indexOf(POST_STYLE_SUFFIX, startIndex = POST_STYLE_PREFIX.length)
        return if (closeIdx >= POST_STYLE_PREFIX.length) {
            text.substring(closeIdx + POST_STYLE_SUFFIX.length).trim()
        } else {
            text.removePrefix(POST_STYLE_PREFIX).trim()
        }
    }

    companion object {
        val QUICK_REACTIONS = listOf("❤️", "👍", "😂", "😮", "😢", "🔥")
        val ALLOWED_REACTIONS = DirectMessage.ALLOWED_REACTIONS
        const val STORY_PREFIX = "[[VOX_STORY:"
        const val STORY_SUFFIX = "]]"
        const val POST_STYLE_PREFIX = "[[VOX_POST_STYLE:"
        const val POST_STYLE_SUFFIX = "]]"
        const val STORY_TTL_MS = 24L * 60L * 60L * 1000L

        val POST_BG_COLOR_PRESETS: List<Pair<String, String>> = listOf(
            "" to "Default",
            "#0F172A" to "Midnight",
            "#1D4ED8" to "Royal Blue",
            "#7C3AED" to "Violet",
            "#DB2777" to "Rose",
            "#DC2626" to "Crimson",
            "#EA580C" to "Sunset",
            "#059669" to "Emerald",
            "#0891B2" to "Ocean",
            "#D97706" to "Gold",
            "#FEF3C7" to "Cream",
            "#E2E8F0" to "Cloud"
        )

        val POST_TEXT_COLOR_PRESETS: List<Pair<String, String>> = listOf(
            "" to "Auto",
            "#FFFFFF" to "White",
            "#111827" to "Ink",
            "#FACC15" to "Yellow",
            "#38BDF8" to "Sky",
            "#4ADE80" to "Mint",
            "#FB7185" to "Coral",
            "#E9D5FF" to "Lilac",
            "#FB923C" to "Orange"
        )

        fun encodeStyledPostText(
            bodyText: String,
            bgColorHex: String = "",
            textColorHex: String = ""
        ): String {
            val safeBg = bgColorHex.trim().takeIf { it.startsWith("#") && (it.length == 7 || it.length == 9) }.orEmpty()
            val safeText = textColorHex.trim().takeIf { it.startsWith("#") && (it.length == 7 || it.length == 9) }.orEmpty()
            val cleanBody = bodyText.trim()
            if (cleanBody.isBlank()) return ""
            if (safeBg.isBlank() && safeText.isBlank()) return cleanBody.take(1000)
            return "$POST_STYLE_PREFIX$safeBg|$safeText$POST_STYLE_SUFFIX${cleanBody.take(940)}"
        }

        fun encodeStoryText(
            backgroundStyleId: String,
            caption: String,
            friendsOnly: Boolean = false,
            isVideo: Boolean = false,
            videoDurationSec: Int = 0
        ): String {
            val safeBg = StoryBackgroundStyle.fromId(backgroundStyleId).id
            val audience = if (friendsOnly) "friends" else "public"
            val media = if (isVideo) "video" else "std"
            val safeDur = if (isVideo) videoDurationSec.coerceIn(1, 30) else 0
            val cleanCaption = caption.trim().take(880)
            return "$STORY_PREFIX$safeBg|$audience|$media|$safeDur$STORY_SUFFIX$cleanCaption"
        }
    }
}

enum class StoryBackgroundStyle(
    val id: String,
    val label: String,
    val startHex: String,
    val endHex: String
) {
    OCEAN("ocean", "Ocean", "#0EA5E9", "#2563EB"),
    SUNSET("sunset", "Sunset", "#F97316", "#EC4899"),
    EMERALD("emerald", "Mint", "#10B981", "#0D9488"),
    VIOLET("violet", "Violet", "#8B5CF6", "#EC4899"),
    GOLD("gold", "Gold", "#F59E0B", "#B45309"),
    MIDNIGHT("midnight", "Midnight", "#0F172A", "#334155");

    companion object {
        fun fromId(raw: String?): StoryBackgroundStyle =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: OCEAN
    }
}

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorColorHex: String = "#0088FF",
    val authorPhotoBase64: String = "",
    val authorTier: String = StaffTier.USER.name,
    val text: String = "",
    val reactionsByUserId: Map<String, String> = emptyMap(),
    val replyToCommentId: String = "",
    val replyToAuthorId: String = "",
    val replyToAuthorName: String = "",
    val replyToText: String = "",
    val edited: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun authorTierEnum(): StaffTier = LiveDisplayNameRegistry.resolveTier(authorId, StaffTier.fromRaw(authorTier))
    fun resolvedAuthorName(): String = LiveDisplayNameRegistry.resolve(authorId, authorName)
    fun resolvedReplyToAuthorName(): String =
        LiveDisplayNameRegistry.resolve(replyToAuthorId, replyToAuthorName)

    fun userReaction(uid: String): String? =
        reactionsByUserId[uid]?.takeIf { it.isNotBlank() }

    fun reactionCounts(): List<Pair<String, Int>> {
        if (reactionsByUserId.isEmpty()) return emptyList()
        val counts = linkedMapOf<String, Int>()
        reactionsByUserId.values.forEach { emoji ->
            if (emoji.isNotBlank()) {
                counts[emoji] = (counts[emoji] ?: 0) + 1
            }
        }
        return counts.entries.map { it.key to it.value }
    }

    fun hasReplyTarget(): Boolean =
        replyToCommentId.isNotBlank() || replyToAuthorName.isNotBlank()
}

enum class PointTransactionType(val label: String) {
    BUY_POINTS("Bought Points"),
    UNLOCK_PHOTO("Unlocked Photo"),
    SUBSCRIBE_CREATOR("Creator Subscription"),
    BOOST_POST("Promoted Photo to Top (5 pts)"),
    BOOST_REEL("Promoted Video Reel to Top (5 pts)"),
    BOOST_PROFILE("Promoted Profile to Top (5 pts)"),
    BUY_PTT_ITEM("Custom PTT Theme / Walkie Chirp"),
    BUY_SPOTLIGHT_FRAME("24h Neon Spotlight Frame (5 pts)"),
    DAILY_STREAK_BONUS("7-Day Login Streak (+0.5 pt)"),
    DM_STREAK_BONUS("7-Day DM Streak (+0.5 pt)"),
    REFERRAL_BONUS("Invite-a-Friend Bonus (+1 pt)"),
    UNLOCK_DM("Paid Private Message (\$5)"),
    PRO_MEMBERSHIP("VOX Pro (\$7.99/mo)"),
    VIP_PRO_MEMBERSHIP("VIP Pro (\$15.99/mo)"),
    BUSINESS_MEMBERSHIP("Business Account (\$99.99/mo)"),
    UNLOCK_PROFILE_VIEWERS("Who Viewed My Profile Unlock (2 pts)"),
    PRIORITY_CHIRP("Priority Break-In Chirp"),
    DM_SCROLLING_BANNER("24h DM Scrolling Banner (1 pt)"),
    GIFT_PRO_PASS("Gifted 1-Month VOX Pro Pass (15 pts)"),
    BUY_PTT_MINUTES("Bought PTT Minutes Pack"),
    BUY_VOICE_MINUTES("Bought Voice Call Minutes Pack"),
    GIFT_PTT_MINUTES("Gifted PTT Minutes Pack"),
    GIFT_VOICE_MINUTES("Gifted Voice Call Minutes Pack");

    fun isMinutePackTransaction(): Boolean =
        this == BUY_PTT_MINUTES ||
            this == BUY_VOICE_MINUTES ||
            this == GIFT_PTT_MINUTES ||
            this == GIFT_VOICE_MINUTES

    fun isUserGiftTransaction(): Boolean =
        this == GIFT_PRO_PASS ||
            this == GIFT_PTT_MINUTES ||
            this == GIFT_VOICE_MINUTES

    companion object {
        fun fromRaw(raw: String?): PointTransactionType {
            if (raw.equals("ELITE_PRO_MEMBERSHIP", ignoreCase = true)) return VIP_PRO_MEMBERSHIP
            return entries.firstOrNull { it.name == raw } ?: BUY_POINTS
        }
    }
}

enum class MinutePackCategory {
    PTT,
    VOICE
}

enum class MinutePackType(
    val category: MinutePackCategory,
    val title: String,
    val shortTitle: String,
    val primaryMinutes: Long,
    val bonusPttMinutes: Long,
    val bonusVoiceMinutes: Long,
    val includesCustomNameColorWeek: Boolean,
    val includesVipBadgeWeek: Boolean,
    val priceCents: Long,
    val pointsCost: Long,
    val priceLabel: String,
    val playProductId: String,
    val perkSummary: String
) {
    PTT_100(
        category = MinutePackCategory.PTT,
        title = "100 PTT Minutes",
        shortTitle = "100 PTT min",
        primaryMinutes = 100L,
        bonusPttMinutes = 100L,
        bonusVoiceMinutes = 0L,
        includesCustomNameColorWeek = false,
        includesVipBadgeWeek = false,
        priceCents = 300L,
        pointsCost = 3L,
        priceLabel = "$3",
        playProductId = "voxstage_ptt_minutes_100",
        perkSummary = "+100 PTT Live minutes (never expire)"
    ),
    PTT_200(
        category = MinutePackCategory.PTT,
        title = "200 PTT Minutes",
        shortTitle = "200 PTT min",
        primaryMinutes = 200L,
        bonusPttMinutes = 200L,
        bonusVoiceMinutes = 0L,
        includesCustomNameColorWeek = false,
        includesVipBadgeWeek = false,
        priceCents = 500L,
        pointsCost = 5L,
        priceLabel = "$5",
        playProductId = "voxstage_ptt_minutes_200",
        perkSummary = "+200 PTT Live minutes (best mid value)"
    ),
    PTT_500_VIP(
        category = MinutePackCategory.PTT,
        title = "500 PTT Minutes + VIP Bundle",
        shortTitle = "500 PTT + VIP",
        primaryMinutes = 500L,
        bonusPttMinutes = 500L,
        bonusVoiceMinutes = 100L,
        includesCustomNameColorWeek = true,
        includesVipBadgeWeek = true,
        priceCents = 1000L,
        pointsCost = 10L,
        priceLabel = "$10",
        playProductId = "voxstage_ptt_minutes_500_vip",
        perkSummary = "+500 PTT min · +100 Voice Call min · 7d Custom Name Color · 7d VIP Badge"
    ),
    VOICE_100(
        category = MinutePackCategory.VOICE,
        title = "100 Voice Call Minutes",
        shortTitle = "100 Voice min",
        primaryMinutes = 100L,
        bonusPttMinutes = 0L,
        bonusVoiceMinutes = 100L,
        includesCustomNameColorWeek = false,
        includesVipBadgeWeek = false,
        priceCents = 300L,
        pointsCost = 3L,
        priceLabel = "$3",
        playProductId = "voxstage_voice_minutes_100",
        perkSummary = "+100 Phone Voice Call minutes"
    ),
    VOICE_200(
        category = MinutePackCategory.VOICE,
        title = "200 Voice Call Minutes",
        shortTitle = "200 Voice min",
        primaryMinutes = 200L,
        bonusPttMinutes = 0L,
        bonusVoiceMinutes = 200L,
        includesCustomNameColorWeek = false,
        includesVipBadgeWeek = false,
        priceCents = 500L,
        pointsCost = 5L,
        priceLabel = "$5",
        playProductId = "voxstage_voice_minutes_200",
        perkSummary = "+200 Phone Voice Call minutes"
    ),
    VOICE_500_COLOR(
        category = MinutePackCategory.VOICE,
        title = "500 Voice Minutes + Color Bundle",
        shortTitle = "500 Voice + Color",
        primaryMinutes = 500L,
        bonusPttMinutes = 100L,
        bonusVoiceMinutes = 500L,
        includesCustomNameColorWeek = true,
        includesVipBadgeWeek = false,
        priceCents = 1000L,
        pointsCost = 10L,
        priceLabel = "$10",
        playProductId = "voxstage_voice_minutes_500_color",
        perkSummary = "+500 Voice Call min · +100 PTT min · 7d Custom Name Color"
    );

    val bonusPttSeconds: Long get() = bonusPttMinutes * 60L
    val bonusVoiceSeconds: Long get() = bonusVoiceMinutes * 60L

    fun transactionType(isGift: Boolean): PointTransactionType = when (category) {
        MinutePackCategory.PTT -> if (isGift) PointTransactionType.GIFT_PTT_MINUTES else PointTransactionType.BUY_PTT_MINUTES
        MinutePackCategory.VOICE -> if (isGift) PointTransactionType.GIFT_VOICE_MINUTES else PointTransactionType.BUY_VOICE_MINUTES
    }

    companion object {
        const val BONUS_PERK_DURATION_MS = 7L * 24L * 60L * 60L * 1000L

        fun pttPacks(): List<MinutePackType> = listOf(PTT_100, PTT_200, PTT_500_VIP)
        fun voicePacks(): List<MinutePackType> = listOf(VOICE_100, VOICE_200, VOICE_500_COLOR)

        fun fromProductId(productId: String): MinutePackType? =
            entries.firstOrNull { it.playProductId == productId }

        fun fromRaw(raw: String?): MinutePackType? =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
    }
}

@Keep
@IgnoreExtraProperties
data class CreatorSubscription(
    @DocumentId val id: String = "",
    val subscriberId: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val priceCents: Long = 1500L,
    val creatorShareCents: Long = 0L,
    val platformShareCents: Long = 1500L,
    val active: Boolean = true,
    val expiresAtMillis: Long = 0L,
    val refunded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isCurrentlyActive(nowMs: Long = System.currentTimeMillis()): Boolean =
        active && !refunded && expiresAtMillis > nowMs

    fun daysRemaining(nowMs: Long = System.currentTimeMillis()): Int {
        val diff = (expiresAtMillis - nowMs).coerceAtLeast(0L)
        return ((diff + 86_399_999L) / 86_400_000L).toInt()
    }
}

@Keep
@IgnoreExtraProperties
data class PointTransaction(
    @DocumentId val id: String = "",
    val type: String = PointTransactionType.BUY_POINTS.name,
    val buyerId: String = "",
    val buyerName: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val postId: String = "",
    val pointsDelta: Long = 0L,
    val grossCents: Long = 0L,
    val creatorShareCents: Long = 0L,
    val platformShareCents: Long = 0L,
    val playOrderId: String = "",
    val playProductId: String = "",
    val refunded: Boolean = false,
    val refundedAtMillis: Long = 0L,
    val refundedById: String = "",
    val refundedByName: String = "",
    val refundReason: String = "",
    val frozen: Boolean = false,
    val frozenReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun typeEnum(): PointTransactionType = PointTransactionType.fromRaw(type)

    fun isUserGift(): Boolean =
        typeEnum().isUserGiftTransaction() &&
            buyerId.isNotBlank() &&
            creatorId.isNotBlank() &&
            buyerId != creatorId

    fun canRefundPointsToSender(): Boolean = pointsDelta < 0L

    fun spentPointsAmount(): Long = kotlin.math.abs(pointsDelta.coerceAtMost(0L))

    fun giftItemTitle(): String = when (typeEnum()) {
        PointTransactionType.GIFT_PRO_PASS -> "1-Month VOX Pro Pass"
        PointTransactionType.GIFT_PTT_MINUTES,
        PointTransactionType.GIFT_VOICE_MINUTES ->
            MinutePackType.fromRaw(postId)?.title ?: typeEnum().label
        else -> typeEnum().label
    }
}

enum class GiftReturnMode(val label: String, val subtitle: String) {
    REFUND_POINTS(
        label = "Return Spent Points to Gifter",
        subtitle = "Remove the gift from the recipient and credit the spent VOX Points back to the gifter so they can re-gift it."
    ),
    TRANSFER_GIFT_TO_SENDER(
        label = "Transfer Gift Directly to Gifter",
        subtitle = "Remove the gift from the recipient and apply the Pro Pass or Minute Pack directly to the original gifter's account."
    )
}

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "global",
    val bannerTitle: String = "",
    val bannerMessage: String = "",
    val bannerEnabled: Boolean = false,
    val trialLoginsEnabled: Boolean = true,
    val hiddenTabs: List<String> = listOf(TAB_ROOMS),
    val globalVipProUntilMillis: Long = 0L,
    val globalVipProGrantedHours: Long = 0L,
    val globalVipProGrantedByName: String = "",
    val globalVipProNote: String = "",
    val updatedByName: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun hasVisibleBanner(): Boolean =
        bannerEnabled && (bannerTitle.isNotBlank() || bannerMessage.isNotBlank())

    fun isTabHidden(tabKey: String): Boolean =
        hiddenTabs.any { it.equals(tabKey, ignoreCase = true) }

    fun isRoomsTabHidden(): Boolean = isTabHidden(TAB_ROOMS)

    fun isReelsTabHidden(): Boolean = isTabHidden(TAB_REELS)

    fun isGlobalVipProActive(nowMs: Long = System.currentTimeMillis()): Boolean =
        globalVipProUntilMillis > nowMs

    fun globalVipProRemainingMillis(nowMs: Long = System.currentTimeMillis()): Long =
        (globalVipProUntilMillis - nowMs).coerceAtLeast(0L)

    fun globalVipProRemainingLabel(nowMs: Long = System.currentTimeMillis()): String =
        formatRemainingHoursLabel(globalVipProUntilMillis, nowMs)

    companion object {
        const val TAB_CHATS = "chats"
        const val TAB_DISCOVER = "discover"
        const val TAB_REELS = "reels"
        const val TAB_ROOMS = "rooms"
        const val TAB_PROFILE = "profile"

        val ALL_CONFIGURABLE_TABS: List<String> = listOf(
            TAB_CHATS,
            TAB_DISCOVER,
            TAB_REELS,
            TAB_ROOMS,
            TAB_PROFILE
        )
    }
}

/**
 * Process-wide reactive mirror of [AppConfig.globalVipProUntilMillis] so every VIP Pro perk check
 * across [UserProfile], [DirectoryEntry], and [com.example.media.UsageQuotaManager] honors an active
 * Admin "Grant All Perks (VIP Pro)" timer and reverts users seamlessly once time expires.
 */
object GlobalVipProEventState {
    @Volatile
    private var untilMillisValue: Long = 0L

    @Volatile
    private var noteValue: String = ""

    private val _untilMillis = kotlinx.coroutines.flow.MutableStateFlow(0L)
    val untilMillis: kotlinx.coroutines.flow.StateFlow<Long> = _untilMillis

    fun updateFromConfig(config: AppConfig) {
        val next = config.globalVipProUntilMillis.coerceAtLeast(0L)
        untilMillisValue = next
        noteValue = config.globalVipProNote.trim()
        _untilMillis.value = next
    }

    fun isActive(nowMs: Long = System.currentTimeMillis()): Boolean = untilMillisValue > nowMs

    fun currentUntilMillis(): Long = untilMillisValue

    fun currentNote(): String = noteValue

    fun remainingLabel(nowMs: Long = System.currentTimeMillis()): String =
        formatRemainingHoursLabel(untilMillisValue, nowMs)
}

@Keep
@IgnoreExtraProperties
data class RoomTransfer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetRoomId: String = "",
    val targetRoomTitle: String = "",
    val fromRoomId: String = "",
    val movedByAdminId: String = "",
    val movedByAdminName: String = "",
    val reason: String = "",
    val transferType: String = TYPE_ROOM,
    val targetThreadId: String = "",
    val targetSupportUserId: String = "",
    val targetSupportName: String = "",
    val consumed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun isSupportDmTransfer(): Boolean = transferType == TYPE_SUPPORT_DM && targetThreadId.isNotBlank()

    companion object {
        const val TYPE_ROOM = "ROOM"
        const val TYPE_SUPPORT_DM = "SUPPORT_DM"
    }
}

enum class SupportTicketCategory(val label: String) {
    GENERAL("General Help"),
    ACCOUNT("Account & Profile"),
    BILLING("Points & Billing"),
    SAFETY("Safety & Moderation"),
    TECHNICAL("App Bug / Audio");

    fun toFirestoreCategory(): String = when (this) {
        GENERAL -> "OTHER"
        TECHNICAL -> "BUG"
        ACCOUNT, BILLING, SAFETY -> name
    }

    companion object {
        fun fromRaw(raw: String?): SupportTicketCategory = when (raw?.uppercase()) {
            "OTHER" -> GENERAL
            "BUG" -> TECHNICAL
            else -> entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: GENERAL
        }
    }
}

enum class SupportTicketStatus(val label: String) {
    OPEN("Open"),
    IN_PROGRESS("In Progress"),
    RESOLVED("Resolved");

    companion object {
        fun fromRaw(raw: String?): SupportTicketStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class SupportTicketReply(
    val replyText: String = "",
    val imageUrl: String? = null,
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = "Support",
    val timestamp: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val requesterId: String = "",
    val requesterName: String = "",
    val requesterTier: String = StaffTier.USER.name,
    val category: String = SupportTicketCategory.GENERAL.name,
    val subject: String = "",
    val message: String = "",
    val details: String = "",
    val status: String = SupportTicketStatus.OPEN.name,
    val assignedStaffId: String = "",
    val assignedStaffName: String = "",
    val staffResponse: String = "",
    val staffResponseImageUrl: String? = null,
    val replies: List<SupportTicketReply> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): SupportTicketCategory = SupportTicketCategory.fromRaw(category)
    fun statusEnum(): SupportTicketStatus = SupportTicketStatus.fromRaw(status)
    fun effectiveMessage(): String = message.ifBlank { details }
    fun isSuspensionAppeal(): Boolean =
        id.startsWith("susp_appeal_") || subject.startsWith("Suspension Review", ignoreCase = true)

    fun effectiveReplies(): List<SupportTicketReply> {
        if (replies.isNotEmpty()) {
            return replies.sortedBy { it.timestamp }
        }
        if (staffResponse.isNotBlank() || !staffResponseImageUrl.isNullOrBlank()) {
            return listOf(
                SupportTicketReply(
                    replyText = staffResponse,
                    imageUrl = staffResponseImageUrl?.takeIf { it.isNotBlank() },
                    senderId = assignedStaffId,
                    senderName = assignedStaffName.ifBlank { "Support" },
                    senderRole = "Support",
                    timestamp = updatedAt?.toDate()?.time ?: createdAt?.toDate()?.time ?: 0L
                )
            )
        }
        return emptyList()
    }
}

@Keep
@IgnoreExtraProperties
data class UserFollow(
    @DocumentId val id: String = "",
    val followerId: String = "",
    val followingId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

fun formatUsdCents(cents: Long): String {
    val safe = cents.coerceAtLeast(0L)
    val dollars = safe / 100L
    val rem = safe % 100L
    return if (rem == 0L) "$$dollars" else "$$dollars.${rem.toString().padStart(2, '0')}"
}

data class ReelEditOptions(
    val caption: String = "",
    val overlayText: String = "",
    val overlayTextColorHex: String = "#FFFFFF",
    val overlayTextBgStyle: String = "PILL",
    val overlayTextPosition: String = "CENTER",
    val overlayTextSizeSp: Int = 22,
    val filterPreset: String = "NORMAL",
    val brightnessAdjust: Float = 0f,
    val playbackSpeed: Float = 1f,
    val slideDurationSec: Int = 4,
    val overlayImageBase64: String = "",
    val overlayImagePosition: String = "TOP_RIGHT"
)

@Keep
@IgnoreExtraProperties
data class Reel(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorColorHex: String = "#1E6BFF",
    val authorPhotoBase64: String = "",
    val authorTier: String = StaffTier.USER.name,
    val mediaType: String = MEDIA_TYPE_VIDEO,
    val caption: String = "",
    val thumbnailBase64: String = "",
    val durationSec: Long = 1L,
    val chunkCount: Long = 1L,
    val mimeType: String = "video/mp4",
    val overlayText: String = "",
    val overlayTextColorHex: String = "#FFFFFF",
    val overlayTextBgStyle: String = "PILL",
    val overlayTextPosition: String = "CENTER",
    val overlayTextSizeSp: Int = 22,
    val filterPreset: String = "NORMAL",
    val brightnessAdjust: Float = 0f,
    val playbackSpeed: Float = 1f,
    val slideDurationSec: Int = 4,
    val overlayImageBase64: String = "",
    val overlayImagePosition: String = "TOP_RIGHT",
    val boostedAtMillis: Long = 0L,
    val boostedUntilMillis: Long = 0L,
    val likedByUserIds: List<String> = emptyList(),
    val savedByUserIds: List<String> = emptyList(),
    val commentCount: Long = 0L,
    val shareCount: Long = 0L,
    val viewCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun authorTierEnum(): StaffTier = LiveDisplayNameRegistry.resolveTier(authorId, StaffTier.fromRaw(authorTier))
    fun isPhotoReel(): Boolean = mediaType.equals(MEDIA_TYPE_PHOTO, ignoreCase = true)
    fun isLikedBy(uid: String): Boolean = likedByUserIds.contains(uid)
    fun isSavedBy(uid: String): Boolean = savedByUserIds.contains(uid)
    fun isCurrentlyBoosted(nowMs: Long = System.currentTimeMillis()): Boolean =
        boostedUntilMillis > nowMs
    fun topReelScore(): Long =
        likedByUserIds.size * 3L + commentCount * 4L + savedByUserIds.size * 3L + shareCount * 2L + (viewCount / 5L)
    fun toEditOptions(): ReelEditOptions = ReelEditOptions(
        caption = caption,
        overlayText = overlayText,
        overlayTextColorHex = overlayTextColorHex.ifBlank { "#FFFFFF" },
        overlayTextBgStyle = overlayTextBgStyle.ifBlank { "PILL" },
        overlayTextPosition = overlayTextPosition.ifBlank { "CENTER" },
        overlayTextSizeSp = overlayTextSizeSp.coerceIn(16, 34),
        filterPreset = filterPreset.ifBlank { "NORMAL" },
        brightnessAdjust = brightnessAdjust.coerceIn(-0.25f, 0.25f),
        playbackSpeed = playbackSpeed.coerceIn(0.5f, 2f),
        slideDurationSec = slideDurationSec.coerceIn(2, 6),
        overlayImageBase64 = overlayImageBase64,
        overlayImagePosition = overlayImagePosition.ifBlank { "TOP_RIGHT" }
    )
    fun boostRemainingLabel(nowMs: Long = System.currentTimeMillis()): String {
        val diff = (boostedUntilMillis - nowMs).coerceAtLeast(0L)
        val hours = diff / 3_600_000L
        val minutes = (diff % 3_600_000L) / 60_000L
        return when {
            hours >= 1L -> "${hours}h left"
            minutes >= 1L -> "${minutes}m left"
            else -> "<1m left"
        }
    }
    fun formattedDuration(): String {
        val safe = durationSec.coerceIn(1L, MAX_DURATION_SECONDS.toLong())
        return "0:${safe.toString().padStart(2, '0')}"
    }

    companion object {
        const val MEDIA_TYPE_VIDEO = "VIDEO"
        const val MEDIA_TYPE_PHOTO = "PHOTO"
        const val MAX_DURATION_SECONDS = 30
        const val MAX_PHOTO_SLIDES = 5
        const val BOOST_PRICE_POINTS = 5L
        const val FREE_DAILY_LIMIT = 1
        const val PRO_DAILY_LIMIT = 3
        const val VIP_PRO_DAILY_LIMIT = 6
        const val STAFF_DAILY_LIMIT = 50
    }
}

@Keep
@IgnoreExtraProperties
data class ReelChunk(
    @DocumentId val id: String = "",
    val reelId: String = "",
    val authorId: String = "",
    val chunkIndex: Long = 0L,
    val dataBase64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReelComment(
    @DocumentId val id: String = "",
    val reelId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorColorHex: String = "#1E6BFF",
    val authorTier: String = StaffTier.USER.name,
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun authorTierEnum(): StaffTier = LiveDisplayNameRegistry.resolveTier(authorId, StaffTier.fromRaw(authorTier))
}

/**
 * Glowing neon Spotlight Frame colors selectable when activating the 24-Hour Spotlight Frame (5 pts).
 */
enum class SpotlightFrameColor(
    val label: String,
    val primaryHex: String,
    val secondaryHex: String
) {
    ELECTRIC_CYAN("Electric Cyan", "#00F5FF", "#0088FF"),
    NEON_MAGENTA("Neon Magenta", "#FF2E93", "#B400FF"),
    LASER_LIME("Laser Lime", "#39FF14", "#00E5A0"),
    HYPER_VIOLET("Hyper Violet", "#B44CFF", "#6D28D9"),
    SOLAR_GOLD("Solar Gold", "#FFD60A", "#FF8C00");

    companion object {
        const val PRICE_POINTS = 5L
        const val DURATION_MS = 24L * 60L * 60L * 1000L

        fun fromHex(hex: String?): SpotlightFrameColor =
            entries.firstOrNull { it.primaryHex.equals(hex, ignoreCase = true) } ?: ELECTRIC_CYAN
    }
}

@Keep
@IgnoreExtraProperties
data class ReferralRecord(
    @DocumentId val id: String = "",
    val inviteeId: String = "",
    val inviteeName: String = "",
    val inviterId: String = "",
    val inviterName: String = "",
    val referralCode: String = "",
    val accountVerified: Boolean = false,
    val firstPttSent: Boolean = false,
    val bonusClaimed: Boolean = false,
    val inviterPointCredited: Boolean = false,
    val bonusPointsEach: Int = 1,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isJoined(): Boolean = bonusClaimed || accountVerified

    companion object {
        const val POINTS_PER_INVITE = 1L
        const val MAX_INVITE_REWARD_POINTS = 3L
        const val MILESTONE_10_COUNT = 10
        const val MILESTONE_10_PRO_DAYS = 2
        const val MILESTONE_10_PRO_MILLIS = 2L * 24L * 60L * 60L * 1000L
        const val MILESTONE_25_COUNT = 25
        const val MILESTONE_25_PRO_DAYS = 7
        const val MILESTONE_25_PRO_MILLIS = 7L * 24L * 60L * 60L * 1000L
        const val MAX_REWARDABLE_INVITES = 25
        const val ONE_TIME_TRIAL_DURATION_MS = 48L * 60L * 60L * 1000L
        const val ONE_TIME_TRIAL_PTT_MINUTES = 100L
        const val ONE_TIME_TRIAL_PTT_SECONDS = ONE_TIME_TRIAL_PTT_MINUTES * 60L
    }
}

@Keep
@IgnoreExtraProperties
data class ReferralTrialClaim(
    @DocumentId val deviceId: String = "",
    val claimedByUid: String = "",
    val claimedAt: Long = 0L,
    val invitedUid: String = ""
)

@Keep
@IgnoreExtraProperties
data class ProfileViewRecord(
    @DocumentId val id: String = "",
    val targetUserId: String = "",
    val viewerId: String = "",
    val viewerName: String = "",
    val viewerHandle: String = "",
    val viewerColorHex: String = "#0088FF",
    val viewerPhotoBase64: String = "",
    val viewerTier: String = StaffTier.USER.name,
    val viewerProMember: Boolean = false,
    val viewedAtMillis: Long = 0L,
    val viewedDayKey: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun viewerTierEnum(): StaffTier = LiveDisplayNameRegistry.resolveTier(viewerId, StaffTier.fromRaw(viewerTier))
    fun isToday(todayKey: String = utcDayKey()): Boolean = viewedDayKey == todayKey

    companion object {
        const val UNLOCK_PRICE_POINTS = 2L
        const val UNLOCK_DURATION_MS = 24L * 60L * 60L * 1000L
    }
}

enum class DmBannerColor(
    val label: String,
    val hex: String
) {
    ELECTRIC_CYAN("Electric Cyan", "#0088FF"),
    NEON_MAGENTA("Neon Pink", "#E11D74"),
    SOLAR_GOLD("Solar Gold", "#D97706"),
    LASER_EMERALD("Emerald Pulse", "#059669"),
    ROYAL_VIOLET("Royal Violet", "#7C3AED");

    companion object {
        const val PRICE_POINTS = 1L
        const val DURATION_MS = 24L * 60L * 60L * 1000L

        fun fromHex(hex: String?): DmBannerColor =
            entries.firstOrNull { it.hex.equals(hex, ignoreCase = true) } ?: ELECTRIC_CYAN
    }
}

fun utcDayKey(nowMs: Long = System.currentTimeMillis()): String {
    val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
    cal.timeInMillis = nowMs
    val y = cal.get(java.util.Calendar.YEAR)
    val m = cal.get(java.util.Calendar.MONTH) + 1
    val d = cal.get(java.util.Calendar.DAY_OF_MONTH)
    return "%04d-%02d-%02d".format(java.util.Locale.US, y, m, d)
}

fun utcYesterdayKey(nowMs: Long = System.currentTimeMillis()): String =
    utcDayKey(nowMs - 86_400_000L)

fun formatPointsBalance(points: Long, halfPoints: Int = 0): String =
    if (halfPoints == 1) "${points}.5 pts" else "$points pts"

fun formatRemainingHoursLabel(untilMillis: Long, nowMs: Long = System.currentTimeMillis()): String {
    val diff = (untilMillis - nowMs).coerceAtLeast(0L)
    val hours = diff / 3_600_000L
    val minutes = (diff % 3_600_000L) / 60_000L
    return when {
        hours >= 1L -> "${hours}h left"
        minutes >= 1L -> "${minutes}m left"
        else -> "<1m left"
    }
}

fun generateReferralCode(uid: String): String {
    if (uid.isBlank()) return "VOX-GUEST1"
    return try {
        val digest = java.security.MessageDigest.getInstance("SHA-256").digest(uid.toByteArray())
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val chars = CharArray(6) { idx ->
            alphabet[(digest[idx].toInt() and 0xFF) % alphabet.length]
        }
        "VOX-${String(chars)}"
    } catch (_: Exception) {
        val fallback = uid.filter { it.isLetterOrDigit() }.uppercase(java.util.Locale.US).take(6).padEnd(6, 'X')
        "VOX-$fallback"
    }
}

enum class InvestigationStatus(val label: String) {
    NONE("Clear"),
    INVESTIGATING("Under Investigation"),
    WARNING_ISSUED("Warning Issued"),
    SUSPENDED_1H("1-Hour Suspension"),
    SUSPENDED_2H("2-Hour Suspension"),
    SUSPENDED_PENDING_REVIEW("Suspended · Pending Review"),
    SUSPENDED_PENDING_ADMIN_REVIEW("Suspended · Pending Admin Review"),
    RESOLVED("Investigation Resolved");

    companion object {
        fun fromRaw(raw: String?): InvestigationStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

enum class FileNoteAction(val label: String) {
    INVESTIGATION_STARTED("1st Report · Investigation Started"),
    WARNING_ISSUED("2nd Report · Formal Warning Issued"),
    SUSPENDED_1H("3rd Report · 1-Hour Suspension"),
    SUSPENDED_2H("4th Report · 2-Hour Suspension"),
    SUSPENDED_PENDING_REVIEW("5th+ Report · Suspended Until Resolved"),
    INVESTIGATION_RESOLVED("Investigation Resolved by Staff"),
    SUPPORT_SUSPENSION_REQUESTED("Support Requested Suspension (Pending Admin Review)"),
    ADMIN_REVIEW_COMPLETED("Admin Reviewed Suspension Request"),
    STAFF_NOTE("Staff File Note");

    companion object {
        fun fromRaw(raw: String?): FileNoteAction =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: INVESTIGATION_STARTED
    }
}

enum class SuspensionRequestStatus(val label: String) {
    PENDING("Pending Admin Review"),
    APPROVED_BAN("Approved · Account Banned"),
    APPROVED_TIMED("Approved · Timed Suspension"),
    APPROVED_ACTION("Approved · Action Applied"),
    DISMISSED_LIFTED("Dismissed · No Action / Lifted");

    companion object {
        fun fromRaw(raw: String?): SuspensionRequestStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class BusinessApprovalAction(
    val requestType: String,
    val label: String,
    val shortLabel: String
) {
    EDIT("BUSINESS_EDIT", "Edit Business Account", "Edit"),
    REMOVE("BUSINESS_REMOVE", "Remove Business Tier", "Remove"),
    SUSPEND("BUSINESS_SUSPEND", "Suspend Business Account", "Suspend"),
    BAN("BUSINESS_BAN", "Ban Business Account", "Ban");

    companion object {
        fun fromRequestType(raw: String?): BusinessApprovalAction? =
            entries.firstOrNull { it.requestType.equals(raw, ignoreCase = true) }
    }
}

@Keep
@IgnoreExtraProperties
data class SuspensionRequest(
    @DocumentId val id: String = "",
    val targetUserId: String = "",
    val targetName: String = "",
    val requestedById: String = "",
    val requestedByName: String = "",
    val reason: String = "",
    val roomId: String = "",
    val requestType: String = "SUSPENSION",
    val isBusinessAccount: Boolean = false,
    val status: String = SuspensionRequestStatus.PENDING.name,
    val reviewedByAdminId: String = "",
    val reviewedByAdminName: String = "",
    val adminDecisionNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): SuspensionRequestStatus = SuspensionRequestStatus.fromRaw(status)
    fun businessActionEnum(): BusinessApprovalAction? = BusinessApprovalAction.fromRequestType(requestType)
    fun isBanRequest(): Boolean = requestType.equals("BAN_REQUEST", ignoreCase = true)
    fun isBusinessApprovalRequest(): Boolean = false
    fun businessActionLabel(): String = when {
        isBanRequest() -> "Ban Request (Admin Approval Needed)"
        else -> "Suspension Request"
    }
}

@Keep
@IgnoreExtraProperties
data class ReportRateLimit(
    @DocumentId val id: String = "",
    val userId: String = "",
    val recentTargetTimestamps: Map<String, Long> = emptyMap(),
    val lastTargetUserId: String = "",
    val lastReportId: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        const val MAX_DISTINCT_TARGETS_PER_HOUR = 3
        const val REPORT_WINDOW_MS = 60L * 60L * 1000L
    }
}

@Keep
@IgnoreExtraProperties
data class UserModerationFile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetName: String = "",
    val reportCount: Int = 0,
    val warningCount: Int = 0,
    val investigationActive: Boolean = false,
    val investigationStatus: String = InvestigationStatus.NONE.name,
    val suspendedUntilMillis: Long = 0L,
    val suspendedUntilInvestigationResolved: Boolean = false,
    val pendingAdminReview: Boolean = false,
    val pendingSuspensionRequestId: String = "",
    val suspensionReason: String = "",
    val lastWarningMessage: String = "",
    val lastWarningAtMillis: Long = 0L,
    val lastWarningAcknowledgedAtMillis: Long = 0L,
    val lastReportId: String = "",
    val lastResolvedById: String = "",
    val lastResolvedByName: String = "",
    val lastResolutionNote: String = "",
    val deletedAccount: Boolean = false,
    val deletedAtMillis: Long = 0L,
    val deletedDeviceHash: String = "",
    val deletedHandle: String = "",
    val deletedFileDecision: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): InvestigationStatus = InvestigationStatus.fromRaw(investigationStatus)

    fun isTimedSuspended(nowMs: Long = System.currentTimeMillis()): Boolean =
        suspendedUntilMillis > nowMs

    fun isCurrentlySuspended(nowMs: Long = System.currentTimeMillis()): Boolean =
        suspendedUntilInvestigationResolved || isTimedSuspended(nowMs)

    fun hasUnacknowledgedWarning(): Boolean =
        lastWarningAtMillis > 0L && lastWarningAtMillis > lastWarningAcknowledgedAtMillis

    fun remainingSuspensionLabel(nowMs: Long = System.currentTimeMillis()): String {
        if (pendingAdminReview && suspendedUntilInvestigationResolved) {
            return "Suspended pending Admin review"
        }
        if (suspendedUntilInvestigationResolved) return "Until Support/Admin resolves investigation"
        val diffMs = (suspendedUntilMillis - nowMs).coerceAtLeast(0L)
        if (diffMs <= 0L) return ""
        val totalMinutes = ((diffMs + 59_999L) / 60_000L).coerceAtLeast(1L)
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L
        return when {
            hours > 0L && mins > 0L -> "${hours}h ${mins}m remaining"
            hours > 0L -> "${hours}h remaining"
            else -> "${mins}m remaining"
        }
    }
}

@Keep
@IgnoreExtraProperties
data class UserFileNote(
    @DocumentId val id: String = "",
    val targetUserId: String = "",
    val reportId: String = "",
    val strikeNumber: Int = 0,
    val actionTaken: String = FileNoteAction.INVESTIGATION_STARTED.name,
    val category: String = "",
    val reason: String = "",
    val reporterId: String = "",
    val reporterName: String = "",
    val actorRole: String = "REPORTER",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun actionEnum(): FileNoteAction = FileNoteAction.fromRaw(actionTaken)
}

/**
 * Consolidated Admin-only lookup snapshot showing a user's recent bans, mutes,
 * safety reports, perk grants, and moderation file on a single screen.
 */
data class AdminUserHistoryBundle(
    val userId: String,
    val profile: UserProfile? = null,
    val moderationFile: UserModerationFile? = null,
    val modLogs: List<ModerationLog> = emptyList(),
    val safetyReports: List<SafetyReport> = emptyList(),
    val perkGrants: List<PerkGrant> = emptyList()
)

enum class RefundType(val label: String, val revokesMembership: Boolean) {
    VOX_PRO("VOX / VIP Pro Membership", true),
    CREATOR_SUBSCRIPTION("Creator Subscription", true),
    PAID_DM("Paid DM Access Pass", true),
    POINTS_TRANSACTION("Points / In-App Purchase", true),
    GOOGLE_PLAY_CHARGEBACK("Google Play Refund / Chargeback", true);

    companion object {
        fun fromRaw(raw: String?): RefundType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: POINTS_TRANSACTION
    }
}

@Keep
data class RefundClawbackSummary(
    val targetUserId: String = "",
    val targetName: String = "",
    val clawedBackBuyerPoints: Long = 0L,
    val membershipRevoked: Boolean = false,
    val frozenGiftsCount: Int = 0,
    val frozenPaidDmsCount: Int = 0,
    val frozenRecipientPoints: Long = 0L,
    val flaggedForAbuse: Boolean = false,
    val reportId: String = ""
)

@Keep
@IgnoreExtraProperties
data class RefundReport(
    @DocumentId val id: String = "",
    val targetUserId: String = "",
    val targetName: String = "",
    val refundType: String = RefundType.VOX_PRO.name,
    val itemLabel: String = "",
    val amountCents: Long = 0L,
    val transactionId: String = "",
    val subscriptionId: String = "",
    val membershipRevoked: Boolean = false,
    val reason: String = "",
    val issuedById: String = "",
    val issuedByName: String = "",
    val issuedByTier: String = StaffTier.ADMIN.name,
    val reportedToAdmins: Boolean = false,
    val acknowledgedByAdmin: Boolean = false,
    val acknowledgedByAdminName: String = "",
    val clawbackExecuted: Boolean = false,
    val clawedBackPoints: Long = 0L,
    val frozenGiftsCount: Int = 0,
    val frozenPaidDmsCount: Int = 0,
    val flaggedForAbuse: Boolean = false,
    val playOrderId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun refundTypeEnum(): RefundType = RefundType.fromRaw(refundType)
    fun issuedByTierEnum(): StaffTier = StaffTier.fromRaw(issuedByTier)
}

enum class UnlimitedPassDuration(
    val label: String,
    val shortLabel: String,
    val durationDays: Int?
) {
    ONE_DAY("1 Day", "1d", 1),
    THREE_DAYS("3 Days", "3d", 3),
    ONE_WEEK("1 Week (7d)", "7d", 7),
    ONE_MONTH("1 Month (30d)", "30d", 30),
    FOREVER("Forever", "Forever", null);

    fun toDetailToken(): String = if (durationDays == null) "FOREVER" else "DAYS:$durationDays"

    companion object {
        fun encodeUnlimitedMediaDetail(
            grantPtt: Boolean,
            grantVoice: Boolean,
            grantVideo: Boolean,
            duration: UnlimitedPassDuration
        ): String {
            val scopes = buildList {
                if (grantPtt) add("PTT")
                if (grantVoice) add("VOICE")
                if (grantVideo) add("VIDEO")
            }.ifEmpty { listOf("PTT", "VOICE", "VIDEO") }
            return "${scopes.joinToString(",")}|${duration.toDetailToken()}"
        }

        fun fromRawToken(raw: String?): UnlimitedPassDuration {
            val clean = raw?.trim()?.uppercase().orEmpty()
            if (clean == "FOREVER") return FOREVER
            val days = clean.removePrefix("DAYS:").toIntOrNull() ?: return ONE_WEEK
            return when {
                days <= 1 -> ONE_DAY
                days <= 5 -> THREE_DAYS
                days <= 14 -> ONE_WEEK
                else -> ONE_MONTH
            }
        }
    }
}

enum class AppPerkType(val label: String, val shortDesc: String) {
    UNLIMITED_MEDIA_PASS("Unlimited PTT / Voice / Video", "Grant unlimited PTT Live, Voice Call, and/or Video Call time (1d, 3d, 1w, 1m, or Forever)"),
    PTT_MINUTES_PACK("PTT Minutes Pack", "Add 100, 200, or 500 PTT Live minutes (+ Voice/Color/VIP perks on 500m pack)"),
    VOICE_MINUTES_PACK("Voice Call Minutes Pack", "Add 100, 200, or 500 Voice Call minutes (+ PTT/Color perks on 500m pack)"),
    TEMP_NAME_COLOR_7D("7-Day Custom Name Color", "Unlock custom username color palette for 7 days"),
    TEMP_VIP_BADGE_7D("7-Day VIP Badge", "Display gold VIP badge next to username for 7 days"),
    VOX_PRO_TRIAL("VOX Pro Trial Pass", "Grant a VOX Pro trial for 1 day, 3 days, 1 week, 1 month, or Forever"),
    VOX_PRO_30D("VOX Pro (30 Days)", "1m PTT, Who Viewed My Profile & Group DMs up to 10 users"),
    VOX_PRO_LIFETIME("VOX Pro (Lifetime)", "Permanent VOX Pro membership that never expires"),
    VIP_PRO_30D("VIP Pro (30 Days)", "All VOX Pro perks + 1 Group DM up to 20 users & Public/Private Chat up to 75 (\$15.99/mo tier)"),
    SPOTLIGHT_FRAME_24H("24h Spotlight Frame", "Glowing neon border around avatar in Discover & Chats"),
    PTT_THEME("Custom PTT Theme", "Unlock & equip any glowing floating PTT theme"),
    PTT_CHIRP("Custom Walkie Chirp", "Unlock & equip any custom radio squawk/beep chirp"),
    BONUS_POINTS("Bonus Points", "Add usable VOX points to the user's balance"),
    PROFILE_VIEWERS_24H("24h Profile Viewers", "Unlock full Who Viewed My Profile list for 24 hours"),
    PROFILE_BOOST_24H("24h Profile Boost", "Pin user's profile to the top of Discovery for 24 hours"),
    POST_BOOST_24H("24h Post Boost", "Pin a post to the top of Discovery for 24 hours"),
    REEL_BOOST_24H("24h Reel Boost", "Pin a Reel to the top of Reels for 24 hours"),
    DM_BANNER_24H("24h DM Scrolling Banner", "Set a live 24-hour scrolling banner in a DM"),
    PRIORITY_CHIRP("Priority Break-In Chirp", "Send a high-priority break-in chirp in a DM");

    fun isProPackage(): Boolean =
        this == VOX_PRO_30D || this == VOX_PRO_LIFETIME || this == VIP_PRO_30D || this == VOX_PRO_TRIAL

    fun isUnlimitedOrTrialPass(): Boolean =
        this == UNLIMITED_MEDIA_PASS || this == VOX_PRO_TRIAL

    fun isGrantableToUsers(): Boolean =
        this != POST_BOOST_24H && this != REEL_BOOST_24H && this != DM_BANNER_24H && this != PRIORITY_CHIRP

    companion object {
        fun fromRaw(raw: String?): AppPerkType {
            if (raw.equals("ELITE_PRO_30D", ignoreCase = true)) return VIP_PRO_30D
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BONUS_POINTS
        }
    }
}

@Keep
@IgnoreExtraProperties
data class PerkGrant(
    @DocumentId val id: String = "",
    val targetUserId: String = "",
    val targetName: String = "",
    val perkType: String = AppPerkType.BONUS_POINTS.name,
    val perkLabel: String = "",
    val perkDetail: String = "",
    val reason: String = "",
    val grantedById: String = "",
    val grantedByName: String = "",
    val grantedByTier: String = StaffTier.ADMIN.name,
    val pointsAmount: Long = 0L,
    val selfUsage: Boolean = false,
    val createdAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun perkTypeEnum(): AppPerkType = AppPerkType.fromRaw(perkType)
    fun grantedByTierEnum(): StaffTier = StaffTier.fromRaw(grantedByTier)
    fun isSelfPerkUsage(): Boolean = selfUsage || (targetUserId.isNotBlank() && targetUserId == grantedById)
    fun effectiveTimestampMillis(): Long =
        if (createdAtMillis > 0L) createdAtMillis else (createdAt?.toDate()?.time ?: 0L)
    fun effectivePointsAmount(): Long {
        if (perkTypeEnum() != AppPerkType.BONUS_POINTS) return 0L
        if (pointsAmount > 0L) return pointsAmount
        val match = Regex("\\+(\\d+)\\s*pts", RegexOption.IGNORE_CASE).find(perkDetail)
        return match?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
    }

    companion object {
        const val SUPPORT_ALERT_THRESHOLD = 30
        const val SUPPORT_PRO_PACKAGE_THRESHOLD = 5
        const val SUPPORT_POINTS_THRESHOLD = 50L
        const val SUPPORT_ALERT_WINDOW_MS = 5L * 24L * 60L * 60L * 1000L
    }
}

enum class AdminNotificationType(val label: String) {
    SUPPORT_REFUND_REPORT("Support Refund Report"),
    SUPPORT_PERK_THRESHOLD_30_IN_5D("Support 30-Perk Alert (5 Days)"),
    SUPPORT_PRO_PACKAGES_5_IN_5D("Support 5 Pro Packages Alert (5 Days)"),
    SUPPORT_POINTS_50_IN_5D("Support >50 Points Alert (5 Days)"),
    AUTOMOD_ROOM_FLOOD_SUSPENSION("AutoMod 5-Day Room Flood Suspension"),
    DELETED_ACCOUNT_WITH_REPORTS("Deleted Account w/ Reports"),
    RETURNING_REPORTED_DEVICE("Returning User on Reported Device"),
    ADULT_TO_MINOR_DM("Youth Safety: 18+ DM to Under-18"),
    BOUNCE_EVASION_DEVICE_SUSPENSION("Bounce Evasion: 5-Day Device Suspension"),
    OWNER_PROTECTION_ALERT("App Owner Protection Alert"),
    STAFF_ADMIN_ESCALATION("Staff Requested Admin"),
    STAFF_BAN_REQUEST("Staff Ban Request (Approval Needed)"),
    STAFF_DELETED_SUPPORT_TICKET("Staff Deleted Support Ticket"),
    DM_HELP_REQUEST("User Requested Help in DM"),
    MEMBERSHIP_FREQUENT_CANCEL("Frequent Membership Cancellation Alert"),
    PLAY_REFUND_CHARGEBACK_CLAWBACK("Play Refund / Chargeback Clawback");

    companion object {
        fun fromRaw(raw: String?): AdminNotificationType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SUPPORT_REFUND_REPORT
    }
}

@Keep
@IgnoreExtraProperties
data class AdminNotification(
    @DocumentId val id: String = "",
    val type: String = AdminNotificationType.SUPPORT_REFUND_REPORT.name,
    val title: String = "",
    val message: String = "",
    val createdById: String = "",
    val createdByName: String = "",
    val targetUserId: String = "",
    val targetName: String = "",
    val referenceId: String = "",
    val countValue: Int = 0,
    val read: Boolean = false,
    val resolved: Boolean = false,
    val resolvedById: String = "",
    val resolvedByName: String = "",
    val resolvedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun typeEnum(): AdminNotificationType = AdminNotificationType.fromRaw(type)
}

@Keep
@IgnoreExtraProperties
data class CompanySubAccount(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val companyName: String = "",
    val companyThreadId: String = "",
    val subName: String = "",
    val roleTitle: String = "",
    val accessCode: String = "",
    val claimedUserId: String = "",
    val claimedEmail: String = "",
    val supervisor: Boolean = false,
    val supervisorUids: List<String> = emptyList(),
    val doNotDisturb: Boolean = false,
    val active: Boolean = true,
    val banned: Boolean = false,
    val suspendedUntilMillis: Long = 0L,
    val moderationReason: String = "",
    val lastBuzzAtMillis: Long = 0L,
    val lastBuzzMessage: String = "",
    val lastBuzzByName: String = "",
    val companyCode: String = "",
    val joinPin: String = "",
    val pttEnabled: Boolean = true,
    val messagingEnabled: Boolean = true,
    val micEnabled: Boolean = true,
    val videoEnabled: Boolean = true,
    val claimedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isClaimed(): Boolean = claimedUserId.isNotBlank()
    fun isCurrentlySuspended(nowMs: Long = System.currentTimeMillis()): Boolean =
        suspendedUntilMillis > nowMs
    fun isLockedOut(nowMs: Long = System.currentTimeMillis()): Boolean =
        !active || banned || isCurrentlySuspended(nowMs)
    fun hasAnyCapabilityRestriction(): Boolean =
        !pttEnabled || !messagingEnabled || !micEnabled || !videoEnabled
}

@Keep
@IgnoreExtraProperties
data class CompanyCode(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val ownerEmail: String = "",
    val companyName: String = "",
    val companyThreadId: String = "",
    val companyCode: String = "",
    val pin: String = "",
    val maxSubAccounts: Int = 50,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CompanySubAccountFileNote(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val subAccountId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val category: String = "NOTE",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class WorkOrderType(val label: String) {
    WORK_ORDER("Work Order"),
    NOTE("Supervisor Note");

    companion object {
        fun fromRaw(raw: String?): WorkOrderType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: WORK_ORDER
    }
}

enum class WorkOrderPriority(val label: String) {
    NORMAL("Normal"),
    URGENT("Urgent");

    companion object {
        fun fromRaw(raw: String?): WorkOrderPriority =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NORMAL
    }
}

enum class WorkOrderStatus(val label: String) {
    OPEN("Needs Attention"),
    ACKNOWLEDGED("Acknowledged"),
    COMPLETED("Completed");

    companion object {
        fun fromRaw(raw: String?): WorkOrderStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class WorkOrder(
    @DocumentId val id: String = "",
    val companyOwnerId: String = "",
    val threadId: String = "",
    val supervisorUids: List<String> = emptyList(),
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = "Owner",
    val targetUserId: String = "",
    val targetName: String = "",
    val orderType: String = WorkOrderType.WORK_ORDER.name,
    val priority: String = WorkOrderPriority.NORMAL.name,
    val title: String = "",
    val body: String = "",
    val status: String = WorkOrderStatus.OPEN.name,
    val acknowledged: Boolean = false,
    val acknowledgedAtMillis: Long = 0L,
    val completedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun orderTypeEnum(): WorkOrderType = WorkOrderType.fromRaw(orderType)
    fun priorityEnum(): WorkOrderPriority = WorkOrderPriority.fromRaw(priority)
    fun statusEnum(): WorkOrderStatus = WorkOrderStatus.fromRaw(status)
    fun isUrgent(): Boolean = priorityEnum() == WorkOrderPriority.URGENT
}

enum class EmployeeRequestCategory(val label: String) {
    SCHEDULE("Schedule / Time Off"),
    SUPPLIES("Supplies / Equipment"),
    DISPATCH("Dispatch / Backup"),
    OTHER("General Request");

    companion object {
        fun fromRaw(raw: String?): EmployeeRequestCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OTHER
    }
}

enum class EmployeeRequestStatus(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    DENIED("Denied"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String?): EmployeeRequestStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class EmployeeRequest(
    @DocumentId val id: String = "",
    val companyOwnerId: String = "",
    val threadId: String = "",
    val supervisorUids: List<String> = emptyList(),
    val requesterId: String = "",
    val requesterName: String = "",
    val category: String = EmployeeRequestCategory.OTHER.name,
    val subject: String = "",
    val details: String = "",
    val urgent: Boolean = false,
    val status: String = EmployeeRequestStatus.PENDING.name,
    val reviewedById: String = "",
    val reviewedByName: String = "",
    val reviewerNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): EmployeeRequestCategory = EmployeeRequestCategory.fromRaw(category)
    fun statusEnum(): EmployeeRequestStatus = EmployeeRequestStatus.fromRaw(status)
}

enum class UsageLimitType(
    val label: String,
    val shortLabel: String,
    val isDaily: Boolean
) {
    PTT_MONTHLY("PTT Live (Monthly)", "PTT Live", false),
    VOICE_NOTE_MONTHLY("Voice Notes (Monthly)", "Voice Notes", false),
    VOICE_DAILY("Phone Voice Calls (Daily)", "Voice Daily", true),
    VOICE_MONTHLY("Phone Voice Calls (Monthly)", "Voice Monthly", false),
    VIDEO_DAILY("Video Calls (Daily)", "Video Daily", true),
    VIDEO_MONTHLY("Video Calls (Monthly)", "Video Monthly", false),
    STORIES_WEEKLY("Stories (Weekly)", "Stories", false),
    CUSTOM_THEME("Custom App Themes", "Themes", false),
    SAVED_MEDIA_TOTAL("Saved Chat Media (Free Limit)", "Saved Media", false);

    companion object {
        fun fromRaw(raw: String?): UsageLimitType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: VOICE_DAILY
    }
}

@Keep
@IgnoreExtraProperties
data class UsageLimitHit(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val proTier: String = ProTier.FREE.name,
    val limitType: String = UsageLimitType.VOICE_DAILY.name,
    val dateKey: String = "",
    val limitLabel: String = "",
    val usedMinutes: Long = 0L,
    val limitMinutes: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun limitTypeEnum(): UsageLimitType = UsageLimitType.fromRaw(limitType)
    fun proTierEnum(): ProTier = ProTier.fromRaw(proTier)
}

enum class StaffAuditCategory(val label: String) {
    MUTE("Mute / Mic"),
    BAN("Ban / Suspend"),
    ROOM_EDIT("Room Edit"),
    PERK_TIER("Perk / Tier"),
    BROADCAST("Broadcast"),
    SESSION("Session"),
    OTHER("Moderation");

    companion object {
        fun fromRaw(raw: String?): StaffAuditCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OTHER
    }
}

@Keep
@IgnoreExtraProperties
data class StaffActionLog(
    @DocumentId val id: String = "",
    val category: String = StaffAuditCategory.OTHER.name,
    val actionType: String = "",
    val actionLabel: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val actorTier: String = StaffTier.SUPPORT.name,
    val targetUserId: String = "",
    val targetName: String = "",
    val roomId: String = "",
    val roomTitle: String = "",
    val durationLabel: String = "",
    val reason: String = "",
    val createdAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun categoryEnum(): StaffAuditCategory = StaffAuditCategory.fromRaw(category)
    fun actorTierEnum(): StaffTier = StaffTier.fromRaw(actorTier)
    fun effectiveTimestampMillis(): Long =
        if (createdAtMillis > 0L) createdAtMillis else (createdAt?.toDate()?.time ?: 0L)
}

enum class GlobalNoticeTarget(val label: String, val shortLabel: String) {
    ALL("Rooms & DMs", "All Chats"),
    ROOMS("Active Rooms Only", "Rooms"),
    DMS("Active DMs Only", "DMs");

    companion object {
        fun fromRaw(raw: String?): GlobalNoticeTarget =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ALL
    }
}

enum class GlobalNoticeCategory(val label: String) {
    MAINTENANCE("Maintenance"),
    UPDATE("Update"),
    EVENT("Event"),
    NOTICE("Notice");

    companion object {
        fun fromRaw(raw: String?): GlobalNoticeCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NOTICE
    }
}

@Keep
@IgnoreExtraProperties
data class GlobalChatNotice(
    @DocumentId val id: String = "",
    val active: Boolean = false,
    val category: String = GlobalNoticeCategory.NOTICE.name,
    val targetScope: String = GlobalNoticeTarget.ALL.name,
    val title: String = "",
    val message: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderTier: String = StaffTier.ADMIN.name,
    val expiresAtMillis: Long = 0L,
    val publishedAtMillis: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): GlobalNoticeCategory = GlobalNoticeCategory.fromRaw(category)
    fun targetScopeEnum(): GlobalNoticeTarget = GlobalNoticeTarget.fromRaw(targetScope)
    fun senderTierEnum(): StaffTier = StaffTier.fromRaw(senderTier)

    fun isCurrentlyLive(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!active || message.isBlank()) return false
        if (expiresAtMillis > 0L && expiresAtMillis <= nowMs) return false
        return true
    }

    fun isLiveForRooms(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!isCurrentlyLive(nowMs)) return false
        val scope = targetScopeEnum()
        return scope == GlobalNoticeTarget.ALL || scope == GlobalNoticeTarget.ROOMS
    }

    fun isLiveForDms(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!isCurrentlyLive(nowMs)) return false
        val scope = targetScopeEnum()
        return scope == GlobalNoticeTarget.ALL || scope == GlobalNoticeTarget.DMS
    }

    fun remainingLabel(nowMs: Long = System.currentTimeMillis()): String {
        if (!isCurrentlyLive(nowMs)) return "Ended"
        if (expiresAtMillis <= 0L) return "Until cleared"
        val remMs = (expiresAtMillis - nowMs).coerceAtLeast(0L)
        val totalMin = ((remMs + 59_999L) / 60_000L).coerceAtLeast(1L)
        val hours = totalMin / 60L
        val mins = totalMin % 60L
        return when {
            hours > 0L && mins > 0L -> "${hours}h ${mins}m left"
            hours > 0L -> "${hours}h left"
            else -> "${mins}m left"
        }
    }
}

/**
 * Quiet read-only staff/admin snapshot showing a user's recent 24h message & PTT counts,
 * remaining tier minutes & weekly stories, active cooldowns/bounces/rate limits, and report history.
 */
data class UserActivityLimitPeek(
    val userId: String,
    val displayName: String = "",
    val handle: String = "",
    val staffTier: StaffTier = StaffTier.USER,
    val effectiveProTier: ProTier = ProTier.FREE,
    val proStatusLabel: String = "Free Tier",
    val profile: UserProfile? = null,
    val moderationFile: UserModerationFile? = null,
    val recentRoomMessages24h: Int = 0,
    val recentRoomPttClips24h: Int = 0,
    val recentDmMessages24h: Int = 0,
    val recentDmPttClips24h: Int = 0,
    val pttMonthUsedMin: Int = 0,
    val pttMonthUsedSec: Long = 0L,
    val pttMonthLimitMin: Int? = null,
    val voiceNotesMonthUsed: Int = 0,
    val voiceNotesMonthLimit: Int? = null,
    val voiceNoteMaxDurationSec: Int? = null,
    val voiceDayUsedMin: Int = 0,
    val voiceDayUsedSec: Long = 0L,
    val voiceDayLimitMin: Int? = null,
    val voiceMonthUsedMin: Int = 0,
    val voiceMonthUsedSec: Long = 0L,
    val voiceMonthLimitMin: Int? = null,
    val videoDayUsedMin: Int = 0,
    val videoDayUsedSec: Long = 0L,
    val videoDayLimitMin: Int? = null,
    val videoMonthUsedMin: Int = 0,
    val videoMonthUsedSec: Long = 0L,
    val videoMonthLimitMin: Int? = null,
    val storiesUsedThisWeek: Int = 0,
    val storiesWeeklyLimit: Int? = null,
    val recentPicUploads10m: Int = 0,
    val remainingPicUploads10m: Int = 10,
    val recentAddPeopleCount: Int = 0,
    val recentSpamViolationsCount: Int = 0,
    val activeUnlimitedPasses: Map<String, String> = emptyMap(),
    val activeCooldowns: List<String> = emptyList(),
    val recentLimitHits: List<UsageLimitHit> = emptyList(),
    val reportsAgainstCount: Int = 0,
    val openReportsCount: Int = 0,
    val reportsFiledByUserCount: Int = 0,
    val warningCount: Int = 0,
    val recentReportsAgainst: List<SafetyReport> = emptyList()
) {
    val totalRecentMessages24h: Int get() = recentRoomMessages24h + recentDmMessages24h
    val totalRecentPttClips24h: Int get() = recentRoomPttClips24h + recentDmPttClips24h
    fun pttMonthRemainingMin(): Int? = pttMonthLimitMin?.let { (it - pttMonthUsedMin).coerceAtLeast(0) }
    fun voiceNotesMonthRemaining(): Int? = voiceNotesMonthLimit?.let { (it - voiceNotesMonthUsed).coerceAtLeast(0) }
    fun voiceDayRemainingMin(): Int? = voiceDayLimitMin?.let { (it - voiceDayUsedMin).coerceAtLeast(0) }
    fun voiceMonthRemainingMin(): Int? = voiceMonthLimitMin?.let { (it - voiceMonthUsedMin).coerceAtLeast(0) }
    fun videoDayRemainingMin(): Int? = videoDayLimitMin?.let { (it - videoDayUsedMin).coerceAtLeast(0) }
    fun videoMonthRemainingMin(): Int? = videoMonthLimitMin?.let { (it - videoMonthUsedMin).coerceAtLeast(0) }
    fun storiesRemainingThisWeek(): Int? = storiesWeeklyLimit?.let { (it - storiesUsedThisWeek).coerceAtLeast(0) }
}

data class UserActivePttSession(
    val threadId: String,
    val title: String,
    val isGroup: Boolean,
    val participantCount: Int,
    val activePttMemberNames: List<String>,
    val isLiveRoomAudio: Boolean
)

data class UserActiveVoiceCallSession(
    val sourceType: String,
    val targetId: String,
    val title: String,
    val stateLabel: String,
    val isGroup: Boolean
)

data class UserActiveVideoSession(
    val sourceType: String,
    val targetId: String,
    val title: String,
    val stateLabel: String,
    val isGroup: Boolean
)

data class UserCurrentSessionsSnapshot(
    val targetUserId: String,
    val pttSessions: List<UserActivePttSession> = emptyList(),
    val voiceCallSessions: List<UserActiveVoiceCallSession> = emptyList(),
    val videoCallSessions: List<UserActiveVideoSession> = emptyList(),
    val loadedAtMillis: Long = System.currentTimeMillis()
) {
    val totalCount: Int
        get() = pttSessions.size + voiceCallSessions.size + videoCallSessions.size
}

fun formatCompactViewCount(count: Long): String {
    val safe = count.coerceAtLeast(0L)
    return when {
        safe >= 1_000_000L -> {
            val formatted = String.format(java.util.Locale.US, "%.1f", safe / 1_000_000.0)
            "${formatted.removeSuffix(".0")}M"
        }
        safe >= 1_000L -> {
            val formatted = String.format(java.util.Locale.US, "%.1f", safe / 1_000.0)
            "${formatted.removeSuffix(".0")}K"
        }
        else -> safe.toString()
    }
}

/**
 * Payload representing an urgent DM banner broadcast sent by another participant in a 1-on-1 or Group DM.
 */
data class UrgentDmBannerAlert(
    val threadId: String,
    val threadTitle: String,
    val isGroup: Boolean,
    val authorId: String,
    val authorName: String,
    val message: String,
    val colorHex: String = "#00E5FF",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val expiresAtMillis: Long = 0L
) {
    fun dateTimeLine(): String = formatUrgentBannerDateTimeLine(createdAtMillis)
    fun authorMessageLine(): String = "${authorName.ifBlank { "Member" }}: $message"
    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean =
        expiresAtMillis > 0L && nowMs >= expiresAtMillis
}

/**
 * Formats the urgent DM banner header timestamp in the requested layout:
 * `Date: MMM d, yyyy  h:mm a`
 */
fun formatUrgentBannerDateTimeLine(timestampMillis: Long): String {
    val safeMs = if (timestampMillis > 0L) timestampMillis else System.currentTimeMillis()
    val date = java.util.Date(safeMs)
    val locale = java.util.Locale.getDefault()
    val dateStr = java.text.SimpleDateFormat("MMM d, yyyy", locale).format(date)
    val timeStr = java.text.SimpleDateFormat("h:mm a", locale).format(date)
    return "Date: $dateStr  $timeStr"
}








