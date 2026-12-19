package com.example.media

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.ProTier
import com.example.data.StaffTier
import com.example.data.UsageLimitType
import com.example.data.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap

data class UsageLimitHitPrompt(
    val limitType: UsageLimitType,
    val currentTier: ProTier,
    val recommendedTier: ProTier?,
    val title: String,
    val explanation: String,
    val upgradeBenefits: List<String>,
    val usageBadgeText: String,
    val limitLabel: String
)

data class UsageQuotaSnapshot(
    val userId: String = "",
    val proTier: ProTier = ProTier.FREE,
    val staffTier: StaffTier = StaffTier.USER,
    val monthKey: Long = 0L,
    val dayKey: Long = 0L,
    val pttMonthSec: Long = 0L,
    val voiceDaySec: Long = 0L,
    val voiceMonthSec: Long = 0L,
    val videoDaySec: Long = 0L,
    val videoMonthSec: Long = 0L,
    val voiceNotesMonthCount: Int = 0,
    val unlimitedPttUntilMs: Long = 0L,
    val unlimitedVoiceUntilMs: Long = 0L,
    val unlimitedVideoUntilMs: Long = 0L,
    val bonusPttSec: Long = 0L,
    val bonusVoiceSec: Long = 0L,
    val featureAdoptionMask: Long = 0L
) {
    val isUnlimitedStaff: Boolean
        get() = staffTier.isStaff()

    val hasUnlimitedPttPass: Boolean
        get() = unlimitedPttUntilMs > System.currentTimeMillis()

    val hasUnlimitedVoicePass: Boolean
        get() = unlimitedVoiceUntilMs > System.currentTimeMillis()

    val hasUnlimitedVideoPass: Boolean
        get() = unlimitedVideoUntilMs > System.currentTimeMillis()

    val bonusPttMin: Int get() = ((bonusPttSec.coerceAtLeast(0L) + 59L) / 60L).toInt()
    val bonusVoiceMin: Int get() = ((bonusVoiceSec.coerceAtLeast(0L) + 59L) / 60L).toInt()

    fun pttPassLabel(nowMs: Long = System.currentTimeMillis()): String? =
        UserProfile.formatUnlimitedPassRemaining(unlimitedPttUntilMs, nowMs)

    fun voicePassLabel(nowMs: Long = System.currentTimeMillis()): String? =
        UserProfile.formatUnlimitedPassRemaining(unlimitedVoiceUntilMs, nowMs)

    fun videoPassLabel(nowMs: Long = System.currentTimeMillis()): String? =
        UserProfile.formatUnlimitedPassRemaining(unlimitedVideoUntilMs, nowMs)

    val hasHdMediaPriority: Boolean
        get() = isUnlimitedStaff || proTier.hasHdMediaPriority

    val pttMonthlyLimitMin: Int?
        get() = if (isUnlimitedStaff || hasUnlimitedPttPass) null else proTier.pttMonthlyLimitMinutes

    val voiceDailyLimitMin: Int?
        get() = if (isUnlimitedStaff || hasUnlimitedVoicePass) null else proTier.voiceDailyLimitMinutes

    val voiceMonthlyLimitMin: Int?
        get() = if (isUnlimitedStaff || hasUnlimitedVoicePass) null else proTier.voiceMonthlyLimitMinutes

    val videoDailyLimitMin: Int?
        get() = if (isUnlimitedStaff || hasUnlimitedVideoPass) null else proTier.videoDailyLimitMinutes

    val videoMonthlyLimitMin: Int?
        get() = if (isUnlimitedStaff || hasUnlimitedVideoPass) null else proTier.videoMonthlyLimitMinutes

    val voiceNotesMonthlyLimit: Int?
        get() = if (isUnlimitedStaff) null else proTier.voiceNoteMonthlyLimit

    val voiceNoteMaxDurationSec: Int?
        get() = if (isUnlimitedStaff) null else proTier.voiceNoteMaxDurationSeconds

    val pttMonthUsedMin: Int get() = (pttMonthSec / 60L).toInt()
    val voiceDayUsedMin: Int get() = (voiceDaySec / 60L).toInt()
    val voiceMonthUsedMin: Int get() = (voiceMonthSec / 60L).toInt()
    val videoDayUsedMin: Int get() = (videoDaySec / 60L).toInt()
    val videoMonthUsedMin: Int get() = (videoMonthSec / 60L).toInt()

    fun pttRemainingMin(): Int? = pttMonthlyLimitMin?.let { (it - pttMonthUsedMin).coerceAtLeast(0) + bonusPttMin }
    fun voiceNotesRemaining(): Int? = voiceNotesMonthlyLimit?.let { (it - voiceNotesMonthCount).coerceAtLeast(0) }
    fun voiceDayRemainingMin(): Int? = voiceDailyLimitMin?.let { (it - voiceDayUsedMin).coerceAtLeast(0) + bonusVoiceMin }
    fun voiceMonthRemainingMin(): Int? = voiceMonthlyLimitMin?.let { (it - voiceMonthUsedMin).coerceAtLeast(0) + bonusVoiceMin }
    fun videoDayRemainingMin(): Int? = videoDailyLimitMin?.let { (it - videoDayUsedMin).coerceAtLeast(0) }
    fun videoMonthRemainingMin(): Int? = videoMonthlyLimitMin?.let { (it - videoMonthUsedMin).coerceAtLeast(0) }
}

/**
 * Tracks and enforces per-tier monthly & daily usage limits across PTT Live, Phone Voice Calls,
 * and Video Calls, synced to Firestore `users/{uid}.usageQuota` so quotas survive reinstalls & devices.
 *
 * Also logs deterministic daily limit hits (`usageLimitHits/{uid}_{limitType}_{YYYY-MM-DD}`) for
 * Admin analytics and drives instant-conversion upgrade popups whenever a Free or VOX Pro cap is hit.
 */
object UsageQuotaManager {

    private const val TAG = "UsageQuotaManager"
    private const val TICK_SECONDS = 2L
    private const val FLUSH_INTERVAL_TICKS = 5 // flush every ~10s of active media

    private const val KEY_MONTH = "monthKey"
    private const val KEY_DAY = "dayKey"
    private const val KEY_PTT_MONTH = "pttMonthSec"
    private const val KEY_VOICE_DAY = "voiceDaySec"
    private const val KEY_VOICE_MONTH = "voiceMonthSec"
    private const val KEY_VIDEO_DAY = "videoDaySec"
    private const val KEY_VIDEO_MONTH = "videoMonthSec"
    const val KEY_VOICE_NOTES_MONTH = "voiceNotesMonthCount"
    const val KEY_FEATURE_ADOPTION_MASK = "featureAdoptionMask"

