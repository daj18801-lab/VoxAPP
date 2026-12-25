package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.GlobalChatNotice
import com.example.data.GlobalNoticeCategory
import com.example.data.GlobalNoticeTarget
import androidx.compose.ui.graphics.compositeOver
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxTheme

@Stable
data class GlobalChatNoticeState(
    val notice: GlobalChatNotice? = null,
    val dismissedPublishedAtMillis: Long = 0L,
    val viewerCanClear: Boolean = false,
    val onDismissLocally: (publishedAtMillis: Long) -> Unit = {},
    val onClearGlobally: () -> Unit = {}
)

val LocalGlobalChatNotice = compositionLocalOf { GlobalChatNoticeState() }

private fun noticeAccentAndIcon(category: GlobalNoticeCategory): Pair<Color, ImageVector> =
    when (category) {
        GlobalNoticeCategory.MAINTENANCE -> ModAmber to Icons.Rounded.Build
        GlobalNoticeCategory.UPDATE -> VoiceCyan to Icons.Rounded.NewReleases
        GlobalNoticeCategory.EVENT -> SafetyEmerald to Icons.Rounded.Celebration
        GlobalNoticeCategory.NOTICE -> LiveCoral to Icons.Rounded.Campaign
    }

/**
 * Compact live status banner shown at the top of active Chat Rooms and/or Direct Messages
 * whenever an Admin or Staff member pushes a global "all rooms" / DM notice.
 */
