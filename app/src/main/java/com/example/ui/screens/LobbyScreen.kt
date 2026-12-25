package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ChatRoom
import com.example.data.RoomCategory
import com.example.data.RoomCoverKey
import com.example.data.RoomStatus
import com.example.data.RoomVisibility
import com.example.data.StaffCapabilities
import com.example.data.StaffTier
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.EnterRoomPinDialog
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.SafetyTagChip
import com.example.ui.components.StaffTierBadge
import com.example.ui.components.TopBarSafetyShieldButton
import com.example.ui.components.VoxChatBlockRow
import com.example.ui.components.VoxEmptyStateCard
import com.example.ui.components.VoxLayoutTopAccentStrip
import com.example.ui.components.coverDrawableRes
import com.example.ui.components.usernameColor
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LobbyScreen(
    publicRoomsState: UiState<List<ChatRoom>>,
    myRoomsState: UiState<List<ChatRoom>>,
    userProfile: UserProfile?,
    staffCapabilities: StaffCapabilities,
    searchQuery: String,
    selectedCategory: RoomCategory?,
    showOnlyMyRooms: Boolean,
    isCreatingRoom: Boolean,
    currentUserId: String,
    onSearchChange: (String) -> Unit,
    onCategorySelected: (RoomCategory?) -> Unit,
    onToggleMyRooms: (Boolean) -> Unit,
    onToggleInvisiblePreference: (Boolean) -> Unit,
    onOpenRoom: (ChatRoom) -> Unit,
    onRoomPinVerified: (roomId: String, pin: String) -> Unit = { _, _ -> },
    onEditRoom: (room: ChatRoom, newTitle: String, newTopic: String) -> Unit,
    onCloseRoom: (ChatRoom) -> Unit,
    onCreateRoom: (
        title: String,
        topic: String,
        category: RoomCategory,
        coverKey: RoomCoverKey,
        visibility: RoomVisibility,
        videoEnabled: Boolean,
        autoModEnabled: Boolean,
        autoModBlockMode: Boolean,
        linksBlocked: Boolean,
        slowModeSeconds: Long,
        maxSpeakers: Long,
        pinLocked: Boolean,
        roomPinCode: String
    ) -> Unit,
    safetyBadgeCount: Int = 0,
    onOpenSafety: () -> Unit = {},
    isClearingStuckUsers: Boolean = false,
    onClearStuckUsers: () -> Unit = {},
    canNavigateBackTab: Boolean = false,
    onNavigateBackTab: (() -> Unit)? = null
) {
    val context = LocalContext.current
    LaunchedEffect(currentUserId) {
        com.example.notifications.UserFavoritesPrefs.ensureLoaded(context, currentUserId)
    }
    val pinnedRoomIds by com.example.notifications.UserFavoritesPrefs.pinnedRoomIds.collectAsStateWithLifecycle()

    var showCreateSheet by remember { mutableStateOf(false) }
    var roomBeingEdited by remember { mutableStateOf<ChatRoom?>(null) }
    var roomPendingClose by remember { mutableStateOf<ChatRoom?>(null) }
    var roomPendingPin by remember { mutableStateOf<ChatRoom?>(null) }
    var showClearStuckDialog by remember { mutableStateOf(false) }

    val hasLobbyOverlayOrFilter = showCreateSheet ||
        roomBeingEdited != null ||
        roomPendingClose != null ||
        roomPendingPin != null ||
        showClearStuckDialog ||
        selectedCategory != null ||
        showOnlyMyRooms ||
        searchQuery.isNotEmpty()

    BackHandler(enabled = hasLobbyOverlayOrFilter || canNavigateBackTab) {
        when {
            showClearStuckDialog -> showClearStuckDialog = false
            roomPendingClose != null -> roomPendingClose = null
            roomBeingEdited != null -> roomBeingEdited = null
            roomPendingPin != null -> roomPendingPin = null
            showCreateSheet -> if (!isCreatingRoom) showCreateSheet = false
            selectedCategory != null -> onCategorySelected(null)
            showOnlyMyRooms -> onToggleMyRooms(false)
            searchQuery.isNotEmpty() -> onSearchChange("")
            canNavigateBackTab -> onNavigateBackTab?.invoke()
        }
    }

    val canCreateRooms = staffCapabilities.isAdmin || (
        userProfile?.globallyBanned != true &&
            userProfile?.currentlySuspended() != true &&
            userProfile?.disableCreateRoom != true
        )
    val myLiveRoom = remember(myRoomsState, currentUserId) {
        (myRoomsState as? UiState.Success)?.data?.firstOrNull {
            it.hostId == currentUserId && it.statusEnum() == RoomStatus.LIVE
        }
    }
    val hasActiveRoomLimit = !staffCapabilities.isAdmin && myLiveRoom != null
    val invisibleActive = staffCapabilities.effectiveCanEnterInvisible && (userProfile?.invisibleModePreferred == true)

    val activeState = if (showOnlyMyRooms) myRoomsState else publicRoomsState
    val filteredRooms = remember(activeState, searchQuery, selectedCategory, staffCapabilities.isStaff, pinnedRoomIds) {
        val list = (activeState as? UiState.Success)?.data.orEmpty()
        list.filter { room ->
            if (room.isOfficialVoxChatRoom() && room.hiddenFromLobby && !staffCapabilities.isStaff) {
                return@filter false
            }
            val matchesCategory = selectedCategory == null || room.categoryEnum() == selectedCategory
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                room.displayTitle().contains(q, ignoreCase = true) ||
                room.topic.contains(q, ignoreCase = true) ||
                room.hostName.contains(q, ignoreCase = true)
            matchesCategory && matchesQuery
        }.sortedWith(
            compareByDescending<ChatRoom> { it.isOfficialVoxChatRoom() }
                .thenByDescending { it.id in pinnedRoomIds }
                .thenByDescending { it.participantCount }
                .thenByDescending { if (it.videoEnabled) 1 else 0 }
                .thenByDescending { it.updatedAt?.toDate()?.time ?: 0L }
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val isNarrowPane = maxWidth < 355.dp
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(start = 0.dp, end = 0.dp, top = 0.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            item(key = "header") {
                val livePublicCount = (publicRoomsState as? UiState.Success)?.data?.size ?: 0
                val vox = VoxTheme.colors
                Column(modifier = Modifier.fillMaxWidth()) {
                    VoxChatBlockRow {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Live Rooms",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    StaffTierBadge(tier = staffCapabilities.tier)
                                }
                                Text(
                                    text = "Voice, video & moderated chat lounges",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            val canClearStuckInLobby = staffCapabilities.isStaff ||
                                filteredRooms.any { it.hasModPrivileges(currentUserId, staffCapabilities.tier) }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (canClearStuckInLobby) {
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(ModAmber.copy(alpha = 0.14f))
                                            .clickable(enabled = !isClearingStuckUsers) {
                                                showClearStuckDialog = true
                                            }
                                            .testTag("lobby_clear_stuck_users_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (isClearingStuckUsers) {
                                                CircularProgressIndicator(
                                                    strokeWidth = 1.8.dp,
                                                    color = ModAmber,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Rounded.CleaningServices,
                                                    contentDescription = stringResource(R.string.room_clear_stuck_desc),
                                                    tint = ModAmber,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                            Text(
                                                text = stringResource(
                                                    if (isClearingStuckUsers) R.string.room_clear_stuck_working
                                                    else R.string.room_clear_stuck_action
                                                ),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = ModAmber,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                                TopBarSafetyShieldButton(
                                    badgeCount = safetyBadgeCount,
                                    onClick = onOpenSafety
                                )
                            }
                        }
                    }

                    // Compact Featured Live Stage Hero Banner (edge-to-edge chat-tab block)
                    VoxChatBlockRow {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_lounge_hero_1795298732457),
                                contentDescription = "VOX Live Stage",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                vox.activePillStart.copy(alpha = 0.90f),
                                                vox.activePillEnd.copy(alpha = 0.78f),
                                                vox.signatureGradientStart.copy(alpha = 0.45f)
                                            )
                                        )
                                    )
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = if (isNarrowPane) 10.dp else 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(if (isNarrowPane) 6.dp else 8.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = "Jump on the Mic",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontSize = if (isNarrowPane) 12.5.sp else 13.5.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            ),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = SafetyEmerald.copy(alpha = 0.24f),
                                            border = BorderStroke(1.dp, SafetyEmerald.copy(alpha = 0.65f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(SafetyEmerald)
                                                )
                                                Text(
                                                    text = if (livePublicCount == 1) "1 Live" else "$livePublicCount Live",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 9.sp
                                                    ),
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "Drop into a lounge or host your own room.",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                        color = Color.White.copy(alpha = 0.84f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    onClick = { if (canCreateRooms) showCreateSheet = true },
                                    enabled = canCreateRooms,
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.Transparent,
                                    shadowElevation = 2.dp,
                                    modifier = Modifier
                                        .height(34.dp)
                                        .testTag("go_live_button")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .background(vox.signatureBrush)
                                            .padding(
                                                horizontal = if (isNarrowPane) 10.dp else 13.dp,
                                                vertical = 6.dp
                                            ),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Create live room",
                                            tint = VoxTheme.onAccent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = if (isNarrowPane) "Create" else stringResource(R.string.action_create_room),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.5.sp
                                            ),
                                            color = VoxTheme.onAccent,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Stealth Ghost Entry toggle for Main Admin & Authorized Support Staff
                    if (staffCapabilities.effectiveCanEnterInvisible) {
                        val ghostAccent = usernameColor(staffCapabilities.tier)
                        VoxChatBlockRow(
                            backgroundColor = if (invisibleActive) {
                                ghostAccent.copy(alpha = 0.10f).compositeOver(vox.cardSurface)
                            } else {
                                vox.cardSurface
                            },
                            dividerColor = if (invisibleActive) ghostAccent.copy(alpha = 0.45f) else vox.cardBorder,
                            modifier = Modifier
                                .clickable { onToggleInvisiblePreference(!invisibleActive) }
                                .testTag("lobby_ghost_mode_toggle")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (invisibleActive) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = "Ghost entry",
                                        tint = if (invisibleActive) usernameColor(staffCapabilities.tier)
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = if (invisibleActive) "Ghost Entry Active (Invisible)" else "Ghost Entry Off (Visible)",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (invisibleActive) usernameColor(staffCapabilities.tier)
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (staffCapabilities.isAdmin) {
                                                "Enter any room unseen — Admin can still take exclusive mic control while invisible"
                                            } else {
                                                "Enter rooms unseen (switch to Visible inside a room to use mic)"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Switch(
                                    checked = invisibleActive,
                                    onCheckedChange = onToggleInvisiblePreference,
                                    modifier = Modifier.scale(0.82f)
                                )
                            }
                        }
                    }

                    // Active Account Restrictions Banner (for restricted regular/support users)
                    if (!staffCapabilities.isAdmin && userProfile != null) {
                        val restrictionNotes = buildList {
                            if (userProfile.globallyBanned) add("Account Banned")
                            if (userProfile.currentlySuspended()) {
                                add("Suspended (${userProfile.remainingSuspensionLabel()} left)")
                            }
                            if (userProfile.disableCreateRoom) add("Room Creation Disabled")
                            if (userProfile.disableEnterRoom) add("Room Entry Disabled")
                            if (userProfile.disableMic) add("Mic Disabled")
                            if (userProfile.disableVideo) add("Video Disabled")
                        }
                        if (restrictionNotes.isNotEmpty()) {
                            VoxChatBlockRow(
                                backgroundColor = LiveCoral.copy(alpha = 0.10f).compositeOver(vox.cardSurface),
                                dividerColor = LiveCoral.copy(alpha = 0.40f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "Active Account Restrictions",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = LiveCoral
                                    )
                                    Text(
                                        text = restrictionNotes.joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (userProfile.currentlySuspended() && userProfile.suspensionReason.isNotBlank()) {
                                        Text(
                                            text = "Reason: ${userProfile.suspensionReason}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ModAmber
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "search_and_scope") {
                VoxChatBlockRow {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.hint_search_rooms),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search rooms",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear search"
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("room_search_input")
                    )

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (!showOnlyMyRooms) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onToggleMyRooms(false) }
                                    .testTag("filter_all_rooms")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "Public Live",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (!showOnlyMyRooms) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 11.5.sp
                                        ),
                                        color = if (!showOnlyMyRooms) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (showOnlyMyRooms) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onToggleMyRooms(true) }
                                    .testTag("filter_my_rooms")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "My Rooms",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (showOnlyMyRooms) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 11.5.sp
                                        ),
                                        color = if (showOnlyMyRooms) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
                }
            }

            item(key = "category_chips") {
                VoxChatBlockRow {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item {
                            CompactLobbyPillChip(
                                label = "All Stages",
                                selected = selectedCategory == null,
                                onClick = { onCategorySelected(null) },
                                modifier = Modifier.testTag("category_all")
                            )
                        }
                        item {
                            val voiceVideo = RoomCategory.VOICE_VIDEO
                            CompactLobbyPillChip(
                                label = voiceVideo.label,
                                selected = selectedCategory == voiceVideo,
                                onClick = {
                                    onCategorySelected(if (selectedCategory == voiceVideo) null else voiceVideo)
                                },
                                modifier = Modifier.testTag("category_${voiceVideo.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            when (activeState) {
                is UiState.Loading -> {
                    item(key = "loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                is UiState.Error -> {
                    item(key = "error") {
                        VoxChatBlockRow(
                            backgroundColor = MaterialTheme.colorScheme.errorContainer,
                            dividerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
                        ) {
                            Text(
                                text = activeState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    if (filteredRooms.isEmpty()) {
                        item(key = "empty") {
                            EmptyRoomsCard(
                                isSearchActive = searchQuery.isNotBlank() || selectedCategory != null,
                                canCreate = canCreateRooms,
                                onCreateClick = { showCreateSheet = true }
                            )
                        }
                    } else {
                        fun isRoomHighEnergy(r: ChatRoom): Boolean =
                            r.participantCount >= 2L ||
                                r.adminMicPriorityActive ||
                                (r.videoEnabled && r.participantCount >= 1L)

                        val pinnedRoomsList = filteredRooms.filter { it.id in pinnedRoomIds }
                        val pinnedRoomIdSet = pinnedRoomsList.map { it.id }.toSet()
                        val activeRoomsList = filteredRooms.filter {
                            it.id !in pinnedRoomIdSet && (it.isOfficialVoxChatRoom() || isRoomHighEnergy(it))
                        }
                        val activeRoomIdSet = activeRoomsList.map { it.id }.toSet()
                        val otherRoomsList = filteredRooms.filter {
                            it.id !in pinnedRoomIdSet && it.id !in activeRoomIdSet
                        }
                        val showRoomSectionHeaders = pinnedRoomsList.isNotEmpty() ||
                            (activeRoomsList.isNotEmpty() && otherRoomsList.isNotEmpty())

                        @Composable
                        fun renderRoomItem(room: ChatRoom) {
                            val isBouncedOut = !staffCapabilities.isAdmin && room.isBouncedOut(currentUserId)
                            val isBannedFromRoom = !staffCapabilities.isAdmin && room.bannedUserIds.contains(currentUserId)
                            val isPinnedRoom = room.id in pinnedRoomIds
                            LiveRoomCard(
                                room = room,
                                isHost = room.hostId == currentUserId,
                                canManageRoom = room.canEditOrCloseRoom(currentUserId, staffCapabilities.tier),
                                isBouncedOut = isBouncedOut,
                                bounceRemainingLabel = room.remainingBounceLabel(currentUserId),
                                isPinned = isPinnedRoom,
                                isActiveEnergy = isRoomHighEnergy(room),
                                onTogglePin = {
                                    com.example.notifications.UserFavoritesPrefs.togglePinnedRoom(
                                        context = context,
                                        userId = currentUserId,
                                        roomId = room.id
                                    )
                                },
                                onClick = {
                                    if (!isBouncedOut && !isBannedFromRoom &&
                                        room.requiresPinForUser(currentUserId, staffCapabilities.tier)
                                    ) {
                                        roomPendingPin = room
                                    } else {
                                        onOpenRoom(room)
                                    }
                                },
                                onEditRoomClick = { roomBeingEdited = room },
                                onCloseRoomClick = { roomPendingClose = room }
                            )
                        }

                        if (pinnedRoomsList.isNotEmpty()) {
                            item(key = "rooms_section_pinned") {
                                LobbySectionLabel(
                                    title = "Pinned Rooms",
                                    count = pinnedRoomsList.size,
                                    accentColor = ModAmber,
                                    isStar = true,
                                    testTag = "lobby_section_pinned"
                                )
                            }
                            items(pinnedRoomsList, key = { "pinned_${it.id}" }) { room ->
                                renderRoomItem(room)
                            }
                        }

                        if (activeRoomsList.isNotEmpty()) {
                            if (showRoomSectionHeaders) {
                                item(key = "rooms_section_active") {
                                    LobbySectionLabel(
                                        title = "Active Now",
                                        count = activeRoomsList.size,
                                        accentColor = SafetyEmerald,
                                        showLiveDot = true,
                                        testTag = "lobby_section_active"
                                    )
                                }
                            }
                            items(activeRoomsList, key = { "active_${it.id}" }) { room ->
                                renderRoomItem(room)
                            }
                        }

                        if (otherRoomsList.isNotEmpty()) {
                            if (showRoomSectionHeaders) {
                                item(key = "rooms_section_recent") {
                                    LobbySectionLabel(
                                        title = "Recent & Open",
                                        count = otherRoomsList.size,
                                        accentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        testTag = "lobby_section_recent"
                                    )
                                }
                            }
                            items(otherRoomsList, key = { it.id }) { room ->
                                renderRoomItem(room)
                            }
                        }
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(72.dp))
            }
        }
    }

    if (showCreateSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val popupStyle = VoxTheme.popupStyle
        val vox = VoxTheme.colors
        ModalBottomSheet(
            onDismissRequest = { if (!isCreatingRoom) showCreateSheet = false },
            sheetState = sheetState,
            shape = popupStyle.sheetShape,
            containerColor = popupStyle.surfaceColor(vox)
        ) {
            VoxLayoutTopAccentStrip()
            val myPrivateRoomCap = userProfile?.maxPrivateRoomUsers(staffCapabilities.tier)
                ?: ChatRoom.FREE_MAX_PRIVATE_USERS
            CreateRoomSheetContent(
                isSubmitting = isCreatingRoom,
                existingLiveRoomTitle = if (hasActiveRoomLimit) myLiveRoom?.displayTitle() else null,
                myPrivateRoomCap = myPrivateRoomCap,
                onCancel = { showCreateSheet = false },
                onSubmit = { title, topic, category, coverKey, visibility, videoEnabled, autoModEnabled, autoModBlockMode, linksBlocked, slowModeSeconds, maxSpeakers, pinLocked, roomPinCode ->
                    onCreateRoom(
                        title,
                        topic,
                        category,
                        coverKey,
                        visibility,
                        videoEnabled,
                        autoModEnabled,
                        autoModBlockMode,
                        linksBlocked,
                        slowModeSeconds,
                        maxSpeakers,
                        pinLocked,
                        roomPinCode
                    )
                    showCreateSheet = false
                }
            )
        }
    }

    roomPendingPin?.let { lockedRoom ->
        EnterRoomPinDialog(
            roomTitle = lockedRoom.displayTitle(),
            expectedPin = lockedRoom.roomPinCode,
            onPinVerified = { enteredPin ->
                roomPendingPin = null
                onRoomPinVerified(lockedRoom.id, enteredPin)
                onOpenRoom(lockedRoom)
            },
            onDismiss = { roomPendingPin = null }
        )
    }

    roomBeingEdited?.let { editing ->
        EditRoomNameDialog(
            room = editing,
            onSave = { newTitle, newTopic -> onEditRoom(editing, newTitle, newTopic) },
            onDeleteName = { topic -> onEditRoom(editing, "", topic) },
            onDismiss = { roomBeingEdited = null }
        )
    }

    roomPendingClose?.let { target ->
        AlertDialog(
            onDismissRequest = { roomPendingClose = null },
            title = { Text("Close Live Room?") },
            text = {
                Text("This will immediately close \"${target.displayTitle()}\" and remove all participants.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCloseRoom(target)
                        roomPendingClose = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LiveCoral, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_close_room_lobby")
                ) {
                    Text("Close Room")
                }
            },
            dismissButton = {
                TextButton(onClick = { roomPendingClose = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showClearStuckDialog) {
        AlertDialog(
            onDismissRequest = { showClearStuckDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.CleaningServices,
                    contentDescription = null,
                    tint = ModAmber
                )
            },
            title = { Text(stringResource(R.string.room_clear_stuck_dialog_title)) },
            text = { Text(stringResource(R.string.room_clear_stuck_dialog_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showClearStuckDialog = false
                        onClearStuckUsers()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ModAmber, contentColor = Color.Black),
                    modifier = Modifier.testTag("confirm_clear_stuck_users_lobby")
                ) {
                    Text(stringResource(R.string.room_clear_stuck_confirm), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearStuckDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun LobbySectionLabel(
    title: String,
    count: Int,
    accentColor: Color,
    showLiveDot: Boolean = false,
    isStar: Boolean = false,
    testTag: String
) {
    VoxChatBlockRow(modifier = Modifier.testTag(testTag)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (showLiveDot) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            } else if (isStar) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.7.sp
                ),
                color = accentColor
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = accentColor.copy(alpha = 0.14f)
            ) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                )
            }
        }
    }
}

@Composable
private fun LiveRoomCard(
    room: ChatRoom,
    isHost: Boolean,
    canManageRoom: Boolean,
    isBouncedOut: Boolean,
    bounceRemainingLabel: String,
    isPinned: Boolean = false,
    isActiveEnergy: Boolean = false,
    onTogglePin: () -> Unit = {},
    onClick: () -> Unit,
    onEditRoomClick: () -> Unit,
    onCloseRoomClick: () -> Unit
) {
    val hostTier = room.hostTierEnum()
    val isOfficial = room.isOfficialVoxChatRoom()
    val vox = VoxTheme.colors
    val rowBg = when {
        isBouncedOut -> LiveCoral.copy(alpha = 0.08f).compositeOver(vox.cardSurface)
        isOfficial -> MaterialTheme.colorScheme.primary.copy(alpha = 0.07f).compositeOver(vox.cardSurface)
        isPinned -> ModAmber.copy(alpha = 0.07f).compositeOver(vox.cardSurface)
        isActiveEnergy -> SafetyEmerald.copy(alpha = 0.05f).compositeOver(vox.cardSurface)
        else -> vox.cardSurface
    }
    val rowDivider = when {
        isBouncedOut -> LiveCoral.copy(alpha = 0.45f)
        isOfficial -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        isPinned -> ModAmber.copy(alpha = 0.45f)
        isActiveEnergy -> SafetyEmerald.copy(alpha = 0.35f)
        else -> vox.cardBorder
    }

    VoxChatBlockRow(
        backgroundColor = rowBg,
        dividerColor = rowDivider,
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag("room_card_${room.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Room Cover Art Thumbnail + Live Status Badge
            Box(modifier = Modifier.size(52.dp)) {
                Image(
                    painter = painterResource(id = coverDrawableRes(room.coverEnum())),
                    contentDescription = room.displayTitle(),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.35f))
                            )
                        )
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(16.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isBouncedOut -> LiveCoral
                                        isOfficial -> MaterialTheme.colorScheme.primary
                                        else -> SafetyEmerald
                                    }
                                )
                        )
                    }
                }
            }

            // Compact Room Info Column
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = room.displayTitle(),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (isOfficial) FontWeight.ExtraBold else FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isOfficial) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = "Official VOX room",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "OFFICIAL",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    if (room.hiddenFromLobby) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ModAmber.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = "HIDDEN",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ModAmber,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (isActiveEnergy && !isOfficial) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = SafetyEmerald.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "ACTIVE",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = SafetyEmerald,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (room.videoEnabled) {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = "Video enabled",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (room.pinLocked) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ModAmber.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Pin,
                                    contentDescription = "PIN locked room",
                                    tint = ModAmber,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "PIN",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ModAmber
                                )
                            }
                        }
                    }
                    if (room.roomLocked) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Room locked",
                            tint = LiveCoral,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    if (room.adminMicPriorityActive) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Admin mic active",
                            tint = usernameColor(StaffTier.ADMIN),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    val liveHostName = com.example.ui.components.resolveLiveDisplayName(room.hostId, room.hostName)
                    Text(
                        text = if (isHost) "You" else liveHostName,
                        style = MaterialTheme.typography.labelSmall,
                        color = usernameColor(hostTier, isRoomLeader = true, userId = room.hostId),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (room.categoryEnum() == RoomCategory.VOICE_VIDEO) {
                        Text(
                            text = "· ${RoomCategory.VOICE_VIDEO.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (room.topic.isNotBlank()) {
                        Text(
                            text = "· ${room.topic}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }

                if (isBouncedOut) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Block,
                            contentDescription = "Bounced lockout",
                            tint = LiveCoral,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "Bounced · Locked out ($bounceRemainingLabel left)",
                            style = MaterialTheme.typography.labelSmall,
                            color = LiveCoral,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Sleek Pill Participant Counter
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (isOfficial) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = "Participants",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(12.dp)
                    )
                    val countText = if (!room.officialVoxChat && room.maxPrivateUsers > 0L) {
                        "${room.participantCount}/${room.maxPrivateUsers}"
                    } else {
                        "${room.participantCount}"
                    }
                    Text(
                        text = countText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Compact one-tap Pin / Star favorite room control
            IconButton(
                onClick = onTogglePin,
                modifier = Modifier
                    .size(32.dp)
                    .testTag("room_pin_button_${room.id}")
            ) {
                Icon(
                    imageVector = if (isPinned) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = if (isPinned) "Unpin ${room.displayTitle()}" else "Pin ${room.displayTitle()}",
                    tint = if (isPinned) ModAmber else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(17.dp)
                )
            }

            // Room Admin / App Admin compact controls or clean entry arrow
            if (canManageRoom && !isOfficial) {
                IconButton(
                    onClick = onEditRoomClick,
                    modifier = Modifier
                        .size(30.dp)
                        .testTag("edit_room_${room.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit or delete room name",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(
                    onClick = onCloseRoomClick,
                    modifier = Modifier
                        .size(30.dp)
                        .testTag("close_room_${room.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = "Close room",
                        tint = LiveCoral,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Enter room",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyRoomsCard(
    isSearchActive: Boolean,
    canCreate: Boolean,
    onCreateClick: () -> Unit
) {
    VoxEmptyStateCard(
        icon = Icons.Rounded.GraphicEq,
        title = if (isSearchActive) "No matching live rooms" else stringResource(R.string.empty_rooms_title),
        subtitle = if (isSearchActive) {
            "Try a different search or launch a new room for this topic."
        } else {
            stringResource(R.string.empty_rooms_subtitle)
        },
        accentColor = MaterialTheme.colorScheme.primary,
        actionLabel = if (canCreate) "Start Live Room" else null,
        actionIcon = if (canCreate) Icons.Rounded.Add else null,
        actionTestTag = "empty_create_room_button",
        onActionClick = if (canCreate) onCreateClick else null
    )
}

@Composable
private fun CreateRoomSheetContent(
    isSubmitting: Boolean,
    existingLiveRoomTitle: String? = null,
    myPrivateRoomCap: Int = ChatRoom.FREE_MAX_PRIVATE_USERS,
    onCancel: () -> Unit,
    onSubmit: (
        title: String,
        topic: String,
        category: RoomCategory,
        coverKey: RoomCoverKey,
        visibility: RoomVisibility,
        videoEnabled: Boolean,
        autoModEnabled: Boolean,
        autoModBlockMode: Boolean,
        linksBlocked: Boolean,
        slowModeSeconds: Long,
        maxSpeakers: Long,
        pinLocked: Boolean,
        roomPinCode: String
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf("") }
    val category = RoomCategory.VOICE_VIDEO
    var coverKey by remember { mutableStateOf(RoomCoverKey.HERO) }
    var visibility by remember { mutableStateOf(RoomVisibility.PUBLIC) }
    var videoEnabled by remember { mutableStateOf(true) }
    var autoModEnabled by remember { mutableStateOf(true) }
    var autoModBlockMode by remember { mutableStateOf(false) }
    var linksBlocked by remember { mutableStateOf(false) }
    var slowModeSeconds by remember { mutableLongStateOf(0L) }
    var pinLocked by remember { mutableStateOf(false) }
    var roomPinCode by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Launch a Live Stage",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            ) {
                Text(
                    text = category.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    ),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        Text(
            text = "You're the Room Admin — appoint Co-Admins, edit room name & moderate members.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (!existingLiveRoomTitle.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = LiveCoral.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_room_active_limit_banner")
            ) {
                Text(
                    text = "1-Room Limit: \"$existingLiveRoomTitle\" is already live. Close it before creating another.",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = LiveCoral,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
        }

        OutlinedTextField(
            value = title,
            onValueChange = {
                title = it.take(60)
                validationError = null
            },
            label = { Text("Room Title (3–60 chars)", style = MaterialTheme.typography.labelSmall) },
            placeholder = { Text("Late Night Voice & Video Lounge", style = MaterialTheme.typography.bodySmall) },
            textStyle = MaterialTheme.typography.bodyMedium,
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("create_room_title_input")
        )

        OutlinedTextField(
            value = topic,
            onValueChange = { topic = it.take(160) },
            label = { Text("Welcome Topic & Rules", style = MaterialTheme.typography.labelSmall) },
            placeholder = { Text("Be respectful, raise hand to join stage.", style = MaterialTheme.typography.bodySmall) },
            textStyle = MaterialTheme.typography.bodySmall,
            minLines = 1,
            maxLines = 2,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("create_room_topic_input")
        )

        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = "Stage Artwork",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RoomCoverKey.entries.forEach { key ->
                    CompactLobbyPillChip(
                        label = key.label,
                        selected = coverKey == key,
                        onClick = { coverKey = key }
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Visibility",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RoomVisibility.entries.forEach { vis ->
                    CompactLobbyPillChip(
                        label = vis.label,
                        selected = visibility == vis,
                        onClick = { visibility = vis },
                        modifier = Modifier.testTag("create_room_visibility_${vis.name.lowercase()}")
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("private_room_tier_caps_card")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Room Capacity (Your Limit: $myPrivateRoomCap users)",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Free: 25 · VOX Pro: 50 · VIP Pro: 75 users",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Moderation & Media Controls",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = SafetyEmerald
                )

                CompactCreateRoomToggleRow(
                    title = "Live Video Streaming",
                    subtitle = "Allow stage speakers to broadcast camera",
                    checked = videoEnabled,
                    onCheckedChange = { videoEnabled = it }
                )
                CompactCreateRoomToggleRow(
                    title = "Auto-Mod Keyword Filter",
                    subtitle = "Catch profanity & abusive terms in chat",
                    checked = autoModEnabled,
                    onCheckedChange = { autoModEnabled = it }
                )
                if (autoModEnabled) {
                    CompactCreateRoomToggleRow(
                        title = "Strict Block Mode",
                        subtitle = "Block flagged messages instead of masking",
                        checked = autoModBlockMode,
                        onCheckedChange = { autoModBlockMode = it }
                    )
                }
                CompactCreateRoomToggleRow(
                    title = "Block External Links",
                    subtitle = "Prevent spam URLs in room chat",
                    checked = linksBlocked,
                    onCheckedChange = { linksBlocked = it }
                )
                CompactCreateRoomToggleRow(
                    title = "Lock Room with 4-Digit PIN",
                    subtitle = "Require PIN code for guests to enter",
                    checked = pinLocked,
                    onCheckedChange = { enabled ->
                        pinLocked = enabled
                        if (!enabled) roomPinCode = ""
                        validationError = null
                    }
                )
                if (pinLocked) {
                    OutlinedTextField(
                        value = roomPinCode,
                        onValueChange = { raw ->
                            roomPinCode = raw.filter { it.isDigit() }.take(4)
                            validationError = null
                        },
                        label = { Text("4-Digit Room PIN", style = MaterialTheme.typography.labelSmall) },
                        placeholder = { Text("e.g. 2468", style = MaterialTheme.typography.bodySmall) },
                        textStyle = MaterialTheme.typography.bodyMedium,
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        supportingText = { Text("${roomPinCode.length}/4 digits", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_room_pin_input")
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Slow Mode",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf(0L to "Off", 3L to "3s", 10L to "10s", 30L to "30s").forEach { (sec, label) ->
                            CompactLobbyPillChip(
                                label = label,
                                selected = slowModeSeconds == sec,
                                onClick = { slowModeSeconds = sec }
                            )
                        }
                    }
                }
            }
        }

        if (validationError != null) {
            Text(
                text = validationError!!,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onCancel,
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
            ) {
                Text(
                    text = "Cancel",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }
            Button(
                onClick = {
                    if (title.trim().length < 3) {
                        validationError = "Please enter a room title (at least 3 characters)."
                    } else if (pinLocked && (roomPinCode.length != 4 || !roomPinCode.all { it.isDigit() })) {
                        validationError = "Please enter a valid 4-digit PIN code (0000–9999)."
                    } else {
                        onSubmit(
                            title.trim(),
                            topic.trim(),
                            category,
                            coverKey,
                            visibility,
                            videoEnabled,
                            autoModEnabled,
                            autoModBlockMode,
                            linksBlocked,
                            slowModeSeconds,
                            6L,
                            pinLocked,
                            if (pinLocked) roomPinCode else ""
                        )
                    }
                },
                enabled = !isSubmitting && existingLiveRoomTitle.isNullOrBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LiveCoral,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .weight(1.35f)
                    .height(38.dp)
                    .testTag("confirm_create_room_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = "Go Live Now",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactLobbyPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = modifier
            .height(28.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 11.sp
                ),
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun CompactCreateRoomToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = VoxTheme.onAccent,
                checkedTrackColor = VoxTheme.accent
            ),
            modifier = Modifier.scale(0.78f)
        )
    }
}

@Composable
fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    switchTestTag: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = VoxTheme.onAccent,
                checkedTrackColor = VoxTheme.accent
            ),
            modifier = if (switchTestTag != null) Modifier.testTag(switchTestTag) else Modifier
        )
    }
}
