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
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Radar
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
import com.example.ui.components.CleanEmptyState
import com.example.ui.components.CleanSectionHeader
import com.example.ui.components.CleanStatusChip
import com.example.ui.components.CleanSurfaceCard
import com.example.ui.components.connectionLabel
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealText
import com.example.ui.theme.MatteDivider
import com.example.ui.theme.MatteSurface
import com.example.ui.theme.MatteSurfaceElevated
import com.example.ui.theme.StatusConnected
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val diagTimeFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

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
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("diag_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextSecondary)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Diagnostics",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        if (device == null) {
            item {
                CleanEmptyState(
                    icon = Icons.Rounded.Memory,
                    title = "No Device Selected",
                    description = "Select a paired or discovered Bluetooth audio device to inspect its profiles, GATT services, and export diagnostics."
                )
            }
            return@LazyColumn
        }

        item {
            CleanSurfaceCard {
                Text(
                    text = device.displayName,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))
                DiagRow("Brand", device.brand)
                DiagRow("Category", device.category.label)
                DiagRow("Address", if (device.isAddressMasked) "Hidden by Android" else device.address)
                DiagRow("Status", connectionLabel(device.connectionStatus))
                DiagRow("Transport", device.transportType.label)
                DiagRow("Class", DeviceClassifier.describeDeviceClass(device.deviceClass))
                DiagRow("RSSI", device.rssi?.let { "$it dBm" } ?: "—")
                DiagRow("Profiles", device.audioProfiles.ifEmpty { listOf("Standard BT") }.joinToString(", "))
                DiagRow("Battery", device.battery.levelPct?.let { "$it% (${device.battery.source})" } ?: "Not reported")
            }
        }

        item {
            CleanSurfaceCard {
                Button(
                    onClick = { onRunGattInspection(device.address) },
                    enabled = !isInspectingGatt,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("run_gatt_inspection_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentTeal, contentColor = AccentTealText),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isInspectingGatt) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = AccentTealText)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Inspecting GATT...", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(Icons.Rounded.Radar, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Run Read-Only GATT Inspection", style = MaterialTheme.typography.labelLarge)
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
                            .height(48.dp)
                            .testTag("export_diag_txt_btn"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MatteDivider)
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp), tint = TextSecondary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export TXT", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    }
                    OutlinedButton(
                        onClick = { onExportJson(device) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("export_diag_json_btn"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MatteDivider)
                    ) {
                        Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp), tint = TextSecondary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export JSON", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    }
                }
            }
        }

        // Polite collapsible BLE GATT status card (never a scary raw timeout banner)
        val gatt = device.gattReport
        if (gatt != null && gatt.errorMessage != null) {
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
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "BLE GATT Not Available",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Tap for details · Software Audio Processing remains active",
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
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = gatt.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Status: ${gatt.status} · Checked ${diagTimeFmt.format(Date(gatt.inspectedAt))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        if (gatt != null && gatt.services.isNotEmpty()) {
            item {
                CleanSectionHeader(
                    title = "GATT Services (${gatt.services.size})",
                    subtitle = "Read-only inspection · ${diagTimeFmt.format(Date(gatt.inspectedAt))}"
                )
            }
            items(gatt.services, key = { it.uuid }) { svc ->
                var expanded by remember(svc.uuid) { mutableStateOf(false) }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MatteSurface,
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
                                Text(svc.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text(svc.uuid, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                            CleanStatusChip("${svc.characteristics.size}", TextSecondary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (expanded) "Collapse" else "Expand",
                                tint = TextMuted
                            )
                        }
                        AnimatedVisibility(visible = expanded) {
                            Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp)) {
                                svc.characteristics.forEach { ch ->
                                    HorizontalDivider(color = MatteDivider, modifier = Modifier.padding(vertical = 8.dp))
                                    Text(ch.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Text(ch.uuid, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (ch.canRead) CleanStatusChip("READ", StatusConnected)
                                        if (ch.canWrite) CleanStatusChip("WRITE", TextSecondary)
                                        if (ch.canNotify) CleanStatusChip("NOTIFY", AccentTeal)
                                        if (ch.canIndicate) CleanStatusChip("INDICATE", AccentTeal)
                                    }
                                    ch.valueText?.let { value ->
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Value: $value",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AccentTeal
                                        )
                                    }
                                }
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
private fun DiagRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Spacer(modifier = Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}
