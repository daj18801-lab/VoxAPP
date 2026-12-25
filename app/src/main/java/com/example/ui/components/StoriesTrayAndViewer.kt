package com.example.ui.components

import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OutlinedFlag
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import com.example.ui.navigation.NavOriginIcon
import com.example.ui.navigation.NavigationBreadcrumbManager
import com.example.ui.navigation.StoryResumePoint
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.DirectoryEntry
import com.example.data.PostComment
import com.example.data.PresenceStatus
import com.example.data.ProfilePost
import com.example.data.ReelChunk
import com.example.data.ReportCategory
import com.example.data.StaffTier
import com.example.data.StoryBackgroundStyle
import com.example.data.UserProfile
import com.example.media.ReelVideoHelper
import com.example.media.StoryViewTracker
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.PresenceOnlineGreen
import com.example.ui.theme.SnapBlue
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import java.io.File

data class UserStoryGroup(
    val authorId: String,
    val authorName: String,
    val authorHandle: String,
    val authorColorHex: String,
    val authorPhotoBase64: String,
    val authorTier: StaffTier,
    val stories: List<ProfilePost>,
    val isOnline: Boolean = false,
    val hasUnviewed: Boolean = true,
    val isFriendsOnly: Boolean = false
)

/**
 * Filters active 24-hour Stories by privacy ("Only allow friends to see my story") and groups by author.
 *
 * - Private/friends-only Stories NEVER leak into public Discovery (forPublicDiscovery = true excludes
 *   any friends-only Story from public Discovery).
 * - On the DM bar (forPublicDiscovery = false), friends-only Stories are shown only to the author
 *   and their accepted friends.
 * - Discovery Stories are sorted so active/online users with unviewed Stories appear FIRST!
 */
fun filterAndGroupStories(
    stories: List<ProfilePost>,
    currentUserId: String,
    acceptedFriendIds: Set<String>,
    directoryByUid: Map<String, DirectoryEntry>,
    viewedStoryIds: Set<String>,
    viewerIsStaff: Boolean,
    nowMs: Long = System.currentTimeMillis(),
    forPublicDiscovery: Boolean = false,
    blockedUserIds: Set<String> = emptySet()
): List<UserStoryGroup> {
    if (stories.isEmpty()) return emptyList()

    val visibleStories = stories.filter { story ->
        if (!story.isActiveStory(nowMs)) return@filter false
        if (story.authorId in blockedUserIds && story.authorId != currentUserId) return@filter false
        val authorDir = directoryByUid[story.authorId]
        val isPrivate = story.isFriendsOnlyStory() || (authorDir?.storyFriendsOnly == true)
        if (forPublicDiscovery) {
            // Private Stories NEVER leak into public Discovery
            !isPrivate
        } else {
            !isPrivate || story.authorId == currentUserId || story.authorId in acceptedFriendIds
        }
    }

    if (visibleStories.isEmpty()) return emptyList()

    val grouped = visibleStories.groupBy { it.authorId }
    val groups = grouped.mapNotNull { (authorId, list) ->
        if (list.isEmpty()) return@mapNotNull null
        val chronological = list.sortedBy { it.createdAt?.toDate()?.time ?: 0L }
        val latest = chronological.last()
        val dirEntry = directoryByUid[authorId]
        val isOnline = dirEntry?.displayedStatusFor(
            viewerIsStaff = viewerIsStaff,
            nowMillis = nowMs
        ) == PresenceStatus.ONLINE
        val hasUnviewed = chronological.any { it.id.isNotBlank() && it.id !in viewedStoryIds }
        val isPrivate = chronological.any { it.isFriendsOnlyStory() } || (dirEntry?.storyFriendsOnly == true)
        UserStoryGroup(
            authorId = authorId,
            authorName = dirEntry?.effectiveDisplayName()?.ifBlank { latest.authorName }
                ?: latest.authorName.ifBlank { "Member" },
            authorHandle = dirEntry?.handle?.ifBlank { latest.authorHandle } ?: latest.authorHandle,
            authorColorHex = dirEntry?.avatarColorHex?.ifBlank { latest.authorColorHex } ?: latest.authorColorHex,
            authorPhotoBase64 = dirEntry?.photoBase64?.ifBlank { latest.authorPhotoBase64 } ?: latest.authorPhotoBase64,
            authorTier = dirEntry?.tierEnum() ?: latest.authorTierEnum(),
            stories = chronological,
            isOnline = isOnline,
            hasUnviewed = hasUnviewed,
            isFriendsOnly = isPrivate
        )
    }

    return if (forPublicDiscovery) {
        // Discovery Synergy: Active/Online users with unviewed Stories FIRST,
        // then other unviewed Stories, then Online viewed Stories, then newest!
        groups.sortedWith(
            compareByDescending<UserStoryGroup> { it.isOnline && it.hasUnviewed }
                .thenByDescending { it.hasUnviewed }
                .thenByDescending { it.isOnline }
                .thenByDescending { it.stories.lastOrNull()?.createdAt?.toDate()?.time ?: 0L }
        )
    } else {
        // DM Tray: Your Story first, then online+unviewed, then unviewed, then online, then newest
        groups.sortedWith(
            compareByDescending<UserStoryGroup> { it.authorId == currentUserId }
                .thenByDescending { it.isOnline && it.hasUnviewed }
                .thenByDescending { it.hasUnviewed }
                .thenByDescending { it.isOnline }
                .thenByDescending { it.stories.lastOrNull()?.createdAt?.toDate()?.time ?: 0L }
        )
    }
}

fun groupActiveStories(
    stories: List<ProfilePost>,
    currentUserId: String
): List<UserStoryGroup> = filterAndGroupStories(
    stories = stories,
    currentUserId = currentUserId,
    acceptedFriendIds = emptySet(),
    directoryByUid = emptyMap(),
    viewedStoryIds = emptySet(),
    viewerIsStaff = false,
    forPublicDiscovery = false
)