    const val FEATURE_BIT_LOCKSCREEN_PTT = 1L shl 0
    const val FEATURE_BIT_VOLUME_DOWN_TRIGGER = 1L shl 1
    const val FEATURE_BIT_VOICE_TO_TEXT = 1L shl 2
    const val FEATURE_BIT_STORIES = 1L shl 3
    const val FEATURE_BIT_GIFTING = 1L shl 4

    private val exceptionHandler = kotlinx.coroutines.CoroutineExceptionHandler { _, throwable ->
        Log.w(TAG, "Suppressed unhandled UsageQuotaManager coroutine error", throwable)
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + exceptionHandler)

    private val _snapshot = MutableStateFlow(
        UsageQuotaSnapshot(
            monthKey = currentUtcMonthKey(),
            dayKey = currentUtcDayKey()
        )
    )
    val snapshot: StateFlow<UsageQuotaSnapshot> = _snapshot.asStateFlow()

    private val _quotaExceededEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val quotaExceededEvents: SharedFlow<String> = _quotaExceededEvents.asSharedFlow()

    private val _activeLimitPopup = MutableStateFlow<UsageLimitHitPrompt?>(null)
    val activeLimitPopup: StateFlow<UsageLimitHitPrompt?> = _activeLimitPopup.asStateFlow()

    private val loggedTodayDocIds: MutableSet<String> = ConcurrentHashMap.newKeySet()

    private var tickerJob: Job? = null
    private var ticksSinceFlush: Int = 0
    private var hasDirtyUsage: Boolean = false
    private var hasSyncedRemoteForUserId: String = ""
    @Volatile
    private var pendingFeatureAdoptionMask: Long = 0L
    private var cachedAppContext: Context? = null
    private var cachedDisplayName: String = "VOX User"
    @Volatile
    private var isRoomMicActiveFlag: Boolean = false

