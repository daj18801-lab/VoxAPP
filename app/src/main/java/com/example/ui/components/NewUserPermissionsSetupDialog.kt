package com.example.ui.components

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.media.LivePttSessionManager
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoxTheme

/**
 * First-login Quick Setup menu that lets new users enable Floating Window (Display over other apps),
 * Microphone, and Video / Camera permissions in one convenient place so they are ready to use VOX.
 */
@Composable
fun NewUserPermissionsSetupDialog(
    onOpenOverlaySettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val floatingPttEnabled by LivePttSessionManager.isFloatingPttEnabled.collectAsStateWithLifecycle()

    var canDrawOverlays by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
                runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)
        )
    }
    var micGranted by remember {
        mutableStateOf(
            runCatching {
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
            }.getOrDefault(false)
        )
    }
    var camGranted by remember {
        mutableStateOf(
            runCatching {
                ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
            }.getOrDefault(false)
        )
    }
    var micDeniedPermanently by remember { mutableStateOf(false) }
    var camDeniedPermanently by remember { mutableStateOf(false) }

    fun refreshPermissionStates() {
        canDrawOverlays =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
                runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)
        micGranted = runCatching {
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        camGranted = runCatching {
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        if (micGranted) micDeniedPermanently = false
        if (camGranted) camDeniedPermanently = false
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshPermissionStates()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        micGranted = granted
        if (!granted) {
            val activity = context as? Activity
            micDeniedPermanently = activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.RECORD_AUDIO
                )
        } else {
            micDeniedPermanently = false
        }
    }

    val camLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        camGranted = granted
        if (!granted) {
            val activity = context as? Activity
            camDeniedPermanently = activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.CAMERA
                )
        } else {
            camDeniedPermanently = false
        }
    }

    val multiPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val activity = context as? Activity
        if (results.containsKey(Manifest.permission.RECORD_AUDIO)) {
            val granted = results[Manifest.permission.RECORD_AUDIO] == true
            micGranted = granted
            micDeniedPermanently = !granted && activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.RECORD_AUDIO
                )
        }
        if (results.containsKey(Manifest.permission.CAMERA)) {
            val granted = results[Manifest.permission.CAMERA] == true
            camGranted = granted
            camDeniedPermanently = !granted && activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.CAMERA
                )
        }
        refreshPermissionStates()
    }

    val isFloatingReady = canDrawOverlays && floatingPttEnabled
    val readyCount = listOf(isFloatingReady, micGranted, camGranted).count { it }
    val allReady = readyCount == 3
    val animatedProgress by animateFloatAsState(
        targetValue = readyCount / 3f,
        label = "setup_progress"
    )
    val primaryAccent = MaterialTheme.colorScheme.primary
    val progressTint by animateColorAsState(
        targetValue = if (allReady) SafetyEmerald else primaryAccent,
        label = "setup_progress_color"
    )

    var isDismissing by remember { mutableStateOf(false) }

    fun safeDismiss() {
        if (isDismissing) return
        isDismissing = true
        onDismiss()
    }

    fun enableFloatingWindow() {
        if (isDismissing) return
        runCatching { LivePttSessionManager.setFloatingPttEnabled(context, true) }
        if (!canDrawOverlays) {
            onOpenOverlaySettings()
        } else {
            refreshPermissionStates()
        }
    }

    fun enableMic() {
        if (isDismissing) return
        if (micDeniedPermanently) {
            openAppDetailsSettings(context)
        } else {
            runCatching { micLauncher.launch(Manifest.permission.RECORD_AUDIO) }
        }
    }

    fun enableVideo() {
        if (isDismissing) return
        if (camDeniedPermanently) {
            openAppDetailsSettings(context)
        } else {
            runCatching { camLauncher.launch(Manifest.permission.CAMERA) }
        }
    }

    Dialog(
        onDismissRequest = ::safeDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val vox = VoxTheme.colors
        val popup = VoxTheme.popupStyle
        Surface(
            shape = popup.dialogShape,
            color = popup.surfaceColor(vox),
            tonalElevation = 8.dp,
            shadowElevation = popup.shadowElevation,
            border = popup.borderStroke(vox),
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .widthIn(max = 440.dp)
                .testTag("new_user_permissions_setup_dialog")
        ) {
            VoxLayoutAccentFrame(accentColor = progressTint) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Header Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    primaryAccent.copy(alpha = 0.16f),
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f),
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.18f)
                                )
                            )
                        )
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 40.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = progressTint.copy(alpha = 0.18f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (allReady) Icons.Rounded.CheckCircle else Icons.Rounded.AutoAwesome,
                                        contentDescription = "Quick app setup",
                                        tint = progressTint,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = progressTint.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = if (allReady) "ALL SET · 3 / 3 READY" else "QUICK SETUP · $readyCount / 3 READY",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.5.sp
                                    ),
                                    color = progressTint,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = "Get Ready for VOX",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Enable these permissions now so Floating Window, Push-to-Talk mic, and live video work smoothly right away.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            color = progressTint,
                            trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !isDismissing, onClick = ::safeDismiss)
                            .testTag("new_user_setup_close_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close quick setup",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Feature Permission Rows
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SetupPermissionRow(
                        icon = Icons.Rounded.Layers,
                        accent = primaryAccent,
                        title = "Floating Window",
                        subtitle = if (canDrawOverlays) {
                            "Keep Push-to-Talk & video floating over other apps."
                        } else {
                            "Opens 'Display over other apps' so Floating PTT & video stay on top."
                        },
                        enabled = isFloatingReady,
                        actionLabel = if (!canDrawOverlays) "Enable" else "Turn On",
                        testTag = "new_user_setup_floating_button",
                        onEnable = ::enableFloatingWindow
                    )

                    SetupPermissionRow(
                        icon = Icons.Rounded.Mic,
                        accent = SafetyEmerald,
                        title = "Microphone",
                        subtitle = if (micDeniedPermanently && !micGranted) {
                            "Permission blocked — open App Settings to allow Microphone."
                        } else {
                            "Talk live with Push-to-Talk, voice calls, and audio rooms."
                        },
                        enabled = micGranted,
                        actionLabel = if (micDeniedPermanently) "Settings" else "Enable",
                        usesSettingsIcon = micDeniedPermanently,
                        testTag = "new_user_setup_mic_button",
                        onEnable = ::enableMic
                    )

                    SetupPermissionRow(
                        icon = Icons.Rounded.Videocam,
                        accent = LiveCoral,
                        title = "Video & Camera",
                        subtitle = if (camDeniedPermanently && !camGranted) {
                            "Permission blocked — open App Settings to allow Camera."
                        } else {
                            "Go live on camera in DMs, video calls, and public rooms."
                        },
                        enabled = camGranted,
                        actionLabel = if (camDeniedPermanently) "Settings" else "Enable",
                        usesSettingsIcon = camDeniedPermanently,
                        testTag = "new_user_setup_video_button",
                        onEnable = ::enableVideo
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Smart Primary CTA
                    val missingRuntimePerms = remember(micGranted, camGranted) {
                        buildList {
                            if (!micGranted) add(Manifest.permission.RECORD_AUDIO)
                            if (!camGranted) add(Manifest.permission.CAMERA)
                        }
                    }
                    val primaryLabel = when {
                        allReady -> "All Set — Start Using VOX"
                        missingRuntimePerms.size == 2 && !micDeniedPermanently && !camDeniedPermanently ->
                            "Enable Mic & Video"
                        !micGranted -> if (micDeniedPermanently) "Open Settings for Mic" else "Enable Microphone"
                        !camGranted -> if (camDeniedPermanently) "Open Settings for Video" else "Enable Video"
                        else -> "Enable Floating Window"
                    }

                    Button(
                        enabled = !isDismissing,
                        onClick = {
                            when {
                                allReady -> safeDismiss()
                                missingRuntimePerms.size == 2 && !micDeniedPermanently && !camDeniedPermanently -> {
                                    runCatching { multiPermissionLauncher.launch(missingRuntimePerms.toTypedArray()) }
                                }
                                !micGranted -> enableMic()
                                !camGranted -> enableVideo()
                                else -> enableFloatingWindow()
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (allReady) SafetyEmerald else MaterialTheme.colorScheme.primary,
                            contentColor = if (allReady) Color.White else MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("new_user_setup_primary_button")
                    ) {
                        Text(
                            text = primaryLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    TextButton(
                        enabled = !isDismissing,
                        onClick = ::safeDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("new_user_setup_skip_button")
                    ) {
                        Text(
                            text = if (allReady) "Close" else "Skip for Now",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun SetupPermissionRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    enabled: Boolean,
    actionLabel: String,
    usesSettingsIcon: Boolean = false,
    testTag: String,
    onEnable: () -> Unit
) {
    val containerColor = if (enabled) {
        SafetyEmerald.copy(alpha = 0.08f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }
    val borderColor = if (enabled) {
        SafetyEmerald.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = (if (enabled) SafetyEmerald else accent).copy(alpha = 0.16f),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = if (enabled) SafetyEmerald else accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (enabled) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SafetyEmerald.copy(alpha = 0.16f),
                    modifier = Modifier.testTag("${testTag}_enabled_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "$title enabled",
                            tint = SafetyEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Enabled",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SafetyEmerald
                        )
                    }
                }
            } else {
                Button(
                    onClick = onEnable,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(testTag)
                ) {
                    if (usesSettingsIcon) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

private fun openAppDetailsSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null)
    ).apply {
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}
