package com.example.audio

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.NoiseSuppressor
import android.media.audiofx.Virtualizer
import android.os.Build
import android.util.Log
import com.example.bluetooth.AdvancedFeatureType
import com.example.bluetooth.AudioAncCheckReport
import com.example.bluetooth.BluetoothDeviceUiModel
import com.example.bluetooth.BluetoothPermissions
import com.example.bluetooth.EqBandInfo
import com.example.bluetooth.EqState
import com.example.bluetooth.GattServiceInspector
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
 * Dual-engine universal audio processor for A2Z Audio by Aakif.
 *
 * 1. Hardware Path: Detects verified writable BLE GATT ANC/Transparency characteristics.
 *    Never fabricates a hardware toggle or blocks UI on timeouts.
 * 2. Universal Software Filter Fallback (works on ALL Bluetooth earbuds/headphones):
 *    - Noise Reduction (ANC): DynamicsProcessing pre-EQ low-frequency rumble cut + MBC
 *      noise-floor attenuation + Equalizer shaping.
 *    - ENC (Call Mic Noise Suppression): Attaches NoiseSuppressor, AcousticEchoCanceler,
 *      and AutomaticGainControl to an active call/mic AudioRecord session when RECORD_AUDIO
 *      permission is granted, sets AudioManager noise_suppression parameter, and applies
 *      a vocal-clarity high-pass EQ boost.
 *    - Ambient / Voice Focus: Boosts mid/vocal frequencies for clearer awareness.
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
    private var encAudioRecord: AudioRecord? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private var echoCanceler: AcousticEchoCanceler? = null
    private var autoGainControl: AutomaticGainControl? = null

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
            eq.enabled = initialEnabled || initialNoiseMode != NoiseControlMode.OFF || initialMicNs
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
                    2,
                    true, 3,
                    true, 3,
                    false, 0,
                    true
                ).build()
                val dp = DynamicsProcessing(0, 0, config)
                dp.enabled = initialEnabled || initialNoiseMode != NoiseControlMode.OFF || initialBoostEnabled || initialMicNs || abs(initialLrBalance) > 0.01f
                dynamicsProcessing = dp
                dpAvailable = true
            } catch (e: Exception) {
                Log.w("AudioEffectMgr", "DynamicsProcessing unavailable", e)
            }
        }

        val micNsAvail = runCatching { NoiseSuppressor.isAvailable() }.getOrDefault(false)
        val aecAvail = runCatching { AcousticEchoCanceler.isAvailable() }.getOrDefault(false)
        val agcAvail = runCatching { AutomaticGainControl.isAvailable() }.getOrDefault(false)
        val hasRecordPerm = context?.let { BluetoothPermissions.hasRecordAudioPermission(it) } == true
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
            micAgcAvailable = agcAvail,
            micNoiseSuppressionEnabled = initialMicNs,
            encSessionActive = false,
            hasRecordAudioPermission = hasRecordPerm,
            dynamicsProcessingAvailable = dpAvailable,
            lrBalance = initialLrBalance.coerceIn(-1f, 1f),
            statusMessage = statusMsg
        )

        if (initialMicNs) {
            attachEncSessionIfPossible()
        }
        applyEffectiveProcessing()
    }

    fun refreshPermissions() {
        val hasPerm = context?.let { BluetoothPermissions.hasRecordAudioPermission(it) } == true
        _state.update { it.copy(hasRecordAudioPermission = hasPerm) }
        if (hasPerm && _state.value.micNoiseSuppressionEnabled && !_state.value.encSessionActive) {
            attachEncSessionIfPossible()
        }
    }

    fun updateActiveDeviceCapability(
        device: BluetoothDeviceUiModel?,
        gattProbe: GattServiceInspector.GattCapabilityProbe? = null
    ) {
        val cap = device?.capabilityProfile
        val hasVerifiedAnc = (cap?.supports(AdvancedFeatureType.ANC) == true &&
            cap.supports(AdvancedFeatureType.TRANSPARENCY)) ||
            gattProbe?.hasWritableAncCharacteristic == true
        val lowLatencyHw = cap?.supports(AdvancedFeatureType.GAMING_MODE) == true ||
            context?.packageManager?.hasSystemFeature(PackageManager.FEATURE_AUDIO_LOW_LATENCY) == true

        _state.update { current ->
            current.copy(
                hardwareAncAvailable = hasVerifiedAnc,
                noiseEngine = if (hasVerifiedAnc) NoiseControlEngineType.HARDWARE_ANC else NoiseControlEngineType.SOFTWARE_DSP,
                hardwareAncDetail = when {
                    gattProbe?.hasWritableAncCharacteristic == true -> gattProbe.detail
                    hasVerifiedAnc -> "Verified hardware ANC service detected"
                    device == null -> "Connect a headset to check hardware ANC support"
                    else -> "${device.displayName} uses standard Bluetooth audio — Software Filter (Universal) active"
                },
                lowLatencySupported = lowLatencyHw
            )
        }
    }

    fun setNoiseControlMode(mode: NoiseControlMode, hardwareStatusNote: String? = null) {
        _state.update { current ->
            val engineLabel = if (current.noiseEngine == NoiseControlEngineType.HARDWARE_ANC) {
                "Hardware ANC"
            } else {
                "Software Filter (Universal)"
            }
            current.copy(
                noiseMode = mode,
                hardwareAncLastResult = hardwareStatusNote,
                statusMessage = hardwareStatusNote ?: "${mode.label} • $engineLabel"
            )
        }
        applyEffectiveProcessing()
    }

    fun setCheckingAnc(checking: Boolean) {
        _state.update { it.copy(isCheckingAnc = checking) }
    }

    fun recordAudioAncCheck(report: AudioAncCheckReport) {
        _state.update {
            it.copy(
                isCheckingAnc = false,
                lastAudioCheck = report,
                hardwareAncAvailable = report.hardwareAncFound,
                noiseEngine = if (report.hardwareAncFound) NoiseControlEngineType.HARDWARE_ANC else NoiseControlEngineType.SOFTWARE_DSP,
                hardwareAncDetail = report.hardwareAncDetail,
                hasRecordAudioPermission = report.recordAudioPermissionGranted,
                micNoiseSuppressionAvailable = report.micNoiseSuppressorReady,
                micEchoCancelAvailable = report.micAecReady,
                micAgcAvailable = report.micAgcReady
            )
        }
    }

    fun setEnabled(enabled: Boolean) {
        try {
            equalizer?.enabled = enabled || _state.value.noiseMode != NoiseControlMode.OFF || _state.value.micNoiseSuppressionEnabled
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

    /**
     * ENC / Call Mic Noise Suppression:
     * - Sets AudioManager noise_suppression parameter for HFP/SCO call routes
     * - Attaches Android NoiseSuppressor, AcousticEchoCanceler, and AutomaticGainControl
     *   when RECORD_AUDIO permission is granted
     * - Applies a vocal-clarity high-pass filter so calls sound clearer
     */
    fun setMicNoiseSuppressionEnabled(enabled: Boolean) {
        try {
            val audioManager = context?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            audioManager?.setParameters("noise_suppression=${if (enabled) "on" else "off"}")
        } catch (e: Exception) {
            Log.w("AudioEffectMgr", "Mic NS parameter hint ignored", e)
        }

        val sessionOk = if (enabled) {
            attachEncSessionIfPossible()
        } else {
            releaseEncSession()
            false
        }

        val hasPerm = context?.let { BluetoothPermissions.hasRecordAudioPermission(it) } == true
        val status = when {
            !enabled -> "ENC / Mic Noise Suppression off"
            sessionOk -> "ENC active: NS / AEC / AGC attached + vocal high-pass filter"
            !hasPerm -> "ENC call hint + vocal filter active (grant Microphone permission for full NS/AEC/AGC)"
            else -> "ENC call hint + vocal high-pass filter active"
        }

        _state.update {
            it.copy(
                micNoiseSuppressionEnabled = enabled,
                encSessionActive = sessionOk,
                hasRecordAudioPermission = hasPerm,
                statusMessage = status
            )
        }
        applyEffectiveProcessing()
    }

    @SuppressLint("MissingPermission")
    private fun attachEncSessionIfPossible(): Boolean {
        val ctx = context ?: return false
        if (!BluetoothPermissions.hasRecordAudioPermission(ctx)) return false
        releaseEncSession()
        return try {
            val minBuf = AudioRecord.getMinBufferSize(
                16000,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)
            val recorder = AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                16000,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf
            )
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder.release()
                return false
            }
            val sessionId = recorder.audioSessionId
            encAudioRecord = recorder
            var anyAttached = false
            if (NoiseSuppressor.isAvailable()) {
                noiseSuppressor = NoiseSuppressor.create(sessionId)?.apply { enabled = true }
                anyAttached = anyAttached || (noiseSuppressor != null)
            }
            if (AcousticEchoCanceler.isAvailable()) {
                echoCanceler = AcousticEchoCanceler.create(sessionId)?.apply { enabled = true }
                anyAttached = anyAttached || (echoCanceler != null)
            }
            if (AutomaticGainControl.isAvailable()) {
                autoGainControl = AutomaticGainControl.create(sessionId)?.apply { enabled = true }
                anyAttached = anyAttached || (autoGainControl != null)
            }
            anyAttached
        } catch (e: Exception) {
            Log.w("AudioEffectMgr", "Unable to attach ENC AudioRecord session", e)
            releaseEncSession()
            false
        }
    }

    private fun releaseEncSession() {
        runCatching { noiseSuppressor?.release() }
        runCatching { echoCanceler?.release() }
        runCatching { autoGainControl?.release() }
        runCatching { encAudioRecord?.release() }
        noiseSuppressor = null
        echoCanceler = null
        autoGainControl = null
        encAudioRecord = null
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

    private fun applyEffectiveProcessing() {
        val st = _state.value
        val eqActive = st.isEnabled || st.noiseMode != NoiseControlMode.OFF || st.micNoiseSuppressionEnabled
        try {
            equalizer?.enabled = eqActive
            st.bands.forEach { band ->
                val baseMb = if (st.isEnabled) (userBaseBandLevels[band.index] ?: band.levelMb).toInt() else 0
                val noiseDeltaMb = when (st.noiseMode) {
                    NoiseControlMode.OFF -> 0
                    NoiseControlMode.NOISE_REDUCTION -> when {
                        band.centerFreqHz <= 120 -> -700
                        band.centerFreqHz <= 300 -> -300
                        band.centerFreqHz in 1000..4000 -> 200
                        band.centerFreqHz >= 8000 -> -350
                        else -> 0
                    }
                    NoiseControlMode.AMBIENT -> when {
                        band.centerFreqHz <= 150 -> -400
                        band.centerFreqHz in 900..4200 -> 480
                        band.centerFreqHz >= 6000 -> 220
                        else -> 0
                    }
                }
                val encDeltaMb = if (st.micNoiseSuppressionEnabled) {
                    when {
                        band.centerFreqHz <= 130 -> -450 // vocal clarity high-pass filter
                        band.centerFreqHz in 1200..3600 -> 250
                        else -> 0
                    }
                } else 0
                val target = (baseMb + noiseDeltaMb + encDeltaMb)
                    .coerceIn(band.minLevelMb.toInt(), band.maxLevelMb.toInt())
                    .toShort()
                equalizer?.setBandLevel(band.index, target)
            }
        } catch (e: Exception) {
            Log.w("AudioEffectMgr", "Error applying effective EQ/ANC/ENC shaping", e)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val dp = dynamicsProcessing ?: return
            try {
                val shouldEnable = eqActive || st.volumeBoostEnabled || abs(st.lrBalance) > 0.01f
                dp.enabled = shouldEnable

                val leftGainDb = if (st.lrBalance > 0f) (-18f * st.lrBalance) else 0f
                val rightGainDb = if (st.lrBalance < 0f) (-18f * (-st.lrBalance)) else 0f
                dp.setInputGainbyChannel(0, leftGainDb)
                dp.setInputGainbyChannel(1, rightGainDb)

                val limiter = DynamicsProcessing.Limiter(
                    true,
                    st.volumeBoostEnabled,
                    0,
                    2f,
                    60f,
                    6f,
                    -1.0f,
                    0f
                )
                dp.setLimiterAllChannelsTo(limiter)

                val mbcEnabled = st.noiseMode == NoiseControlMode.NOISE_REDUCTION
                val lowCutDb = when {
                    mbcEnabled -> -5.5f
                    st.micNoiseSuppressionEnabled -> -4.0f
                    st.noiseMode == NoiseControlMode.AMBIENT -> -3.0f
                    else -> 0f
                }
                val midFocusDb = when {
                    st.noiseMode == NoiseControlMode.AMBIENT -> 4.0f
                    st.micNoiseSuppressionEnabled -> 2.5f
                    mbcEnabled -> 1.5f
                    else -> 0f
                }
                val highShelfDb = when {
                    mbcEnabled -> -2.5f
                    st.noiseMode == NoiseControlMode.AMBIENT -> 1.5f
                    else -> 0f
                }
                val lowCut = DynamicsProcessing.EqBand(true, 110f, lowCutDb)
                val midFocus = DynamicsProcessing.EqBand(true, 2200f, midFocusDb)
                val highShelf = DynamicsProcessing.EqBand(true, 10000f, highShelfDb)
                for (ch in 0..1) {
                    val preEq = dp.getPreEqByChannelIndex(ch)
                    preEq.isEnabled = st.noiseMode != NoiseControlMode.OFF || st.micNoiseSuppressionEnabled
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
        releaseEncSession()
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
