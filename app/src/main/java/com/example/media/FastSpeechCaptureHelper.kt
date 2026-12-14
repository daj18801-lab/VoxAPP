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
import android.os.SystemClock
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
 * 1. Parallel instant in-process [AudioRecord] pre-buffer pipe (`EXTRA_AUDIO_SOURCE` on Android 13+ / API 33+):
 *    creates the kernel pipe in <0.1ms and launches the `THREAD_PRIORITY_URGENT_AUDIO` capture worker on a
 *    warm thread pool *in parallel* with `SpeechRecognizer.startListening`, so AudioRecord HAL bring-up and
 *    remote RecognitionService wake-up overlap completely instead of blocking serially on the main thread.
 * 2. Real IPC pre-binding + locale verification via `checkRecognitionSupport` (API 33+) during warm-up and
 *    keep-warm refreshes, so the `RecognitionService` stays bound and we know up front whether the user's
 *    locale is installed on-device instead of wasting 1-3 seconds failing over on every press.
 * 3. Cached availability/buffer lookups and ultra-responsive [RecognizerIntent] endpointer tuning.
 * 4. Automatic one-strike fallback if an OEM recognition service rejects `EXTRA_AUDIO_SOURCE`,
 *    on-device recognition, or `EXTRA_PREFER_OFFLINE`.
 */
object FastSpeechCaptureHelper {
    private const val TAG = "FastSpeechCapture"

    const val SAMPLE_RATE_HZ = 16_000
    const val CHANNEL_COUNT = 1
    const val AUDIO_ENCODING = AudioFormat.ENCODING_PCM_16BIT

    // 10ms PCM16 mono chunk at 16 kHz = 160 samples = 320 bytes for ultra-low pipe streaming latency
    private const val READ_CHUNK_BYTES = 320

    // Re-ping checkRecognitionSupport periodically on idle return so the RecognitionService stays warm
    private const val PREBIND_KEEP_WARM_INTERVAL_MS = 20_000L

    private const val ERROR_SERVER_DISCONNECTED = 11
    private const val ERROR_LANGUAGE_NOT_SUPPORTED = 12
    private const val ERROR_LANGUAGE_UNAVAILABLE = 13
    private const val ERROR_CANNOT_CHECK_SUPPORT = 14

