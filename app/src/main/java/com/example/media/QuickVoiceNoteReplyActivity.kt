package com.example.media

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.DirectMessage
import com.example.data.DirectThread
import com.example.data.PttInvite
import com.example.data.StaffTier
import com.example.ui.theme.VoxStageTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Lightweight, lockscreen-capable quick voice-note recorder launched directly when a recipient
 * taps "Leave Voice Note" on a Live PTT Invite (from notification, widget, lockscreen, or in-app).
 * Records a voice note and posts it straight into the target DM thread without starting Live PTT.
 */
class QuickVoiceNoteReplyActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        val dmId = intent.getStringExtra(EXTRA_DM_ID).orEmpty().trim()
        val inviteId = intent.getStringExtra(EXTRA_INVITE_ID).orEmpty().trim()
        val recipientLabel = intent.getStringExtra(EXTRA_RECIPIENT_LABEL).orEmpty().ifBlank { "Chat" }
        val alreadyRecordedResponse = intent.getBooleanExtra(EXTRA_RESPONSE_ALREADY_RECORDED, false)

        if (dmId.isBlank()) {
            finish()
            return
        }

        setContent {
            VoxStageTheme {
                QuickVoiceNoteReplySheet(
                    dmId = dmId,
                    inviteId = inviteId,
                    recipientLabel = recipientLabel,
                    alreadyRecordedResponse = alreadyRecordedResponse,
                    onSendVoiceNote = { audioBase64, durationSec ->
                        sendQuickVoiceNoteToDm(dmId, audioBase64, durationSec)
                    },
                    onDismiss = { finish() }
                )
            }
        }
    }

    private suspend fun sendQuickVoiceNoteToDm(
        dmId: String,
        audioBase64: String,
        durationSec: Long
    ): Result<Unit> {
        val uid = Firebase.auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in to VOX first."))
        return try {
            val db = FirebaseFirestore.getInstance(getString(R.string.firestore_database_id))
            val threadRef = db.collection("directThreads").document(dmId)
            val snap = threadRef.get().await()
            val thread = snap.toObject(DirectThread::class.java)?.copy(id = snap.id)
                ?: return Result.failure(IllegalStateException("Chat not found."))

            val threadSelfName = thread.participantNamesById[uid].orEmpty()
                .ifBlank { if (thread.userAId == uid) thread.userAName else if (thread.userBId == uid) thread.userBName else "" }
            val senderName = threadSelfName
                .ifBlank { Firebase.auth.currentUser?.displayName.orEmpty() }
                .ifBlank { "Member" }
                .take(40)
            val safeDur = durationSec.coerceIn(1L, VoiceNoteRecorder.VIP_PRO_MAX_DURATION_SECONDS.toLong())
            val mins = safeDur / 60L
            val secs = safeDur % 60L
            val durText = if (mins > 0L) String.format("%d:%02d", mins, secs) else "${secs}s"
            val label = "🎙️ Voice note ($durText)"

            val msgRef = threadRef.collection("messages").document()
            val msgPayload = mutableMapOf<String, Any>(
                "threadId" to dmId,
                "participantIds" to thread.participantIds,
                "senderId" to uid,
                "senderName" to senderName,
                "senderTier" to StaffTier.USER.name,
                "text" to label,
                "audioBase64" to audioBase64,
                "audioDurationSec" to safeDur,
                "messageType" to DirectMessage.TYPE_TEXT,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (thread.companyOwnerId.isNotBlank()) {
                msgPayload["companyOwnerId"] = thread.companyOwnerId
            }
            if (thread.disappearingDurationSec > 0L) {
                msgPayload["expiresAtMillis"] = System.currentTimeMillis() + (thread.disappearingDurationSec * 1000L)
            }

            val unreadRecipients = thread.participantIds.filter { it != uid }
            val threadUpdate = mapOf(
                "lastMessageText" to label,
                "lastMessageSenderId" to uid,
                "unreadByUserIds" to unreadRecipients,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(msgRef, msgPayload)
            batch.update(threadRef, threadUpdate)
            batch.commit().await()
            UsageQuotaManager.recordVoiceNoteSent(applicationContext)
            Toast.makeText(applicationContext, getString(R.string.quick_voice_note_sent_toast), Toast.LENGTH_SHORT).show()
            Result.success(Unit)
        } catch (err: Exception) {
            Log.w(TAG, "Failed sending quick voice note to $dmId", err)
            Result.failure(err)
        }
    }

    companion object {
        private const val TAG = "QuickVoiceNoteReplyAct"
        const val EXTRA_DM_ID = "extra_quick_vn_dm_id"
        const val EXTRA_INVITE_ID = "extra_quick_vn_invite_id"
        const val EXTRA_RECIPIENT_LABEL = "extra_quick_vn_recipient_label"
        const val EXTRA_RESPONSE_ALREADY_RECORDED = "extra_quick_vn_response_recorded"

        fun createIntent(
            context: Context,
            dmId: String,
            inviteId: String = "",
            recipientLabel: String = "",
            responseAlreadyRecorded: Boolean = false
        ): Intent = Intent(context, QuickVoiceNoteReplyActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(EXTRA_DM_ID, dmId)
            putExtra(EXTRA_INVITE_ID, inviteId)
            putExtra(EXTRA_RECIPIENT_LABEL, recipientLabel)
            putExtra(EXTRA_RESPONSE_ALREADY_RECORDED, responseAlreadyRecorded)
        }
    }
}

@Composable
private fun QuickVoiceNoteReplySheet(
    dmId: String,
    inviteId: String,
    recipientLabel: String,
    alreadyRecordedResponse: Boolean,
    onSendVoiceNote: suspend (audioBase64: String, durationSec: Long) -> Result<Unit>,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val recorder = remember { VoiceNoteRecorder(context) }

    var isRecording by remember { mutableStateOf(false) }
    var isSending by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val startRecordingAction: () -> Unit = {
        errorMessage = null
        val started = recorder.startRecording(
            maxDurationSeconds = VoiceNoteRecorder.PRO_MAX_DURATION_SECONDS,
            onMaxLimitReached = {
                isRecording = false
            }
        )
        if (started) {
            isRecording = true
            elapsedSec = 0
        } else {
            errorMessage = context.getString(R.string.quick_voice_note_mic_error)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startRecordingAction()
        } else {
            errorMessage = context.getString(R.string.error_mic_permission)
        }
    }

    // Record `responses[uid] = "voice_note"` immediately if launched directly from notification/widget.
    LaunchedEffect(inviteId, alreadyRecordedResponse) {
        if (inviteId.isNotBlank() && !alreadyRecordedResponse) {
            LivePttInviteCoordinator.respondToInvite(
                context = context,
                inviteId = inviteId,
                response = PttInvite.RESPONSE_VOICE_NOTE
            )
        }
        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasMic) {
            startRecordingAction()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(isRecording) {
        while (isRecording) {
            delay(1_000L)
            elapsedSec += 1
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            recorder.cancel()
        }
    }

    val cs = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .testTag("quick_voice_note_reply_card"),
            shape = RoundedCornerShape(24.dp),
            color = cs.surfaceContainerHigh,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.quick_voice_note_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface
                        )
                        Text(
                            text = stringResource(R.string.quick_voice_note_subtitle, recipientLabel),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = {
                            recorder.cancel()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("quick_voice_note_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.legal_close),
                            tint = cs.onSurfaceVariant
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(
                            if (isRecording) cs.error.copy(alpha = 0.16f)
                            else cs.primary.copy(alpha = 0.14f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSending) {
                        CircularProgressIndicator(modifier = Modifier.size(32.dp))
                    } else {
                        Icon(
                            imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = stringResource(R.string.quick_voice_note_title),
                            tint = if (isRecording) cs.error else cs.primary,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }

                val mins = elapsedSec / 60
                val secs = elapsedSec % 60
                Text(
                    text = when {
                        isSending -> stringResource(R.string.ptt_widget_status_sending)
                        isRecording -> stringResource(
                            R.string.quick_voice_note_recording_timer,
                            String.format("%d:%02d", mins, secs)
                        )
                        else -> stringResource(R.string.quick_voice_note_tap_to_record)
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isRecording) cs.error else cs.onSurface
                )

                errorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.error
                    )
                }

                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            recorder.cancel()
                            onDismiss()
                        },
                        enabled = !isSending,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("quick_voice_note_cancel_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(text = stringResource(R.string.admin_storage_gc_cancel))
                    }

                    Button(
                        onClick = {
                            if (isRecording) {
                                isRecording = false
                                isSending = true
                                scope.launch {
                                    val recorded = recorder.stopAndEncode()
                                    if (recorded == null || recorded.audioBase64.isBlank()) {
                                        isSending = false
                                        errorMessage = context.getString(R.string.quick_voice_note_too_short)
                                        return@launch
                                    }
                                    onSendVoiceNote(recorded.audioBase64, recorded.durationSec)
                                        .onSuccess { onDismiss() }
                                        .onFailure { e ->
                                            isSending = false
                                            errorMessage = e.message ?: context.getString(R.string.quick_voice_note_send_error)
                                        }
                                }
                            } else {
                                val hasMic = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasMic) {
                                    startRecordingAction()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        enabled = !isSending,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("quick_voice_note_send_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRecording) Color(0xFF10B981) else cs.primary,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = if (isRecording) Icons.Rounded.Send else Icons.Rounded.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isRecording) {
                                stringResource(R.string.quick_voice_note_send_action)
                            } else {
                                stringResource(R.string.quick_voice_note_record_action)
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