@Composable
fun GlobalChatNoticeBanner(
    isRoomContext: Boolean,
    modifier: Modifier = Modifier
) {
    val state = LocalGlobalChatNotice.current
    val nowMs = rememberPresenceClockMillis(intervalMs = 30_000L)
    val notice = state.notice
    val shouldShow = notice != null &&
        (if (isRoomContext) notice.isLiveForRooms(nowMs) else notice.isLiveForDms(nowMs)) &&
        (notice.publishedAtMillis <= 0L || notice.publishedAtMillis != state.dismissedPublishedAtMillis)

    AnimatedVisibility(
        visible = shouldShow,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier
    ) {
        if (notice != null) {
            val cat = notice.categoryEnum()
            val (accent, icon) = noticeAccentAndIcon(cat)
            val vox = VoxTheme.colors
            val popup = VoxTheme.popupStyle
            Surface(
                shape = popup.bannerShape,
                color = accent.copy(alpha = 0.14f).compositeOver(popup.surfaceColor(vox)),
                shadowElevation = (popup.shadowElevation / 2).coerceAtLeast(1.dp),
                border = popup.borderStroke(vox, accent = accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = popup.bannerHorizontalPadding,
                        vertical = if (popup.isCompact) 3.dp else 5.dp
                    )
                    .testTag(if (isRoomContext) "room_global_notice_banner" else "dm_global_notice_banner")
            ) {
                VoxLayoutAccentFrame(accentColor = accent) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = cat.label,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = accent
                            ) {
                                Text(
                                    text = cat.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                            if (notice.title.isNotBlank()) {
                                Text(
                                    text = notice.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                            Text(
                                text = "· ${notice.remainingLabel(nowMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = notice.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (state.viewerCanClear) {
                        TextButton(
                            onClick = state.onClearGlobally,
                            modifier = Modifier.testTag("global_notice_staff_clear_button")
                        ) {
                            Text(
                                text = "End",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = LiveCoral
                            )
                        }
                    }
                    IconButton(
                        onClick = { state.onDismissLocally(notice.publishedAtMillis) },
                        modifier = Modifier
                            .size(30.dp)
                            .testTag("global_notice_dismiss_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss notice banner",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
 * Staff & Admin composer to push or clear a short live status banner across all active rooms
 * and/or DMs at once (for maintenance, app updates, or live events).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BroadcastRoomsNoticeComposerCard(
    activeNotice: GlobalChatNotice?,
    onPublishNotice: (
        category: GlobalNoticeCategory,
        targetScope: GlobalNoticeTarget,
        title: String,
        message: String,
        durationMinutes: Long,
        onDone: (Boolean) -> Unit
    ) -> Unit,
    onClearNotice: () -> Unit,
    modifier: Modifier = Modifier,
    collapsible: Boolean = false,
    initiallyExpanded: Boolean = true
) {
    var expanded by remember(collapsible, initiallyExpanded) { mutableStateOf(!collapsible || initiallyExpanded) }
    var category by remember { mutableStateOf(GlobalNoticeCategory.MAINTENANCE) }
    var targetScope by remember { mutableStateOf(GlobalNoticeTarget.ALL) }
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var durationMinutes by remember { mutableLongStateOf(60L) }
    var isPublishing by remember { mutableStateOf(false) }

    val nowMs = rememberPresenceClockMillis(intervalMs = 30_000L)
    val isLiveNow = activeNotice?.isCurrentlyLive(nowMs) == true
    val (accent, icon) = noticeAccentAndIcon(category)

    val durationPresets = listOf(
        15L to "15m",
        30L to "30m",
        60L to "1h",
        240L to "4h",
        1440L to "24h",
        0L to "Until Cleared"
    )
    val quickTemplates = listOf(
        Triple(GlobalNoticeCategory.MAINTENANCE, "Scheduled Maintenance", "Brief maintenance in 10 mins — voice & PTT may reconnect momentarily."),
        Triple(GlobalNoticeCategory.UPDATE, "App Update", "New VOX update is live! Restart the app if anything feels out of sync."),
        Triple(GlobalNoticeCategory.EVENT, "Live Event", "Community live event is starting now in Vox Chat — jump in!")
    )

    VoxChatBlockRow(
        dividerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.42f),
        modifier = modifier
            .fillMaxWidth()
            .testTag("broadcast_all_rooms_notice_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (collapsible) {
                            Modifier
                                .clickable { expanded = !expanded }
                                .testTag("broadcast_all_rooms_notice_toggle")
                        } else {
                            Modifier
                        }
                    )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Campaign,
                    contentDescription = "Broadcast All Rooms Notice",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Broadcast \"All Rooms\" Status Banner",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (collapsible && !expanded && isLiveNow && activeNotice != null) {
                            "LIVE NOW · ${activeNotice.targetScopeEnum().label} · Tap to manage"
                        } else if (collapsible && !expanded) {
                            "Tap to push a live top banner across rooms & DMs"
                        } else {
                            "Push a live top banner across active rooms & DMs at once for maintenance, updates, or events"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (collapsible && !expanded && isLiveNow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isLiveNow && collapsible && !expanded) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = "LIVE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                if (collapsible) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Collapse broadcast banner window" else "Expand broadcast banner window",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = !collapsible || expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            // Live Active Banner Preview + Clear Button
            if (isLiveNow && activeNotice != null) {
                val (liveAccent, liveIcon) = noticeAccentAndIcon(activeNotice.categoryEnum())
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = liveAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, liveAccent.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = liveIcon,
                                contentDescription = null,
                                tint = liveAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "LIVE NOW · ${activeNotice.targetScopeEnum().label} · ${activeNotice.remainingLabel(nowMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = liveAccent,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (activeNotice.title.isNotBlank()) {
                            Text(
                                text = activeNotice.title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = activeNotice.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Pushed by ${activeNotice.senderName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = onClearNotice,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.6f)),
                                modifier = Modifier.testTag("clear_active_rooms_notice_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Clear banner",
                                    tint = LiveCoral,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Clear Banner", color = LiveCoral, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Quick 1-tap presets (wrapped cleanly with no horizontal scrolling)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickTemplates.forEach { (tplCat, tplTitle, tplMsg) ->
                    Surface(
                        onClick = {
                            category = tplCat
                            title = tplTitle
                            message = tplMsg
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = "Preset: $tplTitle",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Category chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                GlobalNoticeCategory.entries.forEach { cat ->
                    val selected = category == cat
                    val (catAccent, catIcon) = noticeAccentAndIcon(cat)
                    FilterChip(
                        selected = selected,
                        onClick = { category = cat },
                        leadingIcon = {
                            Icon(
                                imageVector = catIcon,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = catAccent,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        ),
                        modifier = Modifier.testTag("notice_category_${cat.name.lowercase()}")
                    )
                }
            }

            // Target scope chips (Rooms & DMs / Rooms Only / DMs Only)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GlobalNoticeTarget.entries.forEach { scope ->
                    val selected = targetScope == scope
                    Surface(
                        onClick = { targetScope = scope },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("notice_target_${scope.name.lowercase()}")
                    ) {
                        Text(
                            text = scope.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Duration selector (wrapped cleanly with no horizontal scrolling)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                durationPresets.forEach { (mins, label) ->
                    val selected = durationMinutes == mins
                    FilterChip(
                        selected = selected,
                        onClick = { durationMinutes = mins },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 50) title = it },
                label = { Text("Short Title (optional)") },
                placeholder = { Text("e.g., Maintenance at 9 PM") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("broadcast_rooms_notice_title_input")
            )

            OutlinedTextField(
                value = message,
                onValueChange = { if (it.length <= 220) message = it },
                label = { Text("Banner Message (${message.length}/220)") },
                placeholder = { Text("Short status shown across active rooms/DMs...") },
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("broadcast_rooms_notice_message_input")
            )

            Button(
                onClick = {
                    if (message.isNotBlank() && !isPublishing) {
                        isPublishing = true
                        onPublishNotice(
                            category,
                            targetScope,
                            title.trim(),
                            message.trim(),
                            durationMinutes
                        ) { ok ->
                            isPublishing = false
                            if (ok) {
                                title = ""
                                message = ""
                            }
                        }
                    }
                },
                enabled = message.isNotBlank() && !isPublishing,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("broadcast_rooms_notice_publish_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Send,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isPublishing) "Pushing Banner..." else "Push Banner to ${targetScope.label}",
                    fontWeight = FontWeight.Bold
                )
            }
                }
            }
        }
    }
}
