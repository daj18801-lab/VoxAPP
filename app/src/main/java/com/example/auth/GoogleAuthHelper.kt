package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import java.security.MessageDigest
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.security.CrashDiagnosticsStore
import com.google.android.gms.common.api.ApiException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Web OAuth 2.0 client ID (`client_type: 3`) from `app/google-services.json` for
 * `com.aistudio.voxstage.rkmvqp`. Credential Manager `serverClientId` must ALWAYS be a
 * Web client ID (`client_type: 3`), never an Android client ID (`client_type: 1`).
 */
private const val WEB_CLIENT_ID_TYPE_3 =
    "1001695604341-tjqcjki3162rc3n8fhra6u5j3abncl9u.apps.googleusercontent.com"

private const val ANDROID_CLIENT_ID_TYPE_1 =
    "1001695604341-4fajkdu7sfrinihfpd45p4vmmjccvdsl.apps.googleusercontent.com"

private val BRACKET_ERROR_CODE_REGEX = Regex("\\[(\\d+)]")

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

internal fun resolveWebClientId(context: Context): String {
    val fromResources = runCatching {
        context.getString(R.string.default_web_client_id).trim()
    }.getOrDefault("")
    if (
        fromResources.isNotBlank() &&
        !fromResources.equals(ANDROID_CLIENT_ID_TYPE_1, ignoreCase = true) &&
        fromResources.endsWith(".apps.googleusercontent.com", ignoreCase = true)
    ) {
        return fromResources
    }
    Log.w(
        "Auth",
        "Resolved default_web_client_id was invalid or Android client ID ('$fromResources'); using client_type 3 Web client ID."
    )
    return WEB_CLIENT_ID_TYPE_3
}

internal fun captureRuntimeSigningSha1(context: Context): String {
    return try {
        val pm = context.packageManager
        val pkg = context.packageName
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    pkg,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
            }
            val signingInfo = packageInfo.signingInfo
            when {
                signingInfo == null -> emptyArray()
                signingInfo.hasMultipleSigners() -> signingInfo.apkContentsSigners ?: emptyArray()
                else -> signingInfo.signingCertificateHistory ?: emptyArray()
            }
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES).signatures ?: emptyArray()
        }

        if (signatures.isEmpty()) {
            "(no signing certificates found)"
        } else {
            val digest = MessageDigest.getInstance("SHA-1")
            signatures.joinToString(", ") { sig ->
                digest.reset()
                digest.digest(sig.toByteArray()).joinToString(":") { byte -> "%02X".format(byte) }
            }
        }
    } catch (e: Exception) {
        "(SHA-1 error: ${e::class.simpleName}: ${e.localizedMessage})"
    }
}

internal fun formatExceptionMessageWithCause(e: Throwable): String {
    return buildString {
        val primary = e.localizedMessage?.takeIf { it.isNotBlank() }
            ?: e.message?.takeIf { it.isNotBlank() }
            ?: "(no message)"
        append(primary)
        if (e is GetCredentialException) {
            val em = e.errorMessage?.toString()?.trim().orEmpty()
            if (em.isNotBlank() && !primary.contains(em, ignoreCase = true)) {
                append(" | errorMessage=").append(em)
            }
        }
        var cause = e.cause
        var depth = 0
        while (cause != null && depth < 3) {
            append(" | cause=").append(cause.javaClass.name)
            val causeMsg = cause.localizedMessage?.takeIf { it.isNotBlank() }
                ?: cause.message?.takeIf { it.isNotBlank() }
            if (causeMsg != null) {
                append(": ").append(causeMsg)
            }
            if (cause is ApiException) {
                append(" (statusCode=").append(cause.statusCode).append(")")
            }
            cause = cause.cause
            depth += 1
        }
    }
}

