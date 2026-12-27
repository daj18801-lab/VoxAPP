package com.example

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.SubAccountLoginPrefs
import com.example.billing.PlayBillingEvent
import com.example.data.AlertSeverity
import com.example.data.DirectThread
import com.example.data.ProTier
import com.example.data.Reel
import com.example.data.RestrictableFeature
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VoxStageRepository
import com.example.media.ActiveRoomSessionManager
import com.example.media.AppConnectionShutdownManager
import com.example.media.CallRingtoneEngine
import com.example.media.FloatingVideoSourceType
import com.example.media.GlobalFloatingVideoManager
import com.example.media.LivePttSessionManager
import com.example.media.PrivateVoiceCallSessionManager
import com.example.media.ReelVideoHelper
import com.example.notifications.DirectMessageNotificationHelper
import com.example.notifications.DirectMessageNotificationPrefs
import com.example.notifications.DirectMessageSyncWorker
import com.example.notifications.IncomingInvitePopupEvent
import com.example.notifications.PresenceCoordinator
import com.example.security.DeviceBanManager
import com.example.security.DeviceIdHelper
import com.example.ui.components.showTopMessage
import com.example.ui.theme.AppLayoutPreferences
import com.example.ui.theme.AppThemePreferences
import com.example.viewmodel.DmVideoJoinMode
import com.example.viewmodel.PendingDmVideoJoinRequest
import com.example.viewmodel.PendingDmVideoJoinStore
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun VoxAppSideEffects(state: VoxAppState) {
    VoxAppCoreAndBillingEffects(state)
    VoxAppAlertsAndDirectoryEffects(state)
    VoxAppPresenceAndSecurityEffects(state)
    VoxAppPttAndCallEffects(state)
    VoxAppMediaLaunchersAndRoutingEffects(state)
}

