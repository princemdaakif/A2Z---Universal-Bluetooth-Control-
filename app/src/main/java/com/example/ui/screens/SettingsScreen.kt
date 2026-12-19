package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppSettings
import com.example.ui.components.CleanSectionHeader
import com.example.ui.components.CleanStatusChip
import com.example.ui.components.CleanSurfaceCard
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealText
import com.example.ui.theme.MatteDivider
import com.example.ui.theme.MatteSurfaceElevated
import com.example.ui.theme.StatusConnected
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import com.example.data.LiveNotificationStyle
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: AppSettings,
    permissionSummary: Map<String, Boolean>,
    onOpenDiagnostics: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenBattery: () -> Unit,
    onOpenAbout: () -> Unit,
    onSetLowBatteryThreshold: (Int) -> Unit,
    onSetLowBatteryNotifs: (Boolean) -> Unit,
    onSetLiveStatusNotif: (Boolean) -> Unit,
    onSetLiveNotifStyle: (LiveNotificationStyle) -> Unit,
    onSetAutoHideOnDisconnect: (Boolean) -> Unit,
    onSetAutoGattInspect: (Boolean) -> Unit,
    onSetClassicScanDuration: (Int) -> Unit,
    onSetShowUnsupported: (Boolean) -> Unit,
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
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Tools navigation links
        item {
            CleanSectionHeader(title = "Tools")
            Spacer(modifier = Modifier.height(8.dp))
            CleanSurfaceCard(contentPadding = 0.dp) {
                SettingsLinkRow(Icons.Rounded.Memory, "Diagnostics", "Inspect profiles, GATT services & export reports", onOpenDiagnostics)
                HorizontalDivider(color = MatteDivider)
                SettingsLinkRow(Icons.Rounded.BatteryStd, "Battery Monitor", "History chart and low-battery alerts", onOpenBattery)
                HorizontalDivider(color = MatteDivider)
                SettingsLinkRow(Icons.Rounded.LibraryBooks, "Device Library", "Search saved devices, aliases & notes", onOpenLibrary)
                HorizontalDivider(color = MatteDivider)
                SettingsLinkRow(Icons.Rounded.Info, "About A2Z Audio by Aakif", "Supported categories & protocol modules", onOpenAbout)
            }
        }

        // Bluetooth & Alerts
        item {
            CleanSectionHeader(title = "Bluetooth")
            Spacer(modifier = Modifier.height(8.dp))
            CleanSurfaceCard {
                ToggleRow(
                    title = "Auto GATT Inspection on Connect",
                    subtitle = "Read standard battery and device info when available",
                    checked = settings.autoGattInspectOnConnect,
                    onCheckedChange = onSetAutoGattInspect,
                    testTag = "setting_auto_gatt"
                )
                Spacer(modifier = Modifier.height(12.dp))
                ToggleRow(
                    title = "Show Unsupported Features",
                    subtitle = "Display unavailable hardware flags in device details",
                    checked = settings.showUnsupportedFeatures,
                    onCheckedChange = onSetShowUnsupported,
                    testTag = "setting_show_unsupported"
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Scan Duration", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text("${settings.classicScanDurationSec}s", style = MaterialTheme.typography.labelMedium, color = AccentTeal)
                }
                Slider(
                    value = settings.classicScanDurationSec.toFloat(),
                    onValueChange = { onSetClassicScanDuration(it.roundToInt()) },
                    valueRange = 6f..30f,
                    steps = 7,
                    colors = SliderDefaults.colors(
                        thumbColor = AccentTeal,
                        activeTrackColor = AccentTeal,
                        inactiveTrackColor = MatteSurfaceElevated
                    ),
                    modifier = Modifier.testTag("setting_scan_duration_slider")
                )
            }
        }

        item {
            CleanSectionHeader(title = "Live Notification")
            Spacer(modifier = Modifier.height(8.dp))
            CleanSurfaceCard {
                ToggleRow(
                    title = "Ongoing Battery Notification",
                    subtitle = "Shows device name, mode, battery % & quick ANC/EQ/Disconnect",
                    checked = settings.liveStatusNotificationEnabled,
                    onCheckedChange = onSetLiveStatusNotif,
                    testTag = "setting_live_notif_enabled"
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Notification Style",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    LiveNotificationStyle.entries.forEachIndexed { idx, style ->
                        SegmentedButton(
                            selected = settings.liveNotificationStyle == style,
                            onClick = { onSetLiveNotifStyle(style) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = idx,
                                count = LiveNotificationStyle.entries.size
                            ),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = AccentTeal.copy(alpha = 0.16f),
                                activeContentColor = AccentTeal,
                                inactiveContainerColor = MatteSurfaceElevated,
                                inactiveContentColor = TextSecondary,
                                activeBorderColor = AccentTeal.copy(alpha = 0.5f),
                                inactiveBorderColor = MatteDivider
                            ),
                            modifier = Modifier.testTag("notif_style_${style.name}")
                        ) {
                            Text(style.label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = settings.liveNotificationStyle.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                ToggleRow(
                    title = "Auto-Hide When Disconnected",
                    subtitle = "Dismiss the ongoing notification when no Bluetooth audio device is connected",
                    checked = settings.autoHideNotificationOnDisconnect,
                    onCheckedChange = onSetAutoHideOnDisconnect,
                    testTag = "setting_auto_hide_notif"
                )
            }
        }

        item {
            CleanSectionHeader(title = "Home-Screen Widgets")
            Spacer(modifier = Modifier.height(8.dp))
            CleanSurfaceCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Widgets, contentDescription = null, tint = AccentTeal, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("5 Customizable Widgets", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            "Long-press your home screen → Widgets → A2Z Audio to pick Compact Pill, Dual Battery Card, Audio Control Bar, Minimal Ring, or Pro Dashboard.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        item {
            CleanSectionHeader(title = "Alerts & Feedback")
            Spacer(modifier = Modifier.height(8.dp))
            CleanSurfaceCard {
                ToggleRow(
                    title = "Low Battery Alerts",
                    subtitle = "Notify at ${settings.lowBatteryThresholdPct}% or lower",
                    checked = settings.lowBatteryNotificationsEnabled,
                    onCheckedChange = onSetLowBatteryNotifs,
                    testTag = "setting_low_bat_notifs"
                )
                Slider(
                    value = settings.lowBatteryThresholdPct.toFloat(),
                    onValueChange = { onSetLowBatteryThreshold(it.roundToInt()) },
                    valueRange = 5f..50f,
                    steps = 8,
                    colors = SliderDefaults.colors(
                        thumbColor = AccentTeal,
                        activeTrackColor = AccentTeal,
                        inactiveTrackColor = MatteSurfaceElevated
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                ToggleRow(
                    title = "Haptic Feedback",
                    subtitle = "Subtle tactile confirmation on toggles",
                    checked = settings.hapticFeedbackEnabled,
                    onCheckedChange = onSetHaptics,
                    testTag = "setting_haptics"
                )
            }
        }

        // Permissions
        item {
            CleanSectionHeader(title = "Permissions")
            Spacer(modifier = Modifier.height(8.dp))
            CleanSurfaceCard {
                permissionSummary.forEach { (perm, granted) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(perm, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        CleanStatusChip(
                            label = if (granted) "Granted" else "Needed",
                            tint = if (granted) StatusConnected else StatusWarning
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onRequestPermissions,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MatteDivider)
                    ) {
                        Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(16.dp), tint = AccentTeal)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Request", style = MaterialTheme.typography.labelMedium, color = AccentTeal)
                    }
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MatteDivider)
                    ) {
                        Text("App Info", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    }
                }
            }
        }

        // Local Storage
        item {
            CleanSectionHeader(title = "Local Storage")
            Spacer(modifier = Modifier.height(8.dp))
            CleanSurfaceCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onClearBatteryHistory,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MatteDivider),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Clear Battery", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = onClearDeviceHistory,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, StatusError.copy(alpha = 0.4f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusError)
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Clear History", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun SettingsLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = TextMuted)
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
            Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AccentTealText,
                checkedTrackColor = AccentTeal,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = MatteSurfaceElevated,
                uncheckedBorderColor = MatteDivider
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
