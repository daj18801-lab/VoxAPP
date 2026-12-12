package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.formatCompactViewCount

/**
 * Ambient recorder allowing Posts, Photos, Stories, and Reels anywhere in the UI
 * to record public view counts cleanly without threading callbacks through every composable.
 */
interface ContentViewRecorder {
    fun recordPostView(postId: String)
    fun recordReelView(reelId: String)
}

val LocalContentViewRecorder = compositionLocalOf<ContentViewRecorder?> { null }

/**
 * Dark translucent glass pill for displaying public view counts over photos, stories,
 * and video thumbnails with high contrast and accessible semantics.
 */
@Composable
fun ViewCountOverlayPill(
    viewCount: Long,
    modifier: Modifier = Modifier,
    showLabel: Boolean = false,
    iconSize: Dp = 13.dp,
    fontSize: TextUnit = 11.sp,
    testTagValue: String? = null
) {
    val safeCount = viewCount.coerceAtLeast(0L)
    val formatted = formatCompactViewCount(safeCount)
    val labelText = if (showLabel) {
        if (safeCount == 1L) "$formatted view" else "$formatted views"
    } else {
        formatted
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.Black.copy(alpha = 0.62f),
        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.20f)),
        modifier = modifier.then(
            if (!testTagValue.isNullOrBlank()) Modifier.testTag(testTagValue) else Modifier
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Visibility,
                contentDescription = "$formatted views",
                tint = Color.White,
                modifier = Modifier.size(iconSize)
            )
            Text(
                text = labelText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = fontSize
                ),
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

/**
 * Compact inline view counter (eye icon + formatted count) for post action bars,
 * profile peek cards, and reel cards.
 */
@Composable
fun ViewCountInlineRow(
    viewCount: Long,
    modifier: Modifier = Modifier,
    showLabel: Boolean = false,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    iconSize: Dp = 16.dp,
    fontSize: TextUnit = 12.sp,
    testTagValue: String? = null
) {
    val safeCount = viewCount.coerceAtLeast(0L)
    val formatted = formatCompactViewCount(safeCount)
    val text = if (showLabel) {
        if (safeCount == 1L) "$formatted view" else "$formatted views"
    } else {
        formatted
    }
    Row(
        modifier = modifier.then(
            if (!testTagValue.isNullOrBlank()) Modifier.testTag(testTagValue) else Modifier
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Visibility,
            contentDescription = "$formatted views",
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = fontSize
            ),
            color = tint,
            maxLines = 1
        )
    }
}
