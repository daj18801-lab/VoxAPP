package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.VoxTheme

/**
 * Resolved color palette for a chat message bubble that harmonizes with the user's
 * currently selected [com.example.ui.theme.AppThemeOption].
 */
@Immutable
data class VoxChatBubbleColors(
    val outgoingBrush: Brush,
    val outgoingPrimary: Color,
    val outgoingContent: Color,
    val outgoingMutedContent: Color,
    val incomingContainer: Color,
    val incomingBorder: Color,
    val incomingContent: Color,
    val incomingMutedContent: Color,
    val incomingHeardPillBg: Color,
    val incomingHeardPillText: Color,
    val receiptAccent: Color
)

@Composable
fun rememberVoxChatBubbleColors(): VoxChatBubbleColors {
    val scheme = MaterialTheme.colorScheme
    val vox = VoxTheme.colors
    val isDark = vox.isDark

    // Derive the outgoing bubble fill directly from the active user theme's signature primary tones.
    val outgoingStart = remember(vox.primaryButtonStart, scheme.primary, isDark) {
        if (isDark) {
            lerp(vox.primaryButtonStart, scheme.primary, 0.25f)
        } else {
            vox.primaryButtonStart
        }
    }
    val outgoingEnd = remember(vox.primaryButtonEnd, scheme.primary, outgoingStart, isDark) {
        if (isDark) {
            lerp(vox.primaryButtonEnd, outgoingStart, 0.35f)
        } else {
            lerp(vox.primaryButtonEnd, outgoingStart, 0.28f)
        }
    }
    val midColor = lerp(outgoingStart, outgoingEnd, 0.5f)
    val outgoingContent = if (midColor.luminance() > 0.58f) {
        Color(0xFF101320)
    } else {
        Color.White
    }

    val incomingContainer = if (isDark) {
        lerp(scheme.surfaceContainerHigh, scheme.primary, 0.06f)
    } else {
        lerp(scheme.surfaceContainerLow, scheme.primary, 0.055f)
    }
    val incomingBorder = if (isDark) {
        scheme.outlineVariant.copy(alpha = 0.65f)
    } else {
        lerp(scheme.outlineVariant, scheme.primary, 0.14f).copy(alpha = 0.72f)
    }
    val incomingHeardPillBg = if (isDark) {
        scheme.onSurface.copy(alpha = 0.10f)
    } else {
        lerp(scheme.surfaceVariant, scheme.primary, 0.08f).copy(alpha = 0.78f)
    }

    return remember(
        outgoingStart,
        outgoingEnd,
        outgoingContent,
        incomingContainer,
        incomingBorder,
        scheme.onSurface,
        scheme.onSurfaceVariant,
        incomingHeardPillBg,
        scheme.primary
    ) {
        VoxChatBubbleColors(
            outgoingBrush = Brush.linearGradient(colors = listOf(outgoingStart, outgoingEnd)),
            outgoingPrimary = outgoingStart,
            outgoingContent = outgoingContent,
            outgoingMutedContent = outgoingContent.copy(alpha = 0.78f),
            incomingContainer = incomingContainer,
            incomingBorder = incomingBorder,
            incomingContent = scheme.onSurface,
            incomingMutedContent = scheme.onSurfaceVariant,
            incomingHeardPillBg = incomingHeardPillBg,
            incomingHeardPillText = scheme.onSurfaceVariant,
            receiptAccent = scheme.primary
        )
    }
}

/**
 * Speech bubble outline with a smooth curved tail on bottom-right ([isMine] = true)
 * or bottom-left ([isMine] = false). When [showTail] is false (for grouped messages),
 * renders a clean rounded bubble with a slightly tighter corner on the sender's side.
 */
