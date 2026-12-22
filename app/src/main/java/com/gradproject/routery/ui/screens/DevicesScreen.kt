package com.gradproject.routery.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gradproject.routery.model.ConnectedDevice
import com.gradproject.routery.ui.theme.StatusGreen
import com.gradproject.routery.ui.theme.StatusRed
import com.gradproject.routery.viewmodel.MainUiState

@Composable
fun DevicesScreen(
    state: MainUiState,
    onToggleBlock: (ConnectedDevice) -> Unit,
    onRenameDevice: (String, String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filterBlockedOnly by remember { mutableStateOf(false) }
    var deviceToRename by remember { mutableStateOf<ConnectedDevice?>(null) }

    val filtered = state.devices.filter { dev ->
        val matchesQuery = query.isBlank() ||
            dev.displayName.contains(query, ignoreCase = true) ||
            dev.ip.contains(query, ignoreCase = true) ||
            dev.mac.contains(query, ignoreCase = true) ||
            dev.vendor.contains(query, ignoreCase = true)
        val matchesFilter = if (filterBlockedOnly) dev.isBlocked else true
        matchesQuery && matchesFilter
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            placeholder = { Text("ابحث بالاسم أو IP أو MAC...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !filterBlockedOnly,
                onClick = { filterBlockedOnly = false },
                label = { Text("الكل (${state.devices.size})") }
            )
            FilterChip(
                selected = filterBlockedOnly,
                onClick = { filterBlockedOnly = true },
                label = { Text("المحظورة (${state.devices.count { it.isBlocked }})") }
            )
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
            items(filtered, key = { it.mac }) { device ->
                DeviceCard(
                    device = device,
                    onToggleBlock = { onToggleBlock(device) },
                    onRenameClick = { deviceToRename = device }
                )
            }
        }
    }

    deviceToRename?.let { dev ->
        var text by remember(dev.mac) { mutableStateOf(dev.alias ?: dev.hostname) }
        AlertDialog(
            onDismissRequest = { deviceToRename = null },
            title = { Text("تسمية الجهاز") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("الاسم المخصص") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRenameDevice(dev.mac, text)
                    deviceToRename = null
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { deviceToRename = null }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun DeviceCard(
    device: ConnectedDevice,
    onToggleBlock: () -> Unit,
    onRenameClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(device.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (device.isCurrentDevice) {
                            AssistChip(onClick = {}, label = { Text("جهازك") })
                        }
                    }
                    Text("${device.vendor} • ${device.connectionType.label}", style = MaterialTheme.typography.bodySmall)
                }
                IconButton(onClick = onRenameClick) {
                    Icon(Icons.Default.Edit, contentDescription = "إعادة تسمية")
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("IP: ${device.ip}", style = MaterialTheme.typography.bodySmall)
                Text("MAC: ${device.mac}", style = MaterialTheme.typography.bodySmall)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (device.isBlocked) "محظور" else (device.signalDbm?.let { "إشارة: $it dBm" } ?: "كابل مباشر"),
                    color = if (device.isBlocked) StatusRed else StatusGreen,
                    style = MaterialTheme.typography.labelLarge
                )
                if (device.isBlocked) {
                    FilledTonalButton(onClick = onToggleBlock) {
                        Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("إلغاء الحظر")
                    }
                } else {
                    Button(
                        onClick = onToggleBlock,
                        enabled = !device.isCurrentDevice,
                        colors = ButtonDefaults.buttonColors(containerColor = StatusRed)
                    ) {
                        Icon(Icons.Default.Block, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("حظر")
                    }
                }
            }
        }
    }
}
