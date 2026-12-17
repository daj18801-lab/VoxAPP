package com.example.widget

import android.Manifest
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.media.LivePttSessionManager
import com.example.media.PrivateCallForegroundService
import com.example.notifications.DirectMessageNotificationHelper
import com.example.ui.theme.AppThemePreferences
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

/**
 * Compact single-row Android Home-Screen PTT Widget for VOX.
 *
 * Features:
 * - Supports multiple independent home-screen capsules, each bound to its own friend DM or group channel.
 * - Matches the user's active VOX app theme (surface, border tint, text, accents).
 * - Displays the contact name with red '@' for Admin or green '@' for Support ONLY (no extra badges or '@' on regular users),
 *   plus the recent DM Vox preview below the name.
 * - Tapping the left contact/preview area opens VOX directly to that DM thread.
 * - Tapping the dedicated Live PTT button sends a Live PTT invite/request to the target user with Accept/Reject handling.
 * - Tapping the Smart PTT button checks whether Always PTT is active for that recipient/chat:
 *   - Always PTT enabled -> auto-connects/starts Live PTT immediately.
 *   - Always PTT NOT enabled -> routes directly to Voice Note recording/sending for that DM.
 */
class VoxPttWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateWidgets(context, appWidgetManager, intArrayOf(appWidgetId))
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        VoxPttWidgetStore.deleteConfigs(context, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_WIDGET_PTT_TAP, ACTION_TOGGLE_PTT -> {
                val widgetId = intent.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID
                )
                val hasMic = ContextCompat.checkSelfPermission(
                    context.applicationContext,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                val cfg = VoxPttWidgetStore.getConfig(context, widgetId)
                if (cfg == null) {
                    val configIntent = Intent(context, VoxPttWidgetConfigActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    }
                    runCatching { context.startActivity(configIntent) }
                    return
                }
                if (!hasMic) {
                    VoxPttWidgetActionHandler.launchVoxForMicPermission(context, cfg.threadId)
                    return
                }
                val serviceIntent = PrivateCallForegroundService.buildWidgetPttTapIntent(
                    context = context.applicationContext,
                    appWidgetId = widgetId,
                    threadId = cfg.threadId,
                    peerName = cfg.targetDisplayName
                )
                runCatching {
                    ContextCompat.startForegroundService(context.applicationContext, serviceIntent)
                }.onFailure {
                    VoxPttWidgetActionHandler.handleWidgetTap(context.applicationContext, widgetId) {}
                }
                requestUpdate(context)
            }

            ACTION_WIDGET_LIVE_PTT_INVITE -> {
                val widgetId = intent.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID
                )
                val cfg = VoxPttWidgetStore.getConfig(context, widgetId)
                if (cfg == null) {
                    val configIntent = Intent(context, VoxPttWidgetConfigActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    }
                    runCatching { context.startActivity(configIntent) }
                    return
                }
                val hasMic = ContextCompat.checkSelfPermission(
                    context.applicationContext,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (!hasMic) {
                    VoxPttWidgetActionHandler.launchVoxForMicPermission(context, cfg.threadId)
                    return
                }
                VoxPttWidgetActionHandler.handleLivePttInviteTap(
                    context = context.applicationContext,
                    appWidgetId = widgetId
                )
            }

            ACTION_REFRESH_WIDGET -> {
                requestUpdate(context)
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE_PTT = "com.example.widget.ACTION_TOGGLE_PTT"
        const val ACTION_WIDGET_PTT_TAP = "com.example.widget.ACTION_WIDGET_PTT_TAP"
        const val ACTION_WIDGET_LIVE_PTT_INVITE = "com.example.widget.ACTION_WIDGET_LIVE_PTT_INVITE"
        const val ACTION_REFRESH_WIDGET = "com.example.widget.ACTION_REFRESH_WIDGET"

        fun requestUpdate(context: Context) {
            runCatching {
                val appContext = context.applicationContext
                val manager = AppWidgetManager.getInstance(appContext)
                val component = ComponentName(appContext, VoxPttWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(component)
                if (ids.isNotEmpty()) {
                    updateWidgets(appContext, manager, ids)
                }
            }
        }

        fun updateSingleWidget(context: Context, appWidgetId: Int) {
            if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
            runCatching {
                val appContext = context.applicationContext
                val manager = AppWidgetManager.getInstance(appContext)
                updateWidgets(appContext, manager, intArrayOf(appWidgetId))
            }
        }

        private fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val appContext = context.applicationContext
            val activeTheme = AppThemePreferences.getLastResolvedTheme(appContext)
            val palette = VoxPttWidgetRenderer.resolvePalette(activeTheme)
            val hasMicPermission = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            val isSignedIn = runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)

            val liveActiveThreadId = LivePttSessionManager.activeThreadId.value
            val isLiveConnectedGlobal = LivePttSessionManager.isConnected.value
            val isLiveTransmittingGlobal = LivePttSessionManager.isTransmitting.value
            val isLiveConnectingGlobal = LivePttSessionManager.isConnecting.value
            val liveElapsedSec = LivePttSessionManager.transmittingElapsedSec.value
            val recentDmSnapshot = DirectMessageNotificationHelper.recentDmForLockScreen.value

            appWidgetIds.forEach { widgetId ->
                val config = VoxPttWidgetStore.getConfig(appContext, widgetId)
                val transient = VoxPttWidgetStore.getTransientState(widgetId)
                val isLiveConnectedForThisThread = config != null &&
                    isLiveConnectedGlobal &&
                    liveActiveThreadId == config.threadId

                // Derive effective visual mode for this specific widget instance
                val effectiveMode = when {
                    config == null -> VoxWidgetModeState.IDLE
                    transient.mode == VoxWidgetModeState.RECORDING_VOICE_NOTE -> VoxWidgetModeState.RECORDING_VOICE_NOTE
                    transient.mode == VoxWidgetModeState.SENDING_VOICE_NOTE -> VoxWidgetModeState.SENDING_VOICE_NOTE
                    transient.mode == VoxWidgetModeState.SENT_CONFIRMATION -> VoxWidgetModeState.SENT_CONFIRMATION
                    transient.mode == VoxWidgetModeState.INVITING_LIVE_PTT -> VoxWidgetModeState.INVITING_LIVE_PTT
                    transient.mode == VoxWidgetModeState.LIVE_PTT_DECLINED -> VoxWidgetModeState.LIVE_PTT_DECLINED
                    transient.mode == VoxWidgetModeState.ERROR -> VoxWidgetModeState.ERROR
                    isLiveTransmittingGlobal && liveActiveThreadId == config.threadId -> VoxWidgetModeState.LIVE_TRANSMITTING
                    transient.mode == VoxWidgetModeState.LIVE_TRANSMITTING -> VoxWidgetModeState.LIVE_TRANSMITTING
                    (isLiveConnectingGlobal && liveActiveThreadId == config.threadId) ||
                        transient.mode == VoxWidgetModeState.CONNECTING_LIVE -> VoxWidgetModeState.CONNECTING_LIVE
                    transient.mode == VoxWidgetModeState.LIVE_PTT_CONNECTED || isLiveConnectedForThisThread ->
                        VoxWidgetModeState.LIVE_PTT_CONNECTED
                    else -> VoxWidgetModeState.IDLE
                }

                val isLiveOrRecording = effectiveMode == VoxWidgetModeState.LIVE_TRANSMITTING ||
                    effectiveMode == VoxWidgetModeState.RECORDING_VOICE_NOTE
                val isSent = effectiveMode == VoxWidgetModeState.SENT_CONFIRMATION
                val isInviting = effectiveMode == VoxWidgetModeState.INVITING_LIVE_PTT
                val isLiveConnected = effectiveMode == VoxWidgetModeState.LIVE_PTT_CONNECTED

                val options = runCatching { appWidgetManager.getAppWidgetOptions(widgetId) }.getOrNull()
                val widthDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 220)
                    ?.takeIf { it > 0 } ?: 220
                val heightDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 64)
                    ?.takeIf { it > 0 } ?: 64

                val views = RemoteViews(appContext.packageName, R.layout.widget_vox_ptt)

                // 1) Dynamic theme-matched capsule card background
                val cardBitmap = VoxPttWidgetRenderer.renderCapsuleCardBitmap(
                    context = appContext,
                    palette = palette,
                    widthDp = widthDp,
                    heightDp = heightDp,
                    isLiveOrRecording = isLiveOrRecording,
                    isSent = isSent,
                    isInviting = isInviting,
                    isLiveConnected = isLiveConnected
                )
                views.setImageViewBitmap(R.id.ptt_widget_card_bg, cardBitmap)

                // 2) Contact avatar / initials + online/offline presence dot
                val displayName = config?.targetDisplayName?.ifBlank { "VOX Chat" }
                    ?: appContext.getString(R.string.ptt_widget_idle_label)
                val avatarBitmap = VoxPttWidgetRenderer.renderAvatarWithPresenceBitmap(
                    context = appContext,
                    displayName = displayName,
                    avatarSource = config?.targetAvatarUrl.orEmpty(),
                    avatarColorHex = config?.avatarColorHex ?: "#6D4AFF",
                    isGroup = config?.isGroup == true,
                    isOnline = config?.isOnline == true,
                    showPresenceDot = config != null,
                    palette = palette
                )
                views.setImageViewBitmap(R.id.ptt_widget_avatar, avatarBitmap)

                // 3) Contact display name (red '@' for Admin, green '@' for Support only; plain name for regular users)
                val styledName: CharSequence = if (config == null) {
                    displayName
                } else {
                    VoxPttWidgetRenderer.formatWidgetDisplayName(
                        displayName = displayName,
                        staffTier = config.staffTierEnum(),
                        isGroup = config.isGroup
                    )
                }
                views.setTextViewText(R.id.ptt_widget_name, styledName)
                views.setTextColor(R.id.ptt_widget_name, palette.primaryTextColor)

                // 4) Recent DM Vox preview or live/recording/invite status line
                val recentPreview = when {
                    config == null -> ""
                    config.recentMessagePreview.isNotBlank() -> config.recentMessagePreview
                    recentDmSnapshot != null && recentDmSnapshot.threadId == config.threadId ->
                        recentDmSnapshot.messageText.trim()
                    else -> ""
                }
                val (statusText, statusColor) = when {
                    config == null -> appContext.getString(R.string.ptt_widget_ready_label) to palette.secondaryTextColor
                    effectiveMode == VoxWidgetModeState.LIVE_TRANSMITTING -> {
                        val secs = maxOf(liveElapsedSec, transient.elapsedSec)
                        val label = if (secs > 0) "LIVE ${secs}s • Tap to Stop" else appContext.getString(R.string.ptt_widget_status_live_active)
                        label to palette.activeRedTextColor
                    }
                    effectiveMode == VoxWidgetModeState.CONNECTING_LIVE ->
                        appContext.getString(R.string.ptt_widget_status_syncing) to palette.livePttStatusColor
                    effectiveMode == VoxWidgetModeState.INVITING_LIVE_PTT ->
                        (transient.message.ifBlank { appContext.getString(R.string.ptt_widget_status_inviting_live) }) to 0xFFD97706.toInt()
                    effectiveMode == VoxWidgetModeState.LIVE_PTT_CONNECTED ->
                        (transient.message.ifBlank { appContext.getString(R.string.ptt_widget_status_live_connected) }) to palette.sentGreenTextColor
                    effectiveMode == VoxWidgetModeState.LIVE_PTT_DECLINED ->
                        (transient.message.ifBlank { appContext.getString(R.string.ptt_widget_status_live_declined) }) to palette.activeRedTextColor
                    effectiveMode == VoxWidgetModeState.RECORDING_VOICE_NOTE -> {
                        val label = if (transient.elapsedSec > 0) "Recording… ${transient.elapsedSec}s" else appContext.getString(R.string.ptt_widget_status_recording)
                        label to palette.activeRedTextColor
                    }
                    effectiveMode == VoxWidgetModeState.SENDING_VOICE_NOTE ->
                        appContext.getString(R.string.ptt_widget_status_sending) to palette.livePttStatusColor
                    effectiveMode == VoxWidgetModeState.SENT_CONFIRMATION ->
                        appContext.getString(R.string.ptt_widget_status_sent) to palette.sentGreenTextColor
                    effectiveMode == VoxWidgetModeState.ERROR ->
                        transient.message.ifBlank { "Tap to retry" } to palette.activeRedTextColor
                    recentPreview.isNotBlank() ->
                        recentPreview to palette.secondaryTextColor
                    config.alwaysPttEnabled ->
                        appContext.getString(R.string.ptt_widget_status_live_ptt) to palette.livePttStatusColor
                    else ->
                        appContext.getString(R.string.ptt_widget_status_voice_note) to palette.secondaryTextColor
                }
                views.setTextViewText(R.id.ptt_widget_status, statusText)
                views.setTextColor(R.id.ptt_widget_status, statusColor)

                // 5) Dedicated Live PTT Invite button
                val liveBtnBitmap = VoxPttWidgetRenderer.renderLivePttButtonBitmap(
                    context = appContext,
                    palette = palette,
                    mode = effectiveMode,
                    isLiveConnectedForThread = isLiveConnectedForThisThread
                )
                views.setImageViewBitmap(R.id.ptt_widget_live_bg, liveBtnBitmap)
                views.setImageViewResource(R.id.ptt_widget_live_icon, R.drawable.ic_overlay_ptt_radio)
                val liveIconTint = when {
                    isInviting || isLiveConnected || isLiveConnectedForThisThread -> android.graphics.Color.WHITE
                    effectiveMode == VoxWidgetModeState.LIVE_PTT_DECLINED -> palette.activeRedTextColor
                    else -> palette.badgeTextColor
                }
                views.setInt(R.id.ptt_widget_live_icon, "setColorFilter", liveIconTint)

                // 6) Right Smart PTT / Voice Note Microphone button
                val btnBitmap = VoxPttWidgetRenderer.renderPttButtonBitmap(
                    context = appContext,
                    palette = palette,
                    mode = effectiveMode
                )
                views.setImageViewBitmap(R.id.ptt_widget_mic_bg, btnBitmap)
                val iconRes = when (effectiveMode) {
                    VoxWidgetModeState.LIVE_TRANSMITTING,
                    VoxWidgetModeState.RECORDING_VOICE_NOTE -> R.drawable.ic_ptt_widget_stop
                    VoxWidgetModeState.SENT_CONFIRMATION -> R.drawable.ic_ptt_widget_check
                    else -> R.drawable.ic_ptt_widget_mic
                }
                views.setImageViewResource(R.id.ptt_widget_mic_icon, iconRes)
                val iconTint = if (isLiveOrRecording || isSent) android.graphics.Color.WHITE else palette.pttBtnIconColor
                views.setInt(R.id.ptt_widget_mic_icon, "setColorFilter", iconTint)

                // 7) Per-widget independent PendingIntents (unique request codes + unique data URIs)
                val contactPendingIntent = buildContactAreaPendingIntent(appContext, widgetId, config)
                val liveInvitePendingIntent = buildLivePttButtonPendingIntent(
                    context = appContext,
                    widgetId = widgetId,
                    config = config,
                    hasMicPermission = hasMicPermission,
                    isSignedIn = isSignedIn
                )
                val pttPendingIntent = buildPttButtonPendingIntent(
                    context = appContext,
                    widgetId = widgetId,
                    config = config,
                    hasMicPermission = hasMicPermission,
                    isSignedIn = isSignedIn
                )
                views.setOnClickPendingIntent(R.id.ptt_widget_contact_area, contactPendingIntent)
                views.setOnClickPendingIntent(R.id.ptt_widget_live_button, liveInvitePendingIntent)
                views.setOnClickPendingIntent(R.id.ptt_widget_button, pttPendingIntent)

                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }

        private fun buildContactAreaPendingIntent(
            context: Context,
            widgetId: Int,
            config: VoxPttWidgetConfig?
        ): PendingIntent {
            val intent = if (config == null || config.threadId.isBlank()) {
                Intent(context, VoxPttWidgetConfigActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    data = Uri.parse("vox://widget/$widgetId/config")
                }
            } else {
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(DirectMessageNotificationHelper.EXTRA_DM_THREAD_ID, config.threadId)
                    data = Uri.parse("vox://widget/$widgetId/open/${config.threadId}")
                }
            }
            return PendingIntent.getActivity(
                context,
                widgetId * 10 + 1,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun buildLivePttButtonPendingIntent(
            context: Context,
            widgetId: Int,
            config: VoxPttWidgetConfig?,
            hasMicPermission: Boolean,
            isSignedIn: Boolean
        ): PendingIntent {
            if (config == null || config.threadId.isBlank()) {
                val configIntent = Intent(context, VoxPttWidgetConfigActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    data = Uri.parse("vox://widget/$widgetId/config_live")
                }
                return PendingIntent.getActivity(
                    context,
                    widgetId * 10 + 3,
                    configIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }

            if (!hasMicPermission) {
                val micIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra(MainActivity.EXTRA_REQUEST_MIC_PERMISSION, true)
                    putExtra(DirectMessageNotificationHelper.EXTRA_DM_THREAD_ID, config.threadId)
                    data = Uri.parse("vox://widget/$widgetId/mic_perm_live")
                }
                return PendingIntent.getActivity(
                    context,
                    widgetId * 10 + 3,
                    micIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }

            if (!isSignedIn) {
                val authIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    data = Uri.parse("vox://widget/$widgetId/sign_in_live")
                }
                return PendingIntent.getActivity(
                    context,
                    widgetId * 10 + 3,
                    authIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }

            val inviteBroadcast = Intent(context, VoxPttWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_LIVE_PTT_INVITE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                data = Uri.parse("vox://widget/$widgetId/live_invite")
            }
            return PendingIntent.getBroadcast(
                context,
                widgetId * 10 + 3,
                inviteBroadcast,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun buildPttButtonPendingIntent(
            context: Context,
            widgetId: Int,
            config: VoxPttWidgetConfig?,
            hasMicPermission: Boolean,
            isSignedIn: Boolean
        ): PendingIntent {
            if (config == null || config.threadId.isBlank()) {
                val configIntent = Intent(context, VoxPttWidgetConfigActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    data = Uri.parse("vox://widget/$widgetId/config_btn")
                }
                return PendingIntent.getActivity(
                    context,
                    widgetId * 10 + 2,
                    configIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }

            if (!hasMicPermission) {
                val micIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra(MainActivity.EXTRA_REQUEST_MIC_PERMISSION, true)
                    putExtra(DirectMessageNotificationHelper.EXTRA_DM_THREAD_ID, config.threadId)
                    data = Uri.parse("vox://widget/$widgetId/mic_perm")
                }
                return PendingIntent.getActivity(
                    context,
                    widgetId * 10 + 2,
                    micIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }

            if (!isSignedIn) {
                val authIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    data = Uri.parse("vox://widget/$widgetId/sign_in")
                }
                return PendingIntent.getActivity(
                    context,
                    widgetId * 10 + 2,
                    authIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }

            // Send PendingIntent directly to VOX's microphone foreground PTT service for instant routing
            val serviceIntent = PrivateCallForegroundService.buildWidgetPttTapIntent(
                context = context,
                appWidgetId = widgetId,
                threadId = config.threadId,
                peerName = config.targetDisplayName
            )
            val requestCode = widgetId * 10 + 2
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                PendingIntent.getForegroundService(
                    context,
                    requestCode,
                    serviceIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            } else {
                PendingIntent.getService(
                    context,
                    requestCode,
                    serviceIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }
        }
    }
}

object VoxPttWidgetHelper {
    /**
     * Prompts the Android launcher to pin the compact VOX PTT widget directly to the user's home screen.
     * Android automatically launches [VoxPttWidgetConfigActivity] so the user can choose a contact or group.
     */
    fun requestPinPttWidget(context: Context): String {
        return runCatching {
            val manager = AppWidgetManager.getInstance(context)
            val provider = ComponentName(context, VoxPttWidgetProvider::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
                val requested = manager.requestPinAppWidget(provider, null, null)
                if (requested) {
                    "Confirm on your home screen to pick a contact for your VOX PTT widget!"
                } else {
                    "Long-press your home screen -> Widgets -> VOX PTT to add it."
                }
            } else {
                "Long-press your home screen -> Widgets -> VOX PTT to place the widget."
            }
        }.getOrElse {
            "Long-press your home screen -> Widgets -> VOX PTT to place the widget."
        }
    }
}
