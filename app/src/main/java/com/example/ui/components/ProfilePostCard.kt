package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AddReaction
import androidx.compose.material.icons.rounded.CardMembership
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ProfilePost
import kotlinx.coroutines.launch
import com.example.data.StaffTier
import com.example.ui.theme.AdminNameRedDark
import com.example.ui.theme.AdminNameRedLight
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SupportNameGreenDark
import com.example.ui.theme.SupportNameGreenLight
import com.example.ui.theme.VoxInkPrimary
import com.example.ui.theme.VoxTheme
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

fun formatPostDateTime(ts: Timestamp?): String {
    val date = (ts ?: Timestamp.now()).toDate()
    val formatter = SimpleDateFormat("MMM d · h:mm a", Locale.getDefault())
    return formatter.format(date)
}

fun parsePostStyleColorOrNull(hex: String): Color? {
    val clean = hex.trim()
    if (!clean.startsWith("#") || (clean.length != 7 && clean.length != 9)) return null
    return runCatching { Color(android.graphics.Color.parseColor(clean)) }.getOrNull()
}

fun contrastTextColorForBg(bgColor: Color): Color {
    return if (bgColor.luminance() > 0.55f) VoxInkPrimary else Color.White
}

@Composable
fun PostColorStylePicker(
    selectedBgHex: String,
    selectedTextHex: String,
    onSelectBgHex: (String) -> Unit,
    onSelectTextHex: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("post_color_style_picker")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Background Color Swatches
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.width(56.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "BG",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    itemsIndexed(ProfilePost.POST_BG_COLOR_PRESETS) { idx, (hex, label) ->
                        val isSelected = selectedBgHex.equals(hex, ignoreCase = true)
                        val swatchColor = parsePostStyleColorOrNull(hex)
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(swatchColor ?: MaterialTheme.colorScheme.surface)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                )
                                .clickable { onSelectBgHex(hex) }
                                .testTag("post_bg_color_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                isSelected -> {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "$label background selected",
                                        tint = swatchColor?.let { contrastTextColorForBg(it) }
                                            ?: MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                swatchColor == null -> {
                                    Text(
                                        text = "×",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Text Color Swatches
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Text",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(56.dp)
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    itemsIndexed(ProfilePost.POST_TEXT_COLOR_PRESETS) { idx, (hex, label) ->
                        val isSelected = selectedTextHex.equals(hex, ignoreCase = true)
                        val swatchColor = parsePostStyleColorOrNull(hex)
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(swatchColor ?: MaterialTheme.colorScheme.surface)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                )
                                .clickable { onSelectTextHex(hex) }
                                .testTag("post_text_color_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                isSelected -> {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "$label text color selected",
                                        tint = swatchColor?.let { contrastTextColorForBg(it) }
                                            ?: MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                swatchColor == null -> {
                                    Text(
                                        text = "A",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun ProfilePostCard(
    post: ProfilePost,
    currentUserId: String,
    canDelete: Boolean,
    latestAuthorPhotoBase64: String? = null,
    isUnlocked: Boolean = true,
    viewerIsAdultVerified: Boolean = true,
    isProcessingUnlock: Boolean = false,
    onAuthorClick: (() -> Unit)? = null,
    onOriginalAuthorClick: ((String) -> Unit)? = null,
    onRequestAgeVerification: (() -> Unit)? = null,
    onUnlockPost: (() -> Unit)? = null,
    onSubscribeCreator: (() -> Unit)? = null,
    onBoostPost: (() -> Unit)? = null,
    onOpenComments: (() -> Unit)? = null,
    onSharePost: (() -> Unit)? = null,
    onToggleReaction: ((String) -> Unit)? = null,
    onLongPressReaction: ((emoji: String, userIds: List<String>) -> Unit)? = null,
    isStaffFreePerks: Boolean = false,
    @Suppress("UNUSED_PARAMETER") onToggleLike: () -> Unit = {},
    onDelete: () -> Unit,
    canEdit: Boolean = false,
    onEdit: (() -> Unit)? = null,
    onReportPost: ((ProfilePost) -> Unit)? = null,
    onReportPhoto: ((ProfilePost) -> Unit)? = null,
    onPostClick: (() -> Unit)? = null,
    edgeToEdge: Boolean = false,
    compactFeed: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tier = post.authorTierEnum()
    val effectiveTier = if (post.authorId.isNotBlank() && post.authorId in LocalDisguisedAdminUserIds.current) {
        LocalEffectiveStaffTiersByUserId.current[post.authorId] ?: StaffTier.USER
    } else {
        tier
    }
    val isBoosted = post.isCurrentlyBoosted()
    val effectiveAvatarPhoto = latestAuthorPhotoBase64?.ifBlank { post.authorPhotoBase64 } ?: post.authorPhotoBase64
    val postImageBitmap = rememberBase64ImageBitmap(post.imageBase64)
    var showFullPhoto by remember { mutableStateOf(false) }
    var showReactionPicker by remember(post.id) { mutableStateOf(false) }
    var showOverflowMenu by remember(post.id) { mutableStateOf(false) }
    val activeReactions = remember(post.reactionsByEmoji) { post.nonEmptyReactions() }
    val haptics = LocalHapticFeedback.current
    val isOwnPost = post.authorId == currentUserId
    val contentViewRecorder = LocalContentViewRecorder.current

    LaunchedEffect(post.id) {
        if (post.id.isNotBlank()) {
            contentViewRecorder?.recordPostView(post.id)
        }
    }

    val vox = VoxTheme.colors
    val cardShape = when {
        edgeToEdge -> RectangleShape
        compactFeed -> RoundedCornerShape(18.dp)
        else -> RoundedCornerShape(22.dp)
    }
    val cardBackgroundColor = if (edgeToEdge && isBoosted) {
        ModAmber.copy(alpha = 0.06f).compositeOver(vox.cardSurface)
    } else {
        vox.cardSurface
    }
    Surface(
        shape = cardShape,
        color = cardBackgroundColor,
        shadowElevation = when {
            edgeToEdge || vox.isDark -> 0.dp
            compactFeed -> 2.dp
            else -> 1.5.dp
        },
        border = if (edgeToEdge) null else BorderStroke(
            width = if (isBoosted) 1.25.dp else 1.dp,
            color = if (isBoosted) ModAmber.copy(alpha = 0.72f) else vox.cardBorder.copy(alpha = 0.72f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .then(if (edgeToEdge) Modifier else Modifier.clip(cardShape))
            .then(
                when {
                    onPostClick != null && !isOwnPost && onReportPost != null -> {
                        Modifier.combinedClickable(
                            onClick = onPostClick,
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onReportPost(post)
                            }
                        )
                    }
                    onPostClick != null -> {
                        Modifier.clickable(
                            onClickLabel = "Open post details",
                            onClick = onPostClick
                        )
                    }
                    !isOwnPost && onReportPost != null -> {
                        Modifier.combinedClickable(
                            onClick = {},
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onReportPost(post)
                            }
                        )
                    }
                    else -> Modifier
                }
            )
            .testTag("profile_post_card_${post.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(
                start = when {
                    compactFeed -> 15.dp
                    edgeToEdge -> 14.dp
                    else -> 15.dp
                },
                end = when {
                    compactFeed -> 15.dp
                    edgeToEdge -> 14.dp
                    else -> 15.dp
                },
                top = when {
                    compactFeed -> 13.dp
                    edgeToEdge -> 12.dp
                    else -> 15.dp
                },
                bottom = when {
                    compactFeed -> 6.dp
                    edgeToEdge -> 12.dp
                    else -> 15.dp
                }
            ),
            verticalArrangement = Arrangement.spacedBy(if (compactFeed) 8.dp else 10.dp)
        ) {
            // Boosted Top-of-Discovery Banner (shown inline in footer for compactFeed cards)
            if (isBoosted && !compactFeed) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ModAmber.copy(alpha = 0.14f),
                    border = BorderStroke(0.8.dp, ModAmber.copy(alpha = 0.42f)),
                    modifier = Modifier.testTag("boosted_post_badge_${post.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RocketLaunch,
                            contentDescription = "Boosted to top of Discovery",
                            tint = ModAmber,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Top of Discovery · Boosted (${post.boostRemainingLabel()})",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            ),
                            color = ModAmber
                        )
                    }
                }
            }

            // Shared-From Attribution Pill (for reposted unlocked posts)
            val liveAuthorName = resolveLiveDisplayName(post.authorId, post.authorName).ifBlank { "Member" }
            val liveSharedFromName = resolveLiveDisplayName(post.sharedFromAuthorId, post.sharedFromAuthorName)
            if (post.sharedFromPostId.isNotBlank() && liveSharedFromName.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .then(
                            if (onOriginalAuthorClick != null && post.sharedFromAuthorId.isNotBlank()) {
                                Modifier.clickable(
                                    onClickLabel = "View $liveSharedFromName's mini profile"
                                ) { onOriginalAuthorClick(post.sharedFromAuthorId) }
                            } else {
                                Modifier
                            }
                        )
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .testTag("shared_from_label_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Repeat,
                        contentDescription = "Shared post",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Shared from $liveSharedFromName",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Author Header Row (tapping avatar or username opens mini profile)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .then(
                            if (onAuthorClick != null) {
                                Modifier.clickable(
                                    onClickLabel = "View $liveAuthorName's mini profile",
                                    onClick = onAuthorClick
                                )
                            } else {
                                Modifier
                            }
                        )
                        .padding(vertical = 2.dp)
                        .testTag("post_author_header_${post.id}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SpeakingAvatarCircle(
                        displayName = liveAuthorName,
                        colorHex = post.authorColorHex.ifBlank { "#0088FF" },
                        speakingLevel = 0f,
                        micActive = false,
                        size = if (compactFeed) 38.dp else 42.dp,
                        photoBase64 = effectiveAvatarPhoto,
                        userId = post.authorId
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    if (compactFeed) {
                        val compactAuthorLabel = when (effectiveTier) {
                            StaffTier.ADMIN, StaffTier.SUPPORT -> "@$liveAuthorName"
                            else -> liveAuthorName
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = compactAuthorLabel,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp
                                    ),
                                    color = usernameColor(tier, userId = post.authorId),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .testTag("post_author_name_${post.id}")
                                )
                                if (effectiveTier.isStaff()) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    ) {
                                        Text(
                                            text = "Staff",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.5.sp
                                            ),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.5.dp),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                } else {
                                    StaffTierBadge(tier = tier, userId = post.authorId)
                                }
                            }
                            Text(
                                text = formatPostDateTime(post.createdAt),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = liveAuthorName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = usernameColor(tier, userId = post.authorId),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .testTag("post_author_name_${post.id}")
                                )
                                StaffTierBadge(tier = tier, userId = post.authorId)
                            }
                            val cleanAuthorHandle = post.authorHandle.trim().removePrefix("@")
                            Text(
                                text = if (tier == StaffTier.ADMIN || cleanAuthorHandle.isBlank()) {
                                    formatPostDateTime(post.createdAt)
                                } else {
                                    "@$cleanAuthorHandle · ${formatPostDateTime(post.createdAt)}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (compactFeed) {
                    val hasAnyOverflowItem = (canEdit && onEdit != null) ||
                        canDelete ||
                        (isOwnPost && onBoostPost != null) ||
                        onSharePost != null ||
                        onAuthorClick != null ||
                        (!isOwnPost && onReportPost != null)
                    if (hasAnyOverflowItem) {
                        Box {
                            IconButton(
                                onClick = { showOverflowMenu = true },
                                modifier = Modifier.testTag("post_overflow_menu_${post.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreHoriz,
                                    contentDescription = "Post options",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false }
                            ) {
                                if (canEdit && onEdit != null) {
                                    DropdownMenuItem(
                                        text = { Text("Edit Post") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        modifier = Modifier.testTag("edit_post_${post.id}"),
                                        onClick = {
                                            showOverflowMenu = false
                                            onEdit()
                                        }
                                    )
                                }
                                if (isOwnPost && onBoostPost != null) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                when {
                                                    isStaffFreePerks && isBoosted -> "Re-boost (Staff)"
                                                    isStaffFreePerks -> "Boost Post (Staff)"
                                                    isBoosted -> "Re-boost · 5 pts"
                                                    else -> "Boost Post · 5 pts"
                                                }
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.RocketLaunch,
                                                contentDescription = null,
                                                tint = ModAmber,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        enabled = !isProcessingUnlock,
                                        onClick = {
                                            showOverflowMenu = false
                                            onBoostPost()
                                        }
                                    )
                                }
                                if (onSharePost != null) {
                                    DropdownMenuItem(
                                        text = { Text("Share Post") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Share,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            onSharePost()
                                        }
                                    )
                                }
                                if (onAuthorClick != null) {
                                    DropdownMenuItem(
                                        text = { Text("View Profile") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Person,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            onAuthorClick()
                                        }
                                    )
                                }
                                if (!isOwnPost && onReportPost != null) {
                                    DropdownMenuItem(
                                        text = { Text("Report Post", color = MaterialTheme.colorScheme.error) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Flag,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            onReportPost(post)
                                        }
                                    )
                                }
                                if (canDelete) {
                                    DropdownMenuItem(
                                        text = { Text("Delete Post", color = MaterialTheme.colorScheme.error) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        modifier = Modifier.testTag("delete_post_${post.id}"),
                                        onClick = {
                                            showOverflowMenu = false
                                            onDelete()
                                        }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    if (canEdit && onEdit != null) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier.testTag("edit_post_${post.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit post",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    if (canDelete) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("delete_post_${post.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete post",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Text Update Body (supports custom background & text colors)
            val postDisplayText = remember(post.text) { post.postDisplayText() }
            val postBgColor = remember(post.text) { parsePostStyleColorOrNull(post.postBackgroundColorHex()) }
            val postTextColor = remember(post.text) { parsePostStyleColorOrNull(post.postTextColorHex()) }
            if (postDisplayText.isNotBlank()) {
                if (postBgColor != null) {
                    val resolvedTextColor = postTextColor ?: contrastTextColorForBg(postBgColor)
                    val isFeatureTextCard = postImageBitmap == null && postDisplayText.length <= 240
                    Surface(
                        shape = RoundedCornerShape(if (compactFeed) 14.dp else 16.dp),
                        color = postBgColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("styled_post_body_${post.id}")
                    ) {
                        LinkifiedText(
                            text = postDisplayText,
                            style = when {
                                compactFeed -> MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                    lineHeight = 20.sp
                                )
                                isFeatureTextCard -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                else -> MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            },
                            color = resolvedTextColor,
                            linkColor = resolvedTextColor,
                            textAlign = if (isFeatureTextCard) TextAlign.Center else TextAlign.Start,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = if (compactFeed) 14.dp else 16.dp,
                                    vertical = when {
                                        compactFeed -> 12.dp
                                        isFeatureTextCard -> 22.dp
                                        else -> 14.dp
                                    }
                                )
                        )
                    }
                } else {
                    LinkifiedText(
                        text = postDisplayText,
                        style = if (compactFeed) {
                            MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.5.sp,
                                lineHeight = 20.5.sp
                            )
                        } else {
                            MaterialTheme.typography.bodyMedium
                        },
                        color = postTextColor ?: MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Public Photo Attachment (youth-friendly: no locked photo paywall)
            if (postImageBitmap != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 340.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .combinedClickable(
                            onClick = { showFullPhoto = true },
                            onLongClick = if (!isOwnPost && (onReportPhoto != null || onReportPost != null)) {
                                {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    (onReportPhoto ?: onReportPost)?.invoke(post)
                                }
                            } else {
                                null
                            }
                        )
                        .testTag("post_photo_${post.id}")
                ) {
                    Image(
                        bitmap = postImageBitmap,
                        contentDescription = "Photo posted by ${post.authorName}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Active Emoji Reaction Pills (with count + long-press to see who reacted)
            if (activeReactions.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    activeReactions.forEach { (emoji, uids) ->
                        val mine = uids.contains(currentUserId)
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (mine) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (mine) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .combinedClickable(
                                    onClick = { onToggleReaction?.invoke(emoji) },
                                    onLongClick = { onLongPressReaction?.invoke(emoji, uids) }
                                )
                                .testTag("post_reaction_chip_${post.id}_$emoji")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = emoji,
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Text(
                                    text = "${uids.size}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (mine) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Expandable Emoji Picker Strip for Post Reactions
            if (showReactionPicker && onToggleReaction != null) {
                var showAllPostEmojis by remember(post.id, showReactionPicker) { mutableStateOf(false) }
                Surface(
                    shape = if (showAllPostEmojis) RoundedCornerShape(18.dp) else RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.testTag("post_reaction_picker_${post.id}")
                ) {
                    if (showAllPostEmojis) {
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
                                    color = MaterialTheme.colorScheme.primary
                                )
                                IconButton(
                                    onClick = { showAllPostEmojis = false },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Collapse emojis",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 190.dp)
                                    .verticalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                ProfilePost.ALLOWED_REACTIONS.forEach { emoji ->
                                    val reacted = post.hasReacted(emoji, currentUserId)
                                    Surface(
                                        shape = CircleShape,
                                        color = if (reacted) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                showReactionPicker = false
                                                onToggleReaction(emoji)
                                            }
                                            .testTag("post_react_pick_${post.id}_$emoji")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = emoji,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ProfilePost.QUICK_REACTIONS.forEach { emoji ->
                                val reacted = post.hasReacted(emoji, currentUserId)
                                Surface(
                                    shape = CircleShape,
                                    color = if (reacted) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            showReactionPicker = false
                                            onToggleReaction(emoji)
                                        }
                                        .testTag("post_react_pick_${post.id}_$emoji")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = emoji,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .clickable { showAllPostEmojis = true }
                                    .testTag("post_react_more_${post.id}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "More reaction emojis",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Action Footer: balanced single-line row with divider for Discover compactFeed, or pill FlowRow otherwise
            if (compactFeed) {
                HorizontalDivider(
                    color = vox.cardBorder.copy(alpha = 0.5f),
                    modifier = Modifier.padding(top = 2.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (onToggleReaction != null) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { showReactionPicker = !showReactionPicker }
                                .padding(horizontal = 5.dp, vertical = 4.dp)
                                .testTag("react_post_${post.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddReaction,
                                    contentDescription = "React to post",
                                    tint = if (showReactionPicker) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "React",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 11.5.sp
                                    ),
                                    color = if (showReactionPicker) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    if (onOpenComments != null) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onOpenComments)
                                .padding(horizontal = 5.dp, vertical = 4.dp)
                                .testTag("comment_post_${post.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = "Comment on post",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (post.commentCount <= 0L) "Comment" else "Comment (${post.commentCount})",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 11.5.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    if (onSharePost != null) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onSharePost)
                                .padding(horizontal = 5.dp, vertical = 4.dp)
                                .testTag("share_post_${post.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "Share post",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (post.shareCount <= 0L) "Share" else "Share (${post.shareCount})",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 11.5.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    val canTapBoost = post.authorId == currentUserId && onBoostPost != null
                    if (isBoosted || canTapBoost) {
                        Box(
                            modifier = Modifier
                                .then(
                                    if (canTapBoost) {
                                        Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable(enabled = !isProcessingUnlock) { onBoostPost?.invoke() }
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(horizontal = 5.dp, vertical = 4.dp)
                                .testTag(if (isBoosted) "boosted_post_badge_${post.id}" else "boost_post_${post.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RocketLaunch,
                                    contentDescription = if (isBoosted) "Boosted post" else "Boost to top of Discovery",
                                    tint = if (isBoosted) ModAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isBoosted) "Boosted" else "Boost",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isBoosted) FontWeight.SemiBold else FontWeight.Medium,
                                        fontSize = 11.5.sp
                                    ),
                                    color = if (isBoosted) ModAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    ViewCountInlineRow(
                        viewCount = post.viewCount,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        iconSize = 14.dp,
                        modifier = Modifier
                            .padding(end = 2.dp)
                            .testTag("post_views_pill_${post.id}")
                    )
                }
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Quick Emoji React Pill (includes ❤️, 👍, 😂, 😮, 😢, 🔥)
                    if (onToggleReaction != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (showReactionPicker) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { showReactionPicker = !showReactionPicker }
                                .testTag("react_post_${post.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddReaction,
                                    contentDescription = "React to post",
                                    tint = if (showReactionPicker) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "React",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (showReactionPicker) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Comment Pill
                    if (onOpenComments != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onOpenComments)
                                .testTag("comment_post_${post.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = "Comment on post",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = if (post.commentCount <= 0L) "Comment" else "${post.commentCount}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Share Pill
                    if (onSharePost != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onSharePost)
                                .testTag("share_post_${post.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "Share post",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = if (post.shareCount <= 0L) "Share" else "${post.shareCount}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Boost to Top of Discovery Pill (Author only · 5 pts / FREE for Staff)
                    if (post.authorId == currentUserId && onBoostPost != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ModAmber.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(enabled = !isProcessingUnlock, onClick = onBoostPost)
                                .testTag("boost_post_${post.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RocketLaunch,
                                    contentDescription = "Boost to top of Discovery",
                                    tint = ModAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = when {
                                        isStaffFreePerks && isBoosted -> "Re-boost · FREE (Staff)"
                                        isStaffFreePerks -> "Boost to Top · FREE (Staff)"
                                        isBoosted -> "Re-boost · 5 pts (\$5)"
                                        else -> "Boost to Top · 5 pts (\$5)"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ModAmber
                                )
                            }
                        }
                    }

                    // Public View Count Pill (visible to all users on every post & photo)
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.testTag("post_views_pill_${post.id}")
                    ) {
                        ViewCountInlineRow(
                            viewCount = post.viewCount,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            iconSize = 15.dp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
        if (edgeToEdge) {
            HorizontalDivider(
                thickness = if (isBoosted) 1.5.dp else 1.dp,
                color = if (isBoosted) ModAmber.copy(alpha = 0.65f) else vox.cardBorder
            )
        }
        }
    }

    if (showFullPhoto && post.imageBase64.isNotBlank()) {
        val photoReportHandler = if (!isOwnPost) (onReportPhoto ?: onReportPost) else null
        FullScreenPhotoDialog(
            photoBase64 = post.imageBase64,
            contentDescription = "Full photo by ${post.authorName}",
            viewCount = post.viewCount,
            onDismiss = { showFullPhoto = false },
            onReportPhoto = photoReportHandler?.let { handler ->
                {
                    showFullPhoto = false
                    handler(post)
                }
            }
        )
    }
}

@Composable
fun EditProfilePostDialog(
    post: ProfilePost,
    onSave: (newText: String, newImageBase64: String?) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var draftText by remember(post.id) { mutableStateOf(post.postDisplayText()) }
    var draftBgHex by remember(post.id) { mutableStateOf(post.postBackgroundColorHex()) }
    var draftTextHex by remember(post.id) { mutableStateOf(post.postTextColorHex()) }
    var draftImageBase64 by remember(post.id) { mutableStateOf(post.imageBase64) }
    var imageChanged by remember(post.id) { mutableStateOf(false) }
    var isEncodingPhoto by remember(post.id) { mutableStateOf(false) }
    var confirmDelete by remember(post.id) { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isEncodingPhoto = true
            scope.launch {
                val encoded = encodeImageUriToBase64Jpeg(
                    context = context,
                    uri = uri,
                    squareCrop = false,
                    maxBase64Chars = 440_000
                )
                if (!encoded.isNullOrBlank()) {
                    draftImageBase64 = encoded
                    imageChanged = true
                }
                isEncodingPhoto = false
            }
        }
    }

    val previewBitmap = rememberBase64ImageBitmap(draftImageBase64)
    val canSave = !isEncodingPhoto && (draftText.trim().isNotBlank() || draftImageBase64.isNotBlank())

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
                .testTag("edit_profile_post_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (post.imageBase64.isNotBlank()) "Edit Picture Post" else "Edit Post",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("edit_post_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close edit post dialog"
                        )
                    }
                }

                val editBgColor = remember(draftBgHex) { parsePostStyleColorOrNull(draftBgHex) }
                val editTextColor = remember(draftTextHex, editBgColor) {
                    parsePostStyleColorOrNull(draftTextHex)
                        ?: editBgColor?.let { contrastTextColorForBg(it) }
                }

                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it.take(940) },
                    label = if (editBgColor == null) {
                        { Text(if (draftImageBase64.isNotBlank()) "Caption" else "Post text") }
                    } else null,
                    placeholder = {
                        Text(
                            text = "Write an update or caption…",
                            color = (editTextColor ?: MaterialTheme.colorScheme.onSurfaceVariant).copy(alpha = 0.65f)
                        )
                    },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = editBgColor ?: MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        unfocusedContainerColor = editBgColor ?: MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        focusedTextColor = editTextColor ?: MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = editTextColor ?: MaterialTheme.colorScheme.onSurface,
                        cursorColor = editTextColor ?: MaterialTheme.colorScheme.primary,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = if (editBgColor != null) Color.Transparent else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_post_text_input")
                )

                PostColorStylePicker(
                    selectedBgHex = draftBgHex,
                    selectedTextHex = draftTextHex,
                    onSelectBgHex = { draftBgHex = it },
                    onSelectTextHex = { draftTextHex = it }
                )

                if (previewBitmap != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp, max = 240.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Image(
                            bitmap = previewBitmap,
                            contentDescription = "Post photo preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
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
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isEncodingPhoto,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_post_pick_photo_button")
                    ) {
                        if (isEncodingPhoto) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Loading…")
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (draftImageBase64.isNotBlank()) "Change Photo" else "Add Photo")
                        }
                    }

                    if (draftImageBase64.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                draftImageBase64 = ""
                                imageChanged = true
                            },
                            enabled = !isEncodingPhoto,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier.testTag("edit_post_remove_photo_button")
                        ) {
                            Text("Remove")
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
                                text = "Delete this post permanently?",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { confirmDelete = false }) {
                                Text("Cancel")
                            }
                            Button(
                                onClick = {
                                    onDelete()
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("edit_post_confirm_delete_button")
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
                            modifier = Modifier.testTag("edit_post_delete_button")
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
                                    onSave(
                                        ProfilePost.encodeStyledPostText(
                                            bodyText = draftText,
                                            bgColorHex = draftBgHex,
                                            textColorHex = draftTextHex
                                        ),
                                        if (imageChanged) draftImageBase64 else null
                                    )
                                },
                                enabled = canSave,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("edit_post_save_button")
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


