package com.example.notifications

import android.Manifest
import android.app.KeyguardManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.DirectThread
import com.example.data.DirectoryEntry
import com.example.data.Friendship
import com.example.data.LiveDisplayNameRegistry
import com.example.data.PostComment
import com.example.data.PresenceStatus
import com.example.data.ProfilePost
import com.example.data.Reel
import com.example.data.ReelComment
import com.example.data.RoomTransfer
import com.example.data.StaffTier
import com.example.data.UrgentDmBannerAlert
import com.example.data.UserFollow
import com.example.ui.theme.AppLayoutOption
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Source
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

import com.example.media.LivePttSessionManager
import com.example.media.PttChirpSoundEngine

data class LockScreenGroupMember(
    val userId: String = "",
    val displayName: String = "",
    val staffTier: String = StaffTier.USER.name
) {
    fun staffTierEnum(): StaffTier = StaffTier.fromRaw(staffTier)
}

/**
 * Snapshot of the most recent incoming Private Message shown on the lock screen when enabled.
 */
data class LockScreenRecentDm(
    val threadId: String,
    val senderId: String,
    val senderName: String,
    val threadTitle: String,
    val messageText: String,
    val timestampMillis: Long,
    val isGroup: Boolean = false,
    val voxOfficial: Boolean = false,
    val senderTier: String = StaffTier.USER.name,
    val peerUserId: String = "",
    val participantCount: Int = 2,
    val peerTier: String = senderTier,
    val groupMembers: List<LockScreenGroupMember> = emptyList(),
    val hasCustomGroupName: Boolean = false
) {
    fun senderTierEnum(): StaffTier = StaffTier.fromRaw(senderTier)
    fun peerTierEnum(): StaffTier = StaffTier.fromRaw(peerTier)
    fun isGroupConversation(): Boolean = isGroup || participantCount > 2
}

fun DirectThread.buildLockScreenGroupMembers(
    context: Context,
    myUid: String,
    directoryByUid: Map<String, DirectoryEntry> = emptyMap()
): List<LockScreenGroupMember> {
    if (!isGroupConversation() || voxOfficial || isGiftReceivedThread() || hasCustomGroupTitle(myUid)) {
        return emptyList()
    }
    return otherGroupParticipantIds(myUid)
        .take(12)
        .mapNotNull { pid ->
            val dirEntry = directoryByUid[pid]
            val baseName = dirEntry?.effectiveDisplayName()?.trim()?.takeIf { it.isNotBlank() }
                ?: LiveDisplayNameRegistry.resolve(pid, resolveParticipantName(pid)).trim()
            if (baseName.isBlank()) return@mapNotNull null
            val resolvedName = FriendCustomizationPrefs.resolveDisplayName(context, pid, baseName)
            val tier = when {
                dirEntry != null && dirEntry.isAdminIdentityDisguised() -> dirEntry.tierEnum()
                dirEntry != null && dirEntry.tierEnum() != StaffTier.USER -> dirEntry.tierEnum()
                pid == userAId -> LiveDisplayNameRegistry.resolveTier(pid, StaffTier.fromRaw(userATier))
                pid == userBId -> LiveDisplayNameRegistry.resolveTier(pid, StaffTier.fromRaw(userBTier))
                else -> LiveDisplayNameRegistry.resolveTier(pid, StaffTier.USER)
            }
            LockScreenGroupMember(
                userId = pid,
                displayName = resolvedName,
                staffTier = tier.name
            )
        }
}

const val DND_MISSED_VOICE_CALL_PREFIX = "📞 Missed voice call (Do Not Disturb)"
const val DND_MISSED_VIDEO_CALL_PREFIX = "📹 Missed video call (Do Not Disturb)"

/**
 * Represents a DM, voice call attempt, or video call attempt silently captured while
 * the user had Do Not Disturb enabled, to be summarized when DND is turned off.
 */
data class DndMissedItem(
    val id: String,
    val threadId: String,
    val type: String,
    val senderId: String,
    val senderName: String,
    val threadTitle: String,
    val previewText: String,
    val timestampMillis: Long
) {
    companion object {
        const val TYPE_DM = "DM"
        const val TYPE_VOICE_CALL = "VOICE_CALL"
        const val TYPE_VIDEO_CALL = "VIDEO_CALL"
    }
}

/**
 * Notification event emitted when someone reacts, likes, or comments on one of the
 * signed-in user's posts, pictures, or reels.
 */
data class PostActivityNotificationEvent(
    val id: String,
    val postId: String,
    val actorId: String,
    val actorName: String,
    val title: String,
    val body: String,
    val badgeEmoji: String,
    val isPicture: Boolean,
    val isStory: Boolean = false,
    val isComment: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis(),
    val targetThreadId: String = "",
    val targetRoomId: String = "",
    val isFollower: Boolean = false
)

/**
 * Incoming DM Invite or Room Invite event.
 * Shown as an in-app popup when the app is open and unlocked,
 * or posted as a phone OS notification when the app is in the background.
 */
data class IncomingInvitePopupEvent(
    val id: String,
    val isRoomInvite: Boolean,
    val title: String,
    val subtitle: String,
    val body: String,
    val targetThreadId: String = "",
    val targetRoomId: String = "",
    val inviterName: String = "",
    val consumesRoomTransfer: Boolean = false
)

/**
 * Lock screen background themes. Match App Theme and Midnight Navy are free for all users;
 * premium gradient themes and Custom Photo require an active VOX Pro membership.
 */
enum class LockScreenBackgroundPreset(
    val id: String,
    val label: String,
    val topHex: String,
    val midHex: String,
    val bottomHex: String,
    val requiresPro: Boolean
) {
    MATCH_APP_THEME(
        id = "MATCH_APP_THEME",
        label = "Same as App Theme",
        topHex = "#0044A8",
        midHex = "#006EE6",
        bottomHex = "#002F78",
        requiresPro = false
    ),
    MIDNIGHT_NAVY(
        id = "MIDNIGHT_NAVY",
        label = "Midnight Navy",
        topHex = "#060B18",
        midHex = "#0B162C",
        bottomHex = "#050A14",
        requiresPro = false
    ),
    AURORA_TEAL(
        id = "AURORA_TEAL",
        label = "Aurora Teal",
        topHex = "#042F2E",
        midHex = "#0B3B49",
        bottomHex = "#041620",
        requiresPro = true
    ),
    ROYAL_AMETHYST(
        id = "ROYAL_AMETHYST",
        label = "Royal Amethyst",
        topHex = "#1E1038",
        midHex = "#3B1760",
        bottomHex = "#120824",
        requiresPro = true
    ),
    CRIMSON_EMBER(
        id = "CRIMSON_EMBER",
        label = "Crimson Ember",
        topHex = "#2D0A14",
        midHex = "#5A1224",
        bottomHex = "#17050A",
        requiresPro = true
    ),
    EMERALD_RADIO(
        id = "EMERALD_RADIO",
        label = "Emerald Radio",
        topHex = "#052E16",
        midHex = "#0B4A2A",
        bottomHex = "#031A0E",
        requiresPro = true
    ),
    SUNSET_GOLD(
        id = "SUNSET_GOLD",
        label = "Sunset Gold",
        topHex = "#311608",
        midHex = "#6B2E0E",
        bottomHex = "#180A04",
        requiresPro = true
    ),
    CARBON_STEALTH(
        id = "CARBON_STEALTH",
        label = "Carbon Stealth",
        topHex = "#111827",
        midHex = "#1F2937",
        bottomHex = "#090D16",
        requiresPro = true
    ),
    GRAPHITE_TITANIUM(
        id = "GRAPHITE_TITANIUM",
        label = "Graphite Titanium",
        topHex = "#10131A",
        midHex = "#222938",
        bottomHex = "#0A0D12",
        requiresPro = true
    ),
    SAPPHIRE_HORIZON(
        id = "SAPPHIRE_HORIZON",
        label = "Sapphire Horizon",
        topHex = "#071A38",
        midHex = "#103970",
        bottomHex = "#040E21",
        requiresPro = true
    ),
    OBSIDIAN_BRONZE(
        id = "OBSIDIAN_BRONZE",
        label = "Obsidian Bronze",
        topHex = "#14110E",
        midHex = "#302418",
        bottomHex = "#0A0806",
        requiresPro = true
    ),
    NORDIC_PINE(
        id = "NORDIC_PINE",
        label = "Nordic Pine",
        topHex = "#0A1C1E",
        midHex = "#163B42",
        bottomHex = "#061114",
        requiresPro = true
    ),
    CUSTOM_PHOTO(
        id = "CUSTOM_PHOTO",
        label = "Custom Photo",
        topHex = "#060B18",
        midHex = "#0B162C",
        bottomHex = "#050A14",
        requiresPro = true
    );

    companion object {
        fun fromId(raw: String?): LockScreenBackgroundPreset =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: MIDNIGHT_NAVY
    }
}

/**
 * Selectable Push-to-Talk lock screen layouts. Classic Radio is available to everyone;
 * studio & executive layouts are unlocked for VIP Pro members, Admins, and Staff.
 */
enum class LockScreenLayoutOption(
    val id: String,
    val label: String,
    val tagline: String,
    val description: String,
    val requiresVipProOrStaff: Boolean
) {
    MATCH_APP_LAYOUT(
        id = "MATCH_APP_LAYOUT",
        label = "Same as App Layout",
        tagline = "Auto-syncs with App",
        description = "Automatically matches the layout style you chose for the app.",
        requiresVipProOrStaff = false
    ),
    CLASSIC_WALKIE(
        id = "CLASSIC_WALKIE",
        label = "Classic Radio",
        tagline = "Default VOX deck",
        description = "Recent DM card at top, centered push-to-talk ring, and collapsible controls drawer.",
        requiresVipProOrStaff = false
    ),
    CLEAN_STUDIO_GLASS(
        id = "CLEAN_STUDIO_GLASS",
        label = "Clean Studio Glass",
        tagline = "VIP Pro · Frosted Glass",
        description = "Translucent frosted-glass cards, luminous hairline borders, and thumb-ready studio controls.",
        requiresVipProOrStaff = true
    ),
    EXECUTIVE_DECK(
        id = "EXECUTIVE_DECK",
        label = "Executive Compact",
        tagline = "VIP Pro · Split Thumb Deck",
        description = "Matte telemetry bar paired with a 1-tap quick-control column and wide thumb PTT pad.",
        requiresVipProOrStaff = true
    ),
    COMMAND_CONSOLE(
        id = "COMMAND_CONSOLE",
        label = "Command Console",
        tagline = "VIP Pro · Studio Console",
        description = "Live broadcast header, quick Audio/Beep command strip, and wide bottom thumb transmit bar.",
        requiresVipProOrStaff = true
    ),
    MINIMAL_DRIVE(
        id = "MINIMAL_DRIVE",
        label = "Minimal Drive",
        tagline = "VIP Pro · Oversized Pad",
        description = "Distraction-free high-contrast deck with an oversized transmit pad for instant eyes-free control.",
        requiresVipProOrStaff = true
    ),
    TACTICAL_SPLIT(
        id = "TACTICAL_SPLIT",
        label = "Broadcast Pro",
        tagline = "VIP Pro · Dual-Pane Studio",
        description = "Side-by-side quick audio toggles and tall vertical thumb transmit paddle.",
        requiresVipProOrStaff = true
    );

    companion object {
        fun fromId(raw: String?): LockScreenLayoutOption =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: MATCH_APP_LAYOUT

        fun fromAppLayout(appLayout: AppLayoutOption): LockScreenLayoutOption = when (appLayout) {
            AppLayoutOption.FLOATING_PILL -> CLASSIC_WALKIE
            AppLayoutOption.CLASSIC_DOCK -> CLASSIC_WALKIE
            AppLayoutOption.GLASS_CAPSULE -> CLEAN_STUDIO_GLASS
            AppLayoutOption.EXECUTIVE_BAR -> EXECUTIVE_DECK
            AppLayoutOption.TOP_SWITCHER -> COMMAND_CONSOLE
            AppLayoutOption.COMPACT_ZEN -> MINIMAL_DRIVE
            AppLayoutOption.SIDE_RAIL -> TACTICAL_SPLIT
            AppLayoutOption.RIGHT_RAIL -> TACTICAL_SPLIT
        }

        fun resolve(
            requested: LockScreenLayoutOption,
            matchedAppLayout: AppLayoutOption,
            isLayoutsUnlocked: Boolean
        ): LockScreenLayoutOption = when {
            requested == MATCH_APP_LAYOUT -> fromAppLayout(matchedAppLayout)
            requested.requiresVipProOrStaff && !isLayoutsUnlocked -> CLASSIC_WALKIE
            else -> requested
        }
    }
}

/**
 * Tracks whether the app UI is currently visible and which private chat thread (if any)
 * is open in the foreground so we never buzz the user for the exact chat they are reading.
 */
object VoxStageNotificationState {
    @Volatile
    var isAppInForeground: Boolean = false

    @Volatile
    var isMainActivityForeground: Boolean = false

    @Volatile
    var activeDmThreadId: String? = null

    @Volatile
    var isLockScreenOpen: Boolean = false
}

/**
 * Persists notification preferences and per-thread deduplication keys so background workers
 * and process restarts never spam duplicate notifications for messages already notified.
 */
object DirectMessageNotificationPrefs {
    private const val PREFS_NAME = "voxstage_dm_notifications"
    private const val KEY_ENABLED = "dm_notifications_enabled"
    private const val KEY_FRIEND_ATTENTION_ALERTS_ENABLED = "dm_friend_attention_alerts_enabled"
    private const val KEY_READ_RECEIPTS_ENABLED = "dm_read_receipts_enabled"
    private const val KEY_VOLUME_DOWN_PTT_ENABLED = "ptt_volume_down_enabled"
    private const val KEY_LOCK_SCREEN_PTT_ENABLED = "ptt_lock_screen_enabled"
    private const val KEY_LOCK_SCREEN_RECENT_DM_ENABLED = "ptt_lock_screen_recent_dm_enabled"
    private const val KEY_RECENT_DM_THREAD_ID = "lock_recent_dm_thread_id"
    private const val KEY_RECENT_DM_SENDER_ID = "lock_recent_dm_sender_id"
    private const val KEY_RECENT_DM_SENDER_NAME = "lock_recent_dm_sender_name"
    private const val KEY_RECENT_DM_THREAD_TITLE = "lock_recent_dm_thread_title"
    private const val KEY_RECENT_DM_TEXT = "lock_recent_dm_text"
    private const val KEY_RECENT_DM_TIME = "lock_recent_dm_time"
    private const val KEY_RECENT_DM_IS_GROUP = "lock_recent_dm_is_group"
    private const val KEY_RECENT_DM_VOX_OFFICIAL = "lock_recent_dm_vox_official"
    private const val KEY_RECENT_DM_SENDER_TIER = "lock_recent_dm_sender_tier"
    private const val KEY_RECENT_DM_PEER_TIER = "lock_recent_dm_peer_tier"
    private const val KEY_RECENT_DM_PEER_USER_ID = "lock_recent_dm_peer_user_id"
    private const val KEY_RECENT_DM_PARTICIPANT_COUNT = "lock_recent_dm_participant_count"
    private const val KEY_RECENT_DM_GROUP_MEMBERS_JSON = "lock_recent_dm_group_members_json"
    private const val KEY_RECENT_DM_HAS_CUSTOM_GROUP_NAME = "lock_recent_dm_has_custom_group_name"
    private const val KEY_PTT_LOUDSPEAKER_ENABLED = "ptt_loudspeaker_enabled"
    private const val KEY_PTT_SILENT_MODE_ENABLED = "ptt_silent_mode_enabled"
    private const val KEY_PTT_BEEP_SILENCED = "ptt_beep_silenced"
    private const val KEY_FLOATING_PTT_ENABLED = "ptt_floating_overlay_enabled"
    private const val KEY_BACKGROUND_FLOATING_PTT_BUBBLE_ENABLED = "ptt_background_floating_bubble_enabled"
    private const val KEY_VOLUME_DOWN_VOICE_NOTE_ENABLED = "ptt_volume_down_voice_note_enabled"
    private const val KEY_VOL_VOICE_NOTE_INITIALIZED_UID = "ptt_vol_voice_note_initialized_uid"
    private const val KEY_VOL_VOICE_NOTE_BANNER_HIDDEN = "vol_voice_note_banner_hidden"
    private const val KEY_LOCK_SCREEN_DND_ENABLED = "ptt_lock_screen_dnd_enabled"
    private const val KEY_DND_MISSED_ITEMS_JSON = "dnd_missed_items_json"
    private const val MAX_DND_MISSED_ITEMS = 50
    private const val KEY_OVERLAY_FIRST_OPEN_PROMPTED = "overlay_first_open_prompted"
    private const val KEY_SEEDED_PREFIX = "dm_seeded_"
    private const val KEY_LAST_NOTIFIED_PREFIX = "dm_last_"
    private const val KEY_DISMISSED_POPUP_PREFIX = "dm_dismissed_popup_"
    private const val KEY_LAST_FRIEND_ALERT_PREFIX = "dm_last_alert_"
    private const val KEY_LAST_GROUP_ALERT_PREFIX = "dm_last_group_alert_"
    private const val KEY_LAST_BANNER_BROADCAST_PREFIX = "dm_last_banner_broadcast_"
    private const val KEY_LAST_PRIORITY_CHIRP_PREFIX = "dm_last_priority_chirp_"
    private const val KEY_URGENT_BANNER_THREAD_ID = "urgent_banner_thread_id"
    private const val KEY_URGENT_BANNER_THREAD_TITLE = "urgent_banner_thread_title"
    private const val KEY_URGENT_BANNER_IS_GROUP = "urgent_banner_is_group"
    private const val KEY_URGENT_BANNER_AUTHOR_ID = "urgent_banner_author_id"
    private const val KEY_URGENT_BANNER_AUTHOR_NAME = "urgent_banner_author_name"
    private const val KEY_URGENT_BANNER_MESSAGE = "urgent_banner_message"
    private const val KEY_URGENT_BANNER_COLOR_HEX = "urgent_banner_color_hex"
    private const val KEY_URGENT_BANNER_CREATED_MS = "urgent_banner_created_ms"
    private const val KEY_URGENT_BANNER_EXPIRES_MS = "urgent_banner_expires_ms"
    private const val KEY_LAST_PTT_BEEP_PREFIX = "dm_last_ptt_beep_"
    private const val KEY_CLEARED_CHIRP_WATERMARKS_PREFIX = "dm_cleared_chirp_watermarks_"
    private const val KEY_SENT_PTT_BEEP_HISTORY_PREFIX = "dm_sent_ptt_beep_history_"
    private const val KEY_LAST_SENT_ALERT_PREFIX = "dm_last_sent_alert_"
    private const val KEY_DISMISSED_BROADCASTS_PREFIX = "dismissed_app_broadcasts_"
    private const val KEY_DISMISSED_NON_URGENT_ALERTS_PREFIX = "dismissed_non_urgent_alerts_"
    private const val KEY_NOTIFIED_OWNER_PROTECTION_PREFIX = "notified_owner_protection_"
    private const val KEY_SEEN_BELL_NOTIF_IDS_PREFIX = "seen_bell_notif_ids_"
    private const val KEY_BELL_NOTIF_HISTORY_PREFIX = "bell_notif_history_json_"
    private const val KEY_BELL_BACKFILL_DONE_PREFIX = "bell_backfill_done_"
    private const val KEY_ALWAYS_PTT_THREAD_IDS_PREFIX = "always_ptt_thread_ids_"
    private const val KEY_GROUP_ALWAYS_PTT_ENABLED_IDS_PREFIX = "group_always_ptt_enabled_ids_"
    private const val KEY_GROUP_ALWAYS_PTT_SELF_DISABLED_IDS_PREFIX = "group_always_ptt_self_disabled_ids_"
    private const val KEY_INSTALL_BASELINE_MS_PREFIX = "notif_install_baseline_ms_"
    private const val KEY_SEEDED_INVITE_IDS_PREFIX = "seeded_invite_ids_"
    private const val MAX_BELL_NOTIF_HISTORY = 500
    private const val KEY_FRIEND_ONLINE_NOTIFY_ENABLED = "friend_online_notify_enabled"
    private const val KEY_LAST_FRIEND_ONLINE_NOTIF_PREFIX = "last_friend_online_notif_"
    private const val KEY_LOCK_SCREEN_BG_PRESET = "lock_screen_bg_preset"
    private const val KEY_LOCK_SCREEN_BG_PHOTO_BASE64 = "lock_screen_bg_photo_base64"
    private const val KEY_LOCK_SCREEN_CUSTOM_BG_UNLOCKED = "lock_screen_custom_bg_unlocked"
    private const val KEY_LOCK_SCREEN_LAYOUT_ID = "lock_screen_layout_id"
    private const val KEY_LOCK_SCREEN_LAYOUTS_UNLOCKED = "lock_screen_layouts_unlocked"
    private const val KEY_KEEP_CPU_AWAKE_ENABLED = "ptt_keep_cpu_awake_enabled"
    private const val KEY_POST_ACTIVITY_NOTIFY_ENABLED = "post_activity_notify_enabled"
    private const val KEY_SMARTWATCH_DM_ENABLED = "dm_smartwatch_bridge_enabled"
    private const val KEY_PTT_SPAM_WARNING_AT_PREFIX = "ptt_spam_warning_at_"
    private const val KEY_PTT_LOCAL_SUSPENDED_UNTIL_PREFIX = "ptt_local_suspended_until_"
    private const val KEY_PRESENCE_SCREEN_OFF_AT_MS = "presence_screen_off_at_ms"
    private const val KEY_PRESENCE_MANUAL_STATUS_PREFIX = "presence_manual_status_"
    private const val KEY_PRESENCE_MANUAL_IDLE_SINCE_PREFIX = "presence_manual_idle_since_"
    private const val KEY_PRESENCE_APP_CLOSED_BY_USER = "presence_app_closed_by_user"

    const val FRIEND_ALERT_COOLDOWN_MS = 5 * 60 * 1000L
    const val FRIEND_ONLINE_COOLDOWN_MS = 5 * 60 * 1000L
    const val PTT_BEEP_MAX_PER_WINDOW = 5
    const val PTT_BEEP_WINDOW_MS = 3 * 60 * 1000L

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getPttSpamWarningAtMillis(context: Context, uid: String): Long =
        if (uid.isBlank()) 0L else prefs(context).getLong("$KEY_PTT_SPAM_WARNING_AT_PREFIX$uid", 0L)

    fun setPttSpamWarningAtMillis(context: Context, uid: String, millis: Long) {
        if (uid.isBlank()) return
        prefs(context).edit().putLong("$KEY_PTT_SPAM_WARNING_AT_PREFIX$uid", millis).apply()
    }

    fun getLocalPttSuspendedUntilMillis(context: Context, uid: String): Long =
        if (uid.isBlank()) 0L else prefs(context).getLong("$KEY_PTT_LOCAL_SUSPENDED_UNTIL_PREFIX$uid", 0L)

    fun setLocalPttSuspendedUntilMillis(context: Context, uid: String, millis: Long) {
        if (uid.isBlank()) return
        prefs(context).edit().putLong("$KEY_PTT_LOCAL_SUSPENDED_UNTIL_PREFIX$uid", millis).apply()
    }

    fun clearPttSpamState(context: Context, uid: String) {
        if (uid.isBlank()) return
        prefs(context).edit()
            .remove("$KEY_PTT_SPAM_WARNING_AT_PREFIX$uid")
            .remove("$KEY_PTT_LOCAL_SUSPENDED_UNTIL_PREFIX$uid")
            .apply()
    }

