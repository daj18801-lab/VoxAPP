package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AgeFilterRange
import com.example.data.DirectoryEntry
import com.example.data.DmPolicy
import com.example.data.Friendship
import com.example.data.PresenceStatus
import com.example.data.StaffTier
import com.example.data.SupportTicketStatus
import com.example.data.UiState
import com.example.data.UserSex
import com.example.notifications.FriendCustomizationPrefs
import com.example.ui.components.DiscoveryPhotoGridRow
import com.example.ui.components.DiscoveryRecentPhotosQuotaCard
import com.example.ui.components.DiscoveryStoryCard
import com.example.ui.components.LocalMinutePackGiftController
import com.example.ui.components.MinutePackGiftTarget
import com.example.ui.components.PresenceStatusDot
import com.example.ui.components.ProfilePostCard
import com.example.ui.components.ReportContentTarget
import com.example.ui.components.SpeakingAvatarCircle
import com.example.ui.components.StaffTierBadge
import com.example.ui.components.TopBarSafetyShieldButton
import com.example.ui.components.VoxChatBlockRow
import com.example.ui.components.VoxChatBlockSectionHeader
import com.example.ui.components.formatStaffPrefixedUsername
import com.example.ui.components.usernameColor
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.PresenceOnlineGreen
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxInkPrimary
import com.example.ui.theme.VoxTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DiscoverUsersHeaderBar(
    data: DiscoverUsersData,
    actions: DiscoverUsersActions,
    uiState: DiscoverUsersUiState,
    derived: DiscoverUsersDerived
) {
    val vox = VoxTheme.colors

    Surface(
        color = vox.cardSurface,
        shadowElevation = if (vox.isDark) 0.dp else 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Minimal top header: "Discover" on left; only circular Search and Shield buttons on right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Discover",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 23.sp,
                        letterSpacing = (-0.3).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = {
                            uiState.searchOpen = !uiState.searchOpen
                            if (!uiState.searchOpen) uiState.searchQuery = ""
                        },
                        modifier = Modifier.testTag("discover_search_toggle")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (uiState.searchOpen) MaterialTheme.colorScheme.primary else vox.iconCircleContainer,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (uiState.searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                                    contentDescription = if (uiState.searchOpen) "Close search" else "Search discover",
                                    tint = if (uiState.searchOpen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }

                    TopBarSafetyShieldButton(
                        badgeCount = data.safetyBadgeCount,
                        onClick = actions.onOpenSafety,
                        circleSize = 36.dp,
                        iconSize = 18.dp
                    )
                }
            }

            // Expandable unified search field
            AnimatedVisibility(
                visible = uiState.searchOpen || uiState.searchQuery.isNotEmpty(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = { uiState.searchQuery = it.take(40) },
                    placeholder = { Text(stringResource(R.string.hint_search_discover)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search users",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { uiState.searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = vox.searchFieldSurface,
                        unfocusedContainerColor = vox.searchFieldSurface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = vox.searchFieldBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .padding(bottom = 10.dp)
                        .testTag("discover_search_input")
                )
            }

            HorizontalDivider(
                thickness = 0.75.dp,
                color = vox.cardBorder.copy(alpha = 0.5f)
            )
        }
    }
}

