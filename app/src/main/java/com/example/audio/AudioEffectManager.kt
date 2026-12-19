package com.example.audio

import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.NoiseSuppressor
import android.media.audiofx.Virtualizer
import android.os.Build
import android.util.Log
import com.example.bluetooth.AdvancedFeatureType
import com.example.bluetooth.BluetoothDeviceUiModel
import com.example.bluetooth.EqBandInfo
import com.example.bluetooth.EqState
import com.example.bluetooth.NoiseControlEngineType
import com.example.bluetooth.NoiseControlMode
import com.example.data.EqPresetEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Dual-engine universal audio processor & Noise Control manager.
 *
 * 1. Hardware path: Checks whether the active Bluetooth device exposes verified ANC / Transparency
 *    capabilities. Never fabricates a hardware ANC toggle.
 * 2. Universal Software Fallback: Works on ALL Bluetooth headsets (including Classic BR/EDR earbuds)
 *    using standard Android AudioEffect APIs:
 *    - Equalizer (5-band / multi-band EQ + real-time rumble cut & vocal focus shaping)
 *    - BassBoost & Virtualizer
 *    - LoudnessEnhancer (safe limiter capped at +6 dB / +600 mB)
 *    - DynamicsProcessing (API 28+: L/R channel balance, gentle MBC noise-floor attenuation, safe peak limiter)
 *    - NoiseSuppressor / AcousticEchoCanceler availability check & call/mic hint
 */
class AudioEffectManager(private val context: Context? = null) {

    companion object {
        const val MAX_SAFE_BOOST_MB = 600 // +6.0 dB safe cap
    }

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var dynamicsProcessing: DynamicsProcessing? = null
    private var userBaseBandLevels = mutableMapOf<Short, Short>()

    private val _state = MutableStateFlow(EqState())
    val state: StateFlow<EqState> = _state.asStateFlow()

    fun initialize(
        initialEnabled: Boolean,
        initialPreset: String,
        initialNoiseMode: NoiseControlMode = NoiseControlMode.OFF,
        initialBoostEnabled: Boolean = false,
        initialBoostGainMb: Int = 0,
        initialLowLatency: Boolean = false,
        initialMicNs: Boolean = false,
        initialLrBalance: Float = 0f
    ) {
        release()
        var eqSupported = false
        var bands: List<EqBandInfo> = emptyList()
        var statusMsg: String? = null
        userBaseBandLevels.clear()

        try {
            val eq = Equalizer(0, 0)
            eq.enabled = initialEnabled || initialNoiseMode != NoiseControlMode.OFF
            equalizer = eq
            eqSupported = true
            val range = eq.bandLevelRange
            val minMb = range.getOrElse(0) { -1500 }
            val maxMb = range.getOrElse(1) { 1500 }
            val numBands = eq.numberOfBands.toInt().coerceAtLeast(0)
            bands = (0 until numBands).map { i ->
                val band = i.toShort()
                val freqHz = (eq.getCenterFreq(band) / 1000).coerceAtLeast(20)
                val level = eq.getBandLevel(band)
                userBaseBandLevels[band] = level
                EqBandInfo(
                    index = band,
                    centerFreqHz = freqHz,
                    levelMb = level,
                    minLevelMb = minMb,
                    maxLevelMb = maxMb
                )
            }
        } catch (e: Exception) {
            Log.w("AudioEffectMgr", "Global Equalizer unavailable", e)
            statusMsg = "System audio effects are limited on this route."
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

        var boostOk = false
        try {
            val le = LoudnessEnhancer(0)
            val clampedGain = initialBoostGainMb.coerceIn(0, MAX_SAFE_BOOST_MB)
            le.setTargetGain(clampedGain)
            le.enabled = initialBoostEnabled && clampedGain > 0
            loudnessEnhancer = le
            boostOk = true
        } catch (e: Exception) {
            Log.w("AudioEffectMgr", "LoudnessEnhancer unavailable", e)
        }

        var dpAvailable = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val config = DynamicsProcessing.Config.Builder(
                    DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                    2, // stereo L/R
                    true, 3,   // pre-EQ for rumble/clarity shaping
                    true, 3,   // MBC for gentle noise-floor attenuation
                    false, 0,
                    true       // limiter for safe volume boost
                ).build()
                val dp = DynamicsProcessing(0, 0, config)
                dp.enabled = initialEnabled || initialNoiseMode != NoiseControlMode.OFF || initialBoostEnabled || abs(initialLrBalance) > 0.01f
                dynamicsProcessing = dp
                dpAvailable = true
            } catch (e: Exception) {
                Log.w("AudioEffectMgr", "DynamicsProcessing unavailable", e)
            }
        }

