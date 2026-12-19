package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.BatteryUnknown
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.bluetooth.BluetoothDeviceUiModel
import com.example.data.AppSettings
import com.example.data.BatteryHistoryEntity
import com.example.ui.components.BatteryHistoryChart
import com.example.ui.components.CyberHudCard
import com.example.ui.components.CyberSectionHeader
import com.example.ui.components.CyberStatusChip
import com.example.ui.components.EmptyCyberState
import com.example.ui.components.NoticeHudBanner
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberCardSurface
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberOutline
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonCyan
import kotlin.math.roundToInt

@Composable
fun BatteryMonitorScreen(
    devices: List<BluetoothDeviceUiModel>,
    selectedDevice: BluetoothDeviceUiModel?,
    history: List<BatteryHistoryEntity>,
    settings: AppSettings,
    onSelectDevice: (String) -> Unit,
    onSetThreshold: (Int) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onClearHistory: () -> Unit
) {
    val active = selectedDevice ?: devices.firstOrNull { it.isConnected } ?: devices.firstOrNull()
    val filteredHistory = if (active != null) history.filter { it.deviceAddress == active.address } else history

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("battery_monitor_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CyberSectionHeader(
                title = "Universal Battery Monitor",
                subtitle = "Genuine platform HFP & GATT BAS (0x180F) telemetry only",
                accent = CyberEmerald
            )
        }

        // Main Hero Gauge
        item {
            val pct = active?.battery?.levelPct
            val ringColor = when {
                pct == null -> CyberTextMuted
                pct <= settings.lowBatteryThresholdPct -> CyberAmber
                else -> CyberEmerald
            }
            CyberHudCard(glowAccent = ringColor, animatedGlow = pct != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(116.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(110.dp)) {
                            drawArc(
                                color = Color.White.copy(alpha = 0.08f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 16f, cap = StrokeCap.Round)
                            )
                            if (pct != null) {
                                drawArc(
                                    brush = Brush.sweepGradient(listOf(ElectricPurple, NeonCyan, ringColor)),
                                    startAngle = -90f,
                                    sweepAngle = (pct.coerceIn(0, 100) / 100f) * 360f,
                                    useCenter = false,
                                    style = Stroke(width = 16f, cap = StrokeCap.Round)
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = pct?.let { "$it%" } ?: "N/A",
                                style = MaterialTheme.typography.headlineMedium,
                                color = ringColor
                            )
                            Text(
                                text = active?.battery?.source ?: "NO DATA",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyberTextMuted
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = active?.displayName ?: "No Device Linked",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (pct != null) {
                                "Real percentage reported via ${active.battery.source}"
                            } else {
                                "Device has not exposed battery telemetry to Android standard APIs or GATT Battery Service (0x180F)."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CellBatteryTile("LEFT BUD", active?.battery?.leftPct, Modifier.weight(1f))
                    CellBatteryTile("RIGHT BUD", active?.battery?.rightPct, Modifier.weight(1f))
                    CellBatteryTile("CASE", active?.battery?.casePct, Modifier.weight(1f))
                }
            }
        }

        item {
            NoticeHudBanner(
                title = "Honest Battery Telemetry Policy",
                message = "If a headset, AirPods model, speaker, or car stereo does not expose Left/Right earbud or charging case percentages through standard Android/GATT APIs, ERD Control displays N/A rather than invented values.",
                accent = NeonCyan
            )
        }

        // Battery History Chart
        item {
            CyberHudCard(glowAccent = NeonCyan) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("BATTERY HISTORY", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                        Text(
                            text = "${filteredHistory.size} real sample(s) recorded",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onClearHistory, modifier = Modifier.testTag("clear_battery_history_btn")) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear battery history", tint = CyberAmber)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (filteredHistory.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.BatteryUnknown, contentDescription = null, tint = CyberTextMuted, modifier = Modifier.size(30.dp))
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "No real battery readings logged yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CyberTextMuted
                            )
                        }
                    }
                } else {
                    BatteryHistoryChart(
                        samples = filteredHistory,
                        thresholdPct = settings.lowBatteryThresholdPct
                    )
                }
            }
        }

        // Low Battery Alert Config
        item {
            CyberHudCard(glowAccent = CyberAmber) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = CyberAmber)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Low Battery Alerts", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("Trigger alert at ≤ ${settings.lowBatteryThresholdPct}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(
                        checked = settings.lowBatteryNotificationsEnabled,
                        onCheckedChange = onToggleNotifications,
                        colors = SwitchDefaults.colors(checkedThumbColor = CyberAmber, checkedTrackColor = CyberAmber.copy(alpha = 0.35f)),
                        modifier = Modifier.testTag("low_battery_alert_switch")
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Slider(
                    value = settings.lowBatteryThresholdPct.toFloat(),
                    onValueChange = { onSetThreshold(it.roundToInt()) },
                    valueRange = 5f..50f,
                    steps = 8,
                    colors = SliderDefaults.colors(
                        thumbColor = CyberAmber,
                        activeTrackColor = CyberAmber,
                        inactiveTrackColor = CyberOutline
                    ),
                    modifier = Modifier.testTag("low_battery_threshold_slider")
                )
            }
        }

        item {
            CyberSectionHeader(
                title = "All Tracked Devices",
                subtitle = "Tap a device to inspect its real battery chart",
                accent = ElectricPurple
            )
        }

        if (devices.isEmpty()) {
            item {
                EmptyCyberState(
                    icon = Icons.Rounded.BatteryUnknown,
                    title = "No Devices Available",
                    description = "Pair or connect a Bluetooth audio device to monitor its reported battery levels.",
                    accent = CyberEmerald
                )
            }
        } else {
            items(devices, key = { it.address }) { dev ->
                val isSelected = active?.address == dev.address
                Surface(
                    onClick = { onSelectDevice(dev.address) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = CyberCardSurface,
                    border = BorderStroke(1.dp, if (isSelected) NeonCyan else CyberOutline)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(dev.displayName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("${dev.brand} • ${dev.battery.source}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        CyberStatusChip(
                            label = dev.battery.levelPct?.let { "$it%" } ?: "N/A",
                            accent = when {
                                dev.battery.levelPct == null -> CyberTextMuted
                                dev.battery.levelPct <= settings.lowBatteryThresholdPct -> CyberAmber
                                else -> CyberEmerald
                            }
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun CellBatteryTile(
    label: String,
    valuePct: Int?,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = CyberCardSurface,
        border = BorderStroke(1.dp, CyberOutline)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = valuePct?.let { "$it%" } ?: "N/A",
                style = MaterialTheme.typography.labelLarge,
                color = if (valuePct != null) CyberEmerald else CyberTextMuted
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = CyberTextMuted
            )
        }
    }
}
