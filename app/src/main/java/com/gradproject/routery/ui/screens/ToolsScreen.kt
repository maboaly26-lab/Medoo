package com.gradproject.routery.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gradproject.routery.ui.theme.BrandTeal
import com.gradproject.routery.ui.theme.StatusGreen
import com.gradproject.routery.ui.theme.StatusRed
import com.gradproject.routery.updater.UpdateManager
import com.gradproject.routery.updater.UpdateUiState
import com.gradproject.routery.utils.NetworkDiagnostics
import com.gradproject.routery.viewmodel.MainUiState

@Composable
fun ToolsScreen(
    state: MainUiState,
    updateState: UpdateUiState,
    onApplyDns: (String, String) -> Unit,
    onRunPing: (String) -> Unit,
    onRunSpeedCheck: () -> Unit,
    onSaveUpdateUrl: (String) -> Unit,
    onCheckUpdates: (String) -> Unit,
    onToggleAutoCheck: (Boolean) -> Unit,
    onShowUpdateDialog: () -> Unit,
    onReboot: () -> Unit,
    onLogout: () -> Unit
) {
    var pingHost by remember { mutableStateOf("1.1.1.1") }
    var customPrimary by remember { mutableStateOf("1.1.1.1") }
    var customSecondary by remember { mutableStateOf("1.0.0.1") }
    var updateUrlInput by remember(updateState.updateUrl) { mutableStateOf(updateState.updateUrl) }
    var confirmReboot by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("الأدوات والإعدادات المتقدمة", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        // Remote App Updates (OTA)
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.SystemUpdate, null, tint = BrandTeal)
                        Text("تحديثات تطبيق Medoo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "v${updateState.currentVersionName} (${updateState.currentVersionCode})",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = "يمكنك ربط التطبيق برابط ملف update.json أو رابط مستودع GitHub Releases لتنزيل التحديثات وتثبيتها مباشرة عن بُعد.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = updateUrlInput,
                    onValueChange = { updateUrlInput = it },
                    label = { Text("رابط التحديث (HTTPS)") },
                    placeholder = { Text("https://.../update.json أو https://github.com/owner/repo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("فحص تلقائي عند فتح التطبيق", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = updateState.autoCheckEnabled,
                        onCheckedChange = onToggleAutoCheck
                    )
                }

                if (updateState.isDownloading) {
                    if (updateState.downloadProgress >= 0f) {
                        LinearProgressIndicator(
                            progress = { updateState.downloadProgress },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "جاري تنزيل التحديث: ${(updateState.downloadProgress * 100).toInt()}% (${UpdateManager.formatBytes(updateState.downloadedBytes)})",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }

                updateState.statusMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (updateState.availableUpdate != null) BrandTeal else StatusGreen
                    )
                }

                updateState.errorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onSaveUpdateUrl(updateUrlInput) },
                        enabled = !updateState.isChecking && !updateState.isDownloading,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("حفظ الرابط")
                    }
                    Button(
                        onClick = { onCheckUpdates(updateUrlInput) },
                        enabled = !updateState.isChecking && !updateState.isDownloading,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (updateState.isChecking) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Text("فحص الآن")
                        }
                    }
                }

                if (updateState.availableUpdate != null) {
                    FilledTonalButton(
                        onClick = onShowUpdateDialog,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (!updateState.downloadedApkPath.isNullOrBlank())
                                "تثبيت التحديث v${updateState.availableUpdate.versionName}"
                            else
                                "عرض وتنزيل التحديث v${updateState.availableUpdate.versionName}"
                        )
                    }
                }
            }
        }

        // Speed / Connectivity Check
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Speed, null)
                    Text("اختبار السرعة والاستجابة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                state.speedTestResult?.let { res ->
                    Text("Ping: ${res.pingMs} ms | Download: ${if (res.downloadMbps > 0) "${res.downloadMbps} Mbps" else "غير مقاس"} (${res.serverNote})")
                }
                Button(onClick = onRunSpeedCheck, modifier = Modifier.fillMaxWidth()) {
                    Text("بدء الفحص السريع")
                }
            }
        }

        // Ping Tool
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("أداة Ping", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = pingHost,
                    onValueChange = { pingHost = it },
                    label = { Text("العنوان (مثال: 1.1.1.1 أو 8.8.8.8)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (state.pingResultText.isNotBlank()) {
                    Text(state.pingResultText, style = MaterialTheme.typography.bodySmall)
                }
                OutlinedButton(onClick = { onRunPing(pingHost) }, modifier = Modifier.fillMaxWidth()) {
                    Text("فحص الاستجابة")
                }
            }
        }

        // DNS Profiles
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("بروفايلات DNS الجاهزة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                NetworkDiagnostics.dnsProfiles.forEach { profile ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.name, fontWeight = FontWeight.SemiBold)
                            Text("${profile.primary} / ${profile.secondary}", style = MaterialTheme.typography.bodySmall)
                        }
                        FilledTonalButton(onClick = { onApplyDns(profile.primary, profile.secondary) }) {
                            Text("تطبيق")
                        }
                    }
                }
                HorizontalDivider()
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customPrimary,
                        onValueChange = { customPrimary = it },
                        label = { Text("DNS 1") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = customSecondary,
                        onValueChange = { customSecondary = it },
                        label = { Text("DNS 2") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Button(onClick = { onApplyDns(customPrimary, customSecondary) }, modifier = Modifier.fillMaxWidth()) {
                    Text("تطبيق DNS مخصص")
                }
            }
        }

        // Reboot & Logout
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = { confirmReboot = true },
                colors = ButtonDefaults.buttonColors(containerColor = StatusRed),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.RestartAlt, null)
                Spacer(Modifier.width(6.dp))
                Text("إعادة تشغيل")
            }
            OutlinedButton(onClick = onLogout, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Logout, null)
                Spacer(Modifier.width(6.dp))
                Text("خروج")
            }
        }
    }

    if (confirmReboot) {
        AlertDialog(
            onDismissRequest = { confirmReboot = false },
            title = { Text("تأكيد إعادة التشغيل") },
            text = { Text("هل أنت متأكد من إعادة تشغيل الراوتر؟ سينقطع الإنترنت مؤقتًا.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmReboot = false
                    onReboot()
                }) { Text("تأكيد") }
            },
            dismissButton = {
                TextButton(onClick = { confirmReboot = false }) { Text("إلغاء") }
            }
        )
    }
}
