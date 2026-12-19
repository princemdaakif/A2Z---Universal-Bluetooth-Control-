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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BatteryUnknown
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.bluetooth.BluetoothDeviceUiModel
import com.example.data.AppSettings
import com.example.data.BatteryHistoryEntity
import com.example.ui.components.BatteryHistoryChart
import com.example.ui.components.CleanEmptyState
import com.example.ui.components.CleanNoticeCard
import com.example.ui.components.CleanSectionHeader
import com.example.ui.components.CleanStatusChip
import com.example.ui.components.CleanSurfaceCard
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealText
import com.example.ui.theme.MatteDivider
import com.example.ui.theme.MatteSurface
import com.example.ui.theme.MatteSurfaceElevated
import com.example.ui.theme.StatusConnected
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun BatteryMonitorScreen(
    devices: List<BluetoothDeviceUiModel>,
    selectedDevice: BluetoothDeviceUiModel?,
    history: List<BatteryHistoryEntity>,
    settings: AppSettings,
    onBack: () -> Unit,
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
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("battery_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextSecondary)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Battery Monitor",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        item {
            val pct = active?.battery?.levelPct
            val levelTint = when {
                pct == null -> TextMuted
                pct <= settings.lowBatteryThresholdPct -> StatusWarning
                else -> AccentTeal
            }
            CleanSurfaceCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = active?.displayName ?: "No Device Selected",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = active?.battery?.source?.let { "Source: $it" } ?: "No battery data",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Text(
                        text = pct?.let { "$it%" } ?: "N/A",
                        style = MaterialTheme.typography.displaySmall,
                        color = levelTint
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { ((pct ?: 0) / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = levelTint,
                    trackColor = MatteSurfaceElevated,
                    strokeCap = StrokeCap.Round
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CellBatteryTile("Left", active?.battery?.leftPct, Modifier.weight(1f))
                    CellBatteryTile("Right", active?.battery?.rightPct, Modifier.weight(1f))
                    CellBatteryTile("Case", active?.battery?.casePct, Modifier.weight(1f))
                }
            }
        }

        item {
            CleanSurfaceCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("History", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            text = "${filteredHistory.size} sample(s) recorded",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    IconButton(onClick = onClearHistory, modifier = Modifier.testTag("clear_battery_history_btn")) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear history", tint = TextSecondary)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (filteredHistory.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No battery readings logged yet.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                } else {
                    BatteryHistoryChart(
                        samples = filteredHistory,
                        thresholdPct = settings.lowBatteryThresholdPct
                    )
                }
            }
        }

        item {
            CleanNoticeCard(
                title = "Battery Telemetry",
                message = "Values shown come strictly from Android HFP or standard BLE GATT Battery Service (0x180F). Missing left, right, or case readings are shown as N/A."
            )
        }

        item {
            CleanSurfaceCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Low Battery Alert", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("Notify at ${settings.lowBatteryThresholdPct}% or lower", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                    Switch(
                        checked = settings.lowBatteryNotificationsEnabled,
                        onCheckedChange = onToggleNotifications,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = AccentTealText,
                            checkedTrackColor = AccentTeal,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = MatteSurfaceElevated,
                            uncheckedBorderColor = MatteDivider
                        ),
                        modifier = Modifier.testTag("low_battery_alert_switch")
                    )
                }
                Slider(
                    value = settings.lowBatteryThresholdPct.toFloat(),
                    onValueChange = { onSetThreshold(it.roundToInt()) },
                    valueRange = 5f..50f,
                    steps = 8,
                    colors = SliderDefaults.colors(
                        thumbColor = AccentTeal,
                        activeTrackColor = AccentTeal,
                        inactiveTrackColor = MatteSurfaceElevated
                    ),
                    modifier = Modifier.testTag("low_battery_threshold_slider")
                )
            }
        }

        item {
            CleanSectionHeader(title = "Tracked Devices")
        }

        if (devices.isEmpty()) {
            item {
                CleanEmptyState(
                    icon = Icons.Rounded.BatteryUnknown,
                    title = "No Devices",
                    description = "Pair or connect a Bluetooth audio device to monitor reported battery levels."
                )
            }
        } else {
            items(devices, key = { it.address }) { dev ->
                val isSelected = active?.address == dev.address
                Surface(
                    onClick = { onSelectDevice(dev.address) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MatteSurface,
                    border = BorderStroke(1.dp, if (isSelected) AccentTeal.copy(alpha = 0.6f) else MatteDivider)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(dev.displayName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text("${dev.brand} · ${dev.battery.source}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        CleanStatusChip(
                            label = dev.battery.levelPct?.let { "$it%" } ?: "N/A",
                            tint = when {
                                dev.battery.levelPct == null -> TextMuted
                                dev.battery.levelPct <= settings.lowBatteryThresholdPct -> StatusWarning
                                else -> StatusConnected
                            }
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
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
        color = MatteSurfaceElevated,
        border = BorderStroke(1.dp, MatteDivider)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = valuePct?.let { "$it%" } ?: "N/A",
                style = MaterialTheme.typography.titleSmall,
                color = if (valuePct != null) MaterialTheme.colorScheme.onSurface else TextMuted
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}