internal fun isAccountReauthFailed(e: Throwable): Boolean {
    val combined = buildString {
        append(e.message.orEmpty())
        append(' ')
        append(e.localizedMessage.orEmpty())
        if (e is GetCredentialException) {
            append(' ')
            append(e.errorMessage?.toString().orEmpty())
        }
        append(' ')
        append(e.cause?.message.orEmpty())
    }
    return combined.contains("Account reauth failed", ignoreCase = true) ||
        combined.contains("[16]") ||
        (e is ApiException && e.statusCode == 16) ||
        ((e.cause as? ApiException)?.statusCode == 16)
}

internal fun extractAuthErrorCode(e: Throwable): String {
    return when (e) {
        is ApiException -> "statusCode=${e.statusCode}"
        is FirebaseAuthException -> "errorCode=${e.errorCode}"
        is GetCredentialException -> {
            val raw = "${e.message.orEmpty()} ${e.errorMessage?.toString().orEmpty()}"
            val numericCode = BRACKET_ERROR_CODE_REGEX.find(raw)?.groupValues?.getOrNull(1)
            buildString {
                if (numericCode != null) {
                    append("code=$numericCode, ")
                }
                append("type=${e.type}")
            }
        }
        else -> {
            val cause = e.cause
            when {
                cause is ApiException -> "statusCode=${cause.statusCode}"
                cause is FirebaseAuthException -> "errorCode=${cause.errorCode}"
                else -> {
                    val numericCode = BRACKET_ERROR_CODE_REGEX.find(e.message.orEmpty())
                        ?.groupValues?.getOrNull(1)
                    if (numericCode != null) "code=$numericCode" else ""
                }
            }
        }
    }
}

internal fun formatAuthExceptionMessage(e: Throwable): String {
    val simpleName = e::class.simpleName ?: e.javaClass.simpleName.ifBlank { e.javaClass.name }
    val fullMsg = formatExceptionMessageWithCause(e)
    val base = "$simpleName: $fullMsg"
    val code = extractAuthErrorCode(e)
    return when {
        e is ApiException -> "$base (statusCode=${e.statusCode})"
        code.isNotBlank() -> "$base ($code)"
        else -> base
    }
}

internal fun reportAuthException(
    context: Context,
    sourceTag: String,
    e: Throwable,
    onAuthError: (String) -> Unit
) {
    reportAuthException(
        context = context,
        sourceTag = sourceTag,
        e = e,
        extraDiagnosticContext = null,
        serverClientId = "",
        signingSha1 = "",
        onAuthError = onAuthError
    )
}

internal fun reportAuthException(
    context: Context,
    sourceTag: String,
    e: Throwable,
    extraDiagnosticContext: String?,
    serverClientId: String = "",
    signingSha1: String = "",
    onAuthError: (String) -> Unit
) {
    val errorCode = extractAuthErrorCode(e)
    val isReauthCode16 = (e is GetCredentialCancellationException && isAccountReauthFailed(e)) ||
        isAccountReauthFailed(e)
    val resolvedClientId = serverClientId.ifBlank {
        if (isReauthCode16) resolveWebClientId(context) else ""
    }
    val resolvedSha1 = signingSha1.ifBlank {
        if (isReauthCode16) captureRuntimeSigningSha1(context) else ""
    }
    val baseFormatted = formatAuthExceptionMessage(e)
    val fullMessage = buildString {
        append(baseFormatted)
        if (!extraDiagnosticContext.isNullOrBlank()) {
            append(" | ").append(extraDiagnosticContext)
        }
        if (isReauthCode16) {
            if (resolvedClientId.isNotBlank()) {
                append("\nserverClientId=").append(resolvedClientId)
            }
            if (resolvedSha1.isNotBlank()) {
                append("\nSHA-1=").append(resolvedSha1)
            }
        }
    }
    Log.e(
        "Auth",
        "$sourceTag failed [${e.javaClass.name}] ($errorCode) clientId=$resolvedClientId sha1=$resolvedSha1: $fullMessage",
        e
    )
    CrashDiagnosticsStore.recordAuthException(
        context = context,
        tag = sourceTag,
        throwable = e,
        formattedMessage = fullMessage,
        errorCode = errorCode,
        serverClientId = resolvedClientId,
        signingSha1 = resolvedSha1
    )
    val deliverUiFeedback = {
        Toast.makeText(context.applicationContext, baseFormatted, Toast.LENGTH_LONG).show()
        onAuthError(fullMessage)
    }
    if (Looper.myLooper() == Looper.getMainLooper()) {
        deliverUiFeedback()
    } else {
        Handler(Looper.getMainLooper()).post(deliverUiFeedback)
    }
}

