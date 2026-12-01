package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.VoiceCyan
import io.livekit.android.room.Room

/**
 * Chatroom-style expandable LIVE STAGE bar for Private & Group DMs.
 * Shows an expand/collapse arrow at the top of the DM whenever you or any peer is
 * broadcasting live video, allowing each participant to toggle viewing their own or
 * a peer's compact preview window (tap name to preview, double-tap to float).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DmLiveStageSection(
    liveKitRoom: Room,
    videoStreamEntries: List<RoomVideoStreamEntry>,
    miniPreviewUserId: String?,
    floatingCameraUserId: String?,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleMiniVideoUser: (RoomVideoStreamEntry) -> Unit,
    onPopOutFloatingVideo: (String) -> Unit,
    onCloseMiniVideo: () -> Unit,
    onFlipCamera: () -> Unit,
    modifier: Modifier = Modifier
) {
    val miniPreviewEntry = remember(videoStreamEntries, miniPreviewUserId) {
        videoStreamEntries.firstOrNull { it.userId == miniPreviewUserId }
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.testTag("dm_live_stage_section")
    ) {
        val isShowingMiniPreview = miniPreviewEntry != null && miniPreviewEntry.userId != floatingCameraUserId
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 30.dp)
                    .clickable(onClick = onToggleExpand)
                    .testTag("dm_live_stage_header"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "LIVE STAGE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = VoiceCyan
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = LiveCoral.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Videocam,
                                contentDescription = "Users on camera",
                                tint = LiveCoral,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${videoStreamEntries.size} ON CAM",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = LiveCoral
                            )
                        }
                    }
                    if (floatingCameraUserId != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = VoiceCyan.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, VoiceCyan.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "Floating",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = VoiceCyan,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse live stage" else "Expand live stage",
                    tint = VoiceCyan,
                    modifier = Modifier
                        .size(22.dp)
                        .testTag("dm_live_stage_arrow")
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (!isShowingMiniPreview) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Videocam,
                                    contentDescription = null,
                                    tint = LiveCoral,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "ON VIDEO",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = LiveCoral
                                )
                            }
                            Text(
                                text = "Tap name to preview · 2× tap to float",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(vertical = 1.dp)
                    ) {
                        items(videoStreamEntries, key = { "dm_cam_${it.userId}" }) { entry ->
                            val isMiniOpen = entry.userId == miniPreviewUserId && entry.userId != floatingCameraUserId
                            val isFloating = entry.userId == floatingCameraUserId
                            val isViewing = isMiniOpen || isFloating
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = when {
                                    isMiniOpen -> LiveCoral.copy(alpha = 0.22f)
                                    isFloating -> VoiceCyan.copy(alpha = 0.18f)
                                    else -> MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    width = if (isViewing) 1.5.dp else 1.dp,
                                    color = when {
                                        isMiniOpen -> LiveCoral
                                        isFloating -> VoiceCyan
                                        else -> LiveCoral.copy(alpha = 0.48f)
                                    }
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .combinedClickable(
                                        onClick = { onToggleMiniVideoUser(entry) },
                                        onDoubleClick = { onPopOutFloatingVideo(entry.userId) }
                                    )
                                    .testTag("dm_stage_video_user_${entry.userId}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(if (isFloating) VoiceCyan else LiveCoral)
                                    )
                                    Icon(
                                        imageVector = if (isViewing) {
                                            Icons.Rounded.VisibilityOff
                                        } else {
                                            Icons.Rounded.Visibility
                                        },
                                        contentDescription = null,
                                        tint = if (isFloating) VoiceCyan else LiveCoral,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = if (entry.isSelf) "${entry.displayName} (You)" else entry.displayName,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val actionHint = when {
                                        isFloating -> "Floating"
                                        isMiniOpen -> "Hide"
                                        entry.isSelf -> "Preview"
                                        else -> "Watch"
                                    }
                                    Text(
                                        text = "· $actionHint",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isFloating) VoiceCyan else LiveCoral
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = isShowingMiniPreview,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        if (miniPreviewEntry != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 5.dp, bottom = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                MiniStageCameraPreview(
                                    entry = miniPreviewEntry,
                                    liveKitRoom = liveKitRoom,
                                    liveAmplitude = 0.45f,
                                    onDoubleTapPopOut = { onPopOutFloatingVideo(miniPreviewEntry.userId) },
                                    onFlipCamera = onFlipCamera,
                                    onClose = onCloseMiniVideo,
                                    previewWidth = 136.dp,
                                    previewHeight = 94.dp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
