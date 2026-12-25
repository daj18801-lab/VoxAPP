package com.example.ui.components

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.VoxTheme

/**
 * Lightweight local preferences tracking new-user onboarding tour & quick-start card dismissal.
 */
object VoxQuickStartPrefs {
    private const val PREFS_NAME = "vox_quick_start_prefs"

    fun hasSeenWelcomeTour(context: Context, userId: String): Boolean {
        if (userId.isBlank()) return true
        return runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean("tour_seen_$userId", false)
        }.getOrDefault(false)
    }

    fun markWelcomeTourSeen(context: Context, userId: String) {
        if (userId.isBlank()) return
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean("tour_seen_$userId", true)
                .apply()
        }
    }

    fun hasCompletedQuickPermissionsSetup(context: Context, userId: String): Boolean {
        if (userId.isBlank()) return true
        return runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean("quick_permissions_setup_done_$userId", false)
        }.getOrDefault(false)
    }

    fun markQuickPermissionsSetupCompleted(context: Context, userId: String) {
        if (userId.isBlank()) return
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean("quick_permissions_setup_done_$userId", true)
                .apply()
        }
    }

    fun isQuickStartCardDismissed(context: Context, userId: String): Boolean {
        if (userId.isBlank()) return true
        return runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean("quick_card_dismissed_$userId", false)
        }.getOrDefault(false)
    }

    fun dismissQuickStartCard(context: Context, userId: String) {
        if (userId.isBlank()) return
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean("quick_card_dismissed_$userId", true)
                .apply()
        }
    }

    fun isFriendsStoriesCollapsed(context: Context, userId: String): Boolean {
        if (userId.isBlank()) return false
        return runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean("friends_stories_collapsed_v3_$userId", false)
        }.getOrDefault(false)
    }

    fun setFriendsStoriesCollapsed(context: Context, userId: String, collapsed: Boolean) {
        if (userId.isBlank()) return
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean("friends_stories_collapsed_v3_$userId", collapsed)
                .apply()
        }
    }
}

/**
 * Unified atmospheric gradient cover banner for Profile & User Profile hero cards.
 */
@Composable
fun VoxProfileCoverBanner(
    accentHex: String,
    height: Dp = 74.dp,
    modifier: Modifier = Modifier,
    useTealToViolet: Boolean = false
) {
    val vox = VoxTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val parsedAccent = remember(accentHex) {
        runCatching { parseHexColor(accentHex) }.getOrNull()
    } ?: primary

    val bannerColors = if (useTealToViolet) {
        listOf(
            vox.signatureGradientStart,
            vox.signatureGradientMid,
            vox.signatureGradientEnd
        )
    } else {
        listOf(
            parsedAccent.copy(alpha = 0.88f),
            primary.copy(alpha = 0.78f),
            secondary.copy(alpha = 0.65f)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(
                Brush.linearGradient(colors = bannerColors)
            )
    ) {
        // Subtle luminous sheen overlay for studio depth
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.14f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.14f)
                        )
                    )
                )
        )
    }
}

/**
 * Unified chat-tab-style edge-to-edge rectangular block with hairline bottom divider.
 * Matches [com.example.ui.screens.SnapChatFeedRow] so lists and sections across the app
 * share one cohesive visual rhythm driven by the active theme.
 */
@Composable
fun VoxChatBlockRow(
    modifier: Modifier = Modifier,
    backgroundColor: Color = VoxTheme.colors.cardSurface,
    dividerColor: Color = VoxTheme.colors.cardBorder,
    dividerThickness: Dp = 1.dp,
    showDivider: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RectangleShape,
        color = backgroundColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
            if (showDivider) {
                HorizontalDivider(
                    thickness = dividerThickness,
                    color = dividerColor
                )
            }
        }
    }
}

/**
 * Unified chat-tab-style edge-to-edge section header matching `ChatsGroupSectionHeader`.
 */
@Composable
fun VoxChatBlockSectionHeader(
    title: String,
    count: Int? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    val vox = VoxTheme.colors
    Surface(
        shape = RectangleShape,
        color = vox.cardSurface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.7.sp
                    ),
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (count != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accentColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = count.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
                if (trailing != null) {
                    Spacer(modifier = Modifier.weight(1f))
                    trailing()
                }
            }
            HorizontalDivider(color = vox.cardBorder)
        }
    }
}