internal fun reportAuthNonExceptionFailure(
    context: Context,
    sourceTag: String,
    outcomeName: String,
    message: String,
    onAuthError: (String) -> Unit,
    errorCode: String = "",
    serverClientId: String = "",
    signingSha1: String = ""
) {
    val formatted = if (errorCode.isNotBlank()) {
        "$outcomeName: $message ($errorCode)"
    } else {
        "$outcomeName: $message"
    }
    Log.w("Auth", "$sourceTag outcome: $formatted")
    CrashDiagnosticsStore.recordAuthEvent(
        context = context,
        tag = sourceTag,
        exceptionName = outcomeName,
        message = message,
        errorCode = errorCode,
        serverClientId = serverClientId,
        signingSha1 = signingSha1
    )
    val deliverUiFeedback = {
        Toast.makeText(context.applicationContext, formatted, Toast.LENGTH_LONG).show()
        onAuthError(formatted)
    }
    if (Looper.myLooper() == Looper.getMainLooper()) {
        deliverUiFeedback()
    } else {
        Handler(Looper.getMainLooper()).post(deliverUiFeedback)
    }
}

private class CredentialAttemptCapture {
    var serverClientId: String = ""
    var signingSha1: String = ""
}

private data class CredentialRecoveryResult(
    val credential: Credential,
    val usedFallbackFlow: Boolean
)

/**
 * Attempts Credential Manager Google Sign-In with bounded recovery so `[16] Account reauth failed`
 * or `NoCredentialException` from `GetGoogleIdOption(filterByAuthorizedAccounts = true)` never
 * silently bounces back to `AuthScreen` or loops indefinitely:
 * 1. Tries `GetGoogleIdOption(filterByAuthorizedAccounts = true)` with the Web client ID (`client_type: 3`).
 * 2. On `GetCredentialCancellationException` or `NoCredentialException`, clears stale Credential Manager
 *    state if `[16] Account reauth failed` was encountered and falls back to `GetSignInWithGoogleOption`
 *    with the Web client ID (`client_type: 3`).
 * 3. If `GetSignInWithGoogleOption` hits `[16] Account reauth failed` before state was cleared, clears
 *    Credential Manager state once and retries `GetSignInWithGoogleOption` one final time.
 */
