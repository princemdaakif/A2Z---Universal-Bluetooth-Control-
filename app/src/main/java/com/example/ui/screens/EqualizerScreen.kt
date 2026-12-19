package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.bluetooth.EqState
import com.example.data.EqPresetEntity
import com.example.ui.components.CyberHudCard
import com.example.ui.components.CyberSectionHeader
import com.example.ui.components.CyberSoundWaveCanvas
import com.example.ui.components.NoticeHudBanner
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberCardSurface
import com.example.ui.theme.CyberCrimson
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberMagenta
import com.example.ui.theme.CyberOutline
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberVoidBlack
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonCyan
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EqualizerScreen(
    eqState: EqState,
    presets: List<EqPresetEntity>,
    onBack: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onBandChange: (Short, Short) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onVirtualizerChange: (Int) -> Unit,
    onApplyPreset: (EqPresetEntity) -> Unit,
    onSaveCustomPreset: (String) -> Unit,
    onDeleteCustomPreset: (String) -> Unit
) {
    var showSaveDialog by remember { mutableStateOf(false) }
    var customName by remember { mutableStateOf("") }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = CyberCardSurface,
            title = { Text("Save Custom EQ Preset", color = NeonCyan) },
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
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = CyberVoidBlack)
                ) {
                    Text("SAVE")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("CANCEL", color = CyberTextMuted) }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("equalizer_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("eq_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = NeonCyan)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text("PHONE-SIDE EQUALIZER", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
            }
        }

        // Clear phone-side EQ disclosure
        item {
            NoticeHudBanner(
                title = "Phone-Side DSP Notice",
                message = stringResource(R.string.eq_phone_side_notice),
                accent = CyberAmber
            )
        }

        // Master Enable Card
        item {
            CyberHudCard(
                glowAccent = if (eqState.isEnabled) NeonCyan else CyberOutline,
                animatedGlow = eqState.isEnabled
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = if (eqState.isEnabled) NeonCyan else CyberTextMuted,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (eqState.isEnabled) "DSP ACTIVE • ${eqState.selectedPreset}" else "DSP BYPASSED",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (eqState.isEnabled) NeonCyan else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (eqState.isSupported) "Android AudioEffect session 0 ready" else "System global EQ unavailable",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = eqState.isEnabled,
                        enabled = eqState.isSupported,
                        onCheckedChange = onToggleEnabled,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CyberVoidBlack,
                            checkedTrackColor = NeonCyan
                        ),
                        modifier = Modifier.testTag("eq_master_switch")
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                CyberSoundWaveCanvas(
                    isActive = eqState.isEnabled,
                    primaryColor = if (eqState.isEnabled) NeonCyan else CyberTextMuted,
                    secondaryColor = ElectricPurple,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                )
                eqState.statusMessage?.let { msg ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(msg, style = MaterialTheme.typography.labelSmall, color = CyberTextMuted)
                }
            }
        }

        // Preset Matrix
        item {
            CyberSectionHeader(
                title = "EQ Presets",
                subtitle = "Balanced, Bass, Treble, Vocal, Rock, Pop, Classical & Custom",
                accent = ElectricPurple,
                trailing = {
                    OutlinedButton(
                        onClick = { showSaveDialog = true },
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                        modifier = Modifier.testTag("save_eq_preset_btn")
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp), tint = NeonCyan)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("SAVE", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                    }
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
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
                                selectedContainerColor = ElectricPurple.copy(alpha = 0.3f),
                                selectedLabelColor = NeonCyan
                            ),
                            modifier = Modifier.testTag("eq_preset_${preset.name}")
                        )
                        if (!preset.isBuiltIn) {
                            IconButton(onClick = { onDeleteCustomPreset(preset.name) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete preset", tint = CyberCrimson, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // Hardware Frequency Bands
        if (eqState.bands.isNotEmpty()) {
            item {
                CyberHudCard(glowAccent = NeonCyan) {
                    Text("FREQUENCY SPECTRUM BANDS", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                    Spacer(modifier = Modifier.height(10.dp))
                    eqState.bands.forEach { band ->
                        val db = band.levelMb / 100f
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(band.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    text = "${if (db >= 0f) "+" else ""}${String.format("%.1f", db)} dB",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (db >= 0f) CyberEmerald else CyberMagenta
                                )
                            }
                            Slider(
                                value = band.levelMb.toFloat(),
                                onValueChange = { onBandChange(band.index, it.roundToInt().toShort()) },
                                valueRange = band.minLevelMb.toFloat()..band.maxLevelMb.toFloat(),
                                enabled = eqState.isEnabled,
                                colors = SliderDefaults.colors(
                                    thumbColor = NeonCyan,
                                    activeTrackColor = ElectricPurple,
                                    inactiveTrackColor = CyberOutline
                                ),
                                modifier = Modifier.testTag("eq_band_slider_${band.index}")
                            )
                        }
                    }
                }
            }
        }

        // Bass Boost & Virtualizer
        item {
            CyberHudCard(glowAccent = CyberMagenta) {
                Text("ENHANCEMENT MODULES", style = MaterialTheme.typography.labelLarge, color = CyberMagenta)
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Bass Boost", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (eqState.bassBoostSupported) "${(eqState.bassBoostStrength / 10)}%" else "N/A",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (eqState.bassBoostSupported) NeonCyan else CyberTextMuted
                    )
                }
                Slider(
                    value = eqState.bassBoostStrength.toFloat(),
                    onValueChange = { onBassBoostChange(it.roundToInt()) },
                    valueRange = 0f..1000f,
                    enabled = eqState.isEnabled && eqState.bassBoostSupported,
                    colors = SliderDefaults.colors(thumbColor = CyberMagenta, activeTrackColor = CyberMagenta, inactiveTrackColor = CyberOutline),
                    modifier = Modifier.testTag("bass_boost_slider")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Spatial Virtualizer (Phone-Side)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (eqState.virtualizerSupported) "${(eqState.virtualizerStrength / 10)}%" else "N/A",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (eqState.virtualizerSupported) ElectricPurple else CyberTextMuted
                    )
                }
                Slider(
                    value = eqState.virtualizerStrength.toFloat(),
                    onValueChange = { onVirtualizerChange(it.roundToInt()) },
                    valueRange = 0f..1000f,
                    enabled = eqState.isEnabled && eqState.virtualizerSupported,
                    colors = SliderDefaults.colors(thumbColor = ElectricPurple, activeTrackColor = ElectricPurple, inactiveTrackColor = CyberOutline),
                    modifier = Modifier.testTag("virtualizer_slider")
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