    fun isDmNotificationsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ENABLED, true)

    fun setDmNotificationsEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun isFriendAttentionAlertsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_FRIEND_ATTENTION_ALERTS_ENABLED, true)

    fun setFriendAttentionAlertsEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_FRIEND_ATTENTION_ALERTS_ENABLED, enabled).apply()
    }

    fun isFriendOnlineNotifyEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_FRIEND_ONLINE_NOTIFY_ENABLED, false)

    fun setFriendOnlineNotifyEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_FRIEND_ONLINE_NOTIFY_ENABLED, enabled).apply()
    }

    fun getLastFriendOnlineNotifiedMillis(context: Context, uid: String, friendUid: String): Long =
        prefs(context).getLong("${KEY_LAST_FRIEND_ONLINE_NOTIF_PREFIX}${uid}_$friendUid", 0L)

    fun setLastFriendOnlineNotifiedMillis(context: Context, uid: String, friendUid: String, millis: Long) {
        prefs(context).edit().putLong("${KEY_LAST_FRIEND_ONLINE_NOTIF_PREFIX}${uid}_$friendUid", millis).apply()
    }

    fun isReadReceiptsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_READ_RECEIPTS_ENABLED, true)

    fun setReadReceiptsEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_READ_RECEIPTS_ENABLED, enabled).apply()
    }

    fun isVolumeDownPttEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_VOLUME_DOWN_PTT_ENABLED, true)

    fun setVolumeDownPttEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_VOLUME_DOWN_PTT_ENABLED, enabled).apply()
    }

    fun isLockScreenPttEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_LOCK_SCREEN_PTT_ENABLED, true)

    fun setLockScreenPttEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_LOCK_SCREEN_PTT_ENABLED, enabled).apply()
    }

    fun isLockScreenRecentDmEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_LOCK_SCREEN_RECENT_DM_ENABLED, true)

    fun setLockScreenRecentDmEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_LOCK_SCREEN_RECENT_DM_ENABLED, enabled).apply()
    }

    fun isPttLoudspeakerEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_PTT_LOUDSPEAKER_ENABLED, true)

    fun setPttLoudspeakerEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_PTT_LOUDSPEAKER_ENABLED, enabled).apply()
    }

    fun isPttSilentModeEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_PTT_SILENT_MODE_ENABLED, false)

    fun setPttSilentModeEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_PTT_SILENT_MODE_ENABLED, enabled).apply()
    }

    fun isPttBeepSilenced(context: Context): Boolean =
        prefs(context).getBoolean(KEY_PTT_BEEP_SILENCED, false)

    fun setPttBeepSilenced(context: Context, silenced: Boolean) {
        prefs(context).edit().putBoolean(KEY_PTT_BEEP_SILENCED, silenced).apply()
    }

    fun isFloatingPttEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_FLOATING_PTT_ENABLED, true)

    fun setFloatingPttEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_FLOATING_PTT_ENABLED, enabled).apply()
    }

    /**
     * Opt-in preference for showing the compact draggable SYSTEM_ALERT_WINDOW floating PTT bubble
     * over other apps when VOX is in the background during an active PTT session. Defaults to OFF.
     */
    fun isBackgroundFloatingPttBubbleEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_BACKGROUND_FLOATING_PTT_BUBBLE_ENABLED, false)

    fun setBackgroundFloatingPttBubbleEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_BACKGROUND_FLOATING_PTT_BUBBLE_ENABLED, enabled).apply()
    }

    fun isVolumeDownVoiceNoteEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_VOLUME_DOWN_VOICE_NOTE_ENABLED, false)

    fun setVolumeDownVoiceNoteEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_VOLUME_DOWN_VOICE_NOTE_ENABLED, enabled).apply()
    }

    fun getVolVoiceNoteInitializedUid(context: Context): String =
        prefs(context).getString(KEY_VOL_VOICE_NOTE_INITIALIZED_UID, "").orEmpty()

    fun setVolVoiceNoteInitializedUid(context: Context, uid: String?) {
        val editor = prefs(context).edit()
        if (uid.isNullOrBlank()) {
            editor.remove(KEY_VOL_VOICE_NOTE_INITIALIZED_UID)
        } else {
            editor.putString(KEY_VOL_VOICE_NOTE_INITIALIZED_UID, uid)
        }
        editor.apply()
    }

    fun isVolVoiceNoteBannerHidden(context: Context): Boolean =
        prefs(context).getBoolean(KEY_VOL_VOICE_NOTE_BANNER_HIDDEN, false)

    fun setVolVoiceNoteBannerHidden(context: Context, hidden: Boolean) {
        prefs(context).edit().putBoolean(KEY_VOL_VOICE_NOTE_BANNER_HIDDEN, hidden).apply()
    }

    fun hasPromptedOverlayOnFirstOpen(context: Context): Boolean =
        prefs(context).getBoolean(KEY_OVERLAY_FIRST_OPEN_PROMPTED, false)

    fun setPromptedOverlayOnFirstOpen(context: Context, prompted: Boolean) {
        prefs(context).edit().putBoolean(KEY_OVERLAY_FIRST_OPEN_PROMPTED, prompted).apply()
    }

    fun isLockScreenDndEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_LOCK_SCREEN_DND_ENABLED, false)

    fun setLockScreenDndEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_LOCK_SCREEN_DND_ENABLED, enabled).apply()
    }

    fun addDndMissedItem(context: Context, item: DndMissedItem) {
        val current = loadDndMissedItems(context).toMutableList()
        current.removeAll { it.id == item.id }
        current.add(0, item)
        val trimmed = current.take(MAX_DND_MISSED_ITEMS)
        val arr = org.json.JSONArray()
        trimmed.forEach { entry ->
            arr.put(
                org.json.JSONObject().apply {
                    put("id", entry.id)
                    put("threadId", entry.threadId)
                    put("type", entry.type)
                    put("senderId", entry.senderId)
                    put("senderName", entry.senderName)
                    put("threadTitle", entry.threadTitle)
                    put("previewText", entry.previewText)
                    put("timestampMillis", entry.timestampMillis)
                }
            )
        }
        prefs(context).edit().putString(KEY_DND_MISSED_ITEMS_JSON, arr.toString()).apply()
    }

    fun loadDndMissedItems(context: Context): List<DndMissedItem> {
        val raw = prefs(context).getString(KEY_DND_MISSED_ITEMS_JSON, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = org.json.JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    if (id.isBlank()) continue
                    add(
                        DndMissedItem(
                            id = id,
                            threadId = obj.optString("threadId"),
                            type = obj.optString("type", DndMissedItem.TYPE_DM),
                            senderId = obj.optString("senderId"),
                            senderName = obj.optString("senderName"),
                            threadTitle = obj.optString("threadTitle"),
                            previewText = obj.optString("previewText"),
                            timestampMillis = obj.optLong("timestampMillis", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun clearDndMissedItems(context: Context) {
        prefs(context).edit().remove(KEY_DND_MISSED_ITEMS_JSON).apply()
    }

    fun getLockScreenBgPresetId(context: Context): String =
        prefs(context).getString(KEY_LOCK_SCREEN_BG_PRESET, LockScreenBackgroundPreset.MATCH_APP_THEME.id)
            ?: LockScreenBackgroundPreset.MATCH_APP_THEME.id

    fun setLockScreenBgPresetId(context: Context, presetId: String) {
        prefs(context).edit().putString(KEY_LOCK_SCREEN_BG_PRESET, presetId).apply()
    }

    fun getLockScreenBgPhotoBase64(context: Context): String =
        prefs(context).getString(KEY_LOCK_SCREEN_BG_PHOTO_BASE64, "").orEmpty()

    fun setLockScreenBgPhotoBase64(context: Context, base64: String) {
        prefs(context).edit().putString(KEY_LOCK_SCREEN_BG_PHOTO_BASE64, base64).apply()
    }

    fun isLockScreenCustomBgUnlocked(context: Context): Boolean =
        prefs(context).getBoolean(KEY_LOCK_SCREEN_CUSTOM_BG_UNLOCKED, false)

    fun setLockScreenCustomBgUnlocked(context: Context, unlocked: Boolean) {
        prefs(context).edit().putBoolean(KEY_LOCK_SCREEN_CUSTOM_BG_UNLOCKED, unlocked).apply()
    }

    fun getLockScreenLayoutId(context: Context): String =
        prefs(context).getString(KEY_LOCK_SCREEN_LAYOUT_ID, LockScreenLayoutOption.MATCH_APP_LAYOUT.id)
            ?: LockScreenLayoutOption.MATCH_APP_LAYOUT.id

    fun setLockScreenLayoutId(context: Context, layoutId: String) {
        prefs(context).edit().putString(KEY_LOCK_SCREEN_LAYOUT_ID, layoutId).apply()
    }

    fun isLockScreenLayoutsUnlocked(context: Context): Boolean =
        prefs(context).getBoolean(KEY_LOCK_SCREEN_LAYOUTS_UNLOCKED, false)

    fun setLockScreenLayoutsUnlocked(context: Context, unlocked: Boolean) {
        prefs(context).edit().putBoolean(KEY_LOCK_SCREEN_LAYOUTS_UNLOCKED, unlocked).apply()
    }

    fun isKeepCpuAwakeEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_KEEP_CPU_AWAKE_ENABLED, true)

    fun setKeepCpuAwakeEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_KEEP_CPU_AWAKE_ENABLED, enabled).apply()
    }

    fun isPostActivityNotifyEnabled(context: Context): Boolean = true

    fun setPostActivityNotifyEnabled(context: Context, enabled: Boolean) {
        // All users always receive in-app bell notifications.
        prefs(context).edit().putBoolean(KEY_POST_ACTIVITY_NOTIFY_ENABLED, true).apply()
        DirectMessageNotificationHelper.syncPostActivityEnabledState(true)
    }

    fun isSmartwatchDmEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SMARTWATCH_DM_ENABLED, true)

    fun setSmartwatchDmEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_SMARTWATCH_DM_ENABLED, enabled).apply()
    }

    fun getScreenOffAtMillis(context: Context): Long =
        prefs(context).getLong(KEY_PRESENCE_SCREEN_OFF_AT_MS, 0L)

    fun setScreenOffAtMillis(context: Context, millis: Long) {
        prefs(context).edit().putLong(KEY_PRESENCE_SCREEN_OFF_AT_MS, millis.coerceAtLeast(0L)).apply()
    }

    fun getManualAppearanceStatus(context: Context, uid: String): PresenceStatus {
        if (uid.isBlank()) return PresenceStatus.ONLINE
        val raw = prefs(context).getString("$KEY_PRESENCE_MANUAL_STATUS_PREFIX$uid", PresenceStatus.ONLINE.name)
        return PresenceStatus.fromRaw(raw)
    }

    fun setManualAppearanceStatus(context: Context, uid: String, status: PresenceStatus) {
        if (uid.isBlank()) return
        prefs(context).edit().putString("$KEY_PRESENCE_MANUAL_STATUS_PREFIX$uid", status.name).apply()
    }

    fun getManualIdleSinceMillis(context: Context, uid: String): Long =
        if (uid.isBlank()) 0L else prefs(context).getLong("$KEY_PRESENCE_MANUAL_IDLE_SINCE_PREFIX$uid", 0L)

    fun setManualIdleSinceMillis(context: Context, uid: String, millis: Long) {
        if (uid.isBlank()) return
        prefs(context).edit().putLong("$KEY_PRESENCE_MANUAL_IDLE_SINCE_PREFIX$uid", millis.coerceAtLeast(0L)).apply()
    }

    fun isAppClosedByUser(context: Context): Boolean =
        prefs(context).getBoolean(KEY_PRESENCE_APP_CLOSED_BY_USER, false)

    fun setAppClosedByUser(context: Context, closed: Boolean) {
        prefs(context).edit().putBoolean(KEY_PRESENCE_APP_CLOSED_BY_USER, closed).apply()
    }

    fun saveLastRecentDm(context: Context, dm: LockScreenRecentDm) {
        val groupMembersJson = runCatching {
            val arr = org.json.JSONArray()
            dm.groupMembers.take(12).forEach { member ->
                val obj = org.json.JSONObject()
                obj.put("uid", member.userId)
                obj.put("name", member.displayName)
                obj.put("tier", member.staffTier)
                arr.put(obj)
            }
            arr.toString()
        }.getOrDefault("[]")
        prefs(context).edit()
            .putString(KEY_RECENT_DM_THREAD_ID, dm.threadId)
            .putString(KEY_RECENT_DM_SENDER_ID, dm.senderId)
            .putString(KEY_RECENT_DM_SENDER_NAME, dm.senderName)
            .putString(KEY_RECENT_DM_THREAD_TITLE, dm.threadTitle)
            .putString(KEY_RECENT_DM_TEXT, dm.messageText)
            .putLong(KEY_RECENT_DM_TIME, dm.timestampMillis)
            .putBoolean(KEY_RECENT_DM_IS_GROUP, dm.isGroup)
            .putBoolean(KEY_RECENT_DM_VOX_OFFICIAL, dm.voxOfficial)
            .putString(KEY_RECENT_DM_SENDER_TIER, dm.senderTier)
            .putString(KEY_RECENT_DM_PEER_TIER, dm.peerTier)
            .putString(KEY_RECENT_DM_PEER_USER_ID, dm.peerUserId)
            .putInt(KEY_RECENT_DM_PARTICIPANT_COUNT, dm.participantCount)
            .putString(KEY_RECENT_DM_GROUP_MEMBERS_JSON, groupMembersJson)
            .putBoolean(KEY_RECENT_DM_HAS_CUSTOM_GROUP_NAME, dm.hasCustomGroupName)
            .apply()
    }

    fun loadLastRecentDm(context: Context): LockScreenRecentDm? {
        val p = prefs(context)
        val threadId = p.getString(KEY_RECENT_DM_THREAD_ID, "").orEmpty()
        val messageText = p.getString(KEY_RECENT_DM_TEXT, "").orEmpty()
        if (threadId.isBlank() || messageText.isBlank()) return null
        val savedIsGroup = p.getBoolean(KEY_RECENT_DM_IS_GROUP, false)
        val savedCount = p.getInt(KEY_RECENT_DM_PARTICIPANT_COUNT, if (savedIsGroup) 3 else 2)
        val savedSenderTier = p.getString(KEY_RECENT_DM_SENDER_TIER, StaffTier.USER.name).orEmpty()
        val savedPeerTier = p.getString(KEY_RECENT_DM_PEER_TIER, "").orEmpty().ifBlank { savedSenderTier }
        val savedGroupMembers = runCatching {
            val rawJson = p.getString(KEY_RECENT_DM_GROUP_MEMBERS_JSON, "").orEmpty()
            if (rawJson.isBlank()) return@runCatching emptyList<LockScreenGroupMember>()
            val arr = org.json.JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val name = obj.optString("name", "").trim()
                    if (name.isBlank()) continue
                    add(
                        LockScreenGroupMember(
                            userId = obj.optString("uid", "").trim(),
                            displayName = name,
                            staffTier = obj.optString("tier", StaffTier.USER.name).ifBlank { StaffTier.USER.name }
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
        return LockScreenRecentDm(
            threadId = threadId,
            senderId = p.getString(KEY_RECENT_DM_SENDER_ID, "").orEmpty(),
            senderName = p.getString(KEY_RECENT_DM_SENDER_NAME, "Private Message").orEmpty(),
            threadTitle = p.getString(KEY_RECENT_DM_THREAD_TITLE, "").orEmpty(),
            messageText = messageText,
            timestampMillis = p.getLong(KEY_RECENT_DM_TIME, 0L),
            isGroup = savedIsGroup || savedCount > 2,
            voxOfficial = p.getBoolean(KEY_RECENT_DM_VOX_OFFICIAL, false),
            senderTier = savedSenderTier,
            peerUserId = p.getString(KEY_RECENT_DM_PEER_USER_ID, "").orEmpty(),
            participantCount = savedCount,
            peerTier = savedPeerTier,
            groupMembers = savedGroupMembers,
            hasCustomGroupName = p.getBoolean(KEY_RECENT_DM_HAS_CUSTOM_GROUP_NAME, false)
        )
    }

    fun clearLastRecentDm(context: Context) {
        prefs(context).edit()
            .remove(KEY_RECENT_DM_THREAD_ID)
            .remove(KEY_RECENT_DM_SENDER_ID)
            .remove(KEY_RECENT_DM_SENDER_NAME)
            .remove(KEY_RECENT_DM_THREAD_TITLE)
            .remove(KEY_RECENT_DM_TEXT)
            .remove(KEY_RECENT_DM_TIME)
            .remove(KEY_RECENT_DM_IS_GROUP)
            .remove(KEY_RECENT_DM_VOX_OFFICIAL)
            .remove(KEY_RECENT_DM_SENDER_TIER)
            .remove(KEY_RECENT_DM_PEER_TIER)
            .remove(KEY_RECENT_DM_PEER_USER_ID)
            .remove(KEY_RECENT_DM_PARTICIPANT_COUNT)
            .remove(KEY_RECENT_DM_GROUP_MEMBERS_JSON)
            .remove(KEY_RECENT_DM_HAS_CUSTOM_GROUP_NAME)
            .apply()
    }

    fun getLastFriendAlertMillis(context: Context, uid: String, threadId: String): Long =
        prefs(context).getLong("${KEY_LAST_FRIEND_ALERT_PREFIX}${uid}_$threadId", 0L)

    fun setLastFriendAlertMillis(context: Context, uid: String, threadId: String, alertMillis: Long) {
        prefs(context).edit().putLong("${KEY_LAST_FRIEND_ALERT_PREFIX}${uid}_$threadId", alertMillis).apply()
    }

    fun getLastGroupAlertMillis(context: Context, uid: String, threadId: String): Long =
        prefs(context).getLong("${KEY_LAST_GROUP_ALERT_PREFIX}${uid}_$threadId", 0L)

    fun setLastGroupAlertMillis(context: Context, uid: String, threadId: String, alertMillis: Long) {
        prefs(context).edit().putLong("${KEY_LAST_GROUP_ALERT_PREFIX}${uid}_$threadId", alertMillis).apply()
    }

    fun getLastBannerBroadcastMillis(context: Context, uid: String, threadId: String): Long =
        prefs(context).getLong("${KEY_LAST_BANNER_BROADCAST_PREFIX}${uid}_$threadId", 0L)

    fun setLastBannerBroadcastMillis(context: Context, uid: String, threadId: String, broadcastMillis: Long) {
        prefs(context).edit().putLong("${KEY_LAST_BANNER_BROADCAST_PREFIX}${uid}_$threadId", broadcastMillis).apply()
    }

    fun saveLastUrgentBanner(context: Context, alert: UrgentDmBannerAlert) {
        prefs(context).edit()
            .putString(KEY_URGENT_BANNER_THREAD_ID, alert.threadId)
            .putString(KEY_URGENT_BANNER_THREAD_TITLE, alert.threadTitle)
            .putBoolean(KEY_URGENT_BANNER_IS_GROUP, alert.isGroup)
            .putString(KEY_URGENT_BANNER_AUTHOR_ID, alert.authorId)
            .putString(KEY_URGENT_BANNER_AUTHOR_NAME, alert.authorName)
            .putString(KEY_URGENT_BANNER_MESSAGE, alert.message)
            .putString(KEY_URGENT_BANNER_COLOR_HEX, alert.colorHex)
            .putLong(KEY_URGENT_BANNER_CREATED_MS, alert.createdAtMillis)
            .putLong(KEY_URGENT_BANNER_EXPIRES_MS, alert.expiresAtMillis)
            .apply()
    }

    fun loadLastUrgentBanner(context: Context): UrgentDmBannerAlert? {
        val p = prefs(context)
        val threadId = p.getString(KEY_URGENT_BANNER_THREAD_ID, null).orEmpty()
        val message = p.getString(KEY_URGENT_BANNER_MESSAGE, null).orEmpty()
        if (threadId.isBlank() || message.isBlank()) return null
        val expiresMs = p.getLong(KEY_URGENT_BANNER_EXPIRES_MS, 0L)
        if (expiresMs > 0L && System.currentTimeMillis() >= expiresMs) {
            clearLastUrgentBanner(context)
            return null
        }
        return UrgentDmBannerAlert(
            threadId = threadId,
            threadTitle = p.getString(KEY_URGENT_BANNER_THREAD_TITLE, null).orEmpty(),
            isGroup = p.getBoolean(KEY_URGENT_BANNER_IS_GROUP, false),
            authorId = p.getString(KEY_URGENT_BANNER_AUTHOR_ID, null).orEmpty(),
            authorName = p.getString(KEY_URGENT_BANNER_AUTHOR_NAME, null).orEmpty().ifBlank { "Member" },
            message = message,
            colorHex = p.getString(KEY_URGENT_BANNER_COLOR_HEX, null).orEmpty().ifBlank { "#00E5FF" },
            createdAtMillis = p.getLong(KEY_URGENT_BANNER_CREATED_MS, 0L),
            expiresAtMillis = expiresMs
        )
    }

    fun clearLastUrgentBanner(context: Context) {
        prefs(context).edit()
            .remove(KEY_URGENT_BANNER_THREAD_ID)
            .remove(KEY_URGENT_BANNER_THREAD_TITLE)
            .remove(KEY_URGENT_BANNER_IS_GROUP)
            .remove(KEY_URGENT_BANNER_AUTHOR_ID)
            .remove(KEY_URGENT_BANNER_AUTHOR_NAME)
            .remove(KEY_URGENT_BANNER_MESSAGE)
            .remove(KEY_URGENT_BANNER_COLOR_HEX)
            .remove(KEY_URGENT_BANNER_CREATED_MS)
            .remove(KEY_URGENT_BANNER_EXPIRES_MS)
            .apply()
    }

    fun getLastPriorityChirpMillis(context: Context, uid: String, threadId: String): Long =
        prefs(context).getLong("${KEY_LAST_PRIORITY_CHIRP_PREFIX}${uid}_$threadId", 0L)

    fun setLastPriorityChirpMillis(context: Context, uid: String, threadId: String, chirpMillis: Long) {
        prefs(context).edit().putLong("${KEY_LAST_PRIORITY_CHIRP_PREFIX}${uid}_$threadId", chirpMillis).apply()
    }

    fun getLastPttBeepMillis(context: Context, uid: String, threadId: String): Long =
        prefs(context).getLong("${KEY_LAST_PTT_BEEP_PREFIX}${uid}_$threadId", 0L)

    fun setLastPttBeepMillis(context: Context, uid: String, threadId: String, beepMillis: Long) {
        prefs(context).edit().putLong("${KEY_LAST_PTT_BEEP_PREFIX}${uid}_$threadId", beepMillis).apply()
    }

    data class ClearedThreadChirps(
        val alertMs: Long = 0L,
        val groupAlertMs: Long = 0L,
        val beepMs: Long = 0L,
        val priorityChirpMs: Long = 0L
    )

    private fun parseClearedThreadChirps(raw: String?): ClearedThreadChirps {
        if (raw.isNullOrBlank()) return ClearedThreadChirps()
        val parts = raw.split(",")
        return ClearedThreadChirps(
            alertMs = parts.getOrNull(0)?.toLongOrNull() ?: 0L,
            groupAlertMs = parts.getOrNull(1)?.toLongOrNull() ?: 0L,
            beepMs = parts.getOrNull(2)?.toLongOrNull() ?: 0L,
            priorityChirpMs = parts.getOrNull(3)?.toLongOrNull() ?: 0L
        )
    }

    fun getClearedThreadChirps(context: Context, uid: String, threadId: String): ClearedThreadChirps {
        if (uid.isBlank() || threadId.isBlank()) return ClearedThreadChirps()
        val raw = prefs(context).getString("${KEY_CLEARED_CHIRP_WATERMARKS_PREFIX}${uid}_$threadId", null)
        return parseClearedThreadChirps(raw)
    }

    fun setClearedThreadChirps(
        context: Context,
        uid: String,
        threadId: String,
        value: ClearedThreadChirps
    ) {
        if (uid.isBlank() || threadId.isBlank()) return
        val encoded = "${value.alertMs},${value.groupAlertMs},${value.beepMs},${value.priorityChirpMs}"
        prefs(context).edit()
            .putString("${KEY_CLEARED_CHIRP_WATERMARKS_PREFIX}${uid}_$threadId", encoded)
            .apply()
    }

    fun loadAllClearedThreadChirpsForUser(
        context: Context,
        uid: String
    ): Map<String, ClearedThreadChirps> {
        if (uid.isBlank()) return emptyMap()
        val prefix = "${KEY_CLEARED_CHIRP_WATERMARKS_PREFIX}${uid}_"
        val result = mutableMapOf<String, ClearedThreadChirps>()
        prefs(context).all.forEach { (key, value) ->
            if (key.startsWith(prefix) && value is String) {
                val threadId = key.removePrefix(prefix)
                if (threadId.isNotBlank()) {
                    result[threadId] = parseClearedThreadChirps(value)
                }
            }
        }
        return result
    }

    fun getRecentSentPttBeepTimestamps(
        context: Context,
        uid: String,
        threadId: String,
        nowMs: Long = System.currentTimeMillis()
    ): List<Long> {
        val raw = prefs(context)
            .getString("${KEY_SENT_PTT_BEEP_HISTORY_PREFIX}${uid}_$threadId", "")
            .orEmpty()
        if (raw.isBlank()) return emptyList()
        val cutoff = nowMs - PTT_BEEP_WINDOW_MS
        return raw.split(",")
            .mapNotNull { it.trim().toLongOrNull() }
            .filter { it > cutoff && it <= nowMs + 60_000L }
            .sorted()
    }

    fun remainingPttBeepsInWindow(
        context: Context,
        uid: String,
        threadId: String,
        nowMs: Long = System.currentTimeMillis()
    ): Int {
        val recent = getRecentSentPttBeepTimestamps(context, uid, threadId, nowMs)
        return (PTT_BEEP_MAX_PER_WINDOW - recent.size).coerceAtLeast(0)
    }

    fun pttBeepCooldownRemainingSeconds(
        context: Context,
        uid: String,
        threadId: String,
        nowMs: Long = System.currentTimeMillis()
    ): Int {
        val recent = getRecentSentPttBeepTimestamps(context, uid, threadId, nowMs)
        if (recent.size < PTT_BEEP_MAX_PER_WINDOW) return 0
        val oldestActive = recent[recent.size - PTT_BEEP_MAX_PER_WINDOW]
        val remainingMs = (oldestActive + PTT_BEEP_WINDOW_MS) - nowMs
        return if (remainingMs <= 0L) 0 else ((remainingMs + 999L) / 1000L).toInt()
    }

    fun recordSentPttBeep(
        context: Context,
        uid: String,
        threadId: String,
        nowMs: Long = System.currentTimeMillis()
    ): Int {
        val recent = getRecentSentPttBeepTimestamps(context, uid, threadId, nowMs)
        val updated = (recent + nowMs).takeLast(PTT_BEEP_MAX_PER_WINDOW)
        prefs(context).edit()
            .putString("${KEY_SENT_PTT_BEEP_HISTORY_PREFIX}${uid}_$threadId", updated.joinToString(","))
            .apply()
        return (PTT_BEEP_MAX_PER_WINDOW - updated.size).coerceAtLeast(0)
    }

    fun getLastAlertSentAtMillis(context: Context, uid: String): Long =
        prefs(context).getLong("${KEY_LAST_SENT_ALERT_PREFIX}$uid", 0L)

    fun recordAlertSentNow(context: Context, uid: String, nowMs: Long = System.currentTimeMillis()) {
        prefs(context).edit().putLong("${KEY_LAST_SENT_ALERT_PREFIX}$uid", nowMs).apply()
    }

    fun remainingAlertCooldownSeconds(context: Context, uid: String, nowMs: Long = System.currentTimeMillis()): Int {
        val lastSent = getLastAlertSentAtMillis(context, uid)
        if (lastSent <= 0L) return 0
        val remainingMs = (lastSent + FRIEND_ALERT_COOLDOWN_MS) - nowMs
        return if (remainingMs <= 0L) 0 else ((remainingMs + 999L) / 1000L).toInt()
    }

    fun isBaselineSeeded(context: Context, uid: String): Boolean =
        prefs(context).getBoolean("${KEY_SEEDED_PREFIX}$uid", false)

    fun markBaselineSeeded(context: Context, uid: String) {
        prefs(context).edit().putBoolean("${KEY_SEEDED_PREFIX}$uid", true).apply()
    }

    /**
     * Records and returns the timestamp when [uid] first signed in on this app install.
     * Used to suppress historical pre-reinstall notifications, broadcasts, and alerts that
     * the user was already alerted about prior to uninstalling/reinstalling.
     */
    fun getOrInitInstallBaselineMillis(
        context: Context,
        uid: String,
        nowMs: Long = System.currentTimeMillis()
    ): Long {
        if (uid.isBlank()) return nowMs
        val key = "${KEY_INSTALL_BASELINE_MS_PREFIX}$uid"
        val existing = prefs(context).getLong(key, 0L)
        if (existing > 0L) return existing
        prefs(context).edit().putLong(key, nowMs).apply()
        return nowMs
    }

    fun hasSeededOrNotifiedInvite(context: Context, uid: String, inviteId: String): Boolean {
        if (uid.isBlank() || inviteId.isBlank()) return true
        val existing = prefs(context).getStringSet("${KEY_SEEDED_INVITE_IDS_PREFIX}$uid", emptySet()).orEmpty()
        return inviteId in existing
    }

    fun markInviteNotified(context: Context, uid: String, inviteId: String) {
        if (uid.isBlank() || inviteId.isBlank()) return
        val existing = prefs(context).getStringSet("${KEY_SEEDED_INVITE_IDS_PREFIX}$uid", emptySet()).orEmpty()
        val trimmed = (existing + inviteId).toList().takeLast(200).toSet()
        prefs(context).edit().putStringSet("${KEY_SEEDED_INVITE_IDS_PREFIX}$uid", trimmed).apply()
    }

    fun getDismissedBroadcastIds(context: Context, uid: String): Set<String> {
        if (uid.isBlank()) return emptySet()
        return prefs(context)
            .getStringSet("${KEY_DISMISSED_BROADCASTS_PREFIX}$uid", emptySet())
            ?.toSet()
            ?: emptySet()
    }

    fun markBroadcastDismissed(context: Context, uid: String, broadcastId: String) {
        if (uid.isBlank() || broadcastId.isBlank()) return
        val updated = getDismissedBroadcastIds(context, uid) + broadcastId
        prefs(context).edit()
            .putStringSet("${KEY_DISMISSED_BROADCASTS_PREFIX}$uid", updated)
            .apply()
    }

    fun getDismissedNonUrgentAlertKeys(context: Context, uid: String): Set<String> {
        if (uid.isBlank()) return emptySet()
        return prefs(context)
            .getStringSet("${KEY_DISMISSED_NON_URGENT_ALERTS_PREFIX}$uid", emptySet())
            ?.toSet()
            ?: emptySet()
    }

    fun markNonUrgentAlertDismissed(context: Context, uid: String, alertKey: String) {
        if (uid.isBlank() || alertKey.isBlank()) return
        val updated = getDismissedNonUrgentAlertKeys(context, uid) + alertKey
        prefs(context).edit()
            .putStringSet("${KEY_DISMISSED_NON_URGENT_ALERTS_PREFIX}$uid", updated)
            .apply()
    }

    fun hasNotifiedOwnerProtectionAlert(context: Context, uid: String, alertId: String): Boolean {
        if (uid.isBlank() || alertId.isBlank()) return true
        val notified = prefs(context).getStringSet("${KEY_NOTIFIED_OWNER_PROTECTION_PREFIX}$uid", emptySet()).orEmpty()
        return alertId in notified
    }

    fun markOwnerProtectionAlertNotified(context: Context, uid: String, alertId: String) {
        if (uid.isBlank() || alertId.isBlank()) return
        val existing = prefs(context).getStringSet("${KEY_NOTIFIED_OWNER_PROTECTION_PREFIX}$uid", emptySet()).orEmpty()
        val trimmed = (existing + alertId).toList().takeLast(60).toSet()
        prefs(context).edit()
            .putStringSet("${KEY_NOTIFIED_OWNER_PROTECTION_PREFIX}$uid", trimmed)
            .apply()
    }

    fun getSeenBellNotificationIds(context: Context, uid: String): Set<String> {
        if (uid.isBlank()) return emptySet()
        return prefs(context)
            .getStringSet("${KEY_SEEN_BELL_NOTIF_IDS_PREFIX}$uid", emptySet())
            ?.toSet()
            ?: emptySet()
    }

    fun hasSeenBellNotification(context: Context, uid: String, notifId: String): Boolean {
        if (uid.isBlank() || notifId.isBlank()) return false
        return notifId in getSeenBellNotificationIds(context, uid)
    }

    fun markBellNotificationsSeen(context: Context, uid: String, notifIds: Collection<String>) {
        if (uid.isBlank() || notifIds.isEmpty()) return
        val cleanIds = notifIds.map { it.trim() }.filter { it.isNotBlank() }
        if (cleanIds.isEmpty()) return
        val existing = getSeenBellNotificationIds(context, uid)
        val updated = (existing + cleanIds).toList().takeLast(2000).toSet()
        prefs(context).edit()
            .putStringSet("${KEY_SEEN_BELL_NOTIF_IDS_PREFIX}$uid", updated)
            .apply()
    }

    fun getAlwaysPttThreadIds(context: Context, uid: String): Set<String> {
        val cleanUid = uid.trim()
        if (cleanUid.isBlank()) return emptySet()
        return prefs(context)
            .getStringSet("${KEY_ALWAYS_PTT_THREAD_IDS_PREFIX}$cleanUid", emptySet())
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?.toSet()
            ?: emptySet()
    }

    fun setAlwaysPttThreadIds(context: Context, uid: String, threadIds: Set<String>) {
        val cleanUid = uid.trim()
        if (cleanUid.isBlank()) return
        val clean = threadIds.map { it.trim() }.filter { it.isNotBlank() }.toSet()
        prefs(context).edit()
            .putStringSet("${KEY_ALWAYS_PTT_THREAD_IDS_PREFIX}$cleanUid", clean)
            .apply()
    }

    fun getGroupAlwaysPttEnabledThreadIds(context: Context, uid: String): Set<String> {
        val cleanUid = uid.trim()
        if (cleanUid.isBlank()) return emptySet()
        return prefs(context)
            .getStringSet("${KEY_GROUP_ALWAYS_PTT_ENABLED_IDS_PREFIX}$cleanUid", emptySet())
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?.toSet()
            ?: emptySet()
    }

    fun setGroupAlwaysPttEnabledThreadIds(context: Context, uid: String, threadIds: Set<String>) {
        val cleanUid = uid.trim()
        if (cleanUid.isBlank()) return
        val clean = threadIds.map { it.trim() }.filter { it.isNotBlank() }.toSet()
        prefs(context).edit()
            .putStringSet("${KEY_GROUP_ALWAYS_PTT_ENABLED_IDS_PREFIX}$cleanUid", clean)
            .apply()
    }

    fun setGroupAlwaysPttEnabledForThread(context: Context, uid: String, threadId: String, enabled: Boolean) {
        val cleanUid = uid.trim()
        val cleanTid = threadId.trim()
        if (cleanUid.isBlank() || cleanTid.isBlank()) return
        val current = getGroupAlwaysPttEnabledThreadIds(context, cleanUid)
        val updated = if (enabled) current + cleanTid else current - cleanTid
        setGroupAlwaysPttEnabledThreadIds(context, cleanUid, updated)
    }

    fun getGroupAlwaysPttSelfDisabledThreadIds(context: Context, uid: String): Set<String> {
        val cleanUid = uid.trim()
        if (cleanUid.isBlank()) return emptySet()
        return prefs(context)
            .getStringSet("${KEY_GROUP_ALWAYS_PTT_SELF_DISABLED_IDS_PREFIX}$cleanUid", emptySet())
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?.toSet()
            ?: emptySet()
    }

    fun setGroupAlwaysPttSelfDisabledThreadIds(context: Context, uid: String, threadIds: Set<String>) {
        val cleanUid = uid.trim()
        if (cleanUid.isBlank()) return
        val clean = threadIds.map { it.trim() }.filter { it.isNotBlank() }.toSet()
        prefs(context).edit()
            .putStringSet("${KEY_GROUP_ALWAYS_PTT_SELF_DISABLED_IDS_PREFIX}$cleanUid", clean)
            .apply()
    }

    fun setGroupAlwaysPttSelfDisabledForThread(context: Context, uid: String, threadId: String, disabled: Boolean) {
        val cleanUid = uid.trim()
        val cleanTid = threadId.trim()
        if (cleanUid.isBlank() || cleanTid.isBlank()) return
        val current = getGroupAlwaysPttSelfDisabledThreadIds(context, cleanUid)
        val updated = if (disabled) current + cleanTid else current - cleanTid
        setGroupAlwaysPttSelfDisabledThreadIds(context, cleanUid, updated)
    }

    fun isGroupAlwaysPttEnabledLocal(context: Context, uid: String, threadId: String): Boolean {
        val cleanTid = threadId.trim()
        if (cleanTid.isBlank() || uid.isBlank()) return false
        return cleanTid in getGroupAlwaysPttEnabledThreadIds(context, uid)
    }

    fun isGroupAlwaysPttSelfDisabledLocal(context: Context, uid: String, threadId: String): Boolean {
        val cleanTid = threadId.trim()
        if (cleanTid.isBlank() || uid.isBlank()) return false
        return cleanTid in getGroupAlwaysPttSelfDisabledThreadIds(context, uid)
    }

    /**
     * Effective Group DM Always PTT state from local synced prefs:
     * `groupAlwaysPttEnabled && !memberSelfDisabledAlwaysPtt`.
     */
    fun isEffectiveGroupAlwaysPttLocal(context: Context, uid: String, threadId: String): Boolean {
        val cleanTid = threadId.trim()
        if (cleanTid.isBlank() || uid.isBlank()) return false
        return isGroupAlwaysPttEnabledLocal(context, uid, cleanTid) &&
            !isGroupAlwaysPttSelfDisabledLocal(context, uid, cleanTid)
    }

    fun getBellNotificationHistory(context: Context, uid: String): List<PostActivityNotificationEvent> {
        if (uid.isBlank()) return emptyList()
        val raw = prefs(context).getString("${KEY_BELL_NOTIF_HISTORY_PREFIX}$uid", "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = org.json.JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id", "").trim()
                    if (id.isBlank()) continue
                    add(
                        PostActivityNotificationEvent(
                            id = id,
                            postId = obj.optString("postId", ""),
                            actorId = obj.optString("actorId", ""),
                            actorName = obj.optString("actorName", ""),
                            title = obj.optString("title", ""),
                            body = obj.optString("body", ""),
                            badgeEmoji = obj.optString("badgeEmoji", "🔔"),
                            isPicture = obj.optBoolean("isPicture", false),
                            isStory = obj.optBoolean("isStory", false),
                            isComment = obj.optBoolean("isComment", false),
                            timestampMillis = obj.optLong("timestampMillis", 0L),
                            targetThreadId = obj.optString("targetThreadId", ""),
                            targetRoomId = obj.optString("targetRoomId", ""),
                            isFollower = obj.optBoolean("isFollower", false)
                        )
                    )
                }
            }.sortedByDescending { it.timestampMillis }.take(MAX_BELL_NOTIF_HISTORY)
        }.getOrDefault(emptyList())
    }

    fun saveBellNotificationHistory(
        context: Context,
        uid: String,
        items: List<PostActivityNotificationEvent>
    ) {
        if (uid.isBlank()) return
        runCatching {
            val trimmed = items
                .distinctBy { it.id }
                .sortedByDescending { it.timestampMillis }
                .take(MAX_BELL_NOTIF_HISTORY)
            val arr = org.json.JSONArray()
            trimmed.forEach { item ->
                arr.put(
                    org.json.JSONObject().apply {
                        put("id", item.id)
                        put("postId", item.postId)
                        put("actorId", item.actorId)
                        put("actorName", item.actorName)
                        put("title", item.title)
                        put("body", item.body)
                        put("badgeEmoji", item.badgeEmoji)
                        put("isPicture", item.isPicture)
                        put("isStory", item.isStory)
                        put("isComment", item.isComment)
                        put("timestampMillis", item.timestampMillis)
                        put("targetThreadId", item.targetThreadId)
                        put("targetRoomId", item.targetRoomId)
                        put("isFollower", item.isFollower)
                    }
                )
            }
            prefs(context).edit()
                .putString("${KEY_BELL_NOTIF_HISTORY_PREFIX}$uid", arr.toString())
                .apply()
        }.onFailure { err ->
            Log.w("DmNotifPrefs", "Failed saving bell notification history", err)
        }
    }

    fun clearBellNotificationHistory(context: Context, uid: String) {
        if (uid.isBlank()) return
        prefs(context).edit()
            .remove("${KEY_BELL_NOTIF_HISTORY_PREFIX}$uid")
            .apply()
    }

    fun hasCompletedBellBackfill(context: Context, uid: String): Boolean {
        val cleanUid = uid.trim()
        if (cleanUid.isBlank()) return false
        return prefs(context).getBoolean("${KEY_BELL_BACKFILL_DONE_PREFIX}$cleanUid", false)
    }

    fun markBellBackfillCompleted(context: Context, uid: String) {
        val cleanUid = uid.trim()
        if (cleanUid.isBlank()) return
        prefs(context).edit()
            .putBoolean("${KEY_BELL_BACKFILL_DONE_PREFIX}$cleanUid", true)
            .apply()
    }

    fun getLastNotifiedKey(context: Context, uid: String, threadId: String): String =
        prefs(context).getString("${KEY_LAST_NOTIFIED_PREFIX}${uid}_$threadId", "").orEmpty()

    fun setLastNotifiedKey(context: Context, uid: String, threadId: String, key: String) {
        prefs(context).edit().putString("${KEY_LAST_NOTIFIED_PREFIX}${uid}_$threadId", key).apply()
    }

    fun clearLastNotifiedForThread(context: Context, uid: String, threadId: String) {
        if (uid.isBlank() || threadId.isBlank()) return
        prefs(context).edit()
            .remove("${KEY_LAST_NOTIFIED_PREFIX}${uid}_$threadId")
            .remove("${KEY_DISMISSED_POPUP_PREFIX}${uid}_$threadId")
            .remove("${KEY_DISMISSED_POPUP_PREFIX}set_${uid}_$threadId")
            .apply()
    }

    fun isPopupMessageDismissed(context: Context, uid: String, threadId: String, key: String): Boolean {
        if (uid.isBlank() || threadId.isBlank() || key.isBlank()) return false
        val prefKey = "${KEY_DISMISSED_POPUP_PREFIX}${uid}_$threadId"
        val setKey = "${KEY_DISMISSED_POPUP_PREFIX}set_${uid}_$threadId"
        val p = prefs(context)
        if (p.getString(prefKey, "").orEmpty() == key) return true
        return p.getStringSet(setKey, emptySet()).orEmpty().contains(key)
    }

    fun markPopupMessageDismissed(context: Context, uid: String, threadId: String, key: String) {
        if (uid.isBlank() || threadId.isBlank() || key.isBlank()) return
        val prefKey = "${KEY_DISMISSED_POPUP_PREFIX}${uid}_$threadId"
        val setKey = "${KEY_DISMISSED_POPUP_PREFIX}set_${uid}_$threadId"
        val p = prefs(context)
        val existing = p.getStringSet(setKey, emptySet()).orEmpty()
        val updated = (existing + key).toList().takeLast(25).toSet()
        p.edit()
            .putString(prefKey, key)
            .putStringSet(setKey, updated)
            .putString("${KEY_LAST_NOTIFIED_PREFIX}${uid}_$threadId", key)
            .apply()
    }

    fun buildMessageKey(thread: DirectThread): String {
        // Use sender + last message content + sender's latest message day instead of thread.updatedAt
        // so unrelated metadata updates (PTT toggles, read receipts, pins, reactions) never re-trigger
        // a popup alert for an unread message the user already saw.
        val senderDay = thread.lastMessageDayByUserId[thread.lastMessageSenderId].orEmpty()
        return "${thread.lastMessageSenderId}|${thread.lastMessageText.hashCode()}|$senderDay"
    }
}

