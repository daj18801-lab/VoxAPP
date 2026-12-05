package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Eject
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.view.KeyEvent
import android.view.Window
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.example.data.Friendship
import com.example.data.SafetyReport
import com.example.data.StaffTier
import com.example.media.LivePttSessionManager
import com.example.notifications.DirectMessageNotificationPrefs
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.VoiceCyan

/**
 * Allows hardware Volume Down Push-to-Talk to keep working while a Compose [Dialog] or
 * [AlertDialog] window holds focus (for example, when long-pressing a user in the Chat Room
 * or DM user list). Without this, Android routes Volume Down key events to the Dialog's own
 * window instead of [com.example.MainActivity.dispatchKeyEvent].
 */
@Composable
fun EnableVolumeDownPttInDialog() {
    val view = LocalView.current
    val context = LocalContext.current
    val dialogWindow = (view.parent as? DialogWindowProvider)?.window
    DisposableEffect(dialogWindow, context) {
        if (dialogWindow == null) {
            return@DisposableEffect onDispose {}
        }
        val originalCallback = dialogWindow.callback
        if (originalCallback == null) {
            return@DisposableEffect onDispose {}
        }
        var isVolumeDownPttHeld = false
        val releaseIfHeld = {
            if (isVolumeDownPttHeld) {
                isVolumeDownPttHeld = false
                LivePttSessionManager.handleHardwarePttKey(context, pressed = false)
            }
        }
        val wrappedCallback = object : Window.Callback by originalCallback {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN &&
                    DirectMessageNotificationPrefs.isVolumeDownPttEnabled(context)
                ) {
                    when (event.action) {
                        KeyEvent.ACTION_DOWN -> {
                            if (event.repeatCount == 0) {
                                if (LivePttSessionManager.handleHardwarePttKey(context, pressed = true)) {
                                    isVolumeDownPttHeld = true
                                    LivePttSessionManager.triggerPttHaptic(context)
                                    return true
                                }
                            } else if (isVolumeDownPttHeld) {
                                return true
                            }
                        }
                        KeyEvent.ACTION_UP -> {
                            if (isVolumeDownPttHeld) {
                                isVolumeDownPttHeld = false
                                LivePttSessionManager.handleHardwarePttKey(context, pressed = false)
                                return true
                            }
                        }
                    }
                } else if (event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN && isVolumeDownPttHeld) {
                    releaseIfHeld()
                }
                return originalCallback.dispatchKeyEvent(event)
            }

            override fun onWindowFocusChanged(hasFocus: Boolean) {
                if (!hasFocus) {
                    releaseIfHeld()
                }
                originalCallback.onWindowFocusChanged(hasFocus)
            }
        }
        dialogWindow.callback = wrappedCallback
        onDispose {
            releaseIfHeld()
            if (dialogWindow.callback === wrappedCallback) {
                dialogWindow.callback = originalCallback
            }
        }
    }
}