        val micNsAvail = runCatching { NoiseSuppressor.isAvailable() }.getOrDefault(false)
        val aecAvail = runCatching { AcousticEchoCanceler.isAvailable() }.getOrDefault(false)
        val lowLatencyAvail = context?.packageManager?.hasSystemFeature(
            PackageManager.FEATURE_AUDIO_LOW_LATENCY
        ) == true

        _state.value = EqState(
            isSupported = eqSupported,
            isEnabled = initialEnabled && eqSupported,
            selectedPreset = initialPreset,
            bands = bands,
            bassBoostSupported = bassOk,
            bassBoostStrength = bassStrength,
            virtualizerSupported = virtOk,
            virtualizerStrength = virtStrength,
            noiseMode = initialNoiseMode,
            noiseEngine = NoiseControlEngineType.SOFTWARE_DSP,
            hardwareAncAvailable = false,
            hardwareAncDetail = null,
            volumeBoostSupported = boostOk,
            volumeBoostEnabled = initialBoostEnabled && boostOk,
            volumeBoostGainMb = initialBoostGainMb.coerceIn(0, MAX_SAFE_BOOST_MB),
            lowLatencySupported = lowLatencyAvail,
            lowLatencyEnabled = initialLowLatency && lowLatencyAvail,
            micNoiseSuppressionAvailable = micNsAvail,
            micEchoCancelAvailable = aecAvail,
            micNoiseSuppressionEnabled = initialMicNs && micNsAvail,
            dynamicsProcessingAvailable = dpAvailable,
            lrBalance = initialLrBalance.coerceIn(-1f, 1f),
            statusMessage = statusMsg
        )

