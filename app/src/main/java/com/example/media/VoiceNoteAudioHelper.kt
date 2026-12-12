package com.example.media

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class RecordedVoiceNote(
    val audioBase64: String,
    val durationSec: Long
)

/**
 * Lightweight AAC/M4A voice note recorder for Private Messages & Rooms.
 * Targets compact mono 16kHz / 16kbps (or 12kbps for >2m Staff/Admin recordings)
 * so Free (15s), VOX Pro (1m), VIP Pro (2m), and Staff/Admin unlimited voice notes
 * stay safely under Firestore's 1 MiB document size limit.
 */
class VoiceNoteRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startMillis: Long = 0L
    private var activeMaxDurationSeconds: Int? = FREE_MAX_DURATION_SECONDS
    private var usedBluetoothMic: Boolean = false

    val isRecording: Boolean
        get() = recorder != null

    fun startRecording(
        maxDurationSeconds: Int? = FREE_MAX_DURATION_SECONDS,
        onMaxLimitReached: (() -> Unit)? = null
    ): Boolean {
        cancel()
        val boundedMax = maxDurationSeconds?.coerceIn(1, VIP_PRO_MAX_DURATION_SECONDS)
        val encodingBitRate = if (boundedMax == null || boundedMax > PRO_MAX_DURATION_SECONDS) {
            12_000
        } else {
            16_000
        }
        return try {
            val useBluetoothMic = AudioOutputRouteManager.activateBluetoothMicIfSelected(context)
            val btInputDevice = if (useBluetoothMic) {
                AudioOutputRouteManager.findBluetoothInputDevice(context)
            } else {
                null
            }
            val file = File(context.cacheDir, "vn_rec_${System.currentTimeMillis()}.m4a")
            val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mediaRecorder.apply {
                setAudioSource(
                    if (useBluetoothMic) {
                        MediaRecorder.AudioSource.VOICE_COMMUNICATION
                    } else {
                        MediaRecorder.AudioSource.MIC
                    }
                )
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioChannels(1)
                setAudioSamplingRate(16_000)
                setAudioEncodingBitRate(encodingBitRate)
                if (boundedMax != null) {
                    setMaxDuration(boundedMax * 1000)
                }
                setMaxFileSize(SAFE_RECORDING_MAX_BYTES)
                if (onMaxLimitReached != null) {
                    setOnInfoListener { _, what, _ ->
                        if (
                            what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_FILESIZE_REACHED ||
                            what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED
                        ) {
                            onMaxLimitReached()
                        }
                    }
                }
                setOutputFile(file.absolutePath)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && btInputDevice != null) {
                    runCatching { preferredDevice = btInputDevice }
                }
                prepare()
                start()
            }
            recorder = mediaRecorder
            outputFile = file
            activeMaxDurationSeconds = boundedMax
            usedBluetoothMic = useBluetoothMic
            startMillis = System.currentTimeMillis()
            true
        } catch (e: Exception) {
            Log.w(TAG, "Failed to start voice note recording", e)
            cancel()
            false
        }
    }

    suspend fun stopAndEncode(): RecordedVoiceNote? = withContext(Dispatchers.IO) {
        val activeRecorder = recorder ?: return@withContext null
        val file = outputFile
        val maxSec = activeMaxDurationSeconds?.toLong() ?: STAFF_SAFETY_MAX_DURATION_SECONDS.toLong()
        val elapsedSec = (((System.currentTimeMillis() - startMillis) + 500L) / 1000L)
            .coerceIn(1L, maxSec)
        val hadBluetoothMic = usedBluetoothMic
        usedBluetoothMic = false
        recorder = null
        outputFile = null
        startMillis = 0L

        try {
            activeRecorder.stop()
        } catch (e: Exception) {
            Log.w(TAG, "Voice note stop error (recording may be too short)", e)
        } finally {
            runCatching { activeRecorder.release() }
            if (hadBluetoothMic) {
                AudioOutputRouteManager.reapplyOrReleaseAfterStandaloneMic(context)
            }
        }

        if (file == null || !file.exists() || file.length() <= 0L) {
            file?.delete()
            return@withContext null
        }

        return@withContext try {
            val bytes = file.readBytes()
            if (bytes.size > MAX_RAW_BYTES) {
                Log.w(TAG, "Voice note too large: ${bytes.size} bytes")
                null
            } else {
                val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                if (base64.length > MAX_BASE64_CHARS) null
                else RecordedVoiceNote(audioBase64 = base64, durationSec = elapsedSec)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to encode voice note", e)
            null
        } finally {
            runCatching { file.delete() }
        }
    }

    fun cancel() {
        val activeRecorder = recorder
        val hadBluetoothMic = usedBluetoothMic
        usedBluetoothMic = false
        recorder = null
        startMillis = 0L
        if (activeRecorder != null) {
            runCatching { activeRecorder.stop() }
            runCatching { activeRecorder.release() }
        }
        outputFile?.let { runCatching { it.delete() } }
        outputFile = null
        if (hadBluetoothMic) {
            AudioOutputRouteManager.reapplyOrReleaseAfterStandaloneMic(context)
        }
    }

    fun release() = cancel()

    companion object {
        private const val TAG = "VoiceNoteRecorder"
        const val FREE_MAX_DURATION_SECONDS = 15
        const val PRO_MAX_DURATION_SECONDS = 60
        const val VIP_PRO_MAX_DURATION_SECONDS = 120
        const val STAFF_SAFETY_MAX_DURATION_SECONDS = 3600
        const val MAX_DURATION_SECONDS = VIP_PRO_MAX_DURATION_SECONDS
        private const val SAFE_RECORDING_MAX_BYTES = 540_000L
        private const val MAX_RAW_BYTES = 565_000
        const val MAX_BASE64_CHARS = 760_000
    }
}