@Composable
private fun VoxAppCoreAndBillingEffects(state: VoxAppState) {
    val context = state.context
    val currentUserId = state.currentUserId
    val mainViewModel = state.mainViewModel

    LaunchedEffect(currentUserId) {
        state.scope.launch(Dispatchers.IO) {
            runCatching {
                AppConnectionShutdownManager.clearAllOnLoginIfNeeded(
                    context.applicationContext,
                    currentUserId
                )
            }.onFailure { err ->
                Log.e("VoxAppSideEffects", "clearAllOnLoginIfNeeded failed", err)
            }
        }
        if (currentUserId.isNotBlank()) {
            com.example.media.VoiceNoteAutoPlayManager.loadForUser(context, currentUserId)
        } else {
            com.example.media.VoiceNoteAutoPlayManager.clearSession()
        }
    }

    LaunchedEffect(state.isDndActive) {
        com.example.media.VoiceNoteAutoPlayManager.setUserDndEnabled(state.isDndActive)
    }

    DisposableEffect(state.playBillingManager) {
        try {
            state.playBillingManager.startConnection()
        } catch (t: Throwable) {
            Log.e("VoxAppSideEffects", "PlayBilling startConnection failed", t)
        }
        onDispose {
            try {
                state.playBillingManager.endConnection()
            } catch (t: Throwable) {
                Log.e("VoxAppSideEffects", "PlayBilling endConnection failed", t)
            }
        }
    }

    LaunchedEffect(Unit) {
        AppThemePreferences.ensureLoaded(context)
        AppLayoutPreferences.ensureLoaded(context)
        com.example.ui.theme.DisplayScalePreferences.ensureLoaded(context)
    }

    val profileHiddenNavTabs = state.userProfile?.hiddenNavTabs.orEmpty()
    LaunchedEffect(state.currentUserId, profileHiddenNavTabs) {
        AppLayoutPreferences.ensureHiddenTabsLoaded(context, state.currentUserId)
        AppLayoutPreferences.syncHiddenTabsFromProfile(context, state.currentUserId, profileHiddenNavTabs)
    }

    val appConfig = state.appConfig
    LaunchedEffect(appConfig.globalVipProUntilMillis, appConfig.globalVipProNote) {
        com.example.data.GlobalVipProEventState.updateFromConfig(appConfig)
        val remainingMs = appConfig.globalVipProUntilMillis - System.currentTimeMillis()
        if (remainingMs > 0L) {
            delay(remainingMs + 300L)
            state.globalVipProExpiryTick += 1
        }
    }

    val activeAppTheme = state.activeAppTheme
    val activeAppLayout = state.activeAppLayout
    LaunchedEffect(activeAppTheme) {
        AppThemePreferences.setResolvedThemeCache(context, activeAppTheme)
    }
    LaunchedEffect(activeAppLayout) {
        AppLayoutPreferences.setResolvedLayoutCache(context, activeAppLayout)
    }

    val effectiveDarkTheme = state.effectiveDarkTheme
    LaunchedEffect(effectiveDarkTheme) {
        runCatching {
            (context as? ComponentActivity)?.enableEdgeToEdge(
                statusBarStyle = if (!effectiveDarkTheme) {
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                },
                navigationBarStyle = if (!effectiveDarkTheme) {
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                }
            )
        }
    }

    LaunchedEffect(currentUserId, state.realUserProfile?.userId) {
        SubAccountLoginPrefs.clearAll(context)
        state.activePendingBizReg = null
    }

    LaunchedEffect(
        currentUserId,
        state.userProfile,
        state.staffCapabilities.tier,
        state.isGlobalVipProEventActive
    ) {
        val unlocked = state.userProfile?.isProActive(state.staffCapabilities.tier) == true
        DirectMessageNotificationPrefs.setLockScreenCustomBgUnlocked(context, unlocked)
        val layoutsUnlocked = state.userProfile?.canCustomizeLockScreenLayout(state.staffCapabilities.tier)
            ?: state.staffCapabilities.isStaff
        DirectMessageNotificationPrefs.setLockScreenLayoutsUnlocked(context, layoutsUnlocked)
        com.example.media.UsageQuotaManager.syncFromProfile(
            userId = currentUserId,
            profile = state.userProfile,
            staffTier = state.staffCapabilities.tier
        )
    }

    LaunchedEffect(currentUserId, state.isNewAccountSession) {
        if (state.dismissedQuickPermissionsThisSession) return@LaunchedEffect
        val hasMic = runCatching {
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        val hasVideo = runCatching {
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        val hasOverlay = Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
            runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)
        val hasFloatingReady = hasOverlay && DirectMessageNotificationPrefs.isFloatingPttEnabled(context)
        if (!hasMic || !hasVideo) {
            state.showNewUserPermissionsSetup = true
        } else if (state.isNewAccountSession &&
            !hasFloatingReady &&
            !com.example.ui.components.VoxQuickStartPrefs.hasCompletedQuickPermissionsSetup(context, currentUserId)
        ) {
            state.showNewUserPermissionsSetup = true
        }
    }

    LaunchedEffect(state.showNewUserPermissionsSetup) {
        if (state.showNewUserPermissionsSetup) {
            DirectMessageNotificationPrefs.setPromptedOverlayOnFirstOpen(context, true)
        }
    }

    val recentlyVerifiedPlaySubIds = remember { mutableSetOf<String>() }
    LaunchedEffect(state.playBillingManager) {
        state.playBillingManager.events.collect { event ->
            when (event) {
                is PlayBillingEvent.PurchaseVerifiedAndConsumed -> {
                    mainViewModel.buyPoints(
                        pointsToBuy = event.points,
                        playOrderId = event.orderId,
                        playProductId = event.productId
                    )
                }
                is PlayBillingEvent.ProSubscriptionVerified -> {
                    recentlyVerifiedPlaySubIds.add(event.productId)
                    val purchasedTier = ProTier.fromProductId(event.productId)
                    mainViewModel.activateProMembership(
                        paidWithPoints = false,
                        playOrderId = event.orderId,
                        playProductId = event.productId,
                        targetTier = purchasedTier
                    )
                    if (purchasedTier == ProTier.BUSINESS) {
                        val bizReg = state.activePendingBizReg
                            ?: SubAccountLoginPrefs.getPendingBusinessRegistration(context)
                        if (bizReg != null) {
                            if (bizReg.companyCode.isNotBlank() && bizReg.pin.isNotBlank()) {
                                mainViewModel.saveCompanyCodeAndPin(
                                    companyName = bizReg.companyName.ifBlank {
                                        "${state.userProfile?.displayName ?: state.initialDisplayName} Team"
                                    },
                                    companyCodeInput = bizReg.companyCode,
                                    pinInput = bizReg.pin,
                                    ownerEmail = bizReg.businessEmail.ifBlank { state.initialEmail }
                                )
                            }
                            SubAccountLoginPrefs.clearPendingBusinessRegistration(context)
                            state.activePendingBizReg = null
                        }
                    }
                }
                is PlayBillingEvent.ActivePlaySubscriptionsSnapshot -> {
                    val profile = state.userProfile
                    val nowMs = System.currentTimeMillis()
                    val trackedProduct = profile?.lastPlaySubProductId.orEmpty().trim()
                    if (profile != null &&
                        !state.staffCapabilities.isStaff &&
                        !profile.proLifetime &&
                        profile.proMember &&
                        profile.proExpiresAtMillis > nowMs + 60_000L &&
                        trackedProduct.isNotBlank() &&
                        trackedProduct !in event.activeProductIds &&
                        trackedProduct !in recentlyVerifiedPlaySubIds &&
                        !profile.refundAbuseFlagged
                    ) {
                        mainViewModel.onGooglePlaySubscriptionRevoked(
                            revokedProductId = trackedProduct,
                            revokedOrderId = profile.lastPlaySubOrderId
                        )
                    }
                }
                is PlayBillingEvent.MinutePackVerifiedAndConsumed -> {
                    val recipientId = event.recipientUserId
                    if (!recipientId.isNullOrBlank()) {
                        mainViewModel.giftMinutePackToUser(
                            targetUserId = recipientId,
                            targetName = event.recipientDisplayName?.ifBlank { "Member" } ?: "Member",
                            pack = event.pack,
                            playOrderId = event.orderId,
                            playProductId = event.productId
                        )
                    } else {
                        mainViewModel.purchaseMinutePack(
                            pack = event.pack,
                            playOrderId = event.orderId,
                            playProductId = event.productId
                        )
                    }
                }
                is PlayBillingEvent.Message -> {
                    state.snackbarHostState.showTopMessage(event.text)
                }
            }
        }
    }
}

@Composable
private fun VoxAppAlertsAndDirectoryEffects(state: VoxAppState) {
    val context = state.context
    val currentUserId = state.currentUserId
    val mainViewModel = state.mainViewModel
    val latestIsDndActive by rememberUpdatedState(state.isDndActive)

    // Move LiveDisplayNameRegistry updates OUT of composition into LaunchedEffect
    // so mutating its StateFlows never triggers synchronous nested recompositions.
    LaunchedEffect(
        state.directoryEntries,
        state.realUserProfile,
        state.userProfile,
        state.allUsers,
        state.realStaffCapabilities.tier,
        state.staffRoles
    ) {
        com.example.data.LiveDisplayNameRegistry.updateFromDirectory(
            directoryEntries = state.directoryEntries,
            currentUserProfile = state.realUserProfile ?: state.userProfile,
            allUsers = state.allUsers,
            currentUserRealTier = state.realStaffCapabilities.tier,
            staffRoles = state.staffRoles
        )
    }

    LaunchedEffect(state.proUserIds, state.vipBadgeUserIds, state.customNameColorsByUserId) {
        com.example.data.LiveDisplayNameRegistry.updateVisualIdentity(
            proUserIds = state.proUserIds,
            vipBadgeUserIds = state.vipBadgeUserIds,
            customNameColors = state.customNameColorsByUserId
        )
    }

    val nextPendingUserAlert = remember(
        state.unreadAlerts,
        state.dismissedNonUrgentAlertKeys,
        state.isDndActive,
        state.installNotifBaselineMs
    ) {
        state.unreadAlerts.firstOrNull { alert ->
            val key = "${alert.id}_${alert.updatedAt?.seconds ?: 0L}"
            val isUrgent = alert.severityEnum() == AlertSeverity.URGENT
            val alertTs = (alert.updatedAt ?: alert.createdAt)?.toDate()?.time ?: 0L
            val isPreInstallHistorical = !isUrgent && alertTs > 0L && alertTs < (state.installNotifBaselineMs - 60_000L)
            if (isPreInstallHistorical) false
            else if (state.isDndActive && !isUrgent) false
            else key !in state.dismissedNonUrgentAlertKeys
        }
    }
    LaunchedEffect(nextPendingUserAlert?.id, nextPendingUserAlert?.updatedAt, state.activePopupAlert?.id) {
        if (state.activePopupAlert == null && nextPendingUserAlert != null) {
            state.activePopupAlert = nextPendingUserAlert
            val bellAlertId = "user_alert_${nextPendingUserAlert.id}_${nextPendingUserAlert.updatedAt?.seconds ?: 0L}"
            runCatching {
                DirectMessageNotificationHelper.recordBellNotification(
                    context = context,
                    currentUserId = currentUserId,
                    event = com.example.notifications.PostActivityNotificationEvent(
                        id = bellAlertId,
                        postId = "",
                        actorId = nextPendingUserAlert.senderId,
                        actorName = nextPendingUserAlert.senderName.ifBlank { "VOX" },
                        title = nextPendingUserAlert.title.ifBlank { "VOX Alert" },
                        body = nextPendingUserAlert.message,
                        badgeEmoji = "🔔",
                        isPicture = false,
                        timestampMillis = nextPendingUserAlert.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                    ),
                    emitForegroundEvent = false
                )
                DirectMessageNotificationHelper.markBellNotificationsSeen(context, currentUserId, listOf(bellAlertId))
            }
            if (nextPendingUserAlert.severityEnum() != AlertSeverity.URGENT) {
                val key = "${nextPendingUserAlert.id}_${nextPendingUserAlert.updatedAt?.seconds ?: 0L}"
                runCatching {
                    DirectMessageNotificationPrefs.markNonUrgentAlertDismissed(context, currentUserId, key)
                }
                state.dismissedNonUrgentAlertKeys = state.dismissedNonUrgentAlertKeys + key
                if (nextPendingUserAlert.id.isNotBlank()) {
                    mainViewModel.acknowledgeAlert(nextPendingUserAlert.id)
                }
            }
        }
    }
    LaunchedEffect(state.unreadAlerts) {
        val current = state.activePopupAlert
        if (current != null && state.unreadAlerts.none { it.id == current.id }) {
            state.activePopupAlert = null
        }
    }

    val nextUnreadAppBroadcast = remember(
        state.appBroadcasts,
        state.dismissedBroadcastIds,
        state.isDndActive,
        state.installNotifBaselineMs
    ) {
        state.appBroadcasts.firstOrNull {
            val broadcastTs = it.createdAt?.toDate()?.time ?: 0L
            val isPreInstallHistorical = broadcastTs > 0L && broadcastTs < (state.installNotifBaselineMs - 60_000L)
            it.id.isNotBlank() &&
                !isPreInstallHistorical &&
                it.id !in state.dismissedBroadcastIds &&
                (!state.isDndActive || it.severityEnum() == AlertSeverity.URGENT)
        }
    }
    LaunchedEffect(state.activePopupAlert?.id, nextUnreadAppBroadcast?.id, state.activePopupBroadcast?.id) {
        if (state.activePopupAlert == null && state.activePopupBroadcast == null && nextUnreadAppBroadcast != null) {
            state.activePopupBroadcast = nextUnreadAppBroadcast
            val bellBroadcastId = "app_broadcast_${nextUnreadAppBroadcast.id}"
            runCatching {
                DirectMessageNotificationHelper.recordBellNotification(
                    context = context,
                    currentUserId = currentUserId,
                    event = com.example.notifications.PostActivityNotificationEvent(
                        id = bellBroadcastId,
                        postId = "",
                        actorId = nextUnreadAppBroadcast.senderId,
                        actorName = nextUnreadAppBroadcast.senderName.ifBlank { "VOX Announcement" },
                        title = nextUnreadAppBroadcast.title.ifBlank { "VOX Broadcast" },
                        body = nextUnreadAppBroadcast.message,
                        badgeEmoji = "📣",
                        isPicture = false,
                        timestampMillis = nextUnreadAppBroadcast.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                    ),
                    emitForegroundEvent = false
                )
                DirectMessageNotificationHelper.markBellNotificationsSeen(context, currentUserId, listOf(bellBroadcastId))
            }
            if (nextUnreadAppBroadcast.severityEnum() != AlertSeverity.URGENT) {
                runCatching {
                    DirectMessageNotificationPrefs.markBroadcastDismissed(context, currentUserId, nextUnreadAppBroadcast.id)
                }
                state.dismissedBroadcastIds = state.dismissedBroadcastIds + nextUnreadAppBroadcast.id
            }
        }
    }

    LaunchedEffect(state.adminNotifications, state.unreadAlerts, state.isAppOwner, currentUserId) {
        if (!state.isAppOwner || currentUserId.isBlank()) return@LaunchedEffect
        runCatching {
            state.adminNotifications
                .filter {
                    !it.read && it.id.isNotBlank() &&
                        it.typeEnum() == com.example.data.AdminNotificationType.OWNER_PROTECTION_ALERT
                }
                .forEach { notif ->
                    DirectMessageNotificationHelper.showOwnerProtectionNotification(
                        context = context,
                        ownerUserId = currentUserId,
                        alertId = "admin_${notif.id}",
                        title = notif.title,
                        message = notif.message,
                        createdAtMillis = (notif.createdAt ?: notif.updatedAt)?.toDate()?.time ?: 0L
                    )
                }
            state.unreadAlerts
                .filter { it.id.isNotBlank() && it.title.equals("App Owner Protection Alert", ignoreCase = true) }
                .forEach { alert ->
                    DirectMessageNotificationHelper.showOwnerProtectionNotification(
                        context = context,
                        ownerUserId = currentUserId,
                        alertId = "alert_${alert.id}",
                        title = alert.title,
                        message = alert.message,
                        createdAtMillis = (alert.createdAt ?: alert.updatedAt)?.toDate()?.time ?: 0L
                    )
                }
        }.onFailure { err ->
            Log.w("VoxAppSideEffects", "Owner protection notification check failed", err)
        }
    }

    LaunchedEffect(state.visibleAdminNotifications, state.staffCapabilities.isAdmin, currentUserId) {
        if (!state.staffCapabilities.isAdmin || currentUserId.isBlank()) return@LaunchedEffect
        runCatching {
            state.visibleAdminNotifications
                .filter {
                    !it.read && it.id.isNotBlank() && it.typeEnum() in setOf(
                        com.example.data.AdminNotificationType.STAFF_ADMIN_ESCALATION,
                        com.example.data.AdminNotificationType.STAFF_BAN_REQUEST,
                        com.example.data.AdminNotificationType.DM_HELP_REQUEST,
                        com.example.data.AdminNotificationType.MEMBERSHIP_FREQUENT_CANCEL,
                        com.example.data.AdminNotificationType.PLAY_REFUND_CHARGEBACK_CLAWBACK
                    )
                }
                .forEach { notif ->
                    DirectMessageNotificationHelper.showAdminEscalationNotification(
                        context = context,
                        adminUserId = currentUserId,
                        notifDocId = notif.id,
                        title = notif.title,
                        message = notif.message,
                        createdAtMillis = (notif.createdAt ?: notif.updatedAt)?.toDate()?.time ?: 0L
                    )
                }
        }.onFailure { err ->
            Log.w("VoxAppSideEffects", "Admin escalation notification check failed", err)
        }
    }

    LaunchedEffect(state.businessHelpThreads, state.staffCapabilities.isStaff, currentUserId) {
        if (!state.staffCapabilities.isStaff || currentUserId.isBlank()) return@LaunchedEffect
        runCatching {
            state.businessHelpThreads
                .filter { it.staffHelpRequested && it.id.isNotBlank() && it.lastMessageSenderId != currentUserId }
                .forEach { helpThread ->
                    val isAdminReq = helpThread.isAdminEscalationRequested()
                    if (isAdminReq && !state.staffCapabilities.isAdmin) return@forEach
                    val chatLabel = if (helpThread.isGroup) {
                        helpThread.groupName.ifBlank { "Group DM" }
                    } else {
                        "${helpThread.userAName.ifBlank { "User" }} & ${helpThread.userBName.ifBlank { "User" }}"
                    }
                    val notifKey = "dm_help_${helpThread.id}_${helpThread.staffHelpRequestedAtMillis}"
                    DirectMessageNotificationHelper.showAdminEscalationNotification(
                        context = context,
                        adminUserId = currentUserId,
                        notifDocId = notifKey,
                        title = if (isAdminReq) "Admin Requested in DM ($chatLabel)" else "DM Help Requested ($chatLabel)",
                        message = helpThread.staffHelpReason.ifBlank { "Tap Safety Center to join this DM and assist." },
                        createdAtMillis = helpThread.staffHelpRequestedAtMillis
                    )
                }
        }.onFailure { err ->
            Log.w("VoxAppSideEffects", "Business help DM notification check failed", err)
        }
    }

    val pendingTransfer = state.pendingRoomTransfer
    LaunchedEffect(
        pendingTransfer?.transferType,
        pendingTransfer?.targetRoomId,
        pendingTransfer?.targetThreadId,
        pendingTransfer?.createdAt
    ) {
        val transfer = pendingTransfer ?: return@LaunchedEffect
        val tsKey = transfer.createdAt?.toDate()?.time ?: 0L
        val note = if (transfer.reason.isNotBlank()) " (${transfer.reason})" else ""
        val inviterName = transfer.movedByAdminName.ifBlank { "Someone" }
        val inviteEvent = if (transfer.isSupportDmTransfer() && transfer.targetThreadId.isNotBlank()) {
            val supportLabel = transfer.targetSupportName.ifBlank { "Support" }
            IncomingInvitePopupEvent(
                id = "transfer_dm_${transfer.targetThreadId}_$tsKey",
                isRoomInvite = false,
                title = supportLabel,
                subtitle = "DM Invite",
                body = "$inviterName invited you to chat with $supportLabel$note",
                targetThreadId = transfer.targetThreadId,
                inviterName = inviterName,
                consumesRoomTransfer = true
            )
        } else if (transfer.targetRoomId.isNotBlank()) {
            val roomTitle = transfer.targetRoomTitle.ifBlank { "Chat Room" }
            IncomingInvitePopupEvent(
                id = "transfer_room_${transfer.targetRoomId}_$tsKey",
                isRoomInvite = true,
                title = roomTitle,
                subtitle = "Room Invite",
                body = "$inviterName invited you to join \"$roomTitle\"$note",
                targetRoomId = transfer.targetRoomId,
                inviterName = inviterName,
                consumesRoomTransfer = true
            )
        } else {
            null
        }
        if (inviteEvent != null && state.incomingInvitePopup?.id != inviteEvent.id) {
            state.incomingInvitePopup = inviteEvent
        }
    }

    LaunchedEffect(Unit) {
        DirectMessageNotificationHelper.incomingInviteEvents.collect { invite ->
            if (state.incomingInvitePopup?.id != invite.id) {
                state.incomingInvitePopup = invite
            }
        }
    }
    LaunchedEffect(Unit) {
        DirectMessageNotificationHelper.friendAlertEvents.collect { thread ->
            if (!latestIsDndActive) state.incomingFriendAlertThread = thread
        }
    }
    LaunchedEffect(Unit) {
        DirectMessageNotificationHelper.groupUrgentAlertEvents.collect { thread ->
            state.incomingGroupUrgentAlertThread = thread
        }
    }
    LaunchedEffect(Unit) {
        DirectMessageNotificationHelper.urgentBannerAlertEvents.collect { alert ->
            state.incomingUrgentBannerAlert = alert
        }
    }
    LaunchedEffect(Unit) {
        DirectMessageNotificationHelper.friendOnlineEvents.collect { (_, friendName) ->
            if (!latestIsDndActive) {
                state.snackbarHostState.showTopMessage("$friendName is now online")
            }
        }
    }
    LaunchedEffect(Unit) {
        DirectMessageNotificationHelper.newFollowerEvents.collect { event ->
            if (!latestIsDndActive) {
                state.snackbarHostState.showTopMessage("👤 ${event.title}")
            }
        }
    }
    LaunchedEffect(Unit) {
        LivePttSessionManager.limitReachedEvents.collect { msg ->
            state.snackbarHostState.showTopMessage(msg)
        }
    }
    LaunchedEffect(Unit) {
        LivePttSessionManager.pttSpamAlertEvents.collect { event ->
            state.pttSpamAlertDialogEvent = event
        }
    }
    LaunchedEffect(Unit) {
        com.example.media.UsageQuotaManager.quotaExceededEvents.collect { msg ->
            state.snackbarHostState.showTopMessage(msg)
        }
    }
    LaunchedEffect(Unit) {
        mainViewModel.snackbarEvents.collect { msg ->
            state.snackbarHostState.showTopMessage(msg)
        }
    }
}

@Composable
private fun VoxAppPresenceAndSecurityEffects(state: VoxAppState) {
    val context = state.context
    val currentUserId = state.currentUserId
    val mainViewModel = state.mainViewModel
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                state.canDrawSystemOverlay = Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
                    runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(currentUserId, state.realUserProfile?.appearanceStatus) {
        val loadedStatus = state.realUserProfile?.appearanceStatusEnum() ?: return@LaunchedEffect
        PresenceCoordinator.syncManualStatusFromLoadedProfile(
            context = context,
            uid = currentUserId,
            status = loadedStatus
        )
    }

    LaunchedEffect(currentUserId, state.deviceHash, state.referralDeviceId) {
        mainViewModel.registerDeviceId(state.deviceHash, state.referralDeviceId)
    }

    val pendingInviteCodeFromLink by DeviceIdHelper.pendingInviteCodeFlow.collectAsStateWithLifecycle()
    LaunchedEffect(
        currentUserId,
        state.realUserProfile?.userId,
        state.realUserProfile?.referredByUid,
        state.realUserProfile?.referredByUserId,
        state.referralDeviceId,
        pendingInviteCodeFromLink
    ) {
        val loadedProfile = state.realUserProfile ?: return@LaunchedEffect
        val pendingCode = pendingInviteCodeFromLink ?: DeviceIdHelper.getPendingInviteCode(context)
        if (pendingCode.isNullOrBlank()) return@LaunchedEffect
        val alreadyReferred = !loadedProfile.referredByUid.isNullOrBlank() ||
            loadedProfile.referredByUserId.isNotBlank()
        if (alreadyReferred || loadedProfile.companySubAccount) {
            DeviceIdHelper.clearPendingInviteCode(context)
            return@LaunchedEffect
        }
        DeviceIdHelper.clearPendingInviteCode(context)
        mainViewModel.redeemReferralCode(
            codeInput = pendingCode,
            invitedUserDeviceId = state.referralDeviceId
        )
    }

    LaunchedEffect(
        state.realUserProfile?.globallyBanned,
        state.realStaffCapabilities.isAdmin,
        state.bannedDevice,
        state.deviceHash
    ) {
        val deviceBanRecord = state.bannedDevice
        val realProf = state.realUserProfile
        when {
            !state.realStaffCapabilities.isAdmin && realProf?.globallyBanned == true -> {
                DeviceBanManager.markLocalDeviceBanned(
                    context = context,
                    reason = realProf.suspensionReason.ifBlank { "Account globally banned" }
                )
                mainViewModel.syncSelfDeviceBanIfGloballyBanned(state.deviceHash)
            }
            !state.realStaffCapabilities.isAdmin && deviceBanRecord?.active == true -> {
                DeviceBanManager.markLocalDeviceBanned(
                    context = context,
                    reason = deviceBanRecord.reason.ifBlank { "Device banned from VOX" }
                )
            }
            deviceBanRecord != null && !deviceBanRecord.active && realProf?.globallyBanned != true -> {
                DeviceBanManager.clearLocalDeviceBan(context)
            }
        }
    }

    LaunchedEffect(currentUserId, state.deviceHash, state.myModerationFile?.reportCount, state.realStaffCapabilities.isAdmin) {
        val reports = state.myModerationFile?.reportCount ?: 0
        if (!state.realStaffCapabilities.isAdmin && reports > 0) {
            mainViewModel.syncReportedDeviceFlagIfNeeded(state.deviceHash, reports)
        }
    }

    LaunchedEffect(
        currentUserId,
        state.deviceHash,
        state.bannedDevice,
        state.realStaffCapabilities.isStaff,
        state.userProfile?.displayName
    ) {
        val dev = state.bannedDevice ?: return@LaunchedEffect
        if (!state.realStaffCapabilities.isStaff && dev.isFlaggedForUser(currentUserId)) {
            if (!dev.isPendingStaffReview() || dev.returningUserId != currentUserId) {
                mainViewModel.flagReturningUserOnReportedDevice(
                    deviceHash = state.deviceHash,
                    existingRecord = dev
                )
            }
        }
    }

    LaunchedEffect(state.directThreadsState) {
        val loadedThreads = (state.directThreadsState as? UiState.Success)?.data.orEmpty()
        if (loadedThreads.isNotEmpty()) {
            mainViewModel.purgeExpiredDirectMessagesIfNeeded(loadedThreads)
        }
    }

    val foregroundSessionStartMs = remember(currentUserId) { AtomicLong(0L) }
    fun flushForegroundAppTime(keepRunning: Boolean) {
        val start = foregroundSessionStartMs.get()
        if (start <= 0L) return
        val now = System.currentTimeMillis()
        val elapsedSec = ((now - start) / 1_000L).coerceAtLeast(0L)
        if (elapsedSec >= 5L) {
            foregroundSessionStartMs.set(if (keepRunning) now else 0L)
            mainViewModel.recordAppTimeSpent(elapsedSec)
        } else if (!keepRunning) {
            foregroundSessionStartMs.set(0L)
        }
    }

    DisposableEffect(lifecycleOwner, currentUserId) {
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            runCatching { PresenceCoordinator.onAppOpenedOrForegrounded(context) }
        }
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            foregroundSessionStartMs.compareAndSet(0L, System.currentTimeMillis())
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> runCatching {
                    PresenceCoordinator.onAppOpenedOrForegrounded(context.applicationContext)
                }
                Lifecycle.Event.ON_RESUME -> {
                    runCatching { PresenceCoordinator.onAppOpenedOrForegrounded(context.applicationContext) }
                    foregroundSessionStartMs.compareAndSet(0L, System.currentTimeMillis())
                }
                Lifecycle.Event.ON_PAUSE -> runCatching { flushForegroundAppTime(keepRunning = false) }
                Lifecycle.Event.ON_STOP -> {
                    runCatching { flushForegroundAppTime(keepRunning = false) }
                    runCatching { PresenceCoordinator.evaluateAndSyncAsync(context.applicationContext) }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            flushForegroundAppTime(keepRunning = false)
        }
    }

    LaunchedEffect(lifecycleOwner, currentUserId) {
        while (true) {
            delay(60_000L)
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                flushForegroundAppTime(keepRunning = true)
                runCatching { PresenceCoordinator.evaluateAndSyncAsync(context.applicationContext) }
            }
        }
    }

    var lastHandledForceSessionResetMs by remember(currentUserId) { mutableLongStateOf(-1L) }
    LaunchedEffect(currentUserId, state.realUserProfile?.forceSessionResetAtMillis) {
        val realProf = state.realUserProfile
        val resetAt = realProf?.forceSessionResetAtMillis ?: return@LaunchedEffect
        val prefs = context.getSharedPreferences("vox_session_reset_prefs", Context.MODE_PRIVATE)
        val prefKey = "last_reset_$currentUserId"
        val savedHandled = prefs.getLong(prefKey, 0L)
        if (lastHandledForceSessionResetMs < 0L) {
            lastHandledForceSessionResetMs = maxOf(savedHandled, resetAt)
            val nowMs = System.currentTimeMillis()
            if (resetAt > savedHandled && (nowMs - resetAt) in 0L..15_000L) {
                prefs.edit().putLong(prefKey, resetAt).apply()
                AppConnectionShutdownManager.forceResetSessionsForUser(context, currentUserId)
                val by = realProf.forceSessionResetByName.ifBlank { "Staff" }
                state.snackbarHostState.showTopMessage(
                    "⚡ Your audio, video & PTT sessions were reset by $by so you can reconnect cleanly."
                )
            }
            return@LaunchedEffect
        }
        if (resetAt > lastHandledForceSessionResetMs) {
            lastHandledForceSessionResetMs = resetAt
            prefs.edit().putLong(prefKey, resetAt).apply()
            AppConnectionShutdownManager.forceResetSessionsForUser(context, currentUserId)
            val by = realProf.forceSessionResetByName.ifBlank { "Staff" }
            state.snackbarHostState.showTopMessage(
                "⚡ Your audio, video & PTT sessions were reset by $by so you can reconnect cleanly."
            )
        }
    }
}

