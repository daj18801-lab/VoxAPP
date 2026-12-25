package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.media.PttChirpSoundEngine
import com.example.notifications.FriendAlertSound
import com.example.notifications.FriendCustomizationPrefs
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.VoiceCyan

/**
 * Dialog letting a user set a custom Nickname, Incoming Call Ringtone, and Message / PTT Alert Chime
 * for a specific friend so they instantly recognize who is calling or keying up.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FriendCustomizationDialog(
    friendUserId: String,
    originalName: String,
    onDismiss: () -> Unit,
    onSaved: (nickname: String) -> Unit = {}
) {
    val context = LocalContext.current
    var nicknameInput by remember(friendUserId) {
        mutableStateOf(FriendCustomizationPrefs.getNickname(context, friendUserId))
    }
    var selectedRingtone by remember(friendUserId) {
        mutableStateOf(FriendCustomizationPrefs.getCallRingtone(context, friendUserId))
    }
    var selectedAlertChime by remember(friendUserId) {
        mutableStateOf(FriendCustomizationPrefs.getAlertChime(context, friendUserId))
    }

    val hasCustomization = nicknameInput.isNotBlank() ||
        selectedRingtone != FriendAlertSound.DEFAULT ||
        selectedAlertChime != FriendAlertSound.DEFAULT

    VoxCompactDialog(
        onDismissRequest = onDismiss,
        maxWidth = 356.dp,
        accentBorderColor = MaterialTheme.colorScheme.primary
    ) {
        VoxCompactDialogHeader(
            title = "Nickname & Sounds",
            subtitle = "Original: $originalName",
            icon = Icons.Rounded.NotificationsActive,
            accentColor = MaterialTheme.colorScheme.primary,
            onDismiss = onDismiss
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 410.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            // 1. Custom Nickname
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Badge,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Custom Nickname (only visible to you)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                OutlinedTextField(
                    value = nicknameInput,
                    onValueChange = { if (it.length <= 32) nicknameInput = it },
                    placeholder = { Text("e.g., Babe, Mom, Bestie", style = MaterialTheme.typography.bodySmall) },
                    textStyle = MaterialTheme.typography.bodySmall,
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    trailingIcon = if (nicknameInput.isNotBlank()) {
                        {
                            IconButton(
                                onClick = { nicknameInput = "" },
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("friend_custom_clear_nickname")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear nickname",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("friend_custom_nickname_input")
                )
            }

            // 2. Incoming Call Ringtone
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhoneInTalk,
                        contentDescription = null,
                        tint = SafetyEmerald,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Call Ringtone (tap to preview)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    FriendAlertSound.entries.forEach { sound ->
                        val selected = selectedRingtone == sound
                        Surface(
                            onClick = {
                                selectedRingtone = sound
                                if (sound != FriendAlertSound.DEFAULT) {
                                    PttChirpSoundEngine.playFriendRingtoneBurst(sound)
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) SafetyEmerald.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                width = if (selected) 1.25.dp else 1.dp,
                                color = if (selected) SafetyEmerald else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            ),
                            modifier = Modifier
                                .heightIn(min = 30.dp)
                                .testTag("friend_ringtone_option_${sound.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (sound != FriendAlertSound.DEFAULT) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = "Preview ${sound.label}",
                                        tint = if (selected) SafetyEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Text(
                                    text = sound.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) SafetyEmerald else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                Text(
                    text = selectedRingtone.subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 3. Message & PTT Key-Up Alert Chime
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "DM & PTT Chime (tap to preview)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    FriendAlertSound.entries.forEach { sound ->
                        val selected = selectedAlertChime == sound
                        Surface(
                            onClick = {
                                selectedAlertChime = sound
                                if (sound != FriendAlertSound.DEFAULT) {
                                    PttChirpSoundEngine.playFriendAlertChime(sound)
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                width = if (selected) 1.25.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            ),
                            modifier = Modifier
                                .heightIn(min = 30.dp)
                                .testTag("friend_alert_option_${sound.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (sound != FriendAlertSound.DEFAULT) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = "Preview ${sound.label}",
                                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Text(
                                    text = sound.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                Text(
                    text = selectedAlertChime.subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        VoxCompactDialogFooter(
            leadingContent = if (hasCustomization) {
                {
                    TextButton(
                        onClick = {
                            nicknameInput = ""
                            selectedRingtone = FriendAlertSound.DEFAULT
                            selectedAlertChime = FriendAlertSound.DEFAULT
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 34.dp)
                            .testTag("friend_custom_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset", style = MaterialTheme.typography.labelMedium)
                    }
                }
            } else null,
            dismissLabel = "Cancel",
            dismissTestTag = "friend_custom_cancel_button",
            onDismiss = onDismiss,
            confirmLabel = "Save",
            confirmTestTag = "friend_custom_save_button",
            onConfirm = {
                FriendCustomizationPrefs.saveCustomization(
                    context = context,
                    friendUserId = friendUserId,
                    nickname = nicknameInput,
                    callRingtone = selectedRingtone,
                    alertChime = selectedAlertChime
                )
                onSaved(nicknameInput.trim())
                onDismiss()
            }
        )
    }
}
