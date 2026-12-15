package com.example.media

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.util.Log
import com.example.data.DirectMessage
import com.example.data.DirectThread
import com.example.notifications.DirectMessageNotificationPrefs
import com.example.notifications.FriendCustomizationPrefs
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference

/**
 * Emitted when a friend replies "✅ 10-4, go ahead" to a Ping/Knock so the original
 * sender's lockscreen can automatically focus that contact as the active PTT reply target.
 */
data class PingAcceptedTarget(
    val threadId: String,
    val peerName: String,
    val timestampMillis: Long
)

/**
 * Cleanly isolated helper for VOX's lightweight "Ping / Knock" radio chirp nudge:
 * - 30-second anti-spam cooldown per DM thread
 * - Soft ToneGenerator confirmation & double-chirp synthesis with deterministic resource cleanup
 * - Strict respect for Android Do Not Disturb, Phone Silent/Vibrate mode, VOX DND, and VOX PTT Silent Mode
 * - Deduplicated incoming Ping & "10-4, go ahead" detection without triggering loud TTS or voice auto-play
 */
object PingKnockManager {
    private const val TAG = "PingKnockManager"

    const val PING_MESSAGE_TEXT = "📡 Pinged — Are you free to talk?"
    const val PING_ACCEPTED_REPLY_TEXT = "✅ 10-4, go ahead"
    const val PING_BUSY_REPLY_TEXT = "Busy — talk later"

    const val COOLDOWN_MS = 30_000L
    private const val PREFS_NAME = "vox_ping_knock_prefs"
    private const val KEY_LAST_EVENT_PREFIX = "last_ping_event_"
    private const val FRESHNESS_WINDOW_MS = 90_000L