private suspend fun requestGoogleCredentialWithRecovery(
    context: Context,
    activity: Activity,
    credentialManager: CredentialManager,
    webClientId: String,
    sourceTag: String,
    capture: CredentialAttemptCapture
): CredentialRecoveryResult {
    var clearedStaleState = false

    val authorizedGoogleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(webClientId)
        .setAutoSelectEnabled(false)
        .build()
    val authorizedRequest = GetCredentialRequest.Builder()
        .addCredentialOption(authorizedGoogleIdOption)
        .build()

    // Capture exact serverClientId & runtime signing SHA-1 right before CredentialManager.getCredential
    capture.serverClientId = webClientId
    capture.signingSha1 = captureRuntimeSigningSha1(context)

    val primaryError: GetCredentialException = try {
        val credential = credentialManager.getCredential(activity, authorizedRequest).credential
        return CredentialRecoveryResult(credential = credential, usedFallbackFlow = false)
    } catch (e: GetCredentialCancellationException) {
        e
    } catch (e: NoCredentialException) {
        e
    }

    val primaryReauthFailed = isAccountReauthFailed(primaryError)
    Log.w(
        "Auth",
        "$sourceTag: GetGoogleIdOption(filterByAuthorizedAccounts=true) failed with " +
            "${formatAuthExceptionMessage(primaryError)}; falling back to GetSignInWithGoogleOption " +
            "(reauthFailed=$primaryReauthFailed, serverClientId=${capture.serverClientId}, sha1=${capture.signingSha1})"
    )

    if (primaryReauthFailed) {
        clearedStaleState = true
        CrashDiagnosticsStore.recordAuthEvent(
            context = context,
            tag = sourceTag,
            exceptionName = "ClearingStaleCredentialState",
            message = "Detected [16] Account reauth failed on GetGoogleIdOption; clearing credential state and falling back to GetSignInWithGoogleOption. Primary: ${formatExceptionMessageWithCause(primaryError)}",
            errorCode = extractAuthErrorCode(primaryError),
            serverClientId = capture.serverClientId,
            signingSha1 = capture.signingSha1
        )
        runCatching {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        }.onFailure { clearErr ->
            Log.w("Auth", "$sourceTag: clearCredentialState failed before fallback", clearErr)
        }
    } else {
        CrashDiagnosticsStore.recordAuthEvent(
            context = context,
            tag = sourceTag,
            exceptionName = "FallbackToSignInWithGoogle",
            message = "GetGoogleIdOption returned ${primaryError::class.simpleName}; falling back to GetSignInWithGoogleOption (client_type 3 Web client ID).",
            errorCode = extractAuthErrorCode(primaryError),
            serverClientId = capture.serverClientId,
            signingSha1 = capture.signingSha1
        )
    }

    val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(serverClientId = webClientId)
        .build()
    val fallbackRequest = GetCredentialRequest.Builder()
        .addCredentialOption(signInWithGoogleOption)
        .build()

    // Capture exact serverClientId & runtime signing SHA-1 right before fallback CredentialManager.getCredential
    capture.serverClientId = webClientId
    capture.signingSha1 = captureRuntimeSigningSha1(context)

    val fallbackCredential = try {
        credentialManager.getCredential(activity, fallbackRequest).credential
    } catch (fallbackErr: GetCredentialCancellationException) {
        if (isAccountReauthFailed(fallbackErr) && !clearedStaleState) {
            clearedStaleState = true
            Log.w(
                "Auth",
                "$sourceTag: GetSignInWithGoogleOption hit [16] Account reauth failed; clearing stale credential state and retrying once (serverClientId=${capture.serverClientId}, sha1=${capture.signingSha1}).",
                fallbackErr
            )
            CrashDiagnosticsStore.recordAuthEvent(
                context = context,
                tag = sourceTag,
                exceptionName = "ClearingStaleCredentialState",
                message = "Detected [16] Account reauth failed on GetSignInWithGoogleOption; clearing credential state and retrying once. Detail: ${formatExceptionMessageWithCause(fallbackErr)}",
                errorCode = extractAuthErrorCode(fallbackErr),
                serverClientId = capture.serverClientId,
                signingSha1 = capture.signingSha1
            )
            runCatching {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            }.onFailure { clearErr ->
                Log.w("Auth", "$sourceTag: clearCredentialState failed before retry", clearErr)
            }
            capture.serverClientId = webClientId
            capture.signingSha1 = captureRuntimeSigningSha1(context)
            credentialManager.getCredential(activity, fallbackRequest).credential
        } else {
            throw fallbackErr
        }
    }

    return CredentialRecoveryResult(credential = fallbackCredential, usedFallbackFlow = true)
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
    onAuthError: (String) -> Unit = {}
) {
    val activity: Activity
    val webClientId: String
    try {
        val existingUser = Firebase.auth.currentUser
        if (existingUser != null) {
            CrashDiagnosticsStore.recordAuthEvent(
                context = context,
                tag = "attemptAutoSignIn",
                exceptionName = "AlreadySignedIn",
                message = "Existing FirebaseAuth session: ${existingUser.email ?: existingUser.uid}"
            )
            onAuthSuccess()
            return
        }
        webClientId = resolveWebClientId(context)
        val resolvedActivity = context.findActivity()
        if (resolvedActivity == null) {
            reportAuthNonExceptionFailure(
                context = context,
                sourceTag = "attemptAutoSignIn",
                outcomeName = "MissingHostActivity",
                message = "Unable to launch auto sign-in from current context.",
                onAuthError = onAuthError,
                errorCode = "NO_HOST_ACTIVITY"
            )
            onUnauthenticated()
            return
        }
        activity = resolvedActivity
    } catch (e: GetCredentialException) {
        reportAuthException(context, "attemptAutoSignIn", e, onAuthError)
        onUnauthenticated()
        return
    } catch (e: ApiException) {
        reportAuthException(context, "attemptAutoSignIn", e, onAuthError)
        onUnauthenticated()
        return
    } catch (e: FirebaseAuthException) {
        reportAuthException(context, "attemptAutoSignIn", e, onAuthError)
        onUnauthenticated()
        return
    } catch (e: Exception) {
        reportAuthException(context, "attemptAutoSignIn", e, onAuthError)
        onUnauthenticated()
        return
    }

    scope.launch {
        val attemptCapture = CredentialAttemptCapture().apply {
            serverClientId = webClientId
            signingSha1 = captureRuntimeSigningSha1(context)
        }
        try {
            CrashDiagnosticsStore.recordAuthEvent(
                context = context,
                tag = "attemptAutoSignIn",
                exceptionName = "AutoSignInRequested",
                message = "Requesting authorized Google credential via CredentialManager.",
                serverClientId = attemptCapture.serverClientId,
                signingSha1 = attemptCapture.signingSha1
            )
            val recovery = requestGoogleCredentialWithRecovery(
                context = context,
                activity = activity,
                credentialManager = credentialManager,
                webClientId = webClientId,
                sourceTag = "attemptAutoSignIn",
                capture = attemptCapture
            )
            val cred = recovery.credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                if (token.isNullOrBlank()) {
                    reportAuthNonExceptionFailure(
                        context = context,
                        sourceTag = "attemptAutoSignIn",
                        outcomeName = "BlankIdToken",
                        message = "Auto sign-in did not return a valid ID token.",
                        onAuthError = onAuthError,
                        errorCode = "NO_ID_TOKEN",
                        serverClientId = attemptCapture.serverClientId,
                        signingSha1 = attemptCapture.signingSha1
                    )
                    onUnauthenticated()
                    return@launch
                }
                val authResult = Firebase.auth
                    .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
                    .await()
                val activeUser = authResult.user ?: Firebase.auth.currentUser
                if (activeUser == null) {
                    reportAuthNonExceptionFailure(
                        context = context,
                        sourceTag = "attemptAutoSignIn",
                        outcomeName = "MissingFirebaseSession",
                        message = "FirebaseAuth signInWithCredential completed with null user.",
                        onAuthError = onAuthError,
                        errorCode = "NULL_FIREBASE_USER",
                        serverClientId = attemptCapture.serverClientId,
                        signingSha1 = attemptCapture.signingSha1
                    )
                    onUnauthenticated()
                    return@launch
                }
                CrashDiagnosticsStore.recordAuthEvent(
                    context = context,
                    tag = "attemptAutoSignIn",
                    exceptionName = "AutoSignInSuccess",
                    message = "Signed in as ${activeUser.email ?: activeUser.uid}",
                    serverClientId = attemptCapture.serverClientId,
                    signingSha1 = attemptCapture.signingSha1
                )
                onAuthSuccess()
            } else {
                reportAuthNonExceptionFailure(
                    context = context,
                    sourceTag = "attemptAutoSignIn",
                    outcomeName = "UnexpectedCredentialType",
                    message = "Unexpected credential type returned: ${cred.type}",
                    onAuthError = onAuthError,
                    errorCode = "TYPE=${cred.type}",
                    serverClientId = attemptCapture.serverClientId,
                    signingSha1 = attemptCapture.signingSha1
                )
                onUnauthenticated()
            }
        } catch (e: GetCredentialException) {
            reportAuthException(
                context = context,
                sourceTag = "attemptAutoSignIn",
                e = e,
                extraDiagnosticContext = null,
                serverClientId = attemptCapture.serverClientId,
                signingSha1 = attemptCapture.signingSha1,
                onAuthError = onAuthError
            )
            onUnauthenticated()
        } catch (e: ApiException) {
            reportAuthException(
                context = context,
                sourceTag = "attemptAutoSignIn",
                e = e,
                extraDiagnosticContext = null,
                serverClientId = attemptCapture.serverClientId,
                signingSha1 = attemptCapture.signingSha1,
                onAuthError = onAuthError
            )
            onUnauthenticated()
        } catch (e: FirebaseAuthException) {
            reportAuthException(
                context = context,
                sourceTag = "attemptAutoSignIn",
                e = e,
                extraDiagnosticContext = null,
                serverClientId = attemptCapture.serverClientId,
                signingSha1 = attemptCapture.signingSha1,
                onAuthError = onAuthError
            )
            onUnauthenticated()
        } catch (e: CancellationException) {
            CrashDiagnosticsStore.recordAuthEvent(
                context = context,
                tag = "attemptAutoSignIn",
                exceptionName = e.javaClass.name,
                message = e.localizedMessage ?: "Auto sign-in coroutine cancelled.",
                errorCode = "COROUTINE_CANCELLED",
                serverClientId = attemptCapture.serverClientId,
                signingSha1 = attemptCapture.signingSha1
            )
            throw e
        } catch (e: Exception) {
            reportAuthException(
                context = context,
                sourceTag = "attemptAutoSignIn",
                e = e,
                extraDiagnosticContext = null,
                serverClientId = attemptCapture.serverClientId,
                signingSha1 = attemptCapture.signingSha1,
                onAuthError = onAuthError
            )
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    @Suppress("UNUSED_PARAMETER")
    onAuthCancelled: () -> Unit = {}
) {
    val activity: Activity
    val webClientId: String
    try {
        webClientId = resolveWebClientId(context)
        val resolvedActivity = context.findActivity()
        if (resolvedActivity == null) {
            reportAuthNonExceptionFailure(
                context = context,
                sourceTag = "onGoogleSignInClicked",
                outcomeName = "MissingHostActivity",
                message = "Unable to launch sign-in from current context.",
                onAuthError = onAuthError,
                errorCode = "NO_HOST_ACTIVITY"
            )
            return
        }
        activity = resolvedActivity
    } catch (e: GetCredentialException) {
        reportAuthException(context, "onGoogleSignInClicked", e, onAuthError)
        return
    } catch (e: ApiException) {
        reportAuthException(context, "onGoogleSignInClicked", e, onAuthError)
        return
    } catch (e: FirebaseAuthException) {
        reportAuthException(context, "onGoogleSignInClicked", e, onAuthError)
        return
    } catch (e: Exception) {
        reportAuthException(context, "onGoogleSignInClicked", e, onAuthError)
        return
    }

    scope.launch {
        val attemptCapture = CredentialAttemptCapture().apply {
            serverClientId = webClientId
            signingSha1 = captureRuntimeSigningSha1(context)
        }
        try {
            CrashDiagnosticsStore.recordAuthEvent(
                context = context,
                tag = "onGoogleSignInClicked",
                exceptionName = "CredentialRequestStarted",
                message = "Starting Google Sign-In via CredentialManager (client_type 3 Web client ID).",
                serverClientId = attemptCapture.serverClientId,
                signingSha1 = attemptCapture.signingSha1
            )
            val recovery = requestGoogleCredentialWithRecovery(
                context = context,
                activity = activity,
                credentialManager = credentialManager,
                webClientId = webClientId,
                sourceTag = "onGoogleSignInClicked",
                capture = attemptCapture
            )
            val cred = recovery.credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val parsed = GoogleIdTokenCredential.createFrom(cred.data)
                val token = parsed.idToken
                if (token.isNullOrBlank()) {
                    reportAuthNonExceptionFailure(
                        context = context,
                        sourceTag = "onGoogleSignInClicked",
                        outcomeName = "BlankIdToken",
                        message = "Google Sign-In did not return a valid ID token.",
                        onAuthError = onAuthError,
                        errorCode = "NO_ID_TOKEN",
                        serverClientId = attemptCapture.serverClientId,
                        signingSha1 = attemptCapture.signingSha1
                    )
                    return@launch
                }
                CrashDiagnosticsStore.recordAuthEvent(
                    context = context,
                    tag = "onGoogleSignInClicked",
                    exceptionName = "FirebaseAuthRequested",
                    message = "Received Google ID token; exchanging with FirebaseAuth.",
                    serverClientId = attemptCapture.serverClientId,
                    signingSha1 = attemptCapture.signingSha1
                )
                val authResult = Firebase.auth
                    .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
                    .await()
                val activeUser = authResult.user ?: Firebase.auth.currentUser
                if (activeUser == null) {
                    reportAuthNonExceptionFailure(
                        context = context,
                        sourceTag = "onGoogleSignInClicked",
                        outcomeName = "MissingFirebaseSession",
                        message = "Sign-in completed without an active user session.",
                        onAuthError = onAuthError,
                        errorCode = "NULL_FIREBASE_USER",
                        serverClientId = attemptCapture.serverClientId,
                        signingSha1 = attemptCapture.signingSha1
                    )
                    return@launch
                }
                CrashDiagnosticsStore.recordAuthEvent(
                    context = context,
                    tag = "onGoogleSignInClicked",
                    exceptionName = "SignInSuccess",
                    message = "Signed in as ${activeUser.email ?: activeUser.uid}",
                    serverClientId = attemptCapture.serverClientId,
                    signingSha1 = attemptCapture.signingSha1
                )
                onAuthSuccess()
            } else {
                reportAuthNonExceptionFailure(
                    context = context,
                    sourceTag = "onGoogleSignInClicked",
                    outcomeName = "UnexpectedCredentialType",
                    message = "Unexpected credential type returned: ${cred.type}",
                    onAuthError = onAuthError,
                    errorCode = "TYPE=${cred.type}",
                    serverClientId = attemptCapture.serverClientId,
                    signingSha1 = attemptCapture.signingSha1
                )
            }
        } catch (e: GetCredentialException) {
            val extra = if (isAccountReauthFailed(e)) {
                "Recovery fallback to GetSignInWithGoogleOption also failed; verify Play App Signing / upload SHA-1 for com.aistudio.voxstage.rkmvqp in Firebase Console."
            } else {
                null
            }
            reportAuthException(
                context = context,
                sourceTag = "onGoogleSignInClicked",
                e = e,
                extraDiagnosticContext = extra,
                serverClientId = attemptCapture.serverClientId,
                signingSha1 = attemptCapture.signingSha1,
                onAuthError = onAuthError
            )
        } catch (e: ApiException) {
            reportAuthException(
                context = context,
                sourceTag = "onGoogleSignInClicked",
                e = e,
                extraDiagnosticContext = null,
                serverClientId = attemptCapture.serverClientId,
                signingSha1 = attemptCapture.signingSha1,
                onAuthError = onAuthError
            )
        } catch (e: FirebaseAuthException) {
            reportAuthException(
                context = context,
                sourceTag = "onGoogleSignInClicked",
                e = e,
                extraDiagnosticContext = null,
                serverClientId = attemptCapture.serverClientId,
                signingSha1 = attemptCapture.signingSha1,
                onAuthError = onAuthError
            )
        } catch (e: CancellationException) {
            CrashDiagnosticsStore.recordAuthEvent(
                context = context,
                tag = "onGoogleSignInClicked",
                exceptionName = e.javaClass.name,
                message = e.localizedMessage ?: "Google Sign-In coroutine cancelled.",
                errorCode = "COROUTINE_CANCELLED",
                serverClientId = attemptCapture.serverClientId,
                signingSha1 = attemptCapture.signingSha1
            )
            throw e
        } catch (e: Exception) {
            reportAuthException(
                context = context,
                sourceTag = "onGoogleSignInClicked",
                e = e,
                extraDiagnosticContext = null,
                serverClientId = attemptCapture.serverClientId,
                signingSha1 = attemptCapture.signingSha1,
                onAuthError = onAuthError
            )
        }
    }
}

