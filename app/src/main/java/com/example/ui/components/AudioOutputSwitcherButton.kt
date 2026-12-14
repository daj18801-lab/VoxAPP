package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.media.AudioOutputRoute
import com.example.media.AudioOutputRouteManager
import com.example.media.LiveKitRoomManager
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald

/**
 * 1-Tap Audio Output Switcher button for active DM top bars, voice/video calls, and live chat rooms.
 * - Cycles Speaker <-> Earpiece in 1 tap (and includes Bluetooth whenever a Bluetooth headset is connected).
 * - Displays an unmistakable icon for Loudspeaker, Earpiece, or Bluetooth with a subtle dot badge
 *   when Bluetooth is connected and ready in the cycle.
 */
@Composable
fun AudioOutputSwitcherButton(
    testTag: String,
    isAudioSessionActive: Boolean = false,
    onDarkSurface: Boolean = false,
    circleSize: Dp = 32.dp,
    touchWidth: Dp = 34.dp,
    iconSize: Dp = 17.dp,
    activeRoomManager: LiveKitRoomManager? = null,
    onRouteSwitched: (AudioOutputRoute) -> Unit = {}
) {
    val context = LocalContext.current
    val currentRoute by AudioOutputRouteManager.currentRoute.collectAsStateWithLifecycle()
    val isBluetoothAvailable by AudioOutputRouteManager.isBluetoothAvailable.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        AudioOutputRouteManager.ensureInitialized(context)
        AudioOutputRouteManager.refreshAvailableDevices(context)
    }

    val routeIcon = when (currentRoute) {
        AudioOutputRoute.SPEAKER -> Icons.AutoMirrored.Rounded.VolumeUp
        AudioOutputRoute.EARPIECE -> Icons.Rounded.PhoneInTalk
        AudioOutputRoute.BLUETOOTH -> Icons.Rounded.BluetoothAudio
    }

    val containerColor = when {
        onDarkSurface && currentRoute == AudioOutputRoute.BLUETOOTH -> MaterialTheme.colorScheme.primary
        onDarkSurface && currentRoute == AudioOutputRoute.SPEAKER -> SafetyEmerald
        onDarkSurface && currentRoute == AudioOutputRoute.EARPIECE -> Color.White.copy(alpha = 0.22f)
        currentRoute == AudioOutputRoute.BLUETOOTH -> MaterialTheme.colorScheme.primary
        isAudioSessionActive && currentRoute == AudioOutputRoute.SPEAKER -> SafetyEmerald
        isAudioSessionActive && currentRoute == AudioOutputRoute.EARPIECE -> ModAmber.copy(alpha = 0.22f)
        currentRoute == AudioOutputRoute.EARPIECE -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }

    val contentColor = when {
        onDarkSurface && currentRoute == AudioOutputRoute.BLUETOOTH -> MaterialTheme.colorScheme.onPrimary
        onDarkSurface -> Color.White
        currentRoute == AudioOutputRoute.BLUETOOTH -> MaterialTheme.colorScheme.onPrimary
        isAudioSessionActive && currentRoute == AudioOutputRoute.SPEAKER -> Color.White
        isAudioSessionActive && currentRoute == AudioOutputRoute.EARPIECE -> ModAmber
        currentRoute == AudioOutputRoute.EARPIECE -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.primary
    }

    val borderColor = when {
        onDarkSurface && currentRoute == AudioOutputRoute.EARPIECE -> Color.White.copy(alpha = 0.45f)
        !onDarkSurface && isAudioSessionActive && currentRoute == AudioOutputRoute.EARPIECE -> ModAmber.copy(alpha = 0.65f)
        !onDarkSurface && isBluetoothAvailable && currentRoute != AudioOutputRoute.BLUETOOTH -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        else -> null
    }

    val nextHint = when (currentRoute) {
        AudioOutputRoute.SPEAKER -> "earpiece"
        AudioOutputRoute.EARPIECE -> if (isBluetoothAvailable) "Bluetooth" else "loudspeaker"
        AudioOutputRoute.BLUETOOTH -> "loudspeaker"
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(width = touchWidth, height = 48.dp)
            .clip(CircleShape)
            .clickable {
                val switchedTo = AudioOutputRouteManager.cycleRoute(
                    context = context,
                    activeRoomManager = activeRoomManager
                )
                onRouteSwitched(switchedTo)
            }
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Surface(
                shape = CircleShape,
                color = containerColor,
                border = borderColor?.let { BorderStroke(1.dp, it) },
                modifier = Modifier.size(circleSize)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = routeIcon,
                        contentDescription = "Audio output: ${currentRoute.label}. Tap to switch to $nextHint",
                        tint = contentColor,
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
            if (isBluetoothAvailable && currentRoute != AudioOutputRoute.BLUETOOTH) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}
