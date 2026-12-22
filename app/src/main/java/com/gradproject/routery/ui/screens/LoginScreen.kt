package com.gradproject.routery.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.SystemUpdate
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
import com.gradproject.routery.model.RouterVendor
import com.gradproject.routery.ui.theme.BrandTeal
import com.gradproject.routery.updater.UpdateUiState
import com.gradproject.routery.viewmodel.MainUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    state: MainUiState,
    updateState: UpdateUiState,
    onGatewayChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onVendorChange: (RouterVendor) -> Unit,
    onLogin: () -> Unit,
    onDemoLogin: () -> Unit,
    onCheckUpdates: () -> Unit,
    onSaveUpdateUrl: (String) -> Unit,
    onShowUpdateDialog: () -> Unit
) {
    var showPassword by remember { mutableStateOf(false) }
    var vendorMenuExpanded by remember { mutableStateOf(false) }
    var showUrlDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Router,
            contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = BrandTeal
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Medoo",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "إدارة الراوتر والشبكة المنزلية محليًا بأمان",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))

        if (!state.isOnWifi) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            ) {
                Text(
                    text = "تنبيه: أنت غير متصل بـ Wi-Fi حاليًا. للاتصال براوتر حقيقي يُفضّل الاتصال بشبكة المنزل أولًا.",
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ExposedDropdownMenuBox(
                    expanded = vendorMenuExpanded,
                    onExpandedChange = { vendorMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = state.selectedVendor.displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("نوع الراوتر") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = vendorMenuExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = vendorMenuExpanded,
                        onDismissRequest = { vendorMenuExpanded = false }
                    ) {
                        RouterVendor.entries.forEach { vendor ->
                            DropdownMenuItem(
                                text = { Text(vendor.displayName) },
                                onClick = {
                                    onVendorChange(vendor)
                                    vendorMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = state.gatewayIp,
                    onValueChange = onGatewayChange,
                    label = { Text("عنوان الراوتر (Gateway IP)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = state.username,
                    onValueChange = onUsernameChange,
                    label = { Text("اسم المستخدم") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = state.password,
                    onValueChange = onPasswordChange,
                    label = { Text("كلمة المرور") },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = null
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                if (state.errorText != null) {
                    Text(
                        text = state.errorText,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Button(
                    onClick = onLogin,
                    enabled = !state.isLoading,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Text("تسجيل الدخول")
                    }
                }

                OutlinedButton(
                    onClick = onDemoLogin,
                    enabled = !state.isLoading,
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text("تشغيل الوضع التجريبي (لمناقشة المشروع)")
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "الإصدار v${updateState.currentVersionName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (updateState.availableUpdate != null) {
                TextButton(onClick = onShowUpdateDialog) {
                    Icon(Icons.Default.SystemUpdate, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("تحديث متاح (v${updateState.availableUpdate.versionName})")
                }
            } else {
                TextButton(
                    onClick = {
                        if (updateState.updateUrl.isBlank()) showUrlDialog = true
                        else onCheckUpdates()
                    },
                    enabled = !updateState.isChecking
                ) {
                    Icon(Icons.Default.SystemUpdate, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (updateState.isChecking) "جاري الفحص..." else "التحقق من التحديثات")
                }
            }
        }
    }

    if (showUrlDialog) {
        var urlInput by remember(updateState.updateUrl) { mutableStateOf(updateState.updateUrl) }
        AlertDialog(
            onDismissRequest = { showUrlDialog = false },
            title = { Text("إعداد رابط التحديثات عن بُعد") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "أدخل رابط ملف update.json أو رابط مستودع GitHub (يجب أن يبدأ بـ https://):",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("رابط التحديث (HTTPS)") },
                        placeholder = { Text("https://github.com/user/Medoo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveUpdateUrl(urlInput)
                    showUrlDialog = false
                    if (urlInput.isNotBlank()) onCheckUpdates()
                }) { Text("حفظ وفحص") }
            },
            dismissButton = {
                TextButton(onClick = { showUrlDialog = false }) { Text("إلغاء") }
            }
        )
    }
}
