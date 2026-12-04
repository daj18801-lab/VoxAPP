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

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("report_content_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Rounded.Flag,
                contentDescription = "Report $contentTypeLabel",
                tint = LiveCoral
            )
        },
        title = {
            Text(
                text = "Report $contentTypeLabel",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "By $targetAuthorName · Choose a reason below to alert moderators immediately.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (contentPreview.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = contentPreview,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ReportCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) },
                            modifier = Modifier.testTag("report_category_${cat.name}")
                        )
                    }
                }
                OutlinedTextField(
                    value = extraDetails,
                    onValueChange = { extraDetails = it.take(240) },
                    label = { Text("Extra details (optional)") },
                    placeholder = { Text("Add context if helpful…") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_content_details_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(category, extraDetails.trim()) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = LiveCoral,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("submit_content_report_button")
            ) {
                Text("Submit Report")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_content_report_button")
            ) {
                Text("Cancel")
            }
        }
    )
}