/**
 * Renders the active layout's subtle chrome accent bar (top studio accent bar for Executive/Top Tabs,
 * or subtle tinted strip for glass/rail layouts) inside popup banners, dialogs, menus, and sheets.
 */
@Composable
fun VoxLayoutTopAccentStrip(
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    val style = VoxTheme.popupStyle
    val vox = VoxTheme.colors
    if (style.useTopAccentBar) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(accentColor, vox.signatureGradientEnd)
                    )
                )
        )
    }
}

/**
 * Wraps popup/banner/menu content with an optional left or right accent rail when the user's
 * active app layout is Side Rail or Right Thumb Rail, plus a top accent bar for Executive/Top Tabs.
 */
@Composable
fun VoxLayoutAccentFrame(
    accentColor: Color = MaterialTheme.colorScheme.primary,
    content: @Composable ColumnScope.() -> Unit
) {
    val style = VoxTheme.popupStyle
    val vox = VoxTheme.colors
    if (style.useLeftAccentRail || style.useRightAccentRail) {
        val railWidth = 3.5.dp
        val gradientColors = listOf(accentColor, vox.signatureGradientEnd)
        val drawLeft = style.useLeftAccentRail
        val drawRight = style.useRightAccentRail
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawWithContent {
                    drawContent()
                    val railPx = railWidth.toPx().coerceAtMost(size.width)
                    if (railPx > 0f && size.height > 0f) {
                        val brush = Brush.verticalGradient(
                            colors = gradientColors,
                            startY = 0f,
                            endY = size.height
                        )
                        if (drawLeft) {
                            drawRect(
                                brush = brush,
                                topLeft = Offset.Zero,
                                size = Size(railPx, size.height)
                            )
                        }
                        if (drawRight) {
                            drawRect(
                                brush = brush,
                                topLeft = Offset((size.width - railPx).coerceAtLeast(0f), 0f),
                                size = Size(railPx, size.height)
                            )
                        }
                    }
                }
                .padding(
                    start = if (drawLeft) railWidth else 0.dp,
                    end = if (drawRight) railWidth else 0.dp
                ),
            content = content
        )
    } else {
        Column(modifier = Modifier.fillMaxWidth()) {
            VoxLayoutTopAccentStrip(accentColor = accentColor)
            content()
        }
    }
}

/**
 * Unified chat-tab-style empty state block with glowing icon halo, friendly copy, and optional pill CTA.
 */
@Composable
fun VoxEmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    actionLabel: String? = null,
    actionIcon: ImageVector? = null,
    actionTestTag: String? = null,
    onActionClick: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryActionClick: (() -> Unit)? = null
) {
    val vox = VoxTheme.colors
    Surface(
        shape = RectangleShape,
        color = vox.cardSurface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.22f),
                                accentColor.copy(alpha = 0.06f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.30f)),
                    modifier = Modifier.size(54.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 320.dp)
            )
            if (!actionLabel.isNullOrBlank() && onActionClick != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onActionClick,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        modifier = Modifier
                            .then(if (actionTestTag != null) Modifier.testTag(actionTestTag) else Modifier)
                    ) {
                        if (actionIcon != null) {
                            Icon(
                                imageVector = actionIcon,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    if (!secondaryActionLabel.isNullOrBlank() && onSecondaryActionClick != null) {
                        OutlinedButton(
                            onClick = onSecondaryActionClick,
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = secondaryActionLabel,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = vox.cardBorder)
        }
    }
}

/**
 * Dismissible Quick-Start welcome block shown to new users on the Chats screen.
 */
@Composable
fun NewUserQuickStartBanner(
    displayName: String,
    onStartChat: () -> Unit,
    onOpenRooms: () -> Unit,
    onOpenTour: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val firstName = displayName.trim().substringBefore(" ").ifBlank { "there" }
    val vox = VoxTheme.colors
    Surface(
        shape = RectangleShape,
        color = vox.cardSurface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("new_user_quick_start_banner")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f)
                            )
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Welcome to VOX",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Welcome to VOX, $firstName!",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Quick shortcuts to start talking & exploring",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("dismiss_quick_start_banner")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss welcome tips",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickStartShortcutChip(
                    icon = Icons.Rounded.ChatBubble,
                    label = "New Chat",
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = onStartChat,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_start_new_chat")
                )
                QuickStartShortcutChip(
                    icon = Icons.Rounded.GraphicEq,
                    label = "Live Rooms",
                    tint = SafetyEmerald,
                    onClick = onOpenRooms,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_start_rooms")
                )
                QuickStartShortcutChip(
                    icon = Icons.Rounded.HelpOutline,
                    label = "Quick Tour",
                    tint = MaterialTheme.colorScheme.secondary,
                    onClick = onOpenTour,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_start_tour")
                )
            }
            HorizontalDivider(color = vox.cardBorder)
        }
    }
}

