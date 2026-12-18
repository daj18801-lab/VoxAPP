package com.example.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Base64
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.MainActivity
import com.example.R
import com.example.data.DirectThread
import com.example.data.DirectoryEntry
import com.example.data.Friendship
import com.example.data.PresenceStatus
import com.example.data.StaffTier
import com.example.data.UserProfile
import com.example.data.VoxStageRepository
import com.example.notifications.FriendCustomizationPrefs
import com.example.resolveFirestoreInstance
import com.example.ui.theme.AppThemeOption
import com.example.ui.theme.AppThemePreferences
import com.example.ui.theme.DisplayScalePreferences
import com.example.ui.theme.LocalDisplayScale
import com.example.ui.theme.PresenceOnlineGreen
import com.example.ui.theme.VoxStageTheme
import com.example.ui.theme.VoxTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private data class WidgetContactCandidate(
    val key: String,
    val targetUserId: String,
    val displayName: String,
    val subtitle: String,
    val photoBase64: String,
    val avatarColorHex: String,
    val threadId: String?,
    val isGroup: Boolean,
    val memberCount: Int,
    val alwaysPttEnabled: Boolean,
    val isOnline: Boolean,
    val otherTier: StaffTier,
    val recentMessagePreview: String = "",
    val sortTimestampMs: Long
)

/**
 * Configuration activity launched when placing or reconfiguring a compact 2x1 VOX Home-Screen PTT Widget.
 * Allows the user to pick any friend DM or group channel and previews the exact theme-matched capsule.
 */
