package com.example.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.A2ZAudioTheme
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealDim
import com.example.ui.theme.AccentTealText
import com.example.ui.theme.MatteBackground
import com.example.ui.theme.MatteDivider
import com.example.ui.theme.MatteSurface
import com.example.ui.theme.MatteSurfaceElevated
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

/**
 * Widget configuration activity letting users customize theme (Dark / Light / Glass),
 * accent color, and background opacity before placing any A2Z Audio widget.
 */
class WidgetConfigActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setResult(Activity.RESULT_CANCELED)

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val initialConfig = WidgetPrefs.load(this, appWidgetId)

        setContent {
            A2ZAudioTheme {
                WidgetConfigScreen(
                    initial = initialConfig,
                    onCancel = { finish() },
                    onApply = { cfg ->
                        WidgetPrefs.save(this, appWidgetId, cfg)
                        WidgetUpdater.updateSingleWidget(this, appWidgetId)
                        val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        setResult(Activity.RESULT_OK, resultValue)
                        finish()
                    }
                )
            }
        }
    }
}

@Composable
private fun WidgetConfigScreen(
    initial: WidgetStyleConfig,
    onCancel: () -> Unit,
    onApply: (WidgetStyleConfig) -> Unit
) {
    var theme by remember { mutableStateOf(initial.theme) }
    var accentHex by remember { mutableStateOf(initial.accentHex) }
    var opacityPct by remember { mutableIntStateOf(initial.opacityPct) }

    val previewCfg = WidgetStyleConfig(theme, accentHex, opacityPct)
    val previewBg = Color(previewCfg.bgColorInt)
    val previewPrimary = Color(previewCfg.primaryTextInt)
    val previewSecondary = Color(previewCfg.secondaryTextInt)
    val previewAccent = Color(previewCfg.accentColorInt)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBackground)
            .safeDrawingPadding()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column {
            Text(
                text = "Customize Widget",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "A2Z Audio by Aakif",
                style = MaterialTheme.typography.bodySmall,
                color = AccentTeal
            )
        }

        // Live preview card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF232B3A)),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                shape = RoundedCornerShape(18.dp),
                color = previewBg,
                border = BorderStroke(1.dp, Color(previewCfg.borderColorInt))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = previewAccent,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("A2Z Earbuds", style = MaterialTheme.typography.titleMedium, color = previewPrimary)
                        Text("A2DP · ANC: Noise Cut", style = MaterialTheme.typography.bodySmall, color = previewSecondary)
                    }
                    Text("84%", style = MaterialTheme.typography.titleLarge, color = previewAccent)
                }
            }
        }

        // Theme selector
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MatteSurface,
            border = BorderStroke(1.dp, MatteDivider)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Theme", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    WidgetTheme.entries.forEachIndexed { idx, t ->
                        SegmentedButton(
                            selected = theme == t,
                            onClick = { theme = t },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = WidgetTheme.entries.size),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = AccentTealDim,
                                activeContentColor = AccentTeal,
                                inactiveContainerColor = MatteSurfaceElevated,
                                inactiveContentColor = TextSecondary,
                                activeBorderColor = AccentTeal.copy(alpha = 0.5f),
                                inactiveBorderColor = MatteDivider
                            )
                        ) {
                            Text(t.label, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text("Accent Color", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    WidgetPrefs.ACCENT_CHOICES.forEach { (hex, _) ->
                        val color = Color(android.graphics.Color.parseColor(hex))
                        val selected = accentHex == hex
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(color.copy(alpha = if (selected) 1f else 0.72f))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) Color.White else MatteDivider,
                                    shape = CircleShape
                                )
                                .clickable { accentHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = Color(0xFF0F1115), modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Background Opacity", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text("$opacityPct%", style = MaterialTheme.typography.labelMedium, color = AccentTeal)
                }
                Slider(
                    value = opacityPct.toFloat(),
                    onValueChange = { opacityPct = it.roundToInt() },
                    valueRange = 20f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = AccentTeal,
                        activeTrackColor = AccentTeal,
                        inactiveTrackColor = MatteSurfaceElevated
                    )
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onCancel,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MatteSurfaceElevated,
                    contentColor = TextSecondary
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Cancel", style = MaterialTheme.typography.labelLarge)
            }
            Button(
                onClick = { onApply(WidgetStyleConfig(theme, accentHex, opacityPct)) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("widget_config_apply_btn"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentTeal,
                    contentColor = AccentTealText
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Apply Widget", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
