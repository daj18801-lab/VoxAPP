package com.example.ui.screens.tester

import com.example.auth.TesterTier
import com.example.data.PttChirpStyle
import com.example.data.PttThemeStyle
import com.example.data.Reel
import com.example.data.RoomVisibility
import com.example.notifications.LockScreenLayoutOption
import com.example.ui.theme.AppLayoutOption
import com.example.ui.theme.AppThemeOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

data class TesterChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val senderName: String,
    val isFromTester: Boolean,
    val text: String,
    val kind: MessageKind = MessageKind.TEXT,
    val durationSeconds: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    enum class MessageKind { TEXT, PTT_CLIP, VOICE_NOTE, CALL_LOG }
}

data class TesterChatThread(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val isGroup: Boolean = false,
    val memberNames: List<String> = emptyList(),
    val alwaysPttPinned: Boolean = false,
    val messages: List<TesterChatMessage> = emptyList(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class TesterStory(
    val id: String = UUID.randomUUID().toString(),
    val authorName: String,
    val text: String,
    val accentHex: String = "#0088FF",
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class TesterPostComment(
    val id: String = UUID.randomUUID().toString(),
    val authorName: String,
    val text: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class TesterPost(
    val id: String = UUID.randomUUID().toString(),
    val authorName: String,
    val text: String,
    val likedByTester: Boolean = false,
    val likeCount: Int = 0,
    val comments: List<TesterPostComment> = emptyList(),
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class TesterReel(
    val id: String = UUID.randomUUID().toString(),
    val authorName: String,
    val caption: String,
    val tag: String = "HD Clip",
    val isHdPriority: Boolean = false,
    val likedByTester: Boolean = false,
    val savedByTester: Boolean = false,
    val likeCount: Int = 0,
    val comments: List<TesterPostComment> = emptyList(),
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class TesterRoomMessage(
    val id: String = UUID.randomUUID().toString(),
    val senderName: String,
    val text: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class TesterRoom(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val topic: String,
    val visibility: RoomVisibility = RoomVisibility.PUBLIC,
    val maxCapacity: Int = 25,
    val micActive: Boolean = false,
    val messages: List<TesterRoomMessage> = emptyList(),
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class TesterSandboxState(
    val sessionId: String = "",
    val username: String = "",
    val bio: String = "",
    val tier: TesterTier = TesterTier.FREE,
    val customNameColorHex: String = "",
    val selectedTheme: AppThemeOption = AppThemeOption.PURE_WHITE_BLUE,
    val selectedLayout: AppLayoutOption = AppLayoutOption.FLOATING_PILL,
    val selectedLockScreenLayout: LockScreenLayoutOption = LockScreenLayoutOption.MATCH_APP_LAYOUT,
    val selectedPttTheme: PttThemeStyle = PttThemeStyle.CLASSIC,
    val usePttAccentOverride: Boolean = false,
    val selectedPttChirp: PttChirpStyle = PttChirpStyle.STANDARD,
    val threads: List<TesterChatThread> = emptyList(),
    val stories: List<TesterStory> = emptyList(),
    val posts: List<TesterPost> = emptyList(),
    val reels: List<TesterReel> = emptyList(),
    val rooms: List<TesterRoom> = emptyList(),
    val totalActionsCreated: Int = 0
) {
    val activeProTier get() = tier.proTier

    val effectiveTheme: AppThemeOption
        get() = AppThemePreferencesSafeResolve(
            selected = selectedTheme,
            allowCustomThemes = activeProTier.hasCustomAppThemes
        )

    val effectiveLayout: AppLayoutOption
        get() = if (tier == TesterTier.VIP_PRO || !selectedLayout.isVipOrStaffOnly) {
            selectedLayout
        } else {
            AppLayoutOption.FLOATING_PILL
        }

    val effectiveLockScreenLayout: LockScreenLayoutOption
        get() = if (tier == TesterTier.VIP_PRO || !selectedLockScreenLayout.requiresVipProOrStaff) {
            selectedLockScreenLayout
        } else {
            LockScreenLayoutOption.CLASSIC_WALKIE
        }

    val effectiveNameColorHex: String
        get() = if (tier == TesterTier.VIP_PRO) customNameColorHex else ""

    val pttMaxSeconds: Int
        get() = if (tier == TesterTier.FREE) 5 else 60

    val voiceNoteMaxSeconds: Int
        get() = activeProTier.voiceNoteMaxDurationSeconds

    val dailyReelLimit: Int
        get() = when (tier) {
            TesterTier.FREE -> Reel.FREE_DAILY_LIMIT
            TesterTier.VOX_PRO -> Reel.PRO_DAILY_LIMIT
            TesterTier.VIP_PRO -> Reel.VIP_PRO_DAILY_LIMIT
        }

    val maxStoriesLimit: Int?
        get() = if (activeProTier.hasUnlimitedStories) null else 2

    val pinnedAlwaysPttCount: Int
        get() = threads.count { it.alwaysPttPinned }

    companion object {
        private fun AppThemePreferencesSafeResolve(
            selected: AppThemeOption,
            allowCustomThemes: Boolean
        ): AppThemeOption {
            return if (!allowCustomThemes && selected.isProOnly) {
                if (selected.isDark) AppThemeOption.PITCH_BLACK_BLUE else AppThemeOption.PURE_WHITE_BLUE
            } else {
                selected
            }
        }
    }
}

/**
 * Isolated, strictly in-memory ephemeral sandbox for Tester Account sessions.
 * Never writes to Firestore or persistent user preferences.
 * Calling [wipeAll] on tester log-off deletes 100% of everything the tester created or customized.
 */
object TesterSandboxStore {
    private val _state = MutableStateFlow(TesterSandboxState())
    val state: StateFlow<TesterSandboxState> = _state.asStateFlow()

    fun ensureInitialized(sessionId: String, username: String, tier: TesterTier) {
        val current = _state.value
        if (current.sessionId == sessionId && current.sessionId.isNotBlank()) {
            if (current.tier != tier) {
                _state.update { it.copy(tier = tier) }
            }
            return
        }
        val starterThread = TesterChatThread(
            id = "sandbox_welcome_chat",
            title = "VOX Sandbox Bot",
            isGroup = false,
            memberNames = listOf(username, "VOX Sandbox Bot"),
            alwaysPttPinned = false,
            messages = listOf(
                TesterChatMessage(
                    senderName = "VOX Sandbox Bot",
                    isFromTester = false,
                    text = "Welcome $username! Switch between Free, VOX Pro, and VIP Pro anytime at the top to test PTT, Voice Notes, Group DMs, Stories, Reels, Live Rooms, Themes & Layouts. Everything here is deleted automatically when you log off."
                )
            )
        )
        _state.value = TesterSandboxState(
            sessionId = sessionId,
            username = username,
            bio = "Testing VOX features in sandbox mode.",
            tier = tier,
            threads = listOf(starterThread)
        )
    }

    fun setTier(tier: TesterTier) {
        _state.update { it.copy(tier = tier) }
    }

    fun updateBio(newBio: String) {
        _state.update {
            it.copy(
                bio = newBio.trim().take(160),
                totalActionsCreated = it.totalActionsCreated + 1
            )
        }
    }

    fun selectTheme(option: AppThemeOption): Result<Unit> {
        val current = _state.value
        if (option.isProOnly && !current.activeProTier.hasCustomAppThemes) {
            return Result.failure(
                IllegalStateException("Custom themes require VOX Pro or VIP Pro. Toggle your tier above to test!")
            )
        }
        _state.update {
            it.copy(
                selectedTheme = option,
                usePttAccentOverride = false,
                totalActionsCreated = it.totalActionsCreated + 1
            )
        }
        return Result.success(Unit)
    }

    fun selectLayout(option: AppLayoutOption): Result<Unit> {
        val current = _state.value
        if (option.isVipOrStaffOnly && current.tier != TesterTier.VIP_PRO) {
            return Result.failure(
                IllegalStateException("${option.label} requires VIP Pro. Toggle to VIP Pro above to test!")
            )
        }
        _state.update {
            it.copy(selectedLayout = option, totalActionsCreated = it.totalActionsCreated + 1)
        }
        return Result.success(Unit)
    }

    fun selectLockScreenLayout(option: LockScreenLayoutOption): Result<Unit> {
        val current = _state.value
        if (option.requiresVipProOrStaff && current.tier != TesterTier.VIP_PRO) {
            return Result.failure(
                IllegalStateException("${option.label} lock screen requires VIP Pro. Toggle to VIP Pro above to test!")
            )
        }
        _state.update {
            it.copy(selectedLockScreenLayout = option, totalActionsCreated = it.totalActionsCreated + 1)
        }
        return Result.success(Unit)
    }

    fun selectNameColor(hex: String): Result<Unit> {
        val current = _state.value
        if (hex.isNotBlank() && current.tier != TesterTier.VIP_PRO) {
            return Result.failure(
                IllegalStateException("Custom username colors require VIP Pro. Toggle to VIP Pro above to test!")
            )
        }
        _state.update {
            it.copy(customNameColorHex = hex, totalActionsCreated = it.totalActionsCreated + 1)
        }
        return Result.success(Unit)
    }

    fun selectPttTheme(theme: PttThemeStyle) {
        _state.update {
            it.copy(
                selectedPttTheme = theme,
                usePttAccentOverride = true,
                totalActionsCreated = it.totalActionsCreated + 1
            )
        }
    }

    fun selectPttChirp(chirp: PttChirpStyle) {
        _state.update {
            it.copy(selectedPttChirp = chirp, totalActionsCreated = it.totalActionsCreated + 1)
        }
    }

    fun createChatOrGroup(title: String, isGroup: Boolean, desiredMembers: Int): Result<TesterChatThread> {
        val current = _state.value
        val cleanTitle = title.trim().take(32)
        if (cleanTitle.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter a chat or group name."))
        }
        val maxGroup = current.activeProTier.maxGroupDmMembers
        if (isGroup && desiredMembers > maxGroup) {
            return Result.failure(
                IllegalStateException(
                    "${current.tier.label} supports up to $maxGroup Group DM members. Switch to VOX Pro (10) or VIP Pro (20) to test larger groups!"
                )
            )
        }
        val members = if (isGroup) {
            listOf(current.username) + (1 until desiredMembers.coerceAtLeast(2)).map { "Member $it" }
        } else {
            listOf(current.username, cleanTitle)
        }
        val thread = TesterChatThread(
            title = cleanTitle,
            isGroup = isGroup,
            memberNames = members,
            messages = listOf(
                TesterChatMessage(
                    senderName = "Sandbox",
                    isFromTester = false,
                    text = if (isGroup) {
                        "Created sandbox group \"$cleanTitle\" with ${members.size} members (${current.tier.label} max: $maxGroup)."
                    } else {
                        "Started sandbox chat with $cleanTitle."
                    }
                )
            )
        )
        _state.update {
            it.copy(
                threads = listOf(thread) + it.threads,
                totalActionsCreated = it.totalActionsCreated + 1
            )
        }
        return Result.success(thread)
    }

    fun toggleAlwaysPttPin(threadId: String): Result<Boolean> {
        val current = _state.value
        val target = current.threads.firstOrNull { it.id == threadId }
            ?: return Result.failure(IllegalArgumentException("Chat not found"))
        val maxPins = current.activeProTier.maxAlwaysPttDms
        val willPin = !target.alwaysPttPinned
        if (willPin && current.pinnedAlwaysPttCount >= maxPins) {
            return Result.failure(
                IllegalStateException(
                    "${current.tier.label} allows up to $maxPins Always-PTT DM slot(s). Toggle to VOX Pro (3) or VIP Pro (5) to pin more!"
                )
            )
        }
        _state.update { st ->
            st.copy(
                threads = st.threads.map {
                    if (it.id == threadId) it.copy(alwaysPttPinned = willPin) else it
                },
                totalActionsCreated = st.totalActionsCreated + 1
            )
        }
        return Result.success(willPin)
    }

    fun sendChatMessage(
        threadId: String,
        text: String,
        kind: TesterChatMessage.MessageKind = TesterChatMessage.MessageKind.TEXT,
        durationSeconds: Int = 0
    ): Result<Unit> {
        val current = _state.value
        val cleanText = text.trim().take(300)
        if (cleanText.isBlank()) return Result.failure(IllegalArgumentException("Message cannot be empty."))
        val msg = TesterChatMessage(
            senderName = current.username,
            isFromTester = true,
            text = cleanText,
            kind = kind,
            durationSeconds = durationSeconds
        )
        _state.update { st ->
            st.copy(
                threads = st.threads.map { t ->
                    if (t.id == threadId) {
                        t.copy(
                            messages = t.messages + msg,
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    } else {
                        t
                    }
                },
                totalActionsCreated = st.totalActionsCreated + 1
            )
        }
        return Result.success(Unit)
    }

    fun deleteChatThread(threadId: String) {
        _state.update { st ->
            st.copy(threads = st.threads.filterNot { it.id == threadId })
        }
    }

    fun addStory(text: String): Result<Unit> {
        val current = _state.value
        val clean = text.trim().take(120)
        if (clean.isBlank()) return Result.failure(IllegalArgumentException("Enter story text."))
        val limit = current.maxStoriesLimit
        if (limit != null && current.stories.size >= limit) {
            return Result.failure(
                IllegalStateException(
                    "Free tier allows up to $limit active stories. Switch to VOX Pro or VIP Pro for Unlimited Stories!"
                )
            )
        }
        val palette = listOf("#0088FF", "#EC4899", "#10B981", "#F59E0B", "#7C4DFF")
        val story = TesterStory(
            authorName = current.username,
            text = clean,
            accentHex = palette[current.stories.size % palette.size]
        )
        _state.update {
            it.copy(
                stories = listOf(story) + it.stories,
                totalActionsCreated = it.totalActionsCreated + 1
            )
        }
        return Result.success(Unit)
    }

    fun addPost(text: String): Result<Unit> {
        val current = _state.value
        val clean = text.trim().take(400)
        if (clean.isBlank()) return Result.failure(IllegalArgumentException("Write something to post."))
        val post = TesterPost(authorName = current.username, text = clean)
        _state.update {
            it.copy(
                posts = listOf(post) + it.posts,
                totalActionsCreated = it.totalActionsCreated + 1
            )
        }
        return Result.success(Unit)
    }

    fun togglePostLike(postId: String) {
        _state.update { st ->
            st.copy(
                posts = st.posts.map { p ->
                    if (p.id == postId) {
                        val next = !p.likedByTester
                        p.copy(likedByTester = next, likeCount = (p.likeCount + if (next) 1 else -1).coerceAtLeast(0))
                    } else p
                },
                totalActionsCreated = st.totalActionsCreated + 1
            )
        }
    }

    fun addPostComment(postId: String, commentText: String) {
        val clean = commentText.trim().take(180)
        if (clean.isBlank()) return
        val current = _state.value
        _state.update { st ->
            st.copy(
                posts = st.posts.map { p ->
                    if (p.id == postId) {
                        p.copy(comments = p.comments + TesterPostComment(authorName = current.username, text = clean))
                    } else p
                },
                totalActionsCreated = st.totalActionsCreated + 1
            )
        }
    }

    fun deletePost(postId: String) {
        _state.update { st -> st.copy(posts = st.posts.filterNot { it.id == postId }) }
    }

    fun addReel(caption: String, tag: String): Result<Unit> {
        val current = _state.value
        val clean = caption.trim().take(220)
        if (clean.isBlank()) return Result.failure(IllegalArgumentException("Enter a caption for your test Reel."))
        val limit = current.dailyReelLimit
        if (current.reels.size >= limit) {
            return Result.failure(
                IllegalStateException(
                    "${current.tier.label} allows $limit Reel(s)/day. Switch to VOX Pro (3/day) or VIP Pro (6/day) to test more!"
                )
            )
        }
        val reel = TesterReel(
            authorName = current.username,
            caption = clean,
            tag = tag.ifBlank { "Sandbox Reel" },
            isHdPriority = current.activeProTier.hasHdMediaPriority
        )
        _state.update {
            it.copy(
                reels = listOf(reel) + it.reels,
                totalActionsCreated = it.totalActionsCreated + 1
            )
        }
        return Result.success(Unit)
    }

    fun toggleReelLike(reelId: String) {
        _state.update { st ->
            st.copy(
                reels = st.reels.map { r ->
                    if (r.id == reelId) {
                        val next = !r.likedByTester
                        r.copy(likedByTester = next, likeCount = (r.likeCount + if (next) 1 else -1).coerceAtLeast(0))
                    } else r
                },
                totalActionsCreated = st.totalActionsCreated + 1
            )
        }
    }

    fun toggleReelSave(reelId: String) {
        _state.update { st ->
            st.copy(
                reels = st.reels.map { r ->
                    if (r.id == reelId) r.copy(savedByTester = !r.savedByTester) else r
                },
                totalActionsCreated = st.totalActionsCreated + 1
            )
        }
    }

    fun deleteReel(reelId: String) {
        _state.update { st -> st.copy(reels = st.reels.filterNot { it.id == reelId }) }
    }

    fun createRoom(title: String, topic: String, visibility: RoomVisibility, desiredCap: Int): Result<TesterRoom> {
        val current = _state.value
        val cleanTitle = title.trim().take(40)
        if (cleanTitle.isBlank()) return Result.failure(IllegalArgumentException("Enter a room title."))
        val maxCap = current.activeProTier.maxPrivateRoomUsers
        if (visibility == RoomVisibility.PRIVATE && desiredCap > maxCap) {
            return Result.failure(
                IllegalStateException(
                    "${current.tier.label} private rooms support up to $maxCap users. Switch to VOX Pro (50) or VIP Pro (75)!"
                )
            )
        }
        val room = TesterRoom(
            title = cleanTitle,
            topic = topic.trim().ifBlank { "Live Sandbox Stage" }.take(60),
            visibility = visibility,
            maxCapacity = desiredCap.coerceAtLeast(5),
            micActive = false,
            messages = listOf(
                TesterRoomMessage(
                    senderName = "Stage System",
                    text = "${current.username} launched sandbox room \"$cleanTitle\" (${visibility.label}, cap ${desiredCap.coerceAtLeast(5)})."
                )
            )
        )
        _state.update {
            it.copy(
                rooms = listOf(room) + it.rooms,
                totalActionsCreated = it.totalActionsCreated + 1
            )
        }
        return Result.success(room)
    }

    fun toggleRoomMic(roomId: String) {
        _state.update { st ->
            st.copy(
                rooms = st.rooms.map { r ->
                    if (r.id == roomId) r.copy(micActive = !r.micActive) else r
                },
                totalActionsCreated = st.totalActionsCreated + 1
            )
        }
    }

    fun sendRoomMessage(roomId: String, text: String) {
        val clean = text.trim().take(240)
        if (clean.isBlank()) return
        val current = _state.value
        _state.update { st ->
            st.copy(
                rooms = st.rooms.map { r ->
                    if (r.id == roomId) {
                        r.copy(messages = r.messages + TesterRoomMessage(senderName = current.username, text = clean))
                    } else r
                },
                totalActionsCreated = st.totalActionsCreated + 1
            )
        }
    }

    fun closeRoom(roomId: String) {
        _state.update { st -> st.copy(rooms = st.rooms.filterNot { it.id == roomId }) }
    }

    /**
     * Permanently erases all in-memory tester chats, posts, stories, reels, rooms, and settings.
     */
    fun wipeAll() {
        _state.value = TesterSandboxState()
    }
}
