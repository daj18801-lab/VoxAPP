package com.example.media

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.os.Process
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import java.io.FileOutputStream
import java.io.IOException
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

/**
 * Low-latency speech capture engine for hardware Volume Down Voice-to-Text.
 *
 * Eliminates the typical 400ms-1200ms cold-start delay of Android's [SpeechRecognizer] via:
 * 1. Instant in-process [AudioRecord] pre-buffer pipe (`EXTRA_AUDIO_SOURCE` on Android 13+ / API 33+),
 *    capturing PCM audio within ~10-25ms of `KEYCODE_VOLUME_DOWN` so the very first spoken syllables
 *    are buffered in kernel pipe memory while the speech service wakes up.
 * 2. Real IPC pre-binding + locale verification via `checkRecognitionSupport` (API 33+) during warm-up,
 *    so the `RecognitionService` is already bound and we know up front whether the user's locale is
 *    installed on-device instead of wasting 1-3 seconds failing over on every press.
 * 3. Cached availability lookups and low-latency [RecognizerIntent] tuning.
 * 4. Automatic one-strike fallback if an OEM recognition service rejects `EXTRA_AUDIO_SOURCE`,
 *    on-device recognition, or `EXTRA_PREFER_OFFLINE`.
 */
object FastSpeechCaptureHelper {
    private const val TAG = "FastSpeechCapture"

    const val SAMPLE_RATE_HZ = 16_000
    const val CHANNEL_COUNT = 1
    const val AUDIO_ENCODING = AudioFormat.ENCODING_PCM_16BIT

    // 20ms PCM16 mono chunk at 16 kHz = 320 samples = 640 bytes
    private const val READ_CHUNK_BYTES = 640

    private const val ERROR_SERVER_DISCONNECTED = 11
    private const val ERROR_LANGUAGE_NOT_SUPPORTED = 12
    private const val ERROR_LANGUAGE_UNAVAILABLE = 13
    private const val ERROR_CANNOT_CHECK_SUPPORT = 14

