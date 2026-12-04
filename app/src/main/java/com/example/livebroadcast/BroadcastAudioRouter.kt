package com.example.livebroadcast

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Available hardware audio output routes for the live audio broadcast studio.
 */
enum class BroadcastAudioRoute(
    val arabicLabel: String,
    val shortConsoleLabel: String
) {
    SPEAKER("مكبّر الصوت", "مكبّر"),
    EARPIECE("سماعة الأذن", "سماعة"),
    BLUETOOTH("بلوتوث", "بلوتوث")
}

/**
 * Native Android Audio Routing & Focus manager for WebRTC Live Audio Broadcasts.
 * Every AudioManager & setCommunicationDevice call is wrapped in try/catch(Throwable)
 * and restores MODE_NORMAL cleanly on release().
 */
class BroadcastAudioRouter(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager: AudioManager? = try {
        appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    } catch (_: Throwable) {
        null
    }

    private val _currentRoute = MutableStateFlow(BroadcastAudioRoute.SPEAKER)
    val currentRoute: StateFlow<BroadcastAudioRoute> = _currentRoute.asStateFlow()

    private val _hasBluetoothAvailable = MutableStateFlow(false)
    val hasBluetoothAvailable: StateFlow<Boolean> = _hasBluetoothAvailable.asStateFlow()

    private var focusRequest: AudioFocusRequest? = null
    private var previousMode: Int = AudioManager.MODE_NORMAL
    private var previousSpeakerphone: Boolean = false
    private var isStarted: Boolean = false
    private var isReleased: Boolean = false

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { _ ->
        if (isStarted && !isReleased) {
            applyRouteInternal(_currentRoute.value)
        }
    }

    fun start() {
        val am = audioManager ?: return
        if (isStarted && !isReleased) {
            refreshAvailableDevices()
            applyRouteInternal(_currentRoute.value)
            return
        }
        isReleased = false
        isStarted = true
        try {
            previousMode = am.mode
            @Suppress("DEPRECATION")
            previousSpeakerphone = am.isSpeakerphoneOn
        } catch (_: Throwable) {
        }
        requestVoiceAudioFocus(am)
        refreshAvailableDevices()

        val initialRoute = when {
            _hasBluetoothAvailable.value -> BroadcastAudioRoute.BLUETOOTH
            hasWiredHeadsetConnected(am) -> BroadcastAudioRoute.EARPIECE
            else -> BroadcastAudioRoute.SPEAKER
        }
        _currentRoute.value = initialRoute
        applyRouteInternal(initialRoute)
    }

    fun refreshAvailableDevices() {
        val am = audioManager ?: return
        val btAvailable = findBluetoothDevice(am) != null
        _hasBluetoothAvailable.value = btAvailable
        if (!btAvailable && _currentRoute.value == BroadcastAudioRoute.BLUETOOTH) {
            _currentRoute.value = BroadcastAudioRoute.SPEAKER
        }
    }

    fun selectRoute(route: BroadcastAudioRoute) {
        if (isReleased) return
        refreshAvailableDevices()
        val effectiveRoute = if (route == BroadcastAudioRoute.BLUETOOTH && !_hasBluetoothAvailable.value) {
            BroadcastAudioRoute.SPEAKER
        } else {
            route
        }
        _currentRoute.value = effectiveRoute
        applyRouteInternal(effectiveRoute)
    }

    fun cycleRoute(): BroadcastAudioRoute {
        refreshAvailableDevices()
        val next = when (_currentRoute.value) {
            BroadcastAudioRoute.SPEAKER -> BroadcastAudioRoute.EARPIECE
            BroadcastAudioRoute.EARPIECE -> {
                if (_hasBluetoothAvailable.value) BroadcastAudioRoute.BLUETOOTH
                else BroadcastAudioRoute.SPEAKER
            }
            BroadcastAudioRoute.BLUETOOTH -> BroadcastAudioRoute.SPEAKER
        }
        selectRoute(next)
        return next
    }

    fun reapplyCurrentRoute() {
        if (!isStarted || isReleased) return
        refreshAvailableDevices()
        applyRouteInternal(_currentRoute.value)
    }

    fun release() {
        if (isReleased) return
        isReleased = true
        isStarted = false
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                am.clearCommunicationDevice()
            } else {
                @Suppress("DEPRECATION")
                if (am.isBluetoothScoOn) {
                    am.stopBluetoothSco()
                    am.isBluetoothScoOn = false
                }
            }
            @Suppress("DEPRECATION")
            am.isSpeakerphoneOn = previousSpeakerphone
            am.mode = AudioManager.MODE_NORMAL
        } catch (_: Throwable) {
        }
        abandonVoiceAudioFocus(am)
    }

    private fun requestVoiceAudioFocus(am: AudioManager) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(attrs)
                    .setAcceptsDelayedFocusGain(false)
                    .setWillPauseWhenDucked(false)
                    .setOnAudioFocusChangeListener(focusChangeListener)
                    .build()
                focusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    focusChangeListener,
                    AudioManager.STREAM_VOICE_CALL,
                    AudioManager.AUDIOFOCUS_GAIN
                )
            }
        } catch (_: Throwable) {
        }
    }

    private fun abandonVoiceAudioFocus(am: AudioManager) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { am.abandonAudioFocusRequest(it) }
                focusRequest = null
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(focusChangeListener)
            }
        } catch (_: Throwable) {
        }
    }

    private fun applyRouteInternal(route: BroadcastAudioRoute) {
        val am = audioManager ?: return
        try {
            am.mode = AudioManager.MODE_IN_COMMUNICATION
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val devices = am.availableCommunicationDevices
                val targetDevice: AudioDeviceInfo? = when (route) {
                    BroadcastAudioRoute.BLUETOOTH -> findBluetoothDevice(am)
                    BroadcastAudioRoute.SPEAKER -> {
                        devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                    }
                    BroadcastAudioRoute.EARPIECE -> {
                        devices.firstOrNull {
                            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                                it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                                it.type == AudioDeviceInfo.TYPE_USB_HEADSET
                        } ?: devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE }
                    }
                }
                if (targetDevice != null) {
                    am.setCommunicationDevice(targetDevice)
                } else if (route != BroadcastAudioRoute.SPEAKER) {
                    am.clearCommunicationDevice()
                }
                @Suppress("DEPRECATION")
                am.isSpeakerphoneOn = (route == BroadcastAudioRoute.SPEAKER)
            } else {
                @Suppress("DEPRECATION")
                when (route) {
                    BroadcastAudioRoute.BLUETOOTH -> {
                        am.isSpeakerphoneOn = false
                        am.startBluetoothSco()
                        am.isBluetoothScoOn = true
                    }
                    BroadcastAudioRoute.SPEAKER -> {
                        if (am.isBluetoothScoOn) {
                            am.stopBluetoothSco()
                            am.isBluetoothScoOn = false
                        }
                        am.isSpeakerphoneOn = true
                    }
                    BroadcastAudioRoute.EARPIECE -> {
                        if (am.isBluetoothScoOn) {
                            am.stopBluetoothSco()
                            am.isBluetoothScoOn = false
                        }
                        am.isSpeakerphoneOn = false
                    }
                }
            }
        } catch (_: Throwable) {
        }
    }

    private fun findBluetoothDevice(am: AudioManager): AudioDeviceInfo? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                am.availableCommunicationDevices.firstOrNull { dev ->
                    dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                        dev.type == AudioDeviceInfo.TYPE_BLE_HEADSET
                }
            } else {
                am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull { dev ->
                    dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                        dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP
                }
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun hasWiredHeadsetConnected(am: AudioManager): Boolean {
        return try {
            am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { dev ->
                dev.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                    dev.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                    dev.type == AudioDeviceInfo.TYPE_USB_HEADSET
            }
        } catch (_: Throwable) {
            false
        }
    }
}
