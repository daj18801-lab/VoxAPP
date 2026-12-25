package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardVoice
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxTheme
import kotlinx.coroutines.launch

/**
 * Compact 3-tab expandable dropdown card for Private & Group DM controls:
 * Tab 0: PTT & Audio (clean toggle rows + inline Open button on Lock-Screen PTT)
 * Tab 1: Chat & Perks (Add to Group, Scrolling Banner, Priority Chirp)
 * Tab 2: Manage (Privacy + visually separated red Block button at bottom)
 */
@Composable
fun DirectChatExpandableMenuCard(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    isGroup: Boolean,
    otherName: String,
    isSubAccount: Boolean,
    isGroupLockedOut: Boolean,
    canUseListenOnlyLiveAudio: Boolean,
    isAlwaysPttEnabled: Boolean = false,
    alwaysPttCount: Int = 0,
    alwaysPttMaxLimit: Int = 1,
    isGroupCreatorOrOwner: Boolean = false,
    isGroupAlwaysPttEnabled: Boolean = false,
    isGroupMemberAlwaysPttSelfDisabled: Boolean = false,
    isFloatingPttEnabled: Boolean,
    isLockScreenPttEnabled: Boolean,
    isVolumeDownPttEnabled: Boolean,
    isVolumeDownVoiceNoteEnabled: Boolean = false,
    isAutoPlayVoiceNotesEnabled: Boolean = false,
    isMasterAutoPlayVoiceNotesEnabled: Boolean = false,
    isMyLiveAudioListenOn: Boolean,
    isMyGroupDndOn: Boolean,
    needsOverlayPermissionForFloating: Boolean,
    needsOverlayPermissionForLockScreen: Boolean,
    hasActiveBanner: Boolean,
    disappearingOn: Boolean,
    canSendGroupUrgentAlert: Boolean,
    canManageGroupDm: Boolean,
    groupManageLabel: String,
    isAppStaff: Boolean,
    isSupportOnly: Boolean = false,
    isGroupAdminOrAppAdmin: Boolean,
    staffHelpRequested: Boolean,
    canKickOtherPaidMember: Boolean,
    canBlockContact: Boolean,
    hasFriendCustomization: Boolean = false,
    onOpenFriendCustomization: (() -> Unit)? = null,
    onRequestAdminInDm: (() -> Unit)? = null,
    onToggleAlwaysPtt: (Boolean) -> Unit = {},
    onToggleGroupCreatorAlwaysPtt: (Boolean) -> Unit = {},
    onToggleGroupMemberAlwaysPttDisabled: (Boolean) -> Unit = {},
    onToggleFloatingPtt: (Boolean) -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onToggleLockScreenPtt: (Boolean) -> Unit,
    onOpenLockScreenPtt: () -> Unit,
    onToggleVolumeDownPtt: (Boolean) -> Unit,
    onToggleVolumeDownVoiceNote: (Boolean) -> Unit = {},
    onToggleAutoPlayVoiceNotes: (Boolean) -> Unit = {},
    onToggleLiveAudio: (Boolean) -> Unit,
    onToggleGroupDnd: (Boolean) -> Unit,
    onAddToGroup: () -> Unit,
    onOpenScrollingBanner: () -> Unit,
    onOpenPriorityChirp: () -> Unit,
    onOpenGroupUrgentAlert: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenGroupManageSheet: () -> Unit,
    onToggleGroupStaffHelp: () -> Unit,
    onReportGroupUser: () -> Unit,
    onKickPaidMember: () -> Unit,
    onBlockContact: () -> Unit,
    savedMessagesCount: Int = 0,
    onOpenSavedMessages: (() -> Unit)? = null,
    maxMenuHeight: Dp = Dp.Unspecified,
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    val popup = VoxTheme.popupStyle
    val surfaceBg = popup.surfaceColor(vox)
    val contentScrollState = rememberScrollState()
    val scrollScope = rememberCoroutineScope()
    LaunchedEffect(selectedTab) {
        contentScrollState.scrollTo(0)
    }
    Surface(
        shape = popup.menuShape,
        color = surfaceBg,
        border = popup.borderStroke(vox),
        shadowElevation = (popup.shadowElevation / 2).coerceAtLeast(4.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = popup.bannerHorizontalPadding,
                vertical = if (popup.isCompact) 4.dp else 6.dp
            )
            .then(
                if (maxMenuHeight != Dp.Unspecified) {
                    Modifier.heightIn(max = maxMenuHeight)
                } else {
                    Modifier
                }
            )
            .testTag("dm_top_actions_dropdown_panel")
    ) {
        VoxLayoutAccentFrame {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (onOpenSavedMessages != null) {
                Surface(
                    onClick = onOpenSavedMessages,
                    shape = popup.menuShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.34f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("dm_open_saved_messages_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bookmark,
                                contentDescription = "Saved messages",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Saved",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (savedMessagesCount > 0) {
                                    "$savedMessagesCount saved item${if (savedMessagesCount == 1) "" else "s"} · Search & filter"
                                } else {
                                    "Saved texts, photos & videos"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (savedMessagesCount > 0) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = "$savedMessagesCount",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Open Saved",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Compact 3-Tab Segmented Switcher
            Surface(
                shape = popup.menuShape,
                color = vox.cardSurface,
                border = BorderStroke(1.dp, vox.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val tabs = listOf(
                        Triple(0, "PTT & Audio", "dm_panel_tab_ptt_audio"),
                        Triple(1, "Chat & Perks", "dm_panel_tab_chat_perks"),
                        Triple(2, "Manage", "dm_panel_tab_manage")
                    )
                    tabs.forEach { (idx, title, tag) ->
                        val selected = selectedTab == idx
                        Surface(
                            onClick = { onSelectTab(idx) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 32.dp)
                                .testTag(tag)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(contentScrollState)
                    .padding(bottom = 2.dp)
                    .testTag("dm_top_actions_dropdown_scroll_content"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
            when (selectedTab) {
                0 -> {
                    // TAB 0: PTT & AUDIO — Clean toggle rows
                    Surface(
                        shape = popup.menuShape,
                        color = vox.cardSurface,
                        border = BorderStroke(1.dp, vox.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (isGroup) {
                                if (isGroupCreatorOrOwner) {
                                    DmDropdownToggleRow(
                                        icon = Icons.Rounded.AllInclusive,
                                        iconTint = if (isGroupAlwaysPttEnabled) SafetyEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                        title = "Group Always PTT",
                                        subtitle = if (isGroupAlwaysPttEnabled) {
                                            "ON — Members auto-connect unless they opt out"
                                        } else {
                                            "OFF — Creator toggle for group-wide Always PTT"
                                        },
                                        checked = isGroupAlwaysPttEnabled,
                                        onCheckedChange = onToggleGroupCreatorAlwaysPtt,
                                        testTag = "dm_toggle_group_creator_always_ptt_button"
                                    )
                                    DmRowDivider()
                                }
                                val memberPersonalEnabled = !isGroupMemberAlwaysPttSelfDisabled
                                val effectiveGroupAlwaysPtt = isGroupAlwaysPttEnabled && memberPersonalEnabled
                                DmDropdownToggleRow(
                                    icon = Icons.Rounded.AllInclusive,
                                    iconTint = when {
                                        effectiveGroupAlwaysPtt -> SafetyEmerald
                                        isGroupMemberAlwaysPttSelfDisabled -> LiveCoral
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    title = "My Always PTT",
                                    subtitle = when {
                                        effectiveGroupAlwaysPtt ->
                                            "Active — Auto-connects on Group Live PTT"
                                        isGroupAlwaysPttEnabled && isGroupMemberAlwaysPttSelfDisabled ->
                                            "Disabled by you — Group Always PTT is ON, but you opted out"
                                        !isGroupAlwaysPttEnabled && isGroupMemberAlwaysPttSelfDisabled ->
                                            "Opted out — Won't auto-connect if owner enables it"
                                        else ->
                                            "Group Always PTT is OFF · Toggle off to stay opted out"
                                    },
                                    checked = memberPersonalEnabled,
                                    onCheckedChange = { allowPersonalAlwaysPtt ->
                                        onToggleGroupMemberAlwaysPttDisabled(!allowPersonalAlwaysPtt)
                                    },
                                    testTag = "dm_toggle_always_ptt_button"
                                )
                            } else {
                                DmDropdownToggleRow(
                                    icon = Icons.Rounded.AllInclusive,
                                    iconTint = if (isAlwaysPttEnabled) SafetyEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                    title = "Always PTT",
                                    subtitle = if (isAlwaysPttEnabled) {
                                        "Auto-connects on PTT Live ($alwaysPttCount/$alwaysPttMaxLimit)"
                                    } else {
                                        "Auto-connect when anyone hits PTT Live ($alwaysPttCount/$alwaysPttMaxLimit)"
                                    },
                                    checked = isAlwaysPttEnabled,
                                    onCheckedChange = onToggleAlwaysPtt,
                                    testTag = "dm_toggle_always_ptt_button"
                                )
                            }

                            DmRowDivider()

                            DmDropdownToggleRow(
                                icon = Icons.Rounded.GraphicEq,
                                iconTint = if (isFloatingPttEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                title = "Floating PTT",
                                subtitle = if (needsOverlayPermissionForFloating) {
                                    "Tap Allow Overlay to float over other apps"
                                } else {
                                    "Draggable walkie button"
                                },
                                checked = isFloatingPttEnabled,
                                onCheckedChange = onToggleFloatingPtt,
                                testTag = "dm_toggle_floating_ptt_button",
                                trailingAction = if (needsOverlayPermissionForFloating) {
                                    {
                                        InlineRowChipButton(
                                            label = "Allow",
                                            containerColor = ModAmber.copy(alpha = 0.18f),
                                            contentColor = ModAmber,
                                            testTag = "dm_ptt_enable_floating_overlay_button",
                                            onClick = onRequestOverlayPermission
                                        )
                                    }
                                } else null
                            )

                            DmRowDivider()

                            DmDropdownToggleRow(
                                icon = if (isLockScreenPttEnabled) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                iconTint = if (isLockScreenPttEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                title = "Lock-Screen PTT",
                                subtitle = if (needsOverlayPermissionForLockScreen) {
                                    "Overlay permission recommended"
                                } else {
                                    "Talk & switch DMs from lock screen"
                                },
                                checked = isLockScreenPttEnabled,
                                onCheckedChange = onToggleLockScreenPtt,
                                testTag = "dm_toggle_lock_screen_ptt_button",
                                trailingAction = {
                                    InlineRowChipButton(
                                        label = "Open",
                                        containerColor = if (isLockScreenPttEnabled) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        contentColor = if (isLockScreenPttEnabled) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        testTag = "dm_open_lock_screen_ptt_button",
                                        onClick = onOpenLockScreenPtt
                                    )
                                }
                            )

                            DmRowDivider()

                            DmDropdownToggleRow(
                                icon = if (isVolumeDownPttEnabled) Icons.AutoMirrored.Rounded.VolumeDown else Icons.Rounded.VolumeOff,
                                iconTint = if (isVolumeDownPttEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                title = "Vol Down PTT",
                                subtitle = "Hold Volume Down key to talk",
                                checked = isVolumeDownPttEnabled,
                                onCheckedChange = onToggleVolumeDownPtt,
                                testTag = "dm_toggle_volume_down_ptt_button"
                            )

                            DmRowDivider()

                            DmDropdownToggleRow(
                                icon = Icons.Rounded.KeyboardVoice,
                                iconTint = if (isVolumeDownVoiceNoteEnabled) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                title = "Voice Notes",
                                subtitle = if (isVolumeDownVoiceNoteEnabled) {
                                    "All Volume Down presses record voice notes"
                                } else {
                                    "Use Volume Down key for voice notes"
                                },
                                checked = isVolumeDownVoiceNoteEnabled,
                                onCheckedChange = onToggleVolumeDownVoiceNote,
                                testTag = "dm_toggle_volume_down_voice_note_button"
                            )

                            DmRowDivider()

                            DmDropdownToggleRow(
                                icon = Icons.Rounded.PlayCircle,
                                iconTint = if (isAutoPlayVoiceNotesEnabled) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                title = "Auto-Play Voice Notes",
                                subtitle = when {
                                    isAutoPlayVoiceNotesEnabled && isMasterAutoPlayVoiceNotesEnabled ->
                                        "New incoming voice notes play automatically"
                                    isAutoPlayVoiceNotesEnabled ->
                                        "Selected · Turn on Master Auto-Play to activate"
                                    else ->
                                        "Auto-play new voice notes in this chat"
                                },
                                checked = isAutoPlayVoiceNotesEnabled,
                                onCheckedChange = onToggleAutoPlayVoiceNotes,
                                testTag = "dm_autoplay_voice_notes_toggle"
                            )

                            if (canUseListenOnlyLiveAudio) {
                                DmRowDivider()

                                DmDropdownToggleRow(
                                    icon = Icons.Rounded.Podcasts,
                                    iconTint = if (isMyLiveAudioListenOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    title = "Live Audio",
                                    subtitle = "Listen-only live voice stream",
                                    checked = isMyLiveAudioListenOn,
                                    onCheckedChange = onToggleLiveAudio,
                                    testTag = "dm_toggle_live_audio_listen_button"
                                )
                            }

                            if (isGroup) {
                                DmRowDivider()

                                DmDropdownToggleRow(
                                    icon = Icons.Rounded.DoNotDisturbOn,
                                    iconTint = if (isMyGroupDndOn) LiveCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                                    title = "Group Do Not Disturb",
                                    subtitle = "Silence incoming group PTT audio",
                                    checked = isMyGroupDndOn,
                                    onCheckedChange = onToggleGroupDnd,
                                    testTag = "dm_toggle_group_dnd_button"
                                )
                            }
                        }
                    }
                }

                1 -> {
                    // TAB 1: CHAT & PERKS — Add to Group, Scrolling Banner (1 pt), Priority Chirp (1–2 pts)
                    Surface(
                        shape = popup.menuShape,
                        color = vox.cardSurface,
                        border = BorderStroke(1.dp, vox.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            var hasPreviousRow = false

                            if (!isSubAccount && !isGroupLockedOut) {
                                DmDropdownActionRow(
                                    icon = Icons.Rounded.GroupAdd,
                                    iconTint = MaterialTheme.colorScheme.primary,
                                    title = if (isGroup) "Add Member" else "Add Person",
                                    subtitle = if (isGroup) "Invite another person to this group" else "Add another person to this DM",
                                    testTag = "dm_add_user_button",
                                    onClick = onAddToGroup
                                )
                                hasPreviousRow = true
                            }

                            if (!isSubAccount) {
                                if (hasPreviousRow) DmRowDivider()
                                DmDropdownActionRow(
                                    icon = Icons.Rounded.Campaign,
                                    iconTint = ModAmber,
                                    title = if (hasActiveBanner) "Edit Urgent Banner (1 pt)" else "Urgent Broadcast Banner (1 pt)",
                                    subtitle = "Pin urgent banner & alert phones + lockscreen",
                                    badgeText = "1 pt",
                                    badgeColor = ModAmber,
                                    testTag = "dm_open_banner_dialog_button",
                                    onClick = onOpenScrollingBanner
                                )

                                if (!isGroup) {
                                    DmRowDivider()
                                    DmDropdownActionRow(
                                        icon = Icons.Rounded.NotificationsActive,
                                        iconTint = LiveCoral,
                                        title = "Priority Chirp (1–2 pts)",
                                        subtitle = "Pin this chat to the top with an urgent chirp",
                                        badgeText = "1–2 pts",
                                        badgeColor = LiveCoral,
                                        testTag = "dm_open_priority_chirp_button",
                                        onClick = onOpenPriorityChirp
                                    )
                                } else if (canSendGroupUrgentAlert) {
                                    DmRowDivider()
                                    DmDropdownActionRow(
                                        icon = Icons.Rounded.NotificationsActive,
                                        iconTint = LiveCoral,
                                        title = "Urgent Alert (All Phones)",
                                        subtitle = "Send a priority alert to everyone in group",
                                        badgeText = "URGENT",
                                        badgeColor = LiveCoral,
                                        testTag = "dm_open_group_urgent_alert_button",
                                        onClick = onOpenGroupUrgentAlert
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    // TAB 2: MANAGE — Privacy (+ group controls if group) and red Block isolated at bottom
                    Surface(
                        shape = popup.menuShape,
                        color = vox.cardSurface,
                        border = BorderStroke(1.dp, vox.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (!isGroup && onOpenFriendCustomization != null) {
                                DmDropdownActionRow(
                                    icon = Icons.Rounded.NotificationsActive,
                                    iconTint = if (hasFriendCustomization) SafetyEmerald else MaterialTheme.colorScheme.primary,
                                    title = "Nickname & Sounds",
                                    subtitle = if (hasFriendCustomization) {
                                        "Custom nickname or ringtone active · Tap to edit"
                                    } else {
                                        "Set custom nickname, call ringtone & PTT chime"
                                    },
                                    badgeText = if (hasFriendCustomization) "Custom" else null,
                                    badgeColor = SafetyEmerald,
                                    testTag = "dm_friend_customization_button",
                                    onClick = onOpenFriendCustomization
                                )
                                DmRowDivider()
                            }

                            DmDropdownActionRow(
                                icon = Icons.Rounded.Timer,
                                iconTint = if (disappearingOn) ModAmber else MaterialTheme.colorScheme.primary,
                                title = "Privacy",
                                subtitle = if (disappearingOn) {
                                    "Disappearing messages active · Tap to configure"
                                } else {
                                    "Disappearing timer & read receipts"
                                },
                                badgeText = if (disappearingOn) "Timer ON" else null,
                                badgeColor = ModAmber,
                                testTag = "dm_privacy_options_button",
                                onClick = onOpenPrivacy
                            )

                            if (canManageGroupDm) {
                                DmRowDivider()
                                val manageTint = when {
                                    isAppStaff -> LiveCoral
                                    isGroupAdminOrAppAdmin -> ModAmber
                                    else -> SafetyEmerald
                                }
                                DmDropdownActionRow(
                                    icon = if (isAppStaff || isGroupAdminOrAppAdmin) {
                                        Icons.Rounded.AdminPanelSettings
                                    } else {
                                        Icons.Rounded.SupportAgent
                                    },
                                    iconTint = manageTint,
                                    title = groupManageLabel,
                                    subtitle = "Manage members, roles & group settings",
                                    testTag = "dm_group_admin_controls_button",
                                    onClick = onOpenGroupManageSheet
                                )
                            }

                            if (isSupportOnly && onRequestAdminInDm != null) {
                                DmRowDivider()
                                DmDropdownActionRow(
                                    icon = Icons.Rounded.AdminPanelSettings,
                                    iconTint = LiveCoral,
                                    title = "Request Admin to DM",
                                    subtitle = "Notify App Admins right away to join this DM",
                                    badgeText = null,
                                    badgeColor = LiveCoral,
                                    testTag = "dm_menu_request_admin_button",
                                    onClick = onRequestAdminInDm
                                )
                            }

                            if (!isAppStaff && !isGroupLockedOut) {
                                DmRowDivider()
                                DmDropdownActionRow(
                                    icon = Icons.Rounded.SupportAgent,
                                    iconTint = if (staffHelpRequested) SafetyEmerald else ModAmber,
                                    title = if (staffHelpRequested) "End Staff & Admin Help" else "Request Staff & Admin Help",
                                    subtitle = if (staffHelpRequested) {
                                        "Close active Staff/Admin access for this DM"
                                    } else {
                                        "Notify VOX Staff & Admins to join and help"
                                    },
                                    badgeText = if (staffHelpRequested) "ACTIVE" else "HELP",
                                    badgeColor = if (staffHelpRequested) SafetyEmerald else ModAmber,
                                    testTag = "dm_request_group_staff_help_button",
                                    onClick = onToggleGroupStaffHelp
                                )
                            }

                            if (isGroup && !isGroupLockedOut) {
                                DmRowDivider()
                                DmDropdownActionRow(
                                    icon = Icons.Rounded.Flag,
                                    iconTint = LiveCoral,
                                    title = "Report User",
                                    subtitle = "Report a member in this group",
                                    testTag = "dm_group_report_user_button",
                                    onClick = onReportGroupUser
                                )
                            }

                            if (canKickOtherPaidMember) {
                                DmRowDivider()
                                DmDropdownActionRow(
                                    icon = Icons.Rounded.PersonRemove,
                                    iconTint = LiveCoral,
                                    title = "Kick Paid Member",
                                    subtitle = "Revoke paid DM access for this user",
                                    testTag = "dm_kick_paid_member_button",
                                    onClick = onKickPaidMember
                                )
                            }
                        }
                    }

                    // Visually separated red Block card at the bottom to prevent accidental taps
                    if (canBlockContact) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LiveCoral.copy(alpha = 0.09f),
                            border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.38f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onBlockContact)
                                .testTag("dm_block_contact_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 44.dp)
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(LiveCoral.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Block,
                                        contentDescription = "Block",
                                        tint = LiveCoral,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Block",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = LiveCoral
                                    )
                                    Text(
                                        text = "Stop receiving messages & calls from $otherName",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = LiveCoral.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = contentScrollState.canScrollForward,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.BottomCenter,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    surfaceBg.copy(alpha = 0.94f)
                                )
                            )
                        )
                        .clickable {
                            scrollScope.launch {
                                contentScrollState.animateScrollTo(contentScrollState.maxValue)
                            }
                        }
                        .padding(bottom = 2.dp)
                        .testTag("dm_top_actions_scroll_more_indicator")
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, vox.cardBorder)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Scroll down for more options",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "More",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
            }
        }
        }
    }
}

@Composable
private fun DmDropdownToggleRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    trailingAction: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(iconTint.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(15.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingAction != null) {
            trailingAction()
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
private fun DmDropdownActionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    testTag: String,
    badgeText: String? = null,
    badgeColor: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(15.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!badgeText.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = badgeColor.copy(alpha = 0.14f)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun InlineRowChipButton(
    label: String,
    containerColor: Color,
    contentColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        modifier = Modifier
            .heightIn(min = 28.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = contentColor
            )
        }
    }
}

@Composable
private fun DmRowDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
        modifier = Modifier.padding(start = 47.dp)
    )
}

/**
 * Compact circular icon button for the Private DM top header bar
 * (32.dp visual circle inside a 34.dp x 48.dp comfortable touch target).
 */
@Composable
fun DmHeaderCompactIconButton(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    contentColor: Color,
    testTag: String,
    enabled: Boolean = true,
    borderColor: Color? = null,
    circleSize: androidx.compose.ui.unit.Dp = 32.dp,
    touchWidth: androidx.compose.ui.unit.Dp = 34.dp,
    iconSize: androidx.compose.ui.unit.Dp = 17.dp,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(width = touchWidth, height = 48.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag)
    ) {
        Surface(
            shape = CircleShape,
            color = containerColor,
            border = borderColor?.let { BorderStroke(1.dp, it) },
            modifier = Modifier.size(circleSize)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = if (enabled) contentColor else contentColor.copy(alpha = 0.45f),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}

