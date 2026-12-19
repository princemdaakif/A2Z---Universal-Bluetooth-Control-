package com.example.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import com.example.bluetooth.AudioOutputRoute
import com.example.bluetooth.MediaControlState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Universal audio & media controller using standard Android AudioManager APIs.
 * Dispatches standard media key events (Play/Pause, Next, Previous), controls
 * STREAM_MUSIC volume & mute, tracks active audio output routes (A2DP/SCO/BLE/Speaker/Wired/USB),
 * and opens the system audio output switcher when requested.
 */
class MediaControlManager(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val _state = MutableStateFlow(MediaControlState())
    val state: StateFlow<MediaControlState> = _state.asStateFlow()

    private var lastNonZeroVolume = 6
    private var receiverRegistered = false
    private var callbackRegistered = false

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            refreshState()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            refreshState()
        }
    }

    private val volumeReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action == "android.media.VOLUME_CHANGED_ACTION") {
                refreshState()
            }
        }
    }

    fun initialize() {
        val am = audioManager ?: return
        if (!callbackRegistered) {
            am.registerAudioDeviceCallback(audioDeviceCallback, null)
            callbackRegistered = true
        }
        if (!receiverRegistered) {
            val filter = IntentFilter("android.media.VOLUME_CHANGED_ACTION")
            ContextCompat.registerReceiver(context, volumeReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
            receiverRegistered = true
        }
        refreshState()
    }

    fun refreshState() {
        val am = audioManager ?: return
        val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val curVol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        if (curVol > 0) lastNonZeroVolume = curVol
        val isMuted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            am.isStreamMute(AudioManager.STREAM_MUSIC) || curVol == 0
        } else {
            curVol == 0
        }

        val outputs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val routes = mutableListOf<AudioOutputRoute>()
        outputs.forEach { info ->
            val typeLabel = describeDeviceType(info.type)
            val isBt = isBluetoothType(info.type)
            if (typeLabel != null) {
                val productName = info.productName?.toString()?.takeIf { it.isNotBlank() } ?: typeLabel
                val key = "${info.id}_${info.type}"
                routes.add(
                    AudioOutputRoute(
                        id = key,
                        name = productName,
                        typeLabel = typeLabel,
                        isBluetooth = isBt,
                        isActive = false
                    )
                )
            }
        }

        // Determine highest-priority active audio route
        val activeIdx = routes.indexOfFirst { it.isBluetooth }
            .takeIf { it >= 0 }
            ?: routes.indexOfFirst { it.typeLabel.contains("Wired", ignoreCase = true) || it.typeLabel.contains("USB", ignoreCase = true) }
                .takeIf { it >= 0 }
            ?: routes.indexOfFirst { it.typeLabel.contains("Speaker", ignoreCase = true) }

        val finalRoutes = routes.mapIndexed { idx, route ->
            route.copy(isActive = idx == activeIdx)
        }
        val activeRoute = finalRoutes.firstOrNull { it.isActive }

        _state.update {
            it.copy(
                isMusicActive = am.isMusicActive,
                volume = curVol,
                maxVolume = maxVol,
                isMuted = isMuted,
                activeOutputName = activeRoute?.name ?: "Phone Speaker",
                activeOutputType = activeRoute?.typeLabel ?: "Built-in Speaker",
                isBluetoothOutputActive = activeRoute?.isBluetooth == true,
                availableOutputs = finalRoutes
            )
        }
    }

    fun playPause() {
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, "Sent Play/Pause via MediaSession/AudioManager")
    }

    fun nextTrack() {
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT, "Sent Next Track command")
    }

    fun previousTrack() {
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS, "Sent Previous Track command")
    }

    fun volumeUp() {
        val am = audioManager ?: return
        am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, 0)
        refreshState()
        _state.update { it.copy(lastActionStatus = "Volume increased") }
    }

    fun volumeDown() {
        val am = audioManager ?: return
        am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, 0)
        refreshState()
        _state.update { it.copy(lastActionStatus = "Volume decreased") }
    }

    fun setVolume(level: Int) {
        val am = audioManager ?: return
        val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        am.setStreamVolume(AudioManager.STREAM_MUSIC, level.coerceIn(0, maxVol), 0)
        refreshState()
    }

    fun toggleMute() {
        val am = audioManager ?: return
        val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        if (cur > 0) {
            lastNonZeroVolume = cur
            am.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
            _state.update { it.copy(lastActionStatus = "Audio muted") }
        } else {
            val restore = lastNonZeroVolume.coerceAtLeast(1)
            am.setStreamVolume(AudioManager.STREAM_MUSIC, restore, 0)
            _state.update { it.copy(lastActionStatus = "Audio unmuted") }
        }
        refreshState()
    }

    fun openAudioOutputSwitcher() {
        try {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Intent(Settings.Panel.ACTION_VOLUME)
            } else {
                Intent(Settings.ACTION_SOUND_SETTINGS)
            }.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            _state.update { it.copy(lastActionStatus = "Opened system audio output panel") }
        } catch (e: Exception) {
            Log.w("MediaControlMgr", "Could not open volume panel", e)
            _state.update { it.copy(lastActionStatus = "System audio panel unavailable") }
        }
    }

    private fun dispatchMediaKey(keyCode: Int, statusLabel: String) {
        val am = audioManager ?: return
        try {
            val now = SystemClock.uptimeMillis()
            val downEvent = KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0)
            val upEvent = KeyEvent(now, now + 10, KeyEvent.ACTION_UP, keyCode, 0)
            am.dispatchMediaKeyEvent(downEvent)
            am.dispatchMediaKeyEvent(upEvent)
            refreshState()
            _state.update { it.copy(lastActionStatus = statusLabel) }
        } catch (e: Exception) {
            Log.w("MediaControlMgr", "Media key dispatch error", e)
            _state.update { it.copy(lastActionStatus = "Media command failed: ${e.message}") }
        }
    }

    private fun describeDeviceType(type: Int): String? = when (type) {
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth A2DP"
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth SCO"
        AudioDeviceInfo.TYPE_BLE_HEADSET -> "LE Audio Headset"
        AudioDeviceInfo.TYPE_BLE_SPEAKER -> "LE Audio Speaker"
        AudioDeviceInfo.TYPE_BLE_BROADCAST -> "Auracast Broadcast"
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "Wired Headphones"
        AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Wired Headset"
        AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_DEVICE -> "USB Audio"
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Phone Speaker"
        else -> null
    }

    private fun isBluetoothType(type: Int): Boolean = type in setOf(
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
        AudioDeviceInfo.TYPE_BLE_HEADSET,
        AudioDeviceInfo.TYPE_BLE_SPEAKER,
        AudioDeviceInfo.TYPE_BLE_BROADCAST
    )

    fun release() {
        if (callbackRegistered) {
            try {
                audioManager?.unregisterAudioDeviceCallback(audioDeviceCallback)
            } catch (_: Exception) {
            }
            callbackRegistered = false
        }
        if (receiverRegistered) {
            try {
                context.unregisterReceiver(volumeReceiver)
            } catch (_: Exception) {
            }
            receiverRegistered = false
        }
    }
}
