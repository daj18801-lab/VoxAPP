package com.example.widget

import android.appwidget.AppWidgetManager
import android.graphics.BitmapFactory
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DirectChatFastCache
import com.example.data.DirectMessage
import com.example.data.DirectThread
import com.example.data.LiveDisplayNameRegistry
import com.example.data.StaffTier
import com.example.data.VoxStageRepository
import com.example.notifications.DirectMessageNotificationHelper
import com.example.notifications.FriendCustomizationPrefs
import com.example.notifications.LockScreenRecentDm
import com.example.resolveFirestoreInstance
import com.example.ui.theme.AppThemeOption
import com.example.ui.theme.PresenceOnlineGreen
import com.example.ui.theme.VoxStageTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Compact translucent floating quick-reply dialog launched from the VOX home-screen widget's
 * Quick Message bar so users can type and send a DM immediately with the soft keyboard open,
 * then refresh the widget card state.
 */
class VoxPttWidgetQuickReplyActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val appWidgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        val config = VoxPttWidgetStore.getConfig(this, appWidgetId)
        val fallbackThreadId = intent?.getStringExtra(DirectMessageNotificationHelper.EXTRA_DM_THREAD_ID).orEmpty()
        val resolvedThreadId = config?.threadId?.ifBlank { fallbackThreadId } ?: fallbackThreadId

        if (resolvedThreadId.isBlank()) {
            finish()
            return
        }

        setContent {
            VoxStageTheme(
                darkTheme = false,
                themeOption = AppThemeOption.PURE_WHITE_BLUE
            ) {
                WidgetQuickReplyOverlay(
                    config = config,
                    threadId = resolvedThreadId,
                    appWidgetId = appWidgetId,
                    onDismiss = { finish() },
                    onSent = {
                        VoxPttWidgetProvider.updateSingleWidget(this, appWidgetId)
                        Toast.makeText(this, "Sent!", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                )
            }
        }
    }
}

