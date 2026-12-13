package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.ColorMatrix as AndroidColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.graphics.Typeface
import android.media.MediaPlayer
import android.net.Uri
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.media.DmQuickVideoHelper
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.SnapBlue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import kotlin.math.min
import kotlin.math.roundToInt

private enum class SnapEditorTool {
    NONE,
    FILTERS,
    TEXT,
    PAINT
}

private enum class SnapPhotoFilter(val label: String, val matrixValues: FloatArray?) {
    ORIGINAL("Original", null),
    VIVID(
        "Vivid",
        floatArrayOf(
            1.28f, -0.08f, -0.08f, 0f, 6f,
            -0.08f, 1.28f, -0.08f, 0f, 6f,
            -0.08f, -0.08f, 1.28f, 0f, 6f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    WARM(
        "Warm",
        floatArrayOf(
            1.14f, 0f, 0f, 0f, 14f,
            0f, 1.04f, 0f, 0f, 6f,
            0f, 0f, 0.88f, 0f, -6f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    COOL(
        "Cool",
        floatArrayOf(
            0.90f, 0f, 0f, 0f, -6f,
            0f, 1.02f, 0f, 0f, 4f,
            0f, 0f, 1.18f, 0f, 14f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    BW(
        "B&W",
        floatArrayOf(
            0.299f, 0.587f, 0.114f, 0f, 0f,
            0.299f, 0.587f, 0.114f, 0f, 0f,
            0.299f, 0.587f, 0.114f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    VINTAGE(
        "Vintage",
        floatArrayOf(
            0.393f, 0.769f, 0.189f, 0f, 8f,
            0.349f, 0.686f, 0.168f, 0f, 4f,
            0.272f, 0.534f, 0.131f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    NOIR(
        "Noir",
        floatArrayOf(
            0.42f, 0.82f, 0.16f, 0f, -34f,
            0.42f, 0.82f, 0.16f, 0f, -34f,
            0.42f, 0.82f, 0.16f, 0f, -34f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    FADE(
        "Fade",
        floatArrayOf(
            0.92f, 0f, 0f, 0f, 22f,
            0f, 0.92f, 0f, 0f, 20f,
            0f, 0f, 0.96f, 0f, 26f,
            0f, 0f, 0f, 1f, 0f
        )
    )
}

private data class SnapPaintStroke(
    val points: List<Offset>, // normalized 0f..1f within displayed photo bounds
    val color: Color,
    val normalizedWidth: Float // fraction of photo shortest side
)

private data class SnapTextSticker(
    val id: Long,
    val text: String,
    val color: Color,
    val hasBackground: Boolean,
    val fontScale: Float, // 0.7f..1.6f
    val normX: Float, // 0f..1f within displayed photo bounds
    val normY: Float // 0f..1f within displayed photo bounds
)

private val SNAP_PALETTE_COLORS = listOf(
    Color.White,
    Color(0xFF111114),
    Color(0xFFFF3B5C),
    Color(0xFFFFC107),
    Color(0xFF22C55E),
    Color(0xFF38BDF8),
    Color(0xFFA855F7),
    Color(0xFFFF7A1A)
)

/**
 * In-app DM Quick Snap Camera:
 * - Tap shutter -> capture photo with Filters, Text, Paint & "Send Now" button.
 * - Long-press & hold shutter -> record video up to 15s until finger lifts -> preview & "Send Now" button.
 */
@Composable
fun DmQuickSnapCameraDialog(
    peerName: String,
    onSendViewOnceSnap: (base64Jpeg: String) -> Unit,
    onSendQuickVideo: (chunk1Base64: String, chunk2Base64: String, durationSec: Long) -> Unit = { _, _, _ -> },
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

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
    var permissionRequestedOnce by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        permissionRequestedOnce = true
        hasCameraPermission = grants[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        hasAudioPermission = grants[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    }

    LaunchedEffect(Unit) {
        val needed = buildList {
            if (!hasCameraPermission) add(Manifest.permission.CAMERA)
            if (!hasAudioPermission) add(Manifest.permission.RECORD_AUDIO)
        }
        if (needed.isNotEmpty()) {
            permissionRequestedOnce = true
            permissionLauncher.launch(needed.toTypedArray())
        }
    }

    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var capturedVideoFile by remember { mutableStateOf<File?>(null) }
    var capturedVideoDurationSec by remember { mutableLongStateOf(1L) }
    var isCapturing by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_OFF) }

    // Editor state
    var activeTool by remember { mutableStateOf(SnapEditorTool.NONE) }
    var selectedFilter by remember { mutableStateOf(SnapPhotoFilter.ORIGINAL) }
    val strokes = remember { mutableStateListOf<SnapPaintStroke>() }
    var activeStrokePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var brushColor by remember { mutableStateOf(Color(0xFFFF3B5C)) }
    var brushSizeFraction by remember { mutableFloatStateOf(0.014f) }

    val textStickers = remember { mutableStateListOf<SnapTextSticker>() }
    var editingStickerId by remember { mutableStateOf<Long?>(null) }
    var showTextComposerDialog by remember { mutableStateOf(false) }
    var draftTextValue by remember { mutableStateOf("") }
    var draftTextColor by remember { mutableStateOf(Color.White) }
    var draftTextBackground by remember { mutableStateOf(true) }
    var draftTextScale by remember { mutableFloatStateOf(1.0f) }

    fun resetEdits() {
        activeTool = SnapEditorTool.NONE
        selectedFilter = SnapPhotoFilter.ORIGINAL
        strokes.clear()
        activeStrokePoints = emptyList()
        textStickers.clear()
        editingStickerId = null
        showTextComposerDialog = false
    }

    Dialog(
        onDismissRequest = {
            if (!isExporting) {
                onDismiss()
            }
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        BackHandler(enabled = !isExporting) {
            when {
                capturedBitmap != null -> {
                    capturedBitmap = null
                    resetEdits()
                }
                capturedVideoFile != null -> {
                    runCatching { capturedVideoFile?.delete() }
                    capturedVideoFile = null
                    errorMessage = null
                }
                else -> onDismiss()
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0A0E))
        ) {
            when {
                !hasCameraPermission -> {
                    CameraPermissionFallbackPane(
                        permissionRequestedOnce = permissionRequestedOnce,
                        onRequestPermission = {
                            permissionLauncher.launch(
                                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                            )
                        },
                        onClose = onDismiss
                    )
                }

                capturedVideoFile != null -> {
                    val vFile = capturedVideoFile!!
                    QuickSnapVideoPreviewPane(
                        videoFile = vFile,
                        durationSec = capturedVideoDurationSec,
                        peerName = peerName,
                        isExporting = isExporting,
                        errorMessage = errorMessage,
                        onRetake = {
                            if (!isExporting) {
                                runCatching { vFile.delete() }
                                capturedVideoFile = null
                                errorMessage = null
                            }
                        },
                        onSendNow = {
                            if (isExporting) return@QuickSnapVideoPreviewPane
                            isExporting = true
                            errorMessage = null
                            val dur = capturedVideoDurationSec.coerceIn(1L, 15L)
                            scope.launch {
                                val res = DmQuickVideoHelper.encodeVideoFileToChunks(vFile)
                                isExporting = false
                                res.onSuccess { (chunk1, chunk2) ->
                                    runCatching { vFile.delete() }
                                    onSendQuickVideo(chunk1, chunk2, dur)
                                }.onFailure { err ->
                                    errorMessage = err.message ?: "Could not prepare video. Please try again."
                                }
                            }
                        },
                        onClose = {
                            if (!isExporting) {
                                runCatching { vFile.delete() }
                                onDismiss()
                            }
                        }
                    )
                }

                capturedBitmap == null -> {
                    QuickSnapCameraCapturePane(
                        peerName = peerName,
                        lensFacing = lensFacing,
                        flashMode = flashMode,
                        hasAudioPermission = hasAudioPermission,
                        isCapturing = isCapturing,
                        errorMessage = errorMessage,
                        onToggleLens = {
                            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                CameraSelector.LENS_FACING_FRONT
                            } else {
                                CameraSelector.LENS_FACING_BACK
                            }
                        },
                        onCycleFlash = {
                            flashMode = when (flashMode) {
                                ImageCapture.FLASH_MODE_OFF -> ImageCapture.FLASH_MODE_ON
                                ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_AUTO
                                else -> ImageCapture.FLASH_MODE_OFF
                            }
                        },
                        onCaptureStarted = {
                            isCapturing = true
                            errorMessage = null
                        },
                        onPhotoCaptured = { bmp ->
                            isCapturing = false
                            capturedBitmap = bmp
                            resetEdits()
                        },
                        onVideoCaptured = { file, durationSec ->
                            isCapturing = false
                            capturedVideoFile = file
                            capturedVideoDurationSec = durationSec.coerceIn(1L, 15L)
                            errorMessage = null
                        },
                        onCaptureError = { msg ->
                            isCapturing = false
                            errorMessage = msg
                        },
                        onClose = onDismiss
                    )
                }

                else -> {
                    val bmp = capturedBitmap!!
                    QuickSnapPhotoEditorPane(
                        bitmap = bmp,
                        peerName = peerName,
                        activeTool = activeTool,
                        selectedFilter = selectedFilter,
                        strokes = strokes,
                        activeStrokePoints = activeStrokePoints,
                        brushColor = brushColor,
                        brushSizeFraction = brushSizeFraction,
                        textStickers = textStickers,
                        isExporting = isExporting,
                        errorMessage = errorMessage,
                        onSelectTool = { tool ->
                            if (tool == SnapEditorTool.TEXT) {
                                activeTool = SnapEditorTool.TEXT
                                editingStickerId = null
                                draftTextValue = ""
                                draftTextColor = Color.White
                                draftTextBackground = true
                                draftTextScale = 1.0f
                                showTextComposerDialog = true
                            } else {
                                activeTool = if (activeTool == tool) SnapEditorTool.NONE else tool
                            }
                        },
                        onSelectFilter = { selectedFilter = it },
                        onBrushColorChange = { brushColor = it },
                        onBrushSizeChange = { brushSizeFraction = it },
                        onUndoStroke = {
                            if (strokes.isNotEmpty()) {
                                strokes.removeAt(strokes.lastIndex)
                            }
                        },
                        onClearStrokes = { strokes.clear() },
                        onActiveStrokeUpdate = { activeStrokePoints = it },
                        onCommitStroke = { pts ->
                            if (pts.size >= 2) {
                                strokes.add(
                                    SnapPaintStroke(
                                        points = pts,
                                        color = brushColor,
                                        normalizedWidth = brushSizeFraction
                                    )
                                )
                            }
                            activeStrokePoints = emptyList()
                        },
                        onTapTextSticker = { sticker ->
                            editingStickerId = sticker.id
                            draftTextValue = sticker.text
                            draftTextColor = sticker.color
                            draftTextBackground = sticker.hasBackground
                            draftTextScale = sticker.fontScale
                            showTextComposerDialog = true
                        },
                        onMoveTextSticker = { id, newX, newY ->
                            val idx = textStickers.indexOfFirst { it.id == id }
                            if (idx >= 0) {
                                val current = textStickers[idx]
                                textStickers[idx] = current.copy(
                                    normX = newX.coerceIn(0.06f, 0.94f),
                                    normY = newY.coerceIn(0.08f, 0.92f)
                                )
                            }
                        },
                        onDeleteTextSticker = { id ->
                            textStickers.removeAll { it.id == id }
                        },
                        onRetake = {
                            if (!isExporting) {
                                capturedBitmap = null
                                resetEdits()
                                errorMessage = null
                            }
                        },
                        onQuickSend = {
                            if (isExporting) return@QuickSnapPhotoEditorPane
                            isExporting = true
                            errorMessage = null
                            val filterCopy = selectedFilter
                            val strokesCopy = strokes.toList()
                            val stickersCopy = textStickers.toList()
                            scope.launch {
                                val encoded = withContext(Dispatchers.Default) {
                                    val composited = renderEditedSnapBitmap(
                                        source = bmp,
                                        filter = filterCopy,
                                        strokes = strokesCopy,
                                        stickers = stickersCopy
                                    )
                                    val b64 = encodeBitmapToBase64Jpeg(
                                        bitmap = composited,
                                        maxBase64Chars = 440_000
                                    )
                                    if (composited !== bmp) {
                                        composited.recycle()
                                    }
                                    b64
                                }
                                isExporting = false
                                if (!encoded.isNullOrBlank()) {
                                    onSendViewOnceSnap(encoded)
                                } else {
                                    errorMessage = "Could not prepare photo. Please try again."
                                }
                            }
                        },
                        onClose = {
                            if (!isExporting) onDismiss()
                        }
                    )
                }
            }
        }

        if (showTextComposerDialog) {
            AlertDialog(
                onDismissRequest = { showTextComposerDialog = false },
                title = {
                    Text(
                        text = if (editingStickerId == null) "Add Text to Snap" else "Edit Text",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = draftTextValue,
                            onValueChange = { draftTextValue = it.take(80) },
                            placeholder = { Text("Type caption…") },
                            singleLine = false,
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dm_quick_snap_text_input")
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SNAP_PALETTE_COLORS.forEach { swatch ->
                                val selected = draftTextColor == swatch
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.6f),
                                            shape = CircleShape
                                        )
                                        .clickable { draftTextColor = swatch }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Pill background", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = draftTextBackground,
                                onCheckedChange = { draftTextBackground = it }
                            )
                        }
                        Column {
                            Text(
                                text = "Text size",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = draftTextScale,
                                onValueChange = { draftTextScale = it },
                                valueRange = 0.75f..1.55f
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val clean = draftTextValue.trim()
                            val existingId = editingStickerId
                            if (clean.isNotEmpty()) {
                                if (existingId != null) {
                                    val idx = textStickers.indexOfFirst { it.id == existingId }
                                    if (idx >= 0) {
                                        textStickers[idx] = textStickers[idx].copy(
                                            text = clean,
                                            color = draftTextColor,
                                            hasBackground = draftTextBackground,
                                            fontScale = draftTextScale
                                        )
                                    }
                                } else {
                                    textStickers.add(
                                        SnapTextSticker(
                                            id = System.nanoTime(),
                                            text = clean,
                                            color = draftTextColor,
                                            hasBackground = draftTextBackground,
                                            fontScale = draftTextScale,
                                            normX = 0.5f,
                                            normY = (0.35f + (textStickers.size * 0.1f)).coerceAtMost(0.8f)
                                        )
                                    )
                                }
                            } else if (existingId != null) {
                                textStickers.removeAll { it.id == existingId }
                            }
                            showTextComposerDialog = false
                            activeTool = SnapEditorTool.NONE
                        },
                        modifier = Modifier.testTag("dm_quick_snap_text_save_button")
                    ) {
                        Text("Done")
                    }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (editingStickerId != null) {
                            TextButton(
                                onClick = {
                                    textStickers.removeAll { it.id == editingStickerId }
                                    showTextComposerDialog = false
                                    activeTool = SnapEditorTool.NONE
                                }
                            ) {
                                Text("Delete", color = LiveCoral)
                            }
                        }
                        TextButton(onClick = { showTextComposerDialog = false }) {
                            Text("Cancel")
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun CameraPermissionFallbackPane(
    permissionRequestedOnce: Boolean,
    onRequestPermission: () -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
    ) {
        IconButton(
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(48.dp)
                .testTag("dm_quick_snap_close_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close snap camera",
                tint = Color.White
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 360.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
            Text(
                text = "Camera Access Needed",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (permissionRequestedOnce) {
                    "Allow camera access to snap view-once photos with filters, text, and paint."
                } else {
                    "Preparing camera…"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.78f),
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onRequestPermission,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("dm_quick_snap_grant_camera_button")
            ) {
                Text("Allow Camera")
            }
            OutlinedButton(
                onClick = onClose,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
            ) {
                Text("Cancel", color = Color.White)
            }
        }
    }
}

@Composable
private fun QuickSnapCameraCapturePane(
    peerName: String,
    lensFacing: Int,
    flashMode: Int,
    hasAudioPermission: Boolean,
    isCapturing: Boolean,
    errorMessage: String?,
    onToggleLens: () -> Unit,
    onCycleFlash: () -> Unit,
    onCaptureStarted: () -> Unit,
    onPhotoCaptured: (Bitmap) -> Unit,
    onVideoCaptured: (File, Long) -> Unit,
    onCaptureError: (String) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
    val haptic = LocalHapticFeedback.current
    val gestureScope = rememberCoroutineScope()

    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var isRecordingVideo by remember { mutableStateOf(false) }
    var isFinalizingVideo by remember { mutableStateOf(false) }
    var recordingStartMs by remember { mutableLongStateOf(0L) }
    var recordingElapsedMs by remember { mutableLongStateOf(0L) }
    var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

    val latestLensFacing by rememberUpdatedState(lensFacing)
    val latestHasAudio by rememberUpdatedState(hasAudioPermission)
    val latestIsCapturing by rememberUpdatedState(isCapturing || isFinalizingVideo)
    val latestOnCaptureStarted by rememberUpdatedState(onCaptureStarted)
    val latestOnPhotoCaptured by rememberUpdatedState(onPhotoCaptured)
    val latestOnVideoCaptured by rememberUpdatedState(onVideoCaptured)
    val latestOnCaptureError by rememberUpdatedState(onCaptureError)

    fun bindCamera(provider: ProcessCameraProvider, previewView: PreviewView) {
        try {
            val preview = Preview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
            }
            val capture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .setFlashMode(flashMode)
                .build()
            val recorder = Recorder.Builder()
                .setQualitySelector(
                    QualitySelector.from(
                        Quality.LOWEST,
                        FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)
                    )
                )
                .setTargetVideoEncodingBitRate(210_000)
                .build()
            val vCapture = VideoCapture.withOutput(recorder)
            val selector = CameraSelector.Builder()
                .requireLensFacing(lensFacing)
                .build()
            provider.unbindAll()
            val boundWithVideo = runCatching {
                provider.bindToLifecycle(lifecycleOwner, selector, preview, capture, vCapture)
                true
            }.getOrDefault(false)
            if (boundWithVideo) {
                imageCapture = capture
                videoCapture = vCapture
            } else {
                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                imageCapture = capture
                videoCapture = null
            }
        } catch (e: Exception) {
            latestOnCaptureError(e.message ?: "Could not start camera preview.")
        }
    }

    fun capturePreviewFallbackBitmap(): Bitmap? {
        val pv = previewViewRef ?: return null
        return runCatching { pv.bitmap }.getOrNull()
    }

    fun takeStillPhoto() {
        val capture = imageCapture
        if (capture == null) {
            val fallback = capturePreviewFallbackBitmap()
            if (fallback != null) {
                latestOnPhotoCaptured(fallback)
            } else {
                latestOnCaptureError("Camera is still starting…")
            }
            return
        }
        latestOnCaptureStarted()
        val mirror = latestLensFacing == CameraSelector.LENS_FACING_FRONT
        capture.takePicture(
            mainExecutor,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val bmp = decodeImageProxyToBitmap(image, mirrorHorizontal = mirror)
                        ?: capturePreviewFallbackBitmap()
                    image.close()
                    if (bmp != null) {
                        latestOnPhotoCaptured(bmp)
                    } else {
                        latestOnCaptureError("Could not capture photo. Try again.")
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    val fallback = capturePreviewFallbackBitmap()
                    if (fallback != null) {
                        latestOnPhotoCaptured(fallback)
                    } else {
                        latestOnCaptureError(exception.message ?: "Camera capture failed.")
                    }
                }
            }
        )
    }

    fun stopActiveVideoRecording(markFinalizing: Boolean = true) {
        val rec = activeRecording
        if (rec != null) {
            activeRecording = null
            if (markFinalizing) {
                isFinalizingVideo = true
            }
            runCatching { rec.stop() }
                .onFailure { isFinalizingVideo = false }
        }
        isRecordingVideo = false
    }

    fun startHoldVideoRecording() {
        val vc = videoCapture
        if (vc == null) {
            latestOnCaptureError("Video recording is unavailable on this camera.")
            return
        }
        if (activeRecording != null || isRecordingVideo || isFinalizingVideo) return
        val outFile = DmQuickVideoHelper.createTempRecordingFile(context)
        val outputOptions = FileOutputOptions.Builder(outFile)
            .setDurationLimitMillis(DmQuickVideoHelper.MAX_VIDEO_DURATION_MS)
            .setFileSizeLimit(DmQuickVideoHelper.MAX_VIDEO_FILE_BYTES)
            .build()
        val pending = vc.output.prepareRecording(context, outputOptions).apply {
            if (latestHasAudio &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            ) {
                withAudioEnabled()
            }
        }
        recordingStartMs = System.currentTimeMillis()
        recordingElapsedMs = 0L
        isRecordingVideo = true
        isFinalizingVideo = false
        val started = pending.start(mainExecutor) { event ->
            when (event) {
                is VideoRecordEvent.Start -> {
                    recordingStartMs = System.currentTimeMillis()
                }
                is VideoRecordEvent.Finalize -> {
                    isRecordingVideo = false
                    isFinalizingVideo = false
                    activeRecording = null
                    val acceptableFinalize = !event.hasError() ||
                        event.error == VideoRecordEvent.Finalize.ERROR_DURATION_LIMIT_REACHED ||
                        event.error == VideoRecordEvent.Finalize.ERROR_FILE_SIZE_LIMIT_REACHED
                    if (acceptableFinalize && outFile.exists() && outFile.length() > 1024L) {
                        val statsSec = (event.recordingStats.recordedDurationNanos / 1_000_000_000L)
                        val fallbackSec = ((System.currentTimeMillis() - recordingStartMs) / 1000L)
                        val durSec = (if (statsSec > 0L) statsSec else fallbackSec).coerceIn(1L, 15L)
                        latestOnVideoCaptured(outFile, durSec)
                    } else {
                        runCatching { outFile.delete() }
                        if (event.error == VideoRecordEvent.Finalize.ERROR_NO_VALID_DATA ||
                            event.error == VideoRecordEvent.Finalize.ERROR_SOURCE_INACTIVE
                        ) {
                            latestOnCaptureError("Hold the button a moment longer to record video.")
                        } else {
                            latestOnCaptureError("Could not save video. Please try again.")
                        }
                    }
                }
            }
        }
        activeRecording = started
    }

    LaunchedEffect(isRecordingVideo) {
        if (!isRecordingVideo) {
            recordingElapsedMs = 0L
            return@LaunchedEffect
        }
        while (isRecordingVideo) {
            val elapsed = (System.currentTimeMillis() - recordingStartMs)
                .coerceIn(0L, DmQuickVideoHelper.MAX_VIDEO_DURATION_MS)
            recordingElapsedMs = elapsed
            if (elapsed >= DmQuickVideoHelper.MAX_VIDEO_DURATION_MS) {
                stopActiveVideoRecording(markFinalizing = true)
                break
            }
            delay(50L)
        }
    }

    LaunchedEffect(lensFacing, previewViewRef) {
        val pv = previewViewRef ?: return@LaunchedEffect
        stopActiveVideoRecording(markFinalizing = false)
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener(
            {
                runCatching {
                    val provider = future.get()
                    cameraProviderRef = provider
                    bindCamera(provider, pv)
                }.onFailure { err ->
                    latestOnCaptureError(err.message ?: "Camera unavailable on this device.")
                }
            },
            mainExecutor
        )
    }

    LaunchedEffect(flashMode, imageCapture) {
        imageCapture?.flashMode = flashMode
    }

    DisposableEffect(Unit) {
        onDispose {
            stopActiveVideoRecording(markFinalizing = false)
            runCatching { cameraProviderRef?.unbindAll() }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                PreviewView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    previewViewRef = this
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Top controls bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.55f),
                modifier = Modifier.size(48.dp)
            ) {
                IconButton(
                    onClick = {
                        stopActiveVideoRecording()
                        onClose()
                    },
                    modifier = Modifier.testTag("dm_quick_snap_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close snap camera",
                        tint = Color.White
                    )
                }
            }

            if (isRecordingVideo) {
                val sec = ((recordingElapsedMs / 1000L).coerceIn(0L, 15L))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = LiveCoral.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                        )
                        Text(
                            text = "REC 0:%02d / 0:15".format(sec),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.58f),
                    border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = LiveCoral,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Camera · ${peerName.take(16)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier.size(48.dp)
                ) {
                    IconButton(
                        onClick = onCycleFlash,
                        enabled = !isRecordingVideo,
                        modifier = Modifier.testTag("dm_quick_snap_flash_button")
                    ) {
                        Icon(
                            imageVector = when (flashMode) {
                                ImageCapture.FLASH_MODE_ON -> Icons.Rounded.FlashOn
                                ImageCapture.FLASH_MODE_AUTO -> Icons.Rounded.FlashAuto
                                else -> Icons.Rounded.FlashOff
                            },
                            contentDescription = "Toggle camera flash",
                            tint = if (flashMode == ImageCapture.FLASH_MODE_OFF) Color.White else Color(0xFFFFD54F)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier.size(48.dp)
                ) {
                    IconButton(
                        onClick = onToggleLens,
                        enabled = !isRecordingVideo,
                        modifier = Modifier.testTag("dm_quick_snap_flip_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Cameraswitch,
                            contentDescription = "Flip front or back camera",
                            tint = Color.White
                        )
                    }
                }
            }
        }

        // Raised bottom shutter dock:
        // - Elevated comfortably above the bottom navigation bar for easy thumb reach
        // - Tap = take photo -> opens Send Now screen
        // - Hold = record video (up to 15s) until released -> opens Send Now video preview
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.55f),
                            Color.Black.copy(alpha = 0.78f)
                        )
                    )
                )
                .navigationBarsPadding()
                .padding(top = 22.dp, bottom = 58.dp, start = 20.dp, end = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LiveCoral.copy(alpha = 0.9f)
                ) {
                    Text(
                        text = errorMessage,
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            val progressFraction = (recordingElapsedMs.toFloat() / DmQuickVideoHelper.MAX_VIDEO_DURATION_MS.toFloat())
                .coerceIn(0f, 1f)

            Box(
                modifier = Modifier
                    .size(if (isRecordingVideo) 98.dp else 86.dp)
                    .pointerInput(lensFacing, hasAudioPermission) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            if (latestIsCapturing) return@awaitEachGesture
                            down.consume()
                            var startedRecording = false
                            var releasedNormally = false
                            val holdJob: Job = gestureScope.launch {
                                delay(240L)
                                startedRecording = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                startHoldVideoRecording()
                            }
                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                        ?: event.changes.firstOrNull()
                                        ?: break
                                    if (!change.pressed) {
                                        change.consume()
                                        releasedNormally = true
                                        break
                                    }
                                }
                            } finally {
                                holdJob.cancel()
                                if (startedRecording) {
                                    stopActiveVideoRecording()
                                } else if (releasedNormally) {
                                    takeStillPhoto()
                                }
                            }
                        }
                    }
                    .testTag("dm_quick_snap_shutter_button"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 5.dp.toPx()
                    drawCircle(
                        color = Color.White.copy(alpha = if (isRecordingVideo) 0.35f else 0.96f),
                        radius = (size.minDimension - strokePx) / 2f,
                        style = Stroke(width = strokePx)
                    )
                    if (isRecordingVideo) {
                        drawArc(
                            color = LiveCoral,
                            startAngle = -90f,
                            sweepAngle = 360f * progressFraction,
                            useCenter = false,
                            style = Stroke(width = strokePx + 1.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(if (isRecordingVideo) 58.dp else 66.dp)
                        .clip(if (isRecordingVideo) RoundedCornerShape(18.dp) else CircleShape)
                        .background(
                            when {
                                isRecordingVideo -> LiveCoral
                                isCapturing || isFinalizingVideo -> Color.White.copy(alpha = 0.55f)
                                else -> Color.White
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCapturing || isFinalizingVideo) {
                        CircularProgressIndicator(
                            color = Color.Black,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            Text(
                text = when {
                    isFinalizingVideo -> "Preparing video to send…"
                    isCapturing -> "Capturing photo…"
                    isRecordingVideo -> "Recording · Release to preview & send (15s max)"
                    else -> "Tap to take photo · Hold to record video"
                },
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White.copy(alpha = 0.92f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun QuickSnapPhotoEditorPane(
    bitmap: Bitmap,
    peerName: String,
    activeTool: SnapEditorTool,
    selectedFilter: SnapPhotoFilter,
    strokes: List<SnapPaintStroke>,
    activeStrokePoints: List<Offset>,
    brushColor: Color,
    brushSizeFraction: Float,
    textStickers: List<SnapTextSticker>,
    isExporting: Boolean,
    errorMessage: String?,
    onSelectTool: (SnapEditorTool) -> Unit,
    onSelectFilter: (SnapPhotoFilter) -> Unit,
    onBrushColorChange: (Color) -> Unit,
    onBrushSizeChange: (Float) -> Unit,
    onUndoStroke: () -> Unit,
    onClearStrokes: () -> Unit,
    onActiveStrokeUpdate: (List<Offset>) -> Unit,
    onCommitStroke: (List<Offset>) -> Unit,
    onTapTextSticker: (SnapTextSticker) -> Unit,
    onMoveTextSticker: (Long, Float, Float) -> Unit,
    onDeleteTextSticker: (Long) -> Unit,
    onRetake: () -> Unit,
    onQuickSend: () -> Unit,
    onClose: () -> Unit
) {
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    val filterColorFilter = remember(selectedFilter) {
        selectedFilter.matrixValues?.let { ColorFilter.colorMatrix(ColorMatrix(it)) }
    }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current

    // Compute exact displayed image rect inside the Fit canvas so paint & text match exported bitmap 1:1
    val imageRect = remember(canvasSize, bitmap.width, bitmap.height) {
        computeFitImageRect(
            containerW = canvasSize.width.toFloat(),
            containerH = canvasSize.height.toFloat(),
            imgW = bitmap.width.toFloat(),
            imgH = bitmap.height.toFloat()
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0E))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top editor toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = onRetake,
                    enabled = !isExporting,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("dm_quick_snap_retake_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Retake photo",
                        tint = Color.White
                    )
                }
                IconButton(
                    onClick = onClose,
                    enabled = !isExporting,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("dm_quick_snap_editor_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cancel snap",
                        tint = Color.White.copy(alpha = 0.8f)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EditorToolPillButton(
                    icon = Icons.Rounded.AutoAwesome,
                    label = "Filter",
                    active = activeTool == SnapEditorTool.FILTERS || selectedFilter != SnapPhotoFilter.ORIGINAL,
                    onClick = { onSelectTool(SnapEditorTool.FILTERS) },
                    testTag = "dm_quick_snap_tool_filter"
                )
                EditorToolPillButton(
                    icon = Icons.Rounded.Title,
                    label = "Text",
                    active = activeTool == SnapEditorTool.TEXT || textStickers.isNotEmpty(),
                    onClick = { onSelectTool(SnapEditorTool.TEXT) },
                    testTag = "dm_quick_snap_tool_text"
                )
                EditorToolPillButton(
                    icon = Icons.Rounded.Brush,
                    label = "Paint",
                    active = activeTool == SnapEditorTool.PAINT,
                    onClick = { onSelectTool(SnapEditorTool.PAINT) },
                    testTag = "dm_quick_snap_tool_paint"
                )
            }
        }

        // Photo preview + paint canvas + draggable text overlays
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.Black)
                .clipToBounds()
                .onSizeChanged { canvasSize = it }
                .pointerInput(activeTool, imageRect) {
                    if (activeTool == SnapEditorTool.PAINT && imageRect.width() > 1f && imageRect.height() > 1f) {
                        var currentPts = mutableListOf<Offset>()
                        detectDragGestures(
                            onDragStart = { startOffset ->
                                val nx = ((startOffset.x - imageRect.left) / imageRect.width()).coerceIn(0f, 1f)
                                val ny = ((startOffset.y - imageRect.top) / imageRect.height()).coerceIn(0f, 1f)
                                currentPts = mutableListOf(Offset(nx, ny))
                                onActiveStrokeUpdate(currentPts.toList())
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val pos = change.position
                                val nx = ((pos.x - imageRect.left) / imageRect.width()).coerceIn(0f, 1f)
                                val ny = ((pos.y - imageRect.top) / imageRect.height()).coerceIn(0f, 1f)
                                currentPts.add(Offset(nx, ny))
                                onActiveStrokeUpdate(currentPts.toList())
                            },
                            onDragEnd = {
                                onCommitStroke(currentPts.toList())
                                currentPts = mutableListOf()
                            },
                            onDragCancel = {
                                onActiveStrokeUpdate(emptyList())
                                currentPts = mutableListOf()
                            }
                        )
                    }
                }
        ) {
            Image(
                bitmap = imageBitmap,
                contentDescription = "Captured snap preview",
                contentScale = ContentScale.Fit,
                colorFilter = filterColorFilter,
                modifier = Modifier.fillMaxSize()
            )

            // Paint strokes layer
            if (imageRect.width() > 1f && imageRect.height() > 1f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val shortest = min(imageRect.width(), imageRect.height())
                    fun drawNormalizedStroke(pts: List<Offset>, color: Color, widthFrac: Float) {
                        if (pts.size < 2) return
                        val path = Path()
                        pts.forEachIndexed { idx, p ->
                            val px = imageRect.left + (p.x * imageRect.width())
                            val py = imageRect.top + (p.y * imageRect.height())
                            if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                        }
                        drawPath(
                            path = path,
                            color = color,
                            style = Stroke(
                                width = (shortest * widthFrac).coerceAtLeast(4f),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                    strokes.forEach { s -> drawNormalizedStroke(s.points, s.color, s.normalizedWidth) }
                    if (activeStrokePoints.size >= 2) {
                        drawNormalizedStroke(activeStrokePoints, brushColor, brushSizeFraction)
                    }
                }

                // Draggable text stickers layer
                textStickers.forEach { sticker ->
                    var stickerSize by remember(sticker.id) { mutableStateOf(IntSize.Zero) }
                    val centerX = imageRect.left + (sticker.normX * imageRect.width())
                    val centerY = imageRect.top + (sticker.normY * imageRect.height())
                    val offsetX = (centerX - stickerSize.width / 2f).roundToInt()
                    val offsetY = (centerY - stickerSize.height / 2f).roundToInt()

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (sticker.hasBackground) Color.Black.copy(alpha = 0.65f) else Color.Transparent,
                        modifier = Modifier
                            .offset { IntOffset(offsetX, offsetY) }
                            .onSizeChanged { stickerSize = it }
                            .pointerInput(sticker.id, imageRect, activeTool) {
                                if (activeTool != SnapEditorTool.PAINT && imageRect.width() > 1f && imageRect.height() > 1f) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        val dxNorm = dragAmount.x / imageRect.width()
                                        val dyNorm = dragAmount.y / imageRect.height()
                                        onMoveTextSticker(
                                            sticker.id,
                                            sticker.normX + dxNorm,
                                            sticker.normY + dyNorm
                                        )
                                    }
                                }
                            }
                            .clickable(enabled = activeTool != SnapEditorTool.PAINT) {
                                onTapTextSticker(sticker)
                            }
                    ) {
                        val baseSp = with(density) {
                            (min(imageRect.width(), imageRect.height()) * 0.055f * sticker.fontScale)
                                .coerceIn(14f, 44f)
                                .toSp()
                        }
                        Text(
                            text = sticker.text,
                            color = sticker.color,
                            fontSize = baseSp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (activeTool == SnapEditorTool.PAINT) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.62f),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp)
                ) {
                    Text(
                        text = "Draw directly on photo",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            } else if (textStickers.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp)
                ) {
                    Text(
                        text = "Drag text to move · Tap text to edit",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Contextual tool tray (Filters or Paint)
        when (activeTool) {
            SnapEditorTool.FILTERS -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SnapPhotoFilter.entries.forEach { filter ->
                        val selected = filter == selectedFilter
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.2f)
                            ),
                            modifier = Modifier
                                .clickable { onSelectFilter(filter) }
                                .testTag("dm_quick_snap_filter_${filter.name.lowercase()}")
                        ) {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                                ),
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            SnapEditorTool.PAINT -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SNAP_PALETTE_COLORS.forEach { swatch ->
                                val selected = brushColor == swatch
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.5f),
                                            shape = CircleShape
                                        )
                                        .clickable { onBrushColorChange(swatch) }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            IconButton(
                                onClick = onUndoStroke,
                                enabled = strokes.isNotEmpty(),
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("dm_quick_snap_paint_undo")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                                    contentDescription = "Undo paint stroke",
                                    tint = if (strokes.isNotEmpty()) Color.White else Color.White.copy(alpha = 0.35f)
                                )
                            }
                            IconButton(
                                onClick = onClearStrokes,
                                enabled = strokes.isNotEmpty(),
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("dm_quick_snap_paint_clear")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Clear all paint",
                                    tint = if (strokes.isNotEmpty()) LiveCoral else Color.White.copy(alpha = 0.35f)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Brush",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                        Slider(
                            value = brushSizeFraction,
                            onValueChange = onBrushSizeChange,
                            valueRange = 0.006f..0.036f,
                            colors = SliderDefaults.colors(
                                thumbColor = brushColor,
                                activeTrackColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            else -> {
                Spacer(modifier = Modifier.height(6.dp))
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            Text(
                text = errorMessage,
                color = LiveCoral,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                textAlign = TextAlign.Center
            )
        }

        // Raised, high-visibility Send Photo dock well clear of bottom navigation bar
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF141824),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 52.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = LiveCoral,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Photo ready · Send to ${peerName.take(20)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White.copy(alpha = 0.92f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onRetake,
                        enabled = !isExporting,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("dm_quick_snap_bottom_retake_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Retake photo",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Retake",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = onQuickSend,
                        enabled = !isExporting,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("dm_quick_snap_send_button")
                    ) {
                        if (isExporting) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Sending…", fontWeight = FontWeight.Bold)
                        } else {
                            Text("Send Now", fontWeight = FontWeight.ExtraBold)
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send photo now in DM",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickSnapVideoPreviewPane(
    videoFile: File,
    durationSec: Long,
    peerName: String,
    isExporting: Boolean,
    errorMessage: String?,
    onRetake: () -> Unit,
    onSendNow: () -> Unit,
    onClose: () -> Unit
) {
    var isPaused by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }

    LaunchedEffect(isMuted, mediaPlayerRef) {
        val vol = if (isMuted) 0f else 1f
        runCatching { mediaPlayerRef?.setVolume(vol, vol) }
    }

    DisposableEffect(videoFile) {
        onDispose {
            runCatching { videoViewRef?.stopPlayback() }
            videoViewRef = null
            mediaPlayerRef = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0E))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top preview toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = onRetake,
                    enabled = !isExporting,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("dm_quick_video_retake_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Retake video",
                        tint = Color.White
                    )
                }
                IconButton(
                    onClick = onClose,
                    enabled = !isExporting,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("dm_quick_video_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cancel video",
                        tint = Color.White.copy(alpha = 0.8f)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.White.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, SnapBlue.copy(alpha = 0.65f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = null,
                        tint = SnapBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "0:%02d / 0:15".format(durationSec.coerceIn(1L, 15L)),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }

            IconButton(
                onClick = { isMuted = !isMuted },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("dm_quick_video_preview_mute_button")
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = if (isMuted) "Unmute preview" else "Mute preview",
                    tint = Color.White
                )
            }
        }

        // Video player viewport
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.Black)
                .clickable {
                    val vv = videoViewRef ?: return@clickable
                    if (vv.isPlaying) {
                        runCatching { vv.pause() }
                        isPaused = true
                    } else {
                        runCatching { vv.start() }
                        isPaused = false
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        val vv = VideoView(ctx).apply {
                            layoutParams = FrameLayout.LayoutParams(
                                FrameLayout.LayoutParams.MATCH_PARENT,
                                FrameLayout.LayoutParams.MATCH_PARENT,
                                Gravity.CENTER
                            )
                            setVideoURI(Uri.fromFile(videoFile))
                            setOnPreparedListener { mp ->
                                mediaPlayerRef = mp
                                mp.isLooping = true
                                val vol = if (isMuted) 0f else 1f
                                runCatching { mp.setVolume(vol, vol) }
                                start()
                                isPaused = false
                            }
                        }
                        videoViewRef = vv
                        addView(vv)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            if (isPaused) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.6f),
                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.8f)),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play video preview",
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            Text(
                text = errorMessage,
                color = LiveCoral,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                textAlign = TextAlign.Center
            )
        }

        // Raised, high-visibility Send Video dock well clear of bottom navigation bar
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF141824),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 52.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = LiveCoral,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "View-once video (0:%02d) · Deletes after viewing".format(durationSec.coerceIn(1L, 15L)),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White.copy(alpha = 0.92f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onRetake,
                        enabled = !isExporting,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("dm_quick_video_bottom_retake_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Retake video",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Retake",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = onSendNow,
                        enabled = !isExporting,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("dm_quick_video_send_now_button")
                    ) {
                        if (isExporting) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Sending…", fontWeight = FontWeight.Bold)
                        } else {
                            Text("Send Now", fontWeight = FontWeight.ExtraBold)
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send video now in DM",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorToolPillButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val activeFg = if (active) MaterialTheme.colorScheme.onPrimary else Color.White
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (active) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.14f),
        border = BorderStroke(
            1.dp,
            if (active) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.2f)
        ),
        modifier = Modifier
            .height(44.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = activeFg,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = activeFg
            )
        }
    }
}

private fun computeFitImageRect(
    containerW: Float,
    containerH: Float,
    imgW: Float,
    imgH: Float
): RectF {
    if (containerW <= 0f || containerH <= 0f || imgW <= 0f || imgH <= 0f) {
        return RectF(0f, 0f, containerW, containerH)
    }
    val scale = min(containerW / imgW, containerH / imgH)
    val drawnW = imgW * scale
    val drawnH = imgH * scale
    val left = (containerW - drawnW) / 2f
    val top = (containerH - drawnH) / 2f
    return RectF(left, top, left + drawnW, top + drawnH)
}

private fun decodeImageProxyToBitmap(
    image: ImageProxy,
    mirrorHorizontal: Boolean
): Bitmap? {
    return runCatching {
        val raw: Bitmap = runCatching {
            val plane = image.planes.firstOrNull()
            val buffer: ByteBuffer? = plane?.buffer
            if (buffer != null && image.planes.size == 1) {
                val bytes = ByteArray(buffer.remaining())
                buffer.get(bytes)
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
                var sample = 1
                while (boundsOpts.outWidth / sample > 1600 || boundsOpts.outHeight / sample > 1600) {
                    sample *= 2
                }
                BitmapFactory.decodeByteArray(
                    bytes,
                    0,
                    bytes.size,
                    BitmapFactory.Options().apply { inSampleSize = sample }
                )
            } else {
                null
            }
        }.getOrNull() ?: image.toBitmap()

        val rotation = image.imageInfo.rotationDegrees
        if (rotation == 0 && !mirrorHorizontal) return raw

        val matrix = Matrix()
        if (rotation != 0) {
            matrix.postRotate(rotation.toFloat())
        }
        if (mirrorHorizontal) {
            matrix.postScale(-1f, 1f)
        }
        val transformed = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (transformed !== raw) {
            raw.recycle()
        }
        transformed
    }.getOrNull()
}

private fun renderEditedSnapBitmap(
    source: Bitmap,
    filter: SnapPhotoFilter,
    strokes: List<SnapPaintStroke>,
    stickers: List<SnapTextSticker>
): Bitmap {
    val w = source.width
    val h = source.height
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(out)

    val imgPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.FILTER_BITMAP_FLAG)
    filter.matrixValues?.let { vals ->
        imgPaint.colorFilter = ColorMatrixColorFilter(AndroidColorMatrix(vals))
    }
    canvas.drawBitmap(source, 0f, 0f, imgPaint)

    val shortest = min(w, h).toFloat()

    // Draw paint strokes
    strokes.forEach { stroke ->
        if (stroke.points.size < 2) return@forEach
        val p = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = stroke.color.toArgb()
            style = AndroidPaint.Style.STROKE
            strokeWidth = (shortest * stroke.normalizedWidth).coerceAtLeast(4f)
            strokeCap = AndroidPaint.Cap.ROUND
            strokeJoin = AndroidPaint.Join.ROUND
        }
        val path = AndroidPath()
        stroke.points.forEachIndexed { idx, pt ->
            val x = pt.x * w
            val y = pt.y * h
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        canvas.drawPath(path, p)
    }

    // Draw text stickers
    stickers.forEach { sticker ->
        val textSizePx = (shortest * 0.055f * sticker.fontScale).coerceIn(22f, shortest * 0.14f)
        val textPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = sticker.color.toArgb()
            textSize = textSizePx
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = AndroidPaint.Align.CENTER
            if (!sticker.hasBackground) {
                setShadowLayer(6f, 0f, 2f, android.graphics.Color.argb(180, 0, 0, 0))
            }
        }
        val lines = sticker.text.split("\n")
        val lineHeight = textSizePx * 1.25f
        val maxLineWidth = lines.maxOfOrNull { textPaint.measureText(it) } ?: 0f
        val totalHeight = lineHeight * lines.size
        val cx = sticker.normX * w
        val cy = sticker.normY * h

        if (sticker.hasBackground) {
            val padH = textSizePx * 0.55f
            val padV = textSizePx * 0.32f
            val bgRect = RectF(
                cx - maxLineWidth / 2f - padH,
                cy - totalHeight / 2f - padV,
                cx + maxLineWidth / 2f + padH,
                cy + totalHeight / 2f + padV
            )
            val bgPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb(175, 0, 0, 0)
                style = AndroidPaint.Style.FILL
            }
            canvas.drawRoundRect(bgRect, textSizePx * 0.35f, textSizePx * 0.35f, bgPaint)
        }

        val fm = textPaint.fontMetrics
        val firstBaseline = cy - totalHeight / 2f + (lineHeight / 2f) - ((fm.ascent + fm.descent) / 2f)
        lines.forEachIndexed { idx, line ->
            canvas.drawText(line, cx, firstBaseline + (idx * lineHeight), textPaint)
        }
    }

    return out
}