object DirectMessageNotificationHelper {
    const val CHANNEL_ID = "voxstage_private_messages"
    const val CHANNEL_ID_STANDARD = "voxstage_private_messages_standard"
    const val CHANNEL_ID_FRIEND_ALERT = "voxstage_friend_attention_alerts"
    const val CHANNEL_ID_GROUP_URGENT_ALERT = "voxstage_group_urgent_alerts"
    const val CHANNEL_ID_URGENT_GROUP_ALERTS = "vox_urgent_group_alerts"
    const val CHANNEL_ID_URGENT_BANNER = "voxstage_urgent_dm_banners"
    const val CHANNEL_ID_FRIEND_ONLINE = "voxstage_friend_online_alerts"
    const val CHANNEL_ID_POST_ACTIVITY = "voxstage_post_activity_alerts"
    const val CHANNEL_ID_FRIEND_ADD = "voxstage_friend_adds"
    const val CHANNEL_ID_CALLS = "voxstage_calls"
    const val CHANNEL_ID_INCOMING_VOICE_CALL = "voxstage_incoming_voice_calls_v2"
    const val CHANNEL_ID_INVITES = "voxstage_invites"
    const val EXTRA_DM_THREAD_ID = "extra_dm_thread_id"
    const val EXTRA_ACCEPT_VOICE_CALL_THREAD_ID = "extra_accept_voice_call_thread_id"
    const val EXTRA_ACCEPT_LIVE_PTT_INVITE_THREAD_ID = "extra_accept_live_ptt_invite_thread_id"
    const val EXTRA_LIVE_PTT_INVITE_ID = "extra_live_ptt_invite_id"
    const val EXTRA_OPEN_USER_PROFILE_ID = "extra_open_user_profile_id"
    const val EXTRA_OPEN_ROOM_ID = "extra_open_room_id"
    const val EXTRA_QUICK_REPLY_THREAD_ID = "extra_quick_reply_thread_id"
    const val EXTRA_QUICK_REPLY_SENDER_NAME = "extra_quick_reply_sender_name"
    const val ACTION_DISMISS_DM = "com.example.notifications.ACTION_DISMISS_DM"
    const val ACTION_REJECT_INCOMING_VOICE_CALL = "com.example.notifications.ACTION_REJECT_INCOMING_VOICE_CALL"
    const val ACTION_REJECT_LIVE_PTT_INVITE = "com.example.notifications.ACTION_REJECT_LIVE_PTT_INVITE"
    const val ACTION_ACCEPT_PTT_INVITE_V2 = "com.example.notifications.ACTION_ACCEPT_PTT_INVITE_V2"
    const val ACTION_REJECT_PTT_INVITE_V2 = "com.example.notifications.ACTION_REJECT_PTT_INVITE_V2"
    const val KEY_QUICK_REPLY_TEXT = "key_voxstage_quick_reply_text"
    private const val GROUP_KEY_DM = "com.aistudio.voxstage.PRIVATE_MESSAGES"
    private const val NOTIFICATION_ID_BASE = 41_000
    private const val FRIEND_ALERT_NOTIFICATION_ID_BASE = 46_000
    private const val GROUP_ALERT_NOTIFICATION_ID_BASE = 48_000
    private const val URGENT_BANNER_NOTIFICATION_ID_BASE = 49_200
    private const val FRIEND_ONLINE_NOTIFICATION_ID_BASE = 49_800
    private const val POST_ACTIVITY_NOTIFICATION_ID_BASE = 50_400
    private const val FRIEND_ADD_NOTIFICATION_ID_BASE = 51_800
    private const val VOICE_CALL_NOTIFICATION_ID_BASE = 52_400
    private const val VIDEO_CALL_NOTIFICATION_ID_BASE = 53_000
    private const val LIVE_PTT_NOTIFICATION_ID_BASE = 53_600
    private const val INVITE_NOTIFICATION_ID_BASE = 54_200
    private const val LIVE_PTT_INVITE_NOTIFICATION_ID_BASE = 54_800
    private const val LIVE_PTT_INVITE_OUTCOME_NOTIF_BASE = 55_400
    private const val QUICK_REPLY_REQ_BASE = 51_000
    private const val DISMISS_REQ_BASE = 56_000
    private const val VOICE_CALL_ACCEPT_REQ_BASE = 57_000
    private const val VOICE_CALL_REJECT_REQ_BASE = 58_000
    private const val LIVE_PTT_INVITE_ACCEPT_REQ_BASE = 59_000
    private const val LIVE_PTT_INVITE_REJECT_REQ_BASE = 60_000
    private const val LIVE_PTT_INVITE_VOICE_NOTE_REQ_BASE = 61_000
    private const val ALERT_FRESHNESS_WINDOW_MS = 3 * 60 * 1000L
    private const val GROUP_ALERT_FRESHNESS_WINDOW_MS = 20 * 60 * 1000L
    private const val HISTORICAL_REINSTALL_GRACE_MS = 60_000L

    private val ALERT_VIBRATION_PATTERN = longArrayOf(0L, 420L, 180L, 420L, 180L, 620L)
    private val URGENT_GROUP_ALERT_VIBRATION_PATTERN = longArrayOf(0L, 400L, 200L, 400L, 200L, 600L)
    private val BEEP_VIBRATION_PATTERN = longArrayOf(0L, 240L, 110L, 300L)

    private val _friendAlertEvents = MutableSharedFlow<DirectThread>(extraBufferCapacity = 8)
    val friendAlertEvents: SharedFlow<DirectThread> = _friendAlertEvents.asSharedFlow()

    private val _groupUrgentAlertEvents = MutableSharedFlow<DirectThread>(extraBufferCapacity = 8)
    val groupUrgentAlertEvents: SharedFlow<DirectThread> = _groupUrgentAlertEvents.asSharedFlow()

    private val _urgentBannerAlertEvents = MutableSharedFlow<UrgentDmBannerAlert>(extraBufferCapacity = 8)
    val urgentBannerAlertEvents: SharedFlow<UrgentDmBannerAlert> = _urgentBannerAlertEvents.asSharedFlow()

    private val _friendOnlineEvents = MutableSharedFlow<Pair<String, String>>(extraBufferCapacity = 8)
    val friendOnlineEvents: SharedFlow<Pair<String, String>> = _friendOnlineEvents.asSharedFlow()

    private val _postActivityEvents = MutableSharedFlow<PostActivityNotificationEvent>(extraBufferCapacity = 16)
    val postActivityEvents: SharedFlow<PostActivityNotificationEvent> = _postActivityEvents.asSharedFlow()

    private val _newFollowerEvents = MutableSharedFlow<PostActivityNotificationEvent>(extraBufferCapacity = 8)
    val newFollowerEvents: SharedFlow<PostActivityNotificationEvent> = _newFollowerEvents.asSharedFlow()

    private val _incomingInviteEvents = MutableSharedFlow<IncomingInvitePopupEvent>(extraBufferCapacity = 8)
    val incomingInviteEvents: SharedFlow<IncomingInvitePopupEvent> = _incomingInviteEvents.asSharedFlow()

    private val _volVttIncomingDmBannerEvents = MutableSharedFlow<VolVttIncomingDmBannerEvent>(extraBufferCapacity = 8)
    val volVttIncomingDmBannerEvents: SharedFlow<VolVttIncomingDmBannerEvent> = _volVttIncomingDmBannerEvents.asSharedFlow()

    private val _livePttInviteOutcomeEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val livePttInviteOutcomeEvents: SharedFlow<String> = _livePttInviteOutcomeEvents.asSharedFlow()

    private val lastShownVolVttBannerKeyByThread = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val notifiedFriendAddKeys = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private val notifiedVoiceCallIdByThreadId = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val notifiedLivePttInviteIdByThreadId = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val notifiedPttInviteDocIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private val notifiedInviteKeys = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    fun clearVolVttBannerDedupeForThread(context: Context, uid: String, threadId: String) {
        if (threadId.isBlank()) return
        lastShownVolVttBannerKeyByThread.remove(threadId)
        if (uid.isNotBlank()) {
            DirectMessageNotificationPrefs.setLastNotifiedKey(context, uid, threadId, "")
        }
    }

    private val _recentPostActivities = MutableStateFlow<List<PostActivityNotificationEvent>>(emptyList())
    val recentPostActivities: StateFlow<List<PostActivityNotificationEvent>> = _recentPostActivities.asStateFlow()

    private val _seenBellNotificationIds = MutableStateFlow<Set<String>>(emptySet())
    val seenBellNotificationIds: StateFlow<Set<String>> = _seenBellNotificationIds.asStateFlow()

    private val _unreadPostActivityCount = MutableStateFlow(0)
    val unreadPostActivityCount: StateFlow<Int> = _unreadPostActivityCount.asStateFlow()

    private val _postActivityEnabled = MutableStateFlow(true)
    val postActivityEnabled: StateFlow<Boolean> = _postActivityEnabled.asStateFlow()

    @Volatile
    private var loadedBellUserId: String = ""

    private val _clearedChirpsByThreadId =
        MutableStateFlow<Map<String, DirectMessageNotificationPrefs.ClearedThreadChirps>>(emptyMap())
    val clearedChirpsByThreadId: StateFlow<Map<String, DirectMessageNotificationPrefs.ClearedThreadChirps>> =
        _clearedChirpsByThreadId.asStateFlow()

    @Volatile
    private var loadedClearedChirpsUserId: String = ""

