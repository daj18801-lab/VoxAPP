package com.example

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.AuthScreen
import com.example.auth.TesterSession
import com.example.auth.TesterSessionManager
import com.example.auth.authStateFlow
import com.example.data.AppConfig
import com.example.data.VoxStageRepository
import com.example.media.ActiveRoomSessionManager
import com.example.media.CallRingtoneEngine
import com.example.media.LivePttSessionManager
import com.example.media.PrivateVoiceCallSessionManager
import com.example.notifications.DirectMessageNotificationPrefs
import com.example.ui.screens.TesterVoxStageApp
import com.example.ui.theme.AppThemePreferences
import com.example.ui.theme.VoxStageTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.flowOf

internal fun resolveFirestoreInstance(context: Context, databaseId: String): FirebaseFirestore {
    runCatching {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
    }
    val cleanId = databaseId.trim()
    if (
        cleanId.isNotEmpty() &&
        !cleanId.equals("(default)", ignoreCase = true) &&
        !cleanId.equals("default", ignoreCase = true)
    ) {
        runCatching { FirebaseFirestore.getInstance(cleanId) }
            .getOrNull()
            ?.let { return it }
    }
    return runCatching { FirebaseFirestore.getInstance() }
        .getOrElse {
            throw IllegalStateException("FirebaseFirestore could not be initialized", it)
        }
}

