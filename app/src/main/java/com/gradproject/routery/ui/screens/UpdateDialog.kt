package com.gradproject.routery.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.gradproject.routery.ui.theme.BrandTeal
import com.gradproject.routery.ui.theme.StatusAmber
import com.gradproject.routery.ui.theme.StatusGreen
import com.gradproject.routery.updater.UpdateManager
import com.gradproject.routery.updater.UpdateUiState

@Composable
fun UpdateDialog(
    updateState: UpdateUiState,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstallApk: () -> Unit,
    onOpenInstallPermission: () -> Unit,
    onDismiss: () -> Unit
) {
    val update = updateState.availableUpdate ?: return
    val isMandatory = update.mandatory
    val isDownloaded = !updateState.downloadedApkPath.isNullOrBlank()

    AlertDialog(
        onDismissRequest = {
            if (!isMandatory && !updateState.isDownloading) {
                onDismiss()
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = !isMandatory && !updateState.isDownloading,
            dismissOnClickOutside = !isMandatory && !updateState.isDownloading
        ),
        icon = {
            Icon(
                imageVector = when {
                    isDownloaded -> Icons.Default.InstallMobile
                    updateState.isDownloading -> Icons.Default.Download
                    else -> Icons.Default.SystemUpdate
                },
                contentDescription = null,
                tint = BrandTeal,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = if (isDownloaded) "التحديث جاهز للتثبيت" else "تحديث جديد متاح لتطبيق Medoo",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "الإصدار الحالي: v${updateState.currentVersionName} (${updateState.currentVersionCode})",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "الإصدار الجديد: v${update.versionName} (${update.versionCode})",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = BrandTeal
                        )
                        update.fileSizeBytes?.let { size ->
                            Text(
                                text = "حجم التحديث: ${UpdateManager.formatBytes(size)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (isMandatory) {
                            Text(
                                text = "تحديث إجباري",
                                style = MaterialTheme.typography.labelMedium,
                                color = StatusAmber,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (update.releaseNotes.isNotBlank()) {
                    Text(
                        text = "الجديد في هذا الإصدار:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = update.releaseNotes,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (updateState.isDownloading) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (updateState.downloadProgress >= 0f) {
                            LinearProgressIndicator(
                                progress = { updateState.downloadProgress },
                                modifier = Modifier.fillMaxWidth()
                            )
                            val percent = (updateState.downloadProgress * 100).toInt()
                            val progressLabel = if (updateState.totalBytes > 0L) {
                                "$percent% — ${UpdateManager.formatBytes(updateState.downloadedBytes)} / ${UpdateManager.formatBytes(updateState.totalBytes)}"
                            } else {
                                "$percent%"
                            }
                            Text(progressLabel, style = MaterialTheme.typography.bodySmall)
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(
                                text = "جاري التحميل: ${UpdateManager.formatBytes(updateState.downloadedBytes)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                if (updateState.needsInstallPermission) {
                    Surface(
                        color = StatusAmber.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "يرجى تفعيل خيار \"السماح بتثبيت التطبيقات من هذا المصدر\" لتطبيق Medoo لإكمال التثبيت.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else if (isDownloaded) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "تم تنزيل ملف التحديث والتحقق منه بنجاح.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                updateState.errorMessage?.let { err ->
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            when {
                updateState.isDownloading -> {
                    TextButton(onClick = onCancelDownload) {
                        Text("إلغاء التحميل")
                    }
                }
                updateState.needsInstallPermission -> {
                    Button(onClick = onOpenInstallPermission) {
                        Text("فتح الإعدادات")
                    }
                }
                isDownloaded -> {
                    Button(onClick = onInstallApk) {
                        Text("تثبيت التحديث")
                    }
                }
                else -> {
                    Button(onClick = onStartDownload) {
                        Text("تنزيل وتحديث")
                    }
                }
            }
        },
        dismissButton = {
            if (!isMandatory && !updateState.isDownloading) {
                TextButton(onClick = onDismiss) {
                    Text("لاحقًا")
                }
            }
        }
    )
}
