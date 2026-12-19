package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Eject
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ChatMessage
import com.example.data.ChatRoom
import com.example.data.ModActionType
import com.example.data.ModerationLog
import com.example.data.ParticipantRole
import com.example.data.ReportCategory
import com.example.data.RoomParticipant
import com.example.data.RoomStatus
import com.example.data.StaffCapabilities
import com.example.data.StaffTier
import com.example.ui.components.ConfigureRoomPinDialog
import com.example.ui.components.RolePillBadge
import com.example.ui.components.SpeakingAvatarCircle
import com.example.ui.components.StaffTierBadge
import com.example.ui.components.VoxCompactDialog
import com.example.ui.components.VoxCompactDialogFooter
import com.example.ui.components.VoxCompactDialogHeader
import com.example.ui.components.formatTimestampShort
import com.example.ui.components.openReportUsernameBorder
import com.example.ui.components.usernameColor
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxTheme

@Composable
fun ModerationCenterSheetContent(
    room: ChatRoom,
    currentUserId: String,
    staffCapabilities: StaffCapabilities,
    modLogs: List<ModerationLog>,
    onUpdateSettings: (
        autoModEnabled: Boolean?,
        autoModBlockMode: Boolean?,
        linksBlocked: Boolean?,
        roomLocked: Boolean?,
        stageMicLocked: Boolean?,
        slowModeSeconds: Long?,
        videoEnabled: Boolean?,
        blockedWords: List<String>?,
        actionType: ModActionType,
        reason: String
    ) -> Unit,
    onOpenEditRoom: () -> Unit,
    onUnmuteUser: (String) -> Unit,
    onUnbanUser: (String) -> Unit,
    onRemoveBounce: (userId: String, userName: String) -> Unit = { _, _ -> },
    onBanBouncedUser: (userId: String, userName: String) -> Unit = { _, _ -> },
    onUpdateRoomPinLock: (pinLocked: Boolean, pinCode: String) -> Unit = { _, _ -> },
    isClearingStuckUsers: Boolean = false,
    onClearStuckUsers: (() -> Unit)? = null,
    onCloseRoom: () -> Unit
) {
    val isMod = room.hasModPrivileges(currentUserId, staffCapabilities.tier)
    val canBan = room.canBanInRoom(currentUserId, staffCapabilities.tier)
    val canManageBansAndBounces = room.canManageBansAndBounces(currentUserId, staffCapabilities.tier)
    val canManagePin = room.canManagePinLock(currentUserId, staffCapabilities.tier)
    val canEditOrClose = room.canEditOrCloseRoom(currentUserId, staffCapabilities.tier)
    val activeBounces = remember(room.bouncedUntilByUserId, room.bouncedNamesByUserId) {
        room.activeBounces()
    }
    var selectedTab by remember { mutableIntStateOf(0) }
    var newWord by remember { mutableStateOf("") }
    var showPinDialog by remember { mutableStateOf(false) }

    val vox = VoxTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = vox.onlineBadge.container,
                    border = BorderStroke(1.dp, vox.onlineBadge.border),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = "Moderation shield",
                            tint = vox.onlineBadge.content,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Room Safety & Moderation",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = when {
                            staffCapabilities.isAdmin -> "App Owner Administrator · Full Control"
                            room.isRoomAdmin(currentUserId) -> "Room Administrator · Manage PIN, Bounces, Bans & Co-Admins"
                            staffCapabilities.isSupport -> "Support Staff · Bounce, Kick, Mute & Request Suspension"
                            room.isCoAdmin(currentUserId) -> "Room Co-Admin · Bounce, Kick & Mute Controls"
                            else -> "View-Only Safety Status"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        val effectiveSelectedTab = if (selectedTab == 2 && !isMod) 0 else selectedTab
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = vox.subtleCardSurface,
            border = BorderStroke(1.dp, vox.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val tabs = buildList {
                    add(Triple(0, "Controls", "mod_tab_controls"))
                    add(Triple(1, "Restricted (${room.mutedUserIds.size + activeBounces.size + room.bannedUserIds.size})", "mod_tab_restricted"))
                    if (isMod) add(Triple(2, "Audit (${modLogs.size})", "mod_tab_audit"))
                }
                tabs.forEach { (idx, label, tag) ->
                    val active = effectiveSelectedTab == idx
                    Surface(
                        onClick = { selectedTab = idx },
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 38.dp)
                            .testTag(tag)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (active) Modifier.background(vox.activePillBrush) else Modifier)
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold
                                ),
                                color = if (active) vox.activePillContent else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (effectiveSelectedTab) {
                0 -> {
                    if (canEditOrClose) {
                        OutlinedButton(
                            onClick = onOpenEditRoom,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, vox.cardBorder),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 42.dp)
                                .testTag("mod_sheet_edit_room_name")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Change or Delete Room Name",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }

                    if (canManagePin) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (room.pinLocked) ModAmber.copy(alpha = 0.14f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(
                                1.dp,
                                if (room.pinLocked) ModAmber.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (room.pinLocked) Icons.Rounded.Pin else Icons.Rounded.LockOpen,
                                        contentDescription = "Room PIN lock status",
                                        tint = if (room.pinLocked) ModAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column {
                                        Text(
                                            text = if (room.pinLocked) "4-Digit PIN Locked (${room.roomPinCode})" else "4-Digit PIN Lock Off",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (room.pinLocked) ModAmber else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (room.pinLocked) {
                                                "Users must enter PIN ${room.roomPinCode} to enter this room"
                                            } else {
                                                "Protect room entry with a 4-digit PIN code"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = { showPinDialog = true },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("mod_sheet_pin_lock_button")
                                ) {
                                    Text(if (room.pinLocked) "Edit PIN" else "Set PIN")
                                }
                            }
                        }
                    }

                    // Panic / Emergency controls
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = LiveCoral.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Emergency Stage Controls",
                                style = MaterialTheme.typography.titleSmall,
                                color = LiveCoral
                            )
                            ToggleSettingRow(
                                title = "Panic Mute Stage Mics",
                                subtitle = "Immediately silence all non-moderator microphones",
                                checked = room.stageMicLocked,
                                enabled = isMod,
                                onCheckedChange = { locked ->
                                    onUpdateSettings(
                                        null, null, null, null, locked, null, null, null,
                                        ModActionType.STAGE_MUTE,
                                        if (locked) "Locked all non-mod stage microphones" else "Unlocked stage microphones"
                                    )
                                }
                            )
                            ToggleSettingRow(
                                title = "Lock Room Entry",
                                subtitle = "Prevent new users from joining this room",
                                checked = room.roomLocked,
                                enabled = isMod,
                                onCheckedChange = { locked ->
                                    onUpdateSettings(
                                        null, null, null, locked, null, null, null, null,
                                        ModActionType.LOCK_ROOM,
                                        if (locked) "Locked room to new entrants" else "Unlocked room entry"
                                    )
                                }
                            )
                            if (isMod && onClearStuckUsers != null) {
                                HorizontalDivider(color = LiveCoral.copy(alpha = 0.22f))
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = stringResource(R.string.room_clear_stuck_emergency_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.room_clear_stuck_emergency_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedButton(
                                        onClick = onClearStuckUsers,
                                        enabled = !isClearingStuckUsers,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.55f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ModAmber),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("mod_sheet_clear_stuck_users_button")
                                    ) {
                                        if (isClearingStuckUsers) {
                                            CircularProgressIndicator(
                                                strokeWidth = 2.dp,
                                                color = ModAmber,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.CleaningServices,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (isClearingStuckUsers) {
                                                stringResource(R.string.room_clear_stuck_working)
                                            } else {
                                                stringResource(R.string.room_clear_stuck_button_full)
                                            },
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Chat & Media safety switches
                    ToggleSettingRow(
                        title = "Auto-Mod Profanity & Harassment Filter",
                        subtitle = "Screen messages against built-in + custom blocked terms",
                        checked = room.autoModEnabled,
                        enabled = isMod,
                        onCheckedChange = { enabled ->
                            onUpdateSettings(
                                enabled, null, null, null, null, null, null, null,
                                ModActionType.SETTINGS,
                                if (enabled) "Enabled Auto-Mod filter" else "Disabled Auto-Mod filter"
                            )
                        }
                    )

                    ToggleSettingRow(
                        title = "Strict Block Mode",
                        subtitle = "Block flagged messages outright (off = mask with ***)",
                        checked = room.autoModBlockMode,
                        enabled = isMod && room.autoModEnabled,
                        onCheckedChange = { strict ->
                            onUpdateSettings(
                                null, strict, null, null, null, null, null, null,
                                ModActionType.SETTINGS,
                                if (strict) "Set Auto-Mod to Strict Block" else "Set Auto-Mod to Mask & Flag"
                            )
                        }
                    )

                    ToggleSettingRow(
                        title = "Block External Links",
                        subtitle = "Stop spam & phishing URLs in room chat",
                        checked = room.linksBlocked,
                        enabled = isMod,
                        onCheckedChange = { block ->
                            onUpdateSettings(
                                null, null, block, null, null, null, null, null,
                                ModActionType.SETTINGS,
                                if (block) "Blocked links in chat" else "Allowed links in chat"
                            )
                        }
                    )

                    ToggleSettingRow(
                        title = "Allow Live Video Broadcasting",
                        subtitle = "Toggle CameraX streaming capability for the stage",
                        checked = room.videoEnabled,
                        enabled = isMod,
                        onCheckedChange = { enabled ->
                            onUpdateSettings(
                                null, null, null, null, null, null, enabled, null,
                                ModActionType.SETTINGS,
                                if (enabled) "Enabled stage video streaming" else "Disabled stage video streaming"
                            )
                        }
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Slow Mode Cooldown",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0L to "Off", 3L to "3s", 10L to "10s", 30L to "30s").forEach { (sec, label) ->
                                FilterChip(
                                    selected = room.slowModeSeconds == sec,
                                    enabled = isMod,
                                    onClick = {
                                        onUpdateSettings(
                                            null, null, null, null, null, sec, null, null,
                                            ModActionType.SETTINGS,
                                            if (sec == 0L) "Disabled Slow Mode" else "Set Slow Mode to ${sec}s"
                                        )
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Custom Blocked Keywords (${room.blockedWords.size}/50)",
                            style = MaterialTheme.typography.titleSmall
                        )
                        if (isMod) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = newWord,
                                    onValueChange = { newWord = it.take(30) },
                                    placeholder = { Text("Add custom blocked term…") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("custom_blocked_word_input")
                                )
                                IconButton(
                                    onClick = {
                                        val clean = newWord.trim().lowercase()
                                        if (clean.length >= 2) {
                                            val updated = (room.blockedWords + clean).distinct().take(50)
                                            onUpdateSettings(
                                                null, null, null, null, null, null, null, updated,
                                                ModActionType.SETTINGS,
                                                "Added blocked keyword '$clean'"
                                            )
                                            newWord = ""
                                        }
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("add_blocked_word_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Add blocked word", tint = VoiceCyan)
                                }
                            }
                        }

                        if (room.blockedWords.isEmpty()) {
                            Text(
                                text = "Baseline safety dictionary is active. Add room-specific terms above.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                room.blockedWords.forEach { word ->
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(text = word, style = MaterialTheme.typography.labelMedium)
                                            if (isMod) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Remove $word",
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clickable {
                                                            val updated = room.blockedWords.filterNot { it == word }
                                                            onUpdateSettings(
                                                                null, null, null, null, null, null, null, updated,
                                                                ModActionType.SETTINGS,
                                                                "Removed blocked keyword '$word'"
                                                            )
                                                        }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (canEditOrClose) {
                        HorizontalDivider()
                        Button(
                            onClick = onCloseRoom,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LiveCoral,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("close_room_button")
                        ) {
                            Text("End Live Room for Everyone")
                        }
                    }
                }

                1 -> {
                    Text(
                        text = "Bounce List — 24h Lockout (${activeBounces.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = ModAmber
                    )
                    if (activeBounces.isEmpty()) {
                        Text(
                            text = "No users are currently on the 24-hour bounce list.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        activeBounces.forEach { (bouncedUid, bouncedName, _) ->
                            val remaining = room.remainingBounceLabel(bouncedUid)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ModAmber.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bounce_list_row_$bouncedUid")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = bouncedName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "BOUNCED · $remaining remaining (24h lockout)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ModAmber
                                            )
                                        }
                                    }
                                    if (canManageBansAndBounces || canBan) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (canManageBansAndBounces) {
                                                OutlinedButton(
                                                    onClick = { onRemoveBounce(bouncedUid, bouncedName) },
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                        .testTag("remove_bounce_$bouncedUid")
                                                ) {
                                                    Text("Remove Bounce")
                                                }
                                            }
                                            if (canBan) {
                                                Button(
                                                    onClick = { onBanBouncedUser(bouncedUid, bouncedName) },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = LiveCoral,
                                                        contentColor = Color.White
                                                    ),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("ban_bounced_user_$bouncedUid")
                                                ) {
                                                    Text("Ban")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Banned Users (${room.bannedUserIds.size})", style = MaterialTheme.typography.titleSmall)
                    if (room.bannedUserIds.isEmpty()) {
                        Text(
                            text = "No users are banned from this room.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        room.bannedUserIds.forEach { bannedUid ->
                            RestrictedUserRow(
                                displayName = room.bannedDisplayName(bannedUid),
                                badge = "PERMANENTLY BANNED",
                                badgeColor = LiveCoral,
                                canLift = canBan,
                                actionLabel = "Unban",
                                onLift = { onUnbanUser(bannedUid) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Muted Users (${room.mutedUserIds.size})", style = MaterialTheme.typography.titleSmall)
                    if (room.mutedUserIds.isEmpty()) {
                        Text(
                            text = "No users are currently muted.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        room.mutedUserIds.forEach { mutedUid ->
                            RestrictedUserRow(
                                displayName = "User ${mutedUid.take(12)}…",
                                badge = "MUTED",
                                badgeColor = ModAmber,
                                canLift = isMod,
                                actionLabel = "Unmute",
                                onLift = { onUnmuteUser(mutedUid) }
                            )
                        }
                    }
                }

                2 -> if (isMod) {
                    if (modLogs.isEmpty()) {
                        Text(
                            text = "No moderation events recorded yet in this session.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        modLogs.forEach { log ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = log.actionTypeEnum().label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = ModAmber
                                        )
                                        Text(
                                            text = formatTimestampShort(log.createdAt),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = log.reason.ifBlank { "${log.actorName} -> ${log.targetName}" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Actor: ${log.actorName}" + if (log.targetName.isNotBlank()) " · Target: ${log.targetName}" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPinDialog && canManagePin) {
        ConfigureRoomPinDialog(
            currentlyLocked = room.pinLocked,
            currentPin = room.roomPinCode,
            onSave = { locked, pin ->
                onUpdateRoomPinLock(locked, pin)
                showPinDialog = false
            },
            onDismiss = { showPinDialog = false }
        )
    }
}

@Composable
private fun RestrictedUserRow(
    displayName: String,
    badge: String,
    badgeColor: Color,
    canLift: Boolean,
    actionLabel: String,
    onLift: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor
                )
            }
            if (canLift) {
                OutlinedButton(
                    onClick = onLift,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ParticipantsSheetContent(
    room: ChatRoom,
    participants: List<RoomParticipant>,
    currentUserId: String,
    staffCapabilities: StaffCapabilities,
    onSelectParticipant: (RoomParticipant) -> Unit,
    onLongPressParticipant: (RoomParticipant) -> Unit = {},
    onApproveSpeaker: (RoomParticipant) -> Unit,
    stuckParticipantIds: Set<String> = emptySet(),
    isClearingStuckUsers: Boolean = false,
    onClearStuckUsers: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null
) {
    val isMod = room.hasModPrivileges(currentUserId, staffCapabilities.tier)
    val visibleParticipants = participants.filter { !it.invisible }
    // App Admins see all invisible participants; Support Staff see invisible Room Admins (and themselves);
    // regular users & Co-Admins cannot see invisible Room Admins or invisible Staff.
    val invisibleVisibleToViewer = when {
        staffCapabilities.isAdmin -> participants.filter { it.invisible }
        staffCapabilities.isSupport -> participants.filter {
            it.invisible && (it.userId == room.hostId || it.userId == currentUserId)
        }
        else -> emptyList()
    }

    val onStage = visibleParticipants.filter { it.onStage() }
    val handRaised = visibleParticipants.filter { !it.onStage() && it.handRaised }
    val listeners = visibleParticipants.filter { !it.onStage() && !it.handRaised }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp)
            .padding(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Users (${visibleParticipants.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = VoiceCyan,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "On Mic",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WavingHand,
                            contentDescription = null,
                            tint = ModAmber,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Hand",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(LiveCoral)
                        )
                        Text(
                            text = "Muted",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = "Long-press a name for quick actions",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            if (onClose != null) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("room_user_list_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close user list"
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        if (isMod && onClearStuckUsers != null) {
            val stuckCount = visibleParticipants.count { it.userId in stuckParticipantIds }
            OutlinedButton(
                onClick = onClearStuckUsers,
                enabled = !isClearingStuckUsers,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    1.dp,
                    if (stuckCount > 0) ModAmber.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (stuckCount > 0) ModAmber.copy(alpha = 0.12f) else Color.Transparent,
                    contentColor = if (stuckCount > 0) ModAmber else MaterialTheme.colorScheme.onSurface
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("room_drawer_clear_stuck_button")
            ) {
                if (isClearingStuckUsers) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = ModAmber,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.CleaningServices,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when {
                        isClearingStuckUsers -> stringResource(R.string.room_clear_stuck_working)
                        stuckCount > 0 -> "${stringResource(R.string.room_clear_stuck_button_full)} ($stuckCount)"
                        else -> stringResource(R.string.room_clear_stuck_button_full)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (invisibleVisibleToViewer.isNotEmpty()) {
            val invisibleHeader = if (staffCapabilities.isAdmin) {
                "Invisible Staff & Room Admins (${invisibleVisibleToViewer.size} · Admin View)"
            } else {
                "Invisible Room Admin (${invisibleVisibleToViewer.size} · Support Staff View)"
            }
            Text(
                text = invisibleHeader,
                style = MaterialTheme.typography.labelLarge,
                color = usernameColor(staffCapabilities.tier)
            )
            invisibleVisibleToViewer.forEach { p ->
                ParticipantRosterRow(
                    participant = p,
                    isSelf = p.userId == currentUserId,
                    isMuted = p.mutedByMod || room.mutedUserIds.contains(p.userId),
                    isStuckOffline = p.userId in stuckParticipantIds,
                    showApprove = false,
                    onApprove = {},
                    onClick = { onSelectParticipant(p) },
                    onLongClick = { onLongPressParticipant(p) }
                )
            }
        }

        if (handRaised.isNotEmpty()) {
            Text(
                text = "Raised Hands (${handRaised.size})",
                style = MaterialTheme.typography.labelLarge,
                color = ModAmber
            )
            handRaised.forEach { p ->
                ParticipantRosterRow(
                    participant = p,
                    isSelf = p.userId == currentUserId,
                    isMuted = p.mutedByMod || room.mutedUserIds.contains(p.userId),
                    isStuckOffline = p.userId in stuckParticipantIds,
                    showApprove = isMod,
                    onApprove = { onApproveSpeaker(p) },
                    onClick = { onSelectParticipant(p) },
                    onLongClick = { onLongPressParticipant(p) }
                )
            }
        }

        Text(
            text = "On Stage (${onStage.size})",
            style = MaterialTheme.typography.labelLarge,
            color = VoiceCyan
        )
        onStage.forEach { p ->
            ParticipantRosterRow(
                participant = p,
                isSelf = p.userId == currentUserId,
                isMuted = p.mutedByMod || room.mutedUserIds.contains(p.userId),
                isStuckOffline = p.userId in stuckParticipantIds,
                showApprove = false,
                onApprove = {},
                onClick = { onSelectParticipant(p) },
                onLongClick = { onLongPressParticipant(p) }
            )
        }

        if (listeners.isNotEmpty()) {
            Text(
                text = "Audience (${listeners.size})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            listeners.forEach { p ->
                ParticipantRosterRow(
                    participant = p,
                    isSelf = p.userId == currentUserId,
                    isMuted = p.mutedByMod || room.mutedUserIds.contains(p.userId),
                    isStuckOffline = p.userId in stuckParticipantIds,
                    showApprove = false,
                    onApprove = {},
                    onClick = { onSelectParticipant(p) },
                    onLongClick = { onLongPressParticipant(p) }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ParticipantRosterRow(
    participant: RoomParticipant,
    isSelf: Boolean,
    isMuted: Boolean,
    isStuckOffline: Boolean = false,
    showApprove: Boolean,
    onApprove: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val tier = participant.staffTierEnum()
    val haptic = LocalHapticFeedback.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    if (!isSelf) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    }
                }
            )
            .testTag("room_user_list_row_${participant.userId}")
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SpeakingAvatarCircle(
                displayName = participant.displayName,
                colorHex = participant.avatarColorHex,
                speakingLevel = participant.speakingLevel.toFloat(),
                micActive = participant.micActive,
                size = 32.dp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                val isLeader = participant.roleEnum() == ParticipantRole.HOST ||
                    participant.roleEnum() == ParticipantRole.MODERATOR
                val isListeningOnly = !participant.invisible &&
                    !isMuted &&
                    !participant.camActive &&
                    !participant.micActive &&
                    !participant.handRaised
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isSelf) "${participant.displayName} (You)" else participant.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = usernameColor(tier, isRoomLeader = isLeader, userId = participant.userId),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .openReportUsernameBorder(participant.userId)
                    )
                    // Little mic icon directly next to name when user is on the microphone
                    if (participant.micActive) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "On microphone",
                            tint = VoiceCyan,
                            modifier = Modifier
                                .size(16.dp)
                                .testTag("roster_mic_icon_${participant.userId}")
                        )
                    }
                    // Little raised hand icon directly next to name when user raises their hand
                    if (participant.handRaised) {
                        Icon(
                            imageVector = Icons.Rounded.WavingHand,
                            contentDescription = "Hand raised",
                            tint = ModAmber,
                            modifier = Modifier
                                .size(16.dp)
                                .testTag("roster_hand_icon_${participant.userId}")
                        )
                    }
                    // Red dot directly next to name when user is muted
                    if (isMuted) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(LiveCoral)
                                .semantics { contentDescription = "Muted" }
                                .testTag("roster_muted_dot_${participant.userId}")
                        )
                    }
                    // Speaker icon directly next to name when user is listening
                    if (isListeningOnly) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Listening",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(16.dp)
                                .testTag("roster_listening_speaker_${participant.userId}")
                        )
                    }
                    if (participant.invisible) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = "Invisible",
                            tint = usernameColor(tier, isRoomLeader = isLeader, userId = participant.userId),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                val stuckLabel = stringResource(R.string.room_participant_offline_stuck_badge)
                val statusLabel = when {
                    isStuckOffline -> stuckLabel
                    participant.invisible && participant.micActive -> "Invisible · Speaking Live (Admin Priority)"
                    participant.invisible -> "Invisible in Room"
                    isMuted -> "Muted"
                    participant.camActive && participant.micActive -> "Live Video & Voice"
                    participant.camActive -> "Live Video"
                    participant.micActive -> "On microphone"
                    participant.handRaised -> "Hand raised"
                    else -> null
                }
                val showRolePill = !participant.invisible &&
                    !tier.isStaff() &&
                    participant.roleEnum() != ParticipantRole.LISTENER
                val hasVipBadge = !tier.isStaff() &&
                    participant.userId in com.example.ui.components.LocalVipBadgeUserIds.current
                if (tier.isStaff() || hasVipBadge || showRolePill || !statusLabel.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 3.dp)
                    ) {
                        StaffTierBadge(tier = tier, userId = participant.userId)
                        if (showRolePill) {
                            RolePillBadge(role = participant.roleEnum())
                        }
                        if (!statusLabel.isNullOrBlank()) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (isStuckOffline) FontWeight.SemiBold else FontWeight.Normal,
                                color = when {
                                    isStuckOffline -> ModAmber
                                    isMuted -> LiveCoral
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                    }
                }
            }
            if (showApprove) {
                Spacer(modifier = Modifier.width(6.dp))
                Button(
                    onClick = onApprove,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.WavingHand, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Invite", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
fun UserModerationActionSheet(
    room: ChatRoom,
    currentUserId: String,
    staffCapabilities: StaffCapabilities,
    targetUserId: String,
    targetName: String,
    targetTier: StaffTier,
    targetParticipant: RoomParticipant?,
    selectedMessage: ChatMessage?,
    onMuteToggle: (Boolean) -> Unit,
    onChangeRole: (ParticipantRole) -> Unit,
    onBounce: () -> Unit,
    onKick: () -> Unit,
    onBan: () -> Unit,
    onSuspend: () -> Unit,
    onRequestSupportSuspension: () -> Unit = {},
    onSendAlert: () -> Unit,
    openReportCount: Int = 0,
    onViewReport: (() -> Unit)? = null,
    onSendWarning: (() -> Unit)? = null,
    onSetStaffTier: (StaffTier) -> Unit,
    onEditUserAdmin: () -> Unit,
    onSendToRoom: (() -> Unit)? = null,
    onRedactMessage: () -> Unit,
    onReport: () -> Unit,
    isTargetBlocked: Boolean = false,
    onBlockUser: () -> Unit,
    onUnblockUser: (() -> Unit)? = null,
    onForceReleaseMic: (() -> Unit)? = null,
    isTargetStuck: Boolean = false,
    onClearStuckSession: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val isSelf = targetUserId == currentUserId
    val isMod = room.hasModPrivileges(currentUserId, staffCapabilities.tier)
    val canBan = room.canBanInRoom(currentUserId, staffCapabilities.tier)
    val canManageCoAdmins = room.canManageCoAdmins(currentUserId, staffCapabilities.tier)
    val targetIsHost = targetUserId == room.hostId
    val targetIsMuted = room.mutedUserIds.contains(targetUserId) || (targetParticipant?.mutedByMod == true)
    val targetIsCoAdmin = room.isCoAdmin(targetUserId)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = targetName,
                style = MaterialTheme.typography.headlineSmall,
                color = usernameColor(targetTier, isRoomLeader = targetIsHost || targetIsCoAdmin, userId = targetUserId),
                modifier = Modifier.openReportUsernameBorder(targetUserId)
            )
            StaffTierBadge(tier = targetTier)
        }
        Text(
            text = when {
                targetTier == StaffTier.ADMIN -> "App Owner Administrator"
                targetTier == StaffTier.SUPPORT -> "Support Staff"
                targetIsHost -> "Room Administrator"
                targetIsCoAdmin -> "Room Co-Admin"
                else -> "Room Member"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))

        if (staffCapabilities.isStaff && !isSelf) {
            SheetActionRow(
                icon = Icons.Rounded.Block,
                label = if (isTargetBlocked) "Unblock User" else "Quick Block User",
                tint = if (isTargetBlocked) SafetyEmerald else LiveCoral,
                onClick = {
                    if (isTargetBlocked && onUnblockUser != null) {
                        onUnblockUser()
                    } else {
                        onBlockUser()
                    }
                    onDismiss()
                }
            )
        }

        if (selectedMessage != null && isMod && !selectedMessage.deletedByMod) {
            SheetActionRow(
                icon = Icons.Rounded.Delete,
                label = "Redact Message from Chat",
                tint = ModAmber,
                onClick = { onRedactMessage(); onDismiss() }
            )
        }

        // Mute / Bounce / Kick / Stage controls for Room Admin, Co-Admin, Support & App Admin
        // Room Admins and Co-Admins can never mute, remove, or change roles of Support Staff or App Admins.
        val canClearStuckTarget = isMod &&
            !isSelf &&
            targetParticipant != null &&
            (staffCapabilities.isAdmin || (!targetTier.isStaff() && (!targetIsHost || staffCapabilities.isStaff)))
        if (canClearStuckTarget && onClearStuckSession != null) {
            SheetActionRow(
                icon = Icons.Rounded.CleaningServices,
                label = if (isTargetStuck) {
                    "${stringResource(R.string.room_clear_stuck_single_action)} (Offline)"
                } else {
                    stringResource(R.string.room_clear_stuck_single_action)
                },
                tint = ModAmber,
                onClick = { onClearStuckSession(); onDismiss() }
            )
        }
        val canModerateTarget = isMod &&
            !isSelf &&
            targetTier != StaffTier.ADMIN &&
            (!targetTier.isStaff() || staffCapabilities.isAdmin) &&
            (!targetIsHost || staffCapabilities.isStaff)
        if (canModerateTarget) {
            if (onForceReleaseMic != null) {
                SheetActionRow(
                    icon = Icons.Rounded.MicOff,
                    label = if (targetParticipant?.micActive == true) {
                        "Force-Release Mic & Reset Audio Focus"
                    } else {
                        "Reset User Mic Focus"
                    },
                    tint = LiveCoral,
                    onClick = { onForceReleaseMic(); onDismiss() }
                )
            }
            SheetActionRow(
                icon = if (targetIsMuted) Icons.AutoMirrored.Rounded.VolumeUp else Icons.Rounded.MicOff,
                label = if (targetIsMuted) "Unmute User" else "Mute User (Voice & Chat)",
                tint = ModAmber,
                onClick = { onMuteToggle(!targetIsMuted); onDismiss() }
            )

            if (targetParticipant != null && !targetIsHost) {
                val moveLabel = if (targetParticipant.onStage()) "Move to Audience" else "Invite to Voice Stage"
                val nextRole = if (targetParticipant.onStage()) ParticipantRole.LISTENER else ParticipantRole.SPEAKER
                SheetActionRow(
                    icon = Icons.Rounded.RecordVoiceOver,
                    label = moveLabel,
                    tint = VoiceCyan,
                    onClick = { onChangeRole(nextRole); onDismiss() }
                )
            }

            if (canManageCoAdmins && !targetIsHost && !targetTier.isStaff()) {
                SheetActionRow(
                    icon = Icons.Rounded.VerifiedUser,
                    label = if (targetIsCoAdmin) "Remove Room Co-Admin" else "Add as Room Co-Admin",
                    tint = SafetyEmerald,
                    onClick = {
                        onChangeRole(if (targetIsCoAdmin) ParticipantRole.SPEAKER else ParticipantRole.MODERATOR)
                        onDismiss()
                    }
                )
            }

            SheetActionRow(
                icon = Icons.Rounded.Eject,
                label = "Bounce from Room (24h Lockout)",
                tint = ModAmber,
                onClick = { onBounce(); onDismiss() }
            )

            if (!targetIsHost || staffCapabilities.isAdmin) {
                SheetActionRow(
                    icon = Icons.Rounded.PersonRemove,
                    label = "Kick from Room",
                    tint = LiveCoral,
                    onClick = { onKick(); onDismiss() }
                )
            }

            if (canBan && (!targetIsHost || staffCapabilities.isAdmin)) {
                SheetActionRow(
                    icon = Icons.Rounded.Gavel,
                    label = "Ban Permanently from Room",
                    tint = LiveCoral,
                    onClick = { onBan(); onDismiss() }
                )
            }
        }

        // Staff-only actions: Send Warning, View Report, Suspend (Admin) / Request Suspension (Support) & Send Direct Alert
        if (staffCapabilities.isStaff && !isSelf) {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Text(
                text = if (staffCapabilities.isAdmin) "Administrator Controls" else "Support Staff Controls",
                style = MaterialTheme.typography.labelLarge,
                color = usernameColor(staffCapabilities.tier)
            )

            if (onSendWarning != null) {
                SheetActionRow(
                    icon = Icons.Rounded.Warning,
                    label = "Send Warning to $targetName",
                    tint = ModAmber,
                    onClick = { onDismiss(); onSendWarning() }
                )
            }

            if (onViewReport != null) {
                SheetActionRow(
                    icon = Icons.Rounded.Flag,
                    label = if (openReportCount > 0) "View Report ($openReportCount Open)" else "View Report",
                    tint = if (openReportCount > 0) LiveCoral else ModAmber,
                    onClick = { onDismiss(); onViewReport() }
                )
            }

            if (staffCapabilities.isAdmin) {
                SheetActionRow(
                    icon = Icons.Rounded.NotificationsActive,
                    label = "Send Live Alert to $targetName",
                    tint = VoiceCyan,
                    onClick = { onDismiss(); onSendAlert() }
                )
            }

            if (targetTier != StaffTier.ADMIN) {
                if (staffCapabilities.isAdmin) {
                    SheetActionRow(
                        icon = Icons.Rounded.Timer,
                        label = "Suspend for X Time",
                        tint = ModAmber,
                        onClick = { onDismiss(); onSuspend() }
                    )
                } else if (staffCapabilities.isSupport) {
                    SheetActionRow(
                        icon = Icons.Rounded.Gavel,
                        label = "Request Suspension (Admin Review)",
                        tint = LiveCoral,
                        onClick = { onDismiss(); onRequestSupportSuspension() }
                    )
                }
            }

            if (staffCapabilities.isAdmin) {
                val isCurrentlyAdmin = targetTier == StaffTier.ADMIN
                val isCurrentlySupport = targetTier == StaffTier.SUPPORT
                SheetActionRow(
                    icon = Icons.Rounded.AdminPanelSettings,
                    label = if (isCurrentlyAdmin) "Remove App Admin Role" else "Make App Admin",
                    tint = usernameColor(StaffTier.ADMIN),
                    onClick = {
                        onSetStaffTier(if (isCurrentlyAdmin) StaffTier.USER else StaffTier.ADMIN)
                        onDismiss()
                    }
                )
                SheetActionRow(
                    icon = Icons.Rounded.SupportAgent,
                    label = if (isCurrentlySupport) "Remove Support Staff Role" else "Make Support Staff",
                    tint = usernameColor(StaffTier.SUPPORT),
                    onClick = {
                        onSetStaffTier(if (isCurrentlySupport) StaffTier.USER else StaffTier.SUPPORT)
                        onDismiss()
                    }
                )
                SheetActionRow(
                    icon = Icons.Rounded.Edit,
                    label = "Change User's Name & Restrictions",
                    tint = usernameColor(StaffTier.ADMIN),
                    onClick = { onDismiss(); onEditUserAdmin() }
                )
                if (onSendToRoom != null) {
                    SheetActionRow(
                        icon = Icons.Rounded.SwapHoriz,
                        label = "Send User to Different Room",
                        tint = VoiceCyan,
                        onClick = { onDismiss(); onSendToRoom() }
                    )
                }
            }
        }

        if (!isSelf) {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            SheetActionRow(
                icon = Icons.Rounded.Flag,
                label = "Report Safety Violation",
                tint = ModAmber,
                onClick = { onDismiss(); onReport() }
            )
            SheetActionRow(
                icon = Icons.Rounded.Block,
                label = if (isTargetBlocked) "Unblock User" else "Block User (Hide Their Messages)",
                tint = if (isTargetBlocked) SafetyEmerald else LiveCoral,
                onClick = {
                    if (isTargetBlocked && onUnblockUser != null) {
                        onUnblockUser()
                    } else {
                        onBlockUser()
                    }
                    onDismiss()
                }
            )
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = tint.copy(alpha = 0.13f),
                modifier = Modifier.size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = tint,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ReportSafetyDialog(
    targetName: String,
    onDismiss: () -> Unit,
    onSubmit: (ReportCategory, String) -> Unit
) {
    var category by remember { mutableStateOf(ReportCategory.HARASSMENT) }
    var details by remember { mutableStateOf("") }

    VoxCompactDialog(
        onDismissRequest = onDismiss,
        maxWidth = 312.dp,
        widthFraction = 0.84f,
        accentBorderColor = LiveCoral
    ) {
        VoxCompactDialogHeader(
            title = "Report $targetName",
            subtitle = "Pick a reason & add context",
            icon = Icons.Rounded.Security,
            accentColor = LiveCoral,
            onDismiss = onDismiss
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            com.example.ui.components.ReportCategoryCompactGrid(
                selectedCategory = category,
                onSelectCategory = { category = it },
                testTagPrefix = "report_safety_category"
            )
            OutlinedTextField(
                value = details,
                onValueChange = { details = it.take(400) },
                label = { Text("What happened?", style = MaterialTheme.typography.labelSmall) },
                placeholder = { Text("Brief incident details…", style = MaterialTheme.typography.bodySmall) },
                textStyle = MaterialTheme.typography.bodySmall,
                minLines = 1,
                maxLines = 3,
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("report_details_input")
            )
        }

        VoxCompactDialogFooter(
            dismissLabel = "Cancel",
            onDismiss = onDismiss,
            confirmLabel = "Submit",
            confirmEnabled = details.trim().isNotEmpty(),
            confirmContainerColor = LiveCoral,
            confirmContentColor = Color.White,
            confirmTestTag = "submit_report_button",
            onConfirm = {
                if (details.trim().isNotEmpty()) {
                    onSubmit(category, details.trim())
                }
            }
        )
    }
}

@Composable
fun SendUserToRoomDialog(
    targetName: String,
    availableRooms: List<ChatRoom>,
    currentRoomId: String = "",
    onSendToRoom: (targetRoom: ChatRoom, reason: String) -> Unit,
    onDismiss: () -> Unit
) {
    val destinationRooms = remember(availableRooms, currentRoomId) {
        availableRooms.filter { it.id != currentRoomId && it.statusEnum() == RoomStatus.LIVE }
    }
    var selectedRoom by remember(destinationRooms) { mutableStateOf(destinationRooms.firstOrNull()) }
    var reason by remember { mutableStateOf("") }

    VoxCompactDialog(
        onDismissRequest = onDismiss,
        maxWidth = 354.dp,
        accentBorderColor = VoiceCyan
    ) {
        VoxCompactDialogHeader(
            title = "Move $targetName",
            subtitle = "Send to another live room",
            icon = Icons.Rounded.SwapHoriz,
            accentColor = VoiceCyan,
            onDismiss = onDismiss
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            if (destinationRooms.isEmpty()) {
                Text(
                    text = "No other live rooms are currently available to move $targetName into.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 200.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    destinationRooms.forEach { candidate ->
                        val isSelected = selectedRoom?.id == candidate.id
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.25.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedRoom = candidate }
                                .testTag("select_transfer_room_${candidate.id}")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                                Text(
                                    text = candidate.displayTitle(),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Host: ${candidate.hostName} · ${candidate.participantCount} online",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(160) },
                    label = { Text("Reason (optional)", style = MaterialTheme.typography.labelMedium) },
                    placeholder = { Text("e.g., Moving to music lounge", style = MaterialTheme.typography.bodySmall) },
                    textStyle = MaterialTheme.typography.bodySmall,
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transfer_room_reason_input")
                )
            }
        }

        VoxCompactDialogFooter(
            dismissLabel = "Cancel",
            onDismiss = onDismiss,
            confirmLabel = "Send to Room",
            confirmEnabled = selectedRoom != null,
            confirmTestTag = "confirm_send_user_to_room_button",
            onConfirm = {
                val dest = selectedRoom ?: return@VoxCompactDialogFooter
                onSendToRoom(dest, reason.trim())
                onDismiss()
            }
        )
    }
}

