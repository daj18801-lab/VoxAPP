package com.example.media

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.notifications.DirectMessageNotificationPrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Unified 1-tap audio output routes shared across DM voice/video calls,
 * Live PTT sessions, and Live Chat Rooms.
 */
enum class AudioOutputRoute(
    val label: String,
    val shortLabel: String
) {
    SPEAKER("Loudspeaker", "Loudspeaker"),
    EARPIECE("Phone Speaker", "Phone"),
    BLUETOOTH("Bluetooth", "Bluetooth")
}

/**
 * Coordinates real Android AudioManager + LiveKit AudioSwitchHandler output routing
 * across active DMs, private calls, Live PTT, and chat rooms with 1-tap switching.
 */
object AudioOutputRouteManager {
    private const val TAG = "AudioOutputRouteManager"

    private val initialized = AtomicBoolean(false)
    private val callbackRegistered = AtomicBoolean(false)

    private val _currentRoute = MutableStateFlow(AudioOutputRoute.SPEAKER)
    val currentRoute: StateFlow<AudioOutputRoute> = _currentRoute.asStateFlow()

    private val _isBluetoothAvailable = MutableStateFlow(false)
    val isBluetoothAvailable: StateFlow<Boolean> = _isBluetoothAvailable.asStateFlow()

    @Volatile
    private var appContextRef: Context? = null

    /** True if the user explicitly switched away from Bluetooth while the current BT device stayed connected. */
    @Volatile
    private var userManuallyOverrodeBluetooth: Boolean = false