internal fun parseStoryHexColor(hex: String, fallback: Color): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }
}

internal fun storyStyleBrush(style: StoryBackgroundStyle): Brush {
    val start = parseStoryHexColor(style.startHex, SnapBlue)
    val end = parseStoryHexColor(style.endHex, LiveCoral)
    return Brush.linearGradient(listOf(start, end))
}

@Composable
fun rememberStoryRingBrush(): Brush = remember {
    Brush.sweepGradient(listOf(LiveCoral, ModAmber, SnapBlue, LiveCoral))
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StoriesTrayRow(
    currentUserId: String,
    userProfile: UserProfile?,
    storyGroups: List<UserStoryGroup>,
    onAddStoryClick: () -> Unit,
    onOpenStoryGroup: (Int) -> Unit,
    onReportStoryGroup: ((UserStoryGroup) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val myGroupIndex = remember(storyGroups, currentUserId) {
        storyGroups.indexOfFirst { it.authorId == currentUserId }
    }
    val hasMyStory = myGroupIndex >= 0
    val ringBrush = rememberStoryRingBrush()
    val viewedRingColor = MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(top = 8.dp, bottom = 10.dp)
            .testTag("stories_tray_row")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .padding(bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = LiveCoral,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Stories",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (storyGroups.isNotEmpty()) {
                    Text(
                        text = "· ${storyGroups.size} live · 24h",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Surface(
                onClick = onAddStoryClick,
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                modifier = Modifier.testTag("stories_tray_add_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add Story",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Add Story",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "your_story_bubble") {
                val myCount = if (hasMyStory) storyGroups[myGroupIndex].stories.size else 0
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(68.dp)
                        .clickable {
                            if (hasMyStory) onOpenStoryGroup(myGroupIndex) else onAddStoryClick()
                        }
                        .testTag("your_story_bubble")
                ) {
                    Box(modifier = Modifier.size(62.dp)) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .then(
                                    if (hasMyStory) {
                                        Modifier.border(2.5.dp, ringBrush, CircleShape)
                                    } else {
                                        Modifier.border(1.5.dp, viewedRingColor, CircleShape)
                                    }
                                )
                                .padding(4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            StoryAvatarCircle(
                                name = userProfile?.displayName.orEmpty().ifBlank { "You" },
                                colorHex = userProfile?.avatarColorHex ?: "#0088FF",
                                photoBase64 = userProfile?.photoBase64.orEmpty(),
                                size = 54.dp
                            )
                        }

                        Surface(
                            onClick = onAddStoryClick,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(22.dp)
                                .testTag("your_story_add_badge")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add a new 24-hour story",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        if (myCount > 1) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = LiveCoral,
                                modifier = Modifier.align(Alignment.TopEnd)
                            ) {
                                Text(
                                    text = myCount.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (hasMyStory) "Your Story" else "Add Story",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (hasMyStory) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }

            itemsIndexed(
                items = storyGroups,
                key = { idx, g -> "story_group_${g.authorId}_$idx" }
            ) { index, group ->
                if (group.authorId != currentUserId) {
                    val hasVideo = group.stories.any { it.isVideoStory() }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(68.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .combinedClickable(
                                onClick = { onOpenStoryGroup(index) },
                                onLongClick = onReportStoryGroup?.let { report ->
                                    {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        report(group)
                                    }
                                }
                            )
                            .testTag("story_bubble_${group.authorId}")
                    ) {
                        Box(modifier = Modifier.size(62.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (group.hasUnviewed) {
                                            Modifier.border(2.5.dp, ringBrush, CircleShape)
                                        } else {
                                            Modifier.border(2.dp, viewedRingColor, CircleShape)
                                        }
                                    )
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                StoryAvatarCircle(
                                    name = group.authorName,
                                    colorHex = group.authorColorHex,
                                    photoBase64 = group.authorPhotoBase64,
                                    size = 54.dp
                                )
                            }
                            if (group.isOnline) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(15.dp)
                                        .clip(CircleShape)
                                        .background(PresenceOnlineGreen)
                                        .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                )
                            } else if (hasVideo) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(18.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = "Video story",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                            if (group.stories.size > 1) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (group.hasUnviewed) LiveCoral else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
                                    modifier = Modifier.align(Alignment.TopEnd)
                                ) {
                                    Text(
                                        text = group.stories.size.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = if (group.hasUnviewed) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = group.authorName.substringBefore(" "),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (group.hasUnviewed) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (group.hasUnviewed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DiscoveryStoryCard(
    group: UserStoryGroup,
    isMine: Boolean,
    onOpenStory: () -> Unit,
    onOpenProfile: () -> Unit,
    onMessageAuthor: () -> Unit,
    onReportStory: ((ProfilePost) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val latest = group.stories.lastOrNull() ?: return
    val haptics = LocalHapticFeedback.current
    val thumbBitmap = rememberBase64ImageBitmap(latest.imageBase64)
    val bgStyle = remember(latest.text) { latest.storyBackgroundStyle() }
    val snippet = remember(latest.text) { latest.storyDisplayText() }
    val ringBrush = rememberStoryRingBrush()

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (group.hasUnviewed) 1.8.dp else 1.dp,
            color = if (group.hasUnviewed) LiveCoral.copy(alpha = 0.75f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(236.dp)
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                onClick = onOpenStory,
                onLongClick = if (!isMine && onReportStory != null) {
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onReportStory(latest)
                    }
                } else {
                    null
                }
            )
            .testTag("discover_story_card_${group.authorId}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Story preview visual
            if (thumbBitmap != null) {
                Image(
                    bitmap = thumbBitmap,
                    contentDescription = "Story by ${group.authorName}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(storyStyleBrush(bgStyle))
                        .padding(horizontal = 14.dp, vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = snippet.ifBlank { "24h Story" },
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 20.sp
                        ),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Top & bottom scrims for crisp readability
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.62f), Color.Transparent)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.84f))
                        )
                    )
            )

            // Top row: avatar with ring + status pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(modifier = Modifier.size(38.dp)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .then(
                                if (group.hasUnviewed) {
                                    Modifier.border(2.dp, ringBrush, CircleShape)
                                } else {
                                    Modifier.border(1.5.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                                }
                            )
                            .padding(3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        StoryAvatarCircle(
                            name = group.authorName,
                            colorHex = group.authorColorHex,
                            photoBase64 = group.authorPhotoBase64,
                            size = 32.dp
                        )
                    }
                    if (group.isOnline) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(PresenceOnlineGreen)
                                .border(1.5.dp, Color.Black, CircleShape)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (group.hasUnviewed) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = LiveCoral
                        ) {
                            Text(
                                text = if (group.isOnline) "ONLINE · NEW" else "NEW",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    } else if (group.isOnline) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = PresenceOnlineGreen
                        ) {
                            Text(
                                text = "ONLINE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (latest.isVideoStory()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.62f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Videocam,
                                    contentDescription = "Video clip",
                                    tint = Color.White,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "${latest.storyVideoDurationSec()}s",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // Bottom author name + quick Profile/Chat actions so new people can easily find you
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomStart)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CompositionLocalProvider(LocalBadgeOnDarkSurface provides true) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isMine) "${group.authorName} (You)" else group.authorName,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = usernameColor(group.authorTier, userId = group.authorId),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(
                                    onClickLabel = "View ${group.authorName}'s profile",
                                    onClick = onOpenProfile
                                )
                                .padding(vertical = 2.dp)
                                .testTag("discover_story_username_${group.authorId}")
                        )
                        StaffTierBadge(tier = group.authorTier, userId = group.authorId)
                    }
                }
                Text(
                    text = "${latest.storyTimeAgoLabel()} · ${group.stories.size} ${if (group.stories.size == 1) "story" else "stories"}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1
                )
                if (!isMine) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            onClick = onOpenProfile,
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.22f),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("discover_story_profile_${group.authorId}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = "View profile",
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Profile",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                        Surface(
                            onClick = onMessageAuthor,
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("discover_story_chat_${group.authorId}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Chat,
                                    contentDescription = "Message user",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Chat",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1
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
private fun StoryAvatarCircle(
    name: String,
    colorHex: String,
    photoBase64: String,
    size: Dp
) {
    val bitmap = rememberBase64ImageBitmap(photoBase64)
    val themePrimary = MaterialTheme.colorScheme.primary
    val bgColor = remember(colorHex, themePrimary) { parseStoryHexColor(colorHex, themePrimary) }
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "V"

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "$name avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initial,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White
            )
        }
    }
}

@Composable
fun FullScreenStoryViewerDialog(
    storyGroups: List<UserStoryGroup>,
    initialGroupIndex: Int,
    currentUserId: String,
    isAdmin: Boolean,
    onReactToStory: (ProfilePost, String) -> Unit,
    onDeleteStory: (ProfilePost) -> Unit,
    onMessageAuthor: (userId: String, name: String, colorHex: String, tier: StaffTier) -> Unit,
    onOpenAuthorProfile: (String) -> Unit,
    onDismiss: () -> Unit,
    onLoadStoryVideoChunks: suspend (String) -> Result<List<ReelChunk>> = { Result.failure(IllegalStateException("Video unavailable")) },
    onEditStory: ((ProfilePost, String) -> Unit)? = null,
    onLikeStory: ((ProfilePost) -> Unit)? = null,
    onObserveStoryComments: ((String) -> Flow<List<PostComment>>)? = null,
    onAddStoryComment: ((ProfilePost, String, () -> Unit) -> Unit)? = null,
    onReplyStoryComment: ((ProfilePost, String, PostComment, () -> Unit) -> Unit)? = null,
    onToggleStoryCommentReaction: ((String, String, String) -> Unit)? = null,
    onEditStoryComment: ((String, PostComment, String, () -> Unit) -> Unit)? = null,
    onDeleteStoryComment: ((String, String) -> Unit)? = null,
    onReportContent: ((
        post: ProfilePost,
        contentTypeLabel: String,
        category: ReportCategory,
        extraDetails: String,
        comment: PostComment?,
        onReported: () -> Unit
    ) -> Unit)? = null,
    initialStoryIndex: Int = 0,
    initialOpenComments: Boolean = false,
    sourceScreen: String = "",
    onQuickReplyToStory: ((
        authorUserId: String,
        authorName: String,
        authorColorHex: String,
        authorTier: StaffTier,
        storyCaptionSnippet: String,
        replyText: String,
        onResult: (Boolean, String?) -> Unit
    ) -> Unit)? = null
) {
    if (storyGroups.isEmpty()) {
        onDismiss()
        return
    }

    val context = LocalContext.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    var groupIndex by remember(initialGroupIndex) {
        mutableIntStateOf(initialGroupIndex.coerceIn(0, storyGroups.lastIndex))
    }
    var storyIndex by remember(initialGroupIndex, initialStoryIndex) {
        mutableIntStateOf(initialStoryIndex.coerceAtLeast(0))
    }
    var dragDismissOffsetY by remember { mutableFloatStateOf(0f) }
    var isVideoMuted by remember { mutableStateOf(false) }
    var editingStory by remember { mutableStateOf<ProfilePost?>(null) }
    var commentingStory by remember { mutableStateOf<ProfilePost?>(null) }
    var confirmingDeleteStory by remember { mutableStateOf<ProfilePost?>(null) }
    var reportingTarget by remember { mutableStateOf<ReportContentTarget?>(null) }
    var isInlineReplyOpen by remember { mutableStateOf(false) }
    var inlineReplyText by remember { mutableStateOf("") }
    var isSendingInlineReply by remember { mutableStateOf(false) }
    var storyFeedbackBanner by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(storyFeedbackBanner) {
        if (storyFeedbackBanner != null) {
            delay(1600L)
            storyFeedbackBanner = null
        }
    }

    val safeGroupIndex = groupIndex.coerceIn(0, storyGroups.lastIndex)
    val activeGroup = storyGroups[safeGroupIndex]
    if (activeGroup.stories.isEmpty()) {
        onDismiss()
        return
    }
    val safeStoryIndex = storyIndex.coerceIn(0, activeGroup.stories.lastIndex)
    val currentStory = activeGroup.stories[safeStoryIndex]
    var autoOpenedInitialComments by remember(initialGroupIndex, initialStoryIndex, initialOpenComments) {
        mutableStateOf(false)
    }
    LaunchedEffect(initialOpenComments, currentStory.id, onObserveStoryComments, onAddStoryComment) {
        if (initialOpenComments && !autoOpenedInitialComments &&
            onObserveStoryComments != null && onAddStoryComment != null
        ) {
            autoOpenedInitialComments = true
            commentingStory = currentStory
        }
    }
    val isVideo = remember(currentStory.text) { currentStory.isVideoStory() }
    val videoDurationSec = remember(currentStory.text) { currentStory.storyVideoDurationSec() }
    val slideDurationMs = remember(isVideo, videoDurationSec) {
        if (isVideo) (videoDurationSec * 1000L).coerceIn(5000L, 16000L) else 6000L
    }

    // Mark story viewed immediately when opened (local + public Firestore view count)
    val contentViewRecorder = LocalContentViewRecorder.current
    LaunchedEffect(currentStory.id) {
        if (currentStory.id.isNotBlank()) {
            StoryViewTracker.markViewed(context, currentStory.id)
            contentViewRecorder?.recordPostView(currentStory.id)
        }
    }

    // Load cached video clip if this Story is a short video
    var videoFile by remember(currentStory.id) { mutableStateOf<File?>(null) }
    var isLoadingVideo by remember(currentStory.id) { mutableStateOf(isVideo) }
    var videoLoadError by remember(currentStory.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(currentStory.id, isVideo) {
        if (!isVideo) {
            videoFile = null
            isLoadingVideo = false
            videoLoadError = null
            return@LaunchedEffect
        }
        isLoadingVideo = true
        videoLoadError = null
        val assembled = ReelVideoHelper.getOrAssembleCachedStoryVideoFile(
            context = context,
            storyId = currentStory.id,
            loadChunks = { onLoadStoryVideoChunks(currentStory.id) }
        )
        isLoadingVideo = false
        assembled.onSuccess { file ->
            videoFile = file
        }.onFailure { err ->
            videoLoadError = err.message ?: "Unable to load video clip."
        }
    }

    fun goNext() {
        if (safeStoryIndex < activeGroup.stories.lastIndex) {
            storyIndex = safeStoryIndex + 1
        } else if (safeGroupIndex < storyGroups.lastIndex) {
            groupIndex = safeGroupIndex + 1
            storyIndex = 0
        } else {
            onDismiss()
        }
    }

    fun goPrev() {
        if (safeStoryIndex > 0) {
            storyIndex = safeStoryIndex - 1
        } else if (safeGroupIndex > 0) {
            val prevGroup = storyGroups[safeGroupIndex - 1]
            groupIndex = safeGroupIndex - 1
            storyIndex = (prevGroup.stories.lastIndex).coerceAtLeast(0)
        }
    }

    // Auto-advance timer (waits for video clip to finish loading & pauses while editing)
    var progressTarget by remember(currentStory.id) { mutableFloatStateOf(0f) }
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(durationMillis = slideDurationMs.toInt(), easing = LinearEasing),
        label = "story_slide_progress"
    )
    val isPausedForOverlay = editingStory != null ||
        commentingStory != null ||
        confirmingDeleteStory != null ||
        reportingTarget != null ||
        isInlineReplyOpen
    LaunchedEffect(currentStory.id, isLoadingVideo, isPausedForOverlay) {
        if (isLoadingVideo || isPausedForOverlay) {
            progressTarget = 0f
            return@LaunchedEffect
        }
        progressTarget = 0f
        delay(50)
        progressTarget = 1f
        delay(slideDurationMs + 80L)
        goNext()
    }

    val storyBitmap = rememberBase64ImageBitmap(currentStory.imageBase64)
    val displayCaption = remember(currentStory.text) { currentStory.storyDisplayText() }
    val bgStyle = remember(currentStory.text) { currentStory.storyBackgroundStyle() }
    val isFriendsOnly = remember(currentStory.text, activeGroup.isFriendsOnly) {
        currentStory.isFriendsOnlyStory() || activeGroup.isFriendsOnly
    }
    val canEdit = currentStory.authorId == currentUserId && onEditStory != null
    val canDelete = currentStory.authorId == currentUserId || isAdmin
    val canReportStory = currentStory.authorId != currentUserId && onReportContent != null

    val handleStoryDismissRequest: () -> Unit = {
        when {
            reportingTarget != null -> reportingTarget = null
            confirmingDeleteStory != null -> confirmingDeleteStory = null
            editingStory != null -> editingStory = null
            commentingStory != null -> commentingStory = null
            isInlineReplyOpen -> isInlineReplyOpen = false
            else -> onDismiss()
        }
    }

    val dismissThresholdPx = with(density) { 112.dp.toPx() }
    val swipeScale = (1f - (dragDismissOffsetY / (dismissThresholdPx * 5f)).coerceIn(0f, 0.14f))

    Dialog(
        onDismissRequest = handleStoryDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0E17).copy(alpha = (1f - (dragDismissOffsetY / (dismissThresholdPx * 3f)).coerceIn(0f, 0.45f))))
                .offset { IntOffset(0, dragDismissOffsetY.roundToInt()) }
                .graphicsLayer {
                    scaleX = swipeScale
                    scaleY = swipeScale
                }
                .pointerInput(isPausedForOverlay) {
                    if (isPausedForOverlay) return@pointerInput
                    detectVerticalDragGestures(
                        onVerticalDrag = { _, dragAmount ->
                            val next = (dragDismissOffsetY + dragAmount).coerceAtLeast(0f)
                            dragDismissOffsetY = next
                        },
                        onDragEnd = {
                            if (dragDismissOffsetY >= dismissThresholdPx) {
                                dragDismissOffsetY = 0f
                                onDismiss()
                            } else {
                                dragDismissOffsetY = 0f
                            }
                        },
                        onDragCancel = {
                            dragDismissOffsetY = 0f
                        }
                    )
                }
                .testTag("story_viewer_dialog")
        ) {
            // Story canvas: Short Video Clip, Photo, or Gradient Text Story
            when {
                isVideo -> {
                    if (storyBitmap != null) {
                        Image(
                            bitmap = storyBitmap,
                            contentDescription = "Story video cover",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    val readyFile = videoFile
                    if (readyFile != null && readyFile.exists()) {
                        StoryTextureVideoPlayer(
                            videoFile = readyFile,
                            isMuted = isVideoMuted,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    if (isLoadingVideo) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.6f))
                                .padding(16.dp)
                        ) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    } else if (videoLoadError != null && readyFile == null) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.align(Alignment.Center)
                        ) {
                            Text(
                                text = videoLoadError ?: "Unable to play video clip",
                                color = Color.White,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
                storyBitmap != null -> {
                    Image(
                        bitmap = storyBitmap,
                        contentDescription = "Story by ${activeGroup.authorName}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(storyStyleBrush(bgStyle))
                            .padding(horizontal = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = displayCaption.ifBlank { "24h Story" },
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 36.sp
                            ),
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Tap left 32% for previous story, right 68% for next story; long-press to report
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(0.32f)
                        .fillMaxHeight()
                        .pointerInput(currentStory.id, canReportStory) {
                            detectTapGestures(
                                onTap = { goPrev() },
                                onLongPress = if (canReportStory) {
                                    {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        reportingTarget = ReportContentTarget(
                                            post = currentStory,
                                            contentTypeLabel = "Story"
                                        )
                                    }
                                } else {
                                    null
                                }
                            )
                        }
                )
                Box(
                    modifier = Modifier
                        .weight(0.68f)
                        .fillMaxHeight()
                        .pointerInput(currentStory.id, canReportStory) {
                            detectTapGestures(
                                onTap = { goNext() },
                                onLongPress = if (canReportStory) {
                                    {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        reportingTarget = ReportContentTarget(
                                            post = currentStory,
                                            contentTypeLabel = "Story"
                                        )
                                    }
                                } else {
                                    null
                                }
                            )
                        }
                )
            }

            // Top gradient scrim + segmented progress bars + author header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.68f), Color.Transparent)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    activeGroup.stories.forEachIndexed { idx, _ ->
                        val barProgress = when {
                            idx < safeStoryIndex -> 1f
                            idx == safeStoryIndex -> animatedProgress
                            else -> 0f
                        }
                        LinearProgressIndicator(
                            progress = { barProgress },
                            color = Color.White,
                            trackColor = Color.White.copy(alpha = 0.30f),
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (sourceScreen.isNotBlank()) {
                                    NavigationBreadcrumbManager.saveStoryResume(
                                        StoryResumePoint(
                                            sourceScreen = sourceScreen,
                                            groupIndex = safeGroupIndex,
                                            storyIndex = safeStoryIndex,
                                            friendsOnly = isFriendsOnly,
                                            authorName = activeGroup.authorName
                                        )
                                    )
                                    NavigationBreadcrumbManager.pushOrigin(
                                        label = "${activeGroup.authorName}'s Story",
                                        icon = NavOriginIcon.STORY,
                                        isStoryOrigin = true
                                    )
                                }
                                onDismiss()
                                onOpenAuthorProfile(activeGroup.authorId)
                            }
                            .padding(vertical = 4.dp)
                    ) {
                        StoryAvatarCircle(
                            name = activeGroup.authorName,
                            colorHex = activeGroup.authorColorHex,
                            photoBase64 = activeGroup.authorPhotoBase64,
                            size = 38.dp
                        )
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = activeGroup.authorName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.White.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = if (isVideo) "Video ${videoDurationSec}s" else "24h",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                                if (isFriendsOnly) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = PresenceOnlineGreen.copy(alpha = 0.35f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Group,
                                                contentDescription = "Friends only",
                                                tint = Color.White,
                                                modifier = Modifier.size(10.dp)
                                            )
                                            Text(
                                                text = "Friends",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = "${currentStory.storyTimeAgoLabel()} · Auto-deletes in 24h",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }

                    if (isVideo) {
                        IconButton(
                            onClick = { isVideoMuted = !isVideoMuted },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("story_viewer_mute_button")
                        ) {
                            Icon(
                                imageVector = if (isVideoMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = if (isVideoMuted) "Unmute video" else "Mute video",
                                tint = Color.White
                            )
                        }
                    }

                    if (canEdit) {
                        IconButton(
                            onClick = { editingStory = currentStory },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("story_viewer_edit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit story",
                                tint = Color.White
                            )
                        }
                    }

                    if (canDelete) {
                        IconButton(
                            onClick = { confirmingDeleteStory = currentStory },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("story_viewer_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete story",
                                tint = Color.White
                            )
                        }
                    }

                    if (canReportStory) {
                        IconButton(
                            onClick = {
                                reportingTarget = ReportContentTarget(
                                    post = currentStory,
                                    contentTypeLabel = "Story"
                                )
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("story_viewer_report_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OutlinedFlag,
                                contentDescription = "Report story",
                                tint = Color.White
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("story_viewer_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close story viewer",
                            tint = Color.White
                        )
                    }
                }
            }

            // Bottom overlay: caption (for photo/video stories) + quick emoji reactions + inline DM reply
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.86f))
                        )
                    )
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnimatedVisibility(
                    visible = storyFeedbackBanner != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = PresenceOnlineGreen.copy(alpha = 0.92f),
                        modifier = Modifier.testTag("story_viewer_feedback_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = storyFeedbackBanner.orEmpty(),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
                if ((isVideo || storyBitmap != null) && displayCaption.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Black.copy(alpha = 0.58f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = displayCaption,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }

                val isStoryLiked = currentStory.isLikedBy(currentUserId)
                val storyLikeCount = currentStory.likedByUserIds.size
                val storyCommentCount = currentStory.commentCount.toInt().coerceAtLeast(0)

                // Views + Like + Comment + Owner Edit/Delete Action Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ViewCountOverlayPill(
                        viewCount = currentStory.viewCount,
                        showLabel = false,
                        iconSize = 15.dp,
                        fontSize = 12.sp,
                        testTagValue = "story_viewer_views_pill"
                    )
                    if (onLikeStory != null) {
                        Surface(
                            onClick = { onLikeStory(currentStory) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (isStoryLiked) LiveCoral else Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(
                                1.dp,
                                if (isStoryLiked) Color.White else Color.White.copy(alpha = 0.28f)
                            ),
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .testTag("story_viewer_like_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (isStoryLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = if (isStoryLiked) "Unlike story" else "Like story",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (storyLikeCount > 0) "Like · $storyLikeCount" else "Like",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }

                    if (onObserveStoryComments != null && onAddStoryComment != null) {
                        Surface(
                            onClick = { commentingStory = currentStory },
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .testTag("story_viewer_comment_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Chat,
                                    contentDescription = "Comments",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (storyCommentCount > 0) "Comments · $storyCommentCount" else "Comment",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                var showAllStoryEmojis by remember(currentStory.id) { mutableStateOf(false) }
                if (showAllStoryEmojis) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.Black.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_react_all_picker")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "React (${ProfilePost.ALLOWED_REACTIONS.size})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                IconButton(
                                    onClick = { showAllStoryEmojis = false },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Collapse emojis",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 175.dp)
                                    .verticalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                ProfilePost.ALLOWED_REACTIONS.forEach { emoji ->
                                    val count = currentStory.reactionsByEmoji[emoji]?.size ?: 0
                                    val reacted = currentStory.hasReacted(emoji, currentUserId)
                                    Surface(
                                        onClick = {
                                            onReactToStory(currentStory, emoji)
                                            storyFeedbackBanner = if (reacted) "Removed $emoji" else "Reacted $emoji"
                                            showAllStoryEmojis = false
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (reacted) LiveCoral.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.14f),
                                        border = BorderStroke(
                                            1.dp,
                                            if (reacted) Color.White else Color.White.copy(alpha = 0.22f)
                                        ),
                                        modifier = Modifier.testTag("story_react_all_$emoji")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(text = emoji, fontSize = 15.sp)
                                            if (count > 0) {
                                                Text(
                                                    text = count.toString(),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                val quickEmojis = remember { ProfilePost.QUICK_REACTIONS }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    quickEmojis.forEach { emoji ->
                        val count = currentStory.reactionsByEmoji[emoji]?.size ?: 0
                        val reacted = currentStory.hasReacted(emoji, currentUserId)
                        Surface(
                            onClick = {
                                onReactToStory(currentStory, emoji)
                                storyFeedbackBanner = if (reacted) "Removed $emoji" else "Reacted $emoji"
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = if (reacted) LiveCoral.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(
                                1.dp,
                                if (reacted) Color.White else Color.White.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.testTag("story_react_$emoji")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(text = emoji, fontSize = 15.sp)
                                if (count > 0) {
                                    Text(
                                        text = count.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                    Surface(
                        onClick = { showAllStoryEmojis = !showAllStoryEmojis },
                        shape = CircleShape,
                        color = if (showAllStoryEmojis) LiveCoral.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("story_react_more_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (showAllStoryEmojis) Icons.Rounded.Close else Icons.Rounded.Add,
                                contentDescription = if (showAllStoryEmojis) "Close more emojis" else "More reaction emojis",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (activeGroup.authorId != currentUserId) {
                    val openAuthorDm: () -> Unit = {
                        if (sourceScreen.isNotBlank()) {
                            NavigationBreadcrumbManager.saveStoryResume(
                                StoryResumePoint(
                                    sourceScreen = sourceScreen,
                                    groupIndex = safeGroupIndex,
                                    storyIndex = safeStoryIndex,
                                    friendsOnly = isFriendsOnly,
                                    authorName = activeGroup.authorName
                                )
                            )
                            NavigationBreadcrumbManager.pushOrigin(
                                label = "${activeGroup.authorName}'s Story",
                                icon = NavOriginIcon.STORY,
                                isStoryOrigin = true
                            )
                        }
                        onDismiss()
                        onMessageAuthor(
                            activeGroup.authorId,
                            activeGroup.authorName,
                            activeGroup.authorColorHex,
                            activeGroup.authorTier
                        )
                    }
                    val sendInlineStoryReply: (String) -> Unit = { replyBody ->
                        val trimmed = replyBody.trim()
                        if (trimmed.isNotEmpty() && !isSendingInlineReply) {
                            val quickCb = onQuickReplyToStory
                            if (quickCb != null) {
                                isSendingInlineReply = true
                                quickCb(
                                    activeGroup.authorId,
                                    activeGroup.authorName,
                                    activeGroup.authorColorHex,
                                    activeGroup.authorTier,
                                    displayCaption,
                                    trimmed
                                ) { ok, errMsg ->
                                    isSendingInlineReply = false
                                    if (ok) {
                                        inlineReplyText = ""
                                        isInlineReplyOpen = false
                                        storyFeedbackBanner = "Reply sent to ${activeGroup.authorName}"
                                    } else if (!errMsg.isNullOrBlank()) {
                                        storyFeedbackBanner = errMsg
                                    }
                                }
                            } else {
                                openAuthorDm()
                            }
                        }
                    }

                    if (isInlineReplyOpen && onQuickReplyToStory != null) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                            ) {
                                listOf("Love this! 🔥", "Haha 😂", "So cool!").forEachIndexed { idx, chipText ->
                                    Surface(
                                        onClick = { sendInlineStoryReply(chipText) },
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color.White.copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                                        modifier = Modifier.testTag("story_inline_chip_$idx")
                                    ) {
                                        Text(
                                            text = chipText,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = inlineReplyText,
                                    onValueChange = { inlineReplyText = it.take(220) },
                                    placeholder = {
                                        Text(
                                            text = "Reply to ${activeGroup.authorName}…",
                                            color = Color.White.copy(alpha = 0.65f)
                                        )
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(999.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedContainerColor = Color.Black.copy(alpha = 0.55f),
                                        unfocusedContainerColor = Color.Black.copy(alpha = 0.45f),
                                        focusedBorderColor = Color.White,
                                        unfocusedBorderColor = Color.White.copy(alpha = 0.45f),
                                        cursorColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("story_inline_quick_reply_input")
                                )
                                val canSendStoryReply = inlineReplyText.isNotBlank() && !isSendingInlineReply
                                Surface(
                                    shape = CircleShape,
                                    color = if (canSendStoryReply) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.2f),
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    IconButton(
                                        onClick = { sendInlineStoryReply(inlineReplyText) },
                                        enabled = canSendStoryReply,
                                        modifier = Modifier.testTag("story_inline_quick_reply_send")
                                    ) {
                                        if (isSendingInlineReply) {
                                            CircularProgressIndicator(
                                                color = Color.White,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                                contentDescription = "Send quick reply",
                                                tint = if (canSendStoryReply) MaterialTheme.colorScheme.onPrimary else Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { isInlineReplyOpen = false },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("story_inline_quick_reply_close")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Close quick reply",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                onClick = {
                                    if (onQuickReplyToStory != null) {
                                        isInlineReplyOpen = true
                                    } else {
                                        openAuthorDm()
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("story_viewer_reply_button")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Quick reply to ${activeGroup.authorName}…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.92f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Reply,
                                        contentDescription = "Quick reply to story",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Surface(
                                onClick = openAuthorDm,
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("story_viewer_open_dm_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Open full DM with ${activeGroup.authorName}",
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                } else if (canEdit || canDelete) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (canEdit) {
                            Surface(
                                onClick = { editingStory = currentStory },
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp)
                                    .testTag("story_viewer_edit_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Edit Story",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Edit Story",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                        if (canDelete) {
                            Surface(
                                onClick = { confirmingDeleteStory = currentStory },
                                shape = RoundedCornerShape(999.dp),
                                color = LiveCoral.copy(alpha = 0.88f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp)
                                    .testTag("story_viewer_delete_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete Story",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Delete Story",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    confirmingDeleteStory?.let { targetStory ->
        AlertDialog(
            onDismissRequest = { confirmingDeleteStory = null },
            title = { Text("Delete Story?") },
            text = { Text("This story will be permanently removed for everyone.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmingDeleteStory = null
                        onDeleteStory(targetStory)
                        if (activeGroup.stories.size <= 1) {
                            onDismiss()
                        } else {
                            goNext()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("story_viewer_confirm_delete_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmingDeleteStory = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    commentingStory?.let { targetStory ->
        if (onObserveStoryComments != null && onAddStoryComment != null) {
            val latestStory = if (currentStory.id == targetStory.id) currentStory else targetStory
            val commentsFlow = remember(latestStory.id) { onObserveStoryComments(latestStory.id) }
            PostCommentsDialog(
                post = latestStory,
                commentsFlow = commentsFlow,
                currentUserId = currentUserId,
                isStaff = isAdmin,
                onAuthorClick = { uid ->
                    commentingStory = null
                    onDismiss()
                    onOpenAuthorProfile(uid)
                },
                onAddComment = { text, onSent ->
                    onAddStoryComment(latestStory, text, onSent)
                },
                onReplyComment = onReplyStoryComment?.let { replyFn ->
                    { text, replyTo, onSent ->
                        replyFn(latestStory, text, replyTo, onSent)
                    }
                },
                onToggleCommentReaction = onToggleStoryCommentReaction?.let { reactFn ->
                    { commentId, emoji ->
                        reactFn(latestStory.id, commentId, emoji)
                    }
                },
                onReportComment = onReportContent?.let {
                    { comment ->
                        reportingTarget = ReportContentTarget(
                            post = latestStory,
                            contentTypeLabel = "Story Comment",
                            comment = comment
                        )
                    }
                },
                onEditComment = onEditStoryComment?.let { editFn ->
                    { comment, newText, onSaved ->
                        editFn(latestStory.id, comment, newText, onSaved)
                    }
                },
                onDeleteComment = { commentId ->
                    onDeleteStoryComment?.invoke(latestStory.id, commentId)
                },
                onDismiss = { commentingStory = null }
            )
        } else {
            commentingStory = null
        }
    }

    reportingTarget?.let { target ->
        onReportContent?.let { submitReport ->
            ReportContentDialog(
                contentTypeLabel = target.contentTypeLabel,
                targetAuthorName = target.targetAuthorName,
                contentPreview = target.contentPreview,
                onDismiss = { reportingTarget = null },
                onSubmit = { category, details ->
                    submitReport(
                        target.post,
                        target.contentTypeLabel,
                        category,
                        details,
                        target.comment
                    ) {
                        reportingTarget = null
                        storyFeedbackBanner = "Report submitted — thank you"
                    }
                }
            )
        } ?: run { reportingTarget = null }
    }

    editingStory?.let { targetStory ->
        EditStoryDialog(
            story = targetStory,
            onSave = { encodedText ->
                onEditStory?.invoke(targetStory, encodedText)
                editingStory = null
            },
            onDelete = {
                editingStory = null
                onDeleteStory(targetStory)
                if (activeGroup.stories.size <= 1) {
                    onDismiss()
                } else {
                    goNext()
                }
            },
            onDismiss = { editingStory = null }
        )
    }
}

@Composable
private fun EditStoryDialog(
    story: ProfilePost,
    onSave: (encodedStoryText: String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val isMediaStory = story.isVideoStory() || story.imageBase64.isNotBlank()
    var draftCaption by remember(story.id) { mutableStateOf(story.storyDisplayText()) }
    var selectedBg by remember(story.id) { mutableStateOf(story.storyBackgroundStyle()) }
    var confirmDelete by remember(story.id) { mutableStateOf(false) }
    val canSave = isMediaStory || draftCaption.trim().isNotBlank()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 24.dp)
                .testTag("edit_story_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Edit Story",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("edit_story_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close edit story dialog"
                        )
                    }
                }

                OutlinedTextField(
                    value = draftCaption,
                    onValueChange = { draftCaption = it.take(880) },
                    label = { Text(if (isMediaStory) "Story caption (optional)" else "Story text") },
                    placeholder = { Text("Update your story text…") },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_story_text_input")
                )

                if (!isMediaStory) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Background Style",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StoryBackgroundStyle.entries.forEach { style ->
                                val isPicked = selectedBg == style
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(storyStyleBrush(style))
                                        .border(
                                            width = if (isPicked) 3.dp else 1.dp,
                                            color = if (isPicked) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.5f),
                                            shape = CircleShape
                                        )
                                        .clickable { selectedBg = style }
                                        .testTag("edit_story_bg_${style.id}")
                                )
                            }
                        }
                    }
                }

                if (confirmDelete) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Delete this story?",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { confirmDelete = false }) {
                                Text("Cancel")
                            }
                            Button(
                                onClick = onDelete,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("edit_story_confirm_delete_button")
                            ) {
                                Text("Delete")
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { confirmDelete = true },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier.testTag("edit_story_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Delete")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = onDismiss) {
                                Text("Cancel")
                            }
                            Button(
                                onClick = {
                                    val encoded = ProfilePost.encodeStoryText(
                                        backgroundStyleId = selectedBg.id,
                                        caption = draftCaption,
                                        friendsOnly = story.isFriendsOnlyStory(),
                                        isVideo = story.isVideoStory(),
                                        videoDurationSec = if (story.isVideoStory()) story.storyVideoDurationSec() else 0
                                    )
                                    onSave(encoded)
                                },
                                enabled = canSave,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("edit_story_save_button")
                            ) {
                                Text("Save")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StoryTextureVideoPlayer(
    videoFile: File,
    isMuted: Boolean,
    modifier: Modifier = Modifier
) {
    val holder = remember(videoFile.absolutePath) {
        object {
            var mediaPlayer: MediaPlayer? = null
            var surface: Surface? = null
            var prepared: Boolean = false
            var desiredMute: Boolean = isMuted

            fun applyMute() {
                val mp = mediaPlayer ?: return
                if (!prepared) return
                val vol = if (desiredMute) 0f else 1f
                runCatching { mp.setVolume(vol, vol) }
            }

            fun release() {
                prepared = false
                mediaPlayer?.let { mp ->
                    runCatching { if (mp.isPlaying) mp.stop() }
                    runCatching { mp.release() }
                }
                mediaPlayer = null
                surface?.let { runCatching { it.release() } }
                surface = null
            }
        }
    }

    LaunchedEffect(isMuted) {
        holder.desiredMute = isMuted
        holder.applyMute()
    }

    DisposableEffect(videoFile.absolutePath) {
        onDispose { holder.release() }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextureView(ctx).apply {
                keepScreenOn = true
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                        keepScreenOn = true
                        holder.release()
                        val surf = Surface(st)
                        holder.surface = surf
                        val mp = MediaPlayer()
                        holder.mediaPlayer = mp
                        runCatching {
                            mp.setDataSource(videoFile.absolutePath)
                            mp.setSurface(surf)
                            mp.isLooping = true
                            mp.setOnPreparedListener {
                                holder.prepared = true
                                holder.applyMute()
                                runCatching { mp.start() }
                            }
                            mp.setOnErrorListener { _, _, _ -> true }
                            mp.prepareAsync()
                        }
                    }

                    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) = Unit
                    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                        keepScreenOn = false
                        holder.release()
                        return true
                    }

                    override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                }
            }
        },
        update = { view ->
            view.keepScreenOn = true
        },
        onRelease = { view ->
            view.keepScreenOn = false
        }
    )
}
