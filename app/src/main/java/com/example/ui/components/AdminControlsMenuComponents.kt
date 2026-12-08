package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.DirectoryEntry
import com.example.data.PerkGrant
import com.example.data.PresenceStatus
import com.example.data.StaffTier
import com.example.data.UserProfile
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.PresenceOnlineGreen
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.contrastingForeground

/**
 * Category tab definition for segmented Admin & Staff user control menus.
 */
data class AdminControlCategoryTab(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val badgeCount: Int = 0,
    val testTag: String
)

/**
 * Structured, self-documenting action item rendered inside an Admin/Staff user control menu.
 */
data class AdminControlActionItem(
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val testTag: String,
    val badgeText: String? = null,
    val enabled: Boolean = true,
    val isDestructive: Boolean = false,
    val onClick: () -> Unit
)

/**
 * Clean, single-row segmented category bar so Admins and Support Staff can switch
 * between logical action groups (Room, Inspect, Enforce, Account, Roles) in one tap.
 */
@Composable
fun AdminControlCategoryBar(
    tabs: List<AdminControlCategoryTab>,
    selectedTabId: String,
    accentColor: Color,
    onSelectTab: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            val onSelectedAccent = accentColor.contrastingForeground()
            tabs.forEach { tab ->
                val selected = tab.id == selectedTabId
                val bgColor by animateColorAsState(
                    targetValue = if (selected) accentColor else Color.Transparent,
                    label = "admin_tab_bg_${tab.id}"
                )
                val contentColor by animateColorAsState(
                    targetValue = when {
                        selected -> onSelectedAccent
                        tab.badgeCount > 0 -> LiveCoral
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    label = "admin_tab_fg_${tab.id}"
                )
                Surface(
                    onClick = { onSelectTab(tab.id) },
                    shape = RoundedCornerShape(8.dp),
                    color = bgColor,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp)
                        .testTag(tab.testTag)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 3.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = contentColor,
                                modifier = Modifier.size(13.dp)
                            )
                            if (tab.badgeCount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) onSelectedAccent.copy(alpha = 0.22f) else LiveCoral
                                ) {
                                    Text(
                                        text = if (tab.badgeCount > 99) "99+" else "${tab.badgeCount}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = if (selected) onSelectedAccent else Color.White,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full-width, easy-to-read professional action row with a tinted icon badge,
 * clear title + 1-line description, optional status badge, and trailing chevron.
 */
@Composable
fun AdminControlActionRow(
    item: AdminControlActionItem,
    modifier: Modifier = Modifier
) {
    val containerColor = when {
        !item.enabled -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.5f)
        item.isDestructive -> LiveCoral.copy(alpha = 0.07f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor = when {
        !item.enabled -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        item.isDestructive -> LiveCoral.copy(alpha = 0.32f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    }

    Surface(
        shape = RoundedCornerShape(11.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(11.dp))
            .clickable(enabled = item.enabled, onClick = item.onClick)
            .testTag(item.testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = item.tint.copy(alpha = if (item.enabled) 0.14f else 0.08f),
                modifier = Modifier.size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = if (item.enabled) item.tint else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = when {
                        !item.enabled -> MaterialTheme.colorScheme.onSurfaceVariant
                        item.isDestructive -> LiveCoral
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.subtitle.isNotBlank()) {
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!item.badgeText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = item.tint.copy(alpha = 0.16f),
                    border = BorderStroke(0.8.dp, item.tint.copy(alpha = 0.38f))
                ) {
                    Text(
                        text = item.badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = item.tint,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * Compact status pill bar highlighting active moderation/account states at a glance.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminUserStatusPillsRow(
    pills: List<Pair<String, Color>>,
    modifier: Modifier = Modifier
) {
    if (pills.isEmpty()) return
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        pills.forEach { (label, color) ->
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = color.copy(alpha = 0.13f),
                border = BorderStroke(0.8.dp, color.copy(alpha = 0.40f))
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = color,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

/**
 * Redesigned, executive Admin Controls dialog opened when an Admin long-presses
 * (or taps controls on) a user in the Admin Console -> Users directory.
 *
 * Organized into 4 instant-switch categories (Inspect, Enforce, Account, Roles)
 * with clean, full-width descriptive rows and zero clipped labels.
 */
@Composable
fun AdminUserStaffControlsSheetDialog(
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
    onOpenFeatureRestrictions: () -> Unit,
    onAlert: () -> Unit,
    onSendToRoom: () -> Unit,
    onSendToSupport: () -> Unit,
    onRevokeBusiness: () -> Unit,
    onSetStaffTier: (StaffTier) -> Unit,
    onLiftSuspension: (() -> Unit)? = null
) {
    val trueOnline = directoryEntry?.isCurrentlyOnline(nowMillis) == true
    val displayedStatus = directoryEntry?.displayedStatusFor(
        viewerIsStaff = true,
        nowMillis = nowMillis
    ) ?: if (trueOnline) PresenceStatus.ONLINE else PresenceStatus.OFFLINE
    val idleLastSeen = directoryEntry?.idleLastSeenText(
        viewerIsStaff = true,
        nowMillis = nowMillis
    )
    val staffQuickActions = LocalStaffUserQuickActions.current
    val quickSnapshot = remember(profile, tier, staffQuickActions) {
        staffQuickActions?.resolveSnapshot(
            targetUserId = profile.userId,
            fallbackName = profile.displayName,
            fallbackTier = tier,
            liveProfileOverride = profile
        )
    }

    val isCurrentlySuspended = profile.currentlySuspended(nowMillis)
    val isGloballyBanned = profile.globallyBanned

    val statusPills = remember(
        isPrimaryOwner,
        isBusinessAccount,
        isGloballyBanned,
        isCurrentlySuspended,
        profile.disableMessaging,
        quickSnapshot?.isBlockedByViewer,
        fileReportCount
    ) {
        buildList {
            if (isPrimaryOwner) add("APP OWNER" to LiveCoral)
            if (isBusinessAccount) add("BUSINESS" to ModAmber)
            if (isGloballyBanned) add("BANNED" to LiveCoral)
            if (isCurrentlySuspended) add("SUSPENDED ${profile.remainingSuspensionLabel(nowMillis)}" to ModAmber)
            if (profile.disableMessaging) add("NO MSG" to LiveCoral)
            if (quickSnapshot?.isBlockedByViewer == true) add("BLOCKED" to LiveCoral)
            if (fileReportCount > 0) add("$fileReportCount ${if (fileReportCount == 1) "REPORT" else "REPORTS"}" to ModAmber)
        }
    }

    val adminAccent = usernameColor(StaffTier.ADMIN)

    val inspectActions = buildList {
        if (onOpenCurrentSessions != null) {
            add(
                AdminControlActionItem(
                    label = "Current Sessions",
                    subtitle = "Inspect live rooms, calls & audio monitor",
                    icon = Icons.Rounded.GraphicEq,
                    tint = SafetyEmerald,
                    testTag = "admin_menu_current_sessions",
                    onClick = onOpenCurrentSessions
                )
            )
        }
        if (onOpenOwnerInvisibleDms != null) {
            add(
                AdminControlActionItem(
                    label = "View DMs (Invisible)",
                    subtitle = "Quietly review private DM conversations",
                    icon = Icons.Rounded.VisibilityOff,
                    tint = VoiceCyan,
                    testTag = "admin_menu_owner_view_dms",
                    onClick = onOpenOwnerInvisibleDms
                )
            )
        }
        if (staffQuickActions != null && quickSnapshot != null) {
            add(
                AdminControlActionItem(
                    label = "Activity Peek",
                    subtitle = "24h usage, quota limits & active cooldowns",
                    icon = Icons.Rounded.Visibility,
                    tint = VoiceCyan,
                    testTag = "admin_menu_activity_peek",
                    onClick = {
                        onDismiss()
                        staffQuickActions.openActivityLimitPeek(quickSnapshot)
                    }
                )
            )
        }
        if (staffQuickActions != null && quickSnapshot != null && staffQuickActions.isAdmin) {
            add(
                AdminControlActionItem(
                    label = "History Lookup",
                    subtitle = "Full bans, mutes, safety reports & perk log",
                    icon = Icons.Rounded.History,
                    tint = adminAccent,
                    testTag = "admin_menu_history_lookup",
                    onClick = {
                        onDismiss()
                        staffQuickActions.openAdminHistoryLookup(quickSnapshot)
                    }
                )
            )
        }
        add(
            AdminControlActionItem(
                label = "User File & Notes",
                subtitle = "Internal staff notes & investigation dossier",
                icon = Icons.Rounded.Folder,
                tint = if (fileReportCount > 0) ModAmber else MaterialTheme.colorScheme.primary,
                badgeText = if (fileReportCount > 0) "$fileReportCount" else null,
                testTag = "admin_menu_notes",
                onClick = onOpenUserFileNotes
            )
        )
    }

    val enforceActions = buildList {
        if (!isPrimaryOwner) {
            add(
                AdminControlActionItem(
                    label = "Features & Timers",
                    subtitle = "Restrict mic, chat, video, rooms or set timers",
                    icon = Icons.Rounded.Tune,
                    tint = ModAmber,
                    testTag = "admin_menu_features_timers",
                    onClick = onOpenFeatureRestrictions
                )
            )
            if ((isCurrentlySuspended || isGloballyBanned) && onLiftSuspension != null) {
                add(
                    AdminControlActionItem(
                        label = "Unban / Lift Suspension",
                        subtitle = "Immediately restore full account access",
                        icon = Icons.Rounded.LockOpen,
                        tint = SafetyEmerald,
                        testTag = "admin_menu_lift_suspension",
                        onClick = {
                            onDismiss()
                            onLiftSuspension()
                        }
                    )
                )
            }
        }
        add(
            AdminControlActionItem(
                label = "Send Official Alert",
                subtitle = "Deliver a direct in-app notice or warning",
                icon = Icons.Rounded.NotificationsActive,
                tint = ModAmber,
                testTag = "admin_menu_alert_user",
                onClick = onAlert
            )
        )
        if (staffQuickActions != null && quickSnapshot != null && profile.userId != staffQuickActions.currentUserIdProvider()) {
            val isBlocked = quickSnapshot.isBlockedByViewer
            add(
                AdminControlActionItem(
                    label = if (isBlocked) "Unblock User" else "Block User",
                    subtitle = if (isBlocked) {
                        "Restore messaging & visibility for this user"
                    } else {
                        "Instantly block user & stop incoming messages"
                    },
                    icon = Icons.Rounded.Block,
                    tint = if (isBlocked) SafetyEmerald else LiveCoral,
                    isDestructive = !isBlocked,
                    testTag = "admin_menu_block_user",
                    onClick = {
                        onDismiss()
                        staffQuickActions.toggleBlockUser(quickSnapshot)
                    }
                )
            )
        }
        if (!isPrimaryOwner && staffQuickActions != null && quickSnapshot != null) {
            add(
                AdminControlActionItem(
                    label = "Reset Live Session",
                    subtitle = "Force-disconnect stuck audio, video or PTT",
                    icon = Icons.Rounded.PowerSettingsNew,
                    tint = LiveCoral,
                    isDestructive = true,
                    testTag = "admin_menu_reset_session",
                    onClick = {
                        onDismiss()
                        staffQuickActions.openForceDisconnectSession(quickSnapshot)
                    }
                )
            )
        }
    }

    val accountActions = listOf(
        AdminControlActionItem(
            label = "Rename / Edit Account",
            subtitle = "Update name, handle, bio, points & Pro tier",
            icon = Icons.Rounded.Edit,
            tint = MaterialTheme.colorScheme.primary,
            testTag = "admin_menu_rename_edit",
            onClick = onEdit
        ),
        AdminControlActionItem(
            label = "Send to Room",
            subtitle = "Move this member directly into a live room",
            icon = Icons.Rounded.SwapHoriz,
            tint = VoiceCyan,
            testTag = "admin_menu_send_to_room",
            onClick = onSendToRoom
        ),
        AdminControlActionItem(
            label = "Send to Support Chat",
            subtitle = "Route member to a private Support thread",
            icon = Icons.Rounded.SupportAgent,
            tint = SafetyEmerald,
            testTag = "admin_menu_send_to_support",
            onClick = onSendToSupport
        )
    )

    val roleActions = buildList {
        add(
            AdminControlActionItem(
                label = if (tier == StaffTier.ADMIN) "Remove App Admin" else "Promote to App Admin",
                subtitle = if (tier == StaffTier.ADMIN) {
                    "Revoke full Admin Console permissions"
                } else {
                    "Grant full App Administrator controls"
                },
                icon = Icons.Rounded.AdminPanelSettings,
                tint = adminAccent,
                isDestructive = tier == StaffTier.ADMIN,
                testTag = "admin_menu_toggle_admin",
                onClick = {
                    onSetStaffTier(if (tier == StaffTier.ADMIN) StaffTier.USER else StaffTier.ADMIN)
                }
            )
        )
        add(
            AdminControlActionItem(
                label = if (tier == StaffTier.SUPPORT) "Remove Support Staff" else "Promote to Support Staff",
                subtitle = if (tier == StaffTier.SUPPORT) {
                    "Return account to standard member tier"
                } else {
                    "Grant Support Staff moderation tools"
                },
                icon = Icons.Rounded.SupportAgent,
                tint = usernameColor(StaffTier.SUPPORT),
                isDestructive = tier == StaffTier.SUPPORT,
                testTag = "admin_menu_toggle_support",
                onClick = {
                    onSetStaffTier(if (tier == StaffTier.SUPPORT) StaffTier.USER else StaffTier.SUPPORT)
                }
            )
        )
        if (isBusinessAccount) {
            add(
                AdminControlActionItem(
                    label = "Revoke Business Account",
                    subtitle = "Disable business tools & revert to standard user",
                    icon = Icons.Rounded.Business,
                    tint = LiveCoral,
                    isDestructive = true,
                    testTag = "admin_menu_remove_business",
                    onClick = onRevokeBusiness
                )
            )
        }
    }

    val categories = remember(fileReportCount, isCurrentlySuspended, isGloballyBanned) {
        listOf(
            AdminControlCategoryTab(
                id = "inspect",
                label = "Inspect",
                icon = Icons.Rounded.Visibility,
                badgeCount = fileReportCount,
                testTag = "admin_menu_tab_inspect"
            ),
            AdminControlCategoryTab(
                id = "enforce",
                label = "Enforce",
                icon = Icons.Rounded.Gavel,
                badgeCount = if (isCurrentlySuspended || isGloballyBanned) 1 else 0,
                testTag = "admin_menu_tab_enforce"
            ),
            AdminControlCategoryTab(
                id = "account",
                label = "Account",
                icon = Icons.Rounded.ManageAccounts,
                testTag = "admin_menu_tab_account"
            ),
            AdminControlCategoryTab(
                id = "roles",
                label = "Roles",
                icon = Icons.Rounded.AdminPanelSettings,
                testTag = "admin_menu_tab_roles"
            )
        )
    }

    var selectedTab by remember(profile.userId) { mutableStateOf("inspect") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        EnableVolumeDownPttInDialog()
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 14.dp,
            border = BorderStroke(1.dp, adminAccent.copy(alpha = 0.28f)),
            modifier = Modifier
                .fillMaxWidth(0.89f)
                .widthIn(max = 372.dp)
                .padding(vertical = 8.dp)
                .testTag("admin_user_staff_controls_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Executive User Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SpeakingAvatarCircle(
                        displayName = profile.displayName.ifBlank { "User" },
                        colorHex = profile.avatarColorHex,
                        speakingLevel = 0f,
                        micActive = false,
                        size = 34.dp,
                        photoBase64 = profile.photoBase64,
                        userId = profile.userId
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            PresenceStatusDot(status = displayedStatus)
                            Text(
                                text = profile.displayName.ifBlank { "User" },
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = usernameColor(tier = tier, isBusiness = isBusinessAccount),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            StaffTierBadge(tier = tier)
                        }
                        Text(
                            text = buildString {
                                if (tier != StaffTier.ADMIN && profile.handle.isNotBlank()) {
                                    append("@${profile.handle} · ")
                                }
                                when {
                                    displayedStatus == PresenceStatus.IDLE && !idleLastSeen.isNullOrBlank() ->
                                        append("Idle · $idleLastSeen")
                                    displayedStatus == PresenceStatus.IDLE -> append("Idle")
                                    trueOnline -> append("Online")
                                    else -> append("Offline")
                                }
                                append(" · ${profile.formattedTimeSpent()}")
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = when (displayedStatus) {
                                PresenceStatus.ONLINE -> PresenceOnlineGreen
                                PresenceStatus.IDLE -> ModAmber
                                PresenceStatus.OFFLINE -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("admin_user_staff_controls_close_icon")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close admin controls",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                if (statusPills.isNotEmpty()) {
                    AdminUserStatusPillsRow(pills = statusPills)
                }

                // Segmented Category Navigation
                AdminControlCategoryBar(
                    tabs = categories,
                    selectedTabId = selectedTab,
                    accentColor = adminAccent,
                    onSelectTab = { selectedTab = it }
                )

                // Active Category Action List
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp, max = 310.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val activeActions = when (selectedTab) {
                        "inspect" -> inspectActions
                        "enforce" -> enforceActions
                        "account" -> accountActions
                        "roles" -> roleActions
                        else -> inspectActions
                    }
                    activeActions.forEach { action ->
                        AdminControlActionRow(item = action)
                    }
                    if (selectedTab == "roles" && tier == StaffTier.SUPPORT) {
                        Spacer(modifier = Modifier.height(2.dp))
                        SupportStaffPerkAuditSection(
                            staffUserId = profile.userId,
                            staffDisplayName = profile.displayName.ifBlank { "Support Member" },
                            perkGrants = staffPerkGrants,
                            isAdmin = true,
                            onRemoveSupportStaff = { onSetStaffTier(StaffTier.USER) }
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Admin Controls",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = onDismiss,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier
                            .heightIn(min = 32.dp)
                            .testTag("admin_user_staff_controls_close")
                    ) {
                        Text("Done", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}