    @Volatile
    private var hadBluetoothAvailable: Boolean = false

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            val ctx = appContextRef ?: return
            val wasBtAvailable = hadBluetoothAvailable
            val hasBtNow = refreshAvailableDevices(ctx)
            if (hasBtNow && !wasBtAvailable) {
                // Bluetooth headset/audio just connected — automatically switch active route to Bluetooth.
                userManuallyOverrodeBluetooth = false
                setRoute(ctx, AudioOutputRoute.BLUETOOTH)
            }
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            val ctx = appContextRef ?: return
            val btStillAvailable = refreshAvailableDevices(ctx)
            if (!btStillAvailable) {
                userManuallyOverrodeBluetooth = false
                if (_currentRoute.value == AudioOutputRoute.BLUETOOTH) {
                    val fallback = if (DirectMessageNotificationPrefs.isPttLoudspeakerEnabled(ctx)) {
                        AudioOutputRoute.SPEAKER
                    } else {
                        AudioOutputRoute.EARPIECE
                    }
                    setRoute(ctx, fallback)
                }
            }
        }
    }

    fun ensureInitialized(context: Context) {
        val appContext = context.applicationContext
        appContextRef = appContext
        registerAudioDeviceCallbackIfNeeded(appContext)
        val hasBluetooth = refreshAvailableDevices(appContext)
        if (initialized.compareAndSet(false, true)) {
            if (hasBluetooth) {
                userManuallyOverrodeBluetooth = false
                _currentRoute.value = AudioOutputRoute.BLUETOOTH
            } else {
                val savedLoudspeaker = runCatching {
                    DirectMessageNotificationPrefs.isPttLoudspeakerEnabled(appContext)
                }.getOrDefault(true)
                _currentRoute.value = if (savedLoudspeaker) {
                    AudioOutputRoute.SPEAKER
                } else {
                    AudioOutputRoute.EARPIECE
                }
            }
        }
    }

    /**
     * Automatically selects [AudioOutputRoute.BLUETOOTH] when a Bluetooth headset/audio device
     * is connected and the user has not explicitly switched away to Loudspeaker/Phone Speaker.
     */
    fun autoSelectBluetoothIfAvailable(context: Context): AudioOutputRoute {
        val appContext = context.applicationContext
        ensureInitialized(appContext)
        val hasBluetooth = refreshAvailableDevices(appContext)
        if (hasBluetooth && !userManuallyOverrodeBluetooth && _currentRoute.value != AudioOutputRoute.BLUETOOTH) {
            return setRoute(appContext, AudioOutputRoute.BLUETOOTH)
        }
        return _currentRoute.value
    }

    private fun registerAudioDeviceCallbackIfNeeded(appContext: Context) {
        if (!callbackRegistered.compareAndSet(false, true)) return
        runCatching {
            val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            audioManager?.registerAudioDeviceCallback(
                audioDeviceCallback,
                Handler(Looper.getMainLooper())
            )
        }.onFailure { err ->
            callbackRegistered.set(false)
            Log.w(TAG, "Failed to register AudioDeviceCallback: ${err.message}")
        }
    }

    /**
     * Checks whether a Bluetooth communication/audio headset is currently connected
     * using AudioManager APIs (requires no dangerous runtime Bluetooth permissions).
     */
    fun refreshAvailableDevices(context: Context): Boolean {
        val appContext = context.applicationContext
        appContextRef = appContext
        val hasBluetooth = runCatching {
            val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                ?: return@runCatching false

            val hasCommBluetooth = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                audioManager.availableCommunicationDevices.any { device ->
                    isBluetoothCommunicationDeviceType(device.type)
                }
            } else {
                false
            }

            val hasOutputBluetooth = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { device ->
                isBluetoothOutputDeviceType(device.type)
            }

            hasCommBluetooth || hasOutputBluetooth
        }.getOrDefault(false)

        hadBluetoothAvailable = hasBluetooth
        _isBluetoothAvailable.value = hasBluetooth
        return hasBluetooth
    }

    /**
     * Cycles to the next audio output route in a single tap:
     * - Without Bluetooth connected: Loudspeaker <-> Earpiece
     * - With Bluetooth connected: Loudspeaker -> Earpiece -> Bluetooth -> Loudspeaker
     */
    fun cycleRoute(
        context: Context,
        activeRoomManager: LiveKitRoomManager? = null
    ): AudioOutputRoute {
        val appContext = context.applicationContext
        ensureInitialized(appContext)
        val hasBluetooth = refreshAvailableDevices(appContext)
        val next = when (_currentRoute.value) {
            AudioOutputRoute.SPEAKER -> AudioOutputRoute.EARPIECE
            AudioOutputRoute.EARPIECE -> if (hasBluetooth) AudioOutputRoute.BLUETOOTH else AudioOutputRoute.SPEAKER
            AudioOutputRoute.BLUETOOTH -> AudioOutputRoute.SPEAKER
        }
        return setRoute(appContext, next, activeRoomManager)
    }

    /**
     * Applies an explicit audio output route across Private Voice/Video Calls,
     * Live PTT, any supplied Room LiveKitRoomManager, and the system AudioManager.
     */
    fun setRoute(
        context: Context,
        route: AudioOutputRoute,
        activeRoomManager: LiveKitRoomManager? = null
    ): AudioOutputRoute {
        val appContext = context.applicationContext
        ensureInitialized(appContext)
        val btAvailable = refreshAvailableDevices(appContext)
        val resolvedRoute = if (route == AudioOutputRoute.BLUETOOTH && !btAvailable) {
            AudioOutputRoute.SPEAKER
        } else {
            route
        }

        _currentRoute.value = resolvedRoute
        userManuallyOverrodeBluetooth = btAvailable && resolvedRoute != AudioOutputRoute.BLUETOOTH

        if (resolvedRoute != AudioOutputRoute.BLUETOOTH) {
            runCatching {
                DirectMessageNotificationPrefs.setPttLoudspeakerEnabled(
                    appContext,
                    resolvedRoute == AudioOutputRoute.SPEAKER
                )
            }
        }

        var routedViaLiveKit = false
        if (PrivateVoiceCallSessionManager.setAudioOutputRoute(appContext, resolvedRoute)) {
            routedViaLiveKit = true
        }
        if (LivePttSessionManager.setAudioOutputRoute(appContext, resolvedRoute)) {
            routedViaLiveKit = true
        }
        if (activeRoomManager != null) {
            activeRoomManager.setAudioOutputRoute(resolvedRoute)
            routedViaLiveKit = true
        }

        // Also apply directly on AudioManager when no active LiveKit room manager handled it
        // (e.g., while ringing, on lock screen, or switching output right before audio connects).
        if (!routedViaLiveKit) {
            val forceComm = resolvedRoute == AudioOutputRoute.BLUETOOTH && hasBluetoothCommunicationDevice(appContext)
            applyRouteToAudioManager(
                context = appContext,
                route = resolvedRoute,
                forceInCommunicationMode = forceComm
            )
        }

        return resolvedRoute
    }

    /**
     * Finds the best bidirectional Bluetooth communication device (SCO / BLE Headset / Hearing Aid)
     * that carries both speaker output and microphone input on Android 12+.
     */
    fun findBluetoothCommunicationDevice(context: Context): AudioDeviceInfo? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        return runCatching {
            val audioManager = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                ?: return@runCatching null
            val devices = audioManager.availableCommunicationDevices
            devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO }
                ?: devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BLE_HEADSET }
                ?: devices.firstOrNull { isBluetoothCommunicationDeviceType(it.type) }
        }.getOrNull()
    }

    /**
     * Finds a connected Bluetooth microphone input device (SCO / BLE Headset) for MediaRecorder/AudioRecord.
     */
    fun findBluetoothInputDevice(context: Context): AudioDeviceInfo? = runCatching {
        val audioManager = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return@runCatching null
        val inputs = audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)
        inputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO }
            ?: inputs.firstOrNull {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    it.type == AudioDeviceInfo.TYPE_BLE_HEADSET
            }
            ?: inputs.firstOrNull {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                    it.type == AudioDeviceInfo.TYPE_HEARING_AID
            }
    }.getOrNull()

    fun hasBluetoothCommunicationDevice(context: Context): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            findBluetoothCommunicationDevice(context) != null
        } else {
            val audioManager = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                ?: return@runCatching false
            audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any {
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO || isBluetoothCommunicationDeviceType(it.type)
            } || findBluetoothInputDevice(context) != null
        }
    }.getOrDefault(false)

    /**
     * Ensures the microphone routes through the connected Bluetooth headset whenever the user
     * has selected [AudioOutputRoute.BLUETOOTH] (for Live PTT, Voice Calls, Voice Notes, and
     * Voice-to-Text dictation). Returns true if Bluetooth mic routing was activated.
     */
    fun activateBluetoothMicIfSelected(context: Context): Boolean {
        val appContext = context.applicationContext
        ensureInitialized(appContext)
        if (_currentRoute.value != AudioOutputRoute.BLUETOOTH) return false
        val btAvailable = refreshAvailableDevices(appContext)
        if (!btAvailable || !hasBluetoothCommunicationDevice(appContext)) return false
        applyRouteToAudioManager(
            context = appContext,
            route = AudioOutputRoute.BLUETOOTH,
            forceInCommunicationMode = true
        )
        return true
    }

    /**
     * Reconciles AudioManager after a standalone mic recording (Voice Note / SpeechRecognizer)
     * finishes so active sessions keep their route and idle Bluetooth stays cleanly configured.
     */
    fun reapplyOrReleaseAfterStandaloneMic(context: Context) {
        val appContext = context.applicationContext
        val hasLiveSession = LivePttSessionManager.isConnected.value ||
            PrivateVoiceCallSessionManager.isVoiceCallActive.value ||
            LiveKitRoomManager.hasAnyActiveSession()
        if (hasLiveSession) {
            applyRouteToAudioManager(
                context = appContext,
                route = _currentRoute.value,
                forceInCommunicationMode = true
            )
        } else if (_currentRoute.value == AudioOutputRoute.BLUETOOTH && hasBluetoothCommunicationDevice(appContext)) {
            applyRouteToAudioManager(
                context = appContext,
                route = AudioOutputRoute.BLUETOOTH,
                forceInCommunicationMode = true
            )
        }
    }

    /**
     * Keeps this manager in sync when legacy loudspeaker-only toggles (such as lock-screen PTT)
     * switch between loudspeaker and earpiece.
     */
    fun syncRouteFromLoudspeakerPref(loudspeaker: Boolean) {
        val next = if (loudspeaker) AudioOutputRoute.SPEAKER else AudioOutputRoute.EARPIECE
        if (_currentRoute.value != next) {
            _currentRoute.value = next
        }
    }

    /**
     * Checks whether Android's active communication audio output currently matches [route].
     */
    fun isCurrentCommunicationDeviceMatching(context: Context, route: AudioOutputRoute): Boolean =
        runCatching {
            val audioManager = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                ?: return@runCatching true
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val activeType = audioManager.communicationDevice?.type
                when (route) {
                    AudioOutputRoute.SPEAKER -> activeType == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
                    AudioOutputRoute.EARPIECE -> activeType == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
                    AudioOutputRoute.BLUETOOTH -> activeType != null && isBluetoothCommunicationDeviceType(activeType)
                }
            } else {
                @Suppress("DEPRECATION")
                when (route) {
                    AudioOutputRoute.SPEAKER -> audioManager.isSpeakerphoneOn && !audioManager.isBluetoothScoOn
                    AudioOutputRoute.EARPIECE -> !audioManager.isSpeakerphoneOn && !audioManager.isBluetoothScoOn
                    AudioOutputRoute.BLUETOOTH -> audioManager.isBluetoothScoOn
                }
            }
        }.getOrDefault(false)

    /**
     * Applies the requested route directly on Android's AudioManager.
     */
    fun applyRouteToAudioManager(
        context: Context,
        route: AudioOutputRoute,
        forceInCommunicationMode: Boolean = true
    ) {
        runCatching {
            val appContext = context.applicationContext
            val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                ?: return@runCatching
            val btCommDevice = if (route == AudioOutputRoute.BLUETOOTH) {
                findBluetoothCommunicationDevice(appContext)
            } else {
                null
            }
            val hasBtComm = route == AudioOutputRoute.BLUETOOTH && (
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) btCommDevice != null
                else hasBluetoothCommunicationDevice(appContext)
                )
            val btAvailableNow = _isBluetoothAvailable.value || hasBtComm
            val keepNormalModeForBgVolumePtt =
                route == AudioOutputRoute.SPEAKER &&
                    !btAvailableNow && (
                        !forceInCommunicationMode ||
                            LivePttSessionManager.shouldUseNormalModeForBackgroundVolumePtt()
                        )
            if (keepNormalModeForBgVolumePtt) {
                if (audioManager.mode != AudioManager.MODE_NORMAL) {
                    audioManager.mode = AudioManager.MODE_NORMAL
                }
            } else if (forceInCommunicationMode || hasBtComm || btAvailableNow || route == AudioOutputRoute.EARPIECE) {
                if (audioManager.mode != AudioManager.MODE_IN_COMMUNICATION) {
                    audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (keepNormalModeForBgVolumePtt) {
                    // Clearing any communication device in MODE_NORMAL lets USAGE_MEDIA play
                    // cleanly over Loudspeaker or Bluetooth A2DP while Android routes hardware
                    // Volume Down directly to our MediaSession VolumeProvider.
                    @Suppress("DEPRECATION")
                    if (audioManager.isBluetoothScoOn) {
                        runCatching {
                            audioManager.isBluetoothScoOn = false
                            audioManager.stopBluetoothSco()
                        }
                    }
                    runCatching {
                        @Suppress("DEPRECATION")
                        audioManager.isSpeakerphoneOn = false
                    }
                    audioManager.clearCommunicationDevice()
                } else {
                    val devices = audioManager.availableCommunicationDevices
                    when (route) {
                        AudioOutputRoute.SPEAKER -> {
                            @Suppress("DEPRECATION")
                            if (audioManager.isBluetoothScoOn) {
                                runCatching {
                                    audioManager.isBluetoothScoOn = false
                                    audioManager.stopBluetoothSco()
                                }
                            }
                            val speaker = devices.firstOrNull {
                                it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
                            }
                            if (speaker != null) {
                                val applied = audioManager.setCommunicationDevice(speaker)
                                if (!applied) {
                                    runCatching { audioManager.clearCommunicationDevice() }
                                    audioManager.setCommunicationDevice(speaker)
                                }
                            }
                            // Belt-and-suspenders for OEM Android 12-14 HALs & Twilio AudioSwitch sync.
                            runCatching {
                                @Suppress("DEPRECATION")
                                audioManager.isSpeakerphoneOn = true
                            }
                        }
                        AudioOutputRoute.EARPIECE -> {
                            @Suppress("DEPRECATION")
                            if (audioManager.isBluetoothScoOn) {
                                runCatching {
                                    audioManager.isBluetoothScoOn = false
                                    audioManager.stopBluetoothSco()
                                }
                            }
                            runCatching {
                                @Suppress("DEPRECATION")
                                audioManager.isSpeakerphoneOn = false
                            }
                            val earpiece = devices.firstOrNull {
                                it.type == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
                            }
                            if (earpiece != null) {
                                audioManager.setCommunicationDevice(earpiece)
                            } else {
                                audioManager.clearCommunicationDevice()
                            }
                        }
                        AudioOutputRoute.BLUETOOTH -> {
                            runCatching {
                                @Suppress("DEPRECATION")
                                audioManager.isSpeakerphoneOn = false
                            }
                            val btDevice = btCommDevice ?: devices.firstOrNull {
                                isBluetoothCommunicationDeviceType(it.type)
                            }
                            if (btDevice != null) {
                                val applied = audioManager.setCommunicationDevice(btDevice)
                                if (!applied) {
                                    runCatching { audioManager.clearCommunicationDevice() }
                                    audioManager.setCommunicationDevice(btDevice)
                                }
                            }
                        }
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                if (keepNormalModeForBgVolumePtt) {
                    if (audioManager.isBluetoothScoOn) {
                        audioManager.isBluetoothScoOn = false
                        audioManager.stopBluetoothSco()
                    }
                    audioManager.isSpeakerphoneOn = false
                } else {
                    when (route) {
                        AudioOutputRoute.SPEAKER -> {
                            if (audioManager.isBluetoothScoOn) {
                                audioManager.isBluetoothScoOn = false
                                audioManager.stopBluetoothSco()
                            }
                            audioManager.isSpeakerphoneOn = true
                        }
                        AudioOutputRoute.EARPIECE -> {
                            if (audioManager.isBluetoothScoOn) {
                                audioManager.isBluetoothScoOn = false
                                audioManager.stopBluetoothSco()
                            }
                            audioManager.isSpeakerphoneOn = false
                        }
                        AudioOutputRoute.BLUETOOTH -> {
                            audioManager.isSpeakerphoneOn = false
                            audioManager.startBluetoothSco()
                            audioManager.isBluetoothScoOn = true
                        }
                    }
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "AudioManager route apply failed for $route: ${err.message}")
        }
    }

    /**
     * Releases any communication audio mode / forced communication device back to Android's
     * default media routing ([AudioManager.MODE_NORMAL]) so other apps (videos, music, system
     * loudspeaker) and hardware volume keys operate normally when VOX has no active audio/video session.
     */
    fun releaseToSystemMediaMode(context: Context) {
        runCatching {
            val audioManager = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                ?: return@runCatching
            @Suppress("DEPRECATION")
            if (audioManager.isBluetoothScoOn) {
                runCatching {
                    audioManager.isBluetoothScoOn = false
                    audioManager.stopBluetoothSco()
                }
            }
            runCatching {
                @Suppress("DEPRECATION")
                audioManager.isSpeakerphoneOn = false
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching { audioManager.clearCommunicationDevice() }
            }
            if (audioManager.mode != AudioManager.MODE_NORMAL) {
                audioManager.mode = AudioManager.MODE_NORMAL
            }
        }.onFailure { err ->
            Log.w(TAG, "AudioManager releaseToSystemMediaMode failed: ${err.message}")
        }
    }

    private fun isBluetoothCommunicationDeviceType(type: Int): Boolean {
        if (type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO) return true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && type == AudioDeviceInfo.TYPE_HEARING_AID) {
            return true
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            (type == AudioDeviceInfo.TYPE_BLE_HEADSET || type == AudioDeviceInfo.TYPE_BLE_SPEAKER)
        ) {
            return true
        }
        return false
    }

    private fun isBluetoothOutputDeviceType(type: Int): Boolean {
        if (type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO || type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP) {
            return true
        }
        return isBluetoothCommunicationDeviceType(type)
    }
}
