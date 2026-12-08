package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.HeadsetMic
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DirectMessage
import com.example.data.DirectThread
import com.example.data.UserCurrentSessionsSnapshot
import com.example.data.UserProfile
import com.example.media.AudioOutputRoute
import com.example.media.AudioOutputRouteManager
import com.example.media.LivePttSessionManager
import com.example.media.VoiceNotePlayer
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoiceCyan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun UserCurrentSessionsDialog(
    targetUser: UserProfile,
    canListenInPtt: Boolean,
    activeOwnerMonitorThreadId: String?,
    onLoadSessions: suspend (String) -> Result<UserCurrentSessionsSnapshot>,
    onListenInPtt: (threadId: String, title: String) -> Unit,
    onStopListenIn: () -> Unit,
    onDismiss: () -> Unit
) {
    var refreshKey by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var snapshot by remember { mutableStateOf<UserCurrentSessionsSnapshot?>(null) }

    LaunchedEffect(targetUser.userId, refreshKey) {
        isLoading = true
        errorMessage = null
        onLoadSessions(targetUser.userId)
            .onSuccess { snapshot = it }
            .onFailure { err -> errorMessage = err.message ?: "Unable to load active sessions." }
        isLoading = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${targetUser.effectiveDisplayName()}'s Sessions",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (canListenInPtt) {
                            "PTT, Voice & Video · Admin Invisible Listen-In"
                        } else {
                            "Live PTT, Voice Call & Video Call status"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { refreshKey++ },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("user_sessions_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh active sessions",
                        tint = VoiceCyan
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
                    .testTag("user_current_sessions_dialog"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp), color = VoiceCyan)
                        }
                    }
                    errorMessage != null -> {
                        Text(
                            text = errorMessage ?: "Failed to inspect sessions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = LiveCoral
                        )
                    }
                    else -> {
                        val snap = snapshot
                        val ptt = snap?.pttSessions.orEmpty()
                        val voice = snap?.voiceCallSessions.orEmpty()
                        val video = snap?.videoCallSessions.orEmpty()

                        SessionCategoryBlock(
                            title = "PTT Sessions (${ptt.size})",
                            icon = Icons.Rounded.GraphicEq,
                            accent = SafetyEmerald,
                            emptyText = "No active Push-to-Talk sessions."
                        ) {
                            ptt.forEach { session ->
                                val isMonitoringThis = activeOwnerMonitorThreadId == session.threadId
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isMonitoringThis) SafetyEmerald else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = session.title,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            SessionMiniChip(
                                                label = if (session.isGroup) "Group · ${session.participantCount}" else "1-on-1",
                                                tint = SafetyEmerald
                                            )
                                        }
                                        if (session.activePttMemberNames.isNotEmpty()) {
                                            Text(
                                                text = "Connected PTT: ${session.activePttMemberNames.joinToString(", ")}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (canListenInPtt) {
                                            FilledTonalButton(
                                                onClick = {
                                                    if (isMonitoringThis) {
                                                        onStopListenIn()
                                                    } else {
                                                        onListenInPtt(session.threadId, session.title)
                                                    }
                                                },
                                                colors = ButtonDefaults.filledTonalButtonColors(
                                                    containerColor = if (isMonitoringThis) {
                                                        LiveCoral.copy(alpha = 0.16f)
                                                    } else {
                                                        SafetyEmerald.copy(alpha = 0.16f)
                                                    },
                                                    contentColor = if (isMonitoringThis) LiveCoral else SafetyEmerald
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("owner_listen_in_ptt_${session.threadId}")
                                            ) {
                                                Icon(
                                                    imageVector = if (isMonitoringThis) Icons.Rounded.Stop else Icons.Rounded.Hearing,
                                                    contentDescription = if (isMonitoringThis) {
                                                        "Stop invisible PTT listen-in"
                                                    } else {
                                                        "Listen in invisibly on PTT"
                                                    },
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = if (isMonitoringThis) {
                                                        "Listening Invisibly · Tap to Stop"
                                                    } else {
                                                        "Listen In (Invisible)"
                                                    },
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        SessionCategoryBlock(
                            title = "Voice Call Sessions (${voice.size})",
                            icon = Icons.Rounded.Call,
                            accent = VoiceCyan,
                            emptyText = "No active Voice Call sessions."
                        ) {
                            voice.forEach { session ->
                                SimpleSessionItemCard(
                                    title = session.title,
                                    subtitle = session.stateLabel,
                                    badge = if (session.sourceType == "ROOM") "Room" else if (session.isGroup) "Group" else "1-on-1",
                                    accent = VoiceCyan
                                )
                            }
                        }

                        SessionCategoryBlock(
                            title = "Video Call Sessions (${video.size})",
                            icon = Icons.Rounded.Videocam,
                            accent = ModAmber,
                            emptyText = "No active Video Call sessions."
                        ) {
                            video.forEach { session ->
                                SimpleSessionItemCard(
                                    title = session.title,
                                    subtitle = session.stateLabel,
                                    badge = if (session.sourceType == "ROOM") "Room" else if (session.isGroup) "Group" else "1-on-1",
                                    accent = ModAmber
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("user_sessions_close_button")
            ) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun SessionCategoryBlock(
    title: String,
    icon: ImageVector,
    accent: Color,
    emptyText: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = accent
                )
            }
            if (title.endsWith("(0)")) {
                Text(
                    text = emptyText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                content()
            }
        }
    }
}

@Composable
private fun SimpleSessionItemCard(
    title: String,
    subtitle: String,
    badge: String,
    accent: Color
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            SessionMiniChip(label = badge, tint = accent)
        }
    }
}

@Composable
private fun SessionMiniChip(label: String, tint: Color) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = tint,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun OwnerInvisibleDmListDialog(
    targetUser: UserProfile,
    onLoadThreads: suspend (String) -> Result<List<DirectThread>>,
    onSelectThread: (DirectThread) -> Unit,
    onDismiss: () -> Unit
) {
    var refreshKey by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var threads by remember { mutableStateOf<List<DirectThread>>(emptyList()) }
    var search by remember { mutableStateOf("") }

    LaunchedEffect(targetUser.userId, refreshKey) {
        isLoading = true
        errorMessage = null
        onLoadThreads(targetUser.userId)
            .onSuccess { threads = it }
            .onFailure { err -> errorMessage = err.message ?: "Unable to load user DMs." }
        isLoading = false
    }

    val filteredThreads = remember(threads, search, targetUser.userId) {
        val q = search.trim()
        if (q.isBlank()) threads
        else threads.filter { t ->
            t.displayTitle(targetUser.userId).contains(q, ignoreCase = true) ||
                t.memberNamesSummary().contains(q, ignoreCase = true) ||
                t.lastMessageText.contains(q, ignoreCase = true)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .heightIn(max = 620.dp)
                .testTag("owner_invisible_dm_list_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${targetUser.effectiveDisplayName()}'s DMs",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SessionMiniChip(label = "Admin · Invisible", tint = VoiceCyan)
                            Text(
                                text = "Read-Only · No receipts",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = { refreshKey++ },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("owner_dm_list_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh DM list",
                            tint = VoiceCyan
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("owner_dm_list_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close DM list"
                        )
                    }
                }

                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    singleLine = true,
                    placeholder = { Text("Search DMs by user, group, or message...") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = "Search DMs")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("owner_dm_list_search")
                )

                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = VoiceCyan)
                        }
                    }
                    errorMessage != null -> {
                        Text(
                            text = errorMessage ?: "Failed to load DMs.",
                            style = MaterialTheme.typography.bodySmall,
                            color = LiveCoral
                        )
                    }
                    filteredThreads.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (threads.isEmpty()) "No direct message threads found." else "No matching DMs.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredThreads, key = { it.id }) { thread ->
                                val _liveNames = LocalLiveDisplayNamesByUserId.current
                                val title = thread.displayTitle(targetUser.userId)
                                    .ifBlank { if (thread.isGroup) "Group DM" else "Direct Message" }
                                val hasPtt = thread.isPttEnabledFor(targetUser.userId) ||
                                    thread.isPttListenOnlyEnabledFor(targetUser.userId)
                                val hasCall = thread.isVoiceCallActiveSignal() ||
                                    thread.voiceCallState == DirectThread.VOICE_CALL_RINGING
                                val hasVideo = thread.videoBroadcasterIds.isNotEmpty()
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onSelectThread(thread) }
                                        .testTag("owner_dm_thread_${thread.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (thread.isGroup) Icons.Rounded.Group else Icons.Rounded.VisibilityOff,
                                                contentDescription = if (thread.isGroup) "Group DM" else "1-on-1 DM",
                                                tint = VoiceCyan,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = title,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = formatTimestampShort(thread.updatedAt ?: thread.createdAt),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            SessionMiniChip(
                                                label = if (thread.isGroup) "Group (${thread.participantIds.size})" else "1-on-1",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            if (hasPtt) SessionMiniChip(label = "PTT Live", tint = SafetyEmerald)
                                            if (hasCall) SessionMiniChip(label = "Call", tint = VoiceCyan)
                                            if (hasVideo) SessionMiniChip(label = "Video", tint = ModAmber)
                                        }
                                        if (thread.lastMessageText.isNotBlank()) {
                                            Text(
                                                text = thread.lastMessageText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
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
    }
}

@Composable
fun OwnerInvisibleDmHistoryDialog(
    targetUser: UserProfile,
    thread: DirectThread,
    onLoadMessages: suspend (String) -> Result<List<DirectMessage>>,
    onBackToThreads: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val voicePlayer = remember { VoiceNotePlayer(context) }
    val playingMsgId by voicePlayer.playingMessageId.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        onDispose { voicePlayer.stop() }
    }

    var refreshKey by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var messages by remember { mutableStateOf<List<DirectMessage>>(emptyList()) }
    var search by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(thread.id, refreshKey) {
        isLoading = true
        errorMessage = null
        onLoadMessages(thread.id)
            .onSuccess { messages = it }
            .onFailure { err -> errorMessage = err.message ?: "Unable to load DM chat history." }
        isLoading = false
    }

    val filteredMessages = remember(messages, search) {
        val q = search.trim()
        if (q.isBlank()) messages
        else messages.filter { m ->
            m.text.contains(q, ignoreCase = true) ||
                m.senderName.contains(q, ignoreCase = true)
        }
    }

    LaunchedEffect(filteredMessages.size, isLoading) {
        if (!isLoading && filteredMessages.isNotEmpty()) {
            listState.scrollToItem(filteredMessages.lastIndex)
        }
    }

    val threadTitle = thread.displayTitle(targetUser.userId)
        .ifBlank { if (thread.isGroup) "Group DM" else "Direct Message" }

    Dialog(
        onDismissRequest = onBackToThreads,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp)
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .heightIn(max = 660.dp)
                .testTag("owner_invisible_dm_history_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBackToThreads,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("owner_dm_history_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to user DM list"
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = threadTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SessionMiniChip(label = "Invisible History", tint = SafetyEmerald)
                            Text(
                                text = "${messages.size} msgs",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = { refreshKey++ },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("owner_dm_history_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh chat history",
                            tint = VoiceCyan
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("owner_dm_history_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close DM chat history"
                        )
                    }
                }

                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    singleLine = true,
                    placeholder = { Text("Filter messages by text or sender...") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = "Filter messages")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("owner_dm_history_search")
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .padding(vertical = 36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = VoiceCyan)
                        }
                    }
                    errorMessage != null -> {
                        Text(
                            text = errorMessage ?: "Failed to load DM chat history.",
                            style = MaterialTheme.typography.bodySmall,
                            color = LiveCoral
                        )
                    }
                    filteredMessages.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (messages.isEmpty()) "No messages in this DM yet." else "No messages match your search.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    else -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false),
                            contentPadding = PaddingValues(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredMessages, key = { it.id }) { msg ->
                                val isTargetSender = msg.senderId == targetUser.userId
                                val fallbackSender = msg.senderName.ifBlank {
                                    thread.participantNamesById[msg.senderId]?.takeIf { it.isNotBlank() } ?: "Member"
                                }
                                val senderLabel = if (thread.voxOfficial || msg.senderId == DirectThread.VOX_OFFICIAL_SENDER_ID) {
                                    fallbackSender
                                } else {
                                    resolveLiveDisplayName(msg.senderId, fallbackSender)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = if (isTargetSender) Arrangement.End else Arrangement.Start
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isTargetSender) {
                                            VoiceCyan.copy(alpha = 0.14f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (isTargetSender) VoiceCyan.copy(alpha = 0.35f)
                                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                        ),
                                        modifier = Modifier.widthIn(max = 400.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = senderLabel,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = if (isTargetSender) VoiceCyan else MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = formatHistoryDateTime(msg.createdAt),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (msg.imageBase64.isNotBlank()) {
                                                OwnerDmImagePreview(msg.imageBase64)
                                            }
                                            if (msg.hasVoiceNote()) {
                                                val isPlayingThis = playingMsgId == msg.id
                                                OutlinedButton(
                                                    onClick = {
                                                        voicePlayer.togglePlay(
                                                            messageId = msg.id,
                                                            audioBase64 = msg.audioBase64,
                                                            scope = scope
                                                        )
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("owner_dm_voice_${msg.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = if (isPlayingThis) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                                        contentDescription = if (isPlayingThis) "Stop voice clip" else "Play voice clip",
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = if (isPlayingThis) "Stop (${msg.audioDurationSec}s)" else "Play Audio (${msg.audioDurationSec}s)",
                                                        style = MaterialTheme.typography.labelMedium
                                                    )
                                                }
                                            }
                                            if (msg.text.isNotBlank()) {
                                                Text(
                                                    text = msg.text,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface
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
        }
    }
}

@Composable
private fun OwnerDmImagePreview(imageBase64: String) {
    var bitmap by remember(imageBase64) { mutableStateOf<ImageBitmap?>(null) }
    var showZoomViewer by remember(imageBase64) { mutableStateOf(false) }
    LaunchedEffect(imageBase64) {
        bitmap = withContext(Dispatchers.Default) {
            runCatching {
                val clean = imageBase64.substringAfter("base64,", imageBase64)
                val bytes = Base64.decode(clean, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            }.getOrNull()
        }
    }
    val img = bitmap
    if (img != null) {
        Image(
            bitmap = img,
            contentDescription = "DM image attachment — tap to zoom",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 180.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { showZoomViewer = true }
                .testTag("admin_dm_image_preview")
        )
    } else {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(Icons.Rounded.Image, contentDescription = "Photo attachment", modifier = Modifier.size(16.dp))
            Text("Photo attachment", style = MaterialTheme.typography.labelSmall)
        }
    }
    if (showZoomViewer) {
        FullScreenPhotoDialog(
            photoBase64 = imageBase64,
            contentDescription = "DM image attachment",
            onDismiss = { showZoomViewer = false }
        )
    }
}

@Composable
fun OwnerInvisiblePttListenBar(
    monitorState: LivePttSessionManager.OwnerInvisiblePttMonitorState?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val route by AudioOutputRouteManager.currentRoute.collectAsStateWithLifecycle()

    AnimatedVisibility(
        visible = monitorState != null,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        val state = monitorState ?: return@AnimatedVisibility
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            border = BorderStroke(1.5.dp, SafetyEmerald.copy(alpha = 0.75f)),
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .testTag("owner_invisible_ptt_listen_bar")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = SafetyEmerald.copy(alpha = 0.18f),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.HeadsetMic,
                            contentDescription = "Invisible PTT Listen-In active",
                            tint = SafetyEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Invisible Listen-In · ${state.title}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = when {
                        state.isConnecting -> "Connecting silent monitor..."
                        state.isMuted -> "Monitor audio muted · Mic disabled"
                        !state.activeSpeakerName.isNullOrBlank() -> "${state.activeSpeakerName} talking · Mic disabled"
                        state.isConnected -> "Listening invisibly · Mic disabled"
                        else -> "Standby"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (!state.activeSpeakerName.isNullOrBlank() && !state.isMuted) {
                            SafetyEmerald
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { AudioOutputRouteManager.cycleRoute(context) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("owner_ptt_listen_speaker_button")
                ) {
                    Icon(
                        imageVector = when (route) {
                            AudioOutputRoute.BLUETOOTH -> Icons.Rounded.BluetoothAudio
                            AudioOutputRoute.SPEAKER -> Icons.AutoMirrored.Rounded.VolumeUp
                            AudioOutputRoute.EARPIECE -> Icons.Rounded.PhoneInTalk
                        },
                        contentDescription = "Switch listen-in audio output (${route.label})",
                        tint = VoiceCyan
                    )
                }
                IconButton(
                    onClick = { LivePttSessionManager.toggleOwnerInvisiblePttMonitorMute() },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("owner_ptt_listen_mute_button")
                ) {
                    Icon(
                        imageVector = if (state.isMuted) {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        } else {
                            Icons.Rounded.Hearing
                        },
                        contentDescription = if (state.isMuted) "Unmute listen-in" else "Mute listen-in",
                        tint = if (state.isMuted) ModAmber else SafetyEmerald
                    )
                }
                IconButton(
                    onClick = { LivePttSessionManager.stopOwnerInvisiblePttListenIn() },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("owner_ptt_listen_stop_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = "Stop invisible PTT listen-in",
                        tint = LiveCoral
                    )
                }
            }
        }
    }
}
