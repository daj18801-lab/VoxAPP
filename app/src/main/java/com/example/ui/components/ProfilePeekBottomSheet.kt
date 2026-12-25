package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Female
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Male
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.Flow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DirectoryEntry
import com.example.data.Friendship
import com.example.data.PresenceStatus
import com.example.data.ProTier
import com.example.data.ProfilePost
import com.example.data.StaffTier
import com.example.data.UserSex
import com.example.media.StoryViewTracker
import com.example.notifications.UserFavoritesPrefs
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.PresenceOnlineGreen
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxTheme

@Stable
fun interface ProfileViewRecorder {
    fun recordProfileView(targetUserId: String)
}

val LocalProfileViewRecorder = compositionLocalOf<ProfileViewRecorder?> { null }

@Stable
fun interface DirectoryEntryObserver {
    fun observeDirectoryEntry(targetUserId: String): Flow<DirectoryEntry?>
}

val LocalDirectoryEntryObserver = compositionLocalOf<DirectoryEntryObserver?> { null }

/**
 * Builds a [UserStoryGroup] for a single target user from the active 24-hour stories list,
 * honoring friends-only Story privacy so Profile Peek sheets can launch the Story viewer
 * directly over a live Room or DM without navigating away.
 */
fun buildStoryGroupForTargetUser(
    targetUserId: String,
    activeStories: List<ProfilePost>,
    directoryEntry: DirectoryEntry?,
    currentUserId: String,
    isViewerStaff: Boolean,
    isAcceptedFriend: Boolean,
    fallbackDisplayName: String = "",
    fallbackColorHex: String = "#0088FF",
    fallbackPhotoBase64: String = "",
    fallbackTier: StaffTier = StaffTier.USER
): UserStoryGroup? {
    if (targetUserId.isBlank()) return null
    val nowMs = System.currentTimeMillis()
    val cutoffMs = nowMs - 24L * 60L * 60L * 1000L
    val userStories = activeStories
        .filter { post ->
            if (post.authorId != targetUserId || !post.isStory()) return@filter false
            val createdMs = post.createdAt?.toDate()?.time ?: nowMs
            if (createdMs < cutoffMs) return@filter false
            val friendsOnly = post.isFriendsOnlyStory() || (directoryEntry?.storyFriendsOnly == true)
            if (!friendsOnly) true
            else targetUserId == currentUserId || isViewerStaff || isAcceptedFriend
        }
        .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }

    if (userStories.isEmpty()) return null
    val first = userStories.first()
    val resolvedName = directoryEntry?.effectiveDisplayName()?.ifBlank { null }
        ?: fallbackDisplayName.ifBlank { null }
        ?: first.authorName.ifBlank { "Member" }
    return UserStoryGroup(
        authorId = targetUserId,
        authorName = resolvedName,
        authorHandle = directoryEntry?.handle?.trim().orEmpty().ifBlank { first.authorHandle },
        authorColorHex = directoryEntry?.avatarColorHex?.ifBlank { null }
            ?: fallbackColorHex.ifBlank { "#0088FF" },
        authorPhotoBase64 = directoryEntry?.photoBase64?.ifBlank { null }
            ?: fallbackPhotoBase64,
        authorTier = directoryEntry?.tierEnum() ?: fallbackTier,
        stories = userStories,
        isOnline = directoryEntry?.isCurrentlyOnline() == true,
        hasUnviewed = true,
        isFriendsOnly = userStories.any { it.isFriendsOnlyStory() } || (directoryEntry?.storyFriendsOnly == true)
    )
}

