package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Earbuds
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.SpeakerGroup
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.bluetooth.DeviceCategory
import com.example.ui.theme.CyberAmoledSurface
import com.example.ui.theme.CyberCardSurface
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberMagenta
import com.example.ui.theme.CyberOutline
import com.example.ui.theme.CyberVoidBlack
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonCyan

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

@Composable
fun CyberAmoledBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CyberVoidBlack)
            .drawBehind {
                // Subtle ambient neon nebula glows for AMOLED depth
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(NeonCyan.copy(alpha = 0.08f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.08f),
                        radius = size.width * 0.7f
                    ),
                    radius = size.width * 0.7f,
                    center = Offset(size.width * 0.85f, size.height * 0.08f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ElectricPurple.copy(alpha = 0.08f), Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 0.85f),
                        radius = size.width * 0.8f
                    ),
                    radius = size.width * 0.8f,
                    center = Offset(size.width * 0.12f, size.height * 0.85f)
                )
                // Ultra-subtle telemetry grid lines
                val step = 52.dp.toPx()
                var x = 0f
                while (x < size.width) {
                    drawLine(
                        color = NeonCyan.copy(alpha = 0.025f),
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1f
                    )
                    x += step
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(
                        color = ElectricPurple.copy(alpha = 0.025f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                    y += step
                }
            },
        content = content
    )
}

@Composable
fun CyberHudCard(
    modifier: Modifier = Modifier,
    glowAccent: Color = NeonCyan,
    animatedGlow: Boolean = false,
    cornerRadius: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val transition = rememberInfiniteTransition(label = "hud_glow")
    val pulse by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hud_pulse"
    )
    val borderAlpha = if (animatedGlow) pulse else 0.38f

    val borderBrush = Brush.linearGradient(
        colors = listOf(
            glowAccent.copy(alpha = borderAlpha),
            CyberOutline.copy(alpha = 0.6f),
            ElectricPurple.copy(alpha = borderAlpha * 0.7f)
        )
    )

    val clickMod = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .then(clickMod),
        shape = RoundedCornerShape(cornerRadius),
        color = CyberCardSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, borderBrush),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            glowAccent.copy(alpha = 0.05f),
                            CyberAmoledSurface.copy(alpha = 0.0f)
                        )
                    )
                )
                .padding(16.dp),
            content = content
        )
    }
}

@Composable
fun CyberStatusChip(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    showPulseDot: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showPulseDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
fun CyberSectionHeader(
    title: String,
    subtitle: String? = null,
    accent: Color = NeonCyan,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 4.dp, height = 22.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(
                    Brush.verticalGradient(listOf(accent, ElectricPurple))
                )
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun EmptyCyberState(
    icon: ImageVector = Icons.Rounded.Bluetooth,
    title: String,
    description: String,
    accent: Color = NeonCyan,
    action: (@Composable () -> Unit)? = null
) {
    CyberHudCard(
        glowAccent = accent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.size(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            if (action != null) {
                Spacer(modifier = Modifier.size(14.dp))
                action()
            }
        }
    }
}

fun connectionAccent(status: com.example.bluetooth.ConnectionStatus): Color = when (status) {
    com.example.bluetooth.ConnectionStatus.CONNECTED -> CyberEmerald
    com.example.bluetooth.ConnectionStatus.CONNECTING -> CyberMagenta
    com.example.bluetooth.ConnectionStatus.PAIRED -> NeonCyan
    com.example.bluetooth.ConnectionStatus.DISCOVERED -> ElectricPurple
    com.example.bluetooth.ConnectionStatus.DISCONNECTED -> Color(0xFF64748B)
}
