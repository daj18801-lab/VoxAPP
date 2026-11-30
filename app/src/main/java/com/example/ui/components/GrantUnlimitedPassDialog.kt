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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppPerkType
import com.example.data.DirectoryEntry
import com.example.data.UnlimitedPassDuration
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoiceCyan

enum class QuickPassGrantMode(val label: String) {
    UNLIMITED_MEDIA("Unlimited Media"),
    VOX_PRO_TRIAL("VOX Pro Trial")
}

/**
 * Quick Admin & Support Staff modal to grant Unlimited PTT / Voice / Video time
 * OR a VOX Pro Trial for 1 Day, 3 Days, 1 Week, 1 Month, or Forever.
 *
 * When launched by tapping a user row in the Admin Limit Hit Log, shows a one-tap
 * "View User Profile" shortcut alongside instant pass & trial controls.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GrantUnlimitedPassDialog(
    directoryEntries: List<DirectoryEntry>,
    preselectedUserId: String? = null,
    preselectedUserName: String? = null,
    limitContextLabel: String? = null,
    onOpenUserProfile: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
    onConfirmGrant: (
        targetUserId: String,
        targetName: String,
        perkType: AppPerkType,
        detailValue: String,
        reason: String
    ) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedUserId by remember(preselectedUserId) { mutableStateOf(preselectedUserId.orEmpty()) }
    var selectedUserName by remember(preselectedUserName) { mutableStateOf(preselectedUserName.orEmpty()) }
    var mode by remember { mutableStateOf(QuickPassGrantMode.UNLIMITED_MEDIA) }
    var grantPtt by remember { mutableStateOf(true) }
    var grantVoice by remember { mutableStateOf(true) }
    var grantVideo by remember { mutableStateOf(true) }
    var selectedDuration by remember { mutableStateOf(UnlimitedPassDuration.ONE_WEEK) }
    var reasonInput by remember(limitContextLabel) {
        mutableStateOf(if (!limitContextLabel.isNullOrBlank()) "Early tester reward" else "")
    }

    val filteredUsers = remember(directoryEntries, searchQuery) {
        val q = searchQuery.trim().lowercase()
        directoryEntries
            .filter {
                q.isEmpty() ||
                    it.displayName.lowercase().contains(q) ||
                    it.handle.lowercase().contains(q)
            }
            .take(25)
    }

    val hasTarget = selectedUserId.isNotBlank()
    val hasValidScope = mode == QuickPassGrantMode.VOX_PRO_TRIAL || (grantPtt || grantVoice || grantVideo)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AllInclusive,
                    contentDescription = "Grant unlimited pass",
                    tint = VoiceCyan,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = if (preselectedUserId != null) "User Quick Actions & Pass" else "Grant Unlimited Time",
                    fontWeight = FontWeight.ExtraBold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
                    .testTag("grant_unlimited_pass_dialog"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Target user header / picker
                if (hasTarget) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = VoiceCyan.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, VoiceCyan.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = selectedUserName.ifBlank { selectedUserId.take(14) },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                                    )
                                    if (!limitContextLabel.isNullOrBlank()) {
                                        Text(
                                            text = limitContextLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (preselectedUserId == null) {
                                    TextButton(
                                        onClick = {
                                            selectedUserId = ""
                                            selectedUserName = ""
                                        }
                                    ) {
                                        Text("Change")
                                    }
                                }
                            }

                            if (onOpenUserProfile != null) {
                                OutlinedButton(
                                    onClick = {
                                        val uid = selectedUserId
                                        onDismiss()
                                        onOpenUserProfile(uid)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("limit_log_view_profile_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "View User Profile",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "1. Select Member",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search member name or @handle...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search member") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unlimited_pass_user_search")
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 150.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        filteredUsers.forEach { entry ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedUserId = entry.userId
                                        selectedUserName = entry.displayName
                                    }
                                    .testTag("unlimited_pass_user_${entry.userId}"),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = entry.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "@${entry.handle}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                // Pass type selector
                Text(
                    text = "Pass Type",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    QuickPassGrantMode.entries.forEach { option ->
                        val picked = mode == option
                        FilterChip(
                            selected = picked,
                            onClick = { mode = option },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (option == QuickPassGrantMode.UNLIMITED_MEDIA) {
                                        Icons.Rounded.AllInclusive
                                    } else {
                                        Icons.Rounded.Stars
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = option.label,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("grant_pass_mode_${option.name.lowercase()}")
                        )
                    }
                }

                if (mode == QuickPassGrantMode.UNLIMITED_MEDIA) {
                    Text(
                        text = "Unlimited Access Included",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = grantPtt,
                            onClick = { grantPtt = !grantPtt },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (grantPtt) Icons.Rounded.Check else Icons.Rounded.Radio,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("PTT Live") },
                            modifier = Modifier.testTag("grant_scope_ptt")
                        )
                        FilterChip(
                            selected = grantVoice,
                            onClick = { grantVoice = !grantVoice },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (grantVoice) Icons.Rounded.Check else Icons.Rounded.PhoneInTalk,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("Voice Calls") },
                            modifier = Modifier.testTag("grant_scope_voice")
                        )
                        FilterChip(
                            selected = grantVideo,
                            onClick = { grantVideo = !grantVideo },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (grantVideo) Icons.Rounded.Check else Icons.Rounded.Videocam,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("Video Calls") },
                            modifier = Modifier.testTag("grant_scope_video")
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ModAmber.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Unlocks full VOX Pro: Unlimited PTT Live, 600 min/mo voice calls, 120 min/mo video calls, Unlimited Stories, and custom app themes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Duration selector
                Text(
                    text = "Duration",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    UnlimitedPassDuration.entries.forEach { dur ->
                        FilterChip(
                            selected = selectedDuration == dur,
                            onClick = { selectedDuration = dur },
                            label = {
                                Text(
                                    text = dur.label,
                                    fontWeight = if (selectedDuration == dur) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier.testTag("grant_duration_${dur.name.lowercase()}")
                        )
                    }
                }

                OutlinedTextField(
                    value = reasonInput,
                    onValueChange = { reasonInput = it.take(300) },
                    label = { Text("Admin / Staff Log Note (optional)") },
                    placeholder = { Text("e.g., Early tester reward, VIP support goodwill") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("grant_unlimited_pass_reason")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val perkType = if (mode == QuickPassGrantMode.UNLIMITED_MEDIA) {
                        AppPerkType.UNLIMITED_MEDIA_PASS
                    } else {
                        AppPerkType.VOX_PRO_TRIAL
                    }
                    val detailValue = if (mode == QuickPassGrantMode.UNLIMITED_MEDIA) {
                        UnlimitedPassDuration.encodeUnlimitedMediaDetail(
                            grantPtt = grantPtt,
                            grantVoice = grantVoice,
                            grantVideo = grantVideo,
                            duration = selectedDuration
                        )
                    } else {
                        selectedDuration.toDetailToken()
                    }
                    onConfirmGrant(
                        selectedUserId,
                        selectedUserName.ifBlank { "Member" },
                        perkType,
                        detailValue,
                        reasonInput.trim()
                    )
                },
                enabled = hasTarget && hasValidScope,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (mode == QuickPassGrantMode.UNLIMITED_MEDIA) SafetyEmerald else ModAmber,
                    contentColor = Color.Black
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_grant_unlimited_pass_button")
            ) {
                Text(
                    text = if (mode == QuickPassGrantMode.UNLIMITED_MEDIA) {
                        "Grant Pass (${selectedDuration.shortLabel})"
                    } else {
                        "Grant Pro Trial (${selectedDuration.shortLabel})"
                    },
                    fontWeight = FontWeight.ExtraBold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}