    fun loadClearedChirpsForUser(context: Context, userId: String) {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) {
            loadedClearedChirpsUserId = ""
            _clearedChirpsByThreadId.value = emptyMap()
            return
        }
        val persisted = DirectMessageNotificationPrefs.loadAllClearedThreadChirpsForUser(context, cleanUid)
        val merged = if (loadedClearedChirpsUserId == cleanUid) {
            val combined = persisted.toMutableMap()
            _clearedChirpsByThreadId.value.forEach { (tid, cur) ->
                val prev = combined[tid] ?: DirectMessageNotificationPrefs.ClearedThreadChirps()
                combined[tid] = DirectMessageNotificationPrefs.ClearedThreadChirps(
                    alertMs = maxOf(prev.alertMs, cur.alertMs),
                    groupAlertMs = maxOf(prev.groupAlertMs, cur.groupAlertMs),
                    beepMs = maxOf(prev.beepMs, cur.beepMs),
                    priorityChirpMs = maxOf(prev.priorityChirpMs, cur.priorityChirpMs)
                )
            }
            combined
        } else {
            persisted
        }
        loadedClearedChirpsUserId = cleanUid
        _clearedChirpsByThreadId.value = merged
    }

    fun clearChirpForThread(
        context: Context,
        userId: String,
        thread: DirectThread
    ) {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank() || thread.id.isBlank()) return
        if (loadedClearedChirpsUserId != cleanUid) {
            loadClearedChirpsForUser(context, cleanUid)
        }
        val existing = _clearedChirpsByThreadId.value[thread.id]
            ?: DirectMessageNotificationPrefs.getClearedThreadChirps(context, cleanUid, thread.id)
        val updated = DirectMessageNotificationPrefs.ClearedThreadChirps(
            alertMs = maxOf(existing.alertMs, thread.lastAlertAtMillis),
            groupAlertMs = maxOf(existing.groupAlertMs, thread.lastGroupAlertAtMillis),
            beepMs = maxOf(existing.beepMs, thread.lastBeepAtMillis),
            priorityChirpMs = maxOf(existing.priorityChirpMs, thread.lastPriorityChirpAtMillis)
        )
        if (updated != existing) {
            DirectMessageNotificationPrefs.setClearedThreadChirps(context, cleanUid, thread.id, updated)
            _clearedChirpsByThreadId.value = _clearedChirpsByThreadId.value + (thread.id to updated)
        }
        cancelThreadNotification(context, thread.id)
    }

    fun isPriorityChirpClearedLocally(
        clearedMap: Map<String, DirectMessageNotificationPrefs.ClearedThreadChirps>,
        thread: DirectThread
    ): Boolean {
        if (thread.lastPriorityChirpAtMillis <= 0L) return false
        val cleared = clearedMap[thread.id] ?: return false
        return cleared.priorityChirpMs >= thread.lastPriorityChirpAtMillis
    }

    fun hasUnacknowledgedFreshChirp(
        clearedMap: Map<String, DirectMessageNotificationPrefs.ClearedThreadChirps>,
        thread: DirectThread,
        currentUserId: String,
        nowMillis: Long,
        windowMs: Long
    ): Boolean {
        val cleared = clearedMap[thread.id] ?: DirectMessageNotificationPrefs.ClearedThreadChirps()
        val hasFreshAlert = thread.lastAlertAtMillis > 0L &&
            thread.lastAlertSenderId != currentUserId &&
            thread.lastAlertAtMillis > cleared.alertMs &&
            (nowMillis - thread.lastAlertAtMillis) in 0L..windowMs
        val hasFreshBeep = thread.lastBeepAtMillis > 0L &&
            thread.lastBeepSenderId != currentUserId &&
            thread.lastBeepAtMillis > cleared.beepMs &&
            (nowMillis - thread.lastBeepAtMillis) in 0L..windowMs
        val hasFreshGroupAlert = thread.lastGroupAlertAtMillis > 0L &&
            thread.lastGroupAlertSenderId != currentUserId &&
            thread.lastGroupAlertAtMillis > cleared.groupAlertMs &&
            (nowMillis - thread.lastGroupAlertAtMillis) in 0L..windowMs
        return hasFreshAlert || hasFreshBeep || hasFreshGroupAlert
    }

    fun syncPostActivityEnabledState(enabled: Boolean) {
        _postActivityEnabled.value = true
    }

    fun loadPostActivityEnabledState(context: Context): Boolean {
        _postActivityEnabled.value = true
        return true
    }

    fun loadBellNotificationsForUser(context: Context, userId: String) {
        runCatching {
            val cleanUid = userId.trim()
            if (cleanUid.isBlank()) {
                clearInMemoryBellState()
                return
            }
            val persisted = DirectMessageNotificationPrefs.getBellNotificationHistory(context, cleanUid)
            val seenAll = DirectMessageNotificationPrefs.getSeenBellNotificationIds(context, cleanUid)
            val merged = if (loadedBellUserId == cleanUid) {
                (persisted + _recentPostActivities.value)
                    .distinctBy { it.id }
                    .sortedByDescending { it.timestampMillis }
                    .take(500)
            } else {
                persisted
            }
            loadedBellUserId = cleanUid
            _recentPostActivities.value = merged
            _seenBellNotificationIds.value = seenAll
            _unreadPostActivityCount.value = merged.count { it.id !in seenAll }.coerceAtMost(99)
        }.onFailure { err ->
            Log.w(TAG, "Failed loading bell notifications for user", err)
        }
    }

    fun clearInMemoryBellState() {
        loadedBellUserId = ""
        _recentPostActivities.value = emptyList()
        _seenBellNotificationIds.value = emptySet()
        _unreadPostActivityCount.value = 0
        BellNotificationSync.clearSessionState()
        BellNotificationFirestoreStore.stopUnseenListener()
    }

    /**
     * Synchronizes the bell badge count from Firestore's `whereEqualTo("seen", false)`
     * unseen-only listener without re-alerting or counting notifications already marked seen.
     */
    fun syncFirestoreUnseenBadge(userId: String, unseenIds: Set<String>) {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return
        if (loadedBellUserId.isNotBlank() && loadedBellUserId != cleanUid) return
        val seenLocal = _seenBellNotificationIds.value
        val activeUnseen = unseenIds.filter { id -> id.isNotBlank() && id !in seenLocal }
        _unreadPostActivityCount.value = activeUnseen.size.coerceAtMost(99)
    }

    /**
     * Merges a batch of notifications (such as a Firestore historical backfill) into persistent
     * bell history while atomically marking [silentSeenIds] as seen first so historical items
     * always appear in the bell without triggering new-notification alerts or inflating the badge.
     */
    fun recordBellNotificationsBatch(
        context: Context,
        currentUserId: String,
        events: List<PostActivityNotificationEvent>,
        silentSeenIds: Set<String> = emptySet()
    ) {
        runCatching {
            val cleanUid = currentUserId.trim()
            if (cleanUid.isBlank()) return
            if (loadedBellUserId != cleanUid) {
                loadBellNotificationsForUser(context, cleanUid)
            }
            val cleanSilentIds = silentSeenIds.map { it.trim() }.filter { it.isNotBlank() }.toSet()
            if (cleanSilentIds.isNotEmpty()) {
                DirectMessageNotificationPrefs.markBellNotificationsSeen(context, cleanUid, cleanSilentIds)
            }
            val seenAll = DirectMessageNotificationPrefs.getSeenBellNotificationIds(context, cleanUid) + cleanSilentIds
            val merged = mergeBellNotifications(
                existing = _recentPostActivities.value,
                incoming = events,
                maxHistory = 500
            )
            // Update seen IDs BEFORE publishing merged history so any open bell sheet does not
            // misclassify silently backfilled historical items as brand-new alerts.
            _seenBellNotificationIds.value = seenAll
            _recentPostActivities.value = merged
            DirectMessageNotificationPrefs.saveBellNotificationHistory(context, cleanUid, merged)
            _unreadPostActivityCount.value = merged.count { it.id !in seenAll }.coerceAtMost(99)
        }.onFailure { err ->
            Log.w(TAG, "Failed recording batch bell notifications", err)
        }
    }

    fun recordBellNotification(
        context: Context,
        currentUserId: String,
        event: PostActivityNotificationEvent,
        emitForegroundEvent: Boolean = false
    ) {
        runCatching {
            val cleanUid = currentUserId.trim()
            val normalizedId = normalizeBellNotificationDocId(event.id)
            if (cleanUid.isBlank() || normalizedId.isBlank()) return
            val normalizedEvent = if (normalizedId == event.id) event else event.copy(id = normalizedId)
            if (loadedBellUserId != cleanUid) {
                loadBellNotificationsForUser(context, cleanUid)
            }
            val existing = _recentPostActivities.value
            val seenAll = DirectMessageNotificationPrefs.getSeenBellNotificationIds(context, cleanUid)
            _seenBellNotificationIds.value = seenAll
            val isAlreadySeen = normalizedId in seenAll
            if (existing.any { it.id == normalizedId }) {
                _unreadPostActivityCount.value = existing.count { it.id !in seenAll }.coerceAtMost(99)
                BellNotificationFirestoreStore.persistNotificationAsync(
                    context = context,
                    userId = cleanUid,
                    event = normalizedEvent,
                    seen = isAlreadySeen
                )
                return
            }
            val isBrandNew = !isAlreadySeen
            val updated = mergeBellNotifications(
                existing = existing,
                incoming = listOf(normalizedEvent),
                maxHistory = 500
            )
            _recentPostActivities.value = updated
            DirectMessageNotificationPrefs.saveBellNotificationHistory(context, cleanUid, updated)
            _unreadPostActivityCount.value = updated.count { it.id !in seenAll }.coerceAtMost(99)
            BellNotificationFirestoreStore.persistNotificationAsync(
                context = context,
                userId = cleanUid,
                event = normalizedEvent,
                seen = !isBrandNew
            )
            if (isBrandNew && emitForegroundEvent && VoxStageNotificationState.isAppInForeground) {
                _postActivityEvents.tryEmit(normalizedEvent)
            }
        }.onFailure { err ->
            Log.w(TAG, "Failed recording bell notification", err)
        }
    }

    fun markPostActivitiesRead() {
        _unreadPostActivityCount.value = 0
    }

    fun markBellNotificationsSeen(
        context: Context,
        userId: String,
        ids: Collection<String>
    ) {
        runCatching {
            val cleanUid = userId.trim()
            val cleanIds = ids.map { it.trim() }.filter { it.isNotBlank() }.toSet()
            if (cleanUid.isNotBlank() && cleanIds.isNotEmpty()) {
                DirectMessageNotificationPrefs.markBellNotificationsSeen(context, cleanUid, cleanIds)
            }
            val seenAll = if (cleanUid.isNotBlank()) {
                DirectMessageNotificationPrefs.getSeenBellNotificationIds(context, cleanUid) + cleanIds
            } else {
                _seenBellNotificationIds.value + cleanIds
            }
            _seenBellNotificationIds.value = seenAll
            // Keep all notifications in _recentPostActivities so the user can always view history,
            // while clearing the "new" alert badge for everything already seen.
            _unreadPostActivityCount.value = _recentPostActivities.value
                .count { it.id !in seenAll }
                .coerceAtMost(99)
        }.onFailure { err ->
            Log.w(TAG, "Failed marking bell notifications seen", err)
        }
    }

    fun dismissSeenBellNotifications(
        context: Context,
        userId: String,
        ids: Collection<String>
    ) {
        // Seen notifications remain visible in bell history; only their new-alert status is cleared.
        markBellNotificationsSeen(context, userId, ids)
    }

    fun pruneSeenBellNotifications(context: Context, userId: String) {
        loadBellNotificationsForUser(context, userId)
    }

    fun clearPostActivities(context: Context? = null, userId: String = "") {
        val cleanUid = userId.trim()
        if (context != null && cleanUid.isNotBlank()) {
            val currentIds = _recentPostActivities.value.map { it.id }
            if (currentIds.isNotEmpty()) {
                DirectMessageNotificationPrefs.markBellNotificationsSeen(context, cleanUid, currentIds)
            }
            DirectMessageNotificationPrefs.clearBellNotificationHistory(context, cleanUid)
            _seenBellNotificationIds.value = DirectMessageNotificationPrefs.getSeenBellNotificationIds(context, cleanUid)
        } else {
            _seenBellNotificationIds.value = emptySet()
            loadedBellUserId = ""
        }
        _recentPostActivities.value = emptyList()
        _unreadPostActivityCount.value = 0
    }

    private val _recentDmForLockScreen = MutableStateFlow<LockScreenRecentDm?>(null)
    val recentDmForLockScreen: StateFlow<LockScreenRecentDm?> = _recentDmForLockScreen.asStateFlow()
    private val _activeUrgentBannerForLockScreen = MutableStateFlow<UrgentDmBannerAlert?>(null)
    val activeUrgentBannerForLockScreen: StateFlow<UrgentDmBannerAlert?> = _activeUrgentBannerForLockScreen.asStateFlow()
    private val lastSeenMessageByThreadId = java.util.concurrent.ConcurrentHashMap<String, Pair<String, Long>>()

    private val _dndMissedSummaryToShow = MutableStateFlow<List<DndMissedItem>>(emptyList())
    val dndMissedSummaryToShow: StateFlow<List<DndMissedItem>> = _dndMissedSummaryToShow.asStateFlow()

    fun recordDndMissedItem(context: Context, item: DndMissedItem) {
        DirectMessageNotificationPrefs.addDndMissedItem(context.applicationContext, item)
    }

    fun onDndDisabledNotifyMissed(context: Context) {
        val appContext = context.applicationContext
        val missed = DirectMessageNotificationPrefs.loadDndMissedItems(appContext)
        if (missed.isEmpty()) return
        _dndMissedSummaryToShow.value = missed

        if (isAppOpenAndUnlocked(appContext)) return
        if (!hasNotificationPermission(appContext)) return
        ensureChannel(appContext)

        val dmCount = missed.count { it.type == DndMissedItem.TYPE_DM }
        val voiceCount = missed.count { it.type == DndMissedItem.TYPE_VOICE_CALL }
        val videoCount = missed.count { it.type == DndMissedItem.TYPE_VIDEO_CALL }
        val summaryText = buildList {
            if (dmCount > 0) add("$dmCount ${if (dmCount == 1) "message" else "messages"}")
            if (voiceCount > 0) add("$voiceCount voice ${if (voiceCount == 1) "call" else "calls"}")
            if (videoCount > 0) add("$videoCount video ${if (videoCount == 1) "call" else "calls"}")
        }.joinToString(" · ").ifBlank { "${missed.size} missed updates" }

        val tapIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            50_998,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val inboxStyle = NotificationCompat.InboxStyle()
            .setBigContentTitle("Missed While on Do Not Disturb")
            .setSummaryText(summaryText)
        missed.take(5).forEach { entry ->
            val who = entry.senderName.ifBlank { entry.threadTitle.ifBlank { "Member" } }
            inboxStyle.addLine("$who: ${entry.previewText.take(80)}")
        }

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_message)
            .setColor(0xFF0088FF.toInt())
            .setContentTitle("Missed While on Do Not Disturb")
            .setContentText(summaryText)
            .setStyle(inboxStyle)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(appContext).notify(50_998, notification)
        } catch (sec: SecurityException) {
            Log.w(TAG, "Missing POST_NOTIFICATIONS permission for post-DND missed summary", sec)
        }
    }

    fun dismissDndMissedSummary(context: Context) {
        val appContext = context.applicationContext
        _dndMissedSummaryToShow.value = emptyList()
        DirectMessageNotificationPrefs.clearDndMissedItems(appContext)
        runCatching { NotificationManagerCompat.from(appContext).cancel(50_998) }
    }

    fun showPttSessionEndedNotification(
        context: Context,
        threadId: String,
        title: String,
        body: String
    ) {
        val appContext = context.applicationContext
        if (isAppOpenAndUnlocked(appContext)) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        ensureChannel(appContext)
        val tapIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (threadId.isNotBlank()) {
                putExtra("open_dm_thread_id", threadId)
            }
        }
        val notifId = 51_400 + (threadId.hashCode() and 0x3FF)
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            notifId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID_STANDARD)
            .setSmallIcon(R.drawable.ic_stat_message)
            .setColor(0xFF0088FF.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        try {
            NotificationManagerCompat.from(appContext).notify(notifId, notification)
        } catch (sec: SecurityException) {
            Log.w(TAG, "Missing POST_NOTIFICATIONS permission for PTT session ended notice", sec)
        }
    }

    fun ensureRecentDmLoaded(context: Context) {
        runCatching {
            if (_recentDmForLockScreen.value == null) {
                val loaded = DirectMessageNotificationPrefs.loadLastRecentDm(context)
                _recentDmForLockScreen.value = loaded
                if (loaded != null && loaded.threadId.isNotBlank()) {
                    val sig = "${loaded.senderId}|${loaded.messageText.take(300)}"
                    lastSeenMessageByThreadId.putIfAbsent(loaded.threadId, sig to loaded.timestampMillis)
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "ensureRecentDmLoaded failed safely", err)
        }
    }

    fun updateRecentDmFromThread(
        context: Context,
        thread: DirectThread,
        currentUserId: String,
        resolvedDisplayName: String? = null,
        resolvedTier: StaffTier? = null
    ) {
        if (thread.id.isBlank()) return
        val actualSenderId = thread.effectiveLastSenderId()
        if (actualSenderId.isBlank() || actualSenderId == currentUserId) return
        if (thread.hasAnyBlock() || thread.isUserKicked(currentUserId)) return
        val messageText = thread.lastMessageText.trim()
        if (messageText.isBlank()) return

        val rawTs = thread.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
        val trimmedText = messageText.take(300)
        val msgSignature = "$actualSenderId|$trimmedText"
        val current = _recentDmForLockScreen.value ?: DirectMessageNotificationPrefs.loadLastRecentDm(context)
        val prevSeen = lastSeenMessageByThreadId[thread.id]
        val isSameMessageContent = (prevSeen != null && prevSeen.first == msgSignature) ||
            (current != null && current.threadId == thread.id &&
                current.senderId == actualSenderId &&
                current.messageText == trimmedText)

        // If this thread's last message content has not changed, this snapshot update is only
        // metadata (e.g., read receipt, PTT toggle, typing, call state). Do not bump timestamp
        // or steal the recent DM slot from another newer thread.
        val stableTs = when {
            isSameMessageContent && prevSeen != null && prevSeen.second > 0L -> prevSeen.second
            isSameMessageContent && current != null && current.threadId == thread.id && current.timestampMillis > 0L ->
                current.timestampMillis
            else -> rawTs
        }
        if (isSameMessageContent) {
            if (current != null && current.threadId != thread.id) {
                return
            }
        } else {
            lastSeenMessageByThreadId[thread.id] = msgSignature to stableTs
            if (current != null && stableTs < current.timestampMillis && current.threadId != thread.id) {
                return
            }
        }

        val isGroupThread = thread.isGroupConversation()
        val isGiftReceived = thread.isGiftReceivedThread()
        val rawSenderName = when {
            thread.voxOfficial -> "VOX"
            !resolvedDisplayName.isNullOrBlank() -> resolvedDisplayName.trim()
            else -> thread.resolveLastSenderName(currentUserId)
        }
        val senderName = if (!thread.voxOfficial && actualSenderId.isNotBlank()) {
            FriendCustomizationPrefs.resolveDisplayName(context, actualSenderId, rawSenderName)
        } else {
            rawSenderName
        }
        val effectiveTier = when {
            thread.voxOfficial -> StaffTier.USER
            resolvedTier != null -> resolvedTier
            !isGroupThread -> LiveDisplayNameRegistry.resolveTier(actualSenderId, thread.otherTier(currentUserId))
            else -> LiveDisplayNameRegistry.resolveTier(actualSenderId, StaffTier.USER)
        }
        val peerUid = when {
            thread.voxOfficial -> ""
            isGroupThread -> actualSenderId
            else -> thread.otherUserId(currentUserId)
        }
        val effectivePeerTier = when {
            thread.voxOfficial || isGroupThread -> StaffTier.USER
            resolvedTier != null && peerUid == actualSenderId -> resolvedTier
            else -> LiveDisplayNameRegistry.resolveTier(peerUid, thread.otherTier(currentUserId))
        }
        val oneOnOneTitle = if (!thread.voxOfficial && !isGroupThread) {
            val basePeer = when {
                !resolvedDisplayName.isNullOrBlank() && peerUid == actualSenderId -> resolvedDisplayName.trim()
                else -> thread.otherName(currentUserId).ifBlank { rawSenderName }
            }
            if (peerUid.isNotBlank()) {
                FriendCustomizationPrefs.resolveDisplayName(context, peerUid, basePeer)
            } else {
                basePeer
            }
        } else {
            ""
        }
        val participantCount = thread.participantIds.size.coerceAtLeast(if (isGroupThread) 3 else 2)
        val dm = LockScreenRecentDm(
            threadId = thread.id,
            senderId = actualSenderId,
            senderName = senderName,
            threadTitle = when {
                isGiftReceived -> DirectThread.GIFT_RECEIVED_TITLE
                thread.voxOfficial -> "VOX"
                isGroupThread -> thread.lockScreenGroupTitle(currentUserId) { pid, name ->
                    FriendCustomizationPrefs.resolveDisplayName(context, pid, name)
                }
                else -> oneOnOneTitle.ifBlank { senderName }
            },
            messageText = trimmedText,
            timestampMillis = stableTs,
            isGroup = isGroupThread,
            voxOfficial = thread.voxOfficial,
            senderTier = effectiveTier.name,
            peerUserId = peerUid,
            participantCount = participantCount,
            peerTier = effectivePeerTier.name,
            groupMembers = if (isGroupThread) {
                thread.buildLockScreenGroupMembers(context, currentUserId)
            } else {
                emptyList()
            },
            hasCustomGroupName = isGroupThread && thread.hasCustomGroupTitle(currentUserId)
        )
        if (dm == current) return
        _recentDmForLockScreen.value = dm
        DirectMessageNotificationPrefs.saveLastRecentDm(context, dm)
    }

    fun updateRecentDmWithSentMessage(
        context: Context,
        dm: LockScreenRecentDm
    ) {
        if (dm.threadId.isBlank() || dm.messageText.isBlank()) return
        val sig = "${dm.senderId}|${dm.messageText.take(300)}"
        lastSeenMessageByThreadId[dm.threadId] = sig to dm.timestampMillis
        _recentDmForLockScreen.value = dm
        DirectMessageNotificationPrefs.saveLastRecentDm(context, dm)
    }

    fun clearRecentDm(context: Context) {
        _recentDmForLockScreen.value = null
        DirectMessageNotificationPrefs.clearLastRecentDm(context)
    }

    fun loadActiveUrgentBannerForLockScreen(context: Context): UrgentDmBannerAlert? {
        val current = _activeUrgentBannerForLockScreen.value
        if (current != null && !current.isExpired()) return current
        val loaded = DirectMessageNotificationPrefs.loadLastUrgentBanner(context)
        _activeUrgentBannerForLockScreen.value = loaded
        return loaded
    }

    fun dismissActiveUrgentBannerForLockScreen(context: Context, threadId: String? = null) {
        val current = _activeUrgentBannerForLockScreen.value
        if (threadId == null || current == null || current.threadId == threadId) {
            _activeUrgentBannerForLockScreen.value = null
            DirectMessageNotificationPrefs.clearLastUrgentBanner(context)
        }
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val popupChannel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notif_channel_dm_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.notif_channel_dm_desc)
                    enableVibration(true)
                    setShowBadge(true)
                }
                manager.createNotificationChannel(popupChannel)
            }
            if (manager.getNotificationChannel(CHANNEL_ID_STANDARD) == null) {
                val standardChannel = NotificationChannel(
                    CHANNEL_ID_STANDARD,
                    context.getString(R.string.notif_channel_dm_standard_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.notif_channel_dm_standard_desc)
                    enableVibration(false)
                    setShowBadge(true)
                }
                manager.createNotificationChannel(standardChannel)
            }
            if (manager.getNotificationChannel(CHANNEL_ID_FRIEND_ALERT) == null) {
                val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                val audioAttrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val pttChannel = NotificationChannel(
                    CHANNEL_ID_FRIEND_ALERT,
                    "PTT Notifications",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Live Push-to-Talk sessions, PTT beeps, and priority PTT chirps."
                    enableVibration(true)
                    vibrationPattern = ALERT_VIBRATION_PATTERN
                    setSound(ringtoneUri, audioAttrs)
                    setShowBadge(true)
                }
                manager.createNotificationChannel(pttChannel)
            }
            if (manager.getNotificationChannel(CHANNEL_ID_FRIEND_ADD) == null) {
                val friendAddChannel = NotificationChannel(
                    CHANNEL_ID_FRIEND_ADD,
                    "Friend Adds",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Notifies you when someone sends or accepts a friend request."
                    enableVibration(true)
                    setShowBadge(true)
                }
                manager.createNotificationChannel(friendAddChannel)
            }
            if (manager.getNotificationChannel(CHANNEL_ID_CALLS) == null) {
                val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                val audioAttrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val callsChannel = NotificationChannel(
                    CHANNEL_ID_CALLS,
                    "Voice & Video Calls",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Incoming phone calls and live video calls."
                    enableVibration(true)
                    vibrationPattern = ALERT_VIBRATION_PATTERN
                    setSound(ringtoneUri, audioAttrs)
                    setShowBadge(true)
                }
                manager.createNotificationChannel(callsChannel)
            }
            if (manager.getNotificationChannel(CHANNEL_ID_INCOMING_VOICE_CALL) == null) {
                val incomingCallChannel = NotificationChannel(
                    CHANNEL_ID_INCOMING_VOICE_CALL,
                    "Incoming Voice Calls",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Wakes your screen and displays Accept / Reject controls for incoming VOX voice calls."
                    enableVibration(true)
                    vibrationPattern = ALERT_VIBRATION_PATTERN
                    setSound(null, null)
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                    setBypassDnd(true)
                    setShowBadge(true)
                }
                manager.createNotificationChannel(incomingCallChannel)
            }
            if (manager.getNotificationChannel(CHANNEL_ID_INVITES) == null) {
                val invitesChannel = NotificationChannel(
                    CHANNEL_ID_INVITES,
                    "DM & Room Invites",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Alerts you when you receive a DM invite or chat room invite while VOX is in the background."
                    enableVibration(true)
                    setShowBadge(true)
                }
                manager.createNotificationChannel(invitesChannel)
            }
            if (manager.getNotificationChannel(CHANNEL_ID_URGENT_BANNER) == null) {
                val alertSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                val audioAttrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val urgentBannerChannel = NotificationChannel(
                    CHANNEL_ID_URGENT_BANNER,
                    "Urgent DM Broadcast Banners",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "High-priority phone and lockscreen alerts when someone broadcasts an urgent DM banner."
                    enableVibration(true)
                    vibrationPattern = ALERT_VIBRATION_PATTERN
                    setSound(alertSoundUri, audioAttrs)
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                    setShowBadge(true)
                }
                manager.createNotificationChannel(urgentBannerChannel)
            }
            if (manager.getNotificationChannel(CHANNEL_ID_URGENT_GROUP_ALERTS) == null) {
                val urgentAlertSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                val urgentAudioAttrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val urgentGroupChannel = NotificationChannel(
                    CHANNEL_ID_URGENT_GROUP_ALERTS,
                    context.getString(R.string.notif_channel_group_urgent_alert_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.notif_channel_group_urgent_alert_desc)
                    enableVibration(true)
                    vibrationPattern = URGENT_GROUP_ALERT_VIBRATION_PATTERN
                    enableLights(true)
                    lightColor = android.graphics.Color.RED
                    lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                    setSound(urgentAlertSoundUri, urgentAudioAttrs)
                    setShowBadge(true)
                }
                manager.createNotificationChannel(urgentGroupChannel)
            }
            // Clean up legacy OS channels outside the phone notification allowlist
            runCatching { manager.deleteNotificationChannel(CHANNEL_ID_POST_ACTIVITY) }
            runCatching { manager.deleteNotificationChannel(CHANNEL_ID_FRIEND_ONLINE) }
            runCatching { manager.deleteNotificationChannel(CHANNEL_ID_GROUP_URGENT_ALERT) }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun notificationIdForThread(threadId: String): Int =
        NOTIFICATION_ID_BASE + (threadId.hashCode() and 0x0FFF)

    fun alertNotificationIdForThread(threadId: String): Int =
        FRIEND_ALERT_NOTIFICATION_ID_BASE + (threadId.hashCode() and 0x0FFF)

    fun groupAlertNotificationIdForThread(threadId: String): Int =
        GROUP_ALERT_NOTIFICATION_ID_BASE + (threadId.hashCode() and 0x0FFF)

    fun urgentBannerNotificationIdForThread(threadId: String): Int =
        URGENT_BANNER_NOTIFICATION_ID_BASE + (threadId.hashCode() and 0x0FFF)

    private data class NotifiedDmEntry(
        val senderId: String,
        val senderName: String,
        val text: String,
        val timestampMillis: Long
    )

    private val recentNotifiedMessagesByThread =
        java.util.concurrent.ConcurrentHashMap<String, MutableList<NotifiedDmEntry>>()

    private val SMARTWATCH_QUICK_REPLIES: Array<CharSequence> = arrayOf(
        "On my way",
        "Call you soon",
        "Got it 👍",
        "Busy right now",
        "Sounds good!"
    )

    fun voiceCallNotificationIdForThread(threadId: String): Int =
        VOICE_CALL_NOTIFICATION_ID_BASE + (threadId.hashCode() and 0x0FFF)

    fun videoCallNotificationIdForThread(threadId: String): Int =
        VIDEO_CALL_NOTIFICATION_ID_BASE + (threadId.hashCode() and 0x0FFF)

    fun livePttNotificationIdForThread(threadId: String): Int =
        LIVE_PTT_NOTIFICATION_ID_BASE + (threadId.hashCode() and 0x0FFF)

    fun livePttInviteNotificationIdForThread(threadId: String): Int =
        LIVE_PTT_INVITE_NOTIFICATION_ID_BASE + (threadId.hashCode() and 0x0FFF)

    fun livePttInviteOutcomeNotificationIdForThread(threadId: String): Int =
        LIVE_PTT_INVITE_OUTCOME_NOTIF_BASE + (threadId.hashCode() and 0x0FFF)

    fun priorityChirpNotificationIdForThread(threadId: String): Int =
        8400 + (threadId.hashCode() and 0x0FFF)

    fun beepNotificationIdForThread(threadId: String): Int =
        8600 + (threadId.hashCode() and 0x0FFF)

    fun inviteNotificationId(inviteId: String): Int =
        INVITE_NOTIFICATION_ID_BASE + (inviteId.hashCode() and 0x0FFF)

    private fun isAppOpenAndUnlocked(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isDeviceLockedOrScreenOff = pm?.isInteractive == false || km?.isKeyguardLocked == true
        val isOnVoxLockScreen = VoxStageNotificationState.isLockScreenOpen ||
            LivePttSessionManager.isLockScreenOpen.value
        return !isDeviceLockedOrScreenOff &&
            !isOnVoxLockScreen &&
            (VoxStageNotificationState.isMainActivityForeground || VoxStageNotificationState.isAppInForeground)
    }

    fun cancelIncomingVoiceCall(context: Context, threadId: String) {
        if (threadId.isBlank()) return
        val wasNotified = notifiedVoiceCallIdByThreadId.remove(threadId) != null
        try {
            NotificationManagerCompat.from(context).cancel(voiceCallNotificationIdForThread(threadId))
        } catch (_: SecurityException) {
            // Ignored
        }
        if (wasNotified && notifiedVoiceCallIdByThreadId.isEmpty()) {
            runCatching { com.example.media.CallRingtoneEngine.stopIncomingRing() }
        }
        runCatching { com.example.media.IncomingVoiceCallActivity.dismissIfShowingForThread(threadId) }
    }

    fun cancelIncomingVideoCall(context: Context, threadId: String) {
        if (threadId.isBlank()) return
        try {
            NotificationManagerCompat.from(context).cancel(videoCallNotificationIdForThread(threadId))
        } catch (_: SecurityException) {
            // Ignored
        }
    }

    fun cancelIncomingLivePtt(context: Context, threadId: String) {
        if (threadId.isBlank()) return
        try {
            NotificationManagerCompat.from(context).cancel(livePttNotificationIdForThread(threadId))
        } catch (_: SecurityException) {
            // Ignored
        }
    }

    fun cancelIncomingLivePttInvite(context: Context, threadId: String) {
        if (threadId.isBlank()) return
        notifiedLivePttInviteIdByThreadId.remove(threadId)
        try {
            NotificationManagerCompat.from(context).cancel(livePttInviteNotificationIdForThread(threadId))
        } catch (_: SecurityException) {
            // Ignored
        }
    }

    fun cancelInviteNotification(context: Context, inviteId: String) {
        if (inviteId.isBlank()) return
        try {
            NotificationManagerCompat.from(context).cancel(inviteNotificationId(inviteId))
        } catch (_: SecurityException) {
            // Ignored
        }
    }

    fun cancelThreadNotification(context: Context, threadId: String) {
        if (threadId.isBlank()) return
        recentNotifiedMessagesByThread.remove(threadId)
        runCatching {
            val uid = Firebase.auth.currentUser?.uid.orEmpty()
            if (uid.isNotBlank()) {
                DirectMessageNotificationPrefs.clearLastNotifiedForThread(context, uid, threadId)
                val unseenBellIdsForThread = _recentPostActivities.value
                    .filter { it.targetThreadId == threadId && it.id !in _seenBellNotificationIds.value }
                    .map { it.id }
                if (unseenBellIdsForThread.isNotEmpty()) {
                    markBellNotificationsSeen(context, uid, unseenBellIdsForThread)
                }
            }
        }
        try {
            NotificationManagerCompat.from(context).cancel(notificationIdForThread(threadId))
            NotificationManagerCompat.from(context).cancel(alertNotificationIdForThread(threadId))
            NotificationManagerCompat.from(context).cancel(groupAlertNotificationIdForThread(threadId))
            NotificationManagerCompat.from(context).cancel(urgentBannerNotificationIdForThread(threadId))
            NotificationManagerCompat.from(context).cancel(priorityChirpNotificationIdForThread(threadId))
            NotificationManagerCompat.from(context).cancel(beepNotificationIdForThread(threadId))
            NotificationManagerCompat.from(context).cancel(voiceCallNotificationIdForThread(threadId))
            NotificationManagerCompat.from(context).cancel(videoCallNotificationIdForThread(threadId))
            NotificationManagerCompat.from(context).cancel(livePttNotificationIdForThread(threadId))
            NotificationManagerCompat.from(context).cancel(livePttInviteNotificationIdForThread(threadId))
        } catch (_: SecurityException) {
            // Ignored if permission was revoked
        }
        dismissActiveUrgentBannerForLockScreen(context, threadId)
        UrgentDmBannerPopupOverlayManager.dismiss()
    }

    fun cancelAllNotifications(context: Context) {
        recentNotifiedMessagesByThread.clear()
        notifiedFriendAddKeys.clear()
        notifiedVoiceCallIdByThreadId.clear()
        notifiedInviteKeys.clear()
        try {
            NotificationManagerCompat.from(context).cancelAll()
        } catch (_: SecurityException) {
            // Ignored
        }
    }

    /**
     * Triggers an unmistakable phone ring + vibration alert when an accepted friend sends an
     * Attention Alert in a private message. Respects the user's opt-in preference.
     */
    fun notifyFriendAttentionAlertIfNew(
        context: Context,
        thread: DirectThread,
        currentUserId: String
    ) {
        if (thread.id.isBlank() || thread.isGroup) return
        if (thread.lastAlertAtMillis <= 0L) return
        if (thread.lastAlertSenderId.isBlank() || thread.lastAlertSenderId == currentUserId) return
        if (thread.hasAnyBlock() || thread.isUserKicked(currentUserId)) return

        val lastSeenAlert = DirectMessageNotificationPrefs.getLastFriendAlertMillis(
            context = context,
            uid = currentUserId,
            threadId = thread.id
        )
        if (thread.lastAlertAtMillis <= lastSeenAlert) return

        // Record immediately so we never ring twice for the same alert
        DirectMessageNotificationPrefs.setLastFriendAlertMillis(
            context = context,
            uid = currentUserId,
            threadId = thread.id,
            alertMillis = thread.lastAlertAtMillis
        )

        if (!DirectMessageNotificationPrefs.isFriendAttentionAlertsEnabled(context)) return

        val ageMs = System.currentTimeMillis() - thread.lastAlertAtMillis
        if (ageMs > ALERT_FRESHNESS_WINDOW_MS) return

        val senderName = FriendCustomizationPrefs.resolveDisplayName(
            context = context,
            friendUserId = thread.lastAlertSenderId,
            fallbackName = thread.otherName(currentUserId).ifBlank { "Friend" }
        )
        recordBellNotification(
            context = context,
            currentUserId = currentUserId,
            event = PostActivityNotificationEvent(
                id = "friend_alert_${thread.id}_${thread.lastAlertAtMillis}",
                postId = "",
                actorId = thread.lastAlertSenderId,
                actorName = senderName,
                title = "$senderName sent you an Attention Alert",
                body = "Tap to open your direct chat with $senderName",
                badgeEmoji = "🔔",
                isPicture = false,
                timestampMillis = thread.lastAlertAtMillis,
                targetThreadId = thread.id
            )
        )

        // Emit in-app pulsing dialog when the app is open (no OS phone notification —
        // OS notifications are strictly limited to friend adds, DMs, phone calls, video calls, and PTT).
        if (VoxStageNotificationState.isAppInForeground) {
            vibrateAttentionPattern(context)
            playShortRingSound(context)
            _friendAlertEvents.tryEmit(thread)
        }
    }

    /**
     * Triggers an in-app Urgent Group Alert dialog when the app is open.
     * Does NOT post an OS phone notification (strictly limited to friend adds, DMs, calls, video calls, and PTT).
     */
    fun notifyGroupUrgentAlertIfNew(
        context: Context,
        thread: DirectThread,
        currentUserId: String
    ) {
        if (thread.id.isBlank() || !thread.isGroup) return
        if (thread.lastGroupAlertAtMillis <= 0L) return
        if (thread.lastGroupAlertSenderId.isBlank() || thread.lastGroupAlertSenderId == currentUserId) return
        if (thread.isBannedInGroup(currentUserId) || thread.isBouncedInGroup(currentUserId) || thread.isUserKicked(currentUserId)) return

        val lastSeenAlert = DirectMessageNotificationPrefs.getLastGroupAlertMillis(
            context = context,
            uid = currentUserId,
            threadId = thread.id
        )
        if (thread.lastGroupAlertAtMillis <= lastSeenAlert) return

        // Record immediately so we never fire twice for the same urgent group alert
        DirectMessageNotificationPrefs.setLastGroupAlertMillis(
            context = context,
            uid = currentUserId,
            threadId = thread.id,
            alertMillis = thread.lastGroupAlertAtMillis
        )
        // Also mark the matching lastMessageText key so standard DM popup doesn't double-notify
        if (thread.lastMessageSenderId == thread.lastGroupAlertSenderId) {
            DirectMessageNotificationPrefs.setLastNotifiedKey(
                context = context,
                uid = currentUserId,
                threadId = thread.id,
                key = DirectMessageNotificationPrefs.buildMessageKey(thread)
            )
        }

        val ageMs = System.currentTimeMillis() - thread.lastGroupAlertAtMillis
        if (ageMs > GROUP_ALERT_FRESHNESS_WINDOW_MS) return

        val groupTitle = thread.displayTitle(currentUserId).ifBlank { "Group Chat" }
        val senderName = thread.lastGroupAlertSenderName.ifBlank {
            thread.participantNamesById[thread.lastGroupAlertSenderId].orEmpty().ifBlank { "Group Admin" }
        }
        val alertBody = thread.lastGroupAlertMessage.trim().ifBlank {
            "$senderName sent an urgent group alert — tap to open"
        }
        recordBellNotification(
            context = context,
            currentUserId = currentUserId,
            event = PostActivityNotificationEvent(
                id = "group_alert_${thread.id}_${thread.lastGroupAlertAtMillis}",
                postId = "",
                actorId = thread.lastGroupAlertSenderId,
                actorName = senderName,
                title = "Urgent Alert in $groupTitle",
                body = "$senderName: $alertBody",
                badgeEmoji = "🚨",
                isPicture = false,
                timestampMillis = thread.lastGroupAlertAtMillis,
                targetThreadId = thread.id
            )
        )

        val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isPhoneLocked = keyguardManager?.isKeyguardLocked == true
        val isViewingSameDm = VoxStageNotificationState.isAppInForeground &&
            VoxStageNotificationState.activeDmThreadId == thread.id &&
            !isPhoneLocked

        // Post high-priority heads-up notification on dedicated "vox_urgent_group_alerts" channel
        if (hasNotificationPermission(context) && !isViewingSameDm) {
            ensureChannel(context)
            val tapIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_DM_THREAD_ID, thread.id)
            }
            val notifId = groupAlertNotificationIdForThread(thread.id)
            val pendingIntent = PendingIntent.getActivity(
                context,
                notifId,
                tapIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val urgentSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val notifTitle = "🚨 Urgent Alert · $groupTitle"
            val notifContent = "$senderName: $alertBody"
            val notification = NotificationCompat.Builder(context, CHANNEL_ID_URGENT_GROUP_ALERTS)
                .setSmallIcon(R.drawable.ic_stat_message)
                .setColor(0xFFFF3B30.toInt())
                .setContentTitle(notifTitle)
                .setContentText(notifContent)
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .setBigContentTitle(notifTitle)
                        .bigText(notifContent)
                )
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setVibrate(URGENT_GROUP_ALERT_VIBRATION_PATTERN)
                .setLights(android.graphics.Color.RED, 600, 400)
                .setSound(urgentSoundUri)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()
            try {
                NotificationManagerCompat.from(context).notify(notifId, notification)
            } catch (_: SecurityException) {
                // Ignored if POST_NOTIFICATIONS permission was revoked
            }
        }

        // Emit in-app urgent alert dialog + distinct multi-pulse vibration when app is open
        if (VoxStageNotificationState.isAppInForeground) {
            vibrateUrgentGroupAlertPattern(context)
            playShortRingSound(context)
            _groupUrgentAlertEvents.tryEmit(thread)
        }
    }

    /**
     * Broadcasts a multi-channel urgent alert to DM recipient(s) whenever someone posts or updates
     * an Urgent Broadcast Banner in a 1-on-1 or Group DM:
     * 1. High-priority OS phone notification (heads-up + public lockscreen visibility)
     * 2. VOX Lockscreen urgent banner card state (persisted across lockscreen opens)
     * 3. In-app popup alert dialog (when VOX is foreground) OR non-focus-stealing system popup alert (when backgrounded & unlocked)
     */
    fun notifyUrgentBannerBroadcastIfNew(
        context: Context,
        thread: DirectThread,
        currentUserId: String
    ) {
        if (thread.id.isBlank() || thread.voxOfficial) return
        if (!thread.hasActiveBanner()) {
            dismissActiveUrgentBannerForLockScreen(context, thread.id)
            return
        }
        if (thread.bannerAuthorId.isBlank() || thread.bannerAuthorId == currentUserId) return
        if (thread.hasAnyBlock() || thread.isUserKicked(currentUserId)) return
        if (thread.isGroup && (thread.groupDisabled || thread.isBannedInGroup(currentUserId) || thread.isBouncedInGroup(currentUserId))) {
            return
        }

        val bannerTs = thread.bannerEffectiveCreatedAtMillis()
        if (bannerTs <= 0L) return

        val lastSeenBannerMs = DirectMessageNotificationPrefs.getLastBannerBroadcastMillis(
            context = context,
            uid = currentUserId,
            threadId = thread.id
        )
        if (bannerTs <= lastSeenBannerMs) return

        // Record watermark immediately so each broadcast alerts once per device
        DirectMessageNotificationPrefs.setLastBannerBroadcastMillis(
            context = context,
            uid = currentUserId,
            threadId = thread.id,
            broadcastMillis = bannerTs
        )

        val ageMs = System.currentTimeMillis() - bannerTs
        if (ageMs > GROUP_ALERT_FRESHNESS_WINDOW_MS) return

        val isGroupThread = thread.isGroupConversation()
        val resolvedAuthor = FriendCustomizationPrefs.resolveDisplayName(
            context = context,
            friendUserId = thread.bannerAuthorId,
            fallbackName = LiveDisplayNameRegistry.resolve(
                thread.bannerAuthorId,
                thread.bannerAuthorName.ifBlank { thread.resolveParticipantName(thread.bannerAuthorId) }
            ).ifBlank { "Member" }
        )
        val threadTitle = if (isGroupThread) {
            thread.displayTitle(currentUserId).ifBlank { "Group DM" }
        } else {
            resolvedAuthor
        }

        val alert = UrgentDmBannerAlert(
            threadId = thread.id,
            threadTitle = threadTitle,
            isGroup = isGroupThread,
            authorId = thread.bannerAuthorId,
            authorName = resolvedAuthor,
            message = thread.bannerText.trim(),
            colorHex = thread.bannerColorHex.ifBlank { "#00E5FF" },
            createdAtMillis = bannerTs,
            expiresAtMillis = thread.bannerExpiresAtMillis
        )

        val formattedBody = "${alert.dateTimeLine()}\n${alert.authorMessageLine()}"

        // 1. Persist for VOX Lockscreen urgent banner display
        _activeUrgentBannerForLockScreen.value = alert
        DirectMessageNotificationPrefs.saveLastUrgentBanner(context, alert)

        // 2. Record in Bell history so user never loses track of it
        recordBellNotification(
            context = context,
            currentUserId = currentUserId,
            event = PostActivityNotificationEvent(
                id = "urgent_banner_${thread.id}_$bannerTs",
                postId = "",
                actorId = alert.authorId,
                actorName = alert.authorName,
                title = "Urgent Banner · ${alert.threadTitle}",
                body = formattedBody,
                badgeEmoji = "🚨",
                isPicture = false,
                timestampMillis = bannerTs,
                targetThreadId = thread.id
            )
        )

        val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isPhoneLocked = keyguardManager?.isKeyguardLocked == true
        val isAppForeground = VoxStageNotificationState.isAppInForeground
        val isViewingSameDm = isAppForeground &&
            VoxStageNotificationState.activeDmThreadId == thread.id &&
            !isPhoneLocked
        val isLockScreenDnd = DirectMessageNotificationPrefs.isLockScreenDndEnabled(context)

        if (!isLockScreenDnd) {
            vibrateAttentionPattern(context)
            playShortRingSound(context)
        }

        // 3. High-priority Phone OS Notification (heads-up popup + visible on system lockscreen)
        if (hasNotificationPermission(context) && !isViewingSameDm) {
            ensureChannel(context)
            val tapIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_DM_THREAD_ID, thread.id)
            }
            val notifId = urgentBannerNotificationIdForThread(thread.id)
            val pendingIntent = PendingIntent.getActivity(
                context,
                notifId,
                tapIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val accentInt = runCatching { android.graphics.Color.parseColor(alert.colorHex) }
                .getOrDefault(0xFFFF3B5C.toInt())
            val title = "🚨 Urgent Banner · ${alert.threadTitle}"
            val notification = NotificationCompat.Builder(context, CHANNEL_ID_URGENT_BANNER)
                .setSmallIcon(R.drawable.ic_stat_message)
                .setColor(accentInt)
                .setContentTitle(title)
                .setContentText(alert.authorMessageLine())
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .setBigContentTitle(title)
                        .bigText(formattedBody)
                )
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setVibrate(ALERT_VIBRATION_PATTERN)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .addAction(0, context.getString(R.string.action_open_chat), pendingIntent)
                .build()
            try {
                NotificationManagerCompat.from(context).notify(notifId, notification)
            } catch (sec: SecurityException) {
                Log.w(TAG, "Missing POST_NOTIFICATIONS permission for urgent banner alert", sec)
            }
        }

        // 4. Popup Alert on the user's phone (in-app dialog when open, or floating non-focusable overlay over other apps)
        if (isAppForeground && !isPhoneLocked) {
            _urgentBannerAlertEvents.tryEmit(alert)
        } else if (!isPhoneLocked) {
            UrgentDmBannerPopupOverlayManager.show(context, alert)
        }
    }

    /**
     * Routes owner protection alerts to the in-app Chat tab Notification Bell
     * (keeping phone OS notifications strictly limited to friend adds, DMs, calls, video calls, PTT, and background invites).
     */
    fun showOwnerProtectionNotification(
        context: Context,
        ownerUserId: String,
        alertId: String,
        title: String,
        message: String,
        createdAtMillis: Long = 0L
    ) {
        if (ownerUserId.isBlank() || alertId.isBlank()) return
        if (DirectMessageNotificationPrefs.hasNotifiedOwnerProtectionAlert(context, ownerUserId, alertId)) return
        DirectMessageNotificationPrefs.markOwnerProtectionAlertNotified(context, ownerUserId, alertId)

        val installBaselineMs = DirectMessageNotificationPrefs.getOrInitInstallBaselineMillis(context, ownerUserId)
        if (createdAtMillis > 0L && createdAtMillis < (installBaselineMs - HISTORICAL_REINSTALL_GRACE_MS)) {
            return
        }

        val safeTitle = title.ifBlank { "App Owner Protection Alert" }
        val safeBody = message.ifBlank { "A staff member attempted to edit or remove your App Owner account." }
        val eventId = "owner_prot_$alertId"
        recordBellNotification(
            context = context,
            currentUserId = ownerUserId,
            event = PostActivityNotificationEvent(
                id = eventId,
                postId = "",
                actorId = "system_security",
                actorName = "Security",
                title = safeTitle,
                body = safeBody,
                badgeEmoji = "🛡️",
                isPicture = false,
                timestampMillis = if (createdAtMillis > 0L) createdAtMillis else System.currentTimeMillis()
            )
        )
    }

    /**
     * Routes admin escalation alerts to the in-app Chat tab Notification Bell
     * (keeping phone OS notifications strictly limited to friend adds, DMs, calls, video calls, PTT, and background invites).
     */
    fun showAdminEscalationNotification(
        context: Context,
        adminUserId: String,
        notifDocId: String,
        title: String,
        message: String,
        createdAtMillis: Long = 0L
    ) {
        if (adminUserId.isBlank() || notifDocId.isBlank()) return
        val dedupeKey = "admin_esc_$notifDocId"
        if (DirectMessageNotificationPrefs.hasNotifiedOwnerProtectionAlert(context, adminUserId, dedupeKey)) return
        DirectMessageNotificationPrefs.markOwnerProtectionAlertNotified(context, adminUserId, dedupeKey)

        val installBaselineMs = DirectMessageNotificationPrefs.getOrInitInstallBaselineMillis(context, adminUserId)
        if (createdAtMillis > 0L && createdAtMillis < (installBaselineMs - HISTORICAL_REINSTALL_GRACE_MS)) {
            return
        }

        val safeTitle = title.ifBlank { "Staff Requested Admin Review" }
        val safeBody = message.ifBlank { "A Support Staff member requested Admin assistance on an open report." }
        recordBellNotification(
            context = context,
            currentUserId = adminUserId,
            event = PostActivityNotificationEvent(
                id = dedupeKey,
                postId = "",
                actorId = "system_admin",
                actorName = "Admin Review",
                title = safeTitle,
                body = safeBody,
                badgeEmoji = "⚖️",
                isPicture = false,
                timestampMillis = if (createdAtMillis > 0L) createdAtMillis else System.currentTimeMillis()
            )
        )
    }

    /**
     * Plays the distinct two-tone Priority Break-In Chirp radio alert and posts a high-priority
     * heads-up notification whenever an opted-in close friend sends a 1-2 point Priority Chirp.
     */
    fun notifyPriorityBreakInChirpIfNew(
        context: Context,
        thread: DirectThread,
        currentUserId: String
    ) {
        if (thread.id.isBlank() || thread.isGroup) return
        if (!thread.hasActivePriorityChirpFor(currentUserId)) return
        if (thread.hasAnyBlock() || thread.isUserKicked(currentUserId)) return

        val lastSeenChirp = DirectMessageNotificationPrefs.getLastPriorityChirpMillis(
            context = context,
            uid = currentUserId,
            threadId = thread.id
        )
        if (thread.lastPriorityChirpAtMillis <= lastSeenChirp) return

        DirectMessageNotificationPrefs.setLastPriorityChirpMillis(
            context = context,
            uid = currentUserId,
            threadId = thread.id,
            chirpMillis = thread.lastPriorityChirpAtMillis
        )
        if (thread.lastMessageSenderId == thread.lastPriorityChirpSenderId) {
            DirectMessageNotificationPrefs.setLastNotifiedKey(
                context = context,
                uid = currentUserId,
                threadId = thread.id,
                key = DirectMessageNotificationPrefs.buildMessageKey(thread)
            )
        }

        val ageMs = System.currentTimeMillis() - thread.lastPriorityChirpAtMillis
        if (ageMs > ALERT_FRESHNESS_WINDOW_MS) return

        val isUrgent = thread.lastPriorityChirpPoints >= 2
        val chirpSenderName = thread.lastPriorityChirpSenderName.ifBlank {
            thread.otherName(currentUserId).ifBlank { "Close Friend" }
        }
        val chirpBody = thread.lastPriorityChirpMessage.ifBlank { "Tap to jump in!" }
        recordBellNotification(
            context = context,
            currentUserId = currentUserId,
            event = PostActivityNotificationEvent(
                id = "priority_chirp_${thread.id}_${thread.lastPriorityChirpAtMillis}",
                postId = "",
                actorId = thread.lastPriorityChirpSenderId,
                actorName = chirpSenderName,
                title = if (isUrgent) "Urgent Break-In Chirp · $chirpSenderName" else "Priority Chirp · $chirpSenderName",
                body = chirpBody,
                badgeEmoji = if (isUrgent) "🚨" else "📡",
                isPicture = false,
                timestampMillis = thread.lastPriorityChirpAtMillis,
                targetThreadId = thread.id
            )
        )
        vibrateAttentionPattern(context)
        // MainActivity handles foreground audio playback; play here when app is backgrounded/locked
        if (!VoxStageNotificationState.isAppInForeground) {
            com.example.media.PttChirpSoundEngine.playPriorityBreakInChirp(urgent = isUrgent)
        }

        val isOnVoxLockScreen = VoxStageNotificationState.isLockScreenOpen ||
            LivePttSessionManager.isLockScreenOpen.value
        if (isOnVoxLockScreen || isAppOpenAndUnlocked(context)) {
            return
        }

        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val senderName = thread.lastPriorityChirpSenderName.ifBlank {
            thread.otherName(currentUserId).ifBlank { "Close Friend" }
        }
        val body = thread.lastPriorityChirpMessage.ifBlank { "Tap to jump in!" }
        val title = if (isUrgent) {
            "🚨 Urgent Break-In Chirp · $senderName"
        } else {
            "📡 Priority Chirp · $senderName"
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_DM_THREAD_ID, thread.id)
        }
        val notifId = priorityChirpNotificationIdForThread(thread.id)
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID_FRIEND_ALERT)
            .setSmallIcon(R.drawable.ic_stat_message)
            .setColor(if (isUrgent) 0xFFFF3B5C.toInt() else 0xFFFF9800.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(title)
                    .bigText(body)
            )
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setVibrate(ALERT_VIBRATION_PATTERN)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .addAction(0, context.getString(R.string.action_open_chat), pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        } catch (sec: SecurityException) {
            Log.w(TAG, "Missing POST_NOTIFICATIONS permission for priority chirp", sec)
        }
    }

    /**
     * Plays an incoming PTT Beep tone sent by another participant via the lock-screen Beep button.
     * Beeps ALWAYS come through even when PTT Silent Mode is enabled, unless the user explicitly
     * turned on the "Silence Beep" option.
     */
    fun notifyPttBeepIfNew(
        context: Context,
        thread: DirectThread,
        currentUserId: String
    ) {
        if (thread.id.isBlank() || thread.voxOfficial) return
        if (DirectMessageNotificationPrefs.isLockScreenDndEnabled(context)) return
        if (thread.lastBeepAtMillis <= 0L) return
        if (thread.lastBeepSenderId.isBlank() || thread.lastBeepSenderId == currentUserId) return
        if (thread.hasAnyBlock() || thread.isUserKicked(currentUserId)) return

        val lastSeenBeep = DirectMessageNotificationPrefs.getLastPttBeepMillis(
            context = context,
            uid = currentUserId,
            threadId = thread.id
        )
        if (thread.lastBeepAtMillis <= lastSeenBeep) return

        DirectMessageNotificationPrefs.setLastPttBeepMillis(
            context = context,
            uid = currentUserId,
            threadId = thread.id,
            beepMillis = thread.lastBeepAtMillis
        )

        val ageMs = System.currentTimeMillis() - thread.lastBeepAtMillis
        if (ageMs > BEEP_FRESHNESS_WINDOW_MS) return

        val senderName = thread.lastBeepSenderName.ifBlank {
            if (thread.isGroup) {
                thread.participantNamesById[thread.lastBeepSenderId].orEmpty().ifBlank { "Member" }
            } else {
                thread.otherName(currentUserId).ifBlank { "Friend" }
            }
        }
        val channelName = thread.displayTitle(currentUserId).ifBlank { senderName }
        LivePttSessionManager.recordIncomingBeep(
            threadId = thread.id,
            senderName = senderName,
            channelName = channelName,
            timestampMillis = thread.lastBeepAtMillis
        )
        recordBellNotification(
            context = context,
            currentUserId = currentUserId,
            event = PostActivityNotificationEvent(
                id = "ptt_beep_${thread.id}_${thread.lastBeepAtMillis}",
                postId = "",
                actorId = thread.lastBeepSenderId,
                actorName = senderName,
                title = "PTT Beep · $senderName",
                body = "$senderName beeped you on $channelName",
                badgeEmoji = "📡",
                isPicture = false,
                timestampMillis = thread.lastBeepAtMillis,
                targetThreadId = thread.id
            )
        )

        // Always vibrate the peer's phone on incoming PTT Beep, and play the beep tone unless silenced
        vibrateBeepPattern(context)
        if (!DirectMessageNotificationPrefs.isPttBeepSilenced(context)) {
            PttChirpSoundEngine.playPttAttentionBeep()
        }

        // If the recipient's app is backgrounded and they are NOT on the VOX lock screen,
        // also post a brief high-priority beep notification so Android delivers the phone alert.
        val isOnVoxLockScreen = VoxStageNotificationState.isLockScreenOpen ||
            LivePttSessionManager.isLockScreenOpen.value
        if (!isAppOpenAndUnlocked(context) && !isOnVoxLockScreen) {
            val canNotify = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            if (canNotify) {
                ensureChannel(context)
                val tapIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(EXTRA_DM_THREAD_ID, thread.id)
                }
                val notifId = beepNotificationIdForThread(thread.id)
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    notifId,
                    tapIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val notification = NotificationCompat.Builder(context, CHANNEL_ID_FRIEND_ALERT)
                    .setSmallIcon(R.drawable.ic_stat_message)
                    .setColor(0xFFF59E0B.toInt())
                    .setContentTitle("📡 PTT Beep · $senderName")
                    .setContentText("$senderName beeped you on $channelName")
                    .setCategory(NotificationCompat.CATEGORY_CALL)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .setVibrate(BEEP_VIBRATION_PATTERN)
                    .setSilent(DirectMessageNotificationPrefs.isPttBeepSilenced(context))
                    .setTimeoutAfter(12_000L)
                    .setAutoCancel(true)
                    .setContentIntent(pendingIntent)
                    .build()
                try {
                    NotificationManagerCompat.from(context).notify(notifId, notification)
                } catch (sec: SecurityException) {
                    Log.w(TAG, "Missing POST_NOTIFICATIONS permission for PTT beep alert", sec)
                }
            }
        }
    }

    private fun vibrateBeepPattern(context: Context) {
        runCatching {
            val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                VibrationEffect.createWaveform(BEEP_VIBRATION_PATTERN, -1)
            } else {
                null
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && effect != null) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_COMMUNICATION_REQUEST)
                    .build()
                vm?.defaultVibrator?.vibrate(effect, attrs)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && effect != null) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && effect != null) {
                    vibrator?.vibrate(effect)
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(BEEP_VIBRATION_PATTERN, -1)
                }
            }
        }
    }

    private fun vibrateAttentionPattern(context: Context) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(
                    VibrationEffect.createWaveform(ALERT_VIBRATION_PATTERN, -1)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createWaveform(ALERT_VIBRATION_PATTERN, -1))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(ALERT_VIBRATION_PATTERN, -1)
                }
            }
        }
    }

    private fun vibrateUrgentGroupAlertPattern(context: Context) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(
                    VibrationEffect.createWaveform(URGENT_GROUP_ALERT_VIBRATION_PATTERN, -1)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createWaveform(URGENT_GROUP_ALERT_VIBRATION_PATTERN, -1))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(URGENT_GROUP_ALERT_VIBRATION_PATTERN, -1)
                }
            }
        }
    }

    private fun playShortRingSound(context: Context) {
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: return
            val ringtone = RingtoneManager.getRingtone(context.applicationContext, uri)
            ringtone?.play()
        }
    }

    fun fetchLatestVoiceNoteForBanner(
        context: Context,
        threadId: String,
        expectedSenderId: String,
        onResult: (messageId: String, audioBase64: String, durationSec: Long) -> Unit
    ) {
        if (threadId.isBlank()) {
            onResult("", "", 0L)
            return
        }
        runCatching {
            val dbId = context.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            db.collection("directThreads")
                .document(threadId)
                .collection("messages")
                .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(6)
                .get()
                .addOnSuccessListener { snap ->
                    val docs = snap.documents
                    val messages = docs.mapNotNull { doc ->
                        runCatching {
                            doc.toObject(com.example.data.DirectMessage::class.java)?.copy(id = doc.id)
                        }.getOrNull()
                    }
                    val matched = messages.firstOrNull { msg ->
                        msg.hasVoiceNote() && (expectedSenderId.isBlank() || msg.senderId == expectedSenderId)
                    } ?: messages.firstOrNull { it.hasVoiceNote() }
                    if (matched != null) {
                        onResult(matched.id, matched.audioBase64, matched.audioDurationSec)
                    } else {
                        onResult("", "", 0L)
                    }
                }
                .addOnFailureListener {
                    onResult("", "", 0L)
                }
        }.onFailure {
            onResult("", "", 0L)
        }
    }

    private fun maybeShowVolVttIncomingBanner(
        context: Context,
        thread: DirectThread,
        currentUserId: String,
        msgKey: String,
        isDeviceLockedOrScreenOff: Boolean
    ): Boolean {
        val pinnedVoiceNoteTid = LivePttSessionManager.volumeDownVoiceNoteTargetThreadId.value
        val matchesVoiceNote = !pinnedVoiceNoteTid.isNullOrBlank() && thread.id == pinnedVoiceNoteTid
        if (!matchesVoiceNote) return false
        if (LivePttSessionManager.isAnyPttVoiceOrVideoSessionLive()) return false
        if (isDeviceLockedOrScreenOff || VoxStageNotificationState.isLockScreenOpen) return false
        if (VoxStageNotificationState.isAppInForeground &&
            VoxStageNotificationState.activeDmThreadId == thread.id
        ) {
            return false
        }
        if (lastShownVolVttBannerKeyByThread[thread.id] == msgKey) return false

        val senderUserId = thread.lastMessageSenderId
        val senderName = when {
            thread.isGiftReceivedThread() -> DirectThread.GIFT_RECEIVED_TITLE
            thread.voxOfficial -> "VOX • Official Update"
            thread.isGroup -> {
                val baseWho = thread.participantNamesById[senderUserId].orEmpty()
                val who = if (baseWho.isNotBlank() && senderUserId.isNotBlank()) {
                    FriendCustomizationPrefs.resolveDisplayName(context, senderUserId, baseWho)
                } else baseWho
                val groupTitle = thread.displayTitle(currentUserId)
                if (who.isNotBlank()) "$who · $groupTitle" else groupTitle
            }
            else -> {
                val peerUid = thread.otherUserId(currentUserId).ifBlank { senderUserId }
                val baseName = thread.otherName(currentUserId).ifBlank { "Private Message" }
                FriendCustomizationPrefs.resolveDisplayName(context, peerUid, baseName)
            }
        }
        val avatarColorHex = if (!thread.isGroup && !thread.voxOfficial) {
            thread.otherColorHex(currentUserId).ifBlank { "#0088FF" }
        } else {
            "#0088FF"
        }
        val messagePreview = thread.lastMessageText.ifBlank { "Sent you a message" }
        val isVoiceNoteMsg = VolVttIncomingDmBannerEvent.looksLikeVoiceNotePreview(messagePreview)
        val parsedDurationSec = if (isVoiceNoteMsg) {
            VolVttIncomingDmBannerEvent.extractDurationSecFromPreview(messagePreview)
        } else 0L
        val event = VolVttIncomingDmBannerEvent(
            threadId = thread.id,
            senderUserId = senderUserId,
            senderName = senderName,
            messageText = messagePreview,
            avatarColorHex = avatarColorHex,
            messageKey = msgKey,
            timestampMillis = thread.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
            isVoiceNoteTarget = matchesVoiceNote,
            isVoiceNoteMessage = isVoiceNoteMsg,
            voiceNoteDurationSec = parsedDurationSec
        )

        val shownInApp = if (VoxStageNotificationState.isAppInForeground) {
            lastShownVolVttBannerKeyByThread[thread.id] = msgKey
            DirectMessageNotificationPrefs.setLastNotifiedKey(context, currentUserId, thread.id, msgKey)
            _volVttIncomingDmBannerEvents.tryEmit(event)
            true
        } else {
            false
        }

        val shownOverlay = if (!shownInApp) {
            val ok = VolVttIncomingBannerOverlayManager.show(context, event)
            if (ok) {
                lastShownVolVttBannerKeyByThread[thread.id] = msgKey
                DirectMessageNotificationPrefs.setLastNotifiedKey(context, currentUserId, thread.id, msgKey)
            }
            ok
        } else {
            false
        }

        if ((shownInApp || shownOverlay) && isVoiceNoteMsg) {
            fetchLatestVoiceNoteForBanner(
                context = context,
                threadId = thread.id,
                expectedSenderId = senderUserId
            ) { msgId, audioBase64, durationSec ->
                if (audioBase64.isNotBlank()) {
                    val enriched = event.copy(
                        isVoiceNoteMessage = true,
                        voiceNoteMessageId = msgId.ifBlank { msgKey },
                        voiceNoteAudioBase64 = audioBase64,
                        voiceNoteDurationSec = if (durationSec > 0L) durationSec else event.voiceNoteDurationSec
                    )
                    if (shownInApp) {
                        _volVttIncomingDmBannerEvents.tryEmit(enriched)
                    }
                    if (shownOverlay) {
                        VolVttIncomingBannerOverlayManager.updateVoiceNotePayload(context, enriched)
                    }
                }
            }
        }

        return shownInApp || shownOverlay
    }

    /**
     * Posts a phone top-bar notification with inline Direct Reply for an incoming unread private
     * message whenever the user does not have this DM window open and the VOX lock screen is not
     * open. Automatically skips if either user blocked the thread, if notifications are disabled,
     * or if already notified.
     */
    fun notifyPrivateMessageIfNew(
        context: Context,
        thread: DirectThread,
        currentUserId: String
    ) {
        if (thread.id.isBlank()) return
        if (thread.lastMessageSenderId == currentUserId) {
            clearVolVttBannerDedupeForThread(context, currentUserId, thread.id)
            return
        }
        if (thread.lastMessageSenderId.isBlank()) return
        if (!thread.isUnreadFor(currentUserId)) return
        if (thread.hasAnyBlock() || thread.isUserKicked(currentUserId)) return

        val msgKey = DirectMessageNotificationPrefs.buildMessageKey(thread)
        val lastNotified = DirectMessageNotificationPrefs.getLastNotifiedKey(
            context = context,
            uid = currentUserId,
            threadId = thread.id
        )
        val wasDismissed = DirectMessageNotificationPrefs.isPopupMessageDismissed(
            context = context,
            uid = currentUserId,
            threadId = thread.id,
            key = msgKey
        )
        if (msgKey == lastNotified || wasDismissed) return

        // On a fresh reinstall, never re-alert unread DMs whose timestamp predates this install
        val threadUpdatedMs = thread.updatedAt?.toDate()?.time ?: 0L
        val installBaselineMs = DirectMessageNotificationPrefs.getOrInitInstallBaselineMillis(context, currentUserId)
        if (lastNotified.isBlank() &&
            threadUpdatedMs > 0L &&
            threadUpdatedMs < (installBaselineMs - HISTORICAL_REINSTALL_GRACE_MS)
        ) {
            DirectMessageNotificationPrefs.setLastNotifiedKey(
                context = context,
                uid = currentUserId,
                threadId = thread.id,
                key = msgKey
            )
            return
        }

        // While Do Not Disturb is ON, silently capture the incoming DM / missed-call log so the user
        // receives NO notification now, and will be shown a "Missed While on DND" summary when DND turns off.
        if (DirectMessageNotificationPrefs.isLockScreenDndEnabled(context)) {
            val rawText = thread.lastMessageText.trim()
            val itemType = when {
                rawText.startsWith(DND_MISSED_VOICE_CALL_PREFIX) -> DndMissedItem.TYPE_VOICE_CALL
                rawText.startsWith(DND_MISSED_VIDEO_CALL_PREFIX) -> DndMissedItem.TYPE_VIDEO_CALL
                else -> DndMissedItem.TYPE_DM
            }
            val senderUid = thread.lastMessageSenderId
            val baseSender = if (thread.isGroup) {
                thread.participantNamesById[senderUid].orEmpty().ifBlank { thread.displayTitle(currentUserId) }
            } else {
                thread.otherName(currentUserId).ifBlank { "Member" }
            }
            val senderName = FriendCustomizationPrefs.resolveDisplayName(context, senderUid, baseSender)
            val preview = when (itemType) {
                DndMissedItem.TYPE_VOICE_CALL -> "Tried to voice call you"
                DndMissedItem.TYPE_VIDEO_CALL -> "Tried to video call you"
                else -> rawText.ifBlank { "Sent a message" }
            }
            recordDndMissedItem(
                context = context,
                item = DndMissedItem(
                    id = "${thread.id}_$msgKey",
                    threadId = thread.id,
                    type = itemType,
                    senderId = senderUid,
                    senderName = senderName,
                    threadTitle = thread.displayTitle(currentUserId).ifBlank { senderName },
                    previewText = preview.take(180),
                    timestampMillis = thread.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                )
            )
            DirectMessageNotificationPrefs.setLastNotifiedKey(context, currentUserId, thread.id, msgKey)
            return
        }

        val smartwatchDmEnabled = DirectMessageNotificationPrefs.isSmartwatchDmEnabled(context)
        val isOnVoxLockScreen = VoxStageNotificationState.isLockScreenOpen ||
            LivePttSessionManager.isLockScreenOpen.value

        // Suppress phone notification when the user has the app open and is viewing it on an
        // unlocked screen OR while the VOX lock screen is open (which already shows incoming DMs).
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isDeviceLockedOrScreenOff = pm?.isInteractive == false || km?.isKeyguardLocked == true
        val isViewingAppNow = isAppOpenAndUnlocked(context)
        val readingThisChatNow = isViewingAppNow &&
            VoxStageNotificationState.activeDmThreadId == thread.id
        if (readingThisChatNow || isOnVoxLockScreen) {
            DirectMessageNotificationPrefs.setLastNotifiedKey(context, currentUserId, thread.id, msgKey)
            return
        }

        // If this DM is pinned for Volume-Down Voice-to-Text, no live PTT/voice session is active,
        // the user is not viewing this DM, and the screen is ON & unlocked, pop a live banner
        // (in-app while browsing VOX, or floating overlay over other apps when backgrounded).
        // Never show this banner while the screen is off or locked (lockscreen handles it).
        if (maybeShowVolVttIncomingBanner(
                context = context,
                thread = thread,
                currentUserId = currentUserId,
                msgKey = msgKey,
                isDeviceLockedOrScreenOff = isDeviceLockedOrScreenOff
            )
        ) {
            return
        }

        // Never alert through phone OS notifications while the user has the app open and is viewing it.
        if (isViewingAppNow) {
            DirectMessageNotificationPrefs.setLastNotifiedKey(context, currentUserId, thread.id, msgKey)
            return
        }

        if (!DirectMessageNotificationPrefs.isDmNotificationsEnabled(context)) return
        if (!hasNotificationPermission(context)) return

        ensureChannel(context)

        val senderUserId = thread.lastMessageSenderId
        val customAlertChime = if (!thread.voxOfficial && senderUserId.isNotBlank()) {
            FriendCustomizationPrefs.getAlertChime(context, senderUserId)
        } else {
            FriendAlertSound.DEFAULT
        }
        val senderName = when {
            thread.isGiftReceivedThread() -> DirectThread.GIFT_RECEIVED_TITLE
            thread.voxOfficial -> "VOX • Official Update"
            thread.isGroup -> {
                val baseWho = thread.participantNamesById[senderUserId].orEmpty()
                val who = if (baseWho.isNotBlank() && senderUserId.isNotBlank()) {
                    FriendCustomizationPrefs.resolveDisplayName(context, senderUserId, baseWho)
                } else baseWho
                val groupTitle = thread.displayTitle(currentUserId)
                if (who.isNotBlank()) "$who · $groupTitle" else groupTitle
            }
            else -> {
                val peerUid = thread.otherUserId(currentUserId).ifBlank { senderUserId }
                val baseName = thread.otherName(currentUserId).ifBlank { "New Private Message" }
                FriendCustomizationPrefs.resolveDisplayName(context, peerUid, baseName)
            }
        }
        val messagePreview = thread.lastMessageText.ifBlank { "Sent you a private message" }
        val messageTimestamp = thread.updatedAt?.toDate()?.time ?: System.currentTimeMillis()

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_DM_THREAD_ID, thread.id)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationIdForThread(thread.id),
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Append to short per-thread history so connected smartwatches display conversation context
        val threadHistory = recentNotifiedMessagesByThread.getOrPut(thread.id) { mutableListOf() }
        val historySnapshot = synchronized(threadHistory) {
            val newEntry = NotifiedDmEntry(
                senderId = thread.lastMessageSenderId,
                senderName = senderName,
                text = messagePreview,
                timestampMillis = messageTimestamp
            )
            if (threadHistory.lastOrNull()?.let { it.text == newEntry.text && it.timestampMillis == newEntry.timestampMillis } != true) {
                threadHistory.add(newEntry)
                while (threadHistory.size > 5) {
                    threadHistory.removeAt(0)
                }
            }
            threadHistory.toList()
        }

        val messagingStyle = NotificationCompat.MessagingStyle(
            Person.Builder().setName("You").setKey(currentUserId).build()
        )
            .setGroupConversation(thread.isGroup)
            .setConversationTitle(if (thread.isGroup) thread.displayTitle(currentUserId) else null)

        historySnapshot.forEach { entry ->
            val person = Person.Builder()
                .setName(entry.senderName)
                .setKey(entry.senderId.ifBlank { entry.senderName })
                .build()
            messagingStyle.addMessage(entry.text, entry.timestampMillis, person)
        }

        // Keep each DM notification un-grouped without bridgeTag/dismissalId so Wear OS,
        // Samsung Galaxy Watch, Pixel Watch, Garmin, and Fitbit companion bridges always
        // mirror and buzz on every new message.
        val hasCustomFriendSound = customAlertChime != FriendAlertSound.DEFAULT
        if (hasCustomFriendSound) {
            com.example.media.PttChirpSoundEngine.playFriendAlertChime(customAlertChime)
        }
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_message)
            .setColor(0xFF0088FF.toInt())
            .setContentTitle(senderName)
            .setContentText(messagePreview)
            .setTicker("$senderName: $messagePreview")
            .setStyle(messagingStyle)
            .setWhen(messageTimestamp)
            .setShowWhen(true)
            .setOnlyAlertOnce(false)
            .setSilent(hasCustomFriendSound)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(if (hasCustomFriendSound) NotificationCompat.DEFAULT_VIBRATE else NotificationCompat.DEFAULT_ALL)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(
                if (smartwatchDmEnabled) NotificationCompat.VISIBILITY_PUBLIC
                else NotificationCompat.VISIBILITY_PRIVATE
            )
            .setLocalOnly(!smartwatchDmEnabled)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (!thread.voxOfficial) {
            val remoteInput = RemoteInput.Builder(KEY_QUICK_REPLY_TEXT)
                .setLabel(context.getString(R.string.hint_quick_reply))
                .setChoices(SMARTWATCH_QUICK_REPLIES)
                .build()
            val replyIntent = Intent(context, DirectMessageQuickReplyReceiver::class.java).apply {
                putExtra(EXTRA_QUICK_REPLY_THREAD_ID, thread.id)
                putExtra(EXTRA_QUICK_REPLY_SENDER_NAME, senderName)
            }
            val replyFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val replyPendingIntent = PendingIntent.getBroadcast(
                context,
                QUICK_REPLY_REQ_BASE + (thread.id.hashCode() and 0x0FFF),
                replyIntent,
                replyFlags
            )
            val quickReplyAction = NotificationCompat.Action.Builder(
                R.drawable.ic_stat_message,
                context.getString(R.string.action_quick_reply),
                replyPendingIntent
            )
                .addRemoteInput(remoteInput)
                .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY)
                .setShowsUserInterface(false)
                .setAllowGeneratedReplies(true)
                .extend(
                    NotificationCompat.Action.WearableExtender()
                        .setHintLaunchesActivity(false)
                        .setHintDisplayActionInline(true)
                )
                .build()
            builder.addAction(quickReplyAction)
        }

        val dismissIntent = Intent(context, DirectMessageQuickReplyReceiver::class.java).apply {
            action = ACTION_DISMISS_DM
            putExtra(EXTRA_QUICK_REPLY_THREAD_ID, thread.id)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            DISMISS_REQ_BASE + (thread.id.hashCode() and 0x0FFF),
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val markReadAction = NotificationCompat.Action.Builder(
            0,
            context.getString(R.string.action_dismiss_mark_read),
            dismissPendingIntent
        )
            .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_MARK_AS_READ)
            .setShowsUserInterface(false)
            .extend(
                NotificationCompat.Action.WearableExtender()
                    .setHintLaunchesActivity(false)
                    .setHintDisplayActionInline(false)
            )
            .build()
        builder.addAction(markReadAction)

        try {
            NotificationManagerCompat.from(context).notify(
                notificationIdForThread(thread.id),
                builder.build()
            )
            DirectMessageNotificationPrefs.setLastNotifiedKey(context, currentUserId, thread.id, msgKey)
        } catch (sec: SecurityException) {
            Log.w(TAG, "Missing POST_NOTIFICATIONS permission when posting DM notification", sec)
        }
    }

    /**
     * Posts a live bridged test DM notification so users can immediately verify their connected
     * smartwatch receives VOX DM alerts (and diagnose watch companion app settings).
     */
    fun sendTestSmartwatchNotification(context: Context): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)
        val nowMs = System.currentTimeMillis()
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            50_999,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val sender = Person.Builder().setName("VOX Watch Test").setKey("vox_watch_test").build()
        val style = NotificationCompat.MessagingStyle(
            Person.Builder().setName("You").setKey("self").build()
        ).addMessage("Test DM — if your watch buzzed, smartwatch DM delivery is working!", nowMs, sender)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_message)
            .setColor(0xFF0088FF.toInt())
            .setContentTitle("VOX Watch Test")
            .setContentText("Test DM — if your watch buzzed, smartwatch DM delivery is working!")
            .setTicker("VOX Watch Test: Test DM")
            .setStyle(style)
            .setWhen(nowMs)
            .setShowWhen(true)
            .setOnlyAlertOnce(false)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setLocalOnly(false)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(50_999, notification)
            true
        } catch (sec: SecurityException) {
            Log.w(TAG, "Missing POST_NOTIFICATIONS permission for smartwatch test", sec)
            false
        }
    }

    fun notifyFriendCameOnline(
        context: Context,
        currentUserId: String,
        friendUserId: String,
        friendDisplayName: String
    ) {
        // Strictly excluded from OS phone notifications per user notification preferences.
        // Only emit subtle in-app foreground event if enabled.
        if (currentUserId.isBlank() || friendUserId.isBlank() || friendUserId == currentUserId) return
        if (!DirectMessageNotificationPrefs.isFriendOnlineNotifyEnabled(context)) return

        val nowMs = System.currentTimeMillis()
        val lastNotified = DirectMessageNotificationPrefs.getLastFriendOnlineNotifiedMillis(
            context = context,
            uid = currentUserId,
            friendUid = friendUserId
        )
        if (lastNotified > 0L && (nowMs - lastNotified) < DirectMessageNotificationPrefs.FRIEND_ONLINE_COOLDOWN_MS) {
            return
        }
        DirectMessageNotificationPrefs.setLastFriendOnlineNotifiedMillis(
            context = context,
            uid = currentUserId,
            friendUid = friendUserId,
            millis = nowMs
        )

        val safeName = friendDisplayName.trim().ifBlank { "Your friend" }
        if (VoxStageNotificationState.isAppInForeground) {
            _friendOnlineEvents.tryEmit(friendUserId to safeName)
        }
    }

    /**
     * Routes all post likes, story likes, reactions, picture likes, reel likes, and comments
     * exclusively to the in-app Notification Bell at the top of the Chat tab (NO OS phone notifications).
     */
    fun notifyPostActivity(
        context: Context,
        currentUserId: String,
        event: PostActivityNotificationEvent
    ) {
        if (currentUserId.isBlank() || event.actorId == currentUserId) return
        _postActivityEnabled.value = true
        recordBellNotification(
            context = context,
            currentUserId = currentUserId,
            event = event,
            emitForegroundEvent = true
        )
    }

    /**
     * Records a new follower in the persistent in-app Notification Bell (with Follow Back support),
     * alerts the user in-app when open, and posts a phone notification when backgrounded.
     */
    fun notifyNewFollower(
        context: Context,
        currentUserId: String,
        followerUserId: String,
        followerDisplayName: String,
        followedAtMillis: Long = System.currentTimeMillis()
    ) {
        val cleanUid = currentUserId.trim()
        val cleanFollowerId = followerUserId.trim()
        if (cleanUid.isBlank() || cleanFollowerId.isBlank() || cleanFollowerId == cleanUid) return

        val resolvedName = FriendCustomizationPrefs.resolveDisplayName(
            context = context,
            friendUserId = cleanFollowerId,
            fallbackName = followerDisplayName.trim().ifBlank { "Someone" }
        )
        val safeTs = if (followedAtMillis > 0L) followedAtMillis else System.currentTimeMillis()
        val eventId = "new_follower_${cleanFollowerId}_$safeTs"
        val alreadySeen = DirectMessageNotificationPrefs.hasSeenBellNotification(context, cleanUid, eventId)
        val alreadyRecorded = _recentPostActivities.value.any { it.id == eventId }

        val event = PostActivityNotificationEvent(
            id = eventId,
            postId = "",
            actorId = cleanFollowerId,
            actorName = resolvedName,
            title = "$resolvedName started following you",
            body = "Tap Follow Back or view their profile",
            badgeEmoji = "👤",
            isPicture = false,
            timestampMillis = safeTs,
            isFollower = true
        )
        recordBellNotification(
            context = context,
            currentUserId = cleanUid,
            event = event,
            emitForegroundEvent = true
        )
        if (alreadySeen || alreadyRecorded) return

        if (VoxStageNotificationState.isAppInForeground) {
            _newFollowerEvents.tryEmit(event)
            return
        }

        if (!hasNotificationPermission(context)) return
        ensureChannel(context)
        val notifId = FRIEND_ADD_NOTIFICATION_ID_BASE + (eventId.hashCode() and 0x0FFF)
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_USER_PROFILE_ID, cleanFollowerId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID_FRIEND_ADD)
            .setSmallIcon(R.drawable.ic_stat_message)
            .setColor(0xFF0088FF.toInt())
            .setContentTitle("New Follower")
            .setContentText("$resolvedName started following you")
            .setCategory(NotificationCompat.CATEGORY_SOCIAL)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        } catch (sec: SecurityException) {
            Log.w(TAG, "Missing POST_NOTIFICATIONS permission for new follower notification", sec)
        }
    }

    /**
     * Posts an OS phone notification for a new incoming friend request or accepted friend add,
     * and records it in the persistent in-app Notification Bell feed.
     */
    fun notifyFriendAddIfNew(
        context: Context,
        currentUserId: String,
        friendshipId: String,
        otherUserId: String,
        otherDisplayName: String,
        isAccepted: Boolean
    ) {
        if (currentUserId.isBlank() || otherUserId.isBlank() || otherUserId == currentUserId) return
        val bellEventId = "friend_add_${friendshipId}_${if (isAccepted) "acc" else "req"}"
        val alreadySeen = DirectMessageNotificationPrefs.hasSeenBellNotification(context, currentUserId, bellEventId)

        val resolvedName = FriendCustomizationPrefs.resolveDisplayName(
            context = context,
            friendUserId = otherUserId,
            fallbackName = otherDisplayName.trim().ifBlank { "Someone" }
        )
        val title = if (isAccepted) {
            "Friend Request Accepted"
        } else {
            "New Friend Request"
        }
        val body = if (isAccepted) {
            "$resolvedName accepted your friend request."
        } else {
            "$resolvedName wants to add you as a friend."
        }
        recordBellNotification(
            context = context,
            currentUserId = currentUserId,
            event = PostActivityNotificationEvent(
                id = bellEventId,
                postId = "",
                actorId = otherUserId,
                actorName = resolvedName,
                title = title,
                body = body,
                badgeEmoji = if (isAccepted) "🤝" else "👋",
                isPicture = false,
                timestampMillis = System.currentTimeMillis()
            )
        )
        if (alreadySeen) return
        val dedupeKey = "${currentUserId}_${friendshipId}_${if (isAccepted) "acc" else "req"}"
        if (!notifiedFriendAddKeys.add(dedupeKey)) return

        if (isAppOpenAndUnlocked(context)) return
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)
        val notifId = FRIEND_ADD_NOTIFICATION_ID_BASE + (dedupeKey.hashCode() and 0x0FFF)
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_USER_PROFILE_ID, otherUserId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID_FRIEND_ADD)
            .setSmallIcon(R.drawable.ic_stat_message)
            .setColor(0xFF0088FF.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setCategory(NotificationCompat.CATEGORY_SOCIAL)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        } catch (sec: SecurityException) {
            Log.w(TAG, "Missing POST_NOTIFICATIONS permission for friend add", sec)
        }
    }

    /**
     * Wakes the device when the screen is off, rings, and launches the lock-screen Accept / Reject
     * incoming voice call popup via a high-priority full-screen call notification.
     */
    fun notifyIncomingVoiceCallIfNew(
        context: Context,
        thread: DirectThread,
        currentUserId: String
    ) {
        if (thread.id.isBlank() || !thread.isIncomingVoiceCallRingingFor(currentUserId)) return
        val callId = thread.voiceCallId.ifBlank { "${thread.id}_${thread.voiceCallStartedAtMillis}" }
        val prevCallId = notifiedVoiceCallIdByThreadId[thread.id]
        if (prevCallId == callId) return
        notifiedVoiceCallIdByThreadId[thread.id] = callId

        // While Do Not Disturb is ON, never ring, wake the screen, or show the incoming call popup —
        // silently record it for the "Missed While on DND" window when DND turns off.
        if (DirectMessageNotificationPrefs.isLockScreenDndEnabled(context)) {
            val callerUid = thread.voiceCallCallerId.ifBlank { thread.otherUserId(currentUserId) }
            val baseCallerName = thread.voiceCallCallerName.ifBlank { thread.otherName(currentUserId).ifBlank { "Caller" } }
            val callerName = FriendCustomizationPrefs.resolveDisplayName(context, callerUid, baseCallerName)
            recordDndMissedItem(
                context = context,
                item = DndMissedItem(
                    id = "vcall_$callId",
                    threadId = thread.id,
                    type = DndMissedItem.TYPE_VOICE_CALL,
                    senderId = callerUid,
                    senderName = callerName,
                    threadTitle = thread.displayTitle(currentUserId).ifBlank { callerName },
                    previewText = "Tried to voice call you",
                    timestampMillis = thread.voiceCallStartedAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
                )
            )
            return
        }

        // When the app is open & unlocked, MainActivity already displays the live ringing call card
        if (isAppOpenAndUnlocked(context)) return

        val appContext = context.applicationContext
        val callerUid = thread.voiceCallCallerId.ifBlank { thread.otherUserId(currentUserId) }
        val baseCallerName = thread.voiceCallCallerName.ifBlank { thread.otherName(currentUserId).ifBlank { "Incoming Call" } }
        val callerName = FriendCustomizationPrefs.resolveDisplayName(appContext, callerUid, baseCallerName)
        val threadTitle = thread.displayTitle(currentUserId).ifBlank { callerName }
        val subtitle = if (thread.isGroup) {
            "Incoming group voice call · $threadTitle"
        } else {
            "Incoming voice call"
        }

        // Start looping ringtone (respecting custom per-friend ringtone & ringer mode)
        runCatching {
            com.example.media.CallRingtoneEngine.startIncomingRing(
                context = appContext,
                callId = callId,
                callerUserId = callerUid
            )
        }

        // Wake the display if the screen is currently off
        com.example.media.IncomingVoiceCallActivity.wakeScreenForIncomingCall(appContext)

        val notifId = voiceCallNotificationIdForThread(thread.id)
        val reqOffset = thread.id.hashCode() and 0x0FFF

        val fullScreenIntent = com.example.media.IncomingVoiceCallActivity.buildIntent(
            context = appContext,
            threadId = thread.id,
            callId = callId,
            callerUid = callerUid,
            callerName = callerName,
            threadTitle = threadTitle,
            isGroup = thread.isGroup,
            autoAccept = false
        )
        val fullScreenPendingIntent = PendingIntent.getActivity(
            appContext,
            notifId,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val acceptIntent = com.example.media.IncomingVoiceCallActivity.buildIntent(
            context = appContext,
            threadId = thread.id,
            callId = callId,
            callerUid = callerUid,
            callerName = callerName,
            threadTitle = threadTitle,
            isGroup = thread.isGroup,
            autoAccept = true
        )
        val acceptPendingIntent = PendingIntent.getActivity(
            appContext,
            VOICE_CALL_ACCEPT_REQ_BASE + reqOffset,
            acceptIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val rejectIntent = Intent(appContext, DirectMessageQuickReplyReceiver::class.java).apply {
            action = ACTION_REJECT_INCOMING_VOICE_CALL
            putExtra(EXTRA_QUICK_REPLY_THREAD_ID, thread.id)
        }
        val rejectPendingIntent = PendingIntent.getBroadcast(
            appContext,
            VOICE_CALL_REJECT_REQ_BASE + reqOffset,
            rejectIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (hasNotificationPermission(appContext)) {
            ensureChannel(appContext)
            val notification = NotificationCompat.Builder(appContext, CHANNEL_ID_INCOMING_VOICE_CALL)
                .setSmallIcon(R.drawable.ic_stat_message)
                .setColor(0xFF10B981.toInt())
                .setContentTitle(callerName)
                .setContentText(subtitle)
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setAutoCancel(false)
                .setTimeoutAfter(45_000L)
                .setContentIntent(fullScreenPendingIntent)
                .setFullScreenIntent(fullScreenPendingIntent, true)
                .addAction(0, "Reject", rejectPendingIntent)
                .addAction(0, "Accept", acceptPendingIntent)
                .build()

            try {
                NotificationManagerCompat.from(appContext).notify(notifId, notification)
            } catch (sec: SecurityException) {
                Log.w(TAG, "Missing POST_NOTIFICATIONS permission for incoming voice call", sec)
            }
        }

        // Also launch IncomingVoiceCallActivity directly when the device is locked / screen was off
        // and background activity start is permitted (e.g. LockScreenPttActivity visible, overlay granted, or API < 29)
        val pm = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val km = appContext.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isLockedOrScreenOff = pm?.isInteractive == false || km?.isKeyguardLocked == true
        val canDirectLaunch = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            VoxStageNotificationState.isLockScreenOpen ||
            android.provider.Settings.canDrawOverlays(appContext)
        if (isLockedOrScreenOff && canDirectLaunch) {
            runCatching {
                appContext.startActivity(fullScreenIntent)
            }.onFailure { err ->
                Log.w(TAG, "Direct lock-screen incoming call launch deferred to fullScreenIntent", err)
            }
        }
    }

    /**
     * Posts a high-priority OS phone notification when someone starts a live video call in a DM.
     */
    fun notifyIncomingVideoCallIfNew(
        context: Context,
        thread: DirectThread,
        currentUserId: String,
        broadcasterUid: String
    ) {
        if (thread.id.isBlank() || broadcasterUid.isBlank() || broadcasterUid == currentUserId) return
        if (thread.hasAnyBlock() || thread.isUserKicked(currentUserId)) return

        // While Do Not Disturb is ON, silently capture the missed video call and suppress alerts.
        if (DirectMessageNotificationPrefs.isLockScreenDndEnabled(context)) {
            val baseName = if (thread.isGroup) {
                thread.participantNamesById[broadcasterUid].orEmpty().ifBlank { thread.displayTitle(currentUserId) }
            } else {
                thread.otherName(currentUserId).ifBlank { "Friend" }
            }
            val callerName = FriendCustomizationPrefs.resolveDisplayName(context, broadcasterUid, baseName)
            recordDndMissedItem(
                context = context,
                item = DndMissedItem(
                    id = "vid_${thread.id}_${broadcasterUid}_${System.currentTimeMillis() / 60_000L}",
                    threadId = thread.id,
                    type = DndMissedItem.TYPE_VIDEO_CALL,
                    senderId = broadcasterUid,
                    senderName = callerName,
                    threadTitle = thread.displayTitle(currentUserId).ifBlank { callerName },
                    previewText = "Tried to video call you",
                    timestampMillis = System.currentTimeMillis()
                )
            )
            return
        }

        if (isAppOpenAndUnlocked(context)) return

        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val baseName = if (thread.isGroup) {
            thread.participantNamesById[broadcasterUid].orEmpty().ifBlank { thread.displayTitle(currentUserId) }
        } else {
            thread.otherName(currentUserId).ifBlank { "Friend" }
        }
        val callerName = FriendCustomizationPrefs.resolveDisplayName(context, broadcasterUid, baseName)
        val body = if (thread.isGroup) {
            "$callerName started live video in ${thread.displayTitle(currentUserId)}"
        } else {
            "$callerName started a live video call — tap to view"
        }

        val notifId = videoCallNotificationIdForThread(thread.id)
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_DM_THREAD_ID, thread.id)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID_CALLS)
            .setSmallIcon(R.drawable.ic_stat_message)
            .setColor(0xFF0088FF.toInt())
            .setContentTitle("📹 Video Call · $callerName")
            .setContentText(body)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(ringtoneUri)
            .setVibrate(ALERT_VIBRATION_PATTERN)
            .setAutoCancel(true)
            .setTimeoutAfter(45_000L)
            .setContentIntent(pendingIntent)
            .addAction(0, "Join Video", pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        } catch (sec: SecurityException) {
            Log.w(TAG, "Missing POST_NOTIFICATIONS permission for incoming video call", sec)
        }
    }

    /**
     * Posts a high-priority OS phone notification when a friend activates Live Push-to-Talk
     * while the user is not viewing that DM.
     */
    fun notifyIncomingLivePttIfNew(
        context: Context,
        thread: DirectThread,
        currentUserId: String,
        peerUid: String
    ) {
        if (thread.id.isBlank() || peerUid.isBlank() || peerUid == currentUserId) return
        if (thread.voxOfficial || thread.hasAnyBlock() || thread.isUserKicked(currentUserId)) return
        if (thread.isPttDndEnabledFor(currentUserId) || DirectMessageNotificationPrefs.isLockScreenDndEnabled(context)) return

        if (isAppOpenAndUnlocked(context)) return

        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val baseName = if (thread.isGroup) {
            thread.participantNamesById[peerUid].orEmpty().ifBlank { thread.displayTitle(currentUserId) }
        } else {
            thread.otherName(currentUserId).ifBlank { "Friend" }
        }
        val peerName = FriendCustomizationPrefs.resolveDisplayName(context, peerUid, baseName)
        val body = if (thread.isGroup) {
            "$peerName started Live PTT in ${thread.displayTitle(currentUserId)}"
        } else {
            "$peerName turned on Live Push-to-Talk — tap to join"
        }

        val notifId = livePttNotificationIdForThread(thread.id)
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_DM_THREAD_ID, thread.id)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID_FRIEND_ALERT)
            .setSmallIcon(R.drawable.ic_stat_message)
            .setColor(0xFF10B981.toInt())
            .setContentTitle("📡 Live PTT · $peerName")
            .setContentText(body)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setVibrate(BEEP_VIBRATION_PATTERN)
            .setAutoCancel(true)
            .setTimeoutAfter(30_000L)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        } catch (sec: SecurityException) {
            Log.w(TAG, "Missing POST_NOTIFICATIONS permission for live PTT notification", sec)
        }
    }

    /**
     * Posts a high-priority Live PTT request notification with Accept and Reject actions
     * when a peer sends a Live PTT invite from the home-screen widget.
     * Swiping/dismissing the notification also triggers a clean Reject so the sender is notified.
     */
    fun notifyIncomingLivePttInviteIfNew(
        context: Context,
        thread: DirectThread,
        currentUserId: String
    ) {
        if (thread.id.isBlank() || !thread.isIncomingLivePttInviteFor(currentUserId)) return
        if (thread.isPttDndEnabledFor(currentUserId) || DirectMessageNotificationPrefs.isLockScreenDndEnabled(context)) return

        val inviteId = thread.voiceCallId.ifBlank { "${thread.id}_${thread.voiceCallStartedAtMillis}" }
        val prevInviteId = notifiedLivePttInviteIdByThreadId[thread.id]
        if (prevInviteId == inviteId) return
        notifiedLivePttInviteIdByThreadId[thread.id] = inviteId

        // When the app is open & unlocked, VoxAppGlobalOverlays shows the live Accept/Reject card
        if (isAppOpenAndUnlocked(context)) return

        val appContext = context.applicationContext
        if (!hasNotificationPermission(appContext)) return
        ensureChannel(appContext)

        val callerUid = thread.voiceCallCallerId.ifBlank { thread.otherUserId(currentUserId) }
        val baseCallerName = thread.voiceCallCallerName.ifBlank {
            thread.otherName(currentUserId).ifBlank { "Friend" }
        }
        val callerName = FriendCustomizationPrefs.resolveDisplayName(appContext, callerUid, baseCallerName)
        val body = if (thread.isGroup) {
            "$callerName invited you to Live PTT in ${thread.displayTitle(currentUserId)}"
        } else {
            "$callerName wants to start Live Push-to-Talk"
        }

        val notifId = livePttInviteNotificationIdForThread(thread.id)
        val reqOffset = thread.id.hashCode() and 0x0FFF

        val acceptIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ACCEPT_LIVE_PTT_INVITE_THREAD_ID, thread.id)
            putExtra(EXTRA_LIVE_PTT_INVITE_ID, inviteId)
        }
        val acceptPendingIntent = PendingIntent.getActivity(
            appContext,
            LIVE_PTT_INVITE_ACCEPT_REQ_BASE + reqOffset,
            acceptIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val rejectIntent = Intent(appContext, DirectMessageQuickReplyReceiver::class.java).apply {
            action = ACTION_REJECT_LIVE_PTT_INVITE
            putExtra(EXTRA_QUICK_REPLY_THREAD_ID, thread.id)
            putExtra(EXTRA_LIVE_PTT_INVITE_ID, inviteId)
        }
        val rejectPendingIntent = PendingIntent.getBroadcast(
            appContext,
            LIVE_PTT_INVITE_REJECT_REQ_BASE + reqOffset,
            rejectIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val voiceNoteIntent = com.example.media.QuickVoiceNoteReplyActivity.createIntent(
            context = appContext,
            dmId = thread.id,
            inviteId = "",
            recipientLabel = callerName,
            responseAlreadyRecorded = false
        )
        val voiceNotePendingIntent = PendingIntent.getActivity(
            appContext,
            LIVE_PTT_INVITE_VOICE_NOTE_REQ_BASE + reqOffset,
            voiceNoteIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID_FRIEND_ALERT)
            .setSmallIcon(R.drawable.ic_stat_message)
            .setColor(0xFF0088FF.toInt())
            .setContentTitle("Live PTT Request · $callerName")
            .setContentText(body)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setVibrate(BEEP_VIBRATION_PATTERN)
            .setAutoCancel(true)
            .setTimeoutAfter(DirectThread.VOICE_CALL_RING_TIMEOUT_MS)
            .setContentIntent(acceptPendingIntent)
            .setDeleteIntent(rejectPendingIntent)
            .addAction(0, appContext.getString(R.string.action_accept_live_ptt), acceptPendingIntent)
            .addAction(0, appContext.getString(R.string.action_reject_live_ptt), rejectPendingIntent)
            .addAction(0, appContext.getString(R.string.action_leave_voice_note_live_ptt), voiceNotePendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(appContext).notify(notifId, notification)
        } catch (sec: SecurityException) {
            Log.w(TAG, "Missing POST_NOTIFICATIONS permission for live PTT invite notification", sec)
        }
    }

    /**
     * Posts a high-priority notification for a Firestore `pttInvites/{inviteId}` approval request
     * with three clear action buttons: Accept, Reject, and Leave Voice Note.
     */
    fun notifyIncomingPttInviteIfNew(
        context: Context,
        invite: com.example.data.PttInvite,
        currentUserId: String
    ) {
        if (invite.id.isBlank() || !invite.isPendingForRecipient(currentUserId)) return
        if (DirectMessageNotificationPrefs.isLockScreenDndEnabled(context)) return
        if (!notifiedPttInviteDocIds.add(invite.id)) return

        // When the app is open & unlocked, VoxAppGlobalOverlays displays the live 3-action banner.
        if (isAppOpenAndUnlocked(context)) return

        val appContext = context.applicationContext
        if (!hasNotificationPermission(appContext)) return
        ensureChannel(appContext)

        val senderLabel = FriendCustomizationPrefs.resolveDisplayName(
            appContext,
            invite.senderId,
            invite.senderName.ifBlank { "Friend" }
        )
        val body = if (invite.isGroup && invite.dmTitle.isNotBlank()) {
            "$senderLabel invited you to Live PTT in ${invite.dmTitle}"
        } else {
            "$senderLabel wants to start Live Push-to-Talk"
        }

        val notifId = pttInviteNotificationId(invite.id)
        val reqOffset = invite.id.hashCode() and 0x0FFF

        val acceptIntent = Intent(appContext, DirectMessageQuickReplyReceiver::class.java).apply {
            action = ACTION_ACCEPT_PTT_INVITE_V2
            putExtra(EXTRA_QUICK_REPLY_THREAD_ID, invite.dmId)
            putExtra(EXTRA_LIVE_PTT_INVITE_ID, invite.id)
        }
        val acceptPendingIntent = PendingIntent.getBroadcast(
            appContext,
            LIVE_PTT_INVITE_ACCEPT_REQ_BASE + reqOffset,
            acceptIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val rejectIntent = Intent(appContext, DirectMessageQuickReplyReceiver::class.java).apply {
            action = ACTION_REJECT_PTT_INVITE_V2
            putExtra(EXTRA_QUICK_REPLY_THREAD_ID, invite.dmId)
            putExtra(EXTRA_LIVE_PTT_INVITE_ID, invite.id)
        }
        val rejectPendingIntent = PendingIntent.getBroadcast(
            appContext,
            LIVE_PTT_INVITE_REJECT_REQ_BASE + reqOffset,
            rejectIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val voiceNoteIntent = com.example.media.QuickVoiceNoteReplyActivity.createIntent(
            context = appContext,
            dmId = invite.dmId,
            inviteId = invite.id,
            recipientLabel = if (invite.isGroup) invite.dmTitle.ifBlank { senderLabel } else senderLabel,
            responseAlreadyRecorded = false
        )
        val voiceNotePendingIntent = PendingIntent.getActivity(
            appContext,
            LIVE_PTT_INVITE_VOICE_NOTE_REQ_BASE + reqOffset,
            voiceNoteIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val openAppIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_DM_THREAD_ID, invite.dmId)
        }
        val openPendingIntent = PendingIntent.getActivity(
            appContext,
            notifId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val timeoutMs = (invite.effectiveExpiresAtMillis() - System.currentTimeMillis())
            .coerceIn(10_000L, com.example.data.PttInvite.INVITE_TTL_MS)

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID_FRIEND_ALERT)
            .setSmallIcon(R.drawable.ic_stat_message)
            .setColor(0xFF0088FF.toInt())
            .setContentTitle("Live PTT Request · $senderLabel")
            .setContentText(body)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setVibrate(BEEP_VIBRATION_PATTERN)
            .setAutoCancel(true)
            .setTimeoutAfter(timeoutMs)
            .setContentIntent(openPendingIntent)
            .addAction(0, appContext.getString(R.string.action_accept_live_ptt), acceptPendingIntent)
            .addAction(0, appContext.getString(R.string.action_reject_live_ptt), rejectPendingIntent)
            .addAction(0, appContext.getString(R.string.action_leave_voice_note_live_ptt), voiceNotePendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(appContext).notify(notifId, notification)
        } catch (sec: SecurityException) {
            Log.w(TAG, "Missing POST_NOTIFICATIONS permission for PttInvite notification", sec)
        }
    }

    fun pttInviteNotificationId(inviteId: String): Int =
        LIVE_PTT_INVITE_NOTIFICATION_ID_BASE + (inviteId.hashCode() and 0x01FF)

    fun cancelPttInviteNotification(context: Context, inviteId: String) {
        if (inviteId.isBlank()) return
        runCatching {
            NotificationManagerCompat.from(context.applicationContext)
                .cancel(pttInviteNotificationId(inviteId))
        }
    }

    fun notifyLivePttInviteSenderOutcome(
        context: Context,
        title: String,
        message: String,
        threadId: String,
        quiet: Boolean
    ) {
        if (message.isBlank()) return
        _livePttInviteOutcomeEvents.tryEmit(message)

        val appContext = context.applicationContext
        if (isAppOpenAndUnlocked(appContext)) return
        if (!hasNotificationPermission(appContext)) return
        ensureChannel(appContext)

        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (threadId.isNotBlank()) {
                putExtra(EXTRA_DM_THREAD_ID, threadId)
            }
        }
        val notifId = livePttInviteOutcomeNotificationIdForThread(threadId.ifBlank { title })
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID_STANDARD)
            .setSmallIcon(R.drawable.ic_stat_message)
            .setColor(0xFF0088FF.toInt())
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(if (quiet) NotificationCompat.PRIORITY_LOW else NotificationCompat.PRIORITY_DEFAULT)
            .setSilent(quiet)
            .setAutoCancel(true)
            .setTimeoutAfter(12_000L)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(appContext).notify(notifId, notification)
        } catch (sec: SecurityException) {
            Log.w(TAG, "Missing POST_NOTIFICATIONS permission for sender outcome notification", sec)
        }
    }

    /**
     * Notifies the sender cleanly when a recipient accepts or declines a Live PTT request
     * (in-app snackbar event when foregrounded, or a concise notification when on the home screen).
     */
    fun notifyLivePttInviteOutcome(
        context: Context,
        threadId: String,
        title: String,
        message: String,
        isAccepted: Boolean
    ) {
        if (message.isBlank()) return
        _livePttInviteOutcomeEvents.tryEmit(message)

        val appContext = context.applicationContext
        if (isAppOpenAndUnlocked(appContext)) return
        if (!hasNotificationPermission(appContext)) return
        ensureChannel(appContext)

        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (threadId.isNotBlank()) {
                putExtra(EXTRA_DM_THREAD_ID, threadId)
            }
        }
        val notifId = livePttInviteOutcomeNotificationIdForThread(threadId.ifBlank { title })
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID_STANDARD)
            .setSmallIcon(R.drawable.ic_stat_message)
            .setColor(if (isAccepted) 0xFF10B981.toInt() else 0xFFEF4444.toInt())
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setTimeoutAfter(12_000L)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(appContext).notify(notifId, notification)
        } catch (sec: SecurityException) {
            Log.w(TAG, "Missing POST_NOTIFICATIONS permission for live PTT invite outcome", sec)
        }
    }

    /**
     * Routes DM Invites and Room Invites:
     * - App open & unlocked -> shows an in-app popup dialog.
     * - App in background or screen locked -> sends a phone OS notification.
     */
    fun notifyInviteIfNew(
        context: Context,
        currentUserId: String,
        event: IncomingInvitePopupEvent
    ) {
        if (currentUserId.isBlank() || event.id.isBlank()) return
        val bellInviteId = "invite_${event.id}"
        val alreadyNotified = DirectMessageNotificationPrefs.hasSeededOrNotifiedInvite(context, currentUserId, event.id) ||
            DirectMessageNotificationPrefs.hasSeenBellNotification(context, currentUserId, bellInviteId)

        recordBellNotification(
            context = context,
            currentUserId = currentUserId,
            event = PostActivityNotificationEvent(
                id = bellInviteId,
                postId = "",
                actorId = "",
                actorName = event.inviterName,
                title = if (event.isRoomInvite) {
                    "Room Invite · ${event.title.ifBlank { "Chat Room" }}"
                } else {
                    "DM Invite · ${event.title.ifBlank { event.inviterName.ifBlank { "Direct Message" } }}"
                },
                body = event.body.ifBlank {
                    if (event.isRoomInvite) "You were invited to join a chat room."
                    else "You were invited to a direct message."
                },
                badgeEmoji = if (event.isRoomInvite) "🎙️" else "✉️",
                isPicture = false,
                timestampMillis = System.currentTimeMillis(),
                targetThreadId = event.targetThreadId,
                targetRoomId = event.targetRoomId
            )
        )
        if (alreadyNotified) return
        val dedupeKey = "${currentUserId}_${event.id}"
        if (!notifiedInviteKeys.add(dedupeKey)) return
        DirectMessageNotificationPrefs.markInviteNotified(context, currentUserId, event.id)

        if (isAppOpenAndUnlocked(context)) {
            _incomingInviteEvents.tryEmit(event)
            return
        }
        val isOnVoxLockScreen = VoxStageNotificationState.isLockScreenOpen ||
            LivePttSessionManager.isLockScreenOpen.value
        if (isOnVoxLockScreen && !event.isRoomInvite) {
            return
        }

        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (event.isRoomInvite && event.targetRoomId.isNotBlank()) {
                putExtra(EXTRA_OPEN_ROOM_ID, event.targetRoomId)
            } else if (event.targetThreadId.isNotBlank()) {
                putExtra(EXTRA_DM_THREAD_ID, event.targetThreadId)
            }
        }
        val notifId = inviteNotificationId(event.id)
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentTitle = if (event.isRoomInvite) {
            "Room Invite · ${event.title.ifBlank { "Chat Room" }}"
        } else {
            "DM Invite · ${event.title.ifBlank { event.inviterName.ifBlank { "Direct Message" } }}"
        }
        val contentText = event.body.ifBlank {
            if (event.isRoomInvite) "You were invited to join a chat room."
            else "You were invited to a direct message."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID_INVITES)
            .setSmallIcon(R.drawable.ic_stat_message)
            .setContentTitle(contentTitle)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_SOCIAL)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        } catch (se: SecurityException) {
            Log.w(TAG, "Missing POST_NOTIFICATIONS permission for invite notification", se)
        }
    }


    private const val TAG = "DMNotificationHelper"
    private const val BEEP_FRESHNESS_WINDOW_MS = 45_000L
}

