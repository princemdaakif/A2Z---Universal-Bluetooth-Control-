package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.bluetooth.BluetoothDeviceUiModel
import com.example.data.CapabilityRecordEntity
import com.example.ui.components.CyberHudCard
import com.example.ui.components.CyberSectionHeader
import com.example.ui.components.CyberStatusChip
import com.example.ui.components.EmptyCyberState
import com.example.ui.components.categoryIcon
import com.example.ui.components.connectionAccent
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberCardSurface
import com.example.ui.theme.CyberCrimson
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberOutline
import com.example.ui.theme.CyberTextMuted
import com.example.ui.theme.CyberVoidBlack
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonCyan

@Composable
fun DeviceLibraryScreen(
    devices: List<BluetoothDeviceUiModel>,
    capabilityRecords: List<CapabilityRecordEntity>,
    searchQuery: String,
    favoritesOnly: Boolean,
    onBack: () -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleFavoritesOnly: () -> Unit,
    onOpenDevice: (String) -> Unit,
    onUpdateMetadata: (String, String, String) -> Unit,
    onDeleteDevice: (String) -> Unit
) {
    var editingDevice by remember { mutableStateOf<BluetoothDeviceUiModel?>(null) }

    editingDevice?.let { dev ->
        var aliasText by remember(dev.address) { mutableStateOf(dev.alias.orEmpty()) }
        var notesText by remember(dev.address) { mutableStateOf(dev.notes) }
        AlertDialog(
            onDismissRequest = { editingDevice = null },
            containerColor = CyberCardSurface,
            title = { Text("Edit Device Notes", color = NeonCyan) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = aliasText,
                        onValueChange = { aliasText = it },
                        label = { Text("Custom Alias") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        label = { Text("Hardware Notes") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateMetadata(dev.address, aliasText, notesText)
                        editingDevice = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = CyberVoidBlack)
                ) {
                    Text("SAVE")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingDevice = null }) { Text("CANCEL", color = CyberTextMuted) }
            }
        )
    }

    val filtered = devices.filter { dev ->
        val matchesFav = !favoritesOnly || dev.isFavorite
        val q = searchQuery.trim().lowercase()
        val matchesQuery = q.isEmpty() ||
            dev.displayName.lowercase().contains(q) ||
            dev.brand.lowercase().contains(q) ||
            dev.category.label.lowercase().contains(q) ||
            dev.address.lowercase().contains(q)
        matchesFav && matchesQuery
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("device_library_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("library_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = NeonCyan)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text("DEVICE LIBRARY", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NeonCyan) },
                placeholder = { Text("Search name, brand, category, or address...") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = CyberOutline,
                    focusedContainerColor = CyberCardSurface,
                    unfocusedContainerColor = CyberCardSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("library_search_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = favoritesOnly,
                    onClick = onToggleFavoritesOnly,
                    leadingIcon = { Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Pinned Only", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyberAmber.copy(alpha = 0.22f),
                        selectedLabelColor = CyberAmber
                    ),
                    modifier = Modifier.testTag("library_favorites_filter")
                )
                CyberStatusChip("${capabilityRecords.size} DB CAPABILITY RECORDS", ElectricPurple)
            }
        }

        item {
            CyberSectionHeader(
                title = "Offline Device Registry (${filtered.size})",
                subtitle = "Stored locally in Room SQLite — zero cloud sync required",
                accent = NeonCyan
            )
        }

        if (filtered.isEmpty()) {
            item {
                EmptyCyberState(
                    icon = Icons.Rounded.LibraryBooks,
                    title = "Library Empty",
                    description = "Paired and discovered Bluetooth audio devices are automatically indexed here for quick offline lookup and notes.",
                    accent = ElectricPurple
                )
            }
        } else {
            items(filtered, key = { it.address }) { dev ->
                val accent = connectionAccent(dev.connectionStatus)
                CyberHudCard(glowAccent = accent, onClick = { onOpenDevice(dev.address) }) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(categoryIcon(dev.category), contentDescription = dev.category.label, tint = accent)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(dev.displayName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("${dev.brand} • ${dev.category.label} • ${dev.address}", style = MaterialTheme.typography.bodySmall, color = CyberTextMuted)
                            if (dev.notes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(dev.notes, style = MaterialTheme.typography.bodySmall, color = CyberEmerald)
                            }
                        }
                        IconButton(onClick = { editingDevice = dev }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit notes", tint = NeonCyan, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { onDeleteDevice(dev.address) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Remove device", tint = CyberCrimson, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        if (capabilityRecords.isNotEmpty()) {
            item {
                CyberSectionHeader(
                    title = "Verified Capability Database",
                    subtitle = "Independent of UI — updated from GATT DIS / verified plugins",
                    accent = CyberEmerald
                )
            }
            items(capabilityRecords, key = { it.deviceAddress }) { rec ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = CyberCardSurface,
                    border = BorderStroke(1.dp, CyberOutline)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(rec.modelSignature, style = MaterialTheme.typography.titleMedium, color = CyberEmerald)
                        Text("${rec.deviceAddress} • Source: ${rec.verificationSource}", style = MaterialTheme.typography.bodySmall, color = CyberTextMuted)
                        rec.firmwareVersion?.let {
                            Text("Firmware: $it", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
