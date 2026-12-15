package com.example.notifications

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextUtils
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.example.MainActivity
import com.example.data.UrgentDmBannerAlert

/**
 * Displays a sleek, high-visibility, strictly non-focus-stealing floating popup alert over other apps
 * whenever another participant broadcasts an Urgent DM Banner while VOX is in the background and
 * the phone is unlocked (and SYSTEM_ALERT_WINDOW permission is granted).
 *
 * Strictly uses FLAG_NOT_FOCUSABLE | FLAG_NOT_TOUCH_MODAL so it never steals focus from EditTexts
 * or blocks the Android soft keyboard in any app.
 */
object UrgentDmBannerPopupOverlayManager {
    private const val TAG = "UrgentBannerOverlay"
    private const val AUTO_DISMISS_MS = 15_000L
    private const val COLOR_CARD_BG = 0xF50F172A.toInt()
    private const val COLOR_DEFAULT_ACCENT = 0xFFFF3B5C.toInt()
    private const val COLOR_TEXT_PRIMARY = 0xFFF8FAFC.toInt()
    private const val COLOR_TEXT_SECONDARY = 0xFFCBD5E1.toInt()
    private const val COLOR_TEXT_MUTED = 0xFF94A3B8.toInt()

    private val mainHandler = Handler(Looper.getMainLooper())
    private var windowManager: WindowManager? = null
    private var rootView: View? = null

    private val autoDismissRunnable = Runnable {
        dismissInternal()
    }

    fun show(context: Context, alert: UrgentDmBannerAlert) {
        val appCtx = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
            !runCatching { Settings.canDrawOverlays(appCtx) }.getOrDefault(false)
        ) {
            return
        }
        val powerManager = appCtx.getSystemService(Context.POWER_SERVICE) as? PowerManager
        if (powerManager != null && !powerManager.isInteractive) return
        val keyguardManager = appCtx.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (keyguardManager != null && keyguardManager.isKeyguardLocked) return

        mainHandler.post {
            showInternal(appCtx, alert)
        }
    }

    fun dismiss() {
        mainHandler.post {
            dismissInternal()
        }
    }

    private fun showInternal(appCtx: Context, alert: UrgentDmBannerAlert) {
        dismissInternal()

        val wm = appCtx.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return
        val density = appCtx.resources.displayMetrics.density
        fun dp(v: Int): Int = (v * density).toInt()

        val accentColor = runCatching { Color.parseColor(alert.colorHex) }
            .getOrDefault(COLOR_DEFAULT_ACCENT)

        val outer = FrameLayout(appCtx).apply {
            setPadding(dp(12), dp(10), dp(12), dp(4))
        }

        val cardBg = GradientDrawable().apply {
            setColor(COLOR_CARD_BG)
            cornerRadius = dp(16).toFloat()
            setStroke(dp(2), accentColor)
        }

        val card = LinearLayout(appCtx).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBg
            setPadding(dp(14), dp(12), dp(10), dp(12))
            elevation = dp(10).toFloat()
            isClickable = true
            isFocusable = false
            setOnClickListener {
                dismissInternal()
                DirectMessageNotificationHelper.cancelThreadNotification(appCtx, alert.threadId)
                val openIntent = Intent(appCtx, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(DirectMessageNotificationHelper.EXTRA_DM_THREAD_ID, alert.threadId)
                }
                runCatching { appCtx.startActivity(openIntent) }
            }
        }

        // Top header row: urgent pill + thread title + dismiss X
        val headerRow = LinearLayout(appCtx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val badgeBg = GradientDrawable().apply {
            setColor(accentColor)
            cornerRadius = dp(999).toFloat()
        }
        val badgeView = TextView(appCtx).apply {
            text = "URGENT"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            setTypeface(null, Typeface.BOLD)
            background = badgeBg
            setPadding(dp(7), dp(2), dp(7), dp(2))
        }

        val titleView = TextView(appCtx).apply {
            text = alert.threadTitle.ifBlank { if (alert.isGroup) "Group DM" else "Direct Message" }
            setTextColor(COLOR_TEXT_PRIMARY)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTypeface(null, Typeface.BOLD)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(dp(8), 0, dp(4), 0)
        }

        val closeBtn = TextView(appCtx).apply {
            text = "✕"
            setTextColor(COLOR_TEXT_SECONDARY)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            contentDescription = "Dismiss urgent banner alert"
            minWidth = dp(40)
            minHeight = dp(40)
            setOnClickListener {
                dismissInternal()
            }
        }

        headerRow.addView(badgeView)
        headerRow.addView(
            titleView,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        headerRow.addView(closeBtn)

        // Line 1: Date: <date>  <time>
        val dateTimeView = TextView(appCtx).apply {
            text = alert.dateTimeLine()
            setTextColor(COLOR_TEXT_SECONDARY)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTypeface(null, Typeface.BOLD)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(0, dp(2), 0, dp(4))
        }

        // Line 2: <Username>: <message>
        val authorLabel = "${alert.authorName.ifBlank { "Member" }}: "
        val styledBody = SpannableStringBuilder(authorLabel + alert.message).apply {
            setSpan(StyleSpan(Typeface.BOLD), 0, authorLabel.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(ForegroundColorSpan(accentColor), 0, authorLabel.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        val bodyView = TextView(appCtx).apply {
            text = styledBody
            setTextColor(COLOR_TEXT_PRIMARY)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            maxLines = 4
            ellipsize = TextUtils.TruncateAt.END
        }

        val hintView = TextView(appCtx).apply {
            text = "Tap to open chat"
            setTextColor(COLOR_TEXT_MUTED)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setPadding(0, dp(6), 0, 0)
        }

        card.addView(headerRow)
        card.addView(dateTimeView)
        card.addView(bodyView)
        card.addView(hintView)

        outer.addView(
            card,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        )

        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(32)
        }

        try {
            wm.addView(outer, params)
            windowManager = wm
            rootView = outer
            mainHandler.removeCallbacks(autoDismissRunnable)
            mainHandler.postDelayed(autoDismissRunnable, AUTO_DISMISS_MS)
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to display urgent banner popup overlay", t)
            windowManager = null
            rootView = null
        }
    }

    private fun dismissInternal() {
        mainHandler.removeCallbacks(autoDismissRunnable)
        val view = rootView
        val wm = windowManager
        rootView = null
        windowManager = null
        if (view != null && wm != null) {
            runCatching { wm.removeViewImmediate(view) }
        }
    }
}
