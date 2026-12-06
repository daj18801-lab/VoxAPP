package com.example.media

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Plays real incoming phone ringtones + rhythmic vibration on the callee's device,
 * and a classic phone ringback tone on the caller's device while waiting for an answer.
 * Uses only normal Android audio/vibration APIs (zero sensitive permissions).
 */
object CallRingtoneEngine {

    private const val TAG = "CallRingtoneEngine"
    private val exceptionHandler = kotlinx.coroutines.CoroutineExceptionHandler { _, throwable ->
        Log.w(TAG, "Suppressed unhandled CallRingtoneEngine coroutine error", throwable)
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + exceptionHandler)

    private var activeRingtone: Ringtone? = null
    private var ringLoopJob: Job? = null
    private var ringbackJob: Job? = null
    private var activeToneGenerator: ToneGenerator? = null
    private var activeVibrator: Vibrator? = null
    private var activeCallId: String? = null
    private var activeMode: String? = null // "INCOMING" or "OUTGOING"

    fun startIncomingRing(context: Context, callId: String, callerUserId: String = "") {
        if (activeMode == "INCOMING" && activeCallId == callId && (activeRingtone != null || ringLoopJob?.isActive == true)) {
            return
        }
        stopAll()
        activeCallId = callId
        activeMode = "INCOMING"
        val appContext = context.applicationContext

        val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val ringerMode = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
        if (ringerMode == AudioManager.RINGER_MODE_SILENT) {
            return
        }

        // Start rhythmic phone vibration
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            activeVibrator = vibrator
            if (vibrator?.hasVibrator() == true) {
                val timings = longArrayOf(0L, 550L, 950L)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createWaveform(timings, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(timings, 0)
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "Unable to start incoming call vibration: ${err.message}")
        }

        if (ringerMode == AudioManager.RINGER_MODE_VIBRATE) {
            return
        }

        // If user assigned a custom ringtone for this friend, loop that distinctive ringtone!
        val customRing = if (callerUserId.isNotBlank()) {
            com.example.notifications.FriendCustomizationPrefs.getCallRingtone(appContext, callerUserId)
        } else {
            com.example.notifications.FriendAlertSound.DEFAULT
        }
        if (customRing != com.example.notifications.FriendAlertSound.DEFAULT) {
            ringLoopJob = scope.launch {
                while (isActive && activeMode == "INCOMING" && activeCallId == callId) {
                    PttChirpSoundEngine.playFriendRingtoneBurst(customRing)
                    delay(2_100L)
                }
            }
            return
        }

        // Start native system ringtone
        runCatching {
            val ringUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val ringtone = if (ringUri != null) {
                RingtoneManager.getRingtone(appContext, ringUri)
            } else {
                null
            }
            if (ringtone != null) {
                ringtone.audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ringtone.isLooping = true
                }
                ringtone.play()
                activeRingtone = ringtone
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
                    ringLoopJob = scope.launch {
                        while (isActive) {
                            delay(2_200L)
                            runCatching {
                                if (activeRingtone === ringtone && !ringtone.isPlaying) {
                                    ringtone.play()
                                }
                            }
                        }
                    }
                }
            } else {
                startFallbackRingTone()
            }
        }.onFailure { err ->
            Log.w(TAG, "Unable to start native ringtone, falling back to tone: ${err.message}")
            startFallbackRingTone()
        }
    }

    private fun startFallbackRingTone() {
        ringLoopJob?.cancel()
        ringLoopJob = scope.launch {
            runCatching {
                val tg = ToneGenerator(AudioManager.STREAM_RING, 80)
                activeToneGenerator = tg
                while (isActive) {
                    tg.startTone(ToneGenerator.TONE_SUP_RINGTONE, 1_500)
                    delay(3_200L)
                }
            }
        }
    }

    fun startOutgoingRingback(context: Context, callId: String) {
        val audioManager = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (audioManager?.ringerMode == AudioManager.RINGER_MODE_SILENT) {
            activeCallId = callId
            activeMode = "OUTGOING"
            return
        }
        startOutgoingRingback(callId)
    }

    fun startOutgoingRingback(callId: String) {
        if (activeMode == "OUTGOING" && activeCallId == callId && ringbackJob?.isActive == true) {
            return
        }
        stopAll()
        activeCallId = callId
        activeMode = "OUTGOING"
        ringbackJob = scope.launch {
            runCatching {
                val tg = ToneGenerator(AudioManager.STREAM_VOICE_CALL, 55)
                activeToneGenerator = tg
                while (isActive) {
                    tg.startTone(ToneGenerator.TONE_SUP_RINGTONE, 1_400)
                    delay(3_400L)
                }
            }.onFailure { err ->
                Log.w(TAG, "Outgoing ringback tone unavailable: ${err.message}")
            }
        }
    }

    fun stopIncomingRing() {
        if (activeMode == "INCOMING") {
            stopAll()
        }
    }

    fun stopOutgoingRingback() {
        if (activeMode == "OUTGOING") {
            stopAll()
        }
    }

    fun stopAll() {
        activeCallId = null
        activeMode = null
        ringLoopJob?.cancel()
        ringLoopJob = null
        ringbackJob?.cancel()
        ringbackJob = null
        runCatching { activeRingtone?.stop() }
        activeRingtone = null
        runCatching { activeToneGenerator?.stopTone() }
        runCatching { activeToneGenerator?.release() }
        activeToneGenerator = null
        runCatching { activeVibrator?.cancel() }
        activeVibrator = null
    }
}