@Composable
private fun QuickStartShortcutChip(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = tint.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.28f)),
        modifier = modifier.height(44.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Interactive, tabbed VOX Feature Guide opened from the top `?` icon and quick tour shortcuts.
 */
@Composable
fun VoxWelcomeGuideDialog(
    onDismiss: () -> Unit
) {
    VoxFeatureGuideDialog(onDismiss = onDismiss)
}

/**
 * Unified, compact, executive dialog container used across VOX popups so every modal
 * shares sleek proportions, subtle border framing, crisp typography, and compact controls.
 */
@Composable
fun VoxCompactDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    maxWidth: Dp = 356.dp,
    widthFraction: Float = 0.88f,
    accentBorderColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val vox = VoxTheme.colors
    val popupStyle = VoxTheme.popupStyle
    val accent = accentBorderColor ?: MaterialTheme.colorScheme.primary
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        EnableVolumeDownPttInDialog()
        Surface(
            shape = popupStyle.dialogShape,
            color = popupStyle.surfaceColor(vox),
            tonalElevation = if (popupStyle.useGlassSurface) 4.dp else 2.dp,
            shadowElevation = popupStyle.shadowElevation,
            border = popupStyle.borderStroke(vox, accentBorderColor),
            modifier = modifier
                .fillMaxWidth(widthFraction)
                .widthIn(max = maxWidth)
        ) {
            VoxLayoutAccentFrame(
                accentColor = accent,
                content = content
            )
        }
    }
}

/**
 * Slim executive dialog header bar with a compact tinted icon badge, crisp title/subtitle, and close button.
 */
@Composable
fun VoxCompactDialogHeader(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    onDismiss: (() -> Unit)? = null,
    closeTestTag: String? = null
) {
    val vox = VoxTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(vox.subtleCardSurface.copy(alpha = 0.72f))
            .padding(
                start = 14.dp,
                end = if (onDismiss != null) 6.dp else 14.dp,
                top = 10.dp,
                bottom = 10.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (icon != null) {
            Surface(
                shape = CircleShape,
                color = accentColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (onDismiss != null) {
            Surface(
                shape = CircleShape,
                color = vox.iconCircleContainer,
                modifier = Modifier.size(32.dp)
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (closeTestTag != null) Modifier.testTag(closeTestTag) else Modifier)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = vox.iconCircleContent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
    HorizontalDivider(color = vox.cardBorder.copy(alpha = 0.75f))
}

/**
 * Slim executive dialog footer bar with unified pill action buttons.
 */
@Composable
fun VoxCompactDialogFooter(
    modifier: Modifier = Modifier,
    leadingContent: (@Composable RowScope.() -> Unit)? = null,
    dismissLabel: String? = "Cancel",
    dismissTestTag: String? = null,
    onDismiss: (() -> Unit)? = null,
    confirmLabel: String? = null,
    confirmEnabled: Boolean = true,
    confirmContainerColor: Color = MaterialTheme.colorScheme.primary,
    confirmContentColor: Color = MaterialTheme.colorScheme.onPrimary,
    confirmTestTag: String? = null,
    onConfirm: (() -> Unit)? = null
) {
    HorizontalDivider(color = VoxTheme.colors.cardBorder.copy(alpha = 0.75f))
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (leadingContent != null) {
            leadingContent()
        }
        Spacer(modifier = Modifier.weight(1f))
        if (!dismissLabel.isNullOrBlank() && onDismiss != null) {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .then(if (dismissTestTag != null) Modifier.testTag(dismissTestTag) else Modifier)
            ) {
                Text(
                    text = dismissLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
        if (!confirmLabel.isNullOrBlank() && onConfirm != null) {
            Button(
                onClick = onConfirm,
                enabled = confirmEnabled,
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = confirmContainerColor,
                    contentColor = confirmContentColor
                ),
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .then(if (confirmTestTag != null) Modifier.testTag(confirmTestTag) else Modifier)
            ) {
                Text(
                    text = confirmLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            }
        }
    }
}

