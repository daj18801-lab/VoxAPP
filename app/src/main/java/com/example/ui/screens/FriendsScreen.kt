package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.DirectThread
import com.example.data.DirectoryEntry
import com.example.data.Friendship
import com.example.data.PresenceStatus
import com.example.data.StaffTier
import com.example.data.UserProfile
import com.example.ui.components.PresenceStatusDot
import com.example.ui.components.SpeakingAvatarCircle
import com.example.ui.components.StaffTierBadge
import com.example.ui.components.VoxChatBlockRow
import com.example.ui.components.VoxChatBlockSectionHeader
import com.example.ui.components.VoxEmptyStateCard
import com.example.ui.components.VoxLayoutAccentFrame
import com.example.ui.components.formatStaffPrefixedUsername
import com.example.ui.components.rememberPresenceClockMillis
import com.example.ui.components.usernameColor
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.PresenceOnlineGreen
import com.example.ui.theme.VoxTheme

@Composable
fun FriendsScreen(
    currentUserId: String,
    friendships: List<Friendship>,
    directoryEntries: List<DirectoryEntry>,
    viewerIsStaff: Boolean = false,
    viewerIsAdult18Plus: Boolean = false,
    onSendFriendRequest: (DirectoryEntry) -> Unit,
    onSendFriendRequestByHandle: (String) -> Unit = {},
    onAcceptFriendRequest: (Friendship) -> Unit,
    onRemoveOrDeclineFriendship: (Friendship) -> Unit,
    onMessageUser: (userId: String, name: String, colorHex: String, tier: StaffTier) -> Unit,
    onOpenUserProfile: (String) -> Unit = {},
    userProfile: UserProfile? = null,
    companyThread: DirectThread? = null,
    onOpenCompanyDm: () -> Unit = {},
    onStartTeamOneOnOneDm: (userId: String, name: String, colorHex: String, tier: StaffTier) -> Unit = { _, _, _, _ -> },
    canNavigateBackTab: Boolean = false,
    onNavigateBackTab: (() -> Unit)? = null
) {
    val nowMillis = rememberPresenceClockMillis()
    val directoryByUid = remember(directoryEntries) {
        directoryEntries.associateBy { it.userId }
    }

    if (userProfile?.companySubAccount == true) {
        BackHandler(enabled = canNavigateBackTab) {
            onNavigateBackTab?.invoke()
        }
        val teamMemberIds = remember(companyThread?.participantIds) {
            companyThread?.participantIds.orEmpty()
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp),
                contentPadding = PaddingValues(start = 0.dp, end = 0.dp, top = 0.dp, bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                item(key = "company_roster_header") {
                    VoxChatBlockRow {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Business,
                                    contentDescription = "Company Team Friends List",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${userProfile.companyName.ifBlank { "Company" }} Team",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${teamMemberIds.size} members in company group",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(onClick = onOpenCompanyDm)
                                    .testTag("team_friends_open_company_dm_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Forum,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Group DM",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (teamMemberIds.isEmpty()) {
                    item(key = "company_roster_empty") {
                        VoxChatBlockRow {
                            Text(
                                text = "Syncing your company group members…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                            )
                        }
                    }
                } else {
                    items(teamMemberIds, key = { "team_member_$it" }) { memberUid ->
                        val entry = directoryByUid[memberUid]
                        val displayName = entry?.effectiveDisplayName()
                            ?: companyThread?.participantNamesById?.get(memberUid)?.takeIf { it.isNotBlank() }
                            ?: if (memberUid == currentUserId) userProfile.displayName else "Team Member"
                        val isOwner = companyThread?.companyOwnerId == memberUid || companyThread?.effectiveGroupAdminId() == memberUid
                        val isSupervisor = companyThread?.isGroupSupervisor(memberUid) == true
                        val isDnd = entry?.doNotDisturb == true
                        val status = entry?.displayedStatusFor(viewerIsStaff = false, nowMillis = nowMillis) ?: PresenceStatus.OFFLINE

                        VoxChatBlockRow(
                            modifier = Modifier.testTag("company_team_member_$memberUid")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 6.dp, top = 3.dp, bottom = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(modifier = Modifier.size(36.dp)) {
                                    SpeakingAvatarCircle(
                                        displayName = displayName,
                                        colorHex = entry?.avatarColorHex ?: "#0088FF",
                                        speakingLevel = 0f,
                                        micActive = false,
                                        size = 36.dp,
                                        photoBase64 = entry?.photoBase64.orEmpty(),
                                        userId = memberUid
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surface)
                                            .padding(1.5.dp)
                                    ) {
                                        PresenceStatusDot(status = status, size = 7.dp)
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(1.5.dp)
                                ) {
                                    Text(
                                        text = if (memberUid == currentUserId) "$displayName (You)" else displayName,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val roleLabel = when {
                                            isOwner -> "OWNER"
                                            isSupervisor -> "SUPERVISOR"
                                            else -> "EMPLOYEE"
                                        }
                                        val roleColor = when {
                                            isOwner -> MaterialTheme.colorScheme.primary
                                            isSupervisor -> ModAmber
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = roleColor.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = roleLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 9.5.sp
                                                ),
                                                color = roleColor,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                        if (isDnd) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = LiveCoral.copy(alpha = 0.15f)
                                            ) {
                                                Text(
                                                    text = "DND",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 9.5.sp
                                                    ),
                                                    color = LiveCoral,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (memberUid != currentUserId) {
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable {
                                                onStartTeamOneOnOneDm(
                                                    memberUid,
                                                    displayName,
                                                    entry?.avatarColorHex ?: "#0088FF",
                                                    entry?.tierEnum() ?: StaffTier.USER
                                                )
                                            }
                                            .testTag("team_member_dm_button_$memberUid"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                                        ) {
                                            Text(
                                                text = "DM",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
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
        return
    }

    var searchQuery by remember { mutableStateOf("") }
    var showAddByHandleDialog by remember { mutableStateOf(false) }
    var exactHandleInput by remember { mutableStateOf("") }
    var customizingFriendTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    BackHandler(
        enabled = customizingFriendTarget != null ||
            showAddByHandleDialog ||
            searchQuery.isNotEmpty() ||
            canNavigateBackTab
    ) {
        when {
            customizingFriendTarget != null -> customizingFriendTarget = null
            showAddByHandleDialog -> showAddByHandleDialog = false
            searchQuery.isNotEmpty() -> searchQuery = ""
            canNavigateBackTab -> onNavigateBackTab?.invoke()
        }
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(currentUserId) {
        com.example.notifications.FriendCustomizationPrefs.ensureLoaded(context)
        com.example.notifications.UserFavoritesPrefs.ensureLoaded(context, currentUserId)
    }
    val friendNicknames by com.example.notifications.FriendCustomizationPrefs.nicknames.collectAsStateWithLifecycle()
    val friendCallRingtones by com.example.notifications.FriendCustomizationPrefs.callRingtones.collectAsStateWithLifecycle()
    val friendAlertChimes by com.example.notifications.FriendCustomizationPrefs.alertChimes.collectAsStateWithLifecycle()
    val favoriteFriendIds by com.example.notifications.UserFavoritesPrefs.favoriteFriendIds.collectAsStateWithLifecycle()
    val directoryPhotoByUid = remember(directoryEntries) {
        directoryEntries.associate { it.userId to it.photoBase64 }
    }

    val incomingRequests = remember(friendships, currentUserId) {
        friendships.filter { it.isIncomingFor(currentUserId) }
    }
    val acceptedFriends = remember(friendships, currentUserId, searchQuery, favoriteFriendIds, directoryByUid, nowMillis, viewerIsStaff, friendNicknames) {
        val q = searchQuery.trim()
        friendships.filter { f ->
            val otherUid = f.otherUserId(currentUserId)
            val otherTier = f.otherTier(currentUserId)
            val nick = friendNicknames[otherUid].orEmpty()
            f.isAccepted() && (
                q.isEmpty() ||
                    f.otherName(currentUserId).contains(q, ignoreCase = true) ||
                    nick.contains(q, ignoreCase = true) ||
                    (otherTier != StaffTier.ADMIN && f.otherHandle(currentUserId).contains(q, ignoreCase = true))
                )
        }.sortedWith(
            compareByDescending<Friendship> { it.otherUserId(currentUserId) in favoriteFriendIds }
                .thenBy { f ->
                    when (directoryByUid[f.otherUserId(currentUserId)]?.displayedStatusFor(viewerIsStaff = viewerIsStaff, nowMillis = nowMillis)) {
                        PresenceStatus.ONLINE -> 0
                        PresenceStatus.IDLE -> 1
                        else -> 2
                    }
                }
                .thenBy { f ->
                    val uid = f.otherUserId(currentUserId)
                    friendNicknames[uid].orEmpty().ifBlank { f.otherName(currentUserId) }.lowercase()
                }
        )
    }
    val favoriteFriendsCount = remember(acceptedFriends, currentUserId, favoriteFriendIds) {
        acceptedFriends.count { it.otherUserId(currentUserId) in favoriteFriendIds }
    }
    val outgoingRequests = remember(friendships, currentUserId) {
        friendships.filter { it.isOutgoingFor(currentUserId) }
    }

    val connectedUserIds = remember(friendships, currentUserId) {
        friendships.map { it.otherUserId(currentUserId) }.toSet() + currentUserId
    }

    val discoverPeople = remember(directoryEntries, connectedUserIds, searchQuery) {
        val q = searchQuery.trim()
        val qNoAt = q.removePrefix("@").trim()
        directoryEntries.filter { entry ->
            val effectiveTier = entry.effectiveStaffRole().takeIf { it.isStaff() }
                ?: entry.tierEnum()
            !connectedUserIds.contains(entry.userId) &&
                !entry.isBannedOrDeleted() &&
                !entry.isHiddenFromPeopleDiscovery() && (
                q.isEmpty() ||
                    entry.effectiveDisplayName().contains(q, ignoreCase = true) ||
                    entry.displayName.contains(q, ignoreCase = true) ||
                    (qNoAt.isNotEmpty() && (
                        entry.effectiveDisplayName().contains(qNoAt, ignoreCase = true) ||
                            entry.displayName.contains(qNoAt, ignoreCase = true) ||
                            entry.handle.contains(qNoAt, ignoreCase = true)
                        )) ||
                    (effectiveTier == StaffTier.SUPPORT && "support".contains(qNoAt.ifEmpty { q }, ignoreCase = true)) ||
                    (effectiveTier == StaffTier.ADMIN && "admin".contains(qNoAt.ifEmpty { q }, ignoreCase = true))
                )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(start = 0.dp, end = 0.dp, top = 0.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            item(key = "friends_header") {
                val vox = VoxTheme.colors
                Column(modifier = Modifier.fillMaxWidth()) {
                    VoxChatBlockRow {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Friends",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 20.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "${friendships.count { it.isAccepted() }} friends · ${incomingRequests.size} pending",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable {
                                            exactHandleInput = searchQuery.trim().removePrefix("@")
                                            showAddByHandleDialog = true
                                        }
                                        .testTag("friends_add_by_handle_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PersonAdd,
                                                contentDescription = "Add by exact handle",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = if (viewerIsAdult18Plus) "@Add Family" else "@Add Handle",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp
                                                ),
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it.take(40) },
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.hint_search_friends),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = "Search friends",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = "Clear search",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall,
                                shape = RoundedCornerShape(999.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = vox.searchFieldSurface,
                                    unfocusedContainerColor = vox.searchFieldSurface,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = vox.searchFieldBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("friends_search_input")
                            )
                        }
                    }
                }
            }

            // Incoming Friend Requests
            if (incomingRequests.isNotEmpty()) {
                item(key = "incoming_header") {
                    VoxChatBlockSectionHeader(
                        title = "Friend Requests",
                        count = incomingRequests.size,
                        accentColor = MaterialTheme.colorScheme.primary
                    )
                }
                items(incomingRequests, key = { "in_${it.id}" }) { req ->
                    val otherId = req.otherUserId(currentUserId)
                    val name = req.otherName(currentUserId)
                    val handle = req.otherHandle(currentUserId)
                    val color = req.otherColorHex(currentUserId)
                    val tier = req.otherTier(currentUserId)
                    val resolvedReqName = name.ifBlank {
                        handle.takeIf { it.isNotBlank() }?.let { "@$it" } ?: "VOX Member"
                    }
                    val presenceStatus = directoryByUid[otherId]?.displayedStatusFor(
                        viewerIsStaff = viewerIsStaff,
                        nowMillis = nowMillis
                    ) ?: PresenceStatus.OFFLINE
                    val vox = VoxTheme.colors
                    VoxChatBlockRow(
                        backgroundColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)
                            .compositeOver(vox.cardSurface),
                        dividerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
                        modifier = Modifier.clickable { onOpenUserProfile(otherId) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.size(36.dp)) {
                                SpeakingAvatarCircle(
                                    displayName = resolvedReqName,
                                    colorHex = color,
                                    speakingLevel = 0f,
                                    micActive = false,
                                    size = 36.dp,
                                    photoBase64 = directoryPhotoByUid[otherId].orEmpty()
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface)
                                        .padding(1.5.dp)
                                ) {
                                    PresenceStatusDot(
                                        status = presenceStatus,
                                        size = 7.dp,
                                        modifier = Modifier.testTag("friend_request_presence_$otherId")
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = formatStaffPrefixedUsername(
                                            name = resolvedReqName,
                                            tier = tier,
                                            userId = otherId
                                        ),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp
                                        ),
                                        color = usernameColor(tier, userId = otherId),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    StaffTierBadge(tier = tier)
                                }
                                Text(
                                    text = when {
                                        req.familyFriendRequest -> "18+ Family request (@$handle)"
                                        tier == StaffTier.ADMIN -> "Wants to be friends"
                                        else -> "@$handle · Friend request"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = if (req.familyFriendRequest) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    fontWeight = if (req.familyFriendRequest) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { onAcceptFriendRequest(req) }
                                        .padding(horizontal = 2.dp)
                                        .testTag("accept_friend_${req.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Accept",
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "Accept",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp
                                                ),
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { onRemoveOrDeclineFriendship(req) }
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = LiveCoral.copy(alpha = 0.12f),
                                        border = BorderStroke(0.8.dp, LiveCoral.copy(alpha = 0.45f)),
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Decline request",
                                                tint = LiveCoral,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Accepted Friends List
            item(key = "my_friends_header") {
                VoxChatBlockSectionHeader(
                    title = "My Friends",
                    count = acceptedFriends.size,
                    accentColor = MaterialTheme.colorScheme.primary,
                    trailing = if (favoriteFriendsCount > 0) {
                        {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = ModAmber.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = ModAmber,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "$favoriteFriendsCount Favorite${if (favoriteFriendsCount == 1) "" else "s"} pinned",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ModAmber
                                    )
                                }
                            }
                        }
                    } else null
                )
            }

            if (acceptedFriends.isEmpty()) {
                item(key = "friends_empty") {
                    VoxEmptyStateCard(
                        icon = Icons.Rounded.Group,
                        title = stringResource(R.string.empty_friends_title),
                        subtitle = stringResource(R.string.empty_friends_subtitle),
                        actionLabel = "Add by @handle",
                        actionIcon = Icons.Rounded.PersonAdd,
                        onActionClick = {
                            exactHandleInput = searchQuery.trim().removePrefix("@")
                            showAddByHandleDialog = true
                        }
                    )
                }
            } else {
                items(acceptedFriends, key = { "fr_${it.id}" }) { friend ->
                    val otherId = friend.otherUserId(currentUserId)
                    val baseName = friend.otherName(currentUserId)
                    val customNick = friendNicknames[otherId].orEmpty()
                    val name = customNick.ifBlank { baseName }
                    val hasCustomSound = friendCallRingtones.containsKey(otherId) || friendAlertChimes.containsKey(otherId)
                    val isFavoriteFriend = favoriteFriendIds.contains(otherId)
                    val handle = friend.otherHandle(currentUserId)
                    val color = friend.otherColorHex(currentUserId)
                    val tier = friend.otherTier(currentUserId)

                    val resolvedFriendName = name.ifBlank {
                        handle.takeIf { it.isNotBlank() }?.let { "@$it" } ?: "VOX Member"
                    }
                    val presenceStatus = directoryByUid[otherId]?.displayedStatusFor(
                        viewerIsStaff = viewerIsStaff,
                        nowMillis = nowMillis
                    ) ?: PresenceStatus.OFFLINE
                    val vox = VoxTheme.colors
                    VoxChatBlockRow(
                        backgroundColor = if (isFavoriteFriend) {
                            ModAmber.copy(alpha = 0.06f).compositeOver(vox.cardSurface)
                        } else {
                            vox.cardSurface
                        },
                        dividerColor = if (isFavoriteFriend) ModAmber.copy(alpha = 0.45f) else vox.cardBorder,
                        modifier = Modifier.clickable { onOpenUserProfile(otherId) }
                    ) {
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val singleRow = maxWidth >= 380.dp
                            if (singleRow) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 2.dp, top = 3.dp, bottom = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(modifier = Modifier.size(36.dp)) {
                                        SpeakingAvatarCircle(
                                            displayName = resolvedFriendName,
                                            colorHex = color,
                                            speakingLevel = 0f,
                                            micActive = false,
                                            size = 36.dp,
                                            photoBase64 = directoryPhotoByUid[otherId].orEmpty()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.surface)
                                                .padding(1.5.dp)
                                        ) {
                                            PresenceStatusDot(
                                                status = presenceStatus,
                                                size = 7.dp,
                                                modifier = Modifier.testTag("friend_presence_$otherId")
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(1.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = formatStaffPrefixedUsername(
                                                    name = resolvedFriendName,
                                                    tier = tier,
                                                    userId = otherId
                                                ),
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.5.sp
                                                ),
                                                color = usernameColor(tier, userId = otherId),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            StaffTierBadge(tier = tier)
                                        }
                                        Text(
                                            text = buildString {
                                                if (customNick.isNotBlank() && baseName.isNotBlank()) {
                                                    append(baseName)
                                                    append(" · ")
                                                }
                                                if (tier != StaffTier.ADMIN && handle.isNotBlank()) {
                                                    append("@$handle · ")
                                                }
                                                append(presenceStatus.label)
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                            color = when (presenceStatus) {
                                                PresenceStatus.ONLINE -> PresenceOnlineGreen
                                                PresenceStatus.IDLE -> ModAmber
                                                PresenceStatus.OFFLINE -> MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { onMessageUser(otherId, resolvedFriendName, color, tier) },
                                            modifier = Modifier.testTag("chat_friend_$otherId")
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.ChatBubble,
                                                        contentDescription = "Chat with $resolvedFriendName",
                                                        tint = MaterialTheme.colorScheme.onPrimary,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                com.example.notifications.UserFavoritesPrefs.toggleFavoriteFriend(
                                                    context = context,
                                                    userId = currentUserId,
                                                    friendUid = otherId
                                                )
                                            },
                                            modifier = Modifier.testTag("friend_favorite_button_$otherId")
                                        ) {
                                            Icon(
                                                imageVector = if (isFavoriteFriend) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                                contentDescription = if (isFavoriteFriend) "Remove $resolvedFriendName from favorites" else "Favorite $resolvedFriendName",
                                                tint = if (isFavoriteFriend) ModAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { customizingFriendTarget = otherId to baseName },
                                            modifier = Modifier.testTag("friend_customize_sound_$otherId")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.NotificationsActive,
                                                contentDescription = "Customize nickname and sounds for $resolvedFriendName",
                                                tint = if (customNick.isNotBlank() || hasCustomSound) {
                                                    PresenceOnlineGreen
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onRemoveOrDeclineFriendship(friend) }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PersonRemove,
                                                contentDescription = "Remove $resolvedFriendName from friends",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 2.dp),
                                    verticalArrangement = Arrangement.spacedBy(0.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(modifier = Modifier.size(36.dp)) {
                                            SpeakingAvatarCircle(
                                                displayName = resolvedFriendName,
                                                colorHex = color,
                                                speakingLevel = 0f,
                                                micActive = false,
                                                size = 36.dp,
                                                photoBase64 = directoryPhotoByUid[otherId].orEmpty()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.surface)
                                                    .padding(1.5.dp)
                                            ) {
                                                PresenceStatusDot(
                                                    status = presenceStatus,
                                                    size = 7.dp,
                                                    modifier = Modifier.testTag("friend_presence_$otherId")
                                                )
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(1.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = formatStaffPrefixedUsername(
                                                        name = resolvedFriendName,
                                                        tier = tier,
                                                        userId = otherId
                                                    ),
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.5.sp
                                                    ),
                                                    color = usernameColor(tier, userId = otherId),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                StaffTierBadge(tier = tier)
                                            }
                                            Text(
                                                text = buildString {
                                                    if (customNick.isNotBlank() && baseName.isNotBlank()) {
                                                        append(baseName)
                                                        append(" · ")
                                                    }
                                                    if (tier != StaffTier.ADMIN && handle.isNotBlank()) {
                                                        append("@$handle · ")
                                                    }
                                                    append(presenceStatus.label)
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                                color = when (presenceStatus) {
                                                    PresenceStatus.ONLINE -> PresenceOnlineGreen
                                                    PresenceStatus.IDLE -> ModAmber
                                                    PresenceStatus.OFFLINE -> MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .clickable { onMessageUser(otherId, resolvedFriendName, color, tier) }
                                                .padding(horizontal = 2.dp)
                                                .testTag("chat_friend_$otherId"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = MaterialTheme.colorScheme.primary
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.ChatBubble,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onPrimary,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Text(
                                                        text = "Chat",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 11.sp
                                                        ),
                                                        color = MaterialTheme.colorScheme.onPrimary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = {
                                                com.example.notifications.UserFavoritesPrefs.toggleFavoriteFriend(
                                                    context = context,
                                                    userId = currentUserId,
                                                    friendUid = otherId
                                                )
                                            },
                                            modifier = Modifier.testTag("friend_favorite_button_$otherId")
                                        ) {
                                            Icon(
                                                imageVector = if (isFavoriteFriend) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                                contentDescription = if (isFavoriteFriend) "Remove $resolvedFriendName from favorites" else "Favorite $resolvedFriendName",
                                                tint = if (isFavoriteFriend) ModAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { customizingFriendTarget = otherId to baseName },
                                            modifier = Modifier.testTag("friend_customize_sound_$otherId")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.NotificationsActive,
                                                contentDescription = "Customize nickname and sounds for $resolvedFriendName",
                                                tint = if (customNick.isNotBlank() || hasCustomSound) {
                                                    PresenceOnlineGreen
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onRemoveOrDeclineFriendship(friend) }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PersonRemove,
                                                contentDescription = "Remove $resolvedFriendName from friends",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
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

            // Outgoing Sent Requests
            if (outgoingRequests.isNotEmpty()) {
                item(key = "outgoing_header") {
                    VoxChatBlockSectionHeader(
                        title = "Sent Requests",
                        count = outgoingRequests.size,
                        accentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(outgoingRequests, key = { "out_${it.id}" }) { req ->
                    val otherId = req.otherUserId(currentUserId)
                    val name = req.otherName(currentUserId)
                    val handle = req.otherHandle(currentUserId)
                    val color = req.otherColorHex(currentUserId)
                    val tier = req.otherTier(currentUserId)
                    val presenceStatus = directoryByUid[otherId]?.displayedStatusFor(
                        viewerIsStaff = viewerIsStaff,
                        nowMillis = nowMillis
                    ) ?: PresenceStatus.OFFLINE

                    VoxChatBlockRow {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 8.dp, top = 3.dp, bottom = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.size(36.dp)) {
                                SpeakingAvatarCircle(
                                    displayName = name,
                                    colorHex = color,
                                    speakingLevel = 0f,
                                    micActive = false,
                                    size = 36.dp,
                                    photoBase64 = directoryPhotoByUid[otherId].orEmpty()
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface)
                                        .padding(1.5.dp)
                                ) {
                                    PresenceStatusDot(
                                        status = presenceStatus,
                                        size = 7.dp,
                                        modifier = Modifier.testTag("outgoing_friend_presence_$otherId")
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = formatStaffPrefixedUsername(
                                        name = name,
                                        tier = tier,
                                        userId = otherId
                                    ),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp
                                    ),
                                    color = usernameColor(tier, userId = otherId),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (tier == StaffTier.ADMIN) {
                                        "Pending"
                                    } else {
                                        "@$handle · Pending"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { onRemoveOrDeclineFriendship(req) }
                                    .padding(horizontal = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = "Cancel",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Find & Add Friends (Directory)
            item(key = "discover_header") {
                VoxChatBlockSectionHeader(
                    title = "Add Friends",
                    count = discoverPeople.size,
                    accentColor = MaterialTheme.colorScheme.primary
                )
            }

            if (discoverPeople.isEmpty()) {
                item(key = "discover_empty") {
                    VoxChatBlockRow {
                        Text(
                            text = "No new people match your search right now. Anyone who signs into VOX appears here automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                        )
                    }
                }
            } else {
                items(discoverPeople, key = { "dir_${it.userId}" }) { person ->
                    val tier = person.tierEnum()
                    val resolvedPersonName = person.effectiveDisplayName()
                        .ifBlank { person.displayName }
                        .ifBlank { person.handle.takeIf { it.isNotBlank() }?.let { "@$it" } ?: "VOX Member" }
                    val presenceStatus = person.displayedStatusFor(
                        viewerIsStaff = viewerIsStaff,
                        nowMillis = nowMillis
                    )
                    VoxChatBlockRow(
                        modifier = Modifier.clickable { onOpenUserProfile(person.userId) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.size(36.dp)) {
                                SpeakingAvatarCircle(
                                    displayName = resolvedPersonName,
                                    colorHex = person.avatarColorHex,
                                    speakingLevel = 0f,
                                    micActive = false,
                                    size = 36.dp,
                                    photoBase64 = person.photoBase64
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface)
                                        .padding(1.5.dp)
                                ) {
                                    PresenceStatusDot(
                                        status = presenceStatus,
                                        size = 7.dp,
                                        modifier = Modifier.testTag("directory_presence_${person.userId}")
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = formatStaffPrefixedUsername(
                                            name = resolvedPersonName,
                                            tier = tier,
                                            userId = person.userId
                                        ),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp
                                        ),
                                        color = usernameColor(tier, isPro = person.isProActive(), userId = person.userId),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    StaffTierBadge(tier = tier)
                                }
                                Text(
                                    text = if (tier == StaffTier.ADMIN || person.handle.isBlank()) {
                                        presenceStatus.label
                                    } else {
                                        "@${person.handle} · ${presenceStatus.label}"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = if (tier == StaffTier.ADMIN || person.handle.isBlank()) {
                                        when (presenceStatus) {
                                            PresenceStatus.ONLINE -> PresenceOnlineGreen
                                            PresenceStatus.IDLE -> ModAmber
                                            PresenceStatus.OFFLINE -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { onSendFriendRequest(person) }
                                        .padding(horizontal = 2.dp)
                                        .testTag("add_friend_${person.userId}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PersonAdd,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "Add",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp
                                                ),
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        onMessageUser(
                                            person.userId,
                                            resolvedPersonName,
                                            person.avatarColorHex,
                                            tier
                                        )
                                    },
                                    modifier = Modifier.testTag("message_person_${person.userId}")
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.ChatBubble,
                                                contentDescription = "Message $resolvedPersonName",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "friends_bottom_spacer") {
                Spacer(modifier = Modifier.height(72.dp))
            }
        }
    }

    if (showAddByHandleDialog) {
        val cleanHandle = exactHandleInput.trim().removePrefix("@").trim()
        val matchingPeople = remember(directoryEntries, connectedUserIds, cleanHandle) {
            directoryEntries.filter { entry ->
                val resolvedName = entry.effectiveDisplayName().ifBlank { entry.displayName }
                !connectedUserIds.contains(entry.userId) && (
                    cleanHandle.isEmpty() ||
                        resolvedName.contains(cleanHandle, ignoreCase = true) ||
                        entry.displayName.contains(cleanHandle, ignoreCase = true) ||
                        (entry.tierEnum() != StaffTier.ADMIN && entry.handle.contains(cleanHandle, ignoreCase = true))
                    )
            }.take(30)
        }
        Dialog(
            onDismissRequest = { showAddByHandleDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            val vox = VoxTheme.colors
            val popupStyle = VoxTheme.popupStyle
            Surface(
                shape = popupStyle.dialogShape,
                color = popupStyle.surfaceColor(vox),
                tonalElevation = 0.dp,
                shadowElevation = popupStyle.shadowElevation,
                border = popupStyle.borderStroke(vox, MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .widthIn(max = 520.dp)
                    .testTag("add_by_handle_dialog")
            ) {
                VoxLayoutAccentFrame(accentColor = MaterialTheme.colorScheme.primary) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonAdd,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = if (viewerIsAdult18Plus) {
                                "Add Relative or Family Friend"
                            } else {
                                "Add Friend"
                            },
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { showAddByHandleDialog = false },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close")
                        }
                    }
                    Text(
                        text = if (viewerIsAdult18Plus) {
                            "Search or pick a username below, or enter their exact @handle. If they are under 18, they must confirm you are a relative or family friend when accepting."
                        } else {
                            "Pick a username below or enter someone's exact @handle to send a friend request."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = exactHandleInput,
                        onValueChange = { exactHandleInput = it.replace(" ", "").take(32) },
                        label = { Text("Search or enter @handle") },
                        placeholder = { Text("@username") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_by_handle_input")
                    )
                    if (matchingPeople.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            matchingPeople.forEach { person ->
                                val tier = person.tierEnum()
                                val resolvedName = person.effectiveDisplayName()
                                    .ifBlank { person.displayName }
                                    .ifBlank { person.handle.takeIf { it.isNotBlank() }?.let { "@$it" } ?: "VOX Member" }
                                VoxChatBlockRow(
                                    modifier = Modifier
                                        .clickable {
                                            onSendFriendRequest(person)
                                            showAddByHandleDialog = false
                                            exactHandleInput = ""
                                        }
                                        .testTag("handle_dialog_user_${person.userId}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        SpeakingAvatarCircle(
                                            displayName = resolvedName,
                                            colorHex = person.avatarColorHex,
                                            speakingLevel = 0f,
                                            micActive = false,
                                            size = 38.dp,
                                            photoBase64 = person.photoBase64,
                                            userId = person.userId
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = formatStaffPrefixedUsername(
                                                    name = resolvedName,
                                                    tier = tier,
                                                    userId = person.userId
                                                ),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = usernameColor(tier, isPro = person.isProActive(), userId = person.userId),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (tier != StaffTier.ADMIN && person.handle.isNotBlank()) {
                                                Text(
                                                    text = "@${person.handle}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Add",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { showAddByHandleDialog = false },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                if (cleanHandle.length >= 2) {
                                    onSendFriendRequestByHandle(cleanHandle)
                                    showAddByHandleDialog = false
                                    exactHandleInput = ""
                                }
                            },
                            enabled = cleanHandle.length >= 2,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("confirm_add_by_handle_button")
                        ) {
                            Text("Send Request")
                        }
                    }
                }
                }
            }
        }
    }

    customizingFriendTarget?.let { (targetUid, targetOriginalName) ->
        com.example.ui.components.FriendCustomizationDialog(
            friendUserId = targetUid,
            originalName = targetOriginalName,
            onDismiss = { customizingFriendTarget = null }
        )
    }
}