private data class BrowseDiscoverCategoryItem(
    val tabIndex: Int,
    val title: String,
    val count: Int?,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val testTag: String,
    val showAlertDot: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DiscoverBrowseCategoriesSheet(
    uiState: DiscoverUsersUiState,
    derived: DiscoverUsersDerived
) {
    val vox = VoxTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val categories = remember(
        derived.filteredPosts.size,
        derived.top10DiscoverReels.size,
        derived.discoveryStoryGroups.size,
        derived.unviewedDiscoveryStoriesCount,
        derived.suggestedFriends.size,
        derived.acceptedFriends.size,
        derived.incomingRequests.size,
        derived.browseUsers.size,
        derived.filteredRecentPhotoPosts.size
    ) {
        listOf(
            BrowseDiscoverCategoryItem(
                tabIndex = 2,
                title = "Posts",
                count = derived.filteredPosts.size,
                icon = Icons.Rounded.DynamicFeed,
                testTag = "discover_tab_2"
            ),
            BrowseDiscoverCategoryItem(
                tabIndex = 8,
                title = "Top Reels",
                count = derived.top10DiscoverReels.size,
                icon = Icons.Rounded.VideoLibrary,
                testTag = "discover_tab_top_reels"
            ),
            BrowseDiscoverCategoryItem(
                tabIndex = 7,
                title = "Stories",
                count = derived.discoveryStoryGroups.size,
                icon = Icons.Rounded.DonutLarge,
                testTag = "discover_tab_stories",
                showAlertDot = derived.unviewedDiscoveryStoriesCount > 0
            ),
            BrowseDiscoverCategoryItem(
                tabIndex = 3,
                title = "Suggested",
                count = derived.suggestedFriends.size,
                icon = Icons.Rounded.AutoAwesome,
                testTag = "discover_tab_3"
            ),
            BrowseDiscoverCategoryItem(
                tabIndex = 4,
                title = "Friends",
                count = derived.acceptedFriends.size,
                icon = Icons.Rounded.Group,
                testTag = "discover_tab_4",
                showAlertDot = derived.incomingRequests.isNotEmpty()
            ),
            BrowseDiscoverCategoryItem(
                tabIndex = 0,
                title = "People",
                count = derived.browseUsers.size,
                icon = Icons.Rounded.Person,
                testTag = "discover_tab_0"
            ),
            BrowseDiscoverCategoryItem(
                tabIndex = 1,
                title = "Recent Photos",
                count = derived.filteredRecentPhotoPosts.size,
                icon = Icons.Rounded.PhotoLibrary,
                testTag = "discover_tab_1"
            ),
            BrowseDiscoverCategoryItem(
                tabIndex = 6,
                title = "Top 10",
                count = null,
                icon = Icons.Rounded.EmojiEvents,
                testTag = "discover_tab_top10"
            )
        )
    }

    val currentCategoryTitle = categories.firstOrNull { it.tabIndex == uiState.selectedTab }?.title ?: "Posts"

    ModalBottomSheet(
        onDismissRequest = { uiState.showCategoriesMenu = false },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = vox.cardSurface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
            )
        },
        modifier = Modifier.testTag("discover_categories_drawer")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Sheet title + circular close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Browse Discover",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 21.sp,
                        letterSpacing = (-0.2).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { uiState.showCategoriesMenu = false },
                    modifier = Modifier.testTag("discover_browse_sheet_close")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = vox.iconCircleContainer,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close Browse Discover",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // 2-column grid of Discover categories (without Support)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                categories.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { item ->
                            val isSelected = uiState.selectedTab == item.tabIndex
                            Surface(
                                onClick = {
                                    if (item.tabIndex == 2) {
                                        uiState.postsFriendsOnly = false
                                        uiState.postsSexFilter = null
                                    }
                                    uiState.selectDiscoverTab(item.tabIndex)
                                    uiState.showCategoriesMenu = false
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = if (vox.isDark) 0.22f else 0.11f)
                                } else {
                                    if (vox.isDark) vox.subtleCardSurface else MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = if (isSelected) {
                                    BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                } else {
                                    BorderStroke(0.75.dp, vox.cardBorder.copy(alpha = 0.55f))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag(item.testTag)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        tint = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            fontSize = 13.5.sp
                                        ),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (item.showAlertDot && !isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(LiveCoral)
                                        )
                                    }
                                    if (item.count != null) {
                                        Text(
                                            text = "${item.count}",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontSize = 13.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            HorizontalDivider(
                thickness = 0.75.dp,
                color = vox.cardBorder.copy(alpha = 0.55f),
                modifier = Modifier.padding(top = 4.dp)
            )

            // Centered blue "Showing <Category>" confirmation pill
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Button(
                    onClick = { uiState.showCategoriesMenu = false },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("discover_browse_showing_pill")
                ) {
                    Text(
                        text = "Showing $currentCategoryTitle",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.discoverPeopleTabItems(
    data: DiscoverUsersData,
    actions: DiscoverUsersActions,
    uiState: DiscoverUsersUiState,
    derived: DiscoverUsersDerived,
    nowMillis: Long
) {
    item(key = "discover_people_filters") {
        val activePeopleFilterCount = listOf(
            uiState.peopleSexFilter != null,
            uiState.peopleAgeFilter != AgeFilterRange.ALL,
            uiState.peoplePresenceFilter != "ALL"
        ).count { it }
        DiscoverCollapsibleFilterSection(
            title = "Filter People (${derived.browseUsers.size})",
            activeFilterCount = activePeopleFilterCount,
            expanded = uiState.showPeopleFilters,
            onToggleExpanded = { uiState.showPeopleFilters = !uiState.showPeopleFilters },
            onClear = {
                uiState.peopleSexFilter = null
                uiState.peopleAgeFilter = AgeFilterRange.ALL
                uiState.peoplePresenceFilter = "ALL"
            },
            toggleTestTag = "discover_people_filters_toggle",
            clearTestTag = "discover_people_clear_filters"
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DiscoverChatStylePill(
                    label = "All",
                    selected = uiState.peoplePresenceFilter == "ALL" &&
                        uiState.peopleSexFilter == null &&
                        uiState.peopleAgeFilter == AgeFilterRange.ALL,
                    onClick = {
                        uiState.peoplePresenceFilter = "ALL"
                        uiState.peopleSexFilter = null
                        uiState.peopleAgeFilter = AgeFilterRange.ALL
                    },
                    modifier = Modifier.testTag("discover_people_filter_all")
                )
                DiscoverChatStylePill(
                    label = "Online",
                    selected = uiState.peoplePresenceFilter == "ONLINE",
                    onClick = {
                        uiState.peoplePresenceFilter = if (uiState.peoplePresenceFilter == "ONLINE") "ALL" else "ONLINE"
                    },
                    modifier = Modifier.testTag("discover_people_filter_online")
                )
                DiscoverChatStylePill(
                    label = "New",
                    selected = uiState.peoplePresenceFilter == "NEW",
                    onClick = {
                        uiState.peoplePresenceFilter = if (uiState.peoplePresenceFilter == "NEW") "ALL" else "NEW"
                    },
                    modifier = Modifier.testTag("discover_people_filter_new")
                )
                DiscoverChatStylePill(
                    label = "Offline",
                    selected = uiState.peoplePresenceFilter == "OFFLINE",
                    onClick = {
                        uiState.peoplePresenceFilter = if (uiState.peoplePresenceFilter == "OFFLINE") "ALL" else "OFFLINE"
                    },
                    modifier = Modifier.testTag("discover_people_filter_offline")
                )
                DiscoverChatStylePill(
                    label = "Male",
                    selected = uiState.peopleSexFilter == UserSex.MALE,
                    onClick = {
                        uiState.peopleSexFilter = if (uiState.peopleSexFilter == UserSex.MALE) null else UserSex.MALE
                    },
                    modifier = Modifier.testTag("discover_people_filter_male")
                )
                DiscoverChatStylePill(
                    label = "Female",
                    selected = uiState.peopleSexFilter == UserSex.FEMALE,
                    onClick = {
                        uiState.peopleSexFilter = if (uiState.peopleSexFilter == UserSex.FEMALE) null else UserSex.FEMALE
                    },
                    modifier = Modifier.testTag("discover_people_filter_female")
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AgeFilterRange.entries.forEach { range ->
                    DiscoverChatStylePill(
                        label = range.label,
                        selected = uiState.peopleAgeFilter == range,
                        onClick = { uiState.peopleAgeFilter = range },
                        modifier = Modifier.testTag("discover_people_age_${range.name}")
                    )
                }
            }
        }
    }

    if (derived.browseUsers.isEmpty()) {
        item(key = "discover_people_empty") {
            VoxChatBlockRow {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Group,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "No matching people found",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Try adjusting your Age, Male/Female, or Online/Offline filters.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    } else {
        val visiblePeople = derived.browseUsers.take(uiState.visiblePeopleCount)
        itemsIndexed(
            items = visiblePeople,
            key = { idx, person -> "browse_${person.userId.ifBlank { person.id }}_$idx" }
        ) { _, person ->
            DiscoverUserCard(
                entry = person,
                presenceStatus = person.displayedStatusFor(
                    viewerIsStaff = data.staffCapabilities.isStaff,
                    nowMillis = nowMillis
                ),
                idleLastSeenText = person.idleLastSeenText(
                    viewerIsStaff = data.staffCapabilities.isStaff,
                    nowMillis = nowMillis
                ),
                staffTrueOnlineHiddenLabel = if (data.staffCapabilities.isStaff && person.isHidingTrueOnlineStatus(nowMillis)) {
                    "True: Online (Appearing ${person.appearanceStatusEnum().label})"
                } else null,
                currentUserId = data.currentUserId,
                friendship = derived.friendshipByOtherUid[person.userId],
                onClickProfile = { uiState.profilePeekUserId = person.userId },
                onSendFriendRequest = { actions.onSendFriendRequest(person) },
                onAcceptFriendRequest = { f -> actions.onAcceptFriendRequest(f) },
                onMessageUser = {
                    actions.onMessageUser(
                        person.userId,
                        person.displayName,
                        person.avatarColorHex,
                        person.tierEnum()
                    )
                }
            )
        }
        if (visiblePeople.size < derived.browseUsers.size) {
            item(key = "discover_people_load_more") {
                DiscoverLoadMoreFooter(
                    shownCount = visiblePeople.size,
                    totalCount = derived.browseUsers.size,
                    noun = "people",
                    testTag = "discover_people_load_more_button",
                    pageSize = DISCOVER_PEOPLE_PAGE_SIZE,
                    onLoadMore = {
                        uiState.visiblePeopleCount = (uiState.visiblePeopleCount + DISCOVER_PEOPLE_PAGE_SIZE)
                            .coerceAtMost(derived.browseUsers.size)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.discoverRecentPhotosTabItems(
    data: DiscoverUsersData,
    actions: DiscoverUsersActions,
    uiState: DiscoverUsersUiState,
    derived: DiscoverUsersDerived
) {
    item(key = "discover_recent_photos_quota") {
        DiscoveryRecentPhotosQuotaCard(
            myUserProfile = data.myUserProfile,
            myStaffTier = data.staffCapabilities.tier,
            isPublishingPost = data.isPublishingPost,
            onPostPhotoClick = { uiState.showPostDiscoveryPhotoDialog = true },
            onOpenBuyPoints = actions.onOpenBuyPoints
        )
    }

    item(key = "discover_recent_photos_filters") {
        val activePhotoFilterCount = listOf(
            uiState.photosSexFilter != null,
            uiState.photosAgeFilter != AgeFilterRange.ALL
        ).count { it }
        DiscoverCollapsibleFilterSection(
            title = "Filter Recent Photos (${derived.filteredRecentPhotoPosts.size})",
            activeFilterCount = activePhotoFilterCount,
            expanded = uiState.showPhotosFilters,
            onToggleExpanded = { uiState.showPhotosFilters = !uiState.showPhotosFilters },
            onClear = {
                uiState.photosSexFilter = null
                uiState.photosAgeFilter = AgeFilterRange.ALL
            },
            toggleTestTag = "discover_photos_filters_toggle",
            clearTestTag = "discover_photos_clear_filters"
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DiscoverChatStylePill(
                    label = "All",
                    selected = uiState.photosSexFilter == null,
                    onClick = { uiState.photosSexFilter = null },
                    modifier = Modifier.testTag("discover_photos_filter_all")
                )
                DiscoverChatStylePill(
                    label = "Male",
                    selected = uiState.photosSexFilter == UserSex.MALE,
                    onClick = {
                        uiState.photosSexFilter = if (uiState.photosSexFilter == UserSex.MALE) null else UserSex.MALE
                    },
                    modifier = Modifier.testTag("discover_photos_filter_male")
                )
                DiscoverChatStylePill(
                    label = "Female",
                    selected = uiState.photosSexFilter == UserSex.FEMALE,
                    onClick = {
                        uiState.photosSexFilter = if (uiState.photosSexFilter == UserSex.FEMALE) null else UserSex.FEMALE
                    },
                    modifier = Modifier.testTag("discover_photos_filter_female")
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AgeFilterRange.entries.forEach { range ->
                    DiscoverChatStylePill(
                        label = range.label,
                        selected = uiState.photosAgeFilter == range,
                        onClick = { uiState.photosAgeFilter = range },
                        modifier = Modifier.testTag("discover_photos_age_${range.name}")
                    )
                }
            }
        }
    }

    when (val postsState = data.recentPostsState) {
        is UiState.Loading -> {
            item(key = "discover_photos_loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        is UiState.Error -> {
            item(key = "discover_photos_error") {
                Text(
                    text = postsState.message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        is UiState.Success -> {
            if (derived.filteredRecentPhotoRows.isEmpty()) {
                item(key = "discover_photos_empty") {
                    VoxChatBlockRow {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "No matching recent photos",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Tap \"Post Photo to Discovery\" above to share a photo, or adjust your Age and Sex filters.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = derived.filteredRecentPhotoRows,
                    key = { idx, row -> "photo_row_${idx}_${row.joinToString("_") { it.id }}" }
                ) { _, pair ->
                    DiscoveryPhotoGridRow(
                        pair = pair,
                        directoryByUid = derived.directoryByUid,
                        currentUserId = data.currentUserId,
                        subscribedCreatorIds = data.subscribedCreatorIds,
                        viewerIsAdultVerified = data.viewerIsAdultVerified,
                        onSelectPost = { selected -> uiState.previewPhotoPostId = selected.id },
                        onAuthorClick = { uid -> uiState.profilePeekUserId = uid },
                        onReportPhoto = actions.onReportContent?.let {
                            { reportedPost ->
                                uiState.reportTarget = ReportContentTarget(
                                    post = reportedPost,
                                    contentTypeLabel = "Picture"
                                )
                            }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.discoverPostsTabItems(
    data: DiscoverUsersData,
    actions: DiscoverUsersActions,
    uiState: DiscoverUsersUiState,
    derived: DiscoverUsersDerived,
    nowMillis: Long
) {
    item(key = "discover_posts_filters") {
        val vox = VoxTheme.colors
        val hasExtraSexFilter = uiState.postsSexFilter != null
        val sortLabel = when {
            uiState.postsSexFilter == UserSex.MALE -> "Male"
            uiState.postsSexFilter == UserSex.FEMALE -> "Female"
            uiState.postsSortMode == "POPULAR" -> "Popular"
            uiState.postsSortMode == "MOST_VIEWED" -> "Views"
            else -> "Recent"
        }
        val allSelected = !uiState.postsFriendsOnly
        val friendsSelected = uiState.postsFriendsOnly
        val segmentedTrackColor = if (vox.isDark) {
            vox.cardSurface
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 12.dp, top = 6.dp, bottom = 4.dp)
                .testTag("discover_posts_filters_bar"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Browse Posts · ${derived.filteredPosts.size}",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            // Segmented [ All | Friends ] pill switch matching VOX Discover redesign
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = segmentedTrackColor,
                border = BorderStroke(0.75.dp, vox.cardBorder.copy(alpha = 0.65f))
            ) {
                Row(
                    modifier = Modifier.padding(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                uiState.postsFriendsOnly = false
                                uiState.postsSexFilter = null
                            }
                            .testTag("discover_posts_filter_all"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (allSelected) vox.cardSurface else Color.Transparent,
                            shadowElevation = if (allSelected && !vox.isDark) 1.dp else 0.dp
                        ) {
                            Text(
                                text = "All",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (allSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.sp
                                ),
                                color = if (allSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                uiState.postsFriendsOnly = true
                                uiState.postsSexFilter = null
                            }
                            .testTag("discover_posts_filter_friends"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (friendsSelected) vox.cardSurface else Color.Transparent,
                            shadowElevation = if (friendsSelected && !vox.isDark) 1.dp else 0.dp
                        ) {
                            Text(
                                text = "Friends",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (friendsSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.sp
                                ),
                                color = if (friendsSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // "Recent ▾" sort & gender filter dropdown
            Box {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { uiState.showMorePostFilters = !uiState.showMorePostFilters }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .testTag("discover_posts_more_filters_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = sortLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (hasExtraSexFilter || uiState.postsSortMode != "RECENT") FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.5.sp
                            ),
                            color = if (hasExtraSexFilter || uiState.postsSortMode != "RECENT") {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            softWrap = false
                        )
                        Icon(
                            imageVector = if (uiState.showMorePostFilters) {
                                Icons.Rounded.KeyboardArrowUp
                            } else {
                                Icons.Rounded.KeyboardArrowDown
                            },
                            contentDescription = "Sort and filter posts",
                            tint = if (hasExtraSexFilter || uiState.showMorePostFilters) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = uiState.showMorePostFilters,
                    onDismissRequest = { uiState.showMorePostFilters = false }
                ) {
                    listOf(
                        "RECENT" to "Recent",
                        "POPULAR" to "Most Popular",
                        "MOST_VIEWED" to "Most Viewed"
                    ).forEach { (mode, label) ->
                        val active = uiState.postsSortMode == mode
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = label,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            trailingIcon = if (active) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            onClick = {
                                uiState.postsSortMode = mode
                                uiState.showMorePostFilters = false
                            }
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "All Genders",
                                fontWeight = if (uiState.postsSexFilter == null) FontWeight.Bold else FontWeight.Normal,
                                color = if (uiState.postsSexFilter == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        onClick = {
                            uiState.postsSexFilter = null
                            uiState.showMorePostFilters = false
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Male",
                                fontWeight = if (uiState.postsSexFilter == UserSex.MALE) FontWeight.Bold else FontWeight.Normal,
                                color = if (uiState.postsSexFilter == UserSex.MALE) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        modifier = Modifier.testTag("discover_posts_filter_male"),
                        onClick = {
                            uiState.postsFriendsOnly = false
                            uiState.postsSexFilter = if (uiState.postsSexFilter == UserSex.MALE) null else UserSex.MALE
                            uiState.showMorePostFilters = false
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Female",
                                fontWeight = if (uiState.postsSexFilter == UserSex.FEMALE) FontWeight.Bold else FontWeight.Normal,
                                color = if (uiState.postsSexFilter == UserSex.FEMALE) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        modifier = Modifier.testTag("discover_posts_filter_female"),
                        onClick = {
                            uiState.postsFriendsOnly = false
                            uiState.postsSexFilter = if (uiState.postsSexFilter == UserSex.FEMALE) null else UserSex.FEMALE
                            uiState.showMorePostFilters = false
                        }
                    )
                }
            }
        }
    }

    if (uiState.postsFriendsOnly) {
        item(key = "discover_posts_friends_strip") {
            val vox = VoxTheme.colors
            val context = androidx.compose.ui.platform.LocalContext.current
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = vox.cardSurface,
                shadowElevation = if (vox.isDark) 0.dp else 1.5.dp,
                border = BorderStroke(1.dp, vox.cardBorder.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
                    .testTag("discover_posts_friends_strip")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 8.dp, top = 4.dp, bottom = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Group,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (!data.friendshipsLoadedFromServer && derived.acceptedFriends.isEmpty()) {
                                    "Loading Friends…"
                                } else {
                                    "My Friends (${derived.acceptedFriends.size})"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Box(
                            modifier = Modifier
                                .widthIn(min = 48.dp)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { uiState.selectDiscoverTab(4) }
                                .padding(horizontal = 8.dp)
                                .testTag("discover_posts_friends_see_all"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (derived.acceptedFriends.isEmpty()) "Open Friends" else "See All",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (derived.acceptedFriends.isNotEmpty()) {
                        LazyRow(
                            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            itemsIndexed(
                                items = derived.acceptedFriends,
                                key = { idx, friend -> "posts_fr_chip_${friend.id}_$idx" }
                            ) { _, friend ->
                                val otherId = friend.otherUserId(data.currentUserId)
                                val entry = derived.directoryByUid[otherId]
                                val liveName = entry?.effectiveDisplayName()?.ifBlank { null }
                                    ?: friend.otherName(data.currentUserId).ifBlank { "Member" }
                                val name = FriendCustomizationPrefs.resolveDisplayName(context, otherId, liveName)
                                val color = entry?.avatarColorHex?.ifBlank { null } ?: friend.otherColorHex(data.currentUserId)
                                val photo = entry?.photoBase64.orEmpty()
                                val status = entry?.displayedStatusFor(
                                    viewerIsStaff = data.staffCapabilities.isStaff,
                                    nowMillis = nowMillis
                                ) ?: PresenceStatus.OFFLINE

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier
                                        .widthIn(min = 56.dp, max = 68.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { uiState.profilePeekUserId = otherId }
                                        .padding(horizontal = 2.dp, vertical = 4.dp)
                                        .testTag("discover_posts_friend_chip_$otherId")
                                ) {
                                    Box(modifier = Modifier.size(38.dp)) {
                                        SpeakingAvatarCircle(
                                            displayName = name,
                                            colorHex = color,
                                            speakingLevel = 0f,
                                            micActive = false,
                                            size = 38.dp,
                                            photoBase64 = photo,
                                            userId = otherId
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.surface)
                                                .padding(1.5.dp)
                                        ) {
                                            PresenceStatusDot(status = status, size = 7.dp)
                                        }
                                    }
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    when (val postsState = data.recentPostsState) {
        is UiState.Loading -> {
            item(key = "discover_posts_loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        is UiState.Error -> {
            item(key = "discover_posts_error") {
                Text(
                    text = postsState.message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }

        is UiState.Success -> {
            if (derived.filteredPosts.isEmpty()) {
                item(key = "discover_posts_empty") {
                    val vox = VoxTheme.colors
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = vox.cardSurface,
                        shadowElevation = if (vox.isDark) 0.dp else 1.5.dp,
                        border = BorderStroke(1.dp, vox.cardBorder.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DynamicFeed,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = when {
                                    uiState.postsFriendsOnly && !data.friendshipsLoadedFromServer && derived.acceptedFriends.isEmpty() ->
                                        "Loading your friends…"
                                    uiState.postsFriendsOnly && derived.acceptedFriends.isEmpty() ->
                                        "No friends added yet"
                                    uiState.postsFriendsOnly ->
                                        "No posts from your friends yet"
                                    else ->
                                        "No matching posts yet"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = when {
                                    uiState.postsFriendsOnly && !data.friendshipsLoadedFromServer && derived.acceptedFriends.isEmpty() ->
                                        "Syncing your friends list from the server."
                                    uiState.postsFriendsOnly && derived.acceptedFriends.isEmpty() ->
                                        "Add friends from People to see their posts here."
                                    uiState.postsFriendsOnly ->
                                        "Your friends haven't posted recently. Tap any friend above or switch back to All posts."
                                    else ->
                                        "Try clearing your Friends/Male/Female filters, or visit your Profile tab to share a new post!"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                val visiblePosts = derived.filteredPosts.take(uiState.visiblePostsCount)
                itemsIndexed(
                    items = visiblePosts,
                    key = { idx, post -> "feed_${post.id}_$idx" }
                ) { _, post ->
                    val unlocked = post.isUnlockedFor(
                        uid = data.currentUserId,
                        subscribedCreatorIds = data.subscribedCreatorIds,
                        viewerIsAdultVerified = data.viewerIsAdultVerified
                    )
                    ProfilePostCard(
                        post = post,
                        currentUserId = data.currentUserId,
                        canDelete = post.authorId == data.currentUserId || data.staffCapabilities.isStaff,
                        edgeToEdge = false,
                        compactFeed = true,
                        latestAuthorPhotoBase64 = derived.directoryByUid[post.authorId]?.photoBase64,
                        isUnlocked = unlocked,
                        viewerIsAdultVerified = data.viewerIsAdultVerified,
                        isProcessingUnlock = data.isProcessingWallet,
                        onAuthorClick = { uiState.profilePeekUserId = post.authorId },
                        onOriginalAuthorClick = { uid -> uiState.profilePeekUserId = uid },
                        onRequestAgeVerification = actions.onRequestAgeVerification,
                        onUnlockPost = {
                            if (!data.viewerIsAdultVerified) {
                                actions.onRequestAgeVerification()
                            } else {
                                actions.onUnlockPost(post) {
                                    uiState.buyPointsNeededCount = 2
                                    uiState.showBuyPointsDialog = true
                                }
                            }
                        },
                        onSubscribeCreator = {
                            if (!data.viewerIsAdultVerified) {
                                actions.onRequestAgeVerification()
                            } else {
                                actions.onSubscribeCreator(post.authorId, post.authorName)
                            }
                        },
                        onBoostPost = if (post.authorId == data.currentUserId) {
                            {
                                actions.onBoostPost(post) {
                                    uiState.buyPointsNeededCount = 5
                                    uiState.showBuyPointsDialog = true
                                }
                            }
                        } else null,
                        onOpenComments = { uiState.activeCommentsPost = post },
                        onSharePost = { uiState.activeSharePost = post },
                        onToggleReaction = { emoji -> actions.onTogglePostReaction(post, emoji) },
                        onLongPressReaction = { emoji, uids -> uiState.reactionUsersTarget = emoji to uids },
                        isStaffFreePerks = data.staffCapabilities.isStaff,
                        onToggleLike = { actions.onToggleLikePost(post) },
                        canEdit = post.authorId == data.currentUserId,
                        onEdit = { uiState.editingPost = post },
                        onDelete = { actions.onDeletePost(post) },
                        onReportPost = if (post.authorId != data.currentUserId && actions.onReportContent != null) {
                            { reportedPost ->
                                uiState.reportTarget = ReportContentTarget(
                                    post = reportedPost,
                                    contentTypeLabel = "Post"
                                )
                            }
                        } else null,
                        onReportPhoto = if (post.authorId != data.currentUserId && actions.onReportContent != null) {
                            { reportedPost ->
                                uiState.reportTarget = ReportContentTarget(
                                    post = reportedPost,
                                    contentTypeLabel = "Picture"
                                )
                            }
                        } else null,
                        onPostClick = actions.onOpenPost?.let { openPost -> { openPost(post) } },
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
                if (visiblePosts.size < derived.filteredPosts.size) {
                    item(key = "discover_posts_load_more") {
                        DiscoverLoadMoreFooter(
                            shownCount = visiblePosts.size,
                            totalCount = derived.filteredPosts.size,
                            noun = "posts",
                            testTag = "discover_posts_load_more_button",
                            onLoadMore = {
                                uiState.visiblePostsCount = (uiState.visiblePostsCount + DISCOVER_PAGE_SIZE)
                                    .coerceAtMost(derived.filteredPosts.size)
                            }
                        )
                    }
                }
            }
        }
    }
}

internal fun LazyListScope.discoverSuggestedTabItems(
    data: DiscoverUsersData,
    actions: DiscoverUsersActions,
    uiState: DiscoverUsersUiState,
    derived: DiscoverUsersDerived,
    nowMillis: Long
) {
    item(key = "discover_suggested_header") {
        VoxChatBlockSectionHeader(
            title = "Suggested Friends",
            count = derived.suggestedFriends.size,
            icon = Icons.Rounded.PersonSearch
        )
    }
    if (derived.suggestedFriends.isEmpty()) {
        item(key = "discover_suggested_empty") {
            VoxChatBlockRow {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Group,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = "No suggested friends yet",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Mutual friends and active members you haven't added yet will appear here automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    } else {
        itemsIndexed(
            items = derived.suggestedFriends,
            key = { idx, suggestion -> "suggested_${suggestion.entry.userId}_$idx" }
        ) { _, suggestion ->
            SuggestedFriendCard(
                suggestion = suggestion,
                presenceStatus = suggestion.entry.displayedStatusFor(
                    viewerIsStaff = data.staffCapabilities.isStaff,
                    nowMillis = nowMillis
                ),
                onClickProfile = { uiState.profilePeekUserId = suggestion.entry.userId },
                onSendFriendRequest = { actions.onSendFriendRequest(suggestion.entry) },
                onMessageUser = {
                    actions.onMessageUser(
                        suggestion.entry.userId,
                        suggestion.entry.effectiveDisplayName(),
                        suggestion.entry.avatarColorHex,
                        suggestion.entry.tierEnum()
                    )
                }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
internal fun LazyListScope.discoverFriendsTabItems(
    context: Context,
    data: DiscoverUsersData,
    actions: DiscoverUsersActions,
    uiState: DiscoverUsersUiState,
    derived: DiscoverUsersDerived,
    nowMillis: Long
) {
    if (derived.incomingRequests.isNotEmpty()) {
        item(key = "disc_in_header") {
            VoxChatBlockSectionHeader(
                title = "Friend Requests",
                count = derived.incomingRequests.size,
                accentColor = MaterialTheme.colorScheme.primary,
                icon = Icons.Rounded.PersonAdd
            )
        }
        itemsIndexed(
            items = derived.incomingRequests,
            key = { idx, req -> "disc_in_${req.id}_$idx" }
        ) { _, req ->
            DiscoverIncomingRequestCard(
                context = context,
                req = req,
                data = data,
                actions = actions,
                uiState = uiState,
                derived = derived,
                nowMillis = nowMillis
            )
        }
    }

    item(key = "disc_friends_header") {
        VoxChatBlockSectionHeader(
            title = "My Friends",
            count = if (uiState.searchQuery.isBlank()) {
                derived.acceptedFriends.size
            } else {
                derived.filteredAcceptedFriends.size
            },
            icon = Icons.Rounded.Group
        )
    }

    if (!data.friendshipsLoadedFromServer && derived.acceptedFriends.isEmpty()) {
        item(key = "disc_friends_loading") {
            VoxChatBlockRow {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 18.dp)
                        .testTag("discover_friends_loading"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Loading your friends…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    } else if (derived.acceptedFriends.isEmpty()) {
        item(key = "disc_friends_empty") {
            VoxChatBlockRow {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "You haven't added friends yet. Switch to People to browse profiles and send friend requests!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { uiState.selectDiscoverTab(0) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("discover_friends_browse_people")
                        ) {
                            Text("Browse People")
                        }
                        TextButton(
                            onClick = { actions.onRefreshFriendships() },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("discover_friends_refresh_button")
                        ) {
                            Text("Refresh")
                        }
                    }
                }
            }
        }
    } else if (derived.filteredAcceptedFriends.isEmpty()) {
        item(key = "disc_friends_search_empty") {
            VoxChatBlockRow {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "No friends match \"${uiState.searchQuery.trim()}\".",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { uiState.searchQuery = "" },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("discover_friends_clear_search")
                    ) {
                        Text("Clear")
                    }
                }
            }
        }
    } else {
        itemsIndexed(
            items = derived.filteredAcceptedFriends,
            key = { idx, friend -> "disc_fr_${friend.id}_$idx" }
        ) { _, friend ->
            DiscoverAcceptedFriendCard(
                context = context,
                friend = friend,
                data = data,
                actions = actions,
                uiState = uiState,
                derived = derived,
                nowMillis = nowMillis
            )
        }
    }

    if (derived.outgoingRequests.isNotEmpty()) {
        item(key = "disc_out_header") {
            VoxChatBlockSectionHeader(
                title = "Sent Requests",
                count = derived.outgoingRequests.size,
                accentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                icon = Icons.Rounded.HourglassTop
            )
        }
        itemsIndexed(
            items = derived.outgoingRequests,
            key = { idx, req -> "disc_out_${req.id}_$idx" }
        ) { _, req ->
            DiscoverOutgoingRequestCard(
                context = context,
                req = req,
                data = data,
                actions = actions,
                uiState = uiState,
                derived = derived,
                nowMillis = nowMillis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DiscoverIncomingRequestCard(
    context: Context,
    req: Friendship,
    data: DiscoverUsersData,
    actions: DiscoverUsersActions,
    uiState: DiscoverUsersUiState,
    derived: DiscoverUsersDerived,
    nowMillis: Long
) {
    val otherId = req.otherUserId(data.currentUserId)
    val entry = derived.directoryByUid[otherId]
    val liveName = entry?.effectiveDisplayName()?.ifBlank { null }
        ?: req.otherName(data.currentUserId).ifBlank { "Member" }
    val name = FriendCustomizationPrefs.resolveDisplayName(context, otherId, liveName)
    val handle = entry?.handle?.ifBlank { null } ?: req.otherHandle(data.currentUserId)
    val color = entry?.avatarColorHex?.ifBlank { null } ?: req.otherColorHex(data.currentUserId)
    val tier = entry?.tierEnum() ?: req.otherTier(data.currentUserId)
    val photo = entry?.photoBase64.orEmpty()
    val giftController = LocalMinutePackGiftController.current

    val vox = VoxTheme.colors
    val rowBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.055f).compositeOver(vox.cardSurface)
    val presenceStatus = entry?.displayedStatusFor(
        viewerIsStaff = data.staffCapabilities.isStaff,
        nowMillis = nowMillis
    ) ?: PresenceStatus.OFFLINE

    VoxChatBlockRow(
        backgroundColor = rowBg,
        dividerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
        modifier = Modifier.combinedClickable(
            onClick = { uiState.profilePeekUserId = otherId },
            onLongClick = {
                if (otherId != data.currentUserId) {
                    giftController?.onOpenGiftForUser(MinutePackGiftTarget(otherId, name, handle))
                }
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.size(36.dp)) {
                SpeakingAvatarCircle(
                    displayName = name,
                    colorHex = color,
                    speakingLevel = 0f,
                    micActive = false,
                    size = 36.dp,
                    photoBase64 = photo,
                    userId = otherId
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(1.5.dp)
                ) {
                    PresenceStatusDot(
                        status = presenceStatus,
                        size = 7.dp,
                        modifier = Modifier.testTag("discover_request_presence_$otherId")
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = formatStaffPrefixedUsername(name = name, tier = tier, userId = otherId),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        ),
                        color = usernameColor(tier, isPro = entry?.isProActive() == true, userId = otherId),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    StaffTierBadge(tier = tier, userId = otherId)
                }
                Text(
                    text = if (tier == StaffTier.ADMIN) "Wants to be friends" else "Friend request",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { actions.onAcceptFriendRequest(req) }
                        .padding(horizontal = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Accept",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Accept",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                ),
                                color = MaterialTheme.colorScheme.onPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                IconButton(
                    onClick = { actions.onRemoveOrDeclineFriendship(req) }
                ) {
                    Surface(
                        shape = CircleShape,
                        color = LiveCoral.copy(alpha = 0.12f),
                        border = BorderStroke(0.8.dp, LiveCoral.copy(alpha = 0.45f)),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Decline",
                                tint = LiveCoral,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DiscoverAcceptedFriendCard(
    context: Context,
    friend: Friendship,
    data: DiscoverUsersData,
    actions: DiscoverUsersActions,
    uiState: DiscoverUsersUiState,
    derived: DiscoverUsersDerived,
    nowMillis: Long
) {
    val otherId = friend.otherUserId(data.currentUserId)
    val entry = derived.directoryByUid[otherId]
    val liveName = entry?.effectiveDisplayName()?.ifBlank { null }
        ?: friend.otherName(data.currentUserId).ifBlank { "Member" }
    val name = FriendCustomizationPrefs.resolveDisplayName(context, otherId, liveName)
    val handle = entry?.handle?.ifBlank { null } ?: friend.otherHandle(data.currentUserId)
    val color = entry?.avatarColorHex?.ifBlank { null } ?: friend.otherColorHex(data.currentUserId)
    val tier = entry?.tierEnum() ?: friend.otherTier(data.currentUserId)
    val photo = entry?.photoBase64.orEmpty()
    val giftController = LocalMinutePackGiftController.current
    val presenceStatus = entry?.displayedStatusFor(
        viewerIsStaff = data.staffCapabilities.isStaff,
        nowMillis = nowMillis
    ) ?: PresenceStatus.OFFLINE

    VoxChatBlockRow(
        modifier = Modifier
            .combinedClickable(
                onClick = { uiState.profilePeekUserId = otherId },
                onLongClick = {
                    if (otherId != data.currentUserId) {
                        giftController?.onOpenGiftForUser(MinutePackGiftTarget(otherId, name, handle))
                    }
                }
            )
            .testTag("discover_friend_row_$otherId")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.size(36.dp)) {
                SpeakingAvatarCircle(
                    displayName = name,
                    colorHex = color,
                    speakingLevel = 0f,
                    micActive = false,
                    size = 36.dp,
                    photoBase64 = photo,
                    userId = otherId
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(1.5.dp)
                ) {
                    PresenceStatusDot(
                        status = presenceStatus,
                        size = 7.dp,
                        modifier = Modifier.testTag("discover_friend_presence_$otherId")
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = formatStaffPrefixedUsername(name = name, tier = tier, userId = otherId),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        ),
                        color = usernameColor(tier, isPro = entry?.isProActive() == true, userId = otherId),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    StaffTierBadge(tier = tier, userId = otherId)
                }
                Text(
                    text = presenceStatus.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = when (presenceStatus) {
                        PresenceStatus.ONLINE -> PresenceOnlineGreen
                        PresenceStatus.IDLE -> ModAmber
                        PresenceStatus.OFFLINE -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { actions.onMessageUser(otherId, name, color, tier) }
                        .padding(horizontal = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChatBubble,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Chat",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                ),
                                color = MaterialTheme.colorScheme.onPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                IconButton(
                    onClick = { actions.onRemoveOrDeclineFriendship(friend) }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonRemove,
                        contentDescription = "Remove friend",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DiscoverOutgoingRequestCard(
    context: Context,
    req: Friendship,
    data: DiscoverUsersData,
    actions: DiscoverUsersActions,
    uiState: DiscoverUsersUiState,
    derived: DiscoverUsersDerived,
    nowMillis: Long
) {
    val otherId = req.otherUserId(data.currentUserId)
    val entry = derived.directoryByUid[otherId]
    val liveName = entry?.effectiveDisplayName()?.ifBlank { null }
        ?: req.otherName(data.currentUserId).ifBlank { "Member" }
    val name = FriendCustomizationPrefs.resolveDisplayName(context, otherId, liveName)
    val handle = entry?.handle?.ifBlank { null } ?: req.otherHandle(data.currentUserId)
    val color = entry?.avatarColorHex?.ifBlank { null } ?: req.otherColorHex(data.currentUserId)
    val tier = entry?.tierEnum() ?: req.otherTier(data.currentUserId)
    val photo = entry?.photoBase64.orEmpty()
    val giftController = LocalMinutePackGiftController.current
    val presenceStatus = entry?.displayedStatusFor(
        viewerIsStaff = data.staffCapabilities.isStaff,
        nowMillis = nowMillis
    ) ?: PresenceStatus.OFFLINE

    VoxChatBlockRow(
        modifier = Modifier.combinedClickable(
            onClick = { uiState.profilePeekUserId = otherId },
            onLongClick = {
                if (otherId != data.currentUserId) {
                    giftController?.onOpenGiftForUser(MinutePackGiftTarget(otherId, name, handle))
                }
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 8.dp, top = 3.dp, bottom = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.size(36.dp)) {
                SpeakingAvatarCircle(
                    displayName = name,
                    colorHex = color,
                    speakingLevel = 0f,
                    micActive = false,
                    size = 36.dp,
                    photoBase64 = photo,
                    userId = otherId
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(1.5.dp)
                ) {
                    PresenceStatusDot(
                        status = presenceStatus,
                        size = 7.dp,
                        modifier = Modifier.testTag("discover_outgoing_presence_$otherId")
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = formatStaffPrefixedUsername(name = name, tier = tier, userId = otherId),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        ),
                        color = usernameColor(tier, isPro = entry?.isProActive() == true, userId = otherId),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    StaffTierBadge(tier = tier, userId = otherId)
                }
                Text(
                    text = "Pending",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { actions.onRemoveOrDeclineFriendship(req) }
                    .padding(horizontal = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

private data class SupportFilterSpec(
    val index: Int,
    val label: String,
    val count: Int,
    val tag: String,
    val selectedColor: Color,
    val accentAlert: Boolean = false
)

internal fun LazyListScope.discoverSupportTabItems(
    data: DiscoverUsersData,
    actions: DiscoverUsersActions,
    uiState: DiscoverUsersUiState,
    derived: DiscoverUsersDerived,
    nowMillis: Long
) {
    val openOnlyTickets = derived.filteredSupportTickets.filter { it.statusEnum() != SupportTicketStatus.RESOLVED }
    val resolvedOnlyTickets = derived.filteredSupportTickets.filter { it.statusEnum() == SupportTicketStatus.RESOLVED }
    val displayedTickets = when (uiState.supportSubFilter) {
        1 -> openOnlyTickets
        2 -> resolvedOnlyTickets
        else -> derived.filteredSupportTickets
    }

    item(key = "discover_support_banner") {
        VoxChatBlockRow {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SupportAgent,
                            contentDescription = "Support desk",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Support Desk",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Long-press any ticket for actions & staff tools",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                DiscoverChatStylePill(
                    label = "New Ticket",
                    selected = true,
                    icon = Icons.Rounded.Add,
                    onClick = {
                        uiState.ticketTargetStaff = null
                        uiState.showCreateTicketDialog = true
                    },
                    modifier = Modifier.testTag("discover_create_support_ticket_button")
                )
            }
        }
    }

    item(key = "discover_support_subfilters") {
        VoxChatBlockRow {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val vox = VoxTheme.colors
            val filterSpecs = listOf(
                SupportFilterSpec(0, "All", derived.filteredSupportTickets.size, "discover_support_filter_all", vox.activePillStart),
                SupportFilterSpec(1, "Open", openOnlyTickets.size, "discover_support_filter_open", LiveCoral, openOnlyTickets.isNotEmpty()),
                SupportFilterSpec(2, "Resolved", resolvedOnlyTickets.size, "discover_support_filter_resolved", vox.activePillStart),
                SupportFilterSpec(3, "Staff", derived.staffMembers.size, "discover_support_filter_staff", vox.activePillStart)
            )
            filterSpecs.forEach { spec ->
                val isSelected = uiState.supportSubFilter == spec.index
                val onSelectedColor = spec.selectedColor.contrastingForeground()
                val bgColor = when {
                    isSelected -> spec.selectedColor
                    spec.accentAlert -> spec.selectedColor.copy(alpha = 0.14f)
                    else -> vox.cardSurface
                }
                val fgColor = when {
                    isSelected -> onSelectedColor
                    spec.accentAlert -> spec.selectedColor
                    else -> MaterialTheme.colorScheme.onSurface
                }
                val borderColor = when {
                    isSelected -> spec.selectedColor
                    spec.accentAlert -> spec.selectedColor.copy(alpha = 0.55f)
                    else -> vox.cardBorder
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(bgColor)
                        .border(1.dp, borderColor, RoundedCornerShape(999.dp))
                        .clickable { uiState.supportSubFilter = spec.index }
                        .padding(horizontal = 4.dp)
                        .testTag(spec.tag)
                ) {
                    Text(
                        text = spec.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = if (isSelected || spec.accentAlert) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = fgColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (spec.count > 0) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    when {
                                        isSelected -> onSelectedColor.copy(alpha = 0.22f)
                                        spec.accentAlert -> spec.selectedColor
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    }
                                )
                                .padding(horizontal = 4.dp, vertical = 0.5.dp)
                        ) {
                            Text(
                                text = spec.count.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = if (isSelected || spec.accentAlert) onSelectedColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
        }
    }

    if (uiState.supportSubFilter == 3) {
        if (derived.staffMembers.isEmpty()) {
            item(key = "discover_staff_empty") {
                VoxChatBlockRow {
                    Text(
                        text = "No Admin or Support members matched your search. You can still open a support ticket above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp)
                    )
                }
            }
        } else {
            itemsIndexed(
                items = derived.staffMembers,
                key = { idx, member -> "staff_${member.userId}_$idx" }
            ) { _, member ->
                SupportStaffMemberCard(
                    entry = member,
                    presenceStatus = member.displayedStatusFor(
                        viewerIsStaff = data.staffCapabilities.isStaff,
                        nowMillis = nowMillis
                    ),
                    isSelf = member.userId == data.currentUserId,
                    onClickProfile = { uiState.profilePeekUserId = member.userId },
                    onMessageStaff = {
                        actions.onMessageUser(member.userId, member.displayName, member.avatarColorHex, member.tierEnum())
                    },
                    onOpenTicketWithStaff = {
                        uiState.ticketTargetStaff = member
                        uiState.showCreateTicketDialog = true
                    }
                )
            }
        }
    } else {
        if (displayedTickets.isEmpty()) {
            item(key = "discover_tickets_empty") {
                VoxChatBlockRow {
                    Text(
                        text = when {
                            uiState.supportSubFilter == 1 -> "No open support tickets right now."
                            uiState.supportSubFilter == 2 -> "No resolved support tickets yet."
                            data.staffCapabilities.isStaff -> "No support tickets submitted yet."
                            else -> "You haven't created any support tickets yet. Tap \"New Ticket\" above anytime you need help."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp)
                    )
                }
            }
        } else {
            itemsIndexed(
                items = displayedTickets,
                key = { idx, ticket -> "ticket_${ticket.id}_$idx" }
            ) { _, ticket ->
                SupportTicketCard(
                    ticket = ticket,
                    currentUserId = data.currentUserId,
                    isStaff = data.staffCapabilities.isStaff,
                    onViewTicket = { uiState.viewingTicket = ticket },
                    onLongPressTicket = { uiState.longPressedTicket = ticket },
                    onReplyTicket = { uiState.ticketBeingReplied = ticket },
                    onCloseTicket = { actions.media.onCloseSupportTicket(ticket.id) }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
internal fun LazyListScope.discoverTop10TabItems(
    data: DiscoverUsersData,
    actions: DiscoverUsersActions,
    uiState: DiscoverUsersUiState,
    derived: DiscoverUsersDerived,
    nowMillis: Long
) {
    val activeTop10Users = when (uiState.selectedTop10Mode) {
        1 -> derived.top10PttMinutesUsers
        2 -> derived.top10NewestUsers
        else -> derived.top10FollowedUsers
    }
    val top10BannerIcon = when (uiState.selectedTop10Mode) {
        1 -> Icons.Rounded.Mic
        2 -> Icons.Rounded.PersonAdd
        else -> Icons.Rounded.EmojiEvents
    }
    val top10BannerTitle = when (uiState.selectedTop10Mode) {
        1 -> "Top 10 PTT Minutes Used"
        2 -> "Top 10 Newest Users"
        else -> "Top 10 Most Followed"
    }
    val top10BannerSubtitle = when (uiState.selectedTop10Mode) {
        1 -> "Members ranked by Push-to-Talk minutes used on VOX."
        2 -> "Most recently joined members across VOX."
        else -> "Members ranked live by total followers across VOX."
    }

    item(key = "discover_top10_mode_buttons") {
        VoxChatBlockRow {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DiscoverChatStylePill(
                    label = "Followed",
                    selected = uiState.selectedTop10Mode == 0,
                    icon = Icons.Rounded.Group,
                    compact = true,
                    onClick = { uiState.selectedTop10Mode = 0 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("discover_top10_btn_followed")
                )
                DiscoverChatStylePill(
                    label = "PTT Time",
                    selected = uiState.selectedTop10Mode == 1,
                    icon = Icons.Rounded.Mic,
                    compact = true,
                    onClick = { uiState.selectedTop10Mode = 1 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("discover_top10_btn_ptt")
                )
                DiscoverChatStylePill(
                    label = "Newest",
                    selected = uiState.selectedTop10Mode == 2,
                    icon = Icons.Rounded.PersonAdd,
                    compact = true,
                    onClick = { uiState.selectedTop10Mode = 2 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("discover_top10_btn_newest")
                )
            }
        }
    }

    item(key = "discover_top10_header") {
        val vox = VoxTheme.colors
        val themePrimary = MaterialTheme.colorScheme.primary
        VoxChatBlockRow(
            backgroundColor = vox.cardSurface,
            dividerColor = vox.cardBorder,
            modifier = Modifier.testTag("discover_top10_banner")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = themePrimary,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = top10BannerIcon,
                            contentDescription = top10BannerTitle,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = top10BannerTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = top10BannerSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    if (activeTop10Users.isEmpty()) {
        item(key = "discover_top10_empty") {
            VoxChatBlockRow {
                Text(
                    text = "No members found yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp)
                )
            }
        }
    } else {
        itemsIndexed(
            items = activeTop10Users,
            key = { idx, entry -> "top10_${uiState.selectedTop10Mode}_${entry.userId}_$idx" }
        ) { index, entry ->
            DiscoverTop10MemberCard(
                rank = index + 1,
                entry = entry,
                data = data,
                actions = actions,
                uiState = uiState,
                nowMillis = nowMillis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DiscoverTop10MemberCard(
    rank: Int,
    entry: DirectoryEntry,
    data: DiscoverUsersData,
    actions: DiscoverUsersActions,
    uiState: DiscoverUsersUiState,
    nowMillis: Long
) {
    val followerCount = data.followerCountsByUserId[entry.userId] ?: 0
    val hasExactPtt = data.pttUsedSecondsByUserId.containsKey(entry.userId)
    val pttSeconds = data.pttUsedSecondsByUserId[entry.userId] ?: entry.totalTimeSpentSec
    val pttTotalMin = (pttSeconds / 60L).coerceAtLeast(0L)
    val pttMetricLabel = when {
        pttSeconds <= 0L -> if (hasExactPtt) "0m PTT" else "0m"
        pttTotalMin == 0L -> if (hasExactPtt) "<1m PTT" else "<1m"
        pttTotalMin >= 60L -> {
            val hrs = pttTotalMin / 60L
            val rem = pttTotalMin % 60L
            val base = if (rem > 0L) "${hrs}h ${rem}m" else "${hrs}h"
            if (hasExactPtt) "$base PTT" else "$base active"
        }
        else -> if (hasExactPtt) "${pttTotalMin}m PTT" else "${pttTotalMin}m active"
    }
    val joinedMs = data.joinedAtMillisByUserId[entry.userId] ?: 0L
    val newestMetricLabel = remember(joinedMs, entry.updatedAt) {
        val fmt = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
        when {
            joinedMs > 0L -> "Joined ${fmt.format(Date(joinedMs))}"
            entry.updatedAt != null -> "Active ${fmt.format(entry.updatedAt.toDate())}"
            else -> "New member"
        }
    }
    val metricIcon = when (uiState.selectedTop10Mode) {
        1 -> Icons.Rounded.Mic
        2 -> Icons.Rounded.PersonAdd
        else -> Icons.Rounded.Group
    }
    val metricText = when (uiState.selectedTop10Mode) {
        1 -> pttMetricLabel
        2 -> newestMetricLabel
        else -> if (followerCount == 1) "1 follower" else "$followerCount followers"
    }
    val tier = entry.tierEnum()
    val presenceStatus = entry.displayedStatusFor(
        viewerIsStaff = data.staffCapabilities.isStaff,
        nowMillis = nowMillis
    )
    val rankBadgeColor = MaterialTheme.colorScheme.primary
    val giftController = LocalMinutePackGiftController.current
    val vox = VoxTheme.colors

    VoxChatBlockRow(
        backgroundColor = vox.cardSurface,
        dividerColor = vox.cardBorder,
        dividerThickness = 1.dp,
        modifier = Modifier
            .combinedClickable(
                onClick = { uiState.profilePeekUserId = entry.userId },
                onLongClick = {
                    if (entry.userId != data.currentUserId) {
                        giftController?.onOpenGiftForUser(
                            MinutePackGiftTarget(
                                userId = entry.userId,
                                displayName = entry.effectiveDisplayName(),
                                handle = entry.handle
                            )
                        )
                    }
                }
            )
            .testTag("discover_top10_card_$rank")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier.size(42.dp),
                contentAlignment = Alignment.Center
            ) {
                SpeakingAvatarCircle(
                    displayName = entry.effectiveDisplayName(),
                    colorHex = entry.avatarColorHex,
                    speakingLevel = 0f,
                    micActive = false,
                    size = 36.dp,
                    photoBase64 = entry.photoBase64,
                    userId = entry.userId
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = rankBadgeColor,
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .height(17.dp)
                        .widthIn(min = 19.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 3.5.dp)
                    ) {
                        Text(
                            text = "#$rank",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(1.5.dp)
                ) {
                    PresenceStatusDot(
                        status = presenceStatus,
                        size = 7.5.dp,
                        modifier = Modifier.testTag("discover_top10_presence_${entry.userId}")
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = formatStaffPrefixedUsername(
                            name = entry.effectiveDisplayName(),
                            tier = tier,
                            userId = entry.userId
                        ),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        ),
                        color = usernameColor(tier, isPro = entry.isProActive(), userId = entry.userId),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .testTag("discover_top10_name_${entry.userId}")
                    )
                    StaffTierBadge(tier = tier, userId = entry.userId)
                }
                val isCurrentUser = entry.userId == data.currentUserId
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = rankBadgeColor.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = metricIcon,
                                contentDescription = null,
                                tint = rankBadgeColor,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = metricText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = rankBadgeColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (isCurrentUser) {
                        Text(
                            text = "You",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }
            }

            if (entry.userId != data.currentUserId) {
                IconButton(
                    onClick = {
                        actions.onMessageUser(entry.userId, entry.displayName, entry.avatarColorHex, tier)
                    },
                    modifier = Modifier.testTag("discover_top10_chat_${entry.userId}")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ChatBubble,
                                contentDescription = "Chat with ${entry.effectiveDisplayName()}",
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun LazyListScope.discoverStoriesTabItems(
    data: DiscoverUsersData,
    actions: DiscoverUsersActions,
    uiState: DiscoverUsersUiState,
    derived: DiscoverUsersDerived
) {
    item(key = "discover_stories_header") {
        VoxChatBlockRow(
            dividerColor = LiveCoral.copy(alpha = 0.35f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = LiveCoral.copy(alpha = 0.14f),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Discover Stories",
                            tint = LiveCoral,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Discover Stories",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Online & unviewed first · 24h",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { uiState.showAddStorySheet = true }
                        .testTag("discover_add_story_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = LiveCoral
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add Story",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Add Story",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }

    if (data.myUserProfile?.storyFriendsOnly == true) {
        item(key = "discover_stories_privacy_notice") {
            val vox = VoxTheme.colors
            VoxChatBlockRow(
                backgroundColor = ModAmber.copy(alpha = 0.10f).compositeOver(vox.cardSurface),
                dividerColor = ModAmber.copy(alpha = 0.4f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Friends only story privacy",
                        tint = ModAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Your Stories are set to Friends Only in Settings, so they stay private on Chats and never appear in public Discovery.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }

    if (derived.discoveryStoryGroups.isEmpty()) {
        item(key = "discover_stories_empty") {
            VoxChatBlockRow {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "No public stories",
                        tint = LiveCoral,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = if (uiState.searchQuery.isNotBlank()) "No Stories match \"${uiState.searchQuery}\"" else "No public Stories right now",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Post a photo, text card, or short video clip so new people can discover your profile. Stories auto-delete after 24 hours.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = { uiState.showAddStorySheet = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = LiveCoral),
                        modifier = Modifier.testTag("discover_empty_add_story_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share Your Story", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    } else {
        val visibleStories = derived.discoveryStoryGroups.take(uiState.visibleStoriesCount)
        val storyRows = visibleStories.chunked(2)
        itemsIndexed(
            items = storyRows,
            key = { rowIdx, row ->
                "discover_story_row_${rowIdx}_${row.joinToString("_") { it.authorId }}"
            }
        ) { rowIdx, rowGroups ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowGroups.forEachIndexed { colIdx, group ->
                    val flatIndex = rowIdx * 2 + colIdx
                    DiscoveryStoryCard(
                        group = group,
                        isMine = group.authorId == data.currentUserId,
                        onOpenStory = { uiState.viewingStoryGroupIndex = flatIndex },
                        onOpenProfile = { uiState.profilePeekUserId = group.authorId },
                        onMessageAuthor = {
                            actions.onMessageUser(group.authorId, group.authorName, group.authorColorHex, group.authorTier)
                        },
                        onReportStory = if (group.authorId != data.currentUserId && actions.onReportContent != null) {
                            { reportedStory ->
                                uiState.reportTarget = ReportContentTarget(
                                    post = reportedStory,
                                    contentTypeLabel = "Story"
                                )
                            }
                        } else null,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowGroups.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
        if (visibleStories.size < derived.discoveryStoryGroups.size) {
            item(key = "discover_stories_load_more") {
                DiscoverLoadMoreFooter(
                    shownCount = visibleStories.size,
                    totalCount = derived.discoveryStoryGroups.size,
                    noun = "stories",
                    testTag = "discover_stories_load_more_button",
                    onLoadMore = {
                        uiState.visibleStoriesCount = (uiState.visibleStoriesCount + DISCOVER_PAGE_SIZE)
                            .coerceAtMost(derived.discoveryStoryGroups.size)
                    }
                )
            }
        }
    }
}

@Composable
private fun DiscoverLoadMoreFooter(
    shownCount: Int,
    totalCount: Int,
    noun: String,
    testTag: String,
    pageSize: Int = DISCOVER_PAGE_SIZE,
    onLoadMore: () -> Unit
) {
    val remaining = (totalCount - shownCount).coerceAtLeast(0)
    val nextBatch = remaining.coerceAtMost(pageSize)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        OutlinedButton(
            onClick = onLoadMore,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag(testTag)
        ) {
            Text(
                text = "Showing $shownCount of $totalCount $noun · Load $nextBatch more",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

private fun Color.contrastingForeground(): Color =
    if (this == Color.Unspecified) Color.White else if (luminance() > 0.5f) VoxInkPrimary else Color.White

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DiscoverUserCard(
    entry: DirectoryEntry,
    presenceStatus: PresenceStatus,
    idleLastSeenText: String? = null,
    staffTrueOnlineHiddenLabel: String? = null,
    currentUserId: String,
    friendship: Friendship?,
    onClickProfile: () -> Unit,
    onSendFriendRequest: () -> Unit,
    onAcceptFriendRequest: (Friendship) -> Unit,
    onMessageUser: () -> Unit
) {
    val tier = entry.tierEnum()
    val isPromoted = entry.isProfileBoosted()
    val giftController = LocalMinutePackGiftController.current
    val vox = VoxTheme.colors
    val rowBg = if (isPromoted) {
        vox.streakBadge.container.copy(alpha = 0.32f).compositeOver(vox.cardSurface)
    } else {
        vox.cardSurface
    }
    VoxChatBlockRow(
        backgroundColor = rowBg,
        dividerColor = if (isPromoted) vox.streakBadge.border else vox.cardBorder,
        dividerThickness = if (isPromoted) 1.25.dp else 1.dp,
        modifier = Modifier
            .combinedClickable(
                onClick = onClickProfile,
                onLongClick = {
                    if (entry.userId != currentUserId) {
                        giftController?.onOpenGiftForUser(
                            MinutePackGiftTarget(
                                userId = entry.userId,
                                displayName = entry.effectiveDisplayName(),
                                handle = entry.handle
                            )
                        )
                    }
                }
            )
            .testTag("discover_user_card_${entry.userId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.size(36.dp)) {
                SpeakingAvatarCircle(
                    displayName = entry.effectiveDisplayName(),
                    colorHex = entry.avatarColorHex,
                    speakingLevel = 0f,
                    micActive = false,
                    size = 36.dp,
                    photoBase64 = entry.photoBase64,
                    userId = entry.userId
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(1.5.dp)
                ) {
                    PresenceStatusDot(
                        status = presenceStatus,
                        size = 7.dp,
                        modifier = Modifier.testTag("discover_user_presence_${entry.userId}")
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = formatStaffPrefixedUsername(
                            name = entry.effectiveDisplayName(),
                            tier = tier,
                            userId = entry.userId
                        ),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        ),
                        color = usernameColor(tier, isPro = entry.isProActive(), userId = entry.userId),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isPromoted) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ModAmber.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "BOOST",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 8.sp
                                ),
                                color = ModAmber,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                    StaffTierBadge(tier = tier, userId = entry.userId)
                }

                val demoParts = buildList {
                    if (entry.effectiveAge() >= 18) add("${entry.effectiveAge()}")
                    if (entry.sexEnum() != UserSex.UNSPECIFIED) add(entry.sexEnum().label)
                }
                val metaText = demoParts.joinToString(" · ")
                val dmPolicy = entry.dmPolicyEnum()

                if (metaText.isNotBlank() || dmPolicy != DmPolicy.OPEN) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (metaText.isNotBlank()) {
                            Text(
                                text = metaText,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                        when (dmPolicy) {
                            DmPolicy.FRIENDS_ONLY -> {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "Friends DM",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 9.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp)
                                    )
                                }
                            }
                            DmPolicy.PAID -> {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = ModAmber.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "\$5 DM",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp
                                        ),
                                        color = ModAmber,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp)
                                    )
                                }
                            }
                            DmPolicy.DISABLED -> {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = "DMs Off",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp)
                                    )
                                }
                            }
                            DmPolicy.OPEN -> Unit
                        }
                    }
                }

                if (!staffTrueOnlineHiddenLabel.isNullOrBlank()) {
                    Text(
                        text = staffTrueOnlineHiddenLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp
                        ),
                        color = PresenceOnlineGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else if (presenceStatus == PresenceStatus.IDLE && !idleLastSeenText.isNullOrBlank()) {
                    Text(
                        text = "Idle · $idleLastSeenText",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.sp
                        ),
                        color = ModAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else if (entry.bio.isNotBlank()) {
                    Text(
                        text = entry.bio,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (entry.userId == currentUserId) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Text(
                        text = "You",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.5.sp
                        ),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(0.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when {
                    friendship == null -> {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onSendFriendRequest)
                                .padding(horizontal = 2.dp)
                                .testTag("discover_add_friend_${entry.userId}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PersonAdd,
                                        contentDescription = "Add ${entry.displayName}",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Add",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    friendship.isAccepted() -> {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Friends",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(2.5.dp))
                                Text(
                                    text = "Friends",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.5.sp
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    friendship.isIncomingFor(currentUserId) -> {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onAcceptFriendRequest(friendship) }
                                .padding(horizontal = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Accept friend request",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Accept",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.HourglassTop,
                                    contentDescription = "Pending",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(2.5.dp))
                                Text(
                                    text = "Pending",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onMessageUser,
                    modifier = Modifier.testTag("discover_message_${entry.userId}")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ChatBubble,
                                contentDescription = "Message ${entry.displayName}",
                                tint = MaterialTheme.colorScheme.primary,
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

@Composable
internal fun DiscoverCollapsibleFilterSection(
    title: String,
    activeFilterCount: Int,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onClear: () -> Unit,
    toggleTestTag: String,
    clearTestTag: String,
    content: @Composable () -> Unit
) {
    val vox = VoxTheme.colors
    VoxChatBlockRow(
        dividerColor = if (activeFilterCount > 0) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        } else {
            vox.cardBorder
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onToggleExpanded)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag(toggleTestTag),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Filters",
                        tint = if (activeFilterCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (activeFilterCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "$activeFilterCount active",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (activeFilterCount > 0) {
                        TextButton(
                            onClick = onClear,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(26.dp)
                                .testTag(clearTestTag)
                        ) {
                            Text("Clear", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = if (expanded) "Hide filters" else "Show filters",
                                tint = if (expanded) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    content()
                }
            }
        }
    }
}
