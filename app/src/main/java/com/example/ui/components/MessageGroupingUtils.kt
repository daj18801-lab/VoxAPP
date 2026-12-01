package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Back-to-back messages from the same sender within 2 minutes share one header. */
const val MESSAGE_GROUP_WINDOW_MS = 2L * 60L * 1000L

/** Gaps of 30+ minutes or crossing midnight render a clean centered time-break divider. */
const val MESSAGE_TIME_DIVIDER_GAP_MS = 30L * 60L * 1000L

fun isSameCalendarDay(firstMillis: Long, secondMillis: Long): Boolean {
    if (firstMillis <= 0L || secondMillis <= 0L) return true
    val cal1 = Calendar.getInstance().apply { timeInMillis = firstMillis }
    val cal2 = Calendar.getInstance().apply { timeInMillis = secondMillis }
    return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
        cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
}

fun shouldGroupConsecutiveMessages(
    prevSenderId: String,
    prevSenderName: String,
    prevMillis: Long,
    currSenderId: String,
    currSenderName: String,
    currMillis: Long,
    prevExtraKey: String = "",
    currExtraKey: String = ""
): Boolean {
    if (prevSenderId.isBlank() || currSenderId.isBlank()) return false
    if (prevSenderId != currSenderId) return false
    if (prevSenderName != currSenderName) return false
    if (prevExtraKey != currExtraKey) return false

    return when {
        prevMillis > 0L && currMillis > 0L -> {
            val delta = currMillis - prevMillis
            delta in 0L..MESSAGE_GROUP_WINDOW_MS && isSameCalendarDay(prevMillis, currMillis)
        }
        // Optimistic newly sent message whose server timestamp hasn't returned yet
        prevMillis > 0L && currMillis == 0L -> {
            val delta = System.currentTimeMillis() - prevMillis
            delta in -5_000L..MESSAGE_GROUP_WINDOW_MS
        }
        else -> false
    }
}

fun shouldShowTimeDivider(prevMillis: Long?, currMillis: Long): Boolean {
    if (currMillis <= 0L || prevMillis == null || prevMillis <= 0L) return false
    if (!isSameCalendarDay(prevMillis, currMillis)) return true
    return (currMillis - prevMillis) >= MESSAGE_TIME_DIVIDER_GAP_MS
}

fun formatSmartTimeDividerLabel(timestampMillis: Long): String {
    if (timestampMillis <= 0L) return ""
    val nowCal = Calendar.getInstance()
    val msgCal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
    val timeStr = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(timestampMillis))
    val sameYear = nowCal.get(Calendar.YEAR) == msgCal.get(Calendar.YEAR)
    val dayDiff = nowCal.get(Calendar.DAY_OF_YEAR) - msgCal.get(Calendar.DAY_OF_YEAR)
    return when {
        sameYear && dayDiff == 0 -> "Today · $timeStr"
        sameYear && dayDiff == 1 -> "Yesterday · $timeStr"
        else -> "${SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timestampMillis))} · $timeStr"
    }
}

@Composable
fun ChatTimeBreakDivider(
    label: String,
    modifier: Modifier = Modifier
) {
    if (label.isBlank()) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .testTag("chat_time_break_divider"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        )
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        )
    }
}