    private val processStartMillis: Long = System.currentTimeMillis()
    private val lastSentAtByThread = ConcurrentHashMap<String, Long>()
    private val activeToneRef = AtomicReference<ToneGenerator?>(null)
    private val toneExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "vox-ping-knock-tone").apply { isDaemon = true }
    }

    private val _pingAcceptedTarget = MutableSharedFlow<PingAcceptedTarget>(extraBufferCapacity = 4)
    val pingAcceptedTarget: SharedFlow<PingAcceptedTarget> = _pingAcceptedTarget.asSharedFlow()

    fun stripSenderPrefix(rawText: String): String {
        val trimmed = rawText.trim()
        return when {
            trimmed.startsWith("You: ") -> trimmed.removePrefix("You: ").trim()
            else -> trimmed
        }
    }

    fun isPingKnockMessage(text: String, messageType: String = ""): Boolean {
        if (messageType.equals(DirectMessage.TYPE_PING, ignoreCase = true)) return true
        val cleaned = stripSenderPrefix(text)
        return cleaned.startsWith("📡 Pinged") ||
            cleaned.equals(PING_MESSAGE_TEXT, ignoreCase = true)
    }

    fun isPingAcceptedReply(text: String): Boolean {
        val cleaned = stripSenderPrefix(text)
        return cleaned.startsWith(PING_ACCEPTED_REPLY_TEXT, ignoreCase = true) ||
            cleaned.equals("10-4, go ahead", ignoreCase = true)
    }

    fun formatIncomingPingDisplay(senderName: String): String {
        val safeName = senderName.trim().ifBlank { "Friend" }
        return "📡 $safeName knocked: Are you free to talk?"
    }

    fun remainingCooldownSeconds(
        threadId: String,
        nowMs: Long = System.currentTimeMillis()
    ): Int {
        if (threadId.isBlank()) return 0
        val lastSent = lastSentAtByThread[threadId] ?: return 0
        val elapsed = nowMs - lastSent
        if (elapsed >= COOLDOWN_MS) return 0
        val remainingMs = COOLDOWN_MS - elapsed
        return ((remainingMs + 999L) / 1000L).toInt().coerceIn(1, 30)
    }

    /**
     * Atomically reserves the 30-second ping cooldown for [threadId].
     * Returns `0` if sending is permitted, or remaining wait seconds (`1..30`) if cooling down.
     */
    @Synchronized
    fun tryAcquireSendCooldown(
        threadId: String,
        nowMs: Long = System.currentTimeMillis()
    ): Int {
        if (threadId.isBlank()) return 0
        val remaining = remainingCooldownSeconds(threadId, nowMs)
        if (remaining > 0) return remaining
        lastSentAtByThread[threadId] = nowMs
        return 0
    }

    @Synchronized
    fun releaseCooldownOnFailure(threadId: String) {
        if (threadId.isBlank()) return
        lastSentAtByThread.remove(threadId)
    }

    fun formatCooldownNotice(remainingSec: Int): String {
        val sec = remainingSec.coerceIn(1, 30)
        return "Ping sent — wait ${sec}s to ping again"
    }

    /**
     * Checks VOX DND, VOX PTT Silent Mode, Android OS Do Not Disturb, and Android Ringer Mode.
     * Never allows audible tone playback when any DND or Silent/Vibrate mode is active.
     */
    fun canPlaySoftChirp(context: Context): Boolean {
        val appCtx = context.applicationContext
        if (DirectMessageNotificationPrefs.isLockScreenDndEnabled(appCtx)) return false
        if (LivePttSessionManager.isPttSilentMode.value) return false

        val audioManager = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (audioManager != null && audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL) {
            return false
        }

        val notifManager = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (notifManager != null) {
            val filter = runCatching { notifManager.currentInterruptionFilter }
                .getOrDefault(NotificationManager.INTERRUPTION_FILTER_ALL)
            if (filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
                filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
            ) {
                return false
            }
        }
        return true
    }

    /**
     * Plays a soft local confirmation chirp when the sender triggers a Ping/Knock.
     */
    fun playSenderConfirmationChirp(context: Context) {
        if (!canPlaySoftChirp(context)) return
        playToneSequence(
            volumePercent = 36,
            steps = listOf(ToneStep(toneType = ToneGenerator.TONE_PROP_BEEP, durationMs = 85))
        )
    }

    /**
     * Plays a soft, distinctive double-chirp radio knock for the recipient.
     */
    fun playRecipientDoubleChirp(context: Context) {
        if (!canPlaySoftChirp(context)) return
        playToneSequence(
            volumePercent = 40,
            steps = listOf(
                ToneStep(toneType = ToneGenerator.TONE_PROP_BEEP, durationMs = 80, pauseAfterMs = 90L),
                ToneStep(toneType = ToneGenerator.TONE_PROP_ACK, durationMs = 100)
            )
        )
    }

    /**
     * Plays a crisp confirmation chirp when "10-4, Go Ahead" is tapped or received back by the sender.
     */
    fun playReplyConfirmationChirp(context: Context) {
        if (!canPlaySoftChirp(context)) return
        playToneSequence(
            volumePercent = 44,
            steps = listOf(ToneStep(toneType = ToneGenerator.TONE_PROP_ACK, durationMs = 110))
        )
    }

    /**
     * Releases any active ToneGenerator immediately.
     */
    fun releaseActiveTone() {
        val current = activeToneRef.getAndSet(null)
        if (current != null) {
            runCatching { current.stopTone() }
            runCatching { current.release() }
        }
    }

    /**
     * Handles incoming DM thread updates for Ping/Knock nudges and "10-4, go ahead" replies.
     *
     * Returns `true` when the thread's latest message is a Ping/Knock or "10-4, go ahead" reply
     * so callers avoid triggering loud TTS or aggressive notification tones for it.
     */
    fun handleIncomingThreadUpdate(
        context: Context,
        currentUserId: String,
        thread: DirectThread
    ): Boolean {
        if (thread.id.isBlank() || currentUserId.isBlank() || thread.voxOfficial) return false
        if (thread.hasAnyBlock() || thread.isUserKicked(currentUserId)) return false

        val lastText = thread.lastMessageText.trim()
        val isPing = isPingKnockMessage(lastText)
        val isGoAheadReply = isPingAcceptedReply(lastText)
        if (!isPing && !isGoAheadReply) return false

        // Ignore our own outbound messages, but still suppress any redundant self-alerting.
        if (thread.lastMessageSenderId.isBlank() || thread.lastMessageSenderId == currentUserId) {
            return isPing
        }
        if (!thread.isUnreadFor(currentUserId)) {
            return isPing
        }

        val appCtx = context.applicationContext
        val eventKey = DirectMessageNotificationPrefs.buildMessageKey(thread)
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val prefKey = "${KEY_LAST_EVENT_PREFIX}${currentUserId}_${thread.id}"
        val prevKey = prefs.getString(prefKey, "").orEmpty()
        if (eventKey == prevKey) {
            return isPing
        }
        prefs.edit().putString(prefKey, eventKey).apply()

        val updatedMs = thread.updatedAt?.toDate()?.time ?: 0L
        val nowMs = System.currentTimeMillis()
        // Never chirp for old unread pings/replies that predate this app launch or are stale.
        if (updatedMs > 0L && (updatedMs < processStartMillis - 5_000L || nowMs - updatedMs > FRESHNESS_WINDOW_MS)) {
            return isPing
        }

        if (isPing) {
            playRecipientDoubleChirp(appCtx)
            return true
        }

        if (isGoAheadReply) {
            playReplyConfirmationChirp(appCtx)
            val senderUid = thread.lastMessageSenderId
            val basePeerName = if (thread.isGroup) {
                thread.displayTitle(currentUserId).ifBlank { "Group DM" }
            } else {
                thread.otherName(currentUserId).ifBlank { "Friend" }
            }
            val resolvedPeerName = FriendCustomizationPrefs.resolveDisplayName(
                context = appCtx,
                friendUserId = senderUid,
                fallbackName = basePeerName
            )
            _pingAcceptedTarget.tryEmit(
                PingAcceptedTarget(
                    threadId = thread.id,
                    peerName = resolvedPeerName,
                    timestampMillis = if (updatedMs > 0L) updatedMs else nowMs
                )
            )
            return true
        }

        return false
    }

    private data class ToneStep(
        val toneType: Int,
        val durationMs: Int,
        val pauseAfterMs: Long = 0L
    )

    private fun playToneSequence(
        volumePercent: Int,
        steps: List<ToneStep>
    ) {
        if (steps.isEmpty()) return
        runCatching {
            toneExecutor.execute {
                releaseActiveTone()
                var toneGen: ToneGenerator? = null
                try {
                    toneGen = ToneGenerator(
                        AudioManager.STREAM_NOTIFICATION,
                        volumePercent.coerceIn(10, 60)
                    )
                    activeToneRef.set(toneGen)
                    steps.forEach { step ->
                        if (activeToneRef.get() !== toneGen) return@execute
                        toneGen.startTone(step.toneType, step.durationMs)
                        val sleepMs = step.durationMs.toLong() + step.pauseAfterMs + 25L
                        try {
                            Thread.sleep(sleepMs)
                        } catch (_: InterruptedException) {
                            return@execute
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Unable to play Ping/Knock tone", e)
                } finally {
                    if (toneGen != null) {
                        activeToneRef.compareAndSet(toneGen, null)
                        runCatching { toneGen.stopTone() }
                        runCatching { toneGen.release() }
                    }
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "Failed to schedule Ping/Knock tone", err)
        }
    }
}