/**
 * Context-preserving Profile & 24-Hour Story Popover Sheet.
 * Opens cleanly over a live Room or DM when tapping a user's avatar, showing bio,
 * Staff/Pro/Room tier badges, presence, favorite pin toggle, and 24-hour Story preview.
 * Dismissing returns straight back to the conversation without reloading or leaving the room.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfilePeekBottomSheet(
    targetUserId: String,
    directoryEntry: DirectoryEntry?,
    fallbackDisplayName: String,
    fallbackColorHex: String = "#0088FF",
    fallbackPhotoBase64: String = "",
    fallbackTier: StaffTier = StaffTier.USER,
    fallbackAge: Int = 0,
    fallbackSex: UserSex = UserSex.UNSPECIFIED,
    roleSubtitle: String = "",
    isRoomLeader: Boolean = false,
    currentUserId: String,
    isViewerStaff: Boolean = false,
    friendship: Friendship?,
    activeStories: List<ProfilePost>,
    recentPosts: List<ProfilePost> = emptyList(),
    onLoadRecentPosts: (suspend (String) -> List<ProfilePost>)? = null,
    onOpenPost: ((ProfilePost) -> Unit)? = null,
    showMessageButton: Boolean = true,
    onWatchStory: (UserStoryGroup) -> Unit,
    onAddFriend: ((DirectoryEntry) -> Unit)? = null,
    onAcceptFriendRequest: ((Friendship) -> Unit)? = null,
    onMessageUser: (() -> Unit)? = null,
    onOpenFullProfile: (() -> Unit)? = null,
    onOpenStaffAdminMenu: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val profileViewRecorder = LocalProfileViewRecorder.current
    val directoryEntryObserver = LocalDirectoryEntryObserver.current
    val liveDirectoryEntry by produceState<DirectoryEntry?>(
        initialValue = null,
        key1 = targetUserId,
        key2 = directoryEntryObserver
    ) {
        value = null
        if (targetUserId.isNotBlank() && directoryEntryObserver != null) {
            directoryEntryObserver.observeDirectoryEntry(targetUserId).collect { fresh ->
                value = fresh
            }
        }
    }
    val effectiveDirectoryEntry = remember(directoryEntry, liveDirectoryEntry) {
        when {
            liveDirectoryEntry != null && directoryEntry != null -> {
                liveDirectoryEntry!!.copy(
                    lastActiveAt = liveDirectoryEntry!!.lastActiveAt ?: directoryEntry.lastActiveAt,
                    updatedAt = liveDirectoryEntry!!.updatedAt ?: directoryEntry.updatedAt
                )
            }
            liveDirectoryEntry != null -> liveDirectoryEntry
            else -> directoryEntry
        }
    }
    LaunchedEffect(currentUserId) {
        UserFavoritesPrefs.ensureLoaded(context, currentUserId)
    }
    LaunchedEffect(targetUserId, currentUserId, profileViewRecorder) {
        if (targetUserId.isNotBlank() && targetUserId != currentUserId) {
            profileViewRecorder?.recordProfileView(targetUserId)
        }
    }
    val favoriteFriendIds by UserFavoritesPrefs.favoriteFriendIds.collectAsStateWithLifecycle()
    val isFavorite = favoriteFriendIds.contains(targetUserId)

    val isSelf = targetUserId == currentUserId
    val isDisguisedAdminForViewer = !isSelf && (
        effectiveDirectoryEntry?.isAdminIdentityDisguised() == true ||
            targetUserId in LocalDisguisedAdminUserIds.current
        )
    val resolvedName = effectiveDirectoryEntry?.effectiveDisplayName()?.ifBlank { null }
        ?: resolveLiveDisplayName(targetUserId, fallbackDisplayName).ifBlank { "Member" }
    val resolvedHandle = if (isDisguisedAdminForViewer) {
        effectiveDirectoryEntry?.effectiveHandle()?.trim().orEmpty()
    } else {
        effectiveDirectoryEntry?.handle?.trim().orEmpty()
    }
    val resolvedBio = if (isDisguisedAdminForViewer) {
        ""
    } else {
        effectiveDirectoryEntry?.effectiveBio()?.trim().orEmpty()
    }
    val resolvedAge = if (isDisguisedAdminForViewer) {
        0
    } else {
        (effectiveDirectoryEntry?.effectiveAge() ?: 0).takeIf { it in 13..120 }
            ?: fallbackAge.takeIf { it in 13..120 }
            ?: 0
    }
    val resolvedSex = if (isDisguisedAdminForViewer) {
        UserSex.UNSPECIFIED
    } else {
        effectiveDirectoryEntry?.sexEnum()?.takeIf { it != UserSex.UNSPECIFIED }
            ?: fallbackSex
    }
    val resolvedColorHex = effectiveDirectoryEntry?.avatarColorHex?.ifBlank { null }
        ?: fallbackColorHex.ifBlank { "#0088FF" }
    val resolvedPhoto = if (isDisguisedAdminForViewer) {
        ""
    } else {
        effectiveDirectoryEntry?.effectivePhotoBase64()?.ifBlank { null }
            ?: fallbackPhotoBase64
    }
    val rawResolvedTier = effectiveDirectoryEntry?.tierEnum() ?: fallbackTier
    val resolvedTier = if (isDisguisedAdminForViewer) {
        LocalEffectiveStaffTiersByUserId.current[targetUserId]
            ?.takeIf { it != StaffTier.ADMIN }
            ?: rawResolvedTier.takeIf { it != StaffTier.ADMIN }
            ?: StaffTier.USER
    } else {
        rawResolvedTier
    }
    val effectiveRoleSubtitle = if (isDisguisedAdminForViewer && (
            roleSubtitle.contains("Admin", ignoreCase = true) ||
                roleSubtitle.contains("Owner", ignoreCase = true)
            )
    ) {
        ""
    } else {
        roleSubtitle
    }
    val isProActive = effectiveDirectoryEntry?.isProActive() == true
    val effectiveProTier = effectiveDirectoryEntry?.effectiveProTier() ?: ProTier.FREE
    val isBoosted = !isDisguisedAdminForViewer && effectiveDirectoryEntry?.isProfileBoosted() == true
    val nowMillis = rememberPresenceClockMillis(intervalMs = 15_000L)
    val effectiveViewerStaffForPresence = isViewerStaff && !isDisguisedAdminForViewer
    val presenceStatus = effectiveDirectoryEntry?.displayedStatusFor(
        viewerIsStaff = effectiveViewerStaffForPresence,
        nowMillis = nowMillis
    ) ?: PresenceStatus.OFFLINE
    val lastSeenLabel = effectiveDirectoryEntry?.lastSeenText(
        viewerIsStaff = effectiveViewerStaffForPresence,
        nowMillis = nowMillis
    )
    val isDnd = effectiveDirectoryEntry?.doNotDisturb == true

    val initialUserPosts = remember(targetUserId, recentPosts, isDisguisedAdminForViewer) {
        if (isDisguisedAdminForViewer) {
            emptyList()
        } else {
            recentPosts
                .filter { it.authorId == targetUserId && !it.isStory() }
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                .take(3)
        }
    }
    var loadedUserPosts by remember(targetUserId, isDisguisedAdminForViewer) { mutableStateOf(initialUserPosts) }
    var isLoadingRecentPosts by remember(targetUserId, isDisguisedAdminForViewer) { mutableStateOf(false) }

    LaunchedEffect(targetUserId, initialUserPosts, isDisguisedAdminForViewer) {
        if (isDisguisedAdminForViewer) {
            loadedUserPosts = emptyList()
        } else if (initialUserPosts.isNotEmpty() && loadedUserPosts.isEmpty()) {
            loadedUserPosts = initialUserPosts
        }
    }
    LaunchedEffect(targetUserId, onLoadRecentPosts, isDisguisedAdminForViewer) {
        if (isDisguisedAdminForViewer) {
            loadedUserPosts = emptyList()
            isLoadingRecentPosts = false
            return@LaunchedEffect
        }
        if (onLoadRecentPosts != null && targetUserId.isNotBlank()) {
            isLoadingRecentPosts = loadedUserPosts.isEmpty()
            val fetched = runCatching { onLoadRecentPosts(targetUserId) }
                .getOrNull()
                .orEmpty()
                .filter { it.authorId == targetUserId && !it.isStory() }
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                .take(3)
            if (fetched.isNotEmpty()) {
                loadedUserPosts = fetched
            } else if (initialUserPosts.isEmpty()) {
                loadedUserPosts = emptyList()
            }
            isLoadingRecentPosts = false
        }
    }

    val friendAccepted = friendship?.isAccepted() == true
    val friendIncoming = friendship?.isIncomingFor(currentUserId) == true
    val friendOutgoing = friendship?.isOutgoingFor(currentUserId) == true

    val storyGroup = remember(
        targetUserId,
        activeStories,
        effectiveDirectoryEntry,
        currentUserId,
        isViewerStaff,
        friendAccepted,
        resolvedName,
        resolvedColorHex,
        resolvedPhoto,
        resolvedTier,
        isDisguisedAdminForViewer
    ) {
        if (isDisguisedAdminForViewer) {
            null
        } else {
            buildStoryGroupForTargetUser(
                targetUserId = targetUserId,
                activeStories = activeStories,
                directoryEntry = effectiveDirectoryEntry,
                currentUserId = currentUserId,
                isViewerStaff = isViewerStaff,
                isAcceptedFriend = friendAccepted,
                fallbackDisplayName = resolvedName,
                fallbackColorHex = resolvedColorHex,
                fallbackPhotoBase64 = resolvedPhoto,
                fallbackTier = resolvedTier
            )
        }
    }

    LaunchedEffect(context) {
        StoryViewTracker.load(context)
    }
    val viewedStoryIds by StoryViewTracker.viewedIds.collectAsStateWithLifecycle()
    val hasUnseenStory = remember(storyGroup, viewedStoryIds) {
        storyGroup != null && storyGroup.stories.any { it.id !in viewedStoryIds }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val vox = VoxTheme.colors
    val popup = VoxTheme.popupStyle

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = popup.surfaceColor(vox),
        shape = popup.sheetShape,
        modifier = Modifier.testTag("profile_peek_bottom_sheet")
    ) {
        EnableVolumeDownPttInDialog()
        VoxLayoutTopAccentStrip()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 14.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row: Avatar (with animated 24h Story ring if active) + Identity + Favorite Star + Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .then(
                            if (storyGroup != null) {
                                val ringBrush = if (hasUnseenStory) {
                                    Brush.sweepGradient(listOf(LiveCoral, ModAmber, VoiceCyan, LiveCoral))
                                } else {
                                    Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.outlineVariant,
                                            MaterialTheme.colorScheme.outline
                                        )
                                    )
                                }
                                Modifier
                                    .border(2.5.dp, ringBrush, CircleShape)
                                    .padding(3.5.dp)
                                    .clip(CircleShape)
                                    .clickable { onWatchStory(storyGroup) }
                                    .testTag("profile_peek_avatar_story_trigger")
                            } else {
                                Modifier
                            }
                        )
                ) {
                    SpeakingAvatarCircle(
                        displayName = resolvedName,
                        colorHex = resolvedColorHex,
                        speakingLevel = 0f,
                        micActive = false,
                        size = if (storyGroup != null) 46.dp else 50.dp,
                        photoBase64 = resolvedPhoto,
                        userId = targetUserId
                    )
                    // Presence dot
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(2.dp)
                    ) {
                        PresenceStatusDot(
                            status = presenceStatus,
                            size = 11.dp
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isSelf) "$resolvedName (You)" else resolvedName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = usernameColor(
                                tier = resolvedTier,
                                isRoomLeader = isRoomLeader,
                                userId = targetUserId
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        StaffTierBadge(tier = resolvedTier, userId = targetUserId)
                    }
                    if (resolvedHandle.isNotBlank()) {
                        Text(
                            text = "@$resolvedHandle",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = when {
                            isDnd && !lastSeenLabel.isNullOrBlank() -> "Do Not Disturb · $lastSeenLabel"
                            isDnd -> "Do Not Disturb"
                            effectiveViewerStaffForPresence && effectiveDirectoryEntry?.isHidingTrueOnlineStatus(nowMillis) == true && !lastSeenLabel.isNullOrBlank() ->
                                "Online (Appearing ${effectiveDirectoryEntry.appearanceStatusEnum().label} · $lastSeenLabel)"
                            presenceStatus == PresenceStatus.ONLINE -> "Online"
                            presenceStatus == PresenceStatus.IDLE && !lastSeenLabel.isNullOrBlank() ->
                                "${presenceStatus.label} · $lastSeenLabel"
                            !lastSeenLabel.isNullOrBlank() -> lastSeenLabel
                            else -> presenceStatus.label
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = when {
                            isDnd -> LiveCoral
                            presenceStatus == PresenceStatus.ONLINE -> PresenceOnlineGreen
                            presenceStatus == PresenceStatus.IDLE -> ModAmber
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("profile_peek_presence_label")
                    )
                }

                if (!isSelf) {
                    IconButton(
                        onClick = { UserFavoritesPrefs.toggleFavoriteFriend(context, currentUserId, targetUserId) },
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("profile_peek_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = if (isFavorite) "Remove favorite" else "Star favorite",
                            tint = if (isFavorite) ModAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("profile_peek_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close profile preview",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            // Tier, Demographics & Status Badges Row
            val hasTempVipBadge = !isDisguisedAdminForViewer && effectiveDirectoryEntry?.hasVipProfileBadge() == true
            val hasAgeOrGender = resolvedAge in 13..120 || resolvedSex != UserSex.UNSPECIFIED
            val showBadges = hasAgeOrGender || effectiveRoleSubtitle.isNotBlank() || isProActive || hasTempVipBadge || isBoosted || friendAccepted
            if (showBadges) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (resolvedAge in 13..120) {
                        ProfilePeekBadgePill(
                            label = "Age $resolvedAge",
                            tint = MaterialTheme.colorScheme.primary,
                            leadingIcon = Icons.Rounded.Cake,
                            modifier = Modifier.testTag("profile_peek_age_badge")
                        )
                    }
                    if (resolvedSex != UserSex.UNSPECIFIED) {
                        ProfilePeekBadgePill(
                            label = resolvedSex.label,
                            tint = MaterialTheme.colorScheme.secondary,
                            leadingIcon = if (resolvedSex == UserSex.FEMALE) Icons.Rounded.Female else Icons.Rounded.Male,
                            modifier = Modifier.testTag("profile_peek_gender_badge")
                        )
                    }
                    if (effectiveRoleSubtitle.isNotBlank()) {
                        ProfilePeekBadgePill(
                            label = effectiveRoleSubtitle,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (!resolvedTier.isStaff() && isProActive) {
                        ProfilePeekBadgePill(
                            label = if (effectiveProTier == ProTier.VIP_PRO) "VIP PRO" else "VOX PRO",
                            tint = ModAmber,
                            leadingIcon = Icons.Rounded.WorkspacePremium
                        )
                    }
                    if (hasTempVipBadge) {
                        ProfilePeekBadgePill(
                            label = "VIP · 7d",
                            tint = ModAmber,
                            leadingIcon = Icons.Rounded.Star
                        )
                    }
                    if (isBoosted) {
                        ProfilePeekBadgePill(
                            label = "Boosted",
                            tint = LiveCoral,
                            leadingIcon = Icons.Rounded.AutoAwesome
                        )
                    }
                    if (friendAccepted) {
                        ProfilePeekBadgePill(
                            label = "Friend",
                            tint = SafetyEmerald,
                            leadingIcon = Icons.Rounded.CheckCircle
                        )
                    }
                }
            }

            // Bio & Quick Stats Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (resolvedBio.isNotBlank()) resolvedBio else "No bio added yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (resolvedBio.isNotBlank()) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!isDisguisedAdminForViewer && effectiveDirectoryEntry != null) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ViewCountInlineRow(
                                viewCount = effectiveDirectoryEntry.profileViewCount,
                                showLabel = true,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                iconSize = 13.dp,
                                fontSize = 11.sp,
                                testTagValue = "profile_peek_profile_views"
                            )
                            if (effectiveDirectoryEntry.postCount > 0L) {
                                Text(
                                    text = "${effectiveDirectoryEntry.postCount} post${if (effectiveDirectoryEntry.postCount == 1L) "" else "s"}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (effectiveDirectoryEntry.totalTimeSpentSec >= 60L) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "${effectiveDirectoryEntry.formattedTimeSpent()} on VOX",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Recent Post Quick Preview Card
            val miniUserPostsController = LocalMiniUserPostsController.current
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Article,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Recent Post",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    val hasAnyPostsToView = !isDisguisedAdminForViewer && (loadedUserPosts.isNotEmpty() || (effectiveDirectoryEntry?.postCount ?: 0L) > 0L)
                    if (hasAnyPostsToView && (miniUserPostsController != null || onOpenFullProfile != null)) {
                        Text(
                            text = "View all posts",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onDismiss()
                                    if (miniUserPostsController != null) {
                                        miniUserPostsController.openUserPosts(
                                            MiniUserPostsTarget(
                                                userId = targetUserId,
                                                displayName = resolvedName,
                                                colorHex = resolvedColorHex,
                                                photoBase64 = resolvedPhoto,
                                                tier = resolvedTier,
                                                initialPosts = loadedUserPosts
                                            )
                                        )
                                    } else {
                                        onOpenFullProfile?.invoke()
                                    }
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("profile_peek_recent_posts_see_all")
                        )
                    }
                }

                when {
                    isLoadingRecentPosts && loadedUserPosts.isEmpty() -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Loading recent post…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    loadedUserPosts.isNotEmpty() -> {
                        val latestPost = loadedUserPosts.first()
                        val postDisplayText = remember(latestPost.text) { latestPost.postDisplayText() }
                        val postBgColor = remember(latestPost.text) { parsePostStyleColorOrNull(latestPost.postBackgroundColorHex()) }
                        val postTextColor = remember(latestPost.text) { parsePostStyleColorOrNull(latestPost.postTextColorHex()) }
                        val postThumbBitmap = rememberBase64ImageBitmap(latestPost.imageBase64)
                        val totalEngagementReactions = remember(latestPost.likedByUserIds, latestPost.reactionsByEmoji) {
                            latestPost.likedByUserIds.size + latestPost.reactionsByEmoji.values.sumOf { it.size }
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = postBgColor ?: MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (postBgColor != null) {
                                    postBgColor.copy(alpha = 0.85f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(enabled = miniUserPostsController != null || onOpenPost != null || onOpenFullProfile != null) {
                                    onDismiss()
                                    when {
                                        miniUserPostsController != null -> {
                                            miniUserPostsController.openUserPosts(
                                                MiniUserPostsTarget(
                                                    userId = targetUserId,
                                                    displayName = resolvedName,
                                                    colorHex = resolvedColorHex,
                                                    photoBase64 = resolvedPhoto,
                                                    tier = resolvedTier,
                                                    initialPosts = loadedUserPosts,
                                                    initialSelectedPostId = latestPost.id
                                                )
                                            )
                                        }
                                        onOpenPost != null -> onOpenPost(latestPost)
                                        else -> onOpenFullProfile?.invoke()
                                    }
                                }
                                .testTag("profile_peek_recent_post_card")
                        ) {
                            val primaryCardTextColor = if (postBgColor != null) {
                                postTextColor ?: contrastTextColorForBg(postBgColor)
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                            val secondaryCardTextColor = if (postBgColor != null) {
                                primaryCardTextColor.copy(alpha = 0.78f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    if (latestPost.sharedFromAuthorName.isNotBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Repeat,
                                                contentDescription = null,
                                                tint = secondaryCardTextColor,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = "Shared from ${latestPost.sharedFromAuthorName}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = secondaryCardTextColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Text(
                                        text = when {
                                            postDisplayText.isNotBlank() -> postDisplayText
                                            postThumbBitmap != null -> "Shared a photo post"
                                            else -> "Recent update"
                                        },
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (postBgColor != null) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = primaryCardTextColor,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = formatPostDateTime(latestPost.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = secondaryCardTextColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        ViewCountInlineRow(
                                            viewCount = latestPost.viewCount,
                                            tint = secondaryCardTextColor,
                                            iconSize = 13.dp,
                                            fontSize = 11.sp,
                                            testTagValue = "profile_peek_recent_post_views"
                                        )
                                        if (totalEngagementReactions > 0) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.FavoriteBorder,
                                                    contentDescription = null,
                                                    tint = secondaryCardTextColor,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = "$totalEngagementReactions",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = secondaryCardTextColor
                                                )
                                            }
                                        }
                                        if (latestPost.commentCount > 0L) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                                    contentDescription = null,
                                                    tint = secondaryCardTextColor,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = "${latestPost.commentCount}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = secondaryCardTextColor
                                                )
                                            }
                                        }
                                    }
                                }
                                if (postThumbBitmap != null) {
                                    Image(
                                        bitmap = postThumbBitmap,
                                        contentDescription = "Recent post photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .testTag("profile_peek_recent_post_thumb")
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_peek_no_recent_posts")
                        ) {
                            Text(
                                text = "No recent posts yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            // 24-Hour Story Inline Media Preview Card (opens Story viewer right over the Room/DM!)
            if (storyGroup != null) {
                val latestStory = storyGroup.stories.last()
                val storyThumbBitmap = rememberBase64ImageBitmap(latestStory.imageBase64)
                val storyCaption = remember(latestStory.text) { latestStory.storyDisplayText() }
                val storyBg = remember(latestStory.text) { latestStory.storyBackgroundStyle() }
                val pulseTransition = rememberInfiniteTransition(label = "peek_story_pulse")
                val borderAlpha by pulseTransition.animateFloat(
                    initialValue = 0.55f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(900, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "peek_story_border"
                )
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(
                        width = 1.5.dp,
                        color = if (hasUnseenStory) LiveCoral.copy(alpha = borderAlpha) else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onWatchStory(storyGroup) }
                        .testTag("profile_peek_story_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(storyStyleBrush(storyBg))
                        ) {
                            if (storyThumbBitmap != null) {
                                Image(
                                    bitmap = storyThumbBitmap,
                                    contentDescription = "24-hour story preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.matchParentSize()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.48f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Watch 24-hour Story",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = if (hasUnseenStory) {
                                    "New 24h Story · ${storyGroup.stories.size}"
                                } else {
                                    "24h Story · ${storyGroup.stories.size}"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (hasUnseenStory) LiveCoral else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = storyCaption.ifBlank { "Tap to watch right here without leaving your chat" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (hasUnseenStory) LiveCoral else MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = "Watch",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (hasUnseenStory) Color.White else MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Action Buttons (balanced 2-column layout so every button fits cleanly without clipping)
            val giftController = LocalMinutePackGiftController.current
            val miniUserPhotosController = LocalMiniUserPhotosController.current
            val actionButtons = buildList<@Composable RowScope.() -> Unit> {
                if (!isSelf && (onAddFriend != null || onAcceptFriendRequest != null)) {
                    add {
                        val friendLabel = when {
                            friendAccepted -> "Friends"
                            friendIncoming -> "Accept"
                            friendOutgoing -> "Sent"
                            else -> "Add Friend"
                        }
                        val friendIcon = when {
                            friendAccepted -> Icons.Rounded.CheckCircle
                            friendOutgoing -> Icons.Rounded.HowToReg
                            else -> Icons.Rounded.PersonAdd
                        }
                        val friendEnabled = !friendAccepted && !friendOutgoing
                        Button(
                            onClick = {
                                if (friendIncoming && friendship != null) {
                                    onAcceptFriendRequest?.invoke(friendship)
                                } else if (!friendAccepted && !friendOutgoing) {
                                    val entry = effectiveDirectoryEntry ?: DirectoryEntry(
                                        userId = targetUserId,
                                        displayName = resolvedName,
                                        avatarColorHex = resolvedColorHex,
                                        photoBase64 = resolvedPhoto,
                                        staffTier = resolvedTier.name
                                    )
                                    onAddFriend?.invoke(entry)
                                }
                            },
                            enabled = friendEnabled,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SafetyEmerald,
                                contentColor = Color.White,
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                disabledContentColor = if (friendAccepted) SafetyEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                                .testTag("profile_peek_friend_button")
                        ) {
                            Icon(
                                imageVector = friendIcon,
                                contentDescription = friendLabel,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = friendLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (!isSelf && showMessageButton && onMessageUser != null) {
                    add {
                        Button(
                            onClick = {
                                onDismiss()
                                onMessageUser()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                                .testTag("profile_peek_message_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mail,
                                contentDescription = "Message $resolvedName",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Message",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (!isDisguisedAdminForViewer && miniUserPhotosController != null && targetUserId.isNotBlank()) {
                    add {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                miniUserPhotosController.openUserPhotos(
                                    MiniUserPhotosTarget(
                                        userId = targetUserId,
                                        displayName = resolvedName,
                                        colorHex = resolvedColorHex,
                                        photoBase64 = resolvedPhoto,
                                        tier = resolvedTier,
                                        initialPhotoPosts = loadedUserPosts.filter {
                                            it.imageBase64.isNotBlank() && !it.isStory()
                                        }
                                    )
                                )
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                                .testTag("profile_peek_pictures_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = "View $resolvedName's pictures",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Pictures",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (!isSelf && giftController != null && targetUserId.isNotBlank()) {
                    add {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                giftController.onOpenGiftForUser(
                                    MinutePackGiftTarget(
                                        userId = targetUserId,
                                        displayName = resolvedName,
                                        handle = resolvedHandle
                                    )
                                )
                            },
                            border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ModAmber),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                                .testTag("profile_peek_gift_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CardGiftcard,
                                contentDescription = "Gift minutes to $resolvedName",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Gift",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (onOpenFullProfile != null) {
                    add {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onOpenFullProfile()
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                                .testTag("profile_peek_full_profile_button")
                        ) {
                            Icon(
                                imageVector = if (isSelf) Icons.Rounded.Person else Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = "Open full profile",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Full Profile",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (actionButtons.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    actionButtons.chunked(2).forEach { rowButtons ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            rowButtons.forEach { buttonContent ->
                                buttonContent()
                            }
                        }
                    }
                }
            }

            // Staff / Admin quick access button for elevated controls
            val staffQuickActions = LocalStaffUserQuickActions.current
            val canOpenStaffAdminMenu = !isSelf &&
                !isDisguisedAdminForViewer &&
                targetUserId.isNotBlank() &&
                ((staffQuickActions != null && staffQuickActions.isStaff) ||
                    (isViewerStaff && onOpenStaffAdminMenu != null))
            if (canOpenStaffAdminMenu) {
                val isViewerAdmin = staffQuickActions?.isAdmin == true
                val menuLabel = if (isViewerAdmin) "Admin Menu" else "Staff Menu"
                val menuIcon = if (isViewerAdmin) {
                    Icons.Rounded.AdminPanelSettings
                } else {
                    Icons.Rounded.SupportAgent
                }
                val menuAccent = if (isViewerAdmin) {
                    usernameColor(StaffTier.ADMIN)
                } else {
                    usernameColor(StaffTier.SUPPORT)
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        if (onOpenStaffAdminMenu != null) {
                            onOpenStaffAdminMenu()
                        } else {
                            staffQuickActions?.openQuickMenu(
                                StaffQuickMenuTarget(
                                    userId = targetUserId,
                                    displayName = resolvedName,
                                    colorHex = resolvedColorHex,
                                    photoBase64 = resolvedPhoto,
                                    tier = resolvedTier,
                                    roleSubtitle = roleSubtitle,
                                    lastSeenLabel = lastSeenLabel
                                )
                            )
                        }
                    },
                    border = BorderStroke(1.dp, menuAccent.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = menuAccent.copy(alpha = 0.10f),
                        contentColor = menuAccent
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 38.dp)
                        .testTag("profile_peek_staff_admin_menu_button")
                ) {
                    Icon(
                        imageVector = menuIcon,
                        contentDescription = menuLabel,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = menuLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfilePeekBadgePill(
    label: String,
    tint: Color,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.42f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp
                ),
                color = tint,
                maxLines = 1
            )
        }
    }
}
