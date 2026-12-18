package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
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

internal fun formatAuthExceptionMessage(e: Throwable): String {
    val base = "${e::class.simpleName}: ${e.localizedMessage}"
    return if (e is ApiException) {
        "$base (statusCode=${e.statusCode})"
    } else {
        base
    }
}

internal fun reportAuthException(
    context: Context,
    sourceTag: String,
    e: Throwable,
    onAuthError: (String) -> Unit
) {
    val formatted = formatAuthExceptionMessage(e)
    Log.e("Auth", "$sourceTag failed: $formatted", e)
    CrashDiagnosticsStore.recordCrash(
        context = context,
        threadName = Thread.currentThread().name,
        throwable = e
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

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
    onAuthError: (String) -> Unit = {}
) {
    val request: GetCredentialRequest
    val activity: Activity
    try {
        if (Firebase.auth.currentUser != null) {
            onAuthSuccess()
            return
        }
        val clientId = context.getString(R.string.default_web_client_id)
        activity = context.findActivity()
            ?: throw IllegalStateException("Unable to launch auto sign-in from current context.")
        // One credential option per GetCredentialRequest (API 36 bottom sheet responsiveness)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(false)
            .build()
        request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()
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
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                val err = IllegalStateException("Unexpected credential type returned: ${cred.type}")
                reportAuthException(context, "attemptAutoSignIn", err, onAuthError)
                onUnauthenticated()
            }
        } catch (e: GetCredentialException) {
            reportAuthException(context, "attemptAutoSignIn", e, onAuthError)
            onUnauthenticated()
        } catch (e: ApiException) {
            reportAuthException(context, "attemptAutoSignIn", e, onAuthError)
            onUnauthenticated()
        } catch (e: FirebaseAuthException) {
            reportAuthException(context, "attemptAutoSignIn", e, onAuthError)
            onUnauthenticated()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            reportAuthException(context, "attemptAutoSignIn", e, onAuthError)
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
    val request: GetCredentialRequest
    try {
        val clientId = context.getString(R.string.default_web_client_id)
        activity = context.findActivity()
            ?: throw IllegalStateException("Unable to launch sign-in from current context.")
        // One credential option per GetCredentialRequest for interactive Google Sign-In
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()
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
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val parsed = GoogleIdTokenCredential.createFrom(cred.data)
                val token = parsed.idToken
                if (token.isNullOrBlank()) {
                    throw IllegalStateException("Google Sign-In did not return a valid ID token.")
                }
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                if (Firebase.auth.currentUser == null) {
                    throw IllegalStateException("Sign-in completed without an active user session.")
                }
                onAuthSuccess()
            } else {
                throw IllegalStateException("Unexpected credential type returned: ${cred.type}")
            }
        } catch (e: GetCredentialException) {
            reportAuthException(context, "onGoogleSignInClicked", e, onAuthError)
        } catch (e: ApiException) {
            reportAuthException(context, "onGoogleSignInClicked", e, onAuthError)
        } catch (e: FirebaseAuthException) {
            reportAuthException(context, "onGoogleSignInClicked", e, onAuthError)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            reportAuthException(context, "onGoogleSignInClicked", e, onAuthError)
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
            } catch (e: Exception) {
                if (e is CancellationException) throw e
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
