package com.gradproject.routery.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.gradproject.routery.model.WifiConfig
import com.gradproject.routery.viewmodel.MainUiState

@Composable
fun WifiSettingsScreen(
    state: MainUiState,
    onSaveWifi: (WifiConfig) -> Unit
) {
    val configs = state.wifiConfigs
    if (configs.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text("لا توجد إعدادات واي فاي محمّلة حاليًا.")
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val activeConfig = configs.getOrElse(selectedTab) { configs.first() }

    var enabled by remember(activeConfig) { mutableStateOf(activeConfig.enabled) }
    var ssid by remember(activeConfig) { mutableStateOf(activeConfig.ssid) }
    var password by remember(activeConfig) { mutableStateOf(activeConfig.password) }
    var hidden by remember(activeConfig) { mutableStateOf(activeConfig.hidden) }
    var channel by remember(activeConfig) { mutableStateOf(activeConfig.channel) }
    var maxClients by remember(activeConfig) { mutableFloatStateOf(activeConfig.maxClients.toFloat()) }
    var showPassword by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("إعدادات الواي فاي", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        TabRow(selectedTabIndex = selectedTab) {
            configs.forEachIndexed { index, cfg ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text("شبكة ${cfg.band}") }
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("تفعيل البث اللاسلكي (${activeConfig.band})", fontWeight = FontWeight.SemiBold)
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }

                OutlinedTextField(
                    value = ssid,
                    onValueChange = { ssid = it },
                    label = { Text("اسم الشبكة (SSID)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("كلمة مرور الواي فاي") },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility, null)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                val strengthText = when {
                    password.length >= 12 -> "قوية جدًا"
                    password.length >= 8 -> "مقبولة"
                    else -> "ضعيفة (أقل من 8 خانات)"
                }
                Text("قوة الباسورد: $strengthText", style = MaterialTheme.typography.bodySmall)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("إخفاء الشبكة (Hide SSID)")
                    Switch(checked = hidden, onCheckedChange = { hidden = it })
                }

                OutlinedTextField(
                    value = channel,
                    onValueChange = { channel = it },
                    label = { Text("القناة (Channel)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Column {
                    Text("الحد الأقصى للأجهزة المتصلة: ${maxClients.toInt()}")
                    Slider(
                        value = maxClients,
                        onValueChange = { maxClients = it },
                        valueRange = 1f..32f,
                        steps = 30
                    )
                }

                Button(
                    onClick = {
                        onSaveWifi(
                            activeConfig.copy(
                                enabled = enabled,
                                ssid = ssid.trim(),
                                password = password,
                                hidden = hidden,
                                channel = channel.trim(),
                                maxClients = maxClients.toInt()
                            )
                        )
                    },
                    enabled = !state.isLoading,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("حفظ إعدادات ${activeConfig.band}")
                }
            }
        }
    }
}
