package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.bluetooth.BluetoothDeviceUiModel
import com.example.bluetooth.MediaControlState
import com.example.ui.components.CyberHudCard
import com.example.ui.components.CyberSectionHeader
import com.example.ui.components.CyberSoundWaveCanvas
import com.example.ui.components.CyberStatusChip
import com.example.ui.components.NoticeHudBanner
import com.example.ui.theme.CyberCardSurface
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberMagenta
import com.example.ui.theme.CyberOutline
import com.example.ui.theme.CyberVoidBlack
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonCyan
import kotlin.math.roundToInt

@Composable
fun AudioControlsScreen(
    mediaState: MediaControlState,
    connectedDevice: BluetoothDeviceUiModel?,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onVolumeUp: () -> Unit,
    onVolumeDown: () -> Unit,
    onSetVolume: (Int) -> Unit,
    onToggleMute: () -> Unit,
    onOpenOutputSwitcher: () -> Unit,
    onOpenEqualizer: () -> Unit
) {
    val volumePercent = if (mediaState.maxVolume > 0) {
        ((mediaState.volume.toFloat() / mediaState.maxVolume.toFloat()) * 100f).roundToInt()
    } else 0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("audio_controls_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CyberSectionHeader(
                title = "Universal Audio Controls",
                subtitle = "Standard Android MediaSession & AudioManager bridge",
                accent = NeonCyan
            )
        }

        item {
            NoticeHudBanner(
                title = "Platform Standard Control Layer",
                message = stringResource(R.string.controls_standard_notice),
                accent = ElectricPurple
            )
        }

        // Now Playing & Wave Deck
        item {
            CyberHudCard(
                glowAccent = if (mediaState.isMusicActive) CyberEmerald else NeonCyan,
                animatedGlow = mediaState.isMusicActive
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CyberStatusChip(
                        label = if (mediaState.isMusicActive) "AUDIO STREAM ACTIVE" else "STANDBY",
                        accent = if (mediaState.isMusicActive) CyberEmerald else NeonCyan,
                        showPulseDot = mediaState.isMusicActive
                    )
                    CyberStatusChip(
                        label = if (mediaState.isBluetoothOutputActive) "BT ROUTE" else "LOCAL ROUTE",
                        accent = if (mediaState.isBluetoothOutputActive) NeonCyan else CyberMagenta
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                CyberSoundWaveCanvas(
                    isActive = mediaState.isMusicActive,
                    primaryColor = if (mediaState.isMusicActive) NeonCyan else ElectricPurple,
                    secondaryColor = CyberMagenta,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(82.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = mediaState.trackTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = connectedDevice?.let { "Linked: ${it.displayName} • ${mediaState.activeOutputType}" }
                        ?: "Output: ${mediaState.activeOutputName} (${mediaState.activeOutputType})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Transport Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledIconButton(
                        onClick = onPrevious,
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("media_prev_button"),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = ElectricPurple.copy(alpha = 0.2f),
                            contentColor = NeonCyan
                        )
                    ) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous track", modifier = Modifier.size(30.dp))
                    }

                    FilledIconButton(
                        onClick = onPlayPause,
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("media_play_pause_button"),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = NeonCyan,
                            contentColor = CyberVoidBlack
                        )
                    ) {
                        Icon(
                            imageVector = if (mediaState.isMusicActive) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play or pause",
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    FilledIconButton(
                        onClick = onNext,
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("media_next_button"),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = ElectricPurple.copy(alpha = 0.2f),
                            contentColor = NeonCyan
                        )
                    ) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next track", modifier = Modifier.size(30.dp))
                    }
                }

                mediaState.lastActionStatus?.let { status ->
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = status,
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan.copy(alpha = 0.85f),
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        }

        // Volume Deck
        item {
            CyberHudCard(glowAccent = ElectricPurple) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("MASTER MEDIA VOLUME", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                    Text("$volumePercent%", style = MaterialTheme.typography.headlineMedium, color = if (mediaState.isMuted) CyberMagenta else NeonCyan)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Slider(
                    value = mediaState.volume.toFloat(),
                    onValueChange = { onSetVolume(it.roundToInt()) },
                    valueRange = 0f..mediaState.maxVolume.toFloat().coerceAtLeast(1f),
                    steps = (mediaState.maxVolume - 1).coerceAtLeast(0),
                    colors = SliderDefaults.colors(
                        thumbColor = NeonCyan,
                        activeTrackColor = NeonCyan,
                        inactiveTrackColor = CyberOutline
                    ),
                    modifier = Modifier.testTag("media_volume_slider")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onVolumeDown,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("volume_down_button"),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeDown, contentDescription = "Volume down", tint = NeonCyan)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("DOWN", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                    }
                    Button(
                        onClick = onToggleMute,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("volume_mute_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (mediaState.isMuted) CyberMagenta else ElectricPurple.copy(alpha = 0.25f),
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Icon(
                            imageVector = if (mediaState.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeMute,
                            contentDescription = "Mute toggle"
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (mediaState.isMuted) "UNMUTE" else "MUTE", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = onVolumeUp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("volume_up_button"),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Volume up", tint = NeonCyan)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("UP", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                    }
                }
            }
        }

        // Audio Output Routes
        item {
            CyberSectionHeader(
                title = "Detected Audio Outputs",
                subtitle = "Live Android AudioManager output routing",
                accent = CyberEmerald,
                trailing = {
                    OutlinedButton(
                        onClick = onOpenOutputSwitcher,
                        border = BorderStroke(1.dp, CyberEmerald.copy(alpha = 0.6f)),
                        modifier = Modifier.testTag("open_output_switcher_btn")
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp), tint = CyberEmerald)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("SWITCH", style = MaterialTheme.typography.labelSmall, color = CyberEmerald)
                    }
                }
            )
        }

        items(mediaState.availableOutputs, key = { it.id }) { route ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = CyberCardSurface,
                border = BorderStroke(1.dp, if (route.isActive) CyberEmerald.copy(alpha = 0.7f) else CyberOutline)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background((if (route.isBluetooth) NeonCyan else ElectricPurple).copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (route.isBluetooth) Icons.Rounded.BluetoothAudio else Icons.Rounded.Speaker,
                            contentDescription = route.typeLabel,
                            tint = if (route.isBluetooth) NeonCyan else ElectricPurple
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(route.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(route.typeLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (route.isActive) {
                        CyberStatusChip("ACTIVE", CyberEmerald, showPulseDot = true)
                    }
                }
            }
        }

        item {
            Button(
                onClick = onOpenEqualizer,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("audio_open_eq_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple, contentColor = MaterialTheme.colorScheme.onSecondary)
            ) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("OPEN PHONE-SIDE EQUALIZER", style = MaterialTheme.typography.labelLarge)
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
