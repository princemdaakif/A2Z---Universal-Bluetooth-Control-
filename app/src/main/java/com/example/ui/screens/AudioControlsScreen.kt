package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NoiseAware
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.bluetooth.BluetoothDeviceUiModel
import com.example.bluetooth.EqState
import com.example.bluetooth.MediaControlState
import com.example.bluetooth.NoiseControlEngineType
import com.example.bluetooth.NoiseControlMode
import com.example.data.EqPresetEntity
import com.example.ui.components.CleanStatusChip
import com.example.ui.components.CleanSurfaceCard
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealDim
import com.example.ui.theme.AccentTealText
import com.example.ui.theme.MatteDivider
import com.example.ui.theme.MatteSurface
import com.example.ui.theme.MatteSurfaceElevated
import com.example.ui.theme.StatusError
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AudioControlsScreen(
    mediaState: MediaControlState,
    eqState: EqState,
    presets: List<EqPresetEntity>,
    activeDevice: BluetoothDeviceUiModel?,
    onNoiseModeChange: (NoiseControlMode) -> Unit,
    onRunAudioCheck: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onToggleEq: (Boolean) -> Unit,
    onBandChange: (Short, Short) -> Unit,
    onApplyPreset: (EqPresetEntity) -> Unit,
    onSaveCustomPreset: (String) -> Unit,
    onDeleteCustomPreset: (String) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onVirtualizerChange: (Int) -> Unit,
    onVolumeBoostToggle: (Boolean) -> Unit,
    onVolumeBoostGainChange: (Int) -> Unit,
    onLowLatencyToggle: (Boolean) -> Unit,
    onMicNsToggle: (Boolean) -> Unit,
    onLrBalanceChange: (Float) -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSetVolume: (Int) -> Unit,
    onToggleMute: () -> Unit,
    onOpenOutputSwitcher: () -> Unit
) {
    var showSaveDialog by remember { mutableStateOf(false) }
    var customName by remember { mutableStateOf("") }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = MatteSurface,
            title = { Text("Save EQ Preset", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text("Preset name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (customName.isNotBlank()) {
                            onSaveCustomPreset(customName)
                            customName = ""
                            showSaveDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentTeal, contentColor = AccentTealText)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    val volumePct = if (mediaState.maxVolume > 0) {
        ((mediaState.volume.toFloat() / mediaState.maxVolume.toFloat()) * 100f).roundToInt()
    } else 0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("audio_controls_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Audio · ANC / ENC / EQ",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = activeDevice?.let { "${it.displayName} · ${mediaState.activeOutputType}" }
                        ?: mediaState.activeOutputName,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        // 1. Universal Noise Control Card
        item {
            CleanSurfaceCard(modifier = Modifier.testTag("noise_control_card")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Noise Control",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    CleanStatusChip(
                        label = eqState.noiseEngine.label,
                        tint = if (eqState.noiseEngine == NoiseControlEngineType.HARDWARE_ANC) AccentTeal else TextSecondary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = eqState.hardwareAncDetail
                        ?: if (eqState.noiseEngine == NoiseControlEngineType.HARDWARE_ANC) {
                            "Verified hardware ANC control available for this device."
                        } else {
                            "Software Audio Processing — works on all Bluetooth earbuds and headsets."
                        },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NoiseModeButton(
                        title = "Off",
                        subtitle = "Standard",
                        icon = Icons.Rounded.VolumeOff,
                        selected = eqState.noiseMode == NoiseControlMode.OFF,
                        onClick = { onNoiseModeChange(NoiseControlMode.OFF) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("noise_mode_off")
                    )
                    NoiseModeButton(
                        title = "Noise Cut",
                        subtitle = if (eqState.hardwareAncAvailable) "ANC" else "Filter",
                        icon = Icons.Rounded.NoiseAware,
                        selected = eqState.noiseMode == NoiseControlMode.NOISE_REDUCTION,
                        onClick = { onNoiseModeChange(NoiseControlMode.NOISE_REDUCTION) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("noise_mode_reduction")
                    )
                    NoiseModeButton(
                        title = "Ambient",
                        subtitle = "Voice Focus",
                        icon = Icons.Rounded.Hearing,
                        selected = eqState.noiseMode == NoiseControlMode.AMBIENT,
                        onClick = { onNoiseModeChange(NoiseControlMode.AMBIENT) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("noise_mode_ambient")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = eqState.hardwareAncLastResult ?: eqState.noiseMode.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onRunAudioCheck,
                    enabled = !eqState.isCheckingAnc,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("run_audio_anc_check_btn"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AccentTeal.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = if (eqState.isCheckingAnc) "Checking Headset Capabilities..." else "Run Audio & ANC Check",
                        style = MaterialTheme.typography.labelMedium,
                        color = AccentTeal
                    )
                }

                eqState.lastAudioCheck?.let { report ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MatteSurfaceElevated,
                        border = BorderStroke(1.dp, MatteDivider)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Check Result · ${report.deviceName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = AccentTeal
                            )
                            Text(
                                text = report.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // 2. Equalizer Card
        item {
            CleanSurfaceCard(modifier = Modifier.testTag("equalizer_card")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = if (eqState.isEnabled) AccentTeal else TextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Equalizer",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (eqState.isEnabled) "Active · ${eqState.selectedPreset}" else "Off",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                    Switch(
                        checked = eqState.isEnabled,
                        enabled = eqState.isSupported,
                        onCheckedChange = onToggleEq,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = AccentTealText,
                            checkedTrackColor = AccentTeal,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = MatteSurfaceElevated,
                            uncheckedBorderColor = MatteDivider
                        ),
                        modifier = Modifier.testTag("eq_master_switch")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        val selected = eqState.selectedPreset == preset.name
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FilterChip(
                                selected = selected,
                                onClick = { onApplyPreset(preset) },
                                label = { Text(preset.name, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AccentTealDim,
                                    selectedLabelColor = AccentTeal,
                                    containerColor = MatteSurfaceElevated,
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = MatteDivider,
                                    selectedBorderColor = AccentTeal.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.testTag("eq_preset_${preset.name}")
                            )
                            if (!preset.isBuiltIn) {
                                IconButton(onClick = { onDeleteCustomPreset(preset.name) }) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "Delete preset",
                                        tint = StatusError,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                    FilterChip(
                        selected = false,
                        onClick = { showSaveDialog = true },
                        leadingIcon = {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp), tint = AccentTeal)
                        },
                        label = { Text("Save", style = MaterialTheme.typography.labelSmall, color = AccentTeal) },
                        colors = FilterChipDefaults.filterChipColors(containerColor = MatteSurfaceElevated),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = false,
                            borderColor = MatteDivider
                        ),
                        modifier = Modifier.testTag("save_eq_preset_btn")
                    )
                }

                if (eqState.bands.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = MatteDivider)
                    Spacer(modifier = Modifier.height(10.dp))

                    eqState.bands.forEach { band ->
                        val db = band.levelMb / 100f
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(band.label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text(
                                text = "${if (db >= 0f) "+" else ""}${String.format("%.1f", db)} dB",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (eqState.isEnabled) MaterialTheme.colorScheme.onSurface else TextMuted
                            )
                        }
                        Slider(
                            value = band.levelMb.toFloat(),
                            onValueChange = { onBandChange(band.index, it.roundToInt().toShort()) },
                            valueRange = band.minLevelMb.toFloat()..band.maxLevelMb.toFloat(),
                            enabled = eqState.isEnabled,
                            colors = SliderDefaults.colors(
                                thumbColor = AccentTeal,
                                activeTrackColor = AccentTeal,
                                inactiveTrackColor = MatteSurfaceElevated
                            ),
                            modifier = Modifier.testTag("eq_band_slider_${band.index}")
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "System global EQ bands are unavailable on this audio route.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            }
        }

        // 3. Bass Boost, Volume Booster, Spatial & L/R Balance
        item {
            CleanSurfaceCard(modifier = Modifier.testTag("enhancements_card")) {
                Text(
                    text = "Sound Enhancements",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Bass Boost
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Bass Boost", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = if (eqState.bassBoostSupported) "${eqState.bassBoostStrength / 10}%" else "Unavailable",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                Slider(
                    value = eqState.bassBoostStrength.toFloat(),
                    onValueChange = { onBassBoostChange(it.roundToInt()) },
                    valueRange = 0f..1000f,
                    enabled = eqState.bassBoostSupported && eqState.isEnabled,
                    colors = SliderDefaults.colors(
                        thumbColor = AccentTeal,
                        activeTrackColor = AccentTeal,
                        inactiveTrackColor = MatteSurfaceElevated
                    ),
                    modifier = Modifier.testTag("bass_boost_slider")
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Spatial / Virtualizer
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Spatial / Virtualizer", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = if (eqState.virtualizerSupported) "${eqState.virtualizerStrength / 10}%" else "Unavailable",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                Slider(
                    value = eqState.virtualizerStrength.toFloat(),
                    onValueChange = { onVirtualizerChange(it.roundToInt()) },
                    valueRange = 0f..1000f,
                    enabled = eqState.virtualizerSupported && eqState.isEnabled,
                    colors = SliderDefaults.colors(
                        thumbColor = AccentTeal,
                        activeTrackColor = AccentTeal,
                        inactiveTrackColor = MatteSurfaceElevated
                    ),
                    modifier = Modifier.testTag("virtualizer_slider")
                )

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MatteDivider)
                Spacer(modifier = Modifier.height(12.dp))

                // Safe Volume Booster (LoudnessEnhancer + Limiter)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Volume Booster (Safe Limiter)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            text = if (eqState.volumeBoostSupported) {
                                "Capped at +6.0 dB to prevent distortion"
                            } else {
                                "Unavailable on this audio route"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = eqState.volumeBoostEnabled,
                        enabled = eqState.volumeBoostSupported,
                        onCheckedChange = onVolumeBoostToggle,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = AccentTealText,
                            checkedTrackColor = AccentTeal,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = MatteSurfaceElevated,
                            uncheckedBorderColor = MatteDivider
                        ),
                        modifier = Modifier.testTag("volume_boost_switch")
                    )
                }
                if (eqState.volumeBoostSupported) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Boost Gain", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text("+${String.format("%.1f", eqState.volumeBoostGainMb / 100f)} dB", style = MaterialTheme.typography.labelSmall, color = AccentTeal)
                    }
                    Slider(
                        value = eqState.volumeBoostGainMb.toFloat(),
                        onValueChange = { onVolumeBoostGainChange(it.roundToInt()) },
                        valueRange = 0f..600f,
                        enabled = eqState.volumeBoostEnabled,
                        colors = SliderDefaults.colors(
                            thumbColor = AccentTeal,
                            activeTrackColor = AccentTeal,
                            inactiveTrackColor = MatteSurfaceElevated
                        ),
                        modifier = Modifier.testTag("volume_boost_slider")
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MatteDivider)
                Spacer(modifier = Modifier.height(12.dp))

                // L/R Audio Balance
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("L/R Audio Balance", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        val balText = when {
                            abs(eqState.lrBalance) < 0.03f -> "Centered"
                            eqState.lrBalance < 0f -> "Left ${(-eqState.lrBalance * 100).roundToInt()}%"
                            else -> "Right ${(eqState.lrBalance * 100).roundToInt()}%"
                        }
                        Text(
                            text = if (eqState.dynamicsProcessingAvailable) balText else "Requires Android 9+ DynamicsProcessing",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    TextButton(
                        onClick = { onLrBalanceChange(0f) },
                        enabled = eqState.dynamicsProcessingAvailable && abs(eqState.lrBalance) >= 0.03f
                    ) {
                        Text("Center", color = AccentTeal, style = MaterialTheme.typography.labelSmall)
                    }
                }
                Slider(
                    value = eqState.lrBalance,
                    onValueChange = onLrBalanceChange,
                    valueRange = -1f..1f,
                    enabled = eqState.dynamicsProcessingAvailable,
                    colors = SliderDefaults.colors(
                        thumbColor = AccentTeal,
                        activeTrackColor = AccentTeal,
                        inactiveTrackColor = MatteSurfaceElevated
                    ),
                    modifier = Modifier.testTag("lr_balance_slider")
                )
            }
        }

        // 4. Latency & Calls Card
        item {
            CleanSurfaceCard(modifier = Modifier.testTag("latency_calls_card")) {
                Text(
                    text = "Calls & Latency",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Low-Latency / Gaming", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                text = if (eqState.lowLatencySupported) {
                                    "Audio low-latency routing supported"
                                } else {
                                    "Not exposed by this device or phone"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = eqState.lowLatencyEnabled,
                        enabled = eqState.lowLatencySupported,
                        onCheckedChange = onLowLatencyToggle,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = AccentTealText,
                            checkedTrackColor = AccentTeal,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = MatteSurfaceElevated,
                            uncheckedBorderColor = MatteDivider
                        ),
                        modifier = Modifier.testTag("low_latency_switch")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MatteDivider)
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("ENC / Call Mic Noise Suppression", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            val nsNote = when {
                                eqState.encSessionActive ->
                                    "Active: NoiseSuppressor / AEC / AGC + vocal filter"
                                eqState.micNoiseSuppressionAvailable && !eqState.hasRecordAudioPermission ->
                                    "Grant Microphone permission for full NS / AEC / AGC"
                                eqState.micNoiseSuppressionAvailable && eqState.micEchoCancelAvailable ->
                                    "For calls (HFP/SCO) · NS + Echo Canceler ready"
                                eqState.micNoiseSuppressionAvailable ->
                                    "For calls (HFP/SCO) · Android NoiseSuppressor ready"
                                else -> "Requests system call noise reduction hint + vocal filter"
                            }
                            Text(
                                text = nsNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (eqState.encSessionActive) AccentTeal else TextSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = eqState.micNoiseSuppressionEnabled,
                        onCheckedChange = onMicNsToggle,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = AccentTealText,
                            checkedTrackColor = AccentTeal,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = MatteSurfaceElevated,
                            uncheckedBorderColor = MatteDivider
                        ),
                        modifier = Modifier.testTag("mic_ns_switch")
                    )
                }
                if (!eqState.hasRecordAudioPermission) {
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = onRequestMicPermission,
                        modifier = Modifier.testTag("grant_mic_enc_btn")
                    ) {
                        Text("Allow Microphone for Call ENC", color = AccentTeal, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // 5. Compact Playback & Output Volume Card
        item {
            CleanSurfaceCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = mediaState.trackTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${mediaState.activeOutputName} · Volume $volumePct%",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenOutputSwitcher,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MatteDivider),
                        modifier = Modifier.testTag("open_output_switcher_btn")
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp), tint = TextSecondary)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Output", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Slider(
                    value = mediaState.volume.toFloat(),
                    onValueChange = { onSetVolume(it.roundToInt()) },
                    valueRange = 0f..mediaState.maxVolume.toFloat().coerceAtLeast(1f),
                    steps = (mediaState.maxVolume - 1).coerceAtLeast(0),
                    colors = SliderDefaults.colors(
                        thumbColor = AccentTeal,
                        activeTrackColor = AccentTeal,
                        inactiveTrackColor = MatteSurfaceElevated
                    ),
                    modifier = Modifier.testTag("media_volume_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onPrevious, modifier = Modifier.testTag("media_prev_button")) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = TextSecondary)
                    }
                    FilledIconButton(
                        onClick = onPlayPause,
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("media_play_pause_button"),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = AccentTeal,
                            contentColor = AccentTealText
                        )
                    ) {
                        Icon(
                            imageVector = if (mediaState.isMusicActive) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play or pause",
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    IconButton(onClick = onNext, modifier = Modifier.testTag("media_next_button")) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = TextSecondary)
                    }
                    IconButton(onClick = onToggleMute, modifier = Modifier.testTag("volume_mute_button")) {
                        Icon(
                            imageVector = if (mediaState.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeMute,
                            contentDescription = if (mediaState.isMuted) "Unmute" else "Mute",
                            tint = if (mediaState.isMuted) StatusError else TextSecondary
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun NoiseModeButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) AccentTealDim else MatteSurfaceElevated,
        border = BorderStroke(1.dp, if (selected) AccentTeal.copy(alpha = 0.6f) else MatteDivider)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (selected) AccentTeal else TextSecondary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) AccentTeal else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}
