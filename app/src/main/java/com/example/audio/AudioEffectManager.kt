package com.example.audio

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.util.Log
import com.example.bluetooth.EqBandInfo
import com.example.bluetooth.EqState
import com.example.data.EqPresetEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

/**
 * Manages real phone-side Android AudioEffect processing (Equalizer, BassBoost, Virtualizer)
 * on global audio session 0 with graceful error handling for devices/routes where global effects
 * are restricted by the OEM.
 * Clearly operates phone-side only — never alters Bluetooth device internal firmware EQ.
 */
class AudioEffectManager {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null

    private val _state = MutableStateFlow(EqState())
    val state: StateFlow<EqState> = _state.asStateFlow()

    fun initialize(initialEnabled: Boolean, initialPreset: String) {
        release()
        var eqSupported = false
        var bands: List<EqBandInfo> = emptyList()
        var statusMsg: String? = null

        try {
            val eq = Equalizer(0, 0)
            eq.enabled = initialEnabled
            equalizer = eq
            eqSupported = true
            val range = eq.bandLevelRange
            val minMb = range.getOrElse(0) { -1500 }
            val maxMb = range.getOrElse(1) { 1500 }
            val numBands = eq.numberOfBands.toInt().coerceAtLeast(0)
            bands = (0 until numBands).map { i ->
                val band = i.toShort()
                val freqHz = (eq.getCenterFreq(band) / 1000).coerceAtLeast(20)
                EqBandInfo(
                    index = band,
                    centerFreqHz = freqHz,
                    levelMb = eq.getBandLevel(band),
                    minLevelMb = minMb,
                    maxLevelMb = maxMb
                )
            }
        } catch (e: Exception) {
            Log.w("AudioEffectMgr", "Global session 0 Equalizer unavailable", e)
            statusMsg = "System Equalizer unavailable on this audio route or device (${e.javaClass.simpleName})."
        }

        var bassOk = false
        var bassStrength = 0
        try {
            val bb = BassBoost(0, 0)
            bb.enabled = initialEnabled
            bassBoost = bb
            bassOk = bb.strengthSupported
            bassStrength = bb.roundedStrength.toInt()
        } catch (e: Exception) {
            Log.w("AudioEffectMgr", "BassBoost unavailable", e)
        }

        var virtOk = false
        var virtStrength = 0
        try {
            val vz = Virtualizer(0, 0)
            vz.enabled = initialEnabled
            virtualizer = vz
            virtOk = vz.strengthSupported
            virtStrength = vz.roundedStrength.toInt()
        } catch (e: Exception) {
            Log.w("AudioEffectMgr", "Virtualizer unavailable", e)
        }

        _state.value = EqState(
            isSupported = eqSupported,
            isEnabled = initialEnabled && eqSupported,
            selectedPreset = initialPreset,
            bands = bands,
            bassBoostSupported = bassOk,
            bassBoostStrength = bassStrength,
            virtualizerSupported = virtOk,
            virtualizerStrength = virtStrength,
            statusMessage = statusMsg
        )
    }

    fun setEnabled(enabled: Boolean) {
        try {
            equalizer?.enabled = enabled
            bassBoost?.enabled = enabled
            virtualizer?.enabled = enabled
            _state.update {
                it.copy(
                    isEnabled = enabled && it.isSupported,
                    statusMessage = if (enabled) "Phone-side EQ active" else "Phone-side EQ bypassed"
                )
            }
        } catch (e: Exception) {
            _state.update { it.copy(statusMessage = "Could not toggle EQ: ${e.message}") }
        }
    }

    fun setBandLevel(bandIndex: Short, levelMb: Short) {
        val current = _state.value
        val band = current.bands.firstOrNull { it.index == bandIndex } ?: return
        val clamped = levelMb.toInt().coerceIn(band.minLevelMb.toInt(), band.maxLevelMb.toInt()).toShort()
        try {
            equalizer?.setBandLevel(bandIndex, clamped)
        } catch (e: Exception) {
            Log.w("AudioEffectMgr", "Failed setting band level", e)
        }
        _state.update { st ->
            st.copy(
                selectedPreset = "Custom EQ",
                bands = st.bands.map { if (it.index == bandIndex) it.copy(levelMb = clamped) else it }
            )
        }
    }

    fun setBassBoost(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        try {
            bassBoost?.setStrength(clamped.toShort())
        } catch (e: Exception) {
            Log.w("AudioEffectMgr", "Failed setting BassBoost", e)
        }
        _state.update { it.copy(bassBoostStrength = clamped, selectedPreset = "Custom EQ") }
    }

    fun setVirtualizer(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        try {
            virtualizer?.setStrength(clamped.toShort())
        } catch (e: Exception) {
            Log.w("AudioEffectMgr", "Failed setting Virtualizer", e)
        }
        _state.update { it.copy(virtualizerStrength = clamped, selectedPreset = "Custom EQ") }
    }

    fun applyPreset(preset: EqPresetEntity) {
        val ratios = preset.normalizedLevelsCsv.split(",").mapNotNull { it.trim().toFloatOrNull() }
        val current = _state.value
        val updatedBands = current.bands.mapIndexed { idx, band ->
            val ratio = if (ratios.isNotEmpty()) {
                val mappedIdx = ((idx.toFloat() / current.bands.size.coerceAtLeast(1)) * ratios.size)
                    .toInt().coerceIn(0, ratios.lastIndex)
                ratios[mappedIdx]
            } else 0f
            val targetMb = (ratio * band.maxLevelMb).roundToInt()
                .coerceIn(band.minLevelMb.toInt(), band.maxLevelMb.toInt())
                .toShort()
            try {
                equalizer?.setBandLevel(band.index, targetMb)
            } catch (_: Exception) {
            }
            band.copy(levelMb = targetMb)
        }

        val bb = preset.bassBoostStrength.coerceIn(0, 1000)
        val vz = preset.virtualizerStrength.coerceIn(0, 1000)
        try {
            bassBoost?.setStrength(bb.toShort())
        } catch (_: Exception) {
        }
        try {
            virtualizer?.setStrength(vz.toShort())
        } catch (_: Exception) {
        }

        _state.update {
            it.copy(
                selectedPreset = preset.name,
                bands = updatedBands,
                bassBoostStrength = bb,
                virtualizerStrength = vz,
                statusMessage = "Applied phone-side preset: ${preset.name}"
            )
        }
    }

    fun getNormalizedBandLevels(): List<Float> {
        return _state.value.bands.map { band ->
            if (band.maxLevelMb > 0) (band.levelMb.toFloat() / band.maxLevelMb.toFloat()).coerceIn(-1f, 1f) else 0f
        }
    }

    fun release() {
        try {
            equalizer?.release()
        } catch (_: Exception) {
        }
        try {
            bassBoost?.release()
        } catch (_: Exception) {
        }
        try {
            virtualizer?.release()
        } catch (_: Exception) {
        }
        equalizer = null
        bassBoost = null
        virtualizer = null
    }
}
