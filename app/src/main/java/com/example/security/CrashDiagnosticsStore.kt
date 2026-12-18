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

data class RecordedAuthDiagnostic(
    val timestampMillis: Long,
    val tag: String,
    val exceptionName: String,
    val message: String,
    val errorCode: String = "",
    val serverClientId: String = "",
    val signingSha1: String = ""
) {
    fun formattedTimestamp(): String = runCatching {
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date(timestampMillis))
    }.getOrDefault(timestampMillis.toString())

    fun formattedForClipboard(): String = buildString {
        appendLine("VOX Auth Diagnostic")
        appendLine("Time: ${formattedTimestamp()} | Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
        appendLine("Tag: $tag")
        appendLine("Exception: $exceptionName")
        if (errorCode.isNotBlank()) {
            appendLine("Code: $errorCode")
        }
        if (serverClientId.isNotBlank()) {
            appendLine("serverClientId: $serverClientId")
        }
        if (signingSha1.isNotBlank()) {
            appendLine("SHA-1: $signingSha1")
        }
        append("Message: ${message.ifBlank { "(no message)" }}")
    }.trim()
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
    private const val KEY_AUTH_TS = "last_auth_diag_ts"
    private const val KEY_AUTH_TAG = "last_auth_diag_tag"
    private const val KEY_AUTH_EXCEPTION = "last_auth_diag_exception"
    private const val KEY_AUTH_MSG = "last_auth_diag_msg"
    private const val KEY_AUTH_CODE = "last_auth_diag_code"
    private const val KEY_AUTH_CLIENT_ID = "last_auth_diag_client_id"
    private const val KEY_AUTH_SHA1 = "last_auth_diag_sha1"
    private const val MAX_STACK_CHARS = 2400

    private val installed = AtomicBoolean(false)
    private val _lastCrash = MutableStateFlow<RecordedCrashReport?>(null)
    val lastCrash: StateFlow<RecordedCrashReport?> = _lastCrash.asStateFlow()

    private val _lastAuthEvent = MutableStateFlow<RecordedAuthDiagnostic?>(null)
    val lastAuthEvent: StateFlow<RecordedAuthDiagnostic?> = _lastAuthEvent.asStateFlow()

    fun install(context: Context) {
        val appContext = context.applicationContext
        load(appContext)
        loadAuthEvent(appContext)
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

    fun recordCrash(
        context: Context,
        threadName: String,
        throwable: Throwable,
        messageOverride: String? = null
    ) {
        val appContext = context.applicationContext
        val nowMs = System.currentTimeMillis()
        val typeName = throwable.javaClass.name
        val msg = (messageOverride?.takeIf { it.isNotBlank() } ?: throwable.message.orEmpty()).take(1200)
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

    fun recordAuthEvent(
        context: Context,
        tag: String,
        exceptionName: String,
        message: String,
        errorCode: String = "",
        serverClientId: String = "",
        signingSha1: String = ""
    ): RecordedAuthDiagnostic {
        val appContext = context.applicationContext
        val record = RecordedAuthDiagnostic(
            timestampMillis = System.currentTimeMillis(),
            tag = tag.ifBlank { "Auth" }.take(96),
            exceptionName = exceptionName.ifBlank { "AuthOutcome" }.take(220),
            message = message.ifBlank { "(no message)" }.take(1600),
            errorCode = errorCode.trim().take(160),
            serverClientId = serverClientId.trim().take(200),
            signingSha1 = signingSha1.trim().take(200)
        )
        runCatching {
            appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putLong(KEY_AUTH_TS, record.timestampMillis)
                .putString(KEY_AUTH_TAG, record.tag)
                .putString(KEY_AUTH_EXCEPTION, record.exceptionName)
                .putString(KEY_AUTH_MSG, record.message)
                .putString(KEY_AUTH_CODE, record.errorCode)
                .putString(KEY_AUTH_CLIENT_ID, record.serverClientId)
                .putString(KEY_AUTH_SHA1, record.signingSha1)
                .commit()
        }
        _lastAuthEvent.value = record
        return record
    }

    fun recordAuthException(
        context: Context,
        tag: String,
        throwable: Throwable,
        formattedMessage: String? = null,
        errorCode: String = "",
        serverClientId: String = "",
        signingSha1: String = ""
    ): RecordedAuthDiagnostic {
        val fullExceptionClass = throwable.javaClass.name.ifBlank {
            throwable::class.simpleName ?: "Exception"
        }
        val message = formattedMessage?.takeIf { it.isNotBlank() }
            ?: throwable.localizedMessage?.takeIf { it.isNotBlank() }
            ?: throwable.message?.takeIf { it.isNotBlank() }
            ?: "(no message)"
        val record = recordAuthEvent(
            context = context,
            tag = tag,
            exceptionName = fullExceptionClass,
            message = message,
            errorCode = errorCode,
            serverClientId = serverClientId,
            signingSha1 = signingSha1
        )
        val crashMsg = buildString {
            append(message)
            if (serverClientId.isNotBlank() && !message.contains(serverClientId)) {
                append(" | serverClientId=").append(serverClientId)
            }
            if (signingSha1.isNotBlank() && !message.contains(signingSha1)) {
                append(" | SHA-1=").append(signingSha1)
            }
        }
        recordCrash(
            context = context,
            threadName = Thread.currentThread().name,
            throwable = throwable,
            messageOverride = crashMsg
        )
        return record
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

    fun loadAuthEvent(context: Context): RecordedAuthDiagnostic? {
        val record = runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val ts = prefs.getLong(KEY_AUTH_TS, 0L)
            val exceptionName = prefs.getString(KEY_AUTH_EXCEPTION, "").orEmpty()
            val tag = prefs.getString(KEY_AUTH_TAG, "").orEmpty()
            if (ts <= 0L || (exceptionName.isBlank() && tag.isBlank())) {
                null
            } else {
                RecordedAuthDiagnostic(
                    timestampMillis = ts,
                    tag = tag.ifBlank { "Auth" },
                    exceptionName = exceptionName.ifBlank { "AuthOutcome" },
                    message = prefs.getString(KEY_AUTH_MSG, "").orEmpty(),
                    errorCode = prefs.getString(KEY_AUTH_CODE, "").orEmpty(),
                    serverClientId = prefs.getString(KEY_AUTH_CLIENT_ID, "").orEmpty(),
                    signingSha1 = prefs.getString(KEY_AUTH_SHA1, "").orEmpty()
                )
            }
        }.getOrNull()
        val current = _lastAuthEvent.value
        if (record != null && (current == null || record.timestampMillis >= current.timestampMillis)) {
            _lastAuthEvent.value = record
        }
        return _lastAuthEvent.value
    }

    fun clear(context: Context) {
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_TS)
                .remove(KEY_THREAD)
                .remove(KEY_TYPE)
                .remove(KEY_MSG)
                .remove(KEY_STACK)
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
