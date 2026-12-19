package com.example.service

import com.example.bluetooth.NoiseControlMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

data class LiveAudioSnapshot(
    val isConnected: Boolean = false,
    val deviceAddress: String? = null,
    val deviceName: String = "No Device",
    val connectionMode: String = "Disconnected",
    val mainBatteryPct: Int? = null,
    val leftBatteryPct: Int? = null,
    val rightBatteryPct: Int? = null,
    val caseBatteryPct: Int? = null,
    val batterySource: String = "UNAVAILABLE",
    val noiseMode: NoiseControlMode = NoiseControlMode.OFF,
    val encEnabled: Boolean = false,
    val isHardwareAnc: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

sealed class ExternalControlEvent {
    data object ToggleAnc : ExternalControlEvent()
    data class SetNoiseMode(val mode: NoiseControlMode) : ExternalControlEvent()
    data object ToggleEnc : ExternalControlEvent()
    data object Disconnect : ExternalControlEvent()
    data object Refresh : ExternalControlEvent()
}

/**
 * In-process bridge connecting Notification actions, Home-Screen Widgets,
 * AudioStatusService, and ErdControlViewModel without complex service binding.
 */
object LiveAudioStateBridge {
    const val ACTION_TOGGLE_ANC = "com.erdcontrol.bluetooth.ACTION_TOGGLE_ANC"
    const val ACTION_SET_NOISE_MODE = "com.erdcontrol.bluetooth.ACTION_SET_NOISE_MODE"
    const val ACTION_TOGGLE_ENC = "com.erdcontrol.bluetooth.ACTION_TOGGLE_ENC"
    const val ACTION_DISCONNECT = "com.erdcontrol.bluetooth.ACTION_DISCONNECT"
    const val ACTION_REFRESH = "com.erdcontrol.bluetooth.ACTION_REFRESH"
    const val EXTRA_NOISE_MODE = "extra_noise_mode"
    const val EXTRA_OPEN_TAB = "extra_open_tab"

    @Volatile
    var latestSnapshot: LiveAudioSnapshot = LiveAudioSnapshot()
        private set

    private val _events = MutableSharedFlow<ExternalControlEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<ExternalControlEvent> = _events.asSharedFlow()

    fun updateSnapshot(snapshot: LiveAudioSnapshot) {
        latestSnapshot = snapshot
    }

    fun emit(event: ExternalControlEvent) {
        _events.tryEmit(event)
    }
}
