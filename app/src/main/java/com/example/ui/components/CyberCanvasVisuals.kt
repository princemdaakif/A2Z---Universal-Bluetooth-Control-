package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.bluetooth.BluetoothDeviceUiModel
import com.example.data.BatteryHistoryEntity
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberMagenta
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonCyan
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Animated 60 FPS Bluetooth Radar Canvas displaying concentric signal rings,
 * sweeping neon scan beam, and live discovered devices plotted by RSSI strength.
 */
@Composable
fun BluetoothRadarCanvas(
    isScanning: Boolean,
    devices: List<BluetoothDeviceUiModel>,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "bt_radar")
    val sweepAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isScanning) 2400 else 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_angle"
    )
    val blipPulse by transition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blip_pulse"
    )

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxRadius = (size.minDimension / 2f) * 0.92f
        val center = Offset(cx, cy)

        // Background disc
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(NeonCyan.copy(alpha = 0.09f), ElectricPurple.copy(alpha = 0.03f), Color.Transparent),
                center = center,
                radius = maxRadius
            ),
            radius = maxRadius,
            center = center
        )

        // Concentric range rings (-40, -60, -80, -100 dBm)
        listOf(0.25f, 0.5f, 0.75f, 1f).forEach { fraction ->
            drawCircle(
                color = NeonCyan.copy(alpha = if (fraction == 1f) 0.45f else 0.18f),
                radius = maxRadius * fraction,
                center = center,
                style = Stroke(width = if (fraction == 1f) 2f else 1.2f)
            )
        }

        // Crosshair axes
        drawLine(NeonCyan.copy(alpha = 0.15f), Offset(cx - maxRadius, cy), Offset(cx + maxRadius, cy), 1f)
        drawLine(NeonCyan.copy(alpha = 0.15f), Offset(cx, cy - maxRadius), Offset(cx, cy + maxRadius), 1f)

        // Sweeping cone beam
        if (isScanning) {
            rotate(degrees = sweepAngle, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(
                        0f to Color.Transparent,
                        0.82f to Color.Transparent,
                        0.96f to NeonCyan.copy(alpha = 0.35f),
                        1f to NeonCyan.copy(alpha = 0.72f),
                        center = center
                    ),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = true,
                    topLeft = Offset(cx - maxRadius, cy - maxRadius),
                    size = androidx.compose.ui.geometry.Size(maxRadius * 2f, maxRadius * 2f)
                )
                drawLine(
                    color = NeonCyan,
                    start = center,
                    end = Offset(cx + maxRadius, cy),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
            }
        }

        // Plot live devices deterministically by address hash & RSSI distance
        devices.take(16).forEach { dev ->
            val angleRad = (abs(dev.address.hashCode()) % 360) * (PI / 180.0)
            val rssi = dev.rssi ?: -72
            val distNorm = ((-rssi - 35).coerceIn(5, 65) / 65f) * 0.88f + 0.08f
            val bx = cx + (cos(angleRad) * maxRadius * distNorm).toFloat()
            val by = cy + (sin(angleRad) * maxRadius * distNorm).toFloat()
            val blipColor = when {
                dev.isConnected -> CyberEmerald
                dev.isPaired -> NeonCyan
                else -> CyberMagenta
            }
            drawCircle(
                color = blipColor.copy(alpha = 0.28f),
                radius = 10f * blipPulse,
                center = Offset(bx, by)
            )
            drawCircle(
                color = blipColor,
                radius = 5f,
                center = Offset(bx, by)
            )
        }

        // Center node core
        drawCircle(color = NeonCyan.copy(alpha = 0.3f), radius = 14f, center = center)
        drawCircle(color = NeonCyan, radius = 6f, center = center)
    }
}

/**
 * Animated sci-fi multi-harmonic sound wave visualizer.
 */
@Composable
fun CyberSoundWaveCanvas(
    isActive: Boolean,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(64.dp),
    primaryColor: Color = NeonCyan,
    secondaryColor: Color = ElectricPurple
) {
    val transition = rememberInfiniteTransition(label = "sound_wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 1500 else 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Canvas(modifier = modifier) {
        val midY = size.height / 2f
        val ampFactor = if (isActive) 0.38f else 0.14f

        fun drawWave(freq: Float, amp: Float, phaseShift: Float, color: Color, stroke: Float) {
            val path = Path()
            val step = 6f
            var x = 0f
            while (x <= size.width) {
                val norm = x / size.width.coerceAtLeast(1f)
                val envelope = sin(norm * PI).toFloat()
                val y = midY + sin(norm * freq * PI.toFloat() + phase + phaseShift) * amp * envelope
                if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                x += step
            }
            drawPath(path, color = color, style = Stroke(width = stroke, cap = StrokeCap.Round))
        }

        drawLine(
            color = primaryColor.copy(alpha = 0.12f),
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1f
        )
        drawWave(4f, size.height * ampFactor, 0f, primaryColor.copy(alpha = 0.9f), 3.5f)
        drawWave(6f, size.height * (ampFactor * 0.72f), 1.4f, secondaryColor.copy(alpha = 0.8f), 2.5f)
        drawWave(8f, size.height * (ampFactor * 0.45f), 2.8f, CyberMagenta.copy(alpha = 0.6f), 1.8f)
    }
}

/**
 * Smooth battery history chart driven exclusively by real Room-persisted readings.
 */
@Composable
fun BatteryHistoryChart(
    samples: List<BatteryHistoryEntity>,
    thresholdPct: Int,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(170.dp)
) {
    Canvas(modifier = modifier) {
        val padL = 12f
        val padR = 12f
        val padT = 16f
        val padB = 16f
        val plotW = size.width - padL - padR
        val plotH = size.height - padT - padB

        // Horizontal reference lines (0, 50, 100)
        listOf(0f, 0.5f, 1f).forEach { frac ->
            val y = padT + plotH * (1f - frac)
            drawLine(
                color = Color.White.copy(alpha = 0.08f),
                start = Offset(padL, y),
                end = Offset(size.width - padR, y),
                strokeWidth = 1f
            )
        }

        // Low-battery threshold guide line
        val thY = padT + plotH * (1f - (thresholdPct.coerceIn(0, 100) / 100f))
        drawLine(
            color = CyberAmber.copy(alpha = 0.55f),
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
                    listOf(NeonCyan.copy(alpha = 0.25f), Color.Transparent),
                    startY = padT,
                    endY = padT + plotH
                )
            )
            drawPath(
                path = linePath,
                brush = Brush.horizontalGradient(listOf(ElectricPurple, NeonCyan)),
                style = Stroke(width = 4f, cap = StrokeCap.Round)
            )
        }

        ordered.forEachIndexed { idx, s ->
            val x = if (ordered.size == 1) padL + plotW / 2f else padL + idx * stepX
            val y = padT + plotH * (1f - s.levelPercent.coerceIn(0, 100) / 100f)
            val ptColor = if (s.levelPercent <= thresholdPct) CyberAmber else CyberEmerald
            drawCircle(color = ptColor, radius = 6f, center = Offset(x, y))
        }
    }
}