    private val supportExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "VoxSpeechWarmup").apply { isDaemon = true }
    }

    private val audioPipeExecutor = Executors.newCachedThreadPool { runnable ->
        Thread(runnable, "VoxFastSpeechPipe").apply { isDaemon = true }
    }

    @Volatile
    private var cachedDefaultAvailable: Boolean? = null

    @Volatile
    private var cachedOnDeviceAvailable: Boolean? = null

    @Volatile
    private var cachedMinBufSize: Int = 0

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

    @Volatile
    private var lastPreboundRecognizerHash: Int = 0

    @Volatile
    private var lastPreboundAtMs: Long = 0L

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
        cachedMinBufSize = 0
        onDeviceLocaleVerified = null
        supportCheckInFlight = false
        audioSourcePipeUnsupported = false
        offlineExtraUnsupported = false
        lastWarmupLocaleTag = ""
        lastPreboundRecognizerHash = 0
        lastPreboundAtMs = 0L
    }

    private fun getCachedMinBufferSize(): Int {
        val existing = cachedMinBufSize
        if (existing > 0) return existing
        val minBuf = runCatching {
            AudioRecord.getMinBufferSize(
                SAMPLE_RATE_HZ,
                AudioFormat.CHANNEL_IN_MONO,
                AUDIO_ENCODING
            )
        }.getOrDefault(0)
        if (minBuf > 0) {
            cachedMinBufSize = minBuf
        }
        return minBuf
    }

    /**
     * Builds a low-latency [RecognizerIntent.ACTION_RECOGNIZE_SPEECH] intent tuned for
     * instant Volume Down voice pickup and snappy partial/final results.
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

            // Aggressive low-latency endpointer thresholds so even quick 1-word replies ("Yo", "Ok",
            // "Here") pick up immediately and finalize super fast instead of waiting 1s+ in silence.
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 120L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 650L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 450L)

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
     * during warm-up and periodic standby refreshes. Forces Android's SpeechRecognizer to bind
     * the underlying `RecognitionService` ahead of time AND caches audio buffer metadata on a
     * background thread so pressing Volume Down has zero cold-start overhead.
     */
    fun prebindAndVerifySupport(
        context: Context,
        recognizer: SpeechRecognizer,
        isOnDeviceRecognizer: Boolean,
        onOnDeviceLocaleUnavailable: () -> Unit = {}
    ) {
        // Pre-cache AudioRecord minBufferSize off the main thread so first press skips AudioFlinger query
        if (cachedMinBufSize <= 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { supportExecutor.execute { getCachedMinBufferSize() } }
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val langTag = Locale.getDefault().toLanguageTag().ifBlank { "en-US" }
        val recognizerHash = System.identityHashCode(recognizer)
        val now = SystemClock.elapsedRealtime()
        val sameInstanceRecentlyBound =
            recognizerHash == lastPreboundRecognizerHash &&
                lastWarmupLocaleTag == langTag &&
                (now - lastPreboundAtMs) < PREBIND_KEEP_WARM_INTERVAL_MS
        if (supportCheckInFlight && lastWarmupLocaleTag == langTag && recognizerHash == lastPreboundRecognizerHash) {
            return
        }
        if (sameInstanceRecentlyBound && (!isOnDeviceRecognizer || onDeviceLocaleVerified != null)) {
            return
        }
        supportCheckInFlight = true
        lastWarmupLocaleTag = langTag
        lastPreboundRecognizerHash = recognizerHash
        lastPreboundAtMs = now
        val appCtx = context.applicationContext
        val probeIntent = buildFastSpeechIntent(appCtx, useOnDevice = isOnDeviceRecognizer)
        runCatching {
            recognizer.checkRecognitionSupport(
                probeIntent,
                supportExecutor,
                object : RecognitionSupportCallback {
                    override fun onSupportResult(recognitionSupport: RecognitionSupport) {
                        supportCheckInFlight = false
                        lastPreboundAtMs = SystemClock.elapsedRealtime()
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
     * Immediately allocates a kernel pipe (`ParcelFileDescriptor.createPipe()`) in <0.1ms and
     * launches the in-process [AudioRecord] capture on a pre-warmed `THREAD_PRIORITY_URGENT_AUDIO`
     * worker thread so the main thread can call `SpeechRecognizer.startListening(intent)` right away
     * in parallel — eliminating serial HAL + RecognitionService startup lag.
     *
     * Returns null safely if the device is below API 33, pipe creation fails, or pipe was marked unsupported.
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
        return try {
            val fds = ParcelFileDescriptor.createPipe()
            pipeFds = fds
            InstantAudioPipe(
                readFd = fds[0],
                writeFd = fds[1],
                onRmsLevel = onRmsLevel,
                onPipeRejectedByRecognizer = onPipeRejectedByRecognizer
            ).also { it.startStreamingAsync() }
        } catch (err: Throwable) {
            Log.w(TAG, "InstantAudioPipe unavailable, falling back to standard mic: ${err.message}")
            pipeFds?.forEach { fd -> runCatching { fd.close() } }
            null
        }
    }

    @SuppressLint("MissingPermission")
    private fun createLowLatencyAudioRecord(): AudioRecord? {
        val minBuf = getCachedMinBufferSize()
        if (minBuf <= 0) return null
        val bufferSize = maxOf(minBuf * 2, 3200)
        val audioFormat = AudioFormat.Builder()
            .setSampleRate(SAMPLE_RATE_HZ)
            .setEncoding(AUDIO_ENCODING)
            .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
            .build()
        val sources = intArrayOf(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.MIC
        )
        for (source in sources) {
            val recorder = runCatching {
                AudioRecord.Builder()
                    .setAudioSource(source)
                    .setAudioFormat(audioFormat)
                    .setBufferSizeInBytes(bufferSize)
                    .build()
            }.getOrNull() ?: continue
            if (recorder.state == AudioRecord.STATE_INITIALIZED) {
                return recorder
            }
            runCatching { recorder.release() }
        }
        return null
    }

    /**
     * Manages a live in-process [AudioRecord] feeding 10ms PCM16 chunks into a `ParcelFileDescriptor`
     * pipe passed to [SpeechRecognizer] via `RecognizerIntent.EXTRA_AUDIO_SOURCE`.
     */
    class InstantAudioPipe(
        val readFd: ParcelFileDescriptor,
        private val writeFd: ParcelFileDescriptor,
        private val onRmsLevel: (Float) -> Unit,
        private val onPipeRejectedByRecognizer: () -> Unit
    ) {
        private val stopped = AtomicBoolean(false)
        private val localReadClosed = AtomicBoolean(false)
        private val writeClosed = AtomicBoolean(false)
        private val audioLock = Any()
        private val mainHandler = Handler(Looper.getMainLooper())

        @Volatile
        private var activeAudioRecord: AudioRecord? = null

        @Volatile
        var hadVoiceEnergy: Boolean = false
            private set

        @Volatile
        var totalBytesWritten: Long = 0L
            private set

        fun startStreamingAsync() {
            audioPipeExecutor.execute {
                runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO) }
                if (stopped.get()) {
                    closeWriteFdOnce()
                    return@execute
                }
                var recorder: AudioRecord? = null
                var rejected = false
                try {
                    val created = createLowLatencyAudioRecord()
                    if (created == null) {
                        if (!stopped.get()) rejected = true
                        return@execute
                    }
                    recorder = created
                    synchronized(audioLock) {
                        if (stopped.get()) {
                            runCatching { created.release() }
                            recorder = null
                            return@execute
                        }
                        activeAudioRecord = created
                    }
                    created.startRecording()
                    if (created.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                        if (!stopped.get()) rejected = true
                        return@execute
                    }

                    val buffer = ByteArray(READ_CHUNK_BYTES)
                    val outStream = FileOutputStream(writeFd.fileDescriptor)
                    while (!stopped.get()) {
                        val bytesRead = created.read(buffer, 0, buffer.size)
                        if (bytesRead > 0) {
                            val rmsNormalized = computeNormalizedRms(buffer, bytesRead)
                            if (rmsNormalized >= 0.07f) {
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
                    if (!stopped.get() && totalBytesWritten == 0L) {
                        rejected = true
                    }
                } finally {
                    releaseAudioAndWriteFd(recorder)
                    if (rejected && !stopped.get()) {
                        stopped.set(true)
                        mainHandler.post { onPipeRejectedByRecognizer() }
                    }
                }
            }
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
            releaseAudioAndWriteFd(null)
            closeLocalReadEnd()
        }

        private fun closeWriteFdOnce() {
            if (writeClosed.compareAndSet(false, true)) {
                runCatching { writeFd.close() }
            }
        }

        private fun releaseAudioAndWriteFd(fallbackRecorder: AudioRecord?) {
            val toRelease = synchronized(audioLock) {
                val current = activeAudioRecord ?: fallbackRecorder
                activeAudioRecord = null
                current
            }
            if (toRelease != null) {
                runCatching {
                    if (toRelease.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                        toRelease.stop()
                    }
                }
                runCatching { toRelease.release() }
            }
            closeWriteFdOnce()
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
            // Normalize conversational speech (~180..8000 PCM16 amplitude) into 0f..1f
            return ((rms - 110.0) / 5000.0).toFloat().coerceIn(0f, 1f)
        }
    }
}
