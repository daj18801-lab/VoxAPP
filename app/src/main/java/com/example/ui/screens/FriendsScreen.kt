package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import com.example.ui.components.VoxEmptyStateCard
import com.example.ui.components.rememberPresenceClockMillis
import com.example.ui.components.usernameColor
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.PresenceOnlineGreen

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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "company_roster_header") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Business,
                                        contentDescription = "Company Team Friends List",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${userProfile.companyName.ifBlank { "Company" }} Team",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${teamMemberIds.size} members in your company group chat",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Button(
                                onClick = onOpenCompanyDm,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("team_friends_open_company_dm_button")
                            ) {
                                Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Open Company Group DM")
                            }
                        }
                    }
                }

                if (teamMemberIds.isEmpty()) {
                    item(key = "company_roster_empty") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Syncing your company group members…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(18.dp)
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

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("company_team_member_$memberUid")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SpeakingAvatarCircle(
                                    displayName = displayName,
                                    colorHex = entry?.avatarColorHex ?: "#0088FF",
                                    speakingLevel = 0f,
                                    micActive = false,
                                    size = 44.dp,
                                    photoBase64 = entry?.photoBase64.orEmpty(),
                                    userId = memberUid
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        PresenceStatusDot(status = status)
                                        Text(
                                            text = if (memberUid == currentUserId) "$displayName (You)" else displayName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = roleColor,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (isDnd) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = LiveCoral.copy(alpha = 0.15f)
                                            ) {
                                                Text(
                                                    text = "DND",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = LiveCoral,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (memberUid != currentUserId) {
                                    OutlinedButton(
                                        onClick = {
                                            onStartTeamOneOnOneDm(
                                                memberUid,
                                                displayName,
                                                entry?.avatarColorHex ?: "#0088FF",
                                                entry?.tierEnum() ?: StaffTier.USER
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("team_member_dm_button_$memberUid")
                                    ) {
                                        Text(
                                            text = "DM",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                        )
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
        directoryEntries.filter { entry ->
            !connectedUserIds.contains(entry.userId) && (
                q.isEmpty() ||
                    entry.displayName.contains(q, ignoreCase = true) ||
                    (entry.tierEnum() != StaffTier.ADMIN && entry.handle.contains(q, ignoreCase = true))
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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "friends_header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Friends",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${friendships.count { it.isAccepted() }} friends · ${incomingRequests.size} pending requests",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Group,
                                    contentDescription = "Friends hub",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it.take(40) },
                        placeholder = { Text(stringResource(R.string.hint_search_friends)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search friends",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(999.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("friends_search_input")
                    )

                    Surface(
                        onClick = {
                            exactHandleInput = searchQuery.trim().removePrefix("@")
                            showAddByHandleDialog = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("friends_add_by_handle_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PersonAdd,
                                contentDescription = "Add by exact handle",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (viewerIsAdult18Plus) {
                                        "Add Relative or Family Friend by @handle"
                                    } else {
                                        "Add Someone by Exact @handle"
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (viewerIsAdult18Plus) {
                                        "Know an under-18 relative or family friend's @handle? Enter it here to send a request."
                                    } else {
                                        "Send a friend request directly by entering their @handle."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "@Add",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Incoming Friend Requests
            if (incomingRequests.isNotEmpty()) {
                item(key = "incoming_header") {
                    Text(
                        text = "Friend Requests (${incomingRequests.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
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
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        shadowElevation = 2.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenUserProfile(otherId) }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SpeakingAvatarCircle(
                                    displayName = resolvedReqName,
                                    colorHex = color,
                                    speakingLevel = 0f,
                                    micActive = false,
                                    size = 46.dp,
                                    photoBase64 = directoryPhotoByUid[otherId].orEmpty()
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    val presenceStatus = directoryByUid[otherId]?.displayedStatusFor(
                                        viewerIsStaff = viewerIsStaff,
                                        nowMillis = nowMillis
                                    ) ?: PresenceStatus.OFFLINE
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        PresenceStatusDot(
                                            status = presenceStatus,
                                            modifier = Modifier.testTag("friend_request_presence_$otherId")
                                        )
                                        Text(
                                            text = resolvedReqName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = usernameColor(tier, userId = otherId),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        StaffTierBadge(tier = tier)
                                    }
                                    Text(
                                        text = when {
                                            req.familyFriendRequest -> "18+ Relative / Family Friend request (@$handle)"
                                            tier == StaffTier.ADMIN -> "Wants to be friends"
                                            else -> "@$handle wants to be friends"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (req.familyFriendRequest) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        fontWeight = if (req.familyFriendRequest) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { onAcceptFriendRequest(req) },
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 42.dp)
                                        .testTag("accept_friend_${req.id}")
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = "Accept", modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Accept", style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = { onRemoveOrDeclineFriendship(req) },
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier.heightIn(min = 42.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Decline request",
                                        tint = LiveCoral,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Decline", style = MaterialTheme.typography.labelMedium, color = LiveCoral)
                                }
                            }
                        }
                    }
                }
            }

            // Accepted Friends List
            item(key = "my_friends_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "My Friends (${acceptedFriends.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (favoriteFriendsCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ModAmber.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = ModAmber,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "$favoriteFriendsCount Favorite${if (favoriteFriendsCount == 1) "" else "s"} pinned first",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ModAmber
                                )
                            }
                        }
                    }
                }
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
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isFavoriteFriend) 1.4.dp else 1.dp,
                            color = if (isFavoriteFriend) ModAmber.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenUserProfile(otherId) }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SpeakingAvatarCircle(
                                    displayName = resolvedFriendName,
                                    colorHex = color,
                                    speakingLevel = 0f,
                                    micActive = false,
                                    size = 48.dp,
                                    photoBase64 = directoryPhotoByUid[otherId].orEmpty()
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                val presenceStatus = directoryByUid[otherId]?.displayedStatusFor(
                                    viewerIsStaff = viewerIsStaff,
                                    nowMillis = nowMillis
                                ) ?: PresenceStatus.OFFLINE
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        PresenceStatusDot(
                                            status = presenceStatus,
                                            modifier = Modifier.testTag("friend_presence_$otherId")
                                        )
                                        Text(
                                            text = resolvedFriendName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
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
                                        style = MaterialTheme.typography.bodySmall,
                                        color = when (presenceStatus) {
                                            PresenceStatus.ONLINE -> PresenceOnlineGreen
                                            PresenceStatus.IDLE -> ModAmber
                                            PresenceStatus.OFFLINE -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Button(
                                    onClick = { onMessageUser(otherId, resolvedFriendName, color, tier) },
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 42.dp)
                                        .testTag("chat_friend_$otherId")
                                ) {
                                    Icon(Icons.Rounded.ChatBubble, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Chat", style = MaterialTheme.typography.labelMedium)
                                }
                                IconButton(
                                    onClick = {
                                        com.example.notifications.UserFavoritesPrefs.toggleFavoriteFriend(
                                            context = context,
                                            userId = currentUserId,
                                            friendUid = otherId
                                        )
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("friend_favorite_button_$otherId")
                                ) {
                                    Icon(
                                        imageVector = if (isFavoriteFriend) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                        contentDescription = if (isFavoriteFriend) "Remove $resolvedFriendName from favorites" else "Favorite $resolvedFriendName",
                                        tint = if (isFavoriteFriend) ModAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { customizingFriendTarget = otherId to baseName },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("friend_customize_sound_$otherId")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = "Customize nickname and sounds for $resolvedFriendName",
                                        tint = if (customNick.isNotBlank() || hasCustomSound) {
                                            PresenceOnlineGreen
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveOrDeclineFriendship(friend) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PersonRemove,
                                        contentDescription = "Remove $resolvedFriendName from friends",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Outgoing Sent Requests
            if (outgoingRequests.isNotEmpty()) {
                item(key = "outgoing_header") {
                    Text(
                        text = "Sent Requests (${outgoingRequests.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SpeakingAvatarCircle(
                                displayName = name,
                                colorHex = color,
                                speakingLevel = 0f,
                                micActive = false,
                                size = 42.dp,
                                photoBase64 = directoryPhotoByUid[otherId].orEmpty()
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    PresenceStatusDot(
                                        status = presenceStatus,
                                        modifier = Modifier.testTag("outgoing_friend_presence_$otherId")
                                    )
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = usernameColor(tier, userId = otherId),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = if (tier == StaffTier.ADMIN) {
                                        "Request pending"
                                    } else {
                                        "@$handle · Request pending"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = { onRemoveOrDeclineFriendship(req) },
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text("Cancel", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // Find & Add Friends (Directory)
            item(key = "discover_header") {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Add Friends (${discoverPeople.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (discoverPeople.isEmpty()) {
                item(key = "discover_empty") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No new people match your search right now. Anyone who signs into VOX appears here automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(discoverPeople, key = { "dir_${it.userId}" }) { person ->
                    val tier = person.tierEnum()
                    val resolvedPersonName = person.effectiveDisplayName()
                        .ifBlank { person.displayName }
                        .ifBlank { person.handle.takeIf { it.isNotBlank() }?.let { "@$it" } ?: "VOX Member" }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenUserProfile(person.userId) }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SpeakingAvatarCircle(
                                    displayName = resolvedPersonName,
                                    colorHex = person.avatarColorHex,
                                    speakingLevel = 0f,
                                    micActive = false,
                                    size = 46.dp,
                                    photoBase64 = person.photoBase64
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                val presenceStatus = person.displayedStatusFor(
                                    viewerIsStaff = viewerIsStaff,
                                    nowMillis = nowMillis
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        PresenceStatusDot(
                                            status = presenceStatus,
                                            modifier = Modifier.testTag("directory_presence_${person.userId}")
                                        )
                                        Text(
                                            text = resolvedPersonName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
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
                                        style = MaterialTheme.typography.bodySmall,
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
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onMessageUser(
                                            person.userId,
                                            resolvedPersonName,
                                            person.avatarColorHex,
                                            tier
                                        )
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 42.dp)
                                        .testTag("message_person_${person.userId}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChatBubble,
                                        contentDescription = "Message $resolvedPersonName",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Message", style = MaterialTheme.typography.labelMedium)
                                }
                                Button(
                                    onClick = { onSendFriendRequest(person) },
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 42.dp)
                                        .testTag("add_friend_${person.userId}")
                                ) {
                                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add Friend", style = MaterialTheme.typography.labelMedium)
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
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .widthIn(max = 520.dp)
                    .testTag("add_by_handle_dialog")
            ) {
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
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            matchingPeople.forEach { person ->
                                val tier = person.tierEnum()
                                val resolvedName = person.effectiveDisplayName()
                                    .ifBlank { person.displayName }
                                    .ifBlank { person.handle.takeIf { it.isNotBlank() }?.let { "@$it" } ?: "VOX Member" }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier
                                        .fillMaxWidth()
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
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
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
                                                text = resolvedName,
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

    customizingFriendTarget?.let { (targetUid, targetOriginalName) ->
        com.example.ui.components.FriendCustomizationDialog(
            friendUserId = targetUid,
            originalName = targetOriginalName,
            onDismiss = { customizingFriendTarget = null }
        )
    }
}
