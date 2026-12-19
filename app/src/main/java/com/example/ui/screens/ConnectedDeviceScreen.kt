package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.SettingsBluetooth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.bluetooth.BluetoothDeviceUiModel
import com.example.bluetooth.DeviceClassifier
import com.example.bluetooth.FeatureSupportState
import com.example.ui.components.CleanEmptyState
import com.example.ui.components.CleanNoticeCard
import com.example.ui.components.CleanSectionHeader
import com.example.ui.components.CleanStatusChip
import com.example.ui.components.CleanSurfaceCard
import com.example.ui.components.categoryIcon
import com.example.ui.components.connectionColor
import com.example.ui.components.connectionLabel
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealDim
import com.example.ui.theme.AccentTealText
import com.example.ui.theme.MatteDivider
import com.example.ui.theme.MatteSurface
import com.example.ui.theme.MatteSurfaceElevated
import com.example.ui.theme.StatusConnected
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConnectedDeviceScreen(
    device: BluetoothDeviceUiModel?,
    isInspectingGatt: Boolean,
    showUnsupportedFeatures: Boolean,
    onBack: () -> Unit,
    onConnectToggle: (BluetoothDeviceUiModel) -> Unit,
    onInspectGatt: (String) -> Unit,
    onOpenAudioControls: () -> Unit,
    onOpenSystemBtSettings: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("connected_device_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("connected_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextSecondary)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Device Details",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        if (device == null) {
            item {
                CleanEmptyState(
                    icon = Icons.Rounded.BluetoothConnected,
                    title = "No Device Selected",
                    description = "Select any paired or discovered device to inspect its details and capabilities.",
                    action = {
                        Button(
                            onClick = onOpenSystemBtSettings,
                            colors = ButtonDefaults.buttonColors(containerColor = AccentTeal, contentColor = AccentTealText),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.SettingsBluetooth, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Bluetooth Settings", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                )
            }
            return@LazyColumn
        }

        val statusTint = connectionColor(device.connectionStatus)

        item {
            CleanSurfaceCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (device.isConnected) AccentTealDim else MatteSurfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = categoryIcon(device.category),
                            contentDescription = device.category.label,
                            tint = if (device.isConnected) AccentTeal else TextSecondary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(device.displayName, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                        Text("${device.brand} · ${device.category.label}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CleanStatusChip(connectionLabel(device.connectionStatus), statusTint, showDot = device.isConnected)
                            CleanStatusChip(device.transportType.label, TextSecondary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Battery", device.battery.levelPct?.let { "$it%" } ?: "N/A", Modifier.weight(1f))
                    StatTile("Profile", device.primaryAudioProfile, Modifier.weight(1f))
                    StatTile("RSSI", device.rssi?.let { "${it} dBm" } ?: "N/A", Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Address: ${if (device.isAddressMasked) "Hidden by OS" else device.address} · ${DeviceClassifier.describeDeviceClass(device.deviceClass)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )

                Spacer(modifier = Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onConnectToggle(device) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (device.isConnected) StatusErrorContainer else AccentTeal,
                            contentColor = if (device.isConnected) StatusError else AccentTealText
                        )
                    ) {
                        Icon(
                            imageVector = if (device.isConnected) Icons.Rounded.LinkOff else Icons.Rounded.Link,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (device.isConnected) "Disconnect" else "Connect", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = { onInspectGatt(device.address) },
                        enabled = !isInspectingGatt,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("connected_inspect_gatt_btn"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MatteDivider)
                    ) {
                        if (isInspectingGatt) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = AccentTeal)
                        } else {
                            Icon(Icons.Rounded.Radar, contentDescription = null, modifier = Modifier.size(16.dp), tint = TextSecondary)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Inspect GATT", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onOpenAudioControls,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MatteDivider)
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp), tint = AccentTeal)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open Audio & Noise Control", style = MaterialTheme.typography.labelMedium, color = AccentTeal)
                }
            }
        }

        if (device.isAppleAirPods || device.capabilityProfile?.isAppleStandardOnly == true) {
            item {
                CleanNoticeCard(
                    title = stringResource(R.string.airpods_notice_title),
                    message = stringResource(R.string.airpods_notice_body)
                )
            }
        }

        device.capabilityProfile?.let { cap ->
            item {
                CleanSectionHeader(
                    title = "Hardware Features",
                    subtitle = cap.verifiedSummary
                )
            }

            val itemsToShow = if (showUnsupportedFeatures) {
                cap.items
            } else {
                cap.items.filter { it.state == FeatureSupportState.SUPPORTED_VERIFIED }
            }

            if (itemsToShow.isEmpty()) {
                item {
                    CleanNoticeCard(
                        title = "Software Audio Processing Available",
                        message = "No proprietary hardware controls were exposed. Noise Control, EQ, Boost, and Balance work via standard Android audio processing."
                    )
                }
            } else {
                items(itemsToShow, key = { it.feature.name }) { item ->
                    val supported = item.state == FeatureSupportState.SUPPORTED_VERIFIED
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MatteSurface,
                        border = BorderStroke(1.dp, MatteDivider)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (supported) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                                contentDescription = if (supported) "Supported" else "Not supported",
                                tint = if (supported) StatusConnected else TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.feature.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (supported) MaterialTheme.colorScheme.onSurface else TextSecondary
                                )
                                Text(
                                    text = if (supported) item.detail else "Not exposed by device",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                            CleanStatusChip(
                                label = if (supported) "Verified" else "N/A",
                                tint = if (supported) StatusConnected else TextMuted
                            )
                        }
                    }
                }
            }
        }

        device.gattReport?.let { gatt ->
            item {
                var expanded by remember(gatt.inspectedAt) { mutableStateOf(false) }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MatteSurfaceElevated,
                    border = BorderStroke(1.dp, MatteDivider)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expanded = !expanded }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "BLE GATT Diagnostics",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (gatt.services.isNotEmpty()) {
                                        "${gatt.services.size} service(s) found · Tap to expand"
                                    } else {
                                        "Tap to view status · Software Filter remains active"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Icon(
                                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (expanded) "Collapse" else "Expand",
                                tint = TextMuted
                            )
                        }
                        AnimatedVisibility(visible = expanded) {
                            Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp)) {
                                HorizontalDivider(color = MatteDivider)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = gatt.errorMessage ?: "Status: ${gatt.status} (${gatt.services.size} services)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MatteSurfaceElevated,
        border = BorderStroke(1.dp, MatteDivider)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}
