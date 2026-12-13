package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R

/**
 * Small, calm indicator pill shown during brief Wi-Fi <-> cellular handoffs or signal drops.
 * Appears softly without alarming error chrome and clears automatically once audio returns.
 */
@Composable
fun ReconnectingAudioPill(
    visible: Boolean,
    modifier: Modifier = Modifier,
    label: String = stringResource(R.string.reconnecting_audio)
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(220)) +
            slideInVertically(animationSpec = tween(240, easing = FastOutSlowInEasing)) { -it / 2 },
        exit = fadeOut(animationSpec = tween(220)) +
            slideOutVertically(animationSpec = tween(200)) { -it / 2 },
        modifier = modifier
    ) {
        val pulseTransition = rememberInfiniteTransition(label = "reconnecting_audio_pulse")
        val dotAlpha by pulseTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "reconnecting_dot_alpha"
        )

        val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f)
        val accentTint = MaterialTheme.colorScheme.secondary
        val borderColor = accentTint.copy(alpha = 0.34f)
        val contentColor = MaterialTheme.colorScheme.onSurface

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = surfaceColor,
            contentColor = contentColor,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 6.dp,
            tonalElevation = 4.dp,
            modifier = Modifier
                .testTag("reconnecting_audio_pill")
                .semantics { liveRegion = LiveRegionMode.Polite }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(16.dp)
                ) {
                    CircularProgressIndicator(
                        strokeWidth = 1.8.dp,
                        color = accentTint,
                        trackColor = accentTint.copy(alpha = 0.18f),
                        modifier = Modifier.size(14.dp)
                    )
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .alpha(dotAlpha)
                            .clip(CircleShape)
                            .background(accentTint)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor,
                    maxLines = 1
                )
            }
        }
    }
}
