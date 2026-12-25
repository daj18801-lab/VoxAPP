package com.example.ui.components

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.billing.PlayBillingConnectionState
import com.example.billing.PlayBillingManager
import com.example.media.LiveKitRoomManager
import com.example.notifications.DirectMessageNotificationHelper
import com.example.notifications.DirectMessageNotificationPrefs
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class SystemCheckState {
    CHECKING,
    GREEN,
    RED
}

data class OwnerSystemHealthPill(
    val id: String,
    val label: String,
    val state: SystemCheckState,
    val detail: String,
    val testTag: String
)

/**
 * Runs real, live diagnostic checks against VOX's 5 mission-critical systems:
 * 1. Firebase Auth (active signed-in user + verified ID token)
 * 2. Firestore Rules (server-verified read on appConfig/global & current user doc)
 * 3. Audio Relay (LiveKit sandbox token endpoint reachability + valid JWT check)
 * 4. Google Play Billing (live BillingClient CONNECTED state, loaded SKUs, 0 stuck receipts)
 * 5. Push Notifications (OS permission, app toggle, DM channel importance)
 */
object OwnerGreenLightChecker {

    const val ID_AUTH = "firebase_auth"
    const val ID_RULES = "firestore_rules"
    const val ID_AUDIO = "audio_relay"
    const val ID_BILLING = "play_billing"
    const val ID_PUSH = "push_notifications"

    fun initialCheckingPills(context: Context): List<OwnerSystemHealthPill> = listOf(
        OwnerSystemHealthPill(
            id = ID_AUTH,
            label = context.getString(R.string.owner_green_light_pill_auth),
            state = SystemCheckState.CHECKING,
            detail = "Verifying active Firebase Auth session…",
            testTag = "green_light_pill_auth"
        ),
        OwnerSystemHealthPill(
            id = ID_RULES,
            label = context.getString(R.string.owner_green_light_pill_rules),
            state = SystemCheckState.CHECKING,
            detail = "Checking Firestore security rules & server connectivity…",
            testTag = "green_light_pill_firestore_rules"
        ),
        OwnerSystemHealthPill(
            id = ID_AUDIO,
            label = context.getString(R.string.owner_green_light_pill_audio),
            state = SystemCheckState.CHECKING,
            detail = "Probing LiveKit Audio Relay endpoint…",
            testTag = "green_light_pill_audio_relay"
        ),
        OwnerSystemHealthPill(
            id = ID_BILLING,
            label = context.getString(R.string.owner_green_light_pill_billing),
            state = SystemCheckState.CHECKING,
            detail = "Checking Google Play Billing connection…",
            testTag = "green_light_pill_play_billing"
        ),
        OwnerSystemHealthPill(
            id = ID_PUSH,
            label = context.getString(R.string.owner_green_light_pill_push),
            state = SystemCheckState.CHECKING,
            detail = "Inspecting Push Notification permissions & channels…",
            testTag = "green_light_pill_push"
        )
    )

    suspend fun runAllChecks(
        context: Context,
        playBillingManager: PlayBillingManager?
    ): List<OwnerSystemHealthPill> = coroutineScope {
        val appContext = context.applicationContext
        val authJob = async { checkFirebaseAuth(appContext) }
        val rulesJob = async { checkFirestoreRules(appContext) }
        val audioJob = async { checkAudioRelay(appContext) }
        val billingJob = async { checkPlayBilling(appContext, playBillingManager) }
        val pushJob = async { checkPushNotifications(appContext) }

        listOf(
            authJob.await(),
            rulesJob.await(),
            audioJob.await(),
            billingJob.await(),
            pushJob.await()
        )
    }

