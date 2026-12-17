package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.VoxTheme
import com.example.util.normalizeInviteUsername

/**
 * Compact capsule "+ Invite" chip placed right beside the "+ New Chat" capsule button
 * in the Chats tab top action row. Matches height, corner radius, icon scale, and typography.
 */
@Composable
fun ChatsTopInviteChip(
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    val accent = MaterialTheme.colorScheme.primary
    val chipBackground = accent.copy(alpha = if (vox.isDark) 0.20f else 0.10f)
        .compositeOver(vox.cardSurface)
    val chipBorder = accent.copy(alpha = if (vox.isDark) 0.45f else 0.30f)

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(chipBackground, RoundedCornerShape(999.dp))
            .clickable(onClickLabel = stringResource(R.string.invite_top_chip_content_desc), onClick = onClick)
            .testTag("chats_top_invite_button"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = androidx.compose.ui.graphics.Color.Transparent,
            border = BorderStroke(1.dp, chipBorder)
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = if (compact) 10.dp else 13.dp,
                    vertical = 8.dp
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.invite_top_chip_content_desc),
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.invite_action_share),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    ),
                    color = accent,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * Action row placed at the top of the "+ New Chat" modal above the friends/users list.
 */
@Composable
fun NewChatInviteShareRow(
    username: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    val accent = MaterialTheme.colorScheme.primary
    val cleanUsername = normalizeInviteUsername(username)
    val subtitle = if (cleanUsername != null) {
        stringResource(R.string.invite_new_chat_row_subtitle_handle, cleanUsername)
    } else {
        stringResource(R.string.invite_new_chat_row_subtitle_fallback)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = if (vox.isDark) 0.14f else 0.07f)
            .compositeOver(vox.cardSurface),
        border = BorderStroke(1.dp, accent.copy(alpha = if (vox.isDark) 0.34f else 0.24f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("new_chat_invite_share_row")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (vox.isDark) 0.24f else 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PersonAdd,
                    contentDescription = stringResource(R.string.invite_new_chat_row_title),
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.invite_new_chat_row_title),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.Share,
                contentDescription = stringResource(R.string.invite_action_share),
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Empty / low-chat-count Invite Card shown in the Chats tab when the user has 0 or 1 active chat
 * threads and chats have finished loading.
 */
@Composable
fun ChatsPartnerInviteCard(
    onInviteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    val accent = MaterialTheme.colorScheme.primary
    val gradientWash = Brush.linearGradient(
        colors = listOf(
            accent.copy(alpha = if (vox.isDark) 0.16f else 0.08f).compositeOver(vox.cardSurface),
            vox.cardSurface
        )
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = vox.cardSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = if (vox.isDark) 0.34f else 0.22f)),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .testTag("chats_partner_invite_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradientWash)
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(vox.primaryButtonBrush),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = stringResource(R.string.invite_partner_card_headline),
                        tint = vox.primaryButtonContent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = stringResource(R.string.invite_partner_card_headline),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.invite_partner_card_body),
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(vox.primaryButtonBrush, RoundedCornerShape(999.dp))
                    .clickable(
                        onClickLabel = stringResource(R.string.invite_partner_card_cta),
                        onClick = onInviteClick
                    )
                    .testTag("chats_partner_invite_cta_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = vox.primaryButtonContent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.invite_partner_card_cta),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        ),
                        color = vox.primaryButtonContent,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
