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
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Eject
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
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
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.UserProfile
import com.example.media.LivePttSessionManager
import com.example.notifications.DirectMessageNotificationPrefs
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxTheme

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
    val dialogWindow = remember(view) {
        var parent = view.parent
        var resolved: android.view.Window? = null
        var depth = 0
        while (parent != null && depth < 6) {
            if (parent is DialogWindowProvider) {
                resolved = parent.window
                break
            }
            parent = (parent as? android.view.View)?.parent
            depth++
        }
        resolved
    }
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
                val volumeDownPttOn = DirectMessageNotificationPrefs.isVolumeDownPttEnabled(context) &&
                    !LivePttSessionManager.isLockScreenVolumeAdjustActive.value
                if (event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN && volumeDownPttOn) {
                    when (event.action) {
                        KeyEvent.ACTION_DOWN -> {
                            val nowMs = android.os.SystemClock.elapsedRealtime()
                            LivePttSessionManager.lastForegroundKeyVolumeDownMs = nowMs
                            if (event.repeatCount == 0) {
                                if (LivePttSessionManager.onVolumeDownHardwarePressCheckQuickVolume(context, nowMs)) {
                                    isVolumeDownPttHeld = false
                                    LivePttSessionManager.adjustActiveStreamVolume(
                                        context,
                                        android.media.AudioManager.ADJUST_LOWER
                                    )
                                    return true
                                }
                                if (LivePttSessionManager.handleHardwarePttKey(context, pressed = true)) {
                                    isVolumeDownPttHeld = true
                                    LivePttSessionManager.triggerPttHaptic(context)
                                    return true
                                }
                            } else if (LivePttSessionManager.isQuickVolumeAdjustWindowActive(nowMs)) {
                                LivePttSessionManager.extendQuickVolumeAdjustWindow(nowMs)
                                LivePttSessionManager.adjustActiveStreamVolume(
                                    context,
                                    android.media.AudioManager.ADJUST_LOWER
                                )
                                return true
                            } else if (isVolumeDownPttHeld) {
                                return true
                            }
                        }
                        KeyEvent.ACTION_UP -> {
                            val nowMs = android.os.SystemClock.elapsedRealtime()
                            LivePttSessionManager.lastForegroundKeyVolumeDownMs = nowMs
                            if (isVolumeDownPttHeld) {
                                isVolumeDownPttHeld = false
                                LivePttSessionManager.handleHardwarePttKey(context, pressed = false)
                                return true
                            } else if (LivePttSessionManager.isQuickVolumeAdjustWindowActive(nowMs)) {
                                return true
                            }
                        }
                    }
                } else if (event.keyCode == KeyEvent.KEYCODE_VOLUME_UP && volumeDownPttOn) {
                    when (event.action) {
                        KeyEvent.ACTION_DOWN -> {
                            val nowMs = android.os.SystemClock.elapsedRealtime()
                            if (event.repeatCount == 0) {
                                if (LivePttSessionManager.onVolumeUpHardwarePressCheckQuickVolume(context, nowMs)) {
                                    isVolumeDownPttHeld = false
                                    LivePttSessionManager.adjustActiveStreamVolume(
                                        context,
                                        android.media.AudioManager.ADJUST_RAISE
                                    )
                                    return true
                                }
                            } else if (LivePttSessionManager.isQuickVolumeAdjustWindowActive(nowMs)) {
                                LivePttSessionManager.extendQuickVolumeAdjustWindow(nowMs)
                                LivePttSessionManager.adjustActiveStreamVolume(
                                    context,
                                    android.media.AudioManager.ADJUST_RAISE
                                )
                                return true
                            }
                        }
                        KeyEvent.ACTION_UP -> {
                            if (LivePttSessionManager.isQuickVolumeAdjustWindowActive()) {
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
 *
 * For Admins & Support Staff, organizes Room/DM moderation and full Admin Console
 * controls into instant-switch segmented tabs with descriptive, full-width rows.
 */
@Composable
fun UserListLongPressMenuDialog(
    targetUserId: String,
    targetDisplayName: String,
    targetColorHex: String,
    targetPhotoBase64: String,
    targetTier: StaffTier,
    targetRoleSubtitle: String,
    lastSeenLabel: String? = null,
    isTargetRoomLeader: Boolean = false,
    currentUserId: String,
    friendship: Friendship? = null,
    onAddFriend: () -> Unit = {},
    onAcceptFriendRequest: (Friendship) -> Unit = {},
    onPrivateMessage: () -> Unit = {},
    onViewProfile: () -> Unit = {},
    showQuickSocialActions: Boolean = true,
    leadingTabTitleOverride: String? = null,
    liveProfileOverride: UserProfile? = null,
    isTargetMuted: Boolean = false,
    isTargetRoomAdmin: Boolean = false,
    modSectionTitle: String = "Admin, Staff & Room Admin Controls",
    banActionLabel: String = "Ban from Room",
    makeRoomAdminLabel: String = "Make Room Admin",
    removeRoomAdminLabel: String = "Remove Room Admin",
    openReportCount: Int = 0,
    onViewReport: (() -> Unit)? = null,
    onSendWarning: (() -> Unit)? = null,
    onRemoveFromGroup: (() -> Unit)? = null,
    removeFromGroupLabel: String = "Remove User",
    removeFromGroupSubtitle: String = "Remove this user from the group DM",
    onMuteToggle: ((Boolean) -> Unit)? = null,
    onBounce: (() -> Unit)? = null,
    onBan: (() -> Unit)? = null,
    onToggleRoomAdmin: (() -> Unit)? = null,
    isTargetBlocked: Boolean = false,
    onBlockToggle: (() -> Unit)? = null,
    onReportUser: (() -> Unit)? = null,
    hasExternalSubWindowOpen: Boolean = false,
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
            fallbackTier = targetTier,
            liveProfileOverride = liveProfileOverride
        )
    } else {
        null
    }

    val roomModActionItems = buildList {
        if (onViewReport != null) {
            add(
                AdminControlActionItem(
                    label = if (openReportCount > 0) "Open Safety Reports" else "View Reports",
                    subtitle = if (openReportCount > 0) {
                        "$openReportCount open report${if (openReportCount == 1) "" else "s"} pending review"
                    } else {
                        "Inspect reports filed against this user"
                    },
                    icon = Icons.Rounded.Flag,
                    tint = if (openReportCount > 0) LiveCoral else ModAmber,
                    badgeText = if (openReportCount > 0) "$openReportCount" else null,
                    testTag = "user_list_popup_view_report",
                    onClick = {
                        if (!showFullStaffControls) onDismiss()
                        onViewReport()
                    }
                )
            )
        }
        if (onSendWarning != null) {
            add(
                AdminControlActionItem(
                    label = "Send Official Warning",
                    subtitle = "Display a direct warning banner to user",
                    icon = Icons.Rounded.Warning,
                    tint = ModAmber,
                    testTag = "user_list_popup_send_warning",
                    onClick = {
                        if (!showFullStaffControls) onDismiss()
                        onSendWarning()
                    }
                )
            )
        }
        if (onRemoveFromGroup != null) {
            add(
                AdminControlActionItem(
                    label = removeFromGroupLabel,
                    subtitle = removeFromGroupSubtitle,
                    icon = Icons.Rounded.PersonRemove,
                    tint = LiveCoral,
                    isDestructive = true,
                    testTag = "user_list_popup_remove_user",
                    onClick = {
                        onRemoveFromGroup()
                        onDismiss()
                    }
                )
            )
        }
        if (onMuteToggle != null) {
            add(
                AdminControlActionItem(
                    label = if (isTargetMuted) "Unmute User" else "Mute User",
                    subtitle = if (isTargetMuted) {
                        "Restore microphone & speaking ability"
                    } else {
                        "Silence microphone in this session"
                    },
                    icon = if (isTargetMuted) Icons.AutoMirrored.Rounded.VolumeUp else Icons.Rounded.MicOff,
                    tint = if (isTargetMuted) SafetyEmerald else ModAmber,
                    testTag = "user_list_popup_mute",
                    onClick = {
                        onMuteToggle(!isTargetMuted)
                        onDismiss()
                    }
                )
            )
        }
        if (onBounce != null) {
            add(
                AdminControlActionItem(
                    label = "Bounce (24h)",
                    subtitle = "Remove user from room for 24 hours",
                    icon = Icons.Rounded.Eject,
                    tint = ModAmber,
                    testTag = "user_list_popup_bounce",
                    onClick = {
                        onBounce()
                        onDismiss()
                    }
                )
            )
        }
        if (onBan != null) {
            add(
                AdminControlActionItem(
                    label = banActionLabel,
                    subtitle = "Permanently remove & block re-entry",
                    icon = Icons.Rounded.Gavel,
                    tint = LiveCoral,
                    isDestructive = true,
                    testTag = "user_list_popup_ban",
                    onClick = {
                        onBan()
                        onDismiss()
                    }
                )
            )
        }
        if (onToggleRoomAdmin != null) {
            add(
                AdminControlActionItem(
                    label = if (isTargetRoomAdmin) removeRoomAdminLabel else makeRoomAdminLabel,
                    subtitle = if (isTargetRoomAdmin) {
                        "Revoke room moderation privileges"
                    } else {
                        "Grant room moderation privileges"
                    },
                    icon = Icons.Rounded.VerifiedUser,
                    tint = SafetyEmerald,
                    testTag = "user_list_popup_make_room_admin",
                    onClick = {
                        onToggleRoomAdmin()
                        onDismiss()
                    }
                )
            )
        }
    }

    val hasModControls = roomModActionItems.isNotEmpty()
    val hasElevatedPanel = hasModControls || (staffQuickActions != null && staffSnapshot != null)
    val panelAccent = when {
        staffQuickActions?.isAdmin == true -> usernameColor(StaffTier.ADMIN)
        staffQuickActions?.isStaff == true -> usernameColor(StaffTier.SUPPORT)
        hasModControls -> ModAmber
        else -> MaterialTheme.colorScheme.primary
    }

    val disguisedAdminIds = LocalDisguisedAdminUserIds.current
    val effectiveTiersByUserId = LocalEffectiveStaffTiersByUserId.current
    val isDisguisedAdminTarget = targetUserId.isNotBlank() &&
        targetUserId != currentUserId &&
        targetUserId in disguisedAdminIds
    val effectivePopupName = resolveLiveDisplayName(targetUserId, targetDisplayName)
    val effectivePopupPhoto = if (isDisguisedAdminTarget) "" else targetPhotoBase64
    val effectivePopupTier = if (isDisguisedAdminTarget) {
        effectiveTiersByUserId[targetUserId]?.takeIf { it != StaffTier.ADMIN } ?: StaffTier.USER
    } else {
        targetTier
    }
    val effectivePopupRoleSubtitle = if (isDisguisedAdminTarget) {
        targetRoleSubtitle.takeUnless {
            it.contains("admin", ignoreCase = true) ||
                it.contains("owner", ignoreCase = true) ||
                it.contains("staff", ignoreCase = true)
        }.orEmpty()
    } else {
        targetRoleSubtitle
    }

    val statusPills = remember(staffSnapshot, openReportCount, isDisguisedAdminTarget) {
        buildList {
            if (!isDisguisedAdminTarget && staffSnapshot?.isPrimaryOwner == true) add("APP OWNER" to LiveCoral)
            if (!isDisguisedAdminTarget && staffSnapshot?.isBusinessAccount == true) add("BUSINESS" to ModAmber)
            if (staffSnapshot?.isGloballyBanned == true) add("BANNED" to LiveCoral)
            if (staffSnapshot?.isCurrentlySuspended == true) add("SUSPENDED" to ModAmber)
            if (staffSnapshot?.isPttSuspended == true) add("PTT SUSPENDED" to LiveCoral)
            if (staffSnapshot?.isMessagingDisabled == true) add("NO MSG" to LiveCoral)
            if (staffSnapshot?.isBlockedByViewer == true) add("BLOCKED" to LiveCoral)
            if (openReportCount > 0) add("$openReportCount OPEN ${if (openReportCount == 1) "REPORT" else "REPORTS"}" to LiveCoral)
        }
    }

    val adminScrollState = rememberScrollState()
    val isSubWindowOpen = hasExternalSubWindowOpen || (staffQuickActions?.hasActiveSubWindow == true)

    if (!isSubWindowOpen) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        EnableVolumeDownPttInDialog()
        val vox = VoxTheme.colors
        val popup = VoxTheme.popupStyle
        Surface(
            shape = popup.dialogShape,
            color = popup.surfaceColor(vox),
            tonalElevation = if (popup.useGlassSurface) 2.dp else 6.dp,
            shadowElevation = popup.shadowElevation,
            border = popup.borderStroke(vox, accent = panelAccent),
            modifier = Modifier
                .fillMaxWidth(if (hasElevatedPanel) 0.89f else 0.84f)
                .widthIn(max = if (hasElevatedPanel) 370.dp else 318.dp)
                .padding(vertical = 8.dp)
                .testTag("user_list_long_press_popup")
        ) {
            VoxLayoutAccentFrame(accentColor = panelAccent) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                // Header: Avatar + Colored Username + Role/Last-Seen + Close Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SpeakingAvatarCircle(
                        displayName = effectivePopupName,
                        colorHex = targetColorHex,
                        speakingLevel = 0f,
                        micActive = false,
                        size = 34.dp,
                        photoBase64 = effectivePopupPhoto,
                        userId = targetUserId
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = formatStaffPrefixedUsername(
                                    name = effectivePopupName,
                                    tier = effectivePopupTier,
                                    userId = targetUserId
                                ),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = usernameColor(
                                    effectivePopupTier,
                                    isRoomLeader = isTargetRoomLeader,
                                    userId = targetUserId
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .openReportUsernameBorder(targetUserId)
                            )
                            StaffTierBadge(tier = effectivePopupTier, userId = targetUserId)
                        }
                        if (effectivePopupRoleSubtitle.isNotBlank() || !lastSeenLabel.isNullOrBlank()) {
                            val combinedSubtitle = listOfNotNull(
                                effectivePopupRoleSubtitle.takeIf { it.isNotBlank() },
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
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("user_list_popup_close_button")
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(28.dp)
                        ) {
                            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close user menu",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                if (statusPills.isNotEmpty()) {
                    AdminUserStatusPillsRow(pills = statusPills)
                }

                if (showQuickSocialActions) {
                    // Quick Primary Social Bar: Friend · Message · Profile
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
                    val giftController = LocalMinutePackGiftController.current
                    val showGiftAction = giftController != null &&
                        targetUserId.isNotBlank() &&
                        targetUserId != currentUserId
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (showGiftAction) {
                                UserListPopupCompactTile(
                                    icon = Icons.Rounded.CardGiftcard,
                                    label = "Gift",
                                    tint = ModAmber,
                                    enabled = true,
                                    testTag = "user_list_popup_gift_user",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        onDismiss()
                                        giftController.onOpenGiftForUser(
                                            MinutePackGiftTarget(
                                                userId = targetUserId,
                                                displayName = effectivePopupName
                                            )
                                        )
                                    }
                                )
                            }
                            UserListPopupCompactTile(
                                icon = Icons.Rounded.Person,
                                label = "Profile",
                                tint = MaterialTheme.colorScheme.primary,
                                enabled = true,
                                testTag = "user_list_popup_view_profile",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onDismiss()
                                    onViewProfile()
                                }
                            )
                        }
                    }
                }

                // Elevated Controls Section: Unified Segmented Tabs for Admin/Staff, or Clean List for Room Admin
                if (staffQuickActions != null && staffSnapshot != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    StaffUserQuickControlsSection(
                        staffQuickActions = staffQuickActions,
                        staffSnapshot = staffSnapshot,
                        onDismissParent = onDismiss,
                        compact = true,
                        scrollState = adminScrollState,
                        leadingTabTitle = if (hasModControls) (leadingTabTitleOverride ?: "Room") else null,
                        leadingTabBadgeCount = openReportCount,
                        leadingTabActions = roomModActionItems
                    )
                } else if (hasModControls) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Text(
                        text = modSectionTitle.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        ),
                        color = ModAmber,
                        modifier = Modifier.padding(start = 2.dp)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        roomModActionItems.forEach { action ->
                            AdminControlActionRow(item = action)
                        }
                    }
                }

                // Safety actions for regular users and staff (single unified Block User control)
                val effectiveBlockToggle: (() -> Unit)? = onBlockToggle ?: if (
                    staffQuickActions != null &&
                    staffSnapshot != null &&
                    staffQuickActions.isStaff &&
                    targetUserId != staffQuickActions.currentUserIdProvider()
                ) {
                    { staffQuickActions.toggleBlockUser(staffSnapshot) }
                } else {
                    null
                }
                val effectiveIsTargetBlocked = if (onBlockToggle != null) {
                    isTargetBlocked
                } else {
                    staffSnapshot?.isBlockedByViewer == true
                }
                if (onReportUser != null || effectiveBlockToggle != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    if (staffQuickActions == null && !hasModControls) {
                        Text(
                            text = "SAFETY",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 2.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (onReportUser != null) {
                            UserListPopupCompactTile(
                                icon = Icons.Rounded.Flag,
                                label = "Report User",
                                tint = ModAmber,
                                enabled = true,
                                testTag = "user_list_popup_report_user",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onDismiss()
                                    onReportUser()
                                }
                            )
                        }
                        if (effectiveBlockToggle != null) {
                            UserListPopupCompactTile(
                                icon = Icons.Rounded.Block,
                                label = if (effectiveIsTargetBlocked) "Unblock User" else "Block User",
                                tint = if (effectiveIsTargetBlocked) SafetyEmerald else LiveCoral,
                                enabled = true,
                                testTag = "user_list_popup_block",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onDismiss()
                                    effectiveBlockToggle()
                                }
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
fun StaffUserQuickControlsSection(
    staffQuickActions: StaffUserQuickController,
    staffSnapshot: StaffUserQuickSnapshot,
    onDismissParent: () -> Unit,
    sectionTitle: String? = null,
    compact: Boolean = false,
    scrollState: ScrollState = rememberScrollState(),
    preserveParentOnSubWindow: Boolean = true,
    leadingTabTitle: String? = null,
    leadingTabBadgeCount: Int = 0,
    leadingTabActions: List<AdminControlActionItem> = emptyList()
) {
    fun openSubWindow(action: () -> Unit) {
        if (!preserveParentOnSubWindow) {
            onDismissParent()
        }
        action()
    }
    val isAdmin = staffQuickActions.isAdmin
    val sectionAccent = if (isAdmin) {
        usernameColor(StaffTier.ADMIN)
    } else {
        usernameColor(StaffTier.SUPPORT)
    }

    val inspectActions = buildList {
        add(
            AdminControlActionItem(
                label = "User File & Notes",
                subtitle = "Staff notes & investigation dossier",
                icon = Icons.Rounded.Folder,
                tint = if (staffSnapshot.fileReportCount > 0) ModAmber else MaterialTheme.colorScheme.primary,
                badgeText = if (staffSnapshot.fileReportCount > 0) "${staffSnapshot.fileReportCount}" else null,
                testTag = "user_list_popup_notes",
                onClick = {
                    openSubWindow { staffQuickActions.openUserFileNotes(staffSnapshot) }
                }
            )
        )
        add(
            AdminControlActionItem(
                label = "Activity Peek",
                subtitle = "24h usage, quota limits & cooldowns",
                icon = Icons.Rounded.VisibilityOff,
                tint = VoiceCyan,
                testTag = "user_list_popup_activity_peek",
                onClick = {
                    openSubWindow { staffQuickActions.openActivityLimitPeek(staffSnapshot) }
                }
            )
        )
        if (isAdmin) {
            add(
                AdminControlActionItem(
                    label = "Current Sessions",
                    subtitle = "Inspect live rooms, calls & audio monitor",
                    icon = Icons.Rounded.GraphicEq,
                    tint = SafetyEmerald,
                    testTag = "user_list_popup_current_sessions",
                    onClick = {
                        openSubWindow { staffQuickActions.openUserCurrentSessions(staffSnapshot) }
                    }
                )
            )
            add(
                AdminControlActionItem(
                    label = "View DMs (Invisible)",
                    subtitle = "Quietly review private DM conversations",
                    icon = Icons.Rounded.VisibilityOff,
                    tint = VoiceCyan,
                    testTag = "user_list_popup_view_dms_invisible",
                    onClick = {
                        openSubWindow { staffQuickActions.openInvisibleUserDms(staffSnapshot) }
                    }
                )
            )
            add(
                AdminControlActionItem(
                    label = "History Lookup",
                    subtitle = "Full bans, mutes, reports & perk log",
                    icon = Icons.Rounded.History,
                    tint = usernameColor(StaffTier.ADMIN),
                    testTag = "user_list_popup_admin_history_lookup",
                    onClick = {
                        openSubWindow { staffQuickActions.openAdminHistoryLookup(staffSnapshot) }
                    }
                )
            )
        }
    }

    val enforceActions = buildList {
        if (isAdmin) {
            if (!staffSnapshot.isPrimaryOwner) {
                add(
                    AdminControlActionItem(
                        label = "Features & Timers",
                        subtitle = "Restrict mic, chat, video or set timers",
                        icon = Icons.Rounded.Tune,
                        tint = ModAmber,
                        testTag = "user_list_popup_features_timers",
                        onClick = {
                            openSubWindow { staffQuickActions.openFeatureRestrictions(staffSnapshot) }
                        }
                    )
                )
                if (staffSnapshot.isCurrentlySuspended || staffSnapshot.isGloballyBanned) {
                    add(
                        AdminControlActionItem(
                            label = "Unban / Lift Suspension",
                            subtitle = "Restore full account access immediately",
                            icon = Icons.Rounded.LockOpen,
                            tint = SafetyEmerald,
                            testTag = "user_list_popup_lift_suspension",
                            onClick = {
                                onDismissParent()
                                staffQuickActions.liftSuspension(staffSnapshot)
                            }
                        )
                    )
                } else {
                    add(
                        AdminControlActionItem(
                            label = "Suspend Account",
                            subtitle = "Apply timed suspension from the app",
                            icon = Icons.Rounded.Gavel,
                            tint = LiveCoral,
                            isDestructive = true,
                            testTag = "user_list_popup_suspend_account",
                            onClick = {
                                openSubWindow { staffQuickActions.openSuspendUser(staffSnapshot) }
                            }
                        )
                    )
                }
                if (staffSnapshot.isPttSuspended) {
                    add(
                        AdminControlActionItem(
                            label = "Lift PTT Suspension",
                            subtitle = "Immediately restore PTT Live access",
                            icon = Icons.Rounded.LockOpen,
                            tint = SafetyEmerald,
                            testTag = "user_list_popup_lift_ptt",
                            onClick = {
                                onDismissParent()
                                staffQuickActions.liftPttSuspension(staffSnapshot)
                            }
                        )
                    )
                } else {
                    add(
                        AdminControlActionItem(
                            label = "Suspend PTT Live (24h)",
                            subtitle = "Immediately block PTT Live walkie-talkie for 24h",
                            icon = Icons.Rounded.MicOff,
                            tint = LiveCoral,
                            isDestructive = true,
                            testTag = "user_list_popup_suspend_ptt_24h",
                            onClick = {
                                onDismissParent()
                                staffQuickActions.suspendPtt24h(staffSnapshot)
                            }
                        )
                    )
                }
                add(
                    AdminControlActionItem(
                        label = if (staffSnapshot.isMessagingDisabled) "Enable Messaging" else "Disable Messaging",
                        subtitle = if (staffSnapshot.isMessagingDisabled) {
                            "Allow user to send direct messages again"
                        } else {
                            "Temporarily pause private messaging"
                        },
                        icon = Icons.Rounded.Block,
                        tint = if (staffSnapshot.isMessagingDisabled) SafetyEmerald else LiveCoral,
                        isDestructive = !staffSnapshot.isMessagingDisabled,
                        testTag = "user_list_popup_toggle_msg",
                        onClick = {
                            onDismissParent()
                            staffQuickActions.toggleMessagingDisabled(staffSnapshot)
                        }
                    )
                )
            }
            add(
                AdminControlActionItem(
                    label = "Send Official Alert",
                    subtitle = "Deliver a direct in-app notice or warning",
                    icon = Icons.Rounded.NotificationsActive,
                    tint = ModAmber,
                    testTag = "user_list_popup_send_alert",
                    onClick = {
                        openSubWindow { staffQuickActions.openSendAlert(staffSnapshot) }
                    }
                )
            )
            if (!staffSnapshot.isPrimaryOwner) {
                add(
                    AdminControlActionItem(
                        label = "Reset Live Session",
                        subtitle = "Force-disconnect stuck audio, video or PTT",
                        icon = Icons.Rounded.PowerSettingsNew,
                        tint = LiveCoral,
                        isDestructive = true,
                        testTag = "user_list_popup_force_disconnect",
                        onClick = {
                            openSubWindow { staffQuickActions.openForceDisconnectSession(staffSnapshot) }
                        }
                    )
                )
            }
        } else {
            if (staffSnapshot.isBusinessAccount) {
                add(
                    AdminControlActionItem(
                        label = "Request Admin Approval",
                        subtitle = "Escalate Business account action to Admin",
                        icon = Icons.Rounded.AdminPanelSettings,
                        tint = ModAmber,
                        testTag = "user_list_popup_request_biz_approval",
                        onClick = {
                            openSubWindow { staffQuickActions.openSupportBusinessApproval(staffSnapshot) }
                        }
                    )
                )
            } else if (!staffSnapshot.isPrimaryOwner && staffSnapshot.tier != StaffTier.ADMIN) {
                add(
                    AdminControlActionItem(
                        label = "Features & Timers",
                        subtitle = "Apply timed feature restrictions",
                        icon = Icons.Rounded.Tune,
                        tint = ModAmber,
                        testTag = "user_list_popup_features_timers",
                        onClick = {
                            openSubWindow { staffQuickActions.openFeatureRestrictions(staffSnapshot) }
                        }
                    )
                )
                if (staffSnapshot.isPttSuspended) {
                    add(
                        AdminControlActionItem(
                            label = "Lift PTT Suspension",
                            subtitle = "Immediately restore PTT Live access",
                            icon = Icons.Rounded.LockOpen,
                            tint = SafetyEmerald,
                            testTag = "user_list_popup_lift_ptt",
                            onClick = {
                                onDismissParent()
                                staffQuickActions.liftPttSuspension(staffSnapshot)
                            }
                        )
                    )
                } else {
                    add(
                        AdminControlActionItem(
                            label = "Suspend PTT Live (24h)",
                            subtitle = "Immediately block PTT Live walkie-talkie for 24h",
                            icon = Icons.Rounded.MicOff,
                            tint = LiveCoral,
                            isDestructive = true,
                            testTag = "user_list_popup_suspend_ptt_24h",
                            onClick = {
                                onDismissParent()
                                staffQuickActions.suspendPtt24h(staffSnapshot)
                            }
                        )
                    )
                }
                add(
                    AdminControlActionItem(
                        label = if (staffSnapshot.isMessagingDisabled) "Enable Messaging" else "Disable Messaging",
                        subtitle = if (staffSnapshot.isMessagingDisabled) {
                            "Allow user to send direct messages again"
                        } else {
                            "Temporarily pause direct messaging"
                        },
                        icon = Icons.Rounded.Block,
                        tint = if (staffSnapshot.isMessagingDisabled) SafetyEmerald else LiveCoral,
                        isDestructive = !staffSnapshot.isMessagingDisabled,
                        testTag = "user_list_popup_toggle_msg",
                        onClick = {
                            onDismissParent()
                            staffQuickActions.toggleMessagingDisabled(staffSnapshot)
                        }
                    )
                )
                add(
                    AdminControlActionItem(
                        label = "Request Suspension",
                        subtitle = "Submit suspension request for Admin review",
                        icon = Icons.Rounded.Gavel,
                        tint = LiveCoral,
                        isDestructive = true,
                        testTag = "user_list_popup_request_suspend",
                        onClick = {
                            openSubWindow { staffQuickActions.openSupportRequestSuspension(staffSnapshot) }
                        }
                    )
                )
            }
            if (!staffSnapshot.isPrimaryOwner && staffSnapshot.tier != StaffTier.ADMIN) {
                add(
                    AdminControlActionItem(
                        label = "Reset Live Session",
                        subtitle = "Drop stuck audio, call or PTT session",
                        icon = Icons.Rounded.PowerSettingsNew,
                        tint = LiveCoral,
                        isDestructive = true,
                        testTag = "user_list_popup_force_disconnect",
                        onClick = {
                            openSubWindow { staffQuickActions.openForceDisconnectSession(staffSnapshot) }
                        }
                    )
                )
            }
            add(
                AdminControlActionItem(
                    label = "Grant Unlimited Pass / Pro Trial",
                    subtitle = "Give Unlimited PTT, Voice, Video or VOX Pro Trial",
                    icon = Icons.Rounded.AllInclusive,
                    tint = VoiceCyan,
                    testTag = "user_list_popup_grant_unlimited_pass",
                    onClick = {
                        openSubWindow { staffQuickActions.openGrantUnlimitedPass(staffSnapshot) }
                    }
                )
            )
            add(
                AdminControlActionItem(
                    label = "Send to Room",
                    subtitle = "Move user into a live chat room",
                    icon = Icons.Rounded.SwapHoriz,
                    tint = VoiceCyan,
                    testTag = "user_list_popup_send_to_room",
                    onClick = {
                        openSubWindow { staffQuickActions.openSendToRoom(staffSnapshot) }
                    }
                )
            )
        }
    }

    val accountAndRolesActions = if (isAdmin) {
        buildList {
            add(
                AdminControlActionItem(
                    label = "Rename / Edit Account",
                    subtitle = "Update name, handle, bio, points & Pro tier",
                    icon = Icons.Rounded.Edit,
                    tint = MaterialTheme.colorScheme.primary,
                    testTag = "user_list_popup_rename_edit",
                    onClick = {
                        openSubWindow { staffQuickActions.openEditUser(staffSnapshot) }
                    }
                )
            )
            add(
                AdminControlActionItem(
                    label = "Set Username Color",
                    subtitle = "Assign, change, or reset custom username color",
                    icon = Icons.Rounded.Palette,
                    tint = MaterialTheme.colorScheme.secondary,
                    testTag = "user_list_popup_set_username_color",
                    onClick = {
                        openSubWindow { staffQuickActions.openAdminUsernameColor(staffSnapshot) }
                    }
                )
            )
            add(
                AdminControlActionItem(
                    label = "Grant Unlimited Pass / Pro Trial",
                    subtitle = "Give Unlimited PTT, Voice, Video or VOX Pro Trial",
                    icon = Icons.Rounded.AllInclusive,
                    tint = VoiceCyan,
                    testTag = "user_list_popup_grant_unlimited_pass",
                    onClick = {
                        openSubWindow { staffQuickActions.openGrantUnlimitedPass(staffSnapshot) }
                    }
                )
            )
            add(
                AdminControlActionItem(
                    label = "Send to Room",
                    subtitle = "Move user directly into another room",
                    icon = Icons.Rounded.SwapHoriz,
                    tint = VoiceCyan,
                    testTag = "user_list_popup_send_to_room",
                    onClick = {
                        openSubWindow { staffQuickActions.openSendToRoom(staffSnapshot) }
                    }
                )
            )
            add(
                AdminControlActionItem(
                    label = "Send to Support Chat",
                    subtitle = "Route member to a private Support thread",
                    icon = Icons.Rounded.SupportAgent,
                    tint = SafetyEmerald,
                    testTag = "user_list_popup_send_to_support",
                    onClick = {
                        openSubWindow { staffQuickActions.openSendToSupport(staffSnapshot) }
                    }
                )
            )
            add(
                AdminControlActionItem(
                    label = if (staffSnapshot.tier == StaffTier.ADMIN) "Remove App Admin" else "Promote to App Admin",
                    subtitle = if (staffSnapshot.tier == StaffTier.ADMIN) {
                        "Revoke full Admin Console access"
                    } else {
                        "Grant full Administrator permissions"
                    },
                    icon = Icons.Rounded.AdminPanelSettings,
                    tint = usernameColor(StaffTier.ADMIN),
                    isDestructive = staffSnapshot.tier == StaffTier.ADMIN,
                    testTag = "user_list_popup_toggle_admin",
                    onClick = {
                        onDismissParent()
                        staffQuickActions.toggleAdminTier(staffSnapshot)
                    }
                )
            )
            add(
                AdminControlActionItem(
                    label = if (staffSnapshot.tier == StaffTier.SUPPORT) "Remove Support Staff" else "Promote to Support Staff",
                    subtitle = if (staffSnapshot.tier == StaffTier.SUPPORT) {
                        "Return account to standard member"
                    } else {
                        "Grant Support Staff moderation tools"
                    },
                    icon = Icons.Rounded.SupportAgent,
                    tint = usernameColor(StaffTier.SUPPORT),
                    isDestructive = staffSnapshot.tier == StaffTier.SUPPORT,
                    testTag = "user_list_popup_toggle_support",
                    onClick = {
                        onDismissParent()
                        staffQuickActions.toggleSupportTier(staffSnapshot)
                    }
                )
            )
            if (staffSnapshot.isBusinessAccount) {
                add(
                    AdminControlActionItem(
                        label = "Revoke Business Account",
                        subtitle = "Disable business tools & convert to standard",
                        icon = Icons.Rounded.Business,
                        tint = LiveCoral,
                        isDestructive = true,
                        testTag = "user_list_popup_remove_business",
                        onClick = {
                            openSubWindow { staffQuickActions.openRevokeBusiness(staffSnapshot) }
                        }
                    )
                )
            }
        }
    } else {
        emptyList()
    }

    val hasLeadingTab = !leadingTabTitle.isNullOrBlank() && leadingTabActions.isNotEmpty()
    val tabs = remember(
        hasLeadingTab,
        leadingTabTitle,
        leadingTabBadgeCount,
        isAdmin,
        staffSnapshot.fileReportCount,
        staffSnapshot.isCurrentlySuspended,
        staffSnapshot.isGloballyBanned
    ) {
        buildList {
            if (hasLeadingTab) {
                add(
                    AdminControlCategoryTab(
                        id = "room",
                        label = leadingTabTitle!!,
                        icon = Icons.Rounded.VerifiedUser,
                        badgeCount = leadingTabBadgeCount,
                        testTag = "user_list_popup_tab_room"
                    )
                )
            }
            add(
                AdminControlCategoryTab(
                    id = "inspect",
                    label = "Inspect",
                    icon = Icons.Rounded.Folder,
                    badgeCount = staffSnapshot.fileReportCount,
                    testTag = "user_list_popup_tab_inspect"
                )
            )
            add(
                AdminControlCategoryTab(
                    id = "enforce",
                    label = if (isAdmin) "Enforce" else "Actions",
                    icon = Icons.Rounded.Gavel,
                    badgeCount = if (staffSnapshot.isCurrentlySuspended || staffSnapshot.isGloballyBanned) 1 else 0,
                    testTag = "user_list_popup_tab_enforce"
                )
            )
            if (isAdmin) {
                add(
                    AdminControlCategoryTab(
                        id = "account",
                        label = "Account",
                        icon = Icons.Rounded.AdminPanelSettings,
                        testTag = "user_list_popup_tab_account"
                    )
                )
            }
        }
    }

    val defaultTabId = if (hasLeadingTab) "room" else "inspect"
    val storedTabId = staffQuickActions.lastSelectedTabByUserId[staffSnapshot.userId]
    var selectedTabId by remember(staffSnapshot.userId, hasLeadingTab) {
        mutableStateOf(
            if (storedTabId != null && tabs.any { it.id == storedTabId }) storedTabId else defaultTabId
        )
    }
    if (tabs.none { it.id == selectedTabId }) {
        selectedTabId = tabs.first().id
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("user_list_popup_full_staff_controls"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!sectionTitle.isNullOrBlank() || !compact) {
            Text(
                text = (sectionTitle ?: if (isAdmin) {
                    "Admin Controls"
                } else {
                    "Support Controls"
                }).uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                ),
                color = sectionAccent,
                modifier = Modifier.padding(start = 2.dp)
            )
        }

        // Status badges when rendered standalone (non-compact callers like Support Ticket popup)
        if (!compact) {
            val isTargetDisguisedAdmin = staffSnapshot.userId in LocalDisguisedAdminUserIds.current
            val standalonePills = buildList {
                if (!isTargetDisguisedAdmin && staffSnapshot.isPrimaryOwner) add("APP OWNER" to usernameColor(StaffTier.ADMIN))
                if (!isTargetDisguisedAdmin && staffSnapshot.isBusinessAccount) add("BUSINESS" to usernameColor(StaffTier.USER, isBusiness = true))
                if (staffSnapshot.isGloballyBanned) add("BANNED" to LiveCoral)
                if (staffSnapshot.isCurrentlySuspended) add("SUSPENDED" to ModAmber)
                if (staffSnapshot.isMessagingDisabled) add("NO MSG" to LiveCoral)
            }
            if (standalonePills.isNotEmpty()) {
                AdminUserStatusPillsRow(pills = standalonePills)
            }
        }

        AdminControlCategoryBar(
            tabs = tabs,
            selectedTabId = selectedTabId,
            accentColor = sectionAccent,
            onSelectTab = { nextTab ->
                selectedTabId = nextTab
                staffQuickActions.lastSelectedTabByUserId[staffSnapshot.userId] = nextTab
            }
        )

        val displayedActions = when (selectedTabId) {
            "room" -> leadingTabActions
            "inspect" -> inspectActions
            "enforce" -> enforceActions
            "account" -> accountAndRolesActions
            else -> inspectActions
        }

        val listModifier = if (compact) {
            Modifier
                .fillMaxWidth()
                .heightIn(min = 128.dp, max = 285.dp)
                .verticalScroll(scrollState)
        } else {
            Modifier.fillMaxWidth()
        }

        Column(
            modifier = listModifier,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            displayedActions.forEach { action ->
                AdminControlActionRow(item = action)
            }
        }
    }
}

/**
 * Compact Staff & Admin dialog displaying open safety reports filed against a specific user,
 * with quick Prev/Next pager navigation, an All-list toggle, and optional direct action buttons.
 */
@Composable
fun StaffUserReportsDialog(
    targetName: String,
    reports: List<SafetyReport>,
    onOpenActions: (() -> Unit)? = null,
    onResolve: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val reportAccent = if (reports.isNotEmpty()) LiveCoral else ModAmber
    var currentIndex by remember(reports.size) { mutableIntStateOf(0) }
    var showAllList by remember(reports.size) { mutableStateOf(false) }
    val safeIndex = if (reports.isEmpty()) 0 else currentIndex.coerceIn(0, reports.lastIndex)

    VoxCompactDialog(
        onDismissRequest = onDismiss,
        maxWidth = 316.dp,
        widthFraction = 0.84f,
        accentBorderColor = reportAccent,
        modifier = Modifier.testTag("staff_user_reports_dialog")
    ) {
        VoxCompactDialogHeader(
            title = "Reports · $targetName",
            subtitle = if (reports.isEmpty()) {
                "No open safety reports"
            } else {
                "${reports.size} open report${if (reports.size == 1) "" else "s"}"
            },
            icon = Icons.Rounded.Flag,
            accentColor = reportAccent,
            onDismiss = onDismiss
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (reports.isEmpty()) {
                Text(
                    text = "$targetName has no open safety reports.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            } else {
                if (reports.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                onClick = {
                                    showAllList = false
                                    currentIndex = if (safeIndex > 0) safeIndex - 1 else reports.lastIndex
                                },
                                shape = RoundedCornerShape(7.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .size(28.dp)
                                    .testTag("staff_reports_prev_button")
                            ) {
                                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronLeft,
                                        contentDescription = "Previous report",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (showAllList) "All (${reports.size})" else "${safeIndex + 1} / ${reports.size}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            Surface(
                                onClick = {
                                    showAllList = false
                                    currentIndex = if (safeIndex < reports.lastIndex) safeIndex + 1 else 0
                                },
                                shape = RoundedCornerShape(7.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .size(28.dp)
                                    .testTag("staff_reports_next_button")
                            ) {
                                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = "Next report",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        Surface(
                            onClick = { showAllList = !showAllList },
                            shape = RoundedCornerShape(7.dp),
                            color = if (showAllList) {
                                LiveCoral.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                1.dp,
                                if (showAllList) LiveCoral else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier
                                .heightIn(min = 28.dp)
                                .testTag("staff_reports_toggle_view_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (showAllList) Icons.Rounded.ViewAgenda else Icons.Rounded.ViewStream,
                                    contentDescription = if (showAllList) "Single report view" else "List all reports",
                                    tint = if (showAllList) LiveCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (showAllList) "Single" else "All",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.5.sp
                                    ),
                                    color = if (showAllList) LiveCoral else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                if (showAllList && reports.size > 1) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 215.dp)
                            .testTag("staff_user_open_reports_list"),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        items(reports.size, key = { idx ->
                            val r = reports[idx]
                            r.id.ifBlank { "${r.reporterId}_${r.createdAt?.seconds ?: 0L}_$idx" }
                        }) { idx ->
                            CompactSingleReportCard(
                                report = reports[idx],
                                indexLabel = "#${idx + 1}",
                                compactPreview = true,
                                onClick = {
                                    currentIndex = idx
                                    showAllList = false
                                }
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 215.dp)
                            .verticalScroll(rememberScrollState())
                            .testTag("staff_user_open_reports_list")
                    ) {
                        CompactSingleReportCard(
                            report = reports[safeIndex],
                            indexLabel = if (reports.size > 1) "#${safeIndex + 1}" else null,
                            compactPreview = false,
                            onClick = null
                        )
                    }
                }
            }
        }

        VoxCompactDialogFooter(
            leadingContent = if (onOpenActions != null && reports.isNotEmpty()) {
                {
                    TextButton(
                        onClick = {
                            onDismiss()
                            onOpenActions()
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 34.dp)
                            .testTag("staff_user_reports_actions_button")
                    ) {
                        Text(
                            text = "Actions",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            } else null,
            dismissLabel = if (onResolve != null && reports.isNotEmpty()) "Close" else null,
            dismissTestTag = if (onResolve != null && reports.isNotEmpty()) "staff_user_reports_close_button" else null,
            onDismiss = if (onResolve != null && reports.isNotEmpty()) onDismiss else null,
            confirmLabel = if (onResolve != null && reports.isNotEmpty()) "Resolve" else "Close",
            confirmContainerColor = if (onResolve != null && reports.isNotEmpty()) ModAmber else MaterialTheme.colorScheme.primary,
            confirmContentColor = if (onResolve != null && reports.isNotEmpty()) Color(0xFF1F1600) else MaterialTheme.colorScheme.onPrimary,
            confirmTestTag = if (onResolve != null && reports.isNotEmpty()) "staff_user_reports_resolve_button" else "staff_user_reports_close_button",
            onConfirm = {
                onDismiss()
                if (onResolve != null && reports.isNotEmpty()) {
                    onResolve()
                }
            }
        )
    }
}

@Composable
private fun CompactSingleReportCard(
    report: SafetyReport,
    indexLabel: String?,
    compactPreview: Boolean,
    onClick: (() -> Unit)?
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = LiveCoral.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.36f)),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .clickable(onClick = onClick)
                } else Modifier
            )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (indexLabel != null) {
                        Text(
                            text = indexLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = LiveCoral.copy(alpha = 0.85f)
                        )
                    }
                    Text(
                        text = report.categoryEnum().shortLabel(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = LiveCoral,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = formatTimestampShort(report.createdAt),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (report.details.isNotBlank()) {
                Text(
                    text = report.details,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = if (compactPreview) 2 else Int.MAX_VALUE,
                    overflow = TextOverflow.Ellipsis
                )
            }
            val where = report.roomTitle.ifBlank { "Private DM / Profile" }
            Text(
                text = "By ${report.reporterName.ifBlank { "User" }} · $where",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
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

    VoxCompactDialog(
        onDismissRequest = onDismiss,
        maxWidth = 356.dp,
        accentBorderColor = ModAmber
    ) {
        VoxCompactDialogHeader(
            title = "Warn · $targetName",
            subtitle = "Sends an official warning banner directly to user",
            icon = Icons.Rounded.Warning,
            accentColor = ModAmber,
            onDismiss = onDismiss
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                listOf(
                    "Respectful" to QUICK_WARNING_PRESETS[0],
                    "Harassment" to QUICK_WARNING_PRESETS[1],
                    "No Spam" to QUICK_WARNING_PRESETS[2],
                    "Final Warning" to QUICK_WARNING_PRESETS[3]
                ).forEach { (chipLabel, presetText) ->
                    val picked = messageDraft == presetText
                    Surface(
                        onClick = { messageDraft = presetText },
                        shape = RoundedCornerShape(8.dp),
                        color = if (picked) ModAmber.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (picked) ModAmber else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .heightIn(min = 30.dp)
                            .testTag("warning_preset_${chipLabel.lowercase().replace(" ", "_")}")
                    ) {
                        androidx.compose.foundation.layout.Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = chipLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (picked) ModAmber else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            OutlinedTextField(
                value = messageDraft,
                onValueChange = { messageDraft = it.take(360) },
                label = { Text("Warning Message", fontSize = 11.5.sp) },
                placeholder = { Text("Enter the warning message for $targetName…", fontSize = 12.sp) },
                minLines = 2,
                maxLines = 4,
                textStyle = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("staff_send_warning_input")
            )
        }
        VoxCompactDialogFooter(
            dismissLabel = "Cancel",
            onDismiss = onDismiss,
            confirmLabel = "Send Warning",
            confirmEnabled = messageDraft.trim().isNotEmpty(),
            confirmContainerColor = ModAmber,
            confirmContentColor = Color.Black,
            confirmTestTag = "staff_confirm_send_warning_button",
            onConfirm = {
                val clean = messageDraft.trim()
                if (clean.isNotEmpty()) {
                    onSendWarning(clean)
                    onDismiss()
                }
            }
        )
    }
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
        shape = RoundedCornerShape(9.dp),
        color = if (enabled) {
            tint.copy(alpha = 0.10f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            1.dp,
            if (enabled) tint.copy(alpha = 0.28f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        ),
        modifier = modifier
            .heightIn(min = 34.dp)
            .clip(RoundedCornerShape(9.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) tint else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

