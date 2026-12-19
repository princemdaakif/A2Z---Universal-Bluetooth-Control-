package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Earbuds
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.SpeakerGroup
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.bluetooth.ConnectionStatus
import com.example.bluetooth.DeviceCategory
import com.example.data.BatteryHistoryEntity
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealText
import com.example.ui.theme.MatteDivider
import com.example.ui.theme.MatteSurface
import com.example.ui.theme.MatteSurfaceElevated
import com.example.ui.theme.SecondarySlate
import com.example.ui.theme.StatusConnected
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

fun categoryIcon(category: DeviceCategory): ImageVector = when (category) {
    DeviceCategory.TWS_EARBUDS -> Icons.Rounded.Earbuds
    DeviceCategory.WIRELESS_EARBUDS -> Icons.Rounded.Earbuds
    DeviceCategory.NECKBAND -> Icons.Rounded.Headset
    DeviceCategory.APPLE_AIRPODS -> Icons.Rounded.Earbuds
    DeviceCategory.HEADPHONES -> Icons.Rounded.Headphones
    DeviceCategory.BLUETOOTH_SPEAKER -> Icons.Rounded.Speaker
    DeviceCategory.PARTY_SPEAKER -> Icons.Rounded.SpeakerGroup
    DeviceCategory.PORTABLE_SPEAKER -> Icons.Rounded.Speaker
    DeviceCategory.CAR_AUDIO -> Icons.Rounded.DirectionsCar
    DeviceCategory.OTHER_AUDIO -> Icons.Rounded.SurroundSound
}

fun connectionColor(status: ConnectionStatus): Color = when (status) {
    ConnectionStatus.CONNECTED -> StatusConnected
    ConnectionStatus.CONNECTING -> AccentTeal
    ConnectionStatus.PAIRED -> SecondarySlate
    ConnectionStatus.DISCOVERED -> AccentTeal
    ConnectionStatus.DISCONNECTED -> TextMuted
}

fun connectionLabel(status: ConnectionStatus): String = when (status) {
    ConnectionStatus.CONNECTED -> "Connected"
    ConnectionStatus.CONNECTING -> "Connecting"
    ConnectionStatus.PAIRED -> "Paired"
    ConnectionStatus.DISCOVERED -> "Discovered"
    ConnectionStatus.DISCONNECTED -> "Disconnected"
}

@Composable
fun CleanSurfaceCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    containerColor: Color = MatteSurface,
    borderColor: Color = MatteDivider,
    contentPadding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .then(clickMod),
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun CleanStatusChip(
    label: String,
    tint: Color = AccentTeal,
    showDot: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = tint.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(tint)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                maxLines = 1
            )
        }
    }
}

@Composable
fun CleanSectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun CleanEmptyState(
    icon: ImageVector = Icons.Rounded.Bluetooth,
    title: String,
    description: String,
    action: (@Composable () -> Unit)? = null
) {
    CleanSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MatteSurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = TextSecondary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            if (action != null) {
                Spacer(modifier = Modifier.height(16.dp))
                action()
            }
        }
    }
}

@Composable
fun CleanNoticeCard(
    title: String,
    message: String,
    tint: Color = TextSecondary,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MatteSurfaceElevated,
        border = BorderStroke(1.dp, MatteDivider)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = tint
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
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
    when {
        !hasPermissions -> {
            CleanSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MatteSurfaceElevated
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(StatusWarning.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = StatusWarning, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.permission_bt_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.permission_bt_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onRequestPermissions,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("grant_bt_permissions_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentTeal,
                        contentColor = AccentTealText
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Grant Permissions", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        !isBluetoothAvailable -> {
            CleanNoticeCard(
                title = "Bluetooth Unavailable",
                message = "This device does not expose a Bluetooth adapter. Audio processing and settings remain available.",
                tint = StatusError
            )
        }

        !isBluetoothEnabled -> {
            CleanSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MatteSurfaceElevated
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(StatusError.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.BluetoothDisabled, contentDescription = null, tint = StatusError, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.bt_disabled_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.bt_disabled_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onEnableBluetooth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("enable_bt_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentTeal,
                        contentColor = AccentTealText
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Turn On Bluetooth", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun BatteryHistoryChart(
    samples: List<BatteryHistoryEntity>,
    thresholdPct: Int,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(160.dp)
) {
    Canvas(modifier = modifier) {
        val padL = 8f
        val padR = 8f
        val padT = 14f
        val padB = 14f
        val plotW = size.width - padL - padR
        val plotH = size.height - padT - padB

        listOf(0f, 0.5f, 1f).forEach { frac ->
            val y = padT + plotH * (1f - frac)
            drawLine(
                color = MatteDivider,
                start = Offset(padL, y),
                end = Offset(size.width - padR, y),
                strokeWidth = 1.5f
            )
        }

        val thY = padT + plotH * (1f - (thresholdPct.coerceIn(0, 100) / 100f))
        drawLine(
            color = StatusWarning.copy(alpha = 0.5f),
            start = Offset(padL, thY),
            end = Offset(size.width - padR, thY),
            strokeWidth = 2f
        )

        if (samples.isEmpty()) return@Canvas

        val ordered = samples.sortedBy { it.timestamp }
        val stepX = if (ordered.size > 1) plotW / (ordered.size - 1).toFloat() else 0f

        val linePath = Path()
        val fillPath = Path()
        ordered.forEachIndexed { idx, s ->
            val x = if (ordered.size == 1) padL + plotW / 2f else padL + idx * stepX
            val y = padT + plotH * (1f - s.levelPercent.coerceIn(0, 100) / 100f)
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, padT + plotH)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            if (idx == ordered.lastIndex) {
                fillPath.lineTo(x, padT + plotH)
                fillPath.close()
            }
        }

        if (ordered.size > 1) {
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    listOf(AccentTeal.copy(alpha = 0.2f), Color.Transparent),
                    startY = padT,
                    endY = padT + plotH
                )
            )
            drawPath(
                path = linePath,
                color = AccentTeal,
                style = Stroke(width = 3.5f, cap = StrokeCap.Round)
            )
        }

        ordered.forEachIndexed { idx, s ->
            val x = if (ordered.size == 1) padL + plotW / 2f else padL + idx * stepX
            val y = padT + plotH * (1f - s.levelPercent.coerceIn(0, 100) / 100f)
            val ptColor = if (s.levelPercent <= thresholdPct) StatusWarning else AccentTeal
            drawCircle(color = ptColor, radius = 5f, center = Offset(x, y))
        }
    }
}