/**
 * Application-scoped real-time monitor for incoming private messages, friend attention alerts,
 * and accepted friends signing online.
 * Stays attached even when the user backgrounds the app so incoming private messages and alerts
 * trigger immediate phone notifications, paired with [DirectMessageSyncWorker] for
 * periodic background checks if the OS suspends the app process.
 */

internal fun com.google.firebase.firestore.DocumentSnapshot.toSafeDirectThreadNotification(): DirectThread? {
    if (!exists()) return null
    val direct = runCatching { toObject(DirectThread::class.java) }.getOrNull()
    if (direct != null) {
        return if (direct.id.isBlank()) direct.copy(id = id) else direct
    }
    val raw = data ?: return null
    fun str(key: String, default: String = ""): String =
        (raw[key] as? String)?.trim() ?: default
    fun lng(key: String, default: Long = 0L): Long =
        (raw[key] as? Number)?.toLong() ?: default
    fun intVal(key: String, default: Int = 0): Int =
        (raw[key] as? Number)?.toInt() ?: default
    fun bool(key: String, default: Boolean = false): Boolean =
        (raw[key] as? Boolean) ?: default
    fun strList(key: String): List<String> =
        (raw[key] as? List<*>)?.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotBlank() } }.orEmpty()
    fun strMap(key: String): Map<String, String> {
        val m = raw[key] as? Map<*, *> ?: return emptyMap()
        return buildMap {
            m.forEach { (k, v) ->
                val ks = (k as? String)?.trim()?.takeIf { s -> s.isNotBlank() } ?: return@forEach
                put(ks, (v as? String)?.trim().orEmpty())
            }
        }
    }
    fun longMap(key: String): Map<String, Long> {
        val m = raw[key] as? Map<*, *> ?: return emptyMap()
        return buildMap {
            m.forEach { (k, v) ->
                val ks = (k as? String)?.trim()?.takeIf { s -> s.isNotBlank() } ?: return@forEach
                val lv = (v as? Number)?.toLong() ?: return@forEach
                put(ks, lv)
            }
        }
    }
    fun ts(key: String): com.google.firebase.Timestamp? {
        runCatching { getTimestamp(key) }.getOrNull()?.let { return it }
        return when (val v = raw[key]) {
            is com.google.firebase.Timestamp -> v
            is Number -> {
                val millis = v.toLong()
                if (millis > 0L) com.google.firebase.Timestamp(millis / 1000L, ((millis % 1000L) * 1_000_000L).toInt()) else null
            }
            is java.util.Date -> {
                val millis = v.time
                if (millis > 0L) com.google.firebase.Timestamp(millis / 1000L, ((millis % 1000L) * 1_000_000L).toInt()) else null
            }
            else -> null
        }
    }
    return DirectThread(
        id = id,
        participantIds = strList("participantIds"),
        isGroup = bool("isGroup", false),
        groupName = str("groupName"),
        creatorId = str("creatorId"),
        hostId = str("hostId"),
        groupAdminId = str("groupAdminId"),
        adminId = str("adminId"),
        groupAdminTalking = bool("groupAdminTalking", false),
        groupSupportIds = strList("groupSupportIds"),
        modIds = strList("modIds"),
        companyOwnerId = str("companyOwnerId"),
        groupSupervisorIds = strList("groupSupervisorIds"),
        participantNamesById = strMap("participantNamesById"),
        kickedUserIds = strList("kickedUserIds"),
        mutedUserIds = strList("mutedUserIds"),
        bannedUserIds = strList("bannedUserIds"),
        blockedByUserIds = strList("blockedByUserIds"),
        userAId = str("userAId"),
        userAName = str("userAName"),
        userAColorHex = str("userAColorHex", "#0088FF").ifBlank { "#0088FF" },
        userATier = str("userATier", StaffTier.USER.name).ifBlank { StaffTier.USER.name },
        userBId = str("userBId"),
        userBName = str("userBName"),
        userBColorHex = str("userBColorHex", "#0088FF").ifBlank { "#0088FF" },
        userBTier = str("userBTier", StaffTier.USER.name).ifBlank { StaffTier.USER.name },
        lastMessageText = str("lastMessageText"),
        lastMessageSenderId = str("lastMessageSenderId"),
        lastSenderId = str("lastSenderId"),
        lastSenderName = str("lastSenderName"),
        unreadByUserIds = strList("unreadByUserIds"),
        pttEnabledUserIds = strList("pttEnabledUserIds"),
        alwaysPttUserIds = strList("alwaysPttUserIds"),
        pttVoiceToTextUserIds = strList("pttVoiceToTextUserIds"),
        pttDndUserIds = strList("pttDndUserIds"),
        pttListenOnlyUserIds = strList("pttListenOnlyUserIds"),
        readTimestampsByUserId = longMap("readTimestampsByUserId"),
        lastMessageDayByUserId = strMap("lastMessageDayByUserId"),
        priorityChirpOptInUserIds = strList("priorityChirpOptInUserIds"),
        lastPriorityChirpAtMillis = lng("lastPriorityChirpAtMillis", 0L),
        lastPriorityChirpSenderId = str("lastPriorityChirpSenderId"),
        lastPriorityChirpSenderName = str("lastPriorityChirpSenderName"),
        lastPriorityChirpMessage = str("lastPriorityChirpMessage"),
        lastPriorityChirpPoints = intVal("lastPriorityChirpPoints", 0),
        lastPriorityChirpAcknowledgedBy = strList("lastPriorityChirpAcknowledgedBy"),
        voxOfficial = bool("voxOfficial", false),
        voiceCallState = str("voiceCallState"),
        voiceCallId = str("voiceCallId"),
        voiceCallCallerId = str("voiceCallCallerId"),
        voiceCallCallerName = str("voiceCallCallerName"),
        voiceCallStartedAtMillis = lng("voiceCallStartedAtMillis", 0L),
        voiceCallAcceptedByIds = strList("voiceCallAcceptedByIds"),
        voiceCallDeclinedByIds = strList("voiceCallDeclinedByIds"),
        createdAt = ts("createdAt"),
        updatedAt = ts("updatedAt")
    )
}