/**
 * Shared popup menu displayed when long-pressing a username in either the
 * Chat Room User List or the Private / Group DM User List.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UserListLongPressMenuDialog(
    targetUserId: String,
    targetDisplayName: String,
    targetColorHex: String,
    targetPhotoBase64: String,
    targetTier: StaffTier,
    targetRoleSubtitle: String,
    lastSeenLabel: String? = null,
    isTargetRoomLeader: Boolean,
    currentUserId: String,
    friendship: Friendship?,
    onAddFriend: () -> Unit,
    onAcceptFriendRequest: (Friendship) -> Unit,
    onPrivateMessage: () -> Unit,
    onViewProfile: () -> Unit,
    isTargetMuted: Boolean = false,
    isTargetRoomAdmin: Boolean = false,
    modSectionTitle: String = "Admin, Staff & Room Admin Controls",
    banActionLabel: String = "Ban from Room",
    makeRoomAdminLabel: String = "Make Room Admin",
    removeRoomAdminLabel: String = "Remove Room Admin",
    openReportCount: Int = 0,
    onViewReport: (() -> Unit)? = null,
    onSendWarning: (() -> Unit)? = null,
    onMuteToggle: ((Boolean) -> Unit)? = null,
    onBounce: (() -> Unit)? = null,
    onBan: (() -> Unit)? = null,
    onToggleRoomAdmin: (() -> Unit)? = null,
    isTargetBlocked: Boolean = false,
    onBlockToggle: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val staffQuickActions = LocalStaffUserQuickActions.current
    val showFullStaffControls = staffQuickActions != null &&
        staffQuickActions.isStaff &&
        targetUserId.isNotBlank() &&
        targetUserId != currentUserId
    val staffSnapshot = if (showFullStaffControls) {
        staffQuickActions!!.resolveSnapshot(
            targetUserId = targetUserId,
            fallbackName = targetDisplayName,
            fallbackTier = targetTier
        )
    } else {
        null
    }

    val hasModControls = onViewReport != null ||
        onSendWarning != null ||
        onMuteToggle != null ||
        onBounce != null ||
        onBan != null ||
        onToggleRoomAdmin != null

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        EnableVolumeDownPttInDialog()
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 14.dp,
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
            ),
            modifier = Modifier
                .fillMaxWidth(0.80f)
                .widthIn(max = 310.dp)
                .padding(vertical = 8.dp)
                .testTag("user_list_long_press_popup")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Compact Header: avatar + colored username + badges + close button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SpeakingAvatarCircle(
                        displayName = targetDisplayName,
                        colorHex = targetColorHex,
                        speakingLevel = 0f,
                        micActive = false,
                        size = 28.dp,
                        photoBase64 = targetPhotoBase64,
                        userId = targetUserId
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = targetDisplayName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = usernameColor(
                                    targetTier,
                                    isRoomLeader = isTargetRoomLeader,
                                    userId = targetUserId
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .openReportUsernameBorder(targetUserId)
                            )
                            StaffTierBadge(tier = targetTier)
                        }
                        if (targetRoleSubtitle.isNotBlank() || !lastSeenLabel.isNullOrBlank()) {
                            val combinedSubtitle = listOfNotNull(
                                targetRoleSubtitle.takeIf { it.isNotBlank() },
                                lastSeenLabel?.takeIf { it.isNotBlank() }
                            ).joinToString(" · ")
                            Text(
                                text = combinedSubtitle,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("user_list_popup_close_button")
                    ) {
                        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close user menu",
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                // Compact 3-action primary bar: Friend · Message · Profile
                val friendAccepted = friendship?.isAccepted() == true
                val friendIncoming = friendship?.isIncomingFor(currentUserId) == true
                val friendOutgoing = friendship?.isOutgoingFor(currentUserId) == true
                val friendLabel = when {
                    friendAccepted -> "Friends"
                    friendIncoming -> "Accept"
                    friendOutgoing -> "Sent"
                    else -> "Add Friend"
                }
                val friendIcon = when {
                    friendAccepted -> Icons.Rounded.CheckCircle
                    friendOutgoing -> Icons.Rounded.HowToReg
                    else -> Icons.Rounded.PersonAdd
                }
                val friendEnabled = !friendAccepted && !friendOutgoing
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    UserListPopupCompactTile(
                        icon = friendIcon,
                        label = friendLabel,
                        tint = if (friendEnabled || friendAccepted) SafetyEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                        enabled = friendEnabled,
                        testTag = "user_list_popup_add_friend",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (friendIncoming && friendship != null) {
                                onAcceptFriendRequest(friendship)
                            } else if (!friendAccepted && !friendOutgoing) {
                                onAddFriend()
                            }
                            onDismiss()
                        }
                    )
                    UserListPopupCompactTile(
                        icon = Icons.Rounded.Mail,
                        label = "Message",
                        tint = VoiceCyan,
                        enabled = true,
                        testTag = "user_list_popup_private_message",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onDismiss()
                            onPrivateMessage()
                        }
                    )
                    UserListPopupCompactTile(
                        icon = Icons.Rounded.Person,
                        label = "Profile",
                        tint = SnapBlue,
                        enabled = true,
                        testTag = "user_list_popup_view_profile",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onDismiss()
                            onViewProfile()
                        }
                    )
                }

                // 4. Admin, Staff & Room Admin Controls (2-column compact grid)
                if (hasModControls) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Text(
                        text = modSectionTitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        fontWeight = FontWeight.Bold,
                        color = ModAmber,
                        modifier = Modifier.padding(start = 2.dp)
                    )

                    val modActions = buildList<@Composable (Modifier) -> Unit> {
                        if (onViewReport != null) {
                            add { mod ->
                                UserListPopupActionRow(
                                    icon = Icons.Rounded.Flag,
                                    label = if (openReportCount > 0) "Reports ($openReportCount)" else "View Report",
                                    tint = if (openReportCount > 0) LiveCoral else ModAmber,
                                    enabled = true,
                                    testTag = "user_list_popup_view_report",
                                    modifier = mod,
                                    onClick = {
                                        onDismiss()
                                        onViewReport()
                                    }
                                )
                            }
                        }
                        if (onSendWarning != null) {
                            add { mod ->
                                UserListPopupActionRow(
                                    icon = Icons.Rounded.Warning,
                                    label = "Send Warning",
                                    tint = ModAmber,
                                    enabled = true,
                                    testTag = "user_list_popup_send_warning",
                                    modifier = mod,
                                    onClick = {
                                        onDismiss()
                                        onSendWarning()
                                    }
                                )
                            }
                        }
                        if (onMuteToggle != null) {
                            add { mod ->
                                UserListPopupActionRow(
                                    icon = if (isTargetMuted) Icons.AutoMirrored.Rounded.VolumeUp else Icons.Rounded.MicOff,
                                    label = if (isTargetMuted) "Unmute User" else "Mute User",
                                    tint = ModAmber,
                                    enabled = true,
                                    testTag = "user_list_popup_mute",
                                    modifier = mod,
                                    onClick = {
                                        onMuteToggle(!isTargetMuted)
                                        onDismiss()
                                    }
                                )
                            }
                        }
                        if (onBounce != null) {
                            add { mod ->
                                UserListPopupActionRow(
                                    icon = Icons.Rounded.Eject,
                                    label = "Bounce (24h)",
                                    tint = ModAmber,
                                    enabled = true,
                                    testTag = "user_list_popup_bounce",
                                    modifier = mod,
                                    onClick = {
                                        onBounce()
                                        onDismiss()
                                    }
                                )
                            }
                        }
                        if (onBan != null) {
                            add { mod ->
                                UserListPopupActionRow(
                                    icon = Icons.Rounded.Gavel,
                                    label = banActionLabel,
                                    tint = LiveCoral,
                                    enabled = true,
                                    testTag = "user_list_popup_ban",
                                    modifier = mod,
                                    onClick = {
                                        onBan()
                                        onDismiss()
                                    }
                                )
                            }
                        }
                        if (onToggleRoomAdmin != null) {
                            add { mod ->
                                UserListPopupActionRow(
                                    icon = Icons.Rounded.VerifiedUser,
                                    label = if (isTargetRoomAdmin) removeRoomAdminLabel else makeRoomAdminLabel,
                                    tint = SafetyEmerald,
                                    enabled = true,
                                    testTag = "user_list_popup_make_room_admin",
                                    modifier = mod,
                                    onClick = {
                                        onToggleRoomAdmin()
                                        onDismiss()
                                    }
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        modActions.chunked(2).forEach { rowActions ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                rowActions.forEach { renderAction ->
                                    renderAction(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // 4b. Full Admin Console / Support Console User Controls (compact chips inside popup)
                if (staffQuickActions != null && staffSnapshot != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    StaffUserQuickControlsSection(
                        staffQuickActions = staffQuickActions,
                        staffSnapshot = staffSnapshot,
                        onDismissParent = onDismiss,
                        compact = true
                    )
                }

                // Optional Block / Unblock for 1-on-1 DM
                if (onBlockToggle != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    UserListPopupActionRow(
                        icon = Icons.Rounded.Block,
                        label = if (isTargetBlocked) "Unblock User" else "Block User",
                        tint = if (isTargetBlocked) SafetyEmerald else LiveCoral,
                        enabled = true,
                        testTag = "user_list_popup_block",
                        onClick = {
                            onDismiss()
                            onBlockToggle()
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StaffUserQuickControlsSection(
    staffQuickActions: StaffUserQuickController,
    staffSnapshot: StaffUserQuickSnapshot,
    onDismissParent: () -> Unit,
    sectionTitle: String? = null,
    compact: Boolean = false
) {
    val sectionAccent = if (staffQuickActions.isAdmin) {
        usernameColor(StaffTier.ADMIN)
    } else {
        usernameColor(StaffTier.SUPPORT)
    }
    Text(
        text = sectionTitle ?: if (staffQuickActions.isAdmin) {
            "Admin Console · User Controls"
        } else {
            "Support Staff · User Controls"
        },
        style = if (compact) {
            MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp)
        } else {
            MaterialTheme.typography.labelLarge
        },
        fontWeight = FontWeight.Bold,
        color = sectionAccent,
        modifier = Modifier.padding(top = if (compact) 0.dp else 2.dp, start = 2.dp)
    )

    // Status badges (matches Admin Console Users card pills)
    val hasStatusPills = staffSnapshot.isPrimaryOwner ||
        staffSnapshot.isBusinessAccount ||
        staffSnapshot.isGloballyBanned ||
        staffSnapshot.isCurrentlySuspended ||
        staffSnapshot.isMessagingDisabled
    if (hasStatusPills) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
        ) {
            if (staffSnapshot.isPrimaryOwner) {
                StaffStatusPill(label = "APP OWNER", color = usernameColor(StaffTier.ADMIN))
            }
            if (staffSnapshot.isBusinessAccount) {
                StaffStatusPill(
                    label = "BUSINESS",
                    color = usernameColor(StaffTier.USER, isBusiness = true)
                )
            }
            if (staffSnapshot.isGloballyBanned) {
                StaffStatusPill(label = "BANNED", color = LiveCoral)
            }
            if (staffSnapshot.isCurrentlySuspended) {
                StaffStatusPill(label = "SUSPENDED", color = ModAmber)
            }
            if (staffSnapshot.isMessagingDisabled) {
                StaffStatusPill(label = "NO MSG", color = LiveCoral)
            }
        }
    }

    if (staffQuickActions.isAdmin) {
        val adminChipsContent: @Composable () -> Unit = {
            StaffQuickControlChipButton(
                icon = Icons.Rounded.Folder,
                label = if (staffSnapshot.fileReportCount > 0) {
                    "Notes (${staffSnapshot.fileReportCount})"
                } else {
                    "Notes"
                },
                tint = if (staffSnapshot.fileReportCount > 0) ModAmber else MaterialTheme.colorScheme.primary,
                testTag = "user_list_popup_notes",
                compact = compact,
                onClick = {
                    onDismissParent()
                    staffQuickActions.openUserFileNotes(staffSnapshot)
                }
            )
            StaffQuickControlChipButton(
                icon = Icons.Rounded.VisibilityOff,
                label = "Activity Peek",
                tint = VoiceCyan,
                testTag = "user_list_popup_activity_peek",
                compact = compact,
                onClick = {
                    onDismissParent()
                    staffQuickActions.openActivityLimitPeek(staffSnapshot)
                }
            )
            StaffQuickControlChipButton(
                icon = Icons.Rounded.History,
                label = "History Lookup",
                tint = usernameColor(StaffTier.ADMIN),
                testTag = "user_list_popup_admin_history_lookup",
                compact = compact,
                onClick = {
                    onDismissParent()
                    staffQuickActions.openAdminHistoryLookup(staffSnapshot)
                }
            )
            if (!staffSnapshot.isPrimaryOwner) {
                StaffQuickControlChipButton(
                    icon = Icons.Rounded.Tune,
                    label = "Features / Timers",
                    tint = ModAmber,
                    testTag = "user_list_popup_features_timers",
                    compact = compact,
                    onClick = {
                        onDismissParent()
                        staffQuickActions.openFeatureRestrictions(staffSnapshot)
                    }
                )
                if (staffSnapshot.isCurrentlySuspended || staffSnapshot.isGloballyBanned) {
                    StaffQuickControlChipButton(
                        icon = Icons.Rounded.LockOpen,
                        label = "Unban / Lift",
                        tint = SafetyEmerald,
                        testTag = "user_list_popup_lift_suspension",
                        compact = compact,
                        onClick = {
                            onDismissParent()
                            staffQuickActions.liftSuspension(staffSnapshot)
                        }
                    )
                }
            }
            StaffQuickControlChipButton(
                icon = Icons.Rounded.NotificationsActive,
                label = "Alert",
                tint = ModAmber,
                testTag = "user_list_popup_send_alert",
                compact = compact,
                onClick = {
                    onDismissParent()
                    staffQuickActions.openSendAlert(staffSnapshot)
                }
            )
            if (!staffSnapshot.isPrimaryOwner) {
                StaffQuickControlChipButton(
                    icon = Icons.Rounded.PowerSettingsNew,
                    label = "Reset Session",
                    tint = LiveCoral,
                    testTag = "user_list_popup_force_disconnect",
                    compact = compact,
                    onClick = {
                        onDismissParent()
                        staffQuickActions.openForceDisconnectSession(staffSnapshot)
                    }
                )
            }
            StaffQuickControlChipButton(
                icon = Icons.Rounded.Edit,
                label = "Rename / Edit",
                tint = MaterialTheme.colorScheme.onSurface,
                testTag = "user_list_popup_rename_edit",
                compact = compact,
                onClick = {
                    onDismissParent()
                    staffQuickActions.openEditUser(staffSnapshot)
                }
            )
            StaffQuickControlChipButton(
                icon = Icons.Rounded.SwapHoriz,
                label = "Send to Room",
                tint = VoiceCyan,
                testTag = "user_list_popup_send_to_room",
                compact = compact,
                onClick = {
                    onDismissParent()
                    staffQuickActions.openSendToRoom(staffSnapshot)
                }
            )
            StaffQuickControlChipButton(
                icon = Icons.Rounded.SupportAgent,
                label = "Send to Support",
                tint = SafetyEmerald,
                testTag = "user_list_popup_send_to_support",
                compact = compact,
                onClick = {
                    onDismissParent()
                    staffQuickActions.openSendToSupport(staffSnapshot)
                }
            )
            StaffQuickControlChipButton(
                icon = Icons.Rounded.AdminPanelSettings,
                label = if (staffSnapshot.tier == StaffTier.ADMIN) "Remove Admin" else "Make Admin",
                tint = usernameColor(StaffTier.ADMIN),
                testTag = "user_list_popup_toggle_admin",
                compact = compact,
                onClick = {
                    onDismissParent()
                    staffQuickActions.toggleAdminTier(staffSnapshot)
                }
            )
            StaffQuickControlChipButton(
                icon = Icons.Rounded.SupportAgent,
                label = if (staffSnapshot.tier == StaffTier.SUPPORT) "Remove Support" else "Make Support",
                tint = usernameColor(StaffTier.SUPPORT),
                testTag = "user_list_popup_toggle_support",
                compact = compact,
                onClick = {
                    onDismissParent()
                    staffQuickActions.toggleSupportTier(staffSnapshot)
                }
            )
            if (staffSnapshot.isBusinessAccount) {
                StaffQuickControlChipButton(
                    icon = Icons.Rounded.Business,
                    label = "Remove Business",
                    tint = LiveCoral,
                    testTag = "user_list_popup_remove_business",
                    compact = compact,
                    onClick = {
                        onDismissParent()
                        staffQuickActions.openRevokeBusiness(staffSnapshot)
                    }
                )
            }
        }
        if (compact) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("user_list_popup_full_staff_controls"),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                adminChipsContent()
            }
        } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("user_list_popup_full_staff_controls"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StaffAdminControlGroupCard(title = "Inspect & Files") {
                StaffQuickControlChipButton(
                    icon = Icons.Rounded.Folder,
                    label = if (staffSnapshot.fileReportCount > 0) {
                        "Notes (${staffSnapshot.fileReportCount})"
                    } else {
                        "Notes"
                    },
                    tint = if (staffSnapshot.fileReportCount > 0) ModAmber else MaterialTheme.colorScheme.primary,
                    testTag = "user_list_popup_notes",
                    onClick = {
                        onDismissParent()
                        staffQuickActions.openUserFileNotes(staffSnapshot)
                    }
                )
                StaffQuickControlChipButton(
                    icon = Icons.Rounded.VisibilityOff,
                    label = "Activity Peek",
                    tint = VoiceCyan,
                    testTag = "user_list_popup_activity_peek",
                    onClick = {
                        onDismissParent()
                        staffQuickActions.openActivityLimitPeek(staffSnapshot)
                    }
                )
                StaffQuickControlChipButton(
                    icon = Icons.Rounded.History,
                    label = "History Lookup",
                    tint = usernameColor(StaffTier.ADMIN),
                    testTag = "user_list_popup_admin_history_lookup",
                    onClick = {
                        onDismissParent()
                        staffQuickActions.openAdminHistoryLookup(staffSnapshot)
                    }
                )
            }

            StaffAdminControlGroupCard(title = "Restrictions & Alerts") {
                if (!staffSnapshot.isPrimaryOwner) {
                    StaffQuickControlChipButton(
                        icon = Icons.Rounded.Tune,
                        label = "Features / Timers",
                        tint = ModAmber,
                        testTag = "user_list_popup_features_timers",
                        onClick = {
                            onDismissParent()
                            staffQuickActions.openFeatureRestrictions(staffSnapshot)
                        }
                    )
                    if (staffSnapshot.isCurrentlySuspended || staffSnapshot.isGloballyBanned) {
                        StaffQuickControlChipButton(
                            icon = Icons.Rounded.LockOpen,
                            label = "Unban / Lift",
                            tint = SafetyEmerald,
                            testTag = "user_list_popup_lift_suspension",
                            onClick = {
                                onDismissParent()
                                staffQuickActions.liftSuspension(staffSnapshot)
                            }
                        )
                    }
                }
                StaffQuickControlChipButton(
                    icon = Icons.Rounded.NotificationsActive,
                    label = "Alert",
                    tint = ModAmber,
                    testTag = "user_list_popup_send_alert",
                    onClick = {
                        onDismissParent()
                        staffQuickActions.openSendAlert(staffSnapshot)
                    }
                )
                if (!staffSnapshot.isPrimaryOwner) {
                    StaffQuickControlChipButton(
                        icon = Icons.Rounded.PowerSettingsNew,
                        label = "Reset Session",
                        tint = LiveCoral,
                        testTag = "user_list_popup_force_disconnect",
                        onClick = {
                            onDismissParent()
                            staffQuickActions.openForceDisconnectSession(staffSnapshot)
                        }
                    )
                }
            }

            StaffAdminControlGroupCard(title = "Account & Move") {
                StaffQuickControlChipButton(
                    icon = Icons.Rounded.Edit,
                    label = "Rename / Edit",
                    tint = MaterialTheme.colorScheme.onSurface,
                    testTag = "user_list_popup_rename_edit",
                    onClick = {
                        onDismissParent()
                        staffQuickActions.openEditUser(staffSnapshot)
                    }
                )
                StaffQuickControlChipButton(
                    icon = Icons.Rounded.SwapHoriz,
                    label = "Send to Room",
                    tint = VoiceCyan,
                    testTag = "user_list_popup_send_to_room",
                    onClick = {
                        onDismissParent()
                        staffQuickActions.openSendToRoom(staffSnapshot)
                    }
                )
                StaffQuickControlChipButton(
                    icon = Icons.Rounded.SupportAgent,
                    label = "Send to Support",
                    tint = SafetyEmerald,
                    testTag = "user_list_popup_send_to_support",
                    onClick = {
                        onDismissParent()
                        staffQuickActions.openSendToSupport(staffSnapshot)
                    }
                )
            }

            StaffAdminControlGroupCard(title = "Staff Roles") {
                StaffQuickControlChipButton(
                    icon = Icons.Rounded.AdminPanelSettings,
                    label = if (staffSnapshot.tier == StaffTier.ADMIN) "Remove Admin" else "Make Admin",
                    tint = usernameColor(StaffTier.ADMIN),
                    testTag = "user_list_popup_toggle_admin",
                    onClick = {
                        onDismissParent()
                        staffQuickActions.toggleAdminTier(staffSnapshot)
                    }
                )
                StaffQuickControlChipButton(
                    icon = Icons.Rounded.SupportAgent,
                    label = if (staffSnapshot.tier == StaffTier.SUPPORT) "Remove Support" else "Make Support",
                    tint = usernameColor(StaffTier.SUPPORT),
                    testTag = "user_list_popup_toggle_support",
                    onClick = {
                        onDismissParent()
                        staffQuickActions.toggleSupportTier(staffSnapshot)
                    }
                )
                if (staffSnapshot.isBusinessAccount) {
                    StaffQuickControlChipButton(
                        icon = Icons.Rounded.Business,
                        label = "Remove Business",
                        tint = LiveCoral,
                        testTag = "user_list_popup_remove_business",
                        onClick = {
                            onDismissParent()
                            staffQuickActions.openRevokeBusiness(staffSnapshot)
                        }
                    )
                }
            }
        }
        }
    } else {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("user_list_popup_full_staff_controls"),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp)
        ) {
            // 1. Notes (Support)
            StaffQuickControlChipButton(
                icon = Icons.Rounded.Folder,
                label = if (staffSnapshot.fileReportCount > 0) {
                    "Notes (${staffSnapshot.fileReportCount})"
                } else {
                    "Notes"
                },
                tint = if (staffSnapshot.fileReportCount > 0) ModAmber else MaterialTheme.colorScheme.primary,
                testTag = "user_list_popup_notes",
                compact = compact,
                onClick = {
                    onDismissParent()
                    staffQuickActions.openUserFileNotes(staffSnapshot)
                }
            )

            // 1a. Quiet Activity & Limit Peek (Support)
            StaffQuickControlChipButton(
                icon = Icons.Rounded.VisibilityOff,
                label = "Activity Peek",
                tint = VoiceCyan,
                testTag = "user_list_popup_activity_peek",
                compact = compact,
                onClick = {
                    onDismissParent()
                    staffQuickActions.openActivityLimitPeek(staffSnapshot)
                }
            )

            // Support Staff controls (non-Admin)
            if (staffSnapshot.isBusinessAccount) {
                StaffQuickControlChipButton(
                    icon = Icons.Rounded.AdminPanelSettings,
                    label = "Request Admin Approval",
                    tint = ModAmber,
                    testTag = "user_list_popup_request_biz_approval",
                    compact = compact,
                    onClick = {
                        onDismissParent()
                        staffQuickActions.openSupportBusinessApproval(staffSnapshot)
                    }
                )
            } else if (!staffSnapshot.isPrimaryOwner && staffSnapshot.tier != StaffTier.ADMIN) {
                StaffQuickControlChipButton(
                    icon = Icons.Rounded.Tune,
                    label = "Features / Timers",
                    tint = ModAmber,
                    testTag = "user_list_popup_features_timers",
                    compact = compact,
                    onClick = {
                        onDismissParent()
                        staffQuickActions.openFeatureRestrictions(staffSnapshot)
                    }
                )
                StaffQuickControlChipButton(
                    icon = Icons.Rounded.Block,
                    label = if (staffSnapshot.isMessagingDisabled) "Enable Msg" else "Disable Msg",
                    tint = if (staffSnapshot.isMessagingDisabled) SafetyEmerald else LiveCoral,
                    testTag = "user_list_popup_toggle_msg",
                    compact = compact,
                    onClick = {
                        onDismissParent()
                        staffQuickActions.toggleMessagingDisabled(staffSnapshot)
                    }
                )
                StaffQuickControlChipButton(
                    icon = Icons.Rounded.Gavel,
                    label = "Request Suspend",
                    tint = LiveCoral,
                    testTag = "user_list_popup_request_suspend",
                    compact = compact,
                    onClick = {
                        onDismissParent()
                        staffQuickActions.openSupportRequestSuspension(staffSnapshot)
                    }
                )
            }

            if (!staffSnapshot.isPrimaryOwner && staffSnapshot.tier != StaffTier.ADMIN) {
                StaffQuickControlChipButton(
                    icon = Icons.Rounded.PowerSettingsNew,
                    label = "Reset Session",
                    tint = LiveCoral,
                    testTag = "user_list_popup_force_disconnect",
                    compact = compact,
                    onClick = {
                        onDismissParent()
                        staffQuickActions.openForceDisconnectSession(staffSnapshot)
                    }
                )
            }

            StaffQuickControlChipButton(
                icon = Icons.Rounded.SwapHoriz,
                label = "Send to Room",
                tint = VoiceCyan,
                testTag = "user_list_popup_send_to_room",
                compact = compact,
                onClick = {
                    onDismissParent()
                    staffQuickActions.openSendToRoom(staffSnapshot)
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StaffAdminControlGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 2.dp)
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun StaffStatusPill(
    label: String,
    color: Color
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun StaffQuickControlChipButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    testTag: String,
    compact: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(if (compact) 8.dp else 10.dp),
        color = tint.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
        modifier = Modifier
            .heightIn(min = if (compact) 28.dp else 34.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 9.dp,
                vertical = if (compact) 4.dp else 6.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(if (compact) 13.dp else 14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = if (compact) {
                    MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp)
                } else {
                    MaterialTheme.typography.labelSmall
                },
                fontWeight = FontWeight.SemiBold,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Staff & Admin dialog displaying all open safety reports filed against a specific user.
 */
