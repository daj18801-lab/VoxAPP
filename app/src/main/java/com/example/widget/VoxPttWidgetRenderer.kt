package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.util.Base64
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import com.example.data.StaffTier
import com.example.ui.theme.AppThemeOption
import com.example.ui.theme.contrastingForeground
import java.io.File
import kotlin.math.min

/**
 * Resolved color palette for the compact 2x1 VOX PTT home-screen capsule widget,
 * dynamically derived from the user's active [AppThemeOption].
 */
data class VoxWidgetThemePalette(
    val isDark: Boolean,
    val cardStartColor: Int,
    val cardEndColor: Int,
    val cardBorderColor: Int,
    val primaryTextColor: Int,
    val secondaryTextColor: Int,
    val livePttStatusColor: Int,
    val activeRedTextColor: Int,
    val sentGreenTextColor: Int,
    val badgeBgColor: Int,
    val badgeBorderColor: Int,
    val badgeTextColor: Int,
    val pttBtnStartColor: Int,
    val pttBtnEndColor: Int,
    val pttBtnIconColor: Int,
    val avatarRingCutoutColor: Int
)

/**
 * Anti-aliased Canvas bitmap renderer for VOX 2x1 Home-Screen PTT Widgets so every one of VOX's
 * 13 themes (White & Blue capsule, Airy Lilac/Violet-Magenta gradient, Midnight Dark, Black & Blue,
 * and all Pro dark/light themes) renders with pixel-accurate gradients, borders, circular avatars,
 * online/offline status dots, and glowing LIVE rings across all Android versions.
 */
object VoxPttWidgetRenderer {

    /**
     * Resolves the redesigned light-mode white-and-blue card palette while keeping all
     * existing status colors (LIVE red, inviting amber, connected/sent emerald).
     */
    fun resolvePalette(@Suppress("UNUSED_PARAMETER") theme: AppThemeOption? = null): VoxWidgetThemePalette {
        return VoxWidgetThemePalette(
            isDark = false,
            cardStartColor = 0xFFFFFFFF.toInt(),
            cardEndColor = 0xFFF8FBFF.toInt(),
            cardBorderColor = 0xFFD6E6FF.toInt(),
            primaryTextColor = 0xFF0F172A.toInt(),
            secondaryTextColor = 0xFF64748B.toInt(),
            livePttStatusColor = 0xFF1D72F3.toInt(),
            activeRedTextColor = 0xFFDC2638.toInt(),
            sentGreenTextColor = 0xFF059669.toInt(),
            badgeBgColor = 0xFFEAF3FF.toInt(),
            badgeBorderColor = 0xFFCFE2FF.toInt(),
            badgeTextColor = 0xFF1D72F3.toInt(),
            pttBtnStartColor = 0xFF1E3A5F.toInt(),
            pttBtnEndColor = 0xFF294D7A.toInt(),
            pttBtnIconColor = Color.WHITE,
            avatarRingCutoutColor = 0xFFFFFFFF.toInt()
        )
    }