@Composable
private fun WidgetQuickReplyOverlay(
    config: VoxPttWidgetConfig?,
    threadId: String,
    appWidgetId: Int,
    onDismiss: () -> Unit,
    onSent: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    var messageText by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val displayHandle = remember(config) {
        val raw = config?.targetHandle?.trim()?.trimStart('@').orEmpty()
        when {
            config?.isGroup == true -> config.targetDisplayName.ifBlank { "Group Chat" }
            raw.isNotBlank() -> "@$raw"
            config?.targetDisplayName?.isNotBlank() == true -> "@${config.targetDisplayName.trimStart('@')}"
            else -> "@Derek"
        }
    }

    val avatarBitmap = remember(config?.targetAvatarUrl) {
        val source = config?.targetAvatarUrl.orEmpty().trim()
        if (!source.startsWith("file://")) null
        else runCatching {
            val file = File(source.removePrefix("file://"))
            if (file.exists() && file.length() > 0L) {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, opts)
                var sample = 1
                while ((opts.outHeight / 2) / sample >= 120 && (opts.outWidth / 2) / sample >= 120) {
                    sample *= 2
                }
                BitmapFactory.decodeFile(
                    file.absolutePath,
                    BitmapFactory.Options().apply { inSampleSize = sample.coerceAtLeast(1) }
                )?.asImageBitmap()
            } else null
        }.getOrNull()
    }

    LaunchedEffect(Unit) {
        delay(80L)
        runCatching {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    fun submitReply() {
        val trimmed = messageText.trim()
        if (trimmed.isEmpty() || isSending) return
        isSending = true
        errorMessage = null
        scope.launch {
            val result = sendWidgetQuickReply(
                appContext = context.applicationContext,
                appWidgetId = appWidgetId,
                config = config,
                threadId = threadId,
                text = trimmed
            )
            if (result.isSuccess) {
                onSent()
            } else {
                isSending = false
                errorMessage = result.exceptionOrNull()?.message?.take(80)
                    ?: "Could not send message. Please try again."
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x660F172A))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onDismiss
            )
            .imePadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 20.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 10.dp,
            border = BorderStroke(1.2.dp, Color(0xFFD6E6FF)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = {}
                )
                .testTag("widget_quick_reply_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(38.dp)) {
                        val accentColor = remember(config?.avatarColorHex) {
                            runCatching {
                                Color(android.graphics.Color.parseColor(config?.avatarColorHex ?: "#1E3A5F"))
                            }.getOrElse { Color(0xFF1E3A5F) }
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(accentColor),
                            contentAlignment = Alignment.Center
                        ) {
                            if (avatarBitmap != null) {
                                Image(
                                    bitmap = avatarBitmap,
                                    contentDescription = displayHandle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                val initials = remember(displayHandle) {
                                    displayHandle.trimStart('@').take(2).uppercase().ifBlank { "DK" }
                                }
                                Text(
                                    text = initials,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .padding(1.8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(if (config?.isOnline == true) PresenceOnlineGreen else Color(0xFF94A3B8))
                            )
                        }
                    }

                    Spacer(Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayHandle,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (config?.isOnline == true) "Online • Quick message" else "Quick message",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (config?.isOnline == true) Color(0xFF059669) else Color(0xFF64748B)
                            ),
                            maxLines = 1
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("widget_quick_reply_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close quick reply",
                            tint = Color(0xFF64748B)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = messageText,
                        onValueChange = {
                            if (it.length <= 500) {
                                messageText = it
                                errorMessage = null
                            }
                        },
                        enabled = !isSending,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.ptt_widget_quick_msg_hint),
                                color = Color(0xFF64748B),
                                fontSize = 14.sp
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(22.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFFF1F5F9),
                            unfocusedContainerColor = Color(0xFFF1F5F9),
                            focusedBorderColor = Color(0xFF1D72F3),
                            unfocusedBorderColor = Color(0xFFE2E8F0),
                            focusedTextColor = Color(0xFF0F172A),
                            unfocusedTextColor = Color(0xFF0F172A),
                            cursorColor = Color(0xFF1D72F3)
                        ),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Send
                        ),
                        keyboardActions = KeyboardActions(onSend = { submitReply() }),
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester)
                            .testTag("widget_quick_reply_input")
                    )

                    val canSend = messageText.isNotBlank() && !isSending
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(enabled = canSend, onClick = ::submitReply)
                            .testTag("widget_quick_reply_send"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(
                                    if (canSend) {
                                        Brush.linearGradient(listOf(Color(0xFF2A84FF), Color(0xFF155FD6)))
                                    } else {
                                        Brush.linearGradient(listOf(Color(0xFFCBD5E1), Color(0xFF94A3B8)))
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSending) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Send,
                                    contentDescription = stringResource(R.string.ptt_widget_quick_send_desc),
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = errorMessage.orEmpty(),
                        color = Color(0xFFDC2638),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }
        }
    }
}

