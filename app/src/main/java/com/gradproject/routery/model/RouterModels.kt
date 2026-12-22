package com.gradproject.routery.model

enum class RouterVendor(val displayName: String) {
    AUTO("كشف تلقائي"),
    DEMO("وضع تجريبي (Simulator)"),
    HUAWEI("Huawei (DN8245V / DG8045)"),
    ZTE("ZTE (H188A / H168N / F670L)"),
    TP_LINK("TP-Link (VR300 / W9960)"),
    ZYXEL("Zyxel (VMG3625)"),
    GENERIC("راوتر آخر (WebView)")
}

enum class ConnectionType(val label: String) {
    WIFI_24("Wi-Fi 2.4GHz"),
    WIFI_5("Wi-Fi 5GHz"),
    ETHERNET("كابل LAN")
}

data class DslInfo(
    val routerModel: String,
    val lineType: String,
    val status: String,
    val uptime: String,
    val actualDownMbps: Double,
    val actualUpMbps: Double,
    val maxDownMbps: Double,
    val maxUpMbps: Double,
    val snrDownDb: Double,
    val snrUpDb: Double,
    val attenuationDownDb: Double,
    val crcErrors: Int,
    val wanIp: String,
    val dnsPrimary: String,
    val dnsSecondary: String
)

data class ConnectedDevice(
    val id: String,
    val hostname: String,
    val alias: String? = null,
    val ip: String,
    val mac: String,
    val vendor: String,
    val connectionType: ConnectionType,
    val signalDbm: Int? = null,
    val isBlocked: Boolean = false,
    val isCurrentDevice: Boolean = false
) {
    val displayName: String
        get() = alias?.takeIf { it.isNotBlank() } ?: hostname.ifBlank { vendor }
}

data class WifiConfig(
    val band: String, // "2.4GHz" or "5GHz"
    val enabled: Boolean,
    val ssid: String,
    val password: String,
    val hidden: Boolean,
    val channel: String,
    val encryption: String,
    val maxClients: Int
)

data class DnsProfile(
    val name: String,
    val description: String,
    val primary: String,
    val secondary: String
)

data class SpeedTestResult(
    val pingMs: Long,
    val downloadMbps: Double,
    val serverNote: String
)

data class RouterSession(
    val gatewayIp: String,
    val username: String,
    val vendor: RouterVendor,
    val isDemoMode: Boolean,
    val loggedInAt: Long = System.currentTimeMillis()
)

sealed class OperationResult<out T> {
    data class Success<T>(val data: T, val message: String? = null) : OperationResult<T>()
    data class Error(val message: String, val cause: Throwable? = null) : OperationResult<Nothing>()
}