class DirectMessageNotificationMonitor(
    private val appContext: Context
) {
    private var activeUserId: String? = null
    private var threadsRegistration: ListenerRegistration? = null
    private var friendshipsRegistration: ListenerRegistration? = null
    private var myFollowersRegistration: ListenerRegistration? = null
    private var roomTransferRegistration: ListenerRegistration? = null
    private var directoryRegistration: ListenerRegistration? = null
    private var myPostsRegistration: ListenerRegistration? = null
    private var myReelsRegistration: ListenerRegistration? = null
    private var userBlocksRegistration: ListenerRegistration? = null
    private var initialSnapshotProcessed: Boolean = false
    private var friendshipsInitialized: Boolean = false
    private var myFollowersInitialized: Boolean = false
    private var roomTransferInitialized: Boolean = false
    private var directoryInitialized: Boolean = false
    private var myPostsInitialized: Boolean = false
    private var myReelsInitialized: Boolean = false
    private var acceptedFriendIds: Set<String> = emptySet()
    private var mutuallyBlockedUserIds: Set<String> = emptySet()
    private val seenIncomingFriendRequestIds = mutableSetOf<String>()
    private val seenFollowerIds = mutableSetOf<String>()
    private val seenVideoBroadcastersByThreadId = mutableMapOf<String, Set<String>>()
    private val seenPttEnabledByThreadId = mutableMapOf<String, Set<String>>()
    private val seenActivePttParticipantsByThreadId = mutableMapOf<String, Set<String>>()
    private val lastOnlineSeenAtMs = mutableMapOf<String, Long>()
    private val latestDirectoryEntries = mutableMapOf<String, DirectoryEntry>()
    private val seenPostLikesByPostId = mutableMapOf<String, Set<String>>()
    private val seenPostReactionsByPostId = mutableMapOf<String, Map<String, Set<String>>>()
    private val seenPostCommentCountByPostId = mutableMapOf<String, Long>()
    private val seenReelLikesByReelId = mutableMapOf<String, Set<String>>()
    private val seenReelCommentCountByReelId = mutableMapOf<String, Long>()

    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastForceRebindElapsedMs: Long = 0L
    private var lastLiveServerSnapshotElapsedMs: Long = 0L
    private var pendingErrorRebindRunnable: Runnable? = null
    private var pendingSecondaryListenersRunnable: Runnable? = null

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runCatching(block).onFailure { err -> Log.w(TAG, "DirectMessageNotificationMonitor main task failed", err) }
        } else {
            mainHandler.post {
                runCatching(block).onFailure { err -> Log.w(TAG, "DirectMessageNotificationMonitor posted task failed", err) }
            }
        }
    }

    private fun stripHeavyDirectoryFields(entry: DirectoryEntry): DirectoryEntry {
        return entry.copy(
            photoBase64 = "",
            bio = "",
            acceptedFriendIds = emptyList()
        )
    }

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val uid = runCatching { firebaseAuth.currentUser?.uid }.getOrNull()
        runOnMain {
            if (uid != activeUserId) {
                rebindForUser(uid)
            }
        }
    }

    fun start() {
        DirectMessageNotificationHelper.ensureChannel(appContext)
        DirectMessageNotificationHelper.loadPostActivityEnabledState(appContext)
        try {
            Firebase.auth.addAuthStateListener(authStateListener)
            val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
            runOnMain { rebindForUser(uid) }
        } catch (err: Exception) {
            Log.w(TAG, "Failed to start DirectMessageNotificationMonitor", err)
        }
    }

    private fun rebindForUser(uid: String?) {
        pendingErrorRebindRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingErrorRebindRunnable = null
        pendingSecondaryListenersRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingSecondaryListenersRunnable = null
        runCatching { threadsRegistration?.remove() }
        threadsRegistration = null
        runCatching { friendshipsRegistration?.remove() }
        friendshipsRegistration = null
        runCatching { myFollowersRegistration?.remove() }
        myFollowersRegistration = null
        runCatching { roomTransferRegistration?.remove() }
        roomTransferRegistration = null
        runCatching { directoryRegistration?.remove() }
        directoryRegistration = null
        runCatching { myPostsRegistration?.remove() }
        myPostsRegistration = null
        runCatching { myReelsRegistration?.remove() }
        myReelsRegistration = null
        runCatching { userBlocksRegistration?.remove() }
        userBlocksRegistration = null
        activeUserId = uid
        initialSnapshotProcessed = false
        friendshipsInitialized = false
        myFollowersInitialized = false
        roomTransferInitialized = false
        directoryInitialized = false
        myPostsInitialized = false
        myReelsInitialized = false
        acceptedFriendIds = emptySet()
        mutuallyBlockedUserIds = emptySet()
        seenIncomingFriendRequestIds.clear()
        seenFollowerIds.clear()
        seenVideoBroadcastersByThreadId.clear()
        seenPttEnabledByThreadId.clear()
        seenActivePttParticipantsByThreadId.clear()
        lastOnlineSeenAtMs.clear()
        latestDirectoryEntries.clear()
        seenPostLikesByPostId.clear()
        seenPostReactionsByPostId.clear()
        seenPostCommentCountByPostId.clear()
        seenReelLikesByReelId.clear()
        seenReelCommentCountByReelId.clear()

        if (uid.isNullOrBlank()) {
            LivePttSessionManager.loadAlwaysPttThreadsForUser(appContext, "")
            com.example.media.LivePttInviteCoordinator.stopListening()
            com.example.media.VoiceNoteAutoPlayManager.clearSession()
            DirectMessageNotificationHelper.cancelAllNotifications(appContext)
            DirectMessageNotificationHelper.clearRecentDm(appContext)
            DirectMessageNotificationHelper.clearInMemoryBellState()
            DirectMessageSyncWorker.cancel(appContext)
            return
        }

        // Record the install baseline timestamp for this user before attaching any Firestore listeners
        DirectMessageNotificationPrefs.getOrInitInstallBaselineMillis(appContext, uid)

        // Load persisted Always PTT threads, Live PTT Invite & anti-spam listeners, Voice Note Auto-Play prefs & bell history
        LivePttSessionManager.loadAlwaysPttThreadsForUser(appContext, uid)
        com.example.media.LivePttInviteCoordinator.startListening(appContext, uid)
        com.example.media.VoiceNoteAutoPlayManager.loadForUser(appContext, uid)
        DirectMessageNotificationHelper.loadBellNotificationsForUser(appContext, uid)
        BellNotificationFirestoreStore.startUnseenListener(appContext, uid)
        BellNotificationSync.syncForUserAsync(appContext, uid)

        // Schedule resilient periodic background sync in case OS freezes the app process
        DirectMessageSyncWorker.schedule(appContext)

        try {
            val databaseId = appContext.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            userBlocksRegistration = db.collection("userBlocks")
                .whereArrayContains("userIds", uid)
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    runCatching {
                        val blockedSet = mutableSetOf<String>()
                        snapshot.documents.forEach { doc ->
                            val blockerId = doc.getString("blockerId").orEmpty()
                            val blockedId = doc.getString("blockedId").orEmpty()
                            if (blockerId == uid && blockedId.isNotBlank()) blockedSet += blockedId
                            if (blockedId == uid && blockerId.isNotBlank()) blockedSet += blockerId
                        }
                        mutuallyBlockedUserIds = blockedSet
                    }.onFailure { err ->
                        Log.w(TAG, "Ignored error in userBlocks listener", err)
                    }
                }
            threadsRegistration = db.collection("directThreads")
                .whereArrayContains("participantIds", uid)
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) {
                        if (error != null) {
                            Log.w(TAG, "Background DM notification listener error; scheduling rebind", error)
                            runOnMain {
                                runCatching { threadsRegistration?.remove() }
                                threadsRegistration = null
                                scheduleErrorRecoveryRebind()
                            }
                        }
                        return@addSnapshotListener
                    }
                    if (!snapshot.metadata.isFromCache) {
                        lastLiveServerSnapshotElapsedMs = SystemClock.elapsedRealtime()
                    }
                    // On a fresh reinstall, Firestore first emits an empty local-cache snapshot
                    // before the server responds. Never consume that empty cache as the initial
                    // baseline, or all historical threads will arrive next as DocumentChange.ADDED.
                    if (!initialSnapshotProcessed && snapshot.metadata.isFromCache && snapshot.documents.isEmpty()) {
                        return@addSnapshotListener
                    }
                    runCatching {

                    // Sync local Group Always PTT settings & placed home-screen PTT widgets whenever threads update
                    runCatching {
                        val snapshotThreads = snapshot.documents.mapNotNull { doc ->
                            runCatching { doc.toSafeDirectThreadNotification() }.getOrNull()
                        }
                        if (snapshotThreads.isNotEmpty()) {
                            LivePttSessionManager.syncGroupAlwaysPttFromThreads(
                                context = appContext,
                                userId = uid,
                                threads = snapshotThreads
                            )
                            if (com.example.widget.VoxPttWidgetStore.syncFromDirectThreadsOnly(
                                    context = appContext,
                                    myUserId = uid,
                                    threads = snapshotThreads
                                )
                            ) {
                                com.example.widget.VoxPttWidgetProvider.requestUpdate(appContext)
                            }
                        }
                    }

                    val wasBaselineSeeded = DirectMessageNotificationPrefs.isBaselineSeeded(appContext, uid)
                    val installBaselineMs = DirectMessageNotificationPrefs.getOrInitInstallBaselineMillis(appContext, uid)

                    if (!initialSnapshotProcessed) {
                        initialSnapshotProcessed = true
                        val nowMs = System.currentTimeMillis()
                        var newestIncomingThread: DirectThread? = null
                        var newestIncomingMs = 0L
                        snapshot.documents.forEach { doc ->
                            val thread = runCatching { doc.toSafeDirectThreadNotification() }.getOrNull()
                                ?: return@forEach
                            seenVideoBroadcastersByThreadId[thread.id] = thread.videoBroadcasterIds.toSet()
                            seenPttEnabledByThreadId[thread.id] = thread.pttEnabledUserIds.toSet()
                            val activePttParticipants = (thread.pttEnabledUserIds + thread.pttListenOnlyUserIds)
                                .filter { it.isNotBlank() }
                                .toSet()
                            seenActivePttParticipantsByThreadId[thread.id] = activePttParticipants
                            if (activePttParticipants.none { it != uid }) {
                                LivePttSessionManager.clearUserEndedPttSession(thread.id)
                            }
                            if (wasBaselineSeeded && !thread.isPttEnabledFor(uid)) {
                                val peerPttUid = thread.pttEnabledUserIds
                                    .firstOrNull { it.isNotBlank() && it != uid }
                                val threadUpdatedMs = thread.updatedAt?.toDate()?.time ?: 0L
                                val isFreshPtt = threadUpdatedMs > 0L && (nowMs - threadUpdatedMs) <= RECENT_ARRIVAL_WINDOW_MS
                                if (!peerPttUid.isNullOrBlank() &&
                                    isFreshPtt &&
                                    !LivePttSessionManager.isCurrentPttSessionEndedByUser(thread.id)
                                ) {
                                    LivePttSessionManager.autoConnectAlwaysPttFromBackground(
                                        context = appContext,
                                        thread = thread,
                                        currentUserId = uid,
                                        triggerPeerUid = peerPttUid
                                    )
                                }
                            }
                            if (thread.isIncomingVoiceCallRingingFor(uid)) {
                                DirectMessageNotificationHelper.notifyIncomingVoiceCallIfNew(
                                    context = appContext,
                                    thread = thread,
                                    currentUserId = uid
                                )
                            }
                            if (thread.isIncomingLivePttInviteFor(uid)) {
                                DirectMessageNotificationHelper.notifyIncomingLivePttInviteIfNew(
                                    context = appContext,
                                    thread = thread,
                                    currentUserId = uid
                                )
                            } else if (thread.isLivePttInviteSignal() && thread.voiceCallCallerId == uid) {
                                com.example.widget.VoxPttWidgetActionHandler.onThreadSnapshotUpdatedForOutgoingInvite(
                                    context = appContext,
                                    thread = thread,
                                    currentUid = uid
                                )
                            }
                            if (thread.lastMessageSenderId.isNotBlank() &&
                                thread.lastMessageSenderId != uid &&
                                thread.lastMessageText.isNotBlank() &&
                                !thread.hasAnyBlock() &&
                                !thread.isUserKicked(uid)
                            ) {
                                val updatedMs = thread.updatedAt?.toDate()?.time ?: 0L
                                if (newestIncomingThread == null || updatedMs >= newestIncomingMs) {
                                    newestIncomingThread = thread
                                    newestIncomingMs = updatedMs
                                }
                            }
                            // Seed historical friend alert timestamps unless brand new (< 45s old)
                            if (thread.lastAlertAtMillis > 0L && thread.lastAlertSenderId != uid) {
                                val isFreshAlert = (nowMs - thread.lastAlertAtMillis) <= RECENT_ARRIVAL_WINDOW_MS
                                if (wasBaselineSeeded && isFreshAlert) {
                                    DirectMessageNotificationHelper.notifyFriendAttentionAlertIfNew(
                                        context = appContext,
                                        thread = thread,
                                        currentUserId = uid
                                    )
                                } else {
                                    DirectMessageNotificationPrefs.setLastFriendAlertMillis(
                                        context = appContext,
                                        uid = uid,
                                        threadId = thread.id,
                                        alertMillis = thread.lastAlertAtMillis
                                    )
                                }
                            }
                            // Seed historical Group DM urgent alert timestamps unless brand new (< 45s old)
                            if (thread.isGroup && thread.lastGroupAlertAtMillis > 0L && thread.lastGroupAlertSenderId != uid) {
                                val isFreshGroupAlert = (nowMs - thread.lastGroupAlertAtMillis) <= RECENT_ARRIVAL_WINDOW_MS
                                if (wasBaselineSeeded && isFreshGroupAlert) {
                                    DirectMessageNotificationHelper.notifyGroupUrgentAlertIfNew(
                                        context = appContext,
                                        thread = thread,
                                        currentUserId = uid
                                    )
                                } else {
                                    DirectMessageNotificationPrefs.setLastGroupAlertMillis(
                                        context = appContext,
                                        uid = uid,
                                        threadId = thread.id,
                                        alertMillis = thread.lastGroupAlertAtMillis
                                    )
                                }
                            }
                            // Seed historical Urgent DM Banner broadcasts unless brand new (< 45s old)
                            if (thread.hasActiveBanner() && thread.bannerAuthorId != uid) {
                                val bannerTs = thread.bannerEffectiveCreatedAtMillis()
                                val isFreshBanner = bannerTs > 0L && (nowMs - bannerTs) <= RECENT_ARRIVAL_WINDOW_MS
                                if (wasBaselineSeeded && isFreshBanner) {
                                    DirectMessageNotificationHelper.notifyUrgentBannerBroadcastIfNew(
                                        context = appContext,
                                        thread = thread,
                                        currentUserId = uid
                                    )
                                } else if (bannerTs > 0L) {
                                    DirectMessageNotificationPrefs.setLastBannerBroadcastMillis(
                                        context = appContext,
                                        uid = uid,
                                        threadId = thread.id,
                                        broadcastMillis = bannerTs
                                    )
                                }
                            }
                            // Seed historical Priority Break-In Chirp timestamps unless brand new (< 45s old)
                            if (!thread.isGroup && thread.hasActivePriorityChirpFor(uid)) {
                                val isFreshChirp = (nowMs - thread.lastPriorityChirpAtMillis) <= RECENT_ARRIVAL_WINDOW_MS
                                if (wasBaselineSeeded && isFreshChirp) {
                                    DirectMessageNotificationHelper.notifyPriorityBreakInChirpIfNew(
                                        context = appContext,
                                        thread = thread,
                                        currentUserId = uid
                                    )
                                } else {
                                    DirectMessageNotificationPrefs.setLastPriorityChirpMillis(
                                        context = appContext,
                                        uid = uid,
                                        threadId = thread.id,
                                        chirpMillis = thread.lastPriorityChirpAtMillis
                                    )
                                }
                            }
                            // Seed historical PTT beep timestamps unless brand new (< 45s old)
                            if (thread.lastBeepAtMillis > 0L && thread.lastBeepSenderId != uid) {
                                val isFreshBeep = (nowMs - thread.lastBeepAtMillis) <= RECENT_ARRIVAL_WINDOW_MS
                                if (wasBaselineSeeded && isFreshBeep) {
                                    DirectMessageNotificationHelper.notifyPttBeepIfNew(
                                        context = appContext,
                                        thread = thread,
                                        currentUserId = uid
                                    )
                                } else {
                                    DirectMessageNotificationPrefs.setLastPttBeepMillis(
                                        context = appContext,
                                        uid = uid,
                                        threadId = thread.id,
                                        beepMillis = thread.lastBeepAtMillis
                                    )
                                }
                            }
                            // Keep LivePttSessionManager synced with Group DM Admin priority talk-over state
                            // so Floating PTT / Lock-Screen PTT / Hardware PTT also yield immediately.
                            if (thread.id == LivePttSessionManager.activeThreadId.value ||
                                LivePttSessionManager.isThreadActiveOrConnected(thread.id) ||
                                thread.isPttEnabledFor(uid) ||
                                thread.isPttListenOnlyEnabledFor(uid)
                            ) {
                                LivePttSessionManager.setThreadGroupAdminState(
                                    threadId = thread.id,
                                    isGroupAdmin = thread.isGroupAdmin(uid),
                                    blockedByAdmin = thread.isBlockedByGroupAdminTalking(uid),
                                    context = appContext
                                )
                                LivePttSessionManager.syncActiveThreadPttFlags(
                                    context = appContext,
                                    thread = thread,
                                    currentUserId = uid
                                )
                            }
                            if (thread.lastMessageSenderId.isBlank() ||
                                thread.lastMessageSenderId == uid ||
                                !thread.isUnreadFor(uid)
                            ) {
                                return@forEach
                            }
                            if (wasBaselineSeeded) {
                                DirectMessageNotificationHelper.notifyPrivateMessageIfNew(
                                    context = appContext,
                                    thread = thread,
                                    currentUserId = uid
                                )
                            } else {
                                // First-time sign-in / reinstall baseline: silently remember all
                                // existing historical unread threads without re-alerting the user.
                                DirectMessageNotificationPrefs.setLastNotifiedKey(
                                    context = appContext,
                                    uid = uid,
                                    threadId = thread.id,
                                    key = DirectMessageNotificationPrefs.buildMessageKey(thread)
                                )
                            }
                        }
                        newestIncomingThread?.let { latest ->
                            DirectMessageNotificationHelper.updateRecentDmFromThread(
                                context = appContext,
                                thread = latest,
                                currentUserId = uid
                            )
                        }
                        if (!wasBaselineSeeded) {
                            DirectMessageNotificationPrefs.markBaselineSeeded(appContext, uid)
                        }
                        return@runCatching
                    }

                    for (change in snapshot.documentChanges) {
                        if (change.type == DocumentChange.Type.REMOVED) {
                            val removedId = change.document.id
                            seenVideoBroadcastersByThreadId.remove(removedId)
                            seenPttEnabledByThreadId.remove(removedId)
                            seenActivePttParticipantsByThreadId.remove(removedId)
                            DirectMessageNotificationHelper.cancelIncomingVoiceCall(appContext, removedId)
                            DirectMessageNotificationHelper.cancelIncomingVideoCall(appContext, removedId)
                            DirectMessageNotificationHelper.cancelIncomingLivePtt(appContext, removedId)
                            DirectMessageNotificationHelper.cancelIncomingLivePttInvite(appContext, removedId)
                            continue
                        }
                        if (change.type == DocumentChange.Type.ADDED ||
                            change.type == DocumentChange.Type.MODIFIED
                        ) {
                            val thread = runCatching { change.document.toSafeDirectThreadNotification() }.getOrNull()
                                ?: continue
                            if (thread.id == LivePttSessionManager.activeThreadId.value ||
                                LivePttSessionManager.isThreadActiveOrConnected(thread.id) ||
                                thread.isPttEnabledFor(uid) ||
                                thread.isPttListenOnlyEnabledFor(uid)
                            ) {
                                LivePttSessionManager.setThreadGroupAdminState(
                                    threadId = thread.id,
                                    isGroupAdmin = thread.isGroupAdmin(uid),
                                    blockedByAdmin = thread.isBlockedByGroupAdminTalking(uid),
                                    context = appContext
                                )
                                LivePttSessionManager.syncActiveThreadPttFlags(
                                    context = appContext,
                                    thread = thread,
                                    currentUserId = uid
                                )
                            }

                            // 1. Incoming Voice Phone Call notification
                            if (thread.isIncomingVoiceCallRingingFor(uid)) {
                                DirectMessageNotificationHelper.notifyIncomingVoiceCallIfNew(
                                    context = appContext,
                                    thread = thread,
                                    currentUserId = uid
                                )
                            } else {
                                DirectMessageNotificationHelper.cancelIncomingVoiceCall(appContext, thread.id)
                            }

                            // 1b. Incoming / Outgoing Live PTT Invite (Accept / Reject flow)
                            if (thread.isIncomingLivePttInviteFor(uid)) {
                                DirectMessageNotificationHelper.notifyIncomingLivePttInviteIfNew(
                                    context = appContext,
                                    thread = thread,
                                    currentUserId = uid
                                )
                            } else {
                                DirectMessageNotificationHelper.cancelIncomingLivePttInvite(appContext, thread.id)
                                if (thread.isLivePttInviteSignal() && thread.voiceCallCallerId == uid) {
                                    com.example.widget.VoxPttWidgetActionHandler.onThreadSnapshotUpdatedForOutgoingInvite(
                                        context = appContext,
                                        thread = thread,
                                        currentUid = uid
                                    )
                                }
                            }

                            // 2. Incoming Video Call notification
                            val prevBroadcasters = seenVideoBroadcastersByThreadId[thread.id] ?: emptySet()
                            val currBroadcasters = thread.videoBroadcasterIds.toSet()
                            seenVideoBroadcastersByThreadId[thread.id] = currBroadcasters
                            val newPeerBroadcasters = (currBroadcasters - prevBroadcasters)
                                .filter { it.isNotBlank() && it != uid }
                            if (newPeerBroadcasters.isNotEmpty()) {
                                DirectMessageNotificationHelper.notifyIncomingVideoCallIfNew(
                                    context = appContext,
                                    thread = thread,
                                    currentUserId = uid,
                                    broadcasterUid = newPeerBroadcasters.first()
                                )
                            } else if (currBroadcasters.none { it.isNotBlank() && it != uid }) {
                                DirectMessageNotificationHelper.cancelIncomingVideoCall(appContext, thread.id)
                            }

                            // 3. Incoming Live PTT activation (Always PTT auto-connect + OS notification)
                            //    & background/lockscreen solo auto-end when the last peer leaves
                            val prevPttUsers = seenPttEnabledByThreadId[thread.id] ?: emptySet()
                            val currPttUsers = thread.pttEnabledUserIds.toSet()
                            seenPttEnabledByThreadId[thread.id] = currPttUsers
                            val prevActivePttUsers = seenActivePttParticipantsByThreadId[thread.id] ?: prevPttUsers
                            val currActivePttUsers = (thread.pttEnabledUserIds + thread.pttListenOnlyUserIds)
                                .filter { it.isNotBlank() }
                                .toSet()
                            seenActivePttParticipantsByThreadId[thread.id] = currActivePttUsers
                            val prevOtherActivePtt = prevActivePttUsers.filter { it.isNotBlank() && it != uid }
                            val currOtherActivePtt = currActivePttUsers.filter { it.isNotBlank() && it != uid }

                            if (currOtherActivePtt.isEmpty()) {
                                LivePttSessionManager.clearUserEndedPttSession(thread.id)
                            }

                            val hasAlwaysPttForThread = thread.alwaysPttUserIds.contains(uid) ||
                                thread.id in DirectMessageNotificationPrefs.getAlwaysPttThreadIds(appContext, uid) ||
                                DirectMessageNotificationPrefs.isEffectiveGroupAlwaysPttLocal(appContext, uid, thread.id)
                            val newPeerPttUsers = (currPttUsers - prevPttUsers)
                                .filter { it.isNotBlank() && it != uid }
                            if (newPeerPttUsers.isNotEmpty() && !thread.isPttEnabledFor(uid)) {
                                if (!LivePttSessionManager.isCurrentPttSessionEndedByUser(thread.id)) {
                                    val triggerPeerUid = newPeerPttUsers.first()
                                    val autoConnected = if (hasAlwaysPttForThread) {
                                        LivePttSessionManager.autoConnectAlwaysPttFromBackground(
                                            context = appContext,
                                            thread = thread,
                                            currentUserId = uid,
                                            triggerPeerUid = triggerPeerUid
                                        )
                                    } else {
                                        false
                                    }
                                    if (autoConnected) {
                                        DirectMessageNotificationHelper.cancelIncomingLivePtt(appContext, thread.id)
                                    } else {
                                        DirectMessageNotificationHelper.notifyIncomingLivePttIfNew(
                                            context = appContext,
                                            thread = thread,
                                            currentUserId = uid,
                                            peerUid = triggerPeerUid
                                        )
                                    }
                                }
                            } else if (currPttUsers.none { it.isNotBlank() && it != uid } || thread.isPttEnabledFor(uid)) {
                                DirectMessageNotificationHelper.cancelIncomingLivePtt(appContext, thread.id)
                            }

                            // 4. New DM Invite / Group DM Invite routing
                            //    (Popup when app is open; OS phone notification when app is in background)
                            var handledAsDmInvite = false
                            val threadEventMs = thread.updatedAt?.toDate()?.time
                                ?: thread.createdAt?.toDate()?.time
                                ?: 0L
                            val isPreInstallThread = threadEventMs > 0L &&
                                threadEventMs < (installBaselineMs - HISTORICAL_REINSTALL_GRACE_MS)
                            if (change.type == DocumentChange.Type.ADDED &&
                                !isPreInstallThread &&
                                !thread.voxOfficial &&
                                !thread.hasAnyBlock() &&
                                !thread.isUserKicked(uid)
                            ) {
                                val isNewGroupDmInvite = thread.isGroup &&
                                    thread.lastMessageSenderId.isNotBlank() &&
                                    thread.lastMessageSenderId != uid
                                val isNewEmptyDirectDmInvite = !thread.isGroup &&
                                    thread.lastMessageText.isBlank() &&
                                    thread.userAId.isNotBlank() &&
                                    thread.userAId != uid
                                if (isNewGroupDmInvite || isNewEmptyDirectDmInvite) {
                                    handledAsDmInvite = true
                                    val inviterUid = if (isNewGroupDmInvite) thread.lastMessageSenderId else thread.userAId
                                    if (inviterUid in mutuallyBlockedUserIds) {
                                        continue
                                    }
                                    val baseInviterName = if (isNewGroupDmInvite) {
                                        thread.participantNamesById[inviterUid].orEmpty().ifBlank { "Someone" }
                                    } else {
                                        thread.otherName(uid).ifBlank { "Someone" }
                                    }
                                    val inviterName = FriendCustomizationPrefs.resolveDisplayName(
                                        context = appContext,
                                        friendUserId = inviterUid,
                                        fallbackName = baseInviterName
                                    )
                                    val inviteTitle = if (thread.isGroup) {
                                        thread.displayTitle(uid).ifBlank { "Group DM" }
                                    } else {
                                        inviterName
                                    }
                                    val inviteBody = if (thread.isGroup) {
                                        thread.lastMessageText.ifBlank { "$inviterName invited you to $inviteTitle." }
                                    } else {
                                        "$inviterName invited you to a private DM."
                                    }
                                    // Mark initial intro message notified so DM message notifier doesn't double-fire
                                    if (thread.lastMessageSenderId.isNotBlank()) {
                                        DirectMessageNotificationPrefs.setLastNotifiedKey(
                                            context = appContext,
                                            uid = uid,
                                            threadId = thread.id,
                                            key = DirectMessageNotificationPrefs.buildMessageKey(thread)
                                        )
                                    }
                                    DirectMessageNotificationHelper.notifyInviteIfNew(
                                        context = appContext,
                                        currentUserId = uid,
                                        event = IncomingInvitePopupEvent(
                                            id = "dm_invite_${thread.id}",
                                            isRoomInvite = false,
                                            title = inviteTitle,
                                            subtitle = "DM Invite",
                                            body = inviteBody,
                                            targetThreadId = thread.id,
                                            inviterName = inviterName
                                        )
                                    )
                                }
                            }
                            if (thread.lastMessageSenderId in mutuallyBlockedUserIds ||
                                (!thread.isGroup && thread.otherUserId(uid) in mutuallyBlockedUserIds)
                            ) {
                                continue
                            }

                            DirectMessageNotificationHelper.updateRecentDmFromThread(
                                context = appContext,
                                thread = thread,
                                currentUserId = uid
                            )
                            DirectMessageNotificationHelper.notifyFriendAttentionAlertIfNew(
                                context = appContext,
                                thread = thread,
                                currentUserId = uid
                            )
                            DirectMessageNotificationHelper.notifyGroupUrgentAlertIfNew(
                                context = appContext,
                                thread = thread,
                                currentUserId = uid
                            )
                            DirectMessageNotificationHelper.notifyUrgentBannerBroadcastIfNew(
                                context = appContext,
                                thread = thread,
                                currentUserId = uid
                            )
                            DirectMessageNotificationHelper.notifyPriorityBreakInChirpIfNew(
                                context = appContext,
                                thread = thread,
                                currentUserId = uid
                            )
                            DirectMessageNotificationHelper.notifyPttBeepIfNew(
                                context = appContext,
                                thread = thread,
                                currentUserId = uid
                            )
                            if (!handledAsDmInvite) {
                                val handledAsPingKnock = com.example.media.PingKnockManager.handleIncomingThreadUpdate(
                                    context = appContext,
                                    currentUserId = uid,
                                    thread = thread
                                )
                                if (!handledAsPingKnock) {
                                    com.example.media.VoiceNoteAutoPlayManager.onIncomingThreadUpdate(
                                        context = appContext,
                                        currentUserId = uid,
                                        thread = thread
                                    )
                                    DirectMessageNotificationHelper.notifyPrivateMessageIfNew(
                                        context = appContext,
                                        thread = thread,
                                        currentUserId = uid
                                    )
                                } else {
                                    // Mark notified so loud OS/TTS alerts never double-fire on a soft Ping/Knock
                                    DirectMessageNotificationPrefs.setLastNotifiedKey(
                                        context = appContext,
                                        uid = uid,
                                        threadId = thread.id,
                                        key = DirectMessageNotificationPrefs.buildMessageKey(thread)
                                    )
                                }
                            }
                        }
                    }
                    }.onFailure { err ->
                        Log.w(TAG, "Ignored error in directThreads listener", err)
                    }
                }

            friendshipsRegistration = db.collection("friendships")
                .whereArrayContains("userIds", uid)
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    if (!friendshipsInitialized && snapshot.metadata.isFromCache && snapshot.documents.isEmpty()) {
                        return@addSnapshotListener
                    }
                    runCatching {
                        val allFriendships = snapshot.documents
                            .mapNotNull { runCatching { it.toObject(Friendship::class.java) }.getOrNull() }
                    val prevAcceptedFriends = acceptedFriendIds
                    val updatedFriends = allFriendships
                        .filter { it.isAccepted() }
                        .mapNotNull { it.otherUserId(uid).takeIf { id -> id.isNotBlank() } }
                        .toSet()
                    acceptedFriendIds = updatedFriends
                    if (!friendshipsInitialized) {
                        friendshipsInitialized = true
                        allFriendships.forEach { f ->
                            if (f.isIncomingFor(uid) && f.id.isNotBlank()) {
                                seenIncomingFriendRequestIds.add(f.id)
                            }
                        }
                        val nowMs = System.currentTimeMillis()
                        updatedFriends.forEach { friendUid ->
                            val entry = latestDirectoryEntries[friendUid]
                            if (entry != null &&
                                entry.displayedStatusFor(viewerIsStaff = false, nowMillis = nowMs) == PresenceStatus.ONLINE
                            ) {
                                lastOnlineSeenAtMs[friendUid] = nowMs
                            }
                        }
                    } else {
                        allFriendships.forEach { f ->
                            val fid = f.id.ifBlank { "${f.requesterId}_${f.recipientId}" }
                            val otherUid = f.otherUserId(uid)
                            val otherName = f.otherName(uid).ifBlank {
                                latestDirectoryEntries[otherUid]?.effectiveDisplayName().orEmpty()
                            }.ifBlank { "Someone" }
                            if (f.isIncomingFor(uid) && seenIncomingFriendRequestIds.add(fid)) {
                                DirectMessageNotificationHelper.notifyFriendAddIfNew(
                                    context = appContext,
                                    currentUserId = uid,
                                    friendshipId = fid,
                                    otherUserId = otherUid,
                                    otherDisplayName = otherName,
                                    isAccepted = false
                                )
                            } else if (f.isAccepted() &&
                                f.requesterId == uid &&
                                otherUid.isNotBlank() &&
                                otherUid !in prevAcceptedFriends
                            ) {
                                DirectMessageNotificationHelper.notifyFriendAddIfNew(
                                    context = appContext,
                                    currentUserId = uid,
                                    friendshipId = fid,
                                    otherUserId = otherUid,
                                    otherDisplayName = otherName,
                                    isAccepted = true
                                )
                            }
                        }
                    }
                    }.onFailure { err ->
                        Log.w(TAG, "Ignored error in friendships listener", err)
                    }
                }

            // Watch new followers (userFollows where followingId == uid) and notify via the Notification Bell
            myFollowersRegistration = db.collection("userFollows")
                .whereEqualTo("followingId", uid)
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    if (!myFollowersInitialized && snapshot.metadata.isFromCache && snapshot.documents.isEmpty()) {
                        return@addSnapshotListener
                    }
                    runCatching {
                        val nowMs = System.currentTimeMillis()
                        val wasBaselineSeeded = DirectMessageNotificationPrefs.isBaselineSeeded(appContext, uid)
                        val installBaselineMs = DirectMessageNotificationPrefs.getOrInitInstallBaselineMillis(appContext, uid)
                        if (!myFollowersInitialized) {
                            myFollowersInitialized = true
                            snapshot.documents.forEach { doc ->
                                val follow = runCatching { doc.toObject(UserFollow::class.java) }.getOrNull()
                                    ?: return@forEach
                                val fid = follow.followerId.trim()
                                if (fid.isBlank() || fid == uid) return@forEach
                                seenFollowerIds.add(fid)
                                val createdMs = follow.createdAt?.toDate()?.time ?: 0L
                                if (wasBaselineSeeded &&
                                    createdMs > 0L &&
                                    createdMs >= (installBaselineMs - HISTORICAL_REINSTALL_GRACE_MS) &&
                                    (nowMs - createdMs) <= RECENT_ARRIVAL_WINDOW_MS &&
                                    fid !in mutuallyBlockedUserIds
                                ) {
                                    val cachedName = latestDirectoryEntries[fid]?.effectiveDisplayName()?.trim().orEmpty()
                                    if (cachedName.isNotBlank()) {
                                        DirectMessageNotificationHelper.notifyNewFollower(
                                            context = appContext,
                                            currentUserId = uid,
                                            followerUserId = fid,
                                            followerDisplayName = cachedName,
                                            followedAtMillis = createdMs
                                        )
                                    } else {
                                        db.collection("userDirectory").document(fid).get()
                                            .addOnSuccessListener { dirDoc ->
                                                val dirName = runCatching {
                                                    dirDoc.toObject(DirectoryEntry::class.java)?.effectiveDisplayName()
                                                }.getOrNull()?.trim().orEmpty().ifBlank { "Someone" }
                                                DirectMessageNotificationHelper.notifyNewFollower(
                                                    context = appContext,
                                                    currentUserId = uid,
                                                    followerUserId = fid,
                                                    followerDisplayName = dirName,
                                                    followedAtMillis = createdMs
                                                )
                                            }
                                            .addOnFailureListener {
                                                DirectMessageNotificationHelper.notifyNewFollower(
                                                    context = appContext,
                                                    currentUserId = uid,
                                                    followerUserId = fid,
                                                    followerDisplayName = "Someone",
                                                    followedAtMillis = createdMs
                                                )
                                            }
                                    }
                                }
                            }
                            return@runCatching
                        }

                        for (change in snapshot.documentChanges) {
                            val follow = runCatching { change.document.toObject(UserFollow::class.java) }.getOrNull()
                                ?: continue
                            val fid = follow.followerId.trim()
                            if (fid.isBlank() || fid == uid) continue
                            if (change.type == DocumentChange.Type.REMOVED) {
                                seenFollowerIds.remove(fid)
                                continue
                            }
                            if (change.type == DocumentChange.Type.ADDED && seenFollowerIds.add(fid)) {
                                if (fid in mutuallyBlockedUserIds) continue
                                val followedAtMs = follow.createdAt?.toDate()?.time ?: nowMs
                                if (followedAtMs > 0L && followedAtMs < (installBaselineMs - HISTORICAL_REINSTALL_GRACE_MS)) {
                                    continue
                                }
                                val cachedName = latestDirectoryEntries[fid]?.effectiveDisplayName()?.trim().orEmpty()
                                if (cachedName.isNotBlank()) {
                                    DirectMessageNotificationHelper.notifyNewFollower(
                                        context = appContext,
                                        currentUserId = uid,
                                        followerUserId = fid,
                                        followerDisplayName = cachedName,
                                        followedAtMillis = followedAtMs
                                    )
                                } else {
                                    db.collection("userDirectory").document(fid).get()
                                        .addOnSuccessListener { dirDoc ->
                                            val dirName = runCatching {
                                                dirDoc.toObject(DirectoryEntry::class.java)?.effectiveDisplayName()
                                            }.getOrNull()?.trim().orEmpty().ifBlank { "Someone" }
                                            DirectMessageNotificationHelper.notifyNewFollower(
                                                context = appContext,
                                                currentUserId = uid,
                                                followerUserId = fid,
                                                followerDisplayName = dirName,
                                                followedAtMillis = followedAtMs
                                            )
                                        }
                                        .addOnFailureListener {
                                            DirectMessageNotificationHelper.notifyNewFollower(
                                                context = appContext,
                                                currentUserId = uid,
                                                followerUserId = fid,
                                                followerDisplayName = "Someone",
                                                followedAtMillis = followedAtMs
                                            )
                                        }
                                }
                            }
                        }
                    }.onFailure { err ->
                        Log.w(TAG, "Ignored error in myFollowers listener", err)
                    }
                }

            // Watch incoming Room Invites & Support DM Invites (roomTransfers/{uid}):
            // App open -> in-app popup; App in background -> OS phone notification.
            roomTransferRegistration = db.collection("roomTransfers")
                .document(uid)
                .addSnapshotListener { doc, error ->
                    if (error != null || doc == null) return@addSnapshotListener
                    if (!roomTransferInitialized && doc.metadata.isFromCache && !doc.exists()) {
                        return@addSnapshotListener
                    }
                    val isInitialTransferSnapshot = !roomTransferInitialized
                    roomTransferInitialized = true
                    if (!doc.exists()) return@addSnapshotListener
                    runCatching {
                        val transfer = doc.toObject(RoomTransfer::class.java) ?: return@runCatching
                        if (transfer.consumed) return@runCatching
                    val tsKey = transfer.createdAt?.toDate()?.time ?: 0L
                    val installBaselineMs = DirectMessageNotificationPrefs.getOrInitInstallBaselineMillis(appContext, uid)
                    val isStalePreInstallTransfer =
                        (isInitialTransferSnapshot && !DirectMessageNotificationPrefs.isBaselineSeeded(appContext, uid)) ||
                        (tsKey > 0L && tsKey < (installBaselineMs - HISTORICAL_REINSTALL_GRACE_MS))
                    val note = if (transfer.reason.isNotBlank()) " (${transfer.reason})" else ""
                    val inviterName = transfer.movedByAdminName.ifBlank { "Someone" }
                    if (transfer.isSupportDmTransfer() && transfer.targetThreadId.isNotBlank()) {
                        val inviteId = "transfer_dm_${transfer.targetThreadId}_$tsKey"
                        if (isStalePreInstallTransfer) {
                            DirectMessageNotificationPrefs.markInviteNotified(appContext, uid, inviteId)
                            return@runCatching
                        }
                        val supportLabel = transfer.targetSupportName.ifBlank { "Support" }
                        DirectMessageNotificationHelper.notifyInviteIfNew(
                            context = appContext,
                            currentUserId = uid,
                            event = IncomingInvitePopupEvent(
                                id = inviteId,
                                isRoomInvite = false,
                                title = supportLabel,
                                subtitle = "DM Invite",
                                body = "$inviterName invited you to chat with $supportLabel$note",
                                targetThreadId = transfer.targetThreadId,
                                inviterName = inviterName,
                                consumesRoomTransfer = true
                            )
                        )
                    } else if (transfer.targetRoomId.isNotBlank()) {
                        val inviteId = "transfer_room_${transfer.targetRoomId}_$tsKey"
                        if (isStalePreInstallTransfer) {
                            DirectMessageNotificationPrefs.markInviteNotified(appContext, uid, inviteId)
                            return@runCatching
                        }
                        val roomTitle = transfer.targetRoomTitle.ifBlank { "Chat Room" }
                        DirectMessageNotificationHelper.notifyInviteIfNew(
                            context = appContext,
                            currentUserId = uid,
                            event = IncomingInvitePopupEvent(
                                id = inviteId,
                                isRoomInvite = true,
                                title = roomTitle,
                                subtitle = "Room Invite",
                                body = "$inviterName invited you to join \"$roomTitle\"$note",
                                targetRoomId = transfer.targetRoomId,
                                inviterName = inviterName,
                                consumesRoomTransfer = true
                            )
                        )
                    }
                    }.onFailure { err ->
                        Log.w(TAG, "Ignored error in roomTransfer listener", err)
                    }
                }

            val deferredSecondary = Runnable {
                pendingSecondaryListenersRunnable = null
                if (activeUserId != uid) return@Runnable
                attachDeferredSecondaryListeners(db, uid)
            }
            pendingSecondaryListenersRunnable = deferredSecondary
            mainHandler.postDelayed(deferredSecondary, 1_800L)
        } catch (err: Exception) {
            Log.w(TAG, "Unable to attach DM notification listener", err)
        }
    }

    private fun attachDeferredSecondaryListeners(db: FirebaseFirestore, uid: String) {
        try {
            directoryRegistration = db.collection("userDirectory")
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    if (!directoryInitialized && snapshot.metadata.isFromCache && snapshot.documents.isEmpty()) {
                        return@addSnapshotListener
                    }
                    runCatching {
                        val nowMs = System.currentTimeMillis()
                        if (!directoryInitialized) {
                            directoryInitialized = true
                            snapshot.documents.forEach { doc ->
                                val rawEntry = runCatching { doc.toObject(DirectoryEntry::class.java) }.getOrNull()
                                    ?: return@forEach
                                val entry = stripHeavyDirectoryFields(rawEntry)
                                val entryId = entry.userId.ifBlank { doc.id }
                                latestDirectoryEntries[entryId] = entry
                                if (entry.displayedStatusFor(viewerIsStaff = false, nowMillis = nowMs) == PresenceStatus.ONLINE) {
                                    lastOnlineSeenAtMs[entryId] = nowMs
                                }
                            }
                            return@runCatching
                        }

                        for (change in snapshot.documentChanges) {
                            val doc = change.document
                            val rawEntry = runCatching { doc.toObject(DirectoryEntry::class.java) }.getOrNull()
                                ?: continue
                            val entry = stripHeavyDirectoryFields(rawEntry)
                            val entryId = entry.userId.ifBlank { doc.id }
                            if (change.type == DocumentChange.Type.REMOVED) {
                                latestDirectoryEntries.remove(entryId)
                                lastOnlineSeenAtMs.remove(entryId)
                                continue
                            }
                            latestDirectoryEntries[entryId] = entry
                        val isNowOnline = entry.displayedStatusFor(
                            viewerIsStaff = false,
                            nowMillis = nowMs
                        ) == PresenceStatus.ONLINE
                        val prevSeenMs = lastOnlineSeenAtMs[entryId] ?: 0L
                        val wasRecentlyOnline = prevSeenMs > 0L && (nowMs - prevSeenMs) <= FRIEND_ONLINE_STALE_MS
                        if (isNowOnline) {
                            lastOnlineSeenAtMs[entryId] = nowMs
                            if (!wasRecentlyOnline &&
                                friendshipsInitialized &&
                                entryId != uid &&
                                acceptedFriendIds.contains(entryId)
                            ) {
                                DirectMessageNotificationHelper.notifyFriendCameOnline(
                                    context = appContext,
                                    currentUserId = uid,
                                    friendUserId = entryId,
                                    friendDisplayName = entry.effectiveDisplayName()
                                )
                            }
                        } else {
                            lastOnlineSeenAtMs.remove(entryId)
                        }
                        }
                    }.onFailure { err ->
                        Log.w(TAG, "Ignored error in userDirectory listener", err)
                    }
                }

            // Watch user's own posts & pictures for new likes, emoji reactions, and comments
            myPostsRegistration = db.collection("profilePosts")
                .whereEqualTo("authorId", uid)
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    if (!myPostsInitialized && snapshot.metadata.isFromCache && snapshot.documents.isEmpty()) {
                        return@addSnapshotListener
                    }
                    runCatching {
                        if (!myPostsInitialized) {
                            myPostsInitialized = true
                            snapshot.documents.forEach { doc ->
                                val post = runCatching { doc.toObject(ProfilePost::class.java) }.getOrNull()
                                    ?: return@forEach
                                val pid = post.id.ifBlank { doc.id }
                                seenPostLikesByPostId[pid] = post.likedByUserIds.toSet()
                                seenPostReactionsByPostId[pid] = post.reactionsByEmoji.mapValues { it.value.toSet() }
                                seenPostCommentCountByPostId[pid] = post.commentCount
                            }
                            return@runCatching
                        }

                        for (change in snapshot.documentChanges) {
                            val doc = change.document
                            val post = runCatching { doc.toObject(ProfilePost::class.java) }.getOrNull()
                                ?: continue
                            val pid = post.id.ifBlank { doc.id }
                        if (change.type == DocumentChange.Type.REMOVED) {
                            seenPostLikesByPostId.remove(pid)
                            seenPostReactionsByPostId.remove(pid)
                            seenPostCommentCountByPostId.remove(pid)
                            continue
                        }
                        if (change.type == DocumentChange.Type.ADDED) {
                            seenPostLikesByPostId[pid] = post.likedByUserIds.toSet()
                            seenPostReactionsByPostId[pid] = post.reactionsByEmoji.mapValues { it.value.toSet() }
                            seenPostCommentCountByPostId[pid] = post.commentCount
                            continue
                        }

                        val isStoryPost = post.isStory()
                        val isVideoStory = isStoryPost && post.isVideoStory()
                        val hasPicture = !isStoryPost && post.imageBase64.isNotBlank()
                        val itemNoun = when {
                            isStoryPost -> "story"
                            hasPicture -> "picture"
                            else -> "post"
                        }
                        val rawPreview = if (isStoryPost) post.storyDisplayText() else post.text
                        val postPreview = rawPreview
                            .replace(Regex("\\[\\[VOX_STORY:[^\\]]*\\]\\]"), "")
                            .replace(Regex("\\s+"), " ")
                            .trim()
                            .take(70)
                        val nowMs = System.currentTimeMillis()

                        // 1. New Likes
                        val prevLikes = seenPostLikesByPostId[pid] ?: emptySet()
                        val newLikes = post.likedByUserIds.toSet()
                        seenPostLikesByPostId[pid] = newLikes
                        (newLikes - prevLikes).filter { it.isNotBlank() && it != uid }.forEach { likerUid ->
                            val actorName = latestDirectoryEntries[likerUid]?.effectiveDisplayName()
                                ?.ifBlank { null } ?: "Someone"
                            DirectMessageNotificationHelper.notifyPostActivity(
                                context = appContext,
                                currentUserId = uid,
                                event = PostActivityNotificationEvent(
                                    id = "post_like_${pid}_${likerUid}",
                                    postId = pid,
                                    actorId = likerUid,
                                    actorName = actorName,
                                    title = "$actorName liked your $itemNoun",
                                    body = when {
                                        postPreview.isNotBlank() -> "❤️ \"$postPreview\""
                                        isVideoStory -> "❤️ Liked your video story"
                                        else -> "❤️ Tap to view your $itemNoun"
                                    },
                                    badgeEmoji = "❤️",
                                    isPicture = hasPicture,
                                    isStory = isStoryPost,
                                    isComment = false,
                                    timestampMillis = nowMs
                                )
                            )
                        }

                        // 2. New Emoji Reactions
                        val prevReactions = seenPostReactionsByPostId[pid] ?: emptyMap()
                        val newReactions = post.reactionsByEmoji.mapValues { it.value.toSet() }
                        seenPostReactionsByPostId[pid] = newReactions
                        newReactions.forEach { (emoji, users) ->
                            val oldUsers = prevReactions[emoji] ?: emptySet()
                            (users - oldUsers).filter { it.isNotBlank() && it != uid }.forEach { reactorUid ->
                                val actorName = latestDirectoryEntries[reactorUid]?.effectiveDisplayName()
                                    ?.ifBlank { null } ?: "Someone"
                                DirectMessageNotificationHelper.notifyPostActivity(
                                    context = appContext,
                                    currentUserId = uid,
                                    event = PostActivityNotificationEvent(
                                        id = "post_react_${pid}_${emoji}_${reactorUid}",
                                        postId = pid,
                                        actorId = reactorUid,
                                        actorName = actorName,
                                        title = "$actorName reacted $emoji to your $itemNoun",
                                        body = when {
                                            postPreview.isNotBlank() -> "\"$postPreview\""
                                            isVideoStory -> "Reacted to your video story"
                                            else -> "Tap to view your $itemNoun"
                                        },
                                        badgeEmoji = emoji,
                                        isPicture = hasPicture,
                                        isStory = isStoryPost,
                                        isComment = false,
                                        timestampMillis = nowMs
                                    )
                                )
                            }
                        }

                        // 3. New Comments
                        val prevCommentCount = seenPostCommentCountByPostId[pid] ?: post.commentCount
                        seenPostCommentCountByPostId[pid] = post.commentCount
                        if (post.commentCount > prevCommentCount) {
                            db.collection("profilePosts").document(pid)
                                .collection("comments")
                                .get()
                                .addOnSuccessListener { commentSnap ->
                                    runCatching {
                                        val latestPair = commentSnap.documents
                                            .mapNotNull { cDoc ->
                                                val parsed = runCatching { cDoc.toObject(PostComment::class.java) }.getOrNull()
                                                    ?: return@mapNotNull null
                                                cDoc.id to parsed
                                            }
                                            .maxByOrNull { (_, c) -> c.createdAt?.toDate()?.time ?: nowMs }
                                            ?: return@runCatching
                                    val (commentDocId, latest) = latestPair
                                    if (latest.authorId.isBlank() || latest.authorId == uid) return@runCatching
                                    val commenterName = latest.authorName.trim().ifBlank {
                                        latestDirectoryEntries[latest.authorId]?.effectiveDisplayName().orEmpty()
                                    }.ifBlank { "Someone" }
                                    val commentPreview = latest.text.trim().take(120)
                                    val resolvedCommentId = latest.id.ifBlank { commentDocId.ifBlank { nowMs.toString() } }
                                    DirectMessageNotificationHelper.notifyPostActivity(
                                        context = appContext,
                                        currentUserId = uid,
                                        event = PostActivityNotificationEvent(
                                            id = "post_comment_${pid}_$resolvedCommentId",
                                            postId = pid,
                                            actorId = latest.authorId,
                                            actorName = commenterName,
                                            title = "$commenterName commented on your $itemNoun",
                                            body = if (commentPreview.isNotBlank()) "\"$commentPreview\"" else "Tap to view comment",
                                            badgeEmoji = "💬",
                                            isPicture = hasPicture,
                                            isStory = isStoryPost,
                                            isComment = true,
                                            timestampMillis = latest.createdAt?.toDate()?.time ?: nowMs
                                        )
                                    )
                                    }.onFailure { err ->
                                        Log.w(TAG, "Ignored error processing post comment notification", err)
                                    }
                                }
                        }
                        }
                    }.onFailure { err ->
                        Log.w(TAG, "Ignored error in profilePosts listener", err)
                    }
                }

            // Watch user's own reels/videos for new likes and comments
            myReelsRegistration = db.collection("reels")
                .whereEqualTo("authorId", uid)
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener
                    if (!myReelsInitialized && snapshot.metadata.isFromCache && snapshot.documents.isEmpty()) {
                        return@addSnapshotListener
                    }
                    runCatching {
                        if (!myReelsInitialized) {
                            myReelsInitialized = true
                            snapshot.documents.forEach { doc ->
                                val reel = runCatching { doc.toObject(Reel::class.java) }.getOrNull()
                                    ?: return@forEach
                                val rid = reel.id.ifBlank { doc.id }
                                seenReelLikesByReelId[rid] = reel.likedByUserIds.toSet()
                                seenReelCommentCountByReelId[rid] = reel.commentCount
                            }
                            return@runCatching
                        }

                        for (change in snapshot.documentChanges) {
                            val doc = change.document
                            val reel = runCatching { doc.toObject(Reel::class.java) }.getOrNull()
                                ?: continue
                            val rid = reel.id.ifBlank { doc.id }
                        if (change.type == DocumentChange.Type.REMOVED) {
                            seenReelLikesByReelId.remove(rid)
                            seenReelCommentCountByReelId.remove(rid)
                            continue
                        }
                        if (change.type == DocumentChange.Type.ADDED) {
                            seenReelLikesByReelId[rid] = reel.likedByUserIds.toSet()
                            seenReelCommentCountByReelId[rid] = reel.commentCount
                            continue
                        }
                        val nowMs = System.currentTimeMillis()
                        val captionPreview = reel.caption.trim().take(70)

                        val prevLikes = seenReelLikesByReelId[rid] ?: emptySet()
                        val newLikes = reel.likedByUserIds.toSet()
                        seenReelLikesByReelId[rid] = newLikes
                        (newLikes - prevLikes).filter { it.isNotBlank() && it != uid }.forEach { likerUid ->
                            val actorName = latestDirectoryEntries[likerUid]?.effectiveDisplayName()
                                ?.ifBlank { null } ?: "Someone"
                            DirectMessageNotificationHelper.notifyPostActivity(
                                context = appContext,
                                currentUserId = uid,
                                event = PostActivityNotificationEvent(
                                    id = "reel_like_${rid}_${likerUid}",
                                    postId = rid,
                                    actorId = likerUid,
                                    actorName = actorName,
                                    title = "$actorName liked your video",
                                    body = if (captionPreview.isNotBlank()) "❤️ \"$captionPreview\"" else "❤️ Tap to view your video",
                                    badgeEmoji = "❤️",
                                    isPicture = true,
                                    timestampMillis = nowMs
                                )
                            )
                        }

                        val prevComments = seenReelCommentCountByReelId[rid] ?: reel.commentCount
                        seenReelCommentCountByReelId[rid] = reel.commentCount
                        if (reel.commentCount > prevComments) {
                            db.collection("reels").document(rid)
                                .collection("comments")
                                .get()
                                .addOnSuccessListener { commentSnap ->
                                    runCatching {
                                        val latestPair = commentSnap.documents
                                            .mapNotNull { cDoc ->
                                                val parsed = runCatching { cDoc.toObject(ReelComment::class.java) }.getOrNull()
                                                    ?: return@mapNotNull null
                                                cDoc.id to parsed
                                            }
                                            .maxByOrNull { (_, c) -> c.createdAt?.toDate()?.time ?: nowMs }
                                            ?: return@runCatching
                                        val (commentDocId, latest) = latestPair
                                        if (latest.authorId.isBlank() || latest.authorId == uid) return@runCatching
                                        val commenterName = latest.authorName.trim().ifBlank {
                                            latestDirectoryEntries[latest.authorId]?.effectiveDisplayName().orEmpty()
                                        }.ifBlank { "Someone" }
                                        val commentPreview = latest.text.trim().take(120)
                                        val resolvedCommentId = latest.id.ifBlank { commentDocId.ifBlank { nowMs.toString() } }
                                        DirectMessageNotificationHelper.notifyPostActivity(
                                            context = appContext,
                                            currentUserId = uid,
                                            event = PostActivityNotificationEvent(
                                                id = "reel_comment_${rid}_$resolvedCommentId",
                                                postId = rid,
                                                actorId = latest.authorId,
                                                actorName = commenterName,
                                                title = "$commenterName commented on your video",
                                                body = if (commentPreview.isNotBlank()) "\"$commentPreview\"" else "Tap to view comment",
                                                badgeEmoji = "💬",
                                                isPicture = true,
                                                timestampMillis = latest.createdAt?.toDate()?.time ?: nowMs
                                            )
                                        )
                                    }.onFailure { err ->
                                        Log.w(TAG, "Ignored error processing reel comment notification", err)
                                    }
                                }
                        }
                        }
                    }.onFailure { err ->
                        Log.w(TAG, "Ignored error in reels listener", err)
                    }
                }
        } catch (err: Exception) {
            Log.w(TAG, "Unable to attach deferred notification listeners", err)
        }
    }

    private fun scheduleErrorRecoveryRebind() {
        pendingErrorRebindRunnable?.let { mainHandler.removeCallbacks(it) }
        val retry = Runnable {
            pendingErrorRebindRunnable = null
            ensureBoundAndHealthy(forceRebind = true)
        }
        pendingErrorRebindRunnable = retry
        mainHandler.postDelayed(retry, 5_000L)
    }

    /**
     * Ensures real-time Firestore listeners are bound for the currently signed-in user.
     * When [forceRebind] is true (e.g. after Wi-Fi/cellular recovery or background NAT timeout),
     * cleanly re-attaches listeners so stalled sockets never silently drop notifications.
     */
    fun ensureBoundAndHealthy(forceRebind: Boolean = false) {
        runOnMain {
            val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
            if (uid.isNullOrBlank()) {
                if (activeUserId != null) {
                    rebindForUser(null)
                }
                return@runOnMain
            }
            val nowElapsed = SystemClock.elapsedRealtime()
            val allowForcedRebind = forceRebind &&
                (nowElapsed - lastForceRebindElapsedMs >= FORCE_REBIND_COOLDOWN_MS)
            if (allowForcedRebind || activeUserId != uid || threadsRegistration == null) {
                if (allowForcedRebind) {
                    lastForceRebindElapsedMs = nowElapsed
                }
                rebindForUser(uid)
            }
        }
    }

    /**
     * Performs a lightweight one-shot server read (`Source.SERVER`) of the signed-in user's DM
     * threads to surface any missed unread private/group messages, voice calls, or urgent alerts
     * immediately — and proactively heals stale Firestore snapshot listeners if a missed message
     * is discovered from the server.
     */
    fun checkMissedNotificationsNow() {
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull() ?: return
        if (!DirectMessageNotificationHelper.hasNotificationPermission(appContext)) return
        runCatching {
            val databaseId = appContext.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            runCatching { db.enableNetwork() }
            db.collection("directThreads")
                .whereArrayContains("participantIds", uid)
                .get(Source.SERVER)
                .addOnSuccessListener { snapshot ->
                    runCatching {
                        val baselineSeeded = DirectMessageNotificationPrefs.isBaselineSeeded(appContext, uid)
                        if (!baselineSeeded) return@runCatching
                        val dmNotifsEnabled = DirectMessageNotificationPrefs.isDmNotificationsEnabled(appContext)
                        val nowMs = System.currentTimeMillis()
                        var newestIncomingThread: DirectThread? = null
                        var newestIncomingMs = 0L
                        var foundMissedMessage = false

                        for (doc in snapshot.documents) {
                            val thread = runCatching { doc.toSafeDirectThreadNotification() }.getOrNull()
                                ?: continue
                            if (thread.hasAnyBlock() || thread.isUserKicked(uid)) continue
                            if (thread.isIncomingVoiceCallRingingFor(uid)) {
                                DirectMessageNotificationHelper.notifyIncomingVoiceCallIfNew(
                                    context = appContext,
                                    thread = thread,
                                    currentUserId = uid
                                )
                            }
                            if (thread.isIncomingLivePttInviteFor(uid)) {
                                DirectMessageNotificationHelper.notifyIncomingLivePttInviteIfNew(
                                    context = appContext,
                                    thread = thread,
                                    currentUserId = uid
                                )
                            }
                            if (thread.lastAlertAtMillis > 0L &&
                                thread.lastAlertSenderId != uid &&
                                (nowMs - thread.lastAlertAtMillis) <= BACKGROUND_ALERT_FRESH_WINDOW_MS
                            ) {
                                DirectMessageNotificationHelper.notifyFriendAttentionAlertIfNew(
                                    context = appContext,
                                    thread = thread,
                                    currentUserId = uid
                                )
                            }
                            if (thread.isGroup &&
                                thread.lastGroupAlertAtMillis > 0L &&
                                thread.lastGroupAlertSenderId != uid &&
                                (nowMs - thread.lastGroupAlertAtMillis) <= BACKGROUND_ALERT_FRESH_WINDOW_MS
                            ) {
                                DirectMessageNotificationHelper.notifyGroupUrgentAlertIfNew(
                                    context = appContext,
                                    thread = thread,
                                    currentUserId = uid
                                )
                            }
                            if (thread.hasActiveBanner() &&
                                thread.bannerAuthorId != uid &&
                                (nowMs - thread.bannerEffectiveCreatedAtMillis()) <= BACKGROUND_ALERT_FRESH_WINDOW_MS
                            ) {
                                DirectMessageNotificationHelper.notifyUrgentBannerBroadcastIfNew(
                                    context = appContext,
                                    thread = thread,
                                    currentUserId = uid
                                )
                            }
                            if (!thread.isGroup &&
                                thread.hasActivePriorityChirpFor(uid) &&
                                (nowMs - thread.lastPriorityChirpAtMillis) <= BACKGROUND_ALERT_FRESH_WINDOW_MS
                            ) {
                                DirectMessageNotificationHelper.notifyPriorityBreakInChirpIfNew(
                                    context = appContext,
                                    thread = thread,
                                    currentUserId = uid
                                )
                            }
                            if (thread.lastMessageSenderId.isNotBlank() &&
                                thread.lastMessageSenderId != uid &&
                                thread.lastMessageText.isNotBlank()
                            ) {
                                val updatedMs = thread.updatedAt?.toDate()?.time ?: 0L
                                if (newestIncomingThread == null || updatedMs >= newestIncomingMs) {
                                    newestIncomingThread = thread
                                    newestIncomingMs = updatedMs
                                }
                            }
                            if (dmNotifsEnabled &&
                                thread.isUnreadFor(uid) &&
                                thread.lastMessageSenderId.isNotBlank() &&
                                thread.lastMessageSenderId != uid
                            ) {
                                val msgKey = DirectMessageNotificationPrefs.buildMessageKey(thread)
                                val lastNotified = DirectMessageNotificationPrefs.getLastNotifiedKey(
                                    context = appContext,
                                    uid = uid,
                                    threadId = thread.id
                                )
                                if (msgKey != lastNotified) {
                                    foundMissedMessage = true
                                }
                                DirectMessageNotificationHelper.notifyPrivateMessageIfNew(
                                    context = appContext,
                                    thread = thread,
                                    currentUserId = uid
                                )
                            }
                        }

                        newestIncomingThread?.let { latest ->
                            DirectMessageNotificationHelper.updateRecentDmFromThread(
                                context = appContext,
                                thread = latest,
                                currentUserId = uid
                            )
                        }

                        // If the server had a brand-new message that the live listener didn't deliver,
                        // force-rebind the snapshot stream right away to heal any half-open socket.
                        if (foundMissedMessage) {
                            val nowElapsed = SystemClock.elapsedRealtime()
                            if (nowElapsed - lastLiveServerSnapshotElapsedMs > 30_000L) {
                                ensureBoundAndHealthy(forceRebind = true)
                            }
                        }
                    }.onFailure { err ->
                        Log.w(TAG, "Ignored error in checkMissedNotificationsNow", err)
                    }
                }
                .addOnFailureListener { err ->
                    Log.w(TAG, "Keep-alive server missed notification check failed", err)
                }
        }
    }

    companion object {
        private const val TAG = "DMNotificationMonitor"
        private const val RECENT_ARRIVAL_WINDOW_MS = 45_000L
        private const val HISTORICAL_REINSTALL_GRACE_MS = 60_000L
        private const val BACKGROUND_ALERT_FRESH_WINDOW_MS = 10 * 60 * 1000L
        private const val FRIEND_ONLINE_STALE_MS = 3 * 60 * 1000L
        private const val FORCE_REBIND_COOLDOWN_MS = 15_000L
    }
}

