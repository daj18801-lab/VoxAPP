package com.example.notifications

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.text.TextUtils
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.media.VoiceNotePlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Payload for an incoming message banner from a DM currently pinned to Volume-Down
 * Voice-to-Text or Volume-Down PTT Voice Notes when the user is not in a live session
 * and not viewing that DM.
 */
data class VolVttIncomingDmBannerEvent(
    val threadId: String,
    val senderUserId: String,
    val senderName: String,
    val messageText: String,
    val avatarColorHex: String = "#0088FF",
    val messageKey: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val isVoiceNoteTarget: Boolean = false,
    val isVoiceNoteMessage: Boolean = false,
    val voiceNoteMessageId: String = "",
    val voiceNoteAudioBase64: String = "",
    val voiceNoteDurationSec: Long = 0L
) {
    fun hasPlayableVoiceNote(): Boolean = voiceNoteAudioBase64.isNotBlank()

    companion object {
        fun looksLikeVoiceNotePreview(preview: String): Boolean {
            val lower = preview.trim().lowercase()
            if (lower.isEmpty()) return false
            return lower.contains("voice note") ||
                lower.contains("voice clip") ||
                lower.contains("voice message") ||
                lower.contains("audio message") ||
                lower.contains("🎤")
        }

        fun extractDurationSecFromPreview(preview: String): Long {
            val minSecMatch = Regex("(\\d+):(\\d{2})").find(preview)
            if (minSecMatch != null) {
                val mins = minSecMatch.groupValues[1].toLongOrNull() ?: 0L
                val secs = minSecMatch.groupValues[2].toLongOrNull() ?: 0L
                return (mins * 60L + secs).coerceAtLeast(1L)
            }
            val secMatch = Regex("(\\d+)\\s*s\\b", RegexOption.IGNORE_CASE).find(preview)
            if (secMatch != null) {
                return (secMatch.groupValues[1].toLongOrNull() ?: 0L).coerceAtLeast(1L)
            }
            return 0L
        }

        fun formatDuration(durationSec: Long): String {
            val safe = durationSec.coerceAtLeast(0L)
            val mins = safe / 60L
            val secs = safe % 60L
            return "$mins:${secs.toString().padStart(2, '0')}"
        }
    }
}

/**
 * Displays a sleek, non-focus-stealing top floating message banner over other apps when:
 * - The app is in the background,
 * - The phone screen is ON and unlocked (never shown while screen is off or on lockscreen),
 * - Overlay permission (SYSTEM_ALERT_WINDOW) is granted,
 * - A message arrives from the DM currently selected for Volume-Down Voice-to-Text or Voice Notes.
 *
 * Supports inline voice-note playback right inside the banner when the incoming message is a
 * voice note, pausing auto-dismiss while audio is actively playing.
 */
object VolVttIncomingBannerOverlayManager {
    private const val TAG = "VolVttBannerOverlay"
    private const val AUTO_DISMISS_MS = 8_000L
    private const val POST_PLAYBACK_DISMISS_MS = 5_000L
    private const val COLOR_SNAP_BLUE = 0xFF0088FF.toInt()
    private const val COLOR_LIVE_CORAL = 0xFFEF4444.toInt()
    private const val COLOR_SAFETY_EMERALD = 0xFF10B981.toInt()
    private const val COLOR_CARD_BG = 0xF20F172A.toInt()
    private const val COLOR_TEXT_SECONDARY = 0xFFCBD5E1.toInt()
    private const val COLOR_TEXT_MUTED = 0xFF94A3B8.toInt()

    private val mainHandler = Handler(Looper.getMainLooper())
    private val overlayScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var appContextRef: Context? = null
    private var windowManager: WindowManager? = null
    private var bannerRootView: View? = null
    private var cardBgDrawable: GradientDrawable? = null
    private var avatarTextView: TextView? = null
    private var avatarBgDrawable: GradientDrawable? = null
    private var senderNameTextView: TextView? = null
    private var badgeTextView: TextView? = null
    private var badgeBgDrawable: GradientDrawable? = null
    private var messageBodyTextView: TextView? = null
    private var playVoiceNoteButton: TextView? = null
    private var playButtonBgDrawable: GradientDrawable? = null
    private var hintTextView: TextView? = null
    private var currentEvent: VolVttIncomingDmBannerEvent? = null
    private var screenOffReceiverRegistered: Boolean = false

