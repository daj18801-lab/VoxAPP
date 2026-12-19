package com.example.ui.screens.tester

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.auth.TesterTier
import com.example.data.ChatRoom
import com.example.data.ProfilePost
import com.example.data.RoomVisibility
import com.example.media.PttChirpSoundEngine
import com.example.ui.components.SpeakingAvatarCircle
import com.example.ui.components.formatTimestampShort
import com.example.ui.components.parseHexColor
import com.example.ui.components.rememberBase64ImageBitmap
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.readableOnCurrentTheme
import kotlinx.coroutines.delay

@Composable
fun TesterChatsTabContent(
    sandbox: TesterSandboxState,
    openThreadId: String?,
    onOpenThread: (String?) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val activeThread = remember(sandbox.threads, openThreadId) {
        sandbox.threads.firstOrNull { it.id == openThreadId }
    }
    if (activeThread != null) {
        TesterDirectChatView(
            sandbox = sandbox,
            thread = activeThread,
            onBack = { onOpenThread(null) },
            onShowMessage = onShowMessage
        )
        return
    }

    var showNewChatDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "tester_chats_banner") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sandbox Chats & Group DMs",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "${sandbox.tier.label}: Max ${sandbox.activeProTier.maxGroupDmMembers} group members · ${sandbox.pinnedAlwaysPttCount}/${sandbox.activeProTier.maxAlwaysPttDms} Always-PTT pins · ${sandbox.pttMaxSeconds}s PTT · ${sandbox.voiceNoteMaxSeconds}s Voice Notes",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { showNewChatDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("tester_new_chat_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "New Chat", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("New")
                        }
                    }
                }
            }
        }

        items(sandbox.threads, key = { it.id }) { thread ->
            val lastMsg = thread.messages.lastOrNull()
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (thread.alwaysPttPinned) SafetyEmerald.copy(alpha = 0.6f)
                    else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenThread(thread.id) }
                    .testTag("tester_chat_row_${thread.id}")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (thread.isGroup) VoiceCyan.copy(alpha = 0.18f)
                                else MaterialTheme.colorScheme.primaryContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (thread.isGroup) Icons.Rounded.Group else Icons.Rounded.ChatBubbleOutline,
                            contentDescription = thread.title,
                            tint = if (thread.isGroup) VoiceCyan else MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = thread.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (thread.isGroup) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = VoiceCyan.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = "${thread.memberNames.size} members",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VoiceCyan,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (thread.alwaysPttPinned) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = SafetyEmerald.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "PTT PIN",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = SafetyEmerald,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = lastMsg?.text ?: "Tap to start messaging or test PTT",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = {
                            TesterSandboxStore.toggleAlwaysPttPin(thread.id)
                                .onSuccess { pinned ->
                                    onShowMessage(if (pinned) "Pinned Always-PTT for ${thread.title}" else "Unpinned Always-PTT")
                                }
                                .onFailure { err ->
                                    onShowMessage(err.message ?: "Could not toggle Always-PTT")
                                }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Pin Always-PTT",
                            tint = if (thread.alwaysPttPinned) SafetyEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (thread.id != "sandbox_welcome_chat") {
                        IconButton(onClick = { TesterSandboxStore.deleteChatThread(thread.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete chat",
                                tint = LiveCoral
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNewChatDialog) {
        var title by remember { mutableStateOf("") }
        var isGroup by remember { mutableStateOf(false) }
        var memberCount by remember { mutableFloatStateOf(5f) }
        AlertDialog(
            onDismissRequest = { showNewChatDialog = false },
            title = { Text("Create Sandbox Chat") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !isGroup,
                            onClick = { isGroup = false },
                            label = { Text("Direct Chat") }
                        )
                        FilterChip(
                            selected = isGroup,
                            onClick = { isGroup = true },
                            label = { Text("Group DM") }
                        )
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(32) },
                        label = { Text(if (isGroup) "Group Name" else "Contact Name") },
                        placeholder = { Text(if (isGroup) "e.g., VIP Squad" else "e.g., Jordan") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (isGroup) {
                        Text(
                            text = "Members: ${memberCount.toInt()} (${sandbox.tier.label} max: ${sandbox.activeProTier.maxGroupDmMembers})",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (memberCount.toInt() > sandbox.activeProTier.maxGroupDmMembers) LiveCoral else MaterialTheme.colorScheme.primary
                        )
                        Slider(
                            value = memberCount,
                            onValueChange = { memberCount = it },
                            valueRange = 2f..20f,
                            steps = 17
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        TesterSandboxStore.createChatOrGroup(title, isGroup, memberCount.toInt())
                            .onSuccess { created ->
                                showNewChatDialog = false
                                onOpenThread(created.id)
                            }
                            .onFailure { err ->
                                onShowMessage(err.message ?: "Could not create chat")
                            }
                    }
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewChatDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun TesterDirectChatView(
    sandbox: TesterSandboxState,
    thread: TesterChatThread,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    var messageInput by remember { mutableStateOf("") }
    var isTransmittingPtt by remember { mutableStateOf(false) }
    var pttSeconds by remember { mutableIntStateOf(0) }

    val pttMax = sandbox.pttMaxSeconds
    val pttStandbyColor = parseHexColor(sandbox.selectedPttTheme.standbyColorHex)
    val pttLiveColor = parseHexColor(sandbox.selectedPttTheme.liveColorHex)

    LaunchedEffect(isTransmittingPtt, pttMax) {
        if (isTransmittingPtt) {
            pttSeconds = 1
            while (isTransmittingPtt && pttSeconds < pttMax) {
                delay(1000L)
                pttSeconds++
            }
            if (isTransmittingPtt) {
                isTransmittingPtt = false
                runCatching { PttChirpSoundEngine.playKeyUp(sandbox.selectedPttChirp) }
                TesterSandboxStore.sendChatMessage(
                    threadId = thread.id,
                    text = "PTT voice clip (${pttMax}s max reached for ${sandbox.tier.shortLabel})",
                    kind = TesterChatMessage.MessageKind.PTT_CLIP,
                    durationSeconds = pttMax
                )
                onShowMessage("PTT reached ${sandbox.tier.shortLabel} ${pttMax}s cap!")
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Chat top bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("tester_chat_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to chats")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = thread.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (thread.isGroup) "${thread.memberNames.size} members · Sandbox Group" else "Sandbox Direct Chat",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = {
                        val voiceLimit = sandbox.activeProTier.voiceMonthlyLimitMinutes?.let { "$it min/mo" } ?: "Unlimited"
                        TesterSandboxStore.sendChatMessage(
                            threadId = thread.id,
                            text = "Test Voice Call (${sandbox.tier.label}: $voiceLimit)",
                            kind = TesterChatMessage.MessageKind.CALL_LOG
                        )
                        onShowMessage("Voice Call tested (${sandbox.tier.label}: $voiceLimit)")
                    }
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = "Test Voice Call", tint = SafetyEmerald)
                }
                IconButton(
                    onClick = {
                        val videoLimit = when (sandbox.tier) {
                            TesterTier.FREE -> "15 min/day"
                            TesterTier.VOX_PRO -> "120 min/mo"
                            TesterTier.VIP_PRO -> "500 min/mo + HD"
                        }
                        TesterSandboxStore.sendChatMessage(
                            threadId = thread.id,
                            text = "Test Video Call (${sandbox.tier.label}: $videoLimit)",
                            kind = TesterChatMessage.MessageKind.CALL_LOG
                        )
                        onShowMessage("Video Call tested (${sandbox.tier.label}: $videoLimit)")
                    }
                ) {
                    Icon(Icons.Rounded.Videocam, contentDescription = "Test Video Call", tint = VoiceCyan)
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(thread.messages, key = { it.id }) { msg ->
                val testerNameColor = if (sandbox.effectiveNameColorHex.isNotBlank()) {
                    parseHexColor(sandbox.effectiveNameColorHex).readableOnCurrentTheme()
                } else {
                    MaterialTheme.colorScheme.primary
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isFromTester) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (msg.isFromTester) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth(0.84f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = msg.senderName,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (msg.isFromTester) testerNameColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (msg.isFromTester) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // PTT + Voice Note + Text composer bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Hold-to-Talk PTT test button with real chirp audio
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isTransmittingPtt) pttLiveColor else pttStandbyColor,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .pointerInput(sandbox.selectedPttChirp, pttMax) {
                                detectTapGestures(
                                    onPress = {
                                        isTransmittingPtt = true
                                        runCatching { PttChirpSoundEngine.playKeyDown(sandbox.selectedPttChirp) }
                                        val released = tryAwaitRelease()
                                        if (isTransmittingPtt) {
                                            val dur = pttSeconds.coerceAtLeast(1)
                                            isTransmittingPtt = false
                                            runCatching { PttChirpSoundEngine.playKeyUp(sandbox.selectedPttChirp) }
                                            if (released) {
                                                TesterSandboxStore.sendChatMessage(
                                                    threadId = thread.id,
                                                    text = "PTT clip · ${dur}s (max ${pttMax}s on ${sandbox.tier.shortLabel})",
                                                    kind = TesterChatMessage.MessageKind.PTT_CLIP,
                                                    durationSeconds = dur
                                                )
                                            }
                                        }
                                    }
                                )
                            }
                            .testTag("tester_ptt_hold_button")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Hold to test PTT",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isTransmittingPtt) "ON AIR ${pttSeconds}s / ${pttMax}s" else "Hold PTT (${pttMax}s max)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val maxVn = sandbox.voiceNoteMaxSeconds
                            val monthly = sandbox.activeProTier.voiceNoteMonthlyLimit?.let { "$it/mo" } ?: "Unlimited"
                            TesterSandboxStore.sendChatMessage(
                                threadId = thread.id,
                                text = "Voice Note (${maxVn}s max · $monthly on ${sandbox.tier.shortLabel})",
                                kind = TesterChatMessage.MessageKind.VOICE_NOTE,
                                durationSeconds = maxVn
                            )
                            onShowMessage("Sent test Voice Note (${maxVn}s max on ${sandbox.tier.shortLabel})")
                        },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = "Test Voice Note", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("${sandbox.voiceNoteMaxSeconds}s VN", style = MaterialTheme.typography.labelMedium)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = messageInput,
                        onValueChange = { messageInput = it.take(300) },
                        placeholder = { Text("Send a test message…") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tester_chat_message_input")
                    )
                    IconButton(
                        onClick = {
                            TesterSandboxStore.sendChatMessage(thread.id, messageInput)
                                .onSuccess { messageInput = "" }
                        },
                        modifier = Modifier.testTag("tester_chat_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send test message",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TesterDiscoverTabContent(
    sandbox: TesterSandboxState,
    publicPosts: List<ProfilePost>,
    onShowMessage: (String) -> Unit
) {
    var postInput by remember { mutableStateOf("") }
    var storyInput by remember { mutableStateOf("") }
    var showStoryDialog by remember { mutableStateOf(false) }

    val testerNameColor = if (sandbox.effectiveNameColorHex.isNotBlank()) {
        parseHexColor(sandbox.effectiveNameColorHex).readableOnCurrentTheme()
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    val filteredPublicPosts = remember(publicPosts) {
        publicPosts.filterNot { post -> post.isStory() }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Stories Strip (Tests Free 2-story cap vs VOX Pro/VIP Pro Unlimited Stories)
        item(key = "tester_stories_card") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sandbox Stories",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = sandbox.maxStoriesLimit?.let {
                                    "${sandbox.stories.size}/$it stories (${sandbox.tier.shortLabel} limit)"
                                } ?: "${sandbox.stories.size} active · Unlimited Stories (${sandbox.tier.shortLabel})",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sandbox.maxStoriesLimit == null) SafetyEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { showStoryDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("tester_add_story_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add Story", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Story")
                        }
                    }

                    if (sandbox.stories.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            sandbox.stories.forEach { story ->
                                val bg = parseHexColor(story.accentHex)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = bg.copy(alpha = 0.16f),
                                    border = BorderStroke(1.5.dp, bg),
                                    modifier = Modifier.width(150.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = story.authorName,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = bg,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = story.text,
                                            style = MaterialTheme.typography.bodySmall,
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

        // Quick Post Composer
        item(key = "tester_post_composer") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Create Sandbox Post",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    OutlinedTextField(
                        value = postInput,
                        onValueChange = { postInput = it.take(400) },
                        placeholder = { Text("Share a test update (deleted when you log off)…") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tester_post_input")
                    )
                    Button(
                        onClick = {
                            TesterSandboxStore.addPost(postInput)
                                .onSuccess {
                                    postInput = ""
                                    onShowMessage("Posted to sandbox feed")
                                }
                                .onFailure { err -> onShowMessage(err.message ?: "Write a post first") }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .align(Alignment.End)
                            .testTag("tester_post_publish_button")
                    ) {
                        Text("Post")
                    }
                }
            }
        }

        // Tester's own sandbox posts
        items(sandbox.posts, key = { "tester_post_${it.id}" }) { post ->
            var commentDraft by remember(post.id) { mutableStateOf("") }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = post.authorName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = testerNameColor
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "SANDBOX · ${sandbox.tier.shortLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        IconButton(onClick = { TesterSandboxStore.deletePost(post.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete post", tint = LiveCoral)
                        }
                    }
                    Text(text = post.text, style = MaterialTheme.typography.bodyMedium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { TesterSandboxStore.togglePostLike(post.id) }) {
                            Icon(
                                imageVector = if (post.likedByTester) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Like post",
                                tint = if (post.likedByTester) LiveCoral else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text("${post.likeCount} likes · ${post.comments.size} comments", style = MaterialTheme.typography.labelMedium)
                    }
                    post.comments.forEach { c ->
                        Text(
                            text = "${c.authorName}: ${c.text}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = commentDraft,
                            onValueChange = { commentDraft = it.take(180) },
                            placeholder = { Text("Add a test comment…") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (commentDraft.isNotBlank()) {
                                    TesterSandboxStore.addPostComment(post.id, commentDraft)
                                    commentDraft = ""
                                }
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Comment")
                        }
                    }
                }
            }
        }

        if (filteredPublicPosts.isNotEmpty()) {
            item(key = "tester_public_posts_header") {
                Text(
                    text = "Live Community Posts (${filteredPublicPosts.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
            itemsIndexed(filteredPublicPosts, key = { idx, p -> "pub_post_${p.id}_$idx" }) { _, post ->
                PublicReadOnlyPostCard(post)
            }
        }
    }

    if (showStoryDialog) {
        AlertDialog(
            onDismissRequest = { showStoryDialog = false },
            title = { Text("Add Sandbox Story") },
            text = {
                OutlinedTextField(
                    value = storyInput,
                    onValueChange = { storyInput = it.take(120) },
                    label = { Text("Story caption") },
                    placeholder = { Text("Testing VOX Stories!") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        TesterSandboxStore.addStory(storyInput)
                            .onSuccess {
                                storyInput = ""
                                showStoryDialog = false
                                onShowMessage("Story published to sandbox")
                            }
                            .onFailure { err -> onShowMessage(err.message ?: "Story limit reached") }
                    }
                ) { Text("Share") }
            },
            dismissButton = {
                TextButton(onClick = { showStoryDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun TesterReelsTabContent(
    sandbox: TesterSandboxState,
    onShowMessage: (String) -> Unit
) {
    var captionInput by remember { mutableStateOf("") }
    val limit = sandbox.dailyReelLimit

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "tester_reels_composer") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sandbox Reels Studio",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (sandbox.reels.size >= limit) LiveCoral.copy(alpha = 0.16f) else SafetyEmerald.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "${sandbox.reels.size} / $limit today (${sandbox.tier.shortLabel})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (sandbox.reels.size >= limit) LiveCoral else SafetyEmerald,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(
                        text = if (sandbox.activeProTier.hasHdMediaPriority) {
                            "VIP Pro HD Media Priority active · 6 Reels/day unlocked."
                        } else {
                            "Daily Reel caps: Free (1/day) · VOX Pro (3/day) · VIP Pro (6/day + HD Priority)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = captionInput,
                        onValueChange = { captionInput = it.take(220) },
                        placeholder = { Text("Enter test Reel caption…") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tester_reel_caption_input")
                    )
                    Button(
                        onClick = {
                            TesterSandboxStore.addReel(
                                caption = captionInput,
                                tag = if (sandbox.activeProTier.hasHdMediaPriority) "VIP HD Reel" else "Sandbox Reel"
                            ).onSuccess {
                                captionInput = ""
                                onShowMessage("Published test Reel")
                            }.onFailure { err ->
                                onShowMessage(err.message ?: "Daily Reel limit reached")
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .align(Alignment.End)
                            .testTag("tester_reel_publish_button")
                    ) {
                        Text("Publish Test Reel")
                    }
                }
            }
        }

        if (sandbox.reels.isEmpty()) {
            item(key = "tester_reels_empty") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No sandbox Reels yet. Create a test Reel above and switch between Free (1/day), VOX Pro (3/day), and VIP Pro (6/day + HD) to verify limits.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(sandbox.reels, key = { it.id }) { reel ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = reel.authorName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                if (reel.isHdPriority) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = ModAmber.copy(alpha = 0.18f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(Icons.Rounded.HighQuality, contentDescription = "HD", tint = ModAmber, modifier = Modifier.size(14.dp))
                                            Text("HD VIP", style = MaterialTheme.typography.labelSmall, color = ModAmber)
                                        }
                                    }
                                }
                            }
                            IconButton(onClick = { TesterSandboxStore.deleteReel(reel.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete reel", tint = LiveCoral)
                            }
                        }
                        Text(text = reel.caption, style = MaterialTheme.typography.bodyMedium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { TesterSandboxStore.toggleReelLike(reel.id) }) {
                                Icon(
                                    imageVector = if (reel.likedByTester) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Like reel",
                                    tint = if (reel.likedByTester) LiveCoral else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text("${reel.likeCount}", style = MaterialTheme.typography.labelMedium)
                            Spacer(modifier = Modifier.width(12.dp))
                            IconButton(onClick = { TesterSandboxStore.toggleReelSave(reel.id) }) {
                                Icon(
                                    imageVector = if (reel.savedByTester) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = "Save reel",
                                    tint = if (reel.savedByTester) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(if (reel.savedByTester) "Saved" else "Save", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TesterRoomsTabContent(
    sandbox: TesterSandboxState,
    publicRooms: List<ChatRoom>,
    openRoomId: String?,
    onOpenRoom: (String?) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val activeRoom = remember(sandbox.rooms, openRoomId) {
        sandbox.rooms.firstOrNull { it.id == openRoomId }
    }
    if (activeRoom != null) {
        TesterLiveRoomStage(
            sandbox = sandbox,
            room = activeRoom,
            onBack = { onOpenRoom(null) }
        )
        return
    }

    var showCreateRoomDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "tester_rooms_header_card") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sandbox Live Rooms",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "${sandbox.tier.label} private room capacity: up to ${sandbox.activeProTier.maxPrivateRoomUsers} users.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { showCreateRoomDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("tester_create_room_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Launch room", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Go Live")
                    }
                }
            }
        }

        items(sandbox.rooms, key = { "tester_room_${it.id}" }) { room ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, SafetyEmerald.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenRoom(room.id) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SafetyEmerald.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (room.visibility == RoomVisibility.PRIVATE) Icons.Rounded.Lock else Icons.Rounded.GraphicEq,
                            contentDescription = room.title,
                            tint = SafetyEmerald
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = room.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "${room.visibility.label} · Cap ${room.maxCapacity} · ${room.topic}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { TesterSandboxStore.closeRoom(room.id) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Close room", tint = LiveCoral)
                    }
                }
            }
        }

        if (publicRooms.isNotEmpty()) {
            item(key = "tester_public_rooms_label") {
                Text(
                    text = "Live Public Rooms (${publicRooms.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
            itemsIndexed(publicRooms.take(15), key = { idx, r -> "pub_room_${r.id}_$idx" }) { _, room ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onShowMessage("Public room \"${room.displayTitle()}\" is read-only in Tester mode. Tap Go Live above to test hosting & chatting!")
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = "Live room", tint = SafetyEmerald)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = room.displayTitle(),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Hosted by ${room.hostName} · ${room.topic.ifBlank { room.categoryEnum().label }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.People, contentDescription = "Participants", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text("${room.participantCount}", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }

    if (showCreateRoomDialog) {
        var roomTitle by remember { mutableStateOf("") }
        var roomTopic by remember { mutableStateOf("") }
        var visibility by remember { mutableStateOf(RoomVisibility.PRIVATE) }
        var desiredCap by remember { mutableFloatStateOf(25f) }
        AlertDialog(
            onDismissRequest = { showCreateRoomDialog = false },
            title = { Text("Launch Sandbox Room") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = visibility == RoomVisibility.PUBLIC,
                            onClick = { visibility = RoomVisibility.PUBLIC },
                            label = { Text("Public") }
                        )
                        FilterChip(
                            selected = visibility == RoomVisibility.PRIVATE,
                            onClick = { visibility = RoomVisibility.PRIVATE },
                            label = { Text("Private") }
                        )
                    }
                    OutlinedTextField(
                        value = roomTitle,
                        onValueChange = { roomTitle = it.take(40) },
                        label = { Text("Room Title") },
                        placeholder = { Text("e.g., VIP Test Stage") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = roomTopic,
                        onValueChange = { roomTopic = it.take(60) },
                        label = { Text("Topic") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (visibility == RoomVisibility.PRIVATE) {
                        Text(
                            text = "Private Room Capacity: ${desiredCap.toInt()} (${sandbox.tier.label} max: ${sandbox.activeProTier.maxPrivateRoomUsers})",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (desiredCap.toInt() > sandbox.activeProTier.maxPrivateRoomUsers) LiveCoral else MaterialTheme.colorScheme.primary
                        )
                        Slider(
                            value = desiredCap,
                            onValueChange = { desiredCap = it },
                            valueRange = 10f..75f,
                            steps = 12
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        TesterSandboxStore.createRoom(roomTitle, roomTopic, visibility, desiredCap.toInt())
                            .onSuccess { created ->
                                showCreateRoomDialog = false
                                onOpenRoom(created.id)
                            }
                            .onFailure { err ->
                                onShowMessage(err.message ?: "Could not launch room")
                            }
                    }
                ) { Text("Launch") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateRoomDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun TesterLiveRoomStage(
    sandbox: TesterSandboxState,
    room: TesterRoom,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var chatDraft by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Leave stage")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(room.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Text(
                        "${room.visibility.label} · Max ${room.maxCapacity} · ${if (room.micActive) "ON AIR" else "Mic Muted"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (room.micActive) SafetyEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = {
                        TesterSandboxStore.toggleRoomMic(room.id)
                        if (!room.micActive) {
                            runCatching { PttChirpSoundEngine.playKeyDown(sandbox.selectedPttChirp) }
                        } else {
                            runCatching { PttChirpSoundEngine.playKeyUp(sandbox.selectedPttChirp) }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (room.micActive) SafetyEmerald else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (room.micActive) Color.White else MaterialTheme.colorScheme.onSurface
                    ),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Icon(
                        imageVector = if (room.micActive) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                        contentDescription = "Toggle stage mic",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (room.micActive) "On Air" else "Muted")
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(room.messages, key = { it.id }) { msg ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(msg.senderName, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                        com.example.ui.components.LinkifiedText(
                            text = msg.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = chatDraft,
                onValueChange = { chatDraft = it.take(240) },
                placeholder = { Text("Message the sandbox stage…") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    if (chatDraft.isNotBlank()) {
                        TesterSandboxStore.sendRoomMessage(room.id, chatDraft)
                        chatDraft = ""
                    }
                }
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send room message", tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun PublicReadOnlyPostCard(post: ProfilePost) {
    val bmp = rememberBase64ImageBitmap(post.imageBase64)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SpeakingAvatarCircle(
                    displayName = post.authorName,
                    colorHex = post.authorColorHex,
                    speakingLevel = 0f,
                    micActive = false,
                    size = 36.dp,
                    photoBase64 = post.authorPhotoBase64
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(post.authorName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Text(
                        text = formatTimestampShort(post.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (post.text.isNotBlank()) {
                Text(post.text, style = MaterialTheme.typography.bodyMedium)
            }
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = "Community post image",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp, max = 280.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }
        }
    }
}
