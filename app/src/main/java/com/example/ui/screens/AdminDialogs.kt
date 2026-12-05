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
import com.example.data.AlertSeverity
import com.example.data.ChatRoom
import com.example.data.UserAlert
import com.example.data.UserProfile
import com.example.data.UsernamePolicy
import com.example.ui.components.EnableVolumeDownPttInDialog
import com.example.ui.components.StaffTierBadge
import com.example.ui.components.usernameColor
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoiceCyan

@Composable
fun EditRoomNameDialog(
    room: ChatRoom,
    onSave: (newTitle: String, newTopic: String) -> Unit,
    onDeleteName: (currentTopic: String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(room.id) { mutableStateOf(room.title) }
    var topic by remember(room.id) { mutableStateOf(room.topic) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "Edit room name",
                tint = VoiceCyan
            )
        },
        title = { Text("Change or Delete Room Name") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(60) },
                    label = { Text("Room Name (leave blank or tap Delete Name)") },
                    placeholder = { Text("Untitled Room") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_room_title_input")
                )
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it.take(160) },
                    label = { Text("Room Topic / Rules") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_room_topic_input")
                )
                OutlinedButton(
                    onClick = {
                        onDeleteName(topic.trim())
                        onDismiss()
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = LiveCoral),
                    border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_room_name_button")
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete Room Name")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(title.trim(), topic.trim())
                    onDismiss()
                },
                modifier = Modifier.testTag("save_room_name_button")
            ) {
                Text("Save")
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

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = "Alert",
                tint = when (severity) {
                    AlertSeverity.URGENT -> LiveCoral
                    AlertSeverity.WARNING -> ModAmber
                    AlertSeverity.INFO -> VoiceCyan
                }
            )
        },
        title = {
            Text(if (isEditing) "Edit Alert for $targetName" else "Send Alert to $targetName")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Severity", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AlertSeverity.entries.forEach { sev ->
                        FilterChip(
                            selected = severity == sev,
                            onClick = { severity = sev },
                            label = { Text(sev.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(60) },
                    label = { Text("Alert Headline") },
                    placeholder = { Text("Official Moderation Notice") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("alert_title_input")
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it.take(300) },
                    label = { Text("Alert Message") },
                    placeholder = { Text("Please follow community guidelines…") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("alert_message_input")
                )
                if (isEditing) {
                    ToggleSettingRow(
                        title = "Re-notify User",
                        subtitle = "Show this updated alert popup again immediately",
                        checked = reopenForUser,
                        onCheckedChange = { reopenForUser = it }
                    )
                }
                if (isEditing && onDelete != null) {
                    OutlinedButton(
                        onClick = {
                            onDelete()
                            onDismiss()
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = LiveCoral),
                        border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_alert_button")
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete Alert")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.trim().isNotEmpty() && message.trim().isNotEmpty()) {
                        onSave(title.trim(), message.trim(), severity, reopenForUser)
                        onDismiss()
                    }
                },
                enabled = title.trim().isNotEmpty() && message.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (severity == AlertSeverity.URGENT) LiveCoral else MaterialTheme.colorScheme.primary,
                    contentColor = if (severity == AlertSeverity.URGENT) Color.White else MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("confirm_alert_button")
            ) {
                Text(if (isEditing) "Update Alert" else "Send Alert")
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
fun SuspendUserDialog(
    targetName: String,
    onSuspend: (minutes: Long, reason: String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedMinutes by remember { mutableLongStateOf(15L) }
    var customMinutesText by remember { mutableStateOf("15") }
    var reason by remember { mutableStateOf("") }
    val presets = listOf(5L to "5m", 15L to "15m", 30L to "30m", 60L to "1h", 360L to "6h", 1440L to "24h")

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = "Suspend user",
                tint = ModAmber
            )
        },
        title = { Text("Suspend $targetName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Choose how long this member will be suspended from creating or entering rooms:",
                    style = MaterialTheme.typography.bodySmall
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { (mins, label) ->
                        FilterChip(
                            selected = selectedMinutes == mins,
                            onClick = {
                                selectedMinutes = mins
                                customMinutesText = mins.toString()
                            },
                            label = { Text(label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = customMinutesText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(5)
                        customMinutesText = digits
                        digits.toLongOrNull()?.let { selectedMinutes = it }
                    },
                    label = { Text("Duration (minutes, 1–43200)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("suspend_minutes_input")
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(200) },
                    label = { Text("Reason") },
                    placeholder = { Text("Disruptive behavior on stage…") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("suspend_reason_input")
                )
            }
        },
        confirmButton = {
            val mins = customMinutesText.toLongOrNull() ?: 0L
            Button(
                onClick = {
                    if (mins in 1L..43_200L) {
                        onSuspend(mins, reason.trim())
                        onDismiss()
                    }
                },
                enabled = mins in 1L..43_200L,
                colors = ButtonDefaults.buttonColors(containerColor = ModAmber, contentColor = Color(0xFF2B1B00)),
                modifier = Modifier.testTag("confirm_suspend_button")
            ) {
                Text("Suspend")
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
        disableMessaging: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var displayName by remember(profile.userId) { mutableStateOf(profile.displayName) }
    var handle by remember(profile.userId) { mutableStateOf(profile.handle) }
    var bio by remember(profile.userId) { mutableStateOf(profile.bio) }
    var pointsInput by remember(profile.userId) { mutableStateOf(profile.pointsBalance.toString()) }
    var proLifetime by remember(profile.userId) { mutableStateOf(profile.proLifetime) }
    var globallyBanned by remember(profile.userId) { mutableStateOf(profile.globallyBanned) }
    var disableCreateRoom by remember(profile.userId) { mutableStateOf(profile.disableCreateRoom) }
    var disableEnterRoom by remember(profile.userId) { mutableStateOf(profile.disableEnterRoom) }
    var disableMic by remember(profile.userId) { mutableStateOf(profile.disableMic) }
    var disableVideo by remember(profile.userId) { mutableStateOf(profile.disableVideo) }
    var disableMessaging by remember(profile.userId) { mutableStateOf(profile.disableMessaging) }
    var suspendedUntilMillis by remember(profile.userId) { mutableLongStateOf(profile.suspendedUntilMillis) }
    var suspensionReason by remember(profile.userId) { mutableStateOf(profile.suspensionReason) }
    var selectedTab by remember(profile.userId) { mutableIntStateOf(0) } // 0=Profile, 1=Perks, 2=Restrict

    val isCurrentlySuspended = suspendedUntilMillis > System.currentTimeMillis()
    val parsedPoints = pointsInput.trim().toLongOrNull()?.coerceIn(0L, 1_000_000L) ?: profile.pointsBalance
    val activeRestrictionCount = listOf(
        globallyBanned,
        disableCreateRoom,
        disableEnterRoom,
        disableMic,
        disableVideo,
        disableMessaging,
        isCurrentlySuspended
    ).count { it }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        EnableVolumeDownPttInDialog()
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 420.dp)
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
                            badgeCount = 0,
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
                        .heightIn(max = 360.dp)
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
                            OutlinedTextField(
                                value = pointsInput,
                                onValueChange = { raw ->
                                    pointsInput = raw.filter { it.isDigit() }.take(7)
                                },
                                label = { Text("Points (Current: ${profile.pointsBalance} → $parsedPoints)", fontSize = 12.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_edit_user_points_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(5L, 10L, 50L).forEach { bonus ->
                                    Surface(
                                        onClick = {
                                            val next = (parsedPoints + bonus).coerceAtMost(1_000_000L)
                                            pointsInput = next.toString()
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = VoiceCyan.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, VoiceCyan.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 38.dp)
                                            .testTag("admin_give_points_$bonus")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "+$bonus pts",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = VoiceCyan
                                            )
                                        }
                                    }
                                }
                            }
                            CompactAdminToggleRow(
                                title = "Lifetime Pro Member",
                                subtitle = "Permanent VOX Pro without renewal",
                                checked = proLifetime,
                                onCheckedChange = { proLifetime = it },
                                modifier = Modifier.testTag("admin_lifetime_pro_switch")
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
                                subtitle = null,
                                checked = disableMessaging,
                                accent = LiveCoral,
                                onCheckedChange = { disableMessaging = it },
                                modifier = Modifier.testTag("admin_disable_messaging_switch")
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                // Compact Footer Actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 42.dp)
                    ) {
                        Text("Cancel")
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
                                    parsedPoints,
                                    proLifetime,
                                    disableMessaging
                                )
                                onDismiss()
                            }
                        },
                        enabled = displayName.trim().isNotEmpty() && handle.trim().length >= 2,
                        shape = RoundedCornerShape(11.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 42.dp)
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

    AlertDialog(
        onDismissRequest = {
            if (!isUrgent) {
                onDismissLater?.invoke() ?: onAcknowledge()
            }
        },
        icon = {
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = "Staff alert",
                tint = accentColor,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accentColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "${severity.label.uppercase()} ALERT",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = alert.title.ifBlank { "Staff Alert" },
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "From:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = alert.senderName.ifBlank { senderTier.label },
                        style = MaterialTheme.typography.labelLarge,
                        color = usernameColor(senderTier)
                    )
                    StaffTierBadge(tier = senderTier)
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = alert.message,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                if (!isUrgent) {
                    Text(
                        text = "Non-urgent alert — won't repeat if dismissed.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onAcknowledge,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isUrgent) LiveCoral else SafetyEmerald,
                    contentColor = if (isUrgent) Color.White else Color(0xFF00261A)
                ),
                modifier = Modifier.testTag("acknowledge_alert_button")
            ) {
                Text("Acknowledge")
            }
        },
        dismissButton = if (!isUrgent && onDismissLater != null) {
            {
                TextButton(
                    onClick = onDismissLater,
                    modifier = Modifier.testTag("dismiss_non_urgent_alert_button")
                ) {
                    Text("Dismiss")
                }
            }
        } else null
    )
}