    private var voicePlayer: VoiceNotePlayer? = null
    private var voicePlaybackObserverJob: Job? = null
    private var pendingAutoPlayMessageKey: String? = null
    private var isFetchingVoiceNote: Boolean = false

    private val autoDismissRunnable = Runnable {
        if (voicePlayer?.playingMessageId?.value == null && !isFetchingVoiceNote) {
            dismissOnMainThread()
        }
    }

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                dismissOnMainThread()
            }
        }
    }

    fun canShowOverlay(context: Context): Boolean {
        val appContext = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(appContext)) {
            return false
        }
        val pm = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val km = appContext.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isScreenOn = pm?.isInteractive != false
        val isLocked = km?.isKeyguardLocked == true || VoxStageNotificationState.isLockScreenOpen
        return isScreenOn && !isLocked
    }

    fun show(context: Context, event: VolVttIncomingDmBannerEvent): Boolean {
        val appContext = context.applicationContext
        if (!canShowOverlay(appContext)) return false
        if (VoxStageNotificationState.isAppInForeground) return false
        appContextRef = appContext
        mainHandler.post {
            showOnMainThread(appContext, event)
        }
        return true
    }

    /**
     * Enriches an already-visible overlay banner with fetched voice note audio payload without
     * resetting or flickering the banner. If the user already tapped Play, starts playback immediately.
     */
    fun updateVoiceNotePayload(context: Context, enriched: VolVttIncomingDmBannerEvent) {
        val appContext = context.applicationContext
        mainHandler.post {
            val active = currentEvent ?: return@post
            if (active.threadId == enriched.threadId && active.messageKey == enriched.messageKey) {
                currentEvent = enriched
                isFetchingVoiceNote = false
                bindEventContent(enriched)
                if (pendingAutoPlayMessageKey == enriched.messageKey && enriched.hasPlayableVoiceNote()) {
                    pendingAutoPlayMessageKey = null
                    togglePlayCurrentOverlayVoiceNote(appContext)
                }
            }
        }
    }

    fun dismiss() {
        mainHandler.post {
            dismissOnMainThread()
        }
    }

    private fun ensureVoicePlayer(appContext: Context): VoiceNotePlayer {
        val existing = voicePlayer
        if (existing != null) return existing
        val created = VoiceNotePlayer(appContext.applicationContext)
        voicePlayer = created
        voicePlaybackObserverJob?.cancel()
        voicePlaybackObserverJob = overlayScope.launch {
            var wasPlaying = false
            created.playingMessageId.collect { playingId ->
                val isNowPlaying = playingId != null
                if (isNowPlaying) {
                    mainHandler.removeCallbacks(autoDismissRunnable)
                } else if (wasPlaying && bannerRootView != null) {
                    mainHandler.removeCallbacks(autoDismissRunnable)
                    mainHandler.postDelayed(autoDismissRunnable, POST_PLAYBACK_DISMISS_MS)
                }
                wasPlaying = isNowPlaying
                currentEvent?.let { bindEventContent(it) }
            }
        }
        return created
    }

    private fun togglePlayCurrentOverlayVoiceNote(appContext: Context) {
        val event = currentEvent ?: return
        val player = ensureVoicePlayer(appContext)
        val playId = event.voiceNoteMessageId.ifBlank { event.messageKey }
        if (player.playingMessageId.value == playId) {
            player.stop()
            bindEventContent(event)
            return
        }
        if (event.hasPlayableVoiceNote()) {
            mainHandler.removeCallbacks(autoDismissRunnable)
            player.togglePlay(
                messageId = playId,
                audioBase64 = event.voiceNoteAudioBase64,
                scope = overlayScope
            )
            bindEventContent(event)
            return
        }
        if (isFetchingVoiceNote) return
        isFetchingVoiceNote = true
        pendingAutoPlayMessageKey = event.messageKey
        mainHandler.removeCallbacks(autoDismissRunnable)
        bindEventContent(event)
        DirectMessageNotificationHelper.fetchLatestVoiceNoteForBanner(
            context = appContext,
            threadId = event.threadId,
            expectedSenderId = event.senderUserId
        ) { msgId, audioBase64, durationSec ->
            mainHandler.post {
                isFetchingVoiceNote = false
                val latest = currentEvent
                if (latest != null && latest.messageKey == event.messageKey && audioBase64.isNotBlank()) {
                    val enriched = latest.copy(
                        isVoiceNoteMessage = true,
                        voiceNoteMessageId = msgId.ifBlank { latest.messageKey },
                        voiceNoteAudioBase64 = audioBase64,
                        voiceNoteDurationSec = if (durationSec > 0L) durationSec else latest.voiceNoteDurationSec
                    )
                    currentEvent = enriched
                    pendingAutoPlayMessageKey = null
                    togglePlayCurrentOverlayVoiceNote(appContext)
                } else {
                    pendingAutoPlayMessageKey = null
                    currentEvent?.let { bindEventContent(it) }
                    mainHandler.postDelayed(autoDismissRunnable, POST_PLAYBACK_DISMISS_MS)
                }
            }
        }
    }

    private fun showOnMainThread(appContext: Context, event: VolVttIncomingDmBannerEvent) {
        if (!canShowOverlay(appContext) || VoxStageNotificationState.isAppInForeground) {
            dismissOnMainThread()
            return
        }
        val previous = currentEvent
        val isSameMessageUpdate = previous != null &&
            previous.threadId == event.threadId &&
            previous.messageKey == event.messageKey
        if (!isSameMessageUpdate) {
            voicePlayer?.stop()
            pendingAutoPlayMessageKey = null
            isFetchingVoiceNote = false
        }
        currentEvent = event
        mainHandler.removeCallbacks(autoDismissRunnable)

        val existing = bannerRootView
        if (existing != null) {
            bindEventContent(event)
            if (voicePlayer?.playingMessageId?.value == null && !isFetchingVoiceNote) {
                mainHandler.postDelayed(autoDismissRunnable, AUTO_DISMISS_MS)
            }
            return
        }

        val wm = appContext.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return
        windowManager = wm

        fun dp(value: Int): Int = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            appContext.resources.displayMetrics
        ).toInt()

        val rootContainer = FrameLayout(appContext).apply {
            setPadding(dp(12), dp(6), dp(12), dp(6))
        }

        val cardBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(18).toFloat()
            setColor(COLOR_CARD_BG)
            setStroke(dp(1), 0xB30088FF.toInt())
        }
        cardBgDrawable = cardBg

        val card = LinearLayout(appContext).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(8), dp(10))
            elevation = dp(10).toFloat()
            background = cardBg
        }

        val avatarDrawable = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(parseSafeColor(event.avatarColorHex))
            setStroke(dp(1), 0x80FFFFFF.toInt())
        }
        avatarBgDrawable = avatarDrawable

        val avatarView = TextView(appContext).apply {
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.DEFAULT_BOLD
            background = avatarDrawable
        }
        avatarTextView = avatarView

        val textColumn = LinearLayout(appContext).apply {
            orientation = LinearLayout.VERTICAL
        }

        val headerRow = LinearLayout(appContext).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val senderView = TextView(appContext).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        senderNameTextView = senderView

        val badgeBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(999).toFloat()
            setColor(0x330088FF)
            setStroke(dp(1), 0x660088FF)
        }
        badgeBgDrawable = badgeBg

        val badgeView = TextView(appContext).apply {
            text = "VOL- VTT"
            setTextColor(0xFF7DD3FC.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(6), dp(2), dp(6), dp(2))
            background = badgeBg
        }
        badgeTextView = badgeView

        headerRow.addView(
            senderView,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(6)
            }
        )
        headerRow.addView(
            badgeView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        val messageView = TextView(appContext).apply {
            setTextColor(COLOR_TEXT_SECONDARY)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            maxLines = 3
            ellipsize = TextUtils.TruncateAt.END
        }
        messageBodyTextView = messageView

        val playBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(12).toFloat()
            setColor(0x33EF4444)
            setStroke(dp(1), 0x99F87171.toInt())
        }
        playButtonBgDrawable = playBg

        val playBtn = TextView(appContext).apply {
            text = "▶ Play Voice Note"
            gravity = Gravity.CENTER_VERTICAL
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(12), dp(7), dp(12), dp(7))
            minHeight = dp(38)
            background = playBg
            visibility = View.GONE
            setOnClickListener {
                togglePlayCurrentOverlayVoiceNote(appContext)
            }
        }
        playVoiceNoteButton = playBtn

        val hintView = TextView(appContext).apply {
            text = "Tap to open DM · Hold Vol- to reply"
            setTextColor(COLOR_TEXT_MUTED)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        hintTextView = hintView

        textColumn.addView(
            headerRow,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        textColumn.addView(
            messageView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(2) }
        )
        textColumn.addView(
            playBtn,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6) }
        )
        textColumn.addView(
            hintView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(4) }
        )

        val closeButton = TextView(appContext).apply {
            text = "✕"
            gravity = Gravity.CENTER
            setTextColor(COLOR_TEXT_MUTED)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.DEFAULT_BOLD
            contentDescription = "Dismiss incoming message banner"
            minWidth = dp(44)
            minHeight = dp(44)
            setOnClickListener {
                dismissOnMainThread()
            }
        }

        card.addView(
            avatarView,
            LinearLayout.LayoutParams(dp(38), dp(38)).apply {
                marginEnd = dp(10)
            }
        )
        card.addView(
            textColumn,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(4)
            }
        )
        card.addView(
            closeButton,
            LinearLayout.LayoutParams(dp(44), dp(44))
        )

        // Tap card to open the DM; swipe upward to dismiss smoothly.
        var downRawY = 0f
        var downRawX = 0f
        var movedTooMuch = false
        card.setOnTouchListener { _, motionEvent ->
            when (motionEvent.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawY = motionEvent.rawY
                    downRawX = motionEvent.rawX
                    movedTooMuch = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dy = motionEvent.rawY - downRawY
                    val dx = motionEvent.rawX - downRawX
                    if (abs(dy) > dp(12) || abs(dx) > dp(12)) {
                        movedTooMuch = true
                    }
                    if (dy < -dp(28)) {
                        dismissOnMainThread()
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!movedTooMuch) {
                        val activeThreadId = currentEvent?.threadId.orEmpty()
                        dismissOnMainThread()
                        if (activeThreadId.isNotBlank()) {
                            openDmFromOverlay(appContext, activeThreadId)
                        }
                    }
                    true
                }
                else -> false
            }
        }

        rootContainer.addView(
            card,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        )

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val statusBarHeightPx = resolveStatusBarHeightPx(appContext, dp(28))
        val screenWidthPx = appContext.resources.displayMetrics.widthPixels
        val bannerWidthPx = screenWidthPx.coerceAtMost(dp(500))

        val params = WindowManager.LayoutParams(
            bannerWidthPx,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = 0
            y = statusBarHeightPx + dp(6)
        }

        bindEventContent(event)
        try {
            wm.addView(rootContainer, params)
            bannerRootView = rootContainer
            registerScreenOffReceiver(appContext)
            mainHandler.postDelayed(autoDismissRunnable, AUTO_DISMISS_MS)
        } catch (err: Exception) {
            Log.w(TAG, "Unable to show background incoming DM banner overlay", err)
            bannerRootView = null
            cardBgDrawable = null
            avatarTextView = null
            avatarBgDrawable = null
            senderNameTextView = null
            badgeTextView = null
            badgeBgDrawable = null
            messageBodyTextView = null
            playVoiceNoteButton = null
            playButtonBgDrawable = null
            hintTextView = null
        }
    }

    private fun bindEventContent(event: VolVttIncomingDmBannerEvent) {
        val ctx = appContextRef
        val dp1 = if (ctx != null) {
            TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                1f,
                ctx.resources.displayMetrics
            ).toInt().coerceAtLeast(1)
        } else 2

        val initial = event.senderName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "V"
        avatarTextView?.text = initial
        avatarBgDrawable?.setColor(parseSafeColor(event.avatarColorHex))
        senderNameTextView?.text = event.senderName.ifBlank { "Private Message" }
        messageBodyTextView?.text = event.messageText.ifBlank { "Sent you a message" }

        if (event.isVoiceNoteTarget) {
            cardBgDrawable?.setStroke(dp1, 0xCCEF4444.toInt())
            badgeTextView?.text = "VOL- VOICE NOTE"
            badgeTextView?.setTextColor(0xFFFCA5A5.toInt())
            badgeBgDrawable?.setColor(0x33EF4444)
            badgeBgDrawable?.setStroke(dp1, 0x80F87171.toInt())
            hintTextView?.text = "Tap to open DM · Hold Vol- to send voice note"
        } else {
            cardBgDrawable?.setStroke(dp1, 0xB30088FF.toInt())
            badgeTextView?.text = "VOL- VTT"
            badgeTextView?.setTextColor(0xFF7DD3FC.toInt())
            badgeBgDrawable?.setColor(0x330088FF)
            badgeBgDrawable?.setStroke(dp1, 0x660088FF)
            hintTextView?.text = "Tap to open DM · Hold Vol- to reply"
        }

        val showVoicePlay = event.isVoiceNoteMessage || event.hasPlayableVoiceNote()
        playVoiceNoteButton?.visibility = if (showVoicePlay) View.VISIBLE else View.GONE
        if (showVoicePlay) {
            val playId = event.voiceNoteMessageId.ifBlank { event.messageKey }
            val isPlaying = voicePlayer?.playingMessageId?.value == playId
            val durSec = event.voiceNoteDurationSec.takeIf { it > 0L }
                ?: VolVttIncomingDmBannerEvent.extractDurationSecFromPreview(event.messageText)
            val durSuffix = if (durSec > 0L) " · ${VolVttIncomingDmBannerEvent.formatDuration(durSec)}" else ""
            when {
                isFetchingVoiceNote -> {
                    playVoiceNoteButton?.text = "Loading voice note…"
                    playButtonBgDrawable?.setColor(0x33F59E0B)
                    playButtonBgDrawable?.setStroke(dp1, 0x99FBBF24.toInt())
                }
                isPlaying -> {
                    playVoiceNoteButton?.text = "■ Stop Voice Note$durSuffix"
                    playButtonBgDrawable?.setColor(0x4010B981)
                    playButtonBgDrawable?.setStroke(dp1, 0xCC34D399.toInt())
                }
                else -> {
                    playVoiceNoteButton?.text = "▶ Play Voice Note$durSuffix"
                    playButtonBgDrawable?.setColor(0x33EF4444)
                    playButtonBgDrawable?.setStroke(dp1, 0x99F87171.toInt())
                }
            }
        }
    }

    private fun openDmFromOverlay(appContext: Context, threadId: String) {
        DirectMessageNotificationHelper.cancelThreadNotification(appContext, threadId)
        val launchIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(DirectMessageNotificationHelper.EXTRA_DM_THREAD_ID, threadId)
        }
        runCatching { appContext.startActivity(launchIntent) }
            .onFailure { err -> Log.w(TAG, "Unable to open DM from incoming overlay banner", err) }
    }

    private fun registerScreenOffReceiver(appContext: Context) {
        if (screenOffReceiverRegistered) return
        runCatching {
            val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.registerReceiver(
                    appContext,
                    screenOffReceiver,
                    filter,
                    ContextCompat.RECEIVER_NOT_EXPORTED
                )
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                appContext.registerReceiver(screenOffReceiver, filter)
            }
            screenOffReceiverRegistered = true
        }
    }

    private fun unregisterScreenOffReceiver() {
        if (!screenOffReceiverRegistered) return
        val ctx = appContextRef
        if (ctx != null) {
            runCatching { ctx.unregisterReceiver(screenOffReceiver) }
        }
        screenOffReceiverRegistered = false
    }

    private fun dismissOnMainThread() {
        mainHandler.removeCallbacks(autoDismissRunnable)
        unregisterScreenOffReceiver()
        voicePlayer?.stop()
        pendingAutoPlayMessageKey = null
        isFetchingVoiceNote = false
        val view = bannerRootView
        bannerRootView = null
        cardBgDrawable = null
        avatarTextView = null
        avatarBgDrawable = null
        senderNameTextView = null
        badgeTextView = null
        badgeBgDrawable = null
        messageBodyTextView = null
        playVoiceNoteButton = null
        playButtonBgDrawable = null
        hintTextView = null
        currentEvent = null
        if (view != null) {
            runCatching { windowManager?.removeView(view) }
        }
    }

    private fun resolveStatusBarHeightPx(context: Context, fallbackPx: Int): Int {
        val resId = context.resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resId > 0) context.resources.getDimensionPixelSize(resId) else fallbackPx
    }

    private fun parseSafeColor(hex: String): Int {
        return runCatching {
            Color.parseColor(hex.trim().ifBlank { "#0088FF" })
        }.getOrElse { COLOR_SNAP_BLUE }
    }
}
