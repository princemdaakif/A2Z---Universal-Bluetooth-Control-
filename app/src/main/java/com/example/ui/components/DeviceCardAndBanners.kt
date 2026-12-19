package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.BatteryUnknown
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.bluetooth.BluetoothDeviceUiModel
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberCrimson
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberVoidBlack
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonCyan
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val lastConnFmt = SimpleDateFormat("MMM d, HH:mm", Locale.US)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UniversalDeviceCard(
    device: BluetoothDeviceUiModel,
    onOpenDevice: () -> Unit,
    onInspectGatt: () -> Unit,
    onConnectToggle: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val accent = connectionAccent(device.connectionStatus)
    val batteryPct = device.battery.levelPct
    val batteryText = batteryPct?.let { "$it%" } ?: stringResource(R.string.battery_na)
    val batteryColor = when {
        batteryPct == null -> CyberTextMuted
        batteryPct <= 20 -> CyberAmber
        else -> CyberEmerald
    }
    val batteryIcon = when {
        batteryPct == null -> Icons.Rounded.BatteryUnknown
        batteryPct >= 80 -> Icons.Rounded.BatteryChargingFull
        else -> Icons.Rounded.BatteryStd
    }

    CyberHudCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("device_card_${device.address}"),
        glowAccent = accent,
        animatedGlow = device.isConnected,
        onClick = onOpenDevice
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(device.category),
                    contentDescription = device.category.label,
                    tint = accent,
                    modifier = Modifier.size(26.dp)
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
                Text(
                    text = "${device.brand} • ${device.category.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("favorite_btn_${device.address}")
            ) {
                Icon(
                    imageVector = if (device.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = if (device.isFavorite) "Unpin device" else "Pin device",
                    tint = if (device.isFavorite) CyberAmber else CyberTextMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CyberStatusChip(
                label = device.connectionStatus.label,
                accent = accent,
                showPulseDot = device.isConnected
            )
            CyberStatusChip(label = device.transportType.label, accent = NeonCyan)
            CyberStatusChip(label = device.primaryAudioProfile, accent = ElectricPurple)
            if (device.rssi != null) {
                CyberStatusChip(label = "${device.rssi} dBm", accent = Color(0xFF94A3B8))
            }
        }

        if (!compact) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = batteryIcon,
                        contentDescription = "Battery $batteryText",
                        tint = batteryColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "BAT: $batteryText",
                        style = MaterialTheme.typography.labelMedium,
                        color = batteryColor
                    )
                    if (batteryPct != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "(${device.battery.source})",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberTextMuted
                        )
                    }
                }
                val lastStr = device.lastConnectedAt?.let { lastConnFmt.format(Date(it)) } ?: "Never connected"
                Text(
                    text = lastStr,
                    style = MaterialTheme.typography.labelSmall,
                    color = CyberTextMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onConnectToggle,
                modifier = Modifier
                    .weight(1f)
                    .testTag("connect_toggle_btn_${device.address}"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (device.isConnected) CyberCrimson.copy(alpha = 0.2f) else NeonCyan.copy(alpha = 0.18f),
                    contentColor = if (device.isConnected) CyberCrimson else NeonCyan
                ),
                border = BorderStroke(
                    1.dp,
                    if (device.isConnected) CyberCrimson.copy(alpha = 0.6f) else NeonCyan.copy(alpha = 0.6f)
                )
            ) {
                Icon(
                    imageVector = if (device.isConnected) Icons.Rounded.LinkOff else Icons.Rounded.Link,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (device.isConnected) "DISCONNECT" else "CONNECT",
                    style = MaterialTheme.typography.labelSmall
                )
            }
            OutlinedButton(
                onClick = onInspectGatt,
                modifier = Modifier
                    .weight(1f)
                    .testTag("inspect_btn_${device.address}"),
                border = BorderStroke(1.dp, ElectricPurple.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricPurple)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Radar,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "INSPECT",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
fun PermissionAndBluetoothBanners(
    hasPermissions: Boolean,
    isBluetoothAvailable: Boolean,
    isBluetoothEnabled: Boolean,
    onRequestPermissions: () -> Unit,
    onEnableBluetooth: () -> Unit
) {
    if (!hasPermissions) {
        CyberHudCard(glowAccent = CyberAmber, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(CyberAmber.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = CyberAmber)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.permission_bt_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = CyberAmber
                    )
                    Text(
                        text = stringResource(R.string.permission_bt_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onRequestPermissions,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("grant_bt_permissions_button"),
                colors = ButtonDefaults.buttonColors(containerColor = CyberAmber, contentColor = CyberVoidBlack)
            ) {
                Text("GRANT PERMISSIONS", style = MaterialTheme.typography.labelLarge)
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    } else if (!isBluetoothAvailable) {
        CyberHudCard(glowAccent = CyberCrimson, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Bluetooth Hardware Unavailable",
                style = MaterialTheme.typography.titleMedium,
                color = CyberCrimson
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "This device or emulator environment does not expose a Bluetooth adapter. Equalizer, settings, library, and architecture modules remain accessible.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
    } else if (!isBluetoothEnabled) {
        CyberHudCard(glowAccent = CyberCrimson, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(CyberCrimson.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.BluetoothDisabled, contentDescription = null, tint = CyberCrimson)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.bt_disabled_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = CyberCrimson
                    )
                    Text(
                        text = stringResource(R.string.bt_disabled_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onEnableBluetooth,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("enable_bt_button"),
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = CyberVoidBlack)
            ) {
                Text("ENABLE BLUETOOTH", style = MaterialTheme.typography.labelLarge)
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
fun NoticeHudBanner(
    title: String,
    message: String,
    accent: Color = ElectricPurple,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
