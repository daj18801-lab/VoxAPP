package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DirectThread
import com.example.data.DirectoryEntry
import com.example.data.StaffTier
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoiceCyan

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupDmAdminControlsSheet(
    thread: DirectThread,
    currentUserId: String,
    isGroupAdminOrAppAdmin: Boolean,
    isAppStaff: Boolean = false,
    isAppAdmin: Boolean = false,
    directoryByUid: Map<String, DirectoryEntry> = emptyMap(),
    canManageWorkOrders: Boolean = false,
    onDismiss: () -> Unit,
    onToggleMute: (userId: String, displayName: String, mute: Boolean) -> Unit,
    onBounce24h: (userId: String, displayName: String) -> Unit,
    onRemoveBounce: (userId: String, displayName: String) -> Unit,
    onBanUser: (userId: String, displayName: String) -> Unit,
    onUnbanUser: (userId: String, displayName: String) -> Unit,
    onEditGroupName: (newName: String) -> Unit = {},
    onRemoveMember: (userId: String, displayName: String) -> Unit = { _, _ -> },
    onSetGroupDisabled: (disabled: Boolean, reason: String) -> Unit = { _, _ -> },
    onToggleSupportStaff: (userId: String, displayName: String, promote: Boolean) -> Unit = { _, _, _ -> },
    onToggleSupervisor: (userId: String, displayName: String, makeSupervisor: Boolean) -> Unit = { _, _, _ -> },
    onSendWorkOrderClick: (userId: String, displayName: String) -> Unit = { _, _ -> },
    onTogglePttAllowed: (userId: String, displayName: String, allowed: Boolean) -> Unit = { _, _, _ -> },
    onToggleAnonymousModeDisabled: (disabled: Boolean) -> Unit = {},
    canToggleBroadcastOnly: Boolean = false,
    onToggleBroadcastOnly: (enabled: Boolean) -> Unit = {},
    isGroupCreatorOrOwner: Boolean = false,
    onToggleGroupAlwaysPtt: (enabled: Boolean) -> Unit = {},
    onOpenSendGroupAlert: () -> Unit = {}
) {
    val nowMs = rememberPresenceClockMillis()
    val adminUid = thread.effectiveGroupAdminId()
    val actorTier = when {
        isAppAdmin -> StaffTier.ADMIN
        isAppStaff -> StaffTier.SUPPORT
        else -> StaffTier.USER
    }
    val requiresPttSelection = thread.requiresAdminPttSelection()
    val canFullModerate = isGroupAdminOrAppAdmin || isAppStaff
    var pendingRemoveTarget by remember(thread.id) { mutableStateOf<Pair<String, String>?>(null) }
    var groupNameDraft by remember(thread.id, thread.groupName) { mutableStateOf(thread.groupName) }
    var disableReasonDraft by remember(thread.id, thread.groupDisabledReason) {
        mutableStateOf(thread.groupDisabledReason)
    }
    val manageableMembers = thread.participantIds.filter { memberUid ->
        val memberTier = StaffTier.fromRaw(directoryByUid[memberUid]?.staffTier)
        if (memberUid == currentUserId) {
            false
        } else if (memberTier == com.example.data.StaffTier.ADMIN) {
            false
        } else if (memberTier == com.example.data.StaffTier.SUPPORT && !isAppAdmin) {
            false
        } else if (isAppStaff) {
            // App Admin & Support Staff can moderate regular members in the Group DM
            true
        } else if (memberUid == adminUid) {
            false
        } else if (!isGroupAdminOrAppAdmin && thread.isGroupSupport(memberUid)) {
            // Group DM Support Staff can only moderate regular members, not other Support Staff
            false
        } else {
            true
        }
    }
    val activeBounces = thread.activeGroupBounces(nowMs)

    val vox = com.example.ui.theme.VoxTheme.colors
    val popup = com.example.ui.theme.VoxTheme.popupStyle
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = popup.sheetShape,
        containerColor = popup.surfaceColor(vox),
        modifier = Modifier.testTag("group_dm_admin_sheet")
    ) {
        VoxLayoutTopAccentStrip()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (canFullModerate) Icons.Rounded.AdminPanelSettings else Icons.Rounded.SupportAgent,
                    contentDescription = if (isAppStaff) "VOX Staff Group Controls" else if (isGroupAdminOrAppAdmin) "Group DM Administrator" else "Group DM Support Staff",
                    tint = if (isAppStaff) LiveCoral else if (isGroupAdminOrAppAdmin) VoiceCyan else SafetyEmerald,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            isAppStaff -> "VOX Staff Group Controls"
                            isGroupAdminOrAppAdmin -> "Group DM Admin Controls"
                            else -> "Group DM Support Controls"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when {
                            isAppStaff -> "Edit name, mute, remove, ban, or disable this Group DM."
                            isGroupAdminOrAppAdmin -> "Mute, remove, bounce (24h), ban, appoint Support, or manage PTT speakers."
                            else -> "Support Staff can mute or bounce (24h) regular members."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (canFullModerate) {
                // Urgent Group Alert — Sends high-priority phone notification to every member
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LiveCoral.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.42f)),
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
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = "Urgent Group Alert",
                                tint = LiveCoral,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Urgent Group Alert (All Phones)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = LiveCoral
                            )
                        }
                        Text(
                            text = "Pushes a high-priority phone notification with sound & vibration to everyone in this Group DM.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = {
                                onDismiss()
                                onOpenSendGroupAlert()
                            },
                            shape = RoundedCornerShape(9.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LiveCoral,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 34.dp)
                                .testTag("group_dm_admin_send_alert_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                "Send Urgent Alert",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }

                // Disable Anonymous Mode ("Hide Name") Toggle Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (thread.anonymousModeDisabled) ModAmber.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (thread.anonymousModeDisabled) ModAmber else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (thread.anonymousModeDisabled) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = "Anonymous Mode setting",
                            tint = if (thread.anonymousModeDisabled) ModAmber else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Disable Anonymous Mode",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (thread.anonymousModeDisabled) {
                                    "ON — Members cannot hide their name or send anonymous messages."
                                } else {
                                    "OFF — Members can toggle Hide Name to send anonymous messages."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = thread.anonymousModeDisabled,
                            onCheckedChange = { disableAnon ->
                                onToggleAnonymousModeDisabled(disableAnon)
                            },
                            modifier = Modifier.testTag("group_dm_disable_anonymous_switch")
                        )
                    }
                }

                // VIP Pro Broadcast-Only (Announcement Mode) Toggle Card
                if (canToggleBroadcastOnly) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (thread.isBroadcastOnly) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            1.dp,
                            if (thread.isBroadcastOnly) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = stringResource(R.string.broadcast_only_setting_title),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.broadcast_only_setting_title),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.broadcast_only_setting_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = thread.isBroadcastOnly,
                                onCheckedChange = { enabled ->
                                    onToggleBroadcastOnly(enabled)
                                },
                                modifier = Modifier.testTag("group_dm_broadcast_only_switch")
                            )
                        }
                    }
                }

                // Group Creator / Owner Always PTT Toggle Card (hidden for non-creator members)
                if (isGroupCreatorOrOwner) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (thread.groupAlwaysPttEnabled) {
                            SafetyEmerald.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            1.dp,
                            if (thread.groupAlwaysPttEnabled) {
                                SafetyEmerald
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AllInclusive,
                                contentDescription = stringResource(R.string.group_always_ptt_creator_title),
                                tint = if (thread.groupAlwaysPttEnabled) SafetyEmerald else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.group_always_ptt_creator_title),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (thread.groupAlwaysPttEnabled) {
                                        stringResource(R.string.group_always_ptt_creator_on_subtitle)
                                    } else {
                                        stringResource(R.string.group_always_ptt_creator_off_subtitle)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = thread.groupAlwaysPttEnabled,
                                onCheckedChange = { enabled ->
                                    onToggleGroupAlwaysPtt(enabled)
                                },
                                modifier = Modifier.testTag("group_dm_creator_always_ptt_switch")
                            )
                        }
                    }
                }
            }

            if (isAppStaff) {
                // Edit Group Name Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, VoiceCyan.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Edit Group DM Name",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = VoiceCyan
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = groupNameDraft,
                                onValueChange = { groupNameDraft = it.take(60) },
                                placeholder = { Text("Group DM name…") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("staff_edit_group_name_input")
                            )
                            Button(
                                onClick = {
                                    val clean = groupNameDraft.trim()
                                    if (clean.isNotEmpty()) {
                                        onEditGroupName(clean)
                                    }
                                },
                                enabled = groupNameDraft.trim().isNotEmpty() && groupNameDraft.trim() != thread.groupName,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("staff_save_group_name_button")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Save")
                            }
                        }
                    }
                }

                // Disable / Re-enable Group DM Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (thread.groupDisabled) LiveCoral.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, if (thread.groupDisabled) LiveCoral else LiveCoral.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (thread.groupDisabled) "Group DM Currently DISABLED" else "Disable Group DM (Violations)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = LiveCoral
                        )
                        Text(
                            text = if (thread.groupDisabled) {
                                "Members cannot send messages or PTT. Disabled by ${thread.groupDisabledByName.ifBlank { "VOX Staff" }}."
                            } else {
                                "Disabling locks messaging and PTT for all members in this Group DM if policy violations occurred."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!thread.groupDisabled) {
                            OutlinedTextField(
                                value = disableReasonDraft,
                                onValueChange = { disableReasonDraft = it.take(240) },
                                label = { Text("Violation Reason") },
                                placeholder = { Text("e.g., Harassment, spam, or policy violation…") },
                                maxLines = 2,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("staff_disable_group_reason_input")
                            )
                        }
                        Button(
                            onClick = {
                                onSetGroupDisabled(!thread.groupDisabled, disableReasonDraft.trim())
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (thread.groupDisabled) SafetyEmerald else LiveCoral,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("staff_toggle_group_disabled_button")
                        ) {
                            Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (thread.groupDisabled) "Re-enable Group DM" else "Disable Group DM",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (isGroupAdminOrAppAdmin && requiresPttSelection) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("group_dm_ptt_control_banner"),
                    shape = RoundedCornerShape(14.dp),
                    color = VoiceCyan.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, VoiceCyan.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = "PTT Speaker Selection Active",
                            tint = VoiceCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PTT Speaker Control Active (${thread.participantIds.size} members)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = VoiceCyan
                            )
                            Text(
                                text = "Groups with more than 15 users restrict Push-to-Talk to the Group Admin and selected speakers (${thread.pttAllowedUserIds.size} selected).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            Text(
                text = "Group Members (${manageableMembers.size})",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )

            if (manageableMembers.isEmpty()) {
                Text(
                    text = "No other members to moderate in this group DM.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                manageableMembers.forEach { memberUid ->
                    val fallbackName = directoryByUid[memberUid]?.effectiveDisplayName()?.takeIf { it.isNotBlank() }
                        ?: thread.participantNamesById[memberUid]?.takeIf { it.isNotBlank() }
                        ?: "Member"
                    val name = resolveLiveDisplayName(memberUid, fallbackName)
                    val isMuted = thread.isMutedInGroup(memberUid)
                    val isBounced = thread.isBouncedInGroup(memberUid, nowMs)
                    val isBanned = thread.isBannedInGroup(memberUid)
                    val isSupport = thread.isGroupSupport(memberUid)
                    val isSupervisor = thread.isGroupSupervisor(memberUid)
                    val isDnd = directoryByUid[memberUid]?.doNotDisturb == true
                    val isPttSpeaker = thread.pttAllowedUserIds.contains(memberUid)
                    val memberStaffTier = com.example.data.StaffTier.fromRaw(directoryByUid[memberUid]?.staffTier)

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isSupervisor) {
                                    GroupModStatusPill("SUPERVISOR", ModAmber)
                                }
                                if (isDnd) {
                                    GroupModStatusPill("DND", LiveCoral)
                                }
                                if (requiresPttSelection && isPttSpeaker) {
                                    GroupModStatusPill("PTT", VoiceCyan)
                                }
                                if (isBanned) {
                                    GroupModStatusPill("BANNED", LiveCoral)
                                } else if (isBounced) {
                                    GroupModStatusPill("BOUNCED", ModAmber)
                                }
                                if (isMuted) {
                                    GroupModStatusPill("MUTED", VoiceCyan)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onToggleMute(memberUid, name, !isMuted) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("group_dm_mute_$memberUid"),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isMuted) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                        contentDescription = if (isMuted) "Unmute" else "Mute",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isMuted) "Unmute" else "Mute", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }

                                OutlinedButton(
                                    onClick = {
                                        if (isBounced) onRemoveBounce(memberUid, name)
                                        else onBounce24h(memberUid, name)
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("group_dm_bounce_$memberUid"),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.TimerOff,
                                        contentDescription = "Bounce 24h",
                                        tint = ModAmber,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isBounced) "Unbounce" else "Bounce", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }

                                if (canFullModerate) {
                                    OutlinedButton(
                                        onClick = {
                                            if (isBanned) onUnbanUser(memberUid, name)
                                            else onBanUser(memberUid, name)
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("group_dm_ban_$memberUid"),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Block,
                                            contentDescription = if (isBanned) "Unban" else "Ban",
                                            tint = if (isBanned) SafetyEmerald else LiveCoral,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isBanned) "Unban" else "Ban", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }

                            val canRemoveThisMember = (thread.companyOwnerId.isBlank() || memberUid != thread.companyOwnerId) &&
                                thread.canRemoveMember(
                                    actorUid = currentUserId,
                                    targetUid = memberUid,
                                    actorTier = actorTier,
                                    targetTier = memberStaffTier
                                )
                            if (canRemoveThisMember) {
                                OutlinedButton(
                                    onClick = { pendingRemoveTarget = memberUid to name },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.6f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = LiveCoral),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("group_dm_remove_$memberUid"),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PersonRemove,
                                        contentDescription = "Remove $name from DM",
                                        tint = LiveCoral,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Remove from DM", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            if (isGroupAdminOrAppAdmin && (!memberStaffTier.isStaff() || requiresPttSelection)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (!memberStaffTier.isStaff()) {
                                    OutlinedButton(
                                        onClick = { onToggleSupportStaff(memberUid, name, !isSupport) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSupport) SafetyEmerald else MaterialTheme.colorScheme.outline
                                        ),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = if (isSupport) SafetyEmerald.copy(alpha = 0.14f) else Color.Transparent,
                                            contentColor = if (isSupport) SafetyEmerald else MaterialTheme.colorScheme.onSurface
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("group_dm_support_$memberUid"),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SupportAgent,
                                            contentDescription = if (isSupport) "Remove Support Staff" else "Make Support Staff",
                                            tint = SafetyEmerald,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (isSupport) "Remove Support" else "Make Support",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    }

                                    if (requiresPttSelection) {
                                        OutlinedButton(
                                            onClick = { onTogglePttAllowed(memberUid, name, !isPttSpeaker) },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isPttSpeaker) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                            ),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = if (isPttSpeaker) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent,
                                                contentColor = if (isPttSpeaker) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("group_dm_ptt_$memberUid"),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.RecordVoiceOver,
                                                contentDescription = if (isPttSpeaker) "Revoke PTT Speaker" else "Allow PTT Speaker",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = if (isPttSpeaker) "PTT Allowed" else "Allow PTT",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            if (isGroupAdminOrAppAdmin || canManageWorkOrders) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isGroupAdminOrAppAdmin && !memberStaffTier.isStaff()) {
                                        OutlinedButton(
                                            onClick = { onToggleSupervisor(memberUid, name, !isSupervisor) },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isSupervisor) ModAmber else MaterialTheme.colorScheme.outline
                                            ),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = if (isSupervisor) ModAmber.copy(alpha = 0.14f) else Color.Transparent,
                                                contentColor = if (isSupervisor) ModAmber else MaterialTheme.colorScheme.onSurface
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("group_dm_supervisor_$memberUid"),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Badge,
                                                contentDescription = if (isSupervisor) "Remove Supervisor" else "Appoint Supervisor",
                                                tint = ModAmber,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = if (isSupervisor) "Remove Supervisor" else "Make Supervisor",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    if (canManageWorkOrders) {
                                        OutlinedButton(
                                            onClick = { onSendWorkOrderClick(memberUid, name) },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                                contentColor = MaterialTheme.colorScheme.primary
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("group_dm_work_order_$memberUid"),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Assignment,
                                                contentDescription = "Send Work Order or Note to $name",
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "Work Order",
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
            }

            if (activeBounces.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = "Active Bounce List (${activeBounces.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = ModAmber
                )
                activeBounces.forEach { (bUid, _) ->
                    val name = thread.bouncedGroupDisplayName(bUid)
                    val remaining = thread.remainingGroupBounceLabel(bUid, nowMs)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = ModAmber.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(name, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "Bounced · $remaining",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = { onRemoveBounce(bUid, name) },
                                modifier = Modifier.testTag("remove_group_bounce_$bUid")
                            ) {
                                Text("Remove Bounce")
                            }
                        }
                    }
                }
            }

            if (canFullModerate && thread.bannedUserIds.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = "Banned From Group DM (${thread.bannedUserIds.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = LiveCoral
                )
                thread.bannedUserIds.forEach { bannedUid ->
                    val name = thread.bannedGroupDisplayName(bannedUid)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = LiveCoral.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = name,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { onUnbanUser(bannedUid, name) },
                                modifier = Modifier.testTag("unban_group_user_$bannedUid")
                            ) {
                                Text("Unban")
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    val confirmRemove = pendingRemoveTarget
    if (confirmRemove != null) {
        val (targetUid, targetName) = confirmRemove
        AlertDialog(
            onDismissRequest = { pendingRemoveTarget = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.PersonRemove,
                    contentDescription = "Remove user from DM",
                    tint = LiveCoral
                )
            },
            title = {
                Text(
                    text = "Remove $targetName from this DM?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "$targetName will be removed from this DM and immediately disconnected from any active Live PTT or voice session."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingRemoveTarget = null
                        onRemoveMember(targetUid, targetName)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LiveCoral,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("group_dm_sheet_confirm_remove_button")
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingRemoveTarget = null },
                    modifier = Modifier.testTag("group_dm_sheet_cancel_remove_button")
                ) {
                    Text("Cancel")
                }
            },
            modifier = Modifier.testTag("group_dm_sheet_remove_confirm_dialog")
        )
    }
}

@Composable
private fun GroupModStatusPill(
    label: String,
    color: Color
) {
    Surface(
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = label,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}
