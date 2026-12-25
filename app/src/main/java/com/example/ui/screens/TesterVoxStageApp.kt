package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.TesterSession
import com.example.auth.TesterSessionManager
import com.example.auth.TesterTier
import com.example.data.AppConfig
import com.example.data.VoxStageRepository
import com.example.ui.components.TopSnackbarOverlay
import com.example.ui.components.parseHexColor
import com.example.ui.components.showTopMessage
import com.example.ui.screens.tester.TesterChatsTabContent
import com.example.ui.screens.tester.TesterDiscoverTabContent
import com.example.ui.screens.tester.TesterProfileAndPerksTab
import com.example.ui.screens.tester.TesterReelsTabContent
import com.example.ui.screens.tester.TesterRoomsTabContent
import com.example.ui.screens.tester.TesterSandboxStore
import com.example.ui.theme.AppLayoutOption
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxStageTheme
import com.example.ui.theme.readableOnCurrentTheme
import kotlinx.coroutines.launch

private data class TesterNavDestination(
    val index: Int,
    val label: String,
    val icon: ImageVector,
    val tag: String
)

private val TESTER_DESTINATIONS = listOf(
    TesterNavDestination(0, "Chats", Icons.Rounded.ChatBubble, "tester_tab_chats"),
    TesterNavDestination(1, "Discover", Icons.Rounded.Explore, "tester_tab_discover"),
    TesterNavDestination(2, "Reels", Icons.Rounded.PlayCircle, "tester_tab_reels"),
    TesterNavDestination(3, "Rooms", Icons.Rounded.GraphicEq, "tester_tab_rooms"),
    TesterNavDestination(4, "Profile", Icons.Rounded.Person, "tester_tab_profile")
)

/**
 * Full interactive Tester Account sandbox allowing testers to toggle instantaneously between
 * Free User, VOX Pro, and VIP Pro across Chats, Discover, Reels, Live Rooms, Themes, Layouts,
 * Lock Screen styles, VIP Name Colors, PTT & Voice Notes.
 *
 * When the tester logs off (or an Admin disables Tester Account logins), every item and setting
 * created during the session is permanently deleted from the app.
 */
@Composable
fun TesterVoxStageApp(
    testerSession: TesterSession,
    appConfig: AppConfig,
    onTierChanged: (TesterTier) -> Unit,
    onLogOffAndWipe: (reasonMessage: String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(testerSession.sessionId, testerSession.username, testerSession.tier) {
        TesterSandboxStore.ensureInitialized(
            sessionId = testerSession.sessionId,
            username = testerSession.username,
            tier = testerSession.tier
        )
    }

    // Immediately honor Admin turning Tester Account off in real time & wipe all tester data
    LaunchedEffect(appConfig.trialLoginsEnabled) {
        if (!appConfig.trialLoginsEnabled) {
            TesterSessionManager.logOffAndDeleteAll(context)
            onLogOffAndWipe("Tester account was turned off by the Administrator — all tester activity has been deleted.")
        }
    }

    val sandbox by TesterSandboxStore.state.collectAsStateWithLifecycle()

    val repository = remember(context) {
        val dbId = context.getString(com.example.R.string.firestore_database_id)
        VoxStageRepository(com.google.firebase.firestore.FirebaseFirestore.getInstance(dbId))
    }
    val publicRooms by repository.observePublicRoomsForTrial().collectAsState(initial = emptyList())
    val unlockedPosts by repository.observeUnlockedPostsForTrial().collectAsState(initial = emptyList())

    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableIntStateOf(0) }
    var openChatThreadId by remember { mutableStateOf<String?>(null) }
    var openRoomId by remember { mutableStateOf<String?>(null) }
    var showLogOffConfirmDialog by remember { mutableStateOf(false) }

    val showToast: (String) -> Unit = remember(scope, snackbarHostState) {
        { msg -> scope.launch { snackbarHostState.showTopMessage(msg) } }
    }

    val handleSelectTier: (TesterTier) -> Unit = { nextTier ->
        TesterSandboxStore.setTier(nextTier)
        TesterSessionManager.updateTier(context, nextTier)
        onTierChanged(nextTier)
        showToast("Switched to ${nextTier.label} mode")
    }

    val handleConfirmLogOff: () -> Unit = {
        showLogOffConfirmDialog = false
        TesterSessionManager.logOffAndDeleteAll(context)
        onLogOffAndWipe("Tester account logged off — everything you did has been deleted.")
    }

    VoxStageTheme(
        darkTheme = sandbox.effectiveTheme.isDark,
        themeOption = sandbox.effectiveTheme,
        equippedPttTheme = if (sandbox.usePttAccentOverride) sandbox.selectedPttTheme else null,
        appLayoutOption = sandbox.effectiveLayout
    ) {
        val layout = sandbox.effectiveLayout
        val isSideRail = layout == AppLayoutOption.SIDE_RAIL
        val isRightRail = layout == AppLayoutOption.RIGHT_RAIL
        val isTopSwitcher = layout == AppLayoutOption.TOP_SWITCHER

        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    TesterTopControlHeader(
                        sandbox = sandbox,
                        showTopTabs = isTopSwitcher,
                        selectedTab = selectedTab,
                        onSelectTab = { selectedTab = it },
                        onSelectTier = handleSelectTier,
                        onClickLogOff = { showLogOffConfirmDialog = true }
                    )
                },
                bottomBar = {
                    if (!isSideRail && !isRightRail && !isTopSwitcher) {
                        TesterBottomNavigationChrome(
                            layout = layout,
                            selectedTab = selectedTab,
                            onSelectTab = { selectedTab = it }
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isSideRail) {
                        TesterVerticalRail(
                            selectedTab = selectedTab,
                            onSelectTab = { selectedTab = it }
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 760.dp)
                        ) {
                            when (selectedTab) {
                                0 -> TesterChatsTabContent(
                                    sandbox = sandbox,
                                    openThreadId = openChatThreadId,
                                    onOpenThread = { openChatThreadId = it },
                                    onShowMessage = showToast
                                )
                                1 -> TesterDiscoverTabContent(
                                    sandbox = sandbox,
                                    publicPosts = unlockedPosts,
                                    onShowMessage = showToast
                                )
                                2 -> TesterReelsTabContent(
                                    sandbox = sandbox,
                                    onShowMessage = showToast
                                )
                                3 -> TesterRoomsTabContent(
                                    sandbox = sandbox,
                                    publicRooms = publicRooms,
                                    openRoomId = openRoomId,
                                    onOpenRoom = { openRoomId = it },
                                    onShowMessage = showToast
                                )
                                else -> TesterProfileAndPerksTab(
                                    sandbox = sandbox,
                                    onSelectTier = handleSelectTier,
                                    onRequestLogOff = { showLogOffConfirmDialog = true },
                                    onShowMessage = showToast
                                )
                            }
                        }
                    }

                    if (isRightRail) {
                        TesterVerticalRail(
                            selectedTab = selectedTab,
                            onSelectTab = { selectedTab = it }
                        )
                    }
                }
            }

            TopSnackbarOverlay(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }

        if (showLogOffConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showLogOffConfirmDialog = false },
                title = { Text("Log Off Tester Account?") },
                text = {
                    Text(
                        "Logging off as \"${sandbox.username}\" will permanently delete everything you did in this session (all chats, posts, stories, reels, rooms, and custom settings)."
                    )
                },
                confirmButton = {
                    Button(
                        onClick = handleConfirmLogOff,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LiveCoral,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.testTag("tester_confirm_logoff_button")
                    ) {
                        Text("Log Off & Delete All")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showLogOffConfirmDialog = false }) {
                        Text("Keep Testing")
                    }
                }
            )
        }
    }
}

