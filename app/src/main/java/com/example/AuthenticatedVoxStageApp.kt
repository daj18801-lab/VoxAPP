package com.example

import android.util.Log
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppConfig
import com.example.data.LiveDisplayNameRegistry
import com.example.data.MinutePackType
import com.example.data.RestrictableFeature
import com.example.data.UiState
import com.example.data.VoxStageRepository
import com.example.media.AppConnectionShutdownManager
import com.example.ui.components.ContentViewRecorder
import com.example.ui.components.GlobalChatNoticeState
import com.example.ui.components.LocalBusinessUserIds
import com.example.ui.components.LocalContentViewRecorder
import com.example.ui.components.LocalCustomNameColors
import com.example.ui.components.LocalDisguisedAdminUserIds
import com.example.ui.components.LocalEffectiveStaffTiersByUserId
import com.example.ui.components.LocalGlobalChatNotice
import com.example.ui.components.LocalLiveDisplayNamesByUserId
import com.example.ui.components.LocalMiniUserPhotosController
import com.example.ui.components.LocalMiniUserPostsController
import com.example.ui.components.LocalMinutePackGiftController
import com.example.ui.components.LocalOpenReportedUserIds
import com.example.ui.components.LocalOpenSafetyReportsByUserId
import com.example.ui.components.LocalProUserIds
import com.example.ui.components.DirectoryEntryObserver
import com.example.ui.components.LocalDirectoryEntryObserver
import com.example.ui.components.LocalProfileViewRecorder
import com.example.ui.components.LocalSpotlightFrameByUserId
import com.example.ui.components.LocalStaffUserQuickActions
import com.example.ui.components.LocalViewerIsStaff
import com.example.ui.components.LocalVipBadgeUserIds
import com.example.ui.components.MiniUserPhotosController
import com.example.ui.components.MiniUserPostsController
import com.example.ui.components.MinutePackGiftController
import com.example.ui.components.PolicyAcceptancePrefs
import com.example.ui.components.ProfileViewRecorder
import com.example.ui.components.QuickCreateMode
import com.example.ui.components.rememberStaffUserQuickController
import com.example.ui.components.showTopMessage
import com.example.ui.theme.AppLayoutOption
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.VoxStageTheme
import com.example.viewmodel.MainViewModel
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
internal fun AuthenticatedVoxStageApp(
    currentUserId: String,
    initialDisplayName: String,
    initialEmail: String,
    initialEmailVerified: Boolean,
    pendingDmThreadId: String?,
    onConsumePendingDmThread: () -> Unit,
    pendingUserProfileId: String? = null,
    onConsumePendingUserProfile: () -> Unit = {},
    pendingRoomId: String? = null,
    onConsumePendingRoom: () -> Unit = {},
    pendingAddUserPttThreadId: String? = null,
    onConsumePendingAddUserPttThread: () -> Unit = {},
    pendingAddUserVoiceCallThreadId: String? = null,
    onConsumePendingAddUserVoiceCallThread: () -> Unit = {},
    pendingAcceptVoiceCallThreadId: String? = null,
    onConsumePendingAcceptVoiceCallThread: () -> Unit = {},
    pendingAcceptLivePttInviteThreadId: String? = null,
    onConsumePendingAcceptLivePttInviteThread: () -> Unit = {},
    isInPipMode: Boolean = false,
    onEnterPipMode: () -> Unit = {},
    onRequestAdminRelogin: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Offload login-time cleanup of stale PTT, video, audio calls, and rooms to an IO coroutine
    // so initial composition is never blocked on the main thread.
    LaunchedEffect(currentUserId) {
        scope.launch(Dispatchers.IO) {
            runCatching {
                AppConnectionShutdownManager.clearAllOnLoginIfNeeded(
                    context.applicationContext,
                    currentUserId
                )
            }.onFailure { err ->
                Log.e("AuthenticatedVoxStageApp", "clearAllOnLoginIfNeeded failed", err)
            }
        }
    }

    val firestoreDatabaseId = remember(context) {
        context.getString(R.string.firestore_database_id)
    }

    val mainViewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val db = runCatching { resolveFirestoreInstance(context, firestoreDatabaseId) }
                    .getOrElse { FirebaseFirestore.getInstance() }
                val pendingPolicyVersion = PolicyAcceptancePrefs.getPendingAcceptanceVersion(context)
                MainViewModel(
                    repository = VoxStageRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = initialDisplayName,
                    initialEmail = initialEmail,
                    initialEmailVerified = initialEmailVerified,
                    initialAcceptedPolicyVersion = pendingPolicyVersion,
                    onAcceptedPolicyPersisted = {
                        PolicyAcceptancePrefs.clearPendingAcceptance(context)
                    }
                )
            }
        }
    )

    val state = rememberVoxAppState(
        mainViewModel = mainViewModel,
        currentUserId = currentUserId,
        initialDisplayName = initialDisplayName,
        initialEmail = initialEmail,
        initialEmailVerified = initialEmailVerified,
        firestoreDatabaseId = firestoreDatabaseId,
        pendingDmThreadId = pendingDmThreadId,
        onConsumePendingDmThread = onConsumePendingDmThread,
        pendingUserProfileId = pendingUserProfileId,
        onConsumePendingUserProfile = onConsumePendingUserProfile,
        pendingRoomId = pendingRoomId,
        onConsumePendingRoom = onConsumePendingRoom,
        pendingAddUserPttThreadId = pendingAddUserPttThreadId,
        onConsumePendingAddUserPttThread = onConsumePendingAddUserPttThread,
        pendingAddUserVoiceCallThreadId = pendingAddUserVoiceCallThreadId,
        onConsumePendingAddUserVoiceCallThread = onConsumePendingAddUserVoiceCallThread,
        pendingAcceptVoiceCallThreadId = pendingAcceptVoiceCallThreadId,
        onConsumePendingAcceptVoiceCallThread = onConsumePendingAcceptVoiceCallThread,
        pendingAcceptLivePttInviteThreadId = pendingAcceptLivePttInviteThreadId,
        onConsumePendingAcceptLivePttInviteThread = onConsumePendingAcceptLivePttInviteThread,
        isInPipMode = isInPipMode,
        onEnterPipMode = onEnterPipMode,
        onRequestAdminRelogin = onRequestAdminRelogin
    )

    VoxAppSideEffects(state = state)

    val allLiveRoomsForStaffQuick = (state.publicRoomsState as? UiState.Success)?.data.orEmpty()
    val staffUserQuickController = rememberStaffUserQuickController(
        staffCapabilities = state.staffCapabilities,
        currentUserId = currentUserId,
        isAppOwner = state.isAppOwner,
        allUsers = state.allUsers,
        directoryEntries = state.directoryEntries,
        staffRoles = state.staffRoles,
        moderationFiles = state.allModerationFiles,
        liveRooms = allLiveRoomsForStaffQuick,
        businessUserIds = state.businessUserIds,
        onObserveUserFileNotes = mainViewModel::observeUserFileNotes,
        onAddStaffNoteToUserFile = { uid, name, text, onSaved ->
            mainViewModel.addStaffNoteToUserFile(targetUserId = uid, targetName = name, noteText = text, onSaved = onSaved)
        },
        onUpdateUserFileNote = mainViewModel::updateUserFileNote,
        onDeleteUserFileNote = mainViewModel::deleteUserFileNote,
        onResolveInvestigation = mainViewModel::resolveUserInvestigation,
        onLoadUserProfile = mainViewModel::fetchUserProfileOnce,
        onAdminEditUser = mainViewModel::adminEditUser,
        onSetUserStaffTier = mainViewModel::setUserStaffTier,
        onSuspendUser = mainViewModel::suspendUser,
        onAdminRemoveUserSuspension = { targetUid, targetName ->
            mainViewModel.adminRemoveUserSuspension(targetUserId = targetUid, targetName = targetName)
        },
        onUpdateUserFeatureRestrictions = mainViewModel::updateUserFeatureRestrictions,
        onToggleMessagingDisabled = { uid, name, disabled -> mainViewModel.setUserMessagingDisabled(uid, name, disabled) },
        onSendDirectAlert = mainViewModel::sendDirectAlert,
        onSendUserToRoom = mainViewModel::sendUserToRoom,
        onSendUserToSupportChat = mainViewModel::sendUserToSupportChat,
        onAdminRevokeBusinessAccount = mainViewModel::adminRevokeBusinessAccount,
        onSubmitSupportSuspensionRequest = { uid, name, reason, onSubmitted ->
            mainViewModel.submitSupportSuspensionRequest(targetUserId = uid, targetName = name, reason = reason, onSubmitted = onSubmitted)
        },
        onSubmitBusinessApprovalRequest = { uid, name, action, reason, onSubmitted ->
            mainViewModel.submitSupportSuspensionRequest(
                targetUserId = uid,
                targetName = name,
                reason = reason,
                requestType = action.requestType,
                isBusinessAccount = true,
                onSubmitted = onSubmitted
            )
        },
        onLiftPttSuspension = { uid, name -> mainViewModel.liftPttSuspension(targetUserId = uid, targetName = name) },
        onSuspendUserPtt24h = { uid, name, reason -> mainViewModel.suspendUserPtt24h(targetUserId = uid, targetName = name, reason = reason) },
        onGrantAppPerk = mainViewModel::grantAppPerk,
        onReportOwnerTamperAttempt = mainViewModel::reportAppOwnerProtectionAttempt,
        onForceDisconnectUserSessions = mainViewModel::forceDisconnectUserSessions,
        onLoadAdminUserHistory = mainViewModel::loadAdminUserHistoryBundle,
        onLoadActivityLimitPeek = mainViewModel::loadUserActivityLimitPeek,
        onLoadUserCurrentSessions = mainViewModel::loadUserCurrentSessions,
        onStartInvisiblePttListenIn = { threadId, title ->
            mainViewModel.startOwnerInvisiblePttListenIn(context = context, threadId = threadId, title = title)
        },
        onLoadUserDirectThreadsInvisible = mainViewModel::loadUserDirectThreadsInvisible,
        onLoadDirectThreadMessagesInvisible = mainViewModel::loadDirectThreadMessagesInvisible,
        blockedUserIds = state.userProfile?.blockedUserIds.orEmpty(),
        onBlockUser = { uid, name -> mainViewModel.blockContact(uid, name) },
        onUnblockUser = { uid, name -> mainViewModel.unblockUser(uid, name) },
        onAdminSetUserUsernameColor = mainViewModel::adminSetUserUsernameColor
    )

    val miniUserPostsController = remember(state) { MiniUserPostsController { target -> state.miniUserPostsTarget = target } }
    val miniUserPhotosController = remember(state) { MiniUserPhotosController { target -> state.miniUserPhotosTarget = target } }
    val minutePackGiftController = remember(state.userProfile, state.realStaffCapabilities.isAdmin, state.nowClockMs) {
        MinutePackGiftController { target ->
            if (!state.realStaffCapabilities.isAdmin) {
                state.userProfile?.featureRestrictionNotice(RestrictableFeature.GIFTING, state.nowClockMs)?.let { notice ->
                    state.scope.launch { state.snackbarHostState.showTopMessage(notice) }
                    return@MinutePackGiftController
                }
            }
            state.giftMinutePackTarget = target
            state.giftMinutePackInitialPack = MinutePackType.PTT_100
            state.showGiftMinutePackDialog = true
        }
    }
    val profileViewRecorder = remember(mainViewModel) {
        ProfileViewRecorder { targetUid -> mainViewModel.recordProfileViewIfNeeded(targetUid) }
    }
    val directoryEntryObserver = remember(mainViewModel) {
        DirectoryEntryObserver { targetUid -> mainViewModel.observeDirectoryEntry(targetUid) }
    }
    val contentViewRecorder = remember(mainViewModel) {
        object : ContentViewRecorder {
            override fun recordPostView(postId: String) = mainViewModel.recordPostViewIfNeeded(postId)
            override fun recordReelView(reelId: String) = mainViewModel.recordReelViewIfNeeded(reelId)
        }
    }

    val liveDisplayNamesByUserId by LiveDisplayNameRegistry.namesFlow.collectAsStateWithLifecycle()
    val disguisedAdminUserIds by LiveDisplayNameRegistry.disguisedAdminIdsFlow.collectAsStateWithLifecycle()
    val effectiveStaffTiersByUserId by LiveDisplayNameRegistry.effectiveTiersFlow.collectAsStateWithLifecycle()

    CompositionLocalProvider(
        LocalProUserIds provides state.proUserIds,
        LocalBusinessUserIds provides state.businessUserIds,
        LocalViewerIsStaff provides state.staffCapabilities.isStaff,
        LocalOpenReportedUserIds provides state.openReportedUserIds,
        LocalOpenSafetyReportsByUserId provides state.openSafetyReportsByUserId,
        LocalLiveDisplayNamesByUserId provides liveDisplayNamesByUserId,
        LocalDisguisedAdminUserIds provides disguisedAdminUserIds,
        LocalEffectiveStaffTiersByUserId provides effectiveStaffTiersByUserId,
        LocalSpotlightFrameByUserId provides state.activeSpotlightFramesByUserId,
        LocalCustomNameColors provides state.customNameColorsByUserId,
        LocalVipBadgeUserIds provides state.vipBadgeUserIds,
        LocalMinutePackGiftController provides minutePackGiftController,
        LocalMiniUserPostsController provides miniUserPostsController,
        LocalMiniUserPhotosController provides miniUserPhotosController,
        LocalProfileViewRecorder provides profileViewRecorder,
        LocalDirectoryEntryObserver provides directoryEntryObserver,
        LocalContentViewRecorder provides contentViewRecorder,
        LocalStaffUserQuickActions provides staffUserQuickController,
        LocalGlobalChatNotice provides GlobalChatNoticeState(
            notice = state.globalChatNotice,
            dismissedPublishedAtMillis = state.dismissedGlobalNoticeAtMillis,
            viewerCanClear = state.staffCapabilities.isAdmin,
            onDismissLocally = { state.dismissedGlobalNoticeAtMillis = it },
            onClearGlobally = { mainViewModel.clearGlobalChatNotice() }
        )
    ) {
        VoxStageTheme(
            darkTheme = state.effectiveDarkTheme,
            themeOption = state.activeAppTheme,
            equippedPttTheme = if (state.usePttAccentOverride) state.userProfile?.equippedPttThemeOrNull() else null,
            appLayoutOption = state.activeAppLayout,
            forceDarkStatusBarBackground = state.currentRoute == ROUTE_REELS
        ) {
            state.pttSpamAlertDialogEvent?.let { spamEvent ->
                AlertDialog(
                    onDismissRequest = { state.pttSpamAlertDialogEvent = null },
                    icon = {
                        Icon(
                            imageVector = if (spamEvent.isSuspended) Icons.Rounded.MicOff else Icons.Rounded.Warning,
                            contentDescription = spamEvent.title,
                            tint = if (spamEvent.isSuspended) LiveCoral else ModAmber
                        )
                    },
                    title = { Text(text = spamEvent.title, fontWeight = FontWeight.ExtraBold) },
                    text = { Text(text = spamEvent.message, style = MaterialTheme.typography.bodyMedium) },
                    confirmButton = {
                        Button(
                            onClick = { state.pttSpamAlertDialogEvent = null },
                            modifier = Modifier.testTag("ptt_spam_alert_ok_button")
                        ) {
                            Text("Understood")
                        }
                    }
                )
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isFullBleedReelsRoute = state.currentRoute == ROUTE_REELS
                val isWideViewport = maxWidth >= 600.dp
                val useSideRail = state.showTopNav && (isWideViewport || state.activeAppLayout == AppLayoutOption.SIDE_RAIL)
                val useRightSideRail = state.showTopNav && !isWideViewport && state.activeAppLayout == AppLayoutOption.RIGHT_RAIL
                val useTopTabs = state.showTopNav && !isWideViewport && state.activeAppLayout == AppLayoutOption.TOP_SWITCHER && !isFullBleedReelsRoute
                val useBottomNav = state.showTopNav && !isFullBleedReelsRoute && !useSideRail && !useRightSideRail && !useTopTabs

                val activeNavDestinations = remember(
                    state.appConfig,
                    state.userHiddenNavTabs,
                    state.allowVipProTabHiding
                ) {
                    val personalHidden = if (state.allowVipProTabHiding) state.userHiddenNavTabs else emptySet()
                    val filtered = topDestinations.filter { dest ->
                        val tabKey = when (dest.route) {
                            ROUTE_CHATS -> AppConfig.TAB_CHATS
                            ROUTE_DISCOVER_USERS -> AppConfig.TAB_DISCOVER
                            ROUTE_REELS -> AppConfig.TAB_REELS
                            ROUTE_DISCOVER -> AppConfig.TAB_ROOMS
                            ROUTE_PROFILE -> AppConfig.TAB_PROFILE
                            else -> ""
                        }
                        val hiddenByApp = tabKey.isNotEmpty() && state.appConfig.isTabHidden(tabKey)
                        val hiddenByVipUser = tabKey in com.example.ui.theme.AppLayoutPreferences.HIDEABLE_VIP_TABS &&
                            tabKey in personalHidden
                        !hiddenByApp && !hiddenByVipUser
                    }
                    filtered.ifEmpty { listOf(topDestinations.first()) }
                }
                val showCreateReelNavButton = !state.isSubAccount && !state.isBusinessAccount
                val createReelInsertIndex = activeNavDestinations.size / 2

                LaunchedEffect(state.currentRoute, activeNavDestinations, state.isSubAccount, state.isBusinessAccount) {
                    if (!state.isSubAccount && !state.isBusinessAccount) {
                        val isStandardTabRoute = topDestinations.any { it.route == state.currentRoute }
                        val isStillVisible = activeNavDestinations.any { it.route == state.currentRoute }
                        if (isStandardTabRoute && !isStillVisible) {
                            state.navigateToTopTab(activeNavDestinations.first().route)
                        }
                    }
                }

                fun navBadgeCountFor(dest: TopDestination): Int = when (dest.route) {
                    ROUTE_CHATS -> state.unreadChatsCount
                    ROUTE_DISCOVER_USERS -> state.incomingRequestsCount
                    else -> 0
                }

                fun isNavDestSelected(dest: TopDestination): Boolean = state.currentRoute == dest.route ||
                    (!state.isSubAccount && !state.isBusinessAccount && dest.route == ROUTE_DISCOVER_USERS && state.currentRoute == ROUTE_FRIENDS)

                val isFullBleedDmRoute = state.currentRoute == ROUTE_DM
                val isFullBleedRoute = isFullBleedDmRoute || isFullBleedReelsRoute
                Scaffold(
                    containerColor = if (isFullBleedReelsRoute) Color.Black else MaterialTheme.colorScheme.background,
                    contentWindowInsets = if (isFullBleedRoute) {
                        WindowInsets(0, 0, 0, 0)
                    } else {
                        ScaffoldDefaults.contentWindowInsets
                    },
                    topBar = {
                        if (useTopTabs) {
                            VoxAppTopSwitcherBar(
                                destinations = activeNavDestinations,
                                showCreateReelButton = showCreateReelNavButton,
                                createReelInsertIndex = createReelInsertIndex,
                                isSelected = ::isNavDestSelected,
                                badgeCountFor = ::navBadgeCountFor,
                                onSelect = { state.navigateToTopTab(it.route) },
                                onCreatePost = { state.openGlobalCreateHub(QuickCreateMode.POST) }
                            )
                        }
                    },
                    bottomBar = {
                        if (useBottomNav) {
                            VoxAppBottomNavBar(
                                activeAppLayout = state.activeAppLayout,
                                destinations = activeNavDestinations,
                                showCreateReelButton = showCreateReelNavButton,
                                createReelInsertIndex = createReelInsertIndex,
                                isSelected = ::isNavDestSelected,
                                badgeCountFor = ::navBadgeCountFor,
                                onSelect = { state.navigateToTopTab(it.route) },
                                onCreatePost = { state.openGlobalCreateHub(QuickCreateMode.POST) }
                            )
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useSideRail) {
                            if (isWideViewport) {
                                VoxAppWideSideRail(
                                    destinations = activeNavDestinations,
                                    showCreateReelButton = showCreateReelNavButton,
                                    createReelInsertIndex = createReelInsertIndex,
                                    isSelected = ::isNavDestSelected,
                                    badgeCountFor = ::navBadgeCountFor,
                                    onSelect = { state.navigateToTopTab(it.route) },
                                    onCreatePost = { state.openGlobalCreateHub(QuickCreateMode.POST) }
                                )
                            } else {
                                CompactPhoneSideRail(
                                    destinations = activeNavDestinations,
                                    isSelected = ::isNavDestSelected,
                                    badgeCountFor = ::navBadgeCountFor,
                                    onSelect = { state.navigateToTopTab(it.route) },
                                    dividerOnEnd = true,
                                    onCreateReel = if (showCreateReelNavButton) {
                                        { state.openGlobalCreateHub(QuickCreateMode.POST) }
                                    } else null,
                                    modifier = Modifier.testTag("side_rail_nav_bar")
                                )
                            }
                        }

                        VoxAppNavHost(
                            state = state,
                            modifier = Modifier.weight(1f)
                        )

                        if (useRightSideRail) {
                            CompactPhoneSideRail(
                                destinations = activeNavDestinations,
                                isSelected = ::isNavDestSelected,
                                badgeCountFor = ::navBadgeCountFor,
                                onSelect = { state.navigateToTopTab(it.route) },
                                dividerOnEnd = false,
                                onCreateReel = if (showCreateReelNavButton) {
                                    { state.openGlobalCreateHub(QuickCreateMode.POST) }
                                } else null,
                                modifier = Modifier.testTag("right_side_rail_nav_bar")
                            )
                        }
                    }
                }

                VoxAppGlobalOverlays(
                    state = state,
                    showCreateReelNavButton = showCreateReelNavButton,
                    staffUserQuickController = staffUserQuickController,
                    disguisedAdminUserIds = disguisedAdminUserIds,
                    effectiveStaffTiersByUserId = effectiveStaffTiersByUserId
                )
            }
        }
    }
}
