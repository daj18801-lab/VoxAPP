package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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

@OptIn(ExperimentalLayoutApi::class)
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
            contentTypeLabel.equals("Story", ignoreCase = true)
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
        maxWidth = 352.dp,
        accentBorderColor = LiveCoral,
        modifier = Modifier.testTag("report_content_dialog")
    ) {
        VoxCompactDialogHeader(
            title = "Report $contentTypeLabel",
            subtitle = "By $targetAuthorName · Alert moderators",
            icon = Icons.Rounded.Flag,
            accentColor = LiveCoral,
            onDismiss = onDismiss
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            if (contentPreview.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = contentPreview,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ReportCategory.entries.forEach { cat ->
                    val selected = category == cat
                    Surface(
                        onClick = { category = cat },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) LiveCoral.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = if (selected) 1.25.dp else 1.dp,
                            color = if (selected) LiveCoral else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier.testTag("report_category_${cat.name}")
                    ) {
                        Text(
                            text = cat.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) LiveCoral else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }
            OutlinedTextField(
                value = extraDetails,
                onValueChange = { extraDetails = it.take(240) },
                label = { Text("Extra details (optional)", style = MaterialTheme.typography.labelMedium) },
                placeholder = { Text("Add context if helpful…", style = MaterialTheme.typography.bodySmall) },
                textStyle = MaterialTheme.typography.bodySmall,
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("report_content_details_input")
            )
        }

        VoxCompactDialogFooter(
            dismissLabel = "Cancel",
            dismissTestTag = "cancel_content_report_button",
            onDismiss = onDismiss,
            confirmLabel = "Submit Report",
            confirmContainerColor = LiveCoral,
            confirmContentColor = Color.White,
            confirmTestTag = "submit_content_report_button",
            onConfirm = { onSubmit(category, extraDetails.trim()) }
        )
    }
}