@Composable
private fun VoxAppPttAndCallEffects(state: VoxAppState) {
    val context = state.context
    val currentUserId = state.currentUserId
    val mainViewModel = state.mainViewModel

    val alwaysPttThreadIds by LivePttSessionManager.alwaysPttThreadIds.collectAsStateWithLifecycle()
    val groupAlwaysPttEnabledThreadIds by LivePttSessionManager.groupAlwaysPttEnabledThreadIds.collectAsStateWithLifecycle()
    val groupAlwaysPttSelfDisabledThreadIds by LivePttSessionManager.groupAlwaysPttSelfDisabledThreadIds.collectAsStateWithLifecycle()
    val pendingDisablePttThreadIds by LivePttSessionManager.pendingDisablePttThreadIds.collectAsStateWithLifecycle()
    val userOptedInPttThreadIds by LivePttSessionManager.userOptedInPttThreadIds.collectAsStateWithLifecycle()
    val endedPttSessionThreadIds by LivePttSessionManager.endedPttSessionThreadIds.collectAsStateWithLifecycle()
    val isAllPttPausedForVoiceCall by LivePttSessionManager.isAllPttPausedForVoiceCall.collectAsStateWithLifecycle()
    val isAnyPrivateVoiceCallActive by PrivateVoiceCallSessionManager.isVoiceCallActive.collectAsStateWithLifecycle()
    val isAnyPrivateCamActive by PrivateVoiceCallSessionManager.isCamActive.collectAsStateWithLifecycle()
    val isAnyPrivateSessionConnected by PrivateVoiceCallSessionManager.isConnected.collectAsStateWithLifecycle()
    val activePrivateCallThreadId by PrivateVoiceCallSessionManager.activeThreadId.collectAsStateWithLifecycle()
    val activeSignaledVoiceCallId by PrivateVoiceCallSessionManager.activeVoiceCallId.collectAsStateWithLifecycle()
    val activeSessionStartedAtMillis by PrivateVoiceCallSessionManager.sessionStartedAtMillis.collectAsStateWithLifecycle()
    val privateLocalVideoTrack by PrivateVoiceCallSessionManager.localVideoTrack.collectAsStateWithLifecycle()
    val privateRemoteVideoTracks by PrivateVoiceCallSessionManager.remoteVideoTracks.collectAsStateWithLifecycle()
    val isForegroundRoomCamActive by ActiveRoomSessionManager.isForegroundRoomCamActive.collectAsStateWithLifecycle()
    val isForegroundRoomViewingLiveVideo by ActiveRoomSessionManager.isForegroundRoomViewingLiveVideo.collectAsStateWithLifecycle()
    val activeMinimizedRoom by ActiveRoomSessionManager.activeSession.collectAsStateWithLifecycle()
    val globalFloatingVideo by GlobalFloatingVideoManager.activeSession.collectAsStateWithLifecycle()

    LaunchedEffect(context, currentUserId) {
        runCatching { LivePttSessionManager.syncAudioPrefs(context) }
            .onFailure { e -> Log.e("VoxAppSideEffects", "syncAudioPrefs failed", e) }
        runCatching { LivePttSessionManager.loadAlwaysPttThreadsForUser(context, currentUserId) }
            .onFailure { e -> Log.e("VoxAppSideEffects", "loadAlwaysPttThreadsForUser failed", e) }
    }

    LaunchedEffect(
        currentUserId,
        state.userProfile?.disabledFeatures,
        state.userProfile?.featureSuspensions,
        state.userProfile?.suspensionReason,
        state.realStaffCapabilities.isAdmin,
        state.realStaffCapabilities.isStaff,
        state.nowClockMs
    ) {
        val profile = state.userProfile
        if (profile != null && currentUserId.isNotBlank()) {
            LivePttSessionManager.syncPttRestrictionState(
                context = context,
                userId = currentUserId,
                serverSuspendedUntilMillis = profile.featureSuspendedUntilMillis(RestrictableFeature.PTT),
                isAdmin = state.realStaffCapabilities.isAdmin,
                isStaffOrAdmin = state.realStaffCapabilities.isStaff
            )
            val lockscreenRestricted = !state.realStaffCapabilities.isAdmin &&
                profile.isFeatureRestricted(RestrictableFeature.LOCKSCREEN, state.nowClockMs)
            LivePttSessionManager.syncLockScreenRestrictionState(
                context = context,
                restricted = lockscreenRestricted,
                notice = if (lockscreenRestricted) {
                    profile.featureRestrictionNotice(RestrictableFeature.LOCKSCREEN, state.nowClockMs)
                } else null
            )
            val viewDmsRestricted = !state.realStaffCapabilities.isAdmin &&
                profile.isFeatureRestricted(RestrictableFeature.VIEW_DMS, state.nowClockMs)
            LivePttSessionManager.syncViewingDmsRestrictionState(viewDmsRestricted)
            val voiceCallsRestricted = !state.realStaffCapabilities.isAdmin &&
                profile.isFeatureRestricted(RestrictableFeature.VOICE_CALLS, state.nowClockMs)
            PrivateVoiceCallSessionManager.syncVoiceCallsRestrictionState(
                context = context,
                restricted = voiceCallsRestricted,
                notice = if (voiceCallsRestricted) {
                    profile.featureRestrictionNotice(RestrictableFeature.VOICE_CALLS, state.nowClockMs)
                } else null
            )
        }
    }

    LaunchedEffect(state.isSuspendedNow, state.isCompanySubAccountLockedOut, state.isSubPttBlocked) {
        if (state.isSuspendedNow || state.isCompanySubAccountLockedOut) {
            LivePttSessionManager.disconnect(context)
            PrivateVoiceCallSessionManager.endAnyActiveCall(context)
            ActiveRoomSessionManager.clearAllForShutdown()
        } else if (state.isSubPttBlocked) {
            LivePttSessionManager.disconnect(context)
        }
    }

    val seenDirectThreadIds = remember(currentUserId) { mutableSetOf<String>() }
    LaunchedEffect(
        state.directThreadsState,
        currentUserId,
        state.isClearingOnLogin,
        state.realStaffCapabilities.isStaff
    ) {
        if (state.isClearingOnLogin || currentUserId.isBlank()) return@LaunchedEffect
        val threads = (state.directThreadsState as? UiState.Success)?.data ?: return@LaunchedEffect
        val activeMemberThreadIds = threads
            .filter { it.participantIds.contains(currentUserId) }
            .mapTo(HashSet()) { it.id }
        val disappearedIds = seenDirectThreadIds - activeMemberThreadIds
        seenDirectThreadIds.clear()
        seenDirectThreadIds.addAll(activeMemberThreadIds)
        if (disappearedIds.isEmpty() || state.realStaffCapabilities.isStaff) return@LaunchedEffect

        disappearedIds.forEach { removedId ->
            if (LivePttSessionManager.isThreadActiveOrConnected(removedId)) {
                runCatching { LivePttSessionManager.disconnectThread(context, removedId) }
            }
            if (PrivateVoiceCallSessionManager.activeThreadId.value == removedId) {
                runCatching { PrivateVoiceCallSessionManager.endCallForThread(context, removedId) }
            }
            runCatching { com.example.media.GlobalFloatingVideoManager.clearFloatingStateOnly(removedId) }
            runCatching { com.example.data.DirectChatFastCache.removeThread(currentUserId, removedId) }
            runCatching { com.example.notifications.DirectMessageNotificationHelper.cancelThreadNotification(context, removedId) }
            if (com.example.notifications.DirectMessageNotificationHelper.recentDmForLockScreen.value?.threadId == removedId) {
                runCatching { com.example.notifications.DirectMessageNotificationHelper.clearRecentDm(context) }
            }
        }
    }

    LaunchedEffect(
        state.directThreadsState,
        state.userProfile,
        state.staffCapabilities.isAdmin,
        state.realStaffCapabilities.isStaff,
        state.isSuspendedNow,
        state.isCompanySubAccountLockedOut,
        state.isSubPttBlocked,
        currentUserId,
        pendingDisablePttThreadIds,
        userOptedInPttThreadIds,
        endedPttSessionThreadIds,
        alwaysPttThreadIds,
        groupAlwaysPttEnabledThreadIds,
        groupAlwaysPttSelfDisabledThreadIds,
        isAllPttPausedForVoiceCall,
        isAnyPrivateVoiceCallActive,
        isAnyPrivateCamActive,
        isAnyPrivateSessionConnected,
        state.isClearingOnLogin
    ) {
        if (state.isClearingOnLogin) return@LaunchedEffect
        if (state.isSuspendedNow || state.isCompanySubAccountLockedOut) {
            LivePttSessionManager.setAccountPttRestricted(true)
            LivePttSessionManager.disconnect(context)
            return@LaunchedEffect
        }
        val micBlockedEarly = (!state.staffCapabilities.isAdmin && state.userProfile?.disableMic == true) || state.isSubPttBlocked
        LivePttSessionManager.setAccountPttRestricted(micBlockedEarly)
        if (isAllPttPausedForVoiceCall || isAnyPrivateVoiceCallActive || isAnyPrivateCamActive || isAnyPrivateSessionConnected) {
            return@LaunchedEffect
        }
        val threads = (state.directThreadsState as? UiState.Success)?.data ?: return@LaunchedEffect
        threads.forEach { thread ->
            LivePttSessionManager.syncActiveThreadPttFlags(context, thread, currentUserId)
        }
        val hasMicPermission = runCatching {
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        val activeTid = LivePttSessionManager.activeThreadId.value
        val myName = state.userProfile?.effectiveDisplayName()?.ifBlank { state.initialDisplayName } ?: state.initialDisplayName

        val broadcastThreads = if (!micBlockedEarly && hasMicPermission) {
            threads.filter { thread ->
                val effectiveAlwaysHere = if (thread.isGroupConversation()) {
                    thread.isEffectiveGroupAlwaysPttFor(currentUserId)
                } else {
                    thread.id in alwaysPttThreadIds
                }
                thread.id in userOptedInPttThreadIds &&
                    thread.id !in pendingDisablePttThreadIds &&
                    thread.id !in endedPttSessionThreadIds &&
                    !thread.hasAnyBlock() &&
                    !thread.isUserKicked(currentUserId) &&
                    thread.isPttEnabledFor(currentUserId) &&
                    (thread.hasAnyLiveAudioListenerOtherThan(currentUserId) ||
                        thread.isOtherPttEnabled(currentUserId) ||
                        effectiveAlwaysHere)
            }
        } else emptyList()
        val targetBroadcastThread = broadcastThreads.firstOrNull { it.id == activeTid } ?: broadcastThreads.firstOrNull()

        val listenOnlyThreads = threads.filter { thread ->
            thread.id in userOptedInPttThreadIds &&
                thread.id !in pendingDisablePttThreadIds &&
                thread.id !in endedPttSessionThreadIds &&
                !thread.hasAnyBlock() &&
                !thread.isUserKicked(currentUserId) &&
                thread.isPttListenOnlyEnabledFor(currentUserId)
        }
        val targetListenOnlyThread = listenOnlyThreads.firstOrNull { it.id == activeTid } ?: listenOnlyThreads.firstOrNull()

        if (LivePttSessionManager.isAppInBackground.value || LivePttSessionManager.isLockScreenOpen.value) {
            return@LaunchedEffect
        }
        val pttQuotaAllowed = com.example.media.UsageQuotaManager.canUsePttLive().first
        if (state.realStaffCapabilities.isStaff && pttQuotaAllowed && (broadcastThreads.isNotEmpty() || listenOnlyThreads.isNotEmpty())) {
            val desiredMap = LinkedHashMap<String, LivePttSessionManager.DesiredPttSession>()
            broadcastThreads.forEach { t ->
                desiredMap[t.id] = LivePttSessionManager.DesiredPttSession(t.id, t.displayTitle(currentUserId), false)
            }
            listenOnlyThreads.forEach { t ->
                if (!desiredMap.containsKey(t.id)) {
                    desiredMap[t.id] = LivePttSessionManager.DesiredPttSession(t.id, t.displayTitle(currentUserId), true)
                }
            }
            runCatching {
                LivePttSessionManager.syncStaffMultiPttSessions(
                    context = context,
                    desiredSessions = desiredMap.values.toList(),
                    myUserId = currentUserId,
                    myDisplayName = myName.ifBlank { "Member" }
                )
            }.onFailure { e -> Log.e("VoxStagePTT", "Multi-session Staff/Admin PTT sync skipped", e) }
        } else if (targetBroadcastThread != null && pttQuotaAllowed) {
            runCatching {
                LivePttSessionManager.ensureConnected(
                    context = context,
                    threadId = targetBroadcastThread.id,
                    peerName = targetBroadcastThread.displayTitle(currentUserId),
                    myUserId = currentUserId,
                    myDisplayName = myName.ifBlank { "Member" }
                )
            }.onFailure { e -> Log.e("VoxStagePTT", "Auto PTT connect skipped after login", e) }
        } else if (targetListenOnlyThread != null && pttQuotaAllowed) {
            runCatching {
                LivePttSessionManager.ensureConnectedListenOnly(
                    context = context,
                    threadId = targetListenOnlyThread.id,
                    peerName = targetListenOnlyThread.displayTitle(currentUserId),
                    myUserId = currentUserId,
                    myDisplayName = myName.ifBlank { "Member" }
                )
            }.onFailure { e -> Log.e("VoxStagePTT", "Auto Live Audio listen-only connect skipped", e) }
        } else if (LivePttSessionManager.activeThreadId.value != null &&
            (LivePttSessionManager.isConnected.value || LivePttSessionManager.isConnecting.value) &&
            !LivePttSessionManager.isReconnectingAudio.value &&
            !LivePttSessionManager.isThreadInConnectGraceWindow(LivePttSessionManager.activeThreadId.value) &&
            !LivePttSessionManager.isTransmitting.value
        ) {
            val currentActiveTid = LivePttSessionManager.activeThreadId.value.orEmpty()
            val matchedThread = threads.firstOrNull { it.id == currentActiveTid }
            val stillOptedInAndLiveWithPeer = currentActiveTid in userOptedInPttThreadIds &&
                currentActiveTid !in pendingDisablePttThreadIds &&
                currentActiveTid !in endedPttSessionThreadIds &&
                pttQuotaAllowed &&
                !micBlockedEarly &&
                hasMicPermission &&
                (matchedThread == null || (!matchedThread.hasAnyBlock() && !matchedThread.isUserKicked(currentUserId))) &&
                LivePttSessionManager.hasActiveLiveKitRemoteParticipant(currentActiveTid)
            if (stillOptedInAndLiveWithPeer) {
                Log.d(
                    "VoxStagePTT",
                    "Keeping active PTT session $currentActiveTid alive while LiveKit peer is present (awaiting Firestore sync)"
                )
            } else {
                Log.w(
                    "VoxStagePTT",
                    "VoxAppSideEffects disconnecting PTT session $currentActiveTid " +
                        "(optedIn=${currentActiveTid in userOptedInPttThreadIds}, " +
                        "pendingDisable=${currentActiveTid in pendingDisablePttThreadIds}, " +
                        "ended=${currentActiveTid in endedPttSessionThreadIds}, " +
                        "quotaOk=$pttQuotaAllowed, micBlocked=$micBlockedEarly, hasMic=$hasMicPermission, " +
                        "threadPttEnabled=${matchedThread?.isPttEnabledFor(currentUserId)}, " +
                        "otherPttEnabled=${matchedThread?.isOtherPttEnabled(currentUserId)})"
                )
                LivePttSessionManager.disconnect(context)
            }
        }
    }

    val previousOtherPttUidsByThread = remember(currentUserId) { mutableMapOf<String, Set<String>>() }
    val handledAlwaysPttThreadIds = remember(currentUserId) { mutableSetOf<String>() }
    LaunchedEffect(
        state.directThreadsState,
        alwaysPttThreadIds,
        groupAlwaysPttEnabledThreadIds,
        groupAlwaysPttSelfDisabledThreadIds,
        userOptedInPttThreadIds,
        pendingDisablePttThreadIds,
        endedPttSessionThreadIds,
        currentUserId,
        state.isSuspendedNow,
        state.isCompanySubAccountLockedOut,
        state.isSubPttBlocked,
        state.isClearingOnLogin,
        state.isDndActive,
        state.userProfile,
        state.staffCapabilities.isAdmin,
        isAnyPrivateVoiceCallActive,
        isAnyPrivateCamActive,
        isAnyPrivateSessionConnected
    ) {
        if (state.isClearingOnLogin || currentUserId.isBlank()) return@LaunchedEffect
        if (isAnyPrivateVoiceCallActive || isAnyPrivateCamActive || isAnyPrivateSessionConnected ||
            PrivateVoiceCallSessionManager.hasAnyActiveSession()
        ) {
            if (state.pendingAlwaysPttConflictPrompt != null) state.pendingAlwaysPttConflictPrompt = null
            return@LaunchedEffect
        }
        val threads = (state.directThreadsState as? UiState.Success)?.data ?: return@LaunchedEffect
        if (threads.isNotEmpty()) {
            LivePttSessionManager.pruneAlwaysPttThreadsForUser(context, currentUserId, threads.map { it.id }.toSet())
            LivePttSessionManager.syncGroupAlwaysPttFromThreads(context, currentUserId, threads)
        }
        var triggeredCandidate: DirectThread? = null
        var triggeredByUid = ""
        for (thread in threads) {
            val otherPttUids = thread.pttEnabledUserIds.filter { it.isNotBlank() && it != currentUserId }.toSet()
            val prevOtherUids = previousOtherPttUidsByThread[thread.id].orEmpty()
            val newlyJoinedOtherUids = otherPttUids - prevOtherUids
            previousOtherPttUidsByThread[thread.id] = otherPttUids

            if (otherPttUids.isEmpty()) {
                handledAlwaysPttThreadIds.remove(thread.id)
                LivePttSessionManager.clearUserEndedPttSession(thread.id)
                if (state.pendingAlwaysPttConflictPrompt?.thread?.id == thread.id) {
                    state.pendingAlwaysPttConflictPrompt = null
                }
                continue
            }
            val isEffectiveAlwaysPttForMe = if (thread.isGroupConversation()) {
                thread.isEffectiveGroupAlwaysPttFor(currentUserId)
            } else {
                thread.id in alwaysPttThreadIds
            }
            if (!isEffectiveAlwaysPttForMe) continue
            if (thread.voxOfficial || thread.hasAnyBlock() || thread.isUserKicked(currentUserId)) continue
            if (thread.isGroup && (
                    thread.isMutedInGroup(currentUserId) || thread.isBannedInGroup(currentUserId) ||
                        thread.isBouncedInGroup(currentUserId) || thread.groupDisabled
                    )
            ) continue
            if (thread.id in pendingDisablePttThreadIds) continue
            if (thread.id in endedPttSessionThreadIds) {
                handledAlwaysPttThreadIds.add(thread.id)
                continue
            }
            val alreadyConnectedHere = (thread.id in userOptedInPttThreadIds && thread.isPttEnabledFor(currentUserId)) ||
                LivePttSessionManager.isThreadActiveOrConnected(thread.id)
            if (alreadyConnectedHere) {
                handledAlwaysPttThreadIds.add(thread.id)
                continue
            }
            val shouldTrigger = (thread.id !in handledAlwaysPttThreadIds) || newlyJoinedOtherUids.isNotEmpty()
            if (shouldTrigger && triggeredCandidate == null) {
                triggeredCandidate = thread
                triggeredByUid = (newlyJoinedOtherUids.firstOrNull() ?: otherPttUids.firstOrNull()).orEmpty()
            }
        }
        val candidate = triggeredCandidate ?: return@LaunchedEffect
        if (state.isSuspendedNow || state.isCompanySubAccountLockedOut || state.isDndActive) return@LaunchedEffect
        val micBlocked = (!state.staffCapabilities.isAdmin && state.userProfile?.disableMic == true) || state.isSubPttBlocked
        if (micBlocked) return@LaunchedEffect
        if (!com.example.media.UsageQuotaManager.canUsePttLive().first) return@LaunchedEffect

        handledAlwaysPttThreadIds.add(candidate.id)
        val hasMicPermission = runCatching {
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        val threadTitle = candidate.displayTitle(currentUserId).ifBlank { "Private Chat" }
        if (!hasMicPermission) {
            state.scope.launch {
                state.snackbarHostState.showTopMessage(
                    "$threadTitle went PTT Live — grant Microphone permission to auto-connect Always PTT."
                )
            }
            return@LaunchedEffect
        }
        val triggerUserName = candidate.participantNamesById[triggeredByUid]?.takeIf { it.isNotBlank() }
            ?: if (!candidate.isGroup) candidate.otherName(currentUserId).ifBlank { threadTitle } else "Someone"
        val conflictSessionLabel = LivePttSessionManager.detectActiveSessionConflictForAlwaysPtt(
            targetThreadId = candidate.id,
            currentUserId = currentUserId,
            allThreads = threads
        )
        if (conflictSessionLabel != null) {
            state.pendingAlwaysPttConflictPrompt = AlwaysPttConflictPrompt(
                thread = candidate,
                triggerUserName = triggerUserName,
                threadTitle = threadTitle,
                currentSessionLabel = conflictSessionLabel
            )
        } else {
            LivePttSessionManager.clearVolumeDownVoiceNoteTarget()
            mainViewModel.connectPttForDirectThread(
                context = context,
                thread = candidate,
                bypassSingleSessionCheck = false,
                customConnectedMessage = "Always PTT auto-connected with $threadTitle"
            )
        }
    }

    val latestAllDirectThreads by rememberUpdatedState(state.allDirectThreads)
    DisposableEffect(currentUserId) {
        com.example.media.UsageQuotaManager.startMetering(context)
        PrivateVoiceCallSessionManager.onCallEndedExternally = { endedThreadId ->
            CallRingtoneEngine.stopAll()
            GlobalFloatingVideoManager.clearFloatingStateOnly(endedThreadId)
            val matchedThread = latestAllDirectThreads.firstOrNull { it.id == endedThreadId }
            if (matchedThread != null && !matchedThread.voxOfficial && (
                    !matchedThread.isGroup ||
                        matchedThread.voiceCallState == DirectThread.VOICE_CALL_RINGING ||
                        matchedThread.voiceCallState == DirectThread.VOICE_CALL_ACTIVE
                    )
            ) {
                mainViewModel.endVoiceCallSignal(
                    thread = matchedThread,
                    forceEndSession = !matchedThread.isGroup
                )
            }
        }
        onDispose {
            runCatching { com.example.media.UsageQuotaManager.stopMetering() }
            PrivateVoiceCallSessionManager.onCallEndedExternally = null
            runCatching { CallRingtoneEngine.stopAll() }
            runCatching { LivePttSessionManager.disconnect(context.applicationContext) }
            runCatching { PrivateVoiceCallSessionManager.endAnyActiveCall(context.applicationContext) }
            runCatching { ActiveRoomSessionManager.clearAllForShutdown() }
        }
    }

    val keepScreenAwake = isAnyPrivateCamActive ||
        privateLocalVideoTrack != null ||
        privateRemoteVideoTracks.isNotEmpty() ||
        isForegroundRoomCamActive ||
        isForegroundRoomViewingLiveVideo ||
        activeMinimizedRoom?.isCamActive == true ||
        globalFloatingVideo != null
    DisposableEffect(keepScreenAwake) {
        val window = (context as? Activity)?.window
        if (keepScreenAwake) window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    LaunchedEffect(globalFloatingVideo, isAnyPrivateCamActive, isForegroundRoomCamActive, state.isInPipMode) {
        val activeSession = globalFloatingVideo
        val canFlip = activeSession != null && (
            activeSession.isSelf ||
                (activeSession.sourceType == FloatingVideoSourceType.DM && isAnyPrivateCamActive) ||
                (activeSession.sourceType == FloatingVideoSourceType.ROOM && isForegroundRoomCamActive)
            )
        (context as? MainActivity)?.syncFloatingVideoPipParams(
            hasActiveFloatingVideo = activeSession != null,
            showFlipAction = canFlip
        )
        if (state.isInPipMode && activeSession == null) {
            runCatching { (context as? Activity)?.moveTaskToBack(false) }
        }
    }

    LaunchedEffect(
        state.allDirectThreads,
        isAnyPrivateVoiceCallActive,
        isAnyPrivateCamActive,
        isAnyPrivateSessionConnected,
        activePrivateCallThreadId,
        activeSignaledVoiceCallId,
        activeSessionStartedAtMillis
    ) {
        val activeTid = activePrivateCallThreadId ?: return@LaunchedEffect
        if (!(isAnyPrivateVoiceCallActive || isAnyPrivateCamActive || isAnyPrivateSessionConnected)) return@LaunchedEffect
        val activeThread = state.allDirectThreads.firstOrNull { it.id == activeTid } ?: return@LaunchedEffect
        if (activeThread.isGroup) return@LaunchedEffect
        if (activeThread.isLivePttInviteSignal()) return@LaunchedEffect
        val activeCid = activeSignaledVoiceCallId
        val matchesCallId = !activeCid.isNullOrBlank() && activeThread.voiceCallId == activeCid
        val matchesRemoteHangup = activeThread.voiceCallState == DirectThread.VOICE_CALL_ENDED &&
            activeThread.voiceCallCallerId.isNotBlank() &&
            activeThread.voiceCallCallerId != currentUserId &&
            activeThread.voiceCallStartedAtMillis > 0L &&
            activeSessionStartedAtMillis > 0L &&
            activeThread.voiceCallStartedAtMillis >= activeSessionStartedAtMillis - 3_000L
        val isEndedOrRejected = activeThread.voiceCallState == DirectThread.VOICE_CALL_ENDED ||
            activeThread.voiceCallState == DirectThread.VOICE_CALL_REJECTED
        if ((matchesCallId && isEndedOrRejected) || matchesRemoteHangup) {
            CallRingtoneEngine.stopAll()
            GlobalFloatingVideoManager.clearFloatingStateOnly(activeTid)
            if (activeThread.isBroadcastingVideo(currentUserId)) {
                runCatching { state.activeSessionRepo.setDirectThreadVideoBroadcasting(activeTid, broadcasting = false) }
            }
            val restoredPtt = PrivateVoiceCallSessionManager.endCallForThread(context, activeTid)
            state.snackbarHostState.showTopMessage(
                if (restoredPtt) "Call ended — Push-to-Talk connections restored." else "Call ended."
            )
        }
    }

    LaunchedEffect(state.allDirectThreads, currentUserId) {
        val activeKeys = buildSet {
            state.allDirectThreads.forEach { t ->
                t.videoBroadcasterIds.forEach { uid ->
                    if (uid.isNotBlank() && uid != currentUserId) add("${t.id}:$uid")
                }
            }
        }
        state.dismissedLiveVideoKeys.removeAll { it !in activeKeys }
    }

    var lastAlertedPriorityChirpMs by remember(currentUserId) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.directThreadsState, currentUserId, state.isDndActive) {
        val threads = (state.directThreadsState as? UiState.Success)?.data ?: return@LaunchedEffect
        val newest = threads
            .filter {
                it.hasActivePriorityChirpFor(currentUserId) &&
                    it.lastPriorityChirpAtMillis > lastAlertedPriorityChirpMs &&
                    (!state.isDndActive || it.lastPriorityChirpPoints >= 2)
            }
            .maxByOrNull { it.lastPriorityChirpAtMillis }
        if (newest != null) {
            lastAlertedPriorityChirpMs = newest.lastPriorityChirpAtMillis
            com.example.media.PttChirpSoundEngine.playPriorityBreakInChirp(urgent = newest.lastPriorityChirpPoints >= 2)
            LivePttSessionManager.triggerPttHaptic(context)
            state.snackbarHostState.showTopMessage(
                "Priority Break-In Chirp from ${newest.lastPriorityChirpSenderName}: ${newest.lastPriorityChirpMessage}"
            )
        }
    }

    LaunchedEffect(
        currentUserId,
        state.directThreadsState,
        state.directoryEntries,
        state.acceptedFriendIds,
        alwaysPttThreadIds,
        groupAlwaysPttEnabledThreadIds,
        groupAlwaysPttSelfDisabledThreadIds
    ) {
        val threads = (state.directThreadsState as? UiState.Success)?.data ?: return@LaunchedEffect
        if (currentUserId.isBlank()) return@LaunchedEffect
        LivePttSessionManager.syncGroupAlwaysPttFromThreads(context.applicationContext, currentUserId, threads)
        val changed = kotlinx.coroutines.withContext(Dispatchers.IO) {
            runCatching {
                com.example.widget.VoxPttWidgetStore.syncFromLiveData(
                    context = context.applicationContext,
                    myUserId = currentUserId,
                    threads = threads,
                    directoryEntries = state.directoryEntries,
                    acceptedFriendIds = state.acceptedFriendIds
                )
            }.getOrDefault(false)
        }
        if (changed) {
            com.example.widget.VoxPttWidgetProvider.requestUpdate(context.applicationContext)
        }
    }

    LaunchedEffect(Unit) {
        DirectMessageNotificationHelper.livePttInviteOutcomeEvents.collect { message ->
            if (message.isNotBlank()) {
                state.snackbarHostState.showTopMessage(message)
            }
        }
    }

    LaunchedEffect(state.allDirectThreads, currentUserId) {
        if (currentUserId.isBlank()) return@LaunchedEffect
        state.allDirectThreads.forEach { thread ->
            if (thread.isLivePttInviteSignal() && thread.voiceCallCallerId == currentUserId) {
                com.example.widget.VoxPttWidgetActionHandler.onThreadSnapshotUpdatedForOutgoingInvite(
                    context = context.applicationContext,
                    thread = thread,
                    currentUid = currentUserId
                )
            }
        }
    }

    LaunchedEffect(
        state.userProfile?.proMember,
        state.userProfile?.proTier,
        state.userProfile?.proExpiresAtMillis,
        state.userProfile?.proLifetime,
        state.userProfile?.inviteTrialExpiresAt,
        state.userProfile?.companySubAccount,
        state.staffCapabilities.tier
    ) {
        runCatching {
            val profileObj = state.userProfile ?: UserProfile()
            LivePttSessionManager.setMaxDurationSeconds(profileObj.pttMaxDurationSeconds(state.staffCapabilities.tier))
            LivePttSessionManager.setMaxVoiceNoteSeconds(profileObj.voiceNoteMaxDurationSeconds(state.staffCapabilities.tier))
        }.onFailure { e -> Log.e("VoxAppSideEffects", "setMaxDurationSeconds failed", e) }
    }

    LaunchedEffect(state.userProfile?.selectedPttTheme, state.userProfile?.selectedPttChirp) {
        runCatching {
            val profile = state.userProfile ?: UserProfile()
            LivePttSessionManager.setPttCustomization(
                theme = profile.selectedPttThemeEnum(),
                chirp = profile.selectedPttChirpEnum()
            )
        }.onFailure { e -> Log.e("VoxAppSideEffects", "setPttCustomization failed", e) }
    }
}

@Composable
private fun VoxAppMediaLaunchersAndRoutingEffects(state: VoxAppState) {
    val context = state.context
    val currentUserId = state.currentUserId
    val mainViewModel = state.mainViewModel

    val reelVideoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            state.isPreparingReelMedia = true
            state.scope.launch {
                val result = ReelVideoHelper.prepareVideoForUpload(context, uri)
                state.isPreparingReelMedia = false
                result.onSuccess { prepared ->
                    state.showGlobalQuickCreateSheet = false
                    state.pendingCreateReelMedia = prepared
                }.onFailure { err ->
                    state.snackbarHostState.showTopMessage(err.message ?: "Could not load video Reel.")
                }
            }
        }
    }

    val reelPhotosPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(Reel.MAX_PHOTO_SLIDES)
    ) { uris ->
        if (uris.isNotEmpty()) {
            state.isPreparingReelMedia = true
            state.scope.launch {
                val result = ReelVideoHelper.preparePhotoReelForUpload(context, uris)
                state.isPreparingReelMedia = false
                result.onSuccess { prepared ->
                    state.showGlobalQuickCreateSheet = false
                    state.pendingCreateReelMedia = prepared
                }.onFailure { err ->
                    state.snackbarHostState.showTopMessage(err.message ?: "Could not prepare picture Reel.")
                }
            }
        }
    }

    fun connectAcceptedIncomingCall(targetThread: DirectThread) {
        if (!state.realStaffCapabilities.isAdmin) {
            state.userProfile?.featureRestrictionNotice(RestrictableFeature.VOICE_CALLS, state.nowClockMs)?.let { notice ->
                CallRingtoneEngine.stopIncomingRing()
                state.scope.launch { state.snackbarHostState.showTopMessage(notice) }
                return
            }
        }
        val (voiceQuotaOk, voiceQuotaMsg) = com.example.media.UsageQuotaManager.canUseVoiceCall(triggerPrompt = true)
        if (!voiceQuotaOk) {
            state.scope.launch { state.snackbarHostState.showTopMessage(voiceQuotaMsg ?: "Voice call limit reached.") }
            return
        }
        val micRestricted = !state.staffCapabilities.isAdmin && state.userProfile?.disableMic == true
        if (micRestricted) {
            state.scope.launch { state.snackbarHostState.showTopMessage("Microphone access is disabled on your account.") }
            return
        }
        CallRingtoneEngine.stopIncomingRing()
        DirectMessageNotificationHelper.cancelIncomingVoiceCall(context, targetThread.id)
        val myName = state.userProfile?.effectiveDisplayName()?.ifBlank { state.initialDisplayName } ?: state.initialDisplayName
        val peerTitle = targetThread.displayTitle(currentUserId).ifBlank { "Private Chat" }
        val callId = targetThread.voiceCallId
        state.scope.launch {
            val prevCallTid = PrivateVoiceCallSessionManager.activeThreadId.value
            val hadPreviousSession = !prevCallTid.isNullOrBlank() &&
                prevCallTid != targetThread.id &&
                PrivateVoiceCallSessionManager.hasAnyActiveSession()
            if (hadPreviousSession && prevCallTid != null) {
                val prevCallId = PrivateVoiceCallSessionManager.activeVoiceCallId.value
                CallRingtoneEngine.stopAll()
                GlobalFloatingVideoManager.clearFloatingStateOnly(prevCallTid)
                mainViewModel.setDirectThreadVideoBroadcast(prevCallTid, broadcasting = false)
                val prevThread = state.allDirectThreads.firstOrNull { it.id == prevCallTid }
                if (prevThread != null && !prevThread.voxOfficial) {
                    mainViewModel.endVoiceCallSignal(
                        thread = prevThread,
                        expectedCallId = prevCallId,
                        forceEndSession = !prevThread.isGroup
                    )
                }
                PrivateVoiceCallSessionManager.endAnyActiveCallSuspend(context, resumePausedPtt = false)
            }
            LivePttSessionManager.pauseAllPttForVoiceCall(context)
            val signalRes = mainViewModel.acceptIncomingVoiceCallSignal(targetThread)
            if (signalRes.isFailure) {
                LivePttSessionManager.resumePausedPttAfterVoiceCall(context)
                state.snackbarHostState.showTopMessage(signalRes.exceptionOrNull()?.message ?: "Could not accept voice call.")
                return@launch
            }
            PrivateVoiceCallSessionManager.setActiveVoiceCallId(callId)
            val connectRes = PrivateVoiceCallSessionManager.connectForThread(
                context = context,
                threadId = targetThread.id,
                peerName = peerTitle,
                userId = currentUserId,
                displayName = myName.ifBlank { "Member" },
                markAsVoiceCall = true,
                isExplicitVoiceCall = true,
                isListenOnly = false,
                startForegroundService = true
            )
            if (connectRes.isFailure) {
                PrivateVoiceCallSessionManager.setActiveVoiceCallId(null)
                LivePttSessionManager.resumePausedPttAfterVoiceCall(context)
                state.snackbarHostState.showTopMessage(connectRes.exceptionOrNull()?.message ?: "Voice call connection failed.")
                return@launch
            }
            PrivateVoiceCallSessionManager.setActiveVoiceCallId(callId)
            PrivateVoiceCallSessionManager.setRemoteAudioMuted(context, false)
            PrivateVoiceCallSessionManager.setMicEnabled(
                context = context,
                threadId = targetThread.id,
                peerName = peerTitle,
                enabled = true,
                markExplicitVoiceCall = true
            )
            state.navigateForward(dmRoute(targetThread.id))
            state.snackbarHostState.showTopMessage("Voice call connected with $peerTitle")
        }
    }

    val incomingCallMicPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = state.pendingAcceptIncomingThread
        state.pendingAcceptIncomingThread = null
        if (granted && pending != null) {
            connectAcceptedIncomingCall(pending)
        } else if (!granted) {
            state.scope.launch {
                state.snackbarHostState.showTopMessage("Microphone permission is required to answer voice calls.")
            }
        }
    }

    fun requestAcceptIncomingCall(targetThread: DirectThread) {
        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (hasMic) {
            connectAcceptedIncomingCall(targetThread)
        } else {
            state.pendingAcceptIncomingThread = targetThread
            incomingCallMicPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun connectAcceptedIncomingLivePttInvite(targetThread: DirectThread) {
        DirectMessageNotificationHelper.cancelIncomingLivePttInvite(context, targetThread.id)
        val micRestricted = !state.staffCapabilities.isAdmin && state.userProfile?.disableMic == true
        if (micRestricted) {
            state.scope.launch {
                state.snackbarHostState.showTopMessage("Microphone access is disabled on your account.")
            }
            return
        }
        val myName = state.userProfile?.effectiveDisplayName()?.ifBlank { state.initialDisplayName } ?: state.initialDisplayName
        val peerTitle = targetThread.displayTitle(currentUserId).ifBlank { "Private Chat" }
        state.scope.launch {
            val acceptRes = mainViewModel.acceptIncomingLivePttInviteSignal(targetThread)
            if (acceptRes.isFailure) {
                state.snackbarHostState.showTopMessage(
                    acceptRes.exceptionOrNull()?.message ?: "Could not accept Live PTT request."
                )
                return@launch
            }
            LivePttSessionManager.connectLivePttFromInvite(
                context = context,
                threadId = targetThread.id,
                peerName = peerTitle,
                myUserId = currentUserId,
                myDisplayName = myName.ifBlank { "Member" },
                onConnected = {
                    state.scope.launch {
                        if (state.currentViewedDmThreadId != targetThread.id) {
                            state.navigateForward(dmRoute(targetThread.id))
                        }
                        state.snackbarHostState.showTopMessage("Live PTT connected with $peerTitle")
                    }
                },
                onFailed = { errMsg ->
                    state.scope.launch {
                        state.snackbarHostState.showTopMessage(errMsg.ifBlank { "Could not connect Live PTT." })
                    }
                }
            )
        }
    }

    val incomingLivePttMicPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = state.pendingAcceptLivePttInviteThread
        state.pendingAcceptLivePttInviteThread = null
        if (granted && pending != null) {
            connectAcceptedIncomingLivePttInvite(pending)
        } else if (!granted) {
            state.scope.launch {
                state.snackbarHostState.showTopMessage("Microphone permission is required to join Live PTT.")
            }
        }
    }

    fun requestAcceptIncomingLivePttInvite(targetThread: DirectThread) {
        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (hasMic) {
            connectAcceptedIncomingLivePttInvite(targetThread)
        } else {
            state.pendingAcceptLivePttInviteThread = targetThread
            incomingLivePttMicPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun connectVideoAudioOnlyNow(targetThread: DirectThread) {
        val (allowed, reason) = PrivateVoiceCallSessionManager.canStartOrJoinVoiceCall(targetThread.id)
        if (!allowed) {
            state.scope.launch { state.snackbarHostState.showTopMessage(reason ?: "You can only be in 1 phone voice call at a time.") }
            return
        }
        val (voiceQuotaOk, voiceQuotaMsg) = com.example.media.UsageQuotaManager.canUseVoiceCall(triggerPrompt = true)
        if (!voiceQuotaOk) {
            state.scope.launch { state.snackbarHostState.showTopMessage(voiceQuotaMsg ?: "Voice call limit reached.") }
            return
        }
        val micRestricted = !state.staffCapabilities.isAdmin && state.userProfile?.disableMic == true
        if (micRestricted) {
            state.scope.launch { state.snackbarHostState.showTopMessage("Microphone access is disabled on your account.") }
            return
        }
        val myName = state.userProfile?.effectiveDisplayName()?.ifBlank { state.initialDisplayName } ?: state.initialDisplayName
        val peerTitle = targetThread.displayTitle(currentUserId).ifBlank { "Private Chat" }
        state.scope.launch {
            LivePttSessionManager.pauseAllPttForVoiceCall(context)
            val connectRes = PrivateVoiceCallSessionManager.connectForThread(
                context = context,
                threadId = targetThread.id,
                peerName = peerTitle,
                userId = currentUserId,
                displayName = myName.ifBlank { "Member" },
                markAsVoiceCall = true,
                isExplicitVoiceCall = true,
                isListenOnly = false,
                startForegroundService = true,
                initialRemoteAudioMuted = false
            )
            if (connectRes.isFailure) {
                LivePttSessionManager.resumePausedPttAfterVoiceCall(context)
                state.snackbarHostState.showTopMessage(connectRes.exceptionOrNull()?.message ?: "Could not connect audio.")
                return@launch
            }
            PrivateVoiceCallSessionManager.setRemoteAudioMuted(context, false)
            PrivateVoiceCallSessionManager.setMicEnabled(
                context = context,
                threadId = targetThread.id,
                peerName = peerTitle,
                enabled = true,
                markExplicitVoiceCall = true
            )
            if (state.currentViewedDmThreadId != targetThread.id) {
                state.navigateForward(dmRoute(targetThread.id))
            }
            state.snackbarHostState.showTopMessage("Joined $peerTitle with audio only.")
        }
    }

    val videoAudioOnlyMicLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val target = state.pendingVideoAudioOnlyThread
        state.pendingVideoAudioOnlyThread = null
        if (granted && target != null) {
            connectVideoAudioOnlyNow(target)
        } else if (!granted) {
            state.scope.launch { state.snackbarHostState.showTopMessage("Microphone permission is required to join audio.") }
        }
    }

    fun requestJoinVideoAudioOnly(targetThread: DirectThread, broadcasterUid: String) {
        val key = "${targetThread.id}:$broadcasterUid"
        if (key !in state.dismissedLiveVideoKeys) state.dismissedLiveVideoKeys.add(key)
        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (hasMic) connectVideoAudioOnlyNow(targetThread)
        else {
            state.pendingVideoAudioOnlyThread = targetThread
            videoAudioOnlyMicLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun openVideoWithModeFromPrompt(
        targetThread: DirectThread,
        broadcasterUid: String,
        broadcasterName: String,
        joinMode: DmVideoJoinMode
    ) {
        val key = "${targetThread.id}:$broadcasterUid"
        if (key !in state.dismissedLiveVideoKeys) state.dismissedLiveVideoKeys.add(key)
        PendingDmVideoJoinStore.request(
            PendingDmVideoJoinRequest(
                threadId = targetThread.id,
                broadcasterUid = broadcasterUid,
                broadcasterName = broadcasterName,
                joinMode = joinMode,
                popOutFloating = false
            )
        )
        if (state.currentViewedDmThreadId != targetThread.id) {
            state.navigateForward(dmRoute(targetThread.id))
        }
    }

    val videoAndAudioMicLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val invite = state.pendingVideoAndAudioInvite
        state.pendingVideoAndAudioInvite = null
        if (invite != null) {
            val (t, bUid, bName) = invite
            if (granted) {
                openVideoWithModeFromPrompt(t, bUid, bName, DmVideoJoinMode.VIDEO_AND_AUDIO)
            } else {
                openVideoWithModeFromPrompt(t, bUid, bName, DmVideoJoinMode.VIDEO_ONLY)
                state.scope.launch {
                    state.snackbarHostState.showTopMessage("Mic permission denied — joining video with audio off.")
                }
            }
        }
    }

    fun requestJoinVideoAndAudio(targetThread: DirectThread, broadcasterUid: String, broadcasterName: String) {
        val (allowed, reason) = PrivateVoiceCallSessionManager.canStartOrJoinVoiceCall(targetThread.id)
        if (!allowed) {
            state.scope.launch { state.snackbarHostState.showTopMessage(reason ?: "You can only be in 1 phone voice call at a time.") }
            return
        }
        val (voiceQuotaOk, voiceQuotaMsg) = com.example.media.UsageQuotaManager.canUseVoiceCall(triggerPrompt = true)
        if (!voiceQuotaOk) {
            val key = "${targetThread.id}:$broadcasterUid"
            if (key !in state.dismissedLiveVideoKeys) state.dismissedLiveVideoKeys.add(key)
            state.scope.launch {
                state.snackbarHostState.showTopMessage(voiceQuotaMsg ?: "Voice call limit reached — joining video with audio off.")
            }
            openVideoWithModeFromPrompt(targetThread, broadcasterUid, broadcasterName, DmVideoJoinMode.VIDEO_ONLY)
            return
        }
        val micRestricted = !state.staffCapabilities.isAdmin && state.userProfile?.disableMic == true
        if (micRestricted) {
            state.scope.launch { state.snackbarHostState.showTopMessage("Microphone is disabled — joining video with audio off.") }
            openVideoWithModeFromPrompt(targetThread, broadcasterUid, broadcasterName, DmVideoJoinMode.VIDEO_ONLY)
            return
        }
        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (hasMic) {
            openVideoWithModeFromPrompt(targetThread, broadcasterUid, broadcasterName, DmVideoJoinMode.VIDEO_AND_AUDIO)
        } else {
            state.pendingVideoAndAudioInvite = Triple(targetThread, broadcasterUid, broadcasterName)
            videoAndAudioMicLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    DisposableEffect(state) {
        state.launchReelVideoPicker = {
            reelVideoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
        }
        state.launchReelPhotosPicker = {
            reelPhotosPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        state.requestAcceptIncomingCallAction = ::requestAcceptIncomingCall
        state.requestAcceptIncomingLivePttInviteAction = ::requestAcceptIncomingLivePttInvite
        state.requestJoinVideoAudioOnlyAction = ::requestJoinVideoAudioOnly
        state.requestJoinVideoAndAudioAction = ::requestJoinVideoAndAudio
        state.openVideoWithModeFromPromptAction = ::openVideoWithModeFromPrompt
        onDispose {
            state.launchReelVideoPicker = null
            state.launchReelPhotosPicker = null
            state.requestAcceptIncomingCallAction = null
            state.requestAcceptIncomingLivePttInviteAction = null
            state.requestJoinVideoAudioOnlyAction = null
            state.requestJoinVideoAndAudioAction = null
            state.openVideoWithModeFromPromptAction = null
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            DirectMessageNotificationHelper.ensureChannel(context)
            DirectMessageSyncWorker.schedule(context)
            com.example.notifications.KeepAliveNotificationService.syncWithPrefs(context)
        }
    }

    LaunchedEffect(currentUserId) {
        try {
            DirectMessageNotificationHelper.ensureChannel(context)
            VoxStageApplication.ensureNotificationMonitorAlive(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !DirectMessageNotificationHelper.hasNotificationPermission(context)
            ) {
                delay(350L)
                runCatching {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }.onFailure { err ->
                    Log.w("VoxAppSideEffects", "Deferred POST_NOTIFICATIONS launcher failed safely", err)
                }
            } else {
                DirectMessageSyncWorker.schedule(context)
                com.example.notifications.KeepAliveNotificationService.syncWithPrefs(context)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Log.e("VoxAppSideEffects", "Notification/SyncWorker init failed", e)
        }
    }

    val pendingDmThreadId = state.pendingDmThreadIdState.value
    LaunchedEffect(pendingDmThreadId) {
        if (!pendingDmThreadId.isNullOrBlank()) {
            DirectMessageNotificationHelper.cancelThreadNotification(context, pendingDmThreadId)
            state.navController.navigate("dm/$pendingDmThreadId") { launchSingleTop = true }
            state.onConsumePendingDmThread()
        }
    }

    val pendingUserProfileId = state.pendingUserProfileIdState.value
    LaunchedEffect(pendingUserProfileId) {
        if (!pendingUserProfileId.isNullOrBlank()) {
            state.openUserProfile(pendingUserProfileId)
            state.onConsumePendingUserProfile()
        }
    }

    val pendingRoomId = state.pendingRoomIdState.value
    LaunchedEffect(pendingRoomId) {
        if (!pendingRoomId.isNullOrBlank()) {
            state.navController.navigate("room/$pendingRoomId") {
                popUpTo(ROUTE_ROOM) { inclusive = true }
                launchSingleTop = true
            }
            if (state.pendingRoomTransfer?.targetRoomId == pendingRoomId) {
                mainViewModel.consumeRoomTransfer()
            }
            state.onConsumePendingRoom()
        }
    }

    val pendingAddUserPttThreadId = state.pendingAddUserPttThreadIdState.value
    LaunchedEffect(pendingAddUserPttThreadId, state.directThreadsState) {
        val targetThreadId = pendingAddUserPttThreadId ?: return@LaunchedEffect
        val loadedThreads = (state.directThreadsState as? UiState.Success)?.data ?: return@LaunchedEffect
        val matched = loadedThreads.firstOrNull {
            it.id == targetThreadId && !it.voxOfficial && !it.hasAnyBlock()
        }
        if (matched != null) state.addUserToPttThreadTarget = matched
        state.onConsumePendingAddUserPttThread()
    }

    val pendingAddUserVoiceCallThreadId = state.pendingAddUserVoiceCallThreadIdState.value
    LaunchedEffect(pendingAddUserVoiceCallThreadId, state.directThreadsState) {
        val targetThreadId = pendingAddUserVoiceCallThreadId ?: return@LaunchedEffect
        val loadedThreads = (state.directThreadsState as? UiState.Success)?.data ?: return@LaunchedEffect
        val matched = loadedThreads.firstOrNull {
            it.id == targetThreadId && !it.voxOfficial && !it.hasAnyBlock()
        }
        if (matched != null) state.addUserToVoiceCallThreadTarget = matched
        state.onConsumePendingAddUserVoiceCallThread()
    }

    val pendingAcceptVoiceCallThreadId = state.pendingAcceptVoiceCallThreadIdState.value
    LaunchedEffect(pendingAcceptVoiceCallThreadId, state.allDirectThreads) {
        val targetThreadId = pendingAcceptVoiceCallThreadId ?: return@LaunchedEffect
        val matched = state.allDirectThreads.firstOrNull { it.id == targetThreadId } ?: return@LaunchedEffect
        state.onConsumePendingAcceptVoiceCallThread()
        if (matched.isIncomingVoiceCallRingingFor(currentUserId, state.nowClockMs) ||
            (matched.voiceCallState == DirectThread.VOICE_CALL_ACTIVE && !matched.isLivePttInviteSignal())
        ) {
            requestAcceptIncomingCall(matched)
        }
    }

    val pendingAcceptLivePttInviteThreadId = state.pendingAcceptLivePttInviteThreadIdState.value
    LaunchedEffect(pendingAcceptLivePttInviteThreadId, state.allDirectThreads) {
        val targetThreadId = pendingAcceptLivePttInviteThreadId ?: return@LaunchedEffect
        val matched = state.allDirectThreads.firstOrNull { it.id == targetThreadId } ?: return@LaunchedEffect
        state.onConsumePendingAcceptLivePttInviteThread()
        if (matched.isIncomingLivePttInviteFor(currentUserId, state.nowClockMs) ||
            (matched.isLivePttInviteSignal() && matched.voiceCallState == DirectThread.VOICE_CALL_ACTIVE)
        ) {
            requestAcceptIncomingLivePttInvite(matched)
        }
    }

    LaunchedEffect(Unit) {
        com.example.media.LivePttInviteCoordinator.senderOutcomeEvents.collect { outcome ->
            state.snackbarHostState.showTopMessage(outcome.message)
        }
    }

    val pttActiveThreadId by LivePttSessionManager.activeThreadId.collectAsStateWithLifecycle()
    val pttIsConnected by LivePttSessionManager.isConnected.collectAsStateWithLifecycle()
    val pttIsConnecting by LivePttSessionManager.isConnecting.collectAsStateWithLifecycle()
    val activeHomeFloatingVideo by GlobalFloatingVideoManager.activeSession.collectAsStateWithLifecycle()
    val isHomeVoiceCallActive by PrivateVoiceCallSessionManager.isVoiceCallActive.collectAsStateWithLifecycle()
    val activeMinimizedRoom by ActiveRoomSessionManager.activeSession.collectAsStateWithLifecycle()
    val hasActiveLiveSessionOnHome = remember(
        pttActiveThreadId,
        pttIsConnected,
        pttIsConnecting,
        activeHomeFloatingVideo,
        isHomeVoiceCallActive,
        activeMinimizedRoom
    ) {
        (!pttActiveThreadId.isNullOrBlank() && (pttIsConnected || pttIsConnecting)) ||
            activeHomeFloatingVideo != null ||
            isHomeVoiceCallActive ||
            activeMinimizedRoom != null
    }
    BackHandler(enabled = state.currentRoute == ROUTE_CHATS && hasActiveLiveSessionOnHome && state.topTabHistory.isEmpty()) {
        (context as? Activity)?.moveTaskToBack(true)
    }
}
