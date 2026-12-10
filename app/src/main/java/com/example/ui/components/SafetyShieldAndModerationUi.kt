package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ChatRoom
import com.example.data.DirectoryEntry
import com.example.data.FileNoteAction
import com.example.data.InvestigationStatus
import com.example.data.SafetyReport
import com.example.data.StaffTier
import com.example.data.SuspensionRequest
import com.example.data.SuspensionRequestStatus
import com.example.data.UserFileNote
import com.example.data.UserModerationFile
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
import kotlinx.coroutines.flow.Flow
import java.util.Calendar

/**
 * Top bar Safety Shield icon button (48dp touch target) with optional alert/report badge.
 */
@Composable
fun TopBarSafetyShieldButton(
    badgeCount: Int,
    onDarkBackground: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    circleSize: Dp = 44.dp,
    iconSize: Dp = 21.dp,
    touchWidth: Dp = 48.dp
) {
    val containerColor = if (onDarkBackground) {
        Color.Black.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val iconTint = if (onDarkBackground) {
        Color.White
    } else {
        MaterialTheme.colorScheme.primary
    }

    Box(
        modifier = modifier.size(width = touchWidth, height = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = containerColor,
            modifier = Modifier.size(circleSize)
        ) {
            IconButton(
                onClick = onClick,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("top_bar_safety_shield_button")
            ) {
                if (badgeCount > 0) {
                    BadgedBox(
                        badge = {
                            Badge(
                                containerColor = LiveCoral,
                                contentColor = Color.White
                            ) {
                                Text(if (badgeCount > 9) "9+" else "$badgeCount")
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = "Open Safety Center",
                            tint = iconTint,
                            modifier = Modifier.size(iconSize)
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = "Open Safety Center",
                        tint = iconTint,
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
        }
    }
}

/**
 * Mandatory 13+ Age Verification gate for using VOX and purchasing VOX Pro or Points.
 */
@Composable
fun Age13GateDialog(
    reasonMessage: String = "VOX is for users 13 and older. Confirm your birth year to use VOX and purchase VOX Pro membership or points.",
    allowDismiss: Boolean = false,
    onConfirmBirthYear: (Int) -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit = {}
) {
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    val maxAllowedBirthYear = currentYear - 13

    var birthYearInput by remember { mutableStateOf("") }
    var confirmedCheckbox by remember { mutableStateOf(false) }

    val parsedYear = birthYearInput.trim().toIntOrNull()
    val hasFourDigits = birthYearInput.trim().length == 4
    val calculatedAge = if (parsedYear != null && hasFourDigits) currentYear - parsedYear else null
    val isInvalidRange = hasFourDigits && (parsedYear == null || parsedYear < 1900 || parsedYear > currentYear)
    val isUnder13 = hasFourDigits && parsedYear != null && parsedYear > maxAllowedBirthYear && parsedYear <= currentYear
    val isEligible = hasFourDigits && parsedYear != null && parsedYear in 1900..maxAllowedBirthYear

    AlertDialog(
        onDismissRequest = { if (allowDismiss) onDismiss() },
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (isUnder13) MaterialTheme.colorScheme.errorContainer
                        else MaterialTheme.colorScheme.primaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isUnder13) Icons.Rounded.Block else Icons.Rounded.VerifiedUser,
                    contentDescription = "13+ Age Verification",
                    tint = if (isUnder13) MaterialTheme.colorScheme.onErrorContainer
                    else MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        title = {
            Text(
                text = "13+ Age Verification",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = reasonMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = birthYearInput,
                    onValueChange = { raw ->
                        birthYearInput = raw.filter { it.isDigit() }.take(4)
                    },
                    label = { Text("Birth Year (YYYY)") },
                    placeholder = { Text("e.g. 2008") },
                    singleLine = true,
                    isError = isUnder13 || isInvalidRange,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = {
                        when {
                            isInvalidRange -> Text(
                                text = "Enter a valid 4-digit birth year (1900–$currentYear).",
                                color = MaterialTheme.colorScheme.error
                            )
                            isUnder13 -> Text(
                                text = "You must be 13 or older (born $maxAllowedBirthYear or earlier) to use VOX or buy Pro/Points.",
                                color = MaterialTheme.colorScheme.error
                            )
                            isEligible && calculatedAge != null -> Text(
                                text = if (calculatedAge >= 18) {
                                    "Verified 18+ ($calculatedAge years old) — full VOX & purchase access."
                                } else {
                                    "Verified 13+ ($calculatedAge years old) — VOX app, Pro & Points enabled."
                                },
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium
                            )
                            else -> Text("Must be born in $maxAllowedBirthYear or earlier (13+)")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("age_13_birth_year_input")
                )

                if (isUnder13) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Sorry, VOX is only available for users aged 13 and older. You cannot use VOX or purchase Pro membership or points if you are under 13.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { confirmedCheckbox = !confirmedCheckbox }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = confirmedCheckbox,
                                onCheckedChange = { confirmedCheckbox = it },
                                modifier = Modifier.testTag("age_13_confirm_checkbox")
                            )
                            Text(
                                text = "I confirm that I am at least 13 years of age.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!isUnder13) {
                Button(
                    onClick = {
                        if (isEligible && confirmedCheckbox && parsedYear != null) {
                            onConfirmBirthYear(parsedYear)
                        }
                    },
                    enabled = isEligible && confirmedCheckbox,
                    modifier = Modifier.testTag("confirm_age_13_button")
                ) {
                    Text("Verify 13+")
                }
            }
        },
        dismissButton = {
            if (allowDismiss) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("cancel_age_13_button")
                ) {
                    Text("Cancel")
                }
            } else {
                TextButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("age_13_sign_out_button")
                ) {
                    Text("Sign Out")
                }
            }
        }
    )
}

/**
 * Strike 2+ Formal Warning modal shown automatically to a reported user.
 */
@Composable
fun StrikeWarningModalDialog(
    moderationFile: UserModerationFile,
    onAcknowledge: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {},
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(ModAmber.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = "Account warning",
                    tint = ModAmber,
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        title = {
            Text(
                text = "Safety Warning (Report #${moderationFile.reportCount})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.testTag("strike_warning_dialog")
            ) {
                Text(
                    text = moderationFile.lastWarningMessage.ifBlank {
                        "Your account has received 2 safety reports and has been issued a formal warning. A report note has been entered into your file."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ModAmber.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Escalation Policy:\n• 3rd report: Automatic 1-hour suspension\n• 4th report: Automatic 2-hour suspension\n• 5th report: Suspended until Support or Admin resolves the investigation",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onAcknowledge,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ModAmber,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("acknowledge_strike_warning_button")
            ) {
                Text("I Understand")
            }
        }
    )
}

@Composable
fun SpamWarningModalDialog(
    message: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = "Spam rate limit warning",
                tint = ModAmber,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = "Message Rate Limit Warning",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Limit: max 20 messages per 30 seconds.\n• 2nd offense: 1-hour suspension\n• 3rd offense: 4-hour suspension + Staff report\n• 4th offense within 24h: 24-hour suspension + Staff review",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ModAmber,
                    contentColor = Color(0xFF1F1600)
                ),
                modifier = Modifier.testTag("spam_warning_ack_button")
            ) {
                Text("I Understand")
            }
        },
        modifier = Modifier.testTag("spam_warning_dialog")
    )
}

/**
 * Full-screen Account Suspension gate for Device Bans, Strike 3 (1h), Strike 4 (2h), Strike 5+ (Pending Support/Admin Review),
 * or direct staff timed suspension / global ban.
 */
@Composable
fun AccountSuspendedGateScreen(
    moderationFile: UserModerationFile?,
    manualSuspendedUntilMillis: Long,
    manualSuspensionReason: String,
    globallyBanned: Boolean,
    nowMillis: Long,
    onSignOut: () -> Unit,
    deviceBanned: Boolean = false,
    deviceBanReason: String = ""
) {
    val isPendingAdminReview = moderationFile?.pendingAdminReview == true
    val isPendingInvestigation = moderationFile?.suspendedUntilInvestigationResolved == true
    val modTimedActive = moderationFile?.isTimedSuspended(nowMillis) == true
    val manualTimedActive = manualSuspendedUntilMillis > nowMillis

    val headline = when {
        deviceBanned && !globallyBanned -> "Device Banned"
        globallyBanned -> "Account & Device Banned"
        isPendingAdminReview -> "Suspended Pending Admin Review"
        isPendingInvestigation -> "Suspended Pending Investigation"
        moderationFile != null && modTimedActive && moderationFile.reportCount == 3 -> "1-Hour Account Suspension"
        moderationFile != null && modTimedActive && moderationFile.reportCount == 4 -> "2-Hour Account Suspension"
        else -> "Account Temporarily Suspended"
    }

    val detailText = when {
        deviceBanned && !globallyBanned -> buildString {
            append("This device has been banned from VOX. Logging in with another email on this device is not allowed.")
            if (deviceBanReason.isNotBlank()) {
                append("\n\nReason: $deviceBanReason")
            }
        }
        globallyBanned -> "Your VOX account and device have been permanently banned by an Administrator. Alternate emails cannot sign in on this device."
        isPendingAdminReview -> moderationFile?.suspensionReason?.ifBlank {
            "Support staff submitted a suspension request for your account. Your account is suspended until further review by an App Administrator."
        } ?: "Your account is suspended until further review by an App Administrator."
        isPendingInvestigation -> moderationFile?.suspensionReason?.ifBlank {
            "Your account received 5 or more safety reports and is suspended until a Support member or Admin completes and resolves the investigation."
        } ?: "Your account is suspended until a Support member or Admin resolves the investigation."
        modTimedActive -> moderationFile?.suspensionReason?.ifBlank {
            "Your account is temporarily suspended due to repeated safety reports."
        } ?: "Your account is temporarily suspended."
        manualTimedActive -> manualSuspensionReason.ifBlank {
            "Your account has been temporarily suspended by VOX Safety staff."
        }
        else -> "Your account is currently suspended."
    }

    val remainingLabel = when {
        deviceBanned || globallyBanned -> "Permanent device & account restriction"
        isPendingAdminReview -> "Awaiting App Admin review"
        isPendingInvestigation -> "Awaiting Support or Admin resolution"
        modTimedActive -> moderationFile?.remainingSuspensionLabel(nowMillis).orEmpty()
        manualTimedActive -> {
            val diffMs = (manualSuspendedUntilMillis - nowMillis).coerceAtLeast(0L)
            val totalMinutes = ((diffMs + 59_999L) / 60_000L).coerceAtLeast(1L)
            val hours = totalMinutes / 60L
            val mins = totalMinutes % 60L
            if (hours > 0L) "${hours}h ${mins}m remaining" else "${mins}m remaining"
        }
        else -> ""
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp)
            .testTag("account_suspended_gate"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(LiveCoral.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Gavel,
                        contentDescription = "Account suspended",
                        tint = LiveCoral,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Text(
                    text = headline,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = detailText,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (remainingLabel.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = LiveCoral.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = remainingLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = LiveCoral,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }

                if (moderationFile != null && moderationFile.reportCount > 0) {
                    Text(
                        text = "Reports on file: ${moderationFile.reportCount} · Report notes are reviewed by VOX Support & Admins.",
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("suspended_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }
        }
    }
}

/**
 * Staff-only User Files & 5-Strike Investigations panel shown inside SafetyScreen for Support & Admins.
 */
@Composable
fun UserModerationFilesCard(
    moderationFiles: List<UserModerationFile>,
    nowMillis: Long,
    isAdmin: Boolean = true,
    directoryByUid: Map<String, DirectoryEntry> = emptyMap(),
    allReports: List<SafetyReport> = emptyList(),
    liveRooms: List<ChatRoom> = emptyList(),
    onInspectFile: (UserModerationFile) -> Unit,
    onResolveFile: (UserModerationFile) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("staff_moderation_files_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Description,
                    contentDescription = "User files and investigations",
                    tint = SnapBlue,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "User Files & Report Investigations",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "1st: Investigation · 2nd: Warning · 3rd: 1h · 4th: 2h · 5th: Suspended until resolved",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (moderationFiles.isEmpty()) {
                Text(
                    text = "No user report files have been created yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                moderationFiles.forEach { file ->
                    val statusColor = when (file.statusEnum()) {
                        InvestigationStatus.SUSPENDED_PENDING_ADMIN_REVIEW,
                        InvestigationStatus.SUSPENDED_PENDING_REVIEW -> LiveCoral
                        InvestigationStatus.SUSPENDED_2H, InvestigationStatus.SUSPENDED_1H -> LiveCoral
                        InvestigationStatus.WARNING_ISSUED -> ModAmber
                        InvestigationStatus.INVESTIGATING -> SnapBlue
                        InvestigationStatus.RESOLVED, InvestigationStatus.NONE -> SafetyEmerald
                    }
                    val canResolveThisFile = (file.investigationActive || file.isCurrentlySuspended(nowMillis)) &&
                        (!file.pendingAdminReview || isAdmin)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = file.targetName.ifBlank { file.userId.take(12) },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Reports: ${file.reportCount} · Warnings: ${file.warningCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = statusColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = file.statusEnum().label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = statusColor,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            val fileContextDiffs = remember(
                                file.userId,
                                file.targetName,
                                directoryByUid,
                                allReports,
                                liveRooms
                            ) {
                                buildStaffContextDiffs(
                                    reports = allReports.filter { it.targetUserId == file.userId },
                                    directoryEntry = directoryByUid[file.userId],
                                    hostedRooms = liveRooms.filter { it.hostId == file.userId },
                                    fallbackRecordedTargetName = file.targetName
                                )
                            }
                            if (fileContextDiffs.isNotEmpty()) {
                                StaffContextDiffLine(
                                    diffs = fileContextDiffs,
                                    tagKey = "modfile_${file.userId}"
                                )
                            }

                            if (file.isCurrentlySuspended(nowMillis)) {
                                Text(
                                    text = "Active restriction: ${file.remainingSuspensionLabel(nowMillis)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = LiveCoral
                                )
                            } else if (file.lastResolutionNote.isNotBlank()) {
                                Text(
                                    text = "Last resolved by ${file.lastResolvedByName.ifBlank { "Staff" }}: ${file.lastResolutionNote}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SafetyEmerald
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { onInspectFile(file) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("view_user_file_notes_${file.userId}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Description,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("File Notes")
                                }
                                if (canResolveThisFile) {
                                    Button(
                                        onClick = { onResolveFile(file) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SafetyEmerald,
                                            contentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("resolve_investigation_${file.userId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Resolve")
                                    }
                                } else if (file.pendingAdminReview && !isAdmin) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = LiveCoral.copy(alpha = 0.12f),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "Awaiting Admin Review",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = LiveCoral,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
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
 * Staff-only dialog showing the full chronological private file notes for a user.
 */
@Composable
fun UserFileNotesDialog(
    file: UserModerationFile,
    notesFlow: Flow<List<UserFileNote>>,
    isAdmin: Boolean = true,
    contextDiffs: List<StaffContextDiffEntry> = emptyList(),
    onAddNote: ((noteText: String, onSaved: () -> Unit) -> Unit)? = null,
    onEditNote: ((note: UserFileNote, updatedText: String, onSaved: () -> Unit) -> Unit)? = null,
    onDeleteNote: ((UserFileNote) -> Unit)? = null,
    onDismiss: () -> Unit,
    onResolveClick: () -> Unit
) {
    val notes by notesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val canResolve = (file.investigationActive || file.isCurrentlySuspended()) &&
        (!file.pendingAdminReview || isAdmin)
    var showAddComposer by remember { mutableStateOf(false) }
    var newNoteText by remember { mutableStateOf("") }
    var editingNote by remember { mutableStateOf<UserFileNote?>(null) }
    var editingNoteText by remember { mutableStateOf("") }
    var pendingDeleteNote by remember { mutableStateOf<UserFileNote?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "${file.targetName.ifBlank { "User" }}'s Notes",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${notes.size} note(s) · ${file.reportCount} report(s) · ${file.statusEnum().label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (onAddNote != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { showAddComposer = !showAddComposer },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("toggle_add_user_file_note_button")
                    ) {
                        Icon(
                            imageVector = if (showAddComposer) Icons.Rounded.Close else Icons.Rounded.Add,
                            contentDescription = if (showAddComposer) "Cancel add note" else "Add note",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (showAddComposer) "Hide" else "Add",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (contextDiffs.isNotEmpty()) {
                    StaffContextDiffLine(
                        diffs = contextDiffs,
                        tagKey = "notes_dialog_${file.userId}"
                    )
                }
                if (showAddComposer && onAddNote != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newNoteText,
                                onValueChange = { newNoteText = it.take(450) },
                                label = { Text("New Note") },
                                placeholder = { Text("Write a note for this user's file…") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("add_user_file_note_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = {
                                        newNoteText = ""
                                        showAddComposer = false
                                    }
                                ) {
                                    Text("Cancel")
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Button(
                                    enabled = newNoteText.trim().length >= 2,
                                    onClick = {
                                        val clean = newNoteText.trim()
                                        if (clean.length >= 2) {
                                            onAddNote(clean) {
                                                newNoteText = ""
                                                showAddComposer = false
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("save_user_file_note_button")
                                ) {
                                    Text("Save Note")
                                }
                            }
                        }
                    }
                }

                if (notes.isEmpty()) {
                    Text(
                        text = if (onAddNote != null) {
                            "No notes recorded yet. Tap Add above to create one."
                        } else {
                            "No file notes recorded yet."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .testTag("user_file_notes_list"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(notes, key = { it.id }) { note ->
                            val noteColor = when (note.actionEnum()) {
                                FileNoteAction.INVESTIGATION_RESOLVED,
                                FileNoteAction.ADMIN_REVIEW_COMPLETED -> SafetyEmerald
                                FileNoteAction.SUPPORT_SUSPENSION_REQUESTED,
                                FileNoteAction.SUSPENDED_PENDING_REVIEW,
                                FileNoteAction.SUSPENDED_2H,
                                FileNoteAction.SUSPENDED_1H -> LiveCoral
                                FileNoteAction.WARNING_ISSUED -> ModAmber
                                FileNoteAction.INVESTIGATION_STARTED,
                                FileNoteAction.STAFF_NOTE -> SnapBlue
                            }
                            val canEditThisNote = onEditNote != null && note.id.isNotBlank()
                            val canDeleteThisNote = isAdmin && onDeleteNote != null && note.id.isNotBlank()
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, noteColor.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = note.actionEnum().label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = noteColor,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (canEditThisNote || canDeleteThisNote) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (canEditThisNote) {
                                                    IconButton(
                                                        onClick = {
                                                            editingNote = note
                                                            editingNoteText = note.reason
                                                        },
                                                        modifier = Modifier
                                                            .size(48.dp)
                                                            .testTag("edit_user_file_note_${note.id}")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Edit,
                                                            contentDescription = "Edit note",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(19.dp)
                                                        )
                                                    }
                                                }
                                                if (canDeleteThisNote) {
                                                    IconButton(
                                                        onClick = { pendingDeleteNote = note },
                                                        modifier = Modifier
                                                            .size(48.dp)
                                                            .testTag("delete_user_file_note_${note.id}")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Delete,
                                                            contentDescription = "Delete note from user file",
                                                            tint = MaterialTheme.colorScheme.error,
                                                            modifier = Modifier.size(19.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = note.reason,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${note.category} · Logged by ${note.reporterName} (${note.actorRole}) · ${formatTimestampShort(note.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (canResolve) {
                Button(
                    onClick = onResolveClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SafetyEmerald,
                        contentColor = Color.White
                    )
                ) {
                    Text("Resolve Investigation")
                }
            } else {
                Button(onClick = onDismiss) {
                    Text("Close")
                }
            }
        },
        dismissButton = {
            if (canResolve) {
                TextButton(onClick = onDismiss) {
                    Text("Close")
                }
            }
        }
    )

    editingNote?.let { targetNote ->
        AlertDialog(
            onDismissRequest = { editingNote = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("Edit Note", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = editingNoteText,
                    onValueChange = { editingNoteText = it.take(450) },
                    label = { Text("Note Text") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_user_file_note_input")
                )
            },
            confirmButton = {
                Button(
                    enabled = editingNoteText.trim().length >= 2 && editingNoteText.trim() != targetNote.reason.trim(),
                    onClick = {
                        val updated = editingNoteText.trim()
                        if (updated.length >= 2) {
                            onEditNote?.invoke(targetNote, updated) {
                                editingNote = null
                            }
                        }
                    },
                    modifier = Modifier.testTag("confirm_edit_user_file_note_button")
                ) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingNote = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    pendingDeleteNote?.let { targetNote ->
        AlertDialog(
            onDismissRequest = { pendingDeleteNote = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Delete File Note?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "Delete this note from ${file.targetName.ifBlank { "this user" }}'s file?\n\n\"${targetNote.reason.take(180)}\"",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteNote?.invoke(targetNote)
                        pendingDeleteNote = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_user_file_note_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteNote = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

/**
 * Staff-only confirmation dialog for Support / Admin to resolve an active investigation and lift suspension.
 */
@Composable
fun ResolveInvestigationDialog(
    file: UserModerationFile,
    onConfirmResolve: (resolutionNote: String, resetReportCount: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var noteDraft by remember { mutableStateOf("") }
    var resetReportCount by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Resolve Investigation",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Resolving ${file.targetName.ifBlank { "this user" }}'s investigation will lift any active report suspension and log an official resolution note to their file.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it.take(280) },
                    label = { Text("Resolution Note (required)") },
                    placeholder = { Text("e.g. Reviewed chat logs, issued guidance, cleared account") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("resolve_investigation_note_input")
                )
                HorizontalDivider()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { resetReportCount = !resetReportCount }
                ) {
                    Checkbox(
                        checked = resetReportCount,
                        onCheckedChange = { resetReportCount = it },
                        modifier = Modifier.testTag("resolve_investigation_reset_count_checkbox")
                    )
                    Text(
                        text = "Reset report count back to 0 (fresh slate)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = noteDraft.trim()
                    if (clean.isNotEmpty()) {
                        onConfirmResolve(clean, resetReportCount)
                    }
                },
                enabled = noteDraft.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SafetyEmerald,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_resolve_investigation_button")
            ) {
                Text("Resolve & Unsuspend")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

/**
 * Dialog for Support Staff to submit a mandatory-reason Suspension Request.
 * Immediately suspends the user until an App Admin reviews the request.
 */
@Composable
fun RequestSuspensionDialog(
    targetName: String,
    onSubmit: (reason: String) -> Unit,
    onDismiss: () -> Unit
) {
    var reasonDraft by remember { mutableStateOf("") }
    val trimmed = reasonDraft.trim()

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(LiveCoral.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Gavel,
                    contentDescription = "Request suspension",
                    tint = LiveCoral,
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        title = {
            Text(
                text = "Request Suspension for $targetName",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Submitting this request immediately suspends $targetName until further review by an App Administrator. You must explain why so the Admin can review.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = reasonDraft,
                    onValueChange = { reasonDraft = it.take(360) },
                    label = { Text("Why should this user be suspended? (Required)") },
                    placeholder = { Text("Describe the violation, evidence, or incident for Admin review…") },
                    minLines = 3,
                    maxLines = 5,
                    supportingText = {
                        Text("${trimmed.length}/360 characters (minimum 3)")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("support_suspension_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (trimmed.length >= 3) {
                        onSubmit(trimmed)
                    }
                },
                enabled = trimmed.length >= 3,
                colors = ButtonDefaults.buttonColors(
                    containerColor = LiveCoral,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_support_suspension_request_button")
            ) {
                Text("Suspend & Send to Admin")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

/**
 * Dialog for Support Staff to request App Admin approval before editing, removing,
 * suspending, or banning a Business Account. No changes are applied until an App Admin approves.
 */
@Composable
fun RequestBusinessActionApprovalDialog(
    targetName: String,
    initialAction: com.example.data.BusinessApprovalAction = com.example.data.BusinessApprovalAction.EDIT,
    onSubmit: (action: com.example.data.BusinessApprovalAction, reason: String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedAction by remember(initialAction) { mutableStateOf(initialAction) }
    var reasonDraft by remember { mutableStateOf("") }
    val trimmed = reasonDraft.trim()
    val businessGold = usernameColor(StaffTier.USER, isBusiness = true)

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(businessGold.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Business,
                    contentDescription = "Business Account Admin approval",
                    tint = businessGold,
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Request App Admin Approval",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = targetName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = businessGold
                    )
                    BusinessAccountBadge()
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = businessGold.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, businessGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Support Staff cannot directly remove, ban, suspend, or edit a Business Account. Your request will be sent to an App Admin — no changes are made until approved.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Text(
                    text = "Requested Action",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    com.example.data.BusinessApprovalAction.entries.forEach { action ->
                        val isSelected = selectedAction == action
                        val accent = when (action) {
                            com.example.data.BusinessApprovalAction.BAN -> LiveCoral
                            com.example.data.BusinessApprovalAction.REMOVE -> ModAmber
                            com.example.data.BusinessApprovalAction.SUSPEND -> LiveCoral
                            com.example.data.BusinessApprovalAction.EDIT -> businessGold
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) accent else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedAction = action }
                                .testTag("biz_approval_action_${action.name.lowercase()}")
                        ) {
                            Text(
                                text = action.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) accent else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = reasonDraft,
                    onValueChange = { reasonDraft = it.take(360) },
                    label = { Text("Reason & Details for App Admin (Required)") },
                    placeholder = { Text("Explain what needs to be changed, removed, or moderated…") },
                    minLines = 3,
                    maxLines = 5,
                    supportingText = {
                        Text("${trimmed.length}/360 characters (minimum 3)")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("biz_approval_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (trimmed.length >= 3) {
                        onSubmit(selectedAction, trimmed)
                    }
                },
                enabled = trimmed.length >= 3,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ModAmber,
                    contentColor = Color.Black
                ),
                modifier = Modifier.testTag("confirm_biz_approval_request_button")
            ) {
                Text("Send for Admin Approval", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

/**
 * Queue card shown in SafetyScreen for Admins (with Review actions) & Support (status tracker).
 */
@Composable
fun PendingSuspensionRequestsCard(
    requests: List<SuspensionRequest>,
    isAdmin: Boolean,
    onReviewRequest: (SuspensionRequest) -> Unit
) {
    val pendingCount = requests.count { it.statusEnum() == SuspensionRequestStatus.PENDING }
    val businessGold = usernameColor(StaffTier.USER, isBusiness = true)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (pendingCount > 0) LiveCoral.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("suspension_requests_queue_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Gavel,
                    contentDescription = "Support suspension and business approval requests",
                    tint = LiveCoral,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isAdmin) {
                            "Support Ban & Suspension Requests ($pendingCount Pending)"
                        } else {
                            "Submitted Ban & Suspension Requests ($pendingCount Pending)"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isAdmin) {
                            "Review Support ban requests and suspension requests to approve permanent ban, timed suspension, or lift."
                        } else {
                            "Ban and suspension requests immediately suspend the user until an App Admin reviews and approves."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (requests.isEmpty()) {
                Text(
                    text = "No Support requests have been submitted.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 90.dp, max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(requests, key = { "susp_req_${it.id}" }) { req ->
                        val st = req.statusEnum()
                        val isBizReq = req.isBusinessApprovalRequest() || isBusinessGoldForStaff(req.targetUserId)
                        val statusColor = when (st) {
                            SuspensionRequestStatus.PENDING -> if (isBizReq) businessGold else LiveCoral
                            SuspensionRequestStatus.APPROVED_BAN -> LiveCoral
                            SuspensionRequestStatus.APPROVED_TIMED -> ModAmber
                            SuspensionRequestStatus.APPROVED_ACTION -> SafetyEmerald
                            SuspensionRequestStatus.DISMISSED_LIFTED -> SafetyEmerald
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                width = if (isBizReq) 1.dp else 0.75.dp,
                                color = (if (isBizReq) businessGold else statusColor).copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = req.targetName.ifBlank { req.targetUserId.take(12) },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = if (isBizReq) FontWeight.ExtraBold else FontWeight.Bold,
                                                color = if (isBizReq) businessGold else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (isBizReq) {
                                                BusinessAccountBadge()
                                            }
                                        }
                                        val isBanReq = req.isBanRequest()
                                        if (isBanReq) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = LiveCoral.copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    text = "BAN REQUEST · ADMIN APPROVAL",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = LiveCoral,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "By ${req.requestedByName.ifBlank { "Support" }} · ${formatTimestampShort(req.createdAt)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = statusColor.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = st.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = statusColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = "Reason: ${req.reason}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                if (st != SuspensionRequestStatus.PENDING && req.adminDecisionNote.isNotBlank()) {
                                    Text(
                                        text = "Admin (${req.reviewedByAdminName.ifBlank { "Admin" }}): ${req.adminDecisionNote}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = statusColor
                                    )
                                }

                                if (isAdmin && st == SuspensionRequestStatus.PENDING) {
                                    Button(
                                        onClick = { onReviewRequest(req) },
                                        shape = RoundedCornerShape(9.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isBizReq) ModAmber else LiveCoral,
                                            contentColor = if (isBizReq) Color.Black else Color.White
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(32.dp)
                                            .testTag("admin_review_suspension_${req.id}")
                                    ) {
                                        Text(
                                            text = if (req.isBanRequest()) "Review Ban Request" else "Review Suspension",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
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
 * Quick user-picker card for Support Staff inside SafetyScreen to submit a Suspension Request.
 */
@Composable
fun SupportRequestSuspensionCard(
    directoryEntries: List<DirectoryEntry>,
    currentUserId: String,
    onSelectTarget: (DirectoryEntry) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val eligibleUsers = remember(directoryEntries, currentUserId, query) {
        val q = query.trim()
        directoryEntries
            .filter { it.userId != currentUserId && it.tierEnum() != StaffTier.ADMIN }
            .filter { entry ->
                q.isEmpty() ||
                    entry.displayName.contains(q, ignoreCase = true) ||
                    entry.handle.contains(q, ignoreCase = true)
            }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, usernameColor(StaffTier.SUPPORT).copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("support_request_suspension_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SupportAgent,
                    contentDescription = "Support suspension request",
                    tint = usernameColor(StaffTier.SUPPORT),
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Request User Suspension",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Select a user and submit why. They are suspended immediately until an Admin reviews.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it.take(40) },
                placeholder = { Text("Search user by name or @handle…") },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = "Search users")
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("support_suspension_user_search")
            )

            if (eligibleUsers.isEmpty()) {
                Text(
                    text = "No matching users found.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(eligibleUsers, key = { "support_susp_pick_${it.userId}" }) { entry ->
                        val isBiz = entry.isBusinessAccount()
                        val bizGold = usernameColor(StaffTier.USER, isBusiness = true)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = if (isBiz) BorderStroke(1.dp, bizGold.copy(alpha = 0.45f)) else null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = entry.displayName.ifBlank { entry.userId.take(10) },
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (isBiz) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            color = if (isBiz) bizGold else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isBiz) {
                                            BusinessAccountBadge()
                                        }
                                    }
                                    if (entry.handle.isNotBlank()) {
                                        Text(
                                            text = "@${entry.handle}${if (isBiz) " · Admin Approval" else ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isBiz) bizGold else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Button(
                                    onClick = { onSelectTarget(entry) },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isBiz) ModAmber else LiveCoral,
                                        contentColor = if (isBiz) Color.Black else Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .height(30.dp)
                                        .testTag("support_request_suspend_${entry.userId}")
                                ) {
                                    Text(
                                        text = if (isBiz) "Req. Admin" else "Suspend",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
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

/**
 * Admin review dialog for a pending Support Suspension Request.
 */
@Composable
fun AdminReviewSuspensionRequestDialog(
    request: SuspensionRequest,
    onSubmitDecision: (decision: SuspensionRequestStatus, timedHours: Int, adminNote: String) -> Unit,
    onOpenEditBusinessUser: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val isBizReq = request.isBusinessApprovalRequest() || isBusinessGoldForStaff(request.targetUserId)
    val bizGold = usernameColor(StaffTier.USER, isBusiness = true)
    val defaultDecision = when {
        isBizReq && (request.requestType == com.example.data.BusinessApprovalAction.REMOVE.requestType ||
            request.requestType == com.example.data.BusinessApprovalAction.EDIT.requestType) ->
            SuspensionRequestStatus.APPROVED_ACTION
        isBizReq && request.requestType == com.example.data.BusinessApprovalAction.BAN.requestType ->
            SuspensionRequestStatus.APPROVED_BAN
        isBizReq && request.requestType == com.example.data.BusinessApprovalAction.SUSPEND.requestType ->
            SuspensionRequestStatus.APPROVED_TIMED
        else -> SuspensionRequestStatus.DISMISSED_LIFTED
    }
    var selectedDecision by remember(request.id) { mutableStateOf(defaultDecision) }
    var selectedHours by remember { mutableIntStateOf(24) }
    var noteDraft by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (isBizReq) "Admin Business Approval" else "Admin Review · ${request.targetName}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (isBizReq) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = request.targetName.ifBlank { request.targetUserId.take(12) },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = bizGold
                        )
                        BusinessAccountBadge()
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = (if (isBizReq) bizGold else LiveCoral).copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, (if (isBizReq) bizGold else LiveCoral).copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Submitted by ${request.requestedByName.ifBlank { "Support Staff" }}" +
                                if (isBizReq) " · ${request.businessActionLabel()}" else "",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isBizReq) bizGold else LiveCoral
                        )
                        Text(
                            text = request.reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Text(
                    text = "Select Admin Decision",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                val decisions = buildList {
                    if (isBizReq) {
                        when (request.requestType) {
                            com.example.data.BusinessApprovalAction.REMOVE.requestType ->
                                add(SuspensionRequestStatus.APPROVED_ACTION to "Approve & Remove Business Account")
                            com.example.data.BusinessApprovalAction.EDIT.requestType ->
                                add(SuspensionRequestStatus.APPROVED_ACTION to "Approve Edit Request (Open Editor)")
                        }
                    }
                    add(
                        SuspensionRequestStatus.DISMISSED_LIFTED to
                            if (isBizReq) "Dismiss Request (No Changes)" else "Dismiss & Lift Suspension"
                    )
                    add(SuspensionRequestStatus.APPROVED_TIMED to "Approve Timed Suspension")
                    add(SuspensionRequestStatus.APPROVED_BAN to "Approve Permanent Ban & Device Ban")
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    decisions.forEach { (status, label) ->
                        val isSelected = selectedDecision == status
                        val accent = when (status) {
                            SuspensionRequestStatus.DISMISSED_LIFTED -> SafetyEmerald
                            SuspensionRequestStatus.APPROVED_ACTION -> bizGold
                            SuspensionRequestStatus.APPROVED_TIMED -> ModAmber
                            else -> LiveCoral
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) accent else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedDecision = status }
                                .testTag("admin_decision_${status.name.lowercase()}")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) accent else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                            )
                        }
                    }
                }

                if (selectedDecision == SuspensionRequestStatus.APPROVED_TIMED) {
                    Text(
                        text = "Suspension Duration",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 6, 24, 72).forEach { hrs ->
                            FilterChip(
                                selected = selectedHours == hrs,
                                onClick = { selectedHours = hrs },
                                label = { Text("${hrs}h") }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it.take(280) },
                    label = { Text("Admin Review Note (Required)") },
                    placeholder = { Text("Explain your decision for the moderation record…") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_review_decision_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = noteDraft.trim()
                    if (clean.isNotEmpty()) {
                        onSubmitDecision(selectedDecision, selectedHours, clean)
                        if (selectedDecision == SuspensionRequestStatus.APPROVED_ACTION &&
                            request.requestType == com.example.data.BusinessApprovalAction.EDIT.requestType
                        ) {
                            onOpenEditBusinessUser?.invoke(request.targetUserId)
                        }
                    }
                },
                enabled = noteDraft.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = when (selectedDecision) {
                        SuspensionRequestStatus.DISMISSED_LIFTED -> SafetyEmerald
                        SuspensionRequestStatus.APPROVED_ACTION -> ModAmber
                        SuspensionRequestStatus.APPROVED_TIMED -> ModAmber
                        else -> LiveCoral
                    },
                    contentColor = if (selectedDecision == SuspensionRequestStatus.APPROVED_ACTION ||
                        selectedDecision == SuspensionRequestStatus.APPROVED_TIMED
                    ) Color.Black else Color.White
                ),
                modifier = Modifier.testTag("confirm_admin_review_decision_button")
            ) {
                Text("Save Admin Decision", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

/**
 * 4-Digit Room PIN Entry Dialog shown when joining a PIN-locked chat room.
 */
@Composable
fun EnterRoomPinDialog(
    roomTitle: String,
    expectedPin: String,
    onPinVerified: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(ModAmber.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Room PIN required",
                    tint = ModAmber,
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        title = {
            Text(
                text = "Enter 4-Digit Room PIN",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "\"$roomTitle\" is locked with a 4-digit PIN by the Room Admin.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { raw ->
                        pinInput = raw.filter { it.isDigit() }.take(4)
                        errorText = null
                    },
                    label = { Text("4-Digit PIN") },
                    placeholder = { Text("••••") },
                    singleLine = true,
                    isError = errorText != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    supportingText = {
                        if (errorText != null) {
                            Text(errorText!!, color = MaterialTheme.colorScheme.error)
                        } else {
                            Text("${pinInput.length}/4 digits")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("enter_room_pin_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (pinInput.length != 4) {
                        errorText = "Enter all 4 digits."
                    } else if (pinInput != expectedPin) {
                        errorText = "Incorrect 4-digit PIN. Please try again."
                    } else {
                        onPinVerified(pinInput)
                    }
                },
                enabled = pinInput.length == 4,
                modifier = Modifier.testTag("confirm_enter_room_pin_button")
            ) {
                Text("Unlock & Enter")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

/**
 * Dialog for Room Admins & App Admins to enable, update, or remove a 4-digit Room PIN lock.
 */
@Composable
fun ConfigureRoomPinDialog(
    currentlyLocked: Boolean,
    currentPin: String,
    onSave: (pinLocked: Boolean, pinCode: String) -> Unit,
    onDismiss: () -> Unit
) {
    var pinLocked by remember(currentlyLocked) { mutableStateOf(currentlyLocked) }
    var pinInput by remember(currentPin) { mutableStateOf(currentPin) }
    val validPin = pinInput.length == 4 && pinInput.all { it.isDigit() }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (pinLocked) ModAmber.copy(alpha = 0.16f)
                        else SafetyEmerald.copy(alpha = 0.16f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (pinLocked) Icons.Rounded.Pin else Icons.Rounded.LockOpen,
                    contentDescription = "Configure Room PIN",
                    tint = if (pinLocked) ModAmber else SafetyEmerald,
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        title = {
            Text(
                text = "Room 4-Digit PIN Lock",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Require 4-Digit PIN to Enter",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Room Admin, Co-Admins & Staff bypass the PIN automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = pinLocked,
                        onCheckedChange = { enabled ->
                            pinLocked = enabled
                            if (!enabled) pinInput = ""
                        },
                        modifier = Modifier.testTag("configure_room_pin_switch")
                    )
                }

                if (pinLocked) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { raw ->
                            pinInput = raw.filter { it.isDigit() }.take(4)
                        },
                        label = { Text("4-Digit PIN Code") },
                        placeholder = { Text("e.g. 2468") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        supportingText = {
                            Text(
                                if (validPin) "Valid 4-digit room PIN ready"
                                else "Enter exactly 4 numeric digits (0000–9999)"
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("configure_room_pin_input")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (pinLocked) {
                        if (validPin) onSave(true, pinInput)
                    } else {
                        onSave(false, "")
                    }
                },
                enabled = !pinLocked || validPin,
                modifier = Modifier.testTag("save_room_pin_button")
            ) {
                Text(if (pinLocked) "Save 4-Digit PIN" else "Remove PIN Lock")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

