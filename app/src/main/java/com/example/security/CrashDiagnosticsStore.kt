package com.example.security

import android.content.Context
import android.os.Build
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

data class RecordedCrashReport(
    val timestampMillis: Long,
    val threadName: String,
    val exceptionType: String,
    val message: String,
    val stackSummary: String
) {
    fun formattedForClipboard(): String {
        val dateStr = runCatching {
            SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(timestampMillis))
        }.getOrDefault(timestampMillis.toString())
        return buildString {
            appendLine("VOX Crash Report")
            appendLine("Time: $dateStr | Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("Thread: $threadName")
            appendLine("Error: $exceptionType: ${message.ifBlank { "(no message)" }}")
            if (stackSummary.isNotBlank()) {
                appendLine("Stack:")
                append(stackSummary)
            }
        }.trim()
    }
}

/**
 * Lightweight local crash recorder that persists the last uncaught exception synchronously
 * to SharedPreferences so a user can copy and share the exact stack trace on the next launch.
 */
object CrashDiagnosticsStore {
    private const val TAG = "CrashDiagnostics"
    private const val PREFS_NAME = "vox_crash_diag_prefs"
    private const val KEY_TS = "last_crash_ts"
    private const val KEY_THREAD = "last_crash_thread"
    private const val KEY_TYPE = "last_crash_type"
    private const val KEY_MSG = "last_crash_msg"
    private const val KEY_STACK = "last_crash_stack"
    private const val MAX_STACK_CHARS = 2400

    private val installed = AtomicBoolean(false)
    private val _lastCrash = MutableStateFlow<RecordedCrashReport?>(null)
    val lastCrash: StateFlow<RecordedCrashReport?> = _lastCrash.asStateFlow()

    fun install(context: Context) {
        val appContext = context.applicationContext
        load(appContext)
        if (!installed.compareAndSet(false, true)) return
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                recordCrash(appContext, thread.name, throwable)
            }
            if (previous != null) {
                previous.uncaughtException(thread, throwable)
            } else {
                Log.e(TAG, "Uncaught exception on ${thread.name}", throwable)
            }
        }
    }

    fun recordCrash(context: Context, threadName: String, throwable: Throwable) {
        val appContext = context.applicationContext
        val nowMs = System.currentTimeMillis()
        val typeName = throwable.javaClass.name
        val msg = throwable.message.orEmpty().take(400)
        val stackSummary = buildCompactStackSummary(throwable)
        val report = RecordedCrashReport(
            timestampMillis = nowMs,
            threadName = threadName.ifBlank { "unknown" }.take(64),
            exceptionType = typeName.take(160),
            message = msg,
            stackSummary = stackSummary
        )
        runCatching {
            appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putLong(KEY_TS, report.timestampMillis)
                .putString(KEY_THREAD, report.threadName)
                .putString(KEY_TYPE, report.exceptionType)
                .putString(KEY_MSG, report.message)
                .putString(KEY_STACK, report.stackSummary)
                .commit()
        }
        _lastCrash.value = report
    }

    fun load(context: Context): RecordedCrashReport? {
        val report = runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val ts = prefs.getLong(KEY_TS, 0L)
            val type = prefs.getString(KEY_TYPE, "").orEmpty()
            if (ts <= 0L || type.isBlank()) {
                null
            } else {
                RecordedCrashReport(
                    timestampMillis = ts,
                    threadName = prefs.getString(KEY_THREAD, "unknown").orEmpty(),
                    exceptionType = type,
                    message = prefs.getString(KEY_MSG, "").orEmpty(),
                    stackSummary = prefs.getString(KEY_STACK, "").orEmpty()
                )
            }
        }.getOrNull()
        _lastCrash.value = report
        return report
    }

    fun clear(context: Context) {
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply()
        }
        _lastCrash.value = null
    }

    private fun buildCompactStackSummary(throwable: Throwable): String {
        val lines = mutableListOf<String>()
        var current: Throwable? = throwable
        var depth = 0
        while (current != null && depth < 3) {
            if (depth > 0) {
                lines.add("Caused by: ${current.javaClass.name}: ${current.message.orEmpty().take(200)}")
            }
            val frames = current.stackTrace
            val appFrames = frames.filter { it.className.startsWith("com.example.") }.take(8)
            val topFrames = frames.take(8)
            val chosen = (topFrames + appFrames).distinct().take(12)
            chosen.forEach { frame ->
                lines.add("  at ${frame.className}.${frame.methodName}(${frame.fileName ?: "?"}:${frame.lineNumber})")
            }
            current = current.cause
            depth += 1
        }
        return lines.joinToString("\n").take(MAX_STACK_CHARS)
    }
}