private suspend fun sendWidgetQuickReply(
    appContext: android.content.Context,
    appWidgetId: Int,
    config: VoxPttWidgetConfig?,
    threadId: String,
    text: String
): Result<Unit> = withContext(Dispatchers.IO) {
    try {
        val uid = Firebase.auth.currentUser?.uid
            ?: return@withContext Result.failure(IllegalStateException("Sign in to VOX first."))
        val dbId = appContext.getString(R.string.firestore_database_id)
        val db = resolveFirestoreInstance(appContext, dbId)
        val threadRef = db.collection("directThreads").document(threadId)
        val thread = runCatching {
            threadRef.get().await().toObject(
                DirectThread::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )?.copy(id = threadId)
        }.getOrNull() ?: DirectChatFastCache.getThread(uid, threadId)
            ?: return@withContext Result.failure(IllegalStateException("Conversation not found."))

        if (thread.voxOfficial || !thread.participantIds.contains(uid)) {
            return@withContext Result.failure(IllegalStateException("Cannot message this chat."))
        }
        if (thread.hasAnyBlock() || thread.isUserKicked(uid)) {
            return@withContext Result.failure(IllegalStateException("Messaging is restricted in this chat."))
        }

        val profileSnap = runCatching { db.collection("users").document(uid).get().await() }.getOrNull()
        val staffSnap = runCatching { db.collection("staffRoles").document(uid).get().await() }.getOrNull()
        val realTier = StaffTier.fromRaw(staffSnap?.getString("staffTier"))
        val senderName = profileSnap?.getString("customDisplayName")?.trim()?.takeIf { it.isNotBlank() }
            ?: profileSnap?.getString("displayName")?.trim()?.takeIf { it.isNotBlank() }
            ?: Firebase.auth.currentUser?.displayName?.trim()?.takeIf { it.isNotBlank() }
            ?: "Member"
        val senderTier = when (profileSnap?.getString("customMembershipTier")?.trim()?.uppercase()) {
            "ADMIN" -> if (realTier == StaffTier.ADMIN) StaffTier.ADMIN else realTier
            "SUPPORT" -> if (realTier.isStaff()) StaffTier.SUPPORT else StaffTier.USER
            "FREE", "PRO", "VIP_PRO", "BUSINESS" -> StaffTier.USER
            else -> realTier
        }
        val cleanText = text.trim().take(DirectMessage.maxMessageLengthFor(realTier))
        val repo = VoxStageRepository(db, Firebase.auth)
        val sendResult = repo.sendDirectMessage(
            thread = thread,
            senderName = senderName,
            senderTier = realTier,
            text = cleanText,
            displayedSenderTier = senderTier
        )
        if (sendResult.isFailure) return@withContext sendResult

        val formattedPreview = "You: $cleanText".take(72)
        if (config != null) {
            VoxPttWidgetStore.saveConfig(
                appContext,
                config.copy(
                    recentMessagePreview = formattedPreview,
                    lastUpdatedMs = System.currentTimeMillis()
                )
            )
        }
        val isGroupThread = thread.isGroupConversation()
        val peerUid = if (isGroupThread) "" else thread.otherUserId(uid)
        val resolvedTitle = when {
            isGroupThread -> thread.lockScreenGroupTitle(uid) { pid, name ->
                FriendCustomizationPrefs.resolveDisplayName(appContext, pid, name)
            }.ifBlank { config?.targetDisplayName ?: "Group Chat" }
            else -> {
                val base = thread.otherName(uid).ifBlank { config?.targetDisplayName ?: "Friend" }
                if (peerUid.isNotBlank()) FriendCustomizationPrefs.resolveDisplayName(appContext, peerUid, base) else base
            }
        }
        val resolvedPeerTier = if (isGroupThread || peerUid.isBlank()) {
            StaffTier.USER
        } else {
            LiveDisplayNameRegistry.resolveTier(peerUid, thread.otherTier(uid))
        }
        runCatching {
            DirectMessageNotificationHelper.updateRecentDmWithSentMessage(
                appContext,
                LockScreenRecentDm(
                    threadId = threadId,
                    senderId = uid,
                    senderName = "You",
                    threadTitle = resolvedTitle,
                    messageText = formattedPreview,
                    timestampMillis = System.currentTimeMillis(),
                    isGroup = isGroupThread,
                    voxOfficial = false,
                    senderTier = senderTier.name,
                    peerTier = resolvedPeerTier.name,
                    peerUserId = peerUid,
                    participantCount = thread.participantIds.size.coerceAtLeast(if (isGroupThread) 3 else 2)
                )
            )
        }
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            VoxPttWidgetProvider.updateSingleWidget(appContext, appWidgetId)
        } else {
            VoxPttWidgetProvider.requestUpdate(appContext)
        }
        Result.success(Unit)
    } catch (c: CancellationException) {
        throw c
    } catch (err: Exception) {
        Result.failure(err)
    }
}
