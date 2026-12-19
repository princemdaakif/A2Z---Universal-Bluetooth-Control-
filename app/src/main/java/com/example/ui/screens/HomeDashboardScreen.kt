package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.bluetooth.BluetoothDeviceUiModel
import com.example.bluetooth.MediaControlState
import com.example.ui.components.CyberHudCard
import com.example.ui.components.CyberSectionHeader
import com.example.ui.components.CyberSoundWaveCanvas
import com.example.ui.components.CyberStatusChip
import com.example.ui.components.EmptyCyberState
import com.example.ui.components.PermissionAndBluetoothBanners
import com.example.ui.components.UniversalDeviceCard
import com.example.ui.components.categoryIcon
import com.example.ui.theme.CyberCardSurface
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberMagenta
import com.example.ui.theme.CyberOutline
import com.example.ui.theme.CyberVoidBlack
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonCyan

private data class QuickAction(
    val title: String,
    val icon: ImageVector,
    val accent: Color,
    val tag: String,
    val onClick: () -> Unit
)

@Composable
fun HomeDashboardScreen(
    devices: List<BluetoothDeviceUiModel>,
    connectedDevice: BluetoothDeviceUiModel?,
    mediaState: MediaControlState,
    hasPermissions: Boolean,
    isBluetoothAvailable: Boolean,
    isBluetoothEnabled: Boolean,
    isScanning: Boolean,
    compactHud: Boolean,
    statusMessage: String?,
    onRequestPermissions: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onRefresh: () -> Unit,
    onOpenScanner: () -> Unit,
    onOpenConnected: (String) -> Unit,
    onOpenDiagnostics: (String) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenBattery: () -> Unit,
    onConnectToggle: (BluetoothDeviceUiModel) -> Unit,
    onToggleFavorite: (BluetoothDeviceUiModel) -> Unit
) {
    val quickActions = listOf(
        QuickAction("Scanner", Icons.Rounded.BluetoothSearching, NeonCyan, "qa_scanner", onOpenScanner),
        QuickAction("Equalizer", Icons.Rounded.GraphicEq, ElectricPurple, "qa_eq", onOpenEqualizer),
        QuickAction("Inspect", Icons.Rounded.Radar, CyberMagenta, "qa_diag") {
            onOpenDiagnostics(connectedDevice?.address ?: devices.firstOrNull()?.address.orEmpty())
        },
        QuickAction("Battery", Icons.Rounded.BatteryStd, CyberEmerald, "qa_battery", onOpenBattery),
        QuickAction("Library", Icons.Rounded.LibraryBooks, NeonCyan, "qa_library", onOpenLibrary),
        QuickAction("Settings", Icons.Rounded.Settings, ElectricPurple, "qa_settings", onOpenSettings),
        QuickAction("About", Icons.Rounded.Info, CyberMagenta, "qa_about", onOpenAbout)
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_dashboard_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Cyberpunk Hero Banner
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(174.dp)
                    .clip(RoundedCornerShape(22.dp)),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(
                    1.dp,
                    Brush.linearGradient(listOf(NeonCyan.copy(alpha = 0.7f), ElectricPurple.copy(alpha = 0.7f)))
                ),
                color = CyberCardSurface
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_cyber_hero_banner),
                        contentDescription = "ERD Control cyberpunk audio waveform",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        CyberVoidBlack.copy(alpha = 0.92f),
                                        CyberVoidBlack.copy(alpha = 0.52f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CyberStatusChip(
                                label = when {
                                    isScanning -> "SCANNING"
                                    connectedDevice != null -> "LINK ACTIVE"
                                    isBluetoothEnabled -> "BT ONLINE"
                                    else -> "BT OFFLINE"
                                },
                                accent = when {
                                    isScanning -> CyberMagenta
                                    connectedDevice != null -> CyberEmerald
                                    isBluetoothEnabled -> NeonCyan
                                    else -> Color(0xFFFF3366)
                                },
                                showPulseDot = true
                            )
                            IconButton(
                                onClick = onRefresh,
                                modifier = Modifier.testTag("home_refresh_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Refresh Bluetooth state",
                                    tint = NeonCyan
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "ERD CONTROL",
                                style = MaterialTheme.typography.displayLarge,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Universal Bluetooth Audio HUD • ${devices.size} device(s) indexed",
                                style = MaterialTheme.typography.bodySmall,
                                color = NeonCyan.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }
        }

        // Permission / BT Disabled Banners
        item {
            PermissionAndBluetoothBanners(
                hasPermissions = hasPermissions,
                isBluetoothAvailable = isBluetoothAvailable,
                isBluetoothEnabled = isBluetoothEnabled,
                onRequestPermissions = onRequestPermissions,
                onEnableBluetooth = onEnableBluetooth
            )
        }

        // Active Connected Device Spotlight
        if (connectedDevice != null) {
            item {
                CyberHudCard(
                    glowAccent = CyberEmerald,
                    animatedGlow = true,
                    onClick = { onOpenConnected(connectedDevice.address) },
                    modifier = Modifier.testTag("active_device_spotlight")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(CyberEmerald.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = categoryIcon(connectedDevice.category),
                                contentDescription = connectedDevice.category.label,
                                tint = CyberEmerald,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ACTIVE LINK",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyberEmerald
                            )
                            Text(
                                text = connectedDevice.displayName,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${connectedDevice.brand} • ${connectedDevice.primaryAudioProfile} • BAT: ${connectedDevice.battery.levelPct?.let { "$it%" } ?: "N/A"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    CyberSoundWaveCanvas(
                        isActive = mediaState.isMusicActive,
                        primaryColor = CyberEmerald,
                        secondaryColor = NeonCyan,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Route: ${mediaState.activeOutputName} (${mediaState.activeOutputType})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Quick Module Bar
        item {
            CyberSectionHeader(
                title = "Command Modules",
                subtitle = statusMessage ?: "Offline-first • Zero tracking",
                accent = ElectricPurple
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(end = 8.dp)
            ) {
                items(quickActions) { qa ->
                    Surface(
                        modifier = Modifier
                            .width(92.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = qa.onClick)
                            .testTag(qa.tag),
                        shape = RoundedCornerShape(16.dp),
                        color = CyberCardSurface,
                        border = BorderStroke(1.dp, qa.accent.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(qa.accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = qa.icon,
                                    contentDescription = qa.title,
                                    tint = qa.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = qa.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Telemetry Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "CONNECTED",
                    value = devices.count { it.isConnected }.toString(),
                    accent = CyberEmerald,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "PAIRED",
                    value = devices.count { it.isPaired }.toString(),
                    accent = NeonCyan,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "DISCOVERED",
                    value = devices.count { !it.isPaired }.toString(),
                    accent = CyberMagenta,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Universal Device Dashboard List
        item {
            CyberSectionHeader(
                title = "Universal Device Dashboard",
                subtitle = "All brands • TWS, Earbuds, Neckbands, AirPods, Headphones, Speakers & Car Audio",
                accent = NeonCyan
            )
        }

        if (devices.isEmpty()) {
            item {
                EmptyCyberState(
                    icon = Icons.Rounded.BluetoothSearching,
                    title = "No Bluetooth Audio Devices Yet",
                    description = "Pair your earbuds, headphones, speaker, or car audio in Android Bluetooth settings, or launch the Dual Radar Scanner to discover nearby hardware.",
                    accent = NeonCyan,
                    action = {
                        Button(
                            onClick = onOpenScanner,
                            modifier = Modifier.testTag("empty_open_scanner_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = CyberVoidBlack)
                        ) {
                            Icon(Icons.Rounded.Radar, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("OPEN SCANNER", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                )
            }
        } else {
            items(devices, key = { it.address }) { device ->
                UniversalDeviceCard(
                    device = device,
                    compact = compactHud,
                    onOpenDevice = { onOpenConnected(device.address) },
                    onInspectGatt = { onOpenDiagnostics(device.address) },
                    onConnectToggle = { onConnectToggle(device) },
                    onToggleFavorite = { onToggleFavorite(device) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = CyberCardSurface,
        border = BorderStroke(1.dp, CyberOutline)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accent
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
