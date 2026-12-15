package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.KeyboardVoice
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VoiceOverOff
import androidx.compose.material3.AlertDialog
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
import com.example.data.DirectThread
import com.example.data.DirectoryEntry
import com.example.data.StaffTier
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.VoxTheme

/**
 * Popup menu and action confirmation dialogs shown when long-pressing a Private DM row
 * in the main Chats list.
 */
@Composable
fun DirectThreadLongPressDialog(
    thread: DirectThread,
    currentUserId: String,
    isAppAdmin: Boolean,
    myStaffTier: StaffTier = if (isAppAdmin) StaffTier.ADMIN else StaffTier.USER,
    activePttThreadId: String?,
    directoryByUid: Map<String, DirectoryEntry> = emptyMap(),
    isVoiceCallActiveOnThread: Boolean = false,
    isAnyPttOrVoiceCallLive: Boolean = false,
    isSelectedForVolumeDownVtt: Boolean = false,
    isVolVttBannerHidden: Boolean = false,
    isSelectedForVolumeDownVoiceNote: Boolean = false,
    isVolVoiceNoteBannerHidden: Boolean = false,
    isAlwaysPttSelected: Boolean = false,
    alwaysPttCount: Int = 0,
    alwaysPttMaxLimit: Int = 1,
    onStartVoiceCall: () -> Unit = {},
    onToggleVolumeDownVttTarget: () -> Unit = {},
    onToggleVolVttBannerHidden: () -> Unit = {},
    onToggleVolumeDownVoiceNoteTarget: () -> Unit = {},
    onToggleVolVoiceNoteBannerHidden: () -> Unit = {},
    onToggleAlwaysPtt: () -> Unit = {},
    onDismiss: () -> Unit,
    onAddUserToGroup: () -> Unit,
    onRemoveUser: () -> Unit,
    onRemoveDm: () -> Unit,
    onConnectPtt: () -> Unit,
    onDisconnectPtt: () -> Unit
) {
    val liveNamesByUid = LocalLiveDisplayNamesByUserId.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val giftController = LocalMinutePackGiftController.current
    val isOfficial = thread.voxOfficial
    val otherUid = thread.otherUserId(currentUserId)
    val baseOtherName = if (!thread.isGroup && !isOfficial && otherUid.isNotBlank()) {
        liveNamesByUid[otherUid]?.trim()?.takeIf { it.isNotBlank() } ?: thread.otherName(currentUserId)
    } else {
        thread.otherName(currentUserId)
    }
    val resolvedOtherName = if (!thread.isGroup && !isOfficial && otherUid.isNotBlank()) {
        com.example.notifications.FriendCustomizationPrefs.resolveDisplayName(
            context = context,
            friendUserId = otherUid,
            fallbackName = baseOtherName
        )
    } else {
        baseOtherName
    }
    val title = if (!thread.isGroup && !isOfficial) {
        resolvedOtherName.ifBlank { thread.displayTitle(currentUserId) }
    } else {
        thread.displayTitle(currentUserId)
    }
    val pttEnabledForMe = thread.isPttEnabledFor(currentUserId)
    val pttLiveConnected = activePttThreadId == thread.id
    val effectiveStaffTier = if (isAppAdmin) StaffTier.ADMIN else myStaffTier
    val removableGroupMembers = remember(
        thread.isGroup,
        thread.participantIds,
        thread.companyOwnerId,
        thread.groupAdminId,
        thread.invitedByUserId,
        currentUserId,
        effectiveStaffTier,
        directoryByUid
    ) {
        if (!thread.isGroup) {
            emptyList()
        } else {
            thread.participantIds.filter { uid ->
                val memberTier = directoryByUid[uid]?.tierEnum() ?: StaffTier.USER
                thread.canRemoveMember(
                    actorUid = currentUserId,
                    targetUid = uid,
                    actorTier = effectiveStaffTier,
                    targetTier = memberTier
                )
            }
        }
    }
    val canRemoveGroupUser = thread.isGroup && removableGroupMembers.isNotEmpty()
    val removeUserSubtitle = when {
        canRemoveGroupUser && effectiveStaffTier == StaffTier.ADMIN ->
            "Admin: remove any user from this group"
        canRemoveGroupUser && effectiveStaffTier == StaffTier.SUPPORT ->
            "Staff: remove a user (admins protected)"
        canRemoveGroupUser && thread.isGroupAdmin(currentUserId) ->
            "Remove a member from this group"
        canRemoveGroupUser ->
            "Remove a user you invited (${removableGroupMembers.size})"
        !thread.isGroup ->
            "Available for group DMs"
        effectiveStaffTier == StaffTier.SUPPORT ->
            "No removable users (staff cannot remove admins)"
        else ->
            "Only admins, staff, group starter, or inviter can remove users"
    }
    val canReplyInThread = !isOfficial &&
        !thread.hasAnyBlock() &&
        !thread.isUserKicked(currentUserId) &&
        !(thread.isGroup && (thread.isMutedInGroup(currentUserId) || thread.isBannedInGroup(currentUserId) || thread.isBouncedInGroup(currentUserId)))

    val giftableUsers = remember(
        thread.participantIds,
        thread.participantNamesById,
        otherUid,
        currentUserId,
        directoryByUid,
        liveNamesByUid
    ) {
        val uids = buildList {
            thread.participantIds.forEach { uid ->
                if (uid.isNotBlank() && uid != currentUserId && !contains(uid)) add(uid)
            }
            if (isEmpty() && !thread.isGroup && otherUid.isNotBlank() && otherUid != currentUserId) {
                add(otherUid)
            }
        }
        uids.map { uid ->
            val entry = directoryByUid[uid]
            val fallbackName = entry?.effectiveDisplayName()?.ifBlank { null }
                ?: liveNamesByUid[uid]?.trim()?.takeIf { it.isNotBlank() }
                ?: thread.participantNamesById[uid]?.ifBlank { null }
                ?: if (!thread.isGroup && uid == otherUid) thread.otherName(currentUserId) else null
                ?: "Member"
            val displayName = com.example.notifications.FriendCustomizationPrefs.resolveDisplayName(
                context = context,
                friendUserId = uid,
                fallbackName = fallbackName
            ).ifBlank { fallbackName }
            Triple(uid, displayName, entry)
        }
    }

    var showGiftUserPicker by remember(thread.id) { mutableStateOf(false) }

    if (showGiftUserPicker && giftController != null && giftableUsers.size > 1) {
        VoxCompactDialog(
            onDismissRequest = { showGiftUserPicker = false },
            maxWidth = 344.dp,
            accentBorderColor = ModAmber,
            modifier = Modifier.testTag("dm_longpress_gift_user_picker_dialog")
        ) {
            VoxCompactDialogHeader(
                title = "Gift User",
                subtitle = "Select a member in $title",
                icon = Icons.Rounded.CardGiftcard,
                accentColor = ModAmber,
                onDismiss = { showGiftUserPicker = false }
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                giftableUsers.forEach { (uid, memberName, entry) ->
                    val tier = entry?.tierEnum() ?: StaffTier.USER
                    val colorHex = entry?.avatarColorHex?.ifBlank { null } ?: "#0088FF"
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                showGiftUserPicker = false
                                onDismiss()
                                giftController.onOpenGiftForUser(
                                    MinutePackGiftTarget(
                                        userId = uid,
                                        displayName = memberName,
                                        handle = entry?.handle.orEmpty()
                                    )
                                )
                            }
                            .testTag("dm_longpress_gift_member_$uid")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SpeakingAvatarCircle(
                                displayName = memberName,
                                colorHex = colorHex,
                                speakingLevel = 0f,
                                micActive = false,
                                size = 32.dp,
                                photoBase64 = entry?.photoBase64.orEmpty(),
                                userId = uid
                            )
                            Spacer(modifier = Modifier.width(9.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = memberName,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = usernameColor(tier, userId = uid),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (tier != StaffTier.ADMIN && !entry?.handle.isNullOrBlank()) {
                                    Text(
                                        text = "@${entry?.handle}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(ModAmber.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CardGiftcard,
                                    contentDescription = "Gift $memberName",
                                    tint = ModAmber,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
            VoxCompactDialogFooter(
                dismissLabel = "Back",
                dismissTestTag = "dm_longpress_gift_picker_cancel",
                onDismiss = { showGiftUserPicker = false }
            )
        }
        return
    }

    val subtitleText = when {
        isOfficial -> "Official VOX Announcements"
        isVoiceCallActiveOnThread -> "Voice Call Active"
        pttLiveConnected -> "Live PTT Connected"
        thread.isGroup -> "Group · ${thread.participantIds.size} members"
        else -> "Direct Message"
    }
    val subtitleColor = when {
        isOfficial -> SnapBlue
        isVoiceCallActiveOnThread || pttLiveConnected -> SafetyEmerald
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        EnableVolumeDownPttInDialog()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(start = 18.dp, end = 18.dp, top = 72.dp, bottom = 24.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            val vox = VoxTheme.colors
            val popup = VoxTheme.popupStyle
            Surface(
                shape = popup.dialogShape,
                color = popup.surfaceColor(vox),
                tonalElevation = if (popup.useGlassSurface) 2.dp else 6.dp,
                shadowElevation = popup.shadowElevation,
                border = popup.borderStroke(vox),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 332.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("dm_longpress_options_dialog")
            ) {
                VoxLayoutAccentFrame {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    // Slim Executive Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.72f))
                            .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        when {
                            isOfficial -> {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(SnapBlue.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = "Official VOX",
                                        tint = SnapBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            thread.isGroup -> {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Groups,
                                        contentDescription = "Group conversation",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            else -> {
                                SpeakingAvatarCircle(
                                    displayName = title,
                                    colorHex = thread.otherColorHex(currentUserId).ifBlank { "#0088FF" },
                                    speakingLevel = 0f,
                                    micActive = pttLiveConnected || isVoiceCallActiveOnThread,
                                    size = 34.dp,
                                    photoBase64 = directoryByUid[otherUid]?.photoBase64.orEmpty(),
                                    userId = otherUid
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = if (pttLiveConnected || isVoiceCallActiveOnThread) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = subtitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("dm_longpress_cancel")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close DM options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!isOfficial) {
                            // 1. Call
                            LongPressOptionRow(
                                icon = Icons.Rounded.Call,
                                title = "Call",
                                subtitle = if (isVoiceCallActiveOnThread) "Voice call active · Tap to open" else "Start a voice call",
                                tint = SafetyEmerald,
                                badge = if (isVoiceCallActiveOnThread) "LIVE" else null,
                                highlighted = isVoiceCallActiveOnThread,
                                enabled = canReplyInThread,
                                tag = "dm_longpress_call",
                                onClick = onStartVoiceCall
                            )

                            // 2. PTT
                            LongPressOptionRow(
                                icon = Icons.Rounded.RecordVoiceOver,
                                title = "PTT",
                                subtitle = when {
                                    pttLiveConnected -> "Live PTT session active"
                                    pttEnabledForMe -> "PTT ready · Tap to connect"
                                    else -> "Start a PTT session"
                                },
                                tint = if (pttLiveConnected) SafetyEmerald else SnapBlue,
                                badge = if (pttLiveConnected && !pttEnabledForMe) "LIVE" else null,
                                highlighted = pttLiveConnected || pttEnabledForMe,
                                enabled = canReplyInThread,
                                tag = "dm_longpress_connect_ptt",
                                trailingAction = if (pttLiveConnected || pttEnabledForMe) {
                                    {
                                        Surface(
                                            onClick = onDisconnectPtt,
                                            shape = RoundedCornerShape(7.dp),
                                            color = LiveCoral.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.4f)),
                                            modifier = Modifier.testTag("dm_longpress_disconnect_ptt")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.VoiceOverOff,
                                                    contentDescription = "Disconnect PTT",
                                                    tint = LiveCoral,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = "End",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = LiveCoral
                                                )
                                            }
                                        }
                                    }
                                } else null,
                                onClick = onConnectPtt
                            )

                            // 2b. Always PTT (above Vol-Voice-To-Text: auto-connects PTT when anyone in this DM/group hits PTT Live)
                            val alwaysPttLimitReached = !isAlwaysPttSelected && alwaysPttCount >= alwaysPttMaxLimit
                            LongPressOptionRow(
                                icon = Icons.Rounded.AllInclusive,
                                title = "Always PTT",
                                subtitle = when {
                                    isAlwaysPttSelected ->
                                        "Active ($alwaysPttCount/$alwaysPttMaxLimit) · Auto-connects on PTT Live"
                                    alwaysPttLimitReached ->
                                        "Limit reached ($alwaysPttCount/$alwaysPttMaxLimit) · Tap for tier details"
                                    else ->
                                        "Auto-connect PTT when anyone hits PTT Live ($alwaysPttCount/$alwaysPttMaxLimit)"
                                },
                                tint = when {
                                    isAlwaysPttSelected -> SafetyEmerald
                                    alwaysPttLimitReached -> ModAmber
                                    else -> SnapBlue
                                },
                                badge = if (isAlwaysPttSelected) "ALWAYS" else "$alwaysPttCount/$alwaysPttMaxLimit",
                                highlighted = isAlwaysPttSelected,
                                enabled = canReplyInThread,
                                tag = "dm_longpress_always_ptt",
                                onClick = onToggleAlwaysPtt
                            )

                            // 3. Vol-Voice-To-Text (hidden while any PTT or Voice Call session is active)
                            if (canReplyInThread && !isAnyPttOrVoiceCallLive) {
                                LongPressOptionRow(
                                    icon = Icons.Rounded.KeyboardVoice,
                                    title = "Vol-Voice-To-Text",
                                    subtitle = if (isSelectedForVolumeDownVtt) {
                                        "Active · Tap to unselect"
                                    } else {
                                        "Hold Volume Down to dictate into this DM"
                                    },
                                    tint = if (isSelectedForVolumeDownVtt) SafetyEmerald else SnapBlue,
                                    badge = if (isSelectedForVolumeDownVtt) null else "VOL-",
                                    highlighted = isSelectedForVolumeDownVtt,
                                    tag = "dm_longpress_volume_vtt_target",
                                    trailingAction = if (isSelectedForVolumeDownVtt) {
                                        {
                                            Surface(
                                                onClick = onToggleVolVttBannerHidden,
                                                shape = RoundedCornerShape(7.dp),
                                                color = SnapBlue.copy(alpha = 0.14f),
                                                border = BorderStroke(1.dp, SnapBlue.copy(alpha = 0.38f)),
                                                modifier = Modifier.testTag("dm_longpress_toggle_vol_vtt_banner")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isVolVttBannerHidden) {
                                                            Icons.Rounded.Visibility
                                                        } else {
                                                            Icons.Rounded.VisibilityOff
                                                        },
                                                        contentDescription = if (isVolVttBannerHidden) "Show banner" else "Hide banner",
                                                        tint = SnapBlue,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = if (isVolVttBannerHidden) "Show" else "Hide",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = SnapBlue
                                                    )
                                                }
                                            }
                                        }
                                    } else null,
                                    onClick = onToggleVolumeDownVttTarget
                                )

                                // 3b. Voice Notes (directly below Vol-Voice-To-Text; pins all Volume Down presses to create voice notes for this DM)
                                LongPressOptionRow(
                                    icon = Icons.Rounded.Mic,
                                    title = "Voice Notes",
                                    subtitle = if (isSelectedForVolumeDownVoiceNote) {
                                        "Active · Vol Down sends voice notes · Tap to unselect"
                                    } else {
                                        "Hold Volume Down to send voice notes to this DM"
                                    },
                                    tint = if (isSelectedForVolumeDownVoiceNote) SafetyEmerald else LiveCoral,
                                    badge = if (isSelectedForVolumeDownVoiceNote) null else "VOL-",
                                    highlighted = isSelectedForVolumeDownVoiceNote,
                                    tag = "dm_longpress_volume_voice_note_target",
                                    trailingAction = if (isSelectedForVolumeDownVoiceNote) {
                                        {
                                            Surface(
                                                onClick = onToggleVolVoiceNoteBannerHidden,
                                                shape = RoundedCornerShape(7.dp),
                                                color = LiveCoral.copy(alpha = 0.14f),
                                                border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.38f)),
                                                modifier = Modifier.testTag("dm_longpress_toggle_vol_voice_note_banner")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isVolVoiceNoteBannerHidden) {
                                                            Icons.Rounded.Visibility
                                                        } else {
                                                            Icons.Rounded.VisibilityOff
                                                        },
                                                        contentDescription = if (isVolVoiceNoteBannerHidden) "Show banner" else "Hide banner",
                                                        tint = LiveCoral,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = if (isVolVoiceNoteBannerHidden) "Show" else "Hide",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = LiveCoral
                                                    )
                                                }
                                            }
                                        }
                                    } else null,
                                    onClick = onToggleVolumeDownVoiceNoteTarget
                                )
                            }

                            // 4. Add
                            LongPressOptionRow(
                                icon = Icons.Rounded.GroupAdd,
                                title = "Add",
                                subtitle = if (thread.isGroup) "Add a user to this group" else "Add a user to this DM",
                                tint = SnapBlue,
                                tag = "dm_longpress_add_user",
                                onClick = onAddUserToGroup
                            )

                            // 5. Remove User (Admins, Staff on non-Admins, group starter, or inviter)
                            LongPressOptionRow(
                                icon = Icons.Rounded.PersonRemove,
                                title = "Remove User",
                                subtitle = removeUserSubtitle,
                                tint = ModAmber,
                                enabled = canRemoveGroupUser,
                                tag = "dm_longpress_remove_user",
                                onClick = onRemoveUser
                            )

                            // 6. Gift User (if multiple users in group, opens member picker)
                            if (giftController != null && giftableUsers.isNotEmpty()) {
                                LongPressOptionRow(
                                    icon = Icons.Rounded.CardGiftcard,
                                    title = "Gift User",
                                    subtitle = if (giftableUsers.size > 1) {
                                        "Choose who to gift (${giftableUsers.size} members)"
                                    } else {
                                        "Gift ${giftableUsers.first().second}"
                                    },
                                    tint = ModAmber,
                                    tag = "dm_longpress_gift_user",
                                    onClick = {
                                        if (giftableUsers.size == 1) {
                                            val (uid, name, entry) = giftableUsers.first()
                                            onDismiss()
                                            giftController.onOpenGiftForUser(
                                                MinutePackGiftTarget(
                                                    userId = uid,
                                                    displayName = name,
                                                    handle = entry?.handle.orEmpty()
                                                )
                                            )
                                        } else {
                                            showGiftUserPicker = true
                                        }
                                    }
                                )
                            }

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }

                        // Subtle inbox removal action
                        LongPressOptionRow(
                            icon = Icons.Rounded.DeleteOutline,
                            title = if (thread.isGroup && !thread.isGroupAdmin(currentUserId) && !isAppAdmin) {
                                "Leave & Remove DM"
                            } else {
                                "Remove DM"
                            },
                            tint = LiveCoral,
                            destructive = true,
                            tag = "dm_longpress_remove_dm",
                            onClick = onRemoveDm
                        )
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun LongPressOptionRow(
    icon: ImageVector,
    title: String,
    tint: Color,
    tag: String,
    subtitle: String? = null,
    enabled: Boolean = true,
    badge: String? = null,
    highlighted: Boolean = false,
    destructive: Boolean = false,
    trailingAction: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val contentAlpha = if (enabled) 1f else 0.42f
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = when {
            destructive -> tint.copy(alpha = 0.07f)
            highlighted -> tint.copy(alpha = 0.13f)
            else -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = if (enabled) 0.9f else 0.45f)
        },
        border = BorderStroke(
            width = if (highlighted) 1.15.dp else 1.dp,
            color = when {
                destructive -> tint.copy(alpha = 0.28f)
                highlighted -> tint.copy(alpha = 0.5f)
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(tint.copy(alpha = 0.14f * contentAlpha)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = tint.copy(alpha = contentAlpha),
                    modifier = Modifier.size(15.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (destructive) tint else MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailingAction != null) {
                trailingAction()
            } else if (!badge.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = tint.copy(alpha = 0.14f),
                    border = BorderStroke(0.8.dp, tint.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = tint,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AddUserToDirectThreadDialog(
    thread: DirectThread,
    currentUserId: String,
    directoryUsers: List<DirectoryEntry>,
    onDismiss: () -> Unit,
    onSelectUser: (DirectoryEntry) -> Unit
) {
    var query by remember(thread.id) { mutableStateOf("") }
    val candidates = remember(directoryUsers, thread.participantIds, query) {
        val q = query.trim()
        directoryUsers.filter { entry ->
            !thread.participantIds.contains(entry.userId) &&
                (q.isEmpty() ||
                    entry.effectiveDisplayName().contains(q, ignoreCase = true) ||
                    entry.displayName.contains(q, ignoreCase = true) ||
                    (entry.tierEnum() != StaffTier.ADMIN && entry.handle.contains(q, ignoreCase = true)))
        }
    }

    val liveThreadTitle = run {
        val _live = LocalLiveDisplayNamesByUserId.current
        thread.displayTitle(currentUserId)
    }

    VoxCompactDialog(
        onDismissRequest = onDismiss,
        maxWidth = 352.dp,
        modifier = Modifier.testTag("dm_longpress_add_user_dialog")
    ) {
        VoxCompactDialogHeader(
            title = if (thread.isGroup) "Add User to Group" else "Add User to DM",
            subtitle = "Add someone to $liveThreadTitle",
            icon = Icons.Rounded.GroupAdd,
            accentColor = SnapBlue,
            onDismiss = onDismiss
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it.take(40) },
                placeholder = { Text("Search people to add…", fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(17.dp)) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dm_longpress_add_user_search")
            )

            if (candidates.isEmpty()) {
                Text(
                    text = "No matching users available to add.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 250.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    candidates.forEach { candidate ->
                        val tier = candidate.tierEnum()
                        val label = candidate.effectiveDisplayName()
                            .ifBlank { candidate.displayName }
                            .ifBlank {
                                candidate.handle.takeIf { it.isNotBlank() }?.let { "@$it" } ?: "VOX Member"
                            }
                        Surface(
                            shape = RoundedCornerShape(11.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .clickable { onSelectUser(candidate) }
                                .testTag("dm_longpress_add_candidate_${candidate.userId}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SpeakingAvatarCircle(
                                    displayName = label,
                                    colorHex = candidate.avatarColorHex,
                                    speakingLevel = 0f,
                                    micActive = false,
                                    size = 32.dp,
                                    photoBase64 = candidate.photoBase64,
                                    userId = candidate.userId
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = usernameColor(tier, userId = candidate.userId),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (tier != StaffTier.ADMIN && candidate.handle.isNotBlank()) {
                                        Text(
                                            text = "@${candidate.handle}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Rounded.GroupAdd,
                                    contentDescription = "Add $label",
                                    tint = SnapBlue,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        VoxCompactDialogFooter(
            dismissLabel = "Cancel",
            dismissTestTag = "dm_longpress_add_user_cancel",
            onDismiss = onDismiss
        )
    }
}

@Composable
fun RemoveUserFromDirectThreadDialog(
    thread: DirectThread,
    currentUserId: String,
    directoryByUid: Map<String, DirectoryEntry>,
    myStaffTier: StaffTier = StaffTier.USER,
    onDismiss: () -> Unit,
    onConfirmRemoveUser: (targetUserId: String, targetName: String) -> Unit
) {
    if (!thread.isGroup) {
        val otherUid = thread.otherUserId(currentUserId)
        val otherName = directoryByUid[otherUid]?.effectiveDisplayName()?.ifBlank { null }
            ?: thread.otherName(currentUserId)
        VoxCompactDialog(
            onDismissRequest = onDismiss,
            maxWidth = 340.dp,
            accentBorderColor = LiveCoral,
            modifier = Modifier.testTag("dm_longpress_remove_user_dialog")
        ) {
            VoxCompactDialogHeader(
                title = "Remove $otherName?",
                subtitle = "Private DM member removal",
                icon = Icons.Rounded.PersonRemove,
                accentColor = LiveCoral,
                onDismiss = onDismiss
            )
            Text(
                text = "Remove $otherName from this private DM? They will no longer be able to send messages or use PTT in this conversation.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            )
            VoxCompactDialogFooter(
                dismissLabel = "Cancel",
                dismissTestTag = "dm_longpress_remove_user_cancel",
                onDismiss = onDismiss,
                confirmLabel = "Remove User",
                confirmContainerColor = LiveCoral,
                confirmContentColor = Color.White,
                confirmTestTag = "dm_longpress_remove_user_confirm",
                onConfirm = { onConfirmRemoveUser(otherUid, otherName) }
            )
        }
        return
    }

    val removableMembers = remember(
        thread.participantIds,
        thread.companyOwnerId,
        thread.creatorId,
        thread.hostId,
        thread.groupAdminId,
        thread.invitedByUserId,
        currentUserId,
        myStaffTier,
        directoryByUid
    ) {
        thread.participantIds.filter { uid ->
            val memberTier = directoryByUid[uid]?.tierEnum() ?: StaffTier.USER
            thread.canRemoveMember(
                actorUid = currentUserId,
                targetUid = uid,
                actorTier = myStaffTier,
                targetTier = memberTier
            )
        }
    }
    var pendingConfirmTarget by remember(thread.id) { mutableStateOf<Pair<String, String>?>(null) }

    val confirmTarget = pendingConfirmTarget
    if (confirmTarget != null) {
        val (targetUid, targetName) = confirmTarget
        VoxCompactDialog(
            onDismissRequest = { pendingConfirmTarget = null },
            maxWidth = 340.dp,
            accentBorderColor = LiveCoral,
            modifier = Modifier.testTag("dm_longpress_remove_user_confirm_dialog")
        ) {
            VoxCompactDialogHeader(
                title = "Remove $targetName from this DM?",
                subtitle = thread.displayTitle(currentUserId),
                icon = Icons.Rounded.PersonRemove,
                accentColor = LiveCoral,
                onDismiss = { pendingConfirmTarget = null }
            )
            Text(
                text = "$targetName will be removed from this DM and immediately disconnected from any active Live PTT or voice session.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            )
            VoxCompactDialogFooter(
                dismissLabel = "Cancel",
                dismissTestTag = "dm_longpress_remove_user_confirm_cancel",
                onDismiss = { pendingConfirmTarget = null },
                confirmLabel = "Remove",
                confirmContainerColor = LiveCoral,
                confirmContentColor = Color.White,
                confirmTestTag = "dm_longpress_remove_user_confirm_button",
                onConfirm = {
                    pendingConfirmTarget = null
                    onConfirmRemoveUser(targetUid, targetName)
                }
            )
        }
        return
    }

    VoxCompactDialog(
        onDismissRequest = onDismiss,
        maxWidth = 352.dp,
        accentBorderColor = LiveCoral,
        modifier = Modifier.testTag("dm_longpress_remove_user_dialog")
    ) {
        VoxCompactDialogHeader(
            title = "Remove Member",
            subtitle = thread.displayTitle(currentUserId),
            icon = Icons.Rounded.PersonRemove,
            accentColor = LiveCoral,
            onDismiss = onDismiss
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            if (removableMembers.isEmpty()) {
                Text(
                    text = "There are no other removable members in this group DM.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 250.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    removableMembers.forEach { memberUid ->
                        val entry = directoryByUid[memberUid]
                        val memberName = entry?.effectiveDisplayName()?.ifBlank { null }
                            ?: thread.participantNamesById[memberUid]?.ifBlank { null }
                            ?: "Member"
                        val colorHex = entry?.avatarColorHex?.ifBlank { null } ?: "#0088FF"
                        Surface(
                            shape = RoundedCornerShape(11.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .clickable { pendingConfirmTarget = memberUid to memberName }
                                .testTag("dm_longpress_remove_member_$memberUid")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SpeakingAvatarCircle(
                                    displayName = memberName,
                                    colorHex = colorHex,
                                    speakingLevel = 0f,
                                    micActive = false,
                                    size = 32.dp,
                                    photoBase64 = entry?.photoBase64.orEmpty(),
                                    userId = memberUid
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = memberName,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val memberTier = entry?.tierEnum() ?: StaffTier.USER
                                    val memberBadge = when {
                                        memberTier == StaffTier.ADMIN -> "Administrator" to LiveCoral
                                        memberTier == StaffTier.SUPPORT -> "Support Staff" to SnapBlue
                                        thread.isGroupAdmin(memberUid) -> "Group Admin" to ModAmber
                                        thread.wasInvitedBy(memberUid, currentUserId) -> "Invited by you" to SafetyEmerald
                                        else -> null
                                    }
                                    if (memberBadge != null) {
                                        Text(
                                            text = memberBadge.first,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = memberBadge.second
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Rounded.PersonRemove,
                                    contentDescription = "Remove $memberName",
                                    tint = LiveCoral,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        VoxCompactDialogFooter(
            dismissLabel = "Cancel",
            dismissTestTag = "dm_longpress_remove_user_cancel",
            onDismiss = onDismiss
        )
    }
}

@Composable
fun ConfirmRemoveDirectThreadDialog(
    thread: DirectThread,
    currentUserId: String,
    isAppAdmin: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val _liveNames = LocalLiveDisplayNamesByUserId.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val label = if (!thread.isGroup && !thread.voxOfficial) {
        val otherUid = thread.otherUserId(currentUserId)
        com.example.notifications.FriendCustomizationPrefs.resolveDisplayName(
            context = context,
            friendUserId = otherUid,
            fallbackName = thread.displayTitle(currentUserId)
        )
    } else {
        thread.displayTitle(currentUserId)
    }
    val isLeavingGroup = thread.isGroup && !thread.isGroupAdmin(currentUserId) && !isAppAdmin
    VoxCompactDialog(
        onDismissRequest = onDismiss,
        maxWidth = 340.dp,
        accentBorderColor = LiveCoral,
        modifier = Modifier.testTag("dm_longpress_remove_dm_confirm_dialog")
    ) {
        VoxCompactDialogHeader(
            title = if (isLeavingGroup) "Leave & Remove Group DM?" else "Remove DM?",
            subtitle = label,
            icon = Icons.Rounded.DeleteOutline,
            accentColor = LiveCoral,
            onDismiss = onDismiss
        )
        Text(
            text = if (isLeavingGroup) {
                "You will leave \"$label\", disconnect any active PTT stream on it, and remove it from your inbox."
            } else {
                "Remove \"$label\" from your inbox? Any active Push-to-Talk stream on this DM will also be disconnected."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        )
        VoxCompactDialogFooter(
            dismissLabel = "Cancel",
            dismissTestTag = "dm_longpress_remove_dm_cancel",
            onDismiss = onDismiss,
            confirmLabel = if (isLeavingGroup) "Leave & Remove" else "Remove DM",
            confirmContainerColor = LiveCoral,
            confirmContentColor = Color.White,
            confirmTestTag = "dm_longpress_remove_dm_confirm",
            onConfirm = onConfirm
        )
    }
}