    private suspend fun checkFirebaseAuth(context: Context): OwnerSystemHealthPill {
        val label = context.getString(R.string.owner_green_light_pill_auth)
        val startedMs = System.currentTimeMillis()
        return try {
            val user = Firebase.auth.currentUser
            if (user == null || user.uid.isBlank()) {
                OwnerSystemHealthPill(
                    id = ID_AUTH,
                    label = label,
                    state = SystemCheckState.RED,
                    detail = "No authenticated Firebase user session.",
                    testTag = "green_light_pill_auth"
                )
            } else {
                val tokenResult = withContext(Dispatchers.IO) {
                    user.getIdToken(false).await()
                }
                val elapsedMs = (System.currentTimeMillis() - startedMs).coerceAtLeast(1L)
                val tokenValid = !tokenResult.token.isNullOrBlank()
                OwnerSystemHealthPill(
                    id = ID_AUTH,
                    label = label,
                    state = if (tokenValid) SystemCheckState.GREEN else SystemCheckState.RED,
                    detail = if (tokenValid) {
                        "Verified session (${user.email ?: user.uid.take(8)}) · ${elapsedMs}ms"
                    } else {
                        "ID token returned empty · ${elapsedMs}ms"
                    },
                    testTag = "green_light_pill_auth"
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            OwnerSystemHealthPill(
                id = ID_AUTH,
                label = label,
                state = SystemCheckState.RED,
                detail = "Auth check failed: ${e.message?.take(70) ?: "Unknown error"}",
                testTag = "green_light_pill_auth"
            )
        }
    }

    private suspend fun checkFirestoreRules(context: Context): OwnerSystemHealthPill {
        val label = context.getString(R.string.owner_green_light_pill_rules)
        val startedMs = System.currentTimeMillis()
        return try {
            val uid = Firebase.auth.currentUser?.uid.orEmpty()
            if (uid.isBlank()) {
                return OwnerSystemHealthPill(
                    id = ID_RULES,
                    label = label,
                    state = SystemCheckState.RED,
                    detail = "Cannot verify rules without an active sign-in.",
                    testTag = "green_light_pill_firestore_rules"
                )
            }
            val dbId = context.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            withContext(Dispatchers.IO) {
                db.collection("appConfig").document("global").get(Source.SERVER).await()
                db.collection("users").document(uid).get(Source.SERVER).await()
            }
            val elapsedMs = (System.currentTimeMillis() - startedMs).coerceAtLeast(1L)
            OwnerSystemHealthPill(
                id = ID_RULES,
                label = label,
                state = SystemCheckState.GREEN,
                detail = "Server rules verified (appConfig + user doc) · ${elapsedMs}ms",
                testTag = "green_light_pill_firestore_rules"
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val elapsedMs = (System.currentTimeMillis() - startedMs).coerceAtLeast(1L)
            OwnerSystemHealthPill(
                id = ID_RULES,
                label = label,
                state = SystemCheckState.RED,
                detail = "Rules/DB error (${elapsedMs}ms): ${e.message?.take(75) ?: "Permission denied"}",
                testTag = "green_light_pill_firestore_rules"
            )
        }
    }

    private suspend fun checkAudioRelay(context: Context): OwnerSystemHealthPill {
        val label = context.getString(R.string.owner_green_light_pill_audio)
        val (ok, detail) = LiveKitRoomManager.probeAudioRelayHealth()
        return OwnerSystemHealthPill(
            id = ID_AUDIO,
            label = label,
            state = if (ok) SystemCheckState.GREEN else SystemCheckState.RED,
            detail = detail,
            testTag = "green_light_pill_audio_relay"
        )
    }

    private fun checkPlayBilling(
        context: Context,
        playBillingManager: PlayBillingManager?
    ): OwnerSystemHealthPill {
        val label = context.getString(R.string.owner_green_light_pill_billing)
        if (playBillingManager == null) {
            return OwnerSystemHealthPill(
                id = ID_BILLING,
                label = label,
                state = SystemCheckState.RED,
                detail = "Play Billing manager unavailable.",
                testTag = "green_light_pill_play_billing"
            )
        }
        val connState = playBillingManager.connectionState.value
        val skuCount = playBillingManager.productDetailsByPoints.value.size +
            playBillingManager.productDetailsByMinutePack.value.size +
            playBillingManager.subscriptionDetailsByProductId.value.size
        val pendingReceipts = playBillingManager.pendingOrFailedMinutePackReceiptsCount.value

        val isGreen = connState == PlayBillingConnectionState.CONNECTED && pendingReceipts == 0
        val detail = when {
            connState != PlayBillingConnectionState.CONNECTED -> {
                val banner = playBillingManager.statusBanner.value
                if (!banner.isNullOrBlank()) banner.take(85)
                else "Play Store status: ${connState.name.lowercase().replaceFirstChar { it.uppercase() }}"
            }
            pendingReceipts > 0 -> "$pendingReceipts pending or failed minute-pack receipt(s) need attention."
            skuCount > 0 -> "Connected · $skuCount store SKUs ready · 0 stuck receipts"
            else -> "Connected to Google Play Billing · 0 stuck receipts"
        }
        return OwnerSystemHealthPill(
            id = ID_BILLING,
            label = label,
            state = if (isGreen) SystemCheckState.GREEN else SystemCheckState.RED,
            detail = detail,
            testTag = "green_light_pill_play_billing"
        )
    }

    private fun checkPushNotifications(context: Context): OwnerSystemHealthPill {
        val label = context.getString(R.string.owner_green_light_pill_push)
        val osEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        val runtimePermOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val appDmNotifsOn = DirectMessageNotificationPrefs.isDmNotificationsEnabled(context)
        val channelBlocked = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val ch = nm?.getNotificationChannel(DirectMessageNotificationHelper.CHANNEL_ID)
            ch != null && ch.importance == NotificationManager.IMPORTANCE_NONE
        } else {
            false
        }

        val isGreen = osEnabled && runtimePermOk && appDmNotifsOn && !channelBlocked
        val detail = when {
            !runtimePermOk -> "Android POST_NOTIFICATIONS permission not granted."
            !osEnabled -> "System notifications are turned off for VOX."
            channelBlocked -> "Primary DM notification channel is muted in Android settings."
            !appDmNotifsOn -> "DM notifications toggle is turned off in VOX settings."
            else -> "OS permission, DM alerts, and channels are active."
        }
        return OwnerSystemHealthPill(
            id = ID_PUSH,
            label = label,
            state = if (isGreen) SystemCheckState.GREEN else SystemCheckState.RED,
            detail = detail,
            testTag = "green_light_pill_push"
        )
    }
}

/**
 * Daily 60-second "Green-Light" Check bar placed at the very top of the Owner Dashboard.
 * Groups Firebase Auth, Firestore Rules, Audio Relay, Google Play Billing, and Push Notifications
 * into 5 simple green/red pills with instant tap-to-inspect details and 1-tap re-check.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OwnerGreenLightCheckStrip(
    pills: List<OwnerSystemHealthPill>,
    isChecking: Boolean,
    lastCheckedAtMillis: Long,
    isAppOwner: Boolean,
    onRefreshCheck: () -> Unit,
    onReconnectBilling: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    val context = LocalContext.current
    var selectedPillId by remember { mutableStateOf<String?>(null) }

    val redCount = pills.count { it.state == SystemCheckState.RED }
    val greenCount = pills.count { it.state == SystemCheckState.GREEN }
    val allGreen = pills.isNotEmpty() && greenCount == pills.size && !isChecking

    val timeLabel = remember(lastCheckedAtMillis) {
        if (lastCheckedAtMillis <= 0L) ""
        else SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(lastCheckedAtMillis))
    }

    var detailsExpanded by remember { mutableStateOf(false) }
    val primaryBlue = MaterialTheme.colorScheme.primary

    val summaryBadgeColors = when {
        isChecking -> vox.subtleCardSurface to primaryBlue
        redCount > 0 -> vox.dangerBadge.container to vox.dangerBadge.content
        else -> vox.onlineBadge.container to vox.onlineBadge.content
    }

    val containerBorderColor = when {
        redCount > 0 -> LiveCoral.copy(alpha = 0.42f)
        allGreen -> SafetyEmerald.copy(alpha = 0.30f)
        else -> vox.cardBorder
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = vox.cardSurface,
        border = BorderStroke(1.dp, containerBorderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("owner_green_light_strip")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(if (detailsExpanded) 8.dp else 0.dp)
        ) {
            // Single compact System Health row with inline status dots & '5/5 Green' badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { detailsExpanded = !detailsExpanded }
                    .testTag("owner_green_light_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = if (redCount > 0) Icons.Rounded.Error else Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = when {
                        isChecking -> primaryBlue
                        redCount > 0 -> LiveCoral
                        else -> SafetyEmerald
                    },
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "System Health",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false
                )

                // Inline status dots for all 5 checks
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    pills.forEach { pill ->
                        val dotColor = when (pill.state) {
                            SystemCheckState.GREEN -> SafetyEmerald
                            SystemCheckState.RED -> LiveCoral
                            SystemCheckState.CHECKING -> primaryBlue
                        }
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = summaryBadgeColors.first,
                    border = BorderStroke(
                        0.75.dp,
                        summaryBadgeColors.second.copy(alpha = 0.42f)
                    )
                ) {
                    Text(
                        text = when {
                            isChecking -> stringResource(R.string.owner_green_light_checking)
                            redCount > 0 -> "$redCount Red"
                            else -> "$greenCount/${pills.size} Green"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = summaryBadgeColors.second,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Icon(
                    imageVector = if (detailsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (detailsExpanded) "Collapse system health checks" else "Expand system health checks",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )

                IconButton(
                    onClick = onRefreshCheck,
                    enabled = !isChecking,
                    modifier = Modifier.testTag("owner_green_light_refresh_button")
                ) {
                    if (isChecking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 2.dp,
                            color = primaryBlue
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.owner_green_light_refresh_desc),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            // Expandable 5 Green/Red System Pills + diagnostics on tap
            AnimatedVisibility(visible = detailsExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        pills.forEach { pill ->
                            val isSelected = selectedPillId == pill.id
                            val pillAccent = when (pill.state) {
                                SystemCheckState.GREEN -> SafetyEmerald
                                SystemCheckState.RED -> LiveCoral
                                SystemCheckState.CHECKING -> primaryBlue
                            }
                            val statusWord = when (pill.state) {
                                SystemCheckState.GREEN -> "Green"
                                SystemCheckState.RED -> "Red"
                                SystemCheckState.CHECKING -> "Checking"
                            }
                            val a11yText = stringResource(
                                R.string.owner_green_light_pill_a11y,
                                pill.label,
                                statusWord
                            )

                            Surface(
                                onClick = {
                                    selectedPillId = if (isSelected) null else pill.id
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = pillAccent.copy(alpha = if (isSelected) 0.22f else 0.12f),
                                border = BorderStroke(
                                    width = if (isSelected) 1.25.dp else 1.dp,
                                    color = pillAccent.copy(alpha = if (isSelected) 0.85f else 0.45f)
                                ),
                                modifier = Modifier
                                    .semantics { contentDescription = a11yText }
                                    .testTag(pill.testTag)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    if (pill.state == SystemCheckState.CHECKING) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(8.dp),
                                            strokeWidth = 1.5.dp,
                                            color = primaryBlue
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(pillAccent)
                                        )
                                    }
                                    Text(
                                        text = pill.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (pill.state == SystemCheckState.RED) {
                                            LiveCoral
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Expandable 1-line diagnostic detail for the tapped pill
                    val selectedPill = pills.firstOrNull { it.id == selectedPillId }
                    AnimatedVisibility(visible = selectedPill != null) {
                        if (selectedPill != null) {
                            val accent = when (selectedPill.state) {
                                SystemCheckState.GREEN -> SafetyEmerald
                                SystemCheckState.RED -> LiveCoral
                                SystemCheckState.CHECKING -> primaryBlue
                            }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = vox.cardSurface,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp)
                            .testTag("owner_green_light_detail_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = selectedPill.label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = accent
                                )
                                Text(
                                    text = selectedPill.detail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (selectedPill.id == OwnerGreenLightChecker.ID_BILLING &&
                                selectedPill.state == SystemCheckState.RED
                            ) {
                                TextButton(
                                    onClick = {
                                        onReconnectBilling()
                                        onRefreshCheck()
                                    },
                                    modifier = Modifier.testTag("green_light_reconnect_billing_btn")
                                ) {
                                    Text(
                                        text = stringResource(R.string.owner_green_light_action_reconnect_billing),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            } else if (selectedPill.id == OwnerGreenLightChecker.ID_PUSH &&
                                selectedPill.state == SystemCheckState.RED
                            ) {
                                TextButton(
                                    onClick = {
                                        runCatching {
                                            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            context.startActivity(intent)
                                        }
                                    },
                                    modifier = Modifier.testTag("green_light_notif_settings_btn")
                                ) {
                                    Text(
                                        text = stringResource(R.string.owner_green_light_action_notif_settings),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            } else if (selectedPill.state == SystemCheckState.RED) {
                                TextButton(
                                    onClick = onRefreshCheck,
                                    modifier = Modifier.testTag("green_light_recheck_btn")
                                ) {
                                    Text(
                                        text = stringResource(R.string.owner_green_light_action_recheck),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
        }
    }
}
