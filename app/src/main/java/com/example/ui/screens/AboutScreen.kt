package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.bluetooth.DeviceCategory
import com.example.bluetooth.DeviceProtocolModule
import com.example.ui.components.CleanNoticeCard
import com.example.ui.components.CleanSectionHeader
import com.example.ui.components.CleanStatusChip
import com.example.ui.components.CleanSurfaceCard
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.MatteDivider
import com.example.ui.theme.MatteSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutScreen(
    plugins: List<DeviceProtocolModule>,
    onBack: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("about_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("about_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextSecondary)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text("About", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
            }
        }

        item {
            CleanSurfaceCard {
                Text("A2Z Audio by Aakif", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onSurface)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Version ${BuildConfig.VERSION_NAME} · Universal Bluetooth Audio Control",
                    style = MaterialTheme.typography.bodySmall,
                    color = AccentTeal
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Runs entirely on your device with no account, no cloud sync, and no tracking. Supports hardware ANC when verified, plus real-time Software Audio Processing for all Bluetooth headsets.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        item {
            CleanSectionHeader(
                title = "Supported Device Categories",
                subtitle = "Works across major brands and standard Bluetooth audio"
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DeviceCategory.entries.forEach { cat ->
                    CleanStatusChip(cat.label, TextSecondary)
                }
            }
        }

        item {
            CleanSectionHeader(
                title = "Protocol Modules (${plugins.size})",
                subtitle = "Modular brand capability detectors"
            )
        }

        items(plugins, key = { it.id }) { plugin ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MatteSurface,
                border = BorderStroke(1.dp, MatteDivider)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(plugin.displayName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        CleanStatusChip("P${plugin.priority}", TextSecondary)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(plugin.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Brands: ${plugin.supportedBrands.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
            }
        }

        item {
            CleanNoticeCard(
                title = "Apple AirPods Note",
                message = stringResource(R.string.airpods_notice_body)
            )
        }

        item {
            CleanNoticeCard(
                title = "Software Audio Processing",
                message = stringResource(R.string.eq_phone_side_notice)
            )
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