    private val supportExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "VoxSpeechWarmup").apply { isDaemon = true }
    }

    @Volatile
    private var cachedDefaultAvailable: Boolean? = null

    @Volatile
    private var cachedOnDeviceAvailable: Boolean? = null

    /**
     * Null = not yet checked via checkRecognitionSupport.
     * True = user's locale is confirmed installed on-device.
     * False = not installed on-device or failed at runtime.
     */
    @Volatile
    private var onDeviceLocaleVerified: Boolean? = null

    @Volatile
    private var supportCheckInFlight = false

    @Volatile
    private var audioSourcePipeUnsupported = false

    @Volatile
    private var offlineExtraUnsupported = false

    @Volatile
    private var lastWarmupLocaleTag: String = ""

    fun isDefaultRecognitionAvailable(context: Context): Boolean {
        cachedDefaultAvailable?.let { return it }
        val available = runCatching {
            SpeechRecognizer.isRecognitionAvailable(context.applicationContext)
        }.getOrDefault(false)
        cachedDefaultAvailable = available
        return available
    }

    fun isOnDeviceRecognitionAvailable(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
        cachedOnDeviceAvailable?.let { return it }
        val available = runCatching {
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context.applicationContext)
        }.getOrDefault(false)
        cachedOnDeviceAvailable = available
        return available
    }

    fun isAnyInlineRecognitionAvailable(context: Context): Boolean {
        return isDefaultRecognitionAvailable(context) || isOnDeviceRecognitionAvailable(context)
    }

    /**
     * Returns whether we should prefer Android's on-device SpeechRecognizer for fastest
     * zero-network-handshake pickup. Automatically switches to default recognizer if
     * on-device was verified unavailable or previously failed for the active locale.
     */
    fun shouldPreferOnDevice(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
        if (!isOnDeviceRecognitionAvailable(context)) return false
        return onDeviceLocaleVerified != false
    }

    fun canUseInstantAudioPipe(
        isVttOnly: Boolean,
        useBluetoothMic: Boolean
    ): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        if (audioSourcePipeUnsupported) return false
        if (!isVttOnly) return false
        if (useBluetoothMic) return false
        return true
    }

    fun markAudioSourcePipeUnsupported() {
        audioSourcePipeUnsupported = true
    }

    fun markOnDeviceUnsupported() {
        onDeviceLocaleVerified = false
    }

    fun markOfflineExtraUnsupported() {
        offlineExtraUnsupported = true
    }

    fun isOnDevicePermanentError(errorCode: Int): Boolean {
        return errorCode == ERROR_LANGUAGE_NOT_SUPPORTED ||
            errorCode == ERROR_LANGUAGE_UNAVAILABLE ||
            errorCode == ERROR_CANNOT_CHECK_SUPPORT ||
            errorCode == ERROR_SERVER_DISCONNECTED
    }

    fun isPipeFailureError(errorCode: Int, pipeHadVoiceEnergy: Boolean): Boolean {
        return errorCode == SpeechRecognizer.ERROR_AUDIO ||
            errorCode == SpeechRecognizer.ERROR_CLIENT ||
            errorCode == SpeechRecognizer.ERROR_SERVER ||
            (pipeHadVoiceEnergy &&
                (errorCode == SpeechRecognizer.ERROR_NO_MATCH ||
                    errorCode == SpeechRecognizer.ERROR_SPEECH_TIMEOUT))
    }

    /**
     * Resets cached capability flags (primarily for unit tests).
     */
    fun resetCachedCapabilitiesForTest() {
        cachedDefaultAvailable = null
        cachedOnDeviceAvailable = null
        onDeviceLocaleVerified = null
        supportCheckInFlight = false
        audioSourcePipeUnsupported = false
        offlineExtraUnsupported = false
        lastWarmupLocaleTag = ""
    }

    /**
     * Builds a low-latency [RecognizerIntent.ACTION_RECOGNIZE_SPEECH] intent tuned for
     * fast Volume Down voice pickup and snappy partial/final results.
     */
    fun buildFastSpeechIntent(
        context: Context,
        useOnDevice: Boolean,
        audioSourceReadFd: ParcelFileDescriptor? = null
    ): Intent {
        val langTag = Locale.getDefault().toLanguageTag().ifBlank { "en-US" }
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.applicationContext.packageName)

            if (useOnDevice || (!offlineExtraUnsupported && onDeviceLocaleVerified == true)) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }

            // Responsive endpointer thresholds so short words ("Ok", "On my way") pick up and
            // finalize quickly instead of stalling for 1.5s+ before completing.
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 350L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 950L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 700L)

            if (audioSourceReadFd != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, audioSourceReadFd)
                putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, CHANNEL_COUNT)
                putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, AUDIO_ENCODING)
                putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, SAMPLE_RATE_HZ)
            }
        }
    }

    /**
     * Triggers an asynchronous `checkRecognitionSupport` IPC call on Android 13+ (API 33+)
     * during warm-up. This forces Android's SpeechRecognizer to bind the underlying
     * `RecognitionService` ahead of time AND verifies whether the current locale's on-device
     * speech model is actually installed.
     */
    fun prebindAndVerifySupport(
        context: Context,
        recognizer: SpeechRecognizer,
        isOnDeviceRecognizer: Boolean,
        onOnDeviceLocaleUnavailable: () -> Unit = {}
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val langTag = Locale.getDefault().toLanguageTag().ifBlank { "en-US" }
        if (supportCheckInFlight && lastWarmupLocaleTag == langTag) return
        if (lastWarmupLocaleTag == langTag && onDeviceLocaleVerified != null && !isOnDeviceRecognizer) {
            return
        }
        supportCheckInFlight = true
        lastWarmupLocaleTag = langTag
        val appCtx = context.applicationContext
        val probeIntent = buildFastSpeechIntent(appCtx, useOnDevice = isOnDeviceRecognizer)
        runCatching {
            recognizer.checkRecognitionSupport(
                probeIntent,
                supportExecutor,
                object : RecognitionSupportCallback {
                    override fun onSupportResult(recognitionSupport: RecognitionSupport) {
                        supportCheckInFlight = false
                        if (isOnDeviceRecognizer) {
                            val installed = recognitionSupport.installedOnDeviceLanguages
                            val localeMatches = matchesLocaleList(langTag, installed)
                            onDeviceLocaleVerified = localeMatches
                            if (!localeMatches) {
                                Log.i(
                                    TAG,
                                    "On-device model not installed for $langTag (installed=$installed); switching warm recognizer to default"
                                )
                                Handler(Looper.getMainLooper()).post {
                                    onOnDeviceLocaleUnavailable()
                                }
                            }
                        }
                    }

                    override fun onError(error: Int) {
                        supportCheckInFlight = false
                        if (isOnDeviceRecognizer && isOnDevicePermanentError(error)) {
                            onDeviceLocaleVerified = false
                            Handler(Looper.getMainLooper()).post {
                                onOnDeviceLocaleUnavailable()
                            }
                        }
                    }
                }
            )
        }.onFailure { err ->
            supportCheckInFlight = false
            Log.d(TAG, "checkRecognitionSupport prebind skipped: ${err.message}")
        }
    }

    internal fun matchesLocaleList(langTag: String, supportedLanguages: List<String>): Boolean {
        if (supportedLanguages.isEmpty()) return false
        val normalizedTarget = langTag.replace('_', '-').lowercase(Locale.US)
        val targetLangPrefix = normalizedTarget.substringBefore('-')
        return supportedLanguages.any { raw ->
            val candidate = raw.replace('_', '-').lowercase(Locale.US)
            candidate == normalizedTarget ||
                candidate == targetLangPrefix ||
                candidate.startsWith("$targetLangPrefix-")
        }
    }

    /**
     * Starts an in-process [AudioRecord] writing 16kHz mono PCM16 audio into a kernel pipe
     * (`ParcelFileDescriptor.createPipe()`) so audio capture begins within ~10-25ms of pressing
     * Volume Down — before Android's remote `SpeechRecognizer` finishes waking up.
     *
     * Returns null safely if the device is below API 33, mic cannot be opened, or pipe creation fails.
     */
    @SuppressLint("MissingPermission")
    fun startInstantAudioPipe(
        onRmsLevel: (Float) -> Unit,
        onPipeRejectedByRecognizer: () -> Unit
    ): InstantAudioPipe? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || audioSourcePipeUnsupported) {
            return null
        }
        var pipeFds: Array<ParcelFileDescriptor>? = null
        var audioRecord: AudioRecord? = null
        return try {
            val minBuf = AudioRecord.getMinBufferSize(
                SAMPLE_RATE_HZ,
                AudioFormat.CHANNEL_IN_MONO,
                AUDIO_ENCODING
            )
            if (minBuf <= 0) return null
            val bufferSize = maxOf(minBuf * 4, 8192)
            val recorder = AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                SAMPLE_RATE_HZ,
                AudioFormat.CHANNEL_IN_MONO,
                AUDIO_ENCODING,
                bufferSize
            )
            audioRecord = recorder
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                runCatching { recorder.release() }
                return null
            }
            val fds = ParcelFileDescriptor.createPipe()
            pipeFds = fds
            recorder.startRecording()
            if (recorder.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
                runCatching { fds[0].close() }
                runCatching { fds[1].close() }
                return null
            }
            InstantAudioPipe(
                audioRecord = recorder,
                readFd = fds[0],
                writeFd = fds[1],
                onRmsLevel = onRmsLevel,
                onPipeRejectedByRecognizer = onPipeRejectedByRecognizer
            ).also { it.startStreaming() }
        } catch (err: Throwable) {
            Log.w(TAG, "InstantAudioPipe unavailable, falling back to standard mic: ${err.message}")
            runCatching { audioRecord?.stop() }
            runCatching { audioRecord?.release() }
            pipeFds?.forEach { fd -> runCatching { fd.close() } }
            null
        }
    }

    /**
     * Manages a live in-process [AudioRecord] feeding PCM16 audio into a `ParcelFileDescriptor` pipe
     * passed to [SpeechRecognizer] via `RecognizerIntent.EXTRA_AUDIO_SOURCE`.
     */
    class InstantAudioPipe(
        private val audioRecord: AudioRecord,
        val readFd: ParcelFileDescriptor,
        private val writeFd: ParcelFileDescriptor,
        private val onRmsLevel: (Float) -> Unit,
        private val onPipeRejectedByRecognizer: () -> Unit
    ) {
        private val stopped = AtomicBoolean(false)
        private val localReadClosed = AtomicBoolean(false)
        private val writeClosed = AtomicBoolean(false)
        private val mainHandler = Handler(Looper.getMainLooper())

        @Volatile
        var hadVoiceEnergy: Boolean = false
            private set

        @Volatile
        var totalBytesWritten: Long = 0L
            private set

        private var readerThread: Thread? = null

        fun startStreaming() {
            val thread = Thread({
                runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO) }
                val buffer = ByteArray(READ_CHUNK_BYTES)
                val outStream = FileOutputStream(writeFd.fileDescriptor)
                var rejected = false
                try {
                    while (!stopped.get()) {
                        val bytesRead = audioRecord.read(buffer, 0, buffer.size)
                        if (bytesRead > 0) {
                            val rmsNormalized = computeNormalizedRms(buffer, bytesRead)
                            if (rmsNormalized >= 0.14f) {
                                hadVoiceEnergy = true
                            }
                            onRmsLevel(rmsNormalized)
                            try {
                                outStream.write(buffer, 0, bytesRead)
                                totalBytesWritten += bytesRead
                            } catch (ioe: IOException) {
                                // Broken pipe while caller has NOT stopped means the remote
                                // RecognitionService closed/dropped EXTRA_AUDIO_SOURCE.
                                if (!stopped.get()) {
                                    rejected = true
                                    Log.w(TAG, "EXTRA_AUDIO_SOURCE pipe closed by recognizer: ${ioe.message}")
                                }
                                break
                            }
                        } else if (bytesRead < 0) {
                            break
                        }
                    }
                } catch (_: Throwable) {
                    // Clean exit on stop/release
                } finally {
                    releaseAudioAndWriteFd()
                    if (rejected && !stopped.get()) {
                        stopped.set(true)
                        mainHandler.post { onPipeRejectedByRecognizer() }
                    }
                }
            }, "VoxFastSpeechPipe")
            thread.isDaemon = true
            readerThread = thread
            thread.start()
        }

        /**
         * Closes our local duplicate of [readFd] right after `SpeechRecognizer.startListening(intent)`
         * has duplicated the FD over Binder to the remote RecognitionService.
         */
        fun closeLocalReadEnd() {
            if (localReadClosed.compareAndSet(false, true)) {
                runCatching { readFd.close() }
            }
        }

        /**
         * Stops recording and closes the pipe's write end, sending immediate EOF to SpeechRecognizer
         * so it finalizes transcription without waiting for a silence timeout.
         */
        fun stopAndCloseWriteEnd() {
            if (!stopped.compareAndSet(false, true)) return
            releaseAudioAndWriteFd()
            closeLocalReadEnd()
        }

        private fun releaseAudioAndWriteFd() {
            runCatching {
                if (audioRecord.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    audioRecord.stop()
                }
            }
            runCatching { audioRecord.release() }
            if (writeClosed.compareAndSet(false, true)) {
                runCatching { writeFd.close() }
            }
        }

        private fun computeNormalizedRms(pcm16Le: ByteArray, length: Int): Float {
            var sumSq = 0.0
            val sampleCount = length / 2
            if (sampleCount <= 0) return 0f
            var idx = 0
            while (idx + 1 < length) {
                val lo = pcm16Le[idx].toInt() and 0xFF
                val hi = pcm16Le[idx + 1].toInt()
                val sample = (hi shl 8) or lo
                sumSq += (sample * sample).toDouble()
                idx += 2
            }
            val rms = sqrt(sumSq / sampleCount)
            // Normalize conversational speech (~300..9000 PCM16 amplitude) into 0f..1f
            return ((rms - 180.0) / 5500.0).toFloat().coerceIn(0f, 1f)
        }
    }
}
