package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.bluetooth.BluetoothDeviceUiModel
import com.example.bluetooth.DeviceClassifier
import com.example.ui.components.CyberHudCard
import com.example.ui.components.CyberSectionHeader
import com.example.ui.components.CyberStatusChip
import com.example.ui.components.EmptyCyberState
import com.example.ui.components.NoticeHudBanner
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberCardSurface
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberMagenta
import com.example.ui.theme.CyberOutline
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberVoidBlack
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonCyan
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val diagTimeFmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiagnosticsScreen(
    device: BluetoothDeviceUiModel?,
    isInspectingGatt: Boolean,
    onBack: () -> Unit,
    onRunGattInspection: (String) -> Unit,
    onExportTxt: (BluetoothDeviceUiModel) -> Unit,
    onExportJson: (BluetoothDeviceUiModel) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("diagnostics_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("diag_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = NeonCyan)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text("BLUETOOTH INSPECTOR", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
            }
        }

        if (device == null) {
            item {
                EmptyCyberState(
                    icon = Icons.Rounded.Radar,
                    title = "No Device To Inspect",
                    description = "Choose a paired or discovered Bluetooth audio device first to inspect its profiles, GATT services, permissions, and export a diagnostic report.",
                    accent = ElectricPurple
                )
            }
            return@LazyColumn
        }

        // Core Device Spec Card
        item {
            CyberHudCard(glowAccent = NeonCyan) {
                Text("DEVICE TELEMETRY RECORD", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                Spacer(modifier = Modifier.height(10.dp))
                DiagRow("Device Name", device.displayName)
                DiagRow("Brand", device.brand)
                DiagRow("Category", device.category.label)
                DiagRow("BT Address", if (device.isAddressMasked) "Restricted by OS" else device.address)
                DiagRow("Connection", device.connectionStatus.label)
                DiagRow("Paired State", if (device.isPaired) "Bonded / Paired" else "Unpaired")
                DiagRow("Transport", device.transportType.label)
                DiagRow("Major Class", DeviceClassifier.describeMajorDeviceClass(device.majorDeviceClass))
                DiagRow("Device Class", DeviceClassifier.describeDeviceClass(device.deviceClass))
                DiagRow("RSSI Signal", device.rssi?.let { "$it dBm" } ?: "N/A")
                DiagRow("Profiles", device.audioProfiles.ifEmpty { listOf("None exposed") }.joinToString(", "))
                DiagRow("Battery", device.battery.levelPct?.let { "$it% (${device.battery.source})" } ?: "N/A")
                if (device.manufacturerCompanyIds.isNotEmpty()) {
                    DiagRow("BLE Mfg IDs", device.manufacturerCompanyIds.joinToString { "0x%04X".format(it) })
                }
            }
        }

        // Actions: Inspect & Export
        item {
            CyberHudCard(glowAccent = ElectricPurple) {
                Button(
                    onClick = { onRunGattInspection(device.address) },
                    enabled = !isInspectingGatt,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("run_gatt_inspection_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = CyberVoidBlack)
                ) {
                    if (isInspectingGatt) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = CyberVoidBlack)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("INSPECTING GATT SERVICES...", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(Icons.Rounded.Radar, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("RUN READ-ONLY GATT INSPECTION", style = MaterialTheme.typography.labelLarge)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onExportTxt(device) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_diag_txt_btn"),
                        border = BorderStroke(1.dp, CyberEmerald.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp), tint = CyberEmerald)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("EXPORT TXT", style = MaterialTheme.typography.labelSmall, color = CyberEmerald)
                    }
                    OutlinedButton(
                        onClick = { onExportJson(device) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_diag_json_btn"),
                        border = BorderStroke(1.dp, ElectricPurple.copy(alpha = 0.7f))
                    ) {
                        Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp), tint = ElectricPurple)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("EXPORT JSON", style = MaterialTheme.typography.labelSmall, color = ElectricPurple)
                    }
                }
            }
        }

        // Safety Notice
        item {
            NoticeHudBanner(
                title = "Read-Only Safety Protocol",
                message = "GATT inspection only reads standard Bluetooth SIG characteristics (Battery 0x2A19 and Device Info 0x180A). ERD Control never transmits arbitrary writes or unknown vendor commands.",
                accent = CyberEmerald
            )
        }

        // GATT Results
        val gatt = device.gattReport
        if (gatt == null) {
            item {
                EmptyCyberState(
                    icon = Icons.Rounded.Share,
                    title = "No GATT Snapshot Yet",
                    description = "Tap 'Run Read-Only GATT Inspection' above to enumerate exposed services, characteristics, permissions, notify support, and Battery Service (0x180F).",
                    accent = NeonCyan
                )
            }
        } else {
            item {
                CyberSectionHeader(
                    title = "GATT Services (${gatt.services.size})",
                    subtitle = "${gatt.status} • ${diagTimeFmt.format(Date(gatt.inspectedAt))}",
                    accent = if (gatt.status == "SUCCESS") CyberEmerald else CyberAmber
                )
            }
            gatt.errorMessage?.let { err ->
                item {
                    NoticeHudBanner(title = "Inspection Note", message = err, accent = CyberAmber)
                }
            }
            items(gatt.services, key = { it.uuid }) { svc ->
                var expanded by remember(svc.uuid) { mutableStateOf(true) }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = CyberCardSurface,
                    border = BorderStroke(1.dp, CyberOutline)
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
                                Text(svc.name, style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                                Text(svc.uuid, style = MaterialTheme.typography.labelSmall, color = CyberTextMuted)
                            }
                            CyberStatusChip("${svc.characteristics.size} CHARS", ElectricPurple)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (expanded) "Collapse" else "Expand",
                                tint = NeonCyan
                            )
                        }
                        AnimatedVisibility(visible = expanded) {
                            Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp)) {
                                svc.characteristics.forEach { ch ->
                                    HorizontalDivider(color = CyberOutline.copy(alpha = 0.6f), modifier = Modifier.padding(vertical = 8.dp))
                                    Text(ch.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Text(ch.uuid, style = MaterialTheme.typography.labelSmall, color = CyberTextMuted)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (ch.canRead) CyberStatusChip("READ", CyberEmerald)
                                        if (ch.canWrite) CyberStatusChip("WRITE", CyberAmber)
                                        if (ch.canNotify) CyberStatusChip("NOTIFY", NeonCyan)
                                        if (ch.canIndicate) CyberStatusChip("INDICATE", CyberMagenta)
                                    }
                                    ch.valueText?.let { value ->
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Read Value: $value",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = CyberEmerald
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun DiagRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = CyberTextMuted)
        Spacer(modifier = Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}
