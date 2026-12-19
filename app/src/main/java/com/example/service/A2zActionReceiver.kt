package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.bluetooth.NoiseControlMode
import com.example.widget.WidgetUpdater

/**
 * Handles quick action taps from the ongoing battery notification and home-screen widgets.
 */
class A2zActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val current = LiveAudioStateBridge.latestSnapshot
        when (action) {
            LiveAudioStateBridge.ACTION_TOGGLE_ANC -> {
                val nextMode = when (current.noiseMode) {
                    NoiseControlMode.OFF -> NoiseControlMode.NOISE_REDUCTION
                    NoiseControlMode.NOISE_REDUCTION -> NoiseControlMode.AMBIENT
                    NoiseControlMode.AMBIENT -> NoiseControlMode.OFF
                }
                LiveAudioStateBridge.updateSnapshot(current.copy(noiseMode = nextMode, updatedAt = System.currentTimeMillis()))
                LiveAudioStateBridge.emit(ExternalControlEvent.ToggleAnc)
                WidgetUpdater.updateAll(context)
                AudioStatusService.refreshNotification(context)
            }

            LiveAudioStateBridge.ACTION_SET_NOISE_MODE -> {
                val modeName = intent.getStringExtra(LiveAudioStateBridge.EXTRA_NOISE_MODE) ?: return
                val mode = runCatching { NoiseControlMode.valueOf(modeName) }.getOrNull() ?: return
                LiveAudioStateBridge.updateSnapshot(current.copy(noiseMode = mode, updatedAt = System.currentTimeMillis()))
                LiveAudioStateBridge.emit(ExternalControlEvent.SetNoiseMode(mode))
                WidgetUpdater.updateAll(context)
                AudioStatusService.refreshNotification(context)
            }

            LiveAudioStateBridge.ACTION_TOGGLE_ENC -> {
                LiveAudioStateBridge.updateSnapshot(
                    current.copy(encEnabled = !current.encEnabled, updatedAt = System.currentTimeMillis())
                )
                LiveAudioStateBridge.emit(ExternalControlEvent.ToggleEnc)
                WidgetUpdater.updateAll(context)
                AudioStatusService.refreshNotification(context)
            }

            LiveAudioStateBridge.ACTION_DISCONNECT -> {
                LiveAudioStateBridge.emit(ExternalControlEvent.Disconnect)
            }

            LiveAudioStateBridge.ACTION_REFRESH -> {
                LiveAudioStateBridge.emit(ExternalControlEvent.Refresh)
                WidgetUpdater.updateAll(context)
                AudioStatusService.refreshNotification(context)
            }
        }
    }
}
