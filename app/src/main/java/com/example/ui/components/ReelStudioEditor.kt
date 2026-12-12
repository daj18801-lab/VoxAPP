package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.Reel
import com.example.data.ReelEditOptions
import com.example.media.PreparedReelVideo
import com.example.media.ReelVideoHelper
import com.example.ui.theme.LiveCoral
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Shared color matrix presets used for both Photo Reels and Reel Studio previews.
 */
fun reelFilterColorMatrix(preset: String): ColorMatrix {
    val cm = ColorMatrix()
    when (preset.uppercase()) {
        "VIVID" -> cm.setToSaturation(1.45f)
        "WARM" -> cm.set(
            ColorMatrix(
                floatArrayOf(
                    1.12f, 0f, 0f, 0f, 12f,
                    0f, 1.03f, 0f, 0f, 4f,
                    0f, 0f, 0.88f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        "COOL" -> cm.set(
            ColorMatrix(
                floatArrayOf(
                    0.90f, 0f, 0f, 0f, 0f,
                    0f, 1.02f, 0f, 0f, 4f,
                    0f, 0f, 1.15f, 0f, 14f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        "VINTAGE" -> cm.set(
            ColorMatrix(
                floatArrayOf(
                    0.95f, 0.15f, 0.05f, 0f, 10f,
                    0.05f, 0.88f, 0.08f, 0f, 6f,
                    0.02f, 0.10f, 0.72f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        "BW" -> cm.setToSaturation(0f)
        "NOIR" -> {
            val bw = ColorMatrix().apply { setToSaturation(0f) }
            val contrast = ColorMatrix(
                floatArrayOf(
                    1.25f, 0f, 0f, 0f, -24f,
                    0f, 1.25f, 0f, 0f, -24f,
                    0f, 0f, 1.25f, 0f, -24f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            cm.timesAssign(contrast)
            cm.timesAssign(bw)
        }
        "SUNSET" -> cm.set(
            ColorMatrix(
                floatArrayOf(
                    1.18f, 0.05f, 0f, 0f, 16f,
                    0f, 0.94f, 0.04f, 0f, 4f,
                    0.06f, 0f, 1.06f, 0f, 10f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        else -> Unit
    }
    return cm
}

/**
 * Overlay filter & brightness layer that renders consistently over both VideoView and Photo Reels.
 */
@Composable
fun ReelFilterAndBrightnessOverlay(
    filterPreset: String,
    brightnessAdjust: Float,
    modifier: Modifier = Modifier
) {
    val tintColor = when (filterPreset.uppercase()) {
        "VIVID" -> Color(0x18FF2E93)
        "WARM" -> Color(0x22FF8A00)
        "COOL" -> Color(0x2200A8FF)
        "VINTAGE" -> Color(0x26C2915B)
        "BW" -> Color(0x30111827)
        "NOIR" -> Color(0x45000000)
        "SUNSET" -> Color(0x26EC4899)
        else -> Color.Transparent
    }
    Box(modifier = modifier) {
        if (tintColor != Color.Transparent) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(tintColor)
            )
        }
        if (brightnessAdjust > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = (brightnessAdjust * 1.15f).coerceIn(0f, 0.35f)))
            )
        } else if (brightnessAdjust < -0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = (-brightnessAdjust * 1.6f).coerceIn(0f, 0.45f)))
            )
        }
    }
}

/**
 * Renders the user's custom text overlay & optional picture sticker overlay inside a Reel frame.
 */
@Composable
fun ReelCreativeOverlays(
    overlayText: String,
    overlayTextColorHex: String,
    overlayTextBgStyle: String,
    overlayTextPosition: String,
    overlayTextSizeSp: Int,
    overlayImageBase64: String,
    overlayImagePosition: String,
    modifier: Modifier = Modifier
) {
    val stickerBitmap = remember(overlayImageBase64) {
        if (overlayImageBase64.isBlank()) null else decodeReelBase64Bitmap(overlayImageBase64)
    }

    Box(modifier = modifier) {
        if (stickerBitmap != null) {
            val stickerAlignment = when (overlayImagePosition.uppercase()) {
                "TOP_LEFT" -> Alignment.TopStart
                "CENTER" -> Alignment.Center
                "BOTTOM_LEFT" -> Alignment.BottomStart
                else -> Alignment.TopEnd
            }
            val topPad = if (overlayImagePosition.startsWith("TOP")) 64.dp else 16.dp
            val bottomPad = if (overlayImagePosition.startsWith("BOTTOM")) 118.dp else 16.dp
            Surface(
                modifier = Modifier
                    .align(stickerAlignment)
                    .padding(top = topPad, bottom = bottomPad, start = 16.dp, end = 16.dp)
                    .size(104.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(2.dp, Color.White.copy(alpha = 0.9f)),
                shadowElevation = 6.dp
            ) {
                Image(
                    bitmap = stickerBitmap.asImageBitmap(),
                    contentDescription = "Reel picture sticker",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (overlayText.isNotBlank()) {
            val textColor = remember(overlayTextColorHex) {
                runCatching { Color(android.graphics.Color.parseColor(overlayTextColorHex)) }
                    .getOrDefault(Color.White)
            }
            val textAlignment = when (overlayTextPosition.uppercase()) {
                "TOP" -> Alignment.TopCenter
                "BOTTOM" -> Alignment.BottomCenter
                else -> Alignment.Center
            }
            val topPad = if (overlayTextPosition.equals("TOP", ignoreCase = true)) 78.dp else 16.dp
            val bottomPad = if (overlayTextPosition.equals("BOTTOM", ignoreCase = true)) 128.dp else 16.dp

            val bgModifier = when (overlayTextBgStyle.uppercase()) {
                "SOLID" -> Modifier
                    .background(Color.Black.copy(alpha = 0.82f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                "NEON" -> Modifier
                    .background(
                        Brush.horizontalGradient(listOf(Color(0xCC7C3AED), Color(0xCCEC4899))),
                        RoundedCornerShape(14.dp)
                    )
                    .border(1.5.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                "NONE" -> Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                else -> Modifier
                    .background(Color.Black.copy(alpha = 0.52f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            }

            Box(
                modifier = Modifier
                    .align(textAlignment)
                    .padding(top = topPad, bottom = bottomPad, start = 20.dp, end = 64.dp)
                    .then(bgModifier)
            ) {
                Text(
                    text = overlayText,
                    color = textColor,
                    fontSize = overlayTextSizeSp.coerceIn(16, 34).sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    lineHeight = (overlayTextSizeSp.coerceIn(16, 34) + 4).sp
                )
            }
        }
    }
}

internal fun decodeReelBase64Bitmap(base64: String): Bitmap? {
    if (base64.isBlank()) return null
    return runCatching {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
}

/**
 * Chooser dialog opened from the centered bottom `+` button so users can
 * Record a Reel (<= 30s), Upload a Video Reel (<= 30s), or Create a Picture Reel (1-5 photos).
 */
@Composable
fun CreateReelChooserDialog(
    postedTodayCount: Int,
    dailyLimit: Int,
    tierLabel: String,
    isPreparingMedia: Boolean,
    onDismiss: () -> Unit,
    onRecordReel: () -> Unit,
    onUploadVideoReel: () -> Unit,
    onCreatePhotoReel: () -> Unit,
    onOpenUpgrade: () -> Unit,
    onOpenNewPost: (() -> Unit)? = null,
    onOpenNewStory: (() -> Unit)? = null
) {
    val limitReached = postedTodayCount >= dailyLimit
    Dialog(
        onDismissRequest = { if (!isPreparingMedia) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !isPreparingMedia
        )
    ) {
        BackHandler(enabled = !isPreparingMedia) {
            onDismiss()
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.58f))
                .clickable(enabled = !isPreparingMedia) { onDismiss() }
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(start = 12.dp, end = 12.dp, top = 20.dp, bottom = 76.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .clickable(enabled = false) {},
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (onOpenNewPost != null || onOpenNewStory != null) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_hub_top_switcher")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CreateHubTopTabButton(
                                    icon = Icons.Rounded.EditNote,
                                    label = "Post",
                                    selected = false,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    enabled = !isPreparingMedia && onOpenNewPost != null,
                                    onClick = { onOpenNewPost?.invoke() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("create_hub_tab_post")
                                )
                                CreateHubTopTabButton(
                                    icon = Icons.Rounded.AutoAwesome,
                                    label = "Story",
                                    selected = false,
                                    accentColor = LiveCoral,
                                    enabled = !isPreparingMedia && onOpenNewStory != null,
                                    onClick = { onOpenNewStory?.invoke() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("create_hub_tab_story")
                                )
                                CreateHubTopTabButton(
                                    icon = Icons.Rounded.VideoLibrary,
                                    label = "Reel",
                                    selected = true,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    enabled = !isPreparingMedia,
                                    onClick = { },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("create_hub_tab_reel")
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Create Reel",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Max 30 seconds · Add text, pictures & filters",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            enabled = !isPreparingMedia,
                            modifier = Modifier.testTag("create_reel_chooser_close")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close create menu")
                        }
                    }

                    // Daily tier quota card
                    Surface(
                        color = if (limitReached) {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$tierLabel · $postedTodayCount / $dailyLimit Reels today",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                if (dailyLimit < Reel.VIP_PRO_DAILY_LIMIT) {
                                    Text(
                                        text = "Upgrade",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                onDismiss()
                                                onOpenUpgrade()
                                            }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                            .testTag("create_reel_upgrade_btn")
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = {
                                    if (dailyLimit <= 0) 1f else (postedTodayCount.toFloat() / dailyLimit.toFloat()).coerceIn(0f, 1f)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                            Text(
                                text = if (limitReached) {
                                    "Daily limit reached. Free: 1/day · VOX Pro: 3/day · VIP Pro: 6/day."
                                } else {
                                    "Free: 1/day · VOX Pro: 3/day · VIP Pro: 6/day"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (isPreparingMedia) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Preparing your Reel...",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        CreateReelOptionRow(
                            icon = Icons.Rounded.Videocam,
                            accent = Color(0xFFEF4444),
                            title = "Record Video Reel",
                            subtitle = "Shoot live with front or back camera (max 30s)",
                            enabled = !limitReached,
                            tag = "create_reel_record_option",
                            onClick = onRecordReel
                        )
                        CreateReelOptionRow(
                            icon = Icons.Rounded.UploadFile,
                            accent = Color(0xFF2563EB),
                            title = "Upload Video Reel",
                            subtitle = "Choose a video from your gallery (max 30s)",
                            enabled = !limitReached,
                            tag = "create_reel_upload_video_option",
                            onClick = onUploadVideoReel
                        )
                        CreateReelOptionRow(
                            icon = Icons.Rounded.PhotoLibrary,
                            accent = Color(0xFF10B981),
                            title = "Create Picture Reel",
                            subtitle = "Pick 1 to 5 pictures, add text overlays & filters",
                            enabled = !limitReached,
                            tag = "create_reel_photo_option",
                            onClick = onCreatePhotoReel
                        )
                    }

                    Spacer(Modifier.height(4.dp))
                }
            }
        }
    }
}

@Composable
private fun CreateHubTopTabButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    accentColor: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accentColor else Color.Transparent,
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CreateReelOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    enabled: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(accent.copy(alpha = if (enabled) 0.16f else 0.08f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (enabled) accent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Full Reel Studio Editor used for BOTH creating a new Reel and editing an existing Reel.
 * Supports Text Overlays, Picture Sticker Overlays, Filter Presets, Brightness, Speed / Slide Duration,
 * Caption, and (on create) Promote to Top 10 Reels.
 */
@Composable
fun ReelStudioEditorDialog(
    isEditMode: Boolean,
    mediaType: String,
    durationSec: Long,
    previewThumbnailBase64: String,
    photoSlideFramesBase64: List<String> = emptyList(),
    initialOptions: ReelEditOptions = ReelEditOptions(),
    pointsBalance: Int = 0,
    isStaff: Boolean = false,
    isSubmitting: Boolean = false,
    onDismiss: () -> Unit,
    onSubmit: (options: ReelEditOptions, boostNow: Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableIntStateOf(0) } // 0=Text, 1=Picture, 2=Look, 3=Post
    var caption by remember { mutableStateOf(initialOptions.caption) }
    var overlayText by remember { mutableStateOf(initialOptions.overlayText) }
    var overlayTextColorHex by remember { mutableStateOf(initialOptions.overlayTextColorHex) }
    var overlayTextBgStyle by remember { mutableStateOf(initialOptions.overlayTextBgStyle) }
    var overlayTextPosition by remember { mutableStateOf(initialOptions.overlayTextPosition) }
    var overlayTextSizeSp by remember { mutableIntStateOf(initialOptions.overlayTextSizeSp) }
    var filterPreset by remember { mutableStateOf(initialOptions.filterPreset) }
    var brightnessAdjust by remember { mutableFloatStateOf(initialOptions.brightnessAdjust) }
    var playbackSpeed by remember { mutableFloatStateOf(initialOptions.playbackSpeed) }
    var slideDurationSec by remember { mutableIntStateOf(initialOptions.slideDurationSec) }
    var overlayImageBase64 by remember { mutableStateOf(initialOptions.overlayImageBase64) }
    var overlayImagePosition by remember { mutableStateOf(initialOptions.overlayImagePosition) }
    var boostNow by remember { mutableStateOf(false) }
    var stickerError by remember { mutableStateOf<String?>(null) }

    val isPhotoReel = mediaType.equals(Reel.MEDIA_TYPE_PHOTO, ignoreCase = true)
    val previewFrames = remember(photoSlideFramesBase64, previewThumbnailBase64) {
        val list = if (photoSlideFramesBase64.isNotEmpty()) {
            photoSlideFramesBase64.mapNotNull { decodeReelBase64Bitmap(it) }
        } else {
            listOfNotNull(decodeReelBase64Bitmap(previewThumbnailBase64))
        }
        list
    }
    var previewSlideIdx by remember { mutableIntStateOf(0) }
    LaunchedEffect(previewFrames.size, slideDurationSec) {
        if (previewFrames.size <= 1) return@LaunchedEffect
        while (true) {
            delay(slideDurationSec.coerceIn(2, 6) * 1000L)
            previewSlideIdx = (previewSlideIdx + 1) % previewFrames.size
        }
    }

    val stickerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = ReelVideoHelper.encodeOverlayStickerImage(context, uri)
                res.onSuccess { encoded ->
                    overlayImageBase64 = encoded
                    stickerError = null
                }.onFailure { err ->
                    stickerError = err.message ?: "Could not load sticker picture."
                }
            }
        }
    }

    val colorSwatches = remember {
        listOf("#FFFFFF", "#111827", "#FACC15", "#FF3B5C", "#38BDF8", "#34D399", "#F97316", "#C084FC")
    }
    val filterPresets = remember {
        listOf(
            "NORMAL" to "Original",
            "VIVID" to "Vivid",
            "WARM" to "Warm",
            "COOL" to "Cool",
            "VINTAGE" to "Vintage",
            "BW" to "B&W",
            "NOIR" to "Noir",
            "SUNSET" to "Sunset"
        )
    }

    Dialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !isSubmitting,
            dismissOnClickOutside = false
        )
    ) {
        BackHandler(enabled = !isSubmitting) {
            onDismiss()
        }
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .navigationBarsPadding(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        enabled = !isSubmitting,
                        modifier = Modifier.testTag("reel_studio_close_btn")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close editor")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isEditMode) "Edit Reel" else "Reel Studio",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        val displayDur = if (isPhotoReel && photoSlideFramesBase64.isNotEmpty()) {
                            (photoSlideFramesBase64.size * slideDurationSec).coerceIn(1, Reel.MAX_DURATION_SECONDS)
                        } else {
                            durationSec.toInt().coerceIn(1, Reel.MAX_DURATION_SECONDS)
                        }
                        Text(
                            text = "${if (isPhotoReel) "Picture Reel" else "Video Reel"} · ${displayDur}s",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = {
                            val opts = ReelEditOptions(
                                caption = caption.trim(),
                                overlayText = overlayText.trim(),
                                overlayTextColorHex = overlayTextColorHex,
                                overlayTextBgStyle = overlayTextBgStyle,
                                overlayTextPosition = overlayTextPosition,
                                overlayTextSizeSp = overlayTextSizeSp,
                                filterPreset = filterPreset,
                                brightnessAdjust = brightnessAdjust,
                                playbackSpeed = playbackSpeed,
                                slideDurationSec = slideDurationSec,
                                overlayImageBase64 = overlayImageBase64,
                                overlayImagePosition = overlayImagePosition
                            )
                            onSubmit(opts, boostNow)
                        },
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.testTag("reel_studio_publish_btn")
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text(if (isEditMode) "Save" else "Post")
                        }
                    }
                }

                // Live Preview Stage
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 190.dp, max = 260.dp)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .aspectRatio(9f / 14f)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color.Black)
                    ) {
                        val activeBitmap = previewFrames.getOrNull(previewSlideIdx.coerceIn(0, (previewFrames.size - 1).coerceAtLeast(0)))
                        if (activeBitmap != null) {
                            Image(
                                bitmap = activeBitmap.asImageBitmap(),
                                contentDescription = "Reel preview",
                                contentScale = ContentScale.Crop,
                                colorFilter = ColorFilter.colorMatrix(reelFilterColorMatrix(filterPreset)),
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        ReelFilterAndBrightnessOverlay(
                            filterPreset = filterPreset,
                            brightnessAdjust = brightnessAdjust,
                            modifier = Modifier.fillMaxSize()
                        )
                        ReelCreativeOverlays(
                            overlayText = overlayText,
                            overlayTextColorHex = overlayTextColorHex,
                            overlayTextBgStyle = overlayTextBgStyle,
                            overlayTextPosition = overlayTextPosition,
                            overlayTextSizeSp = overlayTextSizeSp,
                            overlayImageBase64 = overlayImageBase64,
                            overlayImagePosition = overlayImagePosition,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (previewFrames.size > 1) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = "Slide ${previewSlideIdx + 1}/${previewFrames.size}",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // 4 Compact Editing Tool Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val tabs = listOf(
                        Triple(0, "Text", Icons.Rounded.TextFields),
                        Triple(1, "Picture", Icons.Rounded.Image),
                        Triple(2, "Look", Icons.Rounded.AutoFixHigh),
                        Triple(3, if (isEditMode) "Details" else "Post", Icons.Rounded.Publish)
                    )
                    tabs.forEach { (idx, label, icon) ->
                        val selected = activeTab == idx
                        Surface(
                            onClick = { activeTab = idx },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("reel_studio_tab_${label.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Active Tab Controls
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (activeTab) {
                        0 -> {
                            OutlinedTextField(
                                value = overlayText,
                                onValueChange = { if (it.length <= 140) overlayText = it },
                                label = { Text("On-screen text overlay") },
                                placeholder = { Text("Add catchy text to your Reel...") },
                                maxLines = 2,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reel_studio_overlay_text_input")
                            )

                            Text("Text Color", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                colorSwatches.forEach { hex ->
                                    val c = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Color.White)
                                    val chosen = overlayTextColorHex.equals(hex, ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(c)
                                            .border(
                                                width = if (chosen) 3.dp else 1.dp,
                                                color = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                                shape = CircleShape
                                            )
                                            .clickable { overlayTextColorHex = hex }
                                    )
                                }
                            }

                            Text("Text Style", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("NONE" to "Clean", "PILL" to "Pill", "SOLID" to "Solid", "NEON" to "Neon").forEach { (key, label) ->
                                    FilterChip(
                                        selected = overlayTextBgStyle == key,
                                        onClick = { overlayTextBgStyle = key },
                                        label = { Text(label) }
                                    )
                                }
                            }

                            Text("Position", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("TOP" to "Top", "CENTER" to "Center", "BOTTOM" to "Bottom").forEach { (key, label) ->
                                    FilterChip(
                                        selected = overlayTextPosition == key,
                                        onClick = { overlayTextPosition = key },
                                        label = { Text(label) }
                                    )
                                }
                            }

                            Text(
                                text = "Text Size (${overlayTextSizeSp}sp)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Slider(
                                value = overlayTextSizeSp.toFloat(),
                                onValueChange = { overlayTextSizeSp = it.toInt().coerceIn(16, 34) },
                                valueRange = 16f..34f
                            )
                        }

                        1 -> {
                            Text(
                                text = "Add a Picture Overlay Sticker",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Place a photo or graphic right on top of your Reel.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        stickerPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.testTag("reel_studio_pick_sticker_btn")
                                ) {
                                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (overlayImageBase64.isBlank()) "Add Picture" else "Change Picture")
                                }
                                if (overlayImageBase64.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { overlayImageBase64 = "" },
                                        modifier = Modifier.testTag("reel_studio_remove_sticker_btn")
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Remove")
                                    }
                                }
                            }
                            stickerError?.let {
                                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            }
                            if (overlayImageBase64.isNotBlank()) {
                                Text("Picture Placement", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        "TOP_LEFT" to "Top Left",
                                        "TOP_RIGHT" to "Top Right",
                                        "CENTER" to "Center",
                                        "BOTTOM_LEFT" to "Bottom Left"
                                    ).forEach { (key, label) ->
                                        FilterChip(
                                            selected = overlayImagePosition == key,
                                            onClick = { overlayImagePosition = key },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                            }
                        }

                        2 -> {
                            Text("Color Filter", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                filterPresets.forEach { (key, label) ->
                                    FilterChip(
                                        selected = filterPreset == key,
                                        onClick = { filterPreset = key },
                                        label = { Text(label) }
                                    )
                                }
                            }

                            Text(
                                text = "Brightness (${(brightnessAdjust * 100).toInt()}%)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Slider(
                                value = brightnessAdjust,
                                onValueChange = { brightnessAdjust = it.coerceIn(-0.25f, 0.25f) },
                                valueRange = -0.25f..0.25f
                            )

                            if (isPhotoReel) {
                                Text(
                                    text = "Seconds per Picture (${slideDurationSec}s)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(2, 3, 4, 5, 6).forEach { sec ->
                                        FilterChip(
                                            selected = slideDurationSec == sec,
                                            onClick = { slideDurationSec = sec },
                                            label = { Text("${sec}s") }
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "Playback Speed (${playbackSpeed}x)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { spd ->
                                        FilterChip(
                                            selected = kotlin.math.abs(playbackSpeed - spd) < 0.05f,
                                            onClick = { playbackSpeed = spd },
                                            label = { Text("${spd}x") }
                                        )
                                    }
                                }
                            }
                        }

                        else -> {
                            OutlinedTextField(
                                value = caption,
                                onValueChange = { if (it.length <= 300) caption = it },
                                label = { Text("Caption") },
                                placeholder = { Text("Write a caption for your Reel...") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reel_studio_caption_input")
                            )

                            if (!isEditMode) {
                                val canAffordBoost = isStaff || pointsBalance >= 5
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.LocalFireDepartment,
                                                contentDescription = null,
                                                tint = Color(0xFFF59E0B)
                                            )
                                            Column {
                                                Text(
                                                    text = "Promote to Top 10 Reels",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = if (isStaff) {
                                                        "Staff complimentary · Featured in Discovery Top 10 for 24h"
                                                    } else {
                                                        "5 pts · Featured in Discovery Top 10 Reels for 24h (You have $pointsBalance pts)"
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Switch(
                                            checked = boostNow,
                                            onCheckedChange = { if (canAffordBoost) boostNow = it },
                                            enabled = canAffordBoost,
                                            modifier = Modifier.testTag("reel_studio_promote_switch")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(48.dp))
                }
            }
        }
    }
}