        applyEffectiveProcessing()
    }

    /**
     * Checks the currently active Bluetooth device for verified hardware ANC / Transparency support.
     * Falls back transparently to Software Audio Processing for Classic BR/EDR and unsupported earbuds.
     */
    fun updateActiveDeviceCapability(device: BluetoothDeviceUiModel?) {
        val cap = device?.capabilityProfile
        val hasVerifiedAnc = cap?.supports(AdvancedFeatureType.ANC) == true
        val hasVerifiedTransparency = cap?.supports(AdvancedFeatureType.TRANSPARENCY) == true
        val hwAncAvailable = hasVerifiedAnc && hasVerifiedTransparency
        val lowLatencyHw = cap?.supports(AdvancedFeatureType.GAMING_MODE) == true ||
            context?.packageManager?.hasSystemFeature(PackageManager.FEATURE_AUDIO_LOW_LATENCY) == true

        _state.update { current ->
            current.copy(
                hardwareAncAvailable = hwAncAvailable,
                noiseEngine = if (hwAncAvailable) NoiseControlEngineType.HARDWARE_ANC else NoiseControlEngineType.SOFTWARE_DSP,
                hardwareAncDetail = when {
                    hwAncAvailable -> "Verified hardware ANC service detected"
                    device == null -> "Connect a headset to check hardware ANC support"
                    else -> "${device.displayName} uses standard Bluetooth audio — running real-time software DSP"
                },
                lowLatencySupported = lowLatencyHw
            )
        }
    }

    fun setNoiseControlMode(mode: NoiseControlMode) {
        _state.update { current ->
            val engineLabel = if (current.noiseEngine == NoiseControlEngineType.HARDWARE_ANC) {
                "Hardware ANC"
            } else {
                "Software Audio Processing"
            }
            current.copy(
                noiseMode = mode,
                statusMessage = "${mode.label} • $engineLabel"
            )
        }
        applyEffectiveProcessing()
    }

    fun setEnabled(enabled: Boolean) {
        try {
            equalizer?.enabled = enabled || _state.value.noiseMode != NoiseControlMode.OFF
            bassBoost?.enabled = enabled
            virtualizer?.enabled = enabled
            _state.update {
                it.copy(
                    isEnabled = enabled && it.isSupported,
                    statusMessage = if (enabled) "Equalizer active" else "Equalizer bypassed"
                )
            }
            applyEffectiveProcessing()
        } catch (e: Exception) {
            _state.update { it.copy(statusMessage = "Could not toggle EQ: ${e.message}") }
        }
    }

    fun setBandLevel(bandIndex: Short, levelMb: Short) {
        val current = _state.value
        val band = current.bands.firstOrNull { it.index == bandIndex } ?: return
        val clamped = levelMb.toInt().coerceIn(band.minLevelMb.toInt(), band.maxLevelMb.toInt()).toShort()
        userBaseBandLevels[bandIndex] = clamped
        _state.update { st ->
            st.copy(
                selectedPreset = "Custom",
                bands = st.bands.map { if (it.index == bandIndex) it.copy(levelMb = clamped) else it }
            )
        }
        applyEffectiveProcessing()
    }

    fun setBassBoost(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        try {
            bassBoost?.setStrength(clamped.toShort())
        } catch (e: Exception) {
            Log.w("AudioEffectMgr", "Failed setting BassBoost", e)
        }
        _state.update { it.copy(bassBoostStrength = clamped) }
    }

    fun setVirtualizer(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        try {
            virtualizer?.setStrength(clamped.toShort())
        } catch (e: Exception) {
            Log.w("AudioEffectMgr", "Failed setting Virtualizer", e)
        }
        _state.update { it.copy(virtualizerStrength = clamped) }
    }

    fun setVolumeBoostEnabled(enabled: Boolean) {
        val clamped = _state.value.volumeBoostGainMb.coerceIn(0, MAX_SAFE_BOOST_MB)
        try {
            loudnessEnhancer?.setTargetGain(if (enabled) clamped else 0)
            loudnessEnhancer?.enabled = enabled && clamped > 0
        } catch (e: Exception) {
            Log.w("AudioEffectMgr", "Failed toggling LoudnessEnhancer", e)
        }
        _state.update {
            it.copy(
                volumeBoostEnabled = enabled && it.volumeBoostSupported,
                statusMessage = if (enabled) "Safe volume boost active (+${String.format("%.1f", clamped / 100f)} dB)" else "Volume boost off"
            )
        }
        applyEffectiveProcessing()
    }

    fun setVolumeBoostGain(gainMb: Int) {
        val clamped = gainMb.coerceIn(0, MAX_SAFE_BOOST_MB)
        try {
            loudnessEnhancer?.setTargetGain(if (_state.value.volumeBoostEnabled) clamped else 0)
            loudnessEnhancer?.enabled = _state.value.volumeBoostEnabled && clamped > 0
        } catch (e: Exception) {
            Log.w("AudioEffectMgr", "Failed setting boost gain", e)
        }
        _state.update { it.copy(volumeBoostGainMb = clamped) }
        applyEffectiveProcessing()
    }

    fun setLowLatencyEnabled(enabled: Boolean) {
        val supported = _state.value.lowLatencySupported
        _state.update {
            it.copy(
                lowLatencyEnabled = enabled && supported,
                statusMessage = if (enabled && supported) {
                    "Low-latency audio hint requested"
                } else if (!supported) {
                    "Low-latency hardware mode not exposed by this device"
                } else {
                    "Standard latency mode"
                }
            )
        }
    }

    fun setMicNoiseSuppressionEnabled(enabled: Boolean) {
        try {
            val audioManager = context?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            // Apply standard Android voice-processing parameter hint when supported on HFP/SCO routes
            audioManager?.setParameters("noise_suppression=${if (enabled) "on" else "off"}")
        } catch (e: Exception) {
            Log.w("AudioEffectMgr", "Mic NS parameter hint ignored", e)
        }
        _state.update {
            it.copy(
                micNoiseSuppressionEnabled = enabled,
                statusMessage = if (enabled) "Mic noise suppression requested for calls/HFP" else "Mic noise suppression off"
            )
        }
    }

    fun setLrBalance(balance: Float) {
        val clamped = balance.coerceIn(-1f, 1f)
        _state.update { it.copy(lrBalance = clamped) }
        applyEffectiveProcessing()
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
            userBaseBandLevels[band.index] = targetMb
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
                statusMessage = "Preset applied: ${preset.name}"
            )
        }
        applyEffectiveProcessing()
    }

    /**
     * Combines the user's EQ curve with real-time Noise Control shaping (rumble cut / voice focus),
     * DynamicsProcessing noise-floor MBC, safe limiter, and L/R channel balance.
     */
    private fun applyEffectiveProcessing() {
        val st = _state.value
        val eqActive = st.isEnabled || st.noiseMode != NoiseControlMode.OFF
        try {
            equalizer?.enabled = eqActive
            st.bands.forEach { band ->
                val baseMb = if (st.isEnabled) (userBaseBandLevels[band.index] ?: band.levelMb).toInt() else 0
                val deltaMb = when (st.noiseMode) {
                    NoiseControlMode.OFF -> 0
                    NoiseControlMode.NOISE_REDUCTION -> when {
                        band.centerFreqHz <= 120 -> -650   // attenuate low-end rumble / transit hum
                        band.centerFreqHz <= 300 -> -250   // reduce boominess
                        band.centerFreqHz in 1000..4000 -> 200 // preserve vocal intelligibility
                        band.centerFreqHz >= 8000 -> -300  // gentle broadband hiss attenuation
                        else -> 0
                    }
                    NoiseControlMode.AMBIENT -> when {
                        band.centerFreqHz <= 150 -> -400   // clear out rumble so voices cut through
                        band.centerFreqHz in 900..4200 -> 450 // vocal/transparency focus lift
                        band.centerFreqHz >= 6000 -> 200   // crisp ambient cues
                        else -> 0
                    }
                }
                val target = (baseMb + deltaMb)
                    .coerceIn(band.minLevelMb.toInt(), band.maxLevelMb.toInt())
                    .toShort()
                equalizer?.setBandLevel(band.index, target)
            }
        } catch (e: Exception) {
            Log.w("AudioEffectMgr", "Error applying effective EQ/noise shaping", e)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val dp = dynamicsProcessing ?: return
            try {
                val shouldEnable = eqActive || st.volumeBoostEnabled || abs(st.lrBalance) > 0.01f
                dp.enabled = shouldEnable

                // Apply L/R balance safely via input gain (0 dB on dominant, attenuation on opposite side)
                val leftGainDb = if (st.lrBalance > 0f) (-18f * st.lrBalance) else 0f
                val rightGainDb = if (st.lrBalance < 0f) (-18f * (-st.lrBalance)) else 0f
                dp.setInputGainbyChannel(0, leftGainDb)
                dp.setInputGainbyChannel(1, rightGainDb)

                // Safe peak limiter to prevent clipping during Volume Boost
                val limiter = DynamicsProcessing.Limiter(
                    true,
                    st.volumeBoostEnabled,
                    0,
                    2f,   // attack ms
                    60f,  // release ms
                    6f,   // ratio
                    -1.0f, // threshold dB ceiling
                    0f    // post-gain dB
                )
                dp.setLimiterAllChannelsTo(limiter)

                // Gentle MBC noise-floor attenuation for Software Noise Reduction mode
                val mbcEnabled = st.noiseMode == NoiseControlMode.NOISE_REDUCTION
                val lowCut = DynamicsProcessing.EqBand(true, 110f, if (mbcEnabled) -5.0f else if (st.noiseMode == NoiseControlMode.AMBIENT) -3.0f else 0f)
                val midFocus = DynamicsProcessing.EqBand(true, 2200f, if (st.noiseMode == NoiseControlMode.AMBIENT) 4.0f else if (mbcEnabled) 1.5f else 0f)
                val highShelf = DynamicsProcessing.EqBand(true, 10000f, if (mbcEnabled) -2.5f else if (st.noiseMode == NoiseControlMode.AMBIENT) 1.5f else 0f)
                for (ch in 0..1) {
                    val preEq = dp.getPreEqByChannelIndex(ch)
                    preEq.isEnabled = st.noiseMode != NoiseControlMode.OFF
                    preEq.setBand(0, lowCut)
                    preEq.setBand(1, midFocus)
                    preEq.setBand(2, highShelf)
                    dp.setPreEqByChannelIndex(ch, preEq)

                    val mbc = dp.getMbcByChannelIndex(ch)
                    mbc.isEnabled = mbcEnabled
                    if (mbcEnabled) {
                        val floorBand = DynamicsProcessing.MbcBand(
                            true, 180f, 3f, 80f, 2f, -34f, 0f, -48f, 3f, 0f, 0f
                        )
                        mbc.setBand(0, floorBand)
                    }
                    dp.setMbcByChannelIndex(ch, mbc)
                }
            } catch (e: Exception) {
                Log.w("AudioEffectMgr", "Error updating DynamicsProcessing", e)
            }
        }
    }

    fun getNormalizedBandLevels(): List<Float> {
        return _state.value.bands.map { band ->
            val raw = userBaseBandLevels[band.index] ?: band.levelMb
            if (band.maxLevelMb > 0) (raw.toFloat() / band.maxLevelMb.toFloat()).coerceIn(-1f, 1f) else 0f
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { loudnessEnhancer?.release() }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { dynamicsProcessing?.release() }
        }
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
        dynamicsProcessing = null
    }
}
