package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.DirectoryEntry
import com.example.data.PresenceStatus
import com.example.data.StaffTier

/**
 * Normalized user entry shown in Followers, Following, and Friends lists.
 */
data class UserConnectionItem(
    val userId: String,
    val displayName: String,
    val handle: String = "",
    val bio: String = "",
    val colorHex: String = "#0088FF",
    val photoBase64: String = "",
    val tier: StaffTier = StaffTier.USER,
    val isPro: Boolean = false,
    val presenceStatus: PresenceStatus = PresenceStatus.OFFLINE
)

fun resolveConnectionItemsFromUserIds(
    userIds: List<String>,
    directoryEntries: List<DirectoryEntry>,
    viewerIsStaff: Boolean,
    nowMillis: Long = System.currentTimeMillis()
): List<UserConnectionItem> {
    val directoryByUid = directoryEntries.associateBy { it.userId }
    return userIds
        .asSequence()
        .filter { it.isNotBlank() }
        .distinct()
        .map { uid ->
            val entry = directoryByUid[uid]
            if (entry != null) {
                UserConnectionItem(
                    userId = uid,
                    displayName = entry.effectiveDisplayName().ifBlank { "Member" },
                    handle = entry.handle,
                    bio = entry.bio,
                    colorHex = entry.avatarColorHex.ifBlank { "#0088FF" },
                    photoBase64 = entry.photoBase64,
                    tier = entry.tierEnum(),
                    isPro = entry.isProActive(nowMillis) && !entry.tierEnum().isStaff(),
                    presenceStatus = entry.displayedStatusFor(
                        viewerIsStaff = viewerIsStaff,
                        nowMillis = nowMillis
                    )
                )
            } else {
                UserConnectionItem(
                    userId = uid,
                    displayName = "VOX Member"
                )
            }
        }
        .sortedWith(
            compareByDescending<UserConnectionItem> { it.presenceStatus == PresenceStatus.ONLINE }
                .thenBy { it.displayName.lowercase() }
        )
        .toList()
}

/**
 * Reusable interactive member row for Followers, Following, and Profile Friends lists.
 */
@Composable
fun UserConnectionRowCard(
    item: UserConnectionItem,
    currentUserId: String,
    testTag: String,
    onClick: () -> Unit
) {
    val isSelf = item.userId == currentUserId
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = !isSelf, onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                SpeakingAvatarCircle(
                    displayName = item.displayName,
                    colorHex = item.colorHex,
                    speakingLevel = 0f,
                    micActive = false,
                    size = 44.dp,
                    photoBase64 = item.photoBase64,
                    userId = item.userId
                )
                PresenceStatusDot(
                    status = item.presenceStatus,
                    size = 11.dp,
                    modifier = Modifier.align(Alignment.BottomEnd)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isSelf) "${item.displayName} (You)" else item.displayName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = usernameColor(
                            tier = item.tier,
                            isPro = item.isPro,
                            userId = item.userId
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    StaffTierBadge(tier = item.tier)
                    if (!item.tier.isStaff() && item.isPro) {
                        ProMemberBadge(tier = item.tier)
                    }
                }
                val subtitle = buildString {
                    if (item.handle.isNotBlank() && item.tier != StaffTier.ADMIN) {
                        append("@${item.handle}")
                    }
                    if (item.bio.isNotBlank()) {
                        if (isNotEmpty()) append(" · ")
                        append(item.bio)
                    }
                }
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!isSelf) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "View ${item.displayName}'s profile",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/**
 * Dialog showing a clickable list of Followers or Following users.
 */
@Composable
fun UserConnectionsListDialog(
    title: String,
    emptyMessage: String,
    items: List<UserConnectionItem>,
    currentUserId: String,
    onOpenUserProfile: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            shadowElevation = 16.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 520.dp)
                .testTag("user_connections_list_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (items.size == 1) "1 member" else "${items.size} members",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("user_connections_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close list"
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                if (items.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp, horizontal = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = emptyMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                            .testTag("user_connections_lazy_list"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(items, key = { it.userId }) { person ->
                            UserConnectionRowCard(
                                item = person,
                                currentUserId = currentUserId,
                                testTag = "connection_user_row_${person.userId}",
                                onClick = {
                                    onDismiss()
                                    onOpenUserProfile(person.userId)
                                }
                            )
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("user_connections_done_button")
                ) {
                    Text("Close")
                }
            }
        }
    }
}
