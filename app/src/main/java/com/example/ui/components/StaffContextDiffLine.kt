package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatRoom
import com.example.data.DirectoryEntry
import com.example.data.SafetyReport
import com.example.data.UserProfile
import com.example.ui.theme.ModAmber

data class StaffContextDiffEntry(
    val fieldLabel: String,
    val previousValue: String,
    val currentValue: String,
    val changedAtMillis: Long = 0L,
    val editedAfterReport: Boolean = false
)

/**
 * Computes post-report profile & room context diffs (display name, bio, room title,
 * and room description/topic) so Staff can spot evasion edits immediately inside
 * inspection cards.
 */
fun buildStaffContextDiffs(
    report: SafetyReport? = null,
    reports: List<SafetyReport> = emptyList(),
    directoryEntry: DirectoryEntry? = null,
    userProfile: UserProfile? = null,
    room: ChatRoom? = null,
    hostedRooms: List<ChatRoom> = emptyList(),
    fallbackRecordedTargetName: String = ""
): List<StaffContextDiffEntry> {
    val allReports = buildList {
        if (report != null) add(report)
        addAll(reports)
    }.distinctBy { it.id.ifBlank { "${it.targetUserId}_${it.createdAt?.seconds}" } }

    val earliestReportMs = allReports
        .mapNotNull { it.createdAt?.toDate()?.time?.takeIf { t -> t > 0L } }
        .minOrNull() ?: 0L

    // Small tolerance window (15s) to absorb client/server clock skew right around report time
    fun isAfterReport(changedAtMs: Long): Boolean {
        if (changedAtMs <= 0L) return false
        if (earliestReportMs <= 0L) return true
        return changedAtMs >= (earliestReportMs - 15_000L)
    }

    val diffs = mutableListOf<StaffContextDiffEntry>()

    // 1. Display Name diff
    val liveName = directoryEntry?.effectiveDisplayName()?.trim()?.takeIf { it.isNotBlank() }
        ?: userProfile?.effectiveDisplayName()?.trim()?.takeIf { it.isNotBlank() }
        ?: ""
    val nameChangedAt = maxOf(
        directoryEntry?.displayNameChangedAtMillis ?: 0L,
        userProfile?.displayNameChangedAtMillis ?: 0L
    )
    val trackedPrevName = directoryEntry?.previousDisplayName?.trim()?.takeIf { it.isNotBlank() }
        ?: userProfile?.previousDisplayName?.trim()?.takeIf { it.isNotBlank() }
        ?: ""

    val reportRecordedName = (listOfNotNull(report?.targetName) +
        allReports.map { it.targetName } +
        listOf(fallbackRecordedTargetName))
        .map { it.trim() }
        .firstOrNull { recorded ->
            recorded.isNotBlank() &&
                liveName.isNotBlank() &&
                !recorded.equals(liveName, ignoreCase = true)
        }

    when {
        reportRecordedName != null -> {
            diffs += StaffContextDiffEntry(
                fieldLabel = "Display Name",
                previousValue = reportRecordedName,
                currentValue = liveName,
                changedAtMillis = nameChangedAt,
                editedAfterReport = true
            )
        }
        trackedPrevName.isNotBlank() &&
            liveName.isNotBlank() &&
            !trackedPrevName.equals(liveName, ignoreCase = true) &&
            isAfterReport(nameChangedAt) -> {
            diffs += StaffContextDiffEntry(
                fieldLabel = "Display Name",
                previousValue = trackedPrevName,
                currentValue = liveName,
                changedAtMillis = nameChangedAt,
                editedAfterReport = earliestReportMs > 0L && nameChangedAt >= (earliestReportMs - 15_000L)
            )
        }
    }

    // 2. Bio diff
    val liveBio = (directoryEntry?.effectiveBio() ?: userProfile?.bio.orEmpty()).trim()
    val bioChangedAt = maxOf(
        directoryEntry?.bioChangedAtMillis ?: 0L,
        userProfile?.bioChangedAtMillis ?: 0L
    )
    val trackedPrevBio = when {
        (directoryEntry?.bioChangedAtMillis ?: 0L) >= (userProfile?.bioChangedAtMillis ?: 0L) ->
            directoryEntry?.previousBio?.trim().orEmpty()
        else ->
            userProfile?.previousBio?.trim().orEmpty()
    }
    if (bioChangedAt > 0L &&
        !trackedPrevBio.equals(liveBio, ignoreCase = true) &&
        isAfterReport(bioChangedAt)
    ) {
        diffs += StaffContextDiffEntry(
            fieldLabel = "Bio",
            previousValue = trackedPrevBio.ifBlank { "(blank)" },
            currentValue = liveBio.ifBlank { "(cleared)" },
            changedAtMillis = bioChangedAt,
            editedAfterReport = earliestReportMs > 0L && bioChangedAt >= (earliestReportMs - 15_000L)
        )
    }

    // 3. Room Name & Room Description (topic) diffs
    val candidateRooms = buildList {
        if (room != null) add(room)
        addAll(hostedRooms)
    }.distinctBy { it.id }

    val primaryRoom = room ?: candidateRooms.firstOrNull { r ->
        allReports.any { it.roomId == r.id }
    }

    if (primaryRoom != null) {
        val matchingRoomReport = allReports.firstOrNull {
            it.roomId == primaryRoom.id &&
                !it.isGroupDmReport() &&
                !it.isBusinessDmReport() &&
                !it.roomTitle.startsWith("Private Chat:", ignoreCase = true)
        }
        val liveRoomTitle = primaryRoom.displayTitle().trim()
        val reportRoomTitle = matchingRoomReport?.roomTitle?.trim().orEmpty()
        val trackedPrevTitle = primaryRoom.previousTitle.trim()

        when {
            reportRoomTitle.isNotBlank() &&
                liveRoomTitle.isNotBlank() &&
                !reportRoomTitle.equals(liveRoomTitle, ignoreCase = true) -> {
                diffs += StaffContextDiffEntry(
                    fieldLabel = "Room Name",
                    previousValue = reportRoomTitle,
                    currentValue = liveRoomTitle,
                    changedAtMillis = primaryRoom.titleChangedAtMillis,
                    editedAfterReport = true
                )
            }
            trackedPrevTitle.isNotBlank() &&
                !trackedPrevTitle.equals(liveRoomTitle, ignoreCase = true) &&
                isAfterReport(primaryRoom.titleChangedAtMillis) -> {
                diffs += StaffContextDiffEntry(
                    fieldLabel = "Room Name",
                    previousValue = trackedPrevTitle,
                    currentValue = liveRoomTitle,
                    changedAtMillis = primaryRoom.titleChangedAtMillis,
                    editedAfterReport = earliestReportMs > 0L
                )
            }
        }
    }

    candidateRooms.forEach { candidate ->
        val prevTopic = candidate.previousTopic.trim()
        val liveTopic = candidate.topic.trim()
        if (candidate.topicChangedAtMillis > 0L &&
            !prevTopic.equals(liveTopic, ignoreCase = true) &&
            isAfterReport(candidate.topicChangedAtMillis)
        ) {
            val label = if (candidateRooms.size > 1 && candidate.displayTitle().isNotBlank()) {
                "Room Desc (${candidate.displayTitle().take(18)})"
            } else {
                "Room Description"
            }
            diffs += StaffContextDiffEntry(
                fieldLabel = label,
                previousValue = prevTopic.ifBlank { "(blank)" },
                currentValue = liveTopic.ifBlank { "(cleared)" },
                changedAtMillis = candidate.topicChangedAtMillis,
                editedAfterReport = earliestReportMs > 0L
            )
        }
    }

    return diffs
}

