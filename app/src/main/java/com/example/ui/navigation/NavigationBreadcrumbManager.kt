package com.example.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class NavOriginIcon {
    DM,
    STORY,
    ROOM,
    PROFILE,
    CHATS,
    DISCOVER,
    FRIENDS,
    ROOMS,
    SAFETY,
    WORK
}

data class NavOriginEntry(
    val label: String,
    val icon: NavOriginIcon,
    val isStoryOrigin: Boolean = false
)

/**
 * Remembers the exact Story slide a user hopped out of (e.g., to check an author's Profile or DM)
 * so pressing Back returns them to the exact Story slide instead of losing their place.
 */
data class StoryResumePoint(
    val sourceScreen: String,
    val groupIndex: Int,
    val storyIndex: Int,
    val friendsOnly: Boolean,
    val authorName: String
)

/**
 * Tracks a lightweight stack of human-readable navigation origins so secondary screens
 * (Profiles, Rooms, DMs) can show a subtle visual breadcrumb cue of where the user came from,
 * and Stories can seamlessly resume at the exact slide on Back.
 */
object NavigationBreadcrumbManager {
    private val _originStack = MutableStateFlow<List<NavOriginEntry>>(emptyList())
    val originStack: StateFlow<List<NavOriginEntry>> = _originStack.asStateFlow()

    private val _currentOrigin = MutableStateFlow<NavOriginEntry?>(null)
    val currentOrigin: StateFlow<NavOriginEntry?> = _currentOrigin.asStateFlow()

    private val _pendingStoryResume = MutableStateFlow<StoryResumePoint?>(null)
    val pendingStoryResume: StateFlow<StoryResumePoint?> = _pendingStoryResume.asStateFlow()

    fun pushOrigin(label: String, icon: NavOriginIcon, isStoryOrigin: Boolean = false) {
        val clean = label.trim().take(36)
        if (clean.isBlank()) return
        val next = (_originStack.value + NavOriginEntry(clean, icon, isStoryOrigin)).takeLast(16)
        _originStack.value = next
        _currentOrigin.value = next.lastOrNull()
    }

    fun popOrigin(): NavOriginEntry? {
        val curr = _originStack.value
        if (curr.isEmpty()) {
            _currentOrigin.value = null
            return null
        }
        val popped = curr.last()
        val remaining = curr.dropLast(1)
        _originStack.value = remaining
        _currentOrigin.value = remaining.lastOrNull()
        return popped
    }

    fun clearAll() {
        _originStack.value = emptyList()
        _currentOrigin.value = null
        _pendingStoryResume.value = null
    }

    fun saveStoryResume(point: StoryResumePoint) {
        _pendingStoryResume.value = point
    }

    fun consumeStoryResumeIfMatches(sourceScreen: String): StoryResumePoint? {
        val current = _pendingStoryResume.value ?: return null
        if (current.sourceScreen != sourceScreen) return null
        _pendingStoryResume.value = null
        return current
    }

    fun clearStoryResume() {
        _pendingStoryResume.value = null
    }
}

private fun NavOriginIcon.toVector(): ImageVector = when (this) {
    NavOriginIcon.DM, NavOriginIcon.CHATS -> Icons.AutoMirrored.Rounded.Chat
    NavOriginIcon.STORY -> Icons.Rounded.AutoStories
    NavOriginIcon.ROOM, NavOriginIcon.ROOMS -> Icons.Rounded.GraphicEq
    NavOriginIcon.PROFILE -> Icons.Rounded.Person
    NavOriginIcon.DISCOVER -> Icons.Rounded.Explore
    NavOriginIcon.FRIENDS -> Icons.Rounded.Group
    NavOriginIcon.SAFETY -> Icons.Rounded.Shield
    NavOriginIcon.WORK -> Icons.Rounded.WorkOutline
}

/**
 * Subtle tappable visual breadcrumb cue shown beneath top bars when switching between
 * DMs, Stories, Rooms, and Profiles so returning to the exact previous view takes one tap.
 */
@Composable
fun OriginBreadcrumbBar(
    origin: NavOriginEntry?,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = origin != null,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier.fillMaxWidth()
    ) {
        val activeOrigin = origin ?: return@AnimatedVisibility
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                ),
                modifier = Modifier
                    .heightIn(min = 30.dp)
                    .clickable(onClick = onBackClick)
                    .testTag("origin_breadcrumb_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to ${activeOrigin.label}",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Icon(
                        imageVector = activeOrigin.icon.toVector(),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Back to ${activeOrigin.label}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
