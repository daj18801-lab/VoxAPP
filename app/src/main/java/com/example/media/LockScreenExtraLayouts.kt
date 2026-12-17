package com.example.media

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.StaffTier
import com.example.notifications.FriendCustomizationPrefs
import com.example.ui.components.LocalBadgeOnDarkSurface
import com.example.ui.components.LocalLiveDisplayNamesByUserId
import com.example.ui.components.StaffTierBadge
import com.example.ui.components.usernameColor
import com.example.ui.theme.VoxTheme

/**
 * 1. Command Console — Clean studio header, 2-button horizontal utility strip,
 *    and a wide, comfortable thumb transmit bar.
 */
@Composable
internal fun CommandConsoleLockScreenStage(
    context: Context,
    state: LockScreenStageUiState,
    actions: LockScreenStageActions,
    recentDmSection: @Composable () -> Unit
) {
    val palette = LocalLockScreenPalette.current
    val vox = VoxTheme.colors
    val isActiveAction = state.isRecordingVoiceNote || if (state.voiceReplyModeActive) state.isDictating else state.isTransmitting
    val panelBg = palette.cardSurface
    val panelBorder = palette.cardBorder

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("lock_screen_layout_command_console"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LockScreenProHeaderBar(
            state = state,
            actions = actions,
            modeTag = "Console",
            glassStyle = false
        )

        Spacer(Modifier.height(8.dp))
        recentDmSection()
        Spacer(Modifier.height(8.dp))

        // 2-Tile Quick Strip (Quiet/Audio · Beep)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ConsoleQuickTile(
                icon = if (state.isPttSilentMode) Icons.AutoMirrored.Filled.VolumeOff else Icons.Filled.Hearing,
                label = if (state.isPttSilentMode) "Quiet On" else "Audio On",
                active = state.isPttSilentMode,
                accent = Color(0xFFF59E0B),
                cardBg = panelBg,
                cardBorder = panelBorder,
                enabled = !state.isControlsLocked,
                onClick = { LivePttSessionManager.setPttSilentMode(context, !state.isPttSilentMode) },
                modifier = Modifier.weight(1f)
            )
            ConsoleQuickTile(
                icon = Icons.Filled.NotificationsActive,
                label = if (state.beepCooldownSec > 0) "${state.beepCooldownSec}s" else "Beep",
                active = state.beepCooldownSec > 0,
                accent = if (state.beepCooldownSec > 0) Color(0xFFEF4444) else Color(0xFF10B981),
                cardBg = panelBg,
                cardBorder = panelBorder,
                enabled = !state.isControlsLocked,
                onClick = actions.onSendBeep,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(8.dp))

        // Channel Readout + Wide Thumb Transmit Console
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = panelBg,
            border = BorderStroke(1.dp, if (isActiveAction) state.liveColor.copy(alpha = 0.65f) else panelBorder),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                ExtraLayoutTargetReadoutRow(state = state)

                // Wide Studio Thumb Transmit Bar
                LockScreenPttTouchTarget(
                    context = context,
                    state = state,
                    actions = actions,
                    shape = RoundedCornerShape(18.dp),
                    backgroundBrush = if (isActiveAction) {
                        Brush.horizontalGradient(listOf(state.liveColor, vox.signatureGradientEnd))
                    } else {
                        vox.signatureBrush
                    },
                    borderBrush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isActiveAction) 0.90f else 0.55f),
                            vox.signatureGradientEnd.copy(alpha = 0.85f)
                        )
                    ),
                    borderWidth = if (isActiveAction) 2.dp else 1.25.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(min = 84.dp, max = 144.dp)
                        .scale(if (isActiveAction) state.pulseScale.coerceIn(0.985f, 1.025f) else 1f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.22f))
                                .border(1.25.dp, Color.White.copy(alpha = 0.55f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isActiveAction) Icons.Filled.GraphicEq else Icons.Filled.Mic,
                                contentDescription = "Hold to talk",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    state.voiceReplyModeActive && state.isDictating -> "Listening…"
                                    state.isTransmitting -> "Talking · ${state.elapsedSec}s"
                                    state.isRecordingVoiceNote -> {
                                        val m = state.voiceNoteElapsedSec / 60
                                        val s = state.voiceNoteElapsedSec % 60
                                        "Recording · $m:${s.toString().padStart(2, '0')}"
                                    }
                                    state.isSendingVoiceNote -> "Sending Voice Note…"
                                    state.voiceReplyModeActive -> "Hold to Reply by Voice"
                                    state.hasLivePttConnection -> "Hold to Talk"
                                    else -> "Hold to Talk · Voice Note"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = state.statusText,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.86f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        LockScreenAudioRouteBar(
            state = state,
            actions = actions,
            glassStyle = false
        )
        Spacer(Modifier.height(6.dp))
        LockScreenActionDock(
            context = context,
            state = state,
            actions = actions,
            glassStyle = false
        )
        Spacer(Modifier.height(6.dp))
        LockScreenControlsDrawer(
            context = context,
            state = state,
            actions = actions,
            glassStyle = false
        )
    }
}

