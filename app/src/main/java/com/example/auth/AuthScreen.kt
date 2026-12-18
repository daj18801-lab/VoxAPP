package com.example.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AppConfig
import com.example.security.CrashDiagnosticsStore
import com.example.security.DeviceBanManager
import com.example.security.RecordedAuthDiagnostic
import com.example.ui.components.LegalPolicyConfig
import com.example.ui.components.LegalPolicyModalSheet
import com.example.ui.components.LegalPolicyType
import com.example.ui.components.PolicyAcceptancePrefs
import com.example.ui.components.PolicyAgreementCheckboxRow
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuthException
import kotlinx.coroutines.CancellationException

private const val SHOW_TESTER_LOGIN_ON_AUTH_SCREEN = false

@Composable
fun AuthScreen(
    appConfig: AppConfig = AppConfig(),
    testerNoticeMessage: String? = null,
    pendingAdminRelogin: Boolean = false,
    onAdminReloginHandled: () -> Unit = {},
    onAuthSuccess: () -> Unit,
    onTesterLoginStarted: (TesterSession) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var credentialManagerInitError by remember { mutableStateOf<Throwable?>(null) }
    val credentialManager = remember(context) {
        try {
            CredentialManager.create(context)
        } catch (e: GetCredentialException) {
            credentialManagerInitError = e
            null
        } catch (e: ApiException) {
            credentialManagerInitError = e
            null
        } catch (e: FirebaseAuthException) {
            credentialManagerInitError = e
            null
        } catch (e: Exception) {
            credentialManagerInitError = e
            null
        }
    }

    var isLoading by remember { mutableStateOf(false) }
    var isCheckingAutoSignIn by remember { mutableStateOf(false) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var hasAcceptedPolicies by rememberSaveable { mutableStateOf(false) }
    var activeLegalPolicySheet by remember { mutableStateOf<LegalPolicyType?>(null) }
    val latestAuthDiagnostic by CrashDiagnosticsStore.lastAuthEvent.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        CrashDiagnosticsStore.loadAuthEvent(context)
    }

    LaunchedEffect(credentialManagerInitError) {
        credentialManagerInitError?.let { err ->
            reportAuthException(context, "AuthScreen.CredentialManager.create", err) { msg ->
                errorMessage = msg
            }
        }
    }

    var testerUsernameInput by remember { mutableStateOf("") }
    var selectedStartTier by remember { mutableStateOf(TesterTier.FREE) }
    var testerError by remember { mutableStateOf<String?>(null) }
    var isTesterUsernameFocused by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val imeBottomPx = WindowInsets.ime.getBottom(LocalDensity.current)

    LaunchedEffect(isTesterUsernameFocused, imeBottomPx) {
        if (isTesterUsernameFocused && imeBottomPx > 0) {
            kotlinx.coroutines.delay(80L)
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    val isLocallyDeviceBanned = remember(context) {
        runCatching { DeviceBanManager.isLocallyDeviceBanned(context) }.getOrDefault(false)
    }
    val localDeviceBanReason = remember(context) {
        runCatching { DeviceBanManager.getLocalDeviceBanReason(context) }.getOrDefault("")
    }

    LaunchedEffect(pendingAdminRelogin) {
        if (pendingAdminRelogin) {
            CrashDiagnosticsStore.recordAuthEvent(
                context = context,
                tag = "AuthScreen.pendingAdminRelogin",
                exceptionName = "AdminReloginStarted",
                message = "Starting automatic admin Google Sign-In."
            )
            isCheckingAutoSignIn = false
            isLoading = true
            onAdminReloginHandled()
            try {
                val activeCredentialManager = credentialManager ?: CredentialManager.create(context)
                onGoogleSignInClicked(
                    context = context,
                    credentialManager = activeCredentialManager,
                    onAuthSuccess = {
                        try {
                            TesterSessionManager.logOffAndDeleteAll(context)
                            CrashDiagnosticsStore.recordAuthEvent(
                                context = context,
                                tag = "AuthScreen.pendingAdminRelogin.onAuthSuccess",
                                exceptionName = "AuthSuccessNavigation",
                                message = "Admin relogin completed; proceeding to app."
                            )
                            isLoading = false
                            onAuthSuccess()
                        } catch (e: GetCredentialException) {
                            reportAuthException(context, "AuthScreen.pendingAdminRelogin.onAuthSuccess", e) { msg ->
                                isLoading = false
                                errorMessage = msg
                            }
                        } catch (e: ApiException) {
                            reportAuthException(context, "AuthScreen.pendingAdminRelogin.onAuthSuccess", e) { msg ->
                                isLoading = false
                                errorMessage = msg
                            }
                        } catch (e: FirebaseAuthException) {
                            reportAuthException(context, "AuthScreen.pendingAdminRelogin.onAuthSuccess", e) { msg ->
                                isLoading = false
                                errorMessage = msg
                            }
                        } catch (e: Exception) {
                            reportAuthException(context, "AuthScreen.pendingAdminRelogin.onAuthSuccess", e) { msg ->
                                isLoading = false
                                errorMessage = msg
                            }
                        }
                    },
                    onAuthError = { msg ->
                        isLoading = false
                        errorMessage = msg
                    },
                    scope = scope,
                    onAuthCancelled = {
                        CrashDiagnosticsStore.recordAuthEvent(
                            context = context,
                            tag = "AuthScreen.pendingAdminRelogin",
                            exceptionName = "AuthCancelled",
                            message = "Admin relogin Google Sign-In was cancelled."
                        )
                        isLoading = false
                    }
                )
            } catch (e: GetCredentialException) {
                reportAuthException(context, "AuthScreen.pendingAdminRelogin", e) { msg ->
                    isLoading = false
                    errorMessage = msg
                }
            } catch (e: ApiException) {
                reportAuthException(context, "AuthScreen.pendingAdminRelogin", e) { msg ->
                    isLoading = false
                    errorMessage = msg
                }
            } catch (e: FirebaseAuthException) {
                reportAuthException(context, "AuthScreen.pendingAdminRelogin", e) { msg ->
                    isLoading = false
                    errorMessage = msg
                }
            } catch (e: CancellationException) {
                CrashDiagnosticsStore.recordAuthEvent(
                    context = context,
                    tag = "AuthScreen.pendingAdminRelogin",
                    exceptionName = e::class.simpleName ?: "CancellationException",
                    message = e.localizedMessage ?: "Admin relogin coroutine cancelled."
                )
                isLoading = false
                throw e
            } catch (e: Exception) {
                reportAuthException(context, "AuthScreen.pendingAdminRelogin", e) { msg ->
                    isLoading = false
                    errorMessage = msg
                }
            }
        } else {
            isCheckingAutoSignIn = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Atmospheric studio hero artwork at top
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_vox_welcome_art_1796213870880),
                contentDescription = "VOX live voice and chat studio artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF061124).copy(alpha = 0.25f),
                                MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                                MaterialTheme.colorScheme.background
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Spacer(modifier = Modifier.height(4.dp))

                com.example.ui.components.CrashDiagnosticsBanner(
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Admin News & Updates Banner (editable in Admin Console)
                if (appConfig.hasVisibleBanner()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.96f),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp)
                            .testTag("login_admin_news_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Campaign,
                                    contentDescription = "App news and updates",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = appConfig.bannerTitle.ifBlank { "VOX News & Updates" },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                if (appConfig.bannerMessage.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = appConfig.bannerMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Brand pill badge
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    shadowElevation = 2.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(LiveCoral)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "LIVE ACTION 24/7 · PTT · CALLS · CHATS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primary,
                        shadowElevation = 6.dp,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.secondary
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = "VOX emblem",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "PTT, calls, video, stories & 24/7 live rooms",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            ) {
                if (isLocallyDeviceBanned) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = LiveCoral.copy(alpha = 0.16f),
                        border = BorderStroke(1.2.dp, LiveCoral.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .testTag("auth_device_banned_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Device Banned from VOX",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = LiveCoral
                            )
                            Text(
                                text = buildString {
                                    append("This device is banned and cannot sign in with alternate emails or tester accounts.")
                                    if (localDeviceBanReason.isNotBlank()) {
                                        append(" ($localDeviceBanReason)")
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (!testerNoticeMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ModAmber.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .testTag("tester_notice_banner")
                    ) {
                        Text(
                            text = testerNoticeMessage,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                if (errorMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .testTag("auth_error_banner")
                    ) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                AuthFeatureHighlightsCard(
                    modifier = Modifier.padding(bottom = 10.dp)
                )

                PolicyAgreementCheckboxRow(
                    checked = hasAcceptedPolicies,
                    onCheckedChange = { hasAcceptedPolicies = it },
                    onOpenTerms = { activeLegalPolicySheet = LegalPolicyType.TERMS_OF_SERVICE },
                    onOpenPrivacy = { activeLegalPolicySheet = LegalPolicyType.PRIVACY_POLICY }
                )

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = {
                        CrashDiagnosticsStore.recordAuthEvent(
                            context = context,
                            tag = "AuthScreen.onGoogleSignInClick",
                            exceptionName = "SignInButtonTapped",
                            message = "Starting Google Sign-In flow."
                        )
                        errorMessage = null
                        try {
                            SubAccountLoginPrefs.clearAll(context)
                            PolicyAcceptancePrefs.markPendingAcceptance(
                                context,
                                LegalPolicyConfig.CURRENT_POLICY_VERSION
                            )
                            val activeCredentialManager = credentialManager ?: CredentialManager.create(context)
                            isLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = activeCredentialManager,
                                onAuthSuccess = {
                                    try {
                                        PolicyAcceptancePrefs.markPendingAcceptance(
                                            context,
                                            LegalPolicyConfig.CURRENT_POLICY_VERSION
                                        )
                                        TesterSessionManager.logOffAndDeleteAll(context)
                                        CrashDiagnosticsStore.recordAuthEvent(
                                            context = context,
                                            tag = "AuthScreen.onAuthSuccess",
                                            exceptionName = "AuthSuccessNavigation",
                                            message = "Google Sign-In completed; proceeding to app."
                                        )
                                        isLoading = false
                                        onAuthSuccess()
                                    } catch (e: GetCredentialException) {
                                        reportAuthException(context, "AuthScreen.onAuthSuccess", e) { msg ->
                                            isLoading = false
                                            errorMessage = msg
                                        }
                                    } catch (e: ApiException) {
                                        reportAuthException(context, "AuthScreen.onAuthSuccess", e) { msg ->
                                            isLoading = false
                                            errorMessage = msg
                                        }
                                    } catch (e: FirebaseAuthException) {
                                        reportAuthException(context, "AuthScreen.onAuthSuccess", e) { msg ->
                                            isLoading = false
                                            errorMessage = msg
                                        }
                                    } catch (e: Exception) {
                                        reportAuthException(context, "AuthScreen.onAuthSuccess", e) { msg ->
                                            isLoading = false
                                            errorMessage = msg
                                        }
                                    }
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    CrashDiagnosticsStore.recordAuthEvent(
                                        context = context,
                                        tag = "AuthScreen.onGoogleSignInClick",
                                        exceptionName = "AuthCancelled",
                                        message = "Google Sign-In was cancelled before completion."
                                    )
                                    isLoading = false
                                }
                            )
                        } catch (e: GetCredentialException) {
                            reportAuthException(context, "AuthScreen.onGoogleSignInClick", e) { msg ->
                                isLoading = false
                                errorMessage = msg
                            }
                        } catch (e: ApiException) {
                            reportAuthException(context, "AuthScreen.onGoogleSignInClick", e) { msg ->
                                isLoading = false
                                errorMessage = msg
                            }
                        } catch (e: FirebaseAuthException) {
                            reportAuthException(context, "AuthScreen.onGoogleSignInClick", e) { msg ->
                                isLoading = false
                                errorMessage = msg
                            }
                        } catch (e: Exception) {
                            reportAuthException(context, "AuthScreen.onGoogleSignInClick", e) { msg ->
                                isLoading = false
                                errorMessage = msg
                            }
                        }
                    },
                    enabled = hasAcceptedPolicies && !isLoading && !isCheckingAutoSignIn,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("google_sign_in_button")
                ) {
                    if (isLoading || isCheckingAutoSignIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (isCheckingAutoSignIn) "Checking session…" else "Signing in…",
                            style = MaterialTheme.typography.labelLarge
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.auth_sign_in_google),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                if (SHOW_TESTER_LOGIN_ON_AUTH_SCREEN) {
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            text = "OR TESTER ACCOUNT",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Admin-controlled Tester Account Card
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tester_account_login_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (!appConfig.trialLoginsEnabled) Icons.Rounded.Lock else Icons.Rounded.Science,
                                    contentDescription = "Tester Account Login",
                                    tint = if (!appConfig.trialLoginsEnabled || isLocallyDeviceBanned) LiveCoral else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Tester Account",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            when {
                                isLocallyDeviceBanned -> {
                                    Text(
                                        text = "Tester account logins are disabled because this device is banned from VOX.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LiveCoral,
                                        modifier = Modifier.testTag("tester_device_banned_notice")
                                    )
                                }
                                !appConfig.trialLoginsEnabled -> {
                                    Text(
                                        text = "Tester account logins are currently turned off by the Administrator. Please sign in with your Google email above.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LiveCoral,
                                        modifier = Modifier.testTag("tester_disabled_notice")
                                    )
                                }
                                else -> {
                                    Text(
                                        text = "Enter a username to test VOX features and switch freely between Free, VOX Pro, and VIP Pro. Everything you do is deleted automatically when you log off.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedTextField(
                                        value = testerUsernameInput,
                                        onValueChange = {
                                            testerUsernameInput = it.take(20)
                                            testerError = null
                                        },
                                        label = { Text("Tester Username") },
                                        placeholder = { Text("e.g., AlexTest") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.PersonOutline,
                                                contentDescription = null
                                            )
                                        },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onFocusChanged { focusState ->
                                                isTesterUsernameFocused = focusState.isFocused
                                            }
                                            .testTag("tester_username_input")
                                    )
                                    Text(
                                        text = "Start Testing As (switchable anytime inside):",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        TesterTier.entries.forEach { tier ->
                                            val isSelected = selectedStartTier == tier
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { selectedStartTier = tier },
                                                label = {
                                                    Text(
                                                        text = tier.shortLabel,
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = if (tier == TesterTier.VIP_PRO) {
                                                        ModAmber.copy(alpha = 0.22f)
                                                    } else {
                                                        MaterialTheme.colorScheme.primaryContainer
                                                    },
                                                    selectedLabelColor = if (tier == TesterTier.VIP_PRO) {
                                                        ModAmber
                                                    } else {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    }
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("tester_login_tier_${tier.id.lowercase()}")
                                            )
                                        }
                                    }
                                    if (testerError != null) {
                                        Text(
                                            text = testerError!!,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            testerError = null
                                            TesterSessionManager.startTesterSession(
                                                context = context,
                                                rawUsername = testerUsernameInput,
                                                initialTier = selectedStartTier
                                            ).onSuccess { session ->
                                                testerUsernameInput = ""
                                                onTesterLoginStarted(session)
                                            }.onFailure { err ->
                                                testerError = err.message ?: "Could not start tester account"
                                            }
                                        },
                                        enabled = hasAcceptedPolicies && !isLoading && !isCheckingAutoSignIn,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("start_tester_button")
                                    ) {
                                        Text(
                                            text = "Log In as Tester",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Protected by zero-trust room rules & verified Google accounts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )

                Spacer(modifier = Modifier.height(10.dp))

                AuthDiagnosticsCard(
                    diagnostic = latestAuthDiagnostic,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    activeLegalPolicySheet?.let { policyType ->
        LegalPolicyModalSheet(
            policyType = policyType,
            onSwitchPolicy = { activeLegalPolicySheet = it },
            onDismiss = { activeLegalPolicySheet = null }
        )
    }
}

@Composable
private fun AuthDiagnosticsCard(
    diagnostic: RecordedAuthDiagnostic?,
    modifier: Modifier = Modifier
) {
    val isSuccessOutcome = diagnostic?.exceptionName in setOf(
        "SignInSuccess",
        "AutoSignInSuccess",
        "AlreadySignedIn",
        "AuthSuccessNavigation",
        "SignInButtonTapped",
        "CredentialRequestStarted",
        "FirebaseAuthRequested",
        "AutoSignInRequested",
        "AdminReloginStarted",
        "FallbackToSignInWithGoogle",
        "ClearingStaleCredentialState"
    )
    val isErrorOutcome = diagnostic != null && !isSuccessOutcome
    val containerColor = if (isErrorOutcome) {
        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    }
    val contentColor = if (isErrorOutcome) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val borderColor = if (isErrorOutcome) {
        MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.testTag("auth_diagnostics_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "Auth Diagnostics",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = contentColor
            )
            if (diagnostic == null) {
                Text(
                    text = "No auth/sign-in outcome recorded yet.",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = contentColor.copy(alpha = 0.85f)
                )
            } else {
                Text(
                    text = "Tag: ${diagnostic.tag}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = contentColor
                )
                Text(
                    text = "Exception: ${diagnostic.exceptionName}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = contentColor
                )
                if (diagnostic.errorCode.isNotBlank()) {
                    Text(
                        text = "Code: ${diagnostic.errorCode}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = contentColor
                    )
                }
                if (diagnostic.serverClientId.isNotBlank()) {
                    Text(
                        text = "serverClientId: ${diagnostic.serverClientId}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = contentColor
                    )
                }
                if (diagnostic.signingSha1.isNotBlank()) {
                    Text(
                        text = "SHA-1: ${diagnostic.signingSha1}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = contentColor
                    )
                }
                Text(
                    text = "Message: ${diagnostic.message.ifBlank { "(no message)" }}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = contentColor
                )
                Text(
                    text = "Time: ${diagnostic.formattedTimestamp()}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = contentColor.copy(alpha = 0.85f)
                )
            }
        }
    }
}
