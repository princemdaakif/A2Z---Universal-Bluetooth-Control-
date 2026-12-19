package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SettingsBluetooth
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.bluetooth.BluetoothDeviceUiModel
import com.example.bluetooth.ScanMode
import com.example.ui.components.CleanEmptyState
import com.example.ui.components.CleanStatusChip
import com.example.ui.components.CleanSurfaceCard
import com.example.ui.components.PermissionAndBluetoothBanners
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
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceScannerScreen(
    devices: List<BluetoothDeviceUiModel>,
    activeDeviceAddress: String?,
    scanMode: ScanMode,
    isScanning: Boolean,
    hasPermissions: Boolean,
    isBluetoothAvailable: Boolean,
    isBluetoothEnabled: Boolean,
    onSetScanMode: (ScanMode) -> Unit,
    onToggleScan: () -> Unit,
    onRequestPermissions: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onSetActive: (String) -> Unit,
    onRenameAlias: (String, String, String) -> Unit,
    onInspectDiagnostics: (String) -> Unit,
    onOpenSystemBtSettings: () -> Unit,
    onConnectToggle: (BluetoothDeviceUiModel) -> Unit,
    onToggleFavorite: (BluetoothDeviceUiModel) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Connected", "Paired", "Discovered")

    var sheetDevice by remember { mutableStateOf<BluetoothDeviceUiModel?>(null) }
    var renameTarget by remember { mutableStateOf<BluetoothDeviceUiModel?>(null) }
    var forgetTarget by remember { mutableStateOf<BluetoothDeviceUiModel?>(null) }

    val filteredDevices = remember(devices, selectedTab) {
        when (selectedTab) {
            0 -> devices.filter { it.isConnected }
            1 -> devices.filter { it.isPaired && !it.isConnected }
            else -> devices.filter { !it.isPaired && !it.isConnected }
        }
    }

    // Rename alias dialog
    renameTarget?.let { target ->
        var aliasText by remember(target.address) { mutableStateOf(target.alias ?: target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = MatteSurface,
            title = { Text("Rename Alias", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                OutlinedTextField(
                    value = aliasText,
                    onValueChange = { aliasText = it },
                    label = { Text("Display name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameAlias(target.address, aliasText, target.notes)
                        renameTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentTeal, contentColor = AccentTealText)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    // Forget instructions dialog
    forgetTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { forgetTarget = null },
            containerColor = MatteSurface,
            title = { Text("Forget ${target.displayName}", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Text(
                    text = "Android does not allow third-party apps to unpair Bluetooth devices directly. Open System Bluetooth Settings, tap the gear icon next to ${target.displayName}, and choose Forget or Unpair.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        forgetTarget = null
                        onOpenSystemBtSettings()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentTeal, contentColor = AccentTealText)
                ) {
                    Text("Open Bluetooth Settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { forgetTarget = null }) {
                    Text("Close", color = TextSecondary)
                }
            }
        )
    }

    // Clean device actions bottom sheet
    sheetDevice?.let { current ->
        val fresh = devices.firstOrNull { it.address == current.address } ?: current
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { sheetDevice = null },
            sheetState = sheetState,
            containerColor = MatteSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MatteSurfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = categoryIcon(fresh.category),
                            contentDescription = fresh.category.label,
                            tint = if (fresh.isConnected) StatusConnected else AccentTeal,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = fresh.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${fresh.brand} · ${fresh.category.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MatteDivider)
                Spacer(modifier = Modifier.height(8.dp))

                SheetActionRow(
                    icon = if (fresh.isConnected) Icons.Rounded.LinkOff else Icons.Rounded.Link,
                    label = if (fresh.isConnected) "Disconnect" else "Connect",
                    tint = if (fresh.isConnected) StatusError else AccentTeal,
                    onClick = {
                        sheetDevice = null
                        onConnectToggle(fresh)
                    }
                )
                SheetActionRow(
                    icon = Icons.Rounded.CheckCircle,
                    label = if (activeDeviceAddress == fresh.address) "Active Device" else "Set as Active",
                    tint = if (activeDeviceAddress == fresh.address) StatusConnected else MaterialTheme.colorScheme.onSurface,
                    onClick = {
                        onSetActive(fresh.address)
                        sheetDevice = null
                    }
                )
                SheetActionRow(
                    icon = Icons.Rounded.Edit,
                    label = "Rename Alias",
                    onClick = {
                        sheetDevice = null
                        renameTarget = fresh
                    }
                )
                SheetActionRow(
                    icon = Icons.Rounded.Memory,
                    label = "Inspect / Diagnostics",
                    onClick = {
                        sheetDevice = null
                        onInspectDiagnostics(fresh.address)
                    }
                )
                SheetActionRow(
                    icon = Icons.Rounded.DeleteOutline,
                    label = "Forget Device Instructions",
                    tint = StatusError,
                    onClick = {
                        sheetDevice = null
                        forgetTarget = fresh
                    }
                )
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("scanner_screen_list"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Devices",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Button(
                    onClick = onToggleScan,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("toggle_scan_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isScanning) MatteSurfaceElevated else AccentTeal,
                        contentColor = if (isScanning) StatusError else AccentTealText
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = StatusError
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Stop", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Scan", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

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

        // Clean segmented tabs: Connected | Paired | Discovered
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { idx, label ->
                    val count = when (idx) {
                        0 -> devices.count { it.isConnected }
                        1 -> devices.count { it.isPaired && !it.isConnected }
                        else -> devices.count { !it.isPaired && !it.isConnected }
                    }
                    SegmentedButton(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = AccentTealDim,
                            activeContentColor = AccentTeal,
                            inactiveContainerColor = MatteSurface,
                            inactiveContentColor = TextSecondary,
                            activeBorderColor = AccentTeal.copy(alpha = 0.5f),
                            inactiveBorderColor = MatteDivider
                        ),
                        modifier = Modifier.testTag("devices_tab_$label")
                    ) {
                        Text(
                            text = "$label ($count)",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Compact scan mode selector shown on Discovered tab
        if (selectedTab == 2) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Scan mode:",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    ScanMode.entries.forEach { mode ->
                        val active = scanMode == mode
                        Surface(
                            onClick = { onSetScanMode(mode) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) AccentTealDim else MatteSurface,
                            border = BorderStroke(1.dp, if (active) AccentTeal.copy(alpha = 0.5f) else MatteDivider)
                        ) {
                            Text(
                                text = when (mode) {
                                    ScanMode.DUAL -> "Both"
                                    ScanMode.CLASSIC -> "Classic"
                                    ScanMode.BLE -> "BLE"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) AccentTeal else TextSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        if (filteredDevices.isEmpty()) {
            item {
                val (emptyTitle, emptyDesc) = when (selectedTab) {
                    0 -> "No Connected Devices" to "Connect paired earbuds, headphones, or speakers from the Paired tab or Android Bluetooth settings."
                    1 -> "No Paired Devices" to "Pair an audio device in system Bluetooth settings to see it here."
                    else -> if (isScanning) {
                        "Scanning Nearby..." to "Keep your audio device in pairing mode."
                    } else {
                        "No Discovered Devices" to "Tap Scan to search for nearby Classic and BLE audio devices."
                    }
                }
                CleanEmptyState(
                    icon = Icons.Rounded.BluetoothSearching,
                    title = emptyTitle,
                    description = emptyDesc,
                    action = if (selectedTab != 2) {
                        {
                            Button(
                                onClick = onOpenSystemBtSettings,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MatteSurfaceElevated,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.SettingsBluetooth, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Bluetooth Settings", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    } else null
                )
            }
        } else {
            items(filteredDevices, key = { it.address }) { device ->
                CompactDeviceRow(
                    device = device,
                    isActive = activeDeviceAddress == device.address,
                    onClick = { sheetDevice = device },
                    onToggleFavorite = { onToggleFavorite(device) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun CompactDeviceRow(
    device: BluetoothDeviceUiModel,
    isActive: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val statusTint = connectionColor(device.connectionStatus)
    CleanSurfaceCard(
        modifier = Modifier.testTag("device_card_${device.address}"),
        borderColor = if (isActive) AccentTeal.copy(alpha = 0.55f) else MatteDivider,
        contentPadding = 14.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (device.isConnected) AccentTealDim else MatteSurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(device.category),
                    contentDescription = device.category.label,
                    tint = if (device.isConnected) StatusConnected else TextSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                val batteryText = device.battery.levelPct?.let { " · $it%" }.orEmpty()
                Text(
                    text = "${device.brand} · ${device.category.shortLabel}$batteryText",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            CleanStatusChip(
                label = connectionLabel(device.connectionStatus),
                tint = statusTint,
                showDot = device.isConnected
            )
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("favorite_btn_${device.address}")
            ) {
                Icon(
                    imageVector = if (device.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = if (device.isFavorite) "Unpin device" else "Favorite device",
                    tint = if (device.isFavorite) StatusWarning else TextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = tint
        )
    }
}
