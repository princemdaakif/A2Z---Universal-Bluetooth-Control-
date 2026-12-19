package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppSettings
import com.example.ui.components.CyberHudCard
import com.example.ui.components.CyberSectionHeader
import com.example.ui.components.CyberStatusChip
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberCrimson
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberOutline
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonCyan
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: AppSettings,
    permissionSummary: Map<String, Boolean>,
    onBack: () -> Unit,
    onSetLowBatteryThreshold: (Int) -> Unit,
    onSetLowBatteryNotifs: (Boolean) -> Unit,
    onSetAutoGattInspect: (Boolean) -> Unit,
    onSetClassicScanDuration: (Int) -> Unit,
    onSetShowUnsupported: (Boolean) -> Unit,
    onSetCompactHud: (Boolean) -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onRequestPermissions: () -> Unit,
    onClearBatteryHistory: () -> Unit,
    onClearDeviceHistory: () -> Unit
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = NeonCyan)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text("SYSTEM SETTINGS", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
            }
        }

        // Bluetooth & Scanning Config
        item {
            CyberSectionHeader(title = "Bluetooth Engine", subtitle = "Stored locally via Jetpack DataStore", accent = NeonCyan)
            Spacer(modifier = Modifier.height(8.dp))
            CyberHudCard(glowAccent = NeonCyan) {
                ToggleRow(
                    title = "Auto GATT Inspection on Connect",
                    subtitle = "Automatically read Battery (0x180F) & Device Info (0x180A) when a device connects",
                    checked = settings.autoGattInspectOnConnect,
                    onCheckedChange = onSetAutoGattInspect,
                    testTag = "setting_auto_gatt"
                )
                Spacer(modifier = Modifier.height(10.dp))
                ToggleRow(
                    title = "Show Unsupported Features",
                    subtitle = "Display locked items labeled 'NOT SUPPORTED BY THIS DEVICE'",
                    checked = settings.showUnsupportedFeatures,
                    onCheckedChange = onSetShowUnsupported,
                    testTag = "setting_show_unsupported"
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Scan Window Duration", style = MaterialTheme.typography.titleMedium)
                    Text("${settings.classicScanDurationSec}s", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                }
                Slider(
                    value = settings.classicScanDurationSec.toFloat(),
                    onValueChange = { onSetClassicScanDuration(it.roundToInt()) },
                    valueRange = 6f..30f,
                    steps = 7,
                    colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan, inactiveTrackColor = CyberOutline),
                    modifier = Modifier.testTag("setting_scan_duration_slider")
                )
            }
        }

        // Alerts & HUD
        item {
            CyberSectionHeader(title = "HUD & Battery Alerts", accent = ElectricPurple)
            Spacer(modifier = Modifier.height(8.dp))
            CyberHudCard(glowAccent = ElectricPurple) {
                ToggleRow(
                    title = "Low Battery Notifications",
                    subtitle = "Notify when reported level drops to threshold or lower",
                    checked = settings.lowBatteryNotificationsEnabled,
                    onCheckedChange = onSetLowBatteryNotifs,
                    testTag = "setting_low_bat_notifs"
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Low Battery Threshold", style = MaterialTheme.typography.titleMedium)
                    Text("${settings.lowBatteryThresholdPct}%", style = MaterialTheme.typography.labelLarge, color = CyberAmber)
                }
                Slider(
                    value = settings.lowBatteryThresholdPct.toFloat(),
                    onValueChange = { onSetLowBatteryThreshold(it.roundToInt()) },
                    valueRange = 5f..50f,
                    steps = 8,
                    colors = SliderDefaults.colors(thumbColor = CyberAmber, activeTrackColor = CyberAmber, inactiveTrackColor = CyberOutline)
                )
                Spacer(modifier = Modifier.height(10.dp))
                ToggleRow(
                    title = "Compact HUD Cards",
                    subtitle = "Condense device cards for faster scrolling",
                    checked = settings.compactHudMode,
                    onCheckedChange = onSetCompactHud,
                    testTag = "setting_compact_hud"
                )
                Spacer(modifier = Modifier.height(10.dp))
                ToggleRow(
                    title = "Haptic Feedback",
                    subtitle = "Subtle tactile confirmation on control actions",
                    checked = settings.hapticFeedbackEnabled,
                    onCheckedChange = onSetHaptics,
                    testTag = "setting_haptics"
                )
            }
        }

        // Permission Matrix
        item {
            CyberSectionHeader(title = "Permission Diagnostics", accent = CyberEmerald)
            Spacer(modifier = Modifier.height(8.dp))
            CyberHudCard(glowAccent = CyberEmerald) {
                permissionSummary.forEach { (perm, granted) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(perm, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        CyberStatusChip(
                            label = if (granted) "GRANTED" else "DENIED",
                            accent = if (granted) CyberEmerald else CyberAmber
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onRequestPermissions,
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, CyberEmerald.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(16.dp), tint = CyberEmerald)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("REQUEST", style = MaterialTheme.typography.labelSmall, color = CyberEmerald)
                    }
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                    ) {
                        Text("APP SETTINGS", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                    }
                }
            }
        }

        // Offline Data Hygiene
        item {
            CyberSectionHeader(title = "Local Storage", accent = CyberCrimson)
            Spacer(modifier = Modifier.height(8.dp))
            CyberHudCard(glowAccent = CyberCrimson) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onClearBatteryHistory,
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, CyberAmber.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberAmber)
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("CLEAR BATTERY", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = onClearDeviceHistory,
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, CyberCrimson.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberCrimson)
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("CLEAR HISTORY", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CyberTextMuted)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = NeonCyan, checkedTrackColor = NeonCyan.copy(alpha = 0.35f)),
            modifier = Modifier.testTag(testTag)
        )
    }
}