/**
 * Plays Base64-encoded M4A voice notes in Private Messages with live playback progress.
 */
class VoiceNotePlayer(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    private var tempFile: File? = null
    private var loadJob: Job? = null
    private var progressJob: Job? = null
    private var playbackToken: Long = 0L

    private val _playingMessageId = MutableStateFlow<String?>(null)
    val playingMessageId: StateFlow<String?> = _playingMessageId.asStateFlow()

    private val _playingDurationMs = MutableStateFlow(0L)
    val playingDurationMs: StateFlow<Long> = _playingDurationMs.asStateFlow()

    private val _progressFraction = MutableStateFlow(0f)
    val progressFraction: StateFlow<Float> = _progressFraction.asStateFlow()

    fun togglePlay(
        messageId: String,
        audioBase64: String,
        scope: CoroutineScope,
        onError: (String) -> Unit = {}
    ) {
        if (_playingMessageId.value == messageId) {
            stop()
            return
        }
        stop()
        if (audioBase64.isBlank()) return

        val myToken = ++playbackToken
        loadJob = scope.launch {
            val decodedFile = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = Base64.decode(audioBase64, Base64.DEFAULT)
                    val file = File(context.cacheDir, "vn_play_${messageId.take(24)}_${System.currentTimeMillis()}.m4a")
                    file.writeBytes(bytes)
                    file
                }.getOrNull()
            }

            if (playbackToken != myToken) {
                decodedFile?.let { runCatching { it.delete() } }
                return@launch
            }

            if (decodedFile == null || !decodedFile.exists()) {
                onError("Could not decode voice note audio.")
                return@launch
            }

            try {
                tempFile = decodedFile
                val player = MediaPlayer().apply {
                    setDataSource(decodedFile.absolutePath)
                    prepare()
                    setOnCompletionListener {
                        if (playbackToken == myToken && mediaPlayer === this) {
                            stop()
                        }
                    }
                    setOnErrorListener { _, _, _ ->
                        if (playbackToken == myToken && mediaPlayer === this) {
                            stop()
                        }
                        true
                    }
                }
                val durationMs = runCatching { player.duration.toLong() }.getOrDefault(0L).coerceAtLeast(1L)
                mediaPlayer = player
                _playingDurationMs.value = durationMs
                _playingMessageId.value = messageId
                _progressFraction.value = 0f
                val startedAtMs = android.os.SystemClock.elapsedRealtime()
                player.start()

                progressJob = scope.launch {
                    while (isActive && playbackToken == myToken && mediaPlayer === player) {
                        val running = runCatching { player.isPlaying }.getOrDefault(false)
                        val elapsedMs = android.os.SystemClock.elapsedRealtime() - startedAtMs
                        val posMs = runCatching { player.currentPosition.toLong() }
                            .getOrDefault(0L)
                            .coerceIn(0L, durationMs)
                        if ((!running && elapsedMs >= 100L) || elapsedMs >= durationMs + 600L) {
                            stop()
                            break
                        }
                        _progressFraction.value = (posMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                        delay(80L)
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Voice note playback failed", e)
                if (playbackToken == myToken) {
                    stop()
                    onError("Could not play voice note.")
                }
            }
        }
    }

    fun stop() {
        playbackToken++
        loadJob?.cancel()
        loadJob = null
        progressJob?.cancel()
        progressJob = null
        mediaPlayer?.let { player ->
            runCatching {
                if (player.isPlaying) player.stop()
            }
            runCatching { player.release() }
        }
        mediaPlayer = null
        tempFile?.let { runCatching { it.delete() } }
        tempFile = null
        _playingMessageId.value = null
        _playingDurationMs.value = 0L
        _progressFraction.value = 0f
    }

    fun release() = stop()

    companion object {
        private const val TAG = "VoiceNotePlayer"
    }
}

fun formatVoiceDuration(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    val mins = safe / 60L
    val secs = safe % 60L
    return "$mins:${secs.toString().padStart(2, '0')}"
}
