package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.Reel
import kotlinx.coroutines.delay
import java.io.File

/**
 * Full-screen CameraX Reel video recorder capped strictly at 30 seconds.
 */
@SuppressLint("MissingPermission")
@Composable
fun ReelCameraRecorderDialog(
    onDismiss: () -> Unit,
    onVideoRecorded: (File) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val maxDurationMs = Reel.MAX_DURATION_SECONDS * 1000L

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasCameraPermission = grants[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        hasAudioPermission = grants[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission || !hasAudioPermission) {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            )
        }
    }

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var torchEnabled by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var statusError by remember { mutableStateOf<String?>(null) }

    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

    // Enforce strict 30-second countdown timer while recording
    LaunchedEffect(isRecording) {
        if (!isRecording) {
            elapsedMs = 0L
            return@LaunchedEffect
        }
        val startMs = System.currentTimeMillis()
        while (isRecording) {
            val nowElapsed = (System.currentTimeMillis() - startMs).coerceAtMost(maxDurationMs)
            elapsedMs = nowElapsed
            if (nowElapsed >= maxDurationMs) {
                activeRecording?.stop()
                isRecording = false
                break
            }
            delay(80L)
        }
    }

    // Re-bind camera whenever permissions, lensFacing, or preview surface changes
    LaunchedEffect(hasCameraPermission, lensFacing, previewViewRef) {
        val pv = previewViewRef ?: return@LaunchedEffect
        if (!hasCameraPermission) return@LaunchedEffect
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            runCatching {
                val provider = future.get()
                cameraProvider = provider
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = pv.surfaceProvider
                }
                val recorder = Recorder.Builder()
                    .setQualitySelector(QualitySelector.from(Quality.SD))
                    .build()
                val capture = VideoCapture.withOutput(recorder)
                val selector = CameraSelector.Builder()
                    .requireLensFacing(lensFacing)
                    .build()
                provider.unbindAll()
                val cam = provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                boundCamera = cam
                videoCapture = capture
                torchEnabled = false
                statusError = null
            }.onFailure { err ->
                statusError = err.message ?: "Unable to open camera."
            }
        }, ContextCompat.getMainExecutor(context))
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { activeRecording?.stop() }
            runCatching { boundCamera?.cameraControl?.enableTorch(false) }
            runCatching { cameraProvider?.unbindAll() }
        }
    }

    fun startOrStopRecording() {
        if (isRecording) {
            activeRecording?.stop()
            isRecording = false
            return
        }
        val capture = videoCapture ?: run {
            statusError = "Camera is still initializing..."
            return
        }
        val outDir = File(context.cacheDir, "reels_recorded").apply { mkdirs() }
        val outFile = File(outDir, "reel_${System.currentTimeMillis()}.mp4")
        val outputOptions = FileOutputOptions.Builder(outFile).build()
        statusError = null

        val pending = capture.output.prepareRecording(context, outputOptions).let { prep ->
            if (hasAudioPermission) prep.withAudioEnabled() else prep
        }
        activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
            when (event) {
                is VideoRecordEvent.Start -> {
                    isRecording = true
                }
                is VideoRecordEvent.Finalize -> {
                    isRecording = false
                    activeRecording = null
                    if (event.hasError() && event.error != VideoRecordEvent.Finalize.ERROR_DURATION_LIMIT_REACHED) {
                        outFile.delete()
                        statusError = "Recording failed. Please try again."
                    } else if (outFile.exists() && outFile.length() > 1024L) {
                        onVideoRecorded(outFile)
                    } else {
                        outFile.delete()
                        statusError = "Recording was too short. Hold or tap to record at least 1 second."
                    }
                }
            }
        }
    }

    Dialog(
        onDismissRequest = {
            if (!isRecording) onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true,
            dismissOnBackPress = !isRecording,
            dismissOnClickOutside = false
        )
    ) {
        BackHandler(enabled = !isRecording) {
            onDismiss()
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0A0E))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val isCompactHeight = maxHeight < 680.dp
            val bottomLift = if (isCompactHeight) 44.dp else 68.dp

            if (!hasCameraPermission) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .widthIn(max = 420.dp)
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = "Camera permission needed",
                        tint = Color.White,
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        text = "Camera & Microphone Access",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Allow camera and microphone permissions to record up to 30-second Reels.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.16f)),
                            modifier = Modifier.testTag("reel_camera_cancel_btn")
                        ) {
                            Text("Close", color = Color.White)
                        }
                        Button(
                            onClick = {
                                permissionLauncher.launch(
                                    arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                                )
                            },
                            modifier = Modifier.testTag("reel_camera_grant_btn")
                        ) {
                            Text("Allow Camera")
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                        .align(Alignment.Center)
                ) {
                    // Camera viewfinder takes all available space above the raised record dock
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.Black)
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                PreviewView(ctx).apply {
                                    scaleType = PreviewView.ScaleType.FILL_CENTER
                                    previewViewRef = this
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        // Top bar: 30s progress + timer + close / flash / flip
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LinearProgressIndicator(
                                progress = { (elapsedMs.toFloat() / maxDurationMs.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = Color(0xFFFF3B5C),
                                trackColor = Color.White.copy(alpha = 0.28f)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        if (isRecording) {
                                            activeRecording?.stop()
                                            isRecording = false
                                        }
                                        onDismiss()
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                                        .testTag("reel_recorder_close_btn")
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Close recorder", tint = Color.White)
                                }

                                Surface(
                                    color = if (isRecording) Color(0xFFFF3B5C) else Color.Black.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    val sec = (elapsedMs / 1000L).toInt()
                                    Text(
                                        text = if (isRecording) {
                                            "REC  00:%02d / 00:30".format(sec)
                                        } else {
                                            "MAX 30s REEL"
                                        },
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (lensFacing == CameraSelector.LENS_FACING_BACK && boundCamera?.cameraInfo?.hasFlashUnit() == true) {
                                        IconButton(
                                            onClick = {
                                                val next = !torchEnabled
                                                torchEnabled = next
                                                boundCamera?.cameraControl?.enableTorch(next)
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                                                .testTag("reel_recorder_flash_btn")
                                        ) {
                                            Icon(
                                                imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                                contentDescription = "Toggle flash",
                                                tint = if (torchEnabled) Color(0xFFFACC15) else Color.White
                                            )
                                        }
                                    }
                                    if (!isRecording) {
                                        IconButton(
                                            onClick = {
                                                lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                                    CameraSelector.LENS_FACING_FRONT
                                                } else {
                                                    CameraSelector.LENS_FACING_BACK
                                                }
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                                                .testTag("reel_recorder_flip_btn")
                                        ) {
                                            Icon(Icons.Rounded.Cameraswitch, contentDescription = "Switch camera", tint = Color.White)
                                        }
                                    }
                                }
                            }

                            statusError?.let { err ->
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.92f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = err,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Raised bottom shutter dock well clear of system navigation bar
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xFF141824),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomLift)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val innerColor by animateColorAsState(
                                targetValue = if (isRecording) Color(0xFFFF3B5C) else Color(0xFFEF4444),
                                label = "reel_shutter_color"
                            )
                            Box(
                                modifier = Modifier
                                    .size(82.dp)
                                    .clip(CircleShape)
                                    .border(4.dp, Color.White, CircleShape)
                                    .background(Color.Black.copy(alpha = 0.3f))
                                    .clickable { startOrStopRecording() }
                                    .testTag("reel_recorder_shutter_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(if (isRecording) 34.dp else 64.dp)
                                        .clip(if (isRecording) RoundedCornerShape(8.dp) else CircleShape)
                                        .background(innerColor)
                                )
                            }

                            Text(
                                text = if (isRecording) "Tap to finish recording" else "Tap to start recording (up to 30s)",
                                color = Color.White.copy(alpha = 0.9f),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}
