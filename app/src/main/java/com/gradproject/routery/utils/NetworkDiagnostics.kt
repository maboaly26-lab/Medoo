package com.gradproject.routery.utils

import com.gradproject.routery.model.DnsProfile
import com.gradproject.routery.model.SpeedTestResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

object NetworkDiagnostics {

    val dnsProfiles = listOf(
        DnsProfile("Cloudflare (أسرع تصفح)", "استجابة سريعة وحماية خصوصية", "1.1.1.1", "1.0.0.1"),
        DnsProfile("Google Public DNS", "ثبات عالٍ وموثوقية ممتازة", "8.8.8.8", "8.8.4.4"),
        DnsProfile("AdGuard DNS", "حجب الإعلانات وأدوات التتبع", "94.140.14.14", "94.140.15.15"),
        DnsProfile("Cloudflare Family", "حماية عائلية وحجب المواقع الضارة", "1.1.1.3", "1.0.0.3")
    )

    suspend fun tcpPing(host: String, port: Int = 53, timeoutMs: Int = 2000): Long? =
        withContext(Dispatchers.IO) {
            try {
                val start = System.currentTimeMillis()
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(host, port), timeoutMs)
                }
                System.currentTimeMillis() - start
            } catch (_: Exception) {
                null
            }
        }

    suspend fun runQuickCheck(isDemoMode: Boolean): SpeedTestResult = withContext(Dispatchers.IO) {
        if (isDemoMode) {
            return@withContext SpeedTestResult(
                pingMs = 24,
                downloadMbps = 31.8,
                serverNote = "نتيجة محاكاة (الوضع التجريبي)"
            )
        }
        val ping = tcpPing("1.1.1.1", 53) ?: tcpPing("8.8.8.8", 53) ?: -1L
        SpeedTestResult(
            pingMs = ping,
            downloadMbps = 0.0,
            serverNote = if (ping >= 0) "الاتصال بالإنترنت مستقر (TCP Ping)" else "تعذّر الوصول للإنترنت"
        )
    }

    fun isValidIpv4(ip: String): Boolean {
        val parts = ip.trim().split(".")
        if (parts.size != 4) return false
        return parts.all {
            val num = it.toIntOrNull()
            num != null && num in 0..255
        }
    }
}
