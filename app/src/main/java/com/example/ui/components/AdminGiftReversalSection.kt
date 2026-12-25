package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GiftReturnMode
import com.example.data.MinutePackType
import com.example.data.PointTransaction
import com.example.data.PointTransactionType
import com.example.data.UserProfile
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxTheme

private enum class GiftFilterTab(val label: String) {
    ACTIVE("Active"),
    RETURNED("Returned"),
    ALL("All")
}

/**
 * Admin / Support console section for viewing all user-to-user gifts
 * (1-Month VOX Pro Passes, PTT Minute Packs, Voice Call Minute Packs)
 * and taking a gift away from an unintended recipient to return it to the original gifter.
 */
@Composable
fun AdminGiftReversalCard(
    allTransactions: List<PointTransaction>,
    allUsers: List<UserProfile>,
    onRequestReverseGift: (PointTransaction) -> Unit,
    collapsible: Boolean = false,
    expanded: Boolean = true,
    onToggleExpanded: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val giftTxs = remember(allTransactions) {
        allTransactions.filter { it.isUserGift() }
    }
    val usersById = remember(allUsers) {
        allUsers.associateBy { it.userId.ifBlank { it.id } }
    }
    fun resolveName(uid: String, fallback: String): String {
        val live = usersById[uid]?.effectiveDisplayName()?.trim().orEmpty()
        return live.ifBlank { fallback.trim().ifBlank { uid.take(10) } }
    }

    var searchQuery by remember { mutableStateOf("") }
    var searchVisible by remember { mutableStateOf(false) }
    var filterTab by remember { mutableStateOf(GiftFilterTab.ACTIVE) }

    val activeCount = remember(giftTxs) { giftTxs.count { !it.refunded } }
    val returnedCount = remember(giftTxs) { giftTxs.count { it.refunded } }

    val filteredGifts = remember(giftTxs, searchQuery, filterTab, usersById) {
        val q = searchQuery.trim().lowercase()
        giftTxs.filter { tx ->
            val matchesTab = when (filterTab) {
                GiftFilterTab.ACTIVE -> !tx.refunded
                GiftFilterTab.RETURNED -> tx.refunded
                GiftFilterTab.ALL -> true
            }
            if (!matchesTab) return@filter false
            if (q.isEmpty()) return@filter true
            val sender = resolveName(tx.buyerId, tx.buyerName).lowercase()
            val recipient = resolveName(tx.creatorId, tx.creatorName).lowercase()
            val item = tx.giftItemTitle().lowercase()
            sender.contains(q) || recipient.contains(q) || item.contains(q) ||
                tx.buyerId.lowercase().contains(q) || tx.creatorId.lowercase().contains(q)
        }
    }

    val isBodyVisible = !collapsible || expanded
    val primaryBlue = MaterialTheme.colorScheme.primary
    val vox = VoxTheme.colors

    VoxChatBlockRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_gift_reversal_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .let { base ->
                        if (collapsible && onToggleExpanded != null) {
                            base
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onToggleExpanded)
                        } else {
                            base
                        }
                    }
                    .testTag("admin_gift_reversal_header"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = primaryBlue.copy(alpha = 0.12f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CardGiftcard,
                        contentDescription = "Active Gifts",
                        tint = primaryBlue,
                        modifier = Modifier
                            .padding(7.dp)
                            .size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Active Gifts",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Return accidental gifts to sender",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = primaryBlue.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "$activeCount active",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = primaryBlue,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                IconButton(
                    onClick = {
                        searchVisible = !searchVisible
                        if (!searchVisible) searchQuery = ""
                    }
                ) {
                    Icon(
                        imageVector = if (searchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = if (searchVisible) "Close gift search" else "Search gifts",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (collapsible && onToggleExpanded != null) {
                    Icon(
                        imageVector = if (isBodyVisible) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (isBodyVisible) "Collapse user gifts" else "Expand user gifts",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = isBodyVisible,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                val listState = rememberLazyListState()
                LaunchedEffect(filterTab, searchQuery) {
                    listState.scrollToItem(0)
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LazyColumn(
                        state = listState,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .testTag("admin_gift_list_${filterTab.name.lowercase()}")
                    ) {
                        if (searchVisible || searchQuery.isNotEmpty()) {
                            item(key = "gift_search_bar") {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it.take(60) },
                                    placeholder = { Text("Search sender, recipient, or gift...") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = "Search gifts",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { searchQuery = "" }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Clear search",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_gift_search_input")
                                )
                            }
                        }

                        item(key = "gift_filter_chips") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                GiftFilterTab.entries.forEach { tab ->
                                    val count = when (tab) {
                                        GiftFilterTab.ACTIVE -> activeCount
                                        GiftFilterTab.RETURNED -> returnedCount
                                        GiftFilterTab.ALL -> giftTxs.size
                                    }
                                    FilterChip(
                                        selected = filterTab == tab,
                                        onClick = { filterTab = tab },
                                        shape = RoundedCornerShape(999.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        label = {
                                            Text(
                                                text = "${tab.label} ($count)",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                            )
                                        },
                                        modifier = Modifier.testTag("admin_gift_filter_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        if (filteredGifts.isEmpty()) {
                            item(key = "gift_empty_state") {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = vox.subtleCardSurface,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = when {
                                            giftTxs.isEmpty() -> "No user-to-user gifts have been sent yet."
                                            searchQuery.isNotBlank() -> "No gifts match \"$searchQuery\"."
                                            filterTab == GiftFilterTab.ACTIVE -> "No active gifts waiting to be reversed."
                                            else -> "No returned gifts yet."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(
                                items = filteredGifts,
                                key = { idx, tx -> "${filterTab.name}_${idx}_${tx.id}" }
                            ) { _, tx ->
                                val senderName = resolveName(tx.buyerId, tx.buyerName)
                                val recipientName = resolveName(tx.creatorId, tx.creatorName)
                                val giftType = tx.typeEnum()
                                val itemTitle = tx.giftItemTitle()
                                val costLabel = when {
                                    tx.canRefundPointsToSender() -> "${tx.spentPointsAmount()} pts"
                                    tx.grossCents > 0L -> formatMonthlyRevenueUsd(tx.grossCents)
                                    else -> "Staff"
                                }
                                val accent = when (giftType) {
                                    PointTransactionType.GIFT_PRO_PASS -> ModAmber
                                    PointTransactionType.GIFT_PTT_MINUTES -> primaryBlue
                                    else -> SafetyEmerald
                                }
                                val itemIcon = when (giftType) {
                                    PointTransactionType.GIFT_PRO_PASS -> Icons.Rounded.WorkspacePremium
                                    PointTransactionType.GIFT_PTT_MINUTES -> Icons.Rounded.Radio
                                    else -> Icons.Rounded.PhoneInTalk
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = vox.subtleCardSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (tx.refunded) SafetyEmerald.copy(alpha = 0.35f) else vox.cardBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_gift_row_${tx.id}")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = itemIcon,
                                                contentDescription = null,
                                                tint = accent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = itemTitle,
                                                        style = MaterialTheme.typography.labelLarge.copy(
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    Surface(
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = accent.copy(alpha = 0.12f)
                                                    ) {
                                                        Text(
                                                            text = costLabel,
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold
                                                            ),
                                                            color = accent,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = "$senderName → $recipientName",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            if (!tx.refunded) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .clickable { onRequestReverseGift(tx) }
                                                        .testTag("admin_reverse_gift_${tx.id}")
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = primaryBlue
                                                    ) {
                                                        Text(
                                                            text = "Return",
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontSize = 11.5.sp,
                                                                fontWeight = FontWeight.Bold
                                                            ),
                                                            color = MaterialTheme.colorScheme.onPrimary,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        if (tx.refunded) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = SafetyEmerald.copy(alpha = 0.12f),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.CheckCircle,
                                                        contentDescription = "Returned",
                                                        tint = SafetyEmerald,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = "Returned to $senderName" +
                                                                tx.refundedByName.takeIf { it.isNotBlank() }?.let { " by $it" }.orEmpty(),
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = SafetyEmerald,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        if (tx.refundReason.isNotBlank()) {
                                                            Text(
                                                                text = tx.refundReason,
                                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                maxLines = 2,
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
                    if (listState.canScrollForward) {
                        Text(
                            text = "Scroll for more ↓",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Confirmation modal allowing an Admin or Support member to take a gift away from
 * the recipient and give it back to the original gifter (either refunding spent points
 * or transferring the pass / minute pack directly to the gifter).
 */
@Composable
fun AdminReverseGiftDialog(
    transaction: PointTransaction,
    allUsers: List<UserProfile>,
    onDismiss: () -> Unit,
    onConfirmReverse: (
        tx: PointTransaction,
        returnMode: GiftReturnMode,
        reason: String,
        onFinished: (Boolean) -> Unit
    ) -> Unit
) {
    val usersById = remember(allUsers) {
        allUsers.associateBy { it.userId.ifBlank { it.id } }
    }
    val senderName = remember(transaction, usersById) {
        usersById[transaction.buyerId]?.effectiveDisplayName()?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: transaction.buyerName.ifBlank { transaction.buyerId.take(10) }
    }
    val recipientName = remember(transaction, usersById) {
        usersById[transaction.creatorId]?.effectiveDisplayName()?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: transaction.creatorName.ifBlank { transaction.creatorId.take(10) }
    }
    val canRefundPts = transaction.canRefundPointsToSender()
    val spentPts = transaction.spentPointsAmount()
    val itemTitle = transaction.giftItemTitle()
    val packDetail = remember(transaction) {
        when (transaction.typeEnum()) {
            PointTransactionType.GIFT_PRO_PASS -> "30 days of VOX Pro Pass"
            PointTransactionType.GIFT_PTT_MINUTES,
            PointTransactionType.GIFT_VOICE_MINUTES -> {
                val pack = MinutePackType.fromRaw(transaction.postId)
                pack?.let { "${it.title} (${it.perkSummary})" } ?: itemTitle
            }
            else -> itemTitle
        }
    }

    var selectedMode by remember(transaction.id) {
        mutableStateOf(
            if (canRefundPts) GiftReturnMode.REFUND_POINTS else GiftReturnMode.TRANSFER_GIFT_TO_SENDER
        )
    }
    var reason by remember(transaction.id) {
        mutableStateOf("Accidental gift sent to wrong user")
    }
    var isSubmitting by remember(transaction.id) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Rounded.CardGiftcard,
                contentDescription = "Return Gift to Sender",
                tint = ModAmber
            )
        },
        title = {
            Text(
                text = "Return Gift to Sender",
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
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Gift: $packDetail",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Take away from: $recipientName",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = LiveCoral
                        )
                        Text(
                            text = "Give back to: $senderName",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = SafetyEmerald
                        )
                    }
                }

                Text(
                    text = "How should $senderName receive it back?",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (canRefundPts) {
                    GiftReturnModeOptionCard(
                        selected = selectedMode == GiftReturnMode.REFUND_POINTS,
                        title = "Return +$spentPts VOX Points (Recommended)",
                        subtitle = "Credits $spentPts pts back to $senderName so they can immediately re-gift to the right person.",
                        onClick = { if (!isSubmitting) selectedMode = GiftReturnMode.REFUND_POINTS },
                        modifier = Modifier.testTag("admin_reverse_gift_mode_points")
                    )
                }

                GiftReturnModeOptionCard(
                    selected = selectedMode == GiftReturnMode.TRANSFER_GIFT_TO_SENDER,
                    title = "Transfer $itemTitle to $senderName",
                    subtitle = "Removes $itemTitle from $recipientName and applies it directly to $senderName's account.",
                    onClick = { if (!isSubmitting) selectedMode = GiftReturnMode.TRANSFER_GIFT_TO_SENDER },
                    modifier = Modifier.testTag("admin_reverse_gift_mode_transfer")
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(180) },
                    label = { Text("Reason (logged to Staff Audit)") },
                    singleLine = false,
                    maxLines = 2,
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_reverse_gift_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isSubmitting) return@Button
                    isSubmitting = true
                    onConfirmReverse(transaction, selectedMode, reason.trim()) { ok ->
                        isSubmitting = false
                        if (ok) onDismiss()
                    }
                },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("admin_reverse_gift_confirm_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = if (isSubmitting) "Returning..." else "Return to Sender",
                    fontWeight = FontWeight.ExtraBold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSubmitting,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("admin_reverse_gift_cancel_button")
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun GiftReturnModeOptionCard(
    selected: Boolean,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) SafetyEmerald.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) SafetyEmerald else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RadioButton(
                selected = selected,
                onClick = onClick
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
