package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.PhonelinkErase
import androidx.compose.material.icons.rounded.PhonelinkLock
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.example.ui.components.VoxChatBlockRow
import com.example.ui.components.VoxChatBlockSectionHeader
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.AdminNotification
import com.example.data.AdminUserPerkEdits
import com.example.data.AlertSeverity
import com.example.data.AppBroadcast
import com.example.data.AppConfig
import com.example.data.AdminPreviewMode
import com.example.data.AppPerkType
import com.example.data.BannedDevice
import com.example.data.BusinessApprovalAction
import com.example.data.ChatRoom
import com.example.data.CreatorSubscription
import com.example.data.DirectMessage
import com.example.data.DirectThread
import com.example.data.DirectoryEntry
import com.example.data.GlobalChatNotice
import com.example.data.GlobalNoticeCategory
import com.example.data.GlobalNoticeTarget
import com.example.data.MinutePackType
import com.example.data.PerkGrant
import com.example.data.PointTransaction
import com.example.data.PointTransactionType
import com.example.data.PresenceStatus
import com.example.data.ProTier
import com.example.data.ProfilePost
import com.example.data.RefundReport
import com.example.data.RefundType
import com.example.data.ReportCategory
import com.example.data.ReportStatus
import com.example.data.RoomStatus
import com.example.data.SafetyReport
import com.example.data.StaffActionLog
import com.example.data.StaffCapabilities
import com.example.data.StaffInvite
import com.example.data.StaffRole
import com.example.data.StaffTier
import com.example.data.SupportTicket
import com.example.data.SupportTicketCategory
import com.example.data.SupportTicketStatus
import com.example.data.SuspensionRequest
import com.example.data.SuspensionRequestStatus
import com.example.data.UiState
import com.example.data.UserAlert
import com.example.data.UserCurrentSessionsSnapshot
import com.example.data.UserFileNote
import com.example.data.UserModerationFile
import com.example.data.GiftReturnMode
import com.example.data.UserProfile
import com.example.ui.components.AdminAlertsSubTab
import com.example.ui.components.AdminAlertsSubTabBar
import com.example.ui.components.AdminAttentionShortcutItem
import com.example.ui.components.AdminBillingControlStrip
import com.example.ui.components.AdminConsoleCommandChrome
import com.example.ui.components.AdminConsoleDomain
import com.example.ui.components.AdminFeatureAdoptionCard
import com.example.ui.components.AdminFeatureAdoptionMetric
import com.example.ui.components.AdminGiftReversalCard
import com.example.ui.components.AdminLivePulseHealthStrip
import com.example.ui.components.AdminLiveRoomsPulseDialog
import com.example.ui.components.AdminMembershipFilter
import com.example.ui.components.AdminMembershipFilterBar
import com.example.ui.components.AdminMembershipTallyBanner
import com.example.ui.components.AdminMinutePacksBillingCard
import com.example.ui.components.AdminMonthlyRevenueSectionCard
import com.example.ui.components.AdminNotificationsCard
import com.example.ui.components.AdminOverviewActionQueueCard
import com.example.ui.components.AdminOverviewQuickNavGrid
import com.example.ui.components.AdminPulseHealthMetrics
import com.example.ui.components.AdminRefundClawbackFlagsCard
import com.example.ui.components.AdminReverseGiftDialog
import com.example.ui.components.AdminReviewSuspensionRequestDialog
import com.example.ui.components.AdminSectionHeaderLabel
import com.example.ui.components.PlayChargebackClawbackDialog
import com.example.ui.components.AdminSandboxControlCard
import com.example.ui.components.AdminStorageGcCard
import com.example.ui.components.AdminUserSortOption
import com.example.ui.components.AdminUserStaffControlsSheetDialog
import com.example.ui.components.AdminUsersSortBar
import com.example.ui.components.resolveAdminMemberTier
import com.example.ui.components.AppPerkGrantsSection
import com.example.ui.components.BroadcastRoomsNoticeComposerCard
import com.example.ui.components.BusinessAccountBadge
import com.example.ui.components.DeletedAccountsReportsCard
import com.example.ui.components.FeatureRestrictionsDialog
import com.example.ui.components.FlaggedReturningDevicesCard
import com.example.ui.components.GrantAppPerkDialog
import com.example.ui.components.IssueRefundDialog
import com.example.ui.components.OwnerGreenLightCheckStrip
import com.example.ui.components.OwnerGreenLightChecker
import com.example.ui.components.OwnerInvisibleDmHistoryDialog
import com.example.ui.components.OwnerInvisibleDmListDialog
import com.example.ui.components.OwnerMorningCoffeeKpiCard
import com.example.ui.components.OwnerMorningCoffeeKpiMetrics
import com.example.ui.components.OwnerSystemHealthPill
import com.example.ui.components.PendingSuspensionRequestsCard
import com.example.ui.components.PresenceStatusDot
import com.example.ui.components.RefundsManagementSection
import com.example.ui.components.RequestBusinessActionApprovalDialog
import com.example.ui.components.RequestSuspensionDialog
import com.example.ui.components.ResolveInvestigationDialog
import com.example.ui.components.StaffActionAuditLogSection
import com.example.ui.components.StaffTierBadge
import com.example.ui.components.SupportRequestSuspensionCard
import com.example.ui.components.SupportStaffPerkAuditSection
import com.example.ui.components.SuspensionAppealsAndActiveCard
import com.example.ui.components.UserCurrentSessionsDialog
import com.example.ui.components.UserFileNotesDialog
import com.example.ui.components.UserModerationFilesCard
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.media.LivePttSessionManager
import com.example.media.OrphanedMediaCleanupPrefs
import com.example.media.OrphanedMediaCleanupWorker
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Speed
import com.example.data.UsageLimitHit
import com.example.media.UsageQuotaManager
import com.example.ui.components.GlobalVipProGiveawayAdminCard
import com.example.ui.components.GrantUnlimitedPassDialog
import com.example.ui.components.LimitCategoryFilter
import com.example.ui.components.LimitHitRangeFilter
import com.example.ui.components.usageLimitHitsAdminSection
import com.example.ui.components.formatTimestampShort
import com.example.ui.components.isBusinessGoldForStaff
import com.example.ui.components.rememberPresenceClockMillis
import com.example.ui.components.usernameColor
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.VoxTheme
import com.example.ui.theme.ModAmber
import com.example.ui.theme.PresenceOnlineGreen
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.contrastingForeground
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@Composable
fun SafetyScreen(
    reportsState: UiState<List<SafetyReport>>,
    userProfile: UserProfile?,
    currentUserId: String,
    staffCapabilities: StaffCapabilities,
    staffRoles: List<StaffRole>,
    staffInvites: List<StaffInvite>,
    allUsers: List<UserProfile>,
    allAlerts: List<UserAlert>,
    appConfig: AppConfig = AppConfig(),
    liveRooms: List<ChatRoom> = emptyList(),
    onResolveReport: (reportId: String, status: ReportStatus, note: String, onFinished: (Boolean) -> Unit) -> Unit,
    onUnblockUser: (String) -> Unit,
    onAddStaffInvite: (email: String, displayName: String, staffTier: StaffTier, canEnterInvisible: Boolean) -> Unit,
    onToggleSupportInviteInvisible: (inviteId: String, allow: Boolean) -> Unit,
    onRemoveSupportInvite: (inviteId: String) -> Unit,
    onToggleSupportRoleInvisible: (targetUserId: String, displayName: String, allow: Boolean) -> Unit,
    onSetUserStaffTier: (targetUserId: String, targetName: String, tier: StaffTier, canEnterInvisible: Boolean) -> Unit,
    onAdminEditUser: (
        targetUserId: String,
        displayName: String,
        handle: String,
        bio: String,
        globallyBanned: Boolean,
        disableCreateRoom: Boolean,
        disableEnterRoom: Boolean,
        disableMic: Boolean,
        disableVideo: Boolean,
        suspendedUntilMillis: Long,
        suspensionReason: String,
        pointsBalance: Long?,
        proLifetime: Boolean?,
        disableMessaging: Boolean,
        perkEdits: AdminUserPerkEdits
    ) -> Unit,
    onToggleUserMessagingDisabled: (targetUserId: String, targetName: String, disabled: Boolean) -> Unit = { _, _, _ -> },
    onSuspendUser: (targetUserId: String, targetName: String, minutes: Long, reason: String) -> Unit,
    onSendDirectAlert: (targetUserId: String, targetName: String, title: String, message: String, severity: AlertSeverity) -> Unit,
    onAdminEditAlert: (alertId: String, title: String, message: String, severity: AlertSeverity, reopenForUser: Boolean) -> Unit,
    onAdminDeleteAlert: (alertId: String) -> Unit,
    onUpdateAppConfig: (bannerTitle: String, bannerMessage: String, bannerEnabled: Boolean, trialLoginsEnabled: Boolean, hiddenTabs: List<String>) -> Unit = { _, _, _, _, _ -> },
    onGrantGlobalVipPro: (hours: Int, note: String) -> Unit = { _, _ -> },
    onEndGlobalVipPro: () -> Unit = {},
    onSendUserToRoom: (targetUserId: String, targetName: String, targetRoom: ChatRoom, fromRoomId: String, reason: String) -> Unit = { _, _, _, _, _ -> },
    directoryEntries: List<DirectoryEntry> = emptyList(),
    onSendUserToSupportChat: (
        targetUser: DirectoryEntry,
        supportMember: DirectoryEntry,
        reason: String,
        onSent: () -> Unit
    ) -> Unit = { _, _, _, _ -> },
    appBroadcasts: List<AppBroadcast> = emptyList(),
    onSendAppBroadcast: (
        title: String,
        message: String,
        severity: AlertSeverity,
        onSent: () -> Unit
    ) -> Unit = { _, _, _, _ -> },
    massVoxMessages: List<DirectMessage> = emptyList(),
    onSendMassVoxDm: (
        title: String,
        message: String,
        isUrgentAlert: Boolean,
        attachSenderName: Boolean,
        onSent: () -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    onEditMassVoxMessage: (
        message: DirectMessage,
        newText: String,
        newSenderName: String?,
        onSaved: () -> Unit
    ) -> Unit = { _, _, _, _ -> },
    onDeleteMassVoxMessage: (
        message: DirectMessage,
        onDeleted: () -> Unit
    ) -> Unit = { _, _ -> },
    onClearMassVoxHistory: (
        onFinished: (Boolean) -> Unit
    ) -> Unit = { it(false) },
    onDeleteAppBroadcast: (String) -> Unit = {},
    onBack: (() -> Unit)? = null,
    moderationFiles: List<UserModerationFile> = emptyList(),
    onObserveUserFileNotes: (String) -> Flow<List<UserFileNote>> = { flowOf(emptyList()) },
    onAddStaffNoteToUserFile: (
        targetUserId: String,
        targetName: String,
        noteText: String,
        onSaved: () -> Unit
    ) -> Unit = { _, _, _, _ -> },
    onUpdateUserFileNote: (
        targetUserId: String,
        targetName: String,
        noteId: String,
        updatedText: String,
        onSaved: () -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    onDeleteUserFileNote: (targetUserId: String, targetName: String, noteId: String) -> Unit = { _, _, _ -> },
    onResolveInvestigation: (
        targetUserId: String,
        targetName: String,
        resolutionNote: String,
        resetReportCount: Boolean,
        onResolved: () -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    suspensionRequests: List<SuspensionRequest> = emptyList(),
    onSubmitSuspensionRequest: (
        targetUserId: String,
        targetName: String,
        reason: String,
        onSubmitted: () -> Unit
    ) -> Unit = { _, _, _, _ -> },
    onAdminReviewSuspensionRequest: (
        request: SuspensionRequest,
        decision: SuspensionRequestStatus,
        timedHours: Int,
        adminNote: String,
        onReviewed: () -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    refundReports: List<RefundReport> = emptyList(),
    perkGrants: List<PerkGrant> = emptyList(),
    adminNotifications: List<AdminNotification> = emptyList(),
    allTransactions: List<PointTransaction> = emptyList(),
    allCreatorSubscriptions: List<CreatorSubscription> = emptyList(),
    onIssueRefund: (
        targetUserId: String,
        targetName: String,
        refundType: RefundType,
        itemLabel: String,
        amountCents: Long,
        transactionId: String,
        subscriptionId: String,
        reason: String,
        onIssued: () -> Unit
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onReverseUserGift: (
        tx: PointTransaction,
        returnMode: GiftReturnMode,
        reason: String,
        onFinished: (Boolean) -> Unit
    ) -> Unit = { _, _, _, cb -> cb(false) },
    onProcessPlayChargeback: (
        targetUserId: String,
        targetName: String,
        playOrderId: String,
        refundedAmountCents: Long,
        pointsToClawBack: Long,
        reason: String,
        onFinished: (Boolean) -> Unit
    ) -> Unit = { _, _, _, _, _, _, cb -> cb(false) },
    onResolveRefundAbuseFlag: (
        targetUserId: String,
        restoreFrozenPoints: Boolean
    ) -> Unit = { _, _ -> },
    onAcknowledgeRefundReport: (String) -> Unit = {},
    onMarkAdminNotificationRead: (String) -> Unit = {},
    onResolveDmHelpNotification: (threadId: String, notifId: String) -> Unit = { _, _ -> },
    onAcknowledgePersonalAlert: (String) -> Unit = {},
    isAppOwner: Boolean = false,
    onReportOwnerTamperAttempt: (ownerUserId: String, attemptedAction: String) -> Unit = { _, _ -> },
    onGrantAppPerk: (
        targetUserId: String,
        targetName: String,
        perkType: AppPerkType,
        detailValue: String,
        pointsAmount: Long,
        reason: String,
        onGranted: () -> Unit
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    realStaffCapabilities: StaffCapabilities = staffCapabilities,
    realUserProfile: UserProfile? = userProfile,
    adminPreviewMode: AdminPreviewMode = AdminPreviewMode.ADMIN,
    onSelectAdminPreviewMode: (AdminPreviewMode) -> Unit = {},
    onSaveAdminCustomIdentity: (String, String, String) -> Unit = { _, _, _ -> },
    businessHelpThreads: List<DirectThread> = emptyList(),
    onEnterBusinessHelpDm: (DirectThread, Boolean) -> Unit = { _, _ -> },
    onEnterReportedGroupDmById: (threadId: String, invisible: Boolean) -> Unit = { _, _ -> },
    onEndBusinessHelp: (String) -> Unit = {},
    onLoadUserProfileForRestrictions: suspend (userId: String) -> UserProfile? = { null },
    onUpdateUserFeatureRestrictions: (
        targetUserId: String,
        targetName: String,
        disabledFeatures: List<String>?,
        featureSuspensions: Map<String, Long>,
        reason: String,
        onSaved: () -> Unit
    ) -> Unit = { _, _, _, _, _, _ -> },
    onRemoveUserFromBusinessAccount: (businessOwnerId: String, targetUserId: String, targetName: String, reportId: String) -> Unit = { _, _, _, _ -> },
    onAdminBanReportedDevice: (targetUserId: String, targetName: String, reason: String, reportId: String) -> Unit = { _, _, _, _ -> },
    onSubmitBusinessApprovalRequest: (
        targetUserId: String,
        targetName: String,
        action: BusinessApprovalAction,
        reason: String,
        onSubmitted: () -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    onAdminRevokeBusinessAccount: (targetUserId: String, targetName: String, reason: String) -> Unit = { _, _, _ -> },
    officialVoxChatRoom: ChatRoom? = null,
    onUpdateOfficialVoxChat: (
        enabled: Boolean,
        hiddenFromLobby: Boolean,
        pinLocked: Boolean,
        roomPinCode: String,
        onSaved: () -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    onOpenOfficialVoxChat: () -> Unit = {},
    supportTickets: List<SupportTicket> = emptyList(),
    onCreateSupportTicket: (
        category: SupportTicketCategory,
        subject: String,
        details: String,
        assignedStaffId: String,
        assignedStaffName: String,
        onCreated: () -> Unit
    ) -> Unit = { _, _, _, _, _, _ -> },
    onReplyToSupportTicket: (
        ticketId: String,
        status: SupportTicketStatus,
        staffResponse: String,
        photoBytes: ByteArray?,
        onCompleted: (Boolean) -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    onEditSupportTicket: (
        ticketId: String,
        category: SupportTicketCategory,
        subject: String,
        details: String,
        onSaved: () -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    onDeleteSupportTicket: (
        ticket: SupportTicket,
        onDeleted: () -> Unit
    ) -> Unit = { _, _ -> },
    onCloseSupportTicket: (ticketId: String) -> Unit = {},
    onStartChatWithUser: (
        userId: String,
        displayName: String,
        avatarColorHex: String,
        staffTier: StaffTier
    ) -> Unit = { _, _, _, _ -> },
    onAdminRemoveUserSuspension: (targetUserId: String, targetName: String) -> Unit = { _, _ -> },
    deviceRecords: List<BannedDevice> = emptyList(),
    onAdminResolveDeletedFile: (targetUserId: String, targetName: String, deviceHash: String, keepFile: Boolean) -> Unit = { _, _, _, _ -> },
    onStaffGrantFlaggedDeviceAccess: (deviceHash: String, returningUserName: String) -> Unit = { _, _ -> },
    onStaffMarkFlaggedDeviceRestricted: (deviceHash: String, returningUserName: String, note: String) -> Unit = { _, _, _ -> },
    onStaffBanFlaggedReturningUser: (deviceHash: String, targetUserId: String, targetName: String, reason: String) -> Unit = { _, _, _, _ -> },
    onStaffLiftDeviceSuspension: (deviceHash: String, targetUserId: String, targetName: String) -> Unit = { _, _, _ -> },
    usageLimitHits: List<UsageLimitHit> = emptyList(),
    onDeleteUsageLimitHit: (String) -> Unit = {},
    staffActionLogs: List<StaffActionLog> = emptyList(),
    globalChatNotice: GlobalChatNotice? = null,
    onPublishGlobalChatNotice: (
        category: GlobalNoticeCategory,
        targetScope: GlobalNoticeTarget,
        title: String,
        message: String,
        durationMinutes: Long,
        onDone: (Boolean) -> Unit
    ) -> Unit = { _, _, _, _, _, onDone -> onDone(false) },
    onClearGlobalChatNotice: () -> Unit = {},
    onOpenUserProfile: (String) -> Unit = {},
    onLoadUserCurrentSessions: suspend (userId: String) -> Result<UserCurrentSessionsSnapshot> = {
        Result.failure(IllegalStateException("Sessions inspection unavailable"))
    },
    onStartOwnerInvisiblePttListenIn: (threadId: String, title: String) -> Unit = { _, _ -> },
    onLoadUserDirectThreadsInvisible: suspend (userId: String) -> Result<List<DirectThread>> = {
        Result.failure(IllegalStateException("DM viewer unavailable"))
    },
    onLoadDirectThreadMessagesInvisible: suspend (threadId: String) -> Result<List<DirectMessage>> = {
        Result.failure(IllegalStateException("DM history unavailable"))
    },
    playPendingOrFailedMinutePackCount: Int = 0,
    activeStories: List<ProfilePost> = emptyList(),
    allDirectThreads: List<DirectThread> = emptyList(),
    onOpenLiveRoom: (String) -> Unit = {},
    isClearingStuckRoomUsers: Boolean = false,
    onClearStuckRoomUsers: () -> Unit = {},
    onRunOwnerGreenLightCheck: (suspend () -> List<OwnerSystemHealthPill>)? = null,
    onReconnectPlayBilling: () -> Unit = {}
) {
    val rawReports = (reportsState as? UiState.Success)?.data.orEmpty()
    val reports = remember(rawReports, staffCapabilities.isStaff, currentUserId) {
        if (staffCapabilities.isStaff) rawReports
        else rawReports.filter { it.reporterId == currentUserId }
    }
    val openCount = reports.count { it.statusEnum() == ReportStatus.OPEN }
    val resolvedCount = reports.count { it.statusEnum() != ReportStatus.OPEN }
    val blockedUsers = userProfile?.blockedUserIds.orEmpty()
    val nowMillis = rememberPresenceClockMillis()
    val directoryByUid = remember(directoryEntries) {
        directoryEntries.associateBy { it.userId }
    }
    val staffDirectoryMembers = remember(directoryEntries) {
        directoryEntries.filter { it.tierEnum().isStaff() }
    }

    val staffTierByUid = remember(staffRoles) {
        staffRoles.associate { it.userId to it.tierEnum() }
    }

    var adminConsoleTab by remember { mutableIntStateOf(AdminConsoleDomain.OVERVIEW_TAB_ID) }
    var expandedAppSection by remember { mutableStateOf<String?>(null) } // "vox_chat", "login_banner", "app_tabs"
    var adminReportsSubTab by remember { mutableIntStateOf(0) } // 0=Reports, 1=Suspensions, 2=Mod Files, 3=Devices
    var adminSupportSubFilter by remember { mutableIntStateOf(0) } // 0=All, 1=Open, 2=Resolved, 3=Staff
    var showAdminCreateTicketDialog by remember { mutableStateOf(false) }
    var adminTicketTargetStaff by remember { mutableStateOf<DirectoryEntry?>(null) }
    var adminTicketBeingReplied by remember { mutableStateOf<SupportTicket?>(null) }
    var adminLongPressedTicket by remember { mutableStateOf<SupportTicket?>(null) }
    var adminViewingTicket by remember { mutableStateOf<SupportTicket?>(null) }
    var adminEditingTicket by remember { mutableStateOf<SupportTicket?>(null) }
    var adminDeletingTicket by remember { mutableStateOf<SupportTicket?>(null) }
    val adminSupportStaffMembers = remember(directoryEntries, nowMillis, staffCapabilities.isStaff) {
        directoryEntries
            .filter { it.tierEnum() == StaffTier.ADMIN || it.tierEnum() == StaffTier.SUPPORT }
            .sortedWith(
                compareBy<DirectoryEntry> { if (it.tierEnum() == StaffTier.ADMIN) 0 else 1 }
                    .thenByDescending {
                        it.displayedStatusFor(viewerIsStaff = staffCapabilities.isStaff, nowMillis = nowMillis) == PresenceStatus.ONLINE
                    }
                    .thenBy { it.displayName.lowercase() }
            )
    }
    var limitHitsRangeFilter by remember { mutableStateOf(LimitHitRangeFilter.TODAY) }
    var limitHitsCategoryFilter by remember { mutableStateOf(LimitCategoryFilter.ALL) }
    var showGrantUnlimitedPassDialog by remember { mutableStateOf(false) }
    var selectedLimitHitForQuickAction by remember { mutableStateOf<UsageLimitHit?>(null) }
    var blockedUsersExpanded by remember { mutableStateOf(false) }
    val adminActiveSuspensionsCount = remember(allUsers, moderationFiles, supportTickets, suspensionRequests, nowMillis) {
        val activeUsers = allUsers.count { it.currentlySuspended(nowMillis) || it.globallyBanned }
        val appealCount = supportTickets.count { it.isSuspensionAppeal() }
        val pendingReqCount = suspensionRequests.count { it.statusEnum() == SuspensionRequestStatus.PENDING }
        activeUsers + appealCount + pendingReqCount
    }
    val adminActiveModFilesCount = remember(moderationFiles) {
        moderationFiles.count { !it.deletedAccount } + moderationFiles.count { it.deletedAccount }
    }
    val adminFlaggedDevicesCount = remember(deviceRecords, nowMillis) {
        deviceRecords.count { it.isPendingStaffReview() || it.isTimedSuspended(nowMillis) }
    }
    var supportConsoleTab by remember { mutableIntStateOf(0) }
    var reportQueueFilter by remember { mutableIntStateOf(0) } // 0 = Open, 1 = Resolved, 2 = All
    var resolvingReportIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var inviteEmail by remember { mutableStateOf("") }
    var inviteName by remember { mutableStateOf("") }
    var inviteTier by remember { mutableStateOf(StaffTier.SUPPORT) }
    var inviteAllowInvisible by remember { mutableStateOf(false) }
    var inviteStaffExpanded by remember { mutableStateOf(false) }
    var userSearch by remember { mutableStateOf("") }
    var userMembershipFilter by remember { mutableStateOf(AdminMembershipFilter.ALL) }
    var userSortOption by remember { mutableStateOf(AdminUserSortOption.ONLINE_FIRST) }
    var adminAlertsSubTab by remember { mutableStateOf(AdminAlertsSubTab.INBOX) }
    var billingClawbacksExpanded by remember { mutableStateOf(true) }
    var billingRevenueExpanded by remember { mutableStateOf(true) }
    var billingGiftsExpanded by remember { mutableStateOf(true) }
    var billingGiveawayExpanded by remember { mutableStateOf(false) }
    var billingRefundsExpanded by remember { mutableStateOf(false) }
    var billingPerksExpanded by remember { mutableStateOf(false) }
    var staffPerksGrantsExpanded by remember { mutableStateOf(false) }
    var staffPerksGiftsExpanded by remember { mutableStateOf(true) }
    var staffPerksRefundsExpanded by remember { mutableStateOf(false) }
    var staffPerksMinutePacksExpanded by remember { mutableStateOf(false) }
    var businessSearch by remember { mutableStateOf("") }

    // App Banner, Trial Login & Hidden App Tabs Editor State (synced with Firestore AppConfig)
    var bannerTitleDraft by remember(appConfig.bannerTitle) { mutableStateOf(appConfig.bannerTitle) }
    var bannerMessageDraft by remember(appConfig.bannerMessage) { mutableStateOf(appConfig.bannerMessage) }
    var bannerEnabledDraft by remember(appConfig.bannerEnabled) { mutableStateOf(appConfig.bannerEnabled) }
    var trialLoginsEnabledDraft by remember(appConfig.trialLoginsEnabled) { mutableStateOf(appConfig.trialLoginsEnabled) }
    var hiddenTabsDraft by remember(appConfig.hiddenTabs) { mutableStateOf(appConfig.hiddenTabs.toSet()) }

    // Official VOX CHAT Room Admin Control Draft State
    var voxChatEnabledDraft by remember(officialVoxChatRoom?.status) {
        mutableStateOf(officialVoxChatRoom?.statusEnum() != RoomStatus.CLOSED)
    }
    var voxChatHiddenDraft by remember(officialVoxChatRoom?.hiddenFromLobby) {
        mutableStateOf(officialVoxChatRoom?.hiddenFromLobby == true)
    }
    var voxChatPinLockedDraft by remember(officialVoxChatRoom?.pinLocked) {
        mutableStateOf(officialVoxChatRoom?.pinLocked == true)
    }
    var voxChatPinDraft by remember(officialVoxChatRoom?.roomPinCode) {
        mutableStateOf(officialVoxChatRoom?.roomPinCode.orEmpty())
    }
    var voxChatPinError by remember { mutableStateOf<String?>(null) }

    var userControlsPopupTarget by remember { mutableStateOf<UserProfile?>(null) }
    var userBeingEdited by remember { mutableStateOf<UserProfile?>(null) }
    var userBeingSuspended by remember { mutableStateOf<UserProfile?>(null) }
    var userReceivingAlert by remember { mutableStateOf<UserProfile?>(null) }
    var userBeingTransferred by remember { mutableStateOf<UserProfile?>(null) }
    var userBeingSentToSupport by remember { mutableStateOf<UserProfile?>(null) }
    var alertBeingEdited by remember { mutableStateOf<UserAlert?>(null) }
    var showSendBroadcastDialog by remember { mutableStateOf(false) }
    var showMassVoxDmDialog by remember { mutableStateOf(false) }
    var editingMassVoxMessage by remember { mutableStateOf<DirectMessage?>(null) }
    var deletingMassVoxMessage by remember { mutableStateOf<DirectMessage?>(null) }
    var showClearMassVoxHistoryDialog by remember { mutableStateOf(false) }
    var inspectingModerationFile by remember { mutableStateOf<UserModerationFile?>(null) }
    var resolvingModerationFile by remember { mutableStateOf<UserModerationFile?>(null) }
    var supportRequestTarget by remember { mutableStateOf<DirectoryEntry?>(null) }
    var supportBusinessApprovalTarget by remember { mutableStateOf<Pair<DirectoryEntry, BusinessApprovalAction>?>(null) }
    var adminConfirmRevokeBusinessTarget by remember { mutableStateOf<DirectoryEntry?>(null) }
    var reviewingSuspensionRequest by remember { mutableStateOf<SuspensionRequest?>(null) }
    var showIssueRefundDialog by remember { mutableStateOf(false) }
    var showPlayChargebackDialog by remember { mutableStateOf(false) }
    var playChargebackPrefillUser by remember { mutableStateOf<UserProfile?>(null) }
    var reversingGiftTransaction by remember { mutableStateOf<PointTransaction?>(null) }
    var showGrantPerkDialog by remember { mutableStateOf(false) }
    var confirmRemoveBizUserReport by remember { mutableStateOf<SafetyReport?>(null) }
    var confirmBanDeviceReport by remember { mutableStateOf<SafetyReport?>(null) }
    var featureRestrictionsTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var restrictingFlaggedDevice by remember { mutableStateOf<BannedDevice?>(null) }
    var loadedRestrictionProfile by remember { mutableStateOf<UserProfile?>(null) }
    var isLoadingRestrictionProfile by remember { mutableStateOf(false) }
    var sessionsInspectTarget by remember { mutableStateOf<UserProfile?>(null) }
    var ownerDmListTarget by remember { mutableStateOf<UserProfile?>(null) }
    var ownerDmHistorySelection by remember { mutableStateOf<Pair<UserProfile, DirectThread>?>(null) }
    var showLiveRoomsPulseDialog by remember { mutableStateOf(false) }

    val activeLiveRooms = remember(liveRooms, officialVoxChatRoom) {
        val combined = buildList {
            addAll(liveRooms)
            if (officialVoxChatRoom != null && liveRooms.none { it.id == officialVoxChatRoom.id }) {
                add(officialVoxChatRoom)
            }
        }
        combined
            .filter { it.statusEnum() == RoomStatus.LIVE }
            .sortedWith(
                compareByDescending<ChatRoom> { it.isOfficialVoxChatRoom() }
                    .thenByDescending { it.participantCount }
                    .thenBy { it.displayTitle().lowercase() }
            )
    }

    val signupCutoffMillis = nowMillis - 24L * 60L * 60L * 1000L
    val newSignups24hCount = remember(allUsers, directoryByUid, signupCutoffMillis) {
        allUsers.count { user ->
            val createdMs = user.createdAt?.toDate()?.time
                ?: directoryByUid[user.userId]?.createdAt?.toDate()?.time
                ?: 0L
            createdMs >= signupCutoffMillis
        }
    }

    val failedOrPendingMinutePackReceiptsCount = remember(
        allTransactions,
        refundReports,
        playPendingOrFailedMinutePackCount
    ) {
        val flaggedMinutePackTxs = allTransactions.filter { tx ->
            tx.typeEnum().isMinutePackTransaction() &&
                (tx.frozen || (tx.playProductId.isNotBlank() && tx.playOrderId.isBlank()))
        }
        val flaggedMinutePackTxIds = flaggedMinutePackTxs
            .mapNotNull { it.id.takeIf(String::isNotBlank) }
            .toSet()

        val unackedMinutePackRefundReports = refundReports.count { report ->
            val isMinutePackLabel = report.itemLabel.contains("minute", ignoreCase = true) ||
                report.itemLabel.contains("ptt", ignoreCase = true) ||
                report.itemLabel.contains("voice", ignoreCase = true)
            val matchesMinutePackTx = report.transactionId.isNotBlank() &&
                allTransactions.any { tx ->
                    tx.id == report.transactionId && tx.typeEnum().isMinutePackTransaction()
                }
            val alreadyCounted = report.transactionId.isNotBlank() &&
                flaggedMinutePackTxIds.contains(report.transactionId)
            !report.acknowledgedByAdmin && (isMinutePackLabel || matchesMinutePackTx) && !alreadyCounted
        }

        flaggedMinutePackTxs.size + unackedMinutePackRefundReports + playPendingOrFailedMinutePackCount
    }

    val adminPulseMetrics = remember(
        activeLiveRooms.size,
        openCount,
        newSignups24hCount,
        failedOrPendingMinutePackReceiptsCount
    ) {
        AdminPulseHealthMetrics(
            activeLiveRoomsCount = activeLiveRooms.size,
            openReportsCount = openCount,
            newSignups24hCount = newSignups24hCount,
            failedOrPendingMinutePackReceiptsCount = failedOrPendingMinutePackReceiptsCount
        )
    }

    val safetyContext = LocalContext.current
    val greenLightScope = rememberCoroutineScope()
    var greenLightPills by remember {
        mutableStateOf(OwnerGreenLightChecker.initialCheckingPills(safetyContext))
    }
    var isGreenLightChecking by remember { mutableStateOf(false) }
    var greenLightLastCheckedAtMillis by remember { mutableLongStateOf(0L) }

    fun triggerOwnerGreenLightCheck() {
        if (isGreenLightChecking) return
        greenLightScope.launch {
            isGreenLightChecking = true
            greenLightPills = OwnerGreenLightChecker.initialCheckingPills(safetyContext)
            val results = runCatching {
                onRunOwnerGreenLightCheck?.invoke()
                    ?: OwnerGreenLightChecker.runAllChecks(
                        context = safetyContext,
                        playBillingManager = null
                    )
            }.getOrElse {
                OwnerGreenLightChecker.initialCheckingPills(safetyContext)
            }
            greenLightPills = results
            greenLightLastCheckedAtMillis = System.currentTimeMillis()
            isGreenLightChecking = false
        }
    }

    LaunchedEffect(staffCapabilities.isAdmin, isAppOwner, currentUserId) {
        if (staffCapabilities.isAdmin) {
            triggerOwnerGreenLightCheck()
            OrphanedMediaCleanupPrefs.ensureLoaded(safetyContext)
            OrphanedMediaCleanupWorker.syncScheduleFromPrefs(
                context = safetyContext,
                replaceExisting = false
            )
        }
    }

    val storageGcSnapshot by OrphanedMediaCleanupPrefs.snapshotFlow.collectAsStateWithLifecycle()
    var isStorageGcRunning by remember { mutableStateOf(false) }
    var overviewStorageGcExpanded by remember { mutableStateOf(false) }

    fun runStorageGarbageCollector(dryRun: Boolean) {
        if (isStorageGcRunning) return
        greenLightScope.launch {
            isStorageGcRunning = true
            runCatching {
                OrphanedMediaCleanupWorker.runManualCheck(
                    context = safetyContext,
                    dryRun = dryRun
                )
            }
            isStorageGcRunning = false
        }
    }

    var featureAdoptionExpanded by remember { mutableStateOf(true) }
    val lockscreenPttLabel = stringResource(R.string.admin_adoption_feature_lockscreen_ptt)
    val volumeDownLabel = stringResource(R.string.admin_adoption_feature_volume_down)
    val voiceToTextLabel = stringResource(R.string.admin_adoption_feature_voice_to_text)
    val storiesLabel = stringResource(R.string.admin_adoption_feature_stories)
    val giftingLabel = stringResource(R.string.admin_adoption_feature_gifting)
    val lockscreenPttHint = stringResource(R.string.admin_adoption_hint_lockscreen_ptt)
    val volumeDownHint = stringResource(R.string.admin_adoption_hint_volume_down)
    val voiceToTextHint = stringResource(R.string.admin_adoption_hint_voice_to_text)
    val storiesHint = stringResource(R.string.admin_adoption_hint_stories)
    val giftingHint = stringResource(R.string.admin_adoption_hint_gifting)

    val featureAdoptionMetrics = remember(
        allUsers,
        activeStories,
        allDirectThreads,
        allTransactions,
        lockscreenPttLabel,
        volumeDownLabel,
        voiceToTextLabel,
        storiesLabel,
        giftingLabel
    ) {
        val validUserIds = allUsers.mapNotNull { it.userId.takeIf(String::isNotBlank) }.toSet()
        val totalTrackedUsers = validUserIds.size

        fun adoptedByMask(bit: Long): MutableSet<String> = allUsers
            .asSequence()
            .filter { user ->
                val mask = user.usageQuota[UsageQuotaManager.KEY_FEATURE_ADOPTION_MASK] ?: 0L
                user.userId.isNotBlank() && (mask and bit) != 0L
            }
            .map { it.userId }
            .toMutableSet()

        val lockscreenAdopters = adoptedByMask(UsageQuotaManager.FEATURE_BIT_LOCKSCREEN_PTT)
        val volumeDownAdopters = adoptedByMask(UsageQuotaManager.FEATURE_BIT_VOLUME_DOWN_TRIGGER)

        val voiceToTextAdopters = adoptedByMask(UsageQuotaManager.FEATURE_BIT_VOICE_TO_TEXT).apply {
            allDirectThreads.forEach { thread ->
                thread.pttVoiceToTextUserIds.forEach { uid ->
                    if (uid in validUserIds) add(uid)
                }
                thread.pttDndUserIds.forEach { uid ->
                    if (uid in validUserIds) add(uid)
                }
            }
        }

        val storiesAdopters = adoptedByMask(UsageQuotaManager.FEATURE_BIT_STORIES).apply {
            activeStories.forEach { story ->
                if (story.authorId in validUserIds) add(story.authorId)
            }
            allUsers.forEach { user ->
                if (user.userId in validUserIds &&
                    (user.storyFriendsOnly || user.discoveryPhotoTimestamps.isNotEmpty())
                ) {
                    add(user.userId)
                }
            }
        }

        val giftingAdopters = adoptedByMask(UsageQuotaManager.FEATURE_BIT_GIFTING).apply {
            allTransactions.forEach { tx ->
                if (tx.typeEnum().isUserGiftTransaction() && tx.buyerId in validUserIds) {
                    add(tx.buyerId)
                }
            }
        }

        listOf(
            AdminFeatureAdoptionMetric(
                id = "lockscreen_ptt",
                title = lockscreenPttLabel,
                adoptedCount = lockscreenAdopters.size,
                totalUsersCount = totalTrackedUsers,
                settingsLocationHint = lockscreenPttHint,
                icon = Icons.Rounded.PhonelinkLock,
                accentColor = VoiceCyan,
                testTag = "admin_adoption_bar_lockscreen_ptt"
            ),
            AdminFeatureAdoptionMetric(
                id = "volume_down_trigger",
                title = volumeDownLabel,
                adoptedCount = volumeDownAdopters.size,
                totalUsersCount = totalTrackedUsers,
                settingsLocationHint = volumeDownHint,
                icon = Icons.AutoMirrored.Rounded.VolumeDown,
                accentColor = ModAmber,
                testTag = "admin_adoption_bar_volume_down"
            ),
            AdminFeatureAdoptionMetric(
                id = "voice_to_text",
                title = voiceToTextLabel,
                adoptedCount = voiceToTextAdopters.size,
                totalUsersCount = totalTrackedUsers,
                settingsLocationHint = voiceToTextHint,
                icon = Icons.Rounded.RecordVoiceOver,
                accentColor = SafetyEmerald,
                testTag = "admin_adoption_bar_voice_to_text"
            ),
            AdminFeatureAdoptionMetric(
                id = "stories",
                title = storiesLabel,
                adoptedCount = storiesAdopters.size,
                totalUsersCount = totalTrackedUsers,
                settingsLocationHint = storiesHint,
                icon = Icons.Rounded.AutoStories,
                accentColor = VoiceCyan,
                testTag = "admin_adoption_bar_stories"
            ),
            AdminFeatureAdoptionMetric(
                id = "gifting",
                title = giftingLabel,
                adoptedCount = giftingAdopters.size,
                totalUsersCount = totalTrackedUsers,
                settingsLocationHint = giftingHint,
                icon = Icons.Rounded.CardGiftcard,
                accentColor = LiveCoral,
                testTag = "admin_adoption_bar_gifting"
            )
        )
    }

    val adminTabHistory = remember { mutableStateListOf<Pair<Int, Int>>() }
    val supportTabHistory = remember { mutableStateListOf<Int>() }
    fun navigateAdminTab(nextTab: Int, nextSubTab: Int = adminReportsSubTab) {
        val safeNextTab = if (nextTab == 5) 0 else nextTab
        if (safeNextTab != adminConsoleTab || nextSubTab != adminReportsSubTab) {
            adminTabHistory.add(adminConsoleTab to adminReportsSubTab)
            if (adminTabHistory.size > 20) adminTabHistory.removeAt(0)
            adminConsoleTab = safeNextTab
            adminReportsSubTab = nextSubTab
        }
    }
    fun navigateSupportTab(nextTab: Int) {
        if (nextTab != supportConsoleTab) {
            supportTabHistory.add(supportConsoleTab)
            if (supportTabHistory.size > 20) supportTabHistory.removeAt(0)
            supportConsoleTab = nextTab
        }
    }

    val hasOpenSafetyDialogOrFilter = showGrantUnlimitedPassDialog ||
        selectedLimitHitForQuickAction != null ||
        userControlsPopupTarget != null ||
        userBeingEdited != null ||
        userBeingSuspended != null ||
        userReceivingAlert != null ||
        userBeingTransferred != null ||
        userBeingSentToSupport != null ||
        alertBeingEdited != null ||
        showSendBroadcastDialog ||
        showMassVoxDmDialog ||
        editingMassVoxMessage != null ||
        deletingMassVoxMessage != null ||
        inspectingModerationFile != null ||
        resolvingModerationFile != null ||
        supportRequestTarget != null ||
        supportBusinessApprovalTarget != null ||
        adminConfirmRevokeBusinessTarget != null ||
        reviewingSuspensionRequest != null ||
        showIssueRefundDialog ||
        showPlayChargebackDialog ||
        reversingGiftTransaction != null ||
        showGrantPerkDialog ||
        confirmRemoveBizUserReport != null ||
        confirmBanDeviceReport != null ||
        featureRestrictionsTarget != null ||
        restrictingFlaggedDevice != null ||
        sessionsInspectTarget != null ||
        ownerDmListTarget != null ||
        ownerDmHistorySelection != null ||
        showLiveRoomsPulseDialog ||
        expandedAppSection != null ||
        blockedUsersExpanded ||
        userMembershipFilter != AdminMembershipFilter.ALL ||
        userSearch.isNotEmpty() ||
        businessSearch.isNotEmpty()

    val canStepSafetyTabBack = when {
        staffCapabilities.isAdmin -> adminTabHistory.isNotEmpty() || adminConsoleTab != AdminConsoleDomain.OVERVIEW_TAB_ID || adminReportsSubTab != 0
        staffCapabilities.isSupport -> supportTabHistory.isNotEmpty() || supportConsoleTab != 0
        else -> false
    }

    BackHandler(enabled = hasOpenSafetyDialogOrFilter || canStepSafetyTabBack || onBack != null) {
        when {
            showLiveRoomsPulseDialog -> showLiveRoomsPulseDialog = false
            ownerDmHistorySelection != null -> ownerDmHistorySelection = null
            ownerDmListTarget != null -> ownerDmListTarget = null
            sessionsInspectTarget != null -> sessionsInspectTarget = null
            restrictingFlaggedDevice != null -> restrictingFlaggedDevice = null
            featureRestrictionsTarget != null -> featureRestrictionsTarget = null
            confirmBanDeviceReport != null -> confirmBanDeviceReport = null
            confirmRemoveBizUserReport != null -> confirmRemoveBizUserReport = null
            showGrantPerkDialog -> showGrantPerkDialog = false
            reversingGiftTransaction != null -> reversingGiftTransaction = null
            showPlayChargebackDialog -> {
                showPlayChargebackDialog = false
                playChargebackPrefillUser = null
            }
            showIssueRefundDialog -> showIssueRefundDialog = false
            reviewingSuspensionRequest != null -> reviewingSuspensionRequest = null
            adminConfirmRevokeBusinessTarget != null -> adminConfirmRevokeBusinessTarget = null
            supportBusinessApprovalTarget != null -> supportBusinessApprovalTarget = null
            supportRequestTarget != null -> supportRequestTarget = null
            resolvingModerationFile != null -> resolvingModerationFile = null
            inspectingModerationFile != null -> inspectingModerationFile = null
            deletingMassVoxMessage != null -> deletingMassVoxMessage = null
            editingMassVoxMessage != null -> editingMassVoxMessage = null
            showMassVoxDmDialog -> showMassVoxDmDialog = false
            showSendBroadcastDialog -> showSendBroadcastDialog = false
            alertBeingEdited != null -> alertBeingEdited = null
            userBeingSentToSupport != null -> userBeingSentToSupport = null
            userBeingTransferred != null -> userBeingTransferred = null
            userReceivingAlert != null -> userReceivingAlert = null
            userBeingSuspended != null -> userBeingSuspended = null
            userBeingEdited != null -> userBeingEdited = null
            userControlsPopupTarget != null -> userControlsPopupTarget = null
            selectedLimitHitForQuickAction != null -> selectedLimitHitForQuickAction = null
            showGrantUnlimitedPassDialog -> showGrantUnlimitedPassDialog = false
            expandedAppSection != null -> expandedAppSection = null
            blockedUsersExpanded -> blockedUsersExpanded = false
            userSearch.isNotEmpty() -> userSearch = ""
            userMembershipFilter != AdminMembershipFilter.ALL -> userMembershipFilter = AdminMembershipFilter.ALL
            businessSearch.isNotEmpty() -> businessSearch = ""
            staffCapabilities.isAdmin && adminTabHistory.isNotEmpty() -> {
                val (prevTab, prevSubTab) = adminTabHistory.removeAt(adminTabHistory.lastIndex)
                adminConsoleTab = prevTab
                adminReportsSubTab = prevSubTab
            }
            staffCapabilities.isAdmin && (adminConsoleTab != AdminConsoleDomain.OVERVIEW_TAB_ID || adminReportsSubTab != 0) -> {
                adminConsoleTab = AdminConsoleDomain.OVERVIEW_TAB_ID
                adminReportsSubTab = 0
            }
            staffCapabilities.isSupport && !staffCapabilities.isAdmin && supportTabHistory.isNotEmpty() -> {
                supportConsoleTab = supportTabHistory.removeAt(supportTabHistory.lastIndex)
            }
            staffCapabilities.isSupport && !staffCapabilities.isAdmin && supportConsoleTab != 0 -> {
                supportConsoleTab = 0
            }
            else -> onBack?.invoke()
        }
    }

    val profileByUid = remember(allUsers) { allUsers.associateBy { it.userId } }

    LaunchedEffect(featureRestrictionsTarget) {
        val target = featureRestrictionsTarget
        if (target == null) {
            loadedRestrictionProfile = null
            isLoadingRestrictionProfile = false
        } else {
            val cached = profileByUid[target.first]
            loadedRestrictionProfile = cached
            isLoadingRestrictionProfile = cached == null
            val fresh = onLoadUserProfileForRestrictions(target.first)
            if (fresh != null) {
                loadedRestrictionProfile = fresh
            }
            isLoadingRestrictionProfile = false
        }
    }

    // Derive all Business Accounts from directoryEntries (visible to BOTH Support Staff & App Admins)
    // and merge any Admin-loaded UserProfile records not yet in directoryEntries.
    val businessAccounts = remember(directoryEntries, allUsers, nowMillis, staffTierByUid) {
        val fromDir = directoryEntries.filter { it.isBusinessAccount(nowMillis) }
        val knownUids = fromDir.map { it.userId }.toSet()
        val extraFromUsers = allUsers
            .filter { prof ->
                val t = staffTierByUid[prof.userId] ?: StaffTier.USER
                prof.userId !in knownUids && prof.isBusinessAccount(t, nowMillis)
            }
            .map { prof ->
                DirectoryEntry(
                    id = prof.userId,
                    userId = prof.userId,
                    displayName = prof.displayName,
                    handle = prof.handle,
                    bio = prof.bio,
                    avatarColorHex = prof.avatarColorHex,
                    photoBase64 = prof.photoBase64,
                    proMember = prof.proMember,
                    proExpiresAtMillis = prof.proExpiresAtMillis,
                    proLifetime = prof.proLifetime,
                    proTier = prof.proTier,
                    disableMessaging = prof.disableMessaging,
                    companySubAccount = prof.companySubAccount
                )
            }
        (fromDir + extraFromUsers).sortedBy { it.displayName.lowercase() }
    }
    val businessUserIds = remember(businessAccounts) { businessAccounts.map { it.userId }.toSet() }
    val filteredBusinessAccounts = remember(businessAccounts, businessSearch) {
        val q = businessSearch.trim()
        if (q.isEmpty()) businessAccounts
        else businessAccounts.filter {
            it.displayName.contains(q, ignoreCase = true) ||
                it.handle.contains(q, ignoreCase = true) ||
                it.bio.contains(q, ignoreCase = true)
        }
    }

    val membershipCounts = remember(allUsers, staffTierByUid, currentUserId, nowMillis) {
        var free = 0
        var voxPro = 0
        var vipPro = 0
        allUsers.forEach { user ->
            val effStaffTier = if (user.userId == currentUserId) {
                StaffTier.ADMIN
            } else {
                staffTierByUid[user.userId] ?: StaffTier.USER
            }
            if (!effStaffTier.isStaff()) {
                when (resolveAdminMemberTier(user, effStaffTier, nowMillis)) {
                    ProTier.FREE -> free++
                    ProTier.PRO -> voxPro++
                    ProTier.VIP_PRO, ProTier.BUSINESS -> vipPro++
                }
            }
        }
        Triple(free, voxPro, vipPro)
    }

    val modFileByUid = remember(moderationFiles) { moderationFiles.associateBy { it.userId } }

    val filteredUsers = remember(
        allUsers,
        userSearch,
        userMembershipFilter,
        userSortOption,
        staffTierByUid,
        directoryByUid,
        modFileByUid,
        currentUserId,
        nowMillis
    ) {
        val q = userSearch.trim()
        val matched = allUsers.filter { user ->
            val effStaffTier = if (user.userId == currentUserId) {
                StaffTier.ADMIN
            } else {
                staffTierByUid[user.userId] ?: StaffTier.USER
            }
            val memberTier = resolveAdminMemberTier(user, effStaffTier, nowMillis)
            val matchesMembership = when (userMembershipFilter) {
                AdminMembershipFilter.ALL -> true
                AdminMembershipFilter.FREE -> !effStaffTier.isStaff() && memberTier == ProTier.FREE
                AdminMembershipFilter.VOX_PRO -> !effStaffTier.isStaff() && memberTier == ProTier.PRO
                AdminMembershipFilter.VIP_PRO -> !effStaffTier.isStaff() && (memberTier == ProTier.VIP_PRO || memberTier == ProTier.BUSINESS)
            }
            val matchesQuery = q.isEmpty() ||
                user.displayName.contains(q, ignoreCase = true) ||
                (effStaffTier != StaffTier.ADMIN && user.handle.contains(q, ignoreCase = true))
            matchesMembership && matchesQuery
        }

        when (userSortOption) {
            AdminUserSortOption.ONLINE_FIRST -> matched.sortedWith(
                compareBy<UserProfile> { user ->
                    val status = directoryByUid[user.userId]?.displayedStatusFor(
                        viewerIsStaff = true,
                        nowMillis = nowMillis
                    ) ?: if (directoryByUid[user.userId]?.isCurrentlyOnline(nowMillis) == true) {
                        PresenceStatus.ONLINE
                    } else {
                        PresenceStatus.OFFLINE
                    }
                    when (status) {
                        PresenceStatus.ONLINE -> 0
                        PresenceStatus.IDLE -> 1
                        PresenceStatus.OFFLINE -> 2
                    }
                }.thenBy { it.displayName.lowercase() }
            )
            AdminUserSortOption.NEWEST -> matched.sortedWith(
                compareByDescending<UserProfile> { user ->
                    user.createdAt?.toDate()?.time
                        ?: directoryByUid[user.userId]?.createdAt?.toDate()?.time
                        ?: 0L
                }.thenBy { it.displayName.lowercase() }
            )
            AdminUserSortOption.NAME_ASC -> matched.sortedBy { it.displayName.lowercase() }
            AdminUserSortOption.RESTRICTED -> matched.sortedWith(
                compareByDescending<UserProfile> { user ->
                    val modReports = modFileByUid[user.userId]?.reportCount ?: 0
                    val hasRestriction = user.disableCreateRoom ||
                        user.disableEnterRoom ||
                        user.disableMic ||
                        user.disableVideo ||
                        user.disableMessaging ||
                        user.activeFeatureRestrictionBadges(nowMillis).isNotEmpty()
                    when {
                        user.globallyBanned -> 400 + modReports
                        user.currentlySuspended(nowMillis) -> 300 + modReports
                        hasRestriction -> 200 + modReports
                        modReports > 0 -> 100 + modReports
                        else -> 0
                    }
                }.thenBy { it.displayName.lowercase() }
            )
            AdminUserSortOption.MOST_ACTIVE -> matched.sortedWith(
                compareByDescending<UserProfile> { it.totalTimeSpentSec }
                    .thenBy { it.displayName.lowercase() }
            )
        }
    }

    val baseColorScheme = MaterialTheme.colorScheme
    val isDarkPalette = baseColorScheme.background.luminance() < 0.5f
    val ownerConsoleColorScheme = remember(baseColorScheme, isDarkPalette, staffCapabilities.isAdmin) {
        if (!staffCapabilities.isAdmin) {
            baseColorScheme
        } else if (isDarkPalette) {
            baseColorScheme.copy(
                primary = Color(0xFF3898FF),
                onPrimary = Color(0xFF00244D),
                primaryContainer = Color(0xFF0B2F59),
                onPrimaryContainer = Color(0xFFD6E9FF),
                secondary = Color(0xFF3898FF),
                onSecondary = Color(0xFF00244D),
                secondaryContainer = Color(0xFF0B2F59),
                onSecondaryContainer = Color(0xFFD6E9FF),
                tertiary = Color(0xFF3898FF),
                tertiaryContainer = Color(0xFF0B2F59)
            )
        } else {
            baseColorScheme.copy(
                primary = Color(0xFF007AFF),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFE5F1FF),
                onPrimaryContainer = Color(0xFF004999),
                secondary = Color(0xFF007AFF),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFE5F1FF),
                onSecondaryContainer = Color(0xFF004999),
                tertiary = Color(0xFF007AFF),
                tertiaryContainer = Color(0xFFE5F1FF)
            )
        }
    }

    MaterialTheme(colorScheme = ownerConsoleColorScheme) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(start = 0.dp, end = 0.dp, top = 0.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            if (!staffCapabilities.isAdmin) {
                item(key = "header") {
                    VoxChatBlockRow {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onBack != null) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("safety_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Safety Center",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                StaffTierBadge(tier = staffCapabilities.tier)
                            }
                            Text(
                                text = "Incident reports, community shield & personal blocklist",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    }
                }
            }

            if (realStaffCapabilities.isAdmin && !staffCapabilities.isAdmin) {
                item(key = "admin_sandbox_control_preview_banner") {
                    AdminSandboxControlCard(
                        realProfile = realUserProfile,
                        previewMode = adminPreviewMode,
                        onSelectPreviewMode = onSelectAdminPreviewMode,
                        onSaveCustomIdentity = onSaveAdminCustomIdentity
                    )
                }
            }

            // Full Admin Command Console (only visible to App Administrators)
            if (staffCapabilities.isAdmin) {
                val pendingSuspCount = suspensionRequests.count { it.statusEnum() == SuspensionRequestStatus.PENDING }
                val pendingAppealsCount = supportTickets.count { it.isSuspensionAppeal() && it.staffResponse.isBlank() }
                val activeInvCount = moderationFiles.count { !it.deletedAccount && (it.investigationActive || it.suspendedUntilInvestigationResolved) }
                val pendingFlaggedDevCount = deviceRecords.count { it.isPendingStaffReview() || it.isTimedSuspended(nowMillis) }
                val pendingDeletedFilesCount = moderationFiles.count { it.deletedAccount && !it.deletedFileDecision.equals("KEPT", ignoreCase = true) }
                val unreadAdminNotifCount = adminNotifications.count { !it.read }
                val unreadPersonalAlerts = allAlerts.filter { it.targetUserId == currentUserId && !it.acknowledged }
                val openSupportTicketsCount = supportTickets.count { it.statusEnum() != SupportTicketStatus.RESOLVED }
                val reportsTabBadge = openCount + pendingSuspCount + pendingAppealsCount + activeInvCount + pendingFlaggedDevCount + pendingDeletedFilesCount
                val alertsTabBadge = unreadAdminNotifCount + unreadPersonalAlerts.size
                val totalAdminNeedsAttention = reportsTabBadge + alertsTabBadge + openSupportTicketsCount
                val todayUtcKey = UsageQuotaManager.currentUtcDateString(nowMillis)
                val todayUniqueLimitUsers = usageLimitHits
                    .filter { it.dateKey == todayUtcKey }
                    .map { it.userId }
                    .distinct()
                    .size
                val onlineUsersCount = allUsers.count {
                    directoryByUid[it.userId]?.isCurrentlyOnline(nowMillis) == true
                }
                val attentionShortcuts = buildList {
                    if (openCount > 0) {
                        add(
                            AdminAttentionShortcutItem(
                                label = if (openCount == 1) "Open Report" else "Open Reports",
                                count = openCount,
                                severityTint = LiveCoral,
                                testTag = "admin_attention_open_reports"
                            ) {
                                navigateAdminTab(1, 0)
                                reportQueueFilter = 0
                            }
                        )
                    }
                    if (pendingSuspCount > 0) {
                        add(
                            AdminAttentionShortcutItem(
                                label = if (pendingSuspCount == 1) "Suspension Request" else "Suspension Requests",
                                count = pendingSuspCount,
                                severityTint = LiveCoral,
                                testTag = "admin_attention_susp_requests"
                            ) {
                                navigateAdminTab(1, 1)
                            }
                        )
                    }
                    if (pendingAppealsCount > 0) {
                        add(
                            AdminAttentionShortcutItem(
                                label = if (pendingAppealsCount == 1) "Appeal" else "Appeals",
                                count = pendingAppealsCount,
                                severityTint = ModAmber,
                                testTag = "admin_attention_appeals"
                            ) {
                                navigateAdminTab(1, 1)
                            }
                        )
                    }
                    if (activeInvCount > 0) {
                        add(
                            AdminAttentionShortcutItem(
                                label = if (activeInvCount == 1) "Investigation" else "Investigations",
                                count = activeInvCount,
                                severityTint = ModAmber,
                                testTag = "admin_attention_investigations"
                            ) {
                                navigateAdminTab(1, 2)
                            }
                        )
                    }
                    if (pendingFlaggedDevCount > 0) {
                        add(
                            AdminAttentionShortcutItem(
                                label = if (pendingFlaggedDevCount == 1) "Flagged Device" else "Flagged Devices",
                                count = pendingFlaggedDevCount,
                                severityTint = ModAmber,
                                testTag = "admin_attention_devices"
                            ) {
                                navigateAdminTab(1, 3)
                            }
                        )
                    }
                    if (pendingDeletedFilesCount > 0) {
                        add(
                            AdminAttentionShortcutItem(
                                label = if (pendingDeletedFilesCount == 1) "Deleted File" else "Deleted Files",
                                count = pendingDeletedFilesCount,
                                severityTint = VoiceCyan,
                                testTag = "admin_attention_deleted_files"
                            ) {
                                navigateAdminTab(1, 2)
                            }
                        )
                    }
                    if (unreadAdminNotifCount > 0) {
                        add(
                            AdminAttentionShortcutItem(
                                label = if (unreadAdminNotifCount == 1) "Admin Alert" else "Admin Alerts",
                                count = unreadAdminNotifCount,
                                severityTint = LiveCoral,
                                testTag = "admin_attention_admin_alerts"
                            ) {
                                adminAlertsSubTab = AdminAlertsSubTab.INBOX
                                navigateAdminTab(3)
                            }
                        )
                    }
                    if (unreadPersonalAlerts.isNotEmpty()) {
                        add(
                            AdminAttentionShortcutItem(
                                label = if (unreadPersonalAlerts.size == 1) "Personal Alert" else "Personal Alerts",
                                count = unreadPersonalAlerts.size,
                                severityTint = LiveCoral,
                                testTag = "admin_attention_personal_alerts"
                            ) {
                                adminAlertsSubTab = AdminAlertsSubTab.INBOX
                                navigateAdminTab(3)
                            }
                        )
                    }
                    if (openSupportTicketsCount > 0) {
                        add(
                            AdminAttentionShortcutItem(
                                label = if (openSupportTicketsCount == 1) "Support Ticket" else "Support Tickets",
                                count = openSupportTicketsCount,
                                severityTint = LiveCoral,
                                testTag = "admin_attention_support_tickets"
                            ) {
                                adminSupportSubFilter = 1
                                navigateAdminTab(10)
                            }
                        )
                    }
                }

                val ownerMorningCoffeeMetrics = run {
                    val activePttThreadsCount = allDirectThreads.count { thread ->
                        !thread.voxOfficial &&
                            !thread.groupDisabled &&
                            (
                                thread.pttEnabledUserIds.isNotEmpty() ||
                                    thread.alwaysPttUserIds.isNotEmpty() ||
                                    thread.groupAlwaysPttEnabled ||
                                    thread.targetedPttActive
                                )
                    }
                    val subsTxs24h = allTransactions.filter { tx ->
                        val createdMs = tx.createdAt?.toDate()?.time ?: 0L
                        val txType = tx.typeEnum()
                        !tx.refunded &&
                            !tx.frozen &&
                            createdMs >= signupCutoffMillis &&
                            (
                                txType == PointTransactionType.PRO_MEMBERSHIP ||
                                    txType == PointTransactionType.VIP_PRO_MEMBERSHIP ||
                                    txType == PointTransactionType.BUSINESS_MEMBERSHIP ||
                                    txType == PointTransactionType.SUBSCRIBE_CREATOR
                                )
                    }
                    val subsTxRevenueCents24h = subsTxs24h.sumOf { tx ->
                        if (tx.grossCents > 0L) tx.grossCents
                        else when (tx.typeEnum()) {
                            PointTransactionType.PRO_MEMBERSHIP -> 799L
                            PointTransactionType.VIP_PRO_MEMBERSHIP -> 1599L
                            PointTransactionType.BUSINESS_MEMBERSHIP -> 9999L
                            PointTransactionType.SUBSCRIBE_CREATOR -> 1500L
                            else -> 0L
                        }
                    }
                    val creatorSubPairsAlreadyInTx = subsTxs24h
                        .filter { it.typeEnum() == PointTransactionType.SUBSCRIBE_CREATOR }
                        .map { "${it.buyerId}_${it.creatorId}" }
                        .toSet()
                    val extraCreatorSubsCents24h = allCreatorSubscriptions.sumOf { sub ->
                        val createdMs = sub.createdAt?.toDate()?.time ?: 0L
                        val key = "${sub.subscriberId}_${sub.creatorId}"
                        if (!sub.refunded && createdMs >= signupCutoffMillis && key !in creatorSubPairsAlreadyInTx) {
                            sub.priceCents.coerceAtLeast(0L)
                        } else {
                            0L
                        }
                    }
                    val minutePacksRevenueCents24h = allTransactions.sumOf { tx ->
                        val createdMs = tx.createdAt?.toDate()?.time ?: 0L
                        if (!tx.refunded &&
                            !tx.frozen &&
                            createdMs >= signupCutoffMillis &&
                            tx.typeEnum().isMinutePackTransaction()
                        ) {
                            if (tx.grossCents > 0L) {
                                tx.grossCents
                            } else {
                                MinutePackType.fromProductId(tx.playProductId)?.priceCents
                                    ?: MinutePackType.fromRaw(tx.postId)?.priceCents
                                    ?: 0L
                            }
                        } else {
                            0L
                        }
                    }
                    val openUrgentSafetyReports = reports.count { report ->
                        if (report.statusEnum() != ReportStatus.OPEN) return@count false
                        when (report.categoryEnum()) {
                            ReportCategory.HARASSMENT,
                            ReportCategory.HATE_SPEECH,
                            ReportCategory.INAPPROPRIATE_MEDIA -> true
                            else -> report.details.contains("urgent", ignoreCase = true) ||
                                report.details.contains("threat", ignoreCase = true)
                        }
                    }
                    val openSafetyTickets = supportTickets.count { ticket ->
                        ticket.statusEnum() != SupportTicketStatus.RESOLVED &&
                            ticket.categoryEnum() == SupportTicketCategory.SAFETY
                    }
                    OwnerMorningCoffeeKpiMetrics(
                        liveOnlineUsersCount = onlineUsersCount,
                        activePttThreadsCount = activePttThreadsCount,
                        activeLiveRoomsCount = activeLiveRooms.size,
                        newSignups24hCount = newSignups24hCount,
                        dailySubsRevenueCents = subsTxRevenueCents24h + extraCreatorSubsCents24h,
                        dailyMinutePacksRevenueCents = minutePacksRevenueCents24h,
                        openUrgentReportsCount = openUrgentSafetyReports + openSafetyTickets,
                        totalOpenReportsCount = openCount
                    )
                }

                item(key = "admin_console_header") {
                    AdminConsoleCommandChrome(
                        activeTab = if (adminConsoleTab == 5) 0 else adminConsoleTab,
                        totalUsersCount = allUsers.size,
                        onlineUsersCount = onlineUsersCount,
                        staffCount = staffRoles.size,
                        reportsTabBadge = reportsTabBadge,
                        alertsTabBadge = alertsTabBadge,
                        supportTicketsBadge = openSupportTicketsCount,
                        todayUniqueLimitUsers = todayUniqueLimitUsers,
                        totalAdminNeedsAttention = totalAdminNeedsAttention,
                        attentionShortcuts = attentionShortcuts,
                        onSelectTab = { nextTab -> navigateAdminTab(nextTab) },
                        onBack = onBack,
                        staffTier = staffCapabilities.tier,
                        isAppOwner = isAppOwner
                    )
                }

                when (if (adminConsoleTab == 5) 0 else adminConsoleTab) {
                    AdminConsoleDomain.OVERVIEW_TAB_ID -> {
                        item(key = "admin_overview_top_spacer") {
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        if (totalAdminNeedsAttention > 0 && attentionShortcuts.isNotEmpty()) {
                            item(key = "admin_overview_action_queue") {
                                AdminOverviewActionQueueCard(
                                    totalPending = totalAdminNeedsAttention,
                                    shortcuts = attentionShortcuts,
                                    modifier = Modifier.padding(bottom = 12.dp)
                                )
                            }
                        }

                        item(key = "admin_overview_kpi_header") {
                            AdminSectionHeaderLabel(title = "Executive Snapshot")
                        }

                        item(key = "admin_overview_morning_coffee") {
                            OwnerMorningCoffeeKpiCard(
                                metrics = ownerMorningCoffeeMetrics,
                                onTapOnlineUsers = {
                                    userSearch = ""
                                    userMembershipFilter = AdminMembershipFilter.ALL
                                    userSortOption = AdminUserSortOption.ONLINE_FIRST
                                    navigateAdminTab(0)
                                },
                                onTapActivePttChannels = {
                                    showLiveRoomsPulseDialog = true
                                },
                                onTapNewSignups24h = {
                                    userSearch = ""
                                    userMembershipFilter = AdminMembershipFilter.ALL
                                    userSortOption = AdminUserSortOption.NEWEST
                                    navigateAdminTab(0)
                                },
                                onTapDailyRevenue = {
                                    billingRevenueExpanded = true
                                    navigateAdminTab(4)
                                },
                                onTapUrgentReports = {
                                    navigateAdminTab(1, 0)
                                    reportQueueFilter = 0
                                },
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                            )
                        }

                        item(key = "admin_overview_quick_nav_header") {
                            AdminSectionHeaderLabel(
                                title = "Workspaces",
                                modifier = Modifier.padding(top = 10.dp)
                            )
                        }

                        item(key = "admin_overview_quick_nav") {
                            AdminOverviewQuickNavGrid(
                                totalUsersCount = allUsers.size,
                                onlineUsersCount = onlineUsersCount,
                                staffCount = staffRoles.size,
                                reportsBadge = reportsTabBadge,
                                commsBadge = alertsTabBadge + openSupportTicketsCount,
                                onOpenUsers = { navigateAdminTab(0) },
                                onOpenReports = {
                                    navigateAdminTab(1, 0)
                                    reportQueueFilter = 0
                                },
                                onOpenComms = {
                                    if (openSupportTicketsCount > 0 && alertsTabBadge == 0) {
                                        navigateAdminTab(10)
                                    } else {
                                        navigateAdminTab(3)
                                    }
                                },
                                onOpenBilling = { navigateAdminTab(4) },
                                onOpenStaff = { navigateAdminTab(2) },
                                onOpenSettings = { navigateAdminTab(6) },
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }

                        item(key = "admin_overview_health_header") {
                            AdminSectionHeaderLabel(
                                title = "System Health & Live Ops",
                                modifier = Modifier.padding(top = 10.dp)
                            )
                        }

                        if (greenLightPills.isNotEmpty()) {
                            item(key = "admin_overview_green_light") {
                                OwnerGreenLightCheckStrip(
                                    pills = greenLightPills,
                                    isChecking = isGreenLightChecking,
                                    lastCheckedAtMillis = greenLightLastCheckedAtMillis,
                                    isAppOwner = isAppOwner,
                                    onRefreshCheck = { triggerOwnerGreenLightCheck() },
                                    onReconnectBilling = {
                                        onReconnectPlayBilling()
                                        triggerOwnerGreenLightCheck()
                                    },
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                                )
                            }
                        }

                        item(key = "admin_overview_pulse_strip") {
                            AdminLivePulseHealthStrip(
                                metrics = adminPulseMetrics,
                                onTapLiveRooms = { showLiveRoomsPulseDialog = true },
                                onTapOpenReports = {
                                    navigateAdminTab(1, 0)
                                    reportQueueFilter = 0
                                },
                                onTapNewSignups24h = {
                                    userSearch = ""
                                    userMembershipFilter = AdminMembershipFilter.ALL
                                    userSortOption = AdminUserSortOption.NEWEST
                                    navigateAdminTab(0)
                                },
                                onTapMinutePackReceipts = {
                                    billingClawbacksExpanded = true
                                    billingRevenueExpanded = true
                                    billingRefundsExpanded = true
                                    navigateAdminTab(4)
                                },
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                            )
                        }

                        item(key = "admin_overview_tools_header") {
                            AdminSectionHeaderLabel(
                                title = "Analytics & Maintenance",
                                modifier = Modifier.padding(top = 10.dp)
                            )
                        }

                        item(key = "admin_users_feature_adoption") {
                            AdminFeatureAdoptionCard(
                                metrics = featureAdoptionMetrics,
                                totalUsersCount = allUsers.size,
                                expanded = featureAdoptionExpanded,
                                onToggleExpanded = { featureAdoptionExpanded = !featureAdoptionExpanded }
                            )
                        }

                        item(key = "admin_users_storage_gc") {
                            AdminStorageGcCard(
                                snapshot = storageGcSnapshot,
                                isRunning = isStorageGcRunning,
                                expanded = overviewStorageGcExpanded,
                                onToggleExpanded = { overviewStorageGcExpanded = !overviewStorageGcExpanded },
                                onUpdateSchedule = { enabled, cadence, scope ->
                                    OrphanedMediaCleanupPrefs.saveSettings(
                                        context = safetyContext,
                                        scheduleEnabled = enabled,
                                        cadence = cadence,
                                        scope = scope
                                    )
                                    OrphanedMediaCleanupWorker.syncScheduleFromPrefs(
                                        context = safetyContext,
                                        replaceExisting = true
                                    )
                                },
                                onRunDryScan = { runStorageGarbageCollector(dryRun = true) },
                                onRunLiveCleanup = { runStorageGarbageCollector(dryRun = false) },
                                testTagPrefix = "admin_overview_storage_gc"
                            )
                        }
                    }

                    2 -> {
                        item(key = "add_support_card") {
                            VoxChatBlockRow(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { inviteStaffExpanded = !inviteStaffExpanded }
                                            .testTag("toggle_invite_staff_card"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (inviteTier == StaffTier.ADMIN) {
                                                Icons.Rounded.AdminPanelSettings
                                            } else {
                                                Icons.Rounded.SupportAgent
                                            },
                                            contentDescription = "Add Staff",
                                            tint = usernameColor(inviteTier),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Invite App Admin or Support by Email",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Text(
                                                text = if (inviteStaffExpanded) "Enter a Google email to pre-assign role" else "Tap to add a new Admin or Support member",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Icon(
                                            imageVector = if (inviteStaffExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = if (inviteStaffExpanded) "Collapse staff invite" else "Expand staff invite",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    AnimatedVisibility(visible = inviteStaffExpanded) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                val isSupportSelected = inviteTier == StaffTier.SUPPORT
                                                val isAdminSelected = inviteTier == StaffTier.ADMIN
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = if (isSupportSelected) {
                                                        usernameColor(StaffTier.SUPPORT).copy(alpha = 0.16f)
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceContainerLow
                                                    },
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (isSupportSelected) usernameColor(StaffTier.SUPPORT) else MaterialTheme.colorScheme.outlineVariant
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(30.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .clickable { inviteTier = StaffTier.SUPPORT }
                                                        .testTag("invite_tier_support")
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = "Support Staff",
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.Bold
                                                            ),
                                                            color = if (isSupportSelected) usernameColor(StaffTier.SUPPORT) else MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = if (isAdminSelected) {
                                                        usernameColor(StaffTier.ADMIN).copy(alpha = 0.16f)
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceContainerLow
                                                    },
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (isAdminSelected) usernameColor(StaffTier.ADMIN) else MaterialTheme.colorScheme.outlineVariant
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(30.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .clickable { inviteTier = StaffTier.ADMIN }
                                                        .testTag("invite_tier_admin")
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = "App Admin",
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.Bold
                                                            ),
                                                            color = if (isAdminSelected) usernameColor(StaffTier.ADMIN) else MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }

                                            OutlinedTextField(
                                                value = inviteEmail,
                                                onValueChange = { inviteEmail = it.take(120) },
                                                label = { Text("Google Email Address") },
                                                placeholder = { Text("member@gmail.com") },
                                                singleLine = true,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("support_invite_email_input")
                                            )
                                            OutlinedTextField(
                                                value = inviteName,
                                                onValueChange = { inviteName = it.take(40) },
                                                label = { Text("Display Name (Optional)") },
                                                singleLine = true,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("support_invite_name_input")
                                            )
                                            if (inviteTier == StaffTier.SUPPORT) {
                                                ToggleSettingRow(
                                                    title = "Allow Invisible Room Entry",
                                                    subtitle = "Let this Support member enter rooms invisibly (must be visible to use mic)",
                                                    checked = inviteAllowInvisible,
                                                    onCheckedChange = { inviteAllowInvisible = it }
                                                )
                                            } else {
                                                Text(
                                                    text = "App Admins get full console control, user renaming, room editing, invisible entry, and exclusive mic priority.",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = usernameColor(StaffTier.ADMIN)
                                                )
                                            }
                                            Button(
                                                onClick = {
                                                    if (inviteEmail.contains("@")) {
                                                        onAddStaffInvite(
                                                            inviteEmail.trim(),
                                                            inviteName.trim(),
                                                            inviteTier,
                                                            inviteTier == StaffTier.ADMIN || inviteAllowInvisible
                                                        )
                                                        inviteEmail = ""
                                                        inviteName = ""
                                                        inviteAllowInvisible = false
                                                        inviteStaffExpanded = false
                                                    }
                                                },
                                                enabled = inviteEmail.contains("@"),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = usernameColor(inviteTier),
                                                    contentColor = Color.White
                                                ),
                                                shape = RoundedCornerShape(9.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(32.dp)
                                                    .testTag("add_support_invite_button")
                                            ) {
                                                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = if (inviteTier == StaffTier.ADMIN) "Add App Admin" else "Add Support Staff",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        val activeAdmins = staffRoles
                            .filter { it.tierEnum() == StaffTier.ADMIN }
                            .sortedWith(
                                compareByDescending<StaffRole> { it.email.equals("daj18801@gmail.com", ignoreCase = true) }
                                    .thenBy { it.displayName.lowercase() }
                            )
                        if (activeAdmins.isNotEmpty()) {
                            item(key = "active_admins_scrollable_card") {
                                VoxChatBlockRow(
                                    dividerColor = usernameColor(StaffTier.ADMIN).copy(alpha = 0.35f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "App Administrators (${activeAdmins.size})",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = usernameColor(StaffTier.ADMIN)
                                        )
                                        LazyColumn(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 64.dp, max = 260.dp)
                                                .testTag("admin_active_admins_scrollable_list"),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            items(activeAdmins, key = { "admin_role_${it.userId}" }) { role ->
                                                val isOwnerAccount = role.email.equals("daj18801@gmail.com", ignoreCase = true)
                                                Surface(
                                                    shape = RoundedCornerShape(11.dp),
                                                    color = MaterialTheme.colorScheme.surface,
                                                    border = BorderStroke(0.75.dp, usernameColor(StaffTier.ADMIN).copy(alpha = 0.3f)),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                            ) {
                                                                Text(
                                                                    text = role.displayName.ifBlank { "App Admin" },
                                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                                    color = usernameColor(StaffTier.ADMIN),
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                                StaffTierBadge(tier = StaffTier.ADMIN)
                                                            }
                                                            Text(
                                                                text = if (isOwnerAccount) "App Owner · Protected" else "App Administrator",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                                                color = if (isOwnerAccount) usernameColor(StaffTier.ADMIN) else MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                        if (isOwnerAccount) {
                                                            if (role.userId != currentUserId && !isAppOwner) {
                                                                IconButton(
                                                                    onClick = {
                                                                        onReportOwnerTamperAttempt(
                                                                            role.userId,
                                                                            "remove the App Owner as Admin"
                                                                        )
                                                                    },
                                                                    modifier = Modifier
                                                                        .size(30.dp)
                                                                        .testTag("owner_protected_remove_lock_${role.userId}")
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Rounded.Lock,
                                                                        contentDescription = "App Owner Protected",
                                                                        tint = usernameColor(StaffTier.ADMIN),
                                                                        modifier = Modifier.size(16.dp)
                                                                    )
                                                                }
                                                            } else {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Shield,
                                                                    contentDescription = "App Owner Protected",
                                                                    tint = usernameColor(StaffTier.ADMIN),
                                                                    modifier = Modifier
                                                                        .padding(end = 4.dp)
                                                                        .size(16.dp)
                                                                )
                                                            }
                                                        } else if (role.userId != currentUserId) {
                                                            IconButton(
                                                                onClick = {
                                                                    onSetUserStaffTier(role.userId, role.displayName, StaffTier.USER, false)
                                                                },
                                                                modifier = Modifier.size(30.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Delete,
                                                                    contentDescription = "Remove App Admin",
                                                                    tint = LiveCoral,
                                                                    modifier = Modifier.size(16.dp)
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

                        val activeSupport = staffRoles
                            .filter { it.tierEnum() == StaffTier.SUPPORT }
                            .sortedBy { it.displayName.lowercase() }
                        if (activeSupport.isNotEmpty()) {
                            item(key = "active_support_scrollable_card") {
                                VoxChatBlockRow(
                                    dividerColor = usernameColor(StaffTier.SUPPORT).copy(alpha = 0.35f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Active Support Staff (${activeSupport.size})",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = usernameColor(StaffTier.SUPPORT)
                                        )
                                        LazyColumn(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 90.dp, max = 320.dp)
                                                .testTag("admin_active_support_scrollable_list"),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            items(activeSupport, key = { "role_${it.userId}" }) { role ->
                                                Surface(
                                                    shape = RoundedCornerShape(11.dp),
                                                    color = MaterialTheme.colorScheme.surface,
                                                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(10.dp),
                                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                                ) {
                                                                    Text(
                                                                        text = role.displayName.ifBlank { "Support Member" },
                                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                                        color = usernameColor(StaffTier.SUPPORT),
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis
                                                                    )
                                                                    StaffTierBadge(tier = StaffTier.SUPPORT)
                                                                }
                                                                if (role.email.isNotBlank()) {
                                                                    Text(
                                                                        text = role.email,
                                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis
                                                                    )
                                                                }
                                                            }
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                            ) {
                                                                OutlinedButton(
                                                                    onClick = {
                                                                        onSetUserStaffTier(role.userId, role.displayName, StaffTier.ADMIN, true)
                                                                    },
                                                                    shape = RoundedCornerShape(7.dp),
                                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                                                    modifier = Modifier.height(26.dp)
                                                                ) {
                                                                    Text(
                                                                        text = "Make Admin",
                                                                        fontSize = 10.5.sp,
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = usernameColor(StaffTier.ADMIN)
                                                                    )
                                                                }
                                                                IconButton(
                                                                    onClick = {
                                                                        onSetUserStaffTier(role.userId, role.displayName, StaffTier.USER, false)
                                                                    },
                                                                    modifier = Modifier.size(30.dp)
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Rounded.Delete,
                                                                        contentDescription = "Remove support staff",
                                                                        tint = LiveCoral,
                                                                        modifier = Modifier.size(16.dp)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = "Allow Invisible Room Entry",
                                                                style = MaterialTheme.typography.labelSmall
                                                            )
                                                            Switch(
                                                                checked = role.canEnterInvisible,
                                                                onCheckedChange = { allow ->
                                                                    onToggleSupportRoleInvisible(role.userId, role.displayName, allow)
                                                                },
                                                                modifier = Modifier.scale(0.76f)
                                                            )
                                                        }
                                                        SupportStaffPerkAuditSection(
                                                            staffUserId = role.userId,
                                                            staffDisplayName = role.displayName.ifBlank { "Support Member" },
                                                            perkGrants = perkGrants,
                                                            isAdmin = staffCapabilities.isAdmin,
                                                            onRemoveSupportStaff = {
                                                                onSetUserStaffTier(role.userId, role.displayName, StaffTier.USER, false)
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (staffInvites.isNotEmpty()) {
                            item(key = "pending_invites_scrollable_card") {
                                VoxChatBlockRow(
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Pending Staff Invites (${staffInvites.size})",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        LazyColumn(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 64.dp, max = 240.dp)
                                                .testTag("admin_pending_invites_scrollable_list"),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            items(staffInvites, key = { "invite_${it.id}" }) { invite ->
                                                val invTier = invite.tierEnum()
                                                Surface(
                                                    shape = RoundedCornerShape(11.dp),
                                                    color = MaterialTheme.colorScheme.surface,
                                                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(10.dp),
                                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                                ) {
                                                                    Text(
                                                                        text = if (invTier == StaffTier.ADMIN) {
                                                                            invite.displayName.ifBlank { "Invited Admin" }
                                                                        } else {
                                                                            invite.displayName.ifBlank { invite.email }
                                                                        },
                                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                                        color = usernameColor(invTier),
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis
                                                                    )
                                                                    StaffTierBadge(tier = invTier)
                                                                }
                                                                Text(
                                                                    text = if (invTier == StaffTier.ADMIN) {
                                                                        "Pending Admin invite · Email hidden"
                                                                    } else {
                                                                        invite.email
                                                                    },
                                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                            }
                                                            IconButton(
                                                                onClick = { onRemoveSupportInvite(invite.id) },
                                                                modifier = Modifier.size(30.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Delete,
                                                                    contentDescription = "Remove invite",
                                                                    tint = LiveCoral,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            }
                                                        }
                                                        if (invTier == StaffTier.SUPPORT) {
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Text(
                                                                    text = "Allow Invisible Entry on Sign-In",
                                                                    style = MaterialTheme.typography.labelSmall
                                                                )
                                                                Switch(
                                                                    checked = invite.canEnterInvisible,
                                                                    onCheckedChange = { allow ->
                                                                        onToggleSupportInviteInvisible(invite.id, allow)
                                                                    },
                                                                    modifier = Modifier.scale(0.76f)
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

                    0 -> {
                        item(key = "admin_users_membership_filter_bar") {
                            AdminMembershipFilterBar(
                                selectedFilter = userMembershipFilter,
                                allCount = allUsers.size,
                                freeCount = membershipCounts.first,
                                voxProCount = membershipCounts.second,
                                vipProCount = membershipCounts.third,
                                onSelectFilter = { userMembershipFilter = it },
                                selectedSort = userSortOption,
                                onSelectSort = { userSortOption = it }
                            )
                        }

                        item(key = "user_search") {
                            val vox = VoxTheme.colors
                            VoxChatBlockRow {
                                OutlinedTextField(
                                    value = userSearch,
                                    onValueChange = { userSearch = it.take(40) },
                                    placeholder = { Text("Search users by name or @handle…", fontSize = 13.sp) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = "Search users",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(999.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = vox.searchFieldSurface,
                                        unfocusedContainerColor = vox.searchFieldSurface,
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        unfocusedBorderColor = vox.searchFieldBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                        .testTag("admin_user_search_input")
                                )
                            }
                        }

                        item(key = "admin_users_directory_header") {
                            VoxChatBlockRow(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = when (userMembershipFilter) {
                                                AdminMembershipFilter.ALL -> "Users (${filteredUsers.size})"
                                                AdminMembershipFilter.FREE -> "Free Members (${filteredUsers.size})"
                                                AdminMembershipFilter.VOX_PRO -> "VOX Pro Users (${filteredUsers.size})"
                                                AdminMembershipFilter.VIP_PRO -> "VIP Pro Users (${filteredUsers.size})"
                                            },
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Tap any user to manage",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    AdminMembershipTallyBanner(
                                        filter = userMembershipFilter,
                                        matchingCount = filteredUsers.size
                                    )
                                }
                            }
                        }

                        if (filteredUsers.isEmpty()) {
                            item(key = "admin_users_empty") {
                                VoxChatBlockRow(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "No matching users found.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 20.dp)
                                    )
                                }
                            }
                        } else {
                            items(filteredUsers, key = { "user_${it.userId}" }) { user ->
                                val userTier = if (user.userId == currentUserId) {
                                    StaffTier.ADMIN
                                } else {
                                    staffTierByUid[user.userId] ?: StaffTier.USER
                                }
                                val isOwnerTarget = staffRoles.any {
                                    it.userId == user.userId && it.email.equals("daj18801@gmail.com", ignoreCase = true)
                                }
                                val isBiz = directoryByUid[user.userId]?.isBusinessAccount(nowMillis) == true ||
                                    user.isBusinessAccount(userTier, nowMillis)
                                val paidTier = resolveAdminMemberTier(user, userTier, nowMillis)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 4.dp)
                                ) {
                                    AdminUserDirectoryCard(
                                        profile = user,
                                        directoryEntry = directoryByUid[user.userId],
                                        nowMillis = nowMillis,
                                        tier = userTier,
                                        paidProTier = paidTier,
                                        isBusinessAccount = isBiz,
                                        isSelf = user.userId == currentUserId,
                                        isPrimaryOwner = isOwnerTarget,
                                        onLongPressControls = {
                                            if (user.userId != currentUserId) {
                                                userControlsPopupTarget = user
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        item(key = "admin_users_messaging_controls_section") {
                            StaffMessagingControlsCard(
                                directoryEntries = directoryEntries,
                                allUsers = allUsers,
                                currentUserId = currentUserId,
                                isAdmin = true,
                                nowMillis = nowMillis,
                                onOpenFeatureRestrictions = { uid, name ->
                                    featureRestrictionsTarget = uid to name
                                },
                                onRequestBusinessAdminApproval = { entry ->
                                    supportBusinessApprovalTarget = entry to BusinessApprovalAction.EDIT
                                }
                            )
                        }
                    }

                    3 -> {
                        val alertsHistoryCount = massVoxMessages.size + appBroadcasts.size + allAlerts.size
                        item(key = "admin_alerts_subtabs") {
                            AdminAlertsSubTabBar(
                                selectedSubTab = adminAlertsSubTab,
                                inboxUnreadCount = alertsTabBadge,
                                historyTotalCount = alertsHistoryCount,
                                onSelectSubTab = { adminAlertsSubTab = it }
                            )
                        }
                        if (adminAlertsSubTab == AdminAlertsSubTab.INBOX) {
                            if (unreadPersonalAlerts.isNotEmpty()) {
                                item(key = "admin_personal_unread_alerts_section") {
                                    var expandPersonalAlerts by remember { mutableStateOf(true) }
                                    VoxChatBlockRow(
                                        backgroundColor = LiveCoral.copy(alpha = 0.08f).compositeOver(VoxTheme.colors.cardSurface),
                                        dividerColor = LiveCoral.copy(alpha = 0.45f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("admin_personal_unread_alerts_card")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { expandPersonalAlerts = !expandPersonalAlerts }
                                                    .testTag("admin_personal_unread_alerts_toggle"),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = "Your Unread Account Alerts (${unreadPersonalAlerts.size})",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = LiveCoral,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Icon(
                                                    imageVector = if (expandPersonalAlerts) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                    contentDescription = if (expandPersonalAlerts) "Collapse personal alerts" else "Expand personal alerts",
                                                    tint = LiveCoral
                                                )
                                            }
                                            AnimatedVisibility(visible = expandPersonalAlerts) {
                                                LazyColumn(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 72.dp, max = 220.dp)
                                                        .testTag("admin_personal_unread_alerts_scrollable_list"),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    items(unreadPersonalAlerts, key = { "personal_alert_${it.id}" }) { alert ->
                                                        Surface(
                                                            shape = RoundedCornerShape(12.dp),
                                                            color = MaterialTheme.colorScheme.surface,
                                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(10.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                            ) {
                                                                Column(modifier = Modifier.weight(1f)) {
                                                                    Text(
                                                                        text = alert.title.ifBlank { "Account Alert" },
                                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                                        color = MaterialTheme.colorScheme.onSurface
                                                                    )
                                                                    if (alert.message.isNotBlank()) {
                                                                        Text(
                                                                            text = alert.message,
                                                                            style = MaterialTheme.typography.bodySmall,
                                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                        )
                                                                    }
                                                                }
                                                                OutlinedButton(
                                                                    onClick = { onAcknowledgePersonalAlert(alert.id) },
                                                                    shape = RoundedCornerShape(8.dp),
                                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                                                    modifier = Modifier
                                                                        .height(30.dp)
                                                                        .testTag("admin_ack_personal_alert_${alert.id}")
                                                                ) {
                                                                    Text("Mark Read", fontSize = 11.sp)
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
                            item(key = "admin_notifications_section") {
                                AdminNotificationsCard(
                                    notifications = adminNotifications,
                                    onMarkRead = onMarkAdminNotificationRead,
                                    collapsible = true,
                                    initiallyExpanded = true,
                                    onOpenDmThread = onEnterReportedGroupDmById,
                                    onResolveDmHelp = onResolveDmHelpNotification
                                )
                            }
                        }

                        if (adminAlertsSubTab == AdminAlertsSubTab.COMPOSE) {
                        item(key = "admin_broadcast_all_rooms_notice") {
                            BroadcastRoomsNoticeComposerCard(
                                activeNotice = globalChatNotice,
                                onPublishNotice = onPublishGlobalChatNotice,
                                onClearNotice = onClearGlobalChatNotice,
                                collapsible = true,
                                initiallyExpanded = false
                            )
                        }
                        item(key = "admin_alerts_users_scrollable_card") {
                            var expandAlertUsers by remember { mutableStateOf(true) }
                            var alertUserSearch by remember { mutableStateOf("") }
                            val alertableUsers = remember(directoryEntries, alertUserSearch, nowMillis) {
                                val q = alertUserSearch.trim().lowercase()
                                directoryEntries
                                    .filter {
                                        q.isEmpty() ||
                                            it.displayName.lowercase().contains(q) ||
                                            it.handle.lowercase().contains(q)
                                    }
                                    .sortedWith(
                                        compareByDescending<DirectoryEntry> { it.isCurrentlyOnline(nowMillis) }
                                            .thenBy { it.displayName.lowercase() }
                                    )
                            }
                            VoxChatBlockRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_alerts_users_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { expandAlertUsers = !expandAlertUsers }
                                            .testTag("admin_alerts_users_toggle"),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Alert Individual User (${alertableUsers.size})",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = if (expandAlertUsers) "Scroll & tap any user to send an alert" else "Tap to expand user list",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Icon(
                                            imageVector = if (expandAlertUsers) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = if (expandAlertUsers) "Collapse alert users list" else "Expand alert users list",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    AnimatedVisibility(visible = expandAlertUsers) {
                                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                            OutlinedTextField(
                                                value = alertUserSearch,
                                                onValueChange = { alertUserSearch = it.take(40) },
                                                placeholder = { Text("Search user or @handle…", fontSize = 12.5.sp) },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Search,
                                                        contentDescription = "Search users to alert",
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                },
                                                singleLine = true,
                                                shape = RoundedCornerShape(11.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("admin_alerts_users_search_input")
                                            )
                                            if (alertableUsers.isEmpty()) {
                                                Text(
                                                    text = "No matching users found.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            } else {
                                                LazyColumn(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 120.dp, max = 260.dp)
                                                        .testTag("admin_alerts_users_scrollable_list"),
                                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    items(alertableUsers, key = { "alert_user_${it.userId}" }) { entry ->
                                                        val isOnline = entry.isCurrentlyOnline(nowMillis)
                                                        Surface(
                                                            shape = RoundedCornerShape(10.dp),
                                                            color = MaterialTheme.colorScheme.surface,
                                                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .clickable {
                                                                    userReceivingAlert = profileByUid[entry.userId] ?: UserProfile(
                                                                        userId = entry.userId,
                                                                        displayName = entry.displayName,
                                                                        handle = entry.handle
                                                                    )
                                                                }
                                                                .testTag("admin_alerts_user_row_${entry.userId}")
                                                        ) {
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(horizontal = 9.dp, vertical = 6.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                                                            ) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(7.dp)
                                                                        .clip(CircleShape)
                                                                        .background(
                                                                            if (isOnline) SafetyEmerald
                                                                            else MaterialTheme.colorScheme.outlineVariant
                                                                        )
                                                                )
                                                                Column(modifier = Modifier.weight(1f)) {
                                                                    Text(
                                                                        text = entry.displayName,
                                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                                        color = usernameColor(entry.tierEnum(), userId = entry.userId),
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis
                                                                    )
                                                                    Text(
                                                                        text = "@${entry.handle}",
                                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis
                                                                    )
                                                                }
                                                                OutlinedButton(
                                                                    onClick = {
                                                                        userReceivingAlert = profileByUid[entry.userId] ?: UserProfile(
                                                                            userId = entry.userId,
                                                                            displayName = entry.displayName,
                                                                            handle = entry.handle
                                                                        )
                                                                    },
                                                                    shape = RoundedCornerShape(999.dp),
                                                                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 0.dp),
                                                                    modifier = Modifier
                                                                        .height(26.dp)
                                                                        .testTag("admin_alerts_send_to_${entry.userId}")
                                                                ) {
                                                                    Text("Alert", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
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
                        item(key = "admin_send_app_broadcast_card") {
                            var expandAppBroadcast by remember { mutableStateOf(false) }
                            VoxChatBlockRow(
                                backgroundColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.07f).compositeOver(VoxTheme.colors.cardSurface),
                                dividerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(11.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { expandAppBroadcast = !expandAppBroadcast }
                                            .testTag("admin_send_app_broadcast_toggle"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Campaign,
                                                    contentDescription = "Broadcast app message",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "App Message to All Users",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Real-time in-app announcement to every member.",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Icon(
                                            imageVector = if (expandAppBroadcast) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = if (expandAppBroadcast) "Collapse app broadcast" else "Expand app broadcast",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    AnimatedVisibility(visible = expandAppBroadcast) {
                                        Button(
                                            onClick = { showSendBroadcastDialog = true },
                                            shape = RoundedCornerShape(9.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(32.dp)
                                                .testTag("admin_send_app_broadcast_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Campaign,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = "Send App Broadcast",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "admin_mass_vox_dm_card") {
                            var expandMassVoxCard by remember { mutableStateOf(false) }
                            VoxChatBlockRow(
                                dividerColor = SnapBlue.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(11.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { expandMassVoxCard = !expandMassVoxCard }
                                            .testTag("admin_mass_vox_dm_toggle"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = SnapBlue.copy(alpha = 0.16f),
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Verified,
                                                    contentDescription = null,
                                                    tint = SnapBlue,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Mass VOX Private Message",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Official \"VOX\" DM to every user's inbox.",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Icon(
                                            imageVector = if (expandMassVoxCard) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = if (expandMassVoxCard) "Collapse mass VOX message" else "Expand mass VOX message",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    AnimatedVisibility(visible = expandMassVoxCard) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = { showMassVoxDmDialog = true },
                                                shape = RoundedCornerShape(9.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.primary,
                                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                                ),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(34.dp)
                                                    .testTag("admin_send_mass_vox_dm_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.MarkEmailRead,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = "Send Mass VOX DM",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                )
                                            }
                                            if (massVoxMessages.isNotEmpty()) {
                                                OutlinedButton(
                                                    onClick = { showClearMassVoxHistoryDialog = true },
                                                    shape = RoundedCornerShape(9.dp),
                                                    border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.65f)),
                                                    colors = ButtonDefaults.outlinedButtonColors(
                                                        contentColor = LiveCoral
                                                    ),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 34.dp)
                                                        .testTag("admin_clear_mass_vox_history_card_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DeleteSweep,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(5.dp))
                                                    Text(
                                                        text = "Clear Message History (${massVoxMessages.size})",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 11.5.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        }

                        if (adminAlertsSubTab == AdminAlertsSubTab.HISTORY) {
                        if (massVoxMessages.isNotEmpty()) {
                            item(key = "admin_mass_vox_scrollable_card") {
                                var expandSentMassVox by remember { mutableStateOf(false) }
                                VoxChatBlockRow(
                                    dividerColor = SnapBlue.copy(alpha = 0.35f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { expandSentMassVox = !expandSentMassVox }
                                                .testTag("admin_sent_mass_vox_toggle"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "Sent Mass VOX Messages (${massVoxMessages.size})",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            TextButton(
                                                onClick = { showClearMassVoxHistoryDialog = true },
                                                colors = ButtonDefaults.textButtonColors(
                                                    contentColor = LiveCoral
                                                ),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                modifier = Modifier.testTag("admin_clear_mass_vox_history_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteSweep,
                                                    contentDescription = "Clear Mass VOX message history",
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "Clear History",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                )
                                            }
                                            Icon(
                                                imageVector = if (expandSentMassVox) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                contentDescription = if (expandSentMassVox) "Collapse sent mass VOX messages" else "Expand sent mass VOX messages",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        AnimatedVisibility(visible = expandSentMassVox) {
                                            LazyColumn(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 96.dp, max = 260.dp)
                                                    .testTag("admin_mass_vox_scrollable_list"),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                items(massVoxMessages, key = { "mass_vox_${it.id}" }) { massMsg ->
                                                    val msgTier = massMsg.senderTierEnum()
                                                    val isOfficialOnly = massMsg.senderName.equals("VOX", ignoreCase = true)
                                                    Card(
                                                        shape = RoundedCornerShape(14.dp),
                                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                                        border = BorderStroke(1.dp, SnapBlue.copy(alpha = 0.3f)),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .testTag("admin_mass_vox_item_${massMsg.id}")
                                                    ) {
                                                        Column(
                                                            modifier = Modifier.padding(12.dp),
                                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                            ) {
                                                                Column(modifier = Modifier.weight(1f)) {
                                                                    Row(
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                                    ) {
                                                                        Text(
                                                                            text = massMsg.senderName.ifBlank { "VOX" },
                                                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                                            color = if (isOfficialOnly) SnapBlue else usernameColor(msgTier, userId = massMsg.senderId)
                                                                        )
                                                                        if (isOfficialOnly) {
                                                                            Surface(
                                                                                shape = RoundedCornerShape(999.dp),
                                                                                color = SnapBlue.copy(alpha = 0.14f)
                                                                            ) {
                                                                                Text(
                                                                                    text = "OFFICIAL",
                                                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                                                    color = SnapBlue,
                                                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                                                )
                                                                            }
                                                                        } else {
                                                                            StaffTierBadge(tier = msgTier)
                                                                        }
                                                                    }
                                                                    Text(
                                                                        text = formatTimestampShort(massMsg.createdAt),
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                    )
                                                                }
                                                                IconButton(
                                                                    onClick = { editingMassVoxMessage = massMsg },
                                                                    modifier = Modifier
                                                                        .size(34.dp)
                                                                        .testTag("admin_edit_mass_vox_${massMsg.id}")
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Rounded.Edit,
                                                                        contentDescription = "Edit Mass VOX message",
                                                                        tint = VoiceCyan,
                                                                        modifier = Modifier.size(18.dp)
                                                                    )
                                                                }
                                                                IconButton(
                                                                    onClick = { deletingMassVoxMessage = massMsg },
                                                                    modifier = Modifier
                                                                        .size(34.dp)
                                                                        .testTag("admin_delete_mass_vox_${massMsg.id}")
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Rounded.Delete,
                                                                        contentDescription = "Delete Mass VOX message",
                                                                        tint = LiveCoral,
                                                                        modifier = Modifier.size(18.dp)
                                                                    )
                                                                }
                                                            }
                                                            Text(
                                                                text = massMsg.text,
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

                        if (appBroadcasts.isNotEmpty()) {
                            item(key = "admin_broadcasts_scrollable_card") {
                                var expandSentBroadcasts by remember { mutableStateOf(false) }
                                VoxChatBlockRow(
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { expandSentBroadcasts = !expandSentBroadcasts }
                                                .testTag("admin_sent_broadcasts_toggle"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "Sent App-Wide Messages (${appBroadcasts.size})",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Icon(
                                                imageVector = if (expandSentBroadcasts) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                contentDescription = if (expandSentBroadcasts) "Collapse sent app-wide messages" else "Expand sent app-wide messages",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        AnimatedVisibility(visible = expandSentBroadcasts) {
                                            LazyColumn(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 96.dp, max = 260.dp)
                                                    .testTag("admin_broadcasts_scrollable_list"),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                items(appBroadcasts, key = { "bcast_${it.id}" }) { bcast ->
                                                    val severityColor = when (bcast.severityEnum()) {
                                                        AlertSeverity.URGENT -> LiveCoral
                                                        AlertSeverity.WARNING -> ModAmber
                                                        AlertSeverity.INFO -> MaterialTheme.colorScheme.primary
                                                    }
                                                    Card(
                                                        shape = RoundedCornerShape(14.dp),
                                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                                        border = BorderStroke(1.dp, severityColor.copy(alpha = 0.4f)),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .testTag("admin_broadcast_card_${bcast.id}")
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(12.dp),
                                                            verticalAlignment = Alignment.Top,
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                        ) {
                                                            Column(
                                                                modifier = Modifier.weight(1f),
                                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                                            ) {
                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                                ) {
                                                                    Surface(
                                                                        shape = RoundedCornerShape(999.dp),
                                                                        color = severityColor.copy(alpha = 0.16f)
                                                                    ) {
                                                                        Text(
                                                                            text = bcast.severityEnum().name,
                                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                                            color = severityColor,
                                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                                        )
                                                                    }
                                                                    Text(
                                                                        text = "ALL USERS",
                                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                        color = MaterialTheme.colorScheme.primary
                                                                    )
                                                                }
                                                                Text(
                                                                    text = bcast.title,
                                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                                    color = MaterialTheme.colorScheme.onSurface
                                                                )
                                                                Text(
                                                                    text = bcast.message,
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                                Text(
                                                                    text = "Sent by ${bcast.senderName} · ${formatTimestampShort(bcast.createdAt)}",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                            }
                                                            IconButton(
                                                                onClick = { onDeleteAppBroadcast(bcast.id) },
                                                                modifier = Modifier
                                                                    .size(34.dp)
                                                                    .testTag("admin_delete_broadcast_${bcast.id}")
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Delete,
                                                                    contentDescription = "Delete app broadcast",
                                                                    tint = LiveCoral,
                                                                    modifier = Modifier.size(18.dp)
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

                        item(key = "admin_direct_alerts_scrollable_card") {
                            VoxChatBlockRow(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Direct User Alerts (${allAlerts.size})",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (allAlerts.size > 2) {
                                            Text(
                                                text = "Scroll to view all",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (allAlerts.isEmpty()) {
                                        Text(
                                            text = "No direct user alerts sent yet. Send individual alerts from any room or the Users tab above.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        LazyColumn(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 110.dp, max = 230.dp)
                                                .testTag("admin_direct_alerts_scrollable_list"),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            items(allAlerts, key = { "alert_${it.id}" }) { alert ->
                                                AdminAlertHistoryCard(
                                                    alert = alert,
                                                    onEdit = { alertBeingEdited = alert },
                                                    onDelete = { onAdminDeleteAlert(alert.id) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        }
                    }

                    4 -> {
                        val giveawayLive = appConfig.isGlobalVipProActive(nowMillis)
                        val pendingRefundAckCount = refundReports.count { it.reportedToAdmins && !it.acknowledgedByAdmin }
                        val perkCutoff = nowMillis - PerkGrant.SUPPORT_ALERT_WINDOW_MS
                        val recentSupportPerks = perkGrants.filter { grant ->
                            grant.grantedByTierEnum() == StaffTier.SUPPORT &&
                                !grant.isSelfPerkUsage() &&
                                grant.effectiveTimestampMillis() >= perkCutoff
                        }
                        val maxStaffPro5d = recentSupportPerks
                            .filter { it.perkTypeEnum().isProPackage() }
                            .groupBy { it.grantedById }
                            .values
                            .maxOfOrNull { it.size } ?: 0
                        val maxStaffPts5d = recentSupportPerks
                            .filter { it.perkTypeEnum() == AppPerkType.BONUS_POINTS }
                            .groupBy { it.grantedById }
                            .values
                            .maxOfOrNull { list -> list.sumOf { it.effectivePointsAmount() } } ?: 0L
                        val perkAlertActive = recentSupportPerks.size >= PerkGrant.SUPPORT_ALERT_THRESHOLD ||
                            maxStaffPro5d >= PerkGrant.SUPPORT_PRO_PACKAGE_THRESHOLD ||
                            maxStaffPts5d > PerkGrant.SUPPORT_POINTS_THRESHOLD

                        val flaggedRefundAccountsCount = allUsers.count { it.hasActiveRefundHold() }

                        item(key = "admin_billing_control_strip_item") {
                            AdminBillingControlStrip(
                                revenueExpanded = billingRevenueExpanded,
                                giveawayExpanded = billingGiveawayExpanded,
                                refundsExpanded = billingRefundsExpanded,
                                perksExpanded = billingPerksExpanded,
                                giveawayLive = giveawayLive,
                                pendingRefundsCount = pendingRefundAckCount,
                                perkAlertActive = perkAlertActive,
                                clawbacksExpanded = billingClawbacksExpanded,
                                flaggedRefundAccountsCount = flaggedRefundAccountsCount,
                                onToggleClawbacks = { billingClawbacksExpanded = !billingClawbacksExpanded },
                                onToggleRevenue = { billingRevenueExpanded = !billingRevenueExpanded },
                                onToggleGiveaway = { billingGiveawayExpanded = !billingGiveawayExpanded },
                                onToggleRefunds = { billingRefundsExpanded = !billingRefundsExpanded },
                                onTogglePerks = { billingPerksExpanded = !billingPerksExpanded },
                                onToggleAll = { expandAll ->
                                    billingClawbacksExpanded = expandAll
                                    billingRevenueExpanded = expandAll
                                    billingGiftsExpanded = expandAll
                                    billingGiveawayExpanded = expandAll
                                    billingRefundsExpanded = expandAll
                                    billingPerksExpanded = expandAll
                                },
                                onQuickIssueRefund = { showIssueRefundDialog = true },
                                onQuickGrantPerk = { showGrantPerkDialog = true }
                            )
                        }
                        item(key = "admin_billing_total_monthly_revenue") {
                            AdminMonthlyRevenueSectionCard(
                                freeCount = membershipCounts.first,
                                voxProCount = membershipCounts.second,
                                vipProCount = membershipCounts.third,
                                selectedFilter = null,
                                cardTestTag = "admin_billing_monthly_revenue_card",
                                collapsible = true,
                                expanded = billingRevenueExpanded,
                                onToggleExpanded = { billingRevenueExpanded = !billingRevenueExpanded },
                                onSelectFilter = { chosen ->
                                    userMembershipFilter = chosen
                                    navigateAdminTab(0)
                                }
                            )
                        }
                        item(key = "admin_billing_refund_clawback_flags_section") {
                            AdminRefundClawbackFlagsCard(
                                allUsers = allUsers,
                                allTransactions = allTransactions,
                                onOpenLogChargeback = { prefill ->
                                    playChargebackPrefillUser = prefill
                                    showPlayChargebackDialog = true
                                },
                                onResolveRefundFlag = onResolveRefundAbuseFlag,
                                collapsible = true,
                                expanded = billingClawbacksExpanded,
                                onToggleExpanded = { billingClawbacksExpanded = !billingClawbacksExpanded }
                            )
                        }
                        item(key = "admin_billing_gift_reversal_section") {
                            AdminGiftReversalCard(
                                allTransactions = allTransactions,
                                allUsers = allUsers,
                                onRequestReverseGift = { tx -> reversingGiftTransaction = tx },
                                collapsible = true,
                                expanded = billingGiftsExpanded,
                                onToggleExpanded = { billingGiftsExpanded = !billingGiftsExpanded }
                            )
                        }
                        item(key = "admin_billing_minute_packs_section") {
                            AdminMinutePacksBillingCard(
                                allTransactions = allTransactions,
                                allUsers = allUsers,
                                collapsible = true,
                                expanded = billingRevenueExpanded,
                                onToggleExpanded = { billingRevenueExpanded = !billingRevenueExpanded },
                                onRequestReverseGift = { tx -> reversingGiftTransaction = tx }
                            )
                        }
                        item(key = "admin_global_vip_pro_giveaway_perks_tab") {
                            GlobalVipProGiveawayAdminCard(
                                appConfig = appConfig,
                                onGrantGlobalVipPro = onGrantGlobalVipPro,
                                onEndGlobalVipPro = onEndGlobalVipPro,
                                collapsible = true,
                                expanded = billingGiveawayExpanded,
                                onToggleExpanded = { billingGiveawayExpanded = !billingGiveawayExpanded }
                            )
                        }
                        item(key = "admin_billing_refunds_section") {
                            RefundsManagementSection(
                                isAdmin = true,
                                isSupport = false,
                                refundReports = refundReports,
                                onOpenIssueRefund = { showIssueRefundDialog = true },
                                onAcknowledgeReport = onAcknowledgeRefundReport,
                                collapsible = true,
                                expanded = billingRefundsExpanded,
                                onToggleExpanded = { billingRefundsExpanded = !billingRefundsExpanded }
                            )
                        }
                        item(key = "admin_billing_perks_section") {
                            AppPerkGrantsSection(
                                perkGrants = perkGrants,
                                onOpenGrantPerk = { showGrantPerkDialog = true },
                                collapsible = true,
                                expanded = billingPerksExpanded,
                                onToggleExpanded = { billingPerksExpanded = !billingPerksExpanded }
                            )
                        }
                    }

                    7 -> {
                        if (realStaffCapabilities.isAdmin) {
                            item(key = "admin_sandbox_control") {
                                AdminSandboxControlCard(
                                    realProfile = realUserProfile,
                                    previewMode = adminPreviewMode,
                                    onSelectPreviewMode = onSelectAdminPreviewMode,
                                    onSaveCustomIdentity = onSaveAdminCustomIdentity
                                )
                            }
                        }
                    }

                    6 -> {
                        item(key = "admin_app_quick_nav") {
                            val storageGcChipLabel = stringResource(R.string.admin_storage_gc_nav_chip)
                            val appSections = listOf(
                                Triple("storage_gc", storageGcChipLabel, Icons.Rounded.CleaningServices),
                                Triple("global_vip_pro", "All Perks", Icons.Rounded.CardGiftcard),
                                Triple("vox_chat", "VOX CHAT", Icons.Rounded.Forum),
                                Triple("login_banner", "Login & Tester", Icons.Rounded.Campaign),
                                Triple("app_tabs", "App Tabs", Icons.Rounded.Tune)
                            )
                            VoxChatBlockRow {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                appSections.forEach { (sectionKey, label, icon) ->
                                    val selected = expandedAppSection == sectionKey
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .height(32.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable {
                                                expandedAppSection = if (selected) null else sectionKey
                                            }
                                            .testTag("admin_app_nav_$sectionKey")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = label,
                                                tint = if (selected) Color.White else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = label,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                            }
                        }

                        item(key = "admin_app_storage_gc_card") {
                            val isExpanded = expandedAppSection == "storage_gc"
                            AdminStorageGcCard(
                                snapshot = storageGcSnapshot,
                                isRunning = isStorageGcRunning,
                                expanded = isExpanded,
                                onToggleExpanded = {
                                    expandedAppSection = if (isExpanded) null else "storage_gc"
                                },
                                onUpdateSchedule = { enabled, cadence, scope ->
                                    OrphanedMediaCleanupPrefs.saveSettings(
                                        context = safetyContext,
                                        scheduleEnabled = enabled,
                                        cadence = cadence,
                                        scope = scope
                                    )
                                    OrphanedMediaCleanupWorker.syncScheduleFromPrefs(
                                        context = safetyContext,
                                        replaceExisting = true
                                    )
                                },
                                onRunDryScan = { runStorageGarbageCollector(dryRun = true) },
                                onRunLiveCleanup = { runStorageGarbageCollector(dryRun = false) },
                                testTagPrefix = "admin_settings_storage_gc"
                            )
                        }

                        item(key = "admin_global_vip_pro_giveaway_app_tab") {
                            val isExpanded = expandedAppSection == "global_vip_pro"
                            GlobalVipProGiveawayAdminCard(
                                appConfig = appConfig,
                                onGrantGlobalVipPro = onGrantGlobalVipPro,
                                onEndGlobalVipPro = onEndGlobalVipPro,
                                collapsible = true,
                                expanded = isExpanded,
                                onToggleExpanded = {
                                    expandedAppSection = if (isExpanded) null else "global_vip_pro"
                                }
                            )
                        }

                        item(key = "admin_vox_chat_control_card") {
                            val isVoxEnabled = officialVoxChatRoom?.statusEnum() != RoomStatus.CLOSED
                            val isVoxHidden = officialVoxChatRoom?.hiddenFromLobby == true
                            val isVoxPinLocked = officialVoxChatRoom?.pinLocked == true
                            val voxOnlineCount = officialVoxChatRoom?.participantCount ?: 0L
                            val isExpanded = expandedAppSection == "vox_chat"
                            VoxChatBlockRow(
                                dividerColor = if (isExpanded) SnapBlue.copy(alpha = 0.7f)
                                    else if (isVoxEnabled) SafetyEmerald.copy(alpha = 0.45f)
                                    else LiveCoral.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_vox_chat_control_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                expandedAppSection = if (isExpanded) null else "vox_chat"
                                            }
                                            .testTag("admin_vox_chat_header"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = SnapBlue.copy(alpha = 0.14f),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Forum,
                                                    contentDescription = "VOX CHAT official room",
                                                    tint = SnapBlue,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = "VOX CHAT Room",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Row(
                                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = if (isVoxEnabled) SafetyEmerald.copy(alpha = 0.16f) else LiveCoral.copy(alpha = 0.16f)
                                                ) {
                                                    Text(
                                                        text = if (isVoxEnabled) "ON" else "OFF",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isVoxEnabled) SafetyEmerald else LiveCoral,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                    )
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = if (isVoxHidden) ModAmber.copy(alpha = 0.18f) else SnapBlue.copy(alpha = 0.14f)
                                                ) {
                                                    Text(
                                                        text = if (isVoxHidden) "Hidden" else "Visible",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isVoxHidden) ModAmber else SnapBlue,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                    )
                                                }
                                                if (isVoxPinLocked) {
                                                    Surface(
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = ModAmber.copy(alpha = 0.18f)
                                                    ) {
                                                        Text(
                                                            text = "PIN: ${officialVoxChatRoom?.roomPinCode.orEmpty()}",
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = ModAmber,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = MaterialTheme.colorScheme.surfaceVariant
                                                ) {
                                                    Text(
                                                        text = "$voxOnlineCount online",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = if (isExpanded) "Collapse VOX CHAT settings" else "Expand VOX CHAT settings",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    AnimatedVisibility(
                                        visible = isExpanded,
                                        enter = expandVertically(),
                                        exit = shrinkVertically()
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                    Text(
                                                        text = "Enable VOX CHAT",
                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                                    )
                                                    Text(
                                                        text = "Close room so members cannot join",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Switch(
                                                    checked = voxChatEnabledDraft,
                                                    onCheckedChange = { voxChatEnabledDraft = it },
                                                    modifier = Modifier
                                                        .scale(0.82f)
                                                        .testTag("admin_vox_chat_enable_switch")
                                                )
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                    Text(
                                                        text = "Hide from Lobby",
                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                                    )
                                                    Text(
                                                        text = "Visible to Admins & Support only",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Switch(
                                                    checked = voxChatHiddenDraft,
                                                    onCheckedChange = { voxChatHiddenDraft = it },
                                                    modifier = Modifier
                                                        .scale(0.82f)
                                                        .testTag("admin_vox_chat_hide_switch")
                                                )
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                    Text(
                                                        text = "PIN Lock Room",
                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                                    )
                                                    Text(
                                                        text = "Require 4-digit PIN for regular members",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Switch(
                                                    checked = voxChatPinLockedDraft,
                                                    onCheckedChange = { locked ->
                                                        voxChatPinLockedDraft = locked
                                                        if (!locked) {
                                                            voxChatPinDraft = ""
                                                            voxChatPinError = null
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .scale(0.82f)
                                                        .testTag("admin_vox_chat_pin_switch")
                                                )
                                            }

                                            if (voxChatPinLockedDraft) {
                                                OutlinedTextField(
                                                    value = voxChatPinDraft,
                                                    onValueChange = { raw ->
                                                        voxChatPinDraft = raw.filter { it.isDigit() }.take(4)
                                                        voxChatPinError = null
                                                    },
                                                    label = { Text("4-Digit PIN") },
                                                    placeholder = { Text("1234") },
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                    supportingText = {
                                                        Text(
                                                            text = voxChatPinError ?: "${voxChatPinDraft.length}/4 digits",
                                                            color = if (voxChatPinError != null) LiveCoral else MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    },
                                                    isError = voxChatPinError != null,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("admin_vox_chat_pin_input")
                                                )
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = {
                                                        if (voxChatPinLockedDraft && voxChatPinDraft.length != 4) {
                                                            voxChatPinError = "Enter a 4-digit PIN before saving."
                                                        } else {
                                                            voxChatPinError = null
                                                            onUpdateOfficialVoxChat(
                                                                voxChatEnabledDraft,
                                                                voxChatHiddenDraft,
                                                                voxChatPinLockedDraft,
                                                                if (voxChatPinLockedDraft) voxChatPinDraft else ""
                                                            ) {}
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = SafetyEmerald,
                                                        contentColor = Color.White
                                                    ),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                    modifier = Modifier
                                                        .weight(1.2f)
                                                        .height(36.dp)
                                                        .testTag("admin_vox_chat_save_button")
                                                ) {
                                                    Text(
                                                        text = "Save",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                                    )
                                                }
                                                OutlinedButton(
                                                    onClick = onOpenOfficialVoxChat,
                                                    shape = RoundedCornerShape(10.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(36.dp)
                                                        .testTag("admin_vox_chat_enter_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.MeetingRoom,
                                                        contentDescription = "Enter VOX CHAT",
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(5.dp))
                                                    Text(
                                                        text = "Enter",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "admin_app_banner_and_trial_card") {
                            val isExpanded = expandedAppSection == "login_banner"
                            VoxChatBlockRow(
                                dividerColor = if (isExpanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f) else VoxTheme.colors.cardBorder,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                expandedAppSection = if (isExpanded) null else "login_banner"
                                            }
                                            .testTag("admin_login_banner_header"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Campaign,
                                                    contentDescription = "Login news banner",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = "Login Banner & Tester Account",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = if (bannerEnabledDraft) SafetyEmerald.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant
                                                ) {
                                                    Text(
                                                        text = if (bannerEnabledDraft) "Banner ON" else "Banner OFF",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (bannerEnabledDraft) SafetyEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                    )
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = if (trialLoginsEnabledDraft) SnapBlue.copy(alpha = 0.14f) else LiveCoral.copy(alpha = 0.14f)
                                                ) {
                                                    Text(
                                                        text = if (trialLoginsEnabledDraft) "Tester ON" else "Tester OFF",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (trialLoginsEnabledDraft) SnapBlue else LiveCoral,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = if (isExpanded) "Collapse Login Banner settings" else "Expand Login Banner settings",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    AnimatedVisibility(
                                        visible = isExpanded,
                                        enter = expandVertically(),
                                        exit = shrinkVertically()
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                    Text(
                                                        text = "Show Login News Banner",
                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                                    )
                                                    Text(
                                                        text = "Show updates or maintenance notices on login",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Switch(
                                                    checked = bannerEnabledDraft,
                                                    onCheckedChange = { bannerEnabledDraft = it },
                                                    modifier = Modifier
                                                        .scale(0.82f)
                                                        .testTag("admin_toggle_login_banner")
                                                )
                                            }

                                            OutlinedTextField(
                                                value = bannerTitleDraft,
                                                onValueChange = { bannerTitleDraft = it.take(80) },
                                                label = { Text("Banner Headline") },
                                                placeholder = { Text("e.g., Welcome to VOX v2!") },
                                                singleLine = true,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("admin_banner_title_input")
                                            )

                                            OutlinedTextField(
                                                value = bannerMessageDraft,
                                                onValueChange = { bannerMessageDraft = it.take(400) },
                                                label = { Text("News / Updates Message") },
                                                placeholder = { Text("Write app news shown on login…") },
                                                minLines = 2,
                                                maxLines = 4,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("admin_banner_message_input")
                                            )

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                    Text(
                                                        text = "Enable Tester Account Login",
                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                                    )
                                                    Text(
                                                        text = "Let users type a username & toggle Free, VOX Pro & VIP Pro (deleted on log off)",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Switch(
                                                    checked = trialLoginsEnabledDraft,
                                                    onCheckedChange = { trialLoginsEnabledDraft = it },
                                                    modifier = Modifier
                                                        .scale(0.82f)
                                                        .testTag("admin_toggle_trial_logins")
                                                )
                                            }

                                            Button(
                                                onClick = {
                                                    onUpdateAppConfig(
                                                        bannerTitleDraft,
                                                        bannerMessageDraft,
                                                        bannerEnabledDraft,
                                                        trialLoginsEnabledDraft,
                                                        hiddenTabsDraft.toList()
                                                    )
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(36.dp)
                                                    .testTag("admin_save_banner_button")
                                            ) {
                                                Text(
                                                    text = "Save Banner & Tester Settings",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "admin_hidden_tabs_card") {
                            val isExpanded = expandedAppSection == "app_tabs"
                            VoxChatBlockRow(
                                dividerColor = if (isExpanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f) else VoxTheme.colors.cardBorder,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_app_tabs_visibility_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                expandedAppSection = if (isExpanded) null else "app_tabs"
                                            }
                                            .testTag("admin_app_tabs_header"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Tune,
                                                    contentDescription = "App tab visibility",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = "Hide / Show App Tabs",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (hiddenTabsDraft.isEmpty()) SafetyEmerald.copy(alpha = 0.16f) else ModAmber.copy(alpha = 0.18f)
                                            ) {
                                                Text(
                                                    text = if (hiddenTabsDraft.isEmpty()) "All Tabs Visible" else "${hiddenTabsDraft.size} Hidden",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (hiddenTabsDraft.isEmpty()) SafetyEmerald else ModAmber,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = if (isExpanded) "Collapse App Tabs settings" else "Expand App Tabs settings",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    AnimatedVisibility(
                                        visible = isExpanded,
                                        enter = expandVertically(),
                                        exit = shrinkVertically()
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                            Text(
                                                text = "At least 1 bottom tab must stay visible.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )

                                            val tabOptions = listOf(
                                                Triple(AppConfig.TAB_ROOMS, "Hide Rooms", "Rooms tab & room perks"),
                                                Triple(AppConfig.TAB_REELS, "Hide Reels", "Reels video feed tab"),
                                                Triple(AppConfig.TAB_DISCOVER, "Hide Discover", "Discover feed & people"),
                                                Triple(AppConfig.TAB_CHATS, "Hide Chats", "Private & Group DMs"),
                                                Triple(AppConfig.TAB_PROFILE, "Hide Profile", "Profile & Settings")
                                            )
                                            tabOptions.forEach { (tabKey, title, subtitle) ->
                                                val isHidden = hiddenTabsDraft.any { it.equals(tabKey, ignoreCase = true) }
                                                val canHideMore = hiddenTabsDraft.size < AppConfig.ALL_CONFIGURABLE_TABS.size - 1
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                        Text(
                                                            text = title,
                                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                                        )
                                                        Text(
                                                            text = subtitle,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    Switch(
                                                        checked = isHidden,
                                                        enabled = isHidden || canHideMore,
                                                        onCheckedChange = { hideNow ->
                                                            hiddenTabsDraft = if (hideNow) {
                                                                if (canHideMore) hiddenTabsDraft + tabKey else hiddenTabsDraft
                                                            } else {
                                                                hiddenTabsDraft.filterNot { it.equals(tabKey, ignoreCase = true) }.toSet()
                                                            }
                                                        },
                                                        modifier = Modifier
                                                            .scale(0.82f)
                                                            .testTag("admin_hide_tab_$tabKey")
                                                    )
                                                }
                                            }

                                            Button(
                                                onClick = {
                                                    onUpdateAppConfig(
                                                        bannerTitleDraft,
                                                        bannerMessageDraft,
                                                        bannerEnabledDraft,
                                                        trialLoginsEnabledDraft,
                                                        hiddenTabsDraft.toList()
                                                    )
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(36.dp)
                                                    .testTag("admin_save_hidden_tabs_button")
                                            ) {
                                                Text(
                                                    text = "Save Tab Visibility",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    5 -> {
                        item(key = "admin_business_tab_header") {
                            BusinessAccountsTabHeaderCard(
                                businessCount = businessAccounts.size,
                                helpRequestCount = businessHelpThreads.size,
                                isAdmin = true,
                                searchQuery = businessSearch,
                                onSearchChange = { businessSearch = it.take(40) }
                            )
                        }
                        if (filteredBusinessAccounts.isEmpty()) {
                            item(key = "admin_business_empty") {
                                VoxChatBlockRow(
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (businessAccounts.isEmpty()) {
                                            "No active Business Accounts yet. Business Account holders ($99.99/mo) automatically appear here in bold gold."
                                        } else {
                                            "No Business Accounts match \"$businessSearch\"."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            item(key = "admin_business_scrollable_container") {
                                VoxChatBlockRow(
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Business Accounts (${filteredBusinessAccounts.size})",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = usernameColor(StaffTier.USER, isBusiness = true)
                                        )
                                        LazyColumn(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 160.dp, max = 460.dp)
                                                .testTag("admin_business_scrollable_list"),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            items(filteredBusinessAccounts, key = { "admin_biz_${it.userId}" }) { bizEntry ->
                                                val fullProf = profileByUid[bizEntry.userId]
                                                BusinessAccountDirectoryCard(
                                                    entry = bizEntry,
                                                    fullProfile = fullProf,
                                                    nowMillis = nowMillis,
                                                    isAdmin = true,
                                                    onAdminEdit = {
                                                        userBeingEdited = fullProf ?: UserProfile(
                                                            id = bizEntry.userId,
                                                            userId = bizEntry.userId,
                                                            displayName = bizEntry.displayName,
                                                            handle = bizEntry.handle,
                                                            bio = bizEntry.bio,
                                                            proTier = ProTier.BUSINESS.name,
                                                            disableMessaging = bizEntry.disableMessaging
                                                        )
                                                    },
                                                    onAdminSuspend = {
                                                        userBeingSuspended = fullProf ?: UserProfile(
                                                            id = bizEntry.userId,
                                                            userId = bizEntry.userId,
                                                            displayName = bizEntry.displayName,
                                                            handle = bizEntry.handle
                                                        )
                                                    },
                                                    onAdminRevokeBusiness = {
                                                        adminConfirmRevokeBusinessTarget = bizEntry
                                                    },
                                                    onAdminToggleMessaging = {
                                                        val currentlyDisabled = fullProf?.disableMessaging ?: bizEntry.disableMessaging
                                                        onToggleUserMessagingDisabled(
                                                            bizEntry.userId,
                                                            bizEntry.displayName,
                                                            !currentlyDisabled
                                                        )
                                                    },
                                                    onSendAlert = {
                                                        userReceivingAlert = fullProf ?: UserProfile(
                                                            id = bizEntry.userId,
                                                            userId = bizEntry.userId,
                                                            displayName = bizEntry.displayName,
                                                            handle = bizEntry.handle
                                                        )
                                                    },
                                                    onSupportRequestAdminApproval = {}
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    9 -> {
                        item(key = "admin_staff_action_audit_log") {
                            StaffActionAuditLogSection(
                                actionLogs = staffActionLogs,
                                perkGrants = perkGrants
                            )
                        }
                    }

                    10 -> {
                        val openOnlyTickets = supportTickets.filter { it.statusEnum() != SupportTicketStatus.RESOLVED }
                        val resolvedOnlyTickets = supportTickets.filter { it.statusEnum() == SupportTicketStatus.RESOLVED }
                        val displayedTickets = when (adminSupportSubFilter) {
                            1 -> openOnlyTickets
                            2 -> resolvedOnlyTickets
                            else -> supportTickets
                        }

                        item(key = "admin_support_desk_banner") {
                            VoxChatBlockRow(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.SupportAgent,
                                                contentDescription = "Support desk",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Support Desk",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Tap or hold tickets for actions",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        onClick = {
                                            adminTicketTargetStaff = null
                                            showAdminCreateTicketDialog = true
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .height(30.dp)
                                            .testTag("admin_create_support_ticket_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = "New Ticket",
                                                tint = MaterialTheme.colorScheme.primary.contrastingForeground(),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Ticket",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = MaterialTheme.colorScheme.primary.contrastingForeground(),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "admin_support_desk_subfilters") {
                            val subTabs = listOf(
                                Triple("All", supportTickets.size, 0),
                                Triple("Open", openOnlyTickets.size, 1),
                                Triple("Done", resolvedOnlyTickets.size, 2),
                                Triple("Staff", adminSupportStaffMembers.size, 3)
                            )
                            VoxChatBlockRow {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                subTabs.forEach { (label, count, idx) ->
                                    val isSel = adminSupportSubFilter == idx
                                    val isOpenAlert = idx == 1 && count > 0
                                    val activeColor = if (isOpenAlert) LiveCoral else MaterialTheme.colorScheme.primary
                                    val onActiveColor = activeColor.contrastingForeground()
                                    Surface(
                                        onClick = { adminSupportSubFilter = idx },
                                        shape = RoundedCornerShape(9.dp),
                                        color = when {
                                            isSel -> activeColor
                                            isOpenAlert -> LiveCoral.copy(alpha = 0.14f)
                                            else -> MaterialTheme.colorScheme.surface
                                        },
                                        border = if (isSel) null else BorderStroke(
                                            0.75.dp,
                                            if (isOpenAlert) LiveCoral.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(30.dp)
                                            .testTag("admin_support_filter_$idx")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.5.sp,
                                                    fontWeight = if (isSel || isOpenAlert) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = when {
                                                    isSel -> onActiveColor
                                                    isOpenAlert -> LiveCoral
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                },
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (count > 0) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = when {
                                                        isSel -> onActiveColor.copy(alpha = 0.22f)
                                                        isOpenAlert -> LiveCoral
                                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                                    }
                                                ) {
                                                    Text(
                                                        text = count.toString(),
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = when {
                                                            isSel -> onActiveColor
                                                            isOpenAlert -> Color.White
                                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                        },
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp),
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            }
                        }

                        if (adminSupportSubFilter == 3) {
                            if (adminSupportStaffMembers.isEmpty()) {
                                item(key = "admin_support_staff_empty") {
                                    VoxChatBlockRow(
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "No Admin or Support members found right now.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(14.dp)
                                        )
                                    }
                                }
                            } else {
                                item(key = "admin_support_staff_scrollable_card") {
                                    VoxChatBlockRow(
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "Staff Directory (${adminSupportStaffMembers.size})",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                            LazyColumn(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 140.dp, max = 420.dp)
                                                    .testTag("admin_support_staff_scrollable_list"),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                items(adminSupportStaffMembers, key = { "admin_support_staff_${it.userId}" }) { member ->
                                                    SupportStaffMemberCard(
                                                        entry = member,
                                                        presenceStatus = member.displayedStatusFor(
                                                            viewerIsStaff = staffCapabilities.isStaff,
                                                            nowMillis = nowMillis
                                                        ),
                                                        isSelf = member.userId == currentUserId,
                                                        onClickProfile = { onOpenUserProfile(member.userId) },
                                                        onMessageStaff = {
                                                            onStartChatWithUser(
                                                                member.userId,
                                                                member.displayName,
                                                                member.avatarColorHex,
                                                                member.tierEnum()
                                                            )
                                                        },
                                                        onOpenTicketWithStaff = {
                                                            adminTicketTargetStaff = member
                                                            showAdminCreateTicketDialog = true
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            if (displayedTickets.isEmpty()) {
                                item(key = "admin_support_tickets_empty") {
                                    VoxChatBlockRow(
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = when (adminSupportSubFilter) {
                                                1 -> "No open support tickets right now."
                                                2 -> "No resolved support tickets yet."
                                                else -> "No support tickets submitted yet."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(16.dp)
                                        )
                                    }
                                }
                            } else {
                                items(displayedTickets, key = { "admin_support_ticket_${it.id}" }) { ticket ->
                                    SupportTicketCard(
                                        ticket = ticket,
                                        currentUserId = currentUserId,
                                        isStaff = staffCapabilities.isStaff,
                                        onViewTicket = { adminViewingTicket = ticket },
                                        onLongPressTicket = { adminLongPressedTicket = ticket },
                                        onReplyTicket = { adminTicketBeingReplied = ticket },
                                        onCloseTicket = { onCloseSupportTicket(ticket.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Support Staff Console — Organized into quick-jump metrics + 6 focused tabs
            if (staffCapabilities.isSupport && !staffCapabilities.isAdmin) {
                val staffSafetyAlerts = adminNotifications.filter { notif ->
                    notif.typeEnum() in setOf(
                        com.example.data.AdminNotificationType.ADULT_TO_MINOR_DM,
                        com.example.data.AdminNotificationType.BOUNCE_EVASION_DEVICE_SUSPENSION,
                        com.example.data.AdminNotificationType.AUTOMOD_ROOM_FLOOD_SUSPENSION,
                        com.example.data.AdminNotificationType.RETURNING_REPORTED_DEVICE,
                        com.example.data.AdminNotificationType.DELETED_ACCOUNT_WITH_REPORTS
                    )
                }
                item(key = "support_console_header") {
                    val supportAccent = usernameColor(StaffTier.SUPPORT)
                    VoxChatBlockRow(
                        backgroundColor = supportAccent.copy(alpha = 0.08f).compositeOver(VoxTheme.colors.cardSurface),
                        dividerColor = supportAccent.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(supportAccent.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SupportAgent,
                                        contentDescription = "Support Staff Console",
                                        tint = supportAccent,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Support Staff Console",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = supportAccent
                                    )
                                    Text(
                                        text = "Tap any metric or tab below to jump straight to your moderation queue.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SafetyMetricCard(
                                    label = "Reports",
                                    value = "$openCount",
                                    accent = if (openCount > 0) ModAmber else SafetyEmerald,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { navigateSupportTab(0) }
                                        .testTag("support_metric_reports")
                                )
                                SafetyMetricCard(
                                    label = "Suspensions",
                                    value = "$adminActiveSuspensionsCount",
                                    accent = if (adminActiveSuspensionsCount > 0) LiveCoral else SafetyEmerald,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { navigateSupportTab(1) }
                                        .testTag("support_metric_suspensions")
                                )
                                SafetyMetricCard(
                                    label = "Mod Files",
                                    value = "$adminActiveModFilesCount",
                                    accent = VoiceCyan,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { navigateSupportTab(2) }
                                        .testTag("support_metric_files")
                                )
                                SafetyMetricCard(
                                    label = "Devices",
                                    value = "$adminFlaggedDevicesCount",
                                    accent = if (adminFlaggedDevicesCount > 0) ModAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { navigateSupportTab(3) }
                                        .testTag("support_metric_devices")
                                )
                            }
                        }
                    }
                }

                item(key = "support_console_tabs") {
                    val supportAccent = usernameColor(StaffTier.SUPPORT)
                    val supportTabs = listOf(
                        Triple(0, "Reports", Icons.Rounded.Flag) to (openCount + businessHelpThreads.size),
                        Triple(1, "Suspends", Icons.Rounded.Gavel) to adminActiveSuspensionsCount,
                        Triple(2, "Files", Icons.Rounded.Folder) to adminActiveModFilesCount,
                        Triple(3, "Devices", Icons.Rounded.PhonelinkErase) to adminFlaggedDevicesCount,
                        Triple(4, "Perks", Icons.Rounded.CardGiftcard) to 0,
                        Triple(6, "Log", Icons.Rounded.History) to 0,
                        Triple(5, "My Safety", Icons.Rounded.Shield) to 0
                    )
                    // Balanced 2-row grid for the 7 Support Staff Console tabs (Notice Alerts are Admin-only)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("support_console_tabs_row"),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        supportTabs.chunked(4).forEach { rowTabs ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowTabs.forEach { (tabMeta, badgeCount) ->
                                    val (idx, label, icon) = tabMeta
                                    val selected = supportConsoleTab == idx
                                    val hasAlertBadge = badgeCount > 0 && (idx == 0 || idx == 1 || idx == 3)
                                    Surface(
                                        onClick = { navigateSupportTab(idx) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = when {
                                            selected -> supportAccent
                                            hasAlertBadge -> LiveCoral.copy(alpha = 0.12f)
                                            else -> MaterialTheme.colorScheme.surface
                                        },
                                        border = BorderStroke(
                                            width = if (selected || hasAlertBadge) 1.25.dp else 1.dp,
                                            color = when {
                                                selected -> supportAccent
                                                hasAlertBadge -> LiveCoral.copy(alpha = 0.65f)
                                                else -> MaterialTheme.colorScheme.outlineVariant
                                            }
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("support_console_tab_$idx")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = label,
                                                    tint = when {
                                                        selected -> Color.White
                                                        hasAlertBadge -> LiveCoral
                                                        else -> supportAccent
                                                    },
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                if (badgeCount > 0) {
                                                    Text(
                                                        text = "$badgeCount",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                        color = when {
                                                            selected -> Color.White
                                                            hasAlertBadge -> LiveCoral
                                                            else -> MaterialTheme.colorScheme.primary
                                                        },
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (selected || hasAlertBadge) FontWeight.Bold else FontWeight.SemiBold
                                                ),
                                                color = when {
                                                    selected -> Color.White
                                                    hasAlertBadge -> LiveCoral
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Tab 0: Reports & Live Safety Alerts (Safety Reports Queue & DM Monitoring render below)
                if (supportConsoleTab == 0 && staffSafetyAlerts.isNotEmpty()) {
                    item(key = "staff_safety_alerts_section") {
                        AdminNotificationsCard(
                            notifications = staffSafetyAlerts,
                            onMarkRead = onMarkAdminNotificationRead,
                            onOpenDmThread = onEnterReportedGroupDmById,
                            onResolveDmHelp = onResolveDmHelpNotification
                        )
                    }
                }

                // Tab 1: Suspensions, Ban Requests & Appeals
                if (supportConsoleTab == 1) {
                    item(key = "staff_suspension_requests_queue") {
                        PendingSuspensionRequestsCard(
                            requests = suspensionRequests,
                            isAdmin = false,
                            onReviewRequest = { req -> reviewingSuspensionRequest = req }
                        )
                    }
                    item(key = "support_request_suspension_section") {
                        SupportRequestSuspensionCard(
                            directoryEntries = directoryEntries,
                            currentUserId = currentUserId,
                            onSelectTarget = { entry ->
                                supportRequestTarget = entry
                            }
                        )
                    }
                    item(key = "staff_suspension_appeals_section") {
                        SuspensionAppealsAndActiveCard(
                            allUsers = allUsers,
                            moderationFiles = moderationFiles,
                            supportTickets = supportTickets,
                            isAdmin = false,
                            nowMillis = nowMillis,
                            onReplyToAppeal = { ticketId: String, status: SupportTicketStatus, replyText: String, onUpdated: () -> Unit ->
                                onReplyToSupportTicket(ticketId, status, replyText, null) { success: Boolean ->
                                    if (success) onUpdated()
                                }
                            },
                            onAdminRemoveSuspension = onAdminRemoveUserSuspension
                        )
                    }
                }

                // Tab 2: Users, Feature Restrictions & Moderation Files
                if (supportConsoleTab == 2) {
                    item(key = "staff_messaging_controls_section") {
                        StaffMessagingControlsCard(
                            directoryEntries = directoryEntries,
                            allUsers = allUsers,
                            currentUserId = currentUserId,
                            isAdmin = false,
                            nowMillis = nowMillis,
                            onOpenFeatureRestrictions = { uid, name ->
                                featureRestrictionsTarget = uid to name
                            },
                            onRequestBusinessAdminApproval = { entry ->
                                supportBusinessApprovalTarget = entry to BusinessApprovalAction.EDIT
                            }
                        )
                    }
                    item(key = "staff_moderation_files_section") {
                        UserModerationFilesCard(
                            moderationFiles = moderationFiles.filter { !it.deletedAccount },
                            nowMillis = nowMillis,
                            isAdmin = false,
                            onInspectFile = { file -> inspectingModerationFile = file },
                            onResolveFile = { file -> resolvingModerationFile = file }
                        )
                    }
                    item(key = "staff_deleted_accounts_reports_section") {
                        DeletedAccountsReportsCard(
                            moderationFiles = moderationFiles,
                            allReports = reports,
                            isAdmin = false,
                            onInspectFile = { file -> inspectingModerationFile = file },
                            onKeepFile = {},
                            onDeleteFile = {}
                        )
                    }
                }

                // Tab 3: Flagged & Suspended Devices
                if (supportConsoleTab == 3) {
                    if (adminFlaggedDevicesCount == 0) {
                        item(key = "staff_devices_empty") {
                            VoxChatBlockRow(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "No flagged devices",
                                        tint = SafetyEmerald,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Text(
                                        text = "No Flagged or Suspended Devices",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "Returning flagged devices and bounce-evasion suspensions will appear here for staff review.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        item(key = "staff_flagged_returning_devices_section") {
                            FlaggedReturningDevicesCard(
                                deviceRecords = deviceRecords,
                                nowMillis = nowMillis,
                                onGrantAccess = { dev ->
                                    onStaffGrantFlaggedDeviceAccess(dev.deviceHash, dev.returningUserName.ifBlank { "Returning User" })
                                },
                                onDisableAppFeatures = { dev ->
                                    restrictingFlaggedDevice = dev
                                    featureRestrictionsTarget = dev.returningUserId to dev.returningUserName.ifBlank { "Returning User" }
                                },
                                onBanUser = { dev, reason ->
                                    onStaffBanFlaggedReturningUser(
                                        dev.deviceHash,
                                        dev.returningUserId,
                                        dev.returningUserName.ifBlank { "Returning User" },
                                        reason
                                    )
                                },
                                onLiftDeviceSuspension = { dev ->
                                    onStaffLiftDeviceSuspension(
                                        dev.deviceHash,
                                        dev.returningUserId.ifBlank { dev.bannedUserId },
                                        dev.returningUserName.ifBlank { dev.bannedUserName.ifBlank { "User" } }
                                    )
                                }
                            )
                        }
                    }
                }

                // Tab 4: Perks & Refunds
                if (supportConsoleTab == 4) {
                    item(key = "staff_perks_quick_controls") {
                        val allStaffPerksExpanded = staffPerksGrantsExpanded &&
                            staffPerksRefundsExpanded &&
                            staffPerksMinutePacksExpanded
                        VoxChatBlockRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("staff_perks_control_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CardGiftcard,
                                            contentDescription = "Staff Perks and Refunds",
                                            tint = VoiceCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Perks & Refunds",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        onClick = {
                                            val next = !allStaffPerksExpanded
                                            staffPerksGrantsExpanded = next
                                            staffPerksRefundsExpanded = next
                                            staffPerksMinutePacksExpanded = next
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .heightIn(min = 36.dp)
                                            .testTag("staff_perks_toggle_all_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (allStaffPerksExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                contentDescription = if (allStaffPerksExpanded) "Collapse all sections" else "Expand all sections",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = if (allStaffPerksExpanded) "Collapse All" else "Expand All",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        onClick = { showGrantPerkDialog = true },
                                        shape = RoundedCornerShape(12.dp),
                                        color = VoiceCyan.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, VoiceCyan.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("staff_quick_give_perk_button")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CardGiftcard,
                                                contentDescription = "Give Perk",
                                                tint = VoiceCyan,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "Give Perk",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = { showGrantUnlimitedPassDialog = true },
                                        shape = RoundedCornerShape(12.dp),
                                        color = SafetyEmerald.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, SafetyEmerald.copy(alpha = 0.50f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("staff_grant_unlimited_pass_button")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AllInclusive,
                                                contentDescription = "Grant Unlimited Pass",
                                                tint = SafetyEmerald,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "Unlimited",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = { showIssueRefundDialog = true },
                                        shape = RoundedCornerShape(12.dp),
                                        color = ModAmber.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("staff_quick_issue_refund_button")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CurrencyExchange,
                                                contentDescription = "Issue Refund",
                                                tint = ModAmber,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "Refund",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item(key = "staff_app_perks_section") {
                        AppPerkGrantsSection(
                            perkGrants = perkGrants,
                            onOpenGrantPerk = { showGrantPerkDialog = true },
                            collapsible = true,
                            expanded = staffPerksGrantsExpanded,
                            onToggleExpanded = { staffPerksGrantsExpanded = !staffPerksGrantsExpanded }
                        )
                    }
                    item(key = "staff_refunds_section") {
                        RefundsManagementSection(
                            isAdmin = false,
                            isSupport = true,
                            refundReports = refundReports,
                            onOpenIssueRefund = { showIssueRefundDialog = true },
                            onAcknowledgeReport = onAcknowledgeRefundReport,
                            collapsible = true,
                            expanded = staffPerksRefundsExpanded,
                            onToggleExpanded = { staffPerksRefundsExpanded = !staffPerksRefundsExpanded }
                        )
                    }
                    item(key = "staff_gift_reversal_section") {
                        AdminGiftReversalCard(
                            allTransactions = allTransactions,
                            allUsers = allUsers,
                            onRequestReverseGift = { tx -> reversingGiftTransaction = tx },
                            collapsible = true,
                            expanded = staffPerksGiftsExpanded,
                            onToggleExpanded = { staffPerksGiftsExpanded = !staffPerksGiftsExpanded }
                        )
                    }
                    item(key = "staff_minute_packs_perks_summary") {
                        AdminMinutePacksBillingCard(
                            allTransactions = allTransactions,
                            allUsers = allUsers,
                            collapsible = true,
                            expanded = staffPerksMinutePacksExpanded,
                            onToggleExpanded = { staffPerksMinutePacksExpanded = !staffPerksMinutePacksExpanded },
                            onRequestReverseGift = { tx -> reversingGiftTransaction = tx }
                        )
                    }
                }

                // Tab 6: Staff Action & Perk Accountability Log
                if (supportConsoleTab == 6) {
                    item(key = "support_staff_action_audit_log") {
                        StaffActionAuditLogSection(
                            actionLogs = staffActionLogs,
                            perkGrants = perkGrants
                        )
                    }
                }
            }

            // Admin Reports tab (tab 1) — Single unified compact 4-column selector (no scrolling, no duplicate rows)
            if (staffCapabilities.isAdmin && adminConsoleTab == 1) {
                item(key = "admin_reports_subtabs") {
                    val reportSubTabs = listOf(
                        Triple(0, "Reports", openCount + businessHelpThreads.size) to
                            (Icons.Rounded.Flag to (if (openCount > 0) ModAmber else SafetyEmerald)),
                        Triple(1, "Suspends", adminActiveSuspensionsCount) to
                            (Icons.Rounded.Gavel to (if (adminActiveSuspensionsCount > 0) LiveCoral else SafetyEmerald)),
                        Triple(2, "Files", adminActiveModFilesCount) to
                            (Icons.Rounded.Folder to VoiceCyan),
                        Triple(3, "Devices", adminFlaggedDevicesCount) to
                            (Icons.Rounded.PhonelinkErase to (if (adminFlaggedDevicesCount > 0) ModAmber else MaterialTheme.colorScheme.onSurfaceVariant))
                    )
                    VoxChatBlockRow {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("admin_reports_subtabs_row"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        reportSubTabs.forEach { (meta, visual) ->
                            val (idx, label, count) = meta
                            val (icon, accent) = visual
                            val selected = adminReportsSubTab == idx
                            Surface(
                                onClick = { navigateAdminTab(adminConsoleTab, idx) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) {
                                    accent.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_reports_subtab_$idx")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = label,
                                            tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "$count",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = accent,
                                            maxLines = 1
                                        )
                                    }
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    }
                }

                if (adminReportsSubTab == 1) {
                    item(key = "admin_reports_suspension_appeals_and_active") {
                        SuspensionAppealsAndActiveCard(
                            allUsers = allUsers,
                            moderationFiles = moderationFiles,
                            supportTickets = supportTickets,
                            isAdmin = true,
                            nowMillis = nowMillis,
                            onReplyToAppeal = { ticketId: String, status: SupportTicketStatus, replyText: String, onUpdated: () -> Unit ->
                                onReplyToSupportTicket(ticketId, status, replyText, null) { success: Boolean ->
                                    if (success) onUpdated()
                                }
                            },
                            onAdminRemoveSuspension = onAdminRemoveUserSuspension
                        )
                    }
                    item(key = "admin_reports_suspension_requests_queue") {
                        PendingSuspensionRequestsCard(
                            requests = suspensionRequests,
                            isAdmin = true,
                            onReviewRequest = { req -> reviewingSuspensionRequest = req }
                        )
                    }
                }

                if (adminReportsSubTab == 2) {
                    item(key = "admin_reports_moderation_files_section") {
                        UserModerationFilesCard(
                            moderationFiles = moderationFiles.filter { !it.deletedAccount },
                            nowMillis = nowMillis,
                            isAdmin = true,
                            onInspectFile = { file -> inspectingModerationFile = file },
                            onResolveFile = { file -> resolvingModerationFile = file }
                        )
                    }
                    item(key = "admin_reports_deleted_accounts_files") {
                        DeletedAccountsReportsCard(
                            moderationFiles = moderationFiles,
                            allReports = reports,
                            isAdmin = true,
                            onInspectFile = { file -> inspectingModerationFile = file },
                            onKeepFile = { file ->
                                onAdminResolveDeletedFile(
                                    file.userId,
                                    file.targetName.ifBlank { "Deleted User" },
                                    file.deletedDeviceHash,
                                    true
                                )
                            },
                            onDeleteFile = { file ->
                                onAdminResolveDeletedFile(
                                    file.userId,
                                    file.targetName.ifBlank { "Deleted User" },
                                    file.deletedDeviceHash,
                                    false
                                )
                            }
                        )
                    }
                }

                if (adminReportsSubTab == 3) {
                    if (adminFlaggedDevicesCount == 0) {
                        item(key = "admin_reports_devices_empty") {
                            VoxChatBlockRow(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "No flagged devices",
                                        tint = SafetyEmerald,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Text(
                                        text = "No Flagged or Suspended Devices",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "Returning flagged devices and bounce-evasion suspensions will appear here for staff review.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        item(key = "admin_reports_flagged_returning_devices") {
                            FlaggedReturningDevicesCard(
                                deviceRecords = deviceRecords,
                                nowMillis = nowMillis,
                                onGrantAccess = { dev ->
                                    onStaffGrantFlaggedDeviceAccess(dev.deviceHash, dev.returningUserName.ifBlank { "Returning User" })
                                },
                                onDisableAppFeatures = { dev ->
                                    restrictingFlaggedDevice = dev
                                    featureRestrictionsTarget = dev.returningUserId to dev.returningUserName.ifBlank { "Returning User" }
                                },
                                onBanUser = { dev, reason ->
                                    onStaffBanFlaggedReturningUser(
                                        dev.deviceHash,
                                        dev.returningUserId,
                                        dev.returningUserName.ifBlank { "Returning User" },
                                        reason
                                    )
                                },
                                onLiftDeviceSuspension = { dev ->
                                    onStaffLiftDeviceSuspension(
                                        dev.deviceHash,
                                        dev.returningUserId.ifBlank { dev.bannedUserId },
                                        dev.returningUserName.ifBlank { dev.bannedUserName.ifBlank { "User" } }
                                    )
                                }
                            )
                        }
                    }
                }
            }

            if (staffCapabilities.isAdmin && adminConsoleTab == 8) {
                val unlimitedAndTrialGrants = perkGrants.filter { it.perkTypeEnum().isUnlimitedOrTrialPass() }
                usageLimitHitsAdminSection(
                    hits = usageLimitHits,
                    unlimitedPassGrants = unlimitedAndTrialGrants,
                    selectedRange = limitHitsRangeFilter,
                    onSelectRange = { limitHitsRangeFilter = it },
                    selectedCategory = limitHitsCategoryFilter,
                    onSelectCategory = { limitHitsCategoryFilter = it },
                    onTapUserHit = { hit -> selectedLimitHitForQuickAction = hit },
                    onOpenGrantUnlimitedPass = { showGrantUnlimitedPassDialog = true },
                    onOpenUserProfile = onOpenUserProfile,
                    onDeleteHit = onDeleteUsageLimitHit
                )
            }

            if (!staffCapabilities.isStaff || (staffCapabilities.isSupport && !staffCapabilities.isAdmin && supportConsoleTab == 5)) {
                item(key = "stats_row") {
                    VoxChatBlockRow {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SafetyMetricCard(
                                label = "Open Reports",
                                value = "$openCount",
                                accent = if (openCount > 0) ModAmber else SafetyEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            SafetyMetricCard(
                                label = "Resolved",
                                value = "$resolvedCount",
                                accent = VoiceCyan,
                                modifier = Modifier.weight(1f)
                            )
                            SafetyMetricCard(
                                label = "Blocked",
                                value = "${blockedUsers.size}",
                                accent = LiveCoral,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (!staffCapabilities.isStaff || (staffCapabilities.isSupport && !staffCapabilities.isAdmin && supportConsoleTab == 5) || (staffCapabilities.isAdmin && adminConsoleTab == 6)) {
                item(key = "guidelines_banner") {
                    VoxChatBlockRow(
                        backgroundColor = SafetyEmerald.copy(alpha = 0.08f).compositeOver(VoxTheme.colors.cardSurface),
                        dividerColor = SafetyEmerald.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(SafetyEmerald.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = "Active protection",
                                    tint = SafetyEmerald,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Role-Coded Moderation Hierarchy",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SafetyEmerald
                                )
                                Text(
                                    text = "Admins (Red) · Support Staff (Green) · Pro (Blue) · Room Admins/Co-Admins (Purple). Report limit: up to 3 different users, 1 report per user per hour.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            if (!staffCapabilities.isStaff || (staffCapabilities.isSupport && !staffCapabilities.isAdmin && supportConsoleTab == 0) || (staffCapabilities.isAdmin && adminConsoleTab == 1 && adminReportsSubTab == 0)) {
            if (staffCapabilities.isStaff && businessHelpThreads.isNotEmpty()) {
                item(key = "business_help_heading") {
                    VoxChatBlockSectionHeader(
                        title = "Staff DM Monitoring & Help Queue",
                        count = businessHelpThreads.size,
                        accentColor = SafetyEmerald,
                        icon = Icons.Rounded.SupportAgent
                    )
                }
                items(businessHelpThreads, key = { "biz_help_${it.id}" }) { bizThread ->
                    val isReported = bizThread.reportStaffAccessOpen
                    val isHelp = bizThread.staffHelpRequested
                    val isAdminEscalated = bizThread.isAdminEscalationRequested()
                    val isBiz = bizThread.isCompanyThread()
                    val isPrivateYouthSafetyDm = !bizThread.isGroup && isReported
                    val isPrivateHelpDm = !bizThread.isGroup && isHelp && !isReported
                    val cardAccent = when {
                        isPrivateYouthSafetyDm || isAdminEscalated || bizThread.groupDisabled -> LiveCoral
                        isReported -> ModAmber
                        else -> SafetyEmerald
                    }
                    VoxChatBlockRow(
                        backgroundColor = cardAccent.copy(alpha = 0.07f).compositeOver(VoxTheme.colors.cardSurface),
                        dividerColor = cardAccent.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = when {
                                        !bizThread.isGroup ->
                                            "Private DM: ${bizThread.userAName.ifBlank { "User A" }} & ${bizThread.userBName.ifBlank { "User B" }}"
                                        bizThread.groupName.isNotBlank() -> bizThread.groupName
                                        isBiz -> "Business Group DM"
                                        else -> "Group DM (${bizThread.participantIds.size} members)"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (isPrivateYouthSafetyDm) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = LiveCoral.copy(alpha = 0.22f)
                                        ) {
                                            Text(
                                                text = "18+ / <18 ALERT",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = LiveCoral,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    if (isAdminEscalated) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = LiveCoral.copy(alpha = 0.22f)
                                        ) {
                                            Text(
                                                text = "ADMIN REQUESTED",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = LiveCoral,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                    } else if (isHelp) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = SafetyEmerald.copy(alpha = 0.2f)
                                        ) {
                                            Text(
                                                text = if (isPrivateHelpDm) "DM HELP" else "HELP",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = SafetyEmerald,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    if (isReported && !isPrivateYouthSafetyDm) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = ModAmber.copy(alpha = 0.22f)
                                        ) {
                                            Text(
                                                text = "REPORTED",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = ModAmber,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    if (bizThread.groupDisabled) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = LiveCoral.copy(alpha = 0.2f)
                                        ) {
                                            Text(
                                                text = "DISABLED",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = LiveCoral,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (bizThread.staffHelpReason.isNotBlank()) {
                                Text(
                                    text = "Help Request: ${bizThread.staffHelpReason}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (bizThread.lastReportSummary.isNotBlank()) {
                                Text(
                                    text = if (isPrivateYouthSafetyDm) bizThread.lastReportSummary else "Report: ${bizThread.lastReportSummary}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isPrivateYouthSafetyDm) LiveCoral else ModAmber
                                )
                            }
                            if (bizThread.staffHelpReason.isBlank() && bizThread.lastReportSummary.isBlank()) {
                                Text(
                                    text = when {
                                        isPrivateYouthSafetyDm ->
                                            "Youth Safety monitoring open. Enter visibly or invisibly to monitor this private DM."
                                        isPrivateHelpDm ->
                                            "User requested Staff/Admin help in this private DM. Tap Visible or Invisible to join."
                                        else ->
                                            "Staff access is open for this Group DM. Enter visibly or invisibly to assist or moderate."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Button(
                                    onClick = { onEnterBusinessHelpDm(bizThread, false) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SafetyEmerald,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 38.dp)
                                        .testTag("enter_business_help_dm_${bizThread.id}")
                                ) {
                                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Visible", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                                }
                                Button(
                                    onClick = { onEnterBusinessHelpDm(bizThread, true) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondary,
                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 38.dp)
                                        .testTag("enter_group_help_invisible_${bizThread.id}")
                                ) {
                                    Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Invisible", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onEndBusinessHelp(bizThread.id) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .testTag("end_business_help_dm_${bizThread.id}")
                                ) {
                                    Text("Resolve", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }
            }

            item(key = "reports_heading") {
                VoxChatBlockRow {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Flag,
                            contentDescription = null,
                            tint = ModAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (staffCapabilities.isStaff) {
                                "Safety Reports Queue"
                            } else {
                                "Your Submitted Reports"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    if (!staffCapabilities.isStaff) {
                        Text(
                            text = "Only reports you submitted appear here. Other users' report logs are private to VOX Staff.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val queueFilters = listOf(
                            Triple(0, "Open ($openCount)", "reports_filter_open"),
                            Triple(1, "Resolved ($resolvedCount)", "reports_filter_resolved"),
                            Triple(2, "All (${reports.size})", "reports_filter_all")
                        )
                        queueFilters.forEach { (idx, label, tag) ->
                            val selected = reportQueueFilter == idx
                            Surface(
                                onClick = { reportQueueFilter = idx },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag(tag)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                }
            }

            when (reportsState) {
                is UiState.Loading -> {
                    item(key = "reports_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = VoiceCyan)
                        }
                    }
                }

                is UiState.Error -> {
                    item(key = "reports_error") {
                        VoxChatBlockRow(
                            backgroundColor = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = reportsState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    val displayedReports = when (reportQueueFilter) {
                        0 -> reports.filter { it.statusEnum() == ReportStatus.OPEN }
                        1 -> reports.filter { it.statusEnum() != ReportStatus.OPEN }
                        else -> reports
                    }
                    if (displayedReports.isEmpty()) {
                        item(key = "reports_empty") {
                            VoxChatBlockRow(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "All clear",
                                        tint = SafetyEmerald,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = when (reportQueueFilter) {
                                            0 -> if (resolvedCount > 0) "No Open Safety Reports" else stringResource(R.string.empty_reports_title)
                                            1 -> "No Resolved Reports Yet"
                                            else -> stringResource(R.string.empty_reports_title)
                                        },
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = when (reportQueueFilter) {
                                            0 -> if (resolvedCount > 0) "$resolvedCount resolved report(s) moved to the Resolved tab." else stringResource(R.string.empty_reports_subtitle)
                                            1 -> "Resolved and dismissed safety reports will appear here."
                                            else -> stringResource(R.string.empty_reports_subtitle)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(displayedReports, key = { it.id }) { report ->
                            val targetDir = directoryByUid[report.targetUserId]
                            val targetUserProfile = allUsers.firstOrNull { it.userId == report.targetUserId }
                            val targetMessagingDisabled = targetUserProfile?.disableMessaging
                                ?: targetDir?.disableMessaging
                                ?: false
                            val targetIsAdmin = (staffTierByUid[report.targetUserId] ?: targetDir?.tierEnum()) == StaffTier.ADMIN
                            val targetIsBusiness = report.targetUserId in businessUserIds ||
                                targetDir?.isBusinessAccount(nowMillis) == true ||
                                targetUserProfile?.isBusinessAccount(nowMs = nowMillis) == true
                            val isBizReport = report.isBusinessDmReport()
                            val isGroupReport = report.isGroupDmReport()
                            val bizOwnerId = report.businessOwnerIdFromReport()
                            val supportBlockedByBusinessPolicy = !staffCapabilities.isAdmin &&
                                (targetIsBusiness || (isBizReport && report.targetUserId == bizOwnerId))
                            val isResolvingThisReport = report.id in resolvingReportIds
                            SafetyReportCard(
                                report = report,
                                isHostOrAdmin = staffCapabilities.isStaff,
                                isAdminViewer = staffCapabilities.isAdmin,
                                isResolving = isResolvingThisReport,
                                targetIsBusinessAccount = targetIsBusiness,
                                canToggleMessaging = staffCapabilities.isAdmin && !targetIsAdmin && report.targetUserId != currentUserId,
                                targetMessagingDisabled = targetMessagingDisabled,
                                isBusinessDmReport = isBizReport,
                                isGroupDmReport = isGroupReport,
                                canEnterReportedGroupDm = staffCapabilities.isStaff && isGroupReport && report.roomId.isNotBlank(),
                                canManageFeatureRestrictions = staffCapabilities.isStaff && !targetIsAdmin && !supportBlockedByBusinessPolicy && report.targetUserId != currentUserId,
                                canRemoveFromBusiness = isBizReport && bizOwnerId.isNotBlank() &&
                                    staffCapabilities.isStaff && !targetIsAdmin && !supportBlockedByBusinessPolicy && report.targetUserId != currentUserId,
                                canRequestBusinessAdminApproval = supportBlockedByBusinessPolicy && report.targetUserId != currentUserId,
                                canBanDevice = staffCapabilities.isAdmin && !targetIsAdmin && report.targetUserId != currentUserId,
                                onToggleMessaging = {
                                    onToggleUserMessagingDisabled(
                                        report.targetUserId,
                                        report.targetName,
                                        !targetMessagingDisabled
                                    )
                                },
                                onEnterReportedGroupVisible = {
                                    onEnterReportedGroupDmById(report.roomId, false)
                                },
                                onEnterReportedGroupInvisible = {
                                    onEnterReportedGroupDmById(report.roomId, true)
                                },
                                onOpenFeatureRestrictions = {
                                    featureRestrictionsTarget = report.targetUserId to report.targetName
                                },
                                onRemoveFromBusiness = { confirmRemoveBizUserReport = report },
                                onRequestBusinessAdminApproval = {
                                    val entry = targetDir ?: DirectoryEntry(
                                        id = report.targetUserId,
                                        userId = report.targetUserId,
                                        displayName = report.targetName,
                                        proTier = ProTier.BUSINESS.name
                                    )
                                    supportBusinessApprovalTarget = entry to BusinessApprovalAction.BAN
                                },
                                onBanDevice = { confirmBanDeviceReport = report },
                                onResolve = {
                                    if (!isResolvingThisReport) {
                                        resolvingReportIds = resolvingReportIds + report.id
                                        onResolveReport(
                                            report.id,
                                            ReportStatus.RESOLVED,
                                            "Reviewed and action taken"
                                        ) {
                                            resolvingReportIds = resolvingReportIds - report.id
                                        }
                                    }
                                },
                                onDismiss = {
                                    if (!isResolvingThisReport) {
                                        resolvingReportIds = resolvingReportIds + report.id
                                        onResolveReport(
                                            report.id,
                                            ReportStatus.DISMISSED,
                                            "Reviewed — no violation found"
                                        ) {
                                            resolvingReportIds = resolvingReportIds - report.id
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
            }

            if (!staffCapabilities.isStaff || (staffCapabilities.isSupport && !staffCapabilities.isAdmin && supportConsoleTab == 5) || (staffCapabilities.isAdmin && (adminConsoleTab == 6 || (adminConsoleTab == 1 && adminReportsSubTab == 0)))) {
            item(key = "blocked_heading") {
                VoxChatBlockRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { blockedUsersExpanded = !blockedUsersExpanded }
                        .testTag("toggle_blocked_users_section")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Block,
                                contentDescription = null,
                                tint = LiveCoral,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Blocked Users (${blockedUsers.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        Icon(
                            imageVector = if (blockedUsersExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (blockedUsersExpanded) "Collapse blocked users" else "Expand blocked users",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (blockedUsersExpanded) {
                if (blockedUsers.isEmpty()) {
                    item(key = "blocked_empty") {
                        VoxChatBlockRow(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "You haven't blocked anyone. Tap any user or chat message in a room to block them.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(blockedUsers, key = { it }) { blockedUid ->
                        VoxChatBlockRow(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = directoryByUid[blockedUid]?.effectiveDisplayName()?.ifBlank { "User ${blockedUid.take(14)}…" }
                                            ?: "User ${blockedUid.take(14)}…",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Messages hidden across all rooms",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onUnblockUser(blockedUid) },
                                    modifier = Modifier.testTag("unblock_$blockedUid")
                                ) {
                                    Text("Unblock")
                                }
                            }
                        }
                    }
                }
            }
            }

            item(key = "bottom_pad") {
                Spacer(modifier = Modifier.height(72.dp))
            }
        }
    }
    }

    userControlsPopupTarget?.let { selectedUser ->
        val freshUser = profileByUid[selectedUser.userId] ?: selectedUser
        val userTier = if (freshUser.userId == currentUserId) {
            StaffTier.ADMIN
        } else {
            staffTierByUid[freshUser.userId] ?: StaffTier.USER
        }
        val isOwnerTarget = staffRoles.any {
            it.userId == freshUser.userId && it.email.equals("daj18801@gmail.com", ignoreCase = true)
        }
        val protectOwnerFromCaller = isOwnerTarget && !isAppOwner && freshUser.userId != currentUserId
        val existingModFile = moderationFiles.firstOrNull { it.userId == freshUser.userId }
        val isBiz = directoryByUid[freshUser.userId]?.isBusinessAccount(nowMillis) == true ||
            freshUser.isBusinessAccount(userTier, nowMillis)

        AdminUserStaffControlsDialog(
            profile = freshUser,
            directoryEntry = directoryByUid[freshUser.userId],
            nowMillis = nowMillis,
            tier = userTier,
            isBusinessAccount = isBiz,
            isPrimaryOwner = isOwnerTarget,
            isViewerAppOwner = isAppOwner,
            staffPerkGrants = if (userTier == StaffTier.SUPPORT) perkGrants else emptyList(),
            fileReportCount = existingModFile?.reportCount ?: 0,
            onDismiss = { userControlsPopupTarget = null },
            onOpenCurrentSessions = if (realStaffCapabilities.isAdmin) {
                {
                    userControlsPopupTarget = null
                    sessionsInspectTarget = freshUser
                }
            } else null,
            onOpenOwnerInvisibleDms = if (realStaffCapabilities.isAdmin) {
                {
                    userControlsPopupTarget = null
                    ownerDmListTarget = freshUser
                }
            } else null,
            onOpenUserFileNotes = {
                userControlsPopupTarget = null
                inspectingModerationFile = existingModFile ?: UserModerationFile(
                    id = freshUser.userId,
                    userId = freshUser.userId,
                    targetName = freshUser.displayName.ifBlank { freshUser.handle.ifBlank { "User" } }
                )
            },
            onEdit = {
                userControlsPopupTarget = null
                if (protectOwnerFromCaller) {
                    onReportOwnerTamperAttempt(freshUser.userId, "edit the App Owner's account")
                } else {
                    userBeingEdited = freshUser
                }
            },
            onSuspend = {
                userControlsPopupTarget = null
                if (protectOwnerFromCaller) {
                    onReportOwnerTamperAttempt(freshUser.userId, "suspend the App Owner")
                } else {
                    userBeingSuspended = freshUser
                }
            },
            onOpenFeatureRestrictions = {
                userControlsPopupTarget = null
                if (protectOwnerFromCaller) {
                    onReportOwnerTamperAttempt(freshUser.userId, "edit the App Owner's feature restrictions")
                } else {
                    featureRestrictionsTarget = freshUser.userId to freshUser.displayName
                }
            },
            onAlert = {
                userControlsPopupTarget = null
                userReceivingAlert = freshUser
            },
            onSendToRoom = {
                userControlsPopupTarget = null
                userBeingTransferred = freshUser
            },
            onSendToSupport = {
                userControlsPopupTarget = null
                userBeingSentToSupport = freshUser
            },
            onToggleMessagingDisabled = {
                userControlsPopupTarget = null
                if (protectOwnerFromCaller) {
                    onReportOwnerTamperAttempt(freshUser.userId, "disable or edit the App Owner's messaging")
                } else {
                    onToggleUserMessagingDisabled(
                        freshUser.userId,
                        freshUser.displayName,
                        !freshUser.disableMessaging
                    )
                }
            },
            onRevokeBusiness = {
                userControlsPopupTarget = null
                if (protectOwnerFromCaller) {
                    onReportOwnerTamperAttempt(freshUser.userId, "revoke the App Owner's Business Account")
                } else {
                    adminConfirmRevokeBusinessTarget = directoryByUid[freshUser.userId] ?: DirectoryEntry(
                        id = freshUser.userId,
                        userId = freshUser.userId,
                        displayName = freshUser.displayName,
                        handle = freshUser.handle,
                        proTier = ProTier.BUSINESS.name
                    )
                }
            },
            onSetStaffTier = { nextTier ->
                userControlsPopupTarget = null
                if (protectOwnerFromCaller) {
                    val actionText = when (nextTier) {
                        StaffTier.USER -> "remove the App Owner as Admin"
                        StaffTier.SUPPORT -> "demote the App Owner to Support Staff"
                        StaffTier.ADMIN -> "modify the App Owner's Admin role"
                    }
                    onReportOwnerTamperAttempt(freshUser.userId, actionText)
                } else {
                    onSetUserStaffTier(
                        freshUser.userId,
                        freshUser.displayName,
                        nextTier,
                        nextTier == StaffTier.ADMIN
                    )
                }
            },
            onLiftSuspension = {
                userControlsPopupTarget = null
                if (protectOwnerFromCaller) {
                    onReportOwnerTamperAttempt(freshUser.userId, "modify the App Owner's suspension state")
                } else {
                    onAdminRemoveUserSuspension(
                        freshUser.userId,
                        freshUser.displayName.ifBlank { freshUser.handle.ifBlank { "User" } }
                    )
                }
            }
        )
    }

    sessionsInspectTarget?.let { targetUser ->
        if (realStaffCapabilities.isAdmin) {
            val freshTarget = profileByUid[targetUser.userId] ?: targetUser
            val ownerMonitorState by LivePttSessionManager.ownerInvisibleMonitorState.collectAsStateWithLifecycle()
            UserCurrentSessionsDialog(
                targetUser = freshTarget,
                canListenInPtt = realStaffCapabilities.isAdmin,
                activeOwnerMonitorThreadId = ownerMonitorState?.threadId,
                onLoadSessions = onLoadUserCurrentSessions,
                onListenInPtt = { threadId, title ->
                    onStartOwnerInvisiblePttListenIn(threadId, title)
                },
                onStopListenIn = { LivePttSessionManager.stopOwnerInvisiblePttListenIn() },
                onDismiss = { sessionsInspectTarget = null }
            )
        }
    }

    ownerDmListTarget?.let { targetUser ->
        if (realStaffCapabilities.isAdmin && ownerDmHistorySelection == null) {
            val freshTarget = profileByUid[targetUser.userId] ?: targetUser
            OwnerInvisibleDmListDialog(
                targetUser = freshTarget,
                onLoadThreads = onLoadUserDirectThreadsInvisible,
                onSelectThread = { thread ->
                    ownerDmHistorySelection = freshTarget to thread
                },
                onDismiss = { ownerDmListTarget = null }
            )
        }
    }

    ownerDmHistorySelection?.let { (targetUser, thread) ->
        if (realStaffCapabilities.isAdmin) {
            OwnerInvisibleDmHistoryDialog(
                targetUser = targetUser,
                thread = thread,
                onLoadMessages = onLoadDirectThreadMessagesInvisible,
                onBackToThreads = { ownerDmHistorySelection = null },
                onDismiss = {
                    ownerDmHistorySelection = null
                    ownerDmListTarget = null
                }
            )
        }
    }

    inspectingModerationFile?.let { file ->
        val notesFlow = remember(file.userId) { onObserveUserFileNotes(file.userId) }
        UserFileNotesDialog(
            file = file,
            notesFlow = notesFlow,
            isAdmin = staffCapabilities.isAdmin,
            onAddNote = if (staffCapabilities.isStaff) {
                { noteText, onSaved ->
                    onAddStaffNoteToUserFile(
                        file.userId,
                        file.targetName.ifBlank { "User" },
                        noteText,
                        onSaved
                    )
                }
            } else null,
            onEditNote = if (staffCapabilities.isStaff) {
                { note, updatedText, onSaved ->
                    onUpdateUserFileNote(
                        file.userId,
                        file.targetName.ifBlank { "User" },
                        note.id,
                        updatedText,
                        onSaved
                    )
                }
            } else null,
            onDeleteNote = if (staffCapabilities.isAdmin) {
                { note ->
                    onDeleteUserFileNote(file.userId, file.targetName.ifBlank { "User" }, note.id)
                }
            } else null,
            onDismiss = { inspectingModerationFile = null },
            onResolveClick = {
                inspectingModerationFile = null
                resolvingModerationFile = file
            }
        )
    }

    resolvingModerationFile?.let { file ->
        ResolveInvestigationDialog(
            file = file,
            onConfirmResolve = { resolutionNote, resetReportCount ->
                onResolveInvestigation(
                    file.userId,
                    file.targetName.ifBlank { "User" },
                    resolutionNote,
                    resetReportCount
                ) {
                    resolvingModerationFile = null
                }
            },
            onDismiss = { resolvingModerationFile = null }
        )
    }

    supportRequestTarget?.let { target ->
        RequestSuspensionDialog(
            targetName = target.displayName.ifBlank { target.userId.take(10) },
            onSubmit = { reason ->
                onSubmitSuspensionRequest(
                    target.userId,
                    target.displayName.ifBlank { "User" },
                    reason
                ) {
                    supportRequestTarget = null
                }
            },
            onDismiss = { supportRequestTarget = null }
        )
    }

    supportBusinessApprovalTarget?.let { (target, initialAction) ->
        RequestBusinessActionApprovalDialog(
            targetName = target.displayName.ifBlank { target.userId.take(10) },
            initialAction = initialAction,
            onSubmit = { action, reason ->
                onSubmitBusinessApprovalRequest(
                    target.userId,
                    target.displayName.ifBlank { "Business Account" },
                    action,
                    reason
                ) {
                    supportBusinessApprovalTarget = null
                }
            },
            onDismiss = { supportBusinessApprovalTarget = null }
        )
    }

    adminConfirmRevokeBusinessTarget?.let { target ->
        var revokeReason by remember(target.userId) { mutableStateOf("") }
        val bizGold = usernameColor(StaffTier.USER, isBusiness = true)
        AlertDialog(
            onDismissRequest = { adminConfirmRevokeBusinessTarget = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Business,
                    contentDescription = "Remove Business Account",
                    tint = LiveCoral
                )
            },
            title = { Text("Remove Business Account?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = target.displayName.ifBlank { target.userId.take(12) },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = bizGold
                        )
                        BusinessAccountBadge()
                    }
                    Text(
                        text = "This downgrades the account to Free, deactivates its Company Codes, and sends an urgent Admin notice.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = revokeReason,
                        onValueChange = { revokeReason = it.take(240) },
                        label = { Text("Admin Reason (Required)") },
                        placeholder = { Text("Explain why this Business Account is being removed…") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_revoke_business_reason_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = revokeReason.trim()
                        if (clean.length >= 3) {
                            onAdminRevokeBusinessAccount(
                                target.userId,
                                target.displayName.ifBlank { "Business Account" },
                                clean
                            )
                            adminConfirmRevokeBusinessTarget = null
                        }
                    },
                    enabled = revokeReason.trim().length >= 3,
                    colors = ButtonDefaults.buttonColors(containerColor = LiveCoral, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_admin_revoke_business_button")
                ) {
                    Text("Remove Business", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { adminConfirmRevokeBusinessTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    reviewingSuspensionRequest?.let { req ->
        AdminReviewSuspensionRequestDialog(
            request = req,
            onSubmitDecision = { decision, timedHours, adminNote ->
                onAdminReviewSuspensionRequest(req, decision, timedHours, adminNote) {
                    reviewingSuspensionRequest = null
                }
            },
            onOpenEditBusinessUser = { targetUid ->
                val prof = profileByUid[targetUid] ?: directoryByUid[targetUid]?.let { d ->
                    UserProfile(
                        id = d.userId,
                        userId = d.userId,
                        displayName = d.displayName,
                        handle = d.handle,
                        bio = d.bio,
                        proTier = d.proTier,
                        disableMessaging = d.disableMessaging
                    )
                }
                if (prof != null) {
                    userBeingEdited = prof
                }
            },
            onDismiss = { reviewingSuspensionRequest = null }
        )
    }

    if (showIssueRefundDialog && staffCapabilities.isStaff) {
        IssueRefundDialog(
            directoryEntries = directoryEntries,
            allTransactions = allTransactions,
            allCreatorSubscriptions = allCreatorSubscriptions,
            isSupportOnly = staffCapabilities.isSupport && !staffCapabilities.isAdmin,
            onDismiss = { showIssueRefundDialog = false },
            onConfirmRefund = { targetUid, targetName, refundType, itemLabel, amountCents, txId, subId, reason ->
                onIssueRefund(targetUid, targetName, refundType, itemLabel, amountCents, txId, subId, reason) {
                    showIssueRefundDialog = false
                }
            }
        )
    }

    if (showPlayChargebackDialog && staffCapabilities.isStaff) {
        PlayChargebackClawbackDialog(
            allUsers = allUsers,
            allTransactions = allTransactions,
            initialTargetUser = playChargebackPrefillUser,
            onDismiss = {
                showPlayChargebackDialog = false
                playChargebackPrefillUser = null
            },
            onConfirmClawback = { targetUid, targetName, orderId, amountCents, pointsToClaw, reason ->
                onProcessPlayChargeback(targetUid, targetName, orderId, amountCents, pointsToClaw, reason) { ok ->
                    if (ok) {
                        showPlayChargebackDialog = false
                        playChargebackPrefillUser = null
                    }
                }
            }
        )
    }

    reversingGiftTransaction?.let { giftTx ->
        if (staffCapabilities.isStaff) {
            AdminReverseGiftDialog(
                transaction = giftTx,
                allUsers = allUsers,
                onDismiss = { reversingGiftTransaction = null },
                onConfirmReverse = { tx, mode, reason, onFinished ->
                    onReverseUserGift(tx, mode, reason) { ok ->
                        onFinished(ok)
                        if (ok) reversingGiftTransaction = null
                    }
                }
            )
        }
    }

    if (showLiveRoomsPulseDialog && staffCapabilities.isAdmin) {
        AdminLiveRoomsPulseDialog(
            activeLiveRooms = activeLiveRooms,
            onOpenRoom = { roomId ->
                if (officialVoxChatRoom != null && roomId == officialVoxChatRoom.id) {
                    onOpenOfficialVoxChat()
                } else {
                    onOpenLiveRoom(roomId)
                }
            },
            onOpenRoomSettings = {
                expandedAppSection = "vox_chat"
                navigateAdminTab(6)
            },
            isClearingStuckUsers = isClearingStuckRoomUsers,
            onClearStuckUsers = onClearStuckRoomUsers,
            onDismiss = { showLiveRoomsPulseDialog = false }
        )
    }

    if (showGrantPerkDialog && staffCapabilities.isStaff) {
        GrantAppPerkDialog(
            directoryEntries = directoryEntries,
            onDismiss = { showGrantPerkDialog = false },
            onConfirmGrant = { targetUid, targetName, perkType, detailValue, pts, reason ->
                onGrantAppPerk(targetUid, targetName, perkType, detailValue, pts, reason) {
                    showGrantPerkDialog = false
                }
            }
        )
    }

    selectedLimitHitForQuickAction?.let { hit ->
        if (staffCapabilities.isAdmin) {
            GrantUnlimitedPassDialog(
                directoryEntries = directoryEntries,
                preselectedUserId = hit.userId,
                preselectedUserName = hit.displayName.ifBlank { hit.userId.take(12) },
                limitContextLabel = "Hit ${hit.limitTypeEnum().label} · ${hit.limitLabel}",
                onOpenUserProfile = onOpenUserProfile,
                onDismiss = { selectedLimitHitForQuickAction = null },
                onConfirmGrant = { targetUid, targetName, perkType, detailValue, reason ->
                    onGrantAppPerk(targetUid, targetName, perkType, detailValue, 0L, reason) {
                        selectedLimitHitForQuickAction = null
                    }
                }
            )
        }
    }

    if (showGrantUnlimitedPassDialog && staffCapabilities.isStaff) {
        GrantUnlimitedPassDialog(
            directoryEntries = directoryEntries,
            onOpenUserProfile = onOpenUserProfile,
            onDismiss = { showGrantUnlimitedPassDialog = false },
            onConfirmGrant = { targetUid, targetName, perkType, detailValue, reason ->
                onGrantAppPerk(targetUid, targetName, perkType, detailValue, 0L, reason) {
                    showGrantUnlimitedPassDialog = false
                }
            }
        )
    }

    userBeingEdited?.let { target ->
        EditUserAdminDialog(
            profile = target,
            onSave = { displayName, handle, bio, globallyBanned, disableCreateRoom, disableEnterRoom, disableMic, disableVideo, suspendedUntilMillis, suspensionReason, pointsBalance, proLifetime, disableMessaging, perkEdits ->
                onAdminEditUser(
                    target.userId,
                    displayName,
                    handle,
                    bio,
                    globallyBanned,
                    disableCreateRoom,
                    disableEnterRoom,
                    disableMic,
                    disableVideo,
                    suspendedUntilMillis,
                    suspensionReason,
                    pointsBalance,
                    proLifetime,
                    disableMessaging,
                    perkEdits
                )
            },
            onDismiss = { userBeingEdited = null }
        )
    }

    userBeingSuspended?.let { target ->
        SuspendUserDialog(
            targetName = target.displayName,
            onSuspend = { mins, reason ->
                onSuspendUser(target.userId, target.displayName, mins, reason)
            },
            onDismiss = { userBeingSuspended = null }
        )
    }

    if (staffCapabilities.isAdmin) {
        userReceivingAlert?.let { target ->
            SendOrEditAlertDialog(
                existingAlert = null,
                targetName = target.displayName,
                onSave = { title, message, severity, _ ->
                    onSendDirectAlert(target.userId, target.displayName, title, message, severity)
                },
                onDismiss = { userReceivingAlert = null }
            )
        }
    }

    userBeingTransferred?.let { target ->
        SendUserToRoomDialog(
            targetName = target.displayName,
            availableRooms = liveRooms,
            onSendToRoom = { destRoom, reason ->
                onSendUserToRoom(target.userId, target.displayName, destRoom, "", reason)
                userBeingTransferred = null
            },
            onDismiss = { userBeingTransferred = null }
        )
    }

    userBeingSentToSupport?.let { target ->
        val eligibleSupport = remember(staffDirectoryMembers, target.userId, nowMillis) {
            staffDirectoryMembers
                .filter { it.userId != target.userId }
                .sortedWith(
                    compareByDescending<DirectoryEntry> { it.tierEnum() == StaffTier.SUPPORT }
                        .thenByDescending { it.isCurrentlyOnline(nowMillis) }
                        .thenBy { it.displayName.lowercase() }
                )
        }
        var selectedSupportId by remember(eligibleSupport) {
            mutableStateOf(eligibleSupport.firstOrNull()?.userId.orEmpty())
        }
        var reasonDraft by remember(target.userId) { mutableStateOf("") }
        var isSending by remember(target.userId) { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!isSending) userBeingSentToSupport = null },
            title = {
                Text("Send ${target.displayName} to Support Chat")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Choose a Support or Admin team member to open a live private support chat with ${target.displayName}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (eligibleSupport.isEmpty()) {
                        Text(
                            text = "No Support or Admin members available.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 80.dp, max = 260.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            items(eligibleSupport, key = { "pick_support_${it.userId}" }) { staff ->
                                val selected = selectedSupportId == staff.userId
                                val online = staff.isCurrentlyOnline(nowMillis)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    },
                                    border = BorderStroke(
                                        width = if (selected) 1.25.dp else 0.75.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedSupportId = staff.userId }
                                        .testTag("safety_pick_support_${staff.userId}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        PresenceStatusDot(
                                            status = if (online) PresenceStatus.ONLINE else PresenceStatus.OFFLINE
                                        )
                                        Text(
                                            text = staff.displayName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = usernameColor(staff.tierEnum()),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        StaffTierBadge(tier = staff.tierEnum())
                                    }
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = reasonDraft,
                        onValueChange = { reasonDraft = it.take(180) },
                        label = { Text("Note / Topic (optional)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("safety_support_handoff_reason")
                    )
                }
            },
            confirmButton = {
                val chosenSupport = eligibleSupport.firstOrNull { it.userId == selectedSupportId }
                Button(
                    onClick = {
                        if (chosenSupport != null) {
                            val targetEntry = directoryByUid[target.userId] ?: DirectoryEntry(
                                userId = target.userId,
                                displayName = target.displayName,
                                handle = target.handle,
                                bio = target.bio,
                                avatarColorHex = target.avatarColorHex,
                                staffTier = (staffTierByUid[target.userId] ?: StaffTier.USER).name
                            )
                            isSending = true
                            onSendUserToSupportChat(targetEntry, chosenSupport, reasonDraft) {
                                isSending = false
                                userBeingSentToSupport = null
                            }
                        }
                    },
                    enabled = chosenSupport != null && !isSending,
                    modifier = Modifier.testTag("safety_confirm_send_support_button")
                ) {
                    Text(if (isSending) "Sending…" else "Send Now")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { userBeingSentToSupport = null },
                    enabled = !isSending
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    alertBeingEdited?.let { existing ->
        SendOrEditAlertDialog(
            existingAlert = existing,
            targetName = existing.targetName.ifBlank { "Member" },
            onSave = { title, message, severity, reopen ->
                onAdminEditAlert(existing.id, title, message, severity, reopen)
            },
            onDelete = { onAdminDeleteAlert(existing.id) },
            onDismiss = { alertBeingEdited = null }
        )
    }

    if (showAdminCreateTicketDialog) {
        CreateSupportTicketDialog(
            initialStaffMember = adminTicketTargetStaff,
            onDismiss = {
                showAdminCreateTicketDialog = false
                adminTicketTargetStaff = null
            },
            onSubmit = { category, subject, details, assignedStaffId, assignedStaffName ->
                onCreateSupportTicket(
                    category,
                    subject,
                    details,
                    assignedStaffId,
                    assignedStaffName
                ) {
                    showAdminCreateTicketDialog = false
                    adminTicketTargetStaff = null
                }
            }
        )
    }

    adminTicketBeingReplied?.let { ticket ->
        RespondSupportTicketDialog(
            ticket = ticket,
            onDismiss = { adminTicketBeingReplied = null },
            onSubmit = { status: SupportTicketStatus, response: String, photoBytes: ByteArray?, onCompleted: (Boolean) -> Unit ->
                onReplyToSupportTicket(ticket.id, status, response, photoBytes) { success: Boolean ->
                    onCompleted(success)
                    if (success) {
                        adminTicketBeingReplied = null
                    }
                }
            }
        )
    }

    adminLongPressedTicket?.let { ticket ->
        val requesterEntry = directoryByUid[ticket.requesterId]
        val requesterName = requesterEntry?.displayName?.takeIf { it.isNotBlank() }
            ?: ticket.requesterName.ifBlank { "Member" }
        val requesterColor = requesterEntry?.avatarColorHex ?: "#0088FF"
        val requesterTier = requesterEntry?.tierEnum() ?: StaffTier.fromRaw(ticket.requesterTier)
        SupportTicketLongPressMenuDialog(
            ticket = ticket,
            currentUserId = currentUserId,
            isStaff = staffCapabilities.isStaff,
            requesterEntry = requesterEntry,
            onViewTicket = { adminViewingTicket = ticket },
            onReplyTicket = { adminTicketBeingReplied = ticket },
            onEditTicket = { adminEditingTicket = ticket },
            onViewUserProfile = { onOpenUserProfile(ticket.requesterId) },
            onDmUser = {
                onStartChatWithUser(ticket.requesterId, requesterName, requesterColor, requesterTier)
            },
            onDeleteTicket = { adminDeletingTicket = ticket },
            onQuickUpdateStatus = { newStatus: SupportTicketStatus ->
                onReplyToSupportTicket(ticket.id, newStatus, "", null) { _: Boolean -> }
            },
            onDismiss = { adminLongPressedTicket = null }
        )
    }

    adminViewingTicket?.let { ticket ->
        val requesterEntry = directoryByUid[ticket.requesterId]
        val requesterName = requesterEntry?.displayName?.takeIf { it.isNotBlank() }
            ?: ticket.requesterName.ifBlank { "Member" }
        val requesterColor = requesterEntry?.avatarColorHex ?: "#0088FF"
        val requesterTier = requesterEntry?.tierEnum() ?: StaffTier.fromRaw(ticket.requesterTier)
        ViewSupportTicketDialog(
            ticket = ticket,
            currentUserId = currentUserId,
            isStaff = staffCapabilities.isStaff,
            onReply = { adminTicketBeingReplied = ticket },
            onEdit = { adminEditingTicket = ticket },
            onViewUserProfile = { onOpenUserProfile(ticket.requesterId) },
            onDmUser = {
                onStartChatWithUser(ticket.requesterId, requesterName, requesterColor, requesterTier)
            },
            onDismiss = { adminViewingTicket = null }
        )
    }

    adminEditingTicket?.let { ticket ->
        EditSupportTicketDialog(
            ticket = ticket,
            onDismiss = { adminEditingTicket = null },
            onSubmit = { category, subject, details ->
                onEditSupportTicket(ticket.id, category, subject, details) {
                    adminEditingTicket = null
                }
            }
        )
    }

    adminDeletingTicket?.let { ticket ->
        ConfirmDeleteSupportTicketDialog(
            ticket = ticket,
            isStaff = staffCapabilities.isStaff,
            onConfirm = {
                onDeleteSupportTicket(ticket) {
                    adminDeletingTicket = null
                }
            },
            onDismiss = { adminDeletingTicket = null }
        )
    }

    if (showSendBroadcastDialog) {
        var broadcastTitle by remember { mutableStateOf("") }
        var broadcastBody by remember { mutableStateOf("") }
        var broadcastSeverity by remember { mutableStateOf(AlertSeverity.INFO) }
        var isSendingBroadcast by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!isSendingBroadcast) showSendBroadcastDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Send App Message to All Users",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "This announcement will appear live for every signed-in user across VOX.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AlertSeverity.entries.forEach { sev ->
                            val sevColor = when (sev) {
                                AlertSeverity.URGENT -> LiveCoral
                                AlertSeverity.WARNING -> ModAmber
                                AlertSeverity.INFO -> MaterialTheme.colorScheme.primary
                            }
                            FilterChip(
                                selected = broadcastSeverity == sev,
                                onClick = { broadcastSeverity = sev },
                                label = { Text(sev.name, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = sevColor,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.testTag("admin_broadcast_severity_${sev.name}")
                            )
                        }
                    }
                    OutlinedTextField(
                        value = broadcastTitle,
                        onValueChange = { broadcastTitle = it.take(80) },
                        label = { Text("Headline") },
                        placeholder = { Text("e.g., New Feature or Maintenance Notice") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_broadcast_title_input")
                    )
                    OutlinedTextField(
                        value = broadcastBody,
                        onValueChange = { broadcastBody = it.take(500) },
                        label = { Text("Message to all users") },
                        placeholder = { Text("Write the announcement you want every user to see…") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_broadcast_body_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isSendingBroadcast = true
                        onSendAppBroadcast(broadcastTitle, broadcastBody, broadcastSeverity) {
                            isSendingBroadcast = false
                            showSendBroadcastDialog = false
                        }
                    },
                    enabled = broadcastTitle.trim().isNotEmpty() &&
                        broadcastBody.trim().isNotEmpty() &&
                        !isSendingBroadcast,
                    modifier = Modifier.testTag("admin_confirm_send_broadcast_button")
                ) {
                    Text(if (isSendingBroadcast) "Sending…" else "Send to All Users")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSendBroadcastDialog = false },
                    enabled = !isSendingBroadcast
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showMassVoxDmDialog) {
        val adminDisplayName = userProfile?.effectiveDisplayName()?.ifBlank { "Admin" } ?: "Admin"
        var massTitle by remember { mutableStateOf("") }
        var massBody by remember { mutableStateOf("") }
        var massIsUrgent by remember { mutableStateOf(false) }
        var attachAdminUsername by remember { mutableStateOf(false) }
        var isSendingMassDm by remember { mutableStateOf(false) }

        Dialog(
            onDismissRequest = { if (!isSendingMassDm) showMassVoxDmDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .imePadding()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        if (!isSendingMassDm) showMassVoxDmDialog = false
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                        .testTag("admin_mass_dm_dialog")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = SnapBlue,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Send VOX Private Message",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { if (!isSendingMassDm) showMassVoxDmDialog = false },
                                enabled = !isSendingMassDm,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Text(
                            text = "Sends to every user's Chats inbox · Only Staff & Admins can reply.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Type:",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FilterChip(
                                selected = !massIsUrgent,
                                onClick = { massIsUrgent = false },
                                label = { Text("Update", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("admin_mass_dm_type_update")
                            )
                            FilterChip(
                                selected = massIsUrgent,
                                onClick = { massIsUrgent = true },
                                label = { Text("Urgent Alert", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = LiveCoral,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.testTag("admin_mass_dm_type_alert")
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "From:",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FilterChip(
                                selected = !attachAdminUsername,
                                onClick = { attachAdminUsername = false },
                                label = {
                                    Text(
                                        text = "VOX",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("admin_mass_dm_sender_vox")
                            )
                            FilterChip(
                                selected = attachAdminUsername,
                                onClick = { attachAdminUsername = true },
                                label = {
                                    Text(
                                        text = "VOX · $adminDisplayName",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("admin_mass_dm_sender_username")
                            )
                        }

                        OutlinedTextField(
                            value = massTitle,
                            onValueChange = { massTitle = it.take(80) },
                            label = { Text("Subject (optional)") },
                            placeholder = { Text("e.g., VOX App Update") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_mass_dm_title_input")
                        )

                        OutlinedTextField(
                            value = massBody,
                            onValueChange = { massBody = it.take(400) },
                            label = { Text("Private message to every user") },
                            placeholder = { Text("Write your official VOX update or alert…") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_mass_dm_body_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { showMassVoxDmDialog = false },
                                enabled = !isSendingMassDm,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Cancel")
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Button(
                                onClick = {
                                    isSendingMassDm = true
                                    onSendMassVoxDm(massTitle, massBody, massIsUrgent, attachAdminUsername) {
                                        isSendingMassDm = false
                                        showMassVoxDmDialog = false
                                    }
                                },
                                enabled = massBody.trim().isNotEmpty() && !isSendingMassDm,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (massIsUrgent) LiveCoral else MaterialTheme.colorScheme.primary,
                                    contentColor = if (massIsUrgent) Color.White else MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_confirm_send_mass_dm_button")
                            ) {
                                Text(if (isSendingMassDm) "Sending…" else "Send to All")
                            }
                        }
                    }
                }
            }
        }
    }

    editingMassVoxMessage?.let { targetMassMsg ->
        val adminDisplayName = userProfile?.effectiveDisplayName()?.ifBlank { "Admin" } ?: "Admin"
        val isOwnOrVoxMass = targetMassMsg.senderName.equals("VOX", ignoreCase = true) ||
            targetMassMsg.senderName.startsWith("VOX ·") ||
            targetMassMsg.senderId == currentUserId
        var editedText by remember(targetMassMsg.id) { mutableStateOf(targetMassMsg.text) }
        var attachNameOnEdit by remember(targetMassMsg.id) {
            mutableStateOf(!targetMassMsg.senderName.equals("VOX", ignoreCase = true))
        }
        var isSavingEdit by remember(targetMassMsg.id) { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!isSavingEdit) editingMassVoxMessage = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = "Edit Mass VOX Message",
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Updates this message across every user's official VOX inbox.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isOwnOrVoxMass) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Sender (tap to choose)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = !attachNameOnEdit,
                                    onClick = { attachNameOnEdit = false },
                                    label = { Text("VOX", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.testTag("admin_edit_mass_dm_sender_vox")
                                )
                                FilterChip(
                                    selected = attachNameOnEdit,
                                    onClick = { attachNameOnEdit = true },
                                    label = { Text("VOX · $adminDisplayName", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.testTag("admin_edit_mass_dm_sender_username")
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = editedText,
                        onValueChange = { editedText = it.take(500) },
                        label = { Text("Message text") },
                        minLines = 3,
                        maxLines = 7,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_edit_mass_dm_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isSavingEdit = true
                        val updatedSender = if (isOwnOrVoxMass) {
                            if (attachNameOnEdit) "VOX · $adminDisplayName".take(40) else "VOX"
                        } else {
                            null
                        }
                        onEditMassVoxMessage(targetMassMsg, editedText, updatedSender) {
                            isSavingEdit = false
                            editingMassVoxMessage = null
                        }
                    },
                    enabled = editedText.trim().isNotEmpty() && !isSavingEdit,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("admin_confirm_edit_mass_dm_button")
                ) {
                    Text(if (isSavingEdit) "Saving…" else "Save Changes")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingMassVoxMessage = null },
                    enabled = !isSavingEdit
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    deletingMassVoxMessage?.let { targetDeleteMsg ->
        var isDeletingMassMsg by remember(targetDeleteMsg.id) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!isDeletingMassMsg) deletingMassVoxMessage = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = null,
                    tint = LiveCoral
                )
            },
            title = {
                Text(
                    text = "Delete Mass VOX Message?",
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Text(
                    text = "This removes the message from every user's official VOX private message thread.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        isDeletingMassMsg = true
                        onDeleteMassVoxMessage(targetDeleteMsg) {
                            isDeletingMassMsg = false
                            deletingMassVoxMessage = null
                        }
                    },
                    enabled = !isDeletingMassMsg,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LiveCoral,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("admin_confirm_delete_mass_dm_button")
                ) {
                    Text(if (isDeletingMassMsg) "Deleting…" else "Delete Everywhere")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deletingMassVoxMessage = null },
                    enabled = !isDeletingMassMsg
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showClearMassVoxHistoryDialog) {
        var isClearingMassVoxHistory by remember { mutableStateOf(false) }
        val count = massVoxMessages.size
        val countLabel = if (count == 1) "1 sent Mass VOX message" else "$count sent Mass VOX messages"
        AlertDialog(
            onDismissRequest = { if (!isClearingMassVoxHistory) showClearMassVoxHistoryDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteSweep,
                    contentDescription = null,
                    tint = LiveCoral
                )
            },
            title = {
                Text(
                    text = "Clear Mass VOX History?",
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Text(
                    text = "This permanently removes all $countLabel from every user's official VOX private message thread and clears the history list. This cannot be undone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        isClearingMassVoxHistory = true
                        onClearMassVoxHistory { succeeded ->
                            isClearingMassVoxHistory = false
                            if (succeeded) {
                                showClearMassVoxHistoryDialog = false
                            }
                        }
                    },
                    enabled = !isClearingMassVoxHistory,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LiveCoral,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("admin_confirm_clear_mass_vox_history_button")
                ) {
                    Text(if (isClearingMassVoxHistory) "Clearing…" else "Clear All History")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearMassVoxHistoryDialog = false },
                    enabled = !isClearingMassVoxHistory
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    confirmRemoveBizUserReport?.let { rep ->
        val ownerId = rep.businessOwnerIdFromReport()
        AlertDialog(
            onDismissRequest = { confirmRemoveBizUserReport = null },
            icon = { Icon(Icons.Rounded.PersonRemove, contentDescription = null, tint = LiveCoral) },
            title = { Text("Remove User from Business Account?") },
            text = {
                Text(
                    "Remove ${rep.targetName} from this Business Account and its Group DM? Their unique Employee PIN will be permanently revoked so they cannot sign back in under another name."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmRemoveBizUserReport = null
                        onRemoveUserFromBusinessAccount(ownerId, rep.targetUserId, rep.targetName, rep.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LiveCoral, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_remove_from_business_button")
                ) {
                    Text("Remove & Revoke PIN")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemoveBizUserReport = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    confirmBanDeviceReport?.let { rep ->
        AlertDialog(
            onDismissRequest = { confirmBanDeviceReport = null },
            icon = { Icon(Icons.Rounded.PhonelinkErase, contentDescription = null, tint = LiveCoral) },
            title = { Text("Ban User's Device?") },
            text = {
                Text(
                    "Permanently ban ${rep.targetName} and their device from VOX? They will be blocked from signing in again on this device with any email."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmBanDeviceReport = null
                        onAdminBanReportedDevice(
                            rep.targetUserId,
                            rep.targetName,
                            "Device banned following reported message (${rep.categoryEnum().label})",
                            rep.id
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LiveCoral, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_ban_reported_device_button")
                ) {
                    Text("Ban Device Permanently")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmBanDeviceReport = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    featureRestrictionsTarget?.let { (targetUid, targetName) ->
        val pendingFlaggedDev = restrictingFlaggedDevice
        FeatureRestrictionsDialog(
            targetName = targetName,
            targetProfile = loadedRestrictionProfile ?: profileByUid[targetUid],
            isLoadingProfile = isLoadingRestrictionProfile,
            isAdmin = staffCapabilities.isAdmin,
            onSave = { disabledFeatures, featureSuspensions, reason ->
                onUpdateUserFeatureRestrictions(
                    targetUid,
                    targetName,
                    disabledFeatures,
                    featureSuspensions,
                    reason
                ) {
                    if (pendingFlaggedDev != null && pendingFlaggedDev.returningUserId == targetUid) {
                        onStaffMarkFlaggedDeviceRestricted(
                            pendingFlaggedDev.deviceHash,
                            targetName,
                            reason.ifBlank { "Restricted app features applied after staff review." }
                        )
                    }
                    restrictingFlaggedDevice = null
                    featureRestrictionsTarget = null
                }
            },
            onDismiss = {
                restrictingFlaggedDevice = null
                featureRestrictionsTarget = null
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun AdminUserDirectoryCard(
    profile: UserProfile,
    directoryEntry: DirectoryEntry?,
    nowMillis: Long,
    tier: StaffTier,
    paidProTier: ProTier = ProTier.FREE,
    isBusinessAccount: Boolean = false,
    isSelf: Boolean,
    isPrimaryOwner: Boolean = false,
    onLongPressControls: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val badges = buildList {
        if (profile.globallyBanned) add("BANNED" to LiveCoral)
        if (profile.currentlySuspended()) add("SUSPENDED ${profile.remainingSuspensionLabel()}" to ModAmber)
        if (profile.disableCreateRoom) add("NO ROOM CREATE" to LiveCoral)
        if (profile.disableEnterRoom) add("NO ROOM ENTER" to LiveCoral)
        if (profile.disableMic) add("NO MIC" to ModAmber)
        if (profile.disableVideo) add("NO VIDEO" to ModAmber)
        if (profile.disableMessaging) add("NO MSG" to LiveCoral)
        profile.activeFeatureRestrictionBadges(nowMillis).forEach { (label, isPerm) ->
            add(label to if (isPerm) LiveCoral else ModAmber)
        }
    }.distinctBy { it.first }
    val bizGold = usernameColor(StaffTier.USER, isBusiness = true)
    val trueOnline = directoryEntry?.isCurrentlyOnline(nowMillis) == true
    val displayedStatus = directoryEntry?.displayedStatusFor(
        viewerIsStaff = true,
        nowMillis = nowMillis
    ) ?: if (trueOnline) PresenceStatus.ONLINE else PresenceStatus.OFFLINE
    val idleLastSeen = directoryEntry?.idleLastSeenText(
        viewerIsStaff = true,
        nowMillis = nowMillis
    )
    val appearingStatus = profile.appearanceStatusEnum()

    val vox = VoxTheme.colors
    VoxChatBlockRow(
        dividerColor = if (isBusinessAccount) bizGold.copy(alpha = 0.50f) else vox.cardBorder,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .combinedClickable(
                onClick = {
                    if (!isSelf) {
                        onLongPressControls()
                    }
                },
                onLongClick = {
                    if (!isSelf) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongPressControls()
                    }
                }
            )
            .testTag("admin_user_row_${profile.userId}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        PresenceStatusDot(
                            status = displayedStatus
                        )
                        Text(
                            text = if (isSelf) "${profile.displayName} (You)" else profile.displayName,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 13.sp,
                                fontWeight = if (isBusinessAccount) FontWeight.ExtraBold else FontWeight.SemiBold
                            ),
                            color = usernameColor(tier = tier, isBusiness = isBusinessAccount),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (!tier.isStaff() && isBusinessAccount) {
                            BusinessAccountBadge(tier = tier)
                        }
                        StaffTierBadge(tier = tier)
                        if (!tier.isStaff()) {
                            val (tierPillLabel, tierPillColor) = when (paidProTier) {
                                ProTier.PRO -> "PRO" to MaterialTheme.colorScheme.primary
                                ProTier.VIP_PRO, ProTier.BUSINESS -> "VIP" to ModAmber
                                ProTier.FREE -> "FREE" to MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = tierPillColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = tierPillLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = tierPillColor,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = buildString {
                            if (tier != StaffTier.ADMIN) {
                                append("@${profile.handle} · ")
                            }
                            when {
                                displayedStatus == PresenceStatus.IDLE && !idleLastSeen.isNullOrBlank() -> {
                                    append("Idle · $idleLastSeen")
                                }
                                displayedStatus == PresenceStatus.IDLE -> append("Idle")
                                trueOnline -> {
                                    append("Online")
                                    if (appearingStatus != PresenceStatus.ONLINE) {
                                        val suffix = if (appearingStatus == PresenceStatus.IDLE && !idleLastSeen.isNullOrBlank()) {
                                            " (${appearingStatus.label} · $idleLastSeen)"
                                        } else {
                                            " (${appearingStatus.label})"
                                        }
                                        append(suffix)
                                    }
                                }
                                else -> append("Offline")
                            }
                            append(" · ${profile.formattedTimeSpent()}")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = when (displayedStatus) {
                            PresenceStatus.ONLINE -> PresenceOnlineGreen
                            PresenceStatus.IDLE -> ModAmber
                            PresenceStatus.OFFLINE -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!isSelf) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Manage ${profile.displayName}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier
                            .size(20.dp)
                            .testTag("admin_user_controls_btn_${profile.userId}")
                    )
                }
            }

            if (badges.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    badges.forEach { (label, tint) ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = tint.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = tint,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminUserStaffControlsDialog(
    profile: UserProfile,
    directoryEntry: DirectoryEntry?,
    nowMillis: Long,
    tier: StaffTier,
    isBusinessAccount: Boolean,
    isPrimaryOwner: Boolean,
    isViewerAppOwner: Boolean,
    staffPerkGrants: List<PerkGrant>,
    fileReportCount: Int,
    onDismiss: () -> Unit,
    onOpenCurrentSessions: (() -> Unit)?,
    onOpenOwnerInvisibleDms: (() -> Unit)?,
    onOpenUserFileNotes: () -> Unit,
    onEdit: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onSuspend: () -> Unit,
    onOpenFeatureRestrictions: () -> Unit,
    onAlert: () -> Unit,
    onSendToRoom: () -> Unit,
    onSendToSupport: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onToggleMessagingDisabled: () -> Unit,
    onRevokeBusiness: () -> Unit,
    onSetStaffTier: (StaffTier) -> Unit,
    onLiftSuspension: (() -> Unit)? = null
) {
    AdminUserStaffControlsSheetDialog(
        profile = profile,
        directoryEntry = directoryEntry,
        nowMillis = nowMillis,
        tier = tier,
        isBusinessAccount = isBusinessAccount,
        isPrimaryOwner = isPrimaryOwner,
        isViewerAppOwner = isViewerAppOwner,
        staffPerkGrants = staffPerkGrants,
        fileReportCount = fileReportCount,
        onDismiss = onDismiss,
        onOpenCurrentSessions = onOpenCurrentSessions,
        onOpenOwnerInvisibleDms = onOpenOwnerInvisibleDms,
        onOpenUserFileNotes = onOpenUserFileNotes,
        onEdit = onEdit,
        onOpenFeatureRestrictions = onOpenFeatureRestrictions,
        onAlert = onAlert,
        onSendToRoom = onSendToRoom,
        onSendToSupport = onSendToSupport,
        onRevokeBusiness = onRevokeBusiness,
        onSetStaffTier = onSetStaffTier,
        onLiftSuspension = onLiftSuspension
    )
}

@Composable
private fun AdminAlertHistoryCard(
    alert: UserAlert,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val severity = alert.severityEnum()
    val tint = when (severity) {
        AlertSeverity.URGENT -> LiveCoral
        AlertSeverity.WARNING -> ModAmber
        AlertSeverity.INFO -> VoiceCyan
    }
    VoxChatBlockRow(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = tint.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "${severity.label.uppercase()} · ${if (alert.acknowledged) "READ" else "UNREAD"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tint,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit alert", tint = VoiceCyan, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete alert", tint = LiveCoral, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Text(text = alert.title, style = MaterialTheme.typography.titleSmall)
            Text(text = alert.message, style = MaterialTheme.typography.bodySmall)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "To: ${alert.targetName.ifBlank { alert.targetUserId.take(10) }} · From:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = alert.senderName,
                    style = MaterialTheme.typography.labelSmall,
                    color = usernameColor(alert.senderTierEnum())
                )
                Text(
                    text = "· ${formatTimestampShort(alert.createdAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SafetyMetricCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BusinessAccountsTabHeaderCard(
    businessCount: Int,
    helpRequestCount: Int,
    isAdmin: Boolean,
    searchQuery: String,
    onSearchChange: (String) -> Unit
) {
    val bizGold = usernameColor(StaffTier.USER, isBusiness = true)
    VoxChatBlockRow(
        backgroundColor = bizGold.copy(alpha = 0.08f).compositeOver(VoxTheme.colors.cardSurface),
        dividerColor = bizGold.copy(alpha = 0.55f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("business_accounts_tab_header")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Business,
                    contentDescription = "Business Accounts",
                    tint = bizGold,
                    modifier = Modifier.size(24.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Business Accounts ($businessCount)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = bizGold
                    )
                    Text(
                        text = if (isAdmin) {
                            "Business Account holders appear in bold gold for Staff & Admins. Active Group DM help requests: $helpRequestCount."
                        } else {
                            "Support Staff can view Business Accounts, but cannot send notice alerts or remove, ban, or edit them without App Admin approval."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search Business Accounts by name or @handle…") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("business_tab_search_input")
            )
        }
    }
}

@Composable
private fun BusinessAccountDirectoryCard(
    entry: DirectoryEntry,
    fullProfile: UserProfile?,
    nowMillis: Long,
    isAdmin: Boolean,
    onAdminEdit: () -> Unit,
    onAdminSuspend: () -> Unit,
    onAdminRevokeBusiness: () -> Unit,
    onAdminToggleMessaging: () -> Unit,
    onSendAlert: () -> Unit,
    onSupportRequestAdminApproval: (BusinessApprovalAction) -> Unit
) {
    val bizGold = usernameColor(StaffTier.USER, isBusiness = true)
    val trueOnline = entry.isCurrentlyOnline(nowMillis)
    val msgDisabled = fullProfile?.disableMessaging ?: entry.disableMessaging

    VoxChatBlockRow(
        dividerColor = bizGold.copy(alpha = 0.50f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("business_account_card_${entry.userId}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PresenceStatusDot(
                    status = if (trueOnline) PresenceStatus.ONLINE else PresenceStatus.OFFLINE
                )
                Text(
                    text = entry.displayName.ifBlank { entry.userId.take(12) },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = bizGold
                )
                BusinessAccountBadge()
            }
            Text(
                text = buildString {
                    if (entry.handle.isNotBlank()) append("@${entry.handle} · ")
                    append("Business Account (\$99.99/mo · up to 50 sub-accounts) · ")
                    append(if (trueOnline) "Online" else "Offline")
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (trueOnline) PresenceOnlineGreen else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (fullProfile?.globallyBanned == true || fullProfile?.currentlySuspended() == true || msgDisabled) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (fullProfile?.globallyBanned == true) {
                        Surface(shape = RoundedCornerShape(6.dp), color = LiveCoral.copy(alpha = 0.16f)) {
                            Text("BANNED", style = MaterialTheme.typography.labelSmall, color = LiveCoral, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
                        }
                    }
                    if (fullProfile?.currentlySuspended() == true) {
                        Surface(shape = RoundedCornerShape(6.dp), color = ModAmber.copy(alpha = 0.16f)) {
                            Text("SUSPENDED", style = MaterialTheme.typography.labelSmall, color = ModAmber, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
                        }
                    }
                    if (msgDisabled) {
                        Surface(shape = RoundedCornerShape(6.dp), color = LiveCoral.copy(alpha = 0.16f)) {
                            Text("NO MSG", style = MaterialTheme.typography.labelSmall, color = LiveCoral, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
                        }
                    }
                }
            }

            if (isAdmin) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    OutlinedButton(
                        onClick = onAdminEdit,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(28.dp)
                            .testTag("biz_admin_edit_${entry.userId}")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Edit", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = onAdminRevokeBusiness,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(28.dp)
                            .testTag("biz_admin_remove_${entry.userId}")
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = LiveCoral, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Remove", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = LiveCoral)
                    }
                    OutlinedButton(
                        onClick = onAdminSuspend,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(28.dp)
                            .testTag("biz_admin_suspend_${entry.userId}")
                    ) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Suspend", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = onAdminToggleMessaging,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(28.dp)
                            .testTag("biz_admin_toggle_msg_${entry.userId}")
                    ) {
                        Icon(
                            Icons.Rounded.Block,
                            contentDescription = null,
                            tint = if (msgDisabled) SafetyEmerald else LiveCoral,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            if (msgDisabled) "Enable Msg" else "No Msg",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (msgDisabled) SafetyEmerald else LiveCoral
                        )
                    }
                    OutlinedButton(
                        onClick = onSendAlert,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Alert", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                Text(
                    text = "Protected Business Account · Edit, Remove, Suspend, or Ban requires App Admin approval.",
                    style = MaterialTheme.typography.labelSmall,
                    color = bizGold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = { onSupportRequestAdminApproval(BusinessApprovalAction.EDIT) },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ModAmber,
                            contentColor = Color.Black
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(30.dp)
                            .testTag("biz_support_request_admin_${entry.userId}")
                    ) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Request Admin Approval", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun StaffMessagingControlsCard(
    directoryEntries: List<DirectoryEntry>,
    allUsers: List<UserProfile>,
    currentUserId: String,
    isAdmin: Boolean = true,
    nowMillis: Long = System.currentTimeMillis(),
    onOpenFeatureRestrictions: (targetUserId: String, targetName: String) -> Unit,
    onRequestBusinessAdminApproval: (DirectoryEntry) -> Unit = {}
) {
    var expanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val profileByUid = remember(allUsers) { allUsers.associateBy { it.userId } }
    val candidates = remember(directoryEntries, allUsers, currentUserId, searchQuery, nowMillis) {
        val base = directoryEntries
            .filter { it.userId != currentUserId && it.tierEnum() != StaffTier.ADMIN }
            .sortedWith(
                compareByDescending<DirectoryEntry> { entry ->
                    val prof = profileByUid[entry.userId]
                    val badgeCount = prof?.activeFeatureRestrictionBadges(nowMillis)?.size ?: 0
                    badgeCount > 0 || entry.disableMessaging
                }.thenBy { it.displayName.lowercase() }
            )
        val q = searchQuery.trim()
        if (q.isEmpty()) base
        else base.filter {
            it.displayName.contains(q, ignoreCase = true) ||
                it.handle.contains(q, ignoreCase = true)
        }
    }

    VoxChatBlockRow(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("staff_messaging_controls_card")
    ) {
        Column(
            modifier = Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .testTag("staff_messaging_controls_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isAdmin) Icons.Rounded.Tune else Icons.Rounded.Schedule,
                    contentDescription = "Feature restriction controls",
                    tint = if (isAdmin) LiveCoral else ModAmber,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isAdmin) {
                            "Feature Restrictions & Timers (${candidates.size})"
                        } else {
                            "Timed Feature Suspensions (${candidates.size})"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (expanded) {
                            "Scroll & tap any member to restrict or time-limit features."
                        } else {
                            "Tap to search & restrict DMs, Rooms, PTT, Posting, or Login"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse restrictions" else "Expand restrictions",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it.take(40) },
                        placeholder = { Text("Search user by name or @handle…", fontSize = 12.5.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(11.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("staff_messaging_search_input")
                    )

                    if (candidates.isEmpty()) {
                        Text(
                            text = "No matching members found.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val bizGold = usernameColor(StaffTier.USER, isBusiness = true)
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 120.dp, max = 300.dp)
                                .testTag("staff_messaging_users_scrollable_list"),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            items(candidates, key = { "staff_restrict_user_${it.userId}" }) { entry ->
                                val prof = profileByUid[entry.userId]
                                val activeBadges = prof?.activeFeatureRestrictionBadges(nowMillis).orEmpty()
                                val isDisabled = prof?.disableMessaging ?: entry.disableMessaging
                                val isBiz = entry.isBusinessAccount()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = entry.displayName,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (isBiz) FontWeight.ExtraBold else FontWeight.SemiBold
                                                ),
                                                color = if (isBiz) bizGold else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (isBiz) {
                                                BusinessAccountBadge()
                                            }
                                        }
                                        val statusSummary = when {
                                            activeBadges.isNotEmpty() -> activeBadges.take(3).joinToString(" · ") { it.first }
                                            isDisabled -> "Messaging DISABLED"
                                            else -> "All features active"
                                        }
                                        Text(
                                            text = "@${entry.handle} · $statusSummary",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = if (activeBadges.isNotEmpty() || isDisabled) ModAmber else SafetyEmerald,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (isBiz && !isAdmin) {
                                        OutlinedButton(
                                            onClick = { onRequestBusinessAdminApproval(entry) },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                            modifier = Modifier
                                                .height(28.dp)
                                                .testTag("staff_biz_admin_only_${entry.userId}")
                                        ) {
                                            Text(
                                                text = "Req. Admin",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = bizGold
                                            )
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = {
                                                onOpenFeatureRestrictions(entry.userId, entry.displayName)
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 0.dp),
                                            modifier = Modifier
                                                .height(28.dp)
                                                .testTag("staff_feature_restrict_${entry.userId}")
                                        ) {
                                            Text(
                                                text = if (isAdmin) "Restrict" else "Timer",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isAdmin) LiveCoral else ModAmber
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
private fun SafetyReportCard(
    report: SafetyReport,
    isHostOrAdmin: Boolean,
    isAdminViewer: Boolean = false,
    isResolving: Boolean = false,
    targetIsBusinessAccount: Boolean = false,
    canToggleMessaging: Boolean = false,
    targetMessagingDisabled: Boolean = false,
    isBusinessDmReport: Boolean = false,
    isGroupDmReport: Boolean = false,
    canEnterReportedGroupDm: Boolean = false,
    canManageFeatureRestrictions: Boolean = false,
    canRemoveFromBusiness: Boolean = false,
    canRequestBusinessAdminApproval: Boolean = false,
    canBanDevice: Boolean = false,
    onToggleMessaging: () -> Unit = {},
    onEnterReportedGroupVisible: () -> Unit = {},
    onEnterReportedGroupInvisible: () -> Unit = {},
    onOpenFeatureRestrictions: () -> Unit = {},
    onRemoveFromBusiness: () -> Unit = {},
    onRequestBusinessAdminApproval: () -> Unit = {},
    onBanDevice: () -> Unit = {},
    onResolve: () -> Unit,
    onDismiss: () -> Unit
) {
    val status = report.statusEnum()
    val statusColor = when (status) {
        ReportStatus.OPEN -> ModAmber
        ReportStatus.RESOLVED -> SafetyEmerald
        ReportStatus.DISMISSED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val hasModTools = canEnterReportedGroupDm ||
        canManageFeatureRestrictions ||
        canToggleMessaging ||
        canBanDevice ||
        canRemoveFromBusiness ||
        canRequestBusinessAdminApproval
    var toolsExpanded by remember(report.id) { mutableStateOf(false) }

    val vox = VoxTheme.colors
    VoxChatBlockRow(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = statusColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = status.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    if (isBusinessDmReport || isGroupDmReport) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = vox.streakBadge.container,
                            border = BorderStroke(1.dp, vox.streakBadge.border)
                        ) {
                            Text(
                                text = if (isBusinessDmReport) "Biz DM" else "Group DM",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = ModAmber,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                            )
                        }
                    }
                }
                Text(
                    text = formatTimestampShort(report.createdAt),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val bizGold = usernameColor(StaffTier.USER, isBusiness = true)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "${report.categoryEnum().label} · ${report.targetName}",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (targetIsBusinessAccount) FontWeight.ExtraBold else FontWeight.Bold
                    ),
                    color = if (targetIsBusinessAccount) bizGold else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (targetIsBusinessAccount) {
                    BusinessAccountBadge()
                }
            }
            Text(
                text = if (isHostOrAdmin) {
                    "${report.roomTitle} · By ${report.reporterName}"
                } else {
                    "${report.roomTitle} · Submitted by you"
                },
                style = MaterialTheme.typography.labelSmall,
                color = VoiceCyan,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = report.details,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = if (toolsExpanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis
            )

            if (report.resolutionNote.isNotBlank()) {
                Text(
                    text = "Outcome: ${report.resolutionNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SafetyEmerald,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            AnimatedVisibility(
                visible = toolsExpanded && hasModTools,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (canEnterReportedGroupDm) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = onEnterReportedGroupVisible,
                                shape = RoundedCornerShape(9.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SafetyEmerald,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(32.dp)
                                    .testTag("report_enter_group_visible_${report.id}")
                            ) {
                                Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Visible", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                            }
                            Button(
                                onClick = onEnterReportedGroupInvisible,
                                shape = RoundedCornerShape(9.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(32.dp)
                                    .testTag("report_enter_group_invisible_${report.id}")
                            ) {
                                Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Invisible", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                            }
                        }
                    }

                    if (canManageFeatureRestrictions || canToggleMessaging) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (canManageFeatureRestrictions) {
                                OutlinedButton(
                                    onClick = onOpenFeatureRestrictions,
                                    shape = RoundedCornerShape(9.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(32.dp)
                                        .testTag("report_feature_restrictions_${report.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isAdminViewer) Icons.Rounded.Tune else Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = if (isAdminViewer) LiveCoral else ModAmber,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Restrict",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isAdminViewer) LiveCoral else ModAmber,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (canToggleMessaging) {
                                OutlinedButton(
                                    onClick = onToggleMessaging,
                                    shape = RoundedCornerShape(9.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(32.dp)
                                        .testTag("report_toggle_messaging_${report.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Block,
                                        contentDescription = null,
                                        tint = if (targetMessagingDisabled) SafetyEmerald else LiveCoral,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (targetMessagingDisabled) "Enable DM" else "Mute DM",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (targetMessagingDisabled) SafetyEmerald else LiveCoral,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    if (canBanDevice || canRemoveFromBusiness || canRequestBusinessAdminApproval) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (canRequestBusinessAdminApproval) {
                                Button(
                                    onClick = onRequestBusinessAdminApproval,
                                    shape = RoundedCornerShape(9.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ModAmber, contentColor = Color.Black),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(32.dp)
                                        .testTag("report_request_biz_admin_${report.id}")
                                ) {
                                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Admin Approval", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                                }
                            }
                            if (canRemoveFromBusiness) {
                                Button(
                                    onClick = onRemoveFromBusiness,
                                    shape = RoundedCornerShape(9.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ModAmber, contentColor = Color.Black),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(32.dp)
                                        .testTag("report_remove_from_business_${report.id}")
                                ) {
                                    Icon(Icons.Rounded.PersonRemove, contentDescription = null, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Remove Biz", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                                }
                            }
                            if (canBanDevice) {
                                Button(
                                    onClick = onBanDevice,
                                    shape = RoundedCornerShape(9.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = LiveCoral, contentColor = Color.White),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(32.dp)
                                        .testTag("report_ban_device_${report.id}")
                                ) {
                                    Icon(Icons.Rounded.PhonelinkErase, contentDescription = null, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Ban Device", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            if (status == ReportStatus.OPEN || hasModTools) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasModTools) {
                        OutlinedButton(
                            onClick = { toolsExpanded = !toolsExpanded },
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("report_toggle_tools_${report.id}")
                        ) {
                            Icon(
                                imageVector = if (toolsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (toolsExpanded) "Hide tools" else "Show moderation tools",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Tools",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                    if (status == ReportStatus.OPEN) {
                        OutlinedButton(
                            onClick = onDismiss,
                            enabled = !isResolving,
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .testTag("dismiss_report_${report.id}")
                        ) {
                            Text("Dismiss", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold))
                        }
                        Button(
                            onClick = onResolve,
                            enabled = !isResolving,
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = vox.onlineBadge.content,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .testTag("resolve_report_${report.id}")
                        ) {
                            if (isResolving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(13.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Resolving…", style = MaterialTheme.typography.labelSmall)
                            } else {
                                Text(
                                    text = if (isHostOrAdmin) "Resolve" else "Mark Resolved",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
