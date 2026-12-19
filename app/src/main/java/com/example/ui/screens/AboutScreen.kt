package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.bluetooth.DeviceCategory
import com.example.bluetooth.DeviceProtocolModule
import com.example.ui.components.CyberHudCard
import com.example.ui.components.CyberSectionHeader
import com.example.ui.components.CyberStatusChip
import com.example.ui.components.NoticeHudBanner
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberCardSurface
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberMagenta
import com.example.ui.theme.CyberOutline
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberVoidBlack
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonCyan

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
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("about_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = NeonCyan)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text("ABOUT ERD CONTROL", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
            }
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(164.dp)
                    .clip(RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(
                    1.dp,
                    Brush.linearGradient(listOf(ElectricPurple, NeonCyan))
                ),
                color = CyberCardSurface
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_cyber_about_banner),
                        contentDescription = "ERD Control acoustic hardware schematic",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, CyberVoidBlack.copy(alpha = 0.92f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp)
                    ) {
                        Text("ERD CONTROL", style = MaterialTheme.typography.headlineLarge, color = Color.White)
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} • Universal Bluetooth Audio Control Center",
                            style = MaterialTheme.typography.bodySmall,
                            color = NeonCyan
                        )
                    }
                }
            }
        }

        item {
            CyberHudCard(glowAccent = CyberEmerald) {
                Text("OFFLINE-FIRST PRIVACY PLEDGE", style = MaterialTheme.typography.labelLarge, color = CyberEmerald)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "ERD Control operates 100% locally on your device. No account registration, no cloud sync, no internet required for core features, no root required, and zero API keys.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            CyberSectionHeader(
                title = "Supported Audio Categories (10)",
                subtitle = "Brand-agnostic universal classification engine",
                accent = NeonCyan
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DeviceCategory.entries.forEach { cat ->
                    CyberStatusChip(cat.label, NeonCyan)
                }
            }
        }

        item {
            CyberSectionHeader(
                title = "Loaded Protocol Plugins (${plugins.size})",
                subtitle = "Modular architecture supporting future brand plugins without modifying the core engine",
                accent = ElectricPurple
            )
        }

        items(plugins, key = { it.id }) { plugin ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = CyberCardSurface,
                border = BorderStroke(1.dp, CyberOutline)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(plugin.displayName, style = MaterialTheme.typography.titleMedium, color = ElectricPurple)
                        CyberStatusChip("P${plugin.priority}", CyberMagenta)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(plugin.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("ID: ${plugin.id} • Brands: ${plugin.supportedBrands.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = CyberTextMuted)
                }
            }
        }

        item {
            NoticeHudBanner(
                title = "Apple AirPods & Proprietary Limitations",
                message = stringResource(R.string.airpods_notice_body),
                accent = CyberAmber
            )
        }

        item {
            NoticeHudBanner(
                title = "Phone-Side Equalizer Clarification",
                message = stringResource(R.string.eq_phone_side_notice),
                accent = NeonCyan
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