@Composable
fun rememberVoxChatBubbleShape(
    isMine: Boolean,
    showTail: Boolean = true,
    isGroupedWithPrev: Boolean = false,
    cornerRadius: Dp = 20.dp,
    tailWidth: Dp = 7.dp,
    tailHeight: Dp = 10.dp
): Shape {
    val density = LocalDensity.current
    if (!showTail) {
        return remember(isMine, isGroupedWithPrev, cornerRadius) {
            RoundedCornerShape(
                topStart = if (!isMine && isGroupedWithPrev) 8.dp else cornerRadius,
                topEnd = if (isMine && isGroupedWithPrev) 8.dp else cornerRadius,
                bottomStart = if (!isMine) 8.dp else cornerRadius,
                bottomEnd = if (isMine) 8.dp else cornerRadius
            )
        }
    }
    val rPx = with(density) { cornerRadius.toPx() }
    val groupedTopPx = with(density) { 10.dp.toPx() }
    val tailWPx = with(density) { tailWidth.toPx() }
    val tailHPx = with(density) { tailHeight.toPx() }

    return remember(isMine, isGroupedWithPrev, rPx, groupedTopPx, tailWPx, tailHPx) {
        GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            if (w <= tailWPx * 2f || h <= 4f) {
                addRect(Rect(0f, 0f, w, h))
                return@GenericShape
            }
            val bodyW = (w - tailWPx).coerceAtLeast(1f)
            val maxR = minOf(rPx, bodyW / 2f, h / 2f)
            val topInnerR = minOf(if (isGroupedWithPrev) groupedTopPx else rPx, bodyW / 2f, h / 2f)
            val tH = minOf(tailHPx, h * 0.42f)
            val tBase = minOf(maxR * 0.72f, bodyW * 0.25f)

            if (isMine) {
                val left = 0f
                val bodyRight = w - tailWPx
                // Top-left corner
                moveTo(left + maxR, 0f)
                lineTo(bodyRight - topInnerR, 0f)
                // Top-right corner
                arcTo(
                    rect = Rect(bodyRight - 2f * topInnerR, 0f, bodyRight, 2f * topInnerR),
                    startAngleDegrees = -90f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )
                // Right edge down to tail start
                lineTo(bodyRight, (h - tH).coerceAtLeast(topInnerR))
                // Smooth outward tail curve to bottom-right tip
                quadraticTo(
                    bodyRight,
                    h - tH * 0.22f,
                    w,
                    h
                )
                // Smooth return curve along bottom edge
                quadraticTo(
                    bodyRight + tailWPx * 0.12f,
                    h,
                    (bodyRight - tBase).coerceAtLeast(left + maxR),
                    h
                )
                // Bottom edge to bottom-left corner
                lineTo(left + maxR, h)
                arcTo(
                    rect = Rect(left, h - 2f * maxR, left + 2f * maxR, h),
                    startAngleDegrees = 90f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )
                // Left edge back to top-left corner
                lineTo(left, maxR)
                arcTo(
                    rect = Rect(left, 0f, left + 2f * maxR, 2f * maxR),
                    startAngleDegrees = 180f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )
                close()
            } else {
                val bodyLeft = tailWPx
                val right = w
                // Top-left corner
                moveTo(bodyLeft + topInnerR, 0f)
                lineTo(right - maxR, 0f)
                // Top-right corner
                arcTo(
                    rect = Rect(right - 2f * maxR, 0f, right, 2f * maxR),
                    startAngleDegrees = -90f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )
                // Right edge to bottom-right corner
                lineTo(right, h - maxR)
                arcTo(
                    rect = Rect(right - 2f * maxR, h - 2f * maxR, right, h),
                    startAngleDegrees = 0f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )
                // Bottom edge toward tail base
                lineTo((bodyLeft + tBase).coerceAtMost(right - maxR), h)
                // Smooth bottom curve out to bottom-left tip
                quadraticTo(
                    bodyLeft - tailWPx * 0.12f,
                    h,
                    0f,
                    h
                )
                // Smooth curve back up into left body edge
                quadraticTo(
                    bodyLeft,
                    h - tH * 0.22f,
                    bodyLeft,
                    (h - tH).coerceAtLeast(topInnerR)
                )
                // Left edge up to top-left corner
                lineTo(bodyLeft, topInnerR)
                arcTo(
                    rect = Rect(bodyLeft, 0f, bodyLeft + 2f * topInnerR, 2f * topInnerR),
                    startAngleDegrees = 180f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )
                close()
            }
        }
    }
}