    /**
     * Formats the contact handle for the widget header:
     * - Defaults to `@Derek` when unconfigured or blank.
     * - Admin -> red '@' prefix
     * - Support -> green '@' prefix
     * - Regular user -> clean `@handle` (dark slate)
     * - Group -> plain group title
     */
    fun formatWidgetDisplayName(
        displayName: String,
        staffTier: StaffTier,
        isGroup: Boolean,
        handle: String = ""
    ): CharSequence {
        if (isGroup) {
            return displayName.trim().ifBlank { "VOX Group" }
        }
        val cleanHandle = handle.trim().trimStart('@').ifBlank {
            displayName.trim().trimStart('@').ifBlank { "Derek" }
        }
        val formatted = "@$cleanHandle"
        return when (staffTier) {
            StaffTier.ADMIN -> {
                android.text.SpannableString(formatted).apply {
                    setSpan(
                        android.text.style.ForegroundColorSpan(0xFFEF4444.toInt()),
                        0,
                        1,
                        android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                }
            }
            StaffTier.SUPPORT -> {
                android.text.SpannableString(formatted).apply {
                    setSpan(
                        android.text.style.ForegroundColorSpan(0xFF22C55E.toInt()),
                        0,
                        1,
                        android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                }
            }
            StaffTier.USER -> formatted
        }
    }

    /**
     * Renders the rounded capsule card background matching the active VOX theme
     * (and shifting border tint cleanly while LIVE / Recording, Inviting, Connected, or Sent!).
     */
    fun renderCapsuleCardBitmap(
        context: Context,
        palette: VoxWidgetThemePalette,
        widthDp: Int,
        heightDp: Int,
        isLiveOrRecording: Boolean,
        isSent: Boolean,
        isInviting: Boolean = false,
        isLiveConnected: Boolean = false
    ): Bitmap {
        val density = context.resources.displayMetrics.density.coerceIn(1.5f, 3.0f)
        val w = (widthDp.coerceIn(180, 400) * density).toInt()
        val h = (heightDp.coerceIn(56, 84) * density).toInt()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val strokePx = 1.6f * density
        val inset = strokePx / 2f + 1f
        val rect = RectF(inset, inset, w - inset, h - inset)
        val radius = rect.height() / 2f

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = LinearGradient(
                0f,
                0f,
                w.toFloat(),
                h.toFloat(),
                intArrayOf(palette.cardStartColor, palette.cardEndColor),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, radius, radius, fillPaint)

        // Subtle inner status wash when active
        if (isLiveOrRecording || isSent || isInviting || isLiveConnected) {
            val washColor = when {
                isLiveOrRecording -> 0x1CFF3B30
                isSent || isLiveConnected -> 0x1810B981
                else -> 0x18F59E0B
            }
            val washPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = washColor
            }
            canvas.drawRoundRect(rect, radius, radius, washPaint)
        }

        val borderColor = when {
            isLiveOrRecording -> 0xE6FF3B30.toInt()
            isSent || isLiveConnected -> 0xCC10B981.toInt()
            isInviting -> 0xCCF59E0B.toInt()
            else -> palette.cardBorderColor
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = if (isLiveOrRecording || isInviting || isLiveConnected) 2.0f * density else strokePx
            color = borderColor
        }
        canvas.drawRoundRect(rect, radius, radius, borderPaint)
        return bmp
    }

    /**
     * Renders the compact dedicated Live PTT request button background matching the active VOX theme.
     */
    fun renderLivePttButtonBitmap(
        context: Context,
        palette: VoxWidgetThemePalette,
        mode: VoxWidgetModeState,
        isLiveConnectedForThread: Boolean
    ): Bitmap {
        val density = context.resources.displayMetrics.density.coerceIn(1.5f, 2.5f)
        val sizePx = (38 * density).toInt().coerceIn(72, 112)
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val coreRadius = (sizePx / 2f) - (2.4f * density)

        when {
            mode == VoxWidgetModeState.INVITING_LIVE_PTT -> {
                val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0x3DF59E0B
                }
                canvas.drawCircle(cx, cy, sizePx / 2f, haloPaint)
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        cx - coreRadius, cy - coreRadius, cx + coreRadius, cy + coreRadius,
                        intArrayOf(0xFFF59E0B.toInt(), 0xFFD97706.toInt()),
                        null, Shader.TileMode.CLAMP
                    )
                }
                canvas.drawCircle(cx, cy, coreRadius, fillPaint)
            }
            mode == VoxWidgetModeState.LIVE_PTT_CONNECTED || isLiveConnectedForThread -> {
                val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0x3310B981
                }
                canvas.drawCircle(cx, cy, sizePx / 2f, haloPaint)
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        cx - coreRadius, cy - coreRadius, cx + coreRadius, cy + coreRadius,
                        intArrayOf(0xFF10B981.toInt(), 0xFF059669.toInt()),
                        null, Shader.TileMode.CLAMP
                    )
                }
                canvas.drawCircle(cx, cy, coreRadius, fillPaint)
            }
            mode == VoxWidgetModeState.LIVE_PTT_DECLINED -> {
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = if (palette.isDark) 0x33EF4444 else 0x1FEF4444
                }
                canvas.drawCircle(cx, cy, coreRadius, fillPaint)
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.4f * density
                    color = 0xCCEF4444.toInt()
                }
                canvas.drawCircle(cx, cy, coreRadius - 0.7f * density, strokePaint)
            }
            else -> {
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = palette.badgeBgColor
                }
                canvas.drawCircle(cx, cy, coreRadius, fillPaint)
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.4f * density
                    color = palette.badgeBorderColor
                }
                canvas.drawCircle(cx, cy, coreRadius - 0.7f * density, strokePaint)
            }
        }
        return bmp
    }

    /**
     * Renders a circular contact avatar (from cached photo or themed initials) with a crisp
     * online/offline presence dot tucked into the bottom-right corner and an optional blue
     * selection ring for the active recipient in the Online Friends strip.
     */
    fun renderAvatarWithPresenceBitmap(
        context: Context,
        displayName: String,
        avatarSource: String,
        avatarColorHex: String,
        isGroup: Boolean,
        isOnline: Boolean,
        showPresenceDot: Boolean,
        palette: VoxWidgetThemePalette,
        targetSizeDp: Int = 38,
        maxSizePx: Int = 116,
        isSelected: Boolean = false
    ): Bitmap {
        val density = context.resources.displayMetrics.density.coerceIn(1.5f, 2.5f)
        val sizePx = (targetSizeDp * density).toInt().coerceIn(64, maxSizePx)
        val scaleRatio = sizePx.toFloat() / targetSizeDp.toFloat()
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val ringInset = if (isSelected) 3.0f * scaleRatio else 1.2f * scaleRatio
        val avatarRadius = (sizePx / 2f) - ringInset

        if (isSelected) {
            val selectedRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.2f * scaleRatio
                color = 0xFF1D72F3.toInt()
            }
            canvas.drawCircle(cx, cy, (sizePx / 2f) - (1.2f * scaleRatio), selectedRingPaint)
        }

        val decodedPhoto = decodeAvatarBitmap(avatarSource, maxDecodePx = maxSizePx.coerceAtMost(144))
        if (decodedPhoto != null) {
            val shader = BitmapShader(decodedPhoto, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            val matrix = Matrix()
            val scale = (avatarRadius * 2f) / min(decodedPhoto.width, decodedPhoto.height).coerceAtLeast(1)
            val dx = cx - (decodedPhoto.width * scale) / 2f
            val dy = cy - (decodedPhoto.height * scale) / 2f
            matrix.setScale(scale, scale)
            matrix.postTranslate(dx, dy)
            shader.setLocalMatrix(matrix)

            val photoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.shader = shader
            }
            canvas.drawCircle(cx, cy, avatarRadius, photoPaint)
            runCatching { decodedPhoto.recycle() }
        } else {
            val baseColor = parseSafeColor(avatarColorHex, palette.pttBtnStartColor)
            val endColor = blendColors(baseColor, palette.pttBtnEndColor, 0.35f)
            val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                shader = LinearGradient(
                    0f,
                    0f,
                    sizePx.toFloat(),
                    sizePx.toFloat(),
                    intArrayOf(baseColor, endColor),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(cx, cy, avatarRadius, circlePaint)

            val initials = computeInitials(displayName, isGroup)
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textSize = (if (initials.length > 1) 12.5f else 14.5f) * scaleRatio
            }
            val textY = cy - ((textPaint.descent() + textPaint.ascent()) / 2f)
            canvas.drawText(initials, cx, textY, textPaint)
        }

        // Subtle hairline ring around avatar when not selected
        if (!isSelected) {
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 0.9f * scaleRatio
                color = 0x1F0F172A
            }
            canvas.drawCircle(cx, cy, avatarRadius - 0.5f * scaleRatio, ringPaint)
        }

        // Online / offline status dot at bottom-right with white cutout ring
        if (showPresenceDot) {
            val dotRadius = 4.5f * scaleRatio
            val cutoutRadius = dotRadius + 1.6f * scaleRatio
            val dotCx = sizePx - cutoutRadius - 0.4f * scaleRatio
            val dotCy = sizePx - cutoutRadius - 0.4f * scaleRatio

            val cutoutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = palette.avatarRingCutoutColor
            }
            canvas.drawCircle(dotCx, dotCy, cutoutRadius, cutoutPaint)

            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = if (isOnline) 0xFF22C55E.toInt() else 0xFF94A3B8.toInt()
            }
            canvas.drawCircle(dotCx, dotCy, dotRadius, dotPaint)
        }

        return bmp
    }

    /**
     * Renders the compact circular PTT Microphone button:
     * - Idle: styled in the active theme's primary accent gradient
     * - Active (LIVE PTT or Recording): glowing crimson/red LIVE state with soft radiant halo
     * - Sent!: clean emerald confirmation state
     */
    fun renderPttButtonBitmap(
        context: Context,
        palette: VoxWidgetThemePalette,
        mode: VoxWidgetModeState
    ): Bitmap {
        val density = context.resources.displayMetrics.density.coerceIn(1.5f, 2.5f)
        val sizePx = (42 * density).toInt().coerceIn(76, 120)
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val isActiveRed = mode == VoxWidgetModeState.LIVE_TRANSMITTING ||
            mode == VoxWidgetModeState.RECORDING_VOICE_NOTE
        val isConnecting = mode == VoxWidgetModeState.CONNECTING_LIVE ||
            mode == VoxWidgetModeState.SENDING_VOICE_NOTE
        val isSent = mode == VoxWidgetModeState.SENT_CONFIRMATION

        if (isActiveRed) {
            // Soft outer glowing crimson halo
            val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx,
                    cy,
                    sizePx / 2f,
                    intArrayOf(0xAAFF3B30.toInt(), 0x55FF2D55.toInt(), 0x00FF2D55),
                    floatArrayOf(0.55f, 0.80f, 1.0f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(cx, cy, sizePx / 2f, haloPaint)

            val coreRadius = (sizePx / 2f) - (3.5f * density)
            val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    cx - coreRadius,
                    cy - coreRadius,
                    cx + coreRadius,
                    cy + coreRadius,
                    intArrayOf(0xFFFF3B30.toInt(), 0xFFE11D48.toInt()),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(cx, cy, coreRadius, corePaint)

            val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.6f * density
                color = 0xCCFFD6DC.toInt()
            }
            canvas.drawCircle(cx, cy, coreRadius - 0.8f * density, rimPaint)
        } else if (isSent) {
            val coreRadius = (sizePx / 2f) - (3.0f * density)
            val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    cx - coreRadius,
                    cy - coreRadius,
                    cx + coreRadius,
                    cy + coreRadius,
                    intArrayOf(0xFF10B981.toInt(), 0xFF059669.toInt()),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(cx, cy, coreRadius, corePaint)
        } else {
            val outerGlowColor = (palette.pttBtnStartColor and 0x00FFFFFF) or 0x2E000000
            val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = outerGlowColor
            }
            canvas.drawCircle(cx, cy, (sizePx / 2f) - (1.0f * density), haloPaint)

            val coreRadius = (sizePx / 2f) - (3.2f * density)
            val startCol = if (isConnecting) blendColors(palette.pttBtnStartColor, 0xFFF59E0B.toInt(), 0.45f) else palette.pttBtnStartColor
            val endCol = if (isConnecting) 0xFFF59E0B.toInt() else palette.pttBtnEndColor
            val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    cx - coreRadius,
                    cy - coreRadius,
                    cx + coreRadius,
                    cy + coreRadius,
                    intArrayOf(startCol, endCol),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(cx, cy, coreRadius, corePaint)
        }

        return bmp
    }

    private fun decodeAvatarBitmap(source: String, maxDecodePx: Int = 144): Bitmap? {
        val clean = source.trim()
        if (clean.isBlank()) return null
        return runCatching {
            when {
                clean.startsWith("file://") -> {
                    val file = File(clean.removePrefix("file://"))
                    if (file.exists() && file.length() > 0L) {
                        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeFile(file.absolutePath, opts)
                        val sample = calculateInSampleSize(opts.outWidth, opts.outHeight, maxDecodePx, maxDecodePx)
                        BitmapFactory.decodeFile(
                            file.absolutePath,
                            BitmapFactory.Options().apply { inSampleSize = sample }
                        )
                    } else null
                }
                !clean.startsWith("http://") && !clean.startsWith("https://") && clean.length > 64 -> {
                    val bytes = Base64.decode(clean, Base64.DEFAULT)
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                    val sample = calculateInSampleSize(opts.outWidth, opts.outHeight, maxDecodePx, maxDecodePx)
                    BitmapFactory.decodeByteArray(
                        bytes,
                        0,
                        bytes.size,
                        BitmapFactory.Options().apply { inSampleSize = sample }
                    )
                }
                else -> null
            }
        }.getOrNull()
    }

    private fun calculateInSampleSize(width: Int, height: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (height > reqH || width > reqW) {
            val halfH = height / 2
            val halfW = width / 2
            while ((halfH / inSampleSize) >= reqH && (halfW / inSampleSize) >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun computeInitials(displayName: String, isGroup: Boolean): String {
        val parts = displayName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            parts.isEmpty() -> if (isGroup) "GR" else "VX"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "${parts[0].first()}${parts[1].first()}".uppercase()
        }
    }

    private fun parseSafeColor(hex: String, fallback: Int): Int =
        runCatching { Color.parseColor(hex) }.getOrDefault(fallback)

    private fun blendColors(c1: Int, c2: Int, ratio: Float): Int {
        val inv = 1f - ratio
        val r = (Color.red(c1) * inv + Color.red(c2) * ratio).toInt().coerceIn(0, 255)
        val g = (Color.green(c1) * inv + Color.green(c2) * ratio).toInt().coerceIn(0, 255)
        val b = (Color.blue(c1) * inv + Color.blue(c2) * ratio).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }
}
