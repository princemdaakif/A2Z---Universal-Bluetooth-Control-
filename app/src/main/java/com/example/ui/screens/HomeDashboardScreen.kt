package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.bluetooth.BluetoothDeviceUiModel
import com.example.bluetooth.EqState
import com.example.bluetooth.MediaControlState
import com.example.bluetooth.NoiseControlMode
import com.example.ui.components.CleanSectionHeader
import com.example.ui.components.CleanStatusChip
import com.example.ui.components.CleanSurfaceCard
import com.example.ui.components.PermissionAndBluetoothBanners
import com.example.ui.components.categoryIcon
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealDim
import com.example.ui.theme.AccentTealText
import com.example.ui.theme.MatteDivider
import com.example.ui.theme.MatteSurfaceElevated
import com.example.ui.theme.StatusConnected
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@Composable
fun HomeDashboardScreen(
    devices: List<BluetoothDeviceUiModel>,
    activeDevice: BluetoothDeviceUiModel?,
    mediaState: MediaControlState,
    eqState: EqState,
    hasPermissions: Boolean,
    isBluetoothAvailable: Boolean,
    isBluetoothEnabled: Boolean,
    onRequestPermissions: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onRefresh: () -> Unit,
    onOpenDevices: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenDiagnostics: (String) -> Unit,
    onOpenBattery: () -> Unit,
    onConnectToggle: (BluetoothDeviceUiModel) -> Unit
) {
    val dotColor = when {
        activeDevice?.isConnected == true -> StatusConnected
        isBluetoothEnabled -> AccentTeal
        else -> TextMuted
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_dashboard_list"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Clean minimal top bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "A2Z Audio",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                        }
                        Text(
                            text = "by Aakif",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("home_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh Bluetooth state",
                        tint = TextSecondary
                    )
                }
            }
        }

        // Permission or Bluetooth disabled state (never raw GATT timeout errors)
        if (!hasPermissions || !isBluetoothAvailable || !isBluetoothEnabled) {
            item {
                PermissionAndBluetoothBanners(
                    hasPermissions = hasPermissions,
                    isBluetoothAvailable = isBluetoothAvailable,
                    isBluetoothEnabled = isBluetoothEnabled,
                    onRequestPermissions = onRequestPermissions,
                    onEnableBluetooth = onEnableBluetooth
                )
            }
        }

        // Compact Active Device Card
        item {
            if (activeDevice != null) {
                ActiveDeviceCard(
                    device = activeDevice,
                    routeLabel = if (mediaState.isBluetoothOutputActive) mediaState.activeOutputType else activeDevice.primaryAudioProfile,
                    onOpenBattery = onOpenBattery,
                    onConnectToggle = { onConnectToggle(activeDevice) }
                )
            } else {
                CleanSurfaceCard(
                    modifier = Modifier.testTag("no_active_device_card"),
                    contentPadding = 20.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MatteSurfaceElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bluetooth,
                                contentDescription = "No active device",
                                tint = TextSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "No Active Device",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Connect any Bluetooth earbuds, headphones, or speaker.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onOpenDevices,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("home_browse_devices_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentTeal,
                            contentColor = AccentTealText
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Browse Devices", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Quick Control Grid (4 clean cards)
        item {
            CleanSectionHeader(
                title = "Quick Controls",
                subtitle = if (eqState.noiseMode != NoiseControlMode.OFF) {
                    "${eqState.noiseEngine.label} active"
                } else {
                    "Works with all Bluetooth audio devices"
                }
            )
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickControlTile(
                        title = "Noise Control",
                        value = eqState.noiseMode.shortLabel,
                        icon = Icons.Rounded.Hearing,
                        active = eqState.noiseMode != NoiseControlMode.OFF,
                        onClick = onOpenAudio,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qa_noise")
                    )
                    QuickControlTile(
                        title = "Equalizer",
                        value = if (eqState.isEnabled) eqState.selectedPreset else "Off",
                        icon = Icons.Rounded.GraphicEq,
                        active = eqState.isEnabled,
                        onClick = onOpenAudio,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qa_eq")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val boostOrLatencyLabel = when {
                        eqState.lowLatencyEnabled && eqState.volumeBoostEnabled -> "Low + Boost"
                        eqState.lowLatencyEnabled -> "Low Latency"
                        eqState.volumeBoostEnabled -> "+${String.format("%.1f", eqState.volumeBoostGainMb / 100f)} dB"
                        else -> "Standard"
                    }
                    QuickControlTile(
                        title = "Latency / Boost",
                        value = boostOrLatencyLabel,
                        icon = Icons.Rounded.Speed,
                        active = eqState.lowLatencyEnabled || eqState.volumeBoostEnabled,
                        onClick = onOpenAudio,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qa_boost")
                    )
                    QuickControlTile(
                        title = "Diagnostics",
                        value = if (activeDevice?.gattReport?.services?.isNotEmpty() == true) {
                            "${activeDevice.gattReport.services.size} GATT"
                        } else {
                            "Inspect"
                        },
                        icon = Icons.Rounded.Memory,
                        active = false,
                        onClick = {
                            onOpenDiagnostics(activeDevice?.address ?: devices.firstOrNull()?.address.orEmpty())
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qa_diag")
                    )
                }
            }
        }

        // Clean summary link to Devices list
        item {
            val connectedCount = devices.count { it.isConnected }
            val pairedCount = devices.count { it.isPaired }
            CleanSurfaceCard(
                onClick = onOpenDevices,
                modifier = Modifier.testTag("home_devices_summary_card"),
                contentPadding = 16.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "All Devices",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$connectedCount connected · $pairedCount paired · ${devices.size} total",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Open Devices",
                        tint = TextMuted
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun ActiveDeviceCard(
    device: BluetoothDeviceUiModel,
    routeLabel: String,
    onOpenBattery: () -> Unit,
    onConnectToggle: () -> Unit
) {
    val batteryPct = device.battery.levelPct
    val isConnected = device.isConnected

    CleanSurfaceCard(
        modifier = Modifier.testTag("active_device_spotlight"),
        contentPadding = 18.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isConnected) AccentTealDim else MatteSurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(device.category),
                    contentDescription = device.category.label,
                    tint = if (isConnected) AccentTeal else TextSecondary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.displayName,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CleanStatusChip(
                        label = if (isConnected) "Connected" else "Paired",
                        tint = if (isConnected) StatusConnected else TextSecondary,
                        showDot = isConnected
                    )
                    Text(
                        text = routeLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Slim battery progress bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Battery",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Text(
                text = batteryPct?.let { "$it%" } ?: "Not reported",
                style = MaterialTheme.typography.labelMedium,
                color = if (batteryPct != null) MaterialTheme.colorScheme.onSurface else TextMuted
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { ((batteryPct ?: 0) / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            color = if (batteryPct != null) AccentTeal else MatteDivider,
            trackColor = MatteSurfaceElevated,
            strokeCap = StrokeCap.Round
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onConnectToggle,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("active_connect_toggle_btn"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isConnected) StatusErrorContainer else AccentTeal,
                    contentColor = if (isConnected) StatusError else AccentTealText
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = if (isConnected) Icons.Rounded.LinkOff else Icons.Rounded.Link,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isConnected) "Disconnect" else "Connect",
                    style = MaterialTheme.typography.labelLarge
                )
            }
            OutlinedButton(
                onClick = onOpenBattery,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("active_battery_btn"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Battery", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            }
        }
    }
}

@Composable
private fun QuickControlTile(
    title: String,
    value: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    CleanSurfaceCard(
        modifier = modifier,
        containerColor = if (active) AccentTealDim else MaterialTheme.colorScheme.surface,
        borderColor = if (active) AccentTeal.copy(alpha = 0.45f) else MatteDivider,
        contentPadding = 16.dp,
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (active) AccentTeal.copy(alpha = 0.16f) else MatteSurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (active) AccentTeal else TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = if (active) AccentTeal else TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