/**
 * 2. Minimal Drive — Distraction-free high-contrast deck with an oversized transmit pad
 *    for effortless eyes-free one-thumb operation.
 */
@Composable
internal fun MinimalDriveLockScreenStage(
    context: Context,
    state: LockScreenStageUiState,
    actions: LockScreenStageActions,
    recentDmSection: @Composable () -> Unit
) {
    val vox = VoxTheme.colors
    val isActiveAction = state.isRecordingVoiceNote || if (state.voiceReplyModeActive) state.isDictating else state.isTransmitting

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("lock_screen_layout_minimal_drive"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LockScreenProHeaderBar(
            state = state,
            actions = actions,
            modeTag = "Drive",
            glassStyle = true
        )

        Spacer(Modifier.height(8.dp))
        recentDmSection()
        Spacer(Modifier.height(10.dp))

        // Oversized High-Contrast Transmit Pad
        LockScreenPttTouchTarget(
            context = context,
            state = state,
            actions = actions,
            shape = RoundedCornerShape(28.dp),
            backgroundBrush = if (isActiveAction) {
                Brush.verticalGradient(listOf(state.liveColor, vox.signatureGradientEnd))
            } else {
                vox.signatureBrush
            },
            borderBrush = Brush.verticalGradient(
                colors = listOf(
                    if (isActiveAction) Color.White else Color.White.copy(alpha = 0.72f),
                    vox.signatureGradientEnd.copy(alpha = 0.65f)
                )
            ),
            borderWidth = if (isActiveAction) 2.5.dp else 1.5.dp,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .scale(if (isActiveAction) state.pulseScale.coerceIn(0.985f, 1.02f) else 1f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(
                            if (isActiveAction) Color.White.copy(alpha = 0.22f)
                            else state.activeCoreColor.copy(alpha = 0.28f)
                        )
                        .border(1.5.dp, Color.White.copy(alpha = 0.60f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isActiveAction) Icons.Filled.GraphicEq else Icons.Filled.TouchApp,
                        contentDescription = "Oversized hold-to-talk pad",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Spacer(Modifier.height(14.dp))
                val liveNamesMap = LocalLiveDisplayNamesByUserId.current
                val friendNicknames by FriendCustomizationPrefs.nicknames.collectAsStateWithLifecycle()
                val driveHeaderTier = state.activeHeaderDm?.peerTierEnum() ?: StaffTier.USER
                val driveHeaderUid = resolveLockScreenDmTargetUserId(state.activeHeaderDm, state.currentUserId)
                val driveHeaderIsGroup = (state.activeHeaderDm?.isGroupConversation() == true) ||
                    (!state.voiceReplyModeActive && state.isActiveThreadGroup)
                val driveHeaderSpecial = isSpecialLockScreenDm(state.activeHeaderDm, treatGroupAsSpecial = true) ||
                    driveHeaderIsGroup
                CompositionLocalProvider(LocalBadgeOnDarkSurface provides true) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                    ) {
                        if (driveHeaderIsGroup) {
                            Icon(
                                imageVector = Icons.Filled.Groups,
                                contentDescription = "Group DM",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = state.activeHeaderDm?.let {
                                resolveLockScreenDmTitle(
                                    dm = it,
                                    currentUserId = state.currentUserId,
                                    liveNamesMap = liveNamesMap,
                                    friendNicknames = friendNicknames,
                                    fallbackLabel = state.effectivePeerName.ifBlank {
                                        state.connectPttCandidate?.second?.takeIf { s -> s.isNotBlank() }
                                            ?: if (driveHeaderIsGroup) "Group DM" else "Private Chat"
                                    }
                                )
                            } ?: state.effectivePeerName.ifBlank {
                                state.connectPttCandidate?.second?.takeIf { it.isNotBlank() } ?: "Private Chat"
                            },
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = resolveLockScreenUsernameColor(
                                tier = driveHeaderTier,
                                userId = driveHeaderUid,
                                isSpecialThread = driveHeaderSpecial,
                                defaultColor = Color.White
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (driveHeaderIsGroup) {
                            LockScreenGroupBadge(onDarkSurface = true)
                        } else {
                            LockScreenUserBadges(
                                tier = driveHeaderTier,
                                userId = driveHeaderUid,
                                isSpecialThread = driveHeaderSpecial
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = when {
                            state.isTransmitting -> "Talking · ${state.elapsedSec}s / ${state.maxSec}s"
                            state.isRecordingVoiceNote -> {
                                val m = state.voiceNoteElapsedSec / 60
                                val s = state.voiceNoteElapsedSec % 60
                                "Recording voice note · $m:${s.toString().padStart(2, '0')} (release to send)"
                            }
                            state.isSendingVoiceNote -> "Sending voice note…"
                            !state.remoteSpeakingName.isNullOrBlank() -> "🎙️ ${state.remoteSpeakingName} is talking…"
                            state.voiceReplyModeActive && state.isDictating -> "Listening… release to send"
                            state.hasLivePttConnection -> "Press & hold anywhere to talk"
                            else -> "Press & hold anywhere for voice note"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (isActiveAction) Color.White else Color(0xFFBAE6FD),
                        maxLines = 2,
                        textAlign = TextAlign.Center
                    )
                    if (!state.remoteSpeakingName.isNullOrBlank() && !state.isTransmitting) {
                        CompositionLocalProvider(LocalBadgeOnDarkSurface provides true) {
                            LockScreenUserBadges(
                                tier = state.remoteSpeakingTier,
                                userId = state.remoteSpeakingUserId,
                                isSpecialThread = false
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        LockScreenAudioRouteBar(
            state = state,
            actions = actions,
            glassStyle = true
        )
        Spacer(Modifier.height(6.dp))
        LockScreenActionDock(
            context = context,
            state = state,
            actions = actions,
            glassStyle = true
        )
        Spacer(Modifier.height(6.dp))
        LockScreenControlsDrawer(
            context = context,
            state = state,
            actions = actions,
            glassStyle = true
        )
    }
}

/**
 * 3. Broadcast Pro (TACTICAL_SPLIT) — Asymmetric dual-pane studio deck with stacked
 *    quick toggles on the left and a tall ergonomic thumb paddle on the right.
 */
@Composable
internal fun BroadcastProLockScreenStage(
    context: Context,
    state: LockScreenStageUiState,
    actions: LockScreenStageActions,
    recentDmSection: @Composable () -> Unit
) {
    val palette = LocalLockScreenPalette.current
    val vox = VoxTheme.colors
    val isActiveAction = state.isRecordingVoiceNote || if (state.voiceReplyModeActive) state.isDictating else state.isTransmitting
    val studioBg = palette.cardSurface
    val studioBorder = palette.cardBorder

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("lock_screen_layout_tactical_split"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LockScreenProHeaderBar(
            state = state,
            actions = actions,
            modeTag = "Pro",
            glassStyle = false
        )

        Spacer(Modifier.height(8.dp))
        recentDmSection()
        Spacer(Modifier.height(8.dp))

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val isShortDeck = maxHeight < 270.dp
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Left Pane: Stacked Quick Toggles
                Column(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(if (isShortDeck) 5.dp else 7.dp)
                ) {
                    ConsoleQuickTile(
                        icon = if (state.isPttSilentMode) Icons.AutoMirrored.Filled.VolumeOff else Icons.Filled.Hearing,
                        label = if (state.isPttSilentMode) "Quiet On" else "Audio On",
                        active = state.isPttSilentMode,
                        accent = Color(0xFFF59E0B),
                        cardBg = studioBg,
                        cardBorder = studioBorder,
                        compactHeight = isShortDeck,
                        enabled = !state.isControlsLocked,
                        onClick = { LivePttSessionManager.setPttSilentMode(context, !state.isPttSilentMode) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .testTag("lock_screen_tactical_quick_audio")
                    )
                    ConsoleQuickTile(
                        icon = Icons.Filled.NotificationsActive,
                        label = if (state.beepCooldownSec > 0) "Wait ${state.beepCooldownSec}s" else "Alert Beep",
                        active = state.beepCooldownSec > 0,
                        accent = Color(0xFF10B981),
                        cardBg = studioBg,
                        cardBorder = studioBorder,
                        compactHeight = isShortDeck,
                        enabled = !state.isControlsLocked,
                        onClick = actions.onSendBeep,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .testTag("lock_screen_tactical_quick_beep")
                    )
                }

                // Right Pane: Tall Ergonomic Vertical Thumb Transmit Paddle
                LockScreenPttTouchTarget(
                    context = context,
                    state = state,
                    actions = actions,
                    shape = RoundedCornerShape(22.dp),
                    backgroundBrush = if (isActiveAction) {
                        Brush.verticalGradient(listOf(state.liveColor, vox.signatureGradientEnd))
                    } else {
                        vox.signatureBrush
                    },
                    borderBrush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isActiveAction) 0.90f else 0.58f),
                            vox.signatureGradientEnd.copy(alpha = 0.72f)
                        )
                    ),
                    borderWidth = if (isActiveAction) 2.5.dp else 1.5.dp,
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight()
                        .scale(if (isActiveAction) state.pulseScale.coerceIn(0.985f, 1.02f) else 1f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.22f))
                                .border(1.5.dp, Color.White.copy(alpha = 0.65f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isActiveAction) Icons.Filled.GraphicEq else Icons.Filled.Mic,
                                contentDescription = "Vertical thumb transmit paddle",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        val liveNamesMap = LocalLiveDisplayNamesByUserId.current
                        val friendNicknames by FriendCustomizationPrefs.nicknames.collectAsStateWithLifecycle()
                        val proHeaderTier = state.activeHeaderDm?.peerTierEnum() ?: StaffTier.USER
                        val proHeaderUid = resolveLockScreenDmTargetUserId(state.activeHeaderDm, state.currentUserId)
                        val proHeaderIsGroup = (state.activeHeaderDm?.isGroupConversation() == true) ||
                            (!state.voiceReplyModeActive && state.isActiveThreadGroup)
                        val proHeaderSpecial = isSpecialLockScreenDm(state.activeHeaderDm, treatGroupAsSpecial = true) ||
                            proHeaderIsGroup
                        val proTargetLabel = if (state.voiceReplyModeActive && state.recentDm != null) {
                            resolveLockScreenDmTitle(
                                dm = state.recentDm,
                                currentUserId = state.currentUserId,
                                liveNamesMap = liveNamesMap,
                                friendNicknames = friendNicknames,
                                fallbackLabel = if (state.recentDm.isGroupConversation()) "Group DM" else "Private Chat"
                            )
                        } else if (!state.hasLivePttConnection) {
                            state.connectPttCandidate?.second?.takeIf { it.isNotBlank() } ?: "Private Chat"
                        } else {
                            state.activeHeaderDm?.let {
                                resolveLockScreenDmTitle(
                                    dm = it,
                                    currentUserId = state.currentUserId,
                                    liveNamesMap = liveNamesMap,
                                    friendNicknames = friendNicknames,
                                    fallbackLabel = state.effectivePeerName.ifBlank {
                                        if (proHeaderIsGroup) "Group DM" else "Private Chat"
                                    }
                                )
                            } ?: state.effectivePeerName.ifBlank { "Private Chat" }
                        }
                        CompositionLocalProvider(LocalBadgeOnDarkSurface provides true) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (proHeaderIsGroup) {
                                    Icon(
                                        imageVector = Icons.Filled.Groups,
                                        contentDescription = "Group DM",
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Text(
                                    text = proTargetLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = resolveLockScreenUsernameColor(
                                        tier = proHeaderTier,
                                        userId = proHeaderUid,
                                        isSpecialThread = proHeaderSpecial,
                                        defaultColor = Color.White
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (proHeaderIsGroup) {
                                    LockScreenGroupBadge(onDarkSurface = true)
                                } else {
                                    LockScreenUserBadges(
                                        tier = proHeaderTier,
                                        userId = proHeaderUid,
                                        isSpecialThread = proHeaderSpecial
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = pttButtonLabel(state),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        when {
                            state.isTransmitting -> {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${state.elapsedSec}s / ${state.maxSec}s",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                            state.isRecordingVoiceNote -> {
                                val m = state.voiceNoteElapsedSec / 60
                                val s = state.voiceNoteElapsedSec % 60
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "$m:${s.toString().padStart(2, '0')} · Release to send",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                            !state.hasLivePttConnection && !state.isSendingVoiceNote -> {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Voice note",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                    color = Color.White.copy(alpha = 0.82f)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        LockScreenAudioRouteBar(
            state = state,
            actions = actions,
            glassStyle = false
        )
        Spacer(Modifier.height(6.dp))
        LockScreenActionDock(
            context = context,
            state = state,
            actions = actions,
            glassStyle = false
        )
        Spacer(Modifier.height(6.dp))
        LockScreenControlsDrawer(
            context = context,
            state = state,
            actions = actions,
            glassStyle = false
        )
    }
}

@Composable
private fun ExtraLayoutTargetReadoutRow(state: LockScreenStageUiState) {
    val palette = LocalLockScreenPalette.current
    val liveNamesMap = LocalLiveDisplayNamesByUserId.current
    val friendNicknames by FriendCustomizationPrefs.nicknames.collectAsStateWithLifecycle()
    val activeHeaderTier = state.activeHeaderDm?.peerTierEnum() ?: StaffTier.USER
    val activeHeaderUid = resolveLockScreenDmTargetUserId(state.activeHeaderDm, state.currentUserId)
    val activeHeaderIsGroup = (state.activeHeaderDm?.isGroupConversation() == true) ||
        (!state.voiceReplyModeActive && state.isActiveThreadGroup)
    val activeHeaderSpecial = isSpecialLockScreenDm(state.activeHeaderDm, treatGroupAsSpecial = true) ||
        activeHeaderIsGroup
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (activeHeaderIsGroup) {
                    Icon(
                        imageVector = Icons.Filled.Groups,
                        contentDescription = "Group DM",
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = state.activeHeaderDm?.let {
                        resolveLockScreenDmTitle(
                            dm = it,
                            currentUserId = state.currentUserId,
                            liveNamesMap = liveNamesMap,
                            friendNicknames = friendNicknames,
                            fallbackLabel = state.effectivePeerName.ifBlank {
                                state.connectPttCandidate?.second?.takeIf { s -> s.isNotBlank() }
                                    ?: if (activeHeaderIsGroup) "Group DM" else "Private Chat"
                            }
                        )
                    } ?: state.effectivePeerName.ifBlank {
                        state.connectPttCandidate?.second?.takeIf { it.isNotBlank() } ?: "Private Chat"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = resolveLockScreenUsernameColor(
                        tier = activeHeaderTier,
                        userId = activeHeaderUid,
                        isSpecialThread = activeHeaderSpecial,
                        defaultColor = palette.primaryText
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (activeHeaderIsGroup) {
                    LockScreenGroupBadge()
                } else {
                    LockScreenUserBadges(
                        tier = activeHeaderTier,
                        userId = activeHeaderUid,
                        isSpecialThread = activeHeaderSpecial
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = if (!state.remoteSpeakingName.isNullOrBlank()) {
                        "🎙️ ${state.remoteSpeakingName} is talking…"
                    } else {
                        state.statusText
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (!state.remoteSpeakingName.isNullOrBlank()) palette.accent else palette.secondaryText,
                    fontWeight = if (!state.remoteSpeakingName.isNullOrBlank()) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (!state.remoteSpeakingName.isNullOrBlank()) {
                    LockScreenUserBadges(
                        tier = state.remoteSpeakingTier,
                        userId = state.remoteSpeakingUserId,
                        isSpecialThread = false
                    )
                }
            }
        }
    }
}

@Composable
private fun ConsoleQuickTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    cardBg: Color,
    cardBorder: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compactHeight: Boolean = false,
    enabled: Boolean = true
) {
    val palette = LocalLockScreenPalette.current
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = if (active) accent.copy(alpha = if (palette.isDarkCanvas) 0.22f else 0.14f) else cardBg,
        border = BorderStroke(1.dp, if (active) accent.copy(alpha = 0.72f) else cardBorder),
        shadowElevation = if (palette.isDarkCanvas) 0.dp else 2.dp,
        modifier = modifier
            .heightIn(min = if (compactHeight) 44.dp else 48.dp)
            .alpha(if (enabled) 1f else 0.35f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = if (compactHeight) 5.dp else 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compactHeight) 2.dp else 3.dp, Alignment.CenterVertically)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) accent else palette.secondaryText,
                modifier = Modifier.size(if (compactHeight) 14.dp else 16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compactHeight) 9.5.sp else 10.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                ),
                color = palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