@Composable
fun StaffUserReportsDialog(
    targetName: String,
    reports: List<SafetyReport>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            EnableVolumeDownPttInDialog()
            Icon(
                imageVector = Icons.Rounded.Flag,
                contentDescription = "Open safety reports",
                tint = if (reports.isNotEmpty()) LiveCoral else ModAmber
            )
        },
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Open Reports · $targetName",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (reports.isEmpty()) {
                        "No open safety reports"
                    } else {
                        "${reports.size} open report${if (reports.size == 1) "" else "s"} pending review"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (reports.isNotEmpty()) LiveCoral else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            if (reports.isEmpty()) {
                Text(
                    text = "$targetName does not currently have any open safety reports.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp)
                        .testTag("staff_user_open_reports_list"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(reports, key = { it.id.ifBlank { "${it.reporterId}_${it.createdAt?.seconds ?: 0L}" } }) { report ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LiveCoral.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = report.categoryEnum().label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = LiveCoral
                                    )
                                    Text(
                                        text = formatTimestampShort(report.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (report.details.isNotBlank()) {
                                    Text(
                                        text = report.details,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                val where = report.roomTitle.ifBlank { "Private DM / Profile" }
                                Text(
                                    text = "Reported by ${report.reporterName.ifBlank { "User" }} · $where",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("staff_user_reports_close_button")
            ) {
                Text("Close")
            }
        }
    )
}

private val QUICK_WARNING_PRESETS = listOf(
    "Please keep language respectful and follow VOX community guidelines.",
    "Warning: Harassment or personal attacks are not allowed in VOX.",
    "Warning: Please stop spamming messages or microphone audio.",
    "Final warning: Continued rule violations will result in a bounce or suspension."
)

/**
 * Staff & Admin dialog for sending an official Warning message directly to a user.
 */
@Composable
fun StaffSendWarningDialog(
    targetName: String,
    onSendWarning: (warningMessage: String) -> Unit,
    onDismiss: () -> Unit
) {
    var messageDraft by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            EnableVolumeDownPttInDialog()
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = "Send official warning",
                tint = ModAmber
            )
        },
        title = {
            Text(
                text = "Send Warning to $targetName",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "This sends an official warning banner directly to $targetName.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "Respectful" to QUICK_WARNING_PRESETS[0],
                        "Harassment" to QUICK_WARNING_PRESETS[1],
                        "No Spam" to QUICK_WARNING_PRESETS[2],
                        "Final Warning" to QUICK_WARNING_PRESETS[3]
                    ).forEach { (chipLabel, presetText) ->
                        FilterChip(
                            selected = messageDraft == presetText,
                            onClick = { messageDraft = presetText },
                            label = { Text(chipLabel) },
                            modifier = Modifier.testTag("warning_preset_${chipLabel.lowercase().replace(" ", "_")}")
                        )
                    }
                }
                OutlinedTextField(
                    value = messageDraft,
                    onValueChange = { messageDraft = it.take(360) },
                    label = { Text("Warning Message") },
                    placeholder = { Text("Enter the warning message for $targetName…") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("staff_send_warning_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = messageDraft.trim()
                    if (clean.isNotEmpty()) {
                        onSendWarning(clean)
                        onDismiss()
                    }
                },
                enabled = messageDraft.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ModAmber,
                    contentColor = Color.Black
                ),
                modifier = Modifier.testTag("staff_confirm_send_warning_button")
            ) {
                Text("Send Warning", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun UserListPopupCompactTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    enabled: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(
            alpha = if (enabled) 0.55f else 0.25f
        ),
        modifier = modifier
            .heightIn(min = 32.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun UserListPopupActionRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    enabled: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(
            alpha = if (enabled) 0.48f else 0.22f
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 30.dp)
            .clip(RoundedCornerShape(9.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 7.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
