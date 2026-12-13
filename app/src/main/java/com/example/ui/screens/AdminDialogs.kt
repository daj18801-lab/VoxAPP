package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.Timer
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AdminMembershipEditAction
import com.example.data.AdminUserPerkEdits
import com.example.data.AlertSeverity
import com.example.data.ChatRoom
import com.example.data.ProTier
import com.example.data.RestrictableFeature
import com.example.data.UserAlert
import com.example.data.UserProfile
import com.example.data.UsernamePolicy
import com.example.ui.components.EnableVolumeDownPttInDialog
import com.example.ui.components.StaffTierBadge
import com.example.ui.components.VoxCompactDialog
import com.example.ui.components.VoxCompactDialogFooter
import com.example.ui.components.VoxCompactDialogHeader
import com.example.ui.components.usernameColor
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxInkPrimary
import com.example.ui.theme.VoxTheme

@Composable
fun EditRoomNameDialog(
    room: ChatRoom,
    onSave: (newTitle: String, newTopic: String) -> Unit,
    onDeleteName: (currentTopic: String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(room.id) { mutableStateOf(room.title) }
    var topic by remember(room.id) { mutableStateOf(room.topic) }

    VoxCompactDialog(
        onDismissRequest = onDismiss,
        maxWidth = 356.dp
    ) {
        VoxCompactDialogHeader(
            title = "Edit Room Name",
            subtitle = "Rename or clear room title & topic",
            icon = Icons.Rounded.Edit,
            accentColor = VoiceCyan,
            onDismiss = onDismiss
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(60) },
                label = { Text("Room Name", fontSize = 11.5.sp) },
                placeholder = { Text("Untitled Room", fontSize = 12.sp) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_room_title_input")
            )
            OutlinedTextField(
                value = topic,
                onValueChange = { topic = it.take(160) },
                label = { Text("Room Topic / Rules", fontSize = 11.5.sp) },
                minLines = 2,
                maxLines = 3,
                textStyle = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_room_topic_input")
            )
        }
        VoxCompactDialogFooter(
            leadingContent = {
                TextButton(
                    onClick = {
                        onDeleteName(topic.trim())
                        onDismiss()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = LiveCoral),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .heightIn(min = 34.dp)
                        .testTag("delete_room_name_button")
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Clear Name", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }
            },
            dismissLabel = "Cancel",
            onDismiss = onDismiss,
            confirmLabel = "Save",
            confirmTestTag = "save_room_name_button",
            onConfirm = {
                onSave(title.trim(), topic.trim())
                onDismiss()
            }
        )
    }
}

@Composable
fun SendOrEditAlertDialog(
    existingAlert: UserAlert?,
    targetName: String,
    onSave: (title: String, message: String, severity: AlertSeverity, reopenForUser: Boolean) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val isEditing = existingAlert != null
    var title by remember(existingAlert?.id) { mutableStateOf(existingAlert?.title ?: "") }
    var message by remember(existingAlert?.id) { mutableStateOf(existingAlert?.message ?: "") }
    var severity by remember(existingAlert?.id) {
        mutableStateOf(existingAlert?.severityEnum() ?: AlertSeverity.WARNING)
    }
    var reopenForUser by remember(existingAlert?.id) { mutableStateOf(true) }

    val severityAccent = when (severity) {
        AlertSeverity.URGENT -> LiveCoral
        AlertSeverity.WARNING -> ModAmber
        AlertSeverity.INFO -> VoiceCyan
    }

    val vox = VoxTheme.colors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        EnableVolumeDownPttInDialog()
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = vox.cardSurface,
            border = BorderStroke(1.dp, vox.cardBorder),
            shadowElevation = if (vox.isDark) 4.dp else 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .widthIn(max = 360.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Compact Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = severityAccent.copy(alpha = 0.16f),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = "Alert",
                                tint = severityAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = if (isEditing) "Edit Alert · $targetName" else "Alert · $targetName",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Compact Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 310.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        AlertSeverity.entries.forEach { sev ->
                            val selected = severity == sev
                            val chipAccent = when (sev) {
                                AlertSeverity.URGENT -> LiveCoral
                                AlertSeverity.WARNING -> ModAmber
                                AlertSeverity.INFO -> VoiceCyan
                            }
                            Surface(
                                onClick = { severity = sev },
                                shape = RoundedCornerShape(9.dp),
                                color = if (selected) chipAccent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    width = if (selected) 1.2.dp else 1.dp,
                                    color = if (selected) chipAccent else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = sev.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) chipAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(60) },
                        label = { Text("Headline", fontSize = 12.sp) },
                        placeholder = { Text("Official Moderation Notice", fontSize = 12.sp) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("alert_title_input")
                    )

                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it.take(300) },
                        label = { Text("Message", fontSize = 12.sp) },
                        placeholder = { Text("Please follow community guidelines…", fontSize = 12.sp) },
                        minLines = 2,
                        maxLines = 3,
                        textStyle = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("alert_message_input")
                    )

                    if (isEditing) {
                        CompactAdminToggleRow(
                            title = "Re-notify User",
                            subtitle = "Show updated alert popup again",
                            checked = reopenForUser,
                            accent = severityAccent,
                            onCheckedChange = { reopenForUser = it }
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Compact Footer Actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isEditing && onDelete != null) {
                        IconButton(
                            onClick = {
                                onDelete()
                                onDismiss()
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("delete_alert_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Delete Alert",
                                tint = LiveCoral,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(
                        onClick = onDismiss,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.heightIn(min = 36.dp)
                    ) {
                        Text("Cancel", style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = {
                            if (title.trim().isNotEmpty() && message.trim().isNotEmpty()) {
                                onSave(title.trim(), message.trim(), severity, reopenForUser)
                                onDismiss()
                            }
                        },
                        enabled = title.trim().isNotEmpty() && message.trim().isNotEmpty(),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (severity == AlertSeverity.URGENT) LiveCoral else MaterialTheme.colorScheme.primary,
                            contentColor = if (severity == AlertSeverity.URGENT) Color.White else MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .testTag("confirm_alert_button")
                    ) {
                        Text(
                            text = if (isEditing) "Update" else "Send Alert",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SuspendUserDialog(
    targetName: String,
    onSuspend: (minutes: Long, reason: String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedMinutes by remember { mutableLongStateOf(15L) }
    var customMinutesText by remember { mutableStateOf("15") }
    var reason by remember { mutableStateOf("") }
    val presets = listOf(5L to "5m", 15L to "15m", 30L to "30m", 60L to "1h", 360L to "6h", 1440L to "24h")

    val mins = customMinutesText.toLongOrNull() ?: 0L
    VoxCompactDialog(
        onDismissRequest = onDismiss,
        maxWidth = 356.dp,
        accentBorderColor = ModAmber
    ) {
        VoxCompactDialogHeader(
            title = "Suspend $targetName",
            subtitle = "Temporarily restrict creating or entering rooms",
            icon = Icons.Rounded.Timer,
            accentColor = ModAmber,
            onDismiss = onDismiss
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                presets.forEach { (presetMins, label) ->
                    val picked = selectedMinutes == presetMins
                    Surface(
                        onClick = {
                            selectedMinutes = presetMins
                            customMinutesText = presetMins.toString()
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = if (picked) ModAmber.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (picked) ModAmber else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.heightIn(min = 30.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = label,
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
                value = customMinutesText,
                onValueChange = { raw ->
                    val digits = raw.filter { it.isDigit() }.take(5)
                    customMinutesText = digits
                    digits.toLongOrNull()?.let { selectedMinutes = it }
                },
                label = { Text("Duration (minutes, 1–43200)", fontSize = 11.5.sp) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("suspend_minutes_input")
            )
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it.take(200) },
                label = { Text("Reason", fontSize = 11.5.sp) },
                placeholder = { Text("Disruptive behavior on stage…", fontSize = 12.sp) },
                minLines = 2,
                maxLines = 3,
                textStyle = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("suspend_reason_input")
            )
        }
        VoxCompactDialogFooter(
            dismissLabel = "Cancel",
            onDismiss = onDismiss,
            confirmLabel = "Suspend",
            confirmEnabled = mins in 1L..43_200L,
            confirmContainerColor = ModAmber,
            confirmContentColor = VoxInkPrimary,
            confirmTestTag = "confirm_suspend_button",
            onConfirm = {
                if (mins in 1L..43_200L) {
                    onSuspend(mins, reason.trim())
                    onDismiss()
                }
            }
        )
    }
}

@Composable
fun EditUserAdminDialog(
    profile: UserProfile,
    onSave: (
        displayName: String,
        handle: String,
        bio: String,
        globallyBanned: Boolean,
        disableCreateRoom: Boolean,
        disableEnterRoom: Boolean,
        disableMic: Boolean,
        disableVideo: Boolean,
        suspendedUntilMillis: Long,
        suspensionReason: String,
        pointsBalance: Long,
        proLifetime: Boolean,
        disableMessaging: Boolean,
        perkEdits: AdminUserPerkEdits
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val perksState = rememberAdminEditUserPerksState(profile)
    var displayName by remember(profile.userId) { mutableStateOf(profile.displayName) }
    var handle by remember(profile.userId) { mutableStateOf(profile.handle) }
    var bio by remember(profile.userId) { mutableStateOf(profile.bio) }
    var globallyBanned by remember(profile.userId) { mutableStateOf(profile.globallyBanned) }
    var disableCreateRoom by remember(profile.userId) { mutableStateOf(profile.disableCreateRoom) }
    var disableEnterRoom by remember(profile.userId) { mutableStateOf(profile.disableEnterRoom) }
    var disableMic by remember(profile.userId) { mutableStateOf(profile.disableMic) }
    var disableVideo by remember(profile.userId) { mutableStateOf(profile.disableVideo) }
    var disableMessaging by remember(profile.userId) { mutableStateOf(profile.disableMessaging) }
    var disableBuyPttMinutes by remember(profile.userId) {
        mutableStateOf(profile.isFeaturePermanentlyDisabled(RestrictableFeature.BUY_PTT_MINUTES))
    }
    var disableBuyVoiceMinutes by remember(profile.userId) {
        mutableStateOf(profile.isFeaturePermanentlyDisabled(RestrictableFeature.BUY_VOICE_MINUTES))
    }
    var disableGifting by remember(profile.userId) {
        mutableStateOf(profile.isFeaturePermanentlyDisabled(RestrictableFeature.GIFTING))
    }
    var disableViewingDms by remember(profile.userId) {
        mutableStateOf(profile.isFeaturePermanentlyDisabled(RestrictableFeature.VIEW_DMS))
    }
    var restrictVoiceCalls by remember(profile.userId) {
        mutableStateOf(profile.isFeaturePermanentlyDisabled(RestrictableFeature.VOICE_CALLS))
    }
    var restrictLockscreen by remember(profile.userId) {
        mutableStateOf(profile.isFeaturePermanentlyDisabled(RestrictableFeature.LOCKSCREEN))
    }
    var suspendedUntilMillis by remember(profile.userId) { mutableLongStateOf(profile.suspendedUntilMillis) }
    var suspensionReason by remember(profile.userId) { mutableStateOf(profile.suspensionReason) }
    var selectedTab by remember(profile.userId) { mutableIntStateOf(0) } // 0=Profile, 1=Perks, 2=Restrict

    val nowMs = System.currentTimeMillis()
    val isCurrentlySuspended = suspendedUntilMillis > nowMs
    val pendingPerkChangeCount = perksState.pendingChangeCount
    val activeRestrictionCount = listOf(
        globallyBanned,
        disableCreateRoom,
        disableEnterRoom,
        disableMic,
        disableVideo,
        disableMessaging,
        disableBuyPttMinutes,
        disableBuyVoiceMinutes,
        disableGifting,
        disableViewingDms,
        restrictVoiceCalls,
        restrictLockscreen,
        isCurrentlySuspended
    ).count { it }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        EnableVolumeDownPttInDialog()
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
            tonalElevation = 6.dp,
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .widthIn(max = 376.dp)
                .testTag("admin_edit_user_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Compact Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = LiveCoral.copy(alpha = 0.14f),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ManageAccounts,
                                contentDescription = "Edit user",
                                tint = LiveCoral,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Admin: Edit User & Perks",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${profile.displayName} · @${profile.handle}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close dialog",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Compact 3-Tab Segmented Switcher
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        CompactEditUserTabPill(
                            label = "Profile",
                            icon = Icons.Rounded.Person,
                            selected = selectedTab == 0,
                            accent = MaterialTheme.colorScheme.primary,
                            badgeCount = 0,
                            testTag = "admin_edit_tab_profile",
                            onClick = { selectedTab = 0 },
                            modifier = Modifier.weight(1f)
                        )
                        CompactEditUserTabPill(
                            label = "Perks",
                            icon = Icons.Rounded.Stars,
                            selected = selectedTab == 1,
                            accent = VoiceCyan,
                            badgeCount = pendingPerkChangeCount,
                            testTag = "admin_edit_tab_perks",
                            onClick = { selectedTab = 1 },
                            modifier = Modifier.weight(1f)
                        )
                        CompactEditUserTabPill(
                            label = "Restrict",
                            icon = Icons.Rounded.Shield,
                            selected = selectedTab == 2,
                            accent = LiveCoral,
                            badgeCount = activeRestrictionCount,
                            testTag = "admin_edit_tab_restrict",
                            onClick = { selectedTab = 2 },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                // Compact Tab Content
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { displayName = it.take(UsernamePolicy.MAX_LENGTH) },
                                label = { Text("Display Name (${displayName.length}/${UsernamePolicy.MAX_LENGTH})", fontSize = 12.sp) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_edit_user_name")
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Symbols:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                UsernamePolicy.ADMIN_QUICK_SYMBOLS.forEachIndexed { idx, sym ->
                                    val canAppend = displayName.length + sym.length <= UsernamePolicy.MAX_LENGTH
                                    Surface(
                                        onClick = {
                                            if (canAppend) {
                                                displayName += sym
                                            }
                                        },
                                        enabled = canAppend,
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .heightIn(min = 30.dp)
                                            .testTag("admin_user_name_symbol_$idx")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(text = sym, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = handle,
                                onValueChange = { handle = it.replace(" ", "_").take(30) },
                                label = { Text("Handle", fontSize = 12.sp) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_edit_user_handle")
                            )
                            OutlinedTextField(
                                value = bio,
                                onValueChange = { bio = it.take(200) },
                                label = { Text("Bio", fontSize = 12.sp) },
                                minLines = 1,
                                maxLines = 2,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_edit_user_bio")
                            )
                        }

                        1 -> {
                            AdminEditUserPerksTabContent(
                                profile = profile,
                                state = perksState,
                                nowMs = nowMs
                            )
                        }

                        else -> {
                            if (isCurrentlySuspended) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ModAmber.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Active Suspension",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = ModAmber
                                            )
                                            if (suspensionReason.isNotBlank()) {
                                                Text(
                                                    text = suspensionReason,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                suspendedUntilMillis = 0L
                                                suspensionReason = ""
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.heightIn(min = 34.dp)
                                        ) {
                                            Text("Lift", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                        }
                                    }
                                }
                            }

                            CompactAdminToggleRow(
                                title = "Global Ban",
                                subtitle = "Block from creating or entering rooms",
                                checked = globallyBanned,
                                accent = LiveCoral,
                                onCheckedChange = { globallyBanned = it }
                            )
                            CompactAdminToggleRow(
                                title = "Disable Room Creation",
                                subtitle = null,
                                checked = disableCreateRoom,
                                accent = LiveCoral,
                                onCheckedChange = { disableCreateRoom = it }
                            )
                            CompactAdminToggleRow(
                                title = "Disable Entering Rooms",
                                subtitle = null,
                                checked = disableEnterRoom,
                                accent = LiveCoral,
                                onCheckedChange = { disableEnterRoom = it }
                            )
                            CompactAdminToggleRow(
                                title = "Disable Microphone",
                                subtitle = null,
                                checked = disableMic,
                                accent = ModAmber,
                                onCheckedChange = { disableMic = it }
                            )
                            CompactAdminToggleRow(
                                title = "Disable Video Streaming",
                                subtitle = null,
                                checked = disableVideo,
                                accent = ModAmber,
                                onCheckedChange = { disableVideo = it }
                            )
                            CompactAdminToggleRow(
                                title = "Disable Messaging",
                                subtitle = "Block sending direct messages",
                                checked = disableMessaging,
                                accent = LiveCoral,
                                onCheckedChange = { disableMessaging = it },
                                modifier = Modifier.testTag("admin_disable_messaging_switch")
                            )
                            CompactAdminToggleRow(
                                title = "Restrict Viewing DMs",
                                subtitle = "Block opening and viewing DM conversations",
                                checked = disableViewingDms,
                                accent = LiveCoral,
                                onCheckedChange = { disableViewingDms = it },
                                modifier = Modifier.testTag("admin_disable_viewing_dms_switch")
                            )
                            CompactAdminToggleRow(
                                title = "Restrict Voice Calls",
                                subtitle = "Block starting or answering private voice calls",
                                checked = restrictVoiceCalls,
                                accent = LiveCoral,
                                onCheckedChange = { restrictVoiceCalls = it },
                                modifier = Modifier.testTag("admin_restrict_voice_calls_switch")
                            )
                            CompactAdminToggleRow(
                                title = "Restrict Lockscreen",
                                subtitle = "Disable lockscreen PTT controls and preview",
                                checked = restrictLockscreen,
                                accent = ModAmber,
                                onCheckedChange = { restrictLockscreen = it },
                                modifier = Modifier.testTag("admin_restrict_lockscreen_switch")
                            )
                            CompactAdminToggleRow(
                                title = "Restrict Buying PTT Min",
                                subtitle = "Block purchasing PTT minute packs",
                                checked = disableBuyPttMinutes,
                                accent = ModAmber,
                                onCheckedChange = { disableBuyPttMinutes = it },
                                modifier = Modifier.testTag("admin_disable_buy_ptt_minutes_switch")
                            )
                            CompactAdminToggleRow(
                                title = "Restrict Buying Voice Min",
                                subtitle = "Block purchasing voice minute packs",
                                checked = disableBuyVoiceMinutes,
                                accent = ModAmber,
                                onCheckedChange = { disableBuyVoiceMinutes = it },
                                modifier = Modifier.testTag("admin_disable_buy_voice_minutes_switch")
                            )
                            CompactAdminToggleRow(
                                title = "Restrict Gifting",
                                subtitle = "Block gifting memberships, packs, or gifts to users",
                                checked = disableGifting,
                                accent = ModAmber,
                                onCheckedChange = { disableGifting = it },
                                modifier = Modifier.testTag("admin_disable_gifting_switch")
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                // Compact Footer Actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.heightIn(min = 34.dp)
                    ) {
                        Text("Cancel", style = MaterialTheme.typography.labelMedium)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Button(
                        onClick = {
                            if (displayName.trim().isNotEmpty() && handle.trim().length >= 2) {
                                onSave(
                                    displayName.trim(),
                                    handle.trim(),
                                    bio.trim(),
                                    globallyBanned,
                                    disableCreateRoom,
                                    disableEnterRoom,
                                    disableMic,
                                    disableVideo,
                                    suspendedUntilMillis,
                                    suspensionReason.trim(),
                                    perksState.parsedPoints,
                                    perksState.proLifetime,
                                    disableMessaging,
                                    perksState.toPerkEdits().copy(
                                        disabledFeatureOverrides = mapOf(
                                            RestrictableFeature.BUY_PTT_MINUTES.key to disableBuyPttMinutes,
                                            RestrictableFeature.BUY_VOICE_MINUTES.key to disableBuyVoiceMinutes,
                                            RestrictableFeature.GIFTING.key to disableGifting,
                                            RestrictableFeature.VIEW_DMS.key to disableViewingDms,
                                            RestrictableFeature.VOICE_CALLS.key to restrictVoiceCalls,
                                            RestrictableFeature.LOCKSCREEN.key to restrictLockscreen
                                        )
                                    )
                                )
                                onDismiss()
                            }
                        },
                        enabled = displayName.trim().isNotEmpty() && handle.trim().length >= 2,
                        shape = RoundedCornerShape(9.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 5.dp),
                        modifier = Modifier
                            .heightIn(min = 34.dp)
                            .testTag("confirm_edit_user_button")
                    ) {
                        Text("Save Changes", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactEditUserTabPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    badgeCount: Int,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) accent else Color.Transparent,
        modifier = modifier
            .heightIn(min = 36.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = if (badgeCount > 0) "$label ($badgeCount)" else label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                ),
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactAdminToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    accent: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = { onCheckedChange(!checked) },
        shape = RoundedCornerShape(10.dp),
        color = if (checked) accent.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (checked) accent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (checked) accent else MaterialTheme.colorScheme.onSurface,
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
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
    }
}

@Composable
fun IncomingAlertModalDialog(
    alert: UserAlert,
    onAcknowledge: () -> Unit,
    onDismissLater: (() -> Unit)? = null
) {
    val severity = alert.severityEnum()
    val isUrgent = severity == AlertSeverity.URGENT
    val senderTier = alert.senderTierEnum()
    val accentColor = when (severity) {
        AlertSeverity.URGENT -> LiveCoral
        AlertSeverity.WARNING -> ModAmber
        AlertSeverity.INFO -> VoiceCyan
    }

    VoxCompactDialog(
        onDismissRequest = {
            if (!isUrgent) {
                onDismissLater?.invoke() ?: onAcknowledge()
            }
        },
        maxWidth = 352.dp,
        accentBorderColor = accentColor
    ) {
        VoxCompactDialogHeader(
            title = alert.title.ifBlank { "Staff Alert" },
            subtitle = "${severity.label.uppercase()} ALERT",
            icon = Icons.Rounded.NotificationsActive,
            accentColor = accentColor,
            onDismiss = if (!isUrgent) {
                { onDismissLater?.invoke() ?: onAcknowledge() }
            } else null
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "From:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = alert.senderName.ifBlank { senderTier.label },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = usernameColor(senderTier)
                )
                StaffTierBadge(tier = senderTier)
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = alert.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(10.dp)
                )
            }
            if (!isUrgent) {
                Text(
                    text = "Non-urgent notice — won't repeat if dismissed.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        VoxCompactDialogFooter(
            dismissLabel = if (!isUrgent && onDismissLater != null) "Dismiss" else null,
            dismissTestTag = "dismiss_non_urgent_alert_button",
            onDismiss = if (!isUrgent && onDismissLater != null) onDismissLater else null,
            confirmLabel = "Acknowledge",
            confirmContainerColor = if (isUrgent) LiveCoral else SafetyEmerald,
            confirmContentColor = Color.White,
            confirmTestTag = "acknowledge_alert_button",
            onConfirm = onAcknowledge
        )
    }
}
