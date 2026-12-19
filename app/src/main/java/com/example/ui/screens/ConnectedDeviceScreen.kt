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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.bluetooth.BluetoothDeviceUiModel
import com.example.bluetooth.DeviceClassifier
import com.example.bluetooth.FeatureSupportState
import com.example.ui.components.CyberHudCard
import com.example.ui.components.CyberSectionHeader
import com.example.ui.components.CyberStatusChip
import com.example.ui.components.EmptyCyberState
import com.example.ui.components.NoticeHudBanner
import com.example.ui.components.categoryIcon
import com.example.ui.components.connectionAccent
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberCardSurface
import com.example.ui.theme.CyberCrimson
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberOutline
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberVoidBlack
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonCyan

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
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("connected_back_btn")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = NeonCyan
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "DEVICE COMMAND NODE",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        if (device == null) {
            item {
                EmptyCyberState(
                    icon = Icons.Rounded.BluetoothConnected,
                    title = "No Device Selected",
                    description = "Select any paired or discovered device from the Home Dashboard or Scanner to inspect verified capabilities and telemetry.",
                    accent = NeonCyan,
                    action = {
                        Button(
                            onClick = onOpenSystemBtSettings,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = CyberVoidBlack)
                        ) {
                            Icon(Icons.Rounded.SettingsBluetooth, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("BLUETOOTH SETTINGS", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                )
            }
            return@LazyColumn
        }

        val accent = connectionAccent(device.connectionStatus)

        // Hero Device Card
        item {
            CyberHudCard(glowAccent = accent, animatedGlow = device.isConnected) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = categoryIcon(device.category),
                            contentDescription = device.category.label,
                            tint = accent,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = device.displayName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${device.brand} • ${device.category.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CyberStatusChip(device.connectionStatus.label, accent, showPulseDot = device.isConnected)
                            CyberStatusChip(device.transportType.label, NeonCyan)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Verified Hardware Stats Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatBox("BATTERY", device.battery.levelPct?.let { "$it%" } ?: "N/A", CyberEmerald, Modifier.weight(1f))
                    StatBox("PROFILE", device.primaryAudioProfile, ElectricPurple, Modifier.weight(1f))
                    StatBox("RSSI", device.rssi?.let { "${it}dBm" } ?: "N/A", NeonCyan, Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Address: ${if (device.isAddressMasked) "Restricted by OS" else device.address} • ${DeviceClassifier.describeDeviceClass(device.deviceClass)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = CyberTextMuted
                )

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onConnectToggle(device) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (device.isConnected) CyberCrimson.copy(alpha = 0.2f) else NeonCyan,
                            contentColor = if (device.isConnected) CyberCrimson else CyberVoidBlack
                        )
                    ) {
                        Icon(
                            imageVector = if (device.isConnected) Icons.Rounded.LinkOff else Icons.Rounded.Link,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (device.isConnected) "DISCONNECT" else "CONNECT",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    OutlinedButton(
                        onClick = { onInspectGatt(device.address) },
                        enabled = !isInspectingGatt,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("connected_inspect_gatt_btn"),
                        border = BorderStroke(1.dp, ElectricPurple)
                    ) {
                        if (isInspectingGatt) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ElectricPurple)
                        } else {
                            Icon(Icons.Rounded.Radar, contentDescription = null, modifier = Modifier.size(16.dp), tint = ElectricPurple)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("VERIFY GATT", style = MaterialTheme.typography.labelSmall, color = ElectricPurple)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onOpenAudioControls,
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp), tint = NeonCyan)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("OPEN UNIVERSAL AUDIO CONTROLS", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                }
            }
        }

        // Apple AirPods Honest Disclosure
        if (device.isAppleAirPods || device.capabilityProfile?.isAppleStandardOnly == true) {
            item {
                NoticeHudBanner(
                    title = stringResource(R.string.airpods_notice_title),
                    message = stringResource(R.string.airpods_notice_body),
                    accent = CyberAmber
                )
            }
        }

        // Active Capability Plugin Info
        device.capabilityProfile?.let { cap ->
            item {
                CyberHudCard(glowAccent = ElectricPurple) {
                    Text(
                        text = "PROTOCOL MODULE: ${cap.moduleName.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricPurple
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = cap.verifiedSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!cap.firmwareVersion.isNullOrBlank() || !cap.modelNumber.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Model: ${cap.modelNumber ?: "N/A"} • Firmware: ${cap.firmwareVersion ?: "N/A"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan
                        )
                    }
                }
            }

            item {
                CyberSectionHeader(
                    title = "Advanced Device Features",
                    subtitle = "Verified hardware support only — zero fabricated controls or random GATT writes",
                    accent = NeonCyan
                )
            }

            val itemsToShow = if (showUnsupportedFeatures) {
                cap.items
            } else {
                cap.items.filter { it.state == FeatureSupportState.SUPPORTED_VERIFIED }
            }

            if (itemsToShow.isEmpty()) {
                item {
                    NoticeHudBanner(
                        title = "No Verified Proprietary Controls",
                        message = "All unverified vendor features are hidden per your Settings. Standard Bluetooth audio & phone-side EQ remain active.",
                        accent = CyberTextMuted
                    )
                }
            } else {
                items(itemsToShow, key = { it.feature.name }) { item ->
                    val supported = item.state == FeatureSupportState.SUPPORTED_VERIFIED
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = CyberCardSurface,
                        border = BorderStroke(
                            1.dp,
                            if (supported) CyberEmerald.copy(alpha = 0.55f) else CyberOutline
                        )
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
                                tint = if (supported) CyberEmerald else CyberTextMuted,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.feature.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (supported) MaterialTheme.colorScheme.onSurface else CyberTextMuted
                                )
                                Text(
                                    text = if (supported) item.detail else stringResource(R.string.feature_not_supported),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (supported) CyberEmerald else Color(0xFF7B8BA6)
                                )
                            }
                            CyberStatusChip(
                                label = if (supported) "VERIFIED" else "LOCKED",
                                accent = if (supported) CyberEmerald else CyberTextMuted
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun StatBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, style = MaterialTheme.typography.labelLarge, color = accent, maxLines = 1)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = CyberTextMuted)
        }
    }
}
