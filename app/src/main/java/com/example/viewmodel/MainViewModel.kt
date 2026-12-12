package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminNotification
import com.example.data.AdminPreviewMode
import com.example.data.AdminUserHistoryBundle
import com.example.data.AdminUserPerkEdits
import com.example.data.AlertSeverity
import com.example.data.AppBroadcast
import com.example.data.AppConfig
import com.example.data.AppPerkType
import com.example.data.BannedDevice
import com.example.data.ChatRoom
import com.example.data.CompanyCode
import com.example.data.CompanySubAccount
import com.example.data.CompanySubAccountFileNote
import com.example.data.CreatorSubscription
import com.example.data.DirectMessage
import com.example.data.DirectThread
import com.example.data.DirectoryEntry
import com.example.data.DmAccessPass
import com.example.data.DmPolicy
import com.example.data.EmployeeRequest
import com.example.data.EmployeeRequestCategory
import com.example.data.EmployeeRequestStatus
import com.example.data.Friendship
import com.example.data.GiftReturnMode
import com.example.data.GlobalChatNotice
import com.example.data.utcDayKey
import com.example.data.GlobalNoticeCategory
import com.example.data.GlobalNoticeTarget
import com.example.data.PerkGrant
import com.example.data.PointTransaction
import com.example.data.PostComment
import com.example.data.PresenceStatus
import com.example.data.ProTier
import com.example.data.ProfilePost
import com.example.data.ProfileViewRecord
import com.example.data.PttChirpStyle
import com.example.data.PttThemeStyle
import com.example.data.Reel
import com.example.data.ReelChunk
import com.example.data.ReelComment
import com.example.data.ReferralRecord
import com.example.data.RefundReport
import com.example.data.RefundType
import com.example.data.ReportCategory
import com.example.data.ReportStatus
import com.example.data.RestrictableFeature
import com.example.data.RoomCategory
import com.example.data.RoomCoverKey
import com.example.data.RoomTransfer
import com.example.data.RoomVisibility
import com.example.data.SafetyReport
import com.example.data.SpotlightFrameColor
import com.example.data.formatUsdCents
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
import com.example.data.UsageLimitHit
import com.example.data.UsageLimitType
import com.example.data.UserActivityLimitPeek
import com.example.data.UserAlert
import com.example.data.UserCurrentSessionsSnapshot
import com.example.data.UserFileNote
import com.example.data.UserFollow
import com.example.data.UserModerationFile
import com.example.data.UserProfile
import com.example.data.UserSex
import com.example.data.VoxStageRepository
import com.example.data.WorkOrder
import com.example.data.WorkOrderPriority
import com.example.data.WorkOrderStatus
import com.example.data.WorkOrderType
import com.example.data.unwrapFirestoreError
import com.example.media.LivePttSessionManager
import com.example.media.PreparedReelVideo
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PaidDmPromptTarget(
    val userId: String,
    val displayName: String,
    val colorHex: String,
    val tier: StaffTier,
    val onThreadReady: (String) -> Unit
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: VoxStageRepository,
    val currentUserId: String,
    initialDisplayName: String,
    val initialEmail: String,
    val initialEmailVerified: Boolean
) : ViewModel() {

    private val isBootstrappedAdmin: Boolean =
        runCatching {
            repository.isBootstrappedAdmin(initialEmail, initialEmailVerified)
        }.getOrDefault(false)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<RoomCategory?>(null)
    val selectedCategory: StateFlow<RoomCategory?> = _selectedCategory.asStateFlow()

    private val _showOnlyMyRooms = MutableStateFlow(false)
    val showOnlyMyRooms: StateFlow<Boolean> = _showOnlyMyRooms.asStateFlow()

    private val _isCreatingRoom = MutableStateFlow(false)
    val isCreatingRoom: StateFlow<Boolean> = _isCreatingRoom.asStateFlow()

    private val _isPublishingPost = MutableStateFlow(false)
    val isPublishingPost: StateFlow<Boolean> = _isPublishingPost.asStateFlow()

    private val _isUpdatingPhoto = MutableStateFlow(false)
    val isUpdatingPhoto: StateFlow<Boolean> = _isUpdatingPhoto.asStateFlow()

    private val _isProcessingWallet = MutableStateFlow(false)
    val isProcessingWallet: StateFlow<Boolean> = _isProcessingWallet.asStateFlow()

    private val _pendingPaidDmTarget = MutableStateFlow<PaidDmPromptTarget?>(null)
    val pendingPaidDmTarget: StateFlow<PaidDmPromptTarget?> = _pendingPaidDmTarget.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 12)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _adminPreviewMode = MutableStateFlow(AdminPreviewMode.ADMIN)
    val adminPreviewMode: StateFlow<AdminPreviewMode> = _adminPreviewMode.asStateFlow()

    val realStaffCapabilities: StateFlow<StaffCapabilities> =
        repository.observeMyStaffCapabilities(currentUserId, initialEmail, initialEmailVerified)
            .catch { error ->
                Log.w(TAG, "Error observing staff capabilities", unwrapFirestoreError(error))
                emit(
                    if (isBootstrappedAdmin) {
                        StaffCapabilities(StaffTier.ADMIN, true)
                    } else {
                        StaffCapabilities(StaffTier.USER, false)
                    }
                )
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = if (isBootstrappedAdmin) {
                    StaffCapabilities(StaffTier.ADMIN, true)
                } else {
                    StaffCapabilities(StaffTier.USER, false)
                }
            )

    val staffCapabilities: StateFlow<StaffCapabilities> =
        combine(realStaffCapabilities, _adminPreviewMode) { real, mode ->
            if (!real.isAdmin || mode == AdminPreviewMode.ADMIN) {
                real
            } else if (mode == AdminPreviewMode.SUPPORT) {
                StaffCapabilities(StaffTier.SUPPORT, canEnterInvisible = true)
            } else {
                StaffCapabilities(StaffTier.USER, canEnterInvisible = false)
            }
        }
            .catch { error ->
                Log.w(TAG, "Error combining staff capabilities", unwrapFirestoreError(error))
                emit(
                    if (isBootstrappedAdmin) StaffCapabilities(StaffTier.ADMIN, true)
                    else StaffCapabilities(StaffTier.USER, false)
                )
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = if (isBootstrappedAdmin) {
                    StaffCapabilities(StaffTier.ADMIN, true)
                } else {
                    StaffCapabilities(StaffTier.USER, false)
                }
            )

    private val isAdminFlow = realStaffCapabilities
        .map { it.isAdmin }
        .distinctUntilChanged()

    private val isStaffFlow = realStaffCapabilities
        .map { it.isStaff }
        .distinctUntilChanged()

    val realUserProfileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing user profile", root)
            emit(UiState.Error(root.message ?: "Failed to load profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        combine(realUserProfileState, realStaffCapabilities, _adminPreviewMode) { state, realCaps, mode ->
            if (state !is UiState.Success || state.data == null || !realCaps.isAdmin || !mode.isPreviewActive()) {
                state
            } else {
                val base = state.data
                val futureExpiry = System.currentTimeMillis() + 30L * 24L * 60L * 60L * 1000L
                val previewProfile = when (mode) {
                    AdminPreviewMode.ADMIN -> base
                    AdminPreviewMode.SUPPORT, AdminPreviewMode.FREE -> base.copy(
                        proMember = false,
                        proLifetime = false,
                        proTier = ProTier.FREE.name,
                        proExpiresAtMillis = 0L
                    )
                    AdminPreviewMode.VOX_PRO -> base.copy(
                        proMember = true,
                        proLifetime = false,
                        proTier = ProTier.PRO.name,
                        proExpiresAtMillis = futureExpiry
                    )
                    AdminPreviewMode.VIP_PRO -> base.copy(
                        proMember = true,
                        proLifetime = false,
                        proTier = ProTier.VIP_PRO.name,
                        proExpiresAtMillis = futureExpiry
                    )
                }
                UiState.Success(previewProfile)
            }
        }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error combining user profile state", root)
                emit(UiState.Error(root.message ?: "Failed to load profile"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    fun setAdminPreviewMode(mode: AdminPreviewMode) {
        if (!realStaffCapabilities.value.isAdmin) {
            _adminPreviewMode.value = AdminPreviewMode.ADMIN
            return
        }
        _adminPreviewMode.value = mode
        val msg = when (mode) {
            AdminPreviewMode.ADMIN -> "Returned to real Admin account view."
            AdminPreviewMode.SUPPORT -> "Switched to Support Staff test mode — moderation tools now simulate Support Staff."
            else -> "Previewing VOX as ${mode.label}."
        }
        _snackbarEvents.tryEmit(msg)
    }

    fun setAdminCustomIdentity(
        customDisplayName: String,
        customNameColorHex: String,
        customMembershipTier: String
    ) {
        if (!realStaffCapabilities.value.isAdmin) {
            _snackbarEvents.tryEmit("Only App Admins can customize display identity.")
            return
        }
        viewModelScope.launch {
            repository.setAdminCustomIdentity(
                customDisplayName = customDisplayName,
                customNameColorHex = customNameColorHex,
                customMembershipTier = customMembershipTier
            ).onSuccess {
                val cleared = customDisplayName.isBlank() && customNameColorHex.isBlank() && customMembershipTier.isBlank()
                _snackbarEvents.tryEmit(
                    if (cleared) "Restored your normal Admin username, color, and badge."
                    else "Custom Admin identity applied across VOX!"
                )
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not update custom identity")
            }
        }
    }

    val appConfigState: StateFlow<AppConfig> = repository.observeAppConfig()
        .catch { emit(AppConfig()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = AppConfig()
        )

    val appBroadcastsState: StateFlow<List<AppBroadcast>> = repository.observeAppBroadcasts()
        .catch { error ->
            Log.w(TAG, "Error observing app broadcasts", unwrapFirestoreError(error))
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val globalChatNoticeState: StateFlow<GlobalChatNotice?> = repository.observeGlobalChatNotice()
        .catch { error ->
            Log.w(TAG, "Error observing global chat notice", unwrapFirestoreError(error))
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = null
        )

    val massVoxMessagesState: StateFlow<List<DirectMessage>> =
        repository.observeMassVoxMessages(currentUserId)
            .catch { error ->
                Log.w(TAG, "Error observing mass VOX messages", unwrapFirestoreError(error))
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val reelsState: StateFlow<UiState<List<Reel>>> = repository.observeReels()
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing Reels", root)
            emit(UiState.Error(root.message ?: "Failed to load Reels"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    private val _isUploadingReel = MutableStateFlow(false)
    val isUploadingReel: StateFlow<Boolean> = _isUploadingReel.asStateFlow()

    private val _isNewAccountSession = MutableStateFlow(false)
    val isNewAccountSession: StateFlow<Boolean> = _isNewAccountSession.asStateFlow()

    val followerCountsByUserId: StateFlow<Map<String, Int>> = repository.observeAllUserFollows()
        .map { follows ->
            follows.filter { it.followingId.isNotBlank() }.groupingBy { it.followingId }.eachCount()
        }
        .catch { error ->
            Log.w(TAG, "Error observing all user follows for Top 10", unwrapFirestoreError(error))
            emit(emptyMap())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyMap()
        )

    val pendingRoomTransferState: StateFlow<RoomTransfer?> = repository.observePendingRoomTransfer(currentUserId)
        .catch { emit(null) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = null
        )

    // --- SNAPCHAT-STYLE PRIVATE MESSAGES & FRIENDS LIST ---

    val userDirectoryState: StateFlow<List<DirectoryEntry>> = repository.observeUserDirectory()
        .catch { error ->
            Log.w(TAG, "Error observing public user directory", unwrapFirestoreError(error))
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val friendshipsState: StateFlow<List<Friendship>> = repository.observeMyFriendships(currentUserId)
        .catch { error ->
            Log.w(TAG, "Error observing friendships", unwrapFirestoreError(error))
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val directThreadsState: StateFlow<UiState<List<DirectThread>>> =
        repository.observeMyDirectThreads(currentUserId)
            .map<List<DirectThread>, UiState<List<DirectThread>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing direct threads", root)
                emit(UiState.Error(root.message ?: "Failed to load private chats"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val myDmAccessPassesState: StateFlow<List<DmAccessPass>> =
        repository.observeMyDmAccessPasses(currentUserId)
            .catch { error ->
                Log.w(TAG, "Error observing my DM access passes", unwrapFirestoreError(error))
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val paidDmMembersForMeState: StateFlow<List<DmAccessPass>> =
        repository.observePaidDmMembersForMe(currentUserId)
            .catch { error ->
                Log.w(TAG, "Error observing paid DM members for me", unwrapFirestoreError(error))
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val profileViewsState: StateFlow<List<ProfileViewRecord>> =
        repository.observeMyProfileViews(currentUserId)
            .catch { error ->
                Log.w(TAG, "Error observing profile views", unwrapFirestoreError(error))
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val myModerationFileState: StateFlow<UserModerationFile?> =
        repository.observeMyModerationFile(currentUserId)
            .catch { emit(null) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = null
            )

    val allModerationFilesState: StateFlow<List<UserModerationFile>> =
        isStaffFlow.flatMapLatest { staff ->
            if (!staff) flowOf(emptyList())
            else repository.observeAllModerationFiles().catch { emit(emptyList()) }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val suspensionRequestsState: StateFlow<List<SuspensionRequest>> =
        isStaffFlow.flatMapLatest { staff ->
            if (!staff) flowOf(emptyList())
            else repository.observeSuspensionRequests().catch { emit(emptyList()) }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    private val verifiedPinsByRoomId = mutableMapOf<String, String>()

    fun setVerifiedPinForRoom(roomId: String, pin: String) {
        val clean = pin.filter { it.isDigit() }.take(4)
        if (clean.length == 4) {
            verifiedPinsByRoomId[roomId] = clean
        }
    }

    fun getVerifiedPinForRoom(roomId: String): String =
        verifiedPinsByRoomId[roomId].orEmpty()

    // --- PROFILE POSTS (MY POSTS & COMMUNITY DISCOVERY FEED) ---

    val myPostsState: StateFlow<UiState<List<ProfilePost>>> =
        repository.observePostsByUser(currentUserId)
            .map<List<ProfilePost>, UiState<List<ProfilePost>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing my profile posts", root)
                emit(UiState.Error(root.message ?: "Failed to load your posts"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val recentPostsState: StateFlow<UiState<List<ProfilePost>>> =
        repository.observeRecentProfilePosts()
            .map<List<ProfilePost>, UiState<List<ProfilePost>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing recent community posts", root)
                emit(UiState.Error(root.message ?: "Failed to load community posts"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val activeStoriesState: StateFlow<List<ProfilePost>> =
        repository.observeActiveStories()
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing active stories", root)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val publicRoomsState: StateFlow<UiState<List<ChatRoom>>> = repository.observePublicRooms()
        .map<List<ChatRoom>, UiState<List<ChatRoom>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing public rooms", root)
            emit(UiState.Error(root.message ?: "Failed to load live rooms"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val officialVoxChatRoomState: StateFlow<ChatRoom?> = repository.observeOfficialVoxChatRoom()
        .catch { error ->
            Log.w(TAG, "Error observing official VOX CHAT room", unwrapFirestoreError(error))
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = null
        )

    val myRoomsState: StateFlow<UiState<List<ChatRoom>>> = repository.observeMyRooms(currentUserId)
        .map<List<ChatRoom>, UiState<List<ChatRoom>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing hosted rooms", root)
            emit(UiState.Error(root.message ?: "Failed to load your rooms"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val safetyReportsState: StateFlow<UiState<List<SafetyReport>>> =
        isStaffFlow.flatMapLatest { isStaffNow ->
            repository.observeSafetyReports(currentUserId, isStaffNow)
                .map { reports ->
                    if (isStaffNow) reports else reports.filter { it.reporterId == currentUserId }
                }
                .map<List<SafetyReport>, UiState<List<SafetyReport>>> { UiState.Success(it) }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    Log.w(TAG, "Error observing safety reports", root)
                    emit(UiState.Error(root.message ?: "Failed to load safety reports"))
                }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val businessHelpThreadsState: StateFlow<List<DirectThread>> =
        isStaffFlow.flatMapLatest { isStaffNow ->
            if (!isStaffNow) flowOf(emptyList())
            else repository.observeBusinessHelpThreads().catch { emit(emptyList()) }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val supportTicketsState: StateFlow<List<SupportTicket>> =
        isStaffFlow.flatMapLatest { isStaffNow ->
            repository.observeSupportTickets(currentUserId, isStaffNow)
                .catch { error ->
                    Log.w(TAG, "Error observing support tickets", unwrapFirestoreError(error))
                    emit(emptyList())
                }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val myFollowersState: StateFlow<List<UserFollow>> =
        repository.observeFollowers(currentUserId)
            .catch { error ->
                Log.w(TAG, "Error observing my followers", unwrapFirestoreError(error))
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val myFollowingState: StateFlow<List<UserFollow>> =
        repository.observeFollowing(currentUserId)
            .catch { error ->
                Log.w(TAG, "Error observing my following", unwrapFirestoreError(error))
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val unreadAlertsState: StateFlow<List<UserAlert>> =
        repository.observeMyUnreadAlerts(currentUserId)
            .catch { error ->
                Log.w(TAG, "Error observing unread alerts", unwrapFirestoreError(error))
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    // Dynamic Admin-only collections (activates automatically for both Owner Admin and promoted App Admins)
    val staffRolesState: StateFlow<List<StaffRole>> =
        isAdminFlow.flatMapLatest { isAdminNow ->
            if (isAdminNow) {
                repository.observeAllStaffRoles().catch { error ->
                    Log.w(TAG, "Error observing staff roles", unwrapFirestoreError(error))
                    emit(emptyList())
                }
            } else {
                flowOf(emptyList())
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val staffInvitesState: StateFlow<List<StaffInvite>> =
        isAdminFlow.flatMapLatest { isAdminNow ->
            if (isAdminNow) {
                repository.observeAllStaffInvites().catch { error ->
                    Log.w(TAG, "Error observing staff invites", unwrapFirestoreError(error))
                    emit(emptyList())
                }
            } else {
                flowOf(emptyList())
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val allUsersState: StateFlow<List<UserProfile>> =
        isAdminFlow.flatMapLatest { isAdminNow ->
            if (isAdminNow) {
                repository.observeAllUsersForAdmin().catch { error ->
                    Log.w(TAG, "Error observing user directory", unwrapFirestoreError(error))
                    emit(emptyList())
                }
            } else {
                flowOf(emptyList())
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val allAlertsState: StateFlow<List<UserAlert>> =
        isAdminFlow.flatMapLatest { isAdminNow ->
            if (isAdminNow) {
                repository.observeAllAlertsForAdmin().catch { error ->
                    Log.w(TAG, "Error observing all alerts", unwrapFirestoreError(error))
                    emit(emptyList())
                }
            } else {
                flowOf(emptyList())
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    // --- POINTS WALLET, CREATOR SUBSCRIPTIONS & REVENUE LEDGER ---

    val mySubscriptionsState: StateFlow<List<CreatorSubscription>> =
        repository.observeMySubscriptions(currentUserId)
            .catch { error ->
                Log.w(TAG, "Error observing subscriptions", unwrapFirestoreError(error))
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val myTransactionsState: StateFlow<List<PointTransaction>> =
        repository.observeMyTransactions(currentUserId)
            .catch { error ->
                Log.w(TAG, "Error observing point transactions", unwrapFirestoreError(error))
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val allTransactionsState: StateFlow<List<PointTransaction>> =
        isStaffFlow.flatMapLatest { isStaffNow ->
            if (isStaffNow) {
                repository.observeAllTransactionsForAdmin().catch { error ->
                    Log.w(TAG, "Error observing platform transactions", unwrapFirestoreError(error))
                    emit(emptyList())
                }
            } else {
                flowOf(emptyList())
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val allCreatorSubscriptionsState: StateFlow<List<CreatorSubscription>> =
        isStaffFlow.flatMapLatest { isStaffNow ->
            if (isStaffNow) {
                repository.observeAllCreatorSubscriptionsForStaff().catch { emit(emptyList()) }
            } else {
                flowOf(emptyList())
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val refundReportsState: StateFlow<List<RefundReport>> =
        isStaffFlow.flatMapLatest { isStaffNow ->
            if (isStaffNow) {
                repository.observeRefundReports().catch { emit(emptyList()) }
            } else {
                flowOf(emptyList())
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val perkGrantsState: StateFlow<List<PerkGrant>> =
        isStaffFlow.flatMapLatest { isStaffNow ->
            if (isStaffNow) {
                repository.observePerkGrants().catch { emit(emptyList()) }
            } else {
                flowOf(emptyList())
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val staffActionLogsState: StateFlow<List<StaffActionLog>> =
        isStaffFlow.flatMapLatest { isStaffNow ->
            if (isStaffNow) {
                repository.observeStaffActionLogs().catch { emit(emptyList()) }
            } else {
                flowOf(emptyList())
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val adminNotificationsState: StateFlow<List<AdminNotification>> =
        isStaffFlow.flatMapLatest { isStaffNow ->
            if (isStaffNow) {
                repository.observeAdminNotifications().catch { emit(emptyList()) }
            } else {
                flowOf(emptyList())
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val allDeviceRecordsState: StateFlow<List<BannedDevice>> =
        isStaffFlow.flatMapLatest { isStaffNow ->
            if (isStaffNow) {
                repository.observeAllDeviceRecords().catch { emit(emptyList()) }
            } else {
                flowOf(emptyList())
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val usageLimitHitsState: StateFlow<List<UsageLimitHit>> =
        isAdminFlow.flatMapLatest { isAdminNow ->
            if (isAdminNow) {
                repository.observeUsageLimitHits().catch { emit(emptyList()) }
            } else {
                flowOf(emptyList())
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    fun deleteUsageLimitHit(hitId: String) {
        if (!realStaffCapabilities.value.isAdmin) return
        viewModelScope.launch {
            repository.deleteUsageLimitHit(hitId)
                .onSuccess {
                    _snackbarEvents.tryEmit("Limit hit entry removed.")
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not delete limit hit entry.")
                }
        }
    }

    val incomingReferralState: StateFlow<ReferralRecord?> =
        repository.observeMyIncomingReferral(currentUserId)
            .catch { emit(null) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = null
            )

    val invitedReferralsState: StateFlow<List<ReferralRecord>> =
        repository.observeMyInvitedReferrals(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    private val claimedReferralMilestonesInSession = mutableSetOf<Int>()

    private val vmExceptionHandler = kotlinx.coroutines.CoroutineExceptionHandler { _, throwable ->
        Log.e(TAG, "Uncaught MainViewModel coroutine error", throwable)
    }

    init {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO + vmExceptionHandler) {
            kotlinx.coroutines.delay(150L)
            val safeName = initialDisplayName.ifBlank { "Studio Host" }
            runCatching {
                repository.ensureStaffRoleOnSignIn(
                    displayName = safeName,
                    email = initialEmail,
                    emailVerified = initialEmailVerified
                )
            }
            val emailPrefix = initialEmail.substringBefore("@").ifBlank { "studio" }
            runCatching {
                repository.ensureUserProfile(
                    displayName = safeName,
                    emailPrefix = emailPrefix,
                    staffTier = staffCapabilities.value.tier
                )
            }.getOrElse { Result.failure(it) }.onSuccess { createdNewProfile ->
                if (createdNewProfile) {
                    _isNewAccountSession.value = true
                }
                runCatching { repository.updateOnlinePresence(true) }
                runCatching { repository.ensureOfficialVoxChatRoomExists() }
                runCatching { repository.ensureMyReferralCode() }
                runCatching {
                    repository.recordDailyLoginStreak(
                        buyerName = safeName,
                        staffTier = staffCapabilities.value.tier
                    ).getOrNull()
                }.onSuccess { outcome ->
                    if (outcome != null && outcome.awardedHalfPoint) {
                        val msg = if (outcome.convertedToFullPoint) {
                            "${outcome.streakDays}-Day Login Streak! +0.5 pt rolled into +1 full spendable point!"
                        } else {
                            "${outcome.streakDays}-Day Login Streak! Free member bonus: +0.5 pt banked!"
                        }
                        _snackbarEvents.tryEmit(msg)
                    }
                }
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not initialize profile")
            }
        }
        // Keep public directory bio, photo & staffTier synced whenever our staffCapabilities changes
        viewModelScope.launch(vmExceptionHandler) {
            staffCapabilities.collect { caps ->
                val profile = (userProfileState.value as? UiState.Success)?.data ?: return@collect
                runCatching {
                    repository.syncUserDirectoryEntry(
                        userId = currentUserId,
                        displayName = profile.displayName,
                        handle = profile.handle,
                        bio = profile.bio,
                        avatarColorHex = profile.avatarColorHex,
                        photoBase64 = profile.photoBase64,
                        staffTier = caps.tier,
                        proTier = profile.effectiveProTier(caps.tier)
                    )
                }.onFailure { err ->
                    Log.w(TAG, "Non-fatal directory sync error on staffCapabilities update", err)
                }
            }
        }
        // Keep acceptedFriendIds synced on our userDirectory entry for Friends-of-Friends suggestions
        viewModelScope.launch(vmExceptionHandler) {
            var lastSyncedFriends: List<String>? = null
            friendshipsState
                .map { list ->
                    list.filter { it.isAccepted() }
                        .map { it.otherUserId(currentUserId) }
                        .filter { it.isNotBlank() && it != currentUserId }
                        .distinct()
                        .sorted()
                }
                .distinctUntilChanged()
                .collect { acceptedIds ->
                    if (lastSyncedFriends != acceptedIds) {
                        lastSyncedFriends = acceptedIds
                        runCatching {
                            repository.syncAcceptedFriendIdsToDirectory(acceptedIds)
                        }.onFailure { err ->
                            Log.w(TAG, "Non-fatal acceptedFriendIds directory sync error", err)
                        }
                    }
                }
        }
        // Track mutual DM Talk Streaks & complete any pending referral bonus
        viewModelScope.launch(vmExceptionHandler) {
            LivePttSessionManager.completedPttThreadEvents.collect { threadId ->
                runCatching {
                    repository.recordLivePttTalkStreak(threadId, effectiveMyProfile().effectiveDisplayName())
                        .onSuccess { outcome ->
                            if (outcome != null && outcome.awardedHalfPoint) {
                                val msg = if (outcome.convertedToFullPoint) {
                                    "${outcome.streakDays}-day DM Talk Streak! +0.5 pt rolled into +1 full VOX Point!"
                                } else {
                                    "${outcome.streakDays}-day DM Talk Streak! +0.5 pt banked (1 DM reward slot)."
                                }
                                _snackbarEvents.tryEmit(msg)
                            }
                        }
                    repository.completeReferralBonusOnFirstPttClip(effectiveMyProfile().displayName)
                        .onSuccess { award ->
                            if (award != null) {
                                val msg = if (award.inviterReceivedPoint) {
                                    "Invite bonus unlocked! You and ${award.inviterName} each earned +${award.bonusPointsEach} point!"
                                } else {
                                    "Invite bonus unlocked! You earned +${award.bonusPointsEach} point!"
                                }
                                _snackbarEvents.tryEmit(msg)
                            }
                        }
                }.onFailure { err ->
                    Log.w(TAG, "Non-fatal PTT talk streak sync error", err)
                }
            }
        }
        // Automatically claim 10-invite (2-day VOX Pro) and 25-invite (7-day VOX Pro) milestones
        viewModelScope.launch(vmExceptionHandler) {
            combine(invitedReferralsState, userProfileState) { invites, profileState ->
                invites to (profileState as? UiState.Success)?.data
            }.catch { err ->
                Log.w(TAG, "Non-fatal referral milestone observer error", err)
            }.collect { (invites, profile) ->
                if (profile == null) return@collect
                runCatching {
                    val joinedCount = invites.count { it.isJoined() }
                    if (joinedCount >= ReferralRecord.MILESTONE_10_COUNT &&
                        !profile.referralMilestone10Claimed &&
                        claimedReferralMilestonesInSession.add(ReferralRecord.MILESTONE_10_COUNT)
                    ) {
                        claimReferralProMilestoneInternal(
                            milestoneCount = ReferralRecord.MILESTONE_10_COUNT,
                            reportFailure = false
                        )
                    } else if (joinedCount >= ReferralRecord.MILESTONE_25_COUNT &&
                        !profile.referralMilestone25Claimed &&
                        claimedReferralMilestonesInSession.add(ReferralRecord.MILESTONE_25_COUNT)
                    ) {
                        claimReferralProMilestoneInternal(
                            milestoneCount = ReferralRecord.MILESTONE_25_COUNT,
                            reportFailure = false
                        )
                    }
                }.onFailure { err ->
                    Log.w(TAG, "Non-fatal referral milestone claim error", err)
                }
            }
        }
        // Auto-claim 7-day mutual 1:1 DM Talk Streak bonus strictly for 1 DM per user
        viewModelScope.launch(vmExceptionHandler) {
            val attemptedDmRewardKeys = mutableSetOf<String>()
            combine(directThreadsState, userProfileState) { threadsState, profileState ->
                (threadsState as? UiState.Success)?.data.orEmpty() to (profileState as? UiState.Success)?.data
            }.catch { err ->
                Log.w(TAG, "Non-fatal DM streak observer error", err)
            }.collect { (threads, profile) ->
                if (profile == null) return@collect
                runCatching {
                    val today = utcDayKey()
                    if (profile.lastDmStreakRewardDayKey == today) return@runCatching
                    val designatedId = profile.dmStreakRewardThreadId.trim()
                    val eligibleThread = threads.firstOrNull { thread ->
                        !thread.isGroup &&
                            !thread.voxOfficial &&
                            thread.companyOwnerId.isBlank() &&
                            !thread.hasAnyBlock() &&
                            thread.talkStreakLastMutualDay == today &&
                            thread.talkStreakCount >= 7 &&
                            (thread.talkStreakCount % 7) == 0 &&
                            (designatedId.isBlank() || designatedId == thread.id)
                    } ?: return@runCatching
                    val attemptKey = "${eligibleThread.id}:$today"
                    if (attemptedDmRewardKeys.add(attemptKey)) {
                        checkDmStreakRewardForThread(eligibleThread)
                    }
                }.onFailure { err ->
                    Log.w(TAG, "Non-fatal DM streak reward check error", err)
                }
            }
        }
    }

    fun setOnlinePresence(online: Boolean) {
        viewModelScope.launch(vmExceptionHandler) {
            runCatching { repository.updateOnlinePresence(online) }
        }
    }

    suspend fun setOnlinePresenceNow(online: Boolean) {
        repository.updateOnlinePresence(online)
    }

    private fun currentActorName(): String =
        (userProfileState.value as? UiState.Success)?.data?.effectiveDisplayName()?.ifBlank { "Administrator" }
            ?: "Administrator"

    private fun effectiveMyProfile(): UserProfile {
        val p = (userProfileState.value as? UiState.Success)?.data ?: UserProfile(
            userId = currentUserId,
            displayName = currentActorName(),
            handle = initialEmail.substringBefore("@").ifBlank { "member" },
            avatarColorHex = "#0088FF"
        )
        return p.copy(displayName = p.effectiveDisplayName())
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: RoomCategory?) {
        _selectedCategory.value = category
    }

    fun setShowOnlyMyRooms(onlyMine: Boolean) {
        _showOnlyMyRooms.value = onlyMine
    }

    // --- FRIENDS & PRIVATE MESSAGING ACTIONS ---

    fun sendFriendRequest(target: DirectoryEntry) {
        viewModelScope.launch {
            repository.sendFriendRequest(
                myProfile = effectiveMyProfile(),
                myTier = staffCapabilities.value.tier,
                target = target
            ).onSuccess {
                _snackbarEvents.tryEmit("Friend request sent to ${target.effectiveDisplayName()}")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not send friend request")
            }
        }
    }

    fun sendFriendRequestByHandle(rawHandle: String, onDone: (Boolean) -> Unit = {}) {
        val cleaned = rawHandle.trim().removePrefix("@").trim()
        if (cleaned.length < 2) {
            _snackbarEvents.tryEmit("Enter a valid @handle (at least 2 characters).")
            onDone(false)
            return
        }
        viewModelScope.launch {
            val lookup = repository.findDirectoryEntryByExactHandle(cleaned)
            val target = lookup.getOrNull()
            if (lookup.isFailure) {
                _snackbarEvents.tryEmit(lookup.exceptionOrNull()?.message ?: "Could not look up @$cleaned")
                onDone(false)
                return@launch
            }
            if (target == null) {
                _snackbarEvents.tryEmit("No member found with handle @$cleaned.")
                onDone(false)
                return@launch
            }
            if (target.userId == currentUserId) {
                _snackbarEvents.tryEmit("You cannot add yourself as a friend.")
                onDone(false)
                return@launch
            }
            val myProfile = effectiveMyProfile()
            val myTier = staffCapabilities.value.tier
            val isAdultToMinor = myProfile.isAdultViewer18Plus() &&
                !myTier.isStaff() &&
                target.isMinor13To17()
            repository.sendFriendRequest(
                myProfile = myProfile,
                myTier = myTier,
                target = target,
                viaExactHandle = true
            ).onSuccess {
                if (isAdultToMinor) {
                    _snackbarEvents.tryEmit(
                        "Family / friend request sent to ${target.effectiveDisplayName()} (@${target.handle}). They must confirm you are a relative or family friend to accept."
                    )
                } else {
                    _snackbarEvents.tryEmit("Friend request sent to ${target.effectiveDisplayName()}")
                }
                onDone(true)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not send friend request")
                onDone(false)
            }
        }
    }

    fun acceptFriendRequest(
        friendship: Friendship,
        familyFriendConfirmed: Boolean = false
    ) {
        viewModelScope.launch {
            repository.acceptFriendRequest(
                friendshipId = friendship.id,
                myProfile = effectiveMyProfile(),
                myTier = staffCapabilities.value.tier,
                familyFriendConfirmed = familyFriendConfirmed
            ).onSuccess {
                val msg = if (familyFriendConfirmed) {
                    "Confirmed relative/family friend! You and ${friendship.otherName(currentUserId)} can now communicate."
                } else {
                    "You and ${friendship.otherName(currentUserId)} are now friends!"
                }
                _snackbarEvents.tryEmit(msg)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not accept friend request")
            }
        }
    }

    private var lastExpiredDmPurgeMs: Long = 0L

    fun purgeExpiredDirectMessagesIfNeeded(threads: List<DirectThread>) {
        if (threads.isEmpty()) return
        // Quietly pre-warm the top recent DMs so tapping a thread opens instantly without a spinner.
        viewModelScope.launch(vmExceptionHandler) {
            runCatching { repository.prewarmRecentDirectThreads(threads) }
        }
        val nowMs = System.currentTimeMillis()
        if (nowMs - lastExpiredDmPurgeMs < 15L * 60L * 1000L) return
        lastExpiredDmPurgeMs = nowMs
        viewModelScope.launch(vmExceptionHandler) {
            runCatching {
                repository.purgeExpiredDirectMessagesForThreads(
                    threads = threads,
                    isAdmin = staffCapabilities.value.isAdmin
                )
            }
        }
    }

    fun removeOrDeclineFriendship(friendship: Friendship) {
        viewModelScope.launch {
            repository.removeOrDeclineFriendship(friendship.id)
                .onSuccess {
                    val label = if (friendship.isAccepted()) {
                        "Removed ${friendship.otherName(currentUserId)} from friends"
                    } else if (friendship.isIncomingFor(currentUserId)) {
                        "Declined friend request"
                    } else {
                        "Cancelled friend request"
                    }
                    _snackbarEvents.tryEmit(label)
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Action failed")
                }
        }
    }

    fun startPrivateChat(
        otherUserId: String,
        otherName: String,
        otherColorHex: String,
        otherTier: StaffTier,
        onThreadReady: (String) -> Unit
    ) {
        val isAdmin = staffCapabilities.value.isAdmin
        val myProfile = (userProfileState.value as? UiState.Success)?.data
        if (!isAdmin && myProfile != null) {
            myProfile.featureRestrictionNotice(RestrictableFeature.DM)?.let { notice ->
                _snackbarEvents.tryEmit(notice)
                return
            }
        }
        val myBlocked = myProfile?.blockedUserIds.orEmpty()
        if (myBlocked.contains(otherUserId)) {
            _snackbarEvents.tryEmit("You have blocked $otherName. Unblock them in Safety Center to message again.")
            return
        }
        val targetDir = userDirectoryState.value.firstOrNull { it.userId == otherUserId }
        val targetPolicy = targetDir?.dmPolicyEnum() ?: DmPolicy.OPEN

        if (!isAdmin) {
            if (targetPolicy == DmPolicy.DISABLED) {
                _snackbarEvents.tryEmit("$otherName has private messages turned off.")
                return
            }
            if (targetPolicy == DmPolicy.FRIENDS_ONLY) {
                val isAcceptedFriend = friendshipsState.value.any { f ->
                    f.isAccepted() &&
                        f.otherUserId(currentUserId) == otherUserId
                } || (targetDir?.acceptedFriendIds?.contains(currentUserId) == true)
                if (!isAcceptedFriend) {
                    _snackbarEvents.tryEmit("$otherName only accepts private messages from friends. Add them as a friend first.")
                    return
                }
            }
            if (targetPolicy == DmPolicy.PAID) {
                val pass = myDmAccessPassesState.value.firstOrNull { it.recipientId == otherUserId }
                if (pass != null && pass.kicked) {
                    _snackbarEvents.tryEmit("$otherName removed you from private messaging them.")
                    return
                }
                if (pass == null || !pass.isCurrentlyAllowed()) {
                    _pendingPaidDmTarget.value = PaidDmPromptTarget(
                        userId = otherUserId,
                        displayName = otherName,
                        colorHex = otherColorHex,
                        tier = otherTier,
                        onThreadReady = onThreadReady
                    )
                    return
                }
            }
        }

        viewModelScope.launch {
            repository.openOrCreateDirectThread(
                myProfile = effectiveMyProfile(),
                myTier = staffCapabilities.value.tier,
                otherUserId = otherUserId,
                otherName = otherName,
                otherColorHex = otherColorHex,
                otherTier = otherTier
            ).onSuccess { threadId ->
                onThreadReady(threadId)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not open private chat")
            }
        }
    }

    fun dismissPaidDmPrompt() {
        _pendingPaidDmTarget.value = null
    }

    fun confirmUnlockPaidDmAndOpenChat() {
        val target = _pendingPaidDmTarget.value ?: return
        if (_isProcessingWallet.value) return
        viewModelScope.launch {
            _isProcessingWallet.value = true
            val unlockResult = repository.unlockPaidDirectMessage(
                recipientId = target.userId,
                recipientName = target.displayName,
                buyerName = effectiveMyProfile().displayName
            )
            if (unlockResult.isFailure) {
                _isProcessingWallet.value = false
                _pendingPaidDmTarget.value = null
                _snackbarEvents.tryEmit(unlockResult.exceptionOrNull()?.message ?: "Could not unlock private messages")
                return@launch
            }
            val openResult = repository.openOrCreateDirectThread(
                myProfile = effectiveMyProfile(),
                myTier = staffCapabilities.value.tier,
                otherUserId = target.userId,
                otherName = target.displayName,
                otherColorHex = target.colorHex,
                otherTier = target.tier
            )
            _isProcessingWallet.value = false
            _pendingPaidDmTarget.value = null
            openResult.onSuccess { threadId ->
                _snackbarEvents.tryEmit("Unlocked private chat with ${target.displayName} (\$5)! (${target.displayName} earned +1 usable point)")
                target.onThreadReady(threadId)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Unlocked, but could not open chat")
            }
        }
    }

    fun setDmPolicy(policy: DmPolicy) {
        viewModelScope.launch {
            repository.updateDmPolicy(
                policy = policy,
                currentProfile = effectiveMyProfile(),
                currentStaffTier = staffCapabilities.value.tier
            ).onSuccess {
                val msg = when (policy) {
                    DmPolicy.OPEN -> "Private messages are now OPEN to everyone"
                    DmPolicy.FRIENDS_ONLY -> "Private messages are now limited to FRIENDS ONLY"
                    DmPolicy.PAID -> "Private messages LOCKED to \$5 paid users (you earn +1 usable point per user)"
                    DmPolicy.DISABLED -> "Private messages turned OFF"
                }
                _snackbarEvents.tryEmit(msg)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not update private message setting")
            }
        }
    }

    fun setStoryFriendsOnly(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateStoryFriendsOnly(
                enabled = enabled,
                currentProfile = effectiveMyProfile(),
                currentStaffTier = staffCapabilities.value.tier
            ).onSuccess {
                _snackbarEvents.tryEmit(
                    if (enabled) "Stories set to Friends Only (hidden from public Discovery)."
                    else "Stories are now Public (visible to everyone in Discovery)."
                )
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not update Story privacy setting")
            }
        }
    }

    fun kickPaidDmMember(senderId: String, senderName: String) {
        viewModelScope.launch {
            repository.kickPaidDmMember(
                senderId = senderId,
                senderName = senderName,
                myName = effectiveMyProfile().displayName
            ).onSuccess {
                _snackbarEvents.tryEmit("Kicked $senderName from private messaging you")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not kick member")
            }
        }
    }

    fun addUserToPrivateChat(
        currentThread: DirectThread,
        addedUser: DirectoryEntry,
        preservePttSession: Boolean = false,
        preserveVoiceCall: Boolean = false,
        appContext: android.content.Context? = null,
        onOpenThread: (String) -> Unit
    ) {
        viewModelScope.launch {
            val myProfile = effectiveMyProfile()
            val isAdmin = staffCapabilities.value.isAdmin
            repository.addUserToDirectChatOrCreateGroup(
                currentThread = currentThread,
                myProfile = myProfile,
                myTier = staffCapabilities.value.tier,
                addedUser = addedUser,
                preservePttSession = preservePttSession
            ).onSuccess { nextThreadId ->
                val myName = myProfile.effectiveDisplayName().ifBlank { "Member" }
                val newTitle = "${myName.take(20)}, ${currentThread.otherName(currentUserId).take(20)} & ${addedUser.effectiveDisplayName().take(20)}"
                if (preservePttSession && appContext != null && nextThreadId != currentThread.id) {
                    if (currentThread.isPttEnabledFor(currentUserId)) {
                        runCatching {
                            repository.setDirectThreadPttEnabled(
                                thread = currentThread,
                                enabled = false,
                                isAppAdmin = isAdmin
                            )
                        }
                    }
                    com.example.media.LivePttSessionManager.markUserOptedInPttForThread(nextThreadId)
                    com.example.media.LivePttSessionManager.ensureConnected(
                        context = appContext,
                        threadId = nextThreadId,
                        peerName = newTitle,
                        myUserId = currentUserId,
                        myDisplayName = myName
                    )
                } else if (preserveVoiceCall && appContext != null && nextThreadId != currentThread.id) {
                    // Upgraded a 1-on-1 DM voice call into a new Group DM call:
                    // end the old 1-on-1 signal, ring the new group thread, and move LiveKit audio over.
                    runCatching {
                        repository.endDirectThreadVoiceCall(
                            thread = currentThread,
                            endedByName = myName,
                            forceEndSession = true
                        )
                    }
                    val newGroupThread = DirectThread(
                        id = nextThreadId,
                        isGroup = true
                    )
                    val newCallId = repository.startDirectThreadVoiceCallRing(
                        thread = newGroupThread,
                        callerName = myName
                    ).getOrNull()
                    com.example.media.PrivateVoiceCallSessionManager.setActiveVoiceCallId(newCallId)
                    com.example.media.PrivateVoiceCallSessionManager.connectForThread(
                        context = appContext,
                        threadId = nextThreadId,
                        peerName = newTitle,
                        userId = currentUserId,
                        displayName = myName,
                        markAsVoiceCall = true,
                        isExplicitVoiceCall = true,
                        isListenOnly = false,
                        startForegroundService = true
                    )
                    com.example.media.PrivateVoiceCallSessionManager.setRemoteAudioMuted(appContext, false)
                    com.example.media.PrivateVoiceCallSessionManager.setMicEnabled(
                        context = appContext,
                        threadId = nextThreadId,
                        peerName = newTitle,
                        enabled = true,
                        markExplicitVoiceCall = true
                    )
                }
                val verb = when {
                    preserveVoiceCall ->
                        "Added ${addedUser.displayName} to the voice call"
                    preservePttSession ->
                        "Added ${addedUser.displayName} to the PTT session"
                    currentThread.isGroup ->
                        "Added ${addedUser.displayName} to the group chat"
                    else ->
                        "Added ${addedUser.displayName} to this DM"
                }
                _snackbarEvents.tryEmit(verb)
                if (nextThreadId != currentThread.id) {
                    onOpenThread(nextThreadId)
                }
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not add user to chat")
            }
        }
    }

    fun removeUserFromDirectThread(
        context: android.content.Context,
        thread: DirectThread,
        targetUserId: String,
        targetName: String
    ) {
        viewModelScope.launch {
            val staffTier = staffCapabilities.value.tier
            val isAdmin = staffCapabilities.value.isAdmin
            val myName = effectiveMyProfile().effectiveDisplayName()
            repository.removeUserFromDirectThread(
                thread = thread,
                targetUserId = targetUserId,
                targetName = targetName,
                actorName = myName,
                isAppAdmin = isAdmin,
                actorTier = staffTier
            ).onSuccess {
                if (!thread.isGroup && com.example.media.LivePttSessionManager.activeThreadId.value == thread.id) {
                    com.example.media.LivePttSessionManager.disconnect(context)
                }
                _snackbarEvents.tryEmit("Removed $targetName from ${thread.displayTitle(currentUserId)}")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not remove user")
            }
        }
    }

    fun removeDirectThread(
        context: android.content.Context,
        thread: DirectThread
    ) {
        viewModelScope.launch {
            val isAdmin = staffCapabilities.value.isAdmin
            val myName = effectiveMyProfile().effectiveDisplayName()
            val label = thread.displayTitle(currentUserId)
            if (com.example.media.LivePttSessionManager.activeThreadId.value == thread.id) {
                com.example.media.LivePttSessionManager.disconnect(context)
            }
            repository.removeDirectThread(
                thread = thread,
                actorName = myName,
                isAppAdmin = isAdmin
            ).onSuccess {
                val msg = if (thread.isGroup && !thread.isGroupAdmin(currentUserId) && !isAdmin) {
                    "Left and removed $label"
                } else {
                    "Removed DM with $label"
                }
                _snackbarEvents.tryEmit(msg)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not remove DM")
            }
        }
    }

    fun connectPttForDirectThread(
        context: android.content.Context,
        thread: DirectThread,
        bypassSingleSessionCheck: Boolean = false,
        customConnectedMessage: String? = null
    ) {
        val profile = effectiveMyProfile()
        val isAdmin = staffCapabilities.value.isAdmin
        val isStaffOrAdmin = staffCapabilities.value.isStaff
        val nowMs = System.currentTimeMillis()
        if (!isAdmin && profile.isFeatureRestricted(RestrictableFeature.PTT, nowMs)) {
            _snackbarEvents.tryEmit(
                profile.featureRestrictionNotice(RestrictableFeature.PTT, nowMs)
                    ?: "Push-to-Talk is currently restricted on your account."
            )
            return
        }
        if (!isAdmin && profile.disableMic) {
            _snackbarEvents.tryEmit("Microphone access is disabled on your account.")
            return
        }
        if (!isAdmin && thread.requiresAdminPttSelection() && !thread.isPttAllowedInGroup(currentUserId, isAppAdmin = false)) {
            _snackbarEvents.tryEmit("Only speakers selected by the Group DM Admin can use PTT in this group.")
            return
        }
        if (!isStaffOrAdmin && !bypassSingleSessionCheck) {
            val activeElsewhere = (directThreadsState.value as? UiState.Success)?.data.orEmpty().firstOrNull { other ->
                other.id != thread.id &&
                    !other.hasAnyBlock() &&
                    !other.isUserKicked(currentUserId) &&
                    !other.groupDisabled &&
                    (other.isPttEnabledFor(currentUserId) || other.isPttListenOnlyEnabledFor(currentUserId))
            }
            if (activeElsewhere != null) {
                val otherTitle = activeElsewhere.displayTitle(currentUserId).ifBlank { "another chat" }
                _snackbarEvents.tryEmit(
                    "You are already in a PTT session ($otherTitle). Disconnect it first — regular users can only be in 1 PTT session at a time."
                )
                return
            }
            if (com.example.media.LivePttSessionManager.hasAnotherActivePttSession(thread.id)) {
                val activeTitle = com.example.media.LivePttSessionManager.activePttConflictPeerName(thread.id)
                _snackbarEvents.tryEmit(
                    "You are already in a PTT session ($activeTitle). Disconnect it first — regular users can only be in 1 PTT session at a time."
                )
                return
            }
        }
        val title = thread.displayTitle(currentUserId)
        val myName = profile.effectiveDisplayName().ifBlank { "Member" }
        com.example.media.LivePttSessionManager.markUserOptedInPttForThread(thread.id)
        viewModelScope.launch {
            repository.setDirectThreadPttEnabled(
                thread = thread,
                enabled = true,
                isAppAdmin = isAdmin,
                isStaffOrAdmin = isStaffOrAdmin
            ).onSuccess {
                val hasOtherListener = thread.hasAnyLiveAudioListenerOtherThan(currentUserId) ||
                    thread.isOtherPttEnabled(currentUserId)
                if (hasOtherListener && !thread.isPttVoiceToTextEnabledFor(currentUserId)) {
                    com.example.media.LivePttSessionManager.ensureConnected(
                        context = context,
                        threadId = thread.id,
                        peerName = title,
                        myUserId = currentUserId,
                        myDisplayName = myName
                    )
                    _snackbarEvents.tryEmit(customConnectedMessage ?: "Push-to-Talk connected for $title")
                } else {
                    _snackbarEvents.tryEmit("PTT enabled for $title — ready when they turn on PTT.")
                }
            }.onFailure { err ->
                com.example.media.LivePttSessionManager.clearUserOptedInPttForThread(thread.id)
                _snackbarEvents.tryEmit(err.message ?: "Could not connect PTT")
            }
        }
    }

    fun disconnectPttForDirectThread(
        context: android.content.Context,
        thread: DirectThread
    ) {
        val title = thread.displayTitle(currentUserId)
        val isAdmin = staffCapabilities.value.isAdmin
        com.example.media.LivePttSessionManager.markUserEndedCurrentPttSession(thread.id)
        com.example.media.LivePttSessionManager.markPendingDisableForThread(thread.id)
        com.example.media.LivePttSessionManager.clearUserOptedInPttForThread(thread.id)
        viewModelScope.launch {
            if (com.example.media.LivePttSessionManager.isThreadActiveOrConnected(thread.id)) {
                com.example.media.LivePttSessionManager.disconnectThread(context, thread.id)
            }
            repository.setDirectThreadPttEnabled(
                thread = thread,
                enabled = false,
                isAppAdmin = isAdmin
            ).onSuccess {
                _snackbarEvents.tryEmit("Push-to-Talk disconnected for $title")
            }.onFailure { err ->
                com.example.media.LivePttSessionManager.clearPendingDisableForThread(thread.id)
                _snackbarEvents.tryEmit(err.message ?: "Could not disconnect PTT")
            }
        }
    }

    // --- LIVE ROOMS ACTIONS ---

    fun canEnterRoomOrNotify(room: ChatRoom? = null): Boolean {
        if (staffCapabilities.value.isAdmin) return true
        val profile = (userProfileState.value as? UiState.Success)?.data
        if (profile != null) {
            when {
                profile.globallyBanned -> {
                    _snackbarEvents.tryEmit("Your account is banned from entering rooms.")
                    return false
                }
                profile.currentlySuspended() -> {
                    val left = profile.remainingSuspensionLabel()
                    _snackbarEvents.tryEmit("Suspended for $left. ${profile.suspensionReason}".trim())
                    return false
                }
                profile.disableEnterRoom -> {
                    _snackbarEvents.tryEmit("Entering rooms has been disabled on your account by an Administrator.")
                    return false
                }
                profile.isFeatureRestricted(RestrictableFeature.ENTER_ROOM) -> {
                    _snackbarEvents.tryEmit(
                        profile.featureRestrictionNotice(RestrictableFeature.ENTER_ROOM)
                            ?: "Entering chat rooms is currently restricted on your account."
                    )
                    return false
                }
            }
        }
        if (room != null) {
            if (room.isOfficialVoxChatRoom() && room.statusEnum() != com.example.data.RoomStatus.LIVE) {
                _snackbarEvents.tryEmit("VOX CHAT is currently disabled by an Administrator.")
                return false
            }
            if (room.bannedUserIds.contains(currentUserId)) {
                _snackbarEvents.tryEmit("You are banned from this room.")
                return false
            }
            if (room.isBouncedOut(currentUserId)) {
                val left = room.remainingBounceLabel(currentUserId)
                _snackbarEvents.tryEmit("You were bounced from this room and cannot enter for $left.")
                return false
            }
        }
        return true
    }

    fun updateOfficialVoxChatControls(
        enabled: Boolean,
        hiddenFromLobby: Boolean,
        pinLocked: Boolean,
        roomPinCode: String,
        onSaved: () -> Unit = {}
    ) {
        if (!realStaffCapabilities.value.isAdmin) {
            _snackbarEvents.tryEmit("Only an App Administrator can enable, disable, hide, or configure VOX CHAT.")
            return
        }
        viewModelScope.launch {
            repository.updateOfficialVoxChatControls(
                enabled = enabled,
                hiddenFromLobby = hiddenFromLobby,
                pinLocked = pinLocked,
                roomPinCode = roomPinCode,
                actorName = currentActorName()
            ).onSuccess {
                val statusLabel = if (enabled) "Enabled" else "Disabled"
                val visLabel = if (hiddenFromLobby) "Hidden" else "Visible"
                val pinLabel = if (pinLocked) "PIN Locked ($roomPinCode)" else "No PIN"
                _snackbarEvents.tryEmit("VOX CHAT updated: $statusLabel · $visLabel · $pinLabel")
                onSaved()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not update VOX CHAT settings")
            }
        }
    }

    fun createRoom(
        title: String,
        topic: String,
        category: RoomCategory,
        coverKey: RoomCoverKey,
        visibility: RoomVisibility,
        videoEnabled: Boolean,
        autoModEnabled: Boolean,
        autoModBlockMode: Boolean,
        linksBlocked: Boolean,
        slowModeSeconds: Long,
        maxSpeakers: Long,
        pinLocked: Boolean = false,
        roomPinCode: String = "",
        onCreated: (String) -> Unit
    ) {
        if (_isCreatingRoom.value) return
        val caps = staffCapabilities.value
        val currentProfile = (userProfileState.value as? UiState.Success)?.data

        if (!caps.isAdmin && currentProfile != null) {
            if (currentProfile.globallyBanned) {
                _snackbarEvents.tryEmit("Your account is banned from creating rooms.")
                return
            }
            if (currentProfile.currentlySuspended()) {
                _snackbarEvents.tryEmit("You are suspended for ${currentProfile.remainingSuspensionLabel()}.")
                return
            }
            if (currentProfile.disableCreateRoom) {
                _snackbarEvents.tryEmit("Creating rooms has been disabled on your account by an Administrator.")
                return
            }
        }

        val hostName = currentProfile?.displayName ?: "Studio Host"
        val privateCap = if (visibility == RoomVisibility.PRIVATE) {
            (currentProfile?.maxPrivateRoomUsers(caps.tier) ?: ChatRoom.FREE_MAX_PRIVATE_USERS).toLong()
        } else {
            0L
        }

        viewModelScope.launch {
            _isCreatingRoom.value = true
            repository.createRoom(
                hostName = hostName,
                hostTier = caps.tier,
                title = title,
                topic = topic,
                category = category,
                coverKey = coverKey,
                visibility = visibility,
                videoEnabled = videoEnabled,
                autoModEnabled = autoModEnabled,
                autoModBlockMode = autoModBlockMode,
                linksBlocked = linksBlocked,
                slowModeSeconds = slowModeSeconds,
                maxSpeakers = maxSpeakers,
                pinLocked = pinLocked,
                roomPinCode = roomPinCode,
                maxPrivateUsers = privateCap
            ).onSuccess { roomId ->
                _isCreatingRoom.value = false
                if (pinLocked && roomPinCode.length == 4) {
                    setVerifiedPinForRoom(roomId, roomPinCode)
                }
                onCreated(roomId)
            }.onFailure { err ->
                _isCreatingRoom.value = false
                _snackbarEvents.tryEmit(err.message ?: "Could not create room")
            }
        }
    }

    fun editRoomDetails(room: ChatRoom, newTitle: String, newTopic: String) {
        viewModelScope.launch {
            repository.editRoomDetails(
                room = room,
                actorName = currentActorName(),
                actorTier = staffCapabilities.value.tier,
                newTitle = newTitle,
                newTopic = newTopic
            ).onSuccess {
                val trimmed = newTitle.trim()
                _snackbarEvents.tryEmit(if (trimmed.isEmpty()) "Room name deleted" else "Room renamed to \"$trimmed\"")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not edit room")
            }
        }
    }

    fun closeRoomFromLobby(room: ChatRoom) {
        viewModelScope.launch {
            repository.closeRoom(room.id, currentActorName())
                .onSuccess { _snackbarEvents.tryEmit("Closed room \"${room.displayTitle()}\"") }
                .onFailure { err -> _snackbarEvents.tryEmit(err.message ?: "Could not close room") }
        }
    }

    fun updateProfile(
        displayName: String,
        handle: String,
        bio: String,
        avatarColorHex: String,
        pushToTalkPreferred: Boolean,
        nightModeEnabled: Boolean,
        invisibleModePreferred: Boolean,
        sex: UserSex = UserSex.UNSPECIFIED,
        age: Long = 0L
    ) {
        val allowedInvisible = if (staffCapabilities.value.effectiveCanEnterInvisible) {
            invisibleModePreferred
        } else {
            false
        }
        val currentProfile = (userProfileState.value as? UiState.Success)?.data
        if (!staffCapabilities.value.isAdmin && currentProfile != null) {
            currentProfile.featureRestrictionNotice(RestrictableFeature.EDIT_PROFILE)?.let { notice ->
                _snackbarEvents.tryEmit(notice)
                return
            }
        }
        val currentPhoto = currentProfile?.photoBase64.orEmpty()
        val currentPolicy = currentProfile?.dmPolicyEnum() ?: DmPolicy.OPEN
        viewModelScope.launch {
            repository.updateUserProfile(
                displayName = displayName,
                handle = handle,
                bio = bio,
                avatarColorHex = avatarColorHex,
                pushToTalkPreferred = pushToTalkPreferred,
                nightModeEnabled = nightModeEnabled,
                invisibleModePreferred = allowedInvisible,
                sex = sex,
                age = age,
                currentStaffTier = staffCapabilities.value.tier,
                currentPhotoBase64 = currentPhoto,
                currentDmPolicy = currentPolicy
            ).onSuccess {
                _snackbarEvents.tryEmit("Profile saved")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not update profile")
            }
        }
    }

    fun setVipProNameColor(colorHex: String) {
        val clean = colorHex.trim().uppercase()
        if (!com.example.data.isAllowedVipProNameColorHex(clean)) {
            _snackbarEvents.tryEmit("Red, Green, and Purple are reserved and cannot be selected.")
            return
        }
        viewModelScope.launch {
            repository.setVipProNameColor(
                colorHex = clean,
                currentStaffTier = staffCapabilities.value.tier
            ).onSuccess {
                _snackbarEvents.tryEmit(
                    if (clean.isEmpty()) "Username color reset to default"
                    else "VIP Pro username color updated!"
                )
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not update username color")
            }
        }
    }

    fun updateProfilePhoto(photoBase64: String) {
        if (_isUpdatingPhoto.value) return
        val currentProfile = (userProfileState.value as? UiState.Success)?.data
        if (!staffCapabilities.value.isAdmin && currentProfile != null) {
            currentProfile.featureRestrictionNotice(RestrictableFeature.EDIT_PROFILE)?.let { notice ->
                _snackbarEvents.tryEmit(notice)
                return
            }
        }
        viewModelScope.launch {
            _isUpdatingPhoto.value = true
            repository.updateUserProfilePhoto(
                photoBase64 = photoBase64,
                currentProfile = effectiveMyProfile(),
                currentStaffTier = staffCapabilities.value.tier
            ).onSuccess {
                _isUpdatingPhoto.value = false
                _snackbarEvents.tryEmit(
                    if (photoBase64.isBlank()) "Profile picture removed" else "Profile picture updated!"
                )
            }.onFailure { err ->
                _isUpdatingPhoto.value = false
                _snackbarEvents.tryEmit(err.message ?: "Could not update profile picture")
            }
        }
    }

    fun createProfilePost(
        text: String,
        imageBase64: String,
        locked: Boolean = false,
        boostToTop: Boolean = false,
        onInsufficientPoints: () -> Unit = {},
        onPosted: () -> Unit = {}
    ) {
        if (_isPublishingPost.value) return
        val caps = staffCapabilities.value
        val currentProfile = (userProfileState.value as? UiState.Success)?.data
        if (!caps.isAdmin && currentProfile != null) {
            if (currentProfile.globallyBanned) {
                _snackbarEvents.tryEmit("Your account is banned from posting updates.")
                return
            }
            if (currentProfile.currentlySuspended()) {
                _snackbarEvents.tryEmit("Suspended for ${currentProfile.remainingSuspensionLabel()}.")
                return
            }
            currentProfile.featureRestrictionNotice(RestrictableFeature.POSTING)?.let { notice ->
                _snackbarEvents.tryEmit(notice)
                return
            }
        }
        if (boostToTop && !caps.isStaff) {
            val currentPoints = currentProfile?.pointsBalance ?: 0L
            if (currentPoints < 5L) {
                _snackbarEvents.tryEmit("Boosting to the top of Discovery costs 5 points (\$5). Buy points in Profile Settings.")
                onInsufficientPoints()
                return
            }
        }
        viewModelScope.launch {
            _isPublishingPost.value = true
            repository.createProfilePost(
                myProfile = effectiveMyProfile(),
                myTier = caps.tier,
                text = text,
                imageBase64 = imageBase64,
                locked = false,
                boostToTop = boostToTop
            ).onSuccess {
                _isPublishingPost.value = false
                _snackbarEvents.tryEmit(
                    when {
                        boostToTop && caps.isStaff -> "Posted & boosted to the top of Discovery for 24h! (Free Staff Perk)"
                        boostToTop -> "Posted & boosted to the top of Discovery for 24h! (-5 pts / \$5)"
                        else -> "Post shared to your profile!"
                    }
                )
                onPosted()
            }.onFailure { err ->
                _isPublishingPost.value = false
                val msg = err.message ?: "Could not publish post"
                if (msg.contains("Weekly Story limit reached", ignoreCase = true)) {
                    com.example.media.UsageQuotaManager.recordAndPromptLimitHit(
                        limitType = UsageLimitType.STORIES_WEEKLY,
                        showPopup = true,
                        customUsed = UserProfile.FREE_MAX_DISCOVERY_PHOTOS_PER_WEEK.toLong(),
                        customLimit = UserProfile.FREE_MAX_DISCOVERY_PHOTOS_PER_WEEK.toLong()
                    )
                }
                _snackbarEvents.tryEmit(msg)
            }
        }
    }

    suspend fun loadStoryVideoChunks(storyId: String): Result<List<ReelChunk>> =
        repository.loadStoryVideoChunks(storyId)

    fun createStory(
        caption: String,
        imageBase64: String,
        backgroundStyleId: String,
        preparedVideo: com.example.media.PreparedReelVideo? = null,
        onPosted: () -> Unit = {}
    ) {
        if (_isPublishingPost.value) return
        val caps = staffCapabilities.value
        val currentProfile = (userProfileState.value as? UiState.Success)?.data
        if (!caps.isAdmin && currentProfile != null) {
            if (currentProfile.globallyBanned) {
                _snackbarEvents.tryEmit("Your account is banned from posting Stories.")
                return
            }
            if (currentProfile.currentlySuspended()) {
                _snackbarEvents.tryEmit("Suspended for ${currentProfile.remainingSuspensionLabel()}.")
                return
            }
            currentProfile.featureRestrictionNotice(RestrictableFeature.POSTING)?.let { notice ->
                _snackbarEvents.tryEmit(notice)
                return
            }
        }
        viewModelScope.launch {
            _isPublishingPost.value = true
            val myEffective = effectiveMyProfile()
            val friendsOnly = currentProfile?.storyFriendsOnly ?: myEffective.storyFriendsOnly
            repository.createStory(
                myProfile = myEffective,
                myTier = caps.tier,
                caption = caption,
                imageBase64 = imageBase64,
                backgroundStyleId = backgroundStyleId,
                friendsOnly = friendsOnly,
                preparedVideo = preparedVideo
            ).onSuccess {
                _isPublishingPost.value = false
                _snackbarEvents.tryEmit(
                    if (friendsOnly) "Friends-only Story shared! Auto-deletes after 24 hours."
                    else "Story shared! Visible in Discovery & Chats for 24 hours."
                )
                onPosted()
            }.onFailure { err ->
                _isPublishingPost.value = false
                val msg = err.message ?: "Could not publish Story"
                if (msg.contains("Weekly Story limit reached", ignoreCase = true)) {
                    com.example.media.UsageQuotaManager.recordAndPromptLimitHit(
                        limitType = UsageLimitType.STORIES_WEEKLY,
                        showPopup = true,
                        customUsed = UserProfile.FREE_MAX_DISCOVERY_PHOTOS_PER_WEEK.toLong(),
                        customLimit = UserProfile.FREE_MAX_DISCOVERY_PHOTOS_PER_WEEK.toLong()
                    )
                }
                _snackbarEvents.tryEmit(msg)
            }
        }
    }

    fun boostProfilePost(
        post: ProfilePost,
        onInsufficientPoints: () -> Unit = {}
    ) {
        if (_isProcessingWallet.value) return
        val caps = staffCapabilities.value
        val currentPoints = (userProfileState.value as? UiState.Success)?.data?.pointsBalance ?: 0L
        if (!caps.isStaff && currentPoints < 5L) {
            _snackbarEvents.tryEmit("You need 5 points (\$5) to boost your post to the top of Discovery.")
            onInsufficientPoints()
            return
        }
        viewModelScope.launch {
            _isProcessingWallet.value = true
            repository.boostProfilePost(
                post = post,
                buyerName = effectiveMyProfile().displayName,
                staffTier = caps.tier
            ).onSuccess {
                _isProcessingWallet.value = false
                _snackbarEvents.tryEmit(
                    if (caps.isStaff) "Boosted to the top of Discovery for 24h! (Free Staff Perk)"
                    else "Boosted to the top of Discovery for 24h! (-5 pts / \$5)"
                )
            }.onFailure { err ->
                _isProcessingWallet.value = false
                _snackbarEvents.tryEmit(err.message ?: "Could not boost post")
            }
        }
    }

    fun observePostComments(postId: String) = repository.observePostComments(postId)

    fun addPostComment(
        post: ProfilePost,
        text: String,
        onSent: () -> Unit = {}
    ) {
        addPostCommentReply(post = post, text = text, replyTo = null, onSent = onSent)
    }

    fun addPostCommentReply(
        post: ProfilePost,
        text: String,
        replyTo: PostComment?,
        onSent: () -> Unit = {}
    ) {
        val caps = staffCapabilities.value
        val currentProfile = (userProfileState.value as? UiState.Success)?.data
        if (!caps.isAdmin && currentProfile != null) {
            if (currentProfile.globallyBanned) {
                _snackbarEvents.tryEmit("Your account is banned from commenting.")
                return
            }
            if (currentProfile.currentlySuspended()) {
                _snackbarEvents.tryEmit("Suspended for ${currentProfile.remainingSuspensionLabel()}.")
                return
            }
        }
        viewModelScope.launch {
            repository.addPostComment(
                post = post,
                myProfile = effectiveMyProfile(),
                myTier = caps.tier,
                text = text,
                replyTo = replyTo
            ).onSuccess {
                onSent()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not post comment")
            }
        }
    }

    fun togglePostCommentReaction(postId: String, commentId: String, emoji: String) {
        viewModelScope.launch {
            repository.togglePostCommentReaction(postId, commentId, emoji)
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not update reaction")
                }
        }
    }

    fun reportProfileContent(
        post: ProfilePost,
        contentTypeLabel: String,
        category: ReportCategory,
        extraDetails: String,
        comment: PostComment? = null,
        onReported: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.reportProfileContent(
                post = post,
                contentTypeLabel = contentTypeLabel,
                reporterName = effectiveMyProfile().displayName,
                category = category,
                extraDetails = extraDetails,
                comment = comment
            ).onSuccess {
                _snackbarEvents.tryEmit("$contentTypeLabel reported to moderators.")
                onReported()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not submit report")
            }
        }
    }

    fun deletePostComment(postId: String, commentId: String) {
        viewModelScope.launch {
            repository.deletePostComment(postId, commentId)
                .onSuccess { _snackbarEvents.tryEmit("Comment deleted") }
                .onFailure { err -> _snackbarEvents.tryEmit(err.message ?: "Could not delete comment") }
        }
    }

    fun editPostComment(
        postId: String,
        comment: PostComment,
        newText: String,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.editPostComment(postId, comment, newText)
                .onSuccess {
                    _snackbarEvents.tryEmit("Comment updated")
                    onSaved()
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not edit comment")
                }
        }
    }

    fun shareProfilePostToFeed(
        post: ProfilePost,
        note: String = "",
        onShared: () -> Unit = {}
    ) {
        if (post.locked) {
            _snackbarEvents.tryEmit("Locked pictures cannot be shared.")
            return
        }
        val caps = staffCapabilities.value
        val currentProfile = (userProfileState.value as? UiState.Success)?.data
        if (!caps.isAdmin && currentProfile != null) {
            if (currentProfile.globallyBanned) {
                _snackbarEvents.tryEmit("Your account is banned from sharing posts.")
                return
            }
            if (currentProfile.currentlySuspended()) {
                _snackbarEvents.tryEmit("Suspended for ${currentProfile.remainingSuspensionLabel()}.")
                return
            }
        }
        viewModelScope.launch {
            repository.shareProfilePostToFeed(
                originalPost = post,
                myProfile = effectiveMyProfile(),
                myTier = caps.tier,
                note = note
            ).onSuccess {
                _snackbarEvents.tryEmit("Shared ${post.authorName}'s post to your profile & Discovery!")
                onShared()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not share post")
            }
        }
    }

    fun recordExternalPostShare(post: ProfilePost) {
        if (post.locked) {
            _snackbarEvents.tryEmit("Locked pictures cannot be shared.")
            return
        }
        viewModelScope.launch {
            repository.recordExternalPostShare(post)
        }
    }

    fun buyPoints(
        pointsToBuy: Long,
        playOrderId: String = "",
        playProductId: String = ""
    ) {
        if (_isProcessingWallet.value) return
        viewModelScope.launch {
            _isProcessingWallet.value = true
            repository.buyPoints(
                pointsToBuy = pointsToBuy,
                buyerName = effectiveMyProfile().displayName,
                playOrderId = playOrderId,
                playProductId = playProductId
            ).onSuccess {
                _isProcessingWallet.value = false
                _snackbarEvents.tryEmit("Google Play purchase complete! Added $pointsToBuy points (${formatUsdCents(pointsToBuy * 100L)}) to your wallet.")
            }.onFailure { err ->
                _isProcessingWallet.value = false
                _snackbarEvents.tryEmit(err.message ?: "Could not complete points purchase")
            }
        }
    }

    fun verifyAge18Plus(
        birthYear: Int,
        verificationSource: String = "Google Account",
        onVerified: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.verifyUserAge18Plus(birthYear)
                .onSuccess {
                    _snackbarEvents.tryEmit("18+ age verified via $verificationSource!")
                    onVerified()
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Age verification failed")
                }
        }
    }

    fun unlockProfilePost(
        post: ProfilePost,
        onInsufficientPoints: () -> Unit = {}
    ) {
        if (_isProcessingWallet.value) return
        if (!effectiveMyProfile().isAdult18Plus()) {
            _snackbarEvents.tryEmit("You must verify that you are 18+ to view or unlock locked photos.")
            return
        }
        val currentPoints = (userProfileState.value as? UiState.Success)?.data?.pointsBalance ?: 0L
        if (currentPoints < 2L) {
            _snackbarEvents.tryEmit("You need 2 points (\$2) to unlock this photo. Buy points in Profile Settings.")
            onInsufficientPoints()
            return
        }
        viewModelScope.launch {
            _isProcessingWallet.value = true
            repository.unlockProfilePost(
                post = post,
                buyerName = effectiveMyProfile().displayName
            ).onSuccess {
                _isProcessingWallet.value = false
                _snackbarEvents.tryEmit("Photo unlocked for 2 points! (${post.authorName} earned +1 usable point)")
            }.onFailure { err ->
                _isProcessingWallet.value = false
                _snackbarEvents.tryEmit(err.message ?: "Could not unlock photo")
            }
        }
    }

    fun subscribeToCreator(creatorId: String, creatorName: String) {
        if (_isProcessingWallet.value) return
        if (!effectiveMyProfile().isAdult18Plus()) {
            _snackbarEvents.tryEmit("You must verify that you are 18+ to subscribe to locked photos.")
            return
        }
        viewModelScope.launch {
            _isProcessingWallet.value = true
            repository.subscribeToCreator(
                creatorId = creatorId,
                creatorName = creatorName,
                buyerName = effectiveMyProfile().displayName
            ).onSuccess {
                _isProcessingWallet.value = false
                _snackbarEvents.tryEmit("Subscribed to $creatorName for \$15/month — all locked photos unlocked! ($creatorName earned +8 usable points)")
            }.onFailure { err ->
                _isProcessingWallet.value = false
                _snackbarEvents.tryEmit(err.message ?: "Could not activate subscription")
            }
        }
    }

    fun toggleLikePost(post: ProfilePost) {
        viewModelScope.launch {
            repository.toggleLikeProfilePost(post)
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not update like")
                }
        }
    }

    fun togglePostReaction(post: ProfilePost, emoji: String) {
        viewModelScope.launch {
            repository.toggleProfilePostReaction(post, emoji)
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not update reaction")
                }
        }
    }

    fun deleteProfilePost(post: ProfilePost) {
        viewModelScope.launch {
            repository.deleteProfilePost(post)
                .onSuccess {
                    _snackbarEvents.tryEmit(if (post.isStory()) "Story deleted" else "Post deleted")
                }
                .onFailure { err -> _snackbarEvents.tryEmit(err.message ?: "Could not delete post") }
        }
    }

    fun updateProfilePost(
        post: ProfilePost,
        newText: String,
        newImageBase64: String? = null,
        onUpdated: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.updateProfilePost(
                post = post,
                newText = newText,
                newImageBase64 = newImageBase64
            ).onSuccess {
                _snackbarEvents.tryEmit(if (post.isStory()) "Story updated" else "Post updated")
                onUpdated()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not update post")
            }
        }
    }

    fun toggleInvisiblePreference(enabled: Boolean) {
        if (enabled && !staffCapabilities.value.effectiveCanEnterInvisible) {
            _snackbarEvents.tryEmit("Invisible entry requires Admin authorization.")
            return
        }
        viewModelScope.launch {
            repository.setInvisibleModePreferred(enabled)
                .onSuccess {
                    _snackbarEvents.tryEmit(
                        if (enabled) "Ghost Entry ON — you will enter rooms invisibly"
                        else "Ghost Entry OFF — you will enter rooms visibly"
                    )
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not update Ghost Entry")
                }
        }
    }

    // --- ADMIN STAFF (APP ADMIN & SUPPORT), USER & ALERT MANAGEMENT ---

    fun addStaffInvite(
        email: String,
        displayName: String,
        staffTier: StaffTier,
        canEnterInvisible: Boolean
    ) {
        viewModelScope.launch {
            repository.addStaffInviteByEmail(
                email = email,
                displayName = displayName,
                staffTier = staffTier,
                canEnterInvisible = canEnterInvisible,
                adminName = currentActorName()
            ).onSuccess {
                val roleLabel = if (staffTier == StaffTier.ADMIN) "App Admin" else "Support Staff"
                _snackbarEvents.tryEmit("$roleLabel invite added for $email")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not add staff invite")
            }
        }
    }

    fun toggleSupportInviteInvisible(inviteId: String, allow: Boolean) {
        viewModelScope.launch {
            repository.updateSupportInviteInvisible(inviteId, allow)
                .onSuccess {
                    _snackbarEvents.tryEmit(
                        if (allow) "Invisible entry enabled for invite"
                        else "Invisible entry disabled for invite"
                    )
                }
                .onFailure { err -> _snackbarEvents.tryEmit(err.message ?: "Update failed") }
        }
    }

    fun removeSupportInvite(inviteId: String) {
        viewModelScope.launch {
            repository.removeSupportInvite(inviteId)
                .onSuccess { _snackbarEvents.tryEmit("Staff invitation removed") }
                .onFailure { err -> _snackbarEvents.tryEmit(err.message ?: "Could not remove invite") }
        }
    }

    fun toggleSupportRoleInvisible(targetUserId: String, displayName: String, allow: Boolean) {
        viewModelScope.launch {
            repository.updateSupportInvisiblePermission(targetUserId, allow)
                .onSuccess {
                    _snackbarEvents.tryEmit(
                        if (allow) "Allowed $displayName to enter rooms invisibly"
                        else "Revoked invisible entry for $displayName"
                    )
                }
                .onFailure { err -> _snackbarEvents.tryEmit(err.message ?: "Update failed") }
        }
    }

    fun setUserStaffTier(
        targetUserId: String,
        targetName: String,
        tier: StaffTier,
        canEnterInvisible: Boolean
    ) {
        viewModelScope.launch {
            repository.setUserStaffRole(
                targetUserId = targetUserId,
                targetName = targetName,
                targetEmail = "",
                tier = tier,
                canEnterInvisible = canEnterInvisible,
                adminName = currentActorName()
            ).onSuccess {
                val msg = when (tier) {
                    StaffTier.ADMIN -> "$targetName is now an App Administrator"
                    StaffTier.SUPPORT -> "$targetName is now Support Staff"
                    StaffTier.USER -> "Removed staff privileges from $targetName"
                }
                _snackbarEvents.tryEmit(msg)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not update staff role")
            }
        }
    }

    fun isCurrentUserAppOwner(): Boolean = repository.isCurrentUserAppOwner()

    fun reportAppOwnerProtectionAttempt(ownerUserId: String, attemptedAction: String) {
        _snackbarEvents.tryEmit(
            "Protected: The App Owner cannot be removed as admin or edited. The App Owner has been notified."
        )
        if (isCurrentUserAppOwner()) return
        val actorName = currentActorName()
        val actorTier = realStaffCapabilities.value.tier.let {
            if (it.isStaff()) it else staffCapabilities.value.tier
        }
        viewModelScope.launch {
            repository.reportAttemptToModifyAppOwner(
                ownerUserId = ownerUserId,
                attemptedAction = attemptedAction,
                actorName = actorName,
                actorTier = actorTier
            )
        }
    }

    fun registerDeviceId(deviceHash: String) {
        if (deviceHash.isBlank()) return
        viewModelScope.launch(vmExceptionHandler) {
            runCatching { repository.recordUserDeviceId(deviceHash) }
        }
    }

    fun observeBannedDevice(deviceHash: String): Flow<BannedDevice?> =
        repository.observeBannedDevice(deviceHash)
            .catch { emit(null) }

    fun syncSelfDeviceBanIfGloballyBanned(deviceHash: String) {
        if (deviceHash.isBlank()) return
        val profile = (realUserProfileState.value as? UiState.Success)?.data ?: return
        if (!profile.globallyBanned) return
        viewModelScope.launch(vmExceptionHandler) {
            runCatching {
                repository.registerSelfDeviceBanIfGloballyBanned(
                    deviceHash = deviceHash,
                    displayName = profile.displayName,
                    reason = profile.suspensionReason
                )
            }
        }
    }

    fun syncReportedDeviceFlagIfNeeded(deviceHash: String, reportCount: Int) {
        if (deviceHash.length < 16 || reportCount <= 0) return
        if (realStaffCapabilities.value.isAdmin) return
        val profile = (realUserProfileState.value as? UiState.Success)?.data
        val name = profile?.displayName?.ifBlank { currentActorName() } ?: currentActorName()
        viewModelScope.launch(vmExceptionHandler) {
            runCatching {
                repository.syncReportedDeviceFlagForCurrentUser(
                    deviceHash = deviceHash,
                    displayName = name,
                    reportCount = reportCount
                )
            }
        }
    }

    fun flagReturningUserOnReportedDevice(
        deviceHash: String,
        existingRecord: BannedDevice
    ) {
        if (deviceHash.length < 16 || realStaffCapabilities.value.isStaff) return
        val profile = (realUserProfileState.value as? UiState.Success)?.data
        val name = profile?.displayName?.ifBlank { currentActorName() } ?: currentActorName()
        viewModelScope.launch(vmExceptionHandler) {
            runCatching {
                repository.flagReturningUserOnReportedDevice(
                    deviceHash = deviceHash,
                    returningUserName = name,
                    existingRecord = existingRecord
                )
            }
        }
    }

    fun deleteOwnAccount(
        deviceHash: String,
        onCompleted: (hadReports: Boolean) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val profile = (realUserProfileState.value as? UiState.Success)?.data
        val name = profile?.displayName?.ifBlank { currentActorName() } ?: currentActorName()
        val handle = profile?.handle.orEmpty()
        viewModelScope.launch {
            repository.deleteOwnAccount(
                deviceHash = deviceHash,
                displayName = name,
                handle = handle
            ).onSuccess { hadReports ->
                onCompleted(hadReports)
            }.onFailure { err ->
                val msg = err.message ?: "Could not delete account right now."
                _snackbarEvents.tryEmit(msg)
                onError(msg)
            }
        }
    }

    fun adminResolveDeletedAccountFile(
        targetUserId: String,
        targetName: String,
        deviceHash: String,
        keepFile: Boolean
    ) {
        if (!staffCapabilities.value.isAdmin) {
            _snackbarEvents.tryEmit("Only App Administrators can resolve deleted account report files.")
            return
        }
        val actorName = currentActorName()
        viewModelScope.launch {
            repository.adminResolveDeletedAccountFile(
                targetUserId = targetUserId,
                deviceHash = deviceHash,
                keepFile = keepFile,
                actorName = actorName
            ).onSuccess {
                _snackbarEvents.tryEmit(
                    if (keepFile) {
                        "Kept deleted account report file for $targetName on record."
                    } else {
                        "Permanently deleted report file for $targetName."
                    }
                )
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not resolve deleted account file.")
            }
        }
    }

    fun staffGrantFlaggedDeviceAccess(
        deviceHash: String,
        returningUserName: String,
        note: String = ""
    ) {
        if (!staffCapabilities.value.isStaff) {
            _snackbarEvents.tryEmit("Only Support Staff or App Admins can review flagged devices.")
            return
        }
        val actorName = currentActorName()
        viewModelScope.launch {
            repository.staffGrantFlaggedDeviceAccess(
                deviceHash = deviceHash,
                actorName = actorName,
                note = note
            ).onSuccess {
                _snackbarEvents.tryEmit("Access granted to $returningUserName.")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not grant access.")
            }
        }
    }

    fun staffMarkFlaggedDeviceRestricted(
        deviceHash: String,
        returningUserName: String,
        note: String = ""
    ) {
        if (!staffCapabilities.value.isStaff) return
        val actorName = currentActorName()
        viewModelScope.launch {
            repository.staffMarkFlaggedDeviceRestricted(
                deviceHash = deviceHash,
                actorName = actorName,
                note = note
            ).onSuccess {
                _snackbarEvents.tryEmit("Applied feature restrictions and lifted full hold for $returningUserName.")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not update flagged device status.")
            }
        }
    }

    fun staffBanFlaggedReturningUser(
        deviceHash: String,
        targetUserId: String,
        targetName: String,
        reason: String
    ) {
        val caps = staffCapabilities.value
        if (!caps.isStaff) {
            _snackbarEvents.tryEmit("Only Support Staff or App Admins can ban flagged devices.")
            return
        }
        val actorName = currentActorName()
        viewModelScope.launch {
            repository.staffBanFlaggedReturningUser(
                deviceHash = deviceHash,
                targetUserId = targetUserId,
                targetName = targetName,
                actorTier = caps.tier,
                actorName = actorName,
                reason = reason
            ).onSuccess {
                _snackbarEvents.tryEmit("Banned $targetName and permanently blocked their device.")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not ban returning user.")
            }
        }
    }

    suspend fun fetchUserProfileOnce(targetUserId: String): UserProfile? =
        repository.fetchUserProfileOnce(targetUserId).getOrNull()

    suspend fun fetchProfilePostById(postId: String): ProfilePost? {
        if (postId.isBlank()) return null
        val fromMyPosts = (myPostsState.value as? UiState.Success)?.data.orEmpty()
            .firstOrNull { it.id == postId }
        if (fromMyPosts != null) return fromMyPosts
        val fromStories = activeStoriesState.value.firstOrNull { it.id == postId }
        if (fromStories != null) return fromStories
        val fromRecent = (recentPostsState.value as? UiState.Success)?.data.orEmpty()
            .firstOrNull { it.id == postId }
        if (fromRecent != null) return fromRecent
        return repository.fetchProfilePostById(postId).getOrNull()
    }

    suspend fun fetchRecentPostsForUser(
        targetUserId: String,
        limit: Int = 3
    ): List<ProfilePost> {
        if (targetUserId.isBlank()) return emptyList()
        val fetched = repository.fetchRecentPostsByUser(targetUserId, limit = limit)
        if (fetched.isNotEmpty()) return fetched
        val cachedPool = if (targetUserId == currentUserId) {
            (myPostsState.value as? UiState.Success)?.data.orEmpty()
        } else {
            (recentPostsState.value as? UiState.Success)?.data.orEmpty()
        }
        return cachedPool
            .filter { it.authorId == targetUserId && !it.isStory() }
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            .take(limit)
    }

    suspend fun fetchPhotoPostsForUser(
        targetUserId: String,
        limit: Int = 100
    ): List<ProfilePost> {
        if (targetUserId.isBlank()) return emptyList()
        val fetched = repository.fetchPhotoPostsByUser(targetUserId, limit = limit)
        if (fetched.isNotEmpty()) return fetched
        val cachedPool = if (targetUserId == currentUserId) {
            (myPostsState.value as? UiState.Success)?.data.orEmpty()
        } else {
            (recentPostsState.value as? UiState.Success)?.data.orEmpty()
        }
        return cachedPool
            .filter { it.authorId == targetUserId && !it.isStory() && it.imageBase64.isNotBlank() }
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            .take(limit)
    }

    fun updateUserFeatureRestrictions(
        targetUserId: String,
        targetName: String,
        disabledFeatures: List<String>?,
        featureSuspensions: Map<String, Long>,
        reason: String,
        onSaved: () -> Unit = {}
    ) {
        val caps = staffCapabilities.value
        if (!caps.isStaff) {
            _snackbarEvents.tryEmit("Only Support Staff or App Admins can manage feature restrictions.")
            return
        }
        viewModelScope.launch {
            repository.updateUserFeatureRestrictions(
                targetUserId = targetUserId,
                actorTier = caps.tier,
                disabledFeatures = if (caps.isAdmin) disabledFeatures else null,
                featureSuspensions = featureSuspensions,
                reason = reason
            ).onSuccess {
                val summary = if (caps.isAdmin) {
                    "Updated feature restrictions for $targetName"
                } else {
                    "Updated timed feature suspensions for $targetName"
                }
                _snackbarEvents.tryEmit(summary)
                onSaved()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not update feature restrictions")
            }
        }
    }

    fun liftPttSuspension(
        targetUserId: String,
        targetName: String,
        onCompleted: () -> Unit = {}
    ) {
        val caps = staffCapabilities.value
        if (!caps.isStaff) {
            _snackbarEvents.tryEmit("Only Support Staff or App Admins can lift PTT Live suspensions.")
            return
        }
        viewModelScope.launch {
            repository.liftPttSuspension(
                targetUserId = targetUserId,
                actorTier = caps.tier
            ).onSuccess {
                _snackbarEvents.tryEmit("Lifted PTT Live suspension for $targetName.")
                onCompleted()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not lift PTT Live suspension.")
            }
        }
    }

    fun suspendUserPtt24h(
        targetUserId: String,
        targetName: String,
        reason: String = "Suspended from PTT Live for 24 hours by staff.",
        onCompleted: () -> Unit = {}
    ) {
        val caps = staffCapabilities.value
        if (!caps.isStaff) {
            _snackbarEvents.tryEmit("Only Support Staff or App Admins can suspend PTT Live.")
            return
        }
        viewModelScope.launch {
            repository.suspendUserPttFeature(
                targetUserId = targetUserId,
                actorTier = caps.tier,
                durationMillis = 24L * 60L * 60L * 1000L,
                reason = reason
            ).onSuccess {
                _snackbarEvents.tryEmit("Suspended $targetName from PTT Live for 24 hours.")
                onCompleted()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not suspend PTT Live.")
            }
        }
    }

    fun setUserMessagingDisabled(targetUserId: String, targetName: String, disabled: Boolean) {
        val caps = staffCapabilities.value
        if (!caps.isStaff) {
            _snackbarEvents.tryEmit("Only Support Staff or App Admins can disable or enable messaging.")
            return
        }
        viewModelScope.launch {
            repository.setUserMessagingDisabled(
                targetUserId = targetUserId,
                disabled = disabled,
                actorTier = caps.tier
            )
                .onSuccess {
                    _snackbarEvents.tryEmit(
                        if (disabled) "Messaging disabled for $targetName"
                        else "Messaging re-enabled for $targetName"
                    )
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not update messaging setting")
                }
        }
    }

    fun adminEditUser(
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
        pointsBalance: Long? = null,
        proLifetime: Boolean? = null,
        disableMessaging: Boolean = false,
        perkEdits: AdminUserPerkEdits = AdminUserPerkEdits()
    ) {
        viewModelScope.launch {
            repository.adminEditUserProfileAndRestrictions(
                targetUserId = targetUserId,
                displayName = displayName,
                handle = handle,
                bio = bio,
                globallyBanned = globallyBanned,
                disableCreateRoom = disableCreateRoom,
                disableEnterRoom = disableEnterRoom,
                disableMic = disableMic,
                disableVideo = disableVideo,
                suspendedUntilMillis = suspendedUntilMillis,
                suspensionReason = suspensionReason,
                actorName = currentActorName(),
                pointsBalance = pointsBalance,
                proLifetime = proLifetime,
                disableMessaging = disableMessaging,
                perkEdits = perkEdits
            ).onSuccess {
                _snackbarEvents.tryEmit("Saved changes for $displayName")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not update user")
            }
        }
    }

    fun suspendUser(targetUserId: String, targetName: String, durationMinutes: Long, reason: String) {
        viewModelScope.launch {
            repository.suspendUserForMinutes(
                targetUserId = targetUserId,
                targetName = targetName,
                actorName = currentActorName(),
                actorTier = staffCapabilities.value.tier,
                durationMinutes = durationMinutes,
                reason = reason,
                room = null
            ).onSuccess {
                _snackbarEvents.tryEmit("Suspended $targetName for ${durationMinutes}m")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not suspend user")
            }
        }
    }

    fun sendDirectAlert(
        targetUserId: String,
        targetName: String,
        title: String,
        message: String,
        severity: AlertSeverity
    ) {
        viewModelScope.launch {
            repository.sendUserAlert(
                targetUserId = targetUserId,
                targetName = targetName,
                senderName = currentActorName(),
                senderTier = staffCapabilities.value.tier,
                roomId = "",
                title = title,
                message = message,
                severity = severity
            ).onSuccess {
                _snackbarEvents.tryEmit("Alert sent to $targetName")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not send alert")
            }
        }
    }

    fun adminEditAlert(
        alertId: String,
        title: String,
        message: String,
        severity: AlertSeverity,
        reopenForUser: Boolean
    ) {
        viewModelScope.launch {
            repository.adminEditAlert(
                alertId = alertId,
                title = title,
                message = message,
                severity = severity,
                reopenForUser = reopenForUser
            ).onSuccess {
                _snackbarEvents.tryEmit("Alert updated")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not edit alert")
            }
        }
    }

    fun adminDeleteAlert(alertId: String) {
        viewModelScope.launch {
            repository.adminDeleteAlert(alertId)
                .onSuccess { _snackbarEvents.tryEmit("Alert deleted") }
                .onFailure { err -> _snackbarEvents.tryEmit(err.message ?: "Could not delete alert") }
        }
    }

    fun acknowledgeAlert(alertId: String) {
        viewModelScope.launch {
            repository.acknowledgeAlert(alertId)
                .onFailure { err -> _snackbarEvents.tryEmit(err.message ?: "Could not acknowledge alert") }
        }
    }

    fun blockContact(
        targetUserId: String,
        targetName: String,
        onBlocked: () -> Unit = {}
    ) {
        val currentBlocked = (userProfileState.value as? UiState.Success)?.data?.blockedUserIds.orEmpty()
        viewModelScope.launch {
            repository.setUserBlocked(
                targetUserId = targetUserId,
                block = true,
                currentBlocked = currentBlocked
            ).onSuccess {
                _snackbarEvents.tryEmit("Blocked $targetName — removed from friends & stopped incoming messages")
                onBlocked()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not block user")
            }
        }
    }

    fun sendQuickReplyToThread(
        thread: DirectThread,
        replyText: String,
        onSent: () -> Unit = {}
    ) {
        val clean = replyText.trim()
        if (clean.isEmpty()) return
        val me = effectiveMyProfile()
        val realTier = staffCapabilities.value.tier
        viewModelScope.launch {
            repository.sendDirectMessage(
                thread = thread,
                senderName = me.effectiveDisplayName(),
                senderTier = realTier,
                text = clean,
                displayedSenderTier = me.displayedStaffTier(realTier)
            ).onSuccess {
                _snackbarEvents.tryEmit("Quick reply sent to ${thread.displayTitle(currentUserId)}")
                onSent()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not send quick reply")
            }
        }
    }

    fun sendQuickStoryReplyToAuthor(
        authorUserId: String,
        authorName: String,
        authorColorHex: String,
        authorTier: StaffTier,
        storyCaptionSnippet: String,
        replyText: String,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        val cleanReply = replyText.trim()
        if (cleanReply.isEmpty() || authorUserId.isBlank() || authorUserId == currentUserId) {
            onResult(false, null)
            return
        }
        val me = effectiveMyProfile()
        val realTier = staffCapabilities.value.tier
        val snippet = storyCaptionSnippet.replace(Regex("\\s+"), " ").trim().take(48)
        val formattedText = if (snippet.isNotBlank()) {
            "↩ Story (\"$snippet\"): $cleanReply"
        } else {
            "↩ Replied to your Story: $cleanReply"
        }.take(DirectMessage.maxMessageLengthFor(realTier))

        viewModelScope.launch {
            val existingThread = (directThreadsState.value as? UiState.Success)?.data
                ?.firstOrNull { !it.isGroup && !it.voxOfficial && it.otherUserId(currentUserId) == authorUserId }
            val resolvedThread = existingThread ?: run {
                val openRes = repository.openOrCreateDirectThread(
                    myProfile = me,
                    myTier = realTier,
                    otherUserId = authorUserId,
                    otherName = authorName,
                    otherColorHex = authorColorHex,
                    otherTier = authorTier
                )
                val threadId = openRes.getOrElse { err ->
                    val msg = err.message ?: "Could not open chat with $authorName"
                    _snackbarEvents.tryEmit(msg)
                    onResult(false, msg)
                    return@launch
                }
                val meFirst = currentUserId <= authorUserId
                DirectThread(
                    id = threadId,
                    participantIds = if (meFirst) listOf(currentUserId, authorUserId) else listOf(authorUserId, currentUserId),
                    isGroup = false,
                    userAId = if (meFirst) currentUserId else authorUserId,
                    userAName = if (meFirst) me.effectiveDisplayName() else authorName,
                    userBId = if (meFirst) authorUserId else currentUserId,
                    userBName = if (meFirst) authorName else me.effectiveDisplayName()
                )
            }
            repository.sendDirectMessage(
                thread = resolvedThread,
                senderName = me.effectiveDisplayName(),
                senderTier = realTier,
                text = formattedText,
                displayedSenderTier = me.displayedStaffTier(realTier)
            ).onSuccess {
                _snackbarEvents.tryEmit("Story reply sent to $authorName")
                onResult(true, null)
            }.onFailure { err ->
                val msg = err.message ?: "Could not send story reply"
                _snackbarEvents.tryEmit(msg)
                onResult(false, msg)
            }
        }
    }

    fun markDirectThreadRead(
        thread: DirectThread,
        sendReadReceipt: Boolean = true
    ) {
        if (thread.id.isBlank()) return
        viewModelScope.launch {
            repository.markDirectThreadRead(thread, sendReadReceipt = sendReadReceipt)
        }
    }

    fun sendFriendAttentionAlert(
        context: android.content.Context,
        thread: DirectThread,
        onAlertSent: () -> Unit = {}
    ) {
        val remainSec = com.example.notifications.DirectMessageNotificationPrefs
            .remainingAlertCooldownSeconds(context, currentUserId)
        if (remainSec > 0) {
            val mins = remainSec / 60
            val secs = remainSec % 60
            val waitLabel = if (mins > 0) "${mins}m ${secs}s" else "${secs}s"
            _snackbarEvents.tryEmit("You can only send 1 attention alert every 5 minutes. Wait $waitLabel.")
            return
        }
        viewModelScope.launch {
            repository.sendFriendAttentionAlert(
                thread = thread,
                senderName = effectiveMyProfile().displayName
            ).onSuccess {
                com.example.notifications.DirectMessageNotificationPrefs.recordAlertSentNow(
                    context = context,
                    uid = currentUserId
                )
                val targetName = thread.otherName(currentUserId).ifBlank { "your friend" }
                _snackbarEvents.tryEmit("Sent ring & vibrate attention alert to $targetName!")
                onAlertSent()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not send attention alert")
            }
        }
    }

    fun updateAppConfig(
        bannerTitle: String,
        bannerMessage: String,
        bannerEnabled: Boolean,
        trialLoginsEnabled: Boolean,
        hiddenTabs: List<String> = appConfigState.value.hiddenTabs
    ) {
        if (!staffCapabilities.value.isAdmin) {
            _snackbarEvents.tryEmit("Only Administrators can update app configuration.")
            return
        }
        val currentCfg = appConfigState.value
        viewModelScope.launch {
            repository.updateAppConfig(
                bannerTitle = bannerTitle,
                bannerMessage = bannerMessage,
                bannerEnabled = bannerEnabled,
                trialLoginsEnabled = trialLoginsEnabled,
                hiddenTabs = hiddenTabs,
                adminName = currentActorName(),
                globalVipProUntilMillis = currentCfg.globalVipProUntilMillis,
                globalVipProGrantedHours = currentCfg.globalVipProGrantedHours,
                globalVipProGrantedByName = currentCfg.globalVipProGrantedByName,
                globalVipProNote = currentCfg.globalVipProNote
            ).onSuccess {
                _snackbarEvents.tryEmit("Saved app configuration settings")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not update app settings")
            }
        }
    }

    fun grantGlobalVipProToAllUsers(
        hours: Int,
        note: String = ""
    ) {
        if (!staffCapabilities.value.isAdmin) {
            _snackbarEvents.tryEmit("Only Administrators can grant VIP Pro perks to all users.")
            return
        }
        if (hours !in 1..8760) {
            _snackbarEvents.tryEmit("Enter a duration between 1 and 8,760 hours.")
            return
        }
        val currentCfg = appConfigState.value
        viewModelScope.launch {
            repository.grantGlobalVipProEvent(
                currentConfig = currentCfg,
                hours = hours,
                note = note,
                adminName = currentActorName()
            ).onSuccess {
                val label = if (hours == 1) "1 hour" else "$hours hours"
                _snackbarEvents.tryEmit("VIP Pro (All Perks) unlocked for ALL users for $label!")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not grant global VIP Pro perks")
            }
        }
    }

    fun endGlobalVipProForAllUsers() {
        if (!staffCapabilities.value.isAdmin) {
            _snackbarEvents.tryEmit("Only Administrators can end the VIP Pro giveaway.")
            return
        }
        val currentCfg = appConfigState.value
        viewModelScope.launch {
            repository.endGlobalVipProEvent(
                currentConfig = currentCfg,
                adminName = currentActorName()
            ).onSuccess {
                _snackbarEvents.tryEmit("Global VIP Pro giveaway ended — users reverted to their previous tiers.")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not end global VIP Pro giveaway")
            }
        }
    }

    fun sendUserToRoom(
        targetUserId: String,
        targetName: String,
        targetRoom: ChatRoom,
        fromRoomId: String = "",
        reason: String = ""
    ) {
        if (!staffCapabilities.value.isStaff) {
            _snackbarEvents.tryEmit("Only Staff and Administrators can move users between rooms.")
            return
        }
        viewModelScope.launch {
            repository.sendUserToRoom(
                targetUserId = targetUserId,
                targetRoomId = targetRoom.id,
                targetRoomTitle = targetRoom.displayTitle(),
                fromRoomId = fromRoomId,
                adminName = currentActorName(),
                reason = reason
            ).onSuccess {
                _snackbarEvents.tryEmit("Sent $targetName to \"${targetRoom.displayTitle()}\"")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not transfer user to room")
            }
        }
    }

    fun consumeRoomTransfer() {
        viewModelScope.launch {
            repository.consumeRoomTransfer(currentUserId)
        }
    }

    fun unblockUser(
        targetUserId: String,
        targetName: String = "User"
    ) {
        val currentBlocked = (userProfileState.value as? UiState.Success)?.data?.blockedUserIds.orEmpty()
        viewModelScope.launch {
            repository.setUserBlocked(
                targetUserId = targetUserId,
                block = false,
                currentBlocked = currentBlocked
            ).onSuccess {
                _snackbarEvents.tryEmit("Unblocked $targetName — messaging enabled again")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not unblock user")
            }
        }
    }

    fun resolveReport(
        reportId: String,
        status: ReportStatus,
        note: String,
        onFinished: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.resolveSafetyReport(
                reportId = reportId,
                newStatus = status,
                resolutionNote = note
            ).onSuccess {
                _snackbarEvents.tryEmit("Report marked as ${status.label}")
                onFinished(true)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not update report")
                onFinished(false)
            }
        }
    }

    // --- SUPPORT TICKETS ---

    fun createSupportTicket(
        category: SupportTicketCategory,
        subject: String,
        details: String,
        assignedStaffId: String = "",
        assignedStaffName: String = "",
        onCreated: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.createSupportTicket(
                requesterName = effectiveMyProfile().displayName,
                category = category,
                subject = subject,
                details = details,
                assignedStaffId = assignedStaffId,
                assignedStaffName = assignedStaffName,
                requesterTier = realStaffCapabilities.value.tier
            ).onSuccess {
                _snackbarEvents.tryEmit("Support ticket submitted! Our Admin & Support team has been notified.")
                onCreated()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not submit support ticket")
            }
        }
    }

    fun submitSuspensionReviewAppeal(
        suspensionKey: String,
        suspensionReason: String,
        reviewMessage: String,
        onFinished: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            val profileName = (realUserProfileState.value as? UiState.Success)?.data?.displayName
                ?.trim()?.ifBlank { effectiveMyProfile().displayName }
                ?: effectiveMyProfile().displayName
            repository.submitSuspensionReviewAppeal(
                requesterName = profileName,
                requesterTier = realStaffCapabilities.value.tier,
                suspensionKey = suspensionKey,
                suspensionReason = suspensionReason,
                reviewMessage = reviewMessage
            ).onSuccess {
                val msg = "Review message submitted to VOX Staff & Admin."
                _snackbarEvents.tryEmit(msg)
                onFinished(true, msg)
            }.onFailure { err ->
                val msg = err.message ?: "Could not submit review message"
                _snackbarEvents.tryEmit(msg)
                onFinished(false, msg)
            }
        }
    }

    fun adminRemoveUserSuspension(
        targetUserId: String,
        targetName: String,
        onRemoved: () -> Unit = {}
    ) {
        if (!realStaffCapabilities.value.isAdmin) {
            _snackbarEvents.tryEmit("Only Administrators can remove account suspensions.")
            return
        }
        viewModelScope.launch {
            repository.adminRemoveUserSuspension(
                targetUserId = targetUserId,
                targetName = targetName,
                actorName = currentActorName()
            ).onSuccess {
                _snackbarEvents.tryEmit("Suspension removed for $targetName.")
                onRemoved()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not remove suspension")
            }
        }
    }

    fun respondToSupportTicket(
        ticketId: String,
        status: SupportTicketStatus,
        staffResponse: String,
        onUpdated: () -> Unit = {}
    ) {
        if (!staffCapabilities.value.isStaff) {
            _snackbarEvents.tryEmit("Only Admin or Support staff can respond to tickets.")
            return
        }
        viewModelScope.launch {
            repository.respondToSupportTicket(
                ticketId = ticketId,
                status = status,
                staffResponse = staffResponse,
                staffName = currentActorName()
            ).onSuccess {
                _snackbarEvents.tryEmit("Ticket updated (${status.label})")
                onUpdated()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not update support ticket")
            }
        }
    }

    fun closeMySupportTicket(ticketId: String) {
        viewModelScope.launch {
            repository.closeMySupportTicket(ticketId)
                .onSuccess { _snackbarEvents.tryEmit("Support ticket marked as resolved") }
                .onFailure { err -> _snackbarEvents.tryEmit(err.message ?: "Could not close ticket") }
        }
    }

    fun editSupportTicket(
        ticketId: String,
        category: SupportTicketCategory,
        subject: String,
        details: String,
        onUpdated: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.editSupportTicket(
                ticketId = ticketId,
                category = category,
                subject = subject,
                details = details
            ).onSuccess {
                _snackbarEvents.tryEmit("Support ticket updated")
                onUpdated()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not edit support ticket")
            }
        }
    }

    fun deleteSupportTicket(
        ticket: SupportTicket,
        onDeleted: () -> Unit = {}
    ) {
        val uid = currentUserId
        val caps = realStaffCapabilities.value
        val isOwner = ticket.requesterId == uid
        if (!caps.isStaff && !isOwner) {
            _snackbarEvents.tryEmit("You don't have permission to delete this ticket.")
            return
        }
        viewModelScope.launch {
            repository.deleteSupportTicket(
                ticket = ticket,
                actorName = currentActorName(),
                actorTier = if (caps.isStaff) caps.tier else StaffTier.USER
            ).onSuccess {
                val msg = if (caps.isStaff) {
                    "Support ticket deleted (logged for Admins)."
                } else {
                    "Support ticket deleted."
                }
                _snackbarEvents.tryEmit(msg)
                onDeleted()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not delete support ticket")
            }
        }
    }

    fun updateBio(newBio: String, onSaved: () -> Unit = {}) {
        val currentProfile = (userProfileState.value as? UiState.Success)?.data
        if (!staffCapabilities.value.isAdmin && currentProfile != null) {
            currentProfile.featureRestrictionNotice(RestrictableFeature.EDIT_PROFILE)?.let { notice ->
                _snackbarEvents.tryEmit(notice)
                return
            }
        }
        viewModelScope.launch {
            val profile = effectiveMyProfile()
            repository.updateUserBio(
                bio = newBio,
                currentProfile = profile,
                currentStaffTier = staffCapabilities.value.tier
            ).onSuccess {
                _snackbarEvents.tryEmit("Bio updated")
                onSaved()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not update bio")
            }
        }
    }

    fun setAppearanceStatus(
        status: PresenceStatus,
        idleSinceMillis: Long = if (status == PresenceStatus.IDLE) System.currentTimeMillis() else 0L
    ) {
        viewModelScope.launch {
            val profile = effectiveMyProfile()
            val realTier = realStaffCapabilities.value.tier
            repository.updateAppearanceStatus(
                status = status,
                currentProfile = profile,
                currentStaffTier = realTier,
                idleSinceMillis = idleSinceMillis
            )
                .onSuccess {
                    val note = if (status == PresenceStatus.ONLINE) {
                        "Status set to Online"
                    } else {
                        "Appearing ${status.label} (Admins & Support still see true status)"
                    }
                    _snackbarEvents.tryEmit(note)
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not update status")
                }
        }
    }

    fun recordAppTimeSpent(deltaSeconds: Long) {
        if (deltaSeconds <= 0L) return
        viewModelScope.launch(vmExceptionHandler) {
            runCatching { repository.incrementTimeSpentOnApp(deltaSeconds) }
        }
    }

    fun sendUserToSupportChat(
        targetUser: DirectoryEntry,
        supportMember: DirectoryEntry,
        reason: String = "",
        onSent: () -> Unit = {}
    ) {
        if (!staffCapabilities.value.isAdmin) {
            _snackbarEvents.tryEmit("Only Administrators can send users to Support private chats.")
            return
        }
        viewModelScope.launch {
            repository.sendUserToSupportPrivateChat(
                targetUser = targetUser,
                supportMember = supportMember,
                adminName = currentActorName(),
                reason = reason
            ).onSuccess {
                _snackbarEvents.tryEmit(
                    "Sent ${targetUser.displayName} to private support chat with ${supportMember.displayName}"
                )
                onSent()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not send user to Support chat")
            }
        }
    }

    fun sendAppBroadcastToAllUsers(
        title: String,
        message: String,
        severity: AlertSeverity,
        onSent: () -> Unit = {}
    ) {
        if (!staffCapabilities.value.isAdmin) {
            _snackbarEvents.tryEmit("Only Administrators can send app-wide messages to all users.")
            return
        }
        viewModelScope.launch {
            repository.sendAppBroadcastToAllUsers(
                senderName = currentActorName(),
                title = title,
                message = message,
                severity = severity
            ).onSuccess {
                _snackbarEvents.tryEmit("App message sent to all users!")
                onSent()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not send app message")
            }
        }
    }

    fun sendMassVoxPrivateMessage(
        title: String,
        message: String,
        isUrgentAlert: Boolean,
        attachSenderName: Boolean = false,
        onSent: () -> Unit = {}
    ) {
        if (!staffCapabilities.value.isAdmin) {
            _snackbarEvents.tryEmit("Only Administrators can send mass VOX private messages.")
            return
        }
        val adminName = currentActorName()
        viewModelScope.launch {
            repository.sendMassVoxPrivateMessageToAllUsers(
                title = title,
                message = message,
                isUrgentAlert = isUrgentAlert,
                attachSenderName = attachSenderName,
                senderDisplayName = adminName
            ).onSuccess { count ->
                _snackbarEvents.tryEmit("VOX private message delivered to $count users!")
                onSent()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not send mass VOX private message")
            }
        }
    }

    fun editMassVoxMessage(
        message: DirectMessage,
        newText: String,
        newSenderName: String? = null,
        onSaved: () -> Unit = {}
    ) {
        val tier = staffCapabilities.value.tier
        if (!tier.isStaff()) {
            _snackbarEvents.tryEmit("Only Staff and Administrators can edit official VOX messages.")
            return
        }
        viewModelScope.launch {
            repository.editVoxOfficialMessage(
                message = message,
                newText = newText,
                actorTier = tier,
                newSenderName = newSenderName
            ).onSuccess { updatedCount ->
                _snackbarEvents.tryEmit("Official VOX message updated across $updatedCount inboxes.")
                onSaved()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not edit official VOX message")
            }
        }
    }

    fun deleteMassVoxMessage(
        message: DirectMessage,
        onDeleted: () -> Unit = {}
    ) {
        val tier = staffCapabilities.value.tier
        if (!tier.isStaff()) {
            _snackbarEvents.tryEmit("Only Staff and Administrators can delete official VOX messages.")
            return
        }
        viewModelScope.launch {
            repository.deleteVoxOfficialMessage(
                message = message,
                actorTier = tier
            ).onSuccess { removedCount ->
                _snackbarEvents.tryEmit("Official VOX message deleted from $removedCount inboxes.")
                onDeleted()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not delete official VOX message")
            }
        }
    }

    fun clearMassVoxMessageHistory(
        onFinished: (Boolean) -> Unit = {}
    ) {
        if (!staffCapabilities.value.isAdmin) {
            _snackbarEvents.tryEmit("Only Administrators can clear mass VOX message history.")
            onFinished(false)
            return
        }
        viewModelScope.launch {
            repository.clearAllVoxOfficialMessageHistory()
                .onSuccess { (deletedMessages, clearedThreads) ->
                    val feedback = if (deletedMessages == 0) {
                        "Mass VOX message history is already clear."
                    } else {
                        val msgLabel = if (deletedMessages == 1) "message" else "messages"
                        val inboxLabel = if (clearedThreads == 1) "inbox" else "inboxes"
                        "Cleared $deletedMessages mass VOX $msgLabel across $clearedThreads $inboxLabel."
                    }
                    _snackbarEvents.tryEmit(feedback)
                    onFinished(true)
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not clear mass VOX message history")
                    onFinished(false)
                }
        }
    }

    fun deleteAppBroadcast(broadcastId: String) {
        if (!staffCapabilities.value.isAdmin) {
            _snackbarEvents.tryEmit("Only Administrators can delete app-wide messages.")
            return
        }
        viewModelScope.launch {
            repository.deleteAppBroadcast(broadcastId)
                .onSuccess {
                    _snackbarEvents.tryEmit("App broadcast deleted.")
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not delete broadcast")
                }
        }
    }

    // --- PRO MEMBERSHIP ($7.99/MONTH OR 10 POINTS) & VIP PRO ($15.99/MONTH OR 20 POINTS FOR 30 DAYS) ---

    fun activateProMembership(
        paidWithPoints: Boolean = false,
        playOrderId: String = "",
        playProductId: String = "",
        targetTier: ProTier = ProTier.PRO
    ) {
        if (_isProcessingWallet.value) return
        val resolvedTier = if (targetTier == ProTier.FREE) ProTier.PRO else targetTier
        viewModelScope.launch {
            _isProcessingWallet.value = true
            repository.activateProMembership(
                buyerName = effectiveMyProfile().displayName,
                staffTier = staffCapabilities.value.tier,
                paidWithPoints = paidWithPoints,
                playOrderId = playOrderId,
                playProductId = playProductId,
                targetTier = resolvedTier
            ).onSuccess {
                _isProcessingWallet.value = false
                val roomsHidden = appConfigState.value.isRoomsTabHidden()
                val msg = when (resolvedTier) {
                    ProTier.BUSINESS ->
                        "Welcome to Business Account! You can now manage up to 50 employee sub-accounts, monitor sub-account DMs, and unlock all VOX Pro perks for 30 days."
                    ProTier.VIP_PRO ->
                        if (roomsHidden) {
                            "Welcome to VIP Pro! 1 Group DM up to 20 users (other Group DMs max 10) and all VOX Pro perks unlocked for 30 days."
                        } else {
                            "Welcome to VIP Pro! 1 Group DM up to 20 users (other Group DMs max 10), Public/Private Chat Rooms up to 75 users, and all VOX Pro perks unlocked for 30 days."
                        }
                    else ->
                        if (roomsHidden) {
                            "Welcome to VOX Pro! 1 Group DM up to 10 users (other Group DMs max 5), 1-minute PTT, 30s Reels uploads, Who Viewed My Profile, and Blue username unlocked for 30 days."
                        } else {
                            "Welcome to VOX Pro! 1 Group DM up to 10 users (other Group DMs max 5), Public/Private Chat Rooms up to 50 users, 1-minute PTT, 30s Reels uploads, Who Viewed My Profile, and Blue username unlocked for 30 days."
                        }
                }
                _snackbarEvents.tryEmit(msg)
            }.onFailure { err ->
                _isProcessingWallet.value = false
                _snackbarEvents.tryEmit(err.message ?: "Could not activate membership")
            }
        }
    }

    fun cancelOwnMembershipAndRefund(
        reason: String = "",
        onCompleted: () -> Unit = {}
    ) {
        if (_isProcessingWallet.value) return
        viewModelScope.launch {
            _isProcessingWallet.value = true
            repository.cancelOwnMembershipAndRefund(
                userName = effectiveMyProfile().displayName,
                reason = reason
            ).onSuccess { msg ->
                _isProcessingWallet.value = false
                _snackbarEvents.tryEmit(msg)
                onCompleted()
            }.onFailure { err ->
                _isProcessingWallet.value = false
                _snackbarEvents.tryEmit(err.message ?: "Could not cancel membership")
            }
        }
    }

    // --- REELS ---

    fun uploadReel(
        preparedVideo: PreparedReelVideo,
        caption: String,
        boostToTop: Boolean,
        editOptions: com.example.data.ReelEditOptions = com.example.data.ReelEditOptions(caption = caption),
        onUploaded: () -> Unit = {}
    ) {
        if (_isUploadingReel.value) return
        val profile = effectiveMyProfile()
        val tier = staffCapabilities.value.tier
        if (tier != StaffTier.ADMIN) {
            profile.featureRestrictionNotice(RestrictableFeature.POSTING)?.let { notice ->
                _snackbarEvents.tryEmit(notice)
                return
            }
        }
        val dailyLimit = profile.dailyReelPostLimit(tier)
        val tierLabel = profile.reelTierLabel(tier)
        viewModelScope.launch {
            _isUploadingReel.value = true
            repository.createReelWithChunks(
                authorName = profile.displayName,
                authorHandle = profile.handle,
                authorColorHex = profile.avatarColorHex,
                authorPhotoBase64 = profile.photoBase64,
                authorTier = tier,
                caption = editOptions.caption.ifBlank { caption },
                durationSec = preparedVideo.durationSec,
                thumbnailBase64 = preparedVideo.thumbnailBase64,
                chunksBase64 = preparedVideo.chunksBase64,
                boostToTop = boostToTop,
                mediaType = preparedVideo.mediaType,
                mimeType = preparedVideo.mimeType,
                editOptions = editOptions,
                dailyLimitOverride = dailyLimit,
                tierLabelOverride = tierLabel
            ).onSuccess {
                _isUploadingReel.value = false
                _snackbarEvents.tryEmit(
                    when {
                        boostToTop && tier.isStaff() -> "Reel posted & promoted to Top 10 Reels! (Free Staff Perk)"
                        boostToTop -> "Reel posted & promoted to Top 10 Reels for 24h! (-5 pts)"
                        else -> "Reel posted!"
                    }
                )
                onUploaded()
            }.onFailure { err ->
                _isUploadingReel.value = false
                _snackbarEvents.tryEmit(err.message ?: "Could not upload Reel")
            }
        }
    }

    suspend fun loadReelChunks(reelId: String): Result<List<ReelChunk>> =
        repository.loadReelChunks(reelId)

    fun boostReelToTop(reel: Reel, onInsufficientPoints: () -> Unit = {}) {
        if (_isProcessingWallet.value) return
        val caps = staffCapabilities.value
        val currentPoints = (userProfileState.value as? UiState.Success)?.data?.pointsBalance ?: 0L
        if (!caps.isStaff && currentPoints < Reel.BOOST_PRICE_POINTS) {
            _snackbarEvents.tryEmit("You need 5 points (\$5) to promote this Reel to Top 10.")
            onInsufficientPoints()
            return
        }
        viewModelScope.launch {
            _isProcessingWallet.value = true
            repository.boostReelToTop(
                reel = reel,
                buyerName = effectiveMyProfile().displayName,
                staffTier = caps.tier
            ).onSuccess {
                _isProcessingWallet.value = false
                _snackbarEvents.tryEmit(
                    if (caps.isStaff) "Reel promoted to Top 10 Reels for 24h! (Free Staff Perk)"
                    else "Reel promoted to Top 10 Reels for 24h! (-5 pts)"
                )
            }.onFailure { err ->
                _isProcessingWallet.value = false
                _snackbarEvents.tryEmit(err.message ?: "Could not promote Reel")
            }
        }
    }

    fun toggleLikeReel(reel: Reel) {
        viewModelScope.launch {
            repository.toggleLikeReel(reel)
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not update like")
                }
        }
    }

    fun toggleSaveReel(reel: Reel) {
        viewModelScope.launch {
            repository.toggleSaveReel(reel)
                .onSuccess { nowSaved ->
                    _snackbarEvents.tryEmit(if (nowSaved) "Reel saved!" else "Removed from Saved Reels.")
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not update saved state")
                }
        }
    }

    fun updateReel(
        reel: Reel,
        editOptions: com.example.data.ReelEditOptions,
        onUpdated: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.updateReel(reel, editOptions)
                .onSuccess {
                    _snackbarEvents.tryEmit("Reel updated!")
                    onUpdated()
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not update Reel")
                }
        }
    }

    fun deleteReel(reel: Reel) {
        viewModelScope.launch {
            repository.deleteReel(reel.id)
                .onSuccess {
                    _snackbarEvents.tryEmit("Reel deleted.")
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not delete Reel")
                }
        }
    }

    fun observeReelComments(reelId: String): Flow<List<ReelComment>> =
        repository.observeReelComments(reelId)

    fun addReelComment(reelId: String, text: String, onSent: () -> Unit = {}) {
        val profile = effectiveMyProfile()
        val tier = staffCapabilities.value.tier
        viewModelScope.launch {
            repository.addReelComment(
                reelId = reelId,
                authorName = profile.displayName,
                authorHandle = profile.handle,
                authorColorHex = profile.avatarColorHex,
                authorTier = tier,
                text = text
            ).onSuccess {
                onSent()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not post comment")
            }
        }
    }

    fun deleteReelComment(reelId: String, commentId: String) {
        viewModelScope.launch {
            repository.deleteReelComment(reelId, commentId)
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not delete comment")
                }
        }
    }

    fun incrementReelShareCount(reelId: String) {
        viewModelScope.launch {
            repository.incrementReelShareCount(reelId)
        }
    }

    fun boostMyProfile(onInsufficientPoints: () -> Unit = {}) {
        if (_isProcessingWallet.value) return
        val caps = staffCapabilities.value
        val currentPoints = (userProfileState.value as? UiState.Success)?.data?.pointsBalance ?: 0L
        if (!caps.isStaff && currentPoints < 5L) {
            _snackbarEvents.tryEmit("You need 5 points to promote your profile to the top of Discovery.")
            onInsufficientPoints()
            return
        }
        viewModelScope.launch {
            _isProcessingWallet.value = true
            repository.boostMyProfileToTop(
                buyerName = effectiveMyProfile().displayName,
                staffTier = caps.tier
            ).onSuccess {
                _isProcessingWallet.value = false
                _snackbarEvents.tryEmit(
                    if (caps.isStaff) "Profile promoted to the top of Discovery for 24h! (Free Staff Perk)"
                    else "Profile promoted to the top of Discovery for 24h! (-5 pts)"
                )
            }.onFailure { err ->
                _isProcessingWallet.value = false
                _snackbarEvents.tryEmit(err.message ?: "Could not promote profile")
            }
        }
    }

    fun purchaseOrSelectPttTheme(theme: PttThemeStyle, onInsufficientPoints: () -> Unit = {}) {
        if (_isProcessingWallet.value) return
        val caps = realStaffCapabilities.value
        val profile = (realUserProfileState.value as? UiState.Success)?.data ?: effectiveMyProfile()
        if (profile.ownsPttTheme(theme, caps.tier)) {
            if (profile.selectedPttThemeEnum() == theme) {
                com.example.media.LivePttSessionManager.setPttCustomization(
                    theme = theme,
                    chirp = profile.selectedPttChirpEnum()
                )
                _snackbarEvents.tryEmit("${theme.label} PTT theme is already equipped")
                return
            }
            viewModelScope.launch {
                repository.selectPttTheme(theme, staffName = profile.displayName, staffTier = caps.tier)
                    .onSuccess {
                        com.example.media.LivePttSessionManager.setPttCustomization(
                            theme = theme,
                            chirp = profile.selectedPttChirpEnum()
                        )
                        _snackbarEvents.tryEmit(
                            if (caps.isStaff && theme.pricePoints > 0L) {
                                "Equipped ${theme.label} PTT button! (Free Staff Perk)"
                            } else {
                                "Equipped ${theme.label} PTT button!"
                            }
                        )
                    }
                    .onFailure { err ->
                        _snackbarEvents.tryEmit(err.message ?: "Could not switch PTT theme")
                    }
            }
            return
        }
        if (profile.pointsBalance < theme.pricePoints) {
            _snackbarEvents.tryEmit("You need ${theme.pricePoints} points to unlock ${theme.label}.")
            onInsufficientPoints()
            return
        }
        viewModelScope.launch {
            _isProcessingWallet.value = true
            repository.purchasePttTheme(theme, profile.displayName, staffTier = caps.tier)
                .onSuccess {
                    _isProcessingWallet.value = false
                    com.example.media.LivePttSessionManager.setPttCustomization(
                        theme = theme,
                        chirp = profile.selectedPttChirpEnum()
                    )
                    _snackbarEvents.tryEmit("Unlocked & equipped ${theme.label}! (-${theme.pricePoints} pts)")
                }
                .onFailure { err ->
                    _isProcessingWallet.value = false
                    _snackbarEvents.tryEmit(err.message ?: "Could not unlock PTT theme")
                }
        }
    }

    fun purchaseOrSelectPttChirp(chirp: PttChirpStyle, onInsufficientPoints: () -> Unit = {}) {
        if (_isProcessingWallet.value) return
        val caps = realStaffCapabilities.value
        val profile = (realUserProfileState.value as? UiState.Success)?.data ?: effectiveMyProfile()
        if (profile.ownsPttChirp(chirp, caps.tier)) {
            com.example.media.PttChirpSoundEngine.playPreview(chirp)
            if (profile.selectedPttChirpEnum() == chirp) {
                com.example.media.LivePttSessionManager.setPttCustomization(
                    theme = profile.selectedPttThemeEnum(),
                    chirp = chirp
                )
                _snackbarEvents.tryEmit("${chirp.label} walkie chirp is already active")
                return
            }
            viewModelScope.launch {
                repository.selectPttChirp(chirp, staffName = profile.displayName, staffTier = caps.tier)
                    .onSuccess {
                        com.example.media.LivePttSessionManager.setPttCustomization(
                            theme = profile.selectedPttThemeEnum(),
                            chirp = chirp
                        )
                        _snackbarEvents.tryEmit(
                            if (caps.isStaff && chirp.pricePoints > 0L) {
                                "Equipped ${chirp.label} walkie chirp! (Free Staff Perk)"
                            } else {
                                "Equipped ${chirp.label} walkie chirp!"
                            }
                        )
                    }
                    .onFailure { err ->
                        _snackbarEvents.tryEmit(err.message ?: "Could not switch walkie chirp")
                    }
            }
            return
        }
        if (profile.pointsBalance < chirp.pricePoints) {
            _snackbarEvents.tryEmit("You need ${chirp.pricePoints} points to unlock ${chirp.label}.")
            onInsufficientPoints()
            return
        }
        viewModelScope.launch {
            _isProcessingWallet.value = true
            repository.purchasePttChirp(chirp, profile.displayName, staffTier = caps.tier)
                .onSuccess {
                    _isProcessingWallet.value = false
                    com.example.media.PttChirpSoundEngine.playPreview(chirp)
                    com.example.media.LivePttSessionManager.setPttCustomization(
                        theme = profile.selectedPttThemeEnum(),
                        chirp = chirp
                    )
                    _snackbarEvents.tryEmit("Unlocked & equipped ${chirp.label}! (-${chirp.pricePoints} pts)")
                }
                .onFailure { err ->
                    _isProcessingWallet.value = false
                    _snackbarEvents.tryEmit(err.message ?: "Could not unlock walkie chirp")
                }
        }
    }

    fun buySpotlightFrame(color: SpotlightFrameColor, onInsufficientPoints: () -> Unit = {}) {
        if (_isProcessingWallet.value) return
        val caps = staffCapabilities.value
        val profile = (userProfileState.value as? UiState.Success)?.data ?: effectiveMyProfile()
        if (!caps.isStaff && profile.pointsBalance < SpotlightFrameColor.PRICE_POINTS) {
            _snackbarEvents.tryEmit("You need 5 points to activate a 24-Hour Glowing Neon Spotlight Frame.")
            onInsufficientPoints()
            return
        }
        viewModelScope.launch {
            _isProcessingWallet.value = true
            repository.purchaseSpotlightFrame(
                color = color,
                buyerName = profile.displayName,
                staffTier = caps.tier
            ).onSuccess {
                _isProcessingWallet.value = false
                _snackbarEvents.tryEmit(
                    if (caps.isStaff) "${color.label} Spotlight Frame active for 24 hours! (Free Staff Perk)"
                    else "${color.label} Spotlight Frame active for 24 hours across Discover & Chats! (-5 pts)"
                )
            }.onFailure { err ->
                _isProcessingWallet.value = false
                _snackbarEvents.tryEmit(err.message ?: "Could not activate Spotlight Frame")
            }
        }
    }

    fun giftProPassToUser(
        targetUserId: String,
        targetName: String,
        giftNote: String = "",
        onInsufficientPoints: () -> Unit = {},
        onGifted: () -> Unit = {}
    ) {
        if (_isProcessingWallet.value) return
        val profile = (userProfileState.value as? UiState.Success)?.data ?: effectiveMyProfile()
        if (profile.pointsBalance < UserProfile.PRO_GIFT_POINTS) {
            _snackbarEvents.tryEmit(
                "You need ${UserProfile.PRO_GIFT_POINTS} points to gift a 1-Month VOX Pro Pass."
            )
            onInsufficientPoints()
            return
        }
        viewModelScope.launch {
            _isProcessingWallet.value = true
            repository.giftProPassToUser(
                targetUserId = targetUserId,
                targetName = targetName,
                senderName = profile.displayName,
                giftNote = giftNote
            ).onSuccess { giftedName ->
                _isProcessingWallet.value = false
                _snackbarEvents.tryEmit(
                    "Gifted a 1-Month VOX Pro Pass to $giftedName! (-${UserProfile.PRO_GIFT_POINTS} pts)"
                )
                onGifted()
            }.onFailure { err ->
                _isProcessingWallet.value = false
                _snackbarEvents.tryEmit(err.message ?: "Could not gift VOX Pro Pass")
            }
        }
    }

    fun purchaseMinutePack(
        pack: com.example.data.MinutePackType,
        playOrderId: String = "",
        playProductId: String = "",
        onInsufficientPoints: () -> Unit = {},
        onPurchased: () -> Unit = {}
    ) {
        if (_isProcessingWallet.value) return
        val caps = staffCapabilities.value
        val profile = (userProfileState.value as? UiState.Success)?.data ?: effectiveMyProfile()
        if (playOrderId.isBlank() && !caps.isStaff && profile.pointsBalance < pack.pointsCost) {
            _snackbarEvents.tryEmit("You need ${pack.pointsCost} VOX Points (${pack.priceLabel}) for ${pack.title}.")
            onInsufficientPoints()
            return
        }
        viewModelScope.launch {
            _isProcessingWallet.value = true
            repository.purchaseOrGiftMinutePack(
                pack = pack,
                buyerName = profile.displayName,
                staffTier = caps.tier,
                playOrderId = playOrderId,
                playProductId = playProductId
            ).onSuccess {
                _isProcessingWallet.value = false
                val costSuffix = when {
                    playOrderId.isNotBlank() -> "(Google Play ${pack.priceLabel})"
                    caps.isStaff -> "(Free Staff Perk)"
                    else -> "(-${pack.pointsCost} pts)"
                }
                _snackbarEvents.tryEmit("Unlocked ${pack.title}! ${pack.perkSummary} $costSuffix")
                onPurchased()
            }.onFailure { err ->
                _isProcessingWallet.value = false
                _snackbarEvents.tryEmit(err.message ?: "Could not unlock ${pack.title}")
            }
        }
    }

    fun giftMinutePackToUser(
        targetUserId: String,
        targetName: String,
        pack: com.example.data.MinutePackType,
        playOrderId: String = "",
        playProductId: String = "",
        onInsufficientPoints: () -> Unit = {},
        onGifted: () -> Unit = {}
    ) {
        if (_isProcessingWallet.value) return
        val caps = staffCapabilities.value
        val profile = (userProfileState.value as? UiState.Success)?.data ?: effectiveMyProfile()
        if (playOrderId.isBlank() && !caps.isStaff && profile.pointsBalance < pack.pointsCost) {
            _snackbarEvents.tryEmit("You need ${pack.pointsCost} VOX Points (${pack.priceLabel}) to gift ${pack.title}.")
            onInsufficientPoints()
            return
        }
        viewModelScope.launch {
            _isProcessingWallet.value = true
            repository.purchaseOrGiftMinutePack(
                pack = pack,
                buyerName = profile.displayName,
                staffTier = caps.tier,
                recipientUserId = targetUserId,
                recipientName = targetName,
                playOrderId = playOrderId,
                playProductId = playProductId
            ).onSuccess { giftedName ->
                _isProcessingWallet.value = false
                val costSuffix = when {
                    playOrderId.isNotBlank() -> "(Google Play ${pack.priceLabel})"
                    caps.isStaff -> "(Free Staff Gift)"
                    else -> "(-${pack.pointsCost} pts)"
                }
                _snackbarEvents.tryEmit("Gifted ${pack.title} to $giftedName! $costSuffix")
                onGifted()
            }.onFailure { err ->
                _isProcessingWallet.value = false
                _snackbarEvents.tryEmit(err.message ?: "Could not gift ${pack.title}")
            }
        }
    }

    fun redeemReferralCode(codeInput: String) {
        if (_isProcessingWallet.value) return
        viewModelScope.launch {
            _isProcessingWallet.value = true
            repository.redeemReferralCode(
                codeInput = codeInput,
                myName = effectiveMyProfile().displayName
            ).onSuccess { result ->
                _isProcessingWallet.value = false
                val msg = when {
                    result.awardedNow && result.inviterReceivedPoint ->
                        "Invite code applied! You and ${result.inviterName} each earned +1 point!"
                    result.awardedNow ->
                        "Invite code applied! You earned +1 point (and ${result.inviterName}'s invite progress was updated)."
                    else ->
                        "Invite linked to ${result.inviterName}! Verify your account to unlock your +1 point bonus."
                }
                _snackbarEvents.tryEmit(msg)
            }.onFailure { err ->
                _isProcessingWallet.value = false
                _snackbarEvents.tryEmit(err.message ?: "Could not redeem invite code")
            }
        }
    }

    fun claimReferralProMilestone(milestoneCount: Int) {
        viewModelScope.launch {
            claimReferralProMilestoneInternal(
                milestoneCount = milestoneCount,
                reportFailure = true
            )
        }
    }

    private suspend fun claimReferralProMilestoneInternal(
        milestoneCount: Int,
        reportFailure: Boolean
    ) {
        repository.claimReferralProMilestone(milestoneCount)
            .onSuccess { result ->
                if (result != null) {
                    val msg = when {
                        result.milestoneCount == ReferralRecord.MILESTONE_25_COUNT && result.alreadyLifetime ->
                            "25-invite milestone reached! You have completed all invite rewards."
                        result.milestoneCount == ReferralRecord.MILESTONE_25_COUNT ->
                            "25 friends joined! You unlocked VOX Pro for 7 days. All invite rewards are now complete!"
                        result.alreadyLifetime ->
                            "10-invite milestone reached!"
                        else ->
                            "10 friends joined! You unlocked VOX Pro for 2 days!"
                    }
                    _snackbarEvents.tryEmit(msg)
                }
            }
            .onFailure { err ->
                claimedReferralMilestonesInSession.remove(milestoneCount)
                if (reportFailure) {
                    _snackbarEvents.tryEmit(err.message ?: "Could not claim invite reward")
                }
            }
    }

    fun unlockProfileViewers(onInsufficientPoints: () -> Unit = {}) {
        if (_isProcessingWallet.value) return
        val caps = staffCapabilities.value
        val profile = (userProfileState.value as? UiState.Success)?.data ?: effectiveMyProfile()
        if (!caps.isStaff && profile.pointsBalance < 2L) {
            _snackbarEvents.tryEmit("You need 2 points to unlock Who Viewed Your Profile.")
            onInsufficientPoints()
            return
        }
        viewModelScope.launch {
            _isProcessingWallet.value = true
            repository.unlockProfileViewers(profile.displayName, staffTier = caps.tier)
                .onSuccess {
                    _isProcessingWallet.value = false
                    _snackbarEvents.tryEmit(
                        if (caps.isStaff) "Unlocked Who Viewed Your Profile for 24 hours! (Free Staff Perk)"
                        else "Unlocked Who Viewed Your Profile for 24 hours! (-2 pts)"
                    )
                }
                .onFailure { err ->
                    _isProcessingWallet.value = false
                    _snackbarEvents.tryEmit(err.message ?: "Could not unlock profile viewers")
                }
        }
    }

    fun setPriorityChirpOptIn(optIn: Boolean) {
        viewModelScope.launch {
            repository.updatePriorityChirpOptIn(optIn)
                .onSuccess {
                    _snackbarEvents.tryEmit(
                        if (optIn) "Close friends can now send you Priority Break-In Chirps."
                        else "Priority Break-In Chirps turned off."
                    )
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not update Priority Chirp setting")
                }
        }
    }

    fun verifyAge13Plus(birthYear: Int, onVerified: () -> Unit = {}) {
        viewModelScope.launch {
            repository.verifyUserAge13Plus(birthYear)
                .onSuccess { age ->
                    _snackbarEvents.tryEmit(
                        if (age >= 18) "Age verified ($age+): Full VOX access & purchases unlocked."
                        else "Age verified (13+): Welcome to VOX! Pro & Points purchases are enabled."
                    )
                    onVerified()
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Age verification failed")
                }
        }
    }

    fun observeUserFileNotes(targetUserId: String): Flow<List<UserFileNote>> {
        if (!staffCapabilities.value.isStaff) return flowOf(emptyList())
        return repository.observeUserFileNotes(targetUserId)
    }

    /**
     * Staff & Admin action: drops a stuck audio, voice call, video call, room media, or PTT
     * session for [targetUserId] so their device reconnects cleanly.
     */
    fun forceDisconnectUserSessions(
        targetUserId: String,
        targetName: String,
        reason: String = "Session reset by staff",
        onDone: () -> Unit = {}
    ) {
        val caps = staffCapabilities.value
        if (!caps.isStaff) {
            _snackbarEvents.tryEmit("Only Support Staff or Admins can force-disconnect sessions.")
            return
        }
        viewModelScope.launch {
            repository.forceDisconnectUserSessions(
                targetUserId = targetUserId,
                targetName = targetName,
                actorName = effectiveMyProfile().displayName,
                actorTier = caps.tier,
                reason = reason
            ).onSuccess {
                _snackbarEvents.tryEmit("⚡ Reset live audio, video & PTT sessions for $targetName.")
                onDone()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not reset sessions for $targetName.")
            }
        }
    }

    /**
     * Admin-only consolidated history lookup (bans, mutes, safety reports, perk grants, and profile state).
     */
    suspend fun loadAdminUserHistoryBundle(targetUserId: String): Result<AdminUserHistoryBundle> {
        if (!staffCapabilities.value.isAdmin) {
            return Result.failure(IllegalStateException("Only Admins can view full moderation & perk history."))
        }
        return repository.loadAdminUserHistoryBundle(targetUserId)
    }

    fun acknowledgeStrikeWarning() {
        viewModelScope.launch {
            repository.acknowledgeStrikeWarning()
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not acknowledge warning")
                }
        }
    }

    fun resolveUserInvestigation(
        targetUserId: String,
        targetName: String,
        resolutionNote: String,
        resetReportCount: Boolean,
        onResolved: () -> Unit = {}
    ) {
        val caps = staffCapabilities.value
        if (!caps.isStaff) {
            _snackbarEvents.tryEmit("Only Support or Admin can resolve investigations.")
            return
        }
        viewModelScope.launch {
            repository.resolveUserInvestigation(
                targetUserId = targetUserId,
                targetName = targetName,
                resolverName = effectiveMyProfile().displayName,
                resolverTier = caps.tier,
                resolutionNote = resolutionNote,
                resetReportCount = resetReportCount
            ).onSuccess {
                _snackbarEvents.tryEmit("Investigation resolved for $targetName and logged to their file.")
                onResolved()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not resolve investigation")
            }
        }
    }

    fun submitSupportSuspensionRequest(
        targetUserId: String,
        targetName: String,
        reason: String,
        roomId: String = "",
        requestType: String = "SUSPENSION",
        isBusinessAccount: Boolean = false,
        onSubmitted: () -> Unit = {}
    ) {
        val caps = staffCapabilities.value
        if (!caps.isStaff) {
            _snackbarEvents.tryEmit("Only Support Staff or Admins can submit a moderation review request.")
            return
        }
        viewModelScope.launch {
            repository.submitSupportSuspensionRequest(
                targetUserId = targetUserId,
                targetName = targetName,
                requestedByName = effectiveMyProfile().displayName,
                requesterTier = caps.tier,
                reason = reason,
                roomId = roomId,
                requestType = requestType,
                isBusinessAccount = isBusinessAccount
            ).onSuccess {
                val msg = when {
                    requestType.equals("BAN_REQUEST", ignoreCase = true) ->
                        "$targetName suspended immediately. Ban request sent to App Admins for approval."
                    else ->
                        "$targetName suspended immediately pending Admin review."
                }
                _snackbarEvents.tryEmit(msg)
                onSubmitted()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not submit review request")
            }
        }
    }

    fun addStaffNoteToUserFile(
        targetUserId: String,
        targetName: String,
        noteText: String,
        reportId: String = "",
        onSaved: () -> Unit = {}
    ) {
        val caps = staffCapabilities.value
        if (!caps.isStaff) {
            _snackbarEvents.tryEmit("Only Support Staff or Admins can add notes to a user's file.")
            return
        }
        viewModelScope.launch {
            repository.addStaffNoteToUserFile(
                targetUserId = targetUserId,
                targetName = targetName,
                staffName = effectiveMyProfile().displayName,
                staffTier = caps.tier,
                noteText = noteText,
                reportId = reportId
            ).onSuccess {
                _snackbarEvents.tryEmit("Staff note added to $targetName's file.")
                onSaved()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not save staff note")
            }
        }
    }

    fun updateUserFileNote(
        targetUserId: String,
        targetName: String,
        noteId: String,
        updatedText: String,
        onSaved: () -> Unit = {}
    ) {
        val caps = staffCapabilities.value
        if (!caps.isStaff) {
            _snackbarEvents.tryEmit("Only Support Staff or Admins can edit file notes.")
            return
        }
        viewModelScope.launch {
            repository.updateUserFileNote(
                targetUserId = targetUserId,
                noteId = noteId,
                updatedText = updatedText,
                actorName = effectiveMyProfile().displayName,
                actorTier = caps.tier
            ).onSuccess {
                _snackbarEvents.tryEmit("Updated note in ${targetName.ifBlank { "user" }}'s file.")
                onSaved()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not update note")
            }
        }
    }

    fun deleteUserFileNote(
        targetUserId: String,
        targetName: String,
        noteId: String
    ) {
        val caps = staffCapabilities.value
        if (!caps.isAdmin) {
            _snackbarEvents.tryEmit("Only App Administrators can remove notes from a user's file.")
            return
        }
        viewModelScope.launch {
            repository.deleteUserFileNote(
                targetUserId = targetUserId,
                noteId = noteId,
                actorName = effectiveMyProfile().displayName,
                actorTier = caps.tier
            ).onSuccess {
                _snackbarEvents.tryEmit("Removed note from ${targetName.ifBlank { "user" }}'s file.")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not remove note")
            }
        }
    }

    fun requestAdminForReport(
        targetUserId: String,
        targetName: String,
        openReportCount: Int,
        firstReportId: String,
        reason: String,
        onRequested: () -> Unit = {}
    ) {
        val caps = staffCapabilities.value
        if (!caps.isStaff) {
            _snackbarEvents.tryEmit("Only Support Staff or Admins can request an Admin.")
            return
        }
        viewModelScope.launch {
            repository.requestAdminForReport(
                targetUserId = targetUserId,
                targetName = targetName,
                staffName = effectiveMyProfile().displayName,
                staffTier = caps.tier,
                openReportCount = openReportCount,
                firstReportId = firstReportId,
                reason = reason
            ).onSuccess {
                _snackbarEvents.tryEmit("Admin notified to review and resolve $targetName's report.")
                onRequested()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not notify Admin")
            }
        }
    }

    fun resolveReportsForUser(
        reportIds: List<String>,
        status: ReportStatus,
        resolutionNote: String,
        onFinished: (Boolean) -> Unit = {}
    ) {
        val caps = staffCapabilities.value
        if (!caps.isStaff) {
            _snackbarEvents.tryEmit("Only Support Staff or Admins can update reports.")
            onFinished(false)
            return
        }
        viewModelScope.launch {
            repository.resolveReportsForUser(
                reportIds = reportIds,
                newStatus = status,
                resolutionNote = resolutionNote
            ).onSuccess {
                val msg = if (status == ReportStatus.RESOLVED) {
                    "Report closed and marked as resolved."
                } else {
                    "Report closed (no action taken)."
                }
                _snackbarEvents.tryEmit(msg)
                onFinished(true)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not update report")
                onFinished(false)
            }
        }
    }

    fun staffMuteUserFromReport(
        targetUserId: String,
        targetName: String,
        durationMinutes: Long,
        reason: String,
        reportIdsToResolve: List<String>,
        onFinished: () -> Unit = {}
    ) {
        val caps = staffCapabilities.value
        if (!caps.isStaff) {
            _snackbarEvents.tryEmit("Only Support Staff or Admins can mute users.")
            return
        }
        viewModelScope.launch {
            repository.staffMuteUserAcrossApp(
                targetUserId = targetUserId,
                targetName = targetName,
                actorName = effectiveMyProfile().displayName,
                actorTier = caps.tier,
                durationMinutes = durationMinutes,
                reason = reason
            ).onSuccess {
                if (reportIdsToResolve.isNotEmpty()) {
                    repository.resolveReportsForUser(
                        reportIds = reportIdsToResolve,
                        newStatus = ReportStatus.RESOLVED,
                        resolutionNote = "Muted ${durationMinutes}m: ${reason.trim().ifBlank { "Staff mute" }}"
                    )
                }
                _snackbarEvents.tryEmit("$targetName muted for ${durationMinutes}m and report resolved.")
                onFinished()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not mute user")
            }
        }
    }

    fun suspendUserFromReport(
        targetUserId: String,
        targetName: String,
        durationMinutes: Long,
        reason: String,
        reportIdsToResolve: List<String>,
        onFinished: () -> Unit = {}
    ) {
        val caps = staffCapabilities.value
        if (!caps.isStaff) {
            _snackbarEvents.tryEmit("Only Support Staff or Admins can suspend users.")
            return
        }
        viewModelScope.launch {
            repository.suspendUserForMinutes(
                targetUserId = targetUserId,
                targetName = targetName,
                actorName = effectiveMyProfile().displayName,
                actorTier = caps.tier,
                durationMinutes = durationMinutes,
                reason = reason
            ).onSuccess {
                if (reportIdsToResolve.isNotEmpty()) {
                    repository.resolveReportsForUser(
                        reportIds = reportIdsToResolve,
                        newStatus = ReportStatus.RESOLVED,
                        resolutionNote = "Suspended ${durationMinutes}m: ${reason.trim().ifBlank { "Staff suspension" }}"
                    )
                }
                _snackbarEvents.tryEmit("$targetName suspended for ${durationMinutes}m and report resolved.")
                onFinished()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not suspend user")
            }
        }
    }

    fun requestBanOrAdminBanFromReport(
        targetUserId: String,
        targetName: String,
        reason: String,
        reportIdsToResolve: List<String>,
        onFinished: () -> Unit = {}
    ) {
        val caps = staffCapabilities.value
        if (!caps.isStaff) {
            _snackbarEvents.tryEmit("Only Support Staff or Admins can take ban actions.")
            return
        }
        val cleanReason = reason.trim().ifBlank { "Severe policy violation on open safety report" }
        viewModelScope.launch {
            if (caps.isAdmin) {
                repository.adminBanReportedUserDevice(
                    targetUserId = targetUserId,
                    targetName = targetName,
                    reason = cleanReason,
                    adminName = effectiveMyProfile().displayName
                ).onSuccess {
                    if (reportIdsToResolve.isNotEmpty()) {
                        repository.resolveReportsForUser(
                            reportIds = reportIdsToResolve,
                            newStatus = ReportStatus.RESOLVED,
                            resolutionNote = "Permanently banned by Admin: $cleanReason"
                        )
                    }
                    _snackbarEvents.tryEmit("$targetName permanently banned and report resolved.")
                    onFinished()
                }.onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not ban user")
                }
            } else {
                // Staff cannot ban users directly: suspend immediately and notify Admin to approve the ban
                repository.submitSupportSuspensionRequest(
                    targetUserId = targetUserId,
                    targetName = targetName,
                    requestedByName = effectiveMyProfile().displayName,
                    requesterTier = caps.tier,
                    reason = cleanReason,
                    roomId = "",
                    requestType = "BAN_REQUEST",
                    isBusinessAccount = false
                ).onSuccess {
                    if (reportIdsToResolve.isNotEmpty()) {
                        repository.resolveReportsForUser(
                            reportIds = reportIdsToResolve,
                            newStatus = ReportStatus.RESOLVED,
                            resolutionNote = "Suspended — Ban requested for Admin approval: $cleanReason"
                        )
                    }
                    _snackbarEvents.tryEmit("$targetName suspended immediately. Ban request sent to Admin for approval.")
                    onFinished()
                }.onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not submit ban request")
                }
            }
        }
    }

    fun adminRevokeBusinessAccount(
        targetUserId: String,
        targetName: String,
        reason: String
    ) {
        if (!staffCapabilities.value.isAdmin) {
            _snackbarEvents.tryEmit("Only App Administrators can remove or revoke a Business Account.")
            return
        }
        viewModelScope.launch {
            repository.adminRevokeBusinessAccount(
                targetUserId = targetUserId,
                targetName = targetName,
                adminName = effectiveMyProfile().displayName,
                reason = reason
            ).onSuccess {
                _snackbarEvents.tryEmit("Business Account removed for $targetName and company codes deactivated.")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not remove Business Account")
            }
        }
    }

    fun adminReviewSuspensionRequest(
        request: SuspensionRequest,
        decision: SuspensionRequestStatus,
        timedHours: Int = 24,
        adminNote: String,
        onReviewed: () -> Unit = {}
    ) {
        val caps = staffCapabilities.value
        if (!caps.isAdmin) {
            _snackbarEvents.tryEmit("Only App Administrators can review moderation approval requests.")
            return
        }
        viewModelScope.launch {
            repository.adminReviewSuspensionRequest(
                request = request,
                decision = decision,
                timedHours = timedHours,
                adminName = effectiveMyProfile().displayName,
                adminNote = adminNote
            ).onSuccess {
                _snackbarEvents.tryEmit("Admin decision saved (${decision.label}) for ${request.targetName}.")
                onReviewed()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not save Admin decision")
            }
        }
    }

    fun issueRefund(
        targetUserId: String,
        targetName: String,
        refundType: RefundType,
        itemLabel: String,
        amountCents: Long,
        transactionId: String = "",
        subscriptionId: String = "",
        dmPassId: String = "",
        reason: String,
        onIssued: () -> Unit = {}
    ) {
        val caps = staffCapabilities.value
        if (!caps.isStaff) {
            _snackbarEvents.tryEmit("Only App Admins and Support Staff can issue refunds.")
            return
        }
        viewModelScope.launch {
            repository.issueRefund(
                targetUserId = targetUserId,
                targetName = targetName,
                refundType = refundType,
                itemLabel = itemLabel,
                amountCents = amountCents,
                transactionId = transactionId,
                subscriptionId = subscriptionId,
                dmPassId = dmPassId,
                reason = reason,
                issuerName = effectiveMyProfile().displayName,
                issuerTier = caps.tier
            ).onSuccess {
                val revokedSuffix = " Active membership removed."
                val reportSuffix = if (caps.tier == StaffTier.SUPPORT) " Record sent to App Admins." else ""
                _snackbarEvents.tryEmit(
                    "Refund issued (${formatUsdCents(amountCents)}) for $targetName.$revokedSuffix$reportSuffix"
                )
                onIssued()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not issue refund")
            }
        }
    }

    fun reverseUserGiftToSender(
        transaction: PointTransaction,
        returnMode: GiftReturnMode,
        reason: String,
        onFinished: (Boolean) -> Unit = {}
    ) {
        val caps = staffCapabilities.value
        if (!caps.isStaff) {
            _snackbarEvents.tryEmit("Only App Admins and Support Staff can return user gifts.")
            onFinished(false)
            return
        }
        viewModelScope.launch {
            repository.reverseUserGiftToSender(
                tx = transaction,
                returnMode = returnMode,
                reason = reason,
                adminName = effectiveMyProfile().effectiveDisplayName(),
                adminTier = caps.tier
            ).onSuccess { summary ->
                _snackbarEvents.tryEmit(summary)
                onFinished(true)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not return gift to sender")
                onFinished(false)
            }
        }
    }

    fun setDmStreakRewardThread(
        threadId: String,
        partnerName: String
    ) {
        viewModelScope.launch {
            repository.setDmStreakRewardThread(threadId)
                .onSuccess {
                    val label = partnerName.trim().ifBlank { "this DM" }
                    _snackbarEvents.tryEmit("DM streak reward points are now linked to $label (1 DM limit).")
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not update your streak reward DM")
                }
        }
    }

    fun checkDmStreakRewardForThread(thread: DirectThread) {
        if (thread.isGroup || thread.voxOfficial || thread.companyOwnerId.isNotBlank()) return
        val streak = thread.talkStreakCount
        if (streak < 7 || (streak % 7) != 0) return
        val me = effectiveMyProfile()
        val designated = me.dmStreakRewardThreadId.trim()
        if (designated.isNotBlank() && designated != thread.id) return
        viewModelScope.launch {
            repository.claimDmStreakRewardIfEligible(
                threadId = thread.id,
                streakDays = streak,
                buyerName = me.effectiveDisplayName()
            ).onSuccess { outcome ->
                if (outcome.awardedHalfPoint) {
                    val msg = if (outcome.convertedToFullPoint) {
                        "${outcome.streakDays}-day DM Talk Streak! +0.5 pt rolled into +1 full VOX Point!"
                    } else {
                        "${outcome.streakDays}-day DM Talk Streak! +0.5 pt banked (1 DM reward slot)."
                    }
                    _snackbarEvents.tryEmit(msg)
                }
            }
        }
    }

    fun acknowledgeRefundReport(reportId: String) {
        val caps = staffCapabilities.value
        if (!caps.isAdmin) {
            _snackbarEvents.tryEmit("Only App Admins can acknowledge refund reports.")
            return
        }
        viewModelScope.launch {
            repository.acknowledgeRefundReport(reportId, effectiveMyProfile().displayName)
                .onSuccess {
                    _snackbarEvents.tryEmit("Refund report acknowledged for record keeping.")
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not acknowledge refund report")
                }
        }
    }

    fun markAdminNotificationRead(notifId: String) {
        if (!staffCapabilities.value.isAdmin) return
        viewModelScope.launch {
            repository.markAdminNotificationRead(notifId)
        }
    }

    fun resolveDmHelpNotification(threadId: String, notifId: String) {
        if (!staffCapabilities.value.isAdmin) return
        val me = effectiveMyProfile()
        viewModelScope.launch {
            repository.markAdminDmNotificationResolved(
                threadId = threadId,
                notifId = notifId,
                actorName = me.effectiveDisplayName()
            ).onSuccess {
                _snackbarEvents.tryEmit("Marked Resolved — Admin can no longer enter this DM.")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not mark alert resolved")
            }
        }
    }

    fun grantAppPerk(
        targetUserId: String,
        targetName: String,
        perkType: AppPerkType,
        detailValue: String = "",
        pointsAmount: Long = 5L,
        reason: String = "",
        onGranted: () -> Unit = {}
    ) {
        val caps = staffCapabilities.value
        if (!caps.isStaff) {
            _snackbarEvents.tryEmit("Only App Admins and Support Staff can grant app perks.")
            return
        }
        viewModelScope.launch {
            repository.grantAppPerk(
                targetUserId = targetUserId,
                targetName = targetName,
                perkType = perkType,
                detailValue = detailValue,
                pointsAmount = pointsAmount,
                reason = reason,
                granterName = effectiveMyProfile().displayName,
                granterTier = caps.tier
            ).onSuccess { outcome ->
                val alertNote = when {
                    caps.tier == StaffTier.SUPPORT && outcome.proAlertTriggered ->
                        " (5-day Pro packages: ${outcome.staffProPackages5d} — App Admin notified)"
                    caps.tier == StaffTier.SUPPORT && outcome.pointsAlertTriggered ->
                        " (5-day Points given: ${outcome.staffPoints5d} pts — App Admin notified)"
                    caps.tier == StaffTier.SUPPORT && perkType.isProPackage() ->
                        " (Your 5d Pro packages: ${outcome.staffProPackages5d} / ${PerkGrant.SUPPORT_PRO_PACKAGE_THRESHOLD})"
                    caps.tier == StaffTier.SUPPORT && perkType == AppPerkType.BONUS_POINTS ->
                        " (Your 5d Points given: ${outcome.staffPoints5d} / ${PerkGrant.SUPPORT_POINTS_THRESHOLD} pts)"
                    else -> ""
                }
                _snackbarEvents.tryEmit("Granted ${perkType.label} to $targetName!$alertNote")
                onGranted()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not grant perk")
            }
        }
    }

    // --- VIP PRO COMPANY SUB-ACCOUNTS, SUPERVISORS, WORK ORDERS, REQUESTS & DND ---

    val myCompanySubAccountState: StateFlow<CompanySubAccount?> =
        realUserProfileState
            .map { state ->
                val prof = (state as? UiState.Success)?.data
                if (prof?.companySubAccount == true && prof.subAccountId.isNotBlank()) prof.subAccountId else ""
            }
            .distinctUntilChanged()
            .flatMapLatest { subId ->
                if (subId.isBlank()) {
                    flowOf(null)
                } else {
                    repository.observeMyCompanySubAccount(subId)
                        .catch { err ->
                            Log.w(TAG, "Error observing my company sub-account $subId", unwrapFirestoreError(err))
                            emit(null)
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = null
            )

    val companySubAccountDmsState: StateFlow<List<DirectThread>> =
        combine(realUserProfileState, realStaffCapabilities) { profState, caps ->
            val prof = (profState as? UiState.Success)?.data
            prof != null && prof.canManageCompanySubAccounts(caps.tier)
        }
            .distinctUntilChanged()
            .flatMapLatest { canManage ->
                if (!canManage) {
                    flowOf(emptyList())
                } else {
                    repository.observeCompanySubAccountDms(currentUserId)
                        .catch { err ->
                            Log.w(TAG, "Error observing company sub-account DMs", unwrapFirestoreError(err))
                            emit(emptyList())
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val myCompanyCodesState: StateFlow<List<CompanyCode>> =
        combine(realUserProfileState, realStaffCapabilities) { profState, caps ->
            val prof = (profState as? UiState.Success)?.data
            prof != null && prof.canManageCompanySubAccounts(caps.tier)
        }
            .distinctUntilChanged()
            .flatMapLatest { canManage ->
                if (!canManage) {
                    flowOf(emptyList())
                } else {
                    repository.observeMyCompanyCodes(currentUserId)
                        .catch { err ->
                            Log.w(TAG, "Error observing company codes", unwrapFirestoreError(err))
                            emit(emptyList())
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val companySubAccountsState: StateFlow<List<CompanySubAccount>> =
        combine(
            repository.observeOwnedCompanySubAccounts(currentUserId).catch { emit(emptyList()) },
            repository.observeSupervisedCompanySubAccounts(currentUserId).catch { emit(emptyList()) }
        ) { owned, supervised ->
            (owned + supervised)
                .distinctBy { it.id }
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }
            .catch { emit(emptyList()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val incomingWorkOrdersState: StateFlow<List<WorkOrder>> =
        repository.observeIncomingWorkOrders(currentUserId)
            .catch { err ->
                Log.w(TAG, "Error observing incoming work orders", unwrapFirestoreError(err))
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val teamWorkOrdersState: StateFlow<List<WorkOrder>> =
        combine(
            repository.observeCompanyWorkOrders(currentUserId).catch { emit(emptyList()) },
            repository.observeSupervisedWorkOrders(currentUserId).catch { emit(emptyList()) }
        ) { owned, supervised ->
            (owned + supervised)
                .distinctBy { it.id }
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }
            .catch { emit(emptyList()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val myEmployeeRequestsState: StateFlow<List<EmployeeRequest>> =
        repository.observeMyEmployeeRequests(currentUserId)
            .catch { err ->
                Log.w(TAG, "Error observing my employee requests", unwrapFirestoreError(err))
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val teamEmployeeRequestsState: StateFlow<List<EmployeeRequest>> =
        combine(
            repository.observeCompanyEmployeeRequests(currentUserId).catch { emit(emptyList()) },
            repository.observeSupervisedEmployeeRequests(currentUserId).catch { emit(emptyList()) }
        ) { owned, supervised ->
            (owned + supervised)
                .distinctBy { it.id }
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }
            .catch { emit(emptyList()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    fun openOrCreateCompanyGroupDm(
        companyName: String,
        onReady: (String) -> Unit
    ) {
        val me = effectiveMyProfile()
        val caps = staffCapabilities.value
        if (!me.canManageCompanySubAccounts(caps.tier)) {
            _snackbarEvents.tryEmit("VIP Pro or Business Account membership is required to create a Company Workspace.")
            return
        }
        viewModelScope.launch {
            repository.ensureOrCreateCompanyGroupThread(
                ownerProfile = me,
                ownerTier = caps.tier,
                companyName = companyName.ifBlank { "${me.effectiveDisplayName()} Team" }
            ).onSuccess { threadId ->
                onReady(threadId)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not open Company Group DM")
            }
        }
    }

    fun createCompanySubAccount(
        companyName: String,
        subName: String,
        roleTitle: String,
        onCreated: (CompanySubAccount) -> Unit = {},
        onBusinessUpgradeRequired: () -> Unit = {}
    ) {
        val me = effectiveMyProfile()
        val caps = staffCapabilities.value
        if (!me.canManageCompanySubAccounts(caps.tier)) {
            _snackbarEvents.tryEmit("VIP Pro or Business Account membership is required to create sub-names.")
            return
        }
        viewModelScope.launch {
            repository.createCompanySubAccount(
                ownerProfile = me,
                ownerTier = caps.tier,
                companyName = companyName,
                subName = subName,
                roleTitle = roleTitle
            ).onSuccess { created ->
                _snackbarEvents.tryEmit(
                    "Created \"${created.subName}\" · Code: ${created.companyCode} · Unique PIN: ${created.joinPin}"
                )
                onCreated(created)
            }.onFailure { err ->
                val msg = err.message ?: "Could not create sub-name"
                if (msg.startsWith("BUSINESS_UPGRADE_REQUIRED")) {
                    onBusinessUpgradeRequired()
                } else {
                    _snackbarEvents.tryEmit(msg)
                }
            }
        }
    }

    fun updateCompanySubAccountCapabilities(
        subAccount: CompanySubAccount,
        pttEnabled: Boolean,
        messagingEnabled: Boolean,
        micEnabled: Boolean,
        videoEnabled: Boolean
    ) {
        viewModelScope.launch {
            repository.updateCompanySubAccountCapabilities(
                subAccount = subAccount,
                pttEnabled = pttEnabled,
                messagingEnabled = messagingEnabled,
                micEnabled = micEnabled,
                videoEnabled = videoEnabled
            ).onSuccess {
                _snackbarEvents.tryEmit("Updated permissions for \"${subAccount.subName}\".")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not update sub-account permissions")
            }
        }
    }

    fun joinBusinessStaffHelp(
        thread: DirectThread,
        invisible: Boolean = false,
        onEntered: (String) -> Unit
    ) {
        if (!staffCapabilities.value.isStaff) {
            _snackbarEvents.tryEmit("Only VOX Support Staff and App Admins can enter Group DM Help & Report sessions.")
            return
        }
        val me = effectiveMyProfile()
        val myTier = staffCapabilities.value.tier
        viewModelScope.launch {
            repository.joinBusinessStaffHelp(
                thread = thread,
                staffName = me.effectiveDisplayName(),
                staffTier = myTier,
                invisible = invisible
            )
                .onSuccess {
                    val label = thread.groupName.ifBlank { "Group DM" }
                    _snackbarEvents.tryEmit(
                        if (invisible) "Entered $label in Invisible Staff Mode."
                        else "Entered $label visibly to assist."
                    )
                    onEntered(thread.id)
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not enter Group DM")
                }
        }
    }

    fun endBusinessStaffHelp(threadId: String) {
        val me = effectiveMyProfile()
        val myTier = staffCapabilities.value.tier
        viewModelScope.launch {
            repository.endBusinessStaffHelp(
                threadId = threadId,
                actorName = me.effectiveDisplayName(),
                staffTier = myTier
            )
                .onSuccess {
                    _snackbarEvents.tryEmit("Marked Resolved — Admin DM access is now closed.")
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not mark help session resolved")
                }
        }
    }

    fun staffRemoveUserFromBusinessAccount(
        businessOwnerId: String,
        targetUserId: String,
        targetName: String,
        reason: String,
        reportId: String = ""
    ) {
        val caps = staffCapabilities.value
        if (!caps.isStaff) {
            _snackbarEvents.tryEmit("Only VOX Support Staff and App Admins can perform this action.")
            return
        }
        viewModelScope.launch {
            repository.staffRemoveUserFromBusinessAccount(
                businessOwnerId = businessOwnerId,
                targetUserId = targetUserId,
                targetName = targetName,
                reason = reason,
                actorTier = caps.tier
            ).onSuccess {
                if (reportId.isNotBlank()) {
                    repository.resolveSafetyReport(
                        reportId = reportId,
                        newStatus = ReportStatus.RESOLVED,
                        resolutionNote = "Removed $targetName from the Business Account and permanently revoked their unique PIN."
                    )
                }
                _snackbarEvents.tryEmit("Removed $targetName from the Business Account and disabled their unique PIN.")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not remove user from Business Account")
            }
        }
    }

    fun adminBanReportedUserDevice(
        targetUserId: String,
        targetName: String,
        reason: String,
        reportId: String = ""
    ) {
        if (!staffCapabilities.value.isAdmin) {
            _snackbarEvents.tryEmit("Only App Admins can ban a user's device.")
            return
        }
        val me = effectiveMyProfile()
        viewModelScope.launch {
            repository.adminBanReportedUserDevice(
                targetUserId = targetUserId,
                targetName = targetName,
                reason = reason,
                adminName = me.effectiveDisplayName()
            ).onSuccess {
                if (reportId.isNotBlank()) {
                    repository.resolveSafetyReport(
                        reportId = reportId,
                        newStatus = ReportStatus.RESOLVED,
                        resolutionNote = "Device banned by App Admin (${me.effectiveDisplayName()}): $reason"
                    )
                }
                _snackbarEvents.tryEmit("Device banned for $targetName — they cannot sign in again on any email.")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not ban user's device")
            }
        }
    }

    fun startCompanySubOneOnOneDm(
        otherUserId: String,
        otherName: String,
        otherColorHex: String = "#0088FF",
        otherTier: StaffTier = StaffTier.USER,
        onThreadReady: (String) -> Unit
    ) {
        val me = effectiveMyProfile()
        if (!me.companySubAccount || me.parentCompanyOwnerId.isBlank() || me.companyThreadId.isBlank()) {
            _snackbarEvents.tryEmit("Only active company sub-accounts can start company 1-on-1 DMs.")
            return
        }
        viewModelScope.launch {
            repository.startOrGetCompanySubOneOnOneDm(
                myProfile = me,
                myTier = staffCapabilities.value.tier,
                companyOwnerId = me.parentCompanyOwnerId,
                otherUserId = otherUserId,
                otherName = otherName,
                otherColorHex = otherColorHex,
                otherTier = otherTier
            ).onSuccess { threadId ->
                onThreadReady(threadId)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not open 1-on-1 company DM")
            }
        }
    }

    fun banCompanySubAccount(subAccount: CompanySubAccount, reason: String) {
        viewModelScope.launch {
            repository.banCompanySubAccount(subAccount, reason)
                .onSuccess {
                    _snackbarEvents.tryEmit("Banned \"${subAccount.subName}\" from your Company Workspace.")
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not ban sub-account")
                }
        }
    }

    fun suspendCompanySubAccount(
        subAccount: CompanySubAccount,
        durationMillis: Long,
        reason: String
    ) {
        viewModelScope.launch {
            repository.suspendCompanySubAccount(subAccount, durationMillis, reason)
                .onSuccess {
                    val label = if (durationMillis == 0L) "Lifted suspension for \"${subAccount.subName}\"."
                    else "Suspended \"${subAccount.subName}\"."
                    _snackbarEvents.tryEmit(label)
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not update sub-account suspension")
                }
        }
    }

    fun buzzCompanySubAccountPhone(subAccount: CompanySubAccount, message: String) {
        val me = effectiveMyProfile()
        viewModelScope.launch {
            repository.buzzCompanySubAccountPhone(
                subAccount = subAccount,
                ownerName = me.effectiveDisplayName(),
                message = message
            ).onSuccess {
                _snackbarEvents.tryEmit("Buzzed ${subAccount.subName}'s phone!")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not buzz employee phone")
            }
        }
    }

    fun observeSubAccountFileNotes(subAccountId: String): Flow<List<CompanySubAccountFileNote>> =
        repository.observeSubAccountFileNotes(subAccountId)
            .catch { err ->
                Log.w(TAG, "Error observing sub-account file notes $subAccountId", unwrapFirestoreError(err))
                emit(emptyList())
            }

    fun addSubAccountFileNote(
        subAccount: CompanySubAccount,
        category: String,
        note: String,
        onAdded: () -> Unit = {}
    ) {
        val me = effectiveMyProfile()
        viewModelScope.launch {
            repository.addSubAccountFileNote(
                subAccount = subAccount,
                authorName = me.effectiveDisplayName(),
                category = category,
                note = note
            ).onSuccess {
                _snackbarEvents.tryEmit("Saved private file note for ${subAccount.subName}.")
                onAdded()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not save file note")
            }
        }
    }

    fun deleteSubAccountFileNote(subAccountId: String, noteId: String) {
        viewModelScope.launch {
            repository.deleteSubAccountFileNote(subAccountId, noteId)
                .onSuccess {
                    _snackbarEvents.tryEmit("File note removed.")
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not delete file note")
                }
        }
    }

    fun claimCompanySubAccount(
        subNameInput: String,
        accessCodeInput: String,
        myEmail: String = initialEmail,
        onSuccess: (CompanySubAccount) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.claimCompanySubAccount(
                subNameInput = subNameInput,
                accessCodeInput = accessCodeInput,
                myEmail = myEmail
            ).onSuccess { claimed ->
                _snackbarEvents.tryEmit("Signed into ${claimed.companyName} as ${claimed.subName}!")
                onSuccess(claimed)
            }.onFailure { err ->
                val msg = err.message ?: "Could not link company sub-account"
                _snackbarEvents.tryEmit(msg)
                onError(msg)
            }
        }
    }

    fun saveCompanyCodeAndPin(
        companyName: String,
        companyCodeInput: String,
        pinInput: String,
        ownerEmail: String = initialEmail,
        onSaved: (CompanyCode) -> Unit = {}
    ) {
        val me = effectiveMyProfile()
        val caps = staffCapabilities.value
        viewModelScope.launch {
            repository.saveCompanyCodeAndPin(
                ownerProfile = me,
                ownerTier = caps.tier,
                ownerEmail = ownerEmail.ifBlank { initialEmail },
                companyName = companyName,
                companyCodeInput = companyCodeInput,
                pinInput = pinInput
            ).onSuccess { saved ->
                _snackbarEvents.tryEmit("Company Code ${saved.companyCode} & PIN saved!")
                onSaved(saved)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not save Company Code & PIN")
            }
        }
    }

    fun joinCompanyWithCodeAndPin(
        companyCodeInput: String,
        pinInput: String,
        firstName: String,
        lastName: String,
        myEmail: String = initialEmail,
        onSuccess: (CompanySubAccount) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.joinCompanyWithCodeAndPin(
                companyCodeInput = companyCodeInput,
                pinInput = pinInput,
                firstNameInput = firstName,
                lastNameInput = lastName,
                myEmail = myEmail
            ).onSuccess { joined ->
                _snackbarEvents.tryEmit("Joined ${joined.companyName} as ${joined.subName}!")
                onSuccess(joined)
            }.onFailure { err ->
                val msg = err.message ?: "Could not join company with Code & PIN"
                _snackbarEvents.tryEmit(msg)
                onError(msg)
            }
        }
    }

    fun revokeCompanySubAccount(subAccount: CompanySubAccount) {
        viewModelScope.launch {
            repository.revokeCompanySubAccount(subAccount)
                .onSuccess {
                    _snackbarEvents.tryEmit("Revoked sub-account \"${subAccount.subName}\".")
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not revoke sub-account")
                }
        }
    }

    fun setCompanySubAccountSupervisor(
        thread: DirectThread,
        targetUserId: String,
        targetName: String,
        makeSupervisor: Boolean
    ) {
        viewModelScope.launch {
            repository.setGroupDmSupervisor(thread, targetUserId, targetName, makeSupervisor)
                .onSuccess {
                    _snackbarEvents.tryEmit(
                        if (makeSupervisor) "$targetName appointed as Supervisor (Group Admin)."
                        else "Removed $targetName as Supervisor."
                    )
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not update supervisor")
                }
        }
    }

    fun setDoNotDisturb(enabled: Boolean) {
        val me = effectiveMyProfile()
        viewModelScope.launch {
            repository.setDoNotDisturb(enabled, me.subAccountId)
                .onSuccess {
                    _snackbarEvents.tryEmit(
                        if (enabled) "Do Not Disturb ON — Urgent work alerts will still come through."
                        else "Do Not Disturb OFF — All alerts restored."
                    )
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not update Do Not Disturb")
                }
        }
    }

    fun updateSubAccountDisplayName(newName: String, onSaved: () -> Unit = {}) {
        val me = effectiveMyProfile()
        viewModelScope.launch {
            repository.updateSubAccountDisplayName(
                newDisplayName = newName,
                subAccountId = me.subAccountId,
                companyThreadId = me.companyThreadId
            )
                .onSuccess {
                    _snackbarEvents.tryEmit("Display name updated to \"${newName.trim()}\".")
                    onSaved()
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not update display name")
                }
        }
    }

    fun sendWorkOrder(
        companyOwnerId: String,
        companyThreadId: String,
        supervisorUids: List<String>,
        targetUserId: String,
        targetName: String,
        orderType: WorkOrderType,
        priority: WorkOrderPriority,
        title: String,
        body: String,
        onSent: () -> Unit = {}
    ) {
        val me = effectiveMyProfile()
        val senderRole = if (companyOwnerId == currentUserId) "OWNER" else "SUPERVISOR"
        viewModelScope.launch {
            repository.sendWorkOrder(
                companyOwnerId = companyOwnerId,
                threadId = companyThreadId,
                supervisorUids = supervisorUids,
                senderName = me.effectiveDisplayName(),
                senderRole = senderRole,
                targetUserId = targetUserId,
                targetName = targetName,
                orderType = orderType,
                priority = priority,
                title = title,
                body = body
            ).onSuccess {
                val label = if (priority == WorkOrderPriority.URGENT) "URGENT ${orderType.label}" else orderType.label
                _snackbarEvents.tryEmit("$label sent to $targetName.")
                onSent()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not send work order")
            }
        }
    }

    fun updateWorkOrderStatus(orderId: String, status: WorkOrderStatus) {
        viewModelScope.launch {
            repository.updateWorkOrderStatus(orderId, status)
                .onSuccess {
                    val msg = when (status) {
                        WorkOrderStatus.ACKNOWLEDGED -> "Work order acknowledged."
                        WorkOrderStatus.COMPLETED -> "Work order marked completed!"
                        WorkOrderStatus.OPEN -> "Work order updated."
                    }
                    _snackbarEvents.tryEmit(msg)
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not update work order")
                }
        }
    }

    fun submitEmployeeRequest(
        companyOwnerId: String,
        companyThreadId: String,
        supervisorUids: List<String>,
        category: EmployeeRequestCategory,
        subject: String,
        details: String,
        urgent: Boolean,
        onSubmitted: () -> Unit = {}
    ) {
        val me = effectiveMyProfile()
        viewModelScope.launch {
            repository.submitEmployeeRequest(
                companyOwnerId = companyOwnerId,
                threadId = companyThreadId,
                supervisorUids = supervisorUids,
                requesterName = me.effectiveDisplayName(),
                category = category,
                subject = subject,
                details = details,
                urgent = urgent
            ).onSuccess {
                _snackbarEvents.tryEmit("Request submitted to your Company Owner & Supervisors.")
                onSubmitted()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not submit request")
            }
        }
    }

    fun reviewEmployeeRequest(
        requestId: String,
        status: EmployeeRequestStatus,
        note: String,
        onReviewed: () -> Unit = {}
    ) {
        val me = effectiveMyProfile()
        viewModelScope.launch {
            repository.reviewEmployeeRequest(
                requestId = requestId,
                status = status,
                reviewerName = me.effectiveDisplayName(),
                note = note
            ).onSuccess {
                _snackbarEvents.tryEmit("Request marked as ${status.label}.")
                onReviewed()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not update request")
            }
        }
    }

    fun staffLiftDeviceSuspension(
        deviceHash: String,
        targetUserId: String,
        targetName: String,
        note: String = "5-day bounce-evasion device suspension lifted by VOX Staff."
    ) {
        val caps = staffCapabilities.value
        if (!caps.isStaff) {
            _snackbarEvents.tryEmit("VOX Staff privileges required.")
            return
        }
        val actorName = effectiveMyProfile().effectiveDisplayName()
        viewModelScope.launch {
            repository.staffLiftDeviceSuspension(
                deviceHash = deviceHash,
                targetUserId = targetUserId,
                actorName = actorName,
                actorTier = caps.tier,
                note = note
            ).onSuccess {
                _snackbarEvents.tryEmit("Lifted 5-day device suspension for ${targetName.ifBlank { "user" }}.")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not lift device suspension")
            }
        }
    }

    suspend fun acceptIncomingVoiceCallSignal(thread: DirectThread): Result<Unit> {
        return repository.acceptDirectThreadVoiceCall(thread)
    }

    fun rejectIncomingVoiceCallSignal(thread: DirectThread) {
        viewModelScope.launch {
            repository.rejectDirectThreadVoiceCall(thread)
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not decline call")
                }
        }
    }

    fun endVoiceCallSignal(
        thread: DirectThread,
        expectedCallId: String? = null,
        forceEndSession: Boolean = false
    ) {
        viewModelScope.launch {
            repository.endDirectThreadVoiceCall(
                thread = thread,
                expectedCallId = expectedCallId,
                endedByName = currentActorName(),
                forceEndSession = forceEndSession
            )
        }
    }

    fun setDirectThreadVideoBroadcast(threadId: String, broadcasting: Boolean) {
        if (threadId.isBlank()) return
        viewModelScope.launch {
            runCatching {
                repository.setDirectThreadVideoBroadcasting(threadId, broadcasting = broadcasting)
            }
        }
    }

    suspend fun loadUserActivityLimitPeek(targetUserId: String): Result<UserActivityLimitPeek> {
        val caps = realStaffCapabilities.value
        if (!caps.isStaff) {
            return Result.failure(IllegalStateException("Staff or Admin privileges required."))
        }
        return repository.loadUserActivityLimitPeek(
            targetUserId = targetUserId,
            callerIsAdmin = caps.isAdmin
        )
    }

    fun publishGlobalChatNotice(
        category: GlobalNoticeCategory,
        targetScope: GlobalNoticeTarget,
        title: String,
        message: String,
        durationMinutes: Long,
        onDone: (Boolean) -> Unit = {}
    ) {
        val caps = realStaffCapabilities.value
        if (!caps.isAdmin) {
            _snackbarEvents.tryEmit("Only Admins can broadcast room/DM notices.")
            onDone(false)
            return
        }
        viewModelScope.launch {
            repository.publishGlobalChatNotice(
                category = category,
                targetScope = targetScope,
                title = title,
                message = message,
                durationMinutes = durationMinutes,
                senderName = currentActorName(),
                senderTier = caps.tier
            ).onSuccess {
                _snackbarEvents.tryEmit("Live ${category.label} banner pushed across ${targetScope.label}!")
                onDone(true)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not publish notice banner")
                onDone(false)
            }
        }
    }

    fun clearGlobalChatNotice(onDone: () -> Unit = {}) {
        val caps = realStaffCapabilities.value
        if (!caps.isAdmin) {
            _snackbarEvents.tryEmit("Only Admins can clear status notices.")
            return
        }
        viewModelScope.launch {
            repository.clearGlobalChatNotice(
                actorName = currentActorName(),
                actorTier = caps.tier
            ).onSuccess {
                _snackbarEvents.tryEmit("Active Rooms/DMs status banner cleared.")
                onDone()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.message ?: "Could not clear banner")
            }
        }
    }

    suspend fun loadUserCurrentSessions(targetUserId: String): Result<UserCurrentSessionsSnapshot> {
        val caps = realStaffCapabilities.value
        if (!caps.isAdmin) {
            return Result.failure(SecurityException("Only Admins can view user live sessions."))
        }
        return repository.loadUserCurrentSessions(targetUserId)
    }

    suspend fun loadUserDirectThreadsInvisible(targetUserId: String): Result<List<DirectThread>> {
        val caps = realStaffCapabilities.value
        if (!caps.isAdmin) {
            return Result.failure(SecurityException("Only Admins can view user DMs invisibly."))
        }
        return repository.loadUserDirectThreadsInvisible(targetUserId)
    }

    suspend fun loadDirectThreadMessagesInvisible(threadId: String): Result<List<DirectMessage>> {
        val caps = realStaffCapabilities.value
        if (!caps.isAdmin) {
            return Result.failure(SecurityException("Only Admins can view DM chat history invisibly."))
        }
        return repository.loadDirectThreadMessagesInvisible(threadId)
    }

    fun startOwnerInvisiblePttListenIn(
        context: android.content.Context,
        threadId: String,
        title: String
    ) {
        val caps = realStaffCapabilities.value
        if (!caps.isAdmin) {
            _snackbarEvents.tryEmit("Only Admins can listen in on PTT sessions invisibly.")
            return
        }
        val uid = currentUserId
        if (uid.isBlank() || threadId.isBlank()) return
        com.example.media.LivePttSessionManager.startOwnerInvisiblePttListenIn(
            context = context.applicationContext,
            threadId = threadId,
            title = title,
            ownerUserId = uid
        )
    }

    fun followUser(targetUserId: String, displayName: String = "") {
        val cleanTarget = targetUserId.trim()
        if (cleanTarget.isBlank() || cleanTarget == currentUserId) return
        viewModelScope.launch {
            repository.followUser(cleanTarget)
                .onSuccess {
                    val label = displayName.trim().ifBlank { "user" }
                    _snackbarEvents.tryEmit("Following $label!")
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.message ?: "Could not follow user right now.")
                }
        }
    }

    fun recordProfileViewIfNeeded(targetUserId: String) {
        val cleanTarget = targetUserId.trim()
        if (cleanTarget.isBlank() || cleanTarget == currentUserId) return
        val viewerProfile = (userProfileState.value as? UiState.Success)?.data ?: return
        val viewerTier = staffCapabilities.value.tier
        viewModelScope.launch {
            repository.recordProfileView(
                targetUserId = cleanTarget,
                viewerProfile = viewerProfile,
                viewerTier = viewerTier
            ).onFailure { err ->
                Log.w(TAG, "recordProfileView failed for target=$cleanTarget", err)
            }
        }
    }

    fun recordPostViewIfNeeded(postId: String) {
        val cleanPostId = postId.trim()
        if (cleanPostId.isBlank() || currentUserId.isBlank()) return
        viewModelScope.launch {
            repository.recordPostView(cleanPostId).onFailure { err ->
                Log.w(TAG, "recordPostView failed for post=$cleanPostId", err)
            }
        }
    }

    fun recordReelViewIfNeeded(reelId: String) {
        val cleanReelId = reelId.trim()
        if (cleanReelId.isBlank() || currentUserId.isBlank()) return
        viewModelScope.launch {
            repository.recordReelView(cleanReelId).onFailure { err ->
                Log.w(TAG, "recordReelView failed for reel=$cleanReelId", err)
            }
        }
    }

    private companion object {
        const val TAG = "MainViewModel"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
