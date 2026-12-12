package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.VoxTheme
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Replaces any currently visible popup message immediately so rapid actions
 * (like toggling the mic on/off) never queue stale popups.
 */
suspend fun SnackbarHostState.showTopMessage(
    message: String,
    duration: SnackbarDuration = SnackbarDuration.Short
) {
    currentSnackbarData?.dismiss()
    showSnackbar(message = message, duration = duration)
}

/**
 * Floating top-of-screen in-app notification pill backed by [SnackbarHostState].
 * Styled with soft rounded corners and colors drawn directly from the active app theme
 * ([MaterialTheme.colorScheme]) so it blends seamlessly with any chosen theme.
 */
@Composable
fun TopSnackbarOverlay(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    val popup = VoxTheme.popupStyle
    SnackbarHost(
        hostState = hostState,
        modifier = modifier
            .statusBarsPadding()
            .padding(
                horizontal = popup.bannerHorizontalPadding,
                vertical = if (popup.isCompact) 4.dp else 8.dp
            )
            .widthIn(max = 520.dp)
            .fillMaxWidth()
    ) { snackbarData ->
        val rawMessage = snackbarData.visuals.message
        val lower = rawMessage.lowercase()
        val isAlertTone = lower.contains("failed") ||
            lower.contains("error") ||
            lower.contains("unable") ||
            lower.contains("suspended") ||
            lower.contains("warning") ||
            lower.contains("blocked") ||
            lower.contains("muted")
        val isSuccessTone = !isAlertTone && (
            lower.contains("saved") ||
                lower.contains("sent") ||
                lower.contains("updated") ||
                lower.contains("enabled") ||
                lower.contains("connected") ||
                lower.contains("accepted") ||
                lower.contains("added") ||
                lower.contains("posted")
            )
        val isVoiceTone = !isAlertTone && (
            lower.contains("ptt") ||
                lower.contains("mic") ||
                lower.contains("voice") ||
                lower.contains("talk")
            )

        val scheme = MaterialTheme.colorScheme
        val badgeColor = if (isAlertTone) scheme.error else scheme.primary
        val badgeIconTint = if (isAlertTone) scheme.onError else scheme.onPrimary
        val baseSurface = popup.surfaceColor(vox)
        val cardStart = if (isAlertTone) {
            scheme.error.copy(alpha = 0.16f).compositeOver(baseSurface)
        } else {
            scheme.primary.copy(alpha = 0.16f).compositeOver(baseSurface)
        }
        val cardEnd = baseSurface
        val contentColor = scheme.onSurface
        val leadingIcon: ImageVector = when {
            isAlertTone -> Icons.Rounded.Warning
            isVoiceTone -> Icons.Rounded.Mic
            isSuccessTone -> Icons.Rounded.CheckCircle
            else -> Icons.Rounded.NotificationsActive
        }

        Surface(
            shape = popup.bannerShape,
            color = baseSurface,
            shadowElevation = popup.shadowElevation,
            border = popup.borderStroke(vox, accent = badgeColor),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("top_snackbar_banner")
        ) {
            VoxLayoutAccentFrame(accentColor = badgeColor) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(cardStart, cardEnd)
                        )
                    )
                    .padding(
                        start = 10.dp,
                        end = 8.dp,
                        top = if (popup.isCompact) 6.dp else 8.dp,
                        bottom = if (popup.isCompact) 6.dp else 8.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                Surface(
                    shape = CircleShape,
                    color = badgeColor,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            tint = badgeIconTint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = rawMessage,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = contentColor,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 2.dp)
                )
                snackbarData.visuals.actionLabel?.let { actionLabel ->
                    Spacer(modifier = Modifier.width(6.dp))
                    Button(
                        onClick = { snackbarData.performAction() },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = badgeColor,
                            contentColor = badgeIconTint
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(4.dp))
                Surface(
                    shape = CircleShape,
                    color = scheme.surface.copy(alpha = 0.45f),
                    modifier = Modifier.size(32.dp)
                ) {
                    IconButton(
                        onClick = { snackbarData.dismiss() },
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("top_snackbar_dismiss_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss notification",
                            tint = contentColor.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            }
        }
    }
}

/**
 * Polished, rounded, app-theme-matched in-app notification modal used for
 * incoming DM alerts, buzzes, account notices, and official broadcasts.
 */
@Composable
fun ThemedInAppNotificationDialog(
    title: String,
    message: String,
    icon: ImageVector = Icons.Rounded.NotificationsActive,
    subtitle: String? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    onAccentColor: Color = MaterialTheme.colorScheme.onPrimary,
    primaryButtonLabel: String,
    onPrimaryClick: () -> Unit,
    primaryButtonTestTag: String? = null,
    secondaryButtonLabel: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
    secondaryButtonTestTag: String? = null,
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val vox = VoxTheme.colors
    val popup = VoxTheme.popupStyle
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 84.dp.toPx() }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = true,
            dismissOnBackPress = true
        )
    ) {
        Surface(
            shape = popup.dialogShape,
            color = popup.surfaceColor(vox),
            tonalElevation = if (popup.useGlassSurface) 2.dp else 6.dp,
            shadowElevation = popup.shadowElevation,
            border = popup.borderStroke(vox, accent = accentColor),
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .widthIn(max = 360.dp)
                .offset { IntOffset(0, dragOffsetY.roundToInt()) }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { _, dragAmount ->
                            dragOffsetY += dragAmount
                        },
                        onDragEnd = {
                            if (abs(dragOffsetY) >= dismissThresholdPx) {
                                dragOffsetY = 0f
                                onDismiss()
                            } else {
                                dragOffsetY = 0f
                            }
                        },
                        onDragCancel = {
                            dragOffsetY = 0f
                        }
                    )
                }
                .testTag("themed_in_app_notification_dialog")
        ) {
            VoxLayoutAccentFrame(accentColor = accentColor) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Theme-tinted header strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    scheme.primaryContainer,
                                    scheme.secondaryContainer.copy(alpha = 0.72f)
                                )
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = accentColor,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = onAccentColor,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = scheme.onPrimaryContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onPrimaryContainer.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Body & Rounded Action Buttons
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (secondaryButtonLabel != null && onSecondaryClick != null) {
                            OutlinedButton(
                                onClick = onSecondaryClick,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, scheme.outline.copy(alpha = 0.5f)),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(40.dp)
                                    .then(
                                        if (secondaryButtonTestTag != null) {
                                            Modifier.testTag(secondaryButtonTestTag)
                                        } else {
                                            Modifier
                                        }
                                    )
                            ) {
                                Text(
                                    text = secondaryButtonLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }
                        Button(
                            onClick = onPrimaryClick,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentColor,
                                contentColor = onAccentColor
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(40.dp)
                                .then(
                                    if (primaryButtonTestTag != null) {
                                        Modifier.testTag(primaryButtonTestTag)
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                            Text(
                                text = primaryButtonLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
            }
        }
    }
}
