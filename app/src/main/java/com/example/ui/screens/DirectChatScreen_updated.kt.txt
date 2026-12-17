// Updated DmChatTopHeaderBar snippet for DirectChatScreen.kt
// Renders the right-side header icons and the second toolbar row even while `thread` is still loading
// (as long as `!isVoxOfficial`), using safe fallbacks for `isGroup` and `thread` state.

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DmChatTopHeaderBar(
    thread: DirectThread?,
    currentUserId: String,
    isVoxOfficial: Boolean,
    isAppStaff: Boolean,
    isGroup: Boolean,
    isGroupAdmin: Boolean,
    amIKicked: Boolean,
    isBlockedThread: Boolean,
    otherUid: String,
    otherName: String,
    otherColorHex: String,
    otherPhotoBase64: String,
    otherTier: StaffTier,
    otherDisplayedStatus: PresenceStatus,
    otherHidingTrueOnline: Boolean,
    directoryByUid: Map<String, DirectoryEntry>,
    isInCall: Boolean,
    isMicActive: Boolean,
    isCamActive: Boolean,
    isConnectingCall: Boolean,
    isListenOnlyVoiceCall: Boolean,
    isOutgoingRinging: Boolean,
    isMutualPttActive: Boolean,
    isMyPttEnabled: Boolean,
    isOtherPttEnabled: Boolean,
    canUseGroupPtt: Boolean,
    isThisThreadTransmitting: Boolean,
    isVolumeDownPttEnabled: Boolean,
    showTopActionsPanel: Boolean,
    showQuickVolumeControl: Boolean,
    onBack: () -> Unit,
    onHeaderProfileClick: () -> Unit,
    onHeaderProfileLongClick: (() -> Unit)? = null,
    onOpenUserList: () -> Unit,
    onSendPingKnock: () -> Unit = {},
    onOpenPriorityChirp: () -> Unit = {},
    onOpenAddPersonSheet: () -> Unit = {},
    onToggleTopActions: () -> Unit,
    onMicCallToggle: () -> Unit,
    onVideoCallToggle: () -> Unit,
    onToggleDmPtt: () -> Unit,
    onAudioRouteSwitched: (String) -> Unit,
    onToggleVolumeControl: () -> Unit,
    isSupportOnly: Boolean = false,
    onRequestHelpOrAdmin: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val showToolbarActions = !isVoxOfficial && !amIKicked && !isBlockedThread

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 2.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 38.dp, height = 48.dp)
                .clip(CircleShape)
                .clickable(onClick = onBack)
                .testTag("dm_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back to Chats",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
        }

        val isGiftReceived = thread?.isGiftReceivedThread() == true
        val headerProfileEnabled = (!isGiftReceived && isVoxOfficial && isAppStaff) || (!isVoxOfficial && (isGroup || otherUid.isNotBlank()))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .combinedClickable(
                    enabled = headerProfileEnabled,
                    onClick = { onHeaderProfileClick() },
                    onLongClick = onHeaderProfileLongClick?.let { longClick ->
                        {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            longClick()
                        }
                    }
                )
                .padding(end = 4.dp)
                .testTag("dm_header_profile_link")
        ) {
            Box(modifier = Modifier.size(36.dp)) {
                if (isVoxOfficial) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isGiftReceived) ModAmber else SnapBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isGiftReceived) Icons.Rounded.CardGiftcard else Icons.Rounded.Verified,
                            contentDescription = if (isGiftReceived) "Gift Received" else "Official VOX Message",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else if (isGroup) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = "Group chat",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else {
                    SpeakingAvatarCircle(
                        displayName = otherName,
                        colorHex = otherColorHex,
                        speakingLevel = 0f,
                        micActive = isInCall && isMicActive,
                        size = 36.dp,
                        photoBase64 = otherPhotoBase64,
                        userId = otherUid
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(1.5.dp)
                    ) {
                        PresenceStatusDot(
                            status = otherDisplayedStatus,
                            size = 9.dp,
                            modifier = Modifier.testTag("dm_header_presence_dot")
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(7.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                val effectiveHeaderTier = if (isGroup || isVoxOfficial) {
                    StaffTier.USER
                } else {
                    resolveEffectiveStaffTier(tier = otherTier, userId = otherUid)
                }
                val displayHeaderName = if (isGroup || isVoxOfficial) {
                    otherName
                } else {
                    formatStaffPrefixedUsername(
                        name = otherName,
                        tier = effectiveHeaderTier,
                        userId = otherUid
                    )
                }
                Text(
                    text = displayHeaderName,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp
                    ),
                    color = when {
                        isGiftReceived -> ModAmber
                        isVoxOfficial -> SnapBlue
                        isGroup -> MaterialTheme.colorScheme.onSurface
                        else -> usernameColor(effectiveHeaderTier, userId = otherUid)
                    },
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .openReportUsernameBorder(if (!isGroup && !isVoxOfficial) otherUid else null)
                        .testTag("dm_header_username")
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (isVoxOfficial) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = (if (isGiftReceived) ModAmber else SnapBlue).copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = if (isGiftReceived) "GIFT" else "OFFICIAL",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 9.sp
                                ),
                                color = if (isGiftReceived) ModAmber else SnapBlue,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    val showOutgoingRingState = isOutgoingRinging ||
                        (thread?.isOutgoingVoiceCallRingingFor(currentUserId) == true)
                    Text(
                        text = when {
                            isGiftReceived -> "VOX Gift Relay · No replies"
                            isVoxOfficial && isAppStaff -> "Staff can chime in"
                            isVoxOfficial -> "Announcements"
                            showOutgoingRingState -> "Ringing…"
                            isListenOnlyVoiceCall -> "Live Call · Listen Only"
                            isInCall -> "Live Call"
                            isMutualPttActive -> "Live PTT"
                            isGroup -> "${thread?.participantIds?.size ?: 0} members"
                            otherHidingTrueOnline -> "Online"
                            else -> otherDisplayedStatus.label
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = when {
                            isGiftReceived -> ModAmber
                            isVoxOfficial -> SnapBlue
                            showOutgoingRingState -> ModAmber
                            isInCall || isListenOnlyVoiceCall || isMutualPttActive -> SafetyEmerald
                            !isGroup && otherDisplayedStatus == PresenceStatus.ONLINE -> PresenceOnlineGreen
                            !isGroup && otherDisplayedStatus == PresenceStatus.IDLE -> ModAmber
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (!isGroup && showToolbarActions) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 40.dp, height = 48.dp)
                        .clip(CircleShape)
                        .clickable { onSendPingKnock() }
                        .testTag("dm_header_ping_knock_button")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Sensors,
                                contentDescription = "Ping friend to talk",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 40.dp, height = 48.dp)
                        .clip(CircleShape)
                        .clickable { onOpenPriorityChirp() }
                        .testTag("dm_header_priority_chirp_button")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = "Priority Chirp",
                                tint = ModAmber,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (showToolbarActions) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 40.dp, height = 48.dp)
                        .clip(CircleShape)
                        .clickable { onOpenAddPersonSheet() }
                        .testTag("dm_header_add_friend_button")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add friend to group",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            if (!isGiftReceived && (!isVoxOfficial || isAppStaff)) {
                val memberCount = if (thread != null) {
                    computeDmUserListMemberIds(
                        thread = thread,
                        directoryKeys = directoryByUid.keys,
                        currentUserId = currentUserId,
                        isMassVoxStaffList = isVoxOfficial && isAppStaff
                    ).size
                } else {
                    2
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 40.dp, height = 48.dp)
                        .clip(CircleShape)
                        .clickable { onOpenUserList() }
                        .testTag("dm_open_user_list_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Groups,
                                    contentDescription = "Open user list ($memberCount)",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .heightIn(min = 14.dp)
                        ) {
                            Text(
                                text = "$memberCount",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 8.5.sp
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 3.5.dp, vertical = 0.5.dp)
                            )
                        }
                    }
                }
            }

            if (showToolbarActions) {
                val hasLiveAudio = isInCall || isMicActive || isCamActive || isMutualPttActive || isMyPttEnabled
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 40.dp, height = 48.dp)
                        .clip(CircleShape)
                        .clickable { onToggleTopActions() }
                        .testTag("dm_toggle_top_actions_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Surface(
                            shape = CircleShape,
                            color = if (showTopActionsPanel) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (showTopActionsPanel) {
                                        Icons.Rounded.KeyboardArrowUp
                                    } else {
                                        Icons.Rounded.KeyboardArrowDown
                                    },
                                    contentDescription = if (showTopActionsPanel) {
                                        "Collapse chat menu"
                                    } else {
                                        "Expand chat menu"
                                    },
                                    tint = if (showTopActionsPanel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        if (hasLiveAudio && !showTopActionsPanel) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (isThisThreadTransmitting || isMicActive) LiveCoral else SafetyEmerald)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showToolbarActions) {
        val isRingingOutgoingNow = isOutgoingRinging ||
            (thread?.isOutgoingVoiceCallRingingFor(currentUserId) == true)
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            DmHeaderCompactIconButton(
                icon = when {
                    isRingingOutgoingNow -> Icons.Rounded.CallEnd
                    isMicActive -> Icons.Rounded.Mic
                    else -> Icons.Rounded.Call
                },
                contentDescription = when {
                    isRingingOutgoingNow -> "Cancel Ringing Call"
                    isMicActive -> "Mute Voice Call"
                    else -> "Voice Call"
                },
                containerColor = when {
                    isRingingOutgoingNow -> LiveCoral
                    isMicActive && isGroupAdmin -> ModAmber
                    isMicActive -> SafetyEmerald
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                },
                contentColor = if (isRingingOutgoingNow || isMicActive) Color.White else MaterialTheme.colorScheme.primary,
                enabled = !isConnectingCall,
                circleSize = 36.dp,
                touchWidth = 48.dp,
                iconSize = 19.dp,
                testTag = "dm_mic_call_button",
                onClick = onMicCallToggle
            )

            DmHeaderCompactIconButton(
                icon = Icons.Rounded.Videocam,
                contentDescription = if (isCamActive) "Turn off Video Call" else "Video Call",
                containerColor = if (isCamActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = if (isCamActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                enabled = !isConnectingCall,
                circleSize = 36.dp,
                touchWidth = 48.dp,
                iconSize = 19.dp,
                testTag = "dm_video_call_button",
                onClick = onVideoCallToggle
            )

            DmHeaderCompactIconButton(
                icon = if (!canUseGroupPtt && !isMyPttEnabled) Icons.Rounded.MicOff else Icons.Rounded.RecordVoiceOver,
                contentDescription = when {
                    isMutualPttActive -> "PTT Live — tap to leave"
                    isMyPttEnabled -> "PTT Ready — tap to turn off"
                    isOtherPttEnabled -> "Join PTT"
                    else -> "Join PTT"
                },
                containerColor = when {
                    !canUseGroupPtt && !isMyPttEnabled -> MaterialTheme.colorScheme.surfaceVariant
                    isMutualPttActive && isGroupAdmin -> ModAmber
                    isMutualPttActive -> SafetyEmerald
                    isMyPttEnabled -> MaterialTheme.colorScheme.primary
                    isOtherPttEnabled -> ModAmber.copy(alpha = 0.22f)
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                },
                contentColor = when {
                    !canUseGroupPtt && !isMyPttEnabled -> MaterialTheme.colorScheme.onSurfaceVariant
                    isMutualPttActive -> Color.White
                    isMyPttEnabled -> MaterialTheme.colorScheme.onPrimary
                    isOtherPttEnabled -> ModAmber
                    else -> MaterialTheme.colorScheme.primary
                },
                borderColor = if (isOtherPttEnabled && !isMyPttEnabled) ModAmber.copy(alpha = 0.65f) else null,
                circleSize = 36.dp,
                touchWidth = 48.dp,
                iconSize = 19.dp,
                testTag = "dm_toggle_ptt_button",
                onClick = onToggleDmPtt
            )

            AudioOutputSwitcherButton(
                testTag = "dm_topbar_audio_output_button",
                isAudioSessionActive = isInCall || isListenOnlyVoiceCall || isMutualPttActive || isRingingOutgoingNow,
                circleSize = 36.dp,
                touchWidth = 48.dp,
                iconSize = 19.dp,
                onRouteSwitched = { route -> onAudioRouteSwitched(route.label) }
            )

            if (isVolumeDownPttEnabled) {
                DmHeaderCompactIconButton(
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = if (showQuickVolumeControl) "Hide volume controls" else "Adjust volume",
                    containerColor = if (showQuickVolumeControl) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (showQuickVolumeControl) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                    circleSize = 36.dp,
                    touchWidth = 48.dp,
                    iconSize = 19.dp,
                    testTag = "dm_volume_control_toggle_button",
                    onClick = onToggleVolumeControl
                )
            }

            if (isSupportOnly) {
                val adminAlreadyRequested = thread?.isAdminEscalationRequested() == true
                DmHeaderCompactIconButton(
                    icon = Icons.Rounded.AdminPanelSettings,
                    contentDescription = "Request Admin to DM",
                    containerColor = if (adminAlreadyRequested) LiveCoral else LiveCoral.copy(alpha = 0.16f),
                    contentColor = if (adminAlreadyRequested) Color.White else LiveCoral,
                    borderColor = LiveCoral.copy(alpha = 0.65f),
                    circleSize = 36.dp,
                    touchWidth = 48.dp,
                    iconSize = 19.dp,
                    testTag = "dm_header_request_admin_button",
                    onClick = onRequestHelpOrAdmin
                )
            } else if (!isAppStaff) {
                val helpActive = thread?.staffHelpRequested == true
                DmHeaderCompactIconButton(
                    icon = Icons.Rounded.SupportAgent,
                    contentDescription = if (helpActive) "Staff & Admin Help Active" else "Request Staff & Admin Help",
                    containerColor = if (helpActive) SafetyEmerald else ModAmber.copy(alpha = 0.16f),
                    contentColor = if (helpActive) Color.White else ModAmber,
                    borderColor = (if (helpActive) SafetyEmerald else ModAmber).copy(alpha = 0.65f),
                    circleSize = 36.dp,
                    touchWidth = 48.dp,
                    iconSize = 19.dp,
                    testTag = "dm_header_request_help_button",
                    onClick = onRequestHelpOrAdmin
                )
            }
        }
    }
}
