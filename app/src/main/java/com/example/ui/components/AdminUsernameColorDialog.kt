package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdminUsernameColorPalette
import com.example.data.StaffTier
import com.example.data.isValidAdminUsernameColorHex
import com.example.ui.theme.VipProNamePurpleDark
import com.example.ui.theme.VipProNamePurpleLight
import com.example.ui.theme.readableOnCurrentTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminUsernameColorDialog(
    targetUserId: String,
    targetName: String,
    targetTier: StaffTier,
    isTargetVipPro: Boolean,
    initialColorHex: String,
    onSaveColor: (colorHex: String) -> Unit,
    onDismiss: () -> Unit
) {
    val normalizedInitial = initialColorHex.trim().uppercase()
    var selectedHex by remember(targetUserId, normalizedInitial) { mutableStateOf(normalizedInitial) }
    var hexInput by remember(targetUserId, normalizedInitial) { mutableStateOf(normalizedInitial) }
    val cleanDraft = selectedHex.trim().uppercase()
    val isHexValid = isValidAdminUsernameColorHex(cleanDraft)
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val previewColor = when {
        targetTier == StaffTier.ADMIN -> usernameColor(StaffTier.ADMIN)
        targetTier == StaffTier.SUPPORT -> usernameColor(StaffTier.SUPPORT)
        cleanDraft.isNotBlank() && isHexValid -> parseHexColor(cleanDraft).readableOnCurrentTheme()
        isTargetVipPro -> if (isDark) VipProNamePurpleDark else VipProNamePurpleLight
        else -> MaterialTheme.colorScheme.onSurface
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Palette,
                contentDescription = "Set Username Color",
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Custom Username Color",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "LIVE PREVIEW",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = formatStaffPrefixedUsername(targetName.ifBlank { "Member" }, targetTier, targetUserId),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = previewColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (targetTier == StaffTier.USER && isTargetVipPro) {
                                VipInlineBadge()
                            }
                        }
                        val statusHint = when {
                            targetTier == StaffTier.ADMIN -> "App Admins always keep standard red @ styling unless disguised."
                            targetTier == StaffTier.SUPPORT -> "Support Staff always keep standard green @ styling."
                            cleanDraft.isNotBlank() -> "Admin override active ($cleanDraft)"
                            isTargetVipPro -> "Default: VIP Pro Purple + VIP badge"
                            else -> "Default: Theme text color"
                        }
                        Text(
                            text = statusHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = "Preset Colors",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AdminUsernameColorPalette.forEach { option ->
                        val swatchColor = parseHexColor(option.hex)
                        val isSelected = cleanDraft.equals(option.hex, ignoreCase = true)
                        val checkTint = if (swatchColor.luminance() > 0.55f) Color.Black else Color.White
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.5f),
                                    shape = CircleShape
                                )
                                .clickable {
                                    selectedHex = option.hex.uppercase()
                                    hexInput = option.hex.uppercase()
                                }
                                .testTag("admin_username_color_swatch_${option.hex.removePrefix("#").lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = option.label,
                                    tint = checkTint,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { raw ->
                        val cleaned = raw.trim().uppercase().take(7)
                        hexInput = cleaned
                        selectedHex = cleaned
                    },
                    label = { Text("Custom Hex (Optional)") },
                    placeholder = { Text("#2563EB") },
                    singleLine = true,
                    isError = hexInput.isNotBlank() && !isValidAdminUsernameColorHex(hexInput),
                    supportingText = {
                        if (hexInput.isNotBlank() && !isValidAdminUsernameColorHex(hexInput)) {
                            Text("Use #RRGGBB format (e.g. #2563EB)")
                        } else {
                            Text("Leave blank or tap Reset to restore default color")
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_username_color_hex_input")
                )

                OutlinedButton(
                    onClick = { onSaveColor("") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("admin_username_color_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "  Reset to Default",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveColor(cleanDraft) },
                enabled = isHexValid,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("admin_username_color_save_button")
            ) {
                Text("Save Color")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("admin_username_color_cancel_button")
            ) {
                Text("Cancel")
            }
        }
    )
}
