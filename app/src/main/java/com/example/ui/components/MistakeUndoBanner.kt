package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.util.UUID
import kotlin.math.ceil

enum class UndoBannerTone {
    STAFF_MODERATION,
    FAST_RECOVERY,
    BLOCK_ACTION
}

data class UndoableAction(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val subtitle: String = "",
    val actionLabel: String = "Undo",
    val secondaryLabel: String? = null,
    val tone: UndoBannerTone = UndoBannerTone.FAST_RECOVERY,
    val durationMs: Long = 10_000L,
    val createdAtMs: Long = System.currentTimeMillis(),
    val onUndo: () -> Unit,
    val onSecondary: (() -> Unit)? = null
) {
    fun remainingMs(nowMs: Long = System.currentTimeMillis()): Long {
        if (durationMs <= 0L) return 0L
        val elapsed = (nowMs - createdAtMs).coerceAtLeast(0L)
        return (durationMs - elapsed).coerceAtLeast(0L)
    }

    fun remainingFraction(nowMs: Long = System.currentTimeMillis()): Float {
        if (durationMs <= 0L) return 0f
        return (remainingMs(nowMs).toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    }

    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean = remainingMs(nowMs) <= 0L
}

/**
 * Floating Material 3 Mistake Undo banner with live countdown bar.
 * Used both for Staff "Mistake Undo" windows (mute/kick/ban/role/block reversals)
 * and user Fast Undo (accidental voice notes, wrong-chat sends, quick edits, Stories).
 */
@Composable
fun MistakeUndoBanner(
    action: UndoableAction?,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onSecondary: (() -> Unit)? = null
) {
    var displayedAction by remember { mutableStateOf<UndoableAction?>(null) }
    if (action != null) {
        displayedAction = action
    }

    var progress by remember(action?.id) { mutableFloatStateOf(1f) }
    var secondsLeft by remember(action?.id) {
        mutableIntStateOf(
            if (action == null) 0 else ceil(action.durationMs / 1000.0).toInt().coerceAtLeast(1)
        )
    }

    LaunchedEffect(action?.id) {
        val current = action ?: return@LaunchedEffect
        val total = current.durationMs.coerceAtLeast(1_000L)
        val start = current.createdAtMs
        while (true) {
            val now = System.currentTimeMillis()
            val rem = (total - (now - start)).coerceAtLeast(0L)
            progress = (rem.toFloat() / total.toFloat()).coerceIn(0f, 1f)
            secondsLeft = ceil(rem / 1000.0).toInt().coerceAtLeast(0)
            if (rem <= 0L) {
                onDismiss()
                break
            }
            delay(60L)
        }
    }

    AnimatedVisibility(
        visible = action != null,
        enter = fadeIn() + slideInVertically(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            initialOffsetY = { it / 2 }
        ),
        exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 }),
        modifier = modifier
    ) {
        val current = action ?: displayedAction ?: return@AnimatedVisibility
        val accentContainer = when (current.tone) {
            UndoBannerTone.STAFF_MODERATION -> MaterialTheme.colorScheme.tertiaryContainer
            UndoBannerTone.BLOCK_ACTION -> MaterialTheme.colorScheme.errorContainer
            UndoBannerTone.FAST_RECOVERY -> MaterialTheme.colorScheme.primaryContainer
        }
        val accentColor = when (current.tone) {
            UndoBannerTone.STAFF_MODERATION -> MaterialTheme.colorScheme.tertiary
            UndoBannerTone.BLOCK_ACTION -> MaterialTheme.colorScheme.error
            UndoBannerTone.FAST_RECOVERY -> MaterialTheme.colorScheme.primary
        }
        val onAccentContainer = when (current.tone) {
            UndoBannerTone.STAFF_MODERATION -> MaterialTheme.colorScheme.onTertiaryContainer
            UndoBannerTone.BLOCK_ACTION -> MaterialTheme.colorScheme.onErrorContainer
            UndoBannerTone.FAST_RECOVERY -> MaterialTheme.colorScheme.onPrimaryContainer
        }
        val leadingIcon = when (current.tone) {
            UndoBannerTone.STAFF_MODERATION -> Icons.Rounded.History
            UndoBannerTone.BLOCK_ACTION -> Icons.Rounded.Block
            UndoBannerTone.FAST_RECOVERY -> Icons.Rounded.Undo
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .testTag("mistake_undo_banner"),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 8.dp,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(accentContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = leadingIcon,
                                contentDescription = current.title,
                                tint = onAccentContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = current.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subtitleText = buildString {
                                if (current.subtitle.isNotBlank()) {
                                    append(current.subtitle)
                                    append(" • ")
                                }
                                append("${secondsLeft}s")
                            }
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (!current.secondaryLabel.isNullOrBlank() && (onSecondary != null || current.onSecondary != null)) {
                            OutlinedButton(
                                onClick = { (onSecondary ?: current.onSecondary)?.invoke() },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("mistake_undo_secondary_button"),
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = current.secondaryLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }

                        Button(
                            onClick = onUndo,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("mistake_undo_action_button"),
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentColor,
                                contentColor = when (current.tone) {
                                    UndoBannerTone.STAFF_MODERATION -> MaterialTheme.colorScheme.onTertiary
                                    UndoBannerTone.BLOCK_ACTION -> MaterialTheme.colorScheme.onError
                                    UndoBannerTone.FAST_RECOVERY -> MaterialTheme.colorScheme.onPrimary
                                }
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = current.actionLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("mistake_undo_dismiss_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss undo banner",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp),
                        color = accentColor,
                        trackColor = accentColor.copy(alpha = 0.16f)
                    )
                }
            }
        }
    }
}