fun signOutFromVoxStage(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onBeforeSignOut: suspend () -> Unit = {},
    onSignOutComplete: () -> Unit = {},
    context: Context? = null,
    onSignOutError: (String) -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                onBeforeSignOut()
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: GetCredentialException) {
                if (context != null) {
                    reportAuthException(context, "signOutFromVoxStage", e, onSignOutError)
                } else {
                    Log.e("Auth", "Failed to clear credential state: ${formatAuthExceptionMessage(e)}", e)
                    onSignOutError(formatAuthExceptionMessage(e))
                }
            } catch (e: ApiException) {
                if (context != null) {
                    reportAuthException(context, "signOutFromVoxStage", e, onSignOutError)
                } else {
                    Log.e("Auth", "Failed to clear credential state: ${formatAuthExceptionMessage(e)}", e)
                    onSignOutError(formatAuthExceptionMessage(e))
                }
            } catch (e: FirebaseAuthException) {
                if (context != null) {
                    reportAuthException(context, "signOutFromVoxStage", e, onSignOutError)
                } else {
                    Log.e("Auth", "Failed to clear credential state: ${formatAuthExceptionMessage(e)}", e)
                    onSignOutError(formatAuthExceptionMessage(e))
                }
            } catch (e: CancellationException) {
                if (context != null) {
                    CrashDiagnosticsStore.recordAuthEvent(
                        context = context,
                        tag = "signOutFromVoxStage",
                        exceptionName = e::class.simpleName ?: "CancellationException",
                        message = e.localizedMessage ?: "Sign-out coroutine cancelled."
                    )
                }
                throw e
            } catch (e: Exception) {
                if (context != null) {
                    reportAuthException(context, "signOutFromVoxStage", e, onSignOutError)
                } else {
                    Log.e("Auth", "Failed to clear credential state: ${formatAuthExceptionMessage(e)}", e)
                    onSignOutError(formatAuthExceptionMessage(e))
                }
            } finally {
                try {
                    Firebase.auth.signOut()
                } catch (e: FirebaseAuthException) {
                    if (context != null) {
                        reportAuthException(context, "signOutFromVoxStage.signOut", e, onSignOutError)
                    } else {
                        Log.e("Auth", "Firebase signOut failed: ${formatAuthExceptionMessage(e)}", e)
                        onSignOutError(formatAuthExceptionMessage(e))
                    }
                } catch (e: Exception) {
                    if (context != null) {
                        reportAuthException(context, "signOutFromVoxStage.signOut", e, onSignOutError)
                    } else {
                        Log.e("Auth", "Firebase signOut failed: ${formatAuthExceptionMessage(e)}", e)
                        onSignOutError(formatAuthExceptionMessage(e))
                    }
                }
                onSignOutComplete()
            }
        }
    }
}
