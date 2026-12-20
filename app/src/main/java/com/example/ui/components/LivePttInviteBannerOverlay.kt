package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Voicemail
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PttInvite
import com.example.data.PttRateLimitUiState
import com.example.security.PttRateLimitManager
import kotlinx.coroutines.delay

/**
 * High-visibility incoming Live PTT Invite approval banner/card used both in-app and on the
 * Lockscreen overlay. Presents three clear, accessible (>= 48.dp) actions:
 * - Accept
 * - Reject
 * - Leave Voice Note
 */
@Composable
fun LivePttIncomingInviteCard(
    invite: PttInvite,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    onLeaveVoiceNote: () -> Unit,
    modifier: Modifier = Modifier,
    isBusy: Boolean = false
) {
    var nowMs by remember(invite.id) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(invite.id) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1_000L)
        }
    }
    val remainingSec = invite.remainingSeconds(nowMs)
    val pulseTransition = rememberInfiniteTransition(label = "live_ptt_invite_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_ptt_incoming_invite_card"),
        shape = RoundedCornerShape(22.dp),
        color = cs.surfaceContainerHigh,
        tonalElevation = 8.dp,
        shadowElevation = 10.dp,
        border = BorderStroke(1.5.dp, cs.primary.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(cs.primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = stringResource(R.string.ptt_invite_badge_live),
                        tint = cs.primary,
                        modifier = Modifier
                            .size(24.dp)
                            .alpha(pulseAlpha)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (invite.isGroup) {
                                stringResource(R.string.ptt_invite_group_title)
                            } else {
                                stringResource(R.string.ptt_invite_dm_title)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = cs.primary
                        )
                        if (remainingSec > 0) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = cs.primaryContainer
                            ) {
                                Text(
                                    text = "${remainingSec}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = if (invite.isGroup && invite.dmTitle.isNotBlank()) {
                            stringResource(R.string.ptt_invite_group_subtitle, invite.senderName, invite.dmTitle)
                        } else {
                            stringResource(R.string.ptt_invite_dm_subtitle, invite.senderName.ifBlank { "Friend" })
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Primary Accept / Reject row (48.dp+ touch targets)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onAccept,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("ptt_invite_accept_button"),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF10B981),
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_accept_live_ptt),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onReject,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("ptt_invite_reject_button"),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    border = BorderStroke(1.2.dp, cs.error.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = cs.error
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CallEnd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_reject_live_ptt),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            // Third clear action: Leave Voice Note (48.dp+ touch target)
            FilledTonalButton(
                onClick = onLeaveVoiceNote,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("ptt_invite_leave_voice_note_button"),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Voicemail,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_leave_voice_note_live_ptt),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Compact outgoing banner shown to the sender while waiting for recipient(s) without Always PTT
 * to accept, reject, or leave a voice note.
 */
@Composable
fun LivePttPendingOutgoingBanner(
    invite: PttInvite,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var nowMs by remember(invite.id) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(invite.id) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1_000L)
        }
    }
    val remainingSec = invite.remainingSeconds(nowMs)
    val cs = MaterialTheme.colorScheme

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_ptt_pending_outgoing_banner"),
        shape = RoundedCornerShape(16.dp),
        color = cs.secondaryContainer,
        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = stringResource(R.string.ptt_invite_waiting_label),
                tint = cs.onSecondaryContainer,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (invite.isGroup) {
                        stringResource(R.string.ptt_invite_outgoing_group_waiting, invite.targetUserIds.size)
                    } else {
                        stringResource(R.string.ptt_invite_outgoing_dm_waiting, invite.dmTitle.ifBlank { "recipient" })
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.ptt_invite_expires_in_seconds, remainingSec),
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSecondaryContainer.copy(alpha = 0.8f)
                )
            }
            IconButton(
                onClick = onCancel,
                modifier = Modifier.testTag("ptt_invite_cancel_outgoing_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.ptt_invite_cancel_desc),
                    tint = cs.onSecondaryContainer
                )
            }
        }
    }
}

/**
 * Live countdown banner shown whenever the current user is in an anti-spam Live PTT cooldown
 * or 24-hour Live PTT suspension.
 */
@Composable
fun LivePttRateLimitBanner(
    rateLimitState: PttRateLimitUiState,
    modifier: Modifier = Modifier
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val activeUntil = rateLimitState.activeBlockUntilMillis(nowMs)
    LaunchedEffect(activeUntil) {
        while (rateLimitState.activeBlockUntilMillis(System.currentTimeMillis()) > System.currentTimeMillis()) {
            nowMs = System.currentTimeMillis()
            delay(1_000L)
        }
        nowMs = System.currentTimeMillis()
    }

    val remSec = rateLimitState.remainingSeconds(nowMs)
    if (remSec <= 0L) return

    val isSuspended = rateLimitState.isSuspended(nowMs)
    val cs = MaterialTheme.colorScheme
    val containerColor = if (isSuspended) cs.errorContainer else cs.tertiaryContainer
    val contentColor = if (isSuspended) cs.onErrorContainer else cs.onTertiaryContainer
    val formattedRemaining = PttRateLimitManager.formatDurationShort(remSec)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_ptt_rate_limit_banner"),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = stringResource(R.string.ptt_rate_limit_icon_desc),
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isSuspended) {
                        stringResource(R.string.ptt_rate_limit_suspended_title, formattedRemaining)
                    } else {
                        stringResource(R.string.ptt_rate_limit_cooldown_title, formattedRemaining)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (isSuspended) {
                        stringResource(R.string.ptt_rate_limit_suspended_subtitle)
                    } else {
                        stringResource(R.string.ptt_rate_limit_cooldown_subtitle, rateLimitState.violationCount.coerceAtLeast(1))
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