class VoxPttWidgetConfigActivity : ComponentActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        // Default to CANCELED if the user backs out before confirming
        setResult(
            Activity.RESULT_CANCELED,
            Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        )

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        DisplayScalePreferences.ensureLoaded(this)
        val activeTheme = AppThemePreferences.getLastResolvedTheme(this)
        runCatching {
            enableEdgeToEdge(
                statusBarStyle = if (!activeTheme.isDark) {
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                },
                navigationBarStyle = if (!activeTheme.isDark) {
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                }
            )
        }

        val existingConfig = VoxPttWidgetStore.getConfig(this, appWidgetId)

        setContent {
            VoxStageTheme(
                darkTheme = activeTheme.isDark,
                themeOption = activeTheme
            ) {
                VoxPttWidgetConfigScreen(
                    appWidgetId = appWidgetId,
                    activeTheme = activeTheme,
                    initialThreadId = existingConfig?.threadId,
                    onCancel = { finish() },
                    onOpenVoxToSignIn = {
                        val launch = Intent(this, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        }
                        runCatching { startActivity(launch) }
                        finish()
                    },
                    onConfirmSelection = { savedConfig ->
                        VoxPttWidgetStore.saveConfig(this, savedConfig)
                        VoxPttWidgetProvider.updateSingleWidget(this, appWidgetId)
                        setResult(
                            Activity.RESULT_OK,
                            Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        )
                        finish()
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VoxPttWidgetConfigScreen(
    appWidgetId: Int,
    activeTheme: AppThemeOption,
    initialThreadId: String?,
    onCancel: () -> Unit,
    onOpenVoxToSignIn: () -> Unit,
    onConfirmSelection: (VoxPttWidgetConfig) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser = remember { runCatching { Firebase.auth.currentUser }.getOrNull() }
    val myUid = currentUser?.uid.orEmpty()

    var isLoading by remember { mutableStateOf(myUid.isNotBlank()) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var candidates by remember { mutableStateOf<List<WidgetContactCandidate>>(emptyList()) }
    var selectedKey by remember { mutableStateOf<String?>(null) }
    var myProfile by remember { mutableStateOf<UserProfile?>(null) }
    var myStaffTier by remember { mutableStateOf(StaffTier.USER) }

    LaunchedEffect(myUid) {
        if (myUid.isBlank()) {
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        errorMessage = null
        runCatching {
            withContext(Dispatchers.IO) {
                val dbId = context.getString(R.string.firestore_database_id)
                val db = resolveFirestoreInstance(context, dbId)

                val profileSnap = runCatching { db.collection("users").document(myUid).get().await() }.getOrNull()
                val loadedProfile = runCatching { profileSnap?.toObject(UserProfile::class.java) }.getOrNull()
                    ?: UserProfile(
                        userId = myUid,
                        displayName = currentUser?.displayName?.trim().orEmpty().ifBlank { "Member" }
                    )
                val staffSnap = runCatching { db.collection("staffRoles").document(myUid).get().await() }.getOrNull()
                val loadedTier = StaffTier.fromRaw(staffSnap?.getString("staffTier"))

                val threadsSnap = runCatching {
                    db.collection("directThreads")
                        .whereArrayContains("participantIds", myUid)
                        .get()
                        .await()
                }.getOrNull()
                val threads = threadsSnap?.documents.orEmpty().mapNotNull { doc ->
                    runCatching { doc.toObject(DirectThread::class.java) }.getOrNull()
                }.filter { thread ->
                    !thread.voxOfficial &&
                        !thread.hasAnyBlock() &&
                        !thread.isUserKicked(myUid) &&
                        !thread.groupDisabled
                }

                val friendsSnap = runCatching {
                    db.collection("friendships")
                        .whereArrayContains("userIds", myUid)
                        .get()
                        .await()
                }.getOrNull()
                val friendships = friendsSnap?.documents.orEmpty().mapNotNull { doc ->
                    runCatching { doc.toObject(Friendship::class.java) }.getOrNull()
                }.filter { it.status == "ACCEPTED" }

                val relevantUids = buildSet {
                    threads.forEach { t ->
                        if (t.isGroupConversation()) {
                            t.participantIds.filter { it.isNotBlank() && it != myUid }.forEach { add(it) }
                        } else {
                            val peer = t.otherUserId(myUid)
                            if (peer.isNotBlank()) add(peer)
                        }
                    }
                    friendships.forEach { f ->
                        val peer = f.otherUserId(myUid)
                        if (peer.isNotBlank()) add(peer)
                    }
                }

                val directoryByUid = HashMap<String, DirectoryEntry>()
                relevantUids.chunked(25).forEach { chunk ->
                    chunk.forEach { targetUid ->
                        val dirSnap = runCatching {
                            db.collection("userDirectory").document(targetUid).get().await()
                        }.getOrNull()
                        val entry = runCatching { dirSnap?.toObject(DirectoryEntry::class.java) }.getOrNull()
                        if (entry != null) {
                            directoryByUid[targetUid] = entry
                        }
                    }
                }

                val nowMs = System.currentTimeMillis()
                val seenPeerUids = HashSet<String>()
                val list = ArrayList<WidgetContactCandidate>()

                threads.forEach { thread ->
                    val isGroup = thread.isGroupConversation()
                    val ts = thread.updatedAt?.toDate()?.time ?: thread.createdAt?.toDate()?.time ?: 0L
                    if (isGroup) {
                        val title = thread.displayTitle(myUid).ifBlank { "Group Channel" }
                        val anyOnline = thread.participantIds.any { pid ->
                            pid.isNotBlank() && pid != myUid &&
                                directoryByUid[pid]?.displayedStatusFor(false, nowMs) == PresenceStatus.ONLINE
                        }
                        val alwaysPtt = VoxPttWidgetStore.resolveRecipientAlwaysPtt(
                            thread = thread,
                            directoryEntry = null,
                            myUserId = myUid,
                            targetUserId = "",
                            context = context
                        )
                        list.add(
                            WidgetContactCandidate(
                                key = "thread_${thread.id}",
                                targetUserId = "",
                                displayName = title,
                                subtitle = "Group • ${thread.participantIds.size} members",
                                photoBase64 = "",
                                avatarColorHex = "#6D4AFF",
                                threadId = thread.id,
                                isGroup = true,
                                memberCount = thread.participantIds.size,
                                alwaysPttEnabled = alwaysPtt,
                                isOnline = anyOnline,
                                otherTier = StaffTier.USER,
                                recentMessagePreview = VoxPttWidgetStore.formatRecentMessagePreview(thread, myUid),
                                sortTimestampMs = ts
                            )
                        )
                    } else {
                        val peerUid = thread.otherUserId(myUid)
                        if (peerUid.isBlank() || !seenPeerUids.add(peerUid)) return@forEach
                        val dir = directoryByUid[peerUid]
                        val baseName = dir?.effectiveDisplayName()?.takeIf { it.isNotBlank() }
                            ?: thread.otherName(myUid).ifBlank { "VOX Friend" }
                        val resolvedName = FriendCustomizationPrefs.resolveDisplayName(context, peerUid, baseName)
                        val isOnline = dir?.displayedStatusFor(false, nowMs) == PresenceStatus.ONLINE
                        val alwaysPtt = VoxPttWidgetStore.resolveRecipientAlwaysPtt(
                            thread = thread,
                            directoryEntry = dir,
                            myUserId = myUid,
                            targetUserId = peerUid,
                            context = context
                        )
                        val handle = dir?.effectiveHandle()?.takeIf { it.isNotBlank() }?.let { "@$it" }.orEmpty()
                        list.add(
                            WidgetContactCandidate(
                                key = "thread_${thread.id}",
                                targetUserId = peerUid,
                                displayName = resolvedName,
                                subtitle = handle.ifBlank { if (isOnline) "Online" else "Direct Message" },
                                photoBase64 = dir?.effectivePhotoBase64().orEmpty(),
                                avatarColorHex = dir?.avatarColorHex?.takeIf { it.startsWith("#") }
                                    ?: thread.otherColorHex(myUid),
                                threadId = thread.id,
                                isGroup = false,
                                memberCount = 2,
                                alwaysPttEnabled = alwaysPtt,
                                isOnline = isOnline,
                                otherTier = dir?.tierEnum() ?: thread.otherTier(myUid),
                                recentMessagePreview = VoxPttWidgetStore.formatRecentMessagePreview(thread, myUid),
                                sortTimestampMs = ts
                            )
                        )
                    }
                }

                // Include accepted friends who don't yet have a DM thread
                friendships.forEach { friendship ->
                    val peerUid = friendship.otherUserId(myUid)
                    if (peerUid.isBlank() || !seenPeerUids.add(peerUid)) return@forEach
                    val dir = directoryByUid[peerUid]
                    val baseName = dir?.effectiveDisplayName()?.takeIf { it.isNotBlank() }
                        ?: friendship.otherName(myUid).ifBlank { "VOX Friend" }
                    val resolvedName = FriendCustomizationPrefs.resolveDisplayName(context, peerUid, baseName)
                    val isOnline = dir?.displayedStatusFor(false, nowMs) == PresenceStatus.ONLINE
                    val alwaysPtt = dir?.alwaysPttEnabled == true && dir.doNotDisturb != true
                    val handle = dir?.effectiveHandle()?.takeIf { it.isNotBlank() }?.let { "@$it" }.orEmpty()
                    list.add(
                        WidgetContactCandidate(
                            key = "friend_$peerUid",
                            targetUserId = peerUid,
                            displayName = resolvedName,
                            subtitle = handle.ifBlank { "Friend" },
                            photoBase64 = dir?.effectivePhotoBase64().orEmpty(),
                            avatarColorHex = dir?.avatarColorHex?.takeIf { it.startsWith("#") }
                                ?: friendship.otherColorHex(myUid),
                            threadId = null,
                            isGroup = false,
                            memberCount = 2,
                            alwaysPttEnabled = alwaysPtt,
                            isOnline = isOnline,
                            otherTier = dir?.tierEnum() ?: friendship.otherTier(myUid),
                            sortTimestampMs = 0L
                        )
                    )
                }

                val sorted = list.sortedWith(
                    compareByDescending<WidgetContactCandidate> { it.threadId == initialThreadId }
                        .thenByDescending { it.alwaysPttEnabled }
                        .thenByDescending { it.isOnline }
                        .thenByDescending { it.sortTimestampMs }
                        .thenBy { it.displayName.lowercase() }
                )
                Triple(loadedProfile, loadedTier, sorted)
            }
        }.onSuccess { (prof, tier, list) ->
            myProfile = prof
            myStaffTier = tier
            candidates = list
            selectedKey = list.firstOrNull { it.threadId == initialThreadId }?.key ?: list.firstOrNull()?.key
        }.onFailure { err ->
            Log.w("VoxWidgetConfig", "Failed loading contacts for widget config", err)
            errorMessage = "Could not load your VOX chats. Please check your connection."
        }
        isLoading = false
    }

    val filtered = remember(candidates, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) candidates
        else candidates.filter {
            it.displayName.lowercase().contains(q) || it.subtitle.lowercase().contains(q)
        }
    }
    val selectedCandidate = remember(candidates, selectedKey) {
        candidates.firstOrNull { it.key == selectedKey }
    }

    val ext = VoxTheme.colors

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.ptt_widget_config_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.ptt_widget_config_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onCancel,
                        modifier = Modifier.testTag("widget_config_cancel_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            if (myUid.isNotBlank() && selectedCandidate != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Button(
                            onClick = {
                                val chosen = selectedCandidate
                                if (isSaving) return@Button
                                isSaving = true
                                errorMessage = null
                                scope.launch {
                                    val resolvedThreadId = chosen.threadId ?: withContext(Dispatchers.IO) {
                                        val dbId = context.getString(R.string.firestore_database_id)
                                        val db = resolveFirestoreInstance(context, dbId)
                                        val repo = VoxStageRepository(db)
                                        val prof = myProfile ?: UserProfile(
                                            userId = myUid,
                                            displayName = currentUser?.displayName?.trim().orEmpty().ifBlank { "Member" }
                                        )
                                        repo.openOrCreateDirectThread(
                                            myProfile = prof,
                                            myTier = myStaffTier,
                                            otherUserId = chosen.targetUserId,
                                            otherName = chosen.displayName,
                                            otherColorHex = chosen.avatarColorHex,
                                            otherTier = chosen.otherTier
                                        ).getOrNull()
                                    }
                                    if (resolvedThreadId.isNullOrBlank()) {
                                        isSaving = false
                                        errorMessage = "Could not open chat with ${chosen.displayName}."
                                        return@launch
                                    }
                                    val cachedAvatarPath = withContext(Dispatchers.IO) {
                                        if (chosen.photoBase64.isNotBlank() && chosen.targetUserId.isNotBlank()) {
                                            VoxPttWidgetStore.cacheAvatarBase64IfPresent(
                                                context = context,
                                                keyId = chosen.targetUserId,
                                                photoBase64 = chosen.photoBase64
                                            )
                                        } else ""
                                    }
                                    val config = VoxPttWidgetConfig(
                                        appWidgetId = appWidgetId,
                                        targetUserId = chosen.targetUserId,
                                        targetDisplayName = chosen.displayName,
                                        targetAvatarUrl = cachedAvatarPath,
                                        avatarColorHex = chosen.avatarColorHex,
                                        threadId = resolvedThreadId,
                                        isGroup = chosen.isGroup,
                                        alwaysPttEnabled = chosen.alwaysPttEnabled,
                                        isOnline = chosen.isOnline,
                                        targetStaffTier = if (chosen.isGroup) StaffTier.USER.name else chosen.otherTier.name,
                                        recentMessagePreview = chosen.recentMessagePreview,
                                        lastUpdatedMs = System.currentTimeMillis()
                                    )
                                    onConfirmSelection(config)
                                }
                            },
                            enabled = !isSaving,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 520.dp)
                                .height(LocalDisplayScale.current.actionButtonHeight(50.dp, maxHeight = 64.dp))
                                .testTag("widget_config_confirm_button")
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(10.dp))
                                Text("Saving…", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${stringResource(R.string.ptt_widget_config_add_button)} • ${selectedCandidate.displayName}",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (myUid.isBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 460.dp)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(ext.primaryButtonBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.ptt_widget_config_sign_in_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.ptt_widget_config_sign_in_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = onOpenVoxToSignIn,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("widget_config_open_vox_button")
                    ) {
                        Text(
                            text = stringResource(R.string.ptt_widget_config_open_vox),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                        .padding(horizontal = 16.dp)
                ) {
                    Spacer(Modifier.height(8.dp))

                    // Live 2x1 Capsule Widget Preview matching active VOX theme
                    WidgetCapsuleLivePreview(
                        activeTheme = activeTheme,
                        selected = selectedCandidate
                    )

                    Spacer(Modifier.height(14.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.ptt_widget_config_search_hint),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search"
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear search"
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = ext.searchFieldSurface,
                            unfocusedContainerColor = ext.searchFieldSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = ext.searchFieldBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("widget_config_search_input")
                    )

                    AnimatedVisibility(visible = errorMessage != null) {
                        Text(
                            text = errorMessage.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    when {
                        isLoading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }

                        filtered.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.ptt_widget_config_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        else -> {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentPadding = PaddingValues(bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(filtered, key = { it.key }) { item ->
                                    WidgetCandidateRow(
                                        item = item,
                                        isSelected = item.key == selectedKey,
                                        onSelect = { selectedKey = item.key }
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

@Composable
private fun WidgetCapsuleLivePreview(
    activeTheme: AppThemeOption,
    selected: WidgetContactCandidate?
) {
    val palette = remember(activeTheme) { VoxPttWidgetRenderer.resolvePalette(activeTheme) }
    val cardBrush = Brush.linearGradient(
        colors = listOf(Color(palette.cardStartColor), Color(palette.cardEndColor))
    )
    val pttBrush = Brush.linearGradient(
        colors = listOf(Color(palette.pttBtnStartColor), Color(palette.pttBtnEndColor))
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Home Widget Preview • ${activeTheme.label}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Box(
            modifier = Modifier
                .widthIn(min = 240.dp, max = 320.dp)
                .fillMaxWidth(0.92f)
                .height(64.dp)
                .clip(RoundedCornerShape(32.dp))
                .background(cardBrush)
                .border(1.5.dp, Color(palette.cardBorderColor), RoundedCornerShape(32.dp))
                .padding(start = 10.dp, end = 6.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CandidateAvatar(
                    displayName = selected?.displayName ?: "VOX",
                    photoBase64 = selected?.photoBase64.orEmpty(),
                    avatarColorHex = selected?.avatarColorHex ?: "#6D4AFF",
                    isGroup = selected?.isGroup == true,
                    isOnline = selected?.isOnline == true,
                    cutoutColor = Color(palette.cardStartColor)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val staffTier = if (selected?.isGroup == true) StaffTier.USER else (selected?.otherTier ?: StaffTier.USER)
                        if (staffTier == StaffTier.ADMIN || staffTier == StaffTier.SUPPORT) {
                            Text(
                                text = "@",
                                color = if (staffTier == StaffTier.ADMIN) Color(0xFFEF4444) else Color(0xFF22C55E),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                        Text(
                            text = selected?.displayName ?: "Choose Contact",
                            color = Color(palette.primaryTextColor),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = when {
                            selected == null -> "Tap to select below"
                            selected.recentMessagePreview.isNotBlank() -> selected.recentMessagePreview
                            selected.alwaysPttEnabled -> "Always PTT • Ready"
                            else -> "Voice Note"
                        },
                        color = if (selected?.recentMessagePreview.isNullOrBlank() && selected?.alwaysPttEnabled == true) {
                            Color(palette.livePttStatusColor)
                        } else {
                            Color(palette.secondaryTextColor)
                        },
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(palette.badgeBgColor))
                        .border(1.2.dp, Color(palette.badgeBorderColor), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = Color(palette.badgeTextColor),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(pttBrush),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = null,
                        tint = Color(palette.pttBtnIconColor),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetCandidateRow(
    item: WidgetContactCandidate,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    val ext = VoxTheme.colors
    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else ext.cardBorder
    val bgColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (ext.isDark) 0.34f else 0.55f)
    } else {
        ext.cardSurface
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onSelect)
            .testTag("widget_config_item_${item.key}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CandidateAvatar(
                displayName = item.displayName,
                photoBase64 = item.photoBase64,
                avatarColorHex = item.avatarColorHex,
                isGroup = item.isGroup,
                isOnline = item.isOnline,
                cutoutColor = bgColor
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            // Smart-routing badge preview
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (item.alwaysPttEnabled) {
                    MaterialTheme.colorScheme.primary.copy(alpha = if (ext.isDark) 0.24f else 0.12f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                border = BorderStroke(
                    0.8.dp,
                    if (item.alwaysPttEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (item.alwaysPttEnabled) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                        contentDescription = null,
                        tint = if (item.alwaysPttEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (item.alwaysPttEnabled) "Live PTT" else "Voice Note",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (item.alwaysPttEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CandidateAvatar(
    displayName: String,
    photoBase64: String,
    avatarColorHex: String,
    isGroup: Boolean,
    isOnline: Boolean,
    cutoutColor: Color
) {
    val decodedBitmap = remember(photoBase64) {
        if (photoBase64.isBlank()) null
        else runCatching {
            val bytes = Base64.decode(photoBase64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }.getOrNull()
    }
    val accent = remember(avatarColorHex) {
        runCatching { Color(android.graphics.Color.parseColor(avatarColorHex)) }
            .getOrElse { Color(0xFF6D4AFF) }
    }

    Box(modifier = Modifier.size(40.dp)) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(accent),
            contentAlignment = Alignment.Center
        ) {
            when {
                decodedBitmap != null -> {
                    Image(
                        bitmap = decodedBitmap,
                        contentDescription = displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                isGroup -> {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = displayName,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                else -> {
                    val initials = remember(displayName) {
                        val parts = displayName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
                        when {
                            parts.isEmpty() -> "VX"
                            parts.size == 1 -> parts[0].take(2).uppercase()
                            else -> "${parts[0].first()}${parts[1].first()}".uppercase()
                        }
                    }
                    Text(
                        text = initials,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
        // Online / offline status dot
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(12.dp)
                .clip(CircleShape)
                .background(cutoutColor)
                .padding(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(if (isOnline) PresenceOnlineGreen else Color(0xFF94A3B8))
            )
        }
    }
}