/**
 * Subtle one-tap expandable "Previously: [Old Name/Bio/Room Desc]" context diff line
 * displayed inside Staff inspection cards when a reported user edits their profile or room.
 */
@Composable
fun StaffContextDiffLine(
    diffs: List<StaffContextDiffEntry>,
    tagKey: String,
    modifier: Modifier = Modifier
) {
    if (diffs.isEmpty()) return
    var expanded by remember(tagKey, diffs.size) { mutableStateOf(false) }
    val primary = diffs.first()
    val summaryText = remember(diffs) {
        val prefix = if (primary.fieldLabel == "Display Name") {
            "Previously: ${primary.previousValue}"
        } else {
            "Previously (${primary.fieldLabel}): ${primary.previousValue}"
        }
        if (diffs.size > 1) {
            "$prefix · +${diffs.size - 1} more"
        } else {
            prefix
        }
    }

    Surface(
        shape = RoundedCornerShape(9.dp),
        color = ModAmber.copy(alpha = 0.10f),
        border = BorderStroke(0.8.dp, ModAmber.copy(alpha = 0.34f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .clickable { expanded = !expanded }
            .testTag("staff_context_diff_line_$tagKey")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = "Previous profile or room details",
                    tint = ModAmber,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontStyle = FontStyle.Italic
                    ),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Hide context diff" else "Inspect context diff",
                    tint = ModAmber,
                    modifier = Modifier.size(15.dp)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HorizontalDivider(color = ModAmber.copy(alpha = 0.25f))
                    diffs.forEach { entry ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = entry.fieldLabel.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.4.sp
                                    ),
                                    color = ModAmber
                                )
                                val timeTag = formatDiffRelativeTime(entry.changedAtMillis)
                                val suffix = buildString {
                                    if (timeTag.isNotBlank()) append(timeTag)
                                    if (entry.editedAfterReport) {
                                        if (isNotEmpty()) append(" · ")
                                        append("Post-report edit")
                                    }
                                }
                                if (suffix.isNotBlank()) {
                                    Text(
                                        text = suffix,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = "Previously: ${entry.previousValue}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Now: ${entry.currentValue}",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatDiffRelativeTime(changedAtMillis: Long): String {
    if (changedAtMillis <= 0L) return ""
    val diffMs = (System.currentTimeMillis() - changedAtMillis).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    val hours = mins / 60L
    val days = hours / 24L
    return when {
        mins < 1L -> "Just now"
        mins < 60L -> "${mins}m ago"
        hours < 24L -> "${hours}h ago"
        else -> "${days}d ago"
    }
}
