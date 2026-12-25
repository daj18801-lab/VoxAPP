package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Base64
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.content.ContextCompat
import com.example.data.ProfilePost
import com.example.data.StaffTier
import com.example.data.StoryBackgroundStyle
import com.example.data.UsageLimitType
import com.example.data.UserProfile
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Save
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.media.DraftStoragePrefs
import com.example.media.PreparedReelVideo
import com.example.media.ReelVideoHelper
import com.example.media.SavedPostDraft
import com.example.media.SavedStoryDraft
import com.example.media.UsageQuotaManager
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.contrastingForeground
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

enum class QuickCreateMode {
    POST,
    STORY,
    REEL
}

data class QuickCreateReelConfig(
    val postedTodayCount: Int,
    val dailyLimit: Int,
    val tierLabel: String,
    val isPreparingMedia: Boolean,
    val onRecordReel: () -> Unit,
    val onUploadVideoReel: () -> Unit,
    val onCreatePhotoReel: () -> Unit,
    val onOpenUpgrade: () -> Unit
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun QuickCreatePostSheet(
    isPublishingPost: Boolean,
    viewerIsAdultVerified: Boolean,
    onRequestAgeVerification: () -> Unit,
    onCreatePost: (
        text: String,
        imageBase64: String,
        locked: Boolean,
        boostToTop: Boolean,
        onInsufficientPoints: () -> Unit,
        onPosted: () -> Unit
    ) -> Unit,
    onInsufficientPointsForBoost: () -> Unit,
    onDismiss: () -> Unit,
    initialMode: QuickCreateMode = QuickCreateMode.POST,
    userProfile: UserProfile? = null,
    staffTier: StaffTier = StaffTier.USER,
    onCreateStory: (
        caption: String,
        imageBase64: String,
        backgroundStyleId: String,
        preparedVideo: PreparedReelVideo?,
        onPosted: () -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    onOpenNewReel: (() -> Unit)? = null,
    reelCreateConfig: QuickCreateReelConfig? = null
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    val initialPostDraft = remember { DraftStoragePrefs.loadPostDraft(context) }
    val initialStoryDraft = remember { DraftStoragePrefs.loadStoryDraft(context) }

    val resolvedInitialMode = if (initialMode == QuickCreateMode.REEL && reelCreateConfig == null) {
        QuickCreateMode.POST
    } else {
        initialMode
    }

    var createMode by remember(resolvedInitialMode) { mutableStateOf(resolvedInitialMode) }
    var postText by remember {
        mutableStateOf(
            when (resolvedInitialMode) {
                QuickCreateMode.STORY -> initialStoryDraft.caption
                QuickCreateMode.POST -> initialPostDraft.text
                QuickCreateMode.REEL -> ""
            }
        )
    }
    var selectedPostBgHex by remember { mutableStateOf(initialPostDraft.bgColorHex) }
    var selectedPostTextHex by remember { mutableStateOf(initialPostDraft.textColorHex) }
    var draftPhotoBase64 by remember {
        mutableStateOf(
            when (resolvedInitialMode) {
                QuickCreateMode.STORY -> initialStoryDraft.photoBase64
                QuickCreateMode.POST -> initialPostDraft.photoBase64
                QuickCreateMode.REEL -> ""
            }
        )
    }
    var draftPreparedVideo by remember { mutableStateOf<PreparedReelVideo?>(null) }
    var selectedStoryBg by remember {
        mutableStateOf(
            StoryBackgroundStyle.entries.firstOrNull {
                it.id.equals(initialStoryDraft.backgroundStyleId, ignoreCase = true)
            } ?: StoryBackgroundStyle.SUNSET
        )
    }
    var boostToTop by remember { mutableStateOf(initialPostDraft.boostToTop) }
    var showPostColorsRow by remember { mutableStateOf(true) }
    var isEncodingMedia by remember { mutableStateOf(false) }
    var encodingLabel by remember { mutableStateOf("Preparing photo…") }
    var statusNotice by remember { mutableStateOf<String?>(null) }
    var wasDraftRestored by remember {
        mutableStateOf(
            when (resolvedInitialMode) {
                QuickCreateMode.STORY -> initialStoryDraft.hasContent()
                QuickCreateMode.POST -> initialPostDraft.hasContent()
                QuickCreateMode.REEL -> false
            }
        )
    }
    var justPublishedMode by remember { mutableStateOf<QuickCreateMode?>(null) }

    // Story Snap interactive text overlay state (drag to move, resize, change color & backdrop)
    var overlayXFraction by remember { mutableFloatStateOf(initialStoryDraft.overlayXFraction) }
    var overlayYFraction by remember { mutableFloatStateOf(initialStoryDraft.overlayYFraction) }
    var overlayTextSizeSp by remember { mutableFloatStateOf(initialStoryDraft.overlayTextSizeSp) }
    var overlayTextColorIndex by remember { mutableIntStateOf(initialStoryDraft.overlayTextColorIndex) }
    var overlayBackdropMode by remember { mutableIntStateOf(initialStoryDraft.overlayBackdropMode) } // 0=Shadow only, 1=Dark Pill, 2=Light Pill
    var snapCanvasSize by remember { mutableStateOf(IntSize.Zero) }
    var overlayTextBoxSize by remember { mutableStateOf(IntSize.Zero) }
    val overlayColorPalette = remember {
        listOf(
            Color.White,
            Color(0xFF111827),
            Color(0xFFFF4D6D),
            Color(0xFFFACC15),
            Color(0xFF22C55E),
            Color(0xFF38BDF8),
            Color(0xFF3B82F6),
            Color(0xFFA855F7),
            Color(0xFFEC4899)
        )
    }
    val overlayTextColor = overlayColorPalette[overlayTextColorIndex.coerceIn(0, overlayColorPalette.lastIndex)]
    val density = LocalDensity.current

    val isReelMode = createMode == QuickCreateMode.REEL && reelCreateConfig != null
    val isReelPreparing = isReelMode && reelCreateConfig?.isPreparingMedia == true

    fun flushActiveDraftNow() {
        if (createMode == QuickCreateMode.REEL) return
        if (justPublishedMode == createMode) return
        if (createMode == QuickCreateMode.STORY) {
            DraftStoragePrefs.saveStoryDraft(
                context,
                SavedStoryDraft(
                    caption = postText,
                    backgroundStyleId = selectedStoryBg.id,
                    overlayXFraction = overlayXFraction,
                    overlayYFraction = overlayYFraction,
                    overlayTextSizeSp = overlayTextSizeSp,
                    overlayTextColorIndex = overlayTextColorIndex,
                    overlayBackdropMode = overlayBackdropMode,
                    photoBase64 = draftPhotoBase64
                )
            )
        } else {
            DraftStoragePrefs.savePostDraft(
                context,
                SavedPostDraft(
                    text = postText,
                    bgColorHex = selectedPostBgHex,
                    textColorHex = selectedPostTextHex,
                    boostToTop = boostToTop,
                    photoBase64 = draftPhotoBase64
                )
            )
        }
    }

    BackHandler {
        if (!isReelPreparing) {
            flushActiveDraftNow()
            onDismiss()
        }
    }

    fun switchCreateMode(nextMode: QuickCreateMode) {
        if (nextMode == createMode) return
        if (nextMode == QuickCreateMode.REEL && reelCreateConfig == null) return
        if (nextMode == QuickCreateMode.REEL) {
            focusManager.clearFocus(force = true)
        }
        flushActiveDraftNow()
        justPublishedMode = null
        createMode = nextMode
        statusNotice = null
        when (nextMode) {
            QuickCreateMode.STORY -> {
                val saved = DraftStoragePrefs.loadStoryDraft(context)
                postText = saved.caption
                draftPhotoBase64 = saved.photoBase64
                selectedStoryBg = StoryBackgroundStyle.entries.firstOrNull {
                    it.id.equals(saved.backgroundStyleId, ignoreCase = true)
                } ?: StoryBackgroundStyle.SUNSET
                overlayXFraction = saved.overlayXFraction
                overlayYFraction = saved.overlayYFraction
                overlayTextSizeSp = saved.overlayTextSizeSp
                overlayTextColorIndex = saved.overlayTextColorIndex
                overlayBackdropMode = saved.overlayBackdropMode
                wasDraftRestored = saved.hasContent()
            }
            QuickCreateMode.POST -> {
                val saved = DraftStoragePrefs.loadPostDraft(context)
                draftPreparedVideo = null
                postText = saved.text
                draftPhotoBase64 = saved.photoBase64
                selectedPostBgHex = saved.bgColorHex
                selectedPostTextHex = saved.textColorHex
                boostToTop = saved.boostToTop
                wasDraftRestored = saved.hasContent()
            }
            QuickCreateMode.REEL -> {
                wasDraftRestored = false
            }
        }
    }

    // Debounced auto-save whenever any post or story draft field changes
    LaunchedEffect(
        createMode,
        postText,
        selectedPostBgHex,
        selectedPostTextHex,
        boostToTop,
        draftPhotoBase64,
        selectedStoryBg,
        overlayXFraction,
        overlayYFraction,
        overlayTextSizeSp,
        overlayTextColorIndex,
        overlayBackdropMode
    ) {
        delay(280L)
        flushActiveDraftNow()
    }

    // Immediately flush draft if interrupted by an incoming call, app switch, or sheet dismissal
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                flushActiveDraftNow()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            flushActiveDraftNow()
        }
    }

    val effectivePreviewBase64 = draftPreparedVideo?.thumbnailBase64 ?: draftPhotoBase64
    val draftBitmap = rememberBase64ImageBitmap(effectivePreviewBase64)

    val isStoryMode = createMode == QuickCreateMode.STORY
    val isPaidOrStaff = remember(userProfile, staffTier) {
        staffTier.isStaff() || (userProfile?.isPaidMember(staffTier) == true)
    }
    val storiesUsedThisWeek = remember(userProfile) {
        userProfile?.recentDiscoveryPhotosCount() ?: 0
    }
    val storiesRemainingThisWeek = remember(userProfile) {
        userProfile?.remainingFreeDiscoveryPhotos() ?: UserProfile.FREE_MAX_DISCOVERY_PHOTOS_PER_WEEK
    }
    val storyLimitReached = isStoryMode && !isPaidOrStaff && storiesRemainingThisWeek <= 0
    val isStoryFriendsOnly = userProfile?.storyFriendsOnly == true

    val cameraSnapLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            scope.launch {
                encodingLabel = "Preparing photo…"
                isEncodingMedia = true
                statusNotice = null
                val encoded = encodeBitmapToBase64Jpeg(bitmap)
                isEncodingMedia = false
                if (!encoded.isNullOrBlank()) {
                    draftPreparedVideo = null
                    draftPhotoBase64 = encoded
                } else {
                    statusNotice = "Could not prepare snapped photo."
                }
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraSnapLauncher.launch(null)
        } else {
            statusNotice = "Camera permission is required to snap a photo."
        }
    }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                encodingLabel = "Preparing photo…"
                isEncodingMedia = true
                statusNotice = null
                val encoded = encodeImageUriToBase64Jpeg(
                    context = context,
                    uri = uri,
                    squareCrop = false,
                    maxBase64Chars = 440_000
                )
                isEncodingMedia = false
                if (!encoded.isNullOrBlank()) {
                    draftPreparedVideo = null
                    draftPhotoBase64 = encoded
                } else {
                    statusNotice = "Could not load selected picture."
                }
            }
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                encodingLabel = "Preparing short video clip (max 15s)…"
                isEncodingMedia = true
                statusNotice = null
                val result = ReelVideoHelper.prepareStoryVideoForUpload(context, uri)
                isEncodingMedia = false
                result.onSuccess { prepared ->
                    draftPhotoBase64 = ""
                    draftPreparedVideo = prepared
                }.onFailure { err ->
                    statusNotice = err.message ?: "Could not prepare selected video clip."
                }
            }
        }
    }

    fun launchCameraSnap() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            cameraSnapLauncher.launch(null)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val localView = LocalView.current
    SideEffect {
        var parent = localView.parent
        while (parent != null) {
            if (parent is DialogWindowProvider) {
                @Suppress("DEPRECATION")
                parent.window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
                break
            }
            parent = parent.parent
        }
    }

    val scrollState = rememberScrollState()
    val textFieldBringIntoView = remember { BringIntoViewRequester() }
    var isTextFieldFocused by remember { mutableStateOf(false) }
    val isKeyboardOpen = WindowInsets.ime.getBottom(density) > 0

    LaunchedEffect(isKeyboardOpen, isTextFieldFocused) {
        if (isKeyboardOpen && isTextFieldFocused) {
            delay(100)
            textFieldBringIntoView.bringIntoView()
        }
    }

    val showReelTab = reelCreateConfig != null || onOpenNewReel != null

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(scrollState)
                .padding(horizontal = 18.dp)
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = when {
                    isReelMode -> "Create Reel"
                    isStoryMode -> "Create Story"
                    else -> "Create Post"
                },
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 22.sp,
                    letterSpacing = (-0.2).sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    if (!isReelPreparing) {
                        flushActiveDraftNow()
                        onDismiss()
                    }
                },
                enabled = !isReelPreparing,
                modifier = Modifier.testTag("quick_create_close_button")
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close quick create sheet",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        // Top Mode Switcher: Post | Story | (optional) Reel — switches in-place in the same window
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("create_hub_top_switcher")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ModeSegmentButton(
                    icon = Icons.Rounded.EditNote,
                    label = if (showReelTab) "Post" else "Add Post",
                    selected = !isStoryMode && !isReelMode,
                    accentColor = MaterialTheme.colorScheme.primary,
                    enabled = !isReelPreparing,
                    onClick = { switchCreateMode(QuickCreateMode.POST) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_create_mode_post")
                )
                ModeSegmentButton(
                    icon = Icons.Rounded.AutoAwesome,
                    label = if (showReelTab) "Story" else "Add Story (24h)",
                    selected = isStoryMode,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    enabled = !isReelPreparing,
                    onClick = { switchCreateMode(QuickCreateMode.STORY) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_create_mode_story")
                )
                if (showReelTab) {
                    ModeSegmentButton(
                        icon = Icons.Rounded.VideoLibrary,
                        label = "Reel",
                        selected = isReelMode,
                        accentColor = MaterialTheme.colorScheme.primary,
                        enabled = !isReelPreparing,
                        onClick = {
                            if (reelCreateConfig != null) {
                                switchCreateMode(QuickCreateMode.REEL)
                            } else {
                                flushActiveDraftNow()
                                onOpenNewReel?.invoke()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_create_mode_reel")
                    )
                }
            }
        }

        if (isReelMode && reelCreateConfig != null) {
            CreateReelInlineBody(
                postedTodayCount = reelCreateConfig.postedTodayCount,
                dailyLimit = reelCreateConfig.dailyLimit,
                tierLabel = reelCreateConfig.tierLabel,
                isPreparingMedia = reelCreateConfig.isPreparingMedia,
                onRecordReel = reelCreateConfig.onRecordReel,
                onUploadVideoReel = reelCreateConfig.onUploadVideoReel,
                onCreatePhotoReel = reelCreateConfig.onCreatePhotoReel,
                onOpenUpgrade = reelCreateConfig.onOpenUpgrade,
                modifier = Modifier.padding(top = 2.dp, bottom = 6.dp)
            )
        } else {
        // Auto-saved Draft Status Pill with 1-tap Discard
        val hasCurrentDraftContent = postText.isNotBlank() || draftPhotoBase64.isNotBlank() || draftPreparedVideo != null
        if (hasCurrentDraftContent) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SafetyEmerald.copy(alpha = 0.11f),
                border = BorderStroke(1.dp, SafetyEmerald.copy(alpha = 0.34f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_create_draft_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Save,
                            contentDescription = "Draft auto-saved",
                            tint = SafetyEmerald,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (wasDraftRestored) {
                                "Draft restored · auto-saved if interrupted"
                            } else {
                                "Draft auto-saved"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = SafetyEmerald,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        onClick = {
                            postText = ""
                            draftPhotoBase64 = ""
                            draftPreparedVideo = null
                            wasDraftRestored = false
                            if (isStoryMode) {
                                selectedStoryBg = StoryBackgroundStyle.SUNSET
                                overlayXFraction = 0.5f
                                overlayYFraction = 0.5f
                                overlayTextSizeSp = 22f
                                overlayTextColorIndex = 0
                                overlayBackdropMode = 1
                                DraftStoragePrefs.clearStoryDraft(context)
                            } else {
                                selectedPostBgHex = ""
                                selectedPostTextHex = ""
                                boostToTop = false
                                DraftStoragePrefs.clearPostDraft(context)
                            }
                            statusNotice = "Draft discarded."
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = LiveCoral.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.38f)),
                        modifier = Modifier
                            .heightIn(min = 30.dp)
                            .testTag("quick_create_discard_draft_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Discard draft",
                                tint = LiveCoral,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Discard",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = LiveCoral
                            )
                        }
                    }
                }
            }
        }

        // Weekly Story Quota + Audience Privacy Banner
        if (isStoryMode) {
            val quotaColor = when {
                isPaidOrStaff -> SafetyEmerald
                storyLimitReached -> LiveCoral
                else -> MaterialTheme.colorScheme.primary
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = quotaColor.copy(alpha = 0.11f),
                border = BorderStroke(1.dp, quotaColor.copy(alpha = 0.38f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("story_weekly_quota_banner")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (storyLimitReached) Icons.Rounded.Lock else Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = quotaColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = when {
                                isPaidOrStaff -> "Unlimited 24h Stories included with your membership."
                                storyLimitReached -> "Weekly limit reached ($storiesUsedThisWeek / ${UserProfile.FREE_MAX_DISCOVERY_PHOTOS_PER_WEEK} used). Upgrade to VOX Pro for unlimited."
                                else -> "Free Member · $storiesRemainingThisWeek of ${UserProfile.FREE_MAX_DISCOVERY_PHOTOS_PER_WEEK} Stories left this week."
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = quotaColor
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isStoryFriendsOnly) Icons.Rounded.Group else Icons.Rounded.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isStoryFriendsOnly) {
                                "Privacy: Friends Only (change anytime in Settings)"
                            } else {
                                "Privacy: Public · Visible on Chats & Discovery (change in Settings)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Second row of Quick Post / Snap / Photo tabs removed; Snap, Photo, and Colors live inside the text box below.

        if (!statusNotice.isNullOrBlank()) {
            Text(
                text = statusNotice!!,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error
            )
        }

        // Story Background Style Picker & Live Preview (Text Story mode)
        if (isStoryMode && draftBitmap == null && draftPreparedVideo == null && !isEncodingMedia) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Background Color",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StoryBackgroundStyle.entries.forEach { style ->
                        val isChosen = selectedStoryBg == style
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(storyStyleBrush(style))
                                .then(
                                    if (isChosen) {
                                        Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    } else {
                                        Modifier.border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                                    }
                                )
                                .clickable { selectedStoryBg = style }
                                .testTag("story_bg_${style.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isChosen) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "${style.label} selected",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isKeyboardOpen) 84.dp else 142.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(storyStyleBrush(selectedStoryBg))
                        .padding(if (isKeyboardOpen) 12.dp else 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = postText.trim().ifBlank { "Your 24-hour Story preview…" },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 24.sp
                        ),
                        color = if (postText.isBlank()) Color.White.copy(alpha = 0.7f) else Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 4
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.28f),
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Text(
                            text = "24h Auto-Delete",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        val postBgColor = remember(isStoryMode, selectedPostBgHex) {
            if (isStoryMode) null else parsePostStyleColorOrNull(selectedPostBgHex)
        }
        val postTextColor = remember(isStoryMode, selectedPostTextHex, postBgColor) {
            if (isStoryMode) null
            else parsePostStyleColorOrNull(selectedPostTextHex) ?: postBgColor?.let { contrastTextColorForBg(it) }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = postBgColor ?: MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.44f),
            border = if (isTextFieldFocused) {
                BorderStroke(1.25.dp, if (isStoryMode) LiveCoral else MaterialTheme.colorScheme.primary)
            } else {
                null
            },
            modifier = Modifier
                .fillMaxWidth()
                .bringIntoViewRequester(textFieldBringIntoView)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = postText,
                    onValueChange = { postText = it.take(if (isStoryMode) 880 else 940) },
                    placeholder = {
                        Text(
                            text = when {
                                isStoryMode && draftPreparedVideo != null -> "Add optional text over your video clip…"
                                isStoryMode && draftPhotoBase64.isNotBlank() -> "Add optional text over your photo…"
                                isStoryMode -> "Write something for your 24h Story…"
                                draftPhotoBase64.isNotBlank() -> "Add a caption for your photo…"
                                else -> "What's happening?"
                            },
                            color = (postTextColor ?: MaterialTheme.colorScheme.onSurfaceVariant).copy(alpha = 0.65f)
                        )
                    },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedTextColor = postTextColor ?: MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = postTextColor ?: MaterialTheme.colorScheme.onSurface,
                        cursorColor = postTextColor ?: MaterialTheme.colorScheme.primary,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focusState ->
                            isTextFieldFocused = focusState.isFocused
                            if (focusState.isFocused) {
                                scope.launch {
                                    delay(140)
                                    textFieldBringIntoView.bringIntoView()
                                }
                            }
                        }
                        .testTag("quick_create_text_input")
                )

                // Compact action pills embedded inside the bottom of the composer box
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ComposerInlineActionPill(
                        icon = Icons.Rounded.PhotoCamera,
                        label = "Snap",
                        selected = false,
                        onClick = ::launchCameraSnap,
                        modifier = Modifier.testTag("quick_mode_snap_button")
                    )
                    ComposerInlineActionPill(
                        icon = Icons.Rounded.AddPhotoAlternate,
                        label = "Photo",
                        selected = draftPhotoBase64.isNotBlank() && draftPreparedVideo == null,
                        onClick = {
                            galleryPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("quick_mode_picture_button")
                    )
                    if (!isStoryMode) {
                        ComposerInlineActionPill(
                            icon = Icons.Rounded.Palette,
                            label = "Colors",
                            selected = showPostColorsRow || selectedPostBgHex.isNotBlank(),
                            onClick = { showPostColorsRow = !showPostColorsRow },
                            modifier = Modifier.testTag("quick_mode_colors_button")
                        )
                    } else {
                        ComposerInlineActionPill(
                            icon = Icons.Rounded.Videocam,
                            label = "Video",
                            selected = draftPreparedVideo != null,
                            onClick = {
                                videoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            modifier = Modifier.testTag("quick_mode_story_video_button")
                        )
                    }
                }
            }
        }

        // Single-row unclipped Color Swatches bar (Post mode only)
        if (!isStoryMode && showPostColorsRow) {
            QuickCreateColorsRow(
                selectedBgHex = selectedPostBgHex,
                onSelectBgHex = { hex ->
                    selectedPostBgHex = hex
                    selectedPostTextHex = ""
                }
            )
        }

        if (isEncodingMedia) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = encodingLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else if (draftBitmap != null || draftPreparedVideo != null) {
            val isInteractiveStorySnap = isStoryMode && draftBitmap != null && draftPreparedVideo == null
            if (isInteractiveStorySnap && draftBitmap != null) {
                val snapAspectRatio = remember(draftBitmap.width, draftBitmap.height) {
                    (draftBitmap.width.toFloat() / draftBitmap.height.toFloat().coerceAtLeast(1f))
                        .coerceIn(0.68f, 1.35f)
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(snapAspectRatio)
                            .heightIn(min = 210.dp, max = 350.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF0F172A))
                            .onSizeChanged { snapCanvasSize = it }
                            .pointerInput(postText.isNotBlank()) {
                                if (postText.isNotBlank()) {
                                    detectTransformGestures { _, _, zoom, _ ->
                                        if (zoom != 1f) {
                                            overlayTextSizeSp = (overlayTextSizeSp * zoom).coerceIn(14f, 44f)
                                        }
                                    }
                                }
                            }
                            .testTag("story_snap_editor_canvas")
                    ) {
                        Image(
                            bitmap = draftBitmap,
                            contentDescription = "Story snap preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Helper hint pill at top-left
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.56f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenWith,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (postText.isNotBlank()) "Drag text to move · Pinch/slide to resize" else "Type above to add movable text",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }

                        // Draggable, resizable, colorable text overlay
                        if (postText.isNotBlank()) {
                            val pillColor = when (overlayBackdropMode) {
                                1 -> Color.Black.copy(alpha = 0.58f)
                                2 -> Color.White.copy(alpha = 0.80f)
                                else -> Color.Transparent
                            }
                            val centerX = (overlayXFraction * snapCanvasSize.width).roundToInt()
                            val centerY = (overlayYFraction * snapCanvasSize.height).roundToInt()
                            val offsetX = (centerX - overlayTextBoxSize.width / 2)
                                .coerceIn(0, (snapCanvasSize.width - overlayTextBoxSize.width).coerceAtLeast(0))
                            val offsetY = (centerY - overlayTextBoxSize.height / 2)
                                .coerceIn(0, (snapCanvasSize.height - overlayTextBoxSize.height).coerceAtLeast(0))

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = pillColor,
                                modifier = Modifier
                                    .offset { IntOffset(offsetX, offsetY) }
                                    .onSizeChanged { overlayTextBoxSize = it }
                                    .pointerInput(snapCanvasSize) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            if (snapCanvasSize.width > 0 && snapCanvasSize.height > 0) {
                                                overlayXFraction = (overlayXFraction + dragAmount.x / snapCanvasSize.width.toFloat())
                                                    .coerceIn(0.08f, 0.92f)
                                                overlayYFraction = (overlayYFraction + dragAmount.y / snapCanvasSize.height.toFloat())
                                                    .coerceIn(0.10f, 0.90f)
                                            }
                                        }
                                    }
                                    .testTag("story_snap_draggable_text")
                            ) {
                                Text(
                                    text = postText.trim(),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = overlayTextSizeSp.sp,
                                        lineHeight = (overlayTextSizeSp * 1.2f).sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        shadow = if (overlayBackdropMode == 0) {
                                            Shadow(
                                                color = Color.Black.copy(alpha = 0.85f),
                                                offset = Offset(2f, 2f),
                                                blurRadius = 6f
                                            )
                                        } else {
                                            null
                                        }
                                    ),
                                    color = overlayTextColor,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        // Remove media button
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.65f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .size(40.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    draftPhotoBase64 = ""
                                    draftPreparedVideo = null
                                    overlayXFraction = 0.5f
                                    overlayYFraction = 0.5f
                                    overlayTextSizeSp = 22f
                                },
                                modifier = Modifier.testTag("quick_create_remove_photo")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove attached media",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Text Overlay Style Toolbar (Color swatches + Size slider + Backdrop mode + Center reset)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_snap_text_controls")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Color Swatches Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Color",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    itemsIndexed(overlayColorPalette) { idx, swatchColor ->
                                        val selected = overlayTextColorIndex == idx
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor)
                                                .border(
                                                    width = if (selected) 2.5.dp else 1.dp,
                                                    color = if (selected) LiveCoral else MaterialTheme.colorScheme.outline,
                                                    shape = CircleShape
                                                )
                                                .clickable { overlayTextColorIndex = idx }
                                                .testTag("story_text_color_$idx"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = "Selected text color",
                                                    tint = if (swatchColor == Color.White || swatchColor == Color(0xFFFACC15)) {
                                                        Color.Black
                                                    } else {
                                                        Color.White
                                                    },
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Text Size Slider + Backdrop Style + Reset Position
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FormatSize,
                                    contentDescription = "Text size",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Slider(
                                    value = overlayTextSizeSp,
                                    onValueChange = { overlayTextSizeSp = it },
                                    valueRange = 14f..44f,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("story_text_size_slider")
                                )
                                Text(
                                    text = "${overlayTextSizeSp.roundToInt()}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    onClick = { overlayBackdropMode = (overlayBackdropMode + 1) % 3 },
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.testTag("story_text_backdrop_toggle")
                                ) {
                                    Text(
                                        text = when (overlayBackdropMode) {
                                            0 -> "Shadow"
                                            1 -> "Dark Box"
                                            else -> "Light Box"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        overlayXFraction = 0.5f
                                        overlayYFraction = 0.5f
                                        overlayTextSizeSp = 22f
                                    },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("story_text_reset_position")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Center text",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 150.dp, max = 230.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF0F172A))
                ) {
                    if (draftBitmap != null) {
                        Image(
                            bitmap = draftBitmap,
                            contentDescription = if (draftPreparedVideo != null) "Story video preview" else "Photo preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    if (draftPreparedVideo != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Videocam,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Video Clip · ${draftPreparedVideo!!.durationSec}s",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                    if (isStoryMode && postText.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Black.copy(alpha = 0.58f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(10.dp)
                        ) {
                            Text(
                                text = postText.trim(),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                maxLines = 2,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(40.dp)
                    ) {
                        IconButton(
                            onClick = {
                                draftPhotoBase64 = ""
                                draftPreparedVideo = null
                            },
                            modifier = Modifier.testTag("quick_create_remove_photo")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove attached media",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Boost to Top of Discovery Toggle (Post mode only)
        if (!isStoryMode) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (boostToTop) ModAmber.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (boostToTop) ModAmber.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { boostToTop = !boostToTop }
                    .testTag("quick_create_boost_row")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (boostToTop) ModAmber.copy(alpha = 0.18f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.RocketLaunch,
                                contentDescription = "Boost to top of Discovery",
                                tint = if (boostToTop) ModAmber else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Boost to Top",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (boostToTop) ModAmber else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Pin in Discover for 24h · 5 pts / \$5",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = boostToTop,
                        onCheckedChange = { boostToTop = it },
                        modifier = Modifier.testTag("quick_create_boost_switch")
                    )
                }
            }
        }
        }
        }

        // Pinned primary submit bar — always stays visible directly above the keyboard in Post & Story modes
        if (!isReelMode) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
        Button(
            onClick = {
                if (isStoryMode) {
                    if (storyLimitReached) {
                        UsageQuotaManager.recordAndPromptLimitHit(
                            limitType = UsageLimitType.STORIES_WEEKLY,
                            context = context,
                            showPopup = true,
                            customUsed = UserProfile.FREE_MAX_DISCOVERY_PHOTOS_PER_WEEK.toLong(),
                            customLimit = UserProfile.FREE_MAX_DISCOVERY_PHOTOS_PER_WEEK.toLong()
                        )
                        onDismiss()
                    } else if (draftPhotoBase64.isNotBlank() && draftPreparedVideo == null && postText.isNotBlank()) {
                        val previewWidthDp = if (snapCanvasSize.width > 0) {
                            with(density) { snapCanvasSize.width.toDp().value }.coerceAtLeast(180f)
                        } else {
                            320f
                        }
                        val previewAspect = if (snapCanvasSize.width > 0 && snapCanvasSize.height > 0) {
                            snapCanvasSize.width.toFloat() / snapCanvasSize.height.toFloat()
                        } else {
                            null
                        }
                        scope.launch {
                            encodingLabel = "Applying text to snap…"
                            isEncodingMedia = true
                            val bakedBase64 = bakeStoryOverlayTextOntoBase64(
                                sourceBase64 = draftPhotoBase64,
                                overlayText = postText.trim(),
                                xFraction = overlayXFraction,
                                yFraction = overlayYFraction,
                                textSizeSp = overlayTextSizeSp,
                                previewWidthDp = previewWidthDp,
                                previewAspectRatio = previewAspect,
                                textColorArgb = overlayTextColor.toArgb(),
                                backdropMode = overlayBackdropMode
                            )
                            isEncodingMedia = false
                            if (!bakedBase64.isNullOrBlank()) {
                                onCreateStory(
                                    "",
                                    bakedBase64,
                                    selectedStoryBg.id,
                                    null
                                ) {
                                    justPublishedMode = QuickCreateMode.STORY
                                    DraftStoragePrefs.clearStoryDraft(context)
                                    onDismiss()
                                }
                            } else {
                                onCreateStory(
                                    postText,
                                    draftPhotoBase64,
                                    selectedStoryBg.id,
                                    null
                                ) {
                                    justPublishedMode = QuickCreateMode.STORY
                                    DraftStoragePrefs.clearStoryDraft(context)
                                    onDismiss()
                                }
                            }
                        }
                    } else {
                        onCreateStory(
                            postText,
                            draftPhotoBase64,
                            selectedStoryBg.id,
                            draftPreparedVideo
                        ) {
                            justPublishedMode = QuickCreateMode.STORY
                            DraftStoragePrefs.clearStoryDraft(context)
                            onDismiss()
                        }
                    }
                } else {
                    onCreatePost(
                        ProfilePost.encodeStyledPostText(
                            bodyText = postText,
                            bgColorHex = selectedPostBgHex,
                            textColorHex = selectedPostTextHex
                        ),
                        draftPhotoBase64,
                        false,
                        boostToTop,
                        {
                            flushActiveDraftNow()
                            onDismiss()
                            onInsufficientPointsForBoost()
                        },
                        {
                            justPublishedMode = QuickCreateMode.POST
                            DraftStoragePrefs.clearPostDraft(context)
                            onDismiss()
                        }
                    )
                }
            },
            enabled = !isPublishingPost && !isEncodingMedia &&
                (storyLimitReached || postText.isNotBlank() || draftPhotoBase64.isNotBlank() || draftPreparedVideo != null),
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isStoryMode) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                contentColor = if (isStoryMode) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("quick_create_publish_button")
        ) {
            if (isPublishingPost) {
                CircularProgressIndicator(
                    color = if (isStoryMode) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Icon(
                    imageVector = when {
                        storyLimitReached -> Icons.Rounded.Lock
                        isStoryMode -> Icons.Rounded.AutoAwesome
                        else -> Icons.AutoMirrored.Rounded.Send
                    },
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = when {
                    storyLimitReached -> "Weekly Limit (3/3) · Upgrade to VOX Pro"
                    isStoryMode && draftPreparedVideo != null -> "Share Video Story (24h)"
                    isStoryMode -> "Share 24h Story"
                    boostToTop -> "Post & Boost (5 pts)"
                    else -> "Post"
                },
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            )
        }
        }
        }
    }
}

@Composable
private fun ModeSegmentButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val selectedContentColor = accentColor.contrastingForeground()
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(999.dp),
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
                tint = if (selected) selectedContentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = if (selected) selectedContentColor else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ComposerInlineActionPill(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (selected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
            } else {
                MaterialTheme.colorScheme.surface
            },
            border = BorderStroke(
                width = 1.dp,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                }
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp
                    ),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun QuickCreateColorsRow(
    selectedBgHex: String,
    onSelectBgHex: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val swatches = remember { ProfilePost.POST_BG_COLOR_PRESETS.take(7) }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.44f),
        modifier = modifier
            .fillMaxWidth()
            .testTag("post_color_style_picker")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Colors",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false
            )
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                swatches.forEachIndexed { idx, (hex, label) ->
                    val isSelected = selectedBgHex.equals(hex, ignoreCase = true)
                    val swatchColor = parsePostStyleColorOrNull(hex)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .clickable { onSelectBgHex(hex) }
                            .testTag("post_bg_color_$idx")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(swatchColor ?: MaterialTheme.colorScheme.surface)
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        swatchColor == null -> MaterialTheme.colorScheme.outlineVariant
                                        else -> Color.White.copy(alpha = 0.35f)
                                    },
                                    shape = CircleShape
                                )
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "$label background selected",
                                    tint = swatchColor?.let { contrastTextColorForBg(it) }
                                        ?: MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private suspend fun bakeStoryOverlayTextOntoBase64(
    sourceBase64: String,
    overlayText: String,
    xFraction: Float,
    yFraction: Float,
    textSizeSp: Float,
    previewWidthDp: Float,
    previewAspectRatio: Float?,
    textColorArgb: Int,
    backdropMode: Int
): String? = withContext(Dispatchers.Default) {
    try {
        val bytes = Base64.decode(sourceBase64, Base64.DEFAULT)
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withContext null

        // Match preview center-crop aspect ratio so dragged coordinates land identically on the baked snap
        val cropped = if (previewAspectRatio != null && previewAspectRatio > 0.2f && decoded.width > 0 && decoded.height > 0) {
            val srcRatio = decoded.width.toFloat() / decoded.height.toFloat()
            if (kotlin.math.abs(srcRatio - previewAspectRatio) > 0.02f) {
                val (cropW, cropH) = if (srcRatio > previewAspectRatio) {
                    val w = (decoded.height * previewAspectRatio).roundToInt().coerceIn(1, decoded.width)
                    w to decoded.height
                } else {
                    val h = (decoded.width / previewAspectRatio).roundToInt().coerceIn(1, decoded.height)
                    decoded.width to h
                }
                val startX = ((decoded.width - cropW) / 2).coerceAtLeast(0)
                val startY = ((decoded.height - cropH) / 2).coerceAtLeast(0)
                Bitmap.createBitmap(decoded, startX, startY, cropW, cropH)
            } else {
                decoded
            }
        } else {
            decoded
        }

        val mutable = cropped.copy(Bitmap.Config.ARGB_8888, true)
        if (cropped !== decoded) cropped.recycle()
        decoded.recycle()

        val canvas = AndroidCanvas(mutable)
        val w = mutable.width.toFloat()
        val h = mutable.height.toFloat()
        val scalePerDp = w / previewWidthDp.coerceAtLeast(180f)
        val textSizePx = (textSizeSp * scalePerDp).coerceIn(18f, w * 0.22f)

        val textPaint = TextPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = textColorArgb
            textSize = textSizePx
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            if (backdropMode == 0) {
                setShadowLayer(
                    (textSizePx * 0.14f).coerceAtLeast(3f),
                    (textSizePx * 0.06f).coerceAtLeast(1.5f),
                    (textSizePx * 0.06f).coerceAtLeast(1.5f),
                    android.graphics.Color.argb(220, 0, 0, 0)
                )
            }
        }

        val maxTextWidth = (w * 0.86f).roundToInt().coerceAtLeast(100)
        val layout = StaticLayout.Builder
            .obtain(overlayText, 0, overlayText.length, textPaint, maxTextWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(0f, 1.15f)
            .setIncludePad(false)
            .build()

        var actualMaxLineWidth = 0f
        for (i in 0 until layout.lineCount) {
            actualMaxLineWidth = maxOf(actualMaxLineWidth, layout.getLineWidth(i))
        }
        val contentWidth = actualMaxLineWidth.coerceIn(1f, maxTextWidth.toFloat())
        val contentHeight = layout.height.toFloat()
        val padH = 12f * scalePerDp
        val padV = 6f * scalePerDp

        val boxWidth = contentWidth + padH * 2f
        val boxHeight = contentHeight + padV * 2f
        val centerX = (xFraction * w).coerceIn(boxWidth / 2f, (w - boxWidth / 2f).coerceAtLeast(boxWidth / 2f))
        val centerY = (yFraction * h).coerceIn(boxHeight / 2f, (h - boxHeight / 2f).coerceAtLeast(boxHeight / 2f))

        if (backdropMode == 1 || backdropMode == 2) {
            val bgPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                color = if (backdropMode == 1) {
                    android.graphics.Color.argb(150, 0, 0, 0)
                } else {
                    android.graphics.Color.argb(205, 255, 255, 255)
                }
                style = AndroidPaint.Style.FILL
            }
            val rect = RectF(
                centerX - boxWidth / 2f,
                centerY - boxHeight / 2f,
                centerX + boxWidth / 2f,
                centerY + boxHeight / 2f
            )
            val cornerRadius = 12f * scalePerDp
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, bgPaint)
        }

        canvas.save()
        canvas.translate(centerX - maxTextWidth / 2f, centerY - contentHeight / 2f)
        layout.draw(canvas)
        canvas.restore()

        val encoded = encodeBitmapToBase64Jpeg(mutable, maxBase64Chars = 440_000)
        mutable.recycle()
        encoded
    } catch (_: Exception) {
        null
    }
}
