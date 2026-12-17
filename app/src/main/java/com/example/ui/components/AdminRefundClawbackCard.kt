package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PointTransaction
import com.example.data.PointTransactionType
import com.example.data.UserProfile
import com.example.data.formatUsdCents
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoxTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminRefundClawbackFlagsCard(
    allUsers: List<UserProfile>,
    allTransactions: List<PointTransaction>,
    onOpenLogChargeback: (prefillUser: UserProfile?) -> Unit,
    onResolveRefundFlag: (targetUserId: String, restoreFrozenPoints: Boolean) -> Unit,
    collapsible: Boolean = true,
    expanded: Boolean = true,
    onToggleExpanded: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    val flaggedUsers = remember(allUsers) {
        allUsers
            .filter { it.hasActiveRefundHold() }
            .sortedByDescending { it.refundAbuseFlaggedAtMillis }
    }
    val dateFmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.US) }

    VoxChatBlockRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_refund_clawback_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(enabled = collapsible, onClick = onToggleExpanded),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (flaggedUsers.isNotEmpty()) LiveCoral.copy(alpha = 0.14f)
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GppBad,
                        contentDescription = stringResource(R.string.refund_clawback_card_title),
                        tint = if (flaggedUsers.isNotEmpty()) LiveCoral else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.refund_clawback_card_title),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.5.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (flaggedUsers.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = LiveCoral
                            ) {
                                Text(
                                    text = "${flaggedUsers.size} FLAGGED",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.refund_clawback_card_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (collapsible) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Collapse refund flags" else "Expand refund flags",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            if (expanded) {
                Surface(
                    onClick = { onOpenLogChargeback(null) },
                    shape = RoundedCornerShape(999.dp),
                    color = LiveCoral.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("admin_log_play_chargeback_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ReportProblem,
                            contentDescription = stringResource(R.string.refund_clawback_log_action),
                            tint = LiveCoral,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.refund_clawback_log_action),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = LiveCoral
                        )
                    }
                }

                if (flaggedUsers.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = vox.subtleCardSurface,
                        border = BorderStroke(1.dp, vox.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = "All clear",
                                tint = SafetyEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.refund_clawback_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    flaggedUsers.forEach { user ->
                        val uid = user.userId.ifBlank { user.id }
                        val pendingDownstreamCount = remember(allTransactions, uid) {
                            allTransactions.count { tx ->
                                tx.buyerId == uid &&
                                    !tx.refunded &&
                                    !tx.frozen &&
                                    tx.typeEnum() in setOf(
                                        PointTransactionType.GIFT_PRO_PASS,
                                        PointTransactionType.GIFT_PTT_MINUTES,
                                        PointTransactionType.GIFT_VOICE_MINUTES,
                                        PointTransactionType.UNLOCK_DM,
                                        PointTransactionType.UNLOCK_PHOTO,
                                        PointTransactionType.SUBSCRIBE_CREATOR
                                    )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = vox.subtleCardSurface,
                            border = BorderStroke(
                                1.dp,
                                if (user.refundAbuseFlagged) LiveCoral.copy(alpha = 0.4f) else ModAmber.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("flagged_refund_user_card_$uid")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = user.displayName.ifBlank { "Member" },
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "@${user.handle.ifBlank { uid.take(8) }} • Active Pts: ${user.pointsBalance}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (user.refundAbuseFlaggedAtMillis > 0L) {
                                        Text(
                                            text = dateFmt.format(Date(user.refundAbuseFlaggedAtMillis)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (user.refundAbuseFlagged) {
                                        ClawbackStatusPill(
                                            label = if (user.refundAbuseCount > 1) "FLAGGED #${user.refundAbuseCount}" else "REFUND FLAGGED",
                                            tint = LiveCoral
                                        )
                                    }
                                    if (user.walletFrozen) {
                                        ClawbackStatusPill(label = "WALLET FROZEN", tint = LiveCoral)
                                    }
                                    if (user.frozenPointsBalance > 0L) {
                                        ClawbackStatusPill(
                                            label = "${user.frozenPointsBalance} PTS FROZEN",
                                            tint = ModAmber
                                        )
                                    }
                                    if (pendingDownstreamCount > 0) {
                                        ClawbackStatusPill(
                                            label = "$pendingDownstreamCount GIFT/DM UNCLAWED",
                                            tint = ModAmber
                                        )
                                    }
                                }

                                if (user.refundAbuseReason.isNotBlank()) {
                                    Text(
                                        text = user.refundAbuseReason,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                HorizontalDivider(color = vox.cardBorder)

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (pendingDownstreamCount > 0) {
                                        Button(
                                            onClick = { onOpenLogChargeback(user) },
                                            shape = RoundedCornerShape(999.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = LiveCoral,
                                                contentColor = Color.White
                                            ),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("clawback_downstream_gifts_$uid")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.GppBad,
                                                contentDescription = stringResource(R.string.refund_clawback_run_gifts),
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "${stringResource(R.string.refund_clawback_run_gifts)} ($pendingDownstreamCount)",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { onResolveRefundFlag(uid, false) },
                                            shape = RoundedCornerShape(999.dp),
                                            border = BorderStroke(1.dp, SafetyEmerald.copy(alpha = 0.6f)),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("resolve_forfeit_flag_$uid")
                                        ) {
                                            Text(
                                                text = stringResource(R.string.refund_clawback_clear_forfeit),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = SafetyEmerald,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (user.frozenPointsBalance > 0L) {
                                            OutlinedButton(
                                                onClick = { onResolveRefundFlag(uid, true) },
                                                shape = RoundedCornerShape(999.dp),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("resolve_restore_flag_$uid")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Restore,
                                                    contentDescription = stringResource(R.string.refund_clawback_clear_restore),
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = stringResource(R.string.refund_clawback_clear_restore),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.primary,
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
            }
        }
    }
}

@Composable
private fun ClawbackStatusPill(
    label: String,
    tint: Color
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = tint.copy(alpha = 0.13f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold
            ),
            color = tint,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun PlayChargebackClawbackDialog(
    allUsers: List<UserProfile>,
    allTransactions: List<PointTransaction>,
    initialTargetUser: UserProfile? = null,
    onDismiss: () -> Unit,
    onConfirmClawback: (
        targetUserId: String,
        targetName: String,
        playOrderId: String,
        refundedAmountCents: Long,
        pointsToClawBack: Long,
        reason: String
    ) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedUser by remember(initialTargetUser) { mutableStateOf(initialTargetUser) }
    var playOrderId by remember(initialTargetUser) {
        mutableStateOf(initialTargetUser?.lastPlaySubOrderId.orEmpty())
    }
    var amountUsdText by remember { mutableStateOf("0.00") }
    var pointsText by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("Google Play refund / chargeback — clawback Points & gifts") }

    val filteredUsers = remember(allUsers, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) allUsers.take(8)
        else allUsers.filter {
            it.displayName.lowercase().contains(q) ||
                it.handle.lowercase().contains(q) ||
                it.userId.lowercase().contains(q)
        }.take(8)
    }

    val selectedUid = selectedUser?.let { it.userId.ifBlank { it.id } }.orEmpty()
    val userPlayTxs = remember(allTransactions, selectedUid) {
        if (selectedUid.isBlank()) emptyList()
        else allTransactions.filter { tx ->
            tx.buyerId == selectedUid &&
                (tx.playOrderId.isNotBlank() || tx.typeEnum() in setOf(
                    PointTransactionType.BUY_POINTS,
                    PointTransactionType.PRO_MEMBERSHIP,
                    PointTransactionType.VIP_PRO_MEMBERSHIP
                ))
        }.take(5)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.refund_clawback_dialog_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.refund_clawback_dialog_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (selectedUser == null) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Search member by name or @handle") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chargeback_user_search_input")
                    )
                    filteredUsers.forEach { candidate ->
                        val cUid = candidate.userId.ifBlank { candidate.id }
                        Surface(
                            onClick = {
                                selectedUser = candidate
                                if (candidate.lastPlaySubOrderId.isNotBlank()) {
                                    playOrderId = candidate.lastPlaySubOrderId
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = VoxTheme.colors.subtleCardSurface,
                            border = BorderStroke(1.dp, VoxTheme.colors.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("chargeback_pick_user_$cUid")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = candidate.displayName.ifBlank { "Member" },
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "@${candidate.handle} • ${candidate.pointsBalance} pts",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "Select",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = LiveCoral.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedUser!!.displayName.ifBlank { "Member" },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "@${selectedUser!!.handle} • ${selectedUser!!.pointsBalance} active pts",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = { selectedUser = null },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Change")
                            }
                        }
                    }

                    if (userPlayTxs.isNotEmpty()) {
                        Text(
                            text = "Tap a recent purchase to auto-fill:",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        userPlayTxs.forEach { tx ->
                            Surface(
                                onClick = {
                                    if (tx.playOrderId.isNotBlank()) playOrderId = tx.playOrderId
                                    amountUsdText = String.format(Locale.US, "%.2f", tx.grossCents / 100.0)
                                    if (tx.pointsDelta > 0L) pointsText = tx.pointsDelta.toString()
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = VoxTheme.colors.subtleCardSurface,
                                border = BorderStroke(1.dp, VoxTheme.colors.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tx.typeEnum().label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        if (tx.playOrderId.isNotBlank()) {
                                            Text(
                                                text = "Order: ${tx.playOrderId}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Text(
                                        text = formatUsdCents(tx.grossCents),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = playOrderId,
                        onValueChange = { playOrderId = it },
                        label = { Text("Google Play Order ID (optional, e.g. GPA.xxx)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chargeback_order_id_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = amountUsdText,
                            onValueChange = { amountUsdText = it },
                            label = { Text("Refund USD") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = pointsText,
                            onValueChange = { pointsText = it.filter(Char::isDigit) },
                            label = { Text("Points to Freeze") },
                            placeholder = { Text("All") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Audit Reason") },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chargeback_reason_input")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val u = selectedUser ?: return@Button
                    val uid = u.userId.ifBlank { u.id }
                    val cents = ((amountUsdText.toDoubleOrNull() ?: 0.0) * 100.0).toLong().coerceAtLeast(0L)
                    val pts = pointsText.toLongOrNull() ?: 0L
                    onConfirmClawback(
                        uid,
                        u.displayName.ifBlank { "Member" },
                        playOrderId.trim(),
                        cents,
                        pts,
                        reason.trim()
                    )
                },
                enabled = selectedUser != null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = LiveCoral,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_chargeback_clawback_button")
            ) {
                Text("Execute Clawback & Flag")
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

/**
 * Compact capsule alert displayed in Profile / Wallet when a user's wallet or Points are
 * frozen due to a refunded or disputed Google Play purchase.
 */
@Composable
fun WalletFrozenNoticeBanner(
    frozenPointsBalance: Long,
    walletFrozen: Boolean,
    modifier: Modifier = Modifier
) {
    if (!walletFrozen && frozenPointsBalance <= 0L) return
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = LiveCoral.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.4f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wallet_frozen_notice_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = stringResource(R.string.refund_clawback_wallet_hold_title),
                tint = LiveCoral,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.refund_clawback_wallet_hold_title),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = LiveCoral
                )
                val body = buildString {
                    append(stringResource(R.string.refund_clawback_wallet_hold_body))
                    if (frozenPointsBalance > 0L) {
                        append(" Frozen balance: $frozenPointsBalance pts.")
                    }
                }
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