    fun currentUtcMonthKey(nowMs: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = nowMs }
        val year = cal.get(Calendar.YEAR).toLong()
        val month = (cal.get(Calendar.MONTH) + 1).toLong()
        return year * 100L + month
    }

    fun currentUtcDayKey(nowMs: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = nowMs }
        val year = cal.get(Calendar.YEAR).toLong()
        val month = (cal.get(Calendar.MONTH) + 1).toLong()
        val day = cal.get(Calendar.DAY_OF_MONTH).toLong()
        return year * 10_000L + month * 100L + day
    }

    fun currentUtcDateString(nowMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = nowMs }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
    }

    private const val PREFS_LIMIT_POPUP_SUPPRESS = "vox_limit_popup_suppress"
    const val SUPPRESS_DURATION_MS = 24L * 60L * 60L * 1000L

    private var hasDirtyBonusMinutes: Boolean = false
    private val inMemorySuppressUntil = ConcurrentHashMap<String, Long>()

    fun suppressBucketKey(limitType: UsageLimitType): String = when (limitType) {
        UsageLimitType.PTT_MONTHLY -> "PTT"
        UsageLimitType.VOICE_NOTE_MONTHLY -> "VOICE_NOTES"
        UsageLimitType.VOICE_DAILY, UsageLimitType.VOICE_MONTHLY -> "VOICE"
        UsageLimitType.VIDEO_DAILY, UsageLimitType.VIDEO_MONTHLY -> "VIDEO"
        UsageLimitType.STORIES_WEEKLY -> "STORIES"
        UsageLimitType.CUSTOM_THEME -> "THEME"
        UsageLimitType.SAVED_MEDIA_TOTAL -> "SAVED_MEDIA"
    }

    fun isSuppressedUntil(untilMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean =
        untilMs > nowMs

    fun isPopupSuppressedFor(
        limitType: UsageLimitType,
        context: Context? = cachedAppContext,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        val key = suppressBucketKey(limitType)
        val memUntil = inMemorySuppressUntil[key] ?: 0L
        if (isSuppressedUntil(memUntil, nowMs)) return true
        val ctx = context?.applicationContext ?: cachedAppContext ?: return false
        val prefs = ctx.getSharedPreferences(PREFS_LIMIT_POPUP_SUPPRESS, Context.MODE_PRIVATE)
        val storedUntil = prefs.getLong(key, 0L)
        if (isSuppressedUntil(storedUntil, nowMs)) {
            inMemorySuppressUntil[key] = storedUntil
            return true
        }
        return false
    }

    fun suppressPopupFor24Hours(
        limitType: UsageLimitType,
        context: Context? = cachedAppContext,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val key = suppressBucketKey(limitType)
        val untilMs = nowMs + SUPPRESS_DURATION_MS
        inMemorySuppressUntil[key] = untilMs
        val ctx = context?.applicationContext ?: cachedAppContext ?: return
        ctx.getSharedPreferences(PREFS_LIMIT_POPUP_SUPPRESS, Context.MODE_PRIVATE)
            .edit()
            .putLong(key, untilMs)
            .apply()
    }

    fun dismissLimitPopup(
        suppress24h: Boolean = false,
        context: Context? = cachedAppContext
    ) {
        val active = _activeLimitPopup.value
        if (suppress24h && active != null) {
            suppressPopupFor24Hours(active.limitType, context)
        }
        _activeLimitPopup.value = null
    }

    fun syncFromProfile(
        userId: String,
        profile: UserProfile?,
        staffTier: StaffTier
    ) {
        val nowMonth = currentUtcMonthKey()
        val nowDay = currentUtcDayKey()
        val effTier = profile?.effectiveProTier(staffTier) ?: if (staffTier.isStaff()) ProTier.VIP_PRO else ProTier.FREE
        val profileName = profile?.displayName?.trim().orEmpty()
        if (profileName.isNotBlank()) {
            cachedDisplayName = profileName.take(40)
        }
        val remote = profile?.usageQuota.orEmpty()
        val remoteMonth = remote[KEY_MONTH] ?: 0L
        val remoteDay = remote[KEY_DAY] ?: 0L

        val remotePttMonth = if (remoteMonth == nowMonth) (remote[KEY_PTT_MONTH] ?: 0L).coerceAtLeast(0L) else 0L
        val remoteVoiceMonth = if (remoteMonth == nowMonth) (remote[KEY_VOICE_MONTH] ?: 0L).coerceAtLeast(0L) else 0L
        val remoteVideoMonth = if (remoteMonth == nowMonth) (remote[KEY_VIDEO_MONTH] ?: 0L).coerceAtLeast(0L) else 0L
        val remoteVoiceDay = if (remoteDay == nowDay) (remote[KEY_VOICE_DAY] ?: 0L).coerceAtLeast(0L) else 0L
        val remoteVideoDay = if (remoteDay == nowDay) (remote[KEY_VIDEO_DAY] ?: 0L).coerceAtLeast(0L) else 0L
        val remoteVoiceNotesMonth = if (remoteMonth == nowMonth) (remote[KEY_VOICE_NOTES_MONTH] ?: 0L).coerceAtLeast(0L).toInt() else 0
        val remoteAdoptionMask = (remote[KEY_FEATURE_ADOPTION_MASK] ?: 0L).coerceAtLeast(0L)

        val prev = _snapshot.value
        val sameUser = prev.userId == userId && userId.isNotBlank()
        if (!sameUser) {
            loggedTodayDocIds.clear()
            pendingFeatureAdoptionMask = 0L
        }
        val localPttMonth = if (sameUser && prev.monthKey == nowMonth) prev.pttMonthSec else 0L
        val localVoiceMonth = if (sameUser && prev.monthKey == nowMonth) prev.voiceMonthSec else 0L
        val localVideoMonth = if (sameUser && prev.monthKey == nowMonth) prev.videoMonthSec else 0L
        val localVoiceDay = if (sameUser && prev.dayKey == nowDay) prev.voiceDaySec else 0L
        val localVideoDay = if (sameUser && prev.dayKey == nowDay) prev.videoDaySec else 0L
        val localVoiceNotesMonth = if (sameUser && prev.monthKey == nowMonth) prev.voiceNotesMonthCount else 0
        val localAdoptionMask = (if (sameUser) prev.featureAdoptionMask else 0L) or pendingFeatureAdoptionMask
        val mergedAdoptionMask = remoteAdoptionMask or localAdoptionMask

        if (userId.isNotBlank() && profile != null) {
            hasSyncedRemoteForUserId = userId
        }
        val remoteBonusPtt = (profile?.bonusPttSeconds ?: 0L).coerceAtLeast(0L)
        val remoteBonusVoice = (profile?.bonusVoiceSeconds ?: 0L).coerceAtLeast(0L)
        val mergedBonusPtt = if (sameUser && hasDirtyBonusMinutes) minOf(prev.bonusPttSec, remoteBonusPtt) else remoteBonusPtt
        val mergedBonusVoice = if (sameUser && hasDirtyBonusMinutes) minOf(prev.bonusVoiceSec, remoteBonusVoice) else remoteBonusVoice

        _snapshot.value = UsageQuotaSnapshot(
            userId = userId,
            proTier = effTier,
            staffTier = staffTier,
            monthKey = nowMonth,
            dayKey = nowDay,
            pttMonthSec = maxOf(remotePttMonth, localPttMonth),
            voiceDaySec = maxOf(remoteVoiceDay, localVoiceDay),
            voiceMonthSec = maxOf(remoteVoiceMonth, localVoiceMonth),
            videoDaySec = maxOf(remoteVideoDay, localVideoDay),
            videoMonthSec = maxOf(remoteVideoMonth, localVideoMonth),
            voiceNotesMonthCount = maxOf(remoteVoiceNotesMonth, localVoiceNotesMonth),
            unlimitedPttUntilMs = profile?.unlimitedPttUntilMillis() ?: 0L,
            unlimitedVoiceUntilMs = profile?.unlimitedVoiceUntilMillis() ?: 0L,
            unlimitedVideoUntilMs = profile?.unlimitedVideoUntilMillis() ?: 0L,
            bonusPttSec = mergedBonusPtt,
            bonusVoiceSec = mergedBonusVoice,
            featureAdoptionMask = mergedAdoptionMask
        )
        if (mergedAdoptionMask != remoteAdoptionMask && userId.isNotBlank() && profile != null) {
            hasDirtyUsage = true
            flushNow()
        }
    }

    /**
     * Records lifetime adoption of a major app feature in `users/{uid}.usageQuota.featureAdoptionMask`
     * so the Admin Console Feature Adoption Meter reflects real usage across devices.
     */
    fun recordFeatureAdopted(featureBit: Long, context: Context? = null) {
        if (featureBit == 0L) return
        if (context != null && cachedAppContext == null) {
            cachedAppContext = context.applicationContext
        }
        val uid = Firebase.auth.currentUser?.uid.orEmpty()
        if (uid.isBlank()) return
        pendingFeatureAdoptionMask = pendingFeatureAdoptionMask or featureBit
        val cur = _snapshot.value
        val currentMask = if (cur.userId == uid || cur.userId.isBlank()) cur.featureAdoptionMask else 0L
        if ((currentMask and featureBit) == featureBit) return
        val updatedMask = currentMask or featureBit
        _snapshot.value = cur.copy(
            userId = cur.userId.ifBlank { uid },
            monthKey = if (cur.monthKey > 0L) cur.monthKey else currentUtcMonthKey(),
            dayKey = if (cur.dayKey > 0L) cur.dayKey else currentUtcDayKey(),
            featureAdoptionMask = updatedMask
        )
        hasDirtyUsage = true
        flushNow()
    }

    fun setRoomMicActive(active: Boolean) {
        val wasActive = isRoomMicActiveFlag
        isRoomMicActiveFlag = active
        if (wasActive && !active && hasDirtyUsage) {
            flushNow()
        }
    }

    /**
     * Immediately credits recorded PTT voice clips (or short PTT transmissions) to the current
     * user's monthly PTT usage and flushes to Firestore so Activity Peek stays accurate.
     */
    fun recordPttSeconds(seconds: Long, context: Context? = null) {
        val addSec = seconds.coerceIn(1L, 300L)
        context?.applicationContext?.let { cachedAppContext = it }
        val uid = Firebase.auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: _snapshot.value.userId
        if (uid.isBlank()) return
        val snap = rolledOverSnapshot()
        val base = if (snap.userId == uid) snap else snap.copy(userId = uid)
        _snapshot.value = base.copy(pttMonthSec = base.pttMonthSec + addSec)
        hasDirtyUsage = true
        flushNow()
    }

    /**
     * Checks whether the current user is within their monthly voice note send limit:
     * - Free: max 1,000 voice notes/month (15s max)
     * - VOX Pro: Unlimited voice notes (1m max)
     * - VIP Pro / Business: Unlimited voice notes (2m max)
     * - Staff & Admins: Unlimited
     */
    fun canSendVoiceNote(triggerPrompt: Boolean = false): Pair<Boolean, String?> {
        val snap = rolledOverSnapshot()
        if (snap.isUnlimitedStaff) return true to null
        val monthlyLimit = snap.voiceNotesMonthlyLimit ?: return true to null
        if (snap.voiceNotesMonthCount >= monthlyLimit) {
            if (triggerPrompt) {
                recordAndPromptLimitHit(
                    limitType = UsageLimitType.VOICE_NOTE_MONTHLY,
                    showPopup = true,
                    customUsed = snap.voiceNotesMonthCount.toLong(),
                    customLimit = monthlyLimit.toLong()
                )
            }
            val upgradeHint = if (snap.proTier == ProTier.FREE) {
                "Upgrade to VOX Pro (\$7.99/mo) for 1-minute unlimited voice notes, or VIP Pro (\$15.99/mo) for 2-minute unlimited voice notes!"
            } else {
                "Upgrade to VIP Pro (\$15.99/mo) for 2-minute voice notes & unlimited monthly voice notes!"
            }
            return false to "${snap.proTier.label} monthly voice note limit reached ($monthlyLimit voice notes/month). $upgradeHint"
        }
        return true to null
    }

    /**
     * Increments the current user's monthly sent voice note count and persists immediately
     * to Firestore `users/{uid}.usageQuota` so quotas survive reinstalls & device switches.
     */
    fun recordVoiceNoteSent(context: Context? = null) {
        context?.applicationContext?.let { cachedAppContext = it }
        val uid = Firebase.auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: _snapshot.value.userId
        if (uid.isBlank()) return
        val snap = rolledOverSnapshot()
        val base = if (snap.userId == uid) snap else snap.copy(userId = uid)
        _snapshot.value = base.copy(voiceNotesMonthCount = base.voiceNotesMonthCount + 1)
        hasDirtyUsage = true
        flushNow()
    }

    fun hasHdMediaPriority(): Boolean = _snapshot.value.hasHdMediaPriority

    fun canUsePttLive(triggerPrompt: Boolean = false): Pair<Boolean, String?> {
        val snap = rolledOverSnapshot()
        if (snap.isUnlimitedStaff) return true to null
        val limitMin = snap.pttMonthlyLimitMin ?: return true to null
        if (snap.pttMonthSec >= limitMin * 60L) {
            if (snap.bonusPttSec > 0L) return true to null
            if (triggerPrompt) {
                recordAndPromptLimitHit(
                    limitType = UsageLimitType.PTT_MONTHLY,
                    showPopup = true,
                    customUsed = snap.pttMonthUsedMin.toLong(),
                    customLimit = limitMin.toLong()
                )
            }
            return false to "PTT Live limit reached ($limitMin min/month). Buy a PTT Minutes pack or upgrade to VOX Pro!"
        }
        return true to null
    }

    fun canUseVoiceCall(triggerPrompt: Boolean = false): Pair<Boolean, String?> {
        val snap = rolledOverSnapshot()
        if (snap.isUnlimitedStaff) return true to null
        val dayLimit = snap.voiceDailyLimitMin
        if (dayLimit != null && snap.voiceDaySec >= dayLimit * 60L) {
            if (snap.bonusVoiceSec > 0L) return true to null
            if (triggerPrompt) {
                recordAndPromptLimitHit(
                    limitType = UsageLimitType.VOICE_DAILY,
                    showPopup = true,
                    customUsed = snap.voiceDayUsedMin.toLong(),
                    customLimit = dayLimit.toLong()
                )
            }
            val upgradeHint = if (snap.proTier == ProTier.FREE) {
                "Buy Voice Call minutes or upgrade to VOX Pro (\$7.99/mo) / VIP Pro (\$15.99/mo)!"
            } else {
                "Buy Voice Call minutes or upgrade to VIP Pro (\$15.99/mo) for unlimited voice calls!"
            }
            return false to "${snap.proTier.label} daily voice call limit reached ($dayLimit min/day). $upgradeHint"
        }
        val monthLimit = snap.voiceMonthlyLimitMin
        if (monthLimit != null && snap.voiceMonthSec >= monthLimit * 60L) {
            if (snap.bonusVoiceSec > 0L) return true to null
            if (triggerPrompt) {
                recordAndPromptLimitHit(
                    limitType = UsageLimitType.VOICE_MONTHLY,
                    showPopup = true,
                    customUsed = snap.voiceMonthUsedMin.toLong(),
                    customLimit = monthLimit.toLong()
                )
            }
            val upgradeHint = if (snap.proTier == ProTier.FREE) {
                "Buy Voice Call minutes or upgrade to VOX Pro (\$7.99/mo) / VIP Pro (\$15.99/mo)!"
            } else {
                "Buy Voice Call minutes or upgrade to VIP Pro (\$15.99/mo) for unlimited voice calls!"
            }
            return false to "${snap.proTier.label} monthly voice call limit reached ($monthLimit min/month). $upgradeHint"
        }
        return true to null
    }

    fun canUseVideoCall(triggerPrompt: Boolean = false): Pair<Boolean, String?> {
        val snap = rolledOverSnapshot()
        if (snap.isUnlimitedStaff) return true to null
        val dayLimit = snap.videoDailyLimitMin
        if (dayLimit != null && snap.videoDaySec >= dayLimit * 60L) {
            if (triggerPrompt) {
                recordAndPromptLimitHit(
                    limitType = UsageLimitType.VIDEO_DAILY,
                    showPopup = true,
                    customUsed = snap.videoDayUsedMin.toLong(),
                    customLimit = dayLimit.toLong()
                )
            }
            return false to "Free daily video call limit reached ($dayLimit min/day). Upgrade to VOX Pro (\$7.99/mo) for 120 min/month or VIP Pro (\$15.99/mo) for 500 min/month!"
        }
        val monthLimit = snap.videoMonthlyLimitMin
        if (monthLimit != null && snap.videoMonthSec >= monthLimit * 60L) {
            if (triggerPrompt) {
                recordAndPromptLimitHit(
                    limitType = UsageLimitType.VIDEO_MONTHLY,
                    showPopup = true,
                    customUsed = snap.videoMonthUsedMin.toLong(),
                    customLimit = monthLimit.toLong()
                )
            }
            val upgradeHint = if (snap.proTier == ProTier.VIP_PRO) {
                "Your monthly 500-minute video allowance resets on the 1st of next month."
            } else {
                "Upgrade to VIP Pro (\$15.99/mo) for 500 min/month + HD video priority!"
            }
            return false to "${snap.proTier.label} monthly video call limit reached ($monthLimit min/month). $upgradeHint"
        }
        return true to null
    }

    /**
     * Logs a deterministic daily limit hit (`usageLimitHits/{uid}_{limitType}_{YYYY-MM-DD}`) once per
     * user, per limit type, per UTC day for Admin analytics, and optionally displays an instant-conversion
     * upgrade popup explaining the exact cap hit with a direct Upgrade CTA.
     */
    fun recordAndPromptLimitHit(
        limitType: UsageLimitType,
        context: Context? = cachedAppContext,
        showPopup: Boolean = true,
        customUsed: Long? = null,
        customLimit: Long? = null
    ) {
        val snap = rolledOverSnapshot()
        if (snap.isUnlimitedStaff) return

        val prompt = buildLimitHitPrompt(
            limitType = limitType,
            snap = snap,
            customUsed = customUsed,
            customLimit = customLimit
        )
        if (showPopup && !isPopupSuppressedFor(limitType, context)) {
            _activeLimitPopup.value = prompt
        }

        val ctx = context?.applicationContext ?: cachedAppContext ?: return
        val uid = Firebase.auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: snap.userId
        if (uid.isBlank()) return

        val dateKey = currentUtcDateString()
        val docId = "${uid}_${limitType.name}_${dateKey}"
        if (!loggedTodayDocIds.add(docId)) {
            return // Already logged this exact user + limitType + day in this session
        }

        val usedValue = (customUsed ?: defaultUsedValue(limitType, snap)).coerceAtLeast(0L)
        val limitValue = (customLimit ?: defaultLimitValue(limitType, snap)).coerceAtLeast(0L)
        val safeName = cachedDisplayName.trim().ifBlank {
            Firebase.auth.currentUser?.displayName?.trim().orEmpty().ifBlank { "VOX User" }
        }.take(40)
        val safeTier = when (snap.proTier) {
            ProTier.FREE, ProTier.PRO, ProTier.VIP_PRO, ProTier.BUSINESS -> snap.proTier.name
        }

        val payload = hashMapOf<String, Any>(
            "userId" to uid,
            "displayName" to safeName,
            "proTier" to safeTier,
            "limitType" to limitType.name,
            "dateKey" to dateKey,
            "limitLabel" to prompt.limitLabel.take(60).ifBlank { limitType.shortLabel },
            "usedMinutes" to usedValue,
            "limitMinutes" to limitValue,
            "createdAt" to FieldValue.serverTimestamp()
        )

        scope.launch(Dispatchers.IO) {
            runCatching {
                val dbId = ctx.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                // Create-only Firestore rule guarantees strictly 1 document per user + limitType + day
                db.collection("usageLimitHits").document(docId).set(payload).await()
            }.onFailure { err ->
                // PERMISSION_DENIED is expected when this user already hit the same limit earlier today
                // (e.g. after an app restart), because updates are blocked by create-only rules.
                Log.d(TAG, "usageLimitHits write skipped/already logged for $docId: ${err.message}")
            }
        }
    }

    private fun defaultUsedValue(limitType: UsageLimitType, snap: UsageQuotaSnapshot): Long = when (limitType) {
        UsageLimitType.PTT_MONTHLY -> snap.pttMonthUsedMin.toLong()
        UsageLimitType.VOICE_NOTE_MONTHLY -> snap.voiceNotesMonthCount.toLong()
        UsageLimitType.VOICE_DAILY -> snap.voiceDayUsedMin.toLong()
        UsageLimitType.VOICE_MONTHLY -> snap.voiceMonthUsedMin.toLong()
        UsageLimitType.VIDEO_DAILY -> snap.videoDayUsedMin.toLong()
        UsageLimitType.VIDEO_MONTHLY -> snap.videoMonthUsedMin.toLong()
        UsageLimitType.STORIES_WEEKLY -> 3L
        UsageLimitType.CUSTOM_THEME -> 0L
        UsageLimitType.SAVED_MEDIA_TOTAL -> 15L
    }

    private fun defaultLimitValue(limitType: UsageLimitType, snap: UsageQuotaSnapshot): Long = when (limitType) {
        UsageLimitType.PTT_MONTHLY -> (snap.pttMonthlyLimitMin ?: 1000).toLong()
        UsageLimitType.VOICE_NOTE_MONTHLY -> (snap.voiceNotesMonthlyLimit ?: 1000).toLong()
        UsageLimitType.VOICE_DAILY -> (snap.voiceDailyLimitMin ?: 30).toLong()
        UsageLimitType.VOICE_MONTHLY -> (snap.voiceMonthlyLimitMin ?: 150).toLong()
        UsageLimitType.VIDEO_DAILY -> (snap.videoDailyLimitMin ?: 15).toLong()
        UsageLimitType.VIDEO_MONTHLY -> (snap.videoMonthlyLimitMin ?: 120).toLong()
        UsageLimitType.STORIES_WEEKLY -> 3L
        UsageLimitType.CUSTOM_THEME -> 0L
        UsageLimitType.SAVED_MEDIA_TOTAL -> 15L
    }

    private fun buildLimitHitPrompt(
        limitType: UsageLimitType,
        snap: UsageQuotaSnapshot,
        customUsed: Long?,
        customLimit: Long?
    ): UsageLimitHitPrompt {
        val tier = snap.proTier
        val used = (customUsed ?: defaultUsedValue(limitType, snap)).coerceAtLeast(0L)
        val limit = (customLimit ?: defaultLimitValue(limitType, snap)).coerceAtLeast(0L)

        return when (limitType) {
            UsageLimitType.PTT_MONTHLY -> UsageLimitHitPrompt(
                limitType = limitType,
                currentTier = tier,
                recommendedTier = ProTier.PRO,
                title = "PTT Live Monthly Limit Reached",
                explanation = "You've used all $limit minutes of Free PTT Live walkie-talkie audio this month. Upgrade to VOX Pro for unlimited PTT Live anytime, even on your lock screen.",
                upgradeBenefits = listOf(
                    "Unlimited PTT Live walkie-talkie minutes",
                    "60 min/day (600 min/month) phone voice calls",
                    "120 min/month video calls + Unlimited Stories",
                    "Custom app themes & lock-screen backgrounds"
                ),
                usageBadgeText = "$used / $limit min this month",
                limitLabel = "$limit min/month"
            )
            UsageLimitType.VOICE_NOTE_MONTHLY -> {
                val upgradeTo = if (tier == ProTier.FREE) ProTier.PRO else ProTier.VIP_PRO
                val title = if (tier == ProTier.FREE) {
                    "Monthly Voice Note Limit Reached"
                } else {
                    "VOX Pro Voice Note Limit Reached"
                }
                val explanation = if (tier == ProTier.FREE) {
                    "You've sent all $limit Free voice notes (15s max) this month. Upgrade to VOX Pro for 1-minute unlimited voice notes, or VIP Pro for 2-minute unlimited voice notes."
                } else {
                    "You've reached your monthly voice note limit. Upgrade to VIP Pro for 2-minute voice notes and unlimited monthly voice notes."
                }
                val benefits = if (upgradeTo == ProTier.PRO) {
                    listOf(
                        "1-minute voice notes & Unlimited voice notes/month",
                        "Unlimited PTT Live walkie-talkie minutes",
                        "600 min/month voice calls + 120 min/month video",
                        "Or go VIP Pro for 2-minute unlimited voice notes & purple VIP badge"
                    )
                } else {
                    listOf(
                        "2-minute voice notes & Unlimited voice notes/month",
                        "Unlimited PTT Live & Phone Voice Calls",
                        "500 min/month video calls + HD video/audio priority",
                        "Exclusive purple VIP username & VIP profile badge"
                    )
                }
                UsageLimitHitPrompt(
                    limitType = limitType,
                    currentTier = tier,
                    recommendedTier = upgradeTo,
                    title = title,
                    explanation = explanation,
                    upgradeBenefits = benefits,
                    usageBadgeText = "$used / $limit voice notes",
                    limitLabel = "$limit voice notes/month"
                )
            }
            UsageLimitType.VOICE_DAILY -> {
                val upgradeTo = if (tier == ProTier.FREE) ProTier.PRO else ProTier.VIP_PRO
                val title = if (tier == ProTier.FREE) "Daily Voice Call Limit Reached" else "VOX Pro Daily Voice Cap Reached"
                val explanation = if (tier == ProTier.FREE) {
                    "You've reached your Free limit of $limit voice call minutes today. Upgrade to VOX Pro for 60 min/day (600 min/mo) or VIP Pro for unlimited calling."
                } else {
                    "You've reached your VOX Pro daily voice cap of $limit minutes today. Upgrade to VIP Pro for truly unlimited phone voice calls and HD audio priority."
                }
                val benefits = if (upgradeTo == ProTier.PRO) {
                    listOf(
                        "2x daily calling: 60 min/day (600 min/month)",
                        "Unlimited PTT Live walkie-talkie minutes",
                        "120 min/month video calls + Unlimited Stories",
                        "Custom app themes & lock-screen backgrounds"
                    )
                } else {
                    listOf(
                        "Unlimited Phone Voice Calls (no daily or monthly cap)",
                        "Unlimited PTT Live walkie-talkie minutes",
                        "500 min/month video calls + HD video/audio priority",
                        "Exclusive VIP Pro profile badge"
                    )
                }
                UsageLimitHitPrompt(
                    limitType = limitType,
                    currentTier = tier,
                    recommendedTier = upgradeTo,
                    title = title,
                    explanation = explanation,
                    upgradeBenefits = benefits,
                    usageBadgeText = "$used / $limit min today",
                    limitLabel = "$limit min/day"
                )
            }
            UsageLimitType.VOICE_MONTHLY -> {
                val upgradeTo = if (tier == ProTier.FREE) ProTier.PRO else ProTier.VIP_PRO
                val explanation = if (tier == ProTier.FREE) {
                    "You've used all $limit Free voice call minutes this month. Upgrade to VOX Pro for 600 min/month or VIP Pro for unlimited calling."
                } else {
                    "You've used all $limit VOX Pro voice call minutes this month. Upgrade to VIP Pro for unlimited voice calls every day."
                }
                val benefits = if (upgradeTo == ProTier.PRO) {
                    listOf(
                        "4x monthly calling: 600 min/month (60 min/day)",
                        "Unlimited PTT Live walkie-talkie minutes",
                        "120 min/month video calls + Unlimited Stories",
                        "Custom app themes & lock-screen backgrounds"
                    )
                } else {
                    listOf(
                        "Unlimited Phone Voice Calls every month",
                        "Unlimited PTT Live walkie-talkie minutes",
                        "500 min/month video calls + HD video/audio priority",
                        "Exclusive VIP Pro profile badge"
                    )
                }
                UsageLimitHitPrompt(
                    limitType = limitType,
                    currentTier = tier,
                    recommendedTier = upgradeTo,
                    title = "Monthly Voice Call Limit Reached",
                    explanation = explanation,
                    upgradeBenefits = benefits,
                    usageBadgeText = "$used / $limit min this month",
                    limitLabel = "$limit min/month"
                )
            }
            UsageLimitType.VIDEO_DAILY -> UsageLimitHitPrompt(
                limitType = limitType,
                currentTier = tier,
                recommendedTier = ProTier.PRO,
                title = "Daily Video Call Limit Reached",
                explanation = "You've used all $limit minutes of Free video calls today. Upgrade to VOX Pro for 120 min/month (no daily cutoff) or VIP Pro for 500 min/month in HD.",
                upgradeBenefits = listOf(
                    "120 min/month video calls with no daily cutoff",
                    "Unlimited PTT Live + 600 min/month voice calls",
                    "Unlimited Stories & custom app themes",
                    "Or go VIP Pro for 500 min/month + HD video priority"
                ),
                usageBadgeText = "$used / $limit min today",
                limitLabel = "$limit min/day"
            )
            UsageLimitType.VIDEO_MONTHLY -> {
                val isAlreadyVip = tier == ProTier.VIP_PRO
                val upgradeTo = if (isAlreadyVip) null else ProTier.VIP_PRO
                val explanation = if (isAlreadyVip) {
                    "You've used all $limit minutes of VIP Pro HD video calls this month. Your 500-minute monthly allowance automatically resets on the 1st of next month."
                } else {
                    "You've used all $limit minutes of VOX Pro video calls this month. Upgrade to VIP Pro for 500 min/month with HD video & audio priority."
                }
                val benefits = if (isAlreadyVip) {
                    listOf(
                        "Your PTT Live & Phone Voice Calls remain unlimited",
                        "500 min/month HD video resets on the 1st of next month"
                    )
                } else {
                    listOf(
                        "Over 4x more video: 500 min/month video calls",
                        "HD 720p video & high-bitrate audio priority",
                        "Unlimited PTT Live & Phone Voice Calls",
                        "Exclusive VIP Pro profile badge"
                    )
                }
                UsageLimitHitPrompt(
                    limitType = limitType,
                    currentTier = tier,
                    recommendedTier = upgradeTo,
                    title = "Monthly Video Call Limit Reached",
                    explanation = explanation,
                    upgradeBenefits = benefits,
                    usageBadgeText = "$used / $limit min this month",
                    limitLabel = "$limit min/month"
                )
            }
            UsageLimitType.STORIES_WEEKLY -> UsageLimitHitPrompt(
                limitType = limitType,
                currentTier = tier,
                recommendedTier = ProTier.PRO,
                title = "Weekly Story Limit Reached",
                explanation = "Free accounts include 3 Story posts per week. Upgrade to VOX Pro to post Unlimited Stories and share moments anytime.",
                upgradeBenefits = listOf(
                    "Unlimited Story posts every week",
                    "Unlimited PTT Live walkie-talkie minutes",
                    "600 min/month voice calls + 120 min/month video",
                    "Custom app themes & lock-screen backgrounds"
                ),
                usageBadgeText = "3 / 3 Stories this week",
                limitLabel = "3 Stories/week"
            )
            UsageLimitType.CUSTOM_THEME -> UsageLimitHitPrompt(
                limitType = limitType,
                currentTier = tier,
                recommendedTier = ProTier.PRO,
                title = "Custom App Themes Are VOX Pro",
                explanation = "Personalize VOX with vibrant custom app color themes and custom lock-screen backgrounds by upgrading to VOX Pro.",
                upgradeBenefits = listOf(
                    "Unlock all custom app color themes",
                    "Custom lock-screen background photos",
                    "Unlimited PTT Live + Unlimited Stories",
                    "600 min/month voice calls + 120 min/month video"
                ),
                usageBadgeText = "VOX Pro Feature",
                limitLabel = "VOX Pro Feature"
            )
            UsageLimitType.SAVED_MEDIA_TOTAL -> UsageLimitHitPrompt(
                limitType = limitType,
                currentTier = tier,
                recommendedTier = ProTier.PRO,
                title = "Saved Photo & Video Limit Reached",
                explanation = "Free accounts can save up to $limit photos and videos across chats (saved text messages are always unlimited). Upgrade to VOX Pro or VIP Pro to save unlimited photos and videos in chat forever.",
                upgradeBenefits = listOf(
                    "Unlimited saved photos, videos & messages in every DM",
                    "Unlimited PTT Live walkie-talkie minutes",
                    "600 min/month voice calls + 120 min/month video",
                    "Or go VIP Pro for 500 min/month HD video & unlimited voice"
                ),
                usageBadgeText = "$used / $limit saved media",
                limitLabel = "$limit saved photos/videos"
            )
        }
    }

    fun startMetering(context: Context) {
        val appContext = context.applicationContext
        cachedAppContext = appContext
        if (tickerJob?.isActive == true) return
        tickerJob = scope.launch {
            while (isActive) {
                delay(TICK_SECONDS * 1_000L)
                tickOnce(appContext)
            }
        }
    }

    fun stopMetering() {
        tickerJob?.cancel()
        tickerJob = null
        flushNow()
    }

    private fun rolledOverSnapshot(): UsageQuotaSnapshot {
        val nowMonth = currentUtcMonthKey()
        val nowDay = currentUtcDayKey()
        val cur = _snapshot.value
        if (cur.monthKey == nowMonth && cur.dayKey == nowDay) return cur
        if (cur.dayKey != nowDay) {
            loggedTodayDocIds.clear()
        }
        val updated = cur.copy(
            monthKey = nowMonth,
            dayKey = nowDay,
            pttMonthSec = if (cur.monthKey == nowMonth) cur.pttMonthSec else 0L,
            voiceMonthSec = if (cur.monthKey == nowMonth) cur.voiceMonthSec else 0L,
            videoMonthSec = if (cur.monthKey == nowMonth) cur.videoMonthSec else 0L,
            voiceDaySec = if (cur.dayKey == nowDay) cur.voiceDaySec else 0L,
            videoDaySec = if (cur.dayKey == nowDay) cur.videoDaySec else 0L,
            voiceNotesMonthCount = if (cur.monthKey == nowMonth) cur.voiceNotesMonthCount else 0
        )
        _snapshot.value = updated
        return updated
    }

    private fun tickOnce(appContext: Context) {
        val authUid = Firebase.auth.currentUser?.uid?.takeIf { it.isNotBlank() }
        val baseSnap = rolledOverSnapshot()
        val snap = when {
            baseSnap.userId.isNotBlank() -> baseSnap
            !authUid.isNullOrBlank() -> baseSnap.copy(userId = authUid).also { _snapshot.value = it }
            else -> return
        }

        val pttSpeakingNow = LivePttSessionManager.isTransmitting.value ||
            !LivePttSessionManager.remoteSpeakingName.value.isNullOrBlank() ||
            LivePttSessionManager.activePttSessions.value.any { !it.remoteSpeakerName.isNullOrBlank() }
        val pttActive = (
            pttSpeakingNow &&
                !LivePttSessionManager.isAllPttPausedForVoiceCall.value &&
                !PrivateVoiceCallSessionManager.isVoiceCallActive.value
            ) || isRoomMicActiveFlag

        val voiceActive = PrivateVoiceCallSessionManager.isVoiceCallActive.value &&
            PrivateVoiceCallSessionManager.isConnected.value

        val videoActive = PrivateVoiceCallSessionManager.isConnected.value &&
            (PrivateVoiceCallSessionManager.isCamActive.value ||
                PrivateVoiceCallSessionManager.remoteVideoTracks.value.isNotEmpty())

        if (!pttActive && !voiceActive && !videoActive) {
            if (hasDirtyUsage) {
                flushNow()
            }
            return
        }

        val pttOverTierCap = snap.pttMonthlyLimitMin?.let { snap.pttMonthSec >= it * 60L } ?: false
        val voiceOverTierCap = (snap.voiceDailyLimitMin?.let { snap.voiceDaySec >= it * 60L } ?: false) ||
            (snap.voiceMonthlyLimitMin?.let { snap.voiceMonthSec >= it * 60L } ?: false)

        var nextBonusPtt = snap.bonusPttSec
        var nextBonusVoice = snap.bonusVoiceSec
        val nextPttMonth = if (pttActive) {
            if (!snap.isUnlimitedStaff && pttOverTierCap && nextBonusPtt > 0L) {
                nextBonusPtt = (nextBonusPtt - TICK_SECONDS).coerceAtLeast(0L)
                hasDirtyBonusMinutes = true
                snap.pttMonthSec
            } else {
                snap.pttMonthSec + TICK_SECONDS
            }
        } else {
            snap.pttMonthSec
        }
        val nextVoiceDay: Long
        val nextVoiceMonth: Long
        if (voiceActive) {
            if (!snap.isUnlimitedStaff && voiceOverTierCap && nextBonusVoice > 0L) {
                nextBonusVoice = (nextBonusVoice - TICK_SECONDS).coerceAtLeast(0L)
                hasDirtyBonusMinutes = true
                nextVoiceDay = snap.voiceDaySec
                nextVoiceMonth = snap.voiceMonthSec
            } else {
                nextVoiceDay = snap.voiceDaySec + TICK_SECONDS
                nextVoiceMonth = snap.voiceMonthSec + TICK_SECONDS
            }
        } else {
            nextVoiceDay = snap.voiceDaySec
            nextVoiceMonth = snap.voiceMonthSec
        }
        val nextVideoDay = if (videoActive) snap.videoDaySec + TICK_SECONDS else snap.videoDaySec
        val nextVideoMonth = if (videoActive) snap.videoMonthSec + TICK_SECONDS else snap.videoMonthSec

        val updated = snap.copy(
            pttMonthSec = nextPttMonth,
            voiceDaySec = nextVoiceDay,
            voiceMonthSec = nextVoiceMonth,
            videoDaySec = nextVideoDay,
            videoMonthSec = nextVideoMonth,
            bonusPttSec = nextBonusPtt,
            bonusVoiceSec = nextBonusVoice
        )
        _snapshot.value = updated
        hasDirtyUsage = true
        ticksSinceFlush++

        var hitLimit = false

        // Staff/Admin accounts still record real usage metrics above, but never hit tier caps.
        if (!updated.isUnlimitedStaff) {
            if (pttActive) {
                val (ok, reason) = canUsePttLive(triggerPrompt = true)
                if (!ok) {
                    hitLimit = true
                    LivePttSessionManager.disconnect(appContext)
                    _quotaExceededEvents.tryEmit(reason ?: "PTT Live monthly limit reached.")
                }
            }

            if (voiceActive) {
                val (ok, reason) = canUseVoiceCall(triggerPrompt = true)
                if (!ok) {
                    hitLimit = true
                    PrivateVoiceCallSessionManager.endAnyActiveCall(appContext)
                    _quotaExceededEvents.tryEmit(reason ?: "Voice call limit reached.")
                }
            }

            if (videoActive && PrivateVoiceCallSessionManager.isConnected.value) {
                val (ok, reason) = canUseVideoCall(triggerPrompt = true)
                if (!ok) {
                    hitLimit = true
                    val activeTid = PrivateVoiceCallSessionManager.activeThreadId.value
                    if (!activeTid.isNullOrBlank() && PrivateVoiceCallSessionManager.isCamActive.value) {
                        scope.launch {
                            PrivateVoiceCallSessionManager.setCameraEnabled(appContext, activeTid, false)
                        }
                    }
                    if (!PrivateVoiceCallSessionManager.isExplicitVoiceCall.value) {
                        PrivateVoiceCallSessionManager.endAnyActiveCall(appContext)
                    }
                    _quotaExceededEvents.tryEmit(reason ?: "Video call limit reached.")
                }
            }
        }

        if (hitLimit || ticksSinceFlush >= FLUSH_INTERVAL_TICKS) {
            flushNow()
        }
    }

    fun flushNow() {
        val ctx = cachedAppContext ?: return
        val snap = _snapshot.value
        val uid = Firebase.auth.currentUser?.uid
        if (uid.isNullOrBlank() || !hasDirtyUsage) return
        if (snap.userId.isNotBlank() && snap.userId != uid) return
        val localSnap = snap
        hasDirtyUsage = false
        ticksSinceFlush = 0
        scope.launch(Dispatchers.IO) {
            runCatching {
                val dbId = ctx.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                val userRef = db.collection("users").document(uid)
                val nowMonthKey = currentUtcMonthKey()
                val nowDayKey = currentUtcDayKey()
                var mergedPttMonth = if (localSnap.monthKey == nowMonthKey) localSnap.pttMonthSec else 0L
                var mergedVoiceDay = if (localSnap.dayKey == nowDayKey) localSnap.voiceDaySec else 0L
                var mergedVoiceMonth = if (localSnap.monthKey == nowMonthKey) localSnap.voiceMonthSec else 0L
                var mergedVideoDay = if (localSnap.dayKey == nowDayKey) localSnap.videoDaySec else 0L
                var mergedVideoMonth = if (localSnap.monthKey == nowMonthKey) localSnap.videoMonthSec else 0L
                var mergedVoiceNotesMonth = if (localSnap.monthKey == nowMonthKey) localSnap.voiceNotesMonthCount.toLong() else 0L
                var mergedAdoptionMask = localSnap.featureAdoptionMask or pendingFeatureAdoptionMask

                // If we haven't synced this user's remote usageQuota yet (e.g. LockScreen launch),
                // read existing totals first so we never overwrite previously recorded minutes/counts.
                if (hasSyncedRemoteForUserId != uid) {
                    val existingDoc = runCatching { userRef.get().await() }.getOrNull()
                    val existingProfile = existingDoc?.toObject(UserProfile::class.java)
                    val remote = existingProfile?.usageQuota.orEmpty()
                    val remoteMonth = remote[KEY_MONTH] ?: 0L
                    val remoteDay = remote[KEY_DAY] ?: 0L
                    mergedAdoptionMask = mergedAdoptionMask or (remote[KEY_FEATURE_ADOPTION_MASK] ?: 0L).coerceAtLeast(0L)
                    if (remoteMonth == nowMonthKey) {
                        mergedPttMonth = maxOf(mergedPttMonth, (remote[KEY_PTT_MONTH] ?: 0L) + mergedPttMonth)
                        mergedVoiceMonth = maxOf(mergedVoiceMonth, (remote[KEY_VOICE_MONTH] ?: 0L) + mergedVoiceMonth)
                        mergedVideoMonth = maxOf(mergedVideoMonth, (remote[KEY_VIDEO_MONTH] ?: 0L) + mergedVideoMonth)
                        mergedVoiceNotesMonth = maxOf(
                            mergedVoiceNotesMonth,
                            (remote[KEY_VOICE_NOTES_MONTH] ?: 0L) + mergedVoiceNotesMonth
                        )
                    }
                    if (remoteDay == nowDayKey) {
                        mergedVoiceDay = maxOf(mergedVoiceDay, (remote[KEY_VOICE_DAY] ?: 0L) + mergedVoiceDay)
                        mergedVideoDay = maxOf(mergedVideoDay, (remote[KEY_VIDEO_DAY] ?: 0L) + mergedVideoDay)
                    }
                    hasSyncedRemoteForUserId = uid
                    _snapshot.value = _snapshot.value.copy(
                        userId = uid,
                        monthKey = nowMonthKey,
                        dayKey = nowDayKey,
                        pttMonthSec = maxOf(_snapshot.value.pttMonthSec, mergedPttMonth),
                        voiceDaySec = maxOf(_snapshot.value.voiceDaySec, mergedVoiceDay),
                        voiceMonthSec = maxOf(_snapshot.value.voiceMonthSec, mergedVoiceMonth),
                        videoDaySec = maxOf(_snapshot.value.videoDaySec, mergedVideoDay),
                        videoMonthSec = maxOf(_snapshot.value.videoMonthSec, mergedVideoMonth),
                        voiceNotesMonthCount = maxOf(_snapshot.value.voiceNotesMonthCount, mergedVoiceNotesMonth.toInt()),
                        featureAdoptionMask = _snapshot.value.featureAdoptionMask or mergedAdoptionMask
                    )
                }

                val payload = mapOf(
                    KEY_MONTH to nowMonthKey,
                    KEY_DAY to nowDayKey,
                    KEY_PTT_MONTH to mergedPttMonth,
                    KEY_VOICE_DAY to mergedVoiceDay,
                    KEY_VOICE_MONTH to mergedVoiceMonth,
                    KEY_VIDEO_DAY to mergedVideoDay,
                    KEY_VIDEO_MONTH to mergedVideoMonth,
                    KEY_VOICE_NOTES_MONTH to mergedVoiceNotesMonth,
                    KEY_FEATURE_ADOPTION_MASK to mergedAdoptionMask
                )
                val updateMap = mutableMapOf<String, Any>(
                    "usageQuota" to payload,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (hasDirtyBonusMinutes) {
                    updateMap["bonusPttSeconds"] = localSnap.bonusPttSec.coerceAtLeast(0L)
                    updateMap["bonusVoiceSeconds"] = localSnap.bonusVoiceSec.coerceAtLeast(0L)
                    hasDirtyBonusMinutes = false
                }
                userRef.update(updateMap).await()
            }.onFailure { err ->
                hasDirtyUsage = true
                Log.w(TAG, "Failed to persist usageQuota: ${err.message}")
            }
        }
    }
}