/**
 * Theme-matched speech bubble container with curved tail, supporting gradient outgoing bubbles,
 * crisp hairline-bordered incoming bubbles, and full tap/long-press gestures.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VoxTailedChatBubble(
    isMine: Boolean,
    showTail: Boolean = true,
    isGroupedWithPrev: Boolean = false,
    isTransparent: Boolean = false,
    highlightBorderColor: Color? = null,
    highlightContainerColor: Color? = null,
    leftAccentBorderColor: Color? = null,
    bubbleColors: VoxChatBubbleColors = rememberVoxChatBubbleColors(),
    contentPadding: PaddingValues = PaddingValues(horizontal = 15.dp, vertical = 10.dp),
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val tailWidth = if (showTail && !isTransparent) 7.dp else 0.dp
    val shape = rememberVoxChatBubbleShape(
        isMine = isMine,
        showTail = showTail && !isTransparent,
        isGroupedWithPrev = isGroupedWithPrev
    )

    val bgModifier = when {
        isTransparent -> Modifier
        highlightContainerColor != null -> Modifier.background(highlightContainerColor, shape)
        isMine -> Modifier.background(bubbleColors.outgoingBrush, shape)
        else -> Modifier.background(bubbleColors.incomingContainer, shape)
    }

    val borderStroke = when {
        isTransparent -> null
        highlightBorderColor != null -> BorderStroke(1.35.dp, highlightBorderColor)
        !isMine -> BorderStroke(1.dp, bubbleColors.incomingBorder)
        else -> null
    }

    val shadowMod = if (!isTransparent && isMine) {
        Modifier.shadow(
            elevation = 2.dp,
            shape = shape,
            ambientColor = bubbleColors.outgoingPrimary.copy(alpha = 0.22f),
            spotColor = bubbleColors.outgoingPrimary.copy(alpha = 0.22f)
        )
    } else {
        Modifier
    }

    val interactionMod = if (onClick != null || onLongClick != null) {
        Modifier.combinedClickable(
            onClick = { onClick?.invoke() },
            onLongClick = onLongClick
        )
    } else {
        Modifier
    }

    val leftAccentMod = if (leftAccentBorderColor != null && !isTransparent) {
        Modifier.drawWithContent {
            drawContent()
            val startOffsetPx = if (!isMine) tailWidth.toPx() else 0f
            val barWidthPx = 3.5.dp.toPx()
            drawRect(
                color = leftAccentBorderColor,
                topLeft = androidx.compose.ui.geometry.Offset(startOffsetPx, 0f),
                size = androidx.compose.ui.geometry.Size(barWidthPx, size.height)
            )
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(shadowMod)
            .clip(shape)
            .then(bgModifier)
            .then(if (borderStroke != null) Modifier.border(borderStroke, shape) else Modifier)
            .then(leftAccentMod)
            .then(interactionMod)
    ) {
        Column(
            modifier = Modifier
                .padding(
                    start = (if (!isMine) tailWidth else 0.dp) + (if (leftAccentBorderColor != null && !isTransparent) 4.dp else 0.dp),
                    end = if (isMine) tailWidth else 0.dp
                )
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            content = content
        )
    }
}

/**
 * Shared modern Voice / PTT Clip player styled to match the theme-matched bubble layout:
 * top label + optional HEARD/UNHEARD badge + timestamp, large circular play button,
 * sculpted vertical-bar waveform, and duration / replay hint underneath.
 */
