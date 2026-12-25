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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.billing.PlayBillingManager
import com.example.data.DirectoryEntry
import com.example.data.MinutePackCategory
import com.example.data.MinutePackType
import com.example.data.UserProfile
import com.example.ui.theme.VoxTheme
import com.example.ui.theme.contrastingForeground

data class MinutePackGiftTarget(
    val userId: String,
    val displayName: String,
    val handle: String = ""
)

class MinutePackGiftController(
    val onOpenGiftForUser: (MinutePackGiftTarget) -> Unit
)

val LocalMinutePackGiftController = compositionLocalOf<MinutePackGiftController?> { null }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MinutePacksStoreCard(
    userProfile: UserProfile?,
    isStaffFreePerks: Boolean,
    isProcessingWallet: Boolean,
    playBillingManager: PlayBillingManager? = null,
    onBuyWithPoints: (MinutePackType) -> Unit,
    onBuyWithPlay: (MinutePackType) -> Unit,
    onOpenGiftPack: (MinutePackType) -> Unit,
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    val scheme = MaterialTheme.colorScheme
    var selectedCategory by remember { mutableStateOf(MinutePackCategory.PTT) }
    val packs = if (selectedCategory == MinutePackCategory.PTT) {
        MinutePackType.pttPacks()
    } else {
        MinutePackType.voicePacks()
    }
    val bonusPttMin = userProfile?.bonusPttMinutesRemaining() ?: 0L
    val bonusVoiceMin = userProfile?.bonusVoiceMinutesRemaining() ?: 0L
    val tempColorRem = userProfile?.tempNameColorRemainingLabel().orEmpty()
    val tempVipRem = userProfile?.tempVipBadgeRemainingLabel().orEmpty()

    VipCardContainer(
        modifier = modifier.testTag("minute_packs_store_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            (if (selectedCategory == MinutePackCategory.PTT) scheme.primary else scheme.secondary)
                                .copy(alpha = 0.12f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (selectedCategory == MinutePackCategory.PTT) Icons.Rounded.Radio else Icons.Rounded.PhoneInTalk,
                        contentDescription = "PTT and Voice Minute Packs",
                        tint = if (selectedCategory == MinutePackCategory.PTT) scheme.primary else scheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PTT & Voice Minute Packs",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onSurface
                    )
                    Text(
                        text = "Top up anytime or gift minutes & 7-day perks.",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant
                    )
                }
            }

            if (bonusPttMin > 0L || bonusVoiceMin > 0L || tempColorRem.isNotBlank() || tempVipRem.isNotBlank()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (bonusPttMin > 0L) {
                        MinutePerkPill("Bonus PTT: ${bonusPttMin}m", scheme.primary)
                    }
                    if (bonusVoiceMin > 0L) {
                        MinutePerkPill("Bonus Voice: ${bonusVoiceMin}m", scheme.secondary)
                    }
                    if (tempColorRem.isNotBlank()) {
                        MinutePerkPill("Name Color: $tempColorRem", scheme.tertiary)
                    }
                    if (tempVipRem.isNotBlank()) {
                        MinutePerkPill("VIP Badge: $tempVipRem", scheme.primary)
                    }
                }
            }

            // Category switcher: PTT Minutes | Voice Call Minutes
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = vox.subtleCardSurface,
                border = BorderStroke(1.dp, vox.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val pttSelected = selectedCategory == MinutePackCategory.PTT
                    Surface(
                        onClick = { selectedCategory = MinutePackCategory.PTT },
                        shape = RoundedCornerShape(9.dp),
                        color = if (pttSelected) vox.cardSurface else Color.Transparent,
                        border = if (pttSelected) BorderStroke(1.dp, scheme.primary.copy(alpha = 0.35f)) else null,
                        shadowElevation = if (pttSelected && !vox.isDark) 1.dp else 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("store_tab_ptt_minutes")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Radio,
                                contentDescription = "PTT Minutes",
                                tint = if (pttSelected) scheme.primary else scheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "PTT Minutes",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (pttSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (pttSelected) scheme.onSurface else scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    val voiceSelected = selectedCategory == MinutePackCategory.VOICE
                    Surface(
                        onClick = { selectedCategory = MinutePackCategory.VOICE },
                        shape = RoundedCornerShape(9.dp),
                        color = if (voiceSelected) vox.cardSurface else Color.Transparent,
                        border = if (voiceSelected) BorderStroke(1.dp, scheme.secondary.copy(alpha = 0.35f)) else null,
                        shadowElevation = if (voiceSelected && !vox.isDark) 1.dp else 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("store_tab_voice_minutes")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhoneInTalk,
                                contentDescription = "Voice Call Minutes",
                                tint = if (voiceSelected) scheme.secondary else scheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Voice Minutes",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (voiceSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (voiceSelected) scheme.onSurface else scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Pack cards — dynamically matched to active theme
            packs.forEach { pack ->
                val isFeatured = pack == MinutePackType.PTT_500_VIP || pack == MinutePackType.VOICE_500_COLOR
                val accent = when {
                    isFeatured -> scheme.primary
                    pack.category == MinutePackCategory.PTT -> scheme.primary
                    else -> scheme.secondary
                }
                val accentFg = accent.contrastingForeground()
                val cardBg = if (isFeatured) {
                    scheme.primaryContainer.copy(alpha = if (vox.isDark) 0.42f else 0.55f)
                } else {
                    vox.subtleCardSurface
                }
                val cardBorderColor = if (isFeatured) {
                    accent.copy(alpha = 0.65f)
                } else {
                    vox.cardBorder
                }
                val playPrice = playBillingManager?.formattedPriceForMinutePack(pack) ?: pack.priceLabel
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cardBg,
                    border = BorderStroke(if (isFeatured) 1.5.dp else 1.dp, cardBorderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("minute_pack_card_${pack.name.lowercase()}")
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = pack.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = scheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isFeatured) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = accent
                                        ) {
                                            Text(
                                                text = "Best Value",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp
                                                ),
                                                color = accentFg,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = pack.perkSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = scheme.primaryContainer,
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.40f))
                            ) {
                                Text(
                                    text = playPrice,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = scheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Compact Buy with Points button (accessible 48.dp touch target, sleek 36.dp visual height)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (!isProcessingWallet) accent else accent.copy(alpha = 0.45f))
                                    .clickable(enabled = !isProcessingWallet) { onBuyWithPoints(pack) }
                                    .padding(horizontal = 10.dp)
                                    .testTag("buy_minute_pack_points_${pack.name.lowercase()}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ShoppingBag,
                                        contentDescription = null,
                                        tint = accentFg,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (isStaffFreePerks) "Unlock (Staff)" else "Buy (${pack.pointsCost} pts)",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = accentFg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(vox.cardSurface)
                                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                    .clickable(enabled = !isProcessingWallet) { onBuyWithPlay(pack) }
                                    .padding(horizontal = 10.dp)
                                    .testTag("buy_minute_pack_play_${pack.name.lowercase()}")
                            ) {
                                Text(
                                    text = "Pay $playPrice",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = accent,
                                    maxLines = 1
                                )
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(scheme.primaryContainer.copy(alpha = 0.65f))
                                    .border(1.dp, accent.copy(alpha = 0.40f), RoundedCornerShape(10.dp))
                                    .clickable(enabled = !isProcessingWallet) { onOpenGiftPack(pack) }
                                    .testTag("gift_minute_pack_${pack.name.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CardGiftcard,
                                    contentDescription = "Gift ${pack.title}",
                                    tint = scheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MinutePerkPill(label: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.40f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = accent,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun GiftMinutePackDialog(
    currentUserId: String,
    preselectedTarget: MinutePackGiftTarget?,
    initialPack: MinutePackType = MinutePackType.PTT_100,
    directoryEntries: List<DirectoryEntry>,
    userPointsBalance: Long,
    isStaffFreePerks: Boolean,
    isProcessingWallet: Boolean,
    playBillingManager: PlayBillingManager? = null,
    onDismiss: () -> Unit,
    onGiftWithPoints: (targetUserId: String, targetName: String, pack: MinutePackType) -> Unit,
    onGiftWithPlay: (targetUserId: String, targetName: String, pack: MinutePackType) -> Unit
) {
    val vox = VoxTheme.colors
    val popup = VoxTheme.popupStyle
    val scheme = MaterialTheme.colorScheme
    var selectedTarget by remember(preselectedTarget) { mutableStateOf(preselectedTarget) }
    var selectedCategory by remember(initialPack) { mutableStateOf(initialPack.category) }
    var selectedPack by remember(initialPack) { mutableStateOf(initialPack) }
    var searchQuery by remember { mutableStateOf("") }

    val availableRecipients = remember(directoryEntries, currentUserId, searchQuery) {
        val q = searchQuery.trim().lowercase()
        directoryEntries
            .filter { it.userId.isNotBlank() && it.userId != currentUserId }
            .filter { entry ->
                q.isBlank() ||
                    entry.effectiveDisplayName().lowercase().contains(q) ||
                    entry.handle.lowercase().contains(q)
            }
            .sortedBy { it.effectiveDisplayName().lowercase() }
    }
    val packs = if (selectedCategory == MinutePackCategory.PTT) {
        MinutePackType.pttPacks()
    } else {
        MinutePackType.voicePacks()
    }
    val playPrice = playBillingManager?.formattedPriceForMinutePack(selectedPack) ?: selectedPack.priceLabel
    val canGiftNow = selectedTarget != null && !isProcessingWallet

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        EnableVolumeDownPttInDialog()
        Surface(
            shape = popup.dialogShape,
            color = popup.surfaceColor(vox),
            tonalElevation = if (popup.useGlassSurface) 2.dp else 4.dp,
            shadowElevation = popup.shadowElevation,
            border = popup.borderStroke(vox, accent = scheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .heightIn(max = 560.dp)
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .testTag("gift_minute_pack_dialog")
        ) {
            VoxLayoutAccentFrame(accentColor = scheme.primary) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Compact pinned header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(vox.subtleCardSurface.copy(alpha = 0.72f))
                            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CardGiftcard,
                                contentDescription = "Gift Minute Pack",
                                tint = scheme.primary,
                                modifier = Modifier.size(21.dp)
                            )
                            Column {
                                Text(
                                    text = selectedTarget?.let { "Gift to ${it.displayName}" } ?: "Gift Minute Pack",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isStaffFreePerks) "Staff Perk: Free gifting" else "Balance: $userPointsBalance pts",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("gift_minute_pack_close")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close gift dialog",
                                tint = scheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(color = vox.cardBorder.copy(alpha = 0.75f))

                    // Scrollable middle content so bottom buttons are always visible
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Recipient picker with dedicated scrollable username list
                        if (preselectedTarget == null) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search username to gift") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("gift_minute_pack_search_input")
                            )

                            if (selectedTarget != null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = scheme.primaryContainer,
                                    border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Selected: ${selectedTarget!!.displayName}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = scheme.onPrimaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = scheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = vox.subtleCardSurface,
                                border = BorderStroke(1.dp, vox.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (availableRecipients.isEmpty()) {
                                    Text(
                                        text = "No matching members found.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                } else {
                                    LazyColumn(
                                        contentPadding = PaddingValues(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 152.dp)
                                            .testTag("gift_recipients_scrollable_list")
                                    ) {
                                        items(
                                            items = availableRecipients,
                                            key = { it.userId }
                                        ) { entry ->
                                            val isChosen = selectedTarget?.userId == entry.userId
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (isChosen) {
                                                    scheme.primaryContainer
                                                } else {
                                                    vox.cardSurface
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .clickable {
                                                        selectedTarget = MinutePackGiftTarget(
                                                            userId = entry.userId,
                                                            displayName = entry.effectiveDisplayName(),
                                                            handle = entry.handle
                                                        )
                                                    }
                                                    .testTag("gift_recipient_row_${entry.userId}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = entry.effectiveDisplayName(),
                                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                            color = if (isChosen) scheme.onPrimaryContainer else scheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        if (entry.handle.isNotBlank()) {
                                                            Text(
                                                                text = "@${entry.handle}",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = scheme.onSurfaceVariant,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                    if (isChosen) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.CheckCircle,
                                                            contentDescription = "Selected recipient",
                                                            tint = scheme.primary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Category tabs (theme-matched)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val isPtt = selectedCategory == MinutePackCategory.PTT
                            Surface(
                                onClick = {
                                    selectedCategory = MinutePackCategory.PTT
                                    if (selectedPack.category != MinutePackCategory.PTT) {
                                        selectedPack = MinutePackType.PTT_100
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isPtt) scheme.primary else vox.subtleCardSurface,
                                border = if (isPtt) null else BorderStroke(1.dp, vox.cardBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("gift_tab_ptt")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Radio,
                                        contentDescription = null,
                                        tint = if (isPtt) scheme.onPrimary else scheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "PTT Minutes",
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isPtt) scheme.onPrimary else scheme.onSurface,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
                                }
                            }
                            val isVoice = selectedCategory == MinutePackCategory.VOICE
                            Surface(
                                onClick = {
                                    selectedCategory = MinutePackCategory.VOICE
                                    if (selectedPack.category != MinutePackCategory.VOICE) {
                                        selectedPack = MinutePackType.VOICE_100
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isVoice) scheme.primary else vox.subtleCardSurface,
                                border = if (isVoice) null else BorderStroke(1.dp, vox.cardBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("gift_tab_voice")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PhoneInTalk,
                                        contentDescription = null,
                                        tint = if (isVoice) scheme.onPrimary else scheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "Voice Minutes",
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isVoice) scheme.onPrimary else scheme.onSurface,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Compact pack choices (theme-matched)
                        packs.forEach { pack ->
                            val chosen = selectedPack == pack
                            val accent = if (pack.category == MinutePackCategory.PTT) scheme.primary else scheme.secondary
                            Surface(
                                onClick = { selectedPack = pack },
                                shape = RoundedCornerShape(12.dp),
                                color = if (chosen) scheme.primaryContainer else vox.subtleCardSurface,
                                border = BorderStroke(
                                    if (chosen) 2.dp else 1.dp,
                                    if (chosen) accent else vox.cardBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("gift_pack_option_${pack.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pack.title,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                            color = if (chosen) scheme.onPrimaryContainer else scheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = pack.perkSummary,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = scheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = pack.priceLabel,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = accent
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = vox.cardBorder.copy(alpha = 0.75f))

                    // Pinned bottom action buttons (theme-matched)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val t = selectedTarget ?: return@Button
                                onGiftWithPoints(t.userId, t.displayName, selectedPack)
                            },
                            enabled = canGiftNow,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = scheme.primary,
                                contentColor = scheme.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("confirm_gift_minute_pack_points")
                        ) {
                            Icon(Icons.Rounded.CardGiftcard, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (isStaffFreePerks) "Gift (Free)" else "Gift (${selectedPack.pointsCost} pts)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val t = selectedTarget ?: return@OutlinedButton
                                onGiftWithPlay(t.userId, t.displayName, selectedPack)
                            },
                            enabled = canGiftNow,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("confirm_gift_minute_pack_play")
                        ) {
                            Text(
                                text = "Pay $playPrice",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