@Composable
private fun TesterTopControlHeader(
    sandbox: com.example.ui.screens.tester.TesterSandboxState,
    showTopTabs: Boolean,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    onSelectTier: (TesterTier) -> Unit,
    onClickLogOff: () -> Unit
) {
    val nameColor = if (sandbox.effectiveNameColorHex.isNotBlank()) {
        parseHexColor(sandbox.effectiveNameColorHex).readableOnCurrentTheme()
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Science,
                        contentDescription = "Tester account active",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = sandbox.username.ifBlank { "Tester" },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = nameColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Tester · ${sandbox.tier.label} · Auto-wipes on log off",
                        style = MaterialTheme.typography.labelSmall,
                        color = when (sandbox.tier) {
                            TesterTier.VIP_PRO -> ModAmber
                            TesterTier.VOX_PRO -> VoiceCyan
                            TesterTier.FREE -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = onClickLogOff,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LiveCoral.copy(alpha = 0.14f),
                        contentColor = LiveCoral
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("tester_header_logoff_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = "Log off tester account",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Log Off", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                }
            }

            // Instant 1-tap Free / VOX Pro / VIP Pro toggle strip available on EVERY screen
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TesterTier.entries.forEach { tier ->
                    val isSelected = sandbox.tier == tier
                    val accent = when (tier) {
                        TesterTier.VIP_PRO -> ModAmber
                        TesterTier.VOX_PRO -> VoiceCyan
                        TesterTier.FREE -> MaterialTheme.colorScheme.primary
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) accent.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) accent else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectTier(tier) }
                            .testTag("tester_top_tier_${tier.id.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tier.shortLabel,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
                                ),
                                color = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (showTopTabs) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TESTER_DESTINATIONS.forEach { dest ->
                        val selected = selectedTab == dest.index
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onSelectTab(dest.index) }
                                .testTag(dest.tag)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = dest.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun TesterBottomNavigationChrome(
    layout: AppLayoutOption,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    val isFloating = layout == AppLayoutOption.FLOATING_PILL ||
        layout == AppLayoutOption.GLASS_CAPSULE ||
        layout == AppLayoutOption.COMPACT_ZEN

    if (isFloating) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(if (layout == AppLayoutOption.GLASS_CAPSULE) 28.dp else 24.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = if (layout == AppLayoutOption.GLASS_CAPSULE) 0.90f else 0.98f),
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TESTER_DESTINATIONS.forEach { dest ->
                        val selected = selectedTab == dest.index
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onSelectTab(dest.index) }
                                .testTag(dest.tag)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = dest.icon,
                                    contentDescription = dest.label,
                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                if (layout != AppLayoutOption.COMPACT_ZEN) {
                                    Text(
                                        text = dest.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        NavigationBar(
            modifier = Modifier.navigationBarsPadding(),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            TESTER_DESTINATIONS.forEach { dest ->
                NavigationBarItem(
                    selected = selectedTab == dest.index,
                    onClick = { onSelectTab(dest.index) },
                    icon = { Icon(dest.icon, contentDescription = dest.label) },
                    label = { Text(dest.label, maxLines = 1) },
                    modifier = Modifier.testTag(dest.tag)
                )
            }
        }
    }
}

@Composable
private fun TesterVerticalRail(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.navigationBarsPadding()
    ) {
        TESTER_DESTINATIONS.forEach { dest ->
            NavigationRailItem(
                selected = selectedTab == dest.index,
                onClick = { onSelectTab(dest.index) },
                icon = { Icon(dest.icon, contentDescription = dest.label) },
                label = { Text(dest.label, maxLines = 1) },
                modifier = Modifier.testTag(dest.tag)
            )
        }
    }
}