@Composable
fun VoxStageRoot(
    pendingDmThreadId: String? = null,
    onConsumePendingDmThread: () -> Unit = {},
    pendingUserProfileId: String? = null,
    onConsumePendingUserProfile: () -> Unit = {},
    pendingRoomId: String? = null,
    onConsumePendingRoom: () -> Unit = {},
    pendingAddUserPttThreadId: String? = null,
    onConsumePendingAddUserPttThread: () -> Unit = {},
    pendingAddUserVoiceCallThreadId: String? = null,
    onConsumePendingAddUserVoiceCallThread: () -> Unit = {},
    pendingAcceptVoiceCallThreadId: String? = null,
    onConsumePendingAcceptVoiceCallThread: () -> Unit = {},
    pendingAcceptLivePttInviteThreadId: String? = null,
    onConsumePendingAcceptLivePttInviteThread: () -> Unit = {},
    isInPipMode: Boolean = false,
    onEnterPipMode: () -> Unit = {}
) {
    val context = LocalContext.current
    val auth = remember(context) {
        runCatching {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            Firebase.auth
        }.onFailure { err ->
            Log.e("VoxStageRoot", "FirebaseAuth unavailable during startup", err)
        }.getOrNull()
    }
    val currentUser by (auth?.authStateFlow() ?: flowOf(null))
        .collectAsStateWithLifecycle(initialValue = runCatching { auth?.currentUser }.getOrNull())
    val user = currentUser

    val firestoreDatabaseId = remember(context) {
        runCatching { context.getString(R.string.firestore_database_id) }.getOrDefault("")
    }
    val publicConfigRepo = remember(context, firestoreDatabaseId) {
        runCatching {
            VoxStageRepository(resolveFirestoreInstance(context, firestoreDatabaseId))
        }.onFailure { err ->
            Log.e("VoxStageRoot", "Firestore unavailable for appConfig during startup", err)
        }.getOrNull()
    }
    val appConfig by (publicConfigRepo?.observeAppConfig() ?: flowOf(AppConfig()))
        .collectAsStateWithLifecycle(initialValue = AppConfig())

    var activeTesterSession by remember {
        mutableStateOf<TesterSession?>(
            runCatching { TesterSessionManager.getActiveSession(context) }.getOrNull()
        )
    }
    var testerNoticeMessage by remember { mutableStateOf<String?>(null) }
    var pendingAdminRelogin by remember { mutableStateOf(false) }

    val rootLifecycleOwner = LocalLifecycleOwner.current
    var showFirstOpenOverlayDialog by remember(context) {
        val canDraw = Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
            runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)
        mutableStateOf(
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                !canDraw &&
                !DirectMessageNotificationPrefs.hasPromptedOverlayOnFirstOpen(context)
        )
    }
    DisposableEffect(rootLifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)
            ) {
                DirectMessageNotificationPrefs.setPromptedOverlayOnFirstOpen(context, true)
                showFirstOpenOverlayDialog = false
            }
        }
        rootLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { rootLifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        AppThemePreferences.ensureLoaded(context)
    }
    val selectedSignedOutTheme by AppThemePreferences.selectedTheme.collectAsStateWithLifecycle()

    if (user == null) {
        LaunchedEffect(Unit) {
            com.example.media.AppConnectionShutdownManager.resetLoginSessionState()
            runCatching { CallRingtoneEngine.stopAll() }
            runCatching { PrivateVoiceCallSessionManager.endAnyActiveCallForAppClose(context) }
            runCatching { LivePttSessionManager.disconnectAllForAppClose(context) }
            runCatching { LivePttSessionManager.resetVolumeDownVoiceNoteState(context, clearInitializedUid = true) }
            runCatching { ActiveRoomSessionManager.clearAllForShutdown() }
        }
        val activeSignedOutTheme = remember(selectedSignedOutTheme) {
            AppThemePreferences.resolveTheme(selectedSignedOutTheme, nightModeEnabled = false)
        }
        LaunchedEffect(activeSignedOutTheme.isDark) {
            runCatching {
                (context as? ComponentActivity)?.enableEdgeToEdge(
                    statusBarStyle = if (!activeSignedOutTheme.isDark) {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    } else {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (!activeSignedOutTheme.isDark) {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    } else {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    }
                )
            }
        }
        val activeSignedOutLayout = remember(context) {
            com.example.ui.theme.AppLayoutPreferences.getLastResolvedLayout(context)
        }
        val currentTester = activeTesterSession
        VoxStageTheme(
            darkTheme = activeSignedOutTheme.isDark,
            themeOption = activeSignedOutTheme,
            appLayoutOption = activeSignedOutLayout
        ) {
            if (currentTester != null && appConfig.trialLoginsEnabled) {
                key(currentTester.sessionId) {
                    TesterVoxStageApp(
                        testerSession = currentTester,
                        appConfig = appConfig,
                        onTierChanged = { newTier ->
                            activeTesterSession = activeTesterSession?.copy(tier = newTier)
                        },
                        onLogOffAndWipe = { reason ->
                            runCatching { TesterSessionManager.logOffAndDeleteAll(context) }
                            activeTesterSession = null
                            testerNoticeMessage = reason
                        }
                    )
                }
            } else {
                if (currentTester != null) {
                    runCatching { TesterSessionManager.logOffAndDeleteAll(context) }
                    activeTesterSession = null
                    testerNoticeMessage = "Tester account was turned off by the Administrator — all tester activity has been deleted."
                }
                AuthScreen(
                    appConfig = appConfig,
                    testerNoticeMessage = testerNoticeMessage,
                    pendingAdminRelogin = pendingAdminRelogin,
                    onAdminReloginHandled = { pendingAdminRelogin = false },
                    onAuthSuccess = {
                        com.example.media.AppConnectionShutdownManager.resetLoginSessionState()
                        runCatching { LivePttSessionManager.resetVolumeDownVoiceNoteState(context, clearInitializedUid = true) }
                        runCatching { TesterSessionManager.logOffAndDeleteAll(context) }
                        testerNoticeMessage = null
                        activeTesterSession = null
                        pendingAdminRelogin = false
                    },
                    onTesterLoginStarted = { startedSession ->
                        testerNoticeMessage = null
                        activeTesterSession = startedSession
                    }
                )
            }
            if (showFirstOpenOverlayDialog && currentTester != null) {
                FirstOpenOverlayPermissionDialog(
                    onOpenSettings = {
                        DirectMessageNotificationPrefs.setPromptedOverlayOnFirstOpen(context, true)
                        showFirstOpenOverlayDialog = false
                        openAlwaysOnTopSettings(context)
                    },
                    onDismiss = {
                        DirectMessageNotificationPrefs.setPromptedOverlayOnFirstOpen(context, true)
                        showFirstOpenOverlayDialog = false
                    }
                )
            }
        }
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedVoxStageApp(
                currentUserId = uid,
                initialDisplayName = user.displayName ?: "Studio Host",
                initialEmail = user.email ?: "",
                initialEmailVerified = user.isEmailVerified,
                pendingDmThreadId = pendingDmThreadId,
                onConsumePendingDmThread = onConsumePendingDmThread,
                pendingUserProfileId = pendingUserProfileId,
                onConsumePendingUserProfile = onConsumePendingUserProfile,
                pendingRoomId = pendingRoomId,
                onConsumePendingRoom = onConsumePendingRoom,
                pendingAddUserPttThreadId = pendingAddUserPttThreadId,
                onConsumePendingAddUserPttThread = onConsumePendingAddUserPttThread,
                pendingAddUserVoiceCallThreadId = pendingAddUserVoiceCallThreadId,
                onConsumePendingAddUserVoiceCallThread = onConsumePendingAddUserVoiceCallThread,
                pendingAcceptVoiceCallThreadId = pendingAcceptVoiceCallThreadId,
                onConsumePendingAcceptVoiceCallThread = onConsumePendingAcceptVoiceCallThread,
                pendingAcceptLivePttInviteThreadId = pendingAcceptLivePttInviteThreadId,
                onConsumePendingAcceptLivePttInviteThread = onConsumePendingAcceptLivePttInviteThread,
                isInPipMode = isInPipMode,
                onEnterPipMode = onEnterPipMode,
                onRequestAdminRelogin = {
                    pendingAdminRelogin = true
                    testerNoticeMessage = "Admin preview closed — signing you back in as Admin."
                }
            )
        }
    }
}

internal fun openAlwaysOnTopSettings(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
    val pkgIntent = Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${context.packageName}")
    ).apply {
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val opened = runCatching {
        context.startActivity(pkgIntent)
    }.isSuccess
    if (!opened) {
        val fallback = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(fallback) }
    }
}

@Composable
private fun FirstOpenOverlayPermissionDialog(
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("first_open_overlay_permission_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Rounded.Layers,
                contentDescription = "Display over other apps",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "Allow Always On Top",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Text(
                text = "Enable \"Display over other apps\" (Always on top) in your phone settings so VOX Floating Push-to-Talk and urgent alerts can stay accessible while you use other apps.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("first_open_overlay_open_settings_button")
            ) {
                Text("Open Settings")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("first_open_overlay_not_now_button")
            ) {
                Text("Not Now")
            }
        }
    )
}
