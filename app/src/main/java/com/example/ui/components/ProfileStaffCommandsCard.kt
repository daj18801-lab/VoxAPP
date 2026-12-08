package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.StaffTier
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoiceCyan

private enum class ProfileCommandTab(val label: String, val icon: ImageVector) {
    MODERATION("Moderation", Icons.Rounded.Gavel),
    PTT_PASSES("PTT & Passes", Icons.Rounded.Radio),
    ACCOUNT("Account", Icons.Rounded.AdminPanelSettings)
}

/**
 * Easy-to-navigate Admin & Staff Command Hub displayed on another user's profile
 * when viewed by Support Staff or App Admins.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileStaffCommandsCard(
    snapshot: StaffUserQuickSnapshot,
    controller: StaffUserQuickController,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isAdmin = controller.isAdmin
    val accentColor = if (isAdmin) LiveCoral else SafetyEmerald
    val availableTabs = remember(isAdmin) {
        if (isAdmin) {
            listOf(ProfileCommandTab.MODERATION, ProfileCommandTab.PTT_PASSES, ProfileCommandTab.ACCOUNT)
        } else {
            listOf(ProfileCommandTab.MODERATION, ProfileCommandTab.PTT_PASSES)
        }
    }
    var selectedTab by rememberSaveable(snapshot.userId, isAdmin) {
        mutableStateOf(ProfileCommandTab.MODERATION)
    }
    if (selectedTab !in availableTabs) {
        selectedTab = ProfileCommandTab.MODERATION
    }

    val pttRemainingLabel = remember(snapshot.pttSuspendedUntilMillis) {
        if (!snapshot.isPttSuspended) "" else formatPttRemaining(snapshot.pttSuspendedUntilMillis)
    }

    val hasStatusPills = snapshot.isPttSuspended ||
        snapshot.isCurrentlySuspended ||
        snapshot.isGloballyBanned ||
        snapshot.isMessagingDisabled ||
        snapshot.isBlockedByViewer ||
        snapshot.fileReportCount > 0 ||
        snapshot.activeUnlimitedPasses.isNotEmpty() ||
        snapshot.isBusinessAccount

    val collapsedStatusHint = remember(snapshot, expanded) {
        when {
            snapshot.protectOwnerFromCaller -> "App Owner account (protected)"
            expanded -> "Quick moderation, PTT controls & passes for ${snapshot.displayName}"
            snapshot.isGloballyBanned -> "Banned · Tap arrow to view commands"
            snapshot.isCurrentlySuspended -> "Account suspended · Tap arrow to view commands"
            snapshot.isPttSuspended -> "PTT suspended · Tap arrow to view commands"
            snapshot.fileReportCount > 0 -> "${snapshot.fileReportCount} report${if (snapshot.fileReportCount == 1) "" else "s"} · Tap arrow for commands"
            else -> "Tap down arrow to view commands"
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.25.dp, accentColor.copy(alpha = 0.45f)),
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_staff_commands_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = if (expanded) 12.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row (expand / collapse via down arrow)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .clickable(onClick = onToggleExpanded)
                    .testTag("profile_staff_commands_header"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.16f),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isAdmin) Icons.Rounded.AdminPanelSettings else Icons.Rounded.Shield,
                            contentDescription = if (isAdmin) "Admin Commands" else "Staff Commands",
                            tint = accentColor,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isAdmin) "Admin Commands" else "Staff Commands",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = collapsedStatusHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (!expanded && (snapshot.isGloballyBanned || snapshot.isCurrentlySuspended || snapshot.isPttSuspended)) {
                            LiveCoral
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.12f),
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (expanded) "Collapse commands" else "Expand commands",
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // Live moderation status strip (shown when expanded)
                    if (hasStatusPills) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (snapshot.isPttSuspended) {
                                StaffStatusChip(
                                    label = "PTT Suspended ($pttRemainingLabel)",
                                    tint = LiveCoral
                                )
                            }
                            if (snapshot.isCurrentlySuspended) {
                                StaffStatusChip(label = "Account Suspended", tint = LiveCoral)
                            }
                            if (snapshot.isGloballyBanned) {
                                StaffStatusChip(label = "Banned", tint = LiveCoral)
                            }
                            if (snapshot.isMessagingDisabled) {
                                StaffStatusChip(label = "DMs Disabled", tint = ModAmber)
                            }
                            if (snapshot.fileReportCount > 0) {
                                StaffStatusChip(
                                    label = "${snapshot.fileReportCount} Report${if (snapshot.fileReportCount == 1) "" else "s"}",
                                    tint = ModAmber
                                )
                            }
                            if (snapshot.activeUnlimitedPasses.isNotEmpty()) {
                                StaffStatusChip(
                                    label = "Unlimited Pass (${snapshot.activeUnlimitedPasses.keys.joinToString("/") { it.uppercase() }})",
                                    tint = VoiceCyan
                                )
                            }
                            if (snapshot.isBusinessAccount) {
                                StaffStatusChip(label = "Business", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    // Urgent 1-tap Lift PTT Suspension banner whenever target is PTT-suspended
                    if (snapshot.isPttSuspended && !snapshot.protectOwnerFromCaller) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = LiveCoral.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MicOff,
                                        contentDescription = "PTT Live suspended",
                                        tint = LiveCoral,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "PTT Live Suspended · $pttRemainingLabel left",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = LiveCoral
                                    )
                                }
                                if (snapshot.suspensionReason.isNotBlank()) {
                                    Text(
                                        text = snapshot.suspensionReason,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Button(
                                    onClick = { controller.liftPttSuspension(snapshot) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SafetyEmerald,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("profile_lift_ptt_suspension_banner_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LockOpen,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Lift PTT Live Suspension",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Urgent 1-tap Lift Account Suspension banner for Admins
                    if (isAdmin && snapshot.isCurrentlySuspended && !snapshot.protectOwnerFromCaller) {
                        Button(
                            onClick = { controller.liftSuspension(snapshot) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SafetyEmerald,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("profile_lift_account_suspension_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Lift Account Suspension", fontWeight = FontWeight.Bold)
                        }
                    }

                    // Clean Segmented Category Tabs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        availableTabs.forEach { tab ->
                            val selected = selectedTab == tab
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) {
                                    accentColor.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                border = if (selected) {
                                    BorderStroke(1.25.dp, accentColor)
                                } else {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clickable { selectedTab = tab }
                                    .testTag("profile_staff_tab_${tab.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label,
                                        tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Category Command Lists (clean, scannable action rows)
                    when (selectedTab) {
                        ProfileCommandTab.MODERATION -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                StaffCommandActionRow(
                                    icon = Icons.Rounded.Block,
                                    tint = if (snapshot.isBlockedByViewer) SafetyEmerald else LiveCoral,
                                    title = if (snapshot.isBlockedByViewer) "Unblock User" else "Block User",
                                    subtitle = if (snapshot.isBlockedByViewer) {
                                        "Restore messaging & visibility for ${snapshot.displayName}"
                                    } else {
                                        "Instantly block ${snapshot.displayName} & stop incoming messages"
                                    },
                                    testTag = "profile_cmd_block_user",
                                    onClick = { controller.toggleBlockUser(snapshot) }
                                )
                                StaffCommandActionRow(
                                    icon = Icons.Rounded.TimerOff,
                                    tint = ModAmber,
                                    title = "Features & Timers",
                                    subtitle = "Restrict or lift PTT, DM, Rooms, Video & Posting",
                                    testTag = "profile_cmd_features_timers",
                                    onClick = { controller.openFeatureRestrictions(snapshot) }
                                )
                                if (isAdmin) {
                                    StaffCommandActionRow(
                                        icon = Icons.Rounded.NotificationsActive,
                                        tint = VoiceCyan,
                                        title = "Send Warning / Alert",
                                        subtitle = "Deliver an official pop-up notice to ${snapshot.displayName}",
                                        testTag = "profile_cmd_send_alert",
                                        onClick = { controller.openSendAlert(snapshot) }
                                    )
                                }
                                StaffCommandActionRow(
                                    icon = Icons.Rounded.Description,
                                    tint = MaterialTheme.colorScheme.primary,
                                    title = if (snapshot.fileReportCount > 0) {
                                        "User File & Notes (${snapshot.fileReportCount} reports)"
                                    } else {
                                        "User File & Notes"
                                    },
                                    subtitle = "Review moderation history, notes & resolve reports",
                                    testTag = "profile_cmd_user_file",
                                    onClick = { controller.openUserFileNotes(snapshot) }
                                )
                                StaffCommandActionRow(
                                    icon = Icons.Rounded.VisibilityOff,
                                    tint = VoiceCyan,
                                    title = "Activity & Limit Peek",
                                    subtitle = "Quietly view 24h msgs/PTT, tier minutes, stories, cooldowns & reports",
                                    testTag = "profile_cmd_activity_limit_peek",
                                    onClick = { controller.openActivityLimitPeek(snapshot) }
                                )
                                if (isAdmin) {
                                    StaffCommandActionRow(
                                        icon = Icons.Rounded.History,
                                        tint = usernameColor(StaffTier.ADMIN),
                                        title = "Admin History & Notes Lookup",
                                        subtitle = "Pull up recent bans, mutes, perk grants & internal notes on one screen",
                                        testTag = "profile_cmd_admin_history_lookup",
                                        onClick = { controller.openAdminHistoryLookup(snapshot) }
                                    )
                                    if (!snapshot.isCurrentlySuspended) {
                                        StaffCommandActionRow(
                                            icon = Icons.Rounded.Gavel,
                                            tint = LiveCoral,
                                            title = "Suspend Account",
                                            subtitle = "Apply timed suspension from the app",
                                            testTag = "profile_cmd_suspend_account",
                                            onClick = { controller.openSuspendUser(snapshot) }
                                        )
                                    }
                                    StaffCommandActionRow(
                                        icon = Icons.Rounded.ChatBubbleOutline,
                                        tint = if (snapshot.isMessagingDisabled) SafetyEmerald else ModAmber,
                                        title = if (snapshot.isMessagingDisabled) "Re-Enable Messaging" else "Disable Messaging",
                                        subtitle = if (snapshot.isMessagingDisabled) {
                                            "Restore private messaging for this user"
                                        } else {
                                            "Block private DMs for this user"
                                        },
                                        testTag = "profile_cmd_toggle_messaging",
                                        onClick = { controller.toggleMessagingDisabled(snapshot) }
                                    )
                                } else {
                                    StaffCommandActionRow(
                                        icon = Icons.Rounded.Gavel,
                                        tint = LiveCoral,
                                        title = "Request Account Suspension",
                                        subtitle = "Submit suspension request for Admin approval",
                                        testTag = "profile_cmd_request_suspension",
                                        onClick = { controller.openSupportRequestSuspension(snapshot) }
                                    )
                                    if (snapshot.isBusinessAccount) {
                                        StaffCommandActionRow(
                                            icon = Icons.Rounded.Business,
                                            tint = ModAmber,
                                            title = "Request Business Approval",
                                            subtitle = "Request Admin review for this Business account",
                                            testTag = "profile_cmd_business_approval",
                                            onClick = { controller.openSupportBusinessApproval(snapshot) }
                                        )
                                    }
                                }
                            }
                        }

                        ProfileCommandTab.PTT_PASSES -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (snapshot.isPttSuspended) {
                                    StaffCommandActionRow(
                                        icon = Icons.Rounded.LockOpen,
                                        tint = SafetyEmerald,
                                        title = "Lift PTT Live Suspension",
                                        subtitle = "Immediately restore PTT Live ($pttRemainingLabel remaining)",
                                        testTag = "profile_cmd_lift_ptt",
                                        onClick = { controller.liftPttSuspension(snapshot) }
                                    )
                                } else {
                                    StaffCommandActionRow(
                                        icon = Icons.Rounded.MicOff,
                                        tint = LiveCoral,
                                        title = "Suspend PTT Live (24 Hours)",
                                        subtitle = "Immediately block PTT Live walkie-talkie for 24h",
                                        testTag = "profile_cmd_suspend_ptt_24h",
                                        onClick = { controller.suspendPtt24h(snapshot) }
                                    )
                                }
                                if (!snapshot.isPrimaryOwner && (isAdmin || snapshot.tier != StaffTier.ADMIN)) {
                                    StaffCommandActionRow(
                                        icon = Icons.Rounded.PowerSettingsNew,
                                        tint = LiveCoral,
                                        title = "Force-Disconnect / Session Reset",
                                        subtitle = "Drop stuck audio, voice call, video call, or PTT so they reconnect cleanly",
                                        testTag = "profile_cmd_force_disconnect_session",
                                        onClick = { controller.openForceDisconnectSession(snapshot) }
                                    )
                                }
                                StaffCommandActionRow(
                                    icon = Icons.Rounded.AllInclusive,
                                    tint = VoiceCyan,
                                    title = "Grant Unlimited Pass / Pro Trial",
                                    subtitle = "Give Unlimited PTT, Voice, Video or VOX Pro Trial",
                                    testTag = "profile_cmd_grant_unlimited_pass",
                                    onClick = { controller.openGrantUnlimitedPass(snapshot) }
                                )
                                StaffCommandActionRow(
                                    icon = Icons.Rounded.MeetingRoom,
                                    tint = MaterialTheme.colorScheme.primary,
                                    title = "Move User to Room",
                                    subtitle = "Transfer user directly into an active room",
                                    testTag = "profile_cmd_send_room",
                                    onClick = { controller.openSendToRoom(snapshot) }
                                )
                                if (isAdmin) {
                                    StaffCommandActionRow(
                                        icon = Icons.Rounded.SupportAgent,
                                        tint = SafetyEmerald,
                                        title = "Send to Support Chat",
                                        subtitle = "Connect ${snapshot.displayName} with a Support Staff member",
                                        testTag = "profile_cmd_send_support",
                                        onClick = { controller.openSendToSupport(snapshot) }
                                    )
                                }
                            }
                        }

                        ProfileCommandTab.ACCOUNT -> {
                            if (isAdmin) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StaffCommandActionRow(
                                        icon = Icons.Rounded.Edit,
                                        tint = VoiceCyan,
                                        title = "Edit Profile, Points & Perks",
                                        subtitle = "Rename, adjust points, Lifetime Pro, Ban & flags",
                                        testTag = "profile_cmd_edit_user",
                                        onClick = { controller.openEditUser(snapshot) }
                                    )
                                    StaffCommandActionRow(
                                        icon = Icons.Rounded.Security,
                                        tint = SafetyEmerald,
                                        title = if (snapshot.tier == StaffTier.SUPPORT) {
                                            "Remove Support Staff Role"
                                        } else {
                                            "Promote to Support Staff"
                                        },
                                        subtitle = "Current role: ${snapshot.tier.name.lowercase().replaceFirstChar { it.uppercase() }}",
                                        testTag = "profile_cmd_toggle_support_role",
                                        onClick = { controller.toggleSupportTier(snapshot) }
                                    )
                                    StaffCommandActionRow(
                                        icon = Icons.Rounded.AdminPanelSettings,
                                        tint = ModAmber,
                                        title = if (snapshot.tier == StaffTier.ADMIN) {
                                            "Remove Admin Role"
                                        } else {
                                            "Promote to App Admin"
                                        },
                                        subtitle = "Grant or revoke full App Admin privileges",
                                        testTag = "profile_cmd_toggle_admin_role",
                                        onClick = { controller.toggleAdminTier(snapshot) }
                                    )
                                    if (snapshot.isBusinessAccount) {
                                        StaffCommandActionRow(
                                            icon = Icons.Rounded.Block,
                                            tint = LiveCoral,
                                            title = "Revoke Business Account",
                                            subtitle = "Remove Business tier & company team status",
                                            testTag = "profile_cmd_revoke_business",
                                            onClick = { controller.openRevokeBusiness(snapshot) }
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
}

/**
 * Compact popup menu triggered by the Staff/Admin icon beside a user's profile picture.
 * Houses all Staff and Admin commands neatly with segmented tabs and a scrollable list.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileStaffCommandsPopupDialog(
    snapshot: StaffUserQuickSnapshot,
    controller: StaffUserQuickController,
    onDismiss: () -> Unit
) {
    val isAdmin = controller.isAdmin
    val accentColor = if (isAdmin) LiveCoral else SafetyEmerald
    val availableTabs = remember(isAdmin) {
        if (isAdmin) {
            listOf(ProfileCommandTab.MODERATION, ProfileCommandTab.PTT_PASSES, ProfileCommandTab.ACCOUNT)
        } else {
            listOf(ProfileCommandTab.MODERATION, ProfileCommandTab.PTT_PASSES)
        }
    }
    var selectedTab by rememberSaveable(snapshot.userId, isAdmin) {
        mutableStateOf(ProfileCommandTab.MODERATION)
    }
    if (selectedTab !in availableTabs) {
        selectedTab = ProfileCommandTab.MODERATION
    }

    val pttRemainingLabel = remember(snapshot.pttSuspendedUntilMillis) {
        if (!snapshot.isPttSuspended) "" else formatPttRemaining(snapshot.pttSuspendedUntilMillis)
    }

    val hasStatusPills = snapshot.isPttSuspended ||
        snapshot.isCurrentlySuspended ||
        snapshot.isGloballyBanned ||
        snapshot.isMessagingDisabled ||
        snapshot.fileReportCount > 0 ||
        snapshot.activeUnlimitedPasses.isNotEmpty() ||
        snapshot.isBusinessAccount

    fun runCommand(action: () -> Unit) {
        action()
        if (!controller.hasActiveSubWindow) {
            onDismiss()
        }
    }

    val popupScrollState = rememberScrollState()
    if (!controller.hasActiveSubWindow) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.25.dp, accentColor.copy(alpha = 0.45f)),
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .widthIn(max = 350.dp)
                .heightIn(max = 520.dp)
                .testTag("profile_staff_commands_popup_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Compact Popup Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = accentColor.copy(alpha = 0.16f),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isAdmin) Icons.Rounded.AdminPanelSettings else Icons.Rounded.Shield,
                                contentDescription = if (isAdmin) "Admin Commands" else "Staff Commands",
                                tint = accentColor,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isAdmin) "Admin Commands" else "Staff Commands",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (snapshot.protectOwnerFromCaller) {
                                "${snapshot.displayName} · Protected Owner"
                            } else {
                                snapshot.displayName
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("profile_staff_commands_popup_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close commands menu",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Compact Segmented Category Tabs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    availableTabs.forEach { tab ->
                        val selected = selectedTab == tab
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) {
                                accentColor.copy(alpha = 0.16f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            border = if (selected) {
                                BorderStroke(1.25.dp, accentColor)
                            } else {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable { selectedTab = tab }
                                .testTag("profile_staff_popup_tab_${tab.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                // Scrollable Compact Command List
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(popupScrollState),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    if (hasStatusPills) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (snapshot.isPttSuspended) {
                                StaffStatusChip(label = "PTT Suspended ($pttRemainingLabel)", tint = LiveCoral)
                            }
                            if (snapshot.isCurrentlySuspended) {
                                StaffStatusChip(label = "Account Suspended", tint = LiveCoral)
                            }
                            if (snapshot.isGloballyBanned) {
                                StaffStatusChip(label = "Banned", tint = LiveCoral)
                            }
                            if (snapshot.isMessagingDisabled) {
                                StaffStatusChip(label = "DMs Disabled", tint = ModAmber)
                            }
                            if (snapshot.isBlockedByViewer) {
                                StaffStatusChip(label = "Blocked", tint = LiveCoral)
                            }
                            if (snapshot.fileReportCount > 0) {
                                StaffStatusChip(
                                    label = "${snapshot.fileReportCount} Report${if (snapshot.fileReportCount == 1) "" else "s"}",
                                    tint = ModAmber
                                )
                            }
                            if (snapshot.activeUnlimitedPasses.isNotEmpty()) {
                                StaffStatusChip(
                                    label = "Pass (${snapshot.activeUnlimitedPasses.keys.joinToString("/") { it.uppercase() }})",
                                    tint = VoiceCyan
                                )
                            }
                            if (snapshot.isBusinessAccount) {
                                StaffStatusChip(label = "Business", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    if (snapshot.isPttSuspended && !snapshot.protectOwnerFromCaller) {
                        Button(
                            onClick = { runCommand { controller.liftPttSuspension(snapshot) } },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SafetyEmerald,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("profile_popup_lift_ptt_suspension_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LockOpen,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Lift PTT Suspension ($pttRemainingLabel)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (isAdmin && snapshot.isCurrentlySuspended && !snapshot.protectOwnerFromCaller) {
                        Button(
                            onClick = { runCommand { controller.liftSuspension(snapshot) } },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SafetyEmerald,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("profile_popup_lift_account_suspension_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Lift Account Suspension",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    when (selectedTab) {
                        ProfileCommandTab.MODERATION -> {
                            StaffCommandActionRow(
                                icon = Icons.Rounded.TimerOff,
                                tint = ModAmber,
                                title = "Features & Timers",
                                subtitle = "Restrict or lift PTT, DM, Rooms, Video & Posting",
                                testTag = "profile_cmd_features_timers",
                                onClick = { runCommand { controller.openFeatureRestrictions(snapshot) } }
                            )
                            StaffCommandActionRow(
                                icon = Icons.Rounded.Block,
                                tint = if (snapshot.isBlockedByViewer) SafetyEmerald else LiveCoral,
                                title = if (snapshot.isBlockedByViewer) "Unblock User" else "Block User",
                                subtitle = if (snapshot.isBlockedByViewer) {
                                    "Restore messaging & visibility for ${snapshot.displayName}"
                                } else {
                                    "Instantly block ${snapshot.displayName} & stop incoming messages"
                                },
                                testTag = "profile_popup_cmd_block_user",
                                onClick = { runCommand { controller.toggleBlockUser(snapshot) } }
                            )
                            if (isAdmin) {
                                StaffCommandActionRow(
                                    icon = Icons.Rounded.NotificationsActive,
                                    tint = VoiceCyan,
                                    title = "Send Warning / Alert",
                                    subtitle = "Deliver an official pop-up notice to ${snapshot.displayName}",
                                    testTag = "profile_cmd_send_alert",
                                    onClick = { runCommand { controller.openSendAlert(snapshot) } }
                                )
                            }
                            StaffCommandActionRow(
                                icon = Icons.Rounded.Description,
                                tint = MaterialTheme.colorScheme.primary,
                                title = if (snapshot.fileReportCount > 0) {
                                    "User File & Notes (${snapshot.fileReportCount} reports)"
                                } else {
                                    "User File & Notes"
                                },
                                subtitle = "Review moderation history, notes & resolve reports",
                                testTag = "profile_cmd_user_file",
                                onClick = { runCommand { controller.openUserFileNotes(snapshot) } }
                            )
                            StaffCommandActionRow(
                                icon = Icons.Rounded.VisibilityOff,
                                tint = VoiceCyan,
                                title = "Activity & Limit Peek",
                                subtitle = "View 24h msgs/PTT, tier minutes, stories & reports",
                                testTag = "profile_cmd_activity_limit_peek",
                                onClick = { runCommand { controller.openActivityLimitPeek(snapshot) } }
                            )
                            if (isAdmin) {
                                StaffCommandActionRow(
                                    icon = Icons.Rounded.History,
                                    tint = usernameColor(StaffTier.ADMIN),
                                    title = "Admin History & Notes Lookup",
                                    subtitle = "Recent bans, mutes, perk grants & internal notes",
                                    testTag = "profile_cmd_admin_history_lookup",
                                    onClick = { runCommand { controller.openAdminHistoryLookup(snapshot) } }
                                )
                                if (!snapshot.isCurrentlySuspended) {
                                    StaffCommandActionRow(
                                        icon = Icons.Rounded.Gavel,
                                        tint = LiveCoral,
                                        title = "Suspend Account",
                                        subtitle = "Apply timed suspension from the app",
                                        testTag = "profile_cmd_suspend_account",
                                        onClick = { runCommand { controller.openSuspendUser(snapshot) } }
                                    )
                                }
                                StaffCommandActionRow(
                                    icon = Icons.Rounded.ChatBubbleOutline,
                                    tint = if (snapshot.isMessagingDisabled) SafetyEmerald else ModAmber,
                                    title = if (snapshot.isMessagingDisabled) "Re-Enable Messaging" else "Disable Messaging",
                                    subtitle = if (snapshot.isMessagingDisabled) {
                                        "Restore private messaging for this user"
                                    } else {
                                        "Block private DMs for this user"
                                    },
                                    testTag = "profile_cmd_toggle_messaging",
                                    onClick = { runCommand { controller.toggleMessagingDisabled(snapshot) } }
                                )
                            } else {
                                StaffCommandActionRow(
                                    icon = Icons.Rounded.Gavel,
                                    tint = LiveCoral,
                                    title = "Request Account Suspension",
                                    subtitle = "Submit suspension request for Admin approval",
                                    testTag = "profile_cmd_request_suspension",
                                    onClick = { runCommand { controller.openSupportRequestSuspension(snapshot) } }
                                )
                                if (snapshot.isBusinessAccount) {
                                    StaffCommandActionRow(
                                        icon = Icons.Rounded.Business,
                                        tint = ModAmber,
                                        title = "Request Business Approval",
                                        subtitle = "Request Admin review for this Business account",
                                        testTag = "profile_cmd_business_approval",
                                        onClick = { runCommand { controller.openSupportBusinessApproval(snapshot) } }
                                    )
                                }
                            }
                        }

                        ProfileCommandTab.PTT_PASSES -> {
                            if (snapshot.isPttSuspended) {
                                StaffCommandActionRow(
                                    icon = Icons.Rounded.LockOpen,
                                    tint = SafetyEmerald,
                                    title = "Lift PTT Live Suspension",
                                    subtitle = "Immediately restore PTT Live ($pttRemainingLabel left)",
                                    testTag = "profile_cmd_lift_ptt",
                                    onClick = { runCommand { controller.liftPttSuspension(snapshot) } }
                                )
                            } else {
                                StaffCommandActionRow(
                                    icon = Icons.Rounded.MicOff,
                                    tint = LiveCoral,
                                    title = "Suspend PTT Live (24 Hours)",
                                    subtitle = "Immediately block PTT Live walkie-talkie for 24h",
                                    testTag = "profile_cmd_suspend_ptt_24h",
                                    onClick = { runCommand { controller.suspendPtt24h(snapshot) } }
                                )
                            }
                            if (!snapshot.isPrimaryOwner && (isAdmin || snapshot.tier != StaffTier.ADMIN)) {
                                StaffCommandActionRow(
                                    icon = Icons.Rounded.PowerSettingsNew,
                                    tint = LiveCoral,
                                    title = "Force-Disconnect / Session Reset",
                                    subtitle = "Drop stuck audio, call, video, or PTT cleanly",
                                    testTag = "profile_cmd_force_disconnect_session",
                                    onClick = { runCommand { controller.openForceDisconnectSession(snapshot) } }
                                )
                            }
                            StaffCommandActionRow(
                                icon = Icons.Rounded.AllInclusive,
                                tint = VoiceCyan,
                                title = "Grant Unlimited Pass / Pro Trial",
                                subtitle = "Give Unlimited PTT, Voice, Video or VOX Pro Trial",
                                testTag = "profile_cmd_grant_unlimited_pass",
                                onClick = { runCommand { controller.openGrantUnlimitedPass(snapshot) } }
                            )
                            StaffCommandActionRow(
                                icon = Icons.Rounded.MeetingRoom,
                                tint = MaterialTheme.colorScheme.primary,
                                title = "Move User to Room",
                                subtitle = "Transfer user directly into an active room",
                                testTag = "profile_cmd_send_room",
                                onClick = { runCommand { controller.openSendToRoom(snapshot) } }
                            )
                            if (isAdmin) {
                                StaffCommandActionRow(
                                    icon = Icons.Rounded.SupportAgent,
                                    tint = SafetyEmerald,
                                    title = "Send to Support Chat",
                                    subtitle = "Connect ${snapshot.displayName} with Support Staff",
                                    testTag = "profile_cmd_send_support",
                                    onClick = { runCommand { controller.openSendToSupport(snapshot) } }
                                )
                            }
                        }

                        ProfileCommandTab.ACCOUNT -> {
                            if (isAdmin) {
                                StaffCommandActionRow(
                                    icon = Icons.Rounded.Edit,
                                    tint = VoiceCyan,
                                    title = "Edit Profile, Points & Perks",
                                    subtitle = "Rename, adjust points, Lifetime Pro, Ban & flags",
                                    testTag = "profile_cmd_edit_user",
                                    onClick = { runCommand { controller.openEditUser(snapshot) } }
                                )
                                StaffCommandActionRow(
                                    icon = Icons.Rounded.Security,
                                    tint = SafetyEmerald,
                                    title = if (snapshot.tier == StaffTier.SUPPORT) {
                                        "Remove Support Staff Role"
                                    } else {
                                        "Promote to Support Staff"
                                    },
                                    subtitle = "Current role: ${snapshot.tier.name.lowercase().replaceFirstChar { it.uppercase() }}",
                                    testTag = "profile_cmd_toggle_support_role",
                                    onClick = { runCommand { controller.toggleSupportTier(snapshot) } }
                                )
                                StaffCommandActionRow(
                                    icon = Icons.Rounded.AdminPanelSettings,
                                    tint = ModAmber,
                                    title = if (snapshot.tier == StaffTier.ADMIN) {
                                        "Remove Admin Role"
                                    } else {
                                        "Promote to App Admin"
                                    },
                                    subtitle = "Grant or revoke full App Admin privileges",
                                    testTag = "profile_cmd_toggle_admin_role",
                                    onClick = { runCommand { controller.toggleAdminTier(snapshot) } }
                                )
                                if (snapshot.isBusinessAccount) {
                                    StaffCommandActionRow(
                                        icon = Icons.Rounded.Block,
                                        tint = LiveCoral,
                                        title = "Revoke Business Account",
                                        subtitle = "Remove Business tier & company team status",
                                        testTag = "profile_cmd_revoke_business",
                                        onClick = { runCommand { controller.openRevokeBusiness(snapshot) } }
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
}

@Composable
private fun StaffStatusChip(
    label: String,
    tint: Color
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.4f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = tint,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun StaffCommandActionRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = tint.copy(alpha = 0.15f),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = tint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun formatPttRemaining(untilMillis: Long): String {
    val remainingMs = (untilMillis - System.currentTimeMillis()).coerceAtLeast(60_000L)
    val totalMinutes = remainingMs / 60_000L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
        hours > 0L && minutes > 0L -> "${hours}h ${minutes}m"
        hours > 0L -> "${hours}h"
        else -> "${minutes.coerceAtLeast(1L)}m"
    }
}
