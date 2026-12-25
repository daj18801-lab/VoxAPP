package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxTheme
import com.example.ui.theme.contrastingForeground

private data class GuideTipItem(
    val icon: ImageVector,
    val title: String,
    val description: String
)

private data class GuideTopicSection(
    val id: String,
    val tabLabel: String,
    val tabIcon: ImageVector,
    val title: String,
    val subtitle: String,
    val accent: Color,
    val tips: List<GuideTipItem>
)

/**
 * Interactive, tabbed VOX Feature Guide accessible from the top `?` icon.
 * Lets users jump straight to any feature topic (PTT, DMs & Groups, Stories,
 * Reels, Posts, Lock Screen, and More) or browse smoothly step by step.
 */
@Composable
fun VoxFeatureGuideDialog(
    onDismiss: () -> Unit
) {
    val themePrimaryAccent = MaterialTheme.colorScheme.primary
    val sections = remember(themePrimaryAccent) {
        listOf(
            GuideTopicSection(
                id = "ptt",
                tabLabel = "PTT",
                tabIcon = Icons.Rounded.Mic,
                title = "Push-to-Talk & Walkie",
                subtitle = "Talk live like a walkie-talkie or send quick voice notes.",
                accent = SafetyEmerald,
                tips = listOf(
                    GuideTipItem(
                        icon = Icons.Rounded.Mic,
                        title = "Live Walkie-Talkie Channels",
                        description = "Turn on PTT inside any DM or Group DM to open a real-time walkie-talkie channel and talk live with friends."
                    ),
                    GuideTipItem(
                        icon = Icons.Rounded.TouchApp,
                        title = "Floating PTT & Volume Down Key",
                        description = "Hold the on-screen PTT button or Volume Down to transmit. Tap PTT on the live transmitting banner to pop out the floating PTT button (freeing Volume Down), or tap X on the floating button to switch back to Volume Down."
                    ),
                    GuideTipItem(
                        icon = Icons.Rounded.Tune,
                        title = "Always PTT & Smart Auto-Close",
                        description = "Long-press a DM on your Chat tab to toggle Always PTT. Regular PTT sessions auto-close when nobody else is connected; Always PTT keeps the channel ready while releasing Volume Down when you're alone."
                    ),
                    GuideTipItem(
                        icon = Icons.Rounded.RecordVoiceOver,
                        title = "Quick Voice Notes",
                        description = "Record and send voice notes directly in any chat (Free: 15s · 1,000/mo, VOX Pro: 1m · Unlimited, VIP Pro: 2m · Unlimited, Staff & Admins: Unlimited)."
                    )
                )
            ),
            GuideTopicSection(
                id = "dms",
                tabLabel = "DMs & Groups",
                tabIcon = Icons.Rounded.Groups,
                title = "DMs & Group DMs",
                subtitle = "Fast private messaging, media sharing, and live calls with one friend or a whole crew.",
                accent = themePrimaryAccent,
                tips = listOf(
                    GuideTipItem(
                        icon = Icons.Rounded.Groups,
                        title = "Private & Group Conversations",
                        description = "Message anyone 1-on-1 or add multiple friends into a Group DM (Free up to 5, VOX Pro up to 15, VIP Pro up to 25 members)."
                    ),
                    GuideTipItem(
                        icon = Icons.Rounded.CameraAlt,
                        title = "Quick Photos, Videos & View-Once",
                        description = "Tap the + button in a DM to snap a picture, hold to record a quick video, or send a View-Once snap. Preview your shot and tap Send right on screen."
                    ),
                    GuideTipItem(
                        icon = Icons.Rounded.PushPin,
                        title = "Reactions, Replies & Live Activity",
                        description = "Tap a message to react with emojis, or long-press to reply, edit, pin, save, copy, or delete. Live typing and PTT activity lights up in a bright green bubble on your Chat tab."
                    ),
                    GuideTipItem(
                        icon = Icons.Rounded.Call,
                        title = "Voice Calls, Video & Priority Chirps",
                        description = "Start private voice or video calls from the top bar of any DM, or send a Priority Chirp when you need to get a close friend's attention fast."
                    )
                )
            ),
            GuideTopicSection(
                id = "stories",
                tabLabel = "Stories",
                tabIcon = Icons.Rounded.AutoAwesome,
                title = "24-Hour Stories",
                subtitle = "Share quick moments with friends that stay live for 24 hours.",
                accent = LiveCoral,
                tips = listOf(
                    GuideTipItem(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Create Styled Stories",
                        description = "Tap Create in Chats or on your Profile to post photo, video, or colorful text stories with movable captions and custom backgrounds."
                    ),
                    GuideTipItem(
                        icon = Icons.Rounded.PlayArrow,
                        title = "Watch & Reply Instantly",
                        description = "Tap any friend's story ring at the top of the Chat tab to watch, react with emojis, like, leave comments, or send a quick reply straight to their DM."
                    ),
                    GuideTipItem(
                        icon = Icons.Rounded.Tune,
                        title = "Choose Your Audience",
                        description = "Decide whether your story is visible to everyone or just your friends, and delete or manage your active stories anytime."
                    )
                )
            ),
            GuideTopicSection(
                id = "reels",
                tabLabel = "Reels",
                tabIcon = Icons.Rounded.Movie,
                title = "Reels & Top 10",
                subtitle = "Swipe through short vertical clips or create and promote your own.",
                accent = ModAmber,
                tips = listOf(
                    GuideTipItem(
                        icon = Icons.Rounded.Swipe,
                        title = "Swipe to Watch",
                        description = "Open the Reels tab at the bottom and swipe up or down to browse vertical reels up to 30 seconds long."
                    ),
                    GuideTipItem(
                        icon = Icons.Rounded.Edit,
                        title = "Record, Upload & Edit",
                        description = "Tap the center + button on the Reels tab to record a clip, upload a video, or add pictures. Layer custom text and quick edits before posting."
                    ),
                    GuideTipItem(
                        icon = Icons.Rounded.Star,
                        title = "Engage, Manage & Promote",
                        description = "Like, comment, share, and save reels. Edit or delete your own anytime, or Promote a reel so it climbs into the Top 10 Reels tab under Discover."
                    ),
                    GuideTipItem(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Daily Reel Limits by Tier",
                        description = "Free accounts can post 1 reel per day, VOX Pro members can post 3 reels per day, and VIP Pro members can post up to 6 reels per day."
                    )
                )
            ),
            GuideTopicSection(
                id = "posts",
                tabLabel = "Posts",
                tabIcon = Icons.Rounded.PhotoLibrary,
                title = "Posts & Notifications",
                subtitle = "Share updates on your profile and keep every notification handy.",
                accent = themePrimaryAccent,
                tips = listOf(
                    GuideTipItem(
                        icon = Icons.Rounded.PhotoLibrary,
                        title = "Share Profile Posts",
                        description = "Post photos, videos, or styled text cards to your profile feed so friends and followers can catch up anytime."
                    ),
                    GuideTipItem(
                        icon = Icons.Rounded.Favorite,
                        title = "Likes, Reactions & Threaded Comments",
                        description = "React with emojis, like posts, leave comments, and reply directly to individual comments."
                    ),
                    GuideTipItem(
                        icon = Icons.Rounded.Notifications,
                        title = "Notification Bell History",
                        description = "Tap the Bell icon at the top to see all your likes, comments, follows, and alerts. New items alert you once, then stay saved in your scrollable bell list."
                    )
                )
            ),
            GuideTopicSection(
                id = "lockscreen",
                tabLabel = "Lock Screen",
                tabIcon = Icons.Rounded.Lock,
                title = "Lock Screen Mode",
                subtitle = "Stay connected, listen to voice notes, and view media without unlocking.",
                accent = themePrimaryAccent,
                tips = listOf(
                    GuideTipItem(
                        icon = Icons.Rounded.Lock,
                        title = "Quick Replies & Walkie PTT",
                        description = "Turn on Lock Screen Mode to talk on PTT, tap a quick reply, or react to incoming DMs right from your lock screen."
                    ),
                    GuideTipItem(
                        icon = Icons.Rounded.VolumeUp,
                        title = "Listen to Voice Notes",
                        description = "Tap Play directly on the lock-screen DM card to hear voice notes with a live progress bar — no need to unlock first."
                    ),
                    GuideTipItem(
                        icon = Icons.Rounded.Videocam,
                        title = "View Photos, Snaps & Videos",
                        description = "Tap sent pictures, View-Once snaps, or videos right on the lock screen to view them full screen with pinch-to-zoom, playback controls, and Save."
                    ),
                    GuideTipItem(
                        icon = Icons.Rounded.Swipe,
                        title = "Swipe Through Recent Messages",
                        description = "Swipe left or right inside the lock-screen DM card to read earlier messages or switch between your latest chats."
                    )
                )
            ),
            GuideTopicSection(
                id = "more",
                tabLabel = "More",
                tabIcon = Icons.Rounded.Explore,
                title = "Rooms, Discover & Settings",
                subtitle = "Explore live lounges, find new friends, and personalize VOX your way.",
                accent = SafetyEmerald,
                tips = listOf(
                    GuideTipItem(
                        icon = Icons.Rounded.GraphicEq,
                        title = "Live Rooms & Floating Video",
                        description = "Visit the Rooms tab to join public audio/video lounges or host your own stage. Double-tap any live camera to pop it into a floating window."
                    ),
                    GuideTipItem(
                        icon = Icons.Rounded.Explore,
                        title = "Discover & Top Reels",
                        description = "Use the Discover tab to find new people, browse suggested accounts, and watch trending clips in the Top Reels tab."
                    ),
                    GuideTipItem(
                        icon = Icons.Rounded.Palette,
                        title = "Themes, Sounds & Privacy",
                        description = "Open your Profile tab to switch light/dark themes, enable Do Not Disturb, pick custom PTT tones, set friend nicknames, and manage VOX Pro or VIP Pro perks."
                    )
                )
            )
        )
    }

    var selectedIndex by remember { mutableIntStateOf(0) }
    val activeSection = sections[selectedIndex]
    val chipListState = rememberLazyListState()
    val contentScrollState = rememberScrollState()

    LaunchedEffect(selectedIndex) {
        chipListState.animateScrollToItem(selectedIndex)
        contentScrollState.scrollTo(0)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        EnableVolumeDownPttInDialog()
        val vox = VoxTheme.colors
        val popup = VoxTheme.popupStyle
        Surface(
            shape = popup.dialogShape,
            color = popup.surfaceColor(vox),
            tonalElevation = 6.dp,
            shadowElevation = popup.shadowElevation,
            border = popup.borderStroke(vox),
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .widthIn(max = 430.dp)
                .heightIn(max = 640.dp)
                .testTag("vox_welcome_guide_dialog")
        ) {
            VoxLayoutAccentFrame(accentColor = activeSection.accent) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(vox.subtleCardSurface)
                        .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = activeSection.accent.copy(alpha = 0.16f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.HelpOutline,
                                contentDescription = null,
                                tint = activeSection.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "VOX Feature Guide",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Tap any topic below to explore",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("welcome_guide_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close guide",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Quick-Jump Topic Navigation Chips
                LazyRow(
                    state = chipListState,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    itemsIndexed(sections) { index, section ->
                        val isSelected = index == selectedIndex
                        Surface(
                            onClick = { selectedIndex = index },
                            shape = RoundedCornerShape(999.dp),
                            color = if (isSelected) {
                                section.accent
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) {
                                    section.accent
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                }
                            ),
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .testTag("guide_topic_chip_${section.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                val chipOnAccent = section.accent.contrastingForeground()
                                Icon(
                                    imageVector = section.tabIcon,
                                    contentDescription = null,
                                    tint = if (isSelected) chipOnAccent else section.accent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = section.tabLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                                    ),
                                    color = if (isSelected) chipOnAccent else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // Active Section Content (Scrollable)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                ) {
                    AnimatedContent(
                        targetState = activeSection,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "vox_feature_guide_section"
                    ) { section ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(contentScrollState)
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Section Overview Card
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = section.accent.copy(alpha = 0.11f),
                                border = BorderStroke(1.dp, section.accent.copy(alpha = 0.30f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    section.accent.copy(alpha = 0.14f),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(section.accent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = section.tabIcon,
                                            contentDescription = null,
                                            tint = section.accent.contrastingForeground(),
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = section.title,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 15.sp
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = section.accent.copy(alpha = 0.20f)
                                            ) {
                                                Text(
                                                    text = "${selectedIndex + 1}/${sections.size}",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 10.sp
                                                    ),
                                                    color = section.accent,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = section.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            // Feature Cards
                            section.tips.forEach { tip ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 11.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = section.accent.copy(alpha = 0.14f),
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = tip.icon,
                                                    contentDescription = null,
                                                    tint = section.accent,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = tip.title,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = tip.description,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    lineHeight = 17.sp
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Footer Navigation Bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        sections.indices.forEach { idx ->
                            val isActive = idx == selectedIndex
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .height(5.dp)
                                    .width(if (isActive) 22.dp else 6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (isActive) activeSection.accent
                                        else MaterialTheme.colorScheme.outlineVariant
                                    )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selectedIndex > 0) {
                            OutlinedButton(
                                onClick = { selectedIndex-- },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .testTag("welcome_guide_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = sections[selectedIndex - 1].tabLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .testTag("welcome_guide_skip_button")
                            ) {
                                Text("Close", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        Button(
                            onClick = {
                                if (selectedIndex < sections.lastIndex) {
                                    selectedIndex++
                                } else {
                                    onDismiss()
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = activeSection.accent,
                                contentColor = activeSection.accent.contrastingForeground()
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .testTag("welcome_guide_next_button")
                        ) {
                            Text(
                                text = if (selectedIndex < sections.lastIndex) {
                                    "Next: ${sections[selectedIndex + 1].tabLabel}"
                                } else {
                                    "Got It"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (selectedIndex < sections.lastIndex) {
                                Spacer(modifier = Modifier.width(5.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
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
}
