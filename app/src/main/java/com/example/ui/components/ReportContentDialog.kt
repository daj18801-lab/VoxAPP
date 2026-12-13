package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PostComment
import com.example.data.ProfilePost
import com.example.data.ReportCategory
import com.example.ui.theme.LiveCoral

data class ReportContentTarget(
    val post: ProfilePost,
    val contentTypeLabel: String,
    val comment: PostComment? = null
) {
    val targetAuthorName: String
        get() = (comment?.authorName ?: post.authorName).ifBlank { "Member" }

    val contentPreview: String
        get() = when {
            comment != null -> comment.text.trim().take(120)
            post.isStory() -> post.storyDisplayText().trim().take(120)
                .ifBlank { if (post.isVideoStory()) "Video Story" else "Photo Story" }
            post.text.isNotBlank() -> post.text.trim().take(120)
            post.imageBase64.isNotBlank() -> "Photo post"
            else -> ""
        }
}

fun ReportCategory.shortLabel(): String = when (this) {
    ReportCategory.HARASSMENT -> "Harassment"
    ReportCategory.HATE_SPEECH -> "Hate Speech"
    ReportCategory.SPAM_SCAM -> "Spam / Scam"
    ReportCategory.INAPPROPRIATE_MEDIA -> "Media / Audio"
    ReportCategory.IMPERSONATION -> "Impersonation"
    ReportCategory.OTHER -> "Other Issue"
}

fun ReportCategory.categoryIcon(): ImageVector = when (this) {
    ReportCategory.HARASSMENT -> Icons.Rounded.ReportProblem
    ReportCategory.HATE_SPEECH -> Icons.Rounded.Gavel
    ReportCategory.SPAM_SCAM -> Icons.Rounded.Block
    ReportCategory.INAPPROPRIATE_MEDIA -> Icons.Rounded.VideocamOff
    ReportCategory.IMPERSONATION -> Icons.Rounded.PersonOff
    ReportCategory.OTHER -> Icons.Rounded.Flag
}

/**
 * Compact 2-column × 3-row category picker so every report reason is immediately visible
 * and tappable without horizontal scrolling or ragged chip wrapping.
 */
@Composable
fun ReportCategoryCompactGrid(
    selectedCategory: ReportCategory,
    onSelectCategory: (ReportCategory) -> Unit,
    testTagPrefix: String = "report_category",
    modifier: Modifier = Modifier
) {
    val rows = remember { ReportCategory.entries.chunked(2) }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                rowItems.forEach { cat ->
                    val selected = selectedCategory == cat
                    Surface(
                        onClick = { onSelectCategory(cat) },
                        shape = RoundedCornerShape(9.dp),
                        color = if (selected) {
                            LiveCoral.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            width = if (selected) 1.25.dp else 1.dp,
                            color = if (selected) {
                                LiveCoral
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 36.dp)
                            .testTag("${testTagPrefix}_${cat.name}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (selected) Icons.Rounded.Check else cat.categoryIcon(),
                                contentDescription = null,
                                tint = if (selected) LiveCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = cat.shortLabel(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) LiveCoral else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun ReportContentDialog(
    contentTypeLabel: String,
    targetAuthorName: String,
    contentPreview: String = "",
    onDismiss: () -> Unit,
    onSubmit: (category: ReportCategory, extraDetails: String) -> Unit
) {
    val defaultCategory = remember(contentTypeLabel) {
        if (contentTypeLabel.equals("Picture", ignoreCase = true) ||
            contentTypeLabel.equals("Story", ignoreCase = true) ||
            contentTypeLabel.equals("Reel", ignoreCase = true)
        ) {
            ReportCategory.INAPPROPRIATE_MEDIA
        } else {
            ReportCategory.HARASSMENT
        }
    }
    var category by remember(contentTypeLabel) { mutableStateOf(defaultCategory) }
    var extraDetails by remember { mutableStateOf("") }

    VoxCompactDialog(
        onDismissRequest = onDismiss,
        maxWidth = 312.dp,
        widthFraction = 0.84f,
        accentBorderColor = LiveCoral,
        modifier = Modifier.testTag("report_content_dialog")
    ) {
        VoxCompactDialogHeader(
            title = "Report $contentTypeLabel",
            subtitle = "By $targetAuthorName",
            icon = Icons.Rounded.Flag,
            accentColor = LiveCoral,
            onDismiss = onDismiss
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (contentPreview.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "\"$contentPreview\"",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }
            ReportCategoryCompactGrid(
                selectedCategory = category,
                onSelectCategory = { category = it },
                testTagPrefix = "report_category"
            )
            OutlinedTextField(
                value = extraDetails,
                onValueChange = { extraDetails = it.take(240) },
                label = { Text("Details (optional)", style = MaterialTheme.typography.labelSmall) },
                placeholder = { Text("Brief note…", style = MaterialTheme.typography.bodySmall) },
                textStyle = MaterialTheme.typography.bodySmall,
                minLines = 1,
                maxLines = 2,
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("report_content_details_input")
            )
        }

        VoxCompactDialogFooter(
            dismissLabel = "Cancel",
            dismissTestTag = "cancel_content_report_button",
            onDismiss = onDismiss,
            confirmLabel = "Submit",
            confirmContainerColor = LiveCoral,
            confirmContentColor = Color.White,
            confirmTestTag = "submit_content_report_button",
            onConfirm = { onSubmit(category, extraDetails.trim()) }
        )
    }
}
