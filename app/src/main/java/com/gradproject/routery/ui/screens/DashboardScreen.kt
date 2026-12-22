package com.gradproject.routery.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gradproject.routery.ui.theme.StatusAmber
import com.gradproject.routery.ui.theme.StatusGreen
import com.gradproject.routery.ui.theme.StatusRed
import com.gradproject.routery.viewmodel.MainUiState

@Composable
fun DashboardScreen(
    state: MainUiState,
    onRefresh: () -> Unit,
    onNavigateDevices: () -> Unit
) {
    val info = state.dslInfo
    val connectedCount = state.devices.count { !it.isBlocked }
    val blockedCount = state.devices.count { it.isBlocked }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = info?.routerModel ?: "لوحة معلومات الراوتر",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (state.session?.isDemoMode == true) {
                    Text(
                        text = "وضع المحاكاة (Demo Mode) نشط",
                        style = MaterialTheme.typography.labelMedium,
                        color = StatusAmber
                    )
                }
            }
            IconButton(onClick = onRefresh) {
                Icon(Icons.Default.Refresh, contentDescription = "تحديث")
            }
        }

        if (info == null) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "لا توجد بيانات حالية للخط. اضغط تحديث أو تأكد من الاتصال بالراوتر.",
                    modifier = Modifier.padding(16.dp)
                )
            }
            return
        }

        // Line Speeds Card
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard(
                title = "سرعة التحميل",
                value = "${info.actualDownMbps} Mbps",
                subtitle = "أقصى خط: ${info.maxDownMbps}",
                icon = { Icon(Icons.Default.ArrowDownward, null, tint = StatusGreen) },
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                title = "سرعة الرفع",
                value = "${info.actualUpMbps} Mbps",
                subtitle = "أقصى خط: ${info.maxUpMbps}",
                icon = { Icon(Icons.Default.ArrowUpward, null, tint = StatusAmber) },
                modifier = Modifier.weight(1f)
            )
        }

        // Connected Devices Summary
        Card(
            onClick = onNavigateDevices,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("الأجهزة المتصلة الآن", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("محظور: $blockedCount جهاز", style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    text = "$connectedCount",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Line Quality Card (SNR & Attenuation)
        val snrColor = when {
            info.snrDownDb >= 12.0 -> StatusGreen
            info.snrDownDb >= 7.0 -> StatusAmber
            else -> StatusRed
        }
        val snrLabel = when {
            info.snrDownDb >= 12.0 -> "ممتازة"
            info.snrDownDb >= 7.0 -> "مقبولة"
            else -> "ضعيفة"
        }

        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("جودة خط الإنترنت (DSL Info)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                InfoRow("نوع الخط", info.lineType)
                InfoRow("حالة الاتصال", info.status, StatusGreen)
                InfoRow("مدة التشغيل", info.uptime)
                InfoRow("SNR Margin (Down)", "${info.snrDownDb} dB ($snrLabel)", snrColor)
                InfoRow("SNR Margin (Up)", "${info.snrUpDb} dB")
                InfoRow("التشويش (Attenuation)", "${info.attenuationDownDb} dB")
                InfoRow("أخطاء الخط (CRC)", "${info.crcErrors}")
                InfoRow("WAN IP", info.wanIp)
                InfoRow("DNS الحالي", "${info.dnsPrimary} / ${info.dnsSecondary}")
            }
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier, shape = RoundedCornerShape(16.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                icon()
                Text(title, style = MaterialTheme.typography.labelLarge)
            }
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, valueColor: Color = Color.Unspecified) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = valueColor)
    }
}