@Composable
fun VoxChatVoiceClipContent(
    messageId: String,
    title: String,
    timeLabel: String,
    durationLabel: String,
    isMine: Boolean,
    isPlaying: Boolean,
    playbackProgress: Float,
    isUnheard: Boolean,
    bubbleColors: VoxChatBubbleColors = rememberVoxChatBubbleColors(),
    playButtonTestTag: String,
    containerTestTag: String,
    unheardBadgeTestTag: String? = null,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val barHeights = remember {
        listOf(6, 12, 17, 11, 19, 14, 9, 16, 20, 14, 10, 16, 12, 8, 11, 7)
    }
    val titleColor = when {
        isMine -> bubbleColors.outgoingContent
        isUnheard -> LiveCoral
        else -> bubbleColors.incomingContent
    }
    val timeColor = when {
        isMine -> bubbleColors.outgoingMutedContent
        else -> bubbleColors.incomingMutedContent
    }
    val playBgColor = when {
        isMine -> bubbleColors.outgoingContent
        isPlaying || isUnheard -> LiveCoral
        else -> bubbleColors.outgoingPrimary
    }
    val playIconTint = when {
        isMine -> if (isPlaying) LiveCoral else bubbleColors.outgoingPrimary
        isPlaying || isUnheard -> Color.White
        else -> bubbleColors.outgoingContent
    }
    val subTextColor = when {
        isMine -> bubbleColors.outgoingContent.copy(alpha = 0.90f)
        isUnheard -> LiveCoral
        else -> bubbleColors.incomingMutedContent
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .widthIn(min = 176.dp, max = 222.dp)
            .testTag(containerTestTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (isUnheard) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = LiveCoral,
                        modifier = if (unheardBadgeTestTag != null) {
                            Modifier.testTag(unheardBadgeTestTag)
                        } else {
                            Modifier
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(4.5.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                            Text(
                                text = "UNHEARD",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 9.sp,
                                    letterSpacing = 0.35.sp
                                ),
                                color = Color.White
                            )
                        }
                    }
                } else if (!isMine) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = bubbleColors.incomingHeardPillBg
                    ) {
                        Text(
                            text = "HEARD",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 9.sp,
                                letterSpacing = 0.35.sp
                            ),
                            color = bubbleColors.incomingHeardPillText,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    ),
                    color = titleColor
                )
            }
            if (timeLabel.isNotBlank()) {
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = timeColor
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onTogglePlay)
        ) {
            Surface(
                shape = CircleShape,
                color = playBgColor,
                shadowElevation = if (isMine) 1.dp else 0.dp,
                modifier = Modifier.size(36.dp)
            ) {
                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier.testTag(playButtonTestTag)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause $title" else "Play $title",
                        tint = playIconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.6.dp),
                    modifier = Modifier.height(20.dp)
                ) {
                    barHeights.forEachIndexed { index, h ->
                        val fraction = (index + 1).toFloat() / barHeights.size.toFloat()
                        val isPassed = isPlaying && fraction <= playbackProgress.coerceAtLeast(0.08f)
                        val barColor = when {
                            isMine -> when {
                                !isPlaying -> bubbleColors.outgoingContent.copy(alpha = 0.94f)
                                isPassed -> bubbleColors.outgoingContent
                                else -> bubbleColors.outgoingContent.copy(alpha = 0.40f)
                            }
                            isUnheard -> if (isPlaying && !isPassed) LiveCoral.copy(alpha = 0.35f) else LiveCoral
                            !isPlaying -> bubbleColors.outgoingPrimary.copy(alpha = 0.92f)
                            isPassed -> LiveCoral
                            else -> bubbleColors.outgoingPrimary.copy(alpha = 0.34f)
                        }
                        Box(
                            modifier = Modifier
                                .width(2.6.dp)
                                .height(h.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(barColor)
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = subTextColor,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = when {
                            isPlaying -> "Playing · $durationLabel"
                            isUnheard -> "$durationLabel · Tap to play"
                            else -> "$durationLabel · Tap to replay"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp
                        ),
                        color = subTextColor
                    )
                }
            }
        }
    }
}

/**
 * Floating reaction pill row tucked cleanly onto the bottom edge of a chat bubble.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun VoxFloatingReactionRow(
    reactions: List<Triple<String, Int, Boolean>>, // (emoji, count, isMineReaction)
    alignEnd: Boolean,
    overlapBubble: Boolean = true,
    testTagPrefix: String,
    onToggleReaction: (String) -> Unit,
    onLongPressReaction: (String) -> Unit,
    extraTrailingContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (reactions.isEmpty() && extraTrailingContent == null) return
    FlowRow(
        modifier = modifier
            .then(if (overlapBubble) Modifier.offset(y = (-8).dp) else Modifier.padding(top = 4.dp)),
        horizontalArrangement = if (alignEnd) {
            Arrangement.spacedBy(5.dp, Alignment.End)
        } else {
            Arrangement.spacedBy(5.dp, Alignment.Start)
        },
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        reactions.forEach { (emoji, count, isMineReaction) ->
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (isMineReaction) {
                    MaterialTheme.colorScheme.surface
                } else {
                    MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isMineReaction) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.80f)
                    }
                ),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .combinedClickable(
                        onClick = { onToggleReaction(emoji) },
                        onLongClick = { onLongPressReaction(emoji) }
                    )
                    .testTag("${testTagPrefix}_$emoji")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(text = emoji, fontSize = 14.sp)
                    Text(
                        text = "$count",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp
                        ),
                        color = if (isMineReaction) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
        extraTrailingContent?.invoke()
    }
}
