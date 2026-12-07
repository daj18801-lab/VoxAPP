package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
 * Compact Admin & Support Staff modal to grant Unlimited PTT / Voice / Video time
 * OR a VOX Pro Trial for 1 Day, 3 Days, 1 Week, 1 Month, or Forever.
 */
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
                    it.effectiveDisplayName().lowercase().contains(q) ||
                    it.displayName.lowercase().contains(q) ||
                    it.handle.lowercase().contains(q)
            }
            .sortedBy { it.effectiveDisplayName().lowercase() }
    }
    val userListState = rememberLazyListState()

    val hasTarget = selectedUserId.isNotBlank()
    val hasValidScope = mode == QuickPassGrantMode.VOX_PRO_TRIAL || (grantPtt || grantVoice || grantVideo)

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
                .heightIn(max = 560.dp)
                .testTag("grant_unlimited_pass_dialog")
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
                        color = VoiceCyan.copy(alpha = 0.14f),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AllInclusive,
                                contentDescription = "Grant unlimited pass",
                                tint = VoiceCyan,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    Text(
                        text = if (preselectedUserId != null) "User Quick Actions & Pass" else "Grant Unlimited Time",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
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

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                // Body: uninterrupted scrollable user picker first, then compact pass options once selected
                if (!hasTarget) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Select Member",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${filteredUsers.size} users · scroll",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search member name or @handle...", fontSize = 13.sp) },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = "Search member",
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("unlimited_pass_user_search")
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .heightIn(min = 180.dp, max = 280.dp)
                        ) {
                            if (filteredUsers.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "No matching members found.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                LazyColumn(
                                    state = userListState,
                                    contentPadding = PaddingValues(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("unlimited_pass_user_scrollable_list")
                                ) {
                                    items(
                                        items = filteredUsers,
                                        key = { it.userId.ifBlank { it.id } }
                                    ) { entry ->
                                        val liveName = entry.effectiveDisplayName()
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    selectedUserId = entry.userId
                                                    selectedUserName = liveName
                                                }
                                                .testTag("unlimited_pass_user_${entry.userId}"),
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLow
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = liveName,
                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (entry.handle.isNotBlank()) {
                                                        Text(
                                                            text = "@${entry.handle}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                        Text(
                            text = "Tap a member above to choose pass type & duration.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        // Target Member Row
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = VoiceCyan.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, VoiceCyan.copy(alpha = 0.30f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        text = selectedUserName.ifBlank { selectedUserId.take(14) },
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!limitContextLabel.isNullOrBlank()) {
                                        Text(
                                            text = limitContextLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (onOpenUserProfile != null) {
                                    Surface(
                                        onClick = {
                                            val uid = selectedUserId
                                            onDismiss()
                                            onOpenUserProfile(uid)
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, VoiceCyan.copy(alpha = 0.55f)),
                                        modifier = Modifier
                                            .heightIn(min = 36.dp)
                                            .testTag("limit_log_view_profile_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Person,
                                                contentDescription = "View User Profile",
                                                tint = VoiceCyan,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "Profile",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                                if (preselectedUserId == null) {
                                    TextButton(
                                        onClick = {
                                            selectedUserId = ""
                                            selectedUserName = ""
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text("Change", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }

                    // Compact Segmented Pass Mode Selector
                    Surface(
                        shape = RoundedCornerShape(11.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            QuickPassGrantMode.entries.forEach { option ->
                                val picked = mode == option
                                val activeColor = if (option == QuickPassGrantMode.UNLIMITED_MEDIA) SafetyEmerald else ModAmber
                                Surface(
                                    onClick = { mode = option },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (picked) activeColor.copy(alpha = 0.18f) else Color.Transparent,
                                    border = if (picked) BorderStroke(1.dp, activeColor.copy(alpha = 0.65f)) else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 36.dp)
                                        .testTag("grant_pass_mode_${option.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = if (option == QuickPassGrantMode.UNLIMITED_MEDIA) {
                                                Icons.Rounded.AllInclusive
                                            } else {
                                                Icons.Rounded.Stars
                                            },
                                            contentDescription = null,
                                            tint = if (picked) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = option.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (picked) FontWeight.ExtraBold else FontWeight.SemiBold
                                            ),
                                            color = if (picked) activeColor else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Scope Toggles or Pro Summary
                    if (mode == QuickPassGrantMode.UNLIMITED_MEDIA) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CompactPassScopeChip(
                                label = "PTT",
                                icon = Icons.Rounded.Radio,
                                selected = grantPtt,
                                onClick = { grantPtt = !grantPtt },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("grant_scope_ptt")
                            )
                            CompactPassScopeChip(
                                label = "Voice",
                                icon = Icons.Rounded.PhoneInTalk,
                                selected = grantVoice,
                                onClick = { grantVoice = !grantVoice },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("grant_scope_voice")
                            )
                            CompactPassScopeChip(
                                label = "Video",
                                icon = Icons.Rounded.Videocam,
                                selected = grantVideo,
                                onClick = { grantVideo = !grantVideo },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("grant_scope_video")
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ModAmber.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.30f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Full VOX Pro: Unlimited PTT Live, 600m voice, 120m video, unlimited stories & custom themes.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }

                    // Compact Duration Strip
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Duration",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            UnlimitedPassDuration.entries.forEach { dur ->
                                val picked = selectedDuration == dur
                                Surface(
                                    onClick = { selectedDuration = dur },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (picked) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (picked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 34.dp)
                                        .testTag("grant_duration_${dur.name.lowercase()}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = dur.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (picked) FontWeight.ExtraBold else FontWeight.Medium
                                            ),
                                            color = if (picked) Color.White else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Compact Optional Note
                    OutlinedTextField(
                        value = reasonInput,
                        onValueChange = { reasonInput = it.take(300) },
                        label = { Text("Staff Log Note (optional)", fontSize = 12.sp) },
                        placeholder = { Text("e.g., Early tester reward", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("grant_unlimited_pass_reason")
                    )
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
                        shape = RoundedCornerShape(11.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 42.dp)
                            .testTag("confirm_grant_unlimited_pass_button")
                    ) {
                        Text(
                            text = if (mode == QuickPassGrantMode.UNLIMITED_MEDIA) {
                                "Grant Pass (${selectedDuration.shortLabel})"
                            } else {
                                "Grant Trial (${selectedDuration.shortLabel})"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactPassScopeChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) VoiceCyan.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (selected) VoiceCyan else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.heightIn(min = 36.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (selected) Icons.Rounded.Check else icon,
                contentDescription = label,
                tint = if (selected) VoiceCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) VoiceCyan else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
