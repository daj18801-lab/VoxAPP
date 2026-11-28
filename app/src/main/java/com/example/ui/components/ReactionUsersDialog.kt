package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DirectoryEntry
import com.example.data.RoomParticipant
import com.example.data.StaffTier
import com.example.data.UserProfile

data class ReactionReactorItem(
    val userId: String,
    val displayName: String,
    val avatarColorHex: String = "#0088FF",
    val photoBase64: String = "",
    val staffTier: StaffTier = StaffTier.USER
)

fun resolveReactionReactors(
    userIds: List<String>,
    currentUserId: String,
    myProfile: UserProfile? = null,
    myStaffTier: StaffTier = StaffTier.USER,
    directoryByUid: Map<String, DirectoryEntry> = emptyMap(),
    participantsByUid: Map<String, RoomParticipant> = emptyMap(),
    fallbackNamesByUid: Map<String, String> = emptyMap()
): List<ReactionReactorItem> {
    return userIds.distinct().map { uid ->
        val dir = directoryByUid[uid]
        val participant = participantsByUid[uid]
        val isSelf = uid == currentUserId && myProfile != null
        val displayName = when {
            dir != null && dir.effectiveDisplayName().isNotBlank() -> dir.effectiveDisplayName()
            participant != null && participant.displayName.isNotBlank() -> participant.displayName
            isSelf -> myProfile!!.effectiveDisplayName().ifBlank { "You" }
            !fallbackNamesByUid[uid].isNullOrBlank() -> fallbackNamesByUid[uid]!!
            else -> "VOX Member"
        }
        val colorHex = when {
            dir != null && dir.avatarColorHex.isNotBlank() -> dir.avatarColorHex
            participant != null && participant.avatarColorHex.isNotBlank() -> participant.avatarColorHex
            isSelf -> myProfile!!.avatarColorHex
            else -> "#0088FF"
        }
        val photoBase64 = when {
            dir != null && dir.photoBase64.isNotBlank() -> dir.photoBase64
            isSelf -> myProfile!!.photoBase64
            else -> ""
        }
        val tier = when {
            dir != null -> dir.tierEnum()
            participant != null -> participant.staffTierEnum()
            isSelf -> myProfile!!.displayedStaffTier(myStaffTier)
            else -> StaffTier.USER
        }
        ReactionReactorItem(
            userId = uid,
            displayName = displayName,
            avatarColorHex = colorHex,
            photoBase64 = photoBase64,
            staffTier = tier
        )
    }
}

@Composable
fun ReactionUsersDialog(
    emoji: String,
    reactors: List<ReactionReactorItem>,
    currentUserId: String,
    onDismiss: () -> Unit,
    onOpenUserProfile: ((String) -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("reaction_users_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = emoji,
                    fontSize = 24.sp
                )
                Column {
                    Text(
                        text = "Reacted with $emoji",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${reactors.size} ${if (reactors.size == 1) "user" else "users"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            if (reactors.isEmpty()) {
                Text(
                    text = "No reactions yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .testTag("reaction_users_list"),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(reactors, key = { it.userId }) { reactor ->
                        val isSelf = reactor.userId == currentUserId
                        val canOpen = onOpenUserProfile != null && !isSelf && reactor.userId.isNotBlank()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .then(
                                    if (canOpen) {
                                        Modifier.clickable {
                                            onDismiss()
                                            onOpenUserProfile?.invoke(reactor.userId)
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(horizontal = 6.dp, vertical = 8.dp)
                                .testTag("reaction_user_row_${reactor.userId}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SpeakingAvatarCircle(
                                displayName = reactor.displayName,
                                colorHex = reactor.avatarColorHex,
                                speakingLevel = 0f,
                                micActive = false,
                                size = 36.dp,
                                photoBase64 = reactor.photoBase64,
                                userId = reactor.userId
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (isSelf) "${reactor.displayName} (You)" else reactor.displayName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = usernameColor(reactor.staffTier, userId = reactor.userId),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    StaffTierBadge(tier = reactor.staffTier)
                                }
                                if (canOpen) {
                                    Text(
                                        text = "Tap to view profile",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("reaction_users_dialog_close")
            ) {
                Text("Close")
            }
        }
    )
}
