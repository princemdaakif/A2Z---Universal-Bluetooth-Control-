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
import com.example.ui.components.CleanEmptyState
import com.example.ui.components.CleanSectionHeader
import com.example.ui.components.CleanStatusChip
import com.example.ui.components.CleanSurfaceCard
import com.example.ui.components.categoryIcon
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentTealDim
import com.example.ui.theme.AccentTealText
import com.example.ui.theme.MatteDivider
import com.example.ui.theme.MatteSurface
import com.example.ui.theme.MatteSurfaceElevated
import com.example.ui.theme.StatusConnected
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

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
            containerColor = MatteSurface,
            title = { Text("Edit Device Notes", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = aliasText,
                        onValueChange = { aliasText = it },
                        label = { Text("Alias") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        label = { Text("Notes") },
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
                    colors = ButtonDefaults.buttonColors(containerColor = AccentTeal, contentColor = AccentTealText)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingDevice = null }) { Text("Cancel", color = TextSecondary) }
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
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("library_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextSecondary)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text("Device Library", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondary) },
                placeholder = { Text("Search name, brand, or category...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentTeal,
                    unfocusedBorderColor = MatteDivider,
                    focusedContainerColor = MatteSurface,
                    unfocusedContainerColor = MatteSurface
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
                    label = { Text("Favorites", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AccentTealDim,
                        selectedLabelColor = AccentTeal,
                        selectedLeadingIconColor = StatusWarning,
                        containerColor = MatteSurfaceElevated,
                        labelColor = TextSecondary
                    ),
                    modifier = Modifier.testTag("library_favorites_filter")
                )
                CleanStatusChip("${capabilityRecords.size} records", TextSecondary)
            }
        }

        item {
            CleanSectionHeader(
                title = "Saved Devices (${filtered.size})",
                subtitle = "Stored locally on this device"
            )
        }

        if (filtered.isEmpty()) {
            item {
                CleanEmptyState(
                    icon = Icons.Rounded.LibraryBooks,
                    title = "No Saved Devices",
                    description = "Paired and discovered Bluetooth audio devices are automatically saved here."
                )
            }
        } else {
            items(filtered, key = { it.address }) { dev ->
                CleanSurfaceCard(onClick = { onOpenDevice(dev.address) }, contentPadding = 14.dp) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (dev.isConnected) AccentTealDim else MatteSurfaceElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = categoryIcon(dev.category),
                                contentDescription = dev.category.label,
                                tint = if (dev.isConnected) StatusConnected else TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(dev.displayName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text("${dev.brand} · ${dev.category.shortLabel}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            if (dev.notes.isNotBlank()) {
                                Text(dev.notes, style = MaterialTheme.typography.bodySmall, color = AccentTeal)
                            }
                        }
                        IconButton(onClick = { editingDevice = dev }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit notes", tint = TextSecondary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onDeleteDevice(dev.address) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Remove device", tint = StatusError, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        if (capabilityRecords.isNotEmpty()) {
            item {
                CleanSectionHeader(title = "Capability Records")
            }
            items(capabilityRecords, key = { it.deviceAddress }) { rec ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MatteSurface,
                    border = BorderStroke(1.dp, MatteDivider)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(rec.modelSignature, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Text("${rec.deviceAddress} · ${rec.verificationSource}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        rec.firmwareVersion?.let {
                            Text("Firmware: $it", style = MaterialTheme.typography.labelSmall, color = AccentTeal)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
