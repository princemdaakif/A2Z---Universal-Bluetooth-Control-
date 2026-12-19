package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.bluetooth.BluetoothDeviceUiModel
import com.example.bluetooth.DeviceCategory
import com.example.bluetooth.ScanMode
import com.example.ui.components.BluetoothRadarCanvas
import com.example.ui.components.CyberHudCard
import com.example.ui.components.CyberSectionHeader
import com.example.ui.components.EmptyCyberState
import com.example.ui.components.PermissionAndBluetoothBanners
import com.example.ui.components.UniversalDeviceCard
import com.example.ui.theme.CyberCardSurface
import com.example.ui.theme.CyberCrimson
import com.example.ui.theme.CyberMagenta
import com.example.ui.theme.CyberOutline
import com.example.ui.theme.CyberVoidBlack
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonCyan

@Composable
fun DeviceScannerScreen(
    devices: List<BluetoothDeviceUiModel>,
    scanMode: ScanMode,
    isScanning: Boolean,
    selectedCategory: DeviceCategory?,
    hasPermissions: Boolean,
    isBluetoothAvailable: Boolean,
    isBluetoothEnabled: Boolean,
    statusMessage: String?,
    onSetScanMode: (ScanMode) -> Unit,
    onToggleScan: () -> Unit,
    onSelectCategory: (DeviceCategory?) -> Unit,
    onRequestPermissions: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onOpenDevice: (String) -> Unit,
    onInspectGatt: (String) -> Unit,
    onConnectToggle: (BluetoothDeviceUiModel) -> Unit,
    onToggleFavorite: (BluetoothDeviceUiModel) -> Unit
) {
    val filteredDevices = if (selectedCategory == null) devices else devices.filter { it.category == selectedCategory }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("scanner_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CyberSectionHeader(
                title = "Universal Device Scanner",
                subtitle = "Classic BR/EDR + BLE multi-signal classifier",
                accent = NeonCyan
            )
        }

        item {
            PermissionAndBluetoothBanners(
                hasPermissions = hasPermissions,
                isBluetoothAvailable = isBluetoothAvailable,
                isBluetoothEnabled = isBluetoothEnabled,
                onRequestPermissions = onRequestPermissions,
                onEnableBluetooth = onEnableBluetooth
            )
        }

        // Animated Radar Panel
        item {
            CyberHudCard(
                glowAccent = if (isScanning) CyberMagenta else NeonCyan,
                animatedGlow = isScanning
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(216.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BluetoothRadarCanvas(
                        isScanning = isScanning,
                        devices = filteredDevices,
                        modifier = Modifier.size(204.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = statusMessage ?: if (isScanning) "Scanning nearby Bluetooth spectrum..." else "Radar standby",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isScanning) CyberMagenta else NeonCyan,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Spacer(modifier = Modifier.height(12.dp))

                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ScanMode.entries.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            selected = scanMode == mode,
                            onClick = { onSetScanMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = ScanMode.entries.size),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = ElectricPurple.copy(alpha = 0.25f),
                                activeContentColor = NeonCyan,
                                inactiveContainerColor = CyberCardSurface,
                                inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                activeBorderColor = NeonCyan.copy(alpha = 0.6f),
                                inactiveBorderColor = CyberOutline
                            ),
                            modifier = Modifier.testTag("scan_mode_${mode.name}")
                        ) {
                            Text(mode.label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onToggleScan,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("toggle_scan_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isScanning) CyberCrimson else NeonCyan,
                        contentColor = if (isScanning) MaterialTheme.colorScheme.onError else CyberVoidBlack
                    ),
                    border = BorderStroke(1.dp, if (isScanning) CyberCrimson else NeonCyan)
                ) {
                    Icon(
                        imageVector = if (isScanning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isScanning) "STOP RADAR SCAN" else "INITIATE RADAR SCAN",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        // Category Filters (all 10 supported categories)
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text("All (${devices.size})", style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                            selectedLabelColor = NeonCyan
                        ),
                        modifier = Modifier.testTag("filter_cat_ALL")
                    )
                }
                items(DeviceCategory.entries) { cat ->
                    val count = devices.count { it.category == cat }
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { onSelectCategory(if (selectedCategory == cat) null else cat) },
                        label = { Text("${cat.shortLabel} ($count)", style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricPurple.copy(alpha = 0.25f),
                            selectedLabelColor = NeonCyan
                        ),
                        modifier = Modifier.testTag("filter_cat_${cat.name}")
                    )
                }
            }
        }

        item {
            CyberSectionHeader(
                title = "Detected Hardware (${filteredDevices.size})",
                subtitle = "Recognized by Class of Device, UUIDs, BLE Company ID, OUI & name",
                accent = ElectricPurple
            )
        }

        if (filteredDevices.isEmpty()) {
            item {
                EmptyCyberState(
                    icon = Icons.Rounded.BluetoothSearching,
                    title = if (isScanning) "Sweeping Bluetooth Spectrum..." else "No Matching Devices",
                    description = "Keep your Bluetooth audio device in pairing/discoverable mode. ERD Control works universally across earbuds, AirPods, neckbands, headphones, speakers, and car audio.",
                    accent = ElectricPurple
                )
            }
        } else {
            items(filteredDevices, key = { it.address }) { device ->
                UniversalDeviceCard(
                    device = device,
                    onOpenDevice = { onOpenDevice(device.address) },
                    onInspectGatt = { onInspectGatt(device.address) },
                    onConnectToggle = { onConnectToggle(device) },
                    onToggleFavorite = { onToggleFavorite(device) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
